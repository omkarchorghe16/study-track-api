# Topic: REST API and Web Fundamentals

# Lesson

## TEXT Big picture
Whatever you build as a full-stack developer, at some point a request travels over the network: from the browser to your service, from your service to the payment provider, from an app to your interface. All of them speak HTTP. Whoever only knows it through annotations is helpless as soon as something goes wrong: a request that is charged twice, a page that shows old data, an error that arrives as status 200. An interface is also a promise. Others build on it, and changing it later is expensive. This topic explains the protocol itself, how to design an interface that is easy to use and hard to misuse, and how to secure, describe and test it.

## TEXT Level 1: Basics
Think of the counter of a cinema. You say what you want in a fixed form: "two tickets, film 7, please". The person answers with a result: "here you are", "sold out", "I did not understand that" or "our till is broken". These are four different kinds of answer, and you react to each one differently.

An interface is such a counter for programs. The clearer the form and the answers, the fewer questions arise. And if the counter suddenly wants to have the order in a different form, all regular customers stand there helplessly.

## TABLE Key terms
| Term | Meaning | Example |
| HTTP | Protocol of request and response | GET /films/7 |
| Resource | Thing with an address | /films/7 |
| Representation | Its form during transport | JSON |
| Status code | Kind of result | 404 |
| Header | Details about the message | Content-Type |
| Stateless | Each request stands alone | Token in each one |
| Contract | What others rely on | OpenAPI |

## CODE First example
A complete service and its client with nothing but the JDK. The framework does the same for you later, only more conveniently.
```java
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.Map;

public class Main {
    public static void main(String[] args) throws Exception {
        Map<String, String> films = Map.of("7", "{\"id\":7,\"title\":\"Alien\"}");
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/films/", exchange -> {
            String id = exchange.getRequestURI().getPath().substring("/films/".length());
            String film = films.get(id);
            byte[] body = (film != null ? film : "{\"title\":\"Film not found\"}").getBytes();
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(film != null ? 200 : 404, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        String base = "http://localhost:" + server.getAddress().getPort();
        try (HttpClient client = HttpClient.newHttpClient()) {
            for (String id : new String[] {"7", "8"}) {
                var response = client.send(HttpRequest.newBuilder(URI.create(base + "/films/" + id)).build(),
                        BodyHandlers.ofString());
                System.out.println(response.statusCode() + " " + response.body());
            }
        } finally {
            server.stop(0);
        }
        // 200 {"id":7,"title":"Alien"}
        // 404 {"title":"Film not found"}
    }
}
```

## STEPS Level 2: Working knowledge
How an interface comes about:
1. Ask who uses it and for what. An interface for your own page looks different from one for partners.
2. Find the things: films, showings, bookings. They become addresses.
3. Decide per thing what is possible: read, create, change, delete.
4. Write down requests and answers as examples, including the error cases.
5. Let a future user read it before you build it.
6. Describe it with OpenAPI, and check automatically that code and description match.

When something does not work:
7. Look at the raw request with curl -v or in the network tab of the browser.
8. First the status, then the headers, then the body.
9. Ask where the answer comes from: from your code, the framework, a proxy or the browser itself?

## DIAGRAM The way of a request
Browser -> DNS : name to address
Browser -> CDN : TLS connection
CDN -> Gateway : not cached
Gateway -> Service : checked, limited
Service -> Database : reads data
Service -> Browser : status and JSON

## TEXT Level 3: Advanced
HTTP is stateless: the server does not have to remember the previous request. This makes it possible to put ten instances next to each other. Whoever stores a session in the memory of one instance gives up this advantage.

Every network call can fail in three ways: it does not arrive, it is processed but the answer is lost, or it takes too long. For the caller, all three look the same. That is why time limits, repetition and protection against double execution belong in every design, and not only when it has gone wrong for the first time.

The versions of the protocol have the same meaning but a different way of transport. HTTP/1.1 processes one request after the other per connection. HTTP/2 sends many at the same time over one. HTTP/3 uses QUIC over UDP, so that one lost packet does not stop all of them.

REST is a style with rules, not a standard. Most interfaces that call themselves REST use addresses, methods and status codes correctly, but do without links between resources. This is usually sufficient, as long as it is done uniformly.

Alternatives exist: GraphQL if clients need very different parts, gRPC between internal services, messages if nobody is waiting for the answer.

## CODE Production example
A client as it should be: with time limits, limited repetition, and only where repeating is harmless.
```java
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

class FilmClient {
    private static final Set<Integer> WORTH_RETRYING = Set.of(429, 502, 503, 504);
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final URI base;
    private final int maxAttempts;

    FilmClient(URI base, int maxAttempts) { this.base = base; this.maxAttempts = maxAttempts; }

    /** GET may be repeated, since it changes nothing. */
    HttpResponse<String> film(int id) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(base.resolve("/films/" + id))
                .timeout(Duration.ofSeconds(3))
                .header("Accept", "application/json")
                .build();
        for (int attempt = 1; ; attempt++) {
            try {
                HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
                if (!WORTH_RETRYING.contains(response.statusCode()) || attempt == maxAttempts) return response;
            } catch (IOException e) {                       // no connection or timeout
                if (attempt == maxAttempts) throw e;
            }
            long most = 100L << attempt;                    // 200, 400, 800 ms ...
            Thread.sleep(ThreadLocalRandom.current().nextLong(most / 2, most));
        }
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| How does HTTP work? | HTTP basics |
| How do I design addresses and errors? | REST design |
| How do I describe the interface? | API documentation with OpenAPI |
| JSON, XML, versions of the format? | Content negotiation |
| Who may do what? | Authentication and Authorization |
| Why does the browser block my call? | CORS |
| When a different style? | GraphQL basics |
| How do I test that nothing breaks? | API testing |

## TEXT Level 4: Architect
An interface is harder to change than the code behind it. So the most important question is: what will we certainly be able to keep? Promise little, and add to it. Removing something takes months, since you have to find and convince everybody who uses it.

Uniformity beats perfection. Ten services with the same errors, the same paging and the same authentication are easy to use, even if one or the other rule could be better. Lay the rules down in writing, and check them automatically.

Decide which interfaces are public. For internal ones between two parts of a team, less effort is justified. As soon as somebody you do not know uses it, the rules of a product apply.

## TEXT A design decision
A cinema chain wants to connect its website, an app and three partners. Option one: one interface for all. Option two: a general one for partners, and one tailored to the pages of website and app. Option three: GraphQL for everybody.

Partners need stability, while the app needs something new every two weeks. The team chooses option two: the public one changes rarely and has versions, the tailored one belongs to the front-end team and may change at any time.

## LIST Common mistakes
- Error with status 200. Clients do not notice it. Correct status.
- No time limit for calls. Threads hang. Always set one.
- Repeating blindly. Charged twice. Only if it is harmless.
- State in the memory of an instance. Does not scale. Token or shared store.
- Interface mirrors the tables. Cannot be changed. Design for the user.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What happens after entering an address? | DNS, TLS, request, answer |
| Working | How do you design an interface? | Resources, errors, examples |
| Advanced | What can fail in a call? | Lost answer, timeout, repetition |
| Architect | One interface for all clients? | Stability, tailored, owner |

## LIST Remember
- An interface is a promise.
- The status says what happened.
- Every call can fail.
- Uniform beats perfect.
- Look at the raw request.

# Subtopic: HTTP basics

# Lesson

## TEXT Big picture
HTTP is a text-based conversation with fixed rules: a request, an answer, done. The rules are over 30 years old and so well thought out that browsers, proxies, caches and load balancers all over the world understand them without knowing your application. Whoever keeps to them gets a lot for free: a CDN stores answers, a load balancer repeats failed requests, a browser saves unnecessary downloads. Whoever ignores them fights against the infrastructure. This group covers the three parts that you meet every day: what methods and status codes promise, what headers can control, and how encryption protects the connection.

## TEXT Level 1: Basics
Think of a letter with a form on the envelope. On the envelope it says what should happen and to whom it is addressed: method and address. There are also notes for the postal service: "fragile", "reply in English". These are the headers. Inside is the content.

The postal service only reads the envelope. It does not open the letter, but it can do a lot by means of the notes: store it, forward it, or return it.

## TABLE Key terms
| Term | Meaning | Example |
| Request line | Method, address, version | GET /films HTTP/1.1 |
| Response line | Version and status | HTTP/1.1 200 OK |
| Header | Name and value | Accept: application/json |
| Body | Content | JSON |
| Keep-alive | Connection stays open | Several requests |
| Proxy | Station in between | CDN, gateway |

## CODE First example
A request and its answer as they travel over the line. The empty line separates headers and content.
```http
POST /bookings HTTP/1.1
Host: api.cinema.example
Content-Type: application/json
Accept: application/json
Authorization: Bearer eyJhbGciOi...

