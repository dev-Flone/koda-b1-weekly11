package com.example.HelpDeskManagementSystem.supportteammember;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupportTeamMemberRepository extends JpaRepository<SupportTeamMemberEntity, Long> {

    @EntityGraph(attributePaths = { "supportTeam", "user" })
    List<SupportTeamMemberEntity> findBySupportTeamId(Long supportTeamId);

    List<SupportTeamMemberEntity> findByUserId(Long userId);

    @EntityGraph(attributePaths = { "supportTeam", "user" })
    List<SupportTeamMemberEntity> findBySupportTeamIdAndActiveTrue(Long supportTeamId);

    Optional<SupportTeamMemberEntity> findBySupportTeamIdAndUserId(Long supportTeamId, Long userId);

    boolean existsBySupportTeamIdAndUserId(Long supportTeamId, Long userId);

    boolean existsBySupportTeamIdAndUserIdAndActiveTrue(Long supportTeamId, Long userId);

    Optional<SupportTeamMemberEntity> findBySupportTeamIdAndUserIdAndActiveTrue(Long supportTeamId, Long userId);
}
