package com.example.HelpDeskManagementSystem.Category;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.HelpDeskManagementSystem.audit.service.AuditLogService;
import com.example.HelpDeskManagementSystem.category.entity.CategoryEntity;
import com.example.HelpDeskManagementSystem.category.mapper.CategoryMapper;
import com.example.HelpDeskManagementSystem.category.repository.CategoryRepository;
import com.example.HelpDeskManagementSystem.category.dto.CategoryResponse;
import com.example.HelpDeskManagementSystem.category.service.CategoryService;
import com.example.HelpDeskManagementSystem.category.dto.CreateCategoryRequest;
import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.exceptions.BusinessRuleException;
import com.example.HelpDeskManagementSystem.supportteam.entity.SupportTeamEntity;
import com.example.HelpDeskManagementSystem.supportteam.repository.SupportTeamRepository;
import com.example.HelpDeskManagementSystem.ticket.repository.TicketRepository;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.security.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private SupportTeamRepository teamRepository;
    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private CategoryMapper mapper;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private CurrentUserService currentUserService;
    @InjectMocks
    private CategoryService categoryService;

    @Test
    void createShouldSaveCategoryWithActiveTeam() {
        CreateCategoryRequest request = new CreateCategoryRequest("NETWORK", "Network", "Network issues", 3L);
        SupportTeamEntity team = new SupportTeamEntity();
        team.setId(3L);
        team.setName("IT Support");
        team.setActive(true);
        CategoryEntity entity = new CategoryEntity();
        entity.setCode("NETWORK");
        CategoryEntity saved = new CategoryEntity();
        saved.setId(7L);
        saved.setCode("NETWORK");
        saved.setName("Network");
        saved.setSupportTeam(team);
        CategoryResponse expected = new CategoryResponse(7L, "NETWORK", "Network", "Network issues", 3L, "IT Support");
        when(categoryRepository.existsByCode("NETWORK")).thenReturn(false);
        when(teamRepository.findById(3L)).thenReturn(Optional.of(team));
        when(mapper.toEntity(request)).thenReturn(entity);
        when(categoryRepository.save(entity)).thenReturn(saved);
        when(mapper.toResponse(saved)).thenReturn(expected);
        when(currentUserService.getCurrentActor()).thenReturn(new UserEntity());

        assertEquals(expected, categoryService.createCategory(request));
        assertEquals(team, entity.getSupportTeam());
        verify(categoryRepository).save(entity);
    }

    @Test
    void createShouldRejectDuplicateCode() {
        CreateCategoryRequest request = new CreateCategoryRequest("NETWORK", "Network", null, 3L);
        when(categoryRepository.existsByCode("NETWORK")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> categoryService.createCategory(request));
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void findByIdShouldReportMissingCategory() {
        when(categoryRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> categoryService.findCategoryById(404L));
    }

    @Test
    void deleteShouldRejectCategoryUsedByTickets() {
        when(categoryRepository.existsById(1L)).thenReturn(true);
        when(ticketRepository.existsByCategory_Id(1L)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> categoryService.deleteCategory(1L));
        verify(categoryRepository, never()).deleteById(1L);
    }
}
