package com.vyuh.game;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "coffee_game_scores",
        indexes = @Index(
                name = "idx_coffee_game_scores_leaderboard",
                columnList = "workspace_id, played_at, user_id"))
public class CoffeeGameScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "game_key", nullable = false, length = 30)
    private String gameKey;

    @Column(nullable = false)
    private int score;

    @Column(name = "played_at", nullable = false, insertable = false, updatable = false)
    private Instant playedAt;

    protected CoffeeGameScore() {
    }

    public CoffeeGameScore(Long workspaceId, Long userId, String gameKey, int score) {
        this.workspaceId = workspaceId;
        this.userId = userId;
        this.gameKey = gameKey;
        this.score = score;
    }

    public Long getId() { return id; }
    public Long getWorkspaceId() { return workspaceId; }
    public Long getUserId() { return userId; }
    public String getGameKey() { return gameKey; }
    public int getScore() { return score; }
    public Instant getPlayedAt() { return playedAt; }
}
