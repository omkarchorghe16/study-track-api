# Topic: Performance and Scalability

# Lesson

## TEXT Big picture
Performance says how quickly a system answers and how much it needs to do so. Scalability says whether this stays true when more users come and you add resources. The two are often confused: a system can be fast for ten users and collapse with a thousand. Teams used to solve both with a bigger computer. That works up to a point, and then the structure decides. This topic shows how to find the real limits, how to avoid work with caches, and how to spread work over many computers.

## TEXT Level 1: Basics
Think of a supermarket. Performance is how long one customer stands at the checkout. Scalability is whether the queues stay short on Saturday when you open more checkouts. If all checkouts share a single card reader, new checkouts help nobody. That card reader is the bottleneck.

Our example is a weather service. Millions of people open the app in the morning, and the forecast changes only once an hour.

## TABLE Key terms
| Term | Meaning | In the weather service |
| Latency | Time until the answer to one request | 80 ms for a forecast |
| Throughput | Requests handled per second | 5,000 per second |
| Bottleneck | The part that limits everything | The database |
| Utilisation | How busy a part is | CPU at 70% |
| Cache | A quick copy of a result | The forecast for Berlin |
| Horizontal scaling | More computers | From 3 to 12 servers |

## STEPS Level 2: Working knowledge
The order of work for every performance problem:
1. Write down the goal: what must be how fast under which load?
2. Measure where the time goes. Do not guess.
3. Avoid work: remove needless queries, compress, cache.
4. Do the rest more efficiently: indexes, batches, parallel calls.
5. Move work that nobody waits for into the background.
6. Only then add computers.
7. Measure again, and write down what it brought.

## DIAGRAM The path of a forecast
Weather app -> Content network : morning rush
Content network -> Load balancer : only new cities
Load balancer -> Forecast servers : spreads
Forecast servers -> Cache : asks first
Forecast servers -> Forecast database : if missing
Hourly job -> Forecast database : new forecast

## TEXT Level 3: Advanced
Queues explain most surprises. A server that is 50 percent busy answers quickly. At 90 percent, a request often has to wait for several others, and the time grows steeply. So a system does not become slower evenly; it is fine for a long time and then collapses. Leave a reserve.

Little's law connects three figures: the number of requests in the system equals the arrival rate times the average time each one stays. With 200 requests per second at 0.5 seconds each, 100 are in the system at once. If your server has only 50 threads, a queue must build up.

Amdahl's law limits parallel work. If 5 percent of a task can only be done one after another, no number of computers makes it more than 20 times faster.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do we avoid doing the same work again? | Caching |
| How do we spread work over many computers? | Scaling and load balancing |
| How much can it take, and how do we prove it? | Load testing and capacity |

## TEXT Level 4: Architect
Speed has a price, and at some point nobody notices the gain. Going from 3 seconds to 1 second changes how people use the app. Going from 80 to 60 milliseconds may cost months and change nothing. Set the goal by the benefit.

The cheapest scaling is usually found in the business: must the forecast be exact to the minute, or are ten minutes enough? One such answer can save more than twenty servers.

## TEXT A design decision
In the morning, the database is overloaded. Option one: a larger database. Option two: read copies. Option three: cache each forecast in the content network for ten minutes.

The team chooses option three. The forecast changes hourly, and the same few thousand cities are asked for again and again. Afterwards nearly all requests end before they reach the servers. Storm warnings must not be ten minutes old, so they get an address of their own, with a much shorter time. If each user saw different data, the content network would hardly help, and read copies would be the way.

## LIST Common mistakes
- Optimising by feeling. Weeks go into code that takes 2 percent of the time. Measure first.
- Looking only at averages. Some users wait for seconds. Use percentiles.
- Adding servers when the database is the bottleneck. It gets even more connections. Find the limit first.
- Testing with little data. The query is fast with 1,000 rows and slow with 100 million. Use realistic amounts.

## LIST Remember
- Performance is about one request, scalability about growth.
- Measure, then change, then measure.
- Avoid work before you spread it.
- One bottleneck decides everything.
- Above about 80 percent load, waiting grows steeply.
- Often a looser business rule is the best optimisation.

# Subtopic: Caching

# Lesson

## TEXT Big picture
A cache keeps the result of expensive work so that it need not be done again. It exists because reading is often far more frequent than changing, and because fast memory is small and expensive while large storage is slow. Without caches, every view of a page would repeat the same queries. The price is that a copy can be out of date. The art of caching is not storing things but deciding how old a copy may be and how it is renewed.

## TEXT Level 1: Basics
You keep milk in the fridge and do not walk to the shop for every coffee. That is much faster, but the milk can go off. So it has a date. And the fridge is small, so you put in only what you use often.

A cache is this fridge. The date is the time to live, and throwing out what is rarely used is called eviction.

Our example is a weather service whose forecast changes once an hour.

## TABLE Key terms
| Term | Meaning | Small example |
| Hit and miss | Found in the cache, or not | Berlin found, Bern not |
| Hit rate | Share of hits | 95 of 100 requests |
| Time to live (TTL) | How long a copy is valid | 10 minutes |
| Eviction | Removing entries when space is short | The one unused longest |
| Invalidation | Removing a copy because the original changed | New forecast for Berlin |
| Cache-aside | The program fills the cache itself | Look, load, store |
| Stampede | Many misses for the same entry at once | Berlin expires at 7:00 |

