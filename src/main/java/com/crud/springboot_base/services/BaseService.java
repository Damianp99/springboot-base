package com.crud.springboot_base.services;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.Optional;

/**
 * Generic CRUD contract used by {@code BaseController} and service implementations.
 *
 * @param <DTO> DTO type
 * @param <ID> identifier type
 */
public interface BaseService<DTO, ID> {
    Page<DTO> findAll(Pageable pageable);

    /**
     * Returns a page of DTOs that match {@code spec}.
     *
     * <p>The specification must target the entity type used by the implementation.
     * The backing repository must implement {@code JpaSpecificationExecutor},
     * typically by extending {@code BaseRepository}.
     *
     * @param spec entity specification, or {@code null} to match every row
     * @param pageable paging and sorting
     * @return mapped DTO page
     */
    Page<DTO> findAll(Specification<?> spec, Pageable pageable);

    /**
     * Counts entities that match {@code spec}.
     *
     * @param spec entity specification, or {@code null} to count every row
     * @return matching row count
     */
    long count(Specification<?> spec);

    Optional<DTO> findById(ID id);
    DTO save(DTO dto);
    DTO update(ID id, DTO dto);
    void deleteById(ID id);
}
