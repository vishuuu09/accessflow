
package com.accessflow.controller;

import com.accessflow.cache.NfcCardCacheService;
import com.accessflow.model.NfcCard;
import com.accessflow.model.User;
import com.accessflow.model.Role;
import com.accessflow.repository.NfcCardRepository;
import com.accessflow.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertNull;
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

    @MockBean
    private NfcCardCacheService cacheService;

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

        Mockito.doNothing().when(cacheService).cacheCard(Mockito.any());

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

    @Test
    @WithMockUser(roles = "ADMIN")
    public void testUnassignCard() throws Exception {
        // Create user and card
        User user = new User();
        user.setEmail("unassign@example.com");
        user.setPasswordHash("password");
        user.setFullName("Unassign User");
        user.setRole(Role.STUDENT);
        User savedUser = userRepository.save(user);

        NfcCard card = new NfcCard();
        card.setCardUid("UNASSIGN_CARD");
        card.setUser(savedUser);
        card.setIsActive(true);
        NfcCard savedCard = nfcCardRepository.save(card);

        // Mock Redis cache update
        Mockito.doNothing().when(cacheService).cacheCard(Mockito.any());

        // Unassign the card
        mockMvc.perform(delete("/api/cards/{cardId}/assign", savedCard.getId()))
                .andExpect(status().isNoContent());

        // Verify that the card is actually unassigned in the database
        NfcCard unassignedCard = nfcCardRepository.findById(savedCard.getId())
                .orElseThrow();

        assertNull(unassignedCard.getUser(),
                "Card should have no assigned user after unassignment");
    }

    // ---------- Request validation tests ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    public void issueCardWithBlankUid_Returns400() throws Exception {
        mockMvc.perform(post("/api/cards")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"cardUid\":\"\",\"userId\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.cardUid").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    public void issueCardWithShortUid_Returns400() throws Exception {
        mockMvc.perform(post("/api/cards")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"cardUid\":\"ABC\",\"userId\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.cardUid").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    public void issueCardWithNonPositiveUserId_Returns400() throws Exception {
        mockMvc.perform(post("/api/cards")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"cardUid\":\"VALIDCARD001\",\"userId\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.userId").exists());
    }
}