# Topic: Spring Framework and Spring Boot

# Subtopic: Spring MVC and REST › Validation

# Lesson

## TEXT Big picture
Everything that comes from outside can be wrong: by mistake, by an old client or on purpose. Without a common way, each method begins with a dozen if statements, each with a different message. Bean Validation turns the rules into annotations on the data itself, such as @NotBlank or @Max(14). Spring checks them before your method is called. The method can then rely on the input having the right form. Whether the booking makes sense in the business is a second question, which annotations do not answer.

## TEXT Level 1: Basics
Think of the entrance check at an airport. It checks for everyone in the same way: is there a passport, is the ticket for today? Whether a seat is still free is not known there, but at the gate.

For the bike rental: the name must not be empty and the days must lie between 1 and 14. That is the entrance. Whether bike 7 is free on that day is decided by the service.

## TABLE Key terms
| Annotation | Demands | Accepts null? |
| @NotNull | Any value | No |
| @NotEmpty | Not null and length over 0 | No |
| @NotBlank | At least one visible character | No |
| @Size(max = 50) | Length of text or list | Yes |
| @Min, @Max, @Positive | Range of a number | Yes |
| @Email, @Pattern | Form of a text | Yes |
| @Valid | Also check the inner object | Yes |

## CODE First example
The rules stand on the record, @Valid at the parameter switches on the check. If one is broken, the client receives 400 and the method is not called.
```java
record RentalRequest(
        @NotBlank @Size(max = 50) String bike,
        @Min(1) @Max(14) int days) {}

@RestController
class RentalController {
    @PostMapping("/rentals")
    String rent(@Valid @RequestBody RentalRequest request) {
        return request.bike() + " for " + request.days() + " days";
    }
}
```

## STEPS Level 2: Working knowledge
Setting up a check:
1. Add spring-boot-starter-validation. Without an implementation, the annotations have no effect.
2. Write the rules on the request record.
3. Put @Valid before @RequestBody.
4. For inner objects, put @Valid on the field, and for lists on the element: List<@Valid Item>.
5. Single parameters can have rules directly: @RequestParam @Min(1) int page.
6. Return the errors with the name of the field, so that the surface can mark it.
7. Check business rules in the service and answer with 409 or 422.
8. Secure important rules in the database as well, for example with a unique index.

## DIAGRAM Four places of checking
Browser -> Controller : quick help
Controller -> Service : form is right
Service -> Database : business rules
Database -> Service : constraint broken
Service -> Controller : conflict
Controller -> Browser : 400 or 409

## TEXT Level 3: Advanced
Most rules accept null. This is intended: one annotation, one rule. A field that must be there and have a certain form needs two, for example @NotNull and @Email.

@Valid does not work its way inwards by itself. A record with an inner address checks its rules only if @Valid stands on the field. If it is missing, there is no message; the wrong value simply comes through.

There are two exceptions. If a body with @Valid is wrong, a MethodArgumentNotValidException arises. If the rules stand directly on parameters, a HandlerMethodValidationException arises, since version 6.1. Both give 400, but whoever treats only the first gets two forms of error messages.

For rules over several fields, there are two ways: a method with @AssertTrue in the record, or a constraint of your own at the class. The first is short, the second can be reused.

In services, the check only works if the class carries @Validated. It is done by a proxy, so the known limits apply: calls within the same object are not checked.

Regular expressions need care. A pattern such as (a+)+ can take very long with a skilfully chosen input and block a thread. Always limit the length and prefer simple patterns.

Checks that query the database, such as "email not yet taken", are not suitable as a constraint. Between the check and the insert, another request can do the same. Only a unique index is safe.

## CODE Production example
A rule of its own for the period and a clear message. The method with @AssertTrue returns true if a value is missing, because @NotNull already reports that. Otherwise, the user would see two messages for one mistake.
```java
record Item(@NotBlank String bike, @Positive int count) {}

record Booking(
        @NotNull @FutureOrPresent LocalDate from,
        @NotNull LocalDate to,
        @NotEmpty @Size(max = 20) List<@Valid Item> items) {

    @AssertTrue(message = "to must not be before from")
    @JsonIgnore
    boolean isPeriodValid() {
        return from == null || to == null || !to.isBefore(from);
    }
}

@RestController
class GroupBookingController {
    @PostMapping("/group-bookings")
    @ResponseStatus(HttpStatus.CREATED)
    int book(@Valid @RequestBody Booking booking) {
        return booking.items().stream().mapToInt(Item::count).sum();
    }
}
```

