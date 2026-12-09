package com.vyuh.kanban.dto;

import java.util.List;

public record KanbanBoardListResponse(
        List<KanbanBoardResponse> boards,
        Long selectedBoardId
) {
}
