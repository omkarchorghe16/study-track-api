# Topic: Testing

# Lesson

## TEXT Big picture
A test is a small program that checks whether another program does what it should. Its real value does not show on the day it is written, but a year later: somebody changes a line, and within seconds knows whether anything has broken. Without tests, every change is a risk, so that nobody dares to tidy up any more, and the code gets worse every month. But tests cost time too, and bad ones cost more than they bring. So the question is not "how many tests?", but "which ones give the most certainty for the least effort?". This topic shows the tools of the Java world for this, and when each one is the right choice.

## TEXT Level 1: Basics
Think of building a car. Each screw is checked by itself: quick and cheap. Then the brakes are tested on a test bench, together with the pedal and the cable. At the end, somebody drives a round. If you only did the round, you would hear a noise and not know where it came from. If you only checked screws, you would not notice that the pedal does not reach the brake.

A good mixture has many small checks, some of assembled parts, and a few complete rounds.

## TABLE Key terms
| Term | Meaning | Example |
| Unit test | One rule, without surroundings | Calculate discount |
| Integration test | Several parts together | Repository and database |
| End-to-end test | The whole system from outside | Buy a ticket |
| Test double | Replacement for a real part | Mock, fake |
| Assertion | Expected equals actual | assertEquals |
| Flaky | Sometimes red without a reason | Time, order |
| Coverage | Executed share of the code | 80 percent |

## CODE First example
Every test has three parts: prepare, act, check. The name states the rule.
```java
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GroupDiscountTest {
    static int totalCents(int priceCents, int tickets) {
        int total = priceCents * tickets;
        return tickets >= 10 ? total * 90 / 100 : total;
    }

    @Test
    void groupsOfTenGetTenPercentOff() {
        int tickets = 10;                                  // prepare
        int total = totalCents(1000, tickets);             // act
        assertEquals(9000, total);                         // check
    }

    @Test
    void ninePayTheFullPrice() {                           // the value directly next to the limit
        assertEquals(9000, totalCents(1000, 9));
    }
}
```

## STEPS Level 2: Working knowledge
A good test:
1. Checks one rule. If it is red, the name already says what is broken.
2. Is quick. Hundreds per second for rules without surroundings.
3. Always gives the same result: no real time, no chance, no network.
4. Does not depend on other tests or on their order.
5. Checks behaviour visible from outside, not how it is achieved inside.

Which cases?
6. The normal case.
7. The limits: 0, 1, exactly at the limit, directly next to it.
8. The errors: empty, null, too large, not found.
9. Every error that occurred in operation. First the test that shows it, then the correction.

When do they run?
10. The quick ones after every change, on your own computer.
11. All of them in the pipeline before merging.
12. The few slow ones before or after the release.

## DIAGRAM From the change to the release
Change -> Unit tests : seconds
Unit tests -> Integration tests : minutes
Integration tests -> Contract check : partners unharmed
Contract check -> Test environment : deploy
Test environment -> End-to-end tests : few, important
End-to-end tests -> Production : release

## TEXT Level 3: Advanced
Tests should notice errors and leave changes alone. A test that has to be adapted with every restructuring, although nothing has changed for the user, is worse than none: it punishes tidying up. The usual cause is too many mocks that repeat the inside of a class.

What can be tested well depends on the design. Rules in classes without a database and without a clock are tested with one line. If the rule sits in the middle of a method that also loads, sends and saves, every test needs a whole stage set. So difficulties with testing are a hint about the design and not about the tool.

Coverage shows what has definitely not been tested. It does not show whether the rest has been tested well. Mutation tests answer this: they build in small errors and look whether a test turns red.

Flaky tests destroy trust. After the third false alarm, nobody looks any more. Take them out of the main run immediately, find the cause within days, or delete them.

## CODE Production example
The same rule with its surroundings, cut so that the rule itself needs no test double. Only time and storage come from outside.
```java
import java.time.*;
import java.util.*;

record Showing(long id, Instant start, int freeSeats) {}

/** The rule: no surroundings, therefore dozens of cases in milliseconds. */
class BookingRule {
    static final Duration CLOSES_BEFORE = Duration.ofMinutes(10);

    static Optional<String> refusal(Showing showing, int seats, Instant now) {
        if (seats < 1) return Optional.of("at least one seat");
        if (!now.isBefore(showing.start().minus(CLOSES_BEFORE))) return Optional.of("sale is closed");
        if (seats > showing.freeSeats()) return Optional.of("only " + showing.freeSeats() + " seats left");
        return Optional.empty();
    }
}

interface Showings { Optional<Showing> byId(long id); }

/** The surroundings: little logic, one test for each way through is enough. */
class BookingService {
    private final Showings showings;
    private final Clock clock;

    BookingService(Showings showings, Clock clock) {
        this.showings = showings;
        this.clock = clock;
    }

    void check(long showingId, int seats) {
        Showing showing = showings.byId(showingId).orElseThrow(() -> new NoSuchElementException("showing " + showingId));
        BookingRule.refusal(showing, seats, clock.instant()).ifPresent(reason -> {
            throw new IllegalStateException(reason);
        });
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Calculation, rule | JUnit without anything else | Quick, precise |
| Class with a neighbour | Fake or Mockito | Without surroundings |
| Controller, JSON, rights | MockMvc | Real web layer |
| SQL, migrations | Testcontainers | Real database |
| Interface between teams | Contract | Without a joint environment |
| Most important process | One end-to-end test | Everything together |

## TEXT Level 4: Architect
A strategy fits on one page: which kind of test proves what, where does it run, how long may it take? A useful limit is ten minutes from the push to the result. Beyond that, people start something else.

Invest where errors are expensive. Payment and booking deserve every kind of test. A page with internal statistics needs hardly any.

Measure the effect and not the quantity: how many errors reach production, how long does the pipeline take, how often is it red for no reason?

## TEXT A design decision
A team has 40 end-to-end tests that need 70 minutes and are red every second night. Option one: repeat red ones automatically. Option two: move the cases down, and keep only three. Option three: delete all.

Repeating hides real errors. The team chooses option two: 30 cases check rules and become unit tests, seven become tests with MockMvc or the database. The pipeline needs nine minutes, and red means broken again.

## LIST Common mistakes
- Testing everything through the surface. Slow, unstable. Move down.
- Test without an assertion. Always green. Check the result.
- Time and chance in the test. Flaky. Pass in a clock.
- Mocks for everything. Breaks with each restructuring. Real objects.
- Writing tests at the end. Does not happen. Together with the code.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why tests? | Change without fear |
| Working | What makes a good one? | One rule, quick, repeatable |
| Advanced | When does a test do harm? | Bound to the inside, flaky |
| Architect | What is your strategy? | Risk, time, levels |

## LIST Remember
- Many small, few large.
- Test behaviour, not structure.
- Limits are where errors live.
- Red must mean broken.
- Hard to test means badly cut.

# Subtopic: JUnit 5

# Lesson

## TEXT Big picture
JUnit is the framework that finds, runs and reports tests in Java. Its fifth generation, called Jupiter, consists of three parts: a platform on which build tools and IDEs build, the programming model with annotations, and a bridge for old tests. Anybody who knows JUnit 5 also knows JUnit 6, which Spring Boot 4 uses: packages and annotations are the same, Java 17 is the minimum, and old things were removed. This lesson goes from the first test to parameterised tests, the life cycle, extensions and parallel execution. The aim is not to know every annotation, but to write tests that are short, that say what they mean, and that show the cause immediately when they fail.

## TEXT Level 1: Basics
Think of the checklist of a pilot before take-off. Every item is ticked off individually. If one is not in order, it is noted, but the others are still checked. At the end, there is a list: 48 in order, 1 not.

Before each item, everything is in its initial position, so that one check does not influence the next. JUnit does exactly this: for each test method, a fresh object of the test class.

## TABLE Key terms
| Term | Meaning | Example |
| Jupiter | Programming model | @Test, @Nested |
| Platform | Base for tools | Maven, IDE |
| Life cycle | Before and after | @BeforeEach |
| Parameterised | One test, many values | @CsvSource |
| Assumption | Skip if not fulfilled | assumeTrue |
| Extension | Extends the run | MockitoExtension |
| Tag | Label for selecting | slow |

## CODE First example
One rule, several values: the limits are visible at a glance, and each row is a test of its own in the report.
```java
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import static org.junit.jupiter.api.Assertions.*;

