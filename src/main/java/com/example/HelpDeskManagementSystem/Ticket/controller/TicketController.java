package com.example.HelpDeskManagementSystem.ticket.controller;


import com.example.HelpDeskManagementSystem.report.service.ReportService;
import com.example.HelpDeskManagementSystem.ticket.dto.CreateTicketRequest;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketPageResponse;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketResponse;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketSearchRequest;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketStatusSummary;
import com.example.HelpDeskManagementSystem.ticket.dto.UpdateTicketRequest;
import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketType;
import com.example.HelpDeskManagementSystem.ticket.service.TicketService;
import com.example.HelpDeskManagementSystem.tickethistory.dto.TicketHistoryResponse;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.HelpDeskManagementSystem.ticket.dto.AssignTicketRequest;
import com.example.HelpDeskManagementSystem.ticket.dto.ResolveTicketRequest;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketReasonRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('REQUESTER', 'AGENT', 'SUPERVISOR')")
public class TicketController {

    private final TicketService service;
    private final ReportService reportService;

    // Create
    @PostMapping
    @PreAuthorize("hasRole('REQUESTER')")
    public ResponseEntity<TicketResponse> createTicket(@Valid @RequestBody CreateTicketRequest request) {

        TicketResponse response = service.createTicket(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);

    }

    // Find By ID
    @GetMapping("/{id}")
    public ResponseEntity<TicketResponse> findById(@PathVariable Long id) {

        return ResponseEntity.ok(service.findById(id));

    }

    // Find by ReportNumber
    @GetMapping("/report/{reportNumber}")
    public ResponseEntity<TicketResponse> findByReportNumber(@PathVariable String reportNumber) {

        return ResponseEntity.ok(service.findByReportNumber(reportNumber));

    }

    @GetMapping("/summary")
    public ResponseEntity<TicketStatusSummary> summarizeTickets() {
        return ResponseEntity.ok(service.summarizeTickets());
    }

    // Update
    @PutMapping("/{id}")
    public ResponseEntity<TicketResponse> update(@PathVariable Long id,
            @Valid @RequestBody UpdateTicketRequest request) {

        return ResponseEntity.ok(service.updateTicket(id, request));

    }

    // Delete
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('REQUESTER')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        service.deleteTicket(id);

        return ResponseEntity.noContent().build();

    }

    // Search
    @GetMapping
    public ResponseEntity<TicketPageResponse> searchTicket(

            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) TicketType ticketType,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) Long supportTeamId,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) Instant createdFrom,
            @RequestParam(required = false) Instant createdTo,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        TicketSearchRequest request = new TicketSearchRequest(
                search,
                categoryId,
                ticketType,
                priority,
                status,
                supportTeamId,
                assigneeId,
                createdFrom,
                createdTo,
                sortBy,
                direction,
                page,
                size);

        return ResponseEntity.ok(service.searchTickets(request));
    }

    // Export CSV (streaming, role/scope restricted)
    @GetMapping("/export")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ResponseEntity<StreamingResponseBody> exportTickets(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) TicketType ticketType,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) Long supportTeamId,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) Instant createdFrom,
            @RequestParam(required = false) Instant createdTo,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction) {
        TicketSearchRequest request = new TicketSearchRequest(
                search,
                categoryId,
                ticketType,
                priority,
                status,
                supportTeamId,
                assigneeId,
                createdFrom,
                createdTo,
                sortBy,
                direction,
                0,
                10);

        var builder = ResponseEntity.ok();
        ReportService.configureCsvHeaders(builder, "tickets.csv");
        return builder.body(reportService.streamTicketReport(request));
    }

    // Assign / Reassign
    @PostMapping("/{id}/assign")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ResponseEntity<TicketResponse> assign(@PathVariable Long id,
            @Valid @RequestBody AssignTicketRequest request) {

        return ResponseEntity.ok(service.assignTicket(id, request));
    }

    // Start Working
    @PostMapping("/{id}/start")
    @PreAuthorize("hasRole('AGENT')")
    public ResponseEntity<TicketResponse> startWorking(@PathVariable Long id) {

        return ResponseEntity.ok(service.startWorking(id));
    }

    // Hold
    @PostMapping("/{id}/hold")
    @PreAuthorize("hasRole('AGENT')")
    public ResponseEntity<TicketResponse> hold(@PathVariable Long id, @Valid @RequestBody TicketReasonRequest request) {

        return ResponseEntity.ok(service.holdTicket(id, request));
    }

    // Continue Working
    @PostMapping("/{id}/continue")
    @PreAuthorize("hasRole('AGENT')")
    public ResponseEntity<TicketResponse> continueWorking(@PathVariable Long id) {

        return ResponseEntity.ok(service.continueWorking(id));
    }

    // Resolve
    @PostMapping("/{id}/resolve")
    @PreAuthorize("hasRole('AGENT')")
    public ResponseEntity<TicketResponse> resolve(@PathVariable Long id,
            @Valid @RequestBody ResolveTicketRequest request) {

        return ResponseEntity.ok(service.resolveTicket(id, request));
    }

    // Reopen
    @PostMapping("/{id}/reopen")
    @PreAuthorize("hasRole('REQUESTER')")
    public ResponseEntity<TicketResponse> reopen(@PathVariable Long id) {

        return ResponseEntity.ok(service.reopenTicket(id));
    }

    // Confirm Resolution
    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasRole('REQUESTER')")
    public ResponseEntity<TicketResponse> confirm(@PathVariable Long id) {

        return ResponseEntity.ok(service.confirmResolution(id));
    }

    // Cancel
    @PostMapping("/{id}/cancel")
    public ResponseEntity<TicketResponse> cancel(@PathVariable Long id,
            @Valid @RequestBody TicketReasonRequest request) {

        return ResponseEntity.ok(service.cancelTicket(id, request));
    }

    // History
    @GetMapping("/{id}/histories")
    public ResponseEntity<List<TicketHistoryResponse>> getTicketHistories(@PathVariable Long id) {

        return ResponseEntity.ok(service.getTicketHistories(id));
    }

}
