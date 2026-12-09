package com.vyuh.auth.service;

import com.vyuh.auth.dto.RegisterRequest;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.Workspace;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class RegistrationService {

    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(
            UserRepository userRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public RegistrationResult register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }

        User user = userRepository.save(new User(
                request.fullName().trim(),
                email,
                passwordEncoder.encode(request.password())
        ));

        Workspace workspace = workspaceRepository.save(
                new Workspace(request.workspaceName().trim())
        );

        WorkspaceMembership membership = membershipRepository.save(
                new WorkspaceMembership(
                        workspace.getId(),
                        user.getId(),
                        "OWNER"
                )
        );

        return new RegistrationResult(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                workspace.getId(),
                workspace.getName(),
                membership.getRole()
        );
    }

    public record RegistrationResult(
            Long userId,
            String fullName,
            String email,
            Long workspaceId,
            String workspaceName,
            String role
    ) {
    }

    public static class EmailAlreadyRegisteredException
            extends RuntimeException {

        public EmailAlreadyRegisteredException() {
            super("An account with this email already exists.");
        }
    }
}