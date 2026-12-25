package com.crud.springboot_base.config;

import com.crud.springboot_base.mapper.EntityMapperFactory;
import com.crud.springboot_base.mapper.ModelMapperEntityMapperFactory;
import org.modelmapper.ModelMapper;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * Registers the default ModelMapper-backed {@link EntityMapperFactory}.
 *
 * <p>The factory backs off when the consumer already provides an
 * {@link EntityMapperFactory} bean, which keeps MapStruct or custom factories
 * in full control of mapping.
 *
 * <p>It also backs off when {@link ModelMapper} is not on the classpath, because
 * ModelMapper is optional.
 */
@AutoConfiguration(after = ModelMapperConfig.class)
@ConditionalOnClass(ModelMapper.class)
public class EntityMapperAutoConfiguration {

    @Bean
    @ConditionalOnBean(ModelMapper.class)
    @ConditionalOnMissingBean(EntityMapperFactory.class)
    public EntityMapperFactory entityMapperFactory(ModelMapper modelMapper) {
        return new ModelMapperEntityMapperFactory(modelMapper);
    }
}