{"showing": 12, "seats": 2}

HTTP/1.1 201 Created
Location: /bookings/501
Content-Type: application/json
Cache-Control: no-store

{"id": 501, "showing": 12, "seats": 2, "status": "RESERVED"}
```

## STEPS Level 2: Working knowledge
What the parts of a request are for:
1. Path: which thing. /bookings/501.
2. Query: filter, sorting, page. ?status=PAID&limit=20.
3. Header: details about the message and the caller. Token, format, language.
4. Body: the data themselves, with POST, PUT and PATCH.

What does not belong where:
5. Secrets never in the address. It is in logs, in the browser history and in the referrer.
6. No body with GET. Many stations throw it away.

Tools:
7. curl -v shows both directions completely.
8. curl -i shows the headers of the answer.
9. In the browser: network tab, "copy as cURL" makes a request repeatable.
10. For the duration: curl with -w and time_connect, time_starttransfer and time_total shows where time is lost.

## DIAGRAM Structure of a message
Request -> Method and path : first line
Request -> Request headers : details
Request -> Request body : optional
Response -> Status line : first line
Response -> Response headers : details
Response -> Response body : optional
Request -> Response : exactly one

## TEXT Level 3: Advanced
Opening a connection costs time: one round trip for TCP, one for TLS 1.3, and the name lookup before it. With 100 ms to the other side, 200 to 300 ms pass before the first byte. This is why connections are reused. In Java, create one HttpClient and use it everywhere, not one per call.

HTTP/2 divides messages into small parts and mixes many requests on one connection. The six parallel connections of the browser and tricks such as combining files are then no longer necessary. If a TCP packet is lost, however, all have to wait. HTTP/3 solves this with QUIC, which treats each stream on its own. Java's HttpClient supports it from version 26.

Headers are not case-sensitive, and in HTTP/2 they are always written in lower case. A proxy may combine several with the same name.

Behind a load balancer, your service sees its address and not that of the client. X-Forwarded-For and X-Forwarded-Proto contain the original. Trust them only if they come from your own proxy, as anybody can send them. In Spring Boot: server.forward-headers-strategy.

Chunked transfer sends an answer whose length is not yet known, for example an export. If an error occurs in the middle, the status 200 has already been sent.

## CODE Production example
What a proxy sees: one connection, two requests one after the other. This small server reads raw HTTP and shows that there is no magic behind it.
```java
import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

class RawHttpServer implements Closeable {
    private final ServerSocket serverSocket;

    RawHttpServer() throws IOException {
        serverSocket = new ServerSocket(0);
        Thread.ofVirtual().start(() -> {
            while (!serverSocket.isClosed()) {
                try {
                    Socket socket = serverSocket.accept();
                    Thread.ofVirtual().start(() -> serve(socket));
                } catch (IOException e) { return; }
            }
        });
    }

    int port() { return serverSocket.getLocalPort(); }

    private void serve(Socket socket) {
        try (socket) {
            var in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.ISO_8859_1));
            var out = socket.getOutputStream();
            int number = 0;
            String requestLine;
            while ((requestLine = in.readLine()) != null) {         // keep-alive: next request, same connection
                String header;
                while (!(header = in.readLine()).isEmpty()) { /* a real server evaluates the headers */ }
                String body = "request " + ++number + " on this connection: " + requestLine;
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                out.write(("HTTP/1.1 200 OK\r\nContent-Type: text/plain\r\nContent-Length: " + bytes.length
                        + "\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1));
                out.write(bytes);
                out.flush();
            }
        } catch (IOException e) { /* client has closed the connection */ }
    }

