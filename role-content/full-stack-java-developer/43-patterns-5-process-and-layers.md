# Topic: Design Patterns and Principles

# Subtopic: Behavioral patterns › Template method

# Lesson

## TEXT Big picture
Open a file, read lines, check them, store them, close the file, write a report. For each supplier, the import does the same, only reading a line differs. If you copy the process each time, a correction has to be made in ten places. The template method fixes the process once and leaves single steps open. In its classic form, an abstract class does this and subclasses fill the gaps. In modern Java, the open step is usually passed in as a function, as with JdbcTemplate. This lesson shows both forms, their traps, and why the second has become the usual one.

## TEXT Level 1: Basics
Think of a form for a report. The headings, the order and the place for the signature are fixed. You only fill in the fields. Nobody can forget the date, as there is a field for it, and all reports look the same.

Whoever designs the form decides on what is fixed and what is free. If too much is free, it is no longer of any use. If too little is, everybody writes in the margin.

## TABLE Key terms
| Term | Meaning | Example |
| Template method | Fixed process, usually final | run() |
| Abstract step | Must be filled in | parse(line) |
| Hook | May be filled in, has a default | afterImport() |
| Hollywood principle | Do not call us, we call you | Framework calls your code |
| Execute around | Function in a fixed frame | jdbc.query(sql, mapper) |

## CODE First example
The classic form. The process is final, and two steps are open, one of them optional.
```java
public class Main {
    static abstract class Evening {
        final void run() {
            System.out.println("open doors");
            showFilm();
            if (hasDiscussion()) System.out.println("discussion");
            System.out.println("close doors");
        }
        abstract void showFilm();
        boolean hasDiscussion() { return false; }          // hook with a default
    }

    static class Premiere extends Evening {
        void showFilm() { System.out.println("film with speech"); }
        @Override boolean hasDiscussion() { return true; }
    }

    public static void main(String[] args) {
        new Premiere().run();   // open doors, film with speech, discussion, close doors
    }
}
```

## STEPS Level 2: Working knowledge
Classic, with inheritance:
1. The process stands in a final method of the abstract class.
2. Open steps are protected abstract, optional ones have an empty or sensible default.
3. As few open steps as possible, with clear names.
4. Document what a step may do, and when it is called.

Modern, with functions:
5. The process is a method that takes the open steps as parameters: Function, Consumer or an interface of its own.
6. It can be used anywhere without a subclass, and several can be combined.

You know the second form:
7. JdbcTemplate: connection, statement, errors and closing are fixed, you supply the SQL and the mapping.
8. TransactionTemplate: begin and commit are fixed, you supply the work.
9. Map.computeIfAbsent: looking up and storing are fixed, you supply the calculation.

## DIAGRAM Fixed process with open steps
Import run -> Open file : fixed
Open file -> Parse line : open step
Parse line -> Check and store : fixed
Check and store -> Report : fixed
CSV import -> Parse line : fills in

## TEXT Level 3: Advanced
The weakness of the classic form is the close connection. A subclass depends on the order in which the superclass calls its methods. If the superclass is changed, subclasses break that nobody had thought of. In addition, Java permits only one superclass.

Never call an open step in the constructor. The fields of the subclass are not yet set at this point.

Forgotten super calls are a sign of a wrong division. If the documentation says "when overriding, call super.close() first", then close should be final and call an additional empty method onClose.

With functions, exceptions are the difficult part. Function does not permit checked ones. An interface of your own with throws IOException, or with a generic exception type, solves this.

Execute around is particularly good for resources: whoever borrows something cannot forget to give it back. The function must not let the resource escape: a lazily evaluated stream over a closed connection fails later.

If more than two or three steps are open, combine them in an interface. Then it is a strategy, and the boundary between the two has disappeared.

## CODE Production example
Import with a fixed process and one open step. Faulty lines do not stop the import but appear in the report with their number.
```java
@FunctionalInterface
interface LineParser<T> { T parse(String line) throws Exception; }

record ImportReport(int imported, List<String> errors) {}

class LineImport {
    private static final int BATCH_SIZE = 500;
    private static final int MAX_ERRORS = 100;

    /** Reading, batches and errors are fixed; the parser and the target are open. */
    static <T> ImportReport run(Path file, LineParser<T> parser, Consumer<List<T>> target)
            throws IOException {
        List<String> errors = new ArrayList<>();
        List<T> batch = new ArrayList<>(BATCH_SIZE);
        int imported = 0;
        int lineNumber = 0;
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) continue;
                try {
                    batch.add(Objects.requireNonNull(parser.parse(line)));
                } catch (Exception e) {
                    errors.add("line " + lineNumber + ": " + e.getMessage());
                    if (errors.size() >= MAX_ERRORS) {
                        throw new IOException("too many errors, the last one: " + errors.getLast());
                    }
                }
                if (batch.size() == BATCH_SIZE) imported += flush(batch, target);
            }
        }
        imported += flush(batch, target);
        return new ImportReport(imported, List.copyOf(errors));
    }

    private static <T> int flush(List<T> batch, Consumer<List<T>> target) {
        if (batch.isEmpty()) return 0;
        target.accept(List.copyOf(batch));
        int size = batch.size();
        batch.clear();
        return size;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| One or two open steps | Method with a function | No inheritance |
| Framework with many hooks | Abstract class | Defaults, documented points |
| Whole algorithm exchangeable | Strategy | Not only steps |
| Borrow a resource | Execute around | Is always returned |
| Only common helper methods | Class of its own | Inheritance would be wrong |

## TEXT Level 4: Architect
A fixed process is a powerful instrument for guaranteeing something: logging, rights, transactions and metrics for every import, without anybody having to think of it. This is how a team that provides a platform ensures standards.

The counterpart is stiffness. If each new case needs a further hook, the process was not as uniform as assumed. An abstract class with twelve hooks can no longer be understood. Then it is better to offer building blocks that each user puts together.

Keep abstract base classes away from public libraries. Each protected method is part of the interface for ever.

## TEXT A design decision
Eight reports share loading, formatting and sending. At present there is an abstract class with nine hooks. Option one: continue to extend. Option two: a method that takes data source and layout as parameters. Option three: eight separate classes with common helpers.

It turns out that only two of the nine hooks are used by more than one report. The team chooses option two: a record Report with title, query and columns, and one method that processes it.

## LIST Common mistakes
- Open step called in the constructor. Fields are null. Separate method.
- Process not final. Subclass changes the order. final.
- Many hooks. Nobody understands the process. Building blocks.
- super call required. It is forgotten. Empty method onX.
- Resource escapes from the function. Closed when used. Evaluate within it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is fixed, what is open? | Process, single steps |
| Working | An example from Spring? | JdbcTemplate, TransactionTemplate |
| Advanced | Why functions rather than inheritance? | Coupling, single superclass |
| Architect | What does it guarantee? | Standards for every process |

## LIST Remember
- Fix the process, leave steps open.
- Pass a function rather than inherit.
- Few open steps.
- Borrow and give back in one method.
- Not in the constructor.

# Questions

## THEORY MEDIUM
Compare the template method with the strategy pattern. Why is a variant with functions usually chosen in modern Java?
ANSWER: Both separate a fixed part from a variable one. The template method uses inheritance: the subclass fills gaps, and the choice is fixed at compile time. The strategy uses composition: the variable part is passed as an object and can be exchanged at runtime. Functions make this second way as short as an overridden method, without using up the only superclass and without knowledge of the inside of the base class. They can also be tested individually.
WHY: Abstract classes remain sensible if there are many optional points with defaults, or if a framework controls the life cycle, as with `HttpServlet`.

## MULTIPLE_CHOICE HARD
`jdbcTemplate.query(sql, rowMapper)` is considered an example of the template idea. Which part is fixed?
OPTIONS:
( ) The conversion of a row into an object
( ) The SQL text
( ) The type of the result
(*) Fetching and returning the connection, executing, going through the rows and translating the exceptions
ANSWER: These steps are the same each time, and errors in them are expensive, such as a connection that is not returned. Query and mapping are open and are passed in.
WHY: Such a form is also called "execute around". The benefit is not only less code but that the critical part cannot be forgotten.

## CODE_OUTPUT MEDIUM
What is printed?
```java
public class Main {
    static abstract class Job {
        final String run() {
            String log = "start ";
            try {
                log += work();
            } catch (RuntimeException e) {
                log += onError(e);
            } finally {
                log += " end";
            }
            return log;
        }
        String work() { throw new IllegalStateException("x"); }
        String onError(RuntimeException e) { throw e; }
    }

