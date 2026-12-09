package com.vyuh.issue;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.issue.dto.ChangeIssueStatusRequest;
import com.vyuh.issue.dto.CreateIssueRequest;
import com.vyuh.issue.dto.IssueResponse;
import com.vyuh.issue.dto.UpdateIssueRequest;
import com.vyuh.issue.service.IssueService;
import com.vyuh.user.User;

import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/projects/{projectId}/issues")
@RequiresModule("tasks")
public class IssueController {

    private final IssueService issueService;

    public IssueController(IssueService issueService) {
        this.issueService = issueService;
    }

    @GetMapping
    public List<IssueResponse> listIssues(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user) {

        return issueService.listIssues(
                workspaceId,
                projectId,
                user.getId()
        );
    }

    @GetMapping("/{issueId}")
    public IssueResponse getIssue(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user) {

        return issueService.getIssue(
                workspaceId,
                projectId,
                issueId,
                user.getId()
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IssueResponse createIssue(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateIssueRequest request) {

        return issueService.createIssue(
                workspaceId,
                projectId,
                user.getId(),
                request
        );
    }

    @PutMapping("/{issueId}")
    public IssueResponse updateIssue(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateIssueRequest request) {

        return issueService.updateIssue(
                workspaceId,
                projectId,
                issueId,
                user.getId(),
                request
        );
    }

    @PatchMapping("/{issueId}/status")
    public IssueResponse changeIssueStatus(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ChangeIssueStatusRequest request) {

        return issueService.changeIssueStatus(
                workspaceId,
                projectId,
                issueId,
                user.getId(),
                request
        );
    }

    @GetMapping("/search")
    public List<IssueResponse> searchIssues(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String issueType) {

        return issueService.searchIssues(
                workspaceId,
                projectId,
                user.getId(),
                query,
                status,
                priority,
                issueType
        );
    }

    @GetMapping("/export")
    public ResponseEntity<String> exportIssues(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String issueType) {

        List<IssueResponse> issues = issueService.searchIssues(
                workspaceId,
                projectId,
                user.getId(),
                query,
                status,
                priority,
                issueType
        );

        StringBuilder csv = new StringBuilder();
        csv.append("issueKey,summary,issueType,status,priority,assigneeId\n");

        for (IssueResponse issue : issues) {
            csv.append(issue.issueKey()).append(',')
                    .append(escapeCsv(issue.summary())).append(',')
                    .append(issue.issueType()).append(',')
                    .append(issue.status()).append(',')
                    .append(issue.priority()).append(',')
                    .append(issue.assigneeId() == null ? "" : issue.assigneeId())
                    .append('\n');
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=issues.csv")
                .contentType(MediaType.TEXT_PLAIN)
                .body(csv.toString());
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }

        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            return '"' + escaped + '"';
        }
        return escaped;
    }

    @DeleteMapping("/{issueId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteIssue(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user) {

        issueService.deleteIssue(
                workspaceId,
                projectId,
                issueId,
                user.getId()
        );
    }
}
