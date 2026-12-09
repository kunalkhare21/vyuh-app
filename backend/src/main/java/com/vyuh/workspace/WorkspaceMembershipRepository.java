
package com.vyuh.workspace;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkspaceMembershipRepository
        extends JpaRepository<WorkspaceMembership, Long> {

    List<WorkspaceMembership> findAllByUserId(Long userId);

    List<WorkspaceMembership> findAllByWorkspaceId(Long workspaceId);

    long countByWorkspaceId(Long workspaceId);

    Optional<WorkspaceMembership> findByWorkspaceIdAndUserId(
            Long workspaceId, Long userId);

    boolean existsByWorkspaceIdAndUserId(
            Long workspaceId, Long userId);

    @Modifying
    @Query("DELETE FROM WorkspaceMembership m WHERE m.workspaceId = :workspaceId")
    int deleteAllByWorkspaceId(@Param("workspaceId") Long workspaceId);

    @Modifying
    @Query("""
        DELETE FROM WorkspaceMembership m
        WHERE m.workspaceId = :workspaceId
          AND m.userId = :userId
        """)
    int deleteByWorkspaceIdAndUserId(
            @Param("workspaceId") Long workspaceId,
            @Param("userId") Long userId);
}
