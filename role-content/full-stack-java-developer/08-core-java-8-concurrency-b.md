# Topic: Core Java

# Subtopic: Multithreading and concurrency › Executor framework and thread pools

# Lesson

## TEXT Big picture
A thread pool is a team of workers that is kept ready. You hand in tasks, and whoever is free takes the next one. This saves creating threads and, more importantly, it limits how much happens at the same time. Without a limit, a rush of requests would start thousands of threads, and memory and database would collapse. The Executor framework separates handing in from carrying out. The decisive questions are: how many workers, how long may the queue be, and what happens when both are full?

## TEXT Level 1: Basics
Think of a post office with four counters and a waiting area. Customers take a number. If all counters are busy, they wait. If the waiting area is full, nobody else is let in.

Four counters are the threads, the waiting area is the queue, and the sign "please come back later" is the refusal. Our example: sending receipts after a rental.

## TABLE Key terms
| Term | Meaning | Small example |
| ExecutorService | Accepts tasks and can be closed | submit, shutdown |
| Core size | Workers that are always kept | 4 |
| Maximum size | Upper limit in a rush | 8 |
| Queue | Waiting tasks | ArrayBlockingQueue(100) |
| Rejection policy | What happens when full | CallerRunsPolicy |
| shutdown | Accept nothing new, finish the rest | At the end of the program |

## CODE First example
Five tasks, two workers. The try block closes the pool at the end and waits for all tasks.
```java
AtomicInteger sent = new AtomicInteger();
Set<String> workers = ConcurrentHashMap.newKeySet();
try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
    for (int i = 0; i < 5; i++) {
        pool.submit(() -> {
            workers.add(Thread.currentThread().getName());
            sent.incrementAndGet();
        });
    }
}
System.out.println(sent.get() + " sent, more than 2 workers: " + (workers.size() > 2));
// 5 sent, more than 2 workers: false
```

## STEPS Level 2: Working knowledge
In which order a ThreadPoolExecutor decides:
1. Fewer workers than the core size? Start a new one, even if others are idle.
2. Otherwise: put the task into the queue.
3. Queue full? Start further workers up to the maximum size.
4. Maximum reached, too? Refuse by the policy.

What follows from this for you:
5. With a queue without a limit, step 3 never happens. The maximum size has no effect.
6. newFixedThreadPool has such a queue; newCachedThreadPool has no limit on threads. Both are risky under load.
7. For calculating: as many threads as cores. For waiting: more, see below, or virtual threads.
8. Give the threads a name with a ThreadFactory.
9. Close the pool at the end: shutdown, wait, then shutdownNow.

## DIAGRAM Way of a task through the pool
New task -> Core workers free? : first check
Core workers free? -> New worker : below the core size
Core workers free? -> Queue has space? : no
Queue has space? -> Wait in the queue : yes
Queue has space? -> Below the maximum? : no
Below the maximum? -> New worker : yes
Below the maximum? -> Refuse : no

## TEXT Level 3: Advanced
How many threads? A rule of thumb: cores times (1 + waiting time divided by calculating time). With 8 cores, 90 milliseconds of waiting and 10 of calculating, this gives 80. This is only a starting value. The limit behind it counts: 80 threads for 20 database connections only move the queue.

Little's law helps with planning: tasks in the system = arrivals per second times duration. 50 per second at 0.2 seconds occupy 10 workers on average. Plan some reserve.

The rejection policies: AbortPolicy throws a RejectedExecutionException and is the default. CallerRunsPolicy has the caller do the work and thereby slows it down, a simple form of backpressure. DiscardPolicy throws away silently and is nearly always wrong.

ScheduledExecutorService: scheduleAtFixedRate counts from start to start, scheduleWithFixedDelay from end to start. An exception ends the repetition for ever, without a message. So always catch errors in the task.

ForkJoinPool divides large tasks into small ones, and idle workers steal from others. parallelStream and CompletableFuture use a common pool, commonPool, by default. Whoever waits for the network in it slows down everyone else.

In containers, the JVM sees the cores by the CPU limit. With a limit of 1 or below, commonPool has practically one worker.

Since Java 19, ExecutorService is AutoCloseable: close waits until all tasks are finished, if necessary for a day.

## CODE Production example
A pool with limits, names and an orderly end. It is better than Executors.newFixedThreadPool: the queue is limited, an overload slows down the caller instead of filling the memory, and when closing, nothing waits for ever.
```java
final class MailPool implements AutoCloseable {
    private final ThreadPoolExecutor pool;

    MailPool(int workers, int waiting) {
        ThreadFactory names = Thread.ofPlatform().name("mail-", 1).factory();
        this.pool = new ThreadPoolExecutor(workers, workers, 0, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(waiting), names,
                new ThreadPoolExecutor.CallerRunsPolicy());      // slows the caller down
    }

    void send(Runnable mail) {
        pool.execute(() -> {
            try {
                mail.run();
            } catch (RuntimeException e) {
                System.getLogger("mail").log(System.Logger.Level.ERROR, "mail failed", e);
            }
        });
    }

    int waiting() {
        return pool.getQueue().size();                           // for a metric
    }

    /** Finishes what was accepted, but for 10 seconds at most. */
    @Override
    public void close() {
        pool.shutdown();
        try {
            if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
```

## TABLE This or that
| Pool | Threads | Queue | Choose when |
| newFixedThreadPool | Fixed | Without a limit | Small tools, known amount |
| newCachedThreadPool | Without a limit | None | Hardly ever in servers |
| Own ThreadPoolExecutor | Limited | Limited | Production |
| ForkJoinPool | Cores | Per worker | Divisible calculations |
| Virtual threads per task | Without a limit, light | None | Waiting for the network |

## TEXT Level 4: Architect
Separate pools as bulkheads: if sending emails becomes slow, it must not use up the workers for payments. One pool per kind of work or per target system, each with its own limit.

Watch three figures: active workers, length of the queue, and refused tasks. A queue that is permanently not empty is a message about missing capacity.

In Spring, define such pools as beans, so that they are configured, measured and closed with the application. For @Async, state your own pool.

A queue in memory is lost at a restart. This is a decision and should be made consciously.

## TEXT A design decision
Receipts should be sent without the user waiting. Peak: 40 per second, sending takes 0.3 seconds. Option one: 12 workers and a queue without a limit. Option two: 20 workers, a queue of 200, the caller runs if full. Option three: a table in the database that a job works off.

By Little's law, 12 workers are busy on average, so option one has no reserve. The team chooses option three, because a receipt must not be lost, and has 20 workers fetch from the table. Option two would be right for notifications that may get lost.

