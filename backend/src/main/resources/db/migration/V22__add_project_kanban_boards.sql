CREATE TABLE kanban_boards (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    workspace_id BIGINT NOT NULL,
    project_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    visibility VARCHAR(20) NOT NULL DEFAULT 'SHARED',
    created_by BIGINT NULL,
    filters_json JSON NOT NULL,
    columns_json JSON NULL,
    wip_limits_json JSON NOT NULL,
    wip_policy VARCHAR(20) NOT NULL DEFAULT 'WARNING',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT uk_kanban_boards_project_name UNIQUE (project_id, name),
    CONSTRAINT fk_kanban_boards_workspace
        FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE,
    CONSTRAINT fk_kanban_boards_project
        FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_kanban_boards_creator
        FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,

    INDEX idx_kanban_boards_project_visibility (project_id, visibility),
    INDEX idx_kanban_boards_creator (created_by)
) ENGINE=InnoDB;

INSERT INTO kanban_boards (
    workspace_id,
    project_id,
    name,
    description,
    visibility,
    created_by,
    filters_json,
    columns_json,
    wip_limits_json,
    wip_policy
)
SELECT
    p.workspace_id,
    p.id,
    'Main board',
    'Default shared Kanban board',
    'SHARED',
    p.created_by,
    '{"query":"","statusKeys":[],"priorities":[],"issueTypes":[],"assigneeId":null,"sprintId":null}',
    NULL,
    CASE
        WHEN settings.project_id IS NULL THEN '{}'
        ELSE CONCAT(
            '{"OPEN":',
            IFNULL(CAST(settings.wip_open AS CHAR), 'null'),
            ',"IN_PROGRESS":',
            IFNULL(CAST(settings.wip_in_progress AS CHAR), 'null'),
            ',"IN_REVIEW":',
            IFNULL(CAST(settings.wip_in_review AS CHAR), 'null'),
            ',"DONE":',
            IFNULL(CAST(settings.wip_done AS CHAR), 'null'),
            '}'
        )
    END,
    'WARNING'
FROM projects p
LEFT JOIN project_kanban_settings settings
    ON settings.project_id = p.id;

ALTER TABLE project_kanban_user_preferences
    ADD COLUMN selected_board_id BIGINT NULL AFTER swimlane_mode,
    ADD CONSTRAINT fk_kanban_preferences_board
        FOREIGN KEY (selected_board_id)
        REFERENCES kanban_boards(id)
        ON DELETE SET NULL,
    ADD INDEX idx_kanban_preferences_selected_board (selected_board_id);
