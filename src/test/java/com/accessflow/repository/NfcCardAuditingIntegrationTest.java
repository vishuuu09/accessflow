
package com.accessflow.repository;

import com.accessflow.model.NfcCard;
import com.accessflow.model.User;
import com.accessflow.model.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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