## TABLE This or that
| Place | Good for | Choose when |
| Annotation on the record | Form of single fields | Default |
| @AssertTrue method | Several fields of one record | Used once |
| Own constraint | Rule in many places | IBAN, postcode |
| Constructor of the record | Must never be broken | Values of the domain |
| Service | Needs other data | Is the bike free? |
| Database | Must hold under all circumstances | Unique, not null |

## TEXT Level 4: Architect
Each check has its place. The surface helps the user but protects nothing, as anyone can call the API directly. The entrance protects the form. The domain protects the sense. The database protects against everything that was forgotten, including simultaneous requests.

Do not try to keep the rules for surface and service the same by hand. Generate the types and simple rules from the OpenAPI description. The rest is shown by the surface using the answer of the service.

Between your own services the check also remains. An error in the neighbouring team should be stopped at the border and not discovered in your data weeks later.

## TEXT A design decision
Partners send lists with up to 1,000 bookings. Some lines are wrong. Option one: refuse everything if one is wrong. Option two: accept the right ones and report the others. Option three: accept the file, process it in the background and offer a report.

The team chooses option two, with one result per line and a key per line, so that a repetition creates nothing twice. If the lines depended on each other, as with an accounting entry, option one would be compulsory. From about 10,000 lines on, option three would be.

## LIST Common mistakes
- @Valid forgotten. Everything comes through. A test with a wrong value for each endpoint.
- @NotNull for text. Empty text comes through. @NotBlank.
- Inner object without @Valid. Its rules are not checked. @Valid on the field or element.
- @Size without @NotNull. null comes through. Both.
- Unique check only in the code. Duplicates with simultaneous requests. Unique index.
- Returning the wrong value in the message. Passwords land in logs. Name only the field and the rule.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does @Valid do? | Starts the check, 400 for an error |
| Working | @NotNull, @NotEmpty, @NotBlank? | null, length, visible characters |
| Advanced | Why is the inner object not checked? | @Valid must be on the field |
| Architect | Where does which rule belong? | Form, sense, database |

## LIST Remember
- No @Valid, no check.
- Most rules accept null.
- Inner objects need @Valid.
- Two exceptions, one form of answer.
- Business rules belong in the service.
- Only the database protects against simultaneous requests.

# Questions

## THEORY MEDIUM
The record `Order` has a field `Address address`, and `Address` has `@NotBlank String city`. The controller takes `@Valid @RequestBody Order`. Orders with an empty city still arrive. Why?
ANSWER: The check does not descend by itself. `@Valid` at the parameter checks the rules on the fields of `Order`; on `address` there is none, so its content is not looked at. The field needs `@Valid`, and also `@NotNull` if the address is compulsory, because `null` is accepted by `@Valid`. For a list, it must stand at the element: `List<@Valid Item>`.
WHY: There is no warning about this. That is why each endpoint needs a test with a wrong inner value and not only with a wrong outer one.

## THEORY HARD
In which cases does Spring MVC throw `MethodArgumentNotValidException`, and in which `HandlerMethodValidationException`? Why does this matter?
ANSWER: The first arises if an object with `@Valid`, such as the request body, breaks its rules. The second arises since version 6.1 if rules stand directly at parameters of the method, for example `@RequestParam @Min(1) int page` or `@RequestBody @Size(max = 100) List<@Valid Item>`. If a method has a rule at a parameter, the errors of a body with `@Valid` are also reported through the second one. Both give 400, but they contain the errors in different forms. So the error handling must translate both, otherwise clients receive two kinds of messages.
WHY: This often shows only after somebody adds a small rule to a parameter: the message for the body suddenly looks different. Extending `ResponseEntityExceptionHandler` offers a method for each of them.

## MULTIPLE_CHOICE MEDIUM
A field is to be compulsory and must not consist only of spaces. Which rule is enough on its own?
OPTIONS:
( ) `@NotNull`
( ) `@NotEmpty`
( ) `@Size(min = 1)`
(*) `@NotBlank`
ANSWER: `@NotBlank` refuses `null`, the empty text and text that consists only of spaces.
WHY: `@NotEmpty` and `@Size(min = 1)` accept `"   "`, because its length is 3, and `@Size` even accepts `null`. `@NotNull` accepts any text.

