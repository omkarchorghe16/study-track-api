# Topic: Core Java

# Subtopic: Multithreading and concurrency

# Lesson

## TEXT Big picture
A program with several threads does several things at the same time. This is necessary for two reasons: a server has to serve hundreds of users although each one mostly waits for the database, and modern processors have many cores that a single thread cannot use. Java has had threads since the first version. The difficulty is not starting them but sharing data. Two threads that change the same value can destroy it, and the error appears perhaps once a week, never in the test.

## TEXT Level 1: Basics
Think of a kitchen with several cooks. They are faster than one. But if two reach for the same pan, or one salts the soup that another has already salted, there is trouble. There are three ways out: each has his own pan (do not share), the pan is only looked at and never changed (unchangeable), or there is a rule about who may use it when (lock).

In this order, the ways become harder. Our example: rentals that are started and ended by many customers at the same time.

## TABLE Key terms
| Term | Meaning | In the bike rental |
| Process and thread | Program, and worker inside it | Service, request |
| Race condition | Result depends on who is faster | Two customers, one bike |
| Critical section | Part that only one may enter | Check and book |
| Atomic | All or nothing, not divisible | Counting up |
| Visibility | Do others see my change? | Flag to stop |
| Deadlock | Two wait for each other for ever | Two locks, crosswise |
| Thread pool | Workers that are used again | 20 for email |

## STEPS Level 2: Working knowledge
A sensible order when designing:
1. Ask whether several threads are necessary at all.
2. Share nothing: local variables, one object per request.
3. What must be shared should be unchangeable: records, List.copyOf.
4. If something has to change, use ready-made classes: ConcurrentHashMap, AtomicLong, BlockingQueue.
5. Only then write your own lock, small and in one class.
6. Start threads through an ExecutorService or virtual threads, not by hand.
7. Set a time limit for everything that waits.
8. Test with many threads, but do not rely on it: think it through.

## DIAGRAM How an update gets lost
Thread A -> Reads 5 : first
Thread B -> Reads 5 : at the same time
Reads 5 -> A calculates 6 : in A
Reads 5 -> B calculates 6 : in B
A calculates 6 -> Memory: 6 : writes
B calculates 6 -> Memory: 6 : overwrites, one lost

## TEXT Level 3: Advanced
There are three separate problems. Atomicity: count++ consists of reading, adding and writing. Visibility: a thread may keep a value in a register or cache, and another does not see the change. Order: compiler and processor rearrange statements as long as a single thread does not notice.

The Java memory model describes when a change is certain to be visible to others. The relation is called happens-before. It arises among other things through synchronized, volatile, starting and joining threads, and the classes in java.util.concurrent.

