package com.studytrack.api.catalog;

import com.studytrack.api.item.ItemService.CatalogQuestionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** How a catalog question looks once it is a learner's own question. */
final class CatalogQuestionContent {
    private static final int MAX_TITLE_LENGTH = 300;

    private CatalogQuestionContent() {
    }

    /** A title is one line of words: the text outside code blocks, before the code or else after it. */
    static String titleOf(String question) {
        String[] parts = question.split("```", -1);
        String words = parts[0];
        for (int i = 2; words.isBlank() && i < parts.length; i += 2) {
            words = parts[i];
        }
        String title = words.replaceAll("\\s+", " ").strip();
        return title.isEmpty() ? "Code question" : title;
    }

    static CatalogQuestionTemplate toTemplate(CatalogQuestionEntity question) {
        String text = question.getQuestion();
        String title = titleOf(text);
        if (title.length() > MAX_TITLE_LENGTH) {
            title = title.substring(0, MAX_TITLE_LENGTH);
        }
        List<String> options = question.optionList();
        StringBuilder asked = new StringBuilder(text);
        List<String> answer = new ArrayList<>();
        if (!options.isEmpty()) {
            asked.append('\n');
            for (int i = 0; i < options.size(); i++) {
                asked.append("\n- ").append((char) ('A' + i)).append(") ").append(options.get(i));
            }
            int right = question.getCorrectOption();
            answer.add("Correct answer: " + (char) ('A' + right) + ") " + options.get(right));
        }
        if (question.getAnswer() != null) {
            answer.add(question.getAnswer());
        }
        if (question.getExplanation() != null) {
            answer.add(question.getExplanation());
        }
        if (question.getCodeExample() != null) {
            answer.add("```\n" + question.getCodeExample() + "\n```");
        }
        List<String> tags = question.getType() == QuestionType.THEORY ? List.of()
                : List.of(question.getType().name().toLowerCase(Locale.ROOT).replace('_', '-'));
        return new CatalogQuestionTemplate(title, CatalogAnswerFormatter.formatToHtml(asked.toString()),
                CatalogAnswerFormatter.formatToHtml(String.join("\n\n", answer)), question.getDifficulty(), tags);
    }
}
