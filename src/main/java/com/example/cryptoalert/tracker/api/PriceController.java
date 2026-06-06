package com.example.cryptoalert.tracker.api;

import com.example.cryptoalert.tracker.domain.model.AssetPrice;
import com.example.cryptoalert.tracker.domain.model.AssetType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller — expose les endpoints de consultation de prix.
 *
 * GET /api/v1/prices/{assetType}/{assetId}         → prix unitaire
 * GET /api/v1/prices/{assetType}?ids=a,b,c         → prix en batch
 * POST /api/v1/prices/{assetType}/{assetId}/refresh → force le refresh
 */
@RestController
@RequestMapping("/api/v1/prices")
@RequiredArgsConstructor
@Validated
@Tag(name = "Tracker", description = "API de consultation et de rafraîchissement des prix d'actifs")
public class PriceController {

    private final PriceTrackerService priceTrackerService;

    @Operation(
            summary = "Récupérer le prix d'un actif",
            description = "Retourne le prix courant d'un actif (crypto ou action). " +
                    "Stratégie Cache-Aside : lit Redis d'abord, puis l'API externe en cas de miss.",
            parameters = {
                    @Parameter(name = "assetType", in = ParameterIn.PATH, required = true,
                            description = "Type d'actif : CRYPTO ou STOCK", schema = @Schema(implementation = AssetType.class)),
                    @Parameter(name = "assetId", in = ParameterIn.PATH, required = true,
                            description = "Identifiant de l'actif (ex: bitcoin, AAPL)", schema = @Schema(type = "string"))
            },
            responses = {
                    @ApiResponse(responseCode = "200", description = "Prix trouvé",
                            content = @Content(schema = @Schema(implementation = AssetPrice.class))),
                    @ApiResponse(responseCode = "400", description = "Paramètre invalide"),
                    @ApiResponse(responseCode = "404", description = "Actif non trouvé"),
                    @ApiResponse(responseCode = "502", description = "Erreur de l'API externe")
            }
    )
    @GetMapping("/{assetType}/{assetId}")
    public ResponseEntity<AssetPrice> getPrice(
            @PathVariable AssetType assetType,
            @PathVariable @NotBlank String assetId) {
        return ResponseEntity.ok(priceTrackerService.getPrice(assetId, assetType));
    }

    @Operation(
            summary = "Récupérer plusieurs prix en batch",
            description = "Retourne les prix d'une liste d'actifs. " +
                    "Les actifs en erreur sont ignorés et loggués.",
            parameters = {
                    @Parameter(name = "assetType", in = ParameterIn.PATH, required = true,
                            description = "Type d'actif : CRYPTO ou STOCK", schema = @Schema(implementation = AssetType.class)),
                    @Parameter(name = "ids", in = ParameterIn.QUERY, required = true,
                            description = "Liste des identifiants d'actifs (ex: bitcoin,ethereum,AAPL)",
                            array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @Schema(type = "string")))
            },
            responses = {
                    @ApiResponse(responseCode = "200", description = "Liste des prix",
                            content = @Content(schema = @Schema(implementation = AssetPrice.class))),
                    @ApiResponse(responseCode = "400", description = "Paramètre invalide")
            }
    )
    @GetMapping("/{assetType}")
    public ResponseEntity<List<AssetPrice>> getPrices(
            @PathVariable AssetType assetType,
            @RequestParam List<String> ids) {
        return ResponseEntity.ok(priceTrackerService.getPrices(ids, assetType));
    }

    @Operation(
            summary = "Forcer le rafraîchissement d'un prix",
            description = "Invalide le cache Redis et récupère un prix frais depuis l'API externe.",
            parameters = {
                    @Parameter(name = "assetType", in = ParameterIn.PATH, required = true,
                            description = "Type d'actif : CRYPTO ou STOCK", schema = @Schema(implementation = AssetType.class)),
                    @Parameter(name = "assetId", in = ParameterIn.PATH, required = true,
                            description = "Identifiant de l'actif (ex: bitcoin, AAPL)", schema = @Schema(type = "string"))
            },
            responses = {
                    @ApiResponse(responseCode = "200", description = "Prix rafraîchi",
                            content = @Content(schema = @Schema(implementation = AssetPrice.class))),
                    @ApiResponse(responseCode = "400", description = "Paramètre invalide"),
                    @ApiResponse(responseCode = "502", description = "Erreur de l'API externe")
            }
    )
    @PostMapping("/{assetType}/{assetId}/refresh")
    public ResponseEntity<AssetPrice> refreshPrice(
            @PathVariable AssetType assetType,
            @PathVariable @NotBlank String assetId) {
        return ResponseEntity.ok(priceTrackerService.refreshPrice(assetId, assetType));
    }
}
