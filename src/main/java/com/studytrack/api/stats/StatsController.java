package com.studytrack.api.stats;

import java.util.List;
import com.studytrack.api.stats.StatsDtos.StatsOverviewResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/stats")
@Tag(name = "Stats", description = "Dashboard numbers")
public class StatsController {
    private final StatsService statsService;
    private final WeakAreaService weakAreaService;

    public StatsController(StatsService statsService, WeakAreaService weakAreaService) {
        this.statsService = statsService;
        this.weakAreaService = weakAreaService;
    }

    @GetMapping("/overview")
    @Operation(summary = "Progress overview", description = "Totals, progress per topic, flashcards due today, streak and reviews per day for the last 30 days.")
    public StatsOverviewResponse getOverview() {
        return statsService.getOverview();
    }

    @GetMapping("/activity")
    @Operation(summary = "Flashcard reviews per day", description = "The last `days` days (1 to 366), oldest first.")
    public List<StatsDtos.DailyReviewCount> listActivity(@RequestParam(defaultValue = "84") int days) {
        if (days < 1 || days > 366) {
            throw new IllegalArgumentException("days must be between 1 and 366");
        }
        return statsService.listActivity(days);
    }

    @GetMapping("/weak-areas")
    @Operation(summary = "Weakest subtopics", description = "Up to five, from practice marks, flashcard ratings and questions still being learned.")
    public List<StatsDtos.WeakAreaResponse> listWeakAreas() {
        return weakAreaService.listWeakAreas();
    }
}
