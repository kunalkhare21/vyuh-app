package com.vyuh.planning;

import java.time.LocalDate;

public record IssuePlanningRequest(
        Long fixVersionId,
        Long affectedVersionId,
        LocalDate startDate,
        LocalDate dueDate
) {
}
