package com.crud.springboot_base.mapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModelMapperEntityMapperTest {

    private ModelMapper modelMapper;
    private ModelMapperEntityMapper<SampleEntity, SampleDto> entityMapper;

    @BeforeEach
    void setUp() {
        modelMapper = new ModelMapper();
        modelMapper.getConfiguration()
                .setFieldMatchingEnabled(true)
                .setFieldAccessLevel(org.modelmapper.config.Configuration.AccessLevel.PRIVATE)
                .setMatchingStrategy(MatchingStrategies.STRICT);
        entityMapper = new ModelMapperEntityMapper<>(modelMapper, SampleEntity.class, SampleDto.class);
    }

    @Test
    void toDtoMapsEntityFields() {
        SampleDto dto = entityMapper.toDto(new SampleEntity(3L, "Ada"));

        assertThat(dto.getId()).isEqualTo(3L);
        assertThat(dto.getName()).isEqualTo("Ada");
    }

    @Test
    void toEntityMapsDtoFields() {
        SampleEntity entity = entityMapper.toEntity(new SampleDto(8L, "Linus"));

        assertThat(entity.getId()).isEqualTo(8L);
        assertThat(entity.getName()).isEqualTo("Linus");
    }

    @Test
    void updateEntityCopiesDtoValuesOntoExistingInstance() {
        SampleEntity existing = new SampleEntity(1L, "before");

        entityMapper.updateEntity(new SampleDto(99L, "after"), existing);

        assertThat(existing.getId()).isEqualTo(99L);
        assertThat(existing.getName()).isEqualTo("after");
    }

    @Test
    void nullInputsReturnNullOrLeaveTargetUnchanged() {
        SampleEntity existing = new SampleEntity(1L, "keep");

        assertThat(entityMapper.toDto(null)).isNull();
        assertThat(entityMapper.toEntity(null)).isNull();

        entityMapper.updateEntity(null, existing);
        entityMapper.updateEntity(new SampleDto(2L, "ignored"), null);

        assertThat(existing.getId()).isEqualTo(1L);
        assertThat(existing.getName()).isEqualTo("keep");
    }

    @Test
    void constructorRejectsNullCollaborators() {
        assertThatThrownBy(() -> new ModelMapperEntityMapper<>(null, SampleEntity.class, SampleDto.class))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("modelMapper must not be null");
        assertThatThrownBy(() -> new ModelMapperEntityMapper<>(modelMapper, null, SampleDto.class))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("entityClass must not be null");
        assertThatThrownBy(() -> new ModelMapperEntityMapper<>(modelMapper, SampleEntity.class, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("dtoClass must not be null");
    }

    @Test
    void exposesUnderlyingModelMapper() {
        assertThat(entityMapper.getModelMapper()).isSameAs(modelMapper);
    }

    static class SampleEntity {
        private Long id;
        private String name;

        SampleEntity() {
        }

        SampleEntity(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    static class SampleDto {
        private Long id;
        private String name;

        SampleDto() {
        }

        SampleDto(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
