# Topic: HTTP and API Design

# Lesson

## TEXT Big picture
An API is the promise that a backend makes to its callers: ask in this way, and you get that. The callers are web pages, apps, partners and other services, and most of them are built by other people. HTTP is the common language in which nearly all of them speak. Before, each system had its own protocol, and every connection was a project of its own. A good API uses the rules of HTTP as they are meant, so that callers can guess right, and it can grow without breaking anybody.

## TEXT Level 1: Basics
Think of a counter in a town hall. There is a form for each matter, a number for your case, and clear answers: done, wrong form, come back later. You do not need to know who works behind the counter.

The API is the counter. If each clerk had their own rules, every visit would be an adventure. Our example is the API of a bike rental, used by its app and by partner hotels.

## TABLE Key terms
| Term | Meaning | In the bike rental |
| Request and response | Question and answer over HTTP | Get station 4 |
| Resource | A thing with an address | /stations/4 |
| Method | What should happen to it | GET, POST, DELETE |
| Status code | The result as a number | 404: no such station |
| Header | Extra information | Content type, language |
| Idempotent | Repeating changes nothing more | Ending a rental twice |
| Contract | What callers may rely on | Fields, codes, limits |

## STEPS Level 2: Working knowledge
From a wish to an endpoint:
1. Write down what the caller wants to achieve, not which tables exist.
2. Name the resource and choose the method.
3. Describe input, output and errors, for example in OpenAPI, and show it to a caller.
4. Decide what happens when a request is repeated.
5. Decide how long lists are delivered.
6. Build it, and check the answers against the description in the tests.
7. Later, extend without breaking.

## DIAGRAM A request through the API
App -> Gateway : HTTPS
Partner hotel -> Gateway : HTTPS with key
Gateway -> Rental API : checked and limited
Rental API -> Input check : method and body
Input check -> Rental logic : valid
Input check -> Error answer : 4xx
Rental logic -> Answer : 2xx with body

## TEXT Level 3: Advanced
The network is part of the interface. Answers get lost, requests arrive twice, connections break in the middle. An API that is only right when everything works is not finished. This is why repetition, time limits and clear errors matter as much as nice addresses.

What callers can see, they will rely on, also if it was never promised: the order of a list, the text of an error, the length of an id. So show as little as needed, and document what is guaranteed.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| What does HTTP do for me already? | HTTP fundamentals |
| How do I name and cut endpoints? | REST resource design |
| Which code and which error text? | Status codes and errors |
| What if the request comes twice? | Idempotency |
| Long lists, and changes over years? | Pagination and versioning |
| Is REST the right style at all? | GraphQL and gRPC |

## TEXT Level 4: Architect
Agree on common rules for all teams: names, errors, dates, paging, identification. A caller who knows one API of the company should know all. Ten good rules in one page, checked by a tool, are better than a book.

Distinguish by audience. An API for one's own app can be changed together with it. A public one must be kept for years. The care that you put in should follow from that.

## TEXT A design decision
Hotels want to rent bikes for their guests. Option one: give them access to the API of the app. Option two: a separate partner API. Option three: files exchanged each night.

The company chooses option two. The API of the app changes every two weeks and contains things that do not concern partners. The partner API is small, stable, has its own limits and uses the same logic inside. Files are too slow for guests standing at the desk. For a single partner in a trial, option one with a promise in writing would do.

## LIST Common mistakes
- Passing the database tables to the outside. Each change of a column breaks callers. Design the answer on purpose.
- Everything with POST and always status 200. Tools, caches and monitoring understand nothing. Use the rules of HTTP.
- Thinking about repetition only after the first double payment. Decide for each writing endpoint.
- Lists without a limit. With real data the answer has 50 megabytes. Page from the beginning.

## LIST Remember
- The API is a promise to people you do not know.
- Start from what the caller wants.
- Use HTTP as it is meant.
- Expect repetition and loss.
- Show little, document what is guaranteed.
- One set of rules for all.

# Subtopic: HTTP fundamentals

# Lesson

## TEXT Big picture
HTTP is the protocol with which clients and servers exchange requests and responses. It was made for documents in the early web and has become the basis for nearly all APIs. Its strength is that it separates general things from your data: methods, codes, caching, formats and compression are defined for everybody. So browsers, proxies and monitoring understand your traffic without knowing your application.

## TEXT Level 1: Basics
Think of a letter with a form on the envelope. On it stand the address, the kind of matter, the language and the sender. Inside is the content. The post office needs only the envelope.

In HTTP the first line and the headers are the envelope, and the body is the content. Each letter stands for itself: the receiver does not remember the last one, unless you write a reference on it. Our example is asking for a bike station.

## TABLE Key terms
| Term | Meaning | Small example |
| Method | The action | GET reads, POST creates |
| Safe | Changes nothing | GET, HEAD |
| Stateless | Each request stands for itself | Token goes with every call |
| Header | Information about the message | Accept: application/json |
| Body | The content | JSON of the station |
| ETag | Fingerprint of a version | "v7" |
| Keep-alive | Connection is used again | 20 requests, one handshake |

## CODE First example
A complete exchange, as it goes over the line in HTTP/1.1. First line, headers, an empty line, then the body. The ETag at the bottom is a fingerprint that is used later to save work.
```http
GET /stations/4 HTTP/1.1
Host: api.bikes.example
Accept: application/json
Authorization: Bearer eyJhbGciOi...

HTTP/1.1 200 OK
Content-Type: application/json
Cache-Control: private, max-age=10
ETag: "v7"

{"id": 4, "name": "Main Station", "freeBikes": 12}
```

## STEPS Level 2: Working knowledge
What you use every day:
1. GET reads and never changes anything. Browsers and proxies repeat it freely.
2. POST creates something or starts an action.
3. PUT replaces a whole resource at a known address. PATCH changes a part of it. DELETE removes it.
4. Content-Type says what you send, Accept says what you want to get.
5. Authorization carries the proof of who is calling.
6. Cache-Control says who may keep the answer, and for how long.
7. Do not put anything secret in the address, because it appears in logs and histories.

## TABLE Properties of the methods
| Method | Safe | Idempotent | Typical success |
| GET | Yes | Yes | 200 |
| PUT | No | Yes | 200 or 204 |
| DELETE | No | Yes | 204 |
| POST | No | No | 201 |
| PATCH | No | Not guaranteed | 200 |

## DIAGRAM Asking again with a fingerprint
App -> Rental API : GET station 4
Rental API -> App : 200, ETag v7
App -> Second request : If-None-Match v7
Second request -> Rental API : same station
Rental API -> Nothing changed : version still v7
Nothing changed -> App : 304 without body

## TEXT Level 3: Advanced
Most of the time of a small request is spent on the way. A new HTTPS connection needs several trips between client and server before the first byte of your data. So connections are reused. An HTTP client that is created anew for each call throws this away; create one and share it.

HTTP/1.1 handles one request at a time per connection. HTTP/2 sends many side by side over one connection and compresses headers. HTTP/3 runs over QUIC instead of TCP; a lost packet holds up only the stream it belongs to, which helps on bad mobile networks. Methods, codes and headers mean the same in all versions, so your code hardly notices.

The fingerprint also protects against lost changes. The client sends If-Match with the version it has read. If the resource has changed meanwhile, the server answers 412, and nobody's work is overwritten.

CORS is often misunderstood. It is a rule that browsers follow: may a page from one origin read answers from another? The server allows it with headers. It does not protect the API from other programs, which ignore CORS.

Set time limits on both sides. Without them, a hanging partner holds your threads until nothing works any more.

## CODE Production example
A client for a partner service as it should be. It is better than a new client per call: one shared client reuses connections, there are limits for connecting and for the whole request, and other codes than 200 are not silently treated as data.
```java
class WeatherClient {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(1))
            .build();                       // one for the whole program

    private final URI base;

    WeatherClient(URI base) {
        this.base = base;
    }

    Optional<String> forecast(String city) throws IOException, InterruptedException {
        String query = URLEncoder.encode(city, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder(base.resolve("/forecast?city=" + query))
                .timeout(Duration.ofSeconds(2))
                .header("Accept", "application/json")
                .build();
        HttpResponse<String> response =
                HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        return switch (response.statusCode()) {
            case 200 -> Optional.of(response.body());
            case 404 -> Optional.empty();
            default -> throw new IOException("Weather service: " + response.statusCode());
        };
    }
}
```

