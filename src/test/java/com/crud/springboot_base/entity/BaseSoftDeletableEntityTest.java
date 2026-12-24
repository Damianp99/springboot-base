package com.crud.springboot_base.entity;

import com.crud.springboot_base.support.MutableDateTimeProvider;
import com.crud.springboot_base.support.SoftDeletableItem;
import com.crud.springboot_base.support.SoftDeletableItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(BaseSoftDeletableEntityTest.AuditingTestConfig.class)
class BaseSoftDeletableEntityTest {

    private static final Instant CREATED_AT = Instant.parse("2026-05-01T08:00:00Z");
    private static final Instant DELETED_AT = Instant.parse("2026-05-02T09:15:00Z");

    @Autowired
    private SoftDeletableItemRepository repository;

    @Autowired
    private MutableDateTimeProvider dateTimeProvider;

    @BeforeEach
    void resetClock() {
        dateTimeProvider.setCurrent(CREATED_AT);
    }

    @Test
    @DisplayName("new soft-deletable entity is active with null deletion fields")
    void newEntityIsNotDeleted() {
        SoftDeletableItem saved = repository.saveAndFlush(new SoftDeletableItem("draft", "docs"));

        assertThat(saved.isDeleted()).isFalse();
        assertThat(saved.getDeletedAt()).isNull();
        assertThat(saved.getDeletedBy()).isNull();
        assertThat(saved.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(saved.getUpdatedAt()).isEqualTo(CREATED_AT);
        assertThat(saved.getVersion()).isEqualTo(0L);
    }

    @Test
    @DisplayName("deletion fields are persisted and reloaded alongside auditing fields")
    void deletionFieldsArePersisted() {
        SoftDeletableItem saved = repository.saveAndFlush(new SoftDeletableItem("draft", "docs"));
        Long id = saved.getId();

        saved.setDeletedAt(DELETED_AT);
        saved.setDeletedBy("alice");
        repository.saveAndFlush(saved);
        repository.flush();

        SoftDeletableItem reloaded = repository.findById(id).orElseThrow();
        assertThat(reloaded.isDeleted()).isTrue();
        assertThat(reloaded.getDeletedAt()).isEqualTo(DELETED_AT);
        assertThat(reloaded.getDeletedBy()).isEqualTo("alice");
        assertThat(reloaded.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(reloaded.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("accessors round-trip deletion fields and inherited auditing fields")
    void accessorsRoundTripDeletionFields() {
        SoftDeletable entity = new SoftDeletableItem("fields", "docs");
        Instant created = Instant.parse("2026-04-01T00:00:00Z");

        entity.setDeletedAt(DELETED_AT);
        entity.setDeletedBy("bob");
        ((BaseAuditableEntity) entity).setCreatedAt(created);
        ((BaseAuditableEntity) entity).setVersion(3L);

        assertThat(entity.getDeletedAt()).isEqualTo(DELETED_AT);
        assertThat(entity.getDeletedBy()).isEqualTo("bob");
        assertThat(entity.isDeleted()).isTrue();
        assertThat(((BaseAuditableEntity) entity).getCreatedAt()).isEqualTo(created);
        assertThat(((BaseAuditableEntity) entity).getVersion()).isEqualTo(3L);

        entity.setDeletedAt(null);
        assertThat(entity.isDeleted()).isFalse();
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
