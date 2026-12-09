package com.vyuh.calendar;

import com.vyuh.issue.IssueRepository;
import com.vyuh.project.ProjectRepository;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class CalendarEventService {

    private static final List<String> ALLOWED_COLORS = List.of("lav", "mint", "peach", "pink");

    private final CalendarEventRepository eventRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final ProjectRepository projectRepository;
    private final IssueRepository issueRepository;

    public CalendarEventService(
            CalendarEventRepository eventRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository,
            ProjectRepository projectRepository,
            IssueRepository issueRepository) {
        this.eventRepository = eventRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
        this.projectRepository = projectRepository;
        this.issueRepository = issueRepository;
    }

    @Transactional(readOnly = true)
    public List<CalendarEvent> listEvents(
            Long workspaceId,
            Long userId,
            LocalDate date,
            LocalDate fromDate,
            LocalDate toDate,
            String query) {
        requireMembership(workspaceId, userId);

        List<CalendarEvent> events;
        if (date != null) {
            events = eventRepository.findAllByWorkspaceIdAndEventDateOrderByStartTimeAsc(workspaceId, date);
        } else if (fromDate != null && toDate != null) {
            events = eventRepository.findAllByWorkspaceIdAndEventDateBetweenOrderByEventDateAscStartTimeAsc(
                    workspaceId, fromDate, toDate);
        } else {
            events = eventRepository.findAllByWorkspaceIdOrderByEventDateAscStartTimeAsc(workspaceId);
        }

        if (query == null || query.isBlank()) {
            return events;
        }
        String term = query.trim().toLowerCase(Locale.ROOT);
        return events.stream()
                .filter(e -> (e.getTitle() != null && e.getTitle().toLowerCase(Locale.ROOT).contains(term))
                        || (e.getLocation() != null && e.getLocation().toLowerCase(Locale.ROOT).contains(term)))
                .toList();
    }

    @Transactional
    public CalendarEvent createEvent(Long workspaceId, Long userId, CalendarEventRequest request) {
        requireMembership(workspaceId, userId);
        validateTimes(request.startTime(), request.endTime());
        validateLinks(workspaceId, request.projectId(), request.issueId());

        CalendarEvent event = new CalendarEvent(
                workspaceId,
                request.projectId(),
                request.issueId(),
                userId,
                request.title().trim(),
                request.date(),
                request.startTime(),
                request.endTime(),
                normalizeOptional(request.location(), 150),
                normalizeColor(request.color())
        );
        return eventRepository.save(event);
    }

    @Transactional
    public CalendarEvent updateEvent(
            Long workspaceId,
            Long eventId,
            Long userId,
            CalendarEventRequest request) {
        requireMembership(workspaceId, userId);
        validateTimes(request.startTime(), request.endTime());
        validateLinks(workspaceId, request.projectId(), request.issueId());

        CalendarEvent event = eventRepository.findByIdAndWorkspaceId(eventId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));

        event.update(
                request.projectId(),
                request.issueId(),
                request.title().trim(),
                request.date(),
                request.startTime(),
                request.endTime(),
                normalizeOptional(request.location(), 150),
                normalizeColor(request.color())
        );
        return eventRepository.save(event);
    }

    @Transactional
    public void deleteEvent(Long workspaceId, Long eventId, Long userId) {
        requireMembership(workspaceId, userId);
        CalendarEvent event = eventRepository.findByIdAndWorkspaceId(eventId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        eventRepository.delete(event);
    }

    private void requireMembership(Long workspaceId, Long userId) {
        if (!workspaceRepository.existsById(workspaceId)
                || !membershipRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found");
        }
    }

    private void validateTimes(String startTime, String endTime) {
        if (startTime == null || endTime == null
                || !startTime.matches("^([01]\\d|2[0-3]):[0-5]\\d$")
                || !endTime.matches("^([01]\\d|2[0-3]):[0-5]\\d$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Times must be in HH:mm format");
        }
        if (startTime.compareTo(endTime) >= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be later than start time");
        }
    }

    private void validateLinks(Long workspaceId, Long projectId, Long issueId) {
        if (projectId != null && projectRepository.findByIdAndWorkspaceId(projectId, workspaceId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Related project not found in workspace");
        }
        if (issueId != null) {
            var issue = issueRepository.findById(issueId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Related issue not found"));
            if (projectId != null && !issue.getProjectId().equals(projectId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Related issue does not belong to selected project");
            }
            if (projectRepository.findByIdAndWorkspaceId(issue.getProjectId(), workspaceId).isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Related issue not found in workspace");
            }
        }
    }

    private String normalizeOptional(String value, int maxLen) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.isEmpty()) return null;
        return trimmed.length() > maxLen ? trimmed.substring(0, maxLen) : trimmed;
    }

    private String normalizeColor(String color) {
        if (color == null || color.isBlank()) return "lav";
        String normalized = color.trim().toLowerCase(Locale.ROOT);
        return ALLOWED_COLORS.contains(normalized) ? normalized : "lav";
    }

    public record CalendarEventRequest(
            Long projectId,
            Long issueId,
            String title,
            LocalDate date,
            String startTime,
            String endTime,
            String location,
            String color
    ) {}
}
