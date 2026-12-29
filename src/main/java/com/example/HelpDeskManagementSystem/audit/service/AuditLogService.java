package com.example.HelpDeskManagementSystem.audit.service;

import java.util.Locale;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.time.Instant;

import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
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
        return search(actorId, action, entityType, entityId, correlationId, null, null, null,
                sortBy, direction, page, size);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> search(Long actorId, String action, String entityType, String entityId,
            String correlationId, String search, Instant from, Instant to,
            String sortBy, String direction, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, buildSort(sortBy, direction));
        String actionFilter = blankToNull(action);
        String entityTypeFilter = blankToNull(entityType);
        String entityIdFilter = blankToNull(entityId);
        String correlationFilter = blankToNull(correlationId);
        String searchFilter = blankToNull(search);
        Specification<AuditLogEntity> specification = (root, query, builder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            var actor = root.join("actor", jakarta.persistence.criteria.JoinType.LEFT);
            if (actorId != null) predicates.add(builder.equal(actor.get("id"), actorId));
            if (actionFilter != null) predicates.add(builder.like(builder.lower(root.get("action")), "%" + actionFilter.toLowerCase(Locale.ROOT) + "%"));
            if (entityTypeFilter != null) predicates.add(builder.like(builder.lower(root.get("entityType")), "%" + entityTypeFilter.toLowerCase(Locale.ROOT) + "%"));
            if (entityIdFilter != null) predicates.add(builder.equal(root.get("entityId"), entityIdFilter));
            if (correlationFilter != null) predicates.add(builder.equal(root.get("correlationId"), correlationFilter));
            if (searchFilter != null) {
                String pattern = "%" + searchFilter.toLowerCase(Locale.ROOT) + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("action")), pattern),
                        builder.like(builder.lower(root.get("entityType")), pattern),
                        builder.like(builder.lower(root.get("entityId")), pattern),
                        builder.like(builder.lower(actor.get("username")), pattern),
                        builder.like(builder.lower(actor.get("fullName")), pattern)));
            }
            if (from != null) predicates.add(builder.greaterThanOrEqualTo(root.get("createdAt"), from));
            if (to != null) predicates.add(builder.lessThanOrEqualTo(root.get("createdAt"), to));
            return builder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        return auditLogRepository.findAll(specification, pageable).map(this::toResponse);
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
                entity.getActor() != null ? entity.getActor().getFullName() : null,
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
