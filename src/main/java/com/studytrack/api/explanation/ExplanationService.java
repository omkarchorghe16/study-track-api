package com.studytrack.api.explanation;

import com.studytrack.api.ai.AiFeature;
import com.studytrack.api.ai.AiGuard;
import com.studytrack.api.explanation.ExplanationDtos.ExplanationResponse;
import com.studytrack.api.explanation.ExplanationGenerator.GeneratedExplanation;
import com.studytrack.api.explanation.ExplanationPrompt.QuestionContext;
import com.studytrack.api.item.ItemContent;
import com.studytrack.api.item.ItemService;
import com.studytrack.api.item.StudyItemEntity;
import com.studytrack.api.llm.LlmClient;
import com.studytrack.api.llm.LlmDtos.LlmConnectionSettings;
import com.studytrack.api.llm.LlmException;
import com.studytrack.api.llm.LlmSettingsService;
import com.studytrack.api.llm.LlmSettingsService.ImportLlmSettings;
import com.studytrack.api.topic.TopicService;
import com.studytrack.api.subtopic.SubtopicService;
import com.studytrack.api.user.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.NoSuchElementException;
import java.util.concurrent.locks.ReentrantLock;

/**
 * The AI explanation of a question, shared by all users. It is saved once, found by the topic name and the
 * question text, and read from the database from then on: the AI is called only when nothing is saved. Calls
 * run one at a time (a free API key has tight rate limits, and a second user opening the same question then
 * finds the first one's result). The LLM call runs outside any database transaction. Problems the user can
 * act on are reported as 4xx so the app can show the message: 409 when AI is off or has no API key, 424 when
 * the provider failed or gave no usable answer.
 */
@Service
public class ExplanationService {
    private final SharedExplanationRepository sharedExplanationRepository;
    private final ItemService itemService;
    private final SubtopicService subtopicService;
    private final TopicService topicService;
    private final LlmSettingsService llmSettingsService;
    private final ExplanationGenerator explanationGenerator;
    private final CurrentUser currentUser;
    private final ReentrantLock generationLock = new ReentrantLock();
    private final AiGuard aiGuard;

    public ExplanationService(SharedExplanationRepository sharedExplanationRepository, ItemService itemService,
                              SubtopicService subtopicService, TopicService topicService,
                              LlmSettingsService llmSettingsService, ExplanationGenerator explanationGenerator,
                              CurrentUser currentUser, AiGuard aiGuard) {
        this.aiGuard = aiGuard;
        this.sharedExplanationRepository = sharedExplanationRepository;
        this.itemService = itemService;
        this.subtopicService = subtopicService;
        this.topicService = topicService;
        this.llmSettingsService = llmSettingsService;
        this.explanationGenerator = explanationGenerator;
        this.currentUser = currentUser;
    }

    /** The saved explanation of the question; never calls the AI. */
    @Transactional(readOnly = true)
    public ExplanationResponse getExplanation(Long questionId) {
        StudyItemEntity question = itemService.findOwnedItem(questionId);
        return sharedExplanationRepository.findByExplanationKey(computeExplanationKey(question))
                .map(explanation -> toResponse(questionId, explanation))
                .orElseThrow(() -> new NoSuchElementException("Question " + questionId + " has no explanation yet"));
    }

    /** The saved explanation, or, when there is none, one written by the AI now and saved for everyone. */
    public ExplanationResponse findOrCreateExplanation(Long questionId) {
        StudyItemEntity question = itemService.findOwnedItem(questionId);
        QuestionContext context = new QuestionContext(
                topicService.findOwnedTopic(question.getTopicId()).getName(),
                subtopicService.findOwnedSubtopic(question.getSubtopicId()).getName(), readQuestionText(question));
        return toResponse(questionId, findOrCreateSharedExplanation(context, question.getTopicId()).explanation());
    }

    /**
     * Writes the explanation for this topic and question text with the AI unless one is saved. Returns true when
     * it had to call the AI. Used to pre-fill the catalog's questions.
     */
    public boolean writeExplanationIfMissing(QuestionContext context) {
        return findOrCreateSharedExplanation(context, null).created();
    }

    private record FoundExplanation(SharedExplanationEntity explanation, boolean created) {
    }

    private FoundExplanation findOrCreateSharedExplanation(QuestionContext context, Long topicId) {
        String key = ExplanationKeys.of(context.topicName(), context.question());
        SharedExplanationEntity saved = sharedExplanationRepository.findByExplanationKey(key).orElse(null);
        if (saved != null) {
            return new FoundExplanation(saved, false);
        }
        ImportLlmSettings settings = llmSettingsService.findImportSettings(currentUser.getUserId());
        if (!settings.enabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "AI is turned off in Settings");
        }
        generationLock.lock();
        try {
            SharedExplanationEntity savedMeanwhile = sharedExplanationRepository.findByExplanationKey(key).orElse(null);
            if (savedMeanwhile != null) {
                return new FoundExplanation(savedMeanwhile, false);
            }
            aiGuard.use(AiFeature.EXPLANATIONS, topicId);
            Answered answer = callLlm(settings.connection(), context);
            return new FoundExplanation(sharedExplanationRepository.save(new SharedExplanationEntity(key,
                    answer.explanation().json(), answer.by().provider(), answer.by().model())), true);
        } finally {
            generationLock.unlock();
        }
    }

    /** Admin only: removes the saved explanation, so the next time the question is opened it is written again. */
    @Transactional
    public void deleteExplanation(Long questionId) {
        currentUser.requireAdmin("remove a saved explanation");
        StudyItemEntity question = itemService.findOwnedItem(questionId);
        sharedExplanationRepository.deleteByExplanationKey(computeExplanationKey(question));
    }

    private record Answered(GeneratedExplanation explanation, LlmConnectionSettings by) {
    }

    private Answered callLlm(LlmConnectionSettings connection, QuestionContext context) {
        try {
            LlmClient client = llmSettingsService.createClient(connection);
            GeneratedExplanation explanation = explanationGenerator.generateExplanation(client, context);
            return new Answered(explanation, client.answeredBy(connection));
        } catch (LlmException exception) {
            HttpStatus status = exception.getReason() == LlmException.Reason.CONFIGURATION
                    ? HttpStatus.CONFLICT
                    : HttpStatus.FAILED_DEPENDENCY;
            throw new ResponseStatusException(status, exception.getMessage());
        }
    }

    /** Same topic name and question text (ignoring case and spacing) means the same explanation. */
    private String computeExplanationKey(StudyItemEntity question) {
        String topicName = topicService.findOwnedTopic(question.getTopicId()).getName();
        return ExplanationKeys.of(topicName, readQuestionText(question));
    }

    private static String readQuestionText(StudyItemEntity question) {
        String text = ItemContent.toPlainText(question.getQuestionHtml());
        return text != null ? text : question.getTitle();
    }

    private ExplanationResponse toResponse(Long questionId, SharedExplanationEntity explanation) {
        return new ExplanationResponse(questionId, ExplanationGenerator.readStored(explanation.getContent()),
                explanation.getLlmProvider(), explanation.getLlmModel(), explanation.getUpdatedAt());
    }
}
