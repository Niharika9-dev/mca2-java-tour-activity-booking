package com.hcl.j11.entity;

import com.hcl.j11.entity.enums.PaymentMode;
import com.hcl.j11.entity.enums.PaymentStatus;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/** Simulated payment (UPI / CARD / NETBANKING) for a booking. */
@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payment_id")
    private Long paymentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_mode", nullable = false, length = 10)
    private PaymentMode paymentMode;

    @Column(name = "amount_inr", nullable = false, precision = 12, scale = 2)
    private BigDecimal amountInr;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 10)
    private PaymentStatus paymentStatus = PaymentStatus.INITIATED;

    @Column(name = "transaction_ref", nullable = false, unique = true, length = 40)
    private String transactionRef;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "refunded_at")
    private Instant refundedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Payment() {
    }

    public Payment(Booking booking, PaymentMode paymentMode, BigDecimal amountInr, String transactionRef) {
        this.booking = booking;
        this.paymentMode = paymentMode;
        this.amountInr = amountInr;
        this.transactionRef = transactionRef;
    }

    public void markSuccess() {
        this.paymentStatus = PaymentStatus.SUCCESS;
        this.paidAt = Instant.now();
    }

    public void markFailed() {
        this.paymentStatus = PaymentStatus.FAILED;
    }

    public void markRefunded() {
        this.paymentStatus = PaymentStatus.REFUNDED;
        this.refundedAt = Instant.now();
    }

    public Long getPaymentId() { return paymentId; }
    public Booking getBooking() { return booking; }
    public PaymentMode getPaymentMode() { return paymentMode; }
    public BigDecimal getAmountInr() { return amountInr; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public String getTransactionRef() { return transactionRef; }
    public Instant getPaidAt() { return paidAt; }
    public Instant getRefundedAt() { return refundedAt; }
    public Instant getCreatedAt() { return createdAt; }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Payment other && paymentId != null && paymentId.equals(other.paymentId));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(Payment.class);
    }
}
