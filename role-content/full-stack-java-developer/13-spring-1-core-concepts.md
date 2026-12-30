# Topic: Spring Framework and Spring Boot

# Lesson

## TEXT Big picture
Spring is the foundation of most Java servers. It takes over work that every application needs: creating objects and connecting them, accepting web requests, talking to databases, checking permissions, handling transactions. Spring Framework provides the building blocks. Spring Boot puts them together with sensible defaults, so that a service starts after a few minutes and not after days of configuration. The price is that much happens unseen. This topic shows what happens behind the annotations, so that you can use the comfort and still find errors.

## TEXT Level 1: Basics
Think of moving into a flat. Spring Framework is the building trade: electricity, water and heating can all be ordered singly. Spring Boot is the furnished flat: everything is connected, and you only change what you do not like.

You write the classes for your business, such as the rental of bikes. Spring creates them, connects them and calls them at the right moment. Our example in this topic is this bike rental.

## TABLE Key terms
| Term | Meaning | In the bike rental |
| Bean | Object managed by Spring | RentalService |
| Container | Creates and connects the beans | ApplicationContext |
| Dependency injection | Needed objects are passed in | Repository in the service |
| Auto-configuration | Defaults, depending on what is there | Connection pool |
| Starter | Bundle of matching libraries | starter-data-jpa |
| Proxy | Stand-in before a bean | @Transactional |
| Profile | Settings for an environment | prod |

## STEPS Level 2: Working knowledge
The way of a request through a typical service:
1. The built-in web server receives it, and Spring Security checks it.
2. The DispatcherServlet looks for the controller method for the path.
3. JSON becomes a Java object and is validated.
4. The controller calls a service. A proxy opens a transaction.
5. The service applies the rules of the business and uses repositories.
6. Hibernate turns this into SQL.
7. The result becomes JSON. Errors become uniform answers.
8. Along the way, times and errors are measured.

A good order for learning: core concepts, Boot basics, web, data, security, and then the rest.

## DIAGRAM Layers of a Spring Boot service
Browser -> Spring Security : request
Spring Security -> Controller : allowed
Controller -> Service : calls
Service -> Repository : in a transaction
Repository -> PostgreSQL : SQL
Service -> Kafka : event

## TEXT Level 3: Advanced
Three mechanisms explain nearly everything.

First, the container: at the start it reads descriptions of beans, creates them in the right order and passes them in. Most errors at the start mean: a bean is missing, there are two of them, or a setting is wrong.

Second, proxies: transactions, caching, security and asynchronous calls are placed in front of your bean. This is why they do not work if a method calls another one in the same class.

Third, conditions: auto-configuration looks at the classpath, settings and your own beans, and then decides. Your own bean normally wins.

Versions: Spring Boot 4 with Spring Framework 7 came out in November 2025. It needs at least Java 17, uses Jackson 3 and has divided auto-configuration into small modules. Many articles still describe version 3 or even 2. Always look at the version.

## CODE Production example
A small service with everything that matters in the core: constructor injection, a time source from outside, a clear rule, and no annotation in the logic itself. It can be tested without Spring, in milliseconds.
```java
interface RentalStore {
    boolean markRented(String bike, long customerId, Instant at);     // false: somebody was quicker
}

@Service
class RentalService {
    private final RentalStore store;
    private final Clock clock;

    RentalService(RentalStore store, Clock clock) {         // Spring passes both in
        this.store = store;
        this.clock = clock;
    }

    Instant rent(String bike, long customerId) {
        Instant now = clock.instant();
        if (!store.markRented(bike, customerId, now)) {
            throw new IllegalStateException("bike " + bike + " is not free");
        }
        return now;
    }
}

@Configuration
class TimeConfiguration {
    @Bean
    Clock clock() {
        return Clock.systemUTC();                           // a fixed clock in tests
    }
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Why is my bean missing? | Core concepts |
| Where does this setting come from? | Spring Boot basics |
| How do I build an endpoint? | Spring MVC and REST |
| Why so many queries? | Spring Data JPA, Hibernate |
| Who may do what? | Spring Security, Method security |
| How do I send events? | Messaging |
| How do I test this? | Testing with Spring Boot |
| What is going on in production? | Actuator, Observability with Micrometer |

## TEXT Level 4: Architect
Spring is a good default for business services in Java: many people know it, it is maintained and covers nearly everything. This has value beyond technology, for hiring and for running it for ten years.

Keep the business away from the framework all the same. If the rules of the rental are in plain classes, they survive a change of version, and tests remain fast.

Plan upgrades firmly. Free support for a minor version lasts about a year. Whoever upgrades in small steps every six months has little work; whoever waits four years has a project.

## TEXT A design decision
A team begins a new service. Option one: Spring Boot. Option two: Quarkus or Micronaut. Option three: only a small web library.

The team chooses option one, because 15 other services use it and operation, security and training are prepared for it. Option two would have advantages in start time and memory, important if instances often have to start within milliseconds. Option three would suit a tiny service, but logging, metrics and security would have to be put together by hand.

## LIST Common mistakes
- Copying annotations without knowing what they do. Riddles in operation. Understand the three mechanisms.
- Business rules in controllers or entities with framework code. Hard to test. Plain classes.
- Following articles for old versions. Does not compile or is unsafe. Check the version.
- Postponing upgrades for years. A project of months. Small steps.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Spring or Spring Boot? | Building blocks, defaults |
| Working | Describe the way of a request | Security, controller, service, repository |
| Advanced | Why does @Transactional sometimes not work? | Proxy, call within the class |
| Architect | Why Spring, and when not? | People, support, start time |

## LIST Remember
- The container creates and connects.
- Proxies stand in front of your beans.
- Auto-configuration gives way to your own.
- Business logic stays free of the framework.
- Always check which version is meant.

# Subtopic: Core concepts

# Lesson

## TEXT Big picture
At the heart of Spring is a container that creates your objects and connects them with each other. You describe what exists, and Spring takes care of the order, the connections and the end. It sounds small but changes how programs are built: classes no longer look for their helpers but receive them. That makes them exchangeable and testable. Everything else in Spring, from the web to security, is built on this core. Whoever understands it can read nearly every error message at the start.

## TEXT Level 1: Basics
Think of a theatre. The actors do not fetch their costumes and partners themselves. The stage management knows who is needed, prepares everything, and brings them together before the curtain rises. At the end, it sees to it that the lights are turned off.

The actors are your classes, called beans here. The stage management is the container. Our example: a rental service that needs a price calculator and a store.

## TABLE Key terms
| Term | Meaning | Small example |
| Bean | Object managed by the container | @Service class |
| Bean definition | Description of how it arises | Class, scope, dependencies |
| Component scan | Search for marked classes | From the main class downwards |
| Injection | Passing in what is needed | Constructor |
| Scope | How many objects there are | singleton |
| ApplicationContext | The container itself | SpringApplication.run returns it |

## STEPS Level 2: Working knowledge
What happens at the start:
1. Spring searches the packages from your main class downwards for @Component, @Service, @Repository, @Controller and @Configuration.
2. For each hit, it notes a bean definition. Nothing has been created yet.
3. Conditions are checked: does this bean apply here?
4. Then it creates the singletons in the order in which they need each other.
5. Constructor parameters are looked for by type.
6. Init methods run, and proxies are put in front.
7. The application is ready.
8. When stopping, destroy methods run in reverse order.

## DIAGRAM From the class to the bean
@Service class -> Bean definition : scan finds it
@Bean method -> Bean definition : is read
Bean definition -> Object : constructor, dependencies
Object -> Initialised object : @PostConstruct
Initialised object -> Proxy : if @Transactional
Proxy -> Other beans : is injected

## TEXT Level 3: Advanced
The separation between definition and object is the key. In between, Spring can still change the definitions; auto-configuration and placeholders for settings work in this phase. Only afterwards do objects arise. A BeanPostProcessor may then exchange each object, for example for a proxy.

Most start errors come from four causes. NoSuchBeanDefinitionException: nothing of this type, usually because the package is outside the scan or a condition did not apply. NoUniqueBeanDefinitionException: more than one. BeanCurrentlyInCreationException: a circle. And an exception in the constructor of a bean. The last line with "Caused by" usually names the real reason.

The container is needed only for connecting. After the start, your objects call each other directly or by the proxy.

## CODE Production example
A complete small container without a web server. The implementation is chosen in one place, the service knows only the interface. For a test, a different configuration is enough.
```java
interface PriceRule {
    long centsFor(int minutes);
}

