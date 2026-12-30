# Topic: Data Structures and Algorithms

# Subtopic: Linked lists

# Lesson

## TEXT Big picture
In a linked list, each element knows only the next one. That sounds impractical, and for most tasks it is: whoever wants the hundredth element has to go through the first ninety-nine. But removing or inserting an element at a known place costs only a few changed references, without moving anything. In daily Java work, LinkedList is nearly never the right choice. All the same, the idea is everywhere: in the buckets of a HashMap, in LinkedHashMap, in caches and queues. And in interviews it is popular because it shows whether somebody can handle references with care.

## TEXT Level 1: Basics
Think of a treasure hunt. Each note shows where the next one is hidden. You only know the first. To find the fifth, you have to visit the four before it.

If you want to add a station, you do not have to move the others. You change one note, so that it points to the new place, and the new note points to the old next one. But if you lose a note, everything after it is lost. This is why the order of the changes matters.

## TABLE Key terms
| Term | Meaning | Example |
| Node | Value and reference to the next one | Song and next |
| Head | First node | Beginning of the playlist |
| Singly linked | Only forwards | next |
| Doubly linked | Both directions | next and prev |
| Dummy node | Auxiliary node before the head | Saves special cases |
| Cycle | A node points back | Endless |

## CODE First example
Reversing a list. Three references are enough: previous, current and next.
```java
public class Main {
    static class Node {
        final int value;
        Node next;
        Node(int value, Node next) { this.value = value; this.next = next; }
    }

    static Node reverse(Node head) {
        Node previous = null;
        Node current = head;
        while (current != null) {
            Node next = current.next;      // remember before it is lost
            current.next = previous;       // turn the arrow round
            previous = current;
            current = next;
        }
        return previous;
    }

    public static void main(String[] args) {
        Node head = reverse(new Node(1, new Node(2, new Node(3, null))));
        for (Node n = head; n != null; n = n.next) System.out.print(n.value + " ");   // 3 2 1
        System.out.println();
    }
}
```

## STEPS Level 2: Working knowledge
Tools for nearly all tasks:
1. A dummy node before the head. Then removing the first element is no special case.
2. Slow and fast pointer: one step and two steps. When the fast one is at the end, the slow one is in the middle.
3. The same two find a cycle: if they meet, there is one.
4. Two pointers with a fixed distance of n: the nth element from the end in one pass.
5. Reverse a part to compare or merge from the back.
6. Draw it. Three boxes with arrows on paper prevent most mistakes.

Check these cases:
7. Empty list, one element, two elements.
8. The element concerned is the first or the last one.
9. After every change: does the last node point to null?

## DIAGRAM Remove a node
Node A -> Node B : next, before
Node B -> Node C : next
Node A -> Node C : next, afterwards
Dummy node -> Node A : before the head

## TEXT Level 3: Advanced
Why is it slow in practice, although inserting is O(1)? Each node is an object of its own with 24 bytes, somewhere in memory. When going through, the processor waits at every step for the next address. An array delivers eight or sixteen values at once. In addition, to insert you must first find the place: O(n). ArrayList moves the rest with a very fast copy of memory and usually wins even in the middle.

Finding the start of a cycle: after the meeting, set one pointer to the head and let both go one step at a time. They meet at the start of the cycle. Reason: the distance from the head to the start is the same as from the meeting point to the start, apart from complete rounds.

Intersection of two lists: when a pointer reaches the end, it continues at the head of the other list. After the length of both, they arrive at the common node at the same time, or both at null.

Recursion over a list needs one stack frame per node. From several thousand nodes, a StackOverflowError threatens. Use a loop.

A doubly linked list allows removing a node in O(1) if you already have it. This, together with a map from key to node, is the LRU cache.

