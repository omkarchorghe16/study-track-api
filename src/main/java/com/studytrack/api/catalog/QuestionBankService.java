package com.studytrack.api.catalog;

import com.studytrack.api.catalog.QuestionBankDtos.BankImportResponse;
import com.studytrack.api.catalog.QuestionBankDtos.BankQuestion;
import com.studytrack.api.catalog.QuestionBankDtos.ImportPromptResponse;
import com.studytrack.api.catalog.QuestionBankDtos.PreviewRow;
import com.studytrack.api.catalog.QuestionBankDtos.Status;
import com.studytrack.api.config.CacheConfig;
import com.studytrack.api.item.Difficulty;
import com.studytrack.api.user.CurrentUser;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Takes questions written outside the app. Admin only. They are published at once, only under subtopics that exist (a
 * misspelt name must not create a track that cannot be deleted), or saved to await approval, with the topics and
 * subtopics the role lacks. A question the topic already has is skipped.
 */
@Service
public class QuestionBankService {
    static final int MAX_QUESTIONS = 500;
    private static final int PROMPT_SUBTOPICS = 15;
    private static final int ENOUGH_QUESTIONS = 3;
    private static final int LONGEST_TOPIC = 120;
    private static final int LONGEST_SUBTOPIC = 200;
    private static final String SOURCE = "imported";

    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;
    private final CatalogQuestionRepository catalogQuestionRepository;
    private final CurrentUser currentUser;
    private final CatalogPublisher catalogPublisher;
    private final CatalogPlaceService catalogPlaceService;

    public QuestionBankService(CatalogTrackRepository catalogTrackRepository,
                               CatalogTopicRepository catalogTopicRepository,
                               CatalogSubtopicRepository catalogSubtopicRepository,
                               CatalogQuestionRepository catalogQuestionRepository, CurrentUser currentUser,
                               CatalogPublisher catalogPublisher, CatalogPlaceService catalogPlaceService) {
        this.catalogPlaceService = catalogPlaceService;
        this.catalogPublisher = catalogPublisher;
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogSubtopicRepository = catalogSubtopicRepository;
        this.catalogQuestionRepository = catalogQuestionRepository;
        this.currentUser = currentUser;
    }

    @Transactional
    public BankImportResponse importQuestions(List<BankQuestion> questions) {
        List<CatalogQuestionEntity> added = new ArrayList<>();
        BankImportResponse response = saveDrafts(questions, new Checker(false), added);
        added.forEach(CatalogQuestionEntity::publish);
        catalogPublisher.addToOwnTopics(added);
        return response;
    }

    /** Learners see nothing of it until an admin approves the questions, and the topics and subtopics it adds. */
    @CacheEvict(cacheNames = {CacheConfig.CATALOG_TRACKS, CacheConfig.CATALOG_SUBTOPICS}, allEntries = true)
    @Transactional
    public BankImportResponse importQuestionsForApproval(List<BankQuestion> questions) {
        return saveDrafts(questions, new Checker(true), new ArrayList<>());
    }

    private BankImportResponse saveDrafts(List<BankQuestion> questions, Checker checker, List<CatalogQuestionEntity> added) {
        requireAllowed(questions);
        List<String> rejected = new ArrayList<>();
        Map<Long, Integer> counts = new HashMap<>();
        int duplicates = 0;
        for (int i = 0; i < questions.size(); i++) {
            BankQuestion each = questions.get(i);
            Checked checked = checker.check(each);
            if (checked.status() == Status.INVALID) {
                rejected.add("Question " + (i + 1) + ": " + checked.reason());
            } else if (checked.status() == Status.DUPLICATE) {
                duplicates++;
            } else {
                int sortOrder = counts.computeIfAbsent(checked.subtopicId(), id -> catalogQuestionRepository
                        .findByCatalogSubtopicIdOrderBySortOrderAscIdAsc(id).size());
                CatalogQuestionEntity question = toDraft(checked.subtopicId(), each, questionText(each), sortOrder);
                added.add(catalogQuestionRepository.save(question));
                counts.put(checked.subtopicId(), sortOrder + 1);
            }
        }
        return new BankImportResponse(questions.size(), added.size(), duplicates, rejected);
    }

    /** What importing these entries would do, one answer per entry and in the same order. Saves nothing. */
    @Transactional(readOnly = true)
    public List<PreviewRow> preview(List<BankQuestion> questions) {
        requireAllowed(questions);
        Checker checker = new Checker(false);
        return questions.stream().map(checker::check)
                .map(checked -> new PreviewRow(checked.status(), checked.reason()))
                .toList();
    }

    private void requireAllowed(List<BankQuestion> questions) {
        currentUser.requireAdmin();
        if (questions.size() > MAX_QUESTIONS) {
            throw new IllegalArgumentException("Import at most " + MAX_QUESTIONS + " questions at a time");
        }
    }

