package com.vyuh.planning;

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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.vyuh.planning.PlanningResponses.EpicRoadmapItem;
import static com.vyuh.planning.PlanningResponses.IssueDependencyResponse;
import static com.vyuh.planning.PlanningResponses.ReleaseVersionResponse;
import static com.vyuh.planning.PlanningResponses.SprintCapacityResponse;
import static com.vyuh.planning.PlanningResponses.SprintMemberCapacityResponse;

@Service
public class PlanningService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final ProjectRepository projectRepository;
    private final IssueRepository issueRepository;
    private final ReleaseVersionRepository releaseRepository;
    private final IssueDependencyRepository dependencyRepository;
    private final SprintRepository sprintRepository;
    private final SprintMemberCapacityRepository capacityRepository;
    private final UserRepository userRepository;

    public PlanningService(
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository,
            ProjectRepository projectRepository,
            IssueRepository issueRepository,
            ReleaseVersionRepository releaseRepository,
            IssueDependencyRepository dependencyRepository,
            SprintRepository sprintRepository,
            SprintMemberCapacityRepository capacityRepository,
            UserRepository userRepository) {
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
        this.projectRepository = projectRepository;
        this.issueRepository = issueRepository;
        this.releaseRepository = releaseRepository;
        this.dependencyRepository = dependencyRepository;
        this.sprintRepository = sprintRepository;
        this.capacityRepository = capacityRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ReleaseVersionResponse> listVersions(Long workspaceId, Long projectId, Long userId) {
        requireProjectAccess(workspaceId, projectId, userId);
        List<Issue> issues = issueRepository.findAllByProjectIdOrderByIssueNumberAsc(projectId);
        return releaseRepository.findAllByProjectIdOrderByReleaseDateAscIdAsc(projectId).stream()
                .map(release -> toReleaseResponse(release, issues))
                .toList();
    }

    @Transactional
    public ReleaseVersionResponse createVersion(
            Long workspaceId,
            Long projectId,
            Long userId,
            ReleaseVersionRequest request) {
        requireProjectAccess(workspaceId, projectId, userId);
        String version = normalizeRequired(request.version(), "Version is required");
        if (releaseRepository.existsByProjectIdAndVersion(projectId, version)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This version already exists in the project");
        }

        ReleaseVersion release = new ReleaseVersion(
                projectId,
                normalizeRequired(request.name(), "Release name is required"),
                version,
                normalizeText(request.description()),
                request.releaseDate(),
                normalizeReleaseStatus(request.status()),
                userId
        );
        ReleaseVersion saved = releaseRepository.save(release);
        return toReleaseResponse(saved, issueRepository.findAllByProjectIdOrderByIssueNumberAsc(projectId));
    }

    @Transactional
    public ReleaseVersionResponse updateVersion(
            Long workspaceId,
            Long projectId,
            Long versionId,
            Long userId,
            ReleaseVersionRequest request) {
        requireProjectAccess(workspaceId, projectId, userId);
        ReleaseVersion release = requireVersion(projectId, versionId);
        String version = normalizeRequired(request.version(), "Version is required");
        if (releaseRepository.existsByProjectIdAndVersionAndIdNot(projectId, version, versionId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This version already exists in the project");
        }

        release.update(
                normalizeRequired(request.name(), "Release name is required"),
                version,
                normalizeText(request.description()),
                request.releaseDate(),
                normalizeReleaseStatus(request.status())
        );
        ReleaseVersion saved = releaseRepository.save(release);
        return toReleaseResponse(saved, issueRepository.findAllByProjectIdOrderByIssueNumberAsc(projectId));
    }

    @Transactional
    public void deleteVersion(Long workspaceId, Long projectId, Long versionId, Long userId) {
        requireProjectAccess(workspaceId, projectId, userId);
        ReleaseVersion release = requireVersion(projectId, versionId);
        boolean assigned = issueRepository.findAllByProjectIdOrderByIssueNumberAsc(projectId).stream()
                .anyMatch(issue -> Objects.equals(issue.getFixVersionId(), versionId)
                        || Objects.equals(issue.getAffectedVersionId(), versionId));
        if (assigned) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Remove this version from issues before deleting it"
            );
        }
        releaseRepository.delete(release);
    }

    @Transactional(readOnly = true)
    public List<EpicRoadmapItem> getEpicRoadmap(Long workspaceId, Long projectId, Long userId) {
        Project project = requireProjectAccess(workspaceId, projectId, userId);
        List<Issue> issues = issueRepository.findAllByProjectIdOrderByIssueNumberAsc(projectId);
        Map<Long, List<Issue>> directChildren = new HashMap<>();
        issues.stream()
                .filter(issue -> issue.getEpicId() != null)
                .forEach(issue -> directChildren.computeIfAbsent(issue.getEpicId(), ignored -> new ArrayList<>()).add(issue));

        return issues.stream()
                .filter(issue -> "EPIC".equals(issue.getIssueType()))
                .map(epic -> {
                    List<Issue> children = directChildren.getOrDefault(epic.getId(), List.of());
                    Set<Long> childIds = new HashSet<>();
                    children.forEach(child -> childIds.add(child.getId()));
                    List<Issue> epicIssues = new ArrayList<>(children);
                    issues.stream()
                            .filter(issue -> issue.getParentIssueId() != null
                                    && childIds.contains(issue.getParentIssueId()))
                            .forEach(epicIssues::add);

                    LocalDate startDate = epic.getStartDate();
                    LocalDate dueDate = epic.getDueDate();
                    for (Issue child : epicIssues) {
                        if (child.getStartDate() != null
                                && (startDate == null || child.getStartDate().isBefore(startDate))) {
                            startDate = child.getStartDate();
                        }
                        if (child.getDueDate() != null
                                && (dueDate == null || child.getDueDate().isAfter(dueDate))) {
                            dueDate = child.getDueDate();
                        }
                    }

                    List<Issue> completed = epicIssues.stream().filter(this::isCompleted).toList();
                    return new EpicRoadmapItem(
                            epic.getId(),
                            project.getProjectKey() + "-" + epic.getIssueNumber(),
                            epic.getSummary(),
                            startDate,
                            dueDate,
                            epicIssues.size(),
                            completed.size(),
                            sumStoryPoints(epicIssues),
                            sumStoryPoints(completed)
                    );
                })
                .sorted(Comparator.comparing(EpicRoadmapItem::startDate, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(EpicRoadmapItem::dueDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<com.vyuh.issue.dto.IssueResponse> filterIssues(
            Long workspaceId,
            Long projectId,
            Long userId,
            Long epicId,
            Long sprintId,
            Long releaseId,
            String status) {
        Project project = requireProjectAccess(workspaceId, projectId, userId);
        if (epicId != null) {
            Issue epic = requireIssue(projectId, epicId);
            if (!"EPIC".equals(epic.getIssueType())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Epic filter must reference an Epic issue");
            }
        }
        if (sprintId != null) {
            requireSprint(projectId, sprintId);
        }
        if (releaseId != null) {
            requireVersion(projectId, releaseId);
        }
        String normalizedStatus = status == null || status.isBlank()
                ? null
                : status.trim().toUpperCase(Locale.ROOT);

        List<Issue> projectIssues = issueRepository.findAllByProjectIdOrderByIssueNumberAsc(projectId);
        Map<Long, Issue> issuesById = new HashMap<>();
        projectIssues.forEach(issue -> issuesById.put(issue.getId(), issue));
        return projectIssues.stream()
                .filter(issue -> epicId == null || belongsToEpic(issue, epicId, issuesById))
                .filter(issue -> sprintId == null || Objects.equals(issue.getSprintId(), sprintId))
                .filter(issue -> releaseId == null || Objects.equals(issue.getFixVersionId(), releaseId))
                .filter(issue -> normalizedStatus == null || normalizedStatus.equalsIgnoreCase(issue.getStatus()))
                .map(issue -> toIssueResponse(issue, project))
                .toList();
    }

    private boolean belongsToEpic(Issue issue, Long epicId, Map<Long, Issue> issuesById) {
        if (Objects.equals(issue.getId(), epicId) || Objects.equals(issue.getEpicId(), epicId)) {
            return true;
        }
        Issue parent = issue.getParentIssueId() == null ? null : issuesById.get(issue.getParentIssueId());
        return parent != null && Objects.equals(parent.getEpicId(), epicId);
    }

    @Transactional
    public List<com.vyuh.issue.dto.IssueResponse> reorderBacklog(
            Long workspaceId,
            Long projectId,
            Long userId,
            List<Long> issueIds) {
        Project project = requireProjectAccess(workspaceId, projectId, userId);
        if (issueIds == null || issueIds.stream().anyMatch(Objects::isNull)
                || new HashSet<>(issueIds).size() != issueIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Backlog order contains invalid or duplicate issue IDs");
        }

        List<Issue> backlog = issueRepository.findBacklogIssuesByProjectId(projectId).stream()
                .filter(issue -> !"EPIC".equals(issue.getIssueType()))
                .toList();
        Set<Long> expectedIds = backlog.stream().map(Issue::getId).collect(java.util.stream.Collectors.toSet());
        if (issueIds.size() != expectedIds.size() || !expectedIds.equals(new HashSet<>(issueIds))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Backlog order must include every current backlog issue exactly once"
            );
        }

        Map<Long, Issue> backlogById = new HashMap<>();
        backlog.forEach(issue -> backlogById.put(issue.getId(), issue));
        List<Issue> reordered = new ArrayList<>();
        for (int i = 0; i < issueIds.size(); i++) {
            Issue issue = backlogById.get(issueIds.get(i));
            issue.updateAgileDetails(
                    issue.getEpicId(),
                    issue.getParentIssueId(),
                    issue.getStoryPoints(),
                    issue.getAcceptanceCriteria(),
                    String.format(Locale.ROOT, "%010d", (i + 1L) * 1000L)
            );
            reordered.add(issue);
        }
        issueRepository.saveAll(reordered);
        return reordered.stream().map(issue -> toIssueResponse(issue, project)).toList();
    }

    @Transactional
    public com.vyuh.issue.dto.IssueResponse updateIssuePlanning(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId,
            IssuePlanningRequest request) {
        Project project = requireProjectAccess(workspaceId, projectId, userId);
        Issue issue = requireIssue(projectId, issueId);
        validateDateRange(request.startDate(), request.dueDate());
        validateVersion(projectId, request.fixVersionId());
        validateVersion(projectId, request.affectedVersionId());
        issue.updatePlanningDetails(
                request.fixVersionId(),
                request.affectedVersionId(),
                request.startDate(),
                request.dueDate()
        );
        return toIssueResponse(issueRepository.save(issue), project);
    }

    @Transactional(readOnly = true)
    public List<IssueDependencyResponse> listDependencies(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId) {
        Project project = requireProjectAccess(workspaceId, projectId, userId);
        requireIssue(projectId, issueId);
        return dependencyRepository.findAllByProjectId(projectId).stream()
                .filter(link -> Objects.equals(link.getSourceIssueId(), issueId)
                        || Objects.equals(link.getTargetIssueId(), issueId))
                .map(link -> toDependencyResponse(link, issueId, project))
                .toList();
    }

    @Transactional
    public IssueDependencyResponse createDependency(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId,
            IssueDependencyRequest request) {
        Project project = requireProjectAccess(workspaceId, projectId, userId);
        requireIssue(projectId, issueId);
        Issue linkedIssue = requireIssue(projectId, request.linkedIssueId());
        if (Objects.equals(issueId, request.linkedIssueId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An issue cannot be linked to itself");
        }

        String requestedType = request.linkType().trim().toUpperCase(Locale.ROOT);
        Long sourceId = "BLOCKED_BY".equals(requestedType) ? linkedIssue.getId() : issueId;
        Long targetId = "BLOCKED_BY".equals(requestedType) ? issueId : linkedIssue.getId();
        String persistedType = "RELATES_TO".equals(requestedType) ? "RELATES_TO" : "BLOCKS";
        if ("RELATES_TO".equals(persistedType) && sourceId > targetId) {
            Long swap = sourceId;
            sourceId = targetId;
            targetId = swap;
        }

        if (dependencyRepository.existsBySourceIssueIdAndTargetIssueIdAndLinkType(
                sourceId, targetId, persistedType)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This issue relationship already exists");
        }
        if ("BLOCKS".equals(persistedType) && createsBlockingCycle(projectId, sourceId, targetId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This blocking relationship would create a cycle");
        }

        IssueDependency saved = dependencyRepository.save(
                new IssueDependency(projectId, sourceId, targetId, persistedType, userId)
        );
        return toDependencyResponse(saved, issueId, project);
    }

    @Transactional
    public void deleteDependency(Long workspaceId, Long projectId, Long dependencyId, Long userId) {
        requireProjectAccess(workspaceId, projectId, userId);
        IssueDependency dependency = dependencyRepository.findByIdAndProjectId(dependencyId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Issue relationship not found"));
        dependencyRepository.delete(dependency);
    }

    @Transactional(readOnly = true)
    public SprintCapacityResponse getSprintCapacity(
            Long workspaceId,
            Long projectId,
            Long sprintId,
            Long userId) {
        requireProjectAccess(workspaceId, projectId, userId);
        Sprint sprint = requireSprint(projectId, sprintId);
        return buildSprintCapacity(workspaceId, sprint);
    }

    @Transactional
    public SprintCapacityResponse updateSprintCapacity(
            Long workspaceId,
            Long projectId,
            Long sprintId,
            Long userId,
            SprintCapacityRequest request) {
        requireProjectAccess(workspaceId, projectId, userId);
        Sprint sprint = requireSprint(projectId, sprintId);
        if ("COMPLETED".equals(sprint.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Capacity cannot be changed for a completed sprint");
        }

        List<WorkspaceMembership> memberships = membershipRepository.findAllByWorkspaceId(workspaceId);
        Set<Long> memberIds = memberships.stream().map(WorkspaceMembership::getUserId)
                .collect(java.util.stream.Collectors.toSet());
        Set<Long> submittedIds = new HashSet<>();
        for (SprintCapacityRequest.MemberCapacity member : request.members()) {
            if (!submittedIds.add(member.userId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sprint capacity contains duplicate members");
            }
            if (!memberIds.contains(member.userId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sprint capacity members must belong to this workspace");
            }
            SprintMemberCapacity capacity = capacityRepository
                    .findBySprintIdAndUserId(sprintId, member.userId())
                    .orElseGet(() -> new SprintMemberCapacity(sprintId, member.userId(), member.capacityPoints()));
            capacity.setCapacityPoints(member.capacityPoints());
            capacityRepository.save(capacity);
        }
        return buildSprintCapacity(workspaceId, sprint);
    }

    private SprintCapacityResponse buildSprintCapacity(Long workspaceId, Sprint sprint) {
        Map<Long, BigDecimal> capacities = new HashMap<>();
        capacityRepository.findAllBySprintId(sprint.getId())
                .forEach(capacity -> capacities.put(capacity.getUserId(), capacity.getCapacityPoints()));
        Map<Long, BigDecimal> assigned = new HashMap<>();
        issueRepository.findAllByProjectIdAndSprintId(sprint.getProjectId(), sprint.getId()).stream()
                .filter(issue -> issue.getAssigneeId() != null)
                .forEach(issue -> assigned.merge(
                        issue.getAssigneeId(),
                        issue.getStoryPoints() == null ? ZERO : issue.getStoryPoints(),
                        BigDecimal::add
                ));

        List<SprintMemberCapacityResponse> members = membershipRepository.findAllByWorkspaceId(workspaceId).stream()
                .map(membership -> {
                    User user = userRepository.findById(membership.getUserId()).orElse(null);
                    if (user == null) {
                        return null;
                    }
                    BigDecimal capacity = capacities.get(user.getId());
                    BigDecimal points = assigned.getOrDefault(user.getId(), ZERO);
                    return new SprintMemberCapacityResponse(
                            user.getId(),
                            user.getFullName(),
                            user.getEmail(),
                            capacity,
                            points,
                            capacity == null ? null : capacity.subtract(points),
                            capacity != null && points.compareTo(capacity) > 0
                    );
                })
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(SprintMemberCapacityResponse::fullName))
                .toList();
        BigDecimal totalCapacity = members.stream()
                .map(SprintMemberCapacityResponse::capacityPoints)
                .filter(Objects::nonNull)
                .reduce(ZERO, BigDecimal::add);
        BigDecimal totalAssigned = assigned.values().stream().reduce(ZERO, BigDecimal::add);
        return new SprintCapacityResponse(sprint.getId(), sprint.getName(), totalCapacity, totalAssigned, members);
    }

    private boolean createsBlockingCycle(Long projectId, Long sourceId, Long targetId) {
        Map<Long, List<Long>> graph = new HashMap<>();
        dependencyRepository.findAllByProjectId(projectId).stream()
                .filter(link -> "BLOCKS".equals(link.getLinkType()))
                .forEach(link -> graph.computeIfAbsent(link.getSourceIssueId(), ignored -> new ArrayList<>())
                        .add(link.getTargetIssueId()));
        Set<Long> visited = new HashSet<>();
        List<Long> pending = new ArrayList<>();
        pending.add(targetId);
        while (!pending.isEmpty()) {
            Long current = pending.remove(pending.size() - 1);
            if (Objects.equals(current, sourceId)) {
                return true;
            }
            if (visited.add(current)) {
                pending.addAll(graph.getOrDefault(current, List.of()));
            }
        }
        return false;
    }

    private IssueDependencyResponse toDependencyResponse(
            IssueDependency dependency,
            Long issueId,
            Project project) {
        boolean currentIsSource = Objects.equals(dependency.getSourceIssueId(), issueId);
        Long linkedId = currentIsSource ? dependency.getTargetIssueId() : dependency.getSourceIssueId();
        Issue linkedIssue = requireIssue(project.getId(), linkedId);
        String responseType = dependency.getLinkType();
        if ("BLOCKS".equals(responseType) && !currentIsSource) {
            responseType = "BLOCKED_BY";
        }
        return new IssueDependencyResponse(
                dependency.getId(),
                issueId,
                linkedId,
                responseType,
                project.getProjectKey() + "-" + linkedIssue.getIssueNumber(),
                linkedIssue.getSummary(),
                linkedIssue.getStatus(),
                dependency.getCreatedAt()
        );
    }

    private ReleaseVersionResponse toReleaseResponse(ReleaseVersion release, List<Issue> allIssues) {
        List<Issue> issues = allIssues.stream()
                .filter(issue -> Objects.equals(issue.getFixVersionId(), release.getId()))
                .toList();
        List<Issue> completed = issues.stream().filter(this::isCompleted).toList();
        List<Issue> remaining = issues.stream().filter(issue -> !isCompleted(issue)).toList();
        LocalDate today = LocalDate.now();
        int overdue = (int) remaining.stream()
                .filter(issue -> (issue.getDueDate() != null && issue.getDueDate().isBefore(today))
                        || (release.getReleaseDate() != null && release.getReleaseDate().isBefore(today)))
                .count();
        return new ReleaseVersionResponse(
                release.getId(),
                release.getProjectId(),
                release.getName(),
                release.getVersion(),
                release.getDescription(),
                release.getReleaseDate(),
                release.getStatus(),
                issues.size(),
                completed.size(),
                remaining.size(),
                overdue,
                sumStoryPoints(completed),
                sumStoryPoints(remaining),
                release.getCreatedAt(),
                release.getUpdatedAt()
        );
    }

    private BigDecimal sumStoryPoints(List<Issue> issues) {
        return issues.stream()
                .map(Issue::getStoryPoints)
                .filter(Objects::nonNull)
                .reduce(ZERO, BigDecimal::add);
    }

    private boolean isCompleted(Issue issue) {
        return issue.getWorkflowStatus() != null
                ? "DONE".equalsIgnoreCase(issue.getWorkflowStatus().getCategory())
                : "DONE".equalsIgnoreCase(issue.getStatus());
    }

    private String normalizeReleaseStatus(String status) {
        String normalized = status == null || status.isBlank()
                ? "UNRELEASED"
                : status.trim().toUpperCase(Locale.ROOT);
        if (!List.of("UNRELEASED", "RELEASED").contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Release status must be UNRELEASED or RELEASED");
        }
        return normalized;
    }

    private String normalizeRequired(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return value.trim();
    }

    private String normalizeText(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void validateDateRange(LocalDate startDate, LocalDate dueDate) {
        if (startDate != null && dueDate != null && dueDate.isBefore(startDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Due date cannot be before start date");
        }
    }

    private void validateVersion(Long projectId, Long versionId) {
        if (versionId != null) {
            requireVersion(projectId, versionId);
        }
    }

    private ReleaseVersion requireVersion(Long projectId, Long versionId) {
        return releaseRepository.findByIdAndProjectId(versionId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Release version not found"));
    }

    private Sprint requireSprint(Long projectId, Long sprintId) {
        return sprintRepository.findByIdAndProjectId(sprintId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sprint not found"));
    }

    private Issue requireIssue(Long projectId, Long issueId) {
        return issueRepository.findByIdAndProjectId(issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Issue not found"));
    }

    private Project requireProjectAccess(Long workspaceId, Long projectId, Long userId) {
        if (!workspaceRepository.existsById(workspaceId)
                || !membershipRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found");
        }
        return projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
    }

    private com.vyuh.issue.dto.IssueResponse toIssueResponse(Issue issue, Project project) {
        return new com.vyuh.issue.dto.IssueResponse(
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
