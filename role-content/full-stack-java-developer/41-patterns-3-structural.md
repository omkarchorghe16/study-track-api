# Topic: Design Patterns and Principles

# Subtopic: Structural patterns

# Lesson

## TEXT Big picture
Programs are put together from parts that were not made for each other: a library from another company, an old system, a class to which something has to be added without changing it. Structural patterns describe how to connect such parts. Most of them have the same simple core: one object holds another and stands in front of it. What it does there makes the difference. It translates, it adds, it controls, or it simplifies. In interviews, exactly this distinction is asked about. In daily work, you meet these patterns in every Spring application, often without noticing, as each transaction runs through a proxy.

## TEXT Level 1: Basics
Think of a travel plug, a coat, a doorman and a hotel reception. The travel plug makes something fit that does not fit: adapter. The coat adds warmth, and you remain the same person: decorator. The doorman stands before the door and decides who gets in: proxy. The reception spares you from telephoning the kitchen, the cleaning staff and the garage: facade.

All four stand between you and something else. The purpose is a different one each time.

## TABLE Key terms
| Pattern | Purpose | Interface |
| Adapter | Make it fit | Becomes a different one |
| Decorator | Add something | Stays the same |
| Proxy | Control the access | Stays the same |
| Facade | Simplify | New and smaller |
| Composite | Treat part and whole alike | The same for both |
| Bridge | Vary two things separately | Two hierarchies |

## CODE First example
Composite, the one that has no lesson of its own: a single ticket and a package of tickets answer the same question.
```java
public class Main {
    interface Item { int cents(); }

    record Ticket(String film, int cents) implements Item {}

    record Bundle(List<Item> items, int discountPercent) implements Item {
        public int cents() {
            int sum = items.stream().mapToInt(Item::cents).sum();
            return sum * (100 - discountPercent) / 100;
        }
    }

    public static void main(String[] args) {
        Item family = new Bundle(List.of(new Ticket("Up", 1_200), new Ticket("Up", 800)), 10);
        Item weekend = new Bundle(List.of(family, new Ticket("Heat", 1_200)), 0);
        System.out.println(family.cents() + " " + weekend.cents());      // 1800 3000
    }
}
```

## STEPS Level 2: Working knowledge
Questions that lead to the right pattern:
1. Does the interface have to become a different one? Adapter.
2. Does it stay the same, and is something added that you want to combine freely? Decorator.
3. Does it stay the same, and should access be delayed, checked or avoided? Proxy.
4. Are there many classes, and the caller only needs a few operations? Facade.
5. Are there parts that themselves consist of parts? Composite.
6. Are there two independent directions of change, such as kind of message and channel? Bridge: one holds the other instead of a class for each combination.

What they have in common:
7. Composition instead of inheritance: the object is held in a field and passed in the constructor.
8. The caller depends on an interface.
9. Do not add more layers than somebody can follow in the debugger.

## DIAGRAM One object in front of another
Caller -> Object in front : calls
Object in front -> Adapter : translates
Object in front -> Decorator : adds
Object in front -> Proxy : controls
Object in front -> Facade : simplifies

## TEXT Level 3: Advanced
The same class can be seen in several ways. A cache in front of a repository is called a proxy if one emphasises that access is avoided, and a decorator if one emphasises that a function is added. A useful distinction: with a decorator, the caller puts the layers together deliberately. A proxy is usually put there by somebody else, and the caller knows nothing of it.

The order of the layers matters. A cache around a retry is different from a retry around a cache. Metrics outside measure what the user experiences, inside what the source needs.

Every layer in front has a problem with identity: the wrapped object calls its own methods past the layer. In Spring, therefore, an internal call with @Transactional has no effect.

Bridge prevents a multiplication of classes. Three kinds of messages on four channels would be twelve subclasses, or three plus four classes if the message holds its channel.

The flyweight shares equal immutable parts among many objects to save memory. Integer.valueOf and the string pool do this. You rarely need it yourself.

## CODE Production example
Three patterns together: the library of the supplier becomes a small interface of our own (adapter), and a decorator adds a retry. The shop knows only SeatPlans.
```java
interface SeatPlans { List<String> freeSeats(String showId); }

/** Foreign library, cannot be changed. */
class LegacyHallClient {
    String query(String command) {
        return "OK;A1;A2;B7";
    }
}

/** Adapter: translates form, terms and errors. */
class LegacySeatPlans implements SeatPlans {
    private final LegacyHallClient client;

    LegacySeatPlans(LegacyHallClient client) { this.client = client; }

    @Override public List<String> freeSeats(String showId) {
        String[] parts = client.query("FREE " + showId).split(";");
        if (!parts[0].equals("OK")) throw new IllegalStateException("hall system: " + parts[0]);
        return List.of(parts).subList(1, parts.length);
    }
}

/** Decorator: the same interface, one more property. */
class RetryingSeatPlans implements SeatPlans {
    private final SeatPlans inner;
    private final int attempts;

    RetryingSeatPlans(SeatPlans inner, int attempts) {
        if (attempts < 1) throw new IllegalArgumentException("attempts " + attempts);
        this.inner = inner;
        this.attempts = attempts;
    }

    @Override public List<String> freeSeats(String showId) {
        for (int attempt = 1; ; attempt++) {
            try {
                return inner.freeSeats(showId);
            } catch (IllegalStateException e) {
                if (attempt == attempts) throw e;
            }
        }
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| How do I include a foreign library? | Adapter |
| How do I add logging without changing the class? | Decorator |
| How does @Transactional work? | Proxy |
| How do I hide ten classes behind one? | Facade |

## TEXT Level 4: Architect
At the level of systems, the same forms return. An anti-corruption layer is an adapter for a whole foreign model. An API gateway is a facade and a proxy at the same time. A sidecar in a service mesh is a proxy that adds encryption and retries.

There the same questions apply: which layer is responsible for what? If the gateway, the service mesh and the library all repeat failed calls three times, one error becomes 27 requests. Decide on one place for each concern.

Translate foreign models at the border. If the terms of a supplier appear in your domain classes, changing the supplier becomes a project.

## TEXT A design decision
Calls to the distributor's system need logging, metrics, a time limit and retries. Option one: write everything into the client class. Option two: a decorator for each. Option three: annotations of a library such as Resilience4j.

Four decorators of your own would have to be tested and maintained. The team chooses option three for time limit and retry, and an adapter for the foreign interface, so that the library appears in only one class.

## LIST Common mistakes
- Foreign classes used everywhere. Changing the supplier is a project. Adapter.
- Inheritance to add something. Class per combination. Decorator.
- Too many layers. Nobody finds the error. Combine or leave out.
- Order of the layers not considered. Cache stores errors. Decide on it.
- Calling the names by form. Confusion. Name the purpose.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Adapter or facade? | Make fit, simplify |
| Working | Decorator or proxy? | Add, control the access |
| Advanced | What is bridge for? | Two directions, composition |
| Architect | Where do you find them in systems? | Gateway, sidecar, anti-corruption layer |

## LIST Remember
- One object in front of another.
- The purpose decides on the name.
- Composition instead of inheritance.
- The order of layers matters.
- Translate foreign things at the border.

# Subtopic: Structural patterns › Adapter

# Lesson

## TEXT Big picture
Your code expects one form, the library offers another. You cannot change the library, and you do not want to bend your code to it. An adapter stands in between and translates: names, types, units, errors. This is the pattern you will write most often, since every application is connected with foreign systems. A good adapter does more than pass on calls. It keeps the peculiarities of the other side away from your code completely, so that you can change the supplier without searching the whole program. This lesson shows what belongs in it, what does not, and how to test it.

## TEXT Level 1: Basics
Think of an interpreter in a conversation. You speak English, the other person Japanese. The interpreter says the same in the other language and adds nothing of their own.

A good one also translates customs: "that will be difficult" means no. A bad one translates word by word, and you leave the meeting with a wrong idea. With software, the customs are error codes, null values and units.

## TABLE Key terms
| Term | Meaning | Example |
| Target | Interface that your code expects | PaymentGateway |
| Adaptee | Foreign class | Client of the bank |
| Adapter | Translates between the two | BankPaymentGateway |
| Object adapter | Holds the foreign object | The usual way |
| Class adapter | Inherits from the foreign class | Rarely sensible |
| Anti-corruption layer | Adapter for a whole model | Package at the border |

## CODE First example
The foreign class counts in euros as a double and returns codes. The adapter makes cents and exceptions from this.
```java
public class Main {
    interface PaymentGateway { String charge(int cents); }

