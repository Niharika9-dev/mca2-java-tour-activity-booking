package com.hcl.j11.repository;

import com.hcl.j11.entity.CoordinationMessage;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface CoordinationMessageRepository extends JpaRepository<CoordinationMessage, Long> {

    @EntityGraph(attributePaths = {"sender"})
    List<CoordinationMessage> findByBooking_BookingIdOrderBySentAtAsc(Long bookingId);

    /** Manifest: message counts / last sender for many bookings in one query. */
    List<CoordinationMessage> findByBooking_BookingIdInOrderBySentAtAsc(Collection<Long> bookingIds);

    long countByBooking_BookingId(Long bookingId);
}
