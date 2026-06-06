package com.example.cryptoalert.tracker.domain.ports;

import com.example.cryptoalert.tracker.domain.model.AssetPrice;
import com.example.cryptoalert.tracker.domain.model.AssetType;

import java.util.List;

/**
 * Port secondaire (SPI) — interface que le domaine impose à l'infrastructure.
 * Le domaine ne connaît jamais CoinGecko ni Alpha Vantage directement.
 * Chaque implémentation concrète vit dans tracker/infrastructure/client/.
 */
public interface AssetClient {

    /**
     * Indique si ce client sait gérer le type d'actif donné.
     */
    boolean supports(AssetType assetType);

    /**
     * Récupère le prix courant d'un actif par son identifiant.
     *
     * @param assetId identifiant métier (ex: "bitcoin", "AAPL")
     * @return l'objet {@link AssetPrice} hydraté
     * @throws com.example.cryptoalert.shared.exception.BusinessException.PriceFetchException
     *         si l'API externe est injoignable ou renvoie une erreur
     */
    AssetPrice fetchPrice(String assetId);

    /**
     * Récupère les prix de plusieurs actifs en une seule requête (batch).
     * Implémentation par défaut : appels séquentiels (override si l'API le supporte).
     */
    default List<AssetPrice> fetchPrices(List<String> assetIds) {
        return assetIds.stream().map(this::fetchPrice).toList();
    }
}
