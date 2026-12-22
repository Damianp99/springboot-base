package com.crud.springboot_base.config;

import com.crud.springboot_base.support.AuditableItem;
import com.crud.springboot_base.support.AuditableItemRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.data.auditing.AuditingHandler;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "springboot-base.jpa.auditing.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:auditing-autoconfig;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class JpaAuditingAutoConfigurationTest {

    @Autowired
    private AuditableItemRepository repository;

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    @DisplayName("property opt-in enables auditing timestamps")
    void propertyEnablesAuditingTimestamps() {
        assertThat(applicationContext.getBeanNamesForType(AuditingHandler.class)).isNotEmpty();

        AuditableItem saved = repository.saveAndFlush(new AuditableItem("imported"));

        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(saved.getVersion()).isEqualTo(0L);
    }
}
