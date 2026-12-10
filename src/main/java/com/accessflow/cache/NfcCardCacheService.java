package com.accessflow.cache;

import com.accessflow.model.NfcCard;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class NfcCardCacheService {

    private static final String CARD_CACHE_PREFIX = "nfc:card:";
    private static final Duration CARD_CACHE_TTL = Duration.ofHours(24);

    private final RedisTemplate<String, Object> redisTemplate;

    public void cacheCard(NfcCard card) {
        String key = CARD_CACHE_PREFIX + card.getCardUid();
        redisTemplate.opsForValue().set(key, card, CARD_CACHE_TTL);
    }

    public Optional<NfcCard> getCachedCard(String cardUid) {
        String key = CARD_CACHE_PREFIX + cardUid;
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached instanceof NfcCard card) {
            return Optional.of(card);
        }
        return Optional.empty();
    }

    public void evictCard(String cardUid) {
        String key = CARD_CACHE_PREFIX + cardUid;
        redisTemplate.delete(key);
    }

    public void evictUserCards(Long userId) {
        // Note: In production, use Redis SCAN or a secondary index
        // This is a simple implementation
    }
}