## LIST Common mistakes
- A new pool per request. Threads pile up. One pool for the application.
- Never closing it. The program does not end. shutdown or try.
- A queue without a limit. Memory full, tasks out of date. Set a limit.
- Catching no exceptions in regular tasks. They stop silently. try inside.
- Everything in commonPool. One slow call slows all. Own pool.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why a pool? | Reuse, limit |
| Working | What is the order of core, queue, maximum? | Queue before the maximum |
| Advanced | How do you determine the size? | Waiting to calculating, Little's law, measure |
| Architect | How do you prevent one slow system from slowing everything? | Bulkheads, limits, metrics |

## LIST Remember
- A pool limits, that is its main task.
- First the core, then the queue, then the maximum.
- Every queue needs a limit.
- Names, metrics, orderly end.
- One pool per kind of work.

# Questions

## THEORY MEDIUM
A `ThreadPoolExecutor` has a core size of 5, a maximum of 50 and a `LinkedBlockingQueue` without a limit. How many threads run under heavy load, and why?
ANSWER: Five. After the core size is reached, new tasks go into the queue. Only if the queue refuses a task are further threads created up to the maximum. A queue without a limit never refuses, so the 50 have no effect. To change this, the queue must be limited, for example an `ArrayBlockingQueue(100)`, or the core size must be raised, optionally with `allowCoreThreadTimeOut(true)`.
WHY: Many expect that threads are increased first and tasks wait only after that. The JDK does it the other way round. This misunderstanding is a frequent cause of "the pool does not grow".

## THEORY HARD
How do you determine the size of a thread pool for tasks that wait for a database 80 percent of the time?
ANSWER: The starting value: cores × (1 + waiting time / calculating time). With 8 cores and 80 to 20, this gives 8 × (1 + 4) = 40. Then I look at the limit behind it: if the connection pool of the database has only 20 connections, 40 threads would mostly wait for a connection; so the smaller limit counts. With Little's law I check the need: 100 tasks per second at 50 milliseconds occupy 5 workers on average. Finally I measure under realistic load: throughput, waiting time in the queue, load of the database, and increase only as long as the throughput rises.
WHY: More threads beyond the bottleneck make everything slower: more switching, more competition for locks, more load on the database. With virtual threads, one does not size a pool but limits access to the resource, for example with a semaphore.

## MULTIPLE_CHOICE MEDIUM
Which rejection policy slows down the one who hands in tasks when the pool and queue are full?
OPTIONS:
( ) `AbortPolicy`
(*) `CallerRunsPolicy`
( ) `DiscardPolicy`
( ) `DiscardOldestPolicy`
ANSWER: The calling thread carries out the task itself. During this time it cannot hand in anything new, and the pool can catch up.
WHY: Caution if the caller is a thread that must not be blocked, such as one that accepts network connections. In that case, refusing with an answer such as 503 is better.

## MULTIPLE_CHOICE HARD
A task under `scheduleAtFixedRate(task, 0, 1, MINUTES)` throws a `RuntimeException` in the third run. What happens then?
OPTIONS:
( ) The next run starts a minute later as usual
( ) The pool repeats the failed run immediately
( ) The exception ends the whole program
(*) No further run takes place, and no message appears
ANSWER: The exception is stored in the `ScheduledFuture`, and the repetition is ended. As long as nobody calls `get()`, one notices nothing.
WHY: Therefore the whole content of a regular task belongs in a `try` block with logging. In addition, a metric "last successful run" with an alarm helps. Spring's `@Scheduled` catches exceptions, logs them and continues.

## CODE_OUTPUT HARD
What does this program print?
```java
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args) throws Exception {
        CompletableFuture<Void> gate = new CompletableFuture<>();
        ThreadPoolExecutor pool = new ThreadPoolExecutor(1, 2, 1, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(1));
        for (int i = 1; i <= 4; i++) {
            try {
                pool.execute(gate::join);          // waits until gate is completed
                System.out.println(i + ": " + pool.getPoolSize() + " " + pool.getQueue().size());
            } catch (RejectedExecutionException e) {
                System.out.println(i + ": refused");
            }
        }
        gate.complete(null);
        pool.shutdown();
        System.out.println(pool.awaitTermination(5, TimeUnit.SECONDS) + " " + pool.getCompletedTaskCount());
    }
}
```
ANSWER: It prints `1: 1 0`, `2: 1 1`, `3: 2 1`, `4: refused` and `true 3`. The first task gets the core worker, the second waits in the queue. For the third, the queue is full, so a second worker is created. For the fourth, both limits are reached. `shutdown` still finishes the accepted ones.
WHY: Remarkable: the third task runs before the second, which is still in the queue. So a pool does not guarantee the order of handing in.

## CODING MEDIUM
Write a method that ends an `ExecutorService` in an orderly way: accept nothing new, wait a given time, then interrupt what remains. It should return how many tasks were never begun.
ANSWER: `shutdown` refuses new tasks and continues to work off the accepted ones. If the time is not enough, `shutdownNow` sends an interrupt to the running ones and returns those not begun. If the waiting itself is interrupted, stop at once and set the mark again.
WHY: `shutdownNow` alone would cut off work immediately. Tasks that ignore the interrupt still continue to run; without cooperation, Java cannot end a thread. The time must be shorter than the time that the platform allows for ending.
EXAMPLE:
```java
static int stop(ExecutorService pool, Duration patience) {
    pool.shutdown();
    try {
        if (pool.awaitTermination(patience.toMillis(), TimeUnit.MILLISECONDS)) {
            return 0;
        }
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
    return pool.shutdownNow().size();
}
```

## SCENARIO HARD
A Spring service uses `@Async` for emails, for image processing and for calls to a partner, all in the same pool with 10 threads. The partner is slow today, and customers no longer receive confirmation emails. What do you change?
ANSWER: The calls to the partner occupy all 10 threads, emails wait behind them in the queue. As a first measure, I shorten the time limits for the partner or switch off this function. Then I separate: a pool of its own for each kind of work, stated by name, `@Async("mailPool")`. The sizes follow the nature: image processing calculates, so about as many threads as cores; emails and the partner wait, so more threads or virtual ones with a semaphore. Each queue gets a limit and a rule for when it is full. For the partner, a circuit breaker is added. Every pool gets metrics: active, waiting, refused, with an alarm on the age of the oldest task. The confirmation emails are important, so I would write them to a table in the same transaction and send from there; then they survive a restart as well.
WHY: This is the bulkhead principle from shipbuilding: a leak only floods one chamber. A larger common pool would only have postponed the failure by minutes.

# Subtopic: Multithreading and concurrency › CompletableFuture

# Lesson

## TEXT Big picture
A CompletableFuture is a promise with instructions: when the result is there, do this with it, then that, and in case of an error do something else. With a simple Future, one had to wait and block a thread. Here, one describes the whole chain in advance, and each step is started when the previous one is finished. This is especially useful when several systems are to be asked at the same time and the results combined. The price: chains are harder to read and to debug than normal code.

## TEXT Level 1: Basics
Think of a restaurant. You do not stand in the kitchen and wait. The order says: when the soup is ready, bring it; when the main course and side dish are both ready, serve them together; if the fish is sold out, take the vegetables.

