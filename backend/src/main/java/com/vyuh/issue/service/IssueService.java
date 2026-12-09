
package com.vyuh.issue.service;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.issue.activity.IssueActivityService;
import com.vyuh.notification.NotificationService;
import com.vyuh.issue.dto.ChangeIssueStatusRequest;
import com.vyuh.issue.dto.CreateIssueRequest;
import com.vyuh.issue.dto.IssueResponse;
import com.vyuh.issue.dto.UpdateIssueRequest;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.sprint.SprintRepository;
import com.vyuh.sprint.SprintIssueHistory;
import com.vyuh.sprint.SprintIssueHistoryRepository;
import com.vyuh.workflow.WorkflowStatus;
import com.vyuh.workflow.WorkflowTransition;
import com.vyuh.workflow.WorkflowApprovalRunRepository;
import com.vyuh.workflow.service.WorkflowTransitionPolicyService;
import com.vyuh.workflow.service.WorkflowService;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;
import com.vyuh.workspace.WorkspaceAdminPermission;
import com.vyuh.workspace.WorkspaceAdminPermissionRepository;
import com.vyuh.workspace.WorkspaceMembership;

import jakarta.persistence.EntityManager;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class IssueService {

    private final IssueRepository issueRepository;
    private final ProjectRepository projectRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final WorkspaceAdminPermissionRepository permissionRepository;
    private final UserRepository userRepository;
    private final IssueActivityService activityService;
    private final EntityManager entityManager;
    private final SprintRepository sprintRepository;
    private final SprintIssueHistoryRepository sprintHistoryRepository;
    private final WorkflowService workflowService;
    private final WorkflowTransitionPolicyService transitionPolicyService;
    private final WorkflowApprovalRunRepository approvalRunRepository;
    private final NotificationService notificationService;

    public IssueService(
            IssueRepository issueRepository,
            ProjectRepository projectRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository,
            WorkspaceAdminPermissionRepository permissionRepository,
            UserRepository userRepository,
            IssueActivityService activityService,
            EntityManager entityManager,
            SprintRepository sprintRepository,
            SprintIssueHistoryRepository sprintHistoryRepository,
            WorkflowService workflowService,
            WorkflowTransitionPolicyService transitionPolicyService,
            WorkflowApprovalRunRepository approvalRunRepository,
            NotificationService notificationService) {

        this.issueRepository = issueRepository;
        this.projectRepository = projectRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
        this.permissionRepository = permissionRepository;
        this.userRepository = userRepository;
        this.activityService = activityService;
        this.entityManager = entityManager;
        this.sprintRepository = sprintRepository;
        this.sprintHistoryRepository = sprintHistoryRepository;
        this.workflowService = workflowService;
        this.transitionPolicyService = transitionPolicyService;
        this.approvalRunRepository = approvalRunRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<IssueResponse> listIssues(
            Long workspaceId,
            Long projectId,
            Long userId) {

        requireWorkspaceMembership(workspaceId, userId);
        Project project = requireProject(workspaceId, projectId);

        return issueRepository
                .findAllByProjectIdOrderByIssueNumberAsc(projectId)
                .stream()
                .map(issue -> toResponse(issue, project))
                .toList();
    }

    @Transactional(readOnly = true)
    public IssueResponse getIssue(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId) {

        requireWorkspaceMembership(workspaceId, userId);
        Project project = requireProject(workspaceId, projectId);
        Issue issue = requireIssue(projectId, issueId);
        return toResponse(issue, project);
    }

    @Transactional(readOnly = true)
    public List<IssueResponse> listWorkspaceIssues(
            Long workspaceId,
            Long userId) {

        requireWorkspaceMembership(workspaceId, userId);
        List<Project> projects = projectRepository
                .findAllByWorkspaceIdOrderByCreatedAtDesc(workspaceId);

        return projects.stream()
                .flatMap(project -> issueRepository
                        .findAllByProjectIdOrderByIssueNumberAsc(project.getId())
                        .stream()
                        .map(issue -> toResponse(issue, project)))
                .sorted(Comparator.comparing(
                        IssueResponse::updatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<IssueResponse> searchIssues(
            Long workspaceId,
            Long projectId,
            Long userId,
            String query,
            String status,
            String priority,
            String issueType) {

        requireWorkspaceMembership(workspaceId, userId);
        Project project = requireProject(workspaceId, projectId);

        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        String normalizedStatus = status == null || status.isBlank() ? null : status.trim().toUpperCase(Locale.ROOT);
        String normalizedPriority = priority == null || priority.isBlank() ? null : priority.trim().toUpperCase(Locale.ROOT);
        String normalizedIssueType = issueType == null || issueType.isBlank() ? null : issueType.trim().toUpperCase(Locale.ROOT);

        return issueRepository
                .findAllByProjectIdOrderByIssueNumberAsc(projectId)
                .stream()
                .filter(issue -> {
                    if (!normalizedQuery.isBlank()) {
                        String haystack = String.join(" ",
                                issue.getIssueKey(),
                                issue.getSummary(),
                                issue.getDescription() == null ? "" : issue.getDescription(),
                                issue.getIssueType(),
                                issue.getPriority(),
                                issue.getStatus());

                        if (!haystack.toLowerCase(Locale.ROOT).contains(normalizedQuery)) {
                            return false;
                        }
                    }

                    if (normalizedStatus != null && !normalizedStatus.equalsIgnoreCase(issue.getStatus())) {
                        return false;
                    }

                    if (normalizedPriority != null && !normalizedPriority.equalsIgnoreCase(issue.getPriority())) {
                        return false;
                    }

                    if (normalizedIssueType != null && !normalizedIssueType.equalsIgnoreCase(issue.getIssueType())) {
                        return false;
                    }

                    return true;
                })
                .map(issue -> toResponse(issue, project))
                .toList();
    }

    @Transactional
    public IssueResponse createIssue(
            Long workspaceId,
            Long projectId,
            Long reporterId,
            CreateIssueRequest request) {

        requireWorkspaceMembership(workspaceId, reporterId);

        Project project = projectRepository
                .findByIdAndWorkspaceIdForUpdate(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));

        validateAssignee(workspaceId, request.assigneeId());

        validateAgileDetails(
                projectId,
                request.issueType().name(),
                request.epicId(),
                request.parentIssueId(),
                request.storyPoints(),
                null
        );

        Long nextIssueNumber =
                issueRepository.findMaxIssueNumberByProjectId(projectId) + 1;

        String description = normalizeDescription(request.description());
        String acceptanceCriteria =
                normalizeDescription(request.acceptanceCriteria());
        String backlogRank = normalizeBacklogRank(request.backlogRank());

        WorkflowStatus initialWorkflowStatus =
                workflowService.getInitialStatusForProject(project.getId());

        Issue issue = new Issue(
                project.getId(),
                nextIssueNumber,
                request.summary().trim(),
                description,
                request.issueType().name(),
                "OPEN",
                request.priority().name(),
                reporterId,
                request.assigneeId()
        );

        issue.assignWorkflowStatus(initialWorkflowStatus);

        issue.updateAgileDetails(
                request.epicId(),
                request.parentIssueId(),
                request.storyPoints(),
                acceptanceCriteria,
                backlogRank
        );

        if (request.startDate() != null || request.dueDate() != null) {
            validateScheduleDates(request.startDate(), request.dueDate());
            issue.updateScheduleDates(request.startDate(), request.dueDate());
        }

        Issue savedIssue = issueRepository.save(issue);

        activityService.recordActivity(
                savedIssue.getId(),
                reporterId,
                "ISSUE_CREATED",
                null,
                null,
                project.getProjectKey() + "-" + savedIssue.getIssueNumber()
        );
        notificationService.notifyAssignment(
                workspaceId,
                projectId,
                savedIssue.getId(),
                reporterId,
                savedIssue.getAssigneeId());

        return toResponse(savedIssue, project);
    }

    @Transactional
    public IssueResponse updateIssue(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId,
            UpdateIssueRequest request) {

        requireWorkspaceMembership(workspaceId, userId);
        Project project = requireProject(workspaceId, projectId);
        Issue issue = requireIssue(projectId, issueId);

        validateAssignee(workspaceId, request.assigneeId());

        validateAgileDetails(
                projectId,
                request.issueType().name(),
                request.epicId(),
                request.parentIssueId(),
                request.storyPoints(),
                issueId
        );
        validateExistingChildren(issueId, request.issueType().name());

        String newSummary = request.summary().trim();
        String newDescription = normalizeDescription(request.description());
        String newIssueType = request.issueType().name();
        String newPriority = request.priority().name();
        Long newAssigneeId = request.assigneeId();

        Long newEpicId = request.epicId();
        Long newParentIssueId = request.parentIssueId();
        Long oldAssigneeId = issue.getAssigneeId();
        BigDecimal oldStoryPoints = issue.getStoryPoints();
        BigDecimal newStoryPoints = request.storyPoints();
        String newAcceptanceCriteria =
                normalizeDescription(request.acceptanceCriteria());
        String newBacklogRank = normalizeBacklogRank(request.backlogRank());

        boolean scheduleProvided =
                request.startDate() != null || request.dueDate() != null;
        LocalDate nextStartDate = scheduleProvided
                ? request.startDate()
                : issue.getStartDate();
        LocalDate nextDueDate = scheduleProvided
                ? request.dueDate()
                : issue.getDueDate();
        if (scheduleProvided) {
            validateScheduleDates(nextStartDate, nextDueDate);
        }

        boolean changed =
                !Objects.equals(issue.getSummary(), newSummary)
                || !Objects.equals(issue.getDescription(), newDescription)
                || !Objects.equals(issue.getIssueType(), newIssueType)
                || !Objects.equals(issue.getPriority(), newPriority)
                || !Objects.equals(issue.getAssigneeId(), newAssigneeId)
                || !Objects.equals(issue.getEpicId(), newEpicId)
                || !Objects.equals(issue.getParentIssueId(), newParentIssueId)
                || !Objects.equals(issue.getStoryPoints(), newStoryPoints)
                || !Objects.equals(issue.getAcceptanceCriteria(), newAcceptanceCriteria)
                || !Objects.equals(issue.getBacklogRank(), newBacklogRank)
                || (scheduleProvided && (
                        !Objects.equals(issue.getStartDate(), nextStartDate)
                        || !Objects.equals(issue.getDueDate(), nextDueDate)));

        recordIfChanged(
                issue.getId(), userId, "summary",
                issue.getSummary(), newSummary);

        recordIfChanged(
                issue.getId(), userId, "description",
                issue.getDescription(), newDescription);

        recordIfChanged(
                issue.getId(), userId, "issueType",
                issue.getIssueType(), newIssueType);

        recordIfChanged(
                issue.getId(), userId, "priority",
                issue.getPriority(), newPriority);

        recordIfChanged(
                issue.getId(), userId, "assigneeId",
                issue.getAssigneeId(), newAssigneeId);

        recordIfChanged(
                issue.getId(), userId, "epicId",
                issue.getEpicId(), newEpicId);

        recordIfChanged(
                issue.getId(), userId, "parentIssueId",
                issue.getParentIssueId(), newParentIssueId);

        recordIfChanged(
                issue.getId(), userId, "storyPoints",
                issue.getStoryPoints(), newStoryPoints);

        recordIfChanged(
                issue.getId(), userId, "acceptanceCriteria",
                issue.getAcceptanceCriteria(), newAcceptanceCriteria);

        recordIfChanged(
                issue.getId(), userId, "backlogRank",
                issue.getBacklogRank(), newBacklogRank);
                

        issue.updateDetails(
                newSummary,
                newDescription,
                newIssueType,
                newPriority,
                newAssigneeId
        );

        issue.updateAgileDetails(
                newEpicId,
                newParentIssueId,
                newStoryPoints,
                newAcceptanceCriteria,
                newBacklogRank
        );

        if (scheduleProvided) {
            issue.updateScheduleDates(nextStartDate, nextDueDate);
        }

        if (changed) {
            issueRepository.saveAndFlush(issue);
            entityManager.refresh(issue);

            if (!Objects.equals(oldStoryPoints, newStoryPoints)) {
                recordSprintProgressEvent(issue, project, userId, "STORY_POINTS_CHANGED");
            }
            if (!Objects.equals(oldAssigneeId, newAssigneeId)) {
                notificationService.notifyAssignment(
                        workspaceId, projectId, issueId, userId, newAssigneeId);
            }
            notificationService.notifyIssueUpdated(
                    workspaceId, projectId, issueId, userId, "Issue details changed");
        }

        return toResponse(issue, project);
    }

    @Transactional
    public IssueResponse changeIssueStatus(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId,
            ChangeIssueStatusRequest request) {
        return changeIssueStatus(
                workspaceId, projectId, issueId, userId, request, userId, false);
    }

    @Transactional
    public IssueResponse applyApprovedTransition(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId,
            Long requestedBy,
            String targetStatus) {
        return changeIssueStatus(
                workspaceId,
                projectId,
                issueId,
                userId,
                new ChangeIssueStatusRequest(targetStatus),
                requestedBy,
                true
        );
    }

    private IssueResponse changeIssueStatus(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId,
            ChangeIssueStatusRequest request,
            Long policyUserId,
            boolean approvalCompleted) {
        requireWorkspaceMembership(workspaceId, userId);
        Project project = requireProject(workspaceId, projectId);
        Issue issue = issueRepository.findByIdAndProjectIdForUpdate(
                        issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Issue not found"));

        String oldStatus = issue.getStatus();
        String newStatus = request.status().trim().toUpperCase(Locale.ROOT);

        if (!Objects.equals(oldStatus, newStatus)) {

            WorkflowStatus currentWorkflowStatus =
                    issue.getWorkflowStatus();

            WorkflowStatus targetWorkflowStatus =
                    workflowService.getActiveStatusForProject(
                            projectId,
                            newStatus
                    );

            WorkflowTransition transition = workflowService.validateTransition(
                    currentWorkflowStatus,
                    targetWorkflowStatus
            );

            WorkspaceMembership policyMembership = membershipRepository
                    .findByWorkspaceIdAndUserId(workspaceId, policyUserId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "The approval requester is no longer a workspace member"
                    ));

            transitionPolicyService.validate(
                    transition,
                    issue,
                    policyMembership.getRole()
            );

            if (!approvalCompleted
                    && (transitionPolicyService.hasApprovalStages(transition)
                    || approvalRunRepository.existsByIssueIdAndStatus(
                            issueId, "PENDING"))) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This transition requires the configured approval workflow");
            }

            activityService.recordActivity(
                    issue.getId(),
                    userId,
                    "ISSUE_STATUS_CHANGED",
                    "status",
                    oldStatus,
                    newStatus
            );

            issue.assignWorkflowStatus(targetWorkflowStatus);

            issueRepository.saveAndFlush(issue);
            entityManager.refresh(issue);

            recordSprintProgressEvent(
                    issue, project, userId, "STATUS_CHANGED");
            notificationService.notifyIssueUpdated(
                    workspaceId,
                    projectId,
                    issueId,
                    userId,
                    "Issue status changed to " + newStatus);
        }

        return toResponse(issue, project);
    }
        private void validateExistingChildren(
                Long issueId,
                String newIssueType) {

        boolean hasSubTasks =
                issueRepository.existsByParentIssueId(issueId);

        boolean hasEpicChildren =
                issueRepository.existsByEpicId(issueId);

        if (hasEpicChildren && !"EPIC".equals(newIssueType)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "This issue has Epic-linked issues and cannot be changed from EPIC type."
                );
        }

        if (hasSubTasks
                && !List.of("STORY", "TASK", "BUG").contains(newIssueType)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "This issue has Sub-tasks and must remain a Story, Task, or Bug."
                );
        }
        }

    private void validateAgileDetails(
            Long projectId,
            String issueType,
            Long epicId,
            Long parentIssueId,
            BigDecimal storyPoints,
            Long currentIssueId) {

        if ("EPIC".equals(issueType)) {
            if (epicId != null || parentIssueId != null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "An Epic cannot have another Epic or parent issue."
                );
            }
        }

        if ("SUB_TASK".equals(issueType)) {
            if (epicId != null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A Sub-task cannot be directly assigned to an Epic. It inherits its Epic from its parent."
                );
            }

            if (parentIssueId == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A Sub-task must have a parent issue."
                );
            }
        } else if (parentIssueId != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only Sub-tasks can have a parent issue."
            );
        }

        if (currentIssueId != null
                && currentIssueId.equals(parentIssueId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "An issue cannot be its own parent."
            );
        }

        if (epicId != null) {
            Issue epic = requireIssue(projectId, epicId);

            if (!"EPIC".equals(epic.getIssueType())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "The selected Epic must be an issue of type EPIC."
                );
            }

            if (currentIssueId != null
                    && currentIssueId.equals(epicId)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "An issue cannot be its own Epic."
                );
            }
        }

        if (parentIssueId != null) {
            Issue parent = requireIssue(projectId, parentIssueId);

            if (!List.of("STORY", "TASK", "BUG")
                    .contains(parent.getIssueType())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A Sub-task parent must be a Story, Task, or Bug."
                );
            }
        }
    }

    private void recordIfChanged(
            Long issueId,
            Long actorId,
            String fieldName,
            Object oldValue,
            Object newValue) {

        if (Objects.equals(oldValue, newValue)) {
            return;
        }

        activityService.recordActivity(
                issueId,
                actorId,
                "ISSUE_FIELD_CHANGED",
                fieldName,
                oldValue == null ? null : oldValue.toString(),
                newValue == null ? null : newValue.toString()
        );
    }

    @Transactional
    public void deleteIssue(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId) {

        requireWorkspaceMembership(workspaceId, userId);
        requireProject(workspaceId, projectId);

        WorkspaceMembership membership = membershipRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Workspace membership not found."
                ));

        String role = membership.getRole();

        if ("ADMIN".equalsIgnoreCase(role)) {

            boolean canDeleteIssues = permissionRepository
                    .findByWorkspaceId(workspaceId)
                    .map(WorkspaceAdminPermission::canDeleteIssues)
                    .orElse(false);

            if (!canDeleteIssues) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not have permission to delete issues."
                );
            }

        } else if (!"OWNER".equalsIgnoreCase(role)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have permission to delete issues."
            );
        }

        Issue issue = requireIssue(projectId, issueId);

        issueRepository.delete(issue);
    }

    private void validateAssignee(Long workspaceId, Long assigneeId) {
        if (assigneeId != null
                && (!userRepository.existsById(assigneeId)
                || !membershipRepository.existsByWorkspaceIdAndUserId(
                        workspaceId, assigneeId))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Assignee must be a member of this workspace");
        }
    }

    private String normalizeDescription(String description) {
        return description == null || description.isBlank()
                ? null
                : description.trim();
    }

    private String normalizeBacklogRank(String backlogRank) {
        return backlogRank == null || backlogRank.isBlank()
                ? null
                : backlogRank.trim();
    }

    private Issue requireIssue(Long projectId, Long issueId) {
        return issueRepository
                .findByIdAndProjectId(issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Issue not found"));
    }

    private void recordSprintProgressEvent(
            Issue issue,
            Project project,
            Long userId,
            String eventType) {

        Long sprintId = issue.getSprintId();

        if (sprintId == null
                || !sprintRepository.findByIdAndStatus(
                        sprintId, "ACTIVE").isPresent()) {
            return;
        }

        sprintHistoryRepository.save(
                new SprintIssueHistory(
                        sprintId,
                        issue,
                        project.getProjectKey(),
                        eventType,
                        userId
                )
        );
    }
    private IssueResponse toResponse(Issue issue, Project project) {
        return new IssueResponse(
                issue.getId(),
                issue.getProjectId(),
                project.getProjectKey() + "-" + issue.getIssueNumber(),
                issue.getSummary(),
                issue.getDescription(),
                issue.getIssueType(),
                issue.getStatus(),
                issue.getPriority(),
                issue.getReporterId(),
                issue.getAssigneeId(),
                issue.getCreatedAt(),
                issue.getUpdatedAt(),
                issue.getEpicId(),
                issue.getParentIssueId(),
                issue.getStoryPoints(),
                issue.getAcceptanceCriteria(),
                issue.getBacklogRank(),
                issue.getSprintId(),
                issue.getFixVersionId(),
                issue.getAffectedVersionId(),
                issue.getStartDate(),
                issue.getDueDate()
        );
    }

    private void requireWorkspaceMembership(Long workspaceId, Long userId) {
        if (!workspaceRepository.existsById(workspaceId)
                || !membershipRepository.existsByWorkspaceIdAndUserId(
                        workspaceId, userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Workspace not found");
        }
    }

    private Project requireProject(Long workspaceId, Long projectId) {
        return projectRepository
                .findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));
    }

    private void validateScheduleDates(LocalDate startDate, LocalDate dueDate) {
        if (startDate != null && dueDate != null && dueDate.isBefore(startDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Due date cannot be earlier than start date");
        }
    }
}