## CODE_OUTPUT HARD
What does this program print?
```java
import jakarta.validation.*;
import jakarta.validation.constraints.*;
import java.util.*;

public class Main {
    record City(@NotBlank String name) {}
    record Trip(@Size(min = 2) String code, @Email String email, @Min(1) Integer days,
                City start, @Valid City goal, @NotEmpty List<@Valid City> stops) {}

    public static void main(String[] args) {
        var validator = Validation.buildDefaultValidatorFactory().getValidator();
        var bad = new City(" ");
        for (var trip : List.of(
                new Trip(null, null, null, bad, null, List.of(new City("Pune"))),
                new Trip("x", "a@b", 0, bad, bad, List.of(bad)))) {
            var paths = new TreeSet<String>();
            validator.validate(trip).forEach(v -> paths.add(v.getPropertyPath().toString()));
            System.out.println(paths);
        }
    }
}
```
ANSWER: The first line is `[]`, the second `[code, days, goal.name, stops[0].name]`. In the first trip, the rules accept `null`, and `start` is not looked into, as it has no `@Valid`. In the second, `code` is too short, `days` too small, and the inner rules of `goal` and of the list element are checked. `a@b` counts as a valid address.
WHY: `@Email` only checks the rough form; an address without a dot is allowed. Whether an address exists is shown only by a mail with a confirmation link.

## CODING MEDIUM
Write a constraint `@PostalCode` that accepts six digits not starting with 0, and accepts `null`.
ANSWER: The annotation carries `@Constraint` with the validator and the three compulsory attributes `message`, `groups` and `payload`. The validator returns `true` for `null`, so the rule can also be used for optional fields and be combined with `@NotNull`.
WHY: The pattern is a constant, since compiling it anew each time costs time. It has a fixed length, so it cannot become slow with a malicious input. If only the pattern counts, an annotation that itself carries `@Pattern` is enough, without a class.
EXAMPLE:
```java
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PostalCodeValidator.class)
@interface PostalCode {
    String message() default "must be six digits and not start with 0";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

class PostalCodeValidator implements ConstraintValidator<PostalCode, String> {
    private static final java.util.regex.Pattern FORM =
            java.util.regex.Pattern.compile("[1-9][0-9]{5}");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || FORM.matcher(value).matches();
    }
}
```

# Subtopic: Spring MVC and REST › Exception handling with ControllerAdvice

# Lesson

## TEXT Big picture
Things go wrong in every service: a bike does not exist, a value is wrong, the database does not answer. If each controller catches this itself, the same try and catch stands everywhere, and each answer looks different. With a class marked @RestControllerAdvice, there is one place that translates exceptions into answers. The business code simply throws what has happened. For the form of the answer there is a standard, RFC 9457, called Problem Details, and Spring supports it with the class ProblemDetail.

## TEXT Level 1: Basics
Think of the complaints desk of a department store. The sales staff do not negotiate; they send every case there. The desk knows the rules, speaks politely, gives the customer a case number, and writes the internal details in its own book. The customer does not learn what went wrong in the warehouse.

For the bike rental: the service throws BikeNotFoundException. The desk makes a 404 of it.

## TABLE Key terms
| Term | Meaning | Example |
| @ExceptionHandler | Method for certain exceptions | BikeNotFoundException |
| @RestControllerAdvice | Class with handlers for all controllers | ApiErrors |
| ProblemDetail | Standard form of an error | type, title, status, detail |
| ResponseStatusException | Exception with a status | 409, "taken" |
| ErrorResponse | Interface of the exceptions of Spring MVC | 405, 415 |
| /error | Last resort of Spring Boot | JSON with timestamp and path |

## CODE First example
The exception knows nothing of HTTP. The advice translates it, and the media type of the answer is application/problem+json.
```java
class BikeNotFoundException extends RuntimeException {
    BikeNotFoundException(long id) {
        super("Bike " + id + " does not exist");
    }
}

@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler
    ProblemDetail notFound(BikeNotFoundException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, error.getMessage());
    }
}
// {"detail":"Bike 7 does not exist","status":404,"title":"Not Found"}
```

## STEPS Level 2: Working knowledge
How the handler is found:
1. First Spring looks in the controller itself for a method with @ExceptionHandler.
2. Then in the advice classes, in the order of @Order.
3. Within a class, the closest type wins: a handler for BikeNotFoundException before one for RuntimeException.
4. If the exception itself does not fit, its cause is examined as well.
5. If nothing fits, Spring handles its own exceptions, for example 405 or 415.
6. If that does not fit either, the request goes to /error, and the answer is 500.

Set up in daily work:
7. Give errors a stable code of their own, for example BIKE_NOT_FOUND. Clients must not compare texts.
8. Log errors from 500 on with a stack trace, and expected ones only briefly.

## DIAGRAM From the exception to the answer
Service -> Controller : throws
Controller -> Own handler? : exception
Own handler? -> Error answer : yes
Own handler? -> Advice? : no
Advice? -> Error answer : yes
Advice? -> Spring's own errors? : no
Spring's own errors? -> Error answer : yes, 4xx
Spring's own errors? -> /error, status 500 : no

