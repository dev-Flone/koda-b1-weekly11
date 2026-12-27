package com.example.HelpDeskManagementSystem.supportteammember.mapper;


import com.example.HelpDeskManagementSystem.supportteammember.entity.SupportTeamMemberEntity;

import org.springframework.stereotype.Component;

import com.example.HelpDeskManagementSystem.supportteammember.dto.SupportTeamMemberResponse;

@Component
public class SupportTeamMemberMapper {

    public SupportTeamMemberResponse toResponse(SupportTeamMemberEntity member) {
        return new SupportTeamMemberResponse(
                member.getId(),
                member.getSupportTeam().getId(),
                member.getSupportTeam().getCode(),
                member.getSupportTeam().getName(),
                member.getUser().getId(),
                member.getUser().getUsername(),
                member.getUser().getFullName(),
                member.getMemberRole(),
                member.isActive(),
                member.getJoinedAt(),
                member.getUpdatedAt());
    }
}
