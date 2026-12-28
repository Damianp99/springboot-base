# Spring CRUD Base

[![CI](https://github.com/Damianp99/springboot-base/actions/workflows/build.yml/badge.svg)](https://github.com/Damianp99/springboot-base/actions/workflows/build.yml)

Biblioteca Java 21 para estandarizar la logica CRUD en aplicaciones Spring Boot 3.5.16. Ofrece controladores y servicios genericos (tanto de DTO unico como con DTOs separados Create/Update/Response), actualizaciones parciales con PATCH, grupos de validacion Bean Validation (`OnCreate`, `OnUpdate`), mapeo configurable, paginacion, filtrado con Specification, auditoria JPA opcional, soft delete opt-in y hooks de ciclo de vida.

Otros idiomas: [English](README.md), [Italiano](README_IT.md). Notas de version: [CHANGELOG](CHANGELOG.md).

## Caracteristicas

- `BaseService` / `BaseServiceImpl` y `BaseController` genericos para endpoints CRUD de DTO unico
- Jerarquia opcional de DTOs separados (`BaseCrudService`, `BaseCrudServiceImpl`, `BaseCrudController`, `CrudEntityMapper`) para tipos `CreateDTO`, `UpdateDTO` y `ResponseDTO` distintos
- Actualizaciones parciales mediante `PATCH /{id}`, copiando solo las propiedades no nulas (admite tanto POJOs como records de Java)
- Grupos Bean Validation `OnCreate` y `OnUpdate` (que extienden `Default`) conectados a `POST` y `PUT`
- Mapeo de entidades y DTOs mediante `EntityMapper` / `CrudEntityMapper`, con un adaptador ModelMapper por defecto
- Paginacion REST con el `Pageable` de Spring
- Filtrado dinamico mediante `BaseRepository`, `JpaSpecificationExecutor` y `FilterSpecificationBuilder` basado en allowlist en `GET /`
- `BaseAuditableEntity` opcional con marcas de tiempo de auditoria y optimistic locking
- Soft delete opt-in mediante `BaseSoftDeletableEntity`, con filtrado automatico de las filas borradas, `restore` y `hardDelete`
- Manejo de errores RFC 9457 opt-in con `ProblemDetail` (`application/problem+json`) para 404, 400 de validacion y 409 Conflict
- Autoconfiguracion para `ModelMapper`, `EntityMapperFactory` y auditoria JPA opt-in, que se retira cuando la aplicacion define sus propios beans
- Hooks de ciclo de vida alrededor de create, update, patch y delete

## Requisitos

- Java 21
- Spring Boot 3.5.16
- Spring Data JPA, Spring Web y Bean Validation (incluidos por la biblioteca)
- ModelMapper 3.1.1, opcional. Solo hace falta cuando la aplicacion usa el adaptador ModelMapper por defecto

## Instalacion

```xml
<dependency>
  <groupId>io.github.damianp99</groupId>
  <artifactId>springboot-base</artifactId>
  <version>0.1.0</version>
</dependency>
```

No hace falta configuracion adicional: las autoconfiguraciones estan registradas en `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.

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

Cuando los contratos de creacion, actualizacion y respuesta son distintos, extiende directamente `BaseCrudServiceImpl` y `BaseCrudController`. Las clases de DTO unico (`BaseController`, `BaseService`, `BaseServiceImpl`) especializan estos tipos, asi que el codigo existente sigue siendo compatible al 100%.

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

`BaseCrudController<CREATE_DTO, UPDATE_DTO, RESPONSE_DTO, ID>` (y `BaseController<DTO, ID>`) expone:

| Metodo | Ruta | Resultado |
| --- | --- | --- |
| GET | `/` | `Page<RESPONSE_DTO>`, controlado por `Pageable` (`page`, `size`, `sort`) |
| GET | `/{id}` | 200 con el DTO de respuesta, o 404 si no existe |
| POST | `/` | 201 con el DTO creado (validado con `@Validated(OnCreate.class)`) |
| PUT | `/{id}` | 200 con el DTO actualizado (validado con `@Validated(OnUpdate.class)`) |
| PATCH | `/{id}` | 200 con el DTO actualizado parcialmente (solo se aplican los campos no nulos) |
| DELETE | `/{id}` | 204 No Content |

## Grupos de validacion

- `com.crud.springboot_base.validation.OnCreate` y `com.crud.springboot_base.validation.OnUpdate` extienden ambos `jakarta.validation.groups.Default`.
- Las restricciones sin un atributo `groups` explicito siguen ejecutandose tanto en `POST` como en `PUT`.
- Las restricciones anotadas con `groups = OnCreate.class` solo se ejecutan en `POST`; las anotadas con `groups = OnUpdate.class` solo se ejecutan en `PUT`.
- `PATCH /{id}` no aplica las restricciones completas de `OnCreate` ni de `OnUpdate`, para que quien llama pueda enviar solo los campos que quiere cambiar.

## Contrato de comportamiento del servicio

`BaseCrudService` (y `BaseService`) declara `findAll(Pageable)`, `findAll(Specification, Pageable)`, `count(Specification)`, `findById(ID)`, `save(CREATE_DTO)`, `update(ID, UPDATE_DTO)`, `patch(ID, UPDATE_DTO)` y `deleteById(ID)`.

- `update(id, dto)` y `patch(id, dto)` tratan el `id` de la ruta como canonico y realinean la identidad de la entidad antes de guardar.
- `patch(id, dto)` delega en `CrudEntityMapper#patchEntity`, que por defecto usa `PatchUtils.copyNonNullProperties(dto, entity)` (copia solo los campos no nulos de POJOs o records de Java).
- `update`, `patch` y `deleteById` lanzan `jakarta.persistence.EntityNotFoundException` si el recurso no existe.
- `BaseCrudServiceImpl` llama a hooks protegidos sin efecto alrededor de la persistencia:
  - `beforeCreate(CREATE_DTO dto, T entity)` y `afterCreate(T savedEntity)`
  - `beforeUpdate(ID id, UPDATE_DTO dto, T existingEntity)` y `afterUpdate(T savedEntity)`
  - `beforePatch(ID id, UPDATE_DTO dto, T existingEntity)` y `afterPatch(T savedEntity)`
  - `beforeDelete(ID id, T existingEntity)` y `afterDelete(ID id)`

## Mapeo

- `ModelMapper` es una dependencia opcional. Sigue disponible para el adaptador por defecto, pero no se arrastra a las aplicaciones que no la declaran.
- `ModelMapperConfig` y `EntityMapperAutoConfiguration` estan anotadas con `@ConditionalOnClass(ModelMapper.class)`. Si `ModelMapper` no esta en el classpath, esas autoconfiguraciones se retiran y la aplicacion arranca sin beans de ModelMapper.
- `ModelMapperConfig` registra un bean `ModelMapper` (field matching, acceso a campos privados, estrategia `STRICT`) si la aplicacion no define ya uno.
- `EntityMapperAutoConfiguration` registra `ModelMapperEntityMapperFactory` como `EntityMapperFactory` si la aplicacion no proporciona la suya.
- `BaseServiceImpl` y `BaseCrudServiceImpl` dependen solo de `EntityMapper` y `CrudEntityMapper`. Ya no declaran un campo `ModelMapper` ni un constructor que reciba `ModelMapper`, asi que compilan y funcionan aunque `org.modelmapper` no este en el classpath.
- `CrudEntityMapper` define `toDto`, `toEntity`, `updateEntity` y el `patchEntity` por defecto.
- Un mapper MapStruct generado con `@Mapper(componentModel = "spring")` puede implementar `CrudEntityMapper` o `EntityMapper` e inyectarse en los constructores del servicio. No hace falta un bean `ModelMapper` ni una `EntityMapperFactory` basada en ModelMapper.
- Las aplicaciones que usan el adaptador ModelMapper por defecto deben declarar `org.modelmapper:modelmapper`, porque la dependencia es opcional.
- Para usar el adaptador ModelMapper por defecto, envuelve el `ModelMapper` inyectado en `ModelMapperEntityMapper` (DTO unico) o en `ModelMapperCrudEntityMapper` (DTOs separados), como en el inicio rapido. Un bean `EntityMapperFactory` tambien puede crear estos adaptadores con `create(...)` o `createCrud(...)`.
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

## Filtrado

- Extiende `BaseRepository<E, ID>` para tener `JpaRepository` y `JpaSpecificationExecutor` en una sola interfaz.
- Llama a `findAll(spec, pageable)` o `count(spec)` en el servicio. Los resultados se mapean mediante el mapper configurado.
- Los repositorios que solo extienden `JpaRepository` siguen funcionando con `findAll(Pageable)` y con los demas metodos CRUD.

### Filtros dinamicos en GET /

- Sobrescribe `protected FilterSpecificationBuilder<?> filterBuilder()` en `BaseCrudController` (o `BaseController`) para exponer filtros tipados por query params en `GET /` sin cambiar la firma del metodo `list(Pageable)`.
- La allowlist es fail-closed por defecto (`DisallowedFilterPolicy.REJECT`): acepta solo campos y operadores declarados explicitamente e ignora los parametros estandar de paginacion (`page`, `size`, `sort`). Con `.onDisallowed(DisallowedFilterPolicy.IGNORE)` los parametros no permitidos se ignoran en lugar de rechazarse.
- Operadores soportados: `EQ` (`campo=val` o `campo.eq=val`), `LIKE` (`campo.like=val`, contains sin distinguir mayusculas en `String`), `GT` (`campo.gt=val`), `GTE` (`campo.gte=val`), `LT` (`campo.lt=val`), `LTE` (`campo.lte=val`), `IN` (`campo.in=a,b` o repetido) y `BETWEEN` (`campo.between=min,max` o repetido).
- Tipos de campo soportados: `String`, `Long`, `Integer`, `BigDecimal`, `Double`, `Boolean`, `Instant`, `LocalDate`, `UUID` y `Enum`.
- Campos no permitidos, operadores no permitidos o valores no convertibles lanzan `InvalidFilterException` (`400 Bad Request`, devuelta como `application/problem+json` cuando problem details esta activo).
- Si un controlador no sobrescribe `filterBuilder()`, `GET /` sigue siendo compatible al 100% con el comportamiento anterior y delega directamente en `service.findAll(pageable)`. En entidades `SoftDeletable`, `BaseCrudServiceImpl` siempre compone `notDeleted()` con cada specification dinamica, asi que las filas borradas logicamente nunca se exponen.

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

## Auditoria

- Extiende `BaseAuditableEntity` solo en las entidades que necesitan `createdAt`, `updatedAt` (`Instant`) y un campo `@Version` para el optimistic locking.
- La auditoria es opt-in, asi que los slice tests como `@WebMvcTest` quedan libres de la infraestructura de auditoria. Activala con `@EnableJpaAuditing` o con:

```properties
springboot-base.jpa.auditing.enabled=true
```

## Soft delete (opt-in)

- Extiende `BaseSoftDeletableEntity` (que extiende `BaseAuditableEntity` e implementa `SoftDeletable`) en las entidades que deben borrarse logicamente. La tabla necesita las columnas nullable `deleted_at` y `deleted_by`.
- Para estas entidades `deleteById(id)` no elimina la fila: asigna `deletedAt` al instante actual (o al del `DateTimeProvider` configurado) y `deletedBy` cuando hay un `AuditorAware<?>` configurado mediante el setter protegido `setAuditorAware`, y despues ejecuta los hooks habituales `beforeDelete` / `afterDelete`.
- `findById`, `findAll(Pageable)`, `findAll(Specification, Pageable)` y `count(Specification)` excluyen automaticamente las filas borradas logicamente. `update`, `patch` y un segundo `deleteById` sobre una fila ya borrada lanzan `EntityNotFoundException`, igual que para un id inexistente.
- `restore(id)` limpia `deletedAt` y `deletedBy` y devuelve el DTO de respuesta. Lanza `EntityNotFoundException` si el id no existe y `UnsupportedOperationException` si el tipo de entidad no admite soft delete.
- `hardDelete(id)` elimina fisicamente la fila, incluso si ya estaba borrada logicamente. Esta pensado para flujos administrativos o de borrado GDPR.
- `SoftDeleteSpecifications.notDeleted()` y `SoftDeleteSpecifications.onlyDeleted()` estan disponibles para consultas personalizadas, por ejemplo para listar las filas borradas.
- Las entidades soft-deletable necesitan un repositorio que implemente `JpaSpecificationExecutor`, normalmente `BaseRepository`, porque el filtro automatico se aplica mediante specifications.
- Las entidades que no implementan `SoftDeletable` mantienen el borrado fisico y las consultas sin cambios.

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

## Manejo de errores

`ProblemDetailAutoConfiguration` registra `CrudProblemDetailExceptionHandler` de forma predeterminada. Las respuestas siguen RFC 9457 con content type `application/problem+json`.

- `404 Not Found` cuando se lanza `EntityNotFoundException`, tambien para recursos inexistentes o borrados logicamente en `PUT`, `PATCH` y `DELETE`. `GET /{id}` tambien devuelve este cuerpo cuando el handler esta activo.
- `400 Bad Request` para `MethodArgumentNotValidException`, `ConstraintViolationException` e `InvalidFilterException`, con la propiedad `errors` que asocia cada campo o parametro de filtro con su mensaje. Los grupos de validacion `OnCreate` y `OnUpdate` se reflejan en esos errores de campo.
- `409 Conflict` para `ObjectOptimisticLockingFailureException` (optimistic locking con `@Version`) y `DataIntegrityViolationException` (restricciones de base de datos, por ejemplo `UNIQUE`).

Para desactivar el handler:

```properties
springboot-base.problem-details.enabled=false
```

Si esta desactivado, `GET /{id}` conserva el `404` anterior con cuerpo vacio. La autoconfiguracion se retira si la aplicacion ya define un bean `CrudProblemDetailExceptionHandler`. El handler tiene la precedencia mas baja, por lo que un `@RestControllerAdvice` propio, incluido [spring-error-suite](https://github.com/Damianp99/spring-error-suite) (`spring-rest-error-handler`), prevalece cuando ambos manejan la misma excepcion.

## Pruebas

- Ejecuta `./mvnw verify`. Las pruebas usan JUnit 5, AssertJ, Mockito, MockMvc y una base de datos H2 en memoria para los casos `@DataJpaTest`.
- JaCoCo exige al menos un 75% de cobertura de lineas y un 65% de cobertura de ramas en el bundle.
