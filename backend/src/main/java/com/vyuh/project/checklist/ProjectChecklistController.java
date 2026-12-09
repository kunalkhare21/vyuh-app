package com.vyuh.project.checklist;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.project.ProjectRepository;
import com.vyuh.user.User;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/projects/{projectId}/checklist")
@RequiresModule("projects")
public class ProjectChecklistController {

    private final ProjectChecklistItemRepository checklistRepository;
    private final ProjectRepository projectRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;

    public ProjectChecklistController(
            ProjectChecklistItemRepository checklistRepository,
            ProjectRepository projectRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository) {
        this.checklistRepository = checklistRepository;
        this.projectRepository = projectRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<ProjectChecklistItem> list(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user) {
        requireAccess(workspaceId, projectId, user.getId());
        return checklistRepository.findAllByProjectIdOrderByPositionAscIdAsc(projectId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ProjectChecklistItem create(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateChecklistRequest request) {
        requireAccess(workspaceId, projectId, user.getId());
        int nextPos = checklistRepository.findAllByProjectIdOrderByPositionAscIdAsc(projectId).size();
        return checklistRepository.save(new ProjectChecklistItem(
                projectId,
                request.title().trim(),
                Boolean.TRUE.equals(request.completed()),
                nextPos
        ));
    }

    @PatchMapping("/{itemId}")
    @Transactional
    public ProjectChecklistItem update(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long itemId,
            @AuthenticationPrincipal User user,
            @RequestBody UpdateChecklistRequest request) {
        requireAccess(workspaceId, projectId, user.getId());
        ProjectChecklistItem item = checklistRepository.findByIdAndProjectId(itemId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Checklist item not found"));
        item.update(request.title(), request.completed());
        return checklistRepository.save(item);
    }

    @DeleteMapping("/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void delete(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long itemId,
            @AuthenticationPrincipal User user) {
        requireAccess(workspaceId, projectId, user.getId());
        ProjectChecklistItem item = checklistRepository.findByIdAndProjectId(itemId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Checklist item not found"));
        checklistRepository.delete(item);
    }

    private void requireAccess(Long workspaceId, Long projectId, Long userId) {
        if (!workspaceRepository.existsById(workspaceId)
                || !membershipRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found");
        }
        if (projectRepository.findByIdAndWorkspaceId(projectId, workspaceId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found");
        }
    }

    public record CreateChecklistRequest(
            @NotBlank @Size(max = 255) String title,
            Boolean completed
    ) {}

    public record UpdateChecklistRequest(
            @Size(max = 255) String title,
            Boolean completed
    ) {}
}
