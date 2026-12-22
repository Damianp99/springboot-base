package com.crud.springboot_base.services.impl;

import com.crud.springboot_base.mapper.EntityMapper;
import com.crud.springboot_base.repository.BaseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BaseServiceImplSpecificationTest {

    @Mock
    private BaseRepository<TestEntity, Long> specificationRepository;

    @Mock
    private JpaRepository<TestEntity, Long> plainRepository;

    private SpecificationService specificationService;
    private PlainRepositoryService plainRepositoryService;

    @BeforeEach
    void setUp() {
        EntityMapper<TestEntity, TestDto> mapper = new TestMapper();
        specificationService = new SpecificationService(specificationRepository, mapper);
        plainRepositoryService = new PlainRepositoryService(plainRepository, mapper);
    }

    @Nested
    @DisplayName("findAll(spec, pageable)")
    class FindAllWithSpecification {

        @Test
        void mapsFilteredPageThroughEntityMapper() {
            TestEntity first = new TestEntity(1L, "alpha");
            TestEntity second = new TestEntity(2L, "beta");
            PageRequest pageable = PageRequest.of(0, 2);
            Specification<TestEntity> spec = (root, query, cb) -> cb.equal(root.get("name"), "alpha");
            when(specificationRepository.findAll(same(spec), eq(pageable)))
                    .thenReturn(new PageImpl<>(List.of(first, second), pageable, 2));

            Page<TestDto> result = specificationService.findAll(spec, pageable);

            assertThat(result.getTotalElements()).isEqualTo(2);
            assertThat(result.getContent()).extracting(TestDto::name).containsExactly("alpha", "beta");
            verify(specificationRepository).findAll(same(spec), eq(pageable));
        }

        @Test
        void acceptsNullSpecificationAndDelegatesToRepository() {
            PageRequest pageable = PageRequest.of(0, 10);
            when(specificationRepository.findAll((Specification<TestEntity>) isNull(), eq(pageable)))
                    .thenReturn(new PageImpl<>(List.of(), pageable, 0));

            Page<TestDto> result = specificationService.findAll(null, pageable);

            assertThat(result.getContent()).isEmpty();
            verify(specificationRepository).findAll((Specification<TestEntity>) isNull(), eq(pageable));
        }

        @Test
        void whenRepositoryDoesNotSupportSpecifications_thenThrowsIllegalState() {
            Specification<TestEntity> spec = (root, query, cb) -> cb.conjunction();

            assertThatThrownBy(() -> plainRepositoryService.findAll(spec, PageRequest.of(0, 5)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("JpaSpecificationExecutor")
                    .hasMessageContaining("BaseRepository");
        }
    }

    @Nested
    @DisplayName("count(spec)")
    class CountWithSpecification {

        @Test
        void returnsRepositoryCount() {
            Specification<TestEntity> spec = (root, query, cb) -> cb.equal(root.get("name"), "alpha");
            when(specificationRepository.count(same(spec))).thenReturn(4L);

            long result = specificationService.count(spec);

            assertThat(result).isEqualTo(4L);
            verify(specificationRepository).count(same(spec));
        }

        @Test
        void whenRepositoryDoesNotSupportSpecifications_thenThrowsIllegalState() {
            Specification<TestEntity> spec = (root, query, cb) -> cb.conjunction();

            assertThatThrownBy(() -> plainRepositoryService.count(spec))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("JpaSpecificationExecutor");
        }
    }

    @Nested
    @DisplayName("findAll(pageable) compatibility")
    class UnfilteredFindAllCompatibility {

        @Test
        void plainJpaRepositoryStillServesUnfilteredPages() {
            TestEntity entity = new TestEntity(9L, "legacy");
            PageRequest pageable = PageRequest.of(0, 1);
            when(plainRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(entity), pageable, 1));

            Page<TestDto> result = plainRepositoryService.findAll(pageable);

            assertThat(result.getTotalElements()).isEqualTo(1);
            assertThat(result.getContent()).extracting(TestDto::name).containsExactly("legacy");
        }
    }

    private static class SpecificationService extends BaseServiceImpl<TestEntity, TestDto, Long> {
        private SpecificationService(BaseRepository<TestEntity, Long> repository,
                                     EntityMapper<TestEntity, TestDto> mapper) {
            super(repository, mapper, TestEntity.class, TestDto.class);
        }
    }

    private static class PlainRepositoryService extends BaseServiceImpl<TestEntity, TestDto, Long> {
        private PlainRepositoryService(JpaRepository<TestEntity, Long> repository,
                                       EntityMapper<TestEntity, TestDto> mapper) {
            super(repository, mapper, TestEntity.class, TestDto.class);
        }
    }

    private static class TestMapper implements EntityMapper<TestEntity, TestDto> {
        @Override
        public TestDto toDto(TestEntity entity) {
            return entity == null ? null : new TestDto(entity.id(), entity.name());
        }

        @Override
        public TestEntity toEntity(TestDto dto) {
            return dto == null ? null : new TestEntity(dto.id(), dto.name());
        }

        @Override
        public void updateEntity(TestDto dto, TestEntity entity) {
            // not required for specification tests
        }
    }

    private record TestEntity(Long id, String name) {
    }

    private record TestDto(Long id, String name) {
    }
}
