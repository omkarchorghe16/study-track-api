# Topic: Core Java

# Subtopic: Collections framework › Queue, Deque and PriorityQueue

# Lesson

## TEXT Big picture
A queue holds things that still have to be done and determines who is next. Whoever comes first is served first: Queue. At both ends: Deque. The most important first: PriorityQueue. Of course one could do this with a list, but removing at the front is slow there, and the intention is not visible. Queues are also the bridge between threads: one creates tasks, another works through them, and the queue compensates for different speeds.

## TEXT Level 1: Basics
Think of a doctor's practice. Normally the order of arrival applies: a queue. In the emergency department, the most serious case comes first, no matter when it came: a priority queue. A pile of plates, where you put on top and take from the top, is a stack, and a Deque can do that, too.

Our example: a workshop that repairs bikes.

## TABLE Key terms
| Term | Meaning | Small example |
| FIFO | First in, first out | Normal queue |
| LIFO | Last in, first out | Stack |
| offer, poll, peek | Add, take, look; without an exception | poll gives null if empty |
| add, remove, element | The same, with an exception | remove throws if empty |
| Heap | Tree in an array, smallest at the top | Inside PriorityQueue |
| BlockingQueue | Waits when empty or full | Between threads |

## CODE First example
The same class works as a queue and as a stack. The priority queue takes the smallest first.
```java
Deque<String> queue = new ArrayDeque<>();
queue.offerLast("B-1");
queue.offerLast("B-2");
System.out.println(queue.pollFirst());          // B-1: first in, first out

Deque<String> stack = new ArrayDeque<>();
stack.push("B-1");
stack.push("B-2");
System.out.println(stack.pop());                // B-2: last in, first out

record Repair(String bike, int urgency) {}
Queue<Repair> repairs = new PriorityQueue<>(Comparator.comparingInt(Repair::urgency).reversed());
repairs.add(new Repair("B-7", 1));
repairs.add(new Repair("B-8", 9));
System.out.println(repairs.poll().bike());      // B-8: most urgent first
```

## STEPS Level 2: Working knowledge
Choosing and using:
1. For a queue or stack in one thread: ArrayDeque. Not LinkedList, not Stack.
2. For the smallest or most important: PriorityQueue with a Comparator.
3. Between threads: ArrayBlockingQueue or LinkedBlockingQueue with an upper limit.
4. For things that are only due later: DelayQueue or a ScheduledExecutorService.
5. Use offer, poll and peek if empty is normal; the other three if empty is an error.
6. With a BlockingQueue, put waits when it is full, and take when it is empty. offer and poll exist with a time limit.
7. To print a PriorityQueue in sorted order, take the elements out one by one. Iterating shows no sorted order.
8. If equal priority should keep the order of arrival, add a running number.

## DIAGRAM Producers and consumers
Producer 1 -> BlockingQueue : put
Producer 2 -> BlockingQueue : put
BlockingQueue -> Worker 1 : take
BlockingQueue -> Worker 2 : take
Worker 1 -> Database : saves
Worker 2 -> Database : saves

## TEXT Level 3: Advanced
ArrayDeque uses an array as a ring: two positions for beginning and end wander in a circle. Both ends are O(1), and no node objects arise. It does not allow null, because poll returns null for "empty".

PriorityQueue is a binary heap in an array. The parent at position i has its children at 2i+1 and 2i+2 and is never larger than they are. Adding and taking are O(log n), looking at the smallest is O(1). But remove(object) and contains must search everything, O(n). If all elements are known at the beginning, the heap can be built in O(n).

If the priority of an element changes while it is inside, the heap does not notice. Take it out, change it, and put it in again.

BlockingQueue is safe for threads, and handing over is visible: everything that the producer did before put is seen by the consumer after take.

An upper limit is important. Without one, an overload piles up in memory until it is full, and the oldest tasks have long become worthless. With a limit, the producer slows down automatically, or one can refuse. This is called backpressure.

Ending cleanly: either interrupt the workers, or put in a special last element ("poison pill") per worker.

LinkedTransferQueue and SynchronousQueue hand over directly from thread to thread, without storing. The pool from newCachedThreadPool works with it.

## CODE Production example
The ten most rented stations out of millions. It is better than sorting everything: the heap only ever holds ten entries, so memory remains tiny and the effort is n times log 10. The smallest of the best is at the top and is replaced when a better one comes.
```java
static <T> List<T> largest(Iterable<T> items, int count, Comparator<? super T> order) {
    if (count < 1) {
        throw new IllegalArgumentException("count must be at least 1");
    }
    PriorityQueue<T> best = new PriorityQueue<>(order);     // the smallest of the best on top
    for (T item : items) {
        if (best.size() < count) {
            best.add(item);
        } else if (order.compare(item, best.peek()) > 0) {
            best.poll();
            best.add(item);
        }
    }
    List<T> result = new ArrayList<>(best);
    result.sort(order.reversed());
    return result;
}
```

## TABLE This or that
| Aspect | ArrayDeque | PriorityQueue | ArrayBlockingQueue |
| Order | Arrival, both ends | Smallest first | Arrival |
| Add, take | O(1) | O(log n) | O(1), may wait |
| Limit | None | None | Fixed |
| Several threads | No | No | Yes |
| Choose when | Queue, stack | Most important first | Handing over between threads |

## TEXT Level 4: Architect
A queue in memory is lost at a restart. If a task must not get lost, it belongs in a table or in a message system such as Kafka or RabbitMQ. The queue in memory is for things that can be repeated or whose loss is acceptable.

A queue does not solve overload, it only postpones it. If more arrives permanently than is worked off, it grows without end. So measure its length and above all the age of the oldest element, and decide beforehand what is refused.

Priorities have a side effect: unimportant tasks may never have their turn. Let the priority rise with waiting time, or reserve a part of the workers.

## TEXT A design decision
Receipts are to be sent as an email. Option one: an ArrayBlockingQueue with two workers in the service. Option two: a table as a queue in the database. Option three: a message broker.

The team chooses option two: the task is written in the same transaction as the end of the rental, survives restarts, and FOR UPDATE SKIP LOCKED distributes it to several instances. For sending statistics, whose loss does not hurt, option one would be enough. With many receivers and large amounts, option three would be right.

## LIST Common mistakes
- LinkedBlockingQueue without a limit. Memory runs full. Give the capacity.
- Printing a PriorityQueue and expecting it sorted. Take them out singly.
- Using java.util.Stack. Old, with locks and access in the middle. ArrayDeque.
- Changing the priority inside. The order becomes wrong. Remove and add.
- poll without checking for null. NullPointerException.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Queue or stack? | FIFO, LIFO, ArrayDeque |
| Working | What is the difference between poll and remove? | null or exception |
| Advanced | How does a PriorityQueue work? | Heap, O(log n), not sorted inside |
| Architect | What happens at overload? | Limit, backpressure, refuse, persistence |

## LIST Remember
- ArrayDeque for queues and stacks.
- PriorityQueue: only the first is certain.
- Between threads, a limit always.
- offer, poll, peek do not throw.
- What must not get lost does not belong in memory.

# Questions

## THEORY MEDIUM
Why should one use `ArrayDeque` instead of `java.util.Stack` for a stack?
ANSWER: `Stack` extends `Vector`. So it inherits methods such as `add(index, x)` and `remove(index)`, with which one can reach into the middle, and this contradicts the idea of a stack. In addition, each call takes a lock that nobody needs. `ArrayDeque` works without locks, uses an array as a ring and offers `push`, `pop` and `peek`. The documentation of `Stack` itself recommends `Deque`. Two differences: `ArrayDeque` does not allow `null`, and it iterates from the top to the bottom, while `Stack` iterates the other way round.
WHY: If several threads share a stack, `ConcurrentLinkedDeque` or `LinkedBlockingDeque` is the right choice, not `Stack`: its single locks do not protect a sequence of calls.

