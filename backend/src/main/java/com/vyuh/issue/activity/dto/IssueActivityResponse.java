package com.vyuh.issue.activity.dto;

import java.time.Instant;

public record IssueActivityResponse(
        Long id,
        Long issueId,
        Long actorId,
        String actorName,
        String action,
        String fieldName,
        String oldValue,
        String newValue,
        Instant createdAt
) {
}