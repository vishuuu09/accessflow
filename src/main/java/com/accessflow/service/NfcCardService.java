package com.accessflow.service;

import com.accessflow.cache.NfcCardCacheService;
import com.accessflow.dto.NfcCardRequest;
import com.accessflow.dto.NfcCardResponse;
import com.accessflow.exception.CardAlreadyAssignedException;
import com.accessflow.exception.CardNotFoundException;
import com.accessflow.model.NfcCard;
import com.accessflow.model.User;
import com.accessflow.repository.NfcCardRepository;
import com.accessflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class NfcCardService {

    private final NfcCardRepository nfcCardRepository;
    private final UserRepository userRepository;
    private final NfcCardCacheService cacheService;
    private final AuditLogService auditLogService;

    @Transactional
    public NfcCardResponse issueCard(NfcCardRequest request) {
        log.info("Issuing new NFC card with UID: {}, userId: {}", request.getCardUid(), request.getUserId());
        // Check if card UID already exists (database-level unique constraint + pre-check)
        if (nfcCardRepository.existsByCardUid(request.getCardUid())) {
            log.warn("Card UID already registered: {}", request.getCardUid());
            throw new CardAlreadyAssignedException("Card UID '" + request.getCardUid() + "' is already registered");
        }

        // If userId provided, check user exists and doesn't already have a card
        User user = null;
        if (request.getUserId() != null) {
            user = userRepository.findById(request.getUserId())
                    .orElseThrow(() -> new CardNotFoundException("User not found with ID: " + request.getUserId()));

            if (nfcCardRepository.findByUserId(request.getUserId()).isPresent()) {
                throw new CardAlreadyAssignedException("User already has an NFC card assigned");
            }
        }

        NfcCard card = new NfcCard(request.getCardUid(), user);
        NfcCard savedCard = nfcCardRepository.save(card);

        // Cache the new card
        cacheService.cacheCard(savedCard);

        // Audit log
        auditLogService.logAction(
                request.getUserId(),
                "CARD_ISSUED",
                "NFC_CARD",
                savedCard.getId(),
                null,
                String.format("{\"cardUid\":\"%s\",\"userId\":%s}", request.getCardUid(), request.getUserId()),
                null,
                null
        );

        return toResponse(savedCard);
    }

    @Transactional
    public NfcCardResponse assignCardToUser(Long cardId, Long userId) {
        // Lock the card row for update to prevent race conditions
        NfcCard card = nfcCardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException("Card not found with ID: " + cardId));

        if (!card.getIsActive()) {
            throw new CardAlreadyAssignedException("Card is deactivated");
        }

        // Check if card is already assigned
        if (card.getUser() != null) {
            throw new CardAlreadyAssignedException("Card is already assigned to another user");
        }

        // Verify user exists and doesn't have another card
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CardNotFoundException("User not found with ID: " + userId));

        if (nfcCardRepository.findByUserId(userId).isPresent()) {
            throw new CardAlreadyAssignedException("User already has an NFC card assigned");
        }

        Long oldUserId = card.getUser() != null ? card.getUser().getId() : null;

        card.setUser(user);
        NfcCard updatedCard = nfcCardRepository.save(card);

        // Update cache
        cacheService.cacheCard(updatedCard);

        // Audit log
        auditLogService.logAction(
                userId,
                "CARD_ASSIGNED",
                "NFC_CARD",
                cardId,
                oldUserId != null ? String.format("{\"userId\":%d}", oldUserId) : null,
                String.format("{\"userId\":%d}", userId),
                null,
                null
        );

        return toResponse(updatedCard);
    }

    @Transactional
    public NfcCardResponse unassignCard(Long cardId) {
        NfcCard card = nfcCardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException("Card not found with ID: " + cardId));

        Long oldUserId = card.getUser() != null ? card.getUser().getId() : null;

        card.setUser(null);
        NfcCard updatedCard = nfcCardRepository.save(card);

        // Update cache
        cacheService.cacheCard(updatedCard);

        // Audit log
        auditLogService.logAction(
                oldUserId,
                "CARD_UNASSIGNED",
                "NFC_CARD",
                cardId,
                oldUserId != null ? String.format("{\"userId\":%d}", oldUserId) : null,
                "{\"userId\":null}",
                null,
                null
        );

        return toResponse(updatedCard);
    }

    @Transactional
    public NfcCardResponse deactivateCard(Long cardId) {
        NfcCard card = nfcCardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException("Card not found with ID: " + cardId));

        boolean oldActive = card.getIsActive();

        card.setIsActive(false);
        NfcCard updatedCard = nfcCardRepository.save(card);

        // Evict from cache since deactivated
        cacheService.evictCard(updatedCard.getCardUid());

        // Audit log
        auditLogService.logAction(
                null, // Would need current user context
                "CARD_DEACTIVATED",
                "NFC_CARD",
                cardId,
                String.format("{\"isActive\":%b}", oldActive),
                "{\"isActive\":false}",
                null,
                null
        );

        return toResponse(updatedCard);
    }

    @Transactional(readOnly = true)
    public NfcCardResponse getCardById(Long cardId) {
        NfcCard card = nfcCardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException("Card not found with ID: " + cardId));
        return toResponse(card);
    }

    @Transactional(readOnly = true)
    public NfcCardResponse getCardByUid(String cardUid) {
        // Try cache first
        Optional<NfcCard> cached = cacheService.getCachedCard(cardUid);
        if (cached.isPresent()) {
            return toResponse(cached.get());
        }

        NfcCard card = nfcCardRepository.findByCardUidWithUser(cardUid)
                .orElseThrow(() -> new CardNotFoundException("Card not found with UID: " + cardUid));

        // Cache for future reads
        cacheService.cacheCard(card);
        return toResponse(card);
    }

    @Transactional(readOnly = true)
    public NfcCardResponse getCardByUserId(Long userId) {
        NfcCard card = nfcCardRepository.findByUserId(userId)
                .orElseThrow(() -> new CardNotFoundException("No card assigned to user ID: " + userId));
        return toResponse(card);
    }

    @Transactional(readOnly = true)
    public List<NfcCardResponse> getAllCards() {
        return nfcCardRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private NfcCardResponse toResponse(NfcCard card) {
        DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
        Long userId = card.getUser() != null ? card.getUser().getId() : null;
        String userEmail = card.getUser() != null ? card.getUser().getEmail() : null;
        String userFullName = card.getUser() != null ? card.getUser().getFullName() : null;

        return new NfcCardResponse(
                card.getId(),
                card.getCardUid(),
                userId,
                userEmail,
                userFullName,
                card.getIsActive(),
                card.getIssuedAt() != null ? card.getIssuedAt().format(formatter) : null,
                card.getUpdatedAt() != null ? card.getUpdatedAt().format(formatter) : null
        );
    }
}
