package com.vyuh.notification;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        Long workspaceId,
        Long issueId,
        Long projectId,
        Long actorUserId,
        String actorName,
        String type,
        String title,
        String message,
        boolean read,
        Instant createdAt,
        Instant readAt
) {
}
