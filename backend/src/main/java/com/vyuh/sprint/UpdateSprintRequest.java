package com.vyuh.sprint;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateSprintRequest(

        @NotBlank(message = "Sprint name is required")
        @Size(max = 120, message = "Sprint name must not exceed 120 characters")
        String name,

        @Size(max = 10000, message = "Sprint goal must not exceed 10000 characters")
        String goal,

        LocalDate startDate,

        LocalDate endDate
) {
}