    private record Checked(Status status, String reason, Long subtopicId) {
    }

    /** Checks entries one after another, so that a repeat within the same batch is a duplicate too. */
    private final class Checker {
        /** Add the topic and subtopic a question names when the role lacks them. */
        private final boolean addsPlaces;
        private final Map<String, Long> subtopics = new HashMap<>();
        private final Map<Long, QuestionDuplicates> topics = new HashMap<>();

        Checker(boolean addsPlaces) {
            this.addsPlaces = addsPlaces;
        }

        Checked check(BankQuestion each) {
            String problem = each == null ? "is empty" : findProblem(each);
            if (problem != null) {
                return new Checked(Status.INVALID, problem, null);
            }
            Long subtopicId = findSubtopic(each, subtopics);
            if (subtopicId == null && addsPlaces) {
                subtopicId = addSubtopic(each, subtopics);
            }
            if (subtopicId == null) {
                return new Checked(Status.INVALID, "no such track, topic and subtopic: " + each.track() + " / "
                        + each.topic() + " / " + each.subtopic(), null);
            }
            Long topicId = catalogSubtopicRepository.findById(subtopicId).orElseThrow().getCatalogTopicId();
            boolean added = topics.computeIfAbsent(topicId, this::questionsOf).addIfNew(questionText(each));
            return added ? new Checked(Status.NEW, null, subtopicId)
                    : new Checked(Status.DUPLICATE, "already asked in this topic", null);
        }

        private QuestionDuplicates questionsOf(Long topicId) {
            List<Long> ids = catalogSubtopicRepository.findByCatalogTopicIdOrderBySortOrderAscIdAsc(topicId).stream()
                    .map(CatalogSubtopicEntity::getId).toList();
            return new QuestionDuplicates(catalogQuestionRepository
                    .findByCatalogSubtopicIdInOrderBySortOrderAscIdAsc(ids).stream()
                    .flatMap(each -> Stream.of(each.getQuestion(), each.getSourceQuestion()))
                    .filter(Objects::nonNull).toList());
        }
    }

    /** A prompt for the topic's lowest-level subtopics that have fewest questions. */
    @Transactional(readOnly = true)
    public ImportPromptResponse writePrompt(Long catalogTopicId) {
        currentUser.requireAdmin();
        CatalogTopicEntity topic = catalogTopicRepository.findById(catalogTopicId)
                .orElseThrow(() -> new NoSuchElementException("Catalog topic " + catalogTopicId + " not found"));
        String track = catalogTrackRepository.findById(topic.getTrackId()).orElseThrow().getName();
        List<CatalogSubtopicEntity> all = catalogSubtopicRepository
                .findByCatalogTopicIdOrderBySortOrderAscIdAsc(catalogTopicId);
        Map<Long, String> paths = paths(all);
        all.forEach(each -> paths.remove(each.getParentId()));
        Map<Long, List<CatalogQuestionEntity>> questions = paths.isEmpty() ? Map.of()
                : catalogQuestionRepository.findByCatalogSubtopicIdInOrderBySortOrderAscIdAsc(paths.keySet()).stream()
                .collect(Collectors.groupingBy(CatalogQuestionEntity::getCatalogSubtopicId));
        List<QuestionBankPrompt.Wanted> wanted = paths.entrySet().stream()
                .filter(leaf -> questions.getOrDefault(leaf.getKey(), List.of()).size() < ENOUGH_QUESTIONS)
                .sorted((a, b) -> Integer.compare(questions.getOrDefault(a.getKey(), List.of()).size(),
                        questions.getOrDefault(b.getKey(), List.of()).size()))
                .limit(PROMPT_SUBTOPICS)
                .map(leaf -> new QuestionBankPrompt.Wanted(leaf.getValue(), questions
                        .getOrDefault(leaf.getKey(), List.of()).stream().map(CatalogQuestionEntity::getQuestion).toList()))
                .toList();
        String prompt = wanted.isEmpty() ? "" : QuestionBankPrompt.write(track, topic.getName(), wanted);
        return new ImportPromptResponse(prompt, wanted.size());
    }

    private static Map<Long, String> paths(List<CatalogSubtopicEntity> subtopics) {
        Map<Long, CatalogSubtopicEntity> byId = subtopics.stream()
                .collect(Collectors.toMap(CatalogSubtopicEntity::getId, each -> each));
        Map<Long, String> paths = new LinkedHashMap<>();
        for (CatalogSubtopicEntity each : subtopics) {
            String path = each.getName();
            for (Long parent = each.getParentId(); parent != null; parent = byId.get(parent).getParentId()) {
                path = byId.get(parent).getName() + " > " + path;
            }
            paths.put(each.getId(), path);
        }
        return paths;
    }

