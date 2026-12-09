package com.vyuh.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "notification_preferences")
@IdClass(NotificationPreferenceId.class)
public class NotificationPreference {

    @Id
    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Id
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "mentions_enabled", nullable = false)
    private boolean mentionsEnabled = true;

    @Column(name = "comments_enabled", nullable = false)
    private boolean commentsEnabled = true;

    @Column(name = "assignments_enabled", nullable = false)
    private boolean assignmentsEnabled = true;

    @Column(name = "issue_updates_enabled", nullable = false)
    private boolean issueUpdatesEnabled = true;

    @Column(name = "workflow_approvals_enabled", nullable = false)
    private boolean workflowApprovalsEnabled = true;

    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled;

    @Column(name = "updated_at", nullable = false,
            insertable = false, updatable = false)
    private Instant updatedAt;

    protected NotificationPreference() {
    }

    public NotificationPreference(
            Long workspaceId,
            Long userId,
            boolean mentionsEnabled,
            boolean commentsEnabled,
            boolean assignmentsEnabled,
            boolean issueUpdatesEnabled,
            boolean workflowApprovalsEnabled,
            boolean emailEnabled) {
        this.workspaceId = workspaceId;
        this.userId = userId;
        update(
                mentionsEnabled,
                commentsEnabled,
                assignmentsEnabled,
                issueUpdatesEnabled,
                workflowApprovalsEnabled,
                emailEnabled);
    }

    public void update(
            boolean mentionsEnabled,
            boolean commentsEnabled,
            boolean assignmentsEnabled,
            boolean issueUpdatesEnabled,
            boolean workflowApprovalsEnabled,
            boolean emailEnabled) {
        this.mentionsEnabled = mentionsEnabled;
        this.commentsEnabled = commentsEnabled;
        this.assignmentsEnabled = assignmentsEnabled;
        this.issueUpdatesEnabled = issueUpdatesEnabled;
        this.workflowApprovalsEnabled = workflowApprovalsEnabled;
        this.emailEnabled = emailEnabled;
    }

    public Long getWorkspaceId() { return workspaceId; }
    public Long getUserId() { return userId; }
    public boolean isMentionsEnabled() { return mentionsEnabled; }
    public boolean isCommentsEnabled() { return commentsEnabled; }
    public boolean isAssignmentsEnabled() { return assignmentsEnabled; }
    public boolean isIssueUpdatesEnabled() { return issueUpdatesEnabled; }
    public boolean isWorkflowApprovalsEnabled() { return workflowApprovalsEnabled; }
    public boolean isEmailEnabled() { return emailEnabled; }
    public Instant getUpdatedAt() { return updatedAt; }
}
