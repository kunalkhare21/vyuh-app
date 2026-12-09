package com.vyuh.workspace;

import jakarta.validation.constraints.NotNull;

public record UpdateWorkspaceAdminPermissionRequest(
        @NotNull Boolean canRenameWorkspace,
        @NotNull Boolean canAddMembers,
        @NotNull Boolean canSendInvitations,
        @NotNull Boolean canRemoveMembers,
        @NotNull Boolean canChangeMemberRoles,
        @NotNull Boolean canManagePermissions,
        @NotNull Boolean canCreateProjects,
        @NotNull Boolean canDeleteProjects,
        @NotNull Boolean canManageProjectSettings,
        @NotNull Boolean canDeleteIssues
) {
}