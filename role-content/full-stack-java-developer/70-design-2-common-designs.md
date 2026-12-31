# Topic: System Design

# Subtopic: Common designs

# Lesson

## TEXT Big picture
Certain tasks come up again and again in interviews: shorten links, send messages, notify millions of people. They are not popular because you will build exactly that, but because each of them contains a typical difficulty. The link shortener is about extremely many reads and unique keys. The chat is about open connections and order. The notification service is about unreliable partners and not annoying anybody. Whoever has understood these three recognises the same difficulties in completely different systems: a ticket number is a short link, a live seating plan is a chat. This lesson shows the common method and a map of which task contains which difficulty. The three subtopics work through them in full.

## TEXT Level 1: Basics
Chess players do not learn every game by heart. They learn patterns: this position is an attack on the king, that one an endgame with pawns. In a new game, they recognise the pattern and know what matters.

That is how it is with designs. "Build something like a news feed" sounds new. But whoever recognises "one writes, very many read, and everybody sees something different" already knows the two solutions and their price.

## TABLE Key terms
| Term | Meaning | Example |
| Read-heavy | Far more reads than writes | Links, catalogue |
| Write-heavy | Far more writes | Measured values, clicks |
| Fan-out | One event, many receivers | Message to a group |
| Hot spot | Everybody wants the same thing | Festival ticket |
| Hot path | What must be fast | Redirect |
| Cold path | What can happen later | Count, evaluate |

## CODE First example
Fan-out in figures: prepare when writing, or put together when reading? The same calculation decides about feeds, groups and notifications.
```java
import java.util.*;

public class Main {
    record Account(String name, long followers, double postsPerDay, double followerReadsPerDay) {}

    /** Prepared for each follower when writing: one entry per follower. */
    static double writesPerDay(Account a) { return a.followers() * a.postsPerDay(); }

    /** Put together when reading: each follower fetches the posts of this account. */
    static double readsPerDay(Account a) { return a.followers() * a.followerReadsPerDay(); }

    public static void main(String[] args) {
        for (Account a : List.of(new Account("ada", 200, 2, 10), new Account("star", 50_000_000, 20, 10))) {
            boolean prepare = writesPerDay(a) < readsPerDay(a) && a.followers() < 100_000;
            System.out.printf(Locale.ROOT, "%s: %,.0f writes or %,.0f reads -> %s%n",
                    a.name(), writesPerDay(a), readsPerDay(a), prepare ? "when writing" : "when reading");
        }
    }
}
// ada: 400 writes or 2,000 reads -> when writing
// star: 1,000,000,000 writes or 500,000,000 reads -> when reading
```

## STEPS Level 2: Working knowledge
The same nine questions for each design:
1. What are the three most important functions?
2. How many reads and writes per second, and what is their ratio?
3. How large is an entry, how much is that after five years?
4. What must be fast, and what may happen later? Separate the two.
5. Which key do I use for access? This decides on the store.
6. Where does everybody want the same thing at once?
7. What must be unique, what must be in order?
8. What happens if something arrives twice, or not at all?
9. How is it abused?

Which difficulty is contained in which task:
10. Link shortener, file store, catalogue: many reads, unique keys, caching.
11. Chat, live scores, collaborative editing: open connections, order, presence.
12. Notifications, payments, imports: unreliable partners, repeating, no duplicates.
13. News feed: fan-out.
14. Ticket sale, flash sale: a hot spot, exactness.
15. Search suggestions, statistics: prepared answers, approximate figures.

## DIAGRAM Fast path and slow path
Request -> Service : hot path
Service -> Cache : most answers
Service -> Database : the rest
Service -> Queue : event
Queue -> Workers : cold path
Workers -> Statistics : minutes later
Workers -> External partners : repeat, limit

## TEXT Level 3: Advanced
Almost every large system divides itself into a hot and a cold path. The hot one does only what is absolutely necessary, from memory, with short time limits. The cold one does the rest from a queue. If you look at a design and cannot say which box belongs to which path, something is still unclear.

Three ways for unique ids. The database counts: simple, sortable, but guessable, and one place for all. Random (UUIDv4): anywhere, but large, and unfavourable for indexes. Time plus random (UUIDv7) or time plus machine plus counter (Snowflake): anywhere and roughly sorted.

Approximate answers save enormous amounts. HyperLogLog counts different visitors with about one percent error in 12 kB, no matter how many there are. A Bloom filter says "certainly not there" with ten bits per entry. Ask whether anybody needs the exact number.

Push or fetch? If something rarely changes and many are waiting, push. If something constantly changes, but is seldom looked at, fetch. With accounts of very different sizes, mix: push for small ones, fetch for the few very large ones.

A lock over a network is only a reservation with an expiry time. If the holder pauses for longer, there are two. So the store must also check a rising number (fencing token). For seats, a unique index is simpler and safer than any lock.

## CODE Production example
Unique, time-sorted ids on every machine without asking anybody. A clock that goes backwards must not lead to duplicates.
```java
import java.util.function.LongSupplier;

/** 41 bits milliseconds, 10 bits machine, 12 bits counter: 4,096 ids per millisecond and machine for 69 years. */
final class IdGenerator {
    static final long EPOCH = 1_767_225_600_000L;                 // 2026-01-01T00:00:00Z
    private final long machine;
    private final LongSupplier clock;
    private long last = -1;
    private long counter;

    IdGenerator(int machine, LongSupplier clock) {
        if (machine < 0 || machine > 1023) throw new IllegalArgumentException("machine 0 to 1023");
        this.machine = machine;
        this.clock = clock;
    }

    synchronized long next() {
        long now = clock.getAsLong() - EPOCH;
        if (now > last) {
            last = now;
            counter = 0;
        } else if (last - now > 5_000) {
            throw new IllegalStateException("clock went back " + (last - now) + " ms");
        } else if (++counter > 4095) {                            // full, or the clock is a little behind
            last++;                                               // borrow from the next millisecond
            counter = 0;
        }
        return last << 22 | machine << 12 | counter;
    }

    static java.time.Instant timeOf(long id) { return java.time.Instant.ofEpochMilli((id >>> 22) + EPOCH); }
}
```

## TABLE Which subtopic answers which question
| Question | Subtopic | Keyword |
| Billions of keys, many reads? | URL shortener | Key, cache, redirect |
| Everybody online at once? | Chat application | Connections, order |
| Partners that fail? | Notification service | Queue, once only |
| Too many requests? | Rate limiting | Bucket, window |
| Several regions? | Geographic distribution | Home region |

## TEXT Level 4: Architect
Buy before you build. Sending notifications, chat, short links: for all of these there are finished services. Building your own is worthwhile if it is what sets you apart from the competition, or if the costs or data protection demand it.

In an interview, nobody expects the design of a company with a billion users to be right. They want to see how you deal with uncertainty: make assumptions and say so, calculate, compare two ways, choose one, and name its weaknesses.

Beware of designs learned by heart. The first question with a changed condition exposes them.

## TEXT A design decision
The product department wants a news feed: "Friends have booked." Option one: put together when reading. Option two: a prepared list per customer. Option three: mixed.

