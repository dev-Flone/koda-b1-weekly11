package com.example.HelpDeskManagementSystem.supportteam.controller;


import com.example.HelpDeskManagementSystem.supportteam.entity.SupportTeamEntity;
import com.example.HelpDeskManagementSystem.supportteam.mapper.SupportTeamMapper;
import com.example.HelpDeskManagementSystem.supportteam.service.SupportTeamService;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.HelpDeskManagementSystem.supportteam.dto.SupportTeamRequest;
import com.example.HelpDeskManagementSystem.supportteam.dto.SupportTeamResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/support-teams")
@RequiredArgsConstructor
@Validated
public class SupportTeamController {

    private final SupportTeamService teamService;
    private final SupportTeamMapper teamMapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<List<SupportTeamResponse>> findAll(@RequestParam(defaultValue = "false") boolean activeOnly) {

        List<SupportTeamEntity> teams = activeOnly ? teamService.findAllActive() : teamService.findAll();

        List<SupportTeamResponse> responses = teams.stream()
                .map(teamMapper::toResponse)
                .toList();

        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<SupportTeamResponse> findById(@PathVariable Long id) {

        SupportTeamEntity team = teamService.findById(id);

        return ResponseEntity.ok(teamMapper.toResponse(team));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SupportTeamResponse> create(@Valid @RequestBody SupportTeamRequest request) {

        SupportTeamEntity team = teamMapper.toEntity(request);
        SupportTeamEntity createdTeam = teamService.create(team);

        return ResponseEntity.status(HttpStatus.CREATED).body(teamMapper.toResponse(createdTeam));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SupportTeamResponse> update(@PathVariable Long id,
            @Valid @RequestBody SupportTeamRequest request) {

        SupportTeamEntity updatedTeam = teamMapper.toEntity(request);
        SupportTeamEntity team = teamService.update(id, updatedTeam);

        return ResponseEntity.ok(teamMapper.toResponse(team));
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> activate(@PathVariable Long id) {

        teamService.activate(id);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/deactive")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {

        teamService.deactivate(id);

        return ResponseEntity.noContent().build();
    }
}
