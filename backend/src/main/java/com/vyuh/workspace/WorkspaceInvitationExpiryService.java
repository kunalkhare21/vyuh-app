
package com.vyuh.workspace;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class WorkspaceInvitationExpiryService {

    private final WorkspaceInvitationRepository invitationRepository;

    public WorkspaceInvitationExpiryService(
            WorkspaceInvitationRepository invitationRepository) {
        this.invitationRepository = invitationRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markExpired(Long invitationId) {
        WorkspaceInvitation invitation = invitationRepository
                .findById(invitationId)
                .orElseThrow(() ->
                        new IllegalStateException("Invitation not found"));

        if ("PENDING".equals(invitation.getStatus())
                && !invitation.getExpiresAt().isAfter(Instant.now())) {
            invitation.expire();
            invitationRepository.saveAndFlush(invitation);
        }
    }
}
