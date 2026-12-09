package com.vyuh.issue.attachment;

import java.time.Instant;

public record IssueAttachmentResponse(
        Long id,
        Long issueId,
        Long commentId,
        Long uploaderId,
        String uploaderName,
        String fileName,
        String contentType,
        long fileSize,
        Instant createdAt,
        String downloadUrl
) {
}
