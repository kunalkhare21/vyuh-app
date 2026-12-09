package com.vyuh.calendar;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.calendar.CalendarEventService.CalendarEventRequest;
import com.vyuh.user.User;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/events")
@RequiresModule("calendar")
public class CalendarEventController {

    private final CalendarEventService eventService;

    public CalendarEventController(CalendarEventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public List<CalendarEvent> list(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String query) {
        return eventService.listEvents(workspaceId, user.getId(), date, fromDate, toDate, query);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CalendarEvent create(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateOrUpdateEventPayload payload) {
        return eventService.createEvent(workspaceId, user.getId(), payload.toRequest());
    }

    @PutMapping("/{eventId}")
    public CalendarEvent update(
            @PathVariable Long workspaceId,
            @PathVariable Long eventId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateOrUpdateEventPayload payload) {
        return eventService.updateEvent(workspaceId, eventId, user.getId(), payload.toRequest());
    }

    @DeleteMapping("/{eventId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long workspaceId,
            @PathVariable Long eventId,
            @AuthenticationPrincipal User user) {
        eventService.deleteEvent(workspaceId, eventId, user.getId());
    }

    public record CreateOrUpdateEventPayload(
            Long projectId,
            Long issueId,
            @NotBlank @Size(max = 150) String title,
            @NotNull LocalDate date,
            @NotBlank String startTime,
            @NotBlank String endTime,
            @Size(max = 150) String location,
            @Size(max = 20) String color
    ) {
        CalendarEventRequest toRequest() {
            return new CalendarEventRequest(projectId, issueId, title, date, startTime, endTime, location, color);
        }
    }
}
