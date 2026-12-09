package com.vyuh.workflow.dto;

import java.time.Instant;

public record WorkflowApprovalStepResponse(
        Long id,
        int stageOrder,
        String stageName,
        String approverRole,
        Long approverUserId,
        String approverName,
        String status,
        Long actedBy,
        String actedByName,
        String comment,
        Instant actedAt,
        boolean canCurrentUserAct
) {
}
