# Topic: Core Java

# Subtopic: Memory management

# Lesson

## TEXT Big picture
In Java, you create objects and never have to release them. The JVM finds out what is no longer needed and tidies up. This prevents whole classes of errors that are common in C, such as memory released twice. But the comfort does not mean that memory is without limits or free of charge. Services still run out of memory, stop for seconds, or are killed by Kubernetes. To understand this, you need a picture of which areas exist, how tidying up works, and what keeps objects alive.

## TEXT Level 1: Basics
Think of a large office. Each employee has a small desk with the papers for the current task; when the task is finished, the desk is cleared: this is the stack. All folders stand in a common archive: the heap. The office rules and forms hang in a separate cabinet: the metaspace.

A cleaning team goes through the archive and throws away each folder to which no paper refers any more: the garbage collector. Our example: a service that stores rentals and calculates statements.

## TABLE Key terms
| Term | Meaning | Usual setting |
| Heap | All objects | -Xmx, MaxRAMPercentage |
| Stack | Calls and local variables per thread | -Xss |
| Metaspace | Descriptions of the classes | MaxMetaspaceSize |
| Garbage collector (GC) | Tidies up unreachable objects | UseG1GC |
| GC root | Starting point of reachability | Running threads, static fields |
| Pause | Everybody stands still for tidying up | Milliseconds |
| Heap dump | Picture of all objects | HeapDumpOnOutOfMemoryError |

## STEPS Level 2: Working knowledge
A sensible basic setting for services in containers:
1. Set the memory limit of the container, for example 1 GB.
2. Give the heap a part of it: -XX:MaxRAMPercentage=70. The rest is for metaspace, threads and buffers.
3. Leave the choice of the garbage collector to the JVM, usually G1, as long as nothing speaks against it.
4. Switch on -XX:+HeapDumpOnOutOfMemoryError and a folder that survives a restart.
5. Switch on the GC log: -Xlog:gc.
6. Measure the used heap after tidying up, the pauses, and the memory of the whole process.
7. If the memory after tidying up rises for days, look for a leak.
8. Change one setting at a time, and only with a measurement.

## DIAGRAM Areas of memory
JVM process -> Heap : all objects
JVM process -> Metaspace : classes
JVM process -> Thread stacks : one per thread
JVM process -> Other native memory : buffers, JIT code
Heap -> Young generation : new objects
Heap -> Old generation : long-lived

## TEXT Level 3: Advanced
Most objects die young: a text for a log line, an intermediate result. So the heap is divided. New objects arise in the young area, which is tidied up often and quickly. Whoever survives several rounds moves to the old area.

What costs is not the rubbish but what remains: the collector must find and move living objects. A method that creates many short-lived objects is usually harmless.

The memory of the process is larger than the heap. With a limit of 1 GB and -Xmx1g, the container is killed sooner or later, because metaspace, stacks and buffers come on top. Kubernetes then reports OOMKilled, and Java knows nothing about it. An OutOfMemoryError, on the other hand, comes from the JVM itself.

Reserving memory is very quick: each thread has its own small area, and creating an object is moving a pointer.

## CODE Production example
Making the state of the memory visible, for a health page or a metric. The value after the last collection is the important one: the current one swings up and down constantly and says little.
```java
record MemoryState(long usedMb, long maxMb, long oldAfterGcMb, long gcMillis) {}

static MemoryState memoryState() {
    MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
    long afterGc = 0;
    for (MemoryPoolMXBean pool : ManagementFactory.getMemoryPoolMXBeans()) {
        MemoryUsage usage = pool.getCollectionUsage();          // null if not supported
        if (pool.getType() == MemoryType.HEAP && usage != null
                && (pool.getName().contains("Old") || pool.getName().contains("Tenured"))) {
            afterGc += usage.getUsed();
        }
    }
    long gcMillis = 0;
    for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
        gcMillis += Math.max(0, gc.getCollectionTime());
    }
    long mb = 1024 * 1024;
    return new MemoryState(heap.getUsed() / mb, heap.getMax() / mb, afterGc / mb, gcMillis);
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| What lies where? | Heap, stack and metaspace |
| How is tidying up done, and which collector? | Garbage collection algorithms |
| Why does memory keep growing? | Memory leaks and tuning |
| When and by whom are classes loaded? | Class loading |

## TEXT Level 4: Architect
Memory is money. Ten services with 2 GB each, of which 400 MB are used, cost more every month than an afternoon of measuring. But a heap that is too tight costs processor time, because tidying up happens constantly. As a guide: the heap should be about two to three times as large as what remains after tidying up.

Decide by the task: a nightly batch wants throughput, an interface wants short pauses. Both settings in one service do not fit well together.

Before you change settings, look at the program. Loading a list of 500,000 rows is not cured by any collector.

## TEXT A design decision
A service with a 4 GB heap has pauses of 400 milliseconds, the target is 100. Option one: switch to ZGC. Option two: set a lower pause target in G1. Option three: change the code that builds large lists.

A recording shows that a report allocates 1 GB in one go. The team begins with option three and streams the report. The pauses fall to 60 milliseconds, and nothing else is needed. If the heap were 64 GB with a steady load, option one would be the right step.

## LIST Common mistakes
- -Xmx equal to the container limit. OOMKilled. Leave 25 to 30 percent.
- Copying lists of settings from the internet. Nobody knows why. Defaults, then measure.
- Calling System.gc(). Long pause without use. Leave it.
- Only looking at the current usage. Swings are normal. The value after tidying up.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What are heap and stack? | Objects, calls |
| Working | What is the difference between OutOfMemoryError and OOMKilled? | JVM, container |
| Advanced | Why generations? | Most objects die young |
| Architect | How do you determine the size of the heap? | Living data times 2 to 3, limit, measure |

## LIST Remember
- What is reachable stays.
- Heap is not the whole process.
- Short-lived objects are cheap.
- First the code, then the settings.
- Always prepare a heap dump.

# Subtopic: Memory management › Heap, stack and metaspace

# Lesson

## TEXT Big picture
The JVM divides its memory into areas with different tasks. The stack remembers where each thread is at the moment and with which local values. The heap contains the objects. The metaspace contains the descriptions of the classes. In addition, there is memory outside the heap for network buffers and compiled code. Each area can run full, and each does so with its own message. Whoever knows the areas can read from the message where the problem lies.

## TEXT Level 1: Basics
Think of cooking. On the worktop lie the things for the current step; when the step is done, it is cleared: the stack. In the storeroom are the supplies that all can use: the heap. The recipes are on the shelf: the metaspace.

On the worktop there is usually only a note "flour: storeroom, shelf 3". This is a reference. Our example: a method that calculates the price of a rental.

## TABLE Key terms
| Term | Meaning | Error when full |
| Stack frame | One method call with its variables | StackOverflowError |
| Heap | Objects and arrays | OutOfMemoryError: Java heap space |
| Metaspace | Class descriptions | OutOfMemoryError: Metaspace |
| Direct memory | Buffers outside the heap | OutOfMemoryError: Direct buffer |
| Code cache | Machine code of the JIT | Warning, slower |
| Reference | Points to an object | 4 or 8 bytes |

## CODE First example
minutes and price lie on the stack, the record object on the heap. Two variables can refer to the same object.
```java
record Bike(String code) {}