More threads are not always faster. For pure calculation, more threads than cores bring nothing. For waiting, many are useful, and since Java 21 virtual threads are made for this. The part that cannot be divided limits the gain: if 10 percent must run singly, it can never be more than ten times as fast (Amdahl's law).

## CODE Production example
The bike is booked by exactly one customer, without any lock of your own. An unchangeable state is exchanged as a whole, and compareAndSet only succeeds if nobody was quicker. All rules stand in one class.
```java
final class SharedBike {
    sealed interface State {}
    record Free() implements State {}
    record Rented(long customerId, Instant since) implements State {}

    private final AtomicReference<State> state = new AtomicReference<>(new Free());

    boolean rent(long customerId, Clock clock) {
        State now = state.get();
        return now instanceof Free
                && state.compareAndSet(now, new Rented(customerId, clock.instant()));
    }

    /** The duration, or empty if this customer has not rented the bike. */
    Optional<Duration> giveBack(long customerId, Clock clock) {
        State now = state.get();
        if (now instanceof Rented rented && rented.customerId() == customerId
                && state.compareAndSet(now, new Free())) {
            return Optional.of(Duration.between(rented.since(), clock.instant()));
        }
        return Optional.empty();
    }
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| What states does a thread have? | Thread lifecycle and creating threads |
| How do I get a result back? | Runnable, Callable and Future |
| How do I protect shared data? | synchronized, wait and notify |
| Why does the other one not see my change? | volatile and the Java Memory Model |
| Lock with a time limit? | Locks and ReentrantLock |
| How many threads? | Executor framework and thread pools |
| Several calls at once, then combine? | CompletableFuture |
| Why does everything hang? | Deadlock, livelock and starvation |
| Counting without a lock? | Atomic classes and concurrent collections |
| Thousands of waiting requests? | Virtual threads |

## TEXT Level 4: Architect
Most business applications solve concurrency in the database: transactions, unique keys, conditional updates. This is right, because several servers are running, and a lock in memory only protects one. In the code of the business, you should hardly ever see synchronized.

Every form of parallel work moves load. If the service sends 200 queries at once instead of 20, the database has to bear it. Limits belong at every place where work is accepted.

Order knowledge: concurrency belongs in a few, well-tested classes that a few people really understand.

## TEXT A design decision
Two customers tap the same bike at the same second. Option one: synchronized around the booking. Option two: a conditional update in the database. Option three: a queue per bike.

The team chooses option two, because three servers are running: UPDATE ... WHERE state = 'FREE' changes one row or none, and the number says who won. Option one would only be right on one server. Option three would be worthwhile if there were many steps per bike that had to happen strictly in order.

## LIST Common mistakes
- "It worked in the test." Races are rare. Think it through, load test.
- Sharing data although it is not necessary. Local variables, unchangeable objects.
- A lock around network calls. Everyone waits. Only around the memory access.
- Creating threads without a limit. Memory and database collapse. Pool, limit.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a race condition? | Example with reading and writing |
| Working | How do you avoid it? | Do not share, unchangeable, ready-made classes, lock |
| Advanced | What is happens-before? | Visibility, order, examples |
| Architect | How do you protect across servers? | Database, conditional update, unique key |

## LIST Remember
- Share nothing, change nothing, or protect.
- count++ is three steps.
- Visibility is a problem of its own.
- Ready-made classes before your own locks.
- Between servers, the database decides.

# Subtopic: Multithreading and concurrency › Thread lifecycle and creating threads

# Lesson

## TEXT Big picture
A thread is a worker in the program with its own stack of calls. The program begins with one, main, and can start more. Each goes through certain states: created, running, waiting, finished. Whoever knows these states can read a thread dump, the picture of all threads, and there one sees why a program is stuck. Creating threads by hand is rarely right today, but everything else is built on it.

## TEXT Level 1: Basics
Think of a taxi driver. Before the shift he has a contract but is not driving: NEW. On duty he is driving, or ready and waiting for a green light: RUNNABLE. In front of a closed barrier he cannot do anything: BLOCKED. He waits for a passenger, perhaps with a time limit: WAITING. After the shift he goes home, and this shift never begins again: TERMINATED.

Our example: a program that queries the battery of several bikes at the same time.

## TABLE Key terms
| Term | Meaning | Small example |
| start() | Begins a new thread | thread.start() |
| run() | The work itself | Called by the thread |
| join() | Wait until it is finished | thread.join() |
| sleep() | Pause, keeps locks | Thread.sleep(100) |
| interrupt() | Request to stop | thread.interrupt() |
| Daemon | Does not keep the program alive | setDaemon(true) |
| Thread dump | Picture of all threads | jstack, jcmd |

## CODE First example
Two workers run at the same time. join waits for both, so the last line certainly comes at the end.
```java
Runnable check = () -> System.out.println("checking in " + Thread.currentThread().getName());

Thread first = new Thread(check, "battery-1");
Thread second = Thread.ofPlatform().name("battery-2").unstarted(check);
System.out.println(first.getState());          // NEW
first.start();
second.start();
first.join();
second.join();
System.out.println(first.getState());          // TERMINATED
```

## STEPS Level 2: Working knowledge
The states and how one gets into them:
1. NEW: created, start not yet called.
2. RUNNABLE: running or waiting for a core. Waiting for the network with old input and output also shows as RUNNABLE.
3. BLOCKED: waits for a lock from synchronized.
4. WAITING: wait, join or park without a time limit.
5. TIMED_WAITING: the same with a time limit, or sleep.
6. TERMINATED: run has ended, normally or by an exception.

Rules for daily work:
7. Call start, not run. run would do the work in the current thread.
8. Give threads a name. You will need it in the log.
9. Start each thread only once.
10. For normal tasks take an ExecutorService, for waiting tasks virtual threads.

## DIAGRAM States of a thread
NEW -> RUNNABLE : start
RUNNABLE -> BLOCKED : lock taken
BLOCKED -> RUNNABLE : lock received
RUNNABLE -> WAITING : wait, join
WAITING -> RUNNABLE : notify, finished
RUNNABLE -> TIMED_WAITING : sleep
TIMED_WAITING -> RUNNABLE : time over
RUNNABLE -> TERMINATED : run ends

## TEXT Level 3: Advanced
Stopping is a request and not a command. interrupt sets a mark. If the thread is in sleep, wait or join, it wakes up with an InterruptedException, and the mark is deleted again. If it is calculating, it must check itself with Thread.currentThread().isInterrupted(). Whoever catches the exception and cannot pass it on sets the mark again. The old method stop is unusable: it would release locks in the middle of a change, and in current versions it only throws an exception.

An exception that nobody catches ends the thread but not the program. By default it is written to the error output. With an UncaughtExceptionHandler, it gets into the log.

A platform thread is a thread of the operating system. Its stack reserves about 1 megabyte of address space by default, and creating takes roughly 50 to 100 microseconds. A few thousand are possible, tens of thousands are not sensible. Virtual threads need a few kilobytes.

The program ends when the last thread that is not a daemon has ended. Daemon threads are simply cut off, without finally. So never let them write files.

ThreadLocal keeps a value per thread. In pools it survives from one task to the next. Always remove it in finally.

sleep keeps all locks. wait releases the lock of its object.

What a thread did before start is visible to the new one, and everything it did is visible to the one who waited with join. No volatile is needed for this.

## CODE Production example
A background worker that can be ended properly. It is better than while (true) with an ignored exception: it reacts to the request to stop, a single error does not kill it, and close waits only for a limited time.
```java
final class Heartbeat implements AutoCloseable {
    private final Thread thread;

    Heartbeat(Runnable beat, Duration interval, Consumer<Exception> onError) {
        this.thread = Thread.ofPlatform().name("heartbeat").daemon().unstarted(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    beat.run();
                } catch (RuntimeException e) {
                    onError.accept(e);                      // one failure must not end everything
                }
                try {
                    Thread.sleep(interval.toMillis());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();     // leaves the loop
                }
            }
        });
    }

    void start() {
        thread.start();
    }

    @Override
    public void close() {
        thread.interrupt();
        try {
            thread.join(Duration.ofSeconds(5));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
```

## TABLE This or that
| Aspect | extends Thread | Runnable and Thread | ExecutorService | Virtual thread |
| Separates task and worker | No | Yes | Yes | Yes |
| Reuse | No | No | Yes | Not necessary |
| Result and errors | By hand | By hand | Future | With an executor |
| Choose when | Never | Few long-running workers | Tasks, limited number | Many that wait |

## TEXT Level 4: Architect
Every thread you start needs an owner: who ends it, who notices when it dies, how many can there be? In applications, a framework should manage this. A new Thread in the middle of the code of a service is a finding in a review.

Ending properly is part of operation. If the platform sends the stop signal, threads must finish or give back their work within the given time. Test this, because otherwise each release cuts off something.

Thread names are a cheap tool for diagnosis: "mail-sender-3" in the dump says more than "Thread-47".

## TEXT A design decision
A service should tidy up old reservations every minute. Option one: an own thread with a loop. Option two: a ScheduledExecutorService. Option three: a job in the platform, such as a CronJob in Kubernetes.

The team chooses option two with a check in the database so that only one of the three instances works. An own thread would have to be written, tested and ended for the same result. Option three would be right for long work that should not burden the service, for example the monthly statement.

## LIST Common mistakes
- Calling run instead of start. Nothing runs in parallel. start.
- Swallowing InterruptedException. The thread cannot be ended. Set the mark again.
- Starting without a limit. Memory runs out. Pool or a limit.
- ThreadLocal without remove. Data of another customer. finally.
- Daemon threads for important writing. Cut off at the end. Normal threads and an orderly end.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | start or run? | New thread, or a normal call |
| Working | How do you stop a thread? | interrupt, check, set the mark again |
| Advanced | BLOCKED or WAITING? | Lock, waiting for a signal; thread dump |
| Architect | Who is allowed to start threads? | Framework, limits, orderly end |

## LIST Remember
- start once, never run.
- Stopping is a request.
- Names help in the dump.
- join also makes changes visible.
- sleep keeps the locks.
- Somebody must own each thread.

# Questions

## THEORY MEDIUM
How do you end a running thread properly, and why is there no `stop()` that one can use?
ANSWER: One asks it: `thread.interrupt()` sets a mark. The thread checks it regularly with `isInterrupted()`, and blocking methods such as `sleep` react with an `InterruptedException`. Then the thread tidies up and leaves its loop. `stop()` would end it at any point, for example in the middle of a transfer, and would release all locks; other threads would see half-finished data. For this reason it was disabled.
WHY: Whoever catches an `InterruptedException` must call `Thread.currentThread().interrupt()` or pass the exception on, because the mark is deleted when it is thrown. Otherwise, the outer loop learns nothing about the wish.

## THEORY HARD
In a thread dump you see 200 threads `BLOCKED` on the same lock and one thread `RUNNABLE` with `socketRead`. What do you conclude, and what do you do?
ANSWER: One thread holds the lock and is waiting for an answer from the network inside it; during this time, 199 others stand still. That it shows as `RUNNABLE` is misleading: waiting inside the operating system counts as running for Java. The dump names the class of the lock and the place. As an immediate measure, a restart or switching off the slow system helps. The correction: take the network call out of the `synchronized` block, only protect the access to the memory, and set a time limit for the call. I would take two or three dumps at an interval of a few seconds, to see whether it really is stuck or only often there.
WHY: A single dump is a snapshot. Only if the same thread stands at the same place in several is it the cause.

## MULTIPLE_CHOICE MEDIUM
What happens if `start()` is called twice on the same thread object?
OPTIONS:
( ) The task runs twice, one after the other
( ) The second call is ignored as long as the first is running
(*) The second call throws an `IllegalThreadStateException`
( ) The second call starts another thread with the same name
ANSWER: `start` is only permitted in the state `NEW`. Afterwards, no matter whether it is running or finished, the exception follows.
WHY: Whoever wants to repeat a task creates a new thread, or better, submits the same `Runnable` again to an `ExecutorService`. Task and worker are two different things.

## MULTIPLE_CHOICE MEDIUM
A method calls `Thread.sleep(5000)` within a `synchronized` block. What applies during these five seconds?
OPTIONS:
(*) The lock stays taken, and others wait for it
( ) The lock is released and taken again afterwards
( ) The lock is released if another thread asks for it
( ) The JVM prevents this with an exception
ANSWER: `sleep` does not know anything about locks and releases none. `wait` is different: it releases the lock of its object until it is woken.
WHY: A `sleep` inside a lock is nearly always a mistake. If one waits for a condition, `wait` or a `Condition` is right, otherwise the pause belongs outside the block.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
public class Main {
    public static void main(String[] args) throws InterruptedException {
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(60_000);
                System.out.println("slept");
            } catch (InterruptedException e) {
                System.out.println("woken " + Thread.currentThread().isInterrupted());
                Thread.currentThread().interrupt();
                System.out.println(Thread.currentThread().isInterrupted());
            }
        });
        System.out.println(t.getState() + " " + t.isAlive());
        t.start();
        t.interrupt();
        t.join();
        System.out.println(t.getState() + " " + t.isAlive());
    }
}
```
ANSWER: It prints `NEW false`, `woken false`, `true` and `TERMINATED false`. When the exception is thrown, the mark is deleted, so `isInterrupted` first returns `false`. After setting it again, it is `true`. It does not matter whether the request comes before or during `sleep`: the mark remains until `sleep` notices it.
WHY: `join` ensures that the last line really comes at the end and that the thread has ended. Without it, the order would be random.

## CODING MEDIUM
Write a method that runs several tasks at the same time, each in its own thread, and returns only when all are finished. If one or more fail, the first error should be thrown at the end.
ANSWER: All threads are started first, and only then does the method wait; otherwise they would run one after another. Errors are collected in a queue that is safe for threads, because an exception in a thread does not reach the caller by itself.
WHY: In practice one takes an `ExecutorService` with `invokeAll`, which already does exactly this. By hand, one sees what it takes off your hands: collecting errors, waiting, reacting to interruption.
EXAMPLE:
```java
static void runAll(List<Runnable> tasks) throws InterruptedException {
    Queue<RuntimeException> errors = new ConcurrentLinkedQueue<>();
    List<Thread> threads = new ArrayList<>();
    for (Runnable task : tasks) {
        threads.add(Thread.ofPlatform().start(() -> {
            try {
                task.run();
            } catch (RuntimeException e) {
                errors.add(e);
            }
        }));
    }
    for (Thread thread : threads) {
        thread.join();
    }
    RuntimeException first = errors.poll();
    if (first != null) {
        errors.forEach(first::addSuppressed);
        throw first;
    }
}
```

## SCENARIO MEDIUM
Since a release, a service has been running into "OutOfMemoryError: unable to create native thread" after a few hours. The heap is only half full. How do you search, and what is the likely solution?
ANSWER: The message is about threads of the operating system and not about the heap. I look at the number of threads over time, by the metric `jvm.threads.live`, and take a thread dump. If there are thousands with similar names, such as `pool-1734-thread-1`, somewhere a new pool is created per request and never closed. The search in the changes of the release for `newFixedThreadPool`, `new Thread` or a new HTTP client per call usually finds it. The solution: create the pool once, as a field or a bean, and close it at the end of the program; or for tasks that wait, virtual threads. Raising the limit of the operating system would only postpone the failure. Afterwards I set an alarm on the number of threads.
WHY: Telling names for threads would have shown the culprit at once. This is a good occasion to give every pool a name.

# Subtopic: Multithreading and concurrency › Runnable, Callable and Future

# Lesson

## TEXT Big picture
Three small interfaces separate the question "what is to be done?" from "who does it?". Runnable is a task without a result, Callable one with a result that may also fail. Future is the receipt: you get it when handing in the task and exchange it later for the result. Before Java 5 there was only Runnable, and everybody invented their own way to get a result out of a thread, usually with shared variables and mistakes.

## TEXT Level 1: Basics
Think of a dry cleaner's. You hand in a coat and receive a ticket. The coat is not ready yet, but you can do other things meanwhile. With the ticket you fetch it later. If you come too early, you wait. If the coat was ruined, you learn about it when collecting.

The ticket is the Future. Our example: asking for a price and the weather at the same time.

## TABLE Key terms
| Term | Meaning | Small example |
| Runnable | Task without a result | void run() |
| Callable | Task with a result, may throw | V call() throws Exception |
| submit | Hand in, get a receipt | pool.submit(task) |
| get | Collect, waits if necessary | future.get(2, SECONDS) |
| cancel | Withdraw the task | future.cancel(true) |
| ExecutionException | Error in the task, wrapped | getCause() |

## CODE First example
Both tasks run at the same time. Altogether, it takes about as long as the slower one.
```java
try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
    Future<Integer> price = pool.submit(() -> {
        Thread.sleep(100);
        return 450;
    });
    Future<String> weather = pool.submit(() -> "sunny");

    System.out.println("meanwhile other work");
    System.out.println(weather.get() + ", " + price.get() + " cents");   // sunny, 450 cents
}
```

## STEPS Level 2: Working knowledge
Working with a Future:
1. Take Callable if you need a result or if a checked exception may occur.
2. Hand in all tasks first, only then call get. Otherwise, they run one after another.
3. Always give get a time limit.
4. After a TimeoutException, call cancel(true), or the task continues to run for nothing.
5. An error in the task comes as an ExecutionException. The real one is in getCause.
6. If nobody calls get, nobody learns about the error.
7. For several of the same kind: invokeAll waits for all, invokeAny takes the first success.
8. Since Java 19: state, resultNow and exceptionNow for finished tasks.

## DIAGRAM Way of a task
Caller -> ExecutorService : submit(callable)
ExecutorService -> Future : returns at once
ExecutorService -> Worker : takes the task
Worker -> Future : result or error
Caller -> Future : get, waits
Future -> Caller : value or ExecutionException

## TEXT Level 3: Advanced
execute and submit differ in case of an error. With execute, the exception ends the worker and appears at the UncaughtExceptionHandler. With submit, it disappears in the Future. This is the most frequent reason for "the task simply does nothing".

cancel(true) only sends an interrupt. A task that does not react to it continues to run, although isCancelled says true and get throws a CancellationException. cancel(false) only prevents a task that has not yet started.

A time limit in get concerns only the waiting, not the task. If several get calls stand one after another with 2 seconds each, the whole can take 2 seconds times their number. For a common limit, calculate the remaining time or use invokeAll with a limit.

FutureTask is both: Runnable and Future. With it, one can hand a task to a normal thread and still collect the result.

A lambda without a result can be Runnable, one with a result Callable. If the block throws a checked exception and returns nothing, submit does not compile until you add return null.

Waiting for a Future inside a task of the same pool can block everything: all workers wait for tasks for which no worker is free.

Future has no "and then". Whoever wants to connect steps without waiting takes CompletableFuture. With virtual threads, simple waiting is cheap again, and Future is enough in many cases.

## CODE Production example
Several offers are asked for at the same time with a common time limit. It is better than get one after another: the total time is limited, late tasks are cancelled, and an error at one provider does not destroy the rest.
```java
record Offer(String provider, long cents) {}

static List<Offer> offersWithin(Duration limit, List<Callable<Offer>> providers, ExecutorService pool)
        throws InterruptedException {
    List<Offer> offers = new ArrayList<>();
    // invokeAll cancels everything that is not finished when the time is over
    for (Future<Offer> future : pool.invokeAll(providers, limit.toMillis(), TimeUnit.MILLISECONDS)) {
        switch (future.state()) {
            case SUCCESS -> offers.add(future.resultNow());
            case FAILED -> System.getLogger("offers")
                    .log(System.Logger.Level.WARNING, "provider failed", future.exceptionNow());
            case CANCELLED -> System.getLogger("offers")
                    .log(System.Logger.Level.WARNING, "provider too slow");
            case RUNNING -> throw new IllegalStateException("invokeAll returned too early");
        }
    }
    offers.sort(Comparator.comparingLong(Offer::cents));
    return offers;
}
```

## TABLE This or that
| Aspect | Runnable | Callable | CompletableFuture |
| Result | None | Yes | Yes |
| Checked exceptions | No | Yes | Only wrapped |
| Next step | By hand | get, waits | thenApply, without waiting |
| Combine several | By hand | invokeAll | allOf, thenCombine |
| Choose when | Trigger something | Value from a task | Chains of steps |

## TEXT Level 4: Architect
Working in the background within a request must have an answer to: what happens if the service restarts now? A Future lives only in memory. If the task must not get lost, it belongs in a table or queue.

Parallel calls shorten the waiting time but multiply the load. If each request asks five systems at once, a service with 200 requests per second creates 1,000 calls. Check the limits of those behind it, and set one per target.

Decide per result whether it is necessary. The price is necessary, the weather is nice to have. For optional ones, a short limit and a default value are right.

## TEXT A design decision
A page needs data from four systems that take 100 to 300 milliseconds each. Option one: one after another. Option two: four Futures. Option three: a page that loads the parts later.

The team chooses option two: together 300 instead of 800 milliseconds, with virtual threads and a limit of one second. Two of the four are optional and are left out if late. If one system took five seconds, option three would be better, since the user would then see the rest at once.

## LIST Common mistakes
- submit and get in the same loop. No parallel work. Two loops.
- get without a time limit. Hangs for ever. Always a limit.
- Ignoring the Future. Errors disappear. get, or handle errors in the task.
- Not cancelling after a timeout. Workers are used up. cancel(true).
- Waiting inside the same pool. Everything stands still. A pool of its own.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Runnable or Callable? | Result, checked exceptions |
| Working | How do you get the error of a task? | ExecutionException, getCause |
| Advanced | What does cancel(true) really do? | Interrupt; the task must cooperate |
| Architect | When is a Future not enough? | Restart, loss, chains of steps |

## LIST Remember
- Hand in all first, then collect.
- get always with a limit.
- The error is in the receipt.
- cancel is a request.
- Never wait in your own pool.
- In memory means: gone after a restart.

# Questions

## THEORY MEDIUM
A task is started with `pool.submit(...)`. It throws an exception, but nothing appears in the log. Why, and how do you change that?
ANSWER: `submit` packs the task and catches every exception, in order to store it in the `Future`. It is only thrown when somebody calls `get()`, as an `ExecutionException` with the original as its cause. If nobody asks the `Future`, the error is lost. Ways out: evaluate the `Future`; catch and log errors in the task itself; use `execute` for tasks without a result, there the exception reaches the `UncaughtExceptionHandler`; or override `afterExecute` in a `ThreadPoolExecutor` of your own.
WHY: The same is true for `ScheduledExecutorService`, where it is even worse: after an exception, the regular task is never run again, without any message.

## MULTIPLE_CHOICE HARD
A pool has 2 threads. Two tasks are running, and each of them submits a further task to the same pool and calls `get()` on it. What happens?
OPTIONS:
( ) The pool creates additional threads for the inner tasks
( ) The inner tasks run in the thread that is waiting
( ) `get()` throws an `ExecutionException`, because no thread is free
(*) All stand still for ever, because the inner tasks never get a thread
ANSWER: Both workers are waiting, and the inner tasks lie in the queue. Nobody can work on them. This is called a thread starvation deadlock.
WHY: With a larger pool, it only occurs under load, so usually in production. Separate pools for outer and inner tasks, `CompletableFuture` without waiting, or virtual threads solve it. `ForkJoinPool` handles the case specially with `join`.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args) throws Exception {
        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<Integer> bad = pool.submit(() -> Integer.parseInt("x"));
            Future<?> none = pool.submit(() -> { });
            try {
                bad.get();
            } catch (ExecutionException e) {
                System.out.println(e.getCause().getClass().getSimpleName());
            }
            System.out.println(none.get() + " " + bad.isDone() + " " + bad.state());
            List<Callable<String>> tasks = List.of(() -> { throw new Exception("no"); }, () -> "second");
            System.out.println(pool.invokeAny(tasks));
        }
    }
}
```
ANSWER: It prints `NumberFormatException`, `null true FAILED` and `second`. The error of the task is wrapped. The `Future` of a `Runnable` returns `null`. A failed task also counts as finished (`isDone`). `invokeAny` returns the first successful result and ignores failures as long as one succeeds.
WHY: `isDone` says nothing about success. Since Java 19, `state()` makes the difference visible: `SUCCESS`, `FAILED`, `CANCELLED` or `RUNNING`.

## CODING MEDIUM
Write a method that carries out a list of tasks in a given pool and collects all results in the order of the tasks. If one fails, the others should be cancelled and its original exception thrown.
ANSWER: First all are submitted, then the results are collected in order. If there is an error, the cause is unpacked. In `finally`, all are cancelled that have not finished; for finished ones, `cancel` has no effect.
WHY: The weakness: if the last task fails immediately, the method first waits for the earlier ones. An `ExecutorCompletionService` returns results in the order in which they finish and notices errors earlier. Structured concurrency in newer Java versions makes exactly this pattern part of the language library.
EXAMPLE:
```java
static <T> List<T> allOrNothing(List<? extends Callable<T>> tasks, ExecutorService pool)
        throws Exception {
    List<Future<T>> futures = new ArrayList<>();
    try {
        for (Callable<T> task : tasks) {
            futures.add(pool.submit(task));
        }
        List<T> results = new ArrayList<>(futures.size());
        for (Future<T> future : futures) {
            results.add(future.get());
        }
        return results;
    } catch (ExecutionException e) {
        if (e.getCause() instanceof Exception original) {
            throw original;
        }
        throw e;                                    // an Error, for example
    } finally {
        futures.forEach(future -> future.cancel(true));
    }
}
```

## SCENARIO HARD
A page asks five systems with `submit` and then calls `get(2, SECONDS)` for each in turn. Users sometimes wait 10 seconds, and after an hour with a slow system, the whole service does not respond any more. Explain both and improve it.
ANSWER: The limits add up: if each of the five uses its time, it is 10 seconds in the worst case. One common point in time is needed: calculate the deadline at the beginning and pass only the remaining time to each `get`, or `invokeAll` with a limit. The second problem: after the timeout, the tasks continue to run, because nobody cancels them. Each occupies a worker until the slow system answers. After an hour, all workers are waiting, and the queue grows. So: `cancel(true)` after the limit, and above all time limits in the HTTP client itself, since blocking reads often do not react to an interrupt. In addition, a pool or a limit of its own per target system, so that one slow system does not take the workers of all the others, and a circuit breaker for longer failures. Optional parts get a default value.
WHY: A time limit at the caller does not end the work, it only ends the waiting. This difference is behind many failures that spread from one system to the next.

# Subtopic: Multithreading and concurrency › synchronized, wait and notify

# Lesson

## TEXT Big picture
synchronized is the oldest tool in Java for protecting shared data. Only one thread at a time may enter a protected block; the others wait outside. In addition, it ensures that everyone sees the changes of the previous one. With wait and notify, threads can wait for a condition, such as "something is in the queue". Today, one seldom writes this oneself, since there are ready-made classes. But they are built on the same ideas, and interviews ask for them.

## TEXT Level 1: Basics
Think of a changing room with one key. Whoever has the key goes in and locks. The others wait. When coming out, the key is hung up again, and the next one goes in.

wait is like this: you are inside but notice that the hot water is missing. You go out, hang up the key and lie down until someone calls "hot water!" (notify). Then you queue for the key again. Our example: a station with a limited number of docks.

## TABLE Key terms
| Term | Meaning | Small example |
| Monitor | The lock that every object has | synchronized (this) |
| Critical section | Protected block | Check and change |
| Reentrant | Holder may enter again | Method calls another |
| wait | Release the lock and sleep | Dock is full |
| notify, notifyAll | Wake one or all | Dock became free |
| Spurious wakeup | Waking without a reason | Therefore while |

## CODE First example
Without synchronized, additions would get lost. Reading is protected, too, because otherwise an old value could be seen.
```java
class Counter {
    private int value;