## CODE First example
The cache-aside pattern in its simplest form. The program looks into the cache first. If nothing is there, it asks the database and stores the result with a time to live. The time is the important part: without it, a wrong value would stay for ever.
```java
Forecast forecastFor(String city) {
    Forecast cached = cache.get(city);
    if (cached != null) {
        return cached;                          // hit
    }
    Forecast fresh = database.loadForecast(city); // miss
    cache.put(city, fresh, Duration.ofMinutes(10));
    return fresh;
}
```

## STEPS Level 2: Working knowledge
How to introduce a cache:
1. Measure which reads are frequent and expensive.
2. Ask the business how old the data may be. This gives the time to live.
3. Choose the place. The closer to the user, the faster: browser, content network, memory of the server, shared cache.
4. Define the key so that it contains everything that changes the result: city, language, unit.
5. Decide what happens at a change: wait for the expiry, or remove the entry.
6. Limit the size.
7. Watch the hit rate, and test how the system runs with an empty cache.

A small calculation shows the effect. A hit takes 1 ms, a miss 50 ms. With a hit rate of 90 percent, the average is 5.9 ms. With 99 percent it is about 1.5 ms. The last percents bring a lot, because the database gets only a tenth of the requests.

## DIAGRAM Layers of caches
Phone -> Browser cache : own copy
Browser cache -> Content network : if expired
Content network -> Forecast server : if missing
Forecast server -> Server memory : first look
Server memory -> Shared cache : second look
Shared cache -> Forecast database : last step

## TEXT Level 3: Advanced
The stampede is the classic failure. The entry for a large city expires, and a thousand requests ask the database for the same thing in the same second. There are three remedies. Only one request loads, and the others wait for it. Or the old value is served while one request renews it in the background. Or the expiry times get a random part, so that not everything ends at once.

A race can leave an old value behind. Request A reads the old value from the database. Request B changes the database and removes the cache entry. Then A writes its old value into the cache. A time to live limits the damage. Where that is not enough, store a version with the value and never replace a newer one.

After a change, remove the entry instead of overwriting it. Two parallel changes could otherwise write into the cache in the wrong order. And remove it after the database transaction has been committed; earlier, another request could load the old value again.

Missing things need a cache as well. If somebody asks for cities that do not exist, every request reaches the database. Store "not found" for a short time.

A cache can also be a leak. If the key does not contain the user, one user sees the data of another. Personal pages belong in a shared cache only with great care.

## CODE Production example
The forecast with the library Caffeine, as an experienced engineer writes it. It is better than the first example in four ways: the size is limited, only one request per city loads, users get the old value while it is being renewed, and unknown cities are remembered too. The figures of the cache can be shown on a dashboard.
```java
class ForecastCache {
    private final LoadingCache<String, Optional<Forecast>> cache;

    ForecastCache(ForecastRepository repository) {
        this.cache = Caffeine.newBuilder()
                .maximumSize(50_000)
                .refreshAfterWrite(Duration.ofMinutes(5))  // renew in the background
                .expireAfterWrite(Duration.ofMinutes(20))  // never older than this
                .recordStats()
                .build(repository::findByCity);            // one load per key
    }

    Optional<Forecast> forecastFor(String city) {
        return cache.get(city.strip().toLowerCase(Locale.ROOT));
    }

    double hitRate() {
        return cache.stats().hitRate();
    }
}
```

## TABLE This or that
| Aspect | Memory of the server | Shared cache | Content network | Read copy of the database |
| Speed | Nanoseconds to microseconds | About a millisecond | Near the user | Like the database |
| Same for all servers | No | Yes | Yes, per location | Yes |
| After a restart | Empty | Still full | Still full | Full |
| Suits | Small, frequent data | Sessions, results | Pictures, public answers | Any query |
| Choose when | A little difference is harmless | Many servers share data | Many users, same content | Queries vary widely |

## TEXT Level 4: Architect
A cache easily becomes a crutch without which the system cannot stand. If the database can bear only 10 percent of the load, an empty cache is an outage. Decide whether the cache only makes things faster or is necessary for life. In the second case it needs copies, a slow start with limited load, and a tested procedure for warming up.

Each additional layer makes errors harder to find. "Why does this customer still see the old price?" then has five possible answers. Use few layers, give each a clear time to live, and make visible where an answer came from, for example in a header.

Before you cache, ask why the work is expensive. A missing index hidden by a cache comes back with every miss. And ask how correct it must be. Prices on a list may be a few minutes old, the price in the cart may not.

The best cache is the one you do not have to operate. HTTP brings rules for caching along. A few correct headers let browsers and content networks do the work without a line of code of your own.

## DIAGRAM Renewing without a stampede
Users -> Content network : ask for Berlin
Content network -> Users : old copy at once
Content network -> Forecast API : one renewal
Forecast API -> Memory cache : looks
Memory cache -> Forecast database : one load per city
Hourly job -> Forecast database : writes forecast
Hourly job -> Content network : clears storm warnings

## TEXT A design decision
Storm warnings must reach users within one minute, but forecasts may be an hour old. Option one: one minute for everything. Option two: a long time for everything, and clear the caches with every warning. Option three: separate addresses, forecasts for 30 minutes and warnings for 30 seconds.

