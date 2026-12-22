package com.crud.springboot_base.entity;

import com.crud.springboot_base.support.CatalogItem;
import com.crud.springboot_base.support.CatalogItemRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Entities that do not extend {@link BaseAuditableEntity} must keep working
 * without JPA auditing enabled.
 */
@DataJpaTest
class PlainEntityCompatibilityTest {

    @Autowired
    private CatalogItemRepository repository;

    @Test
    @DisplayName("plain entities persist without auditing configuration")
    void plainEntityPersistsWithoutAuditing() {
        CatalogItem saved = repository.saveAndFlush(new CatalogItem("Desk", "furniture"));

        assertThat(saved.getId()).isNotNull();
        assertThat(repository.findById(saved.getId()))
                .isPresent()
                .get()
                .extracting(CatalogItem::getName, CatalogItem::getCategory)
                .containsExactly("Desk", "furniture");
    }
}
