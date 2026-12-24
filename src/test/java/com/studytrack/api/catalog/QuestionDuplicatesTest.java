package com.studytrack.api.catalog;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestionDuplicatesTest {
    @Test
    void rejectsRepeatsAndRewordingsButKeepsDifferentQuestions() {
        QuestionDuplicates duplicates = new QuestionDuplicates(
                List.of("What is the difference between ArrayList and LinkedList?"));

        assertFalse(duplicates.addIfNew("what is the difference between ArrayList and  LinkedList"));
        assertFalse(duplicates.addIfNew("Explain the difference between LinkedList and ArrayList."));
        assertTrue(duplicates.addIfNew("What is the difference between HashMap and TreeMap?"));
        assertFalse(duplicates.addIfNew("How does a HashMap and a TreeMap difference?"));
        assertTrue(duplicates.addIfNew("What does this print?\n```\nx++;\n```"));
        assertTrue(duplicates.addIfNew("What does this print?\n```\nx--;\n```"));
    }
}
