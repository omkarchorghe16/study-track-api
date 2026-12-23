package com.studytrack.api.ai;

import com.studytrack.api.ai.AiDtos.AiControlsResponse;
import com.studytrack.api.ai.AiDtos.DailyLimitRequest;
import com.studytrack.api.ai.AiDtos.EnabledRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/ai")
@Tag(name = "AI controls", description = "Switch AI features off and limit calls per day (admin only)")
public class AiControlController {
    private final AiGuard aiGuard;

    public AiControlController(AiGuard aiGuard) {
        this.aiGuard = aiGuard;
    }

    @GetMapping
    @Operation(summary = "Switches, daily limit and today's use")
    public AiControlsResponse readControls() {
        return aiGuard.readControls();
    }

    @PutMapping("/features/{feature}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Switch an AI feature on or off")
    public void setFeature(@PathVariable AiFeature feature, @Valid @RequestBody EnabledRequest request) {
        aiGuard.setFeature(feature, request.enabled());
    }

    @PutMapping("/topics/{topicId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Switch AI on or off for one topic")
    public void setTopic(@PathVariable Long topicId, @Valid @RequestBody EnabledRequest request) {
        aiGuard.setTopic(topicId, request.enabled());
    }

    @PutMapping("/daily-limit")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Set the most AI calls allowed per day")
    public void setDailyLimit(@Valid @RequestBody DailyLimitRequest request) {
        aiGuard.setDailyLimit(request.dailyLimit());
    }
}
