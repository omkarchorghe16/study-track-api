# Topic: Testing

# Subtopic: Test-driven development

# Lesson

## TEXT Big picture
Usually, the code is written first and then a test for it, if there is still time. Test-driven development turns this around: first a small test that fails, then just enough code for it to pass, then tidying up. This sounds like a detour. The gain lies in the order: whoever writes the test first has to decide what the code is supposed to do before thinking about how. They use the interface before it exists, and notice immediately if it is awkward. And since nothing is written without a red test, there are no gaps. This lesson shows the rhythm using a real example, where the method is strong, and where another way is better.

## TEXT Level 1: Basics
Think of a tailor who measures before cutting. First the measurement is noted on the slip: sleeve 62 cm. Then the cloth is cut until it fits the measurement. Then the seams are made neat, and measured once again.

Whoever cuts first and measures afterwards will find a reason why 60 cm is fine as well. It is just the same with tests written afterwards: they tend to confirm what is already there.

## TABLE Key terms
| Term | Meaning | Example |
| Red | Test fails, as expected | Method does not exist |
| Green | Simplest code that fulfils it | Even a fixed value |
| Refactor | Tidy up, tests stay green | Rename, extract |
| Triangulation | Second example forces the rule | 10 and 12 tickets |
| Outside-in | Begin with the user's view | Request, then rule |
| Characterisation test | Records present behaviour | For old code |

## CODE First example
The rhythm for a ticket price, shown as the tests that were added one after the other. Each one was red first.
```java
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TicketPriceTest {
    // 3. After tidying up. After test 1, the method consisted only of: return 1000;
    static int priceCents(int age, boolean cinemaDay) {
        int price = age < 14 ? 600 : 1000;
        return cinemaDay ? price - 200 : price;
    }

    @Test void adultPaysTheFullPrice() { assertEquals(1000, priceCents(30, false)); }      // 1

    @Test void childPaysLess() { assertEquals(600, priceCents(13, false)); }               // 2: forces the if

    @Test void fourteenIsNoLongerAChild() { assertEquals(1000, priceCents(14, false)); }   // 3: fixes the limit

    @Test void cinemaDayIsCheaperForEverybody() {                                          // 4: new rule
        assertEquals(800, priceCents(30, true));
        assertEquals(400, priceCents(13, true));
    }
}
```

## STEPS Level 2: Working knowledge
The cycle, a few minutes long:
1. Write down a list of the cases on paper. Choose the simplest.
2. Write the test. Run it. It must fail, and for the expected reason.
3. Write the simplest code that makes it green. It may be ugly.
4. Run all tests.
5. Tidy up: names, repetition, structure. The tests stay green.
6. Cross out the case, add new ones that came to mind, and continue.

So that it works:
7. Steps as small as your uncertainty is large. If something is easy, take larger ones.
8. If you are stuck for more than ten minutes: go back to the last green state, and choose a smaller step.
9. Never change behaviour and structure at the same time.
10. An error is reported: first a test that shows it, then the correction.

Why must it be red first?
11. A test that has never been red may check nothing at all.

## DIAGRAM The rhythm
List of cases -> Red test : choose the simplest
Red test -> Green : simplest code
Green -> Tidy up : tests stay green
Tidy up -> List of cases : cross out, add
Green -> Red test : next example

## TEXT Level 3: Advanced
Two schools. The classic one begins with the rule inside, uses real objects and checks results. The London one begins outside with the request, and invents the neighbours needed as mocks. The first leads to tests that survive restructuring. The second helps to find the division into objects. In practice, both are mixed: begin outside with one test for the whole story, then develop the rules inside with the classic way.

The simplest code that makes a test green is often a fixed value. This is not a joke: it proves that the test works, and the second example forces the real rule. If the way is obvious, write it down at once.

Tests follow behaviour, not classes. If you extract a new class while tidying up, it does not need its own test, as it is already covered by the existing ones. One test per method would cement the structure.

TDD does not find what you have not thought of. For this there are other tools: random inputs with properties that must always hold, mutation tests, and people who try things out.

For old code without tests, the order does not work. First record what it does today, right or wrong, with characterisation tests. Then create a place where something can be inserted, and only then develop the new part test-driven.

## CODE Production example
The result after eleven small steps: seats next to each other, as close to the middle as possible. The names of the tests are the list of cases.
```java
import java.util.*;
import java.util.stream.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SeatFinder {
    /** row: '.' free, 'x' taken. Returns the first seat (from 0) of the best block. */
    static OptionalInt best(String row, int seats) {
        if (seats < 1) throw new IllegalArgumentException("at least one seat");
        return IntStream.rangeClosed(0, row.length() - seats)
                .filter(start -> row.substring(start, start + seats).chars().allMatch(c -> c == '.'))
                .boxed()
                .min(Comparator.comparingInt(start -> distanceToMiddle(row, start, seats)))
                .map(OptionalInt::of).orElse(OptionalInt.empty());
    }

    /** Doubled, so that no fractions are needed. */
    private static int distanceToMiddle(String row, int start, int seats) {
        return Math.abs(2 * start + seats - row.length());
    }
}

class SeatFinderTest {
    private static void expect(String row, int seats, Integer start) {
        OptionalInt expected = start == null ? OptionalInt.empty() : OptionalInt.of(start);
        assertEquals(expected, SeatFinder.best(row, seats), row + " for " + seats);
    }

    @Test void singleSeatInAnEmptyRowIsInTheMiddle() { expect(".....", 1, 2); }
    @Test void pairIsInTheMiddle() { expect("......", 2, 2); }
    @Test void takenSeatsAreSkipped() { expect("..x..", 1, 1); }
    @Test void blockMustNotBeInterrupted() { expect(".x...", 2, 2); }
    @Test void onATieTheLeftOneWins() { expect("....", 1, 1); }
    @Test void nothingFits() { expect(".x.x.", 2, null); }
    @Test void groupLargerThanTheRow() { expect("...", 4, null); }
    @Test void emptyRow() { expect("", 1, null); }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Clear rule, many cases | TDD | Its strongest field |
| Correcting an error | Test first | Proves cause and remedy |
| New library, unknown terrain | Try out, then throw away | You do not know the aim yet |
| Appearance of a page | Look at it, then tests | Eye instead of assertion |
| Old code without tests | Characterisation tests | Record first |

## TEXT Level 4: Architect
TDD cannot be prescribed. Teams told to do so produce tests afterwards and call it TDD. It spreads through working together: in pairs, one writes the test, the other the code, and then they change over.

What can be demanded is the result: no change without a test that would be red without it. Whether it came into being before or after is less important. A reviewer can check this by taking back the change and running the tests.

Its effect on the design is the largest gain. Code that began with a test has clear inputs, few neighbours, and no hidden time.

## TEXT A design decision
A calculation of refunds with nine rules is to be rewritten. Option one: write it and test it at the end. Option two: test-driven, rule by rule. Option three: have the business write examples in a table first, and develop with them.

The team chooses option three combined with two. When filling in the table, it turns out that two rules contradict each other. This takes an hour of conversation, and would otherwise have become an error in production.

## LIST Common mistakes
- Test never seen red. May check nothing. Run it first.
- Tidying up left out. Heap of code. Belongs to the cycle.
- Steps too large. Long red. Go back, smaller.
- One test per method. Structure cemented. Behaviour.
- TDD while trying things out. Slow. Sketch first, then anew.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Describe the cycle | Red, green, tidy up |
| Working | Why red first? | Proves that the test works |
| Advanced | Classic or London school? | Results, neighbours, mixed |
| Architect | How do you introduce it? | In pairs, result counts |

## LIST Remember
- First the what, then the how.
- Red for the expected reason.
- Simplest code, then tidy up.
- Test behaviour, not classes.
- Every error gets a test first.

# Subtopic: Integration and end-to-end testing

# Lesson

## TEXT Big picture
Every part works by itself, and together nothing works: the date is in a different format, a field has a different name, a right is missing in the database. Such errors live between the parts, and only tests that connect several parts can find them. Integration tests check one connection, for instance service and database. End-to-end tests check a complete path, as a customer would take it. The further out a test begins, the more it proves, but the slower and more fragile it becomes, and the harder it is to find the cause. This lesson shows how to get much certainty with few such tests, and how to keep them reliable.

## TEXT Level 1: Basics
Think of a relay race. Each runner is quick by themselves. The race is lost at the handover of the baton. So handovers are practised separately, again and again: two runners, twenty metres. That is the integration test.

Before the competition, there is a complete run or two, with everybody. That is the end-to-end test. Practising handovers only with complete runs would exhaust everybody, and the coach would hardly see which handover went wrong.

## TABLE Key terms
| Term | Meaning | Example |
| Integration test | One real connection | Repository and PostgreSQL |
| End-to-end | Complete path from outside | Search, book, pay |
| Smoke test | Is it alive at all? | After the release |
| Failsafe | Maven plugin for them | Classes ending in IT |
| Test data | Initial state | Own customer per test |
| Awaiting | Wait for a condition | Awaitility |

## CODE First example
A client against a real HTTP server in the test. A mock would never have shown the time limit and the error status.
```java
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class RatingClient {
    private final HttpClient http = HttpClient.newHttpClient();
    private final URI base;
    RatingClient(URI base) { this.base = base; }

    String rating(long film) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(base.resolve("/ratings/" + film)).timeout(Duration.ofMillis(300)).build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 404) return "none";
        if (response.statusCode() != 200) throw new IOException("status " + response.statusCode());
        return response.body();
    }
}

