# Topic: Microservices

# Subtopic: Communication

# Lesson

## TEXT Big picture
As soon as an application consists of several services, the most important design question is how they talk to each other. There are basically two ways. Either one asks and waits for the answer, or one announces that something has happened and continues to work. The first is easy to understand and couples both in time: if the other one is not there, nothing works. The second makes services independent, but the result only arrives later, and errors are harder to see. Most systems need both. This group shows when which way fits, how REST and gRPC differ, and what needs to be considered with events so that nothing is lost and nothing happens twice.

## TEXT Level 1: Basics
Think of a telephone call and a notice board. With a call, you get an answer at once, but the other person must have time at this very moment. If they do not pick up, you are stuck.

On a notice board you write: "Hall 3 is closed today." Whoever is interested reads it, some at once, others after lunch. You do not know who reads it, and you do not have to wait. But you also cannot ask a question there and expect the answer immediately.

## TABLE Key terms
| Term | Meaning | Example |
| Synchronous | Caller waits | Ask for a price |
| Asynchronous | Caller continues | Send a confirmation |
| Query | Wants information | What is still free? |
| Command | Wants something done | Refund the money |
| Event | Reports a fact | Ticket sold |
| Broker | Station in between | Kafka, RabbitMQ |
| Temporal coupling | Both must run at once | Long call chain |

## CODE First example
The same notification twice. In the first case booking has to know and wait for everybody, in the second it only reports a fact.
```java
import java.util.*;
import java.util.function.Consumer;

public class Main {
    record TicketSold(String bookingId, int seats) {}

    /** A tiny notice board. A real broker also stores the events and delivers them again after failures. */
    static class Board {
        private final List<Consumer<TicketSold>> readers = new ArrayList<>();
        void subscribe(Consumer<TicketSold> reader) { readers.add(reader); }
        void publish(TicketSold event) {
            for (Consumer<TicketSold> reader : readers) {
                try { reader.accept(event); }
                catch (RuntimeException e) { System.out.println("reader failed: " + e.getMessage()); }
            }
        }
    }

    public static void main(String[] args) {
        Board board = new Board();
        board.subscribe(event -> System.out.println("mail for " + event.bookingId()));
        board.subscribe(event -> { throw new IllegalStateException("statistics is down"); });
        board.subscribe(event -> System.out.println("points for " + event.seats() + " seats"));
        board.publish(new TicketSold("b-501", 2));
        System.out.println("booking finished");
        // mail for b-501 / reader failed: statistics is down / points for 2 seats / booking finished
    }
}
```

## STEPS Level 2: Working knowledge
Deciding per communication:
1. Does the caller need the result to be able to continue? If yes: synchronous. The price, for example.
2. Is it a fact that others are interested in? Event.
3. Should somebody do something, but not immediately? Command via a queue.
4. Is it the same data again and again? Consider keeping a copy, updated by events.

For every synchronous call:
5. Time limit, always. A little longer than the slowest normal answer.
6. Repeat only if it is harmless, at most two or three times, with increasing pauses.
7. Decide what happens in case of failure: error, last known value, or without it.
8. Send trace number and token along.

For every event:
9. Name in the past tense, with id, time and version.
10. Assume that it arrives twice or in a different order.
11. Decide where faulty messages go.

## DIAGRAM Ask or announce
Need for exchange -> Answer needed now : first question
Answer needed now -> Synchronous call : yes
Answer needed now -> Fact or order : no
Fact or order -> Event for all : fact
Fact or order -> Command in queue : order
Synchronous call -> Keep a copy : too often

## TEXT Level 3: Advanced
With a chain of synchronous calls, times add up and availabilities multiply. If A calls B, B calls C, and each has a time limit of 3 seconds, A gives up while C is still calculating. So pass on the remaining time instead of beginning anew at each station.

Repetitions multiply too. If three levels each try three times, the last service receives 27 calls for one request, precisely when it is already overloaded. Repeat at only one level, preferably the outermost one that can do it safely, and limit the share of repetitions.

An event can carry little or much. Only the number: the receiver has to ask, and coupling is back. All data: the receiver is independent, but the event becomes a large public contract. A good middle course is the number plus what most readers need.

Choreography: each service reacts to events, and nobody has the overview. Orchestration: one coordinates and sends commands. Up to about three steps, the first is pleasant. After that, nobody can say any more what the process looks like.

