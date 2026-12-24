package com.studytrack.api.catalog;

import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;

import java.util.List;
import java.util.Map;

/** What the model is asked for when suggesting roles and laying out a new role. */
final class CatalogRolePrompt {
    private static final String SUGGEST = """
            You help plan a study app for people preparing for jobs in the software industry. Name job roles that are
            really hired for today and are not in the list you are given, also not under another wording.
            name: the usual job title, at most 60 characters. description: one short sentence on what the person does.""";

    private static final String TOPICS = """
            You plan the syllabus for someone preparing to work and interview in one job role. Give 6 to 10 topics, in
            the order they are best studied, each with 4 to 8 subtopics. Names are short and plain; no numbering.""";

    private CatalogRolePrompt() {
    }

    static LlmExtractionRequest buildSuggestionRequest(List<String> existingRoles) {
        String user = "Suggest 15 roles. Already covered:\n- " + String.join("\n- ", existingRoles);
        Map<String, Object> role = object(Map.of("name", text(), "description", text()));
        return new LlmExtractionRequest(SUGGEST, user, object(Map.of("roles", array(role))), null, null);
    }

    static LlmExtractionRequest buildTopicsRequest(String roleName, String description) {
        String user = "Role: " + roleName + (description == null || description.isBlank() ? "" : "\n" + description);
        Map<String, Object> topic = object(Map.of("name", text(), "subtopics", array(text())));
        return new LlmExtractionRequest(TOPICS, user, object(Map.of("topics", array(topic))), null, null);
    }

    private static Map<String, Object> text() {
        return Map.of("type", "string");
    }

    private static Map<String, Object> array(Map<String, Object> items) {
        return Map.of("type", "array", "items", items);
    }

    /** Strict mode wants every property required and no others. */
    private static Map<String, Object> object(Map<String, Object> properties) {
        return Map.of("type", "object", "additionalProperties", false,
                "properties", properties, "required", properties.keySet().stream().sorted().toList());
    }
}
