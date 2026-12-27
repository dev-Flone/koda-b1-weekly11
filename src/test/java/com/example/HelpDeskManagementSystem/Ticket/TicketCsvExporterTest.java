package com.example.HelpDeskManagementSystem.Ticket;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.query.TicketCsvExporter;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;

class TicketCsvExporterTest {

    private final TicketCsvExporter exporter = new TicketCsvExporter();

    @Test
    void exportShouldIncludeTicketFields() {
        TicketEntity ticket = new TicketEntity();
        ticket.setId(1L);
        ticket.setTicketNumber("TKT-12345678");
        ticket.setTitle("Printer issue");
        ticket.setDescription("Printer is offline");
        ticket.setPriority(Priority.MEDIUM);
        ticket.setStatus(TicketStatus.OPEN);

        String csv = exporter.export(List.of(ticket));

        assertTrue(csv.startsWith("ID,Ticket Number,Title,Description"));
        assertTrue(csv.contains("\"Printer issue\""));
        assertTrue(csv.contains("\"OPEN\""));
    }

    @Test
    void exportShouldEscapeQuotesAndPreventFormulaInjection() {
        TicketEntity ticket = new TicketEntity();
        ticket.setId(1L);
        ticket.setTicketNumber("TKT-12345678");
        ticket.setTitle("=HYPERLINK(\"https://bad.test\")");

        String csv = exporter.export(List.of(ticket));

        assertTrue(csv.contains("\"'=HYPERLINK(\"\"https://bad.test\"\")\""));
    }

    @Test
    void exportShouldHandleNullOptionalFields() {
        TicketEntity ticket = new TicketEntity();
        ticket.setId(1L);
        ticket.setTicketNumber("TKT-12345678");

        String csv = exporter.export(List.of(ticket));

        assertTrue(csv.contains("\"\",\"\",\"\",\"\""));
    }
}
