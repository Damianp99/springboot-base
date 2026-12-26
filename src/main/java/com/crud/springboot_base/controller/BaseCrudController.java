package com.crud.springboot_base.controller;

import com.crud.springboot_base.filter.FilterSpecificationBuilder;
import com.crud.springboot_base.services.BaseCrudService;
import com.crud.springboot_base.validation.OnCreate;
import com.crud.springboot_base.validation.OnUpdate;
import com.crud.springboot_base.web.ProblemDetailsActivation;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collections;
import java.util.Map;

/**
 * Generic REST CRUD controller supporting separated create, update, and response DTOs,
 * partial updates via {@code PATCH}, Bean Validation groups ({@link OnCreate},
 * {@link OnUpdate}), and optional allowlist-based dynamic query filtering on {@code GET /}.
 *
 * <p>Single-DTO consumers can continue extending {@link BaseController}.
 *
 * @param <CREATE_DTO> DTO accepted by {@code POST}
 * @param <UPDATE_DTO> DTO accepted by {@code PUT} and {@code PATCH}
 * @param <RESPONSE_DTO> DTO returned by read and write endpoints
 * @param <ID> identifier type
 */
public abstract class BaseCrudController<CREATE_DTO, UPDATE_DTO, RESPONSE_DTO, ID> {

    protected final BaseCrudService<CREATE_DTO, UPDATE_DTO, RESPONSE_DTO, ID> service;

    protected BaseCrudController(BaseCrudService<CREATE_DTO, UPDATE_DTO, RESPONSE_DTO, ID> service) {
        this.service = service;
    }

    @GetMapping
    public Page<RESPONSE_DTO> list(Pageable pageable) {
        Specification<?> spec = buildSpecification(currentQueryParameters());
        if (spec == null) {
            return service.findAll(pageable);
        }
        return service.findAll(spec, pageable);
    }

    /**
     * Optional allowlist-based dynamic filter builder for {@code GET /}.
     *
     * <p>Returns {@code null} by default so {@code GET /} stays unfiltered and delegates
     * directly to {@link BaseCrudService#findAll(Pageable)}. Override this method to
     * expose typed query parameter filters on {@code GET /}.
     *
     * @return filter builder, or {@code null} to disable dynamic filtering
     */
    protected FilterSpecificationBuilder<?> filterBuilder() {
        return null;
    }

    /**
     * Builds the {@link Specification} applied by {@code GET /} from the current HTTP
     * request query parameters.
     *
     * <p>By default, delegates to {@link #filterBuilder()} when non-null and returns
     * {@code null} otherwise. Override this method when custom specification composition
     * is needed beyond {@link FilterSpecificationBuilder}.
     *
     * @param queryParameters query parameters from the current HTTP request (never {@code null})
     * @return specification to pass to {@link BaseCrudService#findAll(Specification, Pageable)},
     * or {@code null} to fall back to {@link BaseCrudService#findAll(Pageable)}
     */
    protected Specification<?> buildSpecification(Map<String, String[]> queryParameters) {
        FilterSpecificationBuilder<?> builder = filterBuilder();
        if (builder == null) {
            return null;
        }
        return builder.build(queryParameters);
    }

    private Map<String, String[]> currentQueryParameters() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttributes) {
            Map<String, String[]> parameterMap = servletAttributes.getRequest().getParameterMap();
            return parameterMap != null ? parameterMap : Collections.emptyMap();
        }
        return Collections.emptyMap();
    }

    @GetMapping("/{id}")
    public ResponseEntity<RESPONSE_DTO> get(@PathVariable ID id) {
        return service.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> missing(id));
    }

    private ResponseEntity<RESPONSE_DTO> missing(ID id) {
        if (ProblemDetailsActivation.isActive()) {
            throw new EntityNotFoundException("ID not found: " + id);
        }
        return ResponseEntity.notFound().build();
    }

    @PostMapping
    public ResponseEntity<RESPONSE_DTO> create(@RequestBody @Validated(OnCreate.class) CREATE_DTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.save(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RESPONSE_DTO> update(@PathVariable ID id,
                                               @RequestBody @Validated(OnUpdate.class) UPDATE_DTO dto) {
        return ResponseEntity.ok(service.update(id, dto));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<RESPONSE_DTO> patch(@PathVariable ID id, @RequestBody UPDATE_DTO dto) {
        return ResponseEntity.ok(service.patch(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable ID id) {
        service.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
