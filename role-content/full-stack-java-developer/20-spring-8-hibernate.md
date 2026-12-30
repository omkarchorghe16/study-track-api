# Topic: Spring Framework and Spring Boot

# Subtopic: Hibernate

# Lesson

## TEXT Big picture
Spring Data JPA lets you save objects without SQL. The work behind it is done by Hibernate: it remembers which objects it has loaded, notices changes, decides on the order of the statements and may keep data in a cache. As long as all goes well, you need not know this. But when an update is missing, a query returns an old value or an exception speaks of a "detached entity", only knowledge of the inside helps. This part of the topic opens the bonnet: the persistence context, the states of an object and the caches.

## TEXT Level 1: Basics
Think of a careful secretary with a desk. Each file you ask for is fetched once and stays on the desk. If you ask again, you get the same one. The secretary has kept a copy of the original, and compares in the evening what you have changed. Only then are the changes taken to the archive.

The desk is the persistence context. It exists for one transaction and is then cleared. In the bike rental, it holds the bikes and tariffs that one request deals with.

## TABLE Key terms
| Term | Meaning | Example |
| Session | The desk; in JPA it is called EntityManager | One per transaction |
| SessionFactory | Built once at the start | Contains all mappings |
| Snapshot | Copy of the values when loading | price was 10 |
| Dirty checking | Comparing with the copy | price is now 12 |
| Flush | Sending the changes as SQL | Before the commit |
| Second level cache | Shared store for all sessions | Tariffs |

## CODE First example
The bike is loaded, changed and nothing else. At the end of the transaction, Hibernate finds the difference and sends an update.
```java
@Entity
class Bike {
    @Id @GeneratedValue Long id;
    int price;
}

@Service
class PriceChange {
    private final EntityManager em;

    PriceChange(EntityManager em) { this.em = em; }

    @Transactional
    public void raise(long id) {
        Bike bike = em.find(Bike.class, id);
        bike.price += 2;
    }
}
// select ... from bike where id=?
// update bike set price=? where id=?
```

## STEPS Level 2: Working knowledge
One transaction from the view of Hibernate:
1. The transaction begins, and an empty session is opened.
2. find looks on the desk first, then in the second level cache if it is switched on, and only then in the database.
3. The object is put on the desk together with a copy of its values.
4. You change it with ordinary Java.
5. Before the commit comes the flush: all objects are compared with their copies.
6. The SQL is sent in a fixed order: inserts, updates, then deletes.
7. The database commits, and the session is closed. The objects continue to exist but are no longer watched.

## DIAGRAM Where a value comes from
find -> Persistence context : 1. known already?
Persistence context -> Second level cache : 2. not there
Second level cache -> Database : 3. not there
Database -> Second level cache : stores values
Second level cache -> Persistence context : builds object
Persistence context -> Your code : same object

## TEXT Level 3: Advanced
All the comfort needs memory and time. For each object there is a copy, and at each flush all are compared. With 50 objects this does not matter. With 100,000 in one transaction, the task becomes slower and slower, since a flush also happens before queries. The remedies: work in portions with flush and clear, load records instead of entities, or use a StatelessSession, which has no desk at all.

Hibernate 7 brought cuts that make old instructions wrong. The old methods save, update, saveOrUpdate and delete of the Session no longer exist; persist, merge and remove replace them. The licence changed to Apache. For finding several objects at once there is findMultiple.

Hibernate checks its assumptions. If an update with a version hits no row, it assumes that somebody else has changed it, and throws an exception instead of silently losing something.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Why is the SQL sent now, and not earlier? | Session and persistence context |
| What does "detached entity" mean? | Entity states and lifecycle |
| Can I avoid this query altogether? | First and second level cache |
| Why does it load so much? | N+1 problem, in Spring Data JPA |

## TABLE This or that
| Tool | Watches objects | Choose when |
| Session, EntityManager | Yes | Changing business objects |
| StatelessSession | No | Large amounts, imports |
| Query into a record | No | Display |
| JdbcClient | No | Full control over SQL |

## TEXT Level 4: Architect
The question is not whether Hibernate is good, but for which part of the system. For rules on changing objects, it saves much code. For reports, imports of millions of rows and hot paths with fixed SQL, it is in the way. Mixed use is normal and allowed.

The decision binds a team for years, because the model follows the ideas of the library. So keep entities out of interfaces and events, and let at least one person in the team know the inside well.

## TEXT A design decision
An import brings 2 million rentals each night. Option one: saveAll with entities. Option two: StatelessSession in portions. Option three: COPY of PostgreSQL into a temporary table and one SQL statement.

The team measures option one: memory grows, and it takes hours. It chooses option three, as the rules are simple and SQL can express them. If each row needed complicated checks in Java, option two would be the right middle way.