## CODE Production example
A play queue: songs can be removed or moved to the front by their number in constant time. The map finds the node, and the double links allow it to be taken out.
```java
class PlayQueue {
    private static final class Node {
        final long song;
        Node before;
        Node after;
        Node(long song) { this.song = song; }
    }

    private final Map<Long, Node> bySong = new HashMap<>();
    private final Node ring = new Node(-1);        // dummy: after = first, before = last

    PlayQueue() { ring.before = ring.after = ring; }

    void addLast(long song) { insert(song, ring.before, ring); }

    void playNext(long song) { insert(song, ring, ring.after); }

    boolean remove(long song) {
        Node node = bySong.remove(song);
        if (node == null) return false;
        node.before.after = node.after;
        node.after.before = node.before;
        return true;
    }

    OptionalLong pollFirst() {
        if (ring.after == ring) return OptionalLong.empty();
        long song = ring.after.song;
        remove(song);
        return OptionalLong.of(song);
    }

    private void insert(long song, Node before, Node after) {
        if (bySong.containsKey(song)) {
            remove(song);
            if (before.song == song) before = before.before;
            if (after.song == song) after = after.after;
        }
        Node node = new Node(song);
        node.before = before;
        node.after = after;
        before.after = node;
        after.before = node;
        bySong.put(song, node);
    }
}
```

## TABLE This or that
| Need | Use | Reason |
| Read by position | ArrayList | Direct access |
| Add and remove at both ends | ArrayDeque | No nodes, faster |
| Remove any element by key, keep the order | LinkedHashMap | Map and list in one |
| Several threads, queue | ConcurrentLinkedQueue | Works without locks |
| LinkedList | Hardly ever | Others are better |

## TEXT Level 4: Architect
In a review, LinkedList is a reason to ask. Usually ArrayDeque or ArrayList is meant. Even the author of LinkedList has publicly wondered whether anybody uses it.

The idea of links does matter on a larger scale: blocks of a file system, versions of a row in PostgreSQL, entries in a blockchain. Each time the same applies: appending is cheap, looking for something in the middle is expensive, and a lost link separates everything behind it.

An order in a database is sometimes stored as "next element". This makes moving cheap, but reading requires a recursive query. A position number with gaps is mostly the better choice.

## TEXT A design decision
Playlists with up to 10,000 songs can be sorted by dragging. How is the order stored? Option one: a reference to the next song. Option two: positions 1, 2, 3. Option three: positions with gaps, such as 1,000, 2,000.

Option one makes reading and paging difficult. Option two changes up to 10,000 rows for each move. The team chooses option three: moving changes one row, and only when a gap is used up are the numbers of this playlist assigned anew.

## LIST Common mistakes
- Changing next before remembering it. The rest is lost. Store it first.
- Special case of the head forgotten. NullPointerException. Dummy node.
- get(i) in a loop over a LinkedList. Quadratic. Iterator.
- Last node still points somewhere. Cycle. Set it to null.
- Recursion over long lists. StackOverflowError. Loop.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | ArrayList or LinkedList? | Access, memory, in practice ArrayList |
| Working | Reverse a list | Three references, order |
| Advanced | Find the start of a cycle | Two speeds, second phase |
| Architect | Where do linked lists really exist? | LRU, buckets, versions |

## LIST Remember
- Each node only knows the next one.
- Remember first, then change.
- Dummy node saves special cases.
- Slow and fast find middle and cycle.
- In Java nearly always ArrayList or ArrayDeque.

# Questions

## THEORY MEDIUM
Inserting in the middle is O(1) in a linked list and O(n) in an `ArrayList`. Why is `ArrayList` usually faster in practice all the same?
ANSWER: O(1) only applies if you already have the node. Usually it has to be found first, and that is O(n) with jumps through memory. The `ArrayList` calculates the position directly and moves the rest with `System.arraycopy`, a copy of connected memory that handles many bytes at once. In addition, each node needs its own object with references, so more memory and more work for the garbage collector.
WHY: Big-O leaves out constant factors, and here they are large: a jump to an address that is not in the processor cache costs about a hundred times as much as reading the next element of an array.

## THEORY HARD
How do you find out with constant memory whether a linked list contains a cycle, and at which node it starts? Explain why this works.
ANSWER: Two pointers start at the head, one makes one step, the other two. Without a cycle, the fast one reaches the end. With a cycle, both are in it at some point, and the distance shrinks by one per step, so they meet. For the start: set one pointer back to the head and let both make single steps. They meet at the first node of the cycle.
WHY: Let a be the distance from the head to the start and b from there to the meeting point. The slow one has gone a + b, the fast one twice as much. The difference a + b is therefore a multiple of the cycle length. So from the meeting point, a further steps lead exactly to the start. A `HashSet` of the visited nodes would be simpler but needs O(n) memory.

