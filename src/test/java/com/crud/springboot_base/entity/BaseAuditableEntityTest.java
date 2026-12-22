package com.crud.springboot_base.entity;

import com.crud.springboot_base.support.AuditableItem;
import com.crud.springboot_base.support.AuditableItemRepository;
import com.crud.springboot_base.support.MutableDateTimeProvider;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(BaseAuditableEntityTest.AuditingTestConfig.class)
class BaseAuditableEntityTest {

    private static final Instant CREATED_AT = Instant.parse("2026-03-01T10:00:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-03-01T11:30:00Z");

    @Autowired
    private AuditableItemRepository repository;

    @Autowired
    private MutableDateTimeProvider dateTimeProvider;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void resetClock() {
        dateTimeProvider.setCurrent(CREATED_AT);
    }

    @Test
    @DisplayName("persist populates createdAt, updatedAt, and initial version")
    void persistSetsAuditingTimestampsAndInitialVersion() {
        AuditableItem saved = repository.saveAndFlush(new AuditableItem("draft"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(saved.getUpdatedAt()).isEqualTo(CREATED_AT);
        assertThat(saved.getVersion()).isEqualTo(0L);
    }

    @Test
    @DisplayName("update advances updatedAt, keeps createdAt, and increments version")
    void updateAdvancesTimestampAndVersion() {
        AuditableItem saved = repository.saveAndFlush(new AuditableItem("draft"));
        dateTimeProvider.setCurrent(UPDATED_AT);

        saved.setName("published");
        AuditableItem updated = repository.saveAndFlush(saved);

        assertThat(updated.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(updated.getUpdatedAt()).isEqualTo(UPDATED_AT);
        assertThat(updated.getVersion()).isEqualTo(1L);
        assertThat(updated.getName()).isEqualTo("published");
    }

    @Test
    @DisplayName("stale update raises ObjectOptimisticLockingFailureException")
    void staleUpdateFailsOptimisticLocking() {
        AuditableItem persisted = repository.saveAndFlush(new AuditableItem("original"));
        Long id = persisted.getId();
        entityManager.clear();

        AuditableItem stale = repository.findById(id).orElseThrow();
        entityManager.detach(stale);

        AuditableItem winner = repository.findById(id).orElseThrow();
        winner.setName("winner");
        repository.saveAndFlush(winner);

        stale.setName("stale");
        assertThatThrownBy(() -> repository.saveAndFlush(stale))
                .isInstanceOfAny(ObjectOptimisticLockingFailureException.class, OptimisticLockingFailureException.class);
    }

    @Test
    @DisplayName("accessors round-trip auditing fields")
    void accessorsRoundTripAuditingFields() {
        BaseAuditableEntity entity = new AuditableItem("fields");
        Instant created = Instant.parse("2026-04-01T00:00:00Z");
        Instant updated = Instant.parse("2026-04-02T00:00:00Z");

        entity.setCreatedAt(created);
        entity.setUpdatedAt(updated);
        entity.setVersion(7L);

        assertThat(entity.getCreatedAt()).isEqualTo(created);
        assertThat(entity.getUpdatedAt()).isEqualTo(updated);
        assertThat(entity.getVersion()).isEqualTo(7L);
    }

    @TestConfiguration
    @EnableJpaAuditing(dateTimeProviderRef = "mutableDateTimeProvider")
    static class AuditingTestConfig {

        @Bean
        MutableDateTimeProvider mutableDateTimeProvider() {
            return new MutableDateTimeProvider();
        }
    }
}
