# Topic: Design Patterns and Principles

# Subtopic: Creational patterns

# Lesson

## TEXT Big picture
Creating an object seems trivial: new, and it is there. It becomes difficult when there are twelve optional values, when the right class is only known at runtime, or when there may be only one. If this knowledge is spread over the whole program, each change of the construction hurts everywhere. Creational patterns collect it in one place. In Java today, records, static methods and Spring do a large part of the work, so you rarely build these patterns in their textbook form. But you use them every day, and this group shows which one solves which problem and when a simple constructor is enough.

## TEXT Level 1: Basics
Think of the snack counter in the cinema. You do not go into the kitchen and make the popcorn yourself. You say "large, sweet" and get the finished bag. How it is made is the business of the counter.

If the machine is replaced tomorrow, nothing changes for you. That is the idea: whoever needs something says what, and one place knows how.

## TABLE Key terms
| Pattern | Problem | In Java |
| Builder | Many optional values | HttpRequest.newBuilder |
| Factory | Which class depends on the input | List.of, factory method |
| Abstract factory | Whole families that fit together | One per provider |
| Singleton | Exactly one instance | Spring bean, enum |
| Prototype | Copy instead of building anew | Copy constructor |

## CODE First example
A static factory method has advantages over a constructor: a name, a check, and the freedom to return an existing object.
```java
public class Main {
    static final class Money {
        private static final Money ZERO = new Money(0);
        private final long cents;

        private Money(long cents) { this.cents = cents; }

        static Money ofCents(long cents) { return cents == 0 ? ZERO : new Money(cents); }

        static Money ofEuros(String euros) {
            return ofCents(new java.math.BigDecimal(euros).movePointRight(2).longValueExact());
        }

        @Override public String toString() { return cents / 100 + "." + String.format("%02d", cents % 100); }
    }

    public static void main(String[] args) {
        System.out.println(Money.ofEuros("12.50") + " " + Money.ofCents(1250));     // 12.50 12.50
        System.out.println(Money.ofCents(0) == Money.ofEuros("0"));                 // true
    }
}
```

## STEPS Level 2: Working knowledge
Which one do you need?
1. Up to about four values, all required: constructor or record.
2. Several ways to create it, or a check with a good name: static factory method, such as of, from, parse.
3. Many values, some optional: builder.
4. The class depends on an input: factory with a switch or a map.
5. Several objects that must fit together: abstract factory.
6. Exactly one in the application: a Spring bean. Without Spring, an enum or a holder class.
7. Similar to an existing one: a copy with a changed value.

Usual names in Java:
8. of and from for small values, parse for texts, newInstance for a guaranteed new object, getInstance for a possibly shared one, builder for a builder.

Check invariants in the constructor, not in the builder or the factory. Then there is no way round them.

## DIAGRAM Which pattern for creating
How is it created -> Constructor : few values
How is it created -> Builder : many optional
How is it created -> Factory : class varies
How is it created -> Spring bean : shared services
Factory -> Abstract factory : whole family

## TEXT Level 3: Advanced
There are two kinds of objects. Values and entities such as Order or Seat are created in the business logic with new or a factory method. Services such as Checkout are created once at the start and connected with each other. The second is the task of the container. Whoever creates services with new in the business logic can no longer exchange them in a test.

If a service needs a new object with helpers from the container each time, inject a factory: ObjectProvider or a Supplier, instead of asking the context.

A static method cannot be replaced from outside. For a value this does not matter. For something that uses the network or a clock, it makes the caller hard to test.

Reflection and libraries: Jackson and JPA create objects past your factory. JPA needs a constructor without parameters. For records, Jackson uses the canonical constructor, so its checks also apply to input from outside.

Constructors cannot be interrupted halfway. If one throws after opening a resource, nobody closes it. So do not open files or connections in constructors, or close them in the catch.

## CODE Production example
Choosing the right implementation from a value of the configuration. The map is filled once by the container, and a missing entry is noticed at the start and not with the first customer.
```java
enum Channel { EMAIL, SMS, PUSH }

interface TicketSender {
    Channel channel();
    void send(String recipient, String text);
}

class TicketSenders {
    private final Map<Channel, TicketSender> byChannel = new EnumMap<>(Channel.class);

    TicketSenders(List<TicketSender> senders) {            // Spring passes all implementations
        for (TicketSender sender : senders) {
            TicketSender previous = byChannel.put(sender.channel(), sender);
            if (previous != null) {
                throw new IllegalStateException("two senders for " + sender.channel());
            }
        }
        for (Channel channel : Channel.values()) {
            if (!byChannel.containsKey(channel)) {
                throw new IllegalStateException("no sender for " + channel);
            }
        }
    }

    TicketSender forChannel(Channel channel) {
        return byChannel.get(channel);
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| How do I make sure there is only one? | Singleton |
| Which class should be created? | Factory and abstract factory |
| How do I avoid ten constructor parameters? | Builder |
| How do I copy without sharing? | Prototype |

## TEXT Level 4: Architect
The place where everything is put together is called the composition root. In Spring this is the configuration. Business code should not know that there is a container. If getBean appears in a service, the dependency is hidden and an error only shows at runtime.

Creating is also a question of cost. Connections, thread pools and HTTP clients are expensive and are created once. Values are cheap and may be created by the million. Object pools of your own for simple objects are nearly always slower than the garbage collector.

If different customers need different implementations, decide early whether this happens at the start or per request. The second has consequences for each bean.

## TEXT A design decision
Orders come from the website, the app and the till, each with different required values. Option one: one constructor with many optional parameters. Option two: a static factory method per source. Option three: a builder.

With a builder, required values could be forgotten without the compiler noticing. The team chooses option two: Order.fromTill and Order.fromWeb have exactly the parameters they need, and the private constructor checks the common rules.

## LIST Common mistakes
- A factory for each class. Detours without a use. new is allowed.
- Checks only in the builder. They can be bypassed. In the constructor.
- getBean in the business logic. Hidden dependency. Constructor.
- Opening resources in the constructor. Leak in case of an error. Separate method.
- Your own pool for small objects. Slower. Leave it to the garbage collector.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why not always new? | Knowledge in one place, exchangeable |
| Working | Factory method or constructor? | Name, check, existing object |
| Advanced | Who creates services? | Container, composition root |
| Architect | What does creating cost? | Connections once, values freely |

## LIST Remember
- new is the normal case.
- Names make creation readable.
- Rules belong in the constructor.
- Services come from the container.
- Choose the class in one place.

# Subtopic: Creational patterns › Singleton

# Lesson

## TEXT Big picture
Some things should exist only once: the configuration, a cache, a pool of connections. The singleton pattern makes sure of this by having the class create its only instance itself. It is the best-known pattern and at the same time the most criticised one, because it is often misused as a global variable. Two topics are hidden in it: how to create an instance safely with several threads, and whether the class itself should ensure that at all. In a Spring application, the container takes on this task, and the class remains quite normal. This lesson shows both and explains the difference.

## TEXT Level 1: Basics
Think of the display board in the foyer of the cinema. There is one, and everybody looks at the same one. If there were several with different contents, nobody would know which is right.

There are two ways of ensuring this. Either the board itself prevents the building of a second one. Or the manager simply hangs up only one. The second is more flexible: for a rehearsal, one can hang up a different board.

## TABLE Key terms
| Term | Meaning | Example |
| Singleton | One instance, global access | Runtime.getRuntime() |
| Lazy | Created only when first used | Holder class |
| Eager | Created when loading the class | static final field |
| Holder idiom | Nested class holds the instance | Safe without a lock |
| Scope singleton | One per Spring container | Every normal bean |
| Global state | Changeable from anywhere | The real problem |

## CODE First example
The holder class: the instance only arises at the first call, and the JVM guarantees that this happens exactly once.
```java
public class Main {
    static final class Program {
        private Program() { System.out.println("program loaded"); }