static class Holder {
    int value;                                  // a field: lies in the object, on the heap
}

static void change(int number, Holder holder) {
    number = 99;                                // changes only the copy on the stack
    holder.value = 99;                          // changes the object on the heap
}

static void demo() {
    int number = 1;
    Holder holder = new Holder();
    change(number, holder);
    System.out.println(number + " " + holder.value);     // 1 99
}
```

## STEPS Level 2: Working knowledge
Reading the message and acting:
1. StackOverflowError: nearly always endless recursion. The repeating part of the stack trace shows where.
2. Java heap space: too many living objects. Heap dump, then look for the largest ones.
3. GC overhead limit exceeded: the JVM almost only tidies up. The same cause as above.
4. Metaspace: too many classes. Often generated classes or repeated deployment.
5. unable to create native thread: too many threads, or a limit of the system.
6. Direct buffer memory: network buffers. Look at Netty and MaxDirectMemorySize.
7. The container is killed without a Java message: the total was too high. jcmd VM.native_memory shows the distribution.

## DIAGRAM What lies where
Thread main -> Frame: main : at the bottom
Frame: main -> Frame: price : calls
Frame: price -> minutes = 30 : local value
Frame: price -> Reference to the bike : local
Reference to the bike -> Bike object : on the heap
Bike object -> Class Bike : in the metaspace

## TEXT Level 3: Advanced
"Objects are on the heap, primitive values on the stack" is only half right. What counts is where the variable belongs. An int as a field lies inside the object, therefore on the heap. A local variable of an object type lies on the stack but only contains the reference.

The JIT compiler can do more. If it recognises that an object never leaves a method (escape analysis), it takes it apart and keeps the fields in registers. Then no object arises at all. One should not write code for it, but it explains why small helper objects often cost nothing.

An object has a header of usually 12 bytes and is filled up to a multiple of 8. An Integer thus takes 16 bytes, an int 4. Up to a heap of about 32 GB, references are stored compressed in 4 bytes. Beyond this, they need 8. A heap of 33 GB may therefore hold less than one of 31. Newer versions can shrink the header with an option.

The stack of a platform thread has a default of 1 MB on most systems. It is reserved, not fully used. Virtual threads keep theirs in the heap.

Metaspace lies outside the heap and has no upper limit by default. Classes are only released when their class loader is released. The names of the classes, their methods and constant pools lie there; static fields belong to the class object on the heap.

Texts in the string pool have been on the heap since Java 7 and can be tidied up.

Since the JVM often does not return memory immediately, the process appears larger than the heap in use.

## CODE Production example
A tree with unknown depth, without recursion. The recursive version fails at some ten thousand levels with a StackOverflowError, and the data comes from users. Here the open nodes lie in a Deque on the heap, which has far more space.
```java
record Category(String name, List<Category> children) {}

static int countAll(Category root) {
    int count = 0;
    Deque<Category> open = new ArrayDeque<>();
    open.push(root);
    while (!open.isEmpty()) {
        Category current = open.pop();
        count++;
        current.children().forEach(open::push);
    }
    return count;
}
```

## TABLE This or that
| Aspect | Stack | Heap | Metaspace |
| Contains | Calls, local variables | Objects | Classes |
| Belongs to | One thread | All | All |
| Released | At the end of the method | By the GC | With the class loader |
| Size | About 1 MB per thread | -Xmx | Open by default |
| Choose when | Not a choice: follows from the kind of variable | Fields, objects | Classes |

## TEXT Level 4: Architect
Calculate the need of a service as a sum: heap, plus metaspace (often 100 to 250 MB with Spring), plus threads times stack, plus code cache, plus direct buffers. For a container of 1 GB, 650 to 750 MB of heap remain. If you only plan the heap, you will be surprised by Kubernetes.

Caches in the heap of each instance multiply: 500 MB times 10 instances. From a certain size on, a common cache outside is cheaper, although each access takes longer.

Many small services each bring their own basic load of memory. This is an argument when discussing how finely to divide.

## TEXT A design decision
A service holds 20 million positions as objects, 1.6 GB in total. Option one: a larger heap. Option two: primitive arrays, one per field. Option three: move them to Redis.

The team chooses option two inside a single class: 20 million times three numbers of 8 bytes are 480 MB, and the collector has only three large objects to look at instead of 20 million. Outside, the class still offers convenient methods. Option three would add a network call to each access. With 50,000 positions, simple objects would remain the right choice.

## LIST Common mistakes
- Believing that a reference is the object. Changes appear elsewhere. Copy if necessary.
- Deep recursion on foreign data. StackOverflowError. An own Deque.
- Increasing -Xss for all. Much memory for many threads. Change the algorithm.
- No limit for metaspace with generated classes. The process grows. Find the source, set a limit.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Where does an object lie, where the variable? | Heap, stack, reference |
| Working | What does StackOverflowError tell you? | Recursion, stack trace |
| Advanced | What is escape analysis? | Object is taken apart, no allocation |
| Architect | How do you calculate the container size? | Sum of the areas, not only the heap |

## LIST Remember
- One stack per thread, one heap for all.
- Variables hold references.
- Fields lie in the object.
- The message names the area.
- The process is more than the heap.

# Questions

## THEORY MEDIUM
"Primitive values are on the stack, objects on the heap." What is imprecise about this?
ANSWER: What counts is what the value belongs to. A local `int` variable lies in the frame of the method on the stack. An `int` field lies inside its object and thus on the heap, as do the numbers of an `int[]`. With a local variable of the type `Bike`, only the reference lies on the stack, the object lies on the heap. In addition, the JIT compiler can avoid an object completely if it does not leave the method, and keep its fields in registers.
WHY: The precise version explains why two threads can share a field but never a local variable. Local variables are thereby automatically safe for threads, the objects to which they refer are not.

## THEORY HARD
A container has a limit of 1 GB, the service is started with `-Xmx1g`. Why is it killed after some time, although the heap is not even full?
ANSWER: The limit applies to the whole process. Besides the heap, it needs metaspace for the classes, a stack per thread, the code cache of the JIT compiler, direct buffers for the network, and memory for the garbage collector itself. Together this is often 200 to 400 MB. As soon as heap and the rest exceed 1 GB, the kernel ends the process: `OOMKilled`, exit code 137, without a message from Java and without a heap dump. The solution: `-XX:MaxRAMPercentage=70` or an `-Xmx` of about 700 MB, and measure the memory of the process.
WHY: The behaviour is delayed because the JVM only fills the heap over time. With `-XX:NativeMemoryTracking=summary` and `jcmd VM.native_memory`, the distribution becomes visible.

## MULTIPLE_CHOICE MEDIUM
Which error arises when a method calls itself endlessly?
OPTIONS:
( ) `OutOfMemoryError: Java heap space`
( ) `OutOfMemoryError: Metaspace`
(*) `StackOverflowError`
( ) `IllegalThreadStateException`
ANSWER: Each call puts a new frame on the stack of the thread. When this is full, the `StackOverflowError` comes. Other threads are not affected.
WHY: If each call creates objects that are kept, the heap could also fill up first. In general, the stack with its 1 MB is much faster to fill.

## MULTIPLE_CHOICE HARD
A service with a 31 GB heap is increased to 34 GB and afterwards has hardly more space for objects. Why?
OPTIONS:
(*) Above about 32 GB, references need 8 instead of 4 bytes
( ) The JVM never uses more than 32 GB for objects
( ) The metaspace grows along with the heap in proportion
( ) The garbage collector reserves everything above 32 GB
ANSWER: Up to about 32 GB, the JVM can store references compressed. Beyond this, each one becomes twice as large, and with many small objects this uses up the additional space.
WHY: So one stays below about 31 GB or goes significantly higher at once. Several instances with smaller heaps are often the better way.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
public class Main {
    static int depth;

    static class Box { int v; Box(int v) { this.v = v; } }

    static void replace(Box b) { b.v++; b = new Box(100); b.v++; }

    static void dive() { depth++; dive(); }

    public static void main(String[] args) throws InterruptedException {
        Box box = new Box(1);
        replace(box);
        System.out.println(box.v);
        try {
            dive();
        } catch (StackOverflowError e) {
            System.out.println("full " + (depth > 100));
        }
        Thread t = new Thread(() -> { throw new StackOverflowError(); });
        t.setUncaughtExceptionHandler((th, e) -> System.out.println("other thread died"));
        t.start();
        t.join();
        System.out.println("main lives");
    }
}
```
ANSWER: It prints `2`, `full true`, `other thread died` and `main lives`. `replace` changes the common object and then only its own local copy of the reference. After the error, the frames are cleared, and the program continues. A full stack only concerns its own thread.
WHY: One should not build on catching a `StackOverflowError`: it can occur at any point, even in the middle of a change to data.

