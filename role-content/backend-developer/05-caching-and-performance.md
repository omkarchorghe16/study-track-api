# Topic: Caching and Performance

# Lesson

## TEXT Big picture
Performance means that a system answers quickly enough, also when many use it at the same time. Users leave slow pages, and slow services block the services that call them. In former times, one bought a larger computer. Today the main tool is understanding: where does the time go, and which work is unnecessary? Most improvements consist of not doing something: not calculating again, not waiting, not loading what nobody needs.

## TEXT Level 1: Basics
Think of a bakery in the morning. Popular rolls lie ready on the counter; that is a cache. Several sales people work side by side. Who wants a wedding cake orders it and collects it later. And only a certain number of people fit into the shop.

The same four ideas appear in every backend. Our example is a bike rental on the first warm Sunday of the year.

## TABLE Key terms
| Term | Meaning | In the bike rental |
| Latency | Time for one answer | 80 ms for the map |
| Throughput | Amount per time | 2,000 requests per second |
| Bottleneck | The narrowest point | Database at 100 percent |
| Cache | Copy at a quick place | Station names |
| Pool | Prepared, limited resources | 20 database connections |
| Backpressure | Slowing down the sender | 429, full queue |

## STEPS Level 2: Working knowledge
How to improve something that is slow:
1. Say what "quick enough" means, as a number.
2. Measure under realistic load, not on your laptop with ten rows.
3. Find the one narrowest point.
4. Ask whether the work can be left out, made smaller, done earlier or done later.
5. Change one thing.
6. Measure again and keep it only if it helps.
7. Stop when the number from step 1 is reached.

## DIAGRAM Where time can be saved
App -> CDN : pictures, station list
CDN -> Rate limit : what is not cached
Rate limit -> Rental API : accepted
Rental API -> Cache : asks first
Rental API -> Connection pool : if not found
Connection pool -> Database : few at once
Rental API -> Job queue : slow work later

## TEXT Level 3: Advanced
A system has exactly one narrowest point at a time. Improving anything else changes nothing. If the database is full, more application servers make it even worse, because they send more queries.

Near the limit, waiting times do not grow evenly but explosively. At 50 percent use, a request hardly waits; at 90 percent it waits many times as long. So leave some room, and refuse in good time instead of letting everybody wait.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| What may I keep, and for how long? | Caching strategies |
| What can Redis do for me? | Redis |
| What do p99 and queues mean? | Latency and throughput |
| How large should the pool be? | Connection pooling |
| How do I protect myself from too much? | Rate limiting |
| What may happen later? | Asynchronous processing |

## TEXT Level 4: Architect
Performance is a property with a price. Each cache, each queue and each copy makes the system harder to understand. So demand a number before, and a proof after.

Plan for the failure of the helpers. What happens if the cache is empty? If the database cannot carry the load without it, the cache is no longer an improvement but a part on which everything depends.

## TEXT A design decision
On the first warm Sunday, the map takes 6 seconds. Option one: double the servers. Option two: cache the station list for 10 seconds. Option three: rebuild the query.

Measuring shows that the database is full, and 80 percent of the queries ask for the same list. The team chooses option two in the morning; the load drops at once. Option three follows on Monday, because it was missing an index. Option one would have made it worse.

## LIST Common mistakes
- Optimising by feeling. The effort goes to the wrong place. Measure first.
- Looking only at the average. The slow tenth remains hidden. Look at p95 and p99.
- Caching a slow query without looking at it. The problem returns when the cache is empty. Repair it as well.
- Accepting everything. All wait, nobody is served. Set limits.

## LIST Remember
- First a number, then a measurement.
- There is one narrowest point.
- The best work is the work not done.
- Leave room; near the limit waiting explodes.
- Refuse in good time.
- Each aid can fail.

# Subtopic: Caching strategies

# Lesson

## TEXT Big picture
A cache keeps the result of expensive work so that the next one can have it cheaply. It works because requests are not evenly distributed: a few things are wanted all the time. In computers, there are caches everywhere, from the processor to the browser. The price is always the same: a copy can be out of date. So the central question is not how to store, but how old an answer may be, and what happens when the copy is missing.

## TEXT Level 1: Basics
Think of milk in the fridge. You do not walk to the shop for each coffee. But the milk has a date, the fridge is small, and if somebody else has finished the bottle, you notice too late.

The three questions of every cache are in this picture: how long is it good, what gets thrown out when there is no space, and how do I learn about changes? Our example is a bike rental with 300 stations.

## TABLE Key terms
| Term | Meaning | Small example |
| Hit and miss | Found, or not found | 95 of 100 found |
| TTL | Lifetime of an entry | 60 seconds |
| Eviction | Throwing out when full | Longest not used |
| Cache-aside | The program asks and fills | Usual case |
| Write-through | Writing also updates the cache | Price list |
| Stampede | All load the same thing at once | Popular entry expires |
| Stale | Out of date, but usable | Old station list |

## CODE First example
The most common pattern, cache-aside, in Python: look, load if it is missing, keep it with a lifetime. The program knows the cache, the database knows nothing about it.
```python
import time

cache = {}
TTL = 60


def station(station_id, load_from_db):
    entry = cache.get(station_id)
    if entry and entry["until"] > time.monotonic():
        return entry["value"]                       # hit
    value = load_from_db(station_id)                # miss
    cache[station_id] = {"value": value, "until": time.monotonic() + TTL}
    return value
```

## STEPS Level 2: Working knowledge
Before you add a cache:
1. Check whether the query itself can be quick, for example with an index.
2. Look at the figures: how often is the same thing read, how often does it change?
3. Ask the business how old the answer may be. "Ten seconds are fine" is a gift.
4. Choose the place: browser, CDN, memory of the service, common cache.
5. Choose the key with everything that changes the answer: language, customer, rights.
6. Set a lifetime for every entry, also if you delete on changes.
7. Set a maximum size.
8. Measure the hit rate and the age.

## DIAGRAM Reading and writing with cache-aside
Reader -> Cache : 1. ask
Cache -> Reader : hit
Reader -> Database : 2. on a miss
Reader -> New entry : 3. keep with TTL
New entry -> Cache : stored
Writer -> Database : 1. change
Writer -> Cache : 2. delete entry

## TEXT Level 3: Advanced
Why delete on a change and not write the new value? Two writers can overtake each other: the database ends with B, the cache with A, and it stays that way. After a deletion, the next reader loads the truth. A small gap remains even so: a slow reader can put back an old value just after the deletion. That is why every entry has a lifetime as a safety net.

The stampede: an entry that 1,000 requests per second want expires, and all 1,000 go to the database at the same moment. Three remedies: only one loads, the others wait; the old value is delivered while a new one is loaded in the background; lifetimes get a little chance, so that not all expire together.

Cache "does not exist" as well, but briefly. Otherwise a wrong id asked for a million times goes to the database a million times.

A cache in the memory of each instance is the fastest, but ten instances have ten different states. A user who lands on another one with each click sees the number jump. For things that change rarely, that does not matter.

Dangerous are answers that depend on the person. If the customer is missing in the key, somebody sees foreign data. This is the most serious cache error of all.

HTTP brings a complete cache system with it. With Cache-Control, a CDN can take most of the load without any code.

## CODE Production example
Station data in the memory of the service with Caffeine. It is better than a map with a date: the size is limited, only one thread loads per key, after 10 seconds it is renewed in the background while the old value is still delivered, and after 5 minutes the value is dropped in any case.
```java
record Station(long id, String name, int places) {}

interface StationSource {
    Station load(long id);
}

class StationCache {
    private final LoadingCache<Long, Station> cache;

    StationCache(StationSource source) {
        this.cache = Caffeine.newBuilder()
                .maximumSize(1_000)
                .refreshAfterWrite(Duration.ofSeconds(10))
                .expireAfterWrite(Duration.ofMinutes(5))
                .recordStats()
                .build(source::load);
    }

    Station get(long id) {
        return cache.get(id);
    }

    void changed(long id) {
        cache.invalidate(id);        // only in this instance; the others wait for the refresh
    }

    double hitRate() {
        return cache.stats().hitRate();
    }
}
```

## TABLE This or that
| Aspect | In the process | Common (Redis) | CDN and browser |
| Speed | Nanoseconds | Around a millisecond | No request to us at all |
| Same for all instances | No | Yes | Yes, per location |
| Deleting on purpose | Difficult | Easy | Possible in the CDN, not in the browser |
| Choose when | Small, rarely changing | Large, common, sessions | Public, equal for many |

## TEXT Level 4: Architect
Caches are easy to add and hard to remove. After a year, the system cannot live without them. So test regularly: does the service survive a start with an empty cache? If not, warm it up before traffic comes, or limit the load on the database.

Agree with the business on ages, and write them down: free bikes 10 seconds, prices 1 minute, account balance never. This turns "sometimes wrong" into a promise.

Several layers add up. Browser 60 seconds, CDN 60, service 60: a change is visible after three minutes in the worst case. Few layers with clear times are better than many.

