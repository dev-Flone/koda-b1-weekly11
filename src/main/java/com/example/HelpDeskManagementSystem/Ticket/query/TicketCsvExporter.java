package com.example.HelpDeskManagementSystem.ticket.query;

import java.io.IOException;
import java.io.StringWriter;
import java.util.List;

import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Component;

import com.example.HelpDeskManagementSystem.report.dto.TicketReportRow;
import com.example.HelpDeskManagementSystem.report.service.ReportCsvWriter;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;

@Component
public class TicketCsvExporter {

    public String export(List<TicketEntity> tickets) {
        try (StringWriter output = new StringWriter();
                CSVPrinter printer = new CSVPrinter(output, ReportCsvWriter.FORMAT)) {
            ReportCsvWriter.printHeader(printer, ReportCsvWriter.TICKET_HEADER);
            for (TicketEntity ticket : tickets) {
                printer.printRecord(ReportCsvWriter.toTicketRecord(toRow(ticket)));
            }
            printer.flush();
            return output.toString();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to generate ticket CSV", ex);
        }
    }

    private TicketReportRow toRow(TicketEntity ticket) {
        return new TicketReportRow(
                ticket.getId(),
                ticket.getTicketNumber(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getRequester() == null ? null : ticket.getRequester().getFullName(),
                ticket.getCategory() == null ? null : ticket.getCategory().getName(),
                ticket.getSupportTeam() == null ? null : ticket.getSupportTeam().getName(),
                ticket.getAssignee() == null ? null : ticket.getAssignee().getFullName(),
                ticket.getPriority(),
                ticket.getStatus(),
                ticket.getCreatedAt());
    }
}