## TABLE This or that
| Aspect | HTTP request | WebSocket | Server-sent events |
| Direction | Client asks | Both at any time | Server to client |
| Connection | Short or reused | Stays open | Stays open |
| Works with caches | Yes | No | No |
| Choose when | Nearly everything | Chat, games, common editing | Live numbers, progress |

## TEXT Level 4: Architect
Statelessness is what makes a backend scale. If each request brings everything needed, any server can answer it, and servers can come and go. State in the memory of one server ties users to it.

Use what lies in between. Compression, caching, limits and TLS are usually better handled by a proxy or gateway than in each service. That works only if services set correct headers.

For live data, first ask how live it has to be. Asking every 30 seconds is boring, robust and often enough. Open connections for 100,000 phones need special care when servers are restarted.

## TEXT A design decision
The app shows free bikes at the nearest station and asks every 10 seconds. That makes 5,000 requests per second. Option one: WebSocket to all phones. Option two: ask less often. Option three: short caching at the edge with ETag.

The team chooses option three with 10 seconds. The answer is the same for all users near a station, so a content network answers most requests, and only a few reach the service. WebSockets would mean 50,000 open connections for a number that may be a few seconds old. If users saw each other move on a map, the open connection would be right.

## LIST Common mistakes
- Changing something with GET. A crawler or a preview triggers it. Use POST or DELETE.
- A new client for each call. Connections are built up all the time. Share one.
- No time limit. One slow partner stops everything. Set limits for connecting and reading.
- Tokens in the address. They end up in logs. Use the header.
- Thinking CORS protects the API. It only concerns browsers. Check rights on the server.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is in a request? | Method, path, headers, body |
| Working | PUT or PATCH? | Replace or change a part, repetition |
| Advanced | What does an ETag do? | Saves transfer, prevents lost changes |
| Architect | Why stateless? | Any server, scaling, failures |

## LIST Remember
- GET never changes anything.
- Each request stands for itself.
- Reuse connections.
- Always set time limits.
- ETag saves transfer and protects changes.
- CORS is a rule for browsers only.
- Nothing secret in the address.

# Questions

## THEORY MEDIUM
What is the difference between PUT, PATCH and POST?
ANSWER: PUT replaces the resource at a known address with the content sent; repeated, it gives the same state. PATCH changes only the named parts; depending on the form, a repetition may have another effect, for example with "add 1". POST hands something to the server for processing, usually to create a resource whose address the server chooses; repeated, it creates a second one unless you prevent it.
WHY: A common mistake is a PUT with only some fields that leaves the rest unchanged. That is a PATCH, and callers who rely on the rules will be surprised.

## THEORY HARD
How does an ETag help against lost changes when two people edit the same record?
ANSWER: When reading, the client gets the record with an `ETag`, for example `"v7"`. When saving, it sends `If-Match: "v7"`. The server compares this with the current version. If it is still v7, the change is saved and gets v8. If somebody else was faster, the server answers `412 Precondition Failed`, and the client loads the new version and lets the person decide. This is optimistic locking over HTTP.
WHY: Without it, the last one wins and overwrites the work of the other without a message. A server that wants to force it can answer `428 Precondition Required` if the header is missing.

## MULTIPLE_CHOICE MEDIUM
A page at `https://app.example` cannot read the answer of `https://api.example`, and the browser reports a CORS error. With curl the same call works. Which statement is right?
OPTIONS:
( ) CORS protects the API from foreign programs, and curl has an exception
(*) The API does not allow this origin, so the browser blocks reading
( ) The server must switch off HTTPS
( ) curl sends a secret CORS key
ANSWER: The browser follows the rule that pages may read answers from another origin only if the server allows it with `Access-Control-Allow-Origin`. curl is no browser and does not know this rule.
WHY: So CORS does not replace any check of rights. For some requests the browser asks beforehand with `OPTIONS`, and this must be answered as well.

## CODE_OUTPUT MEDIUM
What does this Java program print?
```java
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class Query {
    public static void main(String[] args) {
        String name = "Park & Ride";
        URI wrong = URI.create("http://x/stations?name=Park&Ride");
        URI right = URI.create("http://x/stations?name="
                + URLEncoder.encode(name, StandardCharsets.UTF_8));
        System.out.println(wrong.getRawQuery().split("&").length);
        System.out.println(right.getRawQuery());
    }
}
```
ANSWER: It prints `2` and `name=Park+%26+Ride`. Without encoding, the `&` divides the query into two parameters, `name=Park` and `Ride`. Encoded, it belongs to the value; spaces become `+` in a query.
WHY: Values put together by hand work until the first special character arrives. It is also a security gap, because a user can add parameters of their own.

## SCENARIO MEDIUM
A partner complains that your API is slow: 300 ms per call. Your logs show 15 ms per request. Where do you look?
ANSWER: The difference arises outside my program. I ask whether the partner opens a new connection for each call: DNS, TCP and TLS cost several round trips, and with 60 ms per trip that explains nearly everything. With curl, I can show the times of each phase. Other candidates are the distance to our region, a proxy or gateway in between, a very large answer without compression, or a queue in front of my program that is not contained in the 15 ms. Usually the solution is a shared client with keep-alive on the partner's side.
WHY: The time in the log of the application begins only when the request has arrived there. Measure from where the user is.

## CODING MEDIUM
Write a Spring endpoint for a station that answers 304 if the client already has the current version.
ANSWER: The version of the record serves as the ETag. `checkNotModified` compares it with `If-None-Match`, sets the header and prepares the status 304. In this case, the method returns nothing, and the expensive part is skipped.
WHY: It saves most if the version can be determined more cheaply than the whole answer. Spring's `ShallowEtagHeaderFilter` saves only the transfer, because the answer is calculated each time.
EXAMPLE:
```java
record StationView(long id, String name, int freeBikes) {}

interface StationQueries {
    long versionOf(long id);
    StationView load(long id);
}

@RestController
class StationController {
    private final StationQueries stations;

    StationController(StationQueries stations) {
        this.stations = stations;
    }

    @GetMapping("/stations/{id}")
    ResponseEntity<StationView> station(@PathVariable long id, WebRequest request) {
        String version = "\"v" + stations.versionOf(id) + "\"";
        if (request.checkNotModified(version)) {
            return null;                      // Spring has already set 304
        }
        return ResponseEntity.ok().eTag(version).body(stations.load(id));
    }
}
```

# Subtopic: REST resource design

# Lesson

## TEXT Big picture
REST is a style for APIs that builds on the ideas of the web: things have addresses, and a few general methods work on all of them. Before, APIs were mostly lists of remote functions such as getStationById2 or doReturnBikeNew, and each had to be learned on its own. With resources, a developer who has seen three endpoints can guess the fourth. The hard part is not the syntax but the cut: which things does the caller see, and how large are they?

## TEXT Level 1: Basics
Think of a library. Each book has a place: hall 2, shelf 14, book 7. For each you can do the same few things: read, borrow, return. You need no special instructions for each book.

Resources are the books, addresses the places, and the methods the few things you can do. Our example is the API of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Resource | A thing with its own address | One rental |
| Collection | All things of a kind | /rentals |
| Sub-resource | Belongs to another thing | /stations/4/bikes |
| Representation | How the thing is shown | JSON |
| Query parameter | Filters, sorts, limits | ?status=open |
| Action resource | An event as a thing | /rentals/9/return |
| OpenAPI | A description that machines can read | openapi.yaml |

## CODE First example
The same task as a list of functions and as resources. In the second form the address names the thing, and the method says what happens. Nothing has to be learned twice.
```text
As functions                       As resources
POST /getStation?id=4              GET    /stations/4
POST /createRental                 POST   /rentals
POST /listRentalsOfCustomer        GET    /customers/7/rentals
POST /changeCustomerPhone          PATCH  /customers/7
POST /deleteReservation            DELETE /reservations/12
```

## STEPS Level 2: Working knowledge
Cutting an API into resources:
1. Collect the nouns from the talks with callers: station, bike, rental, reservation.
2. Use plural names and lower case, with a hyphen for two words: /price-plans.
3. One level of nesting is usually enough: /stations/4/bikes. A bike also has its own address: /bikes/17.
4. Filters, sorting and search belong in the query: /rentals?status=open.
5. For actions that are not simple changes, create a thing: POST /rentals/9/return.
6. Answer a creation with 201, the Location header and the new thing.
7. Use the same form for dates, money and ids everywhere.

## DIAGRAM Resources of the bike rental
Customers -> Rentals : has many
Stations -> Bikes : parks
Rentals -> Bikes : uses one
Rentals -> Payments : leads to
Customers -> Reservations : makes
Reservations -> Bikes : keeps one

