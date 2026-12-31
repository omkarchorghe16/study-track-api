package com.studytrack.api.catalog;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.studytrack.api.catalog.CatalogDraftDtos.ApproveDraftsResponse;
import com.studytrack.api.catalog.CatalogDraftDtos.DraftResponse;
import com.studytrack.api.catalog.CatalogDraftDtos.DraftUpdateRequest;
import com.studytrack.api.catalog.CatalogDraftDtos.SubtopicCoverage;
import com.studytrack.api.config.CacheConfig;
import com.studytrack.api.item.Difficulty;
import com.studytrack.api.llm.LlmDtos.LlmExtractionResult;
import com.studytrack.api.llm.LlmClient;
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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** AI-drafted catalog questions: generate, edit, approve or throw away. Admin only. */
@Service
public class CatalogDraftService {
    private static final int MOST_PER_CALL = 20;
    private static final Pattern MENTIONS_CODE = Pattern.compile(
            "(?i)(code snippet|following (\\w+ )?(code|snippet|class|program|method)|code below|given the code)");

    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;
    private final CatalogQuestionRepository catalogQuestionRepository;
    private final CatalogPublisher catalogPublisher;
    private final LlmSettingsService llmSettingsService;
    private final CurrentUser currentUser;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transaction;

    public CatalogDraftService(CatalogTrackRepository catalogTrackRepository,
                               CatalogTopicRepository catalogTopicRepository,
                               CatalogSubtopicRepository catalogSubtopicRepository,
                               CatalogQuestionRepository catalogQuestionRepository, CatalogPublisher catalogPublisher,
                               LlmSettingsService llmSettingsService, CurrentUser currentUser,
                               ObjectMapper objectMapper, TransactionTemplate transaction) {
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogSubtopicRepository = catalogSubtopicRepository;
        this.catalogQuestionRepository = catalogQuestionRepository;
        this.catalogPublisher = catalogPublisher;
        this.llmSettingsService = llmSettingsService;
        this.currentUser = currentUser;
        this.objectMapper = objectMapper;
        this.transaction = transaction;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Generated(List<GeneratedQuestion> questions) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GeneratedQuestion(QuestionType type, Difficulty difficulty, String question, String shortAnswer,
                             String explanation, String codeExample, List<String> options, Integer correctOption) {
    }

    public List<SubtopicCoverage> listCoverage(Long catalogTopicId) {
        currentUser.requireAdmin();
        Map<Long, String> paths = leafPaths(catalogTopicId);
        Map<Long, List<CatalogQuestionEntity>> questions = paths.isEmpty() ? Map.of()
                : catalogQuestionRepository.findByCatalogSubtopicIdInOrderBySortOrderAscIdAsc(paths.keySet()).stream()
                .collect(Collectors.groupingBy(CatalogQuestionEntity::getCatalogSubtopicId));
        return paths.entrySet().stream().map(leaf -> {
            List<CatalogQuestionEntity> own = questions.getOrDefault(leaf.getKey(), List.of());
            long drafts = own.stream().filter(each -> each.getStatus() == QuestionStatus.DRAFT).count();
            return new SubtopicCoverage(leaf.getKey(), leaf.getValue(), own.size() - drafts, drafts);
        }).toList();
    }

    /** Asks the admin's LLM for more questions and saves those the topic does not have yet, to await approval. The call runs outside any database transaction. */
    public List<DraftResponse> generate(Long catalogSubtopicId, Integer count) {
        currentUser.requireAdmin();
        int wanted = count == null ? MOST_PER_CALL : Math.clamp(count, 1, MOST_PER_CALL);
        CatalogSubtopicEntity subtopic = catalogSubtopicRepository.findById(catalogSubtopicId)
                .orElseThrow(() -> new NoSuchElementException("Catalog subtopic " + catalogSubtopicId + " not found"));
        CatalogTopicEntity topic = catalogTopicRepository.findById(subtopic.getCatalogTopicId()).orElseThrow();
        String role = findRoleName(topic);
        String path = paths(topic.getId()).get(catalogSubtopicId);
        List<CatalogQuestionEntity> existing = catalogQuestionRepository
                .findByCatalogSubtopicIdOrderBySortOrderAscIdAsc(catalogSubtopicId);
        ImportLlmSettings settings = llmSettingsService.findImportSettings(currentUser.getUserId());
        if (!settings.enabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "AI is switched off in Settings");
        }
        Generated generated;
        String answeredModel;
        try {
            LlmClient client = llmSettingsService.createClient(settings.connection());
            LlmExtractionResult result = client.extract(
                    CatalogQuestionPrompt.buildRequest(role, topic.getName(), path,
                            topicQuestions(topic.getId(), catalogSubtopicId), count == null ? null : wanted));
            generated = objectMapper.readValue(result.text(), Generated.class);
            answeredModel = client.answeredBy(settings.connection()).model();
        } catch (LlmException exception) {
            throw new ResponseStatusException(exception.getReason() == LlmException.Reason.CONFIGURATION
                    ? HttpStatus.CONFLICT : HttpStatus.FAILED_DEPENDENCY, exception.getMessage(), exception);
        } catch (JacksonException exception) {
            throw new ResponseStatusException(HttpStatus.FAILED_DEPENDENCY, "The AI answer could not be read", exception);
        }
        return transaction.execute(status -> {
            // Read again: more may have been added while the AI was answering.
            QuestionDuplicates duplicates = new QuestionDuplicates(topicQuestions(topic.getId(), catalogSubtopicId));
            List<DraftResponse> drafts = new ArrayList<>();
            for (GeneratedQuestion each : generated.questions() == null ? List.<GeneratedQuestion>of() : generated.questions()) {
                if (drafts.size() < wanted && isUsable(each) && duplicates.addIfNew(withoutLabel(each.question()))) {
                    CatalogQuestionEntity question =
                            toDraft(catalogSubtopicId, each, existing.size() + drafts.size(), answeredModel);
                    question.awaitApproval();
                    drafts.add(toResponse(catalogQuestionRepository.save(question), path));
                }
            }
            return drafts;
        });
    }

