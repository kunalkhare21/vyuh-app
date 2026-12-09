package com.vyuh.notification;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.issue.watcher.IssueWatcherRepository;
import com.vyuh.project.ProjectRepository;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private static final Pattern MENTION_PATTERN =
            Pattern.compile("@([A-Za-z0-9._-]+)");

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final IssueRepository issueRepository;
    private final ProjectRepository projectRepository;
    private final IssueWatcherRepository watcherRepository;
    private final NotificationEmailSender emailSender;

    public NotificationService(
            NotificationRepository notificationRepository,
            NotificationPreferenceRepository preferenceRepository,
            WorkspaceMembershipRepository membershipRepository,
            UserRepository userRepository,
            IssueRepository issueRepository,
            ProjectRepository projectRepository,
            IssueWatcherRepository watcherRepository,
            NotificationEmailSender emailSender) {
        this.notificationRepository = notificationRepository;
        this.preferenceRepository = preferenceRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.issueRepository = issueRepository;
        this.projectRepository = projectRepository;
        this.watcherRepository = watcherRepository;
        this.emailSender = emailSender;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listNotifications(
            Long workspaceId,
            Long userId) {
        ensureWorkspaceAccess(workspaceId, userId);
        return notificationRepository
                .findAllByWorkspaceIdAndUserIdOrderByCreatedAtDesc(
                        workspaceId, userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void markNotificationRead(
            Long workspaceId,
            Long notificationId,
            Long userId) {
        Notification notification = findOwnedNotification(
                workspaceId, notificationId, userId);
        if (!notification.isRead()) {
            notification.markRead();
            notificationRepository.save(notification);
        }
    }

    @Transactional
    public void markNotificationUnread(
            Long workspaceId,
            Long notificationId,
            Long userId) {
        Notification notification = findOwnedNotification(
                workspaceId, notificationId, userId);
        if (notification.isRead()) {
            notification.markUnread();
            notificationRepository.save(notification);
        }
    }

    @Transactional
    public int markAllNotificationsRead(Long workspaceId, Long userId) {
        ensureWorkspaceAccess(workspaceId, userId);
        List<Notification> unread = notificationRepository
                .findAllByWorkspaceIdAndUserIdAndReadFalseOrderByCreatedAtDesc(
                        workspaceId, userId);
        unread.forEach(Notification::markRead);
        notificationRepository.saveAll(unread);
        return unread.size();
    }

    @Transactional(readOnly = true)
    public NotificationPreferencesResponse getPreferences(
            Long workspaceId,
            Long userId) {
        ensureWorkspaceAccess(workspaceId, userId);
        return preferenceRepository.findByWorkspaceIdAndUserId(
                        workspaceId, userId)
                .map(this::toResponse)
                .orElseGet(() -> new NotificationPreferencesResponse(
                        workspaceId,
                        userId,
                        true,
                        true,
                        true,
                        true,
                        true,
                        false,
                        emailSender.isDeliveryAvailable(),
                        null));
    }

    @Transactional
    public NotificationPreferencesResponse updatePreferences(
            Long workspaceId,
            Long userId,
            NotificationPreferencesRequest request) {
        ensureWorkspaceAccess(workspaceId, userId);
        if (request == null
                || request.mentionsEnabled() == null
                || request.commentsEnabled() == null
                || request.assignmentsEnabled() == null
                || request.issueUpdatesEnabled() == null
                || request.workflowApprovalsEnabled() == null
                || request.emailEnabled() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "All notification preference values are required");
        }
        NotificationPreference preference = preferenceRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseGet(() -> new NotificationPreference(
                        workspaceId, userId, true, true, true, true, true, false));
        preference.update(
                request.mentionsEnabled(),
                request.commentsEnabled(),
                request.assignmentsEnabled(),
                request.issueUpdatesEnabled(),
                request.workflowApprovalsEnabled(),
                request.emailEnabled());
        return toResponse(preferenceRepository.save(preference));
    }

    @Transactional
    public void notifyMentionedUsers(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long actorUserId,
            String content,
            List<Long> explicitlyMentionedUserIds) {
        Issue issue = requireIssueAccess(
                workspaceId, projectId, issueId, actorUserId);
        List<WorkspaceMembership> members =
                membershipRepository.findAllByWorkspaceId(workspaceId);
        Set<Long> workspaceMemberIds = members.stream()
                .map(WorkspaceMembership::getUserId)
                .collect(Collectors.toSet());

        Set<Long> selectedIds = explicitlyMentionedUserIds == null
                ? Set.of()
                : explicitlyMentionedUserIds.stream()
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());
        if (!workspaceMemberIds.containsAll(selectedIds)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Mentions may only target current workspace members");
        }

        Set<Long> mentionedIds = new HashSet<>(selectedIds);
        mentionedIds.addAll(resolveMentionedUserIds(members, content));
        for (Long targetUserId : mentionedIds) {
            createNotification(
                    workspaceId,
                    issue,
                    actorUserId,
                    targetUserId,
                    "MENTION",
                    "Mentioned in issue",
                    "You were mentioned in " + issueLabel(issue),
                    NotificationCategory.MENTION);
        }
    }

    @Transactional
    public void notifyAssignment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long actorUserId,
            Long assigneeId) {
        if (assigneeId == null) {
            return;
        }
        Issue issue = requireIssueAccess(
                workspaceId, projectId, issueId, actorUserId);
        createNotification(
                workspaceId,
                issue,
                actorUserId,
                assigneeId,
                "ASSIGNMENT",
                "Issue assigned to you",
                "You were assigned to " + issueLabel(issue),
                NotificationCategory.ASSIGNMENT);
    }

    @Transactional
    public void notifyIssueUpdated(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long actorUserId,
            String changeDescription) {
        Issue issue = requireIssueAccess(
                workspaceId, projectId, issueId, actorUserId);
        Set<Long> recipients = watcherRepository
                .findAllByIssueIdOrderByCreatedAtAsc(issueId)
                .stream()
                .map(watcher -> watcher.getUserId())
                .collect(Collectors.toCollection(HashSet::new));
        recipients.add(issue.getReporterId());
        if (issue.getAssigneeId() != null) {
            recipients.add(issue.getAssigneeId());
        }
        for (Long recipient : recipients) {
            createNotification(
                    workspaceId,
                    issue,
                    actorUserId,
                    recipient,
                    "ISSUE_UPDATE",
                    "Issue updated",
                    changeDescription + ": " + issueLabel(issue),
                    NotificationCategory.ISSUE_UPDATE);
        }
    }

    @Transactional
    public void notifyComment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long actorUserId) {
        Issue issue = requireIssueAccess(
                workspaceId, projectId, issueId, actorUserId);
        Set<Long> recipients = watcherRepository
                .findAllByIssueIdOrderByCreatedAtAsc(issueId)
                .stream()
                .map(watcher -> watcher.getUserId())
                .collect(Collectors.toCollection(HashSet::new));
        recipients.add(issue.getReporterId());
        if (issue.getAssigneeId() != null) {
            recipients.add(issue.getAssigneeId());
        }
        for (Long recipient : recipients) {
            createNotification(
                    workspaceId,
                    issue,
                    actorUserId,
                    recipient,
                    "COMMENT",
                    "New comment",
                    "A new comment was added to " + issueLabel(issue),
                    NotificationCategory.COMMENT);
        }
    }

    @Transactional
    public void notifyApprovalStage(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long actorUserId,
            Long approverUserId,
            String approverRole,
            String stageName) {
        Issue issue = requireIssueAccess(
                workspaceId, projectId, issueId, actorUserId);
        Set<Long> recipients = new HashSet<>();
        if (approverUserId != null) {
            if (membershipRepository.existsByWorkspaceIdAndUserId(
                    workspaceId, approverUserId)) {
                recipients.add(approverUserId);
            }
        } else if (approverRole != null) {
            membershipRepository.findAllByWorkspaceId(workspaceId).stream()
                    .filter(member -> approverRole.equalsIgnoreCase(
                            member.getRole()))
                    .map(WorkspaceMembership::getUserId)
                    .forEach(recipients::add);
        }
        for (Long recipient : recipients) {
            createNotification(
                    workspaceId,
                    issue,
                    actorUserId,
                    recipient,
                    "WORKFLOW_APPROVAL",
                    "Approval requested",
                    "Your approval is requested for " + issueLabel(issue)
                            + " (" + stageName + ")",
                    NotificationCategory.WORKFLOW_APPROVAL);
        }
    }

    @Transactional
    public void notifyApprovalDecision(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long actorUserId,
            Long requesterId,
            boolean approved,
            String stageName) {
        Issue issue = requireIssueAccess(
                workspaceId, projectId, issueId, actorUserId);
        createNotification(
                workspaceId,
                issue,
                actorUserId,
                requesterId,
                "WORKFLOW_APPROVAL",
                approved ? "Workflow approval advanced" : "Workflow approval rejected",
                approved
                        ? "Approval stage " + stageName + " was approved for "
                                + issueLabel(issue)
                        : "Approval stage " + stageName + " was rejected for "
                                + issueLabel(issue),
                NotificationCategory.WORKFLOW_APPROVAL);
    }

    private Notification findOwnedNotification(
            Long workspaceId,
            Long notificationId,
            Long userId) {
        ensureWorkspaceAccess(workspaceId, userId);
        Notification notification = notificationRepository
                .findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Notification not found"));
        if (!Objects.equals(notification.getWorkspaceId(), workspaceId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Notification not found");
        }
        return notification;
    }

    private Issue requireIssueAccess(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long actorUserId) {
        ensureWorkspaceAccess(workspaceId, actorUserId);
        projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));
        return issueRepository.findByIdAndProjectId(issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Issue not found"));
    }

    private void ensureWorkspaceAccess(Long workspaceId, Long userId) {
        if (!membershipRepository.existsByWorkspaceIdAndUserId(
                workspaceId, userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have access to this workspace");
        }
    }

    private Set<Long> resolveMentionedUserIds(
            List<WorkspaceMembership> members,
            String content) {
        if (content == null || content.isBlank()) {
            return Set.of();
        }
        Set<String> mentionKeys = new HashSet<>();
        Matcher matcher = MENTION_PATTERN.matcher(content);
        while (matcher.find()) {
            mentionKeys.add(normalizeMentionKey(matcher.group(1)));
        }
        if (mentionKeys.isEmpty()) {
            return Set.of();
        }

        List<Long> userIds = members.stream()
                .map(WorkspaceMembership::getUserId)
                .toList();
        Map<Long, User> users = userRepository.findAllById(userIds)
                .stream()
                .collect(Collectors.toMap(User::getId, user -> user));
        return users.values().stream()
                .filter(user -> mentionKeys.contains(
                                normalizeMentionKey(emailAlias(user.getEmail())))
                        || mentionKeys.contains(
                                normalizeMentionKey(user.getFullName())))
                .map(User::getId)
                .collect(Collectors.toSet());
    }

    private void createNotification(
            Long workspaceId,
            Issue issue,
            Long actorUserId,
            Long targetUserId,
            String type,
            String title,
            String message,
            NotificationCategory category) {
        if (targetUserId == null || Objects.equals(targetUserId, actorUserId)
                || !membershipRepository.existsByWorkspaceIdAndUserId(
                        workspaceId, targetUserId)) {
            return;
        }

        NotificationPreference preference = preferenceRepository
                .findByWorkspaceIdAndUserId(workspaceId, targetUserId)
                .orElse(null);
        if (preference != null && !isEnabled(preference, category)) {
            return;
        }

        Notification notification = notificationRepository.saveAndFlush(
                new Notification(
                        workspaceId,
                        targetUserId,
                        issue.getId(),
                        actorUserId,
                        type,
                        title,
                        message));
        if (preference != null && preference.isEmailEnabled()) {
            userRepository.findById(targetUserId)
                    .ifPresent(user -> emailSender.send(
                            notification, user.getEmail()));
        }
    }

    private boolean isEnabled(
            NotificationPreference preference,
            NotificationCategory category) {
        return switch (category) {
            case MENTION -> preference.isMentionsEnabled();
            case COMMENT -> preference.isCommentsEnabled();
            case ASSIGNMENT -> preference.isAssignmentsEnabled();
            case ISSUE_UPDATE -> preference.isIssueUpdatesEnabled();
            case WORKFLOW_APPROVAL ->
                    preference.isWorkflowApprovalsEnabled();
        };
    }

    private String issueLabel(Issue issue) {
        return "issue #" + issue.getIssueNumber() + " \"" + issue.getSummary() + "\"";
    }

    private String normalizeMentionKey(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }

    private String emailAlias(String email) {
        if (email == null || email.isBlank()) {
            return "";
        }
        int separator = email.indexOf('@');
        return separator < 0 ? email : email.substring(0, separator);
    }

    private NotificationResponse toResponse(Notification notification) {
        String actorName = "System";
        if (notification.getActorUserId() != null) {
            actorName = userRepository.findById(notification.getActorUserId())
                    .map(User::getFullName)
                    .orElse("System");
        }
        Long projectId = notification.getIssueId() == null
                ? null
                : issueRepository.findById(notification.getIssueId())
                        .map(Issue::getProjectId)
                        .orElse(null);
        return new NotificationResponse(
                notification.getId(),
                notification.getWorkspaceId(),
                notification.getIssueId(),
                projectId,
                notification.getActorUserId(),
                actorName,
                notification.getNotificationType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.isRead(),
                notification.getCreatedAt(),
                notification.getReadAt());
    }

    private NotificationPreferencesResponse toResponse(
            NotificationPreference preference) {
        return new NotificationPreferencesResponse(
                preference.getWorkspaceId(),
                preference.getUserId(),
                preference.isMentionsEnabled(),
                preference.isCommentsEnabled(),
                preference.isAssignmentsEnabled(),
                preference.isIssueUpdatesEnabled(),
                preference.isWorkflowApprovalsEnabled(),
                preference.isEmailEnabled(),
                emailSender.isDeliveryAvailable(),
                preference.getUpdatedAt());
    }

    private enum NotificationCategory {
        MENTION,
        COMMENT,
        ASSIGNMENT,
        ISSUE_UPDATE,
        WORKFLOW_APPROVAL
    }
}
