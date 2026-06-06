package com.example.cryptoalert.tracker.infrastructure.client;

import com.example.cryptoalert.shared.exception.BusinessException;
import com.example.cryptoalert.tracker.domain.factory.AssetPriceFactory;
import com.example.cryptoalert.tracker.domain.model.AssetPrice;
import com.example.cryptoalert.tracker.domain.model.AssetType;
import com.example.cryptoalert.tracker.domain.ports.AssetClient;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/**
 * Adaptateur infrastructure vers l'API CoinGecko.
 * Implémente le port {@link AssetClient} pour les cryptomonnaies.
 *
 * Rate-limiting via Resilience4j : max 30 appels/minute (plan démo CoinGecko).
 */
@Slf4j
@Component
public class CoinGeckoRestClient implements AssetClient {

    private static final String PROVIDER = "CoinGecko";

    private final RestClient restClient;

    public CoinGeckoRestClient(@Qualifier("coinGeckoRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public boolean supports(AssetType assetType) {
        return AssetType.CRYPTO == assetType;
    }

    /**
     * GET /simple/price?ids={id}&vs_currencies=usd
     *         &include_24hr_change=true&include_24hr_vol=true&include_last_updated_at=true
     */
    @Override
    @RateLimiter(name = "coinGecko", fallbackMethod = "fetchPriceFallback")
    public AssetPrice fetchPrice(String assetId) {
        log.debug("CoinGecko → fetchPrice({})", assetId);
        try {
            @SuppressWarnings("unchecked")
            Map<String, Map<String, Object>> response = restClient.get()
                    .uri("/simple/price?ids={id}&vs_currencies=usd" +
                         "&include_24hr_change=true&include_24hr_vol=true" +
                         "&include_last_updated_at=true", assetId)
                    .retrieve()
                    .body(Map.class);

            if (response == null || !response.containsKey(assetId)) {
                throw new BusinessException.AssetNotFoundException(assetId);
            }

            AssetPrice price = AssetPriceFactory.fromCoinGecko(assetId, response.get(assetId));
            log.info("CoinGecko ✓ {} → {} USD", assetId, price.getPriceUsd());
            return price;

        } catch (BusinessException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new BusinessException.PriceFetchException(PROVIDER, ex);
        }
    }

    /**
     * Batch optimisé : une seule requête pour plusieurs actifs.
     */
    @Override
    @RateLimiter(name = "coinGecko")
    public List<AssetPrice> fetchPrices(List<String> assetIds) {
        String ids = String.join(",", assetIds);
        log.debug("CoinGecko → fetchPrices({})", ids);
        try {
            @SuppressWarnings("unchecked")
            Map<String, Map<String, Object>> response = restClient.get()
                    .uri("/simple/price?ids={ids}&vs_currencies=usd" +
                         "&include_24hr_change=true&include_24hr_vol=true" +
                         "&include_last_updated_at=true", ids)
                    .retrieve()
                    .body(Map.class);

            if (response == null) throw new BusinessException.PriceFetchException(PROVIDER,
                    new RuntimeException("Réponse vide"));

            return assetIds.stream()
                    .filter(response::containsKey)
                    .map(id -> AssetPriceFactory.fromCoinGecko(id, response.get(id)))
                    .toList();

        } catch (BusinessException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new BusinessException.PriceFetchException(PROVIDER, ex);
        }
    }

    /** Fallback Resilience4j — déclenché si le rate limiter est saturé. */
    @SuppressWarnings("unused")
    public AssetPrice fetchPriceFallback(String assetId, Throwable t) {
        log.warn("CoinGecko rate-limit atteint pour {} : {}", assetId, t.getMessage());
        throw new BusinessException.RateLimitExceededException(PROVIDER);
    }
}
