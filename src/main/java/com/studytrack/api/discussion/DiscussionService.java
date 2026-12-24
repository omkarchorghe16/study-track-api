package com.studytrack.api.discussion;

import com.studytrack.api.ai.AiFeature;
import com.studytrack.api.ai.AiGuard;
import com.studytrack.api.discussion.DiscussionDtos.DiscussionResponse;
import com.studytrack.api.discussion.DiscussionDtos.MessageResponse;
import com.studytrack.api.discussion.DiscussionDtos.SendMessageRequest;
import com.studytrack.api.discussion.DiscussionMessageEntity.Role;
import com.studytrack.api.item.ItemService;
import com.studytrack.api.item.StudyItemEntity;
import com.studytrack.api.llm.LlmClient;
import com.studytrack.api.llm.LlmDtos.LlmExtractionResult;
import com.studytrack.api.llm.LlmException;
import com.studytrack.api.llm.LlmSettingsService;
import com.studytrack.api.llm.LlmSettingsService.ImportLlmSettings;
import com.studytrack.api.subtopic.SubtopicEntity;
import com.studytrack.api.subtopic.SubtopicService;
import com.studytrack.api.topic.TopicService;
import com.studytrack.api.user.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.HtmlUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;

/** Chat with the AI about a question or a subtopic, limited to a number of messages per 24 hours. */
@Service
public class DiscussionService {
    private final DiscussionMessageRepository messageRepository;
    private final ItemService itemService;
    private final SubtopicService subtopicService;
    private final TopicService topicService;
    private final LlmSettingsService llmSettingsService;
    private final CurrentUser currentUser;
    private final long dailyLimit;
    private final AiGuard aiGuard;

    public DiscussionService(DiscussionMessageRepository messageRepository, ItemService itemService,
                             SubtopicService subtopicService, TopicService topicService,
                             LlmSettingsService llmSettingsService, CurrentUser currentUser,
                             @Value("${app.discussion.daily-limit:30}") long dailyLimit, AiGuard aiGuard) {
        this.aiGuard = aiGuard;
        this.messageRepository = messageRepository;
        this.itemService = itemService;
        this.subtopicService = subtopicService;
        this.topicService = topicService;
        this.llmSettingsService = llmSettingsService;
        this.currentUser = currentUser;
        this.dailyLimit = dailyLimit;
    }

    public DiscussionResponse readDiscussion(Long itemId, Long subtopicId) {
        requireOneSubject(itemId, subtopicId);
        describeMaterial(itemId, subtopicId);
        return toResponse(findHistory(itemId, subtopicId), List.of());
    }

