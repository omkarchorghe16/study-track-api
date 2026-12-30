# Topic: Modern Java (8 to 21)

# Subtopic: CompletableFuture and asynchronous programming

# Lesson

## TEXT Big picture
Many libraries return a CompletableFuture: the HTTP client, Kafka, database drivers, Spring. Others report their results by callback. Whoever works with them has to know more than how to join three calls. What happens with an exception in the middle of the chain? Does cancel really stop the work? Does a time limit end the call or only the waiting? These questions decide whether a service behaves well when a partner fails. This lesson concentrates on them: errors, time limits, cancelling, and the bridge between the callback world and futures.

## TEXT Level 1: Basics
Think of the buzzer in a restaurant that you receive after ordering. It is not the food but a promise: it will buzz when the food is ready, or when the kitchen reports that there is none left. You can hand it to a friend with the instruction: "When it buzzes, get the food and bring two forks."

Somebody has to make it buzz. Usually that is supplyAsync, but you can also do it yourself, with complete or completeExceptionally.

## TABLE Key terms
| Method | Effect | Runs when |
| thenApply | Converts the result | Successful |
| exceptionally | Replaces an error | Failed |
| handle | Gets result and error | Always |
| whenComplete | Only looks, changes nothing | Always |
| orTimeout | Ends with a TimeoutException | Time is over |
| completeOnTimeout | Ends with a replacement | Time is over |
| complete | Sets the result from outside | You call it |

## CODE First example
An error skips all following thenApply steps until somebody treats it.
```java
public class Main {
    static CompletableFuture<Integer> price(String city) {
        return CompletableFuture.supplyAsync(() -> {
            if (city.isEmpty()) throw new IllegalArgumentException("no city");
            return 400;
        });
    }

    static String label(String city) {
        return price(city)
                .thenApply(cents -> cents + 100)
                .thenApply(cents -> cents + " cents")
                .exceptionally(error -> "no price")
                .join();
    }

    public static void main(String[] args) {
        System.out.println(label("Bonn"));      // 500 cents
        System.out.println(label(""));          // no price
    }
}
```

## STEPS Level 2: Working knowledge
Treating errors:
1. Put exceptionally directly behind the step whose error you want to replace, not at the end of everything.
2. For logging use whenComplete. It passes result and error on unchanged.
3. The error usually arrives wrapped in a CompletionException. Look at getCause.
4. join throws a CompletionException, get an ExecutionException.
5. A future that nobody looks at swallows its error. Always end with a treatment.

Time limits:
6. orTimeout and completeOnTimeout end the future, not the work behind it.
7. So the client needs its own time limit in addition.

Threads:
8. Give supplyAsync an executor of your own for everything that waits.
9. With whenComplete and thenApply without Async, never do slow work: they may run in the thread of the library.

## DIAGRAM Two tracks in a chain
price -> thenApply plus 100 : success
thenApply plus 100 -> thenApply text : success
price -> exceptionally : error skips
thenApply text -> exceptionally : passes through
exceptionally -> join : value or replacement

## TEXT Level 3: Advanced
cancel sets the future to cancelled, but it does not interrupt the thread that is calculating. This differs from Future of an ExecutorService. The task runs on to the end, and its result is discarded. Moreover, cancelling only affects the last future of the chain, not the earlier ones. The HTTP client of the JDK is an exception: cancelling its future directly also ends the request.

handle and whenComplete are easily confused. handle returns a new result and thereby treats the error. whenComplete leaves the error as it is. If the action in whenComplete itself throws, its exception replaces a successful result.

allOf waits for all, even if the first one has already failed. If you want to stop early, you have to build it yourself, or use structured concurrency once it is final.

The one who calls complete runs the dependent steps. If the event loop of a driver completes a future and a slow thenApply hangs on it, the driver stands still. This is a hidden cause of puzzling pauses. thenApplyAsync with an executor separates the two.

If a public method returns a CompletableFuture, others can complete it themselves. copy or minimalCompletionStage protects against this.

ThreadLocal values, such as the trace number, the user or the transaction, do not travel along the chain.

## CODE Production example
Repeating an asynchronous call with growing pauses, without a thread waiting in between. Only errors that may pass are repeated, and the time for each attempt is limited.
```java
class AsyncRetry {
    private final int maxAttempts;
    private final Duration firstPause;
    private final Duration limitPerAttempt;

    AsyncRetry(int maxAttempts, Duration firstPause, Duration limitPerAttempt) {
        this.maxAttempts = maxAttempts;
        this.firstPause = firstPause;
        this.limitPerAttempt = limitPerAttempt;
    }

    <T> CompletableFuture<T> run(Supplier<CompletableFuture<T>> call) {
        return attempt(call, 1);
    }

    private <T> CompletableFuture<T> attempt(Supplier<CompletableFuture<T>> call, int number) {
        return call.get()
                .orTimeout(limitPerAttempt.toMillis(), TimeUnit.MILLISECONDS)
                .exceptionallyCompose(error -> {
                    Throwable cause = unwrap(error);
                    if (number >= maxAttempts || !mayPass(cause)) {
                        return CompletableFuture.failedFuture(cause);
                    }
                    long pause = firstPause.toMillis() << (number - 1);
                    var later = CompletableFuture.delayedExecutor(pause, TimeUnit.MILLISECONDS);
                    return CompletableFuture.supplyAsync(() -> attempt(call, number + 1), later)
                            .thenCompose(next -> next);
                });
    }

    private static boolean mayPass(Throwable error) {
        return error instanceof IOException || error instanceof TimeoutException;
    }

    private static Throwable unwrap(Throwable error) {
        return error instanceof CompletionException && error.getCause() != null
                ? error.getCause() : error;
    }
}
```

## TABLE This or that
| Way | Strength | Choose when |
| Virtual threads, normal code | Readable, stack trace, cancelling | Your own code on Java 21 |
| CompletableFuture | Libraries return it | Bridge, few steps |
| Reactor | Streams, backpressure | WebFlux, continuous data |
| Structured concurrency | Cancels together | Still a preview in Java 27 |
| Message broker | Survives a restart | Must not be lost |

## TEXT Level 4: Architect
Since Java 21, chains are no longer the first choice for your own logic. A virtual thread per request with simple code does the same and is easier to understand. CompletableFuture remains at the borders: where a library supplies it, or where a callback has to be turned into a value.

Decide per interface: synchronous or asynchronous, not both at once. A method that returns a future but blocks inside is the worst mixture, since callers rely on its returning at once.

Set the time limits from outside to inside: if the user gets an answer after two seconds at the latest, each partner needs less than that. Repetitions count too.

## TEXT A design decision
A payment provider reports the result by a callback to an address of our service, a few seconds later. Option one: keep a CompletableFuture per payment in memory and wait. Option two: store the state in the database and let the browser ask. Option three: Server-Sent Events.

