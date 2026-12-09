package com.vyuh.workflow;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "workflow_transitions",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_workflow_transition",
            columnNames = {"workflow_id", "from_status_id", "to_status_id"}
        )
    },
    indexes = {
        @Index(
            name = "idx_workflow_transitions_workflow",
            columnList = "workflow_id"
        )
    }
)
public class WorkflowTransition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workflow_id", nullable = false)
    private Long workflowId;

    @Column(name = "from_status_id", nullable = false)
    private Long fromStatusId;

    @Column(name = "to_status_id", nullable = false)
    private Long toStatusId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "is_enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    protected WorkflowTransition() {
    }

    public WorkflowTransition(
            Long workflowId,
            Long fromStatusId,
            Long toStatusId,
            String name,
            boolean enabled) {

        this.workflowId = workflowId;
        this.fromStatusId = fromStatusId;
        this.toStatusId = toStatusId;
        this.name = name;
        this.enabled = enabled;
    }

    public void updateConfiguration(String name, boolean enabled) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Transition name is required");
        }

        this.name = name.trim();
        this.enabled = enabled;
    }
    public Long getId() { return id; }
    public Long getWorkflowId() { return workflowId; }
    public Long getFromStatusId() { return fromStatusId; }
    public Long getToStatusId() { return toStatusId; }
    public String getName() { return name; }
    public boolean isEnabled() { return enabled; }
    public Instant getCreatedAt() { return createdAt; }
}
