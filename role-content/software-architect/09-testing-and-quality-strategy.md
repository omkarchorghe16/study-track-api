# Topic: Testing and Quality Strategy

# Lesson

## TEXT Big picture
Every change can break something that worked yesterday. A quality strategy decides how the team finds this out: by which checks, how early, and at what cost. Without one, teams test by hand before each release, which gets slower as the system grows, or they let customers find the errors. An architect cares about this because the structure of a system decides how easily it can be tested, and because the structure itself can be tested too.

## TEXT Level 1: Basics
Think of a restaurant kitchen. The cook tastes the sauce while cooking: quick, cheap and many times a day. Before the plate leaves, somebody looks at the whole dish. Now and then an inspector checks the whole kitchen. Nobody would only wait for the inspector.

Software needs the same mixture: many quick checks close to the code, fewer checks of parts working together, and very few of the whole system.

Our example is a platform for booking hotel rooms, with services for search, rooms, bookings and payment.

## TABLE Key terms
| Term | Meaning | On the booking platform |
| Unit test | Checks one small piece without outside parts | Price for three nights |
| Integration test | Checks our code with a real neighbour | Booking saved in PostgreSQL |
| Contract test | Checks that two services understand each other | Booking reads the answer of rooms |
| End-to-end test | Checks a whole journey through the system | Search, book, pay |
| Fitness function | An automatic check of an architecture goal | Rooms never uses booking code |
| Regression | Something that worked is broken again | Discount missing after a release |

## STEPS Level 2: Working knowledge
How to build a strategy:
1. List what would hurt most: double bookings, wrong prices, lost payments.
2. For each risk, choose the lowest level of test that can really find it.
3. Put quick checks before the merge and slow ones after it.
4. Test the borders between services with contracts instead of a shared environment.
5. Turn important rules of the architecture into automatic checks.
6. Watch production, because some errors appear only there.
7. Look at the errors that got through, and ask which check should have caught them.

## DIAGRAM Checks on the way to the guest
Developer -> Unit tests : seconds
Unit tests -> Integration tests : minutes
Unit tests -> Fitness functions : structure rules
Integration tests -> Contract tests : borders
Contract tests -> Release : safe to deploy
Fitness functions -> Release : rules kept
Release -> Production checks : small group first
Production checks -> Developer : findings

## TEXT Level 3: Advanced
A test has a price for its whole life. It must be run, understood and changed. A test that breaks at every harmless change of the code costs more than it brings. Good tests check behaviour that a user or caller would notice, not the inner steps.

Trust is the real product of a test suite. If one run in ten fails without a reason, people press "run again" and soon overlook real errors. A small reliable suite is worth more than a large one that nobody believes.

Tests show that errors are present, never that there are none. So the strategy also needs small releases, monitoring and a quick way back.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Which tests do we need, and how many of each? | Test strategy |
| Can we release one service without testing all together? | Contract testing |
| How do we stop the architecture from decaying? | Architecture fitness functions |

## TEXT Level 4: Architect
If something is hard to test, the design is usually the reason. A price rule that can be checked only with a running database and a payment provider is tied to too many things. Ask in each design review: how would we test this in under a second?

Quality is not the job of a separate department at the end. The team that writes the code also writes the tests. Test specialists then help with risks, methods and exploring by hand, where people are better than machines.

## TEXT A design decision
Before each release, 14 teams test together for two weeks in one shared environment. Option one: add a second environment. Option two: automate all the manual tests as end-to-end tests. Option three: contracts between services, strong tests inside each service, and only five end-to-end journeys.

The company chooses option three. A second environment doubles the cost and keeps the waiting. Hundreds of end-to-end tests would be slow and unreliable. The change takes about a year, one service after another. If there were only two teams, a shared environment would be good enough.

## LIST Common mistakes
- Most tests go through the user interface. Runs take hours and fail by chance. Move the checks down.
- Coverage as a goal. People write tests without checks. Look at risks and escaped errors instead.
- One shared test environment for all. It is always broken by somebody. Test borders with contracts.
- Architecture rules only in a document. Nobody notices when they are broken. Check them in the build.

## LIST Remember
- Choose tests by risk, not by habit.
- Use the lowest level that can find the error.
- Unreliable tests are worse than missing ones.
- Contracts replace the big shared test.
- Rules that matter are checked by machines.
- Hard to test means badly cut.

# Subtopic: Test strategy

# Lesson

## TEXT Big picture
A test strategy says which kinds of tests a system needs, how many of each, and when they run. Teams without one usually grow what comes easily: many clicks through the user interface or many tiny tests that check nothing important. The test pyramid gave a simple first answer: many small tests, fewer medium ones, very few large ones. A good strategy starts there and then adapts to where the risk of the system really is.

## TEXT Level 1: Basics
Think of building a car. Each screw and each cable is checked when it is made. Then the engine is tested on its own. Only a few complete cars are driven on the test track. If a car fails there, finding the bad screw takes days; at the factory gate it takes seconds.

So the rule is: find each error as early as possible, in the smallest part possible.

Our example is the booking service of a hotel platform.