## MULTIPLE_CHOICE MEDIUM
Which structure of the JDK is the best choice for a queue that is only used by one thread, with adding at the back and removing at the front?
OPTIONS:
( ) `LinkedList`
( ) `ArrayList`
( ) `Vector`
(*) `ArrayDeque`
ANSWER: `ArrayDeque` uses a ring in an array. Adding and removing at both ends is O(1), without an object per element.
WHY: `LinkedList` is also O(1) but creates a node for each element. With `ArrayList`, `remove(0)` moves all the others. `ArrayDeque` does not allow `null`, as `poll` uses it for "empty".

## CODING MEDIUM
Remove the nth element from the end of a singly linked list in a single pass, and return the head. `n` is between 1 and the length.
ANSWER: Two pointers with a distance of n, both starting at a dummy node before the head. If the front one is at the last node, the rear one stands directly before the element that is to be removed.
WHY: Without the dummy node, removing the first element would be a special case, since there is no node before it. O(n) time, O(1) memory. If `n` could be larger than the length, the first loop would have to check for `null`.
EXAMPLE:
```java
class ListNode {
    final int value;
    ListNode next;
    ListNode(int value, ListNode next) { this.value = value; this.next = next; }
}

class RemoveFromEnd {
    static ListNode remove(ListNode head, int n) {
        ListNode dummy = new ListNode(0, head);
        ListNode front = dummy;
        ListNode rear = dummy;
        for (int i = 0; i < n; i++) front = front.next;
        while (front.next != null) {
            front = front.next;
            rear = rear.next;
        }
        rear.next = rear.next.next;
        return dummy.next;
    }
}
```

## CODING HARD
Merge two sorted linked lists into one sorted list by changing only the references. With equal values, the element of the first list should come first.
ANSWER: A dummy node as the start and a pointer to the current end. The smaller head is attached each time. At the end, the rest of the list that is not empty is attached in one step. Time O(n + m), memory O(1).
WHY: `<=` ensures that the merging is stable. The recursive version is shorter but needs a stack frame per element and fails with long lists. The same step is the core of merge sort for lists.
EXAMPLE:
```java
class MergeLists {
    static class Node {
        final int value;
        Node next;
        Node(int value, Node next) { this.value = value; this.next = next; }
    }

    static Node merge(Node a, Node b) {
        Node dummy = new Node(0, null);
        Node end = dummy;
        while (a != null && b != null) {
            if (a.value <= b.value) {
                end.next = a;
                a = a.next;
            } else {
                end.next = b;
                b = b.next;
            }
            end = end.next;
        }
        end.next = a != null ? a : b;
        return dummy.next;
    }
}
```

# Subtopic: Stacks and queues

# Lesson

## TEXT Big picture
A stack gives out what was put in last. A queue gives out what was put in first. Both take away possibilities: you cannot reach into the middle. Exactly this makes them useful, since many processes have this order by nature. Undo, nested brackets and the calls of methods are stacks. Orders, printing jobs and messages are queues. Whoever recognises which order a problem has often already has the solution. In addition, there is a less well-known variant, the monotonic stack, which turns a whole class of quadratic tasks into linear ones.

## TEXT Level 1: Basics
Think of a pile of plates and of the till in a supermarket. Plates are taken from the top: the one washed last is used first. At the till, whoever came first is served first.

If you mix them up, it becomes unpleasant: a till that always serves the last one, or a pile of plates from which you pull the lowest one.

## TABLE Key terms
| Term | Meaning | In Java |
| Stack | Last in, first out | ArrayDeque: push, pop, peek |
| Queue | First in, first out | ArrayDeque: offer, poll, peek |
| Deque | Both ends | offerFirst, pollLast |
| Priority queue | Smallest first | PriorityQueue |
| Bounded queue | Has a maximum size | ArrayBlockingQueue |
| Monotonic stack | Values only rise or only fall | Next larger value |

