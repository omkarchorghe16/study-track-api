package com.studytrack.api.lesson;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.studytrack.api.ai.AiPromptService;
import com.studytrack.api.catalog.CatalogTopicIndexService;
import com.studytrack.api.config.JobMetrics;
import com.studytrack.api.lesson.LessonDtos.LessonResponse;
import com.studytrack.api.lesson.LessonDtos.LessonState;
import com.studytrack.api.lesson.LessonDtos.LessonStatusResponse;
import com.studytrack.api.llm.LlmClient;
import com.studytrack.api.llm.LlmDtos.LlmConnectionSettings;
import com.studytrack.api.llm.LlmException;
import com.studytrack.api.llm.LlmSettingsService;
import com.studytrack.api.llm.LlmSettingsService.ImportLlmSettings;
import com.studytrack.api.subtopic.SubtopicEntity;
import com.studytrack.api.subtopic.SubtopicService;
import com.studytrack.api.topic.TopicEntity;
import com.studytrack.api.topic.TopicService;
import com.studytrack.api.user.CurrentUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.LinkedList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What a learner reads about a topic or subtopic before its questions. The AI writes it once, as the admin's prompt
 * says; it is saved for all users ({@link LessonKeys}), so the AI is not asked again. It is written in
 * the background, outside any request and database transaction, so the learner can go elsewhere meanwhile. What is being
 * written and what failed is kept in memory: a restart ends it, and the learner asks again.
 */
@Service
public class LessonService {
    private static final Logger log = LoggerFactory.getLogger(LessonService.class);
    private static final Duration PROBLEM_SHOWN_FOR = Duration.ofMinutes(30);
    private static final int MOST_PROBLEMS = 1000;

    private final SharedLessonRepository sharedLessonRepository;
    private final LessonGenerator lessonGenerator;
    private final AiPromptService aiPromptService;
    private final LlmSettingsService llmSettingsService;
    private final TopicService topicService;
    private final SubtopicService subtopicService;
    private final CatalogTopicIndexService catalogTopicIndexService;
    private final CurrentUser currentUser;
    private final JobMetrics jobMetrics;
    private final TaskExecutor executor;

    /** Keys of the lessons that are being written or wait for their turn. */
    private final Set<String> writing = ConcurrentHashMap.newKeySet();
    private final Cache<String, String> problemsByKey = Caffeine.newBuilder()
            .maximumSize(MOST_PROBLEMS).expireAfterWrite(PROBLEM_SHOWN_FOR).build();

    public LessonService(SharedLessonRepository sharedLessonRepository, LessonGenerator lessonGenerator,
                         AiPromptService aiPromptService, LlmSettingsService llmSettingsService,
                         TopicService topicService, SubtopicService subtopicService,
                         CatalogTopicIndexService catalogTopicIndexService, CurrentUser currentUser,
                         JobMetrics jobMetrics, @Qualifier(LessonConfiguration.LESSON_EXECUTOR) TaskExecutor executor) {
        this.sharedLessonRepository = sharedLessonRepository;
        this.lessonGenerator = lessonGenerator;
        this.aiPromptService = aiPromptService;
        this.llmSettingsService = llmSettingsService;
        this.topicService = topicService;
        this.subtopicService = subtopicService;
        this.catalogTopicIndexService = catalogTopicIndexService;
        this.currentUser = currentUser;
        this.jobMetrics = jobMetrics;
        this.executor = executor;
    }

    /** What a lesson is about; {@code subtopicNames} is empty for the topic as a whole. */
    private record Subject(Long topicId, Long subtopicId, Long catalogTopicId, String topicName,
                           List<String> subtopicNames) {
        String key() {
            return LessonKeys.of(catalogTopicId, topicName, subtopicNames);
        }
    }

    /** The saved lesson and whether one is being written; never calls the AI. */
    public LessonStatusResponse getLesson(Long topicId, Long subtopicId) {
        return readStatus(findSubject(topicId, subtopicId));
    }

