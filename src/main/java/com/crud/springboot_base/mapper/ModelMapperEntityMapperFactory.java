package com.crud.springboot_base.mapper;

import org.modelmapper.ModelMapper;

import java.util.Objects;

/**
 * {@link EntityMapperFactory} that creates {@link ModelMapperEntityMapper} instances.
 */
public class ModelMapperEntityMapperFactory implements EntityMapperFactory {

    private final ModelMapper modelMapper;

    public ModelMapperEntityMapperFactory(ModelMapper modelMapper) {
        this.modelMapper = Objects.requireNonNull(modelMapper, "modelMapper must not be null");
    }

    @Override
    public <E, D> EntityMapper<E, D> create(Class<E> entityClass, Class<D> dtoClass) {
        return new ModelMapperEntityMapper<>(modelMapper, entityClass, dtoClass);
    }

    /**
     * Returns the ModelMapper shared by mappers created from this factory.
     *
     * @return configured ModelMapper instance
     */
    public ModelMapper getModelMapper() {
        return modelMapper;
    }
}