The team chooses option three. One minute for everything would multiply the load without a benefit for forecasts. Clearing all caches in a storm would lead to a rush at the very moment when most people look. With two addresses, each has the time it needs. If the content network could clear single entries reliably within seconds, one address with targeted clearing would be possible as well.

## LIST Common mistakes
- No time to live. An error stays until the next restart. Always set one, even a long one.
- A key that misses something. Users see the wrong language or foreign data. Include everything that changes the result.
- Caching without measuring. The hit rate is 10 percent, and the system is only more complicated. Watch it, and remove useless caches.
- All entries expire at the same time. The database jumps every full hour. Add a random part.
- Changing an object that came from the cache. All others see the change. Store unchangeable objects.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a TTL? | Maximum age, chosen by the business, trade-off |
| Working | Describe cache-aside | Look, load, store, remove after a change |
| Advanced | What is a stampede? | Same expiry, one loader, serve stale, random part |
| Architect | Where do you cache in this system? | Allowed age, layers, empty cache, safety of personal data |

## LIST Remember
- First ask how old the data may be.
- Every entry needs a time to live and the cache a size limit.
- The key contains everything that changes the result.
- After a change, remove the entry instead of overwriting it.
- Protect against many misses at the same time.
- Test the system with an empty cache.
- Use HTTP headers before you build something yourself.

# Questions

## THEORY EASY
What is the hit rate of a cache, and why is the step from 90 to 99 percent larger than it sounds?
ANSWER: It is the share of requests answered from the cache. What reaches the database is the rest: 10 percent at 90, and only 1 percent at 99. The step therefore lowers the load of the database to a tenth, although the hit rate rises by only nine points.
WHY: A high hit rate also means great dependence. If the cache is lost, the database suddenly gets a hundred times its normal load.

## THEORY MEDIUM
Compare cache-aside, read-through and write-through.
ANSWER: Cache-aside: the program looks into the cache, loads from the database on a miss, and stores the result itself. Read-through: the program asks only the cache, and the cache loads what is missing. Write-through: each change goes through the cache, which writes it to the database at once, so the cache stays current but writes take longer. Cache-aside is the most common, because it is simple and the program goes on working without the cache.
WHY: A fourth variant, write-behind, writes to the database later. It is fast but can lose confirmed changes when the cache fails.

## THEORY MEDIUM
After a change, should you overwrite the cache entry or delete it? Explain.
ANSWER: Usually delete it, after the database transaction has been committed. The next reader then loads the current value. If two changes run in parallel and both overwrite the cache, the older one may write last, and the cache keeps a wrong value. Deleting avoids this and saves work for entries that nobody reads.
WHY: A small gap remains even with deleting: a reader that loaded the old value earlier can store it after the deletion. A time to live limits this error, so both belong together.

## MULTIPLE_CHOICE MEDIUM
A response contains data that is personal to the logged-in user. Which header prevents a shared cache, such as a content network, from storing it, but allows the user's browser to do so?
OPTIONS:
(*) Cache-Control: private, max-age=600
( ) Cache-Control: public, max-age=600
( ) Cache-Control: s-maxage=600
( ) Cache-Control: no-store
ANSWER: `private` allows storing only in the cache of this one user, the browser, here for ten minutes.
WHY: `public` and `s-maxage` address shared caches, and the next user could then see foreign data. `no-store` forbids all caches, the browser's included; it suits very sensitive data. The often misunderstood `no-cache` allows storing, but demands a check with the server before each use.

## SCENARIO MEDIUM
Every full hour, the load on the database jumps for about a minute, and pages become slow. A cache with a time to live of one hour is in use. What is happening, and what do you change?
ANSWER: The entries were created at about the same time, for example by a job or after a restart, and so they expire together. Many requests then load at once, some of them the same entry. I add a random part to the time to live, for example 50 to 70 minutes, allow only one loading per key, and serve the old value while it is being renewed. If a job creates the data, it can fill the cache directly.
WHY: A longer time to live only makes the jumps rarer. The common moment is the cause.

## SCENARIO HARD
The shared cache fails. Within a minute the database is overloaded, and the whole site is down, although the program can run without the cache. How do you prevent a repetition?
ANSWER: The program can do without the cache, but the database cannot. I limit the number of parallel queries to the database, so that it stays alive and the surplus is refused quickly. A small cache in the memory of each server catches the most frequent entries. The shared cache gets a copy with automatic takeover. When it comes back empty, the traffic is let in slowly. In a load test I regularly switch the cache off. If the business cannot accept the reduced operation, the database must be enlarged or relieved by read copies.
WHY: A cache that began as an improvement has become a condition for operation. This should be a known decision and not a discovery during the outage.

## THEORY HARD
How do ETag and `If-None-Match` work, and what do they save?
ANSWER: The server sends a fingerprint of the content with the response, the ETag. When the browser needs the page again after it has expired, it sends this value in `If-None-Match`. If nothing has changed, the server answers 304 without content, and the browser uses its copy. This saves the transfer. It does not save the round trip, and the computing only if the server can find the fingerprint without creating the whole page, for example from a version number.
WHY: Many frameworks build the complete page first and then calculate the hash. That saves bandwidth but no load on the database.

## CODE_OUTPUT MEDIUM
A `LinkedHashMap` is used as a small cache that removes the entry unused for the longest time. What does this Java program print?

