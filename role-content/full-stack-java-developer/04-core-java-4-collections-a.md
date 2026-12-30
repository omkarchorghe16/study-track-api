# Topic: Core Java

# Subtopic: Collections framework

# Lesson

## TEXT Big picture
Programs nearly always work with many things at once: all stations, all open rentals, the prices of a month. The collections framework offers ready-made containers for this, with common interfaces and tested algorithms. Before Java 1.2, there were only arrays, Vector and Hashtable, and every library invented its own lists that did not fit with others. Today a method takes a List, no matter who built it. Choosing the right container is one of the most frequent decisions, and one of the most effective for speed.

## TEXT Level 1: Basics
Think of ways to keep things at home. A shelf with numbered places: List. A box with stamps where each may occur only once: Set. A card index where you find the phone number under the name: Map. A queue at the bakery: Queue.

You do not ask first which box is the best, but what you want to do: find by number, find by name, avoid duplicates, work through in order. Our example: the data of a bike rental.

## TABLE Key terms
| Term | Meaning | In the bike rental |
| Collection | Parent of List, Set and Queue | Any group |
| List | Order, duplicates allowed | Stops of a tour |
| Set | No duplicates | Bikes in use |
| Map | Key leads to value | Code to bike |
| Queue | Work through in order | Repairs |
| Big O | How the effort grows with the amount | O(1), O(n) |
| Generics | Which type is inside | List of String |

## STEPS Level 2: Working knowledge
Choosing a collection:
1. Do you look something up by a key? Map, usually HashMap.
2. Must each element occur only once? Set, usually HashSet.
3. Does the order of arrival matter? ArrayList, or LinkedHashMap and LinkedHashSet.
4. Must it always be sorted? TreeMap or TreeSet.
5. Do you take from the front or by priority? ArrayDeque or PriorityQueue.
6. Do several threads access it? ConcurrentHashMap, BlockingQueue.
7. Does it never change? List.of, Set.of, Map.of.
8. Declare variables with the interface: List rentals = new ArrayList.
9. If in doubt, take ArrayList and HashMap. They are right in most cases.

## DIAGRAM The family
Iterable -> Collection : is parent of
Collection -> List : ordered
Collection -> Set : no duplicates
Collection -> Queue : work through
List -> ArrayList : default
Set -> HashSet : default
Queue -> ArrayDeque : default

## TEXT Level 3: Advanced
Map does not belong to Collection, because it consists of pairs. With keySet, values and entrySet you get views of it: deleting from a view deletes from the map.

Hash collections rely on equals and hashCode, sorted ones on compareTo or a Comparator. If these are written wrongly, elements disappear or appear twice, without any message.

The order of a HashMap is not promised. It often looks stable in a test and changes with the size or the Java version. Set.of and Map.of even change their order deliberately from one start to the next.

Memory: a list of a million Integer takes about 20 megabytes, an int array 4. A HashMap with a million entries takes 50 to 80 megabytes, depending on key and value.

Since Java 21, the interfaces SequencedCollection and SequencedMap give all ordered collections the same methods: getFirst, getLast, reversed.

Nearly all are unsafe for several threads that change them. The mistake does not show in the test but as lost entries under load.

## CODE Production example
From slow to fast by the right container. The method finds rentals whose bike is in repair. With a list as the parameter, each contains would search everything: 10,000 rentals times 2,000 bikes are 20 million comparisons. With a set, 10,000 are enough.
```java
record Rental(long id, String bikeCode) {}

static List<Rental> onBrokenBikes(List<Rental> rentals, Collection<String> inRepair) {
    Set<String> broken = Set.copyOf(inRepair);       // built once, then O(1) per question
    return rentals.stream()
            .filter(rental -> broken.contains(rental.bikeCode()))
            .toList();
}

static Map<String, List<Rental>> byBike(List<Rental> rentals) {
    return rentals.stream().collect(Collectors.groupingBy(Rental::bikeCode));
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| ArrayList or LinkedList? | List: ArrayList, LinkedList, Vector |
| How do I remove duplicates? | Set: HashSet, LinkedHashSet, TreeSet |
| Which map keeps the order? | Map: HashMap, LinkedHashMap, TreeMap |
| Why is get so fast? | HashMap internals |
| Map with many threads? | ConcurrentHashMap |
| How do I work through tasks? | Queue, Deque and PriorityQueue |
| How do I sort by two fields? | Comparable and Comparator |
| Why ConcurrentModificationException? | Iterator and fail-fast vs fail-safe |
| Why does the set not find my object? | equals() and hashCode() contract |
| Is there a ready-made method? | Collections and Arrays utility classes |

## TEXT Level 4: Architect
A collection in memory is quick but limited: it belongs to one process, disappears at a restart and grows with the data. Ask for each field that is a collection: how large can it get? A map without an upper limit is a failure with an appointment. Large amounts belong in the database, frequent ones in a cache with a limit.

In interfaces between modules, give out unchangeable collections, and accept the most general type you need, such as Collection or Iterable. Never return null, but an empty collection.

Special libraries with collections for primitive values are worthwhile only when a measurement shows a problem.

## TEXT A design decision
An application holds 200,000 bikes in memory and searches by code, by station and by state. Option one: a list with filters. Option two: several maps. Option three: ask the database each time.

The team chooses option three with matching indexes. A query takes 2 milliseconds, and all servers see the same state. Several maps would be faster, but would have to be kept in step with each other and among servers. For an unchangeable list of 300 stations, however, a map in memory is ideal.

## LIST Common mistakes
- contains on a list in a loop. Slow with large amounts. A Set.
- Relying on the order of a HashMap. It changes. LinkedHashMap or sort.
- Returning null instead of an empty list. The caller falls over it. List.of().
- Changing a HashMap from several threads. Entries are lost. ConcurrentHashMap.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | List, Set, Map: what is the difference? | Order, duplicates, key |
| Working | Which collection do you choose for ...? | By operation, with effort |
| Advanced | What do hash and tree collections rely on? | equals and hashCode, comparison |
| Architect | What must not lie in memory? | Unlimited, common to several servers |

## LIST Remember
- First the operation, then the container.
- ArrayList and HashMap are the default.
- Interface on the left, class on the right.
- A Set for contains.
- Each collection needs an upper limit.

# Subtopic: Collections framework › List: ArrayList, LinkedList, Vector

# Lesson

## TEXT Big picture
A List keeps elements in order, allows duplicates, and gives each one a position. It solves the greatest weakness of the array, its fixed length. Java offers three classic implementations. ArrayList uses an array that is replaced by a larger one when needed. LinkedList chains nodes together. Vector is the ancestor of ArrayList from 1996 and locks at each call. In practice, ArrayList is right in nearly all cases, and one should be able to explain why.

## TEXT Level 1: Basics
ArrayList is like a row of chairs in a hall. The seventh chair is found at once. If someone wants to sit in the middle, all behind must move up. If the hall is full, everybody moves to a larger one.

LinkedList is like a treasure hunt: each note says where the next one lies. Inserting a note is easy once you are standing there, but to reach the seventh you must follow six notes. Our example: the stops of a tour.

## TABLE Key terms
| Term | Meaning | Small example |
| Size | Number of elements | size() |
| Capacity | Places in the internal array | 10 at the first adding |
| Random access | Element by position | get(5) |
| Node | Element with two arrows | In LinkedList |
| Amortised | On average over many calls | add is O(1) |
| Locality | Neighbours in memory | Fast for the processor |

## CODE First example
The usual operations. Watch out for remove: with a number, the position is meant.
```java
List<String> stops = new ArrayList<>(List.of("Mitte", "Nord"));
stops.add("West");                    // at the end
stops.add(1, "Park");                 // in between, the rest moves up
stops.set(0, "Center");
System.out.println(stops);            // [Center, Park, Nord, West]

