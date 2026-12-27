package com.example.HelpDeskManagementSystem.category.mapper;


import com.example.HelpDeskManagementSystem.category.dto.CategoryResponse;
import com.example.HelpDeskManagementSystem.category.dto.CreateCategoryRequest;
import com.example.HelpDeskManagementSystem.category.dto.UpdateCategoryRequest;
import com.example.HelpDeskManagementSystem.category.entity.CategoryEntity;

import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {

    public CategoryEntity toEntity(CreateCategoryRequest request) {
        CategoryEntity category = new CategoryEntity();
        category.setCode(request.code().trim());
        category.setName(request.name());
        category.setDescription(request.description());
        category.setRequiresApproval(Boolean.TRUE.equals(request.requiresApproval()));
        return category;
    }

    public void updateEntity(CategoryEntity category, UpdateCategoryRequest request) {
        category.setCode(request.code().trim());
        category.setName(request.name());
        category.setDescription(request.description());
        if (request.requiresApproval() != null) {
            category.setRequiresApproval(request.requiresApproval());
        }
    }

    public CategoryResponse toResponse(CategoryEntity category) {
        return new CategoryResponse(
                category.getId(),
                category.getCode(),
                category.getName(),
                category.getDescription(),
                category.getSupportTeam() == null ? null : category.getSupportTeam().getId(),
                category.getSupportTeam() == null ? null : category.getSupportTeam().getName(),
                category.isRequiresApproval());
    }
}
