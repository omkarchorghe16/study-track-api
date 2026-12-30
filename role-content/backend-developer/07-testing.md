# Topic: Testing

# Lesson

## TEXT Big picture
A test is a program that checks another program. It answers a simple question again and again: does it still do what we agreed? Before automatic tests were common, people clicked through the application before each release, for days, and still missed errors in places nobody thought of. Today, tests are what makes frequent releases and bold changes possible. They do not prove that there are no errors, but they make sure that a known one does not come back.

## TEXT Level 1: Basics
Think of building a car. Each screw is checked on its own, then the brake as a whole, then the finished car drives a round. Nobody checks each screw by driving 500 km, and nobody sells a car because all screws were good.

Many small checks, some medium ones, few large ones: this is the well-known test pyramid. Our example is the calculation and booking of rentals in a bike rental.

## TABLE Key terms
| Term | Meaning | In the bike rental |
| Unit test | Checks a small part alone | Price for 31 minutes |
| Integration test | Checks parts together | Query with a real database |
| End-to-end test | Checks a whole way | Rent and return |
| Test double | Stand-in for a real part | False payment service |
| Flaky test | Sometimes green, sometimes red | Depends on the time |
| Coverage | Which lines were run | 82 percent |

## STEPS Level 2: Working knowledge
Choosing the right test for a change:
1. Is it logic with conditions and calculation? Unit tests.
2. Is it a query, a mapping, a transaction? Integration test with the real product.
3. Is it an agreement with another service? Contract test.
4. Is it one of the three to five most important ways of the user? One end-to-end test each.
5. Is there a number for speed? Load test.
6. Was it an error in production? First a test that shows it, then the correction.

## DIAGRAM From a change to production
Change -> Unit tests : seconds
Unit tests -> Integration tests : minutes
Integration tests -> Contract check : neighbours fit
Contract check -> End-to-end tests : few ways
End-to-end tests -> Production : release
Production -> Monitoring : real use
Monitoring -> Change : new test per error

## TEXT Level 3: Advanced
Coverage tells you what was not tested, but not whether the rest was tested well. A test without a check raises coverage and finds nothing. Mutation testing asks the better question: if I change a line on purpose, does a test turn red?

Flaky tests are worse than missing ones. After the third false alarm, nobody looks any more, and the real error passes too. Repair them, or remove them the same day. The usual causes are time, order, chance, common data and waiting with fixed pauses.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do I test logic? | Unit testing |
| How do I test with a database? | Integration testing |
| What do I replace, and how? | Mocking |
| Do two services fit together? | Contract testing |
| Can it stand the load? | Load testing |
| Should the test come first? | Test driven development |

## TEXT Level 4: Architect
Testability is a property of the design. If logic, database and network are mixed, each test needs everything. If the calculation is a function without a connection to the outside, a hundred cases run in a second.

Judge a set of tests by what it enables: how long does it take from a finished change to production, and how often does an error slip through? Not by the number of tests.

## TEXT A design decision
The tests take 50 minutes; 300 of them go through the browser. Option one: more computers. Option two: delete the tests that are slow. Option three: move the checks to where the logic is.

The team chooses option three, in steps. For each browser test it asks what it really checks. For 260 it is a rule that can be checked in milliseconds. Forty remain for real ways of the user. Option one helps immediately and is done in addition, but does not make the tests more reliable.

## LIST Common mistakes
- Only end-to-end tests. Slow and unreliable. Most checks belong further down.
- Coverage as a goal. Tests without value arise. Ask what error they would find.
- Living with flaky tests. Trust disappears. Repair at once.
- An error corrected without a test. It returns. First the red test.

## LIST Remember
- Many small, some medium, few large.
- Test at the lowest place that can find the error.
- A test must be able to fail.
- Green must mean green.
- Every error in production becomes a test.

# Subtopic: Unit testing

# Lesson

## TEXT Big picture
A unit test checks a small part of a program on its own: a function, a class, a rule. It runs in milliseconds, needs no network and no database, and names exactly the place where something is wrong. The practice became widespread in the late 1990s with tools such as JUnit by Kent Beck and Erich Gamma. Its greatest value is not finding errors at the first writing, but courage later: you can rebuild code and know within seconds whether it still does the same.

## TEXT Level 1: Basics
Think of a kitchen scale. Before using it, you put on a weight of which you know that it is exactly 500 grams. If the scale shows 500, you trust it. Perhaps you also try nothing at all, and something very heavy.

A known input, an expected result, plus the edges: that is a unit test. Our example is the price of a rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Arrange, act, assert | Prepare, do, check | Three parts of a test |
| Assertion | The check | Price is 450 |
| Edge case | Value at a border | Exactly 30 minutes |
| Parameterised test | One test, many values | Table of cases |
| Fixture | Prepared starting point | A customer with a subscription |
| Mutation test | Changes code, expects red | > becomes >= |

## CODE First example
A test in Java with JUnit. The name says what should be the case. If it turns red, one knows what is wrong from the name alone.
```java
class PriceTest {

    static long priceCents(long minutes) {
        long started = (minutes + 29) / 30;        // each started half hour
        return Math.max(1, started) * 150;
    }

    @Test
    void theFirstHalfHourCostsOneUnit() {
        assertEquals(150, priceCents(30));
    }

    @Test
    void oneMinuteMoreStartsTheNextHalfHour() {
        assertEquals(300, priceCents(31));
    }
}
```

## STEPS Level 2: Working knowledge
How to write a good test:
1. Choose one behaviour, and name the test after it.
2. Arrange: only what matters for this case. Hide the rest in a helper.
3. Act: exactly one call.
4. Assert: the result, not the way there.
5. Look for the edges: nothing, one, exactly the limit, one more, negative, very large.
6. See the test red once, or you do not know whether it can fail.
7. Bring in time, chance and files from outside, so that the test can determine them.
8. Read it again as a stranger: would you understand the rule?

## DIAGRAM What makes a part testable
Test -> Price rule : values in
Price rule -> Test : result out
Rental service -> Price rule : uses it
Rental service -> Database : elsewhere
Rental service -> Clock : passed in
Test -> Fixed clock : for the test
Fixed clock -> Price rule : known time

## TEXT Level 3: Advanced
What is a "unit"? Not necessarily one class. It is a behaviour that makes sense on its own. If the price rule uses three small helper classes, test them through the rule. Then you can reshape the inside without touching a test.

Test behaviour and not construction. A test that checks whether a certain private method was called breaks with every rebuilding, although everything is right. Such tests prevent exactly what tests are meant to make possible.

Logic in tests is dangerous. If the expected value is calculated with the same formula as in the code, both have the same error. Write down the number that a person worked out.

Separate deciding from doing. A function that decides ("this rental costs 450 and gives 4 points") returns a value and is easy to test. The thin shell around it that saves and sends needs only a few integration tests.

For rules with many combinations, ask for properties: for any number of minutes, the price never falls when the time gets longer. A tool then tries hundreds of random values and reports the smallest one that breaks the rule.

Private methods are not tested directly. If one is so complicated that you want to, it probably deserves its own class.

## CODE Production example
Tests for a rule with a table of cases and a fixed clock. This is better than ten copied methods: the rule can be read at a glance, a new case is one line, and nothing depends on the day on which the test runs.
```java
record Subscription(LocalDate validUntil) {
    boolean isActive(Clock clock) {
        return !LocalDate.now(clock).isAfter(validUntil);
    }
}

class SubscriptionTest {
    private static final Clock NOON = Clock.fixed(
            Instant.parse("2027-05-04T12:00:00Z"), ZoneOffset.UTC);

    @ParameterizedTest(name = "valid until {0}: active = {1}")
    @CsvSource({
            "2027-05-05, true",
            "2027-05-04, true",       // the last day still counts
            "2027-05-03, false"
    })
    void isActiveUpToAndIncludingTheLastDay(LocalDate validUntil, boolean expected) {
        assertEquals(expected, new Subscription(validUntil).isActive(NOON));
    }

    @Test
    void theDayDependsOnTheTimeZone() {
        Clock tokyo = Clock.fixed(Instant.parse("2027-05-04T16:00:00Z"), ZoneId.of("Asia/Tokyo"));
        assertFalse(new Subscription(LocalDate.parse("2027-05-04")).isActive(tokyo));
    }
}
```

## TABLE This or that
| Aspect | Unit test | Integration test |
| Duration | Milliseconds | Seconds |
| Finds | Wrong logic | Wrong connection |
| On red | Place is clear | Search needed |
| Choose when | Conditions, calculations | Queries, settings, frameworks |

## TEXT Level 4: Architect
Tests show the quality of the design. If a test needs 40 lines of preparation, the class has too many duties. Listen to that instead of building better helpers.

Agree on a few rules in the team: names as sentences, one behaviour per test, no fixed pauses, no dependence on order. A review looks at tests as carefully as at code.

Tests are a cost as well. Each one must be read, maintained and run. A test that has never found anything and hinders every change may be deleted. For simple passing on of data without logic, no unit test is needed.

The speed of the whole set decides whether it is used. Under ten seconds, people run it after each change; above five minutes, only the build does.

