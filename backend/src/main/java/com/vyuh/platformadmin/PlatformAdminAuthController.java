package com.vyuh.platformadmin;

import com.vyuh.auth.service.JwtService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

@RestController
@RequestMapping("/api/platform-admin/auth")
public class PlatformAdminAuthController {

    private final JwtService jwtService;
    private final PlatformAdminAccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public PlatformAdminAuthController(
            JwtService jwtService,
            PlatformAdminAccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.platform-admin.email:}") String adminEmail,
            @Value("${app.platform-admin.password:}") String adminPassword) {
        this.jwtService = jwtService;
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String primaryAdminEmail = adminEmail.trim().toLowerCase(Locale.ROOT);

        if (!primaryAdminEmail.isBlank()
                && email.equals(primaryAdminEmail)) {
            if (adminPassword.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Primary platform admin access is not configured on the server.");
            }

            boolean passwordMatches = MessageDigest.isEqual(
                    request.password().getBytes(StandardCharsets.UTF_8),
                    adminPassword.getBytes(StandardCharsets.UTF_8));
            if (passwordMatches) {
                return new LoginResponse(
                        jwtService.generatePlatformAdminToken(primaryAdminEmail),
                        primaryAdminEmail,
                        "PRIMARY_SUPER_ADMIN");
            }

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid platform admin credentials.");
        }

        PlatformAdminAccount account = accountRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid platform admin credentials."));
        if (!passwordEncoder.matches(
                request.password(), account.getPasswordHash())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid platform admin credentials.");
        }

        return new LoginResponse(
                jwtService.generatePlatformAdminToken(account.getEmail()),
                account.getEmail(),
                "PLATFORM_ADMIN");
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {
    }

    public record LoginResponse(String token, String email, String role) {
    }
}
