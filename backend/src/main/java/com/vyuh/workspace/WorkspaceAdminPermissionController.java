package com.vyuh.workspace;

import com.vyuh.user.User;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/workspaces/{id}/admin-permissions")
public class WorkspaceAdminPermissionController {

    private final WorkspaceAdminPermissionService permissionService;

    public WorkspaceAdminPermissionController(
            WorkspaceAdminPermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping
    @Transactional(readOnly = false)
    public WorkspaceAdminPermissionResponse getPermissions(
            @PathVariable("id") Long workspaceId,
            @AuthenticationPrincipal User user) {

        requireAuthenticatedUser(user);

        return permissionService.getPermissions(
                workspaceId,
                user.getId()
        );
    }

    @PutMapping
    public WorkspaceAdminPermissionResponse updatePermissions(
            @PathVariable("id") Long workspaceId,
            @Valid @RequestBody UpdateWorkspaceAdminPermissionRequest request,
            @AuthenticationPrincipal User user) {

        requireAuthenticatedUser(user);

        return permissionService.updatePermissions(
                workspaceId,
                user.getId(),
                request
        );
    }

    private void requireAuthenticatedUser(User user) {
        if (user == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }
    }
}