## TEXT Level 3: Advanced
Do not copy the tables. A rental may consist of four tables inside, while the caller needs one thing with station names and price. The answer is a view for the caller and should have its own classes. If you return the entity of the database directly, each new column becomes public, also the ones that should stay secret.

The size is a trade-off. Very small resources lead to many calls, very large ones transfer too much. A good starting point is one screen or one step of the caller. If needed, offer an option such as ?expand=station.

Status changes deserve care. If any caller may set status with PATCH, the rules of the business are bypassed. An action such as return or cancel has clear conditions, its own rights and its own errors.

Take ids that say nothing. Consecutive numbers tell competitors how many rentals you have per day, and invite people to try the next one. A random UUID is safer against guessing, but never replaces the check of rights.

Amounts of money go as a whole number of cents or as a text with a currency, never as a floating-point number. Times go in ISO 8601 with a time zone.

## CODE Production example
Creating a rental. It is better than returning the entity: input and output have their own types, only what the caller may decide is accepted, the customer comes from the login, and the answer names the address of the new thing.
```java
record StartRental(@NotNull Long bikeId, @NotNull Long stationId) {}

record RentalView(long id, long bikeId, String stationName, Instant startedAt) {}

interface RentalService {
    RentalView start(long customerId, long bikeId, long stationId);
}

@RestController
@RequestMapping("/rentals")
class RentalController {
    private final RentalService rentals;

    RentalController(RentalService rentals) {
        this.rentals = rentals;
    }

    @PostMapping
    ResponseEntity<RentalView> start(@Valid @RequestBody StartRental body,
                                     @AuthenticationPrincipal Jwt login) {
        long customerId = Long.parseLong(login.getSubject());   // never from the body
        RentalView rental = rentals.start(customerId, body.bikeId(), body.stationId());
        return ResponseEntity.created(URI.create("/rentals/" + rental.id())).body(rental);
    }
}
```

## TABLE This or that
| Aspect | Change of a field | Action as a resource | Remote function |
| Example | PATCH /customers/7 | POST /rentals/9/return | POST /returnBike |
| Rules and rights | General | Own ones per action | Own ones |
| Easy to guess | Yes | Mostly | No |
| Choose when | Simple data | A step in the business | Calculations without a thing |

## TEXT Level 4: Architect
The language of the API should be that of the business. If support, app developers and backend all say "rental", many misunderstandings disappear. Clarify terms before the first endpoint.

Design with a caller, not for one. Write the description first, let the app team build against a simulated server for a day, and change what feels awkward. Changes cost minutes at this point, and months later.

Several services should look like one API from the outside. Paths should not show which service answers, or you can never move the border between them again.

REST purists demand that answers contain links to all next steps. In practice few clients use them. A few helpful links, such as to the next page, are worthwhile; more should have a real user.

## TEXT A design decision
Support wants to end rentals on behalf of a customer. Option one: PATCH with status finished. Option two: POST /rentals/9/return with a reason. Option three: a separate support API.

The team chooses option two. The action has rules: a station must have space, the price is calculated, and support must give a reason. With a PATCH all this would hang on a field that looks harmless. The right for support is checked at the action. If support got 20 more functions of its own, option three would be sensible.

## LIST Common mistakes
- Verbs in every address. The rules of HTTP are lost. Name things.
- Returning the database entity. Internal columns get out. Use separate types.
- Deep nesting such as /cities/1/stations/4/bikes/17/rentals. Nobody knows the whole path. Use one level.
- The customer number in the body for one's own data. Somebody enters another one. Take it from the login.
- Different names for the same thing. Callers guess. Keep a common list.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a resource? | Thing with address, methods |
| Working | How do you model an action such as cancel? | Own sub-resource, rules, rights |
| Advanced | Why not return the entity? | Coupling, secret fields, loading |
| Architect | How do you design for many teams? | Business terms, description first, rules |

## LIST Remember
- Name things, not functions.
- One level of nesting.
- Actions with rules get their own address.
- The answer is a view, not a table.
- The identity comes from the login.
- Describe first, then build.

# Questions

## THEORY MEDIUM
How do you model an action like "cancel a reservation" in a REST API?
ANSWER: There are two good ways. If cancelling simply removes it and nothing else happens, `DELETE /reservations/12`. If there are rules, reasons, fees or a history, I make the action a thing: `POST /reservations/12/cancellation` with a reason. It gets its own checks, rights and errors, and the reservation remains with the status "cancelled". I avoid a general `PATCH` of the status, because it hides the rules.
WHY: Both are right within REST. What matters is that the caller recognises the action and the server can protect its conditions.

## MULTIPLE_CHOICE MEDIUM
An endpoint returns the database entity `Customer` directly as JSON. What is the most serious problem?
OPTIONS:
( ) JSON is slower than XML
( ) The client cannot send changes back, because entities are read-only
(*) Each new column, even a confidential one, becomes public
( ) The entity has too few fields for the client
ANSWER: The API and the table are welded together. A new column such as `risk_score` is visible at once, and renaming a column breaks the callers.
WHY: In addition, frameworks may load further tables while creating the JSON. A separate type for the answer costs a few lines and keeps both sides free.

## CODING MEDIUM
Write a Java method that parses a sort parameter such as `-startedAt,price` safely into an SQL ORDER BY clause.
ANSWER: The names from outside are looked up in a fixed table of allowed names; only values from this table get into the SQL. A minus in front means descending. Unknown names lead to an error that the API answers with 400.
WHY: Column names cannot be passed as parameters of a prepared statement. If the text of the caller were inserted directly, this would be an SQL injection. At the end, the id makes the order unique, which paging needs.
EXAMPLE:
```java
static final Map<String, String> SORTABLE = Map.of(
        "startedAt", "started_at",
        "price", "price_cents");

static String orderBy(String sort) {
    List<String> parts = new ArrayList<>();
    for (String field : sort.split(",")) {
        boolean descending = field.startsWith("-");
        String name = descending ? field.substring(1) : field;
        String column = SORTABLE.get(name);
        if (column == null) {
            throw new IllegalArgumentException("Cannot sort by '" + name + "'");
        }
        parts.add(column + (descending ? " DESC" : " ASC"));
    }
    parts.add("id ASC");
    return "ORDER BY " + String.join(", ", parts);
}
```

## THEORY HARD
Should ids in an API be consecutive numbers or random values? Explain the trade-offs.
ANSWER: Consecutive numbers are short, readable and good for the index of the database. But they tell others how many records there are and invite trying neighbours. Random UUIDs cannot be guessed and can be created anywhere, even in the app, but they are long, and fully random ones spread the inserts over the whole index. UUID version 7 begins with the time and avoids this, but shows when the record was created. A common solution: a number inside, a random value outside. In every case, the server checks the rights for each access.
WHY: An id that is hard to guess is no protection by itself, because it appears in links, logs and screenshots.

## SCENARIO MEDIUM
The start screen of the app needs customer, open rental, nearest station and offers. This makes four calls. The app team asks for one endpoint `/startscreen`. What do you think of it?
ANSWER: The need is justified: on a mobile network, four calls cost time. First I check whether the four can run at the same time over one HTTP/2 connection; then the gain is often small. If it is still too slow, I would offer the combined view, but not in the general API. It belongs in a layer for the app, a backend for frontend, which the app team looks after. The general resources stay clean for partners and other clients. If there is only one client and no such layer, I would accept the endpoint pragmatically and mark it as made for the app.
WHY: A screen changes more often than the business. If screens determine the general API, it changes with each redesign.

## SCENARIO HARD
Two teams have built APIs: one uses `customerId`, the other `client_no`; dates come once as text and once as milliseconds; errors look different. Partners complain. How do you bring order without breaking anyone?
ANSWER: I begin with a short common guide, written together with both teams: names, dates, money, errors, paging. It applies at once to everything new, and a tool checks the descriptions in the build. For existing endpoints I ask who uses them. Fields can be offered twice for a while: the new name is added, the old one is marked as deprecated with a date. Errors and dates that cannot exist twice change with the next version, which partners can switch to at their own pace. I start with the endpoints that partners use most, since the benefit is greatest there.
WHY: Uniformity is a service for callers. A guide without a check in the build is forgotten after a few months.

# Subtopic: Status codes and errors

# Lesson

