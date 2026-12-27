package com.example.HelpDeskManagementSystem.ticketattachment.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.HelpDeskManagementSystem.ticketattachment.entity.TicketAttachmentEntity;

public interface AttachmentRepository extends JpaRepository<TicketAttachmentEntity, Long> {

    List<TicketAttachmentEntity> findByTicket_Id(Long ticketId);
}
