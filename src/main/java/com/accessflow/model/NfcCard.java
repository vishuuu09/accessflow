package com.accessflow.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "nfc_cards")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor
public class NfcCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "card_uid", unique = true, nullable = false, length = 64)
    private String cardUid;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true)
    private User user;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @CreatedDate
    @Column(name = "issued_at", nullable = false, updatable = false)
    private LocalDateTime issuedAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    public NfcCard(String cardUid, User user) {
        this.cardUid = cardUid;
        this.user = user;
        this.isActive = true;
    }

    // Getters
    public Long getId() {
        return id;
    }

    public String getCardUid() {
        return cardUid;
    }

    public User getUser() {
        return user;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    // Setters
    public void setId(Long id) {
        this.id = id;
    }

    public void setCardUid(String cardUid) {
        this.cardUid = cardUid;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public void setIssuedAt(LocalDateTime issuedAt) {
        this.issuedAt = issuedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
