package com.example.cryptoalert.tracker.infrastructure.client;

import com.example.cryptoalert.shared.exception.BusinessException;
import com.example.cryptoalert.tracker.domain.factory.AssetPriceFactory;
import com.example.cryptoalert.tracker.domain.model.AssetPrice;
import com.example.cryptoalert.tracker.domain.model.AssetType;
import com.example.cryptoalert.tracker.domain.ports.AssetClient;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/**
 * Adaptateur infrastructure vers l'API Alpha Vantage (actions boursières).
 * Endpoint : GLOBAL_QUOTE — prix quasi-temps réel d'une action.
 */
@Slf4j
@Component
public class AlphaVantageRestClient implements AssetClient {

    private static final String PROVIDER = "AlphaVantage";

    private final RestClient restClient;

    @Value("${app.alphavantage.api-key}")
    private String apiKey;

    public AlphaVantageRestClient(@Qualifier("alphaVantageRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public boolean supports(AssetType assetType) {
        return AssetType.STOCK == assetType;
    }

    /**
     * GET /query?function=GLOBAL_QUOTE&symbol={symbol}&apikey={key}
     */
    @Override
    @RateLimiter(name = "alphaVantage", fallbackMethod = "fetchPriceFallback")
    public AssetPrice fetchPrice(String symbol) {
        log.debug("AlphaVantage → fetchPrice({})", symbol);
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.get()
                    .uri("/query?function=GLOBAL_QUOTE&symbol={symbol}&apikey={key}",
                         symbol, apiKey)
                    .retrieve()
                    .body(Map.class);

            if (response == null || !response.containsKey("Global Quote")) {
                throw new BusinessException.AssetNotFoundException(symbol);
            }

            @SuppressWarnings("unchecked")
            Map<String, String> quote = (Map<String, String>) response.get("Global Quote");

            if (quote.isEmpty()) {
                throw new BusinessException.AssetNotFoundException(symbol);
            }

            AssetPrice price = AssetPriceFactory.fromAlphaVantage(symbol, quote);
            log.info("AlphaVantage ✓ {} → {} USD", symbol, price.getPriceUsd());
            return price;

        } catch (BusinessException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new BusinessException.PriceFetchException(PROVIDER, ex);
        }
    }

    @SuppressWarnings("unused")
    public AssetPrice fetchPriceFallback(String symbol, Throwable t) {
        log.warn("AlphaVantage rate-limit atteint pour {} : {}", symbol, t.getMessage());
        throw new BusinessException.RateLimitExceededException(PROVIDER);
    }
}