And ask honestly: is the cache hiding a bad data model? A prepared table that is updated with each change is sometimes the better cache, because it is in the same transaction.

## TEXT A design decision
Prices change once a month, but then all must see the new price at the same second. Option one: cache with a lifetime of 60 seconds. Option two: delete in all instances by message. Option three: store prices with "valid from" and keep the coming one in the cache as well.

The team chooses option three. The change is not an event that has to be distributed any more, but a fact that is known in advance. Every instance switches by the clock. With option one, two customers would see different prices for a minute. If prices changed without notice, option two with a short lifetime as a net would be right.

## LIST Common mistakes
- No lifetime, because "we delete on changes". One forgotten place, and the error stays for ever. Always set one.
- Customer or language missing in the key. Foreign data appears. Put everything that changes the answer into it.
- No maximum size. Memory fills up. Limit it.
- Caching errors for as long as results. A short disturbance lasts for minutes. Keep them only briefly.
- Not measuring the hit rate. A cache with 5 percent only costs. Measure it and remove it if necessary.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a cache hit? | Found, saves work, may be old |
| Working | Delete or update on writing? | Delete, order, lifetime as a net |
| Advanced | How do you prevent a stampede? | One loads, old value, random time |
| Architect | When not to cache? | Rare repetition, exact values, hides bad model |

## LIST Remember
- How old may it be? Ask that first.
- Every entry has a lifetime, every cache a size.
- Delete on changes.
- Only one loads.
- The key contains everything that changes the answer.
- The system must survive an empty cache.

# Questions

## THEORY HARD
Why do you delete the entry after a change instead of writing the new value into the cache? Which gap remains?
ANSWER: Two writers can change the database in the order A, B, but the cache in the order B, A. Then the cache holds A for ever. Deleting has no order: the next reader loads the current value. The remaining gap: a reader misses, reads the old value from the database and is slow. Meanwhile somebody changes the value and deletes the entry. Then the reader writes the old value back. This is rare, and a lifetime limits it. If it must be excluded, one uses versions: the cache accepts only a newer one.
WHY: The order also counts: first change the database, then delete. The other way round, a reader fills the cache with the old value between the two steps, and that is much more likely.

## MULTIPLE_CHOICE MEDIUM
A page with the greeting "Hello Anna" is in the CDN. Ben sees "Hello Anna". What was done wrong?
OPTIONS:
(*) A personal answer was marked as cacheable for all
( ) The lifetime was too short
( ) The CDN has too few locations, so Anna and Ben share one of them
( ) The page was compressed
ANSWER: Personal answers need `Cache-Control: private` or `no-store`. The CDN kept the answer under the address alone, and delivered it to everybody.
WHY: This is a data leak and not a cosmetic mistake. It is safer to keep the page general and to load the personal part separately.

## CODING MEDIUM
Write a small Java cache in which only one thread loads a missing value, while others with the same key wait for the result.
ANSWER: The map holds not the value but a future. `putIfAbsent` lets exactly one thread win; it does the work, the others wait at the same future. If loading fails, the entry is removed, so that the next one can try again.
WHY: `computeIfAbsent` with the loading inside would work too, but would block other keys in the same area of the map during a slow load. In practice, one takes a library such as Caffeine, which adds lifetime and size.
EXAMPLE:
```java
class SingleLoadCache<K, V> {
    private final ConcurrentMap<K, CompletableFuture<V>> entries = new ConcurrentHashMap<>();
    private final Function<K, V> loader;

    SingleLoadCache(Function<K, V> loader) {
        this.loader = loader;
    }

    V get(K key) {
        CompletableFuture<V> mine = new CompletableFuture<>();
        CompletableFuture<V> existing = entries.putIfAbsent(key, mine);
        if (existing != null) {
            return existing.join();
        }
        try {
            V value = loader.apply(key);
            mine.complete(value);
            return value;
        } catch (RuntimeException e) {
            entries.remove(key, mine);
            mine.completeExceptionally(e);
            throw e;
        }
    }
}
```

## CODE_OUTPUT MEDIUM
A cache holds two entries and throws out the one that has not been used for the longest time. What does this Java program print?
```java
import java.util.LinkedHashMap;
import java.util.Map;

public class Lru {
    public static void main(String[] args) {
        Map<String, Integer> cache = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) {
                return size() > 2;
            }
        };
        cache.put("a", 1);
        cache.put("b", 2);
        cache.get("a");
        cache.put("c", 3);
        System.out.println(cache.keySet());
    }
}
```
ANSWER: It prints `[a, c]`. The `true` in the constructor orders by last access. By `get("a")`, a becomes the most recent, so b is the oldest when c arrives and is thrown out.
WHY: With `false`, the order of insertion would count, and a would be removed. This class is not safe for several threads, because even a `get` changes the order.

## SCENARIO MEDIUM
Every full hour, the database reaches 100 percent for a minute. The service caches 50,000 entries with a lifetime of one hour. What is going on?
ANSWER: Probably all entries were filled at about the same time, for example after a release or by a job on the hour, and so they all expire together. I check this with the hit rate over time: it drops exactly then. The remedy: each lifetime gets a random part, for example 50 to 70 minutes, so that the expiry is spread. In addition, only one request loads per key, and the old value is delivered during loading. In parallel I check whether another job runs on the hour.
WHY: Everything that is regular tends to run in step: expiry, scheduled jobs, repeated attempts. A little chance is the simplest remedy.

## SCENARIO HARD
After a restart of the common cache, the whole platform collapses, and it does not recover even though the cache is running again. Explain this and say what you change.
ANSWER: The cache is empty, so all requests go to the database, which was never built for this load. The queries take so long that they are broken off before the result gets into the cache. Clients repeat, and the load rises further. So the state keeps itself alive. For now: let in only a part of the traffic, for example 10 percent, until the cache is filled, then more. For the future: limit how many loads run at the same time, so that the database stays quick; deliver old values if loading fails; a small cache in the process before the common one; warm-up before traffic; and an exercise in which we empty the cache on purpose.
WHY: The hit rate hides growth. At 99 percent, losing the cache means a hundred times the load on the database.

# Subtopic: Redis

# Lesson

## TEXT Big picture
Redis is a store that keeps its data in memory and offers not only values but data structures: lists, sets, sorted sets, counters, streams. It answers in less than a millisecond and can handle around a hundred thousand simple commands per second on one core. It arose because relational databases are too slow and too elaborate for short-lived things such as sessions and counters. Many services use it as a cache, but it can do much more, as long as you remember that memory is small and volatile.

## TEXT Level 1: Basics
Think of the whiteboard in a workshop. Everyone sees it, you can write and wipe quickly, and it holds what is important right now. The contract is not kept on it, but in the filing cabinet.

Redis is the whiteboard, the database the cabinet. Our example is a bike rental with several instances of the service that share the whiteboard.

## TABLE Key terms
| Term | Meaning | Small example |
| Key | Name of an entry | session:7f3a |
| String | Text or number | Counter, JSON |
| Hash | Fields under one key | Station with name and places |
| Sorted set | Values with points, sorted | Ranking, time windows |
| Expiry | Entry disappears by itself | 30 minutes |
| Persistence | Copy on disk | RDB snapshot, AOF log |
| Lua script | Several steps as one | Check and count |

## CODE First example
Commands from the command line. The first line sets a session with a lifetime of 30 minutes. INCR counts without any lost update. The sorted set returns the three stations with the most rentals.
```bash
SET session:7f3a '{"customer":7}' EX 1800
GET session:7f3a

INCR rentals:2027-05-04
EXPIRE rentals:2027-05-04 172800

ZINCRBY busy:2027-05-04 1 "Main Station"
ZREVRANGE busy:2027-05-04 0 2 WITHSCORES
```

## STEPS Level 2: Working knowledge
Rules for daily use:
1. Name keys by a pattern: area:type:id, for example rental:session:7f3a.
2. Give each key a lifetime, unless there is a reason against it.
3. Set a maximum memory and a rule for throwing out.
4. Send several commands in one go (pipeline) instead of one after another.
5. Do reading and deciding in one step: with a suitable command, or with a short script.
6. Never use KEYS in production; it looks at everything and blocks. Take SCAN.
7. Set short time limits in the client, and decide what happens if Redis does not answer.

## DIAGRAM What Redis is used for
Service A -> Redis : session, cache
Service B -> Redis : same session
Redis -> Expiry : removes old entries
Redis -> Replica : copies, slightly later
Redis -> Disk : snapshot or log
Service A -> PostgreSQL : what must last

## TEXT Level 3: Advanced
Commands are executed one after another in one thread. So each single command is atomic, and nobody needs a lock. The other side: one slow command stops all. Reading a list with a million entries or deleting a huge key takes long enough for others to notice.

Persistence has two forms. A snapshot (RDB) is compact but loses everything since the last one. The log (AOF) is usually written once per second, so you lose about one second. If nothing may be lost, Redis is the wrong main store.