## TEXT Big picture
Every HTTP answer carries a status code, a three-digit number that says how it went. It is read by programs that do not know your application: browsers, proxies, clients that repeat requests, and monitoring. Many early APIs always answered 200 and wrote "error" in the text. Then a cache stored the errors, and monitoring stayed green while nothing worked. The right code and an error text in a fixed form let callers react correctly without asking you.

## TEXT Level 1: Basics
Think of a parcel service. "Delivered", "wrong address, please correct it" and "our van has broken down" are three different messages. In the first case you do nothing, in the second you must act, in the third you wait.

These are the three families: 2xx worked, 4xx the caller must change something, 5xx the server has a problem. Our example is renting a bike by API.

## TABLE Key terms
| Term | Meaning | Small example |
| 2xx | It worked | 201: rental created |
| 3xx | Look elsewhere or use your copy | 304: not changed |
| 4xx | The request is the problem | 404: no such station |
| 5xx | The server is the problem | 503: overloaded |
| Problem details | Standard form for errors, RFC 9457 | type, title, status, detail |
| Error code | A fixed word for programs | BIKE_ALREADY_RENTED |
| Correlation id | Links the answer with the log | 7f3a... |

## CODE First example
A helpful error. The status tells every tool that a conflict occurred. The type and the code are for programs and never change. The detail is for people. The last field helps support to find the case.
```http
HTTP/1.1 409 Conflict
Content-Type: application/problem+json

{
  "type": "https://api.bikes.example/problems/bike-already-rented",
  "title": "Bike is already rented",
  "status": 409,
  "detail": "Bike 17 was rented by someone else a moment ago.",
  "code": "BIKE_ALREADY_RENTED",
  "correlationId": "7f3a9c"
}
```

## STEPS Level 2: Working knowledge
How to choose the code:
1. Created: 201 with the address. Done without content: 204. Accepted for later: 202. Otherwise 200.
2. The request cannot be read or has invalid values: 400. Some teams use 422 for invalid values; choose one way and keep to it.
3. Not logged in: 401. Logged in, but not allowed: 403.
4. Not there, or should not be known: 404.
5. Does not fit the present state: 409.
6. Too many requests: 429 with Retry-After.
7. A bug of ours: 500. A system behind us failed: 502 or 504. Overloaded or in maintenance: 503.

## DIAGRAM Which family is it?
Request -> Can we read it? : arrives
Can we read it? -> 400 : no
Can we read it? -> Known and allowed? : yes
Known and allowed? -> 401 or 403 : no
Known and allowed? -> Fits the state? : yes
Fits the state? -> 404 or 409 : no
Fits the state? -> 200 or 201 : yes

## TEXT Level 3: Advanced
Codes control machines. Many clients repeat after 502, 503 and 504, but not after 400. If you answer a bug in the input with 500, clients repeat the hopeless request again and again. If you answer an overload with 400, nobody comes back.

Return all mistakes in the input at once, with the path of the field. A list of errors with field and message lets the app mark the right places.

The answer must not give away anything. "This email address is already registered" tells an attacker who your customers are; at the login, "email or password is wrong" is enough. Stack traces and SQL never belong in an answer.

If a list operation changes 100 bikes and 3 fail, one code cannot tell the whole truth. Either all or nothing, or a 200 with a result for each entry. Decide and document it.

The fixed code is the real contract. Texts may be improved and translated. Therefore programs must never read the text; say this in the documentation, and offer the code so that nobody has to.

## CODE Production example
All validation mistakes in one answer, in the standard form. It is better than the default of the framework, because the field names are those of the API, each mistake has a fixed code for programs, and there is no technical text in it.
```java
@RestControllerAdvice
class ValidationErrors {

    record FieldProblem(String field, String code, String message) {}

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> invalid(MethodArgumentNotValidException e) {
        List<FieldProblem> problems = e.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldProblem(
                        error.getField(),
                        String.valueOf(error.getCode()),      // for example NotNull
                        error.getDefaultMessage()))
                .toList();

        ProblemDetail body = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Some values are missing or invalid.");
        body.setTitle("Invalid input");
        body.setProperty("code", "INVALID_INPUT");
        body.setProperty("errors", problems);
        return ResponseEntity.badRequest()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(body);
    }
}
```

## TABLE This or that
| Code | Means | The caller should |
| 400 | The request is wrong | Correct it, not repeat it |
| 401 | Who are you? | Log in again |
| 403 | I know you, but no | Give up or ask for rights |
| 409 | Does not fit the state | Load again, then decide |
| 429 | Too much at once | Wait as long as stated |
| 503 | Not at the moment | Try again later |

## TEXT Level 4: Architect
Errors belong in the contract like successful answers. Write down for each endpoint which codes can come. A partner spends most of the time on exactly these cases.

Monitoring lives on these numbers. The share of 5xx is your own quality and should raise an alarm. A sudden rise of 4xx can mean that an app release is broken or that somebody is attacking. If codes are used carelessly, both signals are lost.

Translate errors of other systems. If the payment provider answers 400 because we sent something wrong, this is a 500 or 502 for our caller, who can do nothing about it.

Uniform errors for all services are a cheap and great help. A small shared library or a rule in the gateway is enough.

## TEXT A design decision
A customer asks for the rental of another customer. Option one: 403. Option two: 404. Option three: 200 with an empty body.

The team chooses option two. A 403 would confirm that this rental exists. For the customer, both mean the same: there is nothing to see. In the log, the case is recorded as a refused access, so that attacks are noticed. For support staff inside the company, 403 is more helpful, because they should know that they must ask for a right.

## LIST Common mistakes
- Always 200 with an error in the text. Caches and monitoring are deceived. Use the codes.
- 500 for wrong input. The alarm sounds because of a typing error by a user. Check first, answer 400.
- 401 and 403 mixed up. The app logs the user out although only a right is missing. Remember: who, and may.
- Text messages as the only information. Clients compare sentences. Add a fixed code.
- Internal details in the answer. They help attackers. Give an id for the log.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What do 2xx, 4xx and 5xx mean? | Worked, caller, server |
| Working | 401 or 403? | Not known, not allowed |
| Advanced | Which errors may be repeated? | 429, 502, 503, 504; with a pause |
| Architect | How do you unify errors? | Problem details, codes, library, alarms |

## LIST Remember
- 4xx: the caller must act. 5xx: we must.
- Codes control repeating, caching and alarms.
- All input mistakes at once.
- A fixed code for programs, a text for people.
- Give away nothing internal.
- Errors are part of the contract.

# Questions

## THEORY MEDIUM
What is the difference between 401 and 403, and when is 404 better than 403?
ANSWER: 401 means the server does not know who is calling: the login is missing or has expired, so logging in again helps. 403 means it knows the caller, but this action is not allowed; logging in again changes nothing. 404 is better when even the existence of the resource should remain secret, for example with the order of another customer.
WHY: Clients react to it. Many apps log the user out on 401. If a missing right is answered with 401, people end up in a loop of logins.

## MULTIPLE_CHOICE MEDIUM
Your service calls a payment provider. The provider does not answer in time. Which status fits best for your own caller?
OPTIONS:
(*) 504 Gateway Timeout
( ) 408 Request Timeout
( ) 400 Bad Request
( ) 404 Not Found
ANSWER: 504 says: I acted as an intermediary, and the system behind me did not answer in time. The caller knows that the request itself was fine and may try later.
WHY: 408 means that the client sent its request too slowly. 400 and 404 blame the caller, who can do nothing here.

## THEORY HARD
A partner's client repeats every failed request three times at once. Which codes do you choose so that this does no harm, and what else do you do?
ANSWER: I answer mistakes in the request with 4xx, so that a sensible client does not repeat them. Overload is 429 or 503 with `Retry-After`, so that it knows how long to wait. Since I cannot rely on the client, I protect myself: a limit per partner at the gateway, and idempotency keys for writing endpoints, so that repetition does not book twice. I describe the expected behaviour in the documentation and talk to the partner about pauses that grow with some chance added.
WHY: Immediate repetition multiplies the load exactly when the system is weak. Three attempts turn a small disturbance into a long one.

## CODE_OUTPUT MEDIUM
What does this JavaScript print?
```javascript
function shouldRetry(status, method) {
  if (status === 429 || status === 503) return true;
  if (status >= 500) return ['GET', 'PUT', 'DELETE'].includes(method);
  return false;
}

console.log([
  shouldRetry(400, 'GET'),
  shouldRetry(503, 'POST'),
  shouldRetry(500, 'POST'),
  shouldRetry(502, 'PUT'),
].join(' '));
```
ANSWER: It prints `false true false true`. 400 is a mistake in the request. After 503, the request was refused before processing, so even a POST is repeated here. After 500, it is not known what has already happened, so a POST is not repeated, but a PUT is.
WHY: The rule for 503 with POST is an assumption: a proxy can also answer 503 although the work was done. With an idempotency key, one does not have to assume it.

