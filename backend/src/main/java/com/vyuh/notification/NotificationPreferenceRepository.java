package com.vyuh.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface NotificationPreferenceRepository
        extends JpaRepository<NotificationPreference, NotificationPreferenceId> {

    Optional<NotificationPreference> findByWorkspaceIdAndUserId(
            Long workspaceId,
            Long userId);
}
