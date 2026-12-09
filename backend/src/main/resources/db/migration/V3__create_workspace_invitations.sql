
CREATE TABLE workspace_invitations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    workspace_id BIGINT NOT NULL,
    inviter_user_id BIGINT NOT NULL,
    invitee_user_id BIGINT NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'MEMBER',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at DATETIME NOT NULL,
    responded_at DATETIME NULL DEFAULT NULL,

    PRIMARY KEY (id),

    CONSTRAINT fk_invitation_workspace
        FOREIGN KEY (workspace_id)
        REFERENCES workspaces(id),

    CONSTRAINT fk_invitation_inviter
        FOREIGN KEY (inviter_user_id)
        REFERENCES users(id),

    CONSTRAINT fk_invitation_invitee
        FOREIGN KEY (invitee_user_id)
        REFERENCES users(id),

    CONSTRAINT chk_invitation_role
        CHECK (role IN ('ADMIN', 'MEMBER')),

    CONSTRAINT chk_invitation_status
        CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'EXPIRED')),

    INDEX idx_invitation_invitee_status
        (invitee_user_id, status),

    INDEX idx_invitation_workspace_status
        (workspace_id, status)
) ENGINE=InnoDB;
