package com.example.HelpDeskManagementSystem.report.repository;

import java.util.List;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import com.example.HelpDeskManagementSystem.approval.entity.TicketApprovalEntity;
import com.example.HelpDeskManagementSystem.report.dto.ApprovalReportRow;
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
public class ApprovalReportRepositoryImpl implements ApprovalReportRepository {

    private final EntityManager entityManager;

    @Override
    public List<ApprovalReportRow> findRows(Specification<TicketApprovalEntity> specification, int offset, int limit) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<ApprovalReportRow> query = cb.createQuery(ApprovalReportRow.class);
        Root<TicketApprovalEntity> approval = query.from(TicketApprovalEntity.class);

        Join<TicketApprovalEntity, TicketEntity> ticket = approval.join("ticket", JoinType.LEFT);
        Join<TicketEntity, SupportTeamEntity> team = ticket.join("supportTeam", JoinType.LEFT);
        Join<TicketApprovalEntity, UserEntity> requester = approval.join("requestedBy", JoinType.LEFT);
        Join<TicketApprovalEntity, UserEntity> decider = approval.join("decidedBy", JoinType.LEFT);

        query.select(cb.construct(ApprovalReportRow.class,
                approval.get("id"),
                ticket.get("ticketNumber"),
                ticket.get("title"),
                ticket.get("status"),
                requester.get("fullName"),
                team.get("name"),
                approval.get("status"),
                decider.get("fullName"),
                approval.get("requestedAt"),
                approval.get("decidedAt"),
                approval.get("rejectionReason")));

        if (specification != null) {
            Predicate predicate = specification.toPredicate(approval, query, cb);
            if (predicate != null) {
                query.where(predicate);
            }
        }

        query.orderBy(cb.asc(approval.get("requestedAt")), cb.asc(approval.get("id")));

        return entityManager.createQuery(query)
                .setFirstResult(Math.max(offset, 0))
                .setMaxResults(Math.max(limit, 1) + 1)
                .getResultList();
    }
}
