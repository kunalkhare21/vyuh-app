package com.vyuh.planning;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReleaseVersionRepository extends JpaRepository<ReleaseVersion, Long> {

    List<ReleaseVersion> findAllByProjectIdOrderByReleaseDateAscIdAsc(Long projectId);

    Optional<ReleaseVersion> findByIdAndProjectId(Long id, Long projectId);

    boolean existsByProjectIdAndVersion(Long projectId, String version);

    boolean existsByProjectIdAndVersionAndIdNot(Long projectId, String version, Long id);
}
