package com.crud.springboot_base.services;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.Optional;

/**
 * Generic CRUD contract supporting separated create, update, and response DTO types.
 *
 * <p>Single-DTO consumers can continue using {@link BaseService}.
 *
 * @param <CREATE_DTO> DTO accepted on creation
 * @param <UPDATE_DTO> DTO accepted on full updates and partial patches
 * @param <RESPONSE_DTO> DTO returned by read and write operations
 * @param <ID> identifier type
 */
public interface BaseCrudService<CREATE_DTO, UPDATE_DTO, RESPONSE_DTO, ID> {

    Page<RESPONSE_DTO> findAll(Pageable pageable);

    /**
     * Returns a page of response DTOs that match {@code spec}.
     *
     * <p>The specification must target the entity type used by the implementation.
     * The backing repository must implement {@code JpaSpecificationExecutor},
     * typically by extending {@code BaseRepository}.
     *
     * @param spec entity specification, or {@code null} to match every row
     * @param pageable paging and sorting
     * @return mapped DTO page
     */
    Page<RESPONSE_DTO> findAll(Specification<?> spec, Pageable pageable);

    /**
     * Counts entities that match {@code spec}.
     *
     * @param spec entity specification, or {@code null} to count every row
     * @return matching row count
     */
    long count(Specification<?> spec);

    Optional<RESPONSE_DTO> findById(ID id);

    RESPONSE_DTO save(CREATE_DTO dto);

    RESPONSE_DTO update(ID id, UPDATE_DTO dto);

    /**
     * Applies a partial update to an existing entity, copying only non-null fields.
     *
     * @param id canonical resource identifier
     * @param dto patch payload with fields to update
     * @return updated response DTO
     */
    default RESPONSE_DTO patch(ID id, UPDATE_DTO dto) {
        throw new UnsupportedOperationException("patch is not implemented");
    }

    void deleteById(ID id);
}
