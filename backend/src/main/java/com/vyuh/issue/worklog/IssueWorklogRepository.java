package com.vyuh.issue.worklog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IssueWorklogRepository extends JpaRepository<IssueWorklog, Long> {

    List<IssueWorklog> findAllByIssueIdOrderByCreatedAtDesc(Long issueId);

    Optional<IssueWorklog> findByIdAndIssueId(Long id, Long issueId);

    @Query("SELECT COALESCE(SUM(w.minutesSpent), 0) FROM IssueWorklog w WHERE w.issueId = :issueId")
    long sumMinutesSpentByIssueId(@Param("issueId") Long issueId);
}
