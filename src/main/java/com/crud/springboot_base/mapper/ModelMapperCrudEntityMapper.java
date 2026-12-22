package com.crud.springboot_base.mapper;

import org.modelmapper.ModelMapper;

import java.util.Objects;

/**
 * Default {@link CrudEntityMapper} that delegates full conversions to ModelMapper
 * and uses non-null property copying for partial patches.
 *
 * @param <E> entity type
 * @param <C> create DTO type
 * @param <U> update/patch DTO type
 * @param <R> response DTO type
 */
public class ModelMapperCrudEntityMapper<E, C, U, R> implements CrudEntityMapper<E, C, U, R> {

    private final ModelMapper modelMapper;
    private final Class<E> entityClass;
    private final Class<R> responseDtoClass;

    public ModelMapperCrudEntityMapper(ModelMapper modelMapper,
                                       Class<E> entityClass,
                                       Class<R> responseDtoClass) {
        this.modelMapper = Objects.requireNonNull(modelMapper, "modelMapper must not be null");
        this.entityClass = Objects.requireNonNull(entityClass, "entityClass must not be null");
        this.responseDtoClass = Objects.requireNonNull(responseDtoClass, "responseDtoClass must not be null");
    }

    @Override
    public R toDto(E entity) {
        if (entity == null) {
            return null;
        }
        return modelMapper.map(entity, responseDtoClass);
    }

    @Override
    public E toEntity(C dto) {
        if (dto == null) {
            return null;
        }
        return modelMapper.map(dto, entityClass);
    }

    @Override
    public void updateEntity(U dto, E entity) {
        if (dto == null || entity == null) {
            return;
        }
        modelMapper.map(dto, entity);
    }

    /**
     * Returns the underlying ModelMapper used by this adapter.
     *
     * @return configured ModelMapper instance
     */
    public ModelMapper getModelMapper() {
        return modelMapper;
    }
}
