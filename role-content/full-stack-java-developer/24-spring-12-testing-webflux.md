# Topic: Spring Framework and Spring Boot

# Subtopic: Testing with Spring Boot

# Lesson

## TEXT Big picture
Most errors in a Spring application are not in the calculation but in the joints: a wrong address, a missing transaction, a query that does not fit the table, a security rule that covers too little. A plain unit test does not see any of this, because it does not start Spring. A test that starts everything sees it, but takes seconds instead of milliseconds. Spring Boot offers steps in between: it starts only the part that you want to test. The skill is to choose the smallest test that can find the error in question.

## TEXT Level 1: Basics
Think of a new bicycle. You test the brake alone on the workbench: fast and exact. You test brake and lever together. And at the end you ride once around the block with the finished bicycle. If you only rode, each search for an error would take long. If you only tested on the workbench, you would not notice that the brake cable is too short.

The workbench is the unit test, brake and lever are the slice, the ride is the full test.

## TABLE Key terms
| Term | Meaning | Example |
| Unit test | One class without Spring | PriceCalculator |
| Slice | Only one layer starts | @WebMvcTest |
| Full test | The whole context starts | @SpringBootTest |
| Mock | Stand-in with set answers | @MockitoBean |
| Context cache | Started context is used again | Same configuration |
| Testcontainers | Real database in a container | PostgreSQL |

## CODE First example
The business rule needs no Spring. This test runs in milliseconds, so there can be hundreds of them.
```java
class PriceCalculator {
    int cents(int minutes) {
        if (minutes < 0) throw new IllegalArgumentException("minutes");
        return 100 + Math.max(0, minutes - 30) * 5;
    }
}

class PriceCalculatorTest {
    private final PriceCalculator calculator = new PriceCalculator();

    @Test
    void firstHalfHourCostsOnlyTheBasicPrice() {
        assertThat(calculator.cents(30)).isEqualTo(100);
        assertThat(calculator.cents(31)).isEqualTo(105);
    }

    @Test
    void refusesNegativeTime() {
        assertThatThrownBy(() -> calculator.cents(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
```

## STEPS Level 2: Working knowledge
Choose by the question the test should answer:
1. Is the rule right? Plain JUnit, objects created with new.
2. Do address, JSON, validation and status fit? @WebMvcTest with the service as a mock.
3. Does the query fit the database? @DataJpaTest with the same kind of database as in production.
4. Do all the parts work together? A few tests with @SpringBootTest for the main paths.

What to know about them:
5. @WebMvcTest loads controllers and advice, but no services and repositories. Supply them with @MockitoBean.
6. @DataJpaTest rolls back after each test. Call flush, otherwise an insert may never reach the database.
7. @SpringBootTest does not roll back by itself.
8. In Spring Boot 4, each slice has a test starter of its own, for example spring-boot-starter-webmvc-test.

## DIAGRAM Which test starts what
Your question -> Unit test : rule right
Your question -> WebMvcTest : address and JSON
Your question -> DataJpaTest : query right
Your question -> SpringBootTest : parts fit together
WebMvcTest -> Mocked service : set answers
DataJpaTest -> Test database : real SQL
SpringBootTest -> Test database : real SQL

## TEXT Level 3: Advanced
Starting the context is expensive. So Spring keeps it and uses it again for all test classes with exactly the same configuration. Each different set of mocks, properties or profiles creates another context. Twenty test classes with twenty different mocks start twenty times. A common base class with the same configuration often halves the time of a build. @DirtiesContext throws the context away and should be a rare exception.

A test with @Transactional hides errors. The session stays open during the whole test, so a LazyInitializationException does not occur, although it does in production. Actions after the commit are never carried out, because there is no commit.

If the test starts a real server with RANDOM_PORT, the request runs in another thread with a transaction of its own. The rollback of the test does not reach it, and the data stays. Then clean up in the test itself.

H2 is not PostgreSQL. Data types, locks, JSON columns and error codes differ. With Testcontainers and @ServiceConnection, the real database starts in a container, and Boot enters the address itself.

Time is a hidden dependency. Pass a Clock to your classes, then a test can set the hour.