stops.remove(0);
stops.removeIf(stop -> stop.startsWith("W"));
System.out.println(stops + " " + stops.contains("Nord") + " " + stops.indexOf("South"));
// [Park, Nord] true -1
```

## STEPS Level 2: Working knowledge
What each operation costs:
1. get and set by position: ArrayList O(1), LinkedList O(n).
2. add at the end: both O(1), ArrayList on average.
3. Inserting or deleting at the front: ArrayList O(n), LinkedList O(1).
4. Inserting in the middle: both O(n). ArrayList moves elements, LinkedList first has to walk there.
5. contains and indexOf: both O(n).
6. If the size is known: new ArrayList(size) saves growing.
7. To delete many elements, use removeIf. It takes one pass instead of moving up each time.
8. For fixed contents: List.of. It is unchangeable and does not allow null.

## DIAGRAM How an ArrayList grows
add(element) -> Place free? : checks
Place free? -> Write into the array : yes
Place free? -> New array, 1.5 times : no
New array, 1.5 times -> Copy old elements : quickly
Copy old elements -> Write into the array : then
Write into the array -> size plus 1 : done

## TEXT Level 3: Advanced
When it is full, ArrayList creates an array that is about 1.5 times as large and copies everything. A single add can therefore be slow, but on average over many it is constant. It never shrinks by itself; trimToSize does this.

Why is LinkedList slow even where theory favours it? Each node is an object of its own with 24 bytes, scattered in memory. The processor waits for memory at each step. Moving a thousand places in an array, on the other hand, is a single quick copying operation. Measurements nearly always show ArrayList ahead, and for queues ArrayDeque.

A loop with get(i) over a LinkedList is a trap: each call walks from one end, so altogether O(n squared). For-each uses the iterator and is O(n).

subList is a view and not a copy. Changes go through to the original, and subList(0, 10).clear() elegantly deletes the first ten. But as long as the view lives, the large list stays in memory.

Vector and its subclass Stack lock at each call. This does not make a sequence of calls safe, such as "if not contained, add". For reading often and changing rarely, there is CopyOnWriteArrayList.

Arrays.asList is a view of an array: set works, add does not. List.of allows neither. stream().toList() is unchangeable, too, but may contain null.

## CODE Production example
Splitting a large list into portions, for example for saving in the database. It is better than get and remove(0) in a loop, which moves everything up each time. The copy per portion prevents later changes from affecting it.
```java
static <T> List<List<T>> inPortions(List<? extends T> items, int size) {
    if (size < 1) {
        throw new IllegalArgumentException("size must be at least 1: " + size);
    }
    List<List<T>> portions = new ArrayList<>(Math.ceilDiv(items.size(), size));
    for (int from = 0; from < items.size(); from += size) {
        int to = Math.min(from + size, items.size());
        portions.add(List.copyOf(items.subList(from, to)));
    }
    return portions;
}
```

## TABLE This or that
| Aspect | ArrayList | LinkedList | Vector | CopyOnWriteArrayList |
| get(i) | O(1) | O(n) | O(1) | O(1) |
| add at the end | O(1) on average | O(1) | O(1), with lock | O(n), copies everything |
| Memory per element | About 4 bytes | 24 bytes | About 4 bytes | About 4 bytes |
| Several threads | No | No | Single calls | Yes |
| Choose when | Nearly always | Hardly ever | Never in new code | Reading often, changing rarely |

## TEXT Level 4: Architect
Lists in interfaces need a limit. A method findAll that returns a List works with 100 rows and breaks the service with 5 million. Offer pages or a stream from the beginning.

Say in the type whether order matters. Whoever returns a List promises an order; if the database query has no ORDER BY, this promise is wrong. If order is irrelevant and duplicates are forbidden, return a Set.

Unchangeable lists as the default simplify reviews: one does not have to look for who changes the list. Inside a method, a changeable list is harmless.

## TEXT A design decision
A display shows the last 1,000 positions of a bike, and a new one arrives each second. Option one: ArrayList with add and remove(0). Option two: LinkedList. Option three: ArrayDeque with addLast and removeFirst.

The team chooses option three: both operations are O(1), and the memory lies together. With 1,000 elements, option one would also be quick enough; the actual gain is that the name of the type shows the intention. If positions were needed by index, a ring in an array would be suitable.

## LIST Common mistakes
- LinkedList "because of much inserting". It is slower because of walking and memory. Measure, ArrayList.
- remove(0) in a loop. O(n squared). ArrayDeque or an iterator.
- Deleting in a for-each loop. Exception. removeIf.
- Changing a List.of. UnsupportedOperationException. new ArrayList(list).
- Holding a subList for a long time. The large list stays. Copy.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How does an ArrayList grow? | New array, 1.5 times, copying |
| Working | ArrayList or LinkedList? | Operations, memory, practice |
| Advanced | Why is add O(1) although copying takes place? | Average over many calls |
| Architect | What is dangerous about findAll with a List? | Without a limit, pages or streaming |

## LIST Remember
- ArrayList is the default.
- At the end quick, at the front slow.
- LinkedList loses because of memory.
- removeIf instead of deleting in a loop.
- subList and asList are views.
- List.of is unchangeable.

# Questions

## THEORY MEDIUM
`add` on an `ArrayList` sometimes copies the whole array. Why is it said nevertheless that it takes O(1)?
ANSWER: Because the effort is spread over many calls. The array grows by the factor 1.5, so copying becomes rarer the larger it is. Up to n elements, altogether only about 2 to 3 times n elements are copied, that is, a constant number per `add`. This is called amortised O(1). A single call can still take O(n). If this bothers you, or if the size is known, give the capacity when creating it.
WHY: What matters is growing by a factor. If the array grew by 10 places each time, the sum of all copies would be proportional to n squared.

## THEORY HARD
In theory, `LinkedList` inserts in the middle in O(1). Why is it nearly always slower than `ArrayList` in practice even with many insertions?
ANSWER: O(1) applies only if one is already standing at the place. Usually one must first walk there, and that is O(n). Each step follows an arrow to an object that lies somewhere in memory; the processor often waits about a hundred times longer than for a value in its cache. `ArrayList` also has O(n) for moving up, but this is one copying operation over connected memory and extremely quick. In addition, each node needs 24 bytes and creates work for the garbage collector. Only when inserting with a `ListIterator` during one pass through a very long list can `LinkedList` win.
WHY: Big O describes growth, not constants. Joshua Bloch, who wrote it, publicly asked whether anyone actually uses `LinkedList`.

## MULTIPLE_CHOICE MEDIUM
Which way of deleting all empty texts from an `ArrayList<String> list` is correct and efficient?
OPTIONS:
( ) `for (String s : list) if (s.isEmpty()) list.remove(s);`
(*) `list.removeIf(String::isEmpty);`
( ) `for (int i = 0; i < list.size(); i++) if (list.get(i).isEmpty()) list.remove(i);`
( ) `list.stream().filter(String::isEmpty).forEach(list::remove);`
ANSWER: `removeIf` goes through once and moves the remaining elements together in one pass. The first and the fourth way change the list while it is being read and usually end with an exception. The third skips an element after each deletion.
WHY: The error of the third way only shows with two empty texts in a row, so a simple test does not find it. Running backwards would be correct, but O(n squared).

## MULTIPLE_CHOICE MEDIUM
`List<String> a = Arrays.asList("x", "y");` and `List<String> b = List.of("x", "y");` Which statement is true?
OPTIONS:
( ) Both allow `set`, but no `add`
( ) Both allow `null` as an element
(*) `a.set(0, "z")` works, `b.set(0, "z")` throws an exception
( ) `a.add("z")` works, `b.add("z")` throws an exception
ANSWER: `Arrays.asList` is a view of an array: its places can be overwritten, but the length is fixed. `List.of` is completely unchangeable and refuses `null`.
WHY: If the array is passed in, `Arrays.asList(array)`, changes to the list also change the array and the other way round. For an independent, changeable list: `new ArrayList<>(...)`.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> list = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6));
        List<Integer> part = list.subList(1, 4);
        part.set(0, 20);
        part.remove(Integer.valueOf(3));
        System.out.println(list + " " + part);
        list.add(7);
        try {
            System.out.println(part.size());
        } catch (ConcurrentModificationException e) {
            System.out.println("broken");
        }
    }
}
```
ANSWER: It prints `[1, 20, 4, 5, 6] [20, 4]` and `broken`. `subList` is a view: changes to it go through to the list. If the list itself is changed in its length, the view becomes invalid, and the next access throws an exception.
WHY: Whoever wants to keep the part copies it: `List.copyOf(list.subList(1, 4))`.

