# Topic: REST API and Web Fundamentals

# Subtopic: Content negotiation and media types

# Lesson

## TEXT Big picture
The same booking can be sent as JSON to the app, as a PDF to the customer and as CSV to accounting. HTTP has a mechanism for this: the client says what it understands, the server chooses what fits, and the answer states what it is. This works for format, language and compression. Most developers only notice it when it goes wrong: a 406 or 415 that nobody expected, an umlaut that is displayed incorrectly, or a browser that suddenly gets XML. This lesson shows how the choice is made, what the headers mean, how a file is delivered safely, and when a separate address is simpler than negotiation.

## TEXT Level 1: Basics
Think of ordering in a foreign country. You say: "I speak English best, and a little French." The waiter looks at which menus there are and brings the English one. If there is only a Japanese one, they tell you so honestly.

On the cover of the menu it says in which language it is written. Without this note you would have to guess. This is Content-Type: it says what is really inside.

## TABLE Key terms
| Term | Meaning | Example |
| Media type | Name of a format | application/json |
| Accept | What the client wants | text/csv |
| Content-Type | What is really in the body | application/pdf |
| Quality value | Preference from 0 to 1 | q=0.8 |
| 406 | Cannot supply what is wanted | Only JSON available |
| 415 | Cannot read what was sent | XML instead of JSON |
| Suffix | Basic format | problem+json |

## CODE First example
Two clients, one address. The answer names its type, and Vary tells caches that it depends on Accept.
```http
GET /bookings/501 HTTP/1.1
Accept: application/json

HTTP/1.1 200 OK
Content-Type: application/json
Vary: Accept

{"id": 501, "seats": 2}

GET /bookings/501 HTTP/1.1
Accept: application/pdf, application/json;q=0.5

HTTP/1.1 200 OK
Content-Type: application/pdf
Content-Disposition: attachment; filename="booking-501.pdf"
Vary: Accept
```

## STEPS Level 2: Working knowledge
How the server chooses:
1. Read Accept and sort by preference. Without a q value, it is 1.
2. For the same type, the more precise entry counts: text/csv before text/* before */*.
3. Compare with the formats on offer. The best match wins.
4. Nothing fits: 406. No Accept at all: the default.

With the request body:
5. Content-Type must be right. JSON without this header often leads to 415.
6. Accept and Content-Type are independent: sending JSON and wanting a PDF is possible.

In Spring:
7. produces and consumes in the mapping limit what a method can do.
8. The conversion is done by an HttpMessageConverter: JSON through Jackson, others as required.
9. ProblemDetail is sent as application/problem+json.

Files:
10. Content-Disposition: attachment opens the download dialog, inline shows it.
11. X-Content-Type-Options: nosniff prevents the browser from guessing the type itself.

## DIAGRAM Choosing a format
Request -> Accept header : what is wanted
Accept header -> Compare : by preference
Formats on offer -> Compare : what is possible
Compare -> Answer 200 : best match
Compare -> Answer 406 : nothing fits
Answer 200 -> Content-Type : states the choice

## TEXT Level 3: Advanced
Encoding: JSON is always UTF-8, so a charset is unnecessary there. With text/plain and text/csv, it is important: text/csv; charset=utf-8. Excel nevertheless often guesses incorrectly unless the file begins with a byte order mark.

Compression is negotiated in the same way: Accept-Encoding from the client, Content-Encoding in the answer. gzip is understood everywhere, br and zstd are usually better. Compress only text and only from about 1 KB. Pictures and PDFs are already compressed.

Language: Accept-Language is a good first guess, but people must be able to change it. So a saved setting or the address has priority.

Types of your own, such as application/vnd.cinema.booking+json, can carry a version. The suffix +json tells tools that they can read it as JSON. The price is that every client has to set the header, and trying it out in the browser becomes more difficult.

Files from users are dangerous. If somebody uploads HTML as a picture and you deliver it under your own host, it runs there with the rights of the user. So determine the type yourself from the content, send nosniff and attachment, and preferably use a separate host.