## CODE Production example
The web layer alone: the address, the JSON, the validation and the translation of an exception are checked. The service is a mock.
```java
record Rental(long id, String bike) {}
record StartRental(@NotBlank String bike) {}
class BikeTaken extends RuntimeException {}

interface RentalService { Rental start(String bike); }

@RestController
class RentalController {
    private final RentalService service;

    RentalController(RentalService service) { this.service = service; }

    @PostMapping("/rentals")
    @ResponseStatus(HttpStatus.CREATED)
    Rental start(@Valid @RequestBody StartRental request) {
        return service.start(request.bike());
    }

    @ExceptionHandler(BikeTaken.class)
    ProblemDetail taken() { return ProblemDetail.forStatus(HttpStatus.CONFLICT); }
}

@WebMvcTest(RentalController.class)
class RentalControllerTest {
    @Autowired MockMvcTester mvc;
    @MockitoBean RentalService service;

    @Test
    void createsRental() {
        when(service.start("B7")).thenReturn(new Rental(1, "B7"));
        assertThat(post("{\"bike\":\"B7\"}")).hasStatus(201)
                .bodyJson().extractingPath("$.id").isEqualTo(1);
    }

    @Test
    void answersConflictAndBadRequest() {
        when(service.start("B8")).thenThrow(new BikeTaken());
        assertThat(post("{\"bike\":\"B8\"}")).hasStatus(409);
        assertThat(post("{\"bike\":\"\"}")).hasStatus(400);
    }

    private MvcTestResult post(String json) {
        return mvc.post().uri("/rentals")
                .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }
}
```

## TABLE This or that
| Test | Finds | Does not find |
| Unit | Wrong rule | Wrong configuration |
| WebMvcTest | Address, JSON, status | Error in the query |
| DataJpaTest | Mapping, SQL | Error in the controller |
| SpringBootTest | Parts do not fit | Hardly anything, but slowly |
| Browser test | Broken main path | Cause of the error |

## TEXT Level 4: Architect
The time of the build decides how often people run the tests. Set a limit, for example five minutes, and watch the number of contexts started. Tests that sometimes fail without a reason are worse than none, because soon nobody believes a red build. Repair or remove them at once.

Test at the borders that remain stable. If each internal method has a test with five mocks, every restructuring breaks a hundred tests, although the behaviour is the same. Tests against the interface of a module survive it.

Contracts with other services need a test of their own. A mock only confirms what you believed about the other side.

## TEXT A design decision
A build takes 25 minutes, with 180 classes using @SpringBootTest. Option one: run them in parallel. Option two: replace most by slices and unit tests. Option three: standardise the configuration so that they share one context.

The team starts with option three, since it takes two days and saves the most: 40 contexts become 3. Then it converts tests of pure rules to unit tests whenever a class is changed anyway.

## LIST Common mistakes
- Everything with @SpringBootTest. Slow build. Smallest suitable test.
- Different mocks in each class. New context each time. Common base class.
- H2 instead of the real database. Errors only in production. Testcontainers.
- No flush in the JPA test. The constraint is never checked. saveAndFlush.
- Mocking what you want to test. The test only checks the mock. Mock neighbours only.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Unit test or integration test? | Without or with Spring, speed |
| Working | What does @WebMvcTest load? | Web layer, services as mocks |
| Advanced | Why are the tests slow? | Context cache, different configurations |
| Architect | How do you divide the tests? | Smallest test that finds the error |

## LIST Remember
- Rules without Spring.
- One slice per layer.
- Few full tests for main paths.
- Same configuration, same context.
- The real kind of database.
- A rollback can hide errors.

# Questions

## THEORY HARD
A test with `@SpringBootTest(webEnvironment = RANDOM_PORT)` and `@Transactional` creates a rental through an HTTP call. The rental is still in the database after the test. Why, and what do you do?
ANSWER: The server handles the request in a thread of its own. The transaction of the test is bound to the thread of the test, so the service starts its own transaction and commits it. The rollback at the end affects only what the test itself has written. Solutions: clean up the tables before each test, use different data for each test, or test with `MockMvc` without a real server, where the call runs in the same thread.
WHY: The other direction is a trap too: data that the test has saved without a commit is not visible to the server. So with a real server, `@Transactional` on the test only causes confusion.

