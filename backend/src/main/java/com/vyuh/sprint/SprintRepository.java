package com.vyuh.sprint;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SprintRepository extends JpaRepository<Sprint, Long> {

    List<Sprint> findAllByProjectIdOrderByCreatedAtDesc(Long projectId);

    Optional<Sprint> findByIdAndProjectId(Long id, Long projectId);

    Optional<Sprint> findByIdAndStatus(Long id, String status);

    boolean existsByProjectIdAndStatus(Long projectId, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s
        FROM Sprint s
        WHERE s.id = :sprintId
          AND s.projectId = :projectId
    """)
    Optional<Sprint> findByIdAndProjectIdForUpdate(
            @Param("sprintId") Long sprintId,
            @Param("projectId") Long projectId
    );
}
