package com.vyuh.planning;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface IssueDependencyRepository extends JpaRepository<IssueDependency, Long> {

    List<IssueDependency> findAllByProjectId(Long projectId);

    Optional<IssueDependency> findByIdAndProjectId(Long id, Long projectId);

    boolean existsBySourceIssueIdAndTargetIssueIdAndLinkType(
            Long sourceIssueId,
            Long targetIssueId,
            String linkType);
}
