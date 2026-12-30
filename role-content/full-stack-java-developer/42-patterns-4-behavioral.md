# Topic: Design Patterns and Principles

# Subtopic: Behavioral patterns

# Lesson

## TEXT Big picture
Most of the complexity in a program is not in the data but in what happens when. Which rule applies today? Who must be informed? What may be done in this state? Without a plan, long chains of conditions arise that grow with each requirement. Behavioural patterns give such questions a place: a rule becomes an object, a message goes to whoever is interested, a state knows what is allowed in it. In modern Java, many of them have become small, often just a lambda. The thinking behind them has remained the same. This group shows how to recognise which part of a process varies, and how to move exactly this part out.

## TEXT Level 1: Basics
Think of the evening shift in the cinema. There is a price list that can be exchanged for the cinema day: strategy. At the announcement "doors open", everybody reacts in their own way: observer. An order slip goes to the kitchen and can also be cancelled: command. The procedure on closing is fixed, only the details differ per hall: template method. A complaint goes to the usher first, then to the shift manager, then to the management: chain of responsibility.

None of this requires a computer. The patterns only give names to it.

## TABLE Key terms
| Pattern | What becomes exchangeable | Example |
| Strategy | A rule or algorithm | Price calculation |
| Observer | Who reacts | Confirmation, statistics |
| Command | An action as an object | Undo, queue |
| Template method | Steps in a fixed process | Import |
| Chain of responsibility | Who is responsible | Filters |
| State | Behaviour per state | Order |

## CODE First example
From a condition to exchangeable behaviour: the map decides, the method no longer grows.
```java
public class Main {
    static final Map<String, IntUnaryOperator> RULES = Map.of(
            "normal", cents -> cents,
            "cinema-day", cents -> 500,
            "member", cents -> cents * 80 / 100);

    static int price(String rule, int cents) {
        IntUnaryOperator chosen = RULES.get(rule);
        if (chosen == null) throw new IllegalArgumentException("unknown rule " + rule);
        return chosen.applyAsInt(cents);
    }

    public static void main(String[] args) {
        System.out.println(price("member", 1_200) + " " + price("cinema-day", 1_200));   // 960 500
    }
}
```

## STEPS Level 2: Working knowledge
Which part varies?
1. How something is calculated, and one of several ways is chosen: strategy.
2. Who is interested in an event, and the sender should not know them: observer.
3. An action must be stored, repeated, undone or carried out later: command.
4. The process is the same, single steps differ: template method.
5. Several candidates may handle a request, one after the other: chain.
6. The same call does different things depending on the state: state.
7. Going through a structure without knowing it: iterator, built into Java.
8. Many operations on a fixed set of types: formerly visitor, today a sealed interface with a switch.

What Java brings along:
9. Function, Predicate, Supplier and Runnable are often enough as the interface.
10. If the behaviour has a name in the business, give it an interface of its own.

## DIAGRAM Which part varies
What varies -> Strategy : the rule
What varies -> Observer : who reacts
What varies -> Command : when it runs
What varies -> Template method : single steps
What varies -> Chain : who is responsible
What varies -> State : what is allowed

## TEXT Level 3: Advanced
Strategy and state have the same class diagram. With strategy, the caller chooses, and the strategies do not know each other. With state, the object changes its behaviour itself, and the states know which follows.

Strategy and template method solve the same problem in different ways: composition as opposed to inheritance. In Java today, the first is preferred, since a lambda is lighter than a subclass.

The mediator collects the communication between many objects in one place, so that they need not know each other. In a user interface, this is the form that activates or blocks fields. Without care, it becomes the class that knows everything.

The memento stores a state in order to return to it. With immutable objects, it is simply the old reference.

Null object: instead of null, an object that does nothing. It saves queries but can hide errors, so use it deliberately.

Iterator and visitor show how languages take up patterns. The for-each loop and pattern matching have made both nearly invisible.

