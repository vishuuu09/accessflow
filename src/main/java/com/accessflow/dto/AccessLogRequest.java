package com.accessflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AccessLogRequest {

    @NotBlank(message = "Card UID is required")
    @Size(min = 4, max = 64, message = "Card UID must be between 4 and 64 characters")
    private String cardUid;

    @NotBlank(message = "Gate ID is required")
    @Size(max = 32, message = "Gate ID must not exceed 32 characters")
    private String gateId;

    @NotNull(message = "Access type is required")
    private AccessType accessType;

    public enum AccessType {
        ENTRY, EXIT
    }

    public String getCardUid() {
        return cardUid;
    }

    public void setCardUid(String cardUid) {
        this.cardUid = cardUid;
    }

    public String getGateId() {
        return gateId;
    }

    public void setGateId(String gateId) {
        this.gateId = gateId;
    }

    public AccessType getAccessType() {
        return accessType;
    }

    public void setAccessType(AccessType accessType) {
        this.accessType = accessType;
    }
}