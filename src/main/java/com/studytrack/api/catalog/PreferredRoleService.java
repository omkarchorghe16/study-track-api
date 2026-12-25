package com.studytrack.api.catalog;

import com.studytrack.api.user.CurrentUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;

/** The roles the current user is preparing for, in {@code user_preferred_roles}. */
@Service
public class PreferredRoleService {
    private final JdbcTemplate jdbcTemplate;
    private final CatalogTrackRepository catalogTrackRepository;
    private final CurrentUser currentUser;

    public PreferredRoleService(JdbcTemplate jdbcTemplate, CatalogTrackRepository catalogTrackRepository,
                                CurrentUser currentUser) {
        this.jdbcTemplate = jdbcTemplate;
        this.catalogTrackRepository = catalogTrackRepository;
        this.currentUser = currentUser;
    }

    /** Ids of the picked roles, in catalog order. A role can be picked before it is approved. */
    @Transactional(readOnly = true)
    public List<Long> listPreferredRoles() {
        return jdbcTemplate.queryForList("""
                SELECT t.id FROM study_track.user_preferred_roles p
                JOIN study_track.catalog_tracks t ON t.id = p.track_id
                WHERE p.user_id = ? ORDER BY t.sort_order, t.name
                """, Long.class, currentUser.getUserId());
    }

    /** Names of the picked roles. */
    @Transactional(readOnly = true)
    public Set<String> listPreferredRoleNames() {
        return catalogTrackRepository.findAllById(listPreferredRoles()).stream()
                .map(CatalogTrackEntity::getName)
                .collect(Collectors.toSet());
    }

    /** Picking a role twice changes nothing. */
    @Transactional
    public void addPreferredRole(long trackId) {
        if (!catalogTrackRepository.existsById(trackId)) {
            throw new NoSuchElementException("Track " + trackId + " not found");
        }
        long userId = currentUser.getUserId();
        jdbcTemplate.update("""
                INSERT INTO study_track.user_preferred_roles (user_id, track_id)
                SELECT ?, ? WHERE NOT EXISTS
                    (SELECT 1 FROM study_track.user_preferred_roles WHERE user_id = ? AND track_id = ?)
                """, userId, trackId, userId, trackId);
    }

    @Transactional
    public void removePreferredRole(long trackId) {
        jdbcTemplate.update("DELETE FROM study_track.user_preferred_roles WHERE user_id = ? AND track_id = ?",
                currentUser.getUserId(), trackId);
    }
}
