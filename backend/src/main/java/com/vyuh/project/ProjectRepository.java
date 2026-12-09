package com.vyuh.project;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findAllByWorkspaceIdOrderByCreatedAtDesc(Long workspaceId);

    Optional<Project> findByIdAndWorkspaceId(Long id, Long workspaceId);

    boolean existsByWorkspaceIdAndProjectKey(
            Long workspaceId,
            String projectKey
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Project p WHERE p.id = :projectId AND p.workspaceId = :workspaceId")
    Optional<Project> findByIdAndWorkspaceIdForUpdate(
            @Param("projectId") Long projectId,
            @Param("workspaceId") Long workspaceId
    );
}
