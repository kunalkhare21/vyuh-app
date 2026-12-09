package com.vyuh.issue.worklog;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IssueWorklogServiceTest {

    @Mock
    private IssueWorklogRepository worklogRepository;

    @Mock
    private IssueRepository issueRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMembershipRepository membershipRepository;

    @InjectMocks
    private IssueWorklogService issueWorklogService;

    @Test
    void createWorklogSavesValidEntry() {
        long workspaceId = 1L;
        long projectId = 2L;
        long issueId = 10L;
        long userId = 7L;

        Project project = new Project(workspaceId, "Alpha", "ALPHA", "Test", userId);
        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)).thenReturn(true);
        when(projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)).thenReturn(Optional.of(project));
        when(issueRepository.findByIdAndProjectId(issueId, projectId)).thenReturn(Optional.of(mock(Issue.class)));
        when(worklogRepository.save(any(IssueWorklog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        IssueWorklogResponse result = issueWorklogService.createWorklog(
                workspaceId,
                projectId,
                issueId,
                userId,
                new IssueWorklogRequest(90, "Implementation done")
        );

        assertEquals(90, result.minutesSpent());
        assertEquals("Implementation done", result.comment());
        verify(worklogRepository).save(any(IssueWorklog.class));
    }

    @Test
    void updateWorklogRejectsNonOwnerPermissions() {
        long workspaceId = 1L;
        long projectId = 2L;
        long issueId = 10L;
        long userId = 7L;
        long worklogId = 99L;

        Project project = new Project(workspaceId, "Alpha", "ALPHA", "Test", userId);
        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)).thenReturn(true);
        when(projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)).thenReturn(Optional.of(project));
        when(issueRepository.findByIdAndProjectId(issueId, projectId)).thenReturn(Optional.of(mock(Issue.class)));

        IssueWorklog worklog = new IssueWorklog(projectId, issueId, 42L, 30, "Original");
        when(worklogRepository.findByIdAndIssueId(worklogId, issueId)).thenReturn(Optional.of(worklog));

        WorkspaceMembership member = mock(WorkspaceMembership.class);
        when(member.getRole()).thenReturn("MEMBER");
        when(membershipRepository.findByWorkspaceIdAndUserId(workspaceId, userId)).thenReturn(Optional.of(member));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> issueWorklogService.updateWorklog(
                        workspaceId,
                        projectId,
                        issueId,
                        worklogId,
                        userId,
                        new IssueWorklogRequest(45, "Updated")
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    @Test
    void createWorklogRejectsInvalidMinutes() {
        long workspaceId = 1L;
        long projectId = 2L;
        long issueId = 10L;
        long userId = 7L;

        Project project = new Project(workspaceId, "Alpha", "ALPHA", "Test", userId);
        when(workspaceRepository.existsById(workspaceId)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)).thenReturn(true);
        when(projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)).thenReturn(Optional.of(project));
        when(issueRepository.findByIdAndProjectId(issueId, projectId)).thenReturn(Optional.of(mock(Issue.class)));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> issueWorklogService.createWorklog(
                        workspaceId,
                        projectId,
                        issueId,
                        userId,
                        new IssueWorklogRequest(0, "invalid")
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }
}
