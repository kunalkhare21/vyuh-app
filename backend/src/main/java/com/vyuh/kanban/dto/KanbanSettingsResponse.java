package com.vyuh.kanban.dto;

public record KanbanSettingsResponse(
        Integer wipOpen,
        Integer wipInProgress,
        Integer wipInReview,
        Integer wipDone,
        String swimlaneMode
) {
}