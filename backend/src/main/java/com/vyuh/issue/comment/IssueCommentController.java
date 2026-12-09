
package com.vyuh.issue.comment;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.issue.comment.dto.CommentResponse;
import com.vyuh.issue.comment.dto.CreateCommentRequest;
import com.vyuh.user.User;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(
        "/api/workspaces/{workspaceId}/projects/{projectId}/issues/{issueId}/comments"
)
@RequiresModule("tasks")
public class IssueCommentController {

    private final IssueCommentService commentService;

    public IssueCommentController(
            IssueCommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping
    public List<CommentResponse> getComments(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user) {

        return commentService.getComments(
                workspaceId,
                projectId,
                issueId,
                user.getId()
        );
    }

    @PostMapping
    public CommentResponse createComment(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @Valid @RequestBody CreateCommentRequest request,
            @AuthenticationPrincipal User user) {

        return commentService.createComment(
                workspaceId,
                projectId,
                issueId,
                user.getId(),
                request
        );
    }

    @PutMapping("/{commentId}")
    public CommentResponse updateComment(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @PathVariable Long commentId,
            @Valid @RequestBody CreateCommentRequest request,
            @AuthenticationPrincipal User user) {

        return commentService.updateComment(
                workspaceId,
                projectId,
                issueId,
                commentId,
                user.getId(),
                request
        );
    }

    @DeleteMapping("/{commentId}")
    public void deleteComment(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @PathVariable Long commentId,
            @AuthenticationPrincipal User user) {

        commentService.deleteComment(
                workspaceId,
                projectId,
                issueId,
                commentId,
                user.getId()
        );
    }
}
