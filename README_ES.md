# Spring CRUD Base

Biblioteca Java 21 para estandarizar la logica CRUD en aplicaciones Spring Boot 3.5.3. Ofrece controladores y servicios genericos (tanto de DTO unico como con DTOs separados Create/Update/Response), actualizaciones parciales con PATCH, grupos de validacion Bean Validation (`OnCreate`, `OnUpdate`), mapeo configurable, paginacion, filtrado con Specification, auditoria JPA opcional, soft delete opt-in y hooks de ciclo de vida.

Otros idiomas: [English](README.md), [Italiano](README_IT.md). Notas de version: [CHANGELOG](CHANGELOG.md).

## Caracteristicas

- `BaseService` / `BaseServiceImpl` y `BaseController` genericos para endpoints CRUD de DTO unico
- Jerarquia opcional de DTOs separados (`BaseCrudService`, `BaseCrudServiceImpl`, `BaseCrudController`, `CrudEntityMapper`) para `CreateDTO`, `UpdateDTO` y `ResponseDTO`
- Actualizaciones parciales mediante `PATCH /{id}` copiando solo campos no nulos (soporta POJOs y records de Java)
- Grupos Bean Validation `OnCreate` y `OnUpdate` (extienden `Default`) conectados en `POST` y `PUT`
- Mapeo Entity/DTO con `EntityMapper` / `CrudEntityMapper`, con adaptador ModelMapper por defecto
- Paginacion REST con `Pageable`
- Filtrado dinamico con `BaseRepository`, `JpaSpecificationExecutor` y `FilterSpecificationBuilder` con allowlist fail-closed en `GET /`
- `BaseAuditableEntity` opcional con timestamps de auditoria y optimistic locking
- Soft delete opt-in mediante `BaseSoftDeletableEntity`, con filtrado automatico de las filas borradas, `restore` y `hardDelete`
- Manejo de errores RFC 9457 opt-in con `ProblemDetail` (`application/problem+json`) para 404, 400 de validacion y 409 Conflict
- Autoconfiguracion para `ModelMapper`, `EntityMapperFactory` y auditoria JPA opt-in
- Hooks de ciclo de vida en create, update, patch y delete

## Requisitos

- Java 21
- Spring Boot 3.5.3

## Instalacion

```xml
<dependency>
  <groupId>io.github.damianp99</groupId>
  <artifactId>springboot-base</artifactId>
  <version>0.1.0</version>
</dependency>
```

## Inicio rapido (DTO unico)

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

## DTOs separados (Create / Update / Response)

Cuando los contratos de creacion, actualizacion y respuesta son distintos, extiende `BaseCrudServiceImpl` y `BaseCrudController`. Las clases de DTO unico mantienen compatibilidad al 100%.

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

## Endpoints expuestos

| Metodo | Ruta | Resultado |
| --- | --- | --- |
| GET | `/` | `Page<RESPONSE_DTO>` paginado con `Pageable` |
| GET | `/{id}` | 200 con el DTO, o 404 si no existe |
| POST | `/` | 201 con el DTO creado (`@Validated(OnCreate.class)`) |
| PUT | `/{id}` | 200 con el DTO actualizado (`@Validated(OnUpdate.class)`) |
| PATCH | `/{id}` | 200 con actualizacion parcial (solo campos no nulos) |
| DELETE | `/{id}` | 204 No Content |

## Filtros dinamicos en GET /