## CODING MEDIUM
Write the method `long factorialSum(int n)`, which calculates the sum 1! + 2! + ... + n!, without recursion and with a clear error if the result does not fit into a `long`.
ANSWER: A loop carries the last factorial along, so each is only calculated once. `Math.multiplyExact` and `addExact` throw an exception instead of silently overflowing. O(n) time, and the stack does not grow.
WHY: The recursive version would calculate each factorial anew and, with a large `n`, would fail with a stack overflow or, worse, with a wrong number. From 21! on, a `long` is not enough; then `BigInteger` is needed.
EXAMPLE:
```java
static long factorialSum(int n) {
    if (n < 0) {
        throw new IllegalArgumentException("n must not be negative: " + n);
    }
    long factorial = 1;
    long sum = 0;
    for (int i = 1; i <= n; i++) {
        factorial = Math.multiplyExact(factorial, (long) i);
        sum = Math.addExact(sum, factorial);
    }
    return sum;
}
```

## SCENARIO HARD
A service with 1 GB runs stably for a week, then Kubernetes kills it. The heap after tidying up is constant at 300 MB, but the memory of the process rises by 80 MB per day. How do you find the cause?
ANSWER: The heap is healthy, so the growth lies outside. I start the service with `-XX:NativeMemoryTracking=summary`, take a baseline with `jcmd VM.native_memory baseline` and compare with `summary.diff` after a day. If "Class" grows, new classes keep arising, for example through generated proxies, scripts or repeatedly created JSON mappers. If "Thread" grows, a pool is created and never closed; the number of threads shows it immediately. If "Other" or "Internal" grows, it is often direct buffers. If nothing grows there although the process does, it is a native library or fragmentation in the memory management of the system; then a different one, such as jemalloc, is worth a try. Until the cause is found, I set limits, `MaxMetaspaceSize` and `MaxDirectMemorySize`: they turn a silent kill into a Java error with a message.
WHY: Increasing the container would postpone the failure from one week to two. The decisive step is to find out which area grows before looking at the code.

# Subtopic: Memory management › Garbage collection algorithms

# Lesson

## TEXT Big picture
The garbage collector looks for objects that nobody can reach any more and makes their space available again. The simple method would be: stop everything, check everything, continue. With large heaps, this would mean seconds of standstill. So for decades, better procedures have been developed: they work in portions, with several threads, and largely while the program is running. Today, the JDK offers several collectors with different aims. There is no best one, only one suitable for throughput, short pauses or little memory.

## TEXT Level 1: Basics
Think of a library that is tidied up. Serial: close the library, one employee tidies up. Parallel: close it, ten employees tidy up, so it is quicker. G1: divide the library into many small rooms and close only a few for a short time, first those with the most rubbish. ZGC: tidy up while visitors are reading, and politely redirect them when a book has been moved.

Our example: an interface that should answer within 100 milliseconds.

## TABLE Key terms
| Term | Meaning | Small example |
| Mark | Find reachable objects from the roots | Everything else is rubbish |
| Compact | Move the living together | No holes |
| Young collection | Only the young area | Often, short |
| Full GC | The entire heap | Rare, long, a warning sign |
| Stop-the-world | All threads wait | Pause |
| Throughput | Share of time for the program | 98 percent |
| Region | Small part of the heap in G1 | 1 to 32 MB |

## CODE First example
A weak reference does not keep an object alive. So one can observe that the object remains as long as a strong reference exists.
```java
Object bike = new Object();
WeakReference<Object> observer = new WeakReference<>(bike);

System.gc();                                          // only a request
System.out.println(observer.get() != null);           // true, still reachable
Reference.reachabilityFence(bike);                    // keeps it reachable until here

bike = null;                                          // now nobody refers to it
for (int i = 0; i < 50 && observer.get() != null; i++) {
    System.gc();
    Thread.sleep(10);
}
System.out.println(observer.get());                   // null
```

## STEPS Level 2: Working knowledge
How a collector works, in simplified terms:
1. Start at the roots: local variables of all threads, static fields, and others.
2. Follow all references and mark what is reached.
3. Everything unmarked is rubbish.
4. Copy or push together the living, so that free space is in one piece.

What you do as a developer:
5. Find out which collector is running: java -Xlog:gc -version, or the log.
6. Define a target: for example, 99 percent of requests under 200 milliseconds.
7. Look at the pauses, how often they occur, and Full GC.
8. First reduce what the program creates and keeps. Then the size of the heap. Only then the collector.

## DIAGRAM Life of an object in G1
New object -> Eden : created here
Eden -> Survivor : survives a collection
Eden -> Free : not reachable
Survivor -> Old : survives several
Survivor -> Free : not reachable
Old -> Mixed collection : when much is used
Mixed collection -> Free : regions with most rubbish