class AgeLimitTest {
    static boolean mayWatch(int age, int limit) {
        if (age < 0) throw new IllegalArgumentException("age must not be negative");
        return age >= limit;
    }

    @ParameterizedTest(name = "age {0} with limit {1}: {2}")
    @CsvSource({"15, 16, false", "16, 16, true", "17, 16, true", "0, 0, true"})
    void limitIsInclusive(int age, int limit, boolean expected) {
        assertEquals(expected, mayWatch(age, limit));
    }

    @Test
    void negativeAgeIsRefused() {
        var error = assertThrows(IllegalArgumentException.class, () -> mayWatch(-1, 16));
        assertEquals("age must not be negative", error.getMessage());
    }
}
```

## STEPS Level 2: Working knowledge
The run for every test method:
1. BeforeAll once per class, static.
2. A new object of the test class.
3. BeforeEach, then the test, then AfterEach, even if the test fails.
4. AfterAll once at the end.

Choosing the values:
5. ValueSource for a single value, CsvSource for small tables, EnumSource for all values of an enum.
6. MethodSource if objects are needed.
7. NullAndEmptySource for texts and lists, which are forgotten most often.

Checking:
8. assertThrows returns the exception, so that you can check its message.
9. assertAll shows all deviations at once instead of only the first.
10. For collections and texts, AssertJ is more readable and gives better messages. Spring Boot supplies it.

Structure:
11. Nested groups cases by situation: "when sold out".
12. TempDir supplies a folder that is deleted afterwards.
13. Tag separates slow tests from quick ones.

## DIAGRAM Life cycle of a test class
BeforeAll -> New object : once per class
New object -> BeforeEach : for each test
BeforeEach -> Test method : prepared
Test method -> AfterEach : even when red
AfterEach -> New object : next test
AfterEach -> AfterAll : after the last

## TEXT Level 3: Advanced
A new object per method is what makes tests independent. With PER_CLASS, all share one object. This saves expensive preparation, but fields keep their values from one test to the next. Use it only with fields that nobody changes.

The order of methods is fixed, but deliberately not obvious. Whoever relies on it has written one test in several parts. Ordering is meant for a few integration tests, not as a cure for dependencies.

Extensions are the way to reuse preparation. They can intervene at fixed points: before and after, create parameters, handle exceptions, decide on execution. A parameter resolver supplies a finished object to the test method. Mockito, Spring and Testcontainers are attached in exactly this way.

Tests can run in parallel, with junit.jupiter.execution.parallel.enabled=true. First the default stays sequential for each class, until you permit it with a second property or with Execution. Shared things such as system properties or static fields need a ResourceLock. If parallel tests are flaky, a shared state has almost always been overlooked.

assertTimeout waits until the code is finished and then complains. assertTimeoutPreemptively interrupts, but runs the code in another thread: there, the transaction and other values bound to the thread are missing.

A class whose name does not fit is not run by Maven at all, without a warning. The usual names end in Test or Tests. With IT at the end, Failsafe is responsible.

## CODE Production example
Cases grouped by situation, objects from a method, a fixed clock and a report of all deviations at once.
```java
import java.time.*;
import java.util.stream.Stream;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

record Refund(int cents, String reason) {}

class RefundPolicy {
    private final Clock clock;
    RefundPolicy(Clock clock) { this.clock = clock; }

    Refund refund(int paidCents, Instant showStart) {
        Duration left = Duration.between(clock.instant(), showStart);
        if (left.isNegative() || left.isZero()) return new Refund(0, "already started");
        if (left.compareTo(Duration.ofHours(24)) >= 0) return new Refund(paidCents, "in time");
        return new Refund(paidCents / 2, "late");
    }
}

@DisplayName("Refund when cancelling")
class RefundPolicyTest {
    static final Instant NOW = Instant.parse("2026-12-30T18:00:00Z");
    RefundPolicy policy = new RefundPolicy(Clock.fixed(NOW, ZoneOffset.UTC));

    static Stream<Arguments> cases() {
        return Stream.of(
                argumentSet("exactly 24 hours", Duration.ofHours(24), 2000, "in time"),
                argumentSet("one second less", Duration.ofHours(24).minusSeconds(1), 1000, "late"),
                argumentSet("at the start", Duration.ZERO, 0, "already started"));
    }

    @ParameterizedTest
    @MethodSource("cases")
    void dependsOnTheTimeLeft(Duration left, int cents, String reason) {
        Refund refund = policy.refund(2000, NOW.plus(left));
        assertAll(
                () -> assertEquals(cents, refund.cents()),
                () -> assertEquals(reason, refund.reason()));
    }

