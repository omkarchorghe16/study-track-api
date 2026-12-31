package com.studytrack.api.catalog;

import com.studytrack.api.item.Difficulty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.List;

/** A starter question with its answer under a catalog subtopic; both are plain text. */
@Entity
@Table(name = "catalog_questions")
public class CatalogQuestionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "catalog_subtopic_id", nullable = false, updatable = false)
    private Long catalogSubtopicId;

    @Column(nullable = false, length = 4000)
    private String question;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_type", nullable = false, length = 20)
    private QuestionType type = QuestionType.THEORY;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private QuestionStatus status = QuestionStatus.PUBLISHED;

    @jakarta.persistence.Column(nullable = false)
    private boolean hidden;

    @Column
    private String explanation;

    @Column(name = "code_example")
    private String codeExample;

    @Column
    private String options;

    @Column(name = "correct_option")
    private Integer correctOption;

    @Column(name = "ai_model", length = 100)
    private String aiModel;

    @Column
    private String answer;

    @Column(name = "question_html")
    private String questionHtml;

    @Column(name = "answer_html")
    private String answerHtml;

    @Column(name = "source_question")
    private String sourceQuestion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Difficulty difficulty;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected CatalogQuestionEntity() {
    }

    public CatalogQuestionEntity(Long catalogSubtopicId, String question, String answer, Difficulty difficulty,
                                 int sortOrder) {
        this.catalogSubtopicId = catalogSubtopicId;
        this.question = question;
        this.answer = answer;
        this.difficulty = difficulty;
        this.sortOrder = sortOrder;
    }

    public boolean isHidden() {
        return hidden;
    }

    public void setHidden(boolean hidden) {
        this.hidden = hidden;
    }

    /** Whether learners may get a copy of it. */
    public boolean isOffered() {
        return status == QuestionStatus.PUBLISHED && !hidden;
    }

    public Long getId() {
        return id;
    }

    public Long getCatalogSubtopicId() {
        return catalogSubtopicId;
    }

    public String getQuestion() {
        return question;
    }

    public String getAnswer() {
        return answer;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public QuestionType getType() {
        return type;
    }

    public QuestionStatus getStatus() {
        return status;
    }

    public String getExplanation() {
        return explanation;
    }

    public String getCodeExample() {
        return codeExample;
    }

    public Integer getCorrectOption() {
        return correctOption;
    }

    public String getAiModel() {
        return aiModel;
    }

    public List<String> optionList() {
        return options == null ? List.of() : options.lines().toList();
    }

    /** Marks a freshly generated question as a draft with everything the model gave. */
    void describeDraft(QuestionType type, String explanation, String codeExample, String options, Integer correctOption,
                       String aiModel) {
        this.status = QuestionStatus.DRAFT;
        this.type = type;
        this.explanation = explanation;
        this.codeExample = codeExample;
        this.options = options;
        this.correctOption = correctOption;
        this.aiModel = aiModel;
    }

    void revise(Difficulty difficulty, String question, String answer, String explanation, String codeExample) {
        this.difficulty = difficulty;
        // Formatting belongs to the text it came with; changed text is shown as typed.
        if (!question.equals(this.question)) {
            this.questionHtml = null;
        }
        if (!answer.equals(this.answer)) {
            this.answerHtml = null;
        }
        this.question = question;
        this.answer = answer;
        this.explanation = explanation;
        this.codeExample = codeExample;
    }

    /** Null options leave the options and the right one as they are. */
    void reviseOptions(List<String> newOptions, Integer newCorrectOption) {
        if (newOptions == null) {
            if (newCorrectOption != null) {
                throw new IllegalArgumentException("Send the options together with the right one");
            }
            return;
        }
        if (type != QuestionType.MULTIPLE_CHOICE) {
            throw new IllegalArgumentException("Only a multiple-choice question has options");
        }
        // One option per line is how they are stored.
        List<String> cleaned = newOptions.stream().map(option -> option.replaceAll("\\s+", " ").strip()).toList();
        if (cleaned.size() < 2 || newCorrectOption == null || newCorrectOption < 0 || newCorrectOption >= cleaned.size()) {
            throw new IllegalArgumentException("Multiple choice needs 2 to 6 options and which one is right");
        }
        if (cleaned.stream().distinct().count() < cleaned.size()) {
            throw new IllegalArgumentException("Two options are the same");
        }
        this.options = String.join("\n", cleaned);
        this.correctOption = newCorrectOption;
    }

    public String getQuestionHtml() {
        return questionHtml;
    }

    public String getAnswerHtml() {
        return answerHtml;
    }

    /** The document's own formatting, kept beside the plain text. */
    void keepFormatting(String questionHtml, String answerHtml) {
        this.questionHtml = questionHtml;
        this.answerHtml = answerHtml;
    }

    public String getSourceQuestion() {
        return sourceQuestion;
    }

    /** The document's wording, when the question was saved in a clearer one; the same document read again is a repeat. */
    void keepSourceWording(String sourceQuestion) {
        this.sourceQuestion = sourceQuestion;
    }

    /** Hidden from learners until an admin approves it. */
    void awaitApproval() {
        status = QuestionStatus.DRAFT;
    }

    void publish() {
        status = QuestionStatus.PUBLISHED;
    }
}
