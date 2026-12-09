package com.vyuh.game;

import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CoffeeGameServiceTest {

    @Mock
    private CoffeeGameScoreRepository scoreRepository;

    @Mock
    private CoffeeGameChallengeRepository challengeRepository;

    @Mock
    private WorkspaceMembershipRepository membershipRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CoffeeGameService gameService;

    @Test
    void submitScorePersistsNormalizedGameKeyForWorkspaceMember() {
        when(membershipRepository.existsByWorkspaceIdAndUserId(12L, 4L)).thenReturn(true);
        when(scoreRepository.save(any(CoffeeGameScore.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CoffeeGameScore saved = gameService.submitScore(12L, 4L, "reflex", 820);

        assertEquals(12L, saved.getWorkspaceId());
        assertEquals(4L, saved.getUserId());
        assertEquals("REFLEX", saved.getGameKey());
        assertEquals(820, saved.getScore());
    }

    @Test
    void submitScoreRejectsNonMembersAndOutOfRangeScores() {
        when(membershipRepository.existsByWorkspaceIdAndUserId(12L, 4L)).thenReturn(false);
        assertThrows(ResponseStatusException.class,
                () -> gameService.submitScore(12L, 4L, "REFLEX", 820));

        when(membershipRepository.existsByWorkspaceIdAndUserId(12L, 4L)).thenReturn(true);
        assertThrows(ResponseStatusException.class,
                () -> gameService.submitScore(12L, 4L, "REFLEX", 100_001));
        verify(scoreRepository, never()).save(any(CoffeeGameScore.class));
    }

    @Test
    void createChallengeRequiresOpponentToBeInTheSameWorkspace() {
        when(membershipRepository.existsByWorkspaceIdAndUserId(12L, 4L)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(12L, 9L)).thenReturn(false);

        assertThrows(ResponseStatusException.class,
                () -> gameService.createChallenge(12L, 4L, 9L, "CHESS"));

        verify(challengeRepository, never()).saveAndFlush(any(CoffeeGameChallenge.class));
    }

    @Test
    void createsChallengeWithWorkspaceAndNormalizedGameKey() {
        when(membershipRepository.existsByWorkspaceIdAndUserId(12L, 4L)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(12L, 9L)).thenReturn(true);
        when(challengeRepository.saveAndFlush(any(CoffeeGameChallenge.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.findById(4L)).thenReturn(Optional.of(user(4L, "Ari")));
        when(userRepository.findById(9L)).thenReturn(Optional.of(user(9L, "Sam")));

        CoffeeGameService.ChallengeResponse response =
                gameService.createChallenge(12L, 4L, 9L, "word_sprint");

        assertEquals(12L, response.workspaceId());
        assertEquals("WORD_SPRINT", response.gameKey());
        assertEquals("PENDING", response.status());
        assertEquals("Ari", response.challengerName());
        assertEquals("Sam", response.opponentName());
    }

    private static User user(Long id, String name) {
        User user = new User(name, name.toLowerCase() + "@example.com", "password");
        try {
            var field = User.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(user, id);
            return user;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
