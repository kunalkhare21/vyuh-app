package com.vyuh.calendar;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CalendarEventRepository extends JpaRepository<CalendarEvent, Long> {
    List<CalendarEvent> findAllByWorkspaceIdOrderByEventDateAscStartTimeAsc(Long workspaceId);
    List<CalendarEvent> findAllByWorkspaceIdAndEventDateOrderByStartTimeAsc(Long workspaceId, LocalDate eventDate);
    List<CalendarEvent> findAllByWorkspaceIdAndEventDateBetweenOrderByEventDateAscStartTimeAsc(
            Long workspaceId, LocalDate fromDate, LocalDate toDate);
    Optional<CalendarEvent> findByIdAndWorkspaceId(Long id, Long workspaceId);
}