## CODE First example
Checking brackets: every closing one must match the opening one that came last. That is exactly a stack.
```java
public class Main {
    static boolean balanced(String text) {
        Deque<Character> expected = new ArrayDeque<>();
        for (char c : text.toCharArray()) {
            switch (c) {
                case '(' -> expected.push(')');
                case '[' -> expected.push(']');
                case '{' -> expected.push('}');
                case ')', ']', '}' -> {
                    if (expected.isEmpty() || expected.pop() != c) return false;
                }
                default -> { }
            }
        }
        return expected.isEmpty();
    }

    public static void main(String[] args) {
        System.out.println(balanced("play(list[3])") + " " + balanced("(]") + " " + balanced("(("));
    }                                                               // true false false
}
```

## STEPS Level 2: Working knowledge
Choosing:
1. The last one matters first, nested, undo: stack.
2. Order of arrival, level by level: queue.
3. The most important first: PriorityQueue.
4. Several threads: BlockingQueue with a maximum size.

In Java:
5. Use ArrayDeque for both. The old class Stack is synchronized and inherits from Vector.
6. poll and peek return null when empty, remove and element throw an exception. pop also throws one.
7. ArrayDeque does not permit null.
8. Printing or going through an ArrayDeque used as a stack begins with the top element.

Typical tasks:
9. Turn recursion into a loop: a stack of your own.
10. A queue from two stacks: one for in, one for out. Turn over only when the second is empty.
11. Minimum in O(1): store the minimum so far with each element.

## DIAGRAM Which one fits
Order of processing -> Last first : nested, undo
Order of processing -> First first : arrival
Order of processing -> Most important first : rank
Last first -> ArrayDeque push pop : stack
First first -> ArrayDeque offer poll : queue
Most important first -> PriorityQueue : heap

## TEXT Level 3: Advanced
The monotonic stack answers "where is the next larger value?" for all positions in O(n). The stack holds the positions that are still waiting. A new value settles all smaller ones on top and is then put there itself. Each position goes in and out once.

The largest rectangle in a histogram works in the same way: a bar waits until a lower one comes. Then its left and right limits are known.

Evaluating expressions: numbers and operators on stacks, with rank. Or first convert into postfix notation, where brackets are no longer needed.

A queue of two stacks is amortised O(1): each element is moved exactly once.

ArrayDeque is a ring: the start moves instead of the elements. When it is full, it is enlarged. It never becomes smaller again. A queue that had ten million entries once keeps this memory.

Queues between threads need a limit. Without one, a slow consumer leads to memory running out instead of to the producer being slowed down. Executors.newFixedThreadPool uses an unlimited queue.

## CODE Production example
Undo and redo for a playlist editor, with a limited history. A new action deletes what could be redone, as every text editor does.
```java
interface Change {
    void apply();
    void revert();
}

class History {
    private final Deque<Change> done = new ArrayDeque<>();
    private final Deque<Change> undone = new ArrayDeque<>();
    private final int limit;

    History(int limit) {
        if (limit < 1) throw new IllegalArgumentException("limit " + limit);
        this.limit = limit;
    }

    void run(Change change) {
        change.apply();                       // if this throws, nothing is recorded
        done.push(change);
        undone.clear();
        if (done.size() > limit) done.removeLast();
    }

    boolean undo() {
        if (done.isEmpty()) return false;
        Change change = done.peek();
        change.revert();
        undone.push(done.pop());
        return true;
    }

    boolean redo() {
        if (undone.isEmpty()) return false;
        Change change = undone.peek();
        change.apply();
        done.push(undone.pop());
        return true;
    }
}
```

## TABLE This or that
| Class | Strength | Choose when |
| ArrayDeque | Fast, both ends | One thread, stack or queue |
| PriorityQueue | Smallest first | Order by rank |
| ArrayBlockingQueue | Limit, waits | Producer and consumer |
| LinkedBlockingQueue | Two locks | With a stated maximum size |
| Message broker | Survives a restart | Between services |

## TEXT Level 4: Architect
A queue in front of a slow part smooths out peaks. It does not solve permanent overload: if more arrives than is processed, it grows without end, and the waiting time with it. So always decide on three things: how long may it become, what happens when it is full, and who notices.

For requests that somebody is waiting for, a short queue is better than a long one. An answer after 40 seconds helps nobody; the browser has given up, and the work is still done. Refusing at once is more honest.

