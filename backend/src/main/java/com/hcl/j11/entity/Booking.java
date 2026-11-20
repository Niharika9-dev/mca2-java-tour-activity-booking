package com.hcl.j11.entity;

import com.hcl.j11.entity.enums.BookingStatus;
import jakarta.persistence.Column;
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
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** A traveler's reservation on a schedule (Angular `Booking`). */
@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "booking_id")
    private Long bookingId;

    /** Human-friendly reference, e.g. J11-261128-K7QX. */
    @Column(name = "booking_ref", nullable = false, unique = true, length = 20)
    private String bookingRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "traveler_id", nullable = false)
    private User traveler;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "schedule_id", nullable = false)
    private ActivitySchedule schedule;

    @Column(name = "participant_count", nullable = false)
    private int participantCount;

    @Column(name = "total_amount_inr", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmountInr;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_status", nullable = false, length = 10)
    private BookingStatus bookingStatus = BookingStatus.PENDING;

    @Column(name = "special_notes", length = 300)
    private String specialNotes;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    protected Booking() {
    }

    public Booking(String bookingRef, User traveler, ActivitySchedule schedule, int participantCount,
                   BigDecimal totalAmountInr, String specialNotes) {
        this.bookingRef = bookingRef;
        this.traveler = traveler;
        this.schedule = schedule;
        this.participantCount = participantCount;
        this.totalAmountInr = totalAmountInr;
        this.specialNotes = specialNotes;
    }

    public boolean isActive() {
        return bookingStatus == BookingStatus.PENDING || bookingStatus == BookingStatus.CONFIRMED;
    }

    public void cancel() {
        this.bookingStatus = BookingStatus.CANCELLED;
        this.cancelledAt = Instant.now();
    }

    public Long getBookingId() { return bookingId; }
    public String getBookingRef() { return bookingRef; }
    public User getTraveler() { return traveler; }
    public Long getTravelerId() { return traveler == null ? null : traveler.getUserId(); }
    public ActivitySchedule getSchedule() { return schedule; }
    public Long getScheduleId() { return schedule == null ? null : schedule.getScheduleId(); }
    public int getParticipantCount() { return participantCount; }
    public BigDecimal getTotalAmountInr() { return totalAmountInr; }
    public BookingStatus getBookingStatus() { return bookingStatus; }
    public void setBookingStatus(BookingStatus bookingStatus) { this.bookingStatus = bookingStatus; }
    public String getSpecialNotes() { return specialNotes; }
    public void setSpecialNotes(String specialNotes) { this.specialNotes = specialNotes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getCancelledAt() { return cancelledAt; }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Booking other && bookingId != null && bookingId.equals(other.bookingId));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(Booking.class);
    }
}