With several instances, the callback may arrive at another one than the waiting one, so option one fails. The team chooses option two and adds option three later for comfort.

## LIST Common mistakes
- Relying on cancel to stop the work. It runs on. Time limit in the client.
- whenComplete as a treatment. The error remains. handle or exceptionally.
- No end with a treatment. Errors disappear. Log and pass on.
- Slow step in the thread of the driver. Everything stands still. Async with an executor.
- Asking for the type of the error without unwrapping. It is a CompletionException. getCause.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does exceptionally do? | Replaces an error by a value |
| Working | handle or whenComplete? | Changes the result, only looks |
| Advanced | What does cancel do? | Ends the future, not the work |
| Architect | Is it still needed with virtual threads? | At the borders, callbacks |

## LIST Remember
- Two tracks: success and error.
- A time limit ends the waiting, not the work.
- cancel does not interrupt.
- Unwrap errors.
- For your own logic, virtual threads first.

# Questions

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args) {
        var a = CompletableFuture.supplyAsync(() -> 10)
                .thenApply(x -> x / 0)
                .thenApply(x -> { System.out.println("apply"); return x + 1; })
                .whenComplete((x, e) -> System.out.println("seen " + (e != null)))
                .handle((x, e) -> e == null ? x : -1)
                .thenApply(x -> x * 2);
        System.out.println(a.join());

        var b = CompletableFuture.<Integer>failedFuture(new IllegalStateException("off"))
                .whenComplete((x, e) -> System.out.println(e.getMessage()));
        try {
            b.join();
        } catch (CompletionException e) {
            System.out.println(e.getCause().getMessage());
        }
    }
}
```
ANSWER: `seen true`, `-2`, `off`, `off`. After the division by zero, the step with "apply" is skipped. `whenComplete` sees the error but does not treat it. `handle` turns it into -1, and then the chain is successful again: -1 times 2. For `b`, `whenComplete` prints the message, but the error remains, so `join` throws a `CompletionException` with it as the cause.
WHY: `whenComplete` is often taken for a treatment. It is meant for logging and clean-up. Only `handle`, `exceptionally` and `exceptionallyCompose` bring the chain back to the successful track.

## CODING MEDIUM
A library reports results by callback: `void track(String parcel, Callback callback)` with `onResult(String status)` and `onError(Exception error)`. Write a method that returns a `CompletableFuture<String>`. If no callback arrives within the given time, the future should fail.
ANSWER: Create an empty `CompletableFuture`, complete it in the callback, and return it. `orTimeout` covers the case that the library never reports back. If `track` itself throws, this must also become an error of the future.
WHY: Without a time limit, a lost callback would mean that the caller waits for ever. If the callback comes twice or after the time limit, nothing happens, since only the first completion counts.
EXAMPLE:
```java
interface Callback {
    void onResult(String status);
    void onError(Exception error);
}

interface TrackingLibrary { void track(String parcel, Callback callback); }

class TrackingBridge {
    static CompletableFuture<String> track(TrackingLibrary library, String parcel, Duration limit) {
        var future = new CompletableFuture<String>();
        try {
            library.track(parcel, new Callback() {
                @Override public void onResult(String status) { future.complete(status); }
                @Override public void onError(Exception e) { future.completeExceptionally(e); }
            });
        } catch (RuntimeException e) {
            future.completeExceptionally(e);
        }
        return future.orTimeout(limit.toMillis(), TimeUnit.MILLISECONDS);
    }
}
```

## SCENARIO HARD
A service calls a partner with `supplyAsync(() -> client.load(id), pool).orTimeout(1, SECONDS)`. The pool has 20 threads. When the partner becomes slow (30 seconds per answer), all requests fail after a short time, even those for data that comes from the cache of the same pool. The colleague is surprised: "But we have a time limit of one second." Explain, and improve it.
ANSWER: `orTimeout` only ends the future. The thread in the pool keeps waiting for the partner, 30 seconds. After 20 calls, all threads are occupied, and further tasks wait in the queue until their second is over, without ever having started.
- Set a time limit in the client itself, for connecting and for reading, a little shorter than that of the future. Then the thread becomes free.
- Separate: a pool for each partner, so that one does not block the others. Do not use the pool for the cache.
- Limit the queue, so that surplus tasks are refused at once instead of waiting in vain.
- A circuit breaker that stops calling the partner for a while after many failures.
- On Java 21, virtual threads with a semaphore per partner. A waiting thread then costs hardly anything, but the limit still protects the partner.
- Measure the busy threads and the length of the queue, with an alarm.
WHY: A time limit at the caller protects the caller; only a time limit at the resource protects the resource. The same mistake occurs with `cancel(true)`, which does not interrupt a `CompletableFuture`.

# Subtopic: HTTP Client API (java.net.http)

# Lesson

## TEXT Big picture
Services talk to services, mostly by HTTP. For a long time, Java needed an additional library for this, because HttpURLConnection from 1997 was hard to use. Since Java 11, the JDK contains a modern client: HTTP/2, asynchronous calls, WebSocket and clear, unchangeable objects. In Spring applications it often works in the background of RestClient. A call looks simple. What counts in production is what happens when the other side does not answer, answers slowly, sends an error or delivers a gigabyte. This lesson deals with that.

## TEXT Level 1: Basics
Think of a courier service with three roles. The dispatcher (HttpClient) is set up once and takes many orders. The order form (HttpRequest) says where to, what is to be delivered and how long to wait at most. The receipt (HttpResponse) shows what came back.

The receipt may also say "address unknown". For the courier, this is a completed order, not an accident. You have to read the receipt.

## TABLE Key terms
| Term | Meaning | Example |
| HttpClient | Keeps connections, once per application | newBuilder |
| HttpRequest | Address, method, headers, body | GET /parcels/7 |
| HttpResponse | Status, headers, body | 200 |
| BodyHandler | How the answer is read | ofString, ofFile |
| BodyPublisher | How the body is sent | ofString |
| connectTimeout | Limit for connecting | 2 seconds |
| timeout | Limit for the request | 5 seconds |

## CODE First example
One client for all requests, a limit for both phases, and a look at the status.
```java
class ParcelClient {
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();

