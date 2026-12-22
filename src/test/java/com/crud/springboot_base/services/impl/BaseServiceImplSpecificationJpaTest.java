package com.crud.springboot_base.services.impl;

import com.crud.springboot_base.mapper.EntityMapper;
import com.crud.springboot_base.support.CatalogItem;
import com.crud.springboot_base.support.CatalogItemDto;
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
class BaseServiceImplSpecificationJpaTest {

    @Autowired
    private CatalogItemRepository repository;

    private CatalogItemService service;

    @BeforeEach
    void setUp() {
        repository.save(new CatalogItem("Laptop", "electronics"));
        repository.save(new CatalogItem("Phone", "electronics"));
        repository.save(new CatalogItem("Novel", "books"));
        repository.flush();
        service = new CatalogItemService(repository, new CatalogItemMapper());
    }

    @Test
    @DisplayName("service maps a filtered and paginated specification page to DTOs")
    void findAllWithSpecificationMapsDtoPage() {
        Specification<CatalogItem> electronics =
                (root, query, cb) -> cb.equal(root.get("category"), "electronics");

        Page<CatalogItemDto> page = service.findAll(
                electronics,
                PageRequest.of(0, 1, Sort.by("name").ascending()));

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().getFirst().getName()).isEqualTo("Laptop");
        assertThat(page.getContent().getFirst().getCategory()).isEqualTo("electronics");
        assertThat(service.count(electronics)).isEqualTo(2L);
    }

    @Test
    @DisplayName("unfiltered findAll(Pageable) still works with BaseRepository")
    void unfilteredFindAllRemainsCompatible() {
        Page<CatalogItemDto> page = service.findAll(PageRequest.of(0, 10, Sort.by("name")));

        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getContent()).extracting(CatalogItemDto::getName)
                .containsExactly("Laptop", "Novel", "Phone");
    }

    private static class CatalogItemService extends BaseServiceImpl<CatalogItem, CatalogItemDto, Long> {
        private CatalogItemService(CatalogItemRepository repository,
                                   EntityMapper<CatalogItem, CatalogItemDto> mapper) {
            super(repository, mapper, CatalogItem.class, CatalogItemDto.class);
        }
    }

    private static class CatalogItemMapper implements EntityMapper<CatalogItem, CatalogItemDto> {
        @Override
        public CatalogItemDto toDto(CatalogItem entity) {
            if (entity == null) {
                return null;
            }
            return new CatalogItemDto(entity.getId(), entity.getName(), entity.getCategory());
        }

        @Override
        public CatalogItem toEntity(CatalogItemDto dto) {
            if (dto == null) {
                return null;
            }
            CatalogItem entity = new CatalogItem(dto.getName(), dto.getCategory());
            entity.setId(dto.getId());
            return entity;
        }

        @Override
        public void updateEntity(CatalogItemDto dto, CatalogItem entity) {
            entity.setName(dto.getName());
            entity.setCategory(dto.getCategory());
        }
    }
}
