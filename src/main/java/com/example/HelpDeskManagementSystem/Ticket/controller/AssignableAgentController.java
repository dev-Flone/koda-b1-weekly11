package com.example.HelpDeskManagementSystem.ticket.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.HelpDeskManagementSystem.ticket.dto.AssignableAgentResponse;
import com.example.HelpDeskManagementSystem.ticket.service.AssignableAgentService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/tickets/{ticketId}/assignable-agents")
@RequiredArgsConstructor
public class AssignableAgentController {

    private final AssignableAgentService assignableAgentService;

    @GetMapping
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ResponseEntity<List<AssignableAgentResponse>> findAssignableAgents(@PathVariable Long ticketId) {
        return ResponseEntity.ok(assignableAgentService.findAssignableAgents(ticketId));
    }
}
