package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogContentDtos.FoundQuestion;
import com.studytrack.api.catalog.CatalogContentDtos.FoundQuestions;
import com.studytrack.api.catalog.CatalogContentDtos.SubtopicRow;
import com.studytrack.api.user.CurrentUser;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Finds catalog questions by words. Each word has to be in the role, the topic, the subtopic path or the question,
 * in any order. Only one page of questions is read. Admin only.
 */
@Service
public class CatalogQuestionSearchService {
    private static final int MAX_WORDS = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final CatalogContentService catalogContentService;
    private final CatalogQuestionRepository catalogQuestionRepository;
    private final CurrentUser currentUser;

    public CatalogQuestionSearchService(CatalogContentService catalogContentService,
                                        CatalogQuestionRepository catalogQuestionRepository,
                                        CurrentUser currentUser) {
        this.catalogContentService = catalogContentService;
        this.catalogQuestionRepository = catalogQuestionRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public FoundQuestions search(String search, int page, int size) {
        currentUser.requireAdmin();
        List<String> words = Arrays.stream(search.toLowerCase(Locale.ROOT).split("\\s+"))
                .filter(word -> !word.isEmpty())
                .limit(MAX_WORDS)
                .toList();
        if (words.isEmpty()) {
            return new FoundQuestions(List.of(), 0);
        }
        Map<Long, SubtopicRow> subtopics = catalogContentService.listAll().stream()
                .collect(Collectors.toMap(SubtopicRow::catalogSubtopicId, Function.identity()));
        Page<CatalogQuestionEntity> found = catalogQuestionRepository.findAll(matching(words, subtopics),
                PageRequest.of(Math.max(0, page), Math.clamp(size, 1, MAX_PAGE_SIZE),
                        Sort.by("catalogSubtopicId", "sortOrder", "id")));
        List<FoundQuestion> items = found.stream().map(question -> {
            SubtopicRow where = subtopics.get(question.getCatalogSubtopicId());
            return new FoundQuestion(question.getId(), where.role(), where.topic(), where.path(),
                    question.getQuestion(), question.getAnswer(), question.getStatus() == QuestionStatus.DRAFT,
                    question.getQuestionHtml(), question.getAnswerHtml());
        }).toList();
        return new FoundQuestions(items, found.getTotalElements());
    }

    /** A word is met by the question itself, or by being in the names above it. */
    private static Specification<CatalogQuestionEntity> matching(List<String> words, Map<Long, SubtopicRow> subtopics) {
        return (question, query, builder) -> builder.and(words.stream().map(word -> {
            String pattern = "%" + word.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
            Predicate asked = builder.like(builder.lower(question.get("question")), pattern, '!');
            List<Long> named = subtopics.values().stream()
                    .filter(row -> (row.role() + " " + row.topic() + " " + row.path()).toLowerCase(Locale.ROOT)
                            .contains(word))
                    .map(SubtopicRow::catalogSubtopicId)
                    .toList();
            return named.isEmpty() ? asked : builder.or(asked, question.get("catalogSubtopicId").in(named));
        }).toArray(Predicate[]::new));
    }
}