## LIST Common mistakes
- Blaming Hibernate without looking at the SQL. Log it, then decide.
- Following instructions for version 5. Methods are missing. Look at the version.
- One huge transaction. Slower and slower. Portions with flush and clear.
- Expecting an exception at persist. It often comes only with the flush. Call flush if you must know it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does Hibernate do? | Maps objects to tables, creates SQL |
| Working | How does it notice changes? | Copy when loading, comparison at the flush |
| Advanced | Why does a long transaction become slow? | Many objects, comparison at each flush |
| Architect | Where would you not use it? | Reports, mass data, fixed SQL |

## LIST Remember
- One session per transaction.
- One object per row in it.
- Changes are found by comparing.
- SQL is sent at the flush, not when setting.
- Inserts, then updates, then deletes.
- For mass data use other tools.

# Subtopic: Hibernate › Session and persistence context

# Lesson

## TEXT Big picture
If two parts of a program load the same bike and each changes something, two objects would contradict each other. If each change immediately sent an update, there would be far too many. The persistence context solves both. Within a session, there is exactly one object for each row, and changes are collected and sent together. This idea is called "unit of work". It explains nearly all surprises: why no SQL appears, why it suddenly does, and why a query returns old values.

## TEXT Level 1: Basics
Think of a whiteboard during a meeting. Everyone looks at the same board, nobody has a copy of their own. What is changed there is seen by all at once. Only at the end of the meeting does somebody write it into the minutes.

If two services in one request ask for bike 7, both receive the same object. The change of one is immediately visible to the other, long before anything is in the database.

## TABLE Key terms
| Term | Meaning | Example |
| Identity | Same row, same object | find twice, == is true |
| flush | Send changes, not final yet | Can still be rolled back |
| clear | Empty the board | Unsaved changes are lost |
| detach | Take one object off | No longer watched |
| refresh | Read anew from the database | Overwrites own changes |
| Flush mode | When it is sent by itself | AUTO |

## CODE First example
Identity and collecting in a few lines. Three settings become a single update.
```java
@Entity
class Bike {
    @Id @GeneratedValue Long id;
    String name;
    int price;
}

@Service
class ContextDemo {
    private final EntityManager em;

    ContextDemo(EntityManager em) { this.em = em; }

    @Transactional
    public boolean demo(long id) {
        Bike first = em.find(Bike.class, id);
        Bike second = em.find(Bike.class, id);   // no second select
        first.name = "City";
        first.name = "City 2";
        second.price = 12;
        return first == second;                  // true
    }
}
// one select, one update
```

## STEPS Level 2: Working knowledge
When is SQL sent?
1. select: at once, with find or a query, if the object is not known yet.
2. insert: usually at the flush. With IDENTITY at once, as the database assigns the number.
3. update and delete: at the flush.

When does a flush happen?
4. Before the commit.
5. Before a JPQL query, if it concerns tables with open changes. Otherwise the query would not see your own changes.
6. Before a native query. As Hibernate cannot judge SQL reliably, it sends everything to be safe.
7. When you call flush().

A flush is not a commit. Other transactions do not see the changes yet, and a rollback removes them.

## DIAGRAM From setting to saving
setPrice -> Object in context : only Java
Object in context -> Flush : before query or commit
Flush -> Comparison with copy : each object
Comparison with copy -> update : only if different
update -> Database : not final yet
Database -> Commit : visible for others

## TEXT Level 3: Advanced
A JPQL query always goes to the database. But if a row belongs to an object that is already on the board, Hibernate returns this object with its present values and ignores what was just read. This keeps identity but surprises: a value that somebody else has changed meanwhile is in the result of the SQL but not in your object. Only refresh brings it.

The order at the flush is fixed: inserts, updates, changes to lists, deletes. This leads to a classic. You delete the entry with the code X and create a new one with the code X. In Java the order is right, but Hibernate sends the insert first, and the unique index refuses. The solution is a flush in between, or better, to change the existing entry.

The comparison covers all objects in the context, also those that were only read. That costs time with many objects. With readOnly = true in the transaction, it is left out.

By default, an update writes all columns, even if only one has changed, since the statement can then be prepared once. With @DynamicUpdate, only the changed ones are written. This is useful with very wide tables or if an index is expensive.

A session is not safe for several threads. The EntityManager that Spring injects is a proxy that finds the right one for the present transaction, so it may be kept in a field.

After an exception from Hibernate, the session is in an undefined state. Do not carry on with it; let the transaction fail.