## TEXT A design decision
A class for invoices has 900 lines and no tests. It must be changed. Option one: rewrite it. Option two: change it and hope. Option three: first record its present behaviour in tests.

The team chooses option three. It collects 50 real cases with their results, and makes tests of them, including the strange ones. Then the change is made in small steps. Rewriting would lose rules that nobody remembers. If the class were only 50 lines long, normal tests by hand would be quicker.

## LIST Common mistakes
- Testing the way instead of the result. Every rebuilding breaks tests. Check what comes out.
- Using the current time. The test fails at the end of the month. Pass in a clock.
- Several behaviours in one test. After the first error, the rest stays unknown. Separate them.
- Calculating the expected value. The same error twice. Write the number.
- Never having seen it red. Perhaps it checks nothing. Break the code once on purpose.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How is a unit test built? | Arrange, act, assert; name |
| Working | Which cases do you test? | Edges, errors, typical |
| Advanced | How do you test old code? | Record behaviour, small steps |
| Architect | How much coverage is right? | Risk, mutation, no goal in itself |

## LIST Remember
- One behaviour, one name, one call.
- Edges first.
- Check results, not construction.
- Time and chance come from outside.
- Each test must have been red once.
- Hard to test means badly cut.

# Questions

## THEORY MEDIUM
Why should you see a new test fail at least once?
ANSWER: Only then do you know that it can discover the error. A test can be green for wrong reasons: the assertion is missing, the wrong method is called, the comparison is always true, or the test is not even found by the tool. I briefly break the code, look at whether the test turns red, and read the message: does it say clearly what is wrong? Then I undo it.
WHY: In test driven development this happens by itself, because the test comes first. With tests written later, one must do it deliberately.

## MULTIPLE_CHOICE MEDIUM
Bikes are free of charge up to and including 10 minutes, after that they cost money. Which test values find an accidentally wrong comparison (`<` instead of `<=`)?
OPTIONS:
(*) 10 and 11
( ) 5 and 60
( ) 1 and 100
( ) 11 and 12
ANSWER: The wrong operator differs only at exactly 10. The value 11 secures the other side. All other values give the same result with both operators.
WHY: Errors sit at the borders. Two values at the border are worth more than twenty in the middle.

## CODING MEDIUM
Write a JUnit test that checks a general property: a longer rental never costs less than a shorter one.
ANSWER: The test goes through all minutes of a day and compares each price with the previous one. It needs no expected prices, only the rule. The message contains the value at which it breaks.
WHY: Such a test finds errors at jumps, for example when a daily maximum price is wrongly applied, for which nobody has thought of an example. It adds to concrete examples and does not replace them: a price of always 0 would also fulfil this property.
EXAMPLE:
```java
class PricePropertyTest {

    static long priceCents(long minutes) {
        long started = Math.max(1, (minutes + 29) / 30);
        return Math.min(started * 150, 1_500);       // at most 15 euros per day
    }

    @Test
    void aLongerRentalNeverCostsLess() {
        for (long minutes = 1; minutes <= 24 * 60; minutes++) {
            long current = minutes;
            assertTrue(priceCents(current) >= priceCents(current - 1),
                    () -> "price falls at minute " + current);
        }
    }
}
```

## CODE_OUTPUT MEDIUM
A test calculates its expected value with the same formula as the code. What does this Python program print?
```python
def price(minutes):
    return minutes // 30 * 150        # error: should round up


def test_same_formula():
    return price(45) == 45 // 30 * 150


def test_written_number():
    return price(45) == 300


print(test_same_formula(), test_written_number())
```
ANSWER: It prints `True False`. The first test repeats the error of the code and is happy. The second compares with the number that a person worked out from the rule, and discovers it.
WHY: Tests need an independent source for the truth: an example from the business, a calculation by hand, a known table.

## SCENARIO MEDIUM
A test has been failing in the build for some time, about once in 20 runs. Locally it is always green. How do you proceed?
ANSWER: I take it out of the way of the others today, visibly and with a ticket, so that red means red again. Then I look for the source of the uncertainty: current time or time zone, random values, order of a set, tests that share data, waiting with a fixed pause, parallel execution. I run it 200 times in a loop, then in random order together with the others, and with the time zone of the build. If it only fails with others, they share a state. When it is found, I correct it in the test, or in the code: sometimes the test shows a genuine race condition.
WHY: The last possibility is the reason not simply to delete or repeat it. An automatic repetition hides exactly the errors that later occur in production once in 20 times.

## THEORY HARD
The team has 95 percent coverage, but errors keep reaching production. How can that be, and what do you measure instead?
ANSWER: Coverage only says that lines were run, not that anyone checked the result. Tests without real assertions, or that replace everything with mocks, give 100 percent and find nothing. Besides, code that is missing cannot be covered: a forgotten case has no line. I would use mutation testing for the most important modules: small changes in the code must turn a test red. And I look at the errors of the last months: at which level could a test have found them? Often it is the connection between parts, and integration tests are missing.
WHY: As soon as a number becomes a goal, it is optimised. Coverage is useful for finding untested places, not as proof of quality.

# Subtopic: Integration testing

# Lesson

## TEXT Big picture
An integration test checks whether parts that are right on their own also work together: the program with the real database, the web layer with its settings, the service with the broker. Many errors sit exactly there: a query with a typing error, a missing migration, a wrong time zone, a transaction that does not take effect. In the past, such tests were laborious, because everybody needed an installed database. With containers, a real one starts in seconds for one test run and disappears afterwards.

## TEXT Level 1: Basics
Think of an orchestra. Every musician has practised their part and plays it perfectly. Only in the common rehearsal does one notice that the violins have the sheet music in a different key.

The rehearsal is not a concert with an audience; it needs only those who play together. Our example is the storage of rentals with PostgreSQL.

## TABLE Key terms
| Term | Meaning | Small example |
| Testcontainers | Starts real programs for tests | PostgreSQL 17 |
| Test slice | Starts only part of the framework | Only the web layer |
| MockMvc | Calls endpoints without a network | GET /rentals/9 |
| Isolation | Tests do not influence each other | Own data per test |
| Stub server | False partner over HTTP | Payment answers 503 |
| Rollback | Undoing after the test | Database stays empty |

## CODE First example
A real database for one test class. The container starts once, the migrations of the project run, and the test checks the real rule in the database, not an imitation.
```java
@Testcontainers
class RentalRuleTest {
    @Container
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:17-alpine")
            .withInitScript("schema.sql");

    @Test
    void aBikeCannotBeRentedTwice() throws SQLException {
        try (Connection c = DriverManager.getConnection(
                db.getJdbcUrl(), db.getUsername(), db.getPassword());
             Statement s = c.createStatement()) {
            s.executeUpdate("INSERT INTO rental (bike_id) VALUES (17)");
            assertThrows(SQLException.class,
                    () -> s.executeUpdate("INSERT INTO rental (bike_id) VALUES (17)"));
        }
    }
}
```

## STEPS Level 2: Working knowledge
Building a good integration test:
1. Name what is being connected: "query with database", "endpoint with security".
2. Use the real product in the same version as in production.
3. Create the structure with the same migrations.
4. Let each test create its own data, with its own keys.
5. Call from outside, as a real caller would.
6. Check the effect: the answer, the row in the database, the message sent.
7. Replace foreign services by a stub server that can also give errors and be slow.
8. Wait for conditions, not for fixed times.
9. Start containers once per run, not per test.

## DIAGRAM What is real in the test
Test -> Rental API : HTTP
Rental API -> PostgreSQL container : real
Rental API -> Kafka container : real
Rental API -> Stub of payment : answers as planned
Test -> PostgreSQL container : checks the row
Test -> Stub of payment : what was asked?

## TEXT Level 3: Advanced
An in-memory database such as H2 instead of the real one is quick but misleading. Partial indexes, JSON, locks, data types and error messages differ. A green test then says: "it works with H2". That may be enough for simple mappings, but not for rules and transactions.

Rolling back after each test keeps the database clean but hides errors. In JPA, changes are sometimes only sent at the commit; without a commit, the error does not show. And code with its own transactions or other threads does not see the data of the test. For these cases, commit for real and tidy up afterwards.

Common data is the most frequent cause of tests that depend on each other. Do not write "there are exactly 3 rentals" but create your own customer and count only theirs. Then tests can also run in parallel.

Test the errors of partners, because these are the ones that you cannot try out otherwise: 503, a broken answer, no answer for 5 seconds, an answer that comes after the time limit.

Starting the framework takes time. Spring keeps started contexts for the same settings. Each class with other mocks or properties makes a new one. A common base class with few variants saves minutes.

Check settings as well: one test that starts the whole application finds a surprising number of errors.

A practical hint: if Testcontainers reports that it cannot find a valid Docker environment although Docker is running, its version is often too old for a new Docker. Update it first.

