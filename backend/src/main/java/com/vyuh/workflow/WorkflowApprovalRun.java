package com.vyuh.workflow;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "workflow_approval_runs", indexes = {
        @Index(name = "idx_workflow_approval_runs_issue", columnList = "issue_id, created_at"),
        @Index(name = "idx_workflow_approval_runs_pending", columnList = "project_id, status")
})
public class WorkflowApprovalRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "issue_id", nullable = false)
    private Long issueId;

    @Column(name = "transition_id", nullable = false)
    private Long transitionId;

    @Column(name = "transition_name", nullable = false, length = 100)
    private String transitionName;

    @Column(name = "from_status_key", nullable = false, length = 40)
    private String fromStatusKey;

    @Column(name = "to_status_key", nullable = false, length = 40)
    private String toStatusKey;

    @Column(name = "requested_by", nullable = false)
    private Long requestedBy;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "current_stage_order", nullable = false)
    private int currentStageOrder;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected WorkflowApprovalRun() {
    }

    public WorkflowApprovalRun(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long transitionId,
            String transitionName,
            String fromStatusKey,
            String toStatusKey,
            Long requestedBy) {
        this.workspaceId = workspaceId;
        this.projectId = projectId;
        this.issueId = issueId;
        this.transitionId = transitionId;
        this.transitionName = transitionName;
        this.fromStatusKey = fromStatusKey;
        this.toStatusKey = toStatusKey;
        this.requestedBy = requestedBy;
        this.status = "PENDING";
        this.currentStageOrder = 1;
        this.createdAt = Instant.now();
    }

    public void advanceTo(int stageOrder) {
        this.currentStageOrder = stageOrder;
    }

    public void complete(String status) {
        this.status = status;
        this.completedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getWorkspaceId() { return workspaceId; }
    public Long getProjectId() { return projectId; }
    public Long getIssueId() { return issueId; }
    public Long getTransitionId() { return transitionId; }
    public String getTransitionName() { return transitionName; }
    public String getFromStatusKey() { return fromStatusKey; }
    public String getToStatusKey() { return toStatusKey; }
    public Long getRequestedBy() { return requestedBy; }
    public String getStatus() { return status; }
    public int getCurrentStageOrder() { return currentStageOrder; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCompletedAt() { return completedAt; }
}