## TEXT Level 3: Advanced
Counting references would be simple but fails with circles: two objects that refer to each other but are used by nobody would never be released. That is why Java follows reachability from the roots.

G1 has been the default for servers since Java 9. On small machines with less than two processors or about 2 GB, the JVM chose Serial instead, often without anyone noticing, for example in small containers. Since Java 27, G1 is the default everywhere. G1 tries to keep to a pause target, MaxGCPauseMillis with 200 by default. It is a wish and not a guarantee.

ZGC does nearly everything while the program is running. Pauses are generally under a millisecond, independent of the size of the heap. For this it needs more processor time and memory reserve. Since Java 21, it can work with generations. Shenandoah has a similar aim.

Parallel has the best throughput for calculations at night, with long pauses.

A humongous object in G1 is one that is larger than half a region. It needs regions of its own. Many large arrays therefore cause trouble.

Reference types: soft references are released when memory is short, weak ones at the next occasion, phantom references serve for tidying up. The method finalize is outdated and intended for removal.

If the program creates objects faster than the collector tidies up, it is slowed down (allocation stall in ZGC) or a Full GC comes in G1.

A pause is not always the GC: the JVM also stops for other reasons, and a container with a tight CPU limit is slowed down by the system.

## CODE Production example
Finding out how much time the program spends tidying up, and warning above a limit. It is better than looking at the used heap: a high share of GC time is the earliest reliable sign of a heap that is too small.
```java
final class GcWatch {
    private long lastGcMillis = gcMillis();
    private long lastCheck = System.nanoTime();

    /** Share of the time since the last call that went into collections, 0 to 100. */
    synchronized double percentSinceLastCall() {
        long now = System.nanoTime();
        long gc = gcMillis();
        double elapsed = Math.max(1, (now - lastCheck) / 1_000_000.0);
        double percent = 100.0 * (gc - lastGcMillis) / elapsed;
        lastCheck = now;
        lastGcMillis = gc;
        return Math.min(100, percent);
    }

    private static long gcMillis() {
        long sum = 0;
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            sum += Math.max(0, bean.getCollectionTime());       // -1 means unknown
        }
        return sum;
    }
}
```

## TABLE This or that
| Collector | Aim | Pauses | Choose when |
| Serial | Little memory, one core | Long with a large heap | Small tools |
| Parallel | Highest throughput | Long | Batch at night |
| G1 | Balance | Some 10 to 200 ms | Default for services |
| ZGC | Shortest pauses | Under 1 ms | Large heap, strict times |
| Shenandoah | Shortest pauses | Few ms | Like ZGC, in some builds |

## TEXT Level 4: Architect
The collector follows from the target of the service, not from fashion. If a request lasts 300 milliseconds because of the database, a pause of 20 milliseconds plays no role.

With many calls in a chain, pauses add up differently than one thinks: if a request asks 50 services, the probability is high that one of them is just pausing. The slowest percent determines the experience.

Allow for reserve: ZGC with a nearly full heap works badly. Shorter pauses are bought with memory and processor time. Write down which target you are paying for.

## TEXT A design decision
A trading service has a 24 GB heap and must answer in under 20 milliseconds in 99.9 percent of cases. G1 reaches 80 milliseconds. Option one: G1 with a pause target of 10. Option two: ZGC. Option three: move the data out of the heap.

A test with recorded load shows: option one breaks the target and causes more frequent collections. With ZGC, the pauses are under a millisecond, with 12 percent more CPU. The team chooses option two and one additional server. Option three would be possible, but the code would become much more complicated.

## LIST Common mistakes
- Setting MaxGCPauseMillis to 5. Collections all the time. Realistic targets.
- System.gc() in the code. Long pauses. Remove it.
- Changing the collector without a measurement. Nothing is known afterwards. Same load, before and after.
- Not noticing Serial in a container. Long pauses. Look at the log, set it explicitly.
- Reusing objects by hand to help the GC. They grow old and are more expensive. Let them die young.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | When may an object be removed? | Not reachable from the roots |
| Working | What is a young collection? | Eden, survivors, often and short |
| Advanced | Compare G1 and ZGC | Regions, pause target, concurrent, costs |
| Architect | How do you choose a collector? | Target, measurement, reserve |

## LIST Remember
- Reachability, not counting.
- Most die young, and that is cheap.
- G1 is the default, ZGC for the shortest pauses.
- Full GC is a warning.
- First the code, then the heap, then the collector.
- Measure with real load.

# Questions

## THEORY MEDIUM
Why does Java not simply count how many references point to an object?
ANSWER: With reference counting, an object is released when the counter reaches zero. With circles, this never happens: a rental refers to its customer and the customer to the rental, both counters remain at one although nobody uses the pair. In addition, every assignment would have to change a counter, safely across several threads, which costs time. Java starts at the roots instead, that is, local variables of the threads and static fields, and follows the references. What is not reached is rubbish, circles too.
WHY: Python uses counting and needs an additional collector for circles for this reason. Swift leaves the problem to the developers, who must mark references as weak.

## THEORY HARD
Compare G1 and ZGC. When would you switch, and what does it cost?
ANSWER: G1 divides the heap into regions and collects those with the most rubbish first. Copying takes place in pauses, typically some 10 to 200 milliseconds, with an adjustable target. ZGC also moves objects while the program is running; its pauses are generally under a millisecond, even with hundreds of gigabytes. The price is more processor time, since every reading of a reference contains a small check, and more memory reserve, because rubbish keeps arising during the work. I switch if measurements show that GC pauses break an agreed target and the code has already been checked. For batch or small services, G1 or Parallel remains better.
WHY: Without a measurement, one often solves the wrong problem. If the slow percent comes from the database or from CPU throttling in the container, ZGC changes nothing.

## MULTIPLE_CHOICE MEDIUM
A service in a container with one CPU and 1 GB runs on Java 21 without GC settings. Which collector is running?
OPTIONS:
( ) G1, because it is the default since Java 9
( ) ZGC, because it is the default since Java 21
( ) Parallel, because it needs the least memory of all collectors
(*) Serial, because the JVM regards the machine as small
ANSWER: Up to Java 26, the JVM chose Serial when it saw fewer than two processors or less than about 2 GB. Only since Java 27 is G1 the default everywhere.
WHY: Many do not notice this and are surprised by long pauses. One line in the GC log at the start shows the collector. If one sets `-XX:+UseG1GC` explicitly, it remains the same in every environment.

## MULTIPLE_CHOICE HARD
Which statement about many short-lived objects is right for a collector with generations?
OPTIONS:
( ) They are expensive, because each must be released individually
(*) They are cheap, because only the survivors cause work
( ) They always move to the old generation first
( ) They cause a Full GC as soon as Eden is full
ANSWER: In a young collection, the living objects are copied out, and the whole rest of the area is regarded as free. Dead objects are not even touched.
WHY: So it is seldom worthwhile to reuse small objects by hand. Too many per second do increase the frequency of collections, though; this can be seen by the allocation rate in a recording with Flight Recorder.

