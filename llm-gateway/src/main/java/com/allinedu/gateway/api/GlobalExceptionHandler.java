package com.allinedu.gateway.api;

import com.allinedu.gateway.application.GenerationNotConfiguredException;
import com.allinedu.gateway.application.GeneratorBusyException;
import com.allinedu.gateway.provider.ProviderBadResponseException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * ProblemDetail (RFC 9457) en TODOS los errores, con los campos {@code error} y
 * {@code message} que ya usa el backend. Los mensajes son fijos: ni la API key ni
 * detalles internos del proveedor llegan al cliente.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(GenerationNotConfiguredException.class)
    ResponseEntity<Object> notConfigured(GenerationNotConfiguredException ex) {
        return respond(HttpStatus.SERVICE_UNAVAILABLE,
                "La generación no está configurada en el servidor.");
    }

    @ExceptionHandler(GeneratorBusyException.class)
    ResponseEntity<Object> busy(GeneratorBusyException ex) {
        return respond(HttpStatus.SERVICE_UNAVAILABLE,
                "El generador está ocupado. Intenta de nuevo en un minuto.");
    }

    @ExceptionHandler(ProviderBadResponseException.class)
    ResponseEntity<Object> providerError(ProviderBadResponseException ex) {
        return respond(HttpStatus.BAD_GATEWAY, "El proveedor de IA no respondió bien.");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> unexpected(Exception ex) {
        log.error("Error inesperado", ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor");
    }

    /** Errores de @Valid: además del mensaje, qué campo falló y por qué. */
    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> fields.putIfAbsent(error.getField(), error.getDefaultMessage()));
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Datos inválidos");
        problem.setProperty("fields", fields);
        return ResponseEntity.badRequest().body(problem);
    }

    /** Los errores propios de Spring MVC también llevan {@code error} y {@code message}. */
    @Override
    protected ResponseEntity<Object> createResponseEntity(
            @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail problem) {
            addCompatibilityFields(problem, statusCode, problem.getDetail());
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    private static ResponseEntity<Object> respond(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(problem(status, message));
    }

    private static ProblemDetail problem(HttpStatus status, String message) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, message);
        addCompatibilityFields(problem, status, message);
        return problem;
    }

    private static void addCompatibilityFields(ProblemDetail problem, HttpStatusCode status, @Nullable String message) {
        problem.setProperty("error", status.value());
        problem.setProperty("message", message);
    }
}
