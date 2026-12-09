
package com.vyuh.issue.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateIssueRequest(

        @NotBlank(message = "Issue summary is required")
        @Size(max = 255, message = "Issue summary must not exceed 255 characters")
        String summary,

        @Size(max = 10000, message = "Description must not exceed 10000 characters")
        String description,

        @NotNull(message = "Issue type is required")
        IssueType issueType,

        @NotNull(message = "Priority is required")
        IssuePriority priority,

        Long assigneeId,

        Long epicId,

        Long parentIssueId,

        @DecimalMin(value = "0.0", message = "Story points cannot be negative")
        @Digits(integer = 4, fraction = 2, message = "Story points must have at most 4 integer digits and 2 decimal places")
        BigDecimal storyPoints,

        @Size(max = 10000, message = "Acceptance criteria must not exceed 10000 characters")
        String acceptanceCriteria,

        @Size(max = 100, message = "Backlog rank must not exceed 100 characters")
        String backlogRank,

        LocalDate startDate,

        LocalDate dueDate
) {

    public CreateIssueRequest(
            String summary,
            String description,
            IssueType issueType,
            IssuePriority priority,
            Long assigneeId,
            Long epicId,
            Long parentIssueId,
            BigDecimal storyPoints,
            String acceptanceCriteria,
            String backlogRank) {
        this(
                summary,
                description,
                issueType,
                priority,
                assigneeId,
                epicId,
                parentIssueId,
                storyPoints,
                acceptanceCriteria,
                backlogRank,
                null,
                null
        );
    }

    public CreateIssueRequest(
            String summary,
            String description,
            IssueType issueType,
            IssuePriority priority,
            Long assigneeId) {

        this(
                summary,
                description,
                issueType,
                priority,
                assigneeId,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    public enum IssueType {
        TASK, BUG, STORY, EPIC, SUB_TASK
    }

    public enum IssuePriority {
        LOW, MEDIUM, HIGH, CRITICAL
    }
}