```java
Map<String, Integer> cache = new LinkedHashMap<>(16, 0.75f, true) {
    @Override
    protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) {
        return size() > 2;
    }
};
cache.put("Berlin", 1);
cache.put("Bern", 2);
cache.get("Berlin");
cache.put("Paris", 3);
System.out.println(cache.keySet());
```
ANSWER: It prints `[Berlin, Paris]`. The third argument `true` orders the entries by last use. Reading Berlin makes Bern the oldest, and Bern is removed when Paris is added.
WHY: Without `true`, the order would be that of insertion, Berlin would be removed, and the result would be `[Bern, Paris]`. The class is not safe for several threads; a cache library should be used in a server.

# Subtopic: Scaling and load balancing

# Lesson

## TEXT Big picture
Scaling means giving a system more resources so that it can handle more load. You can take a larger computer, or more computers. With several, something has to divide the requests: the load balancer. In the early days of the web, a growing site bought ever larger servers until there was no larger one. Then companies learned to join many ordinary computers. This also brought safety, since one may fail. But it works only if the program is built for it.

## TEXT Level 1: Basics
An ice cream shop has long queues. The owner can train the seller to be faster; that is vertical scaling, and it has a limit. Or the owner opens more counters; that is horizontal scaling. Somebody at the entrance sends each guest to a free counter: the load balancer.

It works only if every counter can serve every guest. If only counter 2 knows what you ordered yesterday, you must always go there.

Our example is a weather service with a morning rush.

## TABLE Key terms
| Term | Meaning | Small example |
| Vertical scaling | A larger computer | From 4 to 32 cores |
| Horizontal scaling | More computers | From 3 to 12 servers |
| Stateless | The server remembers nothing between requests | Session in a shared store |
| Sticky session | A user always goes to the same server | By a cookie |
| Health check | Regular test whether a server can work | /health every 5 seconds |
| Autoscaling | Number of servers follows the load | More at 7 in the morning |
| Shard | One part of the divided data | Users A to M |

## CODE First example
A load balancer with nginx. The three servers get the requests, and the one with the fewest open connections gets the next. If a server fails three times, it is left out for 30 seconds.
```nginx
upstream forecast_servers {
    least_conn;
    server 10.0.1.11:8080 max_fails=3 fail_timeout=30s;
    server 10.0.1.12:8080 max_fails=3 fail_timeout=30s;
    server 10.0.1.13:8080 max_fails=3 fail_timeout=30s;
}

server {
    listen 80;
    location / {
        proxy_pass http://forecast_servers;
    }
}
```

## STEPS Level 2: Working knowledge
The usual path of a growing system:
1. Everything on one server. Fine for the beginning.
2. Database on a server of its own.
3. Move the state out of the program: sessions into a shared store, files into object storage.
4. Several equal servers behind a load balancer.
5. Cache in front of the database.
6. Read copies of the database.
7. Slow work into queues with workers of their own.
8. Divide the data only when one database can no longer write it all.

The load balancer distributes in turn, by the fewest open connections, or by a hash of a key. In turn is fine when all requests are alike. The fewest connections are better when some take much longer.

## DIAGRAM Scaling out the weather service
Weather app -> Load balancer : requests
Load balancer -> Forecast server 1 : fewest connections
Load balancer -> Forecast server 2 : fewest connections
Forecast server 1 -> Shared store : sessions
Forecast server 2 -> Shared store : sessions
Forecast server 1 -> Read copy : reads
Forecast server 2 -> Read copy : reads
Main database -> Read copy : copies

## TEXT Level 3: Advanced
Load balancers work at two levels. At layer 4, they see only addresses and ports and pass connections on; this is fast. At layer 7, they understand HTTP and can choose by path, end TLS and repeat failed requests. Layer 4 has a trap: with long-lived connections, such as gRPC over HTTP/2, all requests of one client stay on the same server. Such traffic needs balancing per request.

More servers bring less and less. Part of the work must be done one after another, and servers must coordinate with each other. The Universal Scalability Law describes that beyond a certain number, more servers can even make the system slower. You see it in databases with too many connections: 50 can achieve more than 500.

Autoscaling reacts late. It must notice the load, start servers, and wait until they are warm. That takes one to several minutes. For the rush at 7:00, a schedule is better, and for sudden waves a permanent reserve. Remove servers more slowly than you add them, or the number swings up and down.

Dividing data needs a good key. If you divide by country, the largest country gets a hot shard. If you use the remainder of a hash and add a shard, nearly all data must move. Consistent hashing moves only about one part in n.

## CODE Production example
Consistent hashing as an experienced engineer writes it, here for choosing a cache server. It is better than the remainder of a hash: if a fifth server joins four, only about a fifth of the keys changes its place, and the rest stays warm. The virtual points spread the load evenly.
```java
final class ConsistentHashRing {
    private static final int POINTS_PER_SERVER = 200;
    private final NavigableMap<Long, String> ring = new TreeMap<>();

    ConsistentHashRing(Collection<String> servers) {
        for (String server : servers) {
            for (int point = 0; point < POINTS_PER_SERVER; point++) {
                ring.put(hash(server + "#" + point), server);
            }
        }
        if (ring.isEmpty()) {
            throw new IllegalArgumentException("At least one server is needed");
        }
    }

    /** The first point at or after the key's hash; behind the last one it starts again. */
    String serverFor(String key) {
        Map.Entry<Long, String> next = ring.ceilingEntry(hash(key));
        return (next != null ? next : ring.firstEntry()).getValue();
    }

    private static long hash(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8));
            return ByteBuffer.wrap(digest).getLong();
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
```

