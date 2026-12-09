CREATE TABLE coffee_game_scores (
    id BIGINT NOT NULL AUTO_INCREMENT,
    workspace_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    game_key VARCHAR(30) NOT NULL,
    score INT NOT NULL,
    played_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_coffee_game_scores PRIMARY KEY (id),
    CONSTRAINT fk_coffee_game_scores_workspace
        FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE,
    CONSTRAINT fk_coffee_game_scores_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_coffee_game_scores_leaderboard (workspace_id, played_at, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE coffee_game_challenges (
    id BIGINT NOT NULL AUTO_INCREMENT,
    workspace_id BIGINT NOT NULL,
    challenger_user_id BIGINT NOT NULL,
    opponent_user_id BIGINT NOT NULL,
    game_key VARCHAR(30) NOT NULL,
    challenger_score INT NULL,
    opponent_score INT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    CONSTRAINT pk_coffee_game_challenges PRIMARY KEY (id),
    CONSTRAINT fk_coffee_game_challenges_workspace
        FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE,
    CONSTRAINT fk_coffee_game_challenges_challenger
        FOREIGN KEY (challenger_user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_coffee_game_challenges_opponent
        FOREIGN KEY (opponent_user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_coffee_game_challenges_challenger (workspace_id, challenger_user_id, created_at),
    INDEX idx_coffee_game_challenges_opponent (workspace_id, opponent_user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