- Extiende `BaseRepository<E, ID>` para tener `JpaRepository` y `JpaSpecificationExecutor` en una sola interfaz.
- Sobrescribe `protected FilterSpecificationBuilder<?> filterBuilder()` en `BaseCrudController` (o `BaseController`) para habilitar filtros dinamicos por query params en `GET /` sin cambiar la firma publica `list(Pageable)`.
- La allowlist es fail-closed por defecto (`DisallowedFilterPolicy.REJECT`): acepta solo campos y operadores declarados e ignora los parametros estandar de paginacion (`page`, `size`, `sort`). Con `.onDisallowed(DisallowedFilterPolicy.IGNORE)` los parametros no permitidos se ignoran.
- Operadores soportados: `EQ` (`campo=val` o `campo.eq=val`), `LIKE` (`campo.like=val`, contains sin distinguir mayusculas en `String`), `GT`, `GTE`, `LT`, `LTE`, `IN` (`campo.in=a,b` o repetido) y `BETWEEN` (`campo.between=min,max` o repetido).
- Tipos soportados: `String`, `Long`, `Integer`, `BigDecimal`, `Double`, `Boolean`, `Instant`, `LocalDate`, `UUID` y `Enum`.
- Campos u operadores no permitidos y valores no convertibles lanzan `InvalidFilterException` (`400 Bad Request`, mapeada como `application/problem+json` cuando problem details esta activo).
- Si `filterBuilder()` no se sobrescribe, `GET /` mantiene el comportamiento anterior (`service.findAll(pageable)`). En entidades `SoftDeletable`, `BaseCrudServiceImpl` siempre compone `notDeleted()` con cada `Specification`, evitando exponer registros borrados logicamente.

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
```

## Soft delete (opt-in)

- Extiende `BaseSoftDeletableEntity` (que extiende `BaseAuditableEntity` e implementa `SoftDeletable`) en las entidades que deben borrarse logicamente. La tabla necesita las columnas nullable `deleted_at` y `deleted_by`.
- Para estas entidades `deleteById(id)` no elimina la fila: asigna `deletedAt` al instante actual (o al del `DateTimeProvider` configurado) y `deletedBy` cuando hay un `AuditorAware<?>` configurado mediante el setter protegido `setAuditorAware`, ejecutando los hooks habituales `beforeDelete` / `afterDelete`.
- `findById`, `findAll(Pageable)`, `findAll(Specification, Pageable)` y `count(Specification)` excluyen automaticamente las filas borradas logicamente. `update`, `patch` y un segundo `deleteById` sobre una fila ya borrada lanzan `EntityNotFoundException`, igual que para un id inexistente.
- `restore(id)` limpia `deletedAt` y `deletedBy` y devuelve el DTO de respuesta. Lanza `EntityNotFoundException` si el id no existe y `UnsupportedOperationException` si el tipo de entidad no admite soft delete.
- `hardDelete(id)` elimina fisicamente la fila, incluso si ya estaba borrada logicamente. Esta pensado para flujos administrativos o de borrado GDPR.
- `SoftDeleteSpecifications.notDeleted()` y `SoftDeleteSpecifications.onlyDeleted()` estan disponibles para consultas personalizadas, por ejemplo para listar las filas borradas.
- Las entidades soft-deletable necesitan un repositorio que implemente `JpaSpecificationExecutor`, normalmente `BaseRepository`, porque el filtro automatico se aplica mediante specifications.
- Las entidades que no implementan `SoftDeletable` mantienen el borrado fisico y las consultas sin cambios.

## Notas de comportamiento

- `OnCreate` y `OnUpdate` extienden `jakarta.validation.groups.Default`: las restricciones sin grupo siguen aplicandose en `POST` y `PUT`, mientras que las restricciones con grupo solo se aplican en su operacion correspondiente.
- `update(id, dto)` y `patch(id, dto)` tratan el `id` de la ruta como canonico y realinean la identidad de la entidad antes de guardar.
- `update`, `patch` y `deleteById` lanzan `jakarta.persistence.EntityNotFoundException` si el recurso no existe.
- `BaseCrudServiceImpl` expone hooks protegidos alrededor de la persistencia: `beforeCreate`/`afterCreate`, `beforeUpdate`/`afterUpdate`, `beforePatch`/`afterPatch`, `beforeDelete`/`afterDelete`.
- `findAll(spec, pageable)` y `count(spec)` requieren un repositorio que implemente `JpaSpecificationExecutor`, normalmente `BaseRepository`.
- La auditoria JPA es opt-in: activa `@EnableJpaAuditing` o define `springboot-base.jpa.auditing.enabled=true`.
## Manejo de errores

`ProblemDetailAutoConfiguration` registra `CrudProblemDetailExceptionHandler` de forma predeterminada. Las respuestas siguen RFC 9457 con content type `application/problem+json`.

- `404 Not Found` cuando se lanza `EntityNotFoundException`, tambien para recursos inexistentes o borrados logicamente en `PUT`, `PATCH` y `DELETE`. `GET /{id}` tambien devuelve este cuerpo cuando el handler esta activo.
- `400 Bad Request` para `MethodArgumentNotValidException` y `ConstraintViolationException`, con la propiedad `errors` que asocia cada campo con su mensaje. Los grupos `OnCreate` y `OnUpdate` se reflejan en esos errores de campo.
- `409 Conflict` para `ObjectOptimisticLockingFailureException` (optimistic locking con `@Version`) y `DataIntegrityViolationException` (restricciones de base de datos, por ejemplo `UNIQUE`).

Para desactivar el handler:

```properties
springboot-base.problem-details.enabled=false
```

Si esta desactivado, `GET /{id}` conserva el `404` anterior con cuerpo vacio. La autoconfiguracion se retira si la aplicacion ya define un bean `CrudProblemDetailExceptionHandler`. El handler tiene la precedencia mas baja, por lo que un `@RestControllerAdvice` propio, incluido [spring-error-suite](https://github.com/Damianp99/spring-error-suite) (`spring-rest-error-handler`), prevalece cuando ambos manejan la misma excepcion.

## Mapeo

- `ModelMapper` es una dependencia opcional. Sigue disponible para el adaptador por defecto, pero no se arrastra a las aplicaciones que no la declaran.
- `ModelMapperConfig` y `EntityMapperAutoConfiguration` estan anotadas con `@ConditionalOnClass(ModelMapper.class)`. Si `ModelMapper` no esta en el classpath, esas autoconfiguraciones se retiran y la aplicacion arranca sin beans de ModelMapper.
- `ModelMapperConfig` registra un bean `ModelMapper` (field matching, acceso a campos privados, estrategia `STRICT`) si la aplicacion no define ya uno.
- `EntityMapperAutoConfiguration` registra `ModelMapperEntityMapperFactory` como `EntityMapperFactory` si la aplicacion no proporciona la suya.
- `BaseServiceImpl` y `BaseCrudServiceImpl` dependen solo de `EntityMapper` y `CrudEntityMapper`. Ya no declaran un campo `ModelMapper` ni un constructor que reciba `ModelMapper`, asi que compilan y funcionan aunque `org.modelmapper` no este en el classpath.
- `CrudEntityMapper` define `toDto`, `toEntity`, `updateEntity` y el `patchEntity` por defecto.
- Un mapper MapStruct generado con `@Mapper(componentModel = "spring")` puede implementar `CrudEntityMapper` o `EntityMapper` e inyectarse en los constructores del servicio. No hace falta un bean `ModelMapper` ni una `EntityMapperFactory` basada en ModelMapper.
- Las aplicaciones que usan el adaptador ModelMapper por defecto deben declarar `org.modelmapper:modelmapper`, porque la dependencia es opcional.
- Para usar el adaptador ModelMapper por defecto, envuelve el `ModelMapper` inyectado en `ModelMapperEntityMapper` (DTO unico) o en `ModelMapperCrudEntityMapper` (DTOs separados), como en el quick start. Un bean `EntityMapperFactory` tambien puede crear estos adaptadores con `create(...)` o `createCrud(...)`.
- Migracion para quien ya usa ModelMapper: una subclase que llamaba a `super(repository, mapper, Entity.class, Dto.class)` con un `ModelMapper` ahora debe envolverlo, por ejemplo `super(repository, new ModelMapperEntityMapper<>(mapper, Entity.class, Dto.class), Entity.class, Dto.class)`. Para `BaseCrudServiceImpl` usa `new ModelMapperCrudEntityMapper<>(mapper, Entity.class, ResponseDto.class)`. Una subclase que leia el campo eliminado `protected final ModelMapper mapper` debe guardar su propia referencia al `ModelMapper` inyectado, o leerlo desde el adaptador con `getModelMapper()`.

Ejemplo MapStruct con DTOs separados:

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

Para un DTO unico, implementa `EntityMapper<Product, ProductDto>` del mismo modo y pasalo a `BaseServiceImpl`.