## TEXT Level 3: Advanced
The most common trap is a handler for Exception.class that always returns 500. It also catches the exceptions of Spring itself. A wrong address (404), a wrong method (405) and wrong input (400) then become 500. Clients repeat the request, and the monitoring raises an alarm. The remedy is to extend ResponseEntityExceptionHandler: it treats all exceptions of Spring MVC with the right status and has a method for each that you can override.

The advice only applies to what happens within the DispatcherServlet. Exceptions in servlet filters pass by it. This includes the security filters: 401 and 403 from there are written by the AuthenticationEntryPoint and the AccessDeniedHandler. If they are to look the same, you must set these up as well.

If the answer has already begun, the status can no longer be changed. With a large download, the connection then breaks off in the middle.

The message of an exception belongs in the log and not automatically in the answer. "Duplicate key in table customer_email_idx" helps an attacker and not the user. Spring Boot therefore leaves out the message in its default answer.

Problem Details for the exceptions of Spring itself are switched on in Spring Boot by spring.mvc.problemdetails.enabled=true, or by a ResponseEntityExceptionHandler of your own.

An exception that leaves a method with @Transactional rolls back the transaction, if it is a RuntimeException. If you catch it beforehand and return an error object, the transaction commits.

## CODE Production example
All errors in one form. Expected errors have a code. For unexpected ones, the client receives a number, with which support finds the entry in the log, but no details.
```java
class BusinessException extends RuntimeException {
    final HttpStatus status;
    final String code;

    BusinessException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}

@RestControllerAdvice
class ApiErrorHandler extends ResponseEntityExceptionHandler {
    private static final System.Logger LOG = System.getLogger("api");

    @ExceptionHandler
    ProblemDetail business(BusinessException error) {
        var problem = ProblemDetail.forStatusAndDetail(error.status, error.getMessage());
        problem.setProperty("code", error.code);
        return problem;
    }

    @ExceptionHandler
    ProblemDetail unexpected(Exception error) {
        String reference = UUID.randomUUID().toString();
        LOG.log(System.Logger.Level.ERROR, "Unexpected error " + reference, error);
        var problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong on our side.");
        problem.setProperty("code", "INTERNAL");
        problem.setProperty("reference", reference);
        return problem;
    }
}
```

## TABLE This or that
| Way | Strength | Choose when |
| Advice | One place, one form | Default |
| Handler in the controller | Applies only there | A real special case |
| @ResponseStatus on the exception | One line | Small service |
| ResponseStatusException | No class needed | Prototype, single case |
| try and catch | You can react | There is a sensible alternative |

## TEXT Level 4: Architect
The form of errors is a part of the contract. Define for all services: Problem Details, a list of codes and which status means what. For clients the most important question is: is it worth repeating? 400 and 409 no, 503 and 429 yes, best with Retry-After.

Errors from other services do not belong passed on unchanged. If the payment service answers 400, that is an error in your service, and for your client it is a 502 or 500.

Put the trace number into every error. Then one message from a customer is enough to find the way through all services.

Measure errors per code. A rise in "BIKE_ALREADY_RENTED" is a hint for the business, a rise in 500 one for the team on call.

## TEXT A design decision
If a bike has already been rented, what should the service return? Option one: 200 with a field success = false. Option two: 400. Option three: 409 with the code BIKE_ALREADY_RENTED.

The team chooses option three. The request is correct in form, but contradicts the current state. That is exactly what 409 means. Monitoring and client libraries understand it, and the code tells the surface which text to show. Option one would hide the failure from all tools between.

## LIST Common mistakes
- Catch-all handler without ResponseEntityExceptionHandler. 404 becomes 500. Extend the class.
- Passing on error.getMessage() for everything. Inner details go out. Only for your own exceptions.
- Catching and only logging. The caller believes in success. Throw it on.
- Logging in each layer. The same error five times. Once, in the advice.
- Expecting errors of filters in the advice. They do not arrive there. Entry point and handler of security.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you handle errors in one place? | @RestControllerAdvice, @ExceptionHandler |
| Working | Which handler wins? | Controller first, order, closest type |
| Advanced | Why does the advice not catch everything? | Filters, answer already begun |
| Architect | What does a good error contract contain? | RFC 9457, codes, repeatable or not, trace |

## LIST Remember
- The business code throws, the advice translates.
- The closest type wins, the controller comes before the advice.
- Extend ResponseEntityExceptionHandler.
- Exceptions of filters pass by the advice.
- A stable code instead of text.
- Details in the log, a reference to the client.

# Questions