    @Nested
    @DisplayName("with an odd amount")
    class OddAmount {
        @Test
        void halfIsRoundedDown() {
            assertEquals(999, policy.refund(1999, NOW.plusSeconds(60)).cents());
        }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Same rule, other values | ParameterizedTest | Rows instead of copies |
| Different situations | Nested | Readable report |
| Number of cases only at runtime | TestFactory | Created dynamically |
| Only useful on certain systems | Assumption, EnabledIf | Skipped, not red |
| Same preparation in many classes | Extension | No common base class |

## TEXT Level 4: Architect
Agree on a few rules: how tests are named, which library is used for assertions, which tags exist. Two styles in the same project double the effort for reading.

Use extensions instead of inheritance. A base class for all tests grows for years, and in the end each test starts everything that any of them has ever needed.

When migrating from JUnit 4, both can run side by side by means of the Vintage engine. In JUnit 6 this engine is marked as outdated. So plan the conversion, ideally automatically with OpenRewrite.

## TEXT A design decision
A suite of 3,000 unit tests needs six minutes. Option one: run in parallel. Option two: find out what is slow. Option three: only run the changed part.

The team first looks at the report: 20 tests with Thread.sleep and 15 that start a Spring context cause five of the six minutes. After the change, it needs 50 seconds. Running in parallel would have hidden the cause, and is now no longer necessary.

## LIST Common mistakes
- Static fields shared. Dependent on the order. Object per test.
- Several rules in one test. The cause is unclear. Separate.
- Exception caught in the test. Always green. assertThrows.
- Expected and actual swapped. Misleading message. Expected first.
- Class name does not fit. Never executed. Test at the end.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does BeforeEach do? | Before every test, new object |
| Working | How do you test many values? | CsvSource, MethodSource |
| Advanced | What is an extension? | Fixed points, parameters |
| Architect | How do you speed up a suite? | Measure, then parallel |

## LIST Remember
- New object for every test.
- Limits as rows of a table.
- Pass in the clock.
- Extension instead of base class.
- JUnit 6 is JUnit 5 tidied up.

# Subtopic: Mockito

# Lesson

## TEXT Big picture
A class seldom works alone. The booking service needs payment, storage and mail. In a unit test, however, no mail should be sent and no card be charged. Mockito creates replacements for such neighbours at runtime: you say what they should answer, and afterwards you check whether they were called correctly. This makes it possible to produce cases that hardly ever occur in reality, such as a failure of the payment provider at the exact wrong moment. The tool is easily learned and just as easily overused: a test full of mocks often only checks that the code is written as it is written. This lesson shows both, the use and the measure.

## TEXT Level 1: Basics
Think of a fire drill. Nobody sets the house on fire. Somebody plays the fire brigade and answers on the phone as agreed. Afterwards you check: was the call made, and was the right address given?

The play-acting shows whether your own people act correctly. It does not show whether the real fire brigade would come. For that, another check is needed.

## TABLE Key terms
| Term | Meaning | Example |
| Mock | Replacement, answers as instructed | Payment provider |
| Stubbing | Laying down the answer | when, thenReturn |
| Verify | Was it called? | verify(mail).send |
| Spy | Real object, partly replaced | Rarely needed |
| Captor | Holds the passed argument | Content of the mail |
| Fake | Simple real implementation | Map instead of database |

## CODE First example
The provider refuses: the booking must not be saved, and the customer must get no confirmation.
```java
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

interface PaymentProvider { boolean charge(String card, int cents); }
interface Mailer { void send(String to, String text); }

class Checkout {
    private final PaymentProvider provider;
    private final Mailer mailer;
    Checkout(PaymentProvider provider, Mailer mailer) { this.provider = provider; this.mailer = mailer; }

    boolean buy(String card, int cents, String email) {
        if (!provider.charge(card, cents)) return false;
        mailer.send(email, "Paid: " + cents);
        return true;
    }
}

@ExtendWith(MockitoExtension.class)
class CheckoutTest {
    @Mock PaymentProvider provider;
    @Mock Mailer mailer;
    @InjectMocks Checkout checkout;

    @Test
    void noMailWhenPaymentIsRefused() {
        when(provider.charge("card-1", 2400)).thenReturn(false);

        assertFalse(checkout.buy("card-1", 2400, "ada@example.com"));

        verifyNoInteractions(mailer);
    }
}
```

## STEPS Level 2: Working knowledge
Laying down answers:
1. when(x.method()).thenReturn(value).
2. thenThrow for errors. For methods without a result: doThrow(...).when(x).method().
3. thenReturn(a, b) for consecutive calls, the last one remains.
4. thenAnswer if the answer depends on the argument.
5. Without an instruction: null, 0, false, empty collection, empty Optional.

Checking calls:
6. verify(x).method(...) means exactly once.
7. times, never, atLeastOnce for other numbers.
8. InOrder if the order matters to the business: first charge, then send.
9. ArgumentCaptor if you want to check the content of an object.

With matchers such as any or eq:
10. Either all arguments with matchers or none.

Deciding what to replace:
11. Replace: network, time, chance, mail, payment.
12. Do not replace: records, lists, your own rules. Use the real ones.

## DIAGRAM A test with a replaced neighbour
Test -> Mock provider : lay down the answer
Test -> Checkout : buy
Checkout -> Mock provider : charge
Mock provider -> Checkout : refused
Checkout -> Test : result false
Test -> Mock mailer : verify not called

## TEXT Level 3: Advanced
Check states where possible, and calls only where the call itself is the result. "A mail was sent" is a result. "findById was called once" is a detail. If somebody loads two bookings at once in future, such a test becomes red although everything is correct.

Do not mock what does not belong to you. If you imitate the HTTP client of a library, you check your idea of it and not its behaviour. Better: your own small interface around it, a mock for that, and one test of the real implementation, for example against WireMock.

The extension is strict: instructions that no test has used cause an error. This is helpful, since they are usually remains or a sign that the code takes a different path from the one you think. Lenient switches this off, and should be a rare exception.

Since Mockito 5, final classes and static methods can be replaced by default. That it is possible is no recommendation. Whoever has to replace a static method with mockStatic should usually pass in an object instead, for example a Clock instead of Instant.now().

A spy calls the real method while you are laying down the answer with when(spy.method()). With doReturn(...).when(spy) this does not happen. A need for spies mostly means that a class does two things.

From Java 21 on, the JVM warns that Mockito loads an agent at runtime. In future versions this will be forbidden, so state it as an agent in the build.

## CODE Production example
Cases that hardly occur in reality: a failure after charging. The money must be returned, with exactly the number of the charge.
```java
import org.junit.jupiter.api.Test;
import org.mockito.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

interface Provider { String charge(int cents); void refund(String chargeId); }
interface Bookings { void save(Booking booking); }
record Booking(String showing, int cents, String chargeId) {}

class BookingProcess {
    private final Provider provider;
    private final Bookings bookings;
    BookingProcess(Provider provider, Bookings bookings) { this.provider = provider; this.bookings = bookings; }

    void book(String showing, int cents) {
        String chargeId = provider.charge(cents);
        try {
            bookings.save(new Booking(showing, cents, chargeId));
        } catch (RuntimeException e) {
            provider.refund(chargeId);
            throw e;
        }
    }
}

class BookingProcessTest {
    final Provider provider = mock();
    final Bookings bookings = mock();
    final BookingProcess process = new BookingProcess(provider, bookings);

    @Test
    void moneyIsReturnedWhenSavingFails() {
        when(provider.charge(2400)).thenReturn("ch-7");
        doThrow(new IllegalStateException("database down")).when(bookings).save(any());

        assertThrows(IllegalStateException.class, () -> process.book("alien-20h", 2400));

        InOrder order = inOrder(provider, bookings);
        order.verify(provider).charge(2400);
        order.verify(bookings).save(any());
        order.verify(provider).refund("ch-7");
    }

    @Test
    void bookingCarriesTheChargeNumber() {
        when(provider.charge(anyInt())).thenReturn("ch-8");
        process.book("alien-20h", 1200);

        ArgumentCaptor<Booking> saved = ArgumentCaptor.captor();
        verify(bookings).save(saved.capture());
        assertEquals(new Booking("alien-20h", 1200, "ch-8"), saved.getValue());
        verify(provider, never()).refund(any());
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Call itself is the result | Mock and verify | Mail, message |
| Neighbour only supplies data | Stub or a real object | Do not check calls |
| Storage used in many tests | Fake with a map | Behaves sensibly |
| Foreign HTTP interface | WireMock | Real client is tested too |
| SQL | Real database | A mock proves nothing |

## TEXT Level 4: Architect
Many mocks are a measure of coupling. If a test needs eight, the class has eight neighbours. The answer is not a better tool, but a different cut: rules in a class without neighbours, coordination in a thin one.

For important interfaces, supply a common fake together with the code, and check it with the same tests as the real implementation. Then twenty teams do not invent twenty different replacements that all behave a little differently.

## TEXT A design decision
Tests of the booking service mock the repository. After changing a query, all are green, and in production it fails. Option one: more verify calls. Option two: a fake for rules, and one test per query with a real database. Option three: all tests with the database.

Option one checks the same idea twice. Option three is slow. The team chooses option two. The rules run in milliseconds, and the SQL is checked where it is executed.

## LIST Common mistakes
- Checking every call. Breaks when tidying up. Only results.
- Mocking values and lists. Unreadable. Real objects.
- Matchers and values mixed. Error. Use eq.
- when on a spy. Real call. doReturn.
- Mock for SQL. Green although wrong. Real database.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a mock for? | Replace a neighbour |
| Working | How do you check the content? | ArgumentCaptor |
| Advanced | Why strict stubs? | Remains, wrong path |
| Architect | What do many mocks tell you? | Coupling, other cut |

## LIST Remember
- Replace the outside, not the rules.
- Check results rather than calls.
- Do not mock foreign libraries.
- Unused instructions are a hint.
- Many mocks, bad cut.

# Questions

## CODE_OUTPUT MEDIUM
No answers have been laid down. What is printed?
```java
import java.util.*;
import static org.mockito.Mockito.mock;

public class Main {
    interface Films {
        String title(long id);
        int count();
        boolean exists(long id);
        List<String> all();
        Optional<String> find(long id);
        Integer rating(long id);
    }

