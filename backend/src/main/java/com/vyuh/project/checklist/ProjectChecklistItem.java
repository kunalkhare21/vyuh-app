package com.vyuh.project.checklist;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "project_checklist_items",
    indexes = {
        @Index(name = "idx_project_checklist_project", columnList = "project_id, position")
    }
)
public class ProjectChecklistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false)
    private boolean completed = false;

    @Column(nullable = false)
    private int position = 0;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    protected ProjectChecklistItem() {
    }

    public ProjectChecklistItem(Long projectId, String title, boolean completed, int position) {
        this.projectId = projectId;
        this.title = title;
        this.completed = completed;
        this.position = position;
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public String getTitle() {
        return title;
    }

    public boolean isCompleted() {
        return completed;
    }

    public int getPosition() {
        return position;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void update(String title, Boolean completed) {
        if (title != null && !title.isBlank()) {
            this.title = title.trim();
        }
        if (completed != null) {
            this.completed = completed;
        }
    }
}
