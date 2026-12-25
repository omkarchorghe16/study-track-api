package com.studytrack.api.document;

import com.studytrack.api.catalog.CatalogTopicIndexService.RoleTopic;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentGrouperTest {
    private final DocumentGrouper grouper = new DocumentGrouper(List.of(
            new RoleTopic("Java Developer", "Core Java", Set.of("Collections: HashMap, TreeMap", "Wrapper classes")),
            new RoleTopic("Database Administrator", "Performance", Set.of("Indexes and query plans", "Deadlocks")),
            new RoleTopic("React Developer", "Performance", Set.of("Memoisation", "Code splitting"))), Set.of());

    @Test
    void goesByTheFileNameEvenWithoutSpaces() {
        assertEquals("Core Java", grouper.group("CoreJava.docx", "Performance matters.").orElseThrow().topic());
    }

    @Test
    void picksTheRoleWhoseSubtopicsTheTextTalksAbout() {
        var group = grouper.group("notes.txt", "Performance: query plans, indexes and deadlocks.").orElseThrow();

        assertEquals("Database Administrator", group.role());
    }

    @Test
    void prefersTheRoleWhoseLanguageTheTextKeepsNaming() {
        DocumentGrouper patterns = new DocumentGrouper(List.of(
                new RoleTopic("C++ Developer", "Design Patterns", Set.of("Singleton")),
                new RoleTopic("Java Developer", "Design Patterns and Principles", Set.of("Factory"))), Set.of());

        var group = patterns.group("DesignPatterns.docx", "A singleton in Java. A Java factory. More Java.");

        assertEquals("Java Developer", group.orElseThrow().role());
    }

    @Test
    void prefersARoleThePersonIsPreparingFor() {
        List<RoleTopic> git = List.of(new RoleTopic("DevOps Engineer", "Git", Set.of("Branches")),
                new RoleTopic("Platform Engineer", "Git", Set.of("Branches")));

        var group = new DocumentGrouper(git, Set.of("Platform Engineer")).group("Git.md", "Branches.");

        assertEquals("Platform Engineer", group.orElseThrow().role());
    }

    @Test
    void leavesAFileThatFitsNothing() {
        assertTrue(grouper.group("holiday.txt", "A list of places to visit.").isEmpty());
    }
}
