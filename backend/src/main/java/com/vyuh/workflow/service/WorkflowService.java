
package com.vyuh.workflow.service;

import com.vyuh.workflow.ProjectWorkflow;
import com.vyuh.workflow.ProjectWorkflowRepository;
import com.vyuh.workflow.WorkflowStatus;
import com.vyuh.workflow.WorkflowStatusRepository;
import com.vyuh.workflow.WorkflowTransition;
import com.vyuh.workflow.WorkflowTransitionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class WorkflowService {

    private final ProjectWorkflowRepository workflowRepository;
    private final WorkflowStatusRepository statusRepository;
    private final WorkflowTransitionRepository transitionRepository;

    public WorkflowService(
            ProjectWorkflowRepository workflowRepository,
            WorkflowStatusRepository statusRepository,
            WorkflowTransitionRepository transitionRepository) {

        this.workflowRepository = workflowRepository;
        this.statusRepository = statusRepository;
        this.transitionRepository = transitionRepository;
    }

    @Transactional
    public ProjectWorkflow createDefaultWorkflow(Long projectId) {

        if (workflowRepository.existsByProjectId(projectId)) {
            return workflowRepository.findByProjectId(projectId)
                    .orElseThrow(() -> new IllegalStateException(
                            "Workflow already exists but could not be loaded"
                    ));
        }

        ProjectWorkflow workflow = workflowRepository.saveAndFlush(
                new ProjectWorkflow(projectId, "Default Workflow", true)
        );

        List<WorkflowStatus> statuses = List.of(
                new WorkflowStatus(
                        workflow.getId(), "OPEN", "Open",
                        "TODO", 1, true, true
                ),
                new WorkflowStatus(
                        workflow.getId(), "IN_PROGRESS", "In Progress",
                        "IN_PROGRESS", 2, false, true
                ),
                new WorkflowStatus(
                        workflow.getId(), "IN_REVIEW", "In Review",
                        "IN_PROGRESS", 3, false, true
                ),
                new WorkflowStatus(
                        workflow.getId(), "DONE", "Done",
                        "DONE", 4, false, true
                )
        );

        List<WorkflowStatus> savedStatuses =
                statusRepository.saveAllAndFlush(statuses);

        List<WorkflowTransition> transitions = new ArrayList<>();

        for (WorkflowStatus from : savedStatuses) {
            for (WorkflowStatus to : savedStatuses) {
                if (!from.getId().equals(to.getId())) {
                    transitions.add(new WorkflowTransition(
                            workflow.getId(),
                            from.getId(),
                            to.getId(),
                            from.getName() + " to " + to.getName(),
                            true
                    ));
                }
            }
        }

        transitionRepository.saveAll(transitions);

        return workflow;
    }

    @Transactional(readOnly = true)
    public WorkflowStatus getInitialStatusForProject(Long projectId) {

        ProjectWorkflow workflow = requireWorkflow(projectId);

        return statusRepository
                .findFirstByWorkflowIdAndInitialTrueAndActiveTrue(
                        workflow.getId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Project workflow has no active initial status"
                ));
    }

    @Transactional(readOnly = true)
    public WorkflowStatus getActiveStatusForProject(
            Long projectId,
            String statusKey) {

        ProjectWorkflow workflow = requireWorkflow(projectId);
        String normalizedStatusKey = normalizeStatusKey(statusKey);

        WorkflowStatus status = statusRepository
                .findByWorkflowIdAndStatusKey(
                        workflow.getId(),
                        normalizedStatusKey
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "The requested status does not belong to this project workflow"
                ));

        if (!status.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The requested workflow status is inactive"
            );
        }

        return status;
    }

    @Transactional(readOnly = true)
    public WorkflowTransition validateTransition(
            WorkflowStatus fromStatus,
            WorkflowStatus toStatus) {

        if (fromStatus == null || toStatus == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Issue workflow status is not configured"
            );
        }

        if (!fromStatus.isActive() || !toStatus.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Inactive workflow statuses cannot be used"
            );
        }

        if (fromStatus.getWorkflowId() == null
                || toStatus.getWorkflowId() == null
                || !Objects.equals(
                        fromStatus.getWorkflowId(),
                        toStatus.getWorkflowId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Workflow transition must remain within the same workflow"
            );
        }

        return transitionRepository
                .findByWorkflowIdAndFromStatusIdAndToStatusIdAndEnabledTrue(
                        fromStatus.getWorkflowId(),
                        fromStatus.getId(),
                        toStatus.getId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This workflow transition is not allowed"
                ));
    }

    private ProjectWorkflow requireWorkflow(Long projectId) {

        if (projectId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Project ID is required"
            );
        }

        return workflowRepository.findByProjectId(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Project workflow is not configured"
                ));
    }

    private String normalizeStatusKey(String statusKey) {
        return statusKey == null
                ? ""
                : statusKey.trim().toUpperCase(Locale.ROOT);
    }
}
