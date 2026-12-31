# Topic: System Design

# Lesson

## TEXT Big picture
"Design a ticket shop for ten million customers." Such questions frighten people, because there is no single right answer. That is precisely the point: system design is about decisions under conditions that contradict each other. Faster or cheaper, always reachable or always exact, simple today or prepared for tomorrow. Whoever designs well first asks what is really needed, estimates the size with a few calculations, begins with the simplest thing that works, and knows at which point it will no longer be enough. This topic gives you the building blocks for this: distributing load, caching, dividing data, queues, limits, dealing with failures. And it shows them in complete designs, as they come up in interviews and at work.

## TEXT Level 1: Basics
Think of planning a restaurant. Before you buy a cooker, you ask: how many guests, at what time, what do they eat, how long do they stay? For 20 guests, one kitchen is enough. For 2,000, you need several, a plan of who cooks what, and somebody who distributes the guests.

Nobody builds for 2,000 if 20 come. But a good planner knows which wall can be removed later. And they have thought about what happens if the cooker fails on Saturday evening.

## TABLE Key terms
| Term | Meaning | Example |
| Functional requirement | What it does | Book a seat |
| Quality requirement | How well it does it | 99.9 percent available |
| Throughput | How much per second | 500 bookings/s |
| Latency | How long one takes | 80 ms |
| Bottleneck | What becomes full first | Database |
| Trade-off | What you give up for what | Exactness for speed |
| Estimate | Order of magnitude | 10 or 10,000 per second? |

## CODE First example
An estimate in one minute. It is not about exact figures, but about the order of magnitude.
```text
Given:   10 million customers, 5 percent visit daily, 20 page views each,
         1 booking per 10 visits

Reads    500,000 x 20      = 10 million per day
         / 100,000 seconds = 100 per second on average      (a day has 86,400 seconds)
         x 10 at peak      = 1,000 per second

Writes   50,000 bookings per day = 0.5 per second, at peak perhaps 50

Storage  50,000 x 1 kB x 365     = about 18 GB per year

Result:  Reading is 200 times as frequent as writing. One database is enough
         for years. A cache helps. No sharding needed.
```

## STEPS Level 2: Working knowledge
A procedure for work and for a 45-minute interview:
1. Ask, five minutes. Who uses it, what are the three most important functions, what is explicitly not included?
2. Quality: how many users, how quick, how available, may something be lost, may something be out of date?
3. Estimate, three minutes: reads and writes per second, storage, the size of the answers.
4. Interface: three to five calls with their fields.
5. Data: which tables, how are they accessed most often? This decides on the type of the store.
6. First sketch: client, load balancer, service, database. Go through the most important function step by step.
7. Look for the bottleneck. What breaks at ten times the load? Only now add building blocks, each with a reason.
8. Failures: what happens if this box is gone? Go through every box.
9. Summarise: what was decided, what was given up for it, what would you look at next?

In an interview, think aloud. The way there is assessed, and not the picture.

## DIAGRAM From the question to the design
Questions -> Requirements : what, how well
Requirements -> Estimate : orders of magnitude
Estimate -> Simple design : four boxes
Simple design -> Bottleneck : ten times load
Bottleneck -> Building block : with a reason
Building block -> Failure check : box is gone
Failure check -> Bottleneck : next round

## TEXT Level 3: Advanced
Figures that you should have in your head, as orders of magnitude: reading from memory 100 nanoseconds, from an SSD 100 microseconds, a round trip in the same data centre half a millisecond, from Europe to the USA and back 90 milliseconds. An ordinary PostgreSQL handles several thousand simple transactions per second, Redis around a hundred thousand commands, one application instance several hundred to a few thousand requests.

Little's law connects three values: number in the system = arrival rate times time spent. With 500 requests per second of 200 milliseconds each, 100 are under way at the same time. From this follow the number of threads, connections and instances.

Never plan for full use. The waiting time does not grow evenly, but explosively: at 50 percent load it is about as long as the work itself, at 90 percent nine times as long. So plan for 60 to 70 percent at peak.

Availability multiplies. Five services in a row, each with 99.9 percent, together give 99.5 percent, that is, almost four hours of downtime a month. Two independent instances side by side, each with 99 percent, give 99.99 percent, provided they really are independent.

Many contradictions disappear if you do not treat all data in the same way. Seats must be exact, the number of viewers may be a minute old. Different parts of a system may have different answers.

## CODE Production example
The estimate as code: how many instances are needed, with a reserve for the failure of a zone?
```java
record Workload(double requestsPerSecond, double secondsPerRequest) {
    /** Little's law: how many requests are being processed at the same time? */
    double concurrency() { return requestsPerSecond * secondsPerRequest; }
}

record Capacity(int parallelPerInstance, double targetUtilisation, int zones) {
    Capacity {
        if (parallelPerInstance < 1 || zones < 1) throw new IllegalArgumentException("at least 1");
        if (targetUtilisation <= 0 || targetUtilisation > 1) throw new IllegalArgumentException("utilisation between 0 and 1");
    }

    /** Instances in total, evenly over the zones, so that the load is still carried if one zone fails. */
    int instancesFor(Workload load) {
        int needed = Math.max(1, (int) Math.ceil(load.concurrency() / (parallelPerInstance * targetUtilisation)));
        if (zones == 1) return needed;
        int perZone = (int) Math.ceil((double) needed / (zones - 1));     // the others must be enough
        return perZone * zones;
    }

    /** Services one after the other: all of them must work. */
    static double inSeries(double... availabilities) {
        double result = 1;
        for (double each : availabilities) result *= each;
        return result;
    }

    /** Independent copies side by side: one is enough. */
    static double inParallel(double availability, int copies) {
        return 1 - Math.pow(1 - availability, copies);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| New product, unknown success | One application, one database | Quick to change |
| Many reads, few writes | Cache, replicas | Cheapest lever |
| Slow or uncertain work | Queue | Answer immediately |
| One table grows without end | Partition, archive, later shard | In this order |
| Users on several continents | CDN first | Often enough |

## TEXT Level 4: Architect
The best design is the simplest one that fulfils the requirements for the next one to two years, and does not block the way after that. Each additional box costs: operation, monitoring, knowledge, and a further way of failing.

Write decisions down on one page: situation, options, choice, consequences. In two years, nobody will ask what was decided, but why.

Conway's law: systems take on the shape of the organisation that builds them. A design with eight services for a team of four people will not work, however beautiful the picture is.

## TEXT A design decision
A cinema chain expects an onslaught when tickets for a festival go on sale: 200,000 people in ten minutes for 5,000 tickets. Option one: enlarge everything a hundredfold for one day. Option two: a waiting room in front that lets in as many as the shop can cope with. Option three: a draw.

There are only 5,000 tickets, so 195,000 people cannot buy any, however fast the shop is. The team chooses option two: a small, simple service hands out places in the queue. The shop itself stays as it is, and people know where they stand.

## LIST Common mistakes
- Drawing boxes at once. Solves the wrong problem. Ask first.
- Building blocks without a reason. Complicated. Name the bottleneck.
- Only averages. Fails at peak. Peak and reserve.
- Failures forgotten. Surprise. Go through every box.
- Copying large companies. Their problems are not yours. Your figures.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you begin? | Questions, limits |
| Working | How many servers do you need? | Estimate, reserve |
| Advanced | Where is the bottleneck? | Reason, next step |
| Architect | What did you give up? | Trade-offs, alternatives |

## LIST Remember
- First ask, then calculate, then draw.
- The simplest thing that is sufficient.
- Every box needs a reason.
- What happens if it fails?
- There is no best design, only a fitting one.

# Subtopic: Scalability fundamentals

# Lesson

## TEXT Big picture
A system scales if it can carry more load by being given more resources, without being rebuilt. That sounds simple, and fails at one place almost every time: something is shared by all. A database, a lock, a counter. Ten more application servers do not help if they are all waiting for the same row. This lesson gives an overview of the ways to scale and of the limits behind them. The three subtopics then go deeper: distributing requests, keeping frequent things close at hand, and dividing data. The order is no coincidence: it is also the order in which you should try them, because each step is more expensive than the previous one.

## TEXT Level 1: Basics
A supermarket has long queues at the tills. Option one: a faster cashier. That helps, but there is a fastest cashier in the world, and they are expensive. Option two: more tills. This works as long as the customers are distributed.

But if every till has to call the same manager for each voucher, the queue is now in front of the manager. More tills even make it worse. Whoever wants to scale looks for the manager.

## TABLE Key terms
| Term | Meaning | Example |
| Vertical | Larger machine | 8 to 64 cores |
| Horizontal | More machines | 2 to 20 instances |
| Stateless | Any instance can answer | Session elsewhere |
| Bottleneck | Slowest shared part | Database |
| Contention | Waiting for the same thing | Lock on a row |
| Autoscaling | Number follows the load | 3 to 12 |
| Headroom | Reserve | 30 percent |

## CODE First example
Why doubling the servers does not double the throughput: a small share that cannot be divided determines the limit.
```java
public class Main {
    /** Amdahl's law: "shared" is the part that only one can do at a time. */
    static double speedup(int servers, double shared) {
        return 1 / (shared + (1 - shared) / servers);
    }

