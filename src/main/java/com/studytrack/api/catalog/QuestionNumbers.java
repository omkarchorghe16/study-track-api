package com.studytrack.api.catalog;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.NodeTraversor;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Takes the number and marks a document gave a question off its front: "12.", "3)", "Q4:", "*Q29).", "Q.",
 * "Question 5 -", a bullet or star, or a list's own number.
 */
final class QuestionNumbers {
    private static final String SPACE = "[\\s\\u00a0]*";
    /** A star before a small letter stays, as in "*args". */
    private static final String MARKS = "(?:[•▪●○◦‣➢]|\\*+(?=[\\s\\u00a0\\p{Lu}\\d(]))";
    private static final String LABELLED = "(?i:question|ques|q)(?:[\\s\\u00a0.#]*\\d{1,4}" + SPACE
            + "[.):\\-–]*(?:[\\s\\u00a0]+[-–](?=\\s))?|" + SPACE + "[.):]+)";
    /** A space or a capitalised word must follow "1." and "1)", so that "3.14" and "2-3 ways" stay. */
    private static final String PLAIN = "\\(?\\d{1,4}(?:\\.\\d{1,3})*" + SPACE
            + "(?:[.):]+(?=\\s|\\u00a0|$|\\p{Lu}\\p{Ll})|\\s[-–](?=\\s))";
    private static final Pattern NUMBER = Pattern.compile("^" + SPACE + "(?:" + MARKS + SPACE + ")*(?:"
            + LABELLED + "|" + PLAIN + ")?" + SPACE);

    private static final Pattern LABEL = Pattern.compile("^" + SPACE + "(?:" + MARKS + SPACE + ")*" + LABELLED);

    private QuestionNumbers() {
    }

    /** Whether the text starts like a question of a list: "Q12.", "*Q3)", "Question 5". */
    static boolean isLabelled(String text) {
        return LABEL.matcher(text).find();
    }

    static String strip(String html) {
        Document document = Jsoup.parseBodyFragment(html);
        document.outputSettings().prettyPrint(false);
        Element body = document.body();
        unlist(body);
        remove(body);
        body.select("p, strong, em, b, i, span").stream()
                .filter(element -> element.text().isBlank() && element.select("img").isEmpty())
                .forEach(Element::remove);
        return body.html();
    }

    /** A question that is an item of a numbered or bulleted list becomes a paragraph, which shows no number. */
    private static void unlist(Element body) {
        Element first = body.firstElementChild();
        if (first == null || !(first.tagName().equals("ol") || first.tagName().equals("ul") && first.childrenSize() == 1)) {
            return;
        }
        Element item = first.firstElementChild();
        if (item == null) {
            return;
        }
        if (item.children().stream().noneMatch(Element::isBlock)) {
            first.before(new Element("p").insertChildren(0, new ArrayList<>(item.childNodes())));
        } else {
            new ArrayList<>(item.childNodes()).forEach(first::before);
        }
        item.remove();
        if (first.childrenSize() == 0) {
            first.remove();
        }
    }

    /** The number may be split over bold and plain text, so it is cut off text node by text node. */
    private static void remove(Element body) {
        List<TextNode> texts = new ArrayList<>();
        NodeTraversor.traverse((Node node, int depth) -> {
            if (node instanceof TextNode text) {
                texts.add(text);
            }
        }, body);
        StringBuilder start = new StringBuilder();
        texts.forEach(text -> start.append(text.getWholeText()));
        Matcher number = NUMBER.matcher(start);
        if (!number.find()) {
            return;
        }
        int left = number.end();
        for (TextNode text : texts) {
            if (left == 0) {
                return;
            }
            String whole = text.getWholeText();
            int cut = Math.min(left, whole.length());
            text.text(whole.substring(cut));
            left -= cut;
        }
    }
}