    /** The subtopic the question names, ignoring case and the spacing around "&gt;", or null. */
    private Long findSubtopic(BankQuestion each, Map<String, Long> found) {
        String wanted = key(each.track(), each.topic(), each.subtopic());
        if (!found.containsKey(wanted)) {
            catalogTrackRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                    .filter(track -> track.getName().equalsIgnoreCase(each.track().strip()))
                    .flatMap(track -> catalogTopicRepository
                            .findByTrackIdOrderBySortOrderAscNameAsc(track.getId()).stream())
                    .filter(topic -> topic.getName().equalsIgnoreCase(each.topic().strip()))
                    .findFirst()
                    .ifPresent(topic -> paths(catalogSubtopicRepository
                            .findByCatalogTopicIdOrderBySortOrderAscIdAsc(topic.getId()))
                            .forEach((id, path) -> found.put(key(each.track(), each.topic(), path), id)));
        }
        return found.get(wanted);
    }

    /** Null when there is no such role, or for a path of several levels: only top-level subtopics are added. */
    private Long addSubtopic(BankQuestion each, Map<String, Long> found) {
        String name = each.subtopic().strip();
        if (name.matches(".*[>›].*") || name.length() > LONGEST_SUBTOPIC || each.topic().strip().length() > LONGEST_TOPIC) {
            return null;
        }
        Long subtopicId = catalogTrackRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .filter(track -> track.getName().equalsIgnoreCase(each.track().strip())).findFirst()
                .map(track -> catalogPlaceService.findOrAddSubtopic(
                        catalogPlaceService.findOrAddTopic(track.getId(), each.topic().strip()), name))
                .orElse(null);
        found.put(key(each.track(), each.topic(), name), subtopicId);
        return subtopicId;
    }

    private static String key(String track, String topic, String path) {
        return (track.strip() + "\n" + topic.strip() + "\n" + path.replaceAll("\\s*[>›]\\s*", ">").strip())
                .toLowerCase(Locale.ROOT);
    }

    private static String findProblem(BankQuestion each) {
        if (isBlank(each.track()) || isBlank(each.topic()) || isBlank(each.subtopic())) {
            return "needs a track, a topic and a subtopic";
        }
        if (isBlank(each.question()) || isBlank(each.answer())) {
            return "needs a question and an answer";
        }
        if (parse(Difficulty.class, each.difficulty()) == null) {
            return "difficulty must be EASY, MEDIUM or HARD";
        }
        QuestionType type = parse(QuestionType.class, each.type());
        if (type == null) {
            return "type must be THEORY, MULTIPLE_CHOICE, CODE_OUTPUT, CODING or SCENARIO";
        }
        if (questionText(each).length() > 4000 || tooLong(each.answer()) || tooLong(each.explanation())
                || tooLong(each.code())) {
            return "a text is too long";
        }
        if (type == QuestionType.MULTIPLE_CHOICE) {
            List<String> options = each.options();
            if (options == null || options.size() < 2 || options.size() > 6
                    || options.stream().anyMatch(QuestionBankService::isBlank)) {
                return "multiple choice needs 2 to 6 options";
            }
            if (each.correctOption() == null || each.correctOption() < 0 || each.correctOption() >= options.size()) {
                return "correctOption must be the position of an option, counting from 0";
            }
        }
        return null;
    }

    /** A "what does this print" question keeps its code in the question, wherever the writer put it. */
    private static boolean codeBelongsToQuestion(BankQuestion each) {
        return parse(QuestionType.class, each.type()) == QuestionType.CODE_OUTPUT && !isBlank(each.code())
                && !each.question().contains("```");
    }

    private static String questionText(BankQuestion each) {
        String text = each.question().strip();
        return codeBelongsToQuestion(each) ? text + "\n\n```\n" + each.code().strip() + "\n```" : text;
    }

    private static CatalogQuestionEntity toDraft(Long subtopicId, BankQuestion each, String text, int sortOrder) {
        CatalogQuestionEntity draft = new CatalogQuestionEntity(subtopicId, text, each.answer().strip(),
                parse(Difficulty.class, each.difficulty()), sortOrder);
        QuestionType type = parse(QuestionType.class, each.type());
        boolean choice = type == QuestionType.MULTIPLE_CHOICE;
        draft.describeDraft(type, blankToNull(each.explanation()),
                codeBelongsToQuestion(each) ? null : blankToNull(each.code()),
                choice ? each.options().stream().map(option -> option.replaceAll("\\s+", " ").strip())
                        .collect(Collectors.joining("\n")) : null,
                choice ? each.correctOption() : null, SOURCE);
        return draft;
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String text) {
        if (text == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, text.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static boolean tooLong(String text) {
        return text != null && text.length() > 20000;
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    private static String blankToNull(String text) {
        return isBlank(text) ? null : text.strip();
    }
}
