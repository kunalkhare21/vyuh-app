package com.vyuh.notification;

import java.io.Serializable;
import java.util.Objects;

public class NotificationPreferenceId implements Serializable {

    private Long workspaceId;
    private Long userId;

    public NotificationPreferenceId() {
    }

    public NotificationPreferenceId(Long workspaceId, Long userId) {
        this.workspaceId = workspaceId;
        this.userId = userId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof NotificationPreferenceId that)) {
            return false;
        }
        return Objects.equals(workspaceId, that.workspaceId)
                && Objects.equals(userId, that.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(workspaceId, userId);
    }
}
