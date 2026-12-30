# Topic: Design Patterns and Principles

# Lesson

## TEXT Big picture
Writing code that works today is not hard. Writing code that somebody can still change in two years is. Principles tell you what makes a design easy to change, and patterns are proven answers to problems that keep coming back. They also give a team a common language: "put a decorator around it" replaces ten minutes of explanation. But patterns are tools and not decorations. Each one adds classes and detours, and is only worthwhile if it solves a problem that you really have. This topic shows the principles, the most important patterns in modern Java, and just as importantly, when to leave them out.

## TEXT Level 1: Basics
Think of building with standard parts. Nobody invents a new hinge for each door. A carpenter knows which hinge suits which door, and that a curtain sometimes does the job better.

A pattern is such a part: a name, a problem it solves, and a known form. Principles are the experience behind it, for example that doors should be replaceable without tearing down the wall. Our example in this topic is the ticket shop of a cinema.

## TABLE Key terms
| Term | Meaning | In the ticket shop |
| Principle | Rule of thumb for good design | One reason to change |
| Pattern | Named solution for a recurring problem | Strategy for prices |
| Coupling | How much classes depend on each other | Shop knows the bank's API |
| Cohesion | How well the parts of a class fit together | Only price calculation |
| Abstraction | What, without how | Interface Payment |
| Refactoring | Better structure, same behaviour | Extract a method |

## CODE First example
A price rule as an exchangeable part. In modern Java, a pattern is often just an interface and a lambda.
```java
interface PriceRule {
    int cents(int basePrice, int age);
}

public class Main {
    static int total(PriceRule rule, int basePrice, int... ages) {
        int sum = 0;
        for (int age : ages) sum += rule.cents(basePrice, age);
        return sum;
    }

    public static void main(String[] args) {
        PriceRule normal = (price, age) -> age < 12 ? price / 2 : price;
        PriceRule cinemaDay = (price, age) -> 500;
        System.out.println(total(normal, 1_200, 40, 8));       // 1800
        System.out.println(total(cinemaDay, 1_200, 40, 8));    // 1000
    }
}
```

## STEPS Level 2: Working knowledge
How to work with patterns:
1. Write the simplest version first.
2. Wait for the second or third case. Only then do you see what really varies.
3. Name the problem in one sentence: "The rule for the price changes, the rest does not."
4. Separate what varies from what stays the same.
5. Look whether Java or Spring already offers it: a lambda, an event, a proxy.
6. Refactor in small steps, with tests.

The three classic groups:
7. Creational: how do objects come into being? Builder, factory, singleton.
8. Structural: how are they put together? Adapter, decorator, proxy, facade.
9. Behavioural: how do they work together? Strategy, observer, command, state.

## DIAGRAM From the problem to the pattern
What is the problem -> Creating objects : complicated
What is the problem -> Joining parts : do not fit
What is the problem -> Behaviour varies : per case
Creating objects -> Builder or factory : choose
Joining parts -> Adapter or facade : choose
Behaviour varies -> Strategy or state : choose

## TEXT Level 3: Advanced
Many patterns date from 1994 and make up for gaps in the languages of that time. In Java today, some have shrunk. Strategy and command are often a lambda, template method a method with a function as a parameter. The visitor is mostly replaced by sealed interfaces with a switch. The idea remains, the class diagram disappears.

Several patterns look the same in code and differ in intent. Decorator, proxy and adapter all wrap an object. The decorator adds something, the proxy controls the access, the adapter changes the form. Whoever asks about the purpose does not mix them up.

Spring is full of them: singletons as the default scope, proxies for transactions, template classes such as JdbcTemplate, a chain of filters in security, events as observers. Whoever knows the patterns understands the framework.

Each abstraction costs something. The reader must follow one more jump, and a wrong abstraction is harder to remove than duplicated code.

