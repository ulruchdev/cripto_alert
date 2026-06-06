package com.example.cryptoalert.tracker.domain.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Agrégat DDD représentant le prix courant d'un actif financier.
 * Immuable par conception (pas de setter) — on crée toujours via la Factory.
 */
@Getter
@Builder
@Schema(description = "Prix courant d'un actif financier (crypto ou action)")
public class AssetPrice {

    @Schema(description = "Identifiant métier (ex: bitcoin, AAPL)", example = "bitcoin")
    private final String     assetId;

    @Schema(description = "Symbole lisible (ex: BTC, AAPL)", example = "BTC")
    private final String     symbol;

    @Schema(description = "Nom complet (ex: Bitcoin, Apple Inc.)", example = "Bitcoin")
    private final String     name;

    @Schema(description = "Prix exprimé en USD", example = "45000.00")
    private final BigDecimal priceUsd;

    @Schema(description = "Variation sur 24h en pourcentage (peut être null)", example = "2.5")
    private final BigDecimal change24hPercent;

    @Schema(description = "Volume de trading sur 24h en USD (peut être null)", example = "25000000000")
    private final BigDecimal volume24h;

    @Schema(description = "Type de l'actif", implementation = AssetType.class)
    private final AssetType  assetType;

    @Schema(description = "Horodatage de la dernière mise à jour (source externe)", example = "2024-01-15T10:30:00Z")
    private final Instant    lastUpdated;

    /**
     * Vérifie si le prix dépasse (ou atteint) le seuil donné.
     * Utilisé par la logique d'alerte.
     */
    public boolean isPriceAbove(BigDecimal threshold) {
        return priceUsd.compareTo(threshold) >= 0;
    }

    /**
     * Vérifie si le prix est en dessous (ou atteint) le seuil donné.
     */
    public boolean isPriceBelow(BigDecimal threshold) {
        return priceUsd.compareTo(threshold) <= 0;
    }
}