On average, customers have 30 friends, at most 500. There are no stars with millions of followers. A query over 30 friends with a good index takes 5 milliseconds. The team chooses option one. It has no copies that could become outdated, and if somebody deletes a booking, it is gone everywhere. The limit at which option two pays off is written down.

## LIST Common mistakes
- Solution learned by heart. Does not fit. First the difficulty.
- Everything in the hot path. Slow. Separate.
- Exact figures nobody needs. Expensive. Approximate.
- Abuse forgotten. Spam, costs. Question nine.
- Building what can be bought. Ties up people. Compare.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you proceed? | Functions, figures, sketch |
| Working | What is on the hot path? | Only the necessary |
| Advanced | Push or fetch? | Ratio, large accounts |
| Architect | Build or buy? | What sets us apart |

## LIST Remember
- Recognise the difficulty, not the name.
- Hot path short, cold path patient.
- The key for access decides on the store.
- Ask how it is abused.
- Say assumptions aloud.

# Subtopic: Common designs › URL shortener

# Lesson

## TEXT Big picture
A long address becomes a short one, and whoever calls it is redirected. Hardly any other task is so quickly explained, and so rich in decisions. How are keys created that are short, unique, and perhaps not guessable? How do you answer 50,000 redirects per second in a few milliseconds? How do you count clicks without slowing down the redirect? And what do you do when criminals use the service to disguise their links? The cinema needs this too: on posters, in text messages and in QR codes. This lesson works through the design completely, from the estimate to operation, and gives you a pattern for everything that is written once and read very often.

## TEXT Level 1: Basics
Think of a cloakroom. You hand in a large coat and get a small tag with a number. Whoever shows the tag gets the coat. Nobody has to describe the coat.

Three things matter. No number may be given out twice. Finding it must be quick, even with a million coats. And if the numbers simply count upwards, somebody can try out number 418, because they have 417. With coats, that is a problem. With some links, too.

## TABLE Key terms
| Term | Meaning | Example |
| Short code | The key | x7Kp2Qa |
| Base62 | Digits and letters | 0-9, a-z, A-Z |
| Collision | Same code twice | With random values |
| 301, 302 | Permanent, temporary | Redirect |
| Alias | Chosen by the user | /festival |
| Block | Reserved range of numbers | 1,000 at once |

## CODE First example
From a number to a short code and back. Seven characters are enough for 3.5 trillion links.
```java
final class Base62 {
    private static final String DIGITS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    static String encode(long number) {
        if (number < 0) throw new IllegalArgumentException("negative");
        StringBuilder text = new StringBuilder();
        do {
            text.append(DIGITS.charAt((int) (number % 62)));
            number /= 62;
        } while (number > 0);
        return text.reverse().toString();
    }

    static long decode(String text) {
        if (text.isEmpty()) throw new IllegalArgumentException("empty");
        long number = 0;
        for (char c : text.toCharArray()) {
            int digit = DIGITS.indexOf(c);
            if (digit < 0) throw new IllegalArgumentException("not allowed: " + c);
            number = Math.addExact(Math.multiplyExact(number, 62L), digit);
        }
        return number;
    }
}
```

## STEPS Level 2: Working knowledge
Requirements and estimate:
1. Functions: shorten, redirect, count clicks. Optional: own alias, expiry date.
2. 100 million new links a month are 40 per second, with 100 clicks each 4,000 redirects per second, at peak 20,000 and more.
3. 500 bytes per link: 50 GB a month, 3 TB in five years.

Interface:
4. POST /links with the long address, answer 201 with the code.
5. GET /x7Kp2Qa answers with 302 and the header Location.

Store:
6. Access is only by code. A key-value store fits, and PostgreSQL with a primary key on the code is also enough for a long time.

Code:
7. A number from a counter, taken in blocks by every instance, scrambled and written in Base62. Unique without checking.
8. Alternatively random with a unique index, and in the event of a collision, try again.

Redirecting:
9. CDN or memory first, then Redis, then the database. Links almost never change, so the hit rate is very high.
10. Also remember unknown codes briefly, because of those who try things out.

Counting:
11. Send an event to a queue, and never write to the database during the redirect.

## DIAGRAM Redirecting and counting
Browser -> Load balancer : GET code
Load balancer -> Redirect service : any instance
Redirect service -> Cache : most hits
Redirect service -> Database : on a miss
Redirect service -> Queue : click event
Queue -> Counter : collect per minute
Counter -> Statistics : one write

## TEXT Level 3: Advanced
301 or 302? With 301 the browser remembers the target, perhaps for ever. This saves requests, but clicks are not counted any more, and a changed target does not reach people. 302, with Cache-Control: private and a short time if required, keeps control. Services with statistics therefore use 302 or 307.

Why not simply the first seven characters of a hash of the address? Two addresses may have the same beginning, and after a few million links, this really happens because of the birthday paradox: with 3.5 trillion possibilities, the first collision is to be expected after about two million links. So a check is necessary anyway.

Counters are guessable. Whoever sees x7Kp2Qa and x7Kp2Qb can read all links one after the other. Scrambling with a multiplication modulo the number of codes is reversible, unique and looks random. It is not encryption. For confidential links, use at least 128 bits of real randomness and an access check at the target.

Blocks: an instance fetches the numbers 5,000 to 5,999 from the database in one step, and gives them out from memory. If it crashes, a few numbers are lost. This does no harm, because gaps do not matter.

Should the same long address get the same code? Then you need an index by the hash of the address, and different customers share statistics. Usually the answer is no.

Abuse is the real operational problem: check targets against lists of dangerous sites when creating and again later, limit the number per account, offer a preview page, and be able to block a link within seconds, in all caches too.