## CODING MEDIUM
`RentalRepository` has the method `findByBikeAndEndedAtIsNull(String bike)`. Write a test for the database layer that proves that ended rentals are not found.
ANSWER: `@DataJpaTest` starts only JPA and rolls back after the test. The test saves one open and one ended rental, writes them with `flush`, empties the context with `clear`, and then calls the method.
WHY: Without `clear`, the entities would come from the persistence context, and an error in the mapping would remain hidden. The test should run on the same kind of database as production.
EXAMPLE:
```java
@DataJpaTest
class RentalRepositoryTest {
    @Autowired RentalRepository rentals;
    @Autowired TestEntityManager entities;

    @Test
    void findsOnlyTheOpenRental() {
        entities.persist(new Rental("B7", Instant.parse("2026-05-01T10:00:00Z")));
        Rental open = entities.persist(new Rental("B7", null));
        entities.flush();
        entities.clear();

        List<Rental> found = rentals.findByBikeAndEndedAtIsNull("B7");

        assertThat(found).extracting(Rental::getId).containsExactly(open.getId());
    }
}
```

## SCENARIO HARD
The build of your service takes 25 minutes. The log shows the Spring logo 40 times. The team wants to delete half of the tests. What do you suggest instead?
ANSWER: The logo shows how often a context was started. Spring only uses one again if the configuration is exactly the same.
- Measure: which test classes start their own context, and why? Usually these are different `@MockitoBean` fields, properties, profiles or `@DirtiesContext`.
- Unify: two or three base classes with a fixed set of mocks and settings.
- Convert tests of pure rules to plain JUnit, tests of the web layer to `@WebMvcTest`.
- Start the database container once for all tests, not once per class.
- Only then run in parallel, since shared data makes tests unreliable.
- Set a limit in the build for the number of contexts, so that it does not grow again.
WHY: Deleting tests removes protection but not the cause. With 40 starts of 20 seconds, over 13 of the 25 minutes are spent on starting alone.

# Subtopic: Method security

# Lesson

## TEXT Big picture
Rules on addresses protect the door of the application. But a service method can be called from several doors: from a controller, a message listener, a scheduled task or a second controller that somebody adds next year. And many rules depend on the data: a customer may see their own invoice, but not that of others. The address does not reveal that. Method security puts the rule where the action takes place, directly on the service method. So it applies for each way that leads there.

## TEXT Level 1: Basics
Think of an office building. At the entrance, somebody checks whether you work here at all. That is the rule on the address. But the cabinet with the salaries has a lock of its own. Whoever got into the building, through whichever door, still needs the key for the cabinet. That is method security.

In the bike rental, all employees may enter the area for staff, but only the management may delete a station.

## TABLE Key terms
| Term | Meaning | Example |
| @EnableMethodSecurity | Switches the check on | Once in the configuration |
| @PreAuthorize | Check before the call | hasRole('ADMIN') |
| @PostAuthorize | Check of the result | Owner is the user |
| @PostFilter | Removes entries from a list | Only own ones |
| SpEL | Language of the expressions | #id, returnObject |
| authentication | The user logged in | authentication.name |

## CODE First example
The annotation needs the switch in the configuration. Without it, @PreAuthorize has no effect at all, and there is no warning.
```java
@Configuration
@EnableMethodSecurity
class MethodRules {}

@Service
class StationService {
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(long stationId) {
        System.out.println("deleted " + stationId);
    }

    @PreAuthorize("#customer == authentication.name")
    public String invoices(String customer) {
        return "invoices of " + customer;
    }
}
```

## STEPS Level 2: Working knowledge
What happens during a call:
1. The caller calls the proxy, not your object.
2. The proxy reads the user from the SecurityContext.
3. It evaluates the expression of @PreAuthorize.
4. If the result is false, it throws an AuthorizationDeniedException. The method does not run.
5. In a web application, this becomes 403, or 401 if nobody is logged in.
6. If it is true, the method runs, and @PostAuthorize then checks the result.

Good habits:
7. Refuse by default on the class, and allow more on single methods.
8. Move longer rules into a bean and call it in the expression.
9. Write a test for each rule: allowed, forbidden, not logged in.

## DIAGRAM The way through the proxy
Controller -> Proxy : delete(7)
Message listener -> Proxy : delete(7)
Proxy -> SecurityContext : who is it
Proxy -> Rule bean : may this user
Proxy -> Station service : allowed
Proxy -> Caller gets 403 : refused

## TEXT Level 3: Advanced
Like all proxies, the check only works from outside. If a method calls another one in the same class, the annotation of the second is not considered. Private and final methods are not protected either.

@PostAuthorize runs after the method. If this changes something, the change has already been made when the refusal comes. Only a transaction that surrounds both and is rolled back undoes it. A mail that was sent remains sent. So use it for reading only.