## CODING MEDIUM
Write a method that merges two sorted lists into one sorted list, in O(n + m).
ANSWER: Two positions run through the lists. The smaller element is taken over, and its position moves on. When one list is finished, the rest of the other follows.
WHY: This is the heart of merge sort. With `<=`, equal elements of the first list stay in front, so the order is stable. With `get(i)`, the lists should be `ArrayList`s; for a `LinkedList`, one would take iterators.
EXAMPLE:
```java
static List<Integer> merge(List<Integer> left, List<Integer> right) {
    List<Integer> result = new ArrayList<>(left.size() + right.size());
    int i = 0;
    int j = 0;
    while (i < left.size() && j < right.size()) {
        result.add(left.get(i) <= right.get(j) ? left.get(i++) : right.get(j++));
    }
    result.addAll(left.subList(i, left.size()));
    result.addAll(right.subList(j, right.size()));
    return result;
}
```

## SCENARIO MEDIUM
An import reads 300,000 rows and checks for each with `if (!codes.contains(code)) codes.add(code)`, where `codes` is an `ArrayList`. It takes 20 minutes. What do you change?
ANSWER: `contains` searches the list from the front. With up to 300,000 elements, this gives up to 45 billion comparisons. With a `HashSet`, the check is O(1): `if (seen.add(code))` returns `true` at the same time if the value was new. If the order of the first appearance matters, I take a `LinkedHashSet`. Then the import should only take seconds for this part. I confirm it beforehand with a profiler or a few stack traces, because perhaps a database query per row is the larger part. Finally I consider whether a unique index in the database is needed as well, since two imports at the same time would not see each other's sets.
WHY: The sign is the growth: twice as many rows take four times as long. A quicker computer would shift the limit only slightly.

# Subtopic: Collections framework › Set: HashSet, LinkedHashSet, TreeSet

# Lesson

## TEXT Big picture
A Set contains each element at most once and answers quickly the question "is it in there?". Without it, one would have to search the whole list before each adding. There are three usual kinds: HashSet is the fastest and has no order, LinkedHashSet remembers the order of adding, TreeSet keeps everything sorted. When two elements count as equal is decided by your class, not by the set, and that is where most errors come from.

## TEXT Level 1: Basics
Think of a guest list at the door. Each name stands there once. If someone comes a second time, the doorman says: you are already here. How the list is arranged is a different question: thrown together (HashSet), in the order of arrival (LinkedHashSet), or by the alphabet (TreeSet).

Our example: which bikes were used today? A bike that was rented five times should count once.

## TABLE Key terms
| Term | Meaning | Small example |
| Duplicate | Counts as equal to an existing element | Second B-1 |
| add | Returns false if it was already there | set.add(x) |
| Union | All from both | addAll |
| Intersection | Only common ones | retainAll |
| Difference | Only in the first | removeAll |
| NavigableSet | Sorted, with a neighbour search | floor, ceiling |

## CODE First example
add says whether the element was new. The three kinds show the same elements in different orders.
```java
List<String> used = List.of("B-7", "B-2", "B-7", "B-5");
Set<String> seen = new HashSet<>();
for (String bike : used) {
    if (!seen.add(bike)) {
        System.out.println("again: " + bike);          // again: B-7
    }
}
System.out.println(new LinkedHashSet<>(used));          // [B-7, B-2, B-5]
System.out.println(new TreeSet<>(used));                // [B-2, B-5, B-7]
System.out.println(new TreeSet<>(used).ceiling("B-3")); // B-5
```

## STEPS Level 2: Working knowledge
Working with sets:
1. Take HashSet if the order does not matter.
2. Take LinkedHashSet to remove duplicates and keep the order.
3. Take TreeSet for ranges and neighbours: first, floor, headSet.
4. Take EnumSet for enums. Inside it is only a few bits.
5. Define equals and hashCode for your own classes, or use records.
6. For TreeSet, the class must be Comparable, or you pass a Comparator.
7. Do set operations on a copy, because retainAll and removeAll change the first set.
8. For fixed contents: Set.of. Attention: duplicates lead to an exception there.

## DIAGRAM What happens when adding to a HashSet
add(bike) -> hashCode() : asks for number
hashCode() -> Bucket : chooses place
Bucket -> equals() with those there : not empty
Bucket -> Insert, return true : empty
equals() with those there -> Return false : one is equal
equals() with those there -> Insert, return true : none is equal

## TEXT Level 3: Advanced
HashSet is a HashMap with a dummy value, LinkedHashSet a LinkedHashMap, TreeSet a TreeMap. So all their properties apply: add and contains are O(1) for the hash kinds on average, and O(log n) for the tree.

TreeSet does not use equals at all. What counts as equal is decided only by the comparison. With a Comparator that compares only by city, a second station in Berlin is thrown away without a word. A well-known example: BigDecimal 1.0 and 1.00 are two elements in a HashSet, because equals looks at the decimal places, but only one in a TreeSet.

If you change a field of an element that counts in hashCode while it is in the set, it lies in the wrong place. contains says false, remove finds nothing, but iterating still shows it.

retainAll, removeAll and containsAll call contains of the other collection. If the parameter is a list, it becomes slow.

For many threads there is ConcurrentHashMap.newKeySet(), and for sorted ones ConcurrentSkipListSet.

HashSet allows one null, TreeSet with natural order none, Set.of none.

For very many numbers, BitSet is unbeatably small: one bit per possible value. If "probably included" is enough, a Bloom filter needs even less.

## CODE Production example
Comparing two states: what is new, what has gone, what stayed? It is better than nested loops over two lists, and the inputs are not changed. This is needed for every synchronisation with a foreign system.
```java
record Changes<T>(Set<T> added, Set<T> removed, Set<T> kept) {
    static <T> Changes<T> between(Collection<T> before, Collection<T> after) {
        Set<T> old = new LinkedHashSet<>(before);
        Set<T> now = new LinkedHashSet<>(after);

        Set<T> added = new LinkedHashSet<>(now);
        added.removeAll(old);
        Set<T> removed = new LinkedHashSet<>(old);
        removed.removeAll(now);
        Set<T> kept = new LinkedHashSet<>(now);
        kept.retainAll(old);
        return new Changes<>(added, removed, kept);
    }

    boolean isEmpty() {
        return added.isEmpty() && removed.isEmpty();
    }
}
```

## TABLE This or that
| Aspect | HashSet | LinkedHashSet | TreeSet |
| Order | None | Of adding | Sorted |
| add, contains | O(1) on average | O(1) on average | O(log n) |
| Equality by | equals, hashCode | equals, hashCode | Comparison |
| null | One | One | No |
| Choose when | Only "is it in there?" | Unique with order | Ranges, neighbours |

## TEXT Level 4: Architect
What counts as a duplicate is a question of the business. Are two customers with the same email address the same? In different upper and lower case? Define this in one place: a type EmailAddress that normalises, and not in ten sets with different rules.

A set in memory protects against duplicates in one process. With several servers or after a restart, only a unique index in the database helps. The set can then serve as a quick check beforehand, but not as a guarantee.

For "how many different visitors", an exact set is often too large. HyperLogLog, for example in Redis or PostgreSQL extensions, estimates millions with a few kilobytes and an error of about one percent.

## TEXT A design decision
Messages may arrive twice, and each should be processed only once. Option one: a HashSet with all ids that were seen. Option two: a set with an upper limit that forgets old ones. Option three: a table with a unique key.

The team chooses option three. It survives restarts and applies to all instances, and it is written in the same transaction as the effect. Option one grows without limit. Option two is good as an additional filter if the database is under heavy load.

## LIST Common mistakes
- Own class without hashCode. Duplicates remain. A record.
- Changing an element in the set. It can no longer be found. Unchangeable elements.
- A Comparator that compares only one field. Elements are missing. Add the id as the last criterion.
- Set.of with duplicates. IllegalArgumentException. Set.copyOf removes them.
- Relying on the order of HashSet. LinkedHashSet.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you remove duplicates from a list? | LinkedHashSet, or distinct |
| Working | Which three kinds, and when? | Order, effort |
| Advanced | What does a TreeSet consider equal? | Comparison gives 0, not equals |
| Architect | How do you process each message only once? | Unique key, same transaction |

## LIST Remember
- add tells you whether it was new.
- HashSet, unless order matters.
- TreeSet compares and does not ask equals.
- Never change elements inside.
- Set operations on copies.
- Between servers, only the database counts.

# Questions

