package com.vyuh.notification;

import java.time.Instant;

public record NotificationPreferencesResponse(
        Long workspaceId,
        Long userId,
        boolean mentionsEnabled,
        boolean commentsEnabled,
        boolean assignmentsEnabled,
        boolean issueUpdatesEnabled,
        boolean workflowApprovalsEnabled,
        boolean emailEnabled,
        boolean emailDeliveryAvailable,
        Instant updatedAt
) {
}
