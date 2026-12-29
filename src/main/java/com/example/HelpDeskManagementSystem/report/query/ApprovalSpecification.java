package com.example.HelpDeskManagementSystem.report.query;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;
import com.example.HelpDeskManagementSystem.approval.entity.TicketApprovalEntity;
import com.example.HelpDeskManagementSystem.report.dto.ApprovalReportFilter;
import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;

import jakarta.persistence.criteria.JoinType;

public final class ApprovalSpecification {

    private ApprovalSpecification() {
    }

    public static Specification<TicketApprovalEntity> filter(ApprovalReportFilter filter) {
        return Specification.allOf(
                hasStatus(filter.status()),
                hasSupportTeam(filter.supportTeamId()),
                hasCategory(filter.categoryId()),
                hasPriority(filter.priority()),
                hasTicketStatus(filter.ticketStatus()),
                requestedFrom(filter.requestedFrom()),
                requestedTo(filter.requestedTo()),
                search(filter.search()));
    }

    public static Specification<TicketApprovalEntity> supportTeams(List<Long> teamIds) {
        return (root, query, cb) -> {
            if (teamIds == null || teamIds.isEmpty()) {
                return cb.disjunction();
            }
            return root.join("ticket", JoinType.INNER)
                    .join("supportTeam", JoinType.INNER)
                    .get("id")
                    .in(teamIds);
        };
    }

    private static Specification<TicketApprovalEntity> hasStatus(ApprovalStatus status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    private static Specification<TicketApprovalEntity> hasSupportTeam(Long teamId) {
        return (root, query, cb) -> teamId == null ? null
                : cb.equal(root.join("ticket", JoinType.INNER).get("supportTeam").get("id"), teamId);
    }

    private static Specification<TicketApprovalEntity> hasCategory(Long categoryId) {
        return (root, query, cb) -> categoryId == null ? null
                : cb.equal(root.join("ticket", JoinType.INNER).get("category").get("id"), categoryId);
    }

    private static Specification<TicketApprovalEntity> hasPriority(Priority priority) {
        return (root, query, cb) -> priority == null ? null
                : cb.equal(root.join("ticket", JoinType.INNER).get("priority"), priority);
    }

    private static Specification<TicketApprovalEntity> hasTicketStatus(TicketStatus status) {
        return (root, query, cb) -> status == null ? null
                : cb.equal(root.join("ticket", JoinType.INNER).get("status"), status);
    }

    private static Specification<TicketApprovalEntity> requestedFrom(Instant from) {
        return (root, query, cb) -> from == null ? null : cb.greaterThanOrEqualTo(root.get("requestedAt"), from);
    }

    private static Specification<TicketApprovalEntity> requestedTo(Instant to) {
        return (root, query, cb) -> to == null ? null : cb.lessThanOrEqualTo(root.get("requestedAt"), to);
    }

    private static Specification<TicketApprovalEntity> search(String search) {
        return (root, query, cb) -> {
            if (search == null || search.isBlank()) {
                return null;
            }
            String pattern = "%" + search.trim().toLowerCase() + "%";
            var ticket = root.join("ticket", JoinType.INNER);
            var requester = root.join("requestedBy", JoinType.LEFT);
            return cb.or(
                    cb.like(cb.lower(ticket.get("ticketNumber")), pattern),
                    cb.like(cb.lower(ticket.get("title")), pattern),
                    cb.like(cb.lower(requester.get("fullName")), pattern));
        };
    }
}