## THEORY MEDIUM
`new BigDecimal("1.0")` and `new BigDecimal("1.00")` are put into a `HashSet` and into a `TreeSet`. How many elements does each contain, and why?
ANSWER: The `HashSet` contains two, the `TreeSet` one. `BigDecimal.equals` also compares the number of decimal places, so the values are not equal. `compareTo` compares only the numerical value and gives 0. `HashSet` uses `hashCode` and `equals`, `TreeSet` only the comparison.
WHY: The documentation calls this an order that is "inconsistent with equals". It is allowed, but surprising. If only the value matters, use `stripTrailingZeros()` before putting it into the `HashSet`.

## THEORY HARD
An object is in a `HashSet`. Then a field that counts in `hashCode` is changed. What happens with `contains`, `remove`, and iterating? How do you avoid the problem?
ANSWER: The object lies in the bucket of its old hash value. `contains` and `remove` calculate the new one, look in another bucket and usually find nothing. Iterating still shows the object, because it goes through all buckets. If one adds it again, it is in the set twice. One avoids it with unchangeable elements, such as records without changeable parts, or by removing the object before the change and adding it afterwards. For JPA entities, `equals` and `hashCode` should rest on a fixed business key or the id.
WHY: The set cannot notice the change, because nobody informs it. Such an object is also a memory leak, since it can no longer be removed specifically, only through the iterator or `clear`.

## MULTIPLE_CHOICE HARD
`var set = new TreeSet<Station>(Comparator.comparing(Station::city));` Two different stations in Berlin are added. What does the set contain?
OPTIONS:
( ) Both, because `equals` distinguishes them
( ) Both, in the order in which they were added
( ) Only the second, because it replaces the first
(*) Only the first, because the comparison gives 0
ANSWER: For a `TreeSet`, elements are equal when the comparison gives 0. `add` returns `false` and leaves the existing element unchanged.
WHY: `thenComparing(Station::id)` as the last criterion makes the comparison unambiguous. The same trap exists with a `TreeMap`; there, the value is replaced, but the old key stays.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Set<Integer> a = new TreeSet<>(List.of(1, 2, 3, 4));
        Set<Integer> b = new HashSet<>(List.of(3, 4, 5));
        System.out.println(a.retainAll(b) + " " + a);
        System.out.println(a.addAll(List.of(3, 4)) + " " + a.size());
        NavigableSet<Integer> c = new TreeSet<>(List.of(10, 20, 30, 40));
        System.out.println(c.floor(25) + " " + c.higher(40) + " " + c.headSet(30) + " " + c.descendingSet());
    }
}
```
ANSWER: It prints `true [3, 4]`, `false 2` and `20 null [10, 20] [40, 30, 20, 10]`. `retainAll` keeps the common ones and reports with `true` that something changed. `addAll` adds nothing new. `floor` is the largest element up to 25, above 40 there is none, and `headSet` does not include its limit.
WHY: `headSet` and `descendingSet` are views: changes go through. With `headSet(30, true)`, the limit would be included.

## SCENARIO MEDIUM
Every night, 2 million customer numbers from a partner are compared with your own 2 million: who is new, who is missing? The program holds both as lists, uses `removeAll`, and is not finished after hours. What do you do?
ANSWER: `removeAll` with a list as the parameter searches that list for each element: 2 million times 2 million comparisons. With a `HashSet` as the parameter, it is 2 million quick questions, and the comparison takes about a second. The memory for two sets of 2 million `Long` is roughly 200 megabytes, which usually works. If it does not fit, there are two ways: load the partner's data into a temporary table and compare with `LEFT JOIN` or `EXCEPT` in the database, or sort both files and run through them in parallel, which needs hardly any memory. I would choose the database if the results must be stored there anyway. In addition, a check: if suddenly 40 percent are "missing", the delivery is probably incomplete, and nothing should be deleted.
WHY: The last point is more important than the speed. An automatic comparison that believes an empty file deletes all customers.

# Subtopic: Collections framework › Map: HashMap, LinkedHashMap, TreeMap

# Lesson

## TEXT Big picture
A Map stores pairs: a key leads to a value, as a word leads to its explanation in a dictionary. The key is unique, the value need not be. Without a map, one would have to search all bikes to find B-17. With it, the answer comes at once, no matter whether there are a hundred or a million. HashMap is the fast default, LinkedHashMap remembers an order, TreeMap sorts by key.

## TEXT Level 1: Basics
Think of a cloakroom. You give in your coat and receive number 48. Later, the number is enough, and nobody has to look through all coats.

The three kinds differ in what you see when walking through: any order, the order of giving in, or sorted by number. Our example: bikes by their code.

## TABLE Key terms
| Term | Meaning | Small example |
| Key | Unique, leads to the value | "B-17" |
| Value | What is stored | The bike |
| Entry | Key and value together | Map.Entry |
| merge | Insert or combine | Counting |
| computeIfAbsent | Create only if missing | Grouping |
| Access order | Last used at the end | LinkedHashMap for a cache |

## CODE First example
Counting and grouping, the two most common uses. No get with a check for null is needed.
```java
List<String> rentals = List.of("Mitte", "Nord", "Mitte", "West", "Mitte");

Map<String, Integer> count = new TreeMap<>();
for (String station : rentals) {
    count.merge(station, 1, Integer::sum);
}
System.out.println(count);                               // {Mitte=3, Nord=1, West=1}

Map<Integer, List<String>> byLength = new HashMap<>();
for (String station : new TreeSet<>(rentals)) {
    byLength.computeIfAbsent(station.length(), k -> new ArrayList<>()).add(station);
}
System.out.println(byLength);                            // {4=[Nord, West], 5=[Mitte]}
```

## STEPS Level 2: Working knowledge
The methods that make code short:
1. getOrDefault(key, 0) instead of a check for null.
2. putIfAbsent(key, value): only if nothing is there.
3. computeIfAbsent(key, function): creates only when needed.
4. merge(key, 1, Integer::sum): counting and adding up.
5. Go through with entrySet or forEach, not with keySet and get.
6. replaceAll changes all values, entrySet().removeIf deletes by a condition.
7. Take TreeMap for ranges: headMap, floorEntry, firstKey.
8. Take EnumMap if the keys are an enum.
9. Take Map.of or Map.copyOf for unchangeable ones.

## DIAGRAM Which map do I need
Need pairs -> Several threads? : first
Several threads? -> ConcurrentHashMap : yes
Several threads? -> Sorted by key? : no
Sorted by key? -> TreeMap : yes
Sorted by key? -> Order matters? : no
Order matters? -> LinkedHashMap : yes
Order matters? -> HashMap : no

## TEXT Level 3: Advanced
get returning null has two meanings: not there, or there with the value null. containsKey distinguishes them. Better: never store null values. ConcurrentHashMap, Map.of and TreeMap (for keys in natural order) refuse null anyway.

The keys must not change. This is why strings, numbers, enums and records are good keys. An array is a bad key, because it compares only its identity.

LinkedHashMap has a second mode: sorted by the last access. If you override removeEldestEntry, a small cache arises that throws out what was not used for the longest time. It is not safe for threads, and even get changes it in this mode.

TreeMap is a red-black tree. Each operation takes O(log n), for a million entries about 20 comparisons. floorEntry is ideal for tables with levels: which tariff applies from 45 minutes on?

computeIfAbsent must not change the same map in its function. HashMap often throws a ConcurrentModificationException then.

toMap in streams throws an exception for duplicate keys if you do not say what should happen. It also refuses null values.

Passing the expected number correctly: HashMap.newHashMap(1000) since Java 19. With new HashMap(1000), the number means buckets, and the map grows once at 750 entries.

## CODE Production example
Levels of prices with a TreeMap. It is better than a chain of if statements: the levels are data, can be loaded from the database and checked at the start, and a new level needs no code.
```java
final class PriceTable {
    private final NavigableMap<Integer, Long> centsFromMinute;

    PriceTable(Map<Integer, Long> levels) {
        if (!levels.containsKey(0)) {
            throw new IllegalArgumentException("a level from minute 0 is missing");
        }
        TreeMap<Integer, Long> sorted = new TreeMap<>(levels);
        long previous = -1;
        for (Map.Entry<Integer, Long> level : sorted.entrySet()) {
            if (level.getKey() < 0 || level.getValue() < previous) {
                throw new IllegalArgumentException("levels must rise: " + sorted);
            }
            previous = level.getValue();
        }
        this.centsFromMinute = Collections.unmodifiableNavigableMap(sorted);
    }