## TABLE Key terms
| Term | Meaning | Small example |
| Test pyramid | Many small tests, few large ones | 900 unit, 120 integration, 5 end-to-end |
| Test double | A stand-in for a real part | A payment that always says yes |
| Stub | A double that gives fixed answers | Price is always 100 |
| Mock | A double that checks how it was called | Was the email sent once? |
| Fake | A simple working version | A repository kept in memory |
| Flaky test | Passes and fails without a change | Fails when the server is slow |
| Coverage | Share of code that tests run through | 82% of lines |

## CODE First example
A unit test for a price rule. The first line in the test arranges the situation, the second one acts, the third one checks the result. No database and no server are needed, so it runs in milliseconds.
```java
class StayPriceTest {
    @Test
    void seventhNightIsFree() {
        StayPrice price = new StayPrice(new BigDecimal("100"));

        BigDecimal total = price.forNights(7);

        assertEquals(new BigDecimal("600"), total);
    }
}
```

## STEPS Level 2: Working knowledge
How a team decides about a new function:
1. Write down what could go wrong, and how bad each case would be.
2. Rules and calculations: unit tests, including the borders such as 6, 7 and 8 nights.
3. Database, queue or file: integration tests with the real product in a container.
4. Calls to other services: contract tests.
5. One journey that earns the money: an end-to-end test.
6. Unclear parts: a person explores them by hand.
7. Quick tests run before the merge; slow ones after it, and at night.

Replace only what is slow, random or not yours: the clock, the network, the payment provider. Use the real objects for the rest.

## DIAGRAM Where each risk is checked
Booking function -> Price rules : calculate
Booking function -> Database access : save
Booking function -> Room service : asks for rooms
Booking function -> Guest journey : used in
Price rules -> Unit tests : checked by
Database access -> Integration tests : checked by
Room service -> Contract tests : checked by
Guest journey -> End-to-end tests : checked by

## TEXT Level 3: Advanced
The pyramid is not a law. If a service has few rules and mostly moves data, tests with the real database find more than unit tests with doubles. Some teams therefore put most of their tests in the middle. The question is always the same: which test gives the most trust per minute of waiting and hour of care?

Too many mocks make tests blind. They repeat how the code is written, so each change breaks them, while a wrong assumption about the neighbour stays hidden. An in-memory database in place of the real one has the same problem: locks, types and special queries behave differently.

Flaky tests usually have one of four causes: time, order, shared data or real networks. Give the test its own data, a clock that can be set, and wait for a condition instead of a fixed number of seconds.

Coverage shows what is not tested, but not what is tested well. A test without a check raises coverage too. Mutation testing answers the better question: the tool changes the code, for example turns a plus into a minus, and looks whether any test fails. It is slow, so it is used for the most important rules only.

Property-based tests check a statement for many random inputs, for example "a longer stay is never cheaper". They find border cases that nobody thought of.

## CODE Production example
Two bookings for the last room at the same moment, tested with the real database in a container. It is better than the first example for this risk, because no unit test can show how PostgreSQL locks rows. The latch lets both threads start together, and the test checks the result and not the inner steps.
```java
@SpringBootTest
@Testcontainers
class LastRoomTest {
    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:17");

    @Autowired BookingService bookings;
    @Autowired RoomFixture rooms;

    @Test
    void lastRoomIsSoldOnce() throws Exception {
        long hotelId = rooms.hotelWithFreeRooms(1);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Boolean> attempt = () -> {
            start.await();
            return bookings.tryBook(hotelId, LocalDate.of(2027, 5, 1));
        };

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<Boolean> first = pool.submit(attempt);
            Future<Boolean> second = pool.submit(attempt);
            start.countDown();

            assertTrue(first.get() ^ second.get(), "exactly one booking wins");
        }
        assertEquals(0, rooms.freeRooms(hotelId));
    }
}
```

## TABLE This or that
| Aspect | Unit test | Integration test | End-to-end test |
| Runs in | Milliseconds | Seconds | Minutes |
| Finds | Wrong rules | Wrong use of a neighbour | Broken journeys |
| When it fails | The place is clear | The area is clear | Search needed |
| Reliability | Very high | High | Lower |
| Choose when | Logic with many cases | Database, queue, framework | The few journeys that earn money |

## TEXT Level 4: Architect
The architecture decides the shape of the strategy. When the rules live in a core without framework and database, thousands of cases run in seconds. When they are spread over controllers and SQL, only large tests are left. Ports and adapters are therefore also a decision about testing.

Set a time limit for feedback, for example ten minutes until a developer knows whether a change is good. If the build gets slower, treat it like a performance problem: measure, run in parallel, move tests down, delete doubles.

Some risks do not belong in tests before the release. Behaviour with real data, real load and real devices shows itself only in production. Canary releases, feature flags and good alarms are part of the test strategy, not a sign of missing discipline.

Do not make one rule for all teams. A payment service needs more care than an internal report. Agree on goals, such as short feedback and few escaped errors, and let the teams choose the way.

## DIAGRAM Strategy for the platform
Risk list -> Payment team : highest risk
Risk list -> Search team : medium risk
Payment team -> Mutation tests : key rules
Payment team -> Shared pipeline : builds
Search team -> Shared pipeline : builds
Shared pipeline -> Canary release : 5% of guests
Canary release -> Escaped errors : measured
Escaped errors -> Risk list : corrects

