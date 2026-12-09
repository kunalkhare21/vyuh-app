package com.vyuh.workflow.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WorkflowApprovalStageRequest(
        @NotNull @Min(1) Integer stageOrder,
        @NotBlank @Size(max = 100) String name,
        @Size(max = 30) String approverRole,
        Long approverUserId
) {
}
