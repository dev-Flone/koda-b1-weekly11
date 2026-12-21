package com.example.HelpDeskManagementSystem.ticket;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.user.UserEntity;
import com.example.HelpDeskManagementSystem.user.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TicketHistoryService {

    private final TicketRepository ticketRepository;
    private final TicketHistoryRepository historyRepository;
    private final UserRepository userRepository;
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

        return historyRepository.findByTicketIdOrderByCreatedAtDesc(ticketId)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }
}
