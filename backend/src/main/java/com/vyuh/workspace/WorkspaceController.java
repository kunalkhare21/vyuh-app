
package com.vyuh.workspace;

import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.project.service.ProjectService;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.PatchMapping;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

@RestController
@RequestMapping("/api/workspaces")
public class WorkspaceController {

    private final WorkspaceMembershipRepository membershipRepository;
    private final WorkspaceRepository workspaceRepository;
    private final UserRepository userRepository;
    private final WorkspaceInvitationRepository invitationRepository;
    private final WorkspaceAdminPermissionRepository permissionRepository;
    private final ProjectService projectService;
    private final PasswordEncoder passwordEncoder;
    
    public WorkspaceController(
            WorkspaceMembershipRepository membershipRepository,
            WorkspaceRepository workspaceRepository,
            UserRepository userRepository,
            WorkspaceInvitationRepository invitationRepository,
            WorkspaceAdminPermissionRepository permissionRepository,
            ProjectService projectService,
            PasswordEncoder passwordEncoder) {
        this.membershipRepository = membershipRepository;
        this.workspaceRepository = workspaceRepository;
        this.userRepository = userRepository;
        this.invitationRepository = invitationRepository;
        this.permissionRepository = permissionRepository;
        this.projectService = projectService;
        this.passwordEncoder = passwordEncoder;
    }
    private void requireWorkspacePermission(
                Long workspaceId,
                WorkspaceMembership membership,
                Predicate<WorkspaceAdminPermission> permissionCheck,
                String errorMessage) {

        if ("OWNER".equals(membership.getRole())) {
                return;
        }

        if (!"ADMIN".equals(membership.getRole())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        errorMessage
                );
        }

        WorkspaceAdminPermission permissions =
                permissionRepository.findByWorkspaceId(workspaceId)
                        .orElse(null);

