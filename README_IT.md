# Spring CRUD Base

Libreria Java 21 per standardizzare la logica CRUD in applicazioni Spring Boot 3.5.3. Offre controller e service generici (sia a DTO singolo sia con DTO separati Create/Update/Response), aggiornamenti parziali via PATCH, gruppi di validazione Bean Validation (`OnCreate`, `OnUpdate`), mapping configurabile, paginazione, filtri con Specification, auditing JPA opzionale, soft delete opt-in e hook di ciclo di vita.

Altre lingue: [English](README.md), [Espanol](README_ES.md). Note di rilascio: [CHANGELOG](CHANGELOG.md).

## Funzionalita

- `BaseService` / `BaseServiceImpl` e `BaseController` generici per endpoint CRUD a DTO singolo
- Gerarchia opzionale a DTO separati (`BaseCrudService`, `BaseCrudServiceImpl`, `BaseCrudController`, `CrudEntityMapper`) per `CreateDTO`, `UpdateDTO` e `ResponseDTO`
- Aggiornamenti parziali tramite `PATCH /{id}` con copia dei soli campi non null (supporta POJO e record Java)
- Gruppi Bean Validation `OnCreate` e `OnUpdate` (estendono `Default`) cablati su `POST` e `PUT`
- Mapping Entity/DTO tramite `EntityMapper` / `CrudEntityMapper`, con adapter ModelMapper predefinito
- Paginazione REST con `Pageable`
- Filtri dinamici tramite `BaseRepository` e `JpaSpecificationExecutor`
- `BaseAuditableEntity` opzionale con timestamp di auditing e optimistic locking
- Soft delete opt-in tramite `BaseSoftDeletableEntity`, con filtro automatico delle righe cancellate, `restore` e `hardDelete`
- Gestione errori RFC 9457 opt-in con `ProblemDetail` (`application/problem+json`) per 404, 400 di validazione e 409 Conflict
- Auto-configurazione per `ModelMapper`, `EntityMapperFactory` e auditing JPA opt-in
- Hook di ciclo di vita su create, update, patch e delete

## Requisiti

- Java 21
- Spring Boot 3.5.3

## Installazione

```xml
<dependency>
  <groupId>io.github.damianp99</groupId>
  <artifactId>springboot-base</artifactId>
  <version>0.1.0</version>
</dependency>
```

## Integrazione rapida (DTO singolo)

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

## DTO separati (Create / Update / Response)

Quando i contratti di creazione, aggiornamento e risposta sono distinti, estendi `BaseCrudServiceImpl` e `BaseCrudController`. Le classi a DTO singolo restano retrocompatibili al 100%.

