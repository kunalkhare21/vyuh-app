CREATE TABLE project_kanban_settings (
    project_id BIGINT NOT NULL PRIMARY KEY,

    wip_open INT NULL,
    wip_in_progress INT NULL,
    wip_in_review INT NULL,
    wip_done INT NULL,

    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_kanban_settings_project
        FOREIGN KEY (project_id) REFERENCES projects(id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE project_kanban_user_preferences (
    project_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,

    swimlane_mode VARCHAR(20) NOT NULL DEFAULT 'NONE',

    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    PRIMARY KEY (project_id, user_id),

    CONSTRAINT fk_kanban_preferences_project
        FOREIGN KEY (project_id) REFERENCES projects(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_kanban_preferences_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE,

    INDEX idx_kanban_preferences_user (user_id)
) ENGINE=InnoDB;