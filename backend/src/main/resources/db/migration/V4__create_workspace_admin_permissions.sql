CREATE TABLE workspace_admin_permissions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    workspace_id BIGINT NOT NULL,

    can_rename_workspace BOOLEAN NOT NULL DEFAULT FALSE,
    can_add_members BOOLEAN NOT NULL DEFAULT FALSE,
    can_send_invitations BOOLEAN NOT NULL DEFAULT FALSE,
    can_remove_members BOOLEAN NOT NULL DEFAULT FALSE,
    can_change_member_roles BOOLEAN NOT NULL DEFAULT FALSE,
    can_manage_permissions BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT uk_workspace_admin_permissions_workspace
        UNIQUE (workspace_id),

    CONSTRAINT fk_workspace_admin_permissions_workspace
        FOREIGN KEY (workspace_id)
        REFERENCES workspaces(id)
        ON DELETE CASCADE
) ENGINE=InnoDB;
