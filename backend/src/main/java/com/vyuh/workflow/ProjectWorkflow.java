package com.vyuh.workflow;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "project_workflows",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_project_workflows_project",
            columnNames = "project_id"
        )
    }
)
public class ProjectWorkflow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(nullable = false, length = 120)
    private String name = "Default Workflow";

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "is_default", nullable = false)
    private boolean defaultWorkflow = true;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected ProjectWorkflow() {
    }

    public ProjectWorkflow(Long projectId, String name, boolean defaultWorkflow) {
        this.projectId = projectId;
        this.name = name;
        this.defaultWorkflow = defaultWorkflow;
    }

    public Long getId() { return id; }
    public Long getProjectId() { return projectId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public boolean isDefaultWorkflow() { return defaultWorkflow; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
