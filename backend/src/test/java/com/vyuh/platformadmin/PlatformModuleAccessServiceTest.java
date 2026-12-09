package com.vyuh.platformadmin;

import com.vyuh.workspace.Workspace;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspacePlanTier;
import com.vyuh.workspace.WorkspaceRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlatformModuleAccessServiceTest {

    @Mock
    private PlatformModuleRepository moduleRepository;

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMembershipRepository membershipRepository;

    @InjectMocks
    private PlatformModuleAccessService accessService;

    @Test
    void appliesFreeAndPaidModuleEntitlementsToWorkspaceTier() {
        Workspace workspace = new Workspace("Test workspace");
        PlatformModule module = new PlatformModule(
                "calendar",
                "Calendar",
                "Collaboration",
                "Calendar access",
                true,
                false,
                true,
                10);
        when(membershipRepository.existsByWorkspaceIdAndUserId(7L, 3L))
                .thenReturn(true);
        when(workspaceRepository.findById(7L))
                .thenReturn(Optional.of(workspace));
        when(moduleRepository.findById("calendar"))
                .thenReturn(Optional.of(module));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> accessService.requireAccess("calendar", 7L, 3L));
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        workspace.changeSubscriptionTier(WorkspacePlanTier.PAID);
        assertDoesNotThrow(
                () -> accessService.requireAccess("calendar", 7L, 3L));
    }
}
