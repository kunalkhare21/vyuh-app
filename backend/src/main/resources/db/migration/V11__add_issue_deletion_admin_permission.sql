ALTER TABLE workspace_admin_permissions
    ADD COLUMN can_delete_issues BOOLEAN NOT NULL DEFAULT FALSE;
