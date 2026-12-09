package com.vyuh.workflow.dto;

import java.time.Instant;

public record WorkflowTransitionResponse(
        Long id,
        Long fromStatusId,
        Long toStatusId,
        String name,
        boolean enabled,
        Instant createdAt,
        WorkflowTransitionRulesResponse rules
) {}
