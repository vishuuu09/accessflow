
package com.accessflow.repository;

import com.accessflow.model.Role;
import com.accessflow.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class UserAuditingIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldPopulateCreatedAtAndUpdatedAtOnInsert() {
        User user = createUser("audit-insert@example.com");

        User savedUser = userRepository.saveAndFlush(user);

        assertNotNull(savedUser.getCreatedAt(),
                "createdAt should be populated on insert");

        assertNotNull(savedUser.getUpdatedAt(),
                "updatedAt should be populated on insert");
    }

    @Test
    void shouldUpdateUpdatedAtWithoutChangingCreatedAt()
            throws InterruptedException {

        User user = createUser("audit-update@example.com");

        User savedUser = userRepository.saveAndFlush(user);

        LocalDateTime originalCreatedAt = savedUser.getCreatedAt();
        LocalDateTime originalUpdatedAt = savedUser.getUpdatedAt();

        Thread.sleep(20);

        savedUser.setFullName("Updated Test User");

        User updatedUser = userRepository.saveAndFlush(savedUser);

        assertEquals(originalCreatedAt, updatedUser.getCreatedAt(),
                "createdAt should remain unchanged");

        assertTrue(updatedUser.getUpdatedAt().isAfter(originalUpdatedAt),
                "updatedAt should advance after an update");
    }

    @Test
    void shouldRejectDuplicateEmailAtDatabaseLevel() {
        userRepository.saveAndFlush(
                createUser("duplicate-email@example.com")
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(
                        createUser("duplicate-email@example.com")
                )
        );
    }

    private User createUser(String email) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash("test-password");
        user.setFullName("Test User");
        user.setRole(Role.STUDENT);
        user.setIsActive(true);
        return user;
    }
}
