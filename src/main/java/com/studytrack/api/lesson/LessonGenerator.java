package com.studytrack.api.lesson;

import com.studytrack.api.lesson.LessonDtos.LessonArrow;
import com.studytrack.api.lesson.LessonDtos.LessonContent;
import com.studytrack.api.lesson.LessonDtos.LessonSection;
import com.studytrack.api.lesson.LessonDtos.LessonSectionKind;
import com.studytrack.api.llm.LlmClient;
import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;
import com.studytrack.api.llm.LlmDtos.LlmExtractionResult;
import com.studytrack.api.llm.LlmException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Asks the AI for a lesson and checks the answer. When the reply is not usable JSON it asks once more with a
 * correction; a second failure is an {@link LlmException} with reason INVALID_ANSWER.
 */
@Component
public class LessonGenerator {
    static final int MAX_SECTIONS = 20;
    static final int MAX_ARROWS = 20;
    static final int MAX_BOX_LENGTH = 40;
    private static final int MAX_ITEMS = 20;
    private static final int MAX_CODE_LENGTH = 6000;
    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .build();

    /** Returns the lesson as the JSON that is stored. */
    public String generateLesson(LlmClient client, LlmExtractionRequest request) {
        LlmExtractionResult result = client.extract(request);
        try {
            return parse(result.text());
        } catch (InvalidLessonException exception) {
            LlmExtractionRequest retry = request.withCorrection(result.text(),
                    LessonPrompt.CORRECTION_MESSAGE.formatted(exception.getMessage()));
            try {
                return parse(client.extract(retry).text());
            } catch (InvalidLessonException second) {
                throw new LlmException(LlmException.Reason.INVALID_ANSWER, "The AI did not return a usable explanation");
            }
        }
    }

    /** Reads, cleans and writes the model's JSON again. */
    static String parse(String text) {
        LessonContent raw;
        try {
            raw = MAPPER.readValue(text, LessonContent.class);
        } catch (Exception exception) {
            throw new InvalidLessonException("not valid JSON");
        }
        return toStored(raw);
    }

    /** Cleans the lesson and writes it as the JSON that is stored. */
    static String toStored(LessonContent raw) {
        if (raw == null || raw.sections() == null) {
            throw new InvalidLessonException("there are no sections");
        }
        List<LessonSection> sections = raw.sections().stream().filter(Objects::nonNull).map(LessonGenerator::clean)
                .filter(LessonGenerator::hasContent).limit(MAX_SECTIONS).toList();
        if (sections.isEmpty()) {
            throw new InvalidLessonException("every section is empty");
        }
        try {
            return MAPPER.writeValueAsString(new LessonContent(sections));
        } catch (Exception exception) {
            throw new IllegalStateException("Lesson cannot be written as JSON", exception);
        }
    }

    static LessonContent readStored(String json) {
        try {
            return MAPPER.readValue(json, LessonContent.class);
        } catch (Exception exception) {
            throw new IllegalStateException("Stored lesson is not valid JSON", exception);
        }
    }

    /** Keeps what the section's kind uses. A section without it, but with text, becomes a TEXT one. */
    private static LessonSection clean(LessonSection raw) {
        LessonSectionKind kind = raw.kind() == null ? LessonSectionKind.TEXT : raw.kind();
        List<String> items = kind == LessonSectionKind.LIST || kind == LessonSectionKind.STEPS
                ? listOf(raw.items()).stream().map(LessonGenerator::strip).filter(item -> !item.isEmpty()).limit(MAX_ITEMS).toList()
                : List.of();
        List<String> headers = kind == LessonSectionKind.TABLE
                ? listOf(raw.headers()).stream().map(LessonGenerator::strip).toList() : List.of();
        // Rows are kept only when they fit the headers, so the table is never ragged.
        List<List<String>> rows = headers.size() < 2 ? List.of() : listOf(raw.rows()).stream()
                .filter(row -> row != null && row.size() == headers.size())
                .map(row -> row.stream().map(LessonGenerator::strip).toList()).limit(MAX_ITEMS).toList();
        String code = kind == LessonSectionKind.CODE && raw.code() != null ? raw.code().stripTrailing() : "";
        List<LessonArrow> arrows = kind == LessonSectionKind.DIAGRAM
                ? listOf(raw.arrows()).stream().filter(Objects::nonNull).map(LessonGenerator::cleanArrow)
                        .filter(arrow -> !arrow.from().isEmpty() && !arrow.to().isEmpty() && !arrow.from().equals(arrow.to()))
                        .distinct().limit(MAX_ARROWS).toList()
                : List.of();
        boolean filled = !items.isEmpty() || !rows.isEmpty() || !code.isBlank() || !arrows.isEmpty();
        return new LessonSection(strip(raw.title()), filled ? kind : LessonSectionKind.TEXT, strip(raw.text()), items,
                rows.isEmpty() ? List.of() : headers, rows,
                code.isBlank() ? "" : strip(raw.language()).toLowerCase(Locale.ROOT), shorten(code, MAX_CODE_LENGTH), arrows);
    }

    private static LessonArrow cleanArrow(LessonArrow raw) {
        return new LessonArrow(shorten(strip(raw.from()), MAX_BOX_LENGTH), shorten(strip(raw.to()), MAX_BOX_LENGTH),
                shorten(strip(raw.label()), MAX_BOX_LENGTH));
    }

    private static boolean hasContent(LessonSection section) {
        return section.kind() != LessonSectionKind.TEXT || !section.text().isEmpty();
    }

    private static <T> List<T> listOf(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static String strip(String text) {
        return text == null ? "" : text.strip();
    }

    private static String shorten(String text, int length) {
        return text.length() > length ? text.substring(0, length - 1) + "…" : text;
    }

    /** The reply is not a lesson we can use; the message says why, for the correction prompt. */
    static final class InvalidLessonException extends RuntimeException {
        InvalidLessonException(String message) {
            super(message);
        }
    }
}
