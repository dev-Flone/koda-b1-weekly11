package com.example.HelpDeskManagementSystem.supportteammember.service;


import com.example.HelpDeskManagementSystem.supportteammember.entity.SupportTeamMemberEntity;
import com.example.HelpDeskManagementSystem.supportteammember.repository.SupportTeamMemberRepository;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.supportteam.entity.SupportTeamEntity;
import com.example.HelpDeskManagementSystem.supportteam.repository.SupportTeamRepository;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SupportTeamMemberService {

    private final SupportTeamMemberRepository teamMemberRepository;
    private final SupportTeamRepository teamRepository;
    private final UserRepository userRepository;

    public List<SupportTeamMemberEntity> findByTeamId(Long teamId) {
        return teamMemberRepository.findBySupportTeamId(teamId);
    }

    public List<SupportTeamMemberEntity> findByActiveMember(Long teamId) {
        return teamMemberRepository.findBySupportTeamIdAndActiveTrue(teamId);
    }

    public List<SupportTeamMemberEntity> findByUserId(Long userId) {
        return teamMemberRepository.findByUserId(userId);
    }

    @Transactional
    public SupportTeamMemberEntity addMember(Long teamId, Long userId, String memberRole) {

        SupportTeamEntity team = teamRepository.findById(teamId)
                .orElseThrow(() -> new EntityNotFoundException("Support team not found"));

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        if (!team.isActive())
            throw new IllegalStateException("Cannot add member to inactive team");

        if (!user.isActive())
            throw new IllegalStateException("Cannot add inactive user to a support team");

        if (memberRole == null || memberRole.isBlank())
            throw new IllegalArgumentException("Member role is required");
        String normalizedRole = memberRole.trim().toUpperCase();
        if (!normalizedRole.equals("AGENT") && !normalizedRole.equals("SUPERVISOR"))
            throw new IllegalArgumentException("Member role must be AGENT or SUPERVISOR");
        if (user.getRoles().stream().noneMatch(role -> normalizedRole.equalsIgnoreCase(role.getCode())))
            throw new IllegalStateException("User must have the corresponding system role before joining this team");

        var existingMember = teamMemberRepository.findBySupportTeamIdAndUserId(teamId, userId);

        if (existingMember.isPresent()) {

            SupportTeamMemberEntity member = existingMember.get();

            if (member.isActive())
                throw new IllegalStateException("User is already an active member of this team");

            member.setActive(true);
            member.setMemberRole(normalizedRole);

            return teamMemberRepository.save(member);
        }

        SupportTeamMemberEntity member = new SupportTeamMemberEntity();

        member.setSupportTeam(team);
        member.setUser(user);
        member.setMemberRole(normalizedRole);
        member.setActive(true);

        return teamMemberRepository.save(member);

    }

    @Transactional
    public void deactivate(Long teamId, Long userId) {

        SupportTeamMemberEntity member = teamMemberRepository.findBySupportTeamIdAndUserId(teamId, userId)
                .orElseThrow(() -> new EntityNotFoundException("Team member is not found"));

        if (!member.isActive())
            throw new IllegalStateException("Team member is already inactive");

        member.setActive(false);
        teamMemberRepository.save(member);
    }

}
