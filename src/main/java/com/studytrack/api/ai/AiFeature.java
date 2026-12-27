package com.studytrack.api.ai;

/** The parts of the app that call an AI provider; each can be switched off. */
public enum AiFeature {
    EXPLANATIONS("AI explanations"),
    LESSONS("AI subtopic explanations"),
    CHAT("AI chat"),
    GRADING("AI grading of typed answers"),
    DRAFTS("AI question drafts"),
    DOCUMENT_IMPORT("AI document import"),
    ROLES("AI topics for new roles");

    private final String label;

    AiFeature(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
