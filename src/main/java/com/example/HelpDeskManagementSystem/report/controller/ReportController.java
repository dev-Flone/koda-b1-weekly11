package com.example.HelpDeskManagementSystem.report.controller;

import java.time.Instant;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;
import com.example.HelpDeskManagementSystem.report.dto.ApprovalReportFilter;
import com.example.HelpDeskManagementSystem.report.dto.ApprovalReportRow;
import com.example.HelpDeskManagementSystem.report.service.ReportService;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketSearchRequest;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketPageResponse;
import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketType;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/tickets/preview")
    public ResponseEntity<TicketPageResponse> previewTicketReport(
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
        TicketSearchRequest request = new TicketSearchRequest(search, categoryId, ticketType, priority, status,
                supportTeamId, assigneeId, createdFrom, createdTo, sortBy, direction, page, size);
        return ResponseEntity.ok(reportService.previewTicketReport(request));
    }

    @GetMapping("/tickets")
    public ResponseEntity<StreamingResponseBody> exportTicketReport(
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
                search, categoryId, ticketType, priority, status,
                supportTeamId, assigneeId, createdFrom, createdTo,
                sortBy, direction, 0, 10);

        var builder = ResponseEntity.ok();
        ReportService.configureCsvHeaders(builder, "ticket-report.csv");
        return builder.body(reportService.streamTicketReport(request));
    }

    @GetMapping("/approvals/preview")
    public ResponseEntity<List<ApprovalReportRow>> previewApprovalReport(
            @RequestParam(required = false) ApprovalStatus status,
            @RequestParam(required = false) Long supportTeamId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) TicketStatus ticketStatus,
            @RequestParam(required = false) Instant requestedFrom,
            @RequestParam(required = false) Instant requestedTo,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        ApprovalReportFilter filter = new ApprovalReportFilter(
                status, supportTeamId, categoryId, priority, ticketStatus, requestedFrom, requestedTo, search);
        return ResponseEntity.ok(reportService.previewApprovalReport(filter, page, size));
    }

    @GetMapping("/approvals")
    public ResponseEntity<StreamingResponseBody> exportApprovalReport(
            @RequestParam(required = false) ApprovalStatus status,
            @RequestParam(required = false) Long supportTeamId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) TicketStatus ticketStatus,
            @RequestParam(required = false) Instant requestedFrom,
            @RequestParam(required = false) Instant requestedTo,
            @RequestParam(required = false) String search) {
        ApprovalReportFilter filter = new ApprovalReportFilter(
                status, supportTeamId, categoryId, priority, ticketStatus, requestedFrom, requestedTo, search);

        var builder = ResponseEntity.ok();
        ReportService.configureCsvHeaders(builder, "approval-report.csv");
        return builder.body(reportService.streamApprovalReport(filter));
    }
}
