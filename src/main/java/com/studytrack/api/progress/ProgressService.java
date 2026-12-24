package com.studytrack.api.progress;

import com.studytrack.api.progress.ProgressDtos.AnswerResponse;
import com.studytrack.api.progress.ProgressDtos.AnswerRequest;
import java.time.Duration;
import com.studytrack.api.config.StudyCalendar;
import com.studytrack.api.item.ItemDtos.ItemProgressResponse;
import com.studytrack.api.item.ItemService;
import com.studytrack.api.item.ItemStatus;
import com.studytrack.api.item.StudyItemEntity;
import com.studytrack.api.item.StudyItemEntity;
import com.studytrack.api.progress.ProgressDtos.DueItemResponse;
import com.studytrack.api.progress.ProgressDtos.DueItemsResponse;
import com.studytrack.api.progress.ProgressDtos.ResumeResponse;
import com.studytrack.api.progress.ProgressDtos.ReviewRequest;
import com.studytrack.api.progress.ProgressDtos.ReviewResponse;
import com.studytrack.api.progress.ProgressDtos.SaveSessionRequest;
import com.studytrack.api.progress.ProgressDtos.SubtopicCompletionResponse;
import com.studytrack.api.progress.ProgressDtos.UpdateItemProgressRequest;
import com.studytrack.api.progress.ReviewScheduler.ScheduledReview;
import com.studytrack.api.topic.TopicEntity;
import com.studytrack.api.topic.TopicService;
import com.studytrack.api.subtopic.SubtopicEntity;
import com.studytrack.api.subtopic.SubtopicService;
import com.studytrack.api.user.CurrentUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Item status, subtopic completion, flashcard reviews and the "continue where you left off" pointer. */
@Service
public class ProgressService {
    private final ItemProgressRepository itemProgressRepository;
    private final SubtopicProgressRepository subtopicProgressRepository;
    private final ReviewLogRepository reviewLogRepository;
    private final QuestionAnswerRepository questionAnswerRepository;
    private final StudySessionRepository studySessionRepository;
    private final ReviewScheduler reviewScheduler;
    private final ItemService itemService;
    private final SubtopicService subtopicService;
    private final TopicService topicService;
    private final StudyCalendar studyCalendar;
    private final CurrentUser currentUser;

    public ProgressService(ItemProgressRepository itemProgressRepository,
                           SubtopicProgressRepository subtopicProgressRepository, ReviewLogRepository reviewLogRepository,
                           QuestionAnswerRepository questionAnswerRepository,
                           StudySessionRepository studySessionRepository, ReviewScheduler reviewScheduler,
                           ItemService itemService, SubtopicService subtopicService, TopicService topicService,
                           StudyCalendar studyCalendar, CurrentUser currentUser) {
        this.itemProgressRepository = itemProgressRepository;
        this.subtopicProgressRepository = subtopicProgressRepository;
        this.reviewLogRepository = reviewLogRepository;
        this.questionAnswerRepository = questionAnswerRepository;
        this.studySessionRepository = studySessionRepository;
        this.reviewScheduler = reviewScheduler;
        this.itemService = itemService;
        this.subtopicService = subtopicService;
        this.topicService = topicService;
        this.studyCalendar = studyCalendar;
        this.currentUser = currentUser;
    }

    @Transactional
    public ItemProgressResponse updateItemProgress(Long itemId, UpdateItemProgressRequest request) {
        StudyItemEntity item = itemService.findOwnedItem(itemId);
        ItemProgressEntity progress = findOrCreateProgress(item.getId());
        if (request.status() != null) {
            progress.setStatus(request.status());
        }
        if (request.confidence() != null) {
            progress.setConfidence(request.confidence() == 0 ? null : request.confidence().shortValue());
        }
        if (request.bookmarked() != null) {
            progress.setBookmarked(request.bookmarked());
        }
        return toResponse(itemProgressRepository.save(progress));
    }

    @Transactional
    public SubtopicCompletionResponse markSubtopicComplete(Long subtopicId) {
        return setSubtopicCompletion(subtopicId, studyCalendar.now());
    }

    @Transactional
    public SubtopicCompletionResponse unmarkSubtopicComplete(Long subtopicId) {
        return setSubtopicCompletion(subtopicId, null);
    }

    /** Keeps the answer; a right one completes the question, a wrong one leaves it to be learnt. */
    @Transactional
    public AnswerResponse recordAnswer(Long itemId, AnswerRequest request) {
        StudyItemEntity item = itemService.findOwnedItem(itemId);
        boolean multipleChoice = item.getCorrectOption() != null;
        if (multipleChoice ? request.chosenOption() == null : request.correct() == null) {
            throw new IllegalArgumentException(
                    multipleChoice ? "Choose an option" : "Say whether your answer was correct");
        }
        boolean correct = multipleChoice
                ? request.chosenOption().equals(item.getCorrectOption())
                : request.correct();
        Integer chosen = multipleChoice ? request.chosenOption() : null;
        Instant answeredAt = studyCalendar.now();
        questionAnswerRepository.save(
                new QuestionAnswerEntity(currentUser.getUserId(), item.getId(), correct, chosen, answeredAt));
        ItemProgressEntity progress = findOrCreateProgress(item.getId());
        progress.setStatus(correct ? ItemStatus.DONE : ItemStatus.LEARNING);
        itemProgressRepository.save(progress);
        return new AnswerResponse(item.getId(), correct, chosen, answeredAt, progress.getStatus());
    }

