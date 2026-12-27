package com.example.HelpDeskManagementSystem.audit.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.HelpDeskManagementSystem.audit.entity.AuditLogEntity;

public interface AuditLogRepository extends JpaRepository<AuditLogEntity, Long> {

    @Query("""
            select a from AuditLogEntity a
            left join a.actor actor
            where (:actorId is null or actor.id = :actorId)
              and (:action is null or lower(a.action) like lower(concat('%', :action, '%')))
              and (:entityType is null or lower(a.entityType) like lower(concat('%', :entityType, '%')))
              and (:entityId is null or a.entityId = :entityId)
              and (:correlationId is null or a.correlationId = :correlationId)
            """)
    Page<AuditLogEntity> search(
            @Param("actorId") Long actorId,
            @Param("action") String action,
            @Param("entityType") String entityType,
            @Param("entityId") String entityId,
            @Param("correlationId") String correlationId,
            Pageable pageable);
}
