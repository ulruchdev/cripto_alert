package com.example.cryptoalert.notification;

import com.example.cryptoalert.notification.api.*;
import com.example.cryptoalert.notification.infrastructure.InMemoryAlertRepository;
import com.example.cryptoalert.notification.infrastructure.TelegramClient;
import com.example.cryptoalert.tracker.api.PriceTrackerService;
import com.example.cryptoalert.tracker.domain.model.AssetPrice;
import com.example.cryptoalert.tracker.domain.model.AssetType;
import com.example.cryptoalert.tracker.infrastructure.cache.RedisPriceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AlertService — Tests unitaires")
class AlertServiceTest {

    @Mock private PriceTrackerService  priceTrackerService;
    @Mock private TelegramClient       telegramClient;
    @Mock private RedisPriceRepository redisPriceRepository;

    private AlertService           alertService;
    private InMemoryAlertRepository alertRepository;

    @BeforeEach
    void setUp() {
        alertRepository = new InMemoryAlertRepository();
        alertService = new AlertService(alertRepository, priceTrackerService,
                                        telegramClient, redisPriceRepository);
    }

    @Test
    @DisplayName("createAlert doit persister et retourner une AlertResponse")
    void shouldCreateAlert() {
        AlertRequest req = buildRequest("bitcoin", AssetType.CRYPTO,
                                        new BigDecimal("70000"), AlertDirection.ABOVE);
        AlertResponse resp = alertService.createAlert(req);

        assertThat(resp.getAlertId()).isNotBlank();
        assertThat(resp.isActive()).isTrue();
        assertThat(alertRepository.countActive()).isEqualTo(1);
    }

    @Test
    @DisplayName("checkAllAlerts doit envoyer Telegram si le prix dépasse le seuil")
    void shouldTriggerAlertWhenPriceAboveThreshold() {
        AlertRequest req = buildRequest("bitcoin", AssetType.CRYPTO,
                                        new BigDecimal("60000"), AlertDirection.ABOVE);
        alertService.createAlert(req);

        AssetPrice price = AssetPrice.builder()
                .assetId("bitcoin").symbol("BTC").name("Bitcoin")
                .priceUsd(new BigDecimal("65000"))
                .assetType(AssetType.CRYPTO).lastUpdated(Instant.now()).build();

        when(redisPriceRepository.isCooldownActive(anyString())).thenReturn(false);
        when(priceTrackerService.getPrice("bitcoin", AssetType.CRYPTO)).thenReturn(price);

        alertService.checkAllAlerts();

        verify(telegramClient).sendPriceAlert(eq("chat123"), eq(price),
                                              eq(new BigDecimal("60000")), eq("ABOVE"));
        verify(redisPriceRepository).setCooldown(anyString(), any());
    }

    @Test
    @DisplayName("checkAllAlerts NE doit PAS envoyer si cooldown actif")
    void shouldNotTriggerWhenCooldownActive() {
        AlertRequest req = buildRequest("bitcoin", AssetType.CRYPTO,
                                        new BigDecimal("60000"), AlertDirection.ABOVE);
        alertService.createAlert(req);

        when(redisPriceRepository.isCooldownActive(anyString())).thenReturn(true);

        alertService.checkAllAlerts();

        verifyNoInteractions(telegramClient);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private AlertRequest buildRequest(String assetId, AssetType type,
                                       BigDecimal threshold, AlertDirection dir) {
        AlertRequest req = new AlertRequest();
        req.setAssetId(assetId);
        req.setAssetType(type);
        req.setThresholdPrice(threshold);
        req.setDirection(dir);
        req.setTelegramChatId("chat123");
        return req;
    }
}
