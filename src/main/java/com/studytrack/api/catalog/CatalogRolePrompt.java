package com.studytrack.api.catalog;

import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;

import java.util.List;
import java.util.Map;

/** What the model is asked for when laying out a new role. */
final class CatalogRolePrompt {
    private static final String TOPICS = """
            You plan the syllabus for someone preparing to work and interview in one job role. Cover everything the
            role needs: give 10 to 15 topics, in the order they are best studied, each with 5 to 10 subtopics. Names are short and plain; no numbering.""";

    private static final String MORE_TOPICS = """
            You extend the syllabus for someone preparing to work and interview in one job role. The request lists the
            topics the role already has. Give only important topics that are missing, at most 8, each with 5 to 10
            subtopics. Never repeat a listed topic under another name. If nothing important is missing, give no topics.
            Names are short and plain; no numbering.""";

    private static final String ROLES = """
            You suggest job roles for a study app, in answer to the admin's request. Give up to 30 real, distinct job
            titles that fit the request, each with its department. Use one of the listed departments when it fits,
            otherwise a short department name. Leave out the roles the catalog already has. If the request is not
            about job roles or departments, give no roles.""";

    private CatalogRolePrompt() {
    }

    static LlmExtractionRequest buildSuggestRequest(String question, List<String> departments, List<String> existing) {
        String user = "Request: " + question + "\nDepartments: " + String.join("; ", departments)
                + "\nAlready in the catalog: " + String.join("; ", existing);
        Map<String, Object> role = object(Map.of("name", text(), "department", text()));
        return new LlmExtractionRequest(ROLES, user, object(Map.of("roles", array(role))), null, null);
    }

    static LlmExtractionRequest buildTopicsRequest(String roleName, String description) {
        String user = "Role: " + roleName + (description == null || description.isBlank() ? "" : "\n" + description);
        Map<String, Object> topic = object(Map.of("name", text(), "subtopics", array(text())));
        return new LlmExtractionRequest(TOPICS, user, object(Map.of("topics", array(topic))), null, null);
    }

    static LlmExtractionRequest buildMoreTopicsRequest(String roleName, List<String> existing) {
        String user = "Role: " + roleName + "\nTopics it has: " + String.join("; ", existing);
        Map<String, Object> topic = object(Map.of("name", text(), "subtopics", array(text())));
        return new LlmExtractionRequest(MORE_TOPICS, user, object(Map.of("topics", array(topic))), null, null);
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
