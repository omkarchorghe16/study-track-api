# Topic: Spring Framework and Spring Boot

# Subtopic: Spring Data JPA › Transactions with @Transactional

# Lesson

## TEXT Big picture
A rental consists of several steps: mark the bike as taken, create the booking, charge the deposit. If the program stops in the middle, the data contradicts itself. A database transaction makes one step of it: everything or nothing. With plain JDBC, you must begin, commit and roll back yourself, in each method and in each case of error. Spring takes this over with one annotation. The convenience has a price: the annotation follows rules that are not visible in the code, and whoever does not know them believes in a protection that is not there.

## TEXT Level 1: Basics
Think of a shopping basket at the checkout. Either you pay for everything and leave with it, or the purchase is cancelled and everything goes back on the shelf. There is no half purchase.

@Transactional opens the checkout when the method begins and closes it at the end. If an exception flies out, it is cancelled. Which exceptions count is the first surprise, as we shall see.

## TABLE Key terms
| Term | Meaning | Example |
| Commit | Make all changes valid | End of the method |
| Rollback | Undo all changes | RuntimeException |
| Propagation | What if one is already running? | REQUIRED joins it |
| Isolation | What is visible of others | READ_COMMITTED |
| readOnly | Only reading is intended | Lists |
| rollbackFor | Exceptions that also undo | Exception.class |

## CODE First example
Both changes belong together. If the second one fails, the first is undone as well. The annotation belongs on the public method of the service.
```java
@Entity
class Account {
    @Id Long id;
    int balance;
}

interface AccountRepository extends JpaRepository<Account, Long> {}

@Service
class TransferService {
    private final AccountRepository accounts;

    TransferService(AccountRepository accounts) { this.accounts = accounts; }

    @Transactional
    public void transfer(long from, long to, int amount) {
        Account source = accounts.findById(from).orElseThrow();
        if (source.balance < amount) {
            throw new IllegalStateException("Not enough money");
        }
        source.balance -= amount;
        accounts.findById(to).orElseThrow().balance += amount;
    }
}
```

## STEPS Level 2: Working knowledge
What happens at a call:
1. The caller has a proxy, not your object.
2. The proxy asks the transaction manager. If none is running, it takes a connection from the pool and begins.
3. The connection is bound to the thread. All repositories use it.
4. Your method runs.
5. At a normal end, Hibernate writes the changes, and the database commits.
6. At a RuntimeException or an Error, it is rolled back. At a checked exception, it is committed.

Rules for daily work:
7. Put it on the service, not on the controller or the repository.
8. Methods that only read get readOnly = true.
9. Keep transactions short: no web calls, no mails, no waiting in them.
10. Set rollbackFor = Exception.class if you use checked exceptions.

## DIAGRAM The end of a method
Method ends -> Exception? : how?
Exception? -> Commit : no
Exception? -> Which kind? : yes
Which kind? -> Commit : checked exception
Which kind? -> Rollback : RuntimeException, Error
Commit -> Connection returned : done
Rollback -> Connection returned : done

## TEXT Level 3: Advanced
With REQUIRED, the default, an inner method joins the running transaction. If it throws a RuntimeException, its proxy marks the common transaction as "only rollback possible". If the outer method catches the exception and ends normally, the commit still fails, with an UnexpectedRollbackException. Nothing is saved. Many are surprised, because they caught the exception.

REQUIRES_NEW interrupts the outer one and opens an independent one. This fits an entry that should remain even in the case of failure. But it needs a second connection while the first is being held. If all threads do this at once and the pool is empty, they wait for each other forever.

Since the transaction is bound to the thread, it does not apply to other threads: with @Async, CompletableFuture or parallel streams, the work runs outside of it.

readOnly = true has effects: Hibernate does not compare and does not write changes. If you change an object in it, the change disappears without a message. The database driver receives the hint as well, and it can be used to send reading to a copy.

Isolation decides which effects of others you see. PostgreSQL uses READ COMMITTED by default. Two requests can read the same balance and both subtract. The all-or-nothing of the transaction does not protect against this. The remedies are @Version, a lock with PESSIMISTIC_WRITE, or a single UPDATE with a condition.

Sending a message after saving is a classic: if it is sent within the transaction and this is rolled back, the message is out. @TransactionalEventListener runs only after the commit. If the program stops exactly in between, the message is missing; only an outbox table closes this gap.

