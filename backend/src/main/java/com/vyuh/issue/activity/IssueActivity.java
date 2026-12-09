package com.vyuh.issue.activity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "issue_activity",
    indexes = {
        @Index(
            name = "idx_issue_activity_issue_created",
            columnList = "issue_id, created_at"
        ),
        @Index(
            name = "idx_issue_activity_actor",
            columnList = "actor_id"
        )
    }
)
public class IssueActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "issue_id", nullable = false)
    private Long issueId;

    @Column(name = "actor_id", nullable = false)
    private Long actorId;

    @Column(nullable = false, length = 50)
    private String action;

    @Column(name = "field_name", length = 50)
    private String fieldName;

    @Column(name = "old_value", columnDefinition = "TEXT")
    private String oldValue;

    @Column(name = "new_value", columnDefinition = "TEXT")
    private String newValue;

    @Column(
        name = "created_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    private Instant createdAt;

    protected IssueActivity() {
    }

    public IssueActivity(
            Long issueId,
            Long actorId,
            String action,
            String fieldName,
            String oldValue,
            String newValue) {

        this.issueId = issueId;
        this.actorId = actorId;
        this.action = action;
        this.fieldName = fieldName;
        this.oldValue = oldValue;
        this.newValue = newValue;
    }

    public Long getId() {
        return id;
    }

    public Long getIssueId() {
        return issueId;
    }

    public Long getActorId() {
        return actorId;
    }

    public String getAction() {
        return action;
    }

    public String getFieldName() {
        return fieldName;
    }

    public String getOldValue() {
        return oldValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}