Under overload, last in first out can even be better: the newest requests still have somebody waiting for them.

## TEXT A design decision
Uploaded songs are converted, which takes a minute each. Option one: a queue in memory with a thread pool. Option two: a table with tasks in the database. Option three: a message broker.

With option one, everything waiting is lost at a restart. The team chooses option two, since there are only 2,000 songs per day. It shows the state of each song at the same time. The page displays the length of the queue, and an alarm goes off if the oldest entry waits for more than an hour.

## LIST Common mistakes
- Class Stack. Old and synchronized. ArrayDeque.
- pop on an empty stack. NoSuchElementException. isEmpty or poll.
- Queue without a limit between threads. Memory runs out. Maximum size.
- remove(0) of an ArrayList as a queue. O(n) each. ArrayDeque.
- Deep recursion. StackOverflowError. Own stack.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Stack or queue? | Last first, first first, examples |
| Working | Queue from two stacks? | Turn over, amortised O(1) |
| Advanced | Next larger element in O(n)? | Monotonic stack |
| Architect | What if the queue keeps growing? | Limit, refuse, alarm |

## LIST Remember
- Nested means stack.
- Order of arrival means queue.
- ArrayDeque for both.
- Monotonic stack for "next larger".
- Each queue needs a limit.

# Questions

## THEORY MEDIUM
How do you build a queue from two stacks, and why is removing amortised O(1), although all elements are sometimes moved?
ANSWER: One stack takes in new elements, the other gives them out. When removing, the out stack is used. Only when it is empty are all elements of the in stack moved over, which reverses their order. Each element is therefore pushed twice and popped twice in its life, no more. Over n operations, that is O(n), thus O(1) on average.
WHY: Important: only move when the out stack is empty, otherwise the order is destroyed. A single call can still take O(n), which matters if each one has a time limit. This construction is popular in functional languages, where lists only change at the front.

## MULTIPLE_CHOICE HARD
`ArrayDeque<Integer> d` is empty. After `d.push(1); d.offer(2); d.push(3); d.offerFirst(4);`, which order do you get from repeated calls of `d.poll()`?
OPTIONS:
( ) 1, 2, 3, 4
( ) 4, 3, 2, 1
( ) 2, 1, 3, 4
(*) 4, 3, 1, 2
ANSWER: `push` and `offerFirst` add at the front, `offer` at the back. After the four steps, the content is 4, 3, 1, 2, and `poll` takes from the front.
WHY: A `Deque` is both at once. Stack methods work at the front, queue methods add at the back and take from the front. Whoever mixes `push` and `offer` in one variable should be sure that this is intended.

## CODE_OUTPUT MEDIUM
What is printed?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        int[] a = {3, 1, 2, 5, 4};
        int[] next = new int[a.length];
        Arrays.fill(next, -1);
        Deque<Integer> waiting = new ArrayDeque<>();
        for (int i = 0; i < a.length; i++) {
            while (!waiting.isEmpty() && a[waiting.peek()] < a[i]) next[waiting.pop()] = a[i];
            waiting.push(i);
        }
        System.out.println(Arrays.toString(next) + " " + waiting);
    }
}
```
ANSWER: `[5, 2, 5, -1, -1] [4, 3]`. For each value, the next larger one to the right is determined. The 1 is settled by the 2, the 2 and the 3 by the 5. For 5 and 4, no larger one follows. Their positions remain on the stack, the top one first.
WHY: Values on the stack fall from bottom to top. This is why a new value only has to look at the top. Each position goes in and out at most once, so the whole is O(n) in spite of the inner loop.

## CODING MEDIUM
Write a stack for `int` values that provides `push`, `pop`, `top` and `min` in O(1). `min` returns the smallest value that is currently in it.
ANSWER: With each value, also store the minimum up to that point. When taking it off, the previous minimum is automatically valid again.
WHY: A single variable for the minimum is not enough: after the removal of the smallest value, one would not know the second smallest. With a second stack that only contains new minima, one saves memory, but equal values must then be stored too.
EXAMPLE:
```java
class MinStack {
    private record Entry(int value, int min) {}

    private final Deque<Entry> entries = new ArrayDeque<>();

    void push(int value) {
        int min = entries.isEmpty() ? value : Math.min(value, entries.peek().min());
        entries.push(new Entry(value, min));
    }

