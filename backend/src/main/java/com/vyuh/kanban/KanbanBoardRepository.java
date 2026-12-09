package com.vyuh.kanban;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KanbanBoardRepository extends JpaRepository<KanbanBoard, Long> {

    List<KanbanBoard> findAllByProjectIdOrderByCreatedAtAscIdAsc(Long projectId);

    Optional<KanbanBoard> findByIdAndProjectId(Long id, Long projectId);

    boolean existsByProjectIdAndNameIgnoreCase(Long projectId, String name);

    boolean existsByProjectIdAndNameIgnoreCaseAndIdNot(
            Long projectId,
            String name,
            Long id);

    long countByProjectId(Long projectId);

    long countByProjectIdAndVisibility(Long projectId, String visibility);
}
