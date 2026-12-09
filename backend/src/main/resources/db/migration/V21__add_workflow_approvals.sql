ALTER TABLE workflow_transition_rules
    ADD COLUMN approval_stages JSON NULL AFTER validators;

CREATE TABLE workflow_approval_runs (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    workspace_id BIGINT NOT NULL,
    project_id BIGINT NOT NULL,
    issue_id BIGINT NOT NULL,
    transition_id BIGINT NOT NULL,
    transition_name VARCHAR(100) NOT NULL,
    from_status_key VARCHAR(40) NOT NULL,
    to_status_key VARCHAR(40) NOT NULL,
    requested_by BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    current_stage_order INT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    completed_at TIMESTAMP(6) NULL,

    CONSTRAINT fk_workflow_approval_runs_workspace
        FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE,
    CONSTRAINT fk_workflow_approval_runs_project
        FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_workflow_approval_runs_issue
        FOREIGN KEY (issue_id) REFERENCES issues(id) ON DELETE CASCADE,
    CONSTRAINT fk_workflow_approval_runs_transition
        FOREIGN KEY (transition_id) REFERENCES workflow_transitions(id) ON DELETE CASCADE,
    CONSTRAINT fk_workflow_approval_runs_requester
        FOREIGN KEY (requested_by) REFERENCES users(id),

    INDEX idx_workflow_approval_runs_issue (issue_id, created_at),
    INDEX idx_workflow_approval_runs_pending (project_id, status)
) ENGINE=InnoDB;

CREATE TABLE workflow_approval_steps (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    run_id BIGINT NOT NULL,
    stage_order INT NOT NULL,
    stage_name VARCHAR(100) NOT NULL,
    approver_role VARCHAR(30) NULL,
    approver_user_id BIGINT NULL,
    status VARCHAR(20) NOT NULL,
    acted_by BIGINT NULL,
    comment TEXT NULL,
    acted_at TIMESTAMP(6) NULL,

    CONSTRAINT fk_workflow_approval_steps_run
        FOREIGN KEY (run_id) REFERENCES workflow_approval_runs(id) ON DELETE CASCADE,
    CONSTRAINT fk_workflow_approval_steps_approver
        FOREIGN KEY (approver_user_id) REFERENCES users(id),
    CONSTRAINT fk_workflow_approval_steps_actor
        FOREIGN KEY (acted_by) REFERENCES users(id),
    CONSTRAINT uk_workflow_approval_steps_order
        UNIQUE (run_id, stage_order),

    INDEX idx_workflow_approval_steps_action (run_id, status, stage_order)
) ENGINE=InnoDB;
