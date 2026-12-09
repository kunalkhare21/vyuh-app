package com.vyuh.workflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WorkflowTransitionRequest(
        @NotNull Long fromStatusId,
        @NotNull Long toStatusId,
        @NotBlank @Size(max = 100) String name,
        boolean enabled
) {}