## THEORY MEDIUM
Several `@ExceptionHandler` methods could handle an exception. How does Spring choose?
ANSWER: First, handlers in the controller that was called are considered; they apply before any advice. Then the advice classes are searched in the order of `@Order`, and the first class with a suitable method is used. Within a class, the method with the closest type wins, so one for `BikeNotFoundException` before one for `RuntimeException`. If the exception itself does not match, its causes are examined too.
WHY: Between two advice classes, the order counts and not the closeness: a class with a handler for `Exception` that comes first swallows everything. A catch-all therefore belongs in the last one, or all in one class.

## THEORY MEDIUM
What is `ProblemDetail`, and what do you gain compared with an error class of your own?
ANSWER: `ProblemDetail` represents the format of RFC 9457, with the media type `application/problem+json`. The fields are `type`, `title`, `status`, `detail` and `instance`, and own ones such as `code` can be added. The gain: clients and tools know the format, all services answer in the same way, and Spring uses it for its own errors too, such as 405 and 415. So there is one form instead of two. RFC 9457 replaced RFC 7807 but is compatible with it.
WHY: `title` and `detail` are for people and may change. A client should decide only by `status`, `type` or its own `code`, otherwise a corrected spelling mistake breaks it.

## THEORY HARD
A servlet filter checks an API key and throws an `InvalidKeyException`. There is an `@ExceptionHandler` for it, but the client receives a 500 in a different format. Why, and how do you solve it?
ANSWER: The advice belongs to the `DispatcherServlet`. The filter lies in front of it, so its exception never gets there but goes to the container, which forwards to `/error`, and Spring Boot answers with 500.
- For the check of a key, the best place is Spring Security: an `AuthenticationException` goes to the `AuthenticationEntryPoint`, which writes 401 in the common format.
- In a filter of my own, I can inject the `handlerExceptionResolver`, catch the exception and call `resolveException(...)`. Then the advice is used.
- A `HandlerInterceptor` would lie within the reach of the advice, but it is not a safe place for security.
WHY: The same picture explains why `AccessDeniedException` sometimes arrives in the advice and sometimes not: from `@PreAuthorize` on a controller or service it does, from the filter chain it does not.

## MULTIPLE_CHOICE MEDIUM
An advice contains only `@ExceptionHandler(Exception.class)` and returns 500. It does not extend any class. What does a client receive that sends `DELETE` to a path that only knows `GET`?
OPTIONS:
( ) 405, because Spring MVC answers such errors before the advice
(*) 500, because the handler also catches the exceptions of Spring MVC
( ) 404, because no method was found for the request
( ) 405 with the body from the handler
ANSWER: Spring MVC throws an `HttpRequestMethodNotSupportedException`, and the handler for `Exception` catches it before the default treatment makes a 405 of it.
WHY: The same happens to 404, 400 and 415. With `ResponseEntityExceptionHandler` as the parent class, there are closer handlers for these exceptions, and they win.

## CODE_OUTPUT HARD
What does this program print? Imports are omitted.
```java
public class Main {
  static class Lost extends RuntimeException {}
  static class Bad extends RuntimeException {}
  @RestController static class Shop {
    @GetMapping("/a") String a() { throw new Lost(); }
    @GetMapping("/b") String b() { throw new IllegalStateException(new Lost()); }
    @GetMapping("/c") String c() { throw new Bad(); }
    @ExceptionHandler String own(Bad e) { return "own"; }
  }
  @RestControllerAdvice static class Advice {
    @ExceptionHandler String lost(Lost e) { return "lost"; }
    @ExceptionHandler String bad(Bad e) { return "advice"; }
  }

  public static void main(String[] a) throws Exception {
    var m = MockMvcBuilders.standaloneSetup(new Shop())
        .setControllerAdvice(new Advice()).build();
    for (var p : List.of("/a", "/b", "/c")) {
      var r = m.perform(get(p)).andReturn().getResponse();
      System.out.println(r.getStatus() + " " + r.getContentAsString());
    }
  }
}
```
ANSWER: It prints `200 lost`, `200 lost` and `200 own`. In the second case, the handler matches the cause of the exception. In the third, the method in the controller comes before the advice. The status is 200 each time, because no handler sets another one.
WHY: The status is a real mistake that is easily made: if a handler returns only text or an object of your own, `@ResponseStatus` or `ResponseEntity` is needed. With `ProblemDetail`, the status is taken over from it.