## MULTIPLE_CHOICE MEDIUM
A worker thread should wait until a task arrives in a `BlockingQueue`, without using computing time. Which method does it call?
OPTIONS:
( ) `poll()` in a loop until something other than `null` comes
( ) `peek()`, because it waits for the first element
( ) `remove()`, because it blocks if the queue is empty
(*) `take()`, because it sleeps until something is there
ANSWER: `take` blocks the thread without using the processor and is woken by the next `put`. `poll()` without parameters returns `null` at once, `remove()` throws an exception, and `peek()` never waits.
WHY: `poll(1, TimeUnit.SECONDS)` is a good middle way if the worker should regularly check whether it is to end. `take` reacts to an interrupt with an `InterruptedException`, and this is the usual way to stop it.

## CODING MEDIUM
Write a method that checks whether the brackets `()`, `[]` and `{}` in a text are set correctly. `a(b[c]{d})` is correct, `(]` and `((` are not.
ANSWER: A stack remembers which closing bracket is expected. For an opening one, the matching closing one is put on top. For a closing one, it must be the same as the one on top. At the end, the stack must be empty. O(n).
WHY: Common mistakes: forgetting that the stack can already be empty with a closing bracket, and forgetting the check at the end, so that `((` counts as correct. A simple counter is not enough, since `([)]` would pass.
EXAMPLE:
```java
static boolean bracketsMatch(String text) {
    Deque<Character> expected = new ArrayDeque<>();
    for (char c : text.toCharArray()) {
        switch (c) {
            case '(' -> expected.push(')');
            case '[' -> expected.push(']');
            case '{' -> expected.push('}');
            case ')', ']', '}' -> {
                if (expected.isEmpty() || expected.pop() != c) {
                    return false;
                }
            }
            default -> { }
        }
    }
    return expected.isEmpty();
}
```

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Deque<Integer> d = new ArrayDeque<>();
        d.push(1);
        d.addLast(2);
        d.push(3);
        d.offerFirst(4);
        System.out.println(d + " " + d.pop() + " " + d.pollLast() + " " + d.peek());

        PriorityQueue<String> p = new PriorityQueue<>(
                Comparator.comparingInt(String::length).thenComparing(Comparator.reverseOrder()));
        Collections.addAll(p, "bb", "a", "ccc", "c", "aa");
        StringBuilder order = new StringBuilder();
        while (!p.isEmpty()) order.append(p.poll()).append(' ');
        System.out.println(order.toString().strip() + " " + p.poll());
    }
}
```
ANSWER: It prints `[4, 3, 1, 2] 4 2 3` and `c a bb aa ccc null`. `push` and `offerFirst` add at the front, `addLast` at the back. The priority queue sorts by length first, and by the reversed alphabet for the same length. `poll` on an empty queue returns `null`.
WHY: `pop` takes from the front as well. With `Deque` one should decide for one manner of speaking: either `push/pop/peek` for a stack or `offerLast/pollFirst` for a queue.

## SCENARIO HARD
A service accepts orders and puts them into a `LinkedBlockingQueue` without a limit; four workers process them. During a campaign the service needed more and more memory, crashed, and 80,000 orders were lost. How do you change the design?
ANSWER: There were two mistakes: no limit, and orders only in memory. First the loss: an accepted order must be stored before we answer "accepted", in a table in the same transaction or in a message broker. The workers fetch from there, and a restart loses nothing. Because an order can then be processed twice, processing needs an id that recognises repetitions. Second the overload: I measure how many each worker manages per second, and whether more workers help or the database is the limit. The amount that is accepted gets an upper limit; above it, we answer with 503 or 429 and Retry-After instead of taking on work we cannot do. I set alarms on the age of the oldest order. Finally, a load test with the amounts of the campaign, including a restart in the middle.
WHY: Only setting a limit for the queue would have prevented the crash but not the loss at the next release. The two questions "how much?" and "what if we restart?" must be answered separately.

# Subtopic: Collections framework › Comparable and Comparator

# Lesson

## TEXT Big picture
To sort, a program must know which of two things comes first. For numbers and texts, Java knows it; for a rental, you must say it. Comparable is the built-in, natural order of a class: the class compares itself. A Comparator is an order from outside, of which there can be as many as you like: by date, by price, by name. Before Java 8, a comparator was a confusing anonymous class. Today, it can be put together from small parts like a sentence.

## TEXT Level 1: Basics
Think of books. On the back there is a number by which the library sorts them: this is the natural order. But you may also sort them at home by colour or by size: these are orders from outside, and the book does not need to know anything about it.

The comparison answers with a number: negative means "before", zero "equal", positive "after". Our example: a list of rentals.

## TABLE Key terms
| Term | Meaning | Small example |
| compareTo | Method of Comparable | a.compareTo(b) |
| compare | Method of Comparator | c.compare(a, b) |
| Natural order | The one of the class itself | Numbers, dates, texts |
| Stable | Equal ones keep their order | List.sort |
| Total order | Every pair can be compared | Consistent for all |
| thenComparing | Next criterion if equal | By city, then name |

## CODE First example
Three orders for the same list, without changing the class.
```java
record Rental(String city, int minutes, long cents) {}

List<Rental> rentals = new ArrayList<>(List.of(
        new Rental("Berlin", 40, 600), new Rental("Aachen", 15, 225), new Rental("Berlin", 10, 150)));

rentals.sort(Comparator.comparingInt(Rental::minutes));
System.out.println(rentals.get(0).minutes());                      // 10

rentals.sort(Comparator.comparing(Rental::city)
        .thenComparing(Rental::cents, Comparator.reverseOrder()));
System.out.println(rentals.get(0).city() + " " + rentals.get(1).cents());   // Aachen 600

System.out.println(Collections.max(rentals, Comparator.comparingLong(Rental::cents)).minutes());   // 40
```

## STEPS Level 2: Working knowledge
Writing orders:
1. Is there one obvious order for the class, such as for a date or a version? Comparable.
2. Otherwise, or if you do not own the class: Comparator.
3. Build it with Comparator.comparing(Type::field).
4. For int, long and double, use comparingInt and so on. It avoids boxes.
5. Add thenComparing for further criteria.
6. reversed turns round the whole order so far. For only one field, pass Comparator.reverseOrder().
7. For fields that may be null: Comparator.nullsLast(...).
8. For names in a language, use Collator. Otherwise, umlauts come after z.
9. In an own compareTo, never subtract, but use Integer.compare.

## DIAGRAM Comparing by several criteria
Two rentals -> Compare city : first
Compare city -> Result : different
Compare city -> Compare price : equal
Compare price -> Result : different
Compare price -> Compare id : equal
Compare id -> Result : unambiguous

## TEXT Level 3: Advanced
A comparison must keep to rules. If a comes before b, then b must come after a. If a comes before b and b before c, then a comes before c. If two are equal, they must behave in the same way toward all others. If you break this, sorting sometimes gives wrong results and sometimes throws "Comparison method violates its general contract". This appears only with certain data and from 32 elements on, so usually in production.

The classic breach: return a - b. With large numbers of opposite signs, it overflows, and the result has the wrong sign.

compareTo should agree with equals: 0 exactly when equals gives true. If not, TreeSet and TreeMap behave differently from HashSet. BigDecimal is the famous exception.

List.sort uses TimSort. It is stable, needs at most O(n log n), and recognises parts that are already sorted; a nearly sorted list takes almost only O(n). For primitive arrays, a quicksort with two pivots is used. It is not stable, but with plain numbers nobody can notice this.

Because it is stable, one can sort in two steps: first by name, then by city, and within a city the names remain sorted.

The comparison is called often, about n times log2 n. If the key is expensive to calculate, calculate it once beforehand.

comparing with reversed in a chain sometimes confuses the type recognition: Comparator.comparing(r -> r.city()).reversed() does not compile. With a method reference or a type in the lambda it does.

## CODE Production example
Sorting by a wish of the user. It is better than building SQL or using reflection with the name of a field: only known columns are allowed, and the id as the last criterion makes the order unambiguous. Without it, rows with equal values would jump between pages.
```java
record Row(long id, String customer, Instant start, Long cents) {}      // cents is null while running

