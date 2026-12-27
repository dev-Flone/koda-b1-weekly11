package com.example.HelpDeskManagementSystem.ticket.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.supportteammember.repository.SupportTeamMemberRepository;
import com.example.HelpDeskManagementSystem.ticket.dto.AssignableAgentResponse;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssignableAgentService {

    private final TicketService ticketService;
    private final SupportTeamMemberRepository memberRepository;

    public List<AssignableAgentResponse> findAssignableAgents(Long ticketId) {
        UserEntity actor = ticketService.getCurrentActor();
        TicketEntity ticket = ticketService.findTicket(ticketId);

        boolean supervisor = actor.getRoles().stream()
                .anyMatch(role -> "SUPERVISOR".equalsIgnoreCase(role.getCode()));
        if (!supervisor) {
            throw new AccessDeniedException("Only supervisors can view assignable agents");
        }

        var supervisorMembership = memberRepository.findBySupportTeamIdAndUserIdAndActiveTrue(
                ticket.getSupportTeam().getId(), actor.getId())
                .orElseThrow(() -> new AccessDeniedException("Supervisor is not an active member of this support team"));
        if (!"SUPERVISOR".equalsIgnoreCase(supervisorMembership.getMemberRole())) {
            throw new AccessDeniedException("Only a supervisor of this support team can view assignable agents");
        }

        return memberRepository.findBySupportTeamIdAndActiveTrue(ticket.getSupportTeam().getId()).stream()
                .filter(member -> member.getMemberRole().equalsIgnoreCase("AGENT"))
                .filter(member -> member.getUser().isActive())
                .map(member -> new AssignableAgentResponse(
                        member.getUser().getId(),
                        member.getUser().getUsername(),
                        member.getUser().getFullName()))
                .toList();
    }
}
