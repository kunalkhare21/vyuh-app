
package com.vyuh.issue.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record IssueResponse(
        Long id,
        Long projectId,
        String issueKey,
        String summary,
        String description,
        String issueType,
        String status,
        String priority,
        Long reporterId,
        Long assigneeId,
        Instant createdAt,
        Instant updatedAt,
        Long epicId,
        Long parentIssueId,
        BigDecimal storyPoints,
        String acceptanceCriteria,
        String backlogRank,
        Long sprintId,
        Long fixVersionId,
        Long affectedVersionId,
        LocalDate startDate,
        LocalDate dueDate
) {

    public IssueResponse(
            Long id,
            Long projectId,
            String issueKey,
            String summary,
            String description,
            String issueType,
            String status,
            String priority,
            Long reporterId,
            Long assigneeId,
            Instant createdAt,
            Instant updatedAt) {

        this(
                id,
                projectId,
                issueKey,
                summary,
                description,
                issueType,
                status,
                priority,
                reporterId,
                assigneeId,
                createdAt,
                updatedAt,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }
}
