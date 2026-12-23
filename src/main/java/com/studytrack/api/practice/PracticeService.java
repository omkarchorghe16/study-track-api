package com.studytrack.api.practice;

import com.studytrack.api.config.StudyCalendar;
import com.studytrack.api.item.ItemService;
import com.studytrack.api.practice.PracticeDtos.AttemptResponse;
import com.studytrack.api.practice.PracticeDtos.PracticeQuestionResponse;
import com.studytrack.api.practice.PracticeDtos.StartPracticeRequest;
import com.studytrack.api.subtopic.SubtopicService;
import com.studytrack.api.topic.TopicEntity;
import com.studytrack.api.topic.TopicService;
import com.studytrack.api.user.CurrentUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PracticeService {
    /** Lets the mark for the last question arrive just after the clock reached zero. */
    private static final Duration GRACE = Duration.ofSeconds(30);
    private static final int HISTORY_SIZE = 20;

    private final PracticeAttemptRepository attemptRepository;
    private final PracticeAnswerRepository answerRepository;
    private final ItemService itemService;
    private final TopicService topicService;
    private final SubtopicService subtopicService;
    private final StudyCalendar studyCalendar;
    private final CurrentUser currentUser;

    public PracticeService(PracticeAttemptRepository attemptRepository, PracticeAnswerRepository answerRepository,
                           ItemService itemService, TopicService topicService, SubtopicService subtopicService,
                           StudyCalendar studyCalendar, CurrentUser currentUser) {
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.itemService = itemService;
        this.topicService = topicService;
        this.subtopicService = subtopicService;
        this.studyCalendar = studyCalendar;
        this.currentUser = currentUser;
    }

    @Transactional
    public AttemptResponse startAttempt(StartPracticeRequest request) {
        TopicEntity topic = topicService.findOwnedTopic(request.topicId());
        Set<Long> subtopicIds = new HashSet<>();
        for (Long subtopicId : request.subtopicIds() == null ? List.<Long>of() : request.subtopicIds()) {
            subtopicIds.addAll(subtopicService.findSubtreeSubtopicIds(subtopicId));
        }
        List<Long> itemIds = new ArrayList<>(itemService.findPracticeItemIds(topic.getId(), subtopicIds, request.difficulty()));
        if (itemIds.isEmpty()) {
            throw new IllegalArgumentException("There are no questions for this choice");
        }
        Collections.shuffle(itemIds);
        PracticeAttemptEntity attempt = attemptRepository.save(new PracticeAttemptEntity(currentUser.getUserId(),
                topic.getId(), request.difficulty(), request.minutes(), studyCalendar.now()));
        List<PracticeAnswerEntity> answers = new ArrayList<>();
        for (Long itemId : itemIds.subList(0, Math.min(request.count(), itemIds.size()))) {
            answers.add(new PracticeAnswerEntity(attempt.getId(), itemId, answers.size()));
        }
        answerRepository.saveAll(answers);
        return toResponses(List.of(attempt)).getFirst();
    }

    @Transactional(readOnly = true)
    public AttemptResponse getAttempt(Long attemptId) {
        return toResponses(List.of(findOwnedAttempt(attemptId))).getFirst();
    }

    /** The latest tests, newest first. */
    @Transactional(readOnly = true)
    public List<AttemptResponse> listAttempts() {
        return toResponses(attemptRepository.findByUserIdOrderByStartedAtDescIdDesc(currentUser.getUserId(),
                PageRequest.of(0, HISTORY_SIZE)));
    }

    @Transactional
    public AttemptResponse markAnswer(Long attemptId, Long itemId, PracticeResult result) {
        PracticeAttemptEntity attempt = findOwnedAttempt(attemptId);
        Instant now = studyCalendar.now();
        Instant deadline = deadlineOf(attempt);
        if (attempt.getFinishedAt() != null || (deadline != null && now.isAfter(deadline.plus(GRACE)))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This test is over");
        }
        answerRepository.findByAttemptIdAndItemId(attemptId, itemId)
                .orElseThrow(() -> new NoSuchElementException("Question " + itemId + " is not in this test"))
                .mark(result, now);
        answerRepository.flush();
        return toResponses(List.of(attempt)).getFirst();
    }

    @Transactional
    public AttemptResponse finishAttempt(Long attemptId) {
        PracticeAttemptEntity attempt = findOwnedAttempt(attemptId);
        attempt.finish(studyCalendar.now());
        return toResponses(List.of(attempt)).getFirst();
    }

    private PracticeAttemptEntity findOwnedAttempt(Long attemptId) {
        return attemptRepository.findByIdAndUserId(attemptId, currentUser.getUserId())
                .orElseThrow(() -> new NoSuchElementException("Practice test " + attemptId + " not found"));
    }

    private static Instant deadlineOf(PracticeAttemptEntity attempt) {
        return attempt.getTimeLimitMinutes() == null ? null
                : attempt.getStartedAt().plus(Duration.ofMinutes(attempt.getTimeLimitMinutes()));
    }

    private List<AttemptResponse> toResponses(List<PracticeAttemptEntity> attempts) {
        if (attempts.isEmpty()) {
            return List.of();
        }
        Map<Long, List<PracticeAnswerRepository.QuestionRow>> questions = answerRepository
                .findQuestions(attempts.stream().map(PracticeAttemptEntity::getId).toList()).stream()
                .collect(Collectors.groupingBy(PracticeAnswerRepository.QuestionRow::getAttemptId));
        Instant now = studyCalendar.now();
        return attempts.stream().map(attempt -> {
            List<PracticeQuestionResponse> asked = questions.getOrDefault(attempt.getId(), List.of()).stream()
                    .map(row -> new PracticeQuestionResponse(row.getItemId(), row.getTitle(), row.getDifficulty(),
                            row.getSubtopicName(), row.getResult()))
                    .toList();
            Instant deadline = deadlineOf(attempt);
            Long secondsLeft = deadline == null ? null : Math.max(0, Duration.between(now, deadline).toSeconds());
            return new AttemptResponse(attempt.getId(), attempt.getTopicId(),
                    topicService.findOwnedTopic(attempt.getTopicId()).getName(), attempt.getDifficulty(),
                    attempt.getTimeLimitMinutes(), attempt.getStartedAt(), attempt.getFinishedAt(), secondsLeft,
                    scoreOf(asked), asked);
        }).toList();
    }

    static int scoreOf(List<PracticeQuestionResponse> questions) {
        if (questions.isEmpty()) {
            return 0;
        }
        long halves = questions.stream().mapToLong(each -> each.result() == PracticeResult.CORRECT ? 2
                : each.result() == PracticeResult.PARTLY ? 1 : 0).sum();
        return (int) Math.round(halves * 50.0 / questions.size());
    }
}
