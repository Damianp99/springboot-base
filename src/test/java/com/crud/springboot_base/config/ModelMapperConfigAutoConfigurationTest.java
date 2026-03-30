package com.crud.springboot_base.config;

import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class ModelMapperConfigAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ModelMapperConfig.class));

    @Test
    void createsModelMapperWhenMissing() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(ModelMapper.class);
            ModelMapper mapper = context.getBean(ModelMapper.class);
            assertThat(mapper.getConfiguration().isFieldMatchingEnabled()).isTrue();
            assertThat(mapper.getConfiguration().getFieldAccessLevel())
                    .isEqualTo(org.modelmapper.config.Configuration.AccessLevel.PRIVATE);
            assertThat(mapper.getConfiguration().getMatchingStrategy()).isEqualTo(MatchingStrategies.STRICT);
        });
    }

    @Test
    void backsOffWhenConsumerProvidesModelMapper() {
        ModelMapper custom = new ModelMapper();

        contextRunner.withBean(ModelMapper.class, () -> custom)
                .run(context -> {
                    assertThat(context).hasSingleBean(ModelMapper.class);
                    assertThat(context.getBean(ModelMapper.class)).isSameAs(custom);
                });
    }
}