## CODE Production example
A large correction in portions. After each portion, changes are sent and the context is emptied, so memory stays constant. Reading continues after the last id, so nothing is skipped.
```java
@Entity
class Bike {
    @Id @GeneratedValue Long id;
    String name;
}

@Service
class NameCleaner {
    private static final int PORTION = 500;
    private final EntityManager em;
    private final TransactionTemplate transaction;

    NameCleaner(EntityManager em, TransactionTemplate transaction) {
        this.em = em;
        this.transaction = transaction;
    }

    public int cleanAll() {
        long last = 0;
        int seen = 0;
        while (true) {
            long from = last;
            List<Long> ids = transaction.execute(status -> cleanAfter(from));
            if (ids.isEmpty()) {
                return seen;
            }
            seen += ids.size();
            last = ids.getLast();
        }
    }

    private List<Long> cleanAfter(long id) {
        List<Bike> bikes = em.createQuery(
                        "select b from Bike b where b.id > :id order by b.id", Bike.class)
                .setParameter("id", id)
                .setMaxResults(PORTION)
                .getResultList();
        bikes.forEach(bike -> bike.name = bike.name.strip());
        return bikes.stream().map(bike -> bike.id).toList();
    }
}
```

## TABLE This or that
| Call | Effect | Choose when |
| flush | Sends, keeps objects | Check a constraint early |
| clear | Forgets all objects | After each portion |
| refresh | Reads one object anew | A trigger changed the row |
| detach | Forgets one object | Rarely |
| StatelessSession | No context at all | Millions of rows |

## TEXT Level 4: Architect
The context makes a transaction comfortable, and this tempts one to do much in it. Limit the unit of work: one business operation, few objects, short duration. If an operation touches thousands of objects, ask whether a single SQL statement would not be the better model.

Think about what happens between requests. Data that a user edits for minutes does not belong in a session kept open. Load, close, and when saving compare the version. This keeps the service free of state, and each instance can answer each request.

## TEXT A design decision
After saving a booking, a database trigger calculates the total. The code needs it for the answer. Option one: flush and refresh. Option two: calculate the total in Java and drop the trigger. Option three: @Generated on the field, so that Hibernate reads it itself after writing.

The team chooses option two. The rule then stands where all the others are, and can be tested without a database. If other programs also wrote to the table, the trigger would have to remain, and option three would be right.

## LIST Common mistakes
- Expecting an error at persist. It comes at the flush. saveAndFlush, if you must react to it.
- clear without flush. Changes disappear without a message. Always flush first.
- Loading an object to see changes by others. You get the old values. refresh.
- Deleting and inserting the same unique value. Insert comes first. Change instead, or flush.
- Using the session in several threads. Strange errors. One transaction per thread.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the persistence context? | Loaded objects of a session, one per row |
| Working | When does a flush happen? | Before commit, before queries, on call |
| Advanced | Why does the insert fail after a delete? | Fixed order at the flush |
| Architect | How do you change a million rows? | Portions, stateless, or a single SQL |

## LIST Remember
- One row, one object.
- A flush sends, a commit makes it final.
- A query does not overwrite objects you hold.
- Inserts come before deletes.
- clear loses what has not been sent.
- Large amounts in portions.

# Questions

## THEORY MEDIUM
What is the difference between flush and commit, and when does Hibernate flush by itself?
ANSWER: A flush sends the collected changes as SQL to the database. A commit makes them final and visible for others. After a flush, everything can still be rolled back. By itself, Hibernate flushes before the commit, before JPQL queries that concern tables with open changes, and before native queries. I call `flush()` only if I need the effect early, for example to receive the violation of a constraint at a defined place.
WHY: Because of this, an exception often arises far away from its cause: `persist` runs through, and the unique index only reports at the end of the transaction, outside of the `try` block.

## THEORY HARD
In one transaction, you load bike 7. Meanwhile, another program changes its price in the database. You then run a JPQL query that returns bike 7. Which price do you see, and why?
ANSWER: The old one. The query is sent and reads the new row, but Hibernate finds that bike 7 is already in the persistence context and returns this object unchanged. Otherwise, there would be two objects for one row, or your own unsaved changes would be overwritten. With `em.refresh(bike)` the new value is read, or by loading it in a new transaction. With `REPEATABLE READ`, even the query would not show the new value. If somebody may change the row meanwhile, `@Version` belongs on it; then at least no change is lost.
WHY: Many expect that a query always gives the latest state. For a query into a record this is right, because records do not belong to the context.

## MULTIPLE_CHOICE HARD
`Code` has a unique column `value`. In a transaction, the entity with the value X is removed with `em.remove(old)`, and then a new one with the value X is saved with `em.persist(new)`. The key comes from a sequence. What happens at the commit?
OPTIONS:
( ) It works, as the statements are sent in the order of the calls
(*) The unique index is violated, because inserts are sent before deletes
( ) Hibernate recognises the same value and turns it into an update
( ) An exception arises at `persist`, as the old one is still in the context
ANSWER: At the flush there is a fixed order: inserts, updates, then deletes. So the new row arrives while the old one is still there.
WHY: `em.flush()` after `remove` solves it. Mostly it is better to change the existing entity. With `IDENTITY`, the insert would even be sent at `persist`, so with the same result.

