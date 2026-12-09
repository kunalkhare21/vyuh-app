package com.vyuh.kanban.dto;

public record KanbanBoardColumnResponse(
        Long statusId,
        String statusKey,
        String title,
        Integer position
) {
}
