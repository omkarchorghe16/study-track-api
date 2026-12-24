package com.studytrack.api.catalog;

import java.util.List;

/** Questions written outside the app, and the prompt that asks for them. */
public final class QuestionBankDtos {
    private QuestionBankDtos() {
    }

    /**
     * One question of the file. Everything is read as text or numbers and checked by the service, so one bad entry is
     * reported and the others are still imported. {@code subtopic} is the path, levels separated by "&gt;".
     */
    public record BankQuestion(String track, String topic, String subtopic, String type, String difficulty,
                               String question, List<String> options, Integer correctOption, String answer,
                               String explanation, String code) {
    }

    public enum Status { NEW, DUPLICATE, INVALID }

    /** @param reason why the entry would be left out; null when it is new */
    public record PreviewRow(Status status, String reason) {
    }

    /** @param questions read from one part of a document; {@code parts} says how many there are */
    public record ExtractResponse(List<BankQuestion> questions, int parts) {
    }

    /** @param duplicates questions the topic already has; {@code rejected} says why the others were left out */
    public record BankImportResponse(int received, int added, int duplicates, List<String> rejected) {
    }

    /** @param subtopics how many subtopics the prompt asks about; 0 when every one has enough */
    public record ImportPromptResponse(String prompt, int subtopics) {
    }
}