    synchronized void add() {
        value++;
    }

    synchronized int value() {
        return value;
    }
}

Counter counter = new Counter();
Runnable work = () -> {
    for (int i = 0; i < 100_000; i++) {
        counter.add();
    }
};
Thread a = new Thread(work);
Thread b = new Thread(work);
a.start();
b.start();
a.join();
b.join();
System.out.println(counter.value());          // 200000
```

## STEPS Level 2: Working knowledge
Using it correctly:
1. Decide which data belongs together, and give it one lock.
2. Every access to this data uses this lock, reading as well.
3. Prefer a private lock object: private final Object lock = new Object(). Others cannot take it from outside.
4. Keep the block short. No network, no files, no foreign code inside.
5. On a method, synchronized means the lock of this, on a static one the class object.
6. For waiting: always in a while loop that checks the condition.
7. Call wait and notify only while holding the lock.
8. Prefer notifyAll. notify can wake the wrong one.
9. Before writing it: is there a BlockingQueue, a Semaphore or a CountDownLatch for it?

## DIAGRAM Waiting for a free dock
Thread A -> Lock of the station : receives it
Lock of the station -> Is a dock free? : checks
Is a dock free? -> wait() : no
wait() -> Lock of the station : released, sleeps
Is a dock free? -> Park the bike : yes
Thread B -> notifyAll() : takes a bike out
notifyAll() -> wait() : wakes

## TEXT Level 3: Advanced
A lock guarantees two things: exclusion and visibility. When releasing, everything that the thread changed becomes visible to the next one that takes the same lock. "The same" is decisive: two threads with different locks do not protect each other.

Therefore, choose the lock object with care. Not a String literal, not an Integer: they can be shared with completely foreign code. Not a field that is replaced, since the lock then changes. Hence final.

Locks are reentrant: a thread that holds one may take it again. Otherwise, a synchronized method could not call another of the same object.

Why while and not if with wait? Three reasons: a thread can wake without a notify; between waking and receiving the lock, another can have taken the free dock; and notifyAll wakes some whose condition is not fulfilled.

An exception in the block releases the lock. This is practical, but dangerous: half-changed data becomes visible to others. First calculate, then change.

Costs: without competition, a lock takes a few nanoseconds. With strong competition, threads must be put to sleep and woken, which costs microseconds, and the work effectively runs singly.

synchronized knows no time limit and cannot be interrupted while waiting. If you need this, take ReentrantLock.

With virtual threads, blocking inside synchronized pinned the carrier thread up to Java 23. Since Java 24, this restriction no longer exists in most cases.

Foreign code within a lock, such as listeners, is a classic cause of deadlocks. Copy the list inside the lock and call outside.

## CODE Production example
A station with a limited number of docks and a time limit for waiting. It is better than the simple version with wait(): nobody waits for ever, the condition is checked again after each waking, and the lock is private, so nobody can block it from outside.
```java
final class Station {
    private final Object lock = new Object();
    private final Deque<String> bikes = new ArrayDeque<>();
    private final int docks;

