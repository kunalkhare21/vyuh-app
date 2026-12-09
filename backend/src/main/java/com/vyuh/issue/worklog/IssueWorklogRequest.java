package com.vyuh.issue.worklog;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record IssueWorklogRequest(
        @NotNull(message = "Minutes spent is required")
        @Min(value = 1, message = "Minutes spent must be at least 1")
        @Max(value = 1440, message = "Minutes spent cannot exceed 24 hours")
        Integer minutesSpent,
        @Size(max = 2000, message = "Worklog comment must not exceed 2000 characters")
        String comment
) {
}
