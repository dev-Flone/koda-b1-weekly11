package com.example.HelpDeskManagementSystem.supportteam.repository;


import com.example.HelpDeskManagementSystem.supportteam.entity.SupportTeamEntity;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SupportTeamRepository extends JpaRepository<SupportTeamEntity, Long> {

    Optional<SupportTeamEntity> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByCodeAndIdNot(String code, Long id);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    List<SupportTeamEntity> findByActiveTrue();
}
