package com.vyuh.issue.worklog;

import java.time.Instant;

public record IssueWorklogResponse(
        Long id,
        Long projectId,
        Long issueId,
        Long userId,
        Integer minutesSpent,
        String comment,
        Instant createdAt,
        Instant updatedAt
) {
    public static IssueWorklogResponse from(IssueWorklog worklog) {
        return new IssueWorklogResponse(
                worklog.getId(),
                worklog.getProjectId(),
                worklog.getIssueId(),
                worklog.getUserId(),
                worklog.getMinutesSpent(),
                worklog.getComment(),
                worklog.getCreatedAt(),
                worklog.getUpdatedAt()
        );
    }
}
