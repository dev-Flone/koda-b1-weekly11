package com.example.HelpDeskManagementSystem.category;

import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {

    public CategoryEntity toEntity(CreateCategoryRequest request) {
        CategoryEntity category = new CategoryEntity();
        category.setCode(request.code().trim());
        category.setName(request.name());
        category.setDescription(request.description());
        return category;
    }

    public void updateEntity(CategoryEntity category, UpdateCategoryRequest request) {
        category.setCode(request.code().trim());
        category.setName(request.name());
        category.setDescription(request.description());
    }

    public CategoryResponse toResponse(CategoryEntity category) {
        return new CategoryResponse(
                category.getId(),
                category.getCode(),
                category.getName(),
                category.getDescription(),
                category.getSupportTeam() == null ? null : category.getSupportTeam().getId(),
                category.getSupportTeam() == null ? null : category.getSupportTeam().getName());
    }
}
