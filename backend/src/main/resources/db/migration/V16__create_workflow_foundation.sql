-- Create one default workflow for every existing project.
CREATE TABLE project_workflows (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL DEFAULT 'Default Workflow',
    description TEXT NULL,
    is_default BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT uk_project_workflows_project UNIQUE (project_id),
    CONSTRAINT fk_project_workflows_project
        FOREIGN KEY (project_id) REFERENCES projects(id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

-- Define statuses and their reporting categories.
CREATE TABLE workflow_statuses (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    workflow_id BIGINT NOT NULL,
    status_key VARCHAR(40) NOT NULL,
    name VARCHAR(80) NOT NULL,
    category VARCHAR(20) NOT NULL,
    position INT NOT NULL DEFAULT 0,
    is_initial BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT uk_workflow_status_key
        UNIQUE (workflow_id, status_key),
    CONSTRAINT fk_workflow_statuses_workflow
        FOREIGN KEY (workflow_id) REFERENCES project_workflows(id)
        ON DELETE CASCADE,

    INDEX idx_workflow_statuses_order (workflow_id, position)
) ENGINE=InnoDB;

-- Define permitted status-to-status transitions.
CREATE TABLE workflow_transitions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    workflow_id BIGINT NOT NULL,
    from_status_id BIGINT NOT NULL,
    to_status_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT uk_workflow_transition
        UNIQUE (workflow_id, from_status_id, to_status_id),
    CONSTRAINT fk_workflow_transitions_workflow
        FOREIGN KEY (workflow_id) REFERENCES project_workflows(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_workflow_transitions_from
        FOREIGN KEY (from_status_id) REFERENCES workflow_statuses(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_workflow_transitions_to
        FOREIGN KEY (to_status_id) REFERENCES workflow_statuses(id)
        ON DELETE CASCADE,

    INDEX idx_workflow_transitions_workflow (workflow_id)
) ENGINE=InnoDB;

-- Create a default workflow for every existing project.
INSERT INTO project_workflows (project_id, name, is_default)
SELECT id, 'Default Workflow', TRUE
FROM projects;

-- Seed the four existing statuses into every project workflow.
INSERT INTO workflow_statuses (
    workflow_id,
    status_key,
    name,
    category,
    position,
    is_initial,
    is_active
)
SELECT
    pw.id,
    defaults.status_key,
    defaults.status_name,
    defaults.category,
    defaults.position,
    defaults.is_initial,
    TRUE
FROM project_workflows pw
CROSS JOIN (
    SELECT 'OPEN' AS status_key, 'Open' AS status_name,
           'TODO' AS category, 1 AS position, TRUE AS is_initial
    UNION ALL
    SELECT 'IN_PROGRESS', 'In Progress', 'IN_PROGRESS', 2, FALSE
    UNION ALL
    SELECT 'IN_REVIEW', 'In Review', 'IN_PROGRESS', 3, FALSE
    UNION ALL
    SELECT 'DONE', 'Done', 'DONE', 4, FALSE
) defaults;

-- Preserve the existing ability to move between any two different statuses.
INSERT INTO workflow_transitions (
    workflow_id,
    from_status_id,
    to_status_id,
    name,
    is_enabled
)
SELECT
    source.workflow_id,
    source.id,
    target.id,
    CONCAT(source.name, ' to ', target.name),
    TRUE
FROM workflow_statuses source
JOIN workflow_statuses target
    ON target.workflow_id = source.workflow_id
   AND target.id <> source.id;

-- Add the workflow relationship without removing the legacy status column.
ALTER TABLE issues
    ADD COLUMN workflow_status_id BIGINT NULL;

-- Map every existing issue to its matching project workflow status.
UPDATE issues i
JOIN project_workflows pw
    ON pw.project_id = i.project_id
JOIN workflow_statuses ws
    ON ws.workflow_id = pw.id
   AND ws.status_key = i.status
SET i.workflow_status_id = ws.id;

-- Every existing issue must have a matching default workflow status.
ALTER TABLE issues
    MODIFY COLUMN workflow_status_id BIGINT NOT NULL;

ALTER TABLE issues
    ADD CONSTRAINT fk_issues_workflow_status
        FOREIGN KEY (workflow_status_id)
        REFERENCES workflow_statuses(id);

CREATE INDEX idx_issues_workflow_status
    ON issues (workflow_status_id);

-- Store the category alongside historical status values.
ALTER TABLE sprint_issue_history
    ADD COLUMN status_category VARCHAR(20) NOT NULL DEFAULT 'TODO';

ALTER TABLE sprint_issue_snapshots
    ADD COLUMN status_category VARCHAR(20) NOT NULL DEFAULT 'TODO';

-- Backfill historical categories without changing historical status names.
UPDATE sprint_issue_history
SET status_category = CASE
    WHEN issue_status = 'DONE' THEN 'DONE'
    WHEN issue_status IN ('IN_PROGRESS', 'IN_REVIEW') THEN 'IN_PROGRESS'
    ELSE 'TODO'
END;

UPDATE sprint_issue_snapshots
SET status_category = CASE
    WHEN issue_status = 'DONE' THEN 'DONE'
    WHEN issue_status IN ('IN_PROGRESS', 'IN_REVIEW') THEN 'IN_PROGRESS'
    ELSE 'TODO'
END;
