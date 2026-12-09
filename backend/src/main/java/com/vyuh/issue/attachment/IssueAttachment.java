package com.vyuh.issue.attachment;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "issue_attachments",
    indexes = {
        @Index(name = "idx_issue_attachments_issue", columnList = "issue_id"),
    @Index(name = "idx_issue_attachments_comment", columnList = "comment_id"),
        @Index(name = "idx_issue_attachments_uploader", columnList = "uploader_id")
    }
)
public class IssueAttachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "issue_id", nullable = false)
    private Long issueId;

    @Column(name = "comment_id")
    private Long commentId;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(name = "uploader_id", nullable = false)
    private Long uploaderId;

    @Column(name = "original_file_name", nullable = false, length = 255)
    private String originalFileName;

    @Column(name = "stored_file_name", nullable = false, length = 255)
    private String storedFileName;

    @Column(name = "content_type", nullable = false, length = 120)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Column(name = "storage_path", nullable = false, length = 500)
    private String storagePath;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    protected IssueAttachment() {
    }

    public IssueAttachment(
            Long issueId,
            Long workspaceId,
            Long uploaderId,
            String originalFileName,
            String storedFileName,
            String contentType,
            long fileSize,
            String storagePath) {
        this(issueId, null, workspaceId, uploaderId, originalFileName,
                storedFileName, contentType, fileSize, storagePath);
    }

    public IssueAttachment(
            Long issueId,
            Long commentId,
            Long workspaceId,
            Long uploaderId,
            String originalFileName,
            String storedFileName,
            String contentType,
            long fileSize,
            String storagePath) {
        this.issueId = issueId;
        this.commentId = commentId;
        this.workspaceId = workspaceId;
        this.uploaderId = uploaderId;
        this.originalFileName = originalFileName;
        this.storedFileName = storedFileName;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.storagePath = storagePath;
    }

    public Long getId() { return id; }
    public Long getIssueId() { return issueId; }
    public Long getCommentId() { return commentId; }
    public Long getWorkspaceId() { return workspaceId; }
    public Long getUploaderId() { return uploaderId; }
    public String getOriginalFileName() { return originalFileName; }
    public String getStoredFileName() { return storedFileName; }
    public String getContentType() { return contentType; }
    public long getFileSize() { return fileSize; }
    public String getStoragePath() { return storagePath; }
    public Instant getCreatedAt() { return createdAt; }
}
