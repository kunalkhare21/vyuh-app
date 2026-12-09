
package com.vyuh.workspace;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Locale;

@Entity
@Table(
    name = "workspace_memberships",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_workspace_membership",
        columnNames = {"workspace_id", "user_id"}
    )
)
public class WorkspaceMembership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 30)
    private String role;

    @Column(
        name = "created_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    private Instant createdAt;

    protected WorkspaceMembership() {
    }

    public WorkspaceMembership(Long workspaceId, Long userId, String role) {
        this.workspaceId = workspaceId;
        this.userId = userId;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public Long getWorkspaceId() {
        return workspaceId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void changeRole(String role) {
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("Role is required");
        }

        this.role = role.trim().toUpperCase(Locale.ROOT);
    }
}