## SCENARIO MEDIUM
After a release, monitoring shows no 5xx at all, but customers report that renting does not work. What could be the reason, and what do you change?
ANSWER: I look at the real answers. Possibly the service catches all errors and answers 200 with `"success": false`. Or the errors are 4xx, because a new check refuses valid input; many watch only 5xx. First I repair the release or take it back. Then I change the codes so that they tell the truth, and add two measurements: the share of 4xx per endpoint compared with yesterday, and the number of successful rentals per minute as a business figure.
WHY: The business figure is the most honest alarm. It reacts to any cause, even if no request arrives because the app is broken.

## CODING MEDIUM
Write a small Java class that maps business errors to HTTP status codes in one place. New errors must not be forgotten.
ANSWER: The errors are a sealed type with a fixed number of forms. The `switch` has no `default`, so the compiler reports an error as soon as a new kind is added without a status.
WHY: A `default` would answer each forgotten error with 500, and nobody would notice before a customer does. The mapping stands at the edge, so the business logic knows nothing of HTTP.
EXAMPLE:
```java
sealed interface RentalError {
    record BikeNotFound(long bikeId) implements RentalError {}
    record BikeAlreadyRented(long bikeId) implements RentalError {}
    record CustomerBlocked(long customerId) implements RentalError {}
}

final class StatusMapping {
    private StatusMapping() {
    }

    static int statusOf(RentalError error) {
        return switch (error) {
            case RentalError.BikeNotFound e -> 404;
            case RentalError.BikeAlreadyRented e -> 409;
            case RentalError.CustomerBlocked e -> 403;
        };
    }
}
```

# Subtopic: Idempotency

# Lesson

## TEXT Big picture
An operation is idempotent if doing it several times has the same effect as doing it once. On a network, this is a matter of daily life: the answer gets lost, a user taps twice, a queue delivers a message again. The sender cannot know whether the work was done, and must repeat to be sure. If repetition does harm, somebody pays twice. With idempotency, repeating becomes safe, and a whole class of difficult errors disappears.

## TEXT Level 1: Basics
Think of a lift. If five people press the button for the third floor, the lift still goes there once. A vending machine is different: each press costs money.

"Set to 3" can be repeated, "add 1" cannot. Our example is starting a rental and paying for it.

## TABLE Key terms
| Term | Meaning | Small example |
| Idempotent | Repetition changes nothing more | Setting the phone number |
| Idempotency key | Name for one intention, from the client | 5f0c... for this payment |
| Duplicate | The same request again | Second tap on "Pay" |
| Unique constraint | The database allows a value once | Key per customer |
| At least once | Arrives surely, sometimes twice | Most queues |
| Fingerprint | Short value of the content | Hash of the request |

## CODE First example
The client chooses the key before the first attempt and keeps it for each repetition. The server recognises it and gives the same answer without charging again.
```http
POST /payments HTTP/1.1
Idempotency-Key: 5f0c2b1e-8f1d-4c52-9d0f-2f6f3a7c9b10
Content-Type: application/json

{"rentalId": 9, "amountCents": 450}

--- the answer is lost, the client sends exactly the same again ---

HTTP/1.1 201 Created
Location: /payments/881

{"id": 881, "status": "PAID"}
```

## STEPS Level 2: Working knowledge
How the server handles a key:
1. If the key is missing on an endpoint that needs it, answer 400.
2. In one transaction, insert the key with the fingerprint of the content. A unique constraint lets only one succeed.
3. If the insert worked, do the work and save the answer with the key.
4. If the key is already there and finished, return the saved answer.
5. If it is there but still in progress, answer 409, or wait briefly.
6. If the fingerprint differs, the client has used a key twice by mistake: answer 422.
7. Delete keys after a time that is longer than any repetition, for example after 24 hours or some days.

## DIAGRAM A repeated payment
App -> Payment API : key 5f0c, first time
Payment API -> Key table : insert key
Key table -> Payment provider : new, so charge
Payment provider -> Saved answer : paid, 881
App -> Payment API : key 5f0c, again
Key table -> Saved answer : already known
Saved answer -> App : same answer

## TEXT Level 3: Advanced
Looking first and then inserting is not enough. Two simultaneous requests both find nothing and both charge. The unique constraint in the database decides, not a query before.

The difficult moment is the crash in the middle: the key is saved as "in progress", the provider was called, then the server dies. On repetition, you must not simply start again. Pass the same key to the provider, if it supports this, or ask it for the payment by your own reference. So the chain of keys should reach the last system.

Which answers are saved? Success and clear refusals, such as "card declined". Not temporary errors: if a 503 were saved, the client would never succeed with this key.

Often no key is needed, because the business has a natural one. A rental can be ended only once: an update with the condition that it is still open is enough. A bill per customer and month has a unique constraint on both.

DELETE is idempotent, although the second call may answer 404. The state is what counts, not the answer.

## CODE Production example
The core in PostgreSQL and Java. It is better than a check beforehand: the insert itself decides who may work, even with several servers. The key belongs to the customer, so that nobody can read the saved answer of another by guessing.
```java
class IdempotencyStore {
    private final JdbcTemplate jdbc;

    IdempotencyStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** True if this request is the first one with the key and must do the work. */
    boolean begin(long customerId, String key, String fingerprint) {
        return jdbc.update("""
                INSERT INTO idempotency (customer_id, key, fingerprint, state, created_at)
                VALUES (?, ?, ?, 'IN_PROGRESS', now())
                ON CONFLICT (customer_id, key) DO NOTHING
                """, customerId, key, fingerprint) == 1;
    }

    Saved find(long customerId, String key) {
        return jdbc.queryForObject("""
                SELECT fingerprint, state, status, body
                FROM   idempotency WHERE customer_id = ? AND key = ?
                """, (row, n) -> new Saved(row.getString(1), row.getString(2),
                        row.getInt(3), row.getString(4)), customerId, key);
    }

    void finish(long customerId, String key, int status, String body) {
        jdbc.update("""
                UPDATE idempotency SET state = 'DONE', status = ?, body = ?
                WHERE  customer_id = ? AND key = ?
                """, status, body, customerId, key);
    }

    record Saved(String fingerprint, String state, int status, String body) {}
}
```

## TABLE This or that
| Aspect | Natural rule | Idempotency key | Nothing |
| Example | End only if open | Key per payment | Counting page views |
| Effort | Small | Table, states, cleaning | None |
| Needs the client's help | No | Yes | No |
| Choose when | The state allows only one | Same request may be meant twice | A double does no harm |

## TEXT Level 4: Architect
Idempotency is what makes repetition possible, and repetition is what makes distributed systems reliable. So demand it from every writing endpoint and every consumer of messages, from the first version. Adding it later means changing all clients.

Decide where the key is born: as close to the user's intention as possible. If the app creates it when the payment screen opens, a double tap is covered as well. If only the server behind creates it, it protects only the last part of the way.

A general table or a small library saves each team from inventing its own. It must be in the same database as the data, because key and result belong in one transaction.

## TEXT A design decision
Customers sometimes tap "Start rental" twice and get two bikes. Option one: disable the button after the first tap. Option two: refuse a second start within five seconds. Option three: a key per screen, checked on the server.

The team chooses option three and also takes option one for comfort. The button alone does not help when the app repeats after a lost answer. The five seconds forbid something that is allowed: a father renting two bikes for the family. With the key, both cases can be told apart: two taps are one intention, two screens are two.

## LIST Common mistakes
- Creating a new key for each repetition. The protection has no effect. Keep it with the intention.
- Checking first, then inserting. Two at once get through. Let the constraint decide.
- Saving temporary errors as the final answer. The client is stuck. Save only final results.
- Ignoring that the content has changed. A wrong amount is confirmed. Compare the fingerprint.
- Thinking of the API but not of messages. Queues deliver twice as well. Check there too.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which methods are idempotent? | GET, PUT, DELETE; not POST |
| Working | How does a key work? | Client creates, unique, saved answer |
| Advanced | What if the server crashes in between? | State, key passed on, ask the provider |
| Architect | Where should the key be created? | At the intention, whole chain |

