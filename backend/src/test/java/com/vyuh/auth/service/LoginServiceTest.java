package com.vyuh.auth.service;

import com.vyuh.auth.dto.LoginRequest;
import com.vyuh.user.AccountStatus;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private LoginService loginService;

    @BeforeEach
    void setUp() {
        loginService = new LoginService(
                userRepository,
                passwordEncoder,
                jwtService
        );
    }

    @Test
    void loginSucceedsWithValidCredentials() {
        User user = mock(User.class);

        when(userRepository.findByEmail("kunal@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("correct-password", "stored-hash"))
                .thenReturn(true);
        when(user.getPasswordHash()).thenReturn("stored-hash");
        when(user.getAccountStatus()).thenReturn(AccountStatus.ACTIVE);
        when(user.getId()).thenReturn(1L);
        when(user.getFullName()).thenReturn("Test User");
        when(user.getEmail()).thenReturn("kunal@example.com");
        when(jwtService.generateToken(user)).thenReturn("test-token");

        LoginService.LoginResult result = loginService.login(
                new LoginRequest(" Kunal@Example.com ", "correct-password")
        );

        assertNotNull(result);
        assertEquals("test-token", result.accessToken());
        assertEquals("Bearer", result.tokenType());
        assertEquals(1L, result.userId());
        assertEquals("Test User", result.fullName());
        assertEquals("kunal@example.com", result.email());

        verify(userRepository).findByEmail("kunal@example.com");
        verify(jwtService).generateToken(user);
    }

    @Test
    void loginRejectsIncorrectPassword() {
        User user = mock(User.class);

        when(userRepository.findByEmail("kunal@example.com"))
                .thenReturn(Optional.of(user));
        when(user.getPasswordHash()).thenReturn("stored-hash");
        when(passwordEncoder.matches("wrong-password", "stored-hash"))
                .thenReturn(false);

        assertThrows(
                LoginService.InvalidCredentialsException.class,
                () -> loginService.login(
                        new LoginRequest(
                                "kunal@example.com",
                                "wrong-password"
                        )
                )
        );

        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void loginRejectsInactiveUser() {
        User user = mock(User.class);

        when(userRepository.findByEmail("kunal@example.com"))
                .thenReturn(Optional.of(user));
        when(user.getPasswordHash()).thenReturn("stored-hash");
        when(user.getAccountStatus()).thenReturn(AccountStatus.INACTIVE);
        when(passwordEncoder.matches("correct-password", "stored-hash"))
                .thenReturn(true);

        assertThrows(
                LoginService.InvalidCredentialsException.class,
                () -> loginService.login(
                        new LoginRequest(
                                "kunal@example.com",
                                "correct-password"
                        )
                )
        );

        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void loginRejectsUnknownEmail() {
        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                LoginService.InvalidCredentialsException.class,
                () -> loginService.login(
                        new LoginRequest(
                                "unknown@example.com",
                                "some-password"
                        )
                )
        );

        verifyNoInteractions(passwordEncoder, jwtService);
    }
}