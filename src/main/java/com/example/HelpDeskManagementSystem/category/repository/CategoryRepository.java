package com.example.HelpDeskManagementSystem.category.repository;


import com.example.HelpDeskManagementSystem.category.entity.CategoryEntity;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<CategoryEntity, Long> {

    Optional<CategoryEntity> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);

    boolean existsBySupportTeamId(Long supportTeamId);

    List<CategoryEntity> findBySupportTeamId(Long supportTeamId);

    List<CategoryEntity> findByActiveTrue();

    List<CategoryEntity> findBySupportTeamIdAndActiveTrue(Long supportTeamId);

}
