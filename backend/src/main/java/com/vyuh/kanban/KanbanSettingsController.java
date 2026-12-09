package com.vyuh.kanban;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.kanban.dto.KanbanSettingsResponse;
import com.vyuh.kanban.dto.UpdateKanbanPreferenceRequest;
import com.vyuh.kanban.dto.UpdateKanbanSettingsRequest;
import com.vyuh.kanban.service.KanbanSettingsService;
import com.vyuh.user.User;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(
    "/api/workspaces/{workspaceId}/projects/{projectId}/kanban-settings"
)
@RequiresModule("kanban")
public class KanbanSettingsController {

    private final KanbanSettingsService kanbanSettingsService;

    public KanbanSettingsController(
            KanbanSettingsService kanbanSettingsService) {
        this.kanbanSettingsService = kanbanSettingsService;
    }

    @GetMapping
    public KanbanSettingsResponse getSettings(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user) {

        return kanbanSettingsService.getSettings(
                workspaceId, projectId, user.getId());
    }

    @PutMapping
    public KanbanSettingsResponse updateSettings(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateKanbanSettingsRequest request) {

        return kanbanSettingsService.updateSettings(
                workspaceId, projectId, user.getId(), request);
    }

    @PutMapping("/preference")
    public KanbanSettingsResponse updatePreference(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateKanbanPreferenceRequest request) {

        return kanbanSettingsService.updatePreference(
                workspaceId, projectId, user.getId(), request);
    }
}