## CODE Production example
Visitor replaced by modern Java: the events are fixed, operations are added. Each operation is a method, and the compiler reports missing cases.
```java
sealed interface OrderEvent permits Placed, Paid, Cancelled {}
record Placed(String order, int cents, Instant at) implements OrderEvent {}
record Paid(String order, String payment, Instant at) implements OrderEvent {}
record Cancelled(String order, String reason, Instant at) implements OrderEvent {}

class OrderEvents {
    static String line(OrderEvent event) {
        return switch (event) {
            case Placed(var order, var cents, var at) -> order + " placed for " + cents;
            case Paid(var order, var payment, var at) -> order + " paid with " + payment;
            case Cancelled(var order, var reason, var at) -> order + " cancelled: " + reason;
        };
    }

    /** Open amount: placed, but neither paid nor cancelled. */
    static int openCents(List<OrderEvent> events) {
        Map<String, Integer> open = new HashMap<>();
        for (OrderEvent event : events) {
            switch (event) {
                case Placed placed -> open.put(placed.order(), placed.cents());
                case Paid paid -> open.remove(paid.order());
                case Cancelled cancelled -> open.remove(cancelled.order());
            }
        }
        return open.values().stream().mapToInt(Integer::intValue).sum();
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| How do I exchange a rule? | Strategy |
| How do others learn of an event? | Observer |
| How do I implement undo? | Command |
| How do I fix a process? | Template method |
| How do I check in several stages? | Chain of responsibility |
| What is allowed in this status? | State |

## TEXT Level 4: Architect
Between services, these patterns return in larger form. Observer becomes events through a broker. Command becomes a message in a queue. State becomes a process that runs for days. The questions grow with it: what if an event arrives twice, late or not at all?

Look at who decides. With commands, the sender determines what is to happen. With events, the receiver decides. Many events lead to loose coupling, but nobody sees the whole process any more. For processes with many steps, a visible coordinator is often better.

Rules that the business changes itself need more than a pattern: a table with validity, a test before release, a record of who changed what.

## TEXT A design decision
After a purchase, five things have to happen: email, points, statistics, invoice, seat display. Option one: call them one after the other in the service. Option two: an event within the application, to which five listeners react. Option three: a message broker.

The service had grown to 300 lines. The team chooses option two and an outbox for email and invoice, which must not be lost. A broker would only be worthwhile with a second application.

## LIST Common mistakes
- Pattern for two fixed cases. Detour. An if is enough.
- Same switch in several places. One is forgotten. Behaviour into the type.
- Events for everything. Process is no longer visible. Direct call for the necessary.
- Strategies that ask each other. Wrong pattern. State.
- Function with five generic types. Nobody understands it. Named interface.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Name three with examples | Problem, not only the name |
| Working | Strategy or template method? | Composition, inheritance |
| Advanced | What replaces the visitor? | Sealed interface, switch |
| Architect | Command or event? | Who decides, visibility |

## LIST Remember
- Find what varies.
- A lambda is often enough.
- The intent distinguishes similar patterns.
- Two fixed cases need no pattern.
- Events decouple and hide.

# Subtopic: Behavioral patterns › Strategy

# Lesson

## TEXT Big picture
On Tuesdays everything costs five euros, members pay less, and at the film festival something else applies again. If all these rules are in one method, it grows with each campaign, and each change endangers the others. The strategy pattern gives each rule a place of its own behind a common interface. The calling code only knows that there is a rule, not which one. You use it all the time: a Comparator is a strategy for sorting. This lesson shows how it looks in modern Java, who should choose the strategy, and when a simple switch is the better solution.

## TEXT Level 1: Basics
Think of navigation. The destination is the same, but you choose "fastest", "shortest" or "without motorways". The map and the voice remain, only the method of calculating the route is exchanged.

The person at the wheel chooses. The navigation system does not care which one it is, as long as the method delivers a route.

## TABLE Key terms
| Term | Meaning | Example |
| Strategy | One of several interchangeable ways | MemberPrice |
| Context | Uses the strategy | Checkout |
| Selection | Who decides which one | Key, condition, configuration |
| Lambda | Strategy without a class | cents -> 500 |
| Default | If nothing else applies | Normal price |

## CODE First example
Sorting is the best-known strategy of the JDK. The method sort remains the same, the rule is passed in.
```java
public class Main {
    record Show(String film, int freeSeats, int startHour) {}

    static String first(List<Show> shows, Comparator<Show> rule) {
        return shows.stream().min(rule).map(Show::film).orElse("none");
    }

    public static void main(String[] args) {
        var shows = List.of(new Show("Up", 80, 18), new Show("Heat", 5, 22), new Show("Alien", 40, 16));
        System.out.println(first(shows, Comparator.comparingInt(Show::startHour)));                 // Alien
        System.out.println(first(shows, Comparator.comparingInt(Show::freeSeats).reversed()));      // Up
    }
}
```

## STEPS Level 2: Working knowledge
How to introduce it:
1. Find the part that varies, and describe it as one method: inputs and result.
2. Create an interface with a name from the business: PriceRule, not PriceStrategyInterface.
3. One class or lambda per variant.
4. Decide who chooses.

Three ways of choosing:
5. By key: a map from name or enum to the strategy.
6. By condition: each says with appliesTo whether it is responsible, and the first or best one wins.
7. By configuration: one bean for the whole application.

In Spring:
8. A constructor parameter List<PriceRule> receives all beans, Map<String, PriceRule> with their names.
9. The order of a list is set with @Order.
10. Check at the start that there is exactly one for each key.

## DIAGRAM Choosing and using
Checkout -> Rule selection : which one
Rule selection -> PriceRule : returns one
Checkout -> PriceRule : calculates
MemberPrice -> PriceRule : implements
CinemaDay -> PriceRule : implements

## TEXT Level 3: Advanced
Strategies should be stateless. Then one instance can be used by all threads. Whatever a calculation needs comes in as a parameter. If different strategies need different data, the parameters grow. A record as the context helps, for example PriceRequest, and it is a sign to check whether they really belong to the same family.

An enum with an abstract method or a function as a field combines name and behaviour. This is compact and complete, but the strategies cannot receive any beans.

Combining strategies: and, or and negate for Predicate, thenComparing for Comparator show how it is done. A default method in the interface that returns a new strategy is often more useful than a further class.

When is a switch better? If the cases are fixed, short, and appear in only one place. A switch over a sealed type is readable at a glance, and the compiler checks it. Five classes of three lines each are not.

A strategy may not hide what it needs. If it queries the database itself, the caller cannot see why a price calculation is slow. Load the data beforehand.

## CODE Production example
Several price rules, chosen by condition, with the most favourable one for the customer winning. The result names the rule, so that the invoice and customer service can explain the price.
```java
record PriceRequest(int baseCents, int age, boolean member, LocalDate day) {}
record Price(int cents, String rule) {}

interface PriceRule {
    String name();
    boolean appliesTo(PriceRequest request);
    int cents(PriceRequest request);

