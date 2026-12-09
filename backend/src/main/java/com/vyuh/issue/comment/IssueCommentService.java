
package com.vyuh.issue.comment;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.issue.activity.IssueActivityService;
import com.vyuh.issue.attachment.IssueAttachmentService;
import com.vyuh.issue.comment.dto.CommentResponse;
import com.vyuh.issue.comment.dto.CreateCommentRequest;
import com.vyuh.notification.NotificationService;
import com.vyuh.project.ProjectRepository;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;

import jakarta.persistence.EntityManager;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class IssueCommentService {

    private final IssueCommentRepository commentRepository;
    private final IssueRepository issueRepository;
    private final ProjectRepository projectRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final IssueActivityService activityService;
    private final NotificationService notificationService;
    private final IssueAttachmentService attachmentService;
    private final EntityManager entityManager;

    public IssueCommentService(
            IssueCommentRepository commentRepository,
            IssueRepository issueRepository,
            ProjectRepository projectRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository,
            UserRepository userRepository,
            IssueActivityService activityService,
            NotificationService notificationService,
            IssueAttachmentService attachmentService,
            EntityManager entityManager) {

        this.commentRepository = commentRepository;
        this.issueRepository = issueRepository;
        this.projectRepository = projectRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.activityService = activityService;
        this.notificationService = notificationService;
        this.attachmentService = attachmentService;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getComments(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId) {

        validateIssueAccess(workspaceId, projectId, issueId, userId);

        return commentRepository
                .findAllByIssueIdOrderByCreatedAtAsc(issueId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CommentResponse createComment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId,
            CreateCommentRequest request) {

        Issue issue = validateIssueAccess(
                workspaceId, projectId, issueId, userId);

        String content = request.content().trim();

        if (content.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Comment content is required"
            );
        }

        IssueComment comment = new IssueComment(
                issueId,
                userId,
                content
        );

        comment = commentRepository.saveAndFlush(comment);
        entityManager.refresh(comment);

        activityService.recordActivity(
                issueId,
                userId,
                "COMMENT_ADDED",
                null,
                null,
                "Comment #" + comment.getId()
        );

        notificationService.notifyMentionedUsers(
                workspaceId,
                projectId,
                issueId,
                userId,
                content,
                request.mentionedUserIds());
        notificationService.notifyComment(
                workspaceId, projectId, issueId, userId);

        updateParentIssueTimestamp(issueId, issue);

        return toResponse(comment);
    }

    @Transactional
    public CommentResponse updateComment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long commentId,
            Long userId,
            CreateCommentRequest request) {

        Issue issue = validateIssueAccess(
                workspaceId, projectId, issueId, userId);

        IssueComment comment = findComment(issueId, commentId);

        validateCommentOwner(comment, userId);

        String newContent = request.content().trim();

        if (newContent.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Comment content is required"
            );
        }

        String oldContent = comment.getContent();

        comment.updateContent(newContent);

        comment = commentRepository.saveAndFlush(comment);
        entityManager.refresh(comment);

        activityService.recordActivity(
                issueId,
                userId,
                "COMMENT_UPDATED",
                "comment",
                oldContent,
                newContent
        );

        notificationService.notifyMentionedUsers(
                workspaceId,
                projectId,
                issueId,
                userId,
                newContent,
                request.mentionedUserIds());

        updateParentIssueTimestamp(issueId, issue);

        return toResponse(comment);
    }

    @Transactional
    public void deleteComment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long commentId,
            Long userId) {

        Issue issue = validateIssueAccess(
                workspaceId, projectId, issueId, userId);

        IssueComment comment = findComment(issueId, commentId);

        validateCommentOwner(comment, userId);

        activityService.recordActivity(
                issueId,
                userId,
                "COMMENT_DELETED",
                null,
                "Comment #" + commentId,
                null
        );

        attachmentService.deleteCommentAttachments(workspaceId, projectId, issueId, commentId, userId);
        commentRepository.delete(comment);
        commentRepository.flush();

        updateParentIssueTimestamp(issueId, issue);
    }

    private void updateParentIssueTimestamp(Long issueId, Issue issue) {
        issueRepository.touchUpdatedAt(issueId);
        entityManager.refresh(issue);
    }

    private Issue validateIssueAccess(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId) {

        if (!workspaceRepository.existsById(workspaceId)
                || !membershipRepository.existsByWorkspaceIdAndUserId(
                        workspaceId, userId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Workspace not found"
            );
        }

        projectRepository.findByIdAndWorkspaceId(
                        projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));

        return issueRepository.findByIdAndProjectId(
                        issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Issue not found"
                ));
    }

    private IssueComment findComment(
            Long issueId,
            Long commentId) {

        return commentRepository.findByIdAndIssueId(
                        commentId, issueId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Comment not found"
                ));
    }

    private void validateCommentOwner(
            IssueComment comment,
            Long userId) {

        if (!comment.getUserId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only modify your own comments"
            );
        }
    }

    private CommentResponse toResponse(IssueComment comment) {

        User author = userRepository.findById(comment.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Comment references a missing user"
                ));

        return new CommentResponse(
                comment.getId(),
                comment.getIssueId(),
                comment.getUserId(),
                author.getFullName(),
                comment.getContent(),
                comment.getCreatedAt(),
                comment.getUpdatedAt()
        );
    }
}
