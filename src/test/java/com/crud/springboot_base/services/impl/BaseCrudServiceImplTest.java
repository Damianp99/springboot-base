package com.crud.springboot_base.services.impl;

import com.crud.springboot_base.mapper.CrudEntityMapper;
import com.crud.springboot_base.mapper.ModelMapperCrudEntityMapper;
import com.crud.springboot_base.mapper.ModelMapperEntityMapper;
import com.crud.springboot_base.services.BaseCrudService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.modelmapper.ModelMapper;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BaseCrudServiceImplTest {

    @Mock
    private JpaRepository<AccountEntity, Long> repository;

    private ModelMapper modelMapper;
    private SeparatedAccountService service;

    @BeforeEach
    void setUp() {
        modelMapper = new ModelMapper();
        service = new SeparatedAccountService(repository,
                new ModelMapperCrudEntityMapper<>(modelMapper, AccountEntity.class, AccountResponseDto.class));
    }

    @Nested
    @DisplayName("Separated DTO CRUD operations")
    class SeparatedDtoCrud {

        @Test
        void saveMapsCreateDtoToEntityAndReturnsResponseDto() {
            when(repository.save(any(AccountEntity.class))).thenAnswer(inv -> {
                AccountEntity saved = inv.getArgument(0);
                saved.setId(10L);
                return saved;
            });

            AccountResponseDto result = service.save(new CreateAccountDto("Alice", "alice@example.com"));

            assertThat(result.getId()).isEqualTo(10L);
            assertThat(result.getName()).isEqualTo("Alice");
            assertThat(result.getEmail()).isEqualTo("alice@example.com");
            assertThat(service.events).containsExactly("beforeCreate:Alice", "afterCreate:10");
        }

        @Test
        void updateAppliesFullUpdateAndKeepsCanonicalPathId() {
            AccountEntity existing = new AccountEntity(5L, "Old", "old@example.com");
            when(repository.findById(5L)).thenReturn(Optional.of(existing));
            when(repository.save(same(existing))).thenReturn(existing);

            AccountResponseDto result = service.update(5L, new UpdateAccountDto(999L, "New", "new@example.com"));

            assertThat(result.getId()).isEqualTo(5L);
            assertThat(result.getName()).isEqualTo("New");
            assertThat(result.getEmail()).isEqualTo("new@example.com");
            assertThat(existing.getId()).isEqualTo(5L);
            assertThat(service.events).containsExactly("beforeUpdate:5", "afterUpdate:5");
        }

        @Test
        void findAllAndFindByIdReturnResponseDtos() {
            AccountEntity entity = new AccountEntity(3L, "Bob", "bob@example.com");
            when(repository.findById(3L)).thenReturn(Optional.of(entity));
            when(repository.findAll(PageRequest.of(0, 10))).thenReturn(new PageImpl<>(List.of(entity)));

            assertThat(service.findById(3L)).isPresent().get()
                    .extracting(AccountResponseDto::getName).isEqualTo("Bob");
            Page<AccountResponseDto> page = service.findAll(PageRequest.of(0, 10));
            assertThat(page.getContent()).hasSize(1);
            assertThat(page.getContent().get(0).getEmail()).isEqualTo("bob@example.com");
        }
    }

    @Nested
    @DisplayName("patch(id, dto)")
    class PatchBehavior {

        @Test
        void updatesOnlyNonNullFieldsAndInvokesPatchLifecycleHooks() {
            AccountEntity existing = new AccountEntity(7L, "Alice", "alice@example.com");
            when(repository.findById(7L)).thenReturn(Optional.of(existing));
            when(repository.save(same(existing))).thenReturn(existing);

            AccountResponseDto result = service.patch(7L, new UpdateAccountDto(999L, "Alice Updated", null));

            assertThat(result.getId()).isEqualTo(7L);
            assertThat(result.getName()).isEqualTo("Alice Updated");
            assertThat(result.getEmail()).isEqualTo("alice@example.com");
            assertThat(existing.getId()).isEqualTo(7L);
            assertThat(service.events).containsExactly("beforePatch:7", "afterPatch:7");
        }

        @Test
        void throwsEntityNotFoundWhenTargetMissing() {
            when(repository.findById(404L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.patch(404L, new UpdateAccountDto(null, "Ghost", null)))
                    .isInstanceOf(EntityNotFoundException.class)
                    .hasMessage("ID not found: 404");
            verify(repository, never()).save(any());
            assertThat(service.events).isEmpty();
        }

        @Test
        void abortsPersistWhenBeforePatchThrows() {
            AccountEntity existing = new AccountEntity(8L, "Alice", "alice@example.com");
            when(repository.findById(8L)).thenReturn(Optional.of(existing));
            service.failBeforePatch = true;

            assertThatThrownBy(() -> service.patch(8L, new UpdateAccountDto(null, "Blocked", null)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("patch blocked");
            verify(repository, never()).save(any());
            assertThat(existing.getName()).isEqualTo("Alice");
        }

        @Test
        void singleDtoBaseServiceImplSupportsPatchWithBackwardCompatibility() {
            SingleDtoService singleService = new SingleDtoService(repository,
                    new ModelMapperEntityMapper<>(modelMapper, AccountEntity.class, AccountResponseDto.class));
            AccountEntity existing = new AccountEntity(11L, "Legacy", "legacy@example.com");
            when(repository.findById(11L)).thenReturn(Optional.of(existing));
            when(repository.save(same(existing))).thenReturn(existing);

            AccountResponseDto patched = singleService.patch(11L, new AccountResponseDto(null, null, "new@example.com"));

            assertThat(patched.getId()).isEqualTo(11L);
            assertThat(patched.getName()).isEqualTo("Legacy");
            assertThat(patched.getEmail()).isEqualTo("new@example.com");
        }
    }

    @Test
    void customCrudEntityMapperConstructorKeepsSuppliedMapper() {
        CrudEntityMapper<AccountEntity, CreateAccountDto, UpdateAccountDto, AccountResponseDto> customMapper =
                new CrudEntityMapper<>() {
                    @Override
                    public AccountResponseDto toDto(AccountEntity entity) {
                        return new AccountResponseDto(entity.getId(), entity.getName(), entity.getEmail());
                    }

                    @Override
                    public AccountEntity toEntity(CreateAccountDto dto) {
                        return new AccountEntity(null, dto.getName(), dto.getEmail());
                    }

                    @Override
                    public void updateEntity(UpdateAccountDto dto, AccountEntity entity) {
                        entity.setName(dto.getName());
                        entity.setEmail(dto.getEmail());
                    }
                };
        CustomMapperAccountService customService = new CustomMapperAccountService(repository, customMapper);
        assertThat(customService.crudMapper).isSameAs(customMapper);

        AccountEntity existing = new AccountEntity(2L, "Init", "init@example.com");
        when(repository.findById(2L)).thenReturn(Optional.of(existing));
        when(repository.save(same(existing))).thenReturn(existing);

        AccountResponseDto patched = customService.patch(2L, new UpdateAccountDto(null, "CustomPatched", null));
        assertThat(patched.getName()).isEqualTo("CustomPatched");
        assertThat(patched.getEmail()).isEqualTo("init@example.com");
    }

    @Test
    void defaultPatchOnBaseCrudServiceThrowsUnsupportedOperationException() {
        BaseCrudService<CreateAccountDto, UpdateAccountDto, AccountResponseDto, Long> minimalService =
                new BaseCrudService<>() {
                    @Override
                    public Page<AccountResponseDto> findAll(Pageable pageable) {
                        return Page.empty();
                    }

                    @Override
                    public Page<AccountResponseDto> findAll(Specification<?> spec, Pageable pageable) {
                        return Page.empty();
                    }

                    @Override
                    public long count(Specification<?> spec) {
                        return 0;
                    }

                    @Override
                    public Optional<AccountResponseDto> findById(Long id) {
                        return Optional.empty();
                    }

                    @Override
                    public AccountResponseDto save(CreateAccountDto dto) {
                        return null;
                    }

                    @Override
                    public AccountResponseDto update(Long id, UpdateAccountDto dto) {
                        return null;
                    }

                    @Override
                    public void deleteById(Long id) {
                    }
                };

        assertThatThrownBy(() -> minimalService.patch(1L, new UpdateAccountDto(null, "x", null)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    private static class SeparatedAccountService
            extends BaseCrudServiceImpl<AccountEntity, CreateAccountDto, UpdateAccountDto, AccountResponseDto, Long> {

        private final List<String> events = new ArrayList<>();
        private boolean failBeforePatch;

        private SeparatedAccountService(
                JpaRepository<AccountEntity, Long> repository,
                ModelMapperCrudEntityMapper<AccountEntity, CreateAccountDto, UpdateAccountDto, AccountResponseDto> mapper) {
            super(repository, mapper, AccountEntity.class, AccountResponseDto.class);
        }

        @Override
        protected void beforeCreate(CreateAccountDto dto, AccountEntity entity) {
            events.add("beforeCreate:" + dto.getName());
        }

        @Override
        protected void afterCreate(AccountEntity savedEntity) {
            events.add("afterCreate:" + savedEntity.getId());
        }

        @Override
        protected void beforeUpdate(Long id, UpdateAccountDto dto, AccountEntity existingEntity) {
            events.add("beforeUpdate:" + id);
        }

        @Override
        protected void afterUpdate(AccountEntity savedEntity) {
            events.add("afterUpdate:" + savedEntity.getId());
        }

        @Override
        protected void beforePatch(Long id, UpdateAccountDto dto, AccountEntity existingEntity) {
            if (failBeforePatch) {
                throw new IllegalStateException("patch blocked");
            }
            events.add("beforePatch:" + id);
        }

        @Override
        protected void afterPatch(AccountEntity savedEntity) {
            events.add("afterPatch:" + savedEntity.getId());
        }
    }

    private static class CustomMapperAccountService
            extends BaseCrudServiceImpl<AccountEntity, CreateAccountDto, UpdateAccountDto, AccountResponseDto, Long> {

        private CustomMapperAccountService(
                JpaRepository<AccountEntity, Long> repository,
                CrudEntityMapper<AccountEntity, CreateAccountDto, UpdateAccountDto, AccountResponseDto> mapper) {
            super(repository, mapper, AccountEntity.class, AccountResponseDto.class);
        }
    }

    private static class SingleDtoService extends BaseServiceImpl<AccountEntity, AccountResponseDto, Long> {
        private SingleDtoService(JpaRepository<AccountEntity, Long> repository,
                                 ModelMapperEntityMapper<AccountEntity, AccountResponseDto> mapper) {
            super(repository, mapper, AccountEntity.class, AccountResponseDto.class);
        }
    }

    public static class AccountEntity {
        private Long id;
        private String name;
        private String email;

        public AccountEntity() {
        }

        public AccountEntity(Long id, String name, String email) {
            this.id = id;
            this.name = name;
            this.email = email;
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

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }

    public static class CreateAccountDto {
        private String name;
        private String email;

        public CreateAccountDto() {
        }

        public CreateAccountDto(String name, String email) {
            this.name = name;
            this.email = email;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }

    public static class UpdateAccountDto {
        private Long id;
        private String name;
        private String email;

        public UpdateAccountDto() {
        }

        public UpdateAccountDto(Long id, String name, String email) {
            this.id = id;
            this.name = name;
            this.email = email;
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

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }

    public static class AccountResponseDto {
        private Long id;
        private String name;
        private String email;

        public AccountResponseDto() {
        }

        public AccountResponseDto(Long id, String name, String email) {
            this.id = id;
            this.name = name;
            this.email = email;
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

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }
}
