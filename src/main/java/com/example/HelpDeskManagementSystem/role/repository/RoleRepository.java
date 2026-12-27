package com.example.HelpDeskManagementSystem.role.repository;


import com.example.HelpDeskManagementSystem.role.entity.RoleEntity;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<RoleEntity, Long> {

    Optional<RoleEntity> findByCode(String code);

    boolean existsByCode(String code);

    List<RoleEntity> findByCodeIn(Set<String> codes);
}
