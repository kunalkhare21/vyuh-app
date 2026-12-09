package com.vyuh.sprint;

import java.time.Instant;
import java.time.LocalDate;

public record SprintResponse(
        Long id,
        Long projectId,
        String name,
        String goal,
        String status,
        LocalDate startDate,
        LocalDate endDate,
        Long createdBy,
        Instant startedAt,
        Instant completedAt,
        Instant createdAt,
        Instant updatedAt,
        long totalIssueCount,
        long completedIssueCount
) {
}