## CODE Production example
Testing a client against a partner that is slow or broken. It is better than a mock of the client, because the real HTTP traffic, the time limit and the reading of the answer are tested. The small server is part of the JDK; in larger projects, WireMock does the same with more comfort.
```java
class WeatherClientTest {
    private HttpServer server;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private void answer(int status, String body, Duration delay) {
        server.createContext("/", exchange -> {
            LockSupport.parkNanos(delay.toNanos());
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }

    private Optional<String> ask() {
        URI address = URI.create("http://localhost:" + server.getAddress().getPort() + "/");
        return new WeatherClient(address, Duration.ofMillis(200)).today();
    }

    @Test
    void readsTheAnswer() {
        answer(200, "sunny", Duration.ZERO);
        assertEquals(Optional.of("sunny"), ask());
    }

    @Test
    void doesWithoutWeatherWhenThePartnerIsBrokenOrSlow() {
        answer(503, "", Duration.ZERO);
        assertEquals(Optional.empty(), ask());

        server.removeContext("/");
        answer(200, "sunny", Duration.ofSeconds(2));
        assertTimeout(Duration.ofSeconds(1), () -> assertEquals(Optional.empty(), ask()));
    }
}
```

## TABLE This or that
| Aspect | In-memory database | Container | Common test database |
| Like production | Partly | Yes | Yes, but changed by others |
| Start | Immediately | Seconds | None |
| Parallel runs | Yes | Yes | They disturb each other |
| Choose when | Simple mapping | Rules, queries, transactions | Hardly ever |

## TEXT Level 4: Architect
Decide where the border of a service lies, and test at it: in through HTTP or messages, out through database, broker and stubs. Such tests survive every rebuilding inside. For many services, this level is the most valuable, more than hundreds of tests with mocks.

An environment in which all services run together is expensive, always out of date somewhere, and occupied by others. Contract tests replace most of it.

Time is a budget. If the integration tests take ten minutes, divide them over several machines, and run only those concerned with a change first.

Use real migrations in tests. So they are tested hundreds of times before they reach production, including the question of whether they fit the code.

## TEXT A design decision
A team tests queries with H2 because it is quick. Twice, errors reached production that only PostgreSQL shows. Option one: more care. Option two: PostgreSQL in a container for all tests. Option three: containers only for the tests of the data layer.

The team chooses option three. The data layer has 80 tests, the start costs 4 seconds once per run. Logic tests do not need a database at all. The tests on H2 that remain are deleted or moved step by step. If the build could not start containers, a database installed on the build machine with a schema per run would be the way.

## LIST Common mistakes
- Tests that need the data of others. The order decides. Each creates its own.
- Fixed pauses such as sleep(2000). Too short or too long. Wait for a condition.
- Only testing the good case. The partner's errors stay unknown. Test 503 and slowness.
- A different product than in production. False security. Take the same one.
- Checking all logic at this level. Slow. Combinations belong in unit tests.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Difference from a unit test? | Real neighbours, slower, connection |
| Working | How do you test queries? | Same product, container, migrations |
| Advanced | Dangers of a rollback after each test? | No commit, hidden errors, threads |
| Architect | What do you replace, what is real? | Own infrastructure real, foreign services as stubs |

## LIST Remember
- Test the connection, not every rule.
- Same product, same version, same migrations.
- Each test owns its data.
- Wait for conditions.
- Partners also fail in the test.
- Start containers once.

# Questions

## THEORY MEDIUM
Why can a test with an H2 database be green although the same code fails with PostgreSQL?
ANSWER: They are different products. PostgreSQL knows things that H2 does not have or does differently: `jsonb`, partial indexes, `ON CONFLICT`, `SKIP LOCKED`, handling of upper and lower case, precision of times, behaviour of locks and isolation. There are two possible errors: the test is green and production fails, or one avoids useful features only so that the test works. A container with the same version removes this difference.
WHY: The compatibility mode of H2 imitates parts of the syntax, but not the behaviour with simultaneous transactions.

## MULTIPLE_CHOICE HARD
A Spring test with `@Transactional` saves a customer without the required email. The test is green, but in production the same thing leads to an error. Why?
OPTIONS:
( ) `@Transactional` switches off the rules of the database during tests
( ) Tests always run with an administrator
(*) The change was never sent to the database before the rollback
( ) The rule applies only from the second row on
ANSWER: JPA collects changes and sends them before a query or at the commit. In the test there was neither, so the database never saw the row.
WHY: `flush()` in the test or a real commit makes the error visible. Whether an insert is sent at once also depends on how the id is created, so the behaviour is easily misjudged.

## CODING MEDIUM
Write a Java helper that waits in tests for a condition instead of using a fixed pause.
ANSWER: The method asks at short intervals and returns as soon as the condition is fulfilled. After the time limit, it fails with a message that says what was expected.
WHY: A quick computer waits only milliseconds, a slow build has reserve. With `sleep(2000)` it is always two seconds, and sometimes not enough. The library Awaitility offers the same with more possibilities.
EXAMPLE:
```java
static void waitUntil(String what, Duration atMost, BooleanSupplier condition)
        throws InterruptedException {
    long deadline = System.nanoTime() + atMost.toNanos();
    while (!condition.getAsBoolean()) {
        if (System.nanoTime() - deadline > 0) {
            throw new AssertionError("Not reached within " + atMost + ": " + what);
        }
        Thread.sleep(20);
    }
}

// use: waitUntil("points are credited", Duration.ofSeconds(5), () -> points.of(7) == 4);
```

## SCENARIO MEDIUM
Tests that are green one by one fail when they run in parallel. Error: "expected 1 rental but found 3". What do you change?
ANSWER: The tests share the tables and count everything. I change the checks so that each test looks only at its own data: it creates a customer with a random number and counts the rentals of this customer. Fixed ids such as 1 disappear from the tests. Global states get special treatment: settings that apply to all are either passed in, or these few tests run alone. Emptying tables before each test does not work with parallel runs, because it deletes the data of the others.
WHY: This has a pleasant side effect: the tests now check that the code works with foreign data present, as in production. Some missing `WHERE customer_id = ?` shows up only this way.

## CODE_OUTPUT MEDIUM
Two tests share a list. What does this Python program print?
```python
import random

shared = []


def test_add():
    shared.append("bike")
    return len(shared) == 1


def test_empty():
    return len(shared) == 0


def run(tests):
    shared.clear()
    return [test() for test in tests]


print(run([test_empty, test_add]), run([test_add, test_empty]))
```
ANSWER: It prints `[True, True] [True, False]`. In the first order, both are green. In the second, `test_empty` finds what `test_add` has left behind.
WHY: Nothing is wrong with the code; the tests depend on each other. Running them in random order finds such dependencies early, instead of on the day someone adds a test.

## SCENARIO HARD
Your service has 12 neighbours. The company has a common test environment in which something is always broken. Releases wait for it. What do you suggest?
ANSWER: I separate two questions. First, "does my service work?": this is tested alone, with a real database and broker in containers, and with stubs for the 12 neighbours, including their errors. Second, "do we still fit together?": contract tests answer this without a common environment. For the few most important ways, there remain some tests in a common environment, but they no longer block a release; they report. Instead, releases become safer: small, first for few users, with quick observation and return. I introduce it with one team, measure waiting time and errors before and after, and use these figures for the others.
WHY: A common environment tests a combination of versions that will never exist in production like that. Its green says less than it seems.

# Subtopic: Mocking

# Lesson

## TEXT Big picture
Mocking means replacing a real part with a stand-in for a test. The stand-in answers as planned and can report how it was called. This makes it possible to test code that sends emails, charges cards or depends on foreign services, quickly and without damage. At the same time, mocking is the most misused technique of testing: with too much of it, one tests only whether the code is written as it is written.

## TEXT Level 1: Basics
Think of driving lessons in a simulator. A child runs into the street, a tyre bursts, all without danger, and as often as you like. But if the simulator brakes differently from a real car, you learn the wrong thing.

Exactly this is the danger of every stand-in: it answers as you imagine the original. Our example is a rental service with a payment provider.

## TABLE Key terms
| Term | Meaning | Small example |
| Dummy | Is only passed along | Empty logger |
| Stub | Gives fixed answers | Payment always says "ok" |
| Fake | Simple, working version | Repository with a map |
| Mock | Checks how it was called | charge was called once |
| Spy | Real part that is observed | Rarely needed |
| Port | Own interface to the outside | Payments |

## CODE First example
A stub that gives an answer, and a check of the result. No library is needed: the interface has one method, so a lambda is enough.
```java
interface Payments {
    boolean charge(long customerId, long cents);
}

class Checkout {
    private final Payments payments;

    Checkout(Payments payments) {
        this.payments = payments;
    }

    String finish(long customerId, long cents) {
        return payments.charge(customerId, cents) ? "PAID" : "OPEN";
    }
}

class CheckoutTest {
    @Test
    void aRefusedPaymentStaysOpen() {
        Payments refused = (customer, cents) -> false;
        assertEquals("OPEN", new Checkout(refused).finish(7, 450));
    }
}
```

