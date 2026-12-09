package com.vyuh.calendar;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
    name = "calendar_events",
    indexes = {
        @Index(name = "idx_calendar_events_workspace_date", columnList = "workspace_id, event_date")
    }
)
public class CalendarEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(name = "project_id")
    private Long projectId;

    @Column(name = "issue_id")
    private Long issueId;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;

    @Column(name = "start_time", nullable = false, length = 5)
    private String startTime;

    @Column(name = "end_time", nullable = false, length = 5)
    private String endTime;

    @Column(length = 150)
    private String location;

    @Column(nullable = false, length = 20)
    private String color = "lav";

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected CalendarEvent() {
    }

    public CalendarEvent(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long createdBy,
            String title,
            LocalDate eventDate,
            String startTime,
            String endTime,
            String location,
            String color) {
        this.workspaceId = workspaceId;
        this.projectId = projectId;
        this.issueId = issueId;
        this.createdBy = createdBy;
        this.title = title;
        this.eventDate = eventDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.location = location;
        this.color = color;
    }

    public Long getId() {
        return id;
    }

    public Long getWorkspaceId() {
        return workspaceId;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getIssueId() {
        return issueId;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public String getTitle() {
        return title;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public String getLocation() {
        return location;
    }

    public String getColor() {
        return color;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void update(
            Long projectId,
            Long issueId,
            String title,
            LocalDate eventDate,
            String startTime,
            String endTime,
            String location,
            String color) {
        this.projectId = projectId;
        this.issueId = issueId;
        this.title = title;
        this.eventDate = eventDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.location = location;
        this.color = color;
    }
}
