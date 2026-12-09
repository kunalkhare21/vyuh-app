package com.vyuh.workload;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.sprint.Sprint;
import com.vyuh.sprint.SprintRepository;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class WorkloadService {

    private static final int DEFAULT_MEMBER_CAPACITY_MINUTES = 40 * 60;
    private static final int STORY_POINTS_TO_MINUTES = 480;

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final ProjectRepository projectRepository;
    private final IssueRepository issueRepository;
    private final UserRepository userRepository;
    private final SprintRepository sprintRepository;

    public WorkloadService(
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository,
            ProjectRepository projectRepository,
            IssueRepository issueRepository,
            UserRepository userRepository,
            SprintRepository sprintRepository) {
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
        this.projectRepository = projectRepository;
        this.issueRepository = issueRepository;
        this.userRepository = userRepository;
        this.sprintRepository = sprintRepository;
    }

    @Transactional(readOnly = true)
    public WorkloadOverviewResponse getOverview(
            Long workspaceId,
            Long userId,
            Long projectId,
            Long sprintId,
            Long memberId,
            LocalDate fromDate,
            LocalDate toDate) {

        requireWorkspaceMembership(workspaceId, userId);

        if (memberId != null && !membershipRepository.existsByWorkspaceIdAndUserId(workspaceId, memberId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Member not found in this workspace"
            );
        }

        List<Project> projectScope = getProjectScope(workspaceId, projectId);
        List<Issue> issues = getIssuesForScope(projectScope, sprintId, memberId, fromDate, toDate);

        Map<Long, Sprint> sprintMap = findSprintsForIssues(issues);
        List<WorkspaceMembership> memberships = membershipRepository.findAllByWorkspaceId(workspaceId);
        List<WorkloadOverviewResponse.WorkloadMemberSummary> summaries = new ArrayList<>();

        for (WorkspaceMembership membership : memberships) {
            User user = userRepository.findById(membership.getUserId()).orElse(null);
            if (user == null) {
                continue;
            }

            List<Issue> memberIssues = issues.stream()
                    .filter(issue -> issue.getAssigneeId() != null
                            && issue.getAssigneeId().equals(membership.getUserId()))
                    .toList();

            summaries.add(buildMemberSummary(
                    membership,
                    user,
                    memberIssues,
                    sprintMap,
                    DEFAULT_MEMBER_CAPACITY_MINUTES
            ));
        }

        summaries.sort(Comparator.comparing(WorkloadOverviewResponse.WorkloadMemberSummary::fullName));

        List<WorkloadOverviewResponse.WorkloadMemberSummary> overloaded = summaries.stream()
                .filter(summary -> "OVERLOADED".equals(summary.workloadStatus()))
                .toList();

        List<WorkloadOverviewResponse.WorkloadMemberSummary> underutilized = summaries.stream()
                .filter(summary -> "UNDERUTILIZED".equals(summary.workloadStatus()))
                .toList();

        long totalEstimatedMinutes = summaries.stream()
                .mapToLong(WorkloadOverviewResponse.WorkloadMemberSummary::estimatedMinutes)
                .sum();
        long capacityMinutes = summaries.size() * DEFAULT_MEMBER_CAPACITY_MINUTES;
        double teamUtilizationPercent = capacityMinutes == 0 ? 0.0 : (totalEstimatedMinutes / (double) capacityMinutes) * 100.0;

        int overdueIssues = issues.stream()
                .filter(issue -> isOverdue(issue, sprintMap))
                .toList()
                .size();
        int blockedIssues = issues.stream()
                .filter(this::isBlockedIssue)
                .toList()
                .size();
        BigDecimal totalStoryPoints = issues.stream()
                .map(Issue::getStoryPoints)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        String periodLabel = buildPeriodLabel(projectId, sprintId, memberId, fromDate, toDate);

        return new WorkloadOverviewResponse(
                workspaceId,
                projectId,
                sprintId,
                memberId,
                periodLabel,
                summaries.size(),
                issues.size(),
                totalStoryPoints,
                totalEstimatedMinutes,
                capacityMinutes,
                teamUtilizationPercent,
                overdueIssues,
                blockedIssues,
                summaries,
                overloaded,
                underutilized
        );
    }

    private List<Project> getProjectScope(Long workspaceId, Long projectId) {
        if (projectId != null) {
            return List.of(projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Project not found in this workspace"
                    )));
        }

        return projectRepository.findAllByWorkspaceIdOrderByCreatedAtDesc(workspaceId);
    }

    private List<Issue> getIssuesForScope(
            List<Project> projectScope,
            Long sprintId,
            Long memberId,
            LocalDate fromDate,
            LocalDate toDate) {

        List<Issue> issues = new ArrayList<>();

        for (Project project : projectScope) {
            issues.addAll(issueRepository.findAllByProjectIdOrderByIssueNumberAsc(project.getId()));
        }

        if (sprintId != null) {
            issues = issues.stream()
                    .filter(issue -> Objects.equals(issue.getSprintId(), sprintId))
                    .toList();
        }

        if (memberId != null) {
            issues = issues.stream()
                    .filter(issue -> issue.getAssigneeId() != null
                            && issue.getAssigneeId().equals(memberId))
                    .toList();
        }

        if (fromDate != null) {
            Instant fromInstant = fromDate.atStartOfDay(ZoneOffset.UTC).toInstant();
            issues = issues.stream()
                    .filter(issue -> issue.getUpdatedAt() != null && !issue.getUpdatedAt().isBefore(fromInstant))
                    .toList();
        }

        if (toDate != null) {
            Instant toInstant = toDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
            issues = issues.stream()
                    .filter(issue -> issue.getUpdatedAt() == null || !issue.getUpdatedAt().isAfter(toInstant))
                    .toList();
        }

        return issues;
    }

    private Map<Long, Sprint> findSprintsForIssues(List<Issue> issues) {
        Set<Long> sprintIds = issues.stream()
                .map(Issue::getSprintId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        if (sprintIds.isEmpty()) {
            return Map.of();
        }

        return sprintRepository.findAllById(sprintIds)
                .stream()
                .collect(Collectors.toMap(Sprint::getId, Function.identity()));
    }

    private WorkloadOverviewResponse.WorkloadMemberSummary buildMemberSummary(
            WorkspaceMembership membership,
            User user,
            List<Issue> memberIssues,
            Map<Long, Sprint> sprintMap,
            int capacityMinutes) {

        BigDecimal storyPoints = memberIssues.stream()
                .map(Issue::getStoryPoints)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long estimatedMinutes = memberIssues.stream()
                .map(Issue::getStoryPoints)
                .filter(Objects::nonNull)
                .mapToLong(points -> Math.round(points.doubleValue() * STORY_POINTS_TO_MINUTES))
                .sum();

        int completedIssueCount = (int) memberIssues.stream()
                .filter(issue -> "DONE".equalsIgnoreCase(issue.getStatus()))
                .count();

        int blockedIssueCount = (int) memberIssues.stream()
                .filter(this::isBlockedIssue)
                .count();

        int overdueIssueCount = (int) memberIssues.stream()
                .filter(issue -> isOverdue(issue, sprintMap))
                .count();

        double loadPercent = (estimatedMinutes / (double) capacityMinutes) * 100.0d;
        String workloadStatus = loadPercent > 100.0d
                ? "OVERLOADED"
                : loadPercent < 40.0d
                        ? "UNDERUTILIZED"
                        : "BALANCED";

        return new WorkloadOverviewResponse.WorkloadMemberSummary(
                membership.getUserId(),
                user.getFullName(),
                user.getEmail(),
                membership.getRole(),
                memberIssues.size(),
                storyPoints,
                estimatedMinutes,
                completedIssueCount,
                blockedIssueCount,
                overdueIssueCount,
                Math.round(loadPercent),
                workloadStatus
        );
    }

    private boolean isBlockedIssue(Issue issue) {
        String status = issue.getStatus();
        if (status == null) {
            return false;
        }

        String normalized = status.trim().toUpperCase(Locale.ROOT);
        return normalized.contains("BLOCKED")
                || normalized.contains("ON_HOLD")
                || normalized.contains("WAITING")
                || normalized.contains("HOLD");
    }

    private boolean isOverdue(Issue issue, Map<Long, Sprint> sprintMap) {
        if (issue == null || issue.getStatus() == null) {
            return false;
        }

        if ("DONE".equalsIgnoreCase(issue.getStatus())) {
            return false;
        }

        Long sprintId = issue.getSprintId();
        if (sprintId == null) {
            return false;
        }

        Sprint sprint = sprintMap.get(sprintId);
        if (sprint == null || sprint.getEndDate() == null) {
            return false;
        }

        LocalDate endDate = sprint.getEndDate();
        return !endDate.isAfter(LocalDate.now());
    }

    private void requireWorkspaceMembership(Long workspaceId, Long userId) {
        if (!workspaceRepository.existsById(workspaceId)
                || !membershipRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Workspace not found"
            );
        }
    }

    private String buildPeriodLabel(Long projectId, Long sprintId, Long memberId, LocalDate fromDate, LocalDate toDate) {
        StringBuilder label = new StringBuilder();

        if (projectId != null) {
            label.append("Project ").append(projectId);
        } else {
            label.append("Workspace");
        }

        if (sprintId != null) {
            label.append(" / Sprint ").append(sprintId);
        }

        if (memberId != null) {
            label.append(" / Member ").append(memberId);
        }

        if (fromDate != null || toDate != null) {
            label.append(" / ")
                    .append(fromDate == null ? "all" : fromDate)
                    .append(" to ")
                    .append(toDate == null ? "now" : toDate);
        }

        return label.toString();
    }
}