## CODE Production example
Unique codes that do not look like a counter. Numbers come in blocks, so the database is asked only once per thousand links.
```java
import java.math.BigInteger;
import java.util.function.LongUnaryOperator;

final class CodeFactory {
    static final long CODES = 62L * 62 * 62 * 62 * 62 * 62 * 62;       // 3,521,614,606,208
    private static final BigInteger N = BigInteger.valueOf(CODES);
    private static final BigInteger FACTOR = BigInteger.valueOf(2_654_435_761_987L);   // no common divisor with 62
    private static final BigInteger BACK = FACTOR.modInverse(N);
    private static final long SHIFT = 1_234_567_890_123L;

    private final LongUnaryOperator reserveBlock;                      // size -> first number of the block
    private final int blockSize;
    private long next;
    private long end;

    CodeFactory(LongUnaryOperator reserveBlock, int blockSize) {
        this.reserveBlock = reserveBlock;
        this.blockSize = blockSize;
    }

    synchronized String nextCode() {
        if (next == end) {
            next = reserveBlock.applyAsLong(blockSize);                // UPDATE counter SET value = value + ? RETURNING ...
            end = next + blockSize;
        }
        return codeFor(next++);
    }

    static String codeFor(long number) {
        if (number < 0 || number >= CODES) throw new IllegalArgumentException("no codes left");
        long mixed = BigInteger.valueOf(number).multiply(FACTOR).add(BigInteger.valueOf(SHIFT)).mod(N).longValueExact();
        String code = Base62.encode(mixed);
        return "0".repeat(7 - code.length()) + code;
    }

    static long numberFor(String code) {
        return BigInteger.valueOf(Base62.decode(code) - SHIFT).multiply(BACK).mod(N).longValueExact();
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Many instances, no collisions | Counter in blocks | Unique without checking |
| Small service | Random and a unique index | Simplest |
| Statistics important | 302 | Every click arrives |
| Address moves for good | 301 | Browser remembers |
| Confidential target | Long random value and login | A short code is no secret |

## TEXT Level 4: Architect
The hot path is a single lookup. Resist every wish to add something there: evaluating the device, asking a second service, inserting advertising. Each of these belongs in the event or in the target page.

Links live for a long time. A poster hangs for two years, a QR code is printed on a million cups. The domain and the service must exist for longer than the project. Clarify who pays for it in ten years.

Availability is more important here than consistency: a new link that only works everywhere after one second disturbs nobody. A redirect that does not work disturbs everybody.

## TEXT A design decision
For counting clicks, there are three proposals. Option one: increase a counter in the database with each click. Option two: an event per click into Kafka, evaluated every minute. Option three: count in the memory of each instance, and write every ten seconds.

Option one makes a popular link a hot row. The marketing department wants to know countries and times, not only a number. The team chooses option two. If only the number had been needed, option three would have been enough, with the loss of up to ten seconds in a crash.

## LIST Common mistakes
- Hash cut off, without a check. Two targets, one code. Unique index.
- 301 with statistics. Clicks missing. 302.
- Counting in the redirect. Slow, hot row. Event.
- Codes one after the other. Can be read out. Scramble.
- No blocking. Used for phishing. Check, switch off.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How long must the code be? | 62 to the power of 7 |
| Working | How do you create unique codes? | Counter, blocks, index |
| Advanced | 301 or 302? | Memory of the browser |
| Architect | What is difficult in operation? | Abuse, lifetime |

## LIST Remember
- Written once, read a thousand times.
- One lookup on the hot path.
- Count later.
- Short is not secret.
- Being reachable is more important than being current.

# Questions

## CODE_OUTPUT MEDIUM
A number is written in base 62, with the digits 0-9, a-z, A-Z. What is printed?
```java
public class Main {
    static final String DIGITS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    static String encode(long number) {
        String text = "";
        do {
            text = DIGITS.charAt((int) (number % 62)) + text;
            number /= 62;
        } while (number > 0);
        return text;
    }

    public static void main(String[] args) {
        System.out.println(encode(61) + " " + encode(62) + " " + encode(125));
    }
}
```
ANSWER: `Z 10 21`. 61 is the last single digit. 62 is "one times 62 plus zero". 125 is 2 times 62 plus 1.
WHY: It is the same as with decimal numbers, only with 62 digits instead of 10. Each additional character multiplies the number of codes by 62: with 6 characters there are 56.8 billion, with 7 there are 3.5 trillion. For codes that people have to type in, leave out characters that are easily confused (0 and O, 1, l and I).

## MULTIPLE_CHOICE MEDIUM
Your shortener answers with `301 Moved Permanently`. After a week, a customer changes the target of a link. Some visitors still end up at the old target. Why?
OPTIONS:
( ) The DNS entry has not expired yet
(*) Their browser has stored the redirect and no longer asks your service at all
( ) The database replica is behind
( ) 301 is only valid for one visitor at a time
ANSWER: 301 means permanent, and browsers may remember this without an end date.
WHY: You also no longer count the clicks of these visitors. Therefore 302 or 307 is suitable if targets can change or statistics matter. If you want to save requests nevertheless, state explicitly how long: `Cache-Control: private, max-age=60`. A 301 that has already been delivered can practically not be taken back.

## THEORY MEDIUM
Compare two ways of generating short codes: random with a check, and a counter written in base 62.
ANSWER: Random: generate, insert with a unique index, try again if there is a collision. Simple, no shared counter, not guessable. The fuller the space, the more frequent the collisions. Counter: every number exists only once, so no check and no second attempt. But all instances need a shared source, and the codes can be guessed.
WHY: Both disadvantages of the counter can be solved: instances fetch blocks of 1,000 numbers, and a reversible scrambling makes neighbouring numbers look different. With the random way, calculate the occupancy: with 7 characters and one billion links, 0.03 percent of the attempts hit an existing code, which is harmless. For small services, random is therefore the better choice, because it is less work.

## MULTIPLE_CHOICE HARD
The code is formed from the first 7 characters of a hash (base 62, about 3.5 trillion possibilities), without a check. After roughly how many links is a first collision to be expected?
OPTIONS:
( ) After about 3.5 trillion
( ) After about 1.7 trillion, that is, half
(*) After about 2 million
( ) Never, since a hash is unique
ANSWER: According to the birthday paradox, roughly the square root of the number of possibilities is decisive: about 1.9 million, multiplied by 1.25 for the expected value.
WHY: Every new link can collide with **every** existing one, and the number of pairs grows with the square. A collision means here that somebody lands on a stranger's page. So a unique index and a second attempt are necessary, for example with a changed input. The same estimate tells you whether a random id is long enough: with 122 bits (UUIDv4), it would take around 2.7 quintillion ids (27 with 17 zeros), so nobody needs to check there.

## CODING MEDIUM
Write a class that collects clicks per code in memory. `click(code)` is called by many threads and must be very fast. `drain()` returns the counts since the last call and starts again at zero, without losing a click.
ANSWER: A `ConcurrentHashMap` with a number per code. `merge` adds atomically, and `drain` removes each entry atomically with `remove`, which returns the value at the same time.
WHY: The trap is reading and then deleting in two steps: clicks in between would be lost. A `LongAdder` would be faster for a single very hot code, but `sumThenReset` is not exact with simultaneous access, and removing the entry would lose clicks from threads that are still holding it. If the program crashes, the clicks since the last `drain` are missing, which is acceptable for statistics, but not for billing.
EXAMPLE:
```java
import java.util.*;
import java.util.concurrent.*;

class ClickBuffer {
    private final ConcurrentMap<String, Long> clicks = new ConcurrentHashMap<>();

    void click(String code) { clicks.merge(code, 1L, Long::sum); }