    public static void main(String[] args) {
        Job good = new Job() { String work() { return "ok"; } };
        Job tolerant = new Job() { String onError(RuntimeException e) { return "ignored"; } };
        Job strict = new Job() { };
        System.out.println(good.run() + " | " + tolerant.run());
        try {
            strict.run();
        } catch (IllegalStateException e) {
            System.out.println("failed " + e.getMessage());
        }
    }
}
```
ANSWER: `start ok end | start ignored end` and `failed x`. `onError` is a hook. By default it throws the exception again. Only the second job overrides it. The `finally` block is executed in all cases, but its text is lost with the third, as `run` does not return a value.
WHY: A default that passes on errors is the safe choice: whoever wants to ignore them must say so explicitly.

## CODING MEDIUM
Write a method that carries out work under a lock and with a time limit for obtaining it: `<T> T withLock(Lock lock, Duration wait, Callable<T> work)`. The lock must always be released.
ANSWER: `tryLock` with a time limit; if it fails, an exception, without `unlock`. Then `try`/`finally` around the work.
WHY: The caller cannot forget to release it, since it never sees `unlock`. `tryLock` stands before the `try`: if it were inside, `unlock` would be called for a lock that was never obtained, and an `IllegalMonitorStateException` would hide the actual cause.
EXAMPLE:
```java
class Locks {
    static <T> T withLock(Lock lock, Duration wait, Callable<T> work) throws Exception {
        if (!lock.tryLock(wait.toMillis(), TimeUnit.MILLISECONDS)) {
            throw new TimeoutException("lock not free after " + wait);
        }
        try {
            return work.call();
        } finally {
            lock.unlock();
        }
    }
}
```

## SCENARIO HARD
An abstract class `BaseController` has 900 lines. All 70 controllers inherit from it because of helper methods, checks of rights and error handling. A change in it often breaks controllers that nobody expected. How do you dissolve this?
ANSWER: Inheritance is used here for reuse although there is no common process. Dissolve it step by step, by subject:
- Error handling into a `@RestControllerAdvice`. It then applies to all controllers without inheritance.
- Rights into Spring Security: rules per path or `@PreAuthorize`.
- The user logged in: `@AuthenticationPrincipal` as a parameter instead of a method of the base class.
- Helper methods into small classes that are injected where they are needed, or static functions without state.
- Per subject: provide the new way, convert the controllers in groups, delete the method from the base class. After each step, everything can be delivered.
- An ArchUnit rule forbids new classes from inheriting from it.
- Before that, tests for a few representative controllers: rights, format of errors.
WHY: A base class is a dependency that cannot be exchanged or left out in a test. If it only contains tools, it is the wrong means. A template method would be justified if a fixed process were in it.

# Subtopic: Behavioral patterns › Chain of responsibility

# Lesson

## TEXT Big picture
A request arrives at a server. Is it too large? Is the person logged in? Are they allowed to do this? Does the cache already have the answer? Each question belongs to a different part of the program, and each may end the matter. If all of this is in one method, nobody can change the order or leave out a check. In a chain, each part is a link of its own: it handles the request, passes it on, or stops. Every web server works like this, and so does Spring Security. This lesson shows the two forms of the pattern, how to build a chain, and how to find out why a request did not get through.

## TEXT Level 1: Basics
Think of a complaint in the cinema. The usher can offer another seat. If this is not enough, the shift manager comes, who may refund the money. Only for difficult cases is the management asked. You as a guest do not have to know who is responsible.

There is also a second form: the control at the entrance. Ticket, age, bag: each station looks at you, and only if all agree do you get in.

## TABLE Key terms
| Term | Meaning | Example |
| Handler | One link of the chain | AgeCheck |
| First match | One takes over, then it ends | Complaint |
| Filter chain | Each does its part and passes on | Servlet filters |
| Short circuit | A link stops the chain | 401 without login |
| End of the chain | What happens if nobody is responsible | Default, exception |

## CODE First example
First match: the first link that has an answer wins. The end of the chain is defined.
```java
public class Main {
    record Complaint(String text, int cents) {}

    interface Handler { Optional<String> handle(Complaint complaint); }

    static final List<Handler> CHAIN = List.of(
            c -> c.cents() == 0 ? Optional.of("usher: another seat") : Optional.empty(),
            c -> c.cents() <= 2_000 ? Optional.of("shift manager: refund") : Optional.empty());

    static String solve(Complaint complaint) {
        return CHAIN.stream()
                .map(handler -> handler.handle(complaint))
                .flatMap(Optional::stream)
                .findFirst()                        // later links are not asked
                .orElse("management: please wait");
    }