## CODE Production example
The web call stands outside of any transaction. TransactionTemplate makes the limits visible, and they work even within the same class. The version field is empty for a new object, so save really inserts. If the same key comes a second time, the insert fails before anything is charged. Without the version, save would merge and set a paid payment back to OPEN.
```java
@Entity
@Table(name = "payment")
class Payment {
    @Id String requestKey;
    @Version Integer version;
    int amount;
    String status;

    protected Payment() {}
    Payment(String requestKey, int amount) {
        this.requestKey = requestKey;
        this.amount = amount;
        this.status = "OPEN";
    }
}

interface PaymentRepository extends JpaRepository<Payment, String> {}

interface PaymentProvider {
    boolean charge(String requestKey, int amount);
}

@Service
class PaymentService {
    private final PaymentRepository payments;
    private final PaymentProvider provider;
    private final TransactionTemplate transaction;

    PaymentService(PaymentRepository payments, PaymentProvider provider,
                   TransactionTemplate transaction) {
        this.payments = payments;
        this.provider = provider;
        this.transaction = transaction;
    }

    public String pay(String requestKey, int amount) {
        transaction.executeWithoutResult(s -> payments.save(new Payment(requestKey, amount)));
        boolean paid = provider.charge(requestKey, amount);
        return transaction.execute(s -> {
            Payment payment = payments.findById(requestKey).orElseThrow();
            payment.status = paid ? "PAID" : "REFUSED";
            return payment.status;
        });
    }
}
```

## TABLE This or that
| Way | Strength | Choose when |
| @Transactional | Short, usual | A whole method is one unit |
| TransactionTemplate | Limits visible, no proxy trap | Only a part of the method |
| REQUIRES_NEW | Independent of the outer one | Entry that has to remain |
| @TransactionalEventListener | Only after the commit | Mail, clearing a cache |
| Outbox table | No message is lost | Events to other services |

## TEXT Level 4: Architect
A transaction applies to one database. As soon as a second service, a queue or a payment provider is involved, there is no common "everything or nothing" any more. Then you plan with intermediate states: the payment is OPEN, then PAID or REFUSED, and a task checks everything that has been open for too long. For several services, this is called a saga, with a counteraction for each step.

The length of transactions is a question of capacity. With 10 connections and 50 ms each, at most 200 transactions per second are possible; with a web call of one second in them, only 10.

## TEXT A design decision
After a booking, a confirmation is to be sent by mail. Option one: send within the transaction. Option two: after the commit, by an event listener. Option three: save the order in an outbox table, and a task sends it.

The team chooses option three. Option one slows down each booking and sends mails for bookings that were rolled back. Option two loses mails if the service is restarted at that moment. With option three, a mail may go out twice in rare cases, which is easier to bear than a missing one. For a mere hint in the surface, option two would be enough.

## LIST Common mistakes
- Relying on rollback with checked exceptions. It commits. rollbackFor or a RuntimeException.
- Catching the exception of an inner method. UnexpectedRollbackException. Do not catch it, or REQUIRES_NEW.
- Calling a method of the same class. No transaction. Other bean or TransactionTemplate.
- Web call in the transaction. The pool runs out. Before or after it.
- Changing something with readOnly. Lost without a message. Use it only for reading.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a transaction for? | Everything or nothing, example |
| Working | Which exceptions roll back? | RuntimeException and Error, checked ones not |
| Advanced | REQUIRED or REQUIRES_NEW? | Join, or independent with a second connection |
| Architect | What about several services? | Intermediate states, outbox, saga |

## LIST Remember
- Checked exceptions commit.
- It works through a proxy, bound to the thread.
- An inner error spoils the common transaction.
- REQUIRES_NEW needs a second connection.
- A transaction does not prevent lost changes.
- Nothing slow in it.

# Questions

## THEORY MEDIUM
Which effects does `@Transactional(readOnly = true)` have, and which not?
ANSWER: Hibernate switches off automatic writing at the end and does not need to compare the loaded objects, which saves time and memory. The connection receives the hint "read only"; depending on the driver and database, it refuses writing, and a routing can send it to a read copy. Within the method, all queries use the same connection, and lazy relationships can be loaded. It does not mean that no transaction is opened, and it is no protection against wrong permissions.
WHY: If an entity is changed in such a method, the change disappears without an exception. This happens if somebody later adds a change to a method that used to only read.

## THEORY HARD
A service catches the exception of an inner `@Transactional` method and carries on. At the end, an `UnexpectedRollbackException` arises, and nothing has been saved. Explain this, and name solutions.
ANSWER: Both methods have `REQUIRED`, so there is only one transaction. When the `RuntimeException` leaves the inner method, its proxy marks the common transaction as `rollback-only`. Catching it outside does not remove this mark. The outer one ends normally and wants to commit, but Spring can only roll back and reports this with the exception.
- If the inner step may fail independently: `REQUIRES_NEW`. It then has its own transaction and its own connection.
- If the failure is an expected case: do not throw, but return a result.
- If everything belongs together: do not catch the exception.
WHY: `noRollbackFor` at the inner method also prevents the mark. But after an error of the database itself, for example a broken constraint, continuing is not possible: PostgreSQL refuses every further statement in this transaction.

