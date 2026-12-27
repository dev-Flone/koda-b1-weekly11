package com.example.HelpDeskManagementSystem.supportteammember.controller;


import com.example.HelpDeskManagementSystem.supportteammember.entity.SupportTeamMemberEntity;
import com.example.HelpDeskManagementSystem.supportteammember.mapper.SupportTeamMemberMapper;
import com.example.HelpDeskManagementSystem.supportteammember.service.SupportTeamMemberService;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.HelpDeskManagementSystem.supportteammember.dto.SupportTeamMemberRequest;
import com.example.HelpDeskManagementSystem.supportteammember.dto.SupportTeamMemberResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/support-teams/{teamId}/members")
@RequiredArgsConstructor
@Validated
public class SupportTeamMemberController {

    private final SupportTeamMemberService memberService;
    private final SupportTeamMemberMapper mapper;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<SupportTeamMemberResponse>> findMembers(@PathVariable Long teamId,
            @RequestParam(defaultValue = "false") boolean activeOnly) {

        List<SupportTeamMemberEntity> members = activeOnly ? memberService.findByActiveMember(teamId)
                : memberService.findByTeamId(teamId);

        List<SupportTeamMemberResponse> response = members.stream()
                .map(mapper::toResponse)
                .toList();

        return ResponseEntity.ok(response);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SupportTeamMemberResponse> addMember(
            @PathVariable Long teamId,
            @Valid @RequestBody SupportTeamMemberRequest request) {

        SupportTeamMemberEntity member = memberService.addMember(teamId, request.userId(), request.memberRole().trim());

        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(member));
    }

    @DeleteMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivateMember(@PathVariable Long teamId, @PathVariable Long userId) {

        memberService.deactivate(teamId, userId);

        return ResponseEntity.noContent().build();
    }
}