## CODE_OUTPUT HARD
The table contains bike 1 with the name "A" and the price 5. `count()` returns the number of SQL statements sent since the start of the transaction. All of this runs in one transaction. What is printed?
```java
Bike bike = em.find(Bike.class, 1L);
bike.setName("B");
bike.setName("C");
System.out.println(count());
em.find(Bike.class, 1L).setPrice(6);
System.out.println(count());
long found = em.createQuery("select count(b) from Bike b where b.name = 'C'", Long.class)
        .getSingleResult();
System.out.println(found + " " + count());
```
ANSWER: It prints `1`, `1` and `1 3`. The first `find` is a `select`. Setting values sends nothing, and the second `find` comes from the context. Before the query, Hibernate must send the changes, otherwise it would not find the name "C": one `update` with both changes, then the query. So there are three statements, and one bike is found.
WHY: If the query concerned a different table, there would be no `update` at this point but only at the commit. This is why the SQL log sometimes shows updates at places where nobody expects them.

## SCENARIO HARD
A nightly task goes through 300,000 customers in one transaction and changes a field. It starts at 1,000 customers per second and ends at 20 per second, and sometimes the memory runs out. In the loop there is a small JPQL query per customer. Explain the slowdown, and improve the task.
ANSWER: All customers stay in the persistence context, each with a copy. Before each query in the loop, Hibernate checks whether something must be sent, and compares all objects that have been loaded so far. The effort per customer therefore grows with the number already processed.
- Work in portions of, for example, 500, each with a transaction of its own; afterwards the context is empty.
- Continue by `id > last` and not with an offset, so that nothing is skipped when rows change.
- Replace the query in the loop with one per portion, for all 500 at once.
- Switch on JDBC batching for the updates.
- Check whether a single `update` in SQL is enough. If the rule can be expressed in SQL, that is by far the fastest.
- Note the last id, so that an interrupted run can continue.
WHY: More memory would prevent the crash, but not the slowdown. Its sign is typical: the task is quick in the test and gets slower the longer it runs.

# Subtopic: Hibernate › Entity states and lifecycle

# Lesson

## TEXT Big picture
An object of the class Bike is at first just a Java object. Whether Hibernate watches it, whether there is a row for it and whether changes are saved, depends on its state. There are four of them, and a handful of methods that lead from one to another. If you know the states, messages such as "detached entity passed to persist" suddenly become clear. And you understand the quiet case, which is worse: a change that disappears without a message, because nobody was watching any more.

## TEXT Level 1: Basics
Think of a library. A book you have just written is unknown there (new). When it is taken into the stock, the library watches over it (managed). If you borrow it and scribble in it at home, the library does not notice (detached). If it is sorted out, it is marked and disappears in the evening (removed).

A bike in our rental goes the same way: created, saved, handed out to the surface, brought back changed, one day deleted.

## TABLE Key terms
| State | In the context? | Row in the table? |
| New, transient | No | No |
| Managed, persistent | Yes | Yes, or at the flush |
| Detached | No longer | Yes |
| Removed | Marked for deletion | Until the flush |

## CODE First example
One object goes through the states. The comments show the state after each line.
```java
@Entity
class Bike {
    @Id @GeneratedValue Long id;
    String name;

    protected Bike() {}
    Bike(String name) { this.name = name; }
}

@Service
class StateDemo {
    private final EntityManager em;

    StateDemo(EntityManager em) { this.em = em; }

    @Transactional
    public void demo() {
        Bike bike = new Bike("City");   // new
        em.persist(bike);               // managed, has an id
        bike.name = "City 2";           // is saved
        em.flush();
        em.detach(bike);                // detached
        bike.name = "City 3";           // is not saved
        Bike other = em.find(Bike.class, bike.id);
        em.remove(other);               // removed, row goes at the flush
    }
}
```

## STEPS Level 2: Working knowledge
The transitions:
1. persist makes a new object managed. It returns nothing, because the object itself is now watched.
2. find and queries return managed objects.
3. At the end of the transaction, all of them become detached.
4. merge takes a detached object, loads the row, copies all values over and returns the managed one. The object passed in stays detached.
5. remove marks a managed object. For a detached one, load it first.
6. persist on a removed object cancels the deletion.

In daily work, the usual way for changes from the web:
7. Load the entity in the transaction.
8. Transfer the allowed fields from the request record.
9. Do nothing else. The changes are found at the flush.

## DIAGRAM The states
New -> Managed : persist
Database row -> Managed : find, query
Managed -> Detached : end, detach, clear
Detached -> Managed : merge, as a copy
Managed -> Removed : remove
Removed -> Managed : persist
Removed -> Row deleted : flush