    static Optional<String> load(URI base, long id) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(base.resolve("/parcels/" + id))
                .timeout(Duration.ofSeconds(5))
                .header("Accept", "application/json")
                .build();
        HttpResponse<String> response =
                CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        return switch (response.statusCode()) {
            case 200 -> Optional.of(response.body());
            case 404 -> Optional.empty();
            default -> throw new IOException("Status " + response.statusCode());
        };
    }
}
```

## STEPS Level 2: Working knowledge
For each call, clarify:
1. One client for the whole application. Each new one builds connections and threads again.
2. Set both limits. By default, there are none, and a call can wait for ever.
3. Check the status. 4xx and 5xx do not throw an exception.
4. Encode values in the address with URLEncoder, never simply attach them.
5. Which errors may be repeated? Only for calls that do no harm when repeated.
6. Follow redirects only if wanted. The default is never.

Reading the body:
7. Small answers: ofString. State the character set if it is not UTF-8.
8. Large ones: ofFile or ofInputStream, so that not everything is in memory.
9. Not needed: discarding.
10. Read an InputStream to the end or close it, otherwise the connection remains occupied.

## DIAGRAM What can happen with a call
Request -> Connect : new or reused
Connect -> ConnectException : nobody there
Connect -> Send and wait : connected
Send and wait -> HttpTimeoutException : limit exceeded
Send and wait -> Status : answer
Status -> Read the body : 2xx
Status -> Decide : 4xx or 5xx

## TEXT Level 3: Advanced
timeout covers the time until the headers of the answer have arrived. If the body then trickles in over ten minutes, this limit does not help in Java 21. For an upper limit over everything, use sendAsync with a limit on the future and cancel it, or read the body with your own check of the time.

sendAsync returns a CompletableFuture. The dependent steps run in the executor of the client. Since Java 16, cancelling this future also ends the request, but only if you cancel the original one and not a derived one.

With send in a virtual thread, you get readable code and still thousands of calls at once. The client itself uses few threads.

HTTP/2 is preferred and negotiated with TLS. Many requests then share one connection. If a load balancer distributes by connection, all requests land on one instance. HTTP/3 can be selected from Java 26 on.

An idle connection can be closed by the other side in the very moment in which you use it. This leads to "HTTP/1.1 header parser received no bytes" or "connection reset". A repetition for safe methods and a shorter lifetime for idle connections (jdk.httpclient.keepalive.timeout) help.

The client can be closed since Java 21, for example with try. In a long-running service it lives as long as the application.

There is no built-in repetition for error states, no measurement and no JSON. For this you need your own code or a library on top.

## CODE Production example
A call with a limited number of repetitions. Only GET is repeated, only for states that may pass, and the pause demanded by the server is respected up to a limit.
```java
class RetryingClient {
    private static final Set<Integer> MAY_PASS = Set.of(429, 502, 503, 504);
    private static final int MAX_ATTEMPTS = 3;
    private final HttpClient client;

    RetryingClient(HttpClient client) { this.client = client; }

