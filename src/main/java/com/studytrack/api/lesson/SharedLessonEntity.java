package com.studytrack.api.lesson;

import com.studytrack.api.llm.LlmProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/** The AI's explanation of a topic or subtopic, shared by all users; {@code content} is the JSON of a LessonContent. */
@Entity
@Table(name = "shared_lessons")
public class SharedLessonEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lesson_key", nullable = false, updatable = false, length = 64)
    private String lessonKey;

    @Column(nullable = false)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "llm_provider", nullable = false, length = 20)
    private LlmProvider llmProvider;

    @Column(name = "llm_model", nullable = false, length = 100)
    private String llmModel;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SharedLessonEntity() {
    }

    public SharedLessonEntity(String lessonKey) {
        this.lessonKey = lessonKey;
    }

    @PrePersist
    void onCreate() {
        createdAt = updatedAt;
    }

    public void write(String newContent, LlmProvider provider, String model) {
        content = newContent;
        llmProvider = provider;
        llmModel = model;
        // Set here and not on update, so that writing the same text again still counts.
        updatedAt = Instant.now();
    }

    public String getContent() {
        return content;
    }

    public LlmProvider getLlmProvider() {
        return llmProvider;
    }

    public String getLlmModel() {
        return llmModel;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
