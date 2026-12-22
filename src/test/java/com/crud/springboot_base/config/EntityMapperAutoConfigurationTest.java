package com.crud.springboot_base.config;

import com.crud.springboot_base.mapper.EntityMapper;
import com.crud.springboot_base.mapper.EntityMapperFactory;
import com.crud.springboot_base.mapper.ModelMapperEntityMapperFactory;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class EntityMapperAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ModelMapperConfig.class, EntityMapperAutoConfiguration.class));

    @Test
    void createsModelMapperBackedFactoryWhenMissing() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(ModelMapper.class);
            assertThat(context).hasSingleBean(EntityMapperFactory.class);
            assertThat(context.getBean(EntityMapperFactory.class)).isInstanceOf(ModelMapperEntityMapperFactory.class);

            ModelMapperEntityMapperFactory factory =
                    (ModelMapperEntityMapperFactory) context.getBean(EntityMapperFactory.class);
            assertThat(factory.getModelMapper()).isSameAs(context.getBean(ModelMapper.class));
        });
    }

    @Test
    void backsOffWhenConsumerProvidesEntityMapperFactory() {
        contextRunner.withUserConfiguration(CustomFactoryConfiguration.class)
                .run(context -> {
                    assertThat(context).hasSingleBean(EntityMapperFactory.class);
                    assertThat(context.getBean(EntityMapperFactory.class))
                            .isSameAs(context.getBean(CustomFactoryConfiguration.class).customFactory);
                    assertThat(context.getBean(EntityMapperFactory.class))
                            .isNotInstanceOf(ModelMapperEntityMapperFactory.class);
                });
    }

    @Test
    void usesConsumerProvidedModelMapperWhenCreatingDefaultFactory() {
        ModelMapper custom = new ModelMapper();

        contextRunner.withBean(ModelMapper.class, () -> custom)
                .run(context -> {
                    assertThat(context.getBean(ModelMapper.class)).isSameAs(custom);
                    ModelMapperEntityMapperFactory factory =
                            (ModelMapperEntityMapperFactory) context.getBean(EntityMapperFactory.class);
                    assertThat(factory.getModelMapper()).isSameAs(custom);
                });
    }

    @Test
    void skipsFactoryWhenModelMapperBeanIsAbsent() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(EntityMapperAutoConfiguration.class))
                .run(context -> assertThat(context).doesNotHaveBean(EntityMapperFactory.class));
    }

    @Configuration
    static class CustomFactoryConfiguration {
        private final EntityMapperFactory customFactory = new EntityMapperFactory() {
            @Override
            public <E, D> EntityMapper<E, D> create(Class<E> entityClass, Class<D> dtoClass) {
                throw new UnsupportedOperationException("custom factory");
            }
        };

        @Bean
        EntityMapperFactory entityMapperFactory() {
            return customFactory;
        }
    }
}
