package com.crud.springboot_base.mapper;

import org.modelmapper.ModelMapper;

import java.util.Objects;

/**
 * Default {@link EntityMapper} that delegates to ModelMapper.
 *
 * @param <E> entity type
 * @param <D> DTO type
 */
public class ModelMapperEntityMapper<E, D>
        extends ModelMapperCrudEntityMapper<E, D, D, D>
        implements EntityMapper<E, D> {

    public ModelMapperEntityMapper(ModelMapper modelMapper, Class<E> entityClass, Class<D> dtoClass) {
        super(modelMapper, entityClass, Objects.requireNonNull(dtoClass, "dtoClass must not be null"));
    }
}