        if (permissions == null || !permissionCheck.test(permissions)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        errorMessage
                );
        }
    }

    @GetMapping
    public List<WorkspaceResponse> getMyWorkspaces(
            @AuthenticationPrincipal User user) {

        requireAuthenticatedUser(user);

        return membershipRepository.findAllByUserId(user.getId())
                .stream()
                .map(membership -> {
                    Workspace workspace = workspaceRepository
                            .findById(membership.getWorkspaceId())
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.INTERNAL_SERVER_ERROR,
                                    "Workspace membership references a missing workspace"
                            ));

                    return toResponse(workspace, membership);
                })
                .toList();
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public WorkspaceResponse getWorkspace(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {

        requireAuthenticatedUser(user);

        WorkspaceMembership membership = getMembershipOrNotFound(
                id, user.getId());

        Workspace workspace = workspaceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Workspace not found"
                ));

        return toResponse(workspace, membership);
    }

    @PutMapping("/{id}")
    @Transactional
    public WorkspaceResponse updateWorkspace(
            @PathVariable Long id,
            @Valid @RequestBody UpdateWorkspaceRequest request,
            @AuthenticationPrincipal User user) {

        requireAuthenticatedUser(user);

        WorkspaceMembership membership = getMembershipOrNotFound(
                id, user.getId());

        requireWorkspacePermission(
                id,
                membership,
                WorkspaceAdminPermission::canRenameWorkspace,
                "You do not have permission to rename this workspace"
        );
        
        String name = request.name().trim();

        if (name.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Workspace name is required"
            );
        }

        Workspace workspace = workspaceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Workspace not found"
                ));

        workspace.rename(name);
        Workspace savedWorkspace = workspaceRepository.save(workspace);

        return toResponse(savedWorkspace, membership);
    }

    @PostMapping("/{id}/members")
    @Transactional
    public WorkspaceMemberResponse addWorkspaceMember(
            @PathVariable Long id,
            @Valid @RequestBody AddWorkspaceMemberRequest request,
            @AuthenticationPrincipal User user) {

        requireAuthenticatedUser(user);

        WorkspaceMembership ownerMembership =
                getMembershipOrNotFound(id, user.getId());

        requireWorkspacePermission(
                id,
                ownerMembership,
                WorkspaceAdminPermission::canAddMembers,
                "You do not have permission to add members to this workspace"
        );

        String email = request.email().trim().toLowerCase(Locale.ROOT);

        User newMember = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No Vyuh user exists with that email"
                ));

        if (membershipRepository.existsByWorkspaceIdAndUserId(
                id, newMember.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This user is already a workspace member"
            );
        }

        WorkspaceMembership membership = membershipRepository.save(
                new WorkspaceMembership(id, newMember.getId(), "MEMBER")
        );

        return new WorkspaceMemberResponse(
                newMember.getId(),
                newMember.getFullName(),
                newMember.getEmail(),
                membership.getRole()
        );
    }

    @PostMapping("/{id}/members/accounts")
    @Transactional
    public WorkspaceMemberResponse createWorkspaceMemberAccount(
            @PathVariable Long id,
            @Valid @RequestBody CreateWorkspaceMemberRequest request,
            @AuthenticationPrincipal User user) {

        requireAuthenticatedUser(user);
        WorkspaceMembership actingMembership =
                getMembershipOrNotFound(id, user.getId());
        requireWorkspacePermission(
                id,
                actingMembership,
                WorkspaceAdminPermission::canAddMembers,
                "You do not have permission to create member accounts");

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account already exists with that email. Invite or add the existing user instead.");
        }

        User newMember = userRepository.saveAndFlush(new User(
                request.fullName().trim(),
                email,
                passwordEncoder.encode(request.password())));
        WorkspaceMembership membership = membershipRepository.save(
                new WorkspaceMembership(id, newMember.getId(), "MEMBER"));

        return new WorkspaceMemberResponse(
                newMember.getId(),
                newMember.getFullName(),
                newMember.getEmail(),
                membership.getRole());
    }

    
        @PatchMapping("/{id}/members/{userId}/role")
        @Transactional
        public WorkspaceMemberResponse updateWorkspaceMemberRole(
                @PathVariable Long id,
                @PathVariable Long userId,
                @Valid @RequestBody UpdateWorkspaceMemberRoleRequest request,
                @AuthenticationPrincipal User user) {

        requireAuthenticatedUser(user);

        WorkspaceMembership membership =
                getMembershipOrNotFound(id, user.getId());

        requireWorkspacePermission(
                id,
                membership,
                WorkspaceAdminPermission::canChangeMemberRoles,
                "You do not have permission to change workspace member roles"
        );

        if (user.getId().equals(userId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "You cannot change your own workspace role"
                );
        }

        WorkspaceMembership targetMembership =
                membershipRepository.findByWorkspaceIdAndUserId(id, userId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Workspace member not found"
                        ));

        if ("OWNER".equals(targetMembership.getRole())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "The workspace owner's role cannot be changed"
                );
        }

        String newRole = request.role().trim().toUpperCase(Locale.ROOT);

        // Only the workspace OWNER can assign the ADMIN role.
        if ("ADMIN".equals(newRole)
                && !"OWNER".equals(membership.getRole())) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only the workspace owner can assign the ADMIN role"
        );
        }

        if (!"ADMIN".equals(newRole) && !"MEMBER".equals(newRole)) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Role must be ADMIN or MEMBER"
        );
        }

        targetMembership.changeRole(newRole);

        membershipRepository.save(targetMembership);

        User member = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Workspace member references a missing user"
                ));

        return new WorkspaceMemberResponse(
                member.getId(),
                member.getFullName(),
                member.getEmail(),
                targetMembership.getRole()
        );
        }
    
        @DeleteMapping("/{id}/members/{userId}")
        @Transactional
        @ResponseStatus(HttpStatus.NO_CONTENT)
        public void removeWorkspaceMember(
                @PathVariable Long id,
                @PathVariable Long userId,
                @AuthenticationPrincipal User user) {

        requireAuthenticatedUser(user);

        WorkspaceMembership membership =
                getMembershipOrNotFound(id, user.getId());

        requireWorkspacePermission(
                id,
                membership,
                WorkspaceAdminPermission::canRemoveMembers,
                "You do not have permission to remove workspace members"
        );

        if (user.getId().equals(userId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Workspace owners cannot remove themselves"
                );
        }

        int deleted = membershipRepository
                .deleteByWorkspaceIdAndUserId(id, userId);

        if (deleted == 0) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Workspace member not found"
                );
        }
        }

    private WorkspaceMembership getMembershipOrNotFound(
            Long workspaceId, Long userId) {

        return membershipRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Workspace not found"
                ));
    }
    
    @DeleteMapping("/{id}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteWorkspace(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {

        requireAuthenticatedUser(user);

        WorkspaceMembership membership = getMembershipOrNotFound(
                id, user.getId());

        if (!"OWNER".equals(membership.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only workspace owners can delete a workspace"
            );
        }

        if (membershipRepository.findAllByUserId(user.getId()).size() == 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You cannot delete your only workspace"
            );
        }

        Workspace workspace = workspaceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Workspace not found"
                ));

        // Delete all projects and their associated issues first.
        projectService.listProjects(id, user.getId())
                .forEach(project ->
                        projectService.deleteProject(
                                id,
                                project.getId(),
                                user.getId()
                        )
                );

        // Delete workspace invitations and memberships.
        invitationRepository.deleteAllByWorkspaceId(id);
        membershipRepository.deleteAllByWorkspaceId(id);

        // Delete the workspace last.
        workspaceRepository.delete(workspace);
    }

    @GetMapping("/{id}/members")
    @Transactional(readOnly = true)
    public List<WorkspaceMemberResponse> getWorkspaceMembers(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {

        requireAuthenticatedUser(user);

        // Only workspace members can view the member list.
        getMembershipOrNotFound(id, user.getId());

        return membershipRepository.findAllByWorkspaceId(id)
                .stream()
                .map(membership -> {
                    User member = userRepository.findById(membership.getUserId())
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.INTERNAL_SERVER_ERROR,
                                    "Workspace member references a missing user"
                            ));

                    return new WorkspaceMemberResponse(
                            member.getId(),
                            member.getFullName(),
                            member.getEmail(),
                            membership.getRole()
                    );
                })
                .toList();
    }
    private void requireAuthenticatedUser(User user) {
        if (user == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }
    }

    private WorkspaceResponse toResponse(
            Workspace workspace,
            WorkspaceMembership membership) {

        return new WorkspaceResponse(
                workspace.getId(),
                workspace.getName(),
                membership.getRole(),
                workspace.getCreatedAt()
        );
    }

    public record WorkspaceResponse(
            Long id,
            String name,
            String role,
            Instant createdAt
    ) {}
}