class RatingClientIT {
    HttpServer server;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);           // free port
        server.createContext("/ratings/7", exchange -> {
            exchange.sendResponseHeaders(200, 3);
            exchange.getResponseBody().write("4.5".getBytes());
            exchange.close();
        });
        server.createContext("/ratings/9", exchange -> { });                            // never answers
        server.start();
    }

    @AfterEach void stop() { server.stop(0); }

    @Test
    void readsMissesAndGivesUp() throws Exception {
        var client = new RatingClient(URI.create("http://localhost:" + server.getAddress().getPort()));
        assertEquals("4.5", client.rating(7));
        assertEquals("none", client.rating(8));
        assertThrows(HttpTimeoutException.class, () -> client.rating(9));
    }
}
```

## STEPS Level 2: Working knowledge
What deserves an integration test?
1. Every kind of connection: database, queue, foreign interface, files.
2. For each, the good case, an error and a time limit.
3. Not every business case. These are checked below.

Separating in Maven:
4. Surefire runs classes ending in Test in the test phase.
5. Failsafe runs classes ending in IT in the phase integration-test, and evaluates them in verify.
6. So call mvn verify, and not mvn integration-test, as otherwise nothing is tidied up and errors are not reported.

End-to-end tests:
7. Three to ten paths that earn money or whose failure would be embarrassing.
8. Each test creates its own data and does not rely on any that is already there.
9. Prepare through the interface, and use the surface only for what is really to be tested.
10. Wait for conditions, never for time.
11. On failure, keep: screenshot, logs, trace number.

After the release:
12. A smoke test: start page, login, a search.

## DIAGRAM A complete path
Test -> Test system : create customer
Test -> Browser : search and book
Browser -> Shop : requests
Shop -> Payment simulator : charge
Shop -> Queue : booking created
Queue -> Mail catcher : confirmation
Test -> Mail catcher : wait until there

## TEXT Level 3: Advanced
Flaky tests have few causes: fixed waiting times, shared data, dependence on the order, real time, foreign systems, and genuine race conditions in the application. The last one is valuable: do not dismiss a flaky test before you have ruled this out.

Repeating red tests automatically hides all of them. If you do it, count: a test that is only green at the second attempt goes on a list with a person responsible and a date.

Calculate the reliability. If each of 100 end-to-end tests is reliable to 99.5 percent, a complete run is green only in about 61 percent of cases, although nothing is broken. This is the actual reason for having few.

The environment is the largest item of cost. A permanent one shared by everybody is always somewhat broken and in the wrong version. Better: a fresh one for each merge request, with containers or its own namespace, that is deleted afterwards. If this is not possible because there are too many services, contracts replace most of the joint tests.

Foreign systems are replaced by simulators at the network boundary. A few tests against the real test access of the payment provider run at night, and may be red without stopping a release.

Tests in production are not a contradiction: a synthetic purchase every five minutes, with a marked customer, finds what no test environment shows.

## CODE Production example
Waiting for a result instead of for time: checks at short intervals, ends immediately when fulfilled, and says at the end what was last seen. Awaitility offers the same ready-made.
```java
import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.function.Predicate;

class Eventually {
    static <T> T eventually(String what, Duration atMost, Callable<T> read, Predicate<T> fulfilled) {
        long end = System.nanoTime() + atMost.toNanos();
        long pause = 20;
        T last = null;
        Exception error = null;
        do {
            try {
                last = read.call();
                error = null;
                if (fulfilled.test(last)) return last;
            } catch (Exception e) {
                error = e;                                          // not there yet: try again
            }
            sleep(Math.min(pause, Math.max(1, (end - System.nanoTime()) / 1_000_000)));
            pause = Math.min(pause * 2, 500);
        } while (System.nanoTime() < end);
        throw new AssertionError(what + " not fulfilled within " + atMost.toMillis() + " ms, last seen: "
                + (error != null ? error : last), error);
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("interrupted while waiting", e);
        }
    }
}
// String mail = eventually("confirmation", Duration.ofSeconds(10), () -> mails.lastFor("ada-4711@example.com"), Objects::nonNull);
```

## TABLE This or that
| Situation | Use | Reason |
| Rule with many cases | Unit test | Quick, precise |
| One connection | Integration test | Real counterpart |
| Service of another team | Contract test | Without a joint environment |
| Purchase from start to finish | End-to-end, few | Interaction |
| After the release | Smoke test, synthetic purchase | Real environment |

## TEXT Level 4: Architect
Give every test an owner. End-to-end tests that belong to "everybody" are looked after by nobody. The team that owns the path also owns the test.

Ask of each large test: which error would only it find? If there is no answer, it can be moved down.

Consider the time between the change and the message. An error found after five minutes is corrected at once. After a night, it is searched for by three people.

## TEXT A design decision
Two services exchange events. An error in the format reached production. Option one: an end-to-end test over both. Option two: an integration test per service with a real queue, plus a contract for the format. Option three: only a schema registry.

Option one would have found it, but needs both services in an environment. The team chooses option two: each side is checked by itself in its own pipeline within two minutes.

## LIST Common mistakes
- Everything end to end. Slow, unreliable. Few paths.
- Shared test customers. Influence each other. Own data.
- Fixed pauses. Slow and flaky. Wait for the condition.
- Repeating until green. Real errors hidden. Count and correct.
- mvn integration-test called. Errors ignored. mvn verify.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Unit or integration test? | One part, one connection |
| Working | Surefire or Failsafe? | Test, IT, verify |
| Advanced | Why few end-to-end tests? | Reliability multiplies |
| Architect | How do you replace joint environments? | Contracts, fresh environments |

## LIST Remember
- Errors live at the handover.
- One connection per integration test.
- Few complete paths.
- Own data for each test.
- Flaky means: find the cause.

# Questions

## CODE_OUTPUT MEDIUM
Each test is reliable to 99.5 percent, that is, in 0.5 percent of runs it is red for no reason. What is printed?
```java
public class Main {
    public static void main(String[] args) {
        for (int tests : new int[]{10, 100, 300}) {
            double allGreen = Math.pow(0.995, tests);
            System.out.print(tests + ": " + Math.round(allGreen * 100) + "%  ");
        }
        System.out.println();
    }
}
```
ANSWER: `10: 95%  100: 61%  300: 22%  `. With 300 tests, almost four out of five runs are red although nothing is broken.
WHY: This is why the number of large tests must remain small, and why even "rarely flaky" is not acceptable. Whoever is used to red runs overlooks the real error. Unit tests with their practically complete reliability do not have this problem, even with thousands of them.

## THEORY MEDIUM
Why does Maven have a separate plugin (Failsafe) for integration tests, and why should you call `mvn verify` and not `mvn integration-test`?
ANSWER: Surefire breaks off the build at the first red test. With integration tests, something has usually been started beforehand (containers, server) that must be stopped afterwards. Failsafe therefore only notes failures in the phase `integration-test`, lets `post-integration-test` tidy up, and only makes the build fail in the phase `verify`. If you call `mvn integration-test`, the run ends before tidying up and before the evaluation: red tests do not lead to a failed build.
WHY: The goals `integration-test` **and** `verify` must both be bound in the plugin. If the second is missing, the build is always green. By default, Failsafe finds classes of the pattern `*IT`, `IT*` and `*ITCase`.

## SCENARIO HARD
An end-to-end test "buy a ticket and receive a confirmation" is red in about one in 15 runs, always at "confirmation not found". The team suggests extending the pause from 5 to 20 seconds. How do you proceed?
ANSWER: First find out whether the test or the application is at fault. A mail that is occasionally missing would be a real error, and customers would notice it too.
- Look at a failed run by means of its trace number: was the event written, sent, processed? Did the mail arrive late or never?
- If late: replace the pause by waiting for the condition, with an upper limit, for example 30 seconds. So the test is usually finished after a second. And ask why it sometimes takes so long.
- If never: typical causes are an event sent before the transaction was committed, a consumer that swallows errors, or a missing outbox.
- If the mail is there but not found: do the tests share an address? Use a unique address per run.
- Until it is clarified: take it out of the blocking run, with a person responsible and a date, but do not delete it.
- Run it 200 times afterwards to prove that it is stable.
WHY: "One in 15" may well be the error rate in production. Extending the pause would have made the only witness fall silent.

# Subtopic: RestAssured

# Lesson

## TEXT Big picture
MockMvc tests a controller from inside. Sometimes you want to look from outside, like a customer: a real address, a real connection, whatever language the server is written in. RestAssured is a Java library for this. A test reads almost like a sentence: given these headers, when I call this address, then I expect this status and this content. It is suited to tests of the finished interface in a test environment, to smoke tests after a release, and to services that do not use Spring. This lesson shows the basic form, reusing settings, logins, checking against a schema, and where a different tool is more suitable.

## TEXT Level 1: Basics
Think of a mystery shopper. They do not know the kitchen of the restaurant, they order like everybody else, and then fill in a form: was the food warm, was the bill right, how long did it take?

They do not find out why the soup was cold. But if they are satisfied, then real guests will be too. And they can check any restaurant, no matter which cooker is in the kitchen.

## TABLE Key terms
| Term | Meaning | Example |
| given | Preparation | Header, body, login |
| when | The call | get("/films/7") |
| then | The check | statusCode(200) |
| JsonPath | Place in the answer | items[0].title |
| Specification | Reusable settings | Base address, token |
| Schema | Permitted form | JSON Schema |

## CODE First example
Creating a booking and reading it back: the two calls that prove that something was really saved.
```java
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

