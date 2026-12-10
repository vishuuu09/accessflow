package com.accessflow.service;

import com.accessflow.model.User;
import com.accessflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public User save(User user) {
        // Encode password if not already encoded
        if (user.getPasswordHash() != null && !user.getPasswordHash().startsWith("$2a$")) {
            user.setPasswordHash(passwordEncoder.encode(user.getPasswordHash()));
        }
        User savedUser = userRepository.save(user);

        // Audit log for user creation
        auditLogService.logAction(
                savedUser.getId(),
                "USER_CREATED",
                "USER",
                savedUser.getId(),
                null,
                String.format("{\"email\":\"%s\",\"fullName\":\"%s\",\"role\":\"%s\"}",
                        savedUser.getEmail(), savedUser.getFullName(), savedUser.getRole()),
                null,
                null
        );

        return savedUser;
    }

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }
}