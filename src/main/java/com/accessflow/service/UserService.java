
package com.accessflow.service;

import com.accessflow.model.User;
import com.accessflow.repository.UserRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    @Transactional
    public User save(User user) {

        // UserService.save() receives a raw password from registration.
        if (user.getPasswordHash() != null) {
            user.setPasswordHash(
                    passwordEncoder.encode(user.getPasswordHash())
            );
        }

        User savedUser = userRepository.save(user);

        Map<String, Object> auditValues = new LinkedHashMap<>();
        auditValues.put("email", savedUser.getEmail());
        auditValues.put("fullName", savedUser.getFullName());
        auditValues.put("role", savedUser.getRole().name());

        try {
            String newValues = objectMapper.writeValueAsString(auditValues);

            auditLogService.logAction(
                    savedUser.getId(),
                    "USER_CREATED",
                    "USER",
                    savedUser.getId(),
                    null,
                    newValues,
                    null,
                    null
            );
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Failed to serialize user audit data", ex
            );
        }

        return savedUser;
    }

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }
}
