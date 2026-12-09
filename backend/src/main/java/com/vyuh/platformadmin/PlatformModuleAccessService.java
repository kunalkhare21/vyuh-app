package com.vyuh.platformadmin;

import com.vyuh.workspace.Workspace;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspacePlanTier;
import com.vyuh.workspace.WorkspaceRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PlatformModuleAccessService {

    private final PlatformModuleRepository moduleRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;

    public PlatformModuleAccessService(
            PlatformModuleRepository moduleRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository) {
        this.moduleRepository = moduleRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
    }

    @Transactional(readOnly = true)
    public void requireAccess(
            String moduleKey,
            Long workspaceId,
            Long userId) {
        if (!membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Workspace not found.");
        }

        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Workspace not found."));
        PlatformModule module = moduleRepository.findById(moduleKey)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "This module is not configured for the platform."));

        boolean availableForTier =
                workspace.getSubscriptionTier() == WorkspacePlanTier.FREE
                        ? module.isFreeEnabled()
                        : module.isPaidEnabled();

        if (!module.isEnabled() || !availableForTier) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This module is not available on the workspace's current plan.");
        }
    }
}
