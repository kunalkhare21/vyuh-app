package com.vyuh.workflow.dto;

import java.time.Instant;
import java.util.List;

public record WorkflowTransitionRulesResponse(
        Long id,
        Long transitionId,
        List<String> allowedRoles,
        List<String> conditions,
        List<String> validators,
        boolean requireAssignee,
        boolean requireAcceptanceCriteria,
        boolean requireStoryPoints,
        List<WorkflowApprovalStageResponse> approvalStages,
        Instant createdAt,
        Instant updatedAt
) {
}