## CODE_OUTPUT HARD
What does this program print?
```java
import java.lang.ref.*;
import java.util.*;

public class Main {
    static class Node { Node other; }

    static boolean gone(WeakReference<?> r) throws InterruptedException {
        for (int i = 0; i < 100 && r.get() != null; i++) { System.gc(); Thread.sleep(5); }
        return r.get() == null;
    }

    public static void main(String[] args) throws Exception {
        Node a = new Node(), b = new Node();
        a.other = b;
        b.other = a;
        WeakReference<Node> circle = new WeakReference<>(a);
        a = null;
        b = null;
        System.out.println(gone(circle));

        Map<Object, String> weak = new WeakHashMap<>();
        Object key = new Object();
        weak.put(key, "x");
        weak.put("constant", "y");
        WeakReference<Object> watch = new WeakReference<>(key);
        key = null;
        System.out.println(gone(watch) + " " + weak.keySet());
    }
}
```
ANSWER: It prints `true` and `true [constant]`. The circle is not reachable from any root, so it is removed. The `WeakHashMap` does not keep its keys alive; the entry with `key` disappears. The text constant is still referred to by the class and remains.
WHY: `System.gc()` is only a request, therefore the loop. In production code, one must not rely on the time of tidying up. The constant shows why literals are unsuitable as keys of a `WeakHashMap`.

## CODING HARD
Write a cache whose values may be removed by the garbage collector when memory is short. The map must not collect empty entries for ever.
ANSWER: The values lie in `SoftReference` objects. The JVM releases them before it throws an `OutOfMemoryError`, and puts the references into a `ReferenceQueue`. With each access, the queue is emptied, and the associated keys are removed. `remove(key, ref)` ensures that a newer entry is not deleted.
WHY: In practice, a cache with a fixed upper limit, such as Caffeine, is better: soft references let the heap run nearly full first, and then tidying up becomes expensive. The exercise mainly shows how references and queues work together.
EXAMPLE:
```java
final class SoftCache<K, V> {
    private static final class Entry<K, V> extends SoftReference<V> {
        final K key;

        Entry(K key, V value, ReferenceQueue<V> queue) {
            super(value, queue);
            this.key = key;
        }
    }

    private final Map<K, Entry<K, V>> entries = new ConcurrentHashMap<>();
    private final ReferenceQueue<V> cleared = new ReferenceQueue<>();

    void put(K key, V value) {
        removeCleared();
        entries.put(key, new Entry<>(key, value, cleared));
    }

    Optional<V> get(K key) {
        removeCleared();
        Entry<K, V> entry = entries.get(key);
        return entry == null ? Optional.empty() : Optional.ofNullable(entry.get());
    }

    private void removeCleared() {
        for (Reference<? extends V> ref = cleared.poll(); ref != null; ref = cleared.poll()) {
            Entry<?, ?> entry = (Entry<?, ?>) ref;
            entries.remove(entry.key, entry);          // only if it is still this one
        }
    }
}
```

## SCENARIO HARD
A service shows response times of 50 milliseconds on average, but one percent take over 1.5 seconds. A colleague wants to switch to ZGC at once. How do you proceed?
ANSWER: First I check whether the GC is the cause at all. The GC log shows the time and duration of the pauses; I compare them with the slow requests. If there are pauses of 1.5 seconds, I look at which kind: Full GC points to a heap that is too small, a leak or large objects; "Humongous Allocation" to large arrays. If the pauses are short, the reason lies elsewhere: CPU throttling of the container, waiting for a database connection, a lock, or simply customers with a lot of data. I would check these with traces of the slow requests. If it is the GC, I first examine what creates so much with Flight Recorder, then the size of the heap, and only then test ZGC under recorded load, with a comparison of the 99th percentile and CPU. I would tell my colleague: a good idea, let us check the assumption in half an hour with the log.
WHY: A change without a diagnosis can also help by chance or make it worse, and nobody learns why. The slowest percent has a different cause from the average surprisingly often.

# Subtopic: Memory management › Memory leaks and tuning

# Lesson

## TEXT Big picture
A memory leak in Java means: objects are no longer needed but are still reachable. The garbage collector may not remove them, since it cannot know that nobody will ask for them again. Memory then grows over hours or days until an OutOfMemoryError comes. The usual suspects are few: maps that only grow, listeners that nobody unregisters, values in ThreadLocal. With a heap dump, one finds the cause surprisingly quickly if one knows which question to ask: who is holding this?

## TEXT Level 1: Basics
Think of a cloakroom that never throws anything away. Each guest hands in a coat and receives a number. If guests leave without collecting their coat, the cloakroom fills up. The attendant may not throw anything away, since the owner could still come.

The cloakroom is a static map, the coats are the objects. The solution is a rule: after a week, or from 500 coats on, the oldest is removed. Our example: a cache for customer data.

## TABLE Key terms
| Term | Meaning | Small example |
| Leak | Reachable but unnecessary | Map without removal |
| Heap dump | File with all objects | jcmd GC.heap_dump |
| Retained size | What would become free with it | Map: 800 MB |
| Dominator | Object that holds others alone | The service with the map |
| Path to GC root | Chain of those holding on | Static field, map, entry |
| Allocation rate | Newly created per second | 500 MB per second |

## CODE First example
Two caches. The first grows for ever, the second keeps only the three entries used last.
```java
Map<Integer, String> endless = new HashMap<>();

Map<Integer, String> limited = new LinkedHashMap<>(16, 0.75f, true) {
    @Override
    protected boolean removeEldestEntry(Map.Entry<Integer, String> eldest) {
        return size() > 3;
    }
};

for (int id = 0; id < 1_000; id++) {
    endless.put(id, "customer " + id);
    limited.put(id, "customer " + id);
}
System.out.println(endless.size() + " " + limited.keySet());      // 1000 [997, 998, 999]
```

## STEPS Level 2: Working knowledge
Finding a leak:
1. Look at the used heap after tidying up over several days. If it rises steadily, it is a leak. If it jumps, it is a single large request.
2. Take two heap dumps at an interval, or one shortly before the failure. Caution: taking it stops the service, and it contains customer data.
3. Open it with Eclipse MAT or VisualVM.
4. Sort by retained size. At the top, there is often already the culprit.
5. Look at the path to the GC root: which field of which class is holding on?
6. Compare the number of objects with what is to be expected in business terms. 2 million customers with 5,000 active?
7. Correct it: upper limit, lifetime, unregister, remove in finally.
8. Afterwards measure for just as long as before.

## DIAGRAM From the symptom to the culprit
Memory rises -> After tidying up, too? : check the curve
After tidying up, too? -> Heap dump : yes, a leak
After tidying up, too? -> Allocation profile : no, only a lot
Heap dump -> Largest retained size : sort
Largest retained size -> Path to GC root : who holds it
Path to GC root -> Static map without a limit : found

