# Topic: SQL and Databases

# Subtopic: NoSQL basics

# Lesson

## TEXT Big picture
For a long time, "database" and "relational" meant the same. Then websites with hundreds of millions of users showed the limits of a single server, and other products arose: some store whole documents, others only key and value, others relationships or huge amounts of measurements. NoSQL is the collective name for all of them, usually read as "not only SQL". They are neither more modern nor better, but specialised: they do one thing very well and leave something else out, often joins, constraints or transactions across many records. Whoever knows what is being given up can decide sensibly. This group explains the families and then the two that Java developers meet most often: MongoDB and Redis.

## TEXT Level 1: Basics
Think of transport. A car can do almost everything reasonably well: this is the relational database. A freight train moves huge amounts, but only on rails. A bicycle courier is unbeatable with a letter in the city centre.

Nobody sells the car because they ordered a courier once. And whoever buys the train because it looks impressive has a problem when they need to go to the baker's.

## TABLE Key terms
| Family | Stores | Example |
| Document | JSON-like documents | MongoDB |
| Key and value | A value per key | Redis, DynamoDB |
| Wide column | Rows distributed by key | Cassandra |
| Graph | Nodes and relationships | Neo4j |
| Search | Text index | Elasticsearch |
| Time series | Measurements by time | TimescaleDB, InfluxDB |

## CODE First example
The same booking, relational and as a document. PostgreSQL can do both, so that a small part with a free structure needs no second database.
```sql
create table booking_doc (id int primary key, doc jsonb not null);
insert into booking_doc values
 (1, '{"customer": "Ada", "film": "Up", "seats": ["A1", "A2"], "extras": {"popcorn": 2}}'),
 (2, '{"customer": "Ben", "film": "Heat", "seats": ["C7"]}');
create index booking_doc_gin on booking_doc using gin (doc);

select doc ->> 'customer' as customer, jsonb_array_length(doc -> 'seats') as seats
from booking_doc
where doc @> '{"film": "Up"}';
-- Ada | 2

select id from booking_doc where doc -> 'seats' ? 'C7';
-- 2
```

## STEPS Level 2: Working knowledge
Questions before choosing:
1. How is the data read? Always by one key, or by many different criteria?
2. How much is it really? One server with PostgreSQL manages terabytes and thousands of transactions per second.
3. What must be right immediately, and what may lag behind by some seconds?
4. Which relationships are there? Many to many speaks for relational or graph.
5. Who operates it? Backups, upgrades and monitoring also apply to the second database.

Typical assignments:
6. Session, cache, counters, rate limits: Redis.
7. Product catalogue with very different attributes: documents.
8. Search with typing errors and weighting: search engine.
9. Measurements from many devices: time series.
10. "Friends of friends", fraud patterns: graph.
11. Everything else, above all money and orders: relational.

## DIAGRAM Which kind of database
New data -> Relational : normal case
New data -> By key only : very fast
By key only -> Redis : fits in memory
By key only -> Cassandra : huge, distributed
New data -> Whole documents : varying fields
Whole documents -> MongoDB : or jsonb

## TEXT Level 3: Advanced
CAP: if the network between two parts of a distributed system fails, it must decide. Either it refuses answers in order not to say anything wrong (consistency), or it answers with what it knows (availability). There is no choice in favour of all three, as network failures happen. As long as everything works, a different trade applies: quick answer or safe answer. PACELC describes both.

Eventual consistency means that all copies agree at some point if nothing more is changed. In between, a user may read their own change and then not see it any more. Many products can be adjusted per query: with quorums, reading and writing overlap if the number of copies read plus written is greater than the number of all copies.

Sharding distributes rows over servers by a key. Queries with this key are fast, all others ask every server. The key can hardly be changed later, and a bad one directs all the load to one server.

"Schemaless" is misleading: the schema is then in the code, and in several versions at the same time. Old documents do not have the new field, and every reader must cope with this.