    Map<String, Long> drain() {
        Map<String, Long> result = new HashMap<>();
        for (String code : clicks.keySet()) {
            Long count = clicks.remove(code);          // atomic: a later click starts a new entry
            if (count != null) result.put(code, count);
        }
        return result;
    }
}
// every 10 seconds: UPDATE links SET clicks = clicks + ? WHERE code = ?   (as a batch)
```

## SCENARIO MEDIUM
A football club with 40 million followers posts one of your short links. Within one minute, the number of redirects rises from 4,000 to 90,000 per second, almost all for this one code. What becomes the bottleneck, and what helps?
ANSWER: It is a hot key. Dividing by code does not help, since all requests hit the same part.
- The Redis node with this key: around 100,000 commands per second are its limit. So keep the hottest codes for a few seconds in the memory of every instance (Caffeine, 10 seconds). Redis then only gets one request per instance and ten seconds.
- Even better, in front of it: the CDN answers the redirect if the answer has `Cache-Control: public, max-age=10`. Then almost nothing arrives. Clicks are counted from the logs of the CDN.
- Counting: only an event per click, combined per instance and second. Otherwise the queue becomes the next bottleneck, because all events with the same key are in one partition.
- The database must notice nothing of it. Secure this with single flight, in case the entry expires.
- Autoscaling comes too late for a jump within a minute. So keep a reserve, and practise the case with a load test on a single code.
- Do not forget the target: tell the club's website what is coming.
WHY: Load tests with evenly distributed codes do not show this problem. Real popularity is extremely uneven.

## SCENARIO HARD
The security department reports: your short links are used in phishing emails, and two large mail providers now block your whole domain. What do you do immediately and permanently?
ANSWER: The good name of the domain is the actual capital of a shortener.
- Immediately: block the reported links, and also clear them from the CDN and the caches. Show an information page (with status 410 or 451) instead of redirecting.
- Find related ones: same account, same target domain, same IP range, same period.
- Contact the mail providers through their forms, with a description of the measures.
- When creating: check the target against services such as Google Safe Browsing, do not permit links to other shorteners, limit the number per account, require a login or a delay for new accounts.
- Afterwards too: many targets only become dangerous later. So check again regularly, and particularly when a link suddenly becomes popular.
- Offer an address for reports, with a reaction within hours.
- Separate the domains: your own company links on a domain on which strangers cannot create anything.
- Measure: number of reports, time until blocking.
WHY: This question is often missing from designs, and in practice it is what services of this kind fail at. Ask about every design: how would I abuse it?

# Subtopic: Common designs › Chat application

# Lesson

## TEXT Big picture
A message should appear on the other phone within a fraction of a second, in the right order, exactly once, even if the train is just entering a tunnel. This is the task, and it differs fundamentally from a shop: the server must be able to report by itself, and for this it keeps a connection open to every user. Hundreds of thousands of open connections, users on different servers, devices that are offline for days, groups with thousands of members. This lesson builds the design step by step, and shows a principle that simplifies almost everything: the message is first stored with a number, and only then delivered. The delivery may fail, because every device can ask for what it is missing.

## TEXT Level 1: Basics
Imagine a village with a post office. Each letter to a family gets a number: 1, 2, 3. The post office files a copy and sends a boy on a bicycle.

If the boy is ill or nobody is at home, nothing is lost. When the family comes back from holiday, they say: "We have everything up to number 17." The post office hands over 18 to 25. If letter 20 arrives without 19, they notice it immediately and ask.

The boy makes it quick. The numbers and the copies make it reliable. Most mistakes come from relying on the boy.

## TABLE Key terms
| Term | Meaning | Example |
| WebSocket | Open connection in both directions | wss://chat.example |
| Gateway | Server that holds the connections | 100,000 each |
| Sequence number | Position in a conversation | 18 |
| Catching up | Fetch what is missing | after=17 |
| Client id | Id given by the sender's device | Against duplicates |
| Presence | Online, last seen | Expires by itself |
| Fan-out | Distribute to all members | Group |

## CODE First example
The messages between device and server. Three numbers are enough: the id of the device, the position in the conversation, and how far somebody has read.
```json
[
  { "from": "phone",  "type": "send", "conversation": "c42", "clientId": "a1b2", "text": "8 pm?" },
  { "from": "server", "type": "accepted", "clientId": "a1b2", "conversation": "c42", "seq": 18 },
  { "from": "server", "type": "message", "conversation": "c42", "seq": 18, "sender": "ada", "text": "8 pm?" },
  { "from": "phone",  "type": "read", "conversation": "c42", "upTo": 18 },
  { "from": "phone",  "type": "catchUp", "conversation": "c42", "after": 15 }
]
```

## STEPS Level 2: Working knowledge
The way of a message:
1. The device creates a client id, displays the message as "is being sent", and sends it to its gateway.
2. The chat service checks: is this person a member?
3. It assigns the next number in the conversation, and stores it. Only now does it confirm.
4. It publishes an event. Every gateway with a member online passes it on.
5. Members without a connection get a push notification.
6. When reconnecting, the device says up to where it has everything, and gets the rest.

Estimate:
7. 10 million users, 10 percent at the same time: one million connections, that is 10 to 20 gateways.
8. 40 messages per user and day are about 5,000 per second, at peak 20,000.

Store:
9. Key: conversation, then number. So the last 50 are next to each other.
10. PostgreSQL with partitions carries this for a long time, later Cassandra or ScyllaDB.
11. Pictures go directly to object storage, and the message only contains the reference.

Presence:
12. Heartbeat every 30 seconds, entry in Redis with an expiry time of 60. Only tell those who are looking at the conversation.

## DIAGRAM The way of a message
Phone A -> Gateway 1 : send
Gateway 1 -> Chat service : check membership
Chat service -> Store : number and save
Chat service -> Broker : event
Broker -> Gateway 2 : member is here
Gateway 2 -> Phone B : deliver
Broker -> Push service : member is offline

## TEXT Level 3: Advanced
Order: the time of the device is unusable, since clocks are wrong. A global order is not needed by anybody and would be expensive. What matters is the order per conversation, and for that a counter per conversation is enough, which is increased in the same transaction as the insertion. A unique index on conversation, sender and client id prevents duplicates.

How do gateways learn of messages? Either a directory (user 7 is at gateway 12) and direct delivery, or each gateway subscribes to the channels of its users. Redis Pub/Sub is enough for this, although it may lose messages, because devices can detect gaps and catch up.

Large groups: with 20 members, delivery to each is no problem. With 100,000, one "hello" would be 100,000 deliveries. There, devices only learn that there is something new, and fetch it when somebody opens the conversation. Read receipts are dropped, too.

Delivering new versions: if a gateway with 100,000 connections restarts, all of them return at the same moment. So close them gradually over several minutes, and let devices wait for a random time before reconnecting.

End-to-end encryption means: the server only sees unreadable content. Then there is no search on the server, no spam check of the content, and every new device needs keys. Do not build this yourself. The Signal protocol and MLS (RFC 9420) exist.

Several devices per person: each has its own position up to which it has everything. "Read" applies to all of them together.

## CODE Production example
The heart of the matter: a conversation that assigns numbers, recognises duplicates and delivers what is missing. On the device, a counterpart that notices gaps.
```java
import java.util.*;

record ChatMessage(long seq, String sender, String clientId, String text) {}

/** In reality a table: primary key (conversation, seq), unique (conversation, sender, client_id). */
class Conversation {
    private final List<ChatMessage> messages = new ArrayList<>();
    private final Map<List<String>, ChatMessage> byClientId = new HashMap<>();

    synchronized ChatMessage append(String sender, String clientId, String text) {
        return byClientId.computeIfAbsent(List.of(sender, clientId), id -> {      // a repeat gets the same answer
            ChatMessage message = new ChatMessage(messages.size() + 1L, sender, clientId, text);
            messages.add(message);
            return message;
        });
    }

    synchronized List<ChatMessage> after(long seq, int limit) {
        int from = (int) Math.min(Math.max(seq, 0), messages.size());
        return List.copyOf(messages.subList(from, Math.min(messages.size(), from + limit)));
    }
}

/** On the device: shows messages without gaps and without duplicates. */
class Timeline {
    private final SortedMap<Long, ChatMessage> early = new TreeMap<>();
    private final List<ChatMessage> shown = new ArrayList<>();

