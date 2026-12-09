package com.vyuh.planning;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SprintMemberCapacityRepository extends JpaRepository<SprintMemberCapacity, Long> {

    List<SprintMemberCapacity> findAllBySprintId(Long sprintId);

    Optional<SprintMemberCapacity> findBySprintIdAndUserId(Long sprintId, Long userId);
}
