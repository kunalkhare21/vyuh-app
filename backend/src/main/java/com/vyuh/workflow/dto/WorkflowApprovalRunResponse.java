package com.vyuh.workflow.dto;

import java.time.Instant;
import java.util.List;

public record WorkflowApprovalRunResponse(
        Long id,
        Long issueId,
        String transitionName,
        String fromStatusKey,
        String toStatusKey,
        String status,
        int currentStageOrder,
        Long requestedBy,
        String requesterName,
        Instant createdAt,
        Instant completedAt,
        List<WorkflowApprovalStepResponse> steps
) {
}