    public static void main(String[] args) {
        for (int servers : new int[] {1, 2, 10, 100, 1000}) {
            System.out.printf(java.util.Locale.ROOT, "%4d servers: %5.1f times with 5 %% shared, %5.1f times with 1 %%%n",
                    servers, speedup(servers, 0.05), speedup(servers, 0.01));
        }
    }
}
//    1 servers:   1.0 times with 5 % shared,   1.0 times with 1 %
//    2 servers:   1.9 times with 5 % shared,   2.0 times with 1 %
//   10 servers:   6.9 times with 5 % shared,   9.2 times with 1 %
//  100 servers:  16.8 times with 5 % shared,  50.3 times with 1 %
// 1000 servers:  19.6 times with 5 % shared,  91.0 times with 1 %
```

## STEPS Level 2: Working knowledge
In this order:
1. Measure. Which part is full: processor, memory, connections, disk, network?
2. Improve what is there: a missing index, an N+1 query, answers that are too large. Often this is a factor of ten, without a new machine.
3. Larger machine. Unfashionable, but one evening of work.
4. Make the application stateless, and run several instances with a load balancer.
5. Cache what is read often and rarely changes.
6. Move work that nobody is waiting for into a queue.
7. Read replicas for the database.
8. Partition tables, archive old data.
9. Shard. Only when everything else is exhausted.

Stateless means:
10. No session in memory, but in Redis or in a signed cookie.
11. No files on the local disk, but in object storage.
12. No timer that runs on every instance at once.

Autoscaling:
13. By a value that belongs to the load: requests per instance or length of the queue, and not always the processor.
14. Upwards quickly, downwards slowly. And with an upper limit, so that the database and the bill survive.

## DIAGRAM The order of the steps
Measure -> Improve : index, queries
Improve -> Larger machine : one evening
Larger machine -> More instances : stateless
More instances -> Cache : many reads
Cache -> Queue : nobody is waiting
Queue -> Read replicas : database is full
Read replicas -> Sharding : last resort

## TEXT Level 3: Advanced
More servers can even reduce the throughput. The Universal Scalability Law supplements Amdahl by the cost of coordination: if everybody has to agree with everybody, this grows with the square of the number. The curve rises, flattens, and falls. You can determine it from a few load tests, and see beforehand where the peak is.

Connections are a hidden shared resource. 40 instances with 20 connections each are 800, and PostgreSQL with 16 cores works best with well under a hundred active ones. So either smaller pools or a pooler in between, such as PgBouncer.

Hot keys: 1,000 rows are updated without a problem, but one single row 1,000 times per second is not. Every update waits for the previous one. Remedies: divide the counter into ten rows and add them up when reading, collect changes and write them together, or keep the count elsewhere.

Overload has a trap. If a system is too slow, clients repeat their requests, and the load grows because of the slowness. Even when the trigger has gone, it stays down (metastable failure). So refuse early, limit queues, and limit repetitions.

Autoscaling is not quick enough for sudden peaks: noticing, starting, warming up takes one to several minutes. Whoever knows the time, as with a ticket sale, scales up beforehand by a schedule.

## CODE Production example
From load tests to a forecast: where is the peak of the curve?
```java
/** Universal Scalability Law: throughput(n) = rate * n / (1 + contention * (n - 1) + coordination * n * (n - 1)) */
record ScalingModel(double ratePerInstance, double contention, double coordination) {

    double throughput(int instances) {
        double n = instances;
        return ratePerInstance * n / (1 + contention * (n - 1) + coordination * n * (n - 1));
    }

    /** More instances than this make the system slower. */
    int bestInstances() {
        if (coordination == 0) return Integer.MAX_VALUE;
        int peak = (int) Math.floor(Math.sqrt((1 - contention) / coordination));
        return throughput(peak + 1) > throughput(peak) ? peak + 1 : Math.max(1, peak);
    }

    /** Smallest number for the wanted throughput, or empty if it cannot be reached by adding instances. */
    java.util.OptionalInt instancesFor(double wanted) {
        int most = Math.min(bestInstances(), 10_000);
        return java.util.stream.IntStream.rangeClosed(1, most).filter(n -> throughput(n) >= wanted).findFirst();
    }
}
```

## TABLE Which subtopic answers which question
| Question | Subtopic | Keyword |
| Which server takes the request? | Load balancing | Algorithm, health |
| Do we have to calculate it again? | Caching strategies | Hit rate, age |
| Where are the data? | Sharding and replication | Key, copies |
| May copies differ? | CAP and consistency | Quorum |
| Does it have to happen now? | Message queues | Backlog |

## TEXT Level 4: Architect
Scaling is also a question of money. Look at the cost per booking: if it falls with growth, the design is healthy. If it rises, something is being coordinated.

Scaling down is worth just as much. A system that costs almost nothing at night pays for the reserve during the day.

Beware of preparing for growth that never comes. A module boundary in the code is a cheap preparation, because it allows a later division. A sharded database for 10,000 customers is an expensive one.

## TEXT A design decision
The shop becomes slow at 300 requests per second. Option one: double the instances from six to twelve. Option two: a larger database. Option three: first find out what everybody is waiting for.

Option one had already been tried, and made it slower. Measuring shows: every page view updates a counter in the row of the film. The team chooses option three. The counters are collected in memory and written every ten seconds. The shop now manages 2,500 requests with four instances.

## LIST Common mistakes
- Adding servers without measuring. Bottleneck stays. Measure.
- Session in memory. Tied to one instance. Store outside.
- Pool too large. Database suffocates. Calculate for all.
- One hot row. Everybody waits. Divide or collect.
- Autoscaling without a limit. Bill, database. Upper limit.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Vertical or horizontal? | Limits, simplicity |
| Working | What does stateless mean? | Any instance, state outside |
| Advanced | Why does it not scale linearly? | Shared part, coordination |
| Architect | What do you do first? | Measure, improve, order |

## LIST Remember
- Look for what is shared.
- Improve before you multiply.
- State belongs outside.
- More can be slower.
- Sharding comes last.

# Subtopic: Scalability fundamentals › Load balancing

# Lesson

## TEXT Big picture
As soon as there is more than one instance, somebody has to decide which one gets the next request. This is what a load balancer does, and it does more: it notices when an instance is sick, takes it out, brings it back, and makes it possible to deliver a new version without anybody noticing. It stands in front of everything and is therefore itself a critical place. This lesson shows the two levels at which it can work, the usual methods of distribution and when the simple ones fail, how a good health check looks, and which settings turn a small disturbance into a large one. In the end, it is about one question: does the request arrive at an instance that can answer it quickly?

## TEXT Level 1: Basics
At the airport, a member of staff stands in front of the counters and sends people on: "Counter 4, please." In the simplest case in turn: 1, 2, 3, 1, 2, 3.

But if the family with ten suitcases is standing at counter 2, "in turn" is unfair. A good member of staff looks where the queue is short. And if counter 3 has closed, they do not send anybody there. They notice it by looking, and not by waiting for complaints.

## TABLE Key terms
| Term | Meaning | Example |
| Layer 4 | Distributes connections | TCP, very fast |
| Layer 7 | Understands HTTP | Path, header, cookie |
| Round robin | In turn | 1, 2, 3, 1 |
| Least connections | Whoever has the least to do | With varying duration |
| Health check | Are you well? | /readyz |
| Draining | Finish, nothing new | When delivering |
| Sticky session | Always the same instance | Cookie |

## CODE First example
nginx as a load balancer: the least busy instance, taking out sick ones, and a careful second attempt.
```nginx
upstream booking {
    least_conn;
    server 10.0.1.11:8080 max_fails=3 fail_timeout=10s;
    server 10.0.2.11:8080 max_fails=3 fail_timeout=10s;
    server 10.0.3.11:8080 max_fails=3 fail_timeout=10s;
    keepalive 32;                                # keep connections to the instances open
}

server {
    listen 80;

    location /api/ {
        proxy_pass http://booking;
        proxy_http_version 1.1;
        proxy_set_header Connection "";
        proxy_set_header Host $host;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;

        proxy_connect_timeout 1s;                # an instance that is gone must be noticed quickly
        proxy_read_timeout 10s;
        proxy_next_upstream error timeout;       # another one, but not for POST
        proxy_next_upstream_tries 2;
    }
}
```

## STEPS Level 2: Working knowledge
Layer 4 or 7?
1. Layer 7 for web applications: by path or host, TLS in one place, headers, repeated attempts.
2. Layer 4 for everything that is not HTTP, or for extreme throughput.

Which method?
3. All requests are similar: round robin.
4. The duration varies: least connections.
5. Machines of different sizes: with weights.
6. The same customer should meet the same cache: by hash of a key.

Health check:
7. An address of its own that answers quickly and says: I am ready.
8. It checks only what concerns this instance. If it checks the common database, all instances are taken out at the same moment when the database is slow, and the shop is gone completely.
9. Several failures in a row before taking it out, and several successes before bringing it back. Otherwise it flickers.

Delivering without interruption:
10. The new instance reports ready only when it has started and is warm.
11. The old one reports not ready, finishes its requests, and then ends.

Avoid sticky sessions if you can. If an instance is gone, so are its sessions, and the load is no longer evenly distributed.

## DIAGRAM The way of a request
Browser -> DNS : which address?
Browser -> Load balancer : HTTPS
Load balancer -> Instance 1 : least busy
Load balancer -> Instance 2 : ready
Load balancer -> Instance 3 : sick, nothing new
Instance 1 -> Session store : state outside

## TEXT Level 3: Advanced
Looking for the least busy one has a weakness when there are several load balancers: all of them see the same "empty" instance, and all of them pounce on it. The solution is astonishingly simple: choose two at random, and take the less busy of the two (power of two choices). This avoids the herd, and is almost as good as complete knowledge. Envoy uses it for its method "least request".

A sick instance can look attractive. If it answers every request immediately with an error, it has the fewest open connections and gets the most new ones: a black hole. So also observe the actual answers (outlier detection), and take out whoever reports errors noticeably often. But never take out too many: if more than half seem sick, the cause is probably somewhere else, and it is better to use all of them (panic threshold).

New instances are slow at first: the JIT has not compiled anything yet, and caches are empty. Slow start gives them a rising share for a minute.

Long-lived connections undermine the distribution. With HTTP/2, gRPC and WebSockets, a layer 4 balancer decides only once, and new instances remain empty. Remedies: layer 7, balancing in the client, or limiting the age of connections.

Who distributes to the load balancers? DNS with several addresses, an address that moves over in the event of a failure, or anycast, where the network leads to the nearest location. In the cloud, the provider does this for you.

Always overwrite X-Forwarded-For at the outermost edge, as otherwise anybody can invent their address.

## CODE Production example
Two random choices, plus taking out instances that fail noticeably often, but never too many.
```java
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.random.RandomGenerator;

