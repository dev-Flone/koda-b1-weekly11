package com.example.HelpDeskManagementSystem.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;

import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;
import com.example.HelpDeskManagementSystem.audit.service.AuditLogService;
import com.example.HelpDeskManagementSystem.report.dto.ApprovalReportFilter;
import com.example.HelpDeskManagementSystem.report.dto.ApprovalReportRow;
import com.example.HelpDeskManagementSystem.report.dto.TicketReportRow;
import com.example.HelpDeskManagementSystem.report.repository.ApprovalReportRepository;
import com.example.HelpDeskManagementSystem.report.repository.TicketReportRepository;
import com.example.HelpDeskManagementSystem.report.service.ReportService;
import com.example.HelpDeskManagementSystem.role.entity.RoleEntity;
import com.example.HelpDeskManagementSystem.supportteammember.repository.SupportTeamMemberRepository;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketSearchRequest;
import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.service.TicketService;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.security.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private TicketReportRepository ticketReportRepository;
    @Mock
    private ApprovalReportRepository approvalReportRepository;
    @Mock
    private TicketService ticketService;
    @Mock
    private SupportTeamMemberRepository memberRepository;
    @Mock
    private CurrentUserService currentUserService;
    @Mock
    private AuditLogService auditLogService;
    @InjectMocks
    private ReportService reportService;

    private UserEntity admin;
    private UserEntity requester;
    private TicketSearchRequest ticketRequest;

    @BeforeEach
    void setUp() {
        admin = user(104L, "ADMIN");
        requester = user(101L, "REQUESTER");
        ticketRequest = new TicketSearchRequest(
                null, null, null, null, null, null, null, null, null, null, null, 0, 10);
        lenient().when(ticketService.buildAccessSpecification(any())).thenReturn(Specification.unrestricted());
        lenient().when(ticketService.buildFilterSpecification(any())).thenReturn(Specification.unrestricted());
    }

    @Test
    void adminTicketReportShouldStreamBatchesWithFormulaSanitization() throws Exception {
        when(currentUserService.getCurrentActor()).thenReturn(admin);
        when(ticketReportRepository.findRows(any(), eq(0), eq(ReportService.BATCH_SIZE)))
                .thenReturn(batchOf(ReportService.BATCH_SIZE + 1, "=HYPERLINK(\"bad.test\")"));
        when(ticketReportRepository.findRows(any(), eq(ReportService.BATCH_SIZE), eq(ReportService.BATCH_SIZE)))
                .thenReturn(List.of(row(999L, "Normal title")));

        String csv = streamToString(reportService.streamTicketReport(ticketRequest));

        List<CSVRecord> records = parse(csv);
        assertEquals("ID", records.getFirst().get(0));
        assertEquals(ReportService.BATCH_SIZE + 2, records.size());
        assertTrue(records.get(1).get(2).startsWith("'=HYPERLINK"));
        assertEquals("Normal title", records.get(records.size() - 1).get(2));
        verify(ticketReportRepository, times(2)).findRows(any(), anyInt(), eq(ReportService.BATCH_SIZE));
        verify(auditLogService).record(104L, "REPORT_EXPORT_REQUESTED", "REPORT", "TICKET");
    }

    @Test
    void requesterShouldNotBeAllowedToExportTicketReport() {
        when(currentUserService.getCurrentActor()).thenReturn(requester);

        assertThrows(AccessDeniedException.class,
                () -> reportService.streamTicketReport(ticketRequest));
        verify(ticketReportRepository, never()).findRows(any(), anyInt(), anyInt());
        verify(auditLogService, never()).record(any(), any(), any(), any());
    }

    @Test
    void approvalReportShouldStreamFilteredRowsAndRecordAudit() throws Exception {
        when(currentUserService.getCurrentActor()).thenReturn(admin);
        when(approvalReportRepository.findRows(any(), eq(0), eq(ReportService.BATCH_SIZE)))
                .thenReturn(List.of(new ApprovalReportRow(
                        1L, "TKT-0502", "VPN access", "OPEN", "Rani", "IT Support",
                        ApprovalStatus.REJECTED, "Dimas", Instant.now(), Instant.now(), "+CMD|calc")));

        ApprovalReportFilter filter = new ApprovalReportFilter(
                ApprovalStatus.REJECTED, 3L, 8L, Priority.HIGH, TicketStatus.OPEN, null, null, "VPN");
        String csv = streamToString(reportService.streamApprovalReport(filter));

        List<CSVRecord> records = parse(csv);
        assertEquals("Approval ID", records.getFirst().get(0));
        assertEquals("REJECTED", records.get(1).get(6));
        assertEquals("'+CMD|calc", records.get(1).get(10));
        verify(auditLogService).record(104L, "REPORT_EXPORT_REQUESTED", "REPORT", "APPROVAL");
    }

    @Test
    void approvalPreviewShouldUseTheSharedReportFiltersAndRequestedPage() {
        when(currentUserService.getCurrentActor()).thenReturn(admin);
        when(approvalReportRepository.findRows(any(), eq(20), eq(10)))
                .thenReturn(List.of(new ApprovalReportRow(
                        1L, "KD-0502", "VPN access", "OPEN", "Rani", "IT Support",
                        ApprovalStatus.PENDING, null, Instant.now(), null, null)));
        ApprovalReportFilter filter = new ApprovalReportFilter(
                ApprovalStatus.PENDING, 3L, 8L, Priority.HIGH, TicketStatus.OPEN,
                Instant.parse("2026-12-01T00:00:00Z"), Instant.parse("2026-12-31T16:59:59Z"), "VPN");

        List<ApprovalReportRow> result = reportService.previewApprovalReport(filter, 2, 10);

        assertEquals(1, result.size());
        assertEquals("KD-0502", result.getFirst().ticketNumber());
        verify(approvalReportRepository).findRows(any(), eq(20), eq(10));
        verify(auditLogService, never()).record(any(), any(), any(), any());
    }

    @Test
    void csvHeadersShouldSpecifyUtf8AttachmentAndNoStore() {
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        ReportService.configureCsvHeaders(builder, "ticket-report.csv");

        var response = builder.body("id\n".getBytes(StandardCharsets.UTF_8));
        assertEquals(MediaType.parseMediaType("text/csv; charset=UTF-8"), response.getHeaders().getContentType());
        assertEquals("attachment; filename=\"ticket-report.csv\"",
                response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        assertEquals("no-store, no-cache, must-revalidate",
                response.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL));
    }

    private List<TicketReportRow> batchOf(int size, String dangerousTitle) {
        List<TicketReportRow> rows = new ArrayList<>(size);
        for (int i = 1; i <= size; i++) {
            rows.add(row((long) i, i == 1 ? dangerousTitle : "Title " + i));
        }
        return rows;
    }

    private TicketReportRow row(Long id, String title) {
        return new TicketReportRow(id, "TKT-" + id, title, "Description", "Rani",
                "Access Request", "IT Support", "Bayu", Priority.HIGH, TicketStatus.OPEN, Instant.now());
    }

    private UserEntity user(Long id, String roleCode) {
        UserEntity user = new UserEntity();
        user.setId(id);
        user.setUsername("user" + id);
        RoleEntity role = new RoleEntity();
        role.setCode(roleCode);
        user.setRoles(new HashSet<>(Set.of(role)));
        return user;
    }

    private String streamToString(org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody body)
            throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        body.writeTo(output);
        return output.toString(StandardCharsets.UTF_8);
    }

    private List<CSVRecord> parse(String csv) throws Exception {
        try (CSVParser parser = CSVFormat.DEFAULT.parse(new StringReader(csv))) {
            return parser.getRecords();
        }
    }
}
