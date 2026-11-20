package com.hcl.j11.entity;

import com.hcl.j11.entity.enums.ScheduleStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ActivityScheduleTest {

    private ActivitySchedule slot(int capacity) {
        return new ActivitySchedule(null, LocalDate.of(2026, 12, 6), LocalTime.of(14, 30), capacity, BigDecimal.valueOf(1720));
    }

    @Test
    void capacityOneSlotBecomesFullAfterSingleSeat() {
        ActivitySchedule s = slot(1);
        s.reserveSeats(1);
        assertThat(s.getScheduleStatus()).isEqualTo(ScheduleStatus.FULL);
        assertThat(s.getRemainingSeats()).isZero();
    }

    @Test
    void cannotOverbook() {
        ActivitySchedule s = slot(4);
        s.reserveSeats(3);
        assertThatThrownBy(() -> s.reserveSeats(2))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Only 1 seat(s) left");
    }

    @Test
    void releasingSeatsReopensFullSlot() {
        ActivitySchedule s = slot(2);
        s.reserveSeats(2);
        s.releaseSeats(1);
        assertThat(s.getScheduleStatus()).isEqualTo(ScheduleStatus.OPEN);
        assertThat(s.getRemainingSeats()).isEqualTo(1);
    }
}
