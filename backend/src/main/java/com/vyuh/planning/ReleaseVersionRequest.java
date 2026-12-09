package com.vyuh.planning;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ReleaseVersionRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 60) String version,
        @Size(max = 10000) String description,
        LocalDate releaseDate,
        @Pattern(regexp = "(?i)UNRELEASED|RELEASED") String status
) {
}
