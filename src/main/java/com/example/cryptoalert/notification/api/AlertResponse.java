package com.example.cryptoalert.notification.api;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

/** DTO de confirmation de création ou d'état d'une alerte. */
@Getter
@Builder
@Schema(description = "Réponse contenant les détails d'une alerte")
public class AlertResponse {
    @Schema(description = "Identifiant unique de l'alerte", example = "alert-12345")
    private final String        alertId;

    @Schema(description = "Identifiant de l'actif surveillé", example = "bitcoin")
    private final String        assetId;

    @Schema(description = "Seuil de prix en USD", example = "50000.00")
    private final BigDecimal    thresholdPrice;

    @Schema(description = "Direction de déclenchement", implementation = AlertDirection.class)
    private final AlertDirection direction;

    @Schema(description = "Indique si l'alerte est active", example = "true")
    private final boolean       active;

    @Schema(description = "Date de création de l'alerte", example = "2024-01-15T10:30:00Z")
    private final Instant       createdAt;
}