    static class BankClient {                                   // foreign, unchangeable
        int lastCode;
        String pay(double euros) {
            lastCode = euros > 100 ? 51 : 0;
            return lastCode == 0 ? "TX-" + euros : null;
        }
    }

    record BankGateway(BankClient bank) implements PaymentGateway {
        public String charge(int cents) {
            String id = bank.pay(cents / 100.0);
            if (id == null) throw new IllegalStateException("payment refused, code " + bank.lastCode);
            return id;
        }
    }

    public static void main(String[] args) {
        PaymentGateway gateway = new BankGateway(new BankClient());
        System.out.println(gateway.charge(1_250));                 // TX-12.5
        try {
            gateway.charge(20_000);
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());                    // payment refused, code 51
        }
    }
}
```

## STEPS Level 2: Working knowledge
How to write an adapter:
1. First write the interface that your code would like to have, in your own terms. Do not look at the library while doing so.
2. The adapter implements it and receives the foreign object in the constructor.
3. Translate everything: names, types, units, time zones, null, error codes and exceptions.
4. No foreign type appears in the signature, not even in exceptions.
5. No business rules. Whether a refusal may be repeated is decided by somebody else.

Testing:
6. The business logic: with a simple substitute for the interface.
7. The adapter itself: against the real library with a simulated server, such as WireMock, or against the test system of the supplier.

You know adapters from the JDK: InputStreamReader makes characters from bytes, Arrays.asList a list from an array.

## DIAGRAM The adapter at the border
Checkout -> PaymentGateway : our terms
BankGateway -> PaymentGateway : implements
BankGateway -> BankClient : translates to
BankClient -> Bank : over the network

## TEXT Level 3: Advanced
If the interface is modelled on the first supplier, the second does not fit. A sign of this is parameters that only one of them needs. So design it from the point of view of the user, and compare it with a second supplier on paper.

Sometimes the models differ too much: one supplier answers at once, the other sends the result later by webhook. Then the interface must allow for both, for example with a state "pending". An adapter that waits for minutes until the webhook arrives hides a difference that has to be visible.

Errors need the most care. Three kinds are important for the caller: refused (do not repeat), temporarily not available (may be repeated), and unknown (perhaps carried out). The third is often forgotten. After a timeout with a payment, one must ask before trying again.

Class adapters inherit from the foreign class and implement the target. They expose all foreign methods and do not work with final classes. Object adapters are nearly always better.

A method reference is the smallest adapter: client::send fits every functional interface with the same signature.

## CODE Production example
Adapter for a film database that changes field names, types and errors. Everything foreign ends here.
```java
record Film(String id, String title, Duration length, OptionalInt minimumAge) {}

interface FilmCatalog { Optional<Film> find(String id); }

class CatalogUnavailableException extends RuntimeException {
    CatalogUnavailableException(String message, Throwable cause) { super(message, cause); }
}

/** Foreign model, as the supplier delivers it. */
record MovieDto(String imdb_ref, String name, Integer runtime_min, String rating) {}

interface MovieApi { MovieDto getMovie(String ref) throws IOException; }

class MovieApiCatalog implements FilmCatalog {
    private static final Map<String, Integer> AGE_BY_RATING =
            Map.of("G", 0, "PG", 6, "PG-13", 12, "R", 16);
    private final MovieApi api;

    MovieApiCatalog(MovieApi api) { this.api = api; }

    @Override public Optional<Film> find(String id) {
        MovieDto dto;
        try {
            dto = api.getMovie("tt" + id);
        } catch (FileNotFoundException e) {              // their way of saying 404
            return Optional.empty();
        } catch (IOException e) {
            throw new CatalogUnavailableException("film " + id, e);
        }
        return Optional.of(new Film(id, dto.name().strip(),
                Duration.ofMinutes(dto.runtime_min() == null ? 0 : dto.runtime_min()),
                minimumAge(dto.rating())));
    }