record PerMinute(long cents) implements PriceRule {
    @Override
    public long centsFor(int minutes) {
        return Math.multiplyExact(cents, (long) minutes);
    }
}

record Billing(PriceRule rule) {
    String bill(int minutes) {
        return minutes + " min: " + rule.centsFor(minutes) + " cents";
    }
}

@Configuration
class BillingConfiguration {
    @Bean
    PriceRule priceRule() {
        return new PerMinute(15);
    }

    @Bean
    Billing billing(PriceRule rule) {          // the parameter is injected
        return new Billing(rule);
    }
}

class BillingDemo {
    static String run() {
        try (var context = new AnnotationConfigApplicationContext(BillingConfiguration.class)) {
            return context.getBean(Billing.class).bill(30);
        }
    }
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Why constructor injection? | Inversion of control and dependency injection |
| When is my init method called? | Bean lifecycle and scopes |
| @Component or @Bean? | Configuration: annotations and Java config |
| What does the container offer besides beans? | Application context |

## TEXT Level 4: Architect
The container is a tool for wiring, not an architecture. It connects everything with everything if you let it. Boundaries between modules have to come from you: package-private classes, few public interfaces, and tests that check forbidden dependencies, for example with Spring Modulith or ArchUnit.

A constructor with nine parameters is not a problem of Spring. It shows that the class has too many tasks.

Keep the configuration in few places. If beans are created in 60 configuration classes with conditions, nobody knows any more what is running in production.

## TEXT A design decision
An application has 200 beans and takes 40 seconds to start. Option one: lazy initialisation for all. Option two: measure and correct the slow beans. Option three: divide it into several services.

The team measures first, with the startup report of the Actuator. Two beans load reference data over the network and use 31 seconds. The loading is moved to the background, and the start takes 9 seconds. Option one would have moved the errors and waiting to the first request. Option three would have been a large effort for a small cause.

## LIST Common mistakes
- Main class in a subpackage. Beans are not found. Put it at the root.
- Creating objects with new and expecting injection. Fields are null. Let Spring create them.
- Reading only the first line of the start error. The cause is at the end. Last "Caused by".
- Heavy work in constructors. Slow start, unclear errors. Later or in the background.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a bean? | Object managed by the container |
| Working | How does Spring find your classes? | Component scan from the main class |
| Advanced | What happens between definition and object? | Post-processors, conditions, proxies |
| Architect | What does the container not solve? | Module boundaries, too large classes |

## LIST Remember
- Describe first, create afterwards.
- Injection by constructor.
- Singleton is the default.
- Proxies are the last step.
- The real cause is at the bottom of the message.

# Subtopic: Core concepts › Inversion of control and dependency injection

# Lesson

## TEXT Big picture
Normally, a class creates the objects it needs itself. So it is firmly tied to them: whoever wants to test the rental service gets the real database as well. Inversion of control turns this around: the class only says what it needs, and somebody from outside passes it in. Dependency injection is the most common form of this. The idea does not need Spring at all, it is simply a constructor with parameters. Spring only takes over the connecting when there are hundreds of classes.

## TEXT Level 1: Basics
Think of a drill. If the drill bit were welded on, you would need a new machine for each size. With a chuck, you put in what you need today.

The chuck is the constructor parameter with an interface as its type. The person who puts the bit in is Spring, or a test. Our example: a rental service that needs something to send messages. In production this is a mail service, in the test a list.

## TABLE Key terms
| Term | Meaning | Small example |
| Dependency | Something a class needs | Notifier in the service |
| Inversion of control | Someone else creates and calls | Container |
| Constructor injection | Passing in when creating | Final fields |
| Setter injection | Passing in afterwards | Rarely, optional |
| Field injection | Spring sets the private field | @Autowired on the field |
| @Primary, @Qualifier | Choosing with several candidates | @Qualifier("sms") |

## CODE First example
No Spring in sight: the service receives what it needs. In the test, a list takes the place of the mail server.
```java
interface Notifier {
    void send(String text);
}

class RentalService {
    private final Notifier notifier;

    RentalService(Notifier notifier) {
        this.notifier = notifier;
    }

    void finish(String bike) {
        notifier.send(bike + " returned");
    }
}

List<String> sent = new ArrayList<>();
new RentalService(sent::add).finish("B-7");
System.out.println(sent);                       // [B-7 returned]
```

## STEPS Level 2: Working knowledge
How it works with Spring:
1. Mark the class with @Service or @Component.
2. Declare what it needs as final fields and constructor parameters. With one constructor, @Autowired is not necessary.
3. Spring looks for a bean of the matching type.
4. If there is none, the start fails. That is good: the error is noticed at once.
5. If there are several: @Primary marks the default, @Qualifier chooses by name. Without both, the name of the parameter counts.
6. If you need all of them: List of the interface, or Map with the bean names as keys.
7. If it is optional: ObjectProvider or Optional.
8. Do not inject the ApplicationContext to fetch beans yourself.

## DIAGRAM Who knows whom
RentalService -> Notifier : knows only the interface
MailNotifier -> Notifier : implements
TestNotifier -> Notifier : implements
Spring container -> MailNotifier : creates
Spring container -> RentalService : creates, passes in
Unit test -> TestNotifier : passes in by hand

## TEXT Level 3: Advanced
Why the constructor and not the field? The object is complete as soon as it exists, fields can be final, a test needs no Spring, a missing dependency is noticed when compiling the test, and a circle is noticed at the start. With field injection, the nine dependencies also remain invisible.

Circles: A needs B and B needs A. With constructors, this is impossible, and Spring Boot has refused it for the other forms too since version 2.6. @Lazy at one of the two hides the symptom. Better: move the common part to a third class, or let one inform the other by an event.

Order in a List: @Order or Ordered. This is useful for chains of rules.

@Qualifier with a text breaks silently when a bean is renamed. An annotation of your own that itself carries @Qualifier is checked by the compiler.

Generic types take part in the selection: Converter of Bike and Converter of Customer are distinguished.

@Fallback, since Spring 6.2, is the opposite of @Primary: use this bean only if there is no other.

Dependency injection, dependency inversion and inversion of control are often mixed up. Inversion of control: the framework calls you. Injection: dependencies are passed in. Dependency inversion is a design principle: the business defines the interface, and technology follows it.

## CODE Production example
Choosing a way of sending by the wish of the customer. All implementations are injected as a list, and a new one only needs a new class. This is better than a switch that has to be changed each time. Missing and duplicate channels are noticed at the start.
```java
enum Channel { MAIL, SMS }

interface Sender {
    Channel channel();

    void send(String to, String text);
}

@Service
class Notifications {
    private final Map<Channel, Sender> senders = new EnumMap<>(Channel.class);

    Notifications(List<Sender> all) {                       // every bean of this type
        for (Sender sender : all) {
            if (senders.put(sender.channel(), sender) != null) {
                throw new IllegalStateException("two senders for " + sender.channel());
            }
        }
        for (Channel channel : Channel.values()) {
            if (!senders.containsKey(channel)) {
                throw new IllegalStateException("no sender for " + channel);
            }
        }
    }

    void send(Channel channel, String to, String text) {
        senders.get(channel).send(to, text);
    }
}
```

## TABLE This or that
| Aspect | Constructor | Setter | Field |
| Final fields | Yes | No | No |
| Test without Spring | Simple | Possible | Only by reflection |
| Missing dependency | Start fails | Late, null | Start fails |
| Many dependencies visible | Yes | Hardly | No |
| Choose when | Always | Really optional | Only in test classes |

## TEXT Level 4: Architect
Injection makes exchange possible, but not every class needs an interface. An interface with exactly one implementation that never changes is only additional text. Worthwhile places are borders: database, foreign systems, time, chance.

Direction matters more than technique. The interface RentalStore belongs in the package of the business, and the JPA class implements it. So the business does not depend on the database.

A constructor with more than about five parameters is an invitation to divide the class.

## TEXT A design decision
Payments run by a new provider for one country. Option one: if statements in the service. Option two: an interface with two implementations, chosen by the country. Option three: a separate service for payments.

The team chooses option two: the interface belongs to the business, each provider is a class with its own tests, and the choice is made by a map at one point. Option three will become interesting if other teams need payments as well or if security rules demand a separation.

## LIST Common mistakes
- Field injection in production code. Hidden, hard to test. Constructor.
- new MailNotifier() in the service. Tied firmly. Pass it in.
- @Lazy against a circle. Only hidden. Divide differently.
- An interface for every class. Noise. Only at borders.
- context.getBean in the business code. Hidden dependency. Injection.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is dependency injection? | Passed in from outside, testable |
| Working | Which kind do you use? | Constructor, reasons |
| Advanced | What happens with two candidates? | @Primary, @Qualifier, parameter name, list |
| Architect | Who owns the interface? | The business, direction of dependencies |

## LIST Remember
- Say what you need, do not fetch it.
- Constructor and final.
- It also works without Spring.
- A list gives you all implementations.
- Interfaces at the borders.
- Many parameters mean: divide.

# Questions

## THEORY MEDIUM
Why is constructor injection preferred to field injection?
ANSWER: With a constructor, the object is complete and usable from the beginning, and the fields can be `final`. In a unit test, I simply call `new RentalService(fake)`, without Spring and without reflection. If a new dependency is added, the test no longer compiles, so I notice it. The constructor also shows honestly how much a class needs; with nine parameters, everybody sees the problem. Circular dependencies are noticed at the start. With `@Autowired` on private fields, all this is missing: the class can be created with `new` in an unusable state, and the error is a `NullPointerException` later.
WHY: In test classes, `@Autowired` on fields is common and harmless, since JUnit creates the object and nobody else uses it.

## THEORY HARD
What is the difference between inversion of control, dependency injection and the dependency inversion principle?
ANSWER: Inversion of control is the general idea: not my code calls the framework, but the framework calls my code, for example a controller method. Dependency injection is a special case of it: not the class obtains its helpers, but they are passed in. The dependency inversion principle is a rule for design: business code should not depend on technical details; both should depend on an interface that belongs to the business. One can use injection and violate the principle, for example if a service has a class `PostgresRentalDao` injected.
WHY: Spring gives you the first two for free. The third is your own work: the question is in which package the interface stands.

## MULTIPLE_CHOICE MEDIUM
There are two beans of the type `Sender`, `mailSender` and `smsSender`, without `@Primary`. A constructor declares the parameter `Sender smsSender`. What happens?
OPTIONS:
( ) The start fails, because the type is not unique
(*) `smsSender` is injected, because the parameter name matches
( ) `mailSender` is injected, because it comes first in the alphabet
( ) `null` is injected, because Spring cannot decide
ANSWER: If several beans match by type and neither `@Primary` nor `@Qualifier` decides, Spring compares the name of the parameter with the bean names.
WHY: This is convenient but fragile: whoever renames the parameter changes the behaviour or gets a `NoUniqueBeanDefinitionException`. `@Qualifier` says openly what is meant. The names of parameters are only available when compiling with `-parameters`; the Spring Boot plugins set this.

## MULTIPLE_CHOICE HARD
Two beans need each other by constructor. What does a Spring Boot 4 application do at the start?
OPTIONS:
( ) It creates both with empty fields and fills them later
( ) It starts and throws an error at the first use
( ) It starts if `@Primary` is set on one of the two
(*) It stops with a message that shows the circle
ANSWER: For a constructor, the other object would have to exist already, which is impossible for both. Spring Boot reports the circle and draws it in the message.
WHY: `spring.main.allow-circular-references=true` only helps with setter and field injection, not with constructors. The real solution is a different division: a third class, or an event instead of a call back.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;

public class Main {
    interface Rule { String name(); }
    record Box(List<Rule> rules, Map<String, Rule> byName, Rule one) {}

