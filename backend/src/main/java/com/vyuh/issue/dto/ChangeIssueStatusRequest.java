package com.vyuh.issue.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangeIssueStatusRequest(

        @NotBlank(message = "Issue status is required")
        @Size(max = 40, message = "Issue status cannot exceed 40 characters")
        String status
) {
}