    private static OptionalInt minimumAge(String rating) {
        Integer age = rating == null ? null : AGE_BY_RATING.get(rating);
        return age == null ? OptionalInt.empty() : OptionalInt.of(age);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Foreign interface, own code | Adapter | Translates at the border |
| Both sides are yours | Change one | Adapter would be a detour |
| Same signature | Method reference | No class needed |
| Many foreign classes | Facade plus adapter | Simplify and translate |
| Stable standard, such as JDBC | Use directly | Is itself the abstraction |

## TEXT Level 4: Architect
How much separation pays off? With a payment provider or a supplier of data, nearly always, since they change and their terms are peculiar. With Spring, JPA or the JDK, hardly ever: a layer of your own around everything costs more than a change that will not come.

Watch for foreign terms that seep in: identifiers, status codes, field names in your database. The adapter is of no use if imdb_ref is a column in ten tables.

Contract tests against the real system, run every night, notice when the supplier changes something. The adapter is the right place for this, since only it needs to be corrected.

## TEXT A design decision
The cinema uses SDK classes of the ticket printer in 40 places, and now a second model is coming. Option one: an if in all 40 places. Option two: an interface TicketPrinter with two adapters. Option three: only buy the old model.

The team chooses option two and first builds the adapter for the old model. The 40 places are converted within a week, without any change in behaviour. Only then does the new one follow.

## LIST Common mistakes
- Foreign types in the interface. Dependency remains. Own types.
- Passing on foreign exceptions. Caller must know the library. Translate.
- Interface modelled on the first supplier. The second does not fit. User's view.
- Business rules in the adapter. Lost when changing. Keep it thin.
- Rounding when translating amounts. Cents are missing. BigDecimal or whole cents.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does an adapter do? | Translates an interface |
| Working | Object or class adapter? | Composition, final, hidden methods |
| Advanced | How do you deal with errors? | Refused, unavailable, unknown |
| Architect | When is it not worthwhile? | Stable standard, cost |

## LIST Remember
- First the interface you wish for.
- Translate errors and units too.
- Nothing foreign gets through.
- No business rules.
- One adapter per supplier.

# Questions

## THEORY MEDIUM
Name three adapters from the JDK and explain for one of them what is translated.
ANSWER: `InputStreamReader` adapts an `InputStream` to a `Reader`: bytes become characters, and the character set determines how. `Arrays.asList` lets an array appear as a `List`. `Collections.enumeration` makes the old `Enumeration` from a collection. In each case, the content remains the same, but the interface is a different one.
WHY: `BufferedReader`, by contrast, is a decorator: it takes a `Reader`, is itself a `Reader`, and adds a buffer. The comparison of the two classes shows the difference well.

## THEORY HARD
A payment through an adapter ends with a timeout. Why is "failed" the wrong translation, and how should the interface look?
ANSWER: The timeout says only that no answer came. The payment may have been carried out. If the caller treats it as a failure and tries again, the customer pays twice. The interface therefore needs a third result, such as `UNKNOWN` or an exception of its own. The adapter passes on an idempotency key, so that a repetition does no harm, or offers a query for the status.
WHY: The adapter has to translate the meaning and not only the form. Which consequence is drawn (ask, repeat, inform the customer) is a business decision and does not belong in it.

## MULTIPLE_CHOICE MEDIUM
Which signature is best for an interface that hides the payment provider "PayFast"?
OPTIONS:
( ) `PayFastResponse charge(PayFastRequest request) throws PayFastException`
( ) `Map<String, Object> execute(String command, Map<String, Object> parameters)`
( ) `boolean charge(double amount)`
(*) `PaymentResult charge(Money amount, IdempotencyKey key)`
ANSWER: It uses terms of the business, contains no foreign type, and the result can express more than yes and no.
WHY: The first only passes on the dependency. The second fits everything and says nothing, so errors only show at runtime. With `boolean`, one cannot distinguish "refused" from "unknown", and `double` is unsuitable for amounts.

## CODE_OUTPUT MEDIUM
What is printed?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        String[] films = {"Up", "Heat", "Alien"};
        List<String> view = Arrays.asList(films);
        Collections.sort(view);
        System.out.println(films[0] + " " + view.size());
        try {
            view.add("Brazil");
        } catch (UnsupportedOperationException e) {
            films[2] = "Zodiac";
            System.out.println(view);
        }
    }
}
```
ANSWER: `Alien 3` and `[Alien, Heat, Zodiac]`. `Arrays.asList` is an adapter: the list has no memory of its own but shows the array. Sorting the list sorts the array, and a change in the array is visible in the list. Adding is not possible, as an array has a fixed length.
WHY: An adapter cannot offer what the object behind it cannot do. `List.of(films)`, on the other hand, makes a copy that cannot be changed.

## CODING MEDIUM
Your code uses this interface. The old library only offers `LegacyLog` with numeric levels and a single method. Write the adapter.
```java
interface AuditLog {
    void info(String user, String action);
    void failure(String user, String action, Exception cause);
}
class LegacyLog {
    void write(int level, String line) { System.out.println(level + "|" + line); }
}
```
ANSWER: The adapter holds the old object, translates the two methods to levels 1 and 3, and puts the line together. Line breaks from user input are removed, since the old format is line by line.
WHY: Without this step, somebody could forge entries with a line break in the name (log injection). Such peculiarities of the foreign format are precisely the task of the adapter; the caller need not know anything about them.
EXAMPLE:
```java
interface AuditLog {
    void info(String user, String action);
    void failure(String user, String action, Exception cause);
}

class LegacyLog {
    void write(int level, String line) { System.out.println(level + "|" + line); }
}

class LegacyAuditLog implements AuditLog {
    private static final int INFO = 1;
    private static final int ERROR = 3;
    private final LegacyLog log;

    LegacyAuditLog(LegacyLog log) { this.log = log; }

    @Override public void info(String user, String action) {
        log.write(INFO, clean(user) + "|" + clean(action));
    }

    @Override public void failure(String user, String action, Exception cause) {
        log.write(ERROR, clean(user) + "|" + clean(action) + "|" + clean(String.valueOf(cause)));
    }

    private static String clean(String text) {
        return text.replaceAll("[\\r\\n|]", " ");
    }
}
```

# Subtopic: Structural patterns › Decorator

# Lesson

## TEXT Big picture
You want to measure how long a call takes, store its result and write a log, but only in some places. If you write it into the class, it grows with each wish. If you create subclasses, you soon need MeasuredCachedLoggedCatalog. A decorator wraps an object, offers the same interface and adds exactly one thing. Several can be put on top of each other like layers. The JDK is built like this for input and output, and the middleware of web servers follows the same idea. This lesson shows how to write one, why the order of the layers matters, and when an annotation is the better way.

## TEXT Level 1: Basics
Think of a coffee. With milk it is still a coffee, with milk and sugar as well. Each addition changes the price and the taste a little, and you can combine them as you like.

Nobody would invent a separate kind of coffee for each combination. You begin with the basic one and add something, one after the other.

## TABLE Key terms
| Term | Meaning | Example |
| Component | Common interface | FilmCatalog |
| Core | Does the actual work | DatabaseCatalog |
| Decorator | Holds a component, adds something | CachingCatalog |
| Chain | Several on top of each other | Metrics, cache, core |
| Delegate | Pass the call on | inner.find(id) |

## CODE First example
Two decorators in a different order. The surcharge and the discount do not give the same.
```java
public class Main {
    interface Price { int cents(); }

    record Base(int cents) implements Price {}

    record Surcharge(Price inner, int amount) implements Price {
        public int cents() { return inner.cents() + amount; }
    }

    record Discount(Price inner, int percent) implements Price {
        public int cents() { return inner.cents() * (100 - percent) / 100; }
    }