    @Bean @Order(2) Rule night() { return () -> "N"; }
    @Bean @Order(1) @Primary Rule day() { return () -> "D"; }
    @Bean Box box(List<Rule> rules, Map<String, Rule> byName, Rule one) {
        return new Box(rules, byName, one);
    }

    public static void main(String[] args) {
        try (var ctx = new AnnotationConfigApplicationContext(Main.class)) {
            Box box = ctx.getBean(Box.class);
            System.out.println(box.rules().stream().map(Rule::name).toList());
            System.out.println(new TreeSet<>(box.byName().keySet()) + " " + box.one().name());
        }
    }
}
```
ANSWER: It prints `[D, N]` and `[day, night] D`. A `List` receives all beans of the type, sorted by `@Order`. A `Map` receives them with the bean names as keys, here the names of the methods. For a single parameter, `@Primary` decides.
WHY: `@Order` only affects the order in the list, not which bean is chosen singly nor the order in which they are created.

## CODING MEDIUM
Write a service `Checkout` that applies all beans of the type `Discount` one after another to a price. The price must never become negative. Show how to test it without Spring.
ANSWER: The constructor takes a `List<Discount>`; Spring fills it with all beans in the order of `@Order`. The limit at zero is in one place. The test creates the object with `new`.
WHY: An empty list is refused by Spring at the start, as no bean is found. If "no discounts" is allowed, one uses `ObjectProvider<Discount>` with `orderedStream()`. The order matters: first 10 percent and then 100 cents gives something different from the reverse.
EXAMPLE:
```java
interface Discount {
    long apply(long cents);
}

@Service
class Checkout {
    private final List<Discount> discounts;

    Checkout(List<Discount> discounts) {
        this.discounts = List.copyOf(discounts);
    }