## TABLE This or that
| Aspect | Larger server | More equal servers | Read copies | Sharding |
| Helps with | Everything, a little | Computing | Reading | Writing and size |
| Change to the program | None | Must be stateless | Old data possible | Large |
| Limit | The largest computer | The database behind it | Delay of the copies | Queries across shards |
| Protection against failure | None | Yes | Partly | A shard needs copies too |
| Choose when | You need time | Requests are independent | Reads dominate | Nothing else is enough |

## TEXT Level 4: Architect
A larger server has a bad name without reason. Computers with hundreds of gigabytes of memory exist, and one such database serves very many companies for years. It costs no change to the program and no additional errors. Scale up while it is simple, and use the time you gain.

Ask what really grows: users, data, or work per user? Each demands something else. More users need more servers, more data needs partitions or an archive, more work per user needs better algorithms.

For very large systems, cells are useful. A cell is a complete copy of the system for a part of the customers, for example 50,000. Growth means another cell. An error hits only one cell, and tests can use a cell in its real size. The price is a router in front, and difficult work across cells, such as company-wide reports.

A load balancer is itself a single point of failure if there is only one. Managed ones are distributed. For your own, you need at least two and a common address.

Think about costs downwards, too. Whoever scales only up pays at night for the morning rush.

## DIAGRAM Cells for a large service
Weather app -> Cell router : who are you?
Cell router -> Cell A : users 1 to 50,000
Cell router -> Cell B : next 50,000
Cell A -> Database A : own data
Cell B -> Database B : own data
Database A -> Company reports : copies nightly
Database B -> Company reports : copies nightly
Release pipeline -> Cell A : new version first
Release pipeline -> Cell B : later

## TEXT A design decision
The service stores favourite cities for 80 million users. The database is 70 percent busy, mostly with reading, and grows by 5 percent a month. Option one: divide into shards now. Option two: a server twice as large. Option three: read copies and a cache for the favourites.

The team chooses option three, with option two as a reserve. Reading causes the load, so copies help directly. Users who change their favourites read from the main database for a moment. Sharding would take months and make each query more difficult. If writing were 70 percent of the load, copies would bring nothing, because every copy must carry out all writes, and dividing would be right.

## LIST Common mistakes
- Sessions in the memory of the server. After a release, all users are logged out. Move them to a shared store.
- Counting on autoscaling for sudden peaks. New servers come too late. Keep a reserve or use a schedule.
- More servers against a slow database. It gets even slower. Find the bottleneck first.
- Shards by a bad key. One is full while the others idle. Check the distribution with real data.
- No limit for connections. With 100 servers of 20 connections each, the database has 2,000. Calculate it, and use a pool in between.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Vertical or horizontal? | Larger against more, limits, failure, state |
| Working | Make a web application scalable | State outside, load balancer, health checks, cache |
| Advanced | Why does it not get faster with more servers? | Shared bottleneck, coordination, connections |
| Architect | Plan for ten times the users | What grows, order of steps, cells, cost |

## LIST Remember
- Find the bottleneck before you add something.
- Servers without state can be added and removed freely.
- A larger server is often the cheapest first step.
- Read copies help with reading only.
- Autoscaling is too slow for sudden waves.
- Choose a shard key with real data in view.
- Every shared part limits the growth.

# Questions

## THEORY EASY
What does "stateless" mean for a web server, and why does it matter for scaling?
ANSWER: The server keeps nothing between two requests that a later one needs. Sessions, files and half-finished work are in a shared store. So any server can answer any request, servers can be added or removed at any time, and a failed one loses nothing.
WHY: Stateless does not mean that there is no state; it only lies elsewhere. The database or the session store must then be able to scale and survive failures itself.

## THEORY MEDIUM
What are sticky sessions, and which disadvantages do they have?
ANSWER: The load balancer sends a user to the same server again and again, usually by a cookie, because the session is in its memory. The disadvantages: the load becomes uneven, since users cannot be moved; a failed server loses its sessions; and with every release users are logged out or must be waited for. They are acceptable as a transition or as an optimisation for a cache, not as a condition for correctness.
WHY: For WebSocket connections, the binding to one server is natural for as long as the connection lasts. Even then, the client must be able to connect to another server.

## MULTIPLE_CHOICE MEDIUM
Eight servers behind a load balancer are 30 percent busy, but response times rise with more users. The database is at 98 percent CPU. What helps most quickly without making things worse?
OPTIONS:
( ) Eight more servers
( ) More connections per server
( ) A load balancer with another algorithm
(*) Finding and improving the most expensive queries
ANSWER: The database is the bottleneck. Every query that becomes cheaper gives capacity back at once; often a few queries cause most of the load.
WHY: More servers or more connections only bring more parallel work to an overloaded database. The distribution among the servers is not the problem, because they are hardly busy.

## THEORY HARD
Why does gRPC traffic behind a layer 4 load balancer often end up unevenly distributed, and how do you solve it?
ANSWER: gRPC uses HTTP/2, which sends many requests over one long-lived connection. A layer 4 balancer distributes connections and not requests, so all requests of one client stay on one server. New servers get nothing until new connections are opened. Solutions are a layer 7 balancer that understands HTTP/2, balancing in the client with a list of servers, or a service mesh. As a simple help, the server can limit the life of the connections.
WHY: The problem often goes unnoticed in tests, because many short connections are used there. In production, a few services call each other over few connections.