enum SortBy {
    CUSTOMER(Comparator.comparing(Row::customer, String.CASE_INSENSITIVE_ORDER)),
    START(Comparator.comparing(Row::start)),
    PRICE(Comparator.comparing(Row::cents, Comparator.nullsLast(Comparator.naturalOrder())));

    private final Comparator<Row> order;

    SortBy(Comparator<Row> order) {
        this.order = order;
    }

    Comparator<Row> comparator(boolean descending) {
        Comparator<Row> chosen = descending ? order.reversed() : order;
        return chosen.thenComparingLong(Row::id);
    }
}

static List<Row> sorted(Collection<Row> rows, SortBy by, boolean descending) {
    return rows.stream().sorted(by.comparator(descending)).toList();
}
```

## TABLE This or that
| Aspect | Comparable | Comparator |
| Where | In the class itself | Outside |
| How many | One | Any number |
| Method | compareTo(other) | compare(a, b) |
| For foreign classes | No | Yes |
| Choose when | One obvious order | Views, wishes, several orders |

## TEXT Level 4: Architect
Sort where the data is. The database can use an index and return only the first 20 rows; loading a million rows in order to sort them is waste. But the rules of the database and of Java differ, for example for umlauts, upper and lower case and null. Do not mix both in one list, or the order will be wrong at the border between pages.

An order is part of the interface. If customers rely on it, name it in the documentation and make it unambiguous. "By date" is not enough if two have the same second.

Orders that belong to the business, such as the ranking of search results, change often. Keep them in one place, with tests that show examples.

## TEXT A design decision
Bikes nearby should be shown by distance and battery. Option one: a Comparator by distance, then battery. Option two: a calculated number from both. Option three: let the user choose.

The team chooses option two: with option one, the battery would only count if the distance were exactly equal, that is, never. The number is distance in metres plus 10 metres for each missing percent below 40. It is one method, can be tested and adjusted. For administrators there is additionally option three, since they are looking for something specific.

## LIST Common mistakes
- a - b as a comparison. Overflow. Integer.compare.
- compareTo without all relevant fields. TreeSet loses elements. The id at the end.
- reversed at the wrong place. Everything is turned round. reverseOrder for one field.
- null values in the field. Exception in the middle of sorting. nullsLast.
- Sorting by a value that changes meanwhile. The contract is violated. Copy it beforehand.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you sort objects by two fields? | comparing, thenComparing |
| Working | When Comparable? | One natural order, own class |
| Advanced | Why not a - b? | Overflow, contract, exception in sort |
| Architect | Where should be sorted? | Database, index, unambiguous for pages |

## LIST Remember
- Negative, zero, positive.
- comparing and thenComparing like a sentence.
- Never subtract.
- An unambiguous last criterion.
- reversed turns everything round so far.
- List.sort is stable.

# Questions

## THEORY MEDIUM
Why is `return a.minutes - b.minutes;` dangerous as a comparison?
ANSWER: The subtraction can overflow. With `a = 2,000,000,000` and `b = -2,000,000,000`, the result would be 4 billion; as an `int`, it becomes negative, and the larger number counts as the smaller. The order is then wrong or even contradictory, and `sort` can throw an exception. `Integer.compare(a, b)` or `Comparator.comparingInt` is right and just as fast.
WHY: For values that are certainly small and not negative, such as minutes, it works. But nobody checks that for ever, and the correct way is not longer.

## THEORY HARD
What does "Comparison method violates its general contract!" mean, and how do you find the cause?
ANSWER: `sort` has noticed that the comparison contradicts itself: for example a before b, b before c, but c before a. Typical causes: a subtraction that overflows; a special case for `null` that is handled on one side only; comparing with a tolerance, such as "equal if the difference is under 5"; a value that changes during sorting, such as the current time; or chance. To find it, I test the comparison with the affected data for all pairs and triples: is `compare(a,b)` the reverse of `compare(b,a)`, and is the order transitive?
WHY: The exception is not thrown reliably. The algorithm only notices some contradictions, and smaller lists take another way. So it is missing in tests, and the order may already have been wrong for a long time.

## MULTIPLE_CHOICE MEDIUM
Rentals should be sorted by city ascending and within a city by price descending. Which is right?
OPTIONS:
( ) `comparing(Rental::city).thenComparing(Rental::cents).reversed()`
( ) `comparing(Rental::cents).reversed().thenComparing(Rental::city)`
(*) `comparing(Rental::city).thenComparing(Rental::cents, reverseOrder())`
( ) `comparing(Rental::city).reversed().thenComparing(Rental::cents)`
ANSWER: `reverseOrder()` as the second parameter turns only the price round. `reversed()` always concerns the entire order that stands before it.
WHY: The first variant sorts both descending. The second sorts by price first, and the city would only count with equal prices. The fourth turns the city round and not the price.

## MULTIPLE_CHOICE HARD
`List.sort` is stable. What does this mean in practice?
OPTIONS:
(*) Elements that compare as equal keep their previous order
( ) The list can be read by other threads during sorting
( ) Sorting always takes the same time, regardless of the data
( ) The list stays sorted when elements are added later
ANSWER: Stability concerns only elements for which the comparison gives 0. So one can first sort by the less important and then by the more important criterion.
WHY: For `int[]`, `Arrays.sort` is not stable, which does not matter with plain numbers. `parallelSort` and `sorted()` on ordered streams are stable for objects as well.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> names = new ArrayList<>(Arrays.asList("bob", "Al", null, "carl", "Bo"));
        names.sort(Comparator.nullsFirst(Comparator.comparingInt(String::length)));
        System.out.println(names);
        names.removeIf(Objects::isNull);
        names.sort(null);
        System.out.println(names);
        names.sort(String.CASE_INSENSITIVE_ORDER.reversed());
        System.out.println(names);
    }
}
```
ANSWER: It prints `[null, Al, Bo, bob, carl]`, `[Al, Bo, bob, carl]` and `[carl, bob, Bo, Al]`. `Al` and `Bo` have the same length and keep their order. `sort(null)` means the natural order: capital letters stand before small ones. The last order ignores the case and is reversed.
WHY: Without `nullsFirst`, `String::length` would throw a `NullPointerException` for the `null` element. A pure `naturalOrder()` does this as well.

