package com.vyuh.workflow;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface WorkflowTransitionRepository
        extends JpaRepository<WorkflowTransition, Long> {

    List<WorkflowTransition> findAllByWorkflowIdOrderByIdAsc(Long workflowId);

    Optional<WorkflowTransition> findByIdAndWorkflowId(Long id, Long workflowId);

    Optional<WorkflowTransition> findByWorkflowIdAndFromStatusIdAndToStatusId(
            Long workflowId,
            Long fromStatusId,
            Long toStatusId
    );
    Optional<WorkflowTransition>
    findByWorkflowIdAndFromStatusIdAndToStatusIdAndEnabledTrue(
            Long workflowId,
            Long fromStatusId,
            Long toStatusId
    );
}