## STEPS Level 2: Working knowledge
Before you replace something, ask:
1. Is the real thing quick, reliable and free of effects? Then use it.
2. Is it a value or a pure function? Never replace it.
3. Is it your own database? Better an integration test.
4. Is it a foreign system, the time, chance or something with an effect? Replace it.
5. Do you replace your own interface, or a foreign class? Only your own.
6. Do you need an answer? Take a stub or a fake.
7. Is the call itself the result, such as "an email is sent"? Then check it with a mock.
8. Check only what matters: that the right amount was charged, not the order of all calls.

## DIAGRAM Where the replacement fits
Test -> Checkout : real
Checkout -> Price rule : real
Checkout -> Payments port : own interface
Payments port -> Fake payments : in the unit test
Payments port -> Provider adapter : in production
Provider adapter -> Stub server : in its own test

## TEXT Level 3: Advanced
Two schools exist. One replaces only what is slow or foreign, and tests several classes together. The other isolates each class with mocks for all neighbours. The second finds places precisely, but ties tests to the construction: if you move a method, twenty tests break although nothing is wrong. For most backends, the first is the better default.

Do not mock what you do not own. A mock of a foreign library answers as you think it does. Really it throws an exception where you expected null. So write your own small interface with an adapter behind it, replace the interface in unit tests, and test the adapter against a real or simulated counterpart.

A fake is often better than ten mocks. A repository with a map behaves like a store: what one saves can be found. The tests become shorter and describe results. So that the fake stays honest, let the same tests run against it and against the real one.

Exact checks of every call make tests brittle. verifyNoMoreInteractions everywhere means that each harmless addition turns tests red.

A need for static or final mocking is a sign: something important is reached directly instead of being passed in.

Answers from mocks that return further mocks show that the code knows too much about the inside of others.

## CODE Production example
A fake payment provider with memory. It is better than mocks with fixed answers, because it follows the most important rules of the original: a key charges only once, and refused cards are refused. The test reads like a story and checks the state instead of the calls.
```java
interface PaymentProvider {
    String charge(String key, String card, long cents);      // returns the payment number
}

class CardRefused extends RuntimeException {
}

class FakePaymentProvider implements PaymentProvider {
    private final Map<String, String> paymentByKey = new HashMap<>();
    private final Set<String> refusedCards = new HashSet<>();
    private long chargedCents;

    void refuse(String card) {
        refusedCards.add(card);
    }

    long chargedCents() {
        return chargedCents;
    }

    @Override
    public String charge(String key, String card, long cents) {
        if (refusedCards.contains(card)) {
            throw new CardRefused();
        }
        return paymentByKey.computeIfAbsent(key, k -> {
            chargedCents += cents;
            return "pay-" + (paymentByKey.size() + 1);
        });
    }
}

class RepeatedPaymentTest {
    @Test
    void aRepeatedRequestChargesOnlyOnce() {
        FakePaymentProvider provider = new FakePaymentProvider();

        String first = provider.charge("rental-9", "card-1", 450);
        String again = provider.charge("rental-9", "card-1", 450);

        assertEquals(first, again);
        assertEquals(450, provider.chargedCents());
    }
}
```

## TABLE This or that
| Aspect | Stub | Fake | Mock |
| Gives | Fixed answers | Real behaviour, simplified | Report of the calls |
| Test checks | Result | State | Call |
| Survives rebuilding | Yes | Yes | Often not |
| Choose when | One answer is needed | Many tests need it | The call is the result |

## TEXT Level 4: Architect
Where mocks are needed shows where the borders of your system lie. A clear ring of a few own interfaces to the outside, such as payment, email, clock and store, is enough. If you need mocks in the middle of the business logic, logic and effects are mixed.

Offer fakes for your own services. A team that provides an interface can also provide a fake that is kept up to date. Then twenty teams do not have to guess how you behave.

Watch the share. If a test has more lines for setting up mocks than for the case, it is a sign to rebuild or to go one level higher.

Every stand-in needs a counterpart in which the original is tested: an adapter test, a contract test or a small test against the test system of the provider.

## TEXT A design decision
Tests for the rental service use 14 mocks, and each change breaks dozens of them. Option one: better helpers for mocks. Option two: fakes for the three outer interfaces, all inside is real. Option three: only integration tests.

The team chooses option two. Payment, email and clock are replaced, the eleven inner classes run for real. The number of tests drops by half, and they survive rebuildings. Option three would be right for thin services with hardly any logic; here there are many price rules that need hundreds of cases.

## LIST Common mistakes
- Mocking values and simple classes. More effort than the original. Create them for real.
- Mocking foreign classes. You test your assumption. Own interface plus adapter test.
- Checking every call. Tests freeze the construction. Only calls that are the result.
- Mocking the database for queries. The SQL is never tested. Use a real one.
- Never testing the original. Production is the first test. One test per adapter.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Stub or mock? | Answer or check of the call |
| Working | What do you not mock? | Values, own logic, foreign classes |
| Advanced | Why is a fake often better? | State, fewer lines, rebuilding |
| Architect | How do stand-ins stay honest? | Same tests for both, contracts |

## LIST Remember
- Replace only what is slow, foreign or has effects.
- Your own interfaces, not foreign classes.
- Check results rather than calls.
- One good fake replaces many mocks.
- Every stand-in needs a test of the original.
- Many mocks point to a poor cut.

# Questions

## THEORY MEDIUM
When is it right to check that a method was called?
ANSWER: When the call itself is the result and leaves no other trace that the test could see. Example: "after the rental has ended, exactly one receipt is sent" or "for a refused card, nothing is unlocked". The effect lies outside the system, so the call is what one can observe. If the code calls something to get data, on the other hand, the check is superfluous: if it were missing, the result would be wrong.
WHY: As a rule of thumb: commands may be checked, questions not. Checking questions binds the test to the way.

## MULTIPLE_CHOICE HARD
A test mocks the class `HttpClient` of a library and lets it return `null` in case of an error. In reality the library throws an exception. What do you learn from this?
OPTIONS:
( ) Mocks should always throw exceptions
(*) Hide foreign classes behind your own interface; do not mock them
( ) The library is faulty and should be replaced
( ) Unit tests are unsuitable for services that call others over the network
ANSWER: The mock contained the assumption of the author and not the behaviour of the library. The test was green, the error handling never worked.
WHY: Behind your own interface, you determine the behaviour yourself: for example "returns empty in case of an error". Whether the adapter keeps this promise is shown by one test with a server that answers badly.

## CODING MEDIUM
Write a test with Mockito which makes sure that no bike is unlocked if the payment is refused.
ANSWER: The payment is prepared as a stub with a refusal. The lock is a mock, and the test checks that it was never called. The return value is checked as well.
WHY: This is one of the cases in which checking a call is right: unlocking is an effect in the outside world. `never()` with `anyLong()` also finds the case that a wrong bike is unlocked.
EXAMPLE:
```java
interface Deposit {
    boolean take(long customerId);
}

interface BikeLock {
    void open(long bikeId);
}

class StartRental {
    private final Deposit deposit;
    private final BikeLock lock;

    StartRental(Deposit deposit, BikeLock lock) {
        this.deposit = deposit;
        this.lock = lock;
    }

    boolean start(long customerId, long bikeId) {
        if (!deposit.take(customerId)) {
            return false;
        }
        lock.open(bikeId);
        return true;
    }
}

class StartRentalTest {
    @Test
    void noDepositNoBike() {
        Deposit deposit = mock(Deposit.class);
        BikeLock lock = mock(BikeLock.class);
        when(deposit.take(7)).thenReturn(false);

        assertFalse(new StartRental(deposit, lock).start(7, 17));

        verify(lock, never()).open(anyLong());
    }
}
```

## CODE_OUTPUT MEDIUM
What does this Python program print?
```python
from unittest.mock import Mock

payments = Mock()
payments.charge.return_value = "ok"

print(payments.charge(7, 450))
print(payments.chrage(7, 450) == "ok")
print(payments.charge.call_count)
```
ANSWER: It prints `ok`, then `False` and then `1`. The typing error `chrage` does not lead to an error: a plain `Mock` invents every method and returns another mock.
WHY: So a test can be green although the method does not exist in the original. `Mock(spec=Payments)` or `create_autospec` allows only what really exists. In Java, the compiler prevents this error.

## SCENARIO MEDIUM
You rename an internal method and move it to another class. The behaviour is the same, but 60 tests are red. What does this tell you, and what do you do?
ANSWER: The tests check the construction and not the behaviour, usually by mocks between internal classes. I do not repair all 60 in the same way. First I sort: which behaviour is checked here at all? For these behaviours, I write a few tests one level higher that call the module from outside, with fakes only for the outer borders. If these cover the cases, the old ones go. I do it for the area I am just working in and not for everything at once. In the team we agree: internal classes are not mocked.
WHY: Tests are supposed to make rebuilding safe. If they punish it, people stop rebuilding, and the code grows old.

## THEORY HARD
How do you make sure that a fake repository in memory behaves like the real one?
ANSWER: I write the expectations as an abstract test class against the interface: what is saved can be found; saving twice with the same key fails; the order is by date; nothing found gives an empty result. Two classes inherit it: one creates the fake, the other the real implementation with a database in a container. If somebody changes one side, a test shows the difference. What the fake cannot do, such as simultaneous transactions, is stated clearly and tested only with the real one.
WHY: Without this, the fake drifts away unnoticed. The unit tests are green and describe a store that does not exist.

