package com.accessflow.controller;

import com.accessflow.dto.NfcCardRequest;
import com.accessflow.model.NfcCard;
import com.accessflow.model.User;
import com.accessflow.model.Role;
import com.accessflow.repository.NfcCardRepository;
import com.accessflow.repository.UserRepository;
import com.accessflow.service.NfcCardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class NfcCardControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NfcCardRepository nfcCardRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    @WithMockUser(roles = "ADMIN")
    public void testIssueCard() throws Exception {
        // Create a user first
        User user = new User();
        user.setEmail("test@example.com");
        user.setPasswordHash("password");
        user.setFullName("Test User");
        user.setRole(Role.STUDENT);
        User savedUser = userRepository.save(user);

        mockMvc.perform(post("/api/cards")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"cardUid\":\"TEST123CARD\",\"userId\":" + savedUser.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cardUid").value("TEST123CARD"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    public void testGetAllCards() throws Exception {
        mockMvc.perform(get("/api/cards"))
                .andExpect(status().isOk());
    }
}
