package com.vyuh.game;

import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class CoffeeGameService {

    private static final Set<String> GAME_KEYS =
            Set.of("CHESS", "REFLEX", "WORD_SPRINT", "TRIVIA");

    private final CoffeeGameScoreRepository scoreRepository;
    private final CoffeeGameChallengeRepository challengeRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final UserRepository userRepository;

    public CoffeeGameService(
            CoffeeGameScoreRepository scoreRepository,
            CoffeeGameChallengeRepository challengeRepository,
            WorkspaceMembershipRepository membershipRepository,
            UserRepository userRepository) {
        this.scoreRepository = scoreRepository;
        this.challengeRepository = challengeRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntry> leaderboard(Long workspaceId, Long userId) {
        requireMembership(workspaceId, userId);
        Instant startOfToday = LocalDate.now(ZoneOffset.UTC)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();
        Map<Long, Long> pointsByUser = new LinkedHashMap<>();
        Map<Long, Long> gamesByUser = new LinkedHashMap<>();
        scoreRepository
                .findAllByWorkspaceIdAndPlayedAtAfterOrderByPlayedAtDesc(
                        workspaceId, startOfToday)
                .forEach(score -> {
                    pointsByUser.merge(score.getUserId(), (long) score.getScore(), Long::sum);
                    gamesByUser.merge(score.getUserId(), 1L, Long::sum);
                });

        List<LeaderboardEntry> leaderboard = new ArrayList<>();
        userRepository.findAllById(pointsByUser.keySet()).forEach(user ->
                leaderboard.add(new LeaderboardEntry(
                        user.getId(),
                        user.getFullName(),
                        pointsByUser.get(user.getId()),
                        gamesByUser.get(user.getId()))));
        leaderboard.sort(Comparator.comparing(LeaderboardEntry::points).reversed());
        return leaderboard;
    }

    @Transactional
    public CoffeeGameScore submitScore(
            Long workspaceId,
            Long userId,
            String gameKey,
            int score) {
        requireMembership(workspaceId, userId);
        validateGameAndScore(gameKey, score);
        return scoreRepository.save(new CoffeeGameScore(
                workspaceId, userId, normalizeGameKey(gameKey), score));
    }

    @Transactional(readOnly = true)
    public List<ChallengeResponse> challenges(Long workspaceId, Long userId) {
        requireMembership(workspaceId, userId);
        return challengeRepository.findRecentForUser(workspaceId, userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ChallengeResponse createChallenge(
            Long workspaceId,
            Long userId,
            Long opponentUserId,
            String gameKey) {
        requireMembership(workspaceId, userId);
        validateGameAndScore(gameKey, 0);
        if (userId.equals(opponentUserId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "You cannot challenge yourself");
        }
        requireMembership(workspaceId, opponentUserId);

        CoffeeGameChallenge challenge = challengeRepository.saveAndFlush(
                new CoffeeGameChallenge(
                        workspaceId, userId, opponentUserId, normalizeGameKey(gameKey)));
        return toResponse(challenge);
    }

    @Transactional
    public ChallengeResponse submitChallengeScore(
            Long workspaceId,
            Long challengeId,
            Long userId,
            int score) {
        validateScore(score);
        requireMembership(workspaceId, userId);
        CoffeeGameChallenge challenge = getParticipantChallenge(workspaceId, challengeId, userId);
        if (!"PENDING".equals(challenge.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This challenge is no longer pending");
        }
        try {
            challenge.submitScore(userId, score);
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
        scoreRepository.save(new CoffeeGameScore(
                workspaceId, userId, challenge.getGameKey(), score));
        return toResponse(challengeRepository.save(challenge));
    }

    @Transactional
    public ChallengeResponse declineChallenge(
            Long workspaceId,
            Long challengeId,
            Long userId) {
        requireMembership(workspaceId, userId);
        CoffeeGameChallenge challenge = getParticipantChallenge(workspaceId, challengeId, userId);
        try {
            challenge.decline(userId);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, exception.getMessage());
        }
        return toResponse(challengeRepository.save(challenge));
    }

    private CoffeeGameChallenge getParticipantChallenge(
            Long workspaceId, Long challengeId, Long userId) {
        CoffeeGameChallenge challenge = challengeRepository
                .findByIdAndWorkspaceId(challengeId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Challenge not found"));
        if (!userId.equals(challenge.getChallengerUserId())
                && !userId.equals(challenge.getOpponentUserId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Challenge not found");
        }
        return challenge;
    }

    private ChallengeResponse toResponse(CoffeeGameChallenge challenge) {
        User challenger = userRepository.findById(challenge.getChallengerUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR, "Challenge user not found"));
        User opponent = userRepository.findById(challenge.getOpponentUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR, "Challenge user not found"));
        return new ChallengeResponse(
                challenge.getId(),
                challenge.getWorkspaceId(),
                challenge.getGameKey(),
                challenge.getStatus(),
                challenge.getChallengerUserId(),
                challenger.getFullName(),
                challenge.getOpponentUserId(),
                opponent.getFullName(),
                challenge.getChallengerScore(),
                challenge.getOpponentScore(),
                challenge.getCreatedAt(),
                challenge.getCompletedAt());
    }

    private void requireMembership(Long workspaceId, Long userId) {
        if (!membershipRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found");
        }
    }

    private void validateGameAndScore(String gameKey, int score) {
        if (gameKey == null || !GAME_KEYS.contains(normalizeGameKey(gameKey))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported game");
        }
        validateScore(score);
    }

    private void validateScore(int score) {
        if (score < 0 || score > 100_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Score is out of range");
        }
    }

    private String normalizeGameKey(String gameKey) {
        return gameKey == null ? "" : gameKey.trim().toUpperCase(java.util.Locale.ROOT);
    }

    public record LeaderboardEntry(
            Long userId,
            String fullName,
            Long points,
            Long gamesPlayed) {
    }

    public record ChallengeResponse(
            Long id,
            Long workspaceId,
            String gameKey,
            String status,
            Long challengerUserId,
            String challengerName,
            Long opponentUserId,
            String opponentName,
            Integer challengerScore,
            Integer opponentScore,
            Instant createdAt,
            Instant completedAt) {
    }
}