```java
@Service
public class ProductService
        extends BaseCrudServiceImpl<Product, CreateProductDto, UpdateProductDto, ProductResponseDto, Long> {
    public ProductService(ProductRepository repository, ModelMapper mapper) {
        super(repository, mapper, Product.class, ProductResponseDto.class);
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

| Metodo | Path | Risultato |
| --- | --- | --- |
| GET | `/` | `Page<RESPONSE_DTO>` paginato con `Pageable` |
| GET | `/{id}` | 200 con il DTO, oppure 404 se non trovato |
| POST | `/` | 201 con il DTO creato (`@Validated(OnCreate.class)`) |
| PUT | `/{id}` | 200 con il DTO aggiornato (`@Validated(OnUpdate.class)`) |
| PATCH | `/{id}` | 200 con aggiornamento parziale (solo campi non null) |
| DELETE | `/{id}` | 204 No Content |

## Note di comportamento

- `OnCreate` e `OnUpdate` estendono `jakarta.validation.groups.Default`: i vincoli senza gruppo continuano a valere su `POST` e `PUT`, mentre i vincoli con gruppo si applicano solo all'operazione corrispondente.
- `update(id, dto)` e `patch(id, dto)` considerano canonico l'`id` del path e riallineano l'identita dell'entita prima del salvataggio.
- `update`, `patch` e `deleteById` sollevano `jakarta.persistence.EntityNotFoundException` se la risorsa non esiste.
- `BaseCrudServiceImpl` espone hook protetti intorno alla persistenza: `beforeCreate`/`afterCreate`, `beforeUpdate`/`afterUpdate`, `beforePatch`/`afterPatch`, `beforeDelete`/`afterDelete`.
- `findAll(spec, pageable)` e `count(spec)` richiedono un repository che implementa `JpaSpecificationExecutor`, in genere `BaseRepository`.
- L'auditing JPA e opt-in: abilita `@EnableJpaAuditing` oppure imposta `springboot-base.jpa.auditing.enabled=true`.
## Soft delete (opt-in)

- Estendi `BaseSoftDeletableEntity` (che estende `BaseAuditableEntity` e implementa `SoftDeletable`) sulle entita che devono essere cancellate logicamente. La tabella deve avere le colonne nullable `deleted_at` e `deleted_by`.
- Per queste entita `deleteById(id)` non rimuove la riga: imposta `deletedAt` all'istante corrente (o a quello del `DateTimeProvider` configurato) e `deletedBy` quando e configurato un `AuditorAware<?>` tramite il setter protetto `setAuditorAware`, eseguendo i normali hook `beforeDelete` / `afterDelete`.
- `findById`, `findAll(Pageable)`, `findAll(Specification, Pageable)` e `count(Specification)` escludono automaticamente le righe cancellate logicamente. `update`, `patch` e una seconda `deleteById` su una riga gia cancellata sollevano `EntityNotFoundException`, come per un id inesistente.
- `restore(id)` azzera `deletedAt` e `deletedBy` e restituisce il DTO di risposta. Solleva `EntityNotFoundException` se l'id non esiste e `UnsupportedOperationException` se il tipo di entita non supporta il soft delete.
- `hardDelete(id)` rimuove fisicamente la riga, anche se gia cancellata logicamente. E pensato per flussi amministrativi o di cancellazione GDPR.
- `SoftDeleteSpecifications.notDeleted()` e `SoftDeleteSpecifications.onlyDeleted()` sono disponibili per query personalizzate, ad esempio per elencare le righe cancellate.
- Le entita soft-deletable richiedono un repository che implementa `JpaSpecificationExecutor`, in genere `BaseRepository`, perche il filtro automatico viene applicato tramite specification.
- Le entita che non implementano `SoftDeletable` mantengono la cancellazione fisica e le query invariate.

## Gestione errori

`ProblemDetailAutoConfiguration` registra `CrudProblemDetailExceptionHandler` per impostazione predefinita. Le risposte seguono RFC 9457 con content type `application/problem+json`.

- `404 Not Found` quando viene sollevata `EntityNotFoundException`, anche per risorse mancanti o cancellate logicamente su `PUT`, `PATCH` e `DELETE`. Anche `GET /{id}` restituisce questo corpo quando l'handler e attivo.
- `400 Bad Request` per `MethodArgumentNotValidException` e `ConstraintViolationException`, con la property `errors` che mappa ogni campo al relativo messaggio. I gruppi `OnCreate` e `OnUpdate` si riflettono in questi errori di campo.
- `409 Conflict` per `ObjectOptimisticLockingFailureException` (optimistic locking con `@Version`) e `DataIntegrityViolationException` (vincoli del database, ad esempio `UNIQUE`).

Per disattivare l'handler:

```properties
springboot-base.problem-details.enabled=false
```

Se e disattivato, `GET /{id}` mantiene il precedente `404` con corpo vuoto. L'auto-configurazione si ritira se l'applicazione definisce gia un bean `CrudProblemDetailExceptionHandler`. L'handler ha la precedenza piu bassa, quindi un `@RestControllerAdvice` personalizzato, incluso [spring-error-suite](https://github.com/Damianp99/spring-error-suite) (`spring-rest-error-handler`), prevale quando entrambi gestiscono la stessa eccezione.

## Mapping

- `ModelMapper` e una dipendenza opzionale. Resta disponibile per l'adapter predefinito, ma non viene trascinata nelle applicazioni che non la dichiarano.
- `ModelMapperConfig` e `EntityMapperAutoConfiguration` sono annotate con `@ConditionalOnClass(ModelMapper.class)`. Se `ModelMapper` non e nel classpath, queste auto-configurazioni si ritirano e l'applicazione parte senza bean ModelMapper.
- `ModelMapperConfig` registra un bean `ModelMapper` (field matching, accesso ai campi privati, strategia `STRICT`) se l'applicazione non ne definisce gia uno.
- `EntityMapperAutoConfiguration` registra `ModelMapperEntityMapperFactory` come `EntityMapperFactory` se l'applicazione non ne fornisce una propria.
- `BaseServiceImpl` accetta `ModelMapper` oppure un `EntityMapper<T, DTO>` personalizzato (per esempio MapStruct). `BaseCrudServiceImpl` accetta `ModelMapper` oppure un `CrudEntityMapper<T, C, U, R>` personalizzato.
- `CrudEntityMapper` definisce `toDto`, `toEntity`, `updateEntity` e il `patchEntity` predefinito.
- Un mapper MapStruct generato con `@Mapper(componentModel = "spring")` puo implementare `CrudEntityMapper` o `EntityMapper` ed essere iniettato nei costruttori esistenti del service. Non servono un bean `ModelMapper` ne una `EntityMapperFactory` basata su ModelMapper.
- Le applicazioni che usano l'adapter ModelMapper predefinito devono dichiarare `org.modelmapper:modelmapper`, perche la dipendenza e opzionale.
- I costruttori legacy citano ancora `ModelMapper` nelle firme, quindi il compilatore puo richiedere `ModelMapper` nel classpath di compilazione quando compila una sottoclasse di `BaseServiceImpl` o `BaseCrudServiceImpl`. L'avvio a runtime e il collegamento MapStruct non richiedono `ModelMapper` quando il service usa un mapper personalizzato.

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
