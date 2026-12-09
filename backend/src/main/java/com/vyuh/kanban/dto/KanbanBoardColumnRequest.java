package com.vyuh.kanban.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record KanbanBoardColumnRequest(
        @NotNull Long statusId,
        @NotBlank @Size(max = 80) String title,
        @NotNull @Min(0) Integer position
) {
}
