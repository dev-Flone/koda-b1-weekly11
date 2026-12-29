package com.example.HelpDeskManagementSystem.ticket.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.HelpDeskManagementSystem.ticket.dto.TicketStatusCount;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;

import jakarta.persistence.LockModeType;

public interface TicketRepository extends JpaRepository<TicketEntity, Long>, JpaSpecificationExecutor<TicketEntity> {

        @Query("SELECT new com.example.HelpDeskManagementSystem.ticket.dto.TicketStatusCount(t.status, COUNT(t)) "
                        + "FROM TicketEntity t GROUP BY t.status")
        List<TicketStatusCount> summarizeByStatus();

        @Query("SELECT new com.example.HelpDeskManagementSystem.ticket.dto.TicketStatusCount(t.status, COUNT(t)) "
                        + "FROM TicketEntity t WHERE t.supportTeam.id IN :teamIds GROUP BY t.status")
        List<TicketStatusCount> summarizeBySupportTeamIds(@Param("teamIds") List<Long> teamIds);

        @Query("SELECT new com.example.HelpDeskManagementSystem.ticket.dto.TicketStatusCount(t.status, COUNT(t)) "
                        + "FROM TicketEntity t WHERE t.assignee.id = :assigneeId GROUP BY t.status")
        List<TicketStatusCount> summarizeByAssigneeId(@Param("assigneeId") Long assigneeId);

        @Query("SELECT new com.example.HelpDeskManagementSystem.ticket.dto.TicketStatusCount(t.status, COUNT(t)) "
                        + "FROM TicketEntity t WHERE t.requester.id = :requesterId GROUP BY t.status")
        List<TicketStatusCount> summarizeByRequesterId(@Param("requesterId") Long requesterId);

        @Query("SELECT COUNT(t) FROM TicketEntity t WHERE t.supportTeam.id IN :teamIds "
                        + "AND t.assignee IS NULL AND t.status = :status")
        long countUnassignedBySupportTeamIdsAndStatus(@Param("teamIds") List<Long> teamIds,
                        @Param("status") TicketStatus status);

        @Override
        @EntityGraph(attributePaths = { "requester", "category", "supportTeam", "assignee" })
        Optional<TicketEntity> findById(Long id);

        @EntityGraph(attributePaths = { "requester", "category", "supportTeam", "assignee" })
        Optional<TicketEntity> findByTicketNumber(String ticketNumber);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("select t from TicketEntity t where t.id = :id")
        Optional<TicketEntity> findByIdForUpdate(@Param("id") Long id);

        @Override
        @EntityGraph(attributePaths = { "requester", "category", "supportTeam", "assignee" })
        Page<TicketEntity> findAll(Specification<TicketEntity> specification, Pageable pageable);

        @EntityGraph(attributePaths = { "requester", "category", "supportTeam", "assignee" })
        List<TicketEntity> findAll(Specification<TicketEntity> specification, Sort sort);

        boolean existsByTicketNumber(String ticketNumber);

        boolean existsByCategory_Id(Long categoryId);

        List<TicketEntity> findByRequester_Id(Long requesterId);

        List<TicketEntity> findByAssignee_Id(Long assigneeId);

        List<TicketEntity> findBySupportTeam_Id(Long supportTeamId);

        List<TicketEntity> findByCategory_Id(Long categoryId);

        List<TicketEntity> findByStatus(TicketStatus status);

}