## MULTIPLE_CHOICE MEDIUM
A method with `@Transactional` saves a booking and then throws an `IOException`. What is in the database?
OPTIONS:
(*) The booking, because checked exceptions lead to a commit by default
( ) Nothing, because every exception leads to a rollback
( ) Nothing, because `IOException` is wrapped into a `RuntimeException`
( ) It depends on the isolation level of the database
ANSWER: By default, only `RuntimeException` and `Error` lead to a rollback. With all others, a commit takes place and the exception is passed on.
WHY: The rule comes from the time of EJB, where checked exceptions were regarded as an expected result. With `rollbackFor = Exception.class` it is as most people expect; since version 6.2, this can be set for the whole application with `@EnableTransactionManagement(rollbackOn = ALL_EXCEPTIONS)`.

## CODE_OUTPUT HARD
`bikes` is a normal `JpaRepository`, `inner` another bean. `failNew()` has `REQUIRES_NEW`, `fail()` has the default. Both only throw an `IllegalStateException`. `first()` and `second()` are called from outside one after the other, and exceptions of them are caught there. Which bikes are in the database?
```java
@Transactional
public void first() {
    bikes.save(new Bike("A"));
    try { inner.fail(); } catch (IllegalStateException e) { }
    bikes.save(new Bike("B"));
}

@Transactional
public void second() {
    bikes.save(new Bike("C"));
    try { inner.failNew(); } catch (IllegalStateException e) { }
    bikes.save(new Bike("D"));
}
```
ANSWER: Only C and D. In `first()`, `fail()` joins the transaction and marks it for rollback, so A and B are both lost, and the caller receives an `UnexpectedRollbackException`. In `second()`, only the inner, independent transaction is rolled back.
WHY: The two methods look nearly the same, and in both the exception is caught. The difference is only in the annotation of another class. A test of the database content after the call shows it.

## CODING MEDIUM
Two customers want to rent the last bike at the same moment. Write a method that guarantees that only one of them receives it, without a lock in Java.
ANSWER: A single `update` with the condition that the bike is still free. The database locks the row and checks the condition again for the second one, so it hits 0 rows. The number of rows changed says who has won.
WHY: "Load, check, save" lets both see a free bike. `synchronized` works only within one instance. `@Version` would also be right: there the second receives an exception. The `update` is the shorter way if nothing else about the bike needs checking.
EXAMPLE:
```java
@Entity
class Bike {
    @Id @GeneratedValue Long id;
    String renter;
}

interface BikeRepository extends JpaRepository<Bike, Long> {
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Bike b set b.renter = :renter where b.id = :id and b.renter is null")
    int takeIfFree(@Param("id") long id, @Param("renter") String renter);
}

@Service
class RentalService {
    private final BikeRepository bikes;

    RentalService(BikeRepository bikes) { this.bikes = bikes; }

    @Transactional
    public boolean rent(long bike, String customer) {
        return bikes.takeIfFree(bike, customer) == 1;
    }
}
```

## SCENARIO HARD
Since yesterday, the service sometimes stands still completely. The log shows `Connection is not available, request timed out after 30000ms`. The database is hardly busy. Yesterday, a call to the address service was added to `book()`, which has `@Transactional`. What do you do?
ANSWER: The call takes place within the transaction, which holds a connection. If the address service is slow, the 10 connections of the pool are soon all waiting for it, and all other requests, even those without addresses, wait for a connection.
- To confirm it: the metric `hikaricp.connections.pending`, and in the database many sessions "idle in transaction".
- Immediately: roll back the release, or switch off the function.
- The correction: ask for the address before the transaction, and only then save. The transaction remains short.
- Give the call a short time limit and a circuit breaker, and decide what happens without an address, for example check it later.
- Prevention: `leak-detection-threshold` of Hikari in the test, an alarm on waiting connections, and a review rule: no web calls in transactions.
WHY: Enlarging the pool is the usual quick answer. It only postpones the standstill and burdens the database. The cause is the time for which a connection is held.

# Subtopic: Spring Data JPA › N+1 problem and fetch strategies

# Lesson

## TEXT Big picture
You load 100 stations with one query and show the number of bikes for each. The code looks harmless, but the log shows 101 queries: one for the stations and one more for each station. This is the N+1 problem, the most frequent cause of slow applications with JPA. It does not show in the test with three rows, and in production it grows with the data. The cause is a feature: relationships are loaded only when they are needed. The solution is to say, for each use, what is needed.

## TEXT Level 1: Basics
Think of shopping with a list of ten things. You could drive to the shop once and buy everything. Or you drive for the milk, come home, drive for the bread, come home. Each trip is short, but there are ten.

The trip is the way to the database. A query often takes less than a millisecond there; the way back and forth is what adds up.

