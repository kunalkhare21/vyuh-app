package com.vyuh.issue;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;

public interface IssueRepository extends JpaRepository<Issue, Long> {

    List<Issue> findAllByProjectIdOrderByIssueNumberAsc(Long projectId);

    @Query("""
        SELECT i
        FROM Issue i
        WHERE i.projectId = :projectId
          AND i.sprintId IS NULL
        ORDER BY
            CASE WHEN i.backlogRank IS NULL THEN 1 ELSE 0 END,
            i.backlogRank ASC,
            i.issueNumber ASC
    """)
    List<Issue> findBacklogIssuesByProjectId(
            @Param("projectId") Long projectId
    );

    @Query("""
        SELECT i
        FROM Issue i
        WHERE i.projectId = :projectId
          AND i.sprintId = :sprintId
        ORDER BY
            CASE WHEN i.backlogRank IS NULL THEN 1 ELSE 0 END,
            i.backlogRank ASC,
            i.issueNumber ASC
    """)
    List<Issue> findAllByProjectIdAndSprintId(
            @Param("projectId") Long projectId,
            @Param("sprintId") Long sprintId
    );

    long countBySprintId(Long sprintId);

    long countBySprintIdAndStatus(Long sprintId, String status);

    @Query("""
        SELECT COUNT(i)
        FROM Issue i
        WHERE i.sprintId = :sprintId
          AND i.workflowStatus.category = :category
    """)
    long countBySprintIdAndWorkflowStatusCategory(
            @Param("sprintId") Long sprintId,
            @Param("category") String category
    );

    long countByWorkflowStatusId(Long workflowStatusId);
    Optional<Issue> findByIdAndProjectId(Long id, Long projectId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT i
        FROM Issue i
        WHERE i.id = :issueId
          AND i.projectId = :projectId
        """)
    Optional<Issue> findByIdAndProjectIdForUpdate(
            @Param("issueId") Long issueId,
            @Param("projectId") Long projectId);

    boolean existsByParentIssueId(Long parentIssueId);

    boolean existsByEpicId(Long epicId);

    @Query("SELECT COALESCE(MAX(i.issueNumber), 0) FROM Issue i WHERE i.projectId = :projectId")
    Long findMaxIssueNumberByProjectId(@Param("projectId") Long projectId);

    @Modifying
    @Query(
        value = "UPDATE issues SET updated_at = CURRENT_TIMESTAMP(6) WHERE id = :issueId",
        nativeQuery = true
    )
    int touchUpdatedAt(@Param("issueId") Long issueId);

    @Modifying
    @Query("DELETE FROM Issue i WHERE i.projectId = :projectId")
    int deleteAllByProjectId(@Param("projectId") Long projectId);
}