## TEXT A design decision
The build takes 55 minutes, because 400 end-to-end tests run before each merge. About one run in five fails by chance. Option one: buy faster machines and repeat failed tests automatically. Option two: delete all end-to-end tests. Option three: keep 12 journeys, move the other checks to lower levels, and set up a rule for unreliable tests.

The team chooses option three. Repeating hides real errors that happen only sometimes. Deleting everything would leave the payment journey unchecked. Each old test is read: most of them check a price rule or a form and become unit tests. An unreliable test is taken out of the way within a day and repaired or removed within a week. If the interface were an old one without access to the parts below, the large tests would have to stay longer.

## LIST Common mistakes
- Doubles for everything. All tests are green and the service does not start. Test borders with the real product.
- Fixed waiting times in tests. They are slow and still fail. Wait for the condition.
- Shared test data. One test disturbs the next. Each test creates its own.
- Coverage of 90 percent as a duty. Tests without checks arise. Ask which errors got through.
- Checking the inner steps. Each clean-up breaks 50 tests. Check the result.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the test pyramid? | Levels, speed, why many small ones |
| Working | How would you test a new service? | Risks first, level for each risk, borders |
| Advanced | Why is high coverage not enough? | Runs through, not checked; mutation testing |
| Architect | The build takes an hour. What now? | Measure, move down, reliability, time limit |

## LIST Remember
- Start with the risks.
- Test each risk at the lowest level that can find it.
- Use the real database for database questions.
- Replace only what is slow, random or not yours.
- Repair or remove unreliable tests at once.
- Coverage shows gaps, not quality.
- Production is part of the strategy.

# Questions

## THEORY EASY
What does the test pyramid say, and when would you deviate from it?
ANSWER: It recommends many small, quick tests, fewer tests of parts working together, and very few tests of the whole system. Small tests are fast, reliable and show the place of the error. I deviate when the risk lies elsewhere: a service that mostly reads and writes data has few rules, so tests with the real database bring more than unit tests with doubles.
WHY: The pyramid is a picture of cost, not a quota. Teams that count tests per level instead of looking at risks miss its purpose.

## THEORY MEDIUM
What is the difference between a stub, a mock and a fake?
ANSWER: All three stand in for a real part.

- A stub gives prepared answers, for example always the price 100.
- A mock also checks how it was used, for example that `send` was called exactly once.
- A fake is a simple working version, for example a repository that keeps its data in a map.

I prefer stubs and fakes and use mocks only when the call itself is the result, such as sending an email.
WHY: Tests with many mocks repeat the inside of the code. They break at each clean-up and still do not notice when the real neighbour behaves differently.

## MULTIPLE_CHOICE EASY
A test fails about once in ten runs, although nobody changed the code. What is the best first reaction?
OPTIONS:
( ) Repeat failed tests automatically up to three times and go on
( ) Raise the waiting time in the test to 30 seconds
(*) Take it out of the blocking build at once and look for the cause within a fixed time
( ) Ignore it, because it passes most of the time
ANSWER: The build must stay believable, so the test should not block others, but the cause must be found soon, because it may be a real error in the product that happens only sometimes.
WHY: Repeating hides exactly such errors. Longer waiting makes the suite slower and often only makes the failure rarer. Without a fixed time, "taken out for now" means "deleted".

## THEORY MEDIUM
Why can a project with 90 percent test coverage still be badly tested?
ANSWER: Coverage only counts which lines were run, not whether a result was checked. A test without any assertion raises it too. It also says nothing about missing cases, for example a forgotten rule, about parallel access, or about wrong assumptions concerning other services. I use it to find areas without any tests, and judge quality by the errors that got through and, for important rules, by mutation testing.
WHY: As soon as coverage becomes a goal that people are judged by, it is reached with worthless tests. The figure then rises while trust falls.

## SCENARIO MEDIUM
You take over a service with 2,000 unit tests. All are green, but almost every release breaks the saving of bookings. What do you do?
ANSWER: I look at the last errors and ask at which level they could have been found. Probably the database is replaced by mocks everywhere, so queries, constraints and transactions are never really tested. I start with integration tests for saving and reading bookings, with the same database product and version in a container and the real migrations. Each past error gets a test that would have caught it. Unit tests that only repeat mocked calls are deleted when we touch them. Then I watch if the number of escaped errors falls.
WHY: More tests of the same kind would not help. The number of tests says nothing if they all look away from the same place.

## SCENARIO HARD
Management asks for full automation of all 1,500 manual test cases through the user interface, so that the test department can be saved. What do you recommend?
ANSWER: I agree with the goal of faster and cheaper releases, but not with this way. 1,500 tests through the interface would run for hours, fail by chance and need several people to look after them. I propose to sort the cases first: many check the same rule with other values and become unit tests, others belong to integration or contract tests, some are out of date. Only 10 to 20 important journeys stay at the top. The testers know best what goes wrong, so they take part in sorting and later explore new functions by hand. I would show the effect with one area in six weeks and then decide about the rest.
WHY: Turning manual cases into automatic ones one by one copies a way of working that was made for people. The knowledge of the testers is the most valuable part and is lost if they are let go first.

## THEORY HARD
What is mutation testing, and where would you use it?
ANSWER: A tool makes small changes to the code, such as turning `>=` into `>` or removing a call, and runs the tests for each change. If a test fails, the mutant is killed; if all stay green, it survived, and nobody checks this behaviour. The result shows how much the tests really notice. As it needs many runs, I use it for a small, important core, such as prices, fees and permissions, and only for changed code in the pipeline. In Java, PIT is a common tool.
WHY: Some survivors are equivalent: the change makes no difference in behaviour. So 100 percent is no sensible goal; each survivor is a question to look at.

