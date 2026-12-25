package com.crud.springboot_base.config;

import com.crud.springboot_base.controller.BaseCrudController;
import com.crud.springboot_base.mapper.CrudEntityMapper;
import com.crud.springboot_base.mapper.EntityMapper;
import com.crud.springboot_base.mapper.EntityMapperFactory;
import com.crud.springboot_base.services.impl.BaseCrudServiceImpl;
import com.crud.springboot_base.services.impl.BaseServiceImpl;
import com.crud.springboot_base.support.CatalogItem;
import com.crud.springboot_base.support.CatalogItemDto;
import com.crud.springboot_base.support.CatalogItemRepository;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;

class ModelMapperAbsenceAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withClassLoader(new FilteredClassLoader(ModelMapper.class))
            .withConfiguration(AutoConfigurations.of(
                    ModelMapperConfig.class,
                    EntityMapperAutoConfiguration.class));

    @Test
    void startsWithoutModelMapperAndBacksOffModelMapperBeans() {
        contextRunner.withUserConfiguration(MapStructStyleConfiguration.class)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(ModelMapper.class);
                    assertThat(context).doesNotHaveBean(EntityMapperFactory.class);
                    assertThat(context).doesNotHaveBean(ModelMapperConfig.class);
                    assertThat(context).doesNotHaveBean(EntityMapperAutoConfiguration.class);
                    assertThat(context).hasSingleBean(CatalogItemMapStructStyleMapper.class);
                    assertThat(context).hasSingleBean(CatalogItemCrudService.class);
                    assertThat(context).hasSingleBean(CatalogItemCrudController.class);
                    assertThat(context).hasSingleBean(SingleDtoCatalogItemService.class);

                    CatalogItemCrudService service = context.getBean(CatalogItemCrudService.class);
                    assertThat(service.exposedModelMapper()).isNull();
                    assertThat(service.exposedCrudMapper())
                            .isSameAs(context.getBean(CatalogItemMapStructStyleMapper.class));

                    SingleDtoCatalogItemService singleDtoService =
                            context.getBean(SingleDtoCatalogItemService.class);
                    assertThat(singleDtoService.exposedEntityMapper())
                            .isSameAs(context.getBean(CatalogItemMapStructStyleMapper.class));
                });
    }

    @Test
    void startsWithoutModelMapperWhenNoCustomMapperIsRegistered() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).doesNotHaveBean(ModelMapper.class);
            assertThat(context).doesNotHaveBean(EntityMapperFactory.class);
        });
    }

    @Configuration
    static class MapStructStyleConfiguration {

        @Bean
        CatalogItemMapStructStyleMapper catalogItemMapStructStyleMapper() {
            return new CatalogItemMapStructStyleMapper();
        }

        @Bean
        CatalogItemCrudService catalogItemCrudService(CatalogItemRepository repository,
                                                      CatalogItemMapStructStyleMapper mapper) {
            return new CatalogItemCrudService(repository, mapper);
        }

        @Bean
        SingleDtoCatalogItemService singleDtoCatalogItemService(CatalogItemRepository repository,
                                                                CatalogItemMapStructStyleMapper mapper) {
            return new SingleDtoCatalogItemService(repository, mapper);
        }

        @Bean
        CatalogItemCrudController catalogItemCrudController(CatalogItemCrudService service) {
            return new CatalogItemCrudController(service);
        }

        @Bean
        CatalogItemRepository catalogItemRepository() {
            return org.mockito.Mockito.mock(CatalogItemRepository.class);
        }
    }

    /**
     * Hand-written mapper with the same shape as a MapStruct mapper generated with
     * {@code @Mapper(componentModel = "spring")} that implements {@link CrudEntityMapper}.
     */
    static class CatalogItemMapStructStyleMapper
            implements CrudEntityMapper<CatalogItem, CatalogItemDto, CatalogItemDto, CatalogItemDto>,
            EntityMapper<CatalogItem, CatalogItemDto> {

        @Override
        public CatalogItemDto toDto(CatalogItem entity) {
            if (entity == null) {
                return null;
            }
            return new CatalogItemDto(entity.getId(), entity.getName(), entity.getCategory());
        }

        @Override
        public CatalogItem toEntity(CatalogItemDto dto) {
            if (dto == null) {
                return null;
            }
            CatalogItem entity = new CatalogItem(dto.getName(), dto.getCategory());
            entity.setId(dto.getId());
            return entity;
        }

        @Override
        public void updateEntity(CatalogItemDto dto, CatalogItem entity) {
            if (dto == null || entity == null) {
                return;
            }
            entity.setName(dto.getName());
            entity.setCategory(dto.getCategory());
        }
    }

    static class CatalogItemCrudService
            extends BaseCrudServiceImpl<CatalogItem, CatalogItemDto, CatalogItemDto, CatalogItemDto, Long> {

        CatalogItemCrudService(CatalogItemRepository repository,
                               CrudEntityMapper<CatalogItem, CatalogItemDto, CatalogItemDto, CatalogItemDto> mapper) {
            super(repository, mapper, CatalogItem.class, CatalogItemDto.class);
        }

        Object exposedModelMapper() {
            return mapper;
        }

        CrudEntityMapper<CatalogItem, CatalogItemDto, CatalogItemDto, CatalogItemDto> exposedCrudMapper() {
            return crudMapper;
        }
    }

    static class SingleDtoCatalogItemService extends BaseServiceImpl<CatalogItem, CatalogItemDto, Long> {
        SingleDtoCatalogItemService(CatalogItemRepository repository, EntityMapper<CatalogItem, CatalogItemDto> mapper) {
            super(repository, mapper, CatalogItem.class, CatalogItemDto.class);
        }

        EntityMapper<CatalogItem, CatalogItemDto> exposedEntityMapper() {
            return entityMapper;
        }
    }

    @RestController
    @RequestMapping("/api/catalog-items")
    static class CatalogItemCrudController
            extends BaseCrudController<CatalogItemDto, CatalogItemDto, CatalogItemDto, Long> {

        CatalogItemCrudController(CatalogItemCrudService service) {
            super(service);
        }
    }
}