    @Override public void close() throws IOException { serverSocket.close(); }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| PUT or PATCH? 400 or 422? | Methods and status codes |
| Why do I see old data? | Headers and caching |
| How is the connection protected? | HTTPS and TLS |
| May I repeat the request? | REST design, Idempotency |
| JSON or XML? | Content negotiation |

## TEXT Level 4: Architect
Use the abilities of the protocol before you build your own. Compression, caching, conditional requests, partial downloads and content negotiation are all there, and every station on the way understands them.

Count the round trips. A page that needs ten calls one after the other takes a second with 100 ms per call, no matter how fast your server is. Fewer calls, parallel calls, or a server closer to the user help more than faster code.

Define time limits along the whole chain: each station must give up a little earlier than the one in front of it. Otherwise the user has long gone while three services continue to calculate.

## TEXT A design decision
Users in India complain that the page is slow, while in Frankfurt, where the servers are, it is fast. Option one: optimise the code. Option two: a CDN in front. Option three: a second location in India.

A measurement shows 40 ms of calculation and 600 ms of travel. Option one is therefore useless. A second location needs replicated data. The team chooses option two: the TLS connection ends close to the user, pictures and the programme come from there, and only bookings travel to Frankfurt.

## LIST Common mistakes
- A new HttpClient per call. New connection each time. One for all.
- Token in the address. Ends up in logs. Header.
- Trusting X-Forwarded-For. Can be forged. Only from own proxy.
- Body with GET. Is lost. Query or POST.
- Time limits longer inside than outside. Work for nobody. Decreasing.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does a request consist of? | Line, headers, body |
| Working | How do you examine a request? | curl -v, network tab |
| Advanced | What do HTTP/2 and 3 change? | Multiplexing, QUIC |
| Architect | Why is it slow far away? | Round trips, CDN |

## LIST Remember
- One request, one answer.
- The envelope is read by everybody.
- Reuse connections.
- Count round trips.
- Secrets not in the address.

# Subtopic: HTTP basics › Methods and status codes

# Lesson

## TEXT Big picture
A method says what the caller intends, and a status code says what became of it. Both together form a common language that not only your client understands: a proxy repeats a GET but not a POST, a cache stores a 200 but not a 500, and monitoring counts everything beginning with 5 as your error. If a service answers a failed booking with "200 OK" and a text about the error, all of this is misled. This lesson shows what the methods promise, how to choose the right code in doubtful cases, and why the boundary between 4xx and 5xx decides who is woken up at night.

## TEXT Level 1: Basics
Methods are verbs at the counter: show me (GET), take this new thing (POST), replace it completely by this (PUT), change this part (PATCH), throw it away (DELETE).

The first digit of the answer states who has to act. 2: done. 3: look somewhere else. 4: you made a mistake, change something. 5: we made a mistake, try again later. If you only remember these four, you already understand most answers.

## TABLE Key terms
| Term | Meaning | Example |
| Safe | Changes nothing | GET, HEAD |
| Idempotent | Twice is the same as once | PUT, DELETE |
| 201 | Created, with Location | New booking |
| 202 | Accepted, still running | Export |
| 409 | Conflict with the state | Seat taken |
| 422 | Readable, but not valid | Seats = -1 |
| 429 | Too many requests | Retry-After |

## CODE First example
From the result of the business logic to the status code. The compiler ensures that no case is forgotten.
```java
sealed interface BookingResult permits Booked, SoldOut, ShowingUnknown, InvalidSeats {}
record Booked(long id) implements BookingResult {}
record SoldOut(int free) implements BookingResult {}
record ShowingUnknown() implements BookingResult {}
record InvalidSeats(int seats) implements BookingResult {}

class StatusCodes {
    static int of(BookingResult result) {
        return switch (result) {
            case Booked booked -> 201;                  // plus Location: /bookings/{id}
            case SoldOut soldOut -> 409;                // request is fine, state is not
            case ShowingUnknown unknown -> 404;
            case InvalidSeats invalid -> 422;           // readable, but breaks a rule
        };
    }
}
```

## STEPS Level 2: Working knowledge
Choosing the method:
1. Read: GET. Never with a side effect.
2. Create, the server assigns the address: POST to the collection.
3. Create or replace completely, the client knows the address: PUT.
4. Change single fields: PATCH.
5. Remove: DELETE.
6. An action that is not one of these: POST to a noun, for example POST /bookings/501/cancellation.

Choosing the status, in this order:
7. Request not readable: 400. Not logged in: 401. Not permitted: 403.
8. Thing does not exist: 404. Method not possible here: 405.
9. Contradicts the present state: 409. Breaks a rule of the content: 422 or 400, but uniformly.
10. Own error: 500. Partner does not answer: 502 or 504. Overloaded: 503 with Retry-After.
11. Success with content 200, created 201, without content 204.

## DIAGRAM Finding the status code
Request -> Readable : check the form
Readable -> 400 : no
Readable -> Logged in : yes
Logged in -> 401 : no
Logged in -> Exists and allowed : yes
Exists and allowed -> 404 or 403 : no
Exists and allowed -> Fits the state : yes
Fits the state -> 409 or 422 : no
Fits the state -> 200 or 201 : yes

## TEXT Level 3: Advanced
404 instead of 403: if somebody may not know that a thing exists, answer with 404. Otherwise, by trying out numbers, they learn which ones exist. This applies to foreign bookings, for example.

Redirects: 301 and 308 are permanent and are remembered by browsers, sometimes for a very long time. 302 and 307 are temporary. With 301 and 302, browsers turn a POST into a GET, with 307 and 308 the method remains. 303 deliberately says: get the result with GET over there.

DELETE of something that has already gone: 204 or 404? Both are defensible. The state is the same, so the method remains idempotent even if the answer differs. Choose one and stay with it.

PATCH has two formats. JSON Merge Patch sends the changed fields, and null means delete. JSON Patch sends a list of operations, which is more precise and more laborious. PATCH is not idempotent by definition: "add one" gives something different each time.

HEAD delivers the headers of a GET without the content, for example for the size of a file. OPTIONS states what is possible, and is used by browsers for CORS.

202 is honest with long tasks: accepted but not finished. The answer contains an address at which progress can be queried.

If a partner system fails, 500 is misleading. 502 says: the other side answered incorrectly. 504: it did not answer in time.

## CODE Production example
A long task with 202 and progress. The client does not have to keep a connection open for minutes.
```java
import java.util.*;
import java.util.concurrent.*;

record Answer(int status, Map<String, String> headers, String body) {}

class ExportEndpoint {
    private enum State { RUNNING, DONE, FAILED }
    private record Job(State state, String result) {}

    private final Map<String, Job> jobs = new ConcurrentHashMap<>();
    private final Executor executor;

    ExportEndpoint(Executor executor) { this.executor = executor; }

    /** POST /exports */
    Answer start(Callable<String> work) {
        String id = UUID.randomUUID().toString();
        jobs.put(id, new Job(State.RUNNING, null));
        executor.execute(() -> {
            try {
                jobs.put(id, new Job(State.DONE, work.call()));
            } catch (Exception e) {
                jobs.put(id, new Job(State.FAILED, "export failed"));
            }
        });
        return new Answer(202, Map.of("Location", "/exports/" + id, "Retry-After", "2"), "");
    }

    /** GET /exports/{id}: the query itself succeeds, even if the export has failed. */
    Answer progress(String id) {
        Job job = jobs.get(id);
        if (job == null) return new Answer(404, Map.of(), "");
        return switch (job.state()) {
            case RUNNING -> new Answer(200, Map.of("Retry-After", "2"), "{\"state\":\"RUNNING\"}");
            case FAILED -> new Answer(200, Map.of(), "{\"state\":\"FAILED\",\"reason\":\"" + job.result() + "\"}");
            case DONE -> new Answer(303, Map.of("Location", "/files/" + job.result()), "");
        };
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Client chooses the id | PUT | Repeatable |
| Server chooses the id | POST with 201 | Location states it |
| JSON is broken | 400 | Not readable |
| Seat has just been taken | 409 | State, not form |
| Foreign booking queried | 404 | Do not reveal existence |
| Planned maintenance | 503 with Retry-After | Clients wait |

## TEXT Level 4: Architect
The boundary between 4xx and 5xx controls alarms and repetition. If a wrong input leads to 500, somebody is woken up at night for nothing, and clients repeat a request that can never succeed. If a real error is reported as 400, nobody notices it.

Agree on a short list of about twelve codes for the whole company. The rest confuses more than it helps. More precise reasons belong in the body as a stable identifier, for example "seat-taken".

Consider what stations on the way make of it. A gateway may turn a slow answer into 504 although your service still finishes the work. The client then does not know whether it was booked. This is why idempotency is so important.

## TEXT A design decision
When booking, three seats are requested and only two are free. Option one: 200 with "success": false. Option two: 409 with the number of free seats. Option three: 200, and two are booked.

Option one is overlooked by clients and monitoring. Option three books something that nobody wanted. The team chooses option two: the body contains the identifier not-enough-seats and the number 2, so that the page can make a suggestion.

## LIST Common mistakes
- 200 with an error in the body. Nobody notices. Correct code.
- GET that changes something. Crawlers trigger it. POST.
- 500 for wrong input. False alarm. 4xx.
- 401 instead of 403. Endless login loop. Distinguish them.
- 201 without Location. Client has to search. Send it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | PUT or POST? | Who knows the address |
| Working | 409 or 422? | State or content |
| Advanced | 302, 303, 307, 308? | Method kept, permanent |
| Architect | Why does the class of the code matter? | Alarm, repetition, proxies |

## LIST Remember
- The first digit says who acts.
- GET changes nothing.
- 4xx: do not repeat unchanged.
- 5xx: our error.
- A short, uniform list.

# Questions

## MULTIPLE_CHOICE MEDIUM
A client sends `{"seats": "two"}` to an endpoint that expects a number. Another sends `{"seats": -2}`. Which answers are the most suitable?
OPTIONS:
( ) 500 for both, as the processing fails
(*) 400 for the first (cannot be converted), 422 or 400 for the second (readable, but breaks a rule)
( ) 404 for both, as there are no such seats
( ) 409 for both, as they contradict the server
ANSWER: The first cannot be mapped to the expected type at all. The second is well-formed, but its content is not permitted.
WHY: Many interfaces use 400 for both, as Spring does by default. This is fine as long as it is uniform and the body names the field. What would be wrong is 500, because the client made the mistake and repeating does not help.

## CODE_OUTPUT HARD
A client follows redirects as browsers do. It sends `POST /old` with a body. Which method arrives at `/new`?
```java
public class Main {
    static String methodAfterRedirect(String method, int status) {
        return switch (status) {
            case 303 -> method.equals("HEAD") ? "HEAD" : "GET";
            case 301, 302 -> method.equals("POST") ? "GET" : method;
            case 307, 308 -> method;
            default -> throw new IllegalArgumentException("no redirect: " + status);
        };
    }

