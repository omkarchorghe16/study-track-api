package com.studytrack.api.document;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Says which topics a document is about from its file name and headings: a topic is found when its name stands in one
 * of them, or when two of its subtopics do. No AI, so it is free and the text goes nowhere.
 */
final class DocumentTopicMatcher {
    static final int MAX_TOPICS = 5;
    private static final int FILE_NAME_SCORE = 5;
    private static final int HEADING_SCORE = 3;
    private static final int ENOUGH = 2;
    private static final int SHORTEST_SUBTOPIC = 4;
    private static final int MOST_TOPICS_SHARING_A_SUBTOPIC = 3;
    private static final Set<String> GENERAL_WORDS = Set.of("introduction", "basics", "overview", "summary",
            "examples", "best practices", "fundamentals", "advanced", "concepts", "interview questions");
    private static final Pattern NOT_A_WORD = Pattern.compile("[^\\p{L}\\p{N}+#]+");

    private DocumentTopicMatcher() {
    }

    /** A known topic and the names of its subtopics. */
    record KnownTopic(String name, Set<String> subtopics) {
    }

    static List<String> findTopics(String fileName, List<String> headings, List<KnownTopic> known) {
        String title = pad(fileName.replaceFirst("\\.[^.]+$", ""));
        List<String> lines = headings.stream().map(DocumentTopicMatcher::pad).toList();
        Map<String, Integer> sharedBy = new HashMap<>();
        known.forEach(topic -> topic.subtopics().forEach(name -> sharedBy.merge(pad(name), 1, Integer::sum)));
        Map<String, Integer> scores = new LinkedHashMap<>();
        for (KnownTopic topic : known) {
            String name = pad(topic.name());
            int score = title.contains(name) ? FILE_NAME_SCORE : 0;
            if (lines.stream().anyMatch(line -> line.contains(name))) {
                score += HEADING_SCORE;
            }
            for (String subtopic : topic.subtopics()) {
                String part = pad(subtopic);
                if (part.strip().length() >= SHORTEST_SUBTOPIC && !GENERAL_WORDS.contains(part.strip())
                        && sharedBy.get(part) <= MOST_TOPICS_SHARING_A_SUBTOPIC
                        && (title.contains(part) || lines.stream().anyMatch(line -> line.contains(part)))) {
                    score++;
                }
            }
            if (score >= ENOUGH) {
                scores.put(topic.name(), score);
            }
        }
        return new ArrayList<>(scores.entrySet()).stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .limit(MAX_TOPICS)
                .map(Map.Entry::getKey)
                .toList();
    }

    /** Lower-case words with a space at both ends, so that only whole words match. */
    private static String pad(String text) {
        return " " + NOT_A_WORD.matcher(text.toLowerCase(Locale.ROOT)).replaceAll(" ").strip() + " ";
    }
}
