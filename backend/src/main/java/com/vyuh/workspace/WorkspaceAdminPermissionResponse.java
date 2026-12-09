package com.vyuh.workspace;

public record WorkspaceAdminPermissionResponse(
        Long workspaceId,
        boolean canRenameWorkspace,
        boolean canAddMembers,
        boolean canSendInvitations,
        boolean canRemoveMembers,
        boolean canChangeMemberRoles,
        boolean canManagePermissions,
        boolean canCreateProjects,
        boolean canDeleteProjects,
        boolean canManageProjectSettings,
        boolean canDeleteIssues
) {
    public static WorkspaceAdminPermissionResponse from(
            WorkspaceAdminPermission permission) {

        return new WorkspaceAdminPermissionResponse(
                permission.getWorkspaceId(),
                permission.canRenameWorkspace(),
                permission.canAddMembers(),
                permission.canSendInvitations(),
                permission.canRemoveMembers(),
                permission.canChangeMemberRoles(),
                permission.canManagePermissions(),
                permission.canCreateProjects(),
                permission.canDeleteProjects(),
                permission.canManageProjectSettings(),
                permission.canDeleteIssues()
        );
    }
}