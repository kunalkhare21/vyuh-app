package com.vyuh.issue.checklist;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IssueChecklistItemRepository extends JpaRepository<IssueChecklistItem, Long> {
    List<IssueChecklistItem> findAllByIssueIdOrderByPositionAscIdAsc(Long issueId);
    Optional<IssueChecklistItem> findByIdAndIssueId(Long id, Long issueId);
}
