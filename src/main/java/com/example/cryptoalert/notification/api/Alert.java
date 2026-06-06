package com.example.cryptoalert.notification.api;

import com.example.cryptoalert.tracker.domain.model.AssetType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;
import lombok.With;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité domaine représentant une alerte de prix configurée par un utilisateur.
 */
@Getter
@Builder
@With
@Schema(description = "Alerte de prix configurée par un utilisateur")
public class Alert {

    @Builder.Default
    @Schema(description = "Identifiant unique généré automatiquement", example = "alert-abc123")
    private final String         alertId       = UUID.randomUUID().toString();

    @Schema(description = "Identifiant de l'actif surveillé", example = "bitcoin", requiredMode = Schema.RequiredMode.REQUIRED)
    private final String         assetId;

    @Schema(description = "Type d'actif surveillé", requiredMode = Schema.RequiredMode.REQUIRED, implementation = AssetType.class)
    private final AssetType      assetType;

    @Schema(description = "Seuil de prix en USD pour déclencher l'alerte", example = "50000.00", requiredMode = Schema.RequiredMode.REQUIRED)
    private final BigDecimal     thresholdPrice;

    @Schema(description = "Direction de déclenchement", requiredMode = Schema.RequiredMode.REQUIRED, implementation = AlertDirection.class)
    private final AlertDirection direction;

    @Schema(description = "Chat ID Telegram du destinataire", example = "123456789", requiredMode = Schema.RequiredMode.REQUIRED)
    private final String         telegramChatId;

    @Schema(description = "Indique si l'alerte est active", example = "true")
    private final boolean        active;

    @Builder.Default
    @Schema(description = "Date et heure de création de l'alerte", example = "2024-01-15T10:30:00Z")
    private final Instant        createdAt     = Instant.now();

    /** Vérifie si cette alerte doit se déclencher pour le prix donné. */
    public boolean shouldTrigger(BigDecimal currentPrice) {
        if (!active) return false;
        return switch (direction) {
            case ABOVE -> currentPrice.compareTo(thresholdPrice) >= 0;
            case BELOW -> currentPrice.compareTo(thresholdPrice) <= 0;
        };
    }

    public AlertResponse toResponse() {
        return AlertResponse.builder()
                .alertId(alertId)
                .assetId(assetId)
                .thresholdPrice(thresholdPrice)
                .direction(direction)
                .active(active)
                .createdAt(createdAt)
                .build();
    }
}