# Subtopic: Contract testing

# Lesson

## TEXT Big picture
A contract test checks whether two services understand each other without having to run together. The caller writes down what it sends and which parts of the answer it needs. The provider checks with every change whether it still fulfils these expectations. This closes the gap between unit tests with invented answers and expensive tests in a common environment. It became important with microservices, when teams began to release independently and nobody knew any more whom a renamed field would hurt.

## TEXT Level 1: Basics
Think of a plug and a socket. The manufacturers of lamps and the electricians have never met. Both keep to a drawing with measurements. Each checks their own part against the drawing, and at the end everything fits.

The drawing is the contract. The special thing here: it is written by those who use it, so it contains only what is really needed. Our example is the rental service that asks the tariff service for prices.

## TABLE Key terms
| Term | Meaning | Small example |
| Consumer | Uses the interface | Rental service |
| Provider | Offers it | Tariff service |
| Contract (pact) | Requests and expected answers | JSON file |
| Provider state | Starting point for a case | "tariff CITY exists" |
| Broker | Stores contracts and results | Pact Broker |
| Can I deploy | Question before the release | Does it fit production? |

## CODE First example
The heart of a contract as a file. The caller needs only two fields. Everything else in the answer may change without disturbing it. The rule "type" says: any whole number is fine, it does not have to be exactly 150.
```json
{
  "consumer": { "name": "rental" },
  "provider": { "name": "tariff" },
  "interactions": [{
    "description": "the price of an existing tariff",
    "providerStates": [{ "name": "tariff CITY exists" }],
    "request": { "method": "GET", "path": "/tariffs/CITY" },
    "response": {
      "status": 200,
      "body": { "code": "CITY", "centsPerHalfHour": 150 },
      "matchingRules": { "body": {
        "$.centsPerHalfHour": { "matchers": [{ "match": "integer" }] }
      } }
    }
  }]
}
```

## STEPS Level 2: Working knowledge
The way of a contract:
1. The consumer writes a test: "if I ask this, I expect that".
2. The tool plays the provider and checks whether the real client sends this and copes with the answer.
3. The result is a contract file, published with the version of the consumer.
4. The provider fetches all contracts and plays them against its real program.
5. For each case, it sets up the starting point, such as "tariff CITY exists".
6. The result goes back to the broker.
7. Before a release, each side asks: does my version fit all that are in production now?
8. If a contract breaks, the two teams talk before the release and not after.

## DIAGRAM From the test to the release
Consumer test -> Contract file : creates
Contract file -> Broker : published
Broker -> Provider check : fetches contracts
Provider check -> Broker : result
Broker -> Release question : fits production?
Release question -> Release : yes
Release question -> Talk between teams : no

## TEXT Level 3: Advanced
A contract is not a full test of the provider. It does not check whether the price is right, only whether the form is right and the client copes with it. Whoever puts business rules into contracts ties the provider's hands and gets red tests at each new price.

Demand as little as possible. Only the fields that you really read, only the type instead of the value. Every superfluous field is an obligation that the provider does not know why it has.

Contracts for errors are often more valuable than for the good case: what does "not found" look like, what does an invalid request?

Consumer-driven contracts work well inside a company where the callers are known. For a public API with a thousand unknown callers, it is the other way round: the provider publishes a description such as OpenAPI, tests itself against it, and checks each change for breaks automatically.

The two can be compared: the provider's description and the consumer's expectations are both files. A tool checks whether the second fits the first, without running anything. This is less strict but simpler to introduce.

Messages have contracts too. Here the consumer describes which event it can read, and the provider checks whether its program creates such events. A schema registry does a similar job for the format.

## CODE Production example
The side of the consumer with Pact and JUnit. It is better than a mock of the client, because the real client sends real HTTP requests, and the same expectation is later checked at the provider. The Tariffs class is the production code.
```java
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "tariff", pactVersion = PactSpecVersion.V3)
class TariffContractTest {

    @Pact(consumer = "rental")
    RequestResponsePact existingTariff(PactDslWithProvider builder) {
        return builder
                .given("tariff CITY exists")
                .uponReceiving("the price of an existing tariff")
                .method("GET").path("/tariffs/CITY")
                .willRespondWith()
                .status(200)
                .body(new PactDslJsonBody().integerType("centsPerHalfHour", 150))
                .toPact();
    }

    @Pact(consumer = "rental")
    RequestResponsePact unknownTariff(PactDslWithProvider builder) {
        return builder
                .given("tariff MOON does not exist")
                .uponReceiving("the price of an unknown tariff")
                .method("GET").path("/tariffs/MOON")
                .willRespondWith().status(404)
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "existingTariff")
    void readsThePrice(MockServer server) throws Exception {
        assertEquals(OptionalLong.of(150), new Tariffs(server.getUrl()).price("CITY"));
    }

    @Test
    @PactTestFor(pactMethod = "unknownTariff")
    void anUnknownTariffIsNoError(MockServer server) throws Exception {
        assertEquals(OptionalLong.empty(), new Tariffs(server.getUrl()).price("MOON"));
    }
}
```

## TABLE This or that
| Aspect | Contract by the consumer | Description by the provider | Common environment |
| Who writes it | The caller | The provider | Nobody, one tries it out |
| Knows what is used | Yes | No | Partly |
| Suitable for unknown callers | No | Yes | No |
| Choose when | Known teams | Public API | A few most important ways |

## TEXT Level 4: Architect
The greatest benefit is information: the provider sees who uses which fields, and may remove everything else. This makes change possible, which was previously prevented by fear.

The method needs both sides. If only the consumer writes contracts and nobody checks them at the provider, they are only expensive mocks. So begin with two teams that want it, at an interface that has often broken.

It does not replace talking. A contract that suddenly appears in the build of the provider and turns it red causes trouble. New wishes are first discussed; then they become a contract.

Count the effort. For two services in one team that are released together, it is superfluous: a normal integration test is enough. It is worthwhile where teams release independently.

## TEXT A design decision
The tariff team wants to rename the field price to centsPerHalfHour. Nobody knows who uses it. Option one: announce it and hope. Option two: keep both fields for ever. Option three: introduce contracts with the five calling teams.

The team chooses option three, and in the meantime delivers both. The contracts show after two weeks: three teams use the field, two never did. As soon as these three have changed over, the broker says that the old field is no longer needed by any version in production. For a single caller, a call to the other team would have been enough.

## LIST Common mistakes
- Expecting the complete answer. Each new field or value breaks it. Only what you read, by type.
- Checking business rules in the contract. The provider is tied down. Only form and understanding.
- Contracts that the provider does not check. They mean nothing. Both sides or not at all.
- Writing only the good case. Errors surprise you. Add 404 and invalid input.
- Not asking before the release. The result is known but not used. Make it a step in the pipeline.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a contract test? | Expectation as a file, both check it |
| Working | Who writes the contract? | Consumer; only what is needed |
| Advanced | How does it differ from OpenAPI checks? | Knows the use; known callers |
| Architect | When is it worthwhile? | Independent releases, several teams |

## LIST Remember
- Check together without running together.
- The caller writes down what it needs.
- Form, not business rules.
- Types instead of values.
- Both sides must check.
- Ask before every release.

# Questions

## THEORY MEDIUM
What does a contract test check, and what does it not check?
ANSWER: It checks whether the consumer sends requests that the provider understands, and whether the answers of the provider have the form that the consumer can read: status, fields, types. It does not check whether the values are right in terms of the business, whether the network works, whether rights are correctly configured, or how quick it is. For these there are the provider's own tests, tests in an environment, and monitoring.
WHY: The most frequent disappointment comes from a wrong expectation: contract tests replace the test "do we understand each other?", not the test "is it right?".

## MULTIPLE_CHOICE MEDIUM
A consumer reads only `centsPerHalfHour`, but its contract contains all 14 fields of the answer with fixed values. What happens?
OPTIONS:
( ) The contract becomes safer, because everything is checked
( ) Nothing, because superfluous fields are ignored
( ) The consumer can no longer read the answer
(*) The provider's build breaks for harmless changes
ANSWER: The provider is obliged to deliver 13 fields and certain values that nobody needs. Every harmless change becomes a dispute.
WHY: The value of the method lies in showing the real use. An exaggerated contract destroys precisely this information.

## CODE_OUTPUT MEDIUM
A tolerant and a strict check compare an answer with an expectation. What does this Python program print?
```python
def tolerant(expected, actual):
    return all(k in actual and type(actual[k]) is type(v) for k, v in expected.items())


def strict(expected, actual):
    return expected == actual


expected = {"cents": 150}
print(tolerant(expected, {"cents": 170, "currency": "EUR"}),
      strict(expected, {"cents": 170, "currency": "EUR"}))
print(tolerant(expected, {"cents": "170"}), tolerant(expected, {"price": 170}))
```
ANSWER: It prints `True False` and `False False`. The tolerant check accepts other values and additional fields, but discovers that a number became a text and that the field is missing. The strict one fails even for a new price.
WHY: Contract tests need the tolerant kind. It finds exactly the changes that would really break the client.

