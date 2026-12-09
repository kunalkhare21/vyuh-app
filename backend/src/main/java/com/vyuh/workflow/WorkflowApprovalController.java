package com.vyuh.workflow;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.user.User;
import com.vyuh.workflow.dto.WorkflowApprovalActionRequest;
import com.vyuh.workflow.dto.WorkflowApprovalRunResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/projects/{projectId}/issues/{issueId}/workflow")
@RequiresModule("workflows")
public class WorkflowApprovalController {

    private final WorkflowApprovalService approvalService;

    public WorkflowApprovalController(WorkflowApprovalService approvalService) {
        this.approvalService = approvalService;
    }

    @GetMapping("/approvals")
    public List<WorkflowApprovalRunResponse> listApprovals(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user) {
        return approvalService.listApprovals(
                workspaceId, projectId, issueId, user.getId());
    }

    @PostMapping("/transitions/{transitionId}/request-approval")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkflowApprovalRunResponse requestApproval(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @PathVariable Long transitionId,
            @AuthenticationPrincipal User user) {
        return approvalService.requestApproval(
                workspaceId, projectId, issueId, transitionId, user.getId());
    }

    @PostMapping("/approvals/{runId}/approve")
    public WorkflowApprovalRunResponse approve(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @PathVariable Long runId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody(required = false) WorkflowApprovalActionRequest request) {
        return approvalService.approve(
                workspaceId, projectId, issueId, runId, user.getId(), request);
    }

    @PostMapping("/approvals/{runId}/reject")
    public WorkflowApprovalRunResponse reject(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @PathVariable Long runId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody(required = false) WorkflowApprovalActionRequest request) {
        return approvalService.reject(
                workspaceId, projectId, issueId, runId, user.getId(), request);
    }
}