## SCENARIO MEDIUM
A news site has a sudden wave of visitors several times a year, within a minute and up to 30 times the normal load. Autoscaling is active, but the site still fails every time. What do you propose?
ANSWER: Autoscaling needs minutes, and the wave comes in seconds. Most visitors read the same few articles, so I let the content network deliver them, with a short time to live and with the old version while it is renewed. Then hardly anything reaches the servers. Parts such as comments are loaded separately and may be missing for a while. For the rest, a constant reserve and a limit protect the servers from overload. I test this with a load test that rises within a minute.
WHY: Paying for 30 times the capacity all year would be the expensive answer to a problem that is mostly repeated work.

## SCENARIO HARD
Your data is divided into 16 shards by customer. One customer has grown so much that its shard is overloaded while the others are 20 percent busy. What do you do?
ANSWER: At once, I can move the other customers of this shard to other shards, or put the large one on a stronger server. For that, the assignment must be in a table and not in a formula; if it is not, I introduce that first. If the customer is too large even for a server of its own, its data must be divided further, for example by customer and month or customer and location, along the way this customer's queries work. For the future, I watch the size per customer and have a plan from which size on a customer gets its own shard.
WHY: More shards with the same key do not help, because all data of this customer stays together. A new general key would make life harder for all other customers.

## THEORY HARD
What is Little's law, and how do you use it to size a connection pool?
ANSWER: It says: number in the system = arrival rate × average time in the system. If 400 queries per second arrive and each holds a connection for 20 ms, then 400 × 0.02 = 8 connections are busy on average. With a reserve for peaks, a pool of about 15 to 20 is sensible in total, divided among all servers.
WHY: Many pools are far too large. A database with a few dozen busy connections often achieves more than with hundreds, because they compete for CPU, disk and locks. The law holds for averages in a steady state; peaks need the reserve.

## CODE_OUTPUT MEDIUM
Keys are distributed with `key % servers`. The number of servers changes from 4 to 5. How many of the keys 0 to 19 stay on the same server? What does the program print?

```java
long same = java.util.stream.IntStream.range(0, 20)
        .filter(key -> key % 4 == key % 5)
        .count();
System.out.println(same);
```
ANSWER: It prints `4`. Only the keys 0, 1, 2 and 3 have the same remainder with 4 and with 5. The other 16 of 20, that is 80 percent, move to another server.
WHY: For a cache this means that most entries are lost at once, and the database gets the load. With consistent hashing, only about a fifth of the keys would move when going from 4 to 5 servers.

# Subtopic: Load testing and capacity

# Lesson

## TEXT Big picture
A load test shows how a system behaves under many requests before real users find out. Capacity planning uses the result to decide how much hardware is needed, when, and at what cost. Without them, a company learns its limit on the most important day of the year. A good test does not only answer "does it hold?" but also "where is the limit, what breaks first, and how does it behave beyond it?".

## TEXT Level 1: Basics
Before a bridge opens, heavy trucks are driven onto it, and engineers measure how it bends. They do not wait for the first traffic jam. They also know how much more it could carry than is allowed, because a reserve is part of the plan.

A load test is these trucks. It creates artificial users and measures response times, errors and the load of the parts.

Our example is a weather service that expects a stormy autumn.

## TABLE Key terms
| Term | Meaning | Small example |
| Load test | The expected load | 5,000 requests per second |
| Stress test | Beyond the limit, until it breaks | Up to 12,000 |
| Spike test | A sudden jump | From 500 to 8,000 in 10 seconds |
| Soak test | Normal load for many hours | 12 hours, finds memory leaks |
| Saturation | A resource has no reserve left | All connections in use |
| Headroom | Reserve between peak and limit | Peak 6,000, limit 9,000 |
| Think time | Pause between the actions of a user | 5 seconds of reading |

## CODE First example
The capacity in a rough calculation, before any test. Such an estimate takes five minutes and shows the size of the task. The factor for the peak matters most, because the load is never spread evenly over the day.
```text
Users per day:                 10,000,000
Requests per user and day:             12
Requests per day:             120,000,000
Average per second:    120,000,000 / 86,400  = about 1,400
Peak, 4 times the average:                     about 5,600

One server handles in the test:                       800
Servers for the peak:          5,600 / 800    = 7
With one zone of three lost:   7 / (2/3)      = 11, better 12
```

## STEPS Level 2: Working knowledge
How to carry out a useful test:
1. Write the question down: "Does the forecast stay below 300 ms (p95) at 6,000 requests per second?"
2. Take the mixture of requests from real logs: which pages, which cities, how often.
3. Use an environment with the same sizes as production and with realistic data.
4. Increase the load in steps, and stay long enough on each step.
5. Measure on both sides: response times and errors outside, CPU, memory, connections and queues inside.
6. Find the first part that reaches its limit.
7. Change one thing, and repeat.
8. Write down limit, bottleneck and date.

## DIAGRAM The loop of a load test
Question and goal -> Load generator : sets the mixture
Load generator -> Test system : rising load
Test system -> Measurements : times, errors, resources
Measurements -> Bottleneck : first limit
Bottleneck -> One change : fix
One change -> Test system : repeat
Bottleneck -> Capacity plan : known limit

