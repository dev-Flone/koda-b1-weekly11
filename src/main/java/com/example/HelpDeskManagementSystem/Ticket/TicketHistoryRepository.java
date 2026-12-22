package com.example.HelpDeskManagementSystem.ticket;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketHistoryRepository extends JpaRepository<TicketHistoryEntity, Long> {

    @EntityGraph(attributePaths = { "ticket", "actor" })
    List<TicketHistoryEntity> findByTicketIdOrderByCreatedAtAsc(Long ticketId);

}
