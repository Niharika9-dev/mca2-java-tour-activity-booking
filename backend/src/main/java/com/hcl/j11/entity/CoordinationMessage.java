package com.hcl.j11.entity;

import com.hcl.j11.entity.enums.UserRole;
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

import java.time.Instant;
import java.util.Objects;

/** Traveler <-> operator message on a booking (Angular `CoordinationMessage`). */
@Entity
@Table(name = "coordination_messages")
public class CoordinationMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "message_id")
    private Long messageId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    /** Snapshot of the sender's role at send time. */
    @Enumerated(EnumType.STRING)
    @Column(name = "sender_role", nullable = false, length = 10)
    private UserRole senderRole;

    @Column(name = "message_text", nullable = false, length = 500)
    private String messageText;

    @CreationTimestamp
    @Column(name = "sent_at", nullable = false, updatable = false)
    private Instant sentAt;

    protected CoordinationMessage() {
    }

    public CoordinationMessage(Booking booking, User sender, String messageText) {
        this.booking = booking;
        this.sender = sender;
        this.senderRole = sender.getRole();
        this.messageText = messageText;
    }

    public Long getMessageId() { return messageId; }
    public Booking getBooking() { return booking; }
    public Long getBookingId() { return booking == null ? null : booking.getBookingId(); }
    public User getSender() { return sender; }
    public String getSenderName() { return sender == null ? null : sender.getFullName(); }
    public UserRole getSenderRole() { return senderRole; }
    public String getMessageText() { return messageText; }
    public Instant getSentAt() { return sentAt; }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof CoordinationMessage other && messageId != null && messageId.equals(other.messageId));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(CoordinationMessage.class);
    }
}