## CODING MEDIUM
The provider must set up the starting point "tariff CITY exists" for the check. Write the provider side with Pact and Spring.
ANSWER: The test starts the real application on a free port and plays all contracts against it. The method with `@State` creates the data for a case. The name must match the text in the contract exactly.
WHY: Only the data is prepared, the rest is real: web layer, reading, JSON. In practice, the contracts come from the broker instead of a folder, and the results are sent back there.
EXAMPLE:
```java
interface TariffStore {
    void save(String code, long centsPerHalfHour);
    void delete(String code);
}

@Provider("tariff")
@PactFolder("pacts")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TariffProviderTest {
    @LocalServerPort
    int port;

    @Autowired
    TariffStore tariffs;

    @BeforeEach
    void target(PactVerificationContext context) {
        context.setTarget(new HttpTestTarget("localhost", port));
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void fulfilsTheContract(PactVerificationContext context) {
        context.verifyInteraction();
    }

    @State("tariff CITY exists")
    void cityExists() {
        tariffs.save("CITY", 150);
    }

    @State("tariff MOON does not exist")
    void moonDoesNotExist() {
        tariffs.delete("MOON");
    }
}
```

## SCENARIO MEDIUM
Your build as a provider is red, because a consumer has published a new contract with a field that you do not have. You have changed nothing. How do you organise this better?
ANSWER: A new wish of a consumer must not block the provider. So one distinguishes: contracts of versions that are in production must always be fulfilled; new ones are checked, but at first only reported ("pending"). They count only when the provider has fulfilled them once. The consumer in turn may not release until the broker confirms that the version of the provider in production delivers the field. And before that, there is a short conversation, because perhaps the wish can be fulfilled better in another way.
WHY: Without this rule, teams quickly lose interest. The tool should show dependencies and not transfer the power over foreign builds.

## SCENARIO HARD
You are to introduce contract tests in a company with 25 services. How do you start, and how do you recognise after three months whether it was worthwhile?
ANSWER: I look at the disturbances of the last half year: which were caused by incompatible interfaces, and between which services? I take the pair with the most, and two teams that have the problem themselves. With them I build one contract for the good case and one for an error, including the question before the release. This takes a week or two. Then a template and a guide on one page, and further pairs in the order of pain. No obligation for all 25. After three months I compare: disturbances because of interfaces, waiting time for the common environment, number of tests there that were deleted. If nothing has changed, I stop.
WHY: Introduced everywhere at once, it creates 100 contracts that nobody understands. The method lives on teams experiencing that it has saved them trouble.

# Subtopic: Load testing

# Lesson

## TEXT Big picture
A load test imitates many users at the same time and measures how the system behaves. Functional tests say whether an answer is right; load tests say whether it still comes in good time when 2,000 people ask at once. Many problems exist only under load: exhausted pools, locks, full queues, memory that fills up slowly. Without a load test, the first real test is the day on which it matters most, such as the start of a campaign.

## TEXT Level 1: Basics
Think of a new bridge. Before it is opened, lorries full of sand are driven onto it. You want to know: does it carry what was planned? How far does it bend? And at what point does it become dangerous?

You do it before the opening, and not with the first traffic jam. Our example is the map and the start of rentals on the first warm Sunday.

## TABLE Key terms
| Term | Meaning | Small example |
| Load test | Expected load | 500 per second |
| Stress test | Beyond it, until it breaks | Where is the limit? |
| Spike test | Sudden jump | 10 times in one minute |
| Soak test | Many hours | Finds memory leaks |
| Arrival rate | New requests per second | Independent of answers |
| Threshold | Limit for passing | p95 under 300 ms |

## CODE First example
A small test with k6. It sends 50 requests per second for two minutes, no matter how quickly the answers come. The thresholds decide by themselves whether the test counts as passed.
```javascript
import http from 'k6/http';
import { check } from 'k6';

export const options = {
  scenarios: {
    map: {
      executor: 'constant-arrival-rate',
      rate: 50,
      timeUnit: '1s',
      duration: '2m',
      preAllocatedVUs: 100,
    },
  },
  thresholds: {
    http_req_duration: ['p(95)<300'],
    http_req_failed: ['rate<0.01'],
  },
};

export default function () {
  const response = http.get(`${__ENV.BASE_URL}/stations?near=52.52,13.40`);
  check(response, { 'has stations': (r) => r.json('items.length') > 0 });
}
```

## STEPS Level 2: Working knowledge
From a question to a result:
1. Write down the question: "Can we stand 800 requests per second on Sunday with a p95 under 300 ms?"
2. Take the mixture from real traffic: 70 percent map, 20 percent state, 10 percent renting.
3. Prepare an environment like production, with similar amounts of data.
4. Replace foreign services with stubs that are as slow as the originals.
5. Let it warm up for a few minutes.
6. Raise the load in steps, and hold each one for some minutes.
7. Watch both sides: answers, and the server with processor, pool, database, queues.
8. Note the point at which it bends, and what the bottleneck was.
9. Change one thing, repeat.

## DIAGRAM Setup of a load test
Load generator -> Load balancer : fixed arrival rate
Load balancer -> Rental API : as in production
Rental API -> Database copy : same amount of data
Rental API -> Payment stub : slow as the original
Rental API -> Monitoring : processor, pools
Load generator -> Monitoring : times, errors
Monitoring -> Report : both together

## TEXT Level 3: Advanced
Open or closed? In a closed test, 100 virtual users wait for the answer and only then ask again. If the server slows down, the load falls by itself, and the result looks good. Real visitors keep coming. So use a fixed arrival rate for services on the internet. A closed model fits a fixed number of clients, such as 40 cash registers.

The load generator can be the bottleneck itself. Watch its processor and network, and check whether it really reaches the planned rate. A laptop on the WLAN is unsuitable.

Data decides. If all virtual users ask for the same station, everything comes from the cache. If they all rent the same bike, you test only one lock. Distribute as in reality: few very popular things, many rare ones.

Look at the shape and not only at a number. If throughput no longer rises although you send more, the limit has been reached. If the time grows while the throughput stays the same, a line is forming somewhere.

A long test finds other errors than a hard one. Memory leaks, growing tables, log files and expiring tokens show up only after hours.

After the peak, watch the recovery. Does the system return to normal by itself, or does it remain slow? This is often the more important insight.

## CODE Production example
A test in steps with a realistic mixture. It is better than a constant load, because it shows at which step the values bend, and stops by itself when the goal is clearly missed. Every virtual user has its own login and its own bikes, so that caches and locks behave as in reality.
```javascript
import http from 'k6/http';
import { check } from 'k6';
import { SharedArray } from 'k6/data';

const users = new SharedArray('users', () => JSON.parse(open('./users.json')));
const steps = [100, 200, 400, 800, 1200];

export const options = {
  scenarios: {
    sunday: {
      executor: 'ramping-arrival-rate',
      startRate: 50,
      timeUnit: '1s',
      preAllocatedVUs: 500,
      maxVUs: 3000,
      stages: steps.flatMap((target) => [
        { target, duration: '30s' },   // climb
        { target, duration: '3m' },    // hold and look
      ]),
    },
  },
  thresholds: {
    'http_req_duration{name:map}': ['p(95)<300'],
    'http_req_duration{name:start}': ['p(95)<500'],
    http_req_failed: [{ threshold: 'rate<0.05', abortOnFail: true }],
    dropped_iterations: ['count<100'],  // the generator itself keeps up
  },
};

export default function () {
  const user = users[Math.floor(Math.random() * users.length)];
  const headers = { Authorization: `Bearer ${user.token}`, 'Content-Type': 'application/json' };
  const base = __ENV.BASE_URL;

  if (Math.random() < 0.9) {
    http.get(`${base}/stations?near=${user.position}`, { headers, tags: { name: 'map' } });
    return;
  }
  const body = JSON.stringify({ bikeId: user.bikeId, stationId: user.stationId });
  const started = http.post(`${base}/rentals`, body, { headers, tags: { name: 'start' } });
  check(started, { 'rental started': (r) => r.status === 201 });
  if (started.status === 201) {
    http.post(`${base}/rentals/${started.json('id')}/return`, null,
      { headers, tags: { name: 'return' } });
  }
}
```

## TABLE This or that
| Kind | Question | Duration |
| Load test | Do we reach the goal? | 10 to 30 minutes |
| Stress test | Where and how does it break? | Until it breaks |
| Spike test | Does it survive a jump, does it recover? | A few minutes |
| Soak test | Does something fill up? | 8 to 24 hours |
| Choose first | Load test before each large event | The others by risk |

## TEXT Level 4: Architect
A small load test with each release is worth more than a large one per year. It does not have to reach production load: comparing with yesterday is enough to notice that something became 30 percent slower.

An exact copy of production is expensive. Honest alternatives: a smaller one with a known ratio, knowing that not everything grows evenly; or tests in production at a quiet time, with marked test data, a clear signal for stopping and everybody informed.

