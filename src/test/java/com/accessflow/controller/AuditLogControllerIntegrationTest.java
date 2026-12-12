package com.accessflow.controller;

import com.accessflow.model.AuditLog;
import com.accessflow.repository.AuditLogRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuditLogControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuditLogRepository auditLogRepository;

    private AuditLog createAuditLog(
            Long actorUserId,
            String action,
            String entityType,
            Long entityId,
            Instant timestamp) {

        AuditLog log = AuditLog.builder()
                .actorUserId(actorUserId)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .timestamp(timestamp)
                .ipAddress("127.0.0.1")
                .userAgent("Integration Test")
                .build();

        return auditLogRepository.saveAndFlush(log);
    }

    private void createTestLogs() {
        Instant now = Instant.now();

        createAuditLog(101L, "CREATE", "USER", 1L, now.minus(3, java.time.temporal.ChronoUnit.MINUTES));
        createAuditLog(101L, "UPDATE", "USER", 1L, now.minus(2, java.time.temporal.ChronoUnit.MINUTES));
        createAuditLog(202L, "DELETE", "CARD", 2L, now.minus(1, java.time.temporal.ChronoUnit.MINUTES));
    }

    // =========================================================
    // PAGINATION TESTS
    // =========================================================

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllLogsPagedReturnsPaginationMetadata() throws Exception {

        mockMvc.perform(get("/api/audit/paged"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").exists())
                .andExpect(jsonPath("$.totalPages").exists())
                .andExpect(jsonPath("$.first").value(true));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllLogsPagedAcceptsCustomPageAndSize() throws Exception {

        mockMvc.perform(get("/api/audit/paged")
                        .param("page", "0")
                        .param("size", "5")
                        .param("sortBy", "timestamp")
                        .param("direction", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(5));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllLogsPagedRejectsNegativePage() throws Exception {

        mockMvc.perform(get("/api/audit/paged")
                        .param("page", "-1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllLogsPagedRejectsInvalidPageSize() throws Exception {

        mockMvc.perform(get("/api/audit/paged")
                        .param("size", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllLogsPagedRejectsPageSizeAboveMaximum() throws Exception {

        mockMvc.perform(get("/api/audit/paged")
                        .param("size", "101"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllLogsPagedRejectsUnsupportedSortField() throws Exception {

        mockMvc.perform(get("/api/audit/paged")
                        .param("sortBy", "password"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllLogsPagedRejectsInvalidSortDirection() throws Exception {

        mockMvc.perform(get("/api/audit/paged")
                        .param("direction", "sideways"))
                .andExpect(status().isBadRequest());
    }

    // =========================================================
    // FILTERING TESTS
    // =========================================================

    @Test
    @WithMockUser(roles = "ADMIN")
    void getLogsByActorPagedReturnsMatchingLogs() throws Exception {

        createTestLogs();

        mockMvc.perform(get("/api/audit/actor/101/paged"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].actorUserId").value(101));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getLogsByEntityTypePagedReturnsMatchingLogs() throws Exception {

        createTestLogs();

        mockMvc.perform(get("/api/audit/entity-type/USER/paged"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].entityType").value("USER"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getLogsByEntityPagedReturnsMatchingLogs() throws Exception {

        createTestLogs();

        mockMvc.perform(get("/api/audit/entity/paged")
                        .param("entityType", "USER")
                        .param("entityId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].entityId").value(1));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getLogsByTimeRangePagedReturnsMatchingLogs() throws Exception {

        createTestLogs();

        Instant start = Instant.now().minus(10, java.time.temporal.ChronoUnit.MINUTES);
        Instant end = Instant.now();

        mockMvc.perform(get("/api/audit/range/paged")
                        .param("startTime", start.toString())
                        .param("endTime", end.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getLogsByActorAndTimeRangePagedReturnsMatchingLogs() throws Exception {

        createTestLogs();

        Instant start = Instant.now().minus(10, java.time.temporal.ChronoUnit.MINUTES);
        Instant end = Instant.now();

        mockMvc.perform(get("/api/audit/actor/101/range/paged")
                        .param("startTime", start.toString())
                        .param("endTime", end.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));
    }

    // =========================================================
    // VALIDATION TESTS
    // =========================================================

    @Test
    @WithMockUser(roles = "ADMIN")
    void getLogsByTimeRangePagedRejectsInvalidRange() throws Exception {

        Instant start = Instant.now();
        Instant end = start.minus(1, java.time.temporal.ChronoUnit.DAYS);

        mockMvc.perform(get("/api/audit/range/paged")
                        .param("startTime", start.toString())
                        .param("endTime", end.toString()))
                .andExpect(status().isBadRequest());
    }

    // =========================================================
    // AUTHORIZATION TESTS
    // =========================================================

    @Test
    @WithMockUser(roles = "FACULTY")
    void getAllLogsPagedRejectsFacultyAccess() throws Exception {

        mockMvc.perform(get("/api/audit/paged"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void getAllLogsPagedRejectsStudentAccess() throws Exception {

        mockMvc.perform(get("/api/audit/paged"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllLogsPagedRejectsUnauthenticatedAccess() throws Exception {

        mockMvc.perform(get("/api/audit/paged"))
                .andExpect(status().isUnauthorized());
    }
}
