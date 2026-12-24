package com.studytrack.api.catalog;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.studytrack.api.ai.AiFeature;
import com.studytrack.api.ai.AiGuard;
import com.studytrack.api.catalog.CatalogRoleDtos.AddRoleRequest;
import com.studytrack.api.catalog.CatalogRoleDtos.AddedRoleResponse;
import com.studytrack.api.catalog.CatalogRoleDtos.AvailableRoleResponse;
import com.studytrack.api.catalog.CatalogRoleDtos.SuggestRolesRequest;
import com.studytrack.api.config.CacheConfig;
import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;
import com.studytrack.api.llm.LlmException;
import com.studytrack.api.llm.LlmSettingsService;
import com.studytrack.api.llm.LlmSettingsService.ImportLlmSettings;
import com.studytrack.api.user.CurrentUser;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Adds listed roles the catalog lacks, with topics and subtopics written by AI. Admin only. */
@Service
public class CatalogRoleService {
    private static final int MAX_NAME_LENGTH = 120;
    private static final int MAX_SUBTOPIC_LENGTH = 200;
    private static final int MAX_DEPARTMENT_LENGTH = 80;
    private static final int MAX_SUGGESTIONS = 30;
    private static final String OTHER_DEPARTMENT = "Other";

    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;
    private final CurrentUser currentUser;
    private final LlmSettingsService llmSettingsService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transaction;
    private final AiGuard aiGuard;

    public CatalogRoleService(CatalogTrackRepository catalogTrackRepository,
                              CatalogTopicRepository catalogTopicRepository,
                              CatalogSubtopicRepository catalogSubtopicRepository, CurrentUser currentUser,
                              LlmSettingsService llmSettingsService, ObjectMapper objectMapper,
                              TransactionTemplate transaction, AiGuard aiGuard) {
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogSubtopicRepository = catalogSubtopicRepository;
        this.currentUser = currentUser;
        this.llmSettingsService = llmSettingsService;
        this.objectMapper = objectMapper;
        this.transaction = transaction;
        this.aiGuard = aiGuard;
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
        String question = clean(request.question(), 500);
        Suggestions answer = ask(CatalogRolePrompt.buildSuggestRequest(question, departments, existing),
                Suggestions.class);
        Map<String, AvailableRoleResponse> roles = new LinkedHashMap<>();
        for (Suggestion each : orEmpty(answer.roles())) {
            String name = clean(each.name(), MAX_NAME_LENGTH);
            if (!name.isEmpty() && existing.stream().noneMatch(name::equalsIgnoreCase)) {
                roles.putIfAbsent(keyOf(name), toSuggestion(name, each.department()));
            }
        }
        return roles.values().stream().limit(MAX_SUGGESTIONS).toList();
    }

    /** A listed role keeps its listed name and department. */
    private static AvailableRoleResponse toSuggestion(String name, String department) {
        return CatalogRoleDirectory.listRoles().stream()
                .filter(listed -> listed.name().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(() -> {
                    String cleaned = clean(department, MAX_DEPARTMENT_LENGTH);
                    return new AvailableRoleResponse(name, cleaned.isEmpty() ? OTHER_DEPARTMENT : cleaned);
                });
    }

    /** Saves the role hidden, so it waits for approval; approving it then shows its topics. */
    @CacheEvict(cacheNames = {CacheConfig.CATALOG_TRACKS, CacheConfig.CATALOG_SUBTOPICS}, allEntries = true)
    public AddedRoleResponse addRole(AddRoleRequest request) {
        currentUser.requireAdmin();
        String name = clean(request.name(), MAX_NAME_LENGTH);
        requireNewRole(name);
        Syllabus syllabus = ask(CatalogRolePrompt.buildTopicsRequest(name, request.description()), Syllabus.class);
        Map<String, List<String>> topics = readTopics(syllabus);
        if (topics.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FAILED_DEPENDENCY, "The AI gave no topics for " + name);
        }
        return transaction.execute(status -> save(name, request, topics));
    }

