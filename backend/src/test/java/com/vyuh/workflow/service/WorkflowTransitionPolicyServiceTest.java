package com.vyuh.workflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vyuh.issue.Issue;
import com.vyuh.workflow.WorkflowTransition;
import com.vyuh.workflow.WorkflowTransitionRules;
import com.vyuh.workflow.WorkflowTransitionRulesRepository;
import com.vyuh.workflow.dto.WorkflowApprovalStageRequest;
import com.vyuh.workflow.WorkflowTransition;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class WorkflowTransitionPolicyServiceTest {

    private WorkflowTransitionRulesRepository rulesRepository;

    private WorkflowTransitionPolicyService service;
    private WorkflowTransition transition;

    @BeforeEach
    void setUp() {
        rulesRepository = mock(WorkflowTransitionRulesRepository.class);
        service = new WorkflowTransitionPolicyService(
                rulesRepository, new ObjectMapper());
        transition = new WorkflowTransition(1L, 1L, 2L, "Test", true);
        ReflectionTestUtils.setField(transition, "id", 7L);
    }

    @Test
    void rejectsActorsOutsideAllowedTransitionRoles() {
        WorkflowTransitionRules rules = rules(
                "[\"OWNER\"]", "[]", "[]", false, false, false);
        when(rulesRepository.findByTransitionId(7L))
                .thenReturn(Optional.of(rules));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.validate(transition, mock(Issue.class), "MEMBER"));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    @Test
    void rejectsFailedConditionAndValidatorRules() {
        WorkflowTransitionRules conditionRules = rules(
                "[]", "[\"ASSIGNEE_IS_SET\"]", "[]", false, false, false);
        when(rulesRepository.findByTransitionId(7L))
                .thenReturn(Optional.of(conditionRules));
        Issue unassignedIssue = mock(Issue.class);
        when(unassignedIssue.getAssigneeId()).thenReturn(null);

        ResponseStatusException conditionFailure = assertThrows(
                ResponseStatusException.class,
                () -> service.validate(transition, unassignedIssue, "MEMBER"));
        assertEquals(HttpStatus.CONFLICT, conditionFailure.getStatusCode());
        assertTrue(conditionFailure.getReason().contains("ASSIGNEE_IS_SET"));

        WorkflowTransitionRules validatorRules = rules(
                "[]", "[]", "[\"STORY_POINTS_REQUIRED\"]", false, false, false);
        when(rulesRepository.findByTransitionId(7L))
                .thenReturn(Optional.of(validatorRules));
        Issue issue = mock(Issue.class);
        when(issue.getStoryPoints()).thenReturn(null);

        ResponseStatusException validatorFailure = assertThrows(
                ResponseStatusException.class,
                () -> service.validate(transition, issue, "MEMBER"));
        assertEquals(HttpStatus.CONFLICT, validatorFailure.getStatusCode());
        assertTrue(validatorFailure.getReason().contains("STORY_POINTS_REQUIRED"));
    }

    @Test
    void acceptsTransitionWhenAllConfiguredRequirementsPass() {
        WorkflowTransitionRules rules = rules(
                "[\"MEMBER\"]",
                "[\"ASSIGNEE_IS_SET\",\"HAS_ACCEPTANCE_CRITERIA\",\"HAS_STORY_POINTS\"]",
                "[\"STORY_POINTS_REQUIRED\"]",
                true,
                true,
                true);
        when(rulesRepository.findByTransitionId(7L))
                .thenReturn(Optional.of(rules));
        Issue issue = mock(Issue.class);
        when(issue.getAssigneeId()).thenReturn(22L);
        when(issue.getAcceptanceCriteria()).thenReturn("Acceptance criteria");
        when(issue.getStoryPoints()).thenReturn(BigDecimal.ONE);

        assertDoesNotThrow(() -> service.validate(transition, issue, "MEMBER"));
    }

    @Test
    void rejectsApprovalStageWithoutExactlyOneAssignee() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.saveApprovalStages(
                        transition,
                        List.of(new WorkflowApprovalStageRequest(
                                1, "Review", "OWNER", 22L))));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(rulesRepository, never()).save(any());
    }

    @Test
    void persistsNormalizedApprovalStages() {
        when(rulesRepository.findByTransitionId(7L)).thenReturn(Optional.empty());
        when(rulesRepository.save(any(WorkflowTransitionRules.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.saveApprovalStages(
                transition,
                List.of(new WorkflowApprovalStageRequest(
                        1, "  Team review  ", "member", null)));

        var saved = org.mockito.ArgumentCaptor
                .forClass(WorkflowTransitionRules.class);
        verify(rulesRepository).save(saved.capture());
        assertEquals(
                "[{\"stageOrder\":1,\"name\":\"Team review\","
                        + "\"approverRole\":\"MEMBER\",\"approverUserId\":null}]",
                saved.getValue().getApprovalStages());
    }

    private WorkflowTransitionRules rules(
            String roles,
            String conditions,
            String validators,
            boolean requireAssignee,
            boolean requireAcceptanceCriteria,
            boolean requireStoryPoints) {
        WorkflowTransitionRules rules = new WorkflowTransitionRules(7L);
        rules.updateConfiguration(
                roles,
                conditions,
                validators,
                requireAssignee,
                requireAcceptanceCriteria,
                requireStoryPoints);
        ReflectionTestUtils.setField(rules, "id", 1L);
        return rules;
    }
}