Data modelling is turned round. Relational: first the data, then the queries. With Cassandra or DynamoDB: first list all queries, and then build a table for each. Afterwards, a new question may need a new table.

## CODE Production example
Two versions of a document side by side: reading copes with both, and writing always uses the new form. This is how "schemaless" is handled in Java.
```java
/** Version 1 had one field "name"; since version 2 there are "firstName" and "lastName". */
record Guest(String firstName, String lastName) {

    static Guest fromDocument(Map<String, Object> document) {
        int version = (int) document.getOrDefault("version", 1);
        return switch (version) {
            case 1 -> {
                String name = (String) document.get("name");
                int space = name.lastIndexOf(' ');
                yield space < 0 ? new Guest("", name)
                                : new Guest(name.substring(0, space), name.substring(space + 1));
            }
            case 2 -> new Guest((String) document.get("firstName"), (String) document.get("lastName"));
            default -> throw new IllegalStateException("unknown version " + version);
        };
    }

    Map<String, Object> toDocument() {
        return Map.of("version", 2, "firstName", firstName, "lastName", lastName);
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| How do I model documents? | MongoDB |
| Embed or reference? | MongoDB |
| How do I use a cache properly? | Redis caching |
| How long should a value stay in the cache? | Redis caching |
| Can PostgreSQL do this too? | PostgreSQL specifics |

## TEXT Level 4: Architect
Using several databases, each for its strength, is called polyglot persistence. The advantage is real, but so is the price: the same information is in two places and must be kept in step. Decide which is the original. Everything else is a copy that can be rebuilt from it.

Never write into two databases one after the other from the application. If the second fails, they differ for ever. Use an outbox or read the change log of the original.

Consider licences and providers. Some products have changed their licence, and there are compatible successors, such as Valkey for Redis. A layer of your own in between keeps the change affordable.

## TEXT A design decision
A start-up with three developers is building a marketplace. Option one: MongoDB, since the attributes of the products are so different. Option two: PostgreSQL with a jsonb column for the attributes. Option three: PostgreSQL for orders and MongoDB for products.

Orders, payments and stocks need transactions. Two databases would be too much for three people. The team chooses option two. If search becomes too weak later, a search engine is added as a copy.

## LIST Common mistakes
- NoSQL because of size, with 5 GB. Unnecessary effort. Relational.
- Relational model in a document database. Joins in the code. Model by query.
- Writing twice. Contents differ. Outbox.
- Schemaless means carefree. Old versions break. Version field.
- Second database without operation. No backup. Plan the costs.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which families are there? | Four with examples |
| Working | When document, when relational? | Access, relationships |
| Advanced | What does CAP say? | Decision in a network failure |
| Architect | How do you keep two in step? | Original, outbox |

## LIST Remember
- Specialised, not better.
- Know what you give up.
- Access first, then the model.
- One original, the rest copies.
- Start with one database.

# Subtopic: NoSQL basics › MongoDB

# Lesson

## TEXT Big picture
In MongoDB you store documents: nested structures of fields, lists and further documents, very similar to a JSON object or a Java record with lists. What belongs together is stored together and read with one access, without joins. This suits many applications well, since a page usually shows exactly one such whole. The most important decision is no longer how to divide into tables, but what goes into a document and what does not. If this is right, everything is simple and fast. If it is wrong, documents grow without limit, or the application rebuilds joins by hand. This lesson shows modelling, queries, indexes and guarantees.

## TEXT Level 1: Basics
Think of a folder per guest. Everything about them is inside: address, preferences, the last bookings. If the guest calls, you take out one folder and have it all.

It becomes difficult if you want to know who has booked film 7: then you must open all folders, or keep a second list. And if the film is renamed, its name is in thousands of folders. So consider what goes into the folder and what is only a reference.

## TABLE Key terms
| Term | Meaning | Relational |
| Document | Nested object, up to 16 MB | Row with parts |
| Collection | Set of documents | Table |
| _id | Unique key | Primary key |
| Embed | Store inside | No separate table |
| Reference | Only store the id | Foreign key, not checked |
| Aggregation | Steps one after the other | GROUP BY, joins |
| Replica set | Copies with one leader | Replication |

## CODE First example
In the MongoDB shell. The order contains its lines, and the name of the film is copied as it was at the time.
```javascript
db.orders.insertMany([
  { _id: 1, customer: "Ada", status: "PAID", lines: [{ film: "Up", seats: 2, cents: 800 }] },
  { _id: 2, customer: "Ben", status: "OPEN", lines: [{ film: "Heat", seats: 1, cents: 1200 }, { film: "Up", seats: 1, cents: 800 }] }
]);