## TABLE Key terms
| Term | Meaning | Example |
| LAZY | Load only at access | station.getBikes() |
| EAGER | Always load along | Default for @ManyToOne |
| Fetch join | Load in the same query | join fetch s.bikes |
| Entity graph | The same as an annotation | attributePaths = "bikes" |
| Batch fetching | Load for many parents at once | where station_id in (...) |
| Projection | Load only values | Record |

## CODE First example
The same task twice. The first method causes one query per station, the second only a single one. The difference is in the repository, not in the loop.
```java
@Entity
class Station {
    @Id @GeneratedValue Long id;
    @OneToMany(mappedBy = "station") List<Bike> bikes = new ArrayList<>();
}

@Entity
class Bike {
    @Id @GeneratedValue Long id;
    @ManyToOne(fetch = FetchType.LAZY) Station station;
}

interface StationRepository extends JpaRepository<Station, Long> {
    @Query("select s from Station s left join fetch s.bikes")
    List<Station> findAllWithBikes();
}

@Service
class StationReport {
    private final StationRepository stations;

    StationReport(StationRepository stations) { this.stations = stations; }

    @Transactional(readOnly = true)
    public int slow() {
        return stations.findAll().stream().mapToInt(s -> s.bikes.size()).sum();
    }

    @Transactional(readOnly = true)
    public int fast() {
        return stations.findAllWithBikes().stream().mapToInt(s -> s.bikes.size()).sum();
    }
}
// with 5 stations: slow sends 6 queries, fast sends 1
```

## STEPS Level 2: Working knowledge
Finding it:
1. Show the SQL in development: logging.level.org.hibernate.SQL=debug.
2. Look for the same query many times with different numbers.
3. In production, tracing shows many short database calls within one request.
4. Write a test that counts the queries, with Statistics of Hibernate.

Solving it:
5. If you only display: a query into a record. Often that is the best solution.
6. If you need the entities with one relationship: join fetch or @EntityGraph.
7. If you need several lists: one by join fetch, the others by batch fetching.
8. As a safety net for everything else: hibernate.default_batch_fetch_size, for example 50.

## DIAGRAM Choosing the way
Slow list -> Only display? : cause N+1
Only display? -> Record from query : yes
Only display? -> How many lists? : no
How many lists? -> Fetch join : one
How many lists? -> Batch fetching : several
Fetch join -> Test counts queries : secure
Batch fetching -> Test counts queries : secure

## TEXT Level 3: Advanced
EAGER does not solve the problem but causes it. With findById, Hibernate uses a join. But with findAll or your own JPQL, it first runs exactly the query you wrote, notices afterwards that the relationship must be loaded, and sends one query per different parent. So EAGER gives you N+1 even if nobody touches the relationship. And it cannot be switched off for a single query.

A fetch join multiplies rows. A station with 200 bikes appears 200 times in the result, with all its columns. For two lists at once, it would be 200 times 50. Hibernate refuses this for two fields of type List with a MultipleBagFetchException. Changing to Set removes the message, but not the amount of data.

A fetch join and paging together were long considered forbidden. The limit cannot simply be applied to rows, since one station has many. Up to version 7.3, Hibernate therefore read everything and cut in memory, with the warning HHH90003004. Since 7.4, that is with Spring Boot 4.2, it puts the limit into a subquery for the stations, and the database does the work. Whoever uses an older version loads the ids of the page first and then the entities with these ids.

A condition on the fetched list is dangerous: "join fetch s.bikes b where b.price < 10" gives stations with incomplete lists. The code afterwards believes these are all the bikes.

Batch fetching does not remove the additional queries but reduces them: with 100 stations and a size of 50, there are 2 instead of 100. It works without changing a query and without multiplying rows.

## CODE Production example
The overview needs only three values, so it does not load entities at all. The detail page needs the entity with its bikes, so there is a method with a graph. Each use gets exactly its query.
```java
@Entity
class Station {
    @Id @GeneratedValue Long id;
    String name;
    @OneToMany(mappedBy = "station") List<Bike> bikes = new ArrayList<>();
}

@Entity
class Bike {
    @Id @GeneratedValue Long id;
    boolean available;
    @ManyToOne(fetch = FetchType.LAZY) Station station;
}

record StationLine(Long id, String name, long available) {}

interface StationRepository extends JpaRepository<Station, Long> {

    @Query("""
            select s.id, s.name, count(b.id)
            from Station s left join Bike b on b.station = s and b.available
            group by s.id, s.name
            order by s.name
            """)
    List<StationLine> overview();

    @EntityGraph(attributePaths = "bikes")
    Optional<Station> findWithBikesById(Long id);
}
```

## TABLE This or that
| Way | Queries for 100 parents | Choose when |
| Lazy in a loop | 101 | Never for lists |
| Fetch join | 1, more rows | One relationship, entities needed |
| Entity graph | 1, more rows | The same, with a derived method |
| Batch size 50 | 3 | Several lists, safety net |
| Record | 1, few columns | Only display |

