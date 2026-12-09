
package com.vyuh.workspace;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "workspace_admin_permissions",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_workspace_admin_permissions_workspace",
        columnNames = {"workspace_id"}
    )
)
public class WorkspaceAdminPermission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(name = "can_rename_workspace", nullable = false)
    private boolean canRenameWorkspace;

    @Column(name = "can_add_members", nullable = false)
    private boolean canAddMembers;

    @Column(name = "can_send_invitations", nullable = false)
    private boolean canSendInvitations;

    @Column(name = "can_remove_members", nullable = false)
    private boolean canRemoveMembers;

    @Column(name = "can_change_member_roles", nullable = false)
    private boolean canChangeMemberRoles;

    @Column(name = "can_manage_permissions", nullable = false)
    private boolean canManagePermissions;

    @Column(name = "can_create_projects", nullable = false)
    private boolean canCreateProjects;

    @Column(name = "can_delete_projects", nullable = false)
    private boolean canDeleteProjects;

    @Column(name = "can_manage_project_settings", nullable = false)
    private boolean canManageProjectSettings;

    @Column(name = "can_delete_issues", nullable = false)
    private boolean canDeleteIssues;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected WorkspaceAdminPermission() {
    }

    public WorkspaceAdminPermission(Long workspaceId) {
        this.workspaceId = workspaceId;
    }

    public Long getId() {
        return id;
    }

    public Long getWorkspaceId() {
        return workspaceId;
    }

    public boolean canRenameWorkspace() {
        return canRenameWorkspace;
    }

    public boolean canAddMembers() {
        return canAddMembers;
    }

    public boolean canSendInvitations() {
        return canSendInvitations;
    }

    public boolean canRemoveMembers() {
        return canRemoveMembers;
    }

    public boolean canChangeMemberRoles() {
        return canChangeMemberRoles;
    }

    public boolean canManagePermissions() {
        return canManagePermissions;
    }

    public boolean canCreateProjects() {
        return canCreateProjects;
    }

    public boolean canDeleteProjects() {
        return canDeleteProjects;
    }

    public boolean canManageProjectSettings() {
        return canManageProjectSettings;
    }

    public boolean canDeleteIssues() {
        return canDeleteIssues;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updatePermissions(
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
        this.canRenameWorkspace = canRenameWorkspace;
        this.canAddMembers = canAddMembers;
        this.canSendInvitations = canSendInvitations;
        this.canRemoveMembers = canRemoveMembers;
        this.canChangeMemberRoles = canChangeMemberRoles;
        this.canManagePermissions = canManagePermissions;
        this.canCreateProjects = canCreateProjects;
        this.canDeleteProjects = canDeleteProjects;
        this.canManageProjectSettings = canManageProjectSettings;
        this.canDeleteIssues = canDeleteIssues;
    }
}
