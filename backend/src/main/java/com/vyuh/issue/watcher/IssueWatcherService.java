package com.vyuh.issue.watcher;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.project.ProjectRepository;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class IssueWatcherService {

    private final IssueWatcherRepository watcherRepository;
    private final IssueRepository issueRepository;
    private final ProjectRepository projectRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final UserRepository userRepository;

    public IssueWatcherService(
            IssueWatcherRepository watcherRepository,
            IssueRepository issueRepository,
            ProjectRepository projectRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository,
            UserRepository userRepository) {
        this.watcherRepository = watcherRepository;
        this.issueRepository = issueRepository;
        this.projectRepository = projectRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<IssueWatcherResponse> listWatchers(Long workspaceId, Long projectId, Long issueId, Long userId) {
        validateIssueAccess(workspaceId, projectId, issueId, userId);

        Set<Long> currentMemberIds = membershipRepository
                .findAllByWorkspaceId(workspaceId)
                .stream()
                .map(member -> member.getUserId())
                .collect(Collectors.toSet());

        List<Long> watcherUserIds = watcherRepository.findAllByIssueIdOrderByCreatedAtAsc(issueId)
                .stream()
                .map(IssueWatcher::getUserId)
                .filter(currentMemberIds::contains)
                .toList();

        Map<Long, User> users = userRepository.findAllById(watcherUserIds)
                .stream()
                .collect(Collectors.toMap(User::getId, user -> user));

        return watcherUserIds.stream()
                .filter(users::containsKey)
                .map(user -> {
                    User watcher = users.get(user);
                    return new IssueWatcherResponse(
                            watcher.getId(),
                            watcher.getFullName(),
                            watcher.getEmail(),
                            true
                    );
                })
                .toList();
    }

    @Transactional
    public IssueWatcherResponse toggleWatch(Long workspaceId, Long projectId, Long issueId, Long userId) {
        validateIssueAccess(workspaceId, projectId, issueId, userId);

        User currentUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (watcherRepository.existsByIssueIdAndUserId(issueId, userId)) {
            watcherRepository.findByIssueIdAndUserId(issueId, userId)
                    .ifPresent(watcherRepository::delete);
            return new IssueWatcherResponse(userId, currentUser.getFullName(), currentUser.getEmail(), false);
        }

        watcherRepository.saveAndFlush(new IssueWatcher(issueId, userId));
        return new IssueWatcherResponse(userId, currentUser.getFullName(), currentUser.getEmail(), true);
    }

    private Issue validateIssueAccess(Long workspaceId, Long projectId, Long issueId, Long userId) {
        if (!workspaceRepository.existsById(workspaceId)
                || !membershipRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found");
        }

        projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));

        return issueRepository.findByIdAndProjectId(issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Issue not found"));
    }
}
