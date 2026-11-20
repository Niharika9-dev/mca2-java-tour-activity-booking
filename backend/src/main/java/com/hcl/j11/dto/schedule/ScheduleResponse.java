package com.hcl.j11.dto.schedule;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.hcl.j11.entity.enums.ScheduleStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/** Angular `ActivitySchedule` (+ convenience remainingSeats). */
public record ScheduleResponse(
        Long scheduleId,
        Long activityId,
        LocalDate slotDate,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        int maxCapacity,
        int bookedSeats,
        int remainingSeats,
        BigDecimal effectivePriceInr,
        ScheduleStatus scheduleStatus) {
}
