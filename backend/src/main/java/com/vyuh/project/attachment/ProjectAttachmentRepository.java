package com.vyuh.project.attachment;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProjectAttachmentRepository extends JpaRepository<ProjectAttachment, Long> {
    List<ProjectAttachment> findAllByProjectIdOrderByCreatedAtDesc(Long projectId);
    Optional<ProjectAttachment> findByIdAndProjectId(Long id, Long projectId);
}