    String get(URI address) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(address)
                .timeout(Duration.ofSeconds(3)).GET().build();
        for (int attempt = 1; ; attempt++) {
            Duration pause = Duration.ofMillis(200L << attempt);
            try {
                var response = client.send(request, HttpResponse.BodyHandlers.ofString());
                int status = response.statusCode();
                if (status == 200) return response.body();
                if (!MAY_PASS.contains(status) || attempt == MAX_ATTEMPTS) {
                    throw new UnexpectedStatus(status);
                }
                pause = retryAfter(response).orElse(pause);
            } catch (UnexpectedStatus e) {
                throw e;
            } catch (IOException e) {                          // time limit, connection
                if (attempt == MAX_ATTEMPTS) throw e;
            }
            Thread.sleep(pause.plusMillis(ThreadLocalRandom.current().nextInt(100)));
        }
    }

    private static Optional<Duration> retryAfter(HttpResponse<?> response) {
        return response.headers().firstValue("Retry-After")
                .filter(value -> value.matches("\\d{1,4}"))     // may also be a date
                .map(value -> Duration.ofSeconds(Math.min(10, Long.parseLong(value))));
    }

    static class UnexpectedStatus extends IOException {
        final int status;
        UnexpectedStatus(int status) { super("Status " + status); this.status = status; }
    }
}
```

## TABLE This or that
| Client | Strength | Choose when |
| java.net.http | No dependency, HTTP/2 | Libraries, small programs |
| RestClient of Spring | JSON, interceptors, measuring | Spring MVC |
| WebClient | Reactive | WebFlux |
| Apache HttpClient | Many settings for the pool | Special demands |
| Generated from OpenAPI | Types fit the contract | Large APIs |

## TEXT Level 4: Architect
Each external call needs an owner in the code: one class per partner that knows address, limits, repetition and errors and translates into your own types. Then the rest of the application does not know that HTTP is involved, and tests replace exactly this class.

Calculate the budget: three attempts of three seconds plus pauses are ten seconds. If the user waits, that is too long. Repetitions at several levels multiply: three by three by three are 27 calls to a partner that is struggling anyway.

Take care with addresses from users. A service that calls any given address can be misused to reach internal systems. Use a list of permitted hosts, and check again after redirects.

## TEXT A design decision
A library for partners is to call our API. Option one: Spring RestClient. Option two: java.net.http. Option three: Apache HttpClient.

The team chooses option two. Every dependency in a library can clash with a version at the user's, and the JDK is always there. In its own Spring services, however, the team uses RestClient, because it brings JSON, measuring and tracing with it.

## LIST Common mistakes
- New client per request. Threads and connections. One for all.
- No time limits. Threads hang for ever. Set both.
- Treating 500 as success. Status not checked. Decide explicitly.
- Repeating a POST. Double order. Only with an idempotency key.
- Attaching values to the address. Broken or dangerous. URLEncoder.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which three classes are there? | Client, request, response |
| Working | Which limits do you set? | Connect and request |
| Advanced | What does timeout not cover? | Reading the body |
| Architect | How do you protect against a slow partner? | Budget, repetition, breaker |

## LIST Remember
- One client for the application.
- Two limits, always.
- An error status is not an exception.
- Repeat only what does no harm.
- Do not load large answers into memory.

# Questions

## THEORY HARD
Which errors of an HTTP call may be repeated automatically, and which may not? Take the method and the kind of error into account.
ANSWER: Two questions decide: may the error pass, and is a repetition harmless?
- May pass: refused connection, time limit, 429, 502, 503, 504. Not 400, 401, 403, 404 or 422, since the same request gives the same answer.
- Harmless: GET, HEAD, PUT and DELETE are idempotent by definition, if the server keeps to it. POST is not.
- With a time limit on a POST, nobody knows whether the server has carried it out. Repeat only with an idempotency key that the server supports.
- Always with a limit, growing pauses and a random part, and respect `Retry-After`.
WHY: Exception: if the connection could not be established at all, the server has seen nothing, and even a POST may be repeated. In Java this is a `ConnectException` or `HttpConnectTimeoutException`, in contrast to the general `HttpTimeoutException`.

## CODING MEDIUM
Download a large file from an address to a given path without loading it into memory. If the status is not 200, no file should remain, and an interrupted download must not leave half a file under the final name.
ANSWER: Decide by the status in the body handler, write into a temporary file in the same folder, and only move it to the final name after success.
WHY: `BodyHandlers.ofFile` alone would also write the error page of a 500 into the file. Moving within the same folder is a single step for the file system, so other programs see either the whole file or none. For files over several minutes, note that `timeout` does not limit reading the body.
EXAMPLE:
```java
class Downloads {
    static void download(HttpClient client, URI address, Path target)
            throws IOException, InterruptedException {
        Path folder = target.toAbsolutePath().getParent();
        Path part = Files.createTempFile(folder, "download", ".part");
        try {
            var request = HttpRequest.newBuilder(address).timeout(Duration.ofSeconds(10)).build();
            HttpResponse<Path> response = client.send(request, info -> info.statusCode() == 200
                    ? HttpResponse.BodySubscribers.ofFile(part)
                    : HttpResponse.BodySubscribers.replacing(null));
            if (response.statusCode() != 200) {
                throw new IOException("Status " + response.statusCode() + " for " + address);
            }
            Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(part);
        }
    }
}
```

## SCENARIO HARD
Once or twice an hour, a call to a partner fails with "HTTP/1.1 header parser received no bytes", always at the first request after a quiet phase. The partner sees nothing in its log. What is the cause, and what do you do?
ANSWER: The client keeps connections open for reuse. After a quiet phase, the partner or a load balancer in between has already closed the connection. The client sends the request over it at this very moment and gets the end of the connection instead of an answer. The partner sees nothing, since the request never arrived.
- Confirm: compare the times with the idle limit of the load balancer, often 60 seconds.
- Shorten the lifetime of idle connections in the client to less than that: `-Djdk.httpclient.keepalive.timeout=30`.
- Repeat GET once for this error. For POST only with an idempotency key, as it is not certain that nothing arrived.
- Do not remove reuse altogether: each request would need a new TLS connection.
- Do not simply raise time limits, this does not help here.
- Measure how often a repetition occurs, so that a real failure is not hidden.
WHY: The rule: the side that sends requests should give up idle connections earlier than the side that receives them. The same applies to a pool of database connections behind a firewall.

# Subtopic: Collection factory methods (List.of, Set.of, Map.of)

# Lesson

## TEXT Big picture
A constant list used to need four lines: create, add, add, wrap. List.of does it in one and gives something better: a collection that really cannot change. It can be shared by threads without locks, used as a constant and passed on without fear. These collections are stricter than the old ones: no null, no duplicates in a set, no fixed order in set and map. Exactly this strictness leads to surprises when old code is converted. This lesson shows the rules, the reasons and the difference between unchangeable, unmodifiable and copied.

## TEXT Level 1: Basics
Think of three kinds of lists on a notice board. The first is written in pencil: anybody can change it (ArrayList). The second hangs behind glass: you cannot change it, but whoever has the key can, and you see the change (unmodifiableList). The third is printed: nobody can change it any more (List.of).

If you want to be sure that a list remains as you received it, make a printed copy: List.copyOf.

## TABLE Key terms
| Call | Result | Special feature |
| List.of | Unchangeable list | Keeps the order |
| Set.of | Unchangeable set | No promised order |
| Map.of | Up to ten pairs | Key, value, key, value |
| Map.ofEntries | Any number of pairs | With Map.entry |
| List.copyOf | Copy, if necessary | Unchangeable |
| Collections.unmodifiableList | View | Original can change |

## CODE First example
The view follows its original, the copy does not. A change is refused.
```java
public class Main {
    public static void main(String[] args) {
        var original = new ArrayList<>(List.of("Bonn", "Ulm"));
        var view = Collections.unmodifiableList(original);
        var copy = List.copyOf(original);
        original.add("Kiel");
        System.out.println(view + " " + copy);        // [Bonn, Ulm, Kiel] [Bonn, Ulm]
        try {
            copy.add("Rom");
        } catch (UnsupportedOperationException e) {
            System.out.println("not possible");       // not possible
        }
    }
}
```

## STEPS Level 2: Working knowledge
Where to use them:
1. Constants: static final Set<String> COUNTRIES = Set.of("DE", "FR").
2. In the constructor: items = List.copyOf(items). For records too.
3. As a return value, so that callers cannot change the inside.
4. Test data.
5. Collecting: stream.toList, or Collectors.toUnmodifiableSet.

What to pay attention to:
6. null leads to a NullPointerException, as an element, a key or a value.
7. Double elements in Set.of and double keys in Map.of lead to an IllegalArgumentException.
8. Do not rely on the order of Set.of and Map.of. It can change with every start.
9. If a sorted or fixed order is needed: TreeMap, LinkedHashMap or a list.
10. If the list is to be changed: new ArrayList<>(List.of(...)).

## DIAGRAM Which one do I need
Need a collection -> Changes later : first question
Changes later -> ArrayList or HashMap : yes
Changes later -> Values known here : no
Values known here -> List.of : yes
Values known here -> Comes from outside : no
Comes from outside -> List.copyOf : keep a copy

## TEXT Level 3: Advanced
Even asking for null fails: List.of("a").contains(null) and Map.of("a", 1).get(null) throw a NullPointerException, unlike with ArrayList and HashMap. When converting old code, this is the most frequent surprise, since the place seems to be harmless.

stream.toList allows null and is unchangeable. Collectors.toUnmodifiableList does not allow null. Both look alike.

The order of Set.of and Map.of is deliberately changed by a random number at each start of the JVM. So nobody can get used to it. A test that depends on it fails sometimes. This is an indication of an error in the test and not in the JDK.

copyOf only copies if necessary. If the source is already an unchangeable collection of this kind, it returns the same object. So copyOf in each constructor costs nearly nothing.

Unchangeable applies to the collection, not to the elements. A List.of with StringBuilder objects always contains the same ones, but their content can change.

Small collections are stored compactly: a list with one or two elements has two fields instead of an array. With millions of small lists, this saves noticeable memory.

These collections are value-based. Do not compare them with == and do not lock on them. equals with an ArrayList works as usual.

List.of(array) takes the elements for an object array, but for an int array it gives a list with a single element: the array itself.

## CODE Production example
Tariffs read from outside are checked and stored as an unchangeable state that can be replaced as a whole. Readers never see a half-finished state and need no lock.
```java
record Tariff(String zone, int cents) {}

class TariffTable {
    private static final Set<String> REQUIRED = Set.of("DE", "EU", "WORLD");
    private volatile Map<String, Tariff> byZone = Map.of();

    void replace(Collection<Tariff> tariffs) {
        Map<String, Tariff> next = new HashMap<>();
        for (Tariff tariff : tariffs) {
            if (next.putIfAbsent(tariff.zone(), tariff) != null) {
                throw new IllegalArgumentException("Zone twice: " + tariff.zone());
            }
        }
        var missing = new TreeSet<>(REQUIRED);
        missing.removeAll(next.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("Zones missing: " + missing);
        }
        byZone = Map.copyOf(next);            // one step: old state or new state
    }