    public static void main(String[] args) {
        Price base = new Base(1_000);
        System.out.println(new Discount(new Surcharge(base, 300), 10).cents());   // 1170
        System.out.println(new Surcharge(new Discount(base, 10), 300).cents());   // 1200
    }
}
```

## STEPS Level 2: Working knowledge
How to write one:
1. The class implements the interface and has a field of the same type.
2. The constructor receives the inner object.
3. Each method delegates and adds something before, after or instead.
4. One decorator, one task.

Put it together in one place:
5. new Metrics(new Caching(new Database())). In Spring, a @Bean method.
6. From outside to inside: what should be seen by the outer layer? Metrics outside also measures hits of the cache.

Conditions:
7. The interface should be small. With twenty methods, you write twenty times only the delegation.
8. The caller knows only the interface. instanceof on the core no longer works.

In the JDK: BufferedReader, GZIPOutputStream, Collections.unmodifiableList and synchronizedMap.

## DIAGRAM Layers around the core
Caller -> Metrics : find
Metrics -> Cache : measures
Cache -> Retry : only if missing
Retry -> Database catalog : up to 3 times

## TEXT Level 3: Advanced
For functions, a decorator is a function that takes a function and returns one. UnaryOperator<Handler> is the general form, and a list of these is a chain. Servlet filters and the handlers of HTTP clients work like this.

Compared with inheritance: subclasses fix the combination at compile time and depend on the details of the superclass. If addAll of the superclass calls add internally, a subclass that counts both counts double. A decorator does not have this problem, as the inner object calls itself and not the layer.

But this is also a weakness: internal calls do not pass through the decorator. And the wrapped object is a different one: equals and == do not agree.

Decorators must keep the promises of the interface. A cache that returns a changeable list which a caller then changes breaks the promise of the core. A retry around an operation that is not idempotent, such as paying, does the damage twice.

In Spring, several beans have the same type as soon as there is a decorator. @Primary on the outermost and @Qualifier for the inner one, or put it together in one @Bean method and publish only the result. The second is clearer.

## CODE Production example
Two decorators for the film catalogue, put together in one method. Each can be tested on its own with a lambda as the core.
```java
record Film(String id, String title) {}

@FunctionalInterface
interface FilmCatalog { Optional<Film> find(String id); }

/** Remembers films that were found, with a limit. "Not found" is deliberately not stored. */
class CachingCatalog implements FilmCatalog {
    private final FilmCatalog inner;
    private final Map<String, Film> cache;

    CachingCatalog(FilmCatalog inner, int maxEntries) {
        this.inner = inner;
        this.cache = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<String, Film> eldest) {
                return size() > maxEntries;
            }
        });
    }

    @Override public Optional<Film> find(String id) {
        Film known = cache.get(id);
        if (known != null) return Optional.of(known);
        Optional<Film> found = inner.find(id);
        found.ifPresent(film -> cache.put(id, film));
        return found;
    }
}

/** Measures each call, including those that fail. */
class TimedCatalog implements FilmCatalog {
    private final FilmCatalog inner;
    private final LongConsumer nanos;

    TimedCatalog(FilmCatalog inner, LongConsumer nanos) {
        this.inner = inner;
        this.nanos = nanos;
    }

    @Override public Optional<Film> find(String id) {
        long start = System.nanoTime();
        try {
            return inner.find(id);
        } finally {
            nanos.accept(System.nanoTime() - start);
        }
    }
}