Replicas receive changes with a delay. If the main server fails, confirmed writes can be missing. This also concerns locks: two services can believe that they hold the same lock. For saving double work, a lock in Redis is fine. For correctness, the data store must check, for example with a rising number.

What happens when memory is full depends on a setting. With noeviction, writing fails; with allkeys-lru, the longest unused disappear. If you keep sessions and cache together, sessions can be thrown out for the cache. Separate them.

A cluster divides the keys over 16,384 slots. Commands with several keys work only if all are in the same slot. With a common part in curly brackets, such as {customer:7}:cart, you can force this.

A single very popular key cannot be divided. Put a small cache into the process before it.

Since 2024 there is Valkey, a fork that was created after a change of licence, and which is offered by many cloud providers. Commands and clients are largely the same.

## CODE Production example
A lock for a nightly job, so that only one instance runs it. It is better than SETNX with a separate EXPIRE, where a crash in between leaves the lock for ever. The random value makes sure that nobody deletes the lock of another after their own has expired; the script checks and deletes in one step.
```java
class JobLock {
    private static final RedisScript<Long> RELEASE = RedisScript.of("""
            if redis.call('GET', KEYS[1]) == ARGV[1] then
                return redis.call('DEL', KEYS[1])
            end
            return 0
            """, Long.class);

    private final StringRedisTemplate redis;

    JobLock(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /** Runs the job if no other instance is running it. */
    boolean runOnce(String job, Duration atMost, Runnable work) {
        String key = "lock:" + job;
        String owner = UUID.randomUUID().toString();
        Boolean acquired = redis.opsForValue().setIfAbsent(key, owner, atMost);
        if (!Boolean.TRUE.equals(acquired)) {
            return false;
        }
        try {
            work.run();              // must be harmless if it ever runs twice
            return true;
        } finally {
            redis.execute(RELEASE, List.of(key), owner);
        }
    }
}
```

## TABLE This or that
| Need | Structure | Commands |
| Session, cached answer | String | SET with EX, GET |
| Counter per minute | String | INCR, EXPIRE |
| Ranking | Sorted set | ZINCRBY, ZREVRANGE |
| Seen already? | Set, or string with NX | SADD, SET NX |
| Choose something else when | It must never be lost | A database |

## TEXT Level 4: Architect
Write down for each use what happens if Redis is empty, and what if it is not reachable. Cache: slower. Sessions: all logged out. Limits: open or closed? If the answer is "money is missing", the data is in the wrong place.

Separate uses by instance. A cache may throw out, a queue may not. A common instance makes one team's mistake a problem for all.

Estimate the memory: number of keys, times size, plus around 50 to 100 bytes of overhead per key. Ten million small sessions already need several gigabytes, and memory is far more expensive than disk.

Do you need Redis at all? For one instance, a cache in the process is enough. For a simple queue or lock, PostgreSQL suffices and is in the same transaction. A further system should replace a measured problem.

## TEXT A design decision
Several instances need common login sessions. Option one: sessions in PostgreSQL. Option two: Redis. Option three: signed tokens without a memory.

The team chooses option two. Sessions are read at each request, are small, and may be lost in an emergency; then people log in again. PostgreSQL would manage it with 100 requests per second, but not nicely with 5,000. With tokens, one could not end a session at once. If Redis were not yet in use for the limits, option one would be the right start.

## LIST Common mistakes
- Keys without a lifetime. Memory fills up over months. Always set one.
- KEYS * in production. Everything stands still. Use SCAN.
- GET, calculate, SET. Changes get lost. Use INCR or a script.
- Large values of several megabytes. They block the network and the thread. Divide or put elsewhere.
- No time limit in the client. If Redis hangs, all hang. Set 100 ms or so.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why is Redis fast? | Memory, simple commands, no locks |
| Working | How do you count safely? | INCR, atomic, expiry |
| Advanced | Is a Redis lock safe? | Expiry, owner, replicas; check in the store |
| Architect | What if Redis fails? | Decided per use, separated instances |

## LIST Remember
- Whiteboard, not filing cabinet.
- One command at a time, so keep them short.
- Every key has a lifetime.
- Check and act in one step.
- Decide what happens when it is empty.
- Separate cache from data that must stay.

# Questions

## THEORY MEDIUM
Redis executes commands in one thread. Which advantage and which danger does this have?
ANSWER: The advantage: each command runs completely before the next one begins. `INCR` or `SET ... NX` need no locks and are always right, also with a hundred clients. The danger: a single slow command stops all others. `KEYS *`, reading a list with a million entries, or a long script cause delays for everyone. So one uses `SCAN`, reads in parts, and keeps scripts short.
WHY: Newer versions use further threads for network and deletion in the background (`UNLINK`), but the execution of the commands stays one after another.

## MULTIPLE_CHOICE HARD
A lock with a lifetime of 30 seconds is held by service A. A pauses for 40 seconds (garbage collection) and then goes on working. Meanwhile B has the lock. What protects the data most reliably?
OPTIONS:
( ) A longer lifetime of 60 seconds
( ) A second Redis server as a replica
( ) A checks once more directly before writing that it still holds the lock
(*) The data store refuses writes with an older owner number
ANSWER: This is called a fencing token. A comes with number 33, B has already written with 34, so the store refuses A.
WHY: Any check in A can be followed by another pause before the write. Only the place that stores the data can decide for certain.

## CODING MEDIUM
Write a Java method with Redis that remembers for 24 hours whether a message has already been processed.
ANSWER: `setIfAbsent` with a lifetime is a single command: it returns true only for the first one. So two consumers cannot both believe they were first.
WHY: If the program crashes after setting and before the end of the work, the message counts as done although it is not. If this is not acceptable, the marker belongs in the database, in the same transaction as the result.
EXAMPLE:
```java
class SeenMessages {
    private final StringRedisTemplate redis;

    SeenMessages(StringRedisTemplate redis) {
        this.redis = redis;
    }

    boolean isFirstTime(String messageId) {
        Boolean first = redis.opsForValue()
                .setIfAbsent("seen:" + messageId, "1", Duration.ofHours(24));
        return Boolean.TRUE.equals(first);
    }
}
```

## THEORY HARD
What is the difference between the RDB snapshot and the AOF log? Which do you choose for sessions, and which for a pure cache?
ANSWER: RDB writes the whole content to a file at intervals. It is compact and starts quickly, but everything since the last snapshot is lost. AOF writes down each change, normally safe on disk once per second; the loss is about a second, the file is larger and the start slower. For sessions I take AOF, possibly with RDB, because logging out all users is annoying. For a pure cache I switch off both: the data can be loaded again, and writing costs only performance.
WHY: With snapshots, the process is copied by the operating system. With many changes at the same time, memory use can rise considerably. This must be planned for.

## SCENARIO MEDIUM
Redis reports 100 percent memory use, and writing fails with an "OOM command not allowed" error. What do you do?
ANSWER: The rule is `noeviction`, and memory is full. First I look at what is in it: `INFO memory`, `redis-cli --bigkeys`, and with `SCAN` a sample of the keys without a lifetime. Often one type has been written without an expiry for months. As immediate help, I raise the limit or delete a clearly unnecessary group in small steps with `UNLINK`. Then the cause: set lifetimes, reduce values, and choose the rule by purpose: `allkeys-lru` for a cache, `noeviction` for data that must not disappear, and these in separate instances. An alarm at 80 percent shows it earlier next time.
WHY: Simply switching to `allkeys-lru` makes the error message disappear. If sessions are in the same instance, users are then logged out at random.

## SCENARIO HARD
A ranking of the 10 most active riders among 5 million should be shown live in the app. The SQL query takes 20 seconds. How do you use Redis, and what do you do if Redis loses its data?
ANSWER: A sorted set per week: with each finished rental, `ZINCRBY ride:2027-18 1 customer:7`. The first ten come with `ZREVRANGE 0 9`, one's own place with `ZREVRANK`, both in well under a millisecond. The truth remains in the database. If the set is lost, a job calculates it again from the rentals into a new key and renames it at the end, so that nobody sees half results. Since an event can arrive twice, I count from an event table without doubles, or correct the set each night with the exact numbers. Old weeks get a lifetime.
WHY: The set is a derived view. Anything derived may be lost if one can build it again, and that must be tried out before it is needed.

# Subtopic: Latency and throughput

# Lesson

## TEXT Big picture
Latency is the time that one request takes. Throughput is how many are handled per second. They are often confused, but they are different things: a ship with a thousand containers has enormous throughput and terrible latency. Users feel latency, operators pay for throughput. Those who understand how the two are connected by waiting lines can explain why a system runs smoothly for months and then suddenly stands still.

## TEXT Level 1: Basics
Think of the checkout in a supermarket. Scanning takes two minutes per customer; that is the pure service time. If five people are in front of you, you wait ten more. With one checkout, 30 customers per hour are possible. If 29 come, it works, with lines now and then. If 31 come, the line grows without end.

