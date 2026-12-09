package com.vyuh.platformadmin;

import com.vyuh.user.UserRepository;
import com.vyuh.user.User;
import com.vyuh.user.AccountStatus;
import com.vyuh.workspace.Workspace;
import com.vyuh.workspace.WorkspaceAdminPermission;
import com.vyuh.workspace.WorkspaceAdminPermissionRepository;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspacePlanTier;
import com.vyuh.workspace.WorkspaceRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Value;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/platform-admin")
public class PlatformAdminController {

    private final PlatformModuleRepository moduleRepository;
    private final PlatformSettingsService settingsService;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final WorkspaceAdminPermissionRepository permissionRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PlatformAdminAccountRepository adminAccountRepository;
    private final String primaryAdminEmail;

    public PlatformAdminController(
            PlatformModuleRepository moduleRepository,
            PlatformSettingsService settingsService,
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository,
            WorkspaceAdminPermissionRepository permissionRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            PlatformAdminAccountRepository adminAccountRepository,
            @Value("${app.platform-admin.email:}") String primaryAdminEmail) {
        this.moduleRepository = moduleRepository;
        this.settingsService = settingsService;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
        this.permissionRepository = permissionRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminAccountRepository = adminAccountRepository;
        this.primaryAdminEmail = primaryAdminEmail;
    }

    @GetMapping("/overview")
    public Overview overview() {
        return new Overview(
                userRepository.count(),
                workspaceRepository.count(),
                moduleRepository.countByEnabledTrue(),
                moduleRepository.count());
    }

    @GetMapping("/modules")
    public List<PlatformModule> modules() {
        return moduleRepository.findAllByOrderByDisplayOrderAscNameAsc();
    }

    @PostMapping("/modules")
    @Transactional
    public PlatformModule createModule(
            @Valid @RequestBody CreateModuleRequest request) {
        if (moduleRepository.existsById(request.moduleKey())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "That module key already exists.");
        }