    long total(long cents) {
        long price = cents;
        for (Discount discount : discounts) {
            price = Math.max(0, discount.apply(price));
        }
        return price;
    }
}

class CheckoutTest {
    static void appliesInOrder() {
        Checkout checkout = new Checkout(List.of(cents -> cents * 90 / 100, cents -> cents - 100));
        if (checkout.total(1_000) != 800 || checkout.total(50) != 0) {
            throw new AssertionError("wrong total");
        }
    }
}
```

## SCENARIO MEDIUM
A class `OrderService` has 14 fields with `@Autowired` and 1,800 lines. Its tests start the whole application and take 9 minutes. You have two weeks. How do you proceed?
ANSWER: Not a rewrite but small steps. First I change to constructor injection; the development environment can do that automatically. Now the 14 parameters are visible, and tests can create the class with `new`. Then I look at which methods use which dependencies. Usually groups appear: price calculation needs three of them, notification two. I take out the group with the clearest border as a class of its own, move the tests along and run them without Spring. That is repeated, one group per commit, and after each one the application can be delivered. Two or three tests with the complete context remain for the interplay. Notifications could be triggered by an event, so that the service no longer needs to know them. At the end of two weeks, I report what was gained: the number of parameters, the duration of the tests, and what remains.
WHY: The change to the constructor alone improves nothing for the user. But it makes the problem visible and the further steps safe, which is why it comes first.

# Subtopic: Core concepts › Bean lifecycle and scopes

# Lesson

## TEXT Big picture
A bean has a life: it is created, connected, initialised, used and at the end tidied up. Spring offers places in each phase at which you can hook in, for example to check a connection or to finish running work. The scope determines how many objects there are: one for the whole application, one per request, or a new one each time. Most problems come from two misunderstandings: state in a singleton that all users share, and code that runs too early.

## TEXT Level 1: Basics
Think of an employee. Hired (constructor), given tools and colleagues (injection), first-day training (init), daily work, handing over on the last day (destroy).

The scope is the question of how many of them there are. A singleton is the one caretaker of the building, whom all talk to. Request scope is a guide who accompanies exactly one visitor. If the caretaker remembers something about a visitor, he may confuse it with the next one. Our example: a price service and the shopping basket of a customer.

## TABLE Key terms
| Term | Meaning | Small example |
| @PostConstruct | Runs after injection | Check settings |
| @PreDestroy | Runs before the end | Finish work |
| singleton | One per container, default | Services |
| prototype | A new one at each request to the container | Rarely |
| request, session | One per web request, session | Logged-in user |
| BeanPostProcessor | Changes each bean | Creates proxies |
| SmartLifecycle | Start and stop in order | Consumer of a queue |

## CODE First example
The order becomes visible. In the constructor of a class with field injection, the field would still be empty; after injection, everything is there.
```java
class Station implements AutoCloseable {
    Station() {
        System.out.println("1 constructor");
    }

    @PostConstruct
    void open() {
        System.out.println("2 ready");
    }

    @Override
    public void close() {
        System.out.println("4 closed");
    }
}

try (var context = new AnnotationConfigApplicationContext(Station.class)) {
    System.out.println("3 " + (context.getBean(Station.class) == context.getBean(Station.class)));
}
// 1 constructor, 2 ready, 3 true, 4 closed
```

## STEPS Level 2: Working knowledge
Phases and what belongs in them:
1. Constructor: only store what is passed in.
2. @PostConstruct: check settings, prepare small things. Fail if something is wrong.
3. Work that needs the entire application: an @EventListener for ApplicationReadyEvent. Then all beans and the web server are ready.
4. @PreDestroy: finish or give back. It must be quick.
5. For @Bean methods, Spring calls a public close or shutdown by itself.

Choosing the scope:
6. Singleton for nearly everything. Then: no changeable fields with data of a request.
7. Request scope for data that belongs to a request, such as the client, if passing it as a parameter would be too much.
8. Prototype hardly ever. A normal new or a factory is usually clearer.

## DIAGRAM Life of a bean
Constructor -> Injection of fields : if any
Injection of fields -> @PostConstruct : init
@PostConstruct -> Proxy created : post-processor
Proxy created -> In use : until the stop
In use -> @PreDestroy : container closes
@PreDestroy -> Gone : garbage collector

## TEXT Level 3: Advanced
In @PostConstruct, the proxy does not exist yet. A method with @Transactional that is called there runs without a transaction. Therefore move such work to ApplicationReadyEvent.

The complete order when initialising: @PostConstruct, then afterPropertiesSet of InitializingBean, then the initMethod of @Bean. When destroying: @PreDestroy, destroy of DisposableBean, destroyMethod.

A short-lived bean in a long-lived one: a singleton is injected once. If it receives a prototype, it keeps this one object for ever. Ways out: ObjectProvider with getObject at each use, or a scoped proxy, as @RequestScope does automatically: what is injected is a stand-in that looks for the right object at each call. Outside a request, for example in an @Async method, it throws an exception.

Prototype beans are created by Spring but not tidied up. @PreDestroy never runs for them.

Destroying takes place in reverse order of the dependencies: first the one who uses something, then the one used. @DependsOn sets an order where there is no direct dependency.

When the platform sends the stop signal, Spring Boot first ends accepting new requests and waits for running ones, by default up to 30 seconds. This orderly stop has been the default since version 3.4. With kill -9, nothing of this runs. So never rely on @PreDestroy for important data.

A singleton is one per container and not one per JVM, and certainly not one per cluster.

## CODE Production example
A worker in the background that starts after everything is ready and stops in an orderly way. SmartLifecycle is better than @PostConstruct with a thread: work only begins when the application is running, and at the stop it ends before the database connection is closed.
```java
@Component
class ReceiptWorker implements SmartLifecycle {
    private final BlockingQueue<Runnable> jobs = new LinkedBlockingQueue<>(1_000);
    private volatile Thread worker;

    boolean submit(Runnable job) {
        return jobs.offer(job);                              // false: full, the caller decides
    }

    @Override
    public void start() {
        worker = Thread.ofPlatform().name("receipt-worker").start(() -> {
            try {
                while (true) {
                    run(jobs.take());
                }
            } catch (InterruptedException e) {
                for (Runnable job = jobs.poll(); job != null; job = jobs.poll()) {
                    run(job);                                // finish what was accepted
                }
            }
        });
    }

    private static void run(Runnable job) {
        try {
            job.run();
        } catch (RuntimeException e) {
            System.getLogger("receipts").log(System.Logger.Level.ERROR, "receipt failed", e);
        }
    }

