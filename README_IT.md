# Spring CRUD Base

[![CI](https://github.com/Damianp99/springboot-base/actions/workflows/build.yml/badge.svg)](https://github.com/Damianp99/springboot-base/actions/workflows/build.yml)

Libreria Java 21 per standardizzare la logica CRUD in applicazioni Spring Boot 3.5.16. Offre controller e service generici (sia a DTO singolo sia con DTO separati Create/Update/Response), aggiornamenti parziali via PATCH, gruppi di validazione Bean Validation (`OnCreate`, `OnUpdate`), mapping configurabile, paginazione, filtri con Specification, auditing JPA opzionale, soft delete opt-in e hook di ciclo di vita.

Altre lingue: [English](README.md), [Espanol](README_ES.md). Note di rilascio: [CHANGELOG](CHANGELOG.md).

## Funzionalita

- `BaseService` / `BaseServiceImpl` e `BaseController` generici per endpoint CRUD a DTO singolo
- Gerarchia opzionale a DTO separati (`BaseCrudService`, `BaseCrudServiceImpl`, `BaseCrudController`, `CrudEntityMapper`) per `CreateDTO`, `UpdateDTO` e `ResponseDTO` distinti
- Aggiornamenti parziali tramite `PATCH /{id}`, con copia dei soli campi non null (supporta sia POJO sia record Java)
- Gruppi Bean Validation `OnCreate` e `OnUpdate` (che estendono `Default`) collegati a `POST` e `PUT`
- Mapping Entity/DTO tramite `EntityMapper` / `CrudEntityMapper`, con adapter ModelMapper predefinito
- Paginazione REST con il `Pageable` di Spring
- Filtri dinamici tramite `BaseRepository`, `JpaSpecificationExecutor` e `FilterSpecificationBuilder` basato su allowlist su `GET /`
- `BaseAuditableEntity` opzionale con timestamp di auditing e optimistic locking
- Soft delete opt-in tramite `BaseSoftDeletableEntity`, con filtro automatico delle righe cancellate, `restore` e `hardDelete`
- Gestione errori RFC 9457 opt-in con `ProblemDetail` (`application/problem+json`) per 404, 400 di validazione e 409 Conflict
- Auto-configurazione per `ModelMapper`, `EntityMapperFactory` e auditing JPA opt-in, che si ritira quando l'applicazione definisce i propri bean
- Hook di ciclo di vita intorno a create, update, patch e delete

## Requisiti

- Java 21
- Spring Boot 3.5.16
- Spring Data JPA, Spring Web e Bean Validation (portati dalla libreria)
- ModelMapper 3.1.1, opzionale. Serve solo quando l'applicazione usa l'adapter ModelMapper predefinito

## Installazione

```xml
<dependency>
  <groupId>io.github.damianp99</groupId>
  <artifactId>springboot-base</artifactId>
  <version>0.1.0</version>
</dependency>
```

Non serve alcuna configurazione aggiuntiva: le auto-configurazioni sono registrate in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.

## Integrazione rapida (DTO singolo)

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

## DTO separati (Create / Update / Response)

Quando i contratti di creazione, aggiornamento e risposta sono distinti, estendi direttamente `BaseCrudServiceImpl` e `BaseCrudController`. Le classi a DTO singolo (`BaseController`, `BaseService`, `BaseServiceImpl`) specializzano questi tipi, quindi il codice esistente resta compatibile al 100%.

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

## Endpoint esposti

`BaseCrudController<CREATE_DTO, UPDATE_DTO, RESPONSE_DTO, ID>` (e `BaseController<DTO, ID>`) espone:

| Metodo | Path | Risultato |
| --- | --- | --- |
| GET | `/` | `Page<RESPONSE_DTO>`, guidato da `Pageable` (`page`, `size`, `sort`) |
| GET | `/{id}` | 200 con il DTO di risposta, oppure 404 se non trovato |
| POST | `/` | 201 con il DTO creato (validato con `@Validated(OnCreate.class)`) |
| PUT | `/{id}` | 200 con il DTO aggiornato (validato con `@Validated(OnUpdate.class)`) |
| PATCH | `/{id}` | 200 con il DTO aggiornato parzialmente (applicati solo i campi non null) |
| DELETE | `/{id}` | 204 No Content |

## Gruppi di validazione

- `com.crud.springboot_base.validation.OnCreate` e `com.crud.springboot_base.validation.OnUpdate` estendono entrambi `jakarta.validation.groups.Default`.
- I vincoli senza un attributo `groups` esplicito continuano a essere verificati sia su `POST` sia su `PUT`.
- I vincoli annotati con `groups = OnCreate.class` valgono solo su `POST`; quelli annotati con `groups = OnUpdate.class` valgono solo su `PUT`.
- `PATCH /{id}` non applica i vincoli completi di `OnCreate` o `OnUpdate`, cosi il chiamante puo inviare solo i campi che vuole modificare.

## Contratto di comportamento del service

`BaseCrudService` (e `BaseService`) dichiara `findAll(Pageable)`, `findAll(Specification, Pageable)`, `count(Specification)`, `findById(ID)`, `save(CREATE_DTO)`, `update(ID, UPDATE_DTO)`, `patch(ID, UPDATE_DTO)` e `deleteById(ID)`.

- `update(id, dto)` e `patch(id, dto)` considerano canonico l'`id` del path e riallineano l'identita dell'entita prima del salvataggio.
- `patch(id, dto)` delega a `CrudEntityMapper#patchEntity`, che per default usa `PatchUtils.copyNonNullProperties(dto, entity)` (copia solo i campi non null da POJO o record Java).
- `update`, `patch` e `deleteById` sollevano `jakarta.persistence.EntityNotFoundException` se la risorsa non esiste.
- `BaseCrudServiceImpl` chiama hook protetti senza effetto intorno alla persistenza:
  - `beforeCreate(CREATE_DTO dto, T entity)` e `afterCreate(T savedEntity)`
  - `beforeUpdate(ID id, UPDATE_DTO dto, T existingEntity)` e `afterUpdate(T savedEntity)`
  - `beforePatch(ID id, UPDATE_DTO dto, T existingEntity)` e `afterPatch(T savedEntity)`
  - `beforeDelete(ID id, T existingEntity)` e `afterDelete(ID id)`

## Mapping

- `ModelMapper` e una dipendenza opzionale. Resta disponibile per l'adapter predefinito, ma non viene trascinata nelle applicazioni che non la dichiarano.
- `ModelMapperConfig` e `EntityMapperAutoConfiguration` sono annotate con `@ConditionalOnClass(ModelMapper.class)`. Se `ModelMapper` non e nel classpath, queste auto-configurazioni si ritirano e l'applicazione parte senza bean ModelMapper.
- `ModelMapperConfig` registra un bean `ModelMapper` (field matching, accesso ai campi privati, strategia `STRICT`) se l'applicazione non ne definisce gia uno.
- `EntityMapperAutoConfiguration` registra `ModelMapperEntityMapperFactory` come `EntityMapperFactory` se l'applicazione non ne fornisce una propria.
- `BaseServiceImpl` e `BaseCrudServiceImpl` dipendono solo da `EntityMapper` e `CrudEntityMapper`. Non dichiarano piu un campo `ModelMapper` ne un costruttore che riceve `ModelMapper`, quindi compilano e funzionano anche senza `org.modelmapper` nel classpath.
- `CrudEntityMapper` definisce `toDto`, `toEntity`, `updateEntity` e il `patchEntity` predefinito.
- Un mapper MapStruct generato con `@Mapper(componentModel = "spring")` puo implementare `CrudEntityMapper` o `EntityMapper` ed essere iniettato nei costruttori del service. Non servono un bean `ModelMapper` ne una `EntityMapperFactory` basata su ModelMapper.
- Le applicazioni che usano l'adapter ModelMapper predefinito devono dichiarare `org.modelmapper:modelmapper`, perche la dipendenza e opzionale.
- Per usare l'adapter ModelMapper predefinito, avvolgi il `ModelMapper` iniettato in `ModelMapperEntityMapper` (DTO singolo) o in `ModelMapperCrudEntityMapper` (DTO separati), come nel quick start. Anche un bean `EntityMapperFactory` puo creare questi adapter con `create(...)` o `createCrud(...)`.
- Migrazione per chi usa gia ModelMapper: una sottoclasse che chiamava `super(repository, mapper, Entity.class, Dto.class)` con un `ModelMapper` ora deve avvolgerlo, per esempio `super(repository, new ModelMapperEntityMapper<>(mapper, Entity.class, Dto.class), Entity.class, Dto.class)`. Per `BaseCrudServiceImpl` usa `new ModelMapperCrudEntityMapper<>(mapper, Entity.class, ResponseDto.class)`. Una sottoclasse che leggeva il campo rimosso `protected final ModelMapper mapper` deve tenere un proprio riferimento al `ModelMapper` iniettato, oppure leggerlo dall'adapter con `getModelMapper()`.

Esempio MapStruct con DTO separati:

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

Per un DTO singolo, implementa `EntityMapper<Product, ProductDto>` allo stesso modo e passalo a `BaseServiceImpl`.

## Filtri

- Estendi `BaseRepository<E, ID>` per avere `JpaRepository` e `JpaSpecificationExecutor` nella stessa interfaccia.
- Chiama `findAll(spec, pageable)` o `count(spec)` sul service. I risultati vengono mappati tramite il mapper configurato.
- I repository che estendono solo `JpaRepository` continuano a funzionare con `findAll(Pageable)` e con gli altri metodi CRUD.

### Filtri dinamici su GET /

- Fai override di `protected FilterSpecificationBuilder<?> filterBuilder()` su `BaseCrudController` (o `BaseController`) per esporre filtri tipizzati sui query param di `GET /` senza modificare la firma del metodo `list(Pageable)`.
- L'allowlist e fail-closed per default (`DisallowedFilterPolicy.REJECT`): accetta solo campi e operatori dichiarati esplicitamente e ignora i parametri standard di paginazione (`page`, `size`, `sort`). Con `.onDisallowed(DisallowedFilterPolicy.IGNORE)` i parametri non ammessi vengono ignorati invece di essere rifiutati.
- Operatori supportati: `EQ` (`campo=val` o `campo.eq=val`), `LIKE` (`campo.like=val`, contains case-insensitive su `String`), `GT` (`campo.gt=val`), `GTE` (`campo.gte=val`), `LT` (`campo.lt=val`), `LTE` (`campo.lte=val`), `IN` (`campo.in=a,b` o ripetuto) e `BETWEEN` (`campo.between=min,max` o ripetuto).
- Tipi di campo supportati: `String`, `Long`, `Integer`, `BigDecimal`, `Double`, `Boolean`, `Instant`, `LocalDate`, `UUID` ed `Enum`.
- Campi non consentiti, operatori non consentiti o valori non convertibili lanciano `InvalidFilterException` (`400 Bad Request`, restituita come `application/problem+json` quando i problem details sono attivi).
- Se un controller non fa override di `filterBuilder()`, `GET /` resta compatibile al 100% con il comportamento precedente e delega direttamente a `service.findAll(pageable)`. Sulle entita `SoftDeletable`, `BaseCrudServiceImpl` compone sempre `notDeleted()` con ogni specification dinamica, cosi le righe cancellate logicamente non vengono mai esposte.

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

- Estendi `BaseAuditableEntity` solo sulle entita che hanno bisogno di `createdAt`, `updatedAt` (`Instant`) e di un campo `@Version` per l'optimistic locking.
- L'auditing e opt-in, cosi gli slice test come `@WebMvcTest` restano liberi dall'infrastruttura di auditing. Abilitalo con `@EnableJpaAuditing` oppure con:

```properties
springboot-base.jpa.auditing.enabled=true
```

## Soft delete (opt-in)

- Estendi `BaseSoftDeletableEntity` (che estende `BaseAuditableEntity` e implementa `SoftDeletable`) sulle entita che devono essere cancellate logicamente. La tabella deve avere le colonne nullable `deleted_at` e `deleted_by`.
- Per queste entita `deleteById(id)` non rimuove la riga: imposta `deletedAt` all'istante corrente (o a quello del `DateTimeProvider` configurato) e `deletedBy` quando e configurato un `AuditorAware<?>` tramite il setter protetto `setAuditorAware`, poi esegue i normali hook `beforeDelete` / `afterDelete`.
- `findById`, `findAll(Pageable)`, `findAll(Specification, Pageable)` e `count(Specification)` escludono automaticamente le righe cancellate logicamente. `update`, `patch` e una seconda `deleteById` su una riga gia cancellata sollevano `EntityNotFoundException`, come per un id inesistente.
- `restore(id)` azzera `deletedAt` e `deletedBy` e restituisce il DTO di risposta. Solleva `EntityNotFoundException` se l'id non esiste e `UnsupportedOperationException` se il tipo di entita non supporta il soft delete.
- `hardDelete(id)` rimuove fisicamente la riga, anche se gia cancellata logicamente. E pensato per flussi amministrativi o di cancellazione GDPR.
- `SoftDeleteSpecifications.notDeleted()` e `SoftDeleteSpecifications.onlyDeleted()` sono disponibili per query personalizzate, ad esempio per elencare le righe cancellate.
- Le entita soft-deletable richiedono un repository che implementa `JpaSpecificationExecutor`, in genere `BaseRepository`, perche il filtro automatico viene applicato tramite specification.
- Le entita che non implementano `SoftDeletable` mantengono la cancellazione fisica e le query invariate.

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

## Gestione errori

`ProblemDetailAutoConfiguration` registra `CrudProblemDetailExceptionHandler` per impostazione predefinita. Le risposte seguono RFC 9457 con content type `application/problem+json`.

- `404 Not Found` quando viene sollevata `EntityNotFoundException`, anche per risorse mancanti o cancellate logicamente su `PUT`, `PATCH` e `DELETE`. Anche `GET /{id}` restituisce questo corpo quando l'handler e attivo.
- `400 Bad Request` per `MethodArgumentNotValidException`, `ConstraintViolationException` e `InvalidFilterException`, con la property `errors` che mappa ogni campo o parametro di filtro al relativo messaggio. I gruppi di validazione `OnCreate` e `OnUpdate` si riflettono in questi errori di campo.
- `409 Conflict` per `ObjectOptimisticLockingFailureException` (optimistic locking con `@Version`) e `DataIntegrityViolationException` (vincoli del database, ad esempio `UNIQUE`).

Per disattivare l'handler:

```properties
springboot-base.problem-details.enabled=false
```

Se e disattivato, `GET /{id}` mantiene il precedente `404` con corpo vuoto. L'auto-configurazione si ritira se l'applicazione definisce gia un bean `CrudProblemDetailExceptionHandler`. L'handler ha la precedenza piu bassa, quindi un `@RestControllerAdvice` personalizzato, incluso [spring-error-suite](https://github.com/Damianp99/spring-error-suite) (`spring-rest-error-handler`), prevale quando entrambi gestiscono la stessa eccezione.

## Test

- Esegui `./mvnw verify`. I test usano JUnit 5, AssertJ, Mockito, MockMvc e un database H2 in memoria per i casi `@DataJpaTest`.
- JaCoCo richiede almeno il 75% di copertura delle righe e il 65% di copertura dei branch sul bundle.
