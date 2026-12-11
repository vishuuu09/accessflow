package com.accessflow.security;

import com.accessflow.config.JwtConfig;
import com.accessflow.model.Role;
import com.accessflow.model.User;
import com.accessflow.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * OAuth2 Resource Server tests: verifies how the Nimbus-based JWT decoder and
 * the DB-backed authentication converter handle tokens that are valid but
 * expired, signed with the wrong key, or whose subject no longer exists.
 *
 * Valid-token acceptance and role authorization are covered in
 * {@link SecurityAuthorizationTest}; this class covers the rejection paths.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class OAuth2ResourceServerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtConfig jwtConfig;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User admin;

    @BeforeEach
    void setUp() {
        admin = new User();
        admin.setEmail("oauth-admin@test.com");
        admin.setPasswordHash(passwordEncoder.encode("adminpass123"));
        admin.setFullName("OAuth Admin");
        admin.setRole(Role.ADMIN);
        admin.setIsActive(true);
        admin = userRepository.save(admin);
    }

    private String tokenSignedWith(SecretKey key, Instant issuedAt, Instant expiration) {
        return Jwts.builder()
                .subject(admin.getEmail())
                .claim("userId", admin.getId())
                .claim("role", admin.getRole().name())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiration))
                .signWith(key)
                .compact();
    }

    private SecretKey keyFrom(String secret) {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    // ---------- Valid token (control case) ----------

    @Test
    public void validToken_IsAccepted_Returns200() throws Exception {
        String token = tokenSignedWith(
                keyFrom(jwtConfig.getSecret()),
                Instant.now(),
                Instant.now().plus(1, ChronoUnit.HOURS));

        mockMvc.perform(get("/api/cards").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    // ---------- Expired token ----------

    @Test
    public void expiredToken_Returns401() throws Exception {
        String token = tokenSignedWith(
                keyFrom(jwtConfig.getSecret()),
                Instant.now().minus(2, ChronoUnit.HOURS),
                Instant.now().minus(1, ChronoUnit.HOURS));

        mockMvc.perform(get("/api/cards").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Wrong signing key ----------

    @Test
    public void tokenSignedWithDifferentKey_Returns401() throws Exception {
        String otherSecret = jwtConfig.getSecret() + "different-secret-suffix-for-testing";
        String token = tokenSignedWith(
                keyFrom(otherSecret),
                Instant.now(),
                Instant.now().plus(1, ChronoUnit.HOURS));

        mockMvc.perform(get("/api/cards").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Unknown subject (valid signature, no matching user) ----------

    @Test
    public void tokenForUnknownUser_Returns401() throws Exception {
        String token = Jwts.builder()
                .subject("ghost@nowhere.com")
                .claim("userId", 99999L)
                .claim("role", "ADMIN")
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plus(1, ChronoUnit.HOURS)))
                .signWith(keyFrom(jwtConfig.getSecret()))
                .compact();

        mockMvc.perform(get("/api/cards").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Deactivated user (valid signature, user disabled) ----------

    @Test
    public void tokenForDeactivatedUser_Returns401() throws Exception {
        admin.setIsActive(false);
        userRepository.save(admin);

        String token = Jwts.builder()
                .subject(admin.getEmail())
                .claim("userId", admin.getId())
                .claim("role", admin.getRole().name())
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plus(1, ChronoUnit.HOURS)))
                .signWith(keyFrom(jwtConfig.getSecret()))
                .compact();

        mockMvc.perform(get("/api/cards").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }
}
