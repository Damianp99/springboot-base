package com.crud.springboot_base.config;

import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * Registers the default {@link ModelMapper} bean when ModelMapper is on the classpath.
 *
 * <p>ModelMapper is an optional dependency. This auto-configuration backs off when
 * {@link ModelMapper} is absent, so applications can start with MapStruct or any
 * other {@code EntityMapper} implementation.
 */
@AutoConfiguration
@ConditionalOnClass(ModelMapper.class)
public class ModelMapperConfig {

    @Bean
    @ConditionalOnMissingBean(ModelMapper.class)
    public ModelMapper modelMapper() {
        ModelMapper mm = new ModelMapper();
        mm.getConfiguration()
                .setFieldMatchingEnabled(true)
                .setFieldAccessLevel(org.modelmapper.config.Configuration.AccessLevel.PRIVATE)
                .setMatchingStrategy(MatchingStrategies.STRICT);
        return mm;
    }
}
