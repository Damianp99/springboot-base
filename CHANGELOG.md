# Changelog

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