Nobody stands around during this time. Our example: for an overview, load the bike, the price and the weather at the same time.

## TABLE Key terms
| Method | Meaning | Comparable to |
| supplyAsync | Start a task with a result | submit |
| thenApply | Convert the result | map |
| thenCompose | Next asynchronous step | flatMap |
| thenCombine | Combine two results | Both must be finished |
| allOf | Wait for all | Returns no values |
| exceptionally | Replacement in case of an error | catch |
| orTimeout | Error after a time | Time limit |

## CODE First example
Two tasks run at the same time, their results are combined. Only join at the end waits.
```java
CompletableFuture<Integer> minutes = CompletableFuture.supplyAsync(() -> 30);
CompletableFuture<Integer> centsPerMinute = CompletableFuture.supplyAsync(() -> 15);

CompletableFuture<String> text = minutes
        .thenCombine(centsPerMinute, (m, c) -> m * c)
        .thenApply(cents -> "costs " + cents + " cents");

System.out.println(text.join());                        // costs 450 cents

System.out.println(CompletableFuture.supplyAsync(() -> Integer.parseInt("x"))
        .exceptionally(error -> -1)
        .join());                                       // -1
```

## STEPS Level 2: Working knowledge
Building a chain:
1. Start with supplyAsync(task, pool). Always give your own pool if the task waits.
2. Convert: thenApply. If the next step itself returns a CompletableFuture: thenCompose.
3. Independent things: start both first, then thenCombine.
4. Many of the same kind: a list of them, allOf, then join each one.
5. Time limit: orTimeout for an error, completeOnTimeout for a default value.
6. Errors: exceptionally for a replacement, handle for both cases, whenComplete only for looking, such as logging.
7. Put the replacement as close as possible to the step it belongs to.
8. Only wait at the very edge, with join or get. Or return the CompletableFuture to the framework.

## DIAGRAM Overview from three sources
Request -> Load bike : supplyAsync
Request -> Load price : supplyAsync
Request -> Load weather : supplyAsync
Load weather -> Default: unknown : after 300 ms
Load bike -> Combine : thenCombine
Load price -> Combine : thenCombine
Default: unknown -> Combine : thenCombine
Combine -> Answer : join

## TEXT Level 3: Advanced
Which thread does the work? supplyAsync without a pool uses ForkJoinPool.commonPool. thenApply runs in the thread that has finished the previous step, or, if this is already finished, in the calling thread. thenApplyAsync always hands over to a pool. Whoever relies on ThreadLocal, such as the logged-in user or the trace id, loses it when changing.

Errors skip all normal steps until a handler comes. In the handler, the exception is often wrapped in a CompletionException. So look at getCause. join throws a CompletionException, get an ExecutionException.

orTimeout does not end the task. It only marks the promise as failed; the thread behind it continues to work. cancel does not interrupt it either. Therefore, time limits also belong in the client itself.

allOf returns Void. If one fails, the total also fails, but only after all have finished. anyOf takes the first to finish, even if it is an error.

A common mistake with streams: list.stream().map(start).map(CompletableFuture::join) runs one after another, because a stream pulls each element through the whole chain. First collect, then join.

obtrudeValue and forgotten complete calls: a promise you create yourself with new CompletableFuture must be completed in every case, in the event of an error too, or somebody waits for ever.

With virtual threads, the main reason for long chains disappears: waiting is cheap, and normal code with try and catch does the same. Combining, racing and callbacks remain good uses.

## CODE Production example
The overview with one necessary and one optional source. It is better than a single exceptionally at the end: missing weather does not destroy the page, while a missing price does and is reported. Each source has its own time limit.
```java
record Overview(long cents, String weather) {}

static CompletableFuture<Overview> overview(Supplier<Long> prices, Supplier<String> weather,
                                            Executor pool) {
    CompletableFuture<Long> price = CompletableFuture.supplyAsync(prices, pool)
            .orTimeout(800, TimeUnit.MILLISECONDS);                      // necessary: an error

    CompletableFuture<String> sky = CompletableFuture.supplyAsync(weather, pool)
            .completeOnTimeout("unknown", 300, TimeUnit.MILLISECONDS)    // optional: a default
            .exceptionally(error -> {
                System.getLogger("overview")
                        .log(System.Logger.Level.WARNING, "no weather", error);
                return "unknown";
            });

    return price.thenCombine(sky, Overview::new);
}
```

## TABLE This or that
| Aspect | Future | CompletableFuture | Virtual threads |
| Style | Wait for the result | Chain of steps | Normal code |
| Combining | By hand | Built in | By hand or structured |
| Errors | try around get | exceptionally, handle | try, catch |
| Reading a stack trace | Good | Hard | Good |
| Choose when | One task | Combining, callbacks | Many sequences with waiting |

## TEXT Level 4: Architect
Asynchronous code spreads: whoever calls it becomes asynchronous as well. Decide per layer. Often it is enough to start a few calls at the same time at one point and wait there, while everything else remains simple.

Every parallel call to other systems multiplies their load. Limit it, and agree on it with the team behind it.

Make sure that the trace id and the user are passed on. Micrometer and Spring offer wrappers for pools for this. Without them, it is not possible to follow a request across threads.

## TEXT A design decision
A new project on Java 21 has a page with six sources. Option one: CompletableFuture with a chain. Option two: virtual threads and Future with normal code. Option three: reactive programming with Reactor.

The team chooses option two. The code reads from top to bottom, errors have complete stack traces, and new people understand it. For the two places where the faster of two sources wins, it uses CompletableFuture. Option three would be worthwhile with continuous streams of data to thousands of clients.

## LIST Common mistakes
- No pool of your own for network calls. commonPool is blocked. Pass a pool.
- join within the stream. Everything runs one after another. Collect first.
- No handler at all. Errors disappear. handle, or join at the end.
- thenApply for a step that returns a promise. Nested type. thenCompose.
- Believing that orTimeout ends the work. Threads remain occupied. Limits in the client.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What can it do that Future cannot? | Chains, combining, errors |
| Working | thenApply or thenCompose? | Value or promise, like map and flatMap |
| Advanced | In which thread does thenApply run? | Finishing or calling thread |
| Architect | Is it still needed with virtual threads? | Combining yes, waiting chains rarely |

## LIST Remember
- Start all first, then combine.
- compose for promises, apply for values.
- Your own pool for everything that waits.
- Handle errors next to their source.
- A time limit does not end the work.

# Questions

## THEORY MEDIUM
What is the difference between `thenApply`, `thenCompose` and `thenCombine`? Give an example of each.
ANSWER: `thenApply` converts a finished value with a normal function: from cents to a text. `thenCompose` is for when the next step itself is asynchronous and returns a `CompletableFuture`: first load the bike, then with its station number load the station; the result is flat and not nested. `thenCombine` connects two independent promises that run at the same time: price and weather. The first two describe one after another, the third side by side.
WHY: With `thenApply` instead of `thenCompose`, one would get a `CompletableFuture<CompletableFuture<Station>>`. The compiler shows this by the type, and that is a good hint.

