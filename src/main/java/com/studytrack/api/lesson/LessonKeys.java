package com.studytrack.api.lesson;

import com.studytrack.api.item.ItemContent;

import java.util.List;

/**
 * The key a lesson is saved and found by. Copies of one catalog topic share its lessons, whatever they are called;
 * topics of the same name in two roles do not. V48 computes the same keys in SQL.
 */
final class LessonKeys {
    private LessonKeys() {
    }

    /** {@code catalogTopicId} is null for a topic of the user's own, which goes by its name. */
    static String of(Long catalogTopicId, String topicName, List<String> subtopicNames) {
        String topic = catalogTopicId == null ? topicName : "catalog topic " + catalogTopicId;
        return ItemContent.computeContentHash(topic + " > " + String.join(" > ", subtopicNames), null);
    }
}
