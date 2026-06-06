package com.example.cryptoalert.notification.api;

import com.example.cryptoalert.notification.infrastructure.InMemoryAlertRepository;
import com.example.cryptoalert.notification.infrastructure.TelegramClient;
import com.example.cryptoalert.shared.exception.BusinessException;
import com.example.cryptoalert.shared.exception.ErrorCode;
import com.example.cryptoalert.tracker.api.PriceTrackerService;
import com.example.cryptoalert.tracker.domain.model.AssetPrice;
import com.example.cryptoalert.tracker.infrastructure.cache.RedisPriceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collection;
import java.util.List;

/**
 * Service applicatif public du module notification.
 *
 * Responsabilités :
 *  1. CRUD des alertes utilisateur.
 *  2. Polling planifié : vérifie toutes les alertes actives périodiquement.
 *  3. Déclenchement de la notification Telegram + cooldown anti-spam.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlertService {

    private final InMemoryAlertRepository alertRepository;
    private final PriceTrackerService     priceTrackerService;
    private final TelegramClient          telegramClient;
    private final RedisPriceRepository    redisPriceRepository;

    @Value("${app.alert.cooldown-minutes:60}")
    private long cooldownMinutes;

    // ── CRUD Alertes ──────────────────────────────────────────────────────────

    /**
     * Crée et enregistre une nouvelle alerte.
     */
    public AlertResponse createAlert(AlertRequest request) {
        Alert alert = Alert.builder()
                .assetId(request.getAssetId())
                .assetType(request.getAssetType())
                .thresholdPrice(request.getThresholdPrice())
                .direction(request.getDirection())
                .telegramChatId(request.getTelegramChatId())
                .active(true)
                .build();

        Alert saved = alertRepository.save(alert);
        log.info("Alerte créée : {} {} {} {}",
                 saved.getAlertId(), saved.getAssetId(),
                 saved.getDirection(), saved.getThresholdPrice());
        return saved.toResponse();
    }

    /**
     * Liste toutes les alertes enregistrées.
     */
    public List<AlertResponse> listAlerts() {
        return alertRepository.findAll().stream()
                .map(Alert::toResponse)
                .toList();
    }

    /**
     * Désactive (soft-delete) une alerte par son ID.
     */
    public void deactivateAlert(String alertId) {
        alertRepository.findById(alertId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.ALERT_NOT_FOUND, "Alerte introuvable : " + alertId));
        alertRepository.deactivate(alertId);
        log.info("Alerte désactivée : {}", alertId);
    }

    /**
     * Supprime définitivement une alerte.
     */
    public void deleteAlert(String alertId) {
        alertRepository.findById(alertId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.ALERT_NOT_FOUND, "Alerte introuvable : " + alertId));
        alertRepository.delete(alertId);
        log.info("Alerte supprimée : {}", alertId);
    }

    // ── Polling planifié ──────────────────────────────────────────────────────

    /**
     * Vérifie toutes les alertes actives à intervalle régulier.
     * Intervalle configurable : app.alert.polling-interval-ms (défaut : 60 000ms = 1 min).
     */
    @Scheduled(fixedDelayString = "${app.alert.polling-interval-ms:60000}")
    public void checkAllAlerts() {
        Collection<Alert> activeAlerts = alertRepository.findAll().stream()
                .filter(Alert::isActive)
                .toList();

        if (activeAlerts.isEmpty()) {
            log.debug("Polling : aucune alerte active");
            return;
        }

        log.info("Polling : vérification de {} alerte(s) active(s)", activeAlerts.size());

        activeAlerts.forEach(alert -> {
            try {
                checkAlert(alert);
            } catch (Exception ex) {
                log.warn("Erreur lors du check de l'alerte {} : {}", alert.getAlertId(), ex.getMessage());
            }
        });
    }

    // ── Logique de vérification individuelle ──────────────────────────────────

    private void checkAlert(Alert alert) {
        // 1. Vérifier le cooldown (anti-spam)
        if (redisPriceRepository.isCooldownActive(alert.getAlertId())) {
            log.debug("Cooldown actif pour l'alerte {}", alert.getAlertId());
            return;
        }

        // 2. Récupérer le prix courant (via cache ou API)
        AssetPrice currentPrice = priceTrackerService.getPrice(
                alert.getAssetId(), alert.getAssetType());

        // 3. Évaluer le déclenchement
        if (!alert.shouldTrigger(currentPrice.getPriceUsd())) {
            log.debug("Alerte {} non déclenchée : {} USD (seuil={})",
                      alert.getAlertId(), currentPrice.getPriceUsd(), alert.getThresholdPrice());
            return;
        }

        // 4. Envoyer la notification Telegram
        log.info("🔔 Alerte déclenchée ! {} {} {} {}",
                 alert.getAssetId(), currentPrice.getPriceUsd(),
                 alert.getDirection(), alert.getThresholdPrice());

        telegramClient.sendPriceAlert(
                alert.getTelegramChatId(),
                currentPrice,
                alert.getThresholdPrice(),
                alert.getDirection().name()
        );

        // 5. Poser le cooldown pour éviter le spam
        redisPriceRepository.setCooldown(
                alert.getAlertId(),
                Duration.ofMinutes(cooldownMinutes)
        );
    }
}
