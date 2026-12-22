package com.crud.springboot_base.mapper;

/**
 * Creates {@link EntityMapper} instances for a given entity and DTO pair.
 *
 * <p>Auto-configuration registers a ModelMapper-backed factory when the
 * application does not declare its own {@link EntityMapperFactory} bean.
 */
public interface EntityMapperFactory {

    /**
     * Builds a mapper for the supplied types.
     *
     * @param entityClass entity class
     * @param dtoClass DTO class
     * @param <E> entity type
     * @param <D> DTO type
     * @return mapper for the type pair
     */
    <E, D> EntityMapper<E, D> create(Class<E> entityClass, Class<D> dtoClass);
}