## CODING MEDIUM
Version numbers such as `1.10.2` and `1.9` should be sorted correctly. Write a record `Version` with a natural order; missing parts count as 0.
ANSWER: As texts, `1.10` would come before `1.9`. So the parts are read as numbers and compared one after another. `equals` must fit with it: `1.0` and `1` should be equal, so zeros at the end are removed when reading.
WHY: If one left the zeros, `compareTo` would give 0 and `equals` false; a `TreeSet` and a `HashSet` would then have different contents. Additions such as `-beta` are not covered here; for semantic versioning there are libraries.
EXAMPLE:
```java
record Version(List<Integer> parts) implements Comparable<Version> {
    Version {
        int end = parts.size();
        while (end > 0 && parts.get(end - 1) == 0) {
            end--;
        }
        parts = List.copyOf(parts.subList(0, end));
    }

    static Version parse(String text) {
        return new Version(Arrays.stream(text.split("\\.")).map(Integer::valueOf).toList());
    }

    @Override
    public int compareTo(Version other) {
        for (int i = 0; i < Math.max(parts.size(), other.parts.size()); i++) {
            int mine = i < parts.size() ? parts.get(i) : 0;
            int theirs = i < other.parts.size() ? other.parts.get(i) : 0;
            if (mine != theirs) {
                return Integer.compare(mine, theirs);
            }
        }
        return 0;
    }
}
```

## SCENARIO MEDIUM
In a list with pages, sorted by date, users report that some entries appear on two pages and others never. The query is `ORDER BY rental_date LIMIT 20 OFFSET 20`. What is the reason, and what do you change?
ANSWER: `rental_date` is not unique: many rentals have the same day. For equal values, the database may return any order, and it may be different for each query. So an entry is at position 20 one time and at 21 the next. I add a unique last criterion: `ORDER BY rental_date DESC, id DESC`, with a matching index. The same rule applies to sorting in Java, `thenComparing(Rental::id)`. A second cause remains: if new rentals are added while someone is leafing through, everything moves. Against this, keyset paging helps: "the next 20 after this date and this id" instead of an offset; it is also quick on page 5,000.
WHY: In the test, it works by chance, since with little data the database usually reads in the same order. A test with 50 entries of the same date reveals it at once.

# Subtopic: Collections framework › Iterator and fail-fast vs fail-safe

# Lesson

## TEXT Big picture
An iterator walks through a collection, element by element, without the caller knowing how the collection is built inside. A for-each loop uses it invisibly. Before, each structure had its own way of walking through, and the inside was open. The interesting question is: what happens if somebody changes the collection during the walk? Some iterators stop immediately with an exception, others continue. These two kinds are called fail-fast and fail-safe.

## TEXT Level 1: Basics
Think of a guide who leads a group through a museum and ticks off the rooms. If somebody rebuilds the rooms during the tour, there are two ways. The strict guide stops: the plan is no longer right. The relaxed one goes on, either with a photo of the old plan or with whatever he finds.

Our example: a list of rentals from which finished ones should be deleted.

## TABLE Key terms
| Term | Meaning | Small example |
| Iterable | Can be walked through | Every Collection |
| Iterator | hasNext, next, remove | list.iterator() |
| Structural change | Adding or deleting | Not: replacing a value |
| modCount | Counter of structural changes | Inside ArrayList |
| Fail-fast | Exception at once | ArrayList, HashMap |
| Snapshot | Picture of a moment | CopyOnWriteArrayList |
| Weakly consistent | Living, without an exception | ConcurrentHashMap |

## CODE First example
The compiler turns a for-each loop into a while loop with an iterator. With this one, deleting is allowed.
```java
List<String> bikes = new ArrayList<>(List.of("B-1", "X-2", "X-3", "B-4"));

Iterator<String> it = bikes.iterator();
while (it.hasNext()) {
    if (it.next().startsWith("X")) {
        it.remove();                          // deletes the one last returned
    }
}
System.out.println(bikes);                    // [B-1, B-4]

try {
    for (String bike : bikes) {
        bikes.add("B-9");                     // changes the list behind the iterator's back
    }
} catch (ConcurrentModificationException e) {
    System.out.println("stopped");            // stopped
}
```

## STEPS Level 2: Working knowledge
Changing while walking through:
1. Deleting by a condition: collection.removeIf(condition). Nearly always the best way.
2. Deleting with more logic: iterator.remove().
3. Replacing values in a list: list.replaceAll(...) or ListIterator.set.
4. Adding: collect the new ones in a second list and add them afterwards.
5. Building a new list: stream().filter(...).toList().
6. For maps: map.entrySet().removeIf(...), or entry.setValue(...).
7. If another thread changes it: a concurrent collection, or a lock around the whole loop.
8. Never catch ConcurrentModificationException and continue. It is a message about a bug.

## DIAGRAM What the iterator of an ArrayList checks
Create iterator -> Remember modCount : for example 4
Remember modCount -> next() : loop
next() -> modCount still 4? : compare
modCount still 4? -> Return element : yes
modCount still 4? -> Exception : no
list.add(...) -> modCount becomes 5 : change
modCount becomes 5 -> modCount still 4? : is noticed

## TEXT Level 3: Advanced
Despite its name, the exception usually has nothing to do with threads. A single thread that deletes in a for-each loop is the most frequent cause.

It is not a guarantee. The documentation says "best effort". A famous example: if you delete the second-to-last element of an ArrayList in the loop, no exception occurs. hasNext compares only position and size, both are now equal, and the loop ends quietly. The last element is never looked at.

Only structural changes count. list.set or map.put for an existing key is allowed with ArrayList and HashMap.

Fail-safe is not an official term. The JDK distinguishes two kinds. Snapshot: CopyOnWriteArrayList creates a new array at every change, and the iterator holds the old one. It never sees changes, and its remove is not supported. Weakly consistent: ConcurrentHashMap and ConcurrentLinkedQueue walk through the living structure.

A synchronized list from Collections.synchronizedList does not protect the loop. Each single next is safe, but between two of them another thread can change something. The documentation demands your own synchronized block around the loop.

forEach and streams check, too, but partly only at the end. So part of the work may have been done before the exception comes.

Your own iterators should throw a NoSuchElementException in next when nothing is left, and hasNext must not move on.

## CODE Production example
An iterator that loads page by page. It is better than loading everything at once: the caller writes a simple loop, and only one page is in memory. The next page is fetched only when it is needed.
```java
/** Loads page after page; a page with fewer than size entries is the last one. */
final class PagedIterator<T> implements Iterator<T> {
    interface PageSource<T> {
        List<T> load(int page, int size);
    }

    private final PageSource<T> source;
    private final int size;
    private List<T> current = List.of();
    private int position;
    private int nextPage;
    private boolean lastPage;

    PagedIterator(PageSource<T> source, int size) {
        if (size < 1) {
            throw new IllegalArgumentException("size must be at least 1");
        }
        this.source = Objects.requireNonNull(source);
        this.size = size;
    }

    @Override
    public boolean hasNext() {
        while (position == current.size() && !lastPage) {
            current = List.copyOf(source.load(nextPage++, size));
            position = 0;
            lastPage = current.size() < size;
        }
        return position < current.size();
    }

    @Override
    public T next() {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }
        return current.get(position++);
    }
}
```

## TABLE This or that
| Aspect | Fail-fast | Snapshot | Weakly consistent |
| Example | ArrayList, HashMap | CopyOnWriteArrayList | ConcurrentHashMap |
| Change during the walk | Exception, usually | Not visible | Perhaps visible |
| Costs | A counter | A copy per change | None |
| Several threads | No | Yes | Yes |
| Choose when | One thread | Listeners, configuration | Shared maps |

## TEXT Level 4: Architect
The same question arises for large data. If someone leafs through a result while others are writing: do they see a fixed picture or the living state? A long transaction with a snapshot gives a fixed picture but burdens the database; leafing by key is alive and may skip or repeat things. Decide this for each export and write it down.

If a loop often has to change its own collection, the design is usually wrong. "Calculate a new list and replace the old one" is easier to understand and safe for readers in other threads.

