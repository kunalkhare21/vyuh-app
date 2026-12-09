package com.vyuh.issue.watcher;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "issue_watchers",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_issue_watchers", columnNames = {"issue_id", "user_id"})
    },
    indexes = {
        @Index(name = "idx_issue_watchers_issue", columnList = "issue_id"),
        @Index(name = "idx_issue_watchers_user", columnList = "user_id")
    }
)
public class IssueWatcher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "issue_id", nullable = false)
    private Long issueId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    protected IssueWatcher() {
    }

    public IssueWatcher(Long issueId, Long userId) {
        this.issueId = issueId;
        this.userId = userId;
    }

    public Long getId() { return id; }
    public Long getIssueId() { return issueId; }
    public Long getUserId() { return userId; }
    public Instant getCreatedAt() { return createdAt; }
}
