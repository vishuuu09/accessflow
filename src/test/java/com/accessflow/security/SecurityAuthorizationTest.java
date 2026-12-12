package com.accessflow.security;

import com.accessflow.cache.NfcCardCacheService;
import com.accessflow.config.JwtUtil;
import com.accessflow.model.User;
import com.accessflow.model.Role;
import com.accessflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;


import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Security tests: verifies that endpoints enforce authentication and role-based
 * access control (ADMIN / FACULTY / STUDENT) as declared with @PreAuthorize.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class SecurityAuthorizationTest {

    @MockBean
    private NfcCardCacheService cacheService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String studentToken;

    @BeforeEach
    void setUp() {
        // Create an ADMIN user
        User admin = new User();
        admin.setEmail("admin@test.com");
        admin.setPasswordHash(passwordEncoder.encode("adminpass123"));
        admin.setFullName("Admin User");
        admin.setRole(Role.ADMIN);
        admin.setIsActive(true);
        admin = userRepository.save(admin);
        adminToken = jwtUtil.generateToken(admin);

        // Create a STUDENT user
        User student = new User();
        student.setEmail("student@test.com");
        student.setPasswordHash(passwordEncoder.encode("studentpass123"));
        student.setFullName("Student User");
        student.setRole(Role.STUDENT);
        student.setIsActive(true);
        student = userRepository.save(student);
        studentToken = jwtUtil.generateToken(student);
    }

    // ---------- Unauthenticated access ----------

    @Test
    public void unauthenticatedRequestToProtectedEndpoint_Returns401() throws Exception {
        mockMvc.perform(get("/api/cards"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void unauthenticatedRequestToAccessLogs_Returns401() throws Exception {
        mockMvc.perform(get("/api/access"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void invalidJwtToken_Returns401() throws Exception {
        mockMvc.perform(get("/api/cards")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void malformedAuthorizationHeader_Returns401() throws Exception {
        mockMvc.perform(get("/api/cards")
                        .header("Authorization", "Basic dXNlcjpwYXNz"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Public endpoints ----------

    @Test
    public void healthEndpoint_IsAccessibleWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk());
    }

    // ---------- Role-based authorization ----------

    @Test
    public void studentCannotListAllCards_Returns403() throws Exception {
        mockMvc.perform(get("/api/cards")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    public void studentCannotIssueCard_Returns403() throws Exception {
        mockMvc.perform(post("/api/cards")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType("application/json")
                        .content("{\"cardUid\":\"STUCARD001\",\"userId\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    public void adminCanListAllCards_Returns200() throws Exception {
        mockMvc.perform(get("/api/cards")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    public void studentCannotListAccessLogs_Returns403() throws Exception {
        mockMvc.perform(get("/api/access")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    public void adminCanListAccessLogs_Returns200() throws Exception {
        mockMvc.perform(get("/api/access")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    // ---------- User ownership tests ----------

    @Test
    public void userCanAccessOwnCardDetails_Returns200() throws Exception {
        // First, issue a card to the student for this test
        Mockito.doNothing().when(cacheService).cacheCard(Mockito.any());

        mockMvc.perform(post("/api/cards")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType("application/json")
                        .content("{\"cardUid\":\"STUDENTCARD001\",\"userId\":" + getStudentId() + "}"))
                .andExpect(status().isCreated());

        // Student should be able to get their own card
        mockMvc.perform(get("/api/cards/user/" + getStudentId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());
    }

    @Test
    public void userCannotAccessOtherUserCardDetails_Returns403() throws Exception {
        // Student should not be able to get another user's card
        mockMvc.perform(get("/api/cards/user/" + getAdminId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    public void userCanAccessOwnAccessLogs_Returns200() throws Exception {
        // Student should be able to get their own access logs
        mockMvc.perform(get("/api/access/user/" + getStudentId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());
    }

    @Test
    public void userCannotAccessOtherUserAccessLogs_Returns403() throws Exception {
        // Student should not be able to get another user's access logs
        mockMvc.perform(get("/api/access/user/" + getAdminId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    // ---------- Access control on attendance endpoints ----------

    @Test
    public void studentCannotGetAttendanceSummary_Returns403() throws Exception {
        mockMvc.perform(get("/api/attendance/summary")
                        .param("startDate", "2024-01-01")
                        .param("endDate", "2024-01-31")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    public void adminCanGetAttendanceSummary_Returns200() throws Exception {
        mockMvc.perform(get("/api/attendance/summary")
                        .param("startDate", "2024-01-01")
                        .param("endDate", "2024-01-31")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    public void studentCanGetOwnAttendanceReport_Returns200() throws Exception {
        mockMvc.perform(get("/api/attendance/user/" + getStudentId())
                        .param("startDate", "2024-01-01")
                        .param("endDate", "2024-01-31")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());
    }

    // ---------- Helper methods ----------

    private Long getStudentId() {
        return userRepository.findByEmail("student@test.com").orElseThrow().getId();
    }

    private Long getAdminId() {
        return userRepository.findByEmail("admin@test.com").orElseThrow().getId();
    }

    // ---------- Standardized security error responses ----------

    @Test
    public void unauthenticatedRequest_ReturnsStandardJson401() throws Exception {
        mockMvc.perform(get("/api/cards"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Authentication required"))
                .andExpect(jsonPath("$.path").value("/api/cards"))
                .andExpect(jsonPath("$.fieldErrors").isMap());
    }

    @Test
    public void forbiddenRequest_ReturnsStandardJson403() throws Exception {
        mockMvc.perform(get("/api/cards")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("Access denied"))
                .andExpect(jsonPath("$.path").value("/api/cards"))
                .andExpect(jsonPath("$.fieldErrors").isMap());
    }
}