Event listeners are a typical trap: a listener unregisters itself while the list of listeners is being walked through. This is why this list is usually a CopyOnWriteArrayList.

## TEXT A design decision
A configuration with 200 rules is read by each request and changed perhaps once a day. Option one: a normal list with a lock. Option two: CopyOnWriteArrayList. Option three: a volatile reference to an unchangeable list that is replaced as a whole.

The team chooses option three. All rules change over at one moment, no request ever sees half of them, and reading costs nothing. With option two, each rule would change singly, and a request could see a mixture. That would be right for listeners, which are independent of each other.

## LIST Common mistakes
- list.remove in a for-each loop. Exception or a skipped element. removeIf.
- Calling next twice in one round. Every second one is missing. Once, into a variable.
- synchronizedList without a lock around the loop. Exception under load. Own block.
- CopyOnWriteArrayList with many changes. Each copies everything. Another structure.
- Catching the exception. The result is incomplete. Correct the cause.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you delete safely while iterating? | removeIf, iterator.remove |
| Working | Fail-fast or fail-safe? | modCount, snapshot, weakly consistent |
| Advanced | Is the exception guaranteed? | No, best effort, second-to-last element |
| Architect | How do you replace a shared list safely? | Unchangeable, volatile reference |

## LIST Remember
- for-each is an iterator.
- Delete with removeIf.
- The exception mostly comes from your own thread.
- It is not guaranteed.
- Snapshot sees nothing new, weakly consistent perhaps.
- Replace instead of change.

# Questions

## THEORY MEDIUM
A single thread runs through a list and gets a `ConcurrentModificationException`. How can this be, although no second thread exists?
ANSWER: The name misleads: "concurrent" here means "during the iteration". The iterator remembers a counter of the structural changes when it is created. If the loop itself calls `list.remove(x)` or `list.add(x)`, the counter rises, and at the next `next()` the iterator notices the difference. The remedy: `removeIf`, `iterator.remove()`, or collecting the changes and carrying them out after the loop.
WHY: `iterator.remove()` is allowed, because it adjusts the remembered counter at the same time. With two iterators over the same list, the other one becomes invalid nevertheless.

## THEORY HARD
Compare the iterators of `CopyOnWriteArrayList` and `ConcurrentHashMap`. Both throw no exception, but they behave differently. When is which one suitable?
ANSWER: `CopyOnWriteArrayList` creates a new array at each change. An iterator keeps the array from its beginning, so it sees a fixed picture and never a change; its `remove` is not supported. This is ideal for lists that are read very often and changed rarely, such as listeners. `ConcurrentHashMap` walks through the living table: changes made meanwhile may be visible or not, each key appears at most once, and `remove` works. This is suitable for large structures that change often, where an approximate picture is enough.
WHY: The price of the fixed picture is a complete copy per change. With 100,000 elements and many changes, this is unusable.

## MULTIPLE_CHOICE HARD
`List<String> l = new ArrayList<>(List.of("a","b","c")); for (String s : l) { if (s.equals("b")) l.remove(s); }` What happens?
OPTIONS:
( ) A `ConcurrentModificationException`, because every deletion in the loop is noticed
(*) No exception, but the element `c` is never visited
( ) No exception, and all three elements are visited
( ) An `IndexOutOfBoundsException`, because the list has become shorter
ANSWER: After `b`, the position is 2, and the list now also has the size 2. `hasNext` compares only these two and says "finished". So `next`, which would check the counter, is not called any more.
WHY: This shows why one must not rely on the exception. If `a` or `c` were deleted, it would be thrown. A test with exactly three elements could be green by chance.

## MULTIPLE_CHOICE MEDIUM
Which change is allowed during a for-each loop over a `HashMap`?
OPTIONS:
( ) `map.put(newKey, value)` for a key that does not exist yet
( ) `map.remove(key)` for the key that is currently being visited
( ) `map.clear()` if the loop ends afterwards with `continue`
(*) `entry.setValue(value)` for the current entry
ANSWER: Replacing the value of an existing entry does not change the structure. Adding, removing and clearing do.
WHY: Removing followed immediately by `break` works, because the iterator is not used any more. With `continue`, the next step follows, and it checks the counter or ends by chance.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> snapshot = new CopyOnWriteArrayList<>(List.of(1, 2, 3));
        int visited = 0;
        for (Integer i : snapshot) {
            snapshot.add(i * 10);
            visited++;
        }
        System.out.println(visited + " " + snapshot);

        List<Integer> plain = new ArrayList<>(List.of(1, 2, 3, 4));
        ListIterator<Integer> it = plain.listIterator();
        while (it.hasNext()) {
            int n = it.next();
            if (n % 2 == 0) it.remove(); else it.set(n * 100);
        }
        System.out.println(plain);
    }
}
```
ANSWER: It prints `3 [1, 2, 3, 10, 20, 30]` and `[100, 300]`. The iterator of the `CopyOnWriteArrayList` walks through the old array, so there are three rounds and no endless loop. A `ListIterator` may delete and replace the element last returned.
WHY: With an `ArrayList`, the first loop would end with an exception in the second round. After `remove`, one must not call `set` for the same element: there is no current one any more.

## CODING MEDIUM
Write a class `Range` that can be used in a for-each loop and gives the numbers from `from` (inclusive) to `to` (exclusive). Several loops at the same time must not disturb each other.
ANSWER: `Range` implements `Iterable`, and each call of `iterator()` creates a new iterator with its own position. So nested loops are possible. The range itself is unchangeable.
WHY: The frequent mistake is that the class implements `Iterator` itself and returns `this`; then a second loop would begin where the first has ended. As a `long`, the position cannot overflow even if `to` is the largest `int`.
EXAMPLE:
```java
record Range(int from, int to) implements Iterable<Integer> {
    @Override
    public Iterator<Integer> iterator() {
        return new Iterator<>() {
            private long next = from;

            @Override
            public boolean hasNext() {
                return next < to;
            }

            @Override
            public Integer next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                return (int) next++;
            }
        };
    }
}
```

## SCENARIO MEDIUM
Under load, a service sporadically throws a `ConcurrentModificationException` in a loop over a `Collections.synchronizedList`. "But it is synchronised!" says a colleague. Explain it and suggest a solution.
ANSWER: The wrapper locks each single call. A loop consists of many calls of `next`, and between two of them another thread can add something. The documentation therefore demands a `synchronized (list) { for ... }` around the whole loop. This would be correct, but all others wait during the loop, and if a network call takes place in it, for a long time. So I ask what the list is good for. If it is read often and rarely changed: `CopyOnWriteArrayList`. If it is a queue between threads: `BlockingQueue`. If a collected state is to be processed regularly: swap the list for an empty one under a short lock and then process the old one alone. I test it with several threads that add while another iterates.
WHY: The exception was still good luck. Without it, elements could have been skipped, and nobody would have noticed.

# Subtopic: Collections framework › equals() and hashCode() contract

# Lesson

## TEXT Big picture
When are two objects equal? Java does not know this for your classes and assumes: only if they are the same object. For a position with latitude and longitude this is wrong, two with the same values should count as equal. With equals you define equality, with hashCode a number that hash collections use to find objects quickly. Both belong together by a contract. If it is broken, the compiler says nothing, but sets contain duplicates and maps lose entries.

## TEXT Level 1: Basics
Think of a library with the rule: books are kept on the shelf with the last digit of their number. equals answers: is this the same book? hashCode answers: which shelf?

If two equal books stood on different shelves, you would look on the wrong one and say: we do not have it. So the rule is: equal books, same shelf. The reverse need not apply: different books may stand on one shelf. Our example: positions and bikes.

## TABLE Key terms
| Term | Meaning | Small example |
| Reflexive | Equal to itself | a.equals(a) |
| Symmetric | Applies in both directions | a to b, b to a |
| Transitive | Passes on | a = b, b = c, so a = c |
| Consistent | Same answer without a change | No chance, no time |
| null | Never equal, never an exception | a.equals(null) is false |
| hashCode rule | Equal objects, equal number | Not the other way round |

## CODE First example
A class without both methods, and a record that brings them. The set shows the difference.
```java
class PlainPosition {
    final int x, y;
    PlainPosition(int x, int y) { this.x = x; this.y = y; }
}

