package com.example.HelpDeskManagementSystem.report.service;

import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.apache.commons.csv.CSVPrinter;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import com.example.HelpDeskManagementSystem.approval.entity.TicketApprovalEntity;
import com.example.HelpDeskManagementSystem.audit.service.AuditLogService;
import com.example.HelpDeskManagementSystem.report.dto.ApprovalReportFilter;
import com.example.HelpDeskManagementSystem.report.dto.ApprovalReportRow;
import com.example.HelpDeskManagementSystem.report.dto.TicketReportRow;
import com.example.HelpDeskManagementSystem.report.query.ApprovalSpecification;
import com.example.HelpDeskManagementSystem.report.repository.ApprovalReportRepository;
import com.example.HelpDeskManagementSystem.report.repository.TicketReportRepository;
import com.example.HelpDeskManagementSystem.supportteammember.repository.SupportTeamMemberRepository;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketSearchRequest;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketPageResponse;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.service.TicketService;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.security.CurrentUserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReportService {

    public static final int BATCH_SIZE = 500;

    private final TicketReportRepository ticketReportRepository;
    private final ApprovalReportRepository approvalReportRepository;
    private final TicketService ticketService;
    private final SupportTeamMemberRepository memberRepository;
    private final CurrentUserService currentUserService;
    private final AuditLogService auditLogService;

    public StreamingResponseBody streamTicketReport(TicketSearchRequest request) {
        UserEntity actor = currentUserService.getCurrentActor();
        requireReportAccess(actor);
        ticketService.validateSearchRequest(request);

        Specification<TicketEntity> specification = ticketService.buildAccessSpecification(actor)
                .and(ticketService.buildFilterSpecification(request));

        auditLogService.record(actor.getId(), "REPORT_EXPORT_REQUESTED", "REPORT", "TICKET");

        return output -> {
            try (CSVPrinter printer = new CSVPrinter(new OutputStreamWriter(output, StandardCharsets.UTF_8),
                    ReportCsvWriter.FORMAT)) {
                ReportCsvWriter.printHeader(printer, ReportCsvWriter.TICKET_HEADER);
                int offset = 0;
                boolean hasMore = true;
                while (hasMore) {
                    List<TicketReportRow> rows = ticketReportRepository.findRows(specification, offset, BATCH_SIZE);
                    int count = Math.min(rows.size(), BATCH_SIZE);
                    for (int i = 0; i < count; i++) {
                        printer.printRecord(ReportCsvWriter.toTicketRecord(rows.get(i)));
                    }
                    printer.flush();
                    offset += count;
                    hasMore = count == BATCH_SIZE;
                }
            }
        };
    }

    public TicketPageResponse previewTicketReport(TicketSearchRequest request) {
        UserEntity actor = currentUserService.getCurrentActor();
        requireReportAccess(actor);
        return ticketService.searchTickets(request);
    }

    public List<ApprovalReportRow> previewApprovalReport(ApprovalReportFilter filter, int page, int size) {
        UserEntity actor = currentUserService.getCurrentActor();
        requireReportAccess(actor);
        validateApprovalFilter(filter);

        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        int offset = (int) Math.min((long) safePage * safeSize, Integer.MAX_VALUE);
        Specification<TicketApprovalEntity> specification = approvalAccessSpecification(actor)
                .and(ApprovalSpecification.filter(filter));
        List<ApprovalReportRow> rows = approvalReportRepository.findRows(specification, offset, safeSize);
        return rows.size() > safeSize ? List.copyOf(rows.subList(0, safeSize)) : rows;
    }

    public StreamingResponseBody streamApprovalReport(ApprovalReportFilter filter) {
        UserEntity actor = currentUserService.getCurrentActor();
        requireReportAccess(actor);
        validateApprovalFilter(filter);

        Specification<TicketApprovalEntity> specification = approvalAccessSpecification(actor)
                .and(ApprovalSpecification.filter(filter));

        auditLogService.record(actor.getId(), "REPORT_EXPORT_REQUESTED", "REPORT", "APPROVAL");

        return output -> {
            try (CSVPrinter printer = new CSVPrinter(new OutputStreamWriter(output, StandardCharsets.UTF_8),
                    ReportCsvWriter.FORMAT)) {
                ReportCsvWriter.printHeader(printer, ReportCsvWriter.APPROVAL_HEADER);
                int offset = 0;
                boolean hasMore = true;
                while (hasMore) {
                    List<ApprovalReportRow> rows = approvalReportRepository.findRows(specification, offset, BATCH_SIZE);
                    int count = Math.min(rows.size(), BATCH_SIZE);
                    for (int i = 0; i < count; i++) {
                        printer.printRecord(ReportCsvWriter.toApprovalRecord(rows.get(i)));
                    }
                    printer.flush();
                    offset += count;
                    hasMore = count == BATCH_SIZE;
                }
            }
        };
    }

    private void requireReportAccess(UserEntity actor) {
        boolean allowed = actor.getRoles().stream()
                .anyMatch(role -> "ADMIN".equalsIgnoreCase(role.getCode())
                        || "SUPERVISOR".equalsIgnoreCase(role.getCode()));
        if (!allowed) {
            throw new AccessDeniedException("Only ADMIN and SUPERVISOR can export reports");
        }
    }

    private Specification<TicketApprovalEntity> approvalAccessSpecification(UserEntity actor) {
        if (actor.getRoles().stream().anyMatch(role -> "ADMIN".equalsIgnoreCase(role.getCode()))) {
            return Specification.unrestricted();
        }
        List<Long> teamIds = memberRepository.findByUserIdAndActiveTrue(actor.getId())
                .stream()
                .filter(member -> "SUPERVISOR".equalsIgnoreCase(member.getMemberRole()))
                .map(member -> member.getSupportTeam().getId())
                .distinct()
                .toList();
        return ApprovalSpecification.supportTeams(teamIds);
    }

    private void validateApprovalFilter(ApprovalReportFilter filter) {
        if (filter == null) {
            throw new IllegalArgumentException("Approval report filter cannot be null");
        }
        if (filter.requestedFrom() != null && filter.requestedTo() != null
                && filter.requestedFrom().isAfter(filter.requestedTo())) {
            throw new IllegalArgumentException("requestedFrom cannot be after requestedTo");
        }
    }

    public static void configureCsvHeaders(org.springframework.http.ResponseEntity.BodyBuilder builder,
            String filename) {
        builder.contentType(org.springframework.http.MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\"")
                .header(org.springframework.http.HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate");
    }
}