## CODING MEDIUM
Write a Java class for a cancellation rule, "free of charge until 24 hours before arrival", so that it can be tested without waiting or changing the system time. Show the tests for the border.
ANSWER: The current time is an outside dependency, so the class receives a `Clock`. In the test a fixed clock is used. The interesting cases are exactly 24 hours before and one second later.
WHY: Code that calls `Instant.now()` directly can be tested only by chance. The same idea works for random numbers and generated ids: pass the source in.
EXAMPLE:
```java
class CancellationRule {
    private static final Duration FREE_UNTIL = Duration.ofHours(24);
    private final Clock clock;

    CancellationRule(Clock clock) {
        this.clock = clock;
    }

    boolean isFree(Instant arrival) {
        return !clock.instant().isAfter(arrival.minus(FREE_UNTIL));
    }
}

class CancellationRuleTest {
    private static final Instant ARRIVAL = Instant.parse("2027-05-02T15:00:00Z");

    private static CancellationRule at(String now) {
        return new CancellationRule(Clock.fixed(Instant.parse(now), ZoneOffset.UTC));
    }

    @Test
    void exactly24HoursBeforeIsFree() {
        assertTrue(at("2027-05-01T15:00:00Z").isFree(ARRIVAL));
    }

    @Test
    void oneSecondLaterCosts() {
        assertFalse(at("2027-05-01T15:00:01Z").isFree(ARRIVAL));
    }
}
```

# Subtopic: Contract testing

# Lesson

## TEXT Big picture
A contract test checks that two services understand each other, without running both at the same time. Before, teams had two choices. They tested all services together in one environment, which was slow and often broken, or each team tested against its own invented answers and hoped that they were right. A contract writes down what the caller really needs, and both sides check it on their own. So each service can be released alone, without fear for the others.

## TEXT Level 1: Basics
Think of a plug and a socket. The maker of the lamp and the electrician never meet. Both have the same drawing with sizes and distances. The lamp maker checks the plug against the drawing, and the electrician checks the socket. If both fit the drawing, they fit each other.

A contract is this drawing for two services.

Our example: the booking service asks the room service for the price of a room.

## TABLE Key terms
| Term | Meaning | Small example |
| Consumer | The service that calls | Booking service |
| Provider | The service that answers | Room service |
| Contract | Example requests and the answers needed | GET room 204 gives a price |
| Consumer-driven | The caller writes down what it needs | Only number and price |
| Provider state | The situation needed before the check | Room 204 exists |
| Broker | A place for contracts and results | Who works with whom? |
| Breaking change | A change that a consumer cannot stand | Field price is renamed |

## CODE First example
A contract as a readable document. The consumer names only the two fields that it uses. The provider may have 30 more. The matching rule says that the kind of value counts, not the exact number.
```yaml
consumer: booking-service
provider: room-service
interactions:
  - given: room 204 exists
    request:
      method: GET
      path: /rooms/204
    response:
      status: 200
      body:
        number: "204"        # any text
        pricePerNight: 120   # any whole number
```

## STEPS Level 2: Working knowledge
How consumer-driven contracts work from day to day:
1. The consumer writes a test for its own client class. A small local server plays the provider.
2. If the test passes, the tool writes the contract to a file.
3. The pipeline of the consumer publishes it to the broker, with the version of the consumer.
4. The pipeline of the provider fetches the contracts of all consumers.
5. It starts the real provider, creates each provider state, sends the requests and compares the answers.
6. The result goes back to the broker.
7. Before a release, each side asks the broker: does my version fit those that are in production now?

If the provider breaks a contract, its own build fails, minutes after the change and before anybody else notices.

## DIAGRAM The way of a contract
Booking service -> Local stand-in : test of the client
Local stand-in -> Contract : is written
Contract -> Broker : published with version
Broker -> Room service build : contracts to check
Room service build -> Broker : result
Broker -> Release gate : fits production?

## TEXT Level 3: Advanced
A contract checks form and meaning of the exchange, not the business logic of the provider. "Room 204 costs 120" does not belong there; "the price is a whole number" does. Contracts with exact values break at each change of the test data.

Ask only for what you use. If the consumer copies the whole answer into the contract, the provider can no longer remove any field, even one that nobody reads. The consumer must also tolerate unknown fields; otherwise each addition breaks it.

Provider states are the most work. Each state is a small piece of code that creates data. Use few and general ones, such as "a free room exists".

Messages need contracts too, and perhaps even more. The producer of an event does not see an error when a consumer cannot read it. Here the contract is checked against the message itself, without the broker for messages.

Removing a field needs three steps: add the new one, move all consumers over, and then remove the old one. The contracts show exactly who still reads it. That is their second great use.

