package com.vyuh.sprint;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record SprintReportResponse(

        Long sprintId,
        String sprintName,
        String sprintStatus,
        String sprintGoal,

        LocalDate startDate,
        LocalDate endDate,
        Instant startedAt,
        Instant completedAt,

        boolean committedBaselineAvailable,

        long committedIssueCount,
        BigDecimal committedStoryPoints,

        long completedIssueCount,
        BigDecimal completedStoryPoints,

        BigDecimal completionPercentage,

        long carriedOverIssueCount,
        BigDecimal carriedOverStoryPoints,

        long addedIssueCount,
        long removedIssueCount,
        long movedOutIssueCount,

        List<IssueSnapshot> committedIssues,
        List<IssueSnapshot> completedIssues,
        List<IssueHistoryEvent> scopeChanges,
        List<IssueHistoryEvent> carriedOverIssues,

        List<DailyProgressPoint> dailyProgress
) {

    public record IssueSnapshot(
            Long issueId,
            String issueKey,
            String summary,
            String issueType,
            String priority,
            String status,
            BigDecimal storyPoints,
            Long assigneeId
    ) {}

    public record IssueHistoryEvent(
            Long id,
            Long issueId,
            String issueKey,
            String summary,
            String eventType,
            String issueStatus,
            BigDecimal storyPoints,
            Long actorUserId,
            Instant eventAt
    ) {}

    public record DailyProgressPoint(
            LocalDate date,
            BigDecimal remainingStoryPoints,
            BigDecimal idealRemainingStoryPoints,
            BigDecimal completedStoryPoints,
            BigDecimal totalScopeStoryPoints
    ) {}
}