@PostFilter loads everything and discards most of it. With 100,000 invoices, that is slow, and pages get the wrong size: of 20 entries loaded, perhaps 3 remain. Put the owner into the query instead.

The user is bound to the thread. In a method with @Async, in a scheduled task or in a message listener, there is none, and every rule fails. Such tasks need an identity of their own, or they call a part of the service that is protected in another way.

The difference between 403 and 404 is a piece of information. Whoever gets 403 for a foreign invoice learns that it exists. For sensitive data, answer 404 in both cases.

A mistake in the expression, such as a wrong parameter name, only shows during the call. A test finds it, the compiler does not.

## CODE Production example
A bean with the rule, and an annotation of its own that gives it a name. The rule is normal Java: it can be tested, found and changed in one place.
```java
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@PreAuthorize("@invoiceAccess.mayRead(#invoiceId, authentication)")
@interface MayReadInvoice {}

record Invoice(long id, String owner, int cents) {}

interface InvoiceRepository {
    Optional<Invoice> findById(long id);
    List<Invoice> findByOwner(String owner);
}

@Component("invoiceAccess")
class InvoiceAccess {
    private final InvoiceRepository invoices;

    InvoiceAccess(InvoiceRepository invoices) { this.invoices = invoices; }

    public boolean mayRead(long invoiceId, Authentication user) {
        boolean staff = user.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ACCOUNTING".equals(a.getAuthority()));
        return staff || invoices.findById(invoiceId)
                .map(invoice -> invoice.owner().equals(user.getName()))
                .orElse(false);
    }
}

@Service
@PreAuthorize("denyAll()")
class InvoiceService {
    private final InvoiceRepository invoices;

    InvoiceService(InvoiceRepository invoices) { this.invoices = invoices; }

    @MayReadInvoice
    public Invoice read(long invoiceId) {
        return invoices.findById(invoiceId).orElseThrow();
    }

    @PreAuthorize("isAuthenticated()")
    public List<Invoice> own() {
        String name = SecurityContextHolder.getContext().getAuthentication().getName();
        return invoices.findByOwner(name);
    }
}
```

## TABLE This or that
| Place of the rule | Strength | Choose when |
| Address | One view of everything, early | Roles for whole areas |
| Service method | Applies for every way | Important actions |
| Query with the owner | Fast, nothing foreign loaded | Lists |
| Row security in the database | Applies even for faulty code | Several customers, high demands |

## TEXT Level 4: Architect
Use several layers. The address refuses everything that is not explicitly allowed. The method protects the action. The query only delivers what belongs to the user. If one layer has a mistake, the next one holds.

Separate roles from permissions. If "hasRole('ADMIN')" stands in 200 places, a new role "station manager" means 200 changes. A permission such as "station:delete" describes the action, and one place decides which role has it.

If rules are complicated or apply to several services, consider an authorization service of its own. But then each check costs a call, and its failure stops everything.

## TEXT A design decision
Customers may see their own rentals, stations those of their location, the head office all. Option one: @PostFilter. Option two: three methods with three rules. Option three: a query with a condition that is built from the user.

The team chooses option three for lists and a rule bean for single objects. Both use the same class, so there is only one place where it says who may see what.

## LIST Common mistakes
- @EnableMethodSecurity missing. Annotations without effect. Test for the refusal.
- Call within the class. The check is skipped. Separate bean.
- @PostAuthorize on a change. It has already happened. Check before.
- @PostFilter on large lists. Slow, wrong pages. Condition in the query.
- Only the button hidden in the browser. The API remains open. Rule on the server.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is it for? | Rule at the action, every way |
| Working | How do you check the owner? | Parameter, bean, authentication |
| Advanced | When does it not work? | Same class, other thread, private |
| Architect | Where do the rules belong? | Several layers, permissions not roles |

## LIST Remember
- Switch it on, and prove it by a test.
- It works only through the proxy.
- Check before a change, not after it.
- Lists are filtered by the query.
- Longer rules into a bean.
- Refuse by default.

# Questions

