package com.vyuh.notification;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.issue.watcher.IssueWatcherRepository;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    private static final Long WORKSPACE_ID = 10L;
    private static final Long PROJECT_ID = 20L;
    private static final Long ISSUE_ID = 30L;
    private static final Long ACTOR_ID = 40L;
    private static final Long TARGET_ID = 50L;

    @Mock private NotificationRepository notificationRepository;
    @Mock private NotificationPreferenceRepository preferenceRepository;
    @Mock private WorkspaceMembershipRepository membershipRepository;
    @Mock private UserRepository userRepository;
    @Mock private IssueRepository issueRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private IssueWatcherRepository watcherRepository;
    @Mock private NotificationEmailSender emailSender;

    private NotificationService service;
    private Issue issue;

    @BeforeEach
    void setUp() {
        service = new NotificationService(
                notificationRepository,
                preferenceRepository,
                membershipRepository,
                userRepository,
                issueRepository,
                projectRepository,
                watcherRepository,
                emailSender);
        issue = new Issue(
                PROJECT_ID, 7L, "Test issue", null, "TASK", "OPEN",
                "MEDIUM", ACTOR_ID, null);
        ReflectionTestUtils.setField(issue, "id", ISSUE_ID);
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                WORKSPACE_ID, ACTOR_ID)).thenReturn(true);
        lenient().when(projectRepository.findByIdAndWorkspaceId(PROJECT_ID, WORKSPACE_ID))
                .thenReturn(Optional.of(new Project(
                        WORKSPACE_ID, "Test project", "TEST", null, ACTOR_ID)));
        lenient().when(issueRepository.findByIdAndProjectId(ISSUE_ID, PROJECT_ID))
                .thenReturn(Optional.of(issue));
    }

    @Test
    void selectedMentionCreatesNotificationForWorkspaceMember() {
        when(membershipRepository.findAllByWorkspaceId(WORKSPACE_ID))
                .thenReturn(List.of(
                        new WorkspaceMembership(WORKSPACE_ID, ACTOR_ID, "MEMBER"),
                        new WorkspaceMembership(WORKSPACE_ID, TARGET_ID, "MEMBER")));
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                WORKSPACE_ID, TARGET_ID)).thenReturn(true);
        when(preferenceRepository.findByWorkspaceIdAndUserId(
                WORKSPACE_ID, TARGET_ID)).thenReturn(Optional.empty());
        when(notificationRepository.saveAndFlush(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.notifyMentionedUsers(
                WORKSPACE_ID, PROJECT_ID, ISSUE_ID, ACTOR_ID,
                "Please review this", List.of(TARGET_ID));

        ArgumentCaptor<Notification> notification =
                ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).saveAndFlush(notification.capture());
        assertEquals(TARGET_ID, notification.getValue().getUserId());
        assertEquals("MENTION", notification.getValue().getNotificationType());
        assertEquals(ISSUE_ID, notification.getValue().getIssueId());
    }

    @Test
    void selectedMentionOutsideWorkspaceIsRejected() {
        when(membershipRepository.findAllByWorkspaceId(WORKSPACE_ID))
                .thenReturn(List.of(
                        new WorkspaceMembership(WORKSPACE_ID, ACTOR_ID, "MEMBER")));

        assertThrows(ResponseStatusException.class, () ->
                service.notifyMentionedUsers(
                        WORKSPACE_ID, PROJECT_ID, ISSUE_ID, ACTOR_ID,
                        "Please review this", List.of(TARGET_ID)));

        verifyNoInteractions(notificationRepository);
    }

    @Test
    void readAndUnreadActionsUpdateOwnedNotificationState() {
        Notification notification = new Notification(
                WORKSPACE_ID, ACTOR_ID, ISSUE_ID, TARGET_ID,
                "COMMENT", "New comment", "A comment was added");
        ReflectionTestUtils.setField(notification, "id", 60L);
        when(notificationRepository.findByIdAndUserId(60L, ACTOR_ID))
                .thenReturn(Optional.of(notification));

        service.markNotificationRead(WORKSPACE_ID, 60L, ACTOR_ID);
        assertTrue(notification.isRead());
        assertNotNull(notification.getReadAt());

        service.markNotificationUnread(WORKSPACE_ID, 60L, ACTOR_ID);
        assertFalse(notification.isRead());
        assertNull(notification.getReadAt());
        verify(notificationRepository, times(2)).save(notification);
    }

    @Test
    void notificationPreferencesArePersistedForWorkspaceMember() {
        when(preferenceRepository.findByWorkspaceIdAndUserId(
                WORKSPACE_ID, ACTOR_ID)).thenReturn(Optional.empty());
        when(preferenceRepository.save(any(NotificationPreference.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(emailSender.isDeliveryAvailable()).thenReturn(false);

        NotificationPreferencesResponse response = service.updatePreferences(
                WORKSPACE_ID,
                ACTOR_ID,
                new NotificationPreferencesRequest(
                        false, true, true, false, true, false));

        assertFalse(response.mentionsEnabled());
        assertFalse(response.issueUpdatesEnabled());
        assertFalse(response.emailEnabled());
        assertFalse(response.emailDeliveryAvailable());
        verify(preferenceRepository).save(any(NotificationPreference.class));
    }
}
