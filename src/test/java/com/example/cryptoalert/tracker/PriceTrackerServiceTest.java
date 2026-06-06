package com.example.cryptoalert.tracker;

import com.example.cryptoalert.shared.exception.BusinessException;
import com.example.cryptoalert.tracker.api.PriceTrackerService;
import com.example.cryptoalert.tracker.domain.model.AssetPrice;
import com.example.cryptoalert.tracker.domain.model.AssetType;
import com.example.cryptoalert.tracker.domain.ports.AssetClient;
import com.example.cryptoalert.tracker.infrastructure.cache.RedisPriceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PriceTrackerService — Tests unitaires")
class PriceTrackerServiceTest {

    @Mock private AssetClient        cryptoClient;
    @Mock private RedisPriceRepository cacheRepo;

    private PriceTrackerService service;

    private AssetPrice bitcoinPrice;

    @BeforeEach
    void setUp() {
        when(cryptoClient.supports(AssetType.CRYPTO)).thenReturn(true);
        service = new PriceTrackerService(List.of(cryptoClient), cacheRepo);

        bitcoinPrice = AssetPrice.builder()
                .assetId("bitcoin").symbol("BTC").name("Bitcoin")
                .priceUsd(new BigDecimal("65000.00"))
                .assetType(AssetType.CRYPTO)
                .lastUpdated(Instant.now())
                .build();
    }

    @Test
    @DisplayName("Doit retourner le prix depuis le cache si disponible (Cache HIT)")
    void shouldReturnCachedPrice() {
        when(cacheRepo.findById("bitcoin")).thenReturn(Optional.of(bitcoinPrice));

        AssetPrice result = service.getPrice("bitcoin", AssetType.CRYPTO);

        assertThat(result.getPriceUsd()).isEqualByComparingTo("65000.00");
        verify(cryptoClient, never()).fetchPrice(anyString());
    }

    @Test
    @DisplayName("Doit appeler l'API et mettre en cache si Cache MISS")
    void shouldFetchAndCacheOnMiss() {
        when(cacheRepo.findById("bitcoin")).thenReturn(Optional.empty());
        when(cryptoClient.fetchPrice("bitcoin")).thenReturn(bitcoinPrice);

        AssetPrice result = service.getPrice("bitcoin", AssetType.CRYPTO);

        assertThat(result.getSymbol()).isEqualTo("BTC");
        verify(cryptoClient).fetchPrice("bitcoin");
        verify(cacheRepo).save(bitcoinPrice);
    }

    @Test
    @DisplayName("Doit lancer AssetNotFoundException si l'actif est inconnu")
    void shouldThrowOnUnknownAsset() {
        when(cacheRepo.findById("unknown")).thenReturn(Optional.empty());
        when(cryptoClient.fetchPrice("unknown"))
                .thenThrow(new BusinessException.AssetNotFoundException("unknown"));

        assertThatThrownBy(() -> service.getPrice("unknown", AssetType.CRYPTO))
                .isInstanceOf(BusinessException.AssetNotFoundException.class);
    }

    @Test
    @DisplayName("refreshPrice doit invalider le cache avant l'appel API")
    void shouldEvictCacheOnRefresh() {
        when(cacheRepo.findById("bitcoin")).thenReturn(Optional.empty());
        when(cryptoClient.fetchPrice("bitcoin")).thenReturn(bitcoinPrice);

        service.refreshPrice("bitcoin", AssetType.CRYPTO);

        verify(cacheRepo).evict("bitcoin");
        verify(cryptoClient).fetchPrice("bitcoin");
    }
}
