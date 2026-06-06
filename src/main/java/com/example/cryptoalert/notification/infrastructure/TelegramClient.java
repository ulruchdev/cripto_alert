package com.example.cryptoalert.notification.infrastructure;

import com.example.cryptoalert.shared.exception.BusinessException;
import com.example.cryptoalert.tracker.domain.model.AssetPrice;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Client Telegram — envoie des messages via l'API Bot Telegram (POST sendMessage).
 * Endpoint : POST https://api.telegram.org/bot{token}/sendMessage
 */
@Slf4j
@Component
public class TelegramClient {

    private final RestClient restClient;

    @Value("${app.telegram.bot-token}")
    private String botToken;

    public TelegramClient(@Qualifier("telegramRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    /**
     * Envoie un message texte Markdown à un chat Telegram.
     *
     * @param chatId  identifiant du canal ou de l'utilisateur
     * @param message texte au format Markdown
     */
    public void sendMessage(String chatId, String message) {
        String url = "/bot" + botToken + "/sendMessage";
        Map<String, Object> payload = Map.of(
                "chat_id",    chatId,
                "text",       message,
                "parse_mode", "Markdown"
        );
        try {
            restClient.post()
                    .uri(url)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Telegram ✓ message envoyé au chat {}", chatId);
        } catch (RestClientException ex) {
            log.error("Telegram ✗ échec envoi au chat {} : {}", chatId, ex.getMessage());
            throw new BusinessException.TelegramSendException(ex);
        }
    }

    /**
     * Envoie une notification d'alerte formatée.
     *
     * @param chatId     destinataire
     * @param assetPrice prix ayant déclenché l'alerte
     * @param threshold  seuil configuré
     * @param direction  ABOVE ou BELOW
     */
    public void sendPriceAlert(String chatId, AssetPrice assetPrice,
                               BigDecimal threshold, String direction) {
        String emoji   = "ABOVE".equals(direction) ? "🚀" : "📉";
        String dirText = "ABOVE".equals(direction) ? "dépassé" : "passé sous";

        String message = String.format("""
                %s *Alerte Prix — %s*
                
                💰 Prix actuel : *%s USD*
                🎯 Seuil %s : *%s USD*
                📊 Variation 24h : %s%%
                
                _Alerte envoyée automatiquement par Crypto Alert Service_
                """,
                emoji,
                assetPrice.getSymbol(),
                assetPrice.getPriceUsd().toPlainString(),
                dirText,
                threshold.toPlainString(),
                assetPrice.getChange24hPercent() != null
                    ? assetPrice.getChange24hPercent().toPlainString() : "N/A"
        );

        sendMessage(chatId, message);
    }
}
