ALTER TABLE issue_attachments
    ADD COLUMN comment_id BIGINT NULL AFTER issue_id,
    ADD INDEX idx_issue_attachments_comment (comment_id),
    ADD CONSTRAINT fk_issue_attachments_comment
        FOREIGN KEY (comment_id) REFERENCES issue_comments(id) ON DELETE CASCADE;

CREATE TABLE notification_preferences (
    workspace_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    mentions_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    comments_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    assignments_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    issue_updates_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    workflow_approvals_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    email_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (workspace_id, user_id),
    CONSTRAINT fk_notification_preferences_workspace
        FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE,
    CONSTRAINT fk_notification_preferences_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_notification_preferences_user (user_id)
) ENGINE=InnoDB;