## CODING MEDIUM
Extend the error handling so that a wrong request body returns 400 with Problem Details and a list of all wrong fields, each with name and message.
ANSWER: I extend `ResponseEntityExceptionHandler` and override `handleMethodArgumentNotValid`. The exception already contains a `ProblemDetail`, to which I add the list. Everything else, such as 405 and 415, remains with the right status.
WHY: The rejected value is deliberately not in the answer or in the log, as it may be a password. For rules directly at parameters, `handleHandlerMethodValidationException` must be overridden as well.
EXAMPLE:
```java
@RestControllerAdvice
class ValidationErrors extends ResponseEntityExceptionHandler {
    record FieldProblem(String field, String message) {}

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException error, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        List<FieldProblem> fields = error.getBindingResult().getFieldErrors().stream()
                .map(f -> new FieldProblem(f.getField(), f.getDefaultMessage()))
                .toList();
        ProblemDetail body = error.getBody();
        body.setProperty("code", "INVALID_INPUT");
        body.setProperty("errors", fields);
        return handleExceptionInternal(error, body, headers, status, request);
    }
}
```

## SCENARIO HARD
A security test reports that your API returns messages such as `duplicate key value violates unique constraint "customer_email_key"`. At the same time, support complains that customers only report "an error", and nobody finds it in the log. How do you solve both?
ANSWER: The client gets too much of the wrong thing and too little of the right thing.
- Unexpected errors: the client receives 500, a neutral text and a reference, best the trace number. The log contains the same number with the stack trace.
- Expected errors: I translate them deliberately. The broken unique rule becomes 409 with a stable code, such as `EMAIL_TAKEN`, and a text of our own.
- For registration I consider whether even "email taken" reveals too much, because in this way one can find out who is a customer. Then the answer is always the same, and the rest is in a mail.
- The surface shows the reference with a button for copying.
- To prevent it: a test that provokes an unexpected exception and checks that no class name, SQL or path appears in the answer.
- I check `server.error.include-message` and `include-stacktrace`; in production, neither should be `always`.
WHY: Leaving out all details without a reference would satisfy the security test but make support even harder. The number connects both sides without revealing anything.

# Subtopic: Spring MVC and REST › File upload and download

# Lesson

## TEXT Big picture
Files are different from JSON: they are large, they are binary, and their content comes from strangers. Whoever treats them like a text field loads 500 MB into memory or stores a program under a name the attacker has chosen. HTTP has a format of its own for uploads, multipart/form-data, which sends several parts in one request. Spring hands each part to you as a MultipartFile. The mechanics are done in ten lines; the real work lies in limits, names, checks and the right place of storage.

## TEXT Level 1: Basics
Think of a cloakroom. You hand in your coat and receive a number. The coat hangs under this number and not under the name you call out. Very large pieces are refused at the entrance. And nobody puts on the coat of a stranger without looking at it.

In our bike rental, customers upload photos of damage, and staff download them.

## TABLE Key terms
| Term | Meaning | Example |
| multipart/form-data | Request with several parts | Photo and description |
| MultipartFile | One uploaded file | getInputStream() |
| Resource | Something that can be read | FileSystemResource |
| Content-Disposition | Show or save, with a name | attachment; filename="a.pdf" |
| Range | Only a part of the file | bytes=0-1023 |
| Presigned URL | Address with a time limit | Upload directly to storage |

## CODE First example
The smallest upload. The parameter has the same name as the part in the request. transferTo moves the file without loading it into memory. The name on the disk is our own.
```java
@RestController
class PhotoController {
    private final Path folder = Path.of("photos");

    @PostMapping("/photos")
    String upload(@RequestParam MultipartFile file) throws IOException {
        Files.createDirectories(folder);
        String id = UUID.randomUUID().toString();
        file.transferTo(folder.resolve(id));
        return id;
    }
}
// curl -F file=@damage.jpg localhost:8080/photos
```

## STEPS Level 2: Working knowledge
Receiving a file:
1. Set limits: spring.servlet.multipart.max-file-size (1 MB by default) and max-request-size (10 MB by default).
2. Larger ones are refused with 413. Set the proxy in front to the same limit.
3. Create your own name, for example a UUID, and store the original one only as text in the database.
4. Determine the type from the first bytes, not from the name or Content-Type. Allow only a list of types.
5. Store the file outside of the application, for example in an object store.

Returning a file:
6. Return a Resource. Spring then writes in pieces and answers Range requests by itself with 206.
7. Set Content-Disposition with the class ContentDisposition. It treats special characters correctly.
8. Check with every download whether the user may see this file.

## DIAGRAM Way of a photo
Browser -> Proxy : multipart request
Proxy -> Rental service : size allowed
Rental service -> Type check : first bytes
Type check -> Object store : own name
Rental service -> Database : who, name, size
Object store -> Virus scanner : new file
Virus scanner -> Database : released