    Station(int docks) {
        this.docks = docks;
    }

    /** False if no dock became free in time. */
    boolean park(String bike, Duration patience) throws InterruptedException {
        long deadline = System.nanoTime() + patience.toNanos();
        synchronized (lock) {
            while (bikes.size() == docks) {
                long left = deadline - System.nanoTime();
                if (left <= 0) {
                    return false;
                }
                TimeUnit.NANOSECONDS.timedWait(lock, left);
            }
            bikes.addLast(bike);
            lock.notifyAll();                  // somebody may be waiting for a bike
            return true;
        }
    }

    String take() throws InterruptedException {
        synchronized (lock) {
            while (bikes.isEmpty()) {
                lock.wait();
            }
            String bike = bikes.removeFirst();
            lock.notifyAll();                  // somebody may be waiting for a dock
            return bike;
        }
    }
}
```

## TABLE This or that
| Aspect | synchronized | ReentrantLock | Atomic classes |
| Release | Automatic | In finally by hand | Nothing to release |
| Time limit | No | Yes | Not necessary |
| Several conditions | No, one per object | Yes | No |
| Good for | Short sections | Special wishes | One single value |
| Choose when | Default for own locks | tryLock, fairness | Counter, flag |

## TEXT Level 4: Architect
synchronized in the code of the business is often a warning sign. Either the state should not be in memory at all but in the database, or it belongs in a small class of its own.

Locks do not grow with the hardware. If a section takes 1 millisecond and all requests go through it, 1,000 per second is the upper limit, no matter how many cores. Look for such places before buying larger servers.

Document which lock protects which fields. The annotation @GuardedBy with Error Prone even checks it while compiling.

## TEXT A design decision
A statistics class is updated by each request and read once a minute. Option one: synchronized on all methods. Option two: ConcurrentHashMap with LongAdder. Option three: each request sends an event to a queue, and one thread updates.

The team chooses option two: updates hardly disturb each other, and a slightly inexact picture is enough for statistics. If several values had to fit together exactly at every moment, option one would be the simplest correct way, and with 200 requests per second it would also be quick enough.

## LIST Common mistakes
- Only protecting writing. Readers see old values. The same lock for both.
- if instead of while with wait. Continues although the condition does not hold. while.
- A new lock per call, synchronized (new Object()). Protects nothing. A final field.
- Network calls in the block. All stand still. Only the memory access.
- notify with several conditions. The wrong one wakes, everyone sleeps. notifyAll.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does synchronized do? | One at a time, visibility |
| Working | Which lock does a static method use? | The class object |
| Advanced | Why while around wait? | Spurious waking, competition, notifyAll |
| Architect | What limits a system with one lock? | Duration of the section, throughput |

## LIST Remember
- Same data, same lock.
- Reading needs it, too.
- Private, final lock object.
- Short, without foreign code.
- wait only in while.
- Ready-made classes first.

# Questions

## THEORY HARD
A class has `synchronized void add()` and `static synchronized void reset()`, and both change the same static counter. Is this safe?
ANSWER: No. `add` locks the object (`this`), `reset` locks the class object. These are two different locks, so both methods can run at the same time. And two different objects do not even exclude each other in `add`. The static counter needs one lock for all: a `private static final Object LOCK`, or both methods `static synchronized`, or an `AtomicInteger`.
WHY: The question to ask is always: which data, which lock? The word `synchronized` alone says nothing. A lock only protects from those who use the same one.

## MULTIPLE_CHOICE MEDIUM
Which object is a good lock?
OPTIONS:
( ) `private String lock = "LOCK";`
(*) `private final Object lock = new Object();`
( ) `private Integer lock = 0;`
( ) `public final Object lock = new Object();`
ANSWER: It belongs only to this object, is never replaced, and nobody outside can take it. A text literal and a small `Integer` are shared throughout the JVM, so foreign code could use the same lock.
WHY: With `synchronized (this)`, the lock is also publicly accessible: whoever has the object can hold it for as long as they like. For small internal classes this is acceptable.

## MULTIPLE_CHOICE HARD
What happens if a thread calls `lock.wait()` without being in `synchronized (lock)`?
OPTIONS:
( ) It waits, but can only be woken by an interrupt
( ) It waits until the lock is free and then continues
( ) The compiler reports an error
(*) An `IllegalMonitorStateException` is thrown
ANSWER: `wait` releases the lock of the object. Whoever does not hold it cannot release it. The check only takes place while running.
WHY: The demand has a reason: if one could check the condition and wait without the lock, the `notify` could come exactly in between and be lost. The thread would then sleep for ever ("lost wakeup").

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;

public class Main {
    private final List<String> log = new ArrayList<>();

    synchronized void outer() {
        log.add("outer");
        inner();
        try {
            fail();
        } catch (IllegalStateException e) {
            log.add("caught " + Thread.holdsLock(this));
        }
    }

    synchronized void inner() { log.add("inner"); }

    synchronized void fail() { throw new IllegalStateException(); }

    public static void main(String[] args) throws InterruptedException {
        Main m = new Main();
        m.outer();
        System.out.println(m.log + " " + Thread.holdsLock(m));
        Thread t = new Thread(m::inner);
        t.start();
        t.join();
        System.out.println(m.log.size());
    }
}
```
ANSWER: It prints `[outer, inner, caught true] false` and `4`. A thread may take a lock that it already holds again. The exception leaves `fail` and gives back only this one level; `outer` still holds the lock. After `outer`, it is completely free, so the second thread can enter.
WHY: The JVM counts how often the holder has entered. Only when the counter is at zero again is the lock free.

