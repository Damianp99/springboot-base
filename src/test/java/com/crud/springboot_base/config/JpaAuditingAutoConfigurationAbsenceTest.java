package com.crud.springboot_base.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.data.auditing.AuditingHandler;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auditing-default;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class JpaAuditingAutoConfigurationAbsenceTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    @DisplayName("JPA auditing stays disabled unless the consumer opts in")
    void auditingHandlerIsAbsentByDefault() {
        assertThat(applicationContext.getBeanNamesForType(AuditingHandler.class)).isEmpty();
        assertThat(applicationContext.getBeanNamesForType(JpaAuditingAutoConfiguration.class)).isEmpty();
    }
}
