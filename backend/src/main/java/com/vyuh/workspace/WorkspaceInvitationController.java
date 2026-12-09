
package com.vyuh.workspace;

import com.vyuh.user.User;
import com.vyuh.user.UserRepository;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces")
public class WorkspaceInvitationController {

    private final WorkspaceInvitationService invitationService;
    private final WorkspaceRepository workspaceRepository;
    private final UserRepository userRepository;

    public WorkspaceInvitationController(
            WorkspaceInvitationService invitationService,
            WorkspaceRepository workspaceRepository,
            UserRepository userRepository) {
        this.invitationService = invitationService;
        this.workspaceRepository = workspaceRepository;
        this.userRepository = userRepository;
    }

    @PostMapping("/{workspaceId}/invitations")
    @Transactional
    @ResponseStatus(HttpStatus.CREATED)
    public WorkspaceInvitationResponse invite(
            @PathVariable Long workspaceId,
            @Valid @RequestBody CreateWorkspaceInvitationRequest request,
            @AuthenticationPrincipal User user) {

        requireAuthenticated(user);

        WorkspaceInvitation invitation = invitationService.invite(
                workspaceId,
                user.getId(),
                request.email(),
                request.role());

        return toResponse(invitation);
    }

    @GetMapping("/{workspaceId}/invitations")
    @Transactional(readOnly = true)
    public List<WorkspaceInvitationResponse> getWorkspaceInvitations(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal User user) {

        requireAuthenticated(user);

        return invitationService.getWorkspaceInvitations(workspaceId, user.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @DeleteMapping("/{workspaceId}/invitations/{invitationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void revoke(
            @PathVariable Long workspaceId,
            @PathVariable Long invitationId,
            @AuthenticationPrincipal User user) {

        requireAuthenticated(user);
        invitationService.revokeInvitation(workspaceId, invitationId, user.getId());
    }

    @GetMapping("/invitations")
    @Transactional(readOnly = true)
    public List<WorkspaceInvitationResponse> getMyInvitations(
            @AuthenticationPrincipal User user) {

        requireAuthenticated(user);

        return invitationService.getMyInvitations(user.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @PostMapping("/invitations/{invitationId}/accept")
    @Transactional
    public WorkspaceInvitationResponse accept(
            @PathVariable Long invitationId,
            @AuthenticationPrincipal User user) {

        requireAuthenticated(user);

        WorkspaceInvitation invitation = invitationService.accept(
                invitationId, user.getId());

        return toResponse(invitation);
    }

    @PostMapping("/invitations/{invitationId}/decline")
    @Transactional
    public WorkspaceInvitationResponse decline(
            @PathVariable Long invitationId,
            @AuthenticationPrincipal User user) {

        requireAuthenticated(user);

        WorkspaceInvitation invitation = invitationService.decline(
                invitationId, user.getId());

        return toResponse(invitation);
    }

    private WorkspaceInvitationResponse toResponse(
            WorkspaceInvitation invitation) {

        Workspace workspace = workspaceRepository
                .findById(invitation.getWorkspaceId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Invitation references a missing workspace"));

        User inviter = userRepository.findById(
                invitation.getInviterUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Invitation references a missing inviter"));

        User invitee = userRepository.findById(
                invitation.getInviteeUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Invitation references a missing invitee"));

        return new WorkspaceInvitationResponse(
                invitation.getId(),
                invitation.getWorkspaceId(),
                workspace.getName(),
                invitation.getInviterUserId(),
                inviter.getFullName(),
                invitation.getInviteeUserId(),
                invitee.getFullName(),
                invitee.getEmail(),
                invitation.getRole(),
                invitation.getStatus(),
                invitation.getCreatedAt(),
                invitation.getExpiresAt(),
                invitation.getRespondedAt());
    }

    private void requireAuthenticated(User user) {
        if (user == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required");
        }
    }
}