## CODE_OUTPUT HARD
Method security is switched on, and "ada" is logged in with the role USER. What is printed?
```java
@Service
class Bikes {
    int loads = 0;

    @PreAuthorize("hasRole('ADMIN')")
    public void delete() { System.out.println("deleted"); }

    public void cleanUp() { delete(); }

    @PostAuthorize("returnObject == authentication.name")
    public String ownerOf(String bike) {
        System.out.println("loaded");
        return "bob";
    }
}

// in another bean
try { bikes.delete(); } catch (AccessDeniedException e) { System.out.println("no 1"); }
bikes.cleanUp();
try { bikes.ownerOf("B7"); } catch (AccessDeniedException e) { System.out.println("no 2"); }
```
ANSWER: `no 1`, `deleted`, `loaded`, `no 2`. The first call goes through the proxy and is refused. `cleanUp()` has no rule and calls `delete()` within the object, past the proxy, so it is deleted. `ownerOf` runs first and is only refused afterwards.
WHY: The second line is a security gap that does not show in the code: the annotation is there, but it has no effect on this way. `AuthorizationDeniedException` is a subclass of `AccessDeniedException`, so it is caught here.

## CODING MEDIUM
A customer may cancel a reservation only if it is their own, employees with the role STAFF may cancel all. Write the rule so that it can be tested without Spring.
ANSWER: The rule goes into a bean that the expression calls. It gets the number and the user, and answers with true or false. For a reservation that does not exist, it answers false.
WHY: A long expression in the annotation is a text that the compiler does not check. The class can be tested with a simple stand-in for the repository. In addition, one test with Spring is needed that shows that the annotation takes effect at all.
EXAMPLE:
```java
interface ReservationOwners { Optional<String> ownerOf(long reservationId); }

@Component("reservationAccess")
class ReservationAccess {
    private final ReservationOwners owners;

    ReservationAccess(ReservationOwners owners) { this.owners = owners; }

    public boolean mayCancel(long reservationId, Authentication user) {
        boolean staff = user.getAuthorities().stream()
                .anyMatch(a -> "ROLE_STAFF".equals(a.getAuthority()));
        return staff || owners.ownerOf(reservationId)
                .filter(user.getName()::equals).isPresent();
    }
}

@Service
class ReservationService {
    @PreAuthorize("@reservationAccess.mayCancel(#id, authentication)")
    public void cancel(long id) { /* ... */ }
}
```

## SCENARIO HARD
A customer changes the number in the address `/api/invoices/1001` to `1002` and sees the invoice of somebody else. The address is protected with `authenticated()`. What do you do immediately, and how do you prevent this in the whole application?
ANSWER: The application only checks whether somebody is logged in, not whether the invoice belongs to them. This is one of the most frequent gaps (broken object level authorization).
- Immediately: close it by a check of the owner in the service, and answer 404 for foreign ones.
- Evaluate the access logs: who has opened numbers that are not their own? Inform the person responsible for data protection, since there may be a duty to report with a short time limit.
- Search all addresses with a number for the same gap, including changing, deleting and downloads.
- Load objects with the owner: `findByIdAndOwner(id, user)`. Then the check cannot be forgotten.
- For each address, a test in which a second customer asks and gets 404.
- Refuse by default in services, so that a new method without a rule does not work.
WHY: Numbers that cannot be guessed, such as a UUID, make trying harder but do not replace the check: addresses end up in mails, logs and histories.

# Subtopic: Reactive WebFlux

# Lesson

## TEXT Big picture
In the classic model, each request has a thread. If it waits for a database or another service, the thread waits too and occupies memory. With 10,000 slow connections at the same time, this becomes tight. WebFlux takes the other way: a few threads look after all requests, and none of them ever waits. Instead of a result, a method returns a description of what is to happen as soon as data arrives. This saves threads but demands a different way of thinking. Since Java 21 there is an alternative with virtual threads, so today the choice must be well founded.

## TEXT Level 1: Basics
Think of a restaurant. In the classic model, each table has its own waiter, who stands in the kitchen until the food is ready. In the reactive model, two waiters serve all the tables: they hand in the order and go on to the next table. When the kitchen rings, one of them brings the food. This works as long as nobody stops a waiter. If one of them has to cook himself, half the restaurant waits.

## TABLE Key terms
| Term | Meaning | Example |
| Mono | At most one value later | One bike |
| Flux | Any number of values later | Positions of a bike |
| subscribe | Starts the process | WebFlux does it |
| Event loop | Few threads for all | One per processor core |
| Operator | Step in the chain | map, flatMap, filter |
| Backpressure | Receiver determines the amount | 10 at a time |