    int pop() { return entries.pop().value(); }

    int top() { return entries.element().value(); }

    int min() { return entries.element().min(); }
}
```

## CODING HARD
Given the heights of bars of width 1. Return the area of the largest rectangle that fits into the histogram. The solution should be O(n).
ANSWER: A stack with positions whose heights increase. If a lower bar comes, the higher ones on the stack are finished: the right limit is the current position, the left one is the position below on the stack. At the end, a bar with height 0 clears everything.
WHY: For each bar, the question is: how far can it extend to the left and right without a lower one in between? The stack answers both at the moment when the bar is taken off. The area is calculated as `long`, since height times width can exceed `int`.
EXAMPLE:
```java
class Histogram {
    static long largest(int[] heights) {
        Deque<Integer> open = new ArrayDeque<>();
        long best = 0;
        for (int i = 0; i <= heights.length; i++) {
            int height = i == heights.length ? 0 : heights[i];
            while (!open.isEmpty() && heights[open.peek()] >= height) {
                int top = heights[open.pop()];
                int left = open.isEmpty() ? 0 : open.peek() + 1;
                best = Math.max(best, (long) top * (i - left));
            }
            open.push(i);
        }
        return best;
    }
}
```

# Subtopic: Hashing

# Lesson

## TEXT Big picture
How do you find one of ten million songs in a single step? You calculate from the key where it must lie. This is hashing: a function turns any key into a number, and the number is the address. It is the most useful idea in daily programming, as it removes the inner loop: "Have I seen this before?" is answered at once. HashMap and HashSet are built on it, as are caches, indexes and distributing data over servers. This lesson explains how it works inside, why keys must not change, and what to do when two keys want the same place.

## TEXT Level 1: Basics
Think of a cloakroom with 100 hooks. Instead of hanging the coats up anywhere, you take the last two digits of the telephone number as the number of the hook. When you return, you do not look for it but go straight to hook 42.

If two people have the same final digits, their coats hang on the same hook. Then you have to look at two coats, still not at a hundred. If you change your telephone number in the meantime, you will never find your coat again.

## TABLE Key terms
| Term | Meaning | Example |
| Hash value | Number calculated from the key | "abc".hashCode() |
| Bucket | Place in the table | Hash value modulo size |
| Collision | Two keys, one bucket | "Aa" and "BB" |
| Load factor | How full before enlarging | 0.75 |
| Rehash | Distribute over a larger table | Double the size |
| Chaining | List or tree per bucket | HashMap in Java |

## CODE First example
Two numbers with a given sum in an unsorted array: for each number, ask whether the missing one was already there.
```java
public class Main {
    static int[] twoSum(int[] numbers, int target) {
        Map<Integer, Integer> positionOf = new HashMap<>();
        for (int i = 0; i < numbers.length; i++) {
            Integer other = positionOf.get(target - numbers[i]);
            if (other != null) return new int[] {other, i};
            positionOf.put(numbers[i], i);
        }
        return new int[0];
    }