        private static final class Holder {
            static final Program INSTANCE = new Program();
        }

        static Program get() { return Holder.INSTANCE; }
    }

    public static void main(String[] args) {
        System.out.println("start");
        Program first = Program.get();
        System.out.println(first == Program.get());
    }   // start, program loaded, true
}
```

## STEPS Level 2: Working knowledge
Ways to do it, from the best to the most laborious:
1. In Spring: a normal class with @Service. Nothing else. It exists once per container.
2. Without a container: an enum with one constant. Safe with threads, serialisation and reflection.
3. If creating is expensive and perhaps never needed: the holder class.
4. If it is always needed: private static final field.
5. Double-checked locking with volatile: correct, but there is hardly a reason for it.

Whichever way, the consequences are the same:
6. All threads use the same object. So no changeable fields without protection.
7. No data of a user or a request in fields.
8. Dependencies come through the constructor, not through getInstance within methods.

## DIAGRAM Who ensures that there is one
Checkout -> Program : gets it injected
Spring container -> Program : creates it once
Spring container -> Checkout : creates it once
Test -> Checkout : creates it itself
Test -> Other program : passes this one

## TEXT Level 3: Advanced
Why is the simple version with "if (instance == null)" wrong? Two threads can pass the check at the same time and create two. Without volatile, double-checked locking has a second fault: another thread may see the reference before the fields are written.

"Once" is always relative. A class exists once per class loader, a Spring bean once per context, and with four instances of the service there are four. A counter in a singleton is therefore wrong as soon as the application is scaled.

With serialisation, reading creates a second object unless readResolve returns the first. With reflection, the private constructor can be called. The enum is protected against both.

A prototype bean injected into a singleton is only created once, together with it. Whoever needs a new one each time injects an ObjectProvider.

The initialisation can fail. If the constructor in a static initialiser throws, the first call receives an ExceptionInInitializerError and each further one a NoClassDefFoundError. Since Java 17, the later ones name the first cause too; with older versions you have to look for the first message in the log.

## CODE Production example
The same task as a normal class: one instance is enough, but it does not force this itself. It exchanges its content as a whole, so readers never see a half-changed state.
```java
record Showing(String film, LocalDateTime start) {}

interface ProgramSource { List<Showing> load(); }

/** Used as a single Spring bean; safe for all threads. */
class CinemaProgram {
    private final ProgramSource source;
    private volatile List<Showing> current;

    CinemaProgram(ProgramSource source) {
        this.source = source;
        this.current = List.copyOf(source.load());        // fails at the start, not later
    }

    /** Called by a schedule. If loading fails, the old program stays valid. */
    void refresh() {
        List<Showing> loaded = List.copyOf(source.load());
        current = loaded;
    }

    List<Showing> on(LocalDate day) {
        return current.stream()
                .filter(showing -> showing.start().toLocalDate().equals(day))
                .sorted(Comparator.comparing(Showing::start))
                .toList();
    }
}
```

## TABLE This or that
| Need | Use | Reason |
| A service in Spring | Bean | One per container, testable |
| Constant without state | static final | Simplest |
| Without a container, protected | enum | Serialisation, reflection |
| Expensive, rarely needed | Holder class | Lazy without a lock |
| Once in the whole cluster | Lock in the database | A singleton is not enough |

## TEXT Level 4: Architect
The question is not "singleton or not" but "who decides on the lifetime?". If the class decides, all users are bound to it for ever. If the container decides, it can be one per application, per customer or per test.

Global changeable state makes tests dependent on each other: they pass alone and fail together. This is often the real reason for tests that only sometimes work.

If something may really only run once in the whole system, such as a nightly settlement, you need coordination between the instances: a lock in the database, ShedLock, or a leader election.

## TEXT A design decision
Free seats are held for ten minutes while somebody pays. Option one: a singleton with a map in memory. Option two: a table in the database. Option three: Redis with expiry.

With two instances of the service, each would have its own map, and seats would be sold twice. The team chooses option two: a unique constraint on show and seat prevents it for certain, and the load of a cinema is small.

## LIST Common mistakes
- Request data in fields of a bean. Users see foreign data. Parameters.
- Lazy creation without protection. Two instances. Holder or enum.
- getInstance in the middle of a method. Not testable. Constructor.
- Counter in a singleton with several instances. Wrong numbers. Shared store.
- volatile forgotten with double checking. Half-built object. Holder.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is it for? | One instance, shared |
| Working | Write one | enum or holder, reason |
| Advanced | What breaks it? | Reflection, serialisation, class loader |
| Architect | Why is it criticised? | Global state, tests, lifetime |

## LIST Remember
- Let the container ensure that there is one.
- enum or holder without a container.
- No changeable state without protection.
- "Once" applies per container, not per system.
- The problem is global access, not the number.

# Questions

## THEORY MEDIUM
How does a Spring bean with the scope "singleton" differ from the classic singleton pattern?
ANSWER: With the classic pattern, the class itself ensures that there is only one instance per class loader, with a private constructor and a static access method. A Spring bean is a normal class. The container creates one instance per bean definition and context, and passes it on. So there can be two beans of the same class with different names, and a test can create as many as it likes with `new`.
WHY: What they have in common: the object is used by all threads. So for both, fields must not contain data of a single request.

## MULTIPLE_CHOICE HARD
Why does the enum variant offer better protection than a private constructor with a static field?
OPTIONS:
( ) Enum constants are created anew for each thread
( ) An enum is only created at the first access to one of its methods, other classes when the program starts
( ) Enum constants are automatically immutable
(*) The JVM prevents creation by reflection, and deserialising returns the existing constant
ANSWER: `Constructor.newInstance` throws an exception for enums, and serialisation only stores the name of the constant. With a normal class, both can lead to a second object.
WHY: Enum constants can have changeable fields, so they are not automatically immutable. Creation takes place when the class is initialised, just as with a static field.

## CODE_OUTPUT HARD
What does the program print?
```java
public class Main {
    static class Config {
        private static final Config INSTANCE = new Config();
        private static int limit = 10;
        private int copy;

