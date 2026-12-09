
package com.vyuh.issue.comment;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.issue.activity.IssueActivityService;
import com.vyuh.issue.attachment.IssueAttachmentService;
import com.vyuh.issue.comment.dto.CommentResponse;
import com.vyuh.issue.comment.dto.CreateCommentRequest;
import com.vyuh.notification.NotificationService;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;

import jakarta.persistence.EntityManager;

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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IssueCommentServiceTest {

    @Mock
    private IssueCommentRepository commentRepository;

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

    @Mock
    private IssueActivityService activityService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private IssueAttachmentService attachmentService;

    @Mock
    private EntityManager entityManager;

    private IssueCommentService service;

    private Issue parentIssue;

    private final Long workspaceId = 10L;
    private final Long projectId = 1L;
    private final Long issueId = 5L;
    private final Long userId = 1L;

    @BeforeEach
    void setUp() {
        service = new IssueCommentService(
                commentRepository,
                issueRepository,
                projectRepository,
                workspaceRepository,
                membershipRepository,
                userRepository,
                activityService,
                notificationService,
                attachmentService,
                entityManager
        );
    }

    private void mockValidIssueAccess() {
        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(true);

        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId))
                .thenReturn(true);

        when(projectRepository.findByIdAndWorkspaceId(
                projectId, workspaceId))
                .thenReturn(Optional.of(mock(Project.class)));

        parentIssue = mock(Issue.class);

        when(issueRepository.findByIdAndProjectId(
                issueId, projectId))
                .thenReturn(Optional.of(parentIssue));
    }

    @Test
    void createCommentSuccessfully() {
        mockValidIssueAccess();

        CreateCommentRequest request =
                new CreateCommentRequest("  This is a test comment.  ");

        IssueComment comment = new IssueComment(
                issueId, userId, "This is a test comment."
        );

        ReflectionTestUtils.setField(comment, "id", 101L);

        when(commentRepository.saveAndFlush(any(IssueComment.class)))
                .thenReturn(comment);

        User author = mock(User.class);
        when(author.getFullName()).thenReturn("Kunal Khare");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(author));

        CommentResponse response = service.createComment(
                workspaceId,
                projectId,
                issueId,
                userId,
                request
        );

        assertEquals(101L, response.id());
        assertEquals(issueId, response.issueId());
        assertEquals(userId, response.userId());
        assertEquals("Kunal Khare", response.authorName());
        assertEquals("This is a test comment.", response.content());

        verify(entityManager).refresh(comment);
        verify(issueRepository).touchUpdatedAt(issueId);
        verify(entityManager).refresh(parentIssue);

        verify(activityService).recordActivity(
                issueId,
                userId,
                "COMMENT_ADDED",
                null,
                null,
                "Comment #101"
        );
        verify(notificationService).notifyMentionedUsers(
                workspaceId,
                projectId,
                issueId,
                userId,
                "This is a test comment.",
                List.of());
        verify(notificationService).notifyComment(
                workspaceId, projectId, issueId, userId);
    }

    @Test
    void getCommentsSuccessfully() {
        mockValidIssueAccess();

        IssueComment comment = new IssueComment(
                issueId, userId, "Existing comment"
        );

        ReflectionTestUtils.setField(comment, "id", 101L);

        User author = mock(User.class);
        when(author.getFullName()).thenReturn("Kunal Khare");

        when(commentRepository.findAllByIssueIdOrderByCreatedAtAsc(issueId))
                .thenReturn(List.of(comment));

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(author));

        List<CommentResponse> responses = service.getComments(
                workspaceId, projectId, issueId, userId
        );

        assertEquals(1, responses.size());
        assertEquals("Existing comment", responses.get(0).content());
        assertEquals("Kunal Khare", responses.get(0).authorName());

        verify(issueRepository, never()).touchUpdatedAt(anyLong());
    }

    @Test
    void updateOwnCommentSuccessfully() {
        mockValidIssueAccess();

        IssueComment comment = new IssueComment(
                issueId, userId, "Old comment"
        );

        ReflectionTestUtils.setField(comment, "id", 101L);

        when(commentRepository.findByIdAndIssueId(101L, issueId))
                .thenReturn(Optional.of(comment));

        when(commentRepository.saveAndFlush(comment))
                .thenReturn(comment);

        User author = mock(User.class);
        when(author.getFullName()).thenReturn("Kunal Khare");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(author));

        CommentResponse response = service.updateComment(
                workspaceId,
                projectId,
                issueId,
                101L,
                userId,
                new CreateCommentRequest("Updated comment")
        );

        assertEquals("Updated comment", response.content());

        verify(entityManager).refresh(comment);
        verify(issueRepository).touchUpdatedAt(issueId);
        verify(entityManager).refresh(parentIssue);

        verify(activityService).recordActivity(
                issueId,
                userId,
                "COMMENT_UPDATED",
                "comment",
                "Old comment",
                "Updated comment"
        );
        verify(notificationService).notifyMentionedUsers(
                workspaceId,
                projectId,
                issueId,
                userId,
                "Updated comment",
                List.of());
    }

    @Test
    void deleteOwnCommentSuccessfully() {
        mockValidIssueAccess();

        IssueComment comment = new IssueComment(
                issueId, userId, "Comment to delete"
        );

        ReflectionTestUtils.setField(comment, "id", 101L);

        when(commentRepository.findByIdAndIssueId(101L, issueId))
                .thenReturn(Optional.of(comment));

        service.deleteComment(
                workspaceId,
                projectId,
                issueId,
                101L,
                userId
        );

        verify(commentRepository).delete(comment);
        verify(commentRepository).flush();
        verify(attachmentService).deleteCommentAttachments(
                workspaceId, projectId, issueId, 101L, userId);

        verify(issueRepository).touchUpdatedAt(issueId);
        verify(entityManager).refresh(parentIssue);

        verify(activityService).recordActivity(
                issueId,
                userId,
                "COMMENT_DELETED",
                null,
                "Comment #101",
                null
        );
    }

    @Test
    void anotherUserCannotUpdateComment() {
        mockValidIssueAccess();

        IssueComment comment = new IssueComment(
                issueId, 2L, "Another user's comment"
        );

        ReflectionTestUtils.setField(comment, "id", 101L);

        when(commentRepository.findByIdAndIssueId(101L, issueId))
                .thenReturn(Optional.of(comment));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateComment(
                        workspaceId,
                        projectId,
                        issueId,
                        101L,
                        userId,
                        new CreateCommentRequest("Unauthorized update")
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(commentRepository, never()).saveAndFlush(any());
        verify(issueRepository, never()).touchUpdatedAt(anyLong());

        verify(activityService, never()).recordActivity(
                anyLong(), anyLong(), anyString(),
                nullable(String.class), nullable(String.class),
                nullable(String.class)
        );
    }

    @Test
        void cannotUpdateCommentBelongingToAnotherIssue() {
        mockValidIssueAccess();

        Long otherCommentId = 999L;

        when(commentRepository.findByIdAndIssueId(otherCommentId, issueId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateComment(
                        workspaceId,
                        projectId,
                        issueId,
                        otherCommentId,
                        userId,
                        new CreateCommentRequest("Updated content")
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(commentRepository, never()).saveAndFlush(any());

        verify(activityService, never()).recordActivity(
                anyLong(), anyLong(), anyString(),
                nullable(String.class), nullable(String.class),
                nullable(String.class)
        );
        }
    @Test
        void cannotViewCommentsWhenProjectBelongsToAnotherWorkspace() {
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
                () -> service.getComments(
                        workspaceId, projectId, issueId, userId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(commentRepository, never())
                .findAllByIssueIdOrderByCreatedAtAsc(anyLong());
        }
    @Test
    void nonMemberCannotViewComments() {
        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(true);

        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getComments(
                        workspaceId, projectId, issueId, userId
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(commentRepository, never())
                .findAllByIssueIdOrderByCreatedAtAsc(anyLong());
    }
    @Test
        void cannotViewCommentsWhenIssueBelongsToAnotherProject() {
        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(true);

        when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId))
                .thenReturn(true);

        when(projectRepository.findByIdAndWorkspaceId(
                projectId, workspaceId))
                .thenReturn(Optional.of(mock(Project.class)));

        when(issueRepository.findByIdAndProjectId(issueId, projectId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getComments(
                        workspaceId, projectId, issueId, userId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(commentRepository, never())
                .findAllByIssueIdOrderByCreatedAtAsc(anyLong());
        }
    @Test
    void createCommentRejectsBlankContent() {
        mockValidIssueAccess();

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createComment(
                        workspaceId,
                        projectId,
                        issueId,
                        userId,
                        new CreateCommentRequest("   ")
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(commentRepository, never()).saveAndFlush(any());
        verify(issueRepository, never()).touchUpdatedAt(anyLong());
    }
}
