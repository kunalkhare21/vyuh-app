package com.vyuh.sprint;

import com.vyuh.issue.Issue;
import com.vyuh.workflow.WorkflowStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "sprint_issue_snapshots",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_sprint_issue_snapshot",
            columnNames = {"sprint_id", "issue_key", "snapshot_type"}
        )
    },
    indexes = {
        @Index(
            name = "idx_sprint_snapshot_type",
            columnList = "sprint_id, snapshot_type"
        ),
        @Index(
            name = "idx_sprint_snapshot_issue",
            columnList = "issue_id"
        )
    }
)
public class SprintIssueSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sprint_id", nullable = false)
    private Long sprintId;

    @Column(name = "issue_id")
    private Long issueId;

    @Column(name = "issue_key", nullable = false, length = 80)
    private String issueKey;

    @Column(nullable = false, length = 255)
    private String summary;

    @Column(name = "issue_type", nullable = false, length = 20)
    private String issueType;

    @Column(nullable = false, length = 20)
    private String priority;

    @Column(name = "issue_status", nullable = false, length = 20)
    private String issueStatus;

    @Column(name = "status_category", nullable = false, length = 20)
    private String statusCategory;

    @Column(name = "story_points", precision = 6, scale = 2)
    private BigDecimal storyPoints;

    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(name = "snapshot_type", nullable = false, length = 20)
    private String snapshotType;

    @Column(name = "snapshot_at", insertable = false, updatable = false)
    private Instant snapshotAt;

    protected SprintIssueSnapshot() {
    }

    public SprintIssueSnapshot(
            Long sprintId,
            Issue issue,
            String projectKey,
            String snapshotType) {

        this.sprintId = sprintId;
        this.issueId = issue.getId();
        this.issueKey = projectKey + "-" + issue.getIssueNumber();
        this.summary = issue.getSummary();
        this.issueType = issue.getIssueType();
        this.priority = issue.getPriority();
        this.issueStatus = issue.getStatus();
        this.statusCategory = resolveStatusCategory(issue);
        this.storyPoints = issue.getStoryPoints();
        this.assigneeId = issue.getAssigneeId();
        this.snapshotType = snapshotType;
    }

    private String resolveStatusCategory(Issue issue) {
        WorkflowStatus workflowStatus = issue.getWorkflowStatus();

        if (workflowStatus != null
                && workflowStatus.getCategory() != null) {
            return workflowStatus.getCategory();
        }

        return switch (issue.getStatus()) {
            case "DONE" -> "DONE";
            case "IN_PROGRESS", "IN_REVIEW" -> "IN_PROGRESS";
            default -> "TODO";
        };
    }

    public Long getId() { return id; }
    public Long getSprintId() { return sprintId; }
    public Long getIssueId() { return issueId; }
    public String getIssueKey() { return issueKey; }
    public String getSummary() { return summary; }
    public String getIssueType() { return issueType; }
    public String getPriority() { return priority; }
    public String getIssueStatus() { return issueStatus; }
    public String getStatusCategory() { return statusCategory; }
    public BigDecimal getStoryPoints() { return storyPoints; }
    public Long getAssigneeId() { return assigneeId; }
    public String getSnapshotType() { return snapshotType; }
    public Instant getSnapshotAt() { return snapshotAt; }
}
