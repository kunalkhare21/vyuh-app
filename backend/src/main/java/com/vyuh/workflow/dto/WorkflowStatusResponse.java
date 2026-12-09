package com.vyuh.workflow.dto;

import java.time.Instant;

public record WorkflowStatusResponse(
        Long id,
        String statusKey,
        String name,
        String category,
        int position,
        boolean initial,
        boolean active,
        Instant createdAt
) {}
