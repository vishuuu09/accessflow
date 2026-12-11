package com.accessflow.service;

import com.accessflow.dto.AccessLogRequest;
import com.accessflow.dto.AccessLogResponse;
import com.accessflow.exception.CardNotFoundException;
import com.accessflow.model.AccessLog;
import com.accessflow.model.NfcCard;
import com.accessflow.model.User;
import com.accessflow.repository.AccessLogRepository;
import com.accessflow.repository.NfcCardRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccessLogService {

    private final AccessLogRepository accessLogRepository;
    private final NfcCardRepository nfcCardRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public AccessLogResponse processAccess(AccessLogRequest request, String ipAddress, String userAgent) {
        log.info("Processing access request: cardUid={}, gateId={}, type={}",
                request.getCardUid(), request.getGateId(), request.getAccessType());

        // Find the NFC card
        NfcCard card = nfcCardRepository.findByCardUidWithUser(request.getCardUid())
                .orElseThrow(() -> {
                    log.warn("Access denied: Card not found UID={}", request.getCardUid());
                    return new CardNotFoundException("Card not found with UID: " + request.getCardUid());
                });

        User user = card.getUser();

        // Convert DTO enum to entity enum
        AccessLog.AccessType accessType = AccessLog.AccessType.valueOf(request.getAccessType().name());

        // Determine access status
        AccessLog.AccessStatus status;
        String reason = null;

        if (!card.getIsActive()) {
            status = AccessLog.AccessStatus.DENIED;
            reason = "Card is deactivated";
        } else if (user == null) {
            status = AccessLog.AccessStatus.DENIED;
            reason = "Card is not assigned to any user";
        } else if (!user.getIsActive()) {
            status = AccessLog.AccessStatus.DENIED;
            reason = "User account is deactivated";
        } else {
            status = AccessLog.AccessStatus.GRANTED;
        }

        if (status == AccessLog.AccessStatus.DENIED) {
            log.warn("Access DENIED for cardUid={}, reason={}", request.getCardUid(), reason);
        } else {
            log.info("Access GRANTED for cardUid={}, userId={}, gateId={}",
                    request.getCardUid(), user != null ? user.getId() : "null", request.getGateId());
        }

        // Create access log entry
        AccessLog accessLog = AccessLog.builder()
                .cardUid(request.getCardUid())
                .gateId(request.getGateId())
                .accessType(accessType)
                .status(status)
                .reason(reason)
                .user(user)
                .timestamp(LocalDateTime.now())
                .build();

        AccessLog savedLog = accessLogRepository.save(accessLog);

        // Audit log for access attempt
        auditLogService.logAccessAttempt(
                user != null ? user.getId() : null,
                request.getCardUid(),
                request.getGateId(),
                accessType,
                status,
                reason,
                ipAddress,
                userAgent
        );

        return toResponse(savedLog);
    }

    @Transactional(readOnly = true)
    public List<AccessLogResponse> getAllLogs() {
        return accessLogRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AccessLogResponse> getLogsByCardUid(String cardUid) {
        return accessLogRepository.findByCardUid(cardUid).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AccessLogResponse> getLogsByUserId(Long userId) {
        return accessLogRepository.findByUserId(userId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AccessLogResponse> getLogsByGateId(String gateId) {
        return accessLogRepository.findByGateId(gateId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AccessLogResponse> getLogsByTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        return accessLogRepository.findByTimeRange(startTime, endTime).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AccessLogResponse> getLogsByGateAndTimeRange(String gateId, LocalDateTime startTime, LocalDateTime endTime) {
        return accessLogRepository.findByGateAndTimeRange(gateId, startTime, endTime).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AccessLogResponse> getLogsByCardAndTimeRange(String cardUid, LocalDateTime startTime, LocalDateTime endTime) {
        return accessLogRepository.findByCardUidAndTimeRange(cardUid, startTime, endTime).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AccessLogResponse> getLogsByUserAndTimeRange(Long userId, LocalDateTime startTime, LocalDateTime endTime) {
        return accessLogRepository.findByUserIdAndTimeRange(userId, startTime, endTime).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AccessLogResponse> getDeniedLogsByTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        return accessLogRepository.findByStatusAndTimeRange(AccessLog.AccessStatus.DENIED, startTime, endTime).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private AccessLogResponse toResponse(AccessLog log) {
        return AccessLogResponse.builder()
                .id(log.getId())
                .cardUid(log.getCardUid())
                .gateId(log.getGateId())
                .accessType(log.getAccessType())
                .status(log.getStatus())
                .reason(log.getReason())
                .userId(log.getUser() != null ? log.getUser().getId() : null)
                .userEmail(log.getUser() != null ? log.getUser().getEmail() : null)
                .userFullName(log.getUser() != null ? log.getUser().getFullName() : null)
                .timestamp(log.getTimestamp())
                .createdAt(log.getCreatedAt())
                .build();
    }
}