    long cents(int minutes) {
        if (minutes < 0) {
            throw new IllegalArgumentException("minutes must not be negative");
        }
        return centsFromMinute.floorEntry(minutes).getValue();
    }

    OptionalInt minutesUntilNextLevel(int minutes) {
        Integer next = centsFromMinute.higherKey(minutes);
        return next == null ? OptionalInt.empty() : OptionalInt.of(next - minutes);
    }
}
```

## TABLE This or that
| Aspect | HashMap | LinkedHashMap | TreeMap |
| Order | None | Adding or access | Sorted by key |
| get, put | O(1) on average | O(1) on average | O(log n) |
| null as a key | One | One | No, in natural order |
| Extra | Fastest | Small cache | Ranges, neighbours |
| Choose when | Default | Repeatable output | Levels, periods |

## TEXT Level 4: Architect
A map from String to Object is a sign that a class is missing. It seems flexible, but nobody knows which keys exist, the compiler does not help, and typing mistakes only show while running. At the border, for example with free JSON, it may be all right; inside, use types.

A map as a cache needs three answers: how large, how long valid, who throws out? HashMap has none of them. Take Caffeine.

If output is compared or signed, such as JSON or CSV, the order must be fixed. Take LinkedHashMap or TreeMap there, or tests fail at every Java update.

## TEXT A design decision
Discounts apply for periods, and a query asks: which one applied on 14 March? Option one: a list that is searched. Option two: a TreeMap with the start date as the key. Option three: the database with an index over the period.

The team chooses option two inside the calculation, because one bill asks several hundred times and there are only 60 discounts, which are loaded once. floorEntry finds the last start, then the end is checked. With periods that overlap, option one or three would be necessary, since a tree map knows only one neighbour.

## LIST Common mistakes
- keySet with get for each key. Double work. entrySet.
- Expecting an order from HashMap. Tests fail by chance. LinkedHashMap.
- A changeable key. The entry disappears. Records or strings.
- toMap without a rule for duplicates. Exception in production. Merge function.
- A HashMap as a cache without a limit. Memory runs full. Caffeine.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do the three maps differ? | Order, effort |
| Working | How do you count words? | merge or groupingBy with counting |
| Advanced | How do you build an LRU cache? | LinkedHashMap, access order, removeEldestEntry |
| Architect | What is wrong with Map of String to Object? | Missing type, errors only while running |

## LIST Remember
- merge counts, computeIfAbsent groups.
- entrySet for walking through.
- Keys never change.
- TreeMap for levels and ranges.
- No null values.
- A cache needs a limit.

# Questions

## THEORY MEDIUM
What is the difference between `putIfAbsent(key, new ArrayList<>())` and `computeIfAbsent(key, k -> new ArrayList<>())`?
ANSWER: With `putIfAbsent`, the new list is always created, even if the key already exists; it is then thrown away. With `computeIfAbsent`, the function runs only if the value is missing. The return value differs as well: `computeIfAbsent` returns the value that is in the map afterwards, so one can directly write `.add(x)`. `putIfAbsent` returns the previous value, that is, `null` at the first time, and `.add(x)` would throw an exception.
WHY: For lists, the difference in speed is small; if creating is expensive, for example a database query, it is decisive. If the function returns `null`, nothing is entered.

## MULTIPLE_CHOICE HARD
What does `Map<String, Integer> m = Stream.of("bike", "lock", "tour").collect(Collectors.toMap(s -> s.substring(0, 1), String::length)); m.get("x") + 1` lead to?
OPTIONS:
(*) A `NullPointerException`, because `get` returns `null` and is unboxed
( ) The value 1, because a missing number counts as 0
( ) An `IllegalStateException`, because of duplicate keys
( ) A `NoSuchElementException`, because the key does not exist
ANSWER: The keys `b`, `l` and `t` are different, so `toMap` succeeds. `get("x")` returns `null`, and when adding, it has to be unboxed.
WHY: With "bike" and "bell", `toMap` would throw an `IllegalStateException`, unless a third parameter such as `Integer::sum` determines what happens. For missing keys, `getOrDefault("x", 0)` helps.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<String, Integer> stock = new TreeMap<>(Map.of("bell", 2, "lock", 1));
        stock.merge("bell", -2, (old, change) -> old + change == 0 ? null : old + change);
        stock.merge("tire", 5, Integer::sum);
        System.out.println(stock);
        stock.computeIfPresent("lock", (k, v) -> v + 10);
        stock.computeIfAbsent("lock", k -> 99);
        System.out.println(stock.get("lock") + " " + stock.putIfAbsent("pump", 1) + " " + stock.size());
    }
}
```
ANSWER: It prints `{lock=1, tire=5}` and `11 null 3`. If the function of `merge` returns `null`, the entry is removed. For `tire`, there was no value, so 5 is entered without calling the function. `computeIfAbsent` does nothing, because `lock` exists. `putIfAbsent` returns the previous value, that is, `null`.
WHY: That `null` deletes is practical for stocks and counters: no entries with 0 are left lying around.

## CODING MEDIUM
Write a small cache for at most n entries that throws out the entry that was not used for the longest time.
ANSWER: `LinkedHashMap` can do this: the third parameter `true` sorts by access, and `removeEldestEntry` decides after each adding whether the oldest one goes. The map is a private field, so that only `get` and `put` are visible, and both are synchronised, since `get` also changes the order.
WHY: In an interview, one is often asked to do this without the ready-made class: a `HashMap` plus a doubly linked list, both operations O(1). In production, one takes Caffeine, which also knows a lifetime, statistics and many threads.
EXAMPLE:
```java
final class SmallCache<K, V> {
    private final Map<K, V> entries;

    SmallCache(int maxEntries) {
        if (maxEntries < 1) {
            throw new IllegalArgumentException("maxEntries must be at least 1");
        }
        this.entries = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > maxEntries;
            }
        };
    }

    synchronized Optional<V> get(K key) {
        return Optional.ofNullable(entries.get(key));
    }

    synchronized void put(K key, V value) {
        entries.put(key, Objects.requireNonNull(value));
    }
}
```

## SCENARIO MEDIUM
A test compares a generated JSON text with an expected one. For years it was green, and since the update to a new Java version it fails, although the content is right. What is the cause, and what do you do?
ANSWER: The object is probably built from a `HashMap` or `Map.of`, and the order of the fields has changed. It was never promised; `Map.of` even varies it from one start to the next. In the test I compare the content and not the text: read both as a JSON tree, or use a library such as JSONAssert, which ignores the order of fields. Then I ask whether the order matters to someone outside: for signed or compared documents, yes. In this case, I determine it explicitly, with a `LinkedHashMap`, sorted keys, or better a record with a fixed order of fields. Finally I search for further places that rely on it, such as the first element of a `HashSet`.
WHY: The test was not wrong to fail; it revealed a dependency nobody had known about. Simply copying the new text into the test would only wait for the next update.

# Subtopic: Collections framework › HashMap internals

# Lesson

## TEXT Big picture
HashMap finds an entry among millions in the same time as among ten. The trick is over 70 years old: one calculates from the key where the entry must be, instead of searching for it. Whoever understands the inside can explain why keys must not change, why a bad hashCode makes a program slow, and why the order jumps. For this reason it is probably the most frequently asked question in Java interviews.

## TEXT Level 1: Basics
Think of a post office with 16 pigeonholes. For each letter, a simple rule applies: add up the letters of the name and take the last digits. The rule always gives the same pigeonhole. When collecting, you only look there.

If two letters end up in the same pigeonhole, that is no problem: you compare the few names in it. It only becomes slow if all letters lie in one. Our example: bikes under their code.

## TABLE Key terms
| Term | Meaning | Small example |
| Bucket | One place of the internal array | 16 at the beginning |
| Hash value | Number from hashCode, mixed again | "B-17".hashCode() |
| Collision | Two keys in the same bucket | Compared by equals |
| Load factor | How full before growing | 0.75 |
| Resize | Doubling the array | 16 to 32 |
| Treeify | A list in a bucket becomes a tree | From 8 entries |

