package com.crud.springboot_base.services.impl;

import com.crud.springboot_base.mapper.EntityMapper;
import com.crud.springboot_base.repository.SoftDeleteSpecifications;
import com.crud.springboot_base.services.BaseCrudService;
import com.crud.springboot_base.support.CatalogItem;
import com.crud.springboot_base.support.CatalogItemDto;
import com.crud.springboot_base.support.CatalogItemRepository;
import com.crud.springboot_base.support.MutableDateTimeProvider;
import com.crud.springboot_base.support.SoftDeletableItem;
import com.crud.springboot_base.support.SoftDeletableItemDto;
import com.crud.springboot_base.support.SoftDeletableItemRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class BaseCrudServiceImplSoftDeleteJpaTest {

    private static final Instant DELETED_AT = Instant.parse("2026-06-10T12:00:00Z");
    private static final PageRequest ALL_BY_NAME = PageRequest.of(0, 10, Sort.by("name").ascending());
    private static final Specification<SoftDeletableItem> ELECTRONICS =
            (root, query, cb) -> cb.equal(root.get("category"), "electronics");

    @Autowired
    private SoftDeletableItemRepository repository;

    @Autowired
    private CatalogItemRepository catalogRepository;

    @Autowired
    private EntityManager entityManager;

    private SoftDeletableItemService service;
    private Long laptopId;
    private Long phoneId;
    private Long novelId;

    @BeforeEach
    void setUp() {
        laptopId = repository.save(new SoftDeletableItem("Laptop", "electronics")).getId();
        phoneId = repository.save(new SoftDeletableItem("Phone", "electronics")).getId();
        novelId = repository.save(new SoftDeletableItem("Novel", "books")).getId();
        repository.flush();
        service = new SoftDeletableItemService(repository);
    }

    @Test
    @DisplayName("deleteById keeps the row on the database and marks deletedAt")
    void deleteByIdSoftDeletesRow() {
        MutableDateTimeProvider clock = new MutableDateTimeProvider();
        clock.setCurrent(DELETED_AT);
        service.setDateTimeProvider(clock);

        service.deleteById(laptopId);
        flushAndClear();

        SoftDeletableItem stored = repository.findById(laptopId).orElseThrow();
        assertThat(repository.count()).isEqualTo(3);
        assertThat(stored.getDeletedAt()).isEqualTo(DELETED_AT);
        assertThat(stored.getDeletedBy()).isNull();
        assertThat(stored.isDeleted()).isTrue();
        assertThat(service.events).containsExactly("beforeDelete:" + laptopId, "afterDelete:" + laptopId);
    }

    @Test
    @DisplayName("deleteById records deletedBy when an AuditorAware is configured")
    void deleteByIdRecordsAuditor() {
        service.setAuditorAware(() -> Optional.of("auditor-1"));

        Instant before = Instant.now();
        service.deleteById(phoneId);
        flushAndClear();

        SoftDeletableItem stored = repository.findById(phoneId).orElseThrow();
        assertThat(stored.getDeletedBy()).isEqualTo("auditor-1");
        assertThat(stored.getDeletedAt()).isAfterOrEqualTo(before);
    }

    @Test
    @DisplayName("deleteById leaves deletedBy null when the AuditorAware has no current auditor")
    void deleteByIdWithEmptyAuditor() {
        service.setAuditorAware(Optional::empty);
        MutableDateTimeProvider emptyClock = new MutableDateTimeProvider() {
            @Override
            public Optional<java.time.temporal.TemporalAccessor> getNow() {
                return Optional.empty();
            }
        };
        service.setDateTimeProvider(emptyClock);

        service.deleteById(phoneId);
        flushAndClear();

        SoftDeletableItem stored = repository.findById(phoneId).orElseThrow();
        assertThat(stored.getDeletedBy()).isNull();
        assertThat(stored.getDeletedAt()).isNotNull();
    }

    @Test
    @DisplayName("soft-deleted rows disappear from findById, findAll, specification queries, and count")
    void softDeletedRowsAreHiddenFromReads() {
        service.deleteById(laptopId);
        flushAndClear();

        assertThat(service.findById(laptopId)).isEmpty();
        assertThat(service.findById(phoneId)).isPresent();

        Page<SoftDeletableItemDto> all = service.findAll(ALL_BY_NAME);
        assertThat(all.getTotalElements()).isEqualTo(2);
        assertThat(all.getContent()).extracting(SoftDeletableItemDto::getName).containsExactly("Novel", "Phone");

        Page<SoftDeletableItemDto> electronics = service.findAll(ELECTRONICS, ALL_BY_NAME);
        assertThat(electronics.getTotalElements()).isEqualTo(1);
        assertThat(electronics.getContent()).extracting(SoftDeletableItemDto::getName).containsExactly("Phone");

        Page<SoftDeletableItemDto> unfilteredSpec = service.findAll(null, ALL_BY_NAME);
        assertThat(unfilteredSpec.getTotalElements()).isEqualTo(2);

        assertThat(service.count(ELECTRONICS)).isEqualTo(1L);
        assertThat(service.count(null)).isEqualTo(2L);
    }

    @Test
    @DisplayName("update and patch on a soft-deleted row behave as not found")
    void updateAndPatchOnSoftDeletedRowAreNotFound() {
        service.deleteById(novelId);
        flushAndClear();

        SoftDeletableItemDto dto = new SoftDeletableItemDto(novelId, "Changed", "books");
        assertThatThrownBy(() -> service.update(novelId, dto))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("ID not found: " + novelId);
        assertThatThrownBy(() -> service.patch(novelId, dto))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("ID not found: " + novelId);
        assertThatThrownBy(() -> service.deleteById(novelId))
                .isInstanceOf(EntityNotFoundException.class);

        SoftDeletableItem stored = repository.findById(novelId).orElseThrow();
        assertThat(stored.getName()).isEqualTo("Novel");
    }

    @Test
    @DisplayName("update and patch still work on active soft-deletable rows")
    void updateAndPatchOnActiveRow() {
        SoftDeletableItemDto updated = service.update(laptopId, new SoftDeletableItemDto(laptopId, "Laptop Pro", "electronics"));
        SoftDeletableItemDto patched = service.patch(phoneId, new SoftDeletableItemDto(null, "Phone X", null));

        assertThat(updated.getName()).isEqualTo("Laptop Pro");
        assertThat(patched.getName()).isEqualTo("Phone X");
        assertThat(patched.getCategory()).isEqualTo("electronics");
    }

    @Test
    @DisplayName("restore clears deletion fields and makes the row visible again")
    void restoreMakesRowVisibleAgain() {
        service.setAuditorAware(() -> Optional.of("auditor-1"));
        service.deleteById(laptopId);
        flushAndClear();
        assertThat(service.findById(laptopId)).isEmpty();

        SoftDeletableItemDto restored = service.restore(laptopId);
        flushAndClear();

        assertThat(restored.getId()).isEqualTo(laptopId);
        assertThat(restored.getName()).isEqualTo("Laptop");
        SoftDeletableItem stored = repository.findById(laptopId).orElseThrow();
        assertThat(stored.getDeletedAt()).isNull();
        assertThat(stored.getDeletedBy()).isNull();
        assertThat(service.findById(laptopId)).isPresent();
        assertThat(service.findAll(ALL_BY_NAME).getTotalElements()).isEqualTo(3);
        assertThat(service.findAll(ELECTRONICS, ALL_BY_NAME).getTotalElements()).isEqualTo(2);
    }

    @Test
    @DisplayName("restore of a missing id raises EntityNotFoundException")
    void restoreMissingIdIsNotFound() {
        assertThatThrownBy(() -> service.restore(999_999L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("ID not found: 999999");
    }

    @Test
    @DisplayName("hardDelete physically removes active and soft-deleted rows")
    void hardDeleteRemovesRowsPhysically() {
        service.deleteById(laptopId);
        flushAndClear();

        service.hardDelete(laptopId);
        service.hardDelete(phoneId);
        flushAndClear();

        assertThat(repository.findById(laptopId)).isEmpty();
        assertThat(repository.findById(phoneId)).isEmpty();
        assertThat(repository.count()).isEqualTo(1);
        assertThat(service.events).endsWith(
                "beforeDelete:" + laptopId, "afterDelete:" + laptopId,
                "beforeDelete:" + phoneId, "afterDelete:" + phoneId);

        assertThatThrownBy(() -> service.hardDelete(laptopId))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    @DisplayName("onlyDeleted specification lists soft-deleted rows")
    void onlyDeletedSpecificationListsDeletedRows() {
        service.deleteById(novelId);
        flushAndClear();

        assertThat(repository.findAll(SoftDeleteSpecifications.<SoftDeletableItem>onlyDeleted()))
                .extracting(SoftDeletableItem::getName)
                .containsExactly("Novel");
        assertThat(repository.findAll(SoftDeleteSpecifications.<SoftDeletableItem>notDeleted()))
                .extracting(SoftDeletableItem::getName)
                .containsExactlyInAnyOrder("Laptop", "Phone");
    }

    @Test
    @DisplayName("entities that do not implement SoftDeletable keep physical deletion")
    void plainEntitiesKeepPhysicalDeletion() {
        Long id = catalogRepository.save(new CatalogItem("Tablet", "electronics")).getId();
        catalogRepository.flush();
        CatalogItemService catalogService = new CatalogItemService(catalogRepository);

        assertThat(catalogService.isSoftDeleteEnabled()).isFalse();
        catalogService.deleteById(id);
        catalogRepository.flush();

        assertThat(catalogRepository.findById(id)).isEmpty();
        assertThat(catalogService.findAll(PageRequest.of(0, 10)).getTotalElements())
                .isEqualTo(catalogRepository.count());
        assertThatThrownBy(() -> catalogService.deleteById(id))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    @DisplayName("restore on an entity that is not soft-deletable is unsupported")
    void restoreOnPlainEntityIsUnsupported() {
        CatalogItemService catalogService = new CatalogItemService(catalogRepository);
        Long id = catalogRepository.save(new CatalogItem("Tablet", "electronics")).getId();

        assertThatThrownBy(() -> catalogService.restore(id))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("SoftDeletable");

        catalogService.hardDelete(id);
        catalogRepository.flush();
        assertThat(catalogRepository.findById(id)).isEmpty();
    }

    @Test
    @DisplayName("default restore and hardDelete on a custom BaseCrudService are unsupported")
    void interfaceDefaultsAreUnsupported() {
        BaseCrudService<String, String, String, Long> custom = new BaseCrudService<>() {
            @Override
            public Page<String> findAll(org.springframework.data.domain.Pageable pageable) {
                return Page.empty();
            }

            @Override
            public Page<String> findAll(Specification<?> spec, org.springframework.data.domain.Pageable pageable) {
                return Page.empty();
            }

            @Override
            public long count(Specification<?> spec) {
                return 0;
            }

            @Override
            public Optional<String> findById(Long id) {
                return Optional.empty();
            }

            @Override
            public String save(String dto) {
                return dto;
            }

            @Override
            public String update(Long id, String dto) {
                return dto;
            }

            @Override
            public void deleteById(Long id) {
                // no-op
            }
        };

        assertThatThrownBy(() -> custom.restore(1L)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> custom.hardDelete(1L)).isInstanceOf(UnsupportedOperationException.class);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private static class SoftDeletableItemService extends BaseServiceImpl<SoftDeletableItem, SoftDeletableItemDto, Long> {

        private final java.util.List<String> events = new java.util.ArrayList<>();

        private SoftDeletableItemService(SoftDeletableItemRepository repository) {
            super(repository, new SoftDeletableItemMapper(), SoftDeletableItem.class, SoftDeletableItemDto.class);
        }

        @Override
        protected void beforeDelete(Long id, SoftDeletableItem existingEntity) {
            events.add("beforeDelete:" + id);
        }

        @Override
        protected void afterDelete(Long id) {
            events.add("afterDelete:" + id);
        }
    }

    private static class SoftDeletableItemMapper implements EntityMapper<SoftDeletableItem, SoftDeletableItemDto> {
        @Override
        public SoftDeletableItemDto toDto(SoftDeletableItem entity) {
            if (entity == null) {
                return null;
            }
            return new SoftDeletableItemDto(entity.getId(), entity.getName(), entity.getCategory());
        }

        @Override
        public SoftDeletableItem toEntity(SoftDeletableItemDto dto) {
            if (dto == null) {
                return null;
            }
            SoftDeletableItem entity = new SoftDeletableItem(dto.getName(), dto.getCategory());
            entity.setId(dto.getId());
            return entity;
        }

        @Override
        public void updateEntity(SoftDeletableItemDto dto, SoftDeletableItem entity) {
            entity.setName(dto.getName());
            entity.setCategory(dto.getCategory());
        }
    }

    private static class CatalogItemService extends BaseServiceImpl<CatalogItem, CatalogItemDto, Long> {
        private CatalogItemService(CatalogItemRepository repository) {
            super(repository, new CatalogItemMapper(), CatalogItem.class, CatalogItemDto.class);
        }

        private boolean isSoftDeleteEnabled() {
            return isSoftDeletable();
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