    /**
     * Starts writing the lesson, unless one is saved or already being written. With {@code rewrite} (admin only) it is
     * written again, and the saved one is replaced only once the new one is there. Fails with 409 when AI is off or has
     * no API key; what goes wrong later is the status's problem.
     */
    public LessonStatusResponse startLesson(Long topicId, Long subtopicId, boolean rewrite) {
        if (rewrite) {
            currentUser.requireAdmin("rewrite a saved explanation");
        }
        Subject subject = findSubject(topicId, subtopicId);
        String key = subject.key();
        if (!rewrite && sharedLessonRepository.findByLessonKey(key).isPresent()) {
            return readStatus(subject);
        }
        ImportLlmSettings settings = llmSettingsService.findImportSettings(currentUser.getUserId());
        if (!settings.enabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "AI is turned off in Settings");
        }
        LlmClient client = createClient(settings.connection());
        if (writing.add(key)) {
            problemsByKey.invalidate(key);
            try {
                executor.execute(() -> runWriting(subject, client, settings.connection(), rewrite));
            } catch (TaskRejectedException exception) {
                writing.remove(key);
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Too many explanations are waiting to be written. Try again in a few minutes", exception);
            }
        }
        return readStatus(subject);
    }

    private LlmClient createClient(LlmConnectionSettings connection) {
        try {
            return llmSettingsService.createClient(connection);
        } catch (LlmException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
    }

    private void runWriting(Subject subject, LlmClient client, LlmConnectionSettings connection, boolean rewrite) {
        long startedAt = System.nanoTime();
        String key = subject.key();
        JobMetrics.Result result = JobMetrics.Result.FAILED;
        try {
            Optional<SharedLessonEntity> saved = sharedLessonRepository.findByLessonKey(key);
            // An earlier job may have finished between the request's look at what is saved and this job's start.
            if (saved.isEmpty() || rewrite) {
                writeLesson(subject, client, connection, saved.orElseGet(() -> new SharedLessonEntity(key)));
            }
            result = JobMetrics.Result.COMPLETED;
        } catch (LlmException exception) {
            log.warn("The AI wrote no lesson: topicId={} subtopicId={} reason={}", subject.topicId(), subject.subtopicId(),
                    exception.getReason());
            problemsByKey.put(key, exception.getMessage());
        } catch (RuntimeException exception) {
            log.error("Writing a lesson failed: topicId={} subtopicId={}", subject.topicId(), subject.subtopicId(), exception);
            problemsByKey.put(key, "An unexpected error stopped it");
        } finally {
            // Last, so that whoever sees it is no longer being written also sees how it ended.
            writing.remove(key);
            jobMetrics.recordJob(JobMetrics.Job.LESSON, result, startedAt);
        }
    }

    private void writeLesson(Subject subject, LlmClient client, LlmConnectionSettings connection, SharedLessonEntity lesson) {
        String prompt = aiPromptService.readContent(AiPromptService.SUBTOPIC_LESSON);
        Optional<String> roleName = Optional.ofNullable(subject.catalogTopicId())
                .flatMap(catalogTopicIndexService::findRoleName);
        String content = lessonGenerator.generateLesson(client,
                LessonPrompt.buildRequest(prompt, roleName, subject.topicName(), subject.subtopicNames()));
        LlmConnectionSettings by = client.answeredBy(connection);
        lesson.write(content, by.provider(), by.model());
        sharedLessonRepository.save(lesson);
    }

    private LessonStatusResponse readStatus(Subject subject) {
        String key = subject.key();
        // Read before the lesson: a job that ends in between then looks unfinished, never as if nothing was written.
        boolean isWriting = writing.contains(key);
        String problem = isWriting ? null : problemsByKey.getIfPresent(key);
        LessonResponse lesson = sharedLessonRepository.findByLessonKey(key).map(saved -> toResponse(subject, saved)).orElse(null);
        LessonState state;
        if (isWriting) {
            state = LessonState.WRITING;
        } else if (problem != null) {
            state = LessonState.FAILED;
        } else {
            state = lesson == null ? LessonState.NONE : LessonState.READY;
        }
        return new LessonStatusResponse(state, lesson, problem);
    }

    private Subject findSubject(Long topicId, Long subtopicId) {
        TopicEntity topic = topicService.findOwnedTopic(topicId);
        LinkedList<String> names = new LinkedList<>();
        for (Long id = subtopicId; id != null; ) {
            SubtopicEntity subtopic = subtopicService.findOwnedSubtopic(id);
            if (!subtopic.getTopicId().equals(topicId)) {
                throw new NoSuchElementException("Subtopic " + subtopicId + " not found in this topic");
            }
            names.addFirst(subtopic.getName());
            id = subtopic.getParentId();
        }
        return new Subject(topicId, subtopicId, topic.getCatalogTopicId(), topic.getName(), List.copyOf(names));
    }

    private static LessonResponse toResponse(Subject subject, SharedLessonEntity lesson) {
        return new LessonResponse(subject.topicId(), subject.subtopicId(), LessonGenerator.readStored(lesson.getContent()),
                lesson.getLlmProvider(), lesson.getLlmModel(), lesson.getUpdatedAt());
    }
}
