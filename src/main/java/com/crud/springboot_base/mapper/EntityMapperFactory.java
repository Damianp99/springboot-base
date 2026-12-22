package com.crud.springboot_base.mapper;

/**
 * Factory for creating {@link EntityMapper} and {@link CrudEntityMapper} instances.
 *
 * <p>Applications that want a custom mapping strategy can expose their own
 * {@code EntityMapperFactory} bean, and the auto-configured ModelMapper-backed
 * factory will back off automatically.
 */
public interface EntityMapperFactory {

    /**
     * Creates a single-DTO {@link EntityMapper} for the given entity and DTO types.
     *
     * @param entityClass persistence entity class
     * @param dtoClass DTO class
     * @param <E> entity type
     * @param <D> DTO type
     * @return configured mapper
     */
    <E, D> EntityMapper<E, D> create(Class<E> entityClass, Class<D> dtoClass);

    /**
     * Creates a separated-DTO {@link CrudEntityMapper} for the given entity and response DTO types.
     *
     * @param entityClass persistence entity class
     * @param responseDtoClass response DTO class
     * @param <E> entity type
     * @param <C> create DTO type
     * @param <U> update/patch DTO type
     * @param <R> response DTO type
     * @return configured mapper
     */
    default <E, C, U, R> CrudEntityMapper<E, C, U, R> createCrud(Class<E> entityClass, Class<R> responseDtoClass) {
        throw new UnsupportedOperationException("createCrud is not implemented");
    }
}
