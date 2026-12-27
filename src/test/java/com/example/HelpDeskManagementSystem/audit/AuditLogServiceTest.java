package com.example.HelpDeskManagementSystem.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.example.HelpDeskManagementSystem.audit.dto.AuditLogResponse;
import com.example.HelpDeskManagementSystem.audit.entity.AuditLogEntity;
import com.example.HelpDeskManagementSystem.audit.repository.AuditLogRepository;
import com.example.HelpDeskManagementSystem.audit.service.AuditLogService;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private AuditLogService auditLogService;

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void recordInTransactionShouldIncludeActorActionEntityAndCorrelationId() {
        MDC.put("correlationId", "corr-123");
        UserEntity actor = new UserEntity();
        actor.setId(102L);
        actor.setUsername("supervisor");

        auditLogService.recordInTransaction(actor, "TICKET_ASSIGNED", "TICKET", "500");

        ArgumentCaptor<AuditLogEntity> captor = ArgumentCaptor.forClass(AuditLogEntity.class);
        verify(auditLogRepository).save(captor.capture());
        AuditLogEntity saved = captor.getValue();
        assertEquals(102L, saved.getActor().getId());
        assertEquals("TICKET_ASSIGNED", saved.getAction());
        assertEquals("TICKET", saved.getEntityType());
        assertEquals("500", saved.getEntityId());
        assertEquals("corr-123", saved.getCorrelationId());
    }

    @Test
    void recordShouldAllowUnknownActorForFailedLogin() {
        MDC.clear();
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        auditLogService.record(999L, "LOGIN_FAILED", "USER", null);

        ArgumentCaptor<AuditLogEntity> captor = ArgumentCaptor.forClass(AuditLogEntity.class);
        verify(auditLogRepository).save(captor.capture());
        assertNull(captor.getValue().getActor());
        assertEquals("LOGIN_FAILED", captor.getValue().getAction());
        assertNull(captor.getValue().getCorrelationId());
    }

    @Test
    void searchShouldApplyFiltersAndReturnCorrelationId() {
        AuditLogEntity entity = new AuditLogEntity();
        entity.setId(7L);
        entity.setAction("APPROVAL_REJECTED");
        entity.setEntityType("TICKET_APPROVAL");
        entity.setEntityId("2");
        entity.setCorrelationId("corr-7");
        entity.setCreatedAt(Instant.now());
        when(auditLogRepository.search(eq(102L), eq("APPROVAL_REJECTED"), eq("TICKET_APPROVAL"),
                eq("2"), eq("corr-7"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(entity)));

        var page = auditLogService.search(102L, "APPROVAL_REJECTED", "TICKET_APPROVAL",
                "2", "corr-7", "createdAt", "ASC", 0, 20);

        assertEquals(1, page.getTotalElements());
        AuditLogResponse response = page.getContent().getFirst();
        assertEquals("corr-7", response.correlationId());
        assertEquals("APPROVAL_REJECTED", response.action());
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(auditLogRepository).search(eq(102L), eq("APPROVAL_REJECTED"), eq("TICKET_APPROVAL"),
                eq("2"), eq("corr-7"), pageableCaptor.capture());
        assertEquals(20, pageableCaptor.getValue().getPageSize());
        assertEquals(org.springframework.data.domain.Sort.Direction.ASC,
                pageableCaptor.getValue().getSort().getOrderFor("createdAt").getDirection());
    }

    @Test
    void searchShouldRejectUnsupportedSortField() {
        assertThrows(IllegalArgumentException.class,
                () -> auditLogService.search(null, null, null, null, null, "passwordHash", "DESC", 0, 20));
    }
}