    record Missing(List<String> subtopics) {
    }

    /** Asks the AI which subtopics the topic lacks and adds them. Returns the names added. */
    @CacheEvict(cacheNames = CacheConfig.CATALOG_SUBTOPICS, allEntries = true)
    public List<String> addMissingSubtopics(Long catalogTopicId) {
        currentUser.requireAdmin();
        CatalogTopicEntity topic = catalogTopicRepository.findById(catalogTopicId)
                .orElseThrow(() -> new NoSuchElementException("Catalog topic " + catalogTopicId + " not found"));
        String role = findRoleName(topic);
        ImportLlmSettings settings = llmSettingsService.findImportSettings(currentUser.getUserId());
        if (!settings.enabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "AI is switched off in Settings");
        }
        Missing missing;
        try {
            LlmClient client = llmSettingsService.createClient(settings.connection());
            missing = objectMapper.readValue(client.extract(CatalogQuestionPrompt.buildSubtopicsRequest(role,
                    topic.getName(), List.copyOf(paths(catalogTopicId).values()))).text(), Missing.class);
        } catch (LlmException exception) {
            throw new ResponseStatusException(exception.getReason() == LlmException.Reason.CONFIGURATION
                    ? HttpStatus.CONFLICT : HttpStatus.FAILED_DEPENDENCY, exception.getMessage(), exception);
        } catch (JacksonException exception) {
            throw new ResponseStatusException(HttpStatus.FAILED_DEPENDENCY, "The AI answer could not be read", exception);
        }
        return transaction.execute(status -> saveSubtopics(catalogTopicId, missing.subtopics()));
    }

    private String findRoleName(CatalogTopicEntity topic) {
        return catalogTrackRepository.findById(topic.getTrackId()).orElseThrow().getName();
    }

    private List<String> saveSubtopics(Long catalogTopicId, List<String> names) {
        List<CatalogSubtopicEntity> existing = catalogSubtopicRepository
                .findByCatalogTopicIdOrderBySortOrderAscIdAsc(catalogTopicId);
        QuestionDuplicates duplicates = new QuestionDuplicates(
                existing.stream().map(CatalogSubtopicEntity::getName).toList());
        int order = existing.stream().mapToInt(CatalogSubtopicEntity::getSortOrder).max().orElse(-1) + 1;
        List<String> added = new ArrayList<>();
        for (String each : names == null ? List.<String>of() : names) {
            String name = CatalogRoleAi.clean(each, 200);
            if (added.size() < 5 && !name.isEmpty() && duplicates.addIfNew(name)) {
                CatalogSubtopicEntity subtopic = new CatalogSubtopicEntity(catalogTopicId, null, name, order++);
                subtopic.awaitApproval();
                catalogSubtopicRepository.save(subtopic);
                added.add(name);
            }
        }
        return added;
    }

    public List<DraftResponse> listDrafts(Long catalogTopicId) {
        currentUser.requireAdmin();
        Map<Long, String> paths = paths(catalogTopicId);
        if (paths.isEmpty()) {
            return List.of();
        }
        return catalogQuestionRepository.findByCatalogSubtopicIdInOrderBySortOrderAscIdAsc(paths.keySet()).stream()
                .filter(each -> each.getStatus() == QuestionStatus.DRAFT)
                .map(each -> toResponse(each, paths.get(each.getCatalogSubtopicId())))
                .toList();
    }

    public void update(Long id, DraftUpdateRequest request) {
        currentUser.requireAdmin();
        transaction.executeWithoutResult(status -> {
            CatalogQuestionEntity draft = findDraft(id);
            draft.revise(request.difficulty(), request.question().strip(), request.answer().strip(),
                    blankToNull(request.explanation()), blankToNull(request.codeExample()));
            draft.reviseOptions(request.options(), request.correctOption());
        });
    }

    public void delete(Long id) {
        currentUser.requireAdmin();
        transaction.executeWithoutResult(status -> catalogQuestionRepository.delete(findDraft(id)));
    }

    public ApproveDraftsResponse approve(List<Long> ids) {
        currentUser.requireAdmin();
        return transaction.execute(status -> {
            List<CatalogQuestionEntity> drafts = ids.stream().distinct().map(this::findDraft).toList();
            drafts.forEach(CatalogQuestionEntity::publish);
            return new ApproveDraftsResponse(drafts.size(), catalogPublisher.addToOwnTopics(drafts));
        });
    }

    private CatalogQuestionEntity findDraft(Long id) {
        return catalogQuestionRepository.findById(id)
                .filter(each -> each.getStatus() == QuestionStatus.DRAFT)
                .orElseThrow(() -> new NoSuchElementException("Draft " + id + " not found"));
    }

    /** "Parent › child" for every subtopic of the topic, in catalog order. */
    private Map<Long, String> paths(Long catalogTopicId) {
        List<CatalogSubtopicEntity> all = catalogSubtopicRepository.findByCatalogTopicIdOrderBySortOrderAscIdAsc(catalogTopicId);
        Map<Long, CatalogSubtopicEntity> byId = all.stream().collect(Collectors.toMap(CatalogSubtopicEntity::getId, each -> each));
        Map<Long, String> paths = new LinkedHashMap<>();
        for (CatalogSubtopicEntity each : all) {
            String path = each.getName();
            for (Long parent = each.getParentId(); parent != null; parent = byId.get(parent).getParentId()) {
                path = byId.get(parent).getName() + " › " + path;
            }
            paths.put(each.getId(), path);
        }
        return paths;
    }

    /** Every question of the topic, the subtopic's own last, so that a request cut short still has those. */
    private List<String> topicQuestions(Long catalogTopicId, Long catalogSubtopicId) {
        return catalogQuestionRepository
                .findByCatalogSubtopicIdInOrderBySortOrderAscIdAsc(paths(catalogTopicId).keySet()).stream()
                .sorted(Comparator.comparing(each -> each.getCatalogSubtopicId().equals(catalogSubtopicId)))
                .map(CatalogQuestionEntity::getQuestion)
                .toList();
    }

    private Map<Long, String> leafPaths(Long catalogTopicId) {
        Map<Long, String> paths = paths(catalogTopicId);
        catalogSubtopicRepository.findByCatalogTopicIdOrderBySortOrderAscIdAsc(catalogTopicId)
                .forEach(each -> paths.remove(each.getParentId()));
        return paths;
    }

    static boolean isUsable(GeneratedQuestion each) {
        if (each.type() == null || each.difficulty() == null || isBlank(each.question()) || isBlank(each.shortAnswer())
                || each.question().length() > 4000 || refersToMissingCode(each.question())) {
            return false;
        }
        if (each.type() != QuestionType.MULTIPLE_CHOICE) {
            return true;
        }
        return each.options() != null && each.options().size() >= 2 && each.options().stream().noneMatch(CatalogDraftService::isBlank)
                && each.correctOption() != null && each.correctOption() >= 0 && each.correctOption() < each.options().size();
    }

    /** Some models start a question with its type, such as "SCENARIO:". */
    private static String withoutLabel(String question) {
        return question.strip().replaceFirst("^(THEORY|MULTIPLE_CHOICE|CODE_OUTPUT|CODING|SCENARIO)\\s*:\\s*", "");
    }

    /** "Given the code snippet" with no code in the question cannot be answered. */
    private static boolean refersToMissingCode(String question) {
        return MENTIONS_CODE.matcher(question).find() && !question.contains("```") && !question.contains("{")
                && !question.contains(";");
    }

    private static CatalogQuestionEntity toDraft(Long subtopicId, GeneratedQuestion each, int sortOrder, String model) {
        CatalogQuestionEntity draft = new CatalogQuestionEntity(subtopicId, withoutLabel(each.question()),
                each.shortAnswer().strip(), each.difficulty(), sortOrder);
        boolean choice = each.type() == QuestionType.MULTIPLE_CHOICE;
        draft.describeDraft(each.type(), blankToNull(each.explanation()), blankToNull(each.codeExample()),
                choice ? each.options().stream().map(option -> option.replaceAll("\\s+", " ").strip())
                        .collect(Collectors.joining("\n")) : null,
                choice ? each.correctOption() : null, model);
        return draft;
    }

    private static DraftResponse toResponse(CatalogQuestionEntity question, String path) {
        return new DraftResponse(question.getId(), question.getCatalogSubtopicId(), path, question.getType(),
                question.getDifficulty(), question.getQuestion(), question.getAnswer(), question.getExplanation(),
                question.getCodeExample(), question.optionList(), question.getCorrectOption(), question.getAiModel());
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    private static String blankToNull(String text) {
        return isBlank(text) ? null : text.strip();
    }
}