    public static void main(String[] args) {
        Films films = mock(Films.class);
        System.out.println(films.title(1) + " " + films.count() + " " + films.exists(1) + " " + films.all()
                + " " + films.find(1) + " " + films.rating(1));
    }
}
```
ANSWER: `null 0 false [] Optional.empty 0`. For objects such as `String`, the answer is `null`; for numbers (also wrappers such as `Integer`) 0; collections and `Optional` are empty.
WHY: These defaults keep tests short. But they can also hide something: if you forget to lay down `exists`, the test silently goes the "does not exist" way. If a `NullPointerException` occurs in the tested code, a missing instruction is the first suspicion.

## MULTIPLE_CHOICE MEDIUM
What happens with `when(provider.charge(anyString(), 2400)).thenReturn(true);`?
OPTIONS:
( ) It works: the first argument is arbitrary, the second must be 2400
( ) The second argument is ignored
(*) An `InvalidUseOfMatchersException`, because matchers and plain values are mixed
( ) A compilation error
ANSWER: As soon as one argument uses a matcher, all must: `charge(anyString(), eq(2400))`.
WHY: Matchers do not return anything useful, but register themselves in the background. Mockito then finds one matcher for two arguments and cannot assign it. Because the error is sometimes only reported at the next use of Mockito, it can appear in a different place from where it was caused.

## CODE_OUTPUT HARD
What is printed?
```java
import static org.mockito.Mockito.*;

public class Main {
    static class Prices {
        int calls = 0;
        int of(String film) { calls++; System.out.print("real "); return 1000; }
    }

    public static void main(String[] args) {
        Prices a = spy(new Prices());
        when(a.of("Alien")).thenReturn(1);
        System.out.print(a.of("Alien") + " " + a.of("Heat") + " | ");

        Prices b = spy(new Prices());
        doReturn(2).when(b).of("Alien");
        System.out.println(b.of("Alien") + " " + b.calls);
    }
}
```
ANSWER: `real real 1 1000 | 2 0`. The first "real" comes from laying down the answer: `a.of("Alien")` is really carried out there. The second comes from `a.of("Heat")`, for which no answer exists. With `doReturn`, the real method is never called.
WHY: The output "real" appears before "1 1000", because the whole expression is evaluated first and only then printed. With a spy whose real method charges a card or throws an exception, `when(...)` is dangerous. Therefore always use `doReturn` with spies.

## CODING MEDIUM
`ReminderService.remind(Booking)` calls `mailer.send(Message)`. Write a test that checks that the message goes to the customer and contains the title of the film, without fixing the exact wording.
ANSWER: Capture the message with an `ArgumentCaptor`, and check only what matters.
WHY: `verify(mailer).send(new Message("ada@example.com", "Dear Ada, ..."))` would make every correction of the wording turn the test red. As an alternative, there is `argThat(m -> m.text().contains("Alien"))`; the captor, however, gives a more understandable message in case of a failure.
EXAMPLE:
```java
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

record Booking(String email, String film) {}
record Message(String to, String text) {}
interface Mailer { void send(Message message); }

class ReminderService {
    private final Mailer mailer;
    ReminderService(Mailer mailer) { this.mailer = mailer; }
    void remind(Booking booking) {
        mailer.send(new Message(booking.email(), "Do not forget: " + booking.film() + " starts soon"));
    }
}

class ReminderServiceTest {
    @Test
    void customerIsRemindedOfTheFilm() {
        Mailer mailer = mock();

        new ReminderService(mailer).remind(new Booking("ada@example.com", "Alien"));

        ArgumentCaptor<Message> sent = ArgumentCaptor.captor();
        verify(mailer).send(sent.capture());
        assertEquals("ada@example.com", sent.getValue().to());
        assertTrue(sent.getValue().text().contains("Alien"));
    }
}
```

## THEORY MEDIUM
A test fails with `UnnecessaryStubbingException`. What does this mean, and why is it not a good idea to simply switch the check off?
ANSWER: With `MockitoExtension`, an answer was laid down that nobody asked for during the test. Either it is a remnant and can be deleted, or the tested code takes a different path from the one expected, for example because it returned earlier or called with other arguments. In the second case, the test may be green although it does not check what its name promises.
WHY: `lenient()` or `Strictness.LENIENT` hides both. A frequent legitimate reason is preparation in `@BeforeEach` that not every test needs: then move it to the tests concerned, or into a nested class.

## CODING HARD
Instead of mocking a repository in 30 tests, write a fake for it: `save` assigns a number for new bookings, `findById`, `findByEmail` sorted by number. It must behave like a real database, in that changes to a returned object do not change the stored state.
ANSWER: An implementation with a map. Because records are immutable, a returned object cannot change the store.
WHY: With a fake, tests read like stories: save, act, look at the state. Nobody has to know which method of the repository is called internally. If the entities are mutable, `save` and `find` must copy them, otherwise tests are green although a `save` is missing. So that the fake does not deviate from reality, let the same tests run against the fake and against the real repository.
EXAMPLE:
```java
import java.util.*;

record StoredBooking(Long id, String email, String film) {
    StoredBooking withId(long id) { return new StoredBooking(id, email, film); }
}

interface BookingRepository {
    StoredBooking save(StoredBooking booking);
    Optional<StoredBooking> findById(long id);
    List<StoredBooking> findByEmail(String email);
}

class InMemoryBookings implements BookingRepository {
    private final SortedMap<Long, StoredBooking> rows = new TreeMap<>();
    private long next = 1;

    @Override public StoredBooking save(StoredBooking booking) {
        StoredBooking stored = booking.id() == null ? booking.withId(next++) : booking;
        rows.put(stored.id(), stored);
        return stored;
    }

    @Override public Optional<StoredBooking> findById(long id) { return Optional.ofNullable(rows.get(id)); }

    @Override public List<StoredBooking> findByEmail(String email) {
        return rows.values().stream().filter(b -> b.email().equals(email)).toList();
    }
}
```

## SCENARIO HARD
A colleague divides a large service class into two without changing its behaviour. 60 of 80 tests become red. All of them use up to twelve mocks and check with `verify` almost every call. What do you conclude, and what do you do?
ANSWER: The tests check the structure and not the behaviour. They have stopped a correct change, and would possibly not have noticed a wrong one.
- For the restructuring: a few tests at the outer boundary (service with a fake storage, or MockMvc with a real database) that record the present behaviour. Then restructure under their protection.
- Go through the 60 tests: which rule is each supposed to check? Rules move into a class without neighbours, and get tests without any mock.
- Delete `verify` for reading calls. Keep it only for effects to the outside: mail, message, payment.
- Replace mocks for storage by one fake.
- Tests that check nothing but the sequence of calls are deleted without replacement.
- Agree in the team: more than three mocks are a reason to talk about the design.
WHY: The benefit of a test is that it survives changes. If it has to be rewritten each time, it does not protect, but doubles the work.

# Subtopic: Spring Boot tests

# Lesson

## TEXT Big picture
With Spring, a lot happens between your lines: beans are connected, JSON is converted, transactions are opened, rights are checked. A plain unit test sees nothing of this. On the other hand, starting the entire application for each test takes seconds. Spring Boot offers a middle way: slices, which only start the part under test, such as the web layer or the database access. In addition, a started context is reused for all tests with the same configuration. Whoever knows both has thousands of tests that finish in minutes. Whoever does not wonders why the pipeline takes half an hour. This lesson shows the choice and its costs.

## TEXT Level 1: Basics
Think of a theatre. An actor can rehearse their text alone at home: that is the unit test. For a scene, only the stage and two colleagues are needed: that is a slice. For the dress rehearsal, everything is there: light, music, audience.

Nobody holds a dress rehearsal because of a single sentence. And if the stage is already set up, the next scene is rehearsed on it, rather than dismantling everything first.

## TABLE Key terms
| Term | Meaning | Example |
| Context | All connected beans | Started application |
| Slice | Only one layer | @WebMvcTest |
| Context cache | Reuse for equal configuration | Once for 200 classes |
| MockitoBean | Bean replaced by a mock | Payment provider |
| Test property | Setting for tests | Address of WireMock |
| Service connection | Address from a container | Database |

## CODE First example
Three sizes for the same application, without Spring Security. Always take the smallest one that can show the error.
```java
class PriceRuleTest {                                    // milliseconds: no Spring at all
    @Test void childrenPayHalf() {
        assertThat(new PriceRule().priceCents(1000, 9)).isEqualTo(500);
    }
}

@WebMvcTest(PriceController.class)                       // web layer only
class PriceControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean PriceService prices;

