package com.vyuh.planning;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
        name = "issue_dependencies",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_issue_dependencies_link",
                columnNames = {"source_issue_id", "target_issue_id", "link_type"}
        ),
        indexes = {
                @Index(name = "idx_issue_dependencies_source", columnList = "project_id, source_issue_id"),
                @Index(name = "idx_issue_dependencies_target", columnList = "project_id, target_issue_id")
        }
)
public class IssueDependency {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "source_issue_id", nullable = false)
    private Long sourceIssueId;

    @Column(name = "target_issue_id", nullable = false)
    private Long targetIssueId;

    @Column(name = "link_type", nullable = false, length = 20)
    private String linkType;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    protected IssueDependency() {
    }

    public IssueDependency(Long projectId, Long sourceIssueId, Long targetIssueId, String linkType, Long createdBy) {
        this.projectId = projectId;
        this.sourceIssueId = sourceIssueId;
        this.targetIssueId = targetIssueId;
        this.linkType = linkType;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
    public Long getProjectId() { return projectId; }
    public Long getSourceIssueId() { return sourceIssueId; }
    public Long getTargetIssueId() { return targetIssueId; }
    public String getLinkType() { return linkType; }
    public Long getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