## CODE Production example
Without a named pattern, but with the principles: the service knows only interfaces for what varies, and gets them through the constructor. In a test, a lambda is enough for each.
```java
record Order(String film, int seats, int cents, String email) {}

interface PaymentGateway { String charge(int cents); }
interface TicketMailer { void send(String email, String paymentId); }
interface OrderStore { void save(Order order, String paymentId); }

class Checkout {
    private final PaymentGateway payments;
    private final OrderStore store;
    private final TicketMailer mailer;

    Checkout(PaymentGateway payments, OrderStore store, TicketMailer mailer) {
        this.payments = payments;
        this.store = store;
        this.mailer = mailer;
    }

    String buy(Order order) {
        if (order.seats() < 1) throw new IllegalArgumentException("at least one seat");
        String paymentId = payments.charge(order.cents());
        store.save(order, paymentId);
        mailer.send(order.email(), paymentId);
        return paymentId;
    }
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Why is this class so hard to change? | SOLID principles |
| Is this duplication bad? | DRY, KISS, and YAGNI |
| How do I tidy up old code safely? | Clean code and refactoring |
| How do I create this object? | Creational patterns |
| How do I connect a foreign library? | Structural patterns |
| How do I get rid of the long if? | Behavioral patterns |
| Where do the layers end? | DTO and DAO, MVC |

## TEXT Level 4: Architect
At the level of systems, the same principles apply. A service with ten responsibilities has the same problem as such a class, only more expensive. A shared database is close coupling, however many interfaces are in front of it.

Decide where flexibility is worth money. Put a boundary where change is likely: payment providers, prices, export formats. Elsewhere, simple, direct code is the better choice, since simple code can be changed later.

Measure a design by a real change. How many files did the last requirement touch? If it was fifteen for a new discount, something is in the wrong place.

## TEXT A design decision
The shop should accept a second payment provider. Option one: an if in the checkout. Option two: an interface with two implementations. Option three: a plugin system that loads providers at runtime.

An if would spread to refunds, reports and tests. A plugin system solves a problem that nobody has. The team chooses option two: the second case shows clearly what varies.

## LIST Common mistakes
- Pattern first, problem later. Unnecessary classes. State the problem first.
- An interface for every class. More files, no use. Only at real boundaries.
- Learning class diagrams by heart. Not recognised in code. Learn the intent.
- Rebuilding what Spring offers. Double maintenance. Check the framework.
- Abstracting after one case. Usually the wrong way. Wait for the second.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a design pattern? | Recurring problem, name, known solution |
| Working | Which one did you use last? | Problem, choice, result |
| Advanced | Decorator or proxy? | Same form, different intent |
| Architect | When do you leave patterns out? | Cost of detours, likely changes |

## LIST Remember
- Problem first, pattern second.
- Separate what varies.
- The intent distinguishes similar patterns.
- Lambdas replace many small classes.
- Simple code is the best preparation for change.

# Subtopic: SOLID principles

# Lesson

## TEXT Big picture
You change the text of an email, and the price calculation breaks. You add a payment method, and have to touch nine classes. Such experiences have causes, and five of them are described by the letters SOLID. They are not laws but questions that you ask of a design: how many reasons does this class have to change? Can I add something without opening existing code? Can I replace a part without the rest noticing? This lesson translates the five principles into Java code and shows for each how the violation feels in daily work.

## TEXT Level 1: Basics
Think of the staff of a cinema. The projectionist does not also sell popcorn (S). A new snack does not require rebuilding the counter (O). A substitute must be able to do everything that was agreed for the job (L). The cleaning staff do not get the manual for the projector (I). And the manager plans "one person at the till" and not "Maria at the till" (D).

If any of these is missing, the cinema still works. But each change becomes laborious.

## TABLE Key terms
| Letter | Principle | In one sentence |
| S | Single responsibility | One reason to change |
| O | Open/closed | Extend without modifying |
| L | Liskov substitution | A subtype keeps the promises |
| I | Interface segregation | Small interfaces for the user |
| D | Dependency inversion | Depend on abstractions |

## CODE First example
Liskov violated: a subtype that cannot do what its type promises. The compiler is satisfied, the program is not.
```java
public class Main {
    static class Ticket {
        void refund() { System.out.println("refunded"); }
    }

    static class PremiereTicket extends Ticket {
        @Override void refund() { throw new UnsupportedOperationException("no refunds"); }
    }

    static void cancelShow(List<Ticket> tickets) {
        for (Ticket ticket : tickets) ticket.refund();
    }

    public static void main(String[] args) {
        try {
            cancelShow(List.of(new Ticket(), new PremiereTicket(), new Ticket()));
        } catch (UnsupportedOperationException e) {
            System.out.println("stopped halfway: " + e.getMessage());
        }
    }   // refunded, stopped halfway: no refunds
}
```

## STEPS Level 2: Working knowledge
How to notice a violation, and what helps:
1. S: the description of the class needs an "and". Different departments request changes in it. Divide it.
2. O: for each new case, you extend a switch in several places. Put the behaviour into the cases.
3. L: a subclass throws UnsupportedOperationException, or callers ask with instanceof. Rather use a smaller common type, or composition.
4. I: implementations have empty methods. Divide the interface according to its users.
5. D: the business logic imports classes of a library or creates its helpers with new. Define an interface from the point of view of the business logic, and pass it in the constructor.

Constructor injection makes problems visible: eight parameters are a sign that the class does too much.

## DIAGRAM Dependency inversion
Checkout -> PaymentGateway : knows only this
StripeGateway -> PaymentGateway : implements
PaypalGateway -> PaymentGateway : implements
Configuration -> Checkout : creates
Configuration -> StripeGateway : chooses

## TEXT Level 3: Advanced
"One reason to change" does not mean "one method". What matters is who requests the change. Calculating a price and formatting it on an invoice belong to different people. Two methods that always change together belong together.

Open/closed always applies only to a certain kind of change. With an interface, new cases are easy and new operations expensive, since every case must be touched. With a sealed interface and a switch, it is the reverse, and the compiler shows all the places. Choose according to what is expected.

Liskov is about behaviour. A subtype may not demand more, may not promise less, and must keep the rules. The classic example is a mutable square as a subtype of a rectangle: whoever sets the width does not expect the height to change. If both are immutable, the problem disappears.

Dependency inversion is more than injection. If the interface lies in the package of the library and carries its terms, you still depend on it. It belongs to the user: chargeCents instead of createStripeSession.

An interface with one implementation is only sensible at a boundary to the outside or if a test needs it.

## CODE Production example
Discounts as separate classes. A new discount is a new class. Spring would hand over the list by itself, and the calculator is never touched again.
```java
record Basket(int seats, int cents, boolean student, DayOfWeek day) {}

