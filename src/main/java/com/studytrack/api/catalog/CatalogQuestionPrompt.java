package com.studytrack.api.catalog;

import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** What the model is asked for when drafting the questions of one subtopic. */
final class CatalogQuestionPrompt {
    private static final String SYSTEM = """
            You write study questions for software developers preparing for work and interviews. Be technically exact;
            when unsure about a fact, leave that question out. Write between 10 and 20 new questions, fewer only when
            the subtopic has no more worth asking, mixing EASY, MEDIUM and HARD and the question types. None may
            ask the same thing as another, or as one already asked, even in other words. Ask what people are really asked at work or in interviews; no contrived exercises.
            Code is in the role's own programming language, Java for a Java role. Use another language only when the topic or
            subtopic is about that language, such as SQL or JavaScript. When behaviour depends on a version, name the version.
            Plain text only. A question that refers to code must contain that code, between ``` lines. SCENARIO
            describes a realistic problem at work and asks what you would do.
            shortAnswer: what to say in an interview, 1 to 3 sentences.
            explanation: 1 or 2 sentences on why, with the common mistake.
            codeExample: a few lines without ``` lines, only when the answer needs code, else "".
            options: for MULTIPLE_CHOICE exactly four options, otherwise []. correctOption: the position of the right
            option counting from 0, otherwise -1. Exactly one option may be right: check every other option is false.
            CODE_OUTPUT questions show complete code and ask what it prints.""";

    private CatalogQuestionPrompt() {
    }

    static LlmExtractionRequest buildRequest(String roleName, String topicName, String subtopicPath,
                                             List<String> existingQuestions, Integer count) {
        String user = "Role: " + roleName + "\nTopic: " + topicName + "\nSubtopic: " + subtopicPath
                + (count == null ? "" : "\nWrite exactly " + count + " new questions this time, not more.")
                + (existingQuestions.isEmpty() ? "" : "\nAlready asked in this topic, do not repeat:\n- "
                + String.join("\n- ", existingQuestions.stream().map(CatalogQuestionPrompt::shorten).toList()));
        return new LlmExtractionRequest(SYSTEM, user, schema(), null, null);
    }

    /** The start of a question is enough to recognise it, and keeps the request small. */
    private static String shorten(String question) {
        String line = question.replaceAll("\\s+", " ").strip();
        return line.length() > 160 ? line.substring(0, 160) : line;
    }

    private static final String SUBTOPICS = """
            You plan the syllabus of one topic for someone preparing to work and interview in a job role. Name up to 5
            subtopics that are missing and worth studying; give none when the topic is already covered. Never name
            one that is there already, even in other words. Names are short and plain; no numbering.""";

    static LlmExtractionRequest buildSubtopicsRequest(String roleName, String topicName, List<String> existing) {
        String user = "Role: " + roleName + "\nTopic: " + topicName + "\nSubtopics already there:\n- "
                + String.join("\n- ", existing);
        Map<String, Object> names = Map.of("type", "array", "items", Map.of("type", "string"));
        return new LlmExtractionRequest(SUBTOPICS, user, object(Map.of("subtopics", names)), null, null);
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