## TEXT Level 3: Advanced
The usual suspects in detail. Static collections and caches without a limit. ThreadLocal in thread pools, because the thread never ends. Listeners and callbacks that refer to a large object. Inner classes that are not static and hold the outer object. Keys with a changing hashCode, which can no longer be removed. Loggers or metrics with changing names: a label with the customer number creates a new time series per customer. Tasks in queues without a limit.

An OutOfMemoryError often hits the wrong one. The code in the stack trace only asked for the last kilobyte. The dump shows the real culprit.

After an OutOfMemoryError, a service is in an unclear state: any thread could have broken off in the middle. Therefore -XX:+ExitOnOutOfMemoryError and have it restarted.

Tuning means: reduce first what is created. Flight Recorder shows the places with the most allocations at low cost. Typical hits: loading whole tables, large JSON texts, logging with string building.

Then size. As a rule of thumb, the heap should be two to three times the data that remains after tidying up. -Xms equal to -Xmx avoids growing in operation. Too large is possible, too: more memory to look after without a benefit.

Do not take over long lists of options from old blogs. Many no longer exist or make it worse. Each option needs a reason and a measurement.

A cache needs three things: an upper limit, a lifetime and a measured hit rate.

## CODE Production example
Listeners that can be unregistered. subscribe returns an AutoCloseable, so the caller cannot forget how to unsubscribe, and try-with-resources works as well. It is better than weak references, where a listener may disappear at any moment without anyone knowing why.
```java
final class PriceFeed {
    private final Set<Subscription> subscriptions = ConcurrentHashMap.newKeySet();

    final class Subscription implements AutoCloseable {
        private final Consumer<Long> listener;

        private Subscription(Consumer<Long> listener) {
            this.listener = listener;
        }

        @Override
        public void close() {
            subscriptions.remove(this);           // nothing holds the listener any more
        }
    }

    Subscription subscribe(Consumer<Long> listener) {
        Subscription subscription = new Subscription(Objects.requireNonNull(listener));
        subscriptions.add(subscription);
        return subscription;
    }

    void publish(long cents) {
        for (Subscription subscription : subscriptions) {
            subscription.listener.accept(cents);
        }
    }

    int size() {
        return subscriptions.size();              // as a metric: must not grow for ever
    }
}
```

## TABLE This or that
| Observation | Leak | Heap too small | Too many allocations |
| After tidying up | Rises for days | High but constant | Low |
| GC frequency | Increases | High all the time | High under load |
| Tool | Heap dump | Curve of the heap | Flight Recorder |
| Remedy | Remove the reference | Larger heap | Change the code |
| Choose when | Steady growth | Data is really needed | Pauses under load |

## TEXT Level 4: Architect
Restarting every night is not a solution, but it can be an honest interim measure if it is written down with a date. Many small services restart so often through releases that nobody notices a leak, until there are no releases over the holidays.

Provide the tools before the failure: dumps on a volume that survives, enough space, access for a few, deletion after the analysis. A heap dump contains passwords and personal data.

Define limits for everything that can grow: caches, queues, sessions, metric names, uploads. A question for each design review: what grows here, and who stops it?

## TEXT A design decision
Customer data is needed in many places. Option one: a static ConcurrentHashMap. Option two: Caffeine with 10,000 entries and 10 minutes. Option three: Redis for all instances.

The team chooses option two: the upper limit is certain, the data is at most ten minutes old, and the hit rate is 92 percent. Option one would be a leak with an announcement. Option three would be worthwhile if loading were very expensive or if all instances had to see the same state.

## LIST Common mistakes
- A map as a cache without a limit. Grows for ever. Caffeine or a limit.
- ThreadLocal without remove. Lives as long as the pool. finally.
- Only increasing the heap in the event of a leak. It fails later. Find the cause.
- Believing the stack trace of the OutOfMemoryError. The wrong culprit. Heap dump.
- Passing on dumps by email. Customer data. Protected storage.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How can Java have a leak? | Reachable but unnecessary |
| Working | How do you find it? | Curve, dump, retained size, root |
| Advanced | Name typical causes | Map, ThreadLocal, listener, inner class |
| Architect | How do you prevent leaks in design? | Limits for everything that grows, metrics |

## LIST Remember
- Reachable means: stays.
- Look at the heap after tidying up.
- Who is holding it? is the question.
- Every cache needs a limit.
- Dumps contain secrets.
- Reduce first, then increase.

# Questions

## THEORY MEDIUM
In a heap dump, what is the difference between shallow size and retained size, and why does one look at the second when searching for a leak?
ANSWER: Shallow size is the object alone: a `HashMap` has 48 bytes. Retained size is everything that would become free if this object disappeared: the map with its entries, keys and values, perhaps 800 MB. When sorting by shallow size, one mostly sees `byte[]`, `String` and `HashMap.Node` at the top; they are the mass but not the cause. Retained size leads to the object that holds everything together. After that, I look at the path to the GC root to see which field of our program is holding on to it.
WHY: Objects that are held by several count for none of them. If nothing large appears in the list, one looks at groups by class or package.

## MULTIPLE_CHOICE MEDIUM
Which curve of the used heap points to a memory leak?
OPTIONS:
( ) It rises and falls regularly like the teeth of a saw
(*) The lowest points after each collection rise from day to day
( ) It rises quickly after the start and then stays the same
( ) It jumps up during a report and then falls again
ANSWER: The value after tidying up shows what is really being held. If this rises steadily under the same load, something is accumulating.
WHY: The saw teeth are normal: rubbish piles up and is collected. The rise after the start comes from caches and classes. The jump during a report is a single task with large demand and is a topic of its own.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;

public class Main {
    static final ThreadLocal<List<String>> SEEN = ThreadLocal.withInitial(ArrayList::new);
    static final Deque<Integer> LAST = new ArrayDeque<>();

    static int handle(String request) {
        SEEN.get().add(request);
        return SEEN.get().size();
    }

    static void remember(int value) {
        LAST.addLast(value);
        if (LAST.size() > 2) LAST.removeFirst();
    }

    public static void main(String[] args) throws InterruptedException {
        for (int i = 1; i <= 3; i++) { handle("r" + i); remember(i); }
        System.out.println(handle("r4") + " " + LAST);
        Thread other = new Thread(() -> System.out.println(handle("x")));
        other.start();
        other.join();
        SEEN.remove();
        System.out.println(handle("r5"));
    }
}
```
ANSWER: It prints `4 [2, 3]`, `1` and `1`. The list in the `ThreadLocal` grows with each request of the same thread. Another thread has its own. After `remove`, it begins anew. `LAST` never has more than two elements.
WHY: In a web server, the same threads live for weeks. Without `remove`, the list of each thread would grow for ever, and a request would see the data of an earlier one, which is also a security problem.

## CODING MEDIUM
Write a small cache with an upper limit and a lifetime. Entries that are too old must not be delivered. The clock should be replaceable for tests.
ANSWER: A `LinkedHashMap` in access order removes the entry not used for longest above the limit. Each value remembers its expiry time and is removed on reading if it is too old. `synchronized`, since even `get` changes the order.
WHY: Entries that expire and are never asked for again remain until they are pushed out by the limit; this is acceptable because the limit applies. Caffeine does all this faster and with statistics; use it in real projects.
EXAMPLE:
```java
final class ExpiringCache<K, V> {
    private record Timed<V>(V value, Instant expires) {}

