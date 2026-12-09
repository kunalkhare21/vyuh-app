package com.vyuh.planning;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record SprintCapacityRequest(
        @NotEmpty @Size(max = 100) List<@Valid MemberCapacity> members
) {
    public record MemberCapacity(
            @NotNull Long userId,
            @NotNull @DecimalMin("0.0") @Digits(integer = 5, fraction = 2)
            BigDecimal capacityPoints
    ) {
    }
}
