package com.studytrack.api.stats;

import com.studytrack.api.config.StudyCalendar;
import com.studytrack.api.progress.ItemProgressRepository.TopicDueCount;
import com.studytrack.api.progress.ProgressService;
import com.studytrack.api.stats.StatsDtos.DailyReviewCount;
import com.studytrack.api.stats.StatsDtos.StatsOverviewResponse;
import com.studytrack.api.stats.StatsDtos.TopicProgressResponse;
import com.studytrack.api.topic.TopicDtos.TopicResponse;
import com.studytrack.api.topic.TopicService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StatsService {
    static final int ACTIVITY_DAYS = 30;
    private static final int STREAK_LOOKBACK_DAYS = 366;

    private final TopicService topicService;
    private final ProgressService progressService;
    private final StudyCalendar studyCalendar;
    private final StudyTimeService studyTimeService;

    public StatsService(TopicService topicService, ProgressService progressService, StudyCalendar studyCalendar,
                        StudyTimeService studyTimeService) {
        this.studyTimeService = studyTimeService;
        this.topicService = topicService;
        this.progressService = progressService;
        this.studyCalendar = studyCalendar;
    }

    @Transactional(readOnly = true)
    public StatsOverviewResponse getOverview() {
        Map<Long, TopicDueCount> dueCounts = progressService.countDueItemsByTopic();
        List<TopicProgressResponse> topics = topicService.listTopics().stream()
                .map(topic -> toTopicProgress(topic, dueCounts.get(topic.id())))
                .toList();
        long totalItems = topics.stream().mapToLong(TopicProgressResponse::itemCount).sum();
        long doneItems = topics.stream().mapToLong(TopicProgressResponse::doneItemCount).sum();
        long learningItems = topics.stream().mapToLong(TopicProgressResponse::learningItemCount).sum();

        LocalDate today = studyCalendar.today();
        Map<LocalDate, Long> reviewsByDay = progressService.listReviewDays(today.minusDays(STREAK_LOOKBACK_DAYS - 1))
                .stream()
                .collect(Collectors.groupingBy(Function.identity(), TreeMap::new, Collectors.counting()));
        Set<LocalDate> reviewDays = new TreeSet<>(reviewsByDay.keySet());

        return new StatsOverviewResponse(totalItems, doneItems, learningItems, totalItems - doneItems - learningItems,
                TopicService.percentOf(doneItems, totalItems),
                topics.stream().mapToLong(TopicProgressResponse::subtopicCount).sum(),
                topics.stream().mapToLong(TopicProgressResponse::completedSubtopicCount).sum(),
                topics.stream().mapToLong(TopicProgressResponse::dueCount).sum(),
                topics.stream().mapToLong(TopicProgressResponse::newCount).sum(),
                reviewsByDay.getOrDefault(today, 0L),
                countCurrentStreak(reviewDays, today), countLongestStreak(reviewDays),
                topics, listDailyCounts(reviewsByDay, today, ACTIVITY_DAYS));
    }

    /** Days in a row with reviews ending today, or ending yesterday when today has none yet. */
    static int countCurrentStreak(Set<LocalDate> reviewDays, LocalDate today) {
        LocalDate day = reviewDays.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (reviewDays.contains(day)) {
            streak++;
            day = day.minusDays(1);
        }
        return streak;
    }

    static int countLongestStreak(Set<LocalDate> reviewDays) {
        int longest = 0;
        for (LocalDate day : reviewDays) {
            if (reviewDays.contains(day.minusDays(1))) {
                continue;
            }
            int length = 0;
            LocalDate current = day;
            while (reviewDays.contains(current)) {
                length++;
                current = current.plusDays(1);
            }
            longest = Math.max(longest, length);
        }
        return longest;
    }

    /** Flashcard reviews per day for the last {@code days} days, oldest first, today last. */
    @Transactional(readOnly = true)
    public List<DailyReviewCount> listActivity(int days) {
        LocalDate today = studyCalendar.today();
        Map<LocalDate, Long> reviewsByDay = progressService.listReviewDays(today.minusDays(days - 1)).stream()
                .collect(Collectors.groupingBy(Function.identity(), TreeMap::new, Collectors.counting()));
        return listDailyCounts(reviewsByDay, today, days);
    }

    private List<DailyReviewCount> listDailyCounts(Map<LocalDate, Long> reviewsByDay, LocalDate today, int count) {
        List<DailyReviewCount> days = new ArrayList<>(count);
        Map<LocalDate, Integer> seconds = studyTimeService.secondsByDay(today.minusDays(count - 1));
        for (LocalDate day = today.minusDays(count - 1); !day.isAfter(today); day = day.plusDays(1)) {
            days.add(new DailyReviewCount(day, reviewsByDay.getOrDefault(day, 0L), seconds.getOrDefault(day, 0)));
        }
        return days;
    }

    private static TopicProgressResponse toTopicProgress(TopicResponse topic, TopicDueCount dueCount) {
        return new TopicProgressResponse(topic.id(), topic.name(), topic.icon(), topic.archived(),
                topic.subtopicCount(), topic.completedSubtopicCount(), topic.itemCount(), topic.doneItemCount(),
                topic.learningItemCount(), topic.percentDone(),
                dueCount == null ? 0 : dueCount.getDueCount(), dueCount == null ? 0 : dueCount.getNewCount());
    }
}