    /** Not transactional: the AI call must not hold a database connection. */
    public DiscussionResponse sendMessage(SendMessageRequest request) {
        requireOneSubject(request.itemId(), request.subtopicId());
        String material = describeMaterial(request.itemId(), request.subtopicId());
        ImportLlmSettings settings = llmSettingsService.findImportSettings(currentUser.getUserId());
        if (!settings.enabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "AI is turned off in Settings");
        }
        if (countRemaining() == 0) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "You have used all " + dailyLimit + " AI messages of the last 24 hours");
        }
        aiGuard.use(AiFeature.CHAT, topicOf(request.itemId(), request.subtopicId()));
        List<DiscussionMessageEntity> history = findHistory(request.itemId(), request.subtopicId());
        String message = request.message().strip();
        // Saved before the call so that messages sent at the same moment also count; removed if the call fails.
        DiscussionMessageEntity question = messageRepository.save(new DiscussionMessageEntity(currentUser.getUserId(),
                request.itemId(), request.subtopicId(), Role.USER, message, null));
        String reply;
        List<String> suggestions;
        String answeredModel;
        try {
            LlmClient client = llmSettingsService.createClient(settings.connection());
            LlmExtractionResult result = client.extract(DiscussionPrompt.buildRequest(material, history, message));
            reply = DiscussionPrompt.readReply(result.text());
            suggestions = DiscussionPrompt.readSuggestions(result.text());
            answeredModel = client.answeredBy(settings.connection()).model();
        } catch (LlmException exception) {
            messageRepository.delete(question);
            throw toStatus(exception);
        } catch (RuntimeException exception) {
            messageRepository.delete(question);
            throw exception;
        }
        messageRepository.save(new DiscussionMessageEntity(currentUser.getUserId(), request.itemId(),
                request.subtopicId(), Role.ASSISTANT, reply, answeredModel));
        return toResponse(findHistory(request.itemId(), request.subtopicId()), suggestions);
    }

    /** Appends an AI reply about a question to that question's notes. */
    public void saveReplyToNotes(Long messageId) {
        DiscussionMessageEntity message = messageRepository.findById(messageId)
                .filter(each -> each.getUserId() == currentUser.getUserId())
                .orElseThrow(() -> new NoSuchElementException("Message " + messageId + " not found"));
        if (message.getRole() != Role.ASSISTANT || message.getQuestionId() == null) {
            throw new IllegalArgumentException("Only an AI reply about a question can be saved to its notes");
        }
        String text = HtmlUtils.htmlEscape(message.getContent()).replace("\n", "<br>");
        itemService.appendNotes(message.getQuestionId(), "<p><strong>From the AI discussion</strong></p><p>" + text + "</p>");
    }

    private static void requireOneSubject(Long itemId, Long subtopicId) {
        if ((itemId == null) == (subtopicId == null)) {
            throw new IllegalArgumentException("Give either itemId or subtopicId");
        }
    }

    /** What is being discussed, as text for the prompt; fails with 404 when it is not the current user's. */
    private String describeMaterial(Long itemId, Long subtopicId) {
        if (itemId != null) {
            StudyItemEntity item = itemService.findOwnedItem(itemId);
            SubtopicEntity subtopic = subtopicService.findOwnedSubtopic(item.getSubtopicId());
            String answer = item.getAnswerPlain() == null ? "(no answer yet)" : item.getAnswerPlain();
            return "Topic: " + topicService.findOwnedTopic(item.getTopicId()).getName() + "\nSubtopic: "
                    + subtopic.getName() + "\nQuestion: " + item.getTitle() + "\nStored answer: " + answer;
        }
        SubtopicEntity subtopic = subtopicService.findOwnedSubtopic(subtopicId);
        return "Topic: " + topicService.findOwnedTopic(subtopic.getTopicId()).getName() + "\nSubtopic: " + subtopic.getName();
    }

    private Long topicOf(Long itemId, Long subtopicId) {
        return itemId != null ? itemService.findOwnedItem(itemId).getTopicId()
                : subtopicService.findOwnedSubtopic(subtopicId).getTopicId();
    }

    private List<DiscussionMessageEntity> findHistory(Long itemId, Long subtopicId) {
        return itemId != null
                ? messageRepository.findByUserIdAndQuestionIdOrderByIdAsc(currentUser.getUserId(), itemId)
                : messageRepository.findByUserIdAndSubtopicIdOrderByIdAsc(currentUser.getUserId(), subtopicId);
    }

    private long countRemaining() {
        long used = messageRepository.countByUserIdAndRoleAndCreatedAtAfter(currentUser.getUserId(), Role.USER,
                Instant.now().minus(Duration.ofHours(24)));
        return Math.max(0, dailyLimit - used);
    }

    private DiscussionResponse toResponse(List<DiscussionMessageEntity> messages, List<String> suggestions) {
        return new DiscussionResponse(messages.stream()
                .map(each -> new MessageResponse(each.getId(), each.getRole().name(), each.getContent(),
                        each.getLlmModel(), each.getCreatedAt()))
                .toList(), countRemaining(), suggestions);
    }

    /** The provider messages talk about documents, so the user gets one that fits a chat. */
    private static ResponseStatusException toStatus(LlmException exception) {
        return switch (exception.getReason()) {
            case CONFIGURATION -> new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
            case UNAVAILABLE -> new ResponseStatusException(HttpStatus.FAILED_DEPENDENCY, exception.getMessage());
            default -> new ResponseStatusException(HttpStatus.FAILED_DEPENDENCY,
                    "The AI could not answer that. Try rephrasing your question.");
        };
    }
}