## TEXT Level 3: Advanced
The choice of the load model decides whether the result is true. In a closed model, a fixed number of users each wait for the answer before they send the next request. If the system becomes slow, they automatically send less, and the test looks harmless. In an open model, requests arrive at a fixed rate, whatever happens. This is how the internet behaves: new visitors know nothing about your problems. For public services, use the open model.

The same error hides in the measuring. If a tool stops sending while it waits for a slow answer, the requests that would have come in the meantime are missing from the statistics. This is called coordinated omission. The percentiles then look far too good.

At the limit you see a typical curve. The throughput rises with the load, then it becomes flat, while the response time shoots up. In badly protected systems, the throughput even falls afterwards, because the system works on requests that nobody is waiting for any more. A good system stays at its maximum and refuses the rest.

The system under test is often not what limits the result. Check the load generator first: its own CPU, its connections, its network. And remember caches: a test with ten cities measures the cache, not the system.

## CODE Production example
A k6 test as an experienced engineer writes it. It is better than a simple loop, because requests arrive at a fixed rate, the load rises beyond the goal to show the limit, the cities follow the real distribution, and the test ends by itself when users would already see errors.
```javascript
import http from 'k6/http';
import { check } from 'k6';
import { SharedArray } from 'k6/data';

// From the logs: [{ "city": "berlin" }, ...], frequent cities appear more often
const requests = new SharedArray('requests', () => JSON.parse(open('./sample.json')));

export const options = {
  scenarios: {
    morning: {
      executor: 'ramping-arrival-rate', // open model
      startRate: 500,
      timeUnit: '1s',
      preAllocatedVUs: 2000,
      maxVUs: 6000,
      stages: [
        { target: 6000, duration: '10m' }, // up to the goal
        { target: 6000, duration: '15m' }, // hold it
        { target: 9000, duration: '10m' }, // look for the limit
      ],
    },
  },
  thresholds: {
    http_req_duration: ['p(95)<300', 'p(99)<800'],
    http_req_failed: [{ threshold: 'rate<0.05', abortOnFail: true, delayAbortEval: '1m' }],
    dropped_iterations: ['count<100'], // the generator must keep up
  },
};

export default function () {
  const { city } = requests[Math.floor(Math.random() * requests.length)];
  const response = http.get(`${__ENV.BASE_URL}/forecast/${city}`, {
    tags: { name: '/forecast/:city' }, // one series, not one per city
  });
  check(response, { 'has a forecast': (r) => r.status === 200 && r.json('days').length > 0 });
}
```

## TABLE This or that
| Aspect | Load test | Profiling | Watching production | Estimate |
| Answers | Where is the limit? | Which code is slow? | How is it really? | How large is the task? |
| Effort | Days | Hours | Permanent | Minutes |
| Weakness | Never quite real | One program only | Shows only today's load | Rough |
| Choose when | Before large events and changes | A server is busy with itself | Always | At the beginning of a design |

## TEXT Level 4: Architect
Capacity is a bet on the future. Work with scenarios and not with one number: normal growth, a successful campaign, a storm over the whole country. For each, decide whether you want to be ready, accept a reduced service, or refuse politely. Being ready for everything is not affordable.

Capacity must include failure. If three zones share the load, and one fails, the other two must carry everything. So in normal operation each may be only about 65 percent busy. Many companies have enough servers for the load, but not for the load without one zone.

Do not forget what is not a server. Limits of the cloud account, of payment providers, licences and even the hotline are part of the capacity. In a real storm, it is often the external map service with its limit that fails.

Tests in production are the most honest ones. Large companies send artificial load or move more traffic to fewer servers. This needs good protection, a stop button and people watching. Start in the quiet hours, and only when the simple tests no longer find anything.

Make small tests part of the pipeline. A short comparison with the last version finds a slow change on the same day. The large test before each season finds what the small one cannot.

## DIAGRAM Capacity for a stormy day
Business forecast -> Capacity plan : scenarios
Load test results -> Capacity plan : limit per server
Capacity plan -> Server numbers : with one zone lost
Capacity plan -> Provider limits : raise in time
Capacity plan -> Emergency switches : maps off first
Server numbers -> Weather service : schedule
Provider limits -> Weather service : allow growth
Weather service -> Load test results : measured again

## TEXT A design decision
For the autumn, the service expects up to three times its present peak, but perhaps only on two days. Option one: run three times the servers all season. Option two: autoscaling only. Option three: a moderate reserve, automatic scaling, and a prepared emergency mode without maps and animations.

The team chooses option three. The load test has shown that maps need 60 percent of the computing, and that new servers are ready after four minutes. The reserve covers these four minutes. If it still becomes too much, the maps are switched off, and the warnings stay fast. Option one would cost a lot for two days. For an alarm service with a legal duty, however, permanent full capacity would be justified.

## LIST Common mistakes
- Testing with one address and one user. Everything comes from the cache. Take the mixture from real logs.
- A small test environment and a calculation "times ten". Bottlenecks do not grow evenly. Test in real size, at least once.
- Reporting only the average. The bad cases are hidden. Report p95, p99 and errors.
- Stopping when the goal is reached. Nobody knows the reserve. Go on until something breaks.
- Forgetting external partners. Your test overloads their system, or their limit distorts yours. Agree on it, or use a stand-in with realistic times.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Load test or stress test? | Expected load against search for the limit |
| Working | How do you estimate the servers needed? | Daily requests, peak factor, limit per server, reserve |
| Advanced | Open or closed model? | Waiting users hide overload, fixed rate, percentiles |
| Architect | Prepare a system for a large event | Scenarios, test, failure of a zone, limits, emergency mode |

