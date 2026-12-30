# Topic: Spring Framework and Spring Boot

# Subtopic: Spring MVC and REST

# Lesson

## TEXT Big picture
A web service receives text over HTTP and must turn it into a call of a Java method, and the result back into text. Without a framework, you would read the path, split parameters, parse JSON, check values and set status codes by hand, in every method. Spring MVC does this translation. You describe with annotations which request belongs to which method, and write only the actual work. This part of the topic goes through the whole way: mapping, bodies, validation, errors and files.

## TEXT Level 1: Basics
Think of a large office with one reception. All letters arrive there. Reception reads the address, takes the letter to the right desk, translates it if necessary, and sends the answer back in the right envelope.

Reception is the DispatcherServlet. The desks are your controllers. The translators are the message converters. Our example through all subtopics is the bike rental: customers look at bikes, rent them and upload photos of damage.

## TABLE Key terms
| Term | Meaning | Small example |
| DispatcherServlet | Single entrance for all requests | Receives GET /bikes/7 |
| Controller | Class with methods for requests | BikeController |
| Handler mapping | Table from request to method | GET /bikes/{id} |
| Message converter | Translates between body and object | JSON to a record |
| Validation | Checks the input by rules | days is at least 1 |
| Controller advice | Common place for errors | BikeNotFound becomes 404 |

## CODE First example
A complete small service. The path variable becomes a long, the returned record becomes JSON. If the bike is missing, the client receives 404.
```java
@RestController
@RequestMapping("/bikes")
class BikeController {
    record BikeView(long id, String name) {}

    private final Map<Long, BikeView> bikes = Map.of(7L, new BikeView(7, "City"));

    @GetMapping("/{id}")
    ResponseEntity<BikeView> one(@PathVariable long id) {
        return ResponseEntity.of(Optional.ofNullable(bikes.get(id)));
    }
}
```

## STEPS Level 2: Working knowledge
The order of work for a new endpoint:
1. Decide on the resource, the method and the status codes, before writing code.
2. Write records for the request and the response, separate from the database classes.
3. Put the rules for the input on the request record.
4. Write the controller method: take over, call the service, return.
5. Put the business logic and the transaction into the service.
6. Throw exceptions of your own for business errors, and translate them in one place.
7. Test the mapping, the validation and the errors with @WebMvcTest, and the logic without the web.

## DIAGRAM The way of a request
Client -> Filters : HTTP request
Filters -> DispatcherServlet : passes on
DispatcherServlet -> Handler mapping : which method?
DispatcherServlet -> Controller : checked arguments
Controller -> Service : calls
Service -> Controller : result or exception
Controller -> Message converter : object
Message converter -> Client : JSON

## TEXT Level 3: Advanced
Each request normally occupies one thread from the first to the last line. Tomcat has 200 of them by default. If each request waits two seconds for a slow partner, the service handles about 100 per second, however fast the processor is. Virtual threads, switched on by spring.threads.virtual.enabled, remove this limit of threads, but not that of the connection pool or the partner.

Controllers are singletons. All threads use the same object, so a field must never contain anything belonging to one request.

Filters lie in front of the DispatcherServlet, interceptors behind it. An exception in a filter therefore never reaches the controller advice. This is important for security, which consists of filters.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Why 404, 405 or the wrong method? | Controllers and request mapping |
| Why 400, 406 or 415, or a wrong date? | Request and response bodies |
| How do I refuse bad input? | Validation |
| How do all errors look the same? | Exception handling with ControllerAdvice |
| How do I handle large files safely? | File upload and download |

## TABLE This or that
| Way | Strength | Choose when |
| Spring MVC | Simple code, all libraries fit | Nearly always |
| Spring WebFlux | Few threads, streams with back pressure | Many open connections, continuous streams |
| GraphQL | Client chooses the fields | Many different views of the same data |
| gRPC | Small, fast, strict contract | Between internal services |

## TEXT Level 4: Architect
The web layer is the contract with others. Behind it you can rebuild everything; the contract itself you can hardly change once somebody relies on it. So keep it separate from the inner model, describe it with OpenAPI, and have a build check whether a change breaks it.

