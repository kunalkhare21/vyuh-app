
package com.vyuh.workspace;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface WorkspaceInvitationRepository
        extends JpaRepository<WorkspaceInvitation, Long> {

        @Modifying
        @Query("""
                DELETE FROM WorkspaceInvitation i
                WHERE i.workspaceId = :workspaceId
                """)
        int deleteAllByWorkspaceId(@Param("workspaceId") Long workspaceId);

        List<WorkspaceInvitation> findAllByInviteeUserIdOrderByCreatedAtDesc(
                Long inviteeUserId);

        List<WorkspaceInvitation> findAllByWorkspaceIdOrderByCreatedAtDesc(
                Long workspaceId);

        boolean existsByWorkspaceIdAndInviteeUserIdAndStatus(
                Long workspaceId,
                Long inviteeUserId,
                String status);
}
