-- Store configurable role permissions, conditions and validators
-- separately from transitions to preserve the existing workflow schema.

CREATE TABLE workflow_transition_rules (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    transition_id BIGINT NOT NULL,

    allowed_roles JSON NULL,
    conditions JSON NULL,
    validators JSON NULL,

    require_assignee BOOLEAN NOT NULL DEFAULT FALSE,
    require_acceptance_criteria BOOLEAN NOT NULL DEFAULT FALSE,
    require_story_points BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT uk_workflow_transition_rules_transition
        UNIQUE (transition_id),

    CONSTRAINT fk_workflow_transition_rules_transition
        FOREIGN KEY (transition_id)
        REFERENCES workflow_transitions(id)
        ON DELETE CASCADE,

    INDEX idx_workflow_transition_rules_transition (transition_id)
) ENGINE=InnoDB;