## CODE Production example
The consumer test with Pact and JUnit 5. It is better than the handwritten document, because the contract arises from a test of the real client class. If the client reads another field, the contract changes with it. The exact values are only examples; the methods with "Type" check the kind of value.
```java
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "room-service", pactVersion = PactSpecVersion.V3)
class RoomClientContractTest {

    @Pact(provider = "room-service", consumer = "booking-service")
    RequestResponsePact roomExists(PactDslWithProvider builder) {
        return builder
                .given("room 204 exists")
                .uponReceiving("a request for one room")
                .path("/rooms/204").method("GET")
                .willRespondWith()
                .status(200)
                .headers(Map.of("Content-Type", "application/json"))
                .body(new PactDslJsonBody()
                        .stringType("number", "204")
                        .integerType("pricePerNight", 120))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "roomExists")
    void readsTheRoom(MockServer server) {
        RoomClient client = new RoomClient(server.getUrl()); // the real client

        Room room = client.findRoom("204");

        assertEquals("204", room.number());
        assertEquals(120, room.pricePerNight());
    }
}
```

## TABLE This or that
| Aspect | Consumer-driven contract | Check against OpenAPI | End-to-end test |
| Written by | The consumer | The provider | Both or a third team |
| Shows who uses what | Yes | No | No |
| Needs both running | No | No | Yes |
| Finds wrong logic | No | No | Partly |
| Choose when | Known teams, many releases | Public API, unknown callers | A few key journeys |

## TEXT Level 4: Architect
Contract tests are above all a way for teams to work independently. Their value grows with the number of services and with separate release dates. For two services of one team in one repository, a normal integration test is simpler.

They need agreement on both sides. If the provider ignores failed contracts, the work is lost. Start with one pair of teams that suffer from each other's changes, and show the first prevented failure.

They do not fit everywhere. An API with thousands of unknown customers cannot collect their contracts. There, a published description, a check for breaking changes in the build and a clear time of notice do the job. A foreign provider, such as a payment company, will not run your contracts either. Test your adapter against its test system on a schedule.

A growing number of contracts is also a measurement. If one service has 25 consumers, each with other wishes, it may do too much, or be cut in the wrong place.

## DIAGRAM Independent releases
Booking team -> Broker : contract
Travel app team -> Broker : contract
Room team -> Broker : checked results
Broker -> Question before release : fits production?
Question before release -> Production : yes
Question before release -> Talk between teams : no

## TEXT A design decision
Six teams share one test environment. It is ready for use on about half of all days. The release of any service waits for a common green run. Option one: a person who looks after the environment. Option two: an environment per team with all services. Option three: contracts between the services, and the shared environment only for exploring.

The company chooses option three and starts with rooms and bookings, where most errors occurred. A caretaker would cure the symptom. An environment per team would be six times the cost and still tell nothing about versions in production. After three months the common green run is no longer a condition for those services that have contracts. If the teams released together once a year anyway, the effort would not pay.

## LIST Common mistakes
- Exact values in the contract. It breaks with each new test record. Use rules for kind and format.
- Copying the complete answer. The provider can change nothing. Name only the fields that you read.
- Using contracts to test business rules of the provider. They become huge. That is the provider's own work.
- Checking only against the newest version. Production runs an older one. Ask for the versions that are really deployed.
- Contracts written without talking. The provider learns of a wish from a red build. Speak first.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a contract test? | Consumer, provider, both check alone |
| Working | How does a contract reach the provider? | Test, file, broker, check, result |
| Advanced | How do you remove a field safely? | Add, move, remove; contracts show readers |
| Architect | When not to use them? | Public API, one team, foreign provider |

## LIST Remember
- Both sides check the same drawing, never at the same time.
- The consumer asks only for what it uses.
- Check kinds of values, not exact values.
- Consumers must tolerate unknown fields.
- Before a release, ask about the versions in production.
- Events need contracts too.
- Contracts do not replace talking.

# Questions

## THEORY EASY
What does a contract test check, and what does it not check?
ANSWER: It checks that a consumer and a provider agree on the exchange: path, method, status, and the names and kinds of the fields that the consumer uses. Each side runs it alone. It does not check if the provider calculates correctly, if the network works, or if a whole journey succeeds.
WHY: People who expect more fill contracts with business rules. Then they break often, and nobody knows who is responsible for repairing them.

## THEORY MEDIUM
What does "consumer-driven" mean, and what is the advantage over a description that the provider writes?
ANSWER: The consumer writes down which requests it sends and which parts of the answer it needs. The provider checks these wishes in its own build. The advantage is knowledge about real use: the provider sees who reads which field, and may change everything else freely. A description by the provider, such as OpenAPI, says what is offered but not what is used.
WHY: Both can be combined: the description serves as documentation and for generating clients, the contracts serve as proof of use.

## MULTIPLE_CHOICE MEDIUM
The booking service reads only `number` and `pricePerNight` of a room. The answer has 30 fields. What belongs in its contract?
OPTIONS:
(*) The two fields, with a rule for the kind of value
( ) The two fields, with the exact values from the test database
( ) All 30 fields, so that every change is noticed
( ) Only the status 200, because fields are the business of the provider
ANSWER: The contract states what the consumer needs, and no more. A rule for the kind of value stays valid when test data changes.
WHY: Exact values make the check fail for no reason. All 30 fields would prevent the provider from ever removing one that nobody reads. The status alone would not notice a renamed price.