    int cents(String zone) {
        Map<String, Tariff> current = byZone; // one state for the whole method
        Tariff tariff = zone == null ? null : current.get(zone);
        return tariff != null ? tariff.cents() : current.get("WORLD").cents();
    }

    List<String> zones() {
        return byZone.keySet().stream().sorted().toList();
    }
}
```

## TABLE This or that
| Need | Use | Not |
| Constant | List.of, Set.of | Array, changeable static list |
| Protect the inside | List.copyOf | unmodifiableList of the original |
| Pass on without copying | unmodifiableList | copyOf with a million elements |
| Fixed order in a map | LinkedHashMap, behind a view | Map.of |
| null as a value | HashMap, or better Optional logic | Map.of |

## TEXT Level 4: Architect
Unchangeable by default is a good rule for a team: collections in fields, parameters and return values are not changed, and whoever wants to change creates a new one. This removes a whole group of errors that are hard to find, because the wrong place and the visible effect are far apart.

The interface List does not reveal whether a list can be changed. add exists and throws at runtime. So write it into the documentation, or use a type of your own such as Items with only the operations that are wanted.

With large amounts and frequent changes, copying is too expensive. There, use a changeable collection that never leaves the class.

## TEXT A design decision
A service returns its internal list of 200,000 stations to other modules. Option one: return the list itself. Option two: List.copyOf with each call. Option three: keep the state unchangeable and replace it with changes.

The team chooses option three. Changes come once per hour, reading takes place a thousand times per second. One copy per hour costs nothing, and all readers share the same object without a lock.

## LIST Common mistakes
- contains(null) on List.of. NullPointerException. Check before.
- Relying on the order of Map.of. Changes with each start. LinkedHashMap.
- Changing the result of toList. UnsupportedOperationException. new ArrayList.
- View instead of a copy. Changes from outside get through. copyOf.
- List.of with an int array. One element. IntStream or boxed.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is special about List.of? | Unchangeable, no null |
| Working | View or copy? | unmodifiableList follows, copyOf does not |
| Advanced | Why does the order of Set.of change? | Random on purpose at each start |
| Architect | Why unchangeable by default? | Sharing, threads, fewer errors |

## LIST Remember
- List.of is unchangeable, a view is not.
- No null, not even as a question.
- No promised order in set and map.
- copyOf at the border.
- The elements themselves can still change.

# Questions

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.*;

public class Main {
    static String test(Runnable action) {
        try {
            action.run();
            return "ok";
        } catch (RuntimeException e) {
            return e.getClass().getSimpleName();
        }
    }

    public static void main(String[] args) {
        System.out.println(test(() -> List.of("a").contains(null)));
        System.out.println(test(() -> Arrays.asList("a", null).contains(null)));
        System.out.println(test(() -> Arrays.asList("a", "b").set(0, "x")));
        System.out.println(test(() -> List.of("a").remove("z")));
        System.out.println(List.of(new int[] {1, 2, 3}).size());
    }
}
```
ANSWER: `NullPointerException`, `ok`, `ok`, `UnsupportedOperationException`, `1`. `List.of` refuses `null` even when only asked. `Arrays.asList` permits `null` and replacing, only not adding and removing. `remove` on an unchangeable list always throws, even if the element does not exist. An `int` array is a single object, so the list has one element.
WHY: The first line often occurs when `new ArrayList` or `Arrays.asList` is replaced by `List.of` "to modernise". Such a change is not a purely mechanical one.

## CODING MEDIUM
Write a class `Team` with a name and a list of members. Nobody outside may change the list, neither through the list passed in nor through the one returned. `withMember` returns a new team. Members must not be `null` or occur twice.
ANSWER: A record with a compact constructor. `List.copyOf` makes an independent copy and refuses `null`. As the list is unchangeable, the accessor may return it directly.
WHY: With `Collections.unmodifiableList(members)`, the caller could still change the original list. Checking duplicates with a `HashSet` instead of `Set.of` or `Set.copyOf` is important: `Set.of` would throw an exception with a different message, and `Set.copyOf` silently removes duplicates.
EXAMPLE:
```java
record Team(String name, List<String> members) {
    Team {
        Objects.requireNonNull(name, "name");
        members = List.copyOf(members);
        if (new HashSet<>(members).size() != members.size()) {
            throw new IllegalArgumentException("Member twice in " + name);
        }
    }

    Team withMember(String member) {
        var more = new ArrayList<>(members);
        more.add(member);
        return new Team(name, more);
    }
}
```

## SCENARIO MEDIUM
After converting `new HashMap` to `Map.of` for a table with six country names, a test fails now and then: it compares the generated text "DE, FR, IT, ..." with a fixed text. In addition, production reports `NullPointerException` for customers without a country. What has happened, and how do you correct it?
ANSWER: Two differences between the kinds of map have become visible.
- Order: `Map.of` has an order that changes at random with each start. `HashMap` had none guaranteed either, but the same one each time, so the test was only green by chance. If the text needs an order, it must be stated: a `List` of entries, a `LinkedHashMap` or sorting before joining.
- `null`: `HashMap.get(null)` returns `null`, `Map.of(...).get(null)` throws. Decide what applies to customers without a country, for example a default text, and check before the lookup.
- Search for further places of the conversion: `containsKey`, `contains` and `getOrDefault` with values that may be `null`.
- Add a test with a customer without a country.
- Do not simply go back to `HashMap`: the missing country was a hidden case before too.
WHY: `Map.of` has not caused the errors but shown them. All the same, such a change should be treated as a change of behaviour and not as a pure matter of style.

# Subtopic: Virtual threads (Project Loom)

# Lesson

## TEXT Big picture
Normal code that waits is easy to read but used to be expensive: each waiting request occupied a thread of the operating system with about a megabyte reserved for its stack. Virtual threads, final since Java 21, remove this price. While they wait, they give their real thread back. The Core Java topic explains the mechanism. This lesson is about changing over: what you have to check in an existing service, which hidden limits disappear with the old thread pool, and how to find errors when there are 50,000 threads.

## TEXT Level 1: Basics
Think of a call centre in which each agent had to stay on the line while the customer looked for a document. For more callers, one needed more agents. Now the line is parked: as soon as somebody waits, the agent takes the next call and comes back when the document has been found.

With the same number of agents, many more conversations are possible. But if all need the one colleague in the archive, there is now a queue in front of the archive. That is the most important lesson of changing over.

## TABLE Key terms
| Term | Meaning | Example |
| Virtual thread | Managed by the JVM | Thread.ofVirtual |
| Carrier | Real thread that carries it | One per core |
| Mounted | Is running on a carrier | While calculating |
| Pinned | Cannot leave its carrier | Native code |
| Hidden limit | Pool size protected something | Database |
| Semaphore | Limits explicitly | 20 permits |

