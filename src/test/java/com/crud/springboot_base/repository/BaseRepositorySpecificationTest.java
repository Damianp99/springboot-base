package com.crud.springboot_base.repository;

import com.crud.springboot_base.support.CatalogItem;
import com.crud.springboot_base.support.CatalogItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class BaseRepositorySpecificationTest {

    @Autowired
    private CatalogItemRepository repository;

    @BeforeEach
    void seedCatalog() {
        repository.save(new CatalogItem("Laptop", "electronics"));
        repository.save(new CatalogItem("Phone", "electronics"));
        repository.save(new CatalogItem("Novel", "books"));
        repository.save(new CatalogItem("Cookbook", "books"));
        repository.flush();
    }

    @Test
    @DisplayName("filters, paginates, and counts matching catalog items")
    void specificationFiltersPaginationAndCount() {
        Specification<CatalogItem> electronics =
                (root, query, cb) -> cb.equal(root.get("category"), "electronics");

        Page<CatalogItem> firstPage = repository.findAll(
                electronics,
                PageRequest.of(0, 1, Sort.by("name").ascending()));

        assertThat(firstPage.getTotalElements()).isEqualTo(2);
        assertThat(firstPage.getTotalPages()).isEqualTo(2);
        assertThat(firstPage.getContent()).extracting(CatalogItem::getName).containsExactly("Laptop");
        assertThat(repository.count(electronics)).isEqualTo(2L);
    }

    @Test
    @DisplayName("null specification matches every row and keeps unfiltered findAll working")
    void nullSpecificationAndUnfilteredFindAllRemainCompatible() {
        Page<CatalogItem> unfiltered = repository.findAll(PageRequest.of(0, 10, Sort.by("name")));
        Page<CatalogItem> nullSpec = repository.findAll((Specification<CatalogItem>) null, PageRequest.of(0, 10));

        assertThat(unfiltered.getTotalElements()).isEqualTo(4);
        assertThat(unfiltered.getContent()).extracting(CatalogItem::getName)
                .containsExactly("Cookbook", "Laptop", "Novel", "Phone");
        assertThat(nullSpec.getTotalElements()).isEqualTo(4);
        assertThat(repository.count()).isEqualTo(4L);
        assertThat(repository.count((Specification<CatalogItem>) null)).isEqualTo(4L);
    }
}
