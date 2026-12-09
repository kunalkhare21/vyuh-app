
package com.vyuh.issue;

import com.vyuh.workflow.WorkflowStatus;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
    name = "issues",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_issues_project_number",
            columnNames = {"project_id", "issue_number"}
        )
    },
    indexes = {
        @Index(
            name = "idx_issues_project_status",
            columnList = "project_id, status"
        ),
        @Index(
            name = "idx_issues_assignee",
            columnList = "assignee_id"
        ),
        @Index(
            name = "idx_issues_epic",
            columnList = "epic_id"
        ),
        @Index(
            name = "idx_issues_parent",
            columnList = "parent_issue_id"
        ),
        @Index(
            name = "idx_issues_backlog",
            columnList = "project_id, backlog_rank"
        ),
        @Index(
            name = "idx_issues_workflow_status",
            columnList = "workflow_status_id"
        ),
        @Index(
            name = "idx_issues_fix_version",
            columnList = "fix_version_id"
        ),
        @Index(
            name = "idx_issues_affected_version",
            columnList = "affected_version_id"
        ),
        @Index(
            name = "idx_issues_due_date",
            columnList = "project_id, due_date"
        )
    }
)
public class Issue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "issue_number", nullable = false)
    private Long issueNumber;

    @Column(nullable = false, length = 255)
    private String summary;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "issue_type", nullable = false, length = 20)
    private String issueType = "TASK";

    @Column(nullable = false, length = 40)
    private String status = "OPEN";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_status_id", nullable = false)
    private WorkflowStatus workflowStatus;

    @Column(nullable = false, length = 20)
    private String priority = "MEDIUM";

    @Column(name = "reporter_id", nullable = false)
    private Long reporterId;

    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(name = "epic_id")
    private Long epicId;

    @Column(name = "parent_issue_id")
    private Long parentIssueId;

    @Column(name = "story_points", precision = 6, scale = 2)
    private BigDecimal storyPoints;

    @Column(name = "acceptance_criteria", columnDefinition = "TEXT")
    private String acceptanceCriteria;

    @Column(name = "backlog_rank", length = 100)
    private String backlogRank;

    @Column(name = "sprint_id")
    private Long sprintId;

    @Column(name = "fix_version_id")
    private Long fixVersionId;

    @Column(name = "affected_version_id")
    private Long affectedVersionId;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "due_date")
    private LocalDate dueDate;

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

    protected Issue() {
    }

    public Issue(
            Long projectId,
            Long issueNumber,
            String summary,
            String description,
            String issueType,
            String status,
            String priority,
            Long reporterId,
            Long assigneeId) {

        this.projectId = projectId;
        this.issueNumber = issueNumber;
        this.summary = summary;
        this.description = description;
        this.issueType = issueType;
        this.status = status;
        this.priority = priority;
        this.reporterId = reporterId;
        this.assigneeId = assigneeId;
    }

    public void updateDetails(
            String summary,
            String description,
            String issueType,
            String priority,
            Long assigneeId) {

        this.summary = summary;
        this.description = description;
        this.issueType = issueType;
        this.priority = priority;
        this.assigneeId = assigneeId;
    }

    public void updateAgileDetails(
            Long epicId,
            Long parentIssueId,
            BigDecimal storyPoints,
            String acceptanceCriteria,
            String backlogRank) {

        this.epicId = epicId;
        this.parentIssueId = parentIssueId;
        this.storyPoints = storyPoints;
        this.acceptanceCriteria = acceptanceCriteria;
        this.backlogRank = backlogRank;
    }

    public void changeStatus(String status) {
        this.status = status;
    }

    public void assignWorkflowStatus(WorkflowStatus workflowStatus) {
        if (workflowStatus == null) {
            throw new IllegalArgumentException(
                    "Workflow status cannot be null"
            );
        }

        this.workflowStatus = workflowStatus;
        this.status = workflowStatus.getStatusKey();
    }

    public void changeWorkflowStatus(WorkflowStatus workflowStatus) {
        assignWorkflowStatus(workflowStatus);
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getIssueNumber() {
        return issueNumber;
    }

    public String getIssueKey() {
        return issueNumber == null ? null : issueNumber.toString();
    }

    public String getSummary() {
        return summary;
    }

    public String getDescription() {
        return description;
    }

    public String getIssueType() {
        return issueType;
    }

    public String getStatus() {
        return status;
    }

    public WorkflowStatus getWorkflowStatus() {
        return workflowStatus;
    }

    public String getPriority() {
        return priority;
    }

    public Long getReporterId() {
        return reporterId;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public Long getEpicId() {
        return epicId;
    }

    public Long getParentIssueId() {
        return parentIssueId;
    }

    public BigDecimal getStoryPoints() {
        return storyPoints;
    }

    public String getAcceptanceCriteria() {
        return acceptanceCriteria;
    }

    public String getBacklogRank() {
        return backlogRank;
    }

    public Long getSprintId() {
        return sprintId;
    }

    public Long getFixVersionId() {
        return fixVersionId;
    }

    public Long getAffectedVersionId() {
        return affectedVersionId;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void assignToSprint(Long sprintId) {
        this.sprintId = sprintId;
    }

    public void updatePlanningDetails(
            Long fixVersionId,
            Long affectedVersionId,
            LocalDate startDate,
            LocalDate dueDate) {
        this.fixVersionId = fixVersionId;
        this.affectedVersionId = affectedVersionId;
        this.startDate = startDate;
        this.dueDate = dueDate;
    }

    public void updateScheduleDates(LocalDate startDate, LocalDate dueDate) {
        this.startDate = startDate;
        this.dueDate = dueDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
