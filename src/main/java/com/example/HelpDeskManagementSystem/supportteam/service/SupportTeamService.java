package com.example.HelpDeskManagementSystem.supportteam.service;


import com.example.HelpDeskManagementSystem.supportteam.entity.SupportTeamEntity;
import com.example.HelpDeskManagementSystem.supportteam.repository.SupportTeamRepository;

import com.example.HelpDeskManagementSystem.audit.service.AuditLogService;
import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.user.security.CurrentUserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SupportTeamService {

    private final SupportTeamRepository teamRepository;
    private final AuditLogService auditLogService;
    private final CurrentUserService currentUserService;

    public List<SupportTeamEntity> findAll() {
        return teamRepository.findAll();
    }

    public List<SupportTeamEntity> findAllActive() {
        return teamRepository.findByActiveTrue();
    }

    public SupportTeamEntity findById(Long id) {
        return teamRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Support team not found"));
    }

    public SupportTeamEntity findByCode(String code) {
        return teamRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Support team not found"));
    }

    @Transactional
    public SupportTeamEntity create(SupportTeamEntity team) {

        validateTeam(team);

        if (teamRepository.existsByCode(team.getCode()))
            throw new IllegalArgumentException("Support team code already exists");

        if (teamRepository.existsByNameIgnoreCase(team.getName()))
            throw new IllegalArgumentException("Support team name already exists");

        team.setActive(true);

        SupportTeamEntity saved = teamRepository.saveAndFlush(team);
        audit(saved.getId());
        return saved;
    }

    @Transactional
    public SupportTeamEntity update(Long id, SupportTeamEntity updatedTeam) {

        SupportTeamEntity existingTeam = findById(id);

        validateTeam(updatedTeam);

        if (teamRepository.existsByCodeAndIdNot(updatedTeam.getCode(), id))
            throw new IllegalArgumentException("Support team code already exists");

        if (teamRepository.existsByNameIgnoreCase(updatedTeam.getName()))
            throw new IllegalArgumentException("Support team name already exists");

        existingTeam.setCode(updatedTeam.getCode());
        existingTeam.setName(updatedTeam.getName());
        existingTeam.setDescription(updatedTeam.getDescription());

        SupportTeamEntity saved = teamRepository.saveAndFlush(existingTeam);
        audit(saved.getId());
        return saved;
    }

    @Transactional
    public void deactivate(Long id) {
        SupportTeamEntity team = findById(id);

        team.setActive(false);
        teamRepository.saveAndFlush(team);
        audit(id);
    }

    @Transactional
    public void activate(Long id) {
        SupportTeamEntity team = findById(id);

        team.setActive(true);
        teamRepository.saveAndFlush(team);
        audit(id);
    }

    private void audit(Long teamId) {
        auditLogService.recordInTransaction(
                currentUserService.getCurrentActor(), "SUPPORT_TEAM_CHANGED", "SUPPORT_TEAM", String.valueOf(teamId));
    }

    // Helper
    private void validateTeam(SupportTeamEntity team) {
        if (team == null)
            throw new IllegalArgumentException("Support team cannot be null");

        if (isBlank(team.getCode()))
            throw new IllegalArgumentException("Support team code is required");
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
