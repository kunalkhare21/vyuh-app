package com.vyuh.issue.watcher;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.user.User;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/projects/{projectId}/issues/{issueId}")
@RequiresModule("tasks")
public class IssueWatcherController {

    private final IssueWatcherService watcherService;

    public IssueWatcherController(IssueWatcherService watcherService) {
        this.watcherService = watcherService;
    }

    @GetMapping("/watchers")
    public List<IssueWatcherResponse> listWatchers(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user) {
        return watcherService.listWatchers(workspaceId, projectId, issueId, user.getId());
    }

    @PostMapping("/watchers/toggle")
    @ResponseStatus(HttpStatus.OK)
    public IssueWatcherResponse toggleWatch(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user) {
        return watcherService.toggleWatch(workspaceId, projectId, issueId, user.getId());
    }
}
