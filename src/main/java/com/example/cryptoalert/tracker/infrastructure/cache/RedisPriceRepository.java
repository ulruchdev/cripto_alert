package com.example.cryptoalert.tracker.infrastructure.cache;

import com.example.cryptoalert.shared.exception.BusinessException;
import com.example.cryptoalert.shared.exception.ErrorCode;
import com.example.cryptoalert.tracker.domain.model.AssetPrice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Optional;

/**
 * Dépôt Redis pour la mise en cache des prix d'actifs.
 * Clé : "price:{assetId}" — TTL configurable via application.yml.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class RedisPriceRepository {

    private static final String KEY_PREFIX = "price:";

    private final RedisTemplate<String, Object> redisTemplate;

    @Value("${app.cache.price-ttl-seconds:60}")
    private long priceTtlSeconds;

    /**
     * Enregistre un prix en cache.
     */
    public void save(AssetPrice assetPrice) {
        String key = buildKey(assetPrice.getAssetId());
        try {
            redisTemplate.opsForValue().set(key, assetPrice, Duration.ofSeconds(priceTtlSeconds));
            log.debug("Cache WRITE {} → {} USD (TTL={}s)",
                      assetPrice.getAssetId(), assetPrice.getPriceUsd(), priceTtlSeconds);
        } catch (Exception ex) {
            log.error("Échec écriture Redis pour la clé {} : {}", key, ex.getMessage());
            throw new BusinessException(ErrorCode.CACHE_WRITE_FAILED,
                    "Impossible d'écrire en cache : " + key, ex);
        }
    }

    /**
     * Récupère un prix depuis le cache.
     * @return Optional vide si la clé est expirée ou absente.
     */
    public Optional<AssetPrice> findById(String assetId) {
        String key = buildKey(assetId);
        try {
            Object cached = redisTemplate.opsForValue().get(key);
            if (cached instanceof AssetPrice price) {
                log.debug("Cache HIT {} → {} USD", assetId, price.getPriceUsd());
                return Optional.of(price);
            }
            log.debug("Cache MISS {}", assetId);
            return Optional.empty();
        } catch (Exception ex) {
            log.warn("Erreur lecture Redis pour {} : {} — fallback vers API", assetId, ex.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Supprime manuellement une entrée (utile pour forcer un refresh).
     */
    public void evict(String assetId) {
        String key = buildKey(assetId);
        redisTemplate.delete(key);
        log.debug("Cache EVICT {}", assetId);
    }

    /**
     * Vérifie si une clé de cooldown d'alerte existe encore.
     * Clé : "alert-cooldown:{assetId}"
     */
    public boolean isCooldownActive(String assetId) {
        String key = "alert-cooldown:" + assetId;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /**
     * Positionne le cooldown d'alerte pour un actif.
     */
    public void setCooldown(String assetId, Duration duration) {
        String key = "alert-cooldown:" + assetId;
        redisTemplate.opsForValue().set(key, "1", duration);
        log.info("Cooldown positionné pour {} pendant {}s", assetId, duration.getSeconds());
    }

    private String buildKey(String assetId) {
        return KEY_PREFIX + assetId.toLowerCase();
    }
}