## CODE First example
2,000 tasks that each wait 100 milliseconds. With a pool of 200 threads this would take one second.
```java
public class Main {
    public static void main(String[] args) throws Exception {
        long start = System.nanoTime();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 2_000; i++) {
                executor.submit(() -> { Thread.sleep(100); return null; });
            }
        }                                                 // waits for all of them
        long millis = (System.nanoTime() - start) / 1_000_000;
        System.out.println(millis < 900 ? "all at the same time" : "too slow");
    }
}
```

## STEPS Level 2: Working knowledge
Changing a Spring Boot service:
1. Use Java 21, better 25: since 24, synchronized no longer pins.
2. Set spring.threads.virtual.enabled=true. This affects Tomcat, @Async, @Scheduled and several listeners.
3. List everything that was protected by the number of threads: database, partners, memory, files.
4. Set an explicit limit for each: the connection pool with a time limit for waiting, a semaphore per partner.
5. Look for your own thread pools. Those for waiting are replaced, those for calculating remain.
6. Look for ThreadLocal with large objects, such as a buffer per thread.
7. Test under load with slow partners, not only with fast ones.
8. Introduce it in stages, with a switch for going back.

## DIAGRAM Where the queue moves to
5000 requests -> Virtual threads : all start
Virtual threads -> Semaphore of the partner : 20 permits
Virtual threads -> Connection pool : 10 connections
Semaphore of the partner -> Partner : at most 20
Connection pool -> Database : at most 10

## TEXT Level 3: Advanced
Before, the pool of 200 threads was a limit at the entrance: the 201st request waited in the queue of Tomcat. Now all come in, load their data and wait in front of the connection pool, each with its objects in memory. Under overload, memory grows, and requests fail after the time limit of the pool. A limit at the entrance is therefore still useful.

A frequent new error is a connection that is held for too long: a transaction begins, then a partner is called for two seconds, and the connection is occupied during this time. With 200 threads this was hidden, with thousands it comes to the surface at once.

In Java 21 to 23, a thread that waits within synchronized is pinned. If all carriers are pinned and wait for something that only another virtual thread can release, the program stands still. -Djdk.tracePinnedThreads=full showed the places there; the event jdk.VirtualThreadPinned in JFR does so in all versions.

The usual thread dump with jstack does not show waiting virtual threads. Use jcmd PID Thread.dump_to_file -format=json file.json.

ThreadLocal works, but each virtual thread has its own copy, and none is used again. A cache per thread is thus useless and expensive.

Virtual threads are always daemons and have no priority. A main method that ends does not wait for them.

There is no fairness by time slices: a virtual thread that only calculates keeps its carrier until it waits.

## CODE Production example
A limit per partner, with a short wait and a clear refusal. It replaces the protection that the thread pool used to give.
```java
class PartnerGate {
    private final String name;
    private final Semaphore permits;
    private final Duration maxWait;

    PartnerGate(String name, int maxCalls, Duration maxWait) {
        this.name = name;
        this.permits = new Semaphore(maxCalls, true);
        this.maxWait = maxWait;
    }

    <T> T call(Callable<T> action) throws Exception {
        if (!permits.tryAcquire(maxWait.toMillis(), TimeUnit.MILLISECONDS)) {
            throw new RejectedExecutionException(name + " is busy");
        }
        try {
            return action.call();
        } finally {
            permits.release();
        }
    }

    int free() { return permits.availablePermits(); }
}

class Prices {
    private final PartnerGate gate = new PartnerGate("tax", 20, Duration.ofMillis(300));

    List<Integer> loadAll(List<Long> ids, Function<Long, Integer> client) throws Exception {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Integer>> futures = new ArrayList<>();
            for (Long id : ids) {
                futures.add(executor.submit(() -> gate.call(() -> client.apply(id))));
            }
            List<Integer> prices = new ArrayList<>();
            for (Future<Integer> future : futures) {
                prices.add(future.get());
            }
            return prices;
        }
    }
}
```

## TABLE This or that
| Work | Threads | Reason |
| Many requests that wait | Virtual | Waiting is free |
| Calculating | Pool with the number of cores | More brings nothing |
| Few connections, high load | Virtual plus limit | The bottleneck is elsewhere |
| Continuous streams | Reactor or Kafka | Backpressure |
| Native libraries that wait | Pool of real threads | Pins the carrier |

## TEXT Level 4: Architect
Virtual threads improve throughput if the threads were the bottleneck. If it was the database, nothing improves; on the contrary, the pressure on it increases. Before changing over, look at the measurements: were all Tomcat threads busy while the processor had little to do? Then it is worthwhile.

The greater long-term gain is simplicity. Code that was written reactively only because of the threads can become normal code again. That is a project with a clear use: easier error search and a larger choice of libraries.

Plan overload explicitly: how many requests at most, how long may they wait, what does the surplus one receive? The pool used to answer these questions by accident.

## TEXT A design decision
A service has 200 Tomcat threads, all busy at noon, processor at 15 percent, 30 database connections, of which 8 are in use. The partners are slow. Option one: 800 threads. Option two: virtual threads with limits per partner. Option three: rewrite with WebFlux.

The team chooses option two. The measurements show that threads are the bottleneck and not the database. Option three would take months for the same effect.

## LIST Common mistakes
- Changing over without limits. Partner or database collapses. Semaphore, pool limit.
- Calling partners within a transaction. Connections run out. Call before it.
- Java 21 with synchronized around waiting calls. Pinned carriers. Java 24 or later.
- Large objects in ThreadLocal. Memory grows. Scoped values or parameters.
- Looking for them with jstack. They are missing. Thread.dump_to_file.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What do they cost? | A few hundred bytes to kilobytes |
| Working | How do you switch it on in Spring Boot? | One setting, then check the limits |
| Advanced | Which limit disappears? | Pool size as protection |
| Architect | When do they bring nothing? | Database or processor is the bottleneck |

## LIST Remember
- Waiting becomes cheap, nothing else.
- The queue moves, it does not disappear.
- Set limits explicitly.
- Keep transactions short.
- Measure first where the bottleneck is.

