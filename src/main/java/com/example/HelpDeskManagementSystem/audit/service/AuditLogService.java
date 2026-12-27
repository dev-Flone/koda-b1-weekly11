package com.example.HelpDeskManagementSystem.audit.service;

import java.util.Locale;
import java.util.Map;

import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.audit.dto.AuditLogResponse;
import com.example.HelpDeskManagementSystem.audit.entity.AuditLogEntity;
import com.example.HelpDeskManagementSystem.audit.repository.AuditLogRepository;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "id", "id",
            "actorId", "actor.id",
            "action", "action",
            "entityType", "entityType",
            "entityId", "entityId",
            "correlationId", "correlationId",
            "createdAt", "createdAt");

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long actorId, String action, String entityType, String entityId) {
        AuditLogEntity log = new AuditLogEntity();
        if (actorId != null) {
            UserEntity actor = userRepository.findById(actorId).orElse(null);
            log.setActor(actor);
        }
        populate(log, action, entityType, entityId);
        auditLogRepository.save(log);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void recordInTransaction(UserEntity actor, String action, String entityType, String entityId) {
        AuditLogEntity log = new AuditLogEntity();
        log.setActor(actor);
        populate(log, action, entityType, entityId);
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> search(Long actorId, String action, String entityType, String entityId,
            String correlationId, String sortBy, String direction, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, buildSort(sortBy, direction));
        return auditLogRepository.search(
                actorId,
                blankToNull(action),
                blankToNull(entityType),
                blankToNull(entityId),
                blankToNull(correlationId),
                pageable).map(this::toResponse);
    }

    private Sort buildSort(String sortBy, String direction) {
        String requestedField = (sortBy == null || sortBy.isBlank()) ? "createdAt" : sortBy;
        String entityField = SORT_FIELDS.get(requestedField);
        if (entityField == null) {
            throw new IllegalArgumentException("Unsupported sort field: " + requestedField);
        }
        String requestedDirection = (direction == null || direction.isBlank())
                ? "DESC" : direction.toUpperCase(Locale.ROOT);
        Sort.Direction sortDirection;
        try {
            sortDirection = Sort.Direction.fromString(requestedDirection);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Direction must be ASC or DESC");
        }
        return Sort.by(sortDirection, entityField).and(Sort.by(Sort.Direction.DESC, "id"));
    }

    private void populate(AuditLogEntity log, String action, String entityType, String entityId) {
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        String correlationId = MDC.get("correlationId");
        log.setCorrelationId(correlationId != null && !correlationId.isBlank()
                ? correlationId.substring(0, Math.min(correlationId.length(), 100))
                : null);
    }

    private AuditLogResponse toResponse(AuditLogEntity entity) {
        return new AuditLogResponse(
                entity.getId(),
                entity.getActor() != null ? entity.getActor().getId() : null,
                entity.getActor() != null ? entity.getActor().getUsername() : null,
                entity.getAction(),
                entity.getEntityType(),
                entity.getEntityId(),
                entity.getCorrelationId(),
                entity.getCreatedAt());
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
