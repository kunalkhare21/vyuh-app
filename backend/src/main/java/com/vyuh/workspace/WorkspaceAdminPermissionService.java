package com.vyuh.workspace;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class WorkspaceAdminPermissionService {

    private final WorkspaceAdminPermissionRepository permissionRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final WorkspaceRepository workspaceRepository;

    public WorkspaceAdminPermissionService(
            WorkspaceAdminPermissionRepository permissionRepository,
            WorkspaceMembershipRepository membershipRepository,
            WorkspaceRepository workspaceRepository) {

        this.permissionRepository = permissionRepository;
        this.membershipRepository = membershipRepository;
        this.workspaceRepository = workspaceRepository;
    }

    @Transactional
    public WorkspaceAdminPermissionResponse getPermissions(
            Long workspaceId,
            Long userId) {

        WorkspaceMembership membership =
                requireMembership(workspaceId, userId);

        String role = membership.getRole();

        if ("MEMBER".equalsIgnoreCase(role)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have permission to view workspace permissions."
            );
        }

        if ("ADMIN".equalsIgnoreCase(role)) {
            WorkspaceAdminPermission permission =
                    getOrCreatePermissions(workspaceId);

            if (!permission.canManagePermissions()) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not have permission to view workspace permissions."
                );
            }

            return WorkspaceAdminPermissionResponse.from(permission);
        }

        if ("OWNER".equalsIgnoreCase(role)) {
            return WorkspaceAdminPermissionResponse.from(
                    getOrCreatePermissions(workspaceId)
            );
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Invalid workspace role."
        );
    }

    @Transactional
    public WorkspaceAdminPermissionResponse updatePermissions(
            Long workspaceId,
            Long userId,
            UpdateWorkspaceAdminPermissionRequest request) {

        WorkspaceMembership membership =
                requireMembership(workspaceId, userId);

        if (!"OWNER".equalsIgnoreCase(membership.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the workspace owner can update admin permissions."
            );
        }

        WorkspaceAdminPermission permission =
                getOrCreatePermissions(workspaceId);

        permission.updatePermissions(
                request.canRenameWorkspace(),
                request.canAddMembers(),
                request.canSendInvitations(),
                request.canRemoveMembers(),
                request.canChangeMemberRoles(),
                request.canManagePermissions(),
                request.canCreateProjects(),
                request.canDeleteProjects(),
                request.canManageProjectSettings(),
                request.canDeleteIssues()
        );

        WorkspaceAdminPermission savedPermission =
                permissionRepository.save(permission);

        return WorkspaceAdminPermissionResponse.from(savedPermission);
    }

    private WorkspaceMembership requireMembership(
            Long workspaceId,
            Long userId) {

        if (!workspaceRepository.existsById(workspaceId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Workspace not found."
            );
        }

        return membershipRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Workspace membership not found."
                ));
    }

    private WorkspaceAdminPermission getOrCreatePermissions(
            Long workspaceId) {

        return permissionRepository.findByWorkspaceId(workspaceId)
                .orElseGet(() -> permissionRepository.save(
                        new WorkspaceAdminPermission(workspaceId)
                ));
    }
}