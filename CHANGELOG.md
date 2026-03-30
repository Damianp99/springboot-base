# Changelog

## [Unreleased]
### Added
- Spring Boot auto-configuration registration for `ModelMapper` via `AutoConfiguration.imports`.
- Conditional bean creation (`@ConditionalOnMissingBean`) to keep consumer overrides intact.
- Unit tests for `BaseServiceImpl#update` covering missing entities, DTO ID mismatch/null ID, and null field handling.
- Auto-configuration tests ensuring default bean creation and back-off behavior.
- CI workflow (`mvn verify`), MIT license, and baseline release notes.

### Changed
- `ModelMapperConfig` now uses the correct ModelMapper access level type for field access configuration.
- `update(id, dto)` now maps onto the existing entity instance, enforces path ID as canonical, and avoids insert-like semantics.
- README docs now describe service-layer `EntityNotFoundException` semantics and HTTP boundary.

### Removed
- Library-level `application.properties` to avoid accidental consumer-side configuration side effects.