    static PriceRule of(String name, Predicate<PriceRequest> condition,
                        ToIntFunction<PriceRequest> calculation) {
        return new PriceRule() {
            @Override public String name() { return name; }
            @Override public boolean appliesTo(PriceRequest request) { return condition.test(request); }
            @Override public int cents(PriceRequest request) { return calculation.applyAsInt(request); }
        };
    }
}

class PriceRules {
    static final List<PriceRule> CURRENT = List.of(
            PriceRule.of("child", r -> r.age() < 12, r -> r.baseCents() / 2),
            PriceRule.of("member", PriceRequest::member, r -> r.baseCents() * 80 / 100),
            PriceRule.of("cinema day", r -> r.day().getDayOfWeek() == DayOfWeek.TUESDAY, r -> 500));
}

class PriceService {
    private final List<PriceRule> rules;

    PriceService(List<PriceRule> rules) { this.rules = List.copyOf(rules); }

    Price price(PriceRequest request) {
        return rules.stream()
                .filter(rule -> rule.appliesTo(request))
                .map(rule -> new Price(rule.cents(request), rule.name()))
                .filter(price -> price.cents() < request.baseCents())
                .min(Comparator.comparingInt(Price::cents))
                .orElse(new Price(request.baseCents(), "normal"));
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Two or three fixed, short cases | if or switch | Readable at a glance |
| Rules are added or removed | Strategy with a list | One class per rule |
| Needs beans | Classes as beans | Injection |
| Name and simple formula | Enum with a function | Compact, complete |
| Behaviour depends on the own state | State | Changes itself |

## TEXT Level 4: Architect
Who may change the rules? If it is the developers, classes are right: tested and versioned. If the business wants to change prices every day, they are data: a table with percentage, condition and validity, plus few types of rules in the code. A complete rule engine is only worthwhile with hundreds of rules that depend on each other.

The most difficult question is usually how rules work together. Best one, first one or all of them in succession? Write this down as a rule of its own, since otherwise it depends on the order of the beans.

Store which rule was applied with each order. When there is a query in three months, the rule may no longer exist.

## TEXT A design decision
Three shipping methods calculate their costs differently, and a fourth is planned. Option one: a switch in the service. Option two: a strategy per method, as beans. Option three: a formula as text in the database.

A formula in the database cannot be tested before it takes effect. The new method needs a query to the supplier, so it needs a client. The team chooses option two: each bean receives exactly what it needs.

## LIST Common mistakes
- Strategy with state in fields. Wrong prices with several threads. Stateless.
- Selection distributed over the code. New rule is missing somewhere. One place.
- No default. Exception or null for customers. Define the normal case.
- Order depends on chance. Price varies. Decide how rules compete.
- Class per case with fixed cases. Too much. switch.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does the pattern do? | Interchangeable rule, Comparator |
| Working | How in Spring? | List or map of beans |
| Advanced | When is a switch better? | Fixed, short, in one place |
| Architect | Rules as code or as data? | Who changes them, testing |

## LIST Remember
- One rule, one place.
- Stateless.
- The selection is a decision of its own.
- A lambda is often sufficient.
- Note which rule was applied.

# Questions

## THEORY MEDIUM
Name three strategies from the JDK and explain what is exchangeable in each.
ANSWER: `Comparator` for `List.sort`: the rule of the order. `RejectedExecutionHandler` for `ThreadPoolExecutor`: what happens if the pool and queue are full, for example reject or let the caller do it. `ThreadFactory`: how threads are created and named. The method that uses them remains the same in all cases.
WHY: Good examples show the benefit: the authors of the JDK could not know which order you need. So the pattern is above all suitable at borders at which somebody else makes the decision.

## THEORY HARD
Compare three ways of implementing strategies in Java: an enum with a function, lambdas in a map, and classes as Spring beans. When do you use which?
ANSWER: Enum: names and behaviour in one place, the set is fixed, and it can be stored in the database and used in a `switch`. But it cannot receive any beans. Lambdas in a map: very short, good for small formulas; without a name in stack traces, and harder to test individually. Beans: each has its own dependencies and tests, new ones are added without touching anything existing; but one must check at the start that no key is missing or duplicated.
WHY: The choice depends on two questions: does the strategy need helpers, and who adds new ones? Changing later is easy, as the calling code only knows the interface.

## MULTIPLE_CHOICE HARD
In Spring, there are three beans that implement `PriceRule`, named `child`, `member` and `cinemaDay`. What does a constructor with the parameter `Map<String, PriceRule> rules` receive?
OPTIONS:
( ) An error, as Spring cannot inject maps
(*) A map with the bean names as keys and the three beans as values
( ) An empty map, unless a bean of the type `Map` has been defined
( ) A map with the class names as keys
ANSWER: For `Map<String, T>`, Spring collects all beans of the type T under their names. Likewise, `List<T>` receives all in the order of `@Order`.
WHY: Bean names are technical and change when a class is renamed. For keys from the business, let each strategy return its own key and build the map in the constructor.

## CODE_OUTPUT MEDIUM
What is printed?
```java
import java.util.function.*;

public class Main {
    enum Discount {
        NONE(c -> c), HALF(c -> c / 2), FLAT(c -> Math.max(0, c - 300));
        private final IntUnaryOperator rule;
        Discount(IntUnaryOperator rule) { this.rule = rule; }
        int apply(int cents) { return rule.applyAsInt(cents); }
        Discount better(Discount other, int cents) {
            return other.apply(cents) < apply(cents) ? other : this;
        }
    }

    public static void main(String[] args) {
        for (int cents : new int[] {200, 600, 1000}) {
            Discount best = Discount.NONE;
            for (Discount d : Discount.values()) best = best.better(d, cents);
            System.out.print(best + "=" + best.apply(cents) + " ");
        }
        System.out.println();
    }
}
```
ANSWER: `FLAT=0 HALF=300 HALF=500 `. For 200, the flat discount gives 0. For 600, both give 300; since only a strictly smaller price wins, the first one found remains. For 1000, half is better with 500 against 700.
WHY: With equal prices, the order of the constants decides. Whether this is intended should be stated, for example if customer service must explain which discount was applied.

## CODING MEDIUM
Replace the `switch` by strategies so that a new shipping method does not require a change in `ShippingService`. The weight is given in grams.
```java
int cents(String method, int grams) {
    switch (method) {
        case "LETTER": return 160;
        case "PARCEL": return 499 + grams / 1000 * 100;
        default: throw new IllegalArgumentException(method);
    }
}
```
ANSWER: Each method becomes a class with its key and calculation. The service receives all in the constructor and builds a map from them. Duplicate keys are noticed at the start.
WHY: With exactly two fixed cases, the `switch` would be perfectly fine. The change is worthwhile as soon as methods are added regularly or need helpers of their own. `Collectors.toMap` throws an exception for duplicate keys, which is what we want here.
EXAMPLE:
```java
interface ShippingMethod {
    String key();
    int cents(int grams);
}

record Letter() implements ShippingMethod {
    public String key() { return "LETTER"; }
    public int cents(int grams) { return 160; }
}

record Parcel() implements ShippingMethod {
    public String key() { return "PARCEL"; }
    public int cents(int grams) { return 499 + grams / 1000 * 100; }
}

class ShippingService {
    private final Map<String, ShippingMethod> methods;

    ShippingService(List<ShippingMethod> all) {
        methods = all.stream().collect(Collectors.toMap(ShippingMethod::key, Function.identity()));
    }

    int cents(String method, int grams) {
        ShippingMethod chosen = methods.get(method);
        if (chosen == null) throw new IllegalArgumentException("Unknown shipping method: " + method);
        return chosen.cents(grams);
    }
}
```

## CODING HARD
Write an interface `Retry` as a strategy that decides after how much time an attempt is repeated, or that it is given up. Provide `fixed`, `exponential` and a combination `atMost(n)`.
ANSWER: A method receives the number of the failed attempt and returns an `Optional<Duration>`; empty means give up. `atMost` is a default method that wraps an existing strategy.
WHY: Waiting itself does not belong in the strategy. So it is a pure calculation, and the tests run without waiting. In operation, add a random share to the waiting time so that not all clients try again at the same moment.
EXAMPLE:
```java
@FunctionalInterface
interface Retry {
    /** Waiting time after the given failed attempt (from 1), or empty to give up. */
    Optional<Duration> delayAfter(int attempt);

    static Retry fixed(Duration delay) {
        return attempt -> Optional.of(delay);
    }

    static Retry exponential(Duration first, Duration max) {
        return attempt -> {
            Duration delay = first.multipliedBy(1L << Math.min(attempt - 1, 20));
            return Optional.of(delay.compareTo(max) > 0 ? max : delay);
        };
    }

    default Retry atMost(int attempts) {
        return attempt -> attempt >= attempts ? Optional.empty() : delayAfter(attempt);
    }
}
```

## SCENARIO HARD
A shop has 60 discount rules as classes. Nobody knows any more which ones apply together. Customers sometimes receive 95 percent off, and marketing waits two weeks for each new campaign. How do you proceed?
ANSWER: Two problems: how the rules interact is not defined, and data is stored as code.
- Immediately: an upper limit for the total discount, and an alarm when it is reached.
- Evaluate which rules have been applied in the last six months. Probably half can be deleted.
- Determine with the business how they work together, for example: groups, of which the best one counts, and a fixed order between the groups. This becomes a class of its own with tests.
- Look for the few types behind the rules: percentage, fixed amount, one free from a certain number. These remain code. The campaigns become rows with type, value, condition and period.
- A page for marketing with a preview: what would have resulted with yesterday's orders? Release by a second person.
- Store with each order which rules led to the price.
WHY: The strategy pattern was not wrong, it was used for too much. If the instances differ only in numbers, they are data. If they differ in the way of calculating, they are code.

# Subtopic: Behavioral patterns › Observer

# Lesson

## TEXT Big picture
A ticket has been sold. The customer should get an email, the statistics a number and the display in the foyer a new figure. If the sales code calls all three, it knows them all and must be changed for each further one. With the observer pattern, it only reports: this has happened. Whoever is interested has registered and reacts. The sender does not know the receivers. This idea is contained in user interfaces, in Spring events, in reactive streams and, over the network, in message brokers. This lesson shows how it works, and the questions that arise at once: what if one receiver fails, and in which transaction does it run?

## TEXT Level 1: Basics
Think of a newsletter. The cinema writes it once. Whoever has subscribed receives it. The cinema does not have to know what each one does with it, and nobody has to call every day to ask whether there is something new.

Whoever does not want it any more unsubscribes. If this is forgotten, the letters continue to arrive although nobody reads them. In programs, this is a memory leak.

## TABLE Key terms
| Term | Meaning | Example |
| Subject | Reports events | TicketSales |
| Observer | Reacts to them | StatisticsListener |
| Event | What has happened, past tense | TicketSold |
| Subscribe | Register | addListener |
| Synchronous | Same thread, sender waits | Spring by default |
| Push or pull | Data included, or fetch it | Record with all values |

## CODE First example
Subscribing returns the way to unsubscribe. So it is hard to forget.
```java
public class Main {
    static class Sales {
        private final List<Consumer<String>> listeners = new CopyOnWriteArrayList<>();

        Runnable subscribe(Consumer<String> listener) {
            listeners.add(listener);
            return () -> listeners.remove(listener);
        }

        void sell(String film) { listeners.forEach(listener -> listener.accept(film)); }
    }

    public static void main(String[] args) {
        Sales sales = new Sales();
        Runnable stop = sales.subscribe(film -> System.out.println("display: " + film));
        sales.subscribe(film -> System.out.println("statistics: " + film));
        sales.sell("Up");           // display: Up, statistics: Up
        stop.run();
        sales.sell("Heat");         // statistics: Heat
    }
}
```

## STEPS Level 2: Working knowledge
In Spring:
1. An event is a record: TicketSold(orderId, film, seats).
2. Report it with ApplicationEventPublisher.publishEvent.
3. Receive it with @EventListener on a method with this parameter.
4. By default everything runs in the same thread and the same transaction. If a listener throws, the sender's method fails.
5. @TransactionalEventListener runs only after the commit. This is right for emails and calls to other systems.
6. With @Async additionally, it runs in another thread.

When writing it yourself:
7. CopyOnWriteArrayList, so that somebody can unsubscribe during the notification.
8. An error of one listener must not stop the others: catch and log.
9. Never call listeners while holding a lock.

Name events in the past: TicketSold, not SendEmail.

## DIAGRAM One event, several receivers
TicketSales -> TicketSold : publishes
TicketSold -> Email : after the commit
TicketSold -> Statistics : in the transaction
TicketSold -> Foyer display : after the commit

## TEXT Level 3: Advanced
After the commit does not mean safely. If the application crashes between the commit and the email, it is lost. If this is not permissible, the event must be stored in the same transaction: the outbox pattern, or the event publication registry of Spring Modulith, which repeats events that were not completed.

In a @TransactionalEventListener, the old transaction is already finished. Whoever writes to the database there needs a new one with REQUIRES_NEW, otherwise the change is lost without a message.

The order of the listeners is not guaranteed unless @Order is set. If one depends on another, they are not independent, and a direct call would be more honest.

Chains: a listener publishes an event to which another reacts. After three stages, nobody knows what a purchase triggers. In the worst case, a cycle arises.

Memory: the subject holds the listeners. A short-lived object that registers with a long-lived one is never cleared away as long as it does not unsubscribe.

java.util.Observable has been deprecated since Java 9: it is a class and not an interface, not typed, and its order is undefined. Flow from java.util.concurrent offers observers with back pressure: the receiver says how much it can cope with.

## CODE Production example
A small event distributor with types. A failing listener does not affect the others, and unsubscribing works with try-with-resources.
```java
class EventBus {
    private static final System.Logger LOG = System.getLogger(EventBus.class.getName());

    interface Subscription extends AutoCloseable {
        @Override void close();                    // without a checked exception
    }

    private record Entry<E>(Class<E> type, Consumer<? super E> listener) {
        void deliver(Object event) {
            if (type.isInstance(event)) listener.accept(type.cast(event));
        }
    }

    private final List<Entry<?>> entries = new CopyOnWriteArrayList<>();

    <E> Subscription subscribe(Class<E> type, Consumer<? super E> listener) {
        Entry<E> entry = new Entry<>(type, listener);
        entries.add(entry);
        return () -> entries.removeIf(candidate -> candidate == entry);
    }

    /** Calls all listeners in this thread. Returns how many of them failed. */
    int publish(Object event) {
        int failed = 0;
        for (Entry<?> entry : entries) {
            try {
                entry.deliver(event);
            } catch (RuntimeException e) {
                failed++;
                LOG.log(System.Logger.Level.ERROR, "listener failed for " + event, e);
            }
        }
        return failed;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Step belongs to the process | Direct call | Visible, error is noticed |
| Side effect, same application | Spring event | Sender does not know the receivers |
| Must not be lost | Outbox | Stored with the data |
| Other applications | Kafka, RabbitMQ | Over the network, storable |
| Stream of values, fast sender | Reactive streams | Back pressure |

## TEXT Level 4: Architect
Events turn the direction of dependency round. The sales module no longer knows the loyalty programme, it is the other way round. This makes modules separable. The price: nobody sees from the code of the sale what happens afterwards. Documentation generated from the code, as offered by Spring Modulith, compensates for this.

Decide for each reaction: must it succeed for the purchase to be valid? Then it is no event but part of the process. Reserving a seat is a call, sending statistics is an event.

An event is a contract. Once others rely on it, a field cannot simply be renamed. Therefore, keep internal events separate from those that leave the application.

## TEXT A design decision
Since a change to the email service, purchases sometimes fail with "mail server not reachable". Option one: catch the exception. Option two: listener after the commit, asynchronous. Option three: store the email as a task in the same transaction and send it with a job.

With option one, emails are missing without anybody noticing. With option two, they are lost on a restart. The team chooses option three: the confirmation contains the ticket, so it must not be lost.

## LIST Common mistakes
- Email within the transaction. Sent although rolled back. After the commit.
- Writing in an after-commit listener without a new transaction. Lost. REQUIRES_NEW.
- Not unsubscribing. Memory leak. Close the subscription.
- One listener stops all others. Missing reactions. Catch singly.
- Necessary step as an event. Error remains unnoticed. Direct call.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is it for? | Sender does not know receivers |
| Working | How in Spring? | Publisher, listener, transaction |
| Advanced | What can get lost? | After commit, outbox |
| Architect | Event or call? | Necessary or side effect, visibility |

## LIST Remember
- Report what has happened.
- The sender does not know the receivers.
- Emails after the commit.
- Unsubscribe.
- What must not fail is not an event.

# Questions

## THEORY HARD
A method annotated with `@TransactionalEventListener` saves a record with `repository.save(...)`. There is no error, but the row is missing. Why?
ANSWER: The listener runs after the commit of the transaction that published the event. This transaction is still bound to the thread but already finished. `save` takes part in it, and nothing is committed any more. The remedy is `@Transactional(propagation = REQUIRES_NEW)` on the listener, or `@Async`, so that it runs in another thread with a transaction of its own.
WHY: Newer versions of Spring refuse `@Transactional` with the default propagation on such a listener at the start, precisely because of this trap. Another surprise: if the event is published without a transaction, the listener does not run at all, unless `fallbackExecution = true` is set.

## MULTIPLE_CHOICE HARD
A normal `@EventListener` throws a `RuntimeException`. The event was published within a `@Transactional` method. What happens?
OPTIONS:
( ) Spring logs the error, and the method continues
( ) Only the listener's changes are undone
(*) The exception reaches the publisher, and if it is not caught there, the whole transaction is rolled back
( ) The remaining listeners still run, then the exception is thrown
ANSWER: By default, publishing is an ordinary method call in the same thread. The exception passes through `publishEvent` to the caller, and further listeners are not called.
WHY: This can be intended, if the listener checks something that must be right. For side effects such as emails it is wrong. The distinction between "takes part" and "is informed" should be made deliberately for each listener.

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.*;
import java.util.concurrent.*;

public class Main {
    static String run(List<Runnable> listeners) {
        StringBuilder log = new StringBuilder();
        listeners.add(() -> log.append("A"));
        listeners.add(() -> { log.append("B"); listeners.add(() -> log.append("C")); });
        try {
            for (Runnable listener : listeners) listener.run();
        } catch (ConcurrentModificationException e) {
            log.append("!");
        }
        return log + " " + listeners.size();
    }

    public static void main(String[] args) {
        System.out.println(run(new CopyOnWriteArrayList<>()));
        System.out.println(run(new ArrayList<>()));
    }
}
```
ANSWER: `AB 3` and `AB! 3`. In both cases, B registers a further listener during the notification. The `CopyOnWriteArrayList` goes through the state from the beginning, so C is only informed at the next event. The `ArrayList` notices the change and throws an exception.
WHY: Registering and unsubscribing during the notification is normal, for example for "only once". Copying for each change is expensive, but listeners are rarely registered and often informed, which is exactly what this list is made for.

## CODING MEDIUM
Write a class `Observable<T>` that holds a value and informs all observers when it changes, with the old and the new value. New observers should be told the present value at once. Equal values trigger nothing.
ANSWER: The value and a list of observers. `set` compares with `Objects.equals` and then informs. `observe` calls the new observer with the present value and returns the way to unsubscribe.
WHY: The class is meant for one thread, such as a user interface. With several threads, the order of the notifications could differ from that of the changes. Angular signals and `ObservableValue` in JavaFX follow the same idea.
EXAMPLE:
```java
class Observable<T> {
    private final List<BiConsumer<? super T, ? super T>> observers = new CopyOnWriteArrayList<>();
    private T value;

    Observable(T initial) { this.value = initial; }

    T get() { return value; }

    void set(T newValue) {
        if (Objects.equals(value, newValue)) return;
        T old = value;
        value = newValue;                              // first change, then inform
        observers.forEach(observer -> observer.accept(old, newValue));
    }

    Runnable observe(BiConsumer<? super T, ? super T> observer) {
        observers.add(observer);
        observer.accept(value, value);
        return () -> observers.remove(observer);
    }
}
```

## SCENARIO MEDIUM
After a purchase, 14 listeners run in the application. A new employee asks why buying a ticket takes 3 seconds and changes the loyalty points. Nobody can answer this without a long search. What do you do?
ANSWER: The events have hidden the process. First make it visible, then tidy up.
- Generate a list from the code: event, listener, synchronous or not, before or after the commit. A log entry with a common number per purchase shows the real sequence and the times.
- Sort: what must succeed for the purchase to be valid? This becomes a direct call in the service, in a readable order.
- Side effects (statistics, points, display) remain events but run after the commit and asynchronously. This probably removes most of the 3 seconds.
- What must not be lost gets an outbox.
- Resolve chains in which a listener publishes further events, at least those over more than two stages.
- A test records which reactions a purchase triggers. Whoever adds one must change it deliberately.
WHY: Loose coupling is no value in itself. It pays off between modules with different tasks. Within one process, it merely makes the reading more difficult.

# Subtopic: Behavioral patterns › Command

# Lesson

## TEXT Big picture
A method call is over as soon as it has happened. You cannot store it, repeat it later, put it in a queue or undo it. If you turn the call into an object that contains everything necessary, all of this becomes possible. That is the command pattern. It is behind undo in every editor, behind tasks in a thread pool, behind message queues and behind the history of changes. In Java, the simplest command is a Runnable. This lesson shows when that is sufficient, when a class with data is needed, and what has to be considered if commands are stored and carried out later.

## TEXT Level 1: Basics
Think of the order slip in a restaurant. The waiter does not cook. They write down what is wanted and hang the slip up in the kitchen. The slips are worked off one after the other, even if the waiter is already at the next table.

The slip can be cancelled, it can be counted in the evening, and if it falls down, it can be written again. None of this is possible with a shout.

## TABLE Key terms
| Term | Meaning | Example |
| Command | Action as an object | CancelTicket |
| Receiver | Does the actual work | SeatPlan |
| Invoker | Starts it, does not know what it does | Queue, button |
| Undo | Reversal | Release the seat again |
| Macro | Several as one | Close all halls |
| Command bus | Finds the right handler | One per type |

## CODE First example
A Runnable is a command. The queue knows nothing about what it carries out.
```java
public class Main {
    static class Hall {
        int light = 100;
        void dim(int percent) { light = percent; System.out.println("light " + light); }
    }

    public static void main(String[] args) {
        Hall hall = new Hall();
        Queue<Runnable> evening = new ArrayDeque<>();
        evening.add(() -> hall.dim(30));
        evening.add(() -> System.out.println("trailer"));
        evening.add(() -> hall.dim(0));
        System.out.println("planned: " + evening.size());        // planned: 3
        while (!evening.isEmpty()) evening.remove().run();       // light 30, trailer, light 0
    }
}
```

## STEPS Level 2: Working knowledge
Which form do you need?
1. Only carry it out later or in another thread: Runnable or Callable.
2. Undo: an interface with execute and undo. The command remembers what it needs for this.
3. Store it, send it or log it: a record with data only, and a separate handler.

Undo:
4. Stack for what has been done, a second one for what has been undone.
5. A new action empties the second.
6. Either remember the old value, or carry out the opposite action. The first is safer.
7. Not everything can be undone: a sent email remains sent.

Commands as data:
8. Name in the imperative: CancelOrder, with everything needed, but no objects of the application.
9. Each with a number, so that a repetition is recognised.
10. The handler checks whether the command is still permissible.

## DIAGRAM From the click to the effect
Button -> CancelTicket : creates
CancelTicket -> History : stored
History -> Handler : execute
Handler -> SeatPlan : changes
History -> Handler : undo

## TEXT Level 3: Advanced
A lambda captures variables. If it is carried out later, it sees the state of the objects then and not now. An entity from a closed session in a lambda for another thread is a frequent error. Pass on the number instead of the object.

A lambda cannot be stored sensibly. For a queue in the database or a broker, you need data: type and values as JSON. The class that carries it out is found when reading. So a change to the record is a change of format, since old commands may still be waiting.

Undo by the opposite action fails if somebody else has changed something in between. Setting the price from 10 to 12 and back to 10 overwrites the 15 that a colleague entered. So check the version before undoing.

Several commands as one: if the third fails, the first two must be undone in reverse order. This is the small version of a saga.

Event sourcing goes further: not the state is stored but all changes. The present state results from replaying them. Commands express a wish and can be refused, events are facts.

CQRS separates commands from queries. In its small form this only means: a method either changes something or returns something.

## CODE Production example
A command bus in small: commands are records, one handler per type. In front of it, common checks can be made in one place, here protection against duplicate execution.
```java
interface Command { UUID id(); }
record ReserveSeat(UUID id, String show, String seat) implements Command {}
record ReleaseSeat(UUID id, String show, String seat) implements Command {}

interface Handler<C extends Command> { void handle(C command); }

/** Remembers which commands have been carried out; in a service, a table with a unique key. */
interface ProcessedCommands { boolean markIfNew(UUID id); }

class CommandBus {
    private final Map<Class<?>, Handler<?>> handlers = new HashMap<>();
    private final ProcessedCommands processed;

    CommandBus(ProcessedCommands processed) { this.processed = processed; }

    <C extends Command> CommandBus register(Class<C> type, Handler<? super C> handler) {
        Handler<C> typed = handler::handle;
        if (handlers.putIfAbsent(type, typed) != null) {
            throw new IllegalStateException("second handler for " + type.getSimpleName());
        }
        return this;
    }

    /** Returns false if this command was already carried out before. */
    <C extends Command> boolean execute(C command) {
        @SuppressWarnings("unchecked")             // register only stores matching pairs
        Handler<C> handler = (Handler<C>) handlers.get(command.getClass());
        if (handler == null) {
            throw new IllegalArgumentException("no handler for " + command.getClass().getSimpleName());
        }
        if (!processed.markIfNew(command.id())) return false;
        handler.handle(command);                   // in the same transaction as markIfNew
        return true;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Carry out at once, one place | Method call | No detour |
| Later or in another thread | Runnable, Callable | Built in |
| Undo in an interface | Command with undo | Knows its reversal |
| Survive a restart | Data in a table or queue | Lambda cannot be stored |
| Inform others | Event | Receiver decides |

## TEXT Level 4: Architect
Commands as data give you a record of who wanted what and when. For support and for legal requirements, this is valuable. It is a different thing from a log, as it can be evaluated and repeated.

A command bus in a normal application is often unnecessary: a service with a method does the same, and the IDE finds the callers. It is worthwhile if there really are common steps for all commands, or if they come from several sources, for example from the web, a queue and a job.

With commands over a queue, the user receives no result at once. The interface must display "being processed". Clarify this with the business before the technology is decided on.

## TEXT A design decision
Changes to the seat plan of a hall should be reversible. Option one: each change as a command with undo. Option two: store the complete plan as an immutable version with each change. Option three: only a question "really save?".

A plan has 300 seats, thus a few kilobytes. Undo then means: show the previous version. The team chooses option two. For a drawing with a million points, option one would be right.

## LIST Common mistakes
- Entity in a lambda for later. Outdated or closed session. Pass on the number.
- Undo without a check. Overwrites changes of others. Check the version.
- New action does not empty the redo stack. Impossible states. Empty it.
- Command executed twice. Booked twice. Number and unique key.
- Bus for three methods. Hard to find the code. Service.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a command? | Call as an object, Runnable |
| Working | Implement undo | Two stacks, old value |
| Advanced | Store commands? | Data instead of lambda, repetition |
| Architect | Command or event? | Wish or fact, who decides |

## LIST Remember
- An action becomes an object.
- For later: data instead of references.
- Undo needs the old state.
- Commands can be refused, events cannot.
- Allow for repetition.

# Questions

## THEORY MEDIUM
What distinguishes a command from an event? Give a pair of names for the same process and state who decides in each case.
ANSWER: `CancelOrder` is a command: a wish directed at exactly one receiver, which may refuse it, for example because the film has already begun. `OrderCancelled` is an event: a fact that can no longer be refused and that any number of receivers may take note of. With the command, the sender determines what happens; with the event, each receiver decides on its reaction itself.
WHY: A name such as `SendEmailEvent` is a disguised command: the sender then expects something particular. This should be stated openly, since it is a closer coupling than an event suggests.

## MULTIPLE_CHOICE HARD
A task is to be carried out later in another thread: `executor.submit(() -> mailer.send(order.getCustomer().getEmail()))`. `order` is a JPA entity with a lazily loaded customer. What is the danger?
OPTIONS:
( ) The lambda is only compiled when it is carried out
( ) `order` is copied, so changes are lost
( ) None, as lambdas only capture values
(*) The session may be closed when it is carried out; it is better to determine the address beforehand and only pass on the text
ANSWER: The lambda captures the reference to the entity. The access to `getCustomer()` only happens in the other thread, where there is no session, thus a `LazyInitializationException`.
WHY: `String email = order.getCustomer().getEmail();` before the lambda solves it. In general: commands that run later contain finished values or numbers and no living objects.

## CODE_OUTPUT MEDIUM
What is printed?
```java
import java.util.*;

public class Main {
    static int price = 10;
    record SetPrice(int from, int to) {
        void run() { price = to; }
        void undo() { price = from; }
    }

    public static void main(String[] args) {
        Deque<SetPrice> done = new ArrayDeque<>();
        for (int next : new int[] {12, 15, 9}) {
            SetPrice command = new SetPrice(price, next);
            command.run();
            done.push(command);
        }
        done.pop().undo();
        System.out.print(price + " ");
        done.pop().undo();
        System.out.print(price + " ");
        System.out.println(done);
    }
}
```
ANSWER: `15 12 [SetPrice[from=10, to=12]]`. Each command remembers the old value. The last change (15 to 9) is undone first, then the one from 12 to 15. The first remains on the stack.
WHY: The order must be reversed, hence a stack. If one undid the first command first, the price would be 10, and undoing the others would then lead to the values 15 and 12, which no longer make sense.

## CODING HARD
Write a method that carries out a list of steps with `execute` and `undo`. If one fails, all steps already completed are undone in reverse order. Errors when undoing must not hide the original error.
ANSWER: Completed steps go on a stack. In the event of an exception, the stack is worked off. Further exceptions are attached with `addSuppressed`, then the original one is thrown again.
WHY: The failed step itself is not undone, since it was not completed; so each step must be complete or without effect by itself. If undoing fails, somebody has to look at it: this belongs in the log and in an alarm. Over several services, this is called a saga.
EXAMPLE:
```java
interface Step {
    void execute();
    void undo();
}

class Steps {
    static void runAll(List<? extends Step> steps) {
        Deque<Step> completed = new ArrayDeque<>();
        try {
            for (Step step : steps) {
                step.execute();
                completed.push(step);
            }
        } catch (RuntimeException failure) {
            for (Step step : completed) {
                try {
                    step.undo();
                } catch (RuntimeException undoFailure) {
                    failure.addSuppressed(undoFailure);
                }
            }
            throw failure;
        }
    }
}
```

## SCENARIO HARD
In an application, "undo" is offered for changes to prices. Two employees work at the same time. One undoes a change, and thereby the price that the other has just entered disappears. How do you solve this?
ANSWER: The reversal writes the old value without checking whether the present one is still the one that it had set.
- Store with the command: old value, new value and the version of the record after the change.
- When undoing: `update price set cents = :old, version = version + 1 where id = :id and version = :versionAfterChange`. If no row is affected, somebody else has changed it.
- Then do not overwrite but show it: "Changed to 15 by a colleague at 14:05. Set back to 10 anyway?"
- Undo is itself a new change with an entry in the history. Nothing is deleted from the history.
- Offer undo per user and only for their own last changes; a common stack for everybody is not understandable.
- For prices in particular: orders keep the price at which they were placed, so undoing does not change them.
WHY: Undo in an editor for one person is simple. With several, it is the same problem as with editing at the same time, and the solution is the same: optimistic locking.