## TEXT Level 4: Architect
N+1 is not a special problem of Hibernate. It arises wherever something is called in a loop: a web service per row, a GraphQL resolver per field, a cache per key. The answer is always the same: collect and ask once. So offer interfaces with several ids, such as GET /customers?ids=1,2,3.

Prevent instead of repairing. A test that counts the queries of the most important pages stops the mistake before it is delivered. A budget such as "at most 10 queries per request" can be measured and reported.

Do not solve everything with a cache. It hides the cause, and after a restart, when it is empty, all the queries come at once.

## TEXT A design decision
The page of a station shows the station, its bikes, the last ten notes and the opening hours. Option one: one query with all joins. Option two: four small queries. Option three: lazy loading in the template.

The team chooses option two. Four queries in a fixed number are not an N+1 problem, as the number does not grow with the data. One query with three lists would multiply the rows. Option three hides the queries in the display. The goal is not one query but a fixed, small number.

## LIST Common mistakes
- Setting EAGER against N+1. It makes things worse. LAZY, and fetch per use.
- Fetching two lists. Exception, or enormous amounts of data. One list, the rest by batch.
- Condition on the fetched list. Incomplete objects. Query the bikes instead.
- Testing with three rows. Nobody notices. Count the queries.
- toString with relationships. Loads while logging. Only simple fields.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is N+1? | One query plus one per row |
| Working | How do you solve it? | Fetch join, graph, batch, record |
| Advanced | Why does EAGER not help? | JPQL runs first, then one query each |
| Architect | How do you prevent it? | Tests that count, budget, asking for many ids |

## LIST Remember
- The number of queries must not grow with the data.
- EAGER is no solution.
- Fetch join for one relationship.
- Batch size as a safety net.
- Records for lists on the screen.
- Paging with a fetch join: only good since Hibernate 7.4.

# Questions

## THEORY MEDIUM
Why does `fetch = FetchType.EAGER` not solve the N+1 problem but often even cause it?
ANSWER: `EAGER` only says when something is to be loaded, not how. With `findById`, Hibernate builds a join. With `findAll`, derived methods and JPQL, it runs the given query first. Then it finds that the relationship must already be loaded, and sends one more query for each different parent. This happens even if the code never touches the relationship. In addition, `EAGER` cannot be switched off for a single query, while `LAZY` can be extended for each use with a fetch join or a graph.
WHY: `@ManyToOne` and `@OneToOne` are `EAGER` by default. This is why the problem occurs in projects in which nobody ever wrote `EAGER`.

## THEORY HARD
What happens if a query with `join fetch` of a list is called with a `Pageable`? What depends on the version?
ANSWER: The limit is meant for the parents, but the rows of the result are parents times children. Up to Hibernate 7.3, the query was therefore sent without a limit, everything was read, and the page was cut in memory, with the warning `HHH90003004`. With large tables, that means high memory use up to a crash. Since 7.4, contained in Spring Boot 4.2, Hibernate limits the parents in a subquery, and only then joins the children. For older versions, two steps are right: first the ids of the page, then `join fetch` with `where s.id in (:ids)`. The setting `hibernate.query.fail_on_pagination_over_collection_fetch` turned the warning into an error there.
WHY: Many articles still describe the old behaviour. In an interview, it is good to name both and to say how you would check it: look at the SQL and see whether it contains a limit.

## MULTIPLE_CHOICE MEDIUM
100 stations are loaded with `findAll()`, and then the lazy list `bikes` of each is read. `hibernate.default_batch_fetch_size` is 50. How many queries are sent?
OPTIONS:
( ) 1
(*) 3
( ) 51
( ) 101
ANSWER: One for the stations. At the first access, Hibernate loads the bikes for up to 50 stations at once, and once more for the remaining 50.
WHY: The number still grows with the data, but fifty times more slowly. As a general setting it is a good safety net, because no query has to be changed.

## CODE_OUTPUT HARD
There are 5 stations, each with 3 bikes and exactly 1 note. `Station.bikes` is lazy, `Note.station` is a `@ManyToOne` without further details. `count(...)` runs the function in a new transaction and returns the number of SQL statements. What is printed?
```java
System.out.println(count(() -> stations.findAll().forEach(s -> s.getBikes().size())));
System.out.println(count(() -> notes.findAll()));
System.out.println(count(() -> notes.findById(1L)));
```
ANSWER: It prints `6`, `6` and `1`. First: one query for the stations and one for the bikes of each. Second: one query for the notes, and as `@ManyToOne` is `EAGER` by default, one for each of the five different stations, although nobody uses them. Third: with `findById`, Hibernate loads note and station with one join.
WHY: The second line is the treacherous one, because there is no access in the code that would explain it. If all notes belonged to the same station, there would be only two queries, so the problem stays hidden in small test data.

