package com.studytrack.api.catalog;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestionNumbersTest {
    @Test
    void takesOffTheNumberHoweverItIsWritten() {
        assertEquals("<p>What is a map?</p>", QuestionNumbers.strip("<p>1. What is a map?</p>"));
        assertEquals("<p>What is a map?</p>", QuestionNumbers.strip("<p>Q12: What is a map?</p>"));
        assertEquals("<p>What is a map?</p>", QuestionNumbers.strip("<p><strong>3)</strong> What is a map?</p>"));
        assertEquals("<p>What is a map?</p>", QuestionNumbers.strip("<ol><li>What is a map?</li></ol>"));
        assertEquals("<p><strong>What is a map?</strong></p>",
                QuestionNumbers.strip("<p><strong>Question 4 - What is a map?</strong></p>"));
        for (String start : new String[]{"*Q13. ", "* Q29). ", "Q.", "*", "• ", "Q7) - ", "1.2. ", "1.", "(4) ", "** Ques 5: "}) {
            assertEquals("<p>What is a map?</p>", QuestionNumbers.strip("<p>" + start + "What is a map?</p>"), start);
        }
    }

    @Test
    void knowsALabelledQuestionFromAnAnswer() {
        for (String question : new String[]{"*Q13. What is JIT", "* Q29). JIT", "Q.what", "Question 5 JIT"}) {
            assertTrue(QuestionNumbers.isLabelled(question), question);
        }
        for (String answer : new String[]{"1. First step", "Queue is ordered", "* a point", "Questions follow"}) {
            assertFalse(QuestionNumbers.isLabelled(answer), answer);
        }
    }

    @Test
    void leavesNumbersThatBelongToTheQuestion() {
        for (String kept : new String[]{"<p>3.14 is which constant?</p>", "<p>2-3 ways to make a thread?</p>",
                "<p>Java 8 added what?</p>", "<p>*args and **kwargs: what are they?</p>",
                "<p>Queue or stack?</p>", "<p>Q-learning is what?</p>", "<p>401 or 403: which one?</p>"}) {
            assertEquals(kept, QuestionNumbers.strip(kept));
        }
    }
}
