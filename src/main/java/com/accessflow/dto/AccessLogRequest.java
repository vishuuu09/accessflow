package com.accessflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AccessLogRequest {

    @NotBlank
    @Size(min = 4, max = 64)
    private String cardUid;

    @NotBlank
    @Size(min = 1, max = 32)
    private String gateId;

    @NotNull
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