## CODING MEDIUM
Write a helper for tests that counts the SQL statements of a call, so that a test can fail if there are too many.
ANSWER: Hibernate counts all prepared statements itself if `hibernate.generate_statistics=true` is set. The helper resets the counter, runs the call in a new transaction and returns the number. The test creates several parents, and with different children, otherwise it proves nothing.
WHY: The persistence context must be empty at the start, otherwise the objects come from it and the number is too low. That is why the helper opens its own transaction with `REQUIRES_NEW`; the test data must have been committed beforehand. Switch statistics on only in the test, as they cost some time.
EXAMPLE:
```java
@Component
class QueryCounter {
    private final Statistics statistics;
    private final TransactionTemplate transaction;

    QueryCounter(EntityManagerFactory factory, PlatformTransactionManager manager) {
        this.statistics = factory.unwrap(SessionFactory.class).getStatistics();
        this.transaction = new TransactionTemplate(manager);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    long count(Runnable call) {
        statistics.clear();
        transaction.executeWithoutResult(status -> call.run());
        return statistics.getPrepareStatementCount();
    }
}
```

## SCENARIO HARD
The page with all orders takes 9 seconds. The log shows 1,201 queries: 1 for 300 orders, 300 for customers, 300 for the items and 600 for products. How do you proceed?
ANSWER: The number grows with the orders, a chain of several N+1 problems. First I ask what the page shows: number, date, name of the customer, number of items and total.
- For this no entities are needed. One query with joins and `group by` into a record returns all five values. This makes 1,201 queries into one.
- The list gets paging. Nobody reads 300 orders at once.
- An index on the date of the order and on the foreign key of the items; I check the plan with `explain analyze`.
- For the detail page of an order: a graph for customer and items, and batch fetching for the products.
- Set all `@ManyToOne` to `LAZY`, and `default_batch_fetch_size` as a safety net.
- A test records that the page needs at most two queries.
WHY: Fetching everything with joins would also be one query, but with rows multiplied by the items and with all columns. The question "what does the page need?" leads to a better solution than "how do I load the same more quickly?".

# Subtopic: Spring Data JPA › Pagination and sorting

# Lesson

## TEXT Big picture
A list that grows with the data sooner or later brings down every service: the database reads too much, the memory fills up, the browser stands still. So one returns only a part, a page. Spring Data does this with a parameter of the type Pageable. It is quickly built in, but two questions remain that decide about speed: must the total number be known, and how does the database find the beginning of page 5,000? The usual way with page numbers has a weakness there that shows only with many rows.

## TEXT Level 1: Basics
Think of a thick book. "Open page 300" is easy to say. But this book has no page numbers, so somebody must count 299 pages first. That is an offset. A bookmark is quicker: open it there and read on. That is keyset paging.

In the bike rental, the list of bikes has 20 per page. With 200 bikes, both ways are equally quick. With 8 million rentals, they are not.

## TABLE Key terms
| Term | Meaning | Example |
| Pageable | Page, size, sorting | PageRequest.of(0, 20) |
| Page | Content and total number | "Page 1 of 10" |
| Slice | Content, and whether there is more | "Load more" |
| Window | Part with a position | Continue from there |
| Offset | Skip so many rows | offset 100 |
| Keyset | Continue after the last value | where id > 57 |

## CODE First example
The page is counted from 0. The sorting ends with the id, so that the order is unambiguous.
```java
@Entity
class Bike {
    @Id @GeneratedValue Long id;
    String city;
    int price;
}

interface BikeRepository extends JpaRepository<Bike, Long> {
    Page<Bike> findByCity(String city, Pageable page);
}

@Service
class BikeList {
    private final BikeRepository bikes;

    BikeList(BikeRepository bikes) { this.bikes = bikes; }

    @Transactional(readOnly = true)
    public Page<Bike> cheapest(String city, int page) {
        var sort = Sort.by("price").and(Sort.by("id"));
        return bikes.findByCity(city, PageRequest.of(page, 20, sort));
    }
}
```

## STEPS Level 2: Working knowledge
What happens with Page:
1. Spring Data sends the query with a limit and an offset.
2. It then sends a second query, select count, for the total number.
3. If it is the first page and it is not full, or a last page with fewer rows than the size, it leaves out the count, as the number is already known.

With Slice:
4. One row more than wanted is requested. If it comes, there is another page. There is no count.

In daily work:
5. Set an upper limit for the size. In Spring Boot, spring.data.web.pageable.max-page-size is 2,000 by default, which is often too much.
6. Allow sorting only by fields from a list.
7. Always add a unique field at the end of the sorting.
8. Create an index that fits the filter and the sorting.

## DIAGRAM Which kind of paging?
List -> Total number needed? : start
Total number needed? -> Page : yes
Total number needed? -> Deep pages possible? : no
Deep pages possible? -> Slice : no
Deep pages possible? -> Window, keyset : yes
Page -> Count query : additionally
Window, keyset -> Index : jumps straight there

