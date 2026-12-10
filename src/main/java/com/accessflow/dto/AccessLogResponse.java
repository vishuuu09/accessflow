package com.accessflow.dto;

import com.accessflow.model.AccessLog;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccessLogResponse {

    private Long id;
    private String cardUid;
    private String gateId;
    private AccessLog.AccessType accessType;
    private AccessLog.AccessStatus status;
    private String reason;
    private Long userId;
    private String userEmail;
    private String userFullName;
    private LocalDateTime timestamp;
    private LocalDateTime createdAt;
}