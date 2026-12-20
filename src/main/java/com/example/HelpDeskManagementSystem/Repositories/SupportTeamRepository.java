package com.example.HelpDeskManagementSystem.Repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.HelpDeskManagementSystem.Entity.SupportTeamEntity;

public interface SupportTeamRepository extends JpaRepository<SupportTeamEntity, Long> {

    Optional<SupportTeamEntity> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByNameIgnoreCase(String name);
}
