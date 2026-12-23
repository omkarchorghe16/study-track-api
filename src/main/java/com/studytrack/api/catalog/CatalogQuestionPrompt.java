package com.studytrack.api.catalog;

import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** What the model is asked for when drafting the questions of one subtopic. */
final class CatalogQuestionPrompt {
    private static final String SYSTEM = """
            You write study questions for software developers preparing for work and interviews. Be technically exact;
            when unsure about a fact, leave that question out. Write exactly the questions asked for, with the given
            difficulty and type. Ask what people are really asked at work or in interviews; no contrived exercises.
            Plain text only. A question that refers to code must contain that code, between ``` lines. SCENARIO
            describes a realistic problem at work and asks what you would do.
            shortAnswer: what to say in an interview, 1 to 3 sentences.
            explanation: 1 to 3 short paragraphs on why, with common mistakes.
            codeExample: a small example without ``` lines, or "" when code does not help.
            options: for MULTIPLE_CHOICE exactly four options, otherwise []. correctOption: the position of the right
            option counting from 0, otherwise -1. Exactly one option may be right: check every other option is false.
            CODE_OUTPUT questions show complete code and ask what it prints.""";

    private CatalogQuestionPrompt() {
    }

    /** Types per difficulty, rotated from subtopic to subtopic so a topic gets a mix. */
    private static final List<List<String>> MIXES = List.of(
            List.of("THEORY", "MULTIPLE_CHOICE", "CODING"),
            List.of("THEORY", "CODE_OUTPUT", "SCENARIO"),
            List.of("MULTIPLE_CHOICE", "SCENARIO", "CODE_OUTPUT"));

    static LlmExtractionRequest buildRequest(String topicName, String subtopicPath, List<String> existingQuestions,
                                             long mix) {
        List<String> types = MIXES.get((int) Math.floorMod(mix, (long) MIXES.size()));
        String user = "Topic: " + topicName + "\nSubtopic: " + subtopicPath
                + "\nWrite: EASY " + types.get(0) + ", MEDIUM " + types.get(1) + ", HARD " + types.get(2) + "."
                + (existingQuestions.isEmpty() ? "" : "\nAlready asked, do not repeat:\n- " + String.join("\n- ", existingQuestions));
        return new LlmExtractionRequest(SYSTEM, user, schema(), null, null);
    }

    private static Map<String, Object> schema() {
        Map<String, Object> text = Map.of("type", "string");
        Map<String, Object> properties = Map.of(
                "type", Map.of("type", "string", "enum", Arrays.stream(QuestionType.values()).map(Enum::name).toList()),
                "difficulty", Map.of("type", "string", "enum", List.of("EASY", "MEDIUM", "HARD")),
                "question", text,
                "shortAnswer", text,
                "explanation", text,
                "codeExample", text,
                "options", Map.of("type", "array", "items", text),
                "correctOption", Map.of("type", "integer"));
        Map<String, Object> question = object(properties);
        return object(Map.of("questions", Map.of("type", "array", "items", question)));
    }

    /** Strict mode wants every property required and no others. */
    private static Map<String, Object> object(Map<String, Object> properties) {
        return Map.of("type", "object", "additionalProperties", false,
                "properties", properties, "required", properties.keySet().stream().sorted().toList());
    }
}
