package com.studytrack.api.lesson;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.studytrack.api.llm.LlmProvider;

import java.time.Instant;
import java.util.List;

public final class LessonDtos {
    private LessonDtos() {
    }

    /** How a section is drawn. */
    public enum LessonSectionKind {
        TEXT, LIST, STEPS, TABLE, CODE, DIAGRAM
    }

    /** An arrow of a diagram between two boxes, which are named by their text. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LessonArrow(String from, String to, String label) {
    }

    /**
     * One part of the lesson, all plain text (never HTML). {@code text} may stand with any kind; of the others only
     * those of the kind are filled: {@code items} (LIST, STEPS), {@code headers} and {@code rows} (TABLE),
     * {@code language} and {@code code} (CODE), {@code arrows} (DIAGRAM).
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LessonSection(String title, LessonSectionKind kind, String text, List<String> items,
                                List<String> headers, List<List<String>> rows, String language, String code,
                                List<LessonArrow> arrows) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LessonContent(List<LessonSection> sections) {
    }

    /** {@code subtopicId} is null for the topic as a whole. */
    public record LessonResponse(Long topicId, Long subtopicId, LessonContent content, LlmProvider provider, String model,
                                 Instant updatedAt) {
    }
}
