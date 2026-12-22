package com.example.HelpDeskManagementSystem.ticket;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
public class TicketController {

    private final TicketService service;

    // Create
    @PostMapping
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

    // Update
    @PutMapping("/{id}")
    public ResponseEntity<TicketResponse> update(@PathVariable Long id,
            @Valid @RequestBody UpdateTicketRequest request) {

        return ResponseEntity.ok(service.updateTicket(id, request));

    }

    // Delete
    @DeleteMapping("/{id}")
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
            @RequestParam(defaultValue = "0") Integer size) {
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

    // Export CSV
    @GetMapping("/export")
    public ResponseEntity<byte[]> exportTickets(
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
                100);

        String csv = service.exportTickets(request);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"tickets.csv\"")
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    // Assign / Reassign
    @PostMapping("/{id}/assign")
    public ResponseEntity<TicketResponse> assign(@PathVariable Long id,
            @Valid @RequestBody AssignTicketRequest request) {

        return ResponseEntity.ok(service.assignTicket(id, request));
    }

    // Start Working
    @PostMapping("/{id}/start")
    public ResponseEntity<TicketResponse> startWorking(@PathVariable Long id) {

        return ResponseEntity.ok(service.startWorking(id));
    }

    // Hold
    @PostMapping("/{id}/hold")
    public ResponseEntity<TicketResponse> hold(@PathVariable Long id, @Valid @RequestBody TicketReasonRequest request) {

        return ResponseEntity.ok(service.holdTicket(id, request));
    }

    // Continue Working
    @PostMapping("/{id}/continue")
    public ResponseEntity<TicketResponse> continueWorking(@PathVariable Long id) {

        return ResponseEntity.ok(service.continueWorking(id));
    }

    // Resolve
    @PostMapping("/{id}/resolve")
    public ResponseEntity<TicketResponse> resolve(@PathVariable Long id,
            @Valid @RequestBody ResolveTicketRequest request) {

        return ResponseEntity.ok(service.resolveTicket(id, request));
    }

    // Reopen
    @PostMapping("/{id}/reopen")
    public ResponseEntity<TicketResponse> reopen(@PathVariable Long id) {

        return ResponseEntity.ok(service.reopenTicket(id));
    }

    // Confirm Resolution
    @PostMapping("/{id}/confirm")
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
