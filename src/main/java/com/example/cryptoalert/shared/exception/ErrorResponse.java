package com.example.cryptoalert.shared.exception;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Corps JSON uniforme retourné sur TOUTES les erreurs HTTP.
 *
 * Exemple de réponse :
 * <pre>
 * {
 *   "timestamp": "2024-10-15T14:23:01",
 *   "status": 404,
 *   "code": "TRACKER-001",
 *   "message": "Actif introuvable : xyz",
 *   "path": "/api/v1/prices/xyz",
 *   "validationErrors": null
 * }
 * </pre>
 */
@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private final LocalDateTime timestamp;

    private final int    status;
    private final String code;
    private final String message;
    private final String path;

    /** Présent uniquement sur les erreurs de validation (400). */
    private final List<FieldError> validationErrors;

    // ── Factory methods ───────────────────────────────────────────────────────

    public static ErrorResponse of(BusinessException ex, String path) {
        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(ex.getErrorCode().getHttpStatus().value())
                .code(ex.getErrorCode().getCode())
                .message(ex.getDetail())
                .path(path)
                .build();
    }

    public static ErrorResponse of(ErrorCode code, String message, String path,
                                   List<FieldError> fieldErrors) {
        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(code.getHttpStatus().value())
                .code(code.getCode())
                .message(message)
                .path(path)
                .validationErrors(fieldErrors)
                .build();
    }

    // ── Sous-objet pour les erreurs de champ ──────────────────────────────────

    @Getter
    @Builder
    public static class FieldError {
        private final String field;
        private final String rejectedValue;
        private final String message;
    }
}
