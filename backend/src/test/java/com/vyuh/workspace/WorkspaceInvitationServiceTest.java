
package com.vyuh.workspace;

import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class WorkspaceInvitationServiceTest {

    @Mock
    private WorkspaceInvitationRepository invitationRepository;

    @Mock
    private WorkspaceMembershipRepository membershipRepository;

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private WorkspaceInvitationExpiryService expiryService;

    @Mock
    private WorkspaceAdminPermissionRepository permissionRepository;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private WorkspaceInvitationService invitationService;

    private final Long workspaceId = 10L;
    private final Long ownerId = 1L;
    private final Long adminId = 2L;
    private final Long inviteeId = 3L;
    private final Long otherUserId = 4L;

    private User invitee;

   @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                invitationService,
                "entityManager",
                entityManager
        );

        invitee = mock(User.class);
    }

    @Test
    void ownerCanInviteAdministrator() {
        mockInvitePrerequisites(ownerId, "OWNER");

        when(invitationRepository.saveAndFlush(any(WorkspaceInvitation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        WorkspaceInvitation result = invitationService.invite(
                workspaceId,
                ownerId,
                "member@example.com",
                "ADMIN"
        );

        assertEquals("ADMIN", result.getRole());
        assertEquals(ownerId, result.getInviterUserId());
        assertEquals(inviteeId, result.getInviteeUserId());
        assertEquals("PENDING", result.getStatus());

        verify(invitationRepository).saveAndFlush(any(WorkspaceInvitation.class));
        verify(entityManager).refresh(result);
    }

    @Test
    void adminWithPermissionCanInviteRegularMember() {
        mockInvitePrerequisites(adminId, "ADMIN");

        WorkspaceAdminPermission permissions =
                mock(WorkspaceAdminPermission.class);

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permissions));
        when(permissions.canSendInvitations()).thenReturn(true);

        when(invitationRepository.saveAndFlush(any(WorkspaceInvitation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        WorkspaceInvitation result = invitationService.invite(
                workspaceId,
                adminId,
                "member@example.com",
                "MEMBER"
        );

        assertEquals("MEMBER", result.getRole());
        assertEquals(adminId, result.getInviterUserId());

        verify(invitationRepository).saveAndFlush(any(WorkspaceInvitation.class));
    }

    @Test
    void adminCannotInviteAnotherAdministrator() {
        mockInvitePrerequisites(adminId, "ADMIN");

        WorkspaceAdminPermission permissions =
                mock(WorkspaceAdminPermission.class);

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permissions));
        when(permissions.canSendInvitations()).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> invitationService.invite(
                        workspaceId,
                        adminId,
                        "member@example.com",
                        "ADMIN"
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(invitationRepository, never())
                .saveAndFlush(any(WorkspaceInvitation.class));
    }

    @Test
    void adminWithoutInvitationPermissionIsForbidden() {
        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, adminId))
                .thenReturn(Optional.of(
                        new WorkspaceMembership(workspaceId, adminId, "ADMIN")
                ));

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> invitationService.invite(
                        workspaceId,
                        adminId,
                        "member@example.com",
                        "MEMBER"
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(userRepository, never()).findByEmail(anyString());
        verify(invitationRepository, never())
                .saveAndFlush(any(WorkspaceInvitation.class));
    }

    @Test
    void regularMemberCannotSendInvitations() {
        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, inviteeId))
                .thenReturn(Optional.of(
                        new WorkspaceMembership(workspaceId, inviteeId, "MEMBER")
                ));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> invitationService.invite(
                        workspaceId,
                        inviteeId,
                        "other@example.com",
                        "MEMBER"
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(userRepository, never()).findByEmail(anyString());
        verify(invitationRepository, never())
                .saveAndFlush(any(WorkspaceInvitation.class));
    }

    @Test
    void userCannotAcceptAnotherUsersInvitation() {
        WorkspaceInvitation invitation = new WorkspaceInvitation(
                workspaceId,
                ownerId,
                inviteeId,
                "MEMBER",
                Instant.now().plusSeconds(3600)
        );

        when(invitationRepository.findById(100L))
                .thenReturn(Optional.of(invitation));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> invitationService.accept(100L, otherUserId)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(membershipRepository, never()).saveAndFlush(
                any(WorkspaceMembership.class)
        );
        verify(invitationRepository, never()).save(invitation);
    }

    @Test
    void userCannotDeclineAnotherUsersInvitation() {
        WorkspaceInvitation invitation = new WorkspaceInvitation(
                workspaceId,
                ownerId,
                inviteeId,
                "MEMBER",
                Instant.now().plusSeconds(3600)
        );

        when(invitationRepository.findById(101L))
                .thenReturn(Optional.of(invitation));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> invitationService.decline(101L, otherUserId)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(invitationRepository, never()).save(invitation);
    }

    @Test
    void duplicatePendingInvitationIsRejected() {
        mockInvitePrerequisites(ownerId, "OWNER");

        WorkspaceInvitation existingInvitation = new WorkspaceInvitation(
                workspaceId,
                ownerId,
                inviteeId,
                "MEMBER",
                Instant.now().plusSeconds(3600)
        );

        when(invitationRepository.findAllByWorkspaceIdOrderByCreatedAtDesc(
                workspaceId))
                .thenReturn(List.of(existingInvitation));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> invitationService.invite(
                        workspaceId,
                        ownerId,
                        "member@example.com",
                        "MEMBER"
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(invitationRepository, never())
                .saveAndFlush(any(WorkspaceInvitation.class));
    }

    private void mockInvitePrerequisites(Long inviterId, String role) {
        lenient().when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, inviterId))
                .thenReturn(Optional.of(
                        new WorkspaceMembership(workspaceId, inviterId, role)
                ));

        lenient().when(workspaceRepository.existsById(workspaceId))
                .thenReturn(true);

        lenient().when(userRepository.findByEmail("member@example.com"))
                .thenReturn(Optional.of(invitee));

        lenient().when(membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, inviteeId))
                .thenReturn(false);

        lenient().when(invitationRepository
                .findAllByWorkspaceIdOrderByCreatedAtDesc(workspaceId))
                .thenReturn(List.of());

        lenient().when(invitee.getId()).thenReturn(inviteeId);
        lenient().when(invitee.getEmail()).thenReturn("member@example.com");
    }
}
