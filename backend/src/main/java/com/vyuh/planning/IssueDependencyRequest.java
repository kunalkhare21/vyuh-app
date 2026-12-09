package com.vyuh.planning;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record IssueDependencyRequest(
        @NotNull Long linkedIssueId,
        @NotNull @Pattern(regexp = "(?i)BLOCKS|BLOCKED_BY|RELATES_TO") String linkType
) {
}
