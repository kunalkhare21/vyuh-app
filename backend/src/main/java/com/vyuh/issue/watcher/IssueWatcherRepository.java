package com.vyuh.issue.watcher;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IssueWatcherRepository extends JpaRepository<IssueWatcher, Long> {

    List<IssueWatcher> findAllByIssueIdOrderByCreatedAtAsc(Long issueId);

    Optional<IssueWatcher> findByIssueIdAndUserId(Long issueId, Long userId);

    boolean existsByIssueIdAndUserId(Long issueId, Long userId);

    long countByIssueId(Long issueId);
}
