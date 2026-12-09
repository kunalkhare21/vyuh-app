package com.vyuh.sprint;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SprintIssueHistoryRepository
        extends JpaRepository<SprintIssueHistory, Long> {

    List<SprintIssueHistory> findAllBySprintIdOrderByEventAtAscIdAsc(
            Long sprintId);

    List<SprintIssueHistory> findAllBySprintIdAndIssueIdOrderByEventAtAscIdAsc(
            Long sprintId,
            Long issueId);
}
