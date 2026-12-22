# Changelog

## [Unreleased]
### Changed
- Documentation refreshed to match the current code: new README.md, endpoint table, constructor and hook signatures, coverage thresholds, and no icons in Markdown files.

### Added
- `BaseRepository<E, ID>` extending `JpaRepository` and `JpaSpecificationExecutor` for dynamic filtering.
- `BaseService#findAll(Specification, Pageable)` and `BaseService#count(Specification)` with DTO mapping through `EntityMapper`.
- Optional `BaseAuditableEntity` mapped superclass with `createdAt`, `updatedAt`, and `@Version` optimistic locking.
- Opt-in `JpaAuditingAutoConfiguration`, enabled with `springboot-base.jpa.auditing.enabled=true`, without turning auditing on by default.
- Unit and `@DataJpaTest` coverage for specification filtering, auditing timestamps, and optimistic locking failures.
- `EntityMapper<E, D>` abstraction with `toDto`, `toEntity`, and `updateEntity`.
- Default `ModelMapperEntityMapper` adapter and `EntityMapperFactory` auto-configuration with `@ConditionalOnMissingBean` back-off.
- `BaseServiceImpl` lifecycle hooks: `beforeCreate`, `afterCreate`, `beforeUpdate`, `afterUpdate`, `beforeDelete`, and `afterDelete`.
- Unit and auto-configuration tests for mapper wiring, factory back-off, and lifecycle hook order.
- Spring Boot auto-configuration registration for `ModelMapper` via `AutoConfiguration.imports`.
- Conditional bean creation (`@ConditionalOnMissingBean`) to keep consumer overrides intact.
- Unit tests for `BaseServiceImpl#update` covering missing entities, DTO ID mismatch/null ID, and null field handling.
- Auto-configuration tests ensuring default bean creation and back-off behavior.
- CI workflow (`mvn verify`), MIT license, and baseline release notes.

### Changed
- `BaseServiceImpl` now maps through `EntityMapper` while keeping the existing `ModelMapper` constructor.
- `deleteById(id)` loads the entity first so missing resources still raise `EntityNotFoundException` and delete hooks receive the persisted instance.
- `ModelMapperConfig` now uses the correct ModelMapper access level type for field access configuration.
- `update(id, dto)` now maps onto the existing entity instance, enforces path ID as canonical, and avoids insert-like semantics.
- README docs now describe service-layer `EntityNotFoundException` semantics and HTTP boundary.

### Removed
- Library-level `application.properties` to avoid accidental consumer-side configuration side effects.
