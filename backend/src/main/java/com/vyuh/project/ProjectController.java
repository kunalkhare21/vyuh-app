
package com.vyuh.project;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.project.dto.CreateProjectRequest;
import com.vyuh.project.dto.UpdateProjectRequest;
import com.vyuh.project.service.ProjectService;
import com.vyuh.user.User;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/projects")
@RequiresModule("projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public List<Project> listProjects(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal User user) {

        return projectService.listProjects(
                workspaceId,
                user.getId()
        );
    }

    @GetMapping("/{projectId}")
    public Project getProject(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user) {

        return projectService.getProject(
                workspaceId,
                projectId,
                user.getId()
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Project createProject(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateProjectRequest request) {

        return projectService.createProject(
                workspaceId,
                user.getId(),
                request.name(),
                request.projectKey(),
                request.description(),
                request.priority(),
                request.startDate(),
                request.dueDate()
        );
    }

    @PutMapping("/{projectId}")
    public Project updateProject(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateProjectRequest request) {

        return projectService.updateProject(
                workspaceId,
                projectId,
                user.getId(),
                request.name(),
                request.projectKey(),
                request.description(),
                request.priority(),
                request.startDate(),
                request.dueDate()
        );
    }

    @DeleteMapping("/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProject(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user) {

        projectService.deleteProject(
                workspaceId,
                projectId,
                user.getId()
        );
    }
}
