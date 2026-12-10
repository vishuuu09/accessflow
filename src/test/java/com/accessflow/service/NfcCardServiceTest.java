package com.accessflow.service;

import com.accessflow.cache.NfcCardCacheService;
import com.accessflow.dto.NfcCardRequest;
import com.accessflow.dto.NfcCardResponse;
import com.accessflow.exception.CardAlreadyAssignedException;
import com.accessflow.exception.CardNotFoundException;
import com.accessflow.model.NfcCard;
import com.accessflow.model.User;
import com.accessflow.model.Role;
import com.accessflow.repository.NfcCardRepository;
import com.accessflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class NfcCardServiceTest {

    @Mock
    private NfcCardRepository nfcCardRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NfcCardCacheService cacheService;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private NfcCardService nfcCardService;

    private User testUser;
    private NfcCard testCard;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setEmail("test@example.com");
        testUser.setFullName("Test User");
        testUser.setRole(Role.STUDENT);

        testCard = new NfcCard("ABC123DEF456", testUser);
        testCard.setId(1L);
    }

    @Test
    void issueCard_Success() {
        NfcCardRequest request = new NfcCardRequest();
        request.setCardUid("NEW789CARD");
        request.setUserId(1L);

        when(nfcCardRepository.existsByCardUid("NEW789CARD")).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(nfcCardRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(nfcCardRepository.save(any(NfcCard.class))).thenAnswer(inv -> {
            NfcCard c = inv.getArgument(0);
            c.setId(2L);
            return c;
        });
        doNothing().when(cacheService).cacheCard(any(NfcCard.class));
        doNothing().when(auditLogService).logAction(any(), any(), any(), any(), any(), any(), any(), any());

        NfcCardResponse response = nfcCardService.issueCard(request);

        assertNotNull(response);
        assertEquals("NEW789CARD", response.getCardUid());
        assertEquals(1L, response.getUserId());
        verify(nfcCardRepository).save(any(NfcCard.class));
        verify(cacheService).cacheCard(any(NfcCard.class));
    }

    @Test
    void issueCard_DuplicateCardUid_ThrowsException() {
        NfcCardRequest request = new NfcCardRequest();
        request.setCardUid("ABC123DEF456");
        request.setUserId(1L);

        when(nfcCardRepository.existsByCardUid("ABC123DEF456")).thenReturn(true);

        assertThrows(CardAlreadyAssignedException.class, () -> nfcCardService.issueCard(request));
        verify(nfcCardRepository, never()).save(any());
    }

    @Test
    void issueCard_UserAlreadyHasCard_ThrowsException() {
        NfcCardRequest request = new NfcCardRequest();
        request.setCardUid("NEW789CARD");
        request.setUserId(1L);

        when(nfcCardRepository.existsByCardUid("NEW789CARD")).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(nfcCardRepository.findByUserId(1L)).thenReturn(Optional.of(testCard));

        assertThrows(CardAlreadyAssignedException.class, () -> nfcCardService.issueCard(request));
    }

    @Test
    void assignCardToUser_Success() {
        NfcCard unassignedCard = new NfcCard("UNASSIGNED123", null);
        unassignedCard.setId(3L);

        when(nfcCardRepository.findById(3L)).thenReturn(Optional.of(unassignedCard));
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(nfcCardRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(nfcCardRepository.save(any(NfcCard.class))).thenAnswer(inv -> inv.getArgument(0));
        doNothing().when(cacheService).cacheCard(any(NfcCard.class));
        doNothing().when(auditLogService).logAction(any(), any(), any(), any(), any(), any(), any(), any());

        NfcCardResponse response = nfcCardService.assignCardToUser(3L, 1L);

        assertNotNull(response);
        assertEquals("UNASSIGNED123", response.getCardUid());
        assertEquals(1L, response.getUserId());
        assertEquals(testUser.getId(), unassignedCard.getUser().getId());
    }

    @Test
    void assignCardToUser_CardAlreadyAssigned_ThrowsException() {
        when(nfcCardRepository.findById(1L)).thenReturn(Optional.of(testCard));

        assertThrows(CardAlreadyAssignedException.class, () -> nfcCardService.assignCardToUser(1L, 2L));
    }

    @Test
    void getCardByUid_CacheHit_ReturnsCached() {
        when(cacheService.getCachedCard("ABC123DEF456")).thenReturn(Optional.of(testCard));

        NfcCardResponse response = nfcCardService.getCardByUid("ABC123DEF456");

        assertEquals("ABC123DEF456", response.getCardUid());
        verify(nfcCardRepository, never()).findByCardUidWithUser(anyString());
    }

    @Test
    void getCardByUid_CacheMiss_QueriesDatabaseAndCaches() {
        when(cacheService.getCachedCard("ABC123DEF456")).thenReturn(Optional.empty());
        when(nfcCardRepository.findByCardUidWithUser("ABC123DEF456")).thenReturn(Optional.of(testCard));
        doNothing().when(cacheService).cacheCard(any(NfcCard.class));

        NfcCardResponse response = nfcCardService.getCardByUid("ABC123DEF456");

        assertEquals("ABC123DEF456", response.getCardUid());
        verify(nfcCardRepository).findByCardUidWithUser("ABC123DEF456");
        verify(cacheService).cacheCard(testCard);
    }

    @Test
    void getAllCards_ReturnsAll() {
        when(nfcCardRepository.findAll()).thenReturn(List.of(testCard));

        List<NfcCardResponse> responses = nfcCardService.getAllCards();

        assertEquals(1, responses.size());
    }
}