db.orders.find({ "lines.film": "Up", status: "PAID" }, { customer: 1 });
// [ { _id: 1, customer: 'Ada' } ]

db.orders.updateOne({ _id: 2, status: "OPEN" }, { $set: { status: "PAID" }, $push: { lines: { film: "Alien", seats: 1, cents: 900 } } });
db.orders.countDocuments({ status: "PAID" });   // 2
```

## STEPS Level 2: Working knowledge
Embed or refer?
1. Embed what is always read together, belongs to the parent, and is limited in number: lines of an order, addresses.
2. Refer to what grows without limit, is used by many, or is changed on its own: customers, films, comments.
3. Copy what should be displayed without a second query: name of the film. Decide whether the copy has to be updated.

Queries:
4. find with a filter, projection, sort and limit.
5. For evaluations, aggregate with steps: $match, $unwind, $group, $sort.
6. $match belongs at the beginning so that an index can be used.
7. Several conditions on the same list element: $elemMatch.

Changes:
8. Specific operators such as $set, $inc and $push instead of replacing the whole document.
9. Changes to a single document are always atomic, including its lists.

Indexes work as with relational databases: equality, then sorting, then range. Check with explain whether COLLSCAN appears.

## DIAGRAM Embed or refer
Part of a whole -> Read together : first question
Read together -> Limited number : yes
Limited number -> Embed : yes
Limited number -> Refer : grows forever
Read together -> Refer : no
Refer -> Copy the name : saves a query

## TEXT Level 3: Advanced
Growing lists are the most frequent error in modelling. A document with 50,000 comments is read and written as a whole each time and at some point reaches the limit of 16 MB. The bucket pattern helps: a document per customer and month, or per 100 entries. For the start page, embed the last ten and keep the rest in a separate collection.

Guarantees are adjustable. The write concern majority confirms only when most copies have the change. With 1, a confirmed change can be lost if the leader fails. The read concern determines whether you may read data that could still be rolled back. Reading from secondary copies can return old values.

Transactions across several documents have existed since version 4.0. They cost more and have a time limit of one minute by default. If you need them constantly, the model probably does not fit.

A schema can be enforced: $jsonSchema as a validator per collection checks types and required fields. Use it, since otherwise only the code protects.

The filter { a: null } also finds documents in which the field is missing.

Several conditions on a list without $elemMatch may be fulfilled by different elements, a frequent source of wrong results.

Sharding needs a key with many values that is contained in most queries. A consecutive key directs all new documents to one server.

## CODE Production example
Revenue per film from the embedded lines, and the difference that $elemMatch makes.
```javascript
db.orders.insertMany([
  { _id: 1, status: "PAID", lines: [{ film: "Up", seats: 2, cents: 800 }, { film: "Heat", seats: 1, cents: 1200 }] },
  { _id: 2, status: "PAID", lines: [{ film: "Up", seats: 5, cents: 800 }] },
  { _id: 3, status: "OPEN", lines: [{ film: "Heat", seats: 4, cents: 1200 }] }
]);
db.orders.createIndex({ status: 1, "lines.film": 1 });

db.orders.aggregate([
  { $match: { status: "PAID" } },                    // first, so that the index helps
  { $unwind: "$lines" },                             // one document per line
  { $group: { _id: "$lines.film", seats: { $sum: "$lines.seats" },
              cents: { $sum: { $multiply: ["$lines.seats", "$lines.cents"] } } } },
  { $sort: { cents: -1 } }
]);
// [ { _id: 'Up', seats: 7, cents: 5600 }, { _id: 'Heat', seats: 1, cents: 1200 } ]

