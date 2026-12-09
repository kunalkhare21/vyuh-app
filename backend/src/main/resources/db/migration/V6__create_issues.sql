CREATE TABLE issues (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    issue_number BIGINT NOT NULL,
    summary VARCHAR(255) NOT NULL,
    description TEXT NULL,
    issue_type VARCHAR(20) NOT NULL DEFAULT 'TASK',
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    reporter_id BIGINT NOT NULL,
    assignee_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uk_issues_project_number
        UNIQUE (project_id, issue_number),

    CONSTRAINT fk_issues_project
        FOREIGN KEY (project_id) REFERENCES projects(id),

    CONSTRAINT fk_issues_reporter
        FOREIGN KEY (reporter_id) REFERENCES users(id),

    CONSTRAINT fk_issues_assignee
        FOREIGN KEY (assignee_id) REFERENCES users(id),

    INDEX idx_issues_project_status (project_id, status),
    INDEX idx_issues_assignee (assignee_id)
) ENGINE=InnoDB;
