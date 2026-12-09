package com.vyuh.workspace;

import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.project.Project;
import com.vyuh.project.service.ProjectService;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkspaceControllerTest {

    @Mock
    private WorkspaceMembershipRepository membershipRepository;

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private WorkspaceInvitationRepository invitationRepository;

    @Mock
    private WorkspaceAdminPermissionRepository permissionRepository;

    @Mock
    private ProjectService projectService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private User authenticatedUser;

    @Mock
    private WorkspaceMembership targetMembership;

    private WorkspaceController controller;

    @BeforeEach
    void setUp() {
        controller = new WorkspaceController(
                membershipRepository,
                workspaceRepository,
                userRepository,
                invitationRepository,
                permissionRepository,
                projectService,
                passwordEncoder
        );
    }

    @Test
    void adminCannotPromoteAnotherMemberToAdminEvenWithRoleChangePermission() {
        Long workspaceId = 1L;
        Long adminUserId = 10L;
        Long targetUserId = 20L;

        when(authenticatedUser.getId()).thenReturn(adminUserId);

        WorkspaceMembership adminMembership =
                new WorkspaceMembership(workspaceId, adminUserId, "ADMIN");

        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, adminUserId))
                .thenReturn(Optional.of(adminMembership));

        WorkspaceAdminPermission permissions =
                new WorkspaceAdminPermission(workspaceId);

        permissions.updatePermissions(
                false, false, false, false, true,
                false, false, false, false, false
        );

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permissions));

        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, targetUserId))
                .thenReturn(Optional.of(targetMembership));

        when(targetMembership.getRole()).thenReturn("MEMBER");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.updateWorkspaceMemberRole(
                        workspaceId,
                        targetUserId,
                        new UpdateWorkspaceMemberRoleRequest("ADMIN"),
                        authenticatedUser
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(membershipRepository, never()).save(any());
        verify(userRepository, never()).findById(targetUserId);
        verify(targetMembership, never()).changeRole("ADMIN");
    }


    @Test
    void adminCannotChangeRoleOfMemberFromAnotherWorkspace() {
        Long workspaceId = 1L;
        Long adminUserId = 10L;
        Long targetUserId = 20L;

        when(authenticatedUser.getId()).thenReturn(adminUserId);

        WorkspaceMembership adminMembership =
                new WorkspaceMembership(workspaceId, adminUserId, "ADMIN");

        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, adminUserId))
                .thenReturn(Optional.of(adminMembership));

        WorkspaceAdminPermission permissions =
                new WorkspaceAdminPermission(workspaceId);

        permissions.updatePermissions(
                false, false, false, false, true,
                false, false, false, false, false
        );

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permissions));

        // The target user is not a member of this workspace.
        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, targetUserId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.updateWorkspaceMemberRole(
                        workspaceId,
                        targetUserId,
                        new UpdateWorkspaceMemberRoleRequest("MEMBER"),
                        authenticatedUser
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(membershipRepository, never()).save(any());
        verify(userRepository, never()).findById(targetUserId);
    }

    @Test
    void regularMemberCannotAddWorkspaceMembers() {
        Long workspaceId = 1L;
        Long memberUserId = 10L;

        when(authenticatedUser.getId()).thenReturn(memberUserId);

        WorkspaceMembership memberMembership =
                new WorkspaceMembership(workspaceId, memberUserId, "MEMBER");

        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, memberUserId))
                .thenReturn(Optional.of(memberMembership));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.addWorkspaceMember(
                        workspaceId,
                        new AddWorkspaceMemberRequest("newuser@example.com"),
                        authenticatedUser
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(userRepository, never()).findByEmail(anyString());
        verify(membershipRepository, never()).save(any());
        verify(permissionRepository, never()).findByWorkspaceId(workspaceId);
    }

    @Test
    void ownerCanCreateAndAddTeamMemberAccount() {
        Long workspaceId = 1L;
        Long ownerId = 10L;
        String email = "newuser@example.com";
        String rawPassword = "temporary123";

        when(authenticatedUser.getId()).thenReturn(ownerId);
        when(membershipRepository.findByWorkspaceIdAndUserId(workspaceId, ownerId))
                .thenReturn(Optional.of(new WorkspaceMembership(
                        workspaceId, ownerId, "OWNER")));
        when(userRepository.existsByEmail(email)).thenReturn(false);
        when(passwordEncoder.encode(rawPassword)).thenReturn("hashed-password");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(membershipRepository.save(any(WorkspaceMembership.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        WorkspaceMemberResponse response = controller.createWorkspaceMemberAccount(
                workspaceId,
                new CreateWorkspaceMemberRequest(
                        "New User", email, rawPassword),
                authenticatedUser);

        assertEquals("New User", response.fullName());
        assertEquals(email, response.email());
        assertEquals("MEMBER", response.role());
        verify(userRepository).saveAndFlush(argThat(account ->
                account.getEmail().equals(email)
                        && account.getPasswordHash().equals("hashed-password")));
        verify(membershipRepository).save(argThat(membership ->
                membership.getWorkspaceId().equals(workspaceId)
                        && "MEMBER".equals(membership.getRole())));
    }

    @Test
    void regularMemberCannotRemoveWorkspaceMembers() {
        Long workspaceId = 1L;
        Long memberUserId = 10L;
        Long targetUserId = 20L;

        when(authenticatedUser.getId()).thenReturn(memberUserId);

        WorkspaceMembership memberMembership =
                new WorkspaceMembership(workspaceId, memberUserId, "MEMBER");

        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, memberUserId))
                .thenReturn(Optional.of(memberMembership));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.removeWorkspaceMember(
                        workspaceId,
                        targetUserId,
                        authenticatedUser
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(membershipRepository, never())
                .deleteByWorkspaceIdAndUserId(workspaceId, targetUserId);

        verify(permissionRepository, never()).findByWorkspaceId(workspaceId);
    }


    @Test
    void nonMemberCannotViewWorkspaceMembers() {
        Long workspaceId = 1L;
        Long nonMemberUserId = 30L;

        when(authenticatedUser.getId()).thenReturn(nonMemberUserId);

        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, nonMemberUserId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.getWorkspaceMembers(
                        workspaceId,
                        authenticatedUser
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(membershipRepository, never())
                .findAllByWorkspaceId(workspaceId);

        verify(userRepository, never()).findById(any());
    }


    @Test
    void ownerDeletesWorkspaceAfterDeletingAllProjects() {
        Long workspaceId = 1L;
        Long ownerUserId = 10L;
        Long projectId = 5L;

        when(authenticatedUser.getId()).thenReturn(ownerUserId);

        WorkspaceMembership ownerMembership =
                new WorkspaceMembership(workspaceId, ownerUserId, "OWNER");

        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, ownerUserId))
                .thenReturn(Optional.of(ownerMembership));

        // The owner must have another workspace.
        when(membershipRepository.findAllByUserId(ownerUserId))
                .thenReturn(List.of(
                        ownerMembership,
                        mock(WorkspaceMembership.class)
                ));

        Workspace workspace = mock(Workspace.class);
        when(workspaceRepository.findById(workspaceId))
                .thenReturn(Optional.of(workspace));

        Project project = mock(Project.class);
        when(project.getId()).thenReturn(projectId);

        when(projectService.listProjects(workspaceId, ownerUserId))
                .thenReturn(List.of(project));

        controller.deleteWorkspace(workspaceId, authenticatedUser);

        // Verify the deletion order.
        InOrder inOrder = inOrder(
                projectService,
                invitationRepository,
                membershipRepository,
                workspaceRepository
        );

        inOrder.verify(projectService).listProjects(workspaceId, ownerUserId);
        inOrder.verify(projectService).deleteProject(
                workspaceId, projectId, ownerUserId
        );
        inOrder.verify(invitationRepository).deleteAllByWorkspaceId(workspaceId);
        inOrder.verify(membershipRepository).deleteAllByWorkspaceId(workspaceId);
        inOrder.verify(workspaceRepository).delete(workspace);
    }

    @Test
    void adminCannotDeleteWorkspace() {
        Long workspaceId = 1L;
        Long adminUserId = 9L;

        when(authenticatedUser.getId()).thenReturn(adminUserId);

        WorkspaceMembership adminMembership =
                new WorkspaceMembership(workspaceId, adminUserId, "ADMIN");

        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, adminUserId))
                .thenReturn(Optional.of(adminMembership));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.deleteWorkspace(workspaceId, authenticatedUser)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(membershipRepository, never()).findAllByUserId(adminUserId);
        verify(workspaceRepository, never()).findById(workspaceId);
        verify(invitationRepository, never()).deleteAllByWorkspaceId(workspaceId);
        verify(membershipRepository, never()).deleteAllByWorkspaceId(workspaceId);
        verify(workspaceRepository, never()).delete(any());
    }


    @Test
    void nonMemberCannotViewWorkspaceDetails() {
        Long workspaceId = 1L;
        Long nonMemberUserId = 30L;

        when(authenticatedUser.getId()).thenReturn(nonMemberUserId);

        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, nonMemberUserId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.getWorkspace(workspaceId, authenticatedUser)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(workspaceRepository, never()).findById(workspaceId);
    }
}
