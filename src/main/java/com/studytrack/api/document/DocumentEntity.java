package com.studytrack.api.document;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "documents")
public class DocumentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(name = "file_type", nullable = false, length = 10)
    private String fileType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "stored_bytes", nullable = false)
    private long storedBytes;

    @Column(name = "content_hash", nullable = false, length = 64)
    private String contentHash;

    @Column(nullable = false)
    private boolean compressed;

    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt;

    @Column(nullable = false)
    private boolean arranged;

    @Column(name = "group_role", length = 120)
    private String groupRole;

    @Column(name = "group_topic", length = 120)
    private String groupTopic;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "document_topics", joinColumns = @JoinColumn(name = "document_id"))
    @OrderColumn(name = "position")
    @Column(name = "topic_name", nullable = false, length = 120)
    private List<String> topics = new ArrayList<>();

    protected DocumentEntity() {
    }

    public DocumentEntity(Long userId, String fileName, String fileType, long sizeBytes, long storedBytes,
                          String contentHash, boolean compressed, List<String> topics) {
        this.userId = userId;
        this.fileName = fileName;
        this.fileType = fileType;
        this.sizeBytes = sizeBytes;
        this.storedBytes = storedBytes;
        this.contentHash = contentHash;
        this.compressed = compressed;
        this.uploadedAt = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        this.topics = new ArrayList<>(topics);
    }

    /** Files it under a role and topic; both null when none fits. */
    public void arrange(String role, String topic) {
        this.arranged = true;
        this.groupRole = role;
        this.groupTopic = topic;
    }

    public boolean isArranged() {
        return arranged;
    }

    public String getGroupRole() {
        return groupRole;
    }

    public String getGroupTopic() {
        return groupTopic;
    }

    public Long getId() {
        return id;
    }

    public String getFileName() {
        return fileName;
    }

    public String getFileType() {
        return fileType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public long getStoredBytes() {
        return storedBytes;
    }

    public boolean isCompressed() {
        return compressed;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public List<String> getTopics() {
        return topics;
    }
}
