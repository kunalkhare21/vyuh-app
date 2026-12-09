
package com.vyuh.sprint;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.issue.activity.IssueActivityService;
import com.vyuh.issue.dto.IssueResponse;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Objects;

@Service
public class SprintService {

    private final SprintRepository sprintRepository;
    private final IssueRepository issueRepository;
    private final ProjectRepository projectRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final IssueActivityService activityService;
    private final SprintIssueHistoryRepository historyRepository;
    private final SprintIssueSnapshotRepository snapshotRepository;

    public SprintService(
            SprintRepository sprintRepository,
            IssueRepository issueRepository,
            ProjectRepository projectRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository,
            IssueActivityService activityService,
            SprintIssueHistoryRepository historyRepository,
            SprintIssueSnapshotRepository snapshotRepository) {

        this.sprintRepository = sprintRepository;
        this.issueRepository = issueRepository;
        this.projectRepository = projectRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
        this.activityService = activityService;
        this.historyRepository = historyRepository;
        this.snapshotRepository = snapshotRepository;
    }

    @Transactional(readOnly = true)
    public List<SprintResponse> listSprints(
            Long workspaceId, Long projectId, Long userId) {

        requireProjectAccess(workspaceId, projectId, userId);

        return sprintRepository
                .findAllByProjectIdOrderByCreatedAtDesc(projectId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SprintResponse createSprint(
            Long workspaceId,
            Long projectId,
            Long userId,
            CreateSprintRequest request) {

        requireProjectAccess(workspaceId, projectId, userId);
        validateDates(request.startDate(), request.endDate());

        Sprint sprint = new Sprint(
                projectId,
                request.name().trim(),
                normalizeGoal(request.goal()),
                request.startDate(),
                request.endDate(),
                userId
        );

        return toResponse(sprintRepository.save(sprint));
    }

    @Transactional
    public SprintResponse updateSprint(
            Long workspaceId,
            Long projectId,
            Long sprintId,
            Long userId,
            UpdateSprintRequest request) {

        requireProjectAccess(workspaceId, projectId, userId);

        Sprint sprint = requireSprint(projectId, sprintId);

        if ("COMPLETED".equals(sprint.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A completed sprint cannot be edited");
        }

        validateDates(request.startDate(), request.endDate());

        sprint.updateDetails(
                request.name().trim(),
                normalizeGoal(request.goal()),
                request.startDate(),
                request.endDate()
        );

        return toResponse(sprintRepository.save(sprint));
    }

    @Transactional
    public void deleteSprint(
            Long workspaceId,
            Long projectId,
            Long sprintId,
            Long userId) {

        requireProjectAccess(workspaceId, projectId, userId);

        Sprint sprint = requireSprintForUpdate(projectId, sprintId);

        if (!"FUTURE".equals(sprint.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only a future sprint can be deleted");
        }

        Project project = requireProject(workspaceId, projectId);

        List<Issue> issues =
                issueRepository.findAllByProjectIdAndSprintId(
                        projectId, sprintId);

        for (Issue issue : issues) {
            changeIssueSprint(
                    issue, project, userId, null, "SPRINT_DELETED");
        }

        sprintRepository.delete(sprint);
    }

    @Transactional
    public SprintResponse startSprint(
            Long workspaceId,
            Long projectId,
            Long sprintId,
            Long userId) {

        Project project =
                requireProjectForUpdate(workspaceId, projectId, userId);

        Sprint sprint = requireSprintForUpdate(projectId, sprintId);

        if (!"FUTURE".equals(sprint.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only a future sprint can be started");
        }

        if (sprintRepository.existsByProjectIdAndStatus(
                projectId, "ACTIVE")) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This project already has an active sprint");
        }

        if (sprint.getStartDate() == null
                || sprint.getEndDate() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sprint start date and end date are required");
        }

        validateDates(sprint.getStartDate(), sprint.getEndDate());

        List<Issue> issues =
                issueRepository.findAllByProjectIdAndSprintId(
                        projectId, sprintId);

        if (issues.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Add at least one issue before starting the sprint");
        }

        sprint.start();
        sprintRepository.save(sprint);

        for (Issue issue : issues) {
            saveSnapshot(
                    sprint.getId(),
                    issue,
                    project.getProjectKey(),
                    "COMMITTED"
            );

            recordHistory(
                    sprint.getId(),
                    issue,
                    project.getProjectKey(),
                    "SPRINT_COMMITTED",
                    userId
            );
        }

        return toResponse(sprint);
    }

    @Transactional
    public SprintResponse completeSprint(
            Long workspaceId,
            Long projectId,
            Long sprintId,
            Long userId) {

        Project project = requireProjectAccess(
                workspaceId, projectId, userId);

        Sprint sprint = requireSprintForUpdate(projectId, sprintId);

        if (!"ACTIVE".equals(sprint.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only an active sprint can be completed");
        }

        List<Issue> issues =
                issueRepository.findAllByProjectIdAndSprintId(
                        projectId, sprintId);

        for (Issue issue : issues) {
            saveSnapshot(
                    sprint.getId(),
                    issue,
                    project.getProjectKey(),
                    "COMPLETED"
            );

            recordHistory(
                    sprint.getId(),
                    issue,
                    project.getProjectKey(),
                    "SPRINT_COMPLETED",
                    userId
            );
        }

        sprint.complete();
        sprintRepository.save(sprint);

        for (Issue issue : issues) {
            if (!isDone(issue)) {
                changeIssueSprint(
                        issue,
                        project,
                        userId,
                        null,
                        "CARRIED_OVER"
                );
            }
        }

        return toResponse(sprint);
    }

    @Transactional(readOnly = true)
    public SprintReportResponse getSprintReport(
            Long workspaceId,
            Long projectId,
            Long sprintId,
            Long userId) {

        requireProjectAccess(workspaceId, projectId, userId);

        Sprint sprint = requireSprint(projectId, sprintId);

        List<SprintIssueSnapshot> committedSnapshots =
                snapshotRepository
                        .findAllBySprintIdAndSnapshotTypeOrderByIssueKeyAsc(
                                sprintId, "COMMITTED");

        List<SprintIssueSnapshot> completionSnapshots =
                snapshotRepository
                        .findAllBySprintIdAndSnapshotTypeOrderByIssueKeyAsc(
                                sprintId, "COMPLETED");

        List<SprintIssueHistory> history =
                historyRepository.findAllBySprintIdOrderByEventAtAscIdAsc(sprintId);

        List<SprintIssueSnapshot> completedSnapshots =
                completionSnapshots.stream()
                        .filter(snapshot ->
                                isDoneCategory(snapshot.getStatusCategory()))
                        .toList();

        List<Issue> liveSprintIssues =
                issueRepository.findAllByProjectIdAndSprintId(
                        projectId, sprintId);

        boolean sprintCompleted =
                "COMPLETED".equals(sprint.getStatus());

        List<Issue> liveCompletedIssues =
                liveSprintIssues.stream()
                        .filter(issue -> isDone(issue))
                        .toList();

        long completedIssueCount = sprintCompleted
                ? completedSnapshots.size()
                : liveCompletedIssues.size();

        BigDecimal completedPoints = sprintCompleted
                ? completedSnapshots.stream()
                        .map(snapshot -> snapshot.getStoryPoints() == null
                                ? BigDecimal.ZERO
                                : snapshot.getStoryPoints())
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                : liveCompletedIssues.stream()
                        .map(issue -> issue.getStoryPoints() == null
                                ? BigDecimal.ZERO
                                : issue.getStoryPoints())
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<SprintIssueHistory> carriedOverEvents =
                history.stream()
                        .filter(event ->
                                "CARRIED_OVER".equals(event.getEventType()))
                        .toList();

        List<SprintIssueHistory> scopeChangeEvents =
                history.stream()
                        .filter(event ->
                                "ADDED".equals(event.getEventType())
                                || "REMOVED".equals(event.getEventType())
                                || "MOVED_OUT".equals(event.getEventType()))
                        .toList();

        BigDecimal committedPoints = committedSnapshots.stream()
                .map(snapshot -> snapshot.getStoryPoints() == null
                        ? BigDecimal.ZERO
                        : snapshot.getStoryPoints())
                .reduce(BigDecimal.ZERO, BigDecimal::add);


        BigDecimal carriedOverPoints = carriedOverEvents.stream()
                .map(event -> event.getStoryPoints() == null
                        ? BigDecimal.ZERO
                        : event.getStoryPoints())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        boolean baselineAvailable = !committedSnapshots.isEmpty();

        BigDecimal completionPercentage = null;

        if (baselineAvailable) {
            if (committedPoints.signum() > 0) {
                completionPercentage = completedPoints
                        .multiply(BigDecimal.valueOf(100))
                        .divide(committedPoints, 2, RoundingMode.HALF_UP);
            } else if (!committedSnapshots.isEmpty()) {
                completionPercentage = BigDecimal.valueOf(
                                completedIssueCount)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(
                                BigDecimal.valueOf(committedSnapshots.size()),
                                2,
                                RoundingMode.HALF_UP);
            }
        }

        List<SprintReportResponse.IssueSnapshot> committedIssues =
                committedSnapshots.stream()
                        .map(snapshot ->
                                new SprintReportResponse.IssueSnapshot(
                                        snapshot.getIssueId(),
                                        snapshot.getIssueKey(),
                                        snapshot.getSummary(),
                                        snapshot.getIssueType(),
                                        snapshot.getPriority(),
                                        snapshot.getIssueStatus(),
                                        snapshot.getStoryPoints(),
                                        snapshot.getAssigneeId()))
                        .toList();

        List<SprintReportResponse.IssueSnapshot> completedIssues =
                sprintCompleted
                        ? completedSnapshots.stream()
                                .map(snapshot ->
                                        new SprintReportResponse.IssueSnapshot(
                                                snapshot.getIssueId(),
                                                snapshot.getIssueKey(),
                                                snapshot.getSummary(),
                                                snapshot.getIssueType(),
                                                snapshot.getPriority(),
                                                snapshot.getIssueStatus(),
                                                snapshot.getStoryPoints(),
                                                snapshot.getAssigneeId()))
                                .toList()
                        : liveCompletedIssues.stream()
                                .map(issue ->
                                        new SprintReportResponse.IssueSnapshot(
                                                issue.getId(),
                                                issue.getIssueKey(),
                                                issue.getSummary(),
                                                issue.getIssueType(),
                                                issue.getPriority(),
                                                issue.getStatus(),
                                                issue.getStoryPoints(),
                                                issue.getAssigneeId()))
                                .toList();

        List<SprintReportResponse.IssueHistoryEvent> scopeChanges =
                scopeChangeEvents.stream()
                        .map(this::toReportHistoryEvent)
                        .toList();

        List<SprintReportResponse.IssueHistoryEvent> carriedOverIssues =
                carriedOverEvents.stream()
                        .map(this::toReportHistoryEvent)
                        .toList();

        List<SprintReportResponse.DailyProgressPoint> dailyProgress =
                buildDailyProgress(sprint, committedSnapshots, history);

        return new SprintReportResponse(
                sprint.getId(),
                sprint.getName(),
                sprint.getStatus(),
                sprint.getGoal(),
                sprint.getStartDate(),
                sprint.getEndDate(),
                sprint.getStartedAt(),
                sprint.getCompletedAt(),
                baselineAvailable,
                committedSnapshots.size(),
                committedPoints,
                completedIssueCount,
                completedPoints,
                completionPercentage,
                carriedOverEvents.size(),
                carriedOverPoints,
                history.stream()
                        .filter(event -> "ADDED".equals(event.getEventType()))
                        .count(),
                history.stream()
                        .filter(event -> "REMOVED".equals(event.getEventType()))
                        .count(),
                history.stream()
                        .filter(event -> "MOVED_OUT".equals(event.getEventType()))
                        .count(),
                committedIssues,
                completedIssues,
                scopeChanges,
                carriedOverIssues,
                dailyProgress
        );
    }

    private SprintReportResponse.IssueHistoryEvent toReportHistoryEvent(
            SprintIssueHistory event) {

        return new SprintReportResponse.IssueHistoryEvent(
                event.getId(),
                event.getIssueId(),
                event.getIssueKey(),
                event.getSummary(),
                event.getEventType(),
                event.getIssueStatus(),
                event.getStoryPoints(),
                event.getActorUserId(),
                event.getEventAt()
        );
    }
    private List<SprintReportResponse.DailyProgressPoint> buildDailyProgress(
            Sprint sprint,
            List<SprintIssueSnapshot> committedSnapshots,
            List<SprintIssueHistory> history) {

        if (committedSnapshots.isEmpty() || sprint.getStartedAt() == null) {
            return List.of();
        }

        Instant startedAt = sprint.getStartedAt();
        Instant cutoff = sprint.getCompletedAt() == null
                ? Instant.now()
                : sprint.getCompletedAt();

        LocalDate startDate = sprint.getStartDate() != null
                ? sprint.getStartDate()
                : startedAt.atZone(ZoneOffset.UTC).toLocalDate();

        LocalDate endDate = sprint.getCompletedAt() != null
                ? sprint.getCompletedAt().atZone(ZoneOffset.UTC).toLocalDate()
                : LocalDate.now(ZoneOffset.UTC);

        if (sprint.getCompletedAt() == null && sprint.getEndDate() != null
                && endDate.isAfter(sprint.getEndDate())) {
            endDate = sprint.getEndDate();
        }

        if (endDate.isBefore(startDate)) {
            endDate = startDate;
        }

        Map<String, ProgressIssueState> issueStates = new HashMap<>();

        for (SprintIssueSnapshot snapshot : committedSnapshots) {
            issueStates.put(
                    snapshot.getIssueKey(),
                    new ProgressIssueState(
                            snapshot.getStoryPoints() == null
                                    ? BigDecimal.ZERO
                                    : snapshot.getStoryPoints(),
                            snapshot.getIssueStatus(),
                            snapshot.getStatusCategory()
                    )
            );
        }
        List<SprintIssueHistory> progressEvents = history.stream()
                .filter(event -> event.getEventAt() != null)
                .filter(event -> event.getEventAt().isAfter(startedAt))
                .filter(event -> !event.getEventAt().isAfter(cutoff))
                .toList();

        BigDecimal committedPoints = committedSnapshots.stream()
                .map(snapshot -> snapshot.getStoryPoints() == null
                        ? BigDecimal.ZERO
                        : snapshot.getStoryPoints())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<SprintReportResponse.DailyProgressPoint> dailyProgress =
                new ArrayList<>();

        int eventIndex = 0;

        for (LocalDate date = startDate;
                !date.isAfter(endDate);
                date = date.plusDays(1)) {

            while (eventIndex < progressEvents.size()) {
                SprintIssueHistory event = progressEvents.get(eventIndex);

                LocalDate eventDate = event.getEventAt()
                        .atZone(ZoneOffset.UTC)
                        .toLocalDate();

                if (eventDate.isAfter(date)) {
                    break;
                }

                String issueKey = event.getIssueKey();
                String eventType = event.getEventType();

                if ("ADDED".equals(eventType)) {
                    issueStates.put(
                            issueKey,
                            new ProgressIssueState(
                                    event.getStoryPoints() == null
                                            ? BigDecimal.ZERO
                                            : event.getStoryPoints(),
                                    event.getIssueStatus(),
                                        event.getStatusCategory()
                            )
                    );
                } else if ("REMOVED".equals(eventType)
                        || "MOVED_OUT".equals(eventType)) {
                    issueStates.remove(issueKey);
                } else if ("STATUS_CHANGED".equals(eventType)
                        || "STORY_POINTS_CHANGED".equals(eventType)) {

                    if (issueStates.containsKey(issueKey)) {
                        issueStates.put(
                                issueKey,
                                new ProgressIssueState(
                                        event.getStoryPoints() == null
                                                ? BigDecimal.ZERO
                                                : event.getStoryPoints(),
                                        event.getIssueStatus(),
                                event.getStatusCategory()
                                )
                        );
                    }
                }

                eventIndex++;
            }

            BigDecimal remainingPoints = BigDecimal.ZERO;
            BigDecimal completedPoints = BigDecimal.ZERO;
            BigDecimal totalScopePoints = BigDecimal.ZERO;

            for (ProgressIssueState state : issueStates.values()) {
                totalScopePoints = totalScopePoints.add(state.storyPoints());

                if (isDoneCategory(state.statusCategory())) {
                    completedPoints = completedPoints.add(state.storyPoints());
                } else {
                    remainingPoints = remainingPoints.add(state.storyPoints());
                }
            }

            BigDecimal idealRemainingPoints = null;

            if (sprint.getEndDate() != null) {
                long plannedDays = ChronoUnit.DAYS.between(
                        startDate, sprint.getEndDate());

                if (plannedDays > 0) {
                    long elapsedDays = ChronoUnit.DAYS.between(
                            startDate, date);

                    long remainingDays = Math.max(
                            0, plannedDays - elapsedDays);

                    idealRemainingPoints = committedPoints
                            .multiply(BigDecimal.valueOf(remainingDays))
                            .divide(
                                    BigDecimal.valueOf(plannedDays),
                                    2,
                                    RoundingMode.HALF_UP);
                } else {
                    idealRemainingPoints = date.isBefore(sprint.getEndDate())
                            ? committedPoints
                            : BigDecimal.ZERO;
                }
            }

            dailyProgress.add(
                    new SprintReportResponse.DailyProgressPoint(
                            date,
                            remainingPoints,
                            idealRemainingPoints,
                            completedPoints,
                            totalScopePoints
                    )
            );
        }

        return dailyProgress;
    }

    private record ProgressIssueState(
            BigDecimal storyPoints,
            String status,
            String statusCategory) {
    }

    @Transactional(readOnly = true)
    public List<IssueResponse> getBacklog(
            Long workspaceId, Long projectId, Long userId) {

        Project project = requireProjectAccess(
                workspaceId, projectId, userId);

        return issueRepository.findBacklogIssuesByProjectId(projectId)
                .stream()
                .filter(issue -> !"EPIC".equals(issue.getIssueType()))
                .map(issue -> toIssueResponse(issue, project))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<IssueResponse> getSprintIssues(
            Long workspaceId,
            Long projectId,
            Long sprintId,
            Long userId) {

        Project project = requireProjectAccess(
                workspaceId, projectId, userId);

        requireSprint(projectId, sprintId);

        return issueRepository
                .findAllByProjectIdAndSprintId(projectId, sprintId)
                .stream()
                .map(issue -> toIssueResponse(issue, project))
                .toList();
    }

    @Transactional
    public IssueResponse addIssueToSprint(
            Long workspaceId,
            Long projectId,
            Long sprintId,
            Long issueId,
            Long userId) {

        Project project = requireProjectAccess(
                workspaceId, projectId, userId);

        Sprint sprint = requireSprintForUpdate(projectId, sprintId);

        if ("COMPLETED".equals(sprint.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Issues cannot be added to a completed sprint");
        }

        Issue issue = requireIssue(projectId, issueId);

        if (issue.getSprintId() != null
                && !Objects.equals(issue.getSprintId(), sprintId)) {

            Sprint previousSprint =
                    requireSprint(projectId, issue.getSprintId());

            if ("COMPLETED".equals(previousSprint.getStatus())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Issues cannot be moved out of a completed sprint");
            }
        }

        changeIssueSprint(
                issue, project, userId, sprintId, "MOVED_OUT");

        return toIssueResponse(issue, project);
    }

    @Transactional
    public IssueResponse removeIssueFromSprint(
            Long workspaceId,
            Long projectId,
            Long sprintId,
            Long issueId,
            Long userId) {

        Project project = requireProjectAccess(
                workspaceId, projectId, userId);

        Sprint sprint = requireSprint(projectId, sprintId);

        if ("COMPLETED".equals(sprint.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Issues cannot be removed from a completed sprint");
        }

        Issue issue = requireIssue(projectId, issueId);

        if (!sprintId.equals(issue.getSprintId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This issue does not belong to the specified sprint");
        }

        changeIssueSprint(
                issue, project, userId, null, "REMOVED");

        return toIssueResponse(issue, project);
    }

    private void changeIssueSprint(
            Issue issue,
            Project project,
            Long userId,
            Long newSprintId,
            String oldSprintEventType) {

        Long oldSprintId = issue.getSprintId();

        if (Objects.equals(oldSprintId, newSprintId)) {
            return;
        }

        if (oldSprintId != null) {
            recordHistory(
                    oldSprintId,
                    issue,
                    project.getProjectKey(),
                    oldSprintEventType,
                    userId
            );
        }

        issue.assignToSprint(newSprintId);
        issueRepository.save(issue);

        if (newSprintId != null) {
            recordHistory(
                    newSprintId,
                    issue,
                    project.getProjectKey(),
                    "ADDED",
                    userId
            );
        }

        activityService.recordActivity(
                issue.getId(),
                userId,
                "ISSUE_FIELD_CHANGED",
                "sprintId",
                oldSprintId == null ? null : oldSprintId.toString(),
                newSprintId == null ? null : newSprintId.toString()
        );
    }

    private void recordHistory(
            Long sprintId,
            Issue issue,
            String projectKey,
            String eventType,
            Long userId) {

        historyRepository.save(
                new SprintIssueHistory(
                        sprintId,
                        issue,
                        projectKey,
                        eventType,
                        userId
                )
        );
    }

    private void saveSnapshot(
            Long sprintId,
            Issue issue,
            String projectKey,
            String snapshotType) {

        snapshotRepository.save(
                new SprintIssueSnapshot(
                        sprintId,
                        issue,
                        projectKey,
                        snapshotType
                )
        );
    }

    private Project requireProjectAccess(
            Long workspaceId, Long projectId, Long userId) {

        requireWorkspaceMembership(workspaceId, userId);

        return requireProject(workspaceId, projectId);
    }

    private Project requireProject(
            Long workspaceId, Long projectId) {

        return projectRepository
                .findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));
    }

    private Project requireProjectForUpdate(
            Long workspaceId, Long projectId, Long userId) {

        requireWorkspaceMembership(workspaceId, userId);

        return projectRepository
                .findByIdAndWorkspaceIdForUpdate(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));
    }

    private void requireWorkspaceMembership(
            Long workspaceId, Long userId) {

        if (!workspaceRepository.existsById(workspaceId)
                || !membershipRepository.existsByWorkspaceIdAndUserId(
                        workspaceId, userId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Workspace not found");
        }
    }

    private Sprint requireSprint(Long projectId, Long sprintId) {
        return sprintRepository.findByIdAndProjectId(sprintId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sprint not found"));
    }

    private Sprint requireSprintForUpdate(
            Long projectId, Long sprintId) {

        return sprintRepository
                .findByIdAndProjectIdForUpdate(sprintId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sprint not found"));
    }

    private Issue requireIssue(Long projectId, Long issueId) {
        return issueRepository.findByIdAndProjectId(issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Issue not found"));
    }

    private void validateDates(
            LocalDate startDate, LocalDate endDate) {

        if (startDate != null && endDate != null
                && !endDate.isAfter(startDate)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sprint end date must be after its start date");
        }
    }

    private String normalizeGoal(String goal) {
        return goal == null || goal.isBlank() ? null : goal.trim();
    }

    private boolean isDone(Issue issue) {
        if (issue.getWorkflowStatus() != null) {
            return isDoneCategory(issue.getWorkflowStatus().getCategory());
        }
        return "DONE".equals(issue.getStatus());
    }

    private boolean isDoneCategory(String statusCategory) {
        return "DONE".equals(statusCategory);
    }

    private SprintResponse toResponse(Sprint sprint) {

        long total;
        long completed;

        if ("COMPLETED".equals(sprint.getStatus())) {
            total = snapshotRepository.countBySprintIdAndSnapshotType(
                    sprint.getId(), "COMPLETED");

            completed =
                    snapshotRepository
                            .countBySprintIdAndSnapshotTypeAndStatusCategory(
                                    sprint.getId(),
                                    "COMPLETED",
                                    "DONE");
        } else {
            total = issueRepository.countBySprintId(sprint.getId());

            completed = issueRepository.countBySprintIdAndWorkflowStatusCategory(
                    sprint.getId(), "DONE");
        }

        return new SprintResponse(
                sprint.getId(),
                sprint.getProjectId(),
                sprint.getName(),
                sprint.getGoal(),
                sprint.getStatus(),
                sprint.getStartDate(),
                sprint.getEndDate(),
                sprint.getCreatedBy(),
                sprint.getStartedAt(),
                sprint.getCompletedAt(),
                sprint.getCreatedAt(),
                sprint.getUpdatedAt(),
                total,
                completed
        );
    }

    private IssueResponse toIssueResponse(
            Issue issue, Project project) {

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
}