interface Discount {
    boolean appliesTo(Basket basket);
    int percent();
}

record StudentDiscount() implements Discount {
    public boolean appliesTo(Basket basket) { return basket.student(); }
    public int percent() { return 20; }
}

record GroupDiscount(int fromSeats) implements Discount {
    public boolean appliesTo(Basket basket) { return basket.seats() >= fromSeats; }
    public int percent() { return 15; }
}

class PriceCalculator {
    private final List<Discount> discounts;

    PriceCalculator(List<Discount> discounts) { this.discounts = List.copyOf(discounts); }

    /** The best single discount counts; discounts are not added up. */
    int finalCents(Basket basket) {
        int percent = discounts.stream()
                .filter(discount -> discount.appliesTo(basket))
                .mapToInt(Discount::percent)
                .max().orElse(0);
        return basket.cents() * (100 - percent) / 100;
    }
}
```

## TABLE This or that
| Situation | Prefer | Reason |
| New cases expected | Interface with classes | Add without touching |
| New operations expected | Sealed interface and switch | Compiler finds all places |
| Reuse of code | Composition | No false promise |
| Real "is a" with the same rules | Inheritance | Liskov holds |
| One implementation, inside | Class without interface | Nothing to exchange |

## TEXT Level 4: Architect
The same questions work for modules and services. Who requests changes to this service? Does the order service know the data model of the warehouse? Does the domain depend on the framework or the other way round? Hexagonal architecture is dependency inversion applied to a whole application.

Check directions automatically. ArchUnit or Spring Modulith can forbid the domain from importing web classes. A rule that only stands in a document is broken within a few months.

SOLID applied to excess leads to fifty tiny classes for one use case. The aim is that changes remain local. If a principle makes the next change more difficult, leave it out and say why.

## TEXT A design decision
The class TicketService has 2,400 lines: prices, seats, invoices, emails. Option one: rewrite it. Option two: divide it by technical layers. Option three: extract one responsibility with each upcoming change.

A rewrite would stop everything for weeks. The change history shows that prices change monthly and invoices once a year. The team chooses option three and begins with the prices.

## LIST Common mistakes
- One class per method. Nobody finds anything. What changes together stays together.
- Inheritance to save code. False promise. Composition.
- Interface named after the library. Still dependent. Terms of the business.
- Extension points for everything. Complicated without a use. Where change is likely.
- Field injection. Hides too many dependencies. Constructor.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Name the five | Each with a sentence of your own |
| Working | Show a violation | Code, consequence, remedy |
| Advanced | Where does Liskov matter? | Behaviour, not only the signature |
| Architect | Can one overdo it? | Local changes as the measure |

## LIST Remember
- One reason to change.
- Add instead of rebuild, where change is likely.
- A subtype keeps the promises.
- Small interfaces for the user.
- The business does not know the technology.

# Questions

## THEORY MEDIUM
What is the difference between dependency inversion, dependency injection and an IoC container such as Spring?
ANSWER: Dependency inversion is a principle: the business logic depends on an abstraction that it defines itself, and the technical details implement it. Dependency injection is a technique: an object receives its helpers from outside, for example in the constructor, instead of creating them. A container is a tool that creates and connects the objects. You can inject without inversion, for example a concrete `StripeClient`, and you can do both without a container.
WHY: Many believe that `@Autowired` already fulfils the principle. What decides is which package the interface belongs to and whose terms it uses.

## THEORY HARD
The open/closed principle demands extension without modification. Compare an interface with one class per case with a sealed interface and a `switch`. Which kind of change is easy with each?
ANSWER: With an interface, a new case is easy: one new class, nothing else is touched. A new operation is expensive, since every class needs a new method. With a sealed interface and a `switch`, a new operation is easy: one new method with a `switch`. A new case is expensive, but the compiler reports every `switch` without `default` that is not complete. No design is open to both directions.
WHY: This is known as the expression problem. For payment methods to which others are added, the interface fits; for a fixed set of events that are evaluated in many ways, the sealed one does.

## CODE_OUTPUT HARD
What is printed, and which principle is violated?
```java
public class Main {
    static class Rectangle {
        protected int width, height;
        void setWidth(int w) { width = w; }
        void setHeight(int h) { height = h; }
        int area() { return width * height; }
    }

    static class Square extends Rectangle {
        @Override void setWidth(int w) { width = height = w; }
        @Override void setHeight(int h) { width = height = h; }
    }

    static int resize(Rectangle r) {
        r.setWidth(4);
        r.setHeight(5);
        return r.area();
    }