Asynchronous does not mean faster. It means that the caller does not wait. The user must see that something is still in progress, and the page must be able to cope with it.

## CODE Production example
Passing on the remaining time instead of a new limit at each station. So nobody works on something that the caller has already given up.
```java
import java.time.*;
import java.util.function.Function;

/** Fixed at the entrance, for example 2 seconds, and passed on as a header. */
record Deadline(Instant end, Clock clock) {
    static Deadline after(Duration duration, Clock clock) { return new Deadline(clock.instant().plus(duration), clock); }

    /** The rest is transmitted as a duration, as the clocks of two machines differ. */
    static Deadline fromHeader(String remainingMillis, Duration maximum, Clock clock) {
        Duration duration = maximum;
        if (remainingMillis != null && remainingMillis.matches("\\d{1,9}")) {
            Duration wanted = Duration.ofMillis(Long.parseLong(remainingMillis));
            if (wanted.compareTo(maximum) < 0) duration = wanted;      // the caller may only shorten it
        }
        return after(duration, clock);
    }

    Duration remaining() {
        Duration rest = Duration.between(clock.instant(), end);
        return rest.isNegative() ? Duration.ZERO : rest;
    }

    String toHeader() { return String.valueOf(remaining().toMillis()); }

    /** Calls only if there is still enough time for a sensible answer. */
    <T> T call(Duration minimum, Function<Duration, T> work) {
        Duration rest = remaining();
        if (rest.compareTo(minimum) < 0) {
            throw new IllegalStateException("only " + rest.toMillis() + " ms left, call skipped");
        }
        return work.apply(rest);
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| JSON over HTTP or a binary protocol? | REST and gRPC |
| How do I extend a message compatibly? | REST and gRPC |
| How do I publish events safely? | Event-driven messaging |
| Twice, or in the wrong order? | Event-driven messaging |
| Several steps that belong together? | Data management, Saga pattern |
| What if the other one is sick? | Spring Cloud, Circuit breaker and resilience |

## TEXT Level 4: Architect
Draw the synchronous calls of a system as arrows. If there are chains longer than two or three, or circles, this is the first place to improve. Every arrow is a sentence: "I do not work if this one does not work."

Lay down few ways for the whole company, for example REST outside, gRPC or REST inside, and one broker. Five protocols mean five ways of monitoring, testing and securing.

Events are contracts just like interfaces. They need an owner, a description, and rules for compatible changes. As the readers are not known, breaking one is even more dangerous than with REST.

## TEXT A design decision
When a ticket is bought, mail, bonus points, statistics and accounting have to be informed. Option one: four calls one after the other. Option two: four calls in parallel. Option three: one event that all four read.

With options one and two, the purchase fails or becomes slower if one of them is sick, and every new reader requires a change in booking. The team chooses option three. Only payment remains synchronous, since the customer is waiting for it.

## LIST Common mistakes
- Everything synchronous. One failure stops all. Events for facts.
- Everything asynchronous. Simple questions become complicated. Ask if you need the answer.
- Repeating at every level. Avalanche. One level.
- Same time limit everywhere. Work for nobody. Pass on the rest.
- Event as a hidden command. Coupling. Facts in the past tense.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Synchronous or asynchronous? | Waiting, temporal coupling |
| Working | Event or command? | Fact, order, receiver |
| Advanced | What happens with repetitions? | Multiply, one level, pauses |
| Architect | How do you shorten chains? | Copies, events, cuts |

## LIST Remember
- Only wait for what you need now.
- Every arrow costs reliability.
- Facts as events, orders as commands.
- Pass on the remaining time.
- Repeat at one level only.

# Subtopic: Communication › REST and gRPC

# Lesson

## TEXT Big picture
REST with JSON is understood by everybody: browser, partner, command line. gRPC is a different approach: the interface is written in a file, code for both sides is generated from it, and messages travel in a compact binary form over HTTP/2. Calling a method on another computer then almost looks like a local call. Between internal services with many calls, this saves processor time and prevents typing errors in field names. In return, nobody can read the traffic by eye, and browsers need a translator. This lesson shows how a definition is structured, how it is extended without breaking anybody, how errors and time limits work, and how Spring Boot supports both.

## TEXT Level 1: Basics
JSON is like a letter in full sentences: "The first name is Ada, the number of seats is 2." Anybody can read it, even without preparation, but it is long.

gRPC is like a form with numbered boxes, of which both sides have a copy. Only "1: Ada, 2: 2" is transmitted. This is short and unambiguous. But without the form in your hand, you do not know what the 2 in box 2 means. And whoever renumbers the boxes causes confusion.

## TABLE Key terms
| Term | Meaning | Example |
| Protocol Buffers | Language for the form | film.proto |
| Field number | Identity of a field | = 2 |
| Stub | Generated client | ShowingsBlockingStub |
| Unary | One question, one answer | GetAvailability |
| Streaming | Many messages on one call | Watch |
| Deadline | Time limit that is passed on | 500 ms |
| Status | Result, own codes | NOT_FOUND |

## CODE First example
The definition is the contract. Java classes for client and server are generated from it during the build.
```protobuf
syntax = "proto3";
package cinema.v1;

