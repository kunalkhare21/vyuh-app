package com.vyuh.planning;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.issue.dto.IssueResponse;
import com.vyuh.user.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.vyuh.planning.PlanningResponses.EpicRoadmapItem;
import static com.vyuh.planning.PlanningResponses.IssueDependencyResponse;
import static com.vyuh.planning.PlanningResponses.ReleaseVersionResponse;
import static com.vyuh.planning.PlanningResponses.SprintCapacityResponse;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/projects/{projectId}/planning")
@RequiresModule("planning")
public class PlanningController {

    private final PlanningService planningService;

    public PlanningController(PlanningService planningService) {
        this.planningService = planningService;
    }

    @GetMapping("/versions")
    public List<ReleaseVersionResponse> listVersions(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user) {
        return planningService.listVersions(workspaceId, projectId, user.getId());
    }

    @PostMapping("/versions")
    @ResponseStatus(HttpStatus.CREATED)
    public ReleaseVersionResponse createVersion(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ReleaseVersionRequest request) {
        return planningService.createVersion(workspaceId, projectId, user.getId(), request);
    }

    @PutMapping("/versions/{versionId}")
    public ReleaseVersionResponse updateVersion(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long versionId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ReleaseVersionRequest request) {
        return planningService.updateVersion(workspaceId, projectId, versionId, user.getId(), request);
    }

    @DeleteMapping("/versions/{versionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteVersion(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long versionId,
            @AuthenticationPrincipal User user) {
        planningService.deleteVersion(workspaceId, projectId, versionId, user.getId());
    }

    @GetMapping("/roadmap")
    public List<EpicRoadmapItem> getEpicRoadmap(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user) {
        return planningService.getEpicRoadmap(workspaceId, projectId, user.getId());
    }

    @GetMapping("/issues")
    public List<IssueResponse> filterIssues(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) Long epicId,
            @RequestParam(required = false) Long sprintId,
            @RequestParam(required = false) Long releaseId,
            @RequestParam(required = false) String status) {
        return planningService.filterIssues(
                workspaceId, projectId, user.getId(), epicId, sprintId, releaseId, status);
    }

    @PutMapping("/backlog/order")
    public List<IssueResponse> reorderBacklog(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody BacklogOrderRequest request) {
        return planningService.reorderBacklog(
                workspaceId, projectId, user.getId(), request.issueIds());
    }

    @PutMapping("/issues/{issueId}")
    public IssueResponse updateIssuePlanning(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user,
            @RequestBody IssuePlanningRequest request) {
        return planningService.updateIssuePlanning(
                workspaceId, projectId, issueId, user.getId(), request);
    }

    @GetMapping("/issues/{issueId}/dependencies")
    public List<IssueDependencyResponse> listDependencies(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user) {
        return planningService.listDependencies(
                workspaceId, projectId, issueId, user.getId());
    }

    @PostMapping("/issues/{issueId}/dependencies")
    @ResponseStatus(HttpStatus.CREATED)
    public IssueDependencyResponse createDependency(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody IssueDependencyRequest request) {
        return planningService.createDependency(
                workspaceId, projectId, issueId, user.getId(), request);
    }

    @DeleteMapping("/dependencies/{dependencyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDependency(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long dependencyId,
            @AuthenticationPrincipal User user) {
        planningService.deleteDependency(
                workspaceId, projectId, dependencyId, user.getId());
    }

    @GetMapping("/sprints/{sprintId}/capacity")
    public SprintCapacityResponse getSprintCapacity(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal User user) {
        return planningService.getSprintCapacity(
                workspaceId, projectId, sprintId, user.getId());
    }

    @PutMapping("/sprints/{sprintId}/capacity")
    public SprintCapacityResponse updateSprintCapacity(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody SprintCapacityRequest request) {
        return planningService.updateSprintCapacity(
                workspaceId, projectId, sprintId, user.getId(), request);
    }
}
