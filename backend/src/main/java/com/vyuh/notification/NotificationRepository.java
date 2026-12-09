package com.vyuh.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findAllByUserIdOrderByCreatedAtDesc(Long userId);

    List<Notification> findAllByWorkspaceIdAndUserIdOrderByCreatedAtDesc(
            Long workspaceId,
            Long userId);

    List<Notification> findAllByWorkspaceIdAndUserIdAndReadFalseOrderByCreatedAtDesc(
            Long workspaceId,
            Long userId);

    List<Notification> findAllByUserIdAndReadFalseOrderByCreatedAtDesc(Long userId);

    Optional<Notification> findByIdAndUserId(Long id, Long userId);
}
