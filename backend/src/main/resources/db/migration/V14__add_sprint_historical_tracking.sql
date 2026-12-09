CREATE TABLE sprint_issue_history (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sprint_id BIGINT NOT NULL,
    issue_id BIGINT NULL,

    issue_key VARCHAR(80) NOT NULL,
    summary VARCHAR(255) NOT NULL,
    issue_type VARCHAR(20) NOT NULL,
    issue_status VARCHAR(20) NOT NULL,
    priority VARCHAR(20) NOT NULL,
    story_points DECIMAL(6,2) NULL,

    assignee_id BIGINT NULL,
    event_type VARCHAR(30) NOT NULL,
    actor_user_id BIGINT NULL,
    event_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_sprint_history_sprint
        FOREIGN KEY (sprint_id) REFERENCES sprints(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_sprint_history_issue
        FOREIGN KEY (issue_id) REFERENCES issues(id)
        ON DELETE SET NULL,

    CONSTRAINT fk_sprint_history_assignee
        FOREIGN KEY (assignee_id) REFERENCES users(id)
        ON DELETE SET NULL,

    CONSTRAINT fk_sprint_history_actor
        FOREIGN KEY (actor_user_id) REFERENCES users(id)
        ON DELETE SET NULL,

    INDEX idx_sprint_history_timeline (sprint_id, event_at),
    INDEX idx_sprint_history_issue (issue_id, event_at),
    INDEX idx_sprint_history_event (sprint_id, event_type, event_at)
) ENGINE=InnoDB;

CREATE TABLE sprint_issue_snapshots (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sprint_id BIGINT NOT NULL,
    issue_id BIGINT NULL,

    issue_key VARCHAR(80) NOT NULL,
    summary VARCHAR(255) NOT NULL,
    issue_type VARCHAR(20) NOT NULL,
    priority VARCHAR(20) NOT NULL,
    issue_status VARCHAR(20) NOT NULL,
    story_points DECIMAL(6,2) NULL,
    assignee_id BIGINT NULL,

    snapshot_type VARCHAR(20) NOT NULL,
    snapshot_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_sprint_snapshot_sprint
        FOREIGN KEY (sprint_id) REFERENCES sprints(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_sprint_snapshot_issue
        FOREIGN KEY (issue_id) REFERENCES issues(id)
        ON DELETE SET NULL,

    CONSTRAINT fk_sprint_snapshot_assignee
        FOREIGN KEY (assignee_id) REFERENCES users(id)
        ON DELETE SET NULL,

    CONSTRAINT uk_sprint_issue_snapshot
        UNIQUE (sprint_id, issue_key, snapshot_type),

    INDEX idx_sprint_snapshot_type (sprint_id, snapshot_type),
    INDEX idx_sprint_snapshot_issue (issue_id)
) ENGINE=InnoDB;
-- Preserve the final scope of sprints completed before historical tracking.
INSERT INTO sprint_issue_snapshots (
    sprint_id,
    issue_id,
    issue_key,
    summary,
    issue_type,
    priority,
    issue_status,
    story_points,
    assignee_id,
    snapshot_type,
    snapshot_at
)
SELECT
    s.id,
    i.id,
    CONCAT(p.project_key, '-', i.issue_number),
    i.summary,
    i.issue_type,
    i.priority,
    i.status,
    i.story_points,
    i.assignee_id,
    'COMPLETED',
    COALESCE(s.completed_at, CURRENT_TIMESTAMP(6))
FROM sprints s
JOIN issues i ON i.sprint_id = s.id
JOIN projects p ON p.id = i.project_id
WHERE s.status = 'COMPLETED';

-- Preserve a migration-time history event for each issue in an older
-- completed sprint. Unfinished issues are marked as carried over.
INSERT INTO sprint_issue_history (
    sprint_id,
    issue_id,
    issue_key,
    summary,
    issue_type,
    issue_status,
    priority,
    story_points,
    assignee_id,
    event_type,
    actor_user_id,
    event_at
)
SELECT
    s.id,
    i.id,
    CONCAT(p.project_key, '-', i.issue_number),
    i.summary,
    i.issue_type,
    i.status,
    i.priority,
    i.story_points,
    i.assignee_id,
    CASE
        WHEN i.status = 'DONE' THEN 'LEGACY_COMPLETED_SNAPSHOT'
        ELSE 'CARRIED_OVER'
    END,
    s.created_by,
    COALESCE(s.completed_at, CURRENT_TIMESTAMP(6))
FROM sprints s
JOIN issues i ON i.sprint_id = s.id
JOIN projects p ON p.id = i.project_id
WHERE s.status = 'COMPLETED';

-- Return unfinished issues from older completed sprints to the backlog.
UPDATE issues i
JOIN sprints s ON s.id = i.sprint_id
SET i.sprint_id = NULL
WHERE s.status = 'COMPLETED'
  AND i.status <> 'DONE';

