package com.example.cryptoalert.notification.api;

import com.example.cryptoalert.tracker.domain.model.AssetType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * DTO de création d'une alerte de prix.
 */
@Data
@Schema(description = "Requête de création d'une alerte de prix")
public class AlertRequest {

    @NotBlank(message = "L'identifiant de l'actif est obligatoire")
    @Schema(description = "Identifiant de l'actif (ex: bitcoin, AAPL)", example = "bitcoin", requiredMode = Schema.RequiredMode.REQUIRED)
    private String assetId;

    @NotNull(message = "Le type d'actif est obligatoire")
    @Schema(description = "Type d'actif", requiredMode = Schema.RequiredMode.REQUIRED, implementation = AssetType.class)
    private AssetType assetType;

    @NotNull(message = "Le seuil de prix est obligatoire")
    @DecimalMin(value = "0.0", inclusive = false, message = "Le seuil doit être positif")
    @Schema(description = "Seuil de prix en USD", example = "50000.00", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal thresholdPrice;

    @NotNull(message = "La direction de l'alerte est obligatoire (ABOVE / BELOW)")
    @Schema(description = "Direction de l'alerte : ABOVE (au-dessus) ou BELOW (en dessous)", requiredMode = Schema.RequiredMode.REQUIRED, implementation = AlertDirection.class)
    private AlertDirection direction;

    @NotBlank(message = "Le chat ID Telegram est obligatoire")
    @Schema(description = "Chat ID Telegram du destinataire", example = "123456789", requiredMode = Schema.RequiredMode.REQUIRED)
    private String telegramChatId;
}
