CREATE TABLE release_versions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL,
    version VARCHAR(60) NOT NULL,
    description TEXT NULL,
    release_date DATE NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'UNRELEASED',
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_release_versions_project
        FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_release_versions_creator
        FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT uk_release_versions_project_version
        UNIQUE (project_id, version),
    INDEX idx_release_versions_project_date (project_id, release_date)
) ENGINE=InnoDB;

ALTER TABLE issues
    ADD COLUMN fix_version_id BIGINT NULL,
    ADD COLUMN affected_version_id BIGINT NULL,
    ADD COLUMN start_date DATE NULL,
    ADD COLUMN due_date DATE NULL,
    ADD CONSTRAINT fk_issues_fix_version
        FOREIGN KEY (fix_version_id) REFERENCES release_versions(id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_issues_affected_version
        FOREIGN KEY (affected_version_id) REFERENCES release_versions(id) ON DELETE SET NULL,
    ADD INDEX idx_issues_fix_version (fix_version_id),
    ADD INDEX idx_issues_affected_version (affected_version_id),
    ADD INDEX idx_issues_due_date (project_id, due_date);

CREATE TABLE issue_dependencies (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    source_issue_id BIGINT NOT NULL,
    target_issue_id BIGINT NOT NULL,
    link_type VARCHAR(20) NOT NULL,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_issue_dependencies_project
        FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_issue_dependencies_source
        FOREIGN KEY (source_issue_id) REFERENCES issues(id) ON DELETE CASCADE,
    CONSTRAINT fk_issue_dependencies_target
        FOREIGN KEY (target_issue_id) REFERENCES issues(id) ON DELETE CASCADE,
    CONSTRAINT fk_issue_dependencies_creator
        FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT uk_issue_dependencies_link
        UNIQUE (source_issue_id, target_issue_id, link_type),
    INDEX idx_issue_dependencies_source (project_id, source_issue_id),
    INDEX idx_issue_dependencies_target (project_id, target_issue_id)
) ENGINE=InnoDB;

CREATE TABLE sprint_member_capacities (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sprint_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    capacity_points DECIMAL(7,2) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_sprint_member_capacities_sprint
        FOREIGN KEY (sprint_id) REFERENCES sprints(id) ON DELETE CASCADE,
    CONSTRAINT fk_sprint_member_capacities_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uk_sprint_member_capacities_member
        UNIQUE (sprint_id, user_id),
    INDEX idx_sprint_member_capacities_sprint (sprint_id)
) ENGINE=InnoDB;
