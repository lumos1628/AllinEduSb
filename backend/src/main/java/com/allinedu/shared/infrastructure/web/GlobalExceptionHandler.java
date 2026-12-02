package com.allinedu.shared.infrastructure.web;

import com.allinedu.shared.domain.exception.BusinessRuleException;
import com.allinedu.shared.domain.exception.ForbiddenException;
import com.allinedu.shared.domain.exception.GeneratorUnavailableException;
import com.allinedu.shared.domain.exception.NotFoundException;
import com.allinedu.shared.domain.exception.UnauthorizedException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traductor de excepciones de negocio (shared.domain.exception) a respuestas HTTP.
 * El dominio lanza excepciones puras; AQUÍ se decide el código de estado.
 * <p>
 * Responde con ProblemDetail (RFC 9457, el formato estándar de Spring) y le agrega los campos
 * {@code error} y {@code message} que la web ya lee, para no tocar el frontend. Hereda de
 * ResponseEntityExceptionHandler para que los errores propios de Spring MVC (JSON mal formado,
 * ruta inexistente, método no permitido…) salgan con el mismo formato.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<Object> notFound(NotFoundException ex) {
        return respond(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    ResponseEntity<Object> businessRule(BusinessRuleException ex) {
        return respond(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(GeneratorUnavailableException.class)
    ResponseEntity<Object> generatorUnavailable(GeneratorUnavailableException ex) {
        return respond(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    @ExceptionHandler(ForbiddenException.class)
    ResponseEntity<Object> forbidden(ForbiddenException ex) {
        return respond(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    /** Lo lanza @PreAuthorize cuando el rol no alcanza. Sin este handler caería en el 500 genérico. */
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Object> accessDenied(AccessDeniedException ex) {
        return respond(HttpStatus.FORBIDDEN, "No tiene permiso para esta acción");
    }

    @ExceptionHandler(UnauthorizedException.class)
    ResponseEntity<Object> unauthorized(UnauthorizedException ex) {
        return respond(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Object> dataConflict(DataIntegrityViolationException ex) {
        // El cliente solo ve un mensaje genérico; la causa real queda en el registro del servidor.
        log.warn("Conflicto con datos existentes", ex);
        return respond(HttpStatus.CONFLICT, "Conflicto con datos existentes");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> unexpected(Exception ex) {
        log.error("Error inesperado", ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor");
    }

    /** Errores de @Valid en los DTOs: además del mensaje, qué campo falló y por qué. */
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

    /** Los errores que resuelve Spring MVC también llevan {@code error} y {@code message}. */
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
