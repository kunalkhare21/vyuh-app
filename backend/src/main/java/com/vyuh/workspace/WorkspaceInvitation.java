
package com.vyuh.workspace;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "workspace_invitations")
public class WorkspaceInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(name = "inviter_user_id", nullable = false)
    private Long inviterUserId;

    @Column(name = "invitee_user_id", nullable = false)
    private Long inviteeUserId;

    @Column(nullable = false, length = 30)
    private String role;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(
        name = "created_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    protected WorkspaceInvitation() {
    }

    public WorkspaceInvitation(
            Long workspaceId,
            Long inviterUserId,
            Long inviteeUserId,
            String role,
            Instant expiresAt) {
        this.workspaceId = workspaceId;
        this.inviterUserId = inviterUserId;
        this.inviteeUserId = inviteeUserId;
        this.role = role;
        this.status = "PENDING";
        this.expiresAt = expiresAt;
    }

    public Long getId() {
        return id;
    }

    public Long getWorkspaceId() {
        return workspaceId;
    }

    public Long getInviterUserId() {
        return inviterUserId;
    }

    public Long getInviteeUserId() {
        return inviteeUserId;
    }

    public String getRole() {
        return role;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getRespondedAt() {
        return respondedAt;
    }

    public void accept() {
        this.status = "ACCEPTED";
        this.respondedAt = Instant.now();
    }

    public void decline() {
        this.status = "DECLINED";
        this.respondedAt = Instant.now();
    }

    public void expire() {
        this.status = "EXPIRED";
        this.respondedAt = Instant.now();
    }
}
