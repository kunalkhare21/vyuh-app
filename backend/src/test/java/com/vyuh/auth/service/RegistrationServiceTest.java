package com.vyuh.auth.service;

import com.vyuh.auth.dto.RegisterRequest;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.Workspace;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMembershipRepository membershipRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private RegistrationService registrationService;

    @Test
    void registerCreatesUserWorkspaceAndOwnerMembership() {
        RegisterRequest request = new RegisterRequest(
                "  Kunal Khare  ",
                "  KUNAL@EXAMPLE.COM  ",
                "StrongPassword123",
                "  Vyuh Workspace  "
        );

        when(userRepository.existsByEmail("kunal@example.com")).thenReturn(false);
        when(passwordEncoder.encode("StrongPassword123")).thenReturn("hashed-password");

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            setId(user, 101L);
            return user;
        });

        when(workspaceRepository.save(any(Workspace.class))).thenAnswer(invocation -> {
            Workspace workspace = invocation.getArgument(0);
            setId(workspace, 201L);
            return workspace;
        });

        when(membershipRepository.save(any(WorkspaceMembership.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RegistrationService.RegistrationResult result =
                registrationService.register(request);

        assertEquals(101L, result.userId());
        assertEquals("Kunal Khare", result.fullName());
        assertEquals("kunal@example.com", result.email());
        assertEquals(201L, result.workspaceId());
        assertEquals("Vyuh Workspace", result.workspaceName());
        assertEquals("OWNER", result.role());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals("Kunal Khare", savedUser.getFullName());
        assertEquals("kunal@example.com", savedUser.getEmail());
        assertEquals("hashed-password", savedUser.getPasswordHash());

        ArgumentCaptor<Workspace> workspaceCaptor =
                ArgumentCaptor.forClass(Workspace.class);
        verify(workspaceRepository).save(workspaceCaptor.capture());
        assertEquals("Vyuh Workspace", workspaceCaptor.getValue().getName());

        ArgumentCaptor<WorkspaceMembership> membershipCaptor =
                ArgumentCaptor.forClass(WorkspaceMembership.class);
        verify(membershipRepository).save(membershipCaptor.capture());

        WorkspaceMembership savedMembership = membershipCaptor.getValue();
        assertEquals(201L, savedMembership.getWorkspaceId());
        assertEquals(101L, savedMembership.getUserId());
        assertEquals("OWNER", savedMembership.getRole());

        verify(passwordEncoder).encode("StrongPassword123");
    }

    @Test
    void registerRejectsDuplicateEmailBeforeCreatingRecords() {
        RegisterRequest request = new RegisterRequest(
                "Kunal Khare",
                "  KUNAL@EXAMPLE.COM ",
                "StrongPassword123",
                "Vyuh Workspace"
        );

        when(userRepository.existsByEmail("kunal@example.com")).thenReturn(true);

        assertThrows(
                RegistrationService.EmailAlreadyRegisteredException.class,
                () -> registrationService.register(request)
        );

        verify(userRepository, never()).save(any(User.class));
        verify(workspaceRepository, never()).save(any(Workspace.class));
        verify(membershipRepository, never()).save(any(WorkspaceMembership.class));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void registerChecksEmailInNormalizedForm() {
        RegisterRequest request = new RegisterRequest(
                "Test User",
                "  TEST.USER@EXAMPLE.COM ",
                "StrongPassword123",
                "Test Workspace"
        );

        when(userRepository.existsByEmail("test.user@example.com")).thenReturn(true);

        assertThrows(
                RegistrationService.EmailAlreadyRegisteredException.class,
                () -> registrationService.register(request)
        );

        verify(userRepository).existsByEmail("test.user@example.com");
    }

    private static void setId(Object entity, Long id) {
        try {
            var field = entity.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not assign test entity ID", exception);
        }
    }
}