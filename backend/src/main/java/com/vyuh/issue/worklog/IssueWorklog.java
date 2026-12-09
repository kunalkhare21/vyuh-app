package com.vyuh.issue.worklog;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
    name = "issue_worklogs",
    indexes = {
        @Index(name = "idx_issue_worklogs_issue", columnList = "issue_id"),
        @Index(name = "idx_issue_worklogs_user", columnList = "user_id")
    }
)
public class IssueWorklog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "issue_id", nullable = false)
    private Long issueId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "minutes_spent", nullable = false)
    private Integer minutesSpent;

    @Column(columnDefinition = "TEXT")
    private String comment;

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

    protected IssueWorklog() {
    }

    public IssueWorklog(
            Long projectId,
            Long issueId,
            Long userId,
            Integer minutesSpent,
            String comment) {
        this.projectId = projectId;
        this.issueId = issueId;
        this.userId = userId;
        this.minutesSpent = minutesSpent;
        this.comment = comment;
    }

    public void updateDetails(Integer minutesSpent, String comment) {
        this.minutesSpent = minutesSpent;
        this.comment = comment;
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getIssueId() {
        return issueId;
    }

    public Long getUserId() {
        return userId;
    }

    public Integer getMinutesSpent() {
        return minutesSpent;
    }

    public String getComment() {
        return comment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
