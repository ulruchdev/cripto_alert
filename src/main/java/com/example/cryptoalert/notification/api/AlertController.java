package com.example.cryptoalert.notification.api;

import com.example.cryptoalert.tracker.domain.model.AssetType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller — expose les endpoints de gestion des alertes de prix.
 *
 * POST   /api/v1/alerts               → créer une alerte
 * GET    /api/v1/alerts               → lister toutes les alertes
 * DELETE /api/v1/alerts/{id}/deactivate → désactiver une alerte
 * DELETE /api/v1/alerts/{id}           → supprimer une alerte
 */
@RestController
@RequestMapping("/api/v1/alerts")
@RequiredArgsConstructor
@Tag(name = "Notification", description = "API de gestion des alertes de prix et notifications Telegram")
public class AlertController {

    private final AlertService alertService;

    @Operation(
            summary = "Créer une alerte de prix",
            description = "Enregistre une nouvelle alerte. Le système vérifiera périodiquement le prix " +
                    "et enverra une notification Telegram lorsque le seuil sera atteint.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Données de l'alerte à créer",
                    required = true,
                    content = @Content(schema = @Schema(implementation = AlertRequest.class))
            ),
            responses = {
                    @ApiResponse(responseCode = "201", description = "Alerte créée avec succès",
                            content = @Content(schema = @Schema(implementation = AlertResponse.class))),
                    @ApiResponse(responseCode = "400", description = "Données invalides"),
                    @ApiResponse(responseCode = "500", description = "Erreur serveur")
            }
    )
    @PostMapping
    public ResponseEntity<AlertResponse> createAlert(@Valid @RequestBody AlertRequest request) {
        AlertResponse response = alertService.createAlert(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Lister toutes les alertes",
            description = "Retourne la liste complète des alertes enregistrées (actives et inactives).",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Liste des alertes",
                            content = @Content(schema = @Schema(implementation = AlertResponse.class)))
            }
    )
    @GetMapping
    public ResponseEntity<List<AlertResponse>> listAlerts() {
        return ResponseEntity.ok(alertService.listAlerts());
    }

    @Operation(
            summary = "Désactiver une alerte",
            description = "Désactive (soft-delete) une alerte. L'alerte ne sera plus vérifiée par le polling.",
            parameters = {
                    @Parameter(name = "alertId", in = ParameterIn.PATH, required = true,
                            description = "Identifiant unique de l'alerte", schema = @Schema(type = "string"))
            },
            responses = {
                    @ApiResponse(responseCode = "204", description = "Alerte désactivée"),
                    @ApiResponse(responseCode = "404", description = "Alerte introuvable")
            }
    )
    @DeleteMapping("/{alertId}/deactivate")
    public ResponseEntity<Void> deactivateAlert(@PathVariable String alertId) {
        alertService.deactivateAlert(alertId);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Supprimer définitivement une alerte",
            description = "Supprime une alerte de la base de données.",
            parameters = {
                    @Parameter(name = "alertId", in = ParameterIn.PATH, required = true,
                            description = "Identifiant unique de l'alerte", schema = @Schema(type = "string"))
            },
            responses = {
                    @ApiResponse(responseCode = "204", description = "Alerte supprimée"),
                    @ApiResponse(responseCode = "404", description = "Alerte introuvable")
            }
    )
    @DeleteMapping("/{alertId}")
    public ResponseEntity<Void> deleteAlert(@PathVariable String alertId) {
        alertService.deleteAlert(alertId);
        return ResponseEntity.noContent().build();
    }
}