## CODING MEDIUM
Write a simple gate: any number of threads wait in `await()` until another thread has called `open()`. Afterwards, everybody passes at once.
ANSWER: The state is a `boolean` that is protected by a private lock. `await` checks it in a loop, `open` sets it and wakes all. Whoever comes later sees `open = true` and does not wait at all.
WHY: With `notify` instead of `notifyAll`, only one would pass. Without the state, only with `wait` and `notifyAll`, a thread that comes after `open` would wait for ever. In practice, one uses `new CountDownLatch(1)`.
EXAMPLE:
```java
final class Gate {
    private final Object lock = new Object();
    private boolean open;

    void await() throws InterruptedException {
        synchronized (lock) {
            while (!open) {
                lock.wait();
            }
        }
    }

    void open() {
        synchronized (lock) {
            open = true;
            lock.notifyAll();
        }
    }
}
```

## SCENARIO MEDIUM
A service manages 40 requests per second, although the server is only 10 percent busy. In the code you find `synchronized String render(Report r)`, which takes about 25 milliseconds and writes into a shared buffer. Explain the figure and improve it.
ANSWER: Only one thread at a time may enter `render`. 1,000 milliseconds divided by 25 gives exactly 40 per second; all other cores stand idle. The lock exists because of the shared buffer. The best solution is to share nothing: each call creates its own buffer as a local variable, and `synchronized` disappears completely. Creating a buffer costs microseconds, not milliseconds. If the object behind it is really expensive, a small pool or one object per thread would be possible. Before the change, I confirm with a thread dump that many threads are `BLOCKED` at this point, and measure the throughput again afterwards. I also check whether anything else in the class is protected by the lock.
WHY: Throughput equals one divided by the duration in the lock: this simple calculation often reveals the bottleneck before any tool is started. More servers would have hidden the problem expensively.

