package com.studytrack.api.catalog;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Entities;

/** Puts the AI's clearer wording in place of a document's question, keeping the question's code, tables and pictures. */
final class QuestionWording {
    private static final int LONGEST = 1000;
    private static final String KEPT = "pre, table, img";

    private QuestionWording() {
    }

    /** The question in the clearer wording, or null when there is none to use or it says the same. */
    static String reword(String questionHtml, String clearer) {
        if (clearer == null || clearer.isBlank() || clearer.length() > LONGEST) {
            return null;
        }
        String wording = QuestionNumbers.strip("<p>" + Entities.escape(clearer.strip()) + "</p>");
        String text = Jsoup.parseBodyFragment(wording).text();
        Document original = Jsoup.parseBodyFragment(questionHtml);
        original.outputSettings().prettyPrint(false);
        if (text.isBlank() || text.equalsIgnoreCase(original.text())) {
            return null;
        }
        StringBuilder html = new StringBuilder(wording);
        for (Element kept : original.select(KEPT)) {
            if (kept.parents().is(KEPT)) {
                continue;
            }
            html.append(kept.tagName().equals("img") ? "<p>" + kept.outerHtml() + "</p>" : kept.outerHtml());
        }
        return html.toString();
    }
}
