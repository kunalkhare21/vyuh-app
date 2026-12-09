package com.vyuh.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DuplicateKanbanBoardRequest(
        @NotBlank @Size(max = 100) String name
) {
}
