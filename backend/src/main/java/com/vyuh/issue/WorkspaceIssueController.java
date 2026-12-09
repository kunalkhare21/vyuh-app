package com.vyuh.issue;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.issue.dto.IssueResponse;
import com.vyuh.issue.service.IssueService;
import com.vyuh.user.User;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/issues")
@RequiresModule("tasks")
public class WorkspaceIssueController {

    private final IssueService issueService;

    public WorkspaceIssueController(IssueService issueService) {
        this.issueService = issueService;
    }

    @GetMapping
    public List<IssueResponse> listWorkspaceIssues(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal User user) {
        return issueService.listWorkspaceIssues(workspaceId, user.getId());
    }
}
