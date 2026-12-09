package com.vyuh.kanban.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.issue.service.IssueService;
import com.vyuh.kanban.KanbanBoard;
import com.vyuh.kanban.KanbanBoardRepository;
import com.vyuh.kanban.ProjectKanbanSettingsRepository;
import com.vyuh.kanban.ProjectKanbanUserPreferenceRepository;
import com.vyuh.kanban.dto.KanbanBoardColumnRequest;
import com.vyuh.kanban.dto.KanbanBoardFilters;
import com.vyuh.kanban.dto.KanbanBoardRequest;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.sprint.SprintRepository;
import com.vyuh.workflow.ProjectWorkflow;
import com.vyuh.workflow.ProjectWorkflowRepository;
import com.vyuh.workflow.WorkflowStatus;
import com.vyuh.workflow.WorkflowStatusRepository;
import com.vyuh.workspace.WorkspaceAdminPermissionRepository;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KanbanBoardServiceTest {

    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private WorkspaceRepository workspaceRepository;
    @Mock
    private WorkspaceMembershipRepository membershipRepository;
    @Mock
    private WorkspaceAdminPermissionRepository permissionRepository;
    @Mock
    private KanbanBoardRepository boardRepository;
    @Mock
    private ProjectKanbanSettingsRepository legacySettingsRepository;
    @Mock
    private ProjectKanbanUserPreferenceRepository preferenceRepository;
    @Mock
    private ProjectWorkflowRepository workflowRepository;
    @Mock
    private WorkflowStatusRepository statusRepository;
    @Mock
    private IssueRepository issueRepository;
    @Mock
    private SprintRepository sprintRepository;
    @Mock
    private IssueService issueService;

    private KanbanBoardService service;

    @BeforeEach
    void setUp() {
        service = new KanbanBoardService(
                projectRepository,
                workspaceRepository,
                membershipRepository,
                permissionRepository,
                boardRepository,
                legacySettingsRepository,
                preferenceRepository,
                workflowRepository,
                statusRepository,
                issueRepository,
                sprintRepository,
                issueService,
                new ObjectMapper()
        );
    }

    @Test
    void listBoardsDoesNotExposePrivateBoardToOtherWorkspaceMembers() {
        long workspaceId = 10L;
        long projectId = 20L;
        long userId = 30L;
        WorkspaceMembership member =
                new WorkspaceMembership(workspaceId, userId, "MEMBER");
        Project project = new Project(workspaceId, "Alpha", "ALPHA", null, 1L);
        KanbanBoard privateBoard = new KanbanBoard(
                workspaceId, projectId, "Personal", null, "PRIVATE", 99L,
                "{\"query\":\"\"}", null, "{}", "WARNING");

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.findByWorkspaceIdAndUserId(workspaceId, userId))
                .thenReturn(Optional.of(member));
        when(projectRepository.findByIdAndWorkspaceId(projectId, workspaceId))
                .thenReturn(Optional.of(project));
        when(boardRepository.findAllByProjectIdOrderByCreatedAtAscIdAsc(projectId))
                .thenReturn(List.of(privateBoard));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.listBoards(workspaceId, projectId, userId));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    @Test
    void createSharedBoardRequiresProjectSettingsPermission() {
        long workspaceId = 10L;
        long projectId = 20L;
        long userId = 30L;
        Project project = new Project(workspaceId, "Alpha", "ALPHA", null, userId);

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.findByWorkspaceIdAndUserId(workspaceId, userId))
                .thenReturn(Optional.of(
                        new WorkspaceMembership(workspaceId, userId, "MEMBER")));
        when(projectRepository.findByIdAndWorkspaceId(projectId, workspaceId))
                .thenReturn(Optional.of(project));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createBoard(
                        workspaceId,
                        projectId,
                        userId,
                        new com.vyuh.kanban.dto.KanbanBoardRequest(
                                "Shared", null, "SHARED",
                                com.vyuh.kanban.dto.KanbanBoardFilters.empty(),
                                List.of(), java.util.Map.of(), "WARNING")));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(workflowRepository, never()).findByProjectId(projectId);
    }

    @Test
    void workspaceMemberCanCreatePrivateBoardWithWorkflowColumns() {
        long workspaceId = 10L;
        long projectId = 20L;
        long userId = 30L;
        long workflowId = 60L;
        Project project = new Project(workspaceId, "Alpha", "ALPHA", null, userId);
        ProjectWorkflow workflow = new ProjectWorkflow(projectId, "Workflow", true);
        ReflectionTestUtils.setField(workflow, "id", workflowId);
        WorkflowStatus status = new WorkflowStatus(
                workflowId, "OPEN", "Open", "TODO", 0, true, true);
        ReflectionTestUtils.setField(status, "id", 1L);

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.findByWorkspaceIdAndUserId(workspaceId, userId))
                .thenReturn(Optional.of(
                        new WorkspaceMembership(workspaceId, userId, "MEMBER")));
        when(projectRepository.findByIdAndWorkspaceId(projectId, workspaceId))
                .thenReturn(Optional.of(project));
        when(workflowRepository.findByProjectId(projectId))
                .thenReturn(Optional.of(workflow));
        when(statusRepository.findAllByWorkflowIdOrderByPositionAsc(workflowId))
                .thenReturn(List.of(status));
        when(boardRepository.existsByProjectIdAndNameIgnoreCase(projectId, "Personal"))
                .thenReturn(false);
        when(boardRepository.save(org.mockito.ArgumentMatchers.any(KanbanBoard.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.createBoard(
                workspaceId,
                projectId,
                userId,
                new KanbanBoardRequest(
                        "Personal",
                        null,
                        "PRIVATE",
                        KanbanBoardFilters.empty(),
                        List.of(new KanbanBoardColumnRequest(1L, "Ready", 0)),
                        Map.of(),
                        "WARNING"));

        assertEquals("PRIVATE", response.visibility());
        assertEquals("Ready", response.columns().get(0).title());
        assertEquals("OPEN", response.columns().get(0).statusKey());
        assertEquals(true, response.canManage());
    }

    @Test
    void deleteBoardKeepsAtLeastOneSharedBoardForTheProject() {
        long workspaceId = 10L;
        long projectId = 20L;
        long boardId = 40L;
        long userId = 30L;
        WorkspaceMembership member =
                new WorkspaceMembership(workspaceId, userId, "MEMBER");
        Project project = new Project(workspaceId, "Alpha", "ALPHA", null, userId);
        KanbanBoard sharedBoard = new KanbanBoard(
                workspaceId, projectId, "Shared", null, "SHARED", userId,
                "{\"query\":\"\"}", null, "{}", "WARNING");

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.findByWorkspaceIdAndUserId(workspaceId, userId))
                .thenReturn(Optional.of(member));
        when(projectRepository.findByIdAndWorkspaceId(projectId, workspaceId))
                .thenReturn(Optional.of(project));
        when(boardRepository.findByIdAndProjectId(boardId, projectId))
                .thenReturn(Optional.of(sharedBoard));
        when(boardRepository.countByProjectId(projectId)).thenReturn(2L);
        when(boardRepository.countByProjectIdAndVisibility(projectId, "SHARED"))
                .thenReturn(1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.deleteBoard(
                        workspaceId, projectId, boardId, userId));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(boardRepository, never()).delete(sharedBoard);
    }

    @Test
    void moveIssueBlocksWhenBoardWipLimitHasBeenReached() {
        long workspaceId = 10L;
        long projectId = 20L;
        long boardId = 40L;
        long issueId = 50L;
        long userId = 30L;
        long workflowId = 60L;
        Project project = new Project(workspaceId, "Alpha", "ALPHA", null, userId);
        WorkspaceMembership member =
                new WorkspaceMembership(workspaceId, userId, "MEMBER");
        ProjectWorkflow workflow = new ProjectWorkflow(projectId, "Workflow", true);
        ReflectionTestUtils.setField(workflow, "id", workflowId);
        WorkflowStatus currentStatus = new WorkflowStatus(
                workflowId, "OPEN", "Open", "TODO", 0, true, true);
        ReflectionTestUtils.setField(currentStatus, "id", 1L);
        WorkflowStatus targetStatus = new WorkflowStatus(
                workflowId, "IN_PROGRESS", "In progress", "IN_PROGRESS",
                1, false, true);
        ReflectionTestUtils.setField(targetStatus, "id", 2L);
        Issue issue = new Issue(
                projectId, 1L, "Issue", null, "TASK", "OPEN",
                "MEDIUM", userId, null);
        ReflectionTestUtils.setField(issue, "id", issueId);
        issue.assignWorkflowStatus(currentStatus);
        KanbanBoard board = new KanbanBoard(
                workspaceId,
                projectId,
                "Main",
                null,
                "PRIVATE",
                userId,
                "{\"query\":\"\"}",
                "[{\"statusId\":2,\"title\":\"Doing\",\"position\":0}]",
                "{\"IN_PROGRESS\":1}",
                "BLOCK");

        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.findByWorkspaceIdAndUserId(workspaceId, userId))
                .thenReturn(Optional.of(member));
        when(projectRepository.findByIdAndWorkspaceId(projectId, workspaceId))
                .thenReturn(Optional.of(project));
        when(projectRepository.findByIdAndWorkspaceIdForUpdate(projectId, workspaceId))
                .thenReturn(Optional.of(project));
        when(boardRepository.findByIdAndProjectId(boardId, projectId))
                .thenReturn(Optional.of(board));
        when(workflowRepository.findByProjectId(projectId))
                .thenReturn(Optional.of(workflow));
        when(statusRepository.findByIdAndWorkflowId(2L, workflowId))
                .thenReturn(Optional.of(targetStatus));
        when(statusRepository.findAllByWorkflowIdOrderByPositionAsc(workflowId))
                .thenReturn(List.of(currentStatus, targetStatus));
        when(issueRepository.findByIdAndProjectIdForUpdate(issueId, projectId))
                .thenReturn(Optional.of(issue));
        when(issueRepository.countByWorkflowStatusId(2L)).thenReturn(1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.moveIssue(
                        workspaceId, projectId, boardId, issueId, 2L, userId));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(issueService, never()).changeIssueStatus(
                org.mockito.ArgumentMatchers.eq(workspaceId),
                org.mockito.ArgumentMatchers.eq(projectId),
                org.mockito.ArgumentMatchers.eq(issueId),
                org.mockito.ArgumentMatchers.eq(userId),
                org.mockito.ArgumentMatchers.any());
    }
}
