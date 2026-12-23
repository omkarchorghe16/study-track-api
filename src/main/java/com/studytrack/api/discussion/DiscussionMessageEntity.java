package com.studytrack.api.discussion;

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

@Entity
@Table(name = "discussion_messages", schema = "study_track")
public class DiscussionMessageEntity {
    public enum Role { USER, ASSISTANT }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;
    @Column(name = "question_id", updatable = false)
    private Long questionId;
    @Column(name = "subtopic_id", updatable = false)
    private Long subtopicId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 10)
    private Role role;
    @Column(nullable = false, updatable = false, columnDefinition = "text")
    private String content;
    @Column(name = "llm_model", updatable = false, length = 100)
    private String llmModel;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected DiscussionMessageEntity() {
    }

    DiscussionMessageEntity(Long userId, Long questionId, Long subtopicId, Role role, String content, String llmModel) {
        this.userId = userId;
        this.questionId = questionId;
        this.subtopicId = subtopicId;
        this.role = role;
        this.content = content;
        this.llmModel = llmModel;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public Role getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }

    public String getLlmModel() {
        return llmModel;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
