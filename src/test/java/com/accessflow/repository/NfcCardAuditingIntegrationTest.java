package com.accessflow.repository;

import com.accessflow.model.NfcCard;
import com.accessflow.model.User;
import com.accessflow.model.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class NfcCardAuditingIntegrationTest {

    @Autowired
    private NfcCardRepository nfcCardRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldPopulateIssuedAtAndUpdatedAtOnInsert() {
        User user = createUser("nfc-audit-insert@example.com");
        NfcCard card = new NfcCard("AUDIT-CARD-001", user);

        NfcCard savedCard = nfcCardRepository.saveAndFlush(card);

        assertNotNull(savedCard.getIssuedAt(),
                "issuedAt should be populated on insert");

        assertNotNull(savedCard.getUpdatedAt(),
                "updatedAt should be populated on insert");
    }

    @Test
    void shouldUpdateUpdatedAtWithoutChangingIssuedAt()
            throws InterruptedException {

        User user = createUser("nfc-audit-update@example.com");
        NfcCard card = new NfcCard("AUDIT-CARD-002", user);

        NfcCard savedCard = nfcCardRepository.saveAndFlush(card);

        LocalDateTime originalIssuedAt = savedCard.getIssuedAt();
        LocalDateTime originalUpdatedAt = savedCard.getUpdatedAt();

        Thread.sleep(20);

        savedCard.setIsActive(false);

        NfcCard updatedCard = nfcCardRepository.saveAndFlush(savedCard);

        assertEquals(originalIssuedAt, updatedCard.getIssuedAt(),
                "issuedAt should remain unchanged");

        assertTrue(updatedCard.getUpdatedAt().isAfter(originalUpdatedAt),
                "updatedAt should advance after an update");
    }

    @Test
    void shouldRejectDuplicateCardUidAtDatabaseLevel() {
        User user1 = createUser("nfc-duplicate-1@example.com");
        User user2 = createUser("nfc-duplicate-2@example.com");

        nfcCardRepository.saveAndFlush(
                new NfcCard("DUPLICATE-CARD-001", user1)
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> nfcCardRepository.saveAndFlush(
                        new NfcCard("DUPLICATE-CARD-001", user2)
                )
        );
    }

    @Test
    void shouldRejectAssigningTwoCardsToSameUserAtDatabaseLevel() {
        User user = createUser("nfc-same-user@example.com");

        nfcCardRepository.saveAndFlush(
                new NfcCard("SAME-USER-CARD-001", user)
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> nfcCardRepository.saveAndFlush(
                        new NfcCard("SAME-USER-CARD-002", user)
                )
        );
    }

    @Test
    void shouldAllowMultipleUnassignedCards() {
        NfcCard card1 = new NfcCard("UNASSIGNED-CARD-001", null);
        NfcCard card2 = new NfcCard("UNASSIGNED-CARD-002", null);

        nfcCardRepository.saveAndFlush(card1);
        nfcCardRepository.saveAndFlush(card2);

        assertEquals(2, nfcCardRepository.count());
    }

    private User createUser(String email) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash("test-password");
        user.setFullName("NFC Audit Test User");
        user.setRole(Role.STUDENT);
        user.setIsActive(true);

        return userRepository.saveAndFlush(user);
    }
}