        private Config() { copy = limit; }

        static Config get() { return INSTANCE; }
    }

    public static void main(String[] args) {
        System.out.println(Config.get().copy + " " + Config.limit);
    }
}
```
ANSWER: `0 10`. Static fields are initialised in the order in which they are written. When the constructor runs, `limit` still has the default value 0. Only afterwards is it set to 10.
WHY: If the two lines are swapped, or if `limit` is a constant with `static final int limit = 10`, the result is `10 10`, since compile-time constants are inserted beforehand. Such dependencies on the order are a reason to keep static initialisation as small as possible.

## CODING MEDIUM
A class loads exchange rates from a file when first used; this takes two seconds. Write it so that it is loaded only once with any number of threads, and without a lock for each access. After a failed attempt, a new one should be possible.
ANSWER: The holder class is not suitable here: if its initialisation fails, the class remains unusable for ever. So double-checked locking with `volatile`: the field is only written after successful loading.
WHY: `volatile` is indispensable, as otherwise another thread could see the reference without the finished content. The local variable saves a second volatile read. In Spring, one would load at the start and thereby notice errors at once.
EXAMPLE:
```java
class Rates {
    private final Supplier<Map<String, Double>> loader;
    private volatile Map<String, Double> rates;

    Rates(Supplier<Map<String, Double>> loader) { this.loader = loader; }

    double rate(String currency) {
        Double rate = loaded().get(currency);
        if (rate == null) throw new IllegalArgumentException("unknown currency " + currency);
        return rate;
    }

    private Map<String, Double> loaded() {
        Map<String, Double> known = rates;
        if (known == null) {
            synchronized (this) {
                known = rates;
                if (known == null) {
                    known = Map.copyOf(loader.get());      // throws: the field stays null
                    rates = known;
                }
            }
        }
        return known;
    }
}
```

## CODING HARD
Write a check that shows that this class is not safe as a singleton, and correct it. Is it enough that the field is `final`?
```java
class TicketText {
    private final StringBuilder text = new StringBuilder();
    String line(String film, int seat) {
        text.setLength(0);
        return text.append(film).append(' ').append(seat).toString();
    }
}
```
ANSWER: No. `final` only protects the reference, but the content of the `StringBuilder` is shared by all threads, and they write into each other's text. The correction is a local variable, or here simply joining the texts. The check calls the method in parallel very often and counts wrong results and exceptions.
WHY: Such a check can prove an error but never its absence. With a simple `int` field, the same mistake often does not show in millions of calls, since the compiler keeps the value in a register, and it then appears in operation. So the review is more important: a singleton with changeable content in a field is always suspicious.
EXAMPLE:
```java
class TicketText {
    String line(String film, int seat) {
        return film + ' ' + seat;
    }
}

class TicketTextCheck {
    static long wrongLines(TicketText texts, int calls) {
        return IntStream.range(0, calls).parallel()
                .filter(seat -> {
                    try {
                        return !texts.line("Up", seat).equals("Up " + seat);
                    } catch (RuntimeException e) {
                        return true;             // the shared builder was damaged
                    }
                })
                .count();
    }
}
```

## SCENARIO HARD
Tests of a project pass individually, but in a common run two to five fail, each time different ones. The code uses `Settings.getInstance()` in about 70 places. Explain it, and describe a way out.
ANSWER: The tests share changeable global state. One changes a setting, and another that runs later finds it. The order varies, thus also the failures.
- Prove it: run a failing test together with the previous one, or fix the order.
- First aid: reset the state after each test. This does not help with tests running in parallel.
- Actual solution: classes receive `Settings` in the constructor. `getInstance()` remains for the time being but is only called at the place where everything is put together.
- Go step by step: first the classes with failing tests, then with each change those that are touched. No alteration of all 70 places at once.
- Make `Settings` immutable. A test then creates its own with the desired values.
- When no caller is left, delete `getInstance()`, or forbid new uses with ArchUnit in the meantime.
WHY: The pattern hides a dependency: the constructor does not show that a class needs settings. The unreliable tests are only the visible sign.

# Subtopic: Creational patterns › Factory and abstract factory

# Lesson

## TEXT Big picture
Which class exactly is to be created is often decided only at runtime: depending on the payment method chosen, the file format or the country. If this decision is in the middle of the business logic, it is repeated, and each new variant means searching through the code. A factory moves it to one place. The caller says what it needs and gets something that fulfils an interface. The word covers several forms, from a simple static method to whole families of objects. This lesson separates them, shows what is left of them in modern Java, and explains when a factory only adds a detour.

## TEXT Level 1: Basics
Think of the ticket machine. You choose "child" or "adult", and the right ticket comes out. You do not have to know which template is printed.

An abstract factory is one level higher: the cinema chain equips a new branch. "Classic style" means that armchairs, curtains and lamps all fit together. You choose the style once and not for each lamp anew.

## TABLE Key terms
| Term | Meaning | Example |
| Static factory method | Named method that creates | List.of |
| Simple factory | One method chooses the class | switch over the type |
| Factory method | A subclass decides what is created | createExporter() |
| Abstract factory | Creates a matching family | One per payment provider |
| Product | What is created | Interface Exporter |

## CODE First example
A simple factory in modern Java: a sealed interface, records and a switch. If a variant is added, the compiler reports the missing case.
```java
public class Main {
    enum Kind { CHILD, ADULT, MEMBER }

