package com.studytrack.api.catalog;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class QuestionWordingTest {
    @Test
    void usesTheClearerWordingWithoutANumberAndAsPlainText() {
        assertEquals("<p>What is a List&lt;String&gt; in Java?</p>",
                QuestionWording.reword("<p>list of string?</p>", "Q1. What is a List<String> in Java?"));
    }

    @Test
    void keepsTheCodeTableAndPictureOfTheQuestion() {
        assertEquals("<p>What does this print?</p><pre><code>a\n  b</code></pre><p><img src=\"x\"></p>"
                        + "<table><tbody><tr><td><img src=\"y\"></td></tr></tbody></table>",
                QuestionWording.reword("<p>output?</p><pre><code>a\n  b</code></pre><p><img src=\"x\"></p>"
                        + "<table><tbody><tr><td><img src=\"y\"></td></tr></tbody></table>", "What does this print?"));
    }

    @Test
    void leavesTheQuestionWhenThereIsNoBetterWording() {
        String question = "<p>What is a <strong>map</strong>?</p>";
        assertNull(QuestionWording.reword(question, null));
        assertNull(QuestionWording.reword(question, " "));
        assertNull(QuestionWording.reword(question, "3."));
        assertNull(QuestionWording.reword(question, "what is a map?"));
        assertNull(QuestionWording.reword(question, "x".repeat(1001)));
    }
}
