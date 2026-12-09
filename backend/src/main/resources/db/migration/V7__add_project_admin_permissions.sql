ALTER TABLE workspace_admin_permissions
    ADD COLUMN can_create_projects BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN can_delete_projects BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN can_manage_project_settings BOOLEAN NOT NULL DEFAULT FALSE;
