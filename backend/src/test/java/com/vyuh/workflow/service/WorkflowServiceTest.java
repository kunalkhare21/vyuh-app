package com.vyuh.workflow.service;

import com.vyuh.workflow.ProjectWorkflow;
import com.vyuh.workflow.ProjectWorkflowRepository;
import com.vyuh.workflow.WorkflowStatus;
import com.vyuh.workflow.WorkflowStatusRepository;
import com.vyuh.workflow.WorkflowTransition;
import com.vyuh.workflow.WorkflowTransitionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkflowServiceTest {

    @Mock
    private ProjectWorkflowRepository workflowRepository;

    @Mock
    private WorkflowStatusRepository statusRepository;

    @Mock
    private WorkflowTransitionRepository transitionRepository;

    @InjectMocks
    private WorkflowService workflowService;

    private final Long projectId = 1L;
    private final Long workflowId = 10L;

    private WorkflowStatus openStatus;
    private WorkflowStatus inProgressStatus;
    private WorkflowStatus inactiveStatus;

    @BeforeEach
    void setUp() {
        openStatus = createStatus(1L, workflowId, "OPEN", true, true);
        inProgressStatus = createStatus(2L, workflowId, "IN_PROGRESS", false, true);
        inactiveStatus = createStatus(3L, workflowId, "ARCHIVED", false, false);
    }

    private WorkflowStatus createStatus(
            Long id,
            Long workflowId,
            String key,
            boolean initial,
            boolean active) {

        WorkflowStatus status = new WorkflowStatus(
                workflowId,
                key,
                key,
                "TODO",
                1,
                initial,
                active
        );

        ReflectionTestUtils.setField(status, "id", id);
        return status;
    }

    @Test
    void createDefaultWorkflowCreatesFourStatusesAndTwelveTransitions() {
        ProjectWorkflow workflow = mock(ProjectWorkflow.class);

        when(workflowRepository.existsByProjectId(projectId)).thenReturn(false);
        when(workflowRepository.saveAndFlush(any(ProjectWorkflow.class)))
                .thenReturn(workflow);
        when(workflow.getId()).thenReturn(workflowId);

        List<WorkflowStatus> savedStatuses = List.of(
                createStatus(1L, workflowId, "OPEN", true, true),
                createStatus(2L, workflowId, "IN_PROGRESS", false, true),
                createStatus(3L, workflowId, "IN_REVIEW", false, true),
                createStatus(4L, workflowId, "DONE", false, true)
        );

        when(statusRepository.saveAllAndFlush(anyList()))
                .thenReturn(savedStatuses);

        when(transitionRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProjectWorkflow result =
                workflowService.createDefaultWorkflow(projectId);

        assertSame(workflow, result);

        verify(workflowRepository).saveAndFlush(any(ProjectWorkflow.class));
        verify(statusRepository).saveAllAndFlush(argThat(
                statuses -> ((java.util.Collection<?>) statuses).size() == 4
        ));
        verify(transitionRepository).saveAll(argThat(
                transitions -> ((java.util.Collection<?>) transitions).size() == 12
        ));
    }

    @Test
    void createDefaultWorkflowReturnsExistingWorkflow() {
        ProjectWorkflow workflow = mock(ProjectWorkflow.class);

        when(workflowRepository.existsByProjectId(projectId)).thenReturn(true);
        when(workflowRepository.findByProjectId(projectId))
                .thenReturn(Optional.of(workflow));

        ProjectWorkflow result =
                workflowService.createDefaultWorkflow(projectId);

        assertSame(workflow, result);
        verify(workflowRepository, never()).saveAndFlush(any());
        verifyNoInteractions(statusRepository, transitionRepository);
    }

    @Test
    void createDefaultWorkflowRejectsMissingExistingWorkflow() {
        when(workflowRepository.existsByProjectId(projectId)).thenReturn(true);
        when(workflowRepository.findByProjectId(projectId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> workflowService.createDefaultWorkflow(projectId)
        );

        verifyNoInteractions(statusRepository, transitionRepository);
    }

    @Test
    void getInitialStatusReturnsActiveInitialStatus() {
        ProjectWorkflow workflow = mock(ProjectWorkflow.class);

        when(workflowRepository.findByProjectId(projectId))
                .thenReturn(Optional.of(workflow));
        when(workflow.getId()).thenReturn(workflowId);
        when(statusRepository.findFirstByWorkflowIdAndInitialTrueAndActiveTrue(workflowId))
                .thenReturn(Optional.of(openStatus));

        assertSame(
                openStatus,
                workflowService.getInitialStatusForProject(projectId)
        );
    }

    @Test
    void getInitialStatusRejectsWorkflowWithoutInitialStatus() {
        ProjectWorkflow workflow = mock(ProjectWorkflow.class);

        when(workflowRepository.findByProjectId(projectId))
                .thenReturn(Optional.of(workflow));
        when(workflow.getId()).thenReturn(workflowId);
        when(statusRepository.findFirstByWorkflowIdAndInitialTrueAndActiveTrue(workflowId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> workflowService.getInitialStatusForProject(projectId)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void getInitialStatusRejectsMissingWorkflow() {
        when(workflowRepository.findByProjectId(projectId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> workflowService.getInitialStatusForProject(projectId)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void getActiveStatusReturnsMatchingActiveStatus() {
        ProjectWorkflow workflow = mock(ProjectWorkflow.class);

        when(workflowRepository.findByProjectId(projectId))
                .thenReturn(Optional.of(workflow));
        when(workflow.getId()).thenReturn(workflowId);
        when(statusRepository.findByWorkflowIdAndStatusKey(
                workflowId, "IN_PROGRESS"))
                .thenReturn(Optional.of(inProgressStatus));

        assertSame(
                inProgressStatus,
                workflowService.getActiveStatusForProject(
                        projectId, "IN_PROGRESS")
        );
    }

    @Test
    void getActiveStatusNormalizesStatusKey() {
        ProjectWorkflow workflow = mock(ProjectWorkflow.class);

        when(workflowRepository.findByProjectId(projectId))
                .thenReturn(Optional.of(workflow));
        when(workflow.getId()).thenReturn(workflowId);
        when(statusRepository.findByWorkflowIdAndStatusKey(
                workflowId, "IN_PROGRESS"))
                .thenReturn(Optional.of(inProgressStatus));

        assertSame(
                inProgressStatus,
                workflowService.getActiveStatusForProject(
                        projectId, " in_progress ")
        );
    }

    @Test
    void getActiveStatusRejectsUnknownStatus() {
        ProjectWorkflow workflow = mock(ProjectWorkflow.class);

        when(workflowRepository.findByProjectId(projectId))
                .thenReturn(Optional.of(workflow));
        when(workflow.getId()).thenReturn(workflowId);
        when(statusRepository.findByWorkflowIdAndStatusKey(
                workflowId, "UNKNOWN"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> workflowService.getActiveStatusForProject(
                        projectId, "UNKNOWN")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void getActiveStatusRejectsInactiveStatus() {
        ProjectWorkflow workflow = mock(ProjectWorkflow.class);

        when(workflowRepository.findByProjectId(projectId))
                .thenReturn(Optional.of(workflow));
        when(workflow.getId()).thenReturn(workflowId);
        when(statusRepository.findByWorkflowIdAndStatusKey(
                workflowId, "ARCHIVED"))
                .thenReturn(Optional.of(inactiveStatus));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> workflowService.getActiveStatusForProject(
                        projectId, "ARCHIVED")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void validateTransitionAcceptsEnabledTransition() {
        when(transitionRepository
                .findByWorkflowIdAndFromStatusIdAndToStatusIdAndEnabledTrue(
                        workflowId, 1L, 2L))
                .thenReturn(Optional.of(mock(WorkflowTransition.class)));

        assertDoesNotThrow(
                () -> workflowService.validateTransition(
                        openStatus, inProgressStatus)
        );
    }

    @Test
    void validateTransitionRejectsNullStatus() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> workflowService.validateTransition(
                        openStatus, null)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verifyNoInteractions(transitionRepository);
    }

    @Test
    void validateTransitionRejectsInactiveStatus() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> workflowService.validateTransition(
                        openStatus, inactiveStatus)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verifyNoInteractions(transitionRepository);
    }

    @Test
    void validateTransitionRejectsDifferentWorkflows() {
        WorkflowStatus otherWorkflowStatus =
                createStatus(4L, 99L, "DONE", false, true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> workflowService.validateTransition(
                        openStatus, otherWorkflowStatus)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verifyNoInteractions(transitionRepository);
    }

    @Test
    void validateTransitionRejectsMissingWorkflowId() {
        WorkflowStatus statusWithoutWorkflow =
                createStatus(4L, null, "DONE", false, true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> workflowService.validateTransition(
                        openStatus, statusWithoutWorkflow)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verifyNoInteractions(transitionRepository);
    }

    @Test
    void validateTransitionRejectsMissingEnabledTransition() {
        when(transitionRepository
                .findByWorkflowIdAndFromStatusIdAndToStatusIdAndEnabledTrue(
                        workflowId, 1L, 2L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> workflowService.validateTransition(
                        openStatus, inProgressStatus)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }
}