// "Up" with at least 3 seats: document 1 has Up (2 seats) and Heat (1 seat), so it must not match
db.orders.countDocuments({ lines: { $elemMatch: { film: "Up", seats: { $gte: 3 } } } });      // 1

// without $elemMatch, different lines may fulfil the conditions: Heat with 1 seat, Up with 2 seats
db.orders.countDocuments({ "lines.film": "Heat", "lines.seats": 2 });                          // 1, but wrong
db.orders.countDocuments({ lines: { $elemMatch: { film: "Heat", seats: 2 } } });               // 0
```

## TABLE This or that
| Situation | Use | Reason |
| Parts are read with the whole | Embed | One access |
| Grows without limit | Own collection | Document limit |
| Attributes differ greatly | MongoDB or jsonb | No empty columns |
| Many to many, free evaluation | Relational | Joins, constraints |
| Money across several records | Relational | Transactions as normal case |

## TEXT Level 4: Architect
A document corresponds well to an aggregate from domain-driven design: loaded, changed and stored as a whole. If your model consists of clear aggregates, MongoDB fits. If each page combines data differently, it does not.

Plan for changes to the structure. Either all documents are converted by a script, or a version field is stored and converted when reading. Without a rule, after three years nobody knows which fields can occur.

In Java, Spring Data MongoDB maps documents to classes. Beware of @DBRef: it loads references one by one and so brings back the N+1 problem.

## TEXT A design decision
Films receive reviews, some more than 100,000. The page shows the ten newest and the average. Option one: all reviews in the film document. Option two: a collection of its own. Option three: own collection, plus the ten newest, sum and number in the film.

Option one exceeds the limit. Option two needs three queries per page. The team chooses option three: $push with $slice keeps the ten newest, and $inc updates the sum, all in one atomic change.

## LIST Common mistakes
- Unlimited lists. Slow, 16 MB. Own collection or buckets.
- Tables one to one as collections. Joins in the code. Embed.
- Conditions without $elemMatch. Wrong matches. Use it.
- Write concern 1 for important data. Loss at failover. majority.
- No validator. Any structure possible. $jsonSchema.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a document? | Nested, collection |
| Working | Embed or refer? | Read together, limited |
| Advanced | What does write concern mean? | Majority, failover |
| Architect | When not MongoDB? | Relationships, free queries |

## LIST Remember
- Store together what is read together.
- Limit lists.
- One document is atomic.
- $match first.
- The schema lives on in the code.

# Questions

## CODE_OUTPUT MEDIUM
What does this aggregation return?
```javascript
db.shows.insertMany([
  { hall: 1, film: "Up", sold: 40 },
  { hall: 1, film: "Heat", sold: 10 },
  { hall: 2, film: "Up", sold: 25 },
  { hall: 2, film: "Alien", sold: 5 }
]);
db.shows.aggregate([
  { $group: { _id: "$film", total: { $sum: "$sold" }, halls: { $sum: 1 } } },
  { $match: { total: { $gte: 10 } } },
  { $sort: { total: -1 } },
  { $project: { _id: 0, film: "$_id", total: 1, halls: 1 } }
]);
```
ANSWER: Two documents: `{ total: 65, halls: 2, film: "Up" }` and `{ total: 10, halls: 1, film: "Heat" }`. Alien with 5 is removed by the second step.
WHY: A `$match` after `$group` corresponds to `HAVING`, one before it to `WHERE`. `{ $sum: 1 }` counts documents. `$project` renames `_id`, as the group key always has this name.

## MULTIPLE_CHOICE HARD
A document in the collection `students` is: `{ name: "Ada", results: [{ subject: "SQL", points: 40 }, { subject: "Java", points: 90 }] }`. Which filter wrongly finds this document if students with at least 80 points **in SQL** are wanted?
OPTIONS:
( ) `{ results: { $elemMatch: { subject: "SQL", points: { $gte: 80 } } } }`
(*) `{ "results.subject": "SQL", "results.points": { $gte: 80 } }`
( ) Both find it
( ) Neither finds it
ANSWER: Without `$elemMatch`, each condition is checked on the whole list by itself: there is an entry with SQL, and there is an entry with at least 80 points, but they are different ones.
WHY: The error is only noticed with suitable test data. As a rule: as soon as two conditions concern the same list element, `$elemMatch` is needed.

## THEORY HARD
What do `writeConcern: "majority"` and `writeConcern: 1` mean, and how can a confirmed change be lost with the second?
ANSWER: With `1`, the leader confirms as soon as it has the change itself. If it fails before the others have copied it, one of the others becomes the leader without this change. When the old one returns, its additional changes are undone. With `majority`, confirmation only comes when most members have it. The new leader is always elected from this majority, so the change is preserved.
WHY: Since version 5.0, `majority` is the default with the usual setups. It costs a network round trip. With `j: true`, it is additionally required that the change is in the journal on disk. The comparison with PostgreSQL: `1` corresponds to asynchronous replication, `majority` to synchronous.

## CODING HARD
A film should contain the three newest reviews, the number of all and the sum of the stars. Write the update that adds a review, in a single atomic step. The complete reviews are in a collection of their own.
ANSWER: `$push` with `$each`, `$position: 0` and `$slice: 3` keeps only the three newest. `$inc` increases sum and number. The average is calculated when reading.
WHY: Because everything is in one document, no transaction is needed and there is no lost update. Storing the average itself would require reading it first. Inserting into the other collection is a second step: with a unique id of the review, it can be safely repeated.
EXAMPLE:
```javascript
db.films.insertOne({ _id: 1, title: "Up", reviewCount: 3, starSum: 12, newest: [{ by: "Cleo", stars: 4 }, { by: "Ben", stars: 3 }, { by: "Ada", stars: 5 }] });