Decide centrally what is to be the same in all services: the form of errors, paging, dates, versioning. A client team that meets five kinds of error messages writes five kinds of handling.

## TEXT A design decision
The rental service is to serve a web page, a mobile app and two partners. Option one: one API for all. Option two: one API per client. Option three: one stable API for partners, and one backend for frontend for the own surfaces.

The team chooses option three. Partners need years of stability, the own surfaces change weekly. The price is a second service. With only one small web page, option one would be right.

## LIST Common mistakes
- Business logic in the controller. It cannot be used or tested without the web. Move it to the service.
- Request data in a field of the controller. Users see the data of others. Use parameters.
- Returning entities. Internal fields leak out. Use records of their own.
- Status 200 with an error text in the body. Clients and monitoring believe in success. Use the right status.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does a controller do? | Maps the request, calls the service, returns |
| Working | What happens between request and method? | DispatcherServlet, mapping, converters |
| Advanced | What limits the number of requests? | Threads, waiting times, connection pool |
| Architect | How do you keep an API stable? | Separate model, contract, versions, check in the build |

## LIST Remember
- One entrance: the DispatcherServlet.
- The controller translates, the service decides.
- Records for input and output, not entities.
- Controllers are shared by all threads.
- Filters lie outside of the advice.
- The API is a contract.

# Subtopic: Spring MVC and REST › Controllers and request mapping

# Lesson

## TEXT Big picture
A service has dozens of addresses, and for each there must be exactly one method. Formerly, this was in long XML files or in chains of if and else on the path. Today the rule stands directly above the method: @GetMapping("/bikes/{id}"). At the start, Spring collects all rules into a table and looks up the best match for each request. Most puzzles, such as a sudden 404 or 405, can be solved by knowing how this table is searched.

## TEXT Level 1: Basics
Think of the doorbells of an apartment house. Each has a name. If there is no bell with the name, you get 404. If the bell exists but does not accept your kind of visit, you get 405.

In our bike rental, GET /bikes shows all bikes, GET /bikes/7 a single one and POST /bikes creates one.

## TABLE Key terms
| Annotation | Reads | Example |
| @PathVariable | A part of the path | /bikes/7 gives id 7 |
| @RequestParam | The part after the question mark | ?city=Pune |
| @RequestHeader | A header | X-Request-Id |
| @RequestBody | The body | JSON to a record |
| produces | What the method returns | application/json |
| consumes | What the method accepts | application/json |

## CODE First example
@RestController says that the return value is the answer itself and not the name of a page. The path at the class applies to all methods in it.
```java
@RestController
@RequestMapping("/bikes")
class BikeController {

    @GetMapping
    String all(@RequestParam(defaultValue = "0") int page,
               @RequestParam Optional<String> city) {
        return "page " + page + " in " + city.orElse("all cities");
    }

    @GetMapping("/{id}")
    String one(@PathVariable long id) {
        return "bike " + id;
    }

    @GetMapping("/new")
    String newest() {
        return "the newest bikes";
    }
}
```

## STEPS Level 2: Working knowledge
How the method is found:
1. Compare the path. A fixed text beats a placeholder: /bikes/new wins over /bikes/{id}.
2. Compare the HTTP method. If the path matches but not the method, the answer is 405.
3. Compare Content-Type with consumes. No match gives 415.
4. Compare Accept with produces. No match gives 406.
5. Convert the values. If "abc" should become a long, the answer is 400.
6. Call the method.

In daily work:
7. Give optional parameters a default value or use Optional. Otherwise a missing one gives 400.
8. Return ResponseEntity if you need the status or headers, for example 201 with Location.

## DIAGRAM Search for the method
Request -> Path matches? : GET /bikes/7
Path matches? -> 404 : no
Path matches? -> Method matches? : yes
Method matches? -> 405 : no
Method matches? -> Media types match? : yes
Media types match? -> 406 or 415 : no
Media types match? -> Values convertible? : yes
Values convertible? -> 400 : no
Values convertible? -> Controller method : yes

