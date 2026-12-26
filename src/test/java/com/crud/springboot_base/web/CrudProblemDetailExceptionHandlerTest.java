package com.crud.springboot_base.web;

import com.crud.springboot_base.filter.InvalidFilterException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.core.MethodParameter;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CrudProblemDetailExceptionHandlerTest {

    private final CrudProblemDetailExceptionHandler handler = new CrudProblemDetailExceptionHandler();

    @Test
    void mapsEntityNotFoundTo404ProblemDetail() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/items/99");

        ResponseEntity<ProblemDetail> response =
                handler.handleNotFound(new EntityNotFoundException("ID not found: 99"), request);

        assertProblem(response, HttpStatus.NOT_FOUND, "Not Found", "ID not found: 99", "/api/items/99");
    }

    @Test
    void mapsBlankNotFoundMessageToDefaultDetail() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/items/1");

        ResponseEntity<ProblemDetail> response =
                handler.handleNotFound(new EntityNotFoundException(" "), request);

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getDetail()).isEqualTo("Resource not found");
    }

    @Test
    void mapsMethodArgumentNotValidTo400WithFieldErrors() throws Exception {
        BeanPropertyBindingResult binding = new BeanPropertyBindingResult(new Sample(" "), "sample");
        binding.addError(new FieldError("sample", "name", "must not be blank"));
        binding.addError(new FieldError("sample", "name", "duplicate ignored"));
        Method method = SampleController.class.getDeclaredMethod("create", Sample.class);
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(new MethodParameter(method, 0), binding);

        ResponseEntity<ProblemDetail> response =
                handler.handleMethodArgumentNotValid(ex, new MockHttpServletRequest("POST", "/api/items"));

        assertProblem(response, HttpStatus.BAD_REQUEST, "Bad Request", "Validation failed", "/api/items");
        assertThat(errors(response)).containsEntry("name", "must not be blank");
    }

    @Test
    void mapsConstraintViolationTo400WithFieldErrors() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        Set<ConstraintViolation<Sample>> violations = validator.validate(new Sample(""));
        ConstraintViolationException ex = new ConstraintViolationException(violations);

        ResponseEntity<ProblemDetail> response =
                handler.handleConstraintViolation(ex, new MockHttpServletRequest("POST", "/api/items"));

        assertProblem(response, HttpStatus.BAD_REQUEST, "Bad Request", "Validation failed", "/api/items");
        assertThat(errors(response)).containsKey("name");
    }

    @Test
    void mapsInvalidFilterTo400WithParameterError() {
        InvalidFilterException ex = new InvalidFilterException("price.gte", "Invalid BigDecimal value: 'abc'");

        ResponseEntity<ProblemDetail> response =
                handler.handleInvalidFilter(ex, new MockHttpServletRequest("GET", "/api/items"));

        assertProblem(
                response,
                HttpStatus.BAD_REQUEST,
                "Bad Request",
                "Invalid filter 'price.gte': Invalid BigDecimal value: 'abc'",
                "/api/items"
        );
        assertThat(errors(response)).containsEntry("price.gte", "Invalid BigDecimal value: 'abc'");
    }

    @Test
    void mapsInvalidFilterWithoutParameterTo400WithoutErrorsMap() {
        InvalidFilterException ex = new InvalidFilterException(null, " ");

        ResponseEntity<ProblemDetail> response =
                handler.handleInvalidFilter(ex, new MockHttpServletRequest("GET", "/api/items"));

        assertProblem(
                response,
                HttpStatus.BAD_REQUEST,
                "Bad Request",
                "Invalid filter parameter",
                "/api/items"
        );
        assertThat(response.getBody().getProperties()).isNull();
    }

    @Test
    void mapsOptimisticLockingFailureTo409() {
        ResponseEntity<ProblemDetail> response = handler.handleOptimisticLock(
                new ObjectOptimisticLockingFailureException(Sample.class, 1L),
                new MockHttpServletRequest("PUT", "/api/items/1")
        );

        assertProblem(
                response,
                HttpStatus.CONFLICT,
                "Conflict",
                "The resource was modified by another transaction. Reload and retry.",
                "/api/items/1"
        );
    }

    @Test
    void mapsDataIntegrityViolationTo409() {
        ResponseEntity<ProblemDetail> response = handler.handleDataIntegrity(
                new DataIntegrityViolationException("unique constraint"),
                new MockHttpServletRequest("POST", "/api/items")
        );

        assertProblem(
                response,
                HttpStatus.CONFLICT,
                "Conflict",
                "The request conflicts with a data integrity constraint.",
                "/api/items"
        );
    }

    private void assertProblem(ResponseEntity<ProblemDetail> response,
                               HttpStatus status,
                               String title,
                               String detail,
                               String instance) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(status.value());
        assertThat(response.getBody().getTitle()).isEqualTo(title);
        assertThat(response.getBody().getDetail()).isEqualTo(detail);
        assertThat(response.getBody().getInstance()).hasToString(instance);
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> errors(ResponseEntity<ProblemDetail> response) {
        assertThat(response.getBody()).isNotNull();
        return (Map<String, String>) response.getBody().getProperties().get("errors");
    }

    static class SampleController {
        void create(Sample sample) {
        }
    }

    static class Sample {
        @NotBlank
        private final String name;

        Sample(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }
    }
}