## LIST Remember
- The client cannot know whether it worked.
- Setting can be repeated, adding cannot.
- One key per intention, kept for all attempts.
- The unique constraint decides.
- Pass the key on to the last system.
- Look for a natural rule first.

# Questions

## THEORY MEDIUM
Is DELETE idempotent if the second call returns 404 instead of 204?
ANSWER: Yes. Idempotent refers to the state on the server, not to the answer. After one or after five calls, the resource is gone. The different code only tells the client that there was nothing left to delete. For a client that repeats, 404 after a DELETE is therefore a success.
WHY: Some APIs return 204 both times to make it simpler for clients. Both are allowed; it should be documented.

## MULTIPLE_CHOICE HARD
A server first looks whether an idempotency key exists. If not, it charges the card and then saves the key. What can go wrong?
OPTIONS:
( ) The key gets too long for the database
( ) The card is never charged
( ) The second request gets the saved answer of another customer
(*) Two simultaneous requests both charge the card
ANSWER: Between looking and saving, there is a gap. The key must be inserted first, protected by a unique constraint, so that only one request may work.
WHY: The error hardly appears in tests, but does with an impatient double tap or with a client that repeats after a short time limit.

## CODE_OUTPUT MEDIUM
What does this Python program print?
```python
balance = {"value": 100}
seen = {}


def withdraw(key, amount):
    if key in seen:
        return seen[key]
    balance["value"] -= amount
    seen[key] = balance["value"]
    return seen[key]


print(withdraw("a", 30), withdraw("a", 30), withdraw("b", 30))
print(balance["value"])
```
ANSWER: It prints `70 70 40` and then `40`. The second call has the same key, so it gets the saved answer and changes nothing. The third has a new key and is a new intention.
WHY: The program is right only for one thread. In a real server, checking and saving must be one step, protected by the database.

## THEORY HARD
A server crashes after the payment provider has charged the card, but before the result is saved. The client repeats with the same key. What must happen?
ANSWER: The entry for the key says "in progress". The server may neither charge again nor report success without checking. If the provider supports keys, I send the same request with the same key again and get the original result. Otherwise I ask the provider for the payment by my own reference, which I sent with the first call. After that, I save the result and answer. A job looks in addition for entries that have been in progress for more than a few minutes, in case the client never comes back.
WHY: No transaction covers two systems. What helps is a clear state before the call, and a way to ask afterwards.

## SCENARIO MEDIUM
A consumer reads messages "rental finished" and adds loyalty points. After an interruption, some customers have double points. How do you repair it, now and for the future?
ANSWER: The queue delivers at least once, so messages can come twice. For the future: each message has an id, for example of the rental. In the same transaction in which the points are added, I insert the id into a table with a unique constraint. If it is already there, the message is skipped. Even better is one row per rental in a points table; the balance is the sum, and a second row is impossible. For now: I find the rentals with double entries during the time of the interruption, correct them with visible counter-entries, and decide with the business whether customers may keep them.
WHY: "Exactly once" is not something the queue can give for effects in another system. The receiver has to make sure of it.

## CODING MEDIUM
Ending a rental should be safe to repeat, without a special key. Write the SQL and the Java method around it.
ANSWER: The condition `ended_at IS NULL` makes sure that only the first call changes something. If no row was changed, I read the rental: if it has ended, the repeated call gets the same result; if it does not exist, it is an error.
WHY: The first end time and price remain. Without the condition, a repetition a minute later would make the rental longer and dearer.
EXAMPLE:
```java
record EndedRental(long id, Instant endedAt) {}

class RentalStore {
    private final JdbcTemplate jdbc;

    RentalStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    EndedRental end(long rentalId) {
        jdbc.update("""
                UPDATE rental SET ended_at = now()
                WHERE  id = ? AND ended_at IS NULL
                """, rentalId);
        List<EndedRental> found = jdbc.query(
                "SELECT id, ended_at FROM rental WHERE id = ?",
                (row, n) -> new EndedRental(row.getLong(1), row.getTimestamp(2).toInstant()),
                rentalId);
        if (found.isEmpty()) {
            throw new NoSuchElementException("Rental " + rentalId);
        }
        return found.getFirst();
    }
}
```

# Subtopic: Pagination and versioning

# Lesson

## TEXT Big picture
Both subjects are about growth. Pagination delivers a long list in pieces, because the amount of data grows. Versioning lets an API change without breaking existing callers, because requirements grow. Without the first, one harmless request someday loads a million rows and brings the service down. Without the second, each improvement is a danger for partners, until nobody dares to change anything.

## TEXT Level 1: Basics
Pagination is like reading a long book with a bookmark. You do not say "continue at page 212", because someone may have added pages at the front. You say "continue after this sentence".

Versioning is like a road that is being widened. The old lane stays open until the new one is ready, and there are signs in good time before it closes. Our example is the list of rentals in the API of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Offset | Skip so many entries | ?offset=40&limit=20 |
| Cursor | Continue after this entry | ?after=eyJ0Ijo... |
| Limit | Size of a page | At most 100 |
| Breaking change | Existing callers fail | Field is removed |
| Compatible change | Callers do not notice | New optional field |
| Deprecation | Announced end | Off from 1 October |
| Tolerant reader | Ignores unknown fields | New field does no harm |

## CODE First example
One page with a cursor. The client does not calculate anything; it passes on what it was given. If next is missing, the list is finished.
```http
GET /rentals?limit=2 HTTP/1.1

HTTP/1.1 200 OK
Content-Type: application/json

{
  "items": [
    {"id": 912, "startedAt": "2027-05-04T08:15:00Z"},
    {"id": 911, "startedAt": "2027-05-04T08:14:30Z"}
  ],
  "next": "/rentals?limit=2&after=MjAyNy0wNS0wNFQwODoxNDozMFp8OTEx"
}
```

## STEPS Level 2: Working knowledge
Pages with a cursor:
1. Choose a fixed order that is unique, for example start time and then id.
2. Set a default size and a maximum on the server.
3. Ask for one entry more than needed; so you know whether there is another page.
4. Put the sort values of the last entry into the cursor, encoded.
5. The next query asks for everything after these values.

Changes without a break:
6. Add only: new endpoints, new optional fields, new optional parameters.
7. If something must go, offer the new one beside it, announce the end, measure the use, then switch off.

## DIAGRAM The end of an old version
New version is ready -> Both run : old stays
Both run -> Callers are informed : date and guide
Callers are informed -> Use is measured : per caller
Use is measured -> Personal contact : still on old
Personal contact -> Use is measured : after some weeks
Use is measured -> Old one switched off : nobody left

## TEXT Level 3: Advanced
Offset has two weaknesses. The database must read and throw away all skipped rows, so page 5,000 is slow. And if a new entry arrives while somebody turns the page, everything shifts, and one entry appears twice or is missed. A cursor starts directly at the right place with the help of an index. Its price: you cannot jump to page 37.

The order must be unique. If ten rentals started in the same second and you sort only by time, some get lost at the edge of a page. Therefore the id always goes with it.

The total number is expensive. Counting ten million rows for each page is a waste. Leave it out, give an estimate, or offer it only on request.

What is a breaking change? Removing or renaming a field, a new required input, another type, a stricter check, another meaning, another error code. Even a new value in a list of statuses can break clients that know only the old ones. Say in the documentation from the start that new fields and values may be added.

Versions can be in the path (/v2/rentals), in a header or per customer by date. The path is the most visible and the simplest. More important than the place is to need it rarely.

## CODE Production example
A cursor query in SQL. It is better than OFFSET: with an index on customer, start and id the database jumps directly to the place, and page 5,000 is as quick as page 1. The comparison of the pair makes sure that entries with the same time are neither lost nor doubled.
```sql
CREATE INDEX rental_by_customer
    ON rental (customer_id, started_at DESC, id DESC);

-- first page: one more than the limit, to see if there is a next page
SELECT id, started_at, price_cents
FROM   rental
WHERE  customer_id = :customer
ORDER  BY started_at DESC, id DESC
LIMIT  :limit + 1;

-- following pages: continue after the last entry of the previous page
SELECT id, started_at, price_cents
FROM   rental
WHERE  customer_id = :customer
AND    (started_at, id) < (:last_started_at, :last_id)
ORDER  BY started_at DESC, id DESC
LIMIT  :limit + 1;
```

