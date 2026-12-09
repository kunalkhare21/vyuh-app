package com.vyuh.workflow.dto;

import java.util.List;

public record WorkflowConfigurationResponse(
        Long workflowId,
        Long projectId,
        String name,
        String description,
        boolean defaultWorkflow,
        List<WorkflowStatusResponse> statuses,
        List<WorkflowTransitionResponse> transitions
) {}