class Balancer {
    static final class Instance {
        final String name;
        final AtomicInteger open = new AtomicInteger();
        private final AtomicInteger failuresInARow = new AtomicInteger();
        private volatile long outUntil;

        Instance(String name) { this.name = name; }
        boolean isOut(long now) { return now < outUntil; }
    }

    private static final int FAILURES = 5;
    private static final long PAUSE_MS = 10_000;

    private final List<Instance> instances;
    private final RandomGenerator random;

    Balancer(List<Instance> instances, RandomGenerator random) {
        if (instances.isEmpty()) throw new IllegalArgumentException("no instances");
        this.instances = List.copyOf(instances);
        this.random = random;
    }

    /** The caller must report the end with finished(). */
    Instance choose(long now) {
        List<Instance> usable = instances.stream().filter(each -> !each.isOut(now)).toList();
        if (usable.size() * 2 < instances.size()) usable = instances;      // too many out: the cause lies elsewhere
        Instance a = usable.get(random.nextInt(usable.size()));
        Instance b = usable.get(random.nextInt(usable.size()));
        Instance chosen = a.open.get() <= b.open.get() ? a : b;
        chosen.open.incrementAndGet();
        return chosen;
    }

    void finished(Instance instance, boolean success, long now) {
        instance.open.decrementAndGet();
        if (success) {
            instance.failuresInARow.set(0);
        } else if (instance.failuresInARow.incrementAndGet() >= FAILURES) {
            instance.failuresInARow.set(0);
            instance.outUntil = now + PAUSE_MS;                            // afterwards it gets a new chance
        }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Similar, short requests | Round robin | Simple |
| Duration varies greatly | Least connections, two choices | Avoids queues |
| Local cache per instance | Consistent hash | Same key, same instance |
| Many internal services | Client side or mesh | No box in between |
| Public website in the cloud | Managed load balancer | Failure is their problem |

## TEXT Level 4: Architect
The load balancer knows more than anybody else: every request, every status, every duration. Use its figures for alarms, as they show what the customer experiences, even if the application is already dead.

Think in failures: does the load that remains fit on the remaining instances if a zone fails? With three zones at 70 percent each, 105 percent is needed after a failure. So either more reserve or a plan for what is switched off.

Keep rules in it simple. Routing by path is fine. Business logic in the configuration of the load balancer is found by nobody.

## TEXT A design decision
When delivering a new version, there are about 200 errors each time. Option one: deliver at night. Option two: blue-green with two complete environments. Option three: improve readiness and draining.

The logs show: the old instances end immediately when asked to, while the load balancer keeps sending for a few more seconds. The team chooses option three. The instance reports "not ready", waits five seconds, and finishes open requests. After that, there are no errors, and deliveries take place during the day.

## LIST Common mistakes
- Health check asks the database. All out at once. Only yourself.
- No draining. Errors with every delivery. Report off first.
- Repeating POST. Booked twice. Only what may be repeated.
- Sticky sessions. Uneven, lost. State outside.
- Only one load balancer. Everything down. Two.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which methods do you know? | In turn, least busy, hash |
| Working | What does a health check test? | Itself, not everybody's database |
| Advanced | What is a black hole? | Fast errors attract load |
| Architect | What if a zone fails? | Reserve, calculation |

## LIST Remember
- Send it where there is room.
- A quick error is not health.
- Never take out everybody.
- Finish before you end.
- State outside of the instance.

# Questions

## THEORY MEDIUM
What is the difference between load balancing at layer 4 and at layer 7? When do you take which?
ANSWER: At layer 4, the balancer only sees addresses, ports and connections. It chooses an instance once per connection and passes on the bytes. That is very fast and works for every protocol. At layer 7 it understands HTTP: it decides per request, by path, host, header or cookie, ends TLS, can repeat requests and add headers. For web applications and interfaces, layer 7 is the usual choice, for databases, own protocols or extreme throughput layer 4.
WHY: The difference becomes noticeable with long-lived connections. With HTTP/2 or gRPC, hundreds of requests run over one connection. At layer 4, all of them end up at the same instance, and a newly started one remains without work. Often both are combined: layer 4 outside, and behind it several layer 7 balancers.

## CODE_OUTPUT MEDIUM
Weighted distribution: A is twice as large as B and C. In which order are eight requests distributed?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        String[] names = {"A", "B", "C"};
        int[] weight = {2, 1, 1}, current = new int[3];
        StringBuilder order = new StringBuilder();
        for (int request = 0; request < 8; request++) {
            int best = 0;
            for (int i = 0; i < 3; i++) {
                current[i] += weight[i];
                if (current[i] > current[best]) best = i;
            }
            current[best] -= 4;                 // sum of the weights
            order.append(names[best]);
        }
        System.out.println(order);
    }
}
```
ANSWER: `ABCAABCA`. A receives four of eight requests, B and C two each.
WHY: This is "smooth weighted round robin", as used by nginx. Each round, everybody is credited with their weight, and whoever is chosen pays the sum. In this way, the requests for A are spread out, instead of arriving as a block (`AABC` would be the simple version). At the transition between two rounds, there are nevertheless two As next to each other.

## MULTIPLE_CHOICE MEDIUM
A service has requests lasting 20 milliseconds and others (exports) lasting 30 seconds. With round robin, some instances are overloaded, and others are idle. Which change helps most directly?
OPTIONS:
( ) Sticky sessions
( ) Shorter intervals for the health check
(*) Least connections
( ) Weights according to the number of cores
ANSWER: Round robin counts requests and does not notice that some take a thousand times as long. Least connections sends the next one to where the least is open.
WHY: Even better in the long run is to separate the exports: into a queue with their own workers, or at least into a pool of their own. Then a customer who is booking never waits behind an export, and both can be scaled according to their own needs.

## MULTIPLE_CHOICE HARD
The health check of all twelve instances calls `SELECT 1` on the common database. During a short overload of the database, the check takes longer than its time limit. What happens?
OPTIONS:
( ) Nothing, because health checks have no effect on requests
( ) The load balancer sends the requests to another database
( ) Only the slowest instance is taken out
(*) All instances are considered sick at the same time, and even pages that do not need a database are gone
ANSWER: A shared dependency in the check turns a slow database into a total failure. No instance is any better than another, so taking them out brings nothing.
WHY: The readiness check should answer: "Is another instance better able to do this than I am?" If the database is missing for everybody, the answer is no. Deal with it in the application instead: short time limits, a circuit breaker, reduced operation. Many load balancers also use all instances again if too many are considered sick.

## CODING MEDIUM
Write the logic of a health check with a delay: an instance is only considered sick after `down` failures in a row, and only healthy again after `up` successes in a row. A single slip should change nothing.
ANSWER: Remember the state and a counter that only counts results contradicting the state. If a result confirms the state, the counter goes back to zero.
WHY: Without a delay, an instance at its limit would be taken out and brought back every few seconds. Each time, its load is moved to the others, which then get into difficulties themselves. Usual values are three failures and two successes. Multiplied by the interval, this gives the time until a real failure is noticed: with five seconds, that is about 15 seconds.
EXAMPLE:
```java
class HealthState {
    private final int down;
    private final int up;
    private boolean healthy;
    private int against;

    HealthState(int down, int up, boolean healthyAtStart) {
        if (down < 1 || up < 1) throw new IllegalArgumentException("at least 1");
        this.down = down;
        this.up = up;
        this.healthy = healthyAtStart;
    }

    synchronized boolean report(boolean success) {
        if (success == healthy) {
            against = 0;
        } else if (++against >= (healthy ? down : up)) {
            healthy = success;
            against = 0;
        }
        return healthy;
    }
}
```

## SCENARIO MEDIUM
After every delivery, customers complain that they have been logged out, and shopping baskets are empty. There are six instances with sticky sessions. What is the cause, and how do you solve it?
ANSWER: The sessions are in the memory of the instance. When it is replaced during delivery, they disappear, and the cookie of the load balancer points to an instance that no longer exists.
- Move the state outside: Spring Session with Redis is one dependency and a few lines of configuration. After that, any instance can continue.
- The basket belongs in the database, since customers expect it to be there tomorrow, on a different device as well.
- Then switch off the sticky sessions. The load is distributed more evenly, and scaling down no longer hurts anybody.
- When changing over, note: sessions are serialised. A changed class must still be able to read old sessions, or they are deliberately ended once.
- Redis is now necessary for every request: operate it with a replica, and set short time limits.
- Check it: deliver during a load test, and count how many sessions are lost.
WHY: Sticky sessions hide the problem on quiet days. It returns with every delivery, every crash, and every time the system scales down.

## SCENARIO HARD
During autoscaling, new Java instances are started. In the first 30 seconds, precisely these have response times of several seconds, and some requests fail. What is the reason, and which measures are there?
ANSWER: A fresh JVM is slow: classes are loaded, the JIT has not translated anything yet, the connection pool and caches are empty. Even so, the instance immediately gets its full share, or with "least connections" even more, since it has nothing open.
- Report ready only when it is warm: in the start phase, carry out the most important calls yourself, open connections, fill the cache, and only then switch to ready.
- Slow start in the load balancer: the share rises over 30 to 60 seconds.
- Start faster: the AOT cache of the JVM (from Java 24), fewer classes, enough processor time during the start. A narrow CPU limit in the container makes the start many times slower.
- Scale earlier: at 60 instead of 85 percent, or by a schedule before known peaks.
- Always keep one instance more than necessary.
- Measure: response time by age of the instance.
WHY: The peak that triggers the scaling hits instances that are least prepared for it. If they fail, the load falls back on the old ones, and scaling makes the situation worse instead of better.

# Subtopic: Scalability fundamentals › Caching strategies

# Lesson

## TEXT Big picture
A cache keeps the result of work that has already been done, close to where it is needed. It is the cheapest way of making a system ten times as fast, and at the same time the source of the strangest errors: a price that is correct for some customers and wrong for others, a shop that collapses at the full hour, a page with somebody else's data. This lesson shows the patterns for reading and writing, how to decide how old something may be, and the three classic ways in which a cache fails: many keys expire at once, one much-used key expires, and keys are requested that do not exist at all. In short: storing is easy, but forgetting at the right time is difficult.

## TEXT Level 1: Basics
You look up a telephone number and write it on a note next to the telephone. The next time you save yourself the way to the directory. That is a cache.

Then the number changes. Your note does not know about it. You have three options: throw every note away after a week, ask to be told about changes, or look it up each time after all. How old the note may be depends on what it is for: with a pizza service it is annoying, with the emergency number dangerous.

## TABLE Key terms
| Term | Meaning | Example |
| Hit, miss | Found, not found | 95 percent hits |
| TTL | How long it is valid | 60 seconds |
| Cache-aside | Application fills it | Spring @Cacheable |
| Write-through | Written to both at once | Store and cache |
| Write-behind | First the cache, later the store | Counter |
| Invalidation | Declare invalid | DEL film:7 |
| Eviction | Remove for lack of space | LRU |
| Stampede | Everybody calculates at once | Expiry of a hot key |

## CODE First example
Cache-aside in its basic form, with the two things that are often forgotten: a lifetime with a random part, and remembering "does not exist".
```java
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;