option java_package = "cinema.v1";
option java_multiple_files = true;

service Showings {
  rpc GetAvailability (AvailabilityRequest) returns (Availability);
  rpc Watch (AvailabilityRequest) returns (stream Availability);   // server sends updates
}

message AvailabilityRequest {
  int64 showing_id = 1;
}

message Availability {
  int64 showing_id = 1;
  int32 free_seats = 2;
  optional int32 waiting_list = 3;      // optional: "missing" can be distinguished from 0
  reserved 4;                           // was used earlier, must never return
  reserved "price";
}
```

## STEPS Level 2: Working knowledge
Extending a definition without breaking anybody:
1. New fields get new numbers. Old clients ignore them.
2. Never change the number or the type of a field.
3. When deleting, mark number and name as reserved.
4. A missing field has its default: 0, empty text, false. If "missing" is important, use optional.
5. Enumerations begin with an UNSPECIFIED = 0.

Using it with Spring Boot 4.2:
6. The starter spring-boot-starter-grpc-server starts a server on port 9090.
7. A class with @GrpcService that extends the generated base class provides the methods.
8. For calls, use the client starter and a stub from a configured channel.
9. Set a deadline for every call. There is none by default, and a call can wait for ever.

Errors:
10. Status codes of its own: INVALID_ARGUMENT, NOT_FOUND, ALREADY_EXISTS, FAILED_PRECONDITION, UNAVAILABLE, DEADLINE_EXCEEDED.
11. Only repeat UNAVAILABLE without hesitation. With DEADLINE_EXCEEDED it is not known whether it was carried out.

## DIAGRAM From the definition to the call
Proto file -> Generator : during the build
Generator -> Client stub : typed methods
Generator -> Server base class : to be extended
Client stub -> HTTP/2 connection : binary, with deadline
HTTP/2 connection -> Server base class : many calls at once
Proto file -> Compatibility check : in the pipeline

## TEXT Level 3: Advanced
Only field numbers are transmitted, not names. So renaming a field is harmless for the binary format but breaks source code and the JSON form. If a number is used again for something else, old programs read nonsense without any error.

HTTP/2 keeps one connection open for all calls. An ordinary load balancer distributes connections and not calls, so everything ends up with one instance. Solutions: distribution in the client (round_robin with a DNS name that returns all instances), a proxy that understands HTTP/2 such as Envoy, or a service mesh. This is the most frequent surprise when introducing gRPC in Kubernetes.

Deadlines are passed on: if A gives B 500 ms, and B calls C, C only receives the rest, provided that the context is passed on. When it expires, all are informed and can stop working.

Four kinds of calls: unary, server streaming, client streaming and in both directions. Streaming is good for updates and large amounts, but more difficult to distribute, repeat and monitor. Do not use it to avoid paging.

Speed: messages are often a third to a half smaller than JSON, and conversion needs less processor time. If a call needs 40 ms in the database, nobody notices the 0.2 ms saved. gRPC is worthwhile with very many small calls, or because of the strict contract.

Browsers cannot speak gRPC directly. gRPC-Web with a proxy helps, or REST at the edge.

## CODE Production example
Server and client with correct errors and a deadline. The client translates technical results into the language of its own service.
```java
import cinema.v1.*;
import io.grpc.*;
import io.grpc.stub.StreamObserver;
import java.util.*;
import java.util.concurrent.TimeUnit;

// in Spring Boot: @GrpcService
class ShowingsEndpoint extends ShowingsGrpc.ShowingsImplBase {
    private final Map<Long, Integer> freeSeats;

    ShowingsEndpoint(Map<Long, Integer> freeSeats) { this.freeSeats = freeSeats; }