It is exactly the same with a service. Our example is the map of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Service time | Pure working time | 20 ms |
| Waiting time | Time in the line | 200 ms |
| Percentile | So many percent are faster | p95 = 300 ms |
| Utilisation | Part of the time in use | 80 percent |
| Little's law | In the system = rate x time | 100/s x 0.2 s = 20 |
| Tail latency | The slowest few | p99, p99.9 |
| Saturation | More is waiting than can be done | Queue grows |

## CODE First example
Why the average deceives. 95 requests take 50 ms, 5 take 3 seconds. The average looks acceptable, but nobody has experienced it.
```python
times = [50] * 95 + [3000] * 5
times.sort()


def percentile(values, p):
    index = max(0, -(-len(values) * p // 100) - 1)   # round up, count from 0
    return values[index]


print("average", sum(times) / len(times))            # 197.5
print("p50", percentile(times, 50))                  # 50
print("p95", percentile(times, 95))                  # 50
print("p99", percentile(times, 99))                  # 3000
```

## STEPS Level 2: Working knowledge
How to examine a slow service:
1. Set a goal: p95 under 300 ms at 500 requests per second.
2. Measure latency as a distribution, for each endpoint.
3. Look at the four large resources: processor, memory, disk, network. Then the limited ones: threads, connections, locks.
4. For each, ask: how busy, how long is the line, are there errors?
5. Follow one slow request through all parts with a trace.
6. Remove the largest part, then measure again.
7. Raise the load step by step until the latency bends upwards. This is your limit; note it.

## DIAGRAM Where a request spends its time
Request -> Network : 30 ms
Network -> Waiting for a thread : 5 ms
Waiting for a thread -> Calculation : 10 ms
Calculation -> Waiting for connection : 120 ms
Waiting for connection -> Query : 15 ms
Query -> Answer : 20 ms

## TEXT Level 3: Advanced
Little's law is the most useful formula of all: number in the system = arrival rate times time spent. If 200 requests per second arrive and each holds a database connection for 50 ms, on average 10 connections are in use. If the query suddenly takes 500 ms, 100 are needed. The pool is empty, although not one more user has come.

Waiting does not grow evenly. In a simple model with one worker, the total time is service time divided by (1 minus utilisation). At 50 percent it doubles, at 80 percent it is five times, at 95 percent twenty times. This is why systems tip over so suddenly, and why 60 to 70 percent is a sensible target.

The slow tail multiplies. If a page needs 20 calls at the same time and each is slow in 1 percent of cases, 18 percent of the pages are slow. Remedies: fewer calls, time limits, and a second attempt to another server if the first takes unusually long.

Distance costs time that no program can save. Light in a glass fibre needs around 5 ms per 1,000 km in one direction. From Berlin to California and back that makes over 100 ms, for each round trip.

Percentiles must not be averaged. The p99 of ten servers is not the average of their p99 values. Collect distributions (histograms) and calculate from their sum.

A load test that waits for the answer before it sends the next request hides the problem: if the server is slow, the test asks less often. Real users keep coming. Test with a fixed arrival rate.

## CODE Production example
Three calls at the same time with a common time limit. It is better than one after another, because the time is that of the slowest and not the sum. The weather is only an addition: if it is late, the page appears without it instead of not at all.
```java
record Overview(String station, List<String> bikes, Optional<String> weather) {}

class OverviewLoader {
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    Overview load(Supplier<String> station, Supplier<List<String>> bikes,
                  Supplier<String> weather) {
        CompletableFuture<String> stationCall =
                CompletableFuture.supplyAsync(station, executor);
        CompletableFuture<List<String>> bikesCall =
                CompletableFuture.supplyAsync(bikes, executor);
        CompletableFuture<Optional<String>> weatherCall =
                CompletableFuture.supplyAsync(weather, executor)
                        .thenApply(Optional::of)
                        .completeOnTimeout(Optional.empty(), 150, TimeUnit.MILLISECONDS)
                        .exceptionally(error -> Optional.empty());

        CompletableFuture.allOf(stationCall, bikesCall, weatherCall)
                .orTimeout(1, TimeUnit.SECONDS)       // for the whole page
                .join();
        return new Overview(stationCall.join(), bikesCall.join(), weatherCall.join());
    }
}
```

## TABLE This or that
| Aspect | Improve latency | Improve throughput |
| Typical means | Less work, less distance, parallel | More workers, batches |
| Batches | Make it worse | Make it better |
| More servers | Help only against waiting | Help directly |
| Choose when | A person is waiting | Night job, mass data |

## TEXT Level 4: Architect
Give each part a budget. If the page may take 500 ms, 100 remain for the network, 50 for the gateway, 250 for the service, of these 100 for the database. Without a budget each team thinks its 200 ms are fine.

Plan for peaks and not for averages. A rental has ten times the traffic on a sunny Sunday. Either there is room, or it grows automatically and quickly enough, or something is refused.

Know the next limit. After the database comes perhaps the network, then a foreign service. A list of the known limits with numbers is worth more than any general statement about scaling.

Faster is not always worth it. From 400 to 200 ms, people notice something; from 40 to 20 hardly anyone does.

## TEXT A design decision
A list of rentals is slow for business customers: p99 is 8 seconds, p50 is 90 ms. Option one: more servers. Option two: find out what is different about the slow requests. Option three: a time limit of 2 seconds.

The team chooses option two. The slow ones all belong to customers with over 50,000 rentals; an index with the right order and pages solve it. More servers would not have helped, because it is not a line but the work itself. The time limit is added afterwards as protection.

## LIST Common mistakes
- Judging by the average. The slow ones stay hidden. Look at p95 and p99.
- Planning for 95 percent utilisation. The smallest peak tips it over. Leave a third free.
- Averaging percentiles. The number means nothing. Add up histograms.
- Loading one after another what is independent. Times add up. Do it in parallel.
- Testing with a closed loop. The test is gentler than reality. Use a fixed rate.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Latency or throughput? | Time for one; amount per time |
| Working | Why p99 and not the average? | Slow users, frequent visits |
| Advanced | What does Little's law say? | Number = rate x time, pool example |
| Architect | How much reserve do you plan? | Peaks, curve near the limit, budget |

## LIST Remember
- Users feel latency, not averages.
- In the system = rate x time.
- Above 80 percent, waiting explodes.
- The slow tail multiplies with each call.
- Distance costs time.
- Measure with a fixed arrival rate.

# Questions

## THEORY MEDIUM
A service receives 300 requests per second, each takes 0.2 seconds. How many are in progress at the same time, and what follows from this?
ANSWER: By Little's law, 300 times 0.2, so 60 on average. With one thread per request, at least 60 threads are needed, and more in reality, because the arrival varies. If each request holds a database connection only for 20 ms of that, 6 connections are enough on average. If the time rises to 2 seconds, 600 are in progress at the same time, with the same traffic.
WHY: The formula explains why a slow partner brings down one's own service: not more requests, but longer ones fill all places.

## MULTIPLE_CHOICE HARD
A page calls 30 services in parallel. Each answers slowly in 1 percent of cases. How many pages are roughly slow?
OPTIONS:
( ) 1 percent
(*) 26 percent
( ) 3 percent
( ) 0.3 percent
ANSWER: The page is quick only if all 30 are quick: 0.99 to the power of 30 is about 0.74. So around 26 percent are slow.
WHY: That is why the p99 of an inner service is nearly the everyday case for the page. The more is called, the stricter the inner goals must be.

## CODE_OUTPUT MEDIUM
In a simple model, the time in the system is service time divided by (1 - utilisation). What does this Python program print?
```python
service_ms = 10
for load in (0.5, 0.8, 0.9, 0.95):
    print(round(service_ms / (1 - load)), end=" ")
```
ANSWER: It prints `20 50 100 200`. From 50 to 80 percent utilisation the time rises by 30 ms, from 90 to 95 percent by 100 ms.
WHY: The last few percent of utilisation are paid for with a lot of waiting. Real systems do not follow the model exactly, but the shape of the curve is the same.

## SCENARIO MEDIUM
After a release the p50 is unchanged, but the p99 has risen from 300 ms to 4 seconds. Where do you look?
ANSWER: The normal case is not affected, so it concerns certain requests or certain moments. I compare the slow traces: do they have something in common, such as customer, endpoint, server, region or time? Typical causes: customers with much data and a new query without an index; a cache that misses in 1 percent of cases; one bad server out of many; pauses of the garbage collector; waiting for a lock or a connection; a repeated attempt after a time limit, recognisable by round values such as 3 seconds. Since it began with the release, I compare its changes with the pattern found, and take it back if it affects customers.
WHY: An unchanged p50 rules out much: general slowness, too few servers, the network. The distribution is itself a clue.

