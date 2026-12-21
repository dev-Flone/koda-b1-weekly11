package com.example.HelpDeskManagementSystem.supportteammember;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.supportteam.SupportTeamEntity;
import com.example.HelpDeskManagementSystem.supportteam.SupportTeamRepository;
import com.example.HelpDeskManagementSystem.user.UserEntity;
import com.example.HelpDeskManagementSystem.user.UserRepository;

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

        var existingMember = teamMemberRepository.findBySupportTeamIdAndUserId(teamId, userId);

        if (existingMember.isPresent()) {

            SupportTeamMemberEntity member = existingMember.get();

            if (member.isActive())
                throw new IllegalStateException("User is already an active member of this team");

            member.setActive(true);
            member.setMemberRole(memberRole);

            return teamMemberRepository.save(member);
        }

        SupportTeamMemberEntity member = new SupportTeamMemberEntity();

        member.setSupportTeam(team);
        member.setUser(user);
        member.setMemberRole(memberRole);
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
