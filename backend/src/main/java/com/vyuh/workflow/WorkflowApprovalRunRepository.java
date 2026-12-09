package com.vyuh.workflow;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface WorkflowApprovalRunRepository
        extends JpaRepository<WorkflowApprovalRun, Long> {

    List<WorkflowApprovalRun> findAllByIssueIdOrderByCreatedAtDescIdDesc(
            Long issueId);

    Optional<WorkflowApprovalRun> findByIdAndProjectId(Long id, Long projectId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT run
        FROM WorkflowApprovalRun run
        WHERE run.id = :runId
          AND run.projectId = :projectId
        """)
    Optional<WorkflowApprovalRun> findByIdAndProjectIdForUpdate(
            @Param("runId") Long runId,
            @Param("projectId") Long projectId);

    boolean existsByIssueIdAndStatus(Long issueId, String status);
}
