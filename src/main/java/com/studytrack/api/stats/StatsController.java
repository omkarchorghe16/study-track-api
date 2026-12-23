package com.studytrack.api.stats;

import com.studytrack.api.user.CurrentUser;
import java.util.List;
import com.studytrack.api.stats.StatsDtos.StatsOverviewResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/stats")
@Tag(name = "Stats", description = "Dashboard numbers")
public class StatsController {
    private final StatsService statsService;

    private final WeakAreaRepository weakAreaRepository;
    private final CurrentUser currentUser;

    public StatsController(StatsService statsService, WeakAreaRepository weakAreaRepository, CurrentUser currentUser) {
        this.statsService = statsService;
        this.weakAreaRepository = weakAreaRepository;
        this.currentUser = currentUser;
    }

    @GetMapping("/overview")
    @Operation(summary = "Progress overview", description = "Totals, progress per topic, flashcards due today, streak and reviews per day for the last 30 days.")
    public StatsOverviewResponse getOverview() {
        return statsService.getOverview();
    }

    /** {@code weakness} is 0 to 100; see {@link WeakAreaRepository} for what counts. */
    public record WeakAreaResponse(Long topicId, String topicName, Long subtopicId, String subtopicName, int weakness,
                                   long signalCount) {
    }

    @GetMapping("/weak-areas")
    @Operation(summary = "Weakest subtopics", description = "Up to five, from practice marks, flashcard ratings and questions still being learned.")
    public List<WeakAreaResponse> listWeakAreas() {
        return weakAreaRepository.findWeakest(currentUser.getUserId()).stream()
                .map(row -> new WeakAreaResponse(row.getTopicId(), row.getTopicName(), row.getSubtopicId(),
                        row.getSubtopicName(), row.getWeakness().intValue(), row.getSignalCount()))
                .toList();
    }
}