    public static void main(String[] args) {
        System.out.println(Arrays.toString(twoSum(new int[] {8, 3, 5, 3}, 6)));   // [1, 3]
        System.out.println("Aa".hashCode() == "BB".hashCode());                   // true
    }
}
```

## STEPS Level 2: Working knowledge
What a map or a set is good for:
1. Have I seen this before? Set.
2. How often? Map with merge(key, 1, Integer::sum).
3. Group: computeIfAbsent(key, k -> new ArrayList<>()).add(value).
4. Find the partner: look for target minus value.
5. Remember results: memoization.

For keys of your own:
6. equals and hashCode always together. Equal objects must have equal hash values.
7. Unchangeable keys. Records fulfil both.
8. For the normal form: which things are to be equal? For words from the same letters, the sorted letters are the key.

And to know:
9. No order. TreeMap for sorted, LinkedHashMap for insertion order.
10. If the size is known, HashMap.newHashMap(n) saves enlarging.

## DIAGRAM The way to the bucket
Key -> hashCode : a number
hashCode -> Mix the bits : upper into lower
Mix the bits -> Bucket number : table size
Bucket number -> Compare with equals : entries there
Compare with equals -> Value found : equal
Compare with equals -> null : none equal

## TEXT Level 3: Advanced
The table in Java always has a power of two as its size. The bucket is then a simple AND with size minus one, so only the lowest bits count. Therefore HashMap first mixes the upper 16 bits into the lower ones.

If a bucket holds more than eight entries and the table has at least 64 places, the list becomes a tree. Then a search in this bucket is O(log n) if the keys are comparable. This limits the damage of an attack in which somebody sends thousands of keys with the same hash value.

Instead of chaining, there is open addressing: if the place is occupied, the next one is taken. This is compact and fast in the cache, but deleting is tricky, and it becomes slow when the table is nearly full. IdentityHashMap works like this.

A rolling hash calculates the hash value of the next section of a text from the previous one in O(1). This is how Rabin-Karp searches for a pattern. With equal hash values, the text must be compared, as they can be equal by chance.

hashCode is not suitable for security. It can be reversed and collisions are easy to construct. For passwords there are bcrypt and Argon2, for checksums SHA-256.

When distributing over servers with hash modulo number, nearly all keys move when one server is added. Consistent hashing moves only a small part.

## CODE Production example
Finding duplicate songs: the same title in different spellings. The normal form is the key. It decides what counts as equal.
```java
record Song(long id, String artist, String title, int seconds) {}

class DuplicateSongs {
    private record Key(String artist, String title) {}

    static List<List<Song>> find(Collection<Song> songs) {
        Map<Key, List<Song>> groups = new LinkedHashMap<>();
        for (Song song : songs) {
            Key key = new Key(normal(song.artist()), normal(song.title()));
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(song);
        }
        return groups.values().stream().filter(group -> group.size() > 1).toList();
    }

