package com.vyuh.sprint;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SprintIssueSnapshotRepository
        extends JpaRepository<SprintIssueSnapshot, Long> {

    List<SprintIssueSnapshot> findAllBySprintIdAndSnapshotTypeOrderByIssueKeyAsc(
            Long sprintId,
            String snapshotType);

    long countBySprintIdAndSnapshotType(
            Long sprintId,
            String snapshotType);

    long countBySprintIdAndSnapshotTypeAndStatusCategory(
            Long sprintId,
            String snapshotType,
            String statusCategory);

    boolean existsBySprintIdAndIssueKeyAndSnapshotType(
            Long sprintId,
            String issueKey,
            String snapshotType);
}
