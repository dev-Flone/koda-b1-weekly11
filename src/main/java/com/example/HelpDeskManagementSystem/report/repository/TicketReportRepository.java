package com.example.HelpDeskManagementSystem.report.repository;

import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.example.HelpDeskManagementSystem.report.dto.TicketReportRow;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;

public interface TicketReportRepository {

    /**
     * Fetches at most {@code limit + 1} projected rows starting at {@code offset}
     * so the caller can detect whether another batch exists without a count query.
     */
    List<TicketReportRow> findRows(Specification<TicketEntity> specification, int offset, int limit);
}
