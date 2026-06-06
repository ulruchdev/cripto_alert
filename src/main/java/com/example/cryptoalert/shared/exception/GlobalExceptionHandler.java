package com.example.cryptoalert.shared.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

/**
 * Intercepteur global : capture toutes les exceptions et les transforme
 * en {@link ErrorResponse} JSON uniforme. Aucune stacktrace ne fuit vers le client.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ── Erreurs métier ────────────────────────────────────────────────────────

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException ex,
                                                         HttpServletRequest req) {
        log.warn("[{}] BusinessException → code={} message={}",
                 req.getRequestURI(), ex.getErrorCode().getCode(), ex.getDetail());
        return ResponseEntity
                .status(ex.getErrorCode().getHttpStatus())
                .body(ErrorResponse.of(ex, req.getRequestURI()));
    }

    // ── Validation @Valid ─────────────────────────────────────────────────────

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex,
                                                           HttpServletRequest req) {
        List<ErrorResponse.FieldError> fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(fe -> ErrorResponse.FieldError.builder()
                        .field(fe.getField())
                        .rejectedValue(fe.getRejectedValue() != null
                                       ? fe.getRejectedValue().toString() : "null")
                        .message(fe.getDefaultMessage())
                        .build())
                .toList();

        log.warn("[{}] Validation failed : {} champ(s) invalide(s)", req.getRequestURI(),
                 fieldErrors.size());

        ErrorResponse body = ErrorResponse.of(
                ErrorCode.VALIDATION_FAILED,
                "Données de la requête invalides",
                req.getRequestURI(),
                fieldErrors);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    // ── Validation @Validated (paramètres de méthode) ─────────────────────────

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex,
                                                                    HttpServletRequest req) {
        List<ErrorResponse.FieldError> fieldErrors = ex.getConstraintViolations()
                .stream()
                .map(cv -> ErrorResponse.FieldError.builder()
                        .field(cv.getPropertyPath().toString())
                        .rejectedValue(cv.getInvalidValue() != null
                                       ? cv.getInvalidValue().toString() : "null")
                        .message(cv.getMessage())
                        .build())
                .toList();

        log.warn("[{}] ConstraintViolation : {}", req.getRequestURI(), ex.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of(ErrorCode.VALIDATION_FAILED,
                        "Contrainte de validation violée",
                        req.getRequestURI(), fieldErrors));
    }

    // ── Mauvais type de paramètre URL ─────────────────────────────────────────

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                             HttpServletRequest req) {
        String msg = String.format("Le paramètre '%s' doit être de type %s",
                ex.getName(),
                ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "inconnu");

        log.warn("[{}] TypeMismatch : {}", req.getRequestURI(), msg);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of(ErrorCode.VALIDATION_FAILED, msg,
                        req.getRequestURI(), null));
    }

    // ── Fallback : toutes les autres exceptions ───────────────────────────────

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex,
                                                        HttpServletRequest req) {
        log.error("[{}] Exception non gérée : {}", req.getRequestURI(), ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(ErrorCode.INTERNAL_ERROR,
                        "Une erreur inattendue s'est produite",
                        req.getRequestURI(), null));
    }
}