## CODE First example
The rule in three lines, as HashMap uses it. The upper bits are mixed into the lower ones, and then only the lowest bits decide.
```java
static int bucketOf(Object key, int buckets) {        // buckets: always a power of two
    int h = key == null ? 0 : key.hashCode();
    int mixed = h ^ (h >>> 16);                       // brings the upper bits down
    return mixed & (buckets - 1);                     // like modulo, but faster and never negative
}

static void show() {
    for (String code : List.of("B-1", "B-2", "B-17")) {
        System.out.println(code + " -> " + bucketOf(code, 16));
    }
}
```

## STEPS Level 2: Working knowledge
What happens at put(key, value):
1. hashCode of the key is called, and the result is mixed.
2. The lowest bits give the bucket.
3. If it is empty, the entry is put there.
4. If something is there, the hash values are compared first, then the key with equals.
5. If an equal key is found, only the value is replaced; the old key object stays.
6. Otherwise the entry is attached at the end of the chain.
7. If the number of entries exceeds buckets times 0.75, the array is doubled and everything is distributed anew.

get does the same up to step 4 and returns the value or null.

## DIAGRAM Way of a key
Key -> hashCode() : a number
hashCode() -> Mixing : upper bits included
Mixing -> Bucket 6 : lowest bits
Bucket 6 -> Entry B-1 : first in the chain
Entry B-1 -> Entry B-30 : collision, next
Entry B-30 -> Value found : equals is true

## TEXT Level 3: Advanced
The number of buckets is always a power of two. So the remainder can be calculated with a bit operation, and when doubling, each entry either stays in its place or moves up by exactly the old size. Nothing has to be calculated anew, since the hash value is stored in the entry.

The mixing with the upper 16 bits is necessary because with few buckets only the lowest bits decide. Without it, keys that only differ further up would all collide.

Many collisions made a map slow, O(n) per access. Attackers used this: they sent thousands of field names with the same hash value. Since Java 8, a chain with 8 or more entries becomes a tree if there are at least 64 buckets; with fewer, the map grows instead. Then the worst case is O(log n), provided the keys are Comparable. If the bucket shrinks to 6 when distributing, it becomes a chain again.

Even good hash values collide. With 23 entries and 365 buckets, a collision is already more probable than not; this is the birthday paradox.

Memory: per entry 32 bytes for the node plus 4 bytes for the arrow in the array, and there are more buckets than entries. Key and value are added.

The map never shrinks. After deleting a million entries, the large array remains, and iterating over the map still runs through all buckets.

With several threads, updates get lost, because two write into the same bucket at the same time. In Java 7 and earlier, an endless loop could even arise when growing.

## CODE Production example
A key with several parts. A record calculates hashCode and equals from all components. It is better than joining texts, city + number: "A1" + "2" and "A" + "12" would be the same key, and each access would create a new text.
```java
record DockKey(String city, int station, int dock) {
    DockKey {
        Objects.requireNonNull(city);
        if (station < 0 || dock < 0) {
            throw new IllegalArgumentException("station and dock must not be negative");
        }
    }
}

final class Docks {
    private final Map<DockKey, String> bikes;

    Docks(int expected) {
        this.bikes = HashMap.newHashMap(expected);          // no growing up to this number
    }

    Optional<String> park(DockKey dock, String bikeCode) {  // returns who was already there
        return Optional.ofNullable(bikes.putIfAbsent(dock, Objects.requireNonNull(bikeCode)));
    }

    Optional<String> release(DockKey dock) {
        return Optional.ofNullable(bikes.remove(dock));
    }
}
```

## TABLE This or that
| Aspect | HashMap | TreeMap | Array with an index |
| Finding | Calculate the place | About log n comparisons | Directly |
| Worst case | O(log n) with a tree | O(log n) | O(1) |
| Needs | equals, hashCode | Comparison | Small whole numbers |
| Choose when | Any keys | Order, ranges | Dense numbers from 0 |

## TEXT Level 4: Architect
The same idea carries large systems. Databases spread rows over partitions by a hash, Kafka messages over partitions, Redis Cluster keys over 16,384 slots. The same problems occur there: an uneven distribution gives one server all the work, and growing means moving data. With a simple remainder, nearly all keys move when one server is added; consistent hashing reduces this to a small part.

Never store hashCode permanently or send it to others. For your own classes it can change with the next version, and for Object it is different at each start. For this purpose there are fixed procedures such as SHA-256 or Murmur3.

## TEXT A design decision
A service holds 5 million prices in a HashMap with a text key of 40 characters and needs 900 megabytes. Option one: more memory. Option two: replace the text by a long number as the key. Option three: move the data to Redis.

The team chooses option two. The prices already have a number in the database, and the texts make up more than half of the memory. With a map for primitive keys from a library, it could be reduced further. Option three would be right if several services needed the prices or if they no longer fitted on one computer.

## LIST Common mistakes
- hashCode that always returns 1. Correct but slow, all in one bucket. Include all fields.
- Changing the key afterwards. The entry lies in the wrong bucket. Unchangeable keys.
- new HashMap(n) for n entries. It still grows once. newHashMap(n).
- A joined text as the key. Ambiguous and slow. A record.
- Storing hashCode in the database. It is not stable. A fixed procedure.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What happens at put? | hashCode, bucket, equals, replace or attach |
| Working | When does the map grow? | 0.75, doubling, distributing |
| Advanced | Why a power of two, why mixing? | Bit operation, moving, lower bits |
| Architect | Where do you meet the idea in large systems? | Partitions, consistent hashing |

## LIST Remember
- Calculate instead of searching.
- First hashCode, then equals.
- Collisions are normal.
- Doubling at 75 percent.
- From 8 entries on, a tree.
- The order is a by-product.

# Questions

## THEORY HARD
Why does `HashMap` always use a power of two as the number of buckets, and why does it mix the hash value with `h ^ (h >>> 16)`?
ANSWER: With a power of two, the bucket can be calculated by `hash & (n - 1)`. This is quicker than a remainder and never negative. When doubling, exactly one more bit counts: each entry stays in its place or moves up by the old size, so a chain only has to be split into two. The disadvantage: only the lowest bits decide. Keys that differ only in the upper bits, such as certain decimal numbers, would all collide. This is why the upper half is mixed into the lower half, as a cheap compromise.
WHY: `Hashtable` uses an odd number and a real remainder; it distributes better but calculates more slowly. In `HashMap`, the trees protect from the worst cases, so that simple mixing is enough.

## MULTIPLE_CHOICE MEDIUM
A `HashMap` contains 1,000 entries, and all keys return `hashCode() == 42`. The keys are `Comparable`. What happens with `get`?
OPTIONS:
( ) It returns wrong values, because all keys are considered equal
( ) It searches a chain of 1,000 entries
(*) It works, and searches a tree in one bucket with about 10 comparisons
( ) The map throws an exception, because too many collisions occur
ANSWER: Equal hash values are allowed; `equals` decides which key is meant. Since Java 8, a long chain becomes a red-black tree, which needs about log2(1,000), that is, 10 steps.
WHY: If the keys are not `Comparable`, the tree does not help with equal hash values, and large parts must be searched. Correctness never depends on the quality of `hashCode`, only the speed does.

## CODE_OUTPUT HARD
What does this program print?
```java
import java.util.*;

public class Main {
    static class Key {
        String name;
        Key(String name) { this.name = name; }
        @Override public int hashCode() { return name.length(); }
        @Override public boolean equals(Object o) { return o instanceof Key k && k.name.equals(name); }
    }

    public static void main(String[] args) {
        Map<Key, Integer> map = new HashMap<>();
        Key key = new Key("aa");
        map.put(key, 1);
        map.put(new Key("bb"), 2);
        map.put(new Key("aa"), 3);
        System.out.println(map.size() + " " + map.get(new Key("aa")));
        key.name = "cc";
        System.out.println(map.get(new Key("aa")) + " " + map.get(new Key("cc")));
        key.name = "long";
        System.out.println(map.get(key) + " " + map.size());
    }
}
```
ANSWER: It prints `2 3`, `null 3` and `null 2`. `aa` and `bb` collide but are different; the third `put` replaces the value of `aa`. After changing to `cc`, the length stays 2, so the bucket is still right, and only `equals` now finds `cc`. With `long`, the hash value is 4, and the search takes place in another bucket. The entry is still there, but cannot be found.
WHY: The second line shows how treacherous this is: a changed key can still work by chance, as long as the hash value stays the same.

