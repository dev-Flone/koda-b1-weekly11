package com.example.HelpDeskManagementSystem.Repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.HelpDeskManagementSystem.Category.Category;
import com.example.HelpDeskManagementSystem.Entity.CategoryEntity;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<CategoryEntity> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsBySupportTeamId(Long supportTeamId);

    List<CategoryEntity> findBySupportTeamId(Long supportTeamId);

    List<CategoryEntity> findByActiveTrue();
}
