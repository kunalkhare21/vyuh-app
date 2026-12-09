package com.vyuh.kanban.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public record KanbanBoardRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 500) String description,
        @NotBlank String visibility,
        @NotNull @Valid KanbanBoardFilters filters,
        @NotNull List<@Valid KanbanBoardColumnRequest> columns,
        @NotNull Map<String, Integer> wipLimits,
        @NotBlank String wipPolicy
) {
}
