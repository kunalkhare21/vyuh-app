package com.vyuh.kanban.dto;

import java.util.List;

public record KanbanBoardFilters(
        String query,
        List<String> statusKeys,
        List<String> priorities,
        List<String> issueTypes,
        Long assigneeId,
        Long sprintId
) {
    public static KanbanBoardFilters empty() {
        return new KanbanBoardFilters("", List.of(), List.of(), List.of(), null, null);
    }
}