## TEXT Level 3: Advanced
The rules are checked together, not only one after the other. This causes surprises. Suppose GET /bikes/export only produces CSV, and next to it there is GET /bikes/{id}. A client asks for /bikes/export with Accept: application/json. The first rule does not fit, but the second does, as it demands nothing. Spring calls it with the id "export", and the client receives 400 instead of 406. The message then leads in the wrong direction.

Since Spring Framework 6, a slash at the end counts: /bikes/7/ is not /bikes/7, and gives 404. Old clients can be helped by the UrlHandlerFilter, which redirects or removes the slash.

If two methods have the same rule, the start fails with "Ambiguous mapping". That is good: the error shows before delivery.

Names of parameters are read from the compiled class. The compiler option -parameters is needed for this, which the parent of Spring Boot sets. In a build of your own without it, the message is that the name is not available.

Spring Framework 7 has versioning built in. The version comes from a header, a parameter, the path or the media type, and the mapping has an attribute version. "2+" means from 2 on, up to the next higher rule. An unknown version gives 400.

## CODE Production example
Versions by a header, in one place for the whole service. The old method stays untouched, the new one applies from version 2. Clients that send nothing receive version 1 and continue to work.
```java
@Configuration
class ApiVersions implements WebMvcConfigurer {
    @Override
    public void configureApiVersioning(ApiVersionConfigurer versions) {
        versions.useRequestHeader("X-API-Version")
                .addSupportedVersions("1", "2", "3")
                .setDefaultVersion("1");
    }
}

record PriceV1(double perDay) {}
record PriceV2(BigDecimal amount, String currency) {}

@RestController
@RequestMapping("/bikes/{id}/price")
class PriceController {

    @GetMapping(version = "1")
    PriceV1 first(@PathVariable long id) {
        return new PriceV1(9.5);
    }

    @GetMapping(version = "2+")
    PriceV2 current(@PathVariable long id) {
        return new PriceV2(new BigDecimal("9.50"), "EUR");
    }
}
```

## TABLE This or that
| Place of the version | Advantage | Disadvantage |
| Path, /v2/bikes | Visible, easy to try out | Same bike has several addresses |
| Header | Addresses stay the same | Not visible in the browser |
| Media type | Exact per representation | Hard to explain |
| No version, only additions | Least effort | Needs discipline |
| Choose when | Path for partners, additions for the own app | One way for all services |

## TEXT Level 4: Architect
Addresses live longer than code. Name them after things, not after classes or screens, and do not let inner details such as table names appear in them.

A new version is expensive: both must be tested and operated until the last client has changed over. Prefer additions that disturb nobody, and reserve versions for real breaks. Measure per version who still uses it, otherwise nobody dares to switch it off.

Rules for all requests, such as login, limits and the size of requests, belong in a gateway or in filters and not in each controller.

## TEXT A design decision
The price is to be returned with a currency in future, as an object instead of a number. Option one: change it, and inform all clients. Option two: a new field besides the old one. Option three: a new version.

For our own app, option two would do. But two partners read the field, and one of them updates only once a year. The team chooses option three for partners, with a date for the end of version 1 and a count of its use. If all clients were in our own hands, the team would choose option two.

## LIST Common mistakes
- @Controller instead of @RestController. Spring looks for a page with the name of the return value. Use @RestController.
- @RequestParam without a default. 400 for a missing value. Default value or Optional.
- Verbs in the path, such as /getBike. The method already says it. Use GET /bikes/7.
- Relying on a slash at the end. 404 since version 6. Correct the client or use UrlHandlerFilter.
- Changing with GET. Caches and crawlers trigger it. Use POST, PUT or DELETE.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | @PathVariable or @RequestParam? | Identifies the thing, or filters and sorts |
| Working | When 404, when 405? | No path, or path without this method |
| Advanced | Which rule wins with two matches? | More exact path, conditions checked together |
| Architect | How do you version an API? | Additions first, one way, measured end |

## LIST Remember
- Fixed text beats a placeholder.
- 404 path, 405 method, 415 sent, 406 wanted, 400 value.
- A slash at the end counts.
- Ambiguous rules prevent the start.
- Spring 7 has versions built in.
- Additions are cheaper than versions.

