package com.crud.springboot_base.config;

import jakarta.persistence.EntityManagerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Opt-in auto-configuration that enables Spring Data JPA auditing.
 *
 * <p>Auditing stays disabled unless the consumer sets
 * {@code springboot-base.jpa.auditing.enabled=true}. Consumers can also declare
 * {@code @EnableJpaAuditing} on their own configuration. Leaving the default off
 * keeps slice tests such as {@code @WebMvcTest} free of auditing infrastructure.
 */
@AutoConfiguration(after = HibernateJpaAutoConfiguration.class)
@ConditionalOnClass({EnableJpaAuditing.class, EntityManagerFactory.class})
@ConditionalOnBean(EntityManagerFactory.class)
@ConditionalOnProperty(prefix = "springboot-base.jpa.auditing", name = "enabled", havingValue = "true")
@EnableJpaAuditing
public class JpaAuditingAutoConfiguration {
}
