package com.vyuh.game;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "coffee_game_challenges",
        indexes = {
                @Index(
                        name = "idx_coffee_game_challenges_challenger",
                        columnList = "workspace_id, challenger_user_id, created_at"),
                @Index(
                        name = "idx_coffee_game_challenges_opponent",
                        columnList = "workspace_id, opponent_user_id, created_at")
        })
public class CoffeeGameChallenge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(name = "challenger_user_id", nullable = false)
    private Long challengerUserId;

    @Column(name = "opponent_user_id", nullable = false)
    private Long opponentUserId;

    @Column(name = "game_key", nullable = false, length = 30)
    private String gameKey;

    @Column(name = "challenger_score")
    private Integer challengerScore;

    @Column(name = "opponent_score")
    private Integer opponentScore;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected CoffeeGameChallenge() {
    }

    public CoffeeGameChallenge(
            Long workspaceId,
            Long challengerUserId,
            Long opponentUserId,
            String gameKey) {
        this.workspaceId = workspaceId;
        this.challengerUserId = challengerUserId;
        this.opponentUserId = opponentUserId;
        this.gameKey = gameKey;
    }

    public void submitScore(Long userId, int score) {
        if (userId.equals(challengerUserId)) {
            if (challengerScore != null) {
                throw new IllegalStateException("You have already submitted your challenge score");
            }
            challengerScore = score;
        } else if (userId.equals(opponentUserId)) {
            if (opponentScore != null) {
                throw new IllegalStateException("You have already submitted your challenge score");
            }
            opponentScore = score;
        } else {
            throw new IllegalArgumentException("Only challenge participants can submit a score");
        }

        if (challengerScore != null && opponentScore != null) {
            status = "COMPLETED";
            completedAt = Instant.now();
        }
    }

    public void decline(Long userId) {
        if (!userId.equals(opponentUserId)) {
            throw new IllegalArgumentException("Only the challenged teammate can decline");
        }
        if (!"PENDING".equals(status)) {
            throw new IllegalStateException("This challenge is no longer pending");
        }
        status = "DECLINED";
    }

    public Long getId() { return id; }
    public Long getWorkspaceId() { return workspaceId; }
    public Long getChallengerUserId() { return challengerUserId; }
    public Long getOpponentUserId() { return opponentUserId; }
    public String getGameKey() { return gameKey; }
    public Integer getChallengerScore() { return challengerScore; }
    public Integer getOpponentScore() { return opponentScore; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCompletedAt() { return completedAt; }
}
