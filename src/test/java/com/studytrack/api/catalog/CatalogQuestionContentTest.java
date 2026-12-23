package com.studytrack.api.catalog;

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
}