# Questions

## THEORY MEDIUM
What happens in Spring MVC from the arrival of `GET /bikes/7` to the JSON answer?
ANSWER: The request first passes the servlet filters, for example those of Spring Security, and then reaches the `DispatcherServlet`.
- A `HandlerMapping` finds the method by path, HTTP method, headers and media types.
- Interceptors run before the call.
- The `HandlerAdapter` prepares the arguments: it converts "7" into a `long`, reads a body through a message converter and validates it.
- The controller method runs and calls the service.
- The return value is written as JSON by a message converter.
- If an exception occurs on the way, the exception resolvers look for a suitable `@ExceptionHandler`.
WHY: Knowing the order helps with the search for errors: if the method is not even reached, the cause is in a filter, in the mapping or in the conversion, and a breakpoint in the controller is of no use.

## MULTIPLE_CHOICE MEDIUM
After an upgrade from Spring Boot 2 to 4, some old clients that call `/bikes/7/` receive 404, while `/bikes/7` works. What is the reason?
OPTIONS:
( ) Tomcat 11 rejects addresses that end with a slash
( ) `@PathVariable` now reads the value as `7/`, which cannot be converted
( ) The mapping now needs `consumes` to accept such an address
(*) Since Spring Framework 6, a slash at the end is no longer ignored in the mapping
ANSWER: The tolerant matching was switched off by default in version 6. The two addresses are now different, and there is no rule for the one with the slash.
WHY: Two addresses for one thing led to gaps in security rules that knew only one of them. For old clients, `UrlHandlerFilter` can redirect or remove the slash in one place.

## CODE_OUTPUT HARD
Which status codes and texts does this program print?
```java
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import java.util.List;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

public class Main {
  @RestController static class Bikes {
    @GetMapping("/{id}") String one(@PathVariable long id) { return "id " + id; }
    @GetMapping("/new") String newest() { return "new"; }
    @GetMapping(path = "/export", produces = "text/csv") String csv() { return "csv"; }
  }

  public static void main(String[] args) throws Exception {
    var mvc = MockMvcBuilders.standaloneSetup(new Bikes()).build();
    for (var request : List.of(get("/7"), get("/new"), delete("/7"),
        get("/export").accept("application/json"))) {
      var r = mvc.perform(request).andReturn().getResponse();
      System.out.println(r.getStatus() + " " + r.getContentAsString());
    }
  }
}
```
ANSWER: It prints `200 id 7`, `200 new`, `405` and `400`. The fixed path `/new` beats the placeholder. `DELETE` has no rule for this path, so 405. The last request does not want CSV, so the rule for `/export` does not apply; `/{id}` does, and "export" cannot be converted into a `long`.
WHY: One would expect 406 for the last one. A placeholder next to fixed paths can catch requests that were meant for them. A pattern such as `/{id:\\d+}` prevents this.

## CODING MEDIUM
Write an endpoint `POST /bikes` that creates a bike and answers with 201, the address of the new bike in the `Location` header and the bike in the body. The address must also be right if the service runs under a different host or prefix.
ANSWER: `ResponseEntity.created(...)` sets the status and the header. `ServletUriComponentsBuilder.fromCurrentRequest()` builds the address from the current request instead of from a fixed text, so host and prefix are right.
WHY: Behind a proxy, the service only knows the outer address from the `X-Forwarded-*` headers; `server.forward-headers-strategy=framework` makes Spring use them. Only switch this on if the proxy overwrites these headers, otherwise a client can forge them.
EXAMPLE:
```java
@RestController
@RequestMapping("/bikes")
class CreateBikeController {
    record NewBike(String name) {}
    record BikeView(long id, String name) {}

    private final AtomicLong ids = new AtomicLong();

    @PostMapping
    ResponseEntity<BikeView> create(@RequestBody NewBike bike) {
        var saved = new BikeView(ids.incrementAndGet(), bike.name());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.id()).toUri();
        return ResponseEntity.created(location).body(saved);
    }
}
```