    public static void main(String[] args) {
        System.out.println(solve(new Complaint("noise", 0)));            // usher: another seat
        System.out.println(solve(new Complaint("no sound", 1_200)));     // shift manager: refund
        System.out.println(solve(new Complaint("group", 50_000)));       // management: please wait
    }
}
```

## STEPS Level 2: Working knowledge
Which form?
1. One is to take over: a list, and the first with a result wins.
2. Each is to add something, before and after: a filter chain in which each link calls the next.
3. All problems are to be collected: a list of checks without stopping. Strictly speaking this is no chain.

In Spring:
4. Servlet filters: before Spring MVC, for everything, including static files.
5. HandlerInterceptor: knows the controller method.
6. Spring Security: a chain of filters of its own, configured with SecurityFilterChain.
7. ClientHttpRequestInterceptor: the same on the side of the client.

Decide on the order deliberately:
8. Cheap checks first, expensive ones last.
9. What must see everything, such as logging and request number, goes to the front.
10. Error handling outside, so that it catches errors of all links.

## DIAGRAM A request through the filters
Request -> Request number : first
Request number -> Login : pass on
Login -> Rights : known person
Login -> Answer 401 : stop
Rights -> Controller : allowed
Rights -> Answer 403 : stop

## TEXT Level 3: Advanced
With a filter chain, the code before the call of the next link sees the request, the code after it the answer. The first link is therefore also the last. If it forgets to call the next, the request ends there without a message, usually as an empty page with status 200.

If a link sets something that is bound to the thread, such as the number of the request in the MDC, it must remove it again in a finally. Otherwise the next request in the same thread carries it.

Reading the body of a request in a filter uses it up. The controller then gets nothing. ContentCachingRequestWrapper keeps it, but only after it has been read.

A request with an error passes through the filters a second time under certain circumstances, since the server forwards it internally to /error. OncePerRequestFilter prevents double execution per dispatch.

The difference from the decorator: there, each layer passes on and adds something. In a chain, each link may decide that it ends here. In code, both look the same.

If no link is responsible, this must be visible. A chain that silently does nothing is the most frequent complaint about this pattern.

## CODE Production example
A filter chain by hand, in the form that web servers and HTTP clients use. Each link decides whether and when it calls the next.
```java
record Request(String path, Map<String, String> headers) {}
record Response(int status, String body) {}

interface Next { Response proceed(Request request); }
interface Filter { Response apply(Request request, Next next); }

class Pipeline {
    private final List<Filter> filters;
    private final Next endpoint;

    Pipeline(List<Filter> filters, Next endpoint) {
        this.filters = List.copyOf(filters);
        this.endpoint = endpoint;
    }

    Response handle(Request request) { return next(0).proceed(request); }

    private Next next(int index) {
        if (index == filters.size()) return endpoint;
        return request -> filters.get(index).apply(request, next(index + 1));
    }
}

class Filters {
    /** Outside: turns every exception into an answer. */
    static final Filter ERRORS = (request, next) -> {
        try {
            return next.proceed(request);
        } catch (RuntimeException e) {
            return new Response(500, "internal error");        // details only in the log
        }
    };

    static Filter login(Set<String> validTokens) {
        return (request, next) -> validTokens.contains(request.headers().getOrDefault("token", ""))
                ? next.proceed(request)
                : new Response(401, "please log in");
    }

