package com.example.HelpDeskManagementSystem.tickethistory.service;


import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.repository.TicketRepository;
import com.example.HelpDeskManagementSystem.tickethistory.dto.TicketHistoryResponse;
import com.example.HelpDeskManagementSystem.tickethistory.entity.TicketHistoryEntity;
import com.example.HelpDeskManagementSystem.tickethistory.mapper.TicketHistoryMapper;
import com.example.HelpDeskManagementSystem.tickethistory.repository.TicketHistoryRepository;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TicketHistoryService {

    private final TicketRepository ticketRepository;
    private final TicketHistoryRepository historyRepository;
    private final TicketHistoryMapper mapper;

    @Transactional
    public void record(
            TicketEntity ticket,
            UserEntity actor,
            String action,
            Map<String, Object> oldValues,
            Map<String, Object> newValues,
            String description) {

        if (ticket == null)
            throw new IllegalArgumentException("Ticket cannot be null");

        TicketHistoryEntity history = new TicketHistoryEntity();

        history.setTicket(ticket);
        history.setActor(actor);
        history.setAction(action);
        history.setOldValues(oldValues);
        history.setNewValues(newValues);
        history.setDescription(description);

        historyRepository.save(history);
    }

    public List<TicketHistoryResponse> findByTicketId(Long ticketId) {

        if (!ticketRepository.existsById(ticketId))
            throw new ResourceNotFoundException("Ticket not found with ID: " + ticketId);

        return historyRepository.findByTicketIdOrderByCreatedAtAsc(ticketId)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }
}
