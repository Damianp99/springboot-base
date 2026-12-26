# Changelog

## [Unreleased]
### Added
- Dynamic query filtering on `GET /` via typed `FilterSpecificationBuilder<E>`, `FilterDefinition`, `FilterOperator` (`EQ`, `LIKE`, `GT`, `GTE`, `LT`, `LTE`, `IN`, `BETWEEN`), and `DisallowedFilterPolicy` (fail-closed `REJECT` by default, optional `IGNORE`).
- Automatic value conversion for `String`, `Long`, `Integer`, `BigDecimal`, `Double`, `Boolean`, `Instant`, `LocalDate`, `UUID`, and `Enum`, while ignoring standard pagination parameters (`page`, `size`, `sort`).
- Overridable `filterBuilder()` and `buildSpecification(Map<String, String[]>)` hooks on `BaseCrudController` (inherited by `BaseController`), preserving the existing `list(Pageable)` public signature and 100% backward compatibility when not configured.
- `InvalidFilterException` annotated with `@ResponseStatus(HttpStatus.BAD_REQUEST)` and mapped to `400 Bad Request` `application/problem+json` in `CrudProblemDetailExceptionHandler` when problem details are enabled.
- Unit, H2 JPA integration (including `SoftDeletable` exclusion verification), and MockMvc tests covering all operators, types, allowlist violations, invalid values, pagination, and problem-details opt-out.
- Optional ModelMapper dependency: `org.modelmapper:modelmapper` is marked `optional`, so applications can use MapStruct or any other `EntityMapper` / `CrudEntityMapper` without pulling ModelMapper transitively.
- `ModelMapperConfig` and `EntityMapperAutoConfiguration` back off when `ModelMapper` is absent, thanks to `@ConditionalOnClass(ModelMapper.class)`.
- MapStruct mappers declared with `@Mapper(componentModel = "spring")` can implement `CrudEntityMapper` or `EntityMapper` and be injected into the existing `BaseCrudServiceImpl` and `BaseServiceImpl` constructors.
- Auto-configuration tests with `FilteredClassLoader(ModelMapper.class)`, plus unit and MockMvc coverage for a MapStruct-style mapper wired into `BaseCrudServiceImpl`, `BaseServiceImpl`, and `BaseCrudController`.
- Compile-time test that compiles consumer subclasses of `BaseCrudServiceImpl` and `BaseServiceImpl` with a MapStruct-style mapper using `ToolProvider.getSystemJavaCompiler()` and a classpath without the ModelMapper jar.

### Changed
- `BaseCrudServiceImpl` and `BaseServiceImpl` are fully decoupled from ModelMapper at compile time and at runtime. The `protected final ModelMapper mapper` field, `resolveModelMapper(...)`, and the constructors that took `ModelMapper` were removed. Both classes now take only a `CrudEntityMapper` or an `EntityMapper`.
- ModelMapper stays available as an opt-in adapter: pass `new ModelMapperCrudEntityMapper<>(mapper, entityClass, responseDtoClass)` to `BaseCrudServiceImpl` or `new ModelMapperEntityMapper<>(mapper, entityClass, dtoClass)` to `BaseServiceImpl`. `ModelMapperConfig`, `EntityMapperAutoConfiguration`, and `ModelMapperEntityMapperFactory` are unchanged.
- Migration: subclasses that passed a `ModelMapper` to `super(...)` must wrap it in one of those adapters, and subclasses that read the removed `mapper` field must keep their own `ModelMapper` reference or call `getModelMapper()` on the adapter.

