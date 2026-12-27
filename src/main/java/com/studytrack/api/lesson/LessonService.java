package com.studytrack.api.lesson;

import com.studytrack.api.ai.AiFeature;
import com.studytrack.api.ai.AiGuard;
import com.studytrack.api.ai.AiPromptService;
import com.studytrack.api.item.ItemContent;
import com.studytrack.api.lesson.LessonDtos.LessonResponse;
import com.studytrack.api.llm.LlmClient;
import com.studytrack.api.llm.LlmDtos.LlmConnectionSettings;
import com.studytrack.api.llm.LlmException;
import com.studytrack.api.llm.LlmSettingsService;
import com.studytrack.api.llm.LlmSettingsService.ImportLlmSettings;
import com.studytrack.api.subtopic.SubtopicEntity;
import com.studytrack.api.subtopic.SubtopicService;
import com.studytrack.api.topic.TopicService;
import com.studytrack.api.user.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

/**
 * What a learner reads about a topic or subtopic before its questions. The AI writes it once, as the admin's prompt
 * says; it is saved for all users under the topic's and subtopic's names, so the AI is not asked again. Calls run one
 * at a time and outside any database transaction. Problems the user can act on are 4xx with a message to show: 409
 * when AI is off or has no API key, 424 when the provider failed or gave no usable answer.
 */
@Service
public class LessonService {
    private final SharedLessonRepository sharedLessonRepository;
    private final LessonGenerator lessonGenerator;
    private final AiPromptService aiPromptService;
    private final AiGuard aiGuard;
    private final LlmSettingsService llmSettingsService;
    private final TopicService topicService;
    private final SubtopicService subtopicService;
    private final CurrentUser currentUser;
    private final ReentrantLock generationLock = new ReentrantLock();

    public LessonService(SharedLessonRepository sharedLessonRepository, LessonGenerator lessonGenerator,
                         AiPromptService aiPromptService, AiGuard aiGuard, LlmSettingsService llmSettingsService,
                         TopicService topicService, SubtopicService subtopicService, CurrentUser currentUser) {
        this.sharedLessonRepository = sharedLessonRepository;
        this.lessonGenerator = lessonGenerator;
        this.aiPromptService = aiPromptService;
        this.aiGuard = aiGuard;
        this.llmSettingsService = llmSettingsService;
        this.topicService = topicService;
        this.subtopicService = subtopicService;
        this.currentUser = currentUser;
    }

    /** What a lesson is about; {@code subtopicNames} is empty for the topic as a whole. */
    private record Subject(Long topicId, Long subtopicId, String topicName, List<String> subtopicNames) {
        /** The same names, ignoring case and spacing, mean the same lesson. */
        String key() {
            return ItemContent.computeContentHash(topicName + " > " + String.join(" > ", subtopicNames), null);
        }
    }

    /** The saved lesson; never calls the AI. */
    public LessonResponse getLesson(Long topicId, Long subtopicId) {
        Subject subject = findSubject(topicId, subtopicId);
        return sharedLessonRepository.findByLessonKey(subject.key()).map(lesson -> toResponse(subject, lesson))
                .orElseThrow(() -> new NoSuchElementException("No explanation is saved yet"));
    }

    /**
     * The saved lesson, or one written by the AI now. With {@code rewrite} (admin only) it is always written, and the
     * saved one is replaced only once the new one is there.
     */
    public LessonResponse findOrCreateLesson(Long topicId, Long subtopicId, boolean rewrite) {
        if (rewrite) {
            currentUser.requireAdmin("rewrite a saved explanation");
        }
        Subject subject = findSubject(topicId, subtopicId);
        Optional<SharedLessonEntity> saved = sharedLessonRepository.findByLessonKey(subject.key());
        if (saved.isPresent() && !rewrite) {
            return toResponse(subject, saved.get());
        }
        ImportLlmSettings settings = llmSettingsService.findImportSettings(currentUser.getUserId());
        if (!settings.enabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "AI is turned off in Settings");
        }
        generationLock.lock();
        try {
            // Someone else may have had it written while this call waited.
            Optional<SharedLessonEntity> current = sharedLessonRepository.findByLessonKey(subject.key());
            if (current.isPresent() && !rewrite) {
                return toResponse(subject, current.get());
            }
            aiGuard.use(AiFeature.LESSONS, topicId);
            return toResponse(subject, writeLesson(subject, settings.connection(),
                    current.orElseGet(() -> new SharedLessonEntity(subject.key()))));
        } finally {
            generationLock.unlock();
        }
    }

    private SharedLessonEntity writeLesson(Subject subject, LlmConnectionSettings connection, SharedLessonEntity lesson) {
        String prompt = aiPromptService.readContent(AiPromptService.SUBTOPIC_LESSON);
        try {
            LlmClient client = llmSettingsService.createClient(connection);
            String content = lessonGenerator.generateLesson(client,
                    LessonPrompt.buildRequest(prompt, subject.topicName(), subject.subtopicNames()));
            LlmConnectionSettings by = client.answeredBy(connection);
            lesson.write(content, by.provider(), by.model());
        } catch (LlmException exception) {
            HttpStatus status = exception.getReason() == LlmException.Reason.CONFIGURATION
                    ? HttpStatus.CONFLICT
                    : HttpStatus.FAILED_DEPENDENCY;
            throw new ResponseStatusException(status, exception.getMessage());
        }
        return sharedLessonRepository.save(lesson);
    }

    private Subject findSubject(Long topicId, Long subtopicId) {
        String topicName = topicService.findOwnedTopic(topicId).getName();
        LinkedList<String> names = new LinkedList<>();
        for (Long id = subtopicId; id != null; ) {
            SubtopicEntity subtopic = subtopicService.findOwnedSubtopic(id);
            if (!subtopic.getTopicId().equals(topicId)) {
                throw new NoSuchElementException("Subtopic " + subtopicId + " not found in this topic");
            }
            names.addFirst(subtopic.getName());
            id = subtopic.getParentId();
        }
        return new Subject(topicId, subtopicId, topicName, List.copyOf(names));
    }

    private static LessonResponse toResponse(Subject subject, SharedLessonEntity lesson) {
        return new LessonResponse(subject.topicId(), subject.subtopicId(), LessonGenerator.readStored(lesson.getContent()),
                lesson.getLlmProvider(), lesson.getLlmModel(), lesson.getUpdatedAt());
    }
}
