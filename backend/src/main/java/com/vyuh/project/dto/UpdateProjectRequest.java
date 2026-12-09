
package com.vyuh.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record UpdateProjectRequest(

        @NotBlank(message = "Project name is required")
        @Size(max = 120, message = "Project name must not exceed 120 characters")
        String name,

        @NotBlank(message = "Project key is required")
        @Size(min = 2, max = 20, message = "Project key must be 2-20 characters")
        String projectKey,

        @Size(max = 5000, message = "Description must not exceed 5000 characters")
        String description,

        @Size(max = 20)
        String priority,

        LocalDate startDate,

        LocalDate dueDate
) {
    public UpdateProjectRequest(String name, String projectKey, String description) {
        this(name, projectKey, description, null, null, null);
    }
}
