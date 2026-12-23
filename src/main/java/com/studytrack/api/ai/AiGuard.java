package com.studytrack.api.ai;

import com.studytrack.api.ai.AiDtos.AiControlsResponse;
import com.studytrack.api.ai.AiDtos.FeatureResponse;
import com.studytrack.api.user.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.NoSuchElementException;

/** Every AI call asks here first: is the feature on, is the topic on, and is there any of today's budget left. */
@Service
public class AiGuard {
    private static final String LIMIT = "ai.daily-limit";

    private final AiControlRepository repository;
    private final CurrentUser currentUser;
    private final int defaultLimit;
    private final ZoneId zone;

    public AiGuard(AiControlRepository repository, CurrentUser currentUser,
                   @Value("${app.ai.daily-limit:300}") int defaultLimit, @Value("${app.time-zone:UTC}") String zone) {
        this.repository = repository;
        this.currentUser = currentUser;
        this.defaultLimit = defaultLimit;
        this.zone = ZoneId.of(zone);
    }

    /** Counts one call. Fails with 409 when switched off and 429 when today's calls are used up. */
    public void use(AiFeature feature, Long topicId) {
        if (!isEnabled(feature)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, feature.label() + " is switched off in Admin");
        }
        if (topicId != null && !repository.isTopicEnabled(topicId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "AI is switched off for this topic in Admin");
        }
        int limit = repository.readSetting(LIMIT, defaultLimit);
        if (!repository.addUsage(currentUser.getUserId(), today(), limit)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Today's limit of " + limit + " AI calls is used up");
        }
    }

    public AiControlsResponse readControls() {
        currentUser.requireAdmin("see the AI settings");
        long userId = currentUser.getUserId();
        return new AiControlsResponse(
                Arrays.stream(AiFeature.values())
                        .map(each -> new FeatureResponse(each, each.label(), isEnabled(each))).toList(),
                repository.readSetting(LIMIT, defaultLimit), repository.readUsage(userId, today()),
                repository.listTopics(userId));
    }

    public void setFeature(AiFeature feature, boolean enabled) {
        currentUser.requireAdmin("change the AI settings");
        repository.writeSetting(nameOf(feature), enabled ? 1 : 0);
    }

    public void setDailyLimit(int limit) {
        currentUser.requireAdmin("change the AI settings");
        repository.writeSetting(LIMIT, limit);
    }

    public void setTopic(long topicId, boolean enabled) {
        currentUser.requireAdmin("change the AI settings");
        if (!repository.setTopicEnabled(currentUser.getUserId(), topicId, enabled)) {
            throw new NoSuchElementException("Topic " + topicId + " not found");
        }
    }

    private boolean isEnabled(AiFeature feature) {
        return repository.readSetting(nameOf(feature), 1) == 1;
    }

    private static String nameOf(AiFeature feature) {
        return "ai.feature." + feature.name();
    }

    private LocalDate today() {
        return LocalDate.now(zone);
    }
}
