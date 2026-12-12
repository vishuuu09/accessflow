package com.accessflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class NfcCardRequest {

    @NotBlank(message = "Card UID is required")
    @Size(min = 4, max = 64, message = "Card UID must be between 4 and 64 characters")
    private String cardUid;

    @Positive(message = "User ID must be positive")
    private Long userId;

    public String getCardUid() {
        return cardUid;
    }

    public void setCardUid(String cardUid) {
        this.cardUid = cardUid;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }
}