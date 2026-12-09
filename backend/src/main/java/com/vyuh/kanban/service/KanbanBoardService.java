package com.vyuh.kanban.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.issue.dto.ChangeIssueStatusRequest;
import com.vyuh.issue.dto.IssueResponse;
import com.vyuh.issue.service.IssueService;
import com.vyuh.kanban.KanbanBoard;
import com.vyuh.kanban.KanbanBoardRepository;
import com.vyuh.kanban.ProjectKanbanSettings;
import com.vyuh.kanban.ProjectKanbanSettingsRepository;
import com.vyuh.kanban.ProjectKanbanUserPreference;
import com.vyuh.kanban.ProjectKanbanUserPreferenceRepository;
import com.vyuh.kanban.dto.DuplicateKanbanBoardRequest;
import com.vyuh.kanban.dto.KanbanBoardColumnRequest;
import com.vyuh.kanban.dto.KanbanBoardColumnResponse;
import com.vyuh.kanban.dto.KanbanBoardFilters;
import com.vyuh.kanban.dto.KanbanBoardListResponse;
import com.vyuh.kanban.dto.KanbanBoardRequest;
import com.vyuh.kanban.dto.KanbanBoardResponse;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.sprint.SprintRepository;
import com.vyuh.workflow.ProjectWorkflow;
import com.vyuh.workflow.ProjectWorkflowRepository;
import com.vyuh.workflow.WorkflowStatus;
import com.vyuh.workflow.WorkflowStatusRepository;
import com.vyuh.workspace.WorkspaceAdminPermission;
import com.vyuh.workspace.WorkspaceAdminPermissionRepository;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class KanbanBoardService {

    private static final Set<String> VISIBILITIES = Set.of("PRIVATE", "SHARED");
    private static final Set<String> WIP_POLICIES = Set.of("WARNING", "BLOCK");
    private static final Set<String> PRIORITIES =
            Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL");
    private static final Set<String> ISSUE_TYPES =
            Set.of("TASK", "BUG", "STORY", "EPIC", "SUB_TASK");

    private final ProjectRepository projectRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final WorkspaceAdminPermissionRepository permissionRepository;
    private final KanbanBoardRepository boardRepository;
    private final ProjectKanbanSettingsRepository legacySettingsRepository;
    private final ProjectKanbanUserPreferenceRepository preferenceRepository;
    private final ProjectWorkflowRepository workflowRepository;
    private final WorkflowStatusRepository statusRepository;
    private final IssueRepository issueRepository;
    private final SprintRepository sprintRepository;
    private final IssueService issueService;
    private final ObjectMapper objectMapper;

    public KanbanBoardService(
            ProjectRepository projectRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository,
            WorkspaceAdminPermissionRepository permissionRepository,
            KanbanBoardRepository boardRepository,
            ProjectKanbanSettingsRepository legacySettingsRepository,
            ProjectKanbanUserPreferenceRepository preferenceRepository,
            ProjectWorkflowRepository workflowRepository,
            WorkflowStatusRepository statusRepository,
            IssueRepository issueRepository,
            SprintRepository sprintRepository,
            IssueService issueService,
            ObjectMapper objectMapper) {
        this.projectRepository = projectRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
        this.permissionRepository = permissionRepository;
        this.boardRepository = boardRepository;
        this.legacySettingsRepository = legacySettingsRepository;
        this.preferenceRepository = preferenceRepository;
        this.workflowRepository = workflowRepository;
        this.statusRepository = statusRepository;
        this.issueRepository = issueRepository;
        this.sprintRepository = sprintRepository;
        this.issueService = issueService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public KanbanBoardListResponse listBoards(
            Long workspaceId,
            Long projectId,
            Long userId) {
        WorkspaceMembership membership = requireProjectAccess(
                workspaceId, projectId, userId);
        Project project = requireProject(workspaceId, projectId);
        List<KanbanBoard> boards = boardRepository
                .findAllByProjectIdOrderByCreatedAtAscIdAsc(projectId);
        if (boards.isEmpty()) {
            project = projectRepository.findByIdAndWorkspaceIdForUpdate(
                            projectId, workspaceId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Project not found"));
            boards = boardRepository
                    .findAllByProjectIdOrderByCreatedAtAscIdAsc(projectId);
            if (boards.isEmpty()) {
                boards = List.of(boardRepository.save(createMainBoard(project)));
            }
        }

        List<KanbanBoard> visibleBoards = boards.stream()
                .filter(board -> canAccess(board, membership))
                .toList();
        if (visibleBoards.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No Kanban boards are available to you in this project");
        }

        Long selectedBoardId = preferenceRepository
                .findByProjectIdAndUserId(projectId, userId)
                .map(ProjectKanbanUserPreference::getSelectedBoardId)
                .filter(id -> visibleBoards.stream()
                        .anyMatch(board -> board.getId().equals(id)))
                .orElseGet(() -> visibleBoards.stream()
                        .filter(board -> "SHARED".equals(board.getVisibility()))
                        .findFirst()
                        .orElse(visibleBoards.get(0))
                        .getId());

        return new KanbanBoardListResponse(
                visibleBoards.stream()
                        .map(board -> toResponse(board, membership))
                        .toList(),
                selectedBoardId
        );
    }

    @Transactional
    public KanbanBoardResponse createBoard(
            Long workspaceId,
            Long projectId,
            Long userId,
            KanbanBoardRequest request) {
        WorkspaceMembership membership = requireProjectAccess(
                workspaceId, projectId, userId);
        String visibility = normalizeChoice(
                request.visibility(), VISIBILITIES, "board visibility");
        if ("SHARED".equals(visibility)) {
            requireProjectSettingsPermission(workspaceId, membership);
        }
        String name = normalizeName(request.name());
        requireUniqueName(projectId, name, null);
        List<WorkflowStatus> activeStatuses = activeStatuses(projectId);
        NormalizedConfiguration config = normalizeConfiguration(
                workspaceId, projectId, activeStatuses, request);

        KanbanBoard board = boardRepository.save(new KanbanBoard(
                workspaceId,
                projectId,
                name,
                normalizeDescription(request.description()),
                visibility,
                userId,
                writeJson(config.filters()),
                writeJson(config.columns()),
                writeJson(config.wipLimits()),
                config.wipPolicy()
        ));
        return toResponse(board, membership);
    }

    @Transactional
    public KanbanBoardResponse updateBoard(
            Long workspaceId,
            Long projectId,
            Long boardId,
            Long userId,
            KanbanBoardRequest request) {
        WorkspaceMembership membership = requireProjectAccess(
                workspaceId, projectId, userId);
        KanbanBoard board = requireBoard(projectId, boardId);
        requireBoardManagement(board, membership);
        String visibility = normalizeChoice(
                request.visibility(), VISIBILITIES, "board visibility");
        if ("SHARED".equals(visibility)
                && !"SHARED".equals(board.getVisibility())) {
            requireProjectSettingsPermission(workspaceId, membership);
        }
        String name = normalizeName(request.name());
        requireUniqueName(projectId, name, boardId);
        NormalizedConfiguration config = normalizeConfiguration(
                workspaceId,
                projectId,
                activeStatuses(projectId),
                request
        );
        board.updateConfiguration(
                name,
                normalizeDescription(request.description()),
                visibility,
                writeJson(config.filters()),
                writeJson(config.columns()),
                writeJson(config.wipLimits()),
                config.wipPolicy()
        );
        return toResponse(boardRepository.save(board), membership);
    }

    @Transactional
    public KanbanBoardResponse duplicateBoard(
            Long workspaceId,
            Long projectId,
            Long boardId,
            Long userId,
            DuplicateKanbanBoardRequest request) {
        WorkspaceMembership membership = requireProjectAccess(
                workspaceId, projectId, userId);
        KanbanBoard source = requireBoard(projectId, boardId);
        requireBoardAccess(source, membership);
        String name = normalizeName(request.name());
        requireUniqueName(projectId, name, null);
        KanbanBoard duplicate = new KanbanBoard(
                workspaceId,
                projectId,
                name,
                source.getDescription(),
                "PRIVATE",
                userId,
                source.getFiltersJson(),
                source.getColumnsJson(),
                source.getWipLimitsJson(),
                source.getWipPolicy()
        );
        return toResponse(boardRepository.save(duplicate), membership);
    }

    @Transactional
    public void deleteBoard(
            Long workspaceId,
            Long projectId,
            Long boardId,
            Long userId) {
        WorkspaceMembership membership = requireProjectAccess(
                workspaceId, projectId, userId);
        KanbanBoard board = requireBoard(projectId, boardId);
        requireBoardManagement(board, membership);
        if (boardRepository.countByProjectId(projectId) <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A project must keep at least one Kanban board");
        }
        if ("SHARED".equals(board.getVisibility())
                && boardRepository.countByProjectIdAndVisibility(
                        projectId, "SHARED") <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A project must keep at least one shared Kanban board");
        }
        boardRepository.delete(board);
    }

    @Transactional
    public KanbanBoardListResponse selectBoard(
            Long workspaceId,
            Long projectId,
            Long boardId,
            Long userId) {
        WorkspaceMembership membership = requireProjectAccess(
                workspaceId, projectId, userId);
        KanbanBoard board = requireBoard(projectId, boardId);
        requireBoardAccess(board, membership);
        ProjectKanbanUserPreference preference = preferenceRepository
                .findByProjectIdAndUserId(projectId, userId)
                .orElseGet(() -> new ProjectKanbanUserPreference(
                        projectId, userId, "NONE"));
        preference.selectBoard(boardId);
        preferenceRepository.save(preference);
        return listBoards(workspaceId, projectId, userId);
    }

    @Transactional
    public IssueResponse moveIssue(
            Long workspaceId,
            Long projectId,
            Long boardId,
            Long issueId,
            Long statusId,
            Long userId) {
        WorkspaceMembership membership = requireProjectAccess(
                workspaceId, projectId, userId);
        projectRepository.findByIdAndWorkspaceIdForUpdate(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));
        KanbanBoard board = requireBoard(projectId, boardId);
        requireBoardAccess(board, membership);

        ProjectWorkflow workflow = requireWorkflow(projectId);
        WorkflowStatus target = statusRepository
                .findByIdAndWorkflowId(statusId, workflow.getId())
                .filter(WorkflowStatus::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Target status is not active in this project workflow"));

        boolean targetIsColumn = columnsFor(board, activeStatuses(projectId))
                .stream()
                .anyMatch(column -> column.statusId().equals(statusId));
        if (!targetIsColumn) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Target status is not a column on this board");
        }

        Issue issue = issueRepository.findByIdAndProjectIdForUpdate(
                        issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Issue not found"));
        Integer limit = readWipLimits(board).get(target.getStatusKey());
        if (!Objects.equals(issue.getWorkflowStatus().getId(), statusId)
                && "BLOCK".equals(board.getWipPolicy())
                && limit != null
                && issueRepository.countByWorkflowStatusId(statusId) >= limit) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This board's WIP limit for " + target.getName()
                            + " has been reached");
        }

        return issueService.changeIssueStatus(
                workspaceId,
                projectId,
                issueId,
                userId,
                new ChangeIssueStatusRequest(target.getStatusKey())
        );
    }

    private WorkspaceMembership requireProjectAccess(
            Long workspaceId,
            Long projectId,
            Long userId) {
        if (!workspaceRepository.existsById(workspaceId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Workspace not found");
        }
        WorkspaceMembership membership = membershipRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Workspace not found"));
        requireProject(workspaceId, projectId);
        return membership;
    }

    private Project requireProject(Long workspaceId, Long projectId) {
        return projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));
    }

    private KanbanBoard requireBoard(Long projectId, Long boardId) {
        return boardRepository.findByIdAndProjectId(boardId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Kanban board not found"));
    }

    private ProjectWorkflow requireWorkflow(Long projectId) {
        return workflowRepository.findByProjectId(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Project workflow is not configured"));
    }

    private List<WorkflowStatus> activeStatuses(Long projectId) {
        ProjectWorkflow workflow = requireWorkflow(projectId);
        return statusRepository.findAllByWorkflowIdOrderByPositionAsc(
                        workflow.getId())
                .stream()
                .filter(WorkflowStatus::isActive)
                .toList();
    }

    private KanbanBoard createMainBoard(Project project) {
        Map<String, Integer> legacyLimits = new LinkedHashMap<>();
        ProjectKanbanSettings settings = legacySettingsRepository
                .findById(project.getId()).orElse(null);
        if (settings != null) {
            putLimit(legacyLimits, "OPEN", settings.getWipOpen());
            putLimit(legacyLimits, "IN_PROGRESS", settings.getWipInProgress());
            putLimit(legacyLimits, "IN_REVIEW", settings.getWipInReview());
            putLimit(legacyLimits, "DONE", settings.getWipDone());
        }
        return new KanbanBoard(
                project.getWorkspaceId(),
                project.getId(),
                "Main board",
                "Default shared Kanban board",
                "SHARED",
                project.getCreatedBy(),
                writeJson(KanbanBoardFilters.empty()),
                null,
                writeJson(legacyLimits),
                "WARNING"
        );
    }

    private void putLimit(
            Map<String, Integer> limits,
            String statusKey,
            Integer value) {
        if (value != null) {
            limits.put(statusKey, value);
        }
    }

    private NormalizedConfiguration normalizeConfiguration(
            Long workspaceId,
            Long projectId,
            List<WorkflowStatus> activeStatuses,
            KanbanBoardRequest request) {
        KanbanBoardFilters filters = normalizeFilters(
                workspaceId, projectId, activeStatuses, request.filters());
        List<KanbanBoardColumnRequest> columns = normalizeColumns(
                activeStatuses, request.columns());
        Map<String, Integer> wipLimits = normalizeWipLimits(
                activeStatuses, request.wipLimits());
        String wipPolicy = normalizeChoice(
                request.wipPolicy(), WIP_POLICIES, "WIP policy");
        return new NormalizedConfiguration(
                filters, columns, wipLimits, wipPolicy);
    }

    private KanbanBoardFilters normalizeFilters(
            Long workspaceId,
            Long projectId,
            List<WorkflowStatus> activeStatuses,
            KanbanBoardFilters filters) {
        String query = filters.query() == null ? "" : filters.query().trim();
        if (query.length() > 255) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Board filter query cannot exceed 255 characters");
        }
        List<String> statuses = normalizeValues(
                filters.statusKeys(), activeStatuses.stream()
                        .map(WorkflowStatus::getStatusKey)
                        .collect(java.util.stream.Collectors.toSet()),
                "status");
        List<String> priorities = normalizeValues(
                filters.priorities(), PRIORITIES, "priority");
        List<String> issueTypes = normalizeValues(
                filters.issueTypes(), ISSUE_TYPES, "issue type");

        if (filters.assigneeId() != null
                && !membershipRepository.existsByWorkspaceIdAndUserId(
                        workspaceId, filters.assigneeId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Board assignee filter must be a workspace member");
        }
        if (filters.sprintId() != null
                && sprintRepository.findByIdAndProjectId(
                        filters.sprintId(), projectId).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Board sprint filter must belong to this project");
        }
        return new KanbanBoardFilters(
                query, statuses, priorities, issueTypes,
                filters.assigneeId(), filters.sprintId());
    }

    private List<KanbanBoardColumnRequest> normalizeColumns(
            List<WorkflowStatus> activeStatuses,
            List<KanbanBoardColumnRequest> requested) {
        if (requested == null || requested.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A Kanban board must have at least one active column");
        }
        Map<Long, WorkflowStatus> statuses = new LinkedHashMap<>();
        activeStatuses.forEach(status -> statuses.put(status.getId(), status));
        List<KanbanBoardColumnRequest> ordered = requested.stream()
                .sorted(Comparator.comparing(
                        KanbanBoardColumnRequest::position,
                        Comparator.nullsLast(Integer::compareTo)))
                .toList();
        if (ordered.stream().anyMatch(column ->
                column.position() == null || column.statusId() == null
                        || column.title() == null || column.title().isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Each board column needs a status, title, and position");
        }
        Set<Long> uniqueIds = new java.util.HashSet<>();
        List<KanbanBoardColumnRequest> normalized = new ArrayList<>();
        for (int position = 0; position < ordered.size(); position++) {
            KanbanBoardColumnRequest column = ordered.get(position);
            if (!statuses.containsKey(column.statusId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Board columns must map to active statuses in this project's workflow");
            }
            if (!uniqueIds.add(column.statusId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A workflow status can only appear once on a board");
            }
            String title = column.title().trim();
            if (title.length() > 80) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Board column titles cannot exceed 80 characters");
            }
            normalized.add(new KanbanBoardColumnRequest(
                    column.statusId(), title, position));
        }
        return List.copyOf(normalized);
    }

    private Map<String, Integer> normalizeWipLimits(
            List<WorkflowStatus> activeStatuses,
            Map<String, Integer> requested) {
        if (requested == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "WIP limits are required");
        }
        Set<String> statusKeys = activeStatuses.stream()
                .map(WorkflowStatus::getStatusKey)
                .collect(java.util.stream.Collectors.toSet());
        Map<String, Integer> normalized = new LinkedHashMap<>();
        requested.forEach((key, limit) -> {
            String statusKey = normalize(key);
            if (!statusKeys.contains(statusKey)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "WIP limits can only be set for active workflow statuses");
            }
            if (limit == null || limit < 1) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "WIP limits must be positive whole numbers");
            }
            normalized.put(statusKey, limit);
        });
        return normalized;
    }

    private List<String> normalizeValues(
            List<String> values,
            Set<String> allowed,
            String label) {
        if (values == null) {
            return List.of();
        }
        List<String> normalized = values.stream()
                .map(this::normalize)
                .distinct()
                .toList();
        for (String value : normalized) {
            if (!allowed.contains(value)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Unsupported board filter " + label + ": " + value);
            }
        }
        return normalized;
    }

    private List<KanbanBoardColumnResponse> columnsFor(
            KanbanBoard board,
            List<WorkflowStatus> activeStatuses) {
        List<KanbanBoardColumnRequest> configured = readColumns(board);
        Map<Long, WorkflowStatus> statuses = new LinkedHashMap<>();
        activeStatuses.forEach(status -> statuses.put(status.getId(), status));
        return configured.stream()
                .filter(column -> statuses.containsKey(column.statusId()))
                .sorted(Comparator.comparing(KanbanBoardColumnRequest::position))
                .map(column -> new KanbanBoardColumnResponse(
                        column.statusId(),
                        statuses.get(column.statusId()).getStatusKey(),
                        column.title(),
                        column.position()))
                .toList();
    }

    private List<KanbanBoardColumnRequest> readColumns(KanbanBoard board) {
        if (board.getColumnsJson() == null || board.getColumnsJson().isBlank()) {
            return activeStatuses(board.getProjectId()).stream()
                    .map(status -> new KanbanBoardColumnRequest(
                            status.getId(), status.getName(), status.getPosition()))
                    .toList();
        }
        return readJson(
                board.getColumnsJson(),
                new TypeReference<List<KanbanBoardColumnRequest>>() {});
    }

    private KanbanBoardResponse toResponse(
            KanbanBoard board,
            WorkspaceMembership membership) {
        List<WorkflowStatus> activeStatuses = activeStatuses(board.getProjectId());
        KanbanBoardFilters filters = readJson(
                board.getFiltersJson(),
                new TypeReference<KanbanBoardFilters>() {});
        KanbanBoardFilters safeFilters = new KanbanBoardFilters(
                filters.query() == null ? "" : filters.query(),
                filters.statusKeys() == null ? List.of() : filters.statusKeys(),
                filters.priorities() == null ? List.of() : filters.priorities(),
                filters.issueTypes() == null ? List.of() : filters.issueTypes(),
                filters.assigneeId(),
                filters.sprintId()
        );
        return new KanbanBoardResponse(
                board.getId(),
                board.getProjectId(),
                board.getName(),
                board.getDescription(),
                board.getVisibility(),
                board.getCreatedBy(),
                safeFilters,
                columnsFor(board, activeStatuses),
                readWipLimits(board),
                board.getWipPolicy(),
                canManage(board, membership),
                board.getCreatedAt(),
                board.getUpdatedAt()
        );
    }

    private Map<String, Integer> readWipLimits(KanbanBoard board) {
        Map<String, Integer> limits = readJson(
                board.getWipLimitsJson(),
                new TypeReference<Map<String, Integer>>() {});
        Map<String, Integer> normalized = new LinkedHashMap<>();
        limits.forEach((key, value) -> {
            if (value != null) {
                normalized.put(normalize(key), value);
            }
        });
        return normalized;
    }

    private <T> String writeJson(T value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not serialize Kanban board configuration",
                    exception);
        }
    }

    private <T> T readJson(String json, TypeReference<T> type) {
        if (json == null || json.isBlank()) {
            throw new IllegalStateException(
                    "Kanban board configuration is missing");
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Stored Kanban board configuration is invalid",
                    exception);
        }
    }

    private void requireBoardAccess(
            KanbanBoard board,
            WorkspaceMembership membership) {
        if (!"SHARED".equals(board.getVisibility())
                && !canManage(board, membership)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have access to this private Kanban board");
        }
    }

    private boolean canAccess(
            KanbanBoard board,
            WorkspaceMembership membership) {
        return "SHARED".equals(board.getVisibility())
                || canManage(board, membership);
    }

    private void requireBoardManagement(
            KanbanBoard board,
            WorkspaceMembership membership) {
        if (canManage(board, membership)) {
            return;
        }
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You do not have permission to manage this Kanban board");
    }

    private boolean canManage(
            KanbanBoard board,
            WorkspaceMembership membership) {
        if (Objects.equals(board.getCreatedBy(), membership.getUserId())
                || "OWNER".equalsIgnoreCase(membership.getRole())) {
            return true;
        }
        if ("ADMIN".equalsIgnoreCase(membership.getRole())) {
            return permissionRepository.findByWorkspaceId(
                            membership.getWorkspaceId())
                    .map(WorkspaceAdminPermission::canManageProjectSettings)
                    .orElse(false);
        }
        return false;
    }

    private void requireProjectSettingsPermission(
            Long workspaceId,
            WorkspaceMembership membership) {
        if ("OWNER".equalsIgnoreCase(membership.getRole())) {
            return;
        }
        if ("ADMIN".equalsIgnoreCase(membership.getRole())
                && permissionRepository.findByWorkspaceId(workspaceId)
                        .map(WorkspaceAdminPermission::canManageProjectSettings)
                        .orElse(false)) {
            return;
        }
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You do not have permission to publish a shared Kanban board");
    }

    private void requireUniqueName(
            Long projectId,
            String name,
            Long boardId) {
        boolean exists = boardId == null
                ? boardRepository.existsByProjectIdAndNameIgnoreCase(
                        projectId, name)
                : boardRepository.existsByProjectIdAndNameIgnoreCaseAndIdNot(
                        projectId, name, boardId);
        if (exists) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A Kanban board with this name already exists in the project");
        }
    }

    private String normalizeName(String name) {
        String normalized = name == null ? "" : name.trim();
        if (normalized.isBlank() || normalized.length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Board name must contain 1 to 100 characters");
        }
        return normalized;
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        String normalized = description.trim();
        if (normalized.length() > 500) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Board description cannot exceed 500 characters");
        }
        return normalized;
    }

    private String normalizeChoice(
            String value,
            Set<String> choices,
            String label) {
        String normalized = normalize(value);
        if (!choices.contains(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported " + label + ": " + normalized);
        }
        return normalized;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private record NormalizedConfiguration(
            KanbanBoardFilters filters,
            List<KanbanBoardColumnRequest> columns,
            Map<String, Integer> wipLimits,
            String wipPolicy) {
    }
}