        return moduleRepository.save(new PlatformModule(
                request.moduleKey(),
                request.name(),
                request.category(),
                request.description(),
                request.enabled(),
                request.freeEnabled(),
                request.paidEnabled(),
                request.displayOrder()));
    }

    @PutMapping("/modules/{moduleKey}")
    @Transactional
    public PlatformModule updateModule(
            @PathVariable String moduleKey,
            @Valid @RequestBody UpdateModuleRequest request) {
        PlatformModule module = moduleRepository.findById(moduleKey)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Module not found."));
        module.update(
                request.name(),
                request.category(),
                request.description(),
                request.enabled(),
                request.freeEnabled(),
                request.paidEnabled(),
                request.displayOrder());
        return moduleRepository.save(module);
    }

    @GetMapping("/workspaces")
    public List<WorkspaceSummary> workspaces() {
        return workspaceRepository.findAll().stream()
                .map(workspace -> new WorkspaceSummary(
                        workspace.getId(),
                        workspace.getName(),
                        workspace.getSubscriptionTier(),
                        membershipRepository.countByWorkspaceId(
                                workspace.getId()),
                        workspace.getCreatedAt()))
                .toList();
    }

    @GetMapping("/workspaces/{workspaceId}/members")
    public List<OrganizationEmployee> organizationEmployees(
            @PathVariable Long workspaceId) {
        if (!workspaceRepository.existsById(workspaceId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Organization not found.");
        }

        return membershipRepository.findAllByWorkspaceId(workspaceId).stream()
                .map(membership -> {
                    User member = userRepository.findById(membership.getUserId())
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.INTERNAL_SERVER_ERROR,
                                    "Organization membership references a missing user."));
                    return new OrganizationEmployee(
                            member.getId(),
                            member.getFullName(),
                            member.getEmail(),
                            membership.getRole(),
                            member.getAccountStatus(),
                            member.getCreatedAt());
                })
                .toList();
    }

    @GetMapping("/admins")
    public List<PlatformAdminSummary> platformAdmins(
            @AuthenticationPrincipal String actorEmail) {
        requirePrimaryAdmin(actorEmail);

        List<PlatformAdminSummary> admins = new ArrayList<>();
        admins.add(new PlatformAdminSummary(
                null,
                primaryAdminEmail.trim(),
                "PRIMARY_SUPER_ADMIN",
                null,
                null));
        adminAccountRepository.findAllByOrderByCreatedAtAsc().stream()
                .map(this::toAdminSummary)
                .forEach(admins::add);
        return admins;
    }

    @PostMapping("/admins")
    @Transactional
    public PlatformAdminSummary createPlatformAdmin(
            @Valid @RequestBody CreatePlatformAdminRequest request,
            @AuthenticationPrincipal String actorEmail) {
        requirePrimaryAdmin(actorEmail);

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (email.equalsIgnoreCase(primaryAdminEmail.trim())
                || adminAccountRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A platform admin account already exists with that email.");
        }

        PlatformAdminAccount account = adminAccountRepository.saveAndFlush(
                new PlatformAdminAccount(
                        email,
                        passwordEncoder.encode(request.password()),
                        actorEmail.trim().toLowerCase(Locale.ROOT)));
        return adminAccountRepository.findById(account.getId())
                .map(this::toAdminSummary)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Created platform admin could not be reloaded."));
    }

    @DeleteMapping("/admins/{adminId}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePlatformAdmin(
            @PathVariable Long adminId,
            @AuthenticationPrincipal String actorEmail) {
        requirePrimaryAdmin(actorEmail);
        PlatformAdminAccount account = adminAccountRepository.findById(adminId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Secondary platform admin not found."));
        adminAccountRepository.delete(account);
    }

    @PostMapping("/workspaces")
    @Transactional
    public CreateWorkspaceResponse createWorkspace(
            @Valid @RequestBody CreateWorkspaceRequest request) {
        String adminEmail = request.adminEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(adminEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account already exists with the organization admin email.");
        }

        Workspace workspace = new Workspace(request.workspaceName().trim());
        workspace.changeSubscriptionTier(request.plan());
        workspace = workspaceRepository.saveAndFlush(workspace);
        workspace = workspaceRepository.findById(workspace.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Created organization could not be reloaded."));

        User admin = userRepository.saveAndFlush(new User(
                request.adminFullName().trim(),
                adminEmail,
                passwordEncoder.encode(request.adminPassword())));
        membershipRepository.save(new WorkspaceMembership(
                workspace.getId(), admin.getId(), "OWNER"));
        permissionRepository.save(
                new WorkspaceAdminPermission(workspace.getId()));

        return new CreateWorkspaceResponse(
                workspace.getId(),
                workspace.getName(),
                workspace.getSubscriptionTier(),
                admin.getEmail(),
                workspace.getCreatedAt());
    }

    @PutMapping("/workspaces/{workspaceId}/plan")
    @Transactional
    public WorkspaceSummary updateWorkspacePlan(
            @PathVariable Long workspaceId,
            @Valid @RequestBody UpdateWorkspacePlanRequest request) {
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Workspace not found."));
        workspace.changeSubscriptionTier(request.plan());
        workspaceRepository.save(workspace);
        return new WorkspaceSummary(
                workspace.getId(),
                workspace.getName(),
                workspace.getSubscriptionTier(),
                membershipRepository.countByWorkspaceId(workspace.getId()),
                workspace.getCreatedAt());
    }

    @GetMapping("/settings")
    public PlatformSettingsService.Settings settings() {
        return settingsService.getSettings();
    }

    @PutMapping("/settings")
    public PlatformSettingsService.Settings updateSettings(
            @Valid @RequestBody UpdateSettingsRequest request) {
        return settingsService.updateSettings(request.maintenanceMode());
    }

    private void requirePrimaryAdmin(String actorEmail) {
        if (primaryAdminEmail.isBlank()
                || actorEmail == null
                || !actorEmail.trim().equalsIgnoreCase(primaryAdminEmail.trim())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the primary super admin can manage platform admins.");
        }
    }

    private PlatformAdminSummary toAdminSummary(
            PlatformAdminAccount account) {
        return new PlatformAdminSummary(
                account.getId(),
                account.getEmail(),
                "PLATFORM_ADMIN",
                account.getCreatedByEmail(),
                account.getCreatedAt());
    }

    public record Overview(
            long users,
            long workspaces,
            long enabledModules,
            long totalModules) {
    }

    public record WorkspaceSummary(
            Long id,
            String name,
            WorkspacePlanTier subscriptionTier,
            long memberCount,
            Instant createdAt) {
    }

    public record OrganizationEmployee(
            Long userId,
            String fullName,
            String email,
            String role,
            AccountStatus accountStatus,
            Instant createdAt) {
    }

    public record PlatformAdminSummary(
            Long id,
            String email,
            String role,
            String createdByEmail,
            Instant createdAt) {
    }

    public record CreatePlatformAdminRequest(
            @NotBlank @jakarta.validation.constraints.Email
            @Size(max = 254) String email,
            @NotBlank @Size(min = 12, max = 72) String password) {
    }

    public record CreateModuleRequest(
            @NotBlank @Pattern(regexp = "[a-z][a-z0-9-]{1,79}")
            String moduleKey,
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 80) String category,
            @NotNull @Size(max = 300) String description,
            @NotNull Boolean enabled,
            @NotNull Boolean freeEnabled,
            @NotNull Boolean paidEnabled,
            @NotNull @Min(0) Integer displayOrder) {
    }

    public record UpdateModuleRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 80) String category,
            @NotNull @Size(max = 300) String description,
            @NotNull Boolean enabled,
            @NotNull Boolean freeEnabled,
            @NotNull Boolean paidEnabled,
            @NotNull @Min(0) Integer displayOrder) {
    }

    public record UpdateWorkspacePlanRequest(
            @NotNull WorkspacePlanTier plan) {
    }

    public record CreateWorkspaceRequest(
            @NotBlank @Size(max = 120) String workspaceName,
            @NotBlank @Size(max = 120) String adminFullName,
            @NotBlank @jakarta.validation.constraints.Email
            @Size(max = 254) String adminEmail,
            @NotBlank @Size(min = 8, max = 72) String adminPassword,
            @NotNull WorkspacePlanTier plan) {
    }

    public record CreateWorkspaceResponse(
            Long workspaceId,
            String workspaceName,
            WorkspacePlanTier subscriptionTier,
            String adminEmail,
            Instant createdAt) {
    }

    public record UpdateSettingsRequest(
            @NotNull Boolean maintenanceMode) {
    }
}
