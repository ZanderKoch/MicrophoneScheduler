package org.workshop.microphoneschedulerapi.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.workshop.microphoneschedulerapi.domain.dto.FieldErrorDTO;

import java.util.*;
import java.util.stream.Collectors;


@ControllerAdvice
public class GlobalExceptionHandler {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @ExceptionHandler(ResourceNotFoundException.class)
        public ResponseEntity<ApiError> handleBusiness(BuisinessException ex, WebRequest req) {
        String traceId = UUID.randomUUID().toString();
        ApiError err = new ApiError();
        err.setStatus(ex.getStatus());
        err.setErrorCode(ex.getErrorCode());
        err.setParams(ex.getParams());
        err.setInstance(getRequestPath(req));
        err.setTraceId(traceId);
        err.setDeveloperMessage(ex.getMessage());

        log.warn("traceId={} business error: {} - params={}", traceId, ex.getErrorCode(), ex.getParams());
        return ResponseEntity.status(ex.getStatus()).body(err);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, WebRequest req) {
        String traceId = UUID.randomUUID().toString();
        BindingResult br = ex.getBindingResult();

        List<FieldErrorDTO> fields = br.getFieldErrors().stream().map(fe -> {
            String raw = fe.getDefaultMessage(); // might be "{error.field.required}" or a resolved message
            String errorCode = extractKey(raw);
            if (errorCode == null || errorCode.isBlank()) {
                // fallback mapping from validator code (e.g. NotNull, Min) to stable keys
                errorCode = mapValidatorCodeToErrorCode(fe.getCode(), fe.getField());
            }
            Map<String,Object> params = Map.of("rejectedValue", fe.getRejectedValue());
            return new FieldErrorDTO(fe.getField(), errorCode, params);
        }).collect(Collectors.toList());

        // Also include global (object) errors if present
        List<FieldErrorDTO> globalErrors = br.getGlobalErrors().stream()
                .map(ObjectError::getDefaultMessage)
                .map(msg -> {
                    String code = extractKey(msg);
                    return new FieldErrorDTO(null, code != null ? code : "error.validation.failed", Map.of());
                }).collect(Collectors.toList());

        List<FieldErrorDTO> all = new ArrayList<>();
        all.addAll(fields);
        all.addAll(globalErrors);

        ApiError err = new ApiError();
        err.setStatus(HttpStatus.BAD_REQUEST);
        err.setErrorCode("error.validation.failed");
        err.setParams(Collections.emptyMap());
        err.setInstance(getRequestPath(req));
        err.setTraceId(traceId);
        err.setDeveloperMessage(ex.getMessage());
        err.setFieldErrors(all);

        log.info("traceId={} validation failed: {} fieldErrors={}", traceId, ex.getMessage(), all);
        return ResponseEntity.badRequest().body(err);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, WebRequest req) {
        String traceId = UUID.randomUUID().toString();
        ApiError err = new ApiError();
        err.setStatus(HttpStatus.FORBIDDEN);
        err.setErrorCode("error.auth.forbidden");
        err.setParams(Collections.emptyMap());
        err.setInstance(getRequestPath(req));
        err.setTraceId(traceId);
        err.setDeveloperMessage(ex.getMessage());
        log.warn("traceId={} access denied", traceId);
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(err);
    }

    // AuthenticationException may be thrown by Spring Security filters — if you need to handle it,
    // ensure your security configuration forwards such exceptions so they reach this handler.
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> handleAuthentication(AuthenticationException ex, WebRequest req) {
        String traceId = UUID.randomUUID().toString();
        ApiError err = new ApiError();
        err.setStatus(HttpStatus.UNAUTHORIZED);
        err.setErrorCode("error.auth.unauthorized");
        err.setParams(Collections.emptyMap());
        err.setInstance(getRequestPath(req));
        err.setTraceId(traceId);
        err.setDeveloperMessage(ex.getMessage());
        log.warn("traceId={} authentication failed", traceId);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(err);
    }

    private String getRequestPath(WebRequest req) {
        // WebRequest.getDescription(false) returns like "uri=/api/xyz" so strip prefix if you want only path
        String desc = req.getDescription(false);
        if (desc != null && desc.startsWith("uri=")) return desc.substring(4);
        return desc;
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGeneric(Exception ex, WebRequest req) {
        String traceId = UUID.randomUUID().toString();
        ApiError err = new ApiError();
        err.setStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        err.setErrorCode("error.internal");
        err.setParams(Collections.emptyMap());
        err.setInstance(getRequestPath(req));
        err.setTraceId(traceId);
        err.setDeveloperMessage(ex.getMessage());
        log.error("traceId={} unexpected error", traceId, ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(err);
    }

    private static String extractKey(String raw) {
        if (raw == null) return null;
        raw = raw.trim();
        if (raw.startsWith("{") && raw.endsWith("}")) {
            return raw.substring(1, raw.length() - 1);
        }
        // If your validator already resolved the message from bundle, the original key may be gone.
        // In that case you might keep a custom message like "{error.field.required}" in the annotation
        // and set your MessageInterpolator to not resolve it. If not possible, return null here.
        return null;
    }

    private static String mapValidatorCodeToErrorCode(String validatorCode, String field) {
        if (validatorCode == null) return "error.field.invalid";
        switch (validatorCode.toLowerCase(Locale.ROOT)) {
            case "notnull":
            case "notblank":
            case "notempty":
                return "error.field.required";
            case "min":
            case "max":
            case "size":
                return "error.field.outOfRange";
            case "pattern":
                return "error.field.patternMismatch";
            default:
                return "error.field.invalid";
        }
    }
}
