package com.vyuh.workflow;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "workflow_statuses",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_workflow_status_key",
            columnNames = {"workflow_id", "status_key"}
        )
    },
    indexes = {
        @Index(
            name = "idx_workflow_statuses_order",
            columnList = "workflow_id, position"
        )
    }
)
public class WorkflowStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workflow_id", nullable = false)
    private Long workflowId;

    @Column(name = "status_key", nullable = false, length = 40)
    private String statusKey;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 20)
    private String category;

    @Column(nullable = false)
    private int position = 0;

    @Column(name = "is_initial", nullable = false)
    private boolean initial = false;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    protected WorkflowStatus() {
    }

    public WorkflowStatus(
            Long workflowId,
            String statusKey,
            String name,
            String category,
            int position,
            boolean initial,
            boolean active) {

        this.workflowId = workflowId;
        this.statusKey = statusKey;
        this.name = name;
        this.category = category;
        this.position = position;
        this.initial = initial;
        this.active = active;
    }

    public void updateConfiguration(
            String name,
            String category,
            int position) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Status name is required");
        }

        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Status category is required");
        }

        if (position < 0) {
            throw new IllegalArgumentException("Status position cannot be negative");
        }

        this.name = name.trim();
        this.category = category.trim().toUpperCase(java.util.Locale.ROOT);
        this.position = position;
    }

    public void changeActive(boolean active) {
        this.active = active;
    }

    public void changeInitial(boolean initial) {
        this.initial = initial;
    }
    public Long getId() { return id; }
    public Long getWorkflowId() { return workflowId; }
    public String getStatusKey() { return statusKey; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public int getPosition() { return position; }
    public boolean isInitial() { return initial; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}
