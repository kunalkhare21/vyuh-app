package com.vyuh.workflow.dto;

public record WorkflowApprovalStageResponse(
        Integer stageOrder,
        String name,
        String approverRole,
        Long approverUserId
) {
}
