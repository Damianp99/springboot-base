package com.crud.springboot_base.mapper;

import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModelMapperEntityMapperFactoryTest {

    @Test
    void createReturnsModelMapperAdapterBoundToFactoryMapper() {
        ModelMapper modelMapper = new ModelMapper();
        ModelMapperEntityMapperFactory factory = new ModelMapperEntityMapperFactory(modelMapper);

        EntityMapper<ModelMapperEntityMapperTest.SampleEntity, ModelMapperEntityMapperTest.SampleDto> mapper =
                factory.create(ModelMapperEntityMapperTest.SampleEntity.class, ModelMapperEntityMapperTest.SampleDto.class);

        assertThat(mapper).isInstanceOf(ModelMapperEntityMapper.class);
        assertThat(((ModelMapperEntityMapper<?, ?>) mapper).getModelMapper()).isSameAs(modelMapper);
        assertThat(factory.getModelMapper()).isSameAs(modelMapper);

        ModelMapperEntityMapperTest.SampleDto dto =
                mapper.toDto(new ModelMapperEntityMapperTest.SampleEntity(4L, "factory"));
        assertThat(dto.getName()).isEqualTo("factory");
    }

    @Test
    void constructorRejectsNullModelMapper() {
        assertThatThrownBy(() -> new ModelMapperEntityMapperFactory(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("modelMapper must not be null");
    }
}
