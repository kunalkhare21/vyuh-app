package com.vyuh.issue.worklog;

import com.vyuh.issue.IssueRepository;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class IssueWorklogService {

    private final IssueWorklogRepository worklogRepository;
    private final IssueRepository issueRepository;
    private final ProjectRepository projectRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;

    public IssueWorklogService(
            IssueWorklogRepository worklogRepository,
            IssueRepository issueRepository,
            ProjectRepository projectRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository) {
        this.worklogRepository = worklogRepository;
        this.issueRepository = issueRepository;
        this.projectRepository = projectRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
    }

    @Transactional
    public List<IssueWorklogResponse> listWorklogs(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId) {
        requireWorkspaceMembership(workspaceId, userId);
        requireIssueAccess(workspaceId, projectId, issueId);

        return worklogRepository.findAllByIssueIdOrderByCreatedAtDesc(issueId)
                .stream()
                .map(IssueWorklogResponse::from)
                .toList();
    }

    @Transactional
    public IssueWorklogResponse createWorklog(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId,
            IssueWorklogRequest request) {
        requireWorkspaceMembership(workspaceId, userId);
        requireIssueAccess(workspaceId, projectId, issueId);
        validateMinutes(request.minutesSpent());

        IssueWorklog worklog = new IssueWorklog(
                projectId,
                issueId,
                userId,
                request.minutesSpent(),
                normalizeComment(request.comment())
        );

        return IssueWorklogResponse.from(worklogRepository.save(worklog));
    }

    @Transactional
    public IssueWorklogResponse updateWorklog(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long worklogId,
            Long userId,
            IssueWorklogRequest request) {
        requireWorkspaceMembership(workspaceId, userId);
        requireIssueAccess(workspaceId, projectId, issueId);
        IssueWorklog worklog = requireWorklog(issueId, worklogId);

        if (!canManageWorklog(workspaceId, userId, worklog)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have permission to edit this worklog"
            );
        }

        validateMinutes(request.minutesSpent());
        worklog.updateDetails(request.minutesSpent(), normalizeComment(request.comment()));

        return IssueWorklogResponse.from(worklogRepository.save(worklog));
    }

    @Transactional
    public void deleteWorklog(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long worklogId,
            Long userId) {
        requireWorkspaceMembership(workspaceId, userId);
        requireIssueAccess(workspaceId, projectId, issueId);
        IssueWorklog worklog = requireWorklog(issueId, worklogId);

        if (!canManageWorklog(workspaceId, userId, worklog)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have permission to delete this worklog"
            );
        }

        worklogRepository.delete(worklog);
    }

    @Transactional
    public long getTotalMinutesSpent(Long workspaceId, Long projectId, Long issueId, Long userId) {
        requireWorkspaceMembership(workspaceId, userId);
        requireIssueAccess(workspaceId, projectId, issueId);
        return worklogRepository.sumMinutesSpentByIssueId(issueId);
    }

    private void requireWorkspaceMembership(Long workspaceId, Long userId) {
        if (!workspaceRepository.existsById(workspaceId)
                || !membershipRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Workspace not found"
            );
        }
    }

    private void requireIssueAccess(Long workspaceId, Long projectId, Long issueId) {
        projectRepository
                .findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"));

        if (issueRepository.findByIdAndProjectId(issueId, projectId).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Issue not found"
            );
        }
    }

    private IssueWorklog requireWorklog(Long issueId, Long worklogId) {
        return worklogRepository.findByIdAndIssueId(worklogId, issueId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Worklog not found"
                ));
    }

    private boolean canManageWorklog(Long workspaceId, Long userId, IssueWorklog worklog) {
        if (worklog.getUserId().equals(userId)) {
            return true;
        }

        WorkspaceMembership membership = membershipRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElse(null);

        if (membership == null) {
            return false;
        }

        String role = membership.getRole();
        return "OWNER".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
    }

    private void validateMinutes(Integer minutesSpent) {
        if (minutesSpent == null || minutesSpent < 1 || minutesSpent > 1440) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Minutes spent must be between 1 and 1440"
            );
        }
    }

    private String normalizeComment(String comment) {
        if (comment == null || comment.isBlank()) {
            return null;
        }
        return comment.trim();
    }
}