class CatalogConfiguration {
    static FilmCatalog catalog(FilmCatalog database, LongConsumer timer) {
        return new TimedCatalog(new CachingCatalog(database, 1_000), timer);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Add to one interface, free to combine | Decorator | Visible, testable |
| The same for many classes | Annotation and AOP | Written once |
| Different interface wanted | Adapter | Translates |
| Behaviour completely exchanged | Strategy | Not added but replaced |
| One place only | Write it directly | No layer needed |

## TEXT Level 4: Architect
Decorators keep technical concerns away from the business logic: the catalogue knows nothing about caching. The price is that the behaviour now arises from the composition. Somebody who reads DatabaseCatalog does not see that there is a cache in front. So the composition belongs in one well-findable place.

If the same concern affects dozens of interfaces, write no decorators but use the means of the framework. If it affects two, the decorator is more understandable than an annotation with an expression.

Decide on the order deliberately, and write down why. It is part of the behaviour and deserves a test.

## TEXT A design decision
Three of 40 repositories need a cache. Option one: @Cacheable on their methods. Option two: a decorator for each. Option three: a cache in the generic base class.

The annotation is one line, but it does not work for internal calls, and the key is given as a text expression. The rules here are simple. The team chooses option one and adds a test that checks that the second call does not reach the database.

## LIST Common mistakes
- Large interface. Pages of delegation. Smaller interface.
- Two tasks in one decorator. Cannot be combined. Divide it.
- Retry around paying. Paid twice. Only for idempotent operations.
- Cache outside metrics. Hits are not measured. Decide on the order.
- Two beans of the same type in Spring. Start fails or wrong one. One @Bean method.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does it do? | Same interface, adds something |
| Working | Why not a subclass? | Combinations, runtime |
| Advanced | Does the order matter? | Example with cache and retry |
| Architect | Decorator or AOP? | Number of places, visibility |

## LIST Remember
- Same type outside and inside.
- One task per layer.
- Put it together in one place.
- The order is behaviour.
- Small interfaces make it pleasant.

# Questions

## THEORY HARD
A class inherits from `HashSet` and overrides `add` and `addAll` in order to count the elements added. After `addAll(List.of("a", "b", "c"))`, the counter shows 6. Why, and how does a decorator solve this?
ANSWER: `addAll` of the superclass calls `add` internally for each element, and this is the overridden method. So each element is counted once in `addAll` and once in `add`. A decorator implements `Set`, holds a `HashSet` and passes the calls on. When the inner set calls its own `add`, it does not come through the decorator, so it counts 3.
WHY: The subclass depends on a detail that is not documented and may change in the next version. This is the best-known example for "composition instead of inheritance".

## MULTIPLE_CHOICE HARD
A service has a cache and a retry (3 attempts). An exception from the source should not be stored, and hits should not cause any attempts. Which composition is right?
OPTIONS:
(*) `new Cache(new Retry(source))`
( ) `new Retry(new Cache(source))` is the only right one
( ) Both do exactly the same
( ) Neither, both must be in one class
ANSWER: The cache is on the outside: a hit returns immediately. If it is missing, the retry tries the source up to three times. If it fails for good, the exception passes the cache without being stored.
WHY: With the retry outside, the result would often be the same, but every attempt would go through the cache again, and metrics of misses would be wrong: one failing request counts as three. If the cache stored errors too, all repeats would even get the stored error.

## CODE_OUTPUT MEDIUM
What is printed?
```java
import java.util.function.*;

public class Main {
    static UnaryOperator<Function<String, String>> tag(String name) {
        return inner -> input -> {
            System.out.print("<" + name + ">");
            String result = inner.apply(input);
            System.out.print("</" + name + ">");
            return result + name.charAt(0);
        };
    }

    public static void main(String[] args) {
        Function<String, String> core = s -> { System.out.print(s); return s; };
        Function<String, String> all = tag("auth").apply(tag("log").apply(core));
        System.out.println(" " + all.apply("hi"));
    }
}
```
ANSWER: `<auth><log>hi</log></auth> hila`. The outer layer begins first and ends last. The result passes from the inside outwards: first "l" is appended, then "a".
WHY: Servlet filters, Spring interceptors and the middleware of web servers run like this. Whatever stands before the call sees the request, whatever stands after it the answer.

## CODING MEDIUM
Write a decorator for `Iterator<T>` that delivers only elements that fulfil a condition. It must not read more elements in advance than necessary.
ANSWER: The next suitable element is looked for in `hasNext` and remembered. `next` gives it out. The flag is needed since `null` could be a valid element.
WHY: Several calls of `hasNext` in succession must not skip anything. This also works with endless iterators, provided that a suitable element comes at some point. Streams do the same with `filter`, only the other way round: there, the source pushes the elements through the layers.
EXAMPLE:
```java
class FilteringIterator<T> implements Iterator<T> {
    private final Iterator<? extends T> inner;
    private final Predicate<? super T> condition;
    private T next;
    private boolean ready;

    FilteringIterator(Iterator<? extends T> inner, Predicate<? super T> condition) {
        this.inner = inner;
        this.condition = condition;
    }

    @Override public boolean hasNext() {
        while (!ready && inner.hasNext()) {
            T candidate = inner.next();
            if (condition.test(candidate)) {
                next = candidate;
                ready = true;
            }
        }
        return ready;
    }

    @Override public T next() {
        if (!hasNext()) throw new NoSuchElementException();
        ready = false;
        T result = next;
        next = null;
        return result;
    }
}
```

## CODING HARD
Write an `OutputStream` as a decorator that passes on everything and counts the bytes written. Which method of `FilterOutputStream` do you have to look out for?
ANSWER: `FilterOutputStream` passes on `write(byte[], int, int)` byte by byte with `write(int)`. If you only override `write(int)`, the count is right, but writing becomes very slow. So override both and pass the block directly to the inner stream.
WHY: If you call `super.write(b, off, len)` and additionally count in both methods, everything counts double, the same trap as with inheriting from `HashSet`. `write(byte[])` calls the version with three parameters and needs nothing.
EXAMPLE:
```java
class CountingOutputStream extends FilterOutputStream {
    private long count;

    CountingOutputStream(OutputStream inner) { super(inner); }

    long count() { return count; }

    @Override public void write(int b) throws IOException {
        out.write(b);
        count++;
    }

    @Override public void write(byte[] bytes, int offset, int length) throws IOException {
        out.write(bytes, offset, length);            // not super.write: one call per byte
        count += length;
    }
}
```

## SCENARIO MEDIUM
In a Spring application, a `CachingCatalog` is to be put in front of the `DatabaseCatalog`. Both are annotated with `@Component` and implement `FilmCatalog`. The start fails with "required a single bean, but 2 were found". What are the possibilities, and which one do you choose?
ANSWER: The container finds two beans of the type and does not know which is meant.
- `@Primary` on the `CachingCatalog`, and for its own constructor `@Qualifier("databaseCatalog")`. Works, but the connection is spread over two classes.
- A `@Bean` method that creates both and returns only the outer one: `return new CachingCatalog(new DatabaseCatalog(jdbc), 1000)`. The classes then have no annotations. I choose this, as the composition stands in one place, and nobody can accidentally get the inner one.
- `@Cacheable` on the `DatabaseCatalog`, if the simple cache is sufficient.
- Disadvantage of the `@Bean` method: the inner object is not a bean, so annotations such as `@Transactional` have no effect on it. If they are needed, it must be a bean too, then with a qualifier.
- A test with the context checks that the cache is really in front.
WHY: The message is helpful: Spring does not guess. The decision about the outermost layer is part of the design and should be readable at one place.

# Subtopic: Structural patterns › Proxy

# Lesson

## TEXT Big picture
You call a method, and before it runs, a transaction begins, a right is checked, or the object is only now loaded from the database. You have written nothing of this in your code. A proxy makes it possible: a substitute that looks like the real object and stands in front of it. The whole of Spring rests on it, as do lazy loading in Hibernate and mocks in tests. Whoever knows how such proxies come about can explain the puzzles of daily work: why an internal call starts no transaction, why a final method causes problems, and what a LazyInitializationException is.

## TEXT Level 1: Basics
Think of an assistant who answers the manager's telephone. The number is the same, and most callers notice no difference. The assistant puts important calls through, refuses others, answers simple questions directly and writes down who called.

But if the manager calls somebody in the same room, the assistant notices nothing of it. This is the most important limitation.

## TABLE Key terms
| Kind | Task | Example |
| Virtual proxy | Create or load late | Hibernate reference |
| Protection proxy | Check rights | @PreAuthorize |
| Remote proxy | Hides the network | HTTP interface client |
| Caching proxy | Avoid the access | @Cacheable |
| JDK proxy | Created at runtime for interfaces | Proxy.newProxyInstance |
| CGLIB proxy | Generated subclass | Default in Spring Boot |

## CODE First example
A proxy created at runtime. One handler receives all the calls of the interface.
```java
public class Main {
    interface Hall { int freeSeats(String show); void close(); }

    static class RealHall implements Hall {
        public int freeSeats(String show) { return show.length(); }
        public void close() { throw new IllegalStateException("still people inside"); }
    }

    static Hall logged(Hall target) {
        return (Hall) java.lang.reflect.Proxy.newProxyInstance(Hall.class.getClassLoader(),
                new Class<?>[] {Hall.class}, (proxy, method, args) -> {
                    System.out.print(method.getName() + " -> ");
                    try {
                        Object result = method.invoke(target, args);
                        System.out.println(result);
                        return result;
                    } catch (java.lang.reflect.InvocationTargetException e) {
                        System.out.println(e.getCause().getMessage());
                        throw e.getCause();             // the original exception
                    }
                });
    }

    public static void main(String[] args) {
        Hall hall = logged(new RealHall());
        hall.freeSeats("Alien");                        // freeSeats -> 5
        try { hall.close(); } catch (IllegalStateException e) { }   // close -> still people inside
    }
}
```

## STEPS Level 2: Working knowledge
What you should know about proxies in Spring:
1. If a bean has annotations such as @Transactional, @Async, @Cacheable or @PreAuthorize, the container gives out a proxy.
2. Only calls from outside pass through it. this.save() goes past it.
3. Private methods are not affected. final methods cannot be overridden by CGLIB.
4. getClass() shows a name with $$SpringCGLIB$$.

Remedies for the internal call:
5. Move the method into another bean. Usually this also improves the design.
6. TransactionTemplate, where the transaction is visible in the code.

Proxies in Hibernate:
7. getReferenceById returns a proxy without a query. It loads at the first access to something other than the id.
8. After the end of the session, loading is no longer possible: LazyInitializationException.

## DIAGRAM Call through a proxy
Controller -> Proxy : book()
Proxy -> Transaction manager : begin
Proxy -> TicketService : book()
TicketService -> TicketService method : this.save()
Proxy -> Transaction manager : commit or rollback

## TEXT Level 3: Advanced
There are two ways to generate one. The JDK proxy implements interfaces and passes each call to an InvocationHandler. The CGLIB proxy is a generated subclass and overrides the methods. It also works without an interface but not with final classes, and for final methods it simply runs the inherited code on the empty proxy: fields are null there. Spring creates it without a constructor call where possible.

A handler must unwrap InvocationTargetException, otherwise callers receive an UndeclaredThrowableException instead of the original one. It also receives equals, hashCode and toString.

A checked exception that the interface does not declare becomes an UndeclaredThrowableException as well.

With several annotations, there is one proxy with a chain of interceptors. The order is determined with @Order. Whether the cache is before or after the check of rights is no detail but a security question.

Hibernate proxies: equals with getClass() fails, as the proxy is a subclass. Use instanceof and getters. Hibernate.unproxy returns the real object.

A remote proxy hides the network, and this is its danger: a method call that looks harmless can take three seconds, fail, or be carried out twice.

## CODE Production example
Virtual proxy by hand: the hall plan is large and is only loaded when it is needed. A failed attempt is not remembered. With virtual threads, a lock is preferable to synchronized up to Java 23.
```java
interface HallPlan {
    int seats();
    boolean isAisle(int row, int column);
}

class LazyHallPlan implements HallPlan {
    private final Supplier<HallPlan> loader;
    private final Lock lock = new ReentrantLock();
    private volatile HallPlan loaded;

    LazyHallPlan(Supplier<HallPlan> loader) { this.loader = loader; }

    @Override public int seats() { return plan().seats(); }

    @Override public boolean isAisle(int row, int column) { return plan().isAisle(row, column); }

    @Override public String toString() {                  // must not trigger loading
        return loaded == null ? "HallPlan(not loaded)" : loaded.toString();
    }

    private HallPlan plan() {
        HallPlan plan = loaded;
        if (plan != null) return plan;
        lock.lock();
        try {
            if (loaded == null) loaded = Objects.requireNonNull(loader.get());
            return loaded;
        } finally {
            lock.unlock();
        }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Transaction, rights, cache in Spring | Annotation | Proxy comes from the container |
| One class, clear rule | Proxy by hand | Readable, no reflection |
| Many interfaces, same behaviour | Dynamic proxy or AOP | Written once |
| Add functions, freely combined | Decorator | Caller composes it |
| Access from another program | Reverse proxy | nginx, gateway |

## TEXT Level 4: Architect
Proxies make behaviour invisible. This is an advantage as long as everybody knows it and a trap for new people. Agree on a small number of annotations, and avoid building more of your own.

Check rights at a place that cannot be bypassed. An annotation on a method does not work with internal calls, with a job that calls another method, or if somebody creates the object with new. For the most important rules, a check in the database or in the domain is an additional safeguard.

Startup time and native images: proxies generated at runtime cost time and need registration with GraalVM. Spring generates them at build time with its AOT processing.

## TEXT A design decision
Every access to customer data must be recorded. Option one: an aspect on all methods of the repositories. Option two: triggers in the database. Option three: each service writes the record itself.

Each service itself is forgotten at some point. Triggers do not know the person logged in. The team chooses option one, with an annotation of its own, and a test with ArchUnit demands it on every method that returns customers.

## LIST Common mistakes
- Internal call with an annotation. No effect. Another bean.
- final method in a bean. Fields are null. Not final.
- Exception not unwrapped. UndeclaredThrowableException. getCause.
- toString triggers loading. Surprising queries. Leave out lazy fields.
- Network hidden behind a method. Unexpected delay. Time limit, clear name.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a proxy? | Substitute, same interface, controls access |
| Working | Why no transaction? | Internal call goes past it |
| Advanced | JDK proxy or CGLIB? | Interface, subclass, final |
| Architect | Dangers of invisible behaviour? | Bypassing, order, remote calls |

## LIST Remember
- The substitute looks like the original.
- Only calls from outside pass through it.
- final and private are not covered.
- Unwrap exceptions.
- Not every annotation has an effect everywhere.

# Questions

## THEORY HARD
A Spring bean without an interface has a `final` method that reads an injected field. After `@Transactional` was added to another method, this method throws a `NullPointerException`. Explain why.
ANSWER: Since the annotation, the container gives out a CGLIB proxy, a generated subclass. For normal methods, it passes the call on to the real object. It cannot override a `final` method, so the inherited code runs on the proxy object itself. Its fields were never filled, as injection only took place in the real object, thus `null`.
WHY: Spring only logs this at a low level. The remedy is to remove `final`. With Kotlin, classes and methods are final by default, which is why there is a compiler plugin that opens Spring classes.

## MULTIPLE_CHOICE MEDIUM
Which statement distinguishes a proxy from a decorator most precisely?
OPTIONS:
( ) A proxy has a different interface from the real object
(*) A proxy controls the access and often creates or finds the real object itself; a decorator adds something to an object that it receives
( ) A decorator can only be used once per object
( ) A proxy always works over the network
ANSWER: Both have the same interface. The purpose differs: access as opposed to an additional function. The caller of a proxy usually does not know that there is one, while decorators are deliberately put on top of each other.
WHY: The border is fluid. If you explain in an interview what you use as a criterion, this is worth more than a definition learnt by heart.

## CODE_OUTPUT HARD
What is printed?
```java
import java.lang.reflect.*;

public class Main {
    interface Shop { void buy(int seats); void pay(); }

    static class RealShop implements Shop {
        public void buy(int seats) { System.out.print("buy "); pay(); }
        public void pay() { System.out.print("pay "); }
    }

    public static void main(String[] args) {
        Shop real = new RealShop();
        Shop shop = (Shop) Proxy.newProxyInstance(Main.class.getClassLoader(),
                new Class<?>[] {Shop.class}, (p, m, a) -> {
                    System.out.print("[" + m.getName() + "] ");
                    return m.invoke(real, a);
                });
        shop.buy(2);
        shop.pay();
        System.out.println(shop instanceof RealShop);
    }
}
```
ANSWER: `[buy] buy pay [pay] pay false`. The call of `pay()` within `buy` goes directly to the real object, so there is no `[pay]` before it. Only the second, external call passes through the proxy. The proxy implements the interface but is no `RealShop`.
WHY: This is exactly the reason why `@Transactional` has no effect with an internal call. The last value explains why one should inject by interface: a cast to the class fails with a JDK proxy.

## CODING HARD
Write a general method that puts a time limit around any interface: `T withTimeout(T target, Class<T> type, Duration limit)`. Exceptions of the target should reach the caller unchanged.
ANSWER: A dynamic proxy carries out each call in a virtual thread and waits for at most the given time. `ExecutionException` and `InvocationTargetException` are unwrapped. Methods of `Object` are carried out directly.
WHY: Interrupting is only a request: if the target does not react to it, it continues running in the background. `ThreadLocal` values such as transactions and the person logged in are missing in the other thread. So for HTTP calls, the time limit of the client itself is the better solution.
EXAMPLE:
```java
import java.lang.reflect.*;
import java.time.Duration;
import java.util.concurrent.*;

class Timeouts {
    static <T> T withTimeout(T target, Class<T> type, Duration limit) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) return method.invoke(target, args);
                    var task = new FutureTask<Object>(() -> method.invoke(target, args));
                    Thread.ofVirtual().start(task);
                    try {
                        return task.get(limit.toMillis(), TimeUnit.MILLISECONDS);
                    } catch (TimeoutException e) {
                        task.cancel(true);
                        throw new IllegalStateException(method.getName() + " took longer than " + limit, e);
                    } catch (ExecutionException e) {
                        Throwable cause = e.getCause();
                        throw cause instanceof InvocationTargetException wrapped ? wrapped.getCause() : cause;
                    }
                }));
    }
}
```

## SCENARIO MEDIUM
A list page displays 50 orders. In the log, there are 51 queries, and after moving a conversion to the controller there is a `LazyInitializationException`. A colleague suggests `spring.jpa.open-in-view=true`. Explain what is happening and what you suggest.
ANSWER: `order.getCustomer()` returns a Hibernate proxy that loads with the first access. With 50 orders, there are 50 additional queries. In the controller, the session is already closed, so the proxy can no longer load, hence the exception.
- `open-in-view` keeps the session open until the answer has been written. The exception disappears, the 51 queries remain and now take place while writing JSON, and the connection is occupied longer.
- Better: load what the page needs in one query, for example with `join fetch`, an entity graph or a projection directly into a record.
- Do the conversion to the DTO within the transaction in the service. The controller only receives finished data.
- Switch off `open-in-view`, so that such places are noticed during development.
- A test that counts the queries prevents a relapse.
WHY: The exception is not the problem but a hint: data is being accessed that nobody planned to load. The proxy hides a database query behind a getter.

# Subtopic: Structural patterns › Facade

# Lesson

## TEXT Big picture
Buying a ticket sounds like one step. Behind it are seat reservation, payment, invoice, email and loyalty points, each with its own classes. If every caller has to know them all and call them in the right order, the knowledge is copied, and one of them forgets a step. A facade offers one simple entrance: buy a ticket. It hides the complexity but does not remove it. In a well-structured application, each module has such an entrance, and in Spring it is usually a service class. This lesson shows what belongs in a facade, and how to prevent it from becoming a class that can do everything.

## TEXT Level 1: Basics
Think of the start button in a car. You press it, and pump, ignition, battery and electronics do their work in the right order. You need not know any of it.

Whoever repairs the car can still open the bonnet. The facade locks nothing away, it only offers the easy way for the usual case.

## TABLE Key terms
| Term | Meaning | Example |
| Facade | Simple entrance to a subsystem | TicketOffice |
| Subsystem | Classes behind it | Seats, payments, mail |
| Use case | One operation of the user | Buy a ticket |
| Module API | What other modules may use | Public package |
| God class | Can and knows everything | What a facade may not become |

## CODE First example
Three classes behind one method. The caller cannot forget a step or mix up the order.
```java
public class Main {
    static class Seats { void reserve(String seat) { System.out.println("reserved " + seat); } }
    static class Payments { String charge(int cents) { return "P-" + cents; } }
    static class Mail { void send(String to, String text) { System.out.println(to + ": " + text); } }

