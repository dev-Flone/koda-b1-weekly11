package com.example.HelpDeskManagementSystem.supportteam;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SupportTeamRepository extends JpaRepository<SupportTeamEntity, Long> {

    Optional<SupportTeamEntity> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByCodeAndIdNot(String code, Long id);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