class BookingApiTest extends ShopApi {
    @Test
    void bookingCanBeReadBack() {
        String location =
                given().spec(ada())
                        .contentType(ContentType.JSON)
                        .body("""
                                {"showing": "alien-20h", "seats": ["F7", "F8"]}""")
                .when()
                        .post("/bookings")
                .then()
                        .statusCode(201)
                        .extract().header("Location");

        given().spec(ada())
        .when()
                .get(location)
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("seats", hasSize(2))
                .body("seats", containsInAnyOrder("F7", "F8"))
                .body("totalCents", equalTo(2000));
    }
}
```

## STEPS Level 2: Working knowledge
Building up a project with it:
1. The address from a setting, never fixed in the test, so that the same tests run against every environment.
2. Common settings in one RequestSpecification: address, token, time limits, log.
3. Log only if something fails: enableLoggingOfRequestAndResponseIfValidationFails. Hide the Authorization header.
4. Obtain the token once per run, not per test.

Checking:
5. Status and Content-Type always.
6. A few fields that matter. Several in one then() with body.
7. For the form of the answer: matchesJsonSchemaInClasspath.
8. Read out values with extract, or convert into a record with as.

Pay attention to numbers:
9. Decimal numbers in JSON are read as float by default. Comparing with a double fails. Set BIG_DECIMAL, or avoid decimal numbers for money anyway.

Set time limits:
10. Without them, a hanging server also makes the test run hang.

## DIAGRAM Test from outside
Test -> Specification : address and token
Specification -> Gateway : real HTTP
Gateway -> Booking : forwards
Booking -> Database : saves
Gateway -> Test : status and JSON
Test -> Schema : form correct

## TEXT Level 3: Advanced
Tests from outside should check what only occurs outside: rights through the gateway, headers such as Location behind a proxy, compression, limits, versions of the interface. If they repeat all business cases, they are slow duplicates.

They need data. Whoever relies on "customer 4711" existing has a flaky test as soon as somebody changes them. Every test creates what it needs through the interface. If this is not possible, a separate interface for test data is needed, which is not contained in production.

Since version 7, the path language is a module of its own. With json-path-gpath, everything stays as it has always been, including filters such as items.find { it.title == 'Alien' }.year. With json-path-jayway, the common JSONPath applies: items[*].id. If neither is present, every check with a path fails with a clear message. Paths are text without a check by the compiler. For more complex checks, convert into records, and use AssertJ.

A schema finds missing and additional fields and wrong types at once. Generate it from the OpenAPI description, so that there is only one truth. A validator as a filter can compare each request and answer with the description automatically.

The versions deserve attention. Up to version 6, RestAssured itself was based on Groovy and on the HTTP client from Apache. Version 7 uses the client of the JDK and needs Groovy only for the old path language. Time limits are now set with connectTimeout and readTimeout. Spring Boot 4.2 does not prescribe a version, so specify it yourself.

In a Spring project, RestTestClient is often sufficient. The strength of RestAssured is independence.

## CODE Production example
The common base: address from outside, token fetched once, time limits, log only on failure, without the token.
```java
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.*;
import io.restassured.common.config.NumberReturnType;
import io.restassured.specification.RequestSpecification;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import static io.restassured.RestAssured.given;

abstract class ShopApi {
    private static final Map<String, String> TOKENS = new ConcurrentHashMap<>();

    static String baseUri() {
        String uri = System.getProperty("shop.uri");
        if (uri == null) throw new IllegalStateException("start with -Dshop.uri=https://test.cinema.example");
        return uri;
    }

    static RequestSpecification ada() { return as("ada"); }

    static RequestSpecification as(String user) {
        String token = TOKENS.computeIfAbsent(user, ShopApi::login);
        return new RequestSpecBuilder()
                .setBaseUri(baseUri())
                .addHeader("Authorization", "Bearer " + token)
                .setConfig(config())
                .build();
    }

    private static String login(String user) {
        return given().config(config()).baseUri(baseUri()).formParam("user", user)
                .when().post("/test-login")
                .then().statusCode(200).extract().path("token");
    }

