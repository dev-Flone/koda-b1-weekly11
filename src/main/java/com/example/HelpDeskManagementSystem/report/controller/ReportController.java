package com.example.HelpDeskManagementSystem.report.controller;

import java.time.Instant;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;
import com.example.HelpDeskManagementSystem.report.dto.ApprovalReportFilter;
import com.example.HelpDeskManagementSystem.report.service.ReportService;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketSearchRequest;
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

    @GetMapping("/approvals")
    public ResponseEntity<StreamingResponseBody> exportApprovalReport(
            @RequestParam(required = false) ApprovalStatus status,
            @RequestParam(required = false) Long supportTeamId,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) TicketStatus ticketStatus,
            @RequestParam(required = false) Instant requestedFrom,
            @RequestParam(required = false) Instant requestedTo,
            @RequestParam(required = false) String search) {
        ApprovalReportFilter filter = new ApprovalReportFilter(
                status, supportTeamId, priority, ticketStatus, requestedFrom, requestedTo, search);

        var builder = ResponseEntity.ok();
        ReportService.configureCsvHeaders(builder, "approval-report.csv");
        return builder.body(reportService.streamApprovalReport(filter));
    }
}