# Questions

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args) throws Exception {
        Thread virtual = Thread.ofVirtual().unstarted(() -> { });
        System.out.println(virtual.isDaemon() + " [" + virtual.getName() + "]");
        virtual.setPriority(Thread.MAX_PRIORITY);
        System.out.println(virtual.getPriority());

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            executor.submit(() -> { Thread.sleep(50); System.out.println("task"); return 1; });
            System.out.println("submitted");
        }
        System.out.println("end");
    }
}
```
ANSWER: `true []`, `5`, `submitted`, `task`, `end`. Virtual threads are always daemons and have no name unless one is given. Their priority is always `NORM_PRIORITY`, that is 5, and `setPriority` has no effect. Closing the executor waits for the task, so "task" comes before "end".
WHY: Without the executor, for example with `Thread.startVirtualThread`, the program could end before the task has printed anything, since daemons do not keep the JVM alive. The missing name makes logs hard to read; `Thread.ofVirtual().name("mail-", 0)` helps.

## CODING HARD
Write a method that carries out a list of tasks on virtual threads and returns the results in order. If one fails, the others should be cancelled and the exception passed on. The preview for structured concurrency must not be used.
ANSWER: An executor with one virtual thread per task, and an `ExecutorCompletionService`, so that the first failure is noticed as soon as it occurs. `shutdownNow` interrupts the others.
WHY: Going through the futures in order would notice an error of the last task only after all previous ones have finished. The cancellation works by interruption: a task that ignores it runs to the end, and `close` waits for it. The interrupted caller is covered too, since `take` then throws and `finally` cancels everything.
EXAMPLE:
```java
class AllOrNothing {
    static <T> List<T> run(List<Callable<T>> tasks) throws Exception {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            boolean finished = false;
            try {
                var completion = new ExecutorCompletionService<T>(executor);
                List<Future<T>> inOrder = new ArrayList<>();
                for (Callable<T> task : tasks) inOrder.add(completion.submit(task));
                for (int i = 0; i < tasks.size(); i++) {
                    completion.take().get();              // throws at the first failure
                }
                List<T> results = new ArrayList<>();
                for (Future<T> future : inOrder) results.add(future.get());
                finished = true;
                return results;
            } catch (ExecutionException e) {
                throw e.getCause() instanceof Exception cause ? cause : e;
            } finally {
                if (!finished) executor.shutdownNow();
            }
        }
    }
}
```

## SCENARIO HARD
After switching to virtual threads, an order service runs well for two weeks. Then a partner becomes slow, and suddenly all addresses fail with "Connection is not available, request timed out after 30000ms", even those that have nothing to do with the partner. Before the change, a slow partner only led to slow orders. Explain it, and suggest measures.
ANSWER: The method for orders opens a transaction and calls the partner within it. During the call, it holds a database connection. Previously, at most 200 requests could do this at once, and the queue in front of Tomcat slowed down the rest. Now any number of requests start, and those waiting for the partner occupy all connections of the pool. All other addresses need connections too and get none.
- Immediately: a shorter time limit for the partner, and a semaphore that lets fewer calls through than there are connections.
- Move the call out of the transaction: read, call the partner, then write in a short transaction.
- Check Open Session in View, as it may hold a connection for the whole request. Set `spring.jpa.open-in-view=false`.
- Reduce the time for waiting for a connection from 30 seconds to about 2, so that errors appear quickly.
- A circuit breaker for the partner, and a limit for all requests at the entrance.
- Test under load with an artificially slow partner before the next change.
- Do not simply enlarge the pool: this only postpones the moment and burdens the database.
WHY: The error was there before; the small number of threads concealed it. Virtual threads remove a limit that nobody had written down.

# Subtopic: Scoped values (JEP 429)

# Lesson

## TEXT Big picture
Some information is needed everywhere without being the subject anywhere: who is logged in, which request is running, which tenant. Passing it as a parameter through twelve methods is tedious. ThreadLocal solves this but is an open drawer: anybody can change it, it must be emptied, and with many virtual threads it becomes expensive. A scoped value is visible for exactly the duration of one call and cannot be changed. It began with JEP 429 as an incubator in Java 20, was a preview from 21 to 24 and has been final since Java 25.

## TEXT Level 1: Basics
Think of a visitor's badge. At the entrance you receive it, inside everybody can read it, and on leaving it is taken from you automatically. Nobody can write a different name on it. If you go into a special area, you get a second badge for this time, and afterwards the first one counts again.

ThreadLocal, in contrast, is a note in a jacket that belongs to the company. If you forget to remove it, the next person who wears the jacket has your name on them.

## TABLE Key terms
| Term | Meaning | Example |
| ScopedValue | The key | CURRENT_USER |
| Binding | Connects key and value for one call | where(KEY, value) |
| run and call | Execute with the binding | Without and with a result |
| get | Reads the value | Exception if not bound |
| isBound | Is there a value? | Check at borders |
| Rebinding | Other value for an inner call | System user |

## CODE First example
The value is visible in everything that is called from run, and only there.
```java
public class Main {
    private static final ScopedValue<String> USER = ScopedValue.newInstance();

    static void deliver() {
        System.out.println("delivered by " + USER.get());
    }

    public static void main(String[] args) {
        ScopedValue.where(USER, "Ada").run(() -> {
            deliver();                                                 // delivered by Ada
            ScopedValue.where(USER, "system").run(Main::deliver);      // delivered by system
            deliver();                                                 // delivered by Ada
        });
        System.out.println(USER.isBound());                            // false
    }
}
```

## STEPS Level 2: Working knowledge
How to use it:
1. Create the key as private static final. Whoever has no access to the key cannot read the value.
2. Bind at the entrance: in a filter, at the start of a job, when receiving a message.
3. Several values: where(A, a).where(B, b).run(...).
4. Read through a small class with a clear name, such as CurrentUser.id().
5. Use unchangeable values, preferably a record.
6. For a result: call instead of run.
7. At places that may also run without a binding: orElse or isBound.

When not:
8. If two methods call each other directly, take a parameter.
9. If the value has to change during the request, it is not suitable.
10. On Java 21 to 24, it needs the option enable-preview. Then wait.

## DIAGRAM Visible only within the call
Filter -> where USER is Ada : binds
where USER is Ada -> Controller : run
Controller -> Service : no parameter
Service -> Repository : no parameter
Repository -> CurrentUser get : reads Ada
where USER is Ada -> After the call : binding is gone

## TEXT Level 3: Advanced
The binding belongs to the block, not to the thread. There is no set and no remove. When run ends, even by an exception, the old state applies again. A value left behind by the previous request, a serious security problem with ThreadLocal in thread pools, cannot occur.

Other threads do not see the value. An executor, @Async or a CompletableFuture start without a binding. Only structured concurrency passes bindings on to its subtasks automatically, and that is still a preview in Java 27. Until then: read the value before, and bind it again in the other thread.

InheritableThreadLocal copies all values for each new thread. With 100,000 virtual threads, that costs memory. Scoped values are shared and not copied.

Laziness is dangerous. If you return a stream, a lambda or a future from the block, it is evaluated later, when the binding is gone: NoSuchElementException.

The value is only protected against replacement. If it is a changeable list, everybody can change its content.

The API has changed slightly during the previews. Old articles use runWhere and callWhere, which no longer exist. In the final version, orElse does not accept null.

Reading is fast, as the JVM keeps recently used values close to the thread. Many bindings nested deeply make it slower; bundle related values in one record.

## CODE Production example
The context of a request in one record, with a class as the only access. For another thread, the context is explicitly taken along.
```java
record RequestContext(String tenant, long userId, String traceId) {
    RequestContext {
        Objects.requireNonNull(tenant, "tenant");
        Objects.requireNonNull(traceId, "traceId");
    }
}

