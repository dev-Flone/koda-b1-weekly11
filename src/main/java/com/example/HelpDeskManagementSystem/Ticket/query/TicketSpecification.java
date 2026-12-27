package com.example.HelpDeskManagementSystem.ticket.query;


import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketType;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.JoinType;
import lombok.NoArgsConstructor;

@NoArgsConstructor
public final class TicketSpecification {

    public static Specification<TicketEntity> search(String keyword) {

        return (root, query, cb) -> {

            if (keyword == null || keyword.isBlank())
                return cb.conjunction();

            String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";

            var requester = root.join("requester", JoinType.LEFT);

            return cb.or(
                    cb.like(cb.lower(root.get("ticketNumber")), pattern),
                    cb.like(cb.lower(root.get("title")), pattern),
                    cb.like(cb.lower(requester.get("fullName")), pattern),
                    cb.like(cb.lower(requester.get("email")), pattern));
        };
    }

    public static Specification<TicketEntity> hasCategory(Long categoryId) {

        return (root, query, cb) -> categoryId == null ? cb.conjunction()
                : cb.equal(root.get("category").get("id"), categoryId);

    }

    public static Specification<TicketEntity> hasType(TicketType type) {

        return (root, query, cb) -> type == null ? cb.conjunction()
                : cb.equal(root.get("ticketType"), type);
    }

    public static Specification<TicketEntity> hasPriority(Priority priority) {

        return (root, query, cb) -> priority == null ? cb.conjunction()
                : cb.equal(root.get("priority"), priority);
    }

    public static Specification<TicketEntity> hasStatus(TicketStatus status) {

        return (root, query, cb) -> status == null ? cb.conjunction()
                : cb.equal(root.get("status"), status);
    }

    public static Specification<TicketEntity> hasSupportTeam(Long teamId) {

        return (root, query, cb) -> teamId == null ? cb.conjunction()
                : cb.equal(root.get("supportTeam").get("id"), teamId);
    }

    public static Specification<TicketEntity> hasAssignee(Long assigneeId) {

        return (root, query, cb) -> assigneeId == null ? cb.conjunction()
                : cb.equal(root.get("assignee").get("id"), assigneeId);
    }

    public static Specification<TicketEntity> hasSupportTeams(List<Long> teamIds) {

        return (root, query, cb) -> teamIds == null ? cb.conjunction()
                : teamIds.isEmpty() ? cb.disjunction()
                        : root.get("supportTeam").get("id").in(teamIds);
    }

    public static Specification<TicketEntity> requestedBy(Long requesterId) {

        return (root, query, cb) -> cb.equal(root.get("requester").get("id"), requesterId);
    }

    public static Specification<TicketEntity> assignedTo(Long assigneeId) {

        return (root, query, cb) -> cb.equal(root.get("assignee").get("id"), assigneeId);
    }

    public static Specification<TicketEntity> createFrom(Instant from) {

        return (root, query, cb) -> from == null ? cb.conjunction()
                : cb.greaterThanOrEqualTo(root.get("createdAt"), from);
    }

    public static Specification<TicketEntity> createTo(Instant to) {

        return (root, query, cb) -> to == null ? cb.conjunction()
                : cb.lessThanOrEqualTo(root.get("createdAt"), to);
    }

}
