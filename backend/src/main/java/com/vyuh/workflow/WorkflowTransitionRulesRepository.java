package com.vyuh.workflow;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WorkflowTransitionRulesRepository
        extends JpaRepository<WorkflowTransitionRules, Long> {

    Optional<WorkflowTransitionRules> findByTransitionId(Long transitionId);
}