    @Test void answersWithThePrice() throws Exception {
        when(prices.priceCents("alien", 9)).thenReturn(500);
        mvc.perform(get("/prices/alien?age=9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cents").value(500));
    }
}

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient                             // everything, with a real server
class ShopTest {
    @Autowired RestTestClient client;

    @Test void priceForAChild() {
        client.get().uri("/prices/alien?age=9").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.cents").isEqualTo(500);
    }
}
```

## STEPS Level 2: Working knowledge
Choosing the size:
1. Rule or calculation: no Spring. Create the object with new.
2. Mapping, validation, JSON, error answers, rights: WebMvcTest.
3. Queries, mappings, migrations: DataJpaTest or JdbcTest with a real database.
4. Client for a foreign interface: RestClientTest, or WireMock.
5. Interaction of everything: SpringBootTest, only a few.

Replacing:
6. MockitoBean replaces a bean in the context. The old MockBean no longer exists since Boot 4.
7. Settings with properties at the annotation or an application-test file.

Boot 4 has separate modules:
8. spring-boot-starter-webmvc-test for MockMvc and WebMvcTest, spring-boot-starter-data-jpa-test for DataJpaTest, and so on.
9. SpringBootTest alone supplies neither MockMvc nor a client. Add AutoConfigureMockMvc or AutoConfigureRestTestClient.

Keeping it quick:
10. Same configuration for as many classes as possible, so that the context is reused.
11. Avoid DirtiesContext: it throws the context away.

## DIAGRAM Which test for which question
Question -> Plain JUnit : a rule
Question -> WebMvcTest : HTTP and JSON
Question -> DataJpaTest : SQL and mapping
Question -> SpringBootTest : everything together
WebMvcTest -> Context cache : small context
DataJpaTest -> Context cache : small context
SpringBootTest -> Context cache : full context

## TEXT Level 3: Advanced
The context cache compares the whole configuration: classes, profiles, properties and also every MockitoBean. If 40 test classes each replace a different combination of beans, 40 contexts are started. A common base annotation with the usual replacements can turn this into two or three. The number of contexts is shown by the log category org.springframework.test.context.cache on DEBUG.

Up to 32 contexts are kept by default. Each has its connection pool and its threads. Since Spring Framework 7, contexts that are not in use are paused, so that their scheduled tasks do not disturb the others.

Transactional on a test rolls back at the end. This is convenient, but has two weaknesses. Whatever only happens on commit is not seen: checks deferred by the database, events after commit. Because everything runs in one session, a missing query also remains hidden, as Hibernate simply returns the object from memory. Call flush and clear before checking. And with a real server (RANDOM_PORT), nothing is rolled back at all, since the request runs in another thread with its own transaction.

A test with SpringBootTest finds the configuration by searching upwards for the class with SpringBootApplication. Additional annotations on this class, such as EnableJpaAuditing, also affect every slice. So put them in a configuration class of their own.

Asynchronous things need waiting until a condition is fulfilled, for example with Awaitility, and never a fixed pause.

## CODE Production example
One annotation for all large tests, so that all of them share the same context, and a way to clean up that also works with a real server.
```java
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ActiveProfiles("test")
@MockitoBean(types = {PaymentProvider.class, Mailer.class})        // always the same replacements
@ExtendWith(CleanDatabase.class)
@interface ShopIntegrationTest {}

/** Empties all tables before each test; the migrations are carried out only once. */
class CleanDatabase implements BeforeEachCallback {
    @Override
    public void beforeEach(ExtensionContext context) {
        JdbcTemplate jdbc = SpringExtension.getApplicationContext(context).getBean(JdbcTemplate.class);
        String url = jdbc.execute((Connection c) -> c.getMetaData().getURL());
        if (!url.contains("test")) throw new IllegalStateException("refusing to empty " + url);
        List<String> tables = jdbc.queryForList("""
                select quote_ident(schemaname) || '.' || quote_ident(tablename) from pg_tables
                where schemaname = 'public' and tablename <> 'flyway_schema_history'""", String.class);
        if (!tables.isEmpty()) jdbc.execute("truncate " + String.join(", ", tables) + " restart identity cascade");
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| How do I check status and JSON? | MockMvc |
| Why 403 in the test? | MockMvc |
| How do I test rights? | MockMvc |
| Real database in the test? | Testcontainers |
| Why is the start so slow? | Testcontainers |
| Replacing a neighbour without Spring? | Mockito |

## TEXT Level 4: Architect
Keep the time of the pipeline in view like any other key figure. Count the started contexts: each new one needs a reason.

Structure the application so that slices are possible. If the web layer accesses the database directly, there is no web layer that can be tested alone. Spring Modulith goes further and starts a single business module with ApplicationModuleTest.

Decide what is allowed to be replaced in large tests. Usual rule: only what lies outside your own system. If your own services are replaced too, the large test loses its meaning.

## TEXT A design decision
A suite with 180 SpringBootTest classes needs 34 minutes. The log shows 61 contexts. Option one: more computers. Option two: a common annotation and moving simple cases to slices. Option three: running in parallel.

Option one costs money every month, and option three leads to conflicts in the shared database. The team chooses option two. Four contexts remain, 90 classes become slices or plain unit tests, and the run needs seven minutes.

## LIST Common mistakes
- SpringBootTest for a rule. Slow. Plain JUnit.
- Different MockitoBeans everywhere. Many contexts. Common annotation.
- Relying on rollback with a real server. Data remain. Clean up.
- DirtiesContext as a cure. Slow. Find the cause.
- Annotations on the main class. Slices break. Own configuration.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does SpringBootTest do? | Starts the whole context |
| Working | When a slice? | One layer, quicker |
| Advanced | How does the context cache work? | Configuration as the key |
| Architect | Suite takes 30 minutes? | Count contexts, move down |

## LIST Remember
- Always the smallest size.
- Same configuration, one context.
- Replace only what is outside.
- Rollback hides what happens at commit.
- Wait for conditions, never for time.

# Subtopic: Spring Boot tests › MockMvc

# Lesson

## TEXT Big picture
Most errors of a web interface are not in the rule but at the edge: a wrong status, a date in the wrong format, a missing check of the input, an address that anybody can call. A test of the controller method as an ordinary Java method sees none of this. MockMvc sends a request through the real web layer of Spring, with mapping, conversion, validation, error handling and security, but without a network and without a server. This makes the test quick and nevertheless realistic. This lesson shows both ways of writing, the classic one and the newer one with AssertJ, how to test logins and rights, and where the limits are.

## TEXT Level 1: Basics
Think of the counter of an authority. You want to check whether the counter works: does it accept the right form, does it refuse an incomplete one, does it ask for an identity card? For this, you do not need the archive in the cellar. Somebody behind the counter plays the archive and says "found" or "not found".

And you do not have to travel through the city first. You are standing directly at the counter. How the bus gets there is not checked by this.

## TABLE Key terms
| Term | Meaning | Example |
| perform | Send a request | get("/films/7") |
| andExpect | Check the answer | status().isOk() |
| jsonPath | Place in the JSON | $.title |
| MockMvcTester | Same with AssertJ | assertThat(mvc.get()) |
| Post processor | Changes the request | csrf(), jwt() |
| WebMvcTest | Starts only the web layer | One controller |

## CODE First example
Found, not found, invalid input. The application has no Spring Security here. With it, the security rules must be imported too, otherwise the answer is 401 (see the production example).
```java
@WebMvcTest(FilmController.class)
class FilmControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean FilmService films;

    @Test
    void filmIsShown() throws Exception {
        when(films.byId(7)).thenReturn(Optional.of(new Film(7, "Alien", LocalDate.of(1979, 5, 25))));

        mvc.perform(get("/films/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Alien"))
                .andExpect(jsonPath("$.released").value("1979-05-25"));       // the format is part of the contract
    }

    @Test
    void unknownFilmIs404() throws Exception {
        when(films.byId(8)).thenReturn(Optional.empty());

        mvc.perform(get("/films/8")).andExpect(status().isNotFound());
    }

    @Test
    void emptyTitleIsRefused() throws Exception {
        mvc.perform(post("/films").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "", "released": "1979-05-25"}"""))
                .andExpect(status().isBadRequest());
        verify(films, never()).add(any());
    }
}
```

## STEPS Level 2: Working knowledge
What each endpoint deserves:
1. The good case with status and the most important fields.
2. Not found, and invalid input.
3. Without a login: 401. With the wrong rights: 403.
4. When creating: 201 and the Location header.

What not to repeat:
5. All combinations of business rules. They are checked without the web layer.
6. Every field of a large answer. A few, or a comparison with a file.

Security in tests:
7. If Spring Security is on the classpath, the slice applies it.
8. Your own SecurityFilterChain must be included, for example with Import.
9. WithMockUser for a user with roles, jwt() for tokens.
10. For POST with sessions, csrf() is needed, otherwise 403.

Searching for errors:
11. andDo(print()) shows request and answer.
12. If the exception is missing: getResolvedException in the result.

## DIAGRAM Way of a request in the test
Test -> MockMvc : perform
MockMvc -> Security filters : login, rights
Security filters -> DispatcherServlet : permitted
DispatcherServlet -> Controller : mapping, validation
Controller -> Mocked service : call
Controller -> Test : status and JSON

## TEXT Level 3: Advanced
MockMvcTester, available since Spring Framework 6.2, links MockMvc with AssertJ. The advantages: no throws Exception, one single way of checking, and exceptions become part of the result. A request that ends in an unhandled exception does not break the test off, but can be checked with hasFailed. Both ways can exist side by side.

What is missing without a server: Tomcat with its limits for header and body, compression, real connections, and the redirection to the error page. If a filter calls sendError, the test sees the status but an empty body, whereas the real server sends JSON from the error controller. If these things matter, one test with a real port is needed.

RestTestClient (since Spring Framework 7) has one way of writing for both: bound to MockMvc or to a running server. So a test can move from the slice to the large test almost without changes.

Asynchronous controllers return at once, and the result comes later. With the classic style, asyncDispatch is necessary. MockMvcTester waits by itself.

A slice loads controllers, advice, filters, converters and WebMvcConfigurer, but no services and repositories. If a test fails with a missing bean, the controller needs something that has to be replaced or imported.

Do not test the framework. That a number in the path is converted into a long is the task of Spring.

## CODE Production example
Rights and errors, as they matter in operation: written with MockMvcTester, with the security rules of the application.
```java
@WebMvcTest(BookingController.class)
@Import(ApiSecurity.class)
class BookingRightsTest {
    @Autowired MockMvcTester mvc;
    @MockitoBean BookingService bookings;
    @MockitoBean JwtDecoder decoder;                               // no token server in the test

    @Test
    void withoutTokenNobodyGetsIn() {
        assertThat(mvc.get().uri("/bookings/501")).hasStatus(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(bookings);
    }

    @Test
    void ownerSeesTheBooking() {
        when(bookings.find(501, "ada")).thenReturn(Optional.of(new BookingView(501, "Alien")));

        assertThat(mvc.get().uri("/bookings/501").with(jwt().jwt(token -> token.subject("ada"))))
                .hasStatusOk()
                .bodyJson().extractingPath("$.film").isEqualTo("Alien");
    }

    @Test
    void foreignBookingLooksLikeAMissingOne() {
        when(bookings.find(501, "ben")).thenReturn(Optional.empty());

        assertThat(mvc.get().uri("/bookings/501").with(jwt().jwt(token -> token.subject("ben"))))
                .hasStatus(HttpStatus.NOT_FOUND);                  // 403 would reveal that it exists
    }

    @Test
    void refundNeedsItsOwnRight() {
        var request = mvc.post().uri("/bookings/501/refund");
        assertThat(request.with(jwt())).hasStatus(HttpStatus.FORBIDDEN);
        verify(bookings, never()).refund(anyLong());
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Status, JSON, validation | MockMvc in a slice | Quick, real web layer |
| New tests with AssertJ | MockMvcTester | Shorter, no exception |
| Same test with and without server | RestTestClient | One way of writing |
| Limits of the server, error page | RANDOM_PORT | Real server |
| Foreign service from outside | RestAssured | Without Spring |

## TEXT Level 4: Architect
Tests of the edge are the documentation of the interface. With Spring REST Docs, examples for the documentation are created from exactly these tests. They cannot become outdated, since the test would be red.

Rights deserve a systematic test: go through all mappings of the application, and check that each one refuses a call without a login, apart from a short list of public ones. This finds the endpoint that somebody has forgotten, which no individual test can do.

## TEXT A design decision
After a change to the JSON library, dates were suddenly numbers, and an app of a partner broke. Option one: check every field in every test. Option two: one test per type of answer with a stored JSON file. Option three: only end-to-end tests.

Option one is laborious to maintain. The team chooses option two: one comparison per answer type. If the format changes, the difference is visible in the review, and somebody has to agree to it deliberately.

## LIST Common mistakes
- Controller called as a method. Mapping and rights untested. MockMvc.
- Security switched off in the test. Gaps not noticed. Import the rules.
- Business rules tested through JSON. Slow. Test directly.
- Only the good case. Errors occur at the edge. 400, 401, 403, 404.
- Whole answer as a text comparison. Order breaks it. Compare JSON.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is MockMvc? | Web layer without a server |
| Working | How do you test rights? | jwt, WithMockUser, 401 and 403 |
| Advanced | What is not covered? | Server, error page, network |
| Architect | How do you find open endpoints? | Go through all mappings |

## LIST Remember
- The edge is where errors live.
- Security belongs in the test.
- 401 without a login, 403 without a right.
- Date formats are a contract.
- One test with a real server is enough.

# Questions

## MULTIPLE_CHOICE HARD
A `@WebMvcTest` with Spring Security (login with a session) sends `mvc.perform(post("/films")...)` with `@WithMockUser(roles = "ADMIN")`. The rule permits ADMIN, but the answer is 403. What is the most probable cause?
OPTIONS:
( ) `@WithMockUser` only works with `@SpringBootTest`
( ) MockMvc does not support POST with security
(*) The CSRF token is missing; `.with(csrf())` adds it
( ) The role must be written as `ROLE_ADMIN` in the annotation
ANSWER: For changing requests, Spring Security checks a CSRF token by default. If it is missing, the answer is also 403, just like with missing rights.
WHY: `roles = "ADMIN"` adds the prefix `ROLE_` by itself. The two reasons for 403 can be distinguished with `andDo(print())` and the log of `org.springframework.security`. Do not simply switch off CSRF for the test, since then the test runs with other rules than production. For interfaces with tokens and without cookies, CSRF protection is switched off in the application itself.

## CODING HARD
Write a check that finds forgotten security rules: from a list of all mappings (method and path pattern) and a list of permitted public ones, it should call each endpoint without a login and report those that do not answer with 401. The call is passed in as a function, so that the check does not depend on Spring.
ANSWER: Replace variables in the pattern by a sample value, leave out the public ones, call each one, and collect the deviations.
WHY: In a Spring test, the mappings come from `RequestMappingHandlerMapping.getHandlerMethods()`, and the call is a `mvc.perform(...)`. The value of such a test lies in the future: it also checks the endpoint that somebody will add next month. A public list that is no longer correct should be reported too, as otherwise it grows without anybody noticing.
EXAMPLE:
```java
import java.util.*;
import java.util.function.ToIntFunction;

record Endpoint(String method, String pattern) {
    String samplePath() { return pattern.replaceAll("\\{[^/}]+}", "1").replace("/**", "/x"); }
}

class OpenEndpointCheck {
    /** call: sends the request without a login and returns the status. */
    static List<String> findings(Set<Endpoint> all, Set<Endpoint> publicOnes, ToIntFunction<Endpoint> call) {
        List<String> findings = new ArrayList<>();
        for (Endpoint endpoint : publicOnes) {
            if (!all.contains(endpoint)) findings.add("no longer exists: " + endpoint.method() + " " + endpoint.pattern());
        }
        for (Endpoint endpoint : all) {
            if (publicOnes.contains(endpoint)) continue;
            int status = call.applyAsInt(endpoint);
            if (status != 401) findings.add("open: " + endpoint.method() + " " + endpoint.pattern() + " answered " + status);
        }
        Collections.sort(findings);
        return findings;
    }
}
```

## SCENARIO HARD
All MockMvc tests are green. In production, clients get an HTML page instead of JSON for a request with an oversized header, and an empty answer for some 401. Why did the tests not notice, and how do you close the gap?
ANSWER: MockMvc ends before the server. Whatever Tomcat refuses itself never reaches the `DispatcherServlet`, and the redirection to the error page after `sendError` takes place only in the real server.
- Add a few tests with `RANDOM_PORT` and a real client: oversized header, unknown path, invalid JSON, missing token, method not permitted. Check each time for the status **and** for `Content-Type: application/problem+json`.
- For 401 and 403: an `AuthenticationEntryPoint` and an `AccessDeniedHandler` of your own that write the error format themselves. The exceptions arise in the filter, so `@RestControllerAdvice` does not see them.
- For errors of Tomcat itself, a proxy or gateway in front can supply a uniform answer; the client must nevertheless tolerate an unknown format.
- Leave the majority of tests with MockMvc. Only the differences between simulation and server need the expensive kind.
WHY: Every simulation has an edge. It is important to know it, and to place a few real tests exactly there instead of doubting all the quick ones.

# Subtopic: Spring Boot tests › Testcontainers

# Lesson

## TEXT Big picture
For years, database code was tested with H2, a small database in memory. It is quick, but it is not the one that runs in production. It does not know some functions of PostgreSQL, it locks differently, and it accepts what the real one refuses. So tests were green and production red. Testcontainers starts the real thing in a container for the duration of the test: the same database, the same version, afterwards everything is gone. It works just as well with Kafka, Redis or any other image. This lesson shows how this is connected to Spring Boot, how to avoid each class paying the starting time, and what the differences between your computer and the pipeline are.

## TEXT Level 1: Basics
Think of a cookery course. You could practise with plastic vegetables. This is clean and quick, but whether the sauce curdles is only shown on a real stove. So the school puts a real stove in the room, and clears it away after the course.

Setting up takes a few minutes. Nobody would do that for each individual dish. It is set up once in the morning, and between the dishes only wiped clean.

## TABLE Key terms
| Term | Meaning | Example |
| Container | Real service for the test | postgres:16 |
| Mapped port | Random port on the computer | 54873 |
| Wait strategy | When is it ready? | Log line, HTTP 200 |
| Ryuk | Helper that tidies up | Also after a crash |
| ServiceConnection | Passes the address to Spring | Without properties |
| Singleton | One container for all classes | Static field |

## CODE First example
A repository test with a real PostgreSQL. Spring Boot reads address, user and password from the container by itself.
```java
@DataJpaTest
@Testcontainers
class BookingRepositoryTest {
    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Autowired BookingRepository bookings;
    @Autowired TestEntityManager entities;

    @Test
    void seatCanOnlyBeBookedOnce() {
        bookings.saveAndFlush(new Booking("alien-20h", "F7"));

        assertThatThrownBy(() -> bookings.saveAndFlush(new Booking("alien-20h", "F7")))
                .isInstanceOf(DataIntegrityViolationException.class);         // the constraint of the migration
    }

    @Test
    void findsByShowing() {
        bookings.save(new Booking("alien-20h", "F8"));
        entities.flush();
        entities.clear();                                                     // really read, not from memory

        assertThat(bookings.findByShowing("alien-20h")).extracting(Booking::getSeat).containsExactly("F8");
    }
}
```

## STEPS Level 2: Working knowledge
Setting it up in Spring Boot 4:
1. Dependencies: spring-boot-testcontainers, testcontainers-junit-jupiter and testcontainers-postgresql, all for tests only. The names have started with testcontainers since version 2.
2. A container runtime such as Docker must be running.
3. A static field with Container: once for all methods of the class. Without static: a new one for every method.
4. ServiceConnection replaces manual properties. For services without support, DynamicPropertySource.

Rules:
5. The same image and the same version as in production, never latest.
6. Never fixed ports. Ask for the mapped port.
7. Let the real migrations run (Flyway, Liquibase), not ddl-auto.
8. Separate data between tests: roll back, empty tables, or use different keys.

For developing:
9. A second main class in the test sources, with SpringApplication.from(...).with(...), starts the application with containers. Or spring-boot-docker-compose, which uses a compose file.

## DIAGRAM One container for all test classes
First test class -> Container : start once
Container -> Migrations : empty schema
Migrations -> Spring context : address known
Spring context -> First test class : run tests
Spring context -> Second test class : reused
Second test class -> Ryuk : end of the run
Ryuk -> Container : remove

## TEXT Level 3: Advanced
The annotation Container ties the life of the container to the class. The context cache of Spring, however, lives across classes. If the container of the first class has stopped, while the second uses the same context, it speaks to an address that no longer exists. The error is "connection refused" in the second class, but only when all are run. The solution is a container that lives as long as the context: as a bean in a configuration class, or as a static field that is started once and never stopped by yourself.

Starting PostgreSQL usually takes a few seconds, and the migrations are often longer. So start once, and between tests only empty the tables. In PostgreSQL, a template database that is copied is even quicker.

Ready does not mean that the port is open. PostgreSQL starts twice when it is first set up. The ready-made classes know that. For your own images, state what has to be waited for: a log line, an HTTP address, or a health check.

Reuse of containers across several runs is possible for developers, if both the code and the local settings permit it. The container then remains, along with its data. It is not suitable for the pipeline.

For speed, switch off safety that a test does not need, for example fsync. The module for PostgreSQL already does this.

In the pipeline, Docker is needed there too. If the job itself runs in a container, access to the runtime must be set up, or Testcontainers Cloud be used.

## CODE Production example
One container for all tests: as beans in a configuration that every large test imports.
```java
@TestConfiguration(proxyBeanMethods = false)
class SharedContainers {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:16")
                .withCommand("postgres", "-c", "fsync=off", "-c", "log_lock_waits=on");
    }

    @Bean
    GenericContainer<?> mail() {
        return new GenericContainer<>("axllent/mailpit:v1.21")
                .withExposedPorts(1025, 8025)
                .waitingFor(Wait.forHttp("/readyz").forPort(8025).withStartupTimeout(Duration.ofSeconds(30)));
    }

    /** For services that Spring Boot does not know: set the properties yourself. */
    @Bean
    DynamicPropertyRegistrar mailProperties(GenericContainer<?> mail) {
        return registry -> {
            registry.add("spring.mail.host", mail::getHost);
            registry.add("spring.mail.port", () -> mail.getMappedPort(1025));
        };
    }
}

@SpringBootTest
@Import(SharedContainers.class)
class PurchaseTest {
    @Autowired JdbcTemplate jdbc;

