package com.example.HelpDeskManagementSystem.report.service;

import java.io.IOException;
import java.time.Instant;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.QuoteMode;

import com.example.HelpDeskManagementSystem.report.dto.ApprovalReportRow;
import com.example.HelpDeskManagementSystem.report.dto.TicketReportRow;

public final class ReportCsvWriter {

    public static final String[] TICKET_HEADER = {
            "ID", "Ticket Number", "Title", "Description",
            "Requester Name", "Category", "Support Team", "Assignee",
            "Priority", "Status", "Created At"
    };

    public static final String[] APPROVAL_HEADER = {
            "Approval ID", "Ticket Number", "Ticket Title", "Ticket Status",
            "Requester Name", "Support Team", "Approval Status", "Decided By",
            "Requested At", "Decided At", "Rejection Reason"
    };

    public static final CSVFormat FORMAT = CSVFormat.DEFAULT.builder()
            .setQuoteMode(QuoteMode.MINIMAL)
            .setRecordSeparator("\r\n")
            .build();

    private ReportCsvWriter() {
    }

    public static Object[] toTicketRecord(TicketReportRow row) {
        return new Object[] {
                row.id(),
                sanitize(row.ticketNumber()),
                sanitize(row.title()),
                sanitize(row.description()),
                sanitize(row.requesterName()),
                sanitize(row.categoryName()),
                sanitize(row.supportTeamName()),
                sanitize(row.assigneeName()),
                enumName(row.priority()),
                enumName(row.status()),
                format(row.createdAt())
        };
    }

    public static Object[] toApprovalRecord(ApprovalReportRow row) {
        return new Object[] {
                row.approvalId(),
                sanitize(row.ticketNumber()),
                sanitize(row.ticketTitle()),
                sanitize(row.ticketStatus()),
                sanitize(row.requesterName()),
                sanitize(row.supportTeamName()),
                enumName(row.approvalStatus()),
                sanitize(row.decidedByName()),
                format(row.requestedAt()),
                format(row.decidedAt()),
                sanitize(row.rejectionReason())
        };
    }

    public static void printHeader(CSVPrinter printer, String[] header) throws IOException {
        printer.printRecord((Object[]) header);
    }

    private static String sanitize(String value) {
        if (value == null) {
            return "";
        }
        String stripped = value.stripLeading();
        if (!stripped.isEmpty()) {
            char first = stripped.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@'
                    || first == '\t' || first == '\r' || first == '\n') {
                return "'" + value;
            }
        }
        return value;
    }

    private static String enumName(Enum<?> value) {
        return value == null ? "" : value.name();
    }

    private static String format(Instant instant) {
        return instant == null ? "" : instant.toString();
    }
}