## CODING HARD
Write a very simple hash map for text keys with `put` and `get`, with chains for collisions and doubling at 75 percent.
ANSWER: An array of nodes. The bucket comes from the mixed hash value and a bit operation. In `put`, the chain is searched first; if the key is missing, a new node is put at the front. If it is too full, the array is doubled and each node is attached anew.
WHY: What is asked is the basic idea and not a complete map. Good remarks: the hash value is stored in the node, so that growing calls no `hashCode`; the comparison of the hash values first saves many calls of `equals`; deleting, iterating and safety for threads are missing.
EXAMPLE:
```java
final class TinyMap<V> {
    private static final class Node<V> {
        final int hash;
        final String key;
        V value;
        Node<V> next;

        Node(int hash, String key, V value, Node<V> next) {
            this.hash = hash;
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private Node<V>[] table = newTable(16);
    private int size;

    V get(String key) {
        int hash = mix(key);
        for (Node<V> n = table[hash & (table.length - 1)]; n != null; n = n.next) {
            if (n.hash == hash && n.key.equals(key)) {
                return n.value;
            }
        }
        return null;
    }

    void put(String key, V value) {
        int hash = mix(key);
        int bucket = hash & (table.length - 1);
        for (Node<V> n = table[bucket]; n != null; n = n.next) {
            if (n.hash == hash && n.key.equals(key)) {
                n.value = value;
                return;
            }
        }
        table[bucket] = new Node<>(hash, key, value, table[bucket]);
        if (++size > table.length * 3 / 4) {
            grow();
        }
    }

    int size() { return size; }

    private void grow() {
        Node<V>[] larger = newTable(table.length * 2);
        for (Node<V> first : table) {
            for (Node<V> n = first; n != null; ) {
                Node<V> next = n.next;
                int bucket = n.hash & (larger.length - 1);
                n.next = larger[bucket];
                larger[bucket] = n;
                n = next;
            }
        }
        table = larger;
    }

    private static int mix(String key) {
        int h = key.hashCode();
        return h ^ (h >>> 16);
    }

    @SuppressWarnings("unchecked")
    private static <V> Node<V>[] newTable(int length) {
        return (Node<V>[]) new Node<?>[length];
    }
}
```

## SCENARIO HARD
A service with a map of 400,000 routes suddenly needs 30 milliseconds per `get` instead of a fraction of a microsecond. The profiler shows nearly all of the time in `equals` of the class `Route`. What do you suspect, and how do you proceed?
ANSWER: `equals` is called very often per `get`, so many keys lie in the same bucket. I look at `hashCode` of `Route`: perhaps it uses only one field that has recently been the same for nearly all, such as the country, or a new field was added in `equals` but not in `hashCode`. As proof, I count in a small test how many different hash values the 400,000 keys give; there should be nearly as many. Then I include all fields that distinguish, or turn the class into a record. If `Route` is not `Comparable`, not even the trees help; this explains the extreme slowness. Afterwards I measure again and add a test that demands, for example, at least 95 percent different hash values for typical data.
WHY: Everything was correct, only slow; therefore no test had noticed it. If the keys come from outside, one should also think of a deliberate attack with colliding values.

# Subtopic: Collections framework › ConcurrentHashMap

# Lesson

## TEXT Big picture
A normal HashMap loses entries when several threads change it at the same time. Hashtable solved this in 1996 with one lock for the entire map: safe, but everybody waits for everybody. ConcurrentHashMap, since Java 5, lets many threads work at the same time, because it locks only the tiny part that is being changed, and reading nearly never waits. In servers it is therefore the standard for everything that is shared in memory.

## TEXT Level 1: Basics
Think of a supermarket. Hashtable has one checkout for all. ConcurrentHashMap has one for each shelf: whoever takes milk does not disturb whoever takes bread. And whoever only wants to look at a price does not have to queue at all.

But there is one thing it cannot do for you: if you first look and then buy, someone else can take the last bottle in between. For this, there are special methods that do both in one step. Our example: open rentals by bike.

## TABLE Key terms
| Term | Meaning | Small example |
| Atomic | One step, not divisible | merge, compute |
| Check-then-act | Look, then act: a gap | containsKey, then put |
| Bucket lock | Lock for only one place | When writing |
| Weakly consistent | Iterator sees some changes | No exception |
| LongAdder | Counter for many threads | Better than Integer |
| newKeySet | Set for many threads | On the same basis |

## CODE First example
Eight tasks count at the same time. merge reads, adds and writes in one step, so nothing gets lost.
```java
ConcurrentMap<String, Integer> count = new ConcurrentHashMap<>();
try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
    for (int task = 0; task < 8; task++) {
        pool.submit(() -> {
            for (int i = 0; i < 10_000; i++) {
                count.merge("Mitte", 1, Integer::sum);
            }
        });
    }
}                                                  // waits for all tasks
System.out.println(count);                         // {Mitte=80000}
```

## STEPS Level 2: Working knowledge
Using it correctly:
1. Ask first whether the map has to be shared at all.
2. Replace "check and act" by one method: putIfAbsent, computeIfAbsent, compute, merge.
3. For "only if unchanged": replace(key, old, new) and remove(key, value).
4. Count with merge, or with LongAdder under very heavy load.
5. Keep the functions in compute short: others wait for this place in the meantime.
6. Never access the same map in such a function.
7. Do not store null, neither as a key nor as a value.
8. Regard size only as an estimate while others are writing.
9. Changeable values inside the map must themselves be safe.

## DIAGRAM Two threads write
Thread A -> Bucket 3 : locks and writes
Thread B -> Bucket 9 : locks and writes
Thread C -> Bucket 3 : writes, waits for A
Thread D -> Bucket 3 : reads without a lock
Bucket 3 -> Table : part of
Bucket 9 -> Table : part of

## TEXT Level 3: Advanced
Up to Java 7, the map was divided into 16 segments with one lock each. Since Java 8 it locks the first node of the bucket in question. If the bucket is empty, not even a lock is needed: the entry is put in with compare-and-swap. Reading uses volatile variables and does not lock.

What is written by put is visible to every later get for the same key. This is a guarantee of the memory model: the reader also sees everything that the writer did before the put.

When growing, several threads help together: whoever wants to write and meets a place that has been moved takes over some of the moving.

null is forbidden, because get returning null would be ambiguous. With a normal map, one could check with containsKey; with several threads, everything may have changed in between.

Iterators never throw a ConcurrentModificationException. They show the state at some moment since their creation; later changes may appear or not.

size adds up several counters. If nobody is writing, it is exact.

computeIfAbsent runs the function at most once per key while the bucket is locked. This is ideal for expensive creation, and dangerous if the function takes seconds: other keys in the same bucket wait, too. Accessing the same map inside can lead to an exception, "Recursive update", or to hanging.

With virtual threads, note: up to Java 23, blocking inside such a function pinned the carrier thread, because synchronized was used. This has been improved with Java 24.

## CODE Production example
Two customers want the same bike. It is better than containsKey followed by put: between the two, someone else could be faster. And ending deletes only one's own rental, not a new one that has begun meanwhile.
```java
final class OpenRentals {
    record Rental(UUID id, String bikeCode, long customerId, Instant start) {}

    private final ConcurrentMap<String, Rental> byBike = new ConcurrentHashMap<>();

    /** Empty if somebody else was faster. */
    Optional<Rental> start(String bikeCode, long customerId, Clock clock) {
        Rental rental = new Rental(UUID.randomUUID(), bikeCode, customerId, clock.instant());
        return byBike.putIfAbsent(bikeCode, rental) == null ? Optional.of(rental) : Optional.empty();
    }

    /** True exactly once, even if the app sends the request twice. */
    boolean end(Rental rental) {
        return byBike.remove(rental.bikeCode(), rental);
    }

    /** Ends everything that has been running too long, while others continue to work. */
    List<Rental> endOlderThan(Duration limit, Clock clock) {
        Instant oldest = clock.instant().minus(limit);
        List<Rental> ended = new ArrayList<>();
        for (Rental rental : byBike.values()) {
            if (rental.start().isBefore(oldest) && end(rental)) {
                ended.add(rental);
            }
        }
        return ended;
    }
}
```

