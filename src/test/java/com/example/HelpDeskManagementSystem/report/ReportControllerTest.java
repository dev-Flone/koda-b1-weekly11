package com.example.HelpDeskManagementSystem.report;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.example.HelpDeskManagementSystem.report.controller.ReportController;
import com.example.HelpDeskManagementSystem.report.dto.ApprovalReportFilter;
import com.example.HelpDeskManagementSystem.report.service.ReportService;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketSearchRequest;

@ExtendWith(MockitoExtension.class)
class ReportControllerTest {

    @Mock
    private ReportService reportService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ReportController(reportService)).build();
    }

    @Test
    void ticketReportShouldStreamCsvWithSecurityHeaders() throws Exception {
        when(reportService.streamTicketReport(any(TicketSearchRequest.class)))
                .thenReturn(out -> out.write("ID,Ticket Number\n1,TKT-1\n".getBytes(StandardCharsets.UTF_8)));

        mockMvc.perform(get("/api/reports/tickets").param("status", "OPEN"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"ticket-report.csv\""))
                .andExpect(header().string("Cache-Control", "no-store, no-cache, must-revalidate"))
                .andExpect(content().string("ID,Ticket Number\n1,TKT-1\n"));

        verify(reportService).streamTicketReport(any(TicketSearchRequest.class));
    }

    @Test
    void approvalReportShouldStreamCsvWithSecurityHeaders() throws Exception {
        when(reportService.streamApprovalReport(any(ApprovalReportFilter.class)))
                .thenReturn(out -> out.write("Approval ID,Approval Status\n1,APPROVED\n".getBytes(StandardCharsets.UTF_8)));

        mockMvc.perform(get("/api/reports/approvals").param("status", "APPROVED"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"approval-report.csv\""))
                .andExpect(header().string("Cache-Control", "no-store, no-cache, must-revalidate"));

        verify(reportService).streamApprovalReport(any(ApprovalReportFilter.class));
    }
}
