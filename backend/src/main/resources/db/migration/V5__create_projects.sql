CREATE TABLE projects (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    workspace_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL,
    project_key VARCHAR(20) NOT NULL,
    description TEXT NULL,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uk_projects_workspace_key
        UNIQUE (workspace_id, project_key),

    CONSTRAINT fk_projects_workspace
        FOREIGN KEY (workspace_id) REFERENCES workspaces(id),

    CONSTRAINT fk_projects_created_by
        FOREIGN KEY (created_by) REFERENCES users(id),

    INDEX idx_projects_workspace_id (workspace_id)
) ENGINE=InnoDB;
