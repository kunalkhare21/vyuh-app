package com.vyuh.workflow.dto;

import jakarta.validation.constraints.Size;

public record WorkflowApprovalActionRequest(
        @Size(max = 2000) String comment
) {
}
