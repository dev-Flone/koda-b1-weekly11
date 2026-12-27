package com.example.HelpDeskManagementSystem.supportteam.mapper;


import com.example.HelpDeskManagementSystem.supportteam.entity.SupportTeamEntity;

import org.springframework.stereotype.Component;

import com.example.HelpDeskManagementSystem.supportteam.dto.SupportTeamRequest;
import com.example.HelpDeskManagementSystem.supportteam.dto.SupportTeamResponse;

@Component
public class SupportTeamMapper {
    public SupportTeamEntity toEntity(SupportTeamRequest request) {

        SupportTeamEntity team = new SupportTeamEntity();

        team.setCode(request.code().trim());
        team.setName(request.name().trim());
        team.setDescription(request.description() == null ? null : request.description().trim());

        return team;
    }

    public SupportTeamResponse toResponse(SupportTeamEntity team) {
        return new SupportTeamResponse(
                team.getId(),
                team.getCode(),
                team.getName(),
                team.getDescription(),
                team.isActive(),
                team.getCreatedAt(),
                team.getUpdatedAt());
    }
}
