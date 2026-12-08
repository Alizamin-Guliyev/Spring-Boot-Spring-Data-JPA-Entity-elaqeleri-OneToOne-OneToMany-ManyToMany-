package az.iktex.organization.structure.testders.exception;

import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.context.MessageSource;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final MessageSource messageSource;
    private final LocaleResolver localeResolver;

    // NotFound, AlreadyExists, Business, InvalidRequest
    @ExceptionHandler(BaseException.class)
    public ResponseEntity<ErrorResponse> handleBase(BaseException ex, HttpServletRequest request) {
        return build(request, ex, ex.getErrorCode(), Map.of(), ex.getArgs());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex,
                                                          HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            // mesaj validator tərəfindən artıq seçilmiş dildə bundle-dan götürülüb ({max}, {value} doldurulub)
            errors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return build(request, ex, ErrorCode.VALIDATION_ERROR, errors);
    }

    // Yanlış JSON, yanlış enum/tarix
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException ex,
                                                           HttpServletRequest request) {
        return build(request, ex, ErrorCode.MALFORMED_REQUEST, Map.of());
    }

    // /api/students/abc
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                            HttpServletRequest request) {
        return build(request, ex, ErrorCode.TYPE_MISMATCH, Map.of(), ex.getName(), String.valueOf(ex.getValue()));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex,
                                                                HttpServletRequest request) {
        return build(request, ex, ErrorCode.MISSING_PARAMETER, Map.of(), ex.getParameterName());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
                                                                  HttpServletRequest request) {
        return build(request, ex, ErrorCode.METHOD_NOT_SUPPORTED, Map.of(), ex.getMethod());
    }

    // Mövcud olmayan URL
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.URL_NOT_FOUND, Map.of(), request.getRequestURI());
    }

    // DB constraint pozuldu
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex,
                                                             HttpServletRequest request) {
        return build(request, ex, ErrorCode.DATA_INTEGRITY_VIOLATION, Map.of());
    }

    // Hissə D: PostgreSQL "could not serialize access ..." (SQLSTATE 40001) – paralel tranzaksiya konflikti
    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<ErrorResponse> handleConcurrencyFailure(ConcurrencyFailureException ex,
                                                                  HttpServletRequest request) {
        return build(request, ex, ErrorCode.CONCURRENCY_CONFLICT, Map.of());
    }

    // MANDATORY metod tranzaksiyasız çağırılanda
    @ExceptionHandler(IllegalTransactionStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalTransactionState(IllegalTransactionStateException ex,
                                                                       HttpServletRequest request) {
        return build(request, ex, ErrorCode.TRANSACTION_REQUIRED, Map.of());
    }

    // Login: istifadəçi tapılmadı və şifrə səhvdir – eyni cavab (user enumeration olmasın)
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.AUTH_BAD_CREDENTIALS, Map.of());
    }

    // @PreAuthorize-dan gələn AuthorizationDeniedException da bura düşür (yoxsa 500 olardı)
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.AUTH_ACCESS_DENIED, Map.of());
    }

    // Login: hesab söndürülüb
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ErrorResponse> handleDisabled(DisabledException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.AUTH_ACCOUNT_DISABLED, Map.of());
    }

    // Login: hesab bloklanıb
    @ExceptionHandler(LockedException.class)
    public ResponseEntity<ErrorResponse> handleLocked(LockedException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.AUTH_ACCOUNT_LOCKED, Map.of());
    }

    // Ən sonda: detallar yalnız loga, cavaba yox
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleAny(Exception ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.INTERNAL_ERROR, Map.of());
    }

    private ResponseEntity<ErrorResponse> build(HttpServletRequest request, Exception ex,
                                                ErrorCode errorCode, Map<String, String> errors,
                                                Object... args) {
        HttpStatus status = errorCode.getStatus();
        logError(request, ex, errorCode, errors, args);
        String key = errorCode.getMessageKey();
        // Filter-dən gələn xətada DispatcherServlet hələ işləməyib və LocaleContextHolder boşdur,
        // ona görə dil birbaşa localeResolver-dən götürülür (?lang=rus 401 cavabında da işləyir)
        String message = messageSource.getMessage(key, args, key, localeResolver.resolveLocale(request));
        return ResponseEntity.status(status).body(new ErrorResponse(status.value(), errorCode.getCode(),
                message, errors, MDC.get("traceId"), LocalDateTime.now()));
    }

    // 4xx – WARN (stack trace olmadan), 5xx – ERROR (stack trace ilə)
    private void logError(HttpServletRequest request, Exception ex, ErrorCode errorCode,
                          Map<String, String> errors, Object... args) {
        HttpStatus status = errorCode.getStatus();
        String text = "Request failed: {} {} -> {} {} ({}) [{}] args={}" + (errors.isEmpty() ? "" : " errors=" + errors);
        Object[] params = {request.getMethod(), request.getRequestURI(), status.value(), errorCode.getCode(),
                errorCode.getMessageKey(), ex.getClass().getSimpleName(), Arrays.toString(args)};
        if (status.is5xxServerError()) {
            log.error(text, append(params, ex));
        } else {
            log.warn(text, params);
        }
    }

    private Object[] append(Object[] params, Exception ex) {
        Object[] result = Arrays.copyOf(params, params.length + 1);
        result[params.length] = ex;
        return result;
    }
}
