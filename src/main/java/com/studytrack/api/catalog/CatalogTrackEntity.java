package com.studytrack.api.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A shared study track such as "Full-Stack Java Developer". */
@Entity
@Table(name = "catalog_tracks")
public class CatalogTrackEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(length = 80)
    private String department;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private boolean visible = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "topics_status", length = 10)
    private TopicsStatus topicsStatus;

    @Column(name = "topics_message", length = 500)
    private String topicsMessage;

    protected CatalogTrackEntity() {
    }

    public CatalogTrackEntity(String name, int sortOrder) {
        this.name = name;
        this.department = CatalogRoleDirectory.findDepartment(name);
        this.sortOrder = sortOrder;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public TopicsStatus getTopicsStatus() {
        return topicsStatus;
    }

    public String getTopicsMessage() {
        return topicsMessage;
    }

    public void setTopicsState(TopicsStatus status, String message) {
        this.topicsStatus = status;
        this.topicsMessage = message;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }
}
