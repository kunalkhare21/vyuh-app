package com.vyuh.workflow;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface WorkflowStatusRepository
        extends JpaRepository<WorkflowStatus, Long> {

    List<WorkflowStatus> findAllByWorkflowIdOrderByPositionAsc(Long workflowId);

    Optional<WorkflowStatus> findByWorkflowIdAndStatusKey(
            Long workflowId,
            String statusKey
    );

    Optional<WorkflowStatus> findByIdAndWorkflowId(
            Long id,
            Long workflowId
    );

    boolean existsByWorkflowIdAndStatusKey(
            Long workflowId,
            String statusKey
    );
    Optional<WorkflowStatus> findFirstByWorkflowIdAndInitialTrueAndActiveTrue(
            Long workflowId
    );
}
