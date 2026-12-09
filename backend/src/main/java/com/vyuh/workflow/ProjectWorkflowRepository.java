package com.vyuh.workflow;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ProjectWorkflowRepository
        extends JpaRepository<ProjectWorkflow, Long> {

    Optional<ProjectWorkflow> findByProjectId(Long projectId);

    boolean existsByProjectId(Long projectId);
}
