package com.vyuh.game;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface CoffeeGameScoreRepository extends JpaRepository<CoffeeGameScore, Long> {

    List<CoffeeGameScore> findAllByWorkspaceIdAndPlayedAtAfterOrderByPlayedAtDesc(
            Long workspaceId,
            Instant since);
}
