package com.example.HelpDeskManagementSystem.approval.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;
import com.example.HelpDeskManagementSystem.approval.entity.TicketApprovalEntity;

public interface TicketApprovalRepository extends JpaRepository<TicketApprovalEntity, Long> {

    @EntityGraph(attributePaths = {"ticket", "ticket.supportTeam", "ticket.category", "requestedBy", "decidedBy"})
    Optional<TicketApprovalEntity> findById(Long id);

    @EntityGraph(attributePaths = {"ticket", "ticket.supportTeam", "ticket.category", "requestedBy", "decidedBy"})
    Optional<TicketApprovalEntity> findByTicketId(Long ticketId);

    @EntityGraph(attributePaths = {"ticket"})
    List<TicketApprovalEntity> findByTicketIdIn(List<Long> ticketIds);

    boolean existsByTicketId(Long ticketId);

    long countByTicket_Requester_IdAndStatus(Long requesterId, ApprovalStatus status);

    long countByTicket_SupportTeam_IdInAndStatus(List<Long> supportTeamIds, ApprovalStatus status);

    @EntityGraph(attributePaths = {"ticket", "ticket.supportTeam", "ticket.category", "requestedBy", "decidedBy"})
    Page<TicketApprovalEntity> findByTicketSupportTeamIdIn(List<Long> supportTeamIds, Pageable pageable);

    @EntityGraph(attributePaths = {"ticket", "ticket.supportTeam", "ticket.category", "requestedBy", "decidedBy"})
    Page<TicketApprovalEntity> findByTicketSupportTeamIdInAndStatus(List<Long> supportTeamIds, ApprovalStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"ticket", "ticket.supportTeam", "ticket.category", "requestedBy", "decidedBy"})
    Page<TicketApprovalEntity> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"ticket", "ticket.supportTeam", "ticket.category", "requestedBy", "decidedBy"})
    Page<TicketApprovalEntity> findByStatus(ApprovalStatus status, Pageable pageable);
}
