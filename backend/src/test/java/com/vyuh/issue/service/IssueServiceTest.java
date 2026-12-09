package com.vyuh.issue.service;

import jakarta.persistence.EntityManager;
import com.vyuh.issue.activity.IssueActivityService;
import com.vyuh.notification.NotificationService;
import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.issue.dto.ChangeIssueStatusRequest;
import com.vyuh.issue.dto.CreateIssueRequest;
import com.vyuh.issue.dto.IssueResponse;
import com.vyuh.issue.dto.IssueStatus;
import com.vyuh.issue.dto.UpdateIssueRequest;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.sprint.SprintRepository;
import com.vyuh.sprint.SprintIssueHistoryRepository;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;
import com.vyuh.workspace.WorkspaceAdminPermissionRepository;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceAdminPermission;
import com.vyuh.workflow.WorkflowStatus;
import com.vyuh.workflow.WorkflowApprovalRunRepository;
import com.vyuh.workflow.service.WorkflowService;
import com.vyuh.workflow.service.WorkflowTransitionPolicyService;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IssueServiceTest {

    @Mock
    private IssueRepository issueRepository;

    @Mock
    private IssueActivityService activityService;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMembershipRepository membershipRepository;

    @Mock
    private WorkspaceAdminPermissionRepository permissionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EntityManager entityManager;

    @Mock
    private SprintRepository sprintRepository;

    @Mock
    private SprintIssueHistoryRepository sprintHistoryRepository;

    @Mock
    private WorkflowService workflowService;

    @Mock
    private WorkflowTransitionPolicyService transitionPolicyService;

    @Mock
    private WorkflowApprovalRunRepository approvalRunRepository;

    @Mock
    private NotificationService notificationService;

    private IssueService service;

    @BeforeEach
    void setUp() {
        service = new IssueService(
                issueRepository,
                projectRepository,
                workspaceRepository,
                membershipRepository,
                permissionRepository,
                userRepository,
                activityService,
                entityManager,
                sprintRepository,
                sprintHistoryRepository,
                workflowService,
                transitionPolicyService,
                approvalRunRepository,
                notificationService
        );
    }

    @Test
    void createIssueReturnsGeneratedIssueKey() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long userId = 1L;

        Project project = mock(Project.class);
        when(project.getId()).thenReturn(projectId);
        when(project.getProjectKey()).thenReturn("HAT");

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId)).thenReturn(true);
        when(projectRepository.findByIdAndWorkspaceIdForUpdate(
                projectId, workspaceId)).thenReturn(Optional.of(project));
        when(issueRepository.findMaxIssueNumberByProjectId(projectId))
                .thenReturn(0L);

        when(issueRepository.save(any(Issue.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        WorkflowStatus initialStatus = mock(WorkflowStatus.class);
        when(initialStatus.getStatusKey()).thenReturn("OPEN");
        when(workflowService.getInitialStatusForProject(projectId))
                .thenReturn(initialStatus);

        CreateIssueRequest request = new CreateIssueRequest(
                " Verify Issues API ",
                " Test description ",
                CreateIssueRequest.IssueType.TASK,
                CreateIssueRequest.IssuePriority.MEDIUM,
                null
        );

        IssueResponse response = service.createIssue(
                workspaceId, projectId, userId, request);

        assertEquals("HAT-1", response.issueKey());
        assertEquals("Verify Issues API", response.summary());
        assertEquals("Test description", response.description());
        assertEquals("TASK", response.issueType());
        assertEquals("OPEN", response.status());
        assertEquals("MEDIUM", response.priority());
        assertEquals(userId, response.reporterId());

        verify(issueRepository).save(any(Issue.class));
    }

    @Test
    void createIssueRejectsAssigneeWhoIsNotWorkspaceMember() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long reporterId = 1L;
        Long assigneeId = 99L;

        Project project = mock(Project.class);

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, reporterId)).thenReturn(true);
        when(projectRepository.findByIdAndWorkspaceIdForUpdate(
                projectId, workspaceId)).thenReturn(Optional.of(project));
        when(userRepository.existsById(assigneeId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, assigneeId)).thenReturn(false);

        CreateIssueRequest request = new CreateIssueRequest(
                "Test invalid assignee",
                null,
                CreateIssueRequest.IssueType.TASK,
                CreateIssueRequest.IssuePriority.MEDIUM,
                assigneeId
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createIssue(
                        workspaceId, projectId, reporterId, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(issueRepository, never()).save(any());
    }

    @Test
    void nonMemberCannotListIssues() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long userId = 99L;

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.listIssues(workspaceId, projectId, userId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(issueRepository, never())
                .findAllByProjectIdOrderByIssueNumberAsc(anyLong());
    }

    @Test
    void listIssuesReturnsIssuesInRepositoryOrder() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long userId = 1L;

        Project project = mock(Project.class);
        when(project.getProjectKey()).thenReturn("HAT");

        Issue first = new Issue(
                projectId, 1L, "First issue", null,
                "TASK", "OPEN", "MEDIUM", userId, null);

        Issue second = new Issue(
                projectId, 2L, "Second issue", null,
                "BUG", "OPEN", "HIGH", userId, null);

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId)).thenReturn(true);
        when(projectRepository.findByIdAndWorkspaceId(
                projectId, workspaceId)).thenReturn(Optional.of(project));
        when(issueRepository.findAllByProjectIdOrderByIssueNumberAsc(projectId))
                .thenReturn(List.of(first, second));

        List<IssueResponse> responses = service.listIssues(
                workspaceId, projectId, userId);

        assertEquals(2, responses.size());
        assertEquals("HAT-1", responses.get(0).issueKey());
        assertEquals("HAT-2", responses.get(1).issueKey());
        assertEquals("First issue", responses.get(0).summary());
        assertEquals("Second issue", responses.get(1).summary());
    }

    @Test
    void updateIssueUpdatesIssueDetails() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 2L;

        Project project = mock(Project.class);
        when(project.getProjectKey()).thenReturn("HAT");

        Issue issue = new Issue(
                projectId, 5L, "Old summary", "Old description",
                "TASK", "OPEN", "LOW", 1L, null);

        ReflectionTestUtils.setField(issue, "id", issueId);

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId)).thenReturn(true);
        when(projectRepository.findByIdAndWorkspaceId(
                projectId, workspaceId)).thenReturn(Optional.of(project));
        when(issueRepository.findByIdAndProjectId(
                issueId, projectId)).thenReturn(Optional.of(issue));

        UpdateIssueRequest request = new UpdateIssueRequest(
                "Updated summary",
                "Updated description",
                CreateIssueRequest.IssueType.BUG,
                CreateIssueRequest.IssuePriority.HIGH,
                null
        );

        IssueResponse response = service.updateIssue(
                workspaceId, projectId, issueId, userId, request);

        assertEquals("HAT-5", response.issueKey());
        assertEquals("Updated summary", response.summary());
        assertEquals("Updated description", response.description());
        assertEquals("BUG", response.issueType());
        assertEquals("HIGH", response.priority());
        assertNull(response.assigneeId());
        assertEquals("OPEN", response.status());
        verify(activityService, times(4)).recordActivity(
                eq(issueId),
                eq(userId),
                eq("ISSUE_FIELD_CHANGED"),
                anyString(),
                any(),
                any()
        );
        verify(issueRepository).saveAndFlush(issue);
        verify(entityManager).refresh(issue);
    }

    @Test
    void changeIssueStatusUpdatesStatus() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 2L;

        Project project = mock(Project.class);
        when(project.getProjectKey()).thenReturn("HAT");

        Issue issue = new Issue(
                projectId, 5L, "Test issue", null,
                "TASK", "OPEN", "MEDIUM", 1L, null);
        ReflectionTestUtils.setField(issue, "id", issueId);

        WorkflowStatus openStatus = new WorkflowStatus(
                10L, "OPEN", "Open", "TODO", 1, true, true);
        WorkflowStatus inProgressStatus = new WorkflowStatus(
                10L, "IN_PROGRESS", "In Progress", "IN_PROGRESS", 2, false, true);

        issue.assignWorkflowStatus(openStatus);

        when(workflowService.getActiveStatusForProject(projectId, "IN_PROGRESS"))
                .thenReturn(inProgressStatus);

        com.vyuh.workflow.WorkflowTransition transition =
                mock(com.vyuh.workflow.WorkflowTransition.class);
        when(workflowService.validateTransition(openStatus, inProgressStatus))
                .thenReturn(transition);

        WorkspaceMembership actorMembership = mock(WorkspaceMembership.class);
        when(actorMembership.getRole()).thenReturn("OWNER");
        when(membershipRepository.findByWorkspaceIdAndUserId(workspaceId, userId))
                .thenReturn(Optional.of(actorMembership));

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId)).thenReturn(true);
        when(projectRepository.findByIdAndWorkspaceId(
                projectId, workspaceId)).thenReturn(Optional.of(project));
        when(issueRepository.findByIdAndProjectIdForUpdate(
                issueId, projectId)).thenReturn(Optional.of(issue));

        ChangeIssueStatusRequest request =
                new ChangeIssueStatusRequest("IN_PROGRESS");

        IssueResponse response = service.changeIssueStatus(
                workspaceId, projectId, issueId, userId, request);

        assertEquals("HAT-5", response.issueKey());
        assertEquals("IN_PROGRESS", response.status());
        verify(activityService).recordActivity(
                eq(issueId),
                eq(userId),
                eq("ISSUE_STATUS_CHANGED"),
                eq("status"),
                eq("OPEN"),
                eq("IN_PROGRESS")
        );
        verify(issueRepository).saveAndFlush(issue);
        verify(entityManager).refresh(issue);
    }

    @Test
    void updateIssueRejectsInvalidAssignee() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 1L;
        Long invalidAssigneeId = 99L;

        Project project = mock(Project.class);

        Issue issue = new Issue(
                projectId, 5L, "Original summary", null,
                "TASK", "OPEN", "MEDIUM", userId, null);

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId)).thenReturn(true);
        when(projectRepository.findByIdAndWorkspaceId(
                projectId, workspaceId)).thenReturn(Optional.of(project));
        when(issueRepository.findByIdAndProjectId(
                issueId, projectId)).thenReturn(Optional.of(issue));
        when(userRepository.existsById(invalidAssigneeId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, invalidAssigneeId)).thenReturn(false);

        UpdateIssueRequest request = new UpdateIssueRequest(
                "Updated summary",
                null,
                CreateIssueRequest.IssueType.TASK,
                CreateIssueRequest.IssuePriority.HIGH,
                invalidAssigneeId
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateIssue(
                        workspaceId, projectId, issueId, userId, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Original summary", issue.getSummary());
    }

    @Test
    void nonMemberCannotUpdateIssue() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 99L;

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId)).thenReturn(false);

        UpdateIssueRequest request = new UpdateIssueRequest(
                "Updated summary",
                null,
                CreateIssueRequest.IssueType.TASK,
                CreateIssueRequest.IssuePriority.MEDIUM,
                null
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateIssue(
                        workspaceId, projectId, issueId, userId, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(issueRepository, never())
                .findByIdAndProjectId(anyLong(), anyLong());
    }

    @Test
    void updateIssueRejectsIssueFromAnotherProject() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 1L;

        Project project = mock(Project.class);

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId)).thenReturn(true);
        when(projectRepository.findByIdAndWorkspaceId(
                projectId, workspaceId)).thenReturn(Optional.of(project));
        when(issueRepository.findByIdAndProjectId(
                issueId, projectId)).thenReturn(Optional.empty());

        UpdateIssueRequest request = new UpdateIssueRequest(
                "Updated summary",
                null,
                CreateIssueRequest.IssueType.TASK,
                CreateIssueRequest.IssuePriority.MEDIUM,
                null
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateIssue(
                        workspaceId, projectId, issueId, userId, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void ownerCanDeleteIssueWithoutAdminPermission() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 1L;

        stubDeleteAccess(workspaceId, projectId, userId, "OWNER");

        Issue issue = createDeleteTestIssue(projectId);
        when(issueRepository.findByIdAndProjectId(issueId, projectId))
                .thenReturn(Optional.of(issue));

        service.deleteIssue(workspaceId, projectId, issueId, userId);

        verify(issueRepository).delete(issue);
        verify(permissionRepository, never()).findByWorkspaceId(anyLong());
    }

    @Test
    void adminCanDeleteIssueWhenPermissionIsEnabled() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 2L;

        stubDeleteAccess(workspaceId, projectId, userId, "ADMIN");

        WorkspaceAdminPermission permission =
                new WorkspaceAdminPermission(workspaceId);

        permission.updatePermissions(
                false, false, false, false, false,
                false, false, false, false, true
        );

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permission));

        Issue issue = createDeleteTestIssue(projectId);
        when(issueRepository.findByIdAndProjectId(issueId, projectId))
                .thenReturn(Optional.of(issue));

        service.deleteIssue(workspaceId, projectId, issueId, userId);

        verify(issueRepository).delete(issue);
    }

    @Test
    void adminCannotDeleteIssueWhenPermissionIsDisabled() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 2L;

        stubDeleteAccess(workspaceId, projectId, userId, "ADMIN");

        WorkspaceAdminPermission permission =
                new WorkspaceAdminPermission(workspaceId);

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permission));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.deleteIssue(
                        workspaceId, projectId, issueId, userId)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(issueRepository, never()).delete(any(Issue.class));
    }

    @Test
    void adminCannotDeleteIssueWhenPermissionRecordIsMissing() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 2L;

        stubDeleteAccess(workspaceId, projectId, userId, "ADMIN");

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.deleteIssue(
                        workspaceId, projectId, issueId, userId)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(issueRepository, never()).delete(any(Issue.class));
    }

    @Test
    void memberCannotDeleteIssue() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 3L;

        stubDeleteAccess(workspaceId, projectId, userId, "MEMBER");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.deleteIssue(
                        workspaceId, projectId, issueId, userId)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(issueRepository, never()).delete(any(Issue.class));
        verify(permissionRepository, never()).findByWorkspaceId(anyLong());
    }

    @Test
    void nonMemberCannotDeleteIssue() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 99L;

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.deleteIssue(
                        workspaceId, projectId, issueId, userId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(issueRepository, never()).delete(any(Issue.class));
    }

    @Test
    void cannotDeleteIssueFromAnotherProject() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 1L;

        stubDeleteAccess(workspaceId, projectId, userId, "OWNER");

        when(issueRepository.findByIdAndProjectId(issueId, projectId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.deleteIssue(
                        workspaceId, projectId, issueId, userId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(issueRepository, never()).delete(any(Issue.class));
    }

    private void stubDeleteAccess(
            Long workspaceId,
            Long projectId,
            Long userId,
            String role) {

        Project project = mock(Project.class);

        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(true);

        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId))
                .thenReturn(true);

        when(projectRepository.findByIdAndWorkspaceId(
                projectId, workspaceId))
                .thenReturn(Optional.of(project));

        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, userId))
                .thenReturn(Optional.of(
                        new WorkspaceMembership(workspaceId, userId, role)
                ));
    }

    private Issue createDeleteTestIssue(Long projectId) {
        return new Issue(
                projectId,
                5L,
                "Issue to delete",
                null,
                "TASK",
                "OPEN",
                "MEDIUM",
                1L,
                null
        );
    }

}


