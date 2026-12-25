package com.crud.springboot_base.config;

import com.crud.springboot_base.web.CrudProblemDetailExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import static org.assertj.core.api.Assertions.assertThat;

class ProblemDetailAutoConfigurationTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ProblemDetailAutoConfiguration.class));

    @Test
    void registersHandlerByDefault() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(CrudProblemDetailExceptionHandler.class);
        });
    }

    @Test
    void registersHandlerWhenPropertyIsTrue() {
        contextRunner.withPropertyValues("springboot-base.problem-details.enabled=true")
                .run(context -> assertThat(context).hasSingleBean(CrudProblemDetailExceptionHandler.class));
    }

    @Test
    void backsOffWhenPropertyDisablesProblemDetails() {
        contextRunner.withPropertyValues("springboot-base.problem-details.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(CrudProblemDetailExceptionHandler.class));
    }

    @Test
    void backsOffWhenApplicationProvidesHandlerBean() {
        contextRunner.withUserConfiguration(CustomHandlerConfiguration.class)
                .run(context -> {
                    assertThat(context).hasSingleBean(CrudProblemDetailExceptionHandler.class);
                    assertThat(context.getBean(CrudProblemDetailExceptionHandler.class))
                            .isSameAs(context.getBean(CustomHandlerConfiguration.class).custom);
                });
    }

    @Test
    void leavesCustomApplicationAdviceInPlace() {
        contextRunner.withUserConfiguration(CustomAdviceConfiguration.class)
                .run(context -> {
                    assertThat(context).hasBean("customAdvice");
                    assertThat(context).hasSingleBean(CrudProblemDetailExceptionHandler.class);
                });
    }

    @Configuration
    static class CustomHandlerConfiguration {
        final CrudProblemDetailExceptionHandler custom = new CrudProblemDetailExceptionHandler();

        @Bean
        CrudProblemDetailExceptionHandler crudProblemDetailExceptionHandler() {
            return custom;
        }
    }

    @Configuration
    static class CustomAdviceConfiguration {
        @Bean
        CustomAdvice customAdvice() {
            return new CustomAdvice();
        }

        @RestControllerAdvice
        static class CustomAdvice {
        }
    }
}