    public static void main(String[] args) {
        System.out.println(resize(new Rectangle()) + " " + resize(new Square()));
    }
}
```
ANSWER: `20 25`. The Liskov substitution principle is violated: code that is correct for a `Rectangle` gives an unexpected result with a `Square`, since setting the height also changes the width.
WHY: In geometry, a square is a rectangle, but a changeable square does not behave like a changeable rectangle. With immutable records and a common interface `Shape` with `area()`, there is no contradiction.

## MULTIPLE_CHOICE MEDIUM
An interface `CinemaDevice` has the methods `print()`, `scan()` and `playSound()`. The ticket printer throws an `UnsupportedOperationException` for `scan` and `playSound`. What is the best remedy?
OPTIONS:
( ) Give all methods an empty default implementation
( ) Let callers check with `instanceof` before calling
( ) Document which device supports which method
(*) Divide it into `Printer`, `Scanner` and `Speaker`; each device implements what it can do
ANSWER: With small interfaces, the type already says what a device can do. A call that is not possible does not compile.
WHY: Empty default methods are worse than an exception, since the error goes unnoticed. This is interface segregation, and at the same time it repairs the violation of Liskov.

## CODING MEDIUM
This class cannot be tested without a mail server and depends on the current time. Rework it according to dependency inversion, and show a test without any framework.
```java
class ReminderJob {
    void run(String email, LocalDateTime show) {
        if (LocalDateTime.now().plusHours(24).isAfter(show)) {
            new SmtpClient("mail.cinema.example").send(email, "Your film starts soon");
        }
    }
}
```
ANSWER: The class receives a `Clock` and an interface that it defines itself. In the test, the clock is fixed and the interface is a lambda that records.
WHY: The interface is called `Notifier` and not `SmtpSender`: the job wants to notify, no matter how. `Clock` from the JDK is the usual solution for time. The original is not only hard to test, it would also send real emails in a test.
EXAMPLE:
```java
interface Notifier { void notify(String recipient, String text); }

class ReminderJob {
    private final Notifier notifier;
    private final Clock clock;

    ReminderJob(Notifier notifier, Clock clock) {
        this.notifier = notifier;
        this.clock = clock;
    }

    void run(String email, LocalDateTime show) {
        if (LocalDateTime.now(clock).plusHours(24).isAfter(show)) {
            notifier.notify(email, "Your film starts soon");
        }
    }
}

class ReminderJobTest {
    static void remindsOnlyWithin24Hours() {
        List<String> sent = new ArrayList<>();
        Clock noon = Clock.fixed(Instant.parse("2026-12-30T12:00:00Z"), ZoneOffset.UTC);
        var job = new ReminderJob((recipient, text) -> sent.add(recipient), noon);
        job.run("a@example.com", LocalDateTime.parse("2026-12-31T11:00:00"));
        job.run("b@example.com", LocalDateTime.parse("2026-12-31T13:00:00"));
        if (!sent.equals(List.of("a@example.com"))) throw new AssertionError(sent);
    }
}
```

## SCENARIO HARD
In a code review, a colleague demands an interface for each of 60 services "because of SOLID". Each has exactly one implementation, called `...Impl`. How do you respond?
ANSWER: I ask which change this is to make easier. The principle speaks of abstractions at places where something varies or where technology is to be kept out, not of one interface per class.
- Within a module, an interface with one implementation brings nothing: each change of the signature concerns two files, and navigating takes an additional step.
- It is not needed for tests: Mockito can replace normal classes, and Spring creates proxies for classes too.
- It is sensible at boundaries: payment, mail, storage, other modules. There the interface belongs to the user and carries a business name.
- If a second implementation comes later, the IDE extracts the interface in seconds.
- Suggestion: a short rule for the team with two or three examples, so that this is not discussed anew in each review.
WHY: The name `Impl` is a sign: if no better name can be found, there is probably no abstraction. Principles are arguments and not the end of the discussion.

# Subtopic: OOD principles › DRY, KISS, and YAGNI

# Lesson

## TEXT Big picture
Three short rules prevent more bad code than most patterns. Do not repeat knowledge. Keep it simple. Do not build what nobody needs yet. Each is obvious on its own. It becomes interesting where they contradict each other: whoever removes each repetition often builds a complicated abstraction, and whoever prepares for the future too early builds for a future that never comes. This lesson shows how to weigh them against each other, what exactly may not be repeated, and how to recognise that a common method has become a burden.

## TEXT Level 1: Basics
Think of the opening hours of the cinema. If they are on the door, the website, the flyer and the answering machine, one is wrong after each change. One place that all others refer to is better: this is DRY.

A sign saying "Closed on Mondays" is better than a table with exceptions: KISS. And nobody prints the sign in eight languages before the first guest from abroad has come: YAGNI.

## TABLE Key terms
| Term | Meaning | Example |
| DRY | Each piece of knowledge in one place | Tax rate |
| KISS | The simplest solution that is enough | A list instead of a framework |
| YAGNI | Only build what is needed now | No plugin system |
| Rule of three | Abstract at the third time | Two are allowed |
| Coincidental duplication | Same code, different reason | Two similar checks |
| Wrong abstraction | One method for unequal things | Many flags |

## CODE First example
The same line twice, and yet not the same knowledge: both limits happen to be 10 today.
```java
public class Main {
    static final int MAX_SEATS_PER_ORDER = 10;       // rule of the sales department
    static final int MAX_LOGIN_ATTEMPTS = 10;        // rule of the security department