## LIST Remember
- Begin with a question and a number.
- Estimate first, then test.
- Use a real mixture and real amounts of data.
- Public traffic needs a fixed arrival rate.
- Look for the first bottleneck and change one thing.
- Plan for the peak with one zone missing.
- Decide in advance what is switched off first.

# Questions

## THEORY EASY
What is the difference between a load test, a stress test and a soak test?
ANSWER: A load test checks the expected load: are the goals reached? A stress test goes beyond it, to find the limit and to see how the system behaves there and whether it recovers. A soak test holds a normal load for many hours and finds what grows slowly, such as memory leaks, full disks or connections that are not returned.
WHY: Many teams do only the first one. Then they know that it is enough today, but neither the reserve nor the behaviour in an overload.

## MULTIPLE_CHOICE EASY
A service has 26 million requests per day. The peak is about 5 times the average. How many requests per second must it handle at the peak, roughly?
OPTIONS:
( ) 300
(*) 1,500
( ) 5,000
( ) 26,000
ANSWER: A day has 86,400 seconds, so the average is about 300 per second. Times five gives about 1,500.
WHY: 300 is only the average. A useful rule for the head: one million requests per day are about 12 per second.

## THEORY MEDIUM
Why can a load test with a fixed number of virtual users give a result that is too good?
ANSWER: Each virtual user waits for the answer before sending the next request. If the system becomes slow, the users send fewer requests, and the test itself reduces the load. Real visitors do not do that; they keep arriving at the same rate. So for a public service I use a fixed arrival rate, the open model. A fixed number of users fits when there really is a closed group, such as 50 clerks with one program.
WHY: In the open model you see the queue grow without end when the arrival rate exceeds the capacity. This is exactly what happens in a real overload.

## THEORY MEDIUM
Three zones share the traffic evenly. How busy may each be at the peak if the loss of one zone must not cause an overload?
ANSWER: If one is lost, two carry the load of three, so each gets one and a half times as much. At 60 percent before, each has 90 percent afterwards. If they should stay below about 90 percent, each may be at most 60 percent busy at the peak, and 66 percent is the absolute limit.
WHY: With only two zones, each would have to stay below 50 percent. More zones therefore need less reserve. Counting on autoscaling in this moment is risky, because many other customers of the provider also want new servers then.

## SCENARIO MEDIUM
In a load test, the throughput stays at 2,000 requests per second, however much load you add. The CPU of all servers is at 25 percent. Where do you look?
ANSWER: Something other than CPU is limited. I check first whether the load generator itself is the limit. Then I look for waiting: thread and connection pools that are full, locks in the database, an external service with a limit, or the network. A snapshot of the threads shows what most of them are waiting for. Little's law helps to check a suspicion: with 100 connections and 50 ms per query, at most 2,000 queries per second are possible, which fits exactly here.
WHY: Low CPU with a constant throughput is the typical picture of a pool that is too small or of a slow dependency. Simply enlarging the pool can move the overload into the database, so I check there first.

## SCENARIO HARD
You cannot build a test environment of the size of production; it would be too expensive. How do you still get a reliable statement about capacity?
ANSWER: I combine several ways:
- test one server in original size with realistic data, to know its limit
- test the shared parts, above all the database, in original size for a short time; in the cloud it can be created for one day
- in production, move more traffic to fewer servers at a quiet hour, with a stop button, and watch when response times rise
- compare the results with the figures of real peaks
The remaining uncertainty goes into the plan as a reserve, and I state it openly.
WHY: Results from an environment of a tenth of the size cannot simply be multiplied by ten. Locks, connections and coordination do not grow evenly.

## THEORY HARD
What is coordinated omission in performance measurement?
ANSWER: The measuring tool waits for a slow answer and sends nothing in the meantime. The requests that should have been sent in this time, and would have been slow too, are missing from the statistics. If a system stops for 10 seconds and the tool should send 100 requests per second, only one slow value appears instead of about a thousand. The percentiles look far too good. The remedy is a fixed schedule: each request is measured from the time at which it should have been sent.
WHY: The name says that the tool is unintentionally coordinated with the system: it leaves out measurements exactly when the system is bad.

## CODING MEDIUM
Write a Java method that calculates a percentile from a list of response times with the nearest-rank method, and explain why you cannot average the p95 values of several servers.
ANSWER: The values are sorted. The rank is the percentile divided by 100, times the number of values, rounded up; the value at this rank is the result. The p95 values of servers cannot be averaged, because the average knows neither how many requests each server had nor how the values are distributed. You need the raw values or histograms that are added first.
WHY: Example: server A handles 1,000 requests with a p95 of 100 ms, server B only 10 with a p95 of 2,000 ms. The average of 1,050 ms describes nobody; the common p95 is close to that of server A.
EXAMPLE:
```java
static long percentile(List<Long> millis, double percent) {
    if (millis.isEmpty() || percent <= 0 || percent > 100) {
        throw new IllegalArgumentException("Need values and a percentage over 0 and up to 100");
    }
    List<Long> sorted = millis.stream().sorted().toList();
    int rank = (int) Math.ceil(percent / 100 * sorted.size());
    return sorted.get(rank - 1);
}
```
