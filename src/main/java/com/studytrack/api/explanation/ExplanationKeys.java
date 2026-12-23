package com.studytrack.api.explanation;

import com.studytrack.api.item.ItemContent;

/** The key a shared explanation is saved and found by: the topic name and the question text. */
final class ExplanationKeys {
    private ExplanationKeys() {
    }

    /** Same topic name and question text, ignoring case and spacing, give the same key (SHA-256, hex). */
    static String of(String topicName, String questionText) {
        return ItemContent.computeContentHash(topicName + " > " + questionText, null);
    }
}
