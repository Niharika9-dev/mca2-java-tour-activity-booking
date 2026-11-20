package com.hcl.j11.entity;

import com.hcl.j11.entity.converter.LocalTimeStringConverter;
import com.hcl.j11.entity.enums.ScheduleStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

/**
 * A bookable date/time slot (Angular `ActivitySchedule`).
 * <p>
 * {@code @Version} gives optimistic locking: two concurrent bookings that both read
 * the same {@code bookedSeats} cannot both commit — the second one fails with
 * {@code ObjectOptimisticLockingFailureException} (mapped to HTTP 409), preventing overbooking.
 */
@Entity
@Table(name = "activity_schedules",
       uniqueConstraints = @UniqueConstraint(name = "uq_schedules_slot", columnNames = {"activity_id", "slot_date", "start_time"}))
public class ActivitySchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "schedule_id")
    private Long scheduleId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private Activity activity;

    @Column(name = "slot_date", nullable = false)
    private LocalDate slotDate;

    @Convert(converter = LocalTimeStringConverter.class)
    @Column(name = "start_time", nullable = false, length = 5)
    private LocalTime startTime;

    @Column(name = "max_capacity", nullable = false)
    private int maxCapacity;

    @Column(name = "booked_seats", nullable = false)
    private int bookedSeats;

    @Column(name = "effective_price_inr", nullable = false, precision = 10, scale = 2)
    private BigDecimal effectivePriceInr;

    @Enumerated(EnumType.STRING)
    @Column(name = "schedule_status", nullable = false, length = 12)
    private ScheduleStatus scheduleStatus = ScheduleStatus.OPEN;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ActivitySchedule() {
    }

    public ActivitySchedule(Activity activity, LocalDate slotDate, LocalTime startTime, int maxCapacity, BigDecimal effectivePriceInr) {
        this.activity = activity;
        this.slotDate = slotDate;
        this.startTime = startTime;
        this.maxCapacity = maxCapacity;
        this.effectivePriceInr = effectivePriceInr;
    }

    /* ── Seat domain logic ── */

    public int getRemainingSeats() {
        return Math.max(0, maxCapacity - bookedSeats);
    }

    public boolean isBookable() {
        return scheduleStatus == ScheduleStatus.OPEN && getRemainingSeats() > 0;
    }

    /** Reserves seats or throws if the slot cannot take them; flips to FULL when capacity is reached. */
    public void reserveSeats(int count) {
        if (count < 1) {
            throw new IllegalArgumentException("Participant count must be at least 1");
        }
        if (!isBookable() || count > getRemainingSeats()) {
            throw new IllegalStateException("Only " + getRemainingSeats() + " seat(s) left for this slot");
        }
        bookedSeats += count;
        if (bookedSeats >= maxCapacity) {
            scheduleStatus = ScheduleStatus.FULL;
        }
    }

    /** Releases seats (cancellation); re-opens a FULL slot. */
    public void releaseSeats(int count) {
        bookedSeats = Math.max(0, bookedSeats - count);
        if (scheduleStatus == ScheduleStatus.FULL && bookedSeats < maxCapacity) {
            scheduleStatus = ScheduleStatus.OPEN;
        }
    }

    public Long getScheduleId() { return scheduleId; }
    public Activity getActivity() { return activity; }
    public Long getActivityId() { return activity == null ? null : activity.getActivityId(); }
    public LocalDate getSlotDate() { return slotDate; }
    public void setSlotDate(LocalDate slotDate) { this.slotDate = slotDate; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public int getMaxCapacity() { return maxCapacity; }
    public void setMaxCapacity(int maxCapacity) { this.maxCapacity = maxCapacity; }
    public int getBookedSeats() { return bookedSeats; }
    public BigDecimal getEffectivePriceInr() { return effectivePriceInr; }
    public void setEffectivePriceInr(BigDecimal effectivePriceInr) { this.effectivePriceInr = effectivePriceInr; }
    public ScheduleStatus getScheduleStatus() { return scheduleStatus; }
    public void setScheduleStatus(ScheduleStatus scheduleStatus) { this.scheduleStatus = scheduleStatus; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof ActivitySchedule other && scheduleId != null && scheduleId.equals(other.scheduleId));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(ActivitySchedule.class);
    }
}