db.films.updateOne(
  { _id: 1 },
  {
    $push: { newest: { $each: [{ by: "Dan", stars: 2 }], $position: 0, $slice: 3 } },
    $inc: { reviewCount: 1, starSum: 2 }
  }
);

db.films.findOne({ _id: 1 });
// newest: Dan, Cleo, Ben; reviewCount: 4; starSum: 14
```

## SCENARIO HARD
A chat stores all messages of a room in one document. It worked in the test. In production, rooms with many messages become slow, and one reports "document exceeds maximum size". How do you rebuild it?
ANSWER: The list grows without limit. With every new message, a larger and larger document is processed.
- Target: a collection `messages` with `roomId`, `sentAt`, `sender`, `text` and an index `{ roomId: 1, sentAt: -1 }`. A page of messages is a small part of the index.
- Alternative with even fewer accesses: buckets, one document per room and 100 messages, with number and first and last time.
- The room document retains only what is needed for the overview: name, last message, time.
- Conversion in operation: new messages into the new collection at once; reading combines both; a script moves old ones room by room; then remove the list.
- Paging with `sentAt` and `_id` instead of `skip`.
- A validator or a test with 100,000 messages, so that it does not happen again.
WHY: The question when modelling is always: how large does it become after three years? "Belongs together" alone is not enough for embedding; the number must be limited too.

# Subtopic: NoSQL basics › Redis caching

# Lesson

## TEXT Big picture
Redis keeps data in memory and answers in well under a millisecond. As a cache in front of a database, it takes the load of frequent, identical queries off it. That sounds simple, and the first version is indeed finished in an hour: look, load if missing, store. The difficulties come later: outdated prices, a thousand simultaneous queries when a popular value expires, a full memory, and the question of what happens if Redis is not there. A cache is a copy, and every copy can be wrong. This lesson shows the data types, the usual patterns and how the well-known problems are prevented from the outset.

## TEXT Level 1: Basics
Think of the information desk in the cinema. The most frequent questions are on a note: "When does Up start?" The employee answers from the note without calling the office. If the time changes, the note must be replaced. If nobody does so, they give wrong answers, quickly and with conviction.

So write on each note until when it applies. Then the worst case is that it is wrong for a few minutes.

## TABLE Key terms
| Term | Meaning | Example |
| Cache-aside | Application loads and stores | Usual pattern |
| TTL | Lifetime of a key | 10 minutes |
| Eviction | Removal when memory is full | allkeys-lru |
| Stampede | All load at the same time | Popular key expires |
| Invalidation | Delete after a change | del film:7 |
| Hit rate | Share answered from the cache | 95 percent |

## CODE First example
The most important types, in redis-cli. Each command is atomic.
```text
SET film:7 "Alien" EX 600          -> OK          value with a lifetime of 10 minutes
GET film:7                         -> "Alien"
INCR views:7                       -> 1           counter
INCRBY views:7 5                   -> 6
HSET show:12 free 80 hall 1        -> 2           object with fields
HINCRBY show:12 free -2            -> 78
ZADD top 40 Up 10 Heat 25 Alien    -> 3           ranking
ZREVRANGE top 0 1                  -> Up, Alien
SADD seen:ada 7 9                  -> 2           set without duplicates
SISMEMBER seen:ada 9               -> 1
SET lock:report worker1 NX PX 5000 -> OK          only if it does not exist
SET lock:report worker2 NX PX 5000 -> (nil)
```

## STEPS Level 2: Working knowledge
Cache-aside step by step:
1. Reading: ask Redis. If there, return it.
2. If not: load from the database, store with a TTL, return.
3. Writing: change the database, and after the commit delete the key. Do not overwrite it.

Rules:
4. Every key has a TTL. It is the safety net for forgotten invalidation.
5. Names with structure and version: film:v2:7. With a new format, count up the version.
6. Cache results that are expensive and often read. Not everything.
7. Set maxmemory and an eviction policy, for a pure cache allkeys-lru or allkeys-lfu.
8. Short timeouts, for example 50 to 100 ms. If Redis does not answer, ask the database.
9. Measure the hit rate. Below about 80 percent, consider whether it is worthwhile.

In Spring: @Cacheable for reading, @CacheEvict for deleting. Both work via a proxy, so not with calls within the same class.

## DIAGRAM Cache-aside
Request -> Redis : ask first
Redis -> Answer : hit
Redis -> Database : miss
Database -> Store with TTL : loaded
Store with TTL -> Answer : then
Change -> Database : first
Change -> Delete key : after the commit

## TEXT Level 3: Advanced
Why delete instead of updating? With two simultaneous changes, the older one could write to the cache last. Deleting is harmless in any order. A small gap remains: a reader loads the old value, a writer changes and deletes, the reader stores the old value. The TTL limits the damage.

Stampede: a popular value expires, and a thousand requests load it at the same time. Remedies: only one loads, and the others wait briefly or receive the old value. Or refresh it shortly before it expires. In addition, scatter lifetimes randomly so that not everything expires at the same time.

Non-existent keys: requests for unknown ids always reach the database. Store "does not exist" briefly as well.

Redis processes commands one after the other in one thread. A slow command holds up everybody. KEYS * and large DEL are forbidden in production; use SCAN and UNLINK.

Several commands that belong together: MULTI, or a Lua script, which runs without interruption. Pipelining saves round trips but is not atomic.

A lock with SET NX PX is good enough for avoiding duplicate work. It does not guarantee correctness: if the holder pauses for longer than the lifetime, there are two. When releasing, check with a script that it is still your own.

Persistence: RDB takes snapshots, AOF writes a log. With both, seconds can be lost. For a cache this does not matter, for a queue it does.

## CODE Production example
Cache-aside with everything that the simple version lacks: one loader per key, scattered lifetime, "does not exist" is stored too, and a failure of the cache does not cause a failure of the page.
```java
/** The few commands needed; in the application, implemented with StringRedisTemplate. */
interface RemoteCache {
    Optional<String> get(String key);
    void set(String key, String value, Duration ttl);
    void delete(String key);
}