## SCENARIO HARD
Under load, single customers report that they briefly saw the bookings of another customer. In tests, it never happens. In the controller you find `private Customer currentCustomer;`, which is set at the start of each method. Explain the cause, and say what you do.
ANSWER: The controller is a singleton, so all requests share the field. Request A sets it, request B overwrites it before A reads it, and A continues with the customer of B. In a test with one request at a time this cannot occur.
- Immediately: this is a data breach. I inform the responsible people, and roll back or switch off the function if it came with the last release.
- The correction: remove the field and pass the customer as a parameter, for example with `@AuthenticationPrincipal`.
- I search all singletons, including services, for fields that are changed, and also check caches whose key lacks the customer.
- I find out from the logs who was affected.
- To prevent it: only `final` fields in controllers and services, checked by a rule in the build, such as ArchUnit, plus a test with many simultaneous requests of different customers.
WHY: `synchronized` would hide the error and make the service slow. Request scope would work, but it is easy to forget next time. Without state there is nothing that could be mixed up.

# Subtopic: Spring MVC and REST › Request and response bodies

# Lesson

## TEXT Big picture
Over the network travels text, in Java you work with objects. In between, something must translate, in both directions and for each format. In Spring, message converters do this, for JSON with the library Jackson. You write @RequestBody and a return type, and the rest happens by itself. But the rules of this translation, such as what happens with a missing field, an unknown field or a date, decide whether an API is reliable. They belong to the contract, even if nobody has ever written them down.

## TEXT Level 1: Basics
Think of an interpreter at a meeting. You speak your language, the guest theirs. The guest says beforehand which languages they speak (Content-Type) and in which one they want the answer (Accept). If the interpreter does not know one, the conversation ends with 415 or 406.

In our bike rental, a customer sends the JSON of a booking, and we return the confirmation.

## TABLE Key terms
| Term | Meaning | Example |
| Content-Type | Format of what is sent | application/json |
| Accept | Format that is wanted | application/json |
| Message converter | Translator for one format | JSON with Jackson |
| DTO | Object only for the transfer | BookingRequest |
| Serialize | Object to text | Record to JSON |
| Deserialize | Text to object | JSON to record |

## CODE First example
Two records, one for each direction. The method contains no line about JSON.
```java
@RestController
class BookingController {
    record BookingRequest(long bikeId, LocalDate day) {}
    record BookingView(String number, long bikeId, LocalDate day) {}

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    BookingView book(@RequestBody BookingRequest request) {
        return new BookingView("B-1", request.bikeId(), request.day());
    }
}
// sent:     {"bikeId": 7, "day": "2026-12-30"}
// returned: {"number":"B-1","bikeId":7,"day":"2026-12-30"}
```

## STEPS Level 2: Working knowledge
What happens with the body:
1. Spring reads Content-Type and looks for a converter for the format and the class. If there is none: 415.
2. Jackson reads the JSON and calls the constructor of the record. If the JSON is broken or a type is wrong: 400.
3. If @Valid is there, the rules are checked.
4. After the method, Spring compares Accept with what the converters can write, and chooses one.
5. The object is written, and the status and headers go out.

In daily work:
6. Use one record per purpose: create, change, show. Not one for everything.
7. Use BigDecimal for money, Instant for points in time and LocalDate for days.
8. Return lists inside an object, for example with items and next page. Then you can add something later.

## DIAGRAM Both directions
JSON request -> Message converter : Content-Type
Message converter -> Request record : reads
Request record -> Controller : checked
Controller -> Response record : returns
Response record -> JSON response : Accept

## TEXT Level 3: Advanced
Since Spring Boot 4, Jackson 3 is used. Its packages are called tools.jackson, only the annotations stayed in com.fasterxml.jackson.annotation. The central class is the unchangeable JsonMapper. Several defaults have changed, so read the notes when upgrading.

These rules apply in Spring Boot 4 without any setting:

Unknown fields are ignored. That is friendly to newer clients, but hides typing errors: a client sends "citty" and nobody notices.

A missing field becomes null. For a primitive type such as int, this is an error since Jackson 3, and the answer is 400. Before, it silently became 0. If a value may be missing, use Integer or Optional and say what this means.

