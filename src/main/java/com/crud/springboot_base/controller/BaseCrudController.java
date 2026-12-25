package com.crud.springboot_base.controller;

import com.crud.springboot_base.services.BaseCrudService;
import com.crud.springboot_base.validation.OnCreate;
import com.crud.springboot_base.validation.OnUpdate;
import com.crud.springboot_base.web.ProblemDetailsActivation;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

/**
 * Generic REST CRUD controller supporting separated create, update, and response DTOs,
 * partial updates via {@code PATCH}, and Bean Validation groups ({@link OnCreate},
 * {@link OnUpdate}).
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
        return service.findAll(pageable);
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