## TEXT Level 3: Advanced
merge copies all fields, including those that are null. If a surface sends only some fields and the others are null, merge deletes their contents. This is why loading and transferring the permitted fields is safer than merging an object from outside.

If you merge an object whose generated id does not exist in the database, current Hibernate does not create a new row. It throws an OptimisticLockException, since it assumes that the row was deleted meanwhile. Earlier versions inserted a new row with a different number.

Old instructions speak of update and saveOrUpdate of the Session to attach an object again. These methods no longer exist in Hibernate 7. merge remains, or loading.

Callbacks such as @PrePersist and @PreUpdate run at the transitions. They are suitable for simple things such as a time stamp. PreUpdate runs at the flush and only if something has really changed. Bulk queries call none of them. Within callbacks, you should not load or change other entities.

A lazy placeholder is a managed object without contents. If its state changes to detached before it is loaded, each access throws a LazyInitializationException. Hibernate.isInitialized shows whether it has been loaded.

getReference gives such a placeholder without a query. For setting a foreign key, this is enough, as only the number is needed.

## CODE Production example
Changing with protection against lost changes. The version travels to the surface and back. Only two fields can be changed, whatever the client sends.
```java
@Entity
class Bike {
    @Id @GeneratedValue Long id;
    @Version Integer version;
    String name;
    int price;
    Instant changedAt;

    @PrePersist @PreUpdate
    void touch() { changedAt = Instant.now(); }
}

record BikeChange(int version, String name, int price) {}

class ChangedMeanwhileException extends RuntimeException {}

@Service
class BikeEditor {
    private final EntityManager em;

    BikeEditor(EntityManager em) { this.em = em; }

    @Transactional
    public void change(long id, BikeChange change) {
        Bike bike = em.find(Bike.class, id);
        if (bike == null) {
            throw new NoSuchElementException("Bike " + id);
        }
        if (bike.version != change.version()) {
            throw new ChangedMeanwhileException();
        }
        bike.name = change.name();
        bike.price = change.price();
    }
}
```

## TABLE This or that
| Way for a change | Strength | Choose when |
| Load and transfer fields | Only permitted fields | Default |
| merge | Short | Whole object from a trusted source |
| Bulk update | One statement | One field, many rows |
| persist | Only for new ones | Creating |
| getReference | No select | Only the foreign key is needed |

## TEXT Level 4: Architect
The state "detached" arises from passing entities around: into the web layer, into a cache, into a message. If entities never leave the service, the state hardly occurs, and with it a whole group of errors disappears. This is the strongest reason for records at the border.

For editing over a longer time, version numbers replace open sessions. In the API, this is best done with ETag and If-Match: the client says which state its change is based on, and receives 412 if it is out of date. This works with any number of instances.

## TEXT A design decision
Two employees edit the same bike. Option one: the last one wins. Option two: lock the row as soon as somebody opens the form. Option three: check the version when saving.

The team chooses option three. Locks would remain if somebody goes to lunch. The last one wins silently destroys work. With a conflict, the surface shows the newer state and the own input side by side. For seats at a concert, where many want the same thing at once, a short reservation with an expiry time would be the better choice.

## LIST Common mistakes
- Continuing with the object passed to merge. Changes are lost. Use the return value.
- merge with half-filled objects. Contents are deleted. Load and transfer.
- persist with an id set. "Detached entity passed to persist". Leave the id empty.
- Changing after the end of the transaction. No message, nothing saved. Do it inside.
- Business logic in callbacks. Hidden and hard to test. In the service.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which states are there? | New, managed, detached, removed |
| Working | persist or merge? | Watches the object itself, or returns a copy |
| Advanced | What does merge do with null? | Overwrites, all fields are copied |
| Architect | How do you handle long editing? | Version, ETag, no open session |

## LIST Remember
- Only managed objects are saved.
- merge returns the managed one.
- merge copies null as well.
- After the transaction, everything is detached.
- Load and transfer instead of merging.
- Version against lost changes.

# Questions

## THEORY MEDIUM
Why is "load the entity and transfer the permitted fields" usually safer than calling `merge` with an object from the request?
ANSWER: `merge` copies all fields, including those the client did not send. They are `null` and overwrite existing contents. A client can also set fields that it should not, such as a status or an owner. When loading and transferring, it is visible in the code what can be changed, and rules can be checked against the present state. There is no additional query, because `merge` also loads the row first.
WHY: The error does not show in the test if the form contains all fields. It appears when somebody adds a column to the entity: from then on, each saving in the old form empties it.

## MULTIPLE_CHOICE MEDIUM
`Bike copy = em.merge(bike);` was called with a detached bike. Then come `bike.setPrice(8);` and `copy.setPrice(7);`. Which price is in the database after the commit?
OPTIONS:
( ) 8, because `bike` has been attached again by `merge`
( ) The one that was set last by time
(*) 7, because only the returned object is watched
( ) The old price, because `save` was not called
ANSWER: `merge` returns a managed object and leaves the one passed in detached. Changes to `bike` are not noticed.
WHY: The same applies to `save()` of Spring Data for existing entities. The rule "always continue with the return value" avoids the mistake.

