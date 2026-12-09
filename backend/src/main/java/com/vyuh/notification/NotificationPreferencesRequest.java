package com.vyuh.notification;

import jakarta.validation.constraints.NotNull;

public record NotificationPreferencesRequest(
        @NotNull Boolean mentionsEnabled,
        @NotNull Boolean commentsEnabled,
        @NotNull Boolean assignmentsEnabled,
        @NotNull Boolean issueUpdatesEnabled,
        @NotNull Boolean workflowApprovalsEnabled,
        @NotNull Boolean emailEnabled
) {
}
