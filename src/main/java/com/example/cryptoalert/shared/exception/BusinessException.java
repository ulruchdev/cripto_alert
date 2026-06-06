package com.example.cryptoalert.shared.exception;

import lombok.Getter;

/**
 * Exception métier racine du projet.
 * Toutes les erreurs fonctionnelles héritent de cette classe.
 * Elle porte un {@link ErrorCode} qui détermine le statut HTTP retourné.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final String detail;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getDefaultMessage());
        this.errorCode  = errorCode;
        this.detail     = errorCode.getDefaultMessage();
    }

    public BusinessException(ErrorCode errorCode, String detail) {
        super(detail);
        this.errorCode = errorCode;
        this.detail    = detail;
    }

    public BusinessException(ErrorCode errorCode, String detail, Throwable cause) {
        super(detail, cause);
        this.errorCode = errorCode;
        this.detail    = detail;
    }

    // ── Sous-classes sémantiques ──────────────────────────────────────────────

    public static final class AssetNotFoundException extends BusinessException {
        public AssetNotFoundException(String assetId) {
            super(ErrorCode.ASSET_NOT_FOUND, "Actif introuvable : " + assetId);
        }
    }

    public static final class PriceFetchException extends BusinessException {
        public PriceFetchException(String provider, Throwable cause) {
            super(ErrorCode.PRICE_FETCH_FAILED,
                  "Échec de la récupération du prix chez " + provider, cause);
        }
    }

    public static final class TelegramSendException extends BusinessException {
        public TelegramSendException(Throwable cause) {
            super(ErrorCode.TELEGRAM_SEND_FAILED,
                  "Échec envoi Telegram : " + cause.getMessage(), cause);
        }
    }

    public static final class AlertCooldownException extends BusinessException {
        public AlertCooldownException(String assetId) {
            super(ErrorCode.ALERT_COOLDOWN_ACTIVE,
                  "Cooldown actif pour l'actif : " + assetId);
        }
    }

    public static final class RateLimitExceededException extends BusinessException {
        public RateLimitExceededException(String clientId) {
            super(ErrorCode.RATE_LIMIT_EXCEEDED,
                  "Rate limit dépassé pour le client : " + clientId);
        }
    }
}
