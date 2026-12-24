package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogRoleDtos.AddRolesRequest;
import com.studytrack.api.catalog.CatalogRoleDtos.AvailableRoleResponse;
import com.studytrack.api.catalog.CatalogRoleDtos.NewRole;
import com.studytrack.api.catalog.CatalogRoleDtos.RoleProgressResponse;
import com.studytrack.api.catalog.CatalogRoleDtos.SuggestRolesRequest;
import com.studytrack.api.config.CacheConfig;
import com.studytrack.api.user.CurrentUser;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/** Saves new roles, has their topics written in the background and suggests roles. Admin only. */
@Service
public class CatalogRoleService {
    private static final int MAX_DEPARTMENT_LENGTH = 80;
    private static final int MAX_SUGGESTIONS = 30;
    private static final String OTHER_DEPARTMENT = "Other";

    private final CatalogTrackRepository catalogTrackRepository;
    private final CurrentUser currentUser;
    private final CatalogRoleAi catalogRoleAi;
    private final CatalogRoleTopicWriter topicWriter;
    private final TransactionTemplate transaction;

    public CatalogRoleService(CatalogTrackRepository catalogTrackRepository, CurrentUser currentUser,
                              CatalogRoleAi catalogRoleAi, CatalogRoleTopicWriter topicWriter,
                              TransactionTemplate transaction) {
        this.catalogTrackRepository = catalogTrackRepository;
        this.currentUser = currentUser;
        this.catalogRoleAi = catalogRoleAi;
        this.topicWriter = topicWriter;
        this.transaction = transaction;
    }

    /** The listed roles the catalog does not have yet. */
    public List<AvailableRoleResponse> listAvailableRoles() {
        currentUser.requireAdmin();
        List<String> existing = listRoleNames();
        return CatalogRoleDirectory.listRoles().stream()
                .filter(role -> existing.stream().noneMatch(role.name()::equalsIgnoreCase))
                .toList();
    }

    /** Roles the AI proposes for the admin's question, without those the catalog has. Nothing is saved. */
    public List<AvailableRoleResponse> suggestRoles(SuggestRolesRequest request) {
        currentUser.requireAdmin();
        List<String> existing = listRoleNames();
        List<String> departments = CatalogRoleDirectory.listRoles().stream()
                .map(AvailableRoleResponse::department).distinct().toList();
        String question = CatalogRoleAi.clean(request.question(), 500);
        Suggestions answer = catalogRoleAi.ask(
                CatalogRolePrompt.buildSuggestRequest(question, departments, existing), Suggestions.class);
        Map<String, AvailableRoleResponse> roles = new LinkedHashMap<>();
        for (Suggestion each : CatalogRoleAi.orEmpty(answer.roles())) {
            String name = CatalogRoleAi.clean(each.name(), CatalogRoleAi.MAX_NAME_LENGTH);
            if (!name.isEmpty() && existing.stream().noneMatch(name::equalsIgnoreCase)) {
                roles.putIfAbsent(CatalogRoleAi.keyOf(name), toSuggestion(name, each.department()));
            }
        }
        return roles.values().stream().limit(MAX_SUGGESTIONS).toList();
    }

    /**
     * Saves the roles first, hidden, then queues the writing of their topics. A role the catalog has already is
     * skipped.
     */
    @CacheEvict(cacheNames = {CacheConfig.CATALOG_TRACKS, CacheConfig.CATALOG_SUBTOPICS}, allEntries = true)
    public List<RoleProgressResponse> addRoles(AddRolesRequest request) {
        currentUser.requireAdmin();
        List<CatalogTrackEntity> saved = transaction.execute(status -> save(request.roles()));
        return saved.stream().map(this::queue).toList();
    }

    /** Roles whose topics are still being written, or could not be. */
    public List<RoleProgressResponse> listProgress() {
        currentUser.requireAdmin();
        return catalogTrackRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .filter(track -> track.getTopicsStatus() != null)
                .map(this::toProgress)
                .toList();
    }

    /** Queues a role again, after a failure or a restart that dropped the queue. */
    public RoleProgressResponse retryTopics(Long trackId) {
        currentUser.requireAdmin();
        CatalogTrackEntity track = transaction.execute(status -> {
            CatalogTrackEntity found = catalogTrackRepository.findById(trackId)
                    .orElseThrow(() -> new NoSuchElementException("Track " + trackId + " not found"));
            if (found.getTopicsStatus() != null) {
                found.setTopicsState(TopicsStatus.PENDING, null);
            }
            return found;
        });
        return track.getTopicsStatus() == null
                ? new RoleProgressResponse(trackId, track.getName(), null, null, false)
                : queue(track);
    }

    private List<CatalogTrackEntity> save(List<NewRole> roles) {
        List<String> names = new ArrayList<>(listRoleNames());
        int sortOrder = catalogTrackRepository.findAll().stream()
                .mapToInt(CatalogTrackEntity::getSortOrder).max().orElse(-1) + 1;
        List<CatalogTrackEntity> saved = new ArrayList<>();
        for (NewRole role : roles) {
            String name = CatalogRoleAi.clean(role.name(), CatalogRoleAi.MAX_NAME_LENGTH);
            if (names.stream().anyMatch(name::equalsIgnoreCase)) {
                continue;
            }
            names.add(name);
            CatalogTrackEntity track = new CatalogTrackEntity(name, sortOrder++);
            String department = CatalogRoleAi.clean(role.department(), MAX_DEPARTMENT_LENGTH);
            if (track.getDepartment() == null && !department.isEmpty()) {
                track.setDepartment(department);
            }
            track.setVisible(false);
            track.setTopicsState(TopicsStatus.PENDING, null);
            saved.add(catalogTrackRepository.save(track));
        }
        return saved;
    }

    private RoleProgressResponse queue(CatalogTrackEntity track) {
        if (topicWriter.claim(track.getId())) {
            topicWriter.write(track.getId());
        }
        return new RoleProgressResponse(track.getId(), track.getName(), TopicsStatus.PENDING, null, true);
    }

    private RoleProgressResponse toProgress(CatalogTrackEntity track) {
        return new RoleProgressResponse(track.getId(), track.getName(), track.getTopicsStatus(),
                track.getTopicsMessage(), topicWriter.isQueued(track.getId()));
    }

    /** A listed role keeps its listed name and department. */
    private static AvailableRoleResponse toSuggestion(String name, String department) {
        return CatalogRoleDirectory.listRoles().stream()
                .filter(listed -> listed.name().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(() -> {
                    String cleaned = CatalogRoleAi.clean(department, MAX_DEPARTMENT_LENGTH);
                    return new AvailableRoleResponse(name, cleaned.isEmpty() ? OTHER_DEPARTMENT : cleaned);
                });
    }

    private List<String> listRoleNames() {
        return catalogTrackRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .map(CatalogTrackEntity::getName).toList();
    }

    private record Suggestions(List<Suggestion> roles) {
    }

    private record Suggestion(String name, String department) {
    }
}