### Added
- Opt-in RFC 9457 error handling through `CrudProblemDetailExceptionHandler` and `ProblemDetailAutoConfiguration`, registered in `AutoConfiguration.imports` and enabled by default.
- `application/problem+json` responses for `404 Not Found` (`EntityNotFoundException`, including soft-deleted resources), `400 Bad Request` (`MethodArgumentNotValidException` and `ConstraintViolationException`, with an `errors` field map), and `409 Conflict` (`ObjectOptimisticLockingFailureException` and `DataIntegrityViolationException`).
- Property `springboot-base.problem-details.enabled` (default `true`) to disable the handler, plus `@ConditionalOnMissingBean` back-off and lowest-precedence ordering so a custom advice or `spring-error-suite` can take precedence.
- Unit, auto-configuration, and MockMvc tests for 404, validation errors, both 409 cases, property opt-out, and back-off on a custom handler bean.
- Opt-in soft delete: `SoftDeletable` contract and `BaseSoftDeletableEntity` mapped superclass (`deletedAt`, `deletedBy`) extending `BaseAuditableEntity`.
- `BaseCrudServiceImpl` soft-deletes entities that implement `SoftDeletable` on `deleteById`, optionally recording `deletedBy` from an `AuditorAware<?>` and `deletedAt` from a `DateTimeProvider`.
- Automatic exclusion of soft-deleted rows from `findById`, `findAll(Pageable)`, `findAll(Specification, Pageable)`, `count(Specification)`, `update`, `patch`, and `deleteById`.
- Default `restore(id)` and `hardDelete(id)` methods on `BaseCrudService`, implemented by `BaseCrudServiceImpl`.
- `SoftDeleteSpecifications.notDeleted()` and `SoftDeleteSpecifications.onlyDeleted()` helpers.
- Unit and JPA integration tests for soft delete, restore, hard delete, and physical deletion compatibility.

## [0.1.0] - 2026-12-23
### Added
- Partial update support via `PATCH /{id}`, `BaseCrudService#patch(id, dto)`, `CrudEntityMapper#patchEntity`, `PatchUtils.copyNonNullProperties`, and `beforePatch` / `afterPatch` lifecycle hooks.
- Bean Validation groups `OnCreate` and `OnUpdate` (both extending `jakarta.validation.groups.Default`), wired into `POST /` and `PUT /{id}` via `@Validated`.
- Optional separated DTO hierarchy: `BaseCrudController<CREATE_DTO, UPDATE_DTO, RESPONSE_DTO, ID>`, `BaseCrudService`, `BaseCrudServiceImpl`, `CrudEntityMapper`, and `ModelMapperCrudEntityMapper`, while keeping single-DTO `BaseController`, `BaseService`, `BaseServiceImpl`, and `EntityMapper` fully backward compatible.
- `EntityMapperFactory#createCrud` default method implemented by `ModelMapperEntityMapperFactory`.
- Unit and MockMvc web tests covering PATCH partial updates, `OnCreate` / `OnUpdate` validation groups, separated DTOs, and single-DTO backward compatibility.
- `BaseRepository<E, ID>` extending `JpaRepository` and `JpaSpecificationExecutor` for dynamic filtering.
- `BaseService#findAll(Specification, Pageable)` and `BaseService#count(Specification)` with DTO mapping through `EntityMapper`.
- Optional `BaseAuditableEntity` mapped superclass with `createdAt`, `updatedAt`, and `@Version` optimistic locking.
- Opt-in `JpaAuditingAutoConfiguration`, enabled with `springboot-base.jpa.auditing.enabled=true`, without turning auditing on by default.
- `EntityMapper<E, D>` abstraction with `toDto`, `toEntity`, `updateEntity`, and default `patchEntity`.
- Default `ModelMapperEntityMapper` adapter and `EntityMapperFactory` auto-configuration with `@ConditionalOnMissingBean` back-off.
- Lifecycle hooks: `beforeCreate`, `afterCreate`, `beforeUpdate`, `afterUpdate`, `beforePatch`, `afterPatch`, `beforeDelete`, and `afterDelete`.
- Spring Boot auto-configuration registration for `ModelMapper` via `AutoConfiguration.imports`.
- CI workflow (`mvn -B verify`), MIT license, JaCoCo coverage gates (75% line, 65% branch), and baseline release notes.

### Changed
- Aligned Maven coordinates to `io.github.damianp99:springboot-base:0.1.0` on Spring Boot `3.5.3` and Java 21, with complete POM metadata (license, developer, SCM).
- `BaseController`, `BaseService`, `BaseServiceImpl`, `EntityMapper`, and `ModelMapperEntityMapper` now specialize the separated-DTO base types with zero breaking changes for existing single-DTO consumers.
- `deleteById(id)` loads the entity first so missing resources raise `EntityNotFoundException` and delete hooks receive the persisted instance.
- `update(id, dto)` and `patch(id, dto)` map onto the existing entity instance and enforce the path ID as canonical.
- Refreshed `README.md`, `README_EN.md`, `README_IT.md`, and `README_ES.md` for `0.1.0`, removing legacy duplicate `README.MD` and all icons/emojis.

### Removed
- Library-level `application.properties` to avoid accidental consumer-side configuration side effects.
- Legacy duplicate `README.MD`.
