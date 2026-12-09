package com.vyuh.notification;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.user.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}")
@RequiresModule("notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/notifications")
    public List<NotificationResponse> listNotifications(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal User user) {
        return notificationService.listNotifications(workspaceId, user.getId());
    }

    @PostMapping("/notifications/{notificationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markNotificationRead(
            @PathVariable Long workspaceId,
            @PathVariable Long notificationId,
            @AuthenticationPrincipal User user) {
        notificationService.markNotificationRead(workspaceId, notificationId, user.getId());
    }

    @PostMapping("/notifications/{notificationId}/unread")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markNotificationUnread(
            @PathVariable Long workspaceId,
            @PathVariable Long notificationId,
            @AuthenticationPrincipal User user) {
        notificationService.markNotificationUnread(
                workspaceId, notificationId, user.getId());
    }

    @PostMapping("/notifications/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllNotificationsRead(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal User user) {
        notificationService.markAllNotificationsRead(workspaceId, user.getId());
    }

    @GetMapping("/notification-preferences")
    public NotificationPreferencesResponse getPreferences(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal User user) {
        return notificationService.getPreferences(workspaceId, user.getId());
    }

    @PutMapping("/notification-preferences")
    public NotificationPreferencesResponse updatePreferences(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody NotificationPreferencesRequest request) {
        return notificationService.updatePreferences(
                workspaceId, user.getId(), request);
    }
}
