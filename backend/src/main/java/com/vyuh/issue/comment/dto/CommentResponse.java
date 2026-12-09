package com.vyuh.issue.comment.dto;

import java.time.Instant;

public record CommentResponse(
        Long id,
        Long issueId,
        Long userId,
        String authorName,
        String content,
        Instant createdAt,
        Instant updatedAt
) {
}