## MULTIPLE_CHOICE HARD
`future.orTimeout(1, SECONDS)` is set for a task started with `supplyAsync` that waits 30 seconds for a server. What happens after one second?
OPTIONS:
( ) The task is interrupted, and its thread becomes free
( ) The task is restarted in another thread
(*) The promise fails, but the thread keeps waiting
( ) Nothing, until `join()` is called on it
ANSWER: `orTimeout` completes the promise with a `TimeoutException`. The task behind it knows nothing of this and occupies its thread for the full 30 seconds.
WHY: `cancel(true)` does not interrupt it either; the parameter has no effect with `CompletableFuture`. Therefore a time limit in the HTTP client is indispensable. Otherwise, the pool runs full despite short answers.

## CODE_OUTPUT HARD
What does this program print?
```java
import java.util.concurrent.*;

public class Main {
    static CompletableFuture<Integer> half(int n) {
        return n % 2 == 0
                ? CompletableFuture.completedFuture(n / 2)
                : CompletableFuture.failedFuture(new IllegalStateException("odd " + n));
    }

    public static void main(String[] args) {
        System.out.println(half(8).thenCompose(Main::half).thenCompose(Main::half).join());
        CompletableFuture<Integer> bad = half(6).thenCompose(Main::half).thenApply(n -> {
            System.out.println("never");
            return n;
        });
        System.out.println(bad.handle((v, e) -> v + " " + e.getClass().getSimpleName()
                + " " + e.getCause().getMessage()).join());
        System.out.println(half(3).exceptionally(e -> 0).thenApply(n -> n + 1).join());
        System.out.println(bad.isCompletedExceptionally());
    }
}
```
ANSWER: It prints `1`, `null CompletionException odd 3`, `1` and `true`. From 8 become 4, 2 and 1. From 6 comes 3, which fails; the following `thenApply` is skipped. In `handle`, the error arrives wrapped in a `CompletionException`. After `exceptionally`, the chain continues normally with the replacement.
WHY: `handle` creates a new promise; `bad` itself remains failed. The wrapping only takes place when an error is passed on from an earlier step, so directly at the source one gets the original. Robust code checks for both.

## CODING MEDIUM
Write a method that turns a list of `CompletableFuture<T>` into one `CompletableFuture<List<T>>`, in the same order. If one fails, the result should fail.
ANSWER: `allOf` waits for all without blocking. In the following step, all are finished, so `join` returns immediately.
WHY: `allOf` only reports an error after all have finished. If you want to fail early, you must complete the result by hand at the first error. For an empty list, `allOf` is finished at once, and the result is an empty list.
EXAMPLE:
```java
static <T> CompletableFuture<List<T>> allAsList(List<CompletableFuture<T>> futures) {
    return CompletableFuture.allOf(futures.toArray(new CompletableFuture<?>[0]))
            .thenApply(done -> futures.stream().map(CompletableFuture::join).toList());
}
```

## SCENARIO MEDIUM
A colleague wrote this to load 20 prices in parallel: `ids.stream().map(id -> supplyAsync(() -> load(id))).map(CompletableFuture::join).toList()`. It takes just as long as before, about 4 seconds. Explain it and improve it.
ANSWER: Streams work element by element: the first id is started and immediately waited for with `join`, only then comes the second. So nothing runs at the same time. The correction consists of two steps: first start all and collect them in a list, then `join` on each. Second, the pool: `supplyAsync` without a parameter uses the `commonPool`, which has only cores minus one workers and is shared by everything. I pass a pool of my own, for example with 10 threads, or virtual threads with a semaphore. With 10 at the same time and 200 milliseconds each, it is about 0.4 seconds. Third, I ask whether the interface can deliver 20 prices in a single call; that would be the best solution, for the other system as well.
WHY: `parallelStream` would also run at the same time, but in the `commonPool`, for which waiting for the network is unsuitable. The one call for many is often overlooked because parallel work is more interesting.

# Subtopic: Multithreading and concurrency › Deadlock, livelock and starvation

# Lesson

## TEXT Big picture
Threads that share locks can get in each other's way for ever. In a deadlock, two wait for each other and nobody moves. In a livelock, both move all the time but never get anywhere. In starvation, one never has its turn, because others are always quicker. The program throws no exception in any of these cases. It simply stops answering. So one must know the patterns, in order to avoid them in the design and to recognise them in the thread dump.

## TEXT Level 1: Basics
Think of two people eating with one knife and one fork. One has the knife and waits for the fork, the other the reverse. Neither gives anything up: deadlock.

Two people meet in a narrow corridor, both step aside politely, always to the same side: livelock. In a queue where friends are always let in ahead, the last one never gets his turn: starvation. Our example: transferring credit between two customer accounts.

## TABLE Key terms
| Term | Meaning | How it shows |
| Deadlock | Circle of waiting threads | BLOCKED, no CPU |
| Livelock | Constant reaction, no progress | CPU busy, nothing done |
| Starvation | One never gets its turn | Single very long waits |
| Lock order | Fixed order for taking | Smaller id first |
| Thread dump | Shows who holds what | jcmd, jstack |

## CODE First example
The classic mistake as a comment, and the correction: always take the lock of the account with the smaller number first.
```java
class Account {
    final long id;
    long cents;

    Account(long id, long cents) {
        this.id = id;
        this.cents = cents;
    }
}

class Transfers {
    // Wrong: synchronized (from) { synchronized (to) { ... } }
    // A to B and B to A at the same time wait for each other for ever.
    static void transfer(Account from, Account to, long cents) {
        if (from.id == to.id) {
            return;
        }
        Account first = from.id < to.id ? from : to;
        Account second = first == from ? to : from;
        synchronized (first) {
            synchronized (second) {
                from.cents -= cents;
                to.cents += cents;
            }
        }
    }
}
```

## STEPS Level 2: Working knowledge
Four conditions must all be met for a deadlock. If you remove one, it cannot occur:
1. Exclusive: only one may hold the resource. Way out: unchangeable data.
2. Hold and wait: one holds a lock and wants another. Way out: only one lock, or take all at once.
3. No taking away: nobody may take the lock away. Way out: tryLock with a time limit, and give everything back.
4. Circular waiting. Way out: a fixed order for all.

If the service hangs:
5. Take a thread dump: jcmd with the process number and Thread.print. Take two or three, a few seconds apart.
6. Look at the end of it for "Found one Java-level deadlock".
7. Read who holds which lock and which one they are waiting for.
8. Restart so that customers can work, then correct the order.

