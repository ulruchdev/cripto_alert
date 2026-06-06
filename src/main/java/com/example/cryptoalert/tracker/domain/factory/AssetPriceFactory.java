package com.example.cryptoalert.tracker.domain.factory;

import com.example.cryptoalert.tracker.domain.model.AssetPrice;
import com.example.cryptoalert.tracker.domain.model.AssetType;
import lombok.experimental.UtilityClass;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/**
 * Factory Method — centralise la construction des objets {@link AssetPrice}.
 * Aucune couche infrastructure ne crée d'AssetPrice avec un constructeur direct.
 *
 * Avantages :
 *  - Validation des invariants au moment de la construction.
 *  - Point unique à modifier si la structure du modèle évolue.
 */
@UtilityClass
public class AssetPriceFactory {

    /**
     * Construit un AssetPrice depuis la réponse brute de CoinGecko.
     *
     * @param assetId  identifiant CoinGecko (ex: "bitcoin")
     * @param rawData  Map JSON de la réponse /simple/price enrichie
     */
    public static AssetPrice fromCoinGecko(String assetId, Map<String, Object> rawData) {
        validateNotNull(rawData, "CoinGecko rawData");

        BigDecimal price    = parseBigDecimal(rawData.get("usd"));
        BigDecimal change   = parseBigDecimalOrNull(rawData.get("usd_24h_change"));
        BigDecimal volume   = parseBigDecimalOrNull(rawData.get("usd_24h_vol"));
        Instant    updated  = parseInstant(rawData.get("last_updated_at"));

        return AssetPrice.builder()
                .assetId(assetId)
                .symbol(assetId.toUpperCase())
                .name(assetId)
                .priceUsd(price)
                .change24hPercent(change)
                .volume24h(volume)
                .assetType(AssetType.CRYPTO)
                .lastUpdated(updated)
                .build();
    }

    /**
     * Construit un AssetPrice depuis la réponse brute d'Alpha Vantage (GLOBAL_QUOTE).
     *
     * @param symbol   ticker boursier (ex: "AAPL")
     * @param quote    Map du champ "Global Quote" de la réponse JSON
     */
    public static AssetPrice fromAlphaVantage(String symbol, Map<String, String> quote) {
        validateNotNull(quote, "AlphaVantage quote");

        BigDecimal price  = new BigDecimal(getRequired(quote, "05. price"));
        BigDecimal change = parseBigDecimalSafe(quote.get("10. change percent"));
        BigDecimal volume = parseBigDecimalSafe(quote.get("06. volume"));
        String     name   = quote.getOrDefault("01. symbol", symbol);

        return AssetPrice.builder()
                .assetId(symbol)
                .symbol(symbol)
                .name(name)
                .priceUsd(price)
                .change24hPercent(change)
                .volume24h(volume)
                .assetType(AssetType.STOCK)
                .lastUpdated(Instant.now())
                .build();
    }

    // ── Helpers privés ────────────────────────────────────────────────────────

    private static BigDecimal parseBigDecimal(Object value) {
        if (value == null) throw new IllegalArgumentException("Le prix USD ne peut pas être null");
        return new BigDecimal(value.toString());
    }

    private static BigDecimal parseBigDecimalOrNull(Object value) {
        if (value == null) return null;
        try { return new BigDecimal(value.toString()); } catch (Exception e) { return null; }
    }

    private static BigDecimal parseBigDecimalSafe(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            // Alpha Vantage renvoie parfois "1.23%" avec le signe %
            return new BigDecimal(value.replace("%", "").trim());
        } catch (Exception e) { return null; }
    }

    private static Instant parseInstant(Object epoch) {
        if (epoch == null) return Instant.now();
        try { return Instant.ofEpochSecond(Long.parseLong(epoch.toString())); }
        catch (Exception e) { return Instant.now(); }
    }

    private static void validateNotNull(Object obj, String context) {
        if (obj == null)
            throw new IllegalArgumentException("Données brutes nulles pour : " + context);
    }

    private static String getRequired(Map<String, String> map, String key) {
        String v = map.get(key);
        if (v == null || v.isBlank())
            throw new IllegalArgumentException("Champ requis absent : " + key);
        return v;
    }
}