## THEORY HARD
Why should a service, before its release, be checked against the versions of its partners in production and not only against their newest versions?
ANSWER: The newest version of a partner may not have been released yet. If my service fits it but not the older one in production, my release breaks production. So the broker must know which version runs in which environment, and the question before each release is: does my version have a successful check with all versions that are there now? With Pact this is the job of `can-i-deploy`, together with recording each deployment.
WHY: Mobile apps make it clearer: old versions stay in use for months, so several consumer versions count as "in production" at once.

## SCENARIO MEDIUM
The room team wants to rename the field `price` to `pricePerNight`. Four services read it. How do you guide this without a common release?
ANSWER: In three steps. First, the room service delivers both fields; that breaks nobody, provided that consumers ignore unknown fields. Second, the four teams move over, each at its own time, and their contracts then name only the new field. Third, when no contract of a version in production mentions `price` any more, the room service removes it, and its own build proves that this is safe. I would agree on an end date and put the open teams on a list that everybody sees.
WHY: The pattern is called expand and contract. The last step is the one that is forgotten, and then both fields stay for years.

## SCENARIO MEDIUM
A team says: "We have OpenAPI and generate the client from it. We do not need contract tests." What do you answer?
ANSWER: They are partly right: the generated client fits the description, and a check for breaking changes in the build finds renamed or removed fields. Two gaps are left. First, does the running provider really behave like its description? That needs a check of real answers against it. Second, nobody knows which consumers use which fields, so each removal is a risk. If the provider has few changes or unknown callers, I would accept OpenAPI with these two checks. If several known teams release often, contracts are worth the effort.
WHY: The aim is safe independent releases, not a certain tool. A good answer names the remaining risk instead of defending a method.

## SCENARIO HARD
An event "BookingCancelled" is read by five services. After a change by the producer, the invoice service has silently ignored cancellations for two weeks. How do you prevent this in future?
ANSWER: The producer got no error, because sending worked. I would do three things. Contracts for events: each consumer states which fields it needs, and the producer checks in its build the message that it really creates. A schema with rules for compatibility, checked before publishing, so that a removed or renamed field is refused. And a consumer that does not ignore messages it cannot read, but puts them aside in a separate queue with an alarm. In addition a business check: the number of cancellations and of credit notes per day should match.
WHY: The two weeks are the real problem. Tests make the mistake rarer, but only the alarm and the comparison make it short.

## CODE_OUTPUT MEDIUM
A tolerant reader takes only what it needs. What does this program print?
```java
import java.util.Map;

public class Reader {
    record Room(String number, int price) {}

    static Room read(Map<String, Object> json) {
        Object price = json.getOrDefault("pricePerNight", json.get("price"));
        return new Room((String) json.get("number"), (Integer) price);
    }

    public static void main(String[] args) {
        System.out.println(read(Map.of("number", "204", "price", 120)));
        System.out.println(read(Map.of("number", "204", "price", 120,
                "pricePerNight", 130, "view", "sea")));
    }
}
```
ANSWER: It prints `Room[number=204, price=120]` and then `Room[number=204, price=130]`. The first message has only the old field, so its value is used. In the second one the new field wins, and the unknown field `view` is ignored.
WHY: Such a reader survives the time in which both fields exist and does not care about additions. After the change, the old branch must be removed.

# Subtopic: Architecture fitness functions

# Lesson

## TEXT Big picture
A fitness function is an automatic check that tells whether a system still has a wanted property, such as clear module borders, a maximum answer time or a limit for costs. Architecture used to be written down once and then decayed quietly: each small exception looked harmless, and after two years the diagram and the code had little in common. Reviews by people found this late and not always. With fitness functions, the build says no on the same day. The book Building Evolutionary Architectures by Neal Ford, Rebecca Parsons and Patrick Kua made the name known.

## TEXT Level 1: Basics
Think of a smoke alarm. The fire rules hang on the wall, but nobody reads them at night. The alarm watches one thing all the time and is loud when it counts.

A fitness function is a smoke alarm for one rule of the architecture. It does not replace thinking about the rules. It makes sure that a rule that was decided is noticed when it is broken.

Our example is the booking platform, whose main program consists of the modules search, booking and payment.

## TABLE Key terms
| Term | Meaning | Small example |
| Fitness function | An objective check of one property | Payment does not use booking |
| Atomic or holistic | One property, or several together | Imports; speed with encryption |
| Triggered or continuous | At each build, or all the time | Unit test; monitoring |
| Architecture drift | Code moves away from the design slowly | A quick call around the module |
| Frozen violations | Old breaks are known, new ones forbidden | 214 today, never more |
| Budget | A limit that must not be exceeded | Page under 300 KB |

## CODE First example
The smallest useful fitness function, a command in the build. It searches for imports of the booking module within the payment module. If grep finds one, the build stops. That is enough to begin.
```bash
if grep -rn "import com.hotel.booking" src/main/java/com/hotel/payment; then
  echo "Payment must not use booking. See decision record 12."
  exit 1
fi
```

## STEPS Level 2: Working knowledge
From a decision to a check:
1. Take a rule that really matters, best from a decision record.
2. Ask how you would notice that it is broken. If nobody can say, the rule is too vague.
3. Turn it into a yes or no, or into a number with a limit.
4. Choose the place: code structure in the unit tests, speed in the pipeline, availability in production.
5. Let it run for some weeks without blocking, and look at what it finds.
6. Then let it stop the build, with a message that explains the reason and the way out.
7. Check once a year if the rule is still wanted.