    sealed interface Ticket permits Reduced, Full {
        int cents();
    }
    record Reduced(int cents) implements Ticket {}
    record Full(int cents) implements Ticket {}

    static Ticket create(Kind kind, int basePrice) {
        return switch (kind) {
            case CHILD -> new Reduced(basePrice / 2);
            case MEMBER -> new Reduced(basePrice * 80 / 100);
            case ADULT -> new Full(basePrice);
        };
    }

    public static void main(String[] args) {
        for (Kind kind : Kind.values()) System.out.println(create(kind, 1_200));
    }   // Reduced[cents=600], Full[cents=1200], Reduced[cents=960]
}
```

## STEPS Level 2: Working knowledge
From simple to extensive:
1. Only one class: constructor or static factory method.
2. Few, fixed variants: a method with a switch.
3. Variants are added, possibly from other modules: a map from key to Supplier, or a list of beans that say what they are responsible for.
4. The course of a process is fixed, but one object in it varies: factory method, or simply a Supplier as a parameter.
5. Several objects must fit together: abstract factory, an interface with several create methods.

Pay attention to:
6. The return type is the interface, not the class.
7. Unknown values: an exception with the value and the permitted ones. Never null.
8. The factory only creates. It contains no business logic.

## DIAGRAM Abstract factory for providers
Checkout -> PaymentKit : knows only this
StripeKit -> PaymentKit : implements
PaypalKit -> PaymentKit : implements
StripeKit -> Charger and refunder A : creates
PaypalKit -> Charger and refunder B : creates

## TEXT Level 3: Advanced
The difference between factory method and abstract factory: the first is a method that subclasses override, thus based on inheritance. The second is an object that you pass in, thus composition. An abstract factory often consists of several factory methods.

In Java, Supplier and Function replace many factories. A constructor reference such as CsvExporter::new is a factory in one word.

A switch in one place is no violation of open/closed. It only becomes a problem if the same switch appears in five places. Then move the behaviour into the types and leave only the creation in the switch.

The abstract factory makes it easy to add a new family and difficult to add a new product, since all families must then be extended.

ServiceLoader finds implementations on the class path, as JDBC drivers do. This allows extensions without changing the main program. The price: which ones are there only becomes clear at runtime.

Creating from a class name in the configuration with reflection is dangerous if the name comes from outside. An attacker could have any class created. Only accept keys from a fixed map.

## CODE Production example
A family per payment provider: charging, refunding and checking the signature must come from the same provider. Whoever has the kit cannot mix them.
```java
record Payment(String id, int cents) {}

interface Charger { Payment charge(int cents, String token); }
interface Refunder { void refund(Payment payment); }

/** Abstract factory: everything of one provider. */
interface PaymentKit {
    String provider();
    Charger charger();
    Refunder refunder();
}

class PaymentKits {
    private final Map<String, PaymentKit> byProvider;

    PaymentKits(Collection<PaymentKit> kits) {
        this.byProvider = kits.stream()
                .collect(Collectors.toUnmodifiableMap(PaymentKit::provider, Function.identity()));
    }

    PaymentKit of(String provider) {
        PaymentKit kit = byProvider.get(provider);
        if (kit == null) {
            throw new IllegalArgumentException("Unknown provider '" + provider
                    + "', known are " + new TreeSet<>(byProvider.keySet()));
        }
        return kit;
    }
}

class CancelOrder {
    private final PaymentKits kits;

    CancelOrder(PaymentKits kits) { this.kits = kits; }

