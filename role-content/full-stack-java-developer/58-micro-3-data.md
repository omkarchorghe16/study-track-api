# Topic: Microservices

# Subtopic: Data management

# Lesson

## TEXT Big picture
Dividing code is easy, dividing data is hard. In a single database, joins, foreign keys and transactions ensure that everything fits together, and nobody thinks about it. As soon as each service has its own, this help is gone. A list with film title, customer name and payment status suddenly concerns three services. "Book and pay" is no longer one step. The answer is not to rebuild the old conveniences over the network, but to ask of each rule: must it hold at once, or is it enough if it holds in a few seconds? This group shows the consequences: how to divide data, how to secure processes with several steps, and when separate models for reading and writing help.

## TEXT Level 1: Basics
Think of a family with one common wallet. Everybody sees at any time how much is in it. Now the children move out, and each has a wallet of their own. Nobody can simply reach into another's any more. If you want to know how much all have together, you have to ask, and by the time the last one answers, the first has already bought something.

In return, nobody has to ask for permission to buy a sandwich.

## TABLE Key terms
| Term | Meaning | Example |
| Owner | The only one who may change data | Booking service |
| Copy | Data of others for reading | Film title |
| Eventual consistency | Right after a short time | Seconds |
| Saga | Steps with undoing | Book, pay |
| CQRS | Separate models to read and write | List view |
| Event sourcing | Store the events, not the state | Account movements |

## CODE First example
A copy that is updated by events. The booking service can display its list without asking the film service, even if that one is down.
```java
import java.util.*;

public class Main {
    record FilmRenamed(int filmId, long version, String title) {}
    record TitleCopy(long version, String title) {}

    static final Map<Integer, TitleCopy> TITLES = new HashMap<>();

    static void on(FilmRenamed event) {
        TITLES.merge(event.filmId(), new TitleCopy(event.version(), event.title()),
                (old, now) -> now.version() > old.version() ? now : old);      // ignore outdated ones
    }

    public static void main(String[] args) {
        on(new FilmRenamed(7, 1, "Alein"));
        on(new FilmRenamed(7, 2, "Alien"));
        on(new FilmRenamed(7, 1, "Alein"));                                    // arrives again, late
        System.out.println(TITLES.get(7).title());                             // Alien
    }
}
```

## STEPS Level 2: Working knowledge
Going through the data of a new service:
1. For each kind of data: who decides on changes? This is the owner. Exactly one.
2. What do we need from others? Ask, or keep a copy?
3. A copy, if it is needed often, changes rarely, and may be a little old.
4. Ask, if it must be up to date or is needed rarely.
5. For each rule across services: must it hold at once? Then the data probably belongs in one service.
6. If not: how long may it be wrong, and what do we do if it was wrong?

With copies:
7. Update by events with version numbers.
8. Plan how to fill it the first time and how to rebuild it.
9. Compare regularly with the owner, and report differences.

For the user:
10. Show what is in progress: "payment is being confirmed".
11. After saving, show the person their own change at once, even if the list is not yet up to date.

## DIAGRAM Ask, copy or combine
Foreign data needed -> Must be current : first question
Must be current -> Ask the owner : yes
Must be current -> Needed often : no
Needed often -> Keep a copy : yes
Needed often -> Ask the owner : no
Ask the owner -> Same service instead : always together

## TEXT Level 3: Advanced
The CAP theorem says: if the network between two parts is interrupted, a system must choose between answering (possibly with old data) and refusing (consistent). In normal operation, the choice is a different one: fast or consistent. For each kind of data, decide what is worse: an old film title is harmless, an account balance is not.

Two-phase commit could bind several databases into one transaction. One coordinator asks everybody whether they are ready, and then gives the command. If it fails in between, everybody waits with locked rows. Many brokers and NoSQL databases do not support it at all. This is why it is hardly used between services.

Eventual does not mean "at some point, maybe". It is a promise that must be measured: 99 percent within 2 seconds, with an alarm.

"Read your own writes" is the minimum users expect. Ways: display the answer of the change directly, read from the owner for a short time, or send the version along and wait until the copy has reached it.

Reports over everything do not belong in the services. They send their events or changes to a common place for analyses, where joins are permitted again. This one is only for reading and belongs to nobody's operation.

