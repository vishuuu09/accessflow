
package com.accessflow.service;

import com.accessflow.dto.AuditLogResponse;
import com.accessflow.model.AccessLog;
import com.accessflow.model.AuditLog;
import com.accessflow.repository.AuditLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public void logAccessAttempt(Long actorUserId, String cardUid, String gateId,
                                 AccessLog.AccessType accessType, AccessLog.AccessStatus status,
                                 String reason, String ipAddress, String userAgent) {

        String action = "ACCESS_" + accessType.name() + "_" + status.name();

        AuditLog auditLog = AuditLog.builder()
                .actorUserId(actorUserId)
                .action(action)
                .entityType("ACCESS_LOG")
                .entityId(null)
                .oldValues(null)
                .newValues(toJson(Map.of(
                        "cardUid", cardUid,
                        "gateId", gateId,
                        "accessType", accessType.name(),
                        "status", status.name(),
                        "reason", reason != null ? reason : ""
                )))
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

    // Existing non-paginated methods retained for compatibility.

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
    public List<AuditLogResponse> getLogsByTimeRange(
            LocalDateTime startTime, LocalDateTime endTime) {

        return auditLogRepository.findByTimeRange(startTime, endTime).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getLogsByActorAndTimeRange(
            Long actorUserId, LocalDateTime startTime, LocalDateTime endTime) {

        return auditLogRepository.findByActorAndTimeRange(
                actorUserId, startTime, endTime
        ).stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getLogsByEntity(String entityType, Long entityId) {
        return auditLogRepository.findByEntity(entityType, entityId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // New paginated methods.

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAllLogs(Pageable pageable) {
        return auditLogRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getLogsByActor(Long actorUserId, Pageable pageable) {
        return auditLogRepository.findByActorUserId(actorUserId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getLogsByEntityType(String entityType, Pageable pageable) {
        return auditLogRepository.findByEntityType(entityType, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getLogsByTimeRange(
            LocalDateTime startTime, LocalDateTime endTime, Pageable pageable) {

        return auditLogRepository.findByTimeRange(startTime, endTime, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getLogsByActorAndTimeRange(
            Long actorUserId, LocalDateTime startTime,
            LocalDateTime endTime, Pageable pageable) {

        return auditLogRepository.findByActorAndTimeRange(
                actorUserId, startTime, endTime, pageable
        ).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getLogsByEntity(
            String entityType, Long entityId, Pageable pageable) {

        return auditLogRepository.findByEntity(entityType, entityId, pageable)
                .map(this::toResponse);
    }

    private String toJson(Map<String, Object> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Failed to serialize audit log data", exception
            );
        }
    }

    private AuditLogResponse toResponse(AuditLog log) {
        return AuditLogResponse.builder()
                .id(log.getId())
                .actorUserId(log.getActorUserId())
                .actorEmail(null)
                .actorFullName(null)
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