## DIAGRAM Circle of a deadlock
Thread 1 -> Lock A : holds
Thread 1 -> Lock B : waits for
Thread 2 -> Lock B : holds
Thread 2 -> Lock A : waits for
Fixed order -> Lock A : always first
Fixed order -> Lock B : always second

## TEXT Level 3: Advanced
Not every deadlock is visible to the JVM. It finds circles of synchronized and ReentrantLock. It does not find: threads that wait for a task in their own full pool, waiting for a connection from a pool while holding another one, or a semaphore.

The deadlock via the connection pool is common in web applications. Each request takes one connection and needs a second one within it, for example through a new transaction (REQUIRES_NEW). If all requests hold their first connection at the same time, none gets a second.

Databases have deadlocks as well. Two transactions update the same rows in a different order. The database notices the circle and cancels one. The remedy is the same: a fixed order, for example ORDER BY id with FOR UPDATE, short transactions, and repeating the cancelled one.

Livelock often arises from repeating: two transactions collide, both cancel, both wait for exactly 100 milliseconds and collide again. A random additional waiting time solves it.

Starvation arises through locks held for a long time, unfair locks under permanent load, and priority queues without ageing.

Calling foreign code with a lock held is a hidden source. You do not know which locks it takes. Such an open call belongs outside.

For debugging, ThreadMXBean.findDeadlockedThreads can be asked by the program itself, for example in a health check.

## CODE Production example
Taking two locks without a fixed order, but with a time limit. It is better than waiting for ever: whoever does not get the second one releases the first and tries again after a random pause. The randomness prevents a livelock, the total limit prevents starvation without a message.
```java
static boolean withBoth(Lock first, Lock second, Duration patience, Runnable action)
        throws InterruptedException {
    long deadline = System.nanoTime() + patience.toNanos();
    while (System.nanoTime() - deadline < 0) {
        if (first.tryLock()) {
            try {
                if (second.tryLock()) {
                    try {
                        action.run();
                        return true;
                    } finally {
                        second.unlock();
                    }
                }
            } finally {
                first.unlock();                    // give back instead of holding and waiting
            }
        }
        Thread.sleep(ThreadLocalRandom.current().nextLong(1, 10));   // random: no livelock
    }
    return false;
}
```

## TABLE This or that
| Aspect | Deadlock | Livelock | Starvation |
| Threads | Stand still | Work in vain | One waits, others run |
| CPU | Low | High | Normal |
| In the dump | Circle, BLOCKED | RUNNABLE, changing places | The same thread always waits |
| Solves itself | Never | Sometimes | When the load falls |
| Remedy | Order, time limit | Random pause | Fairness, short locks |

## TEXT Level 4: Architect
The most reliable protection is a design with few locks: one owner per piece of data, messages instead of shared state, and transactions in the database. If you need several locks, write down their order in one place and check it in the review.

Between services, the same circle exists: A calls B synchronously, B calls A, and both have their threads used up. Dependencies should have a direction. Where a circle is necessary, one side must be asynchronous.

Time limits everywhere turn a deadlock into an error that is visible and from which the system recovers.

## TEXT A design decision
Transfers between accounts run on several servers. Option one: locks in memory in a fixed order. Option two: SELECT ... FOR UPDATE on both rows, sorted by id. Option three: one queue per account.

The team chooses option two. Locks in memory do not work across servers. The sorted order prevents circles, and if one occurs nevertheless, the database cancels a transaction, which is repeated. Option three would be worthwhile with very many bookings on the same few accounts, where the rows become the bottleneck.

## LIST Common mistakes
- Locks in different orders. Hangs rarely, but surely. A fixed order.
- Waiting for a second connection while holding the first. Pool deadlock. One connection per request.
- Calling listeners inside the lock. Unknown locks. Call outside.
- Repeating after a fixed time. Livelock. A random part.
- Only restarting. It comes back. Save the dump first.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a deadlock? | Two locks, crosswise, example |
| Working | How do you avoid it? | Fixed order, time limit, one lock |
| Advanced | How do you find it in production? | Dumps, circle, pool deadlock |
| Architect | Where does it occur between systems? | Circular calls, database, connection pool |

## LIST Remember
- No circle, no deadlock.
- Smaller id first.
- tryLock gives back instead of holding.
- Repeat with randomness.
- Pools can block themselves, and the JVM does not see it.
- First the dump, then the restart.

# Subtopic: Multithreading and concurrency › Atomic classes and concurrent collections

# Lesson

## TEXT Big picture
Often several threads only want to change a single value: a counter, a flag, a reference. A lock is heavy for that. The atomic classes use an instruction of the processor that compares and replaces in a single step: compare-and-swap, or CAS for short. Nobody waits; whoever was too slow simply tries again. Concurrent collections apply the same idea to maps, queues and lists. Together they cover most cases for which one used to write locks.

## TEXT Level 1: Basics
Think of a shared price tag. You look: 10 is written there. You calculate 11 and go to the tag. Only if it still says 10 do you write 11. If someone has changed it meanwhile, you look again and start over.

This works without a key for the shop. It is quick as long as not everyone wants to change the same tag at the same time. Our example: counting rentals and handing out numbers.

## TABLE Key terms
| Term | Meaning | Small example |
| CAS | Compare and replace in one step | compareAndSet(5, 6) |
| AtomicInteger, AtomicLong | Number | incrementAndGet() |
| AtomicReference | Reference to an object | updateAndGet(...) |
| LongAdder | Counter spread over several cells | increment, sum |
| ABA problem | Value was changed and changed back | AtomicStampedReference |
| Lock-free | At least one always gets on | CAS loop |

## CODE First example
The counter is exact without a lock. updateAndGet repeats the function if somebody was quicker.
```java
AtomicInteger rentals = new AtomicInteger();
AtomicInteger longest = new AtomicInteger();
try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
    for (int i = 1; i <= 1_000; i++) {
        int minutes = i;
        pool.submit(() -> {
            rentals.incrementAndGet();
            longest.updateAndGet(old -> Math.max(old, minutes));
        });
    }
}
System.out.println(rentals.get() + " " + longest.get());      // 1000 1000
```

## STEPS Level 2: Working knowledge
Which tool for what:
1. Counting and needing the number: AtomicLong.
2. Counting very often, reading rarely, such as for metrics: LongAdder.
3. A flag that only one may set: AtomicBoolean.compareAndSet(false, true).
4. Several values together: an unchangeable record in an AtomicReference.
5. Key and value: ConcurrentHashMap with merge and computeIfAbsent.
6. Sorted: ConcurrentSkipListMap.
7. Handing over tasks: LinkedBlockingQueue with a limit.
8. Read often, changed rarely: CopyOnWriteArrayList.
9. Functions in updateAndGet must have no side effects, since they can run several times.

## DIAGRAM The CAS loop
Read the value -> Calculate the new one : 10 becomes 11
Calculate the new one -> compareAndSet(10, 11) : try
compareAndSet(10, 11) -> Done : still 10
compareAndSet(10, 11) -> Read the value : was changed

