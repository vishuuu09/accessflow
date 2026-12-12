package com.accessflow.controller;

import com.accessflow.dto.AuthResponse;
import com.accessflow.exception.DuplicateEmailException;
import com.accessflow.dto.LoginRequest;
import com.accessflow.dto.RegisterRequest;
import com.accessflow.model.User;
import com.accessflow.model.Role;
import com.accessflow.repository.UserRepository;
import com.accessflow.security.UserDetailsImpl;
import com.accessflow.service.UserService;
import com.accessflow.config.JwtUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final UserService userService;
    private final JwtUtil jwtUtil;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        // Check if user already exists
        if (userService.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException("Email already exists");
        }

        // Create new user
        User user = new User();
        user.setEmail(request.getEmail());
        user.setPasswordHash(request.getPassword()); // Will be encoded by security config
        user.setFullName(request.getFullName());
        user.setRole(Role.STUDENT); // Default role

        User savedUser = userService.save(user);

        // Generate JWT
        String token = jwtUtil.generateToken(savedUser);

        return ResponseEntity.status(HttpStatus.CREATED).body(new AuthResponse(
            token,
            savedUser.getEmail(),
            savedUser.getFullName(),
            savedUser.getRole().name()
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        User user = userDetails.getUser();
        String token = jwtUtil.generateToken(user);

        return ResponseEntity.ok(new AuthResponse(
            token,
            user.getEmail(),
            user.getFullName(),
            user.getRole().name()
        ));
    }
}