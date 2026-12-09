package com.vyuh.issue.activity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IssueActivityRepository
        extends JpaRepository<IssueActivity, Long> {

    List<IssueActivity> findAllByIssueIdOrderByCreatedAtAscIdAsc(
            Long issueId);
}