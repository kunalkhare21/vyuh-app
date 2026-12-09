package com.vyuh.project.checklist;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProjectChecklistItemRepository extends JpaRepository<ProjectChecklistItem, Long> {
    List<ProjectChecklistItem> findAllByProjectIdOrderByPositionAscIdAsc(Long projectId);
    Optional<ProjectChecklistItem> findByIdAndProjectId(Long id, Long projectId);
}
