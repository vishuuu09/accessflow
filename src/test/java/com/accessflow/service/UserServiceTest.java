
package com.accessflow.service;

import com.accessflow.model.AuditLog;
import com.accessflow.model.Role;
import com.accessflow.model.User;
import com.accessflow.repository.AuditLogRepository;
import com.accessflow.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doThrow;

@SpringBootTest
class UserServiceTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @SpyBean
    private AuditLogService auditLogService;

    @AfterEach
    void cleanUp() {
        auditLogRepository.deleteAll();
        userRepository.deleteAll();
    }

    private User createUser(String email, String fullName) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash("StrongPassword123!");
        user.setFullName(fullName);
        user.setRole(Role.STUDENT);
        user.setIsActive(true);
        return user;
    }

    @Test
    void save_EncodesPasswordBeforePersistence() {
        User saved = userService.save(
                createUser("password@test.com", "Password Test")
        );

        assertNotNull(saved.getId());
        assertNotEquals("StrongPassword123!", saved.getPasswordHash());
        assertTrue(
                passwordEncoder.matches(
                        "StrongPassword123!",
                        saved.getPasswordHash()
                )
        );
    }

    @Test
    void save_CreatesAuditLog() {
        User saved = userService.save(
                createUser("audit@test.com", "Audit Test")
        );

        List<AuditLog> logs =
                auditLogRepository.findByEntity("USER", saved.getId());

        assertEquals(1, logs.size());
        assertEquals("USER_CREATED", logs.get(0).getAction());
        assertEquals(saved.getId(), logs.get(0).getActorUserId());
    }

    @Test
    void save_SerializesSpecialCharactersAsValidJson() throws Exception {
        String fullName = "Test \"User\" with \\ special characters";

        User saved = userService.save(
                createUser("json@test.com", fullName)
        );

        List<AuditLog> logs =
                auditLogRepository.findByEntity("USER", saved.getId());

        assertEquals(1, logs.size());

        JsonNode json = objectMapper.readTree(
                logs.get(0).getNewValues()
        );

        assertEquals(fullName, json.get("fullName").asText());
        assertEquals("json@test.com", json.get("email").asText());
        assertEquals("STUDENT", json.get("role").asText());
    }

    @Test
    void save_RollsBackUserWhenAuditLoggingFails() {
        doThrow(new IllegalStateException("Simulated audit failure"))
                .when(auditLogService)
                .logAction(
                        any(Long.class),
                        anyString(),
                        anyString(),
                        any(Long.class),
                        isNull(),
                        anyString(),
                        isNull(),
                        isNull()
                );

        assertThrows(
                IllegalStateException.class,
                () -> userService.save(
                        createUser("rollback@test.com", "Rollback Test")
                )
        );

        assertFalse(userRepository.existsByEmail("rollback@test.com"));
    }
}
