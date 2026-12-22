package com.crud.springboot_base.mapper;

/**
 * Maps between a persistence entity and separated create, update, and response DTOs.
 *
 * <p>The default runtime implementation is {@link ModelMapperCrudEntityMapper}.
 * Single-DTO consumers can continue using {@link EntityMapper}, which specializes
 * this interface with one DTO type.
 *
 * @param <E> entity type
 * @param <CREATE_DTO> DTO used on resource creation
 * @param <UPDATE_DTO> DTO used on full updates and partial patches
 * @param <RESPONSE_DTO> DTO returned by read and write operations
 */
public interface CrudEntityMapper<E, CREATE_DTO, UPDATE_DTO, RESPONSE_DTO> {

    /**
     * Converts an entity into its response DTO representation.
     *
     * @param entity source entity, may be {@code null}
     * @return mapped response DTO, or {@code null} when {@code entity} is {@code null}
     */
    RESPONSE_DTO toDto(E entity);

    /**
     * Converts a create DTO into a new entity instance.
     *
     * @param dto source create DTO, may be {@code null}
     * @return mapped entity, or {@code null} when {@code dto} is {@code null}
     */
    E toEntity(CREATE_DTO dto);

    /**
     * Copies update DTO values onto an existing entity instance (full update).
     *
     * @param dto source update DTO
     * @param entity target entity to update in place
     */
    void updateEntity(UPDATE_DTO dto, E entity);

    /**
     * Copies only non-null values from {@code dto} onto an existing entity instance
     * (partial update).
     *
     * <p>The default implementation uses {@link PatchUtils#copyNonNullProperties(Object, Object)}
     * so custom mappers (such as MapStruct) can override it when needed without
     * breaking existing implementations.
     *
     * @param dto source patch DTO
     * @param entity target entity to patch in place
     */
    default void patchEntity(UPDATE_DTO dto, E entity) {
        PatchUtils.copyNonNullProperties(dto, entity);
    }
}
