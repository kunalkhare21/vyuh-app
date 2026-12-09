package com.vyuh.game;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.user.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/games")
@RequiresModule("games")
public class CoffeeGameController {

    private final CoffeeGameService gameService;

    public CoffeeGameController(CoffeeGameService gameService) {
        this.gameService = gameService;
    }

    @GetMapping("/leaderboard")
    public List<CoffeeGameService.LeaderboardEntry> leaderboard(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal User user) {
        return gameService.leaderboard(workspaceId, user.getId());
    }

    @PostMapping("/scores")
    @ResponseStatus(HttpStatus.CREATED)
    public CoffeeGameScore submitScore(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ScoreRequest request) {
        return gameService.submitScore(
                workspaceId, user.getId(), request.gameKey(), request.score());
    }

    @GetMapping("/challenges")
    public List<CoffeeGameService.ChallengeResponse> challenges(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal User user) {
        return gameService.challenges(workspaceId, user.getId());
    }

    @PostMapping("/challenges")
    @ResponseStatus(HttpStatus.CREATED)
    public CoffeeGameService.ChallengeResponse createChallenge(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateChallengeRequest request) {
        return gameService.createChallenge(
                workspaceId, user.getId(), request.opponentUserId(), request.gameKey());
    }

    @PostMapping("/challenges/{challengeId}/score")
    public CoffeeGameService.ChallengeResponse submitChallengeScore(
            @PathVariable Long workspaceId,
            @PathVariable Long challengeId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ChallengeScoreRequest request) {
        return gameService.submitChallengeScore(
                workspaceId, challengeId, user.getId(), request.score());
    }

    @PostMapping("/challenges/{challengeId}/decline")
    public CoffeeGameService.ChallengeResponse declineChallenge(
            @PathVariable Long workspaceId,
            @PathVariable Long challengeId,
            @AuthenticationPrincipal User user) {
        return gameService.declineChallenge(workspaceId, challengeId, user.getId());
    }

    public record ScoreRequest(
            @NotBlank @Pattern(regexp = "(?i)CHESS|REFLEX|WORD_SPRINT|TRIVIA") String gameKey,
            @Min(0) @Max(100_000) int score) {
    }

    public record CreateChallengeRequest(
            @NotNull Long opponentUserId,
            @NotBlank @Pattern(regexp = "(?i)CHESS|REFLEX|WORD_SPRINT|TRIVIA") String gameKey) {
    }

    public record ChallengeScoreRequest(
            @Min(0) @Max(100_000) int score) {
    }
}
