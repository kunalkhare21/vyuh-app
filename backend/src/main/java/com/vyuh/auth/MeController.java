package com.vyuh.auth;

import com.vyuh.user.User;
import com.vyuh.user.UserRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@RestController
@RequestMapping("/api/auth")
public class MeController {

    private final UserRepository userRepository;

    public MeController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser(
            @AuthenticationPrincipal User user) {

        User current = userRepository.findById(user.getId()).orElse(user);
        return toResponse(current);
    }

    @PutMapping("/me")
    @Transactional
    public CurrentUserResponse updateCurrentUser(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateProfileRequest request) {

        User current = userRepository.findById(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (!current.getEmail().equalsIgnoreCase(normalizedEmail)
                && userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists");
        }

        String avatar = request.avatar();
        if (avatar != null && avatar.length() > 1_200_000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Profile image is too large");
        }

        current.updateProfile(
                request.fullName().trim(),
                normalizedEmail,
                normalizeOptional(avatar, 1_200_000),
                normalizeOptional(request.role(), 80),
                normalizeOptional(request.about(), 300),
                request.reminder() == null ? 0 : request.reminder(),
                Boolean.TRUE.equals(request.dailySummary())
        );

        User saved = userRepository.save(current);
        return toResponse(saved);
    }

    private CurrentUserResponse toResponse(User current) {
        return new CurrentUserResponse(
                current.getId(),
                current.getFullName(),
                current.getEmail(),
                current.getAvatarUrl() == null ? "" : current.getAvatarUrl(),
                current.getRoleTitle() == null ? "" : current.getRoleTitle(),
                current.getAbout() == null ? "" : current.getAbout(),
                current.getDefaultReminderDays(),
                current.isDailySummaryEnabled()
        );
    }

    private String normalizeOptional(String value, int maxLen) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.isEmpty()) return null;
        return trimmed.length() > maxLen ? trimmed.substring(0, maxLen) : trimmed;
    }

    public record CurrentUserResponse(
            Long userId,
            String fullName,
            String email,
            String avatar,
            String role,
            String about,
            int reminder,
            boolean dailySummary
    ) {
        public CurrentUserResponse(Long userId, String fullName, String email) {
            this(userId, fullName, email, "", "", "", 0, false);
        }
    }

    public record UpdateProfileRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 120)
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            @Size(max = 254)
            String email,

            String avatar,

            @Size(max = 80)
            String role,

            @Size(max = 300)
            String about,

            @Min(0) @Max(30)
            Integer reminder,

            Boolean dailySummary
    ) {}
}
