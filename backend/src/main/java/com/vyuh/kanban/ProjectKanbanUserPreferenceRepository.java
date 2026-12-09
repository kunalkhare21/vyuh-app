package com.vyuh.kanban;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProjectKanbanUserPreferenceRepository
        extends JpaRepository<
            ProjectKanbanUserPreference,
            ProjectKanbanUserPreferenceId> {

    Optional<ProjectKanbanUserPreference> findByProjectIdAndUserId(
            Long projectId,
            Long userId);
}