    static boolean mayOrder(int seats) { return seats <= MAX_SEATS_PER_ORDER; }

    static boolean mayTryLogin(int attempts) { return attempts <= MAX_LOGIN_ATTEMPTS; }

    public static void main(String[] args) {
        System.out.println(mayOrder(11) + " " + mayTryLogin(3));     // false true
    }
}
```

## STEPS Level 2: Working knowledge
When you see duplicated code, ask:
1. Would both places have to change for the same reason? Then combine them.
2. Do they only look the same by chance? Leave them.
3. Is it the second time? Note it, but wait. At the third time, the common part is clear.

Signs of a wrong abstraction:
4. A boolean parameter that switches the behaviour.
5. An if for one particular caller.
6. Nobody dares to change the method, as twelve places use it.
7. Remedy: copy the code back into the callers, delete what each does not need, and then look anew at what is common.

Before building something additional:
8. Who needs it, and when?
9. What does it cost to build it later? If little, wait.

## DIAGRAM What to do with duplication
Same code twice -> Same reason to change : ask
Same reason to change -> Combine : yes
Same reason to change -> Leave both : no
Same reason to change -> Wait : not clear yet
Wait -> Third time : later
Third time -> Combine : now it is clear

## TEXT Level 3: Advanced
DRY is about knowledge, not about lines. A rule that is in Java, in JavaScript and in the database is repeated, although no line is the same. Conversely, two identical lines are no violation if they stand for different rules.

Some repetition is intended. Tests may repeat themselves if this makes each one readable on its own. Two services may have similar classes for customers, as otherwise a common library couples their releases.

Remedies without abstraction: generate one side from the other, such as a client from the OpenAPI description, or check in a test that both agree.

Simple is not the same as short. A nested stream expression of twelve lines is short and hard to understand. A loop with good names is simple. The measure is how quickly somebody else understands it.

YAGNI does not apply to everything. Things that are expensive to add later deserve thought now: identifiers, time zones, the format of public interfaces, encryption, deleting personal data. And it is no excuse for a lack of tests or tidy code, since these make later changes possible in the first place.

## CODE Production example
One place for the rules of a booking. The web page asks for them instead of having its own copy, and the check uses the same object. Knowledge once, use twice.
```java
record BookingRules(int maxSeats, Duration latestBeforeStart) {
    static final BookingRules CURRENT = new BookingRules(10, Duration.ofMinutes(15));

    List<String> problems(int seats, Instant showStart, Instant now) {
        List<String> problems = new ArrayList<>();
        if (seats < 1 || seats > maxSeats) {
            problems.add("Choose between 1 and " + maxSeats + " seats.");
        }
        if (now.isAfter(showStart.minus(latestBeforeStart))) {
            problems.add("Booking closes " + latestBeforeStart.toMinutes()
                    + " minutes before the film starts.");
        }
        return problems;
    }
}

class BookingApi {
    /** The page limits its input field with this and needs no number of its own. */
    BookingRules rules() { return BookingRules.CURRENT; }

    void book(int seats, Instant showStart, Instant now) {
        List<String> problems = BookingRules.CURRENT.problems(seats, showStart, now);
        if (!problems.isEmpty()) throw new IllegalArgumentException(String.join(" ", problems));
        // reserve the seats
    }
}
```

## TABLE This or that
| Situation | Prefer | Reason |
| Same rule in two places | Combine | They would drift apart |
| Similar code, different owners | Leave | Independent changes |
| Method with four flags | Divide it again | Wrong abstraction |
| Perhaps needed next year | Do not build | Mostly comes differently |
| Expensive to change later | Think about it now | Public API, data format |

## TEXT Level 4: Architect
Between services, DRY has a high price. A common library with domain classes means that a change concerns all of them, and in the worst case they must be deployed together. Share technical matters such as logging and security, but not the domain model. A little duplication is cheaper than close coupling.

Every option has running costs. A configurable workflow must be tested, documented and explained even if nobody configures it. Make it a habit to ask in design discussions: what happens if we leave it out?

Delete regularly. Unused functions, old switches and abandoned endpoints slow down every change. Version control remembers them.

## TEXT A design decision
Two services calculate the VAT on tickets. Option one: a common library. Option two: a service of its own for taxes. Option three: both have the ten lines, and a shared file with test cases ensures that they agree.

The rule changes about every five years. A service would be an additional source of failure in every order. The team chooses option three. With four or more users, it would decide on the library.

## LIST Common mistakes
- Combining everything that looks the same. Coupled for no reason. Ask about the reason.
- Boolean parameters for special cases. Unreadable. Two methods.
- Building for a guessed future. Wrong and expensive. Wait for the case.
- YAGNI as an excuse for missing tests. Changes become risky. Tests always.
- Short instead of simple. Nobody understands it. Good names.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does DRY mean? | Knowledge in one place |
| Working | When do you leave duplication? | Different reasons to change |
| Advanced | Recognise a wrong abstraction | Flags, special cases, go back |
| Architect | Share code between services? | Coupling, releases, test cases |

## LIST Remember
- Knowledge, not lines.
- Two are allowed, three are a sign.
- Better duplicated than wrongly combined.
- Simple means quick to understand.
- Build it when it is needed.

# Questions

## CODING MEDIUM
This method has grown over the years. Improve it according to KISS and explain what was wrong with it.
```java
String label(String title, boolean threeD, boolean forWeb, boolean shortForm) {
    String s = title;
    if (threeD && !shortForm) s = s + " (3D)";
    if (threeD && shortForm) s = s + " 3D";
    if (forWeb) s = "<b>" + s + "</b>";
    return s;
}
```
ANSWER: Three `boolean` parameters give eight variants, and a call such as `label("Up", true, false, true)` cannot be read. Two different tasks are mixed, the content and the presentation for the web. Divide it into methods with names; the HTML belongs in the template.
WHY: Flags are a typical sign of a wrong abstraction: the callers wanted different things and were forced into one method. Inserting a title into HTML without escaping would also be a security hole.
EXAMPLE:
```java
record Film(String title, boolean threeD) {
    String fullLabel() { return threeD ? title + " (3D)" : title; }