    static class TicketOffice {
        private final Seats seats = new Seats();
        private final Payments payments = new Payments();
        private final Mail mail = new Mail();

        String buy(String seat, int cents, String email) {
            seats.reserve(seat);
            String payment = payments.charge(cents);
            mail.send(email, "Seat " + seat + ", payment " + payment);
            return payment;
        }
    }

    public static void main(String[] args) {
        new TicketOffice().buy("B7", 1200, "ada@example.com");
    }   // reserved B7, then ada@example.com: Seat B7, payment P-1200
}
```

## STEPS Level 2: Working knowledge
How to design one:
1. Begin with the caller: which operations are needed? Usually three to seven, named after business processes.
2. Parameters and results are types of their own, not classes of the subsystem.
3. The facade puts the steps together, begins the transaction and translates errors.
4. The rules themselves remain in the classes behind it.
5. The classes behind it are package-private, if possible. Then the compiler enforces the entrance.

You know facades already:
6. JdbcTemplate hides connections, statements and closing.
7. Files.readString hides streams and buffers.
8. SLF4J is a facade for various logging libraries.

When a facade has more than about ten methods, divide it by user or by process.

## DIAGRAM One entrance to the module
Web controller -> TicketOffice : buy
Cash desk -> TicketOffice : buy, cancel
TicketOffice -> Seats : reserve
TicketOffice -> Payments : charge
TicketOffice -> Mail : confirm

## TEXT Level 3: Advanced
The difference from the adapter: an adapter has to fulfil a given interface, a facade invents a simpler one. The difference from the mediator: the classes behind a facade do not know it, whereas with a mediator, the participants talk to each other through it.

What happens if step three fails? This question belongs in the facade, since only it knows the whole process. Within one database, a transaction helps. With a payment provider, it does not: then steps must be undone, for example by a refund. So plan the order: first check, then reserve, then charge, and send the email last, after the commit.

A facade should not be a bottleneck for understanding. If it only passes on each call one to one, it adds nothing. If it contains conditions and calculations, rules have moved into the wrong class.

Facades also help with old code: put a clean entrance in front of the jumble, convert the callers, and then renew what lies behind piece by piece.

Hiding completely is not always good. For special cases, a way to the details may remain, as with JdbcTemplate, which gives access to the Connection with execute.

## CODE Production example
The facade directs the process, including the case that something fails. If the payment does not succeed, the seats are released. The email is not allowed to spoil the purchase.
```java
record Purchase(String show, List<String> seats, int cents, String email) {}
record Receipt(String paymentId, List<String> seats) {}