    void cancel(String providerOfOrder, Payment payment) {
        kits.of(providerOfOrder).refunder().refund(payment);   // the same one that charged
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Fixed variants | switch over enum or sealed type | Compiler checks completeness |
| Open number of variants | List or map of beans | Add without touching |
| One varying object in a process | Supplier as a parameter | No inheritance |
| Things that belong together | Abstract factory | No mixing |
| Always the same class | new | No detour |

## TEXT Level 4: Architect
Factories mark boundaries. The payment kit is the only place where the shop learns which providers exist. A new one is a new module with one class that implements the interface. This makes it possible for another team to deliver it.

Store with the order which provider was used. Otherwise a refund goes to the present default provider after a change of configuration, and fails.

Do not let the factory become a service locator, a place where everybody gets everything. It should create one kind of thing, and users should receive it through the constructor.

## TEXT A design decision
Reports are needed as PDF, CSV and Excel. Option one: a class per format and a map of beans. Option two: a switch in the controller. Option three: a common base class with a factory method.

PDF and CSV have nothing in common, so a base class would be forced. The team chooses option one. The controller asks the map by the requested format and answers 406 if there is none.

## LIST Common mistakes
- Returning null for unknown keys. Error appears later elsewhere. Exception with the value.
- The same switch in several places. One is forgotten. One place, behaviour in the type.
- Class name from the request with reflection. Security hole. Fixed map.
- Factory with business logic. Two tasks. Only create.
- Abstract factory for one product. Too much. Simple factory.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does a factory do? | Decision on the class in one place |
| Working | Factory method or abstract? | Inheritance, family by composition |
| Advanced | Is a switch bad? | Once is fine, repeated is not |
| Architect | How do other teams add variants? | Interface, beans, ServiceLoader |

## LIST Remember
- Decide on the class in one place.
- Return the interface.
- Supplier is the smallest factory.
- Family that must fit: abstract factory.
- Unknown means exception.

# Questions

## THEORY MEDIUM
What advantages does a static factory method such as `LocalDate.of(...)` have over a public constructor? Name a disadvantage too.
ANSWER: It has a name that says what is happening (`of`, `parse`, `ofEpochDay`), and there can be several with the same parameter types. It need not create a new object but can return an existing one, as `Integer.valueOf` does. It can return a subtype that is not public, such as the lists of `List.of`. Disadvantage: with only private constructors, the class cannot be extended, and static methods are harder to find in the documentation than constructors.
WHY: For simple values, the constructor of a record is enough. The method is worthwhile if creation needs an explanation, a check with a name or freedom for the implementation.

## MULTIPLE_CHOICE MEDIUM
A cinema chain supports several countries. For each one, the tax calculation, invoice format and address check must fit together. Which pattern makes sure that nobody combines the Austrian tax with the German invoice?
OPTIONS:
(*) Abstract factory: one per country, which delivers all three
( ) Singleton for each of the three classes
( ) Factory method that returns the tax calculation
( ) Builder in which the three are set one after the other
ANSWER: The abstract factory delivers a whole family. Whoever has the object for Austria gets only Austrian parts from it.
WHY: With a builder, any combination would be possible, and that is exactly what is to be prevented. A single factory method only concerns one product.

## CODING MEDIUM
Replace the `if` chain by a registry in which new formats can be registered without changing the class. Unknown formats should lead to a helpful message.
```java
Exporter create(String format) {
    if (format.equals("csv")) return new CsvExporter();
    if (format.equals("json")) return new JsonExporter();
    return null;
}
```
ANSWER: A map from the name to a `Supplier<Exporter>`. Constructor references serve as factories. Registering twice is an error, unknown names lead to an exception that lists the known ones.
WHY: A `Supplier` instead of a finished object allows a new instance per call, which is important if an exporter has state. In Spring, a `Map<String, Exporter>` in the constructor would be sufficient: it receives all the beans under their names.
EXAMPLE:
```java
interface Exporter { String export(List<String> rows); }

class Exporters {
    private final Map<String, Supplier<Exporter>> factories = new TreeMap<>();

    Exporters register(String format, Supplier<Exporter> factory) {
        if (factories.putIfAbsent(format, factory) != null) {
            throw new IllegalStateException("already registered: " + format);
        }
        return this;
    }

    Exporter create(String format) {
        Supplier<Exporter> factory = factories.get(format);
        if (factory == null) {
            throw new IllegalArgumentException(
                    "Unknown format '" + format + "', use one of " + factories.keySet());
        }
        return factory.get();
    }
}
```

## CODE_OUTPUT HARD
What is printed?
```java
public class Main {
    static abstract class Report {
        private final String header;
        Report() { header = createHeader(); }
        abstract String createHeader();
        String text() { return header; }
    }

    static class SalesReport extends Report {
        private String month = "May";
        private final String year = "2026";
        @Override String createHeader() { return "Sales " + month + " " + year; }
    }

    public static void main(String[] args) {
        System.out.println(new SalesReport().text());
    }
}
```
ANSWER: `Sales null 2026`. The constructor of the superclass calls the overridden factory method before the fields of the subclass have been initialised, so `month` is still `null`. `year` is a compile-time constant and is inserted directly.
WHY: Never call overridable methods in a constructor. Remedies: pass the header as a parameter to the constructor, or create it only when `text()` is called.

## SCENARIO HARD
A system chooses the implementation of an importer with `Class.forName(request.getParameter("type")).newInstance()`. New importers were thus possible without changes. What do you say about it, and how do you keep the advantage?
ANSWER: This is a serious security hole: anyone who can send a request decides which class is loaded and created. Static initialisers and constructors are executed, and depending on the class path, an attacker can cause damage with it.
- Close it immediately: only permit a fixed list of short names.
- Then a registry: each importer is a bean with a `format()` method. All are collected at the start, and the request only contains the key, such as `csv`.
- New importers are still possible without touching existing code: add a class, finished.
- Importers from separate JAR files: `ServiceLoader`, likewise with keys and not class names.
- Unknown keys: 400 with the permitted values.
- `newInstance()` is also obsolete, as it passes on checked exceptions without declaring them.
- Search the logs for unusual values, since the hole was open.
WHY: Input from outside may select but never name code. The same applies to templates, file paths and column names.

# Subtopic: Creational patterns › Builder

# Lesson

## TEXT Big picture
new Order("Up", 2, null, true, false, null, 0): what does the fourth value mean? With many parameters, calls become unreadable, and two values of the same type are easily swapped without an error message. A builder gives each value a name and lets you leave out optional ones. At the end, build creates a finished, immutable object. You know it from HttpRequest, from StringBuilder and from test data. Java has no named parameters, so the pattern has remained important here. This lesson shows how to write a good one, how to enforce required values, and when a record alone is the better solution.

## TEXT Level 1: Basics
Think of ordering a burger. You do not shout twelve answers in a fixed order. You say "with cheese, without onions", and for everything else there is a standard. Only when you say "that's all" is it made.

Until then you can still change your mind. Afterwards the burger is finished, and nobody changes it any more.

## TABLE Key terms
| Term | Meaning | Example |
| Builder | Collects values by name | Show.builder() |
| Fluent | Methods return the builder | .film("Up").hall(3) |
| build | Checks and creates | Immutable object |
| Staged builder | Order forced by types | Required values |
| Telescoping | Constructors with ever more parameters | What you avoid |

## CODE First example
A record with a builder. The checks are in the record, so they apply however it is created.
```java
public class Main {
    record Show(String film, int hall, boolean threeD, String language) {
        Show {
            Objects.requireNonNull(film, "film");
            if (hall < 1) throw new IllegalArgumentException("hall must be 1 or more");
        }

        static Builder builder() { return new Builder(); }

        static class Builder {
            private String film;
            private int hall;
            private boolean threeD;
            private String language = "en";

            Builder film(String film) { this.film = film; return this; }
            Builder hall(int hall) { this.hall = hall; return this; }
            Builder threeD() { this.threeD = true; return this; }
            Builder language(String language) { this.language = language; return this; }
            Show build() { return new Show(film, hall, threeD, language); }
        }
    }

    public static void main(String[] args) {
        System.out.println(Show.builder().film("Up").hall(3).threeD().build());
    }   // Show[film=Up, hall=3, threeD=true, language=en]
}
```

## STEPS Level 2: Working knowledge
When it is worthwhile:
1. More than about four values, several of them optional.
2. Several values of the same type in succession.
3. The object is put together over several lines or in a loop.

How to write it:
4. The object is immutable, and its fields are final.
5. Default values are in the builder.
6. Rules are checked in the constructor of the object.
7. Lists are copied with List.copyOf in the constructor.
8. Required values: as parameters of builder(...), then they cannot be forgotten.

For copies with changes:
9. toBuilder() returns a builder filled with the present values.

Less typing: Lombok with @Builder, or RecordBuilder, which generates the class. For test data, a builder with sensible defaults is one of the best helpers.

## DIAGRAM From the builder to the object
Show.builder -> Builder : defaults inside
Builder -> Builder with values : film, hall
Builder with values -> build : finished
build -> Constructor checks rules : passes values
Constructor checks rules -> Immutable Show : valid
Constructor checks rules -> Exception : not valid

## TEXT Level 3: Advanced
A normal builder reports missing required values only at runtime. A staged builder does it at compile time: each method returns an interface that only offers the next step. This is pleasant for users of a library but means many interfaces.

A builder is changeable and not intended for several threads. If it is used twice, the second object contains the values of the first. That can be intended, for example for a series of similar test data, but is a trap with lists: if build passes on the list itself instead of a copy, both objects share it.

With inheritance, builders become complicated: methods of the superclass return its builder, and the chain breaks. The solution is a type parameter that refers to itself. Composition is usually simpler.

With Lombok, @Builder ignores the initial values of fields unless they are marked with @Builder.Default. This is a frequent and quiet error.

JPA entities with a builder still need a constructor without parameters. Equals and hashCode remain a separate topic.

## CODE Production example
Staged builder for a booking: film, time and seat are required and requested in this order. Only after that can optional values be set and the booking be created. Forgetting something does not compile.
```java
final class Booking {
    private final String film;
    private final LocalDateTime start;
    private final List<String> seats;
    private final String voucher;

    private Booking(Steps steps) {
        this.film = steps.film;
        this.start = steps.start;
        this.seats = List.copyOf(steps.seats);
        this.voucher = steps.voucher;
        if (Set.copyOf(seats).size() < seats.size()) {
            throw new IllegalArgumentException("seat chosen twice: " + seats);
        }
    }

    interface FilmStep { StartStep film(String film); }
    interface StartStep { SeatStep at(LocalDateTime start); }
    interface SeatStep { OptionalStep seat(String seat); }
    interface OptionalStep {
        OptionalStep seat(String seat);
        OptionalStep voucher(String code);
        Booking build();
    }

    static FilmStep builder() { return new Steps(); }

    private static final class Steps implements FilmStep, StartStep, SeatStep, OptionalStep {
        private String film;
        private LocalDateTime start;
        private final List<String> seats = new ArrayList<>();
        private String voucher;

        public StartStep film(String film) { this.film = Objects.requireNonNull(film); return this; }
        public SeatStep at(LocalDateTime start) { this.start = Objects.requireNonNull(start); return this; }
        public OptionalStep seat(String seat) { seats.add(Objects.requireNonNull(seat)); return this; }
        public OptionalStep voucher(String code) { this.voucher = code; return this; }
        public Booking build() { return new Booking(this); }
    }

    @Override public String toString() {
        return film + " " + start + " " + seats + (voucher == null ? "" : " with " + voucher);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Up to four values, all required | Record | No additional code |
| Many optional values | Builder | Names, defaults |
| Required values must not be missing | Parameters in builder(...), or stages | Compiler helps |
| Same types next to each other | Own types | Swapping impossible |
| Change one value | with method or toBuilder | Immutable copy |

## TEXT Level 4: Architect
A builder with thirty methods is a symptom: the object contains several concepts. Divide it, for example into show, price and location. Then each part is small enough for a record.

In a library, a builder is a good public interface, since new optional values can be added without breaking callers. A new constructor parameter breaks everyone.

For test data, agree on one place with builders or methods such as aShow(). If a required value is added, one line has to be changed instead of 200 tests.

## TEXT A design decision
A search has twelve optional filters: film, city, day, language and so on. Option one: a method with twelve parameters. Option two: a builder. Option three: a record that Spring MVC fills from the query parameters.

The values come from outside anyway and are only passed on. The team chooses option three. Within tests, it adds a small builder.

## LIST Common mistakes
- Checks only in build. The constructor bypasses them. In the constructor.
- Passing on the list without a copy. Object is changeable from outside. List.copyOf.
- Builder for two values. Unnecessary. Record.
- Required value forgotten. Error at runtime. Parameter of builder(...).
- Lombok default values. Ignored without @Builder.Default. Test it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which problem does it solve? | Many optional values, readable |
| Working | Write one | Immutable, checks, copy |
| Advanced | Force required values? | Parameters, staged builder |
| Architect | What does a huge builder tell you? | Object too large, divide it |

## LIST Remember
- Names instead of positions.
- The result is immutable.
- Rules in the constructor.
- Copy lists.
- Few values: a record is enough.

# Questions

## THEORY MEDIUM
Where should the check of the values take place: in the methods of the builder, in `build()` or in the constructor of the object? Give reasons.
ANSWER: In the constructor (with records, in the compact one). It is the only place that every way must pass, including deserialisation with Jackson, tests and later factory methods. Rules between several values can only be checked when all are known, so not in the single methods. These may additionally check for `null`, so that the error is reported on the line where it arises.
WHY: `build()` then only calls the constructor. If the check is in `build()` and somebody later adds a second way, there are invalid objects.

## MULTIPLE_CHOICE HARD
A Lombok class has `@Builder` and the field `private String language = "en";`. What does `Show.builder().build().getLanguage()` return?
OPTIONS:
( ) `"en"`, as the field is initialised
( ) An empty string
(*) `null`, as the initial value is ignored without `@Builder.Default`
( ) It does not compile
ANSWER: The builder has its own field without the initial value and passes it to the constructor. Only `@Builder.Default` transfers the value to the builder. Lombok merely issues a warning when compiling.
WHY: With `@NoArgsConstructor` alone, "en" would be there; so the same class behaves differently depending on how it is created. A small test for default values pays off.

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.*;

public class Main {
    record Menu(List<String> items) {
        static class Builder {
            private final List<String> items = new ArrayList<>();
            Builder add(String item) { items.add(item); return this; }
            Menu build() { return new Menu(items); }
        }
    }

    public static void main(String[] args) {
        Menu.Builder builder = new Menu.Builder().add("popcorn");
        Menu first = builder.build();
        Menu second = builder.add("cola").build();
        System.out.println(first + " " + first.equals(second));
    }
}
```
ANSWER: `Menu[items=[popcorn, cola]] true`. Both menus contain the same list as the builder. So the later `add` also changes the first, although it was finished.
WHY: Records only protect the reference, not the content. The remedy is a compact constructor: `Menu { items = List.copyOf(items); }`. It also helps if somebody creates the record directly with a changeable list.

## CODING MEDIUM
Write a builder for test data: `aShow()` returns a valid show without any details, and each test only changes what matters for it.
ANSWER: The builder is immutable here: each method returns a new one with a changed value. So a common starting point can be shared among tests without influencing each other.
WHY: The test shows only the relevant value, for example `aShow().startingAt(...)`, and everything else is evidently unimportant. If `Show` gets a new required value, only this class has to be extended. The defaults should be inconspicuous and valid.
EXAMPLE:
```java
record Show(String film, int hall, LocalDateTime start, int freeSeats) {}

record ShowBuilder(String film, int hall, LocalDateTime start, int freeSeats) {
    static ShowBuilder aShow() {
        return new ShowBuilder("Any Film", 1, LocalDateTime.of(2030, 1, 1, 20, 0), 100);
    }

    ShowBuilder film(String film) { return new ShowBuilder(film, hall, start, freeSeats); }

    ShowBuilder startingAt(LocalDateTime start) { return new ShowBuilder(film, hall, start, freeSeats); }

    ShowBuilder soldOut() { return new ShowBuilder(film, hall, start, 0); }

    Show build() { return new Show(film, hall, start, freeSeats); }
}
```

## SCENARIO MEDIUM
A class `Customer` has 34 fields and a generated builder. In operation, customers without an address and orders without an email appear again and again, as somebody forgot a value. How do you solve this permanently?
ANSWER: The builder makes everything optional, even what is required. The object can arise in an invalid state.
- Clarify which values are really required. Often this depends on the situation: a newsletter subscriber needs no address, a buyer does.
- Divide it: `Address`, `Contact` and `Consent` as separate records, each complete in itself. The customer then has few fields.
- Check required values in the constructor, so that an incomplete object fails at once with a clear message and not three steps later.
- Pass required values as parameters: `Customer.builder(name, email)`.
- If different situations have different requirements, use different types, such as `Buyer`.
- Database: NOT NULL for what is always required. Correct existing rows beforehand.
WHY: "Forgotten" cannot be cured by care but only by types that make it impossible. The number of 34 fields is the actual cause, the builder merely made it bearable.

# Subtopic: Creational patterns › Prototype

# Lesson

## TEXT Big picture
Sometimes a new object is nearly the same as an existing one: next week's program with small changes, or a template for an invoice. Then copying is easier than building everything anew. The prototype pattern says that an object can copy itself. The idea is simple, the difficulty lies in one word: how deep? If copy and original share a list, a change to one also changes the other, and such errors are found late. In Java, there is also clone, an unfortunate mechanism that you should know but not use. This lesson shows better ways and explains why immutable objects make the question nearly disappear.

## TEXT Level 1: Basics
Think of a poster for a film. You photocopy it and write a new date on the copy. The original remains as it was.

Now imagine a folder that contains a slip saying "the picture is in cupboard 3". If you copy the folder, both contain the same slip. If somebody swaps the picture in the cupboard, both folders are affected. This is a shallow copy. With a deep one, you would also copy the picture.

## TABLE Key terms
| Term | Meaning | Example |
| Shallow copy | Copies references | Shared list |
| Deep copy | Copies contents too | Independent |
| Copy constructor | new X(other) | new ArrayList(list) |
| with method | Copy with one changed value | withHall(3) |
| clone | Old mechanism of Object | Avoid it |

## CODE First example
Shallow and deep in comparison. The shallow copy shares the list with the original.
```java
public class Main {
    static class Program {
        final String week;
        final List<String> films;
        Program(String week, List<String> films) { this.week = week; this.films = films; }

        Program shallow(String week) { return new Program(week, films); }
        Program deep(String week) { return new Program(week, new ArrayList<>(films)); }
    }

    public static void main(String[] args) {
        Program first = new Program("W1", new ArrayList<>(List.of("Up", "Alien")));
        Program shared = first.shallow("W2");
        Program own = first.deep("W3");
        first.films.add("Heat");
        System.out.println(shared.films + " " + own.films);     // [Up, Alien, Heat] [Up, Alien]
    }
}
```

## STEPS Level 2: Working knowledge
Ways to copy in Java:
1. Immutable object: no copy needed. Share it.
2. Record with one changed value: a with method that calls the constructor.
3. Changeable class: a copy constructor or a method copy().
4. Collections: new ArrayList<>(list) is changeable, List.copyOf(list) is not. Both copy only the list and not the elements.
5. Arrays: array.clone() is the one place where clone is good. For int[][], each row must be copied as well.

Decide for each field:
6. Primitive value, String, record with immutable contents: take it over.
7. Changeable object that belongs to this one: copy it too.
8. Reference to something independent, such as a customer: share it.
9. Identity: a copy gets a new id, no creation time and no version.

## DIAGRAM Shallow and deep
Original -> List of films : points to
Shallow copy -> List of films : the same one
Original -> Deep copy : copies everything
Deep copy -> Own list : independent

## TEXT Level 3: Advanced
Why not clone? Cloneable is an interface without a method. The method clone is protected in Object, throws a checked exception, creates objects past the constructor and only copies shallowly. final fields can then no longer be replaced by a deep copy. Joshua Bloch, who wrote parts of the JDK, advises against it.

Copying through serialisation, for example to JSON and back, is convenient and deep. But it is slow, loses types and fields that are not serialised, and breaks with cycles.

With cycles, a deep copy needs a map from original to copy, otherwise it never ends. An IdentityHashMap is suitable, as it compares by reference.

Subclasses: a copy constructor new Shape(other) creates a Shape, even if other is a Circle. If the exact type is unknown, a method copy() that each class overrides is needed. This is the real prototype pattern.

Prototypes in a registry: finished templates are stored under a name, and each request gets a copy. This is worthwhile if creating is expensive or templates are defined by users.

In Spring, the scope "prototype" means something else: a new bean each time and not a copy.

JPA: copying an entity means creating a new one without id and version. Copying the collections takes thought, since moved children disappear from the original with orphanRemoval.

## CODE Production example
Taking over last week's program as a template: new times, new identity, no sales figures. The method states clearly what is taken over and what is not.
```java
record Showing(UUID id, String film, int hall, LocalDateTime start, int sold) {
    /** A new showing with the same film and hall; nothing has been sold for it yet. */
    Showing copyTo(LocalDateTime newStart) {
        return new Showing(UUID.randomUUID(), film, hall, newStart, 0);
    }
}

record WeekProgram(LocalDate monday, List<Showing> showings) {
    WeekProgram {
        if (monday.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new IllegalArgumentException(monday + " is not a Monday");
        }
        showings = List.copyOf(showings);
    }

    WeekProgram copyTo(LocalDate newMonday) {
        long days = ChronoUnit.DAYS.between(monday, newMonday);
        return new WeekProgram(newMonday, showings.stream()
                .map(showing -> showing.copyTo(showing.start().plusDays(days)))
                .toList());
    }

    WeekProgram without(String film) {
        return new WeekProgram(monday, showings.stream()
                .filter(showing -> !showing.film().equals(film))
                .toList());
    }
}
```

## TABLE This or that
| Situation | Way | Reason |
| Object cannot change | Share it | Copy is unnecessary |
| One value different | with method | Clear and safe |
| Changeable, type known | Copy constructor | Simple, final fields possible |
| Changeable, type unknown | copy() per class | Right subtype |
| Large structure, rarely changed | Persistent structure, copy on write | Shares the unchanged part |

## TEXT Level 4: Architect
"Duplicate" is a frequent wish of users, and technically simple, but the business questions are the actual work. Does a copied campaign take over its budget, its approvals, its recipients? Is it active at once? Decide on this field by field, and test it, since each new field raises the question again. A test that compares all fields and fails with an unknown one is a good reminder.

Immutable data makes defensive copies unnecessary and is safe between threads. The cost of new objects is usually less than that of the errors that shared state causes.

## TEXT A design decision
Cinemas want to use a template with 200 showings every week. Option one: a deep copy of the entities. Option two: store the template as separate data and create showings from it. Option three: a SQL statement that copies rows with new times.

Copying a real week would also take over cancelled showings and special events. The team chooses option two: a template is a concept of its own, with its own page for editing.

## LIST Common mistakes
- Shallow copy of a changeable list. Both change. Copy the list.
- Copying id and version too. Overwrites the original. New identity.
- Implementing Cloneable. Many traps. Copy constructor.
- List.copyOf considered deep. Elements are shared. Immutable elements.
- New field forgotten in copy(). Value is missing. Test for all fields.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Shallow or deep? | Shared references, example |
| Working | How do you copy in Java? | with method, copy constructor |
| Advanced | What is wrong with clone? | No constructor, shallow, Cloneable |
| Architect | "Duplicate" as a function? | Field by field, identity |

## LIST Remember
- Ask how deep.
- Immutable objects need no copy.
- Copy constructor instead of clone.
- New identity for the copy.
- Test which fields are taken over.

# Questions

## THEORY MEDIUM
Why is `Cloneable` considered a failed design, and what do you use instead?
ANSWER: The interface contains no method, so one cannot call `clone()` through it. The method is `protected` in `Object`, declares a checked exception and creates the object without a constructor, so checks are skipped. It copies shallowly, and `final` fields cannot be replaced by a deep copy afterwards. Instead: a copy constructor (`new Program(other)`), a static method, a method `copy()` of your own, or with records a `with` method.
WHY: The exception are arrays: `array.clone()` is short, returns the right type and is safe. For arrays of objects, however, it is shallow.

## MULTIPLE_CHOICE HARD
`int[][] a = {{1, 2}, {3, 4}}; int[][] b = a.clone(); b[0][0] = 9; b[1] = new int[] {7, 7};` What do `a[0][0]` and `a[1][0]` contain afterwards?
OPTIONS:
( ) 1 and 3
(*) 9 and 3
( ) 9 and 7
( ) 1 and 7
ANSWER: Only the outer array is copied. The rows are shared at first, so the change in `b[0][0]` also affects `a`. By contrast, `b[1] = ...` only replaces the reference in the copy.
WHY: For a deep copy: `Arrays.stream(a).map(int[]::clone).toArray(int[][]::new)`. This difference between "changing the content" and "replacing the reference" explains nearly all errors with shallow copies.

## CODE_OUTPUT MEDIUM
What is printed?
```java
import java.util.*;

public class Main {
    static class Seat {
        boolean taken;
        @Override public String toString() { return taken ? "X" : "o"; }
    }

    public static void main(String[] args) {
        List<Seat> hall = new ArrayList<>(List.of(new Seat(), new Seat()));
        List<Seat> copy = List.copyOf(hall);
        hall.get(0).taken = true;
        hall.add(new Seat());
        System.out.println(hall + " " + copy);
    }
}
```
ANSWER: `[X, o, o] [X, o]`. The copy is a list of its own, so the third seat is missing in it. But the elements are the same objects, and the changed state of the first is visible in both.
WHY: "Not modifiable" refers to the list and not to its contents. If `Seat` were a record, changing would mean replacing the element in `hall`, and the copy would remain unaffected.

## CODING HARD
Write shapes that can copy themselves without the caller knowing the type, and a registry that gives out copies of templates by name.
ANSWER: The interface requires `copy()`. Each class returns its own type and copies what is changeable. The registry stores a copy and gives out copies, so nobody can change the template.
WHY: `new Shape(other)` would lose the subtype. The return type may be more specific than in the interface (covariant), which saves casts. If the shapes were immutable records, the registry could give out the templates themselves, and the pattern would be unnecessary.
EXAMPLE:
```java
interface Shape { Shape copy(); }

class Label implements Shape {
    String text;
    Label(String text) { this.text = text; }
    @Override public Label copy() { return new Label(text); }
}

class Group implements Shape {
    final List<Shape> parts = new ArrayList<>();
    @Override public Group copy() {
        Group result = new Group();
        for (Shape part : parts) result.parts.add(part.copy());
        return result;
    }
}

class Templates {
    private final Map<String, Shape> byName = new HashMap<>();

    void store(String name, Shape template) { byName.put(name, template.copy()); }

    Shape create(String name) {
        Shape template = byName.get(name);
        if (template == null) throw new NoSuchElementException("no template " + name);
        return template.copy();
    }
}
```

## SCENARIO MEDIUM
Users can "duplicate" an event. Since then, there have been two complaints: a copied event was immediately visible to the public, and after deleting a picture in the copy it was also missing in the original. What are the causes, and what do you change?
ANSWER: The first is a business question that nobody asked: the status was copied too. The second is a shallow copy: both events refer to the same picture, and deleting removes the shared file.
- Go through all fields with the business: what is taken over (title, description), what is reset (status to draft, sales figures, publication date), what is new (id, address of the page).
- Pictures: either really copy the file, or share it and only delete it when no event refers to it any more. For large files, I prefer the second, with a table of the references.
- Write the method so that the decision is visible: a constructor call with all values instead of copying everything and correcting afterwards.
- Test: duplicate, change and delete in the copy, then check the original. Another test fails if a new field is added without a decision.
- Look for affected events and restore pictures from the backup.
WHY: Tools that copy all fields automatically make exactly the decision that has to be taken consciously here.