record Position(int x, int y) {}

Set<Object> plain = new HashSet<>();
plain.add(new PlainPosition(1, 2));
plain.add(new PlainPosition(1, 2));
System.out.println(plain.size());                               // 2

Set<Position> positions = new HashSet<>();
positions.add(new Position(1, 2));
System.out.println(positions.contains(new Position(1, 2)));     // true
```

## STEPS Level 2: Working knowledge
How to do it right:
1. Decide whether the class is a value. If yes, use a record, and you are finished.
2. If it must be a class, have the development environment create both methods, never only one.
3. The parameter of equals is Object. Always write @Override.
4. First compare with this, then check the type, then the fields.
5. Primitive fields with ==, float and double with Double.compare, objects with Objects.equals, arrays with Arrays.equals.
6. hashCode with Objects.hash from the same fields, or fewer, but never more.
7. Use only fields that do not change.
8. Do not override it for services, threads or connections. Identity is right there.

## DIAGRAM The way of a search in a HashSet
contains(x) -> x.hashCode() : which bucket
x.hashCode() -> Right bucket : equal objects, equal number
x.hashCode() -> Wrong bucket : contract broken
Right bucket -> x.equals(entry) : compare
x.equals(entry) -> Found : true
Wrong bucket -> Not found : although it is there

## TEXT Level 3: Advanced
Checking the type: instanceof or getClass? With getClass, a subclass is never equal to the parent. This is strictly correct, but objects created by a framework as a subclass, such as Hibernate proxies, are then unequal. With instanceof, subclasses may be equal as long as they do not add fields to the comparison. For a final class, both are the same.

If a subclass adds a field, there is no clean solution: either symmetry, or transitivity, or the possibility of using the subclass like the parent is lost. Use composition.

Entities from the database are a special case. All fields? They change. The generated id? It is still missing before saving. A common way: equal if the id exists and is the same, and a constant hashCode per class. This makes hash collections slower with many entities, but it remains correct. A natural, unchangeable key, such as the bike code, is better if there is one.

Records compare float and double with the wrapper's compare method: NaN is equal to NaN, 0.0 and -0.0 are different. Arrays as components are compared only by identity.

Objects.hash creates an array and boxes each time it is called. In very hot code, write 31 * a + b yourself.

hashCode need not be the same in the next run of the program. For Object it is a random number that is stored in the header of the object.

equals with a BigDecimal field: 1.0 and 1.00 are different. Normalise when creating.

A test for the contract can be left to the library EqualsVerifier. It tries out all the rules, including forgotten fields.

## CODE Production example
An entity whose identity is its code. The code is normalised once and never changes, so the object can lie in a set while everything else about it changes. This is better than comparing all fields, where a new battery value would make a "different" bike.
```java
class Bike {
    private final String code;               // the identity, never changes
    private int batteryPercent;              // a state, does not belong to it

    Bike(String code, int batteryPercent) {
        this.code = code.strip().toUpperCase(Locale.ROOT);
        this.batteryPercent = batteryPercent;
    }

    void setBatteryPercent(int percent) {
        this.batteryPercent = percent;
    }

    int batteryPercent() {
        return batteryPercent;
    }

    @Override
    public final boolean equals(Object other) {          // final: subclasses cannot break it
        return this == other || other instanceof Bike bike && code.equals(bike.code);
    }

    @Override
    public final int hashCode() {
        return code.hashCode();
    }
}
```

## TABLE This or that
| Kind of class | Equality by | Example |
| Value | All fields, record | Position, Money |
| Entity | Unchangeable key or id | Bike, Customer |
| Service, connection | Identity, nothing to override | RentalService |
| Enum | Identity, given | Tariff type |
| Choose when | Ask: would two with the same values be exchangeable? | Yes: value |

## TEXT Level 4: Architect
The question "what is the same?" is one of the most expensive in a company. Is a customer with a new email address the same? Are two accounts of one person one customer? The answer belongs in the model of the business, not in the head of the person who has equals generated.

Between systems, the comparison needs a common key. If each system has its own numbers, keep a table of assignments. Comparing by name and address will find wrong matches.

For large amounts, compare fingerprints instead of fields: a SHA-256 value per row, and only different ones are looked at closely. hashCode is not suited for this: with 32 bits, a collision is already more probable than not with about 77,000 different objects.

## TEXT A design decision
In a JPA project, entities disappear from a HashSet after saving. Option one: hashCode from the generated id. Option two: a constant hashCode per class and equals by the id. Option three: create the id in the program as a UUID.

The team chooses option three for new entities. The id is there from the beginning and never changes, so both methods are simple. For the existing tables with a sequence, it uses option two. Option one was the cause: before saving the id was null, afterwards 17, and the object lay in the wrong bucket.

## LIST Common mistakes
- equals without hashCode. The set contains duplicates. Always both.
- equals(Bike other) instead of Object. It is never called. @Override.
- A changeable field in hashCode. The object can no longer be found. Only fixed fields.
- Comparing arrays with equals. Always false. Arrays.equals.
- Generated id without a rule for null. All new ones are equal. Compare only if the id exists.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the difference between equals and ==? | Content, identity |
| Working | Which rules does the contract have? | Five of equals, one of hashCode |
| Advanced | instanceof or getClass? | Proxies, subclasses, symmetry |
| Architect | How do you compare entities? | Fixed key or id, not all fields |

## LIST Remember
- Equal objects, equal hash value.
- Equal hash value does not mean equal.
- Both methods or none.
- Only fields that do not change.
- A record solves most cases.
- Entities by their key.

# Questions

## THEORY HARD
Should `equals` check the type with `instanceof` or with `getClass()`? Name advantages and disadvantages.
ANSWER: `getClass() == other.getClass()` demands exactly the same class. This always remains symmetric, but objects of a subclass are never equal, even if they add nothing; Hibernate proxies are such subclasses, and there the comparison fails. `instanceof` allows subclasses. This is practical, but dangerous if a subclass overrides `equals` with additional fields: then `parent.equals(child)` can be true and the reverse false. My rule: values as a record or a `final` class, where the question does not arise; for entities, `instanceof` and make `equals` `final`.
WHY: There is no way to extend a class by a field that counts for equality and at the same time keep all the rules. Composition avoids the problem.

## THEORY MEDIUM
How do you write `equals` and `hashCode` for a JPA entity with a generated id, and why not over all fields?
ANSWER: All fields are unsuitable, because they change, and two loaded copies of the same row with different states should still count as the same bike. In addition, loaded relations could trigger queries. If there is a natural, unchangeable key, I use it. Otherwise: equal if both ids are not `null` and are the same. `hashCode` must then not depend on the id, because this changes from `null` to a value when saving; a constant such as `getClass().hashCode()` is correct. Alternatively, the program assigns a UUID when creating; then both are simple.
WHY: The constant hash value puts all entities into one bucket. For the usual few hundred in a set, this is not noticeable; for a hundred thousand it would be.

## MULTIPLE_CHOICE MEDIUM
Which statement follows from the contract?
OPTIONS:
(*) If `a.hashCode() != b.hashCode()`, then `a.equals(b)` must be false
( ) If `a.hashCode() == b.hashCode()`, then `a.equals(b)` must be true
( ) If `a.equals(b)` is false, the two hash values must be different
( ) `hashCode` must return the same value in each run of the program
ANSWER: Equal objects must have equal hash values. The reverse conclusion: if the values differ, the objects cannot be equal. Hash collections use exactly this to save calls of `equals`.
WHY: Different objects may have the same value; with only 32 bits this is unavoidable. `"Aa"` and `"BB"` are the best-known example.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;

public class Main {
    record Tag(String name, int[] data) {}

    static class Id {
        final int n;
        Id(int n) { this.n = n; }
        @Override public boolean equals(Object o) { return o instanceof Id other && n == other.n; }
    }

    public static void main(String[] args) {
        System.out.println("Aa".hashCode() == "BB".hashCode());
        int[] data = {1};
        System.out.println(new Tag("t", data).equals(new Tag("t", data))
                + " " + new Tag("t", new int[]{1}).equals(new Tag("t", new int[]{1})));
        List<Id> list = List.of(new Id(1));
        System.out.println(list.contains(new Id(1)) + " " + Objects.equals(null, null));
    }
}
```
ANSWER: It prints `true`, `true false` and `true true`. "Aa" and "BB" collide. A record compares arrays by identity: the same array is equal, two with the same content are not. `List.contains` uses only `equals`, so the missing `hashCode` in `Id` does not matter here.
WHY: With `new HashSet<>(list).contains(new Id(1))`, the result would most probably be `false`, since `hashCode` is missing. This is why the mistake often shows only when someone turns a list into a set.