## TEXT Level 3: Advanced
A CAS without competition takes a few nanoseconds, similar to a free lock. With strong competition for the same value, many attempts fail, and all cores fight over one cache line. LongAdder spreads the counter over several cells and adds them up on reading. sum is therefore not an exact snapshot while others are counting, and there is no incrementAndGet that returns a unique number.

ABA: a thread reads A, others change to B and back to A. The CAS succeeds, although something happened in between. With numbers this does not matter. With structures whose nodes are reused, it does. AtomicStampedReference carries a version along. The version number in a database with optimistic locking is the same idea.

AtomicReference compares by identity, not with equals. For compareAndSet, you must pass exactly the object that was read. With boxed numbers this goes wrong: an Integer above 127 may be a different object.

Two atomic variables together are not atomic. If min and max must fit together, put them in one record.

get then set is a race. if (counter.get() < 10) counter.incrementAndGet() lets more than ten pass. Put the check into the function or into a CAS loop.

VarHandle offers the same operations for normal fields and arrays, without an additional object. This is for libraries.

With the bulk operations of ConcurrentHashMap, such as forEach and reduce, there is a threshold parameter: from how many elements on the work is divided. Long.MAX_VALUE means never.

Lock-free does not mean quicker in every case. With long calculations in the loop, a lock is better, because otherwise work is thrown away.

## CODE Production example
A limiter: at most a certain number of requests per time window. State and time are in one record, so they always fit together. It is better than two separate atomic values, where a request could see the new window with the old counter.
```java
final class RateLimiter {
    private record Window(long number, int used) {}

    private final int limit;
    private final long windowNanos;
    private final LongSupplier clock;
    private final AtomicReference<Window> state = new AtomicReference<>(new Window(Long.MIN_VALUE, 0));

    RateLimiter(int limit, Duration window, LongSupplier nanoClock) {
        this.limit = limit;
        this.windowNanos = window.toNanos();
        this.clock = nanoClock;
    }

    boolean tryAcquire() {
        long number = Math.floorDiv(clock.getAsLong(), windowNanos);
        while (true) {
            Window now = state.get();
            Window next = now.number() == number
                    ? new Window(number, now.used() + 1)
                    : new Window(number, 1);
            if (next.used() > limit) {
                return false;
            }
            if (state.compareAndSet(now, next)) {
                return true;                      // otherwise somebody was quicker: again
            }
        }
    }
}
```

## TABLE This or that
| Aspect | AtomicLong | LongAdder | synchronized |
| Exact number when counting | Yes | No | Yes |
| Under strong competition | Slower | Fast | Slow |
| Several values | No | No | Yes |
| Memory | Small | Larger, several cells | Small |
| Choose when | Numbers, limits | Metrics | Longer, connected steps |

## TEXT Level 4: Architect
Atomic values only apply within one process. For consecutive numbers across servers, use a sequence of the database, for limits across servers for example Redis with an atomic script. The idea remains: the check and the change must be one step.

The pattern "read, calculate, write only if unchanged" occurs everywhere: a version column in the database, an ETag with If-Match in HTTP, conditional writes in cloud storage. Whoever has understood CAS has understood optimistic locking.

Decide by competition: if collisions are rare, optimistic is quick. If many always want to change the same thing, waiting in an orderly way is better.

## TEXT A design decision
The remaining number of vouchers must never become negative, with 500 calls per second. Option one: an AtomicInteger per server. Option two: a conditional update in the database, WHERE remaining > 0. Option three: a counter in Redis.

The team chooses option two: correct across servers, and the voucher and the counter change in one transaction. Under the campaign load, the one row could become a bottleneck; a load test shows that it manages 900 per second. Only if this were not enough would it distribute the amount over ten rows.

## LIST Common mistakes
- get and then set. Changes are lost. One atomic method.
- Side effects in updateAndGet. Run several times. Only calculate.
- compareAndSet with new objects. Never succeeds. Pass the one that was read.
- LongAdder for unique numbers. Duplicates. AtomicLong.
- Two atomic fields as one state. They do not fit together. One record.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why AtomicInteger instead of int++? | Three steps, one step |
| Working | How does compareAndSet work? | Compare, replace, repeat |
| Advanced | AtomicLong or LongAdder? | Competition, exactness |
| Architect | Where else does the idea occur? | Version column, ETag, optimistic locking |

## LIST Remember
- Check and change in one step.
- Whoever loses tries again.
- Functions without side effects.
- Several values: one record.
- LongAdder for metrics.
- Only within one process.

# Questions

## THEORY MEDIUM
When do you use `LongAdder` and when `AtomicLong`?
ANSWER: `LongAdder` spreads the counting over several cells, so that threads rarely collide. Under strong competition it is clearly faster. For this, `sum()` adds up the cells and is not an exact snapshot if counting continues at the same time, and there is no method that counts up and returns a unique value. So I use it for metrics that are written often and read rarely. `AtomicLong` is right if I need the exact value at the moment of the change: consecutive numbers, limits, "am I the hundredth?".
WHY: With little competition, both are equally quick, and `AtomicLong` needs less memory. Libraries for metrics such as Micrometer use adders internally.