Large answers: with application/x-ndjson, each line is an object. The client can begin processing before everything has arrived. For updates to the browser there is text/event-stream.

Uploads with details: multipart/form-data has several parts, each with a Content-Type of its own.

## CODE Production example
The choice according to the rules: the most precise entry determines the preference, and q=0 means "under no circumstances". Spring does this for you.
```java
import java.util.*;

record MediaRange(String type, String subtype, double quality) {
    static MediaRange parse(String text) {
        String[] parts = text.split(";");
        String[] names = parts[0].strip().toLowerCase(Locale.ROOT).split("/");
        if (names.length != 2) throw new IllegalArgumentException("not a media type: " + text);
        double quality = 1;
        for (int i = 1; i < parts.length; i++) {
            String parameter = parts[i].strip();
            if (parameter.startsWith("q=")) quality = Double.parseDouble(parameter.substring(2));
        }
        return new MediaRange(names[0], names[1], quality);
    }

    /** -1: does not match, otherwise 0 for any type, 1 for text/any, 2 for an exact match. */
    int precision(String offered) {
        String[] names = offered.split("/");
        if (type.equals("*")) return 0;
        if (!type.equals(names[0])) return -1;
        if (subtype.equals("*")) return 1;
        return subtype.equals(names[1]) ? 2 : -1;
    }
}

class Negotiation {
    /** Offers in the order the server prefers. Empty: answer 406. */
    static Optional<String> choose(String accept, List<String> offers) {
        if (accept == null || accept.isBlank()) return Optional.of(offers.getFirst());
        List<MediaRange> wanted = Arrays.stream(accept.split(",")).map(MediaRange::parse).toList();
        String best = null;
        double bestQuality = 0;
        for (String offer : offers) {
            double quality = wanted.stream()
                    .filter(range -> range.precision(offer) >= 0)
                    .max(Comparator.comparingInt(range -> range.precision(offer)))
                    .map(MediaRange::quality).orElse(0.0);
            if (quality > bestQuality) {
                best = offer;
                bestQuality = quality;
            }
        }
        return Optional.ofNullable(best);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Ordinary interface | Only JSON | Simple, everybody can do it |
| Same thing as PDF or CSV | Accept, or an address of its own | Link in an email needs an address |
| Large export | ndjson or a file via 202 | Not all in memory |
| Internal, very many calls | Protobuf | Small and fast |
| Live updates to the browser | text/event-stream | Simple, reconnects itself |

## TEXT Level 4: Architect
Offer only what is needed. Every further format must be tested, documented and secured. XML that is active by accident has led to security gaps more than once, since XML parsers can load external files if they are configured badly.

Negotiation is elegant, but cannot be put into a link. If a person is to click on something, a separate address is better: /bookings/501/ticket.pdf or /exports.

Before moving to a binary format for reasons of speed, measure. JSON with compression is good enough in most cases, and can be read when searching for errors. The database is almost always the slower part.

## TEXT A design decision
Accounting wants the monthly bookings as CSV. Option one: GET /bookings with Accept: text/csv. Option two: POST /exports with the format, then download it. Option three: accounting converts the JSON itself.

There are 300,000 rows, and people want to click in the browser. A direct answer would take a minute and break off at the gateway. The team chooses option two: the export is created in the background, and the link remains valid for a day.

## LIST Common mistakes
- Content-Type missing. 415 or wrong guess. Always send it.
- Confusing Accept and Content-Type. Wrong format. Wanted and actual.
- No Vary. Cache delivers the wrong format. Vary: Accept.
- Trusting the type of an upload. Script runs. Check, nosniff.
- CSV without a charset. Broken umlauts. State utf-8.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Accept or Content-Type? | Wanted, actual |
| Working | 406 or 415? | Answer, request |
| Advanced | How is the choice made? | q value, precision |
| Architect | Header or own address? | Links, caches, effort |

## LIST Remember
- Accept wishes, Content-Type states.
- 406 for the answer, 415 for the request.
- Vary belongs to it.
- Do not believe uploads.
- Few formats, well tested.

# Subtopic: Hypermedia (HATEOAS)

# Lesson

## TEXT Big picture
On a website nobody types in addresses. You follow links and press buttons, and if a button is missing, the action is not possible at the moment. The website can change its addresses at any time without anybody having to learn anything new. Hypermedia transfers this idea to interfaces: the answer contains not only data but also what can be done next, and where. This is the highest level of REST, and it is rarely implemented completely. Nevertheless, the basic idea is useful, and parts of it can be found in many good interfaces. This lesson shows what links look like in answers, what they really bring, and which small part is worthwhile almost always.

## TEXT Level 1: Basics
Think of two ways of finding your way in a town. With the first, you learned the whole map by heart. If a street is closed, you are stuck. With the second, there are signs at every crossing. You only need to know what you are looking for, and if a road is closed, there is simply no sign.

An answer with links is a crossing with signs. The client must know the words on them, such as "cancel" or "next page", but not the route.

## TABLE Key terms
| Term | Meaning | Example |
| Link | Address with a meaning | href |
| Relation (rel) | What the link means | self, next, cancel |
| HAL | Simple format for links | _links |
| Affordance | What is possible at present | Cancel is offered |
| Entry point | The only fixed address | /api |
| Maturity level 3 | REST with links | Richardson |

## CODE First example
The same booking before and after payment. The links show what is possible, so the client does not need to know the rules.
```json
[
  {
    "id": 501, "status": "RESERVED",
    "_links": {
      "self":    { "href": "/bookings/501" },
      "payment": { "href": "/bookings/501/payment" },
      "cancel":  { "href": "/bookings/501/cancellation" }
    }
  },
  {
    "id": 501, "status": "USED",
    "_links": {
      "self":    { "href": "/bookings/501" },
      "receipt": { "href": "/bookings/501/receipt" }
    }
  }
]
```

## STEPS Level 2: Working knowledge
Building links in:
1. Determine the relations: known names such as self, next, prev from the IANA list, and your own, documented ones for the business.
2. Set self on every thing.
3. With lists, set next and prev. This alone is worthwhile almost always.
4. Only offer actions that are possible in the present state and permitted for this person.
5. Create addresses in one place and not by joining text.

In Spring HATEOAS:
6. EntityModel wraps the data, CollectionModel a list.
7. linkTo(methodOn(BookingController.class).get(id)).withSelfRel() creates the address from the mapping.
8. A RepresentationModelAssembler collects this per type.

In the client:
9. Look for the relation, not the address: links.cancel exists, so show the button.
10. Never take an address apart or put it together.
11. Ignore unknown relations.

## DIAGRAM Following links
Client -> Entry point : only fixed address
Entry point -> Bookings : rel bookings
Bookings -> One booking : rel item
One booking -> Payment : rel payment
One booking -> Cancellation : rel cancel
Bookings -> Next page : rel next

## TEXT Level 3: Advanced
What links really decouple: addresses and rules about the state. What they do not decouple: the meaning. A client must know what "payment" is and which data it needs. A program does not find its way by itself like a person. This is the main reason why the full idea has not become established for interfaces between programs.

HAL only knows links, not the method or the required fields. HAL-FORMS, Siren and similar formats add this, almost like a form in HTML. They are powerful but little known.

The actions depend on the person. So an answer with links can no longer be stored for everybody. If this is important, separate the data, which can be shared, from the possible actions.

A missing link is not a protection. The server must check again whether the action is permitted, as anybody can call the address.

Absolute or relative? Behind a proxy, a service often creates links with its internal name. Set the forwarded headers correctly, or send relative paths, which every client has to resolve against the address of the answer.

An alternative without links: a list of possible actions, such as "actions": ["cancel"]. The client knows the addresses from OpenAPI. This brings most of the benefit, namely that the rules remain on the server, with less effort.

Size: ten links per entry in a list of 100 can take up more space than the data. In lists, self is enough.

## CODE Production example
Links depending on state and rights, without a framework. The rules exist only here, and every front end follows them automatically.
```java
import java.util.*;