## TEXT Level 3: Advanced
An offset is not a jump. For "offset 1000000 limit 20", the database reads 1,000,020 rows and throws away a million. The first page is quick and the last one slow. This is also a weak spot: anybody can call page 50,000 and keep the database busy.

Keyset paging remembers the last value instead. "where (created, id) < (last created, last id) order by created desc, id desc limit 20" goes straight to the place with a suitable index. Page 1 and page 50,000 are equally quick. The price: you can only go forwards or backwards and not jump to page 37.

With an offset, the contents shift. If a new row is added at the front while somebody is reading page 1, the last entry of page 1 appears again on page 2. If one is deleted, one is skipped. With keyset, this does not happen.

Without a unique order, the result is arbitrary. If 50 bikes have the same price, the database may arrange them differently with each query, and a bike appears on two pages or on none. The id at the end solves this.

The count query is often more expensive than the data itself, since it must look at all matching rows. For joins that do not change the number, you can give a simpler one with countQuery.

If you return a Page directly as JSON, Spring warns that its form is not stable. Use PagedModel or a record of your own.

## CODE Production example
Keyset paging with the ScrollPosition of Spring Data. The next position only consists of the last id, so it can be given to the client as a text. The size is limited here in the service.
```java
@Entity
@Table(name = "rental")
class Rental {
    @Id @GeneratedValue Long id;
    Long customerId;
}

record RentalPage(List<Long> ids, Long next) {}

interface RentalRepository extends JpaRepository<Rental, Long> {
    Window<Rental> findByCustomerIdOrderByIdDesc(
            Long customerId, ScrollPosition position, Limit limit);
}

@Service
class RentalHistory {
    private static final int LARGEST = 100;
    private final RentalRepository rentals;

    RentalHistory(RentalRepository rentals) { this.rentals = rentals; }

    @Transactional(readOnly = true)
    public RentalPage after(long customer, Long lastId, int size) {
        ScrollPosition position = lastId == null
                ? ScrollPosition.keyset()
                : ScrollPosition.forward(Map.of("id", lastId));
        Limit limit = Limit.of(Math.clamp(size, 1, LARGEST));
        Window<Rental> window =
                rentals.findByCustomerIdOrderByIdDesc(customer, position, limit);
        List<Long> ids = window.map(r -> r.id).getContent();
        return new RentalPage(ids, window.hasNext() ? ids.getLast() : null);
    }
}
```

## TABLE This or that
| Way | Queries | Deep pages | Choose when |
| Page | 2 | Slow | Administration with page numbers |
| Slice | 1 | Slow | "Load more", few pages |
| Window with keyset | 1 | Quick | Long lists, APIs, export |
| Stream | 1 | Not needed | Processing everything once |
| List with a limit | 1 | None | The best ten |

## TEXT Level 4: Architect
The kind of paging belongs to the contract of an API and is hard to change later. An opaque text as a position ("next": "eyJpZCI6...") leaves you free to change the inside. Page numbers bind you to the offset.

Question the total number. Hardly anybody needs "1,284,133 results". "More than 1,000" is enough and can be calculated cheaply with a limited count. The database statistics give an estimate.

For free searching with many filters and sortings, there is no index for each combination. Then limit the possible ones, or use a search engine for it.

For exports, paging is the wrong tool. Create a file in the background.

## TEXT A design decision
Partners fetch all rentals nightly by API, 3 million rows in pages of 500. It takes five hours and becomes slower towards the end. Option one: larger pages. Option two: keyset with a position. Option three: a file each night.

The team chooses option two. The last page is then as quick as the first, and new rows during the run shift nothing. As a second step, a filter "changed since" is added, so that only the differences are fetched. If partners always wanted everything, option three would be the simplest.

## LIST Common mistakes
- Sorting without a unique field. Entries twice or missing. Id at the end.
- Passing on the size from outside without checking. A million rows. Upper limit.
- Page although nobody shows the number. Expensive count. Slice.
- Offset for large amounts. Slower and slower. Keyset.
- Sorting by any field from outside. Error 500, or a slow query. List of permitted ones.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you return a list in parts? | Pageable, size, sorting |
| Working | Page or Slice? | Count query, or one row more |
| Advanced | Why is page 50,000 slow? | Offset reads and discards, keyset |
| Architect | How do you design it in an API? | Opaque position, upper limit, no total number |

## LIST Remember
- Every list has an upper limit.
- Page counts, Slice does not.
- An offset reads everything it skips.
- Keyset is equally quick everywhere.
- The sorting ends with a unique field.
- The position belongs to the contract.

# Questions