## TEXT Level 3: Advanced
Before your method is called, Tomcat has received the whole request and written the parts to temporary files. So an upload needs space on the disk of the instance. In containers this is often small or in memory. After the request, the files are deleted. Whoever wants to process one in the background must copy it first.

getBytes() loads everything into memory. With 50 simultaneous uploads of 20 MB, that is one gigabyte. Use getInputStream() or transferTo().

The name of the file comes from the client and can contain anything, including ../../etc/passwd. If you append it to a path, the file lands outside of your folder. This attack is called path traversal. The same applies to downloads by name.

The Content-Type also comes from the client. An HTML file with the type image/png, displayed later under your domain, runs a foreign script with the login of your users. Protection: check the first bytes, always send attachment, add the header X-Content-Type-Options: nosniff, and best use a domain of its own for files.

ZIP files and images can become enormous when unpacked. Limit the unpacked size, the number of entries and the dimensions of images.

For answers that are created while sending, such as a large CSV, there is StreamingResponseBody. It runs in a thread of its own. If an error occurs in the middle, the status 200 has already been sent, and the client only sees that the connection breaks off.

## CODE Production example
The download with our own number, permission check and safe headers. The original name is only used in the header. Somebody else's file gives 404 and not 403, so that nobody can find out which numbers exist.
```java
record StoredFile(UUID id, String owner, String originalName, long size) {}

interface FileCatalog { Optional<StoredFile> find(UUID id); }

interface FileStore { Resource open(UUID id); }

@RestController
class DownloadController {
    private final FileCatalog catalog;
    private final FileStore store;

    DownloadController(FileCatalog catalog, FileStore store) {
        this.catalog = catalog;
        this.store = store;
    }

    @GetMapping("/files/{id}")
    ResponseEntity<Resource> download(@PathVariable UUID id, Principal user) {
        StoredFile file = catalog.find(id)
                .filter(f -> f.owner().equals(user.getName()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var disposition = ContentDisposition.attachment()
                .filename(file.originalName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noStore())
                .body(store.open(id));
    }
}
```

## TABLE This or that
| Place | Strength | Choose when |
| Disk of the instance | Simple | Only for temporary files |
| Shared network drive | Several instances see it | Old systems demand it |
| Database column | Saved together with the data | Small files, few of them |
| Object store through the service | Service checks everything | Up to a few megabytes |
| Object store with presigned URL | Service carries no data | Large files |

## TEXT Level 4: Architect
Large files should not flow through your service. They occupy threads, memory, disk and network for minutes, and each new release interrupts them. Better: the service checks the permission and issues an address that is valid for a few minutes. The browser uploads directly to the object store. An event reports the arrival, then the check follows, and only then is the file released.

This has a price: more steps, files without an entry if somebody breaks off, and rules for deletion. A rule in the store that removes unconfirmed files after a day solves the second.

Think of the whole life: how long must files be kept, who deletes them, and what happens if a customer demands deletion? Backups count as well.

## TEXT A design decision
Workshops want to upload videos of up to 2 GB. Option one: raise the limit in the service. Option two: presigned URL to the object store. Option three: a ready-made service for videos.

The team chooses option two. With option one, ten simultaneous uploads would need 20 GB of temporary space. The upload can be split into parts, so that a broken connection does not cost everything. If the videos should also be converted and played on all devices, option three would be cheaper.

## LIST Common mistakes
- getBytes() for large files. Memory runs out. Streams.
- Original name as the path. Files outside the folder. Own number.
- Believing Content-Type. Foreign scripts. First bytes, attachment, nosniff.
- Storing on the disk of the container. Gone after a restart, invisible for the second instance. Object store.
- Limit raised only in Spring. The proxy still answers 413. Set both.
- Download without a permission check. Anyone with the number sees it. Check the owner.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you receive a file? | multipart, MultipartFile, limits |
| Working | How do you return one with its name? | Resource, ContentDisposition |
| Advanced | Which attacks are there? | Path, type, size, unpacking |
| Architect | How do 2 GB get into the system? | Presigned URL, event, check, release |

## LIST Remember
- 1 MB per file is the default, larger gives 413.
- Streams instead of getBytes().
- Name and type come from the client; trust neither.
- Own number as the name.
- Return a Resource, and Range works by itself.
- Large files go past the service.

# Questions

