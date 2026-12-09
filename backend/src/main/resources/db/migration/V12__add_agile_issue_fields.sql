ALTER TABLE issues
    ADD COLUMN epic_id BIGINT NULL,
    ADD COLUMN parent_issue_id BIGINT NULL,
    ADD COLUMN story_points DECIMAL(6,2) NULL,
    ADD COLUMN acceptance_criteria TEXT NULL,
    ADD COLUMN backlog_rank VARCHAR(100) NULL;

ALTER TABLE issues
    ADD CONSTRAINT fk_issues_epic
        FOREIGN KEY (epic_id) REFERENCES issues(id)
        ON DELETE SET NULL,
    ADD CONSTRAINT fk_issues_parent
        FOREIGN KEY (parent_issue_id) REFERENCES issues(id)
        ON DELETE SET NULL;

CREATE INDEX idx_issues_epic
    ON issues (epic_id);

CREATE INDEX idx_issues_parent
    ON issues (parent_issue_id);

CREATE INDEX idx_issues_backlog
    ON issues (project_id, backlog_rank);
