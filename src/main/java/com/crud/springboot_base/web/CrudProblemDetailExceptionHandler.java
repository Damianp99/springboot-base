package com.crud.springboot_base.web;

import com.crud.springboot_base.filter.InvalidFilterException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Opt-in RFC 9457 exception handler for the generic CRUD endpoints.
 *
 * <p>Registered by {@code ProblemDetailAutoConfiguration} when
 * {@code springboot-base.problem-details.enabled} is {@code true} (the default)
 * and no bean of this type is already present. The advice runs at
 * {@link Ordered#LOWEST_PRECEDENCE} so a custom application handler, or
 * {@code spring-error-suite}, takes precedence when both can handle the same
 * exception.
 *
 * <p>Responses use {@code application/problem+json} and cover:
 * <ul>
 *   <li>{@code 404 Not Found} for {@link EntityNotFoundException}</li>
 *   <li>{@code 400 Bad Request} for {@link MethodArgumentNotValidException},
 *   {@link ConstraintViolationException}, and {@link InvalidFilterException},
 *   with an {@code errors} map of field or parameter to message</li>
 *   <li>{@code 409 Conflict} for {@link ObjectOptimisticLockingFailureException} and
 *   {@link DataIntegrityViolationException}</li>
 * </ul>
 */
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(
        prefix = "springboot-base.problem-details",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class CrudProblemDetailExceptionHandler {

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(EntityNotFoundException ex, HttpServletRequest request) {
        String detail = ex.getMessage() == null || ex.getMessage().isBlank()
                ? "Resource not found"
                : ex.getMessage();
        return problem(HttpStatus.NOT_FOUND, "Not Found", detail, request, null);
    }

    @ExceptionHandler(InvalidFilterException.class)
    public ResponseEntity<ProblemDetail> handleInvalidFilter(InvalidFilterException ex,
                                                             HttpServletRequest request) {
        Map<String, String> errors = null;
        if (ex.getParameter() != null && !ex.getParameter().isBlank()) {
            errors = Map.of(ex.getParameter(), messageOf(ex.getReason()));
        }
        String detail = ex.getMessage() == null || ex.getMessage().isBlank()
                ? "Invalid filter parameter"
                : ex.getMessage();
        return problem(HttpStatus.BAD_REQUEST, "Bad Request", detail, request, errors);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                     HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(fieldError.getField(), messageOf(fieldError.getDefaultMessage()));
        }
        for (ObjectError objectError : ex.getBindingResult().getGlobalErrors()) {
            errors.putIfAbsent(objectError.getObjectName(), messageOf(objectError.getDefaultMessage()));
        }
        return problem(HttpStatus.BAD_REQUEST, "Bad Request", "Validation failed", request, errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(ConstraintViolationException ex,
                                                                  HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
            String field = violation.getPropertyPath() == null ? "" : violation.getPropertyPath().toString();
            errors.putIfAbsent(field, messageOf(violation.getMessage()));
        }
        return problem(HttpStatus.BAD_REQUEST, "Bad Request", "Validation failed", request, errors);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ProblemDetail> handleOptimisticLock(ObjectOptimisticLockingFailureException ex,
                                                             HttpServletRequest request) {
        return problem(
                HttpStatus.CONFLICT,
                "Conflict",
                "The resource was modified by another transaction. Reload and retry.",
                request,
                null
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleDataIntegrity(DataIntegrityViolationException ex,
                                                            HttpServletRequest request) {
        return problem(
                HttpStatus.CONFLICT,
                "Conflict",
                "The request conflicts with a data integrity constraint.",
                request,
                null
        );
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status,
                                                  String title,
                                                  String detail,
                                                  HttpServletRequest request,
                                                  Map<String, String> errors) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, detail);
        body.setTitle(title);
        if (request != null && request.getRequestURI() != null) {
            body.setInstance(URI.create(request.getRequestURI()));
        }
        if (errors != null) {
            body.setProperty("errors", errors);
        }
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(body);
    }

    private String messageOf(String message) {
        return message == null ? "Invalid value" : message;
    }
}
