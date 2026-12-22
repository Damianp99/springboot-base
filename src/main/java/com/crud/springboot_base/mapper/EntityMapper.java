package com.crud.springboot_base.mapper;

/**
 * Maps between a persistence entity and its API DTO.
 *
 * <p>The default runtime implementation is {@link ModelMapperEntityMapper}.
 * Consumers can supply MapStruct or hand-written mappers by implementing this
 * interface and injecting it into {@code BaseServiceImpl}.
 *
 * @param <E> entity type
 * @param <D> DTO type
 */
public interface EntityMapper<E, D> {

    /**
     * Converts an entity into its DTO representation.
     *
     * @param entity source entity, may be {@code null}
     * @return mapped DTO, or {@code null} when {@code entity} is {@code null}
     */
    D toDto(E entity);

    /**
     * Converts a DTO into a new entity instance.
     *
     * @param dto source DTO, may be {@code null}
     * @return mapped entity, or {@code null} when {@code dto} is {@code null}
     */
    E toEntity(D dto);

    /**
     * Copies DTO values onto an existing entity instance.
     *
     * @param dto source DTO
     * @param entity target entity to update in place
     */
    void updateEntity(D dto, E entity);
}