    public static void main(String[] args) {
        for (int status : new int[] {301, 302, 303, 307, 308}) {
            System.out.print(status + "=" + methodAfterRedirect("POST", status) + " ");
        }
        System.out.println(methodAfterRedirect("PUT", 302));
    }
}
```
ANSWER: `301=GET 302=GET 303=GET 307=POST 308=POST PUT`. With 301 and 302, browsers change a POST into a GET for historical reasons and lose the body. 307 and 308 were introduced so that the method is retained.
WHY: A typical error: an address changes from `http` to `https` with 301, and suddenly POST calls arrive as GET with an empty body. For interfaces, 308 is right for permanent moves, and it is even better if the client uses the right address.

## THEORY HARD
A `DELETE /bookings/7` is sent twice. The first answers with 204, the second with 404. Is `DELETE` then idempotent at all?
ANSWER: Yes. Idempotent refers to the effect on the server and not to the answer: after both requests, booking 7 does not exist. The different status merely reports what was found.
WHY: For a client that repeats after a timeout, the 404 is not an error but means "it is gone". Some interfaces always answer with 204 to make this easier. What would not be idempotent: a `DELETE /queue/first` that removes a different element each time.

## CODING MEDIUM
Write a method that decides from method, status and the presence of an idempotency key whether a client may repeat a request automatically. Status 0 stands for "no answer" (connection broken or timeout).
ANSWER: The request must be harmless when repeated (idempotent method or key), and the reason must be temporary: no answer, 429, 502, 503 or 504.
WHY: 500 is deliberately missing, as it is usually a permanent programming error; some clients repeat it once. 408 and 425 could be added. With 429 and 503, `Retry-After` must be observed.
EXAMPLE:
```java
class RetryRule {
    private static final Set<String> IDEMPOTENT = Set.of("GET", "HEAD", "OPTIONS", "PUT", "DELETE");
    private static final Set<Integer> TEMPORARY = Set.of(0, 429, 502, 503, 504);

