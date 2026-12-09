package com.vyuh.kanban;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "project_kanban_settings")
public class ProjectKanbanSettings {

    @Id
    @Column(name = "project_id")
    private Long projectId;

    @Column(name = "wip_open")
    private Integer wipOpen;

    @Column(name = "wip_in_progress")
    private Integer wipInProgress;

    @Column(name = "wip_in_review")
    private Integer wipInReview;

    @Column(name = "wip_done")
    private Integer wipDone;

    @Column(name = "created_at", nullable = false,
            insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false,
            insertable = false, updatable = false)
    private Instant updatedAt;

    protected ProjectKanbanSettings() {
    }

    public ProjectKanbanSettings(Long projectId) {
        this.projectId = projectId;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Integer getWipOpen() {
        return wipOpen;
    }

    public Integer getWipInProgress() {
        return wipInProgress;
    }

    public Integer getWipInReview() {
        return wipInReview;
    }

    public Integer getWipDone() {
        return wipDone;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateLimits(
            Integer wipOpen,
            Integer wipInProgress,
            Integer wipInReview,
            Integer wipDone) {

        this.wipOpen = wipOpen;
        this.wipInProgress = wipInProgress;
        this.wipInReview = wipInReview;
        this.wipDone = wipDone;
    }
}