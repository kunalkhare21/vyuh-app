package com.vyuh.workflow.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vyuh.issue.Issue;
import com.vyuh.workflow.WorkflowTransition;
import com.vyuh.workflow.WorkflowTransitionRules;
import com.vyuh.workflow.dto.WorkflowApprovalStageRequest;
import com.vyuh.workflow.dto.WorkflowApprovalStageResponse;
import com.vyuh.workflow.dto.WorkflowTransitionRulesResponse;
import com.vyuh.workflow.WorkflowTransitionRulesRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class WorkflowTransitionPolicyService {

    private static final Set<String> ALLOWED_ROLES =
            Set.of("OWNER", "ADMIN", "MEMBER");

    private static final Set<String> ALLOWED_CONDITIONS =
            Set.of(
                    "ASSIGNEE_IS_SET",
                    "ISSUE_IS_IN_SPRINT",
                    "HAS_ACCEPTANCE_CRITERIA",
                    "HAS_STORY_POINTS",
                    "REPORTER_IS_ASSIGNEE"
            );

    private static final Set<String> ALLOWED_VALIDATORS =
            Set.of(
                    "ASSIGNEE_REQUIRED",
                    "ACCEPTANCE_CRITERIA_REQUIRED",
                    "STORY_POINTS_REQUIRED"
            );

    private final WorkflowTransitionRulesRepository rulesRepository;
    private final ObjectMapper objectMapper;

    public WorkflowTransitionPolicyService(
            WorkflowTransitionRulesRepository rulesRepository,
            ObjectMapper objectMapper) {
        this.rulesRepository = rulesRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public WorkflowTransitionRules saveRules(
            WorkflowTransition transition,
            List<String> allowedRoles,
            List<String> conditions,
            List<String> validators,
            boolean requireAssignee,
            boolean requireAcceptanceCriteria,
            boolean requireStoryPoints) {

        List<String> normalizedRoles =
                normalizeValues(allowedRoles, ALLOWED_ROLES, "role");

        List<String> normalizedConditions =
                normalizeValues(conditions, ALLOWED_CONDITIONS, "condition");

        List<String> normalizedValidators =
                normalizeValues(validators, ALLOWED_VALIDATORS, "validator");

        WorkflowTransitionRules rules = rulesRepository
                .findByTransitionId(transition.getId())
                .orElseGet(() -> new WorkflowTransitionRules(
                        transition.getId()));

        rules.updateConfiguration(
                writeJson(normalizedRoles),
                writeJson(normalizedConditions),
                writeJson(normalizedValidators),
                requireAssignee,
                requireAcceptanceCriteria,
                requireStoryPoints
        );

        return rulesRepository.save(rules);
    }

    @Transactional
    public void saveApprovalStages(
            WorkflowTransition transition,
            List<WorkflowApprovalStageRequest> stages) {

        List<WorkflowApprovalStageResponse> normalizedStages =
                normalizeApprovalStages(stages);
        WorkflowTransitionRules rules = rulesRepository
                .findByTransitionId(transition.getId())
                .orElseGet(() -> new WorkflowTransitionRules(
                        transition.getId()));
        rules.updateApprovalStages(writeApprovalStages(normalizedStages));
        rulesRepository.save(rules);
    }

    @Transactional(readOnly = true)
    public boolean hasApprovalStages(WorkflowTransition transition) {
        return rulesRepository.findByTransitionId(transition.getId())
                .map(rules -> !readApprovalStages(rules.getApprovalStages()).isEmpty())
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public void validate(
            WorkflowTransition transition,
            Issue issue,
            String actorRole) {

        WorkflowTransitionRules rules = rulesRepository
                .findByTransitionId(transition.getId())
                .orElse(null);

        if (rules == null) {
            return;
        }

        List<String> roles = readJson(rules.getAllowedRoles());

        if (!roles.isEmpty()
                && !roles.contains(normalize(actorRole))) {
            reject(
                    HttpStatus.FORBIDDEN,
                    "Your workspace role is not allowed to perform this transition");
        }

        List<String> conditions = readJson(rules.getConditions());

        for (String condition : conditions) {
            validateCondition(condition, issue);
        }

        List<String> validators = readJson(rules.getValidators());

        for (String validator : validators) {
            validateValidator(validator, issue);
        }

        if (rules.isRequireAssignee()
                && issue.getAssigneeId() == null) {
            reject(HttpStatus.CONFLICT,
                    "An assignee is required before this transition");
        }

        if (rules.isRequireAcceptanceCriteria()
                && isBlank(issue.getAcceptanceCriteria())) {
            reject(HttpStatus.CONFLICT,
                    "Acceptance criteria are required before this transition");
        }

        if (rules.isRequireStoryPoints()
                && issue.getStoryPoints() == null) {
            reject(HttpStatus.CONFLICT,
                    "Story points are required before this transition");
        }
    }

    private void validateCondition(String condition, Issue issue) {
        boolean passed = switch (condition) {
            case "ASSIGNEE_IS_SET" ->
                    issue.getAssigneeId() != null;
            case "ISSUE_IS_IN_SPRINT" ->
                    issue.getSprintId() != null;
            case "HAS_ACCEPTANCE_CRITERIA" ->
                    !isBlank(issue.getAcceptanceCriteria());
            case "HAS_STORY_POINTS" ->
                    issue.getStoryPoints() != null;
            case "REPORTER_IS_ASSIGNEE" ->
                    issue.getReporterId() != null
                            && issue.getReporterId().equals(issue.getAssigneeId());
            default -> false;
        };

        if (!passed) {
            reject(
                    HttpStatus.CONFLICT,
                    "Workflow condition failed: " + condition);
        }
    }

    private void validateValidator(String validator, Issue issue) {
        boolean passed = switch (validator) {
            case "ASSIGNEE_REQUIRED" ->
                    issue.getAssigneeId() != null;
            case "ACCEPTANCE_CRITERIA_REQUIRED" ->
                    !isBlank(issue.getAcceptanceCriteria());
            case "STORY_POINTS_REQUIRED" ->
                    issue.getStoryPoints() != null;
            default -> false;
        };

        if (!passed) {
            reject(
                    HttpStatus.CONFLICT,
                    "Workflow validator failed: " + validator);
        }
    }

    @Transactional(readOnly = true)
    public WorkflowTransitionRulesResponse getRulesResponse(
            WorkflowTransition transition) {

        return rulesRepository.findByTransitionId(transition.getId())
                .map(rules -> new WorkflowTransitionRulesResponse(
                        rules.getId(),
                        rules.getTransitionId(),
                        readJson(rules.getAllowedRoles()),
                        readJson(rules.getConditions()),
                        readJson(rules.getValidators()),
                        rules.isRequireAssignee(),
                        rules.isRequireAcceptanceCriteria(),
                        rules.isRequireStoryPoints(),
                        readApprovalStages(rules.getApprovalStages()),
                        rules.getCreatedAt(),
                        rules.getUpdatedAt()
                ))
                .orElse(null);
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
                reject(
                        HttpStatus.BAD_REQUEST,
                        "Unsupported workflow " + label + ": " + value);
            }
        }

        return normalized;
    }

    private String normalize(String value) {
        return value == null
                ? ""
                : value.trim().toUpperCase(Locale.ROOT);
    }

    private String writeJson(List<String> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not serialize workflow rules", exception);
        }
    }

    private List<String> readJson(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }

        try {
            return objectMapper.readValue(
                    json,
                    new TypeReference<List<String>>() {});
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Stored workflow rules contain invalid JSON", exception);
        }
    }

    private List<WorkflowApprovalStageResponse> normalizeApprovalStages(
            List<WorkflowApprovalStageRequest> stages) {
        if (stages == null) {
            return List.of();
        }
        if (stages.size() > 10) {
            reject(HttpStatus.BAD_REQUEST,
                    "A workflow transition cannot have more than 10 approval stages");
        }

        List<WorkflowApprovalStageRequest> ordered = stages.stream()
                .sorted(java.util.Comparator.comparing(
                        WorkflowApprovalStageRequest::stageOrder,
                        java.util.Comparator.nullsLast(Integer::compareTo)))
                .toList();
        List<WorkflowApprovalStageResponse> result = new java.util.ArrayList<>();

        for (int index = 0; index < ordered.size(); index++) {
            WorkflowApprovalStageRequest stage = ordered.get(index);
            if (stage.stageOrder() == null || stage.stageOrder() != index + 1) {
                reject(HttpStatus.BAD_REQUEST,
                        "Approval stages must be ordered consecutively starting at 1");
            }

            String role = isBlank(stage.approverRole())
                    ? null
                    : normalize(stage.approverRole());
            boolean hasRole = role != null;
            boolean hasUser = stage.approverUserId() != null;
            if (hasRole == hasUser) {
                reject(HttpStatus.BAD_REQUEST,
                        "Each approval stage must have exactly one role or member approver");
            }
            if (hasRole && !ALLOWED_ROLES.contains(role)) {
                reject(HttpStatus.BAD_REQUEST,
                        "Unsupported workflow approval role: " + role);
            }
            if (isBlank(stage.name()) || stage.name().trim().length() > 100) {
                reject(HttpStatus.BAD_REQUEST,
                        "Approval stage name must contain 1 to 100 characters");
            }

            result.add(new WorkflowApprovalStageResponse(
                    stage.stageOrder(),
                    stage.name().trim(),
                    role,
                    stage.approverUserId()
            ));
        }
        return List.copyOf(result);
    }

    private String writeApprovalStages(
            List<WorkflowApprovalStageResponse> stages) {
        try {
            return objectMapper.writeValueAsString(stages);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not serialize workflow approval stages", exception);
        }
    }

    private List<WorkflowApprovalStageResponse> readApprovalStages(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(
                    json,
                    new TypeReference<List<WorkflowApprovalStageResponse>>() {});
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Stored workflow approval stages contain invalid JSON",
                    exception);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private void reject(HttpStatus status, String message) {
        throw new ResponseStatusException(status, message);
    }
}