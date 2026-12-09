
package com.vyuh.workspace;

import java.time.Instant;

public record WorkspaceInvitationResponse(
        Long id,
        Long workspaceId,
        String workspaceName,
        Long inviterUserId,
        String inviterName,
        Long inviteeUserId,
        String inviteeName,
        String inviteeEmail,
        String role,
        String status,
        Instant createdAt,
        Instant expiresAt,
        Instant respondedAt
) {
}
