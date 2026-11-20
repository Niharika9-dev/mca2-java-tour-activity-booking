package com.hcl.j11.dto.activity;

import com.hcl.j11.entity.enums.ActivityCategory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * Angular `ActivityUpsertRequest` (Create / Edit Tour modal) plus optional
 * itinerary / inclusions. {@code operatorId} is honoured only for ADMIN callers.
 */
public record ActivityRequest(
        @NotBlank @Size(min = 5, max = 120, message = "Title must be 5-120 characters") String title,
        @NotBlank @Size(max = 60) String city,
        @NotNull(message = "Category is required") ActivityCategory category,
        @NotNull @DecimalMin(value = "0.5", message = "Duration must be at least 0.5 hours")
        @DecimalMax(value = "72", message = "Duration cannot exceed 72 hours") BigDecimal durationHours,
        @NotNull @DecimalMin(value = "100", message = "Base price must be at least Rs 100")
        @DecimalMax(value = "100000", message = "Base price cannot exceed Rs 1,00,000") BigDecimal basePriceInr,
        @NotBlank @Size(min = 5, max = 200, message = "Meeting point must be 5-200 characters") String meetingPoint,
        @NotBlank @Size(min = 30, max = 1000, message = "Description must be 30-1000 characters") String description,
        @Size(max = 20) List<@Valid ItineraryStepDto> itinerary,
        @Size(max = 20) List<@NotBlank @Size(max = 120) String> inclusions,
        Long operatorId) {
}
