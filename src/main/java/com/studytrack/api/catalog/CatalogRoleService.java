package com.studytrack.api.catalog;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studytrack.api.ai.AiFeature;
import com.studytrack.api.ai.AiGuard;
import com.studytrack.api.catalog.CatalogRoleDtos.AddRoleRequest;
import com.studytrack.api.catalog.CatalogRoleDtos.AddedRoleResponse;
import com.studytrack.api.catalog.CatalogRoleDtos.RoleSuggestionResponse;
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

/** New roles with AI: suggests ones the catalog lacks and lays out the topics of those the admin picks. Admin only. */
@Service
public class CatalogRoleService {
    private static final int MAX_NAME_LENGTH = 120;
    private static final int MAX_SUBTOPIC_LENGTH = 200;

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

    public List<RoleSuggestionResponse> suggestRoles() {
        currentUser.requireAdmin();
        List<String> existing = listRoleNames();
        Suggestions answer = ask(CatalogRolePrompt.buildSuggestionRequest(existing), Suggestions.class);
        Map<String, RoleSuggestionResponse> roles = new LinkedHashMap<>();
        for (Suggestion each : orEmpty(answer.roles())) {
            String name = clean(each.name(), MAX_NAME_LENGTH);
            if (!name.isEmpty() && existing.stream().noneMatch(name::equalsIgnoreCase)) {
                roles.putIfAbsent(keyOf(name), new RoleSuggestionResponse(name, clean(each.description(), 1000)));
            }
        }
        return List.copyOf(roles.values());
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
        return transaction.execute(status -> save(name, request.description(), topics));
    }

    private AddedRoleResponse save(String name, String description, Map<String, List<String>> topics) {
        requireNewRole(name);
        int sortOrder = catalogTrackRepository.findAll().stream()
                .mapToInt(CatalogTrackEntity::getSortOrder).max().orElse(-1) + 1;
        CatalogTrackEntity track = new CatalogTrackEntity(name, sortOrder);
        track.setDescription(clean(description, 1000));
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
        } catch (JsonProcessingException exception) {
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

    private record Suggestion(String name, String description) {
    }

    private record Syllabus(List<Topic> topics) {
    }

    private record Topic(String name, List<String> subtopics) {
    }
}