    /** Logs a flashcard rating and schedules the next review with {@link ReviewScheduler}. */
    @Transactional
    public ReviewResponse recordReview(ReviewRequest request) {
        StudyItemEntity item = itemService.findOwnedItem(request.itemId());
        long userId = currentUser.getUserId();
        Instant reviewedAt = studyCalendar.now();
        ItemProgressEntity progress = findOrCreateProgress(item.getId());
        int earlierSuccessRun = countSuccessRun(reviewLogRepository.findLatestResults(userId, item.getId(),
                PageRequest.of(0, ReviewScheduler.SUCCESSES_FOR_DONE - 1)));
        ScheduledReview scheduled = reviewScheduler.scheduleReview(request.result(), earlierSuccessRun,
                progress.getStatus(), progress.getEase(), previousDays(progress.getIntervalDays(),
                        progress.getLastReviewedAt(), progress.getNextReviewAt()), reviewedAt);
        progress.schedule(scheduled.ease(), (int) scheduled.intervalDays());
        progress.recordReview(reviewedAt, scheduled.nextReviewAt());
        progress.setStatus(scheduled.status());
        reviewLogRepository.save(new ReviewLogEntity(userId, item.getId(), request.result(), reviewedAt));
        ItemProgressEntity saved = itemProgressRepository.save(progress);
        return new ReviewResponse(item.getId(), request.result(), reviewedAt, scheduled.intervalDays(),
                toResponse(saved));
    }

    /** Flashcards of the topic due today (in {@code app.time-zone}), overdue first, then new items. */
    @Transactional(readOnly = true)
    public DueItemsResponse listDueItems(Long topicId, int limit) {
        TopicEntity topic = topicService.findOwnedTopic(topicId);
        long userId = currentUser.getUserId();
        Instant dueBefore = studyCalendar.startOfTomorrow();
        List<DueItemResponse> items = itemProgressRepository
                .findDueItems(topic.getId(), userId, dueBefore, PageRequest.of(0, limit)).stream()
                .map(this::toDueItem)
                .toList();
        ItemProgressRepository.TopicDueCount counts = countDueItemsByTopic().get(topic.getId());
        long dueCount = counts == null ? 0 : counts.getDueCount();
        long newCount = counts == null ? 0 : counts.getNewCount();
        return new DueItemsResponse(topic.getId(), dueCount, newCount, items);
    }

    /** Items reviewed before gaps were stored still have their two dates. */
    private static long previousDays(int stored, Instant lastReviewedAt, Instant nextReviewAt) {
        if (stored > 0 || lastReviewedAt == null || nextReviewAt == null) {
            return stored;
        }
        return Math.max(0, Duration.between(lastReviewedAt, nextReviewAt).toDays());
    }

    /** Due and new flashcard counts per topic id; topics with neither are missing. */
    @Transactional(readOnly = true)
    public Map<Long, ItemProgressRepository.TopicDueCount> countDueItemsByTopic() {
        return itemProgressRepository.countDueItemsByTopic(currentUser.getUserId(), studyCalendar.startOfTomorrow())
                .stream()
                .collect(Collectors.toMap(ItemProgressRepository.TopicDueCount::getTopicId, Function.identity()));
    }

    /** Days (in {@code app.time-zone}) of the user's reviews from {@code firstDay} on, one entry per review. */
    @Transactional(readOnly = true)
    public List<LocalDate> listReviewDays(LocalDate firstDay) {
        return reviewLogRepository.findReviewTimes(currentUser.getUserId(), studyCalendar.startOfDay(firstDay))
                .stream()
                .map(studyCalendar::toDate)
                .toList();
    }

    /** The topic's resume point, or the most recently used topic's when {@code topicId} is null. */
    @Transactional(readOnly = true)
    public Optional<ResumeResponse> findResumePoint(Long topicId) {
        long userId = currentUser.getUserId();
        Optional<StudySessionEntity> session = topicId == null
                ? studySessionRepository.findFirstByUserIdOrderByUpdatedAtDescIdDesc(userId)
                : studySessionRepository.findByUserIdAndTopicId(userId,
                topicService.findOwnedTopic(topicId).getId());
        return session.map(this::toResumeResponse);
    }

