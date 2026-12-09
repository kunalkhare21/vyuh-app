package com.vyuh.project;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
    name = "projects",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_projects_workspace_key",
            columnNames = {"workspace_id", "project_key"}
        )
    },
    indexes = {
        @Index(
            name = "idx_projects_workspace_id",
            columnList = "workspace_id"
        )
    }
)
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "project_key", nullable = false, length = 20)
    private String projectKey;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 20)
    private String priority = "MEDIUM";

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(
        name = "created_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    private Instant createdAt;

    @Column(
        name = "updated_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    private Instant updatedAt;

    protected Project() {
    }

    public Project(
            Long workspaceId,
            String name,
            String projectKey,
            String description,
            Long createdBy) {
        this.workspaceId = workspaceId;
        this.name = name;
        this.projectKey = projectKey;
        this.description = description;
        this.createdBy = createdBy;
    }

    public Long getId() {
        return id;
    }

    public Long getWorkspaceId() {
        return workspaceId;
    }

    public String getName() {
        return name;
    }

    public String getProjectKey() {
        return projectKey;
    }

    public String getDescription() {
        return description;
    }

    public String getPriority() {
        return priority;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateDetails(
            String name,
            String projectKey,
            String description) {

        this.name = name;
        this.projectKey = projectKey;
        this.description = description;
    }

    public void updateSchedule(
            String priority,
            LocalDate startDate,
            LocalDate dueDate) {
        if (priority != null && !priority.isBlank()) {
            this.priority = priority;
        }
        this.startDate = startDate;
        this.dueDate = dueDate;
    }
}