    static boolean mayRetry(String method, int status, boolean hasIdempotencyKey) {
        boolean harmless = hasIdempotencyKey || IDEMPOTENT.contains(method);
        return harmless && TEMPORARY.contains(status);
    }
}
```

## THEORY MEDIUM
What is the difference between `PUT` and `PATCH`, and what happens with each if a field is missing from the body?
ANSWER: `PUT` replaces the thing completely: whatever is missing is empty afterwards or has its default. `PATCH` changes only what is sent: whatever is missing stays as it is. With JSON Merge Patch, `null` means "remove this field".
WHY: In practice, many `PUT` endpoints are implemented like `PATCH`, which leads to surprises. In Java, "missing" and "null" both become `null` in a record, so PATCH needs special handling, for example a `JsonNode` or `Optional` fields. Often a specific action such as `PUT /customers/7/address` is clearer.

## SCENARIO HARD
Every night, 200 alarms arrive because of "500 Internal Server Error". An analysis shows that nearly all come from a partner who sends dates in the wrong format. At the same time, a real failure was overlooked last week. What do you change?
ANSWER: The class of the code is wrong, and so alarms have lost their meaning.
- Wrong input must lead to 400 with a clear message that names the field and the expected format. In Spring: handle `HttpMessageNotReadableException` and validation errors in one place, or use the defaults.
- Search the logs of a month for the most frequent exceptions behind 500, and assign each one: input, state or real error.
- Alarm only for the share of 5xx in all requests, for example over 1 percent for 5 minutes, and not for single ones.
- Watch 4xx separately, without waking anybody up: a sudden rise can indicate an error of your own, such as a rule that has become too strict.
- Inform the partner and send them an example.
- A test per endpoint: broken JSON, missing field and wrong type must never lead to 500.
WHY: Alarms that mean nothing are dangerous: people get used to ignoring them. A correct status code is therefore not a matter of style but part of operation.

# Subtopic: HTTP basics › Headers and caching

# Lesson

## TEXT Big picture
The fastest request is the one that is not sent. HTTP has a complete system for this: the server says how long an answer may be used, and the client asks later whether it is still valid instead of loading everything again. Used correctly, it takes 90 percent of the load off a server, without any code. Used incorrectly, customers see last week's prices, or, worse, the account page of somebody else. This lesson shows the most important headers, the difference between fresh and checked, how ETags also prevent overwriting, and a simple rule for which answer gets which header.

## TEXT Level 1: Basics
Think of milk in the fridge. As long as the date has not passed, you drink it without asking: this is max-age. Once it has passed, you do not throw it away at once but smell it: is it still good? If so, you keep it. This is asking with an ETag.

And there are things that you do not put into the shared fridge of the office but into your own: these are private answers.

## TABLE Key terms
| Term | Meaning | Example |
| max-age | Fresh for n seconds | max-age=60 |
| no-cache | Store, but always ask | HTML page |
| no-store | Do not store at all | Account data |
| private | Only in the browser | Own bookings |
| ETag | Fingerprint of the content | "a1b2" |
| 304 | Unchanged, no content | Saves transfer |
| Vary | Depends on this header | Vary: Accept |

## CODE First example
The second request asks with the fingerprint, and the answer comes without content.
```http
GET /films/7 HTTP/1.1

HTTP/1.1 200 OK
Cache-Control: max-age=60
ETag: "v3"
Content-Type: application/json

{"id": 7, "title": "Alien"}

GET /films/7 HTTP/1.1
If-None-Match: "v3"

HTTP/1.1 304 Not Modified
Cache-Control: max-age=60
ETag: "v3"
```

## STEPS Level 2: Working knowledge
Which answer gets what?
1. Files with a hash in the name, such as main.4f3a.js: public, max-age=31536000, immutable. They never change.
2. The HTML page that refers to them: no-cache. So new versions take effect at once.
3. Public data that may be a little old: public, max-age=60.
4. Personal data: private, no-cache, or no-store if they are sensitive.
5. Errors and answers to POST: no-store.

ETag:
6. The server calculates a fingerprint or uses the version of the record.
7. Reading: If-None-Match. If it matches, 304.
8. Writing: If-Match. If it no longer matches, 412. This prevents overwriting changes by others.

In Spring:
9. ResponseEntity.ok().cacheControl(...).eTag(...).
10. ShallowEtagHeaderFilter calculates it from the finished answer: this saves transfer but not work.
11. Spring Security sets no-store by default. Whoever wants caching must set the header explicitly.

## DIAGRAM Fresh, check, load
Client -> Own copy : exists
Own copy -> Use it : still fresh
Own copy -> Ask server : too old
Ask server -> 304 unchanged : ETag matches
Ask server -> 200 new content : has changed
304 unchanged -> Use it : fresh again

## TEXT Level 3: Advanced
no-cache is the most misunderstood name in HTTP. It does not forbid storing but only using without asking. Forbidden is no-store.

Without any header, caches may guess, often a tenth of the age of the file. So always send Cache-Control, even if it is to forbid.

s-maxage applies only to shared caches such as a CDN and overrides max-age there. So the CDN can keep something for an hour that the browser asks about every minute. A CDN can be emptied, a browser cannot: whatever you have sent out with max-age of one year can no longer be recalled.

stale-while-revalidate permits delivering the old answer while a new one is being fetched in the background. Nobody waits, and the content is only slightly too old.

Vary names the request headers on which the answer depends. If it is missing, a user may get an answer in another language or format. Vary: Cookie or Authorization makes shared caching practically impossible.

Strong ETags mean identical byte for byte, weak ones with W/ mean the same in content. If a proxy compresses the answer, it turns a strong into a weak one. If-Match needs strong ones, so a comparison may then fail unexpectedly.

The most expensive error: a personal answer without private in a shared cache. The next user sees someone else's data.

## CODE Production example
Reading and writing with ETag: 304 saves transfer, 412 prevents lost changes, 428 demands the condition.
```java
import java.util.Optional;

record Film(int id, String title, int version) {
    String etag() { return "\"" + id + "-" + version + "\""; }
}
record HttpAnswer(int status, String etag, String cacheControl, String body) {}

class FilmResource {
    private Film film = new Film(7, "Alien", 1);

    synchronized HttpAnswer get(Optional<String> ifNoneMatch) {
        boolean unchanged = ifNoneMatch.map(value -> value.equals("*") || matches(value)).orElse(false);
        return unchanged
                ? new HttpAnswer(304, film.etag(), "private, no-cache", "")
                : new HttpAnswer(200, film.etag(), "private, no-cache", film.title());
    }

    synchronized HttpAnswer rename(Optional<String> ifMatch, String title) {
        if (ifMatch.isEmpty()) return new HttpAnswer(428, film.etag(), "no-store", "If-Match is required");
        if (!matches(ifMatch.get())) return new HttpAnswer(412, film.etag(), "no-store", "changed in the meantime");
        film = new Film(film.id(), title, film.version() + 1);
        return new HttpAnswer(200, film.etag(), "no-store", film.title());
    }