## CODE Production example
Comparing a copy with its owner. Events get lost through errors sooner or later, and without this comparison nobody notices.
```java
import java.util.*;
import java.util.stream.Collectors;

record Versioned(String id, long version) {}

class Reconciliation {
    record Report(List<String> missing, List<String> outdated, List<String> orphaned) {
        boolean clean() { return missing.isEmpty() && outdated.isEmpty() && orphaned.isEmpty(); }
    }

    /** Both sides supply only number and version, in portions, so that millions can be compared as well. */
    static Report compare(Collection<Versioned> owner, Collection<Versioned> copy) {
        Map<String, Long> copied = copy.stream().collect(Collectors.toMap(Versioned::id, Versioned::version));
        List<String> missing = new ArrayList<>();
        List<String> outdated = new ArrayList<>();
        for (Versioned original : owner) {
            Long version = copied.remove(original.id());
            if (version == null) missing.add(original.id());
            else if (version < original.version()) outdated.add(original.id());
        }
        List<String> orphaned = new ArrayList<>(copied.keySet());        // deleted at the owner, still present here
        Collections.sort(missing);
        Collections.sort(outdated);
        Collections.sort(orphaned);
        return new Report(missing, outdated, orphaned);
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| How do I separate a common database? | Database per service |
| How do I replace a join? | Database per service |
| Several steps, one fails? | Saga pattern |
| Reading is slow and complicated? | CQRS and event sourcing |
| Is a complete history needed? | CQRS and event sourcing |
| How do events get out safely? | Communication, Event-driven messaging |

## TEXT Level 4: Architect
If you constantly look for tricks to keep two services consistent, the boundary is probably wrong. Merging is often the cheapest solution.

Talk to the business about delays. Developers think that everything must be right at once. The business has often lived with delays for decades: a transfer takes a day, and double bookings are settled at the counter.

Make consistency visible: delay of the copies, number of differences, processes that are stuck. These three figures belong on the dashboard of every system with divided data.

## TEXT A design decision
The booking list needs title, time and payment status. Option one: ask three services per page. Option two: booking keeps copies of title and time, and receives the payment status by event. Option three: a common database for reading.

Option one needs three healthy services and 300 ms. Option three again couples everybody to one format. The team chooses option two. If the payment status is important, for example at the entrance, the owner is asked.

## LIST Common mistakes
- Two services write the same data. Nobody knows what is right. One owner.
- Copy without a comparison. Drifts apart unnoticed. Reconcile daily.
- Transaction rebuilt over the network. Locks, failures. Saga.
- Users do not see their change. Click again. Show it at once.
- Reports by queries to all services. Slow, load. Separate store.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is eventual consistency? | Right after a short time |
| Working | Ask or copy? | Up to date, frequency |
| Advanced | Why no two-phase commit? | Locks, coordinator, support |
| Architect | How consistent must it be? | Per rule, with the business |

## LIST Remember
- One owner per kind of data.
- Copies are permitted, with a version.
- Decide per rule how fast.
- Compare regularly.
- Constant tricks point to a wrong boundary.

# Subtopic: Data management › Database per service

# Lesson

## TEXT Big picture
Two services on one database look like two programs but are one. If one renames a column, the other breaks. If one runs a heavy report, the other becomes slow. And nobody can say any more who may change what. This is why the rule is: each service has its own data, and others reach it only through its interface. This does not have to mean twenty database servers; a schema of its own with its own user is a good beginning. This lesson shows the levels of separation, how joins and foreign keys are replaced, how a common database is separated step by step, and when the rule may be broken.

## TEXT Level 1: Basics
Think of flats with a common kitchen. Somebody always moves the pots, somebody empties the fridge, and rearranging the cupboards needs a meeting of all residents.

With a kitchen of your own, you arrange it as you like. If the neighbour needs sugar, they ring the bell. They do not come in through the window and take it themselves. Ringing takes longer, but tomorrow you can put the sugar somewhere else without telling anybody.

## TABLE Key terms
| Term | Meaning | Example |
| Shared database | Several services, same tables | To be avoided |
| Schema per service | One server, separate rights | booking, payment |
| Database per service | Own server or instance | Full separation |
| Polyglot persistence | Fitting kind for each | PostgreSQL, Redis |
| API composition | Combine answers | Join in the program |
| Change data capture | Read changes from the log | Debezium |

## CODE First example
The first step on one server: a schema and a user per service. The database now refuses what was only an agreement before.
```sql
create role booking_app login password 'change-me';
create role payment_app login password 'change-me';

create schema booking authorization booking_app;
create schema payment authorization payment_app;

set role booking_app;
create table booking.ticket (id bigint primary key, seats int not null);

set role payment_app;
select * from booking.ticket;
-- ERROR:  permission denied for schema booking
```

## STEPS Level 2: Working knowledge
Replacing what the common database did:
1. Join for display: fetch both parts and combine them in the program. Ask in groups, never one by one.
2. Join for searching and sorting: a copy of the necessary fields, updated by events.
3. Foreign key: check when creating, and later react to the event "deleted".
4. Common transaction: move together, or a saga.
5. Common sequence: numbers of your own, preferably UUID.

Separating an existing database:
6. Find out who reads and writes which table. The logs of the database show it better than the code.
7. Assign an owner to every table. Split tables with several owners.
8. Divert foreign access to the interface, first writing, then reading.
9. Separate schema and rights. From now on nobody can go back.
10. Only then, if needed, move to a server of its own, for example by logical replication.

Per service: its own migrations with Flyway, its own backup, its own connection limit.

## DIAGRAM Separating step by step
Shared tables -> Assign owners : one per table
Assign owners -> Interface for others : no foreign SQL
Interface for others -> Own schema and user : enforced
Own schema and user -> Good enough : same server
Own schema and user -> Own server : load or risk

## TEXT Level 3: Advanced
The levels differ in what they protect. Separate schemas prevent foreign access to the structure, but not the competition for processor, memory and connections. A runaway query in one service slows down all. Only a server of its own prevents that, and costs money, backups and updates.

Joins in the program can be a trap: "all bookings of customers from Berlin, sorted by name, page 3". Without the customer data in the booking service, you would have to load everything. Sorting and filtering over several owners needs a common view: a copy or a search index.

Deleting: if a film is deleted, bookings that refer to it remain. Usually, deletion is a wrong picture of the business anyway. A film is taken out of the programme, but old tickets must still show its title.

Personal data must be deletable in all copies. So every service that keeps a copy must react to CustomerDeleted, and a list of all copies is necessary.

Different kinds of databases are possible, but each needs somebody who can operate it. PostgreSQL can also do documents, full text and simple queues. A second system should have a clear reason.

Backups no longer fit together: if service A is restored to 10:00 and B to 10:05, references point to nothing. Plan how to reconcile after a restore.

## CODE Production example
Replacing a join: load bookings, then all necessary films with one call. If the film service is down, the list appears nevertheless.
```java
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

record BookingRow(long id, int filmId, int seats) {}
record BookingLine(long id, String film, int seats) {}

class BookingOverview {
    private final Function<Integer, List<BookingRow>> bookingsOfCustomer;          // own database
    private final Function<Set<Integer>, Map<Integer, String>> filmTitles;         // one call for all
    private final Map<Integer, String> lastKnown = new java.util.concurrent.ConcurrentHashMap<>();

    BookingOverview(Function<Integer, List<BookingRow>> bookingsOfCustomer,
                    Function<Set<Integer>, Map<Integer, String>> filmTitles) {
        this.bookingsOfCustomer = bookingsOfCustomer;
        this.filmTitles = filmTitles;
    }

