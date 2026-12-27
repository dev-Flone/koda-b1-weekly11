package com.example.HelpDeskManagementSystem.ticketcomment.repository;


import com.example.HelpDeskManagementSystem.ticketcomment.entity.TicketCommentEntity;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketCommentRepository extends JpaRepository<TicketCommentEntity, Long> {

    @EntityGraph(attributePaths = { "author" })
    List<TicketCommentEntity> findByTicketIdOrderByCreatedAtAsc(Long ticketId);

    @EntityGraph(attributePaths = { "author" })
    List<TicketCommentEntity> findByTicketIdAndInternalFalseOrderByCreatedAtAsc(Long ticketId);

    @EntityGraph(attributePaths = { "author" })
    Optional<TicketCommentEntity> findByIdAndTicketId(Long id, Long ticketId);

}