## THEORY MEDIUM
What is the difference between `Page`, `Slice` and `Window` in Spring Data?
ANSWER: `Page` contains the total number and therefore usually needs a second query with `count`. `Slice` only knows whether there is more: it requests one row more than wanted and saves the count. Both work with an offset. `Window` belongs to scrolling: it also knows whether there is more and gives a position for each element from which to continue; with a keyset position, no rows are skipped by reading them. I use `Page` for page numbers in an administration, `Slice` for "load more", and `Window` for long lists and interfaces.
WHY: `Page` is often chosen because it is in every example. With large tables, the count often takes longer than the query for the data.

## THEORY HARD
Explain why `offset` becomes slow for deep pages, and how keyset paging avoids this. What does it need, and what can it not do?
ANSWER: The database must read all skipped rows in order and discard them, so the effort grows with the page number. With keyset paging, the condition is "after the last value seen", for example `where (created_at, id) < (?, ?) order by created_at desc, id desc limit 20`. An index on the same columns leads straight to the place, so each page costs the same. It needs an unambiguous order, hence the id at the end, and an index in this order. It cannot jump to any page, and changing the sorting starts again from the beginning. Columns that can be `null` need additional treatment.
WHY: A second advantage is often forgotten: with an offset, entries appear twice or are missing if something is inserted or deleted meanwhile. With keyset, the place remains right.

## MULTIPLE_CHOICE MEDIUM
Customers report that some bikes appear on page 1 and again on page 2, while others never appear. Sorting is by price. Nothing is changed in the data. What is the cause?
OPTIONS:
( ) The first page has the number 1, so page 1 is requested twice
( ) The count query returns a wrong total number
( ) The persistence context returns old objects
(*) Many bikes have the same price, and their order is not defined
ANSWER: With equal prices, the database may choose any order, and a different one for each query. The boundary between the pages then runs somewhere else each time.
WHY: Often it is right for a long time and changes when the table grows and the database chooses a different plan. The solution is a unique last field: `Sort.by("price").and(Sort.by("id"))`.

## CODE_OUTPUT HARD
The table has 15 bikes. `findByPriceGreaterThan` returns a `Slice`, and all bikes cost more than 0. `count(...)` returns the number of SQL statements. What is printed?
```java
System.out.println(count(() -> bikes.findAll(PageRequest.of(0, 5))));
System.out.println(count(() -> bikes.findAll(PageRequest.of(1, 10))));
System.out.println(count(() -> bikes.findAll(PageRequest.of(9, 10))));
System.out.println(count(() -> bikes.findByPriceGreaterThan(0, PageRequest.of(0, 5))));
```
ANSWER: It prints `2`, `1`, `2` and `1`. The first page is full, so a count is needed. The second contains only 5 of 10 possible rows: it must be the last, and the total is 10 + 5, so no count. Page 9 is empty, from which the total cannot be concluded, so it is counted. `Slice` never counts.
WHY: Because of this saving, tests with few rows never show the count query. It then appears in production for the first time, with a million rows.

## CODING MEDIUM
Write a method that turns the text `price,desc` from a request into a `Sort`. Only `price` and `name` are allowed, everything else leads to the default, and the order must always be unambiguous.
ANSWER: A list of allowed names decides, and the text itself never gets into the query. The id at the end makes the order unambiguous. The direction is only descending if `desc` is stated.
WHY: Whether one uses the default for unknown fields or answers with 400 is a decision: for an API, 400 is better, because the client notices its mistake. Without the list, an unknown field leads to a `PropertyReferenceException`, that is, 500, and a relationship such as `customer.email` could be found out by sorting.
EXAMPLE:
```java
class BikeSort {
    private static final Set<String> ALLOWED = Set.of("price", "name");

    static Sort parse(String text) {
        String[] parts = text == null ? new String[0] : text.split(",");
        if (parts.length == 0 || !ALLOWED.contains(parts[0])) {
            return Sort.by("id");
        }
        var direction = parts.length > 1 && parts[1].equalsIgnoreCase("desc")
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(direction, parts[0]).and(Sort.by("id"));
    }
}
```

## SCENARIO HARD
The list of log entries has 60 million rows. Page 1 loads in 4 seconds, although it only shows 50 rows, and an automatic client that reads page after page brings the database to its limit. How do you proceed?
ANSWER: There are two different problems. That even page 1 is slow points to the count query, as it has to go through all matching rows.
- I look at both queries with `explain analyze` and confirm this.
- For the surface: no total number, but `Slice` or `Window`, or a limited count that says "more than 1,000".
- For the client: keyset paging by `(created_at, id)` with an index in this order. The answer contains an opaque position for the next page.
- For the transition, I limit the highest page number and the size, and answer with 400 beyond them and a hint to the new way.
- Limits per client protect the others.
- A compulsory filter for the period reduces the amount for everyone. The table can also be divided by month, and old entries moved.
WHY: A larger server would postpone both problems by a few months. Skipping and counting grow with the table, and only another kind of query changes that.