## THEORY HARD
Why can a load test show good values although the system collapses in production with the same number of requests?
ANSWER: Many tools work with a fixed number of virtual users, who wait for the answer before they send the next request. If the server hangs for 10 seconds, each user sends nothing for so long, and the test measures one slow request instead of the thousand that would have arrived in this time. Real users come independently of that. So one tests with a fixed arrival rate and measures the time from the planned start. Other reasons: too little data, the cache is always warm, only one endpoint, no parallel jobs, no slow partners.
WHY: The effect is known as coordinated omission. It makes the p99 look better by orders of magnitude.

## SCENARIO HARD
Your service calls an address check that normally takes 50 ms. Today it takes 10 seconds, and your whole service stops responding, even endpoints that do not need the check. Explain it with numbers and name the remedies.
ANSWER: With 40 requests per second for the check, 40 times 0.05, so 2 threads are in use. With 10 seconds, it is 400. If the server has 200 threads, all of them wait for the check after 5 seconds, and nobody handles the other endpoints. Remedies: a time limit suited to the normal value, for example 300 ms; then at most 12 threads are in use. A separate limit for this call, for example 20 at the same time; whoever does not get a place gets an error at once. A circuit breaker that does not even try after many errors. And a decision by the business on whether an order can go on without the check. Virtual threads remove the limit of 200, but then the waiting requests fill memory and connections.
WHY: The failure does not arise from the slow partner, but from the missing limit. Slow is more dangerous than broken, because broken answers quickly.

# Subtopic: Connection pooling

# Lesson

## TEXT Big picture
A connection to a database is expensive to set up: network, encryption, login, memory on the server. If each request built its own, setting up would often take longer than the query. A pool keeps a number of open connections ready and lends them out. That saves time and, just as important, it limits how many work on the database at once. A wrongly set pool is one of the most frequent causes of outages, and the usual reaction, making it larger, often makes it worse.

## TEXT Level 1: Basics
Think of the shopping trolleys of a supermarket. There are 50. Whoever comes in takes one, and brings it back at the end. If all are in use, you wait. If somebody takes a trolley home, one is missing for ever.

And more trolleys do not make the checkouts quicker, the aisles only get fuller. Our example is the rental service with its PostgreSQL database.

## TABLE Key terms
| Term | Meaning | Small example |
| Pool | Prepared connections to borrow | 10 connections |
| Pool size | Maximum number | maximumPoolSize |
| Waiting time | How long one waits for a free one | connectionTimeout |
| Leak | Borrowed and never returned | Forgotten close |
| Maximum lifetime | Connection is replaced | 30 minutes |
| Pooler | Pool as a separate program | PgBouncer |

## CODE First example
Borrowing and returning in Java. try-with-resources returns the connection in any case, also after an exception. With a pool, close does not close the connection but puts it back.
```java
int freeBikes(DataSource pool, long stationId) throws SQLException {
    String sql = "SELECT count(*) FROM bike WHERE station_id = ?";
    try (Connection connection = pool.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
        statement.setLong(1, stationId);
        try (ResultSet rows = statement.executeQuery()) {
            rows.next();
            return rows.getInt(1);
        }
    }   // here the connection goes back into the pool
}
```

## STEPS Level 2: Working knowledge
Setting up a pool:
1. Calculate the need: requests per second times the time for which each holds a connection.
2. Start small, for example with 10, and measure.
3. Multiply by the number of instances. The sum must stay below the limit of the database, with reserve for jobs and administrators.
4. Set the waiting time short: 1 to 3 seconds instead of 30. A quick error is better than a long line.
5. Set the maximum lifetime below that of the database and the firewall.
6. Switch on the detection of leaks in test.
7. Watch: connections in use, waiting requests, waiting time.

## DIAGRAM The way of a connection
Request -> Pool : asks for a connection
Pool -> Query : free one available
Pool -> Waiting line : all in use
Waiting line -> Query : one was returned
Waiting line -> Error : after 2 seconds
Query -> Database : executes
Query -> Pool : returned at the end

## TEXT Level 3: Advanced
Why is a small pool often faster? The database has, say, 8 cores. If 200 queries run at the same time, they compete for cores, memory and locks and keep getting in each other's way. With 20, each is finished sooner, and the line outside is served more quickly. A well-known rule of thumb as a starting point is twice the number of cores, plus something for disks. Then measure.

What counts is how long a connection is held, not how long the query runs. If a program borrows one, calls a foreign service for 800 ms and then saves, the connection is blocked for all that time. Do not call anything outside within a transaction. In Spring, open-in-view keeps the connection until the answer is written; switch it off.

A pool can lock itself. If a request holds one connection and needs a second one at the same time, for example through a new inner transaction, then with ten such requests at once each holds one and waits for a second. Nobody gives anything back.

With virtual threads, thousands of requests can run at once. Then the pool becomes the actual limit, and this is right. Just make sure that the waiting time is short.

In PostgreSQL each connection is its own process. Several hundred idle ones cost memory. With very many instances or functions in the cloud, a pooler in between combines them. In its transaction mode, a connection belongs to you only for one transaction; settings per session and some locks then do not work as usual.

## CODE Production example
Settings for HikariCP in Spring Boot. They are better than the defaults for a service with short requests: a request gives up after 2 instead of 30 seconds, forgotten connections are reported, and the database itself ends statements that run too long.
```yaml
spring:
  jpa:
    open-in-view: false             # give the connection back early
  datasource:
    url: jdbc:postgresql://db:5432/rental
    hikari:
      pool-name: rental
      maximum-pool-size: 12         # 6 instances x 12 = 72, database allows 100
      minimum-idle: 12              # constant size, no building up at the peak
      connection-timeout: 2000      # ms; default is 30000
      max-lifetime: 1500000         # 25 minutes, below the firewall's 30
      leak-detection-threshold: 20000
      data-source-properties:
        options: "-c statement_timeout=5000 -c idle_in_transaction_session_timeout=10000"
```

## TABLE This or that
| Aspect | Pool in the service | Pooler in between | No pool |
| Setting up | At the start | Once, for all | At each request |
| Limit applies to | One instance | All instances | Nobody |
| Session functions | Yes | Limited | Yes |
| Choose when | Normal services | Very many instances, functions | Scripts, rare jobs |

## TEXT Level 4: Architect
Add up all connections: services times instances times pool, plus jobs, plus tools, plus twice the number during a rolling release. Many a database has refused connections exactly during a release, because old and new instances ran at the same time.

Automatic scaling and databases do not go together without thinking. If the service doubles its instances under load, it also doubles the pressure on the narrowest point. Limit the number of instances, or place a pooler in between.

Separate important from unimportant. A report should not be able to take all connections from the rental. Two pools, with 10 and 2, are a simple protection.

The same thinking applies to all limited resources: HTTP connections to partners, threads, licences.

## TEXT A design decision
At peak times there are errors: "Connection is not available, request timed out after 30000ms". Option one: pool from 10 to 100. Option two: find out what holds the connections. Option three: more instances.

The team chooses option two. The trace shows that each connection is held for 900 ms, 20 of which are for queries; the rest is a call to the payment service inside the transaction. After moving this call, 10 connections are enough for forty times the traffic. Option one would have loaded the database with 600 connections and postponed the problem by a few weeks.

## LIST Common mistakes
- Making the pool larger at every error. The database gets slower. Look at the holding time first.
- Calling foreign services within a transaction. The connection waits as well. Do it before or after.
- Waiting time of 30 seconds. All threads fill up. Set 1 to 3 seconds.
- Not closing after an exception. The pool runs dry over days. try-with-resources.
- Counting only one instance. The sum exceeds the limit. Calculate with all, also during a release.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why a pool? | Setting up is expensive, limits load |
| Working | How do you calculate the size? | Rate x holding time, sum of all instances |
| Advanced | Why can a larger pool be slower? | Competition for cores and locks |
| Architect | Many instances, one database? | Sum, pooler, limits, separate pools |

## LIST Remember
- Holding time counts, not query time.
- Small is often quicker.
- Wait briefly, then give up.
- Nothing foreign inside a transaction.
- Add up all instances.
- Always give back.

# Questions

## THEORY MEDIUM
How do you estimate the right size of a connection pool?
ANSWER: I start with the need: requests per second times the time for which a request holds a connection. At 200 per second and 30 ms that is 6 on average; with room for fluctuation perhaps 10 to 12. Then I check the upper side: what can the database handle at once? A starting point is about twice its number of cores, for all instances together. Then I measure under load: if waiting for a connection rises while the database is bored, more may help. If the database is busy, more does harm.
WHY: The number is no measure of quality. A pool of 10 can handle thousands of requests per second if each needs it for only 2 ms.

## MULTIPLE_CHOICE HARD
A method in a transaction calls a second one with `REQUIRES_NEW`. Pool size: 10. With 10 simultaneous requests, everything hangs until the time limit. Why?
OPTIONS:
( ) `REQUIRES_NEW` closes the first connection
( ) The database allows only 10 tables per transaction
(*) Each request holds one connection and waits for a second one
( ) The second method runs in another thread that has no rights to the pool
ANSWER: The outer transaction is only suspended; its connection stays borrowed. The inner one needs another. If all ten are held by outer transactions, nobody can continue: the pool has locked itself.
WHY: With little traffic this never appears. The clean solution is to avoid the second connection. As a pure protection, the pool must be larger than the number of simultaneous requests.

