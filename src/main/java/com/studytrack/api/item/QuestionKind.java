package com.studytrack.api.item;

/** What kind of question an item is, told by its tags; a question without one of these tags is theory. */
public enum QuestionKind {
    THEORY(null),
    MULTIPLE_CHOICE("multiple-choice"),
    CODE_OUTPUT("code-output"),
    CODING("coding"),
    SCENARIO("scenario");

    private final String tag;

    QuestionKind(String tag) {
        this.tag = tag;
    }

    /** The tag of this kind; null for theory. */
    public String tag() {
        return tag;
    }
}
