package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogCsvReader.CatalogCsvRow;
import com.studytrack.api.catalog.CatalogDtos.CatalogImportResponse;
import com.studytrack.api.item.Difficulty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Adds tracks, topics and subtopics from a catalog CSV. Additive and repeatable: rows that already exist
 * (matched by name, ignoring case) are left alone, nothing is ever deleted. Callers check who may import;
 * this class does not.
 */
@Service
public class CatalogImportService {
    private static final String SUBTOPIC_PATH_SEPARATOR = ">";
    private static final int MAX_TRACK_NAME_LENGTH = 120;
    private static final int MAX_TOPIC_NAME_LENGTH = 120;
    private static final int MAX_SUBTOPIC_NAME_LENGTH = 200;
    private static final int MAX_QUESTION_LENGTH = 1000;
    private static final int MAX_ANSWER_LENGTH = 20000;
    private static final int MAX_REJECTED_MESSAGES = 20;

    private final CatalogCsvReader catalogCsvReader;
    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;
    private final CatalogQuestionRepository catalogQuestionRepository;

    public CatalogImportService(CatalogCsvReader catalogCsvReader, CatalogTrackRepository catalogTrackRepository,
                                CatalogTopicRepository catalogTopicRepository,
                                CatalogSubtopicRepository catalogSubtopicRepository,
                                CatalogQuestionRepository catalogQuestionRepository) {
        this.catalogCsvReader = catalogCsvReader;
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogSubtopicRepository = catalogSubtopicRepository;
        this.catalogQuestionRepository = catalogQuestionRepository;
    }

    /**
     * Imports every usable row in one transaction; unusable rows are reported, not fatal. The admin's upload is the
     * approval: what it adds, and a hidden role or topic it names, is visible at once.
     */
    @Transactional
    public CatalogImportResponse importCatalogCsv(byte[] content) {
        return importRows(content, false);
    }

    /** Fills an empty catalog from the shipped files, which need no approval. */
    @Transactional
    public CatalogImportResponse importShippedCsv(byte[] content) {
        return importRows(content, false);
    }

    /** A role shipped after the catalog was filled: hidden until an admin approves it by showing it. */
    @Transactional
    public CatalogImportResponse importNewShippedRole(byte[] content) {
        return importRows(content, true);
    }

    private CatalogImportResponse importRows(byte[] content, boolean needsApproval) {
        List<CatalogCsvRow> rows = catalogCsvReader.readRows(content);
        ImportRun run = new ImportRun(needsApproval);
        for (CatalogCsvRow row : rows) {
            String problem = findRowProblem(row);
            if (problem != null) {
                run.rejectRow(row.lineNumber(), problem);
                continue;
            }
            CatalogTrackEntity track = run.findOrCreateTrack(row.track());
            CatalogTopicEntity topic = run.findOrCreateTopic(track, row.topic());
            if (row.subtopicPath() != null) {
                CatalogSubtopicEntity subtopic = run.addSubtopicPath(topic, splitSubtopicPath(row.subtopicPath()));
                if (row.question() != null && subtopic != null) {
                    run.addQuestion(subtopic, row);
                }
            }
        }
        return run.toResponse(rows.size());
    }

    private static String findRowProblem(CatalogCsvRow row) {
        if (row.track() == null || row.topic() == null) {
            return "needs a track and a topic";
        }
        if (row.question() != null && (row.subtopicPath() == null || splitSubtopicPath(row.subtopicPath()).isEmpty())) {
            return "a question needs a subtopic_path";
        }
        if (row.question() != null && row.question().length() > MAX_QUESTION_LENGTH) {
            return "the question is longer than " + MAX_QUESTION_LENGTH + " characters";
        }
        if (row.answer() != null && row.answer().length() > MAX_ANSWER_LENGTH) {
            return "the answer is longer than " + MAX_ANSWER_LENGTH + " characters";
        }
        if (row.difficulty() != null && parseDifficulty(row.difficulty()) == null) {
            return "difficulty must be EASY, MEDIUM or HARD";
        }
        if (row.track().length() > MAX_TRACK_NAME_LENGTH || row.topic().length() > MAX_TOPIC_NAME_LENGTH) {
            return "track or topic name is longer than " + MAX_TOPIC_NAME_LENGTH + " characters";
        }
        if (row.subtopicPath() != null && splitSubtopicPath(row.subtopicPath()).stream()
                .anyMatch(name -> name.length() > MAX_SUBTOPIC_NAME_LENGTH)) {
            return "a subtopic name is longer than " + MAX_SUBTOPIC_NAME_LENGTH + " characters";
        }
        return null;
    }

    private static List<String> splitSubtopicPath(String subtopicPath) {
        return Arrays.stream(subtopicPath.split(SUBTOPIC_PATH_SEPARATOR))
                .map(String::strip)
                .filter(name -> !name.isEmpty())
                .toList();
    }