Dates are written as text in the ISO format, for example 2026-12-30, not as numbers.

Numbers with decimals for a whole number are cut: 1.7 becomes 1. Text with digits is accepted as a number. Whoever wants to be strict must switch this off.

The body can only be read once. It is a stream. If a filter reads it for the log, the controller finds nothing. The remedy is a wrapper such as ContentCachingRequestWrapper, which keeps what was read, but costs memory.

A security rule: never let the client decide which class is created. Settings that take the class name from the JSON have led to serious attacks. For several kinds, use a sealed interface with a fixed list of names.

## CODE Production example
Several kinds of payment, with a fixed list. The records contain only what the client may know or decide. The price is not in the request, because otherwise the customer determines it.
```java
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = Payment.Card.class, name = "card"),
        @JsonSubTypes.Type(value = Payment.Invoice.class, name = "invoice")})
sealed interface Payment {
    record Card(String token) implements Payment {}
    record Invoice(String email) implements Payment {}
}

record PaymentView(String kind, Instant at) {}

@RestController
class PaymentController {
    private final Clock clock = Clock.systemUTC();

    @PostMapping("/payments")
    PaymentView pay(@RequestBody Payment payment) {
        String kind = switch (payment) {
            case Payment.Card card -> "card";
            case Payment.Invoice invoice -> "invoice to " + invoice.email();
        };
        return new PaymentView(kind, clock.instant());
    }
}
// sent: {"type":"invoice","email":"kim@example.com"}
```

## TABLE This or that
| What is returned | Advantage | Choose when |
| Own record | Contract separate from the inside | Default |
| Entity | No additional class | Never to the outside |
| Map | Flexible | Short experiments only |
| ResponseEntity | Status and headers can be set | 201, caching, conditions |
| Projection from the query | Reads only what is needed | Large lists |

## TEXT Level 4: Architect
The rule for robust interfaces: be strict in what you send, and tolerant with additions in what you receive. Clients should ignore unknown fields; then you can add fields without a new version. Removing, renaming and changing the meaning are breaks.

Decide the details for all services: names in camelCase, points in time in UTC, money as amount and currency, what null means. A common test with sample JSON files shows changes that come from an upgrade of the library.

Watch the size. A list without a limit works with 100 entries and brings down the service with a million. Every list needs a maximum.

## TEXT A design decision
The team wants to know whether unknown fields should be refused. Option one: ignore them. Option two: refuse everywhere. Option three: refuse in the test environment, ignore in production.

The team chooses option three. Client teams see typing errors early, and in production a newer client does not fail because of an additional field. For an interface for payments, it would choose option two, because there a misunderstood field costs money.

## LIST Common mistakes
- Returning an entity. Password hash or endless recursion in the JSON. Own record.
- double for money. Rounding errors. BigDecimal.
- int for an optional field. 400 since version 4. Integer or Optional.
- One record for create and change. The client can set the id or the status. One per purpose.
- Reading the body in a filter. The controller receives an empty one. Caching wrapper.
- Own JsonMapper bean. The settings of Spring Boot disappear. Use a customizer.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does @RequestBody do? | Converter, JSON to object |
| Working | 415 or 406? | What was sent, or what is wanted |
| Advanced | What happens with missing fields? | null, error for primitives, version |
| Architect | Which changes break clients? | Remove, rename, new meaning; additions do not |

## LIST Remember
- Content-Type is what was sent, Accept is what is wanted.
- One record per purpose.
- Missing becomes null; for int, 400.
- Unknown fields are ignored without a message.
- The body can only be read once.
- Every list has a limit.

# Questions

## THEORY MEDIUM
Why should a controller not return JPA entities directly, although it saves a class?
ANSWER: The entity describes the table, the response is a contract with others. If they are the same class, every change to the table changes the API.
- Internal fields such as a password hash or a margin go out as soon as somebody adds them.
- Relationships that are loaded lazily are read while the JSON is written: many additional queries, or a `LazyInitializationException`.
- Relationships in both directions lead to endless recursion.
- With entities as input, a client can set fields it should not, such as `role` or `price`.
A record per purpose solves all of this and also shows what the endpoint needs.
WHY: `@JsonIgnore` only treats the symptom: everything is public unless somebody remembers to forbid it. With a record, only what was deliberately listed is public.