# Subtopic: Multithreading and concurrency › volatile and the Java Memory Model

# Lesson

## TEXT Big picture
If one thread writes a value, does another see it? Surprisingly, the answer is: not necessarily. Processors have caches, and compilers rearrange statements and keep values in registers, because this makes programs many times faster. The Java Memory Model is the contract about it: it says under which conditions a change is certain to be visible. volatile is the smallest tool for this purpose. It ensures visibility and order, but it does not make any calculation indivisible.

## TEXT Level 1: Basics
Think of colleagues who each have a notebook. A board hangs on the wall. For speed, everyone mostly works with their notebook and looks at the board only now and then. If you note something in your notebook, nobody else sees it.

volatile says: write this value on the board immediately, and look at the board each time before reading. This is somewhat slower, but everyone sees the same thing. Our example: a switch that ends a worker.

## TABLE Key terms
| Term | Meaning | Small example |
| Visibility | Others see the change | stop = true |
| Reordering | Statements in another order | By compiler and processor |
| happens-before | Certain to be visible | Unlock before the next lock |
| volatile | Always read and write the shared value | volatile boolean stop |
| Data race | Unprotected access, at least one writes | Result is open |
| Safe publication | Pass on an object properly | final, volatile, lock |

## CODE First example
Without volatile, the loop could run for ever: the JIT compiler may read the value once and never again.
```java
class Worker implements Runnable {
    private volatile boolean stopped;           // visible to everyone
    private long rounds;                        // only used by this thread

    @Override
    public void run() {
        while (!stopped) {
            rounds++;
        }
    }

    void stop() {
        stopped = true;
    }
}

Worker worker = new Worker();
Thread thread = new Thread(worker);
thread.start();
Thread.sleep(50);
worker.stop();
thread.join(2_000);
System.out.println(thread.isAlive());           // false
```

## STEPS Level 2: Working knowledge
When a change is certain to be visible (happens-before):
1. Within a thread: every earlier statement for a later one.
2. Releasing a lock, for everyone who takes the same one afterwards.
3. Writing a volatile variable, for everyone who reads it afterwards.
4. Thread.start, for the new thread.
5. The end of a thread, for the one who waited with join.
6. put into a concurrent collection, for the one who gets the element out.
7. The end of a constructor, for final fields.
8. It is transitive: whatever was before the write is also visible after the read.

Use volatile for: a flag, a reference to an unchangeable object that is replaced. Not for: counters, or several values that belong together.

## DIAGRAM What volatile carries along
Thread A: data = 42 -> Thread A: ready = true : before it
Thread A: ready = true -> Main memory : volatile write
Main memory -> Thread B: reads ready : volatile read
Thread B: reads ready -> Thread B: sees true : then
Thread B: sees true -> Thread B: reads data 42 : certain

## TEXT Level 3: Advanced
volatile does not make count++ safe. Reading and writing are each visible, but between them another thread can write.

The example with ready and data is the core: data is a normal variable, but because it was written before the volatile ready, whoever sees ready = true also sees data = 42. Without volatile, B could see true and still read 0, since the two writes may be swapped.

Double-checked locking is the classic question. A lazily created object is checked first without a lock, then with one. Without volatile, this is broken: another thread may see the reference before the fields of the object are written. With volatile it is correct. Simpler is a static nested class as a holder.

Values of type long and double without volatile may be written in two halves on 32-bit systems. With volatile, they are always whole.

For arrays, volatile only concerns the reference, not the elements. For these there is AtomicIntegerArray or VarHandle.

A volatile read costs hardly more than a normal one on x86. Writing costs more, since the processor must empty its buffer. More expensive is competition for the same cache line: two variables next to each other that are changed by different threads slow each other down (false sharing).

On ARM processors, as in newer Macs and cloud servers, reorderings appear that never showed on x86. Code with a data race that ran for years can fail after moving.

A println in the loop often makes an error invisible, because it takes a lock. So searching with output changes the behaviour.

## CODE Production example
A configuration that can be replaced while running. All values belong together in an unchangeable record, and only the reference is volatile. It is better than several volatile fields: a reader never sees the new limit with the old price. For a calculation, the reference is read once into a local variable.
```java
record Pricing(long centsPerMinute, int freeMinutes, long maxCents) {}

final class PriceService {
    private volatile Pricing pricing;

    PriceService(Pricing initial) {
        this.pricing = Objects.requireNonNull(initial);
    }

    void replace(Pricing next) {
        pricing = Objects.requireNonNull(next);      // visible to all, as a whole
    }

    long price(int minutes) {
        Pricing now = pricing;                       // one read: the same version throughout
        long billable = Math.max(0, minutes - now.freeMinutes());
        return Math.min(billable * now.centsPerMinute(), now.maxCents());
    }
}
```

## TABLE This or that
| Aspect | volatile | synchronized | AtomicInteger |
| Visibility | Yes | Yes | Yes |
| Several steps as one | No | Yes | One value, compareAndSet |
| Waiting | Never | Yes | Never |
| Choose when | Flag, replace a reference | Several fields together | Counter |

## TEXT Level 4: Architect
The same question exists between servers. If one writes to the database, does another read the new value from a replica? If a configuration is changed, when does each instance see it? There, too, there are contracts, called consistency models, and there, too, the convenient assumption "at once, everywhere" is wrong.

In business code, nobody should have to think about the memory model. Use classes that take care of it. If you find volatile outside of a few basic classes, ask why.

Unchangeable objects are the most elegant answer: whoever sees the reference safely sees everything.

## TEXT A design decision
Feature flags should take effect without a restart. Option one: a volatile reference to a map that a job replaces every 30 seconds. Option two: ask Redis at each access. Option three: a push channel to all instances.

The team chooses option one. Reading costs nothing, and a delay of up to 30 seconds does not matter for introducing features. The instances may briefly differ, and everybody knows this. For an emergency switch that must take effect in one second, option three would be added.

## LIST Common mistakes
- volatile int with ++. Steps get lost. AtomicInteger.
- Several volatile fields that belong together. A mixture is visible. One unchangeable object.
- Assuming "it is visible sometime anyway". Possibly never. Provide happens-before.
- Double-checked locking without volatile. Half-finished object. volatile or a holder class.
- Testing only on one kind of processor. Errors appear on ARM. Correct by rules, not by trying.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does volatile do? | Visibility, no indivisible steps |
| Working | When is it enough? | Flag, replacing a reference |
| Advanced | Explain happens-before | Examples, transitive |
| Architect | Where do you meet the same problem in large systems? | Replicas, caches, consistency |

## LIST Remember
- Without a rule, no visibility.
- volatile: visible yes, indivisible no.
- What comes before the write is carried along.
- Replace one unchangeable object.
- Read the reference once.
- Correctness comes from the rules, not from tests.

# Questions

## THEORY HARD
Explain double-checked locking. Why is it wrong without `volatile`, and which simpler way is there?
ANSWER: One checks without a lock whether the object exists, then takes the lock, checks again and creates it. So the lock is only needed the first time. Without `volatile`, it is wrong: `instance = new Config()` consists of reserving memory, running the constructor and storing the reference, and the last two may be swapped for other threads. Another thread sees a reference that is not `null` and uses an object with empty fields. `volatile` forbids this order. The simpler way is a static nested class: `private static class Holder { static final Config INSTANCE = new Config(); }`. The JVM loads it at the first access, exactly once and safely.
WHY: An enum with one value or a bean in Spring also solves it. Double-checked locking is mainly worthwhile for fields of an object, for which the holder class does not work.

## THEORY MEDIUM
Thread A writes `data = 42;` and then `ready = true;`. Thread B waits in a loop for `ready` and then reads `data`. Which of the two must be `volatile`, and why?
ANSWER: `ready` is enough. Writing a `volatile` variable happens-before every later reading of it. Everything that A did before is thereby visible to B, including the normal variable `data`. Without `volatile` on `ready`, there are two errors: B could loop for ever, or see `true` and still read the old `data`, because the writes may be swapped.
WHY: The order in the code of A matters. If A wrote `ready` first and then `data`, `volatile` would not help. Making only `data` volatile would not be enough either, as B might never see `ready`.