interface SeatReservations {
    void reserve(String show, List<String> seats);
    void release(String show, List<String> seats);
}
interface Payments { String charge(int cents); }
interface Confirmations { void send(String email, Receipt receipt); }

class TicketOffice {
    private static final System.Logger LOG = System.getLogger(TicketOffice.class.getName());
    private final SeatReservations reservations;
    private final Payments payments;
    private final Confirmations confirmations;

    TicketOffice(SeatReservations reservations, Payments payments, Confirmations confirmations) {
        this.reservations = reservations;
        this.payments = payments;
        this.confirmations = confirmations;
    }

    Receipt buy(Purchase purchase) {
        reservations.reserve(purchase.show(), purchase.seats());
        String paymentId;
        try {
            paymentId = payments.charge(purchase.cents());
        } catch (RuntimeException e) {
            reservations.release(purchase.show(), purchase.seats());
            throw e;
        }
        Receipt receipt = new Receipt(paymentId, purchase.seats());
        try {
            confirmations.send(purchase.email(), receipt);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "confirmation for " + paymentId + " failed", e);
        }
        return receipt;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Many steps, few callers' wishes | Facade | One entrance |
| Given interface | Adapter | Translate |
| Only passes calls on | Leave it out | No added value |
| Different clients, different needs | One facade each | Backend for frontend |
| Steps in other systems, long running | Saga, process manager | Undo over several systems |

## TEXT Level 4: Architect
Facades are the borders of a modular monolith. Each module has one public entrance, and everything else is hidden. Spring Modulith checks this in a test. If a module later becomes a service of its own, the facade is already the interface.

On the level of systems, the API gateway and the backend for frontend are facades. The danger is the same: business rules accumulate there because it is convenient. Then each change needs the team of the gateway.

Do not judge a facade by how much it hides but by whether callers can use it without knowing what lies behind. If they have to call two methods in a certain order, the interface is not yet right.

## TEXT A design decision
Website, app and cash desk all buy tickets, with slight differences. Option one: a common TicketOffice with flags. Option two: one facade per channel, which use the same classes. Option three: everything in the controllers.

The cash desk takes cash and sends no email. With flags, buy would soon have five boolean parameters. The team chooses option two: the processes differ, the rules for seats and prices are shared.

## LIST Common mistakes
- Facade contains all the rules. God class. Only direct the process.
- Passes on one to one. Useless layer. Remove it.
- Classes of the subsystem in the signature. Hides nothing. Own types.
- Failure of a middle step forgotten. Seats blocked. Undo it.
- Email within the transaction. Sent although cancelled. After the commit.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is it for? | Simple entrance, hides details |
| Working | Facade or adapter? | New simple interface, given one |
| Advanced | What if a step fails? | Order, undo, transaction |
| Architect | Where in the architecture? | Module border, gateway |

## LIST Remember
- One operation per wish of the user.
- Direct the process, leave the rules behind it.
- Own types in the signature.
- Think about every failure.
- Hide what nobody outside needs.

# Questions

## THEORY MEDIUM
Is a Spring service class such as `OrderService` a facade? When yes, and when does it become a god class?
ANSWER: Yes, if it offers a use case as one method and puts together repositories, payment and mail for it. The controller then only knows this entrance. It becomes a god class when it contains the rules itself, gains a new method for each requirement, and has fifteen dependencies. Signs of this: many private methods that do not belong together, large test classes, and constant conflicts when merging.
WHY: Remedies: divide by use case (`BuyTicket`, `CancelTicket`) and move rules to domain classes such as `Price` or `SeatPlan`. The facade then remains short and reads like a description of the process.

## MULTIPLE_CHOICE HARD
A facade reserves seats in its own database, charges with an external provider and sends an email. In which order do you put the steps?
OPTIONS:
( ) Email, reserve, charge
( ) Charge, reserve, email
( ) Charge and reserve in the same `@Transactional` method, so that both are undone in the event of an error
(*) Reserve, charge, record the payment, then email after the commit
ANSWER: Reserving is easy to undo and prevents charging for seats that are already gone. The email cannot be taken back and so comes last.
WHY: A database transaction does not undo a payment with an external provider. Order the steps by how easily they can be undone: first the easy ones, last the irrevocable ones.

## CODE_OUTPUT MEDIUM
What is printed?
```java
public class Main {
    static class Seats {
        int free = 2;
        void take(int n) {
            if (n > free) throw new IllegalStateException("only " + free + " left");
            free -= n;
        }
        void giveBack(int n) { free += n; }
    }

    static class Office {
        final Seats seats = new Seats();
        String buy(int n, boolean cardOk) {
            seats.take(n);
            if (!cardOk) {
                seats.giveBack(n);
                return "card refused";
            }
            return "ok";
        }
    }

    public static void main(String[] args) {
        Office office = new Office();
        System.out.println(office.buy(2, false) + ", " + office.buy(1, true));
        try {
            office.buy(2, true);
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ", " + office.seats.free);
        }
    }
}
```
ANSWER: `card refused, ok` and `only 1 left, 1`. With the refused card, the two seats are given back. Then one is sold. The last purchase fails when taking the seats, before anything has been changed.
WHY: The compensation is only necessary for steps that have already succeeded. If `giveBack` were also called when `take` failed, there would suddenly be three free seats.

## CODING MEDIUM
Write a facade `TextArchive` that hides compression and character sets: `save(Path, String)` and `load(Path)` with GZIP and UTF-8. A half-written file must never remain under the final name.
ANSWER: Write into a temporary file in the same folder and move it afterwards with `ATOMIC_MOVE`. Streams are closed by try-with-resources, and in the event of an error, the temporary file is deleted.
WHY: The caller sees two methods instead of five classes and cannot forget anything: closing, character set, moving. The temporary file must lie in the same folder, since an atomic move does not work across file systems.
EXAMPLE:
```java
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.zip.*;

class TextArchive {
    static void save(Path file, String text) throws IOException {
        Path folder = file.toAbsolutePath().getParent();
        Path temporary = Files.createTempFile(folder, "archive-", ".tmp");
        try {
            try (Writer writer = new OutputStreamWriter(
                    new GZIPOutputStream(Files.newOutputStream(temporary)), StandardCharsets.UTF_8)) {
                writer.write(text);
            }
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    static String load(Path file) throws IOException {
        try (InputStream in = new GZIPInputStream(Files.newInputStream(file))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
```

## SCENARIO HARD
In a monolith, 25 classes from various packages access the tables and services of invoicing directly. Every change to invoices breaks something elsewhere. How do you introduce a facade without stopping development?
ANSWER: Step by step, with the new entrance beside the old accesses:
- Collect: which operations do the 25 classes need? Often there are only five to eight: create an invoice, cancel it, status, total per customer.
- Design `Invoicing` as an interface with these operations and types of its own. Behind it, the existing code is called at first.
- Convert one caller after the other, with each change that is being made there anyway, and the most fragile ones first.
- Set a limit at once: an ArchUnit rule forbids new accesses past the facade, the existing ones are on a list that may only become shorter.
- When the last one has gone, make the classes package-private.
- Only then rework the inside. Nobody outside notices.
- For reports that read tables directly, offer a view or a query of its own.
WHY: The facade is the means, the aim is that invoicing can be changed on its own. The rule against new accesses is the most important step, otherwise callers are added faster than converted.