class AsideCache<K, V> {
    private record Entry<V>(Optional<V> value, Instant expires) {}

    private final Map<K, Entry<V>> entries = new ConcurrentHashMap<>();
    private final Duration ttl;
    private final Clock clock;

    AsideCache(Duration ttl, Clock clock) { this.ttl = ttl; this.clock = clock; }

    Optional<V> get(K key, Function<K, Optional<V>> database) {
        Entry<V> entry = entries.get(key);
        if (entry != null && clock.instant().isBefore(entry.expires())) return entry.value();   // hit
        Optional<V> value = database.apply(key);
        // "does not exist" is remembered too, but only briefly; +-10 percent, so that not everything expires at once
        Duration lifetime = value.isPresent() ? ttl : ttl.dividedBy(10);
        double spread = ThreadLocalRandom.current().nextDouble(0.9, 1.1);
        entries.put(key, new Entry<>(value, clock.instant().plusMillis((long) (lifetime.toMillis() * spread))));
        return value;
    }

    void invalidate(K key) { entries.remove(key); }      // after writing to the database
}
```

## STEPS Level 2: Working knowledge
Is it worthwhile?
1. Is it read much more often than it changes?
2. Is it expensive to obtain?
3. May it be a little out of date? How much? This is a question for the business, not for the technology.

Where?
4. In the browser and in the CDN: files, public pages. The fastest request is the one that never arrives.
5. In the memory of the application (Caffeine): nanoseconds, but each instance has its own version.
6. In Redis or Valkey: half a millisecond, the same for all.
7. In front of all this: is the query itself perhaps just missing an index?

How is it written?
8. Usual: write to the database, then delete the entry. Do not update it.
9. Always set a TTL, even if you delete specifically. It is the safety net for the case you have forgotten.

Keys:
10. Everything on which the result depends belongs in the key: film:v2:7:en. If the language is missing, some people see the wrong one. If the user is missing, it is a data leak.

Observe:
11. Hit rate, duration, number of evictions, and how old the values are.

## DIAGRAM Reading and writing with cache-aside
Service -> Cache : read
Cache -> Service : hit
Service -> Database : miss, load
Database -> Service : value
Service -> Cache : store with TTL
Writer -> Database : change first
Writer -> Cache : then delete

## TEXT Level 3: Advanced
The effect of the hit rate is underestimated. From 90 to 99 percent sounds like nine percent more. For the database, it is the difference between 10 and 1 percent of the load, a factor of ten. The other way round: if the cache fails, the database suddenly receives a hundred times as much. Can it cope? If not, the cache is not an accelerator but a necessary part, and must be operated accordingly.

Why delete and not update? If two writers change the same value and update the cache in reverse order, the old value remains. Deleting is harmless in any order. A small gap remains even so: a reader loads the old value, the writer writes and deletes, and the reader then stores the old value. The TTL limits this. Versions, or deleting a second time shortly afterwards, make it even rarer.

Stampede: a much-used key expires, and 500 requests calculate it at the same time. Remedies: only one calculates and the rest wait (single flight), or the old value continues to be served while one renews it (stale-while-revalidate). Caffeine does both, with get and with refreshAfterWrite.

What is thrown out? LRU removes what has not been used for the longest time. A single export that reads everything once pushes out all the useful things. LFU variants such as W-TinyLFU in Caffeine also look at the frequency, and are more robust.

Two levels, memory in front of Redis, are very fast, but the instances have different states for seconds. Either accept this with a very short TTL, or announce changes to all.

## CODE Production example
Serve the old value and renew it in the background, with only one renewal at a time.
```java
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;

class RefreshingCache<K, V> {
    private record Entry<V>(V value, Instant loaded) {}

    private final ConcurrentMap<K, Entry<V>> entries = new ConcurrentHashMap<>();
    private final ConcurrentMap<K, CompletableFuture<V>> loading = new ConcurrentHashMap<>();
    private final Function<K, V> loader;
    private final Duration fresh;          // up to here without a question
    private final Duration usable;         // up to here better old than nothing
    private final Clock clock;
    private final Executor executor;

    RefreshingCache(Function<K, V> loader, Duration fresh, Duration usable, Clock clock, Executor executor) {
        this.loader = loader; this.fresh = fresh; this.usable = usable; this.clock = clock; this.executor = executor;
    }

    V get(K key) {
        Entry<V> entry = entries.get(key);
        Duration age = entry == null ? null : Duration.between(entry.loaded(), clock.instant());
        if (age != null && age.compareTo(fresh) < 0) return entry.value();
        CompletableFuture<V> load = loadOnce(key);
        if (age != null && age.compareTo(usable) < 0) return entry.value();     // nobody waits, even if loading fails
        try {
            return load.join();                                                 // everybody waits for the same load
        } catch (CompletionException e) {
            throw e.getCause() instanceof RuntimeException cause ? cause : e;
        }
    }

    private CompletableFuture<V> loadOnce(K key) {
        CompletableFuture<V> mine = new CompletableFuture<>();
        CompletableFuture<V> running = loading.putIfAbsent(key, mine);
        if (running != null) return running;
        executor.execute(() -> {
            try {
                V value = loader.apply(key);
                entries.put(key, new Entry<>(value, clock.instant()));
                mine.complete(value);
            } catch (Throwable e) {
                mine.completeExceptionally(e);
            } finally {
                loading.remove(key, mine);
            }
        });
        return mine;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Usual case | Cache-aside, delete when writing | Simple, robust |
| Value must be there at once after writing | Write-through | Both together |
| Counters, many small changes | Write-behind | Few writes, loss possible |
| Changes every few seconds, much read | Short TTL | No invalidation |
| Balance, last free seat | No cache for the decision | Must be exact |

## TEXT Level 4: Architect
Determine with the business per type of data how old it may be, and write it down: programme one minute, prices ten seconds, free seats only as an indication. Then a deviation is an agreement and not an error.

Practise the failure: switch off the cache in a load test. If the shop collapses, you need a limit in front of the database, or a second cache.

Beware of the cache as a plaster. If a page takes four seconds without it, the first visitor still waits for four seconds, and so does everybody after each change.

## TEXT A design decision
The price of a film is changed, and for up to ten minutes some customers see the old one. Option one: no cache. Option two: a TTL of five seconds. Option three: an event deletes the entry, with a TTL of one minute as a net.

Without a cache, the database would have to carry 3,000 queries per second. With option two, it would be about 200 every five seconds, which is no problem, and no further mechanism is needed. The team chooses option two. When paying, the price is always read from the database and checked against the one displayed.

## LIST Common mistakes
- No TTL. Wrong for ever. Always one.
- User missing from the key. Foreign data. Everything in the key.
- Everything expires at once. Peak at the full hour. Random part.
- Updating instead of deleting. Old value wins. Delete.
- Failure not considered. Database collapses. Test it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is worth caching? | Read often, changed rarely |
| Working | How do you invalidate? | Write, delete, TTL |
| Advanced | What is a stampede? | Single flight, stale value |
| Architect | What if the cache fails? | Load, limit, test |

## LIST Remember
- How old may it be?
- Write, then delete.
- Always a TTL, with a random part.
- One calculates, the others wait.
- From 90 to 99 is a factor of ten.

# Questions

## CODE_OUTPUT MEDIUM
A cache with space for three entries, which removes the one not used for the longest time. What is in it at the end, and in which order?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<String, Integer> cache = new LinkedHashMap<>(16, 0.75f, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) { return size() > 3; }
        };
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("c", 3);
        cache.get("a");
        cache.put("d", 4);
        cache.put("b", 5);
        System.out.println(cache.keySet());
    }
}
```
ANSWER: `[a, d, b]`. Through the `get`, a becomes the most recently used. When d is added, b is the oldest and is removed. When b returns, c goes.
WHY: The third argument `true` switches from the order of insertion to the order of use. The class is good enough for small cases, but it is not safe with several threads, since even `get` changes the order. For real applications, use Caffeine: it is thread-safe, has lifetimes and statistics, and also takes the frequency into account when removing.

## MULTIPLE_CHOICE HARD
Two requests change the same price, first to 10, then to 12. Both write to the database and then update the cache. What can go wrong, which would not happen if the entry were deleted instead?
OPTIONS:
( ) The database could contain 10
(*) The cache could permanently contain 10, while the database contains 12
( ) Both requests could fail
( ) The entry could be removed for lack of space
ANSWER: Between writing and updating, the requests may overtake each other: the second sets 12 in the cache, and only then does the delayed first one set 10. Everybody now reads the old price until it expires.
WHY: Deleting twice gives the same result in any order: the entry is gone, and the next reader fetches the current value. In addition, you save yourself the calculation of values that perhaps nobody will read. A very small window remains with deleting too (a reader stores a value it has read beforehand), which is why there should always be a TTL.

## THEORY MEDIUM
The hit rate of a cache rises from 90 to 99 percent. Why is this much more than "nine percent better"?
ANSWER: The misses matter for the database. At 90 percent, 10 of 100 requests get through, at 99 percent only one. The load on the database falls to a tenth.
WHY: The average response time changes similarly. With 1 millisecond for a hit and 50 for a miss, it is 5.9 milliseconds at 90 percent, and 1.5 at 99 percent. The reverse also follows: if somebody makes a small change to the key and the rate falls from 99 to 95 percent, the database gets five times the load. So set an alarm on the hit rate, and pay attention to it when delivering new versions, since an empty cache starts at 0 percent.

## MULTIPLE_CHOICE MEDIUM
Bots request films with invented numbers. None of them exists, the cache never contains them, and every request reaches the database. What helps most directly?
OPTIONS:
( ) A longer TTL for all films
( ) A larger cache
( ) Write-through
(*) Also store "does not exist" for a short time
ANSWER: With negative caching, the second request for the same invented number is answered from the cache.
WHY: Keep the lifetime short, for example 30 seconds, because the film may be created in the meantime, and delete the entry when creating it. If every number is only requested once, this is not enough, and the cache fills up with useless entries. Then the following help: check the format, a Bloom filter with all existing numbers ("certainly not there" without a query), and a limit per client.

## CODING HARD
Write a class `SingleFlight<K, V>` with `V run(K key, Supplier<V> work)`: if several threads request the same key at the same time, the work is carried out only once and all of them get the result. Nothing is stored after it has finished. An error reaches everybody who is waiting, and the next call tries again.
ANSWER: A `CompletableFuture` per key in a `ConcurrentHashMap`. Whoever puts it in with `putIfAbsent` does the work, the others wait for it.
WHY: The entry has to be removed before the result is reported, and in every case, including errors. Otherwise a failed key would be blocked for ever. `computeIfAbsent` with the work inside would also be possible, but it blocks other keys in the same area of the map, and the work must not touch the map. The class only protects within one instance: with ten instances, there are at most ten queries instead of 5,000, which is usually sufficient.
EXAMPLE:
```java
import java.util.concurrent.*;
import java.util.function.Supplier;

