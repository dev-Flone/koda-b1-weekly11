package com.example.HelpDeskManagementSystem.Repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.HelpDeskManagementSystem.Entity.SupportTeamMemberEntity;

public interface SupportTeamMemberRepository extends JpaRepository<SupportTeamMemberEntity, Long> {

    List<SupportTeamMemberEntity> findBySupportTeamId(Long supportTeamId);

    List<SupportTeamMemberEntity> findByUserId(Long userId);

    List<SupportTeamMemberEntity> findBySupportTeamIdAndActiveTrue(Long supportTeamId);

    Optional<SupportTeamMemberEntity> findBySupportTeamIdAndUserId(Long supportTeamId, Long userId);

    boolean existsBySupportTeamIdAndUserId(Long supportTeamId, Long userId);

    boolean existsBySupportTeamIdAndUserIdAndActive(Long supportTeamId, Long userId);
}
