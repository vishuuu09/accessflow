package com.accessflow.controller;

import com.accessflow.model.NfcCard;
import com.accessflow.model.User;
import com.accessflow.model.Role;
import com.accessflow.repository.NfcCardRepository;
import com.accessflow.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class AccessLogControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NfcCardRepository nfcCardRepository;

    @Test
    @WithMockUser(roles = "FACULTY")
    public void testProcessAccessReturnsCreated() throws Exception {
        // Create a user
        User user = new User();
        user.setEmail("access-test@example.com");
        user.setPasswordHash("password");
        user.setFullName("Access Test User");
        user.setRole(Role.STUDENT);
        user.setIsActive(true);
        User savedUser = userRepository.save(user);

        // Create an active NFC card assigned to the user
        NfcCard card = new NfcCard();
        card.setCardUid("ACCESS_TEST_CARD");
        card.setUser(savedUser);
        card.setIsActive(true);
        nfcCardRepository.save(card);

        // Perform access scan - should return 201 CREATED
        mockMvc.perform(post("/api/access/scan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cardUid\":\"ACCESS_TEST_CARD\",\"gateId\":\"GATE001\",\"accessType\":\"ENTRY\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cardUid").value("ACCESS_TEST_CARD"))
                .andExpect(jsonPath("$.gateId").value("GATE001"))
                .andExpect(jsonPath("$.accessType").value("ENTRY"))
                .andExpect(jsonPath("$.status").value("GRANTED"));
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    public void testProcessAccessReturnsCreatedForDenied() throws Exception {
        // Create a user
        User user = new User();
        user.setEmail("denied-test@example.com");
        user.setPasswordHash("password");
        user.setFullName("Denied Test User");
        user.setRole(Role.STUDENT);
        user.setIsActive(true);
        User savedUser = userRepository.save(user);

        // Create an INACTIVE NFC card assigned to the user (will be DENIED)
        NfcCard card = new NfcCard();
        card.setCardUid("DENIED_TEST_CARD");
        card.setUser(savedUser);
        card.setIsActive(false); // Inactive card = access denied
        nfcCardRepository.save(card);

        // Perform access scan - should return 201 CREATED even for DENIED
        mockMvc.perform(post("/api/access/scan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cardUid\":\"DENIED_TEST_CARD\",\"gateId\":\"GATE001\",\"accessType\":\"ENTRY\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cardUid").value("DENIED_TEST_CARD"))
                .andExpect(jsonPath("$.gateId").value("GATE001"))
                .andExpect(jsonPath("$.accessType").value("ENTRY"))
                .andExpect(jsonPath("$.status").value("DENIED"))
                .andExpect(jsonPath("$.reason").exists());
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    public void testProcessAccessRejectsBlankCardUid() throws Exception {
        mockMvc.perform(post("/api/access/scan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cardUid\":\"\",\"gateId\":\"GATE001\",\"accessType\":\"ENTRY\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.cardUid").exists());
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    public void testProcessAccessRejectsBlankGateId() throws Exception {
        mockMvc.perform(post("/api/access/scan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cardUid\":\"VALID_CARD\",\"gateId\":\"\",\"accessType\":\"ENTRY\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.gateId").exists());
    }

    @Test
    @WithMockUser(roles = "FACULTY")
    public void testProcessAccessRejectsNullAccessType() throws Exception {
        mockMvc.perform(post("/api/access/scan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cardUid\":\"VALID_CARD\",\"gateId\":\"GATE001\",\"accessType\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.accessType").exists());
    }
}