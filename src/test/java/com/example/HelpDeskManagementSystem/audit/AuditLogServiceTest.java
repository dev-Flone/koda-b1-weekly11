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
import org.springframework.data.jpa.domain.Specification;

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
        UserEntity actor = new UserEntity();
        actor.setUsername("bayu");
        actor.setFullName("Bayu");
        entity.setActor(actor);
        when(auditLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(entity)));

        var page = auditLogService.search(102L, "APPROVAL_REJECTED", "TICKET_APPROVAL",
                "2", "corr-7", "createdAt", "ASC", 0, 20);

        assertEquals(1, page.getTotalElements());
        AuditLogResponse response = page.getContent().getFirst();
        assertEquals("corr-7", response.correlationId());
        assertEquals("Bayu", response.actorName());
        assertEquals("APPROVAL_REJECTED", response.action());
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(auditLogRepository).findAll(any(Specification.class), pageableCaptor.capture());
        assertEquals(20, pageableCaptor.getValue().getPageSize());
        assertEquals(org.springframework.data.domain.Sort.Direction.ASC,
                pageableCaptor.getValue().getSort().getOrderFor("createdAt").getDirection());
    }

    @Test
    void searchShouldMatchEntityTypeExactlyIgnoringCase() {
        when(auditLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        auditLogService.search(null, null, "TICKET", null, null, null, null, null, null, null, 0, 20);

        ArgumentCaptor<Specification<AuditLogEntity>> specCaptor = ArgumentCaptor.forClass(Specification.class);
        verify(auditLogRepository).findAll(specCaptor.capture(), any(Pageable.class));

        var root = org.mockito.Mockito.mock(jakarta.persistence.criteria.Root.class);
        var query = org.mockito.Mockito.mock(jakarta.persistence.criteria.CriteriaQuery.class);
        var builder = org.mockito.Mockito.mock(jakarta.persistence.criteria.CriteriaBuilder.class);
        var actorJoin = org.mockito.Mockito.mock(jakarta.persistence.criteria.Join.class);
        var entityTypePath = org.mockito.Mockito.mock(jakarta.persistence.criteria.Path.class);
        var lowerEntityType = org.mockito.Mockito.mock(jakarta.persistence.criteria.Expression.class);
        var eqPredicate = org.mockito.Mockito.mock(jakarta.persistence.criteria.Predicate.class);

        when(root.join("actor", jakarta.persistence.criteria.JoinType.LEFT)).thenReturn(actorJoin);
        when(root.get("entityType")).thenReturn(entityTypePath);
        when(builder.lower(entityTypePath)).thenReturn(lowerEntityType);
        when(builder.equal(lowerEntityType, "ticket")).thenReturn(eqPredicate);

        specCaptor.getValue().toPredicate(root, query, builder);

        verify(builder).equal(lowerEntityType, "ticket");
        verify(builder, org.mockito.Mockito.never()).like(eq(lowerEntityType), any(String.class));
    }

    @Test
    void searchShouldRejectUnsupportedSortField() {
        assertThrows(IllegalArgumentException.class,
                () -> auditLogService.search(null, null, null, null, null, "passwordHash", "DESC", 0, 20));
    }
}