    static Filter maxPathLength(int max) {
        return (request, next) -> request.path().length() <= max
                ? next.proceed(request)
                : new Response(414, "path too long");
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Technical, for all requests | Servlet filter | Before everything else |
| Needs the controller method | HandlerInterceptor | Knows the handler |
| Around business methods | Aspect | Outside the web too |
| Collect all errors | List of checks | User sees everything at once |
| Always exactly one responsible | Map with a key | Direct, no search |

## TEXT Level 4: Architect
In systems, the chain runs across several stages: CDN, firewall, load balancer, gateway, filters, controller. A request can be refused at each one. For troubleshooting, each must state who refused it, and the request number must run through all of them.

Decide per rule on one place. If login is checked at the gateway, the service must still not trust blindly: whoever reaches it directly would have free access. Check the token there too, but manage the rules in one place.

Each link costs time with every request. Ten filters with a query to the database each are ten queries before the actual work begins.

## TEXT A design decision
Orders over certain amounts need approvals: up to 500 euros none, up to 5,000 by the team lead, above that by the management. Option one: a chain of handler objects. Option two: a table with limits and roles. Option three: a workflow engine.

The rule only consists of numbers and roles, and the business wants to change them. The team chooses option two and reads the level required in one query. A chain in the code would have looked more elegant and been less useful.

## LIST Common mistakes
- Next link not called. Empty answer. Test each filter.
- End not defined. Request disappears. Default or exception.
- MDC not cleared. Foreign request number. finally.
- Body read in the filter. Controller gets nothing. Wrapper.
- Expensive check first. Every request is slow. Cheap ones first.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Where do you find it in Java? | Servlet filters, Spring Security |
| Working | Filter or interceptor? | Before MVC, knows the method |
| Advanced | Difference from the decorator? | May stop |
| Architect | Where do you check the login? | One rule, several stages |

## LIST Remember
- Handle, pass on or stop.
- Define the end.
- The order is part of the behaviour.
- The first link is also the last.
- Clean up in finally.

# Questions

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.*;
import java.util.function.*;

public class Main {
    interface Link { String apply(String in, UnaryOperator<String> next); }

    static String run(List<Link> links, int i, String in) {
        if (i == links.size()) return in.toUpperCase();
        return links.get(i).apply(in, s -> run(links, i + 1, s));
    }

    public static void main(String[] args) {
        List<Link> links = List.of(
                (in, next) -> "[" + next.apply(in + "1") + "]",
                (in, next) -> in.startsWith("x") ? "stop" : next.apply(in + "2") + "!",
                (in, next) -> next.apply(in.replace("a", "b")));
        System.out.println(run(links, 0, "a") + " " + run(links, 0, "x"));
    }
}
```
ANSWER: `[B12!] [stop]`. With "a", the links add 1 and 2, the third replaces a by b, and the end converts to upper case: `B12`. On the way back, "!" is added, then the brackets. With "x", the second link stops, but the first still puts its brackets around.
WHY: What a link does after the call also applies to an early stop by a later link. For this reason, logging and error handling are placed at the very front.

## CODING MEDIUM
A form should show all errors at once. Write a check that combines any number of rules for a type `T` and returns all messages. A rule can say that the following ones no longer make sense in case of an error (for example, an empty address needs no check of its format).
ANSWER: A rule consists of a condition, a message and a flag `stop`. The list is worked through in order. After an error with `stop`, it ends.
WHY: This is the middle way between the chain (first one ends it) and pure collecting. For simple cases, Bean Validation with annotations is enough; there, group sequences achieve the same. The rules remain plain data and can be tested individually.
EXAMPLE:
```java
record Rule<T>(Predicate<? super T> valid, String message, boolean stop) {
    static <T> Rule<T> check(Predicate<? super T> valid, String message) {
        return new Rule<>(valid, message, false);
    }

    static <T> Rule<T> require(Predicate<? super T> valid, String message) {
        return new Rule<>(valid, message, true);
    }
}

class Rules {
    static <T> List<String> problems(T value, List<Rule<T>> rules) {
        List<String> problems = new ArrayList<>();
        for (Rule<T> rule : rules) {
            if (rule.valid().test(value)) continue;
            problems.add(rule.message());
            if (rule.stop()) break;
        }
        return problems;
    }
}
```

## SCENARIO HARD
In a Spring Boot application, some requests answer with 200 and an empty body. In the log of the controller, nothing appears. There are nine filters, three of them written in-house. How do you find the cause?
ANSWER: The request ends in the chain before the controller. A filter neither calls `chain.doFilter` nor sets a status, hence the default 200.
- Reproduce it with one of the affected requests, and compare it with a working one: header, method, path, size.
- Set the log level for `org.springframework.security` and `org.springframework.web` to DEBUG for a short time. Security displays the filters that are run through.
- Check the three in-house filters: is there a branch with `return` without `doFilter` and without a status, or a `catch` that swallows the exception?
- Set a breakpoint in the first filter and step through, if it can be reproduced locally.
- Correct it: whoever stops must set a status and a message, and a log entry with the reason is part of it.
- A test per filter: passes on in the good case, answers with the right status in the bad case.
- A metric for refused requests per filter, so that it is noticed next time.
WHY: Stopping silently is the typical weakness of this pattern. The rule "whoever stops says why" is worth more than any tool.

# Subtopic: Behavioral patterns › State

# Lesson

## TEXT Big picture
An order can be paid, cancelled or refunded, but not everything at any time. If this knowledge is spread over conditions such as "if status is PAID and not yet shown", contradictions arise: somewhere a check is missing, and a refunded ticket is let in. The state pattern describes explicitly which states there are, what is allowed in each one, and which follows. This turns scattered conditions into a picture that can be discussed with the business. This lesson shows three ways in Java, from an enum with a table to sealed types, and what has to be considered when the state is in a database.

## TEXT Level 1: Basics
Think of a drinks machine. Without money, pressing a button does nothing. With money inserted, a drink comes out. When it is empty, it gives the money back. The same button, a different effect each time, depending on the state.

You could draw this: circles for the states, arrows for what is possible. Whatever has no arrow is not possible. This drawing is the pattern.

## TABLE Key terms
| Term | Meaning | Example |
| State | Situation with its own rules | PAID |
| Transition | Permitted change | PAID to CANCELLED |
| Trigger | What causes it | Customer cancels |
| Final state | No way out of it | REFUNDED |
| State machine | All states and transitions | Order process |
| Guard | Additional condition | Only before the film starts |

## CODE First example
An enum with a table of the permitted transitions. What is not in it is not possible.
```java
public class Main {
    enum Status {
        RESERVED, PAID, USED, CANCELLED;

        private static final Map<Status, Set<Status>> ALLOWED = Map.of(
                RESERVED, Set.of(PAID, CANCELLED),
                PAID, Set.of(USED, CANCELLED),
                USED, Set.of(),
                CANCELLED, Set.of());

        Status to(Status next) {
            if (!ALLOWED.get(this).contains(next)) {
                throw new IllegalStateException(this + " -> " + next + " is not possible");
            }
            return next;
        }
    }

    public static void main(String[] args) {
        Status status = Status.RESERVED.to(Status.PAID).to(Status.USED);
        System.out.println(status);                        // USED
        try {
            status.to(Status.CANCELLED);
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());            // USED -> CANCELLED is not possible
        }
    }
}
```

## STEPS Level 2: Working knowledge
Three ways, according to need:
1. Only check permitted changes: an enum with a table, as above.
2. Behaviour differs per state: classic pattern, a class per state that implements all actions.
3. Each state has data of its own: a sealed interface with a record per state. A paid order has a payment number, a reserved one does not.

How to introduce it:
4. Draw the states and arrows with the business. Usually, missing cases come to light in the process.
5. Offer actions and not setters: order.cancel(), not order.setStatus(...).
6. One place changes the state, and it checks every time.
7. Decide what happens with an action that is not permitted: exception, or no effect if it was already done.

Testing:
8. Go through all combinations of state and action. With 5 states and 6 actions, that is 30 cases, easily done in a table.

## DIAGRAM States of a ticket
Reserved -> Paid : pay
Reserved -> Expired : 10 minutes over
Paid -> Used : scan at entrance
Paid -> Cancelled : before the film
Cancelled -> Refunded : bank confirms

## TEXT Level 3: Advanced
In the database, two requests can change the state at the same time: one cancels, one scans at the entrance. Both read PAID, both consider their change permitted. The remedy is a condition in the update: "set status = 'USED' where id = ? and status = 'PAID'". If no row is affected, somebody else was faster. Optimistic locking with a version does the same.

Repetition: the bank reports twice that a refund has been made. The second time, the state is already REFUNDED. This is no error. Distinguish "already done" from "not possible".

With sealed types, the compiler prevents nonsense: a method refund(Paid order) cannot be called with a reserved order at all. In return, storing is more laborious, as each state has its own fields.

Boolean fields are a hidden state machine: paid, cancelled and used give eight combinations, of which four make sense. Replace them with one status.

Too many states are often two machines in one: payment and delivery run independently. Two status fields with four values each are clearer than one with sixteen.

Time is a trigger too. Whether a reservation has expired is better calculated from its time than relying on a job that sets the status.

## CODE Production example
Sealed types: each state carries only the data that exists in it, and each action accepts only states in which it is possible.
```java
sealed interface Ticket permits Reserved, Paid, Cancelled, Used {}
record Reserved(String seat, Instant until) implements Ticket {}
record Paid(String seat, String paymentId, Instant showStart) implements Ticket {}
record Cancelled(String seat, String paymentId, Instant at) implements Ticket {}
record Used(String seat, Instant at) implements Ticket {}

class TicketProcess {
    private static final Duration CANCEL_BEFORE = Duration.ofHours(1);