## TABLE This or that
| Aspect | Offset | Cursor | Everything at once |
| Jump to a page | Yes | No | Not needed |
| Speed on late pages | Slow | Always quick | Not relevant |
| New entries meanwhile | Doubles and gaps | Stable | Snapshot |
| Choose when | Small tables, admin pages | Feeds, exports, large data | Guaranteed under about 100 entries |

## TEXT Level 4: Architect
The best version policy is not to need a new one. Good names, small answers and optional fields carry an API for years. A second version means double tests, double documentation and double errors.

If one is necessary, keep only one logic inside and translate at the edge. Two complete copies drift apart.

Know your callers. Without a key per caller, you cannot tell who still uses the old version and whom to write to. That is why even a free public API should ask for registration.

Contracts with partners should say how long a version is supported, for example at least 12 months after the announcement. This is a decision of the business and not only of technology.

## TEXT A design decision
The field price contains euros as a decimal number and led to rounding errors. It should become cents. Option one: change the meaning of price. Option two: new version v2 of the whole API. Option three: a new field priceCents beside it, and price is deprecated.

The team chooses option three. Option one is the worst break, because nobody gets an error, only wrong amounts by a factor of 100. A complete version for one field is too much. Both fields are delivered for a year, the use of the old one cannot be measured per field, so all partners are asked. When a larger rebuild is due, price will go with v2.

## LIST Common mistakes
- No maximum for the page size. Someone asks for a million. Limit it on the server.
- Sorting by a value that is not unique. Entries are lost. Add the id.
- The cursor as readable text. Clients begin to build their own. Encode it and document that it is opaque.
- Changing the meaning of a field. Errors stay silent. Give it a new name.
- Switching off without measuring. An important partner stands still. Look at the use per caller.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why pages? | Memory, time, protection of the service |
| Working | Offset or cursor? | Shifts, speed, jumping |
| Advanced | What is a breaking change? | Removed, stricter, other meaning, new values |
| Architect | How do you switch off v1? | Announce, measure, contact, deadline |

## LIST Remember
- Every list has a maximum.
- Cursor: unique order, index, opaque.
- Ask for one more to know if it goes on.
- Adding is harmless, removing is not.
- Never change the meaning of a field.
- One logic, translation at the edge.
- Know who is calling you.

# Questions

## THEORY MEDIUM
Why does paging with a large OFFSET become slow, although only 20 rows are returned?
ANSWER: The database has to find the rows in the right order and count off the skipped ones. For `OFFSET 100000 LIMIT 20` it reads 100,020 rows and throws away 100,000. An index helps with sorting, but not with skipping. With a cursor, the query contains a condition such as "after this time and this id", and the index leads directly to the first row.
WHY: In development with 200 rows nobody notices. The slow requests often come from search engines or exports that go through all pages.

## MULTIPLE_CHOICE MEDIUM
Which change to an existing API is compatible for well-behaved clients?
OPTIONS:
( ) An optional input field becomes required
(*) The answer gets an additional optional field
( ) The field `state` is renamed to `status`
( ) A price in euros is delivered in cents under the same name
ANSWER: Clients that ignore unknown fields do not notice an additional one.
WHY: The first refuses requests that were valid until now. The second makes a field disappear for old clients. The last one is the most dangerous, because there is no error, only a wrong amount.

## CODING MEDIUM
Write Java methods that turn the last entry of a page (time and id) into an opaque cursor and back. A broken cursor must lead to a clear error.
ANSWER: Both values are joined and encoded with Base64 for URLs. When reading, every mistake in the format is turned into one exception, which the API answers with 400.
WHY: Encoding is not encryption: anyone can read it. The cursor therefore must not contain anything secret, and the rights are checked again for each page. The aim is only that clients do not build cursors themselves.
EXAMPLE:
```java
record Cursor(Instant startedAt, long id) {

    String encode() {
        String text = startedAt + "|" + id;
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    static Cursor decode(String value) {
        try {
            String text = new String(Base64.getUrlDecoder().decode(value),
                    StandardCharsets.UTF_8);
            String[] parts = text.split("\\|", 2);
            return new Cursor(Instant.parse(parts[0]), Long.parseLong(parts[1]));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid cursor", e);
        }
    }
}
```

## THEORY HARD
Clients break when you add a new value to a status field. Whose fault is it, and how do you prevent it?
ANSWER: Formally it depends on the contract: if the list of values was documented as complete, it is a breaking change by the provider. If it said "more values may be added", the client had to expect it. I prevent it from both sides. As a provider, I write this sentence into the documentation from the beginning, and offer a coarse field in addition, such as `open: true`, so that clients need not know each status. As a client, I treat unknown values with a sensible default instead of an exception; generated clients often need a setting for that.
WHY: In formats such as JSON with generated types, an unknown value in an enumeration often makes the whole answer unreadable. This surprises many teams.

## SCENARIO MEDIUM
A partner exports all rentals every night over your paged list. Some are missing now and then. You use offset, sorted by start time. What happens, and what do you recommend?
ANSWER: While the export runs, entries are added or deleted, and all following pages shift. Entries at the borders are skipped or come twice. In addition, start time is not unique, so the order of equal times can change between two pages. I recommend a cursor on time and id. For an export, an even better way is to ask only for changes: sorted by the time of the last change and id, "everything since my last cursor". That is less data and also contains later corrections. Deletions must then be visible as a marker.
WHY: The partner cannot notice the gaps by themselves, because each page looks complete. A total number per day for comparison would help.

## SCENARIO HARD
Version 1 of your API is to be switched off in three weeks as announced. Measurement shows that one of the largest customers still sends 40 percent of the calls to it. What do you do?
ANSWER: I do not switch it off blindly, and do not simply postpone it either. First I call the customer: do they know about it, what is stopping them, how long do they need? I bring a guide for the change and a list of the endpoints they really call. Then I put the options before the business: a short extension for this customer with a fixed date, perhaps with a fee, or a translation layer that turns v1 calls into v2 for them. For all others the date stands. Short planned interruptions, for example ten minutes, show in good time who has overlooked it. For next time: contact by name six months before, not only by newsletter.
WHY: A postponed date without conditions teaches everybody that your dates mean nothing. The real mistake was to look at the use only three weeks before the end.

# Subtopic: GraphQL and gRPC

# Lesson

## TEXT Big picture
REST is the usual style, but not the only one. GraphQL lets the client describe exactly which data it wants in one request; it was made at Facebook for mobile apps that needed many related pieces. gRPC lets services call each other like local functions, with a strict contract and a compact binary format; it comes from Google, where very many internal calls take place. Both solve real problems that REST has, and both bring new ones.

## TEXT Level 1: Basics
Three ways to get lunch. REST is a menu with fixed dishes. GraphQL is a buffet with an order form: tick what you want, and you get it on one plate. gRPC is the pipe between kitchen and store room: quick, standardised, not made for guests.

Our example is a bike rental with an app, partners and eight internal services.

## TABLE Key terms
| Term | Meaning | Small example |
| Schema | Types and what can be asked | Station has bikes |
| Query and mutation | Reading and changing in GraphQL | query, mutation |
| Resolver | Function that fetches a field | bikes of a station |
| N+1 problem | One query per element | 50 stations, 51 queries |
| Protocol Buffers | Contract and binary format of gRPC | rental.proto |
| Streaming | Many messages over one call | Positions of bikes |
| Field number | Identifies a field in the binary format | name = 2 |

## CODE First example
The same wish in both styles. In GraphQL the client names the fields. In gRPC the contract names a function with input and output, and code for many languages is generated from it.
```text
GraphQL query:
  query {
    station(id: 4) {
      name
      bikes(onlyFree: true) { number  model }
    }
  }

gRPC contract:
  service Stations {
    rpc GetStation (GetStationRequest) returns (Station);
  }
  message GetStationRequest { int64 id = 1; }
  message Station {
    int64  id         = 1;
    string name       = 2;
    int32  free_bikes = 3;
  }
```

## STEPS Level 2: Working knowledge
Working with gRPC:
1. Write the contract in a proto file, in a repository that both sides can reach.
2. Generate the code for client and server.
3. Set a deadline for each call. It is passed on to further calls.
4. Never use a field number again, even if the field was removed.

Working with GraphQL:
5. Write the schema from the view of the client.
6. Write a resolver per relation, and load in batches.
7. Limit depth and cost of queries.
8. Check rights per field or object, not only at the entrance.

## DIAGRAM Three styles in one company
App -> GraphQL layer : exactly these fields
Partner hotel -> REST API : simple and public
GraphQL layer -> Station service : gRPC
GraphQL layer -> Rental service : gRPC
REST API -> Rental service : gRPC
Rental service -> Station service : gRPC