    private static RestAssuredConfig config() {
        return RestAssuredConfig.config()
                .httpClient(HttpClientConfig.httpClientConfig()
                        .connectTimeout(Duration.ofSeconds(2))
                        .readTimeout(Duration.ofSeconds(10)))
                .jsonConfig(JsonConfig.jsonConfig().numberReturnType(NumberReturnType.BIG_DECIMAL))
                .logConfig(LogConfig.logConfig()
                        .enableLoggingOfRequestAndResponseIfValidationFails()
                        .blacklistHeader("Authorization"));
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Controller in a Spring project | MockMvc, RestTestClient | Without a server, quick |
| Deployed system, any language | RestAssured | Purely from outside |
| Testers without Java | Postman, Bruno, Hurl | Text files, command line |
| Load | k6, Gatling | Many users at once |
| Agreement between teams | Contract test | Shows who is affected |

## TEXT Level 4: Architect
Place these tests in the repository of the service, and not in a separate one of the test department. Then the change to the interface and the test belong to the same review.

Mark a small part as a smoke test (tag smoke). It only reads, and may therefore also run against production after each release. If it is red, the release is taken back automatically.

Decide early where test data come from. Most projects of this kind do not fail because of the tool, but because nobody can create a customer with three bookings.

## TEXT A design decision
Smoke tests after the release are to be automated. Option one: Selenium through the surface. Option two: RestAssured against the interface, only reading. Option three: only the health address.

The health address was green the last time, while the login did not work. Selenium takes minutes. The team chooses option two: eight calls in six seconds, plus one single check in the browser.

## LIST Common mistakes
- Address fixed in the test. Only runs on one computer. Setting.
- Relying on existing data. Flaky. Create your own.
- Token in the log. Leak. Hide the header.
- Comparing double with float. Red without a reason. BigDecimal.
- Without a time limit. The run hangs. Set limits.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is it for? | Test interfaces from outside |
| Working | How do you avoid repetition? | Specification |
| Advanced | How do you check the form? | JSON Schema, OpenAPI |
| Architect | When not? | Spring slice, load, contracts |

## LIST Remember
- Given, when, then.
- From outside, like a customer.
- Create your own data.
- Log only on failure, without tokens.
- Few cases, real environment.

# Questions

## MULTIPLE_CHOICE HARD
The answer is `{"price": 12.5}`. The check `.body("price", equalTo(12.5))` fails with "Expected: <12.5> Actual: <12.5F>". Why?
OPTIONS:
( ) JSON transfers numbers as text
( ) `equalTo` does not work with numbers
(*) RestAssured reads decimal numbers as `Float` by default, and `12.5` in Java is a `Double`; objects of different types are never equal
( ) The server rounds the number
ANSWER: Compare with `12.5f`, or switch the configuration to `BIG_DECIMAL` or `DOUBLE`.
WHY: `equalTo` uses `equals`, and `Double.valueOf(12.5).equals(12.5f)` is false. For amounts of money, `float` is unsuitable anyway: use whole cents, or `NumberReturnType.BIG_DECIMAL` and compare with `comparesEqualTo`, since `equals` of `BigDecimal` also compares the number of decimal places.

## CODING MEDIUM
Write a RestAssured test for paging (path module `json-path-gpath`): `GET /films?page=0&size=2` supplies `items` and `next` (address of the next page or `null`). The test should follow all pages and check that no film appears twice and that there are at most 50 pages.
ANSWER: Follow `next` in a loop, collect the numbers in a set, and stop with an error at the upper limit.
WHY: The upper limit is important: if `next` points to the same page because of an error, the test would otherwise run forever. The test uses the address given by the server instead of putting it together itself, just as a good client does. With the module `json-path-jayway`, the path would be `items[*].id`.
EXAMPLE:
```java
import io.restassured.response.Response;
import java.util.*;
import org.junit.jupiter.api.Test;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

class PagingTest {
    @Test
    void everyFilmExactlyOnce() {
        Set<Integer> seen = new HashSet<>();
        String next = "/films?page=0&size=2";
        int pages = 0;
        while (next != null) {
            assertTrue(++pages <= 50, "too many pages, does next point to itself?");
            Response response = given().baseUri(System.getProperty("shop.uri"))
                    .when().get(next)
                    .then().statusCode(200).extract().response();
            List<Integer> ids = response.path("items.id");
            for (int id : ids) assertTrue(seen.add(id), "film " + id + " appears twice");
            next = response.path("next");
        }
        assertFalse(seen.isEmpty());
    }
}
```

## SCENARIO HARD
You are to introduce automated interface tests for a system of 12 services in Java and Node. So far, everything has been tested by hand with Postman, with about 300 stored requests. How do you proceed?
ANSWER: Do not simply automate all 300 requests, but first sort them by what they prove.
- Divide up: business rules (belong as unit tests in the service), edge of a single service (MockMvc or its equivalent in Node), agreements between services (contracts), and paths over several services.
- Only the last group and a smoke test are candidates for RestAssured, probably 15 to 30.
- Solve the question of data first: how does a test create a customer, a showing, a booking? Without an answer, every test becomes flaky.
- Address, login and time limits in a common base. Token once per run.
- Begin with the three most important paths, in the pipeline from the first day. A suite that only runs on one computer is outdated after a month.
- Put them where the service is changed. For paths across services, name a responsible team.
- Keep Postman for trying things out. That is what it is good at.
- Success after three months: how many errors were found, how often was it red for no reason?
WHY: 300 automated requests with fixed data would be red after two weeks and switched off after four. The order is: decide the level, secure the data, then the tool.

# Subtopic: Selenium WebDriver

# Lesson

## TEXT Big picture
Some errors only show in the browser: the button is covered by a banner, the script stops because of an error, the login does not return to the right page. No test of the interface notices this. Selenium WebDriver controls a real browser by program: open a page, fill in, click, read. It is the standard of the W3C, works with all major browsers, and has existed for a long time, so that you encounter it in many companies. Tests of this kind are the slowest and most delicate of all. This lesson shows how to write them so that they are reliable: with good locators, waiting for conditions, page objects, and above all few of them.

## TEXT Level 1: Basics
Think of somebody who gives instructions by telephone to a person sitting at a computer: "Click on Book. Do you see the seat plan? No? Then wait until you see it. Now click on F7."

Whoever says "wait three seconds and then click" will fail as soon as the line is slow. And whoever says "click on the third button from the left" will fail when somebody adds a button. "Click on Book" always works.

## TABLE Key terms
| Term | Meaning | Example |
| WebDriver | Controls the browser | ChromeDriver |
| Locator | Finds an element | data-testid |
| Explicit wait | Until the condition holds | WebDriverWait |
| Page object | Class for one page | SeatPage |
| Headless | Without a visible window | In the pipeline |
| Grid | Many browsers on other computers | In parallel |
| Stale element | Element has been replaced | After re-rendering |

## CODE First example
Open, act, wait for the result, check. The browser is closed in every case.
```java
import java.time.Duration;
import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.*;
import org.openqa.selenium.support.ui.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class BuyTicketTest {
    WebDriver driver;

    @BeforeEach
    void open() {
        driver = new ChromeDriver(new ChromeOptions().addArguments("--headless=new", "--window-size=1280,900"));
        driver.get(System.getProperty("shop.uri") + "/showings/alien-20h");
    }

    @AfterEach void close() { driver.quit(); }

    @Test
    void seatIsBooked() {
        var wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(ExpectedConditions.elementToBeClickable(testId("seat-F7"))).click();
        wait.until(ExpectedConditions.elementToBeClickable(testId("book"))).click();      // enabled only after the choice

        WebElement message = wait.until(ExpectedConditions.visibilityOfElementLocated(testId("confirmation")));
        assertEquals("Booked: F7", message.getText());
    }

    static By testId(String name) { return By.cssSelector("[data-testid='" + name + "']"); }
}
```

## STEPS Level 2: Working knowledge
Finding elements, in this order:
1. An attribute intended for this, such as data-testid, or a stable id.
2. Visible label or name, as the user sees it.
3. Never position, generated class names or long XPath expressions.

Waiting:
4. Always explicitly for a condition: visible, clickable, text contained.
5. Do not mix with implicit waits. The times influence each other in unpredictable ways.
6. No Thread.sleep.

Structure:
7. One page object per page or area. It knows the locators and offers actions such as chooseSeat.
8. Checks belong in the test, not in the page object.
9. Each test logs in by itself, but not through the form: obtain the session via the interface and set the cookie.

Operation:
10. Selenium Manager finds or loads the matching driver by itself, since version 4.6.
11. In case of failure, save a screenshot, the HTML and the console of the browser.
12. Always quit, not close, as otherwise browser processes remain.

## DIAGRAM Who talks to whom
Test -> Page object : choose seat F7
Page object -> WebDriver : find, wait, click
WebDriver -> ChromeDriver : W3C commands
ChromeDriver -> Browser : carries them out
Browser -> Shop : requests
Test -> Failure report : screenshot, HTML

## TEXT Level 3: Advanced
StaleElementReferenceException means: the element that you hold no longer exists in the page. Modern frameworks replace parts of the page with every change. So do not store elements, but locators, and search again directly before use.

ElementClickInterceptedException means that something else lies on top, often a loading indicator or a cookie notice. Wait until it has gone. A click by JavaScript would get around the obstacle, but the user cannot do that. So you would hide a real error.

Clickable means visible and enabled for Selenium. Whether the script has already attached its handler to the button is not known. With pages rendered by the server first, the click may come to nothing. A mark that the application sets when it is ready helps.

Running in parallel requires one browser per thread and separate data. The time then depends on the number of browsers, and each needs several hundred megabytes of memory.

Newer tools such as Playwright wait by themselves before each action, record a trace with pictures, and control network requests. For new projects, they are often the better choice, also with Java. With WebDriver BiDi, Selenium is receiving similar possibilities: events from the browser, such as console and network.

Accessible names as locators have a pleasant side effect: if the test cannot find the button by its label, a screen reader cannot either.

## CODE Production example
A page object that stores locators and not elements, repeats when the page has been redrawn, and collects evidence on failure.
```java
import java.io.*;
import java.nio.file.*;
import java.time.Duration;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

class SeatPage {
    private static final By LOADING = testId("loading");
    private static final By CONFIRMATION = testId("confirmation");
    private final WebDriver driver;
    private final WebDriverWait wait;

    SeatPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(LOADING));
    }

    SeatPage choose(String seat) {
        click(testId("seat-" + seat));
        wait.until(ExpectedConditions.attributeToBe(testId("seat-" + seat), "aria-pressed", "true"));
        return this;
    }

    String book() {
        click(testId("book"));
        return wait.until(ExpectedConditions.visibilityOfElementLocated(CONFIRMATION)).getText();
    }

    /** Searches again with every attempt: the page may have been redrawn in between. */
    private void click(By locator) {
        wait.withMessage("cannot click " + locator)
                .ignoring(StaleElementReferenceException.class, ElementClickInterceptedException.class)
                .until(browser -> {
                    WebElement element = browser.findElement(locator);
                    if (!element.isDisplayed() || !element.isEnabled()) return false;
                    element.click();
                    return true;
                });
    }

    void saveEvidence(Path folder) throws IOException {
        Files.createDirectories(folder);
        Files.write(folder.resolve("page.png"), ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
        Files.writeString(folder.resolve("page.html"), driver.getPageSource());
    }

    private static By testId(String name) { return By.cssSelector("[data-testid='" + name + "']"); }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Single component of the surface | Test of the component | Milliseconds |
| New project, end to end | Playwright | Waits by itself, trace |
| Existing suite, many languages | Selenium | Standard, widespread |
| Real Safari on devices | Selenium with Grid or cloud | Real browsers |
| Check of the data only | RestAssured | Without a browser |

## TEXT Level 4: Architect
The surface changes most frequently of all. So every test there costs maintenance forever. Limit the number deliberately, for example to ten paths, and demand that whoever adds one removes another or gives a reason.

Agree with the front-end developers on stable attributes. If data-testid is part of the definition of "finished", most of the fragility disappears.

A change of tool is only worthwhile if the tests are good. Whoever transfers 200 flaky Selenium tests to Playwright has 200 flaky Playwright tests.

## TEXT A design decision
A suite with 220 Selenium tests needs three hours, and every third run is red. Option one: change to Playwright. Option two: more parallel browsers. Option three: sort out, then decide.

The team chooses option three. 140 tests check rules or fields that a component test covers. 50 are duplicates. 30 remain, of which 12 are rewritten with page objects and explicit waiting. The run needs nine minutes. The question about the tool is no longer urgent.

## LIST Common mistakes
- Fixed pauses. Slow and flaky. Explicit wait.
- Locator by position. Breaks with every change. data-testid.
- Storing elements. Stale. Store locators.
- Click by JavaScript. Hides real errors. Wait for the obstacle.
- close instead of quit. Processes remain. quit in AfterEach.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does WebDriver do? | Controls a real browser |
| Working | How do you wait correctly? | Condition, explicit |
| Advanced | What is a stale element? | Page redrawn, search again |
| Architect | How many such tests? | Few, important paths |

## LIST Remember
- Wait for conditions.
- Stable attributes as locators.
- Page objects know the page, tests the rule.
- Evidence on failure.
- As few as possible.

# Questions

## THEORY HARD
A test finds the button, stores the `WebElement` in a field, chooses a seat and then clicks on the button. Occasionally, `StaleElementReferenceException` occurs. Explain the cause, and give a solution that does not simply catch the exception.
ANSWER: A `WebElement` is a reference to a very specific node of the page. After choosing the seat, the framework redraws this area and replaces the node with a new one that looks the same. The old reference points to nothing. Solution: store the locator (`By`) instead of the element, and search again directly before the click, if necessary waiting for the visible sign that the redrawing is finished, for example the changed total.
WHY: The error is "occasional" because it depends on whether the redrawing takes place before or after the click. Between searching and clicking, a tiny gap remains in any case; therefore good helper methods repeat both together, and not just the click. The older `PageFactory` with `@FindBy` also searches again with every access, unless `@CacheLookup` is set.

## MULTIPLE_CHOICE HARD
A click fails with `ElementClickInterceptedException`, since a cookie notice covers the button. What is the best reaction?
OPTIONS:
( ) Click with `JavascriptExecutor`, as this always works
( ) Insert `Thread.sleep(3000)` before the click
(*) Deal with the notice like a user (accept or refuse it), or set the consent beforehand as a cookie, and then click
( ) Catch the exception and continue
ANSWER: The test should do what a person can do. A click by JavaScript also hits a covered or invisible button.
WHY: Perhaps the notice really covers the button on small screens, and customers cannot buy: this is precisely what such a test is supposed to find. One test should deal with the notice deliberately; all others set the cookie beforehand, since they check something else.

## CODING HARD
Write a JUnit extension that provides evidence only when a test fails: it takes the browser from a supplier, saves a screenshot and the HTML in a folder with the name of the test, and closes the browser in any case. An error while saving must not cover up the actual error.
ANSWER: `AfterEachCallback` with `context.getExecutionException()`. Saving in `try/catch`, closing in `finally`.
WHY: `TestWatcher.testFailed` is only called after `@AfterEach`: if the browser is closed there, it is too late for a picture. That is why the extension takes over both, in the correct order. The attached exception (`addSuppressed`) keeps the information without hiding the original error.
EXAMPLE:
```java
import java.nio.file.*;
import org.junit.jupiter.api.extension.*;
import org.openqa.selenium.*;

class BrowserExtension implements BeforeEachCallback, AfterEachCallback {
    interface Factory { WebDriver open(); }

    private final Factory factory;
    private final Path folder;
    private WebDriver driver;

    BrowserExtension(Factory factory, Path folder) {
        this.factory = factory;
        this.folder = folder;
    }

    WebDriver driver() { return driver; }

    @Override public void beforeEach(ExtensionContext context) { driver = factory.open(); }

    @Override public void afterEach(ExtensionContext context) {
        if (driver == null) return;                                 // opening has already failed
        try {
            context.getExecutionException().ifPresent(failure -> {
                try {
                    String name = context.getRequiredTestClass().getSimpleName() + "." + context.getRequiredTestMethod().getName();
                    Path target = Files.createDirectories(folder.resolve(name));
                    Files.writeString(target.resolve("page.html"), driver.getPageSource());
                    if (driver instanceof TakesScreenshot camera) {
                        Files.write(target.resolve("page.png"), camera.getScreenshotAs(OutputType.BYTES));
                    }
                } catch (Exception e) {
                    failure.addSuppressed(e);
                }
            });
        } finally {
            driver.quit();
            driver = null;
        }
    }
}
// @RegisterExtension BrowserExtension browser = new BrowserExtension(ChromeDriver::new, Path.of("target/evidence"));
```

# Subtopic: JaCoCo

# Lesson

## TEXT Big picture
Which part of the code has never been executed by any test? JaCoCo answers this. It observes the tests while they run, and afterwards colours the source code: green for executed, red for never, yellow for "only half", when a condition was only ever true. This is useful for finding forgotten areas. It becomes harmful as soon as the number itself becomes the goal, since a line is counted as covered even if nobody checked its result. This lesson shows how to set JaCoCo up with Maven, how to read the report, which rules for the build make sense, and why 80 percent can say everything or nothing.

## TEXT Level 1: Basics
Think of a night watchman with a lamp. A plan notes which rooms they have been in. Rooms without a tick are definitely unchecked: there, a door may be open.

A tick only means that the watchman was in the room. Whether they looked behind the curtain is not on the plan. If you pay by ticks, you get somebody who runs through all rooms quickly.

## TABLE Key terms
| Term | Meaning | Example |
| Line coverage | Lines executed | 85 of 100 |
| Branch coverage | Both ways of a condition | if true and false |
| Agent | Observes when classes are loaded | prepare-agent |
| exec file | Raw data of a run | jacoco.exec |
| Rule | Lower limit in the build | Branches at least 0.80 |
| Exclusion | Not counted | Generated classes |

## CODE First example
Agent, report and a rule for the build. All three goals are needed.
```xml
<plugin>
  <groupId>org.jacoco</groupId>
  <artifactId>jacoco-maven-plugin</artifactId>
  <version>0.8.16</version>
  <executions>
    <execution>
      <goals><goal>prepare-agent</goal></goals>       <!-- observes the tests -->
    </execution>
    <execution>
      <id>report</id>
      <phase>verify</phase>
      <goals><goal>report</goal></goals>              <!-- target/site/jacoco/index.html -->
    </execution>
    <execution>
      <id>check</id>
      <goals><goal>check</goal></goals>               <!-- runs in the verify phase -->
      <configuration>
        <rules>
          <rule>
            <element>BUNDLE</element>
            <limits>
              <limit>
                <counter>BRANCH</counter>
                <value>COVEREDRATIO</value>
                <minimum>0.80</minimum>
              </limit>
            </limits>
          </rule>
        </rules>
      </configuration>
    </execution>
  </executions>
</plugin>
```

## STEPS Level 2: Working knowledge
Reading the report:
1. Begin with the package that contains your most important rules, not with the overall number.
2. Red lines: never executed. Is a case missing, or is the code superfluous?
3. Yellow diamonds: one way of the condition is missing. Often it is the error case.
4. Look for red catch blocks. Errors in error handling are only noticed in an emergency.

Which number?
5. Branches say more than lines. An if without an else is completely covered in lines by one test, although the other way was never taken.
6. New code separately: "80 percent of the changed lines" helps more than an overall value for old code.

Exclude with care:
7. Generated classes, configuration, the main class.
8. JaCoCo leaves out methods with an annotation whose name contains Generated, such as those of Lombok.
9. Not: whatever is difficult to test.

If the report is empty:
10. Does another setting argLine in Surefire replace the agent? Then write @{argLine} in it.

## DIAGRAM How the figures arise
prepare-agent -> Test JVM : sets argLine
Test JVM -> Classes : marks when loading
Classes -> exec file : executed places
exec file -> Report : with source code
exec file -> Check : compare with limit
Check -> Build : red if below

## TEXT Level 3: Advanced
JaCoCo works on bytecode. It inserts marks when a class is loaded, and derives from them which instructions have run. Therefore the source line is only an approximation. What the compiler generates by itself, for example for try-with-resources or switch over texts, is filtered out. Newer language elements need a recent version of JaCoCo. With an unknown class file version, there is an error or simply no data.

A place that throws an exception counts as not executed from the last mark on. So a line can appear red although it was reached, for example a call to a method that always throws.

Several runs can be merged: unit tests, integration tests and even a running server to which the agent is attached. With several modules, report-aggregate brings the data together. Otherwise, code tested by a neighbouring module looks untested.

If another tool changes the classes after JaCoCo, the identity no longer matches, and the report says that the execution data does not match. So report and tests must use exactly the same class files.

A limit has side effects. When a number is rewarded, tests arise that execute everything and check nothing. A useful setting is a ratchet: the value must not fall. And mutation tests show whether the covered code is really checked.

## CODE Production example
A ratchet for the build: reads the CSV report, compares each package with the stored state, and only permits improvement.
```java
import java.util.*;
import java.util.stream.Collectors;

class CoverageRatchet {
    /** Share of the covered branches per package, from target/site/jacoco/jacoco.csv. */
    static SortedMap<String, Double> branches(List<String> csv) {
        List<String> head = List.of(csv.getFirst().split(","));
        int name = head.indexOf("PACKAGE"), missed = head.indexOf("BRANCH_MISSED"), covered = head.indexOf("BRANCH_COVERED");
        Map<String, long[]> sums = csv.stream().skip(1).filter(line -> !line.isBlank()).map(line -> line.split(","))
                .collect(Collectors.toMap(cells -> cells[name],
                        cells -> new long[]{Long.parseLong(cells[missed]), Long.parseLong(cells[covered])},
                        (a, b) -> new long[]{a[0] + b[0], a[1] + b[1]}));
        SortedMap<String, Double> result = new TreeMap<>();
        sums.forEach((key, sum) -> {
            if (sum[0] + sum[1] > 0) result.put(key, (double) sum[1] / (sum[0] + sum[1]));
        });
        return result;
    }

    /** Packages that became worse; new ones must reach the minimum. */
    static List<String> violations(Map<String, Double> before, Map<String, Double> now, double minimumForNew) {
        List<String> violations = new ArrayList<>();
        new TreeMap<>(now).forEach((name, value) -> {
            double required = before.getOrDefault(name, minimumForNew);
            if (value < required - 0.005) {                         // rounding should not annoy anybody
                violations.add(String.format(Locale.ROOT, "%s: %.0f%% instead of %.0f%%", name, value * 100, required * 100));
            }
        });
        return violations;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Find forgotten areas | JaCoCo | Quick, precise |
| Are the tests any good? | Pitest | Checks the assertions |
| Old project at 20 percent | Limit for new code | Achievable |
| Course over months, several projects | SonarQube | Reads the JaCoCo report |
| Which code is dead in production? | Agent in operation, for a time | Shows what is unused |

## TEXT Level 4: Architect
Use coverage as a question and never as a grade. "Why is the refund package at 40 percent?" is a good conversation. "Your team has only 74 percent" is a bad one, because it produces tests for getters.

Different limits for different risk: payment 90 percent of the branches plus mutation tests, administration without a limit.

Do not report the number to management without an explanation. It will become a target, and from that moment on, it no longer measures anything.

## TEXT A design decision
Management demands 90 percent for all projects. A team has 62. Option one: write tests until the number is reached. Option two: exclude classes until it fits. Option three: suggest a different rule.

The first two improve the number and not the quality. The team suggests: 80 percent for changed lines, no falling values, and a mutation test for payment. After half a year, the value is 78 percent, and the errors in production have halved.

## LIST Common mistakes
- Number as a goal. Tests without checks. Use as a hint.
- Only lines looked at. Missing cases hidden. Branches.
- argLine overwritten. Empty report. Add to it.
- Everything difficult excluded. Self-deception. Only generated code.
- Modules considered singly. Wrongly red. Aggregate.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is coverage? | Share of executed code |
| Working | Lines or branches? | Both ways of a condition |
| Advanced | How does JaCoCo work? | Agent, marks in bytecode |
| Architect | Which limit do you set? | New code, ratchet, risk |

## LIST Remember
- Red is certain, green is not.
- Branches rather than lines.
- Limit for new code.
- Exclude only what is generated.
- A question, not a grade.

# Questions

## CODE_OUTPUT HARD
The program counts by hand what JaCoCo would count for the branches of an `if` with two conditions (each condition has two outcomes). What is printed?
```java
import java.util.*;

public class Main {
    static final Set<String> TAKEN = new TreeSet<>();

    static boolean mark(String name, boolean value) {
        TAKEN.add(name + "=" + value);
        return value;
    }

    static int price(boolean child, boolean cinemaDay) {
        if (mark("child", child) || mark("day", cinemaDay)) return 600;
        return 1000;
    }

    public static void main(String[] args) {
        price(true, true);
        System.out.print(TAKEN.size() + " of 4, ");
        price(false, false);
        System.out.print(TAKEN.size() + " of 4, ");
        price(false, true);
        System.out.println(TAKEN.size() + " of 4 " + TAKEN);
    }
}
```
ANSWER: `1 of 4, 3 of 4, 4 of 4 [child=false, child=true, day=false, day=true]`. With `true, true`, the second condition is not evaluated at all because of `||`.
WHY: After the first two calls, all lines are covered (100 percent line coverage), but only 3 of 4 branches: "no child, but cinema day" has never been tested. This is precisely the case in which an error would remain unnoticed. JaCoCo shows it as a yellow diamond with "1 of 4 branches missed".

## MULTIPLE_CHOICE HARD
After somebody has entered `<argLine>-Xmx1g</argLine>` in the Surefire plugin, the JaCoCo report is empty, although all tests run. Why?
OPTIONS:
( ) JaCoCo needs more than 1 GB of memory
( ) The report can only be created without parallel tests
(*) `prepare-agent` passes the agent on via the property `argLine`; the fixed value replaces it, so that no agent is loaded
( ) Surefire and JaCoCo cannot be used together
ANSWER: `<argLine>@{argLine} -Xmx1g</argLine>` takes over the value set by JaCoCo and adds to it.
WHY: `@{...}` is evaluated by Surefire only shortly before the start, whereas `${argLine}` is already replaced when reading the POM, when JaCoCo has not yet set the property. If the tests are to run without JaCoCo too, define an empty property `argLine` in the POM, as otherwise the text `@{argLine}` is passed on literally.

## SCENARIO MEDIUM
A project has 92 percent coverage, but still two to three errors per week reach production. Management asks what the figure is good for. How do you investigate, and what do you suggest?
ANSWER: Coverage says that the code was executed, not that the results were checked.
- Take the last ten errors, and ask of each: was the place covered? If yes: did a test check the result? Was the case missing altogether?
- Take samples: tests without an assertion, or only with `assertNotNull` or `verify`. A mutation test for the affected packages makes this visible with a number.
- Look at the distribution: perhaps getters and configuration are at 100 percent, while the branches of the refund are at 50.
- Often the errors do not lie in a class at all, but between services, in SQL or configuration. Unit tests do not find these; integration tests and contracts do.
- Suggest: each error gets a test that shows it first; branches instead of lines; mutation tests for the critical part; coverage only as a hint for gaps.
- Report something different to management: errors in production per release, and the time until they are corrected.
WHY: The figure is not wrong, but answers a different question. It proves gaps, never quality.

# Subtopic: Pitest

# Lesson

## TEXT Big picture
Who checks the tests? Coverage only says that a line has been executed. Pitest goes a step further: it builds small errors into your compiled code, for example turning greater-or-equal into greater, and then runs the tests. If one turns red, the error was noticed. If all stay green, you have found a place where a real error would go unnoticed as well. This is the most honest measure of the quality of tests that exists. It costs computing time, and needs reason when dealing with the results. This lesson shows a complete run using a small example, how to read the report, and how to keep the effort within limits.

## TEXT Level 1: Basics
Think of a bank that tests its guards. It sends people with forged identity cards. If the guard notices, all is well. If somebody gets through, the bank now knows exactly which feature nobody is checking.

The number of guards at the door would say nothing about this. That would be coverage. The forged cards show whether they really look.

## TABLE Key terms
| Term | Meaning | Example |
| Mutant | Copy with one small error | Plus becomes minus |
| Killed | A test turned red | Good |
| Survived | All stayed green | Look at it |
| No coverage | No test reaches the place | Test missing |
| Mutation score | Share of killed ones | 8 of 11 |
| Test strength | Same, only covered places | Quality of checks |
| Equivalent | Change without an effect | Cannot be killed |

## CODE First example
Three tests, every line covered, and yet they miss three errors. Pitest found 11 mutants here and killed 8.
```java
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class Discount {
    static int priceCents(int cents, int tickets, boolean student) {
        if (tickets < 1) throw new IllegalArgumentException("tickets must be at least 1");
        int total = cents * tickets;
        if (tickets >= 10) total = total * 90 / 100;       // survived: >= changed to >
        if (student) total -= 100 * tickets;               // survived: minus to plus, times to divided by
        return total;
    }
}

class DiscountTest {
    @Test void single() { assertEquals(1000, Discount.priceCents(1000, 1, false)); }

    @Test void group() { assertEquals(18000, Discount.priceCents(1000, 20, false)); }      // 10 is missing

    @Test void student() { Discount.priceCents(1000, 2, true); }                           // checks nothing
}
```

## STEPS Level 2: Working knowledge
Setting it up:
1. Plugin org.pitest:pitest-maven, plus pitest-junit5-plugin as its dependency. Without it, no Jupiter tests are found.
2. targetClasses: only packages with rules, not the whole project.
3. Call: mvn test-compile org.pitest:pitest-maven:mutationCoverage.
4. All tests must be green beforehand.

Reading the report in target/pit-reports:
5. Look at the survivors, one by one.
6. Is a limit missing? Then add a test with exactly this value.
7. Is an assertion missing? Then check the result.
8. Is the code superfluous? Then delete it. This happens surprisingly often.
9. Is the change without an effect? Then leave it.

For the example:
10. A test with exactly 10 tickets kills the first.
11. An assertion of 1,800 for the student kills the other two.

Adding a limit to the build:
12. mutationThreshold, first at the present value.

## DIAGRAM A run of Pitest
Tests -> Coverage run : who covers what
Coverage run -> Mutants : only covered lines
Mutants -> Matching tests : one at a time
Matching tests -> Killed : test turned red
Matching tests -> Survived : all green
Survived -> Developer : add a test

## TEXT Level 3: Advanced
Why this is feasible: Pitest changes the bytecode in memory, without compiling anew. It first measures which test covers which line, and then only runs these tests for a mutant, the quickest first, and stops at the first red one. Nevertheless, the effort is roughly the number of mutants times the time of the matching tests. With unit tests of a few milliseconds, this takes minutes. With tests that start a Spring context, it takes days. So exclude those.

The standard set of changes is deliberately small: shifted limits, reversed conditions, calculations, removed calls without a result, changed return values. More are possible, but mainly bring more equivalent ones.

Equivalent mutants cannot be recognised automatically in general. Example: in a method that returns the larger of two numbers, greater and greater-or-equal give the same result. So 100 percent is not a sensible goal.

A removed call without a result, such as a log or an event, survives frequently. Ask: does it matter? For the event, yes: then a verify belongs in the test.

A mutant can cause an endless loop. Pitest breaks this off after a time and counts it as noticed. With flaky tests, the results are worthless, as a mutant may be killed by chance.

For daily use: only changed classes. With withHistory, Pitest remembers results and leaves out what has not changed.

## CODE Production example
The principle in 40 lines: variants of a rule are given to the same tests. Those that nobody notices are reported.
```java
import java.util.*;
import java.util.function.IntBinaryOperator;

class MiniMutation {
    /** A test receives the rule and throws an AssertionError if it is not satisfied. */
    interface RuleTest { void check(IntBinaryOperator rule); }

    record Report(List<String> killed, List<String> survived) {
        long score() { return Math.round(100.0 * killed.size() / (killed.size() + survived.size())); }
    }

    static Report run(IntBinaryOperator original, Map<String, IntBinaryOperator> mutants, List<RuleTest> tests) {
        for (RuleTest test : tests) test.check(original);           // must be green first
        List<String> killed = new ArrayList<>(), survived = new ArrayList<>();
        new TreeMap<>(mutants).forEach((name, mutant) -> (isNoticed(mutant, tests) ? killed : survived).add(name));
        return new Report(killed, survived);
    }

    private static boolean isNoticed(IntBinaryOperator mutant, List<RuleTest> tests) {
        for (RuleTest test : tests) {
            try {
                test.check(mutant);
            } catch (AssertionError | RuntimeException noticed) {
                return true;                                        // the first red one is enough
            }
        }
        return false;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Rules with money, rights, limits | Pitest | Errors are expensive |
| Controllers, configuration | Not | Little logic, slow tests |
| Quick overview of gaps | JaCoCo | Seconds |
| In every merge request | Only changed classes | Time |
| Whole core | At night | Takes longer |

## TEXT Level 4: Architect
Mutation tests are worthwhile where a wrong result is expensive and the code consists of rules. That is usually five to ten percent of a system.

The report is a good teacher. An hour together on the survivors of your own code improves the tests of a team more than any guideline.

Do not make the score a target either. A team that hunts for the last equivalent mutants wastes time. Better a list: the ten survivors in payment, assessed and dealt with.

## TEXT A design decision
Pitest for the whole project takes six hours. Option one: once a month. Option two: only the package with the rules, with the quick tests, in each merge request for changed classes. Option three: give up.

With option one, nobody looks at 800 survivors. The team chooses option two. A run takes 90 seconds, and the survivors appear as comments on the changed lines, where somebody is thinking about them at that moment anyway.

## LIST Common mistakes
- Whole project at once. Hours, too many results. Core only.
- Spring tests included. Endless. Only unit tests.
- 100 percent demanded. Equivalent ones. Judge by reason.
- Junit5 plugin missing. No tests found. Add it.
- Flaky tests. Results by chance. Stabilise first.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a mutant? | Small error built in |
| Working | What do you do with survivors? | Limit, assertion, delete, leave |
| Advanced | Why is it affordable? | Bytecode, only matching tests |
| Architect | Where do you use it? | Core rules, changed code |

## LIST Remember
- Tests that notice nothing are worthless.
- Survivors show where.
- The limits are missing most often.
- Only rules, only quick tests.
- Reason before percent.

# Questions

## CODE_OUTPUT HARD
Two mutants of the rule "from 10 tickets on, 10 percent off" are given to two sets of tests. What is printed?
```java
import java.util.*;
import java.util.function.IntUnaryOperator;

public class Main {
    static boolean notices(IntUnaryOperator mutant, IntUnaryOperator original, int... inputs) {
        for (int n : inputs) if (mutant.applyAsInt(n) != original.applyAsInt(n)) return true;
        return false;
    }

    public static void main(String[] args) {
        IntUnaryOperator original = n -> n >= 10 ? n * 900 : n * 1000;
        Map<String, IntUnaryOperator> mutants = new LinkedHashMap<>();
        mutants.put("boundary", n -> n > 10 ? n * 900 : n * 1000);
        mutants.put("negated", n -> n < 10 ? n * 900 : n * 1000);
        mutants.forEach((name, mutant) -> System.out.print(name + ": "
                + notices(mutant, original, 1, 20) + "/" + notices(mutant, original, 9, 10) + "  "));
        System.out.println();
    }
}
```
ANSWER: `boundary: false/true  negated: true/true  `. The values 1 and 20 cover both branches, but do not notice the shifted limit. With 9 and 10, directly at the limit, both are noticed.
WHY: 100 percent branch coverage is achieved with both sets. Only the second really checks the rule. This is the most frequent finding of mutation tests, and also the most frequent error in programming: off by one.

## THEORY HARD
What is an equivalent mutant? Give an example, and explain why a mutation score of 100 percent is not a sensible requirement.
ANSWER: An equivalent mutant changes the code but not the behaviour, so no test in the world can notice it. Example: in `max(a, b) { return a > b ? a : b; }`, changing `>` to `>=` has no effect, since with equal values both results are the same. Another one: changing the limit in `if (list.size() > 0) sort(list)`, because sorting an empty list does nothing. Whether a mutant is equivalent cannot be decided automatically in general.
WHY: Whoever demands 100 percent forces developers to bend the code or to write pointless tests. However, some equivalent mutants are a useful hint: in the second example, the condition is superfluous and can be deleted.

## SCENARIO MEDIUM
Pitest reports for your payment package: 40 mutants, 31 killed, 4 without coverage, 5 survived. Two of the survivors are "removed call to `AuditLog::record`", two are changed limits, one is in `toString`. What do you do with each, and what are the two key figures?
ANSWER: The mutation score is 31 of 40, that is 78 percent. The test strength considers only covered ones: 31 of 36, that is 86 percent.
- 4 without coverage: no test reaches the place at all. Look at what is there; often it is error handling. Write tests.
- 2 calls to the audit log: with payments, this is a duty and not a triviality. A `verify` or, better, a fake whose entries are checked.
- 2 limits: add tests with exactly the limit value and the one next to it. Ask the business if it is unclear whether the limit is included.
- `toString`: does it matter? Usually not. Leave it, or exclude `toString` from the run. But if it hides a card number, it needs a test.
- Afterwards, set the limit in the build to the new value, so that it does not get worse.
WHY: The figure only shows how much there is to do. The benefit arises from judging each survivor individually, and this takes less than an hour with five of them.

# Subtopic: Spring Cloud Contract

# Lesson

## TEXT Big picture
Two teams agree on an interface. Consumers develop against an imitation of the service, and when both meet, the imitation turns out to have been wrong. Spring Cloud Contract prevents this: the agreement is written in a file with the provider, and two things are generated from it. For the provider, a test that checks whether it keeps to the agreement. For the consumer, a small server that answers in exactly this way. Because both come from the same file, they cannot drift apart. One thing you should know in 2026: the project has left Spring. It is being continued by its original author under the name Stubborn. The idea and the way of writing remain the same, but the coordinates are changing.

## TEXT Level 1: Basics
Think of a key and a lock from the same drawing. The locksmith makes the lock and checks it against the drawing. From the same drawing, they send you a practice lock made of plastic, with which you can try your key at home.

If your key fits the practice lock, it will fit the real one. If each side had made its own drawing, you would only find out in front of the door.

## TABLE Key terms
| Term | Meaning | Example |
| Contract | Request and expected answer | YAML, Groovy |
| Verifier | Generates tests for the provider | FilmsTest |
| Base class | Prepares the provider | ContractBase |
| Stubs | Generated answers as a JAR | film-service-stubs |
| Stub Runner | Starts them for the consumer | WireMock |
| Matcher | Type instead of a fixed value | by_type |

## CODE First example
The contract in the provider's project, under src/test/resources/contracts/films. A test and a stub are created from it.
```yaml
name: film_found
request:
  method: GET
  url: /films/7
response:
  status: 200
  headers:
    Content-Type: application/json
  body:
    id: 7
    title: "Alien"
  matchers:
    body:
      - path: $.title
        type: by_type        # any text is allowed, not only Alien
```

## STEPS Level 2: Working knowledge
With the provider:
1. Plugin spring-cloud-contract-maven-plugin with the name of the base class.
2. The contract comes into the project by merge request, often written by the consumer.
3. During the build, the plugin generates a test class for each folder. It calls the controller.
4. The base class prepares the controller with fixed data, without a database.
5. If the test is green, the JAR with stubs is created and published with the version of the service.

With the consumer:
6. A test with AutoConfigureStubRunner and the name of the JAR.
7. Stub Runner loads it and starts a WireMock server on a free port.
8. Your real client calls it.
9. If the client sends a request that is not in the contract, it receives 404, and the test is red.

Good contracts:
10. Matchers for whatever may vary: numbers, dates, texts.
11. Few fields, only those agreed.
12. Error answers too: 404, 409.

## DIAGRAM One file, two sides
Contract -> Generated test : for the provider
Generated test -> Controller : keeps to it
Contract -> Stub JAR : for consumers
Stub JAR -> Repository : with version
Repository -> Stub Runner : loads
Stub Runner -> Consumer test : answers as agreed

## TEXT Level 3: Advanced
The difference from Pact lies in the direction. With Pact, each consumer generates its expectations from its test, and the broker knows who uses what. Here, the contract lies with the provider, and is discussed in a merge request. This suits teams in the same company that all use the JVM. But the provider does not know automatically who relies on which field. Separate folders for each consumer help with this.

The base class decides how much is really checked. Usually, the controller gets a mocked service. So the contract proves the format, not the business logic. If you leave the whole context running, the generated tests become slow, and data must be prepared.

Messages work too: the contract names a trigger and the expected message. The generated test calls a method in the base class and checks what was sent. For the consumer, the same message can be triggered from the stubs.

Which version of the stubs should the consumer take? The latest (+) shows early what will change, the version in production shows whether it works today. For a release, the second matters.

Status in December 2026: version 5.0.3 from the Spring era still works with Spring Boot 4.2, but it is no longer contained in the Spring Cloud release train 2026.0, so you have to state the version yourself. Updates only appear in the successor project Stubborn, whose Maven group is sh.stubborn. Plan the change, and check the transition guide of the project for its current state.

## CODE Production example
Both sides in Java: the base class of the provider and the test of the consumer with its real client.
```java
/** Provider: the generated tests inherit from this class. */
public abstract class ContractBase {
    @BeforeEach
    void setUp() {
        FilmService films = mock();
        when(films.byId(7)).thenReturn(Optional.of(new Film(7, "Heat")));       // any title fulfils by_type
        RestAssuredMockMvc.standaloneSetup(new FilmController(films));
    }
}

/** Consumer: in a different project, with the published stubs. */
@SpringBootTest(classes = FilmClientStubTest.Config.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
@AutoConfigureStubRunner(
        ids = "com.example.cinema:film-service:1.4.0:stubs",
        stubsMode = StubRunnerProperties.StubsMode.LOCAL)                       // REMOTE in the pipeline
class FilmClientStubTest {
    @Configuration
    static class Config {}

    @StubRunnerPort("film-service") int port;

    @Test
    void clientUnderstandsTheAnswer() {
        FilmClient client = new FilmClient(RestClient.create("http://localhost:" + port));
        assertThat(client.title(7)).contains("Alien");
    }

    @Test
    void whatIsNotAgreedDoesNotWork() {
        FilmClient client = new FilmClient(RestClient.create("http://localhost:" + port));
        assertThatThrownBy(() -> client.titleFromOldAddress(7)).isInstanceOf(HttpClientErrorException.NotFound.class);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Existing projects with it | Keep, plan the change to Stubborn | Same way of writing |
| New, several languages | Pact | Independent, broker |
| Only the form of the interface | OpenAPI comparison | Less effort |
| Foreign provider | WireMock with your own stubs | No joint contract possible |
| Same team, one repository | Ordinary tests | Changed together |

## TEXT Level 4: Architect
A tool that leaves a large project is not dead, but the risk changes: fewer people, a different rhythm, other coordinates. Assess it soberly. Who maintains it, how quickly do security updates arrive, how expensive would it be to leave?

The contracts themselves are the valuable part. They are readable files, and survive the tool. Keep them free of peculiarities, preferably in YAML instead of Groovy with calculations. Then a change remains a matter of days.

Decide on one procedure for the entire company. Two contract tools side by side mean that no service knows all of its consumers.

## TEXT A design decision
15 services use Spring Cloud Contract, and are to be raised to Spring Boot 4.2. Option one: stay at 5.0.3 with a fixed version. Option two: change to Stubborn. Option three: change to Pact.

The team chooses option one for now and option two as the next step. First the update of Spring Boot, then, separately, the new coordinates, beginning with one service. Pact would mean writing all contracts anew, without solving a current problem.

## LIST Common mistakes
- Relying on the Spring Cloud BOM. Version missing since 2026.0. State it yourself.
- Fixed values everywhere. Test data become a contract. Matchers.
- Whole context in the base class. Slow. Controller only.
- Stubs written by hand by the consumer. Drift apart. Use generated ones.
- Only the latest stubs tested. Production differs. Test both.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is generated? | Provider test and stubs |
| Working | What is the base class for? | Prepares the controller |
| Advanced | Difference from Pact? | Provider side, consumer side |
| Architect | What does the move to Stubborn mean? | Support, coordinates, plan |

## LIST Remember
- One file, two sides.
- Stubs exist only if the provider keeps its word.
- Types instead of values.
- It proves the format, not the meaning.
- Since 2026, continued as Stubborn.

# Questions

## MULTIPLE_CHOICE MEDIUM
In the contract, the answer contains `title: "Alien"` with the matcher `by_type`. The mocked service in the provider's base class supplies "Heat". What happens in the generated test, and what does the consumer receive from the stub?
OPTIONS:
( ) The test is red, because "Heat" is not "Alien"
( ) The test is green, and the consumer receives "Heat"
(*) The test is green, and the consumer receives "Alien"
( ) The test is green, and the consumer receives a random text
ANSWER: The matcher applies to the check with the provider: any text is sufficient. The stub always answers with the value from the contract.
WHY: So the consumer can write a repeatable test with a known value, while the provider is not bound to particular data. Without the matcher, the generated test would compare with exactly "Alien", and the test data of the provider would become part of the contract.

## CODING MEDIUM
Write a contract in YAML for creating a booking: `POST /bookings` with a JSON body that contains `showing` (any text that is not empty) and `seats` (number from 1 to 9). The answer is 201 with a `Location` header and a numeric `id`.
ANSWER: In the request, matchers describe what the consumer may send. In the response, they describe what the provider must supply.
WHY: The body contains example values that are used by the generated test and by the stub, and the matchers next to them give the permitted range. For the request, the stub thus accepts every matching booking and not just the example. A regular expression for the header allows any number.
EXAMPLE:
```yaml
name: booking_created
request:
  method: POST
  url: /bookings
  headers:
    Content-Type: application/json
  body:
    showing: "alien-20h"
    seats: 2
  matchers:
    body:
      - path: $.showing
        type: by_regex
        value: ".+"
      - path: $.seats
        type: by_regex
        value: "[1-9]"
response:
  status: 201
  headers:
    Location: /bookings/501
    Content-Type: application/json
  body:
    id: 501
  matchers:
    headers:
      - key: Location
        regex: "/bookings/[0-9]+"
    body:
      - path: $.id
        type: by_regex
        value: "[0-9]+"
```

## SCENARIO HARD
When updating to Spring Cloud 2026.0, the build of a service breaks: "'dependencies.dependency.version' for org.springframework.cloud:spring-cloud-starter-contract-verifier:jar is missing". What is the reason, and how do you proceed for this service and for the other 14?
ANSWER: Spring Cloud Contract is no longer part of the release train since 2026.0, so its BOM no longer prescribes a version. The project has been handed over to its original author, and continues as Stubborn.
- Immediately: state the last version from the Spring era (5.0.3) explicitly for libraries and plugin, in one place in the common parent. Run all contract tests, since the combination is no longer checked by the Spring team.
- Do not carry out the update of Spring Boot and the change of tool in the same step, as otherwise the cause of an error is unclear.
- Assess the successor: maintenance, frequency of releases, licence, transition guide, supported Spring Boot versions.
- Try the change with one pair of provider and consumer. Do old stubs work with the new runner? This decides whether both sides have to change at the same time.
- Alternatively assess Pact or a comparison of OpenAPI descriptions, with the effort for the existing contracts.
- Set a date. A library without updates is acceptable for a few months, but not permanently, even if it is only used in tests.
WHY: The message looks like a typing error in the POM, but is a decision about the direction of the tool. Whoever only adds the version has made the build green and postponed the question.