Turn results into limits: "One instance manages 150 per second, the database 1,800." From this come the settings for scaling and rate limits. Without use, the report is only paper.

Tell others beforehand. A load test against a foreign system without permission is an attack, and cloud providers have rules for it.

## TEXT A design decision
In six weeks, a campaign with ten times the visitors begins. Option one: test production at night. Option two: a copy at full size for one week. Option three: a quarter of the size and multiply by four.

The team chooses option two. The campaign is important, the copy costs a few thousand euros for one week, and the database, which cannot be calculated proportionally, is the greatest unknown. Production at night is used only for a short final check. For a normal release, option three would be enough, and compared only with the previous version.

## LIST Common mistakes
- Testing with empty tables. Everything is quick. Use realistic amounts.
- Always the same request. Only the cache is tested. Distribute as in reality.
- Virtual users that wait. The load falls when it matters. Use an arrival rate.
- Only looking at the client. You see that it is slow but not why. Measure the server too.
- Forgetting foreign services. The payment provider gets your test. Use stubs with realistic times.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Load or stress test? | Expected load; until it breaks |
| Working | What do you need beforehand? | Question, mixture, data, goals |
| Advanced | Open or closed model? | Arrival rate, waiting users, hidden queue |
| Architect | How do you use results? | Limits, scaling, comparison per release |

## LIST Remember
- Begin with a question that has a number.
- Mixture and data as in reality.
- Fixed arrival rate.
- Raise in steps and find the bend.
- Watch the recovery.
- A small test often beats a large one rarely.

# Questions

## THEORY MEDIUM
What is the difference between a load test, a stress test and a soak test? Which error does each find?
ANSWER: A load test checks the expected load against goals and finds missed response times, such as a missing index. A stress test goes beyond it until something breaks; it shows the limit, the first bottleneck, and whether the system refuses in an orderly way or collapses. A soak test runs for many hours with normal load and finds what grows slowly: memory leaks, connections not returned, full disks, tokens that expire.
WHY: A 10-minute test can be perfectly green although the service has to be restarted every three days. The question determines the kind.

## MULTIPLE_CHOICE HARD
At 400 requests per second, the p95 is 200 ms. At 800 it is 3 seconds, and the throughput stays at 450. What does this say?
OPTIONS:
(*) The limit is around 450 per second; everything beyond it waits in a line
( ) The load generator is sending too few requests
( ) The system has reached its goal, because no errors appear
( ) At 1,600 requests, the throughput will rise again
ANSWER: More comes in than can be done, so the number of waiting requests grows, and with it the time. The bottleneck has its maximum at about 450.
WHY: Next one looks for what is at its limit at this moment: processor, pool, database, a lock. If the test ran longer, the times would keep rising, until memory or time limits are exhausted.

## CODE_OUTPUT MEDIUM
A server handles 10 requests per second. 15 arrive per second. How long does the last one of each second wait? What does this Python program print?
```python
waiting = 0
for second in range(1, 5):
    waiting = max(0, waiting + 15 - 10)
    print(second, waiting, round(waiting / 10, 1))
```
ANSWER: It prints `1 5 0.5`, `2 10 1.0`, `3 15 1.5` and `4 20 2.0`. The columns are second, number waiting and waiting time in seconds. The line grows by 5 each second, and nothing stops it.
WHY: After ten minutes, 3,000 would be waiting, and each would wait 5 minutes. So overload has no stable response time; every measured value depends only on how long the test ran.

## SCENARIO MEDIUM
The load test shows excellent values. On the day of the campaign, the service breaks down at half the load. Which differences between test and reality do you examine?
ANSWER: I compare systematically. Data: did the test tables contain as much, and were the requests as varied, or did everything come from the cache? Mixture: were expensive requests, such as search or login, missing? Shape: did the load rise slowly in the test, but jump in reality, so that scaling was too slow and caches were empty? Partners: were they replaced by stubs that answered at once? Clients: did real apps repeat after errors and multiply the load? Environment: were other jobs, such as reports, running at the same time? And did the generator use a closed model? With the traces of that day, I adjust the test until it shows the same failure. Then it is useful for the correction.
WHY: A load test that cannot reproduce a known failure is not yet a model of reality.

## CODING MEDIUM
Write a small Java program that calls a function with a fixed arrival rate and outputs p50 and p99. The time counts from the planned start.
ANSWER: For each request, the planned time is calculated in advance. Each runs in its own virtual thread, so that a slow one does not hold up the next. What is measured is the end minus the planned start, not the real one; so waiting caused by a hanging system is included.
WHY: If one measured from the real start in a loop, a pause of the server would appear as a single slow request. For serious tests one takes a tool, but the example shows the idea behind it.
EXAMPLE:
```java
static void measure(int perSecond, int seconds, Runnable request) throws InterruptedException {
    int total = perSecond * seconds;
    long[] nanos = new long[total];
    long start = System.nanoTime();
    try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int i = 0; i < total; i++) {
            int index = i;
            long planned = start + i * 1_000_000_000L / perSecond;
            long wait = planned - System.nanoTime();
            if (wait > 0) {
                Thread.sleep(Duration.ofNanos(wait));
            }
            executor.submit(() -> {
                request.run();
                nanos[index] = System.nanoTime() - planned;
            });
        }
    }                                                  // waits for all
    Arrays.sort(nanos);
    System.out.printf("p50 %d ms, p99 %d ms%n",
            nanos[total / 2] / 1_000_000, nanos[total * 99 / 100] / 1_000_000);
}
```

## SCENARIO HARD
You want to run a load test in production, because no copy is realistic enough. How do you proceed so that no customer is harmed?
ANSWER: First the agreement of all: operation, support, business, the cloud provider if required. Time: when few are using it, but the team is awake. Test data is marked, for example with its own customers and stations, and is excluded from reports, bills and emails; payments go to a stub, decided by the marking. The load rises in small steps on top of the real traffic, and at each step we look at the values of the real customers. There is a clear signal for stopping, such as p95 of real users over 400 ms, automatic if possible, and one person whose only task is watching. Rate limits stay active, only the test gets its own. Afterwards the test data is deleted. For the first time, I go only up to one and a half times the usual peak.
WHY: The benefit is great because everything is real: network, data, settings. But only with marked data and a quick stop is it a test and not a disturbance.

# Subtopic: Test driven development

# Lesson

## TEXT Big picture
In test driven development (TDD), you write the test first and then the code that fulfils it, in very small steps. Kent Beck made the method popular around the year 2000. It sounds the wrong way round, but it changes thinking: before you build, you must say what it should do and how it is to be used. The tests are a pleasant by-product. The real gain is a design that can be used from outside, and a calm rhythm in which the program always works.

## TEXT Level 1: Basics
Think of climbing. You fix a hook before you climb on, not after. If you slip, you fall only as far as the last hook. Whoever climbs up first and wants to fix hooks later often does not do it at all.

Each test is a hook, each step a small piece of wall. Our example is the calculation of the price of a rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Red | New test fails | Price for 0 minutes |
| Green | Simplest code that fulfils it | return 0 |
| Refactor | Tidy up, tests stay green | Remove double code |
| Baby steps | One case at a time | Minutes per step |
| Triangulation | A second example forces the general | 30 and 60 minutes |
| Outside-in | Begin with the outer behaviour | First the endpoint |

## CODE First example
Three rounds in short form. After the first test, a fixed number is enough. Only the second example forces a calculation. That feels silly, but makes sure that every line has a reason.
```text
Round 1  test : 30 minutes cost 150
         code : return 150

Round 2  test : 60 minutes cost 300
         code : return minutes / 30 * 150

Round 3  test : 31 minutes cost 300        (each started half hour)
         code : return (minutes + 29) / 30 * 150

Tidy up  names: started = (minutes + 29) / 30
```

## STEPS Level 2: Working knowledge
One round takes a few minutes:
1. Write a list of the cases that come to your mind.
2. Choose the simplest one that teaches you something.
3. Write a test for it, as if the code already existed. Here you decide names and form.
4. See it fail, for the expected reason.
5. Write the simplest code that makes it green.
6. Look at the code and the test: is something double, unclear, badly named? Tidy up with green tests.
7. Cross out the case, add new ideas to the list, next round.
8. Commit after each green round. If you get stuck, go back to it.

## DIAGRAM The rhythm
List of cases -> Red : choose one, write test
Red -> Green : simplest code
Green -> Refactor : tidy up
Refactor -> List of cases : next one
Refactor -> Red : case was already clear
Red -> Back to last green : stuck for 10 minutes

## TEXT Level 3: Advanced
The third step is the one most often left out. Without tidying up, you get tested chaos. The tests are there precisely so that you dare to do it.

The size of the steps can be chosen. If you are certain, you write the obvious solution at once. If something goes wrong, you make the steps smaller. That is like changing gears.

TDD needs a feeling for the design. If a test is laborious to write, the code tells you something: too many dependencies, too many duties. Many give up at this point and blame the method, although it has just shown the problem.

For an error in production, TDD is unbeatable: first a test that shows the error, then the correction. So you know that you have found the right cause, and it does not return.