    /** The difficulty named by the text (ignoring case), or null when it is not one of them. */
    private static Difficulty parseDifficulty(String text) {
        try {
            return Difficulty.valueOf(text.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static String keyOf(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    private static String normalizeSpaces(String text) {
        return text.strip().replaceAll("\\s+", " ");
    }

    /** State of one import: what exists (loaded once per track or topic) and what was added. */
    private final class ImportRun {
        private final Map<String, CatalogTrackEntity> tracksByName = new HashMap<>();
        private final Map<Long, List<CatalogTopicEntity>> topicsByTrackId = new HashMap<>();
        private final Map<Long, List<CatalogSubtopicEntity>> subtopicsByTopicId = new HashMap<>();
        private final Map<Long, List<CatalogQuestionEntity>> questionsBySubtopicId = new HashMap<>();
        private final List<String> rejectedMessages = new ArrayList<>();
        private int rejectedRowCount;
        private int tracksAdded;
        private int topicsAdded;
        private int subtopicsAdded;
        private int questionsAdded;

        private final boolean needsApproval;

        ImportRun(boolean needsApproval) {
            this.needsApproval = needsApproval;
            for (CatalogTrackEntity track : catalogTrackRepository.findAllByOrderBySortOrderAscNameAsc()) {
                tracksByName.put(keyOf(track.getName()), track);
            }
        }

        void rejectRow(int lineNumber, String problem) {
            rejectedRowCount++;
            if (rejectedMessages.size() < MAX_REJECTED_MESSAGES) {
                rejectedMessages.add("Line " + lineNumber + ": " + problem);
            }
        }

        CatalogTrackEntity findOrCreateTrack(String name) {
            CatalogTrackEntity existing = tracksByName.get(keyOf(name));
            if (existing != null) {
                if (!needsApproval && !existing.isVisible()) {
                    existing.setVisible(true);
                }
                return existing;
            }
            int sortOrder = tracksByName.values().stream().mapToInt(CatalogTrackEntity::getSortOrder).max().orElse(-1) + 1;
            CatalogTrackEntity track = new CatalogTrackEntity(name, sortOrder);
            track.setVisible(!needsApproval);
            CatalogTrackEntity created = catalogTrackRepository.save(track);
            tracksByName.put(keyOf(name), created);
            topicsByTrackId.put(created.getId(), new ArrayList<>());
            tracksAdded++;
            return created;
        }

        CatalogTopicEntity findOrCreateTopic(CatalogTrackEntity track, String name) {
            List<CatalogTopicEntity> topics = topicsByTrackId.computeIfAbsent(track.getId(),
                    trackId -> new ArrayList<>(catalogTopicRepository.findByTrackIdOrderBySortOrderAscNameAsc(trackId)));
            for (CatalogTopicEntity topic : topics) {
                if (topic.getName().equalsIgnoreCase(name)) {
                    if (!needsApproval && !topic.isVisible()) {
                        topic.setVisible(true);
                    }
                    return topic;
                }
            }
            int sortOrder = topics.stream().mapToInt(CatalogTopicEntity::getSortOrder).max().orElse(-1) + 1;
            CatalogTopicEntity topic = new CatalogTopicEntity(track.getId(), name, sortOrder);
            // Under a new role the role itself waits, so approving it shows all its topics.
            topic.setVisible(!needsApproval || !track.isVisible());
            CatalogTopicEntity created = catalogTopicRepository.save(topic);
            topics.add(created);
            subtopicsByTopicId.put(created.getId(), new ArrayList<>());
            topicsAdded++;
            return created;
        }

        /** Creates what is missing of the path and returns its last subtopic, or null for an empty path. */
        CatalogSubtopicEntity addSubtopicPath(CatalogTopicEntity topic, List<String> names) {
            List<CatalogSubtopicEntity> subtopics = subtopicsByTopicId.computeIfAbsent(topic.getId(),
                    topicId -> new ArrayList<>(
                            catalogSubtopicRepository.findByCatalogTopicIdOrderBySortOrderAscIdAsc(topicId)));
            CatalogSubtopicEntity subtopic = null;
            for (String name : names) {
                subtopic = findOrCreateSubtopic(topic.getId(), subtopics, subtopic == null ? null : subtopic.getId(), name);
            }
            return subtopic;
        }

        void addQuestion(CatalogSubtopicEntity subtopic, CatalogCsvRow row) {
            List<CatalogQuestionEntity> questions = questionsBySubtopicId.computeIfAbsent(subtopic.getId(),
                    subtopicId -> new ArrayList<>(
                            catalogQuestionRepository.findByCatalogSubtopicIdOrderBySortOrderAscIdAsc(subtopicId)));
            String normalizedQuestion = normalizeSpaces(row.question());
            int nextSortOrder = 0;
            for (CatalogQuestionEntity existing : questions) {
                if (normalizeSpaces(existing.getQuestion()).equalsIgnoreCase(normalizedQuestion)) {
                    return;
                }
                nextSortOrder = Math.max(nextSortOrder, existing.getSortOrder() + 1);
            }
            Difficulty difficulty = row.difficulty() == null ? Difficulty.MEDIUM : parseDifficulty(row.difficulty());
            CatalogQuestionEntity question = new CatalogQuestionEntity(subtopic.getId(), row.question(),
                    row.answer(), difficulty, nextSortOrder);
            questions.add(catalogQuestionRepository.save(question));
            questionsAdded++;
        }

        private CatalogSubtopicEntity findOrCreateSubtopic(Long topicId, List<CatalogSubtopicEntity> subtopics, Long parentId,
                                                     String name) {
            int nextSortOrder = 0;
            for (CatalogSubtopicEntity subtopic : subtopics) {
                if (!Objects.equals(subtopic.getParentId(), parentId)) {
                    continue;
                }
                if (subtopic.getName().equalsIgnoreCase(name)) {
                    if (subtopic.isPending()) {
                        subtopic.setVisible(true);
                    }
                    return subtopic;
                }
                nextSortOrder = Math.max(nextSortOrder, subtopic.getSortOrder() + 1);
            }
            CatalogSubtopicEntity created = catalogSubtopicRepository.save(
                    new CatalogSubtopicEntity(topicId, parentId, name, nextSortOrder));
            subtopics.add(created);
            subtopicsAdded++;
            return created;
        }

        CatalogImportResponse toResponse(int rowsRead) {
            return new CatalogImportResponse(rowsRead, tracksAdded, topicsAdded, subtopicsAdded, questionsAdded,
                    rejectedRowCount, List.copyOf(rejectedMessages));
        }
    }
}
