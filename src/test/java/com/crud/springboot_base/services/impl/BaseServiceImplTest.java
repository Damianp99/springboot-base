package com.crud.springboot_base.services.impl;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.crud.springboot_base.mapper.ModelMapperEntityMapper;
import org.modelmapper.ModelMapper;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BaseServiceImplTest {

    @Mock
    private JpaRepository<TestEntity, Long> repository;

    @Mock
    private JpaRepository<FieldOnlyEntity, Long> fieldOnlyRepository;

    @Mock
    private ModelMapper mapper;

    private TestService service;
    private FieldOnlyService fieldOnlyService;

    @BeforeEach
    void setUp() {
        service = new TestService(repository, new ModelMapperEntityMapper<>(mapper, TestEntity.class, TestDto.class));
        fieldOnlyService = new FieldOnlyService(fieldOnlyRepository,
                new ModelMapperEntityMapper<>(mapper, FieldOnlyEntity.class, TestDto.class));
    }

    @Nested
    @DisplayName("update(id, dto)")
    class UpdateBehavior {

        @Test
        void whenEntityMissing_thenThrowsEntityNotFoundWithCanonicalMessage() {
            when(repository.findById(1L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(1L, new TestDto(1L, "ignored")))
                    .isInstanceOf(EntityNotFoundException.class)
                    .hasMessage("ID not found: 1");
            verify(repository, never()).save(any());
        }

        @Test
        void whenDtoHasDifferentId_thenPathIdRemainsCanonical() {
            TestEntity existing = new TestEntity(1L, "before");
            TestDto dto = new TestDto(99L, "after");

            when(repository.findById(1L)).thenReturn(Optional.of(existing));
            stubMapperOverwritesEntityWithDto(dto, existing);
            when(repository.save(same(existing))).thenReturn(existing);
            stubEntityToDtoMapping(existing);

            TestDto result = service.update(1L, dto);

            assertThat(existing.getId()).isEqualTo(1L);
            assertThat(existing.getName()).isEqualTo("after");
            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getName()).isEqualTo("after");
            verify(repository).save(same(existing));
        }

        @Test
        void whenDtoIdIsNull_thenEntityIdentityIsPreserved() {
            TestEntity existing = new TestEntity(1L, "before");
            TestDto dto = new TestDto(null, "after-null-id");

            when(repository.findById(1L)).thenReturn(Optional.of(existing));
            stubMapperOverwritesEntityWithDto(dto, existing);
            when(repository.save(same(existing))).thenReturn(existing);
            stubEntityToDtoMapping(existing);

            TestDto result = service.update(1L, dto);

            assertThat(existing.getId()).isEqualTo(1L);
            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getName()).isEqualTo("after-null-id");
        }

        @Test
        void whenDtoHasNullFields_thenExistingEntityInstanceIsStillSaved() {
            TestEntity existing = new TestEntity(1L, "before");
            TestDto dto = new TestDto(77L, null);

            when(repository.findById(1L)).thenReturn(Optional.of(existing));
            stubMapperOverwritesEntityWithDto(dto, existing);
            when(repository.save(same(existing))).thenReturn(existing);
            stubEntityToDtoMapping(existing);

            TestDto result = service.update(1L, dto);

            assertThat(existing.getId()).isEqualTo(1L);
            assertThat(existing.getName()).isNull();
            assertThat(result.getId()).isEqualTo(1L);
            verify(repository).save(same(existing));
        }

        @Test
        void whenEntityHasNoWritableIdProperty_thenReflectionFallbackKeepsCanonicalId() {
            FieldOnlyEntity existing = new FieldOnlyEntity(1L, "before");
            TestDto dto = new TestDto(55L, "after");

            when(fieldOnlyRepository.findById(1L)).thenReturn(Optional.of(existing));
            doAnswer(invocation -> {
                TestDto source = invocation.getArgument(0);
                FieldOnlyEntity target = invocation.getArgument(1);
                setPrivateId(target, source.getId());
                target.setName(source.getName());
                return null;
            }).when(mapper).map(eq(dto), same(existing));
            when(fieldOnlyRepository.save(same(existing))).thenReturn(existing);
            doAnswer(invocation -> new TestDto(existing.getId(), existing.getName()))
                    .when(mapper).map(same(existing), eq(TestDto.class));

            TestDto result = fieldOnlyService.update(1L, dto);

            assertThat(existing.getId()).isEqualTo(1L);
            assertThat(existing.getName()).isEqualTo("after");
            assertThat(result.getId()).isEqualTo(1L);
        }
    }

    @Nested
    @DisplayName("deleteById(id)")
    class DeleteBehavior {

        @Test
        void whenEntityMissing_thenThrowsEntityNotFound() {
            when(repository.findById(10L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.deleteById(10L))
                    .isInstanceOf(EntityNotFoundException.class)
                    .hasMessage("ID not found: 10");
            verify(repository, never()).deleteById(any());
        }

        @Test
        void whenEntityExists_thenDeletesById() {
            when(repository.findById(10L)).thenReturn(Optional.of(new TestEntity(10L, "to-delete")));

            service.deleteById(10L);

            verify(repository).deleteById(10L);
        }
    }

    @Nested
    @DisplayName("basic CRUD delegation")
    class CrudDelegation {

        @Test
        void saveMapsDtoToEntityAndBackToDto() {
            TestDto input = new TestDto(null, "Alice");
            TestEntity mapped = new TestEntity(null, "Alice");
            TestEntity saved = new TestEntity(5L, "Alice");

            when(mapper.map(eq(input), eq(TestEntity.class))).thenReturn(mapped);
            when(repository.save(same(mapped))).thenReturn(saved);
            when(mapper.map(same(saved), eq(TestDto.class))).thenReturn(new TestDto(saved.getId(), saved.getName()));

            TestDto result = service.save(input);

            assertThat(result.getId()).isEqualTo(5L);
            assertThat(result.getName()).isEqualTo("Alice");
        }

        @Test
        void findByIdWhenPresentReturnsMappedDto() {
            TestEntity entity = new TestEntity(7L, "Bob");
            when(repository.findById(7L)).thenReturn(Optional.of(entity));
            when(mapper.map(same(entity), eq(TestDto.class))).thenReturn(new TestDto(7L, "Bob"));

            Optional<TestDto> result = service.findById(7L);

            assertThat(result).isPresent();
            assertThat(result.get().getName()).isEqualTo("Bob");
        }

        @Test
        void findByIdWhenMissingReturnsEmpty() {
            when(repository.findById(999L)).thenReturn(Optional.empty());

            Optional<TestDto> result = service.findById(999L);

            assertThat(result).isEmpty();
        }

        @Test
        void findAllReturnsMappedPage() {
            TestEntity first = new TestEntity(1L, "first");
            TestEntity second = new TestEntity(2L, "second");
            PageRequest pageRequest = PageRequest.of(0, 2);
            when(repository.findAll(pageRequest)).thenReturn(new PageImpl<>(List.of(first, second), pageRequest, 2));
            doAnswer(invocation -> {
                TestEntity source = invocation.getArgument(0);
                return new TestDto(source.getId(), source.getName());
            }).when(mapper).map(any(TestEntity.class), eq(TestDto.class));

            Page<TestDto> result = service.findAll(pageRequest);

            assertThat(result.getTotalElements()).isEqualTo(2);
            assertThat(result.getContent()).extracting(TestDto::getName).containsExactly("first", "second");
        }
    }

    private void stubMapperOverwritesEntityWithDto(TestDto source, TestEntity target) {
        doAnswer(invocation -> {
            TestDto dto = invocation.getArgument(0);
            TestEntity entity = invocation.getArgument(1);
            entity.setId(dto.getId());
            entity.setName(dto.getName());
            return null;
        }).when(mapper).map(eq(source), same(target));
    }

    private void stubEntityToDtoMapping(TestEntity entity) {
        doAnswer(invocation -> new TestDto(entity.getId(), entity.getName()))
                .when(mapper).map(same(entity), eq(TestDto.class));
    }

    private void setPrivateId(FieldOnlyEntity entity, Long id) {
        try {
            Field field = FieldOnlyEntity.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (NoSuchFieldException | IllegalAccessException ex) {
            throw new IllegalStateException("Unable to set test entity id", ex);
        }
    }

    private static class TestService extends BaseServiceImpl<TestEntity, TestDto, Long> {
        private TestService(JpaRepository<TestEntity, Long> repository, ModelMapperEntityMapper<TestEntity, TestDto> mapper) {
            super(repository, mapper, TestEntity.class, TestDto.class);
        }
    }

    private static class TestEntity {
        private Long id;
        private String name;

        private TestEntity(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    private static class FieldOnlyEntity {
        private Long id;
        private String name;

        private FieldOnlyEntity(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        public Long getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    private static class FieldOnlyService extends BaseServiceImpl<FieldOnlyEntity, TestDto, Long> {
        private FieldOnlyService(JpaRepository<FieldOnlyEntity, Long> repository, ModelMapperEntityMapper<FieldOnlyEntity, TestDto> mapper) {
            super(repository, mapper, FieldOnlyEntity.class, TestDto.class);
        }
    }

    private static class TestDto {
        private Long id;
        private String name;

        private TestDto(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        public Long getId() {
            return id;
        }

        public String getName() {
            return name;
        }
    }
}
