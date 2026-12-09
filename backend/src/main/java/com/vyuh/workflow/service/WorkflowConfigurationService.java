package com.vyuh.workflow.service;

import com.vyuh.issue.IssueRepository;
import com.vyuh.project.ProjectRepository;
import com.vyuh.workflow.ProjectWorkflow;
import com.vyuh.workflow.ProjectWorkflowRepository;
import com.vyuh.workflow.WorkflowStatus;
import com.vyuh.workflow.WorkflowStatusRepository;
import com.vyuh.workflow.WorkflowTransition;
import com.vyuh.workflow.WorkflowTransitionRepository;
import com.vyuh.workflow.dto.WorkflowTransitionRulesRequest;
import com.vyuh.workflow.dto.WorkflowTransitionRulesResponse;
import com.vyuh.workflow.dto.CreateWorkflowStatusRequest;
import com.vyuh.workflow.dto.UpdateWorkflowStatusRequest;
import com.vyuh.workflow.dto.WorkflowConfigurationResponse;
import com.vyuh.workflow.dto.WorkflowStatusResponse;
import com.vyuh.workflow.dto.WorkflowTransitionRequest;
import com.vyuh.workflow.dto.WorkflowTransitionResponse;
import com.vyuh.workspace.WorkspaceAdminPermissionRepository;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class WorkflowConfigurationService {

    private static final Set<String> ALLOWED_CATEGORIES =
            Set.of("TODO", "IN_PROGRESS", "DONE");

    private static final Pattern STATUS_KEY_PATTERN =
            Pattern.compile("[A-Z][A-Z0-9_]{0,39}");

    private final ProjectRepository projectRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final WorkspaceAdminPermissionRepository permissionRepository;
    private final ProjectWorkflowRepository workflowRepository;
    private final WorkflowStatusRepository statusRepository;
    private final WorkflowTransitionRepository transitionRepository;
    private final IssueRepository issueRepository;
    private final WorkflowTransitionPolicyService transitionPolicyService;

    public WorkflowConfigurationService(
            ProjectRepository projectRepository,
            WorkspaceMembershipRepository membershipRepository,
            WorkspaceAdminPermissionRepository permissionRepository,
            ProjectWorkflowRepository workflowRepository,
            WorkflowStatusRepository statusRepository,
            WorkflowTransitionRepository transitionRepository,
            IssueRepository issueRepository,
            WorkflowTransitionPolicyService transitionPolicyService) {

        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.permissionRepository = permissionRepository;
        this.workflowRepository = workflowRepository;
        this.statusRepository = statusRepository;
        this.transitionRepository = transitionRepository;
        this.issueRepository = issueRepository;
        this.transitionPolicyService = transitionPolicyService;
    }

    @Transactional(readOnly = true)
    public WorkflowConfigurationResponse getConfiguration(
            Long workspaceId,
            Long projectId,
            Long userId) {

        requireProjectAccess(workspaceId, projectId, userId);

        ProjectWorkflow workflow = requireWorkflow(projectId);

        List<WorkflowStatusResponse> statuses =
                statusRepository
                        .findAllByWorkflowIdOrderByPositionAsc(workflow.getId())
                        .stream()
                        .map(this::toStatusResponse)
                        .toList();

        List<WorkflowTransitionResponse> transitions =
                transitionRepository
                        .findAllByWorkflowIdOrderByIdAsc(workflow.getId())
                        .stream()
                        .map(this::toTransitionResponse)
                        .toList();

        return new WorkflowConfigurationResponse(
                workflow.getId(),
                projectId,
                workflow.getName(),
                workflow.getDescription(),
                workflow.isDefaultWorkflow(),
                statuses,
                transitions
        );
    }

    @Transactional
    public WorkflowStatusResponse createStatus(
            Long workspaceId,
            Long projectId,
            Long userId,
            CreateWorkflowStatusRequest request) {

        requireConfigurationPermission(workspaceId, projectId, userId);

        ProjectWorkflow workflow = requireWorkflow(projectId);

        String statusKey = normalizeStatusKey(request.statusKey());
        String category = normalizeCategory(request.category());

        if (statusRepository.existsByWorkflowIdAndStatusKey(
                workflow.getId(), statusKey)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A workflow status with this key already exists");
        }

        if (request.initial()) {
            clearInitialStatus(workflow.getId());
        }

        WorkflowStatus status = new WorkflowStatus(
                workflow.getId(),
                statusKey,
                request.name().trim(),
                category,
                request.position(),
                request.initial(),
                true
        );

        return toStatusResponse(statusRepository.save(status));
    }

    @Transactional
    public WorkflowStatusResponse updateStatus(
            Long workspaceId,
            Long projectId,
            Long userId,
            Long statusId,
            UpdateWorkflowStatusRequest request) {

        requireConfigurationPermission(workspaceId, projectId, userId);

        ProjectWorkflow workflow = requireWorkflow(projectId);
        WorkflowStatus status = requireStatus(workflow.getId(), statusId);

        status.updateConfiguration(
                request.name(),
                normalizeCategory(request.category()),
                request.position()
        );

        return toStatusResponse(statusRepository.save(status));
    }

    @Transactional
    public WorkflowStatusResponse changeStatusActive(
            Long workspaceId,
            Long projectId,
            Long userId,
            Long statusId,
            boolean active) {

        requireConfigurationPermission(workspaceId, projectId, userId);

        ProjectWorkflow workflow = requireWorkflow(projectId);
        WorkflowStatus status = requireStatus(workflow.getId(), statusId);

        if (!active) {
            if (status.isInitial()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Select another initial status before deactivating this status");
            }

            if (issueRepository.countByWorkflowStatusId(statusId) > 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This status is assigned to existing issues and cannot be deactivated");
            }
        }

        status.changeActive(active);

        return toStatusResponse(statusRepository.save(status));
    }

    @Transactional
    public WorkflowStatusResponse setInitialStatus(
            Long workspaceId,
            Long projectId,
            Long userId,
            Long statusId) {

        requireConfigurationPermission(workspaceId, projectId, userId);

        ProjectWorkflow workflow = requireWorkflow(projectId);
        WorkflowStatus selected = requireStatus(workflow.getId(), statusId);

        if (!selected.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An inactive status cannot be the initial status");
        }

        clearInitialStatus(workflow.getId());
        selected.changeInitial(true);

        return toStatusResponse(statusRepository.save(selected));
    }

    @Transactional
    public WorkflowTransitionResponse saveTransition(
            Long workspaceId,
            Long projectId,
            Long userId,
            WorkflowTransitionRequest request) {

        requireConfigurationPermission(workspaceId, projectId, userId);

        ProjectWorkflow workflow = requireWorkflow(projectId);

        if (request.fromStatusId().equals(request.toStatusId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A workflow transition must connect two different statuses");
        }

        WorkflowStatus from = requireStatus(
                workflow.getId(), request.fromStatusId());

        WorkflowStatus to = requireStatus(
                workflow.getId(), request.toStatusId());

        if (!from.isActive() || !to.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Transitions can only connect active statuses");
        }

        WorkflowTransition transition = transitionRepository
                .findByWorkflowIdAndFromStatusIdAndToStatusId(
                        workflow.getId(),
                        from.getId(),
                        to.getId()
                )
                .orElseGet(() -> new WorkflowTransition(
                        workflow.getId(),
                        from.getId(),
                        to.getId(),
                        request.name().trim(),
                        request.enabled()
                ));

        transition.updateConfiguration(
                request.name(),
                request.enabled()
        );

        return toTransitionResponse(
                transitionRepository.save(transition));
    }

    @Transactional
    public WorkflowTransitionRulesResponse saveTransitionRules(
            Long workspaceId,
            Long projectId,
            Long userId,
            Long transitionId,
            WorkflowTransitionRulesRequest request) {

        requireConfigurationPermission(workspaceId, projectId, userId);

        ProjectWorkflow workflow = requireWorkflow(projectId);

        WorkflowTransition transition = transitionRepository
                .findByIdAndWorkflowId(transitionId, workflow.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Workflow transition not found"));

        transitionPolicyService.saveRules(
                transition,
                request.allowedRoles(),
                request.conditions(),
                request.validators(),
                request.requireAssignee(),
                request.requireAcceptanceCriteria(),
                request.requireStoryPoints()
        );

        if (request.approvalStages() != null) {
            request.approvalStages().stream()
                    .map(stage -> stage.approverUserId())
                    .filter(java.util.Objects::nonNull)
                    .filter(approverId -> !membershipRepository
                            .existsByWorkspaceIdAndUserId(
                                    workspaceId, approverId))
                    .findFirst()
                    .ifPresent(approverId -> {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Approval assignees must be members of this workspace");
                    });
            transitionPolicyService.saveApprovalStages(
                    transition,
                    request.approvalStages());
        }

        return transitionPolicyService.getRulesResponse(transition);
    }
    private void clearInitialStatus(Long workflowId) {
        statusRepository
                .findAllByWorkflowIdOrderByPositionAsc(workflowId)
                .stream()
                .filter(WorkflowStatus::isInitial)
                .forEach(status -> {
                    status.changeInitial(false);
                    statusRepository.save(status);
                });
    }

    private void requireProjectAccess(
            Long workspaceId,
            Long projectId,
            Long userId) {

        membershipRepository.findByWorkspaceIdAndUserId(
                workspaceId, userId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You are not a member of this workspace"));

        projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"));
    }

    private void requireConfigurationPermission(
            Long workspaceId,
            Long projectId,
            Long userId) {

        requireProjectAccess(workspaceId, projectId, userId);

        WorkspaceMembership membership =
                membershipRepository.findByWorkspaceIdAndUserId(
                        workspaceId, userId
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not a member of this workspace"));

        if ("OWNER".equalsIgnoreCase(membership.getRole())) {
            return;
        }

        if ("ADMIN".equalsIgnoreCase(membership.getRole())) {
            boolean allowed = permissionRepository
                    .findByWorkspaceId(workspaceId)
                    .map(permission ->
                            permission.canManageProjectSettings())
                    .orElse(false);

            if (allowed) {
                return;
            }
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You do not have permission to manage project workflows");
    }

    private ProjectWorkflow requireWorkflow(Long projectId) {
        return workflowRepository.findByProjectId(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Project workflow is not configured"));
    }

    private WorkflowStatus requireStatus(
            Long workflowId,
            Long statusId) {

        return statusRepository.findByIdAndWorkflowId(
                statusId, workflowId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Workflow status not found"));
    }

    private String normalizeStatusKey(String key) {
        String normalized = key == null
                ? ""
                : key.trim().toUpperCase(Locale.ROOT);

        if (!STATUS_KEY_PATTERN.matcher(normalized).matches()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Status key must start with a letter and contain only letters, numbers, or underscores");
        }

        return normalized;
    }

    private String normalizeCategory(String category) {
        String normalized = category == null
                ? ""
                : category.trim().toUpperCase(Locale.ROOT);

        if (!ALLOWED_CATEGORIES.contains(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Status category must be TODO, IN_PROGRESS, or DONE");
        }

        return normalized;
    }

    private WorkflowStatusResponse toStatusResponse(
            WorkflowStatus status) {

        return new WorkflowStatusResponse(
                status.getId(),
                status.getStatusKey(),
                status.getName(),
                status.getCategory(),
                status.getPosition(),
                status.isInitial(),
                status.isActive(),
                status.getCreatedAt()
        );
    }

    private WorkflowTransitionResponse toTransitionResponse(
            WorkflowTransition transition) {

        return new WorkflowTransitionResponse(
                transition.getId(),
                transition.getFromStatusId(),
                transition.getToStatusId(),
                transition.getName(),
                transition.isEnabled(),
                transition.getCreatedAt(),
                transitionPolicyService.getRulesResponse(transition)
        );
    }
}