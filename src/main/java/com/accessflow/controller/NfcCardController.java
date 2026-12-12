package com.accessflow.controller;

import com.accessflow.dto.NfcCardRequest;
import com.accessflow.dto.NfcCardResponse;
import com.accessflow.service.NfcCardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
public class NfcCardController {

    private final NfcCardService nfcCardService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<NfcCardResponse> issueCard(@Valid @RequestBody NfcCardRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(nfcCardService.issueCard(request));
    }

    @PostMapping("/{cardId}/assign/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<NfcCardResponse> assignCardToUser(
            @PathVariable Long cardId,
            @PathVariable Long userId) {
        return ResponseEntity.ok(nfcCardService.assignCardToUser(cardId, userId));
    }

    @DeleteMapping("/{cardId}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> unassignCard(@PathVariable Long cardId) {
        nfcCardService.unassignCard(cardId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{cardId}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<NfcCardResponse> deactivateCard(@PathVariable Long cardId) {
        return ResponseEntity.ok(nfcCardService.deactivateCard(cardId));
    }

    @GetMapping("/{cardId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<NfcCardResponse> getCardById(@PathVariable Long cardId) {
        return ResponseEntity.ok(nfcCardService.getCardById(cardId));
    }

    @GetMapping("/uid/{cardUid}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<NfcCardResponse> getCardByUid(@PathVariable String cardUid) {
        return ResponseEntity.ok(nfcCardService.getCardByUid(cardUid));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY') or @userSecurity.isCurrentUser(#userId)")
    public ResponseEntity<NfcCardResponse> getCardByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(nfcCardService.getCardByUserId(userId));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<NfcCardResponse>> getAllCards() {
        return ResponseEntity.ok(nfcCardService.getAllCards());
    }
}