## MULTIPLE_CHOICE HARD
`AtomicReference<Integer> r = new AtomicReference<>(1000); boolean ok = r.compareAndSet(1000, 1001);` What is `ok`?
OPTIONS:
(*) Usually `false`, because the references are compared
( ) Always `true`, because the numbers are equal
( ) Always `true`, because the compiler unboxes the numbers
( ) It does not compile, because `Integer` is not atomic
ANSWER: `compareAndSet` compares by identity. Each `1000` is boxed separately, and above 127 these are usually two different objects.
WHY: The correct way: `Integer old = r.get(); r.compareAndSet(old, old + 1)`. Or `AtomicInteger`, which compares the number itself. With 100 instead of 1000 it would work because of the cache, which makes the mistake hard to find.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class Main {
    public static void main(String[] args) {
        AtomicInteger n = new AtomicInteger(5);
        System.out.println(n.getAndIncrement() + " " + n.incrementAndGet() + " " + n.getAndAdd(3) + " " + n);
        System.out.println(n.compareAndSet(5, 0) + " " + n.accumulateAndGet(4, Math::min) + " "
                + n.getAndUpdate(x -> x * 10) + " " + n.get());

        ConcurrentSkipListMap<Integer, String> map = new ConcurrentSkipListMap<>(Map.of(3, "c", 1, "a", 2, "b"));
        for (Integer key : map.keySet()) {
            if (key == 1) map.remove(3);
        }
        System.out.println(map + " " + map.putIfAbsent(2, "x") + " " + map.pollFirstEntry());
    }
}
```
ANSWER: It prints `5 7 7 10`, `false 4 4 40` and `{1=a, 2=b} b 1=a`. Methods with `getAnd...` return the old value, those with `...AndGet` the new one. The comparison with 5 fails, as the value is 10. The skip list is sorted and may be changed during iteration.
WHY: `putIfAbsent` returns the existing value if there is one, otherwise `null`. This is how one recognises whether one's own value was entered.

## CODING MEDIUM
Write a method `boolean tryReserve(AtomicInteger free)` that takes one of the free places. The number must never become negative, even with many threads. Do not use a lock.
ANSWER: A CAS loop: read, give up at 0, otherwise try to replace by one less. If somebody was quicker, start again with the new value.
WHY: `if (free.get() > 0) free.decrementAndGet()` would be wrong: two threads can both see 1 and both subtract. A short form is `free.getAndUpdate(n -> n > 0 ? n - 1 : 0) > 0`; it does the same.
EXAMPLE:
```java
static boolean tryReserve(AtomicInteger free) {
    while (true) {
        int now = free.get();
        if (now <= 0) {
            return false;
        }
        if (free.compareAndSet(now, now - 1)) {
            return true;
        }
    }
}
```

## SCENARIO MEDIUM
A service assigns invoice numbers with a `static AtomicLong`, which is read from the database at the start: `max(number) + 1`. Since a second instance has been running, there are duplicate numbers. What do you suggest, and what do you need to clarify with the business?
ANSWER: Each instance has its own counter and both began at the same value. Atomic only means: within one process. The number must come from a common place. The simplest is a sequence of the database, together with a unique constraint on the column, so that a mistake is noticed immediately. The question to the business: may there be gaps? A sequence leaves some when a transaction is rolled back. If the numbers must be without gaps, one needs a table with the last number, which is locked and increased in the same transaction as the invoice; this is slower, because all wait for each other, but for invoices it is generally quick enough. Finally, the duplicates that already exist: find them, correct them together with accounting, and only then can the constraint be introduced.
WHY: Even with one instance, the solution was fragile: after a crash between assigning and saving, or during a release with two instances running briefly at the same time, duplicates would also have arisen.

# Subtopic: Multithreading and concurrency › Virtual threads

# Lesson

## TEXT Big picture
A virtual thread is a thread that belongs to the JVM and not to the operating system. It costs so little that one can have hundreds of thousands. The purpose: servers mostly wait, for databases and other services. A normal thread is expensive to let wait, so for years people wrote complicated asynchronous code. With virtual threads, since Java 21, you write simple code that waits, and it still scales. They do not make anything faster, but they allow more things to wait at the same time.

## TEXT Level 1: Basics
Think of a restaurant with few waiters and many tables. In the old model, each table had its own waiter who stood there while the guests ate. In the new model, a waiter takes the order and, while the kitchen is cooking, goes to the next table.

The waiters are the few real threads, called carriers. The tables are the virtual threads. Our example: 10,000 bikes report their position at the same time, and each report waits for the database.

## TABLE Key terms
| Term | Meaning | Small example |
| Platform thread | Thread of the operating system | The usual one |
| Virtual thread | Managed by the JVM | Thread.ofVirtual() |
| Carrier | Platform thread that carries a virtual one | About one per core |
| Mount, unmount | Get on, get off | Off while waiting |
| Pinning | Cannot get off | Native code |
| Thread per task | One thread for each task | newVirtualThreadPerTaskExecutor |

## CODE First example
10,000 tasks that each wait 100 milliseconds. With 200 normal threads, it would take 5 seconds; here it takes a fraction of that.
```java
long start = System.nanoTime();
AtomicInteger done = new AtomicInteger();
try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
    for (int i = 0; i < 10_000; i++) {
        executor.submit(() -> {
            Thread.sleep(100);              // stands for a call over the network
            return done.incrementAndGet();
        });
    }
}
long millis = (System.nanoTime() - start) / 1_000_000;
System.out.println(done.get() + " done, under 5 seconds: " + (millis < 5_000));
// 10000 done, under 5 seconds: true
```

## STEPS Level 2: Working knowledge
Using them:
1. Ask whether your tasks mostly wait. If they calculate, virtual threads bring nothing.
2. Create one per task. Never put them in a pool; they are throw-away products.
3. In Spring Boot from version 3.2 on: spring.threads.virtual.enabled=true.
4. Write simple, blocking code. No need for chains.
5. Limit access to scarce resources with a Semaphore, not by the number of threads.
6. Check ThreadLocal: with 100,000 threads, there are 100,000 copies of large objects.
7. On Java 21 to 23: replace synchronized around waiting calls by ReentrantLock.
8. Measure before and after with realistic load.

## DIAGRAM Waiting without occupying a thread
Virtual thread -> Carrier : gets on
Carrier -> Call to the database : starts
Call to the database -> Virtual thread parked : gets off
Virtual thread parked -> Other virtual thread : carrier is free
Other virtual thread -> Carrier : gets on
Call to the database -> Any carrier : answer is there
Any carrier -> Virtual thread : continues

## TEXT Level 3: Advanced
The stack of a virtual thread lies on the heap and grows as needed, from a few hundred bytes on. When it waits, the JVM moves it away from the carrier. The carriers form a ForkJoinPool with as many threads as cores.

Pinning means: the virtual thread cannot get off, and the carrier waits with it. Up to Java 23, this happened when waiting inside synchronized. JEP 491 solved this in Java 24. What remains are mainly frames of native code on the stack and special cases when loading and initialising classes. The JFR event jdk.VirtualThreadPinned shows them.

There is no time slicing. A virtual thread that only calculates keeps its carrier until it is finished. A few of them can hold up all others. Calculations belong in a pool with a fixed size.

The old limits by accident are gone. Before, 200 threads were also the upper limit for requests. Now 20,000 requests can reach the database at the same time, whose pool has 20 connections. Most then wait there and run into its time limit. So the limit must be set deliberately.

Virtual threads are always daemons, have the normal priority, and by default no name. A classic thread dump does not show them in a useful way; jcmd with Thread.dump_to_file does.

Scoped values, final since Java 25, are the lighter replacement for ThreadLocal: unchangeable, limited to a section of code. Structured concurrency, which treats several subtasks as one unit, was still a preview in Java 25. Check the state in your version.

## CODE Production example
Asking many bikes for their state, with at most a certain number of calls at the same time. It is better than a pool with 50 threads: the limit is stated where it belongs, at the access to the foreign system, and the rest of the task can run freely.
```java
final class FleetCheck {
    private final Semaphore permits;
    private final Function<String, Integer> battery;       // the call over the network

    FleetCheck(int atMost, Function<String, Integer> battery) {
        this.permits = new Semaphore(atMost);
        this.battery = battery;
    }