## CODE First example
The controller returns a Mono. When the method ends, nothing has been loaded yet: WebFlux subscribes and writes the answer when the value arrives.
```java
record Bike(long id, String model) {}

interface BikeRepository {
    Mono<Bike> findById(long id);
    Flux<Bike> findAll();
}

@RestController
class BikeController {
    private final BikeRepository bikes;

    BikeController(BikeRepository bikes) { this.bikes = bikes; }

    @GetMapping("/bikes/{id}")
    Mono<ResponseEntity<Bike>> one(@PathVariable long id) {
        return bikes.findById(id)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }
}
```

## STEPS Level 2: Working knowledge
The most important operators:
1. map changes a value at once, without waiting.
2. flatMap starts another reactive call for each value. They run side by side, the order may change.
3. concatMap does the same one after the other and keeps the order.
4. zip waits for several calls that run at the same time.
5. switchIfEmpty supplies a replacement if nothing comes.
6. onErrorResume replaces an error by another source.
7. timeout ends the waiting.

Two basic rules:
8. Always connect the steps to one chain and return it. A Mono that nobody subscribes to never runs.
9. Never block: no block(), no Thread.sleep, no JDBC in the event loop.

## DIAGRAM One request in the event loop
Request -> Event loop thread : arrives
Event loop thread -> Database driver : sends query
Event loop thread -> Next request : does not wait
Database driver -> Event loop thread : data is there
Event loop thread -> Response : writes

## TEXT Level 3: Advanced
A Mono is cold: each subscription runs it again. If you subscribe twice to the same call, it is sent twice. With cache() the result is kept.

A trap is switchIfEmpty(Mono.just(load())). Java calculates arguments before the call, so load() always runs, even if a value exists. Mono.defer moves it to the moment when it is needed.

flatMap starts up to 256 calls at the same time by default. A foreign service may collapse under it. The second parameter limits the number.

onErrorResume behind a flatMap ends the whole stream at the first error and appends the replacement. If only the one value is to be replaced, it must stand inside the flatMap.

If there is no way around a blocking library, wrap it with Mono.fromCallable and move it with subscribeOn(Schedulers.boundedElastic()) to threads that may wait. Then you have threads that wait again, and the advantage is lost for this part.

ThreadLocal does not work, since a request changes threads. This affects logging, transactions and the logged-in user. The Reactor Context takes its place; Spring uses it for transactions and security.

Stack traces show the inside of the library instead of your code. Give steps a name with checkpoint(), and look for blocking calls in tests with BlockHound.

## CODE Production example
An overview from three sources, which are asked at the same time. The weather is not important: it gets a short time limit and a replacement. Prices are loaded with at most five calls at once.
```java
record Weather(String text) {}
record Offer(long bikeId, int cents) {}
record Overview(List<Offer> offers, Weather weather) {}

interface OfferClient {
    Flux<Long> freeBikes(String station);
    Mono<Offer> offer(long bikeId);
    Mono<Weather> weather(String station);
}

@Service
class OverviewService {
    private final OfferClient client;

    OverviewService(OfferClient client) { this.client = client; }

    Mono<Overview> load(String station) {
        Mono<List<Offer>> offers = client.freeBikes(station)
                .flatMap(this::offerOrNothing, 5)
                .sort(Comparator.comparingInt(Offer::cents))
                .collectList();

        Mono<Weather> weather = client.weather(station)
                .timeout(Duration.ofMillis(300))
                .onErrorReturn(new Weather("unknown"))
                .defaultIfEmpty(new Weather("unknown"));

        return Mono.zip(offers, weather, Overview::new);
    }

    private Mono<Offer> offerOrNothing(long bikeId) {
        return client.offer(bikeId)
                .timeout(Duration.ofSeconds(1))
                .onErrorResume(error -> Mono.empty());
    }
}
```

## TABLE This or that
| Question | MVC with virtual threads | WebFlux |
| Way of writing | Normal Java | Chains of operators |
| JDBC and JPA | Yes | No, R2DBC instead |
| Many waiting requests | Good | Good |
| Streams with backpressure | Hardly | Strength |
| Searching for errors | Simple | Difficult |
| Choose when | Most applications | Gateway, streams |

## TEXT Level 4: Architect
WebFlux does not make a single request faster. It needs fewer threads when much waiting is involved. With calculations it brings nothing. The advantage exists only if the whole chain is non-blocking: driver, clients, libraries. One blocking link destroys it.

Virtual threads solve the same problem for normal code. So the main reason has disappeared, and what remains are streams, backpressure, gateways and connections that stay open for long. For a new business application with a relational database, MVC with virtual threads is usually the better choice.

