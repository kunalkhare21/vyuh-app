
package com.vyuh.workspace;

import com.vyuh.user.User;
import com.vyuh.user.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
public class WorkspaceInvitationService {

    private final WorkspaceInvitationRepository invitationRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final WorkspaceRepository workspaceRepository;
    private final UserRepository userRepository;
    private final WorkspaceInvitationExpiryService expiryService;
    private final WorkspaceAdminPermissionRepository permissionRepository;

    public WorkspaceInvitationService(
            WorkspaceInvitationRepository invitationRepository,
            WorkspaceMembershipRepository membershipRepository,
            WorkspaceRepository workspaceRepository,
            UserRepository userRepository,
            WorkspaceInvitationExpiryService expiryService,
            WorkspaceAdminPermissionRepository permissionRepository) {
        this.invitationRepository = invitationRepository;
        this.membershipRepository = membershipRepository;
        this.workspaceRepository = workspaceRepository;
        this.userRepository = userRepository;
        this.expiryService = expiryService;
        this.permissionRepository = permissionRepository;
    }
    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public WorkspaceInvitation invite(
            Long workspaceId,
            Long inviterUserId,
            String email,
            String requestedRole) {

        WorkspaceMembership inviterMembership =
                membershipRepository.findByWorkspaceIdAndUserId(
                        workspaceId, inviterUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Workspace not found"));

        if ("OWNER".equals(inviterMembership.getRole())) {
            // Owners can always send invitations.
        } else if ("ADMIN".equals(inviterMembership.getRole())) {

            boolean canSendInvitations = permissionRepository
                    .findByWorkspaceId(workspaceId)
                    .map(WorkspaceAdminPermission::canSendInvitations)
                    .orElse(false);

            if (!canSendInvitations) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not have permission to send invitations");
            }

        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have permission to send invitations");
        }


        if (!workspaceRepository.existsById(workspaceId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Workspace not found");
        }

        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Email is required");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        User invitee = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No Vyuh user exists with that email"));

        if (inviterUserId.equals(invitee.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You cannot invite yourself");
        }

        String role = requestedRole == null
                ? "MEMBER"
                : requestedRole.trim().toUpperCase(Locale.ROOT);

        if (!List.of("ADMIN", "MEMBER").contains(role)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Role must be ADMIN or MEMBER");
        }

        if ("ADMIN".equals(role)
                        && !"OWNER".equals(inviterMembership.getRole())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Only the workspace owner can invite an administrator");
        }

        if (membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, invitee.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This user is already a workspace member");
        }

        List<WorkspaceInvitation> previousInvitations =
                invitationRepository
                        .findAllByWorkspaceIdOrderByCreatedAtDesc(workspaceId);

        boolean hasPendingInvitation = previousInvitations.stream()
                .anyMatch(invitation ->
                        invitation.getInviteeUserId().equals(invitee.getId())
                        && "PENDING".equals(invitation.getStatus())
                        && invitation.getExpiresAt().isAfter(Instant.now()));

        if (hasPendingInvitation) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A pending invitation already exists for this user");
        }

        WorkspaceInvitation invitation = new WorkspaceInvitation(
                workspaceId,
                inviterUserId,
                invitee.getId(),
                role,
                Instant.now().plus(7, ChronoUnit.DAYS));

        WorkspaceInvitation savedInvitation =
                invitationRepository.saveAndFlush(invitation);

        entityManager.refresh(savedInvitation);

        return savedInvitation;
    }

    @Transactional(readOnly = true)
    public List<WorkspaceInvitation> getMyInvitations(Long userId) {
        return invitationRepository
                .findAllByInviteeUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public List<WorkspaceInvitation> getWorkspaceInvitations(Long workspaceId, Long userId) {
        WorkspaceMembership membership = membershipRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Workspace not found"));

        if (!"OWNER".equals(membership.getRole()) && !"ADMIN".equals(membership.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only workspace owners or admins can view workspace invitations");
        }
        return invitationRepository.findAllByWorkspaceIdOrderByCreatedAtDesc(workspaceId);
    }

    @Transactional
    public void revokeInvitation(Long workspaceId, Long invitationId, Long userId) {
        WorkspaceMembership membership = membershipRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Workspace not found"));

        if ("OWNER".equals(membership.getRole())) {
            // allowed
        } else if ("ADMIN".equals(membership.getRole())) {
            boolean canSend = permissionRepository.findByWorkspaceId(workspaceId)
                    .map(WorkspaceAdminPermission::canSendInvitations)
                    .orElse(false);
            if (!canSend) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not have permission to manage invitations");
            }
        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have permission to manage invitations");
        }

        WorkspaceInvitation invitation = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Invitation not found"));

        if (!workspaceId.equals(invitation.getWorkspaceId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Invitation not found");
        }
        invitationRepository.delete(invitation);
    }

    @Transactional
    public WorkspaceInvitation accept(
            Long invitationId,
            Long currentUserId) {

        WorkspaceInvitation invitation =
                getInvitationForInvitee(invitationId, currentUserId);

        validatePendingAndNotExpired(invitation);

        if (membershipRepository.existsByWorkspaceIdAndUserId(
                invitation.getWorkspaceId(), currentUserId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You are already a member of this workspace");
        }

        membershipRepository.saveAndFlush(
                new WorkspaceMembership(
                        invitation.getWorkspaceId(),
                        currentUserId,
                        invitation.getRole()));

        invitation.accept();

        return invitationRepository.save(invitation);
    }

    @Transactional
    public WorkspaceInvitation decline(
            Long invitationId,
            Long currentUserId) {

        WorkspaceInvitation invitation =
                getInvitationForInvitee(invitationId, currentUserId);

        validatePendingAndNotExpired(invitation);

        invitation.decline();

        return invitationRepository.save(invitation);
    }

    private WorkspaceInvitation getInvitationForInvitee(
            Long invitationId,
            Long currentUserId) {

        WorkspaceInvitation invitation =
                invitationRepository.findById(invitationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Invitation not found"));

        if (!invitation.getInviteeUserId().equals(currentUserId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This invitation belongs to another user");
        }

        return invitation;
    }

    
    
        private void validatePendingAndNotExpired(
                WorkspaceInvitation invitation) {

        if (!"PENDING".equals(invitation.getStatus())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This invitation has already been responded to");
        }

        if (!invitation.getExpiresAt().isAfter(Instant.now())) {
                expiryService.markExpired(invitation.getId());

                throw new ResponseStatusException(
                        HttpStatus.GONE,
                        "This invitation has expired");
        }
    }   

}