## THEORY HARD
A colleague follows an old article and wants to attach a detached object with `session.update(bike)`. In Hibernate 7, this method does not exist. What was the idea of it, and what do you do today?
ANSWER: `update` declared the object itself to be managed, without reading the row first, and sent an `update` of all columns at the flush. If the same row was already in the session as another object, there was a `NonUniqueObjectException`. Today there are three ways. Loading the entity and transferring the changed fields is the usual one. `merge` loads and copies everything. If I know exactly which column changes and want to avoid the `select`, I write an `update` query, with the version in the condition if necessary. A `StatelessSession` still has an `update`, but without a context.
WHY: The JPA standard never knew `update`. Knowing that the API was tidied up shows an interviewer that you work with current versions.

## CODE_OUTPUT HARD
Bike 1 has the price 5. Each `inTx` runs its function in a transaction of its own and returns its result. What is printed?
```java
Bike a = inTx(() -> em.find(Bike.class, 1L));
a.setPrice(6);
System.out.println(inTx(() -> em.find(Bike.class, 1L).getPrice()));

Bike b = inTx(() -> em.merge(a));
b.setPrice(7);
System.out.println(inTx(() -> em.find(Bike.class, 1L).getPrice()));
System.out.println(inTx(() -> em.contains(b)) + " " + (a == b));
```
ANSWER: It prints `5`, `6` and `false false`. After the first transaction, `a` is detached, so setting 6 has no effect at first. `merge` copies the 6 into the managed object and saves it. `b` is also detached after this transaction, so the 7 is lost. `a` and `b` are different objects.
WHY: Twice, a change disappears without any message. This is the most common trace of detached objects: no exception, only an old value.

## CODING MEDIUM
Write a method that creates a rental for a bike whose id is known, without reading the bike from the database. What happens if the bike does not exist?
ANSWER: `getReference` returns a placeholder with the id. For the foreign key, Hibernate only needs this number, so there is a single `insert`. If the bike does not exist, the foreign key in the database reports it at the flush, with a `DataIntegrityViolationException` in Spring.
WHY: Without a foreign key in the database, a rental for a bike that does not exist would be saved. If a rule needs the bike, for example "must be free", it has to be loaded anyway, and the trick is of no use.
EXAMPLE:
```java
@Entity
class Bike {
    @Id @GeneratedValue Long id;
}

@Entity
@Table(name = "rental")
class Rental {
    @Id @GeneratedValue Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) Bike bike;
    LocalDate startedOn;

    protected Rental() {}
    Rental(Bike bike, LocalDate startedOn) {
        this.bike = bike;
        this.startedOn = startedOn;
    }
}

@Service
class RentalCreator {
    private final EntityManager em;

    RentalCreator(EntityManager em) { this.em = em; }

    @Transactional
    public long create(long bikeId, LocalDate day) {
        Rental rental = new Rental(em.getReference(Bike.class, bikeId), day);
        em.persist(rental);
        return rental.id;
    }
}
```

# Subtopic: Hibernate › First and second level cache

# Lesson

## TEXT Big picture
The fastest query is the one that is not sent. Hibernate knows two stores for this. The first is always there: the persistence context of a transaction. The second can be switched on and is shared by all transactions of an instance. It suits data that is read often and changed rarely, such as tariffs, countries or categories. But each cache has a price: data exists twice and can contradict itself. So the more important question is not how to switch it on, but whether you may live with old values, and for how long.

## TEXT Level 1: Basics
Think of a cook. What is on the worktop is at hand (first level). In the kitchen there is a fridge that all cooks share (second level). The warehouse is a drive away (database).

The fridge saves many trips. But if the warehouse delivers a new recipe for the sauce, the old sauce is still in the fridge until somebody throws it away.

In the bike rental, each request needs the tariffs. They change twice a year.

## TABLE Key terms
| Term | Meaning | Example |
| First level | Persistence context | One transaction |
| Second level | Shared by the instance | Tariff by its id |
| Region | Area with its own limits | tariffs: 100 entries, 1 hour |
| Query cache | Ids of a result | All active tariffs |
| Strategy | How safe with changes | READ_ONLY, READ_WRITE |
| Evict | Throw out | After a change from outside |

## CODE First example
The entity is marked, and a store must be configured. Then the second transaction finds the tariff without SQL.
```java
@Entity
@Cacheable
@org.hibernate.annotations.Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
class Tariff {
    @Id Long id;
    String name;
    int pricePerDay;
}
// dependencies: hibernate-jcache and an implementation, for example Caffeine or Ehcache
// spring.jpa.properties.hibernate.cache.region.factory_class=jcache
//
// transaction 1: find(Tariff, 1) -> select
// transaction 2: find(Tariff, 1) -> no SQL
```

