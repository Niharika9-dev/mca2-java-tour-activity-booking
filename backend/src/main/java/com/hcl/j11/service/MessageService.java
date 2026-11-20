package com.hcl.j11.service;

import com.hcl.j11.dto.DtoMapper;
import com.hcl.j11.dto.message.MessageResponse;
import com.hcl.j11.entity.Booking;
import com.hcl.j11.entity.CoordinationMessage;
import com.hcl.j11.entity.User;
import com.hcl.j11.entity.enums.BookingStatus;
import com.hcl.j11.exception.ConflictException;
import com.hcl.j11.exception.ResourceNotFoundException;
import com.hcl.j11.repository.CoordinationMessageRepository;
import com.hcl.j11.repository.UserRepository;
import com.hcl.j11.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Traveler <-> operator coordination thread on a booking. */
@Service
public class MessageService {

    private final CoordinationMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final BookingService bookingService;

    public MessageService(CoordinationMessageRepository messageRepository, UserRepository userRepository,
                          BookingService bookingService) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.bookingService = bookingService;
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> thread(Long bookingId, AppUserPrincipal principal) {
        bookingService.loadAccessible(bookingId, principal);
        return messageRepository.findByBooking_BookingIdOrderBySentAtAsc(bookingId).stream()
                .map(DtoMapper::toMessage).toList();
    }

    @Transactional
    public MessageResponse send(Long bookingId, String messageText, AppUserPrincipal principal) {
        Booking booking = bookingService.loadAccessible(bookingId, principal);
        if (booking.getBookingStatus() == BookingStatus.CANCELLED || booking.getBookingStatus() == BookingStatus.COMPLETED) {
            throw new ConflictException("This conversation is closed because the booking is "
                    + booking.getBookingStatus().name().toLowerCase());
        }
        User sender = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        CoordinationMessage saved = messageRepository.save(new CoordinationMessage(booking, sender, messageText.trim()));
        return DtoMapper.toMessage(saved);
    }
}
