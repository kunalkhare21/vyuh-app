package com.vyuh.sprint;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.issue.dto.IssueResponse;
import com.vyuh.user.User;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/projects/{projectId}")
@RequiresModule("planning")
public class SprintController {

    private final SprintService sprintService;

    public SprintController(SprintService sprintService) {
        this.sprintService = sprintService;
    }

    @GetMapping("/sprints")
    public List<SprintResponse> listSprints(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user) {

        return sprintService.listSprints(
                workspaceId, projectId, user.getId());
    }

    @PostMapping("/sprints")
    @ResponseStatus(HttpStatus.CREATED)
    public SprintResponse createSprint(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateSprintRequest request) {

        return sprintService.createSprint(
                workspaceId, projectId, user.getId(), request);
    }

    @PutMapping("/sprints/{sprintId}")
    public SprintResponse updateSprint(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateSprintRequest request) {

        return sprintService.updateSprint(
                workspaceId, projectId, sprintId, user.getId(), request);
    }

    @DeleteMapping("/sprints/{sprintId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSprint(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal User user) {

        sprintService.deleteSprint(
                workspaceId, projectId, sprintId, user.getId());
    }

    @PostMapping("/sprints/{sprintId}/start")
    public SprintResponse startSprint(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal User user) {

        return sprintService.startSprint(
                workspaceId, projectId, sprintId, user.getId());
    }

    @PostMapping("/sprints/{sprintId}/complete")
    public SprintResponse completeSprint(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal User user) {

        return sprintService.completeSprint(
                workspaceId, projectId, sprintId, user.getId());
    }

    @GetMapping("/sprints/{sprintId}/report")
    public SprintReportResponse getSprintReport(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal User user) {

        return sprintService.getSprintReport(
                workspaceId, projectId, sprintId, user.getId());
    }
    @GetMapping("/backlog")
    public List<IssueResponse> getBacklog(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user) {

        return sprintService.getBacklog(
                workspaceId, projectId, user.getId());
    }

    @GetMapping("/sprints/{sprintId}/issues")
    public List<IssueResponse> getSprintIssues(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal User user) {

        return sprintService.getSprintIssues(
                workspaceId, projectId, sprintId, user.getId());
    }

    @PostMapping("/sprints/{sprintId}/issues/{issueId}")
    public IssueResponse addIssueToSprint(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user) {

        return sprintService.addIssueToSprint(
                workspaceId, projectId, sprintId, issueId, user.getId());
    }

    @DeleteMapping("/sprints/{sprintId}/issues/{issueId}")
    public IssueResponse removeIssueFromSprint(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user) {

        return sprintService.removeIssueFromSprint(
                workspaceId, projectId, sprintId, issueId, user.getId());
    }
}
