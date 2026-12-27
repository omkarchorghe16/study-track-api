package com.studytrack.api.catalog;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Says whether a question repeats one that is there already: the same text, or nearly the same words. It cannot
 * see that two differently worded questions mean the same; the AI is asked to avoid those.
 */
final class QuestionDuplicates {
    /** Share of common words from which two questions count as one. */
    private static final double SAME = 0.8;
    private static final Set<String> FILLER = Set.of("a", "an", "and", "are", "between", "can", "describe", "do",
            "does", "explain", "how", "in", "is", "of", "the", "to", "what", "when", "why", "would", "you");

    private final List<String> texts = new ArrayList<>();
    private final List<Set<String>> words = new ArrayList<>();

    QuestionDuplicates(List<String> existing) {
        existing.forEach(this::remember);
    }

    /** Every question of the catalog, in its own wording and in that of the document it was read from. */
    static QuestionDuplicates ofCatalog(JdbcTemplate jdbcTemplate) {
        return new QuestionDuplicates(jdbcTemplate.queryForList("""
                SELECT question FROM study_track.catalog_questions
                UNION ALL
                SELECT source_question FROM study_track.catalog_questions WHERE source_question IS NOT NULL""",
                String.class));
    }

    /** Keeps both wordings of one question; false when either repeats a question kept before. */
    boolean addIfNew(String question, String otherWording) {
        boolean repeated = repeats(question) || repeats(otherWording);
        remember(question);
        remember(otherWording);
        return !repeated;
    }

    /** Keeps the question and returns true, unless it repeats one kept before. */
    boolean addIfNew(String question) {
        if (repeats(question)) {
            return false;
        }
        remember(question);
        return true;
    }

    /** Whether the question repeats one kept; keeps nothing. */
    boolean repeats(String question) {
        String text = textOf(question);
        // In code, one character can change the answer, so code questions must match exactly.
        Set<String> own = hasCode(question) ? Set.of() : wordsOf(text);
        return texts.contains(text) || words.stream().anyMatch(other -> similar(own, other));
    }

    private void remember(String question) {
        String text = textOf(question);
        texts.add(text);
        words.add(hasCode(question) ? Set.of() : wordsOf(text));
    }

    private static boolean hasCode(String question) {
        return question.contains("```");
    }

    private static String textOf(String question) {
        return question.toLowerCase(java.util.Locale.ROOT).replace("```", " ").replaceAll("\\s+", " ").strip();
    }

    private static Set<String> wordsOf(String text) {
        return Arrays.stream(text.split("[^\\p{L}\\p{N}+#=!<>&|]+"))
                .filter(word -> !word.isEmpty() && !FILLER.contains(word))
                .collect(Collectors.toSet());
    }

    private static boolean similar(Set<String> one, Set<String> other) {
        if (one.isEmpty() || other.isEmpty()) {
            return false;
        }
        Set<String> common = new HashSet<>(one);
        common.retainAll(other);
        return (double) common.size() / (one.size() + other.size() - common.size()) >= SAME;
    }
}