## STEPS Level 2: Working knowledge
What works through the cache:
1. find by id looks in the first level, then in the second, then in the database.
2. Loading a relationship to one, such as bike.getTariff(), works by id as well, so it uses the cache.
3. A JPQL query always goes to the database, even if all its results are in the cache.
4. A list such as tariff.getItems() needs its own @Cache on the field.
5. If you change an entity with Hibernate, its entry is renewed.
6. A bulk update by JPQL throws out the entries of the entity.

Introducing it:
7. First measure which queries are frequent, and whether they are the problem.
8. Set a size and an expiry time for each region.
9. Observe the hit rate. Under about 80 percent, it is hardly worthwhile.

## DIAGRAM A search by id
find by id -> First level : same transaction?
First level -> Second level : no
Second level -> Database : not there or expired
Database -> Second level : stores values
Second level -> New object : builds
New object -> First level : watched

## TEXT Level 3: Advanced
The second level does not store objects but their values. Each transaction builds an object of its own from them. So two users never share an object, and changes of one are not visible to the other before the commit.

Changes past Hibernate are not noticed. If somebody changes a price by script, by JDBC or from another service, the cache keeps the old value until it expires or is thrown out. Native update queries through Hibernate are safer: as it does not know which tables are concerned, it empties the whole cache unless you name them.

With several instances, each has its own cache. After a change on instance A, instance B still has the old value. Either you accept this up to the expiry time, or you use a distributed store such as Hazelcast or Infinispan, which costs trips over the network.

The strategies: READ_ONLY for data that never changes; a change leads to an exception. NONSTRICT_READ_WRITE allows a short time with old values. READ_WRITE marks an entry during a change, so that others read from the database meanwhile. TRANSACTIONAL needs a special store.

The query cache stores only the ids of the results, together with the parameters. Each change to one of the tables involved makes all results invalid, even if it concerns completely different rows. With tables that change often, it costs more than it brings. And if the entities themselves are not cached, each id leads to a query of its own: N+1 by a cache.

## CODE Production example
Often the cache of Spring at the level of the service is the clearer choice. It stores finished records, the method shows what is cached, and one place decides about throwing out. The entry goes only after the commit, otherwise another request could put the old value back in.
```java
@Entity
class Tariff {
    @Id Long id;
    String name;
    int pricePerDay;
}

record TariffView(Long id, String name, int pricePerDay) {}

record TariffsChanged() {}

interface TariffRepository extends JpaRepository<Tariff, Long> {
    List<TariffView> findAllByOrderByName();
}

@Service
class TariffService {
    private final TariffRepository tariffs;
    private final ApplicationEventPublisher events;

    TariffService(TariffRepository tariffs, ApplicationEventPublisher events) {
        this.tariffs = tariffs;
        this.events = events;
    }

    @Cacheable("tariffs")
    @Transactional(readOnly = true)
    public List<TariffView> all() {
        return tariffs.findAllByOrderByName();
    }

    @Transactional
    public void changePrice(long id, int price) {
        tariffs.findById(id).orElseThrow().pricePerDay = price;
        events.publishEvent(new TariffsChanged());
    }
}

@Component
class TariffCacheCleaner {
    @TransactionalEventListener
    @CacheEvict(cacheNames = "tariffs", allEntries = true)
    public void clear(TariffsChanged event) {}
}
```

## TABLE This or that
| Cache | Stores | Choose when |
| First level | Objects of a transaction | Always there |
| Second level | Values of entities by id | Many accesses by id, rare changes |
| Query cache | Ids of a result | Rarely |
| Spring @Cacheable | Finished results | Default for services |
| Redis | Anything, for all instances | Several instances, same state |
| HTTP cache | Whole answers | Public data |

## TEXT Level 4: Architect
A cache is a copy, and each copy needs an answer to three questions. How old may it be? Who throws it out? What happens if it is empty? If nobody in the business can answer the first one, do not cache.

The third is often forgotten. After a restart, all requests hit the database at once. If the service survives only with a full cache, then the cache is no longer an improvement but a necessary part, and must be planned like one.

Order matters: first a good query, then an index, then fewer queries, and only then a cache. A cache over a bad query hides it until the worst moment.

Permissions belong in the key. A result calculated for one customer must never be given to another.

## TEXT A design decision
Six instances need the tariffs with each request. Option one: second level cache with a distributed store. Option two: local cache with an expiry of 60 seconds. Option three: Redis for all.

The team asks the business: may a new price take effect after one minute? Yes, it is planned days ahead anyway. So it chooses option two: no additional system, no network. If an account balance were concerned, it would not cache at all.

