package com.example.HelpDeskManagementSystem.report.repository;

import java.util.List;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import com.example.HelpDeskManagementSystem.category.entity.CategoryEntity;
import com.example.HelpDeskManagementSystem.report.dto.TicketReportRow;
import com.example.HelpDeskManagementSystem.supportteam.entity.SupportTeamEntity;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class TicketReportRepositoryImpl implements TicketReportRepository {

    private final EntityManager entityManager;

    @Override
    public List<TicketReportRow> findRows(Specification<TicketEntity> specification, int offset, int limit) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<TicketReportRow> query = cb.createQuery(TicketReportRow.class);
        Root<TicketEntity> ticket = query.from(TicketEntity.class);

        Join<TicketEntity, UserEntity> requester = ticket.join("requester", JoinType.LEFT);
        Join<TicketEntity, CategoryEntity> category = ticket.join("category", JoinType.LEFT);
        Join<TicketEntity, SupportTeamEntity> team = ticket.join("supportTeam", JoinType.LEFT);
        Join<TicketEntity, UserEntity> assignee = ticket.join("assignee", JoinType.LEFT);

        query.select(cb.construct(TicketReportRow.class,
                ticket.get("id"),
                ticket.get("ticketNumber"),
                ticket.get("title"),
                ticket.get("description"),
                requester.get("fullName"),
                category.get("name"),
                team.get("name"),
                assignee.get("fullName"),
                ticket.get("priority"),
                ticket.get("status"),
                ticket.get("createdAt")));

        if (specification != null) {
            Predicate predicate = specification.toPredicate(ticket, query, cb);
            if (predicate != null) {
                query.where(predicate);
            }
        }

        query.orderBy(cb.asc(ticket.get("createdAt")), cb.asc(ticket.get("id")));

        return entityManager.createQuery(query)
                .setFirstResult(Math.max(offset, 0))
                .setMaxResults(Math.max(limit, 1) + 1)
                .getResultList();
    }
}