    /** Returns the number after which the device has to ask the server, or empty if nothing is missing. */
    OptionalLong receive(ChatMessage message) {
        if (message.seq() > lastSeq()) early.put(message.seq(), message);        // older ones are duplicates
        while (!early.isEmpty() && early.firstKey() == lastSeq() + 1) shown.add(early.remove(early.firstKey()));
        return early.isEmpty() ? OptionalLong.empty() : OptionalLong.of(lastSeq());
    }

    long lastSeq() { return shown.isEmpty() ? 0 : shown.getLast().seq(); }

    List<ChatMessage> shown() { return List.copyOf(shown); }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Chat, both directions | WebSocket | One connection |
| Only news from the server | Server-sent events | Simpler, plain HTTP |
| Small groups | Deliver to everybody | Fast |
| Channels with thousands | Notify, fetch on opening | Less load |
| Chat as an extra in the shop | Buy a service | Not your core |

## TEXT Level 4: Architect
Separate gateways and chat service. Gateways hold connections, know nothing about the business, and are rarely delivered. The service changes every week, and may be restarted at any time without disconnecting anybody.

Think about the law and about people early on: how long is what kept, how is it deleted, who may look at reported messages, how does somebody block another person? Adding this later is painful.

Measure from the user's point of view: time from sending on one device to being displayed on the other, and the share of messages that only arrived by catching up.

## TEXT A design decision
Customers should be able to chat with the cinema's support, about 300 conversations at a time. Option one: a design with gateways, a broker and Cassandra. Option two: WebSocket in the existing Spring application, PostgreSQL, and Redis Pub/Sub between the instances. Option three: asking every three seconds.

Option one solves problems that begin at a hundred thousand users. Option three would be sufficient, but feels sluggish. The team chooses option two. The numbers per conversation and catching up are included from the beginning, as they are what is difficult to add later.

## LIST Common mistakes
- Time of the device as the order. Wrong order. Number per conversation.
- Confirmed before storing. Messages lost. Afterwards.
- Relying on delivery. Gaps after the tunnel. Catch up.
- Presence to everybody. Flood. Only those who are looking.
- Everybody reconnects at once. Overload. Random delay.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why WebSocket? | Server reports by itself |
| Working | How is nothing lost? | Store, number, catch up |
| Advanced | How do you deal with large groups? | Notify, fetch |
| Architect | How do you deliver gateways? | Separate, close gradually |

## LIST Remember
- First store, then deliver.
- Numbers per conversation.
- The device recognises gaps.
- Large groups are fetched.
- Losing a connection is normal.

# Questions

## CODE_OUTPUT MEDIUM
A device receives messages with the numbers 1, 2, 4, 4, 3, 6. It displays only without gaps. What is printed?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        SortedSet<Integer> early = new TreeSet<>();
        List<Integer> shown = new ArrayList<>();
        int next = 1;
        for (int seq : new int[] {1, 2, 4, 4, 3, 6}) {
            if (seq >= next) early.add(seq);
            while (early.remove(next)) shown.add(next++);
        }
        System.out.println(shown + " waiting " + early + " ask after " + (next - 1));
    }
}
```
ANSWER: `[1, 2, 3, 4] waiting [6] ask after 4`. The 4 waits until the 3 arrives. The second 4 has no effect. The 6 waits, as the 5 is missing.
WHY: Because the numbers per conversation have no gaps, the device recognises by itself that something is missing, and asks the server for everything after 4. In this way, delivery over the open connection may be unreliable. If nothing further is received after a lost message, there is no gap to see, so the device additionally asks when reconnecting and from time to time.

## MULTIPLE_CHOICE MEDIUM
How should "is online" be stored for 1 million connected users?
OPTIONS:
( ) A column `online` in the user table, set when connecting and disconnecting
( ) A list in the memory of each gateway, which asks all others when needed
( ) An event in Kafka for each heartbeat, stored for ever
(*) An entry in Redis with an expiry time, renewed by a heartbeat
ANSWER: If a device or a gateway simply disappears, nobody reports "offline". The entry expires by itself.
WHY: With a column in the database, users would remain "online" for ever after a crash, and every change would be a write to the main database. With a heartbeat every 30 seconds, there are about 33,000 writes per second, which is easy for Redis. An inaccuracy of one minute is not a problem. Do not inform all contacts of every change, but only those who have the conversation open at the moment.

## SCENARIO HARD
A company channel has 80,000 members. When the management writes a message, the gateways are overloaded for a minute, and other conversations are stuck too. What do you change?
ANSWER: The cause is the fan-out: one message becomes 80,000 deliveries, plus read receipts and push notifications.
- Treat large channels differently from about 1,000 members on: store the message once, and only inform devices that have the channel open at the moment.
- All others get the number of unread messages when opening the app or with the next regular exchange.
- Drop read receipts per person, or only count them in total.
- Send push notifications via a separate queue with a limit, spread over a few minutes. Only for those who want them.
- Send events once per gateway and not once per member. The gateway distributes them to its connections.
- Separate: large channels have their own queue and workers, so that a private conversation never waits behind them.
- Loading the content: it is the same for everybody, so cache the last page of the channel.
- Test with a load test: one message to 80,000, and measure the time of a private message in the meantime.
WHY: The design for small groups is right for small groups. Systems with very uneven sizes almost always need two ways, and a limit at which they switch over.

# Subtopic: Common designs › Notification service

# Lesson

## TEXT Big picture
"Your film starts in an hour." A simple message, and yet it involves a surprising number of questions. Does the person want this at all? By push, email or text message? In which language? Is it three in the morning where they are? What if the provider for text messages does not answer: has the message been sent or not? And how do you make sure that an advertising campaign to two million people does not delay a login code? This lesson designs a service that all other teams can use. Its difficulties do not lie in the quantity, but in unreliable partners, in the wishes of the receivers and in avoiding duplicates.

## TEXT Level 1: Basics
Think of a post room in a large company. Departments hand in what they want to say and to whom. The post room knows the addresses, knows who prefers letters and who wants calls, and knows that Mrs Berger does not want to be disturbed after 8 pm.

It has an express counter and a counter for brochures. If the courier service is on strike, letters go by another one. And in a book, it writes down what was sent, so that nobody gets the same letter twice.

## TABLE Key terms
| Term | Meaning | Example |
| Channel | Way to the receiver | Push, email, SMS |
| Template | Text with placeholders | reminder.en |
| Preference | What somebody wants | No advertising |
| Quiet hours | Time without disturbance | 22 to 8 |
| Transactional | Belongs to an action | Ticket, code |
| Bounce | Address does not exist | Block it |
| Provider | Delivers | APNs, FCM, email service |

## CODE First example
What other teams hand in: what has happened and to whom, but not how it is to be sent.
```json
{
  "id": "booking-4711-reminder",
  "type": "SHOW_REMINDER",
  "category": "transactional",
  "recipient": "user-7",
  "data": { "film": "Metropolis", "start": "2026-12-30T19:00:00Z", "seats": ["7-1", "7-2"] },
  "sendAt": "2026-12-30T18:00:00Z",
  "expiresAt": "2026-12-30T19:00:00Z"
}
```

## STEPS Level 2: Working knowledge
The way:
1. Accept: check, store, answer 202. The id of the caller prevents duplicates.
2. Decide: which channels, according to type, wishes, quiet hours and existing addresses?
3. Write the text: template in the language of the person, filled with data.
4. Put it in the queue of the channel.
5. Workers send through the provider, with a limit per second.
6. Process feedback: delivered, opened, address invalid.

Priorities:
7. Separate queues and workers: codes for login, messages about bookings, advertising. Never one queue for everything.

Rules:
8. Advertising only with consent, with an unsubscribe link in every email. Transactional messages may be sent without it, but must not contain any advertising.
9. A limit per person: at most so many a day. Combine: "3 new reviews" instead of three messages.
10. Whatever has expired is not sent any more.

Errors:
11. Temporary, for example 429 or 503: later again, with growing intervals.
12. Permanent, for example "device unknown" or "address does not exist": delete the address, and never try again.
13. Unknown, for example a timeout: here lies the difficulty. See level 3.

## DIAGRAM From the event to the phone
Booking service -> Notification service : what, to whom
Notification service -> Preferences : what is wanted?
Notification service -> Urgent queue : codes
Notification service -> Normal queue : bookings
Notification service -> Bulk queue : advertising
Urgent queue -> Provider : push, SMS
Provider -> Feedback : delivered, invalid

## TEXT Level 3: Advanced
Timeout from the provider: was it sent or not? Nobody knows. So for each type, decide what is worse. A login code twice: harmless, so repeat. An advertising text message twice: annoying and expensive, so better not. Some providers accept an idempotency key, and then repeating is safe. Ask about this when choosing one.

Quiet hours are a trap with time zones. "22 to 8" crosses midnight, applies to the place where the person is, and on two nights a year an hour is missing or occurs twice. Calculate with ZonedDateTime, and store the time zone of the person and not the offset.

Large mailings are divided: a job reads the receivers page by page, and creates packages of a thousand. The position is stored, so that it continues after a crash instead of beginning again. Send in waves: first one percent, look at errors and unsubscriptions, then the rest.

Whether emails arrive depends on the reputation of the sender. Since 2024, Gmail and Yahoo have required SPF, DKIM and DMARC and unsubscribing with one click from bulk senders. Send advertising from a different subdomain than tickets, so that complaints about advertising do not drag the tickets into the spam folder. Increase new senders slowly.

Text messages cost money per message, and criminals exploit this: they trigger codes to expensive numbers of their own (SMS pumping). So limit per number, per country and per minute, and set a daily budget.

Personal data: the lock screen can be read by others. Write "Your booking has been changed" and not the details.

## CODE Production example
The decision on whether, when and by which channel to send, as pure logic without any infrastructure. This makes it easy to test.
```java
import java.time.*;
import java.util.*;