class SingleFlight<K, V> {
    private final ConcurrentMap<K, CompletableFuture<V>> running = new ConcurrentHashMap<>();

    V run(K key, Supplier<V> work) {
        CompletableFuture<V> mine = new CompletableFuture<>();
        CompletableFuture<V> other = running.putIfAbsent(key, mine);
        if (other != null) {
            try {
                return other.join();
            } catch (CompletionException e) {
                throw e.getCause() instanceof RuntimeException cause ? cause : e;
            }
        }
        try {
            V value = work.get();
            running.remove(key, mine);
            mine.complete(value);
            return value;
        } catch (RuntimeException | Error e) {
            running.remove(key, mine);
            mine.completeExceptionally(e);
            throw e;
        }
    }
}
```

## SCENARIO HARD
Every full hour, the shop is slow for about 20 seconds. The database shows a peak of the same query, "top 50 films", which takes 900 milliseconds. The result is in Redis with a TTL of one hour. Explain it and solve it.
ANSWER: The entry expires, and until the first request has calculated it anew, all others find nothing either. At 800 requests per second and 900 milliseconds, that is about 700 identical queries at once. They slow each other down, so that it takes even longer.
- Immediately: stale-while-revalidate. Store a "fresh until" together with the value, keep it in Redis much longer, and let only one renew it.
- Only one across all instances: a short lock in Redis (`SET lock:top50 <id> NX PX 5000`). Whoever does not get it serves the old value.
- Or do not let it expire at all: a job calculates the list every five minutes and writes it to Redis. Then no customer ever waits for it.
- Accelerate the query itself: index, or a prepared table.
- Give other keys a random part in their TTL, so that they do not all expire at the full hour after a restart.
- Check: a load test in which the key is deleted. The number of queries must remain at one.
WHY: The regular interval is the clue. Whenever a disturbance follows the clock, think of expiry times and scheduled jobs first.

# Subtopic: Scalability fundamentals › Database sharding and replication

# Lesson

## TEXT Big picture
Application servers can be multiplied at will, because they do not remember anything. The database does remember, and that is why it is usually the last bottleneck. There are two ways of distributing it, which are often confused. Replication copies the same data to several machines: this helps with reading and with failures, but not with writing. Sharding divides the data: each machine has a part, and this helps with writing and with size, but takes away a lot that was taken for granted. This lesson shows how both work, what price you pay, how to choose the key, and how to move data while the shop is running. And it shows what to try beforehand, since many a sharding project would have been unnecessary.

## TEXT Level 1: Basics
A library has too many visitors. Replication: a second building with the same books. Twice as many people can read. But every new book has to be put on both shelves, and for a few minutes it is only in one of them.

Sharding: A to M are in the first building, N to Z in the second. Now there is more space, and new books are distributed. But whoever wants to know "all books from 1984" has to go to both. And if everybody is suddenly reading authors with S, the second building is crowded, while the first is empty.

## TABLE Key terms
| Term | Meaning | Example |
| Primary | Accepts changes | One per shard |
| Replica | Copy for reading | Two |
| Lag | How far a copy is behind | 200 ms |
| Failover | A replica takes over | 30 seconds |
| Shard key | Determines the place | customer_id |
| Hot shard | One has too much to do | A very large customer |
| Rebalancing | Moving data | New machine |

## CODE First example
How many keys move when a fifth machine is added? Simple remainder against consistent hashing.
```java
import java.util.*;
import java.util.stream.*;

public class Main {
    static long hash(String text) {                      // well-mixed, the same on every machine
        long h = 0xcbf29ce484222325L;
        for (byte b : text.getBytes(java.nio.charset.StandardCharsets.UTF_8)) h = (h ^ b) * 0x100000001b3L;
        h ^= h >>> 33; h *= 0xff51afd7ed558ccdL; h ^= h >>> 33;
        return h;
    }

    static NavigableMap<Long, String> ring(int nodes) {
        NavigableMap<Long, String> ring = new TreeMap<>();
        for (int n = 0; n < nodes; n++)
            for (int point = 0; point < 200; point++) ring.put(hash("node" + n + "#" + point), "node" + n);
        return ring;
    }

    static String owner(NavigableMap<Long, String> ring, String key) {
        var entry = ring.ceilingEntry(hash(key));
        return (entry != null ? entry : ring.firstEntry()).getValue();
    }

    public static void main(String[] args) {
        var keys = IntStream.range(0, 100_000).mapToObj(i -> "customer" + i).toList();
        var four = ring(4);
        var five = ring(5);
        long modulo = keys.stream().filter(k -> Long.remainderUnsigned(hash(k), 4) != Long.remainderUnsigned(hash(k), 5)).count();
        long consistent = keys.stream().filter(k -> !owner(four, k).equals(owner(five, k))).count();
        System.out.println("remainder: " + modulo / 1000 + " percent move, ring: " + consistent / 1000 + " percent");
    }
}
// remainder: 80 percent move, ring: about 20 percent
```

## STEPS Level 2: Working knowledge
Before sharding, in this order:
1. Indexes, queries, a larger machine with plenty of memory.
2. A cache, and read replicas for reports and lists.
3. Partition large tables by time within one database, and archive old data.
4. Move a single, independent part to its own database, for example the search or the log.

Using replicas:
5. Changes and everything that directly follows them go to the primary.
6. Lists, search and reports may go to a replica.
7. Measure the lag and set an alarm. If it is too large, do not read from there.

If sharding is necessary:
8. Find the key: which field is in almost every query? With customers: customer_id. Then a customer's data are together, and transactions remain within one shard.
9. Do not use the number of machines for the calculation, but many fixed logical shards, for example 1,024, and a table saying which is where. When growing, whole logical shards are moved.
10. Ids must be unique across all shards: UUIDv7, or a scheme with a time and machine part.
11. Queries across all shards ask everybody and combine the results. These should be the exception.

## DIAGRAM Logical shards on real machines
Service -> Calculate : customer id
Calculate -> Directory : number 417 of 1024
Directory -> Machine A : 0 to 511
Directory -> Machine B : 512 to 1023
Machine A -> Replica A : copy
Machine B -> Replica B : copy

## TEXT Level 3: Advanced
Synchronous or asynchronous copying? Synchronous: the change only counts once a replica has it. Nothing is lost during a failover, but each write waits for the network, and if the replica is missing, writing stands still. Asynchronous: fast, but the last few changes may be lost. A common middle way: one of two replicas must confirm.

Failover is the dangerous moment. If the old primary is only unreachable and not dead, there are two that accept changes (split brain). So a majority must decide, and the old one must be prevented reliably from writing (fencing).

By range or by hash? Ranges (January, February) allow queries by period, but all new data end up on the last shard. Hash distributes evenly, but then every period is scattered over all of them. Often both are combined: hash by customer, sorted by time within the shard.

The very large customer does not fit on any shard. They get their own, or their key is extended by a further part.

Moving during operation: create the copy, keep it up to date continuously, compare, briefly stop writing for this one logical shard, switch the directory, and clean up later. Vitess for MySQL, Citus for PostgreSQL and distributed databases such as CockroachDB or YugabyteDB do this by themselves. That is a strong argument for not building it yourself.

What is lost: foreign keys and unique indexes across shards, simple joins, simple transactions. An email address that must be unique in the whole system needs a table of its own, distributed by email.

## CODE Production example
Routing with logical shards. A move changes one entry, and during it writing for this shard is locked.
```java
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

class ShardDirectory {
    static final int LOGICAL = 1024;                              // never changes again