    /** Battery per bike; bikes that did not answer are missing. */
    Map<String, Integer> check(Collection<String> bikes) {
        Map<String, Integer> result = new ConcurrentHashMap<>();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (String bike : bikes) {
                executor.submit(() -> {
                    permits.acquire();
                    try {
                        result.put(bike, battery.apply(bike));
                    } catch (RuntimeException e) {
                        System.getLogger("fleet")
                                .log(System.Logger.Level.WARNING, "no answer from " + bike);
                    } finally {
                        permits.release();
                    }
                    return null;
                });
            }
        }                                                  // waits for all
        return result;
    }
}
```

## TABLE This or that
| Aspect | Platform threads in a pool | Virtual threads | Reactive code |
| Many waiting requests | Limited by the pool | Very many | Very many |
| Code | Simple | Simple | Chains, hard to debug |
| Calculating | Suitable | No advantage | Unsuitable |
| Limit | Size of the pool | Set it yourself | Backpressure built in |
| Choose when | CPU work | Requests that wait | Continuous data streams |

## TEXT Level 4: Architect
Virtual threads change the calculation, not the bottleneck. If the database is the limit, nothing becomes faster; the queue just moves. Examine first what the requests are waiting for.

For new services with blocking code, they are a good default today. An existing reactive service that runs well need not be rewritten. For a new one, the reasons for reactive code have become fewer.

Before switching over: check libraries for native code and large ThreadLocal values, set limits for each resource behind it, set time limits everywhere, and introduce it for one service first.

## TEXT A design decision
A service on Java 21 handles 300 requests per second, each waiting 400 milliseconds for partners. The Tomcat pool of 200 threads has little reserve at 120 busy ones. Option one: increase the pool to 800. Option two: switch on virtual threads. Option three: rewrite reactively.

The team chooses option two, with a semaphore per partner. Beforehand it replaces two synchronized blocks around HTTP calls, since on Java 21 they would pin. Option one would also have worked and would have been the smaller step if the libraries had not been ready. Option three would cost months for the same effect.

## LIST Common mistakes
- Virtual threads in a fixed pool. The advantage is lost. One per task.
- Using them for calculations. No gain, others are held up. A pool with the size of the cores.
- No limit for the database. Connections run out. Semaphore, time limits.
- Large buffers in ThreadLocal. Memory full. Pass as a parameter.
- Expecting single requests to become quicker. Only the throughput grows. Measure the right thing.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a virtual thread? | JVM, light, waiting is cheap |
| Working | Why not put them in a pool? | Cheap to create, limits differently |
| Advanced | What is pinning? | synchronized up to 23, native code, JFR |
| Architect | When do they not help? | CPU work, bottleneck behind it |

## LIST Remember
- They wait cheaply, they do not calculate faster.
- One per task, no pool.
- Simple blocking code is right again.
- Limit the resource, not the threads.
- synchronized pins only up to Java 23.
- Measure what the requests wait for.

# Questions

## THEORY MEDIUM
Why should one not put virtual threads in a pool, and how does one limit the number of simultaneous database accesses instead?
ANSWER: A pool exists to reuse something expensive. Virtual threads are cheap to create, and a pool with a fixed size would bring back exactly the limit one wanted to get rid of. In addition, old values in `ThreadLocal` would be passed from task to task. The limit belongs at the scarce resource: a `Semaphore` with, for example, 20 permissions around the access, or simply the connection pool of the database, at which virtual threads can wait cheaply. The rest of the task runs without a limit.
WHY: Waiting at the connection pool needs a sensible time limit, though. If 5,000 tasks wait for 20 connections, the last ones fail with a timeout; it is better to refuse some of them earlier.

## THEORY HARD
A service performs heavy image calculations and switches to virtual threads. Throughput stays the same, and simple requests become slower. Explain both.
ANSWER: The number of cores limits calculations. Whether 200 normal or 10,000 virtual threads share 8 cores, not more is calculated. The simple requests become slower, because virtual threads are not interrupted after a time slice: a calculation occupies its carrier until it waits or is finished. With 8 carriers, 8 images are enough to let all other virtual threads wait. With normal threads, the operating system shares out the time fairly. The solution: calculations in a pool of their own with about as many platform threads as cores, minus some reserve, and only the waiting parts in virtual threads.
WHY: The rule "one per task" only applies to tasks that mainly wait. `Thread.yield()` in the calculation would be a makeshift that one must not rely on.

## MULTIPLE_CHOICE HARD
A service runs on Java 25 with virtual threads. When does a waiting virtual thread still block its carrier?
OPTIONS:
( ) When it waits for a query inside a `synchronized` block
( ) When it waits for a `ReentrantLock` that is taken
( ) When it calls `Thread.sleep` inside a transaction
(*) When it waits in Java code that was called from native code
ANSWER: Since JEP 491 in Java 24, `synchronized` no longer pins in the usual cases. If there is a native frame on the stack, however, the JVM cannot move the thread away.
WHY: Many articles still advise replacing every `synchronized`. This was right for Java 21 to 23. The JFR event `jdk.VirtualThreadPinned` shows whether pinning really occurs in your service.

## CODING MEDIUM
Write a method that asks several servers for the same information and returns the first successful answer. The others should be cancelled. Use virtual threads.
ANSWER: `invokeAny` does exactly this: it returns the first success, ignores failures and interrupts the remaining tasks. Only if all fail does it throw an `ExecutionException`. The time limit applies to the whole.
WHY: Caution: this increases the load on the servers, since each request is asked several times. One often sends the second request only after a short time, when the first has not answered yet ("hedged request"). At the end of the `try` block, `close` waits for the interrupted tasks, so they must react to an interrupt.
EXAMPLE:
```java
static <T> T firstAnswer(Collection<? extends Callable<T>> servers, Duration limit)
        throws InterruptedException, ExecutionException, TimeoutException {
    try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
        return executor.invokeAny(servers, limit.toMillis(), TimeUnit.MILLISECONDS);
    }
}
```

## SCENARIO HARD
After switching a service to virtual threads, everything runs well in the test. In production, at a peak, hundreds of "Connection is not available, request timed out after 30000ms" appear, and a partner complains about 10 times as many simultaneous calls. What has happened, and what do you do?
ANSWER: Previously the 200 threads of the web server limited everything, without anyone having planned it. This limit is gone. At the peak, thousands of requests run at the same time, want one of 20 connections, and most run into the time limit. The partner receives the unlimited amount, too. Immediate measure: switch back, it is one setting. Then set limits deliberately: a semaphore per partner according to the agreement, a limit on simultaneous requests at the entrance with a quick 503, and a much shorter waiting time for connections, such as 2 seconds, so that the overload is visible early. I also check how long a request holds its connection; if it calls the partner within the transaction, that is the first thing I change. Afterwards, a load test with the amounts of the peak, including a slow partner, and introduction step by step.
WHY: The virtual threads were not the mistake; they only revealed that the size of the pool was an unwritten protection. Such hidden limits should be found before a change: what limits us today?
