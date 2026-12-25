package com.studytrack.api.catalog;

import java.util.List;

public final class DocumentPreviewDtos {
    private DocumentPreviewDtos() {
    }

    /**
     * One question found in the document, or (with a null {@code topic}) text the AI did not recognise as one.
     * {@code roles} are the roles that already have the topic; a topic or subtopic the catalog lacks is marked new.
     */
    public record PreviewItem(String topic, String subtopic, boolean newTopic, boolean newSubtopic, List<String> roles,
                              String questionHtml, String answerHtml) {
    }

    /** The items of one part; {@code parts} says how many there are in all. */
    public record DocumentPreviewResponse(int parts, List<PreviewItem> items) {
    }
}
