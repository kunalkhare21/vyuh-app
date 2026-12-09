package com.vyuh.workflow;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "workflow_approval_steps", uniqueConstraints = {
        @UniqueConstraint(name = "uk_workflow_approval_steps_order", columnNames = {"run_id", "stage_order"})
}, indexes = {
        @Index(name = "idx_workflow_approval_steps_action", columnList = "run_id, status, stage_order")
})
public class WorkflowApprovalStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "run_id", nullable = false)
    private Long runId;

    @Column(name = "stage_order", nullable = false)
    private int stageOrder;

    @Column(name = "stage_name", nullable = false, length = 100)
    private String stageName;

    @Column(name = "approver_role", length = 30)
    private String approverRole;

    @Column(name = "approver_user_id")
    private Long approverUserId;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "acted_by")
    private Long actedBy;

    @Column(columnDefinition = "TEXT")
    private String comment;

    @Column(name = "acted_at")
    private Instant actedAt;

    protected WorkflowApprovalStep() {
    }

    public WorkflowApprovalStep(
            Long runId,
            int stageOrder,
            String stageName,
            String approverRole,
            Long approverUserId,
            String status) {
        this.runId = runId;
        this.stageOrder = stageOrder;
        this.stageName = stageName;
        this.approverRole = approverRole;
        this.approverUserId = approverUserId;
        this.status = status;
    }

    public void act(String status, Long actorId, String comment) {
        this.status = status;
        this.actedBy = actorId;
        this.comment = comment;
        this.actedAt = Instant.now();
    }

    public void activate() {
        this.status = "PENDING";
    }

    public Long getId() { return id; }
    public Long getRunId() { return runId; }
    public int getStageOrder() { return stageOrder; }
    public String getStageName() { return stageName; }
    public String getApproverRole() { return approverRole; }
    public Long getApproverUserId() { return approverUserId; }
    public String getStatus() { return status; }
    public Long getActedBy() { return actedBy; }
    public String getComment() { return comment; }
    public Instant getActedAt() { return actedAt; }
}
