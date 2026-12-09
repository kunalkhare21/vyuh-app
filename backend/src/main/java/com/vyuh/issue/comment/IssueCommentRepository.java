package com.vyuh.issue.comment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IssueCommentRepository
        extends JpaRepository<IssueComment, Long> {

    List<IssueComment> findAllByIssueIdOrderByCreatedAtAsc(Long issueId);

    Optional<IssueComment> findByIdAndIssueId(
            Long id,
            Long issueId
    );
}