## MULTIPLE_CHOICE MEDIUM
For which case is `volatile` alone sufficient?
OPTIONS:
( ) A counter that several threads increase
( ) Two fields, `min` and `max`, that must always fit together
( ) A list to which several threads add
(*) A reference that one thread replaces and others read
ANSWER: Replacing a reference is one single write, and the others only have to see it. In all other cases, several steps must happen as one.
WHY: If the object behind the reference is unchangeable, the readers always see a complete, consistent state. This pattern is the most useful application of `volatile`.

## CODE_OUTPUT HARD
What does this program print?
```java
import java.util.concurrent.atomic.*;

public class Main {
    static int plain;
    static final AtomicInteger atomic = new AtomicInteger();

    public static void main(String[] args) throws InterruptedException {
        Thread writer = new Thread(() -> {
            plain = 7;
            atomic.set(1);
        });
        writer.start();
        while (atomic.get() == 0) {
            Thread.onSpinWait();
        }
        System.out.println(plain);
        Thread second = new Thread(() -> plain++);
        second.start();
        second.join();
        System.out.println(plain);
    }
}
```
ANSWER: It prints `7` and `8`, always. `AtomicInteger` has the same effect on visibility as `volatile`: whoever reads the 1 also sees everything that was written before it. `start` makes the 7 visible to the second thread, and `join` makes its result visible to `main`.
WHY: `plain` is a normal variable and nevertheless safe here, because every access is ordered by a happens-before relation. `plain++` would be wrong only if two threads did it at the same time.

## CODING MEDIUM
Write a class `Lazy<T>` that creates an expensive value only at the first access and exactly once, even with many threads. After that, no lock should be needed.
ANSWER: Double-checked locking with a `volatile` field. The local variable avoids a second volatile read in the normal case. The `Supplier` is released after creation, so that the garbage collector can remove what it holds.
WHY: If creating fails, nothing is stored, and the next access tries again. That is usually what one wants, but should be mentioned. `null` as a value is refused here, because it means "not created yet".
EXAMPLE:
```java
final class Lazy<T> {
    private volatile T value;
    private Supplier<? extends T> factory;            // protected by this

    Lazy(Supplier<? extends T> factory) {
        this.factory = Objects.requireNonNull(factory);
    }

    T get() {
        T result = value;
        if (result == null) {
            synchronized (this) {
                result = value;
                if (result == null) {
                    result = Objects.requireNonNull(factory.get());
                    value = result;
                    factory = null;
                }
            }
        }
        return result;
    }
}
```

## SCENARIO HARD
After moving from x86 to ARM servers, a service sporadically calculates wrong prices, about once in a million. The code has two fields, `limit` and `price`, that a job updates and that requests read, without a lock. On x86, it ran for years. What is going on?
ANSWER: It is a data race that was always there. The two fields are written one after another, and a request can see the new `limit` with the old `price`. In addition, without a rule about visibility, the order of the writes is open. x86 processors keep the order of writes largely, ARM swaps more, so the error now shows more often. I would not search for a setting of the processor but correct the code: both values in one unchangeable record and a `volatile` reference to it, which is replaced as a whole. Readers take the reference once into a local variable. Then I search for the same pattern in other places, for example fields that are set by `@Scheduled` methods. The affected bills can be found by calculating again. A test with jcstress can prove the error on ARM and its absence afterwards.
WHY: "It has always worked" is no proof with concurrency. Even on x86, the mixture of two values was possible, only rarer, and presumably nobody noticed the individual cases.

# Subtopic: Multithreading and concurrency › Locks and ReentrantLock

# Lesson

## TEXT Big picture
synchronized is simple but stubborn: whoever waits, waits until the lock is free, with no limit and no way of giving up. Since Java 5, the package java.util.concurrent.locks has offered locks as objects. ReentrantLock can be tried, limited in time and interrupted. ReadWriteLock lets many readers in at the same time. The price is responsibility: you must release it yourself, always and in finally. If you forget it once, the program stands still.

## TEXT Level 1: Basics
Think of a parking garage. synchronized is a barrier without a display: you stand in front of it and wait. ReentrantLock has a display and a watch: you can look whether there is space, wait two minutes at most, and drive on if it takes too long.

The barrier does not close by itself, though. When leaving, you must press the button, even if you are in a hurry because of an accident. Our example: access to the lock control of a bike.

## TABLE Key terms
| Term | Meaning | Small example |
| lock, unlock | Take, give back | unlock in finally |
| tryLock | Try, without waiting or with a limit | tryLock(2, SECONDS) |
| lockInterruptibly | Waiting can be interrupted | Orderly end |
| Fairness | Whoever waits longest is next | new ReentrantLock(true) |
| Condition | Waiting for a certain condition | notFull.await() |
| ReadWriteLock | Many readers or one writer | Reference data |

## CODE First example
The basic pattern: lock directly before try, unlock in finally.
```java
class Account {
    private final ReentrantLock lock = new ReentrantLock();
    private long cents;

    void deposit(long amount) {
        lock.lock();
        try {
            cents += amount;
        } finally {
            lock.unlock();              // also after an exception
        }
    }

    long cents() {
        lock.lock();
        try {
            return cents;
        } finally {
            lock.unlock();
        }
    }
}
```

## STEPS Level 2: Working knowledge
Choosing and using:
1. Begin with synchronized. Take ReentrantLock if you need something it cannot do.
2. Reasons: a time limit, trying, interrupting, several conditions, fairness, or taking and releasing in different methods.
3. Write lock before the try, not inside it.
4. unlock is the first line in finally.
5. With tryLock, only unlock if it returned true.
6. For a time limit, use tryLock(time, unit) and handle the failure visibly.
7. ReadWriteLock is only worthwhile with much reading, rare writing and longer sections.
8. For a limited number of permissions, use Semaphore, not a lock.

## DIAGRAM tryLock with a time limit
Request -> tryLock(2 seconds) : tries
tryLock(2 seconds) -> Protected work : received
Protected work -> unlock in finally : always
unlock in finally -> Next request : lock is free
tryLock(2 seconds) -> Answer: busy : time over
Answer: busy -> Request : try later

## TEXT Level 3: Advanced
Most locks are built on one class, AbstractQueuedSynchronizer: a number for the state and a queue of waiting threads. Taking is a compare-and-swap on the number. If this fails, the thread joins the queue and is put to sleep.

By default, locks are unfair: a newly arriving thread may overtake those who are waiting. This sounds bad, but gives clearly more throughput, since the one arriving is already awake. Fair locks prevent somebody from waiting for ever. tryLock without a time overtakes even with a fair lock.

Condition replaces wait and notify, and one lock can have several. With a bounded queue: notFull and notEmpty. So exactly the right ones are woken, and signal is enough instead of signalAll. Here, too: await in a while loop.

With ReentrantReadWriteLock, a reader cannot become a writer: whoever takes the write lock while holding the read lock blocks itself. The other direction, from writing to reading, is allowed.

StampedLock can read optimistically: read without a lock, then ask whether somebody has written meanwhile. It is quick but not reentrant and hard to use correctly. It belongs in libraries.

ReadWriteLock is often not faster than expected. Each reader must also change the common counter, and with short sections this costs as much as the lock itself. An unchangeable object behind a volatile reference beats it nearly always.

Which thread holds the lock? A thread dump shows ReentrantLock only with jstack -l or jcmd Thread.print -l completely. With synchronized, it is always there.

## CODE Production example
A lock per bike instead of one for all. Commands for the same bike run one after another, for different bikes at the same time. Whoever does not get it within the time receives a clear answer instead of hanging. The fixed number of locks prevents a map from growing without a limit.
```java
final class PerKeyLocks {
    private final Lock[] stripes;

    PerKeyLocks(int count) {
        stripes = new Lock[count];
        Arrays.setAll(stripes, i -> new ReentrantLock());
    }

    /** Runs the action alone for this key; empty if the lock was not free in time. */
    <T> Optional<T> withLock(Object key, Duration patience, Supplier<T> action)
            throws InterruptedException {
        Lock lock = stripes[Math.floorMod(key.hashCode(), stripes.length)];
        if (!lock.tryLock(patience.toMillis(), TimeUnit.MILLISECONDS)) {
            return Optional.empty();
        }
        try {
            return Optional.of(action.get());
        } finally {
            lock.unlock();
        }
    }
}
```

