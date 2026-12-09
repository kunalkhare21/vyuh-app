package com.vyuh.planning;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class PlanningResponses {

    private PlanningResponses() {
    }

    public record ReleaseVersionResponse(
            Long id,
            Long projectId,
            String name,
            String version,
            String description,
            LocalDate releaseDate,
            String status,
            int issueCount,
            int completedIssueCount,
            int remainingIssueCount,
            int overdueIssueCount,
            BigDecimal completedStoryPoints,
            BigDecimal remainingStoryPoints,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record EpicRoadmapItem(
            Long epicId,
            String issueKey,
            String summary,
            LocalDate startDate,
            LocalDate dueDate,
            int issueCount,
            int completedIssueCount,
            BigDecimal totalStoryPoints,
            BigDecimal completedStoryPoints
    ) {
    }

    public record IssueDependencyResponse(
            Long id,
            Long issueId,
            Long linkedIssueId,
            String linkType,
            String linkedIssueKey,
            String linkedIssueSummary,
            String linkedIssueStatus,
            Instant createdAt
    ) {
    }

    public record SprintMemberCapacityResponse(
            Long userId,
            String fullName,
            String email,
            BigDecimal capacityPoints,
            BigDecimal assignedStoryPoints,
            BigDecimal remainingPoints,
            boolean overCapacity
    ) {
    }

    public record SprintCapacityResponse(
            Long sprintId,
            String sprintName,
            BigDecimal totalCapacityPoints,
            BigDecimal totalAssignedStoryPoints,
            List<SprintMemberCapacityResponse> members
    ) {
    }
}
