package com.studytrack.api.catalog;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.TextNode;

/** The words of question or answer HTML, with code between ``` lines, as the catalog keeps its plain text. */
final class HtmlText {
    private HtmlText() {
    }

    static String of(String html) {
        if (html == null) {
            return "";
        }
        Element body = Jsoup.parseBodyFragment(html).body();
        for (Element code : body.select("pre")) {
            code.replaceWith(new TextNode("\n```\n" + code.wholeText().strip() + "\n```\n"));
        }
        body.select("br").forEach(each -> each.after(new TextNode("\n")));
        body.select("p, li, tr, h1, h2, h3, h4, h5, h6").forEach(each -> each.appendChild(new TextNode("\n")));
        body.select("td, th").forEach(each -> each.appendChild(new TextNode(" ")));
        return body.wholeText().replaceAll("[ \\t]*\\n\\s*\\n\\s*", "\n\n").strip();
    }
}