    static Paid pay(Reserved ticket, String paymentId, Instant showStart, Instant now) {
        if (now.isAfter(ticket.until())) throw new IllegalStateException("reservation expired");
        return new Paid(ticket.seat(), paymentId, showStart);
    }

    static Cancelled cancel(Paid ticket, Instant now) {
        if (now.isAfter(ticket.showStart().minus(CANCEL_BEFORE))) {
            throw new IllegalStateException("too late to cancel");
        }
        return new Cancelled(ticket.seat(), ticket.paymentId(), now);
    }

    /** Here the state is only known at runtime, so all cases must be answered. */
    static String atEntrance(Ticket ticket) {
        return switch (ticket) {
            case Paid paid -> "welcome, seat " + paid.seat();
            case Reserved reserved -> "please pay first";
            case Cancelled cancelled -> "this ticket was cancelled";
            case Used used -> "already used at " + used.at();
        };
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Only check transitions | Enum with a table | Small and clear |
| Much behaviour per state | Class per state | Everything about one state together |
| Different data per state | Sealed records | Impossible states cannot be written |
| Runs for days, several systems | Workflow engine | Survives restarts, visible |
| Two situations only | boolean | Nothing to manage |

## TEXT Level 4: Architect
The state diagram is one of the best documents for talking to the business: everybody understands it, and gaps show at once. Generate it from the table in the code, so that it stays right.

Keep a history: who changed which state when and why. For complaints and evaluations, this is more important than the present state. A second table with one row per transition is enough.

If several services take part, each has its own view of the state. Define who is in charge. The others receive events and can lag behind for a while.

## TEXT A design decision
An order has six boolean columns, and there are 40 orders that are cancelled and shipped at the same time. Option one: correct the 40. Option two: one status column with a check in the code. Option three: additionally a condition in the database.

The team chooses option three: a status, one place in the code for the transitions, and an update with a condition on the old status. The 40 cases are clarified individually beforehand, since each is a real contradiction.

## LIST Common mistakes
- setStatus public. Any change is possible. Actions with names.
- Several booleans. Impossible combinations. One status.
- Reading and writing without a condition. Two changes at once. where status = ...
- Repetition treated as an error. Alarm for no reason. "Already done".
- One machine for two processes. Too many states. Separate them.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | When is it useful? | Permitted actions depend on the state |
| Working | How in Java? | Enum with a table, sealed records |
| Advanced | Two changes at the same time? | Condition in the update, version |
| Architect | State over several services? | One in charge, events, history |

## LIST Remember
- Draw states and transitions.
- Actions instead of setters.
- One place checks.
- The old state belongs in the update.
- Record the history.

# Questions

## THEORY HARD
Two requests change the same order at the same time: one cancels, the other ships. Both check the state in Java and then save. What can happen, and which two solutions are there?
ANSWER: Both read `PAID`, both checks succeed, and the second save overwrites the first. The order is then cancelled and has been shipped anyway. First solution: a conditional update, `update orders set status = 'SHIPPED' where id = ? and status = 'PAID'`; if 0 rows are affected, the action is refused. Second: optimistic locking with `@Version`; the second save fails with an exception, and the request is repeated or refused with the new state.
WHY: The table of transitions in the code alone is not enough, since it checks an outdated state. Only the database sees both. For external effects such as shipping: first change the state, then trigger, with an outbox.

## CODE_OUTPUT MEDIUM
What is printed?
```java
public class Main {
    enum Door {
        OPEN { Door push() { return CLOSED; } },
        CLOSED { Door push() { return OPEN; } Door lock() { return LOCKED; } },
        LOCKED { Door unlock() { return CLOSED; } };

        Door push() { return this; }
        Door lock() { return this; }
        Door unlock() { return this; }
    }

    public static void main(String[] args) {
        Door door = Door.OPEN;
        door = door.lock().push().lock().push().unlock().push();
        System.out.println(door + " " + door.lock());
    }
}
```
ANSWER: `OPEN OPEN`. Step by step: `lock` on OPEN has no effect; `push` gives CLOSED; `lock` gives LOCKED; `push` has no effect; `unlock` gives CLOSED; `push` gives OPEN. The final `lock` on an open door again has no effect.
WHY: Each constant overrides only what is possible in it. The default "remains unchanged" is convenient here, but in business processes it hides errors. There, an exception is the better default.

## CODING HARD
Write a small generic state machine: transitions are entered as "from state, with event, to state". `fire` returns the next state or throws an exception. It should also be able to name the events permitted in a state.
ANSWER: A map from state to a map from event to next state. The machine itself stores no present state, so a single object is enough for all orders.
WHY: Because it is stateless, it is safe for threads and easy to test. The permitted events can be passed on to the user interface, so that it only shows possible buttons and does not have its own copy of the rules. For guards and actions, there is Spring Statemachine, which is rarely necessary.
EXAMPLE:
```java
class StateMachine<S extends Enum<S>, E extends Enum<E>> {
    private final Map<S, Map<E, S>> transitions = new HashMap<>();

    StateMachine<S, E> allow(S from, E event, S to) {
        S previous = transitions.computeIfAbsent(from, state -> new LinkedHashMap<>())
                .putIfAbsent(event, to);
        if (previous != null) {
            throw new IllegalArgumentException(from + " with " + event + " already leads to " + previous);
        }
        return this;
    }

    S fire(S from, E event) {
        S to = transitions.getOrDefault(from, Map.of()).get(event);
        if (to == null) {
            throw new IllegalStateException(event + " is not possible in " + from
                    + ", only " + allowed(from));
        }
        return to;
    }

    Set<E> allowed(S state) {
        return Collections.unmodifiableSet(transitions.getOrDefault(state, Map.of()).keySet());
    }
}
```

# Subtopic: Enterprise patterns › DTO and DAO

# Lesson

## TEXT Big picture
A customer in the database has 30 columns, among them a hashed password. The page needs a name and a city. If the entity goes straight out as JSON, everybody sees everything, and each renamed column breaks the app. Two patterns separate the layers: the DTO is an object for transport, tailored to what one side needs. The DAO hides how data is stored. Both are old, and Spring Data and records have made them so easy that one hardly notices them. This lesson shows when you need them, how to convert between the forms without effort, and when the separation is only additional work.

## TEXT Level 1: Basics
Think of a cloakroom and a delivery note. At the cloakroom you say "number 42" and get your coat. How the coats are hung up behind the counter does not concern you: this is the DAO.

The delivery note lists what is in the parcel, with only the details that the receiver needs. It is not the goods and not the internal file on the customer: this is the DTO.

## TABLE Key terms
| Term | Meaning | Example |
| DTO | Data for transport, no behaviour | FilmResponse |
| Entity | Object with identity, stored | Film |
| DAO | Access to data per table | FilmDao |
| Repository | Collection of domain objects | FilmRepository |
| Projection | Query that loads only certain columns | Record in the select |
| Mapper | Converts between forms | MapStruct |

## CODE First example
The entity contains something that must not leave the house. The DTO is a record with a conversion method.
```java
public class Main {
    static class Customer {
        long id = 7;
        String name = "Ada";
        String passwordHash = "$2a$10$...";
        LocalDate birthday = LocalDate.of(1990, 5, 1);
    }

    record CustomerResponse(long id, String name) {
        static CustomerResponse from(Customer customer) {
            return new CustomerResponse(customer.id, customer.name);
        }
    }

    public static void main(String[] args) {
        System.out.println(CustomerResponse.from(new Customer()));   // CustomerResponse[id=7, name=Ada]
    }
}
```

## STEPS Level 2: Working knowledge
DTOs:
1. A record per use: CreateFilmRequest, FilmResponse, FilmListItem.
2. Requests carry the validation annotations. Responses do not need any.
3. Do not use the same one for reading and writing. When creating, there is no id.
4. Conversion within the transaction, so that lazily loaded data is available.
5. For lists: load the DTO directly with a projection instead of loading entities and throwing most of it away.

Converting:
6. By hand with from and toEntity: clear, the compiler helps.
7. MapStruct with many similar classes. It generates code and reports missing fields when compiling.
8. No libraries that copy by reflection: they hide errors until runtime.

DAO and repository:
9. In Spring, the interface JpaRepository is usually enough.
10. For complex SQL: a class of its own with JdbcClient.

## DIAGRAM Forms of the data by layer
Browser -> Controller : CreateFilmRequest
Controller -> FilmService : same record
FilmService -> FilmRepository : Film entity
FilmRepository -> Database : rows
FilmService -> FilmResponse : converts
FilmResponse -> Browser : JSON

## TEXT Level 3: Advanced
Mass assignment is the most dangerous mistake: if the controller accepts the entity itself, somebody can send "role": "ADMIN" along with it, and it is stored. A request DTO contains only what may be changed.

For partial changes, null is ambiguous: "not sent" or "delete it"? Either replace the whole object with PUT, or accept JSON Merge Patch as a JsonNode, or offer single actions such as "change address".

DAO and repository are often equated. The DAO thinks in tables and statements. The repository thinks in domain objects and returns complete aggregates, even if they consist of several tables. Spring Data calls everything a repository, whichever way you use it.

A generic DAO for all entities with findAll and save is only a further layer above EntityManager without added value.

Projections save a lot. An entity with 30 columns and three relations compared with a record with three values often makes a factor of ten. In addition, Hibernate need not remember and compare anything.

Do domain objects and entities need to be separated too? With complex rules, it can pay off. In most applications, it doubles the work without a benefit. Begin with one class, and separate if JPA hinders the model.

## CODE Production example
Reading with a projection, writing with a request record. The interface shows what the business logic needs, and the implementation can be replaced by a map in a test.
```java
import java.sql.*;
import java.util.*;
import javax.sql.DataSource;

record FilmListItem(long id, String title, long showings) {}
record RenameFilmRequest(String title) {
    RenameFilmRequest {
        if (title == null || title.isBlank()) throw new IllegalArgumentException("title is required");
        title = title.strip();
    }
}

interface FilmQueries { List<FilmListItem> withMostShowings(int limit); }

/** DAO with SQL of its own; in Spring, JdbcClient does the same in fewer lines. */
class JdbcFilmQueries implements FilmQueries {
    private final DataSource dataSource;

    JdbcFilmQueries(DataSource dataSource) { this.dataSource = dataSource; }

    @Override public List<FilmListItem> withMostShowings(int limit) {
        String sql = """
                select f.id, f.title, count(s.id) as showings
                from film f left join showing s on s.film_id = f.id
                group by f.id, f.title
                order by showings desc, f.title
                fetch first ? rows only
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            try (ResultSet rows = statement.executeQuery()) {
                List<FilmListItem> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(new FilmListItem(rows.getLong("id"), rows.getString("title"),
                            rows.getLong("showings")));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("film list could not be loaded", e);
        }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Public API | DTO always | Contract independent of tables |
| List with few columns | Projection | Loads only what is needed |
| Change with rules | Entity and repository | Changes are detected |
| Evaluation over many tables | DAO with SQL | JPA would be in the way |
| Small internal tool | Entity directly may be enough | No second user |

## TEXT Level 4: Architect
A DTO of a public interface is a contract. Others build on it, so it is changed according to other rules than a table: add fields, do not rename. The separation gives you the freedom to rebuild the inside at any time.

Do not share DTO classes between services through a library. Each side has its own class with the fields it needs, and the contract is the description, for example OpenAPI. Otherwise, everybody has to update at the same time.

Not each layer needs its own form. Four classes with the same fields for one table are a sign that nobody has asked about the benefit. Usually two are enough: outside and inside.

## TEXT A design decision
An internal administration tool with 25 simple tables is being built. Option one: DTO, domain object and entity for each. Option two: entity and DTO. Option three: only entities.

With option one, 75 classes and 50 conversions would be needed. Option three would bring mass assignment and problems with lazy loading. The team chooses option two, with projections for the lists.

## LIST Common mistakes
- Entity as a request. Mass assignment. Request record.
- Entity as a response. Secret fields, endless recursion. Response record.
- One DTO for everything. Half the fields are null. One per use.
- Converting after the transaction. LazyInitializationException. In the service.
- Loading entities for lists. Slow. Projection.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | DTO or entity? | Transport, stored with identity |
| Working | How do you convert? | By hand, MapStruct, projection |
| Advanced | DAO or repository? | Tables, domain objects |
| Architect | How many forms do you need? | Outside and inside, contract |

## LIST Remember
- Outside is a contract, inside is free.
- One record per use.
- Never accept an entity from outside.
- Lists with projections.
- Not more layers than benefits.

# Questions

## CODING MEDIUM
This endpoint has two serious weaknesses. Name them and write the corrected data classes and the conversion.
```java
@PutMapping("/users/{id}")
User update(@PathVariable long id, @RequestBody User user) {
    user.setId(id);
    return userRepository.save(user);
}
// User: id, email, displayName, role, passwordHash
```
ANSWER: First, mass assignment: the client can send `role` and `passwordHash`, and these are stored. Second, the answer contains the password hash. In addition, fields that are not sent are overwritten with `null`. Solution: a request with only the permitted fields, load the existing user, change it, and return a response record.
WHY: It must also be checked whether the person logged in may change precisely this user. `@JsonIgnore` on the hash would correct the answer but is easily forgotten with the next field. A record that lists what is permitted is safer than a list of what is forbidden.
EXAMPLE:
```java
record UpdateUserRequest(String displayName) {}

record UserResponse(long id, String email, String displayName) {}

class User {
    final long id;
    String email;
    String displayName;
    String role = "USER";
    String passwordHash;

    User(long id, String email) { this.id = id; this.email = email; }

    void rename(String newName) {
        if (newName == null || newName.isBlank()) throw new IllegalArgumentException("name is required");
        this.displayName = newName.strip();
    }

    UserResponse toResponse() { return new UserResponse(id, email, displayName); }
}

class UserUpdate {
    static UserResponse update(User existing, UpdateUserRequest request) {
        existing.rename(request.displayName());        // everything else stays as it is
        return existing.toResponse();
    }
}
```

## MULTIPLE_CHOICE HARD
A page displays 200 films with title and year. The entity has 25 columns and an eagerly loaded relation to the distributor. What improves the loading time the most?
OPTIONS:
( ) Load the entities, then convert them to DTOs with MapStruct
(*) A projection: the query selects only title and year directly into a record
( ) `@Transactional(readOnly = true)` on the service
( ) Load the entities in parallel with `parallelStream`
ANSWER: Only the projection reduces what is read from the database and transferred. The relation is not loaded either, and Hibernate need not manage any objects.
WHY: Converting afterwards does not change what has already been loaded. `readOnly` saves the comparison of changes, but only a small part of the time. A parallel stream over JPA entities is dangerous, since the session is not safe for threads.

## SCENARIO HARD
In a system there are, for each table, an entity, a domain object, a service DTO and an API DTO, all with the same fields. A new field needs changes in nine files. The team wants to abolish all DTOs. What do you advise?
ANSWER: The irritation is justified, but the outermost form is the one with the greatest benefit.
- Keep: request and response records at the API. They protect against mass assignment and secret fields, and make changes to tables possible without breaking clients.
- Abolish: the service DTO, where it is only a copy. The service can accept the request record and return the response.
- Domain object and entity: combine where there are no special rules. Leave them separate where the domain model really looks different.
- Proceed table by table, whenever something is changed there anyway.
- For the remaining conversion, methods in the record or MapStruct.
- Rule for the team: a further form needs a reason that can be stated in one sentence.
- Then a new field needs about three to four files, and each has a purpose.
WHY: "Always all layers" and "no layers" are both decisions without considering the individual case. The question is: which change does this separation protect me from, and is it likely?

# Subtopic: Architectural patterns › MVC

# Lesson

## TEXT Big picture
What the user sees, what the program knows and how input is reacted to are three different things. If they are mixed, there is SQL in the page and HTML in the price calculation, and nobody can change one without the other. MVC separates them into model, view and controller. The idea comes from the 1970s and has survived many technologies, from desktop programs to web frameworks. In a Spring REST application with Angular, it has changed its form but not its aim. This lesson shows the classic form, what it looks like today, and where the most frequent misunderstandings lie.

## TEXT Level 1: Basics
Think of a restaurant. The kitchen has the ingredients and recipes: the model. The plate, beautifully arranged, is the view. The waiter takes the order, passes it to the kitchen and brings the right plate: the controller.

The waiter does not cook. The kitchen does not know at which table the guest is sitting. And the same dish can be served on a plate or in a box to take away.

## TABLE Key terms
| Part | Task | In Spring |
| Model | Data and rules | Services, entities |
| View | Presentation | Thymeleaf page or JSON |
| Controller | Accepts input, chooses | @Controller |
| DispatcherServlet | Distributes requests | Front controller |
| View model | Data prepared for the view | Response record |
| MVVM | View is bound to a view model | Angular component |

## CODE First example
The three parts without a framework. The same model has two views, and neither knows about the rules.
```java
public class Main {
    record Show(String film, int free) {}

    static class Program {                                          // model
        private final List<Show> shows = List.of(new Show("Up", 12), new Show("Heat", 0));
        List<Show> available() { return shows.stream().filter(s -> s.free() > 0).toList(); }
    }

    interface View { String render(List<Show> shows); }             // view

    static final View TEXT = shows -> shows.stream()
            .map(s -> s.film() + " (" + s.free() + " free)").collect(Collectors.joining(", "));
    static final View CSV = shows -> shows.stream()
            .map(s -> s.film() + ";" + s.free()).collect(Collectors.joining("\n"));

    static String handle(String path, Program program) {            // controller
        View view = path.endsWith(".csv") ? CSV : TEXT;
        return view.render(program.available());
    }

    public static void main(String[] args) {
        System.out.println(handle("/shows", new Program()));        // Up (12 free)
        System.out.println(handle("/shows.csv", new Program()));    // Up;12
    }
}
```

## STEPS Level 2: Working knowledge
What the controller does in Spring:
1. Accept the request and have it checked with @Valid.
2. Call one method of a service.
3. Choose the answer: status, header, body or name of the view.
Nothing more. Five to ten lines per method are normal.

What does not belong in it:
4. Business rules, transactions, queries, loops over entities.
5. try and catch for every error. This is done by @RestControllerAdvice.

With pages from the server:
6. @Controller returns the name of a template, the data is in the Model.
7. After a form with POST, redirect. Otherwise, reloading sends it again.
8. The template displays and does not calculate.

With REST:
9. The view is the JSON of a response record.
10. In the browser, Angular has a separation of its own: template, component, service.

## DIAGRAM A request in Spring MVC
Browser -> DispatcherServlet : GET /shows
DispatcherServlet -> ShowController : finds method
ShowController -> ShowService : model
ShowController -> View or JSON : result
View or JSON -> Browser : answer

## TEXT Level 3: Advanced
The word model causes confusion. In MVC, it means the whole business logic, not only the data. In Spring, Model is a map with values for the template. Whoever reads "the model is the entity" quickly ends up with fat controllers, as the logic has no other place.

In the original form, the view observed the model and updated itself. On the web, this does not work, since each answer is finished after sending. So web frameworks use a variant in which the controller passes the data to the view.

Relatives: with MVP, the presenter does all the work, and the view is as simple as possible, which helps with testing. With MVVM, the view is bound to the state of a view model. Angular with signals is close to this: the template reads the state, and events change it.

MVC is not a layered architecture. It describes only the outermost layer. Behind the controller come service and repository, and this division is a decision of its own.

A web controller must not be the only entrance. If the same rule is needed by a job and a message listener, it is only in the right place in the service.

For fragments of pages from the server, there is a middle way with htmx: the controller returns a piece of HTML instead of a whole page.

## CODE Production example
Thin controller with everything that belongs in it, and nothing else. Errors are translated in one place for all controllers.
```java
import java.net.URI;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

record BookingRequest(String show, int seats) {}
record BookingResponse(long id, String show, int seats) {}

class SoldOutException extends RuntimeException {
    SoldOutException(String show) { super("Not enough seats for " + show); }
}

interface BookingService {
    BookingResponse book(BookingRequest request);
}

@RestController
@RequestMapping("/api/bookings")
class BookingController {
    private final BookingService bookings;

    BookingController(BookingService bookings) { this.bookings = bookings; }

    @PostMapping
    ResponseEntity<BookingResponse> book(@RequestBody BookingRequest request) {
        BookingResponse booking = bookings.book(request);
        return ResponseEntity.created(URI.create("/api/bookings/" + booking.id())).body(booking);
    }
}

@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(SoldOutException.class)
    ProblemDetail soldOut(SoldOutException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Content, forms, search engines | Pages from the server | Simple, quickly visible |
| Much interaction | REST with Angular | State in the browser |
| Several clients | REST | One interface for all |
| A little dynamics | Server pages with htmx | No second application |
| Rule needed in several entrances | Service | Not in the controller |

## TEXT Level 4: Architect
Two applications, front end and API, mean two deployments, two builds and a contract between them. This is worthwhile with much interaction or several clients. For an internal administration with forms, pages from the server are often finished in half the time.

Rules occur twice as soon as there is a front end: checks in the browser are convenience, checks on the server are obligatory. Have rules such as limits delivered by the API instead of writing them down twice.

Divide packages by subject and not by technical layer. A package booking with controller, service and repository can be understood and later separated. A package controllers with 70 classes cannot.

## TEXT A design decision
The cash desk needs a new interface: large buttons, a scanner, works for a short time without a network. Option one: pages from the server. Option two: Angular application with the existing API. Option three: desktop program.

Without a network, pages from the server are out. A desktop program would have to be installed at 30 tills. The team chooses option two with a service worker. The API needs only one new endpoint.

## LIST Common mistakes
- Rules in the controller. Missing in the job. Service.
- Calculating in the template. Not testable. Prepare it beforehand.
- POST without a redirect. Form sent twice. Redirect after POST.
- Only checking in the browser. Can be bypassed. Check on the server.
- try/catch in each method. Different error formats. Advice.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Tasks of the three parts? | Rules, presentation, input |
| Working | What belongs in a controller? | Accept, call, answer |
| Advanced | MVC and MVVM? | Binding, Angular |
| Architect | Server pages or SPA? | Interaction, clients, effort |

## LIST Remember
- The controller directs and does not calculate.
- The model is more than data.
- One model, several views.
- Rules on the server.
- MVC is only the outermost layer.

# Questions

## CODING MEDIUM
This controller method is too fat. Divide it, and show what is left in the controller.
```java
@PostMapping("/refunds/{id}")
String refund(@PathVariable long id) {
    Ticket t = tickets.findById(id).orElse(null);
    if (t == null) return "not found";
    if (t.getStart().minusHours(1).isBefore(LocalDateTime.now())) return "too late";
    t.setStatus("REFUNDED");
    tickets.save(t);
    mailer.send(t.getEmail(), "Refunded");
    return "ok";
}
```
ANSWER: The deadline and the change of status go to the ticket, the process to a service with a transaction, and the time comes from a `Clock`. The controller only calls the service. Not found and too late become exceptions, from which an advice makes 404 and 409.
WHY: The original answers every error with status 200, so a client must compare texts. The mail should only be sent after the commit, which an event does here. The rule can now be tested without a web server and used by the cash desk too.
EXAMPLE:
```java
class TooLateException extends RuntimeException {}

class Ticket {
    final long id;
    final LocalDateTime start;
    String status = "PAID";

    Ticket(long id, LocalDateTime start) { this.id = id; this.start = start; }

    void refund(LocalDateTime now) {
        if (now.isAfter(start.minusHours(1))) throw new TooLateException();
        status = "REFUNDED";
    }
}

interface Tickets { Optional<Ticket> findById(long id); }
record TicketRefunded(long ticketId) {}

class RefundService {                                   // @Service, method @Transactional
    private final Tickets tickets;
    private final Consumer<Object> events;              // ApplicationEventPublisher
    private final Clock clock;

    RefundService(Tickets tickets, Consumer<Object> events, Clock clock) {
        this.tickets = tickets;
        this.events = events;
        this.clock = clock;
    }

    void refund(long id) {
        Ticket ticket = tickets.findById(id).orElseThrow(() -> new NoSuchElementException("ticket " + id));
        ticket.refund(LocalDateTime.now(clock));
        events.accept(new TicketRefunded(id));          // mail after the commit
    }
}
// Controller: @PostMapping("/refunds/{id}") void refund(@PathVariable long id) { refunds.refund(id); }
```

## MULTIPLE_CHOICE MEDIUM
After sending an order form in a server-rendered application, users press "reload", and the order is created a second time. What is the usual solution in MVC?
OPTIONS:
( ) Send the form with GET instead of POST
( ) Hide the button after clicking with JavaScript
( ) Return the confirmation page directly from the POST method with status 201
(*) Answer the POST with a redirect to a confirmation page that is loaded with GET
ANSWER: After the redirect, the last request of the browser is a GET. Reloading only repeats that one. In Spring: `return "redirect:/orders/" + id;`.
WHY: The pattern is called Post/Redirect/Get. It does not help against a double click before the answer; for that, a unique number in the form is needed that the server only accepts once.

## THEORY HARD
How does the original MVC differ from Spring MVC, and where do you find the three parts in an application with a Spring REST API and Angular?
ANSWER: In the original, the view observed the model and updated itself with each change. In Spring MVC, the controller gives the data to the view once, and the answer is then finished. In an application with a REST API, there are two separations: on the server, the services are the model, the controller accepts requests, and the JSON is the view. In the browser, the template is the view and the component holds the state for it, which corresponds more to MVVM; the services there fetch the data.
WHY: There, the old idea returns: with signals, the template "observes" the state and updates itself. In interviews, it is worthwhile to say where one draws the line instead of only listing the three letters.