## CODE_OUTPUT MEDIUM
Two threads share a pool with one connection. What does this Java program print?
```java
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

public class TinyPool {
    public static void main(String[] args) throws Exception {
        Semaphore pool = new Semaphore(1);
        pool.acquire();                                   // first request, never returns it
        boolean second = pool.tryAcquire(50, TimeUnit.MILLISECONDS);
        System.out.println(second + " " + pool.availablePermits());
        pool.release();
        System.out.println(pool.tryAcquire(50, TimeUnit.MILLISECONDS));
    }
}
```
ANSWER: It prints `false 0` and then `true`. The second request waits for 50 ms and gives up, because the only place is taken. After the release, it works at once.
WHY: A pool is basically such a counter with a waiting time. Without `release`, for example after an exception without `finally`, the place is lost for ever: that is a leak.

## SCENARIO MEDIUM
Every few days the service stops with "connection is not available". After a restart it works again. The traffic is even. What do you suspect?
ANSWER: A leak: somewhere a connection is borrowed and not returned, probably only in a rare error path. The curve of connections in use shows it: it rises in small steps and never goes back. I switch on `leak-detection-threshold`; HikariCP then reports the place in the code that borrowed it. Usually it is a missing try-with-resources or a stream from the database that is not closed. I correct it, search for the same pattern, and add an alarm on "in use" over a long period. Until then, a planned restart is a stopgap.
WHY: "A restart helps" nearly always points to something that is used up slowly: connections, memory, file handles, threads.

## SCENARIO HARD
Your service runs with 5 to 40 instances, depending on load, each with a pool of 20. The database allows 300 connections. On the first sunny day, everything fails. What happened, and how do you rebuild it?
ANSWER: 40 times 20 makes 800, far above 300. New instances did not get connections, failed at the start and were restarted, while the existing ones were also refused. And even 300 active queries would have been too many for the cores. The scaling increased the pressure on the narrowest point. Now: limit the instances to 12 and reduce the pool to 8. Then rebuild: a pooler such as PgBouncer in transaction mode in front, which allows many clients and uses perhaps 40 real connections. Check that nothing depends on session functions. Reads go partly to a cache or a copy. The scaling gets an upper limit that fits the database, and above it, requests are refused with 503.
WHY: Scaling moves the limit but does not remove it. The upper limit belongs to the calculation from the first day.

## CODING MEDIUM
This code holds a connection too long. Rewrite it: `@Transactional void finish(long id) { Rental r = load(id); long price = tariff.fetchPrice(r); save(r.finish(price)); }`, where `fetchPrice` calls a foreign service.
ANSWER: The call to the outside moves between two short transactions. The first reads, the second writes, and it checks that nothing has changed in the meantime. `TransactionTemplate` makes the borders visible.
WHY: Now each connection is held for a few milliseconds. The price for this: between the two, somebody else can end the rental. The condition in the UPDATE catches it, and the result shows it.
EXAMPLE:
```java
record OpenRental(long id, long minutes) {}

interface TariffClient {
    long fetchPrice(OpenRental rental);       // slow, over the network
}

interface RentalRows {
    OpenRental loadOpen(long id);
    int finish(long id, long priceCents);     // UPDATE ... WHERE id = ? AND ended_at IS NULL
}

class FinishRental {
    private final RentalRows rows;
    private final TariffClient tariff;
    private final TransactionTemplate transaction;

    FinishRental(RentalRows rows, TariffClient tariff, TransactionTemplate transaction) {
        this.rows = rows;
        this.tariff = tariff;
        this.transaction = transaction;
    }

    boolean finish(long id) {
        OpenRental rental = transaction.execute(status -> rows.loadOpen(id));
        long price = tariff.fetchPrice(rental);                 // no connection held here
        Integer changed = transaction.execute(status -> rows.finish(id, price));
        return changed != null && changed == 1;
    }
}
```

# Subtopic: Rate limiting

# Lesson

## TEXT Big picture
Rate limiting restricts how many requests a caller may send in a certain time. Without it, one faulty script, one greedy partner or one attacker can use up everything that was meant for all. It arose with public APIs, but it is just as useful inside a company: a loop with an error in the neighbouring team is as effective as an attack. A limit is therefore not mistrust, but fairness, and it keeps costs predictable.

## TEXT Level 1: Basics
Think of a fairground ride where each child gets a card with ten rides. Every minute, one new ride is added, but never more than ten. A child can take ten in a row, and must then wait. No child can occupy the ride the whole afternoon.

This is the token bucket, the most common procedure. Our example is the partner API of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Limit | Allowed amount per time | 100 per minute |
| Burst | Short peak that is allowed | 20 at once |
| Token bucket | Tokens grow back evenly | 10 per second, at most 20 |
| Fixed window | Counter per clock minute | 10:01 to 10:02 |
| Sliding window | The last 60 seconds | Always exact |
| 429 | Too many requests | With Retry-After |
| Load shedding | Refusing under overload | 503 for unimportant things |

## CODE First example
A refusal that helps the client. It sees the reason, how long it has to wait, and can slow down by itself.
```http
HTTP/1.1 429 Too Many Requests
Retry-After: 7
Content-Type: application/problem+json

{
  "title": "Too many requests",
  "status": 429,
  "detail": "Limit of 100 requests per minute reached.",
  "code": "RATE_LIMITED"
}
```

## STEPS Level 2: Working knowledge
Introducing a limit:
1. Look at real traffic: how much do normal callers send, and what are their peaks?
2. Decide by what you count: API key, customer, address. Best is a known identity.
3. Set the limit well above normal use, with room for a burst.
4. Give expensive endpoints their own, lower limit.
5. First only observe: record who would be refused.
6. Then switch on, with 429 and Retry-After.
7. Document it, and offer partners a way to more.

## DIAGRAM The token bucket
Refill -> Bucket : 10 per second
Bucket -> Overflow : more than 20
Request -> Bucket : takes one token
Bucket -> Accepted : token available
Bucket -> 429 : empty
Accepted -> Rental API : processed

## TEXT Level 3: Advanced
The procedures differ in detail. A fixed window is simple but has a weak point at the border: 100 requests at 10:01:59 and 100 at 10:02:00 make 200 in one second. A sliding window avoids this and needs more memory. The token bucket allows short peaks and limits the average, with only two numbers per caller.

With several instances, each would count for itself. With 10 instances and a limit of 100, up to 1,000 would be possible. Either a common store counts, usually Redis, or each instance gets a tenth, which is inexact with uneven distribution. Checking and counting must be one step, or two requests both take the last token.

What if the store does not answer? For a fairness limit, let requests through and raise an alarm; the service should not fail because of the protection. For limits at the login, a small local limit remains as a replacement.

Counting by address has pitfalls. A whole company or a mobile network can stand behind one address. And if you believe the header X-Forwarded-For without checking, anyone can invent their address. Accept it only from your own proxy.

A limit per caller does not protect against the sum. A thousand well-behaved callers can overload you too. For that you need a limit on simultaneous work and an order of importance: ending a rental comes before the statistics.

## CODE Production example
A token bucket for all instances in Redis. It is better than INCR per minute, because it has no weak point at the border and allows peaks. The script runs as one step, uses the clock of Redis for all, and the entry disappears by itself when it is no longer needed.
```java
class RedisTokenBucket {
    private static final RedisScript<Long> TAKE = RedisScript.of("""
            local per_ms   = tonumber(ARGV[1]) / 1000
            local capacity = tonumber(ARGV[2])
            local t   = redis.call('TIME')
            local now = t[1] * 1000 + math.floor(t[2] / 1000)
            local b   = redis.call('HMGET', KEYS[1], 'tokens', 'at')
            local tokens = tonumber(b[1]) or capacity
            local at     = tonumber(b[2]) or now
            tokens = math.min(capacity, tokens + (now - at) * per_ms)
            local wait = 0
            if tokens >= 1 then
                tokens = tokens - 1
            else
                wait = math.ceil((1 - tokens) / per_ms)
            end
            redis.call('HSET', KEYS[1], 'tokens', tostring(tokens), 'at', now)
            redis.call('PEXPIRE', KEYS[1], math.ceil(capacity / per_ms))
            return wait
            """, Long.class);

    private final StringRedisTemplate redis;

    RedisTokenBucket(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /** 0 = accepted, otherwise milliseconds until the next attempt makes sense. */
    long take(String caller, int perSecond, int burst) {
        Long wait = redis.execute(TAKE, List.of("limit:" + caller),
                String.valueOf(perSecond), String.valueOf(burst));
        return wait == null ? 0 : wait;
    }
}
```