## THEORY MEDIUM
Where is an uploaded file when your controller method with `MultipartFile` begins, and what follows from this?
ANSWER: It has already arrived completely. The container has read the request and by default written the parts to temporary files on the disk of the instance; they are deleted after the request.
- The disk needs enough space for all simultaneous uploads.
- Refusing in the method is too late to save traffic; the limits `max-file-size` and `max-request-size` act earlier.
- For processing in the background, I must copy the file first, otherwise it is gone.
- `getBytes()` additionally loads it into memory, so I use `getInputStream()` or `transferTo()`.
WHY: Errors with `@Async` and `MultipartFile` come from exactly this: locally it works by chance, because the task is quick enough, and under load the file has already been deleted.

## THEORY HARD
Why should you trust neither `getOriginalFilename()` nor `getContentType()`, and what do you do instead?
ANSWER: Both come from the request and can be chosen freely.
- The name can contain `../` and lead out of the folder, overwrite existing files or have an ending that the server executes. I store under my own number and keep the name only as text for display.
- The type can claim that an HTML page is an image. If it is shown under our domain, its script runs with the login of the user. I check the first bytes against a list of allowed types.
- For delivery I set `Content-Disposition: attachment` and `X-Content-Type-Options: nosniff`, best on a domain of its own.
WHY: Even the first bytes prove little, because a file can be valid as two types at once. Therefore several layers are needed. Images are best converted anew; that removes foreign content and the location data in the photo.

## MULTIPLE_CHOICE MEDIUM
A Spring Boot service has no settings for uploads. A client sends a photo of 3 MB as multipart. What happens?
OPTIONS:
( ) The upload works, as only the whole request is limited, to 10 MB
( ) The method is called, and `getSize()` returns 1 MB, as the rest is cut off
(*) The upload is refused with 413, because a single file may have 1 MB at most
( ) The photo is kept in memory instead of on the disk
ANSWER: The default for `spring.servlet.multipart.max-file-size` is 1 MB, for the whole request 10 MB. Whatever is larger is refused before the method is called.
WHY: If a proxy such as nginx is in front, it has a limit of its own, also 1 MB by default. If only one of the two is raised, the error remains and looks the same.

## CODING MEDIUM
Write an endpoint that returns all rentals of a month as a CSV file, without holding all the lines in memory. The source is a `Stream` that must be closed.
ANSWER: `StreamingResponseBody` writes directly into the answer, line by line. The stream is opened and closed inside the function, because it runs only after the controller method has returned. Values that begin with `=`, `+`, `-` or `@` are defused, otherwise a spreadsheet program treats them as a formula.
WHY: If the stream comes from JPA, it needs an open transaction during the writing, so the opening and reading belong in a service method with a `TransactionTemplate`. If an error occurs in the middle, the status can no longer be changed; for important exports, first create the file completely and then offer it.
EXAMPLE:
```java
record RentalRow(long id, String customer) {}

interface RentalSource { Stream<RentalRow> of(YearMonth month); }

@RestController
class ExportController {
    private final RentalSource source;

    ExportController(RentalSource source) { this.source = source; }

    @GetMapping("/rentals/export")
    ResponseEntity<StreamingResponseBody> export(@RequestParam YearMonth month) {
        StreamingResponseBody body = out -> {
            var writer = new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));
            writer.write("id,customer\n");
            try (Stream<RentalRow> rows = source.of(month)) {
                for (var row : (Iterable<RentalRow>) rows::iterator) {
                    writer.write(row.id() + "," + quote(row.customer()) + "\n");
                }
            }
            writer.flush();
        };
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("rentals-" + month + ".csv").build().toString())
                .body(body);
    }

    static String quote(String value) {
        String safe = value.matches("(?s)[=+\\-@].*") ? "'" + value : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
```

## SCENARIO HARD
After the release of an upload for videos of up to 2 GB, instances in Kubernetes are restarted again and again, with the note "Evicted". Uploads break off with every new release. What is happening, and what do you suggest?
ANSWER: The container stores each upload temporarily on the disk of the pod. A few simultaneous videos exceed the limit for `ephemeral-storage`, and Kubernetes removes the pod. All other requests on it break off as well. With a release, the pod is stopped before an upload of several minutes is finished.
- Immediately: lower the limit again or restrict the number of simultaneous uploads, so that the rest of the service remains stable.
- The solution: the service checks the permission, the size and the type announced, creates an entry with the status "expected" and returns a presigned URL. The browser uploads directly to the object store, in parts, so that a broken connection only repeats one part.
- An event of the store triggers the check of type and viruses. Only then does the status become "released".
- A rule deletes incomplete parts and files that were not confirmed after a day.
- I measure how many uploads are finished, and how long it takes until release.
WHY: More disk space only moves the limit and does not solve the interruption by releases. The service should decide who may do something, and not carry the data itself.
