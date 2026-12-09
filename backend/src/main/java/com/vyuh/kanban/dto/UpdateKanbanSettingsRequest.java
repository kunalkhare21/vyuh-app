package com.vyuh.kanban.dto;

import jakarta.validation.constraints.Min;

public record UpdateKanbanSettingsRequest(

        @Min(value = 1, message = "WIP limit must be at least 1")
        Integer wipOpen,

        @Min(value = 1, message = "WIP limit must be at least 1")
        Integer wipInProgress,

        @Min(value = 1, message = "WIP limit must be at least 1")
        Integer wipInReview,

        @Min(value = 1, message = "WIP limit must be at least 1")
        Integer wipDone

) {
}