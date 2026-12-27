package com.example.HelpDeskManagementSystem.Ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.StringReader;
import java.util.List;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.Test;

import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.query.TicketCsvExporter;

class TicketCsvExporterTest {

    private final TicketCsvExporter exporter = new TicketCsvExporter();

    @Test
    void exportShouldIncludeTicketFields() throws Exception {
        TicketEntity ticket = new TicketEntity();
        ticket.setId(1L);
        ticket.setTicketNumber("TKT-12345678");
        ticket.setTitle("Printer issue");
        ticket.setDescription("Printer is offline");
        ticket.setPriority(Priority.MEDIUM);
        ticket.setStatus(TicketStatus.OPEN);

        String csv = exporter.export(List.of(ticket));

        List<CSVRecord> records = parse(csv);
        assertEquals("ID", records.get(0).get(0));
        assertEquals("Ticket Number", records.get(0).get(1));
        assertEquals("TKT-12345678", records.get(1).get(1));
        assertEquals("Printer issue", records.get(1).get(2));
        assertEquals("OPEN", records.get(1).get(9));
    }

    @Test
    void exportShouldEscapeQuotesAndPreventFormulaInjection() throws Exception {
        TicketEntity ticket = new TicketEntity();
        ticket.setId(1L);
        ticket.setTicketNumber("TKT-12345678");
        ticket.setTitle("=HYPERLINK(\"https://bad.test\")");

        String csv = exporter.export(List.of(ticket));

        assertEquals("'=HYPERLINK(\"https://bad.test\")", parse(csv).get(1).get(2));
    }

    @Test
    void exportShouldHandleNullOptionalFields() throws Exception {
        TicketEntity ticket = new TicketEntity();
        ticket.setId(1L);
        ticket.setTicketNumber("TKT-12345678");

        CSVRecord record = parse(exporter.export(List.of(ticket))).get(1);

        assertEquals("", record.get(3));
        assertEquals("", record.get(4));
        assertEquals("", record.get(7));
    }

    private List<CSVRecord> parse(String csv) throws Exception {
        try (CSVParser parser = CSVFormat.DEFAULT.parse(new StringReader(csv))) {
            return parser.getRecords();
        }
    }
}