    /** The header may contain several values, and W/ marks weak ones. */
    private boolean matches(String header) {
        for (String value : header.split(",")) {
            if (value.strip().replaceFirst("^W/", "").equals(film.etag())) return true;
        }
        return false;
    }
}
```

## TABLE This or that
| Answer | Cache-Control | Reason |
| main.4f3a.js | public, max-age=31536000, immutable | Name changes with content |
| index.html | no-cache | Must refer to new files |
| Programme of the week | public, max-age=60 | A minute late is fine |
| My bookings | private, no-cache | Only for this person |
| Payment data | no-store | Nowhere on a disk |
| Error answer | no-store | Must not stick |

## TEXT Level 4: Architect
Set caching where it saves the most: first in the browser, then in the CDN, then in the service, and last in front of the database. Each level further out saves more and is harder to correct.

A default for the whole company protects: no-store for everything under /api, and exceptions deliberately. The opposite, caching by default, leads sooner or later to an incident with personal data.

Watch the rate of hits in the CDN. If it falls, somebody has probably added a parameter or a cookie that makes every address unique.

## TEXT A design decision
After each release, some users see a white page until they clear their browser. Option one: tell users how to do that. Option two: no-store for everything. Option three: hash in the file names, long lifetime for these, no-cache for index.html.

The cause: the old index.html is in the cache and refers to files that no longer exist. Option two makes every visit slow. The team chooses option three and keeps the files of the last release on the server for a week, for pages that are still open.

## LIST Common mistakes
- Confusing no-cache with no-store. Data on the disk. no-store.
- Personal answer without private. Others see it. private.
- Long max-age without a hash. Old version sticks. Hash in the name.
- No Vary. Wrong language or format. State it.
- No header at all. Cache guesses. Always set one.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does max-age do? | Use without asking |
| Working | no-cache or no-store? | Ask, do not store |
| Advanced | What can an ETag do when writing? | If-Match, 412 |
| Architect | How do you cache a front end? | Hash, index.html, CDN |

## LIST Remember
- Fresh: do not ask. Old: ask.
- no-store for sensitive data.
- private for personal data.
- What is sent out cannot be recalled.
- If-Match prevents overwriting.

# Questions

## THEORY MEDIUM
Explain the difference between `Cache-Control: no-cache`, `no-store` and `max-age=0, must-revalidate`. Which one do you use for a page with account balances?
ANSWER: `no-cache`: the answer may be stored, but must be checked with the server before each use. `no-store`: it may not be stored anywhere. `max-age=0, must-revalidate`: immediately too old, and must be checked, so practically the same as `no-cache`. For account balances: `no-store`.
WHY: With `no-cache`, the data is still on the disk of the browser, for example on a shared computer. `no-store` also prevents the page from being displayed from the memory with "back" after logging out in most cases.

## CODE_OUTPUT MEDIUM
What is printed? The method decides whether a stored answer may still be used without asking.
```java
public class Main {
    static String decide(int ageSeconds, Integer maxAge, Integer staleWhileRevalidate, boolean noCache) {
        if (noCache || maxAge == null) return "ask";
        if (ageSeconds < maxAge) return "use";
        if (staleWhileRevalidate != null && ageSeconds < maxAge + staleWhileRevalidate) return "use+refresh";
        return "ask";
    }

    public static void main(String[] args) {
        System.out.println(decide(30, 60, null, false) + " " + decide(60, 60, null, false) + " "
                + decide(80, 60, 30, false) + " " + decide(90, 60, 30, false) + " " + decide(1, 60, null, true));
    }
}
```
ANSWER: `use ask use+refresh ask ask`. At exactly 60 seconds, the answer is no longer fresh. With 80, it is still in the additional window of 30 seconds; with 90, it is no longer. `no-cache` always forces a query.
WHY: `stale-while-revalidate` is the best compromise for much-visited pages: nobody has to wait, and at most one refresh takes place in the background.

## MULTIPLE_CHOICE HARD
An endpoint returns the programme in German or English, depending on `Accept-Language`. It sends `Cache-Control: public, max-age=300`. Behind a CDN, English users sometimes see German texts. What is missing?
OPTIONS:
( ) An `ETag`, so that the CDN recognises the language
( ) `Content-Language: en`
(*) `Vary: Accept-Language`, so that the CDN stores one answer per language
( ) `private` instead of `public`
ANSWER: Without `Vary`, the address alone is the key. The first answer is delivered to everybody.
WHY: Browsers send very different values in `Accept-Language`, so the number of variants grows, and the hit rate falls. For public pages, the language in the address (`/en/programme`) is usually the better solution. `private` would solve it too, but would give up the CDN.

## CODING HARD
Write a method that evaluates `If-None-Match` according to the rules: `*` matches always, several values are separated by commas, weak and strong ETags count as equal here. The value itself may contain a comma.
ANSWER: A regular expression finds complete ETags in quotation marks instead of splitting at commas. The prefix `W/` is ignored (weak comparison).
WHY: Splitting at commas is right in most cases but fails with an ETag such as `"a,b"`. For `If-Match`, on the other hand, the strong comparison applies: weak ones never match there. Frameworks handle this, in Spring `ServletWebRequest.checkNotModified`.
EXAMPLE:
```java
import java.util.regex.Matcher;
import java.util.regex.Pattern;

class ETags {
    private static final Pattern ETAG = Pattern.compile("(?:W/)?(\"[^\"]*\")");

    /** True if the client already has the current version, so that 304 can be sent. */
    static boolean noneMatchHit(String header, String currentEtag) {
        if (header == null) return false;
        if (header.strip().equals("*")) return true;
        String current = opaque(currentEtag);
        Matcher matcher = ETAG.matcher(header);
        while (matcher.find()) {
            if (matcher.group(1).equals(current)) return true;
        }
        return false;
    }

