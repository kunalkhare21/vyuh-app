package com.vyuh.issue.attachment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IssueAttachmentRepository extends JpaRepository<IssueAttachment, Long> {

    List<IssueAttachment> findAllByIssueIdOrderByCreatedAtDesc(Long issueId);

    List<IssueAttachment> findAllByIssueIdAndCommentIdIsNullOrderByCreatedAtDesc(
            Long issueId);

    List<IssueAttachment> findAllByCommentIdOrderByCreatedAtDesc(Long commentId);

    Optional<IssueAttachment> findByIdAndIssueId(Long id, Long issueId);

    long countByIssueId(Long issueId);
}