## DIAGRAM From decision to alarm
Decision record -> Rule : what must stay true
Rule -> Fitness function : as yes or no
Fitness function -> Build : before each merge
Fitness function -> Monitoring : in production
Build -> Team : message with reason
Monitoring -> Team : alarm
Team -> Decision record : keep or change

## TEXT Level 3: Advanced
Not only the structure can be checked. Common examples are: no cycles between modules, no library with a forbidden licence, no known serious security gap, p95 under 400 ms in a standard load test, start page under a size limit, no table without an owner, cost per booking under a limit.

Old systems break a new rule in hundreds of places. Repairing all of them first would stop the project. Freeze the state instead: the known violations are stored in a file, new ones fail the build, and repaired ones are removed from the list. So the number can only fall.

Checks can be cheated, mostly without bad intent. If payment may not import booking, somebody reads its table in the database directly. The rule was about independence, but only imports were checked. Look at the ways around a rule too: shared tables, copied code, calls by name.

Speed checks in a pipeline vary with the machine. Compare with the last good state on the same machine, repeat, and block only at clear differences.

A check that raises false alarms will be switched off. Better five that everybody trusts than fifty that nobody reads.

## CODE Production example
The same rule and three more with ArchUnit, as normal unit tests. It is better than the search with grep: it reads the compiled classes, so it also notices full class names without an import, and it knows cycles. The rule about the clock is frozen, because old code still breaks it. The text after "because" appears in the error message.
```java
@AnalyzeClasses(packages = "com.hotel",
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule paymentIsIndependent = noClasses()
            .that().resideInAPackage("..payment..")
            .should().dependOnClassesThat().resideInAPackage("..booking..")
            .because("payment is to become a service of its own (record 12)");

    @ArchTest
    static final ArchRule noCycles = slices()
            .matching("com.hotel.(*)..")
            .should().beFreeOfCycles();

    @ArchTest
    static final ArchRule rulesKnowNoFramework = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("org.springframework..", "jakarta.persistence..")
            .because("price rules must run without a server (record 7)");

    @ArchTest
    static final ArchRule timeIsPassedIn = FreezingArchRule.freeze(noClasses()
            .should().callMethod(LocalDate.class, "now")
            .because("tests need a clock they can set (record 21)"));
}
```

## TABLE This or that
| Aspect | Fitness function | Review by people | Architecture document |
| Speed | Minutes | Days | Never says anything |
| Judges meaning | No | Yes | No |
| Tireless | Yes | No | Yes, but silent |
| Cost | Once, plus care | Each time | Once, then outdated |
| Choose when | The rule is clear | Judgement is needed | Reasons must be explained |

## TEXT Level 4: Architect
Fitness functions change how an architect leads. Instead of approving each change, you agree on a few properties and let the teams move freely inside them. That scales to 30 teams; personal approval does not.

Choose few and choose what is expensive to repair later: module borders, data ownership, security, basic speed. Names of classes and formats belong to the normal style tools and are not architecture.

Each rule needs an owner, a reason and a way out. If a team needs an exception, it should be possible, visible and limited in time. A rule without a way out is avoided secretly.

Checks protect only what somebody thought of. They do not tell you that the borders themselves are wrong. If the same rule is broken again and again by good people, the rule is perhaps the mistake.

## DIAGRAM Rules for many teams
Architecture group -> Shared rule library : few common rules
Teams -> Shared rule library : propose changes
Shared rule library -> Team pipelines : as a dependency
Team pipelines -> Overview : results and exceptions
Overview -> Architecture group : where it hurts

## TEXT A design decision
The main program is to be divided into modules, and later payment is to become a service. A first look finds 214 calls across the planned borders. Option one: repair everything first, then switch on the rule. Option two: write the rule in the guide and trust reviews. Option three: freeze the 214, forbid new ones, and repair ten per week.

The team chooses option three. Option one would stop new functions for months. Option two has already failed: 60 of the calls are younger than the guide. The number is shown on the team's wall. After half a year, the payment module is clean and can be separated. With only ten violations, the team would have repaired them at once and gone without freezing.

## LIST Common mistakes
- Too many rules at once. People fight against the tool. Begin with one that hurts.
- A message without a reason. "Rule 17 violated" helps nobody. Name the reason and the solution.
- Checking only imports. The database becomes the back door. Check the access to tables as well.
- Rules that nobody questions. They protect a decision that is long out of date. Look at them each year.
- Freezing and forgetting. The list stays the same for years. Agree on a pace.
- Never seeing the rule fail. Version 3.5.3 of the Maven Surefire plugin ran no ArchUnit rules and still reported success. Break each new rule once on purpose.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a fitness function? | Automatic check of one property, example |
| Working | How do you protect module borders? | ArchUnit or similar, in the build, reason |
| Advanced | A rule is broken 200 times. How to start? | Freeze, no new ones, reduce |
| Architect | How do you lead 30 teams with it? | Few rules, owner, exceptions, freedom |

## LIST Remember
- A rule that nobody checks is a wish.
- Turn it into a yes or no, or into a number.
- Start with one rule that hurts.
- Freeze old violations and forbid new ones.
- The message must name the reason and the way out.
- Watch for ways around the rule.
- If good people keep breaking it, question the rule.

# Questions

