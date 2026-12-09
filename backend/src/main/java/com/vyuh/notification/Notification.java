package com.vyuh.notification;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "notifications",
    indexes = {
        @Index(name = "idx_notifications_user", columnList = "user_id, is_read, created_at"),
        @Index(name = "idx_notifications_issue", columnList = "issue_id")
    }
)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "issue_id")
    private Long issueId;

    @Column(name = "actor_user_id")
    private Long actorUserId;

    @Column(name = "notification_type", nullable = false, length = 40)
    private String notificationType;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "is_read", nullable = false)
    private boolean read = false;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "read_at")
    private Instant readAt;

    protected Notification() {
    }

    public Notification(
            Long workspaceId,
            Long userId,
            Long issueId,
            Long actorUserId,
            String notificationType,
            String title,
            String message) {
        this.workspaceId = workspaceId;
        this.userId = userId;
        this.issueId = issueId;
        this.actorUserId = actorUserId;
        this.notificationType = notificationType;
        this.title = title;
        this.message = message;
    }

    public void markRead() {
        this.read = true;
        this.readAt = Instant.now();
    }

    public void markUnread() {
        this.read = false;
        this.readAt = null;
    }

    public Long getId() { return id; }
    public Long getWorkspaceId() { return workspaceId; }
    public Long getUserId() { return userId; }
    public Long getIssueId() { return issueId; }
    public Long getActorUserId() { return actorUserId; }
    public String getNotificationType() { return notificationType; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public boolean isRead() { return read; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReadAt() { return readAt; }
}
