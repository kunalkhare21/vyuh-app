package com.vyuh.game;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CoffeeGameChallengeRepository extends JpaRepository<CoffeeGameChallenge, Long> {

    @Query("""
            select c from CoffeeGameChallenge c
            where c.workspaceId = :workspaceId
              and (c.challengerUserId = :userId or c.opponentUserId = :userId)
            order by c.createdAt desc
            """)
    List<CoffeeGameChallenge> findRecentForUser(
            @Param("workspaceId") Long workspaceId,
            @Param("userId") Long userId);

    Optional<CoffeeGameChallenge> findByIdAndWorkspaceId(Long id, Long workspaceId);
}
