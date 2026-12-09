package com.vyuh.sprint;

import com.vyuh.issue.Issue;
import com.vyuh.workflow.WorkflowStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "sprint_issue_history",
    indexes = {
        @Index(name = "idx_sprint_history_timeline",
               columnList = "sprint_id, event_at"),
        @Index(name = "idx_sprint_history_issue",
               columnList = "issue_id, event_at"),
        @Index(name = "idx_sprint_history_event",
               columnList = "sprint_id, event_type, event_at")
    }
)
public class SprintIssueHistory {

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

    @Column(name = "issue_status", nullable = false, length = 20)
    private String issueStatus;

    @Column(name = "status_category", nullable = false, length = 20)
    private String statusCategory;

    @Column(nullable = false, length = 20)
    private String priority;

    @Column(name = "story_points", precision = 6, scale = 2)
    private BigDecimal storyPoints;

    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(name = "event_type", nullable = false, length = 30)
    private String eventType;

    @Column(name = "actor_user_id")
    private Long actorUserId;

    @Column(name = "event_at", insertable = false, updatable = false)
    private Instant eventAt;

    protected SprintIssueHistory() {
    }

    public SprintIssueHistory(
            Long sprintId,
            Issue issue,
            String projectKey,
            String eventType,
            Long actorUserId) {

        this.sprintId = sprintId;
        this.issueId = issue.getId();
        this.issueKey = projectKey + "-" + issue.getIssueNumber();
        this.summary = issue.getSummary();
        this.issueType = issue.getIssueType();
        this.issueStatus = issue.getStatus();
        this.statusCategory = resolveStatusCategory(issue);
        this.priority = issue.getPriority();
        this.storyPoints = issue.getStoryPoints();
        this.assigneeId = issue.getAssigneeId();
        this.eventType = eventType;
        this.actorUserId = actorUserId;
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
    public String getIssueStatus() { return issueStatus; }
    public String getStatusCategory() { return statusCategory; }
    public String getPriority() { return priority; }
    public BigDecimal getStoryPoints() { return storyPoints; }
    public Long getAssigneeId() { return assigneeId; }
    public String getEventType() { return eventType; }
    public Long getActorUserId() { return actorUserId; }
    public Instant getEventAt() { return eventAt; }
}
