package com.crud.springboot_base.config;

import com.crud.springboot_base.web.CrudProblemDetailExceptionHandler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Registers {@link CrudProblemDetailExceptionHandler} for RFC 9457 responses.
 *
 * <p>Enabled by default. Set {@code springboot-base.problem-details.enabled=false}
 * to opt out. The handler bean backs off when the application already defines a
 * {@link CrudProblemDetailExceptionHandler}. A different custom advice, including
 * one from {@code spring-error-suite}, keeps precedence because this handler is
 * ordered at the lowest precedence.
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({ProblemDetail.class, RestControllerAdvice.class})
@ConditionalOnProperty(
        prefix = "springboot-base.problem-details",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class ProblemDetailAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public CrudProblemDetailExceptionHandler crudProblemDetailExceptionHandler() {
        return new CrudProblemDetailExceptionHandler();
    }
}
