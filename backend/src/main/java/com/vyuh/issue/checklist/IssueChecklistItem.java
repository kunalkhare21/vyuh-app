package com.vyuh.issue.checklist;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "issue_checklist_items",
    indexes = {
        @Index(name = "idx_issue_checklist_issue", columnList = "issue_id, position")
    }
)
public class IssueChecklistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "issue_id", nullable = false)
    private Long issueId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false)
    private boolean completed = false;

    @Column(nullable = false)
    private int position = 0;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    protected IssueChecklistItem() {
    }

    public IssueChecklistItem(Long issueId, String title, boolean completed, int position) {
        this.issueId = issueId;
        this.title = title;
        this.completed = completed;
        this.position = position;
    }

    public Long getId() {
        return id;
    }

    public Long getIssueId() {
        return issueId;
    }

    public String getTitle() {
        return title;
    }

    public boolean isCompleted() {
        return completed;
    }

    public int getPosition() {
        return position;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void update(String title, Boolean completed) {
        if (title != null && !title.isBlank()) {
            this.title = title.trim();
        }
        if (completed != null) {
            this.completed = completed;
        }
    }
}
