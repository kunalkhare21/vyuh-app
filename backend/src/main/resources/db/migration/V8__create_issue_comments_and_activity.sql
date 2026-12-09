
CREATE TABLE issue_comments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    issue_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_issue_comments_issue
        FOREIGN KEY (issue_id) REFERENCES issues(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_issue_comments_user
        FOREIGN KEY (user_id) REFERENCES users(id),

    INDEX idx_issue_comments_issue_created (issue_id, created_at)
) ENGINE=InnoDB;


CREATE TABLE issue_activity (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    issue_id BIGINT NOT NULL,
    actor_id BIGINT NOT NULL,
    action VARCHAR(50) NOT NULL,
    field_name VARCHAR(50) NULL,
    old_value TEXT NULL,
    new_value TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_issue_activity_issue
        FOREIGN KEY (issue_id) REFERENCES issues(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_issue_activity_actor
        FOREIGN KEY (actor_id) REFERENCES users(id),

    INDEX idx_issue_activity_issue_created (issue_id, created_at),
    INDEX idx_issue_activity_actor (actor_id)
) ENGINE=InnoDB;