    private record State(String[] machines, BitSet locked) {}

    private final AtomicReference<State> state;

    ShardDirectory(List<String> machines) {
        String[] map = new String[LOGICAL];
        for (int i = 0; i < LOGICAL; i++) map[i] = machines.get(i * machines.size() / LOGICAL);
        state = new AtomicReference<>(new State(map, new BitSet(LOGICAL)));
    }

    static int logicalShard(UUID customerId) {
        long h = customerId.getMostSignificantBits() ^ customerId.getLeastSignificantBits();
        h ^= h >>> 33; h *= 0xff51afd7ed558ccdL; h ^= h >>> 33;   // mix: ids may begin with the time
        return (int) Long.remainderUnsigned(h, LOGICAL);
    }

    String forReading(UUID customerId) { return state.get().machines()[logicalShard(customerId)]; }

    String forWriting(UUID customerId) {
        State now = state.get();
        int shard = logicalShard(customerId);
        if (now.locked().get(shard)) throw new IllegalStateException("shard " + shard + " is being moved, try again");
        return now.machines()[shard];
    }

    /** 1. lock  2. the caller waits until the copy has caught up  3. finishMove */
    void beginMove(int shard) { change(shard, null, true); }

    void finishMove(int shard, String machine) { change(shard, Objects.requireNonNull(machine), false); }

