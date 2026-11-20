package com.hcl.j11.dto.schedule;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/** Angular `ScheduleCreateRequest` (Manage Slots and Dynamic Pricing drawer). Future-date rule is enforced in the service (IST). */
public record ScheduleRequest(
        @NotNull(message = "slotDate is required") LocalDate slotDate,
        @NotNull(message = "startTime is required (HH:mm)") @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @Min(value = 1, message = "Capacity must be 1-200") @Max(value = 200, message = "Capacity must be 1-200") int maxCapacity,
        @NotNull @DecimalMin(value = "100", message = "Price must be at least Rs 100")
        @DecimalMax(value = "200000") BigDecimal effectivePriceInr) {
}
