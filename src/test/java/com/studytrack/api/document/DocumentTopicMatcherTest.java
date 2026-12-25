package com.studytrack.api.document;

import com.studytrack.api.document.DocumentTopicMatcher.KnownTopic;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DocumentTopicMatcherTest {
    private static final List<KnownTopic> KNOWN = List.of(
            new KnownTopic("Core Java", Set.of("Collections", "Multithreading", "Basics")),
            new KnownTopic("Spring Boot", Set.of("Auto-configuration", "Basics")),
            new KnownTopic("Java", Set.of()));

    @Test
    void findsATopicNamedInTheFileNameOrAHeading() {
        assertEquals(List.of("Spring Boot"),
                DocumentTopicMatcher.findTopics("spring-boot_notes.docx", List.of("Intro"), KNOWN));
        assertEquals(List.of("Core Java", "Java"),
                DocumentTopicMatcher.findTopics("notes.pdf", List.of("1. Core Java"), KNOWN));
    }

    @Test
    void needsTwoSubtopicsWhenTheTopicIsNotNamedAndIgnoresGeneralWords() {
        assertEquals(List.of("Core Java"),
                DocumentTopicMatcher.findTopics("notes.md", List.of("Collections", "Multithreading"), KNOWN));
        assertEquals(List.of(), DocumentTopicMatcher.findTopics("notes.md", List.of("Collections", "Basics"), KNOWN));
    }

    @Test
    void matchesWholeWordsOnly() {
        assertEquals(List.of(), DocumentTopicMatcher.findTopics("javascript.txt", List.of(), KNOWN));
    }
}
