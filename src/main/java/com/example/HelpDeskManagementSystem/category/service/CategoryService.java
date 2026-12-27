package com.example.HelpDeskManagementSystem.category.service;


import com.example.HelpDeskManagementSystem.category.dto.CategoryResponse;
import com.example.HelpDeskManagementSystem.category.dto.CreateCategoryRequest;
import com.example.HelpDeskManagementSystem.category.dto.UpdateCategoryRequest;
import com.example.HelpDeskManagementSystem.category.entity.CategoryEntity;
import com.example.HelpDeskManagementSystem.category.mapper.CategoryMapper;
import com.example.HelpDeskManagementSystem.category.repository.CategoryRepository;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.audit.service.AuditLogService;
import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.exceptions.BusinessRuleException;
import com.example.HelpDeskManagementSystem.supportteam.entity.SupportTeamEntity;
import com.example.HelpDeskManagementSystem.supportteam.repository.SupportTeamRepository;
import com.example.HelpDeskManagementSystem.ticket.repository.TicketRepository;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.security.CurrentUserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final SupportTeamRepository teamRepository;
    private final TicketRepository ticketRepository;
    private final CategoryMapper mapper;
    private final AuditLogService auditLogService;
    private final CurrentUserService currentUserService;

    @Transactional
    public CategoryResponse createCategory(CreateCategoryRequest request) {
        if (categoryRepository.existsByCode(request.code().trim())) {
            throw new IllegalArgumentException("Category code already exists: " + request.code());
        }

        SupportTeamEntity team = findActiveTeam(request.supportTeamId());
        CategoryEntity category = mapper.toEntity(request);
        category.setSupportTeam(team);
        category.setActive(true);
        CategoryEntity saved = categoryRepository.save(category);
        audit(actionActor(), "CATEGORY_CREATED", "CATEGORY", String.valueOf(saved.getId()));
        return mapper.toResponse(saved);
    }

    public CategoryResponse findCategoryById(Long id) {
        return categoryRepository.findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with ID: " + id));
    }

    public List<CategoryResponse> findAll() {
        return categoryRepository.findAll()
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, UpdateCategoryRequest request) {
        CategoryEntity category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with ID: " + id));
        if (categoryRepository.existsByCodeAndIdNot(request.code().trim(), id)) {
            throw new IllegalArgumentException("Category code already exists: " + request.code());
        }

        category.setSupportTeam(findActiveTeam(request.supportTeamId()));
        mapper.updateEntity(category, request);
        CategoryEntity saved = categoryRepository.saveAndFlush(category);
        audit(actionActor(), "CATEGORY_UPDATED", "CATEGORY", String.valueOf(saved.getId()));
        return mapper.toResponse(saved);
    }

    @Transactional
    public void deleteCategory(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new ResourceNotFoundException("Category not found with ID: " + id);
        }
        if (ticketRepository.existsByCategory_Id(id)) {
            throw new BusinessRuleException("Cannot delete category because it is being used by tickets");
        }
        categoryRepository.deleteById(id);
    }

    @Transactional
    public void activate(Long id) {
        CategoryEntity category = findCategory(id);
        category.setActive(true);
    }

    @Transactional
    public void deactivate(Long id) {
        CategoryEntity category = findCategory(id);
        category.setActive(false);
    }

    public List<CategoryResponse> findBySupportTeamId(Long teamId) {
        if (!teamRepository.existsById(teamId))
            throw new ResourceNotFoundException("Support Team not found with ID: " + teamId);

        return categoryRepository.findBySupportTeamId(teamId).stream()
                .map(mapper::toResponse)
                .toList();
    }

    public List<CategoryResponse> findActiveBySupportTeamId(Long teamId) {
        if (!teamRepository.existsById(teamId))
            throw new ResourceNotFoundException("Support Team not found with ID: " + teamId);

        return categoryRepository.findBySupportTeamIdAndActiveTrue(teamId)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    // Helper
    private SupportTeamEntity findActiveTeam(Long teamId) {
        SupportTeamEntity team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Support team not found with ID: " + teamId));
        if (!team.isActive()) {
            throw new IllegalStateException("Cannot assign category to an inactive support team");
        }
        return team;
    }

    private CategoryEntity findCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with ID: " + id));
    }

    private UserEntity actionActor() {
        return currentUserService.getCurrentActor();
    }

    private void audit(UserEntity actor, String action, String entityType, String entityId) {
        auditLogService.recordInTransaction(actor, action, entityType, entityId);
    }
}
