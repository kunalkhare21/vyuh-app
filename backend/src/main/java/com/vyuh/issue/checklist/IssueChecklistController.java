package com.vyuh.issue.checklist;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.issue.IssueRepository;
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
@RequestMapping("/api/workspaces/{workspaceId}/projects/{projectId}/issues/{issueId}/checklist")
@RequiresModule("tasks")
public class IssueChecklistController {

    private final IssueChecklistItemRepository checklistRepository;
    private final IssueRepository issueRepository;
    private final ProjectRepository projectRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;

    public IssueChecklistController(
            IssueChecklistItemRepository checklistRepository,
            IssueRepository issueRepository,
            ProjectRepository projectRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository) {
        this.checklistRepository = checklistRepository;
        this.issueRepository = issueRepository;
        this.projectRepository = projectRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<IssueChecklistItem> list(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user) {
        requireAccess(workspaceId, projectId, issueId, user.getId());
        return checklistRepository.findAllByIssueIdOrderByPositionAscIdAsc(issueId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public IssueChecklistItem create(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateChecklistRequest request) {
        requireAccess(workspaceId, projectId, issueId, user.getId());
        int nextPos = checklistRepository.findAllByIssueIdOrderByPositionAscIdAsc(issueId).size();
        return checklistRepository.save(new IssueChecklistItem(
                issueId,
                request.title().trim(),
                Boolean.TRUE.equals(request.completed()),
                nextPos
        ));
    }

    @PatchMapping("/{itemId}")
    @Transactional
    public IssueChecklistItem update(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @PathVariable Long itemId,
            @AuthenticationPrincipal User user,
            @RequestBody UpdateChecklistRequest request) {
        requireAccess(workspaceId, projectId, issueId, user.getId());
        IssueChecklistItem item = checklistRepository.findByIdAndIssueId(itemId, issueId)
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
            @PathVariable Long issueId,
            @PathVariable Long itemId,
            @AuthenticationPrincipal User user) {
        requireAccess(workspaceId, projectId, issueId, user.getId());
        IssueChecklistItem item = checklistRepository.findByIdAndIssueId(itemId, issueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Checklist item not found"));
        checklistRepository.delete(item);
    }

    private void requireAccess(Long workspaceId, Long projectId, Long issueId, Long userId) {
        if (!workspaceRepository.existsById(workspaceId)
                || !membershipRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found");
        }
        if (projectRepository.findByIdAndWorkspaceId(projectId, workspaceId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found");
        }
        if (issueRepository.findByIdAndProjectId(issueId, projectId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Issue not found");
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
