package com.vyuh.workflow;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.issue.activity.IssueActivityService;
import com.vyuh.issue.dto.IssueResponse;
import com.vyuh.issue.service.IssueService;
import com.vyuh.notification.NotificationService;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workflow.dto.WorkflowApprovalActionRequest;
import com.vyuh.workflow.dto.WorkflowApprovalRunResponse;
import com.vyuh.workflow.dto.WorkflowApprovalStageResponse;
import com.vyuh.workflow.dto.WorkflowApprovalStepResponse;
import com.vyuh.workflow.service.WorkflowTransitionPolicyService;
import com.vyuh.workflow.service.WorkflowService;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class WorkflowApprovalService {

    private final ProjectRepository projectRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final ProjectWorkflowRepository workflowRepository;
    private final WorkflowTransitionRepository transitionRepository;
    private final WorkflowStatusRepository statusRepository;
    private final WorkflowService workflowService;
    private final WorkflowTransitionPolicyService policyService;
    private final IssueRepository issueRepository;
    private final WorkflowApprovalRunRepository runRepository;
    private final WorkflowApprovalStepRepository stepRepository;
    private final IssueActivityService activityService;
    private final UserRepository userRepository;
    private final IssueService issueService;
    private final NotificationService notificationService;

    public WorkflowApprovalService(
            ProjectRepository projectRepository,
            WorkspaceMembershipRepository membershipRepository,
            ProjectWorkflowRepository workflowRepository,
            WorkflowTransitionRepository transitionRepository,
            WorkflowStatusRepository statusRepository,
            WorkflowService workflowService,
            WorkflowTransitionPolicyService policyService,
            IssueRepository issueRepository,
            WorkflowApprovalRunRepository runRepository,
            WorkflowApprovalStepRepository stepRepository,
            IssueActivityService activityService,
            UserRepository userRepository,
            IssueService issueService,
            NotificationService notificationService) {
        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.workflowRepository = workflowRepository;
        this.transitionRepository = transitionRepository;
        this.statusRepository = statusRepository;
        this.workflowService = workflowService;
        this.policyService = policyService;
        this.issueRepository = issueRepository;
        this.runRepository = runRepository;
        this.stepRepository = stepRepository;
        this.activityService = activityService;
        this.userRepository = userRepository;
        this.issueService = issueService;
        this.notificationService = notificationService;
    }

    @Transactional
    public WorkflowApprovalRunResponse requestApproval(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long transitionId,
            Long userId) {
        WorkspaceMembership membership = requireIssueAccess(
                workspaceId, projectId, issueId, userId);
        Issue issue = issueRepository.findByIdAndProjectIdForUpdate(
                        issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Issue not found"));
        ProjectWorkflow workflow = requireWorkflow(projectId);
        WorkflowTransition transition = transitionRepository
                .findByIdAndWorkflowId(transitionId, workflow.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Workflow transition not found"));

        WorkflowStatus target = statusRepository
                .findByIdAndWorkflowId(transition.getToStatusId(), workflow.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Workflow transition target status is unavailable"));

        if (!Objects.equals(
                issue.getWorkflowStatus().getId(),
                transition.getFromStatusId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Issue status no longer matches this workflow transition");
        }
        workflowService.validateTransition(issue.getWorkflowStatus(), target);
        policyService.validate(transition, issue, membership.getRole());

        var transitionRules = policyService.getRulesResponse(transition);
        List<WorkflowApprovalStageResponse> stages =
                transitionRules == null
                        ? List.of()
                        : transitionRules.approvalStages();
        if (stages.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This transition does not require approval");
        }
        if (runRepository.existsByIssueIdAndStatus(issueId, "PENDING")) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An approval workflow is already pending for this issue");
        }

        WorkflowApprovalRun run = runRepository.saveAndFlush(
                new WorkflowApprovalRun(
                        workspaceId,
                        projectId,
                        issueId,
                        transition.getId(),
                        transition.getName(),
                        issue.getStatus(),
                        target.getStatusKey(),
                        userId
                ));
        for (WorkflowApprovalStageResponse stage : stages) {
            stepRepository.save(new WorkflowApprovalStep(
                    run.getId(),
                    stage.stageOrder(),
                    stage.name(),
                    stage.approverRole(),
                    stage.approverUserId(),
                    stage.stageOrder() == 1 ? "PENDING" : "NOT_STARTED"
            ));
        }
        activityService.recordActivity(
                issueId,
                userId,
                "WORKFLOW_APPROVAL_REQUESTED",
                "transition",
                issue.getStatus(),
                transition.getName()
        );
        WorkflowApprovalStageResponse firstStage = stages.stream()
                .min(java.util.Comparator.comparingInt(
                        WorkflowApprovalStageResponse::stageOrder))
                .orElseThrow();
        notificationService.notifyApprovalStage(
                workspaceId,
                projectId,
                issueId,
                userId,
                firstStage.approverUserId(),
                firstStage.approverRole(),
                firstStage.name());
        return toResponse(run, userId, membership.getRole());
    }

    @Transactional(readOnly = true)
    public List<WorkflowApprovalRunResponse> listApprovals(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId) {
        WorkspaceMembership membership = requireIssueAccess(
                workspaceId, projectId, issueId, userId);
        requireIssue(projectId, issueId);
        return runRepository
                .findAllByIssueIdOrderByCreatedAtDescIdDesc(issueId)
                .stream()
                .map(run -> toResponse(run, userId, membership.getRole()))
                .toList();
    }

    @Transactional
    public WorkflowApprovalRunResponse approve(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long runId,
            Long userId,
            WorkflowApprovalActionRequest request) {
        return act(workspaceId, projectId, issueId, runId, userId,
                request == null ? null : request.comment(), true);
    }

    @Transactional
    public WorkflowApprovalRunResponse reject(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long runId,
            Long userId,
            WorkflowApprovalActionRequest request) {
        return act(workspaceId, projectId, issueId, runId, userId,
                request == null ? null : request.comment(), false);
    }

    private WorkflowApprovalRunResponse act(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long runId,
            Long userId,
            String comment,
            boolean approve) {
        WorkspaceMembership membership = requireIssueAccess(
                workspaceId, projectId, issueId, userId);
        WorkflowApprovalRun run = runRepository
                .findByIdAndProjectIdForUpdate(runId, projectId)
                .filter(item -> Objects.equals(item.getIssueId(), issueId)
                        && Objects.equals(item.getWorkspaceId(), workspaceId))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Workflow approval not found"));

        if (!"PENDING".equals(run.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This approval workflow is no longer pending");
        }

        WorkflowApprovalStep step = stepRepository
                .findByRunIdAndStageOrder(
                        run.getId(), run.getCurrentStageOrder())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "The current approval stage is unavailable"));
        if (!"PENDING".equals(step.getStatus())
                || !isAssignedTo(step, userId, membership.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not assigned to the current approval stage");
        }

        String normalizedComment = comment == null ? null : comment.trim();
        if (!approve && (normalizedComment == null
                || normalizedComment.isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A comment is required when rejecting an approval");
        }
        if (normalizedComment != null && normalizedComment.length() > 2000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Approval comments cannot exceed 2000 characters");
        }

        step.act(approve ? "APPROVED" : "REJECTED", userId, normalizedComment);
        stepRepository.save(step);
        Issue issue = requireIssue(projectId, issueId);
        activityService.recordActivity(
                issueId,
                userId,
                approve ? "WORKFLOW_APPROVAL_APPROVED" : "WORKFLOW_APPROVAL_REJECTED",
                "approvalStage",
                step.getStageName(),
                normalizedComment == null || normalizedComment.isBlank()
                        ? step.getStatus()
                        : step.getStatus() + ": " + normalizedComment
        );
        notificationService.notifyApprovalDecision(
                workspaceId,
                projectId,
                issueId,
                userId,
                run.getRequestedBy(),
                approve,
                step.getStageName());

        if (!approve) {
            run.complete("REJECTED");
        } else {
            List<WorkflowApprovalStep> steps =
                    stepRepository.findAllByRunIdOrderByStageOrderAsc(runId);
            WorkflowApprovalStep next = steps.stream()
                    .filter(item -> item.getStageOrder() > step.getStageOrder())
                    .findFirst()
                    .orElse(null);
            if (next == null) {
                if (!Objects.equals(issue.getStatus(), run.getFromStatusKey())) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Issue status changed while approval was pending");
                }
                IssueResponse transitioned = issueService.applyApprovedTransition(
                        workspaceId,
                        projectId,
                        issueId,
                        userId,
                        run.getRequestedBy(),
                        run.getToStatusKey()
                );
                run.complete("APPROVED");
                activityService.recordActivity(
                        issueId,
                        userId,
                        "WORKFLOW_TRANSITION_APPROVED",
                        "status",
                        run.getFromStatusKey(),
                        transitioned.status()
                );
            } else {
                next.activate();
                stepRepository.save(next);
                run.advanceTo(next.getStageOrder());
                notificationService.notifyApprovalStage(
                        workspaceId,
                        projectId,
                        issueId,
                        userId,
                        next.getApproverUserId(),
                        next.getApproverRole(),
                        next.getStageName());
            }
        }

        runRepository.save(run);
        return toResponse(run, userId, membership.getRole());
    }

    private WorkspaceMembership requireIssueAccess(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId) {
        WorkspaceMembership membership = membershipRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not a member of this workspace"));
        projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));
        requireIssue(projectId, issueId);
        return membership;
    }

    private Issue requireIssue(Long projectId, Long issueId) {
        return issueRepository.findByIdAndProjectId(issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Issue not found"));
    }

    private ProjectWorkflow requireWorkflow(Long projectId) {
        return workflowRepository.findByProjectId(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Project workflow is not configured"));
    }

    private boolean isAssignedTo(
            WorkflowApprovalStep step,
            Long userId,
            String role) {
        return step.getApproverUserId() != null
                ? Objects.equals(step.getApproverUserId(), userId)
                : step.getApproverRole() != null
                        && step.getApproverRole().equalsIgnoreCase(role);
    }

    private WorkflowApprovalRunResponse toResponse(
            WorkflowApprovalRun run,
            Long currentUserId,
            String currentUserRole) {
        User requester = userRepository.findById(run.getRequestedBy())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Approval requester no longer exists"));
        List<WorkflowApprovalStepResponse> steps = stepRepository
                .findAllByRunIdOrderByStageOrderAsc(run.getId())
                .stream()
                .map(step -> toStepResponse(step, run, currentUserId,
                        currentUserRole))
                .toList();
        return new WorkflowApprovalRunResponse(
                run.getId(),
                run.getIssueId(),
                run.getTransitionName(),
                run.getFromStatusKey(),
                run.getToStatusKey(),
                run.getStatus(),
                run.getCurrentStageOrder(),
                run.getRequestedBy(),
                requester.getFullName(),
                run.getCreatedAt(),
                run.getCompletedAt(),
                steps
        );
    }

    private WorkflowApprovalStepResponse toStepResponse(
            WorkflowApprovalStep step,
            WorkflowApprovalRun run,
            Long currentUserId,
            String currentUserRole) {
        String approverName = step.getApproverUserId() == null
                ? null
                : userRepository.findById(step.getApproverUserId())
                        .map(User::getFullName)
                        .orElse(null);
        String actorName = step.getActedBy() == null
                ? null
                : userRepository.findById(step.getActedBy())
                        .map(User::getFullName)
                        .orElse(null);
        return new WorkflowApprovalStepResponse(
                step.getId(),
                step.getStageOrder(),
                step.getStageName(),
                step.getApproverRole(),
                step.getApproverUserId(),
                approverName,
                step.getStatus(),
                step.getActedBy(),
                actorName,
                step.getComment(),
                step.getActedAt(),
                "PENDING".equals(run.getStatus())
                        && step.getStageOrder() == run.getCurrentStageOrder()
                        && isAssignedTo(step, currentUserId, currentUserRole)
        );
    }
}