## THEORY EASY
What is an architecture fitness function? Give three examples.
ANSWER: It is an automatic, objective check of whether a system still has a wanted property.

- Structure: the payment module does not use the booking module.
- Speed: p95 of the search stays under 400 ms in a standard load test.
- Security: no library with a known critical gap is delivered.

It runs in the build or all the time in production, and gives a clear yes or no.
WHY: The difference from a normal test is the subject: a normal test checks what the system does, a fitness function checks how it is built or how well it does it.

## THEORY MEDIUM
What is architecture drift, and why do code reviews alone not stop it?
ANSWER: Drift means that the code moves away from the intended structure in many small steps. A review sees one change at a time, and each single exception has a good reason, such as a deadline. The reviewer also may not know the rule or be in a hurry. The sum becomes visible only when a module can no longer be separated. An automatic check is the same every day and sees the whole.
WHY: Reviews remain important for questions of meaning: is this name right, is the border in the right place? Machines should do the counting, people the judging.

## MULTIPLE_CHOICE EASY
Which rule can be turned into a fitness function as it stands?
OPTIONS:
( ) "Modules should be loosely coupled"
( ) "The system must be easy to maintain"
( ) "Developers use sensible names"
(*) "No class in payment may depend on a class in booking"
ANSWER: It gives a clear yes or no and can be checked by a tool in the build.
WHY: The others are goals that first have to be translated. "Loosely coupled" could become "no cycles between modules" or exactly the rule about payment and booking.

## THEORY MEDIUM
What is the difference between a triggered and a continuous fitness function? When do you use which?
ANSWER: A triggered one runs at an event, usually a build: module borders, licences, size of a page. A continuous one watches the running system: answer times of real users, availability, costs per booking. I use the first for everything that can be judged from the code, because it prevents the error. I use the second for properties that arise only from real load, data and networks.
WHY: Some goals need both: a load test in the pipeline as an early warning, and the measurement in production as the truth.

## SCENARIO MEDIUM
You introduce a check for module borders in an eight-year-old system. The first run shows 1,340 violations. The team wants to give up. What do you do?
ANSWER: I do not ask for a repair of all of them. The current state is frozen: known violations are stored, only new ones stop the build. That costs the team nothing today, and things no longer get worse. Then I look for patterns; often a few classes cause most of the violations, for example a shared customer class. We start with the border that matters most for the next plans and agree on a small, regular amount. The number is shown openly, and it can only fall.
WHY: The big number is a success of the check, not a failure of the team. A rule that begins with a red build for months teaches people to ignore red builds.

## SCENARIO HARD
Your rule says that the modules booking and payment may not call each other. The check has been green for a year. When you try to separate payment into its own service, it fails, because both use the same tables. What went wrong, and what do you change?
ANSWER: The check measured imports, but the goal was independence. The teams, under pressure, took the way that was not checked: the database. I would make the goal complete: each table has exactly one owner module, and each module gets its own schema and database user without rights on the others. Then the database itself enforces the rule. For the existing accesses I would make a list, replace them by calls or events, and freeze the rest until then. I would also look for further back doors, such as shared caches and files.
WHY: Every measurement is only a stand-in for the goal. So with each fitness function, ask how somebody in a hurry would get around it.

## THEORY HARD
How do you check a performance goal in the pipeline without constant false alarms?
ANSWER: Machines in a pipeline vary, so an absolute limit on one run is unreliable. I compare the new version with the last released one on the same machine and in the same run, repeat the measurement several times, and compare the median or a percentile. The build stops only at a clear difference, for example 20 percent slower, and warns at smaller ones. The test covers a few important paths and has a fixed amount of data. In addition I count things that do not vary: number of database queries per request, size of the page, allocated memory.
WHY: The counted values are the most useful trick. "This page suddenly makes 41 queries instead of 3" is the same on each machine and finds the most common cause directly.

## CODING MEDIUM
Write a Java method that finds a cycle in the dependencies between modules, given as a map from module to the modules that it uses. Return the cycle, or an empty list.
ANSWER: A depth-first search keeps the current path. If it meets a module that is already on the path, the part from there on is the cycle. Modules that were completely searched are remembered, so each one is visited only once.
WHY: Returning the path instead of only true or false is what makes the check useful: the message shows which dependency can be cut. The effort grows only with the number of modules and dependencies.
EXAMPLE:
```java
static List<String> findCycle(Map<String, List<String>> uses) {
    Set<String> done = new HashSet<>();
    for (String module : uses.keySet()) {
        List<String> cycle = search(module, uses, new ArrayList<>(), done);
        if (!cycle.isEmpty()) {
            return cycle;
        }
    }
    return List.of();
}

private static List<String> search(String module, Map<String, List<String>> uses,
                                   List<String> path, Set<String> done) {
    int seenAt = path.indexOf(module);
    if (seenAt >= 0) {
        List<String> cycle = new ArrayList<>(path.subList(seenAt, path.size()));
        cycle.add(module);
        return cycle;
    }
    if (done.contains(module)) {
        return List.of();
    }
    path.add(module);
    for (String next : uses.getOrDefault(module, List.of())) {
        List<String> cycle = search(next, uses, path, done);
        if (!cycle.isEmpty()) {
            return cycle;
        }
    }
    path.removeLast();
    done.add(module);
    return List.of();
}
```
