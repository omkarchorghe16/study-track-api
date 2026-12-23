package com.studytrack.api.catalog;

import com.studytrack.api.item.Difficulty;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogQuestionContentTest {
    @Test
    void aTitleHoldsTheWordsNotTheCode() {
        assertThat(CatalogQuestionContent.titleOf("What prints?\n```java\nint a;\n```")).isEqualTo("What prints?");
        assertThat(CatalogQuestionContent.titleOf("```java\nint a;\n```\nWhat does this print?"))
                .isEqualTo("What does this print?");
        assertThat(CatalogQuestionContent.titleOf("```java\nint a;\n```")).isEqualTo("Code question");
    }

    @Test
    void theShortAnswerIsKeptApartFromTheExplanationAndTheOptions() {
        CatalogQuestionEntity question = new CatalogQuestionEntity(1L, "Which one?", "The second.", Difficulty.EASY, 0);
        question.describeDraft(QuestionType.MULTIPLE_CHOICE, "Because of the order.", "int a;", "A\nB", 1, "test");

        var template = CatalogQuestionContent.toTemplate(question);

        assertThat(template.questionHtml()).isEqualTo("<p>Which one?</p>");
        assertThat(template.answerHtml()).contains("Correct answer: B) B", "The second.").doesNotContain("order");
        assertThat(template.explanationHtml()).contains("Because of the order.", "int a;");
        assertThat(template.choices()).containsExactly("A", "B");
        assertThat(template.correctOption()).isEqualTo(1);
    }
}