enum State { RESERVED, PAID, USED, CANCELLED }

record Link(String href, String method) {}

record BookingResource(long id, State state, Map<String, Link> links) {
    static BookingResource of(long id, State state, Set<String> permissions) {
        String self = "/bookings/" + id;
        Map<String, Link> links = new LinkedHashMap<>();
        links.put("self", new Link(self, "GET"));
        if (state == State.RESERVED) links.put("payment", new Link(self + "/payment", "POST"));
        if (state == State.RESERVED || state == State.PAID) links.put("cancel", new Link(self + "/cancellation", "POST"));
        if (state == State.PAID && permissions.contains("check-in")) links.put("check-in", new Link(self + "/check-in", "POST"));
        if (state == State.PAID || state == State.USED) links.put("receipt", new Link(self + "/receipt", "GET"));
        return new BookingResource(id, state, Collections.unmodifiableMap(links));
    }
}

/** The client knows relations, not addresses or rules. */
class BookingScreen {
    private static final Map<String, String> LABELS = Map.of(
            "payment", "Pay now", "cancel", "Cancel", "check-in", "Check in", "receipt", "Show receipt");

    static List<String> buttons(BookingResource booking) {
        return booking.links().keySet().stream()
                .filter(LABELS::containsKey)               // unknown relations are ignored
                .map(LABELS::get).toList();
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Long lists | Link to the next page | Client needs no logic |
| Actions depend on the state | Links or a list of actions | Rules in one place |
| One front end, same team | Usually without links | Little benefit |
| Many foreign clients, long lifetime | Links with documented relations | Addresses can change |
| Between internal services | OpenAPI and generated clients | Checked at build time |

## TEXT Level 4: Architect
Ask which change you want to make possible. If addresses hardly ever change, links bring little. If rules about states change often and there are several front ends, they save a great deal of coordination.

Full hypermedia only works if clients really follow it. As soon as one joins addresses together by itself, the freedom is gone. With foreign clients, you cannot enforce this, only encourage it, for example through identifiers that cannot be guessed.

A pragmatic middle course for most systems: level 2 with OpenAPI, links for paging, and possible actions in the answer. If somebody demands "real REST", talk about the aim rather than the word.

## TEXT A design decision
Website, app and cash desk each decide by themselves whether a booking can be cancelled. After a new rule (no cancellation in the last two hours), the app still displays the button. Option one: change the rule in all three. Option two: links with HAL. Option three: a field actions in the answer.

Option one would be necessary again with each change. The team chooses option three: small, easy to understand, and the clients are generated from OpenAPI anyway. The server continues to check with every call.

## LIST Common mistakes
- Links, but nobody uses them. Effort without benefit. Check the aim first.
- Missing link as protection. Address can be called. Check on the server.
- Internal host names in links. Do not work outside. Forwarded headers.
- Client joins addresses together. Freedom lost. Follow the relation.
- All links in every list entry. Large answers. Only self.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does HATEOAS mean? | Links to the next steps |
| Working | What does it look like in Spring? | EntityModel, linkTo |
| Advanced | What do links not decouple? | Meaning, required data |
| Architect | Would you use it? | Aim, clients, middle course |

## LIST Remember
- Relations are the contract, addresses are not.
- Links show what is possible.
- They do not replace checking rights.
- The next page as a link is almost always worthwhile.
- Use what brings a benefit.

# Questions

## MULTIPLE_CHOICE MEDIUM
An answer contains `"_links": {"next": {"href": "/bookings?after=x7Kq"}}`. What should a client do to get the following page?
OPTIONS:
( ) Read `x7Kq`, and put together an address of its own with it
( ) Increase the page number by one
(*) Call the address in `href` unchanged, and stop when there is no `next`
( ) Look up the address in the documentation
ANSWER: The relation `next` is agreed, the address is not. The server can change the parameter at any time.
WHY: Because the client never takes the address apart, the server can move from page numbers to a cursor without anybody noticing. If the address is relative, it must be resolved against that of the answer, in Java with `URI.resolve`.

## CODE_OUTPUT MEDIUM
What is printed? The base is the address from which the answer came.
```java
import java.net.URI;

public class Main {
    public static void main(String[] args) {
        URI base = URI.create("https://api.cinema.example/v1/bookings/501");
        for (String href : new String[] {"/v1/films/7", "payment", "./501/payment", "https://pay.example/x"}) {
            System.out.println(base.resolve(href));
        }
    }
}
```
ANSWER: `https://api.cinema.example/v1/films/7`, `https://api.cinema.example/v1/bookings/payment`, `https://api.cinema.example/v1/bookings/501/payment`, `https://pay.example/x`. With `payment`, the last part `501` is replaced, since the base has no slash at the end.
WHY: Relative links without a leading slash are therefore a frequent source of errors. Use paths with a leading slash or complete addresses. Before following a link to a foreign host, a client must not send its own token along.

## THEORY HARD
A colleague suggests removing the check in `POST /bookings/501/cancellation`, "since the link is only delivered when cancelling is permitted". Name two reasons why this is wrong.
ANSWER: First, a link is a hint and not a protection: anybody can call the address directly, with a guessed number or from an earlier answer. Second, the state may have changed between reading and calling, for example because the ticket was used in the meantime or the period has expired. The server must therefore check rights and state again in the same transaction that makes the change.
WHY: The same applies to deactivated buttons in the front end. Both should use the same rule on the server: once to determine the links and once to decide. Otherwise, the two drift apart. If the state no longer fits, 409 is the right answer.

# Subtopic: API testing and contract validation

# Lesson

## TEXT Big picture
An interface can break in two ways. It does something wrong, or it does something different from what others expect. The first is found by ordinary tests. The second is treacherous: all your tests are green, and yet the app of the partner no longer works after the release because a field has a new name. This lesson shows which tests an interface needs, how to check errors and rights and not only the good case, how a contract is compared with reality automatically, and how to manage without a large, slow test environment in which everything runs together.

## TEXT Level 1: Basics
Think of plugs and sockets. The manufacturer of a lamp does not test it in every flat. There is a standard for the plug, and both sides check against it: the lamp and the socket. If both fulfil it, they fit together, although they have never seen each other.

In the same way, two programs check against a common contract instead of always having to be started together.

## TABLE Key terms
| Term | Meaning | Example |
| Unit test | One class, no network | Business rules |
| Slice test | Web layer without a database | MockMvc |
| Integration test | Service with a real database | Testcontainers |
| Contract test | Both sides against a contract | Pact |
| Schema check | Answer against OpenAPI | Validator |
| Smoke test | Does it run at all? | After deploying |

## CODE First example
A web layer test in Spring checks status, headers and content, both in the good case and with errors. The second test needs the setting spring.mvc.problemdetails.enabled=true.
```java
@WebMvcTest(BookingController.class)
class BookingControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean BookingService service;

    @Test
    void createsBooking() throws Exception {
        when(service.book(12, 2)).thenReturn(new Booking(501, 12, 2));

        mvc.perform(post("/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"showing\": 12, \"seats\": 2}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/bookings/501"))
                .andExpect(jsonPath("$.seats").value(2));
    }

    @Test
    void reportsInvalidSeatsByField() throws Exception {
        mvc.perform(post("/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"showing\": 12, \"seats\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        verifyNoInteractions(service);
    }
}
```

## STEPS Level 2: Working knowledge
What to check per endpoint:
1. Good case: status, headers, all important fields.
2. Every documented error: invalid input, missing thing, conflict.
3. Rights: not logged in, wrong role, somebody else's thing. The last one is forgotten most often.
4. Limits: empty list, longest text, page size above the maximum.
5. Repetition: the same request twice.

Distributing the tests:
6. Many unit tests for the rules, in milliseconds.
7. Some slice tests for conversion, checks and errors.
8. A few integration tests with a real database for SQL and transactions.
9. Very few over the whole system, only for the most important process.

Securing the contract:
10. Compare the OpenAPI file with the last version in the pipeline.
11. Check answers in tests against this file.
12. With your own consumers: contract tests, in which each one states what it really uses.

## DIAGRAM Contract from the consumer
Consumer test -> Contract file : describes expectations
Contract file -> Broker : published
Broker -> Provider test : replayed
Provider test -> Result : fulfilled or not
Result -> Release check : may I deploy
Release check -> Consumer test : both match

## TEXT Level 3: Advanced
Two directions. If the provider determines the contract, as with OpenAPI, everybody can check against it, but it is not known who uses what. If consumers state their expectations (consumer-driven), the provider knows exactly which field may be removed. This only works with consumers whom you know, so not with a public interface.

A mock that you write yourself confirms your own assumptions. If the front end believes the field is called seatCount, and its mock says so too, all tests are green and production is broken. So create simulated answers from the contract, not by hand.

Compare sensibly: check the fields you need, not the whole text of the answer. Otherwise, every added field breaks a test although it is compatible. Do check separately that nothing unwanted is in it, such as a password hash.

Generated tests: tools such as Schemathesis read the OpenAPI file and send hundreds of unusual inputs. They find answers with status 500 and undocumented codes that nobody thought of.

Time and chance make tests unreliable. Pass in a Clock, use fixed ids, and do not wait with sleep but for a condition. An unreliable test is worse than none, since people get used to ignoring red.

Load: a test in the pipeline with a small amount shows whether something has become ten times slower. A real load test before big changes needs data in the size of production.

## CODE Production example
The core of a contract check: a consumer states which fields with which types it uses. More fields are permitted, missing or changed ones are not.
```java
import java.util.*;

/** Expected: a class for a value, a Map for an object, a List with one element for "each entry looks like this". */
class ContractCheck {
    static List<String> violations(Object expected, Object actual) {
        List<String> problems = new ArrayList<>();
        compare("$", expected, actual, problems);
        return problems;
    }

    private static void compare(String path, Object expected, Object actual, List<String> problems) {
        switch (expected) {
            case Class<?> type -> {
                if (!type.isInstance(actual)) problems.add(path + ": expected " + type.getSimpleName() + ", was " + describe(actual));
            }
            case Map<?, ?> fields -> {
                if (!(actual instanceof Map<?, ?> object)) {
                    problems.add(path + ": expected an object, was " + describe(actual));
                    return;
                }
                for (var field : fields.entrySet()) {
                    String fieldPath = path + "." + field.getKey();
                    if (!object.containsKey(field.getKey())) problems.add(fieldPath + ": is missing");
                    else compare(fieldPath, field.getValue(), object.get(field.getKey()), problems);
                }                                            // additional fields are fine
            }
            case List<?> list -> {
                if (!(actual instanceof List<?> entries)) {
                    problems.add(path + ": expected a list, was " + describe(actual));
                    return;
                }
                for (int i = 0; i < entries.size(); i++) compare(path + "[" + i + "]", list.getFirst(), entries.get(i), problems);
            }
            default -> {
                if (!expected.equals(actual)) problems.add(path + ": expected " + expected + ", was " + actual);
            }
        }
    }

    private static String describe(Object value) { return value == null ? "null" : value.getClass().getSimpleName(); }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Rule of the business | Unit test | Fast, exact |
| JSON, status, validation | Slice test with MockMvc | Without a database |
| SQL, transaction, constraint | Testcontainers with PostgreSQL | H2 behaves differently |
| Calling a foreign service | WireMock | Errors and delays can be simulated |
| Several services of your own | Contract test | No shared environment |
| Public interface | OpenAPI comparison | Consumers unknown |

## TEXT Level 4: Architect
The aim is that each service can be released on its own. If a common environment with all services is necessary for this, it becomes the bottleneck: it is always broken, and nobody feels responsible. Contracts replace most of these tests.

Contract tests are primarily agreement between teams. The technology is set up in a day. That the provider takes a red contract of another team seriously has to be agreed on.

Also check in production: a synthetic process that books a test showing every minute notices more than any environment. And release in stages, so that an error that all tests have missed only affects a few.

## TEXT A design decision
Six services are tested together in one environment. The run takes 50 minutes, and every third one fails for reasons that have nothing to do with the change. Option one: improve the environment. Option two: contract tests between the services, and only three processes over everything. Option three: leave out the tests.

The team analyses the errors found in the past year: 80 percent concerned formats between two services. It chooses option two. The run takes 6 minutes, and the remaining three processes run after the release to the test environment.

## LIST Common mistakes
- Only the good case tested. Errors in production. All documented ones.
- Foreign things not tested. Data gap. Two users per endpoint.
- Mock written by hand. Confirms the assumption. From the contract.
- Comparing the whole JSON. Breaks with additions. Only what is needed.
- H2 instead of PostgreSQL. Different behaviour. Testcontainers.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What do you test in an endpoint? | Status, content, errors, rights |
| Working | MockMvc or Testcontainers? | Layer, database |
| Advanced | What is a contract test? | Expectations, both sides |
| Architect | How do you test 20 services? | Contracts, few processes |

## LIST Remember
- Errors and rights are part of it.
- Mocks come from the contract.
- Additional fields must not break a test.
- Unreliable tests are harmful.
- Each service can be released on its own.

# Questions

## SCENARIO HARD
All tests of the front end and all tests of the service are green. After the release, the booking page is empty. The cause: the service renamed `seatCount` to `seats`. Why did no test notice it, and what do you introduce?
ANSWER: Each side only tested against itself. The front end used a hand-written mock with `seatCount`, and the service adapted its own tests when renaming.
- Immediately: deliver both fields, so that the old front end works again.
- A common source: the OpenAPI file of the service. The front end generates its types and its mocks from it, so the build fails if a field no longer exists.
- In the pipeline of the service: compare with the last published version. A removed field stops the build.
- If there are several consumers of your own: contract tests with a broker, and before each release the question whether all consumers in production are compatible.
- One single test over everything for the booking process, after deployment.
- Rule for renaming: add the new one, change over the clients, measure usage, remove the old one.
WHY: More tests on one side would not have helped. What is missing is a connection between the two sides that nobody can change on their own.

## CODING MEDIUM
Write a test for the most frequent gap: a user must not read the bookings of others. Use Java's `HttpClient`. The method receives the base address, the token of a different user and a list of paths that belong to Ada, and returns all paths that are wrongly accessible.
ANSWER: Call every path with the foreign token. Only 403 and 404 are correct, everything else is a finding.
WHY: 401 would also be a finding: then the token is invalid, and the test would check nothing. For the same reason, there should be a second run with Ada's own token, which must deliver 200 everywhere. Otherwise, the test is also green if the paths do not exist at all. The list can be created from the OpenAPI file, so that new endpoints are not forgotten.
EXAMPLE:
```java
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;

class AccessCheck {
    /** Empty map: nothing of Ada's can be read with the other token. */
    static Map<String, Integer> leaks(URI base, String otherToken, List<String> pathsOfAda) throws Exception {
        Map<String, Integer> leaks = new LinkedHashMap<>();
        try (HttpClient client = HttpClient.newHttpClient()) {
            for (String path : pathsOfAda) {
                HttpRequest request = HttpRequest.newBuilder(base.resolve(path))
                        .header("Authorization", "Bearer " + otherToken)
                        .timeout(Duration.ofSeconds(5)).build();
                int status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
                if (status != 403 && status != 404) leaks.put(path, status);
            }
        }
        return leaks;
    }
}
```

## MULTIPLE_CHOICE HARD
A test compares the complete JSON answer as text with a stored file. What is the main problem with this?
OPTIONS:
( ) JSON cannot be compared as text in Java
( ) The test is too slow
(*) It breaks with compatible changes, such as an additional field or a different order, so that people get used to simply replacing the file
( ) It does not notice if a field is missing
ANSWER: A test that is red with every harmless change loses its warning effect. The real break then disappears among the many differences.
WHY: Better: check the important fields individually, and compare JSON by structure (JSONAssert in the lenient mode ignores additional fields and the order of fields). A stored comparison is useful as an additional overview if the differences are really read in the review, for example for the OpenAPI file.