    @Override
    public void stop() {
        Thread current = worker;
        worker = null;
        if (current != null) {
            current.interrupt();
            try {
                current.join(Duration.ofSeconds(10));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public boolean isRunning() {
        return worker != null;
    }
}
```

## TABLE This or that
| Moment | Everything ready? | Transactions work? | Choose when |
| Constructor | No | No | Store dependencies |
| @PostConstruct | Own bean | No | Check settings |
| ApplicationReadyEvent | Yes | Yes | Load data, first run |
| SmartLifecycle | Yes | Yes | Start and stop workers |
| @PreDestroy | Still | Partly | Give back resources |

## TEXT Level 4: Architect
Services should be able to stop and start at any time, since platforms move them, scale them and replace them. The lifecycle is therefore not a detail: how long does the start take, when does the instance report that it is ready, how long may stopping take? The time limit of the platform must be longer than that of Spring.

State does not belong in beans. If a singleton remembers something about a user, it no longer works with a second instance.

Tasks that must run exactly once, such as preparing data, do not belong in the start of each instance.

## TEXT A design decision
Reference data for 3 million addresses is needed. Loading takes 50 seconds. Option one: in @PostConstruct. Option two: after the start in the background, with "not ready" until then. Option three: load on demand with a cache.

The team chooses option two: the service starts quickly, the platform sends requests only when it is ready, and an error in loading does not kill it immediately. With option one, the platform would have restarted it because of the time limit, in a loop. Option three would be better if only few addresses were ever needed.

## LIST Common mistakes
- Fields with user data in a singleton. Data of others appears. Parameters or request scope.
- Calling @Transactional in @PostConstruct. No transaction. ApplicationReadyEvent.
- Prototype in a singleton. Always the same object. ObjectProvider.
- Important writing in @PreDestroy. Does not run after a crash. Save immediately.
- Long work at the start. Restart in a loop. In the background.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the default scope? | Singleton, one per container |
| Working | What is @PostConstruct for? | After injection, checking |
| Advanced | How does a request bean get into a singleton? | Scoped proxy |
| Architect | How does a service stop cleanly? | Orderly stop, time limits, readiness |

## LIST Remember
- Constructor stores, init checks, ready works.
- Singletons have no user data.
- The proxy comes last.
- Prototypes are never tidied up by Spring.
- Stopping belongs to the design.

# Questions

## THEORY MEDIUM
Is a singleton bean safe for several threads? What do you have to watch out for?
ANSWER: Spring only guarantees that there is one object per container. All requests use it at the same time, from different threads. It is safe if it has no changeable state: `final` fields with other beans, and everything about a request in parameters and local variables. A field such as `private Customer currentCustomer` would be overwritten by every request, and a user could see the data of another. If state is really necessary, for example a counter, it needs safe classes such as `AtomicLong` or `ConcurrentHashMap`.
WHY: Such an error never appears in the test with one user. In production, it is a data protection incident. This is why changeable fields in services should be noticed in every review.

## THEORY HARD
A method with `@Transactional` is called from `@PostConstruct` of the same bean, and changes are not rolled back in the event of an error. Name the two reasons.
ANSWER: First, the proxy that opens the transaction is only put in front of the bean after initialisation; during `@PostConstruct`, it does not exist yet. Second, the call goes to `this` and would bypass the proxy even later. In addition, other parts of the application are perhaps not ready. The solution: move the work to a method of another bean and trigger it by `@EventListener(ApplicationReadyEvent.class)`. Alternatively, open the transaction explicitly with `TransactionTemplate`.
WHY: The same thing applies to `@Async`, `@Cacheable` and `@PreAuthorize`, because all of them work with proxies. No error message appears; the annotation simply has no effect.

## MULTIPLE_CHOICE HARD
A singleton has a prototype bean injected by constructor and uses it in each call. How many prototype objects does it use?
OPTIONS:
(*) Always the same one, because injection takes place once
( ) A new one per call, because the scope is prototype
( ) A new one per web request, because of the proxy
( ) None, because the start fails with this combination
ANSWER: The singleton is created once, and its constructor runs once. The object it receives there remains.
WHY: `ObjectProvider<Report>` with `getObject()` per use gives a new one each time. Often the more honest solution is to create the object by `new` or a factory, since a prototype hardly uses the container.

## MULTIPLE_CHOICE MEDIUM
Which is the best place for a task that needs the finished application, with database and transactions, right after the start?
OPTIONS:
( ) The constructor of the service
( ) A method with `@PostConstruct`
(*) An `@EventListener` for `ApplicationReadyEvent`
( ) A `static` block in the main class
ANSWER: At `ApplicationReadyEvent`, all beans have been created, the proxies are in place, and the web server is running.
WHY: `ApplicationRunner` and `CommandLineRunner` run shortly before it and are also suitable; the application is only regarded as ready to receive requests after them. If several instances are running, each does the work; for "exactly once", one needs a lock in the database.

## CODE_OUTPUT HARD
What does this program print?
```java
import jakarta.annotation.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.*;

public class Main {
    static int made;

    static class Ticket {
        final int no = ++made;
        @PreDestroy void end() { System.out.println("end ticket"); }
    }

    record Desk(Ticket fixed, ObjectProvider<Ticket> fresh) {
        @PreDestroy void end() { System.out.println("end desk"); }
    }

    @Bean @Scope("prototype") Ticket ticket() { return new Ticket(); }
    @Bean Desk desk(Ticket t, ObjectProvider<Ticket> p) { return new Desk(t, p); }

    public static void main(String[] args) {
        try (var ctx = new AnnotationConfigApplicationContext(Main.class)) {
            Desk d = ctx.getBean(Desk.class);
            System.out.println(d.fixed().no + " " + d.fixed().no);
            System.out.println(d.fresh().getObject().no + " " + d.fresh().getObject().no);
        }
    }
}
```
ANSWER: It prints `1 1`, `2 3` and `end desk`. The ticket passed in by constructor remains the same. The provider asks the container each time and gets a new one. When closing, only the singleton is tidied up; "end ticket" never appears.
WHY: Whoever uses prototype beans with open resources must close them. This is a frequent and quiet cause of leaks.

## CODING MEDIUM
Write a component that checks at the start whether the export folder exists and is writable, and otherwise stops the application with a clear message.
ANSWER: The check stands in `@PostConstruct`. An exception there prevents the start, and the message names the setting and the value. That is better than failing at the first export at night.
WHY: The principle is called "fail fast": an error in the configuration should be noticed when delivering, as long as the old version is still running. For things that may temporarily fail, such as a foreign system, this would be wrong; there, the service should start and report the state.
EXAMPLE:
```java
@Component
class ExportFolder {
    private final Path folder;

    ExportFolder(@Value("${export.folder}") Path folder) {
        this.folder = folder;
    }

    @PostConstruct
    void check() {
        if (!Files.isDirectory(folder) || !Files.isWritable(folder)) {
            throw new IllegalStateException(
                    "export.folder must be a writable folder, but is: " + folder.toAbsolutePath());
        }
    }

    Path file(String name) {
        return folder.resolve(name);
    }
}
```

## SCENARIO HARD
Customers report that they occasionally see the name of another customer in the confirmation. In the code, you find a `@Service` with the field `private Customer customer;`, which is set at the beginning of `confirm()` and read at the end. What do you do, in which order?
ANSWER: This is a data protection incident, so first stop the damage and inform: switch off the function or roll back, and tell the person responsible for data protection, since time limits for reporting may apply. The cause: the service exists only once, all requests share the field. Between setting and reading, another request overwrites it. The correction is small: `customer` becomes a parameter or a local variable, and the field disappears. `synchronized` would hide the error and slow everything down. A test proves it: two threads with different customers and a pause in between; it fails before and is green afterwards. Then I search all singletons for changeable fields; a rule in ArchUnit that only permits `final` fields in `@Service` classes prevents a repetition. From the logs I determine which confirmations could have been affected.
WHY: The error lies dormant as long as there is little traffic and becomes more frequent with success. Hence "it has never happened before" is no argument.

# Subtopic: Core concepts › Configuration: annotations and Java config

# Lesson

## TEXT Big picture
Spring must know which beans exist. There are two ways of telling it: a marker on your own class, such as @Service, or a method in a configuration class that creates the object, with @Bean. The first is short and right for your own classes. The second is necessary for classes from libraries and useful if creating them needs decisions. In the past, long XML files did this. You will find them in old projects, but there is no reason to write new ones.

## TEXT Level 1: Basics
Think of a party. Friends put a name badge on themselves: "I am coming" (@Component). For the band, which you hire from outside, you write an entry in the plan: who it is, when they come, what they need (@Bean).

You cannot stick a badge on the band, because it does not belong to you. In the same way, you cannot write @Service on a class from a library. Our example: an own rental service and a foreign HTTP client.

## TABLE Key terms
| Annotation | Meaning | Where |
| @Component | General marker for a bean | Own class |
| @Service, @Repository, @Controller | The same with a role | Own class |
| @Configuration | Class with bean methods | Configuration |
| @Bean | The return value becomes a bean | Method |
| @Import | Add another configuration | Configuration |
| @ConditionalOnProperty | Only with this setting | Bean, configuration |
| @Profile | Only in this environment | Bean, configuration |

## CODE First example
The clock belongs to the JDK, so it needs a @Bean method. The own class only needs a marker.
```java
@Component
class Greeting {
    private final Clock clock;

    Greeting(Clock clock) {
        this.clock = clock;
    }

    String text() {
        return clock.instant().atZone(ZoneOffset.UTC).getHour() < 12 ? "Good morning" : "Good day";
    }
}

@Configuration
class AppConfiguration {
    @Bean
    Clock clock() {
        return Clock.fixed(Instant.parse("2026-05-01T08:00:00Z"), ZoneOffset.UTC);
    }
}

try (var context = new AnnotationConfigApplicationContext(AppConfiguration.class, Greeting.class)) {
    System.out.println(context.getBean(Greeting.class).text());     // Good morning
}
```

## STEPS Level 2: Working knowledge
Which way for what:
1. Own class, one obvious kind of creation: @Service, @Repository, @RestController or @Component.
2. Class from a library: @Bean.
3. Several objects of the same class, such as two HTTP clients: @Bean with different names.
4. Creation with a condition: @Bean with @ConditionalOnProperty.

Good habits:
5. One configuration class per subject: HttpConfiguration, SecurityConfiguration.
6. Pass dependencies as parameters of the @Bean method.
7. Return the most exact useful type, so that conditions and injection can see it.
8. Set proxyBeanMethods = false if no @Bean method calls another.
9. Make configuration classes package-private.

## DIAGRAM Two ways to a bean
Own class with @Service -> Component scan : found
Component scan -> Container : definition
@Configuration class -> @Bean method : read
@Bean method -> Container : definition
Condition -> @Bean method : applies or not
Container -> Bean : creates

## TEXT Level 3: Advanced
@Configuration classes get a subclass created at runtime. So a call from one @Bean method to another returns the bean from the container and not a new object. If @Bean methods stand in a normal @Component, this "lite mode" does not do that: each call creates a new object. With proxyBeanMethods = false, you switch off the subclass deliberately; then only use parameters. This saves start time and is needed for native programs.

@Repository does more than mark: exceptions of the database are translated into the DataAccessException family of Spring.

Static @Bean methods are necessary for BeanFactoryPostProcessor, since these are needed before the configuration class itself exists.

The order of evaluation matters for conditions. @ConditionalOnMissingBean is only reliable in auto-configurations, because these are processed after your own beans. In a normal configuration, the result depends on the order of reading.

Two beans with the same name: Spring Boot refuses this at the start.

Since Spring Framework 7, a BeanRegistrar can register beans with normal code, for example in a loop over a list from the settings. Before this, one needed deeper hooks.

@ComponentScan with broad packages finds more than you want, including configurations meant only for tests. @SpringBootApplication scans from its own package downwards; leave it at that.

## CODE Production example
Two HTTP clients for two partners, each with time limits. It is better than one common client: each partner has its own address and limits, and nobody can forget them, because the client without limits is not even available as a bean.
```java
@Configuration(proxyBeanMethods = false)
class PartnerConfiguration {

    @Bean
    RestClient paymentClient(@Value("${partner.payment.url}") String url) {
        return client(url, Duration.ofSeconds(1), Duration.ofSeconds(5));
    }

    @Bean
    RestClient weatherClient(@Value("${partner.weather.url}") String url) {
        return client(url, Duration.ofMillis(300), Duration.ofMillis(500));     // only nice to have
    }

    private static RestClient client(String url, Duration connect, Duration read) {
        var http = java.net.http.HttpClient.newBuilder().connectTimeout(connect).build();
        var requests = new org.springframework.http.client.JdkClientHttpRequestFactory(http);
        requests.setReadTimeout(read);
        return RestClient.builder().baseUrl(url).requestFactory(requests).build();
    }
}

@Service
class PaymentGateway {
    private final RestClient client;

    PaymentGateway(@Qualifier("paymentClient") RestClient client) {
        this.client = client;
    }
}
```

## TABLE This or that
| Aspect | @Component and relatives | @Bean | XML |
| Own classes | Yes | Yes | Yes |
| Library classes | No | Yes | Yes |
| Where do I see it? | On the class | In one place | Separate file |
| Logic when creating | Hardly | Yes | No |
| Choose when | Default for own classes | Libraries, variants | Only old projects |

## TEXT Level 4: Architect
The configuration is the plan of your application. New people should be able to read there which systems it is connected to. If this is spread over 40 places, the overview is lost.

Libraries within the company should bring auto-configuration with conditions and not demand a @ComponentScan of their packages. Otherwise the users are tied to the inside.

Conditions are branches in the plan. Each doubles the number of possible applications, of which only one is tested. Use them sparingly, and test each variant that really occurs.

## TEXT A design decision
In development, no real SMS should be sent. Option one: an if in the service. Option two: @Profile("!prod") for a stand-in. Option three: a setting sms.mode=real or log, with @ConditionalOnProperty.

The team chooses option three. The setting says what is meant, and in the test environment one can also send real messages for once without pretending to be production. If the setting is missing, the start fails, so nobody sends or swallows messages by accident. Option two ties two different questions, "where am I?" and "should I send?", together.

## LIST Common mistakes
- Calling @Bean methods of a @Component from each other. Two objects. @Configuration or parameters.
- @ComponentScan across everything. Unwanted beans. Leave the default.
- @ConditionalOnMissingBean in normal configurations. Depends on the order. Only in auto-configuration.
- Everything in one large configuration. Nobody finds anything. One per subject.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | @Component or @Bean? | Own class, foreign class |
| Working | What does @Repository do in addition? | Translates exceptions |
| Advanced | What does proxyBeanMethods do? | Subclass, calls return the bean |
| Architect | How do you offer a library? | Auto-configuration with conditions |

## LIST Remember
- Own: marker. Foreign: method.
- Pass dependencies as parameters.
- One configuration per subject.
- Settings that say what is meant.
- Every condition needs a test.

# Questions

## THEORY MEDIUM
When do you use `@Bean` instead of `@Component`? Give three cases.
ANSWER: First, for classes that I cannot change, such as `Clock`, `RestClient` or a client of a library. Second, if I need several objects of the same class with different settings, such as one HTTP client per partner. Third, if creating needs a decision or several steps, for example choosing an implementation by a setting. For all other classes of my own, `@Service` or `@Component` is shorter, and whoever opens the class sees immediately that it is a bean.
WHY: One can also have plain classes without any Spring annotation and register all of them by `@Bean`. Some teams do this for the business core so that it does not know Spring at all. The price is more configuration.

## MULTIPLE_CHOICE HARD
Two `@Bean` methods stand in a class with `@Component` instead of `@Configuration`. One calls the other directly: `new Service(client())`. What is the result?
OPTIONS:
( ) The same `client` object everywhere, as with `@Configuration`
( ) The start fails, because `@Bean` is forbidden there
( ) `null`, because the method is only run by the container
(*) A second `client` object that is not a bean
ANSWER: Without the subclass created by `@Configuration`, it is a normal Java call, and this creates a new object. The container knows only its own one.
WHY: With a connection pool, this would mean two pools, of which one is never closed. If the dependency is passed as a parameter, `service(Client client)`, the result is right in every mode.

## CODE_OUTPUT HARD
What does this program print?
```java
import org.springframework.context.annotation.*;

public class Main {
    static int count;
    static class Engine { final int no = ++count; }
    record Bike(Engine engine) {}

    @Configuration
    static class Full {
        @Bean Engine engine() { return new Engine(); }
        @Bean Bike bike() { return new Bike(engine()); }
    }

    @Configuration(proxyBeanMethods = false)
    static class Light {
        @Bean Engine engine() { return new Engine(); }
        @Bean Bike bike() { return new Bike(engine()); }
    }

    static void show(Class<?> type) {
        count = 0;
        try (var ctx = new AnnotationConfigApplicationContext(type)) {
            System.out.println(count + " " + (ctx.getBean(Bike.class).engine() == ctx.getBean(Engine.class))
                    + " " + (ctx.getBean(type).getClass() == type));
        }
    }

    public static void main(String[] args) {
        show(Full.class);
        show(Light.class);
    }
}
```
ANSWER: It prints `1 true false` and `2 false true`. With the full configuration, Spring creates a subclass, and the call `engine()` returns the bean. Without it, the call is a normal one and creates a second object.
WHY: The last value shows the subclass: the configuration object has a different class from the one written. With `Bike bike(Engine engine)`, both variants would give `1 true`.

## CODING HARD
Write a configuration that creates either a `RealSms` or a `LogSms` as an `SmsSender`, depending on the setting `sms.mode` (`real` or `log`). If the setting is missing or wrong, the application must not start.
ANSWER: Two `@Bean` methods with `@ConditionalOnProperty` and `havingValue`. If neither applies, there is no `SmsSender`, and whoever needs it causes the start to fail. So that the message is understandable, a further bean checks the setting explicitly.
WHY: With `matchIfMissing = true` for `log`, one would swallow messages in production without noticing if the setting is forgotten. Here, an error at the start is the better behaviour. An alternative is an enum in a `@ConfigurationProperties` record with `@NotNull`, and one `@Bean` method with a `switch`.
EXAMPLE:
```java
interface SmsSender {
    void send(String number, String text);
}

record RealSms() implements SmsSender {
    @Override
    public void send(String number, String text) { /* calls the provider */ }
}

record LogSms() implements SmsSender {
    @Override
    public void send(String number, String text) {
        System.getLogger("sms").log(System.Logger.Level.INFO, "not sent, only logged");
    }
}

@Configuration(proxyBeanMethods = false)
class SmsConfiguration {
    SmsConfiguration(@Value("${sms.mode:}") String mode) {
        if (!Set.of("real", "log").contains(mode)) {
            throw new IllegalStateException("sms.mode must be 'real' or 'log', but is '" + mode + "'");
        }
    }

    @Bean
    @ConditionalOnProperty(name = "sms.mode", havingValue = "real")
    SmsSender realSms() {
        return new RealSms();
    }

    @Bean
    @ConditionalOnProperty(name = "sms.mode", havingValue = "log")
    SmsSender logSms() {
        return new LogSms();
    }
}
```

## SCENARIO MEDIUM
A company library contains useful beans. Each service has to write `@ComponentScan({"com.shop.orders", "com.company.common"})`. After an update of the library, three services no longer start, because an additional `ObjectMapper` bean collides. How would you rebuild the library?
ANSWER: With the scan, each service takes everything that is in the package, including things that were only added later. I would turn it into an auto-configuration: a class with `@AutoConfiguration`, entered in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`. Each bean gets conditions: `@ConditionalOnMissingBean`, so that the service can set its own, and `@ConditionalOnProperty` for things that not everyone wants. The library does not define general types such as an `ObjectMapper` at all, or only under its own name for its own use. The services then remove the scan. Tests with `ApplicationContextRunner` check the variants: with and without an own bean. For the transition, I offer both ways in one version and announce the end of the old one.
WHY: The principle is: a library makes suggestions, the application decides. With the scan, it was the other way round.

# Subtopic: Core concepts › Application context

# Lesson

## TEXT Big picture
The ApplicationContext is the container that contains all beans. But it can do more: it passes on events between beans, resolves settings, loads files, translates texts and manages the start and end. You seldom work with it directly. But it appears in every start, in every test and in many error messages. Whoever knows what it does and when can read start problems, make tests faster and use events to separate parts of an application from each other.

## TEXT Level 1: Basics
Think of the reception of a hotel. It knows all rooms and guests (beans), passes on messages ("the taxi is here": events), knows the house rules (settings) and has brochures in several languages (texts).

Guests do not constantly run to the reception to ask for others. They were introduced on arrival. In the same way, your beans should get their partners by injection and not ask the context. Our example: when a rental ends, several parts want to know about it.

## TABLE Key terms
| Term | Meaning | Small example |
| BeanFactory | Simple core of the container | getBean |
| ApplicationContext | Core plus events, settings, texts | SpringApplication.run |
| Environment | Settings and profiles | getProperty |
| Event | Message within the application | RentalEnded |
| @EventListener | Receiver | Method with the event as parameter |
| Refresh | Build everything up | At the start |
| Context cache | Tests share a context | Same configuration |

## CODE First example
The sender does not know who is listening. By default, listeners run immediately and in the same thread.
```java
record RentalEnded(String bike, long cents) {}

@Component
class ReceiptListener {
    @EventListener
    void on(RentalEnded event) {
        System.out.println("receipt over " + event.cents());
    }
}

try (var context = new AnnotationConfigApplicationContext(ReceiptListener.class)) {
    context.publishEvent(new RentalEnded("B-7", 450));      // receipt over 450
    System.out.println("done");                             // afterwards: done
}
```

## STEPS Level 2: Working knowledge
What you use it for:
1. SpringApplication.run creates the suitable context and returns it. Usually you ignore the return value.
2. Events: inject ApplicationEventPublisher, call publishEvent with a record.
3. Receive with @EventListener. The type of the parameter determines which events arrive.
4. If the event should only be processed after a successful transaction: @TransactionalEventListener.
5. If the listener should not hold up the sender: additionally @Async.
6. Settings: @ConfigurationProperties rather than Environment.
7. Files from the classpath: a parameter of type Resource with @Value("classpath:...").
8. In tests: use the same configuration as often as possible, so that the context is only built once.

## DIAGRAM An event in the application
RentalService -> Event publisher : RentalEnded
Event publisher -> Receipt listener : same thread
Event publisher -> Statistics listener : same thread
Receipt listener -> After the commit : if transactional
After the commit -> Mail service : sends

## TEXT Level 3: Advanced
What refresh does, in order: prepare settings, read bean definitions, run BeanFactoryPostProcessors, register BeanPostProcessors, start the web server (for web contexts), create the singletons, call SmartLifecycle beans, publish the finished event. If something fails, everything created is tidied up again.

Synchronous listeners belong to the sender: an exception in the listener reaches the sender and can roll back its transaction. This is sometimes desired and often surprising.

@TransactionalEventListener by default runs after the commit. If no transaction is active, the event is dropped without a message, unless fallbackExecution = true. If the listener itself wants to write, it needs a new transaction, REQUIRES_NEW. Spring checks this combination at the start.

Between commit and listener, the application may crash. Then the event is lost. For important things, use a table in the same transaction (outbox); Spring Modulith offers this ready-made.

Events only work within one application. For other services, you need Kafka or similar.

Contexts can have a parent. In classic web applications there were two of them. With Spring Boot, one is normal; for the Actuator on a separate port, there is a child context.

Tests: Spring keeps contexts and uses them again if the configuration is identical. Each @MockitoBean, each other profile and each @TestPropertySource creates a further one. @DirtiesContext throws it away. Twenty different contexts of 10 seconds are more than three minutes.

## CODE Production example
Ending a rental, with consequences that are not decisive. The receipt is only triggered after the commit, so nobody receives one for a rental that was rolled back. An error when sending no longer affects the rental. The service knows neither mail nor statistics.
```java
record RentalFinished(long rentalId, long customerId, long cents) {}

interface Rentals {
    long finish(long rentalId);                   // returns the price in cents

    long customerOf(long rentalId);
}

@Service
class FinishRental {
    private final Rentals rentals;
    private final ApplicationEventPublisher events;

    FinishRental(Rentals rentals, ApplicationEventPublisher events) {
        this.rentals = rentals;
        this.events = events;
    }

    @Transactional
    public long finish(long rentalId) {
        long cents = rentals.finish(rentalId);
        events.publishEvent(new RentalFinished(rentalId, rentals.customerOf(rentalId), cents));
        return cents;
    }
}

@Component
class ReceiptMail {
    @org.springframework.transaction.event.TransactionalEventListener       // after the commit
    void send(RentalFinished event) {
        try {
            System.getLogger("mail").log(System.Logger.Level.INFO, "receipt for " + event.rentalId());
        } catch (RuntimeException e) {
            System.getLogger("mail").log(System.Logger.Level.ERROR, "receipt failed", e);
        }
    }
}
```

## TABLE This or that
| Aspect | Direct call | Event in the application | Kafka or outbox |
| Sender knows the receiver | Yes | No | No |
| Result comes back | Yes | No | No |
| Survives a crash | Not needed | No | Yes |
| Easy to follow | Very | Less | Least |
| Choose when | The result is needed | Side effects, loose connection | Other services, must not be lost |

## TEXT Level 4: Architect
Events within an application are a good way of separating modules without immediately building services. The rental module says "ended", billing and statistics react. If later one of them becomes a service of its own, the border already exists.

But if everything runs by events, nobody sees the flow any more. Keep the main path in direct calls, and use events for consequences that the main path does not depend on.

Write down which events exist and who listens. This list is an architecture document.

## TEXT A design decision
When a customer registers, a welcome mail, a voucher and statistics follow. Option one: three calls in the service. Option two: an event with three listeners after the commit. Option three: an event to Kafka by an outbox table.

The team chooses option two for mail and statistics. For the voucher, which has been promised and must not be lost, it writes a task into a table in the same transaction. Option three will come when the marketing team has a service of its own. Option one would have rolled back the registration if the mail server failed.

## LIST Common mistakes
- context.getBean in the business code. Hidden dependencies. Injection.
- Assuming that listeners run later. Same thread, same transaction. @Async or after the commit.
- Important things only by event. Lost in a crash. Outbox.
- A new context per test class. Slow. Common configuration.
- Chains of events. Nobody can follow them. Main path direct.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the ApplicationContext? | Container with beans and more |
| Working | How do you send an event? | Publisher, listener, same thread |
| Advanced | What does @TransactionalEventListener do? | After the commit, dropped without a transaction |
| Architect | When events, when a direct call? | Result needed, loss, traceability |

## LIST Remember
- The context is the reception, not a shop.
- Events run immediately by default.
- After the commit for everything that goes outside.
- What must not be lost belongs in a table.
- Few different contexts make tests fast.

# Questions

## THEORY MEDIUM
In which thread and in which transaction does a normal `@EventListener` run? What happens if it throws an exception?
ANSWER: In the thread of the sender and in its transaction. `publishEvent` returns only when all listeners are finished. If one throws an exception, it reaches the sender; further listeners are not called, and with `@Transactional` the transaction of the sender is rolled back. To separate this, one uses `@TransactionalEventListener`, which runs after the commit, or `@Async` for a thread of its own.
WHY: The word "event" makes many think of something that happens later. Whoever does not know the default is surprised that a failed mail prevents a registration.

## MULTIPLE_CHOICE HARD
A method without a transaction publishes an event. The listener has `@TransactionalEventListener` without further details. What happens?
OPTIONS:
( ) The listener runs immediately, because there is no transaction
(*) The event is dropped, and the listener does not run
( ) Spring opens a transaction for the listener
( ) `publishEvent` throws an `IllegalStateException`
ANSWER: The listener waits for the end of a transaction. If none is active, there is nothing to wait for, and the event is dropped, by default without a warning.
WHY: With `fallbackExecution = true`, it would run immediately. The case often occurs in tests or if `@Transactional` has no effect because of a call within the class. The missing mail is then a symptom of a completely different error.

## CODE_OUTPUT HARD
What does this program print?
```java
import org.springframework.context.annotation.*;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;

public class Main {
    record Ended(int no) {}
    record Billed(int no) {}

    @Order(2) @EventListener
    void second(Ended e) { System.out.println("statistics " + e.no()); }

    @Order(1) @EventListener
    Billed first(Ended e) { System.out.println("bill " + e.no()); return new Billed(e.no() * 10); }

    @EventListener(condition = "#e.no() > 10")
    void mail(Billed e) { System.out.println("mail " + e.no()); }

    public static void main(String[] args) {
        try (var ctx = new AnnotationConfigApplicationContext(Main.class)) {
            ctx.publishEvent(new Ended(1));
            ctx.publishEvent(new Ended(2));
            System.out.println("end");
        }
    }
}
```
ANSWER: It prints `bill 1`, `statistics 1`, `bill 2`, `mail 20`, `statistics 2` and `end`. `@Order` determines the order. If a listener returns a value, it is published as a new event, and this happens immediately, before the next listener. The condition only lets events above 10 through.
WHY: This shows that everything runs synchronously and nested. Chains of this kind are compact but hard to follow; one level is enough in practice.

## CODING MEDIUM
Write a component that reports once after the start how long the start took and which profiles are active. If no profile is active, it should say "default".
ANSWER: `ApplicationReadyEvent` brings the duration with it, `getTimeTaken()`. The `Environment` knows the active profiles. The method formats a text that can be tested without starting an application.
WHY: Such a line in the log is worth its weight in gold when searching for errors: many failures begin with the wrong profile. Settings themselves should not be logged, as they may contain secrets.
EXAMPLE:
```java
@Component
class StartReport {
    private final Environment environment;

    StartReport(Environment environment) {
        this.environment = environment;
    }

    @EventListener
    void onReady(ApplicationReadyEvent event) {
        System.getLogger("start").log(System.Logger.Level.INFO, text(event.getTimeTaken()));
    }

    String text(Duration taken) {
        String[] active = environment.getActiveProfiles();
        String profiles = active.length == 0 ? "default" : String.join(", ", active);
        return "started in " + taken.toMillis() + " ms with profiles: " + profiles;
    }
}
```

## SCENARIO MEDIUM
The test suite of a service takes 14 minutes. In the log, you see the Spring banner 31 times. What does this tell you, and how do you make it faster?
ANSWER: Each banner is a newly built context. Spring uses a context again if the configuration of the test classes is identical; here there are 31 different ones. I look for the differences: different combinations of `@MockitoBean`, own `properties`, different profiles, `@DirtiesContext`. Then I create a common base, for example an annotation `@IntegrationTest`, with the same settings, the same database container and the few stand-ins that all need. `@DirtiesContext` I replace by tidying up the data. Tests that check only one class get no context at all, and for controllers and repositories, slices such as `@WebMvcTest` are enough. The aim: perhaps three contexts. The log `org.springframework.test.context.cache` shows hits and misses. After each step, I measure; from experience, 14 minutes can become 3 or 4.
WHY: Running tests in parallel would be the second step. First the superfluous work should go, otherwise several expensive contexts are built at the same time and use up the memory of the build machine.