    List<BookingLine> forCustomer(int customerId) {
        List<BookingRow> rows = bookingsOfCustomer.apply(customerId);
        if (rows.isEmpty()) return List.of();
        Set<Integer> filmIds = rows.stream().map(BookingRow::filmId).collect(Collectors.toCollection(TreeSet::new));
        Map<Integer, String> titles = titles(filmIds);
        return rows.stream()
                .map(row -> new BookingLine(row.id(), titles.getOrDefault(row.filmId(), "Film no. " + row.filmId()), row.seats()))
                .toList();
    }

    private Map<Integer, String> titles(Set<Integer> filmIds) {
        try {
            Map<Integer, String> fresh = filmTitles.apply(filmIds);
            lastKnown.putAll(fresh);
            return fresh;
        } catch (RuntimeException e) {
            return lastKnown;                     // old titles are better than no list at all
        }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| First separation, small team | Schema and user per service | Cheap, enforced |
| Very different load | Own server | No competition |
| Display with foreign names | Composition in groups | Simple |
| Filter and sort over both | Copy by events | Database can do it |
| Reports over everything | Data warehouse | Joins permitted |

## TEXT Level 4: Architect
The rule serves independence. If a team owns two services that always change together, a common database is not a crime but a sign that there should be one service.

Set the default: a separate schema with its own user from the first day. This costs nothing and keeps all ways open. A server of its own is a decision about load, security or responsibility.

Plan the number of connections. Twenty services with ten instances and ten connections each are 2,000, far more than PostgreSQL likes. A pooler such as PgBouncer or smaller pools are needed.

## TEXT A design decision
Six services use one database with 90 tables. A change to the customer table takes four weeks. Option one: six new servers at once. Option two: schemas and owners first, then case by case. Option three: a "data service" that provides all tables via REST.

Option three is the common database with a detour. Option one is a big bang. The team chooses option two. After three months, five services are separated, and only the search gets a server of its own.

## LIST Common mistakes
- Reading foreign tables "just once". Bound for ever. Interface.
- Data service for everything. Bottleneck. Owner per subject.
- One call per row. N+1 over the network. In groups.
- Own database, no backup. Loss. Part of the service.
- Copies forgotten when deleting. Data protection. List and event.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why not one for all? | Coupling, load |
| Working | How do you replace a join? | Composition, copy |
| Advanced | Schema or own server? | Protection, cost |
| Architect | How do you separate an old one? | Owners, rights, steps |

## LIST Remember
- Foreign tables are taboo.
- Rights enforce what agreements do not.
- One schema each is a good beginning.
- Combine in groups.
- Copies belong on a list.

# Questions

## MULTIPLE_CHOICE MEDIUM
Two services share a database "only temporarily", but each uses its own tables. What is the most effective simple measure so that it stays that way?
OPTIONS:
( ) A note in the wiki
( ) A naming rule with a prefix for each table
(*) A separate schema and a separate database user per service, without rights to the other schema
( ) A weekly code review
ANSWER: The database then refuses foreign access. An error appears immediately during development and not years later when separating.
WHY: Agreements are broken under time pressure, and the join "just for this report" remains for years. With separate rights, moving to a different server later is mainly a matter of configuration.

## THEORY HARD
In the common database, a foreign key ensured that no booking refers to a film that does not exist. How do you replace this guarantee if films and bookings are in different services?
ANSWER: Not completely, and usually this is not necessary. When creating a booking, the service checks whether the film exists, by a call or in its copy. Later, films are not deleted but marked as withdrawn, so that references remain valid. The film service publishes this as an event, and booking decides what it means: no new bookings, old ones keep their title. A regular comparison finds references to nothing.
WHY: Between checking and saving, the film may be withdrawn. The business must decide whether that is bad; usually, the booking is cancelled later. Whoever needs the hard guarantee should keep both in one service.

## CODE_OUTPUT MEDIUM
Films and bookings come from two services and are combined in the program. What is printed?
```java
import java.util.*;

public class Main {
    static int calls = 0;

    static Map<Integer, String> titles(Collection<Integer> ids) {
        calls++;
        Map<Integer, String> all = Map.of(1, "Up", 2, "Alien");
        Map<Integer, String> found = new HashMap<>();
        for (int id : ids) if (all.containsKey(id)) found.put(id, all.get(id));
        return found;
    }

    public static void main(String[] args) {
        List<Integer> filmIdsOfBookings = List.of(2, 1, 2, 9);

        List<String> single = new ArrayList<>();
        for (int id : filmIdsOfBookings) single.add(titles(List.of(id)).get(id));
        System.out.println(single + " " + calls);

        calls = 0;
        Map<Integer, String> found = titles(new HashSet<>(filmIdsOfBookings));
        System.out.println(filmIdsOfBookings.stream().map(id -> found.getOrDefault(id, "?")).toList() + " " + calls);
    }
}
```
ANSWER: `[Alien, Up, Alien, null] 4` and `[Alien, Up, Alien, ?] 1`. Asking one by one costs four calls, and in a group only one. Film 9 does not exist, so a replacement text is necessary.
WHY: This is the N+1 problem over the network. With 100 rows and 5 ms per call, half a second is lost. The database used to do the inner join and simply left out rows without a film; now the program decides consciously how gaps are treated.

## CODING HARD
A service has to delete all data of a person, including the copies in other services. Write a coordinator that sends the order to all services, records confirmations, and after a period names those that have not confirmed. A repeated confirmation or order must do no harm.
ANSWER: For each deletion, keep the set of services that have not yet confirmed. The list of services is configured, since no one can know otherwise who holds copies.
WHY: Deleting is a process with several steps and needs proof. In production, the state is in a table and the order goes out via the outbox. The periods result from the law (as a rule, one month under the GDPR). Backups are a separate matter: there, the deletion is repeated after a restore.
EXAMPLE:
```java
import java.time.*;
import java.util.*;

class ErasureCoordinator {
    private record Request(Instant startedAt, Set<String> open) {}

    private final Set<String> servicesWithCopies;
    private final java.util.function.BiConsumer<String, String> sendOrder;     // service, person
    private final Clock clock;
    private final Map<String, Request> requests = new HashMap<>();

    ErasureCoordinator(Set<String> servicesWithCopies, java.util.function.BiConsumer<String, String> sendOrder, Clock clock) {
        this.servicesWithCopies = Set.copyOf(servicesWithCopies);
        this.sendOrder = sendOrder;
        this.clock = clock;
    }

    void erase(String personId) {
        Request request = requests.computeIfAbsent(personId,
                id -> new Request(clock.instant(), new TreeSet<>(servicesWithCopies)));
        List.copyOf(request.open()).forEach(service -> sendOrder.accept(service, personId));   // repeats only open ones
    }

    /** True as soon as everybody has confirmed. */
    boolean confirmed(String personId, String service) {
        Request request = requests.get(personId);
        if (request == null) throw new IllegalArgumentException("no erasure for " + personId);
        request.open().remove(service);
        return request.open().isEmpty();
    }

    Map<String, Set<String>> overdue(Duration limit) {
        Map<String, Set<String>> result = new TreeMap<>();
        requests.forEach((person, request) -> {
            if (!request.open().isEmpty() && request.startedAt().plus(limit).isBefore(clock.instant())) {
                result.put(person, Set.copyOf(request.open()));
            }
        });
        return result;
    }
}
```

## SCENARIO HARD
A monthly report joins 11 tables that belong to four services after the separation. The report's author demands read access to all four databases. What do you suggest?
ANSWER: The need is justified, but direct access would bring back the coupling: no service could change its tables any more.
- Build a separate store for analyses. Each service supplies its data there: as events, via change data capture, or as a nightly export.
- What is supplied is a public format with a description and owner, not the internal tables.
- In the store, joins, history and heavy queries are allowed, without load on the operation.
- Clarify how up to date it must be: for a monthly report, one night is easily sufficient.
- Short term, as a bridge: views in each service with exactly the necessary columns, on a read replica, with an end date.
- Consider data protection: does the report need names, or are numbers enough?
- Compare figures at the beginning: does the new report show the same as the old one for the last three months?
WHY: Operation and analysis have different needs. A common store for reading is not a violation of the principle as long as nobody writes to it and the format is a contract.

# Subtopic: Data management › Saga pattern

# Lesson

## TEXT Big picture
Buying a ticket consists of several steps: reserve the seat, collect the money, issue the ticket. In one database, this was one transaction. With three services, each step is final as soon as it is done. If the payment fails after the reservation, nobody clears up automatically. A saga is the answer: a sequence of local transactions, and for each one a counter-step that makes up for it. This sounds simple, but raises difficult questions. What if the counter-step fails? What do others see in the meantime? What about steps that cannot be undone? This lesson answers them and shows a coordinator that survives a crash.

## TEXT Level 1: Basics
Think of planning a holiday: first the flight, then the hotel, then the hire car. Each is booked with a different company. If no car is available, you do not simply disappear, but cancel the hotel and then the flight.

Cancelling is not the same as "never happened". There may be a fee, the hotel has already sent a confirmation, and for a moment nobody else could have the room. This is precisely the difference from a real transaction.

## TABLE Key terms
| Term | Meaning | Example |
| Local transaction | One step in one service | Reserve the seat |
| Compensation | Counter-step | Release the seat |
| Pivot | Point of no return | Money collected |
| Orchestration | One coordinates | Purchase process |
| Choreography | Everybody reacts to events | Without a leader |
| Semantic lock | Marked as "in progress" | status RESERVED |

## CODE First example
The principle in a few lines: remember for each successful step how to undo it, and in case of an error go backwards.
```java
import java.util.*;

public class Main {
    record Step(String name, Runnable action, Runnable compensation) {}

    static void run(List<Step> steps) {
        Deque<Step> done = new ArrayDeque<>();
        for (Step step : steps) {
            try {
                step.action().run();
                System.out.println("done: " + step.name());
                done.push(step);
            } catch (RuntimeException e) {
                System.out.println("failed: " + step.name() + " (" + e.getMessage() + ")");
                while (!done.isEmpty()) {
                    Step previous = done.pop();
                    previous.compensation().run();
                    System.out.println("undone: " + previous.name());
                }
                return;
            }
        }
    }

    public static void main(String[] args) {
        run(List.of(
                new Step("reserve seat", () -> {}, () -> {}),
                new Step("redeem voucher", () -> {}, () -> {}),
                new Step("collect money", () -> { throw new IllegalStateException("card refused"); }, () -> {})));
        // done: reserve seat / done: redeem voucher / failed: collect money (card refused)
        // undone: redeem voucher / undone: reserve seat
    }
}
```

## STEPS Level 2: Working knowledge
Designing a saga:
1. Write down the steps with the service, action and counter-action.
2. Find the pivot: the step after which it only goes forward. Usually the payment.
3. Order them: before the pivot, everything that can fail and can be undone. After it, only what will succeed sooner or later if repeated.
4. Move what cannot be undone, such as sending an email, to the end.

Making every step safe:
5. Each action and counter-action is idempotent, with the number of the saga as the key.
6. A counter-step must also work if the action never arrived.
7. Store the state after each step, in the same transaction as the outgoing command.

Deciding on the coordination:
8. Two to three steps: events are enough.
9. More, or with branches: an orchestrator with a table of the states.

Operation:
10. A time limit per step.
11. A list of stuck processes with the possibility of intervening by hand.

## DIAGRAM Buying a ticket as a saga
Start -> Reserve seat : can be undone
Reserve seat -> Collect money : reserved
Collect money -> Issue ticket : paid, pivot
Collect money -> Release seat : refused
Issue ticket -> Finished : repeat until done
Release seat -> Cancelled : customer informed

## TEXT Level 3: Advanced
A saga has no isolation. Others see intermediate states: a seat is taken although the payment will fail in a moment. The most important remedy is a semantic lock: the status RESERVED with an expiry says "do not rely on it yet". Others: change with differences instead of fixed values, so that the order does not matter, and read again before the pivot whether everything is still right.

Choreography has no central place. Each service knows which event it reacts to. This is loosely coupled, but the process is written down nowhere, and circles arise unnoticed. Orchestration makes it visible and testable. The danger is that the orchestrator gathers all the rules. It should only know the order, not how a price is calculated.

What if a counter-step fails? Repeat it, for hours if necessary. If it finally does not work, a person must decide. So every saga needs a state "needs attention" and an alarm.

Time limit without an answer: it is unknown whether the step was carried out. First ask, or send the counter-step anyway. It must then also be effective if the original arrives later: remember "cancelled" for this number and refuse the late action.

Tools such as Temporal, Camunda or Spring Statemachine take over state, repetition and time limits. For one saga with three steps, a table is enough. With ten processes, a tool is worthwhile.

## CODE Production example
A coordinator whose state is stored after each step. After a crash, it continues with resume, since every step may be repeated.
```java
import java.util.*;

record SagaState(String id, int next, Status status, String reason) {
    enum Status { RUNNING, COMPENSATING, COMPLETED, CANCELLED, NEEDS_ATTENTION }
}

interface SagaStore { void save(SagaState state); Optional<SagaState> find(String id); }

/** The id is the idempotency key: carrying out the same step twice has the effect of once. */
interface SagaStep { void execute(String sagaId); void compensate(String sagaId); }

/** Business refusal, as opposed to a temporary failure. */
class Refused extends RuntimeException { Refused(String reason) { super(reason); } }

class Orchestrator {
    private final List<SagaStep> steps;
    private final int pivot;                              // from this step on (index), only forward
    private final SagaStore store;

    Orchestrator(List<SagaStep> steps, int pivot, SagaStore store) {
        this.steps = List.copyOf(steps);
        this.pivot = pivot;
        this.store = store;
    }

    SagaState start(String id) {
        return store.find(id).orElseGet(() -> save(new SagaState(id, 0, SagaState.Status.RUNNING, null)));
    }

    /** Works until the end or until a temporary failure; a scheduler calls it again later. */
    SagaState resume(String id) {
        SagaState state = store.find(id).orElseThrow();
        while (state.status() == SagaState.Status.RUNNING) {
            if (state.next() == steps.size()) return save(with(state, state.next(), SagaState.Status.COMPLETED, null));
            try {
                steps.get(state.next()).execute(id);
                state = save(with(state, state.next() + 1, SagaState.Status.RUNNING, null));
            } catch (Refused refused) {
                boolean tooLate = state.next() > pivot;   // after the pivot, a refusal is a case for a person
                state = save(with(state, state.next(), tooLate ? SagaState.Status.NEEDS_ATTENTION
                        : SagaState.Status.COMPENSATING, refused.getMessage()));
            }
        }
        while (state.status() == SagaState.Status.COMPENSATING) {
            if (state.next() == 0) return save(with(state, 0, SagaState.Status.CANCELLED, state.reason()));
            steps.get(state.next() - 1).compensate(id);
            state = save(with(state, state.next() - 1, SagaState.Status.COMPENSATING, state.reason()));
        }
        return state;
    }

    private static SagaState with(SagaState s, int next, SagaState.Status status, String reason) {
        return new SagaState(s.id(), next, status, reason);
    }

    private SagaState save(SagaState state) { store.save(state); return state; }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Steps can be in one service | Local transaction | No saga at all |
| Two or three simple steps | Choreography | Little effort |
| Branches, time limits, many steps | Orchestration | Visible, testable |
| Many different processes | Workflow tool | State and repetition included |
| Step cannot be undone | At the end | After the pivot |

## TEXT Level 4: Architect
The best saga is the one that can be avoided. Check whether two steps can be moved into one service, or whether a reservation with expiry is sufficient, which clears up after itself.

Counter-steps are decisions of the business. Is a refund made in full? Is the voucher valid again, even if it has expired in the meantime? Developers cannot answer this alone.

Measure: number per state, duration, share of cancellations, oldest process still running. "Needs attention" must be on somebody's list, since otherwise money and tickets quietly remain there.

## TEXT A design decision
Seat, voucher and payment have to work together. Option one: collect the money first, as it is most important. Option two: reserve seat and voucher first, then the payment. Option three: everything at the same time.

With option one, money has to be refunded whenever the hall is full, which costs fees and annoys. Option three creates many combinations of errors. The team chooses option two: the reservation expires after 15 minutes by itself, so even a crashed process does not block anything permanently.

## LIST Common mistakes
- Compensation forgotten. Seats blocked for ever. Counter-step plus expiry.
- State only in memory. Lost in a crash. Store each step.
- Steps not idempotent. Paid twice. Number of the saga.
- Email before the pivot. Cannot be recalled. At the end.
- Nobody looks after stuck ones. Money lost. Alarm and list.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a compensation? | Counter-step, no rollback |
| Working | Choreography or orchestration? | Number of steps, overview |
| Advanced | What is missing compared with ACID? | Isolation, semantic lock |
| Architect | How do you order the steps? | Undoable, pivot, repeatable |

## LIST Remember
- Undoing is not "never happened".
- First what can be undone, then the pivot.
- Every step is idempotent and stored.
- Reservations with an expiry clear up themselves.
- Somebody must look after what is stuck.

# Questions

## MULTIPLE_CHOICE HARD
A saga for buying tickets has the steps: reserve seat, collect money, send ticket by email, add bonus points. Which order and which pivot are the best?
OPTIONS:
( ) Send ticket, reserve seat, collect money, points; pivot: ticket
( ) Collect money, reserve seat, send ticket, points; pivot: money
(*) Reserve seat, collect money, send ticket, points; pivot: money
( ) Points, reserve seat, collect money, send ticket; pivot: seat
ANSWER: The reservation can be undone free of charge and fails most often, so it is first. After the money has been collected, only steps follow that succeed sooner or later when repeated.
WHY: An email cannot be recalled, so it never belongs before the pivot. If the money came first, every full hall would lead to a refund. Points at the beginning would have to be withdrawn again, and the customer might already have used them.

## THEORY HARD
A saga is not isolated: other processes see intermediate states. Give an example of a resulting problem and two countermeasures.
ANSWER: Example: a voucher is redeemed, then the payment fails, and it is released again. In between, the customer opened the page and saw "voucher already used", or a report counted it. Or: two sagas read the same credit and both consider it sufficient. Countermeasures: a semantic lock, meaning a status such as `PENDING` that tells others that the value is provisional; changes as differences (`balance - 20`) with a condition instead of overwriting; reading and checking again immediately before the pivot; a version number that fails in case of changes.
WHY: In terms of ACID, a saga offers atomicity in the sense of "all or compensated", consistency at the end, and durability per step. The I is missing, and it has to be rebuilt in the business logic where needed.

## CODING HARD
A cancellation of a reservation can arrive **before** the reservation itself, for example if the reservation was delayed in the queue. Write the seat service so that such a late reservation is no longer carried out. Both operations are idempotent.
ANSWER: The cancellation leaves a mark, even if there is nothing to cancel. The reservation checks this mark.
WHY: Without the mark, the cancellation would do nothing ("not found"), and the late reservation would block the seats for ever, since the saga has long been finished. In a database, both are one row with a status, and the insert with `on conflict` decides. The marks can be deleted after a few days, when no late messages are possible any more.
EXAMPLE:
```java
import java.util.*;

class SeatReservations {
    enum Status { RESERVED, CANCELLED }
    private record Entry(Status status, int seats) {}

    private final Map<String, Entry> bySaga = new HashMap<>();
    private int free;

    SeatReservations(int free) { this.free = free; }

    /** False: not enough seats, or the saga has already been cancelled. */
    synchronized boolean reserve(String sagaId, int seats) {
        Entry existing = bySaga.get(sagaId);
        if (existing != null) return existing.status() == Status.RESERVED;     // repetition or too late
        if (seats > free) return false;
        free -= seats;
        bySaga.put(sagaId, new Entry(Status.RESERVED, seats));
        return true;
    }

    synchronized void cancel(String sagaId) {
        Entry existing = bySaga.put(sagaId, new Entry(Status.CANCELLED, 0));
        if (existing != null && existing.status() == Status.RESERVED) free += existing.seats();
    }

    synchronized int free() { return free; }
}
```

## CODE_OUTPUT MEDIUM
What is printed? Note which steps are undone and in which order.
```java
import java.util.*;

public class Main {
    static String run(List<String> steps, String failing) {
        StringBuilder log = new StringBuilder();
        Deque<String> done = new ArrayDeque<>();
        for (String step : steps) {
            if (step.equals(failing)) {
                log.append("!").append(step);
                while (!done.isEmpty()) log.append(" -").append(done.pop());
                return log.toString();
            }
            log.append("+").append(step).append(" ");
            done.push(step);
        }
        return log.append("ok").toString();
    }

    public static void main(String[] args) {
        System.out.println(run(List.of("seat", "voucher", "money"), "money"));
        System.out.println(run(List.of("seat", "voucher", "money"), "seat"));
        System.out.println(run(List.of("seat", "voucher", "money"), "none"));
    }
}
```
ANSWER: `+seat +voucher !money -voucher -seat`, `!seat`, `+seat +voucher +money ok`. The steps are undone in the reverse order, and the failed step itself is not.
WHY: In reality, the last point is dangerous: if `money` failed because of a timeout, it is unknown whether it took place. Then it must be compensated as well or clarified by asking. "Failed" and "unknown" have to be distinguished.

## THEORY MEDIUM
When do you choose choreography and when orchestration? Name the main disadvantage of each.
ANSWER: Choreography, in which each service reacts to events of the others, suits short processes with two or three steps and few branches. Disadvantage: the process is not written down anywhere, is hard to follow and test, and circles can arise. Orchestration, in which a coordinator sends commands and evaluates answers, suits longer processes with branches, time limits and compensation. Disadvantage: a further component that everything depends on, and which tends to attract business rules.
WHY: Both can be mixed: an orchestrator for the core of the purchase, and events for everything that merely follows, such as points and statistics. A sign for changing over is when nobody can answer the question "what happens after a refused payment?" without reading four repositories.

## SCENARIO HARD
In accounting, it is noticed that in 60 cases a month the money was collected, but no ticket was issued. The purchase is a saga with an orchestrator whose state is kept in memory. How do you proceed?
ANSWER: The money is the pivot, and after it processes disappear, probably on restarts and releases.
- Immediately: find those affected by comparing payments with tickets, issue the tickets or refund the money. Check daily until it is solved.
- Confirm the cause: do the times match releases or crashes?
- Store the state in a table, after each step, together with the next command in the outbox.
- On starting, and every minute, resume processes that have not continued for a while. For this, all steps must be idempotent: collect with the number of the saga as the key at the payment provider.
- After the pivot: repeat issuing the ticket until it succeeds; after several hours, status "needs attention" with an alarm.
- Shut down cleanly: accept no new ones, finish or store running ones.
- Test: kill the process after every single step and check that it ends correctly after a restart.
- Keep the daily comparison permanently, as a safety net.
WHY: A saga without a stored state only offers the appearance of safety. The test with the kill after each step is the only one that proves the property that matters.

# Subtopic: Data management › CQRS and event sourcing

# Lesson

## TEXT Big picture
A bank does not store "balance: 240". It stores every deposit and withdrawal, and the balance is calculated from them. So it can prove at any time how it came about. This is event sourcing. And if hundreds of different views are needed, each is prepared separately: account statement, annual overview, warning in case of low balance. This is CQRS: one model for changing, others for reading. The two patterns are often mentioned together, but are independent. Both solve real problems, and both are regularly used where a simple table would do. This lesson explains how they work, what they cost, and how to recognise the cases in which they are worthwhile.

## TEXT Level 1: Basics
Think of a game of chess. You can photograph the board: that is the state. Or you can write down all the moves: e4, e5, Nf3. From the moves, the board can be set up again at any moment of the game, and you can see why it looks like this. From the photo, you cannot get back to the moves.

And reading: a newspaper prints only the final position, a trainer wants the moves with comments. Both come from the same list, but are prepared differently.

## TABLE Key terms
| Term | Meaning | Example |
| Command | Wants to change something | Reserve seats |
| Event | Has happened, unchangeable | SeatsReserved |
| Stream | All events of one thing | Showing 12 |
| Projection | View built from events | Free seats |
| Snapshot | State in between | After 1,000 events |
| Rebuild | Create a view anew | From the first event |

## CODE First example
The state is the result of all events. Whoever stops earlier sees the past.
```java
import java.util.*;

public class Main {
    sealed interface Event permits Reserved, Released {}
    record Reserved(int seats) implements Event {}
    record Released(int seats) implements Event {}

    static int free(int capacity, List<Event> events) {
        int free = capacity;
        for (Event event : events) {
            free += switch (event) {
                case Reserved r -> -r.seats();
                case Released r -> r.seats();
            };
        }
        return free;
    }

    public static void main(String[] args) {
        List<Event> events = List.of(new Reserved(4), new Reserved(2), new Released(4));
        System.out.println(free(80, events));                 // 78: today
        System.out.println(free(80, events.subList(0, 2)));   // 74: before the cancellation
    }
}
```

## STEPS Level 2: Working knowledge
Levels of CQRS, from cheap to expensive:
1. Separate classes for changing and reading, same tables. This is almost always useful.
2. Views or read-only queries that skip the entities.
3. A separate table for reading, updated in the same transaction.
4. A separate store such as a search index, updated by events. Now reading lags behind.

Event sourcing step by step:
5. Load all events of the stream, and calculate the state.
6. Check the command against this state.
7. Append new events, on condition that the stream still has the expected version. If not, somebody was faster: load again.
8. Projections read the events and update their tables, each with its own position.

What needs to be considered:
9. Events are never changed. Mistakes are corrected by a further event.
10. Projections must be able to be deleted and rebuilt.
11. Never carry out side effects, such as emails, when rebuilding.

## DIAGRAM Writing and reading separated
Command -> Aggregate : check rules
Aggregate -> Event store : append
Event store -> Projection list : in order
Event store -> Projection statistics : in order
Projection list -> Query : fast, slightly old
Event store -> Aggregate : load the past

## TEXT Level 3: Advanced
CQRS without event sourcing is common: the state is in normal tables, and a search index is supplied via the outbox. Event sourcing without CQRS, on the other hand, hardly works, since a question such as "all showings with more than 10 free seats" cannot be answered from streams.

Snapshots shorten loading, but are only an optimisation. First measure: 500 small events are loaded in a few milliseconds. Better is often a shorter stream, for example one per showing instead of one per cinema.

Old events live for ever, and the code must be able to read every version ever written. Upcasting converts old ones into the present form when reading. Therefore choose small and business-like events: AddressCorrected instead of CustomerUpdated with 40 fields.

Data protection and unchangeable events contradict each other. The usual solution: personal data is encrypted with a key per person, and for deletion the key is destroyed. Or it is kept outside, and the event only contains the number.

Order: within a stream, it is guaranteed; across all, depending on the store. A projection over several streams must be able to cope with that.

PostgreSQL is sufficient as an event store: a table with stream, version and a unique constraint on both. Kafka is not well suited to it, since it cannot check the expected version when appending.

## CODE Production example
An event store with a check of the expected version, and a projection that can be rebuilt at any time.
```java
import java.util.*;
import java.util.function.Consumer;

record StoredEvent(long position, String stream, int version, Object data) {}

class ConcurrentChange extends RuntimeException { ConcurrentChange(String message) { super(message); } }

class EventStore {
    private final List<StoredEvent> log = new ArrayList<>();
    private final Map<String, Integer> versions = new HashMap<>();

    /** In SQL: the unique constraint on (stream, version) refuses the second one. */
    synchronized void append(String stream, int expectedVersion, List<?> events) {
        int current = versions.getOrDefault(stream, 0);
        if (current != expectedVersion) {
            throw new ConcurrentChange(stream + " is at version " + current + ", expected " + expectedVersion);
        }
        for (Object event : events) log.add(new StoredEvent(log.size() + 1L, stream, ++current, event));
        versions.put(stream, current);
    }

    synchronized List<StoredEvent> stream(String stream) {
        return log.stream().filter(event -> event.stream().equals(stream)).toList();
    }

    synchronized List<StoredEvent> after(long position, int limit) {
        return log.stream().skip(position).limit(limit).toList();
    }
}

/** View with its own position. In a database, both are stored in the same transaction. */
class Projection {
    private final EventStore store;
    private final Consumer<StoredEvent> handler;
    private final Runnable clear;
    private long position = 0;

    Projection(EventStore store, Consumer<StoredEvent> handler, Runnable clear) {
        this.store = store;
        this.handler = handler;
        this.clear = clear;
    }

    void catchUp() {
        List<StoredEvent> batch;
        while (!(batch = store.after(position, 100)).isEmpty()) {
            for (StoredEvent event : batch) {
                handler.accept(event);
                position = event.position();
            }
        }
    }

    void rebuild() {
        clear.run();
        position = 0;
        catchUp();
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Form with a few rules | Normal table | Everything else is ballast |
| Reading very different from writing | CQRS with an own view | Both simple |
| Who changed what and when | Audit table | Often enough |
| History is the business | Event sourcing | Account, stock, bets |
| Search and filters | Index by events | Fast, slightly behind |

## TEXT Level 4: Architect
Event sourcing is a decision for one area, never for the whole system. Use it where the way to the state is itself valuable: money, stock, contracts, tickets with a dispute. For master data, it only costs.

The price is permanent: versions of events, rebuilding of projections, unfamiliar searching for errors, training for each new person. The way back is expensive. So first ask whether a history table with user, time and old value would be enough.

With CQRS, start at level one or two, and only go further when a measurement shows that it is needed.

## TEXT A design decision
The admission wants to know in disputes why a seat was given away twice. Option one: event sourcing for the entire application. Option two: only for showings and their seats. Option three: a log table filled by triggers.

Option three shows what was changed, but not why. Option one also affects films and customers, where nobody needs it. The team chooses option two. Films remain normal tables.

## LIST Common mistakes
- Event sourcing everywhere. Effort without benefit. One area.
- Technical events such as RowUpdated. Say nothing. Business terms.
- No version check when appending. Double reservation. Expected version.
- Emails sent when rebuilding. Thousands of messages. Separate side effects.
- Personal data in events. Cannot be deleted. Number or key.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is event sourcing? | Store events, calculate state |
| Working | Do you need both together? | No, CQRS alone is common |
| Advanced | How do you prevent conflicts? | Expected version |
| Architect | When is it worthwhile? | History is the business |

## LIST Remember
- The state follows from the events.
- Events are never changed.
- Projections are disposable.
- CQRS begins with two classes.
- First ask whether a history table is enough.

# Questions

## CODE_OUTPUT MEDIUM
What is printed?
```java
import java.util.*;

public class Main {
    record Event(String type, int amount) {}

    static int balance(List<Event> events) {
        int balance = 0;
        for (Event e : events) {
            switch (e.type()) {
                case "sold" -> balance += e.amount();
                case "refunded" -> balance -= e.amount();
                case "corrected" -> balance += e.amount();
                default -> { }
            }
        }
        return balance;
    }

    public static void main(String[] args) {
        List<Event> log = new ArrayList<>(List.of(new Event("sold", 200), new Event("refunded", 50)));
        log.add(new Event("viewed", 999));
        System.out.println(balance(log));
        log.add(new Event("corrected", -20));
        System.out.println(balance(log) + " " + balance(log.subList(0, 1)) + " " + log.size());
    }
}
```
ANSWER: `150`, then `130 200 4`. Unknown types such as "viewed" are ignored. The correction is a further event and does not change an old one, so the earlier state can still be calculated.
WHY: Unknown types can be new ones that an older program version does not yet know. Ignoring them silently is right for projections, whereas an aggregate that makes decisions should rather stop, since it might be missing a rule.

## MULTIPLE_CHOICE HARD
Two users reserve the last seat at the same time in an event-sourced system. Both load the stream at version 41, both see one free seat. What prevents double allocation?
OPTIONS:
( ) The projection "free seats" is locked
( ) The events are sorted by time later, and the second one is deleted
(*) Both append with "expected version 41"; the second append fails, that request loads again and sees that nothing is free
( ) The snapshot is created anew
ANSWER: The combination of stream and version is unique. Only one event can have version 42.
WHY: This is optimistic locking, applied to an append-only log. For it to work, the rule must concern exactly one stream, which is why the showing is the aggregate and not the individual booking. A check against the projection would be worthless, since it lags behind.

## CODING HARD
Write a projection "free seats per showing" that can process events several times and be rebuilt. Events: `ShowingOpened(id, capacity)`, `Reserved(id, seats)`, `Released(id, seats)`. Each event has an increasing position. The projection must recognise a gap in the positions.
ANSWER: The last position is stored together with the data. Lower or equal positions are skipped, and a jump by more than one is an error.
WHY: With a normal broker, gaps do not have to be errors, but in your own store with consecutive positions they show that an event was overlooked. With PostgreSQL sequences, gaps arise through rolled-back transactions, and higher numbers can become visible earlier than lower ones. There, a position by itself is not sufficient, and reading must stay behind the oldest running transaction.
EXAMPLE:
```java
import java.util.*;

sealed interface SeatEvent permits ShowingOpened, Reserved, Released {}
record ShowingOpened(int id, int capacity) implements SeatEvent {}
record Reserved(int id, int seats) implements SeatEvent {}
record Released(int id, int seats) implements SeatEvent {}

class FreeSeats {
    private final Map<Integer, Integer> free = new TreeMap<>();
    private long position = 0;

    /** False if the event had already been processed. */
    boolean on(long eventPosition, SeatEvent event) {
        if (eventPosition <= position) return false;
        if (eventPosition != position + 1) {
            throw new IllegalStateException("gap: after " + position + " came " + eventPosition);
        }
        switch (event) {
            case ShowingOpened e -> free.put(e.id(), e.capacity());
            case Reserved e -> free.merge(e.id(), -e.seats(), Integer::sum);
            case Released e -> free.merge(e.id(), e.seats(), Integer::sum);
        }
        position = eventPosition;
        return true;
    }

    void reset() {
        free.clear();
        position = 0;
    }

    Map<Integer, Integer> view() { return Map.copyOf(free); }
}
```

## THEORY HARD
A person demands the deletion of their data. Your event store is unchangeable, and the events contain name and email address. What possibilities are there?
ANSWER: Best is to provide for it beforehand: events contain only a customer number, and name and address are in a normal table that can be deleted. If the data must be in the event: encrypt it with a key per person, and destroy the key for deletion (crypto-shredding). For existing events with plain data, only a migration remains: copy the store, remove the fields, replace the old one. After each variant, rebuild the projections, snapshots and copies in other services.
WHY: Whether destroyed keys count as deletion should be clarified with data protection. The events themselves may often be kept, since accounting periods apply to them, but without unnecessary personal data. "Our system cannot do that" is not an accepted answer.

## SCENARIO HARD
Users complain: after booking, they are redirected to "My bookings", but the new booking is missing. After reloading, it is there. The list comes from a projection that lags behind by 300 ms on average. What do you change?
ANSWER: The system is working as designed, but nobody has considered what the user sees.
- Simplest solution: the answer to the booking contains the new booking, and the front end adds it to the list itself, marked as "being confirmed".
- Or: after the change, show the detail page, which is read from the write side, and not the list.
- Or: the answer contains the position of the event. The list is queried with "at least position 4711", and the server waits up to a second for the projection to get there.
- For lists that are small and only concern the person, consider reading directly from the write model. Not every view needs a projection.
- Do not simply wait 500 ms in the front end: this is too long on average, and too short exactly under load.
- Measure the delay of the projection, with an alarm above 2 seconds.
WHY: Eventual consistency is first of all a question of the interface. Users accept that others see their booking later, but not that their own action has apparently disappeared. Then they book a second time.
