package com.hcl.j11.dto.schedule;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Angular `ScheduleUpdateRequest`: capacity / price override on an existing slot. */
public record ScheduleUpdateRequest(
        @Min(value = 1, message = "Capacity must be 1-200") @Max(value = 200, message = "Capacity must be 1-200") int maxCapacity,
        @NotNull @DecimalMin(value = "100", message = "Price must be at least Rs 100")
        @DecimalMax(value = "200000") BigDecimal effectivePriceInr) {
}