enum Channel { PUSH, EMAIL, SMS }
enum Category { SECURITY, TRANSACTIONAL, MARKETING }

record Notice(String id, Category category, List<Channel> preferred, Instant expiresAt) {}

record Recipient(ZoneId zone, LocalTime quietFrom, LocalTime quietTo, Set<Channel> reachable,
                 boolean marketingConsent, int sentToday) {}

sealed interface Decision {
    record Send(Channel channel, Instant at) implements Decision {}
    record Skip(String reason) implements Decision {}
}

final class NotificationPolicy {
    private static final int MARKETING_PER_DAY = 2;

    static Decision decide(Notice notice, Recipient to, Instant now) {
        boolean marketing = notice.category() == Category.MARKETING;
        if (marketing && !to.marketingConsent()) return new Decision.Skip("no consent");
        if (marketing && to.sentToday() >= MARKETING_PER_DAY) return new Decision.Skip("daily limit");

        Optional<Channel> channel = notice.preferred().stream().filter(to.reachable()::contains).findFirst();
        if (channel.isEmpty()) return new Decision.Skip("not reachable");

        Instant at = notice.category() == Category.SECURITY ? now : afterQuietHours(to, now);
        if (!at.isBefore(notice.expiresAt())) return new Decision.Skip("would be too late");
        return new Decision.Send(channel.get(), at);
    }

