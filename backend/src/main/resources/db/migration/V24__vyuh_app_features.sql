ALTER TABLE issues
    MODIFY COLUMN status VARCHAR(40) NOT NULL;

ALTER TABLE users
    ADD COLUMN avatar_url MEDIUMTEXT NULL AFTER account_status,
    ADD COLUMN role_title VARCHAR(80) NULL AFTER avatar_url,
    ADD COLUMN about VARCHAR(300) NULL AFTER role_title,
    ADD COLUMN default_reminder_days INT NOT NULL DEFAULT 0 AFTER about,
    ADD COLUMN daily_summary_enabled BOOLEAN NOT NULL DEFAULT FALSE AFTER default_reminder_days;

ALTER TABLE projects
    ADD COLUMN priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' AFTER description,
    ADD COLUMN start_date DATE NULL AFTER priority,
    ADD COLUMN due_date DATE NULL AFTER start_date;

CREATE TABLE project_attachments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    uploaded_by BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(150) NOT NULL,
    file_size BIGINT NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_project_attachments PRIMARY KEY (id),
    CONSTRAINT fk_project_attachments_project
        FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_project_attachments_user
        FOREIGN KEY (uploaded_by) REFERENCES users(id),
    INDEX idx_project_attachments_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE project_checklist_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    position INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_project_checklist_items PRIMARY KEY (id),
    CONSTRAINT fk_project_checklist_project
        FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    INDEX idx_project_checklist_project (project_id, position)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE issue_checklist_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    issue_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    position INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_issue_checklist_items PRIMARY KEY (id),
    CONSTRAINT fk_issue_checklist_issue
        FOREIGN KEY (issue_id) REFERENCES issues(id) ON DELETE CASCADE,
    INDEX idx_issue_checklist_issue (issue_id, position)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE calendar_events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    workspace_id BIGINT NOT NULL,
    project_id BIGINT NULL,
    issue_id BIGINT NULL,
    created_by BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    event_date DATE NOT NULL,
    start_time VARCHAR(5) NOT NULL,
    end_time VARCHAR(5) NOT NULL,
    location VARCHAR(150) NULL,
    color VARCHAR(20) NOT NULL DEFAULT 'lav',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_calendar_events PRIMARY KEY (id),
    CONSTRAINT fk_calendar_events_workspace
        FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE,
    CONSTRAINT fk_calendar_events_project
        FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE SET NULL,
    CONSTRAINT fk_calendar_events_issue
        FOREIGN KEY (issue_id) REFERENCES issues(id) ON DELETE SET NULL,
    CONSTRAINT fk_calendar_events_creator
        FOREIGN KEY (created_by) REFERENCES users(id),
    INDEX idx_calendar_events_workspace_date (workspace_id, event_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
