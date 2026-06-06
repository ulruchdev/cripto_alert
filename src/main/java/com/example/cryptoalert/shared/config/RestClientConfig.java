package com.example.cryptoalert.shared.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Fabrique les beans {@link RestClient} nommés utilisés par l'infrastructure.
 * Chaque client est pré-configuré avec sa base URL et ses en-têtes par défaut.
 */
@Configuration
public class RestClientConfig {

    // ── CoinGecko ─────────────────────────────────────────────────────────────

    @Value("${app.coingecko.base-url:https://api.coingecko.com/api/v3}")
    private String coinGeckoBaseUrl;

    @Value("${app.coingecko.api-key:}")
    private String coinGeckoApiKey;

    @Bean("coinGeckoRestClient")
    public RestClient coinGeckoRestClient() {
        return RestClient.builder()
                .baseUrl(coinGeckoBaseUrl)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("x-cg-demo-api-key", coinGeckoApiKey)
                .requestInterceptor((request, body, execution) -> {
                    // Intercepteur de logging léger (URL + méthode)
                    org.slf4j.LoggerFactory.getLogger(RestClientConfig.class)
                            .debug("→ CoinGecko {} {}", request.getMethod(), request.getURI());
                    return execution.execute(request, body);
                })
                .build();
    }

    // ── Alpha Vantage ─────────────────────────────────────────────────────────

    @Value("${app.alphavantage.base-url:https://www.alphavantage.co}")
    private String alphaVantageBaseUrl;

    @Bean("alphaVantageRestClient")
    public RestClient alphaVantageRestClient() {
        return RestClient.builder()
                .baseUrl(alphaVantageBaseUrl)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    // ── Telegram ──────────────────────────────────────────────────────────────

    @Value("${app.telegram.base-url:https://api.telegram.org}")
    private String telegramBaseUrl;

    @Bean("telegramRestClient")
    public RestClient telegramRestClient() {
        return RestClient.builder()
                .baseUrl(telegramBaseUrl)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }
}