    /** "Déjà  Vu (Live)" and "deja vu" become the same. */
    static String normal(String text) {
        String withoutBrackets = text.replaceAll("\\([^)]*\\)", " ");
        String plain = java.text.Normalizer
                .normalize(withoutBrackets, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");                       // remove accents
        return plain.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
    }
}
```

## TABLE This or that
| Structure | Search | Choose when |
| HashMap | O(1) on average | Look up by key |
| TreeMap | O(log n) | Ranges, next larger key |
| LinkedHashMap | O(1) on average | Order of insertion or use |
| EnumMap | O(1), array | Keys are an enum |
| Array | O(1) | Small, dense numbers |
| Bloom filter | O(1), can err | Huge amounts, "certainly not" |

## TEXT Level 4: Architect
Hashing distributes. Partitions in Kafka, shards of a database and nodes of a cache are nothing but buckets on several computers. The same questions return: is the distribution even? What happens when it is enlarged? And what if one key is far more popular than all the others? A single star with half of all plays burdens one server, however good the function is.

A hash index in a database can only answer "equal". For "from to" and sorting, one needs the tree. This is why the B-tree is the default.

Whoever keeps large maps in memory should calculate the size: entries times about 100 bytes.

## TEXT A design decision
Plays are to be distributed over 16 partitions. Option one: by song. Option two: by listener. Option three: at random.

By song, a hit overloads one partition. At random, plays of one listener are processed in a different order. The team chooses option two: no listener is so active that it matters, and the order for each one is kept. The numbers per song are added up in a second step.

## LIST Common mistakes
- equals without hashCode. Entry is not found again. Both, or a record.
- Changing a key after insertion. It is lost. Unchangeable keys.
- Relying on the order of a HashMap. It changes with the size. Other class.
- hashCode for passwords. Insecure. bcrypt, Argon2.
- Negative hash value modulo. Negative index. Math.floorMod.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How does a HashMap find a value? | hashCode, bucket, equals |
| Working | What happens with a collision? | List, then tree, equals decides |
| Advanced | Why powers of two? | AND instead of division, mixing |
| Architect | How do you distribute over servers? | Consistent hashing, popular keys |

## LIST Remember
- Calculate the place instead of searching.
- equals and hashCode belong together.
- Keys do not change.
- Choose the normal form as the key.
- A collision is normal, not an error.

# Questions

## THEORY MEDIUM
Two objects have the same hash value. Are they equal? Two objects are equal according to `equals`. Do they have the same hash value? What happens in a `HashMap` if this is violated?
ANSWER: Equal hash values do not mean equal objects: there are more possible keys than `int` values, so collisions are unavoidable. The reverse must hold: equal objects must have equal hash values. If a class only overrides `equals`, two equal keys usually land in different buckets. `get` then does not find the entry, and `put` creates a second one.
WHY: The map first asks for the hash value and only compares with `equals` within the bucket. The error is treacherous, since it depends on chance: if both land in the same bucket, the map still compares the complete hash value first and does not find it either.

## THEORY HARD
What is consistent hashing, and which problem of `hash(key) % numberOfServers` does it solve?
ANSWER: With modulo, the server changes for nearly every key as soon as the number changes: with a step from 10 to 11 servers, about 91 percent. A cache would then be practically empty. With consistent hashing, servers and keys lie on a ring of hash values. A key belongs to the next server clockwise. If a server is added, it only takes over keys from its neighbour, on average 1/11 of all.
WHY: So that the shares are even, each server is placed on the ring at many points, called virtual nodes. When one fails, its load is then spread over all the others instead of falling on a single neighbour. Popular single keys remain a problem and must be treated separately.

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.*;

public class Main {
    static class Tag {
        String name;
        Tag(String name) { this.name = name; }
        @Override public boolean equals(Object o) { return o instanceof Tag t && t.name.equals(name); }
        @Override public int hashCode() { return name.hashCode(); }
    }

    public static void main(String[] args) {
        Set<Tag> tags = new HashSet<>();
        Tag tag = new Tag("rock");
        tags.add(tag);
        tag.name = "jazz";
        System.out.println(tags.contains(tag) + " " + tags.contains(new Tag("rock")));
        tags.add(tag);
        System.out.println(tags.size());
        tag.name = "rock";
        System.out.println(tags.contains(tag));
    }
}
```
ANSWER: `false false`, `2`, `true`. After the change, the set looks for "jazz" in a different place than the one where the object lies. A new "rock" has the right place, but there `equals` compares with an object that is now called "jazz". So the same object is added a second time. After the name is changed back, it is found again.
WHY: A set that contains the same object twice contradicts its own promise. In practice, the entry can neither be found nor removed and remains in memory. So keys must not change.

## CODING MEDIUM
Group a list of words so that words consisting of the same letters are together, for example "listen" and "silent". The groups should appear in the order of their first word.
ANSWER: The key is the word with sorted letters. All words with the same key belong together. A `LinkedHashMap` keeps the order. Time O(n · k log k) for n words with length k.
WHY: Comparing all pairs would be O(n²). With only small letters, the numbers of the 26 letters could be the key, which saves the sorting. A `char[]` or `int[]` itself is not suitable as a key, since arrays compare by identity.
EXAMPLE:
```java
class WordGroups {
    static List<List<String>> group(List<String> words) {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (String word : words) {
            char[] letters = word.toCharArray();
            Arrays.sort(letters);
            groups.computeIfAbsent(new String(letters), key -> new ArrayList<>()).add(word);
        }
        return List.copyOf(groups.values());
    }
}
```

## SCENARIO HARD
A service keeps an `HashMap<UserKey, Session>`. Its memory grows for days, although sessions are removed on logging out. `UserKey` is a class with the fields `id` and `lastSeen`, and an IDE generated `equals` and `hashCode` from both. What is wrong, and how do you correct it?
ANSWER: `lastSeen` changes with each request and belongs to the hash value. After a change, the map looks for the entry in a different bucket. `remove` finds nothing and returns `null`, and `put` creates a second entry. The old ones remain for ever.
- Prove it: compare the size of the map with the number of users logged in, and look at a heap dump for several entries with the same `id`.
- Correct the key: only `id`, best as a record `UserKey(long id)`, and `lastSeen` belongs to the session.
- Check the result of `remove`, and log if nothing was found.
- Sessions of users who never log out need an expiry in any case. A cache with a time limit such as Caffeine is suitable.
- With several threads, `HashMap` is wrong anyway: `ConcurrentHashMap`.
- A test: change the state, then remove.
WHY: Generated methods use all fields by default. The decision which fields make up the identity is a matter of the business and cannot be made by a tool.