    private final Map<K, Timed<V>> entries;
    private final Duration lifetime;
    private final Clock clock;

    ExpiringCache(int maxEntries, Duration lifetime, Clock clock) {
        this.lifetime = lifetime;
        this.clock = clock;
        this.entries = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, Timed<V>> eldest) {
                return size() > maxEntries;
            }
        };
    }

    synchronized void put(K key, V value) {
        entries.put(key, new Timed<>(value, clock.instant().plus(lifetime)));
    }

    synchronized Optional<V> get(K key) {
        Timed<V> found = entries.get(key);
        if (found == null) {
            return Optional.empty();
        }
        if (!clock.instant().isBefore(found.expires())) {
            entries.remove(key);
            return Optional.empty();
        }
        return Optional.of(found.value());
    }
}
```

## SCENARIO HARD
A service fails every 9 days with an `OutOfMemoryError`. The stack trace points to a harmless method that writes a log line. A heap dump of 3 GB is available. Describe how you proceed up to the lasting solution.
ANSWER: The stack trace only names the one who asked for the last kilobyte. I store the dump in a protected place, since it contains customer data, and open it with Eclipse MAT. The dominator tree shows the object with the largest retained size, for example a `ConcurrentHashMap` with 2.4 GB. The path to the GC root names the field, say `RateLimiter.windows`. I look at some entries: the key is the IP address, and nobody removes old ones. The calculation fits: 9 days times the number of new addresses times the size. As an immediate measure, a planned restart every 5 days, with a note and a date. The solution: an upper limit and a lifetime, for example Caffeine with `expireAfterAccess`. A test puts in a million addresses and checks the size. Then I observe the heap after tidying up for at least two weeks, longer than the previous period. Finally I search the code for further maps in fields without removal, and set an alarm on the heap after tidying up at 80 percent.
WHY: The small calculation from amount, size and time is an underestimated step. If it does not fit, one has perhaps found a second problem but not the main one.

# Subtopic: Memory management › Class loading

# Lesson

## TEXT Big picture
Before the JVM can use a class, it must load it: find the bytes, check them and prepare them. This happens only when the class is needed for the first time. Class loaders are responsible for it, arranged in a hierarchy. Normally, you notice nothing of this. But some of the most puzzling errors come from here: ClassNotFoundException, NoSuchMethodError, or "Bike cannot be cast to Bike". Whoever knows the rules can solve these in minutes instead of days.

## TEXT Level 1: Basics
Think of a company with a rule for finding forms. The employee first asks the boss, the boss asks the head office. Only if nobody above has the form does the employee look in their own cupboard.

This ensures that everybody uses the same official form and nobody slips in a forged one. This rule is called parent delegation. Our example: a service with 150 libraries, two of which bring the same class.

## TABLE Key terms
| Term | Meaning | Small example |
| Class loader | Finds and loads classes | Application class loader |
| Parent delegation | First ask the parent | Head office first |
| Classpath | List of places | Folders and JAR files |
| Linking | Check, prepare, connect | After loading |
| Initialisation | Run static blocks | At first use |
| Fat JAR | One file with everything | Spring Boot |

## CODE First example
The static block runs exactly once, at the first real use. Naming the class or an array of it is not enough.
```java
class Tariff {
    static {
        System.out.println("Tariff is initialised");
    }

    static int basePrice() {
        return 100;
    }
}

System.out.println("start");                          // start
Tariff[] none = new Tariff[3];                        // nothing happens
Class<?> known = Tariff.class;                        // nothing happens either
System.out.println(Tariff.basePrice());               // Tariff is initialised, then 100
System.out.println(Tariff.basePrice());               // 100
System.out.println(String.class.getClassLoader());    // null, the bootstrap loader
```

## STEPS Level 2: Working knowledge
The way of a class:
1. Loading: the loader finds the bytes and creates a Class object.
2. Checking: is the bytecode valid?
3. Preparing: static fields get their default value, such as 0.
4. Connecting: names of other classes are replaced by references, often only when needed.
5. Initialising: static values and blocks, in the order of the source text, the parent class first.

Understanding errors:
6. ClassNotFoundException: somebody looked for a class by name, and it is missing.
7. NoClassDefFoundError: it was there when compiling and is missing now, or its initialisation failed.
8. NoSuchMethodError: a different version of the library than when compiling.
9. For 6 to 8: mvn dependency:tree or gradle dependencies, and -Xlog:class+load shows where a class comes from.

## DIAGRAM Asking upwards
Your class needs Bike -> Application loader : load
Application loader -> Platform loader : asks first
Platform loader -> Bootstrap loader : asks first
Bootstrap loader -> Platform loader : does not have it
Platform loader -> Application loader : does not have it
Application loader -> Classpath : looks itself

## TEXT Level 3: Advanced
A class is identified by its name and its loader. If two loaders load the same file, two different classes arise. This explains the message "Bike cannot be cast to Bike". In application servers with several applications, this is intended: each has its own versions.

Web containers turn the order around for applications: first their own classes, then the parent. So an application can bring a different version of a library than the server.

ExceptionInInitializerError: a static block failed. The first message contains the cause. Each further use only says NoClassDefFoundError: Could not initialize class. So always look for the first error in the log.

Initialisation is safe for threads: the JVM lets only one thread do it. The holder pattern for singletons relies on this. But two classes that need each other in their static blocks can block each other for ever.

Constants with static final and a value known at compile time are copied into the classes that use them. If you change the constant and only compile one class, the others still have the old value.

A class is only unloaded with its loader. If a single object of an application remains referenced after its removal, the whole loader with all classes stays in the metaspace.

ServiceLoader finds implementations of an interface on the classpath without knowing their names. JDBC drivers register in this way.

For a quicker start, the JVM can store classes that have already been prepared, known as class data sharing. Newer versions extend this with an AOT cache.

## CODE Production example
Finding out where a class really comes from. This is the quickest answer to a NoSuchMethodError in production: two versions of a library, and the wrong one comes first. The second method finds all places at which the class exists.
```java
static String originOf(Class<?> type) {
    CodeSource source = type.getProtectionDomain().getCodeSource();
    String place = source == null || source.getLocation() == null
            ? "JDK"
            : source.getLocation().toString();
    ClassLoader loader = type.getClassLoader();
    return type.getName() + " from " + place
            + " by " + (loader == null ? "bootstrap" : loader.getClass().getSimpleName());
}