## CODING MEDIUM
Write a class `EmailAddress` whose objects count as equal if they differ only in upper and lower case or in surrounding spaces. It should be usable as a key of a map.
ANSWER: Do not make `equals` clever, but normalise when creating. Then a record with its automatic methods is enough, and everywhere the same form is stored.
WHY: If one only used `equalsIgnoreCase` in `equals`, `hashCode` would have to fit, and this is easily forgotten. Strictly speaking, the part before the @ may distinguish upper and lower case, but practically no provider does. The check here is deliberately rough; whether an address exists is only shown by an email with a link.
EXAMPLE:
```java
record EmailAddress(String value) {
    EmailAddress {
        value = value.strip().toLowerCase(Locale.ROOT);
        int at = value.indexOf('@');
        if (at < 1 || at != value.lastIndexOf('@') || at == value.length() - 1) {
            throw new IllegalArgumentException("not an email address");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
```

## SCENARIO MEDIUM
After a new field `lastSeen` was added to the class `Device`, a cache with `Device` as the key grows without limit, and nearly no request finds an entry any more. What has happened?
ANSWER: `equals` and `hashCode` are probably created over all fields, by Lombok's `@Data`, a record or the development environment. So `lastSeen` now belongs to the key. Each request brings a new time, thus a new key: nothing is found, and each time an entry is added. The solution: the key should contain only what the result depends on, for example the device number; as a record of its own, `DeviceKey(id)`, or simply the number. With Lombok, `@EqualsAndHashCode(onlyExplicitlyIncluded = true)` would be possible. In addition, the cache needs an upper limit and a lifetime, then such an error would only have cost speed and not the memory. Finally an alarm: hit rate under 50 percent.
WHY: Nobody touched the cache, and still it broke. This is why entities or data classes should not be keys, but small types made for this purpose.

# Subtopic: Collections framework › Collections and Arrays utility classes

# Lesson

## TEXT Big picture
Collections and Arrays are two toolboxes full of static methods: sorting, searching, turning round, filling, comparing, copying, making unchangeable. Whoever knows them writes less code, and above all fewer mistakes, because these methods have been tested for decades. A home-made binary search is a famous example: even the version in the JDK contained an overflow error for nine years. Since Java 8, streams have taken over part of the tasks, but for many things these two classes are still the shortest way.

## TEXT Level 1: Basics
Think of a kitchen drawer. You can open a tin with a knife, but there is a tin opener. It pays to know once what is in the drawer.

Collections works with lists, sets and maps, Arrays with arrays. The names differ by only one letter from the interface Collection, which is something entirely different. Our example: stations of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Collections | Tools for collections | Collections.max(list) |
| Arrays | Tools for arrays | Arrays.sort(a) |
| View | No copy, shows the original | Arrays.asList |
| Unmodifiable view | Reading only, but living | unmodifiableList |
| Unchangeable copy | Independent and fixed | List.copyOf |
| Binary search | Halving; needs a sorted order | Arrays.binarySearch |

## CODE First example
Five tools in a few lines. Pay attention to which methods change the list itself and which return something.
```java
List<Integer> minutes = new ArrayList<>(List.of(30, 5, 45, 5));
Collections.sort(minutes);                                  // changes the list
System.out.println(minutes + " " + Collections.frequency(minutes, 5));   // [5, 5, 30, 45] 2
Collections.swap(minutes, 0, 3);
System.out.println(minutes + " " + Collections.max(minutes));            // [45, 5, 30, 5] 45

int[] prices = {300, 100, 200};
int[] sorted = Arrays.copyOf(prices, prices.length);
Arrays.sort(sorted);
System.out.println(Arrays.toString(sorted) + " " + prices[0]);           // [100, 200, 300] 300
System.out.println(Arrays.stream(prices).sum());                         // 600
```

## STEPS Level 2: Working knowledge
The most useful ones, by task:
1. Print an array: Arrays.toString, for nested ones deepToString.
2. Compare: Arrays.equals, deepEquals. Where is the first difference? Arrays.mismatch.
3. Copy: Arrays.copyOf, copyOfRange.
4. Fill: Arrays.fill, or Arrays.setAll with a function.
5. Order: Collections.reverse, shuffle, swap, rotate.
6. Count and find: frequency, max, min, disjoint (nothing in common).
7. Make empty or fixed: List.of(), List.copyOf, Collections.unmodifiableList.
8. Add several: Collections.addAll(list, a, b, c).
9. Between the two: list.toArray(new String[0]) and Arrays.asList.
10. Search in a sorted order: binarySearch.

## DIAGRAM View or copy
Array -> Arrays.asList : view, set works
List -> Collections.unmodifiableList : view, reading only
List -> List.copyOf : independent copy
Arrays.asList -> List : new ArrayList(...)
Collections.unmodifiableList -> Change visible : if the original changes
List.copyOf -> Change not visible : fixed

## TEXT Level 3: Advanced
binarySearch demands that everything is sorted, and by the same order. If not, the result is arbitrary, without an exception. If the value is missing, the method returns a negative number: minus the place for inserting, minus 1. So -(result) - 1 gives this place. With several equal values, any one of them is found.

Arrays.asList with a primitive array is a trap: Arrays.asList(new int[]{1,2}) is a list with one element, the array. Use Arrays.stream(a).boxed().toList().

Collections.nCopies(3, new ArrayList()) contains the same object three times. A change in one is visible in all.

Arrays.setAll and parallelPrefix are little known and useful: prefix sums, for example, are done in one line.

Arrays.sort for objects is stable, for primitive values not. parallelSort divides the work between several processors and is worthwhile only from many thousands of elements on.

Collections.emptyList() and List.of() are both fixed. The difference: emptyList().contains(null) returns false, List.of().contains(null) throws an exception.

The checked wrappers, such as checkedList, help when searching: they throw an exception at the moment when an element of the wrong type is put in, and not only much later when reading.

