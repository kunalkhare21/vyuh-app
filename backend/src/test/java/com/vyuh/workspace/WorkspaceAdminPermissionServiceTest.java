package com.vyuh.workspace;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkspaceAdminPermissionServiceTest {

    @Mock
    private WorkspaceAdminPermissionRepository permissionRepository;

    @Mock
    private WorkspaceMembershipRepository membershipRepository;

    @Mock
    private WorkspaceRepository workspaceRepository;

    private WorkspaceAdminPermissionService service;

    @BeforeEach
    void setUp() {
        service = new WorkspaceAdminPermissionService(
                permissionRepository,
                membershipRepository,
                workspaceRepository
        );
    }

    @Test
    void adminWithoutPermissionIsForbidden() {
        Long workspaceId = 1L;
        Long userId = 4L;

        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(true);
        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, userId))
                .thenReturn(Optional.of(
                        new WorkspaceMembership(workspaceId, userId, "ADMIN")
                ));

        WorkspaceAdminPermission permissions =
                new WorkspaceAdminPermission(workspaceId);

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permissions));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getPermissions(workspaceId, userId)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    @Test
    void adminWithPermissionCanReadPermissions() {
        Long workspaceId = 1L;
        Long userId = 4L;

        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(true);
        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, userId))
                .thenReturn(Optional.of(
                        new WorkspaceMembership(workspaceId, userId, "ADMIN")
                ));

        WorkspaceAdminPermission permissions =
                new WorkspaceAdminPermission(workspaceId);

        permissions.updatePermissions(
                false, false, false, false, false, true,
                false, false, false, false
        );

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permissions));

        WorkspaceAdminPermissionResponse response =
                service.getPermissions(workspaceId, userId);

        assertEquals(workspaceId, response.workspaceId());
        verify(permissionRepository, never()).save(any());
    }

    @Test
    void ownerCanReadPermissionsEvenWhenManagementPermissionIsFalse() {
        Long workspaceId = 1L;
        Long userId = 1L;

        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(true);
        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, userId))
                .thenReturn(Optional.of(
                        new WorkspaceMembership(workspaceId, userId, "OWNER")
                ));

        WorkspaceAdminPermission permissions =
                new WorkspaceAdminPermission(workspaceId);

        when(permissionRepository.findByWorkspaceId(workspaceId))
                .thenReturn(Optional.of(permissions));

        WorkspaceAdminPermissionResponse response =
                service.getPermissions(workspaceId, userId);

        assertEquals(workspaceId, response.workspaceId());
        verify(permissionRepository, never()).save(any());
    }

    @Test
    void nonMemberCannotReadPermissions() {
        Long workspaceId = 1L;
        Long userId = 99L;

        when(workspaceRepository.existsById(workspaceId))
                .thenReturn(true);
        when(membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, userId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getPermissions(workspaceId, userId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(permissionRepository, never()).save(any());
    }
}