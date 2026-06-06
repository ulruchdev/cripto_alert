package com.example.cryptoalert.shared.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * Catalogue centralisé de tous les codes d'erreur métier.
 * Chaque code porte son statut HTTP et un message lisible.
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // ── Tracker ──────────────────────────────────────────────────────────────
    ASSET_NOT_FOUND("TRACKER-001", "L'actif demandé est introuvable.", HttpStatus.NOT_FOUND),
    PRICE_FETCH_FAILED("TRACKER-002", "Impossible de récupérer le prix depuis l'API externe.", HttpStatus.BAD_GATEWAY),
    UNSUPPORTED_ASSET_TYPE("TRACKER-003", "Type d'actif non supporté.", HttpStatus.BAD_REQUEST),
    CACHE_WRITE_FAILED("TRACKER-004", "Échec de l'écriture du prix en cache Redis.", HttpStatus.INTERNAL_SERVER_ERROR),

    // ── Notification ──────────────────────────────────────────────────────────
    TELEGRAM_SEND_FAILED("NOTIF-001", "L'envoi de la notification Telegram a échoué.", HttpStatus.BAD_GATEWAY),
    ALERT_ALREADY_EXISTS("NOTIF-002", "Une alerte est déjà active pour cet actif et ce seuil.", HttpStatus.CONFLICT),
    ALERT_NOT_FOUND("NOTIF-003", "L'alerte demandée est introuvable.", HttpStatus.NOT_FOUND),
    ALERT_COOLDOWN_ACTIVE("NOTIF-004", "Une alerte a déjà été envoyée récemment pour cet actif (cooldown actif).", HttpStatus.TOO_MANY_REQUESTS),

    // ── Validation & Technique ────────────────────────────────────────────────
    VALIDATION_FAILED("GLOBAL-001", "Les données envoyées sont invalides.", HttpStatus.BAD_REQUEST),
    RATE_LIMIT_EXCEEDED("GLOBAL-002", "Trop de requêtes. Veuillez patienter.", HttpStatus.TOO_MANY_REQUESTS),
    INTERNAL_ERROR("GLOBAL-003", "Une erreur interne inattendue s'est produite.", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String code;
    private final String defaultMessage;
    private final HttpStatus httpStatus;
}