    private static String opaque(String etag) { return etag.startsWith("W/") ? etag.substring(2) : etag; }
}
```

## SCENARIO HARD
A customer reports that after opening "My bookings", they saw the name and bookings of somebody else. The application is behind a CDN, which was recently configured to "cache everything for 5 minutes". What do you do, in which order?
ANSWER: This is a data protection incident, so first stop, then clarify.
- Immediately: switch off caching for these paths in the CDN and empty it completely.
- Secure the logs: which addresses with personal data were delivered from the cache, to whom and when? Inform the data protection officer; reporting periods apply (72 hours under the GDPR).
- Cause: the CDN setting overrode or replaced the missing headers. The key of the cache was only the address, not the user.
- In the service: `Cache-Control: no-store` as the default for everything under `/api`, and `private` for personal data. Public answers get `public` explicitly.
- In the CDN: only store what the server explicitly permits, and never requests with `Authorization` or session cookies.
- An automatic test: call the page as user A, then as user B through the CDN, and check that the contents differ and the header is right.
WHY: "Cache everything" is safe for static pages and dangerous for applications. A protective default on the server would have prevented the damage in most CDNs.

# Subtopic: HTTP basics › HTTPS and TLS

# Lesson

## TEXT Big picture
Between a browser and a server there are often ten or more stations: Wi-Fi in a café, providers, exchange points. Without encryption, each of them could read passwords and change pages. TLS prevents this, and HTTPS is simply HTTP through a TLS connection. Today it is the standard, free of charge and mostly automatic. Developers nevertheless meet it regularly, usually as an error: "PKIX path building failed", an expired certificate at the weekend, a test server that nobody trusts. This lesson explains what a certificate proves, what happens when a connection is established, and how to solve the usual problems without switching off security.

## TEXT Level 1: Basics
Think of a conversation in a room full of people. First you want to be sure that the other person is who they say they are: they show an identity card issued by an authority that you trust. This is the certificate.

Then the two of you agree on a secret language that nobody else in the room understands, although everybody hears you agreeing on it. That this is possible is due to a mathematical trick, the key exchange. From then on, you only speak in this language.

## TABLE Key terms
| Term | Meaning | Example |
| Certificate | Name and public key, signed | For cinema.example |
| Certificate authority | Signs certificates | Let's Encrypt |
| Chain | From the server to the root | Leaf, intermediate, root |
| Truststore | Whom do I trust? | cacerts in the JDK |
| Keystore | Who am I? | Own key and certificate |
| Handshake | Establishing the connection | One round trip |
| mTLS | Both sides show a certificate | Between services |

## CODE First example
Look at what a server presents and how long it is still valid. This works with any host.
```bash
# who issued it, for which names, until when
openssl s_client -connect example.com:443 -servername example.com </dev/null 2>/dev/null \
  | openssl x509 -noout -issuer -subject -enddate -ext subjectAltName

# the whole chain: is the intermediate certificate being sent?
openssl s_client -connect example.com:443 -servername example.com -showcerts </dev/null

# which protocol and cipher were chosen
curl -sv https://example.com/ -o /dev/null 2>&1 | grep -i "SSL connection"
```

## STEPS Level 2: Working knowledge
What happens when connecting (TLS 1.3):
1. The client sends its half of the key exchange, the possible ciphers and the name of the server.
2. The server answers with its half, its certificate and a signature.
3. The client checks: is the chain signed up to a trusted root? Does the name match? Is it still valid?
4. Both calculate the same key. From here on, everything is encrypted.

Usual errors in Java:
5. PKIX path building failed: the issuer is not in the truststore, or the server does not send its intermediate certificate.
6. No subject alternative names matching: the certificate is for a different name.
7. certificate expired: renew it, and automate this.
8. handshake_failure: no common version or cipher.

Solving it properly:
9. Company authority: import its root into a truststore or, in Spring Boot, use an SSL bundle.
10. Never switch off the check, not even "only for the test". Such code ends up in production.

## DIAGRAM Establishing a connection with TLS 1.3
Client -> Client hello : key half, name
Client hello -> Server : arrives
Server -> Certificate and signature : its key half
Certificate and signature -> Checks by client : chain, name, date
Checks by client -> Encrypted data : common key

## TEXT Level 3: Advanced
Two kinds of cryptography work together. Asymmetric with a pair of keys for identity and agreement, since no common secret exists yet. Symmetric for the data, since it is about a thousand times faster.

Forward secrecy: for every connection, a new, temporary key is agreed. If somebody records everything today and steals the private key of the server in a year, they still cannot read it. With TLS 1.3, this is always so.

TLS 1.3 needs one round trip instead of two. When returning, zero is possible (0-RTT), but these data can be replayed by an attacker. So only for harmless GETs.

The name of the server is sent in plain text at the beginning (SNI), so that one address can serve many names. Who reads along learns the host but not the path or the content.

Certificates are becoming shorter-lived: since March 2026, new public ones are valid for at most 200 days, from 2027 for 100 and from 2029 for 47. Renewing by hand is therefore no longer practicable. The ACME protocol automates it, for example with cert-manager in Kubernetes.

HSTS tells the browser to use only HTTPS for this host from now on. This prevents an attacker from holding a user on the unencrypted version. Begin with a short period, as it cannot be taken back quickly.

TLS often ends at the load balancer. Behind it, traffic is unencrypted unless you encrypt again. In networks that others can access, do so.

## CODE Production example
Trust a company authority in addition to the usual ones, without switching off any check. Spring Boot does the same with spring.ssl.bundle.
```java
import java.io.InputStream;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import javax.net.ssl.*;

class CompanyTls {
    /** The default authorities of the JDK plus the certificate from a PEM file. */
    static SSLContext trusting(Path pemFile) throws Exception {
        KeyStore trusted = KeyStore.getInstance(KeyStore.getDefaultType());
        trusted.load(null, null);
        var defaults = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        defaults.init((KeyStore) null);                                    // null: cacerts of the JDK
        int number = 0;
        for (TrustManager manager : defaults.getTrustManagers()) {
            for (X509Certificate root : ((X509TrustManager) manager).getAcceptedIssuers()) {
                trusted.setCertificateEntry("default-" + number++, root);
            }
        }
        try (InputStream in = Files.newInputStream(pemFile)) {
            Certificate company = CertificateFactory.getInstance("X.509").generateCertificate(in);
            trusted.setCertificateEntry("company", company);
        }
        var factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init(trusted);
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, factory.getTrustManagers(), null);
        return context;
    }

    static HttpClient client(Path pemFile) throws Exception {
        return HttpClient.newBuilder().sslContext(trusting(pemFile)).connectTimeout(Duration.ofSeconds(3)).build();
    }

