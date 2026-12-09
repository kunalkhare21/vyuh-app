package com.vyuh.workflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UpdateWorkflowStatusRequest(
        @NotBlank @Size(max = 80) String name,
        @NotBlank String category,
        @NotNull @PositiveOrZero Integer position
) {}
