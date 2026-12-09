package com.vyuh.platformadmin;

import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.Workspace;
import com.vyuh.workspace.WorkspaceAdminPermission;
import com.vyuh.workspace.WorkspaceAdminPermissionRepository;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspacePlanTier;
import com.vyuh.workspace.WorkspaceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlatformAdminControllerTest {

    @Mock
    private PlatformModuleRepository moduleRepository;

    @Mock
    private PlatformSettingsService settingsService;

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMembershipRepository membershipRepository;

    @Mock
    private WorkspaceAdminPermissionRepository permissionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private PlatformAdminAccountRepository adminAccountRepository;

    @Test
    void createsOrganizationAndInitialOwnerAccount() {
        PlatformAdminController controller = new PlatformAdminController(
                moduleRepository,
                settingsService,
                workspaceRepository,
                membershipRepository,
                permissionRepository,
                userRepository,
                passwordEncoder,
                adminAccountRepository,
                "root@example.com");
        PlatformAdminController.CreateWorkspaceRequest request =
                new PlatformAdminController.CreateWorkspaceRequest(
                        " Acme ",
                        " Admin User ",
                        " ADMIN@EXAMPLE.COM ",
                        "temporary-pass-123",
                        WorkspacePlanTier.PAID);

        Workspace savedWorkspace = org.mockito.Mockito.mock(Workspace.class);
        when(savedWorkspace.getId()).thenReturn(7L);
        when(savedWorkspace.getName()).thenReturn("Acme");
        when(savedWorkspace.getSubscriptionTier()).thenReturn(WorkspacePlanTier.PAID);
        when(savedWorkspace.getCreatedAt()).thenReturn(Instant.parse("2025-01-01T00:00:00Z"));
        when(workspaceRepository.saveAndFlush(any(Workspace.class)))
                .thenReturn(savedWorkspace);
        when(workspaceRepository.findById(7L))
                .thenReturn(Optional.of(savedWorkspace));
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);
        when(passwordEncoder.encode("temporary-pass-123"))
                .thenReturn("encoded-password");

        User admin = org.mockito.Mockito.mock(User.class);
        when(admin.getId()).thenReturn(12L);
        when(admin.getEmail()).thenReturn("admin@example.com");
        when(userRepository.saveAndFlush(any(User.class))).thenReturn(admin);

        PlatformAdminController.CreateWorkspaceResponse response =
                controller.createWorkspace(request);

        assertEquals(7L, response.workspaceId());
        assertEquals("Acme", response.workspaceName());
        assertEquals(WorkspacePlanTier.PAID, response.subscriptionTier());
        assertEquals("admin@example.com", response.adminEmail());
        verify(membershipRepository).save(any(WorkspaceMembership.class));
        verify(permissionRepository).save(any(WorkspaceAdminPermission.class));
    }

    @Test
    void rejectsAnAlreadyRegisteredOrganizationAdminEmail() {
        PlatformAdminController controller = new PlatformAdminController(
                moduleRepository,
                settingsService,
                workspaceRepository,
                membershipRepository,
                permissionRepository,
                userRepository,
                passwordEncoder,
                adminAccountRepository,
                "root@example.com");
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.createWorkspace(
                        new PlatformAdminController.CreateWorkspaceRequest(
                                "Acme",
                                "Admin User",
                                "ADMIN@example.com",
                                "temporary-pass-123",
                                WorkspacePlanTier.FREE)));

        assertEquals(409, exception.getStatusCode().value());
    }

    @Test
    void primaryAdminCanCreateASecondaryAdmin() {
        PlatformAdminController controller = new PlatformAdminController(
                moduleRepository,
                settingsService,
                workspaceRepository,
                membershipRepository,
                permissionRepository,
                userRepository,
                passwordEncoder,
                adminAccountRepository,
                "root@example.com");
        when(adminAccountRepository.existsByEmail("second@example.com"))
                .thenReturn(false);
        when(passwordEncoder.encode("strong-password-123"))
                .thenReturn("encoded-admin-password");

        PlatformAdminAccount account =
                org.mockito.Mockito.mock(PlatformAdminAccount.class);
        when(account.getId()).thenReturn(5L);
        when(account.getEmail()).thenReturn("second@example.com");
        when(account.getCreatedByEmail()).thenReturn("root@example.com");
        when(adminAccountRepository.saveAndFlush(
                any(PlatformAdminAccount.class))).thenReturn(account);
        when(adminAccountRepository.findById(5L))
                .thenReturn(Optional.of(account));

        PlatformAdminController.PlatformAdminSummary result =
                controller.createPlatformAdmin(
                        new PlatformAdminController.CreatePlatformAdminRequest(
                                "SECOND@example.com",
                                "strong-password-123"),
                        "root@example.com");

        assertEquals("second@example.com", result.email());
        assertEquals("PLATFORM_ADMIN", result.role());
        assertEquals("root@example.com", result.createdByEmail());
    }

    @Test
    void secondaryAdminCannotManagePlatformAdminAccounts() {
        PlatformAdminController controller = new PlatformAdminController(
                moduleRepository,
                settingsService,
                workspaceRepository,
                membershipRepository,
                permissionRepository,
                userRepository,
                passwordEncoder,
                adminAccountRepository,
                "root@example.com");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.platformAdmins("second@example.com"));

        assertEquals(403, exception.getStatusCode().value());
        assertThrows(
                ResponseStatusException.class,
                () -> controller.deletePlatformAdmin(5L, "second@example.com"));
        verify(adminAccountRepository, never()).delete(any(PlatformAdminAccount.class));
    }

    @Test
    void primaryAdminCanDeleteSecondaryAdmin() {
        PlatformAdminController controller = new PlatformAdminController(
                moduleRepository,
                settingsService,
                workspaceRepository,
                membershipRepository,
                permissionRepository,
                userRepository,
                passwordEncoder,
                adminAccountRepository,
                "root@example.com");
        PlatformAdminAccount account =
                org.mockito.Mockito.mock(PlatformAdminAccount.class);
        when(adminAccountRepository.findById(5L))
                .thenReturn(Optional.of(account));

        controller.deletePlatformAdmin(5L, "root@example.com");

        verify(adminAccountRepository).delete(eq(account));
    }
}
