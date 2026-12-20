package com.example.HelpDeskManagementSystem.supportteam;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SupportTeamMemberRepository extends JpaRepository<SupportTeamMemberEntity, Long> {

    List<SupportTeamMemberEntity> findBySupportTeamId(Long supportTeamId);

    List<SupportTeamMemberEntity> findByUserId(Long userId);

    List<SupportTeamMemberEntity> findBySupportTeamIdAndActiveTrue(Long supportTeamId);

    Optional<SupportTeamMemberEntity> findBySupportTeamIdAndUserId(Long supportTeamId, Long userId);

    boolean existsBySupportTeamIdAndUserId(Long supportTeamId, Long userId);

    boolean existsBySupportTeamIdAndUserIdAndActiveTrue(Long supportTeamId, Long userId);
}