    String shortLabel() { return threeD ? title + " 3D" : title; }
}
```

## MULTIPLE_CHOICE HARD
Which of these decisions should you NOT postpone with a reference to YAGNI?
OPTIONS:
( ) Support for a second payment provider that nobody has asked for
(*) Whether times are stored with or without a time zone
( ) A cache for a page that is fast enough
( ) A configurable order of the steps in the checkout
ANSWER: The format of stored data is hard to change later: with values without a time zone, the lost information cannot be recovered. The others can be added when they are needed, at about the same cost.
WHY: YAGNI is based on the assumption that later is not much more expensive than now. So check exactly this: data formats, public interfaces and identifiers are typical exceptions.

## SCENARIO MEDIUM
A method `exportOrders` is used by accounting, marketing and the cinema management. It has six flags, and each change for one breaks something for another. The author defends it with DRY. What do you do?
ANSWER: The three want different things and change for different reasons, so it is a wrong abstraction.
- First write tests that record the present output for each of the three.
- Copy the method three times, one per caller, with the flags as fixed values.
- In each copy, delete the branches that can never be reached.
- Then compare: what is really the same? Probably loading the orders and writing a CSV file. These become small common methods without flags.
- Remove the old method, and name an owner for each export.
WHY: The number of lines may even rise at first. What counts is that a change for marketing can no longer affect accounting. The way back through duplication is usually faster than bending an existing abstraction further.

# Subtopic: Clean code and refactoring

# Lesson

## TEXT Big picture
Code is read far more often than written, usually by somebody in a hurry who is looking for an error. Clean code helps this person: names say what is meant, methods do one thing, and there are no surprises. Nobody writes it like this at the first attempt. It arises through refactoring, that is, changing the structure in small steps without changing the behaviour. The difference from "tidying up" is safety: after each step, the tests run. This lesson shows what to look for, the most useful steps, and how to proceed with old code that has no tests.

## TEXT Level 1: Basics
Think of a kitchen in which many people cook. If each one puts the knives back in the same drawer and labels the jars, everybody finds everything. If not, each meal begins with searching.

Refactoring is tidying up while the kitchen is running: one drawer at a time, and after each one, cooking is still possible. Whoever empties all the cupboards at once has no kitchen for a week.

## TABLE Key terms
| Term | Meaning | Example |
| Code smell | Sign of a deeper problem | Method of 200 lines |
| Refactoring | Structure changes, behaviour does not | Rename |
| Extract method | Part gets a name | isSoldOut() |
| Guard clause | Special case out at the start | return early |
| Characterisation test | Records what the code does now | Before changing |
| Primitive obsession | Everything is a String or int | Seat instead of "F12" |

## CODE First example
Guard clauses instead of nesting. The normal case stands at the end, without indentation.
```java
public class Main {
    record Show(int freeSeats, boolean cancelled) {}

    static String nested(Show show, int seats) {
        if (show != null) {
            if (!show.cancelled()) {
                if (seats <= show.freeSeats()) return "booked";
                else return "sold out";
            } else return "cancelled";
        } else return "unknown show";
    }

    static String flat(Show show, int seats) {
        if (show == null) return "unknown show";
        if (show.cancelled()) return "cancelled";
        if (seats > show.freeSeats()) return "sold out";
        return "booked";
    }