    @Test
    void migrationsHaveBeenCarriedOut() {
        assertThat(jdbc.queryForObject("select count(*) from booking", Long.class)).isZero();
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| SQL, locks, migrations | Testcontainers | Real behaviour |
| Business rule | Fake | Milliseconds |
| Foreign HTTP interface | WireMock | Error cases can be set |
| Computer without a container runtime | Installed test database | Own, separate one |
| Service exists only in the cloud | Emulator or test account | Know the differences |

## TEXT Level 4: Architect
The rule "same version as in production" needs one place where it is written down. If production is updated, tests, developers' computers and pipeline should follow with one change.

A test with a real database is the best rehearsal for updates: raise the version in the tests first, and see what breaks.

Limit the number. One container per service with a handful of schemas is quick. Five for each test class make the pipeline slow and the computers of the developers hot.

## TEXT A design decision
Locally all tests are green, but in production a query fails with an error in the JSON operator. The tests use H2 in PostgreSQL mode. Option one: write the query so that both understand it. Option two: Testcontainers for all database tests. Option three: a shared test database for everybody.

Option one gives up the strengths of PostgreSQL. With option three, developers disturb each other. The team chooses option two with one shared container. The run takes 40 seconds longer, and two further errors show up on the first day.

## LIST Common mistakes
- Fixed port. Conflict in the pipeline. Mapped port.
- One container per method. Minutes. Static or as a bean.
- latest as the version. Suddenly red. Fixed version.
- Schema from entities. Migrations untested. Flyway in the test.
- Waiting with a pause. Flaky. Wait strategy.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is it for? | Real services in tests |
| Working | How does Spring get the address? | ServiceConnection |
| Advanced | Second class has no connection? | Container and context cache |
| Architect | How do you keep it quick? | One container, empty tables |

## LIST Remember
- The same database as in production.
- Start once, clean often.
- Never fixed ports.
- The container must outlive the context.
- Real migrations.

# Questions

## MULTIPLE_CHOICE MEDIUM
A test class has 12 test methods and the field `@Container PostgreSQLContainer db = ...` without `static`. What happens?
OPTIONS:
( ) The container is started once for the class
( ) The container is not started at all, because `static` is mandatory
(*) For each of the 12 methods, a new container is started and stopped again
( ) All 12 methods run in parallel in one container
ANSWER: An instance field belongs to the object, and JUnit creates a new object for every method.
WHY: That is the strictest separation, but costs the starting time twelve times. Usually, `static` is right together with cleaning up between the tests. In combination with Spring, instance fields do not work anyway, because the context needs the address before the test object is prepared.

## THEORY MEDIUM
Why does Testcontainers use random ports, and what must a test therefore never do?
ANSWER: On the computer, 5432 may already be in use, by your own database or by another test running at the same time. Therefore the port of the container is mapped to a free one, which is only known after the start. A test must never write `localhost:5432` anywhere, but has to ask for `getJdbcUrl()`, or `getHost()` and `getMappedPort(5432)`. With `@ServiceConnection`, Spring Boot does this.
WHY: A fixed port has a second danger: if the container is not running, the test may connect to the local development database and empty its tables. The host is also not always `localhost`, for example if Docker runs on another machine in the pipeline.

## CODING HARD
Write a safeguard that checks before emptying a database whether it is really a test database: the address must be local or belong to the container, the port must not be 5432, and the name of the database must end in `test`. All violations are returned.
ANSWER: Take apart the JDBC address without the prefix `jdbc:` with `URI`, and collect the violations.
WHY: Tests with `truncate` are the most dangerous code in a project. A wrong profile or a forgotten environment variable is enough, and the development database is empty. The check costs nothing and belongs directly in front of the deletion, not in a document. It is important to allow only what is known, and to refuse everything that cannot be recognised.
EXAMPLE:
```java
import java.net.URI;
import java.util.*;

class TestDatabaseGuard {
    static List<String> violations(String jdbcUrl, String containerHost) {
        if (jdbcUrl == null || !jdbcUrl.startsWith("jdbc:postgresql://")) return List.of("unknown address");
        URI uri;
        try {
            uri = URI.create(jdbcUrl.substring("jdbc:".length()));
        } catch (IllegalArgumentException e) {
            return List.of("unknown address");
        }
        List<String> violations = new ArrayList<>();
        String host = uri.getHost();
        if (host == null || !(host.equals("localhost") || host.equals("127.0.0.1") || host.equals(containerHost))) {
            violations.add("foreign host " + host);
        }
        if (uri.getPort() == -1 || uri.getPort() == 5432) violations.add("default port");
        String name = uri.getPath() == null ? "" : uri.getPath().replaceFirst("^/", "");
        if (!name.endsWith("test")) violations.add("database " + name + " is not a test database");
        return violations;
    }

    static void requireTestDatabase(String jdbcUrl, String containerHost) {
        List<String> violations = violations(jdbcUrl, containerHost);
        if (!violations.isEmpty()) throw new IllegalStateException("refusing to empty: " + violations);
    }
}
```

## MULTIPLE_CHOICE HARD
A test with `@SpringBootTest(webEnvironment = RANDOM_PORT)`, `@Transactional` and a real PostgreSQL creates a booking via HTTP. The next test finds this booking, although everything should have been rolled back. Why?
OPTIONS:
( ) PostgreSQL does not support rollback in containers
( ) `@Transactional` only works with `@DataJpaTest`
( ) The container was not restarted
(*) The request is processed in a thread of the server with its own transaction, which is committed; only the transaction of the test is rolled back
ANSWER: Transactions are bound to the thread. The test and the server are two threads.
WHY: The same applies in the other direction: data that the test has saved in its open transaction is not visible to the server. In such tests, `@Transactional` is therefore misleading. Clean up explicitly instead, by emptying the tables before each test.

## THEORY HARD
A container for your own service "sometimes" causes "connection refused" at the beginning of the tests, although the port is mapped. Explain, and name three ways to wait correctly.
ANSWER: The mapping of the port exists as soon as the container is running, but the program inside needs time until it accepts requests. Testcontainers waits for the port by default, but some programs open it before they are ready, or briefly open it during a first initialisation. Correct ways: wait for an HTTP address (`Wait.forHttp("/actuator/health/readiness")`), for a line in the log (`Wait.forLogMessage(".*Started.*\\n", 1)`), or for the health check of the image (`Wait.forHealthcheck()`). In addition, a sensible upper limit with `withStartupTimeout`.
WHY: A fixed pause is always wrong: too short on a slow computer, too long on a fast one. When it fails, look at the log of the container; `getLogs()` or a `Slf4jLogConsumer` makes it visible in the test run.

## SCENARIO HARD
Each of your 45 test classes passes individually. In a complete run, "Connection refused" occurs from the second class onwards. Each class has `@Testcontainers`, a static `@Container` with `@ServiceConnection` in a common base class. What is the reason, and what is the solution?
ANSWER: The life of two things does not match. The extension stops the container at the end of each class. Spring, however, keeps the context for the next class because its configuration is the same, including a connection pool to the old, stopped container.
- Solution 1: define the container as a `@Bean` with `@ServiceConnection` in a `@TestConfiguration`, and import it everywhere. Then it lives exactly as long as the context.
- Solution 2: a static field that is started in a static block, without `@Testcontainers` and `@Container`. Nobody stops it; Ryuk removes it at the end of the run.
- Not a solution: `@DirtiesContext` on each class. It works, but starts the context and the container 45 times.
- Then clean up between the tests, as all share one database now.
- Check afterwards in the log: how many containers and how many contexts were started?
WHY: Errors that only occur in the complete run almost always arise from something shared with a different lifetime. The question "who creates it, who ends it, and who still uses it?" leads directly to the cause.

## SCENARIO MEDIUM
Tests with Testcontainers run on all developers' computers. In the pipeline they fail with "Could not find a valid Docker environment". What do you check?
ANSWER: Testcontainers needs access to a container runtime, and this is missing or not reachable there.
- What does the job run on? On a virtual machine with Docker, it works directly. If the job itself runs in a container, there is no Docker inside.
- Options then: a Docker service next to the job (Docker-in-Docker, needs extended rights), passing in the socket of the host (practical, but gives the job control over the host), or a remote runtime such as Testcontainers Cloud.
- Is `DOCKER_HOST` set correctly, and does the user have the right to access the socket?
- Can the images be loaded? In companies, often only the internal registry is permitted: set a prefix with `TESTCONTAINERS_HUB_IMAGE_NAME_PREFIX`. Consider the download limits of Docker Hub.
- Separate these tests by name or tag, so that quick tests give results even without Docker.
- Skipping automatically if Docker is missing (`disabledWithoutDocker = true`) only locally: in the pipeline, it would silently lead to nothing being tested.
WHY: A green pipeline that has skipped all database tests is more dangerous than a red one.
