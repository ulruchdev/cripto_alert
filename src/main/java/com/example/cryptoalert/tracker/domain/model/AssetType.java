package com.example.cryptoalert.tracker.domain.model;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Discriminant du type d'actif financier.
 * CRYPTO  → interroge CoinGecko
 * STOCK   → interroge Alpha Vantage
 */
@Schema(description = "Type d'actif financier")
public enum AssetType {

    @Schema(description = "Cryptomonnaie (interrogée via CoinGecko)")
    CRYPTO,

    @Schema(description = "Action boursière (interrogée via Alpha Vantage)")
    STOCK
}
