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

    static CatalogQuestionTemplate toTemplate(CatalogQuestionEntity question) {
        String text = question.getQuestion();
        // A title is one line of words: stop before any code.
        int code = text.indexOf("```");
        String title = (code > 0 ? text.substring(0, code) : text).replaceAll("\\s+", " ").strip();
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