class CacheAside {
    private static final String MISSING = "\u0000missing";
    private final RemoteCache cache;
    private final Duration ttl;
    private final ConcurrentHashMap<String, CompletableFuture<Optional<String>>> loading = new ConcurrentHashMap<>();

    CacheAside(RemoteCache cache, Duration ttl) { this.cache = cache; this.ttl = ttl; }

    Optional<String> get(String key, Function<String, Optional<String>> loader) {
        Optional<String> cached = readQuietly(key);
        if (cached.isPresent()) return cached.filter(value -> !value.equals(MISSING));

        var mine = new CompletableFuture<Optional<String>>();
        var other = loading.putIfAbsent(key, mine);
        if (other != null) return other.join();                 // somebody is already loading it
        try {
            Optional<String> loaded = loader.apply(key);
            writeQuietly(key, loaded.orElse(MISSING), loaded.isPresent() ? scattered() : Duration.ofSeconds(30));
            mine.complete(loaded);
            return loaded;
        } catch (RuntimeException e) {
            mine.completeExceptionally(e);
            throw e;
        } finally {
            loading.remove(key);
        }
    }

    /** Call after the commit of the change. */
    void changed(String key) { cache.delete(key); }

    private Duration scattered() {                              // 90 to 110 percent
        return ttl.multipliedBy(ThreadLocalRandom.current().nextLong(90, 111)).dividedBy(100);
    }