## LIST Common mistakes
- Caching without an expiry time. Old for ever. Always state one.
- Expecting that queries use the second level. They do not. Only access by id.
- Query cache for tables that change often. Slower than before. Leave it off.
- Changing data by script. The application does not notice. Evict or restart.
- Throwing out before the commit. The old value comes back. After the commit.
- Cache instead of an index. The cause remains. First the plan of the query.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | First and second level? | Transaction, or shared by the instance |
| Working | When does the second level help? | Access by id, rare changes |
| Advanced | Why does a query still go to the database? | Query cache separate, only ids |
| Architect | How do you decide about a cache? | Permitted age, throwing out, empty start |

## LIST Remember
- The first level is always on.
- The second level works by id.
- Values are stored, not objects.
- Changes past Hibernate are not noticed.
- Each instance has its own.
- First the query, then the cache.

# Questions

## THEORY MEDIUM
`Tariff` is in the second level cache. Why does `select t from Tariff t where t.name = 'Day'` still go to the database each time?
ANSWER: The second level cache is a table from id to values. It can answer "tariff with the id 3" but not "all with the name Day", since it does not know whether it contains all the matching ones. So the query is sent. With the query cache and the hint `org.hibernate.cacheable`, the ids of the result can be stored for the same query with the same parameters. But each change to the table makes all these results invalid.
WHY: For small lists of master data, `@Cacheable` on the service method is usually simpler: it stores the finished result, and it is visible in the code.

## THEORY HARD
With the second level cache switched on, support corrects a price directly in the database. Which users see the new price, and how do you solve the problem?
ANSWER: Accesses by id see the old price as long as the entry is in the cache, in each instance separately. JPQL queries read the row anew, so they show the new price, even in the same application. Overview and detail page can therefore contradict each other. Solutions: a sensible expiry time as a limit for the error; an administration function that changes through the application or throws out the region with `sessionFactory.getCache().evict(...)`, in all instances; and the rule not to change cached tables by script.
WHY: The contradiction between two pages is the typical sign. Whoever does not know about the cache will look for the error in the query for a long time.

## MULTIPLE_CHOICE HARD
A service runs with three instances and a local second level cache (`READ_WRITE`, expiry one hour). A user changes a tariff through instance A. What do the others see?
OPTIONS:
( ) All see the new price, as `READ_WRITE` synchronises the instances
(*) A shows the new price; B and C may show the old one for up to an hour
( ) All see the old price until the hour has passed
( ) B and C notice the changed version number in the database and reload
ANSWER: The strategy only protects within one store. B and C learn nothing of the change as long as their stores are separate.
WHY: On a further change through B, `@Version` would protect the data: the update hits no row, as the version is out of date. But for reading, no version is compared. A distributed store or a short expiry time helps.

## CODE_OUTPUT HARD
`Tariff` is cached with `READ_WRITE`, `Plain` is not. The cache is empty. `sql(...)` runs the function in a new transaction and returns the number of SQL statements. What is printed?
```java
System.out.println(sql(() -> em.find(Tariff.class, 1L)));
System.out.println(sql(() -> em.find(Tariff.class, 1L)));
System.out.println(sql(() -> { em.find(Plain.class, 1L); em.find(Plain.class, 1L); }));
System.out.println(sql(() -> em.createQuery("from Tariff", Tariff.class).getResultList()));
System.out.println(sql(() -> em.createQuery("update Tariff set price = 9").executeUpdate()));
System.out.println(sql(() -> em.find(Tariff.class, 1L)));
```
ANSWER: It prints `1`, `0`, `1`, `1`, `1` and `1`. The second `find` comes from the second level cache. With `Plain`, the first level answers the second access within the transaction. The query always goes to the database. The bulk update throws the entries of `Tariff` out of the cache, so the last `find` reads again.
WHY: That Hibernate throws out the entries after a bulk update is a protection against old values. For changes outside of Hibernate, there is no such protection.

## SCENARIO HARD
A product page is slow. The team suggests switching on the second level cache and the query cache for all entities. Prices change every few minutes, and there are four instances. What do you answer?
ANSWER: I would first look for the cause. A cache for everything would hide the problem and bring new ones.
- Measure: which queries does the page send, how many, and how long do they take? Often it is N+1 or a missing index, and then the page is fast without a cache.
- Prices do not belong in a local cache of four instances, since customers would see different prices depending on the instance. The query cache would constantly become invalid.
- If a cache is then still needed, do it deliberately: categories and descriptions as finished records with `@Cacheable` and an expiry time, prices read fresh with one query for all products of the page.
- Clarify with the business how old each piece of information may be.
- When ordering, the price is always read from the database, never from a cache.
- Observe the hit rate and the behaviour after a restart with an empty cache.
WHY: "Cache everything" is attractive, because it takes one line. The costs come later, in the form of errors that depend on the instance and cannot be reproduced.
