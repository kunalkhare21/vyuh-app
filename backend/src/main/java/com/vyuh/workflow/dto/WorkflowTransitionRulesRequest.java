package com.vyuh.workflow.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.Valid;

import java.util.List;

public record WorkflowTransitionRulesRequest(

        List<String> allowedRoles,

        List<String> conditions,

        List<String> validators,

        @NotNull
        Boolean requireAssignee,

        @NotNull
        Boolean requireAcceptanceCriteria,

        @NotNull
        Boolean requireStoryPoints,

        List<@Valid WorkflowApprovalStageRequest> approvalStages
) {
}