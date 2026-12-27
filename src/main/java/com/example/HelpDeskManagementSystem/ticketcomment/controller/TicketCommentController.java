package com.example.HelpDeskManagementSystem.ticketcomment.controller;


import com.example.HelpDeskManagementSystem.ticketcomment.service.TicketCommentService;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.HelpDeskManagementSystem.ticketcomment.dto.CreateTicketCommentRequest;
import com.example.HelpDeskManagementSystem.ticketcomment.dto.TicketCommentResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/tickets/{ticketId}/comments")
@RequiredArgsConstructor
public class TicketCommentController {

    private final TicketCommentService commentService;

    // Create
    @PostMapping
    public ResponseEntity<TicketCommentResponse> create(@PathVariable Long ticketId,
            @Valid @RequestBody CreateTicketCommentRequest request) {

        TicketCommentResponse response = commentService.createComment(ticketId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Find Comments
    @GetMapping
    public ResponseEntity<List<TicketCommentResponse>> findComments(@PathVariable Long ticketId) {

        return ResponseEntity.ok(commentService.findComments(ticketId));
    }
}
