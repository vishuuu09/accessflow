package com.accessflow.service;

import com.accessflow.dto.AuditLogResponse;
import com.accessflow.model.AccessLog;
import com.accessflow.model.AuditLog;
import com.accessflow.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Transactional
    public void logAccessAttempt(Long actorUserId, String cardUid, String gateId,
                                 AccessLog.AccessType accessType, AccessLog.AccessStatus status,
                                 String reason, String ipAddress, String userAgent) {
        String action = "ACCESS_" + accessType.name() + "_" + status.name();

        AuditLog auditLog = AuditLog.builder()
                .actorUserId(actorUserId != null ? actorUserId : 0L) // 0 for system/unknown
                .action(action)
                .entityType("ACCESS_LOG")
                .entityId(null)
                .oldValues(null)
                .newValues(String.format("{\"cardUid\":\"%s\",\"gateId\":\"%s\",\"accessType\":\"%s\",\"status\":\"%s\",\"reason\":\"%s\"}",
                        cardUid, gateId, accessType, status, reason != null ? reason : ""))
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(auditLog);
    }

    @Transactional
    public void logAction(Long actorUserId, String action, String entityType, Long entityId,
                          String oldValues, String newValues, String ipAddress, String userAgent) {
        AuditLog auditLog = AuditLog.builder()
                .actorUserId(actorUserId)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .oldValues(oldValues)
                .newValues(newValues)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(auditLog);
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getAllLogs() {
        return auditLogRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getLogsByActor(Long actorUserId) {
        return auditLogRepository.findByActorUserId(actorUserId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getLogsByEntityType(String entityType) {
        return auditLogRepository.findByEntityType(entityType).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getLogsByTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        return auditLogRepository.findByTimeRange(startTime, endTime).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getLogsByActorAndTimeRange(Long actorUserId, LocalDateTime startTime, LocalDateTime endTime) {
        return auditLogRepository.findByActorAndTimeRange(actorUserId, startTime, endTime).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getLogsByEntity(String entityType, Long entityId) {
        return auditLogRepository.findByEntity(entityType, entityId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private AuditLogResponse toResponse(AuditLog log) {
        return AuditLogResponse.builder()
                .id(log.getId())
                .actorUserId(log.getActorUserId())
                .actorEmail(null) // Would need user lookup
                .actorFullName(null) // Would need user lookup
                .action(log.getAction())
                .entityType(log.getEntityType())
                .entityId(log.getEntityId())
                .oldValues(log.getOldValues())
                .newValues(log.getNewValues())
                .ipAddress(log.getIpAddress())
                .userAgent(log.getUserAgent())
                .timestamp(log.getTimestamp())
                .createdAt(log.getCreatedAt())
                .build();
    }
}