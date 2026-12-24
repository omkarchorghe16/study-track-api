package com.studytrack.api.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A node of a catalog topic's subtopic tree. Relations are plain id columns so the tree is built from one query. */
@Entity
@Table(name = "catalog_subtopics")
public class CatalogSubtopicEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "catalog_topic_id", nullable = false, updatable = false)
    private Long catalogTopicId;

    @Column(name = "parent_id")
    private Long parentId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @jakarta.persistence.Column(nullable = false)
    private boolean visible = true;

    /** Added by the AI and not approved yet. */
    @Column(nullable = false)
    private boolean pending;

    protected CatalogSubtopicEntity() {
    }

    public CatalogSubtopicEntity(Long catalogTopicId, Long parentId, String name, int sortOrder) {
        this.catalogTopicId = catalogTopicId;
        this.parentId = parentId;
        this.name = name;
        this.sortOrder = sortOrder;
    }

    public boolean isVisible() {
        return visible;
    }

    /** Showing a waiting subtopic approves it. */
    public void setVisible(boolean visible) {
        this.visible = visible;
        if (visible) {
            pending = false;
        }
    }

    public void awaitApproval() {
        pending = true;
        visible = false;
    }

    public boolean isPending() {
        return pending;
    }

    public Long getId() {
        return id;
    }

    public Long getCatalogTopicId() {
        return catalogTopicId;
    }

    public Long getParentId() {
        return parentId;
    }

    public String getName() {
        return name;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