    private void change(int shard, String machine, boolean lock) {
        Objects.checkIndex(shard, LOGICAL);
        state.updateAndGet(old -> {
            String[] machines = old.machines().clone();
            BitSet locked = (BitSet) old.locked().clone();
            if (machine != null) machines[shard] = machine;
            locked.set(shard, lock);
            return new State(machines, locked);
        });
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Reading is the problem | Cache, replicas | Simple |
| One table with old data | Partitions by time | One database remains |
| Writing is the problem | Sharding | Divides the load |
| Company customers, clearly separated | Shard per customer group | Natural boundary |
| Sharding needed, PostgreSQL | Citus or distributed SQL | Do not build it yourself |

## TEXT Level 4: Architect
Sharding is a decision that is practically never reversed. It affects every query, every report, every migration and every backup. So calculate first: a single large machine with fast disks carries more than most companies will ever need.

If you suspect that it will be necessary one day, prepare cheaply: put the customer number into every table and every query, avoid queries across customers, use ids that are unique everywhere. Then the later step is work, but not a rebuild.

Practise failover regularly, during the day, with an announcement. One that has never been practised does not work.

## TEXT A design decision
The booking table has 900 million rows, and nightly jobs take hours. Option one: shard by customer. Option two: partition by month, and archive after two years. Option three: a different database.

Writing is only 80 per second, and 95 percent of the queries concern the last three months. The team chooses option two. The current partitions fit into memory, and deleting old data is now a matter of seconds, since a whole partition is removed. Sharding would have solved a problem that nobody has.

## LIST Common mistakes
- Sharding too early. Effort for ever. First everything else.
- Key by date. All new data on one shard. Hash by customer.
- Number of machines in the formula. Everything moves. Logical shards.
- Reading from the replica directly after writing. Change missing. Primary.
- Replica as a backup. Deletes along. Real backup.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Replication or sharding? | Copy or divide |
| Working | How do you choose the key? | In every query, even |
| Advanced | How do you add a machine? | Logical shards, moving |
| Architect | When do you shard? | Last, figures |

## LIST Remember
- Copies help reading, parts help writing.
- The key decides everything.
- Many logical shards, few machines.
- A replica is not a backup.
- First exhaust everything else.

# Questions

## CODE_OUTPUT MEDIUM
Twenty customers with the numbers 0 to 19 are distributed by `number % machines`. A fifth machine is added to the four. How many customers have to move?
```java
import java.util.stream.IntStream;

public class Main {
    public static void main(String[] args) {
        long moved = IntStream.range(0, 20).filter(id -> id % 4 != id % 5).count();
        System.out.println(moved);
    }
}
```
ANSWER: `16`. Only the numbers 0 to 3 stay where they are. That is 80 percent, although one machine more would only need to take over 20 percent.
WHY: With a cache distributed in this way, 80 percent of the entries would be missing at one stroke, and the database would be flooded. With databases, almost everything would have to be copied. Better: a fixed large number of logical shards, for example 1,024, that are assigned to machines, or consistent hashing. In both cases, only about a fifth moves.

## MULTIPLE_CHOICE HARD
A ticket system is sharded by the month of the show. After the change, 90 percent of the load is on one machine. What is the reason, and which key is better?
OPTIONS:
( ) The machines are of different sizes; the key is right
( ) Months have different lengths; use the week instead
( ) Too few replicas; the key plays no role
(*) Almost everybody buys for the current month; the customer or show id, hashed, distributes evenly
ANSWER: A key that follows time gathers all current activity in one place. Old shards contain data, but have nothing to do.
WHY: Distribute by what is evenly spread and occurs in the queries. If customers look at their own bookings, `customer_id` is suitable. For the seat plan, `show_id` is better, because all seats of one show must be together for the transaction. Both at once is not possible, so one of the two views needs a second, separately maintained copy. A single very popular show can become a hot spot again: there, a queue in front helps, and not sharding.

## SCENARIO MEDIUM
Since read replicas were introduced, customers report: "I changed my address, and then the old one was there again." After reloading, it is right. What is happening, and which solutions are there?
ANSWER: The change goes to the primary, and the following page reads from a replica that has not received it yet. The lag is usually a few milliseconds, but seconds under load.
- Read your own writes: after a change, this user reads from the primary for a few seconds, controlled by a mark in the session.
- More exact: remember the position in the log of the primary (in PostgreSQL the LSN) after writing, and only use a replica that has already reached it.
- Do not read at all: the answer to the change contains the new state, and the page displays this.
- By type of page: own data always from the primary, lists and search from the replica.
- Monitor the lag, and take a replica out if it is more than a few seconds behind.
- Not a good solution: waiting for 500 milliseconds in the browser. It fails precisely when there is a lot going on.
WHY: The guarantee "whoever has written something sees it" is called read-your-writes. Others may see the change a little later without anybody noticing. You only need the strict guarantee for the person who made the change, and that is cheap.

# Subtopic: CAP theorem and consistency

# Lesson

## TEXT Big picture
As soon as data are in more than one place, the question arises: what if the places do not know the same thing? The CAP theorem says that when the connection is broken, you have to choose between a correct answer and any answer at all. That is right, but it is only the beginning. Interruptions are rare, and in everyday life it is about something else: how long do I wait for certainty, and which kind of deviation do my users notice? This lesson explains the theorem without the usual misunderstandings, shows the levels between "always exact" and "exact at some point", and gives you a way of making the decision for each type of data instead of for the entire system.

## TEXT Level 1: Basics
Two friends run a cinema box office in two towns and share one hall. For each sale, they telephone each other. Then the line breaks down. A customer wants the last seat.

Option one: "Sorry, I cannot sell anything at the moment." Annoying, but no seat is sold twice. Option two: sell, and hope that the other one is not doing the same. Convenient, but perhaps two people will be standing in front of the same seat later.

There is no third option as long as the line is down. And as long as it works, the telephone call still takes time with every sale.

## TABLE Key terms
| Term | Meaning | Example |
| Consistency (C) | Everybody sees the latest state | After writing, everywhere |
| Availability (A) | Every node answers | Also without contact |
| Partition (P) | Nodes cannot reach each other | Cable, switch |
| Eventual | Equal at some point | Like counter |
| Read your writes | I see my own changes | Changed address |
| Quorum | Majority agrees | 2 of 3 |
| Conflict | Two changes at the same time | Merge or choose |

## CODE First example
Three copies, and a majority for writing and reading. An old copy does no harm, because the version decides.
```java
import java.util.*;

public class Main {
    record Versioned(String value, long version) {}

    static final class Copy {
        Versioned data = new Versioned("free", 1);
        boolean reachable = true;
    }

    static boolean write(List<Copy> copies, Versioned next, int needed) {
        List<Copy> reachable = copies.stream().filter(c -> c.reachable).toList();
        if (reachable.size() < needed) return false;                  // no majority: refuse
        reachable.forEach(c -> { if (next.version() > c.data.version()) c.data = next; });
        return true;
    }

    static Optional<Versioned> read(List<Copy> copies, int needed) {
        List<Versioned> answers = copies.stream().filter(c -> c.reachable).map(c -> c.data).limit(needed).toList();
        return answers.size() < needed ? Optional.empty()
                : answers.stream().max(Comparator.comparingLong(Versioned::version));
    }

    public static void main(String[] args) {
        List<Copy> copies = List.of(new Copy(), new Copy(), new Copy());
        copies.get(0).reachable = false;
        System.out.println(write(copies, new Versioned("sold", 2), 2));   // true: two of three
        copies.get(0).reachable = true;                                   // is back, with the old state
        System.out.println(read(copies, 2));                              // still "sold", version 2
        copies.get(1).reachable = false;
        copies.get(2).reachable = false;
        System.out.println(read(copies, 2));                              // Optional.empty: better no answer
    }
}
```

## STEPS Level 2: Working knowledge
What the theorem really says:
1. Partitions happen. You cannot choose against P if you have more than one machine.
2. So the choice is only: during the partition, refuse (CP) or answer, possibly with something outdated (AP).
3. Without a partition, you can have both.

The levels, from strict to loose:
4. Linearizable: as if there were only one copy. Expensive, necessary for locks and the last seat.
5. Read your writes: I see what I have changed.
6. Monotonic reads: I never go back in time when reloading.
7. Causal: an answer never appears before the question.
8. Eventual: at some point, everything is equal.

How to decide for each type of data:
9. What does it cost if two people see different things for five seconds?
10. What does it cost if we refuse for five minutes?
11. Can a mistake be corrected afterwards, with an apology and a voucher?

Examples: payment and seats strict. Basket, reviews and number of viewers loose. Your own profile: read your writes.

## DIAGRAM The decision when the connection breaks
Connection broken -> Which data? : ask per type
Which data? -> Last seat : must be exact
Which data? -> Basket : may differ
Last seat -> Refuse : CP
Basket -> Accept : AP
Accept -> Merge : later
Refuse -> Try again : message to the user

## TEXT Level 3: Advanced
The C in CAP is not the C in ACID. In ACID, it means that rules such as foreign keys are obeyed. In CAP, it means linearizable: every read sees the last completed write.

PACELC supplements the everyday case: if there is a partition, choose between A and C, else between latency and consistency. A strict system between Frankfurt and Virginia waits about 90 milliseconds with every write, even if everything is in order.

Labels such as "MongoDB is CP" or "Cassandra is AP" are too coarse. Both can be set per request, and with the default settings, the truth is often in between.

Quorums (R plus W greater than N) guarantee an overlap, but not automatically linearizability. With simultaneous writes or a write that failed halfway, two readers can see different things one after the other. Consensus procedures such as Raft provide the full guarantee: one leader, a common log, a majority confirms. etcd, Consul and Kafka (KRaft) work in this way.

What happens to conflicts in loose systems? Last write wins is simple and quietly throws away data, and clocks are never exactly the same. Version vectors recognise that two changes happened independently, and then the application decides. CRDTs are data types that can always be merged, such as counters or sets, which is how editors for joint work function.

Compensation is a business solution. Airlines deliberately sell more seats than there are, because rebooking is cheaper than empty seats. Before you coordinate everything strictly, ask whether the business already has a way of dealing with mistakes.

## CODE Production example
A counter that every location can increase without asking, and that is still correct after merging: a CRDT.
```java
import java.util.*;

/** Grow and shrink counter. Each location only changes its own entry, so nothing can be lost when merging. */
record SharedCounter(Map<String, Long> added, Map<String, Long> removed) {

    SharedCounter {
        added = Map.copyOf(added);
        removed = Map.copyOf(removed);
    }

    static SharedCounter zero() { return new SharedCounter(Map.of(), Map.of()); }

    SharedCounter add(String location, long amount) {
        if (amount >= 0) return new SharedCounter(plus(added, location, amount), removed);
        return new SharedCounter(added, plus(removed, location, -amount));
    }

    long value() { return sum(added) - sum(removed); }

    /** Order and repetition do not matter: the larger value of each location is always the newer one. */
    SharedCounter merge(SharedCounter other) {
        return new SharedCounter(larger(added, other.added), larger(removed, other.removed));
    }

    private static Map<String, Long> plus(Map<String, Long> map, String location, long amount) {
        Map<String, Long> result = new HashMap<>(map);
        result.merge(location, amount, Math::addExact);
        return result;
    }

    private static Map<String, Long> larger(Map<String, Long> a, Map<String, Long> b) {
        Map<String, Long> result = new HashMap<>(a);
        b.forEach((location, count) -> result.merge(location, count, Math::max));
        return result;
    }

    private static long sum(Map<String, Long> map) { return map.values().stream().mapToLong(Long::longValue).sum(); }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Last seat, balance | One leader, transaction | Never twice |
| Own profile | Read your writes | User notices at once |
| Basket on several devices | Merge | Better one too many |
| Number of viewers | Eventual | Nobody counts along |
| Leader, locks, configuration | etcd, Consul | Consensus is finished there |

## TEXT Level 4: Architect
Do not decide for the system, but for each type of data, and together with the business. "Must always be exact" is quickly said. Then ask what a refusal costs, and the answer often changes.

Keep the strict area small. One table for reserved seats in one database is strict, simple and fast. Everything around it may be loose.

Write down the promise to other teams: "Bookings appear in the overview within ten seconds." An unspoken expectation is the most common cause of disputes about eventual consistency.

## TEXT A design decision
The shop is to run in two regions. Can the last seat be sold in both? Option one: a strict database across both regions. Option two: both sell independently, and overbookings are compensated. Option three: each show belongs to one region, and the other one forwards.

Option one costs 90 milliseconds with every booking. Overbooking is not acceptable with numbered seats. The team chooses option three. A cinema is in one place, and most of its customers are nearby. If a region fails, its shows are taken over by the other one, deliberately and with a check.

## LIST Common mistakes
- "We choose CA." Partitions happen anyway. Choose C or A.
- One level for everything. Too slow or wrong. Per type of data.
- Last write wins unnoticed. Lost changes. Versions.
- Trusting clocks. Wrong order. Logical versions.
- Eventual without a time. Dispute. Promise in seconds.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does CAP say? | In a partition: C or A |
| Working | What is read your writes? | Own changes visible |
| Advanced | What does PACELC add? | Latency in everyday life |
| Architect | How consistent must it be? | Per data, cost of error |

## LIST Remember
- The choice only arises during the partition.
- In everyday life, it is latency against certainty.
- Decide per type of data.
- Keep the strict part small.
- Refusing is an answer too.

# Questions

## CODE_OUTPUT HARD
Two locations change the same record at almost the same time. "Last write wins" decides by the clock of the respective server. The clock of server B is two seconds slow. What is printed?
```java
import java.util.*;

public class Main {
    record Change(String text, long realTime, long serverClock) {}

    public static void main(String[] args) {
        Change a = new Change("row 5", 10_000, 10_000);
        Change b = new Change("row 9", 11_000, 11_000 - 2_000);      // later, but the clock is slow
        Change kept = Collections.max(List.of(a, b), Comparator.comparingLong(Change::serverClock));
        System.out.println(kept.text() + " " + (kept.realTime() == 11_000));
    }
}
```
ANSWER: `row 5 false`. The later change from server B is lost, because its time stamp looks older.
WHY: The customer has received a confirmation, and yet their change has disappeared, without any error message. Even with well-adjusted clocks, there is always a difference of milliseconds. Better: a version number that is checked when writing (`WHERE version = ?`), one responsible location per record, or version vectors that recognise a conflict and present it to the application. "Last write wins" is acceptable if the loss does no harm, for example with "last seen at".

## MULTIPLE_CHOICE HARD
A database copies synchronously between Frankfurt and Virginia. No partition for months. Users in Frankfurt nevertheless complain about slow saving. Which statement describes this best?
OPTIONS:
( ) CAP: the system has given up availability
( ) The database is configured incorrectly, as consistency costs nothing without a partition
(*) PACELC: even without a partition, strict consistency costs latency, here a round trip across the Atlantic
( ) It is a case of eventual consistency
ANSWER: Every write waits for the confirmation from the other side, about 90 milliseconds. CAP only speaks about partitions, and PACELC adds the everyday case ("else latency or consistency").
WHY: Ways out: a majority with nearby nodes (for example Frankfurt, Dublin, Paris) and an asynchronous copy to Virginia. Or keep the data in the region in which the customer lives. A page that saves five times one after the other waits five times, so also combine writes.

## SCENARIO MEDIUM
For a new cinema platform, the team says: "Everything must be consistent." You have: seat reservations, payments, reviews, "42 people are looking at this film", customer profile, monthly report. Propose something suitable for each, with a reason.
ANSWER:
- Seat reservation: strict. One database is responsible for each show, with a unique index on show and seat. A seat sold twice is expensive and embarrassing.
- Payment: strict locally, and with the payment provider through idempotency keys and a reconciliation. A transaction across company boundaries does not exist.
- Profile: read your writes. The customer must see their change, and nobody else notices a delay of one second.
- Reviews: eventual, within a minute. Many read, few write, so cache.
- "42 people are looking": eventual and approximate. A rough number is sufficient, and it may be missing.
- Monthly report: a fixed state is important, and not the latest one. Calculate it from a replica or an export with a stated cut-off date.
- Write down the promises, for example "reviews visible after 60 seconds at the latest".
WHY: Only two of six need the expensive guarantee. The question that brings clarity in the meeting: what does it cost if this is wrong for ten seconds, and what does it cost if we refuse during this time?

# Subtopic: Message queues

# Lesson

## TEXT Big picture
A customer clicks on "Buy". The seat has to be reserved immediately. The email, the points, the statistics and the message to the accounting department do not. Whoever does all of this within the request makes the customer wait, and fails if the mail server is on strike. A queue separates "accepted" from "done". It smooths peaks and survives failures of the receiver, but it also brings questions of its own: what if a message arrives twice, in the wrong order, or never? How Kafka and RabbitMQ are used in Spring is covered by other lessons. This one is about the design: when a queue helps, how large it may become, and what a receiver has to be able to do.

## TEXT Level 1: Basics
In a restaurant, the waiter hangs the order on a rail in the kitchen. They do not wait until the food is cooked, but serve the next table. If ten orders arrive at once, they hang there in turn, and the kitchen works through them.

But if more orders arrive all evening than the kitchen can cook, the rail becomes longer and longer. It smooths a rush. It does not make the kitchen faster. And if a slip hangs there that nobody can read, it must not stop all those behind it.

## TABLE Key terms
| Term | Meaning | Example |
| Producer, consumer | Sends, processes | Shop, mail service |
| Backlog, lag | What is still waiting | 12,000 messages |
| Acknowledge | Finished, may go | ack, offset commit |
| At least once | Sometimes twice | Normal case |
| Partition | Ordered part of a topic | By booking id |
| Dead letter | Could not be processed | Own queue |
| Backpressure | Slow down the sender | Limit |

## CODE First example
How long does a peak take to be worked through? This calculation belongs in every design with a queue.
```java
import java.time.Duration;

public class Main {
    record Peak(double arriving, Duration length) {}

    /** consumers: what all of them together manage per second; normal: usual arrivals per second */
    static void explain(Peak peak, double consumers, double normal) {
        double backlog = Math.max(0, (peak.arriving() - consumers) * peak.length().toSeconds());
        if (consumers <= normal) { System.out.println("never catches up"); return; }
        System.out.printf(java.util.Locale.ROOT, "backlog %.0f, last one waits %.0f s, empty after %.0f s%n",
                backlog, backlog / consumers, backlog / (consumers - normal));
    }

    public static void main(String[] args) {
        Peak sale = new Peak(1_000, Duration.ofMinutes(5));
        explain(sale, 200, 50);      // backlog 240000, last one waits 1200 s, empty after 1600 s
        explain(sale, 500, 50);      // backlog 150000, last one waits 300 s, empty after 333 s
        explain(sale, 40, 50);       // never catches up
    }
}
```

## STEPS Level 2: Working knowledge
When?
1. The result is not needed immediately: email, report, thumbnail.
2. The receiver is slower, or not always there.
3. Several receivers are interested in the same event.

When not?
4. The user needs the answer now. Then a queue only makes everything more complicated.

Queue or log?
5. Queue (RabbitMQ, SQS): each message is a task, and gone once it is done. Each one individually confirmed, delayed, repeated.
6. Log (Kafka): events remain for days, several groups read independently, and reading again is possible. Order per partition.

The receiver:
7. Idempotent: carry out the change and remember the message id in the same transaction.
8. Only acknowledge once the work has been done.
9. Distinguish errors: temporary ones are repeated later, permanent ones go straight to the dead letters.

Operation:
10. Alarm by the age of the oldest message, and not only by the number.
11. The dead letters need an owner, a look every day, and a way of sending them again.
12. Limit the length or the lifetime. A reminder for a film that was shown yesterday must not be sent any more.

## DIAGRAM Accepted and done
Shop -> Database : booking and outbox
Database -> Relay : new entries
Relay -> Queue : publish
Queue -> Mail service : at least once
Mail service -> Processed ids : already seen?
Mail service -> Dead letters : after 5 attempts

## TEXT Level 3: Advanced
"Exactly once" does not exist across system boundaries. If the confirmation is lost, nobody knows whether the work was done. What does exist: at least once plus an idempotent receiver, which has the same effect. Kafka transactions provide exactly-once from Kafka to Kafka, but not for an email.

Order costs parallelism. If everything must be in order, only one can work. Usually it only has to be right per booking or per customer: this becomes the key, and thus the partition. Then as many consumers can work in parallel as there are partitions.

If a message fails in an ordered partition, there are only unpleasant options: wait and hold up everybody behind it, skip it and lose the order, or put aside all further messages with the same key. Think about this beforehand.

Repeat with growing intervals, and not in the consumer thread. Topics or queues with a delay are suitable (1 minute, 10 minutes, 1 hour).

The choice of the number of partitions is long-term. If you increase it later, keys end up in different partitions, and the order is disturbed during the transition. So begin generously, for example with 12 or 24.

Since version 4.2, Kafka also offers queues in the true sense: share groups allow more consumers than partitions, and confirm each message individually, without a guaranteed order.

Large contents do not belong in the message. Put the file in object storage and send the reference.

## CODE Production example
A receiver that copes with duplicates, distinguishes errors, and gives up in an orderly manner.
```java
import java.time.Duration;
import java.util.*;

interface Inbox { boolean firstTime(String messageId); }          // INSERT ... ON CONFLICT DO NOTHING, same transaction
interface Transaction { void run(Runnable work); }

record Message(String id, String key, String body, int attempt) {}

class PermanentFailure extends RuntimeException {
    PermanentFailure(String reason) { super(reason); }
}

class Receiver {
    sealed interface Outcome {
        record Done() implements Outcome {}
        record Duplicate() implements Outcome {}
        record RetryAfter(Duration delay) implements Outcome {}
        record DeadLetter(String reason) implements Outcome {}
    }

    private static final List<Duration> DELAYS =
            List.of(Duration.ofSeconds(10), Duration.ofMinutes(1), Duration.ofMinutes(10), Duration.ofHours(1));

    private final Transaction transaction;
    private final Inbox inbox;
    private final java.util.function.Consumer<Message> handler;

    Receiver(Transaction transaction, Inbox inbox, java.util.function.Consumer<Message> handler) {
        this.transaction = transaction; this.inbox = inbox; this.handler = handler;
    }

    /** The caller acknowledges the message in every case and carries out the outcome. */
    Outcome receive(Message message) {
        boolean[] duplicate = new boolean[1];
        try {
            transaction.run(() -> {
                if (inbox.firstTime(message.id())) handler.accept(message);    // both or neither
                else duplicate[0] = true;
            });
            return duplicate[0] ? new Outcome.Duplicate() : new Outcome.Done();
        } catch (PermanentFailure e) {
            return new Outcome.DeadLetter(e.getMessage());                     // repeating would not help
        } catch (RuntimeException e) {
            int index = message.attempt() - 1;                                 // first attempt is 1
            return index < DELAYS.size() ? new Outcome.RetryAfter(DELAYS.get(index))
                    : new Outcome.DeadLetter("gave up after " + message.attempt() + " attempts: " + e.getMessage());
        }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Tasks for workers | RabbitMQ, SQS | Confirmed individually |
| Events for many, reading again | Kafka | Log remains |
| A few thousand tasks per hour | Table with SKIP LOCKED | No new system |
| Delivery in the future | Queue with delay or scheduler | Kafka cannot do this |
| Answer needed immediately | Direct call | A queue does not help |

## TEXT Level 4: Architect
A queue moves the problem from "refused" to "later". That is good if later is acceptable. So agree on how late: "Emails within five minutes, at peak within 30." From this follows the number of consumers.

If the backlog grows permanently, more memory is no solution. Then you need more consumers, less work per message, or a limit at the entrance.

Events are an interface. Whoever publishes them has the same duties as with a REST API: versions, documentation, and no breaking changes without notice.

## TEXT A design decision
Emails should be sent asynchronously, about 3,000 an hour. Option one: Kafka, "because everybody uses it". Option two: RabbitMQ. Option three: a table in the existing PostgreSQL, processed by workers with SKIP LOCKED.

The task is written in the same transaction as the booking, so that nothing can be lost. The load is tiny, and nobody else needs the events. The team chooses option three. It is half a day of work and needs no new operation. When a second team wants to have the bookings as events, the question will be asked again.

## LIST Common mistakes
- Receiver not idempotent. Two emails. Remember ids.
- Acknowledged before the work. Lost on a crash. Afterwards.
- Repeated for ever. One message blocks everything. Dead letters.
- Dead letters nobody looks at. Quiet loss. Owner, alarm.
- Queue in front of something too slow. Backlog without end. Calculate.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a queue good for? | Separate, smooth, survive |
| Working | What about duplicates? | Idempotent, same transaction |
| Advanced | How do you keep the order? | Key, partition, errors |
| Architect | Queue or log? | Tasks or events, operation |

## LIST Remember
- Accepted is not done.
- Everything can arrive twice.
- Order per key, not for all.
- Age says more than number.
- A queue smooths, it does not accelerate.

# Questions

## CODE_OUTPUT MEDIUM
A sale brings 600 messages per second for 10 minutes. The consumers manage 400 per second. Afterwards, 100 per second arrive as usual. How large is the backlog at the end of the sale, and after how many minutes is it gone?
```java
public class Main {
    public static void main(String[] args) {
        int arriving = 600, capacity = 400, normal = 100, seconds = 10 * 60;
        int backlog = (arriving - capacity) * seconds;
        double minutes = backlog / (double) (capacity - normal) / 60;
        System.out.println(backlog + " " + Math.round(minutes * 10) / 10.0);
    }
}
```
ANSWER: `120000 6.7`. 200 per second are left over for 600 seconds. Afterwards, only 300 per second are available for catching up, since 100 new ones keep arriving.
WHY: The last message waits about 5 minutes (120,000 divided by 400). Whether this is acceptable depends on the task: for a receipt yes, for a login code no. This is why different tasks should have different queues, otherwise the code waits behind 120,000 advertising emails. If the capacity is not above the normal load, a backlog never disappears again.

## MULTIPLE_CHOICE MEDIUM
A Kafka topic has 6 partitions. Because of a backlog, a consumer group is increased from 6 to 12 consumers. What happens?
OPTIONS:
( ) The throughput doubles
( ) Each partition is read by two consumers
(*) Six consumers have nothing to do, and the throughput stays the same
( ) Kafka automatically creates six further partitions
ANSWER: Within a normal consumer group, each partition is read by exactly one consumer. The number of partitions is the upper limit.
WHY: What helps: more work in parallel within one consumer (with care about the order and the offsets), making the processing itself faster, for example by writing in batches, or more partitions. The latter changes the assignment of keys, so that the order per key is disturbed for a short time. Share groups (Kafka 4.2 and later) allow more consumers than partitions, but do not guarantee any order.

## SCENARIO HARD
The events `created`, `paid` and `cancelled` of a booking arrive at the accounting service. Sometimes it processes `cancelled` before `paid`, and books incorrectly. There are 12 partitions, 12 consumers, and a repeat topic for errors. How does this happen, and what do you do?
ANSWER: There are several possible causes, so check them in turn.
- Which key is used for sending? Without one, or with the event id, the three events are in different partitions. Correct: the booking id as the key.
- Does the producer send in the right order? If two services publish, or an outbox is read in parallel, the order is already wrong at the start.
- The repeat topic: `paid` fails and is repeated a minute later. `cancelled` overtakes it in the meantime. This is the most probable cause if it only happens sometimes.
- Remedy for this: remember for which bookings something is in the repeat topic, and send all following events of the same booking there too.
- More robust: do not depend on the order. Each event carries a sequence number per booking. The receiver ignores older ones, and puts aside those that are too early until the missing one has arrived.
- Or send the entire state instead of the change: "booking 7, version 3, cancelled, paid 25.00". Then the highest version is sufficient.
- Correct the wrong bookings: read the topic again from the time of the error, since Kafka has kept it.
WHY: Order in distributed systems holds only per partition and only as long as nothing is repeated. A receiver that recognises the order itself copes with all of these cases.
