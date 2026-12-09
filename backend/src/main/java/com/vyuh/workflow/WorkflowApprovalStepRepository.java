package com.vyuh.workflow;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkflowApprovalStepRepository
        extends JpaRepository<WorkflowApprovalStep, Long> {

    List<WorkflowApprovalStep> findAllByRunIdOrderByStageOrderAsc(Long runId);

    Optional<WorkflowApprovalStep> findByRunIdAndStageOrder(
            Long runId,
            int stageOrder);
}