    public static void main(String[] args) {
        Show show = new Show(2, false);
        System.out.println(nested(show, 3) + " " + flat(show, 3));       // sold out sold out
        System.out.println(nested(show, 2) + " " + flat(null, 1));       // booked unknown show
    }
}
```

## STEPS Level 2: Working knowledge
What to look for:
1. Names: does the name say what it is, without a comment? daysUntilShow instead of d.
2. Methods: one task, one level of detail. Whatever needs a comment above it is often a method of its own.
3. Parameters: more than three or four belong together in a record.
4. No flags, no null as a return value, no hidden side effects.
5. Comments explain why, not what.

Refactoring safely:
6. Tests first. If there are none, write characterisation tests.
7. One small step, run the tests, commit.
8. Use the functions of the IDE: rename, extract, inline, move.
9. Never mix refactoring and new behaviour in one commit.
10. Leave each file a little better than you found it, but only where you are working anyway.

## DIAGRAM Refactoring in small steps
Tests are green -> Small change : one step
Small change -> Run the tests : at once
Run the tests -> Commit : green
Run the tests -> Undo : red
Commit -> Small change : next step
Undo -> Small change : smaller step

## TEXT Level 3: Advanced
A long switch over a type that appears in several places is a sign of missing polymorphism or of a sealed type. If it exists only once, leave it.

Feature envy: a method uses mainly the data of another class. Move it there. Anemic classes with only getters are the counterpart: their rules lie scattered in services.

Your own small types prevent mix-ups. book(String film, String seat, String email) accepts swapped arguments; with FilmId, Seat and Email, the compiler reports it, and checking the format has a place.

For old code without tests, look for a seam: a place where behaviour can be exchanged without changing the code there, for example a protected method or a constructor parameter. With it, the database and the clock can be cut off, and the first test becomes possible.

Larger changes go in parallel: build the new beside the old, move the callers one after the other, remove the old. Each intermediate state can be delivered. For whole systems, this is called the strangler fig pattern.

Metrics such as cyclomatic complexity point to places but do not judge. More useful is the combination: complicated and frequently changed.

## CODE Production example
The result of a refactoring: before, a single method of 60 lines did everything. Now the public method tells the story, and the details have names.
```java
record Seat(char row, int number) {
    Seat {
        if (row < 'A' || row > 'Z') throw new IllegalArgumentException("row " + row);
        if (number < 1) throw new IllegalArgumentException("number " + number);
    }

    static Seat parse(String text) {
        if (!text.matches("[A-Z][0-9]{1,2}")) {
            throw new IllegalArgumentException("Not a seat: " + text);
        }
        return new Seat(text.charAt(0), Integer.parseInt(text.substring(1)));
    }

    boolean isNextTo(Seat other) {
        return row == other.row && Math.abs(number - other.number) == 1;
    }
}

class SeatFinder {
    /** The first connected free seats, looking from the front. */
    Optional<List<Seat>> together(Collection<Seat> free, int count) {
        if (count < 1) throw new IllegalArgumentException("count " + count);
        List<Seat> run = new ArrayList<>();
        for (Seat seat : fromTheFront(free)) {
            if (!continues(run, seat)) run.clear();
            run.add(seat);
            if (run.size() == count) return Optional.of(List.copyOf(run));
        }
        return Optional.empty();
    }

    private static List<Seat> fromTheFront(Collection<Seat> seats) {
        return seats.stream()
                .sorted(Comparator.comparing(Seat::row).thenComparing(Seat::number))
                .toList();
    }

