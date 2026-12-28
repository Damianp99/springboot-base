# Spring CRUD Base

[![CI](https://github.com/Damianp99/springboot-base/actions/workflows/build.yml/badge.svg)](https://github.com/Damianp99/springboot-base/actions/workflows/build.yml)

A lightweight Java 21 library for standardized CRUD logic in Spring Boot 3.5.16 applications. It provides generic controller and service layers (both single-DTO and separated Create/Update/Response DTOs), partial updates via PATCH, Bean Validation groups (`OnCreate`, `OnUpdate`), entity and DTO mapping, pagination, specification filtering, optional JPA auditing, opt-in soft delete, and lifecycle hooks.

Other languages: [Italiano](README_IT.md), [Espanol](README_ES.md). Release notes: [CHANGELOG](CHANGELOG.md).

## Features

- Generic `BaseService` / `BaseServiceImpl` and `BaseController` for single-DTO CRUD endpoints
- Optional separated DTO hierarchy (`BaseCrudService`, `BaseCrudServiceImpl`, `BaseCrudController`, `CrudEntityMapper`) for distinct `CreateDTO`, `UpdateDTO`, and `ResponseDTO` types
- Partial updates via `PATCH /{id}`, copying only non-null properties (supports both POJOs and Java records)
- Bean Validation groups `OnCreate` and `OnUpdate` (extending `Default`) wired into `POST` and `PUT`
- Entity and DTO mapping through `EntityMapper` / `CrudEntityMapper`, with a default ModelMapper adapter
- REST pagination through Spring's `Pageable`
- Dynamic filtering through `BaseRepository`, `JpaSpecificationExecutor`, and allowlist-based `FilterSpecificationBuilder` on `GET /`
- Optional `BaseAuditableEntity` with auditing timestamps and optimistic locking
- Opt-in soft delete through `BaseSoftDeletableEntity`, with automatic filtering of deleted rows, `restore`, and `hardDelete`
- Opt-in RFC 9457 `ProblemDetail` error handling (`application/problem+json`) for 404, 400 validation, and 409 conflict
- Auto-configuration for `ModelMapper`, `EntityMapperFactory`, and opt-in JPA auditing, all backing off when the application defines its own beans
- Lifecycle hooks around create, update, patch, and delete

## Requirements

- Java 21
- Spring Boot 3.5.16
- Spring Data JPA, Spring Web, and Bean Validation (pulled in by the library)
- ModelMapper 3.1.1, optional. Required only when the application uses the default ModelMapper adapter

## Installation

```xml
<dependency>
  <groupId>io.github.damianp99</groupId>
  <artifactId>springboot-base</artifactId>
  <version>0.1.0</version>
</dependency>
```

No extra configuration is needed: the auto-configurations are registered in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.

## Quick start (single DTO)

```java
public interface UserRepository extends BaseRepository<User, Long> {
}

@Service
public class UserService extends BaseServiceImpl<User, UserDTO, Long> {
    public UserService(UserRepository repository, ModelMapper mapper) {
        super(repository, new ModelMapperEntityMapper<>(mapper, User.class, UserDTO.class),
                User.class, UserDTO.class);
    }
}

@RestController
@RequestMapping("/api/users")
public class UserController extends BaseController<UserDTO, Long> {
    public UserController(UserService service) {
        super(service);
    }
}
```

## Separated DTOs (Create / Update / Response)

When create, update, and response contracts differ, extend `BaseCrudServiceImpl` and `BaseCrudController` directly. Single-DTO classes (`BaseController`, `BaseService`, `BaseServiceImpl`) specialize these types, so existing code remains 100% compatible.

```java
@Service
public class ProductService
        extends BaseCrudServiceImpl<Product, CreateProductDto, UpdateProductDto, ProductResponseDto, Long> {
    public ProductService(ProductRepository repository, ModelMapper mapper) {
        super(repository,
                new ModelMapperCrudEntityMapper<>(mapper, Product.class, ProductResponseDto.class),
                Product.class, ProductResponseDto.class);
    }
}

@RestController
@RequestMapping("/api/products")
public class ProductController
        extends BaseCrudController<CreateProductDto, UpdateProductDto, ProductResponseDto, Long> {
    public ProductController(ProductService service) {
        super(service);
    }
}
```

## Endpoints

`BaseCrudController<CREATE_DTO, UPDATE_DTO, RESPONSE_DTO, ID>` (and `BaseController<DTO, ID>`) exposes:

| Method | Path | Result |
| --- | --- | --- |
| GET | `/` | `Page<RESPONSE_DTO>`, driven by `Pageable` (`page`, `size`, `sort`) |
| GET | `/{id}` | 200 with the response DTO, or 404 when not found |
| POST | `/` | 201 with the created DTO (validated with `@Validated(OnCreate.class)`) |
| PUT | `/{id}` | 200 with the updated DTO (validated with `@Validated(OnUpdate.class)`) |
| PATCH | `/{id}` | 200 with the partially updated DTO (only non-null fields applied) |
| DELETE | `/{id}` | 204 No Content |

## Validation groups

- `com.crud.springboot_base.validation.OnCreate` and `com.crud.springboot_base.validation.OnUpdate` both extend `jakarta.validation.groups.Default`.
- Constraints without an explicit `groups` attribute continue to run on both `POST` and `PUT`.
- Constraints annotated with `groups = OnCreate.class` run only on `POST`; constraints annotated with `groups = OnUpdate.class` run only on `PUT`.
- `PATCH /{id}` does not enforce `OnCreate` or `OnUpdate` full-DTO constraints so callers can send only the fields they want to change.

## Service behavior contract

`BaseCrudService` (and `BaseService`) declares `findAll(Pageable)`, `findAll(Specification, Pageable)`, `count(Specification)`, `findById(ID)`, `save(CREATE_DTO)`, `update(ID, UPDATE_DTO)`, `patch(ID, UPDATE_DTO)`, and `deleteById(ID)`.

- `update(id, dto)` and `patch(id, dto)` treat the path `id` as canonical and realign the entity identity before saving.
- `patch(id, dto)` delegates to `CrudEntityMapper#patchEntity`, which defaults to `PatchUtils.copyNonNullProperties(dto, entity)` (copying only non-null fields from POJOs or Java records).
- `update`, `patch`, and `deleteById` throw `jakarta.persistence.EntityNotFoundException` when the resource does not exist.
- `BaseCrudServiceImpl` calls protected no-op hooks around persistence:
  - `beforeCreate(CREATE_DTO dto, T entity)` and `afterCreate(T savedEntity)`
  - `beforeUpdate(ID id, UPDATE_DTO dto, T existingEntity)` and `afterUpdate(T savedEntity)`
  - `beforePatch(ID id, UPDATE_DTO dto, T existingEntity)` and `afterPatch(T savedEntity)`
  - `beforeDelete(ID id, T existingEntity)` and `afterDelete(ID id)`

## Mapping

- `ModelMapper` is an optional dependency. It stays available for the default adapter, but it is not pulled transitively into applications that do not declare it.
- `ModelMapperConfig` and `EntityMapperAutoConfiguration` are annotated with `@ConditionalOnClass(ModelMapper.class)`. When `ModelMapper` is absent, those auto-configurations back off and the application starts without ModelMapper beans.
- `ModelMapperConfig` registers a `ModelMapper` bean (field matching, private field access, `STRICT` matching strategy) unless the application already defines one.
- `EntityMapperAutoConfiguration` registers a `ModelMapperEntityMapperFactory` as `EntityMapperFactory` unless the application provides its own.
- `BaseServiceImpl` and `BaseCrudServiceImpl` depend only on `EntityMapper` and `CrudEntityMapper`. They no longer declare a `ModelMapper` field or a constructor that takes `ModelMapper`, so they compile and run without `org.modelmapper` on the classpath.
- `CrudEntityMapper` defines `toDto`, `toEntity`, `updateEntity`, and default `patchEntity`.
- A MapStruct mapper generated with `@Mapper(componentModel = "spring")` can implement `CrudEntityMapper` or `EntityMapper` and be injected into the service constructors. No `ModelMapper` bean and no ModelMapper-backed `EntityMapperFactory` are required.
- Applications that keep the default ModelMapper adapter should declare `org.modelmapper:modelmapper` themselves, because the dependency is optional.
- To use the default ModelMapper adapter, wrap the injected `ModelMapper` in `ModelMapperEntityMapper` (single DTO) or `ModelMapperCrudEntityMapper` (separated DTOs), as shown in the quick start. An `EntityMapperFactory` bean can also create these adapters with `create(...)` or `createCrud(...)`.
- Migration for existing ModelMapper users: a subclass that called `super(repository, mapper, Entity.class, Dto.class)` with a `ModelMapper` must now wrap it, for example `super(repository, new ModelMapperEntityMapper<>(mapper, Entity.class, Dto.class), Entity.class, Dto.class)`. For `BaseCrudServiceImpl`, use `new ModelMapperCrudEntityMapper<>(mapper, Entity.class, ResponseDto.class)`. A subclass that read the removed `protected final ModelMapper mapper` field should keep its own reference to the injected `ModelMapper`, or read it from the adapter with `getModelMapper()`.

MapStruct example for separated DTOs:

```java
@Mapper(componentModel = "spring")
public interface ProductMapper
        extends CrudEntityMapper<Product, CreateProductDto, UpdateProductDto, ProductResponseDto> {

    @Override
    ProductResponseDto toDto(Product entity);

    @Override
    Product toEntity(CreateProductDto dto);

    @Override
    void updateEntity(UpdateProductDto dto, @MappingTarget Product entity);
}

@Service
public class ProductService
        extends BaseCrudServiceImpl<Product, CreateProductDto, UpdateProductDto, ProductResponseDto, Long> {
    public ProductService(ProductRepository repository, ProductMapper mapper) {
        super(repository, mapper, Product.class, ProductResponseDto.class);
    }
}
```

For a single DTO, implement `EntityMapper<Product, ProductDto>` the same way and pass it to `BaseServiceImpl`.

## Filtering

- Extend `BaseRepository<E, ID>` to get `JpaRepository` and `JpaSpecificationExecutor` in one interface.
- Call `findAll(spec, pageable)` or `count(spec)` on the service. Results are mapped through the configured mapper.
- Repositories that only extend `JpaRepository` keep working with `findAll(Pageable)` and the other CRUD methods.

### Dynamic query filters on GET /

- Override `protected FilterSpecificationBuilder<?> filterBuilder()` on `BaseCrudController` (or `BaseController`) to expose typed query parameter filters on `GET /` without changing the `list(Pageable)` method signature.
- The allowlist is fail-closed by default (`DisallowedFilterPolicy.REJECT`): only explicitly declared fields and operators are accepted, while standard pagination parameters (`page`, `size`, `sort`) are ignored. Use `.onDisallowed(DisallowedFilterPolicy.IGNORE)` if unknown parameters should be skipped instead of rejected.
- Supported operators: `EQ` (`field=val` or `field.eq=val`), `LIKE` (`field.like=val`, case-insensitive contains on `String`), `GT` (`field.gt=val`), `GTE` (`field.gte=val`), `LT` (`field.lt=val`), `LTE` (`field.lte=val`), `IN` (`field.in=a,b` or repeated), and `BETWEEN` (`field.between=min,max` or repeated).
- Supported field types: `String`, `Long`, `Integer`, `BigDecimal`, `Double`, `Boolean`, `Instant`, `LocalDate`, `UUID`, and `Enum`.
- Disallowed fields, disallowed operators, or unconvertible values raise `InvalidFilterException` (`400 Bad Request`, rendered as `application/problem+json` when problem details are enabled).
- When a controller does not override `filterBuilder()`, `GET /` stays 100% backward compatible and delegates directly to `service.findAll(pageable)`. On `SoftDeletable` entities, `BaseCrudServiceImpl` always composes `notDeleted()` with every dynamic specification so soft-deleted rows are never exposed.

```java
@RestController
@RequestMapping("/api/products")
public class ProductController
        extends BaseCrudController<CreateProductDto, UpdateProductDto, ProductResponseDto, Long> {

    private static final FilterSpecificationBuilder<Product> FILTERS =
            FilterSpecificationBuilder.<Product>builder()
                    .allow("name", String.class, FilterOperator.EQ, FilterOperator.LIKE)
                    .allow("price", BigDecimal.class, FilterOperator.GTE, FilterOperator.LTE, FilterOperator.BETWEEN)
                    .allow("status", ProductStatus.class, FilterOperator.EQ, FilterOperator.IN)
                    .build();

    public ProductController(ProductService service) {
        super(service);
    }

    @Override
    protected FilterSpecificationBuilder<?> filterBuilder() {
        return FILTERS;
    }
}

// GET /api/products?name.like=spring&price.gte=10.00&price.lte=50.00&status.in=ACTIVE,DRAFT&page=0&size=20
```

## Auditing

- Extend `BaseAuditableEntity` only on entities that need `createdAt`, `updatedAt` (`Instant`), and a `@Version` field for optimistic locking.
- Auditing is opt-in, keeping slice tests such as `@WebMvcTest` free of auditing infrastructure. Enable it with `@EnableJpaAuditing` or:

```properties
springboot-base.jpa.auditing.enabled=true
```

## Soft delete (opt-in)

- Extend `BaseSoftDeletableEntity` (which extends `BaseAuditableEntity` and implements `SoftDeletable`) on entities that should be deleted logically. The table needs nullable `deleted_at` and `deleted_by` columns.
- For these entities, `deleteById(id)` does not remove the row: it sets `deletedAt` to the current instant (or to the configured `DateTimeProvider`) and `deletedBy` when an `AuditorAware<?>` is configured through the protected `setAuditorAware` setter, then runs the usual `beforeDelete` / `afterDelete` hooks.
- `findById`, `findAll(Pageable)`, `findAll(Specification, Pageable)`, and `count(Specification)` automatically exclude soft-deleted rows. `update`, `patch`, and a second `deleteById` on a soft-deleted row raise `EntityNotFoundException`, exactly as for a missing id.
- `restore(id)` clears `deletedAt` and `deletedBy` and returns the response DTO. It raises `EntityNotFoundException` when the id does not exist and `UnsupportedOperationException` when the entity type is not soft-deletable.
- `hardDelete(id)` physically removes the row, including one that was already soft-deleted. It is meant for administrative or GDPR erasure flows.
- `SoftDeleteSpecifications.notDeleted()` and `SoftDeleteSpecifications.onlyDeleted()` are available for custom queries, for example to list rows in the deleted state.
- Soft-deletable entities need a repository that implements `JpaSpecificationExecutor`, normally `BaseRepository`, because the automatic filter is applied through specifications.
- Entities that do not implement `SoftDeletable` keep physical deletion and unchanged queries.

```java
@Entity
public class Document extends BaseSoftDeletableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
}

@Service
public class DocumentService extends BaseServiceImpl<Document, DocumentDto, Long> {
    public DocumentService(DocumentRepository repository, ModelMapper mapper,
                           AuditorAware<String> auditorAware) {
        super(repository, new ModelMapperEntityMapper<>(mapper, Document.class, DocumentDto.class),
                Document.class, DocumentDto.class);
        setAuditorAware(auditorAware);
    }
}

// service.deleteById(id);  soft delete
// service.restore(id);     undo the soft delete
// service.hardDelete(id);  physical removal
```

## Error handling

`ProblemDetailAutoConfiguration` registers `CrudProblemDetailExceptionHandler` by default. It returns RFC 9457 responses with content type `application/problem+json`.

- `404 Not Found` when `EntityNotFoundException` is raised, including missing or soft-deleted resources on `PUT`, `PATCH`, and `DELETE`. `GET /{id}` also returns this body when the handler is active.
- `400 Bad Request` for `MethodArgumentNotValidException`, `ConstraintViolationException`, and `InvalidFilterException`, with an `errors` property that maps each field or filter parameter to its message. Validation groups `OnCreate` and `OnUpdate` are reflected in those field errors.
- `409 Conflict` for `ObjectOptimisticLockingFailureException` (optimistic locking with `@Version`) and `DataIntegrityViolationException` (database constraints such as `UNIQUE`).

Disable the handler with:

```properties
springboot-base.problem-details.enabled=false
```

When it is disabled, `GET /{id}` keeps the previous empty `404` response. The auto-configuration backs off when the application already defines a `CrudProblemDetailExceptionHandler` bean. The handler is ordered at the lowest precedence, so a custom `@RestControllerAdvice`, including [spring-error-suite](https://github.com/Damianp99/spring-error-suite) (`spring-rest-error-handler`), takes precedence when both handle the same exception.

## Testing

- Run `./mvnw verify`. Tests use JUnit 5, AssertJ, Mockito, MockMvc, and an in-memory H2 database for `@DataJpaTest` cases.
- JaCoCo enforces at least 75% line coverage and 65% branch coverage on the bundle.
