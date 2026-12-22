package com.crud.springboot_base.services.impl;

import com.crud.springboot_base.mapper.EntityMapper;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BaseServiceImplLifecycleHookTest {

    @Mock
    private JpaRepository<TestEntity, Long> repository;

    private RecordingService service;
    private RecordingMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new RecordingMapper();
        service = new RecordingService(repository, mapper);
    }

    @Nested
    @DisplayName("save lifecycle")
    class SaveLifecycle {

        @Test
        void invokesBeforeCreateThenPersistThenAfterCreate() {
            TestDto input = new TestDto(null, "Alice");
            TestEntity mapped = new TestEntity(null, "Alice");
            TestEntity saved = new TestEntity(5L, "Alice");
            mapper.toEntityResult = mapped;
            mapper.toDtoResult = new TestDto(5L, "Alice");
            when(repository.save(mapped)).thenReturn(saved);

            TestDto result = service.save(input);

            assertThat(result.getId()).isEqualTo(5L);
            assertThat(service.events).containsExactly(
                    "beforeCreate:Alice",
                    "afterCreate:5"
            );
            InOrder order = inOrder(repository);
            order.verify(repository).save(mapped);
        }

        @Test
        void skipsPersistWhenBeforeCreateFails() {
            TestDto input = new TestDto(null, "blocked");
            mapper.toEntityResult = new TestEntity(null, "blocked");
            service.failBeforeCreate = true;

            assertThatThrownBy(() -> service.save(input))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("beforeCreate rejected");
            verify(repository, never()).save(any());
            assertThat(service.events).containsExactly("beforeCreate:blocked");
        }
    }

    @Nested
    @DisplayName("update lifecycle")
    class UpdateLifecycle {

        @Test
        void invokesBeforeUpdateThenPersistThenAfterUpdateAndKeepsCanonicalId() {
            TestEntity existing = new TestEntity(1L, "before");
            TestDto dto = new TestDto(99L, "after");
            when(repository.findById(1L)).thenReturn(Optional.of(existing));
            when(repository.save(existing)).thenReturn(existing);
            mapper.toDtoResult = new TestDto(1L, "after");

            TestDto result = service.update(1L, dto);

            assertThat(existing.getId()).isEqualTo(1L);
            assertThat(existing.getName()).isEqualTo("after");
            assertThat(result.getId()).isEqualTo(1L);
            assertThat(service.events).containsExactly(
                    "beforeUpdate:1:before",
                    "afterUpdate:1"
            );
        }

        @Test
        void skipsHooksWhenEntityIsMissing() {
            when(repository.findById(7L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(7L, new TestDto(7L, "missing")))
                    .isInstanceOf(EntityNotFoundException.class)
                    .hasMessage("ID not found: 7");
            assertThat(service.events).isEmpty();
            verify(repository, never()).save(any());
        }

        @Test
        void skipsPersistWhenBeforeUpdateFails() {
            TestEntity existing = new TestEntity(1L, "before");
            when(repository.findById(1L)).thenReturn(Optional.of(existing));
            service.failBeforeUpdate = true;

            assertThatThrownBy(() -> service.update(1L, new TestDto(1L, "after")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("beforeUpdate rejected");
            verify(repository, never()).save(any());
            assertThat(existing.getName()).isEqualTo("before");
            assertThat(service.events).containsExactly("beforeUpdate:1:before");
        }
    }

    @Nested
    @DisplayName("delete lifecycle")
    class DeleteLifecycle {

        @Test
        void invokesBeforeDeleteThenDeleteThenAfterDelete() {
            TestEntity existing = new TestEntity(10L, "gone");
            when(repository.findById(10L)).thenReturn(Optional.of(existing));

            service.deleteById(10L);

            assertThat(service.events).containsExactly(
                    "beforeDelete:10:gone",
                    "afterDelete:10"
            );
            InOrder order = inOrder(repository);
            order.verify(repository).findById(10L);
            order.verify(repository).deleteById(10L);
        }

        @Test
        void skipsHooksWhenEntityIsMissing() {
            when(repository.findById(11L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.deleteById(11L))
                    .isInstanceOf(EntityNotFoundException.class)
                    .hasMessage("ID not found: 11");
            assertThat(service.events).isEmpty();
            verify(repository, never()).deleteById(any());
        }

        @Test
        void skipsDeleteWhenBeforeDeleteFails() {
            TestEntity existing = new TestEntity(12L, "keep");
            when(repository.findById(12L)).thenReturn(Optional.of(existing));
            service.failBeforeDelete = true;

            assertThatThrownBy(() -> service.deleteById(12L))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("beforeDelete rejected");
            verify(repository, never()).deleteById(any());
            assertThat(service.events).containsExactly("beforeDelete:12:keep");
        }
    }

    @Test
    void defaultHooksRemainNoOpForPlainSubclass() {
        PlainService plainService = new PlainService(repository, mapper);
        TestEntity mapped = new TestEntity(null, "plain");
        TestEntity saved = new TestEntity(3L, "plain");
        mapper.toEntityResult = mapped;
        mapper.toDtoResult = new TestDto(3L, "plain");
        when(repository.save(mapped)).thenReturn(saved);

        TestDto result = plainService.save(new TestDto(null, "plain"));

        assertThat(result.getId()).isEqualTo(3L);
        verify(repository).save(mapped);
    }

    private static class RecordingService extends BaseServiceImpl<TestEntity, TestDto, Long> {
        private final List<String> events = new ArrayList<>();
        private boolean failBeforeCreate;
        private boolean failBeforeUpdate;
        private boolean failBeforeDelete;

        private RecordingService(JpaRepository<TestEntity, Long> repository, EntityMapper<TestEntity, TestDto> mapper) {
            super(repository, mapper, TestEntity.class, TestDto.class);
        }

        @Override
        protected void beforeCreate(TestDto dto, TestEntity entity) {
            events.add("beforeCreate:" + dto.getName());
            if (failBeforeCreate) {
                throw new IllegalStateException("beforeCreate rejected");
            }
        }

        @Override
        protected void afterCreate(TestEntity savedEntity) {
            events.add("afterCreate:" + savedEntity.getId());
        }

        @Override
        protected void beforeUpdate(Long id, TestDto dto, TestEntity existingEntity) {
            events.add("beforeUpdate:" + id + ":" + existingEntity.getName());
            if (failBeforeUpdate) {
                throw new IllegalStateException("beforeUpdate rejected");
            }
        }

        @Override
        protected void afterUpdate(TestEntity savedEntity) {
            events.add("afterUpdate:" + savedEntity.getId());
        }

        @Override
        protected void beforeDelete(Long id, TestEntity existingEntity) {
            events.add("beforeDelete:" + id + ":" + existingEntity.getName());
            if (failBeforeDelete) {
                throw new IllegalStateException("beforeDelete rejected");
            }
        }

        @Override
        protected void afterDelete(Long id) {
            events.add("afterDelete:" + id);
        }
    }

    private static class PlainService extends BaseServiceImpl<TestEntity, TestDto, Long> {
        private PlainService(JpaRepository<TestEntity, Long> repository, EntityMapper<TestEntity, TestDto> mapper) {
            super(repository, mapper, TestEntity.class, TestDto.class);
        }
    }

    private static class RecordingMapper implements EntityMapper<TestEntity, TestDto> {
        private TestEntity toEntityResult;
        private TestDto toDtoResult;

        @Override
        public TestDto toDto(TestEntity entity) {
            return toDtoResult;
        }

        @Override
        public TestEntity toEntity(TestDto dto) {
            return toEntityResult;
        }

        @Override
        public void updateEntity(TestDto dto, TestEntity entity) {
            entity.setId(dto.getId());
            entity.setName(dto.getName());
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
