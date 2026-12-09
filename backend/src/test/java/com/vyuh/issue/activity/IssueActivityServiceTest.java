
package com.vyuh.issue.activity;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.issue.activity.dto.IssueActivityResponse;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IssueActivityServiceTest {

    @Mock
    private IssueActivityRepository activityRepository;

    @Mock
    private IssueRepository issueRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMembershipRepository membershipRepository;

    @Mock
    private UserRepository userRepository;

    private IssueActivityService service;

    @BeforeEach
    void setUp() {
        service = new IssueActivityService(
                activityRepository,
                issueRepository,
                projectRepository,
                workspaceRepository,
                membershipRepository,
                userRepository
        );
    }

    @Test
    void getIssueActivityReturnsActivitiesWithActorNames() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 1L;

        Project project = mock(Project.class);

        Issue issue = new Issue(
                projectId,
                5L,
                "Test issue",
                null,
                "TASK",
                "OPEN",
                "MEDIUM",
                userId,
                null
        );

        ReflectionTestUtils.setField(issue, "id", issueId);

        IssueActivity createdActivity = new IssueActivity(
                issueId,
                userId,
                "ISSUE_CREATED",
                null,
                null,
                "HAT-5"
        );

        IssueActivity statusActivity = new IssueActivity(
                issueId,
                userId,
                "ISSUE_STATUS_CHANGED",
                "status",
                "OPEN",
                "IN_PROGRESS"
        );

        User actor = mock(User.class);
        when(actor.getFullName()).thenReturn("Kunal Khare");

        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(true);

        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId))
                .thenReturn(true);

        when(projectRepository.findByIdAndWorkspaceId(
                projectId, workspaceId))
                .thenReturn(Optional.of(project));

        when(issueRepository.findByIdAndProjectId(
                issueId, projectId))
                .thenReturn(Optional.of(issue));

        when(activityRepository
                .findAllByIssueIdOrderByCreatedAtAscIdAsc(issueId))
                .thenReturn(List.of(createdActivity, statusActivity));

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(actor));

        List<IssueActivityResponse> responses =
                service.getIssueActivity(
                        workspaceId,
                        projectId,
                        issueId,
                        userId
                );

        assertEquals(2, responses.size());

        assertEquals("ISSUE_CREATED", responses.get(0).action());
        assertEquals("Kunal Khare", responses.get(0).actorName());
        assertEquals("HAT-5", responses.get(0).newValue());

        assertEquals(
                "ISSUE_STATUS_CHANGED",
                responses.get(1).action()
        );
        assertEquals("Kunal Khare", responses.get(1).actorName());
        assertEquals("status", responses.get(1).fieldName());
        assertEquals("OPEN", responses.get(1).oldValue());
        assertEquals("IN_PROGRESS", responses.get(1).newValue());

        verify(activityRepository)
                .findAllByIssueIdOrderByCreatedAtAscIdAsc(issueId);

        verify(userRepository, times(2)).findById(userId);
    }

    @Test
    void nonMemberCannotViewIssueActivity() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 99L;

        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(true);

        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getIssueActivity(
                        workspaceId, projectId, issueId, userId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(projectRepository, never())
                .findByIdAndWorkspaceId(anyLong(), anyLong());

        verify(activityRepository, never())
                .findAllByIssueIdOrderByCreatedAtAscIdAsc(anyLong());
    }

    @Test
    void getIssueActivityRejectsMissingWorkspace() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 1L;

        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getIssueActivity(
                        workspaceId, projectId, issueId, userId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(membershipRepository, never())
                .existsByWorkspaceIdAndUserId(anyLong(), anyLong());
    }

    @Test
    void getIssueActivityRejectsProjectFromAnotherWorkspace() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 1L;

        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(true);

        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId))
                .thenReturn(true);

        when(projectRepository.findByIdAndWorkspaceId(
                projectId, workspaceId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getIssueActivity(
                        workspaceId, projectId, issueId, userId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(issueRepository, never())
                .findByIdAndProjectId(anyLong(), anyLong());
    }

    @Test
    void getIssueActivityRejectsIssueFromAnotherProject() {
        Long workspaceId = 10L;
        Long projectId = 1L;
        Long issueId = 5L;
        Long userId = 1L;

        Project project = mock(Project.class);

        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(true);

        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId))
                .thenReturn(true);

        when(projectRepository.findByIdAndWorkspaceId(
                projectId, workspaceId))
                .thenReturn(Optional.of(project));

        when(issueRepository.findByIdAndProjectId(
                issueId, projectId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getIssueActivity(
                        workspaceId, projectId, issueId, userId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(activityRepository, never())
                .findAllByIssueIdOrderByCreatedAtAscIdAsc(anyLong());
    }
}
