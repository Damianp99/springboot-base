package com.crud.springboot_base.services.impl;

import com.crud.springboot_base.mapper.EntityMapper;
import com.crud.springboot_base.mapper.ModelMapperEntityMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.modelmapper.ModelMapper;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BaseServiceImplMapperWiringTest {

    @Mock
    private JpaRepository<TestEntity, Long> repository;

    @Test
    void modelMapperAdapterIsUsedWhenPassedAsEntityMapper() {
        ModelMapper modelMapper = new ModelMapper();
        ModelMapperEntityMapper<TestEntity, TestDto> adapter =
                new ModelMapperEntityMapper<>(modelMapper, TestEntity.class, TestDto.class);
        LegacyService service = new LegacyService(repository, adapter);

        assertThat(service.entityMapper).isSameAs(adapter);
        assertThat(service.crudMapper).isSameAs(adapter);
        assertThat(((ModelMapperEntityMapper<?, ?>) service.entityMapper).getModelMapper()).isSameAs(modelMapper);
    }

    @Test
    void entityMapperConstructorAcceptsCustomMapperWithoutModelMapper() {
        EntityMapper<TestEntity, TestDto> customMapper = new EntityMapper<>() {
            @Override
            public TestDto toDto(TestEntity entity) {
                return new TestDto(entity.getId(), entity.getName());
            }

            @Override
            public TestEntity toEntity(TestDto dto) {
                return new TestEntity(dto.getId(), dto.getName());
            }

            @Override
            public void updateEntity(TestDto dto, TestEntity entity) {
                entity.setName(dto.getName());
            }
        };
        CustomService service = new CustomService(repository, customMapper);
        TestEntity entity = new TestEntity(4L, "custom");
        when(repository.findById(4L)).thenReturn(Optional.of(entity));

        Optional<TestDto> result = service.findById(4L);

        assertThat(service.entityMapper).isSameAs(customMapper);
        assertThat(service.crudMapper).isSameAs(customMapper);
        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("custom");
    }

    @Test
    void entityMapperConstructorKeepsModelMapperAdapterAsIs() {
        ModelMapper modelMapper = new ModelMapper();
        ModelMapperEntityMapper<TestEntity, TestDto> adapter =
                new ModelMapperEntityMapper<>(modelMapper, TestEntity.class, TestDto.class);
        CustomService service = new CustomService(repository, adapter);

        assertThat(service.entityMapper).isSameAs(adapter);
        assertThat(adapter.getModelMapper()).isSameAs(modelMapper);
    }

    private static class LegacyService extends BaseServiceImpl<TestEntity, TestDto, Long> {
        private LegacyService(JpaRepository<TestEntity, Long> repository,
                              ModelMapperEntityMapper<TestEntity, TestDto> mapper) {
            super(repository, mapper, TestEntity.class, TestDto.class);
        }
    }

    private static class CustomService extends BaseServiceImpl<TestEntity, TestDto, Long> {
        private CustomService(JpaRepository<TestEntity, Long> repository, EntityMapper<TestEntity, TestDto> mapper) {
            super(repository, mapper, TestEntity.class, TestDto.class);
        }
    }

    private static class TestEntity {
        private Long id;
        private String name;

        private TestEntity(Long id, String name) {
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

    private static class TestDto {
        private Long id;
        private String name;

        private TestDto(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        public Long getId() {
            return id;
        }

        public String getName() {
            return name;
        }
    }
}
