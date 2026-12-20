package com.example.HelpDeskManagementSystem.ticket;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketRepository extends JpaRepository<TicketEntity, Long> {

    Optional<TicketEntity> findByTicketNumber(String ticketNumber);

    boolean existsByTicketNumber(String ticketNumber);

    boolean existsByCategory_Id(Long categoryId);

    List<TicketEntity> findByRequester_Id(Long requesterId);

    List<TicketEntity> findByAssignee_Id(Long assigneeId);

    List<TicketEntity> findBySupportTeam_Id(Long supportTeamId);

    List<TicketEntity> findByCategory_Id(Long categoryId);

    List<TicketEntity> findByStatus(TicketStatus status);

}
