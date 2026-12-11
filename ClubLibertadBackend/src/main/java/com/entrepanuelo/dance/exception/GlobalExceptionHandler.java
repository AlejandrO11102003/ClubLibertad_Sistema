package com.entrepanuelo.dance.exception;


import com.entrepanuelo.dance.dto.ApiResponse;
import com.entrepanuelo.dance.config.DiagnosticLogUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataAccessException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    private static final Pattern DB_CONSTRAINT =
            Pattern.compile("(?i)constraint \\\"([^\\\"]+)\\\"");
    private static final Pattern DB_POSITION =
            Pattern.compile("(?i)position:\\s*(\\d+)");

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException ex) {
        log.warn("BUSINESS_ERROR requestId={} message={}",
                MDC.get("requestId"), DiagnosticLogUtils.sanitize(ex.getMessage()));
        return ResponseEntity
                .badRequest()
                .body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(ResourceNotFoundException ex) {
        log.warn("RESOURCE_NOT_FOUND requestId={} message={}",
                MDC.get("requestId"), DiagnosticLogUtils.sanitize(ex.getMessage()));
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResource(NoResourceFoundException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("Recurso no encontrado"));
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiResponse<Void>> handleForbidden(ForbiddenException ex) {
        log.warn("FORBIDDEN requestId={} message={}",
                MDC.get("requestId"), DiagnosticLogUtils.sanitize(ex.getMessage()));
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidation(
            MethodArgumentNotValidException ex) {

        Map<String, String> errores = new HashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            errores.put(fe.getField(), fe.getDefaultMessage());
        }
        log.warn("VALIDATION_ERROR requestId={} fields={}",
                MDC.get("requestId"), errores.keySet());

        return ResponseEntity
                .badRequest()
                .body(ApiResponse.<Map<String, String>>builder()
                        .success(false)
                        .message("Errores de validación")
                        .data(errores)
                        .build());
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadCredentials(BadCredentialsException ex) {
        log.warn("AUTHENTICATION_ERROR requestId={} reason=bad_credentials", MDC.get("requestId"));
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error("DNI o contraseña incorrectos"));
    }

    @ExceptionHandler({DataAccessException.class, TransactionSystemException.class})
    public ResponseEntity<ApiResponse<Void>> handleDatabase(
            Exception ex, HttpServletRequest request) {
        SQLException sqlException = buscarSQLException(ex);
        String sqlState = sqlException == null ? "-" : textoSeguro(sqlException.getSQLState());
        int vendorCode = sqlException == null ? 0 : sqlException.getErrorCode();
        String databaseMessage = sqlException == null
                ? "No se encontró SQLException en la causa"
                : DiagnosticLogUtils.sanitize(sqlException.getMessage());
        String constraint = extraer(DB_CONSTRAINT, sqlException == null
                ? null : sqlException.getMessage());
        String position = extraer(DB_POSITION, sqlException == null
                ? null : sqlException.getMessage());

        log.error("DATABASE_ERROR requestId={} route={} exception={} causes={} "
                        + "sqlState={} vendorCode={} constraint={} position={} "
                        + "databaseMessage={} applicationFrames={}",
                MDC.get("requestId"),
                DiagnosticLogUtils.route(request),
                ex.getClass().getSimpleName(),
                DiagnosticLogUtils.causeTypes(ex),
                sqlState,
                vendorCode,
                constraint,
                position,
                databaseMessage,
                DiagnosticLogUtils.applicationFrames(ex));

        String requestId = MDC.get("requestId");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("Ocurrió un error al consultar o guardar información. "
                        + "Código de seguimiento: "
                        + (requestId == null ? "no disponible" : requestId)));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneral(
            Exception ex, HttpServletRequest request) {
        if (buscarSQLException(ex) != null) {
            return handleDatabase(ex, request);
        }
        log.error("UNHANDLED_ERROR requestId={} route={} exception={} causes={} message={} "
                        + "applicationFrames={}",
                MDC.get("requestId"),
                DiagnosticLogUtils.route(request),
                ex.getClass().getSimpleName(),
                DiagnosticLogUtils.causeTypes(ex),
                DiagnosticLogUtils.sanitize(ex.getMessage()),
                DiagnosticLogUtils.applicationFrames(ex));
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("Ocurrió un error inesperado. Código de seguimiento: "
                        + (MDC.get("requestId") == null ? "no disponible" : MDC.get("requestId"))));
    }

    private SQLException buscarSQLException(Throwable throwable) {
        Throwable actual = throwable;
        int depth = 0;
        while (actual != null && depth < 16) {
            if (actual instanceof SQLException sqlException) {
                return sqlException;
            }
            actual = actual.getCause();
            depth++;
        }
        return null;
    }

    private String extraer(Pattern pattern, String value) {
        if (value == null) {
            return "-";
        }
        Matcher matcher = pattern.matcher(value);
        return matcher.find() ? DiagnosticLogUtils.sanitize(matcher.group(1)) : "-";
    }

    private String textoSeguro(String value) {
        return value == null ? "-" : DiagnosticLogUtils.sanitize(value);
    }
}