Calculate the costs too: training, longer search for errors, fewer suitable libraries. A service written half reactively is worse than either way.

## TEXT A design decision
A gateway forwards 8,000 requests at the same time to 20 services, some of which need five seconds. Option one: MVC with 200 threads. Option two: MVC with virtual threads. Option three: WebFlux.

Option one fails because of the number. The team chooses option three, as the gateway used is based on it, and the code consists only of forwarding. The services behind it stay with MVC and virtual threads, because they use JPA.

## LIST Common mistakes
- Blocking call in the event loop. All requests stand still. boundedElastic or another driver.
- Forgetting to return the Mono. Nothing happens, no error. One chain.
- subscribe() in the service. Error and context are lost. Return it instead.
- flatMap without a limit. The neighbour is overloaded. Second parameter.
- Reactive only on the outside. JDBC underneath. MVC with virtual threads.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Mono or Flux? | At most one, any number |
| Working | map or flatMap? | Value at once, another call |
| Advanced | Why does nothing happen? | Nobody subscribes, cold |
| Architect | WebFlux or virtual threads? | Streams, libraries, costs |

## LIST Remember
- Without a subscription, nothing runs.
- Never block in the event loop.
- flatMap changes the order.
- Limit calls that run at the same time.
- Everything reactive or nothing.
- Virtual threads are often enough.

# Questions

## CODE_OUTPUT HARD
What is printed?
```java
static String load(String name) {
    System.out.println("load " + name);
    return name;
}

public static void main(String[] args) {
    Mono<String> a = Mono.fromSupplier(() -> load("a"));
    Mono<String> b = Mono.just("b").switchIfEmpty(Mono.just(load("spare")));
    System.out.println("start");
    a.block();
    a.block();
    System.out.println(b.block());
}
```
ANSWER: `load spare`, `start`, `load a`, `load a`, `b`. The supplier only runs with a subscription, and again with each one. `load("spare")`, however, is a normal argument: Java calculates it at once when building the chain, although `b` has a value and the replacement is never needed.
WHY: `Mono.defer(() -> Mono.just(load("spare")))` would avoid the unnecessary call. In practice, this is often an expensive query that runs with every request without anybody noticing.

## CODING MEDIUM
For a list of bike numbers, load the state of each from a service. At most 8 calls at the same time, the order of the list must be kept, and a bike whose call fails should appear with the state "unknown".
ANSWER: `flatMapSequential` starts the calls side by side and delivers the results in the order of the source. The second parameter limits the number. The treatment of errors stands inside, at the single call.
WHY: With `flatMap`, the order would depend on the speed of the answers. `concatMap` would keep it, but only ever make one call at a time. If `onErrorResume` stood at the end of the outer chain, all bikes after the first error would be missing.
EXAMPLE:
```java
record BikeState(long id, String state) {}

interface StateClient { Mono<BikeState> state(long id); }

@Service
class StateService {
    private final StateClient client;

    StateService(StateClient client) { this.client = client; }

    Flux<BikeState> states(List<Long> ids) {
        return Flux.fromIterable(ids)
                .flatMapSequential(this::stateOf, 8);
    }

    private Mono<BikeState> stateOf(long id) {
        return client.state(id)
                .timeout(Duration.ofSeconds(2))
                .onErrorResume(error -> Mono.just(new BikeState(id, "unknown")));
    }
}
```

## SCENARIO HARD
A WebFlux service answers in 20 ms. Since a new check of customers was built in, all addresses need several seconds under load, even the simplest ones. The processor is hardly busy. What do you suspect, and what do you do?
ANSWER: The new check blocks a thread of the event loop, for example through JDBC, an old HTTP client or `Thread.sleep`. There are only about as many of these threads as cores. If all of them wait, nobody handles the other requests.
- Prove it: a thread dump under load. Threads named `reactor-http-...` that stand in a socket read or in JDBC are the evidence. BlockHound finds such calls in tests.
- Immediately: take the check back, or move it with `Mono.fromCallable(...).subscribeOn(Schedulers.boundedElastic())`.
- Permanently: use a non-blocking client such as `WebClient`, with a time limit.
- If most of the service needs blocking libraries: consider MVC with virtual threads.
- BlockHound in the tests of the build, so that it does not happen again.
WHY: The sign is that everything is slow and not just the one address, with a processor that has nothing to do. In MVC, only the pool would fill up slowly; here a few blocked threads are enough.