list.toArray(new String[0]) is not slower than an array of the right size; current JVMs handle this especially well.

shuffle takes a Random as a parameter. With a fixed seed, tests can be repeated. For security, such as lottery draws, use SecureRandom.

## CODE Production example
Finding the level of a price with a binary search in a sorted array. It is better than a loop when millions of lookups are made, and the check in the constructor ensures that the search really gets a sorted order.
```java
final class Levels {
    private final int[] fromMinute;
    private final long[] cents;

    Levels(int[] fromMinute, long[] cents) {
        if (fromMinute.length == 0 || fromMinute.length != cents.length || fromMinute[0] != 0) {
            throw new IllegalArgumentException("levels must begin at 0 and belong together");
        }
        for (int i = 1; i < fromMinute.length; i++) {
            if (fromMinute[i] <= fromMinute[i - 1]) {
                throw new IllegalArgumentException("not ascending: " + Arrays.toString(fromMinute));
            }
        }
        this.fromMinute = fromMinute.clone();           // nobody can change it any more
        this.cents = cents.clone();
    }

    long centsFor(int minutes) {
        if (minutes < 0) {
            throw new IllegalArgumentException("minutes must not be negative: " + minutes);
        }
        int found = Arrays.binarySearch(fromMinute, minutes);
        int level = found >= 0 ? found : -found - 2;    // the one before the place for inserting
        return cents[level];
    }
}
```

## TABLE This or that
| Task | Utility class | Stream |
| Sort in place | list.sort, Arrays.sort | Creates a new list |
| Maximum | Collections.max, exception if empty | max, returns Optional |
| Count one value | Collections.frequency | filter and count |
| Several steps | Cumbersome | Readable |
| Choose when | One step, changing in place | Chains, new results |

## TEXT Level 4: Architect
Look first, then write. For nearly every small task with collections, there is a tested method in the JDK, in Guava or in Apache Commons. An own class ListUtils tends to grow in each project, and half of it already exists in the JDK. Every line in it wants to be tested and understood.

But do not take a large library for one method. It brings updates, security reports and conflicts between versions. Check what the current JDK can do; much for which Guava was once necessary is now included.

Unchangeable copies at the borders of modules prevent a whole class of errors. The costs of copying are negligible for lists of usual size, and List.copyOf does not copy a second time.

## TEXT A design decision
A module returns its list of stations to others. Option one: the list itself. Option two: Collections.unmodifiableList. Option three: List.copyOf.

The team chooses option three, because the list is changed by a job in the background, and receivers would otherwise see changes in the middle of a loop or get an exception. With 300 stations, the copy costs less than a microsecond. Option two would be right if the receivers should always see the current state and everything ran in one thread.

## LIST Common mistakes
- Printing an array with println. Only type and number appear. Arrays.toString.
- binarySearch in an unsorted list. Wrong results without a message. Sort first.
- Regarding unmodifiableList as a copy. It changes along. List.copyOf.
- Arrays.asList with int[]. A list with one element. stream().boxed().
- Collections.max with an empty list. Exception. Check, or use a stream with Optional.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you print an array? | Arrays.toString, deepToString |
| Working | unmodifiableList or copyOf? | View, copy |
| Advanced | What does binarySearch return if nothing is found? | Negative, place for inserting |
| Architect | Own helper class or library? | First the JDK, cost of a dependency |

## LIST Remember
- Look into the drawer first.
- Collections is not Collection.
- Views live, copies are fixed.
- binarySearch only when sorted.
- List.copyOf at the borders.

# Questions

## THEORY MEDIUM
What is the difference between `Collections.unmodifiableList(list)`, `List.copyOf(list)` and `new ArrayList<>(list)`?
ANSWER: `unmodifiableList` is a view: nobody can change anything through it, but changes to the original remain visible. It costs nothing. `List.copyOf` is an independent, unchangeable copy; it refuses `null` elements, and if the list is already unchangeable, it is generally not copied again. `new ArrayList<>` is an independent copy that can be changed. To give something out, I take `copyOf`; to continue working on it myself, `ArrayList`.
WHY: All three are shallow. The elements are the same objects, and if they can be changed, every copy sees this.

## MULTIPLE_CHOICE HARD
`int[] a = {10, 20, 30, 40};` What does `Arrays.binarySearch(a, 25)` return?
OPTIONS:
( ) -1, because the value does not occur
( ) 1, the position of the next smaller value
( ) -2, the negative place for inserting
(*) -3, because the place for inserting is 2
ANSWER: The result is minus the place for inserting minus 1, so -2 - 1 = -3. 25 would have to be inserted at position 2.
WHY: The additional minus 1 is necessary because the place 0 would otherwise not be distinguishable from "found at position 0". Whoever checks for `== -1` has a bug that only shows with some values; `< 0` is right.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> list = new ArrayList<>(List.of(1, 2, 3, 4, 5));
        Collections.rotate(list, 2);
        System.out.println(list);
        Collections.reverse(list.subList(0, 3));
        System.out.println(list);
        List<List<String>> lists = Collections.nCopies(2, new ArrayList<>());
        lists.get(0).add("x");
        System.out.println(lists);
        int[] a = new int[5];
        Arrays.setAll(a, i -> i * i);
        System.out.println(Arrays.toString(Arrays.copyOfRange(a, 3, 7)) + " "
                + Arrays.mismatch(new int[]{1, 2, 3}, new int[]{1, 2, 4}));
    }
}
```
ANSWER: It prints `[4, 5, 1, 2, 3]`, `[1, 5, 4, 2, 3]`, `[[x], [x]]` and `[9, 16, 0, 0] 2`. `rotate` moves everything two places to the right. `subList` is a view, so `reverse` acts on the first three places. `nCopies` contains the same object twice. `copyOfRange` fills up with 0 beyond the end.
WHY: Combining `subList` with the methods of `Collections` is an elegant way to change only a part of a list.

## CODING MEDIUM
Write a method that moves all zeros in an `int[]` to the end without changing the order of the others and without a second array.
ANSWER: One position writes, another reads. Every value other than zero is written to the next writing position. Afterwards, `Arrays.fill` fills the rest with zeros. O(n) time, O(1) additional memory.
WHY: The obvious way, moving everything up for each zero found, is O(n squared). The pattern with a reading and a writing position solves many similar tasks, such as removing duplicates from a sorted array.
EXAMPLE:
```java
static void zerosToEnd(int[] values) {
    int write = 0;
    for (int value : values) {
        if (value != 0) {
            values[write++] = value;
        }
    }
    Arrays.fill(values, write, values.length, 0);
}
```

## SCENARIO MEDIUM
In a review, you see a new class `CollectionHelper` with 25 static methods: `isEmpty`, `reverse`, `join`, `firstOrNull`, `toMap`, `chunk` and so on. What do you say to the author?
ANSWER: I acknowledge that repeated code has been collected, and then go through the list. Most of it already exists: `Collections.reverse`, `String.join`, `Collectors.toMap`, `stream().findFirst()`. I suggest deleting these, because everybody knows the JDK methods and they are tested. `isEmpty(list)` with a check for `null` points to a deeper problem: why are there lists that are `null`? It is better to return empty lists at the source. If two or three are left that are really missing, such as `chunk`, they may stay, in a class with a clear name, with tests for empty input and border cases. If the project already uses Guava, `Lists.partition` does it. Finally I ask in which places the need arose; perhaps a better model removes it entirely.
WHY: Such classes grow because everyone adds and nobody deletes. Pointing out the alternatives in the first review is kind; after two years, 300 places depend on it.