## TEXT Level 3: Advanced
The N+1 problem is the classic of GraphQL. The query asks for 50 stations with their bikes. The resolver for bikes runs once per station, and 51 database queries arise. The solution is a data loader: it collects the ids of one step and loads them with a single query.

The freedom of the client is also a danger. A query can go in circles: station, bikes, station, bikes. Limit depth, number and calculated cost. For your own app, accept only queries that were registered beforehand.

Caching is harder in GraphQL. Everything goes with POST to one address, so ordinary HTTP caches do not help. Errors come with status 200 and a list errors in the body; your monitoring must know this.

gRPC runs over HTTP/2, and connections stay open for a long time. A simple load balancer that distributes connections sends all calls to one server. You need distribution per call, in the client or in a proxy that understands HTTP/2.

Browsers cannot speak gRPC directly; they need gRPC-Web and a proxy. And you cannot read a binary message with the naked eye; tools such as grpcurl help.

The field numbers are the contract, not the names. A renamed field is harmless in the binary format, a number used again is a disaster.

## CODE Production example
Loading bikes in batches for GraphQL, with Spring for GraphQL. It is better than a method per station: the framework collects all stations of one level and calls the method once, so 51 queries become 2. The result must contain an entry for each station, even an empty one.
```java
record Station(long id, String name) {}
record Bike(int number, long stationId, String model) {}

interface BikeStore {
    List<Bike> findByStationIds(Collection<Long> stationIds); // one query with IN
}

@Controller
class StationGraph {
    private final BikeStore bikes;

    StationGraph(BikeStore bikes) {
        this.bikes = bikes;
    }

    @BatchMapping
    Map<Station, List<Bike>> bikes(List<Station> stations) {
        List<Long> ids = stations.stream().map(Station::id).toList();
        Map<Long, List<Bike>> byStation = bikes.findByStationIds(ids).stream()
                .collect(Collectors.groupingBy(Bike::stationId));
        return stations.stream().collect(Collectors.toMap(
                station -> station,
                station -> byStation.getOrDefault(station.id(), List.of())));
    }
}
```

## TABLE This or that
| Aspect | REST | GraphQL | gRPC |
| Contract | OpenAPI, optional | Schema, always | Proto file, always |
| Format | Mostly JSON | JSON | Binary |
| HTTP caching | Yes | Hardly | No |
| Browser | Directly | Directly | Only by a proxy |
| Choose when | Public, simple, cacheable | Many screens, related data | Between your own services |

## TEXT Level 4: Architect
Choose per border and not per company. To the outside, REST is the common language that every partner knows. For one or more own apps with many screens, GraphQL can relieve the backend teams, because not each new screen needs a new endpoint. Between services, gRPC brings speed and strict types.

But each style costs: tools, knowledge, monitoring, security rules. For a team of six, one style is enough, and REST is nearly always sufficient.

GraphQL moves work, it does not remove it. Somebody has to look after the common schema. If each team adds its own names, it becomes as confusing as before.

Measure before you choose gRPC for speed. In most requests the database takes the time, not JSON. The strict contract and generated clients are often the better reason.

## TEXT A design decision
The app team waits for new endpoints for each screen. Option one: GraphQL in front of all services. Option two: a backend for frontend with REST that the app team writes itself. Option three: endpoints that return everything.

The team chooses option two. The app has 15 screens and there is only one client; with their own layer, they no longer have to wait for anybody and need no new technology. GraphQL would pay off with several clients with different needs. Option three would make each answer large and slow.

## LIST Common mistakes
- GraphQL as a direct view of the database. Everything can be read. Design the schema and check rights.
- One query per element. 50 stations bring the database to its knees. Load in batches.
- No limit for queries. One client can stop the server. Limit depth and cost.
- gRPC behind a simple load balancer. One server gets everything. Distribute per call.
- Using a field number again. Old clients read nonsense. Mark it as reserved.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is GraphQL? | Client names fields, one address, schema |
| Working | What is the N+1 problem? | Query per element, data loader |
| Advanced | Why does load balancing fail with gRPC? | Long connections, HTTP/2, per call |
| Architect | Which style where? | Outside, apps, inside; cost per style |

## LIST Remember
- REST outside, gRPC inside, GraphQL for many screens.
- GraphQL needs batches and limits.
- Errors in GraphQL come with status 200.
- gRPC: always set a deadline.
- Field numbers are for ever.
- Each additional style costs.

# Questions

## THEORY MEDIUM
What is the N+1 problem in GraphQL, and how do you solve it?
ANSWER: A query asks for a list and something related for each element, for example 50 stations with their bikes. One query loads the stations, and the resolver for bikes then runs 50 times, with one query each: 51 in all. A data loader solves it: it collects the ids during one step, loads all bikes with a single query and distributes them. In Spring, `@BatchMapping` does this.
WHY: The problem also exists with ORMs. In GraphQL it is more hidden, because the client decides which relations are requested.

## THEORY HARD
What rules apply to changing a Protocol Buffers message so that old and new programs understand each other?
ANSWER: In the binary format, only the field number and the kind of value are transferred. So: never change the number of a field and never use one again; removed numbers and names are marked as `reserved`. New fields get new numbers; old programs ignore them, new programs get the default value from old messages. The type may be changed only within compatible groups. Names can be changed as far as the binary format is concerned, but not if JSON is used as well.
WHY: The default value is a trap: 0 can mean "zero" or "not set". If the difference matters, mark the field as `optional`.

## MULTIPLE_CHOICE HARD
After the switch from REST to gRPC, one of four server instances has all the load, the others stand idle. The load balancer distributes TCP connections. Why?
OPTIONS:
( ) gRPC allows only one server
( ) Protocol Buffers messages are too small to be distributed evenly
(*) All calls use one long-lived HTTP/2 connection
( ) The other instances reject binary data
ANSWER: The balancer decides once, when the connection is set up. After that, all calls go the same way. You need distribution per call: in the client or by a proxy that understands HTTP/2.
WHY: With HTTP/1.1 there are many shorter connections, so distributing connections was good enough. In Kubernetes the same thing happens with a normal service.

## CODE_OUTPUT MEDIUM
A data loader collects ids. What does this program print?
```javascript
let queries = 0;
async function loadMany(ids) {
  queries++;
  return ids.map((id) => `bikes of ${id}`);
}

function createLoader(batch) {
  let waiting = [];
  return (id) => new Promise((resolve) => {
    waiting.push({ id, resolve });
    if (waiting.length === 1) {
      queueMicrotask(async () => {
        const group = waiting;
        waiting = [];
        const results = await batch(group.map((entry) => entry.id));
        group.forEach((entry, i) => entry.resolve(results[i]));
      });
    }
  });
}

const load = createLoader(loadMany);
const all = await Promise.all([1, 2, 3].map((id) => load(id)));
console.log(all.length, queries);
```
ANSWER: It prints `3 1`. The three calls take place one directly after the other; the first one plans the query for a moment later. By then all three ids are collected, and a single query answers them.
WHY: The trick is to wait very briefly instead of loading at once. If each call were awaited before the next one, there would be three queries again.

## SCENARIO MEDIUM
A new colleague proposes converting the public partner API from REST to GraphQL, because it is "more flexible". What do you say?
ANSWER: I ask which partner needs more flexibility. Public APIs live on simplicity: every partner can use REST with any tool, answers can be cached, limits per endpoint are easy to explain. With GraphQL, partners could send queries of any size, so we would need limits by cost, and support would become harder. If some partners really need more data in one answer, an option such as `expand` is usually enough. For our own app with many screens, I would look at GraphQL with an open mind.
WHY: Flexibility for the caller means uncertainty for the provider. Inside the house you can cope with that, with 200 partners hardly.

## SCENARIO HARD
Shortly after the start of your public GraphQL API, a single request brings the database to 100 percent. How do you react, and how do you secure the API?
ANSWER: At once: find the caller in the log, block the key or the query, and end the running statements in the database. Then the protection, in layers. A limit for the depth. A cost calculation before execution: each field has a price, lists count times their size, and above a limit the query is refused. Lists always need a limit argument. A budget of cost per caller and minute instead of a number of requests. A time limit per query, also in the database. For our own app only registered queries. Batches against N+1. Finally I measure cost and duration by query name, so that the next one shows up early.
WHY: A limit of 100 requests per minute protects a REST API. In GraphQL, one request can be as expensive as 10,000, so requests are the wrong unit.
