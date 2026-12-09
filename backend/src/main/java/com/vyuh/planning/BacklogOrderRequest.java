package com.vyuh.planning;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BacklogOrderRequest(
        @NotEmpty @Size(max = 5000) List<Long> issueIds
) {
}