It fits badly where you do not yet know what you want: when trying out a new library, for appearance, for machine learning. There you first write a sketch, learn, throw it away, and build it again with tests.

Outside-in or inside-out? One group begins with the behaviour of the whole and replaces inner parts for the time being. The other begins with the core rules and works its way out. For business rules, inside-out is simple; for a flow over several layers, one outer test helps as a goal.

With AI assistants the method gets a new role: the test, written by a person, says what is wanted, and the machine must fulfil it. But if the machine writes both, nobody has thought about the meaning.

## CODE Production example
The result after eight rounds: tests that read like the tariff description, and code without superfluous lines. It is better than tests written later, because each rule was red once, and the difficult cases (daily maximum, over midnight) had been on the list before a line was written.
```java
class TariffTest {
    private final Tariff city = new Tariff(150, 1_500);     // per half hour, per day

    @ParameterizedTest(name = "{0} minutes cost {1} cents")
    @CsvSource({
            "0, 0",
            "1, 150",
            "30, 150",
            "31, 300",
            "300, 1500",        // ten half hours reach the daily maximum
            "1440, 1500",       // a whole day
            "1441, 1650",       // the next day begins
            "2880, 3000"
    })
    void price(long minutes, long cents) {
        assertEquals(cents, city.price(Duration.ofMinutes(minutes)));
    }

    @Test
    void aNegativeDurationIsAMistakeOfTheCaller() {
        assertThrows(IllegalArgumentException.class,
                () -> city.price(Duration.ofMinutes(-1)));
    }
}

record Tariff(long centsPerHalfHour, long maxCentsPerDay) {
    private static final long DAY = Duration.ofDays(1).toMinutes();

    long price(Duration duration) {
        if (duration.isNegative()) {
            throw new IllegalArgumentException("negative duration");
        }
        long minutes = duration.toMinutes();
        return minutes / DAY * maxCentsPerDay + withinOneDay(minutes % DAY);
    }

    private long withinOneDay(long minutes) {
        long startedHalfHours = (minutes + 29) / 30;
        return Math.min(startedHalfHours * centsPerHalfHour, maxCentsPerDay);
    }
}
```

## TABLE This or that
| Aspect | Test first | Test afterwards | Sketch, then new |
| Design | Shaped by use | Already fixed | Learned, then shaped |
| Every test was red | Yes | Usually not | Yes |
| Choose when | Rules, algorithms, bug fixes | Existing code | Unknown technology |

## TEXT Level 4: Architect
TDD is a skill, not a rule that can be ordered. It takes weeks of practice, best in pairs. Anyone who prescribes it gets tests that were written afterwards and claimed to be first. Demand results: changes come with sensible tests; the order is up to the person.

It keeps design small. Because every line must be demanded by a test, less is built in advance. But it does not find the large structure by itself: which services there are and where the borders lie must be thought about beforehand.

Studies show fewer errors with somewhat more effort at the beginning, with considerable differences between teams. Be careful with promises about percentages.

The greatest effect for a team is often the common language: a list of cases before the start, looked at with the business. This works even for those who do not write the test first.

## TEXT A design decision
The team is to connect a new payment provider whose interface nobody knows. Option one: TDD from the first line. Option two: build it and test it later. Option three: one day of trying out, throw it away, then test driven.

The team chooses option three. On the first day it learns that answers sometimes come twice and that errors have status 200. With this knowledge, a sensible list of cases is made. With option one, the tests would have been based on wrong assumptions. For the calculation of fees, which is precisely described, option one is right from the start.

## LIST Common mistakes
- Leaving out tidying up. Tested chaos. After every green, look for a minute.
- Steps too large. Half an hour red. Go back and take a smaller case.
- Testing the inside. Each rebuilding breaks tests. Test from the outside.
- Writing all tests at once. You guess the design. One after another.
- Applying it to everything. Trying out becomes tough. Sketch first, then throw away.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Name the three steps | Red, green, refactor |
| Working | Why a fixed value first? | Second example forces the general |
| Advanced | What does a laborious test tell you? | Too many dependencies in the design |
| Architect | Would you prescribe it? | Skill, results count, practice |

## LIST Remember
- First say what it should do.
- Red, green, tidy up.
- One case at a time.
- Stuck? Go back and take a smaller step.
- An error begins with a red test.
- Sketch when you do not know what you want.

# Questions

## THEORY MEDIUM
Why do you write "the simplest code that makes the test green", even if it is obviously incomplete?
ANSWER: Because it shows that the tests do not yet demand the rest. If `return 150` fulfils all tests, an example is missing. The second test, with another value, then forces the real calculation. So no line arises without a test that needs it, and you do not build things that nobody asked for. If you are certain, you may write the obvious solution at once; the small step is the safe gear for difficult places.
WHY: The value lies not in the silly intermediate step but in the list of cases that becomes complete in this way.

## MULTIPLE_CHOICE MEDIUM
In TDD, writing the test for a class is very laborious: nine objects have to be prepared. What is the most useful conclusion?
OPTIONS:
( ) TDD does not fit this project
( ) The test should be written after the code
( ) A library should create the nine objects automatically for each test
(*) The class has too many dependencies, so change the design
ANSWER: The test is the first user of the class. If it finds it laborious, all others will as well. The effort is a hint about the design.
WHY: Automatic creation hides the hint. Often a part of the logic can be taken out that needs only values and no nine helpers.

## CODING MEDIUM
Develop, test first, a function that divides an amount in cents among several people so that nothing is lost: 100 cents among 3 gives 34, 33, 33. Show the tests and the result.
ANSWER: My list: divides evenly; with a remainder; one person; more people than cents; zero people is an error; the sum is always right. The first tests force the division, the remainder forces the distribution of the extra cents to the first ones. The last test checks the most important property for many values.
WHY: With floating-point numbers, each would get 33.33, and one cent would disappear. The test of the sum finds every variant of this error, even ones that nobody thought of.
EXAMPLE:
```java
class SplitTest {

    static List<Long> split(long cents, int people) {
        if (people < 1 || cents < 0) {
            throw new IllegalArgumentException("need people and a non-negative amount");
        }
        long share = cents / people;
        long remainder = cents % people;
        return LongStream.range(0, people)
                .map(i -> i < remainder ? share + 1 : share)
                .boxed().toList();
    }

    @Test
    void theFirstOnesCarryTheRemainder() {
        assertEquals(List.of(34L, 33L, 33L), split(100, 3));
        assertEquals(List.of(50L, 50L), split(100, 2));
        assertEquals(List.of(1L, 1L, 0L), split(2, 3));
    }

    @Test
    void nobodyIsAnError() {
        assertThrows(IllegalArgumentException.class, () -> split(100, 0));
    }

    @Test
    void nothingGetsLost() {
        for (int people = 1; people <= 50; people++) {
            for (long cents = 0; cents <= 200; cents++) {
                assertEquals(cents, split(cents, people).stream().mapToLong(x -> x).sum());
            }
        }
    }
}
```

## CODE_OUTPUT MEDIUM
Someone has written the tests first and the simplest code. What does this Python program print, and which test is missing?
```python
def is_free(minutes):
    return minutes in (0, 5)


tests = {0: True, 5: True, 11: False}
print(all(is_free(m) == expected for m, expected in tests.items()))
print(is_free(7), is_free(10))
```
ANSWER: It prints `True` and then `False False`. All tests are green, but the rule "up to and including 10 minutes free" is not implemented. The case 10, at the border, is missing; together with another value in between it would force `minutes <= 10`.
WHY: Green only means that the examples are fulfilled. The choice of examples is the real work, and the edges come first.

## SCENARIO MEDIUM
A customer reports: "For a rental over the end of daylight saving time, I was charged one hour too much." How do you proceed test driven?
ANSWER: I look for the exact data and first write a test with it: start at 1:30, end at 3:30 on that night in this time zone, expected 3 hours of real time or 2 on the clock, depending on what the tariff says. I clarify this with the business. The test must be red, with exactly the amount that the customer names; so I know that I have found the cause. Then I correct it, probably by calculating with points in time instead of local times. Then I add neighbours to the list: the change in spring, a rental that ends exactly at the change, another time zone. At the end I look for other places that calculate with local time.
WHY: If the test is green at once, I have not understood the error. This is precisely the moment in which a correction without a test would have missed its target.

## SCENARIO HARD
Management wants to prescribe TDD for all 40 developers, because a study promises fewer errors. How do you advise?
ANSWER: I support the goal and warn about the way. TDD is a skill that takes weeks and cannot be checked from outside: in the end one sees only that tests exist. A regulation creates tests written afterwards, for the statistics. Instead I propose: first look at which errors really reached production in the last months, and whether tests would have found them. Then offer, not demand: two teams that want to, with an experienced person beside them for a few weeks, working in pairs on real tasks. In parallel, a rule for all that can be checked: every correction of an error comes with a test, and before larger tasks there is a list of cases with the business. After a quarter we compare errors, duration, and the opinion of the teams.
WHY: What lasts is what helps people in their daily work. The list of cases beforehand brings much of the benefit and can be learned in a day.