    static Instant afterQuietHours(Recipient to, Instant now) {
        ZonedDateTime local = now.atZone(to.zone());
        LocalTime time = local.toLocalTime();
        LocalTime from = to.quietFrom(), until = to.quietTo();
        if (from.equals(until)) return now;                                   // no quiet hours
        boolean overMidnight = from.isAfter(until);
        boolean quiet = overMidnight ? !time.isBefore(from) || time.isBefore(until)
                                     : !time.isBefore(from) && time.isBefore(until);
        if (!quiet) return now;
        LocalDate day = overMidnight && !time.isBefore(from) ? local.toLocalDate().plusDays(1) : local.toLocalDate();
        return ZonedDateTime.of(day, until, to.zone()).toInstant();           // also right when the clocks change
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Immediate and important | Push, after that SMS | Quick, second way |
| Ticket, invoice | Email | Can be kept |
| Something to discover later | In the application | Disturbs nobody |
| Several small events | Combine | One message |
| Login code | Own queue, short expiry | Never waits |

## TEXT Level 4: Architect
The service decides on the "how", the other teams only on the "what". Then a provider, a channel or a rule can be changed without 20 teams having to do anything.

Two providers for important channels are worthwhile, but only if the second one is used regularly, for example for five percent. One that has never been used does not work in an emergency.

The most important figure is not how many messages were sent, but how many people switched them off. Every superfluous message costs you the channel for the important ones.

## TEXT A design decision
Marketing wants to write to two million people on Friday at 5 pm. Option one: as fast as possible. Option two: spread over two hours, in waves. Option three: for each person at the time at which they usually open messages.

If everybody taps on the link at the same time, 30,000 people per second arrive in the shop. The team chooses option two. The first wave with one percent shows whether the link and the text are right. The shop scales up beforehand, and the tickets of other customers go through their own queue and notice nothing. Option three is noted for later.

## LIST Common mistakes
- One queue for everything. Code waits behind advertising. Separate.
- Invalid addresses used again. Bad reputation. Delete.
- Server time for quiet hours. Wakes people up. Their time zone.
- No expiry. Reminder after the film. expiresAt.
- SMS without a limit. Expensive abuse. Budget, per number.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which parts does it have? | Accept, decide, send |
| Working | What about errors of the provider? | Temporary, permanent, unknown |
| Advanced | How do you send to two million? | Packages, waves, position |
| Architect | How do you prevent annoyance? | Wishes, limits, combining |

## LIST Remember
- The others say what, you decide how.
- Urgent things have their own way.
- A timeout means: unknown.
- Time of the receiver, not of the server.
- Every superfluous message costs trust.

# Questions

## CODE_OUTPUT HARD
Quiet hours are from 22:00 to 08:00. A reminder is due at 21:30 UTC. When is it sent to the two people, in UTC?
```java
import java.time.*;

public class Main {
    static Instant send(Instant due, String zone) {
        ZonedDateTime local = due.atZone(ZoneId.of(zone));
        int hour = local.getHour();
        if (hour >= 8 && hour < 22) return due;
        LocalDate day = hour >= 22 ? local.toLocalDate().plusDays(1) : local.toLocalDate();
        return day.atTime(8, 0).atZone(local.getZone()).toInstant();
    }

    public static void main(String[] args) {
        Instant due = Instant.parse("2026-12-30T21:30:00Z");
        System.out.println(send(due, "Europe/London"));
        System.out.println(send(due, "Europe/Berlin"));
    }
}
```
ANSWER: London: `2026-12-30T21:30:00Z`, immediately. Berlin: `2026-12-31T07:00:00Z`, since it is already 22:30 there, and 08:00 in Berlin is 07:00 UTC.
WHY: Three things are needed: the time zone of the person, a period that crosses midnight, and the conversion through the zone and not through a fixed offset, because of summer time. If the message has expired by then (a reminder for a film at 23:00), it should not be sent at all, or despite the quiet hours, depending on the type.

## MULTIPLE_CHOICE MEDIUM
Login codes, booking confirmations and advertising go through one queue, sorted by arrival. On Friday, marketing sends 2 million messages. The workers manage 500 per second. How long does somebody wait for their login code if they request it directly afterwards?
OPTIONS:
( ) Not at all, since codes are short
( ) About 40 seconds
(*) More than an hour
( ) About 7 minutes
ANSWER: 2,000,000 divided by 500 is 4,000 seconds, a good 66 minutes. By then the code has long expired.
WHY: Priorities within one queue would help partly, but the limit of the provider is still shared. Better are separate queues with their own workers and their own quota with the provider. Also give codes an expiry time, so that outdated ones are discarded instead of being sent an hour later. More workers alone would not solve it: often the provider limits the rate.

## SCENARIO HARD
Some customers received the same text message three times yesterday. The log shows: the provider answered after 12 seconds, and your time limit is 10 seconds. What happened, and how do you prevent it?
ANSWER: The provider accepted and sent the message, but the answer came too late. Your worker took this as an error and repeated it, twice. A timeout does not mean "not sent" but "unknown".
- Immediately: raise the time limit for this provider above its usual maximum duration, for example to 30 seconds. Set the number of attempts for paid messages to one.
- Permanently: pass an idempotency key with each message, if the provider supports it. Then repeating is harmless.
- Without support: after a timeout, ask for the status first, with your own reference, before sending again.
- Record per message: "attempt begun" before sending and "accepted" after it. If a worker finds "begun" without a result, it does not simply send again.
- Decide per type: repeat codes for login, not advertising.
- Check whether the queue also delivered twice, because the processing took longer than its visibility timeout. This looks the same from the outside.
- Metric: messages per person and type per hour, with an alarm.
WHY: Complete certainty is not possible across a company boundary. You can only choose which error you prefer: perhaps twice or perhaps never. This choice should be made deliberately and per type of message.

# Subtopic: Rate limiting

# Lesson

## TEXT Big picture
A partner has a bug in their program and asks for the programme 400 times a second. A bot tries out passwords. A customer has a script fetch all seats every minute. Without a limit, one of them is enough to slow down everybody else. Rate limiting says how much each one may do in a given time, and refuses the rest quickly and politely. That sounds like a small filter, but raises interesting questions: what is counted, per whom, where, with which method, and what happens if the counter itself fails? This lesson compares the methods, shows a very economical one in detail, and distinguishes a limit per customer from the protection of the whole system against overload.

## TEXT Level 1: Basics
Think of a drinks voucher at a party. Each guest gets a new one every ten minutes, and may collect at most five. Whoever has not drunk anything for an hour can order five at once. After that, they have to wait for ten minutes.

This is fair, permits short bursts, and nobody has to write down when somebody drank something. The barkeeper only needs to know two things: how many vouchers did you last have, and when was that? Everything else can be calculated.

## TABLE Key terms
| Term | Meaning | Example |
| Token bucket | Refills evenly, permits bursts | 10/s, 50 at once |
| Leaky bucket | Drains evenly, smooths | Calls to a partner |
| Fixed window | Count per minute | 0 to 59 |
| Sliding window | The last 60 seconds | More exact |
| Quota | Long-term amount | 100,000 a month |
| Load shedding | Refuse when overloaded | For everybody |
| Retry-After | When to come back | 12 seconds |

## CODE First example
A token bucket without a background thread: what has been refilled in the meantime is calculated with each request.
```java
final class TokenBucket {
    private final double perSecond;
    private final double capacity;
    private double tokens;
    private long lastNanos;

    TokenBucket(double perSecond, double capacity, long nowNanos) {
        this.perSecond = perSecond;
        this.capacity = capacity;
        this.tokens = capacity;                       // full at the beginning
        this.lastNanos = nowNanos;
    }

    synchronized boolean tryTake(long nowNanos) {
        double seconds = Math.max(0, nowNanos - lastNanos) / 1e9;
        tokens = Math.min(capacity, tokens + seconds * perSecond);
        lastNanos = Math.max(lastNanos, nowNanos);
        if (tokens < 1) return false;
        tokens -= 1;
        return true;
    }
}
```

## STEPS Level 2: Working knowledge
Per whom?
1. By account or API key, if somebody is logged in. This is fair and precise.
2. By IP address only for those not logged in. Behind one address there may be an entire university, and an attacker has thousands of them.
3. When logging in: per account and per address, both.

What is counted?
4. Not every request is equally expensive. A search may cost 10 points, a simple read 1.
5. Stricter limits for expensive or sensitive things: login, password reset, export, sending text messages.

Where?
6. As far outside as possible: CDN or gateway for the coarse limit, the service for the one that depends on the business.

The answer:
7. Status 429 with Retry-After in seconds, and a body that explains the limit.
8. State the remaining amount in headers, so that well-behaved programs can adapt. The standard RateLimit headers are still a draft at the IETF.

How high?
9. Look at real usage first. Then set the limit above what 99 percent need.
10. Log for a week without refusing: who would have been affected?
11. Document it, and offer a way of getting more.

## DIAGRAM Several limits one after the other
Request -> CDN : per address, coarse
CDN -> Gateway : allowed
Gateway -> Counter store : per API key
Counter store -> Gateway : yes, or wait
Gateway -> Service : allowed
Service -> Overload protection : for all together
Overload protection -> Database : protected

## TEXT Level 3: Advanced
The methods compared. Fixed window: one counter, but at the boundary, twice the amount is possible within a short time. Sliding log: exact, but stores every point in time. Sliding counter: weights the previous window, two numbers, an error of a few percent. Token bucket: two numbers, permits bursts. GCRA does the same with a single number: the time at which the bucket would be full again.

Several instances: if everybody counts for themselves, ten instances permit ten times as much. Divide the limit by the number (simple, but inaccurate when scaling), or use a shared counter in Redis. Reading and writing must be one step, otherwise two requests both take the last place. In Redis, a Lua script does this.

A shared counter costs a round trip of half a millisecond per request. If this is too much, each instance fetches a small supply of 50 tokens at once.

If Redis fails: let everything through (fail open) or refuse everything (fail closed)? For the general limit, let it through and set an alarm, as otherwise the limiter causes the outage. When logging in, a local limit as a replacement.

A limit per customer does not protect against overload. If 10,000 customers all stay within their limits, it can still be too much. For this you need load shedding: limit the number of requests being processed at the same time, and refuse the least important ones first. The limit can adapt itself, as with TCP: if the response time rises, lower it.

If clients repeat immediately after a 429, the limit only creates more load. So observe Retry-After, and add a random part.

## CODE Production example
GCRA: a single number per customer, changed atomically, with information on when to try again.
```java
import java.time.Duration;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/** Generic cell rate algorithm: remembers only the time at which the allowance would be completely restored. */
final class RateLimiter {
    record Result(boolean allowed, long remaining, Duration retryAfter) {}

    private final long intervalNanos;                               // time that one request "costs"
    private final long burstNanos;                                  // how far somebody may go ahead
    private final ConcurrentMap<String, Long> fullAgainAt = new ConcurrentHashMap<>();

    RateLimiter(int requests, Duration per, int burst) {
        if (requests < 1 || burst < 1) throw new IllegalArgumentException("at least 1");
        this.intervalNanos = per.toNanos() / requests;
        this.burstNanos = intervalNanos * burst;
    }

    Result check(String customer, int cost, long nowNanos) {
        if (cost < 1 || cost * intervalNanos > burstNanos) throw new IllegalArgumentException("can never be allowed");
        AtomicReference<Result> result = new AtomicReference<>();
        fullAgainAt.compute(customer, (key, stored) -> {            // atomic per customer; in Redis: a Lua script
            long start = stored == null ? nowNanos : Math.max(stored, nowNanos);
            long next = start + cost * intervalNanos;
            long tooFar = next - nowNanos - burstNanos;
            if (tooFar > 0) {
                result.set(new Result(false, 0, Duration.ofNanos(tooFar)));
                return stored;                                      // a refusal costs nothing
            }
            result.set(new Result(true, -tooFar / intervalNanos, Duration.ZERO));
            return next;
        });
        return result.get();
    }

    /** Call regularly: whoever has a full allowance does not need an entry. */
    void cleanUp(long nowNanos) { fullAgainAt.values().removeIf(time -> time <= nowNanos); }

    int size() { return fullAgainAt.size(); }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Public interface | Token bucket, GCRA | Permits short bursts |
| You call a partner with a limit | Leaky bucket, queue | Smooths evenly |
| Monthly quota | Counter in the database | Exact, for billing |
| Logging in | Per account and address | Against trying out |
| Everybody together is too much | Load shedding | Protects the system |

## TEXT Level 4: Architect
A limit is a promise and part of the product. Tell customers in advance, show the usage in their account, and warn them at 80 percent. A limit that somebody only discovers through a failure in their live operation costs trust.

Plan priorities: if it gets tight, what goes first? Usually recommendations, then search, never paying. Mark requests accordingly at the edge.

Watch the figures for refusals. If there are suddenly many, either somebody is attacking, or a customer is growing and should be called.

## TEXT A design decision
Partners query free seats every second for each show, together 6,000 requests per second. Option one: a strict limit. Option two: more servers. Option three: a limit and a better offer, in which partners are informed of changes.

With a limit alone, partners would show outdated seats and complain. Most of the queries bring nothing new. The team chooses option three: webhooks for changes, plus 60 requests per minute for reconciliation. Before the limit takes effect, there is a period of eight weeks with warnings. The load falls by 95 percent.

## LIST Common mistakes
- Only by IP address. Hits universities, not attackers. By account.
- Counting per instance. Ten times as much. Shared.
- Read, then write. Two get the last place. Atomic.
- 429 without a time. Everybody repeats at once. Retry-After.
- Limiter fails and stops everything. Own outage. Let through.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which methods do you know? | Bucket, windows |
| Working | How do you count across instances? | Redis, atomic |
| Advanced | What if the counter fails? | Open or closed, reason |
| Architect | Limit or load shedding? | Fairness or protection |

## LIST Remember
- By account rather than by address.
- Refuse quickly and politely.
- Reading and writing in one step.
- Say when to come back.
- Fairness is not protection against overload.

# Questions

## CODE_OUTPUT MEDIUM
A bucket holds 3 tokens and gets one new one per second. It is full at the beginning. Requests arrive at the seconds 0, 0, 0, 0, 1, 5, 5, 5, 5. What is printed?
```java
public class Main {
    public static void main(String[] args) {
        int capacity = 3, tokens = 3, last = 0;
        StringBuilder log = new StringBuilder();
        for (int now : new int[] {0, 0, 0, 0, 1, 5, 5, 5, 5}) {
            tokens = Math.min(capacity, tokens + (now - last));
            last = now;
            if (tokens > 0) { tokens--; log.append('+'); } else log.append('-');
        }
        System.out.println(log);
    }
}
```
ANSWER: `+++-++++-`. Three at once are allowed, the fourth is not. At second 1, there is one new token. By second 5, four would have been added, but only three fit.
WHY: The capacity determines how large a burst may be, the rate determines the average. The upper limit is important: without it, somebody who has been quiet for a day could send 86,400 requests at once. Nothing happens in the background, the refilling is calculated on access. That is why two numbers per customer are enough.

## MULTIPLE_CHOICE HARD
The common counter for the general limit of your shop is in Redis. Redis is not reachable for two minutes. What is usually the better behaviour, and why?
OPTIONS:
( ) Refuse all requests, since the limit cannot be checked
(*) Let the requests through, with a coarse local limit, and trigger an alarm
( ) Wait until Redis is reachable again
( ) Count in the main database instead
ANSWER: The limiter is there to protect the availability. If it refuses everything when it fails, it causes precisely the outage it should prevent.
WHY: Waiting would be the worst option: all threads would hang, so a very short time limit for the query (for example 20 milliseconds) is part of it. Counting in the main database would put load on the thing that is to be protected. There are exceptions: when trying out passwords or sending paid text messages, a strict local limit or a refusal is more appropriate. This decision belongs in the design, and not in a catch block.

## CODING HARD
Write a sliding window counter: at most `limit` requests in the last `window`. Only two numbers per customer may be stored, not every point in time. Method: `boolean allow(long nowMillis)`.
ANSWER: Count per fixed window, and add the previous window in proportion to the part of it that is still within the last period.
WHY: At 25 percent of the current window, 75 percent of the previous one is still inside the last period, so its count is weighted with 0.75. The assumption is that the requests were spread evenly, so the result is an approximation. The peak at the boundary of a fixed window disappears. Refused requests are not counted here. If they were, a client that keeps hammering would be locked out permanently, which is sometimes desired.
EXAMPLE:
```java
class SlidingWindow {
    private final int limit;
    private final long windowMillis;
    private long window = Long.MIN_VALUE;          // number of the current window
    private int current;
    private int previous;

    SlidingWindow(int limit, long windowMillis) {
        this.limit = limit;
        this.windowMillis = windowMillis;
    }

    synchronized boolean allow(long nowMillis) {
        long number = Math.floorDiv(nowMillis, windowMillis);
        if (number != window) {
            previous = number == window + 1 ? current : 0;      // after a longer pause, nothing counts any more
            current = 0;
            window = number;
        }
        double passed = (double) Math.floorMod(nowMillis, windowMillis) / windowMillis;
        if (previous * (1 - passed) + current + 1 > limit) return false;
        current++;
        return true;
    }
}
```
