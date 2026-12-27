package com.example.HelpDeskManagementSystem.report.repository;

import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.example.HelpDeskManagementSystem.approval.entity.TicketApprovalEntity;
import com.example.HelpDeskManagementSystem.report.dto.ApprovalReportRow;

public interface ApprovalReportRepository {

    /**
     * Fetches at most {@code limit + 1} projected rows starting at {@code offset}
     * so the caller can detect whether another batch exists without a count query.
     */
    List<ApprovalReportRow> findRows(Specification<TicketApprovalEntity> specification, int offset, int limit);
}
