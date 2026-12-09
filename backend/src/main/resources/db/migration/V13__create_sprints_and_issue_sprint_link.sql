CREATE TABLE sprints (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL,
    goal TEXT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'FUTURE',
    start_date DATE NULL,
    end_date DATE NULL,
    created_by BIGINT NOT NULL,
    started_at TIMESTAMP(6) NULL,
    completed_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_sprints_project
        FOREIGN KEY (project_id) REFERENCES projects(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_sprints_creator
        FOREIGN KEY (created_by) REFERENCES users(id),

    INDEX idx_sprints_project_status (project_id, status),
    INDEX idx_sprints_project_created (project_id, created_at)
) ENGINE=InnoDB;

ALTER TABLE issues
    ADD COLUMN sprint_id BIGINT NULL;

ALTER TABLE issues
    ADD CONSTRAINT fk_issues_sprint
        FOREIGN KEY (sprint_id) REFERENCES sprints(id)
        ON DELETE SET NULL;

CREATE INDEX idx_issues_sprint
    ON issues (sprint_id);