    @Transactional
    public ResumeResponse saveResumePoint(SaveSessionRequest request) {
        TopicEntity topic = topicService.findOwnedTopic(request.topicId());
        Long subtopicId = request.subtopicId();
        if (request.itemId() != null) {
            StudyItemEntity item = itemService.findOwnedItem(request.itemId());
            if (subtopicId != null && !subtopicId.equals(item.getSubtopicId())) {
                throw new IllegalArgumentException("Item " + item.getId() + " is not in subtopic " + subtopicId);
            }
            subtopicId = item.getSubtopicId();
        }
        if (subtopicId != null && !subtopicService.findOwnedSubtopic(subtopicId).getTopicId().equals(topic.getId())) {
            throw new IllegalArgumentException("Subtopic " + subtopicId + " belongs to another topic");
        }
        long userId = currentUser.getUserId();
        StudySessionEntity session = studySessionRepository.findByUserIdAndTopicId(userId, topic.getId())
                .orElseGet(() -> new StudySessionEntity(userId, topic.getId()));
        session.moveTo(subtopicId, request.itemId(), studyCalendar.now());
        return toResumeResponse(studySessionRepository.save(session));
    }

    private SubtopicCompletionResponse setSubtopicCompletion(Long subtopicId, Instant completedAt) {
        SubtopicEntity subtopic = subtopicService.findOwnedSubtopic(subtopicId);
        long userId = currentUser.getUserId();
        SubtopicProgressEntity progress = subtopicProgressRepository.findByUserIdAndSubtopicId(userId, subtopic.getId())
                .orElseGet(() -> new SubtopicProgressEntity(userId, subtopic.getId()));
        progress.setCompletedAt(completedAt);
        SubtopicProgressEntity saved = subtopicProgressRepository.save(progress);
        return new SubtopicCompletionResponse(saved.getSubtopicId(), saved.isCompleted(), saved.getCompletedAt());
    }

    private ItemProgressEntity findOrCreateProgress(Long itemId) {
        long userId = currentUser.getUserId();
        return itemProgressRepository.findByUserIdAndItemId(userId, itemId)
                .orElseGet(() -> new ItemProgressEntity(userId, itemId));
    }

    private static int countSuccessRun(List<ReviewResult> latestResults) {
        int run = 0;
        for (ReviewResult result : latestResults) {
            if (!result.isSuccess()) {
                break;
            }
            run++;
        }
        return run;
    }

    /** Subtopic and item are dropped if they were deleted or no longer belong to the user. */
    private ResumeResponse toResumeResponse(StudySessionEntity session) {
        TopicEntity topic = topicService.findOwnedTopic(session.getTopicId());
        SubtopicEntity subtopic = findSubtopicOrNull(session.getLastSubtopicId());
        StudyItemEntity item = subtopic == null ? null : findItemOrNull(session.getLastItemId());
        return new ResumeResponse(topic.getId(), topic.getName(), topic.getIcon(),
                subtopic == null ? null : subtopic.getId(), subtopic == null ? null : subtopic.getName(),
                item == null ? null : item.getId(), item == null ? null : item.getTitle(), session.getUpdatedAt());
    }

    private SubtopicEntity findSubtopicOrNull(Long subtopicId) {
        if (subtopicId == null) {
            return null;
        }
        try {
            return subtopicService.findOwnedSubtopic(subtopicId);
        } catch (NoSuchElementException exception) {
            return null;
        }
    }

    private StudyItemEntity findItemOrNull(Long itemId) {
        if (itemId == null) {
            return null;
        }
        try {
            return itemService.findOwnedItem(itemId);
        } catch (NoSuchElementException exception) {
            return null;
        }
    }

    private static ItemProgressResponse toResponse(ItemProgressEntity progress) {
        Integer confidence = progress.getConfidence() == null ? null : progress.getConfidence().intValue();
        return new ItemProgressResponse(progress.getStatus(), confidence, progress.isBookmarked(),
                progress.getReviewCount(), progress.getLastReviewedAt(), progress.getNextReviewAt());
    }

    private DueItemResponse toDueItem(ItemProgressRepository.DueItemRow row) {
        ItemStatus status = row.getStatus() == null ? ItemStatus.NOT_STARTED : row.getStatus();
        int reviewCount = row.getReviewCount() == null ? 0 : row.getReviewCount();
        return new DueItemResponse(row.getId(), row.getSubtopicId(), row.getSubtopicName(), row.getItemType(),
                row.getTitle(), row.getQuestionHtml(), row.getAnswerHtml(), row.getNotesHtml(), row.getDifficulty(),
                status, reviewCount, row.getNextReviewAt(), StudyItemEntity.splitChoices(row.getChoiceOptions()),
                row.getCorrectOption() == null ? null : row.getCorrectOption().intValue(), row.getExplanationHtml(), reviewScheduler.previewIntervals(
                        row.getEaseFactor() == null ? 2.5 : row.getEaseFactor().doubleValue(),
                        previousDays(row.getIntervalDays() == null ? 0 : row.getIntervalDays(), row.getLastReviewedAt(),
                                row.getNextReviewAt())));
    }
}