## THEORY HARD
A client receives 415, another one 406. How does Spring decide this, and where do you look for the cause?
ANSWER: 415 concerns the request: no converter can read the sent `Content-Type` into the parameter type, or it does not match `consumes`. The typical cause is a missing `Content-Type: application/json`. 406 concerns the answer: nothing that `Accept` allows can be written, or it does not match `produces`. The typical cause is a client that wants XML while there is only a converter for JSON. I look at the headers actually sent, for example with `curl -v`, then at the mapping, then at which converters are present; these depend on the libraries.
WHY: With 406 the method has sometimes already run, because the format is only determined when writing if `produces` is missing. With `produces`, the check takes place beforehand, so nothing is changed in vain.

## MULTIPLE_CHOICE MEDIUM
A service on Spring Boot 4 has `record Booking(String bike, int days)` as its request body. A client sends `{"bike":"City"}`. What happens without further settings?
OPTIONS:
( ) `days` becomes 0, and the method is called
(*) The client receives 400, because `days` is missing and `int` cannot be `null`
( ) `days` becomes -1 as a sign for "missing"
( ) The client receives 500, because the constructor throws a `NullPointerException`
ANSWER: Jackson 3 refuses `null` for primitive types by default, and a missing field of a record counts as `null`. Spring turns this into 400.
WHY: With Jackson 2, that is up to Spring Boot 3, it silently became 0. After an upgrade, clients that always omitted the field suddenly fail. If the value is optional, `Integer` with a documented meaning is right.

## CODE_OUTPUT HARD
What does this program print with Jackson 3?
```java
import com.fasterxml.jackson.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import tools.jackson.databind.json.JsonMapper;

public class Main {
    record Booking(@JsonProperty("nr") String number, Integer days,
                   LocalDate day, BigDecimal price, @JsonIgnore String note) {}

    public static void main(String[] args) {
        var mapper = JsonMapper.builder().build();
        var booking = mapper.readValue("""
            {"nr": "B1", "number": "X", "days": "3", "price": 9.50}""", Booking.class);
        System.out.println(booking);
        System.out.println(mapper.writeValueAsString(
            new Booking("B2", null, LocalDate.of(2026, 1, 5), new BigDecimal("2.0"), "secret")));
    }
}
```
ANSWER: The first line is `Booking[number=B1, days=3, day=null, price=9.50, note=null]`, the second `{"nr":"B2","days":null,"day":"2026-01-05","price":2.0}`. The field is called `nr` in the JSON, so `number` is unknown and is ignored. The text "3" becomes the number 3, and the missing day becomes `null`. When writing, `null` values appear, the date is text in the ISO format, `BigDecimal` keeps its decimal places, and `note` is left out.
WHY: Two silent rules are at work here: unknown fields are ignored, and text is converted into a number. Both are convenient, and both hide mistakes of the client.

## SCENARIO HARD
`PATCH /customers/7` should change only the fields that were sent. With a record as the body, sending `{"name":"Kim"}` deletes the phone number, since `phone` arrives as `null`. But a customer must also be able to delete the number on purpose. How do you solve this?
ANSWER: The cause is that a record cannot distinguish "not sent" from "sent as null". I need this third state.
- JSON Merge Patch (RFC 7396) has just this rule: missing means unchanged, `null` means delete. I announce the type `application/merge-patch+json`.
- To implement it, I read the body as `JsonNode` and check with `has("phone")` whether the field was sent, or use a wrapper such as `JsonNullable`.
- I only take over fields from a fixed list, so that nobody changes `id` or `role`.
- After merging, I validate the complete result, not just the part that was sent.
- Against two simultaneous changes: a version with `ETag` and `If-Match`, otherwise 412.
If the client always has the complete object anyway, `PUT` is simpler and I would suggest that first.
WHY: `if (phone != null)` is the usual quick solution. It protects the number, but then nobody can ever delete it.
