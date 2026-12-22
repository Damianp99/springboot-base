package com.crud.springboot_base.mapper;

import org.modelmapper.ModelMapper;

import java.util.Objects;

/**
 * Default {@link EntityMapper} that delegates to ModelMapper.
 *
 * @param <E> entity type
 * @param <D> DTO type
 */
public class ModelMapperEntityMapper<E, D> implements EntityMapper<E, D> {

    private final ModelMapper modelMapper;
    private final Class<E> entityClass;
    private final Class<D> dtoClass;

    public ModelMapperEntityMapper(ModelMapper modelMapper, Class<E> entityClass, Class<D> dtoClass) {
        this.modelMapper = Objects.requireNonNull(modelMapper, "modelMapper must not be null");
        this.entityClass = Objects.requireNonNull(entityClass, "entityClass must not be null");
        this.dtoClass = Objects.requireNonNull(dtoClass, "dtoClass must not be null");
    }

    @Override
    public D toDto(E entity) {
        if (entity == null) {
            return null;
        }
        return modelMapper.map(entity, dtoClass);
    }

    @Override
    public E toEntity(D dto) {
        if (dto == null) {
            return null;
        }
        return modelMapper.map(dto, entityClass);
    }

    @Override
    public void updateEntity(D dto, E entity) {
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
