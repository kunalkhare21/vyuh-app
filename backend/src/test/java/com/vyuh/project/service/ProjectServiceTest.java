
package com.vyuh.project.service;

import com.vyuh.issue.IssueRepository;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.workspace.WorkspaceAdminPermission;
import com.vyuh.workspace.WorkspaceAdminPermissionRepository;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private IssueRepository issueRepository;

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMembershipRepository membershipRepository;

    @Mock
    private WorkspaceAdminPermissionRepository permissionRepository;

    @Mock
    private com.vyuh.workflow.service.WorkflowService workflowService;

    @InjectMocks
    private ProjectService projectService;

    private final Long workspaceId = 1L;
    private final Long userId = 10L;
    private final Long projectId = 100L;

    @BeforeEach
    void setUp() {
        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(true);
    }

    // PROJECT CREATION TESTS

    @Test
    void ownerCanCreateProject() {
        mockMembership("OWNER");

        when(projectRepository.existsByWorkspaceIdAndProjectKey(
                workspaceId, "HR"))
                .thenReturn(false);

        when(projectRepository.save(any(Project.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Project result = projectService.createProject(
                workspaceId, userId, "Human Resources",
                "HR", "HR project");

        assertNotNull(result);
        assertEquals("Human Resources", result.getName());

        verify(permissionRepository, never())
                .findByWorkspaceId(workspaceId);

        verify(projectRepository).save(any(Project.class));
        verify(workflowService).createDefaultWorkflow(result.getId());
    }

    @Test
    void adminCanCreateProjectWhenPermissionIsEnabled() {
        mockMembership("ADMIN");

        WorkspaceAdminPermission permissions =
                new WorkspaceAdminPermission(workspaceId);

        permissions.updatePermissions(
                false, false, false, false, false, false,
                true, false, false, false
        );

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permissions));

        when(projectRepository.existsByWorkspaceIdAndProjectKey(
                workspaceId, "HR"))
                .thenReturn(false);

        when(projectRepository.save(any(Project.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Project result = projectService.createProject(
                workspaceId, userId, "Human Resources",
                "HR", "HR project");

        assertNotNull(result);
        verify(projectRepository).save(any(Project.class));
        verify(workflowService).createDefaultWorkflow(result.getId());
    }

    @Test
    void adminCannotCreateProjectWhenPermissionIsDisabled() {
        mockMembership("ADMIN");

        WorkspaceAdminPermission permissions =
                new WorkspaceAdminPermission(workspaceId);

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permissions));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.createProject(
                        workspaceId, userId, "Human Resources",
                        "HR", "HR project")
        );

        assertEquals(403, exception.getStatusCode().value());

        verify(projectRepository, never())
                .save(any(Project.class));
    }

    @Test
    void adminCannotCreateProjectWhenPermissionRecordIsMissing() {
        mockMembership("ADMIN");

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.createProject(
                        workspaceId, userId, "Human Resources",
                        "HR", "HR project")
        );

        assertEquals(403, exception.getStatusCode().value());

        verify(projectRepository, never())
                .save(any(Project.class));
    }

    @Test
    void memberCannotCreateProject() {
        mockMembership("MEMBER");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.createProject(
                        workspaceId, userId, "Human Resources",
                        "HR", "HR project")
        );

        assertEquals(403, exception.getStatusCode().value());

        verify(permissionRepository, never())
                .findByWorkspaceId(workspaceId);

        verify(projectRepository, never())
                .save(any(Project.class));
    }

    // PROJECT UPDATE TESTS

    @Test
    void ownerCanUpdateProject() {
        mockMembership("OWNER");
        mockExistingProject();

        when(projectRepository.save(any(Project.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Project result = projectService.updateProject(
                workspaceId, projectId, userId,
                "Updated Project", "NEW",
                "Updated description");

        assertEquals("Updated Project", result.getName());
        assertEquals("NEW", result.getProjectKey());
        assertEquals("Updated description", result.getDescription());

        verify(permissionRepository, never())
                .findByWorkspaceId(workspaceId);

        verify(projectRepository).save(any(Project.class));
    }

    @Test
    void adminCanUpdateProjectWhenPermissionIsEnabled() {
        mockMembership("ADMIN");
        mockExistingProject();

        WorkspaceAdminPermission permissions =
                new WorkspaceAdminPermission(workspaceId);

        permissions.updatePermissions(
                false, false, false, false, false, false,
                false, false, true, false
        );
        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permissions));

        when(projectRepository.save(any(Project.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Project result = projectService.updateProject(
                workspaceId, projectId, userId,
                "Updated Project", "NEW",
                "Updated description");

        assertEquals("Updated Project", result.getName());
        assertEquals("NEW", result.getProjectKey());

        verify(projectRepository).save(any(Project.class));
    }

    @Test
    void adminCannotUpdateProjectWhenPermissionIsDisabled() {
        mockMembership("ADMIN");

        WorkspaceAdminPermission permissions =
                new WorkspaceAdminPermission(workspaceId);

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permissions));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.updateProject(
                        workspaceId, projectId, userId,
                        "Updated Project", "NEW", "Description")
        );

        assertEquals(403, exception.getStatusCode().value());

        verify(projectRepository, never())
                .findByIdAndWorkspaceIdForUpdate(any(), any());

        verify(projectRepository, never())
                .save(any(Project.class));
    }

    @Test
    void adminCannotUpdateProjectWhenPermissionRecordIsMissing() {
        mockMembership("ADMIN");

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.updateProject(
                        workspaceId, projectId, userId,
                        "Updated Project", "NEW", "Description")
        );

        assertEquals(403, exception.getStatusCode().value());

        verify(projectRepository, never())
                .save(any(Project.class));
    }

    @Test
    void memberCannotUpdateProject() {
        mockMembership("MEMBER");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.updateProject(
                        workspaceId, projectId, userId,
                        "Updated Project", "NEW", "Description")
        );

        assertEquals(403, exception.getStatusCode().value());

        verify(permissionRepository, never())
                .findByWorkspaceId(workspaceId);

        verify(projectRepository, never())
                .save(any(Project.class));
    }
    @Test
        void updateProjectRejectsProjectFromAnotherWorkspace() {
        mockMembership("OWNER");

        when(projectRepository.findByIdAndWorkspaceIdForUpdate(
                projectId, workspaceId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.updateProject(
                        workspaceId, projectId, userId,
                        "Unauthorized Update", "NEW", "Description")
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(projectRepository, never())
                .save(any(Project.class));
        }
    @Test
    void updateProjectRejectsDuplicateProjectKey() {
        mockMembership("OWNER");
        mockExistingProject();

        when(projectRepository.existsByWorkspaceIdAndProjectKey(
                workspaceId, "NEW"))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.updateProject(
                        workspaceId, projectId, userId,
                        "Updated Project", "NEW", "Description")
        );

        assertEquals(409, exception.getStatusCode().value());

        verify(projectRepository, never())
                .save(any(Project.class));
    }

    // PROJECT DELETION TESTS

    @Test
    void ownerCanDeleteProjectAndItsIssues() {
        mockMembership("OWNER");
        mockExistingProject();

        projectService.deleteProject(
                workspaceId, projectId, userId);

        InOrder inOrder = inOrder(issueRepository, projectRepository);

        inOrder.verify(issueRepository)
                .deleteAllByProjectId(projectId);

        inOrder.verify(projectRepository)
                .delete(any(Project.class));

        verify(permissionRepository, never())
                .findByWorkspaceId(workspaceId);
    }

    @Test
    void adminCanDeleteProjectWhenPermissionIsEnabled() {
        mockMembership("ADMIN");
        mockExistingProject();

        WorkspaceAdminPermission permissions =
                new WorkspaceAdminPermission(workspaceId);

        permissions.updatePermissions(
                false, false, false, false, false, false,
                false, true, false, false
        );

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permissions));

        projectService.deleteProject(
                workspaceId, projectId, userId);

        verify(issueRepository).deleteAllByProjectId(projectId);
        verify(projectRepository).delete(any(Project.class));
    }

    @Test
    void adminCannotDeleteProjectWhenPermissionIsDisabled() {
        mockMembership("ADMIN");

        WorkspaceAdminPermission permissions =
                new WorkspaceAdminPermission(workspaceId);

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permissions));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.deleteProject(
                        workspaceId, projectId, userId)
        );

        assertEquals(403, exception.getStatusCode().value());

        verify(projectRepository, never())
                .findByIdAndWorkspaceIdForUpdate(any(), any());

        verify(issueRepository, never())
                .deleteAllByProjectId(any());

        verify(projectRepository, never())
                .delete(any(Project.class));
    }

    @Test
    void adminCannotDeleteProjectWhenPermissionRecordIsMissing() {
        mockMembership("ADMIN");

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.deleteProject(
                        workspaceId, projectId, userId)
        );

        assertEquals(403, exception.getStatusCode().value());

        verify(issueRepository, never())
                .deleteAllByProjectId(any());

        verify(projectRepository, never())
                .delete(any(Project.class));
    }

    @Test
    void memberCannotDeleteProject() {
        mockMembership("MEMBER");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.deleteProject(
                        workspaceId, projectId, userId)
        );

        assertEquals(403, exception.getStatusCode().value());

        verify(permissionRepository, never())
                .findByWorkspaceId(workspaceId);

        verify(issueRepository, never())
                .deleteAllByProjectId(any());

        verify(projectRepository, never())
                .delete(any(Project.class));
    }
    @Test
        void deleteProjectRejectsProjectFromAnotherWorkspace() {
        mockMembership("OWNER");

        when(projectRepository.findByIdAndWorkspaceIdForUpdate(
                projectId, workspaceId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.deleteProject(
                        workspaceId, projectId, userId)
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(issueRepository, never())
                .deleteAllByProjectId(any());

        verify(projectRepository, never())
                .delete(any(Project.class));
        }
        
    @Test
    void deleteProjectReturnsNotFoundWhenProjectDoesNotExist() {
        mockMembership("OWNER");

        when(projectRepository.findByIdAndWorkspaceIdForUpdate(
                projectId, workspaceId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.deleteProject(
                        workspaceId, projectId, userId)
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(issueRepository, never())
                .deleteAllByProjectId(any());

        verify(projectRepository, never())
                .delete(any(Project.class));
    }

    @Test
    void deleteProjectDoesNotProceedWhenWorkspaceDoesNotExist() {
        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> projectService.deleteProject(
                        workspaceId, projectId, userId)
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(issueRepository, never())
                .deleteAllByProjectId(any());

        verify(projectRepository, never())
                .delete(any(Project.class));
    }

    // TEST HELPERS

    private void mockMembership(String role) {
        WorkspaceMembership membership =
                new WorkspaceMembership(workspaceId, userId, role);

        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, userId))
                .thenReturn(Optional.of(membership));
    }

    private void mockExistingProject() {
        Project project = new Project(
                workspaceId,
                "Old Project",
                "OLD",
                "Old description",
                userId
        );
        ReflectionTestUtils.setField(project, "id", projectId);

        when(projectRepository.findByIdAndWorkspaceIdForUpdate(
                projectId, workspaceId))
                .thenReturn(Optional.of(project));
    }
}