## TABLE This or that
| Procedure | Peaks | Memory per caller | Weak point |
| Fixed window | Up to double at the border | 1 number | Border |
| Sliding log | Exact | One entry per request | Memory |
| Token bucket | Allowed, limited | 2 numbers | Two values to explain |
| Choose when | Token bucket for APIs | Fixed window for daily quotas | Log for few, sensitive actions |

## TEXT Level 4: Architect
Put limits in several places. At the edge, crude ones against floods. At the gateway, per customer and tariff. In the service, those that need knowledge of the business, such as five reservations per customer per day.

A limit is part of the product. With partners it stands in the contract, and more can cost money. So limits belong in a configuration per customer and not in the code.

Think of your own systems. Background jobs should have their own, lower limit, so that they give way to people.

Clients must take part. A client that repeats at once after 429 makes it worse. In your own clients, build in waiting with some chance, and respect Retry-After.

## TEXT A design decision
A partner hotel sends 50 requests per second at check-in time, otherwise nothing. The limit is 10 per second. Option one: raise the limit to 50. Option two: a burst of 200 at 10 per second. Option three: a combined endpoint for many guests.

The team chooses option two at once. The peak lasts only a few seconds, and the average stays low, which is exactly what the bucket is for. Option three is discussed with the partner, because one call for 40 guests is better for both sides. A general raise would take away the protection all day.

## LIST Common mistakes
- One counter per instance. The real limit is a multiple. Count together.
- Reading, then writing the counter. Two pass at once. One script or one command.
- 429 without Retry-After. Clients guess and repeat at once. Say how long.
- Limiting by address only. Whole companies are blocked. Prefer the identity.
- Switching on without observing. The best customer is refused. First only record.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why limits? | Fairness, protection, costs |
| Working | How does a token bucket work? | Refill, capacity, burst |
| Advanced | How do you count over many instances? | Common store, atomic, failure |
| Architect | Where do limits belong? | Edge, gateway, service; importance |

## LIST Remember
- Limits are fairness.
- The bucket allows peaks and limits the average.
- Count together and in one step.
- Say how long to wait.
- Observe first, then switch on.
- The sum also needs a limit.

# Questions

## THEORY MEDIUM
Which weakness does the fixed window have, and how does the token bucket avoid it?
ANSWER: The counter of the fixed window starts anew at each full minute. With a limit of 100, somebody can send 100 in the last second of one minute and 100 in the first of the next, so 200 within two seconds. The token bucket knows no border: tokens grow back evenly, for example 100 per minute, and at most as many as the capacity can be used at once. So peak and average are set separately.
WHY: For daily quotas in a contract, the fixed window is nevertheless good, because it is easy to explain: "10,000 per calendar day".

## MULTIPLE_CHOICE MEDIUM
A service runs with 8 instances. Each counts requests per customer in its own memory, limit 100 per minute. What can a customer actually send?
OPTIONS:
( ) Exactly 100 per minute
( ) About 12 per minute
( ) As many as they like
(*) Up to 800 per minute, depending on the distribution
ANSWER: Each instance knows only its own share. With even distribution, each sees an eighth, so the limit is reached only at 800.
WHY: If the number of instances changes automatically, the real limit changes as well. A common counter solves it; as a rough protection, the local one can stay.

## CODING MEDIUM
Write a token bucket in Java for one process. The clock should be replaceable for tests.
ANSWER: Only the number of tokens and the time of the last calculation are stored. At each request, the tokens that have grown since then are added, at most up to the capacity. No timer is needed.
WHY: `System.nanoTime` is suitable and not the time of day, because that can jump. `synchronized` makes checking and taking one step.
EXAMPLE:
```java
class TokenBucket {
    private final double tokensPerNano;
    private final double capacity;
    private final LongSupplier nanoClock;
    private double tokens;
    private long last;

    TokenBucket(double perSecond, int capacity, LongSupplier nanoClock) {
        this.tokensPerNano = perSecond / 1_000_000_000d;
        this.capacity = capacity;
        this.nanoClock = nanoClock;
        this.tokens = capacity;
        this.last = nanoClock.getAsLong();
    }

    synchronized boolean tryTake() {
        long now = nanoClock.getAsLong();
        tokens = Math.min(capacity, tokens + (now - last) * tokensPerNano);
        last = now;
        if (tokens < 1) {
            return false;
        }
        tokens -= 1;
        return true;
    }
}
```

## CODE_OUTPUT MEDIUM
A bucket with capacity 3 gains 1 token per second. What does this Python program print?
```python
def simulate(arrivals, rate=1, capacity=3):
    tokens, last, result = capacity, 0, ""
    for t in arrivals:
        tokens = min(capacity, tokens + (t - last) * rate)
        last = t
        if tokens >= 1:
            tokens -= 1
            result += "+"
        else:
            result += "-"
    return result


print(simulate([0, 0, 0, 0, 1, 1, 10, 10, 10, 10]))
```
ANSWER: It prints `+++-+-+++-`. Three pass at once, the fourth is refused. After one second there is one token, so one passes. By second 10 the bucket is full again, but only up to 3, not 9.
WHY: The capacity limits how much can be saved up during quiet times. Without it, a caller could store up a whole night and then send everything at once.

## SCENARIO MEDIUM
After the limit is switched on, a large customer complains: all their employees get 429, although each only clicks a little. What is wrong?
ANSWER: You probably count by address. The whole company goes to the internet through one address, so 500 employees share the limit of one person. I check this in the records: one address, many different logins. The correction is to count logged-in callers by user or company, and to use the address only for requests without a login, with a much higher limit. In the meantime the customer gets an exception with an expiry date. I also check that the address comes from our own proxy and not from a header that anyone can set.
WHY: The error would have been visible beforehand if the limit had first only been observed: the large customer would have been at the top of the list.

## SCENARIO HARD
On the first warm Sunday, the traffic is five times what the system can handle, all from genuine users within their limits. How do you keep the most important things running?
ANSWER: Limits per user do not help here, I need load shedding by importance. Beforehand I classify: ending a rental and paying come first, then starting, then the map, last history and statistics. The entrance measures how long requests wait or how many are in progress. If this exceeds a value, it first refuses the least important, quickly, with 503 and Retry-After. The app reacts to this: it hides the history and refreshes the map less often. The map comes from the CDN with 30 seconds of age. In parallel, servers grow within the limit of the database. Requests that have waited longer than the client does are thrown away, because nobody needs the answer any more.
WHY: Without a choice, the system refuses at random, and then somebody cannot give back their bike while others look at statistics. What matters is decided in peace, not on Sunday.

# Subtopic: Asynchronous processing

# Lesson

## TEXT Big picture
Asynchronous processing means: accept the task, answer at once, and do the work later. A person should not have to wait until a PDF is created, an email is sent and a video is converted. Before, the browser simply hung until everything was finished, and a disturbance of the mail server prevented an order. Separating "accepted" from "done" makes answers quick, smooths peaks and keeps disturbances apart. The price is that you now have to know and show in which state each task is.

## TEXT Level 1: Basics
Think of the dry cleaner's. You hand in the coat, get a ticket and leave. The cleaning takes place when there is time. With the ticket you can ask, or you get a message. If the coat is lost, there must be a book in which it is listed.

The ticket is the job number, the book the table of jobs. Our example is the yearly report of a bike rental, which takes two minutes.

## TABLE Key terms
| Term | Meaning | Small example |
| Job | A task with a state | Create report 81 |
| Worker | Program that does jobs | 4 in parallel |
| 202 Accepted | Taken on, not finished | With the address of the job |
| Polling | Asking again and again | Every 5 seconds |
| Retry | New attempt after an error | After 1, 2, 4 minutes |
| Dead job | Given up after several attempts | A person looks at it |
| Scheduler | Starts at fixed times | Every night at 2 |

## CODE First example
The conversation between client and server. The first answer comes in milliseconds and names the place where one can ask. Later, the state contains the address of the result.
```http
POST /reports HTTP/1.1
{"year": 2026}

HTTP/1.1 202 Accepted
Location: /reports/81
Retry-After: 5

GET /reports/81 HTTP/1.1

HTTP/1.1 200 OK
{"id": 81, "state": "RUNNING", "percent": 40}

--- later ---
{"id": 81, "state": "DONE", "download": "/reports/81/file"}
```

## STEPS Level 2: Working knowledge
Building a reliable background job:
1. Save the job in the database, in the same transaction as the event that causes it.
2. Answer with 202 and the address of the job.
3. A worker takes a job, marks it as its own with a time, and does it.
4. On success: state DONE with the result.
5. On an error: note it, set the next attempt later, with growing pauses.
6. After, for example, 5 attempts: state FAILED, and a message to a person.
7. Jobs whose worker has disappeared are released after a time.
8. The work itself must be harmless when repeated.

## DIAGRAM The life of a job
Waiting -> Running : worker takes it
Running -> Done : success
Running -> Waiting : error, later again
Running -> Failed : fifth error
Running -> Waiting : worker disappeared
Failed -> Waiting : started by hand