    /** For monitoring: how long is the certificate still valid? */
    static Duration remaining(X509Certificate certificate, Instant now) {
        return Duration.between(now, certificate.getNotAfter().toInstant());
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Public website | Let's Encrypt with ACME | Free, automatic |
| Internal services | Own authority or service mesh | Names not public |
| Local development | mkcert | Trusted by the browser |
| Service to service, high protection | mTLS | Both prove who they are |
| Partner with fixed servers | mTLS or signed requests | Not only a password |

## TEXT Level 4: Architect
Expired certificates are among the most frequent causes of large outages, and they are completely avoidable. Automate the renewal, and in addition monitor the remaining time from outside. An alarm 21 days before leaves time.

Decide where encryption ends. At the load balancer is simple and enough in a network of your own. End to end is needed if regulations demand it, or if others share the network. A service mesh takes care of this without changes to the code.

Keep old versions switched off: TLS 1.0 and 1.1 are obsolete. TLS 1.2 is still needed for older clients. Before switching something off, look in the logs to see who still uses it.

## TEXT A design decision
A Java service calls an internal service whose certificate was issued by the company itself. The call fails with "PKIX path building failed". Option one: a TrustManager that accepts everything. Option two: import the company root into the cacerts of the JDK in the image. Option three: an SSL bundle for this client only.

Option one makes encryption worthless, as anybody can sit in between. Option two works but is lost with each new image. The team chooses option three: visible in the configuration, and limited to this connection.

## LIST Common mistakes
- Switching off the check. Attackers can read along. Truststore.
- Intermediate certificate missing. Works in the browser, not in Java. Send the chain.
- Renewing by hand. Outage at the weekend. ACME and alarm.
- Mixed content. Browser blocks it. HTTPS everywhere.
- Private key in the repository. Compromised. Secret store.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does HTTPS protect against? | Reading, changing, wrong server |
| Working | What does "PKIX path" mean? | Chain, truststore |
| Advanced | What is forward secrecy? | Temporary keys |
| Architect | Where does TLS end? | Load balancer, mesh, mTLS |

## LIST Remember
- A certificate proves the name.
- The chain must be complete.
- Never switch off the check.
- Renew automatically and monitor.
- Encrypted does not mean trustworthy.

# Questions

## THEORY HARD
Why does TLS use both asymmetric and symmetric cryptography? What is each used for?
ANSWER: At the beginning, the two sides have no common secret. Asymmetric methods make it possible to agree on one over an open line (key exchange with Diffie-Hellman) and to prove identity (signature with the private key of the server). The data itself is then encrypted symmetrically, for example with AES-GCM, as this is about a thousand times faster and the same key encrypts and decrypts.
WHY: A widespread idea is outdated: that the client encrypts the key with the public key of the server. This existed up to TLS 1.2, and it had the disadvantage that a private key stolen later made all recordings readable. In TLS 1.3, the certificate key only signs.

## MULTIPLE_CHOICE HARD
A page works in every browser, but a Java service reports `PKIX path building failed: unable to find valid certification path to requested target`. The certificate is from a well-known public authority. What is the most probable cause?
OPTIONS:
( ) Java does not support TLS 1.3
( ) The certificate has expired
(*) The server does not send the intermediate certificate; browsers fetch or know it, Java does not by default
( ) The host name does not match
ANSWER: Without the intermediate certificate, there is no connection between the server's certificate and a root in the truststore. Browsers often fill the gap themselves.
WHY: The right correction is on the server: configure the complete chain (`fullchain.pem` instead of `cert.pem`). `openssl s_client -showcerts` shows what is really sent. The other causes lead to other messages. Importing the certificate into your own truststore only hides the error until it is renewed.

## MULTIPLE_CHOICE MEDIUM
What can somebody who reads along in the same Wi-Fi network see when you open `https://shop.example/orders/501?coupon=XMAS`?
OPTIONS:
( ) The complete address, but not the content
( ) Nothing at all
(*) The IP address and usually the host name `shop.example`, as well as the time and the amount of data
( ) The path, but not the parameters
ANSWER: Path, parameters, headers and content are encrypted. The host name is in the DNS query and in the opening message of TLS (SNI).
WHY: Encrypted DNS and Encrypted Client Hello also hide the name but are not used everywhere. Although parameters are encrypted on the way, they do not belong there if they are secret: they are stored in the server log and in the browser history.

## CODING MEDIUM
Write a method that connects to a host and returns the number of days for which its certificate is still valid. It is to be used in a daily check. Take care that a host that does not answer does not block the check.
ANSWER: Establish a connection with a time limit, carry out the handshake, and read `getNotAfter` from the first certificate of the chain.
WHY: The first element is the certificate of the server itself. For an already expired one, the handshake fails, which is also a result: the check must report the exception and not swallow it. The host name must be set, so that servers with several names send the right one.
EXAMPLE:
```java
import java.net.InetSocketAddress;
import java.net.Socket;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import javax.net.ssl.*;

class CertificateCheck {
    static long daysLeft(SSLContext context, String host, int port, int timeoutMillis) throws Exception {
        try (Socket plain = new Socket()) {
            plain.connect(new InetSocketAddress(host, port), timeoutMillis);
            plain.setSoTimeout(timeoutMillis);
            try (SSLSocket socket = (SSLSocket) context.getSocketFactory().createSocket(plain, host, port, true)) {
                SSLParameters parameters = socket.getSSLParameters();
                parameters.setEndpointIdentificationAlgorithm("HTTPS");      // also check the name
                socket.setSSLParameters(parameters);
                socket.startHandshake();
                X509Certificate server = (X509Certificate) socket.getSession().getPeerCertificates()[0];
                return ChronoUnit.DAYS.between(Instant.now(), server.getNotAfter().toInstant());
            }
        }
    }
}
```

## SCENARIO HARD
In a code review, you find this in the client for a payment provider: a `TrustManager` with empty methods, with the comment "otherwise it does not work in the test". It has been in production for a year. What do you do?
ANSWER: This client accepts any certificate. Whoever is on the way between the two can pose as the provider, read along and change payments.
- Treat it as a security vulnerability: remove it immediately, not in the next release. Inform those responsible for security.
- Find out why it "did not work": probably a company proxy or a test server with a certificate of its own.
- Proper solution: the root of the test authority in a truststore that is only used in the test environment, for example an SSL bundle per profile.
- Change credentials and keys that were sent over this connection, as it is unknown whether anybody read them.
- Search the whole code base for `X509TrustManager`, `ALLOW_ALL`, `NoopHostnameVerifier` and `setHostnameVerifier`.
- A rule in the static analysis that breaks the build in such cases.
WHY: Encryption without checking identity protects only against people who merely listen. As the connection works without any warning, nobody notices it. This is why a tool must watch it.

## CODE_OUTPUT MEDIUM
A certificate is issued for `*.cinema.example`. What is printed?
```java
public class Main {
    static boolean covers(String certificateName, String host) {
        if (!certificateName.startsWith("*.")) return certificateName.equalsIgnoreCase(host);
        int dot = host.indexOf('.');
        return dot > 0 && host.substring(dot + 1).equalsIgnoreCase(certificateName.substring(2));
    }

    public static void main(String[] args) {
        String name = "*.cinema.example";
        for (String host : new String[] {"api.cinema.example", "cinema.example", "v2.api.cinema.example", "API.Cinema.Example"}) {
            System.out.print(covers(name, host) + " ");
        }
        System.out.println();
    }
}
```
ANSWER: `true false false true `. The asterisk stands for exactly one part of the name: not for none and not for several. Upper and lower case do not matter in host names.
WHY: This is a frequent cause of "No subject alternative names matching": `cinema.example` itself and `v2.api.cinema.example` need entries of their own in the certificate. A certificate can contain many names, so list `cinema.example` and `*.cinema.example` together.
