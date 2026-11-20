package com.hcl.j11.controller;

import com.hcl.j11.dto.message.MessageRequest;
import com.hcl.j11.dto.message.MessageResponse;
import com.hcl.j11.security.AppUserPrincipal;
import com.hcl.j11.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** GET / POST /api/v1/bookings/{bookingId}/messages — booking traveler, owning operator or admin. */
@RestController
@RequestMapping("/api/v1/bookings/{bookingId}/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping
    public List<MessageResponse> thread(@PathVariable Long bookingId, @AuthenticationPrincipal AppUserPrincipal principal) {
        return messageService.thread(bookingId, principal);
    }

    @PostMapping
    public ResponseEntity<MessageResponse> send(@PathVariable Long bookingId, @Valid @RequestBody MessageRequest request,
                                                @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(messageService.send(bookingId, request.messageText(), principal));
    }
}