## TEXT Level 3: Advanced
@Async or a thread in the background is not enough for important things. If the server is restarted, all tasks in memory are gone, without a trace. For an email with an advertisement this may be acceptable, for a bill it is not.

Where do the jobs wait? For moderate amounts, a table in your database is best: job and business data are in one transaction, and you can look with SQL. SKIP LOCKED lets several workers take jobs without getting in each other's way. With thousands per second or many different receivers, a message queue is better.

Jobs run at least once, sometimes twice: the worker finishes the work and crashes before it can note this. So the work must be idempotent, for example with a key per job for the payment provider.

A worker that takes long must show that it is still alive, by renewing its time regularly. Otherwise another takes over the job while the first is still working on it.

Order is not guaranteed with several workers. "Create customer" and "change customer" can overtake each other. If the order matters, process per customer one after another.

Watch the age of the oldest waiting job. The number alone says little: 10,000 waiting are fine if they are done in a minute.

Shutting down needs care too. At a release, a worker should take nothing new, finish the current job or give it back, and only then end.

## CODE Production example
Workers with a table in PostgreSQL. It is better than @Async, because nothing gets lost in a restart, and better than a simple SELECT, because SKIP LOCKED gives each job to only one worker. If the worker dies, the job becomes free again after five minutes. Lock and work are separate, so no transaction stays open during the work.
```java
record Job(long id, String type, String payload, int attempts) {}

class JobTable {
    private final JdbcTemplate jdbc;

    JobTable(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Takes the next due job for five minutes; attempts already counts this one. */
    Optional<Job> takeNext() {
        return jdbc.query("""
                UPDATE job
                SET    run_after = now() + interval '5 minutes', attempts = attempts + 1
                WHERE  id = (SELECT id FROM job
                             WHERE  state = 'WAITING' AND run_after <= now()
                             ORDER  BY run_after
                             LIMIT  1
                             FOR UPDATE SKIP LOCKED)
                RETURNING id, type, payload, attempts
                """, (row, n) -> new Job(row.getLong(1), row.getString(2),
                        row.getString(3), row.getInt(4))).stream().findFirst();
    }

    void done(Job job) {
        jdbc.update("UPDATE job SET state = 'DONE' WHERE id = ?", job.id());
    }

    void failed(Job job, String error) {
        long pauseSeconds = 30L << Math.min(job.attempts(), 10);     // 1, 2, 4 ... minutes
        jdbc.update("""
                UPDATE job
                SET    state = CASE WHEN attempts >= 5 THEN 'FAILED' ELSE 'WAITING' END,
                       run_after = now() + make_interval(secs => ?),
                       last_error = ?
                WHERE  id = ?
                """, pauseSeconds, error, job.id());
    }
}
```

## TABLE This or that
| Aspect | Thread in the process | Job table | Message queue |
| Survives a restart | No | Yes | Yes |
| In the transaction of the data | No | Yes | No, needs an outbox |
| Amount | Small | Up to hundreds per second | Very large |
| Choose when | May be lost | Usual background work | Many receivers, large amounts |

## TEXT Level 4: Architect
Decide with the business what must happen at once. "Payment confirmed" perhaps, "receipt sent" certainly not. The fewer steps in the direct path, the fewer disturbances reach the user.

Asynchronous work needs an interface for people: what is waiting, what has failed, why, and a button for "again". Without it, developers do this work with SQL at night.

Peaks are smoothed, but the work remains. If more comes in than can be done over a longer time, the line grows. So plan the workers for the daily average and calculate how long a peak takes to be worked off.

Tell users honestly what is happening. "Your report is being created, we will send you an email" is better than a spinning wheel for two minutes.

## TEXT A design decision
After each rental, a receipt must be created, points added and statistics updated. Option one: everything in the request. Option two: one job for all. Option three: one job for each task.

The team chooses option three. If the mail server fails, the points are added nevertheless, and only the receipt is repeated. With one common job, a repetition would add the points again unless each step were protected. The jobs are written in the transaction that ends the rental. For three quick database statements without foreign services, option one would be simpler and right.

## LIST Common mistakes
- Important work only in memory. A restart deletes it. Save the job first.
- Repeating at once and for ever. A disturbance is made worse. Growing pauses and an upper limit.
- Holding the transaction open during the work. Connections and locks are blocked. Take, release, work.
- Nobody looks at failed jobs. Customers notice first. Alarm and overview.
- Two instances start the same nightly job. Everything happens twice. Lock or a unique row per day.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | When asynchronous? | Slow, not needed at once, foreign services |
| Working | What does the client get? | 202, address, state |
| Advanced | What if the worker crashes? | Job free after a time, idempotent work |
| Architect | Table or queue? | Transaction, amount, receivers, operation |

## LIST Remember
- Accepted is not done; show both.
- First save, then answer.
- Expect that it runs twice.
- Growing pauses, then a person.
- Watch the age of the oldest job.
- Take, release, work.

# Questions

## THEORY MEDIUM
Why is Spring's `@Async` not suitable for sending invoices?
ANSWER: The task is only in the memory of the process. If the instance is restarted or crashes, it is lost, and nobody notices. Errors end up in a log at best, there is no new attempt. And under load, the internal queue grows without limit or refuses, depending on the setting. For an invoice, I save a job in the same transaction as the business data, and let a worker do it with repetition and a visible state.
WHY: `@Async` is good for things that may be lost or that the caller itself waits for, such as parallel reads.

## MULTIPLE_CHOICE MEDIUM
A worker has sent an email and crashes before it marks the job as done. What happens in a sensibly built system?
OPTIONS:
(*) The job is run again, and the email may go out twice
( ) The database recognises that the email was sent and marks the job as done
( ) The job is lost, and nobody receives an email
( ) The email is recalled automatically
ANSWER: The system cannot know whether the work was done. It repeats, so "at least once" applies. If a double email does harm, the mail service gets a key per job and recognises repetitions.
WHY: The opposite, marking first and then sending, would lead to "at most once": after a crash, the email would be missing. One has to choose, and usually repeating is better.

## CODING MEDIUM
Write a Java method that calculates the pause before the next attempt: growing, with an upper limit, and with chance.
ANSWER: The pause doubles with each attempt up to a maximum. Then a random value between zero and this limit is chosen, so that many failed tasks do not all come back at the same moment.
WHY: The limit for the exponent prevents an overflow. The random source is passed in, so that a test gets fixed values. This form is known as "full jitter".
EXAMPLE:
```java
static Duration pauseBefore(int attempt, Duration first, Duration max, RandomGenerator random) {
    if (attempt < 1) {
        throw new IllegalArgumentException("attempt starts at 1");
    }
    long factor = 1L << Math.min(attempt - 1, 20);
    long limit = Math.min(max.toMillis(), first.toMillis() * factor);
    return Duration.ofMillis(random.nextLong(limit + 1));
}
```

## THEORY HARD
How do several workers take jobs from a table without blocking each other or doing a job twice? Explain `FOR UPDATE SKIP LOCKED`.
ANSWER: `FOR UPDATE` locks the row found. A second worker with the same query would wait for exactly this row. With `SKIP LOCKED`, it skips locked rows and takes the next free one. In the same statement, the job is marked as taken, for example by moving its time five minutes ahead. Then the transaction ends, and the work begins without a lock. If the worker is finished, it sets DONE. If it dies, the job becomes due again after the five minutes.
WHY: Holding the lock during the work would be simpler, but a transaction would be open for minutes. That blocks a connection and prevents cleaning up in PostgreSQL.

## SCENARIO MEDIUM
On Monday morning, 40,000 jobs are waiting; usually it is 200. The workers are running. How do you proceed?
ANSWER: First I look at the age of the oldest and at the types: is it one kind or all? Then the errors: are the same jobs failing again and again and blocking the places? Or are they simply slow, because a foreign service hangs? Or did a campaign create 40,000 at once, and everything is in order? If one kind is blocked, I pause it so that the others go through. If it is just the amount, I add workers, as long as the database and the foreign services can stand it, and calculate the end: 40,000 at 20 per second are just over half an hour. I inform those who are waiting for results.
WHY: More workers are only the right answer for one of these causes. If a foreign service is overloaded, they make it worse.

## SCENARIO HARD
Customers should be able to upload videos of damaged bikes, up to 500 MB, which are then checked and converted. Design the flow.
ANSWER: The upload does not go through my service, but directly into the object store: the app asks for a signed address that is valid for a few minutes, for this file and size only. After the upload, the app reports it, or the store sends an event; then I create a job. The state goes from UPLOADED over CHECKING and CONVERTING to READY or REJECTED, and the app shows it. A separate worker checks the type by the content, scans for malware, converts with limits on time and memory in an isolated environment, and writes to a new place with the job number in the name, so that repetition does no harm. Uploads that were never reported are deleted after a day. The number of parallel conversions is limited, because they are expensive. At the end, the app gets a push message.
WHY: Each step can fail and be repeated on its own. If the service passed the file through itself, 100 uploads would occupy all its connections and memory.