    @Override
    public void getAvailability(AvailabilityRequest request, StreamObserver<Availability> answer) {
        if (request.getShowingId() <= 0) {                        // 0 also means: the field was not set
            answer.onError(Status.INVALID_ARGUMENT.withDescription("showing_id must be positive").asRuntimeException());
            return;
        }
        Integer free = freeSeats.get(request.getShowingId());
        if (free == null) {
            answer.onError(Status.NOT_FOUND.withDescription("no showing " + request.getShowingId()).asRuntimeException());
            return;
        }
        answer.onNext(Availability.newBuilder().setShowingId(request.getShowingId()).setFreeSeats(free).build());
        answer.onCompleted();
    }
}

class AvailabilityClient {
    private final ShowingsGrpc.ShowingsBlockingStub stub;

    AvailabilityClient(Channel channel) { this.stub = ShowingsGrpc.newBlockingStub(channel); }

    /** Empty: there is no such showing. Exception: the service cannot answer at the moment. */
    OptionalInt freeSeats(long showingId) {
        try {
            Availability availability = stub.withDeadlineAfter(500, TimeUnit.MILLISECONDS)     // new for each call
                    .getAvailability(AvailabilityRequest.newBuilder().setShowingId(showingId).build());
            return OptionalInt.of(availability.getFreeSeats());
        } catch (StatusRuntimeException e) {
            return switch (e.getStatus().getCode()) {
                case NOT_FOUND -> OptionalInt.empty();
                case UNAVAILABLE, DEADLINE_EXCEEDED -> throw new IllegalStateException("showings not reachable", e);
                default -> throw e;
            };
        }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Browser, partners, public | REST with JSON | Everybody can do it |
| Internal, very many small calls | gRPC | Compact, typed |
| Several languages internally | gRPC | One contract, generated code |
| Continuous updates between services | gRPC streaming or events | No polling |
| Small team, few services | REST | One thing fewer to learn |

## TEXT Level 4: Architect
The strict contract is often the stronger argument than speed. The definition is in one place, the build fails if something does not fit, and a tool such as Buf reports every breaking change.

Introduce it only where there is a benefit, and keep a uniform standard. Two protocols mean two ways of monitoring, testing, securing and searching for errors.

Clarify the operation before: does the load balancer distribute calls? Can the monitoring see individual methods? Can somebody carry out a call by hand, for example with grpcurl? Without these, the first disturbance becomes long.

## TEXT A design decision
A price service is asked 20,000 times a second by three internal services, and 40 percent of its processor time goes into JSON. Option one: more instances. Option two: gRPC. Option three: fewer calls through batches and a short cache.

The team begins with option three: with batches of 50, 400 calls a second remain, and JSON hardly matters. gRPC is postponed. It would have made each call cheaper, but not the number smaller.

## LIST Common mistakes
- Field number reused. Wrong data without an error. reserved.
- No deadline. Waits for ever. For each call.
- Ordinary load balancer. One instance gets everything. Distribute per call.
- Everything as INTERNAL or UNKNOWN. Caller cannot react. Fitting status.
- Default 0 confused with "missing". Wrong decisions. optional.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is gRPC? | Contract, binary, HTTP/2 |
| Working | How do you extend a message? | New number, reserved |
| Advanced | Why is one instance overloaded? | One connection, L4 distribution |
| Architect | REST or gRPC? | Clients, contract, operation |

## LIST Remember
- The number is the identity of a field.
- Numbers are never reused.
- Always with a deadline.
- Distribute calls, not connections.
- First fewer calls, then faster ones.

# Questions

## MULTIPLE_CHOICE HARD
In a `.proto` file, the field `string coupon = 5;` was deleted a year ago. Now somebody adds `string seat_row = 5;`. What happens if an old client that still knows `coupon` communicates with the new server?
OPTIONS:
( ) The build of the server fails
( ) The call is refused with INVALID_ARGUMENT
(*) The server reads the coupon code of the old client as the seat row, without any error
( ) The field is ignored, since the name does not match
ANSWER: Only the number and the value are transmitted, not the name. Both are texts, so the value fits formally.
WHY: This is why `reserved 5; reserved "coupon";` should be left behind when deleting. The compiler then refuses to use the number again. If the types were different, the field would often be treated as unknown, which is noticed just as little.

## CODE_OUTPUT HARD
Three services call each other in a chain: A → B → C. Each one tries a failed call up to `attempts` times in total. C is down. What is printed?
```java
public class Main {
    static int calls;

    static boolean c() { calls++; return false; }

    static boolean b(int attempts) {
        for (int i = 0; i < attempts; i++) if (c()) return true;
        return false;
    }

    static boolean a(int attempts) {
        for (int i = 0; i < attempts; i++) if (b(attempts)) return true;
        return false;
    }

    public static void main(String[] args) {
        for (int attempts : new int[] {1, 3}) {
            calls = 0;
            for (int user = 0; user < 100; user++) a(attempts);
            System.out.print(calls + " ");
        }
        System.out.println();
    }
}
```
ANSWER: `100 900 `. With three attempts at two levels, each request becomes nine calls to C.
WHY: The avalanche hits a service that is already overloaded, and keeps it down even if the original cause is gone. Remedies: repeat at one level only, increasing pauses with a random part, a budget (for example, at most 10 percent additional calls), and a circuit breaker.

## CODING MEDIUM
Write a method that translates gRPC status codes into HTTP status codes for a gateway. Cover: OK, INVALID_ARGUMENT, UNAUTHENTICATED, PERMISSION_DENIED, NOT_FOUND, ALREADY_EXISTS, ABORTED, FAILED_PRECONDITION, RESOURCE_EXHAUSTED, UNAVAILABLE, DEADLINE_EXCEEDED. Everything else is 500.
ANSWER: A `switch` over the name of the code.
WHY: The assignment follows the usual convention of gRPC gateways. `FAILED_PRECONDITION` is mapped to 400 there, since repeating without a change does not help; some teams prefer 409 or 412. What matters is that it is uniform. If `UNAVAILABLE` became 500, clients would lose the information that repeating is worthwhile.
EXAMPLE:
```java
class GrpcToHttp {
    static int status(String grpcCode) {
        return switch (grpcCode) {
            case "OK" -> 200;
            case "INVALID_ARGUMENT", "FAILED_PRECONDITION" -> 400;
            case "UNAUTHENTICATED" -> 401;
            case "PERMISSION_DENIED" -> 403;
            case "NOT_FOUND" -> 404;
            case "ALREADY_EXISTS", "ABORTED" -> 409;
            case "RESOURCE_EXHAUSTED" -> 429;
            case "UNAVAILABLE" -> 503;
            case "DEADLINE_EXCEEDED" -> 504;
            default -> 500;
        };
    }
}
```

## SCENARIO HARD
After changing from REST to gRPC, one of five instances of the price service in Kubernetes is at 100 percent CPU, the others are idle. After restarting this instance, a different one is overloaded. What is the cause, and which solutions are there?
ANSWER: gRPC uses one long-lived HTTP/2 connection for all calls. The Kubernetes Service distributes only when a connection is established, so all calls of a client stay with the instance chosen once. With short-lived HTTP/1.1 connections, this was not noticed.
- Prove it: number of connections and calls per instance.
- Solution in the client: a headless Service, whose DNS name returns all instances, plus `round_robin` as the distribution strategy. In addition, a maximum age of connections on the server, so that new instances are found.
- Solution in between: a proxy that distributes per call (Envoy) or a service mesh. No change in the code, but more to operate.
- Test after the change: scale from 5 to 8 instances under load. Do the new ones receive calls?
- Record a metric per instance and set an alarm for uneven distribution.
WHY: Distribution at the level of connections (layer 4) and of calls (layer 7) are different things. The same problem occurs with other long-lived connections, such as WebSockets and connection pools with HTTP/2.

## THEORY MEDIUM
Why should every call between services have a time limit, and how do you choose its value?
ANSWER: Without a limit, threads and connections wait for a sick service until none are left, and the caller fails too although it is healthy. Choose the value according to measurement: a little above the 99th or 99.9th percentile of the normal duration, and less than the time the caller itself has. If the page has to be ready within 2 seconds, one call must not wait for 3.
WHY: Many libraries have no limit or a very high one by default. A time limit only for establishing the connection is not enough: the server may accept and never answer. With gRPC, the deadline applies to the whole call and can be passed on.

# Subtopic: Communication › Event-driven messaging

# Lesson

## TEXT Big picture
An event is a sentence in the past tense: "Ticket 501 was sold." Whoever writes it does not know who reads it. This is the attraction: tomorrow, a new service can join in without anybody changing the booking. But this freedom has a price. Messages may arrive twice, late or in a different order, and between "stored in the database" and "sent to the broker" there is a gap in which a crash causes them to disagree. These problems are the same in all systems, and so are their solutions. This lesson shows the outbox, idempotent readers, the choice of the key, and how to deal with messages that cannot be processed.

## TEXT Level 1: Basics
Think of the logbook of a ship. Everything that happens is entered there, one after the other. The cook reads it to know how many are on board, the captain because of the weather. Each has a bookmark of their own. If the cook was ill for a day, they continue reading at their bookmark.

If the cook forgets to move the bookmark, they read an entry twice. This must not lead to cooking twice. So they look: have I already dealt with this number?

## TABLE Key terms
| Term | Meaning | Example |
| Topic | Named log | bookings |
| Partition | Part with a fixed order | 0 to 11 |
| Key | Determines the partition | Booking number |
| Consumer group | Readers who share the work | mail-service |
| Offset | Bookmark | 4711 |
| Outbox | Table for messages to be sent | Same transaction |
| Dead letter topic | Place for what cannot be processed | bookings.dlt |

## CODE First example
The outbox pattern: the booking and the event are stored in the same transaction. A separate task sends what has not been sent.
```sql
create table outbox (
    id          bigint generated always as identity primary key,
    event_id    uuid        not null unique,
    topic       text        not null,
    message_key text        not null,
    payload     text        not null,
    created_at  timestamptz not null default now(),
    sent_at     timestamptz
);

begin;
insert into booking (id, showing_id, seats) values (501, 12, 2);
insert into outbox (event_id, topic, message_key, payload)
values ('3f1c9a52-0c55-4f5e-9d4b-0f6f1f3a7b11', 'bookings', '501', '{"type":"BookingCreated","id":501}');
commit;

-- the sending task, every 200 ms
select id, topic, message_key, payload from outbox
where sent_at is null order by id limit 100 for update skip locked;
```

## STEPS Level 2: Working knowledge
Sending:
1. Never write to the database and the broker separately. If one fails, they disagree. Use the outbox.
2. Every event has an id, type, version, time and the number of the thing.
3. Choose the key so that whatever needs an order ends up in the same partition: usually the number of the thing.

Reading:
4. First process, then move the bookmark. So nothing is lost, but something may arrive twice.
5. Therefore: store the event id in the same transaction as the effect. If it exists already, skip.
6. Ignore older versions: if version 5 has been processed, version 4 no longer matters.
7. Ignore unknown types and fields.

Errors:
8. Temporary, for example database not reachable: repeat with increasing pauses.
9. Permanent, for example unreadable: after a few attempts into the dead letter topic, with the reason.
10. Alarm if something arrives there, and a tool for sending it again.

Monitoring: the lag, meaning how far readers are behind the end.

## DIAGRAM Safe from the database to the reader
Booking -> Database : row and outbox
Database -> Sending task : unsent rows
Sending task -> Broker : may send twice
Broker -> Reader : in order per key
Reader -> Own database : effect and event id
Reader -> Dead letter topic : not processable

## TEXT Level 3: Advanced
"Exactly once" exists only within limits. Kafka offers transactions for reading, processing and writing inside Kafka. As soon as an email, a payment or another database is involved, only at least once plus idempotent processing helps.

Order only exists within a partition. If the number of partitions is changed, a key may land elsewhere, and old and new messages of a thing are in two partitions. So plan enough from the start.

A hot key, such as one very large customer, overloads one partition while the others are idle. A finer key helps if the order is not needed across the whole customer.

The outbox keeps the order only if one task sends per key. With several tasks and skip locked, it can be mixed up. A further trap: numbers are assigned at the insert but become visible at the commit, so a higher number may appear before a lower one. Filtering by "unsent" is robust, "greater than the last number" is not. An alternative is change data capture, for example Debezium, which reads the log of the database.

A blocked message holds up its whole partition. Either wait, if the order is essential, or put it aside in a retry topic. Then later messages of the same thing overtake it, and the reader has to be able to cope with that.

Changes to the format: readers live longer than you think, and old events are read again when something is rebuilt. Only extend compatibly, and check with a schema registry.

## CODE Production example
A reader that copes with repetitions and overtaking. Remembering and effect happen in one transaction.
```java
import java.sql.*;
import javax.sql.DataSource;

record StockChanged(String eventId, String filmId, long version, int available) {}

class StockProjection {
    enum Result { APPLIED, DUPLICATE, OUTDATED }

    private final DataSource dataSource;

    StockProjection(DataSource dataSource) { this.dataSource = dataSource; }

    Result handle(StockChanged event) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Result result = apply(connection, event);
                connection.commit();                       // only afterwards may the offset be moved
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();                     // the event will be delivered again
                throw e;
            }
        }
    }

    private Result apply(Connection connection, StockChanged event) throws SQLException {
        if (update(connection, "insert into processed_event (event_id) values (?) on conflict do nothing",
                event.eventId()) == 0) return Result.DUPLICATE;
        int changed = update(connection, """
                insert into stock (film_id, version, available) values (?, ?, ?)
                on conflict (film_id) do update set version = excluded.version, available = excluded.available
                where stock.version < excluded.version""", event.filmId(), event.version(), event.available());
        return changed == 1 ? Result.APPLIED : Result.OUTDATED;
    }

    private static int update(Connection connection, String sql, Object... values) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            return statement.executeUpdate();
        }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Many readers, reading again | Kafka | Log is kept |
| Distribute tasks, priorities | RabbitMQ, SQS | Queue with confirmation |
| Order per booking | Booking number as the key | Same partition |
| Change database and send | Outbox or CDC | One transaction |
| Caller needs the result | Synchronous call | Do not force events |

## TEXT Level 4: Architect
Events are a public interface with unknown readers. Every topic needs an owner, a description and a rule for compatible changes. A catalogue shows who reads what.

Decide how long events are kept. If new services are to be able to build up their data from them, a compacted topic with the latest state per key is needed, or a one-off export.

Personal data in a log that cannot be changed is difficult to delete. Send only numbers, or encrypt per person and delete the key.

And plan for the state in between: customers see that the points are not yet there. The business must know this and agree to it.

## TEXT A design decision
Booking stores in PostgreSQL and then sends to Kafka. After a crash, 40 bookings had no event, and the customers received no ticket. Option one: send first, then store. Option two: a transaction over both. Option three: outbox.

Option one creates events for bookings that do not exist. Option two is not supported by Kafka together with PostgreSQL in a practicable way. The team chooses option three. Messages may be sent twice, and the readers already check the event id.

## LIST Common mistakes
- Database and broker separately. They disagree. Outbox.
- Reader not idempotent. Two mails, twice the points. Event id.
- No key. Order random. Number of the thing.
- Unreadable message repeated for ever. Partition stands still. Dead letter.
- Lag not monitored. Customers notice it first. Alarm.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Event or message in a queue? | Log, several readers |
| Working | How do you avoid double processing? | Event id, transaction |
| Advanced | What does the outbox solve? | Two systems, crash |
| Architect | How do you change an event format? | Compatible, registry, catalogue |

## LIST Remember
- Events are facts in the past tense.
- At least once, so idempotent.
- Order only per key.
- Outbox for sending.
- Watch the lag and the dead letters.

# Questions

## THEORY MEDIUM
What is the difference between an event and a command? Give an example of an event that is really a hidden command.
ANSWER: A command asks a specific receiver to do something, may be refused, and is named in the imperative: `SendConfirmation`. An event states a fact that has already happened, is addressed to nobody in particular, and cannot be refused: `BookingPaid`. A hidden command would be the event `ConfirmationMailNeeded`: the sender knows that there is a mail service and what it should do.
WHY: The difference decides on the direction of dependency. With an event, readers depend on the sender, who does not know them. With a hidden command, the sender knows the process of the receiver, and any change to it affects both.

## CODE_OUTPUT HARD
A topic has three partitions, and each is processed by its own consumer. The key determines the partition. What is printed?
```java
import java.util.*;

public class Main {
    static List<List<String>> distribute(List<String> messages, boolean withKey) {
        List<List<String>> partitions = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        int next = 0;
        for (String message : messages) {
            String key = message.substring(0, 1);                       // "a" or "b"
            int partition = withKey ? key.hashCode() % 3 : next++ % 3;
            partitions.get(partition).add(message);
        }
        return partitions;
    }

    public static void main(String[] args) {
        List<String> messages = List.of("a created", "b created", "a paid", "a cancelled");
        System.out.println(distribute(messages, true));
        System.out.println(distribute(messages, false));
    }
}
```
ANSWER: `[[], [a created, a paid, a cancelled], [b created]]` and `[[a created, a cancelled], [b created], [a paid]]`. With a key, everything about `a` is in one partition in the right order. Without one, "a paid" is in a different partition than "a cancelled", and may be processed after it.
WHY: "a".hashCode() is 97, and 97 mod 3 is 1; for "b", it is 2. The remainder works here because these hash codes are positive; `Math.floorMod` is safer in general. Kafka uses a different hash function and distributes messages without a key in batches, but the principle is the same. The example also shows an uneven distribution: one partition remains empty.

## MULTIPLE_CHOICE HARD
A service stores a booking and then sends an event: `repository.save(booking); kafka.send(event);`, both in a method with `@Transactional`. Which statement is correct?
OPTIONS:
( ) `@Transactional` includes Kafka, so both succeed or neither does
( ) The event is only sent when the commit has succeeded
( ) The only risk is that the event is sent twice
(*) The event can go out although the commit fails afterwards, and after a crash following the commit it can be missing if it was still in the send buffer
ANSWER: The transaction covers only the database. `send` works in the background and knows nothing about the commit.
WHY: `@TransactionalEventListener(AFTER_COMMIT)` prevents events for bookings that do not exist, but the gap after the commit remains. Only the outbox (or change data capture) ensures that every stored booking also leads to an event. It is then sent at least once, so readers must be idempotent.

## CODING HARD
Write a class for repeating failed messages: temporary errors are repeated at most `maxAttempts` times with a doubled pause between them, permanent ones go straight to the dead letter store with the reason. The waiting is passed in as a function so that tests do not have to wait.
ANSWER: A loop with a counter. Permanent errors have a type of their own, everything else is considered temporary.
WHY: Blocking repetition keeps the order in the partition, but holds up everything behind it. It must therefore take less time in total than the broker permits between two polls (`max.poll.interval.ms`), since otherwise the consumer is considered dead. For longer pauses, use separate retry topics, in Spring Kafka `@RetryableTopic`.
EXAMPLE:
```java
import java.util.function.*;

class PermanentError extends RuntimeException {
    PermanentError(String message) { super(message); }
}

class RetryingHandler<M> {
    private final Consumer<M> handler;
    private final BiConsumer<M, String> deadLetters;
    private final LongConsumer pause;
    private final int maxAttempts;
    private final long firstPauseMillis;

    RetryingHandler(Consumer<M> handler, BiConsumer<M, String> deadLetters, LongConsumer pause,
                    int maxAttempts, long firstPauseMillis) {
        this.handler = handler;
        this.deadLetters = deadLetters;
        this.pause = pause;
        this.maxAttempts = maxAttempts;
        this.firstPauseMillis = firstPauseMillis;
    }

    /** Returns in any case, so that the offset can be moved. */
    void handle(M message) {
        long wait = firstPauseMillis;
        for (int attempt = 1; ; attempt++) {
            try {
                handler.accept(message);
                return;
            } catch (PermanentError e) {
                deadLetters.accept(message, "permanent: " + e.getMessage());
                return;
            } catch (RuntimeException e) {
                if (attempt == maxAttempts) {
                    deadLetters.accept(message, "after " + attempt + " attempts: " + e.getMessage());
                    return;
                }
                pause.accept(wait);
                wait *= 2;
            }
        }
    }
}
```

## SCENARIO HARD
Since this morning, customers have been receiving their tickets hours late. The lag of the mail service has grown to 400,000 messages. The service is running, CPU is at 5 percent, and there are no errors in the log. How do you find the cause, and how do you catch up?
ANSWER: Low CPU with a growing lag means that the consumer is waiting for something.
- Look at the lag per partition. If it is only one: a hot key or a message that is blocking. If it is all: processing is slow in general.
- Take a thread dump. Probably, all are waiting for the mail provider. How long does a call take at present compared with yesterday?
- Look for rebalancing: if processing a batch takes longer than `max.poll.interval.ms`, the consumer is excluded, the batch is delivered again, and there is no progress. This looks like "running without errors".
- Short term: a time limit for the provider, smaller batches, more consumers up to the number of partitions. More than that brings nothing.
- Process in parallel inside the consumer if the order is only required per customer, for example with virtual threads and a lane per key.
- Consider the order: new tickets for today's showings first, if necessary via a separate topic. A ticket for a showing that is already over does not need to be sent.
- Permanently: alarm for lag in time ("oldest message is 5 minutes old") instead of in numbers.
WHY: The number alone says little. 400,000 messages may be 2 minutes or 10 hours, depending on the speed. For customers, only the age counts.
