package com.accessflow.dto;

import lombok.Data;

@Data
public class NfcCardResponse {
    private Long id;
    private String cardUid;
    private Long userId;
    private String userEmail;
    private String userFullName;
    private Boolean isActive;
    private String issuedAt;
    private String updatedAt;

    public NfcCardResponse(Long id, String cardUid, Long userId, String userEmail, String userFullName,
                           Boolean isActive, String issuedAt, String updatedAt) {
        this.id = id;
        this.cardUid = cardUid;
        this.userId = userId;
        this.userEmail = userEmail;
        this.userFullName = userFullName;
        this.isActive = isActive;
        this.issuedAt = issuedAt;
        this.updatedAt = updatedAt;
    }
}
