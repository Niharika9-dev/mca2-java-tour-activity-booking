package com.hcl.j11.dto.schedule;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.hcl.j11.entity.enums.ScheduleStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

/** Angular `ScheduleStatusRequest` (slot manifest trip-status selector). */
public record ScheduleStatusRequest(
        @NotNull(message = "scheduleStatus is required") ScheduleStatus scheduleStatus,
        LocalDate newSlotDate,
        @JsonFormat(pattern = "HH:mm") LocalTime newStartTime,
        @Size(max = 400, message = "Note cannot exceed 400 characters") String noteToTravelers) {
}
