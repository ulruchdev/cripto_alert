package com.example.cryptoalert.tracker.api;

import com.example.cryptoalert.shared.exception.BusinessException;
import com.example.cryptoalert.shared.exception.ErrorCode;
import com.example.cryptoalert.tracker.domain.model.AssetPrice;
import com.example.cryptoalert.tracker.domain.model.AssetType;
import com.example.cryptoalert.tracker.domain.ports.AssetClient;
import com.example.cryptoalert.tracker.infrastructure.cache.RedisPriceRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service applicatif public du module tracker.
 * Orchestre : cache Redis → client externe → retour du prix.
 * C'est le seul point d'entrée exposé aux autres modules (Spring Modulith).
 */
@Slf4j
@Service
public class PriceTrackerService {

    private final List<AssetClient>    assetClients;
    private final RedisPriceRepository cacheRepo;

    public PriceTrackerService(List<AssetClient> assetClients,
                               RedisPriceRepository cacheRepo) {
        this.assetClients = assetClients;
        this.cacheRepo    = cacheRepo;
    }

    /**
     * Récupère le prix d'un actif.
     * Stratégie : Cache-Aside — lit Redis d'abord, puis l'API externe en cas de miss.
     *
     * @param assetId  identifiant (ex: "bitcoin", "AAPL")
     * @param assetType CRYPTO ou STOCK
     */
    public AssetPrice getPrice(String assetId, AssetType assetType) {
        // 1. Tentative cache
        return cacheRepo.findById(assetId).orElseGet(() -> {
            // 2. Appel API externe via le bon client
            AssetPrice fresh = resolveClient(assetType).fetchPrice(assetId);
            // 3. Mise en cache du résultat
            cacheRepo.save(fresh);
            return fresh;
        });
    }

    /**
     * Récupère plusieurs prix (batch).
     * Retourne les prix disponibles — les actifs en erreur sont loggués et ignorés.
     */
    public List<AssetPrice> getPrices(List<String> assetIds, AssetType assetType) {
        return assetIds.stream()
                .map(id -> {
                    try { return getPrice(id, assetType); }
                    catch (BusinessException ex) {
                        log.warn("Impossible de récupérer {} : {}", id, ex.getDetail());
                        return null;
                    }
                })
                .filter(p -> p != null)
                .toList();
    }

    /**
     * Force le rafraîchissement d'un prix (bypass cache).
     */
    public AssetPrice refreshPrice(String assetId, AssetType assetType) {
        cacheRepo.evict(assetId);
        return getPrice(assetId, assetType);
    }

    // ── Résolution du bon client ──────────────────────────────────────────────

    private AssetClient resolveClient(AssetType assetType) {
        return assetClients.stream()
                .filter(c -> c.supports(assetType))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.UNSUPPORTED_ASSET_TYPE,
                        "Aucun client disponible pour le type : " + assetType));
    }
}
