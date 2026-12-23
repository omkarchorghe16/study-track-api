package com.studytrack.api.stats;

import com.studytrack.api.user.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** The current user's weakest subtopics. */
@Service
public class WeakAreaService {
    private final WeakAreaRepository weakAreaRepository;
    private final CurrentUser currentUser;

    public WeakAreaService(WeakAreaRepository weakAreaRepository, CurrentUser currentUser) {
        this.weakAreaRepository = weakAreaRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<StatsDtos.WeakAreaResponse> listWeakAreas() {
        return weakAreaRepository.findWeakest(currentUser.getUserId()).stream()
                .map(row -> new StatsDtos.WeakAreaResponse(row.getTopicId(), row.getTopicName(), row.getSubtopicId(),
                        row.getSubtopicName(), row.getWeakness().intValue(), row.getSignalCount()))
                .toList();
    }
}