    private static boolean continues(List<Seat> run, Seat seat) {
        return !run.isEmpty() && run.getLast().isNextTo(seat);
    }
}
```

## TABLE This or that
| Situation | Prefer | Reason |
| Ugly, never changed | Leave it | No benefit |
| Ugly, changed weekly | Refactor | Pays off each time |
| Small step possible | Refactoring | Always deliverable |
| Technology at its end | Replace step by step | Old and new in parallel |
| Comment explains what | Better name | Cannot become outdated |

## TEXT Level 4: Architect
Do not sell refactoring as a project of its own. "Three weeks of tidying up" is rarely approved and hard to justify. Make it part of each change: first make the change easy, then make the easy change.

For larger alterations, argue with numbers: how long do changes in this area take, how many errors come from there? Files that are both complicated and often changed deserve the time. The version history shows which they are.

Leave style to tools. A formatter and static analysis in the build end discussions about brackets, and reviews can deal with the design.

## TEXT A design decision
A 15-year-old module calculates the revenue shares of the film distributors. There are no tests, and nobody knows all the rules. Option one: write it anew from the documentation. Option two: leave it. Option three: record 5,000 real calculations as tests, then rework it step by step.

A rewrite would lose the undocumented special cases. As new contracts are added every month, leaving it is no solution. The team chooses option three, and on the way finds eleven rules that nobody knew.

## LIST Common mistakes
- Refactoring and a new feature in one commit. Error cannot be located. Separate.
- Without tests. Behaviour changes unnoticed. Characterisation tests.
- Large alteration in a branch for weeks. Conflicts. Small steps on main.
- Comments that repeat the code. Become outdated. Better names.
- Beautifying code nobody touches. Risk without a benefit. Where you work.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is refactoring? | Structure, same behaviour, tests |
| Working | Which smells do you know? | Three with remedies |
| Advanced | Old code without tests? | Seams, characterisation tests |
| Architect | How do you justify it? | Frequency of change, numbers |

## LIST Remember
- Names first.
- Small steps, always green.
- Tests before changes.
- Structure and behaviour in separate commits.
- Improve where you are working.

# Questions

## THEORY MEDIUM
What is a characterisation test, and how does it differ from a normal unit test?
ANSWER: It records what the code does at present, not what it should do. You call the old code with many inputs, take the results as the expected values and thereby notice each change of behaviour during refactoring. A normal test is derived from the requirement. If the characterisation test records an error, it initially stays that way; correcting it is a separate, deliberate step.
WHY: In old systems, others may rely on an "error". Real inputs from operation, made anonymous, are better than invented ones, as they contain the special cases that nobody remembers.

## MULTIPLE_CHOICE MEDIUM
Which change is a refactoring in the strict sense?
OPTIONS:
( ) A method now throws an exception instead of returning `null`
( ) A query gets an additional filter so that it is faster
(*) A block of a long method is extracted into a private method with a name
( ) A rounding error in the price is corrected
ANSWER: Only extracting leaves the observable behaviour unchanged. The others change results or the contract with the callers.
WHY: The distinction is useful in practice: a pure refactoring needs no new tests and no agreement with the business. If existing tests must be adapted in their expected values, it was not one.

## CODING MEDIUM
Refactor this method. The behaviour must remain the same.
```java
int calc(List<int[]> l, boolean m) {
    int r = 0;
    for (int i = 0; i < l.size(); i++) {
        if (l.get(i)[1] < 12) r += l.get(i)[0] / 2;
        else if (l.get(i)[1] >= 65) r += l.get(i)[0] * 80 / 100;
        else r += l.get(i)[0];
    }
    if (m) r = r - 500;
    if (r < 0) r = 0;
    return r;
}
```
ANSWER: The `int[]` becomes a record with names, the rule per ticket moves to it, the numbers become constants, and the total is formed in one place.
WHY: No rule was changed, including the order: first the sum, then the member's discount, never below 0. Before that, tests should record a few cases, especially the ages 11, 12, 64 and 65 and a total below 500.
EXAMPLE:
```java
record Ticket(int baseCents, int age) {
    private static final int CHILD_BELOW = 12;
    private static final int SENIOR_FROM = 65;

    int priceCents() {
        if (age < CHILD_BELOW) return baseCents / 2;
        if (age >= SENIOR_FROM) return baseCents * 80 / 100;
        return baseCents;
    }
}

class OrderTotal {
    private static final int MEMBER_DISCOUNT_CENTS = 500;

    static int cents(List<Ticket> tickets, boolean member) {
        int sum = tickets.stream().mapToInt(Ticket::priceCents).sum();
        int discount = member ? MEMBER_DISCOUNT_CENTS : 0;
        return Math.max(0, sum - discount);
    }
}
```

## CODE_OUTPUT MEDIUM
A colleague "only refactored" and replaced the loop by a stream. What does the program print?
```java
import java.util.*;

public class Main {
    static List<String> before(List<String> films) {
        List<String> result = new ArrayList<>();
        for (String film : films) if (!film.isBlank()) result.add(film.strip());
        return result;
    }

    static List<String> after(List<String> films) {
        return films.stream().filter(f -> !f.isBlank()).map(String::strip).toList();
    }

    public static void main(String[] args) {
        List<String> films = List.of(" Up ", "", "Alien");
        System.out.println(before(films).equals(after(films)));
        before(films).add("Extra");
        try {
            after(films).add("Extra");
            System.out.println("added");
        } catch (UnsupportedOperationException e) {
            System.out.println("not modifiable");
        }
    }
}
```
ANSWER: `true` and `not modifiable`. The contents are the same, but `toList()` returns a list that cannot be changed. For callers that add something, this is a change of behaviour.
WHY: Behaviour is more than the return value: mutability, exceptions, order and side effects belong to it too. The new version is better, but the callers must be checked. `Collectors.toList()` returns a modifiable `ArrayList` at present, though this is not guaranteed.

## SCENARIO HARD
You are to add a new discount to a method of 800 lines without tests. The deadline is in three days. The team suggests rewriting the class completely. What do you do?
ANSWER: No rewrite with this deadline. I make only the affected place safe and changeable.
- Find the place where the discount belongs, and its inputs and outputs.
- Record characterisation tests for this area, if possible with real orders. If the database or the clock is in the way, create a seam for it, for example with a parameter.
- Extract the discount calculation with the IDE into a method, then into a class of its own. Commit separately.
- Build the new discount there, test-driven, as a second commit.
- Leave the rest as it is, and note the next sensible steps.
- Deliver behind a switch, and compare results for a few days if money is involved.
WHY: Afterwards, the class is a little better and the deadline has been met. With ten such changes, it is divided without a project ever having been necessary. A rewrite under time pressure loses special cases that nobody has written down.