final class CurrentRequest {
    private static final ScopedValue<RequestContext> CONTEXT = ScopedValue.newInstance();

    private CurrentRequest() {}

    static void run(RequestContext context, Runnable action) {
        ScopedValue.where(CONTEXT, context).run(action);
    }

    static RequestContext get() {
        if (!CONTEXT.isBound()) {
            throw new IllegalStateException("Called outside of a request");
        }
        return CONTEXT.get();
    }

    static Runnable takeAlong(Runnable action) {
        RequestContext context = get();                    // read now, in this thread
        return () -> run(context, action);                 // bind again in the other one
    }
}

class ParcelService {
    private final Executor executor;

    ParcelService(Executor executor) { this.executor = executor; }

    void accept(String parcel, Consumer<String> audit) {
        executor.execute(CurrentRequest.takeAlong(() -> {
            RequestContext context = CurrentRequest.get();
            audit.accept(context.tenant() + "/" + context.userId() + " accepted " + parcel);
        }));
    }
}
```

## TABLE This or that
| Means | Strength | Choose when |
| Parameter | Visible, testable | Few layers, part of the business |
| Scoped value | Hidden context, safe | Java 25, user, trace, tenant |
| ThreadLocal | Works everywhere, libraries | Old versions, existing frameworks |
| Bean with request scope | Spring manages it | Web layer with Spring |

## TEXT Level 4: Architect
Hidden context is a loan. The signature no longer shows what a method needs, and a test fails with an exception that surprises. So limit it to things that really concern everybody: user, tenant, trace number. Data of the business belongs in parameters.

At the moment, most frameworks still use ThreadLocal: Spring Security, transactions, logging. You do not have to replace these. For your own context in new code on Java 25, scoped values are the better choice, and the access through a class of your own makes a later change simple.

## TEXT A design decision
A service for several tenants must add the tenant to every query. Option one: a parameter through all layers. Option two: ThreadLocal in a filter. Option three: a scoped value behind the class CurrentTenant.

On Java 25, the team chooses option three and makes the repository fail if no tenant is bound. This is the important part: a missing tenant leads to an error and never to data of all tenants. On Java 21, option two behind the same class would be right.

## LIST Common mistakes
- Lazy evaluation after the block. Binding is gone. Collect within it.
- Expecting the value in another thread. NoSuchElementException. Take it along.
- Data of the business as a scoped value. Hidden dependency. Parameter.
- Preview in production. API changes. Java 25 or ThreadLocal.
- Changeable object as the value. Shared state. Record.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is it for? | Context without parameters, for one call |
| Working | How does it end? | With the block, even with an exception |
| Advanced | Does another thread see it? | Only with structured concurrency |
| Architect | When a parameter instead? | Data of the business, few layers |

## LIST Remember
- Bound for one call, not for the thread.
- No set, no remove.
- Final since Java 25.
- Take it along to other threads yourself.
- Only for real context.

# Questions

## CODE_OUTPUT HARD
What does this program print with Java 25?
```java
import java.util.*;
import java.util.function.*;

public class Main {
    static final ScopedValue<String> USER = ScopedValue.newInstance();

    static String name() { return USER.isBound() ? USER.get() : "nobody"; }

    public static void main(String[] args) throws Exception {
        List<Supplier<String>> later = new ArrayList<>();
        ScopedValue.where(USER, "Ada").run(() -> {
            String now = name();
            later.add(() -> now);
            later.add(() -> name());
            Thread thread = new Thread(() -> System.out.println(name()));
            thread.start();
            try { thread.join(); } catch (InterruptedException e) { return; }
            ScopedValue.where(USER, "Bob").run(() -> System.out.println(name()));
            System.out.println(name());
        });
        later.forEach(supplier -> System.out.println(supplier.get()));
    }
}
```
ANSWER: `nobody`, `Bob`, `Ada`, `Ada`, `nobody`. A normal new thread does not see the binding. The inner binding only applies to its own block, after which `Ada` is valid again. At the end, the first supplier has remembered the text, while the second only asks after the block, when nothing is bound any more.
WHY: The last line is the typical error with lazy streams, callbacks and futures: they are created within the block and evaluated outside. The solution is to read the value within the block and pass it on.

## CODING MEDIUM
A service for several tenants has a class `CurrentTenant`. Write it with a `ScopedValue`: a method that executes an action with a result for a tenant, and a method for reading that fails with a clear message if no tenant is set. Nobody else may set the tenant directly.
ANSWER: The key is private, so binding is only possible through `callAs`. Reading checks `isBound` and throws an `IllegalStateException`. There is no default value on purpose.
WHY: A default such as "all" or an empty text would mean that a forgotten binding returns data of foreign tenants. With an exception, the error is noticed in the first test. The same class could work with `ThreadLocal` inside on older versions; then `finally` with `remove` would be mandatory.
EXAMPLE:
```java
final class CurrentTenant {
    private static final ScopedValue<String> TENANT = ScopedValue.newInstance();

    private CurrentTenant() {}

    static <T> T callAs(String tenant, Callable<T> action) throws Exception {
        if (tenant == null || tenant.isBlank()) {
            throw new IllegalArgumentException("tenant is missing");
        }
        return ScopedValue.where(TENANT, tenant).call(() -> action.call());
    }

    static String get() {
        if (!TENANT.isBound()) {
            throw new IllegalStateException("No tenant is set for this call");
        }
        return TENANT.get();
    }
}
```

## SCENARIO HARD
In a service with a thread pool, a customer saw the orders of another customer for a few seconds. The user is kept in a `ThreadLocal`, which a filter sets. How can this happen, how do you close the gap immediately, and would scoped values have prevented it?
ANSWER: The threads of the pool are used again. If the filter does not remove the value, for example because of an exception before `remove`, the next request in this thread still finds the old user. If this request sets none, because it follows another path, it works with the foreign identity.
- Immediately: `set` and `remove` in `try` and `finally`, in the outermost filter, and set or clear the value at the start of each request.
- Find out which paths do not set a user: errors, asynchronous continuation, health checks, tasks in other pools.
- The method for reading must fail if nothing is set.
- Treat it as a data protection incident: determine from logs who saw what, and inform the persons responsible. There may be a duty to report with a short time limit.
- A test with a pool of one thread: first request with a user and an exception, second without a user.
- With scoped values, this kind of error is impossible, since the binding ends with the call. But they need Java 25, and other threads do not get the value by themselves.
WHY: The error appears rarely and only under load, as it needs the same thread at the right moment. So it is seldom found by trying, but reliably with a single thread in the test.
