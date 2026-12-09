package com.vyuh.kanban.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record KanbanBoardResponse(
        Long id,
        Long projectId,
        String name,
        String description,
        String visibility,
        Long createdBy,
        KanbanBoardFilters filters,
        List<KanbanBoardColumnResponse> columns,
        Map<String, Integer> wipLimits,
        String wipPolicy,
        boolean canManage,
        Instant createdAt,
        Instant updatedAt
) {
}