## TABLE This or that
| Aspect | ConcurrentHashMap | synchronizedMap | Hashtable |
| Reading | Without a lock | Waits | Waits |
| Writing | One bucket | Whole map | Whole map |
| Combined steps | compute, merge | Own synchronized block | Own synchronized block |
| Iterating | Without an exception | Must be locked by hand | Exception possible |
| null | No | Depends on the map | No |
| Choose when | Always with threads | Special maps, such as LinkedHashMap | Never in new code |

## TEXT Level 4: Architect
The map ends at the border of the process. As soon as a second instance runs, each has its own map, and two customers can get the same bike after all. Then a unique index, a conditional update in the database or Redis is needed. Ask at each static or shared map: is it still right with two servers?

It is good for things that may differ per instance: statistics, compiled patterns, connections per target, a local cache. For the latter, use Caffeine, which is based on it and adds limits and lifetimes.

Safe single steps do not make a safe business process. If two maps must fit together, a transaction is missing. This is a sign that the data belongs in a database.

## TEXT A design decision
A limit of 100 requests per minute and customer must be counted. Option one: a ConcurrentHashMap in each instance. Option two: Redis with an expiry time. Option three: a table in the database.

With four instances behind a load balancer, option one would allow up to 400. The team chooses option two: common to all, quick, and old counters disappear by themselves. For a rough protection against overload, option one with a quarter of the limit per instance would be enough and would have no additional system that can fail.

## LIST Common mistakes
- containsKey and then put. Two threads pass at the same time. putIfAbsent.
- get, plus 1, put. Steps are lost. merge.
- An ArrayList as a value, changed by several threads. The list breaks. Unchangeable lists with compute.
- Slow calls in computeIfAbsent. Others wait. Store a CompletableFuture.
- Assuming that it works across servers. It does not. Database or Redis.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why not HashMap with threads? | Lost updates, broken state |
| Working | How do you count safely? | merge or LongAdder, not get and put |
| Advanced | How does it lock since Java 8? | First node of the bucket, CAS, volatile |
| Architect | When is it not enough? | Several instances, several maps together |

## LIST Remember
- One step instead of check and act.
- merge for counting.
- No null.
- Iterating without an exception, but only approximately.
- Short functions in compute.
- It protects only one process.

# Questions

## THEORY MEDIUM
Why does `ConcurrentHashMap` not allow `null` values, although `HashMap` does?
ANSWER: `get` returns `null` if the key is missing. If `null` could also be a value, one would need `containsKey` to distinguish. In a normal map this works, because nobody changes anything in between. With several threads, the state may have changed between the two calls, so the answer would be worthless. To avoid this ambiguity, `null` is forbidden.
WHY: If "looked up, but nothing there" is to be stored, one takes `Optional.empty()` as a value. This is useful for a cache that should also remember missing entries.

## THEORY HARD
How does `ConcurrentHashMap` manage since Java 8 that many threads can write at the same time and reading does not wait?
ANSWER: When writing, only the bucket in question is locked, with `synchronized` on its first node. If the bucket is empty, an atomic compare-and-swap is enough. So threads only disturb each other if they meet the same bucket, and with thousands of buckets this is rare. Reading takes no lock: the places in the array and the values in the nodes are read as `volatile`, so a reader sees the latest completed state. When growing, writing threads help to move the buckets; a marker shows which ones have already been moved.
WHY: Up to Java 7 there were 16 fixed segments by default, that is, at most 16 threads writing at the same time. The answer "segments" in an interview is therefore outdated.

## MULTIPLE_CHOICE MEDIUM
Which line counts correctly if many threads execute it at the same time? `map` is a `ConcurrentHashMap<String, Integer>`.
OPTIONS:
(*) `map.merge(key, 1, Integer::sum);`
( ) `map.put(key, map.getOrDefault(key, 0) + 1);`
( ) `if (map.containsKey(key)) map.put(key, map.get(key) + 1); else map.put(key, 1);`
( ) `map.putIfAbsent(key, 0); map.put(key, map.get(key) + 1);`
ANSWER: Only `merge` reads, calculates and writes in one indivisible step. In all the others, there is a gap between `get` and `put`, in which another thread can write, and its step is lost.
WHY: Each single method of the map is safe, but not a sequence of them. This is the most common misunderstanding with this class.

## MULTIPLE_CHOICE HARD
A thread iterates over a `ConcurrentHashMap` while another adds and deletes entries. What applies?
OPTIONS:
( ) A `ConcurrentModificationException` is thrown at the next step
( ) The iterator works on a copy from the moment it was created
( ) The other thread waits until the iteration has finished
(*) No exception; the changes may be visible in the iteration or not
ANSWER: The iterators are weakly consistent: they go through the living map, never throw this exception, and return each entry at most once. Whether a change made meanwhile appears depends on whether its place has already been passed.
WHY: A fixed copy is what `CopyOnWriteArrayList` offers. If one needs an exact picture of the map, one must organise this differently, for example by replacing an unchangeable map as a whole.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args) {
        ConcurrentHashMap<String, Integer> m = new ConcurrentHashMap<>();
        m.put("a", 1);
        System.out.println(m.putIfAbsent("a", 5) + " " + m.putIfAbsent("b", 5));
        System.out.println(m.replace("a", 2, 9) + " " + m.replace("a", 1, 9) + " " + m.get("a"));
        System.out.println(m.remove("b", 4) + " " + m.remove("b", 5) + " " + m.size());
        for (String key : m.keySet()) {
            m.put(key + "x", 0);
            m.remove(key);
            if (m.size() > 3) break;
        }
        System.out.println(m.containsKey("a"));
    }
}
```
ANSWER: It prints `1 null`, `false true 9`, `false true 1` and `false`. `putIfAbsent` returns the previous value. The three-part `replace` and the two-part `remove` act only if the current value is the expected one. The loop changes the map during the iteration without an exception; `a` is removed in the first round.
WHY: Whether the loop also visits the new entries is not determined. For this reason, only the certain part is printed at the end.

## CODING MEDIUM
Write a cache that loads each value at most once, even if 50 threads ask for the same key at the same time. Loading takes seconds, and errors must not be stored.
ANSWER: The map does not store the value but a `CompletableFuture`. The first thread puts it in with `putIfAbsent` and loads outside the map. The others find it and wait for the result. If loading fails, exactly this entry is removed, so that the next request tries again.
WHY: `computeIfAbsent` with the slow function directly in it would also load only once, but would meanwhile block other keys in the same bucket. The Caffeine library offers this ready-made, with a limit and a lifetime, which are missing here.
EXAMPLE:
```java
final class LoadingCache<K, V> {
    private final ConcurrentMap<K, CompletableFuture<V>> entries = new ConcurrentHashMap<>();
    private final Function<? super K, ? extends V> loader;

    LoadingCache(Function<? super K, ? extends V> loader) {
        this.loader = loader;
    }

    V get(K key) {
        CompletableFuture<V> mine = new CompletableFuture<>();
        CompletableFuture<V> existing = entries.putIfAbsent(key, mine);
        if (existing != null) {
            return existing.join();                  // somebody else is loading or has loaded
        }
        try {
            V value = loader.apply(key);
            mine.complete(value);
            return value;
        } catch (RuntimeException | Error e) {
            entries.remove(key, mine);               // do not remember errors
            mine.completeExceptionally(e);           // wake those who are waiting
            throw e;
        }
    }
}
```

## SCENARIO HARD
Two customers received the same bike, although the code uses `ConcurrentHashMap` with `putIfAbsent`. It has happened three times since the service was extended from one to two instances. Explain it and solve it.
ANSWER: Each instance has its own map. The request of customer A went to instance 1, that of B to instance 2, and both found their own map empty. `putIfAbsent` is only atomic within one process. The decision must be made in a common place. The simplest one is the database: a partial unique index, `CREATE UNIQUE INDEX ON rental (bike_id) WHERE ended_at IS NULL`. The second insert then fails, and I translate this into "bike is already taken". The map can go, or remain as a quick display. As an immediate measure, I would create the index today, after checking for existing double entries, because it protects no matter what the code does. Then I search for further maps and static fields that have to be correct across instances.
WHY: Sending requests for one bike always to the same instance would conceal the problem and fail at each restart. The test for this starts two instances against one database and sends both requests at the same time.