    private AddedRoleResponse save(String name, AddRoleRequest request, Map<String, List<String>> topics) {
        requireNewRole(name);
        int sortOrder = catalogTrackRepository.findAll().stream()
                .mapToInt(CatalogTrackEntity::getSortOrder).max().orElse(-1) + 1;
        CatalogTrackEntity track = new CatalogTrackEntity(name, sortOrder);
        track.setDescription(clean(request.description(), 1000));
        String department = clean(request.department(), MAX_DEPARTMENT_LENGTH);
        if (track.getDepartment() == null && !department.isEmpty()) {
            track.setDepartment(department);
        }
        track.setVisible(false);
        Long trackId = catalogTrackRepository.save(track).getId();
        int topicOrder = 0;
        int subtopics = 0;
        for (Map.Entry<String, List<String>> each : topics.entrySet()) {
            Long topicId = catalogTopicRepository
                    .save(new CatalogTopicEntity(trackId, each.getKey(), topicOrder++)).getId();
            int order = 0;
            for (String subtopic : each.getValue()) {
                catalogSubtopicRepository.save(new CatalogSubtopicEntity(topicId, null, subtopic, order++));
                subtopics++;
            }
        }
        return new AddedRoleResponse(trackId, name, topics.size(), subtopics);
    }

    /** Topic name to its subtopic names, in the AI's order, without blanks, repeats or empty topics. */
    private static Map<String, List<String>> readTopics(Syllabus syllabus) {
        Map<String, List<String>> topics = new LinkedHashMap<>();
        Map<String, String> seen = new LinkedHashMap<>();
        for (Topic each : orEmpty(syllabus.topics())) {
            String name = clean(each.name(), MAX_NAME_LENGTH);
            Map<String, String> subtopics = new LinkedHashMap<>();
            for (String subtopic : orEmpty(each.subtopics())) {
                String cleaned = clean(subtopic, MAX_SUBTOPIC_LENGTH);
                if (!cleaned.isEmpty()) {
                    subtopics.putIfAbsent(keyOf(cleaned), cleaned);
                }
            }
            if (!name.isEmpty() && !subtopics.isEmpty() && seen.putIfAbsent(keyOf(name), name) == null) {
                topics.put(name, new ArrayList<>(subtopics.values()));
            }
        }
        return topics;
    }

    private void requireNewRole(String name) {
        if (listRoleNames().stream().anyMatch(name::equalsIgnoreCase)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The role " + name + " is already in the catalog");
        }
    }

    private List<String> listRoleNames() {
        return catalogTrackRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .map(CatalogTrackEntity::getName).toList();
    }

    /** One AI call, outside any transaction. */
    private <T> T ask(LlmExtractionRequest request, Class<T> type) {
        ImportLlmSettings settings = llmSettingsService.findImportSettings(currentUser.getUserId());
        if (!settings.enabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "AI is switched off in Settings");
        }
        aiGuard.use(AiFeature.ROLES, null);
        try {
            return objectMapper.readValue(
                    llmSettingsService.createClient(settings.connection()).extract(request).text(), type);
        } catch (LlmException exception) {
            throw new ResponseStatusException(exception.getReason() == LlmException.Reason.CONFIGURATION
                    ? HttpStatus.CONFLICT : HttpStatus.FAILED_DEPENDENCY, exception.getMessage(), exception);
        } catch (JacksonException exception) {
            throw new ResponseStatusException(HttpStatus.FAILED_DEPENDENCY, "The AI answer could not be read", exception);
        }
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static String clean(String text, int maxLength) {
        String cleaned = text == null ? "" : text.strip().replaceAll("\\s+", " ");
        return cleaned.length() > maxLength ? cleaned.substring(0, maxLength).strip() : cleaned;
    }

    private static String keyOf(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    private record Suggestions(List<Suggestion> roles) {
    }

    private record Suggestion(String name, String department) {
    }

    private record Syllabus(List<Topic> topics) {
    }

    private record Topic(String name, List<String> subtopics) {
    }
}