static List<URL> allPlacesOf(String className, ClassLoader loader) throws IOException {
    String resource = className.replace('.', '/') + ".class";
    return Collections.list(loader.getResources(resource));      // more than one: a conflict
}
```

## TABLE This or that
| Message | Meaning | First step |
| ClassNotFoundException | Searched by name, missing | Dependency, spelling |
| NoClassDefFoundError | Was there when compiling | Scope of the dependency, first error |
| NoSuchMethodError | Other version | Dependency tree |
| ClassCastException with the same name | Two loaders | Who loads it twice? |
| Choose when | Read the message exactly | Then the tool |

## TEXT Level 4: Architect
Most class loading problems are dependency problems. Keep versions in one place, for example with a BOM, let the build report duplicates, and update regularly in small steps.

Plugins that are loaded at runtime sound tempting. They bring loaders of their own, versions that contradict each other, and leaks when replacing. Often a separate service or a simple interface with configuration is enough.

The start time is an architecture topic if instances are to be started within seconds. Fewer libraries, class data sharing and, if necessary, native compilation help, in this order.

## TEXT A design decision
Partners should be able to bring their own tariff calculations. Option one: load their JAR files at runtime with an own class loader. Option two: a rule language with configuration. Option three: partners offer a web interface that we call.

The team chooses option two for the 90 percent of cases that consist of levels and discounts. Option one would run foreign code in our process, with all our rights. Option three is offered to the two large partners with special wishes; there, a time limit and a replacement price protect us.

## LIST Common mistakes
- Two versions of a library. NoSuchMethodError. Set one version.
- Complicated things in static blocks. The class is unusable after an error. Normal methods.
- Only reading the last error. The cause was in the first. Go up in the log.
- Changing constants without compiling everything. Old values. Complete build.
- Own class loaders without need. Leaks and riddles. Simpler ways first.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | When is a class loaded? | At first use |
| Working | What is parent delegation for? | Security, one version of the core classes |
| Advanced | ClassNotFoundException or NoClassDefFoundError? | By name, missing at runtime |
| Architect | How do you avoid version conflicts? | BOM, check in the build, small updates |

## LIST Remember
- Loaded at first use.
- First ask the parent.
- Name and loader identify a class.
- NoSuchMethodError means: wrong version.
- The first error counts.
- Keep static blocks simple.

# Questions

## THEORY MEDIUM
What is the difference between `ClassNotFoundException` and `NoClassDefFoundError`?
ANSWER: `ClassNotFoundException` is a checked exception. It comes when code looks for a class by its name, for example with `Class.forName("...")`, and it is not on the classpath; typical with a missing driver or a typing error in the configuration. `NoClassDefFoundError` is an error of the JVM: the class was there when compiling, but at runtime it cannot be found, for example because the dependency has the wrong scope. It also comes if the static initialisation of the class failed earlier; then the message is "Could not initialize class".
WHY: In the last case, the class is there, and searching in the classpath leads nowhere. The real cause is in an earlier `ExceptionInInitializerError`, often thousands of lines higher up in the log.

## MULTIPLE_CHOICE MEDIUM
After updating a library, `NoSuchMethodError` appears in production. The project compiles without errors. What is the most probable cause?
OPTIONS:
( ) The method is `private` and is called by reflection
( ) The class loader has not yet initialised the class that contains the method
(*) At runtime, a different version of a library is on the classpath
( ) The JIT compiler has removed an unused method
ANSWER: When compiling, a version with the method was used, at runtime another one is found. Often a second dependency brings an older version with it.
WHY: The dependency tree shows who brings which version. The remedy is a fixed version in one place, for example through a BOM. `-Xlog:class+load` shows the file from which the class was actually loaded.

## CODE_OUTPUT HARD
What does this program print?
```java
public class Main {
    static class Config {
        static final int FIXED = 7;
        static final Integer BOXED = 8;
        static { System.out.println("init"); }
    }

    static class Broken {
        static int value = Integer.parseInt("x");
    }

    public static void main(String[] args) {
        System.out.println(Config.FIXED);
        System.out.println(Config.BOXED);
        for (int i = 0; i < 2; i++) {
            try {
                System.out.println(Broken.value);
            } catch (Throwable t) {
                System.out.println(t.getClass().getSimpleName());
            }
        }
    }
}
```
ANSWER: It prints `7`, `init`, `8`, `ExceptionInInitializerError` and `NoClassDefFoundError`. `FIXED` is a compile-time constant and was copied into `Main`, so the class is not even touched. `BOXED` is not one, and the first access initialises. A failed initialisation is not repeated.
WHY: The second message no longer names the cause directly. Whoever only sees the last lines of the log is looking for a missing class that is actually there.

## CODING MEDIUM
Write a singleton whose object is only created at the first access and exactly once, without `synchronized` and without `volatile`. Explain why it is safe.
ANSWER: A nested static class holds the object. It is only initialised when `get()` is called for the first time. The JVM guarantees that the initialisation of a class is carried out by one thread only and that all others see the result.
WHY: If creating it fails, the class remains unusable for ever; every further access brings `NoClassDefFoundError`. For things that can fail, such as a connection, this pattern is therefore unsuitable. In Spring applications, a bean takes over this task.
EXAMPLE:
```java
final class TariffTable {
    private final Map<String, Long> centsPerMinute;

    private TariffTable() {
        this.centsPerMinute = Map.of("STANDARD", 15L, "STUDENT", 10L);
    }

    private static final class Holder {
        static final TariffTable INSTANCE = new TariffTable();
    }

    static TariffTable get() {
        return Holder.INSTANCE;
    }

    long centsPerMinute(String tariff) {
        Long cents = centsPerMinute.get(tariff);
        if (cents == null) {
            throw new IllegalArgumentException("unknown tariff: " + tariff);
        }
        return cents;
    }
}
```

## SCENARIO HARD
Two services each work on their own. After combining them in one project, one gets "class com.partner.Price cannot be cast to class com.partner.Price" and, at another point, `NoSuchMethodError` in a JSON library. How do you proceed?
ANSWER: These are two different problems. The `NoSuchMethodError` means that both parts bring different versions of the JSON library, and only one is on the classpath. I look at the dependency tree, choose a version that suits both, usually the newer, and fix it in one place. Then I run the tests of both parts. The message with the same name on both sides means that the class was loaded by two different loaders. The full message also names both loaders. Typical causes: the class is in the application and additionally in the server or in a plugin; or development tools with a restart function load the classes of the project anew but not those from a cache. I determine the origin with `getProtectionDomain().getCodeSource()` and see to it that the common class lies in one place only. For the future, the build should report duplicate classes, for example with the Maven Enforcer.
WHY: Copying the missing method or excluding dependencies by chance until it runs leads to a build that nobody understands. First find out what is loaded from where, then decide.
