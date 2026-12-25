package com.studytrack.api.document;

import java.time.LocalDateTime;
import java.util.List;

public final class DocumentDtos {
    private DocumentDtos() {
    }

    /** A topic a document is about, with the catalog roles that have it. */
    public record DocumentTopic(String name, List<String> roles) {
    }

    public record DocumentResponse(Long id, String fileName, String fileType, long sizeBytes, long storedBytes,
                                   LocalDateTime uploadedAt, List<DocumentTopic> topics, boolean arranged,
                                   String groupRole, String groupTopic, boolean myRole) {
    }

    /** What the reading page shows: {@code text} for Markdown and plain text; other files are read from {@code /file}. */
    public record DocumentView(Long id, String fileName, String fileType, String text) {
    }

    /** The original file. */
    public record DocumentFile(String fileName, String contentType, byte[] content) {
    }
}
