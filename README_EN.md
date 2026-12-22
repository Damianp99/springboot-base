# Spring CRUD Base

A lightweight Java library for standardized CRUD logic in Spring Boot applications. It provides generic controller and service layers, entity and DTO mapping, pagination, specification filtering, optional JPA auditing, and lifecycle hooks, so a REST resource can be wired with very little code and still be extended where the domain needs it.

Other languages: [Italiano](README_IT.md), [Espanol](README_ES.md). Release notes: [CHANGELOG](CHANGELOG.md).

## Features

- Generic `BaseService` / `BaseServiceImpl` and `BaseController` for reusable CRUD endpoints
- Entity and DTO mapping through `EntityMapper`, with a default ModelMapper adapter
- REST pagination through Spring's `Pageable`
- Dynamic filtering through `BaseRepository` and `JpaSpecificationExecutor`
- Optional `BaseAuditableEntity` with auditing timestamps and optimistic locking
- Logging with Slf4j
- Auto-configuration for `ModelMapper`, `EntityMapperFactory` and opt-in JPA auditing, all of which back off when the application defines its own beans
- Lifecycle hooks around create, update, and delete

## Requirements

- Java 21
- Spring Boot 3.5.x (built against 3.5.3)
- Spring Data JPA, Spring Web, and Bean Validation (pulled in by the library)
- ModelMapper 3.1.1

## Installation

```xml
<dependency>
  <groupId>com.crud</groupId>
  <artifactId>springboot-base</artifactId>
  <version>0.0.1-SNAPSHOT</version>
</dependency>
```

No extra configuration is needed: the auto-configurations are registered in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.

## Quick start

```java
public interface UserRepository extends BaseRepository<User, Long> {
}

@Service
public class UserService extends BaseServiceImpl<User, UserDTO, Long> {
    public UserService(UserRepository repository, ModelMapper mapper) {
        super(repository, mapper, User.class, UserDTO.class);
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

## Endpoints

`BaseController<DTO, ID>` exposes:

| Method | Path | Result |
| --- | --- | --- |
| GET | `/` | `Page<DTO>`, driven by `Pageable` (`page`, `size`, `sort`) |
| GET | `/{id}` | 200 with the DTO, or 404 when not found |
| POST | `/` | 201 with the created DTO (body validated with `@Valid`) |
| PUT | `/{id}` | 200 with the updated DTO (body validated with `@Valid`) |
| DELETE | `/{id}` | 204 No Content |

## Service behavior contract

`BaseService<DTO, ID>` declares `findAll(Pageable)`, `findAll(Specification, Pageable)`, `count(Specification)`, `findById(ID)`, `save(DTO)`, `update(ID, DTO)` and `deleteById(ID)`.

- `update(id, dto)` treats the path `id` as the source of truth and realigns the entity identity before saving.
- `update` and `deleteById` throw `jakarta.persistence.EntityNotFoundException` when the resource does not exist.
- `BaseServiceImpl` calls protected hooks around persistence. They do nothing by default:
  - `beforeCreate(DTO dto, T entity)` and `afterCreate(T savedEntity)`
  - `beforeUpdate(ID id, DTO dto, T existingEntity)` and `afterUpdate(T savedEntity)`
  - `beforeDelete(ID id, T existingEntity)` and `afterDelete(ID id)`

## Mapping

- `ModelMapperConfig` registers a `ModelMapper` bean (field matching, private field access, `STRICT` matching strategy) unless the application already defines one.
- `EntityMapperAutoConfiguration` registers a `ModelMapperEntityMapperFactory` as `EntityMapperFactory` unless the application provides its own.
- `BaseServiceImpl` has two constructors: `(JpaRepository, ModelMapper, Class<T>, Class<DTO>)`, which wraps the mapper in `ModelMapperEntityMapper`, and `(JpaRepository, EntityMapper<T, DTO>, Class<T>, Class<DTO>)` for a custom mapper, for example one built with MapStruct.
- `EntityMapper<E, D>` defines `toDto`, `toEntity` and `updateEntity`.

## Filtering

- Extend `BaseRepository<E, ID>` to get `JpaRepository` and `JpaSpecificationExecutor` in one interface.
- Call `findAll(spec, pageable)` or `count(spec)` on the service. Results are mapped through `EntityMapper`.
- These two methods require a repository that implements `JpaSpecificationExecutor`. Repositories that only extend `JpaRepository` keep working with `findAll(Pageable)` and the other CRUD methods.

## Auditing

- Extend `BaseAuditableEntity` only on entities that need `createdAt`, `updatedAt` (`Instant`) and a `@Version` field for optimistic locking.
- Entities that do not extend it keep their current mapping.
- Auditing is opt-in, which keeps slice tests such as `@WebMvcTest` free of auditing infrastructure. Enable it in the application:

```java
@SpringBootApplication
@EnableJpaAuditing
public class Application {
}
```

or set the property handled by `JpaAuditingAutoConfiguration`:

```properties
springboot-base.jpa.auditing.enabled=true
```

## Error handling

HTTP error rendering is left to the host application. To turn `EntityNotFoundException` and validation errors into RFC 9457 / RFC 7807 problem responses, combine this library with [spring-error-suite](https://github.com/Damianp99/spring-error-suite) (`spring-rest-error-handler`).

## Testing

- Run `./mvnw verify`. Tests use JUnit 5, AssertJ, Mockito and an in-memory H2 database for `@DataJpaTest` cases.
- JaCoCo enforces at least 75% line coverage and 65% branch coverage on the bundle.
- Structure tests with clear Arrange/Act/Assert intent and use `@Nested` to model behavior contexts.
- Use Mockito verification only for meaningful interactions, not implementation details.
- Keep one web-level compatibility test for cross-library contracts and focused unit tests for service branches.
