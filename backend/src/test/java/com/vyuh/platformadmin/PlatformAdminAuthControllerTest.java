package com.vyuh.platformadmin;

import com.vyuh.auth.service.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlatformAdminAuthControllerTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private PlatformAdminAccountRepository accountRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    void authenticatesPrimaryAdminFromServerEnvironment() {
        PlatformAdminAuthController controller =
                new PlatformAdminAuthController(
                        jwtService,
                        accountRepository,
                        passwordEncoder,
                        "root@example.com",
                        "root-password");
        when(jwtService.generatePlatformAdminToken("root@example.com"))
                .thenReturn("root-token");

        PlatformAdminAuthController.LoginResponse response =
                controller.login(new PlatformAdminAuthController.LoginRequest(
                        "ROOT@example.com", "root-password"));

        assertEquals("root-token", response.token());
        assertEquals("root@example.com", response.email());
        assertEquals("PRIMARY_SUPER_ADMIN", response.role());
    }

    @Test
    void rejectsIncorrectPrimaryAdminPasswordWithoutSecondaryFallback() {
        PlatformAdminAuthController controller =
                new PlatformAdminAuthController(
                        jwtService,
                        accountRepository,
                        passwordEncoder,
                        "root@example.com",
                        "root-password");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.login(
                        new PlatformAdminAuthController.LoginRequest(
                                "root@example.com", "wrong-password")));

        assertEquals(401, exception.getStatusCode().value());
    }

    @Test
    void authenticatesDatabaseBackedSecondaryAdmin() {
        PlatformAdminAuthController controller =
                new PlatformAdminAuthController(
                        jwtService,
                        accountRepository,
                        passwordEncoder,
                        "root@example.com",
                        "root-password");
        PlatformAdminAccount account =
                mock(PlatformAdminAccount.class);
        when(account.getEmail()).thenReturn("second@example.com");
        when(account.getPasswordHash()).thenReturn("hashed-password");
        when(accountRepository.findByEmail("second@example.com"))
                .thenReturn(Optional.of(account));
        when(passwordEncoder.matches(
                "secondary-password", "hashed-password")).thenReturn(true);
        when(jwtService.generatePlatformAdminToken("second@example.com"))
                .thenReturn("secondary-token");

        PlatformAdminAuthController.LoginResponse response =
                controller.login(new PlatformAdminAuthController.LoginRequest(
                        "SECOND@example.com", "secondary-password"));

        assertEquals("secondary-token", response.token());
        assertEquals("second@example.com", response.email());
        assertEquals("PLATFORM_ADMIN", response.role());
    }
}