## TABLE This or that
| Aspect | synchronized | ReentrantLock | ReadWriteLock | StampedLock |
| Release | Automatic | By hand | By hand | By hand, with a stamp |
| Time limit | No | Yes | Yes | Yes |
| Several readers | No | No | Yes | Yes, optimistic |
| Reentrant | Yes | Yes | Yes | No |
| Choose when | Default | tryLock, conditions | Long reading, rare writing | Libraries, measured |

## TEXT Level 4: Architect
A lock in memory protects one instance. For several, you need the database, for example SELECT ... FOR UPDATE or an advisory lock, or a distributed lock with an expiry time. With the latter, the holder can lose it without noticing, for example during a long pause; therefore the protected resource should check a rising number (fencing token).

The best lock is the one you do not need. Divide data so that each part has exactly one owner, for example all commands of a bike go through one partition. Then order arises without locks.

Measure waiting times at locks. Java Flight Recorder shows which locks were waited for and how long.

## TEXT A design decision
Commands to a bike lock (open, close) must not overlap, and a command takes up to 3 seconds. Option one: synchronized for all. Option two: a lock per bike with a time limit in memory. Option three: a queue per bike with a message system.

With one instance, option two would be right. The service has four, so the team chooses option three with the bike code as the partition key: the order per bike is guaranteed and also survives restarts. Option one would have made all customers of the city wait for a single slow lock.

## LIST Common mistakes
- unlock not in finally. After an exception, everything stands still. Always finally.
- lock inside the try block. unlock without holding throws an exception. Before it.
- unlock after a failed tryLock. IllegalMonitorStateException. Check the result.
- ReadWriteLock for tiny sections. Slower than a simple lock. Measure.
- One lock for everything. All wait. Divide by key.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you use ReentrantLock correctly? | lock, try, finally unlock |
| Working | When instead of synchronized? | Time limit, trying, conditions |
| Advanced | Fair or unfair? | Throughput, starvation |
| Architect | How do you lock across several servers? | Database, fencing token, partitioning |

## LIST Remember
- synchronized first.
- lock before try, unlock in finally.
- tryLock with a limit avoids hanging.
- One lock per key instead of one for all.
- Read-write locks only when measured.
- Memory locks end at the process.

# Questions

## THEORY MEDIUM
Why does `lock()` stand before the `try` block and not as the first line in it?
ANSWER: If `lock()` fails inside the block, for example because of an error or, with `lockInterruptibly()`, an interruption, `finally` runs nevertheless and calls `unlock()`, although the thread does not hold the lock. This throws an `IllegalMonitorStateException`, which covers the actual error. If `lock()` stands before it, the `try` block is only entered with the lock. There should also be no statement between `lock()` and `try` that could throw an exception, otherwise the lock would never be released.
WHY: `synchronized` does all this by itself. This is a good reason to take it as long as one does not need special abilities.

## THEORY HARD
A `ReentrantLock` can be fair or unfair. Why is unfair the default, and when do you choose fair?
ANSWER: With an unfair lock, a thread that is just asking may take a lock that has become free, although others are waiting. Waking a sleeping thread takes microseconds; in this time the newcomer can already be finished. So throughput is clearly higher. Fair means strictly in order of arrival. I choose it if waiting times must be even or if individual threads would otherwise starve, and if the lock is under permanent competition. In most cases, the unfair one distributes well enough.
WHY: Fairness of the lock does not mean fairness for users. If one customer sends 100 requests, he also stands in the queue 100 times. For this, one needs limits per customer.

## MULTIPLE_CHOICE HARD
A thread holds the read lock of a `ReentrantReadWriteLock` and then calls `writeLock().lock()`. What happens?
OPTIONS:
( ) The read lock is upgraded, because it is reentrant
( ) An `IllegalMonitorStateException` is thrown
(*) The thread waits for ever for its own read lock
( ) It receives the write lock as soon as the other readers have finished
ANSWER: The write lock is only given when nobody is reading, and the thread itself is still reading. Upgrading is not provided for, because two readers doing this at the same time would block each other.
WHY: The right way: release the read lock, take the write lock and check the condition again, since somebody else may have written in between. The other direction, taking the read lock while holding the write lock, is allowed.

## MULTIPLE_CHOICE MEDIUM
Which task fits a `Semaphore` better than a `ReentrantLock`?
OPTIONS:
(*) At most 10 requests at the same time to a partner system
( ) A counter that only one thread at a time may change
( ) Waiting until five tasks have all finished
( ) Handing over a value from one thread to another
ANSWER: A semaphore manages a number of permissions. Each request takes one and gives it back. A lock only knows "one or none".
WHY: For waiting for five tasks there is `CountDownLatch`, for handing over a `BlockingQueue`. A semaphore has no owner: a permission can also be released by another thread, so careless `release()` calls create too many permissions.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.concurrent.locks.*;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        ReentrantLock lock = new ReentrantLock();
        lock.lock();
        lock.lock();
        System.out.println(lock.getHoldCount() + " " + lock.isHeldByCurrentThread());
        lock.unlock();
        Thread other = new Thread(() -> System.out.println("other " + lock.tryLock()));
        other.start();
        other.join();
        lock.unlock();
        System.out.println(lock.isLocked());
        try {
            lock.unlock();
        } catch (IllegalMonitorStateException e) {
            System.out.println("not mine");
        }
    }
}
```
ANSWER: It prints `2 true`, `other false`, `false` and `not mine`. The lock was taken twice, so it must be released twice. After the first `unlock`, the other thread does not get it yet. After the second it is free, and a third release is refused.
WHY: If one forgets one `unlock` with nested calls, the lock stays taken for ever. This does not show in the thread itself, because it may always enter again.

## CODING HARD
Write a queue with a limited size using `ReentrantLock` and two `Condition` objects. `put` waits when it is full, `take` when it is empty.
ANSWER: Two conditions separate the two groups of waiting threads. After adding, one waiting for "not empty" is woken, after taking, one waiting for "not full". `await` stands in a loop in each case.
WHY: With a single condition, one would need `signalAll`, and many threads would wake for nothing. `ArrayBlockingQueue` in the JDK is built in precisely this way and should be used in practice.
EXAMPLE:
```java
final class BoundedQueue<E> {
    private final Queue<E> items = new ArrayDeque<>();
    private final int capacity;
    private final Lock lock = new ReentrantLock();
    private final Condition notFull = lock.newCondition();
    private final Condition notEmpty = lock.newCondition();

    BoundedQueue(int capacity) {
        this.capacity = capacity;
    }

    void put(E item) throws InterruptedException {
        lock.lockInterruptibly();
        try {
            while (items.size() == capacity) {
                notFull.await();
            }
            items.add(item);
            notEmpty.signal();
        } finally {
            lock.unlock();
        }
    }

    E take() throws InterruptedException {
        lock.lockInterruptibly();
        try {
            while (items.isEmpty()) {
                notEmpty.await();
            }
            E item = items.remove();
            notFull.signal();
            return item;
        } finally {
            lock.unlock();
        }
    }
}
```

## SCENARIO MEDIUM
A cache with reference data is protected by a `ReentrantReadWriteLock`. A profiler shows that under 5,000 requests per second, much time is spent in the lock, although writing happens only once an hour. What do you suggest?
ANSWER: Readers do not exclude each other, but each has to change the common counter of readers when entering and leaving. With many cores, this value wanders back and forth between their caches, and that costs more than the actual reading. As writing is so rare, I would do without the lock entirely: the data lies in an unchangeable map, and a `volatile` reference points to it. The job builds a new map and replaces the reference. Readers take it once and work with a complete state. During the exchange there are briefly two maps in memory, which is no problem for reference data. I measure before and after with the same load. If changes had to be made to individual entries frequently, a `ConcurrentHashMap` would be the choice.
WHY: "Many readers, one writer" sounds like a read-write lock but fits exchanging a reference even better. The lock would make sense if the state were too large to be built twice.