    private Optional<String> readQuietly(String key) {
        try { return cache.get(key); } catch (RuntimeException e) { return Optional.empty(); }
    }

    private void writeQuietly(String key, String value, Duration duration) {
        try { cache.set(key, value, duration); } catch (RuntimeException e) { /* the cache is optional */ }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Rarely changing, small, few instances | Caffeine in the process | No network |
| Shared by several instances | Redis | One state |
| Prices in the shopping basket | Database | Must be right |
| Ranking | Sorted set | Order built in |
| Reliable queue | Broker or table | Redis can lose data |

## TEXT Level 4: Architect
Before every cache stands the question: how old may the value be? Get the answer from the business. "Ten minutes" makes everything simple. "Not at all" means that no cache is allowed.

Consider the failure. If the database only copes with the load because 95 percent is answered from the cache, an empty Redis is an outage: suddenly twenty times as many queries arrive. Limit the simultaneous loading, and practise starting with an empty cache.

Two levels, Caffeine in front of Redis, bring more speed and one more place with old data. Only do this if measurements call for it.

Redis changed its licence in 2024, and Valkey was created as an open continuation. The commands are compatible.

## TEXT A design decision
The programme page is requested 2,000 times per second and changes about five times a day. Option one: Redis with a TTL of 60 seconds. Option two: Caffeine in each instance with 30 seconds. Option three: a CDN in front with Cache-Control for 30 seconds.

The page is the same for everybody, and 30 seconds of delay are acceptable. The team chooses option three: most requests no longer reach the application at all. For the number of free seats, there is a small separate request.

## LIST Common mistakes
- No TTL. Outdated for ever, memory full. Always set it.
- Overwriting instead of deleting. Old value wins. Delete.
- Deleting before the commit. Old value is loaded again. Afterwards.
- KEYS * in production. All wait. SCAN.
- Redis down means page down. Unnecessary. Timeout and database.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is cache-aside? | Look, load, store |
| Working | What do you do after a change? | Commit, delete, TTL |
| Advanced | What is a stampede? | One loads, scatter |
| Architect | What if the cache is empty? | Load on the database, limit |

## LIST Remember
- A cache is a copy.
- Every key has a TTL.
- Commit first, then delete.
- One loads for all.
- It must work without a cache too.

# Questions

## THEORY HARD
Why does one usually delete the key after a change instead of writing the new value into the cache? Describe a sequence in which writing leads to a permanently wrong value.
ANSWER: Two changes at the same time: A sets the price to 10, B then to 12. The database contains 12 at the end. The writes to the cache are not ordered, however: B writes 12, then the delayed A writes 10. The cache now contains 10 until the TTL expires. If both only delete, the order does not matter, and the next reader loads 12.
WHY: Deleting also saves work if the value is not needed at all. A small gap remains with a reader that loaded the old value before the change and stores it after the deletion. So a TTL is always needed as well.

## MULTIPLE_CHOICE HARD
A method is annotated with `@Transactional` and `@CacheEvict("films")`. Which order may lead to the old value remaining in the cache?
OPTIONS:
( ) The key is deleted after the commit
(*) The key is deleted before the commit; another request reads the old state from the database and stores it again
( ) The key is deleted twice, before and after the commit
( ) The key has a TTL of 10 seconds
ANSWER: Between deleting and committing, other transactions still see the old value. They find nothing in the cache, load the old value and put it back.
WHY: Which comes first depends on the order of the proxies in Spring. A `RedisCacheManager` built with `transactionAware()` only carries out the deletion after the commit. A `@TransactionalEventListener` achieves the same.

## CODE_OUTPUT MEDIUM
What do the marked commands return?
```text
SET stock 5
DECRBY stock 3
SET stock 10 NX
GET stock                 (a)
RPUSH q a b c
LPOP q
RPUSH q a
LRANGE q 0 -1             (b)
ZADD r 5 x 7 y
ZINCRBY r 3 x
ZREVRANGE r 0 0           (c)
```
ANSWER: (a) `2`: `SET ... NX` has no effect, as the key exists. (b) `b, c, a`: the first element is taken out at the front, and `a` is appended at the back. (c) `x`, as it now has 8 points and `y` has 7.
WHY: The commands show three typical uses: a counter with protection against overwriting, a queue, and a ranking. Each single command is atomic, a sequence of several is not.

## CODING HARD
Write a rate limiter: at most `limit` requests per user in a window of `n` seconds. Use a Lua script so that counting and setting the lifetime are inseparable. Why would two single commands be dangerous?
ANSWER: `INCR` creates the counter with 1 and otherwise increases it. With the first request, the lifetime is set. The script returns 1 if the request is permitted.
WHY: If the application crashes between `INCR` and `EXPIRE`, the key has no lifetime, and the user is blocked for ever. A script is carried out without interruption. This is a fixed window: at the boundary, twice the limit may get through in a short time. A sliding window with a sorted set or a token bucket is more precise.
EXAMPLE:
```lua
-- KEYS[1] = "rate:" .. user, ARGV[1] = limit, ARGV[2] = window in seconds
local count = redis.call('INCR', KEYS[1])
if count == 1 then
    redis.call('EXPIRE', KEYS[1], ARGV[2])
end
if count > tonumber(ARGV[1]) then
    return 0
end
return 1
```

## SCENARIO HARD
Every hour on the hour, the database load jumps to 100 percent for about 20 seconds, and many pages time out. Redis is used as a cache with a TTL of one hour; it is filled by a job at the start of the hour. What is happening, and what do you do?
ANSWER: All keys were written at the same time and so expire at the same time. Then thousands of requests hit the database simultaneously: a stampede.
- Immediately: scatter the lifetimes randomly, for example 60 minutes plus or minus 10.
- Only one loader per key: within an instance with a shared future, across instances with a short lock `SET ... NX PX`. The others wait briefly or receive the old value.
- Keep the old value longer than it is considered fresh ("stale while revalidate"): deliver immediately, refresh in the background.
- The job writes new values before the old ones expire.
- Limit the number of simultaneous load operations to the database, so that even with an empty cache it is only slower and does not fail.
- Metrics: hit rate, load operations per second, and an alarm if the rate drops.
WHY: The cache had hidden that the database cannot carry the full load. The same would happen with a restart of Redis. So test the empty cache as a planned exercise.
