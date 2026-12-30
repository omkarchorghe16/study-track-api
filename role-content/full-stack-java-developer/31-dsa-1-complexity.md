# Topic: Data Structures and Algorithms

# Lesson

## TEXT Big picture
A search that takes 5 milliseconds with a thousand songs can take minutes with ten million. The computer is not to blame, the method is. Data structures decide how data is arranged, algorithms how it is worked through, and together they decide whether a program still works when it becomes successful. In daily work you rarely write a sorting algorithm yourself. But you choose between ArrayList, HashMap and TreeMap several times a day, and you recognise the loop that will bring the service down in a year. And in interviews, this topic is asked more than any other.

## TEXT Level 1: Basics
Think of a record shop. If the records are lying in a heap, you look at each one. If they are sorted by name, you open the box in the middle and know which half is right. If there is a card with the shelf number for every title, you go straight there.

Heap, sorted box and card index contain the same records. Only the arrangement differs, and with it the effort for searching, adding and removing. Our example in this topic is a music service with songs, playlists and listeners.

## TABLE Key terms
| Term | Meaning | In the music service |
| Data structure | Arrangement of data | Playlist as a list |
| Algorithm | Steps to a solution | Find the shortest route |
| Complexity | How effort grows with size | Twice the songs, twice the time |
| Trade-off | Better here, worse there | Index costs memory |
| Pattern | Form of solution that recurs | Sliding window |
| Invariant | What always holds in a loop | Everything on the left is sorted |

## STEPS Level 2: Working knowledge
How to approach a problem, at work and in an interview:
1. Repeat the task in your own words and ask about limits: how many entries, are there duplicates, can it be empty?
2. Work through a small example by hand.
3. State the simplest solution and its complexity, even if it is slow.
4. Look for the repeated work in it. What is calculated twice?
5. Choose a structure or a pattern that avoids this.
6. Write the code and explain the invariant.
7. Test with empty, one element, duplicates and very large values.

Hints for the pattern:
8. Sorted data: binary search or two pointers.
9. Connected section of an array: sliding window or prefix sums.
10. "All combinations": backtracking. "Best value" with overlapping parts: dynamic programming.
11. Connections and routes: graph.

## DIAGRAM From the question to the structure
What do you do most -> Look up by key : HashMap
What do you do most -> Read by position : ArrayList
What do you do most -> Need the order : TreeMap
What do you do most -> Take the smallest : PriorityQueue
What do you do most -> Both ends : ArrayDeque
What do you do most -> Follow connections : Graph

## TEXT Level 3: Advanced
Complexity describes growth, not speed. Two solutions with the same class can differ by a factor of fifty, because one reads memory in order and the other jumps. An ArrayList beats a LinkedList nearly always, even for tasks in which the textbook favours the list.

The size of the input tells you which class is still possible. As a rule of thumb, a computer manages about a hundred million simple steps per second. With a hundred thousand entries, a quadratic solution needs ten billion steps: too slow. With n log n it is under two million.

Average and worst case are different promises. A HashMap is fast on average. If somebody chooses the keys on purpose so that they collide, it becomes slower. This matters as soon as data comes from outside.

Most tasks can be reduced to a few patterns. It is more useful to have understood fifteen problems thoroughly than to have seen three hundred.

## CODE Production example
The same question answered in two ways: which songs of a playlist are blocked? The first looks through the whole list for each song, the second builds a set once.
```java
record Song(long id, String title) {}

class BlockedSongs {
    /** Playlist times blocked songs: with 10,000 each, 100 million comparisons. */
    static List<Song> slow(List<Song> playlist, List<Long> blocked) {
        return playlist.stream()
                .filter(song -> blocked.contains(song.id()))
                .toList();
    }

    /** Playlist plus blocked songs: 20,000 steps. */
    static List<Song> fast(List<Song> playlist, List<Long> blocked) {
        Set<Long> lookup = new HashSet<>(blocked);
        return playlist.stream()
                .filter(song -> lookup.contains(song.id()))
                .toList();
    }
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Will this still work with a million rows? | Complexity analysis |
| How do I avoid a loop in a loop? | Hashing, Two pointers, Sliding window |
| How do I find something in sorted data? | Binary search |
| How do I get the ten most played? | Heaps |
| In which order do tasks run? | Topological sort |
| What is the shortest route? | Shortest path |
| How do I keep the last results? | Cache data structures |

## TEXT Level 4: Architect
In a system with a database, most algorithms run there. An index is a search tree, a join is a hash table or a merge of sorted data, and "order by with limit" uses a heap. Whoever knows the structures understands an execution plan.

Use the finished classes of the JDK. A hash table of your own belongs in an interview, not in a service. Your task is the choice and the proof that it holds with the expected growth.

Clarity comes before cleverness. For a list that never has more than fifty entries, the simple loop is right. Write down this assumption so that somebody notices when it no longer holds.

## TEXT A design decision
The page "similar listeners" compares every listener with every other. With 2,000 test users it takes a second. Option one: a faster server. Option two: compare only listeners who share a rare song, with a map from song to listeners. Option three: calculate at night.

With 200,000 users, the first solution needs ten thousand times as long, so neither a server nor a night is enough. The team chooses option two and calculates it at night on top.

## LIST Common mistakes
- contains on a list within a loop. Quadratic. HashSet.
- Testing only with ten entries. Growth stays hidden. Test with the expected size.
- Optimising without measuring. Wrong place. Measure first.
- Learning solutions by heart. Fails with a small change. Understand the pattern.
- Coding immediately in the interview. Wrong task solved. Ask and give an example first.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | List, set or map? | Position, unique, look up by key |
| Working | How can this loop be faster? | Repeated work, structure |
| Advanced | Why is ArrayList mostly faster? | Memory in one piece |
| Architect | Where should this calculation run? | Database, amount of data, growth |

## LIST Remember
- The arrangement decides the effort.
- Think in growth, not in seconds.
- Name the simple solution first.
- Look for repeated work.
- Understand few patterns thoroughly.

# Subtopic: Complexity analysis

# Lesson

## TEXT Big picture
Before you write a program, you can say whether it will cope with a million entries. For this you do not measure seconds but count how the number of steps grows with the input. This is complexity analysis. It is rough on purpose: constant factors are left out, only growth counts. That makes it independent of the computer and the language. It has two sides, time and memory, and often you can trade one for the other. This group explains the notation, how to read it off code, and how to choose between time and memory.

## TEXT Level 1: Basics
Think of sending out invitations. If you phone each guest, 100 guests need 100 calls: twice the guests, twice the work. If every guest is to be introduced to every other, 100 guests need nearly 5,000 introductions: twice the guests, four times the work. If one letter is enough for all, the number does not matter.

It is not about how long a call takes. It is about what happens when the party gets bigger.

## TABLE Key terms
| Term | Meaning | Example |
| n | Size of the input | Number of songs |
| Time complexity | Growth of the steps | O(n) |
| Space complexity | Growth of additional memory | A set with n entries |
| Worst case | Most unfavourable input | Song is not there |
| Average case | Typical input | HashMap: O(1) |
| Amortised | Average over many calls | ArrayList.add |

## CODE First example
Counting instead of timing. The number of steps shows the growth: doubling n doubles the first and quadruples the second.
```java
public class Main {
    static long eachOnce(int n) {
        long steps = 0;
        for (int i = 0; i < n; i++) steps++;
        return steps;
    }

    static long eachPair(int n) {
        long steps = 0;
        for (int i = 0; i < n; i++)
            for (int j = i + 1; j < n; j++) steps++;
        return steps;
    }

    public static void main(String[] args) {
        System.out.println(eachOnce(1_000) + " " + eachPair(1_000));   // 1000 499500
        System.out.println(eachOnce(2_000) + " " + eachPair(2_000));   // 2000 1999000
    }
}
```

## STEPS Level 2: Working knowledge
How to analyse a method:
1. Name the sizes. Often there are two, such as songs n and listeners m.
2. Look at the loops. One after the other is added, nested is multiplied.
3. Look into the calls. contains on a list is a loop too.
4. Keep only the term that grows fastest, and drop factors.
5. Do the same for memory: which collections grow with the input?
6. Say which case you mean: worst, average or amortised.
7. Insert the expected size and estimate: is it under a hundred million steps?

## DIAGRAM From the code to a decision
Code -> Count loops : how often
Code -> Count collections : how much
Count loops -> Time class : largest term
Count collections -> Memory class : largest term
Time class -> Insert real n : estimate
Memory class -> Insert real n : estimate
Insert real n -> Decision : good enough or not

## TEXT Level 3: Advanced
Amortised means: some calls are expensive but so rare that the average remains small. ArrayList.add usually writes into a free place. When the array is full, everything is copied into a larger one. As it grows by half each time, the total for n additions is proportional to n. With a fixed enlargement of ten places, it would be quadratic.

For a single request, amortised can still be too slow. The one user whose call triggers the copying waits longer. In real-time systems, the worst case counts.

Recursion needs memory too, even without a collection: each open call lies on the stack. A recursion over a list of 100,000 elements therefore ends with a StackOverflowError with the default settings, although it uses "no memory".

Constant factors are left out in theory, but not in practice. With small n, the simple method with a worse class often wins. The sorting of the JDK uses insertion sort for small sections for this reason.

## CODE Production example
An estimate as a safeguard: a method that compares pairs refuses inputs for which it was not made, instead of blocking the service for minutes.
```java
record Listener(long id, Set<Long> songs) {}
record Pair(long first, long second, int shared) {}

class SimilarListeners {
    private static final int MAX_LISTENERS = 2_000;       // about two million pairs

    static List<Pair> atLeast(int minShared, List<Listener> listeners) {
        if (listeners.size() > MAX_LISTENERS) {
            throw new IllegalArgumentException(listeners.size()
                    + " listeners: use the nightly calculation");
        }
        List<Pair> result = new ArrayList<>();
        for (int i = 0; i < listeners.size(); i++) {
            for (int j = i + 1; j < listeners.size(); j++) {
                int shared = shared(listeners.get(i).songs(), listeners.get(j).songs());
                if (shared >= minShared) {
                    result.add(new Pair(listeners.get(i).id(), listeners.get(j).id(), shared));
                }
            }
        }
        return result;
    }

    static int shared(Set<Long> a, Set<Long> b) {
        Set<Long> small = a.size() <= b.size() ? a : b;   // walk through the smaller one
        Set<Long> large = small == a ? b : a;
        int count = 0;
        for (Long song : small) if (large.contains(song)) count++;
        return count;
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| What does O(n log n) mean? | Big-O notation |
| How do I read it off code? | Big-O notation |
| Is a cache worth its memory? | Space vs time trade-offs |
| Calculate beforehand or on demand? | Space vs time trade-offs |

## TEXT Level 4: Architect
In a distributed system, steps are not all equal. A comparison in memory takes about a nanosecond, a query over the network about a million times as long. So count the expensive steps separately: how many queries, how many calls to other services? A loop with one query per element is harmless as O(n) in theory and in practice the most frequent cause of slow pages.

Write the expected sizes into the design: today, in one year, at worst. A decision without numbers cannot be checked later.

## TEXT A design decision
An export goes through all listeners and loads the playlists for each one singly. Option one: leave it, it is O(n). Option two: load in portions of 500. Option three: one query with a join.

With 100,000 listeners and 2 milliseconds per query, option one takes over three minutes. The team chooses option two: 200 queries instead of 100,000, and memory remains limited, unlike with option three.

## LIST Common mistakes
- Overlooking hidden loops. contains, remove, string concatenation. Know the calls.
- Only looking at time. Memory runs out. Always name both.
- Forgetting the second size. n and m are different. Name both.
- Mixing up average and worst case. HashMap is O(1) on average only. Say which.
- Ignoring recursion depth. StackOverflowError. Loop or own stack.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is complexity? | Growth, not seconds |
| Working | Nested or consecutive loops? | Multiply, add |
| Advanced | What does amortised mean? | Average over many calls |
| Architect | What do you count in a service? | Queries and network calls |

## LIST Remember
- Count steps, do not time them.
- Nested multiplies, consecutive adds.
- Name time and memory.
- State which case is meant.
- Insert the real numbers.

# Subtopic: Complexity analysis › Big-O notation

# Lesson

## TEXT Big picture
"This is quadratic" says more in three words than a page of measurements. Big-O is the common language in which developers talk about growth. It gives an upper limit: from a certain size on, the effort is at most a constant times this function. There are only about seven classes that you meet in daily work, and between them lie worlds. Whoever can assign code to a class at a glance recognises problems while reading a review. This lesson shows the classes, the rules for calculating and the cases in which the first impression is wrong.

## TEXT Level 1: Basics
Think of looking for a page in a book of 1,000 pages. If you know the number, you open it: one step. If you always halve, you need about ten. If you leaf through, up to 1,000. If you compare every page with every other, a million.

If the book gets twice as thick: still one, eleven, 2,000, four million. That is the difference that the notation describes.

## TABLE Key terms
| Class | Name | Steps for n = 1,000 | Example |
| O(1) | Constant | 1 | Array by index |
| O(log n) | Logarithmic | 10 | Binary search |
| O(n) | Linear | 1,000 | Search in a list |
| O(n log n) | Nearly linear | 10,000 | Sorting |
| O(n²) | Quadratic | 1,000,000 | All pairs |
| O(2ⁿ) | Exponential | Far too many | All subsets |

## CODE First example
Halving means a logarithm. A million needs only 20 steps, a billion 30.
```java
public class Main {
    static int halvings(int n) {
        int steps = 0;
        while (n > 1) {
            n = (n + 1) / 2;
            steps++;
        }
        return steps;
    }

    public static void main(String[] args) {
        System.out.println(halvings(1_000));            // 10
        System.out.println(halvings(1_000_000));        // 20
        System.out.println(halvings(1_000_000_000));    // 30
    }
}
```

## STEPS Level 2: Working knowledge
Rules for calculating:
1. Drop constants: 3n + 100 is O(n).
2. Keep the largest term: n² + n log n is O(n²).
3. One after the other: add. O(n) and then O(m) is O(n + m).
4. Nested: multiply. A loop over n with one over m within is O(n · m).
5. Halving or doubling each time: a logarithm.
6. A loop with a halving in it: O(n log n).
7. Recursion: number of calls times work per call.

Typical costs in Java:
8. ArrayList: get O(1), add at the end O(1) amortised, add at the front O(n), contains O(n).
9. HashMap: get and put O(1) on average.
10. TreeMap: everything O(log n). PriorityQueue: add and poll O(log n), peek O(1).

## DIAGRAM Classes from fast to slow
O(1) -> O(log n) : slower
O(log n) -> O(n) : slower
O(n) -> O(n log n) : slower
O(n log n) -> O(n²) : usually the limit
O(n²) -> O(2ⁿ) : only tiny inputs

## TEXT Level 3: Advanced
Two nested loops are not always quadratic. If the inner pointer never goes back, as with a sliding window, it moves n steps in total, and the whole is O(n). Count how often the innermost line runs altogether, not how deeply it is nested.

Conversely, a single loop can be quadratic. text += part copies the whole text each time: 1 + 2 + ... + n characters. list.remove(0) moves all other elements each time.

A loop whose inner part runs n, n/2, n/4, ... times is O(n) altogether, as the sum stays below 2n. A loop over i with an inner step size of i, as in the sieve of Eratosthenes, is about n log n.

Big-O is an upper limit. Omega is a lower one, and Theta says both at once. In everyday language, people say O and mean Theta. In an interview, it is good to know the difference: linear search is also O(n²), just not a useful statement.

The base of the logarithm does not matter, as it only changes a constant factor.

With recursion, draw the tree. Two calls with half the size and linear work per level give log n levels with n steps each: O(n log n). Two calls with n - 1 give 2ⁿ.

## CODE Production example
The same report, first with a hidden quadratic part, then linear. Both look equally harmless in a review.
```java
record Play(String listener, String song) {}

class PlayReport {
    /** Looks linear, but contains and += are loops themselves. */
    static String slow(List<Play> plays) {
        List<String> seen = new ArrayList<>();
        String text = "";
        for (Play play : plays) {
            if (!seen.contains(play.song())) {
                seen.add(play.song());
                text += play.song() + "\n";
            }
        }
        return text;
    }

    /** Set for the question, StringBuilder for the text: O(n). */
    static String fast(List<Play> plays) {
        Set<String> seen = new HashSet<>();
        StringBuilder text = new StringBuilder();
        for (Play play : plays) {
            if (seen.add(play.song())) {
                text.append(play.song()).append('\n');
            }
        }
        return text.toString();
    }
}
```

## TABLE This or that
| Size of n | Class that is still possible | Typical approach |
| Up to 20 | O(2ⁿ) | Try everything |
| Up to 5,000 | O(n²) | All pairs |
| Up to a million | O(n log n) | Sort, heap |
| Up to 100 million | O(n) | One pass |
| Any | O(log n), O(1) | Index, calculation |

## TEXT Level 4: Architect
In reviews, two questions are enough: how large can this list become, and what is done per element? A nested loop over the days of a week is fine, one over all customers is not.

Do not demand the best class everywhere. A linear search in thirty entries is faster than a hash table and easier to read. What matters is that the limit on the size is certain and not just true today.

For important methods, a test with double the input is a cheap protection: if the number of steps quadruples, somebody has introduced a loop. Count steps for this, since times in a build vary.

## TEXT A design decision
An import checks for each of 50,000 new songs whether the title already exists. Option one: a linear search in the list. Option two: sort and use binary search. Option three: a HashSet.

Option one needs up to 2.5 billion comparisons. Options two and three both take well under a second. The team chooses option three, as it is shorter and new titles can be added directly.

## LIST Common mistakes
- "Two loops, so quadratic". Not always. Count the total runs.
- += with text in a loop. Quadratic. StringBuilder.
- remove(0) on an ArrayList. Moves everything. ArrayDeque.
- Naming only n although there are two sizes. Wrong statement. n and m.
- Confusing O(1) with fast. It only means independent of n. Measure if it counts.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Order the classes | 1, log n, n, n log n, n², 2ⁿ |
| Working | What does contains cost? | List n, set 1 on average |
| Advanced | When are nested loops linear? | Inner pointer never goes back |
| Architect | What do you look for in a review? | Size of the list, cost per element |

## LIST Remember
- Largest term, no constants.
- Halving gives a logarithm.
- Know the costs of the collections.
- Count the innermost line in total.
- The size of n limits the class.

# Questions

## THEORY MEDIUM
What is the complexity of `list.contains(x)`, `set.contains(x)` and `treeSet.contains(x)`? In which case is the statement for `HashSet` not correct?
ANSWER: For a list O(n), as each element is compared. For a `HashSet` O(1) on average, since the hash value leads directly to the bucket. For a `TreeSet` O(log n), as the search tree halves with each step. With `HashSet`, this only applies if the hash values are well distributed. If many keys land in the same bucket, more comparisons are needed.
WHY: Since Java 8, a bucket with many entries becomes a tree. If the keys are comparable, the worst case is then O(log n) instead of O(n). Computing the hash value also costs: for a text it is proportional to its length.

## THEORY HARD
Why is `ArrayList.add` amortised O(1), although it sometimes copies the whole array? What would happen if the array grew by 10 places each time?
ANSWER: When it is full, the array grows by half of its size. The copying costs n steps but only becomes necessary again after about n/2 further additions. Spread over these, each addition bears a constant share. With a fixed growth of 10 places, everything would be copied after every ten additions: 10 + 20 + 30 + ... + n steps, thus O(n²) altogether and O(n) per call.
WHY: What counts is the growth by a factor, not its size. A factor of 2 copies less often but wastes more memory. If the final size is known, `new ArrayList<>(size)` avoids copying altogether.

## MULTIPLE_CHOICE HARD
What is the time complexity of this method in relation to `n`?
```java
static long work(int n) {
    long steps = 0;
    for (int size = n; size > 0; size /= 2) {
        for (int i = 0; i < size; i++) {
            steps++;
        }
    }
    return steps;
}
```
OPTIONS:
( ) O(n log n)
( ) O(log n)
( ) O(n²)
(*) O(n)
ANSWER: The inner loop runs n, then n/2, n/4 and so on. The sum n + n/2 + n/4 + ... stays below 2n, so it is linear.
WHY: O(n log n) seems right, as the outer loop runs log n times. But this would only be correct if the inner one always made n steps. Always add up the total number of runs of the innermost line.

## CODE_OUTPUT MEDIUM
What is printed? What is the complexity of each of the two methods?
```java
public class Main {
    static int first(int n) {
        int steps = 0;
        for (int i = 1; i < n; i *= 2) steps++;
        return steps;
    }

    static int second(int n) {
        int steps = 0;
        for (int i = 0; i < n; i++)
            for (int j = 0; j < 3; j++) steps++;
        return steps;
    }

    public static void main(String[] args) {
        System.out.println(first(1024) + " " + second(1024));
        System.out.println(first(2048) + " " + second(2048));
    }
}
```
ANSWER: `10 3072` and `11 6144`. `first` doubles `i` each time and is O(log n): twice the input costs only one more step. `second` is O(n) in spite of two loops, as the inner one always runs exactly three times.
WHY: The two lines show how to recognise a class by experiment: double the input. One step more means logarithmic, double means linear, four times quadratic.

## CODING MEDIUM
Write a method that checks whether a list of song numbers contains a duplicate. Give two solutions: one with little additional memory and one as fast as possible. State time and memory for both.
ANSWER: With a `HashSet`: `add` returns `false` if the element is already there. Time O(n) on average, memory O(n). With little memory: sort a copy of the numbers and compare neighbours, time O(n log n). Comparing every pair would need no memory but be O(n²).
WHY: Sorting the original would save the copy but change the list of the caller, which is a side effect nobody expects. Both solutions can stop at the first duplicate, but in the worst case there is none.
EXAMPLE:
```java
class Duplicates {
    static boolean fast(List<Long> ids) {
        Set<Long> seen = new HashSet<>();
        for (Long id : ids) {
            if (!seen.add(id)) return true;
        }
        return false;
    }

    static boolean littleMemory(long[] ids) {
        long[] sorted = ids.clone();
        Arrays.sort(sorted);
        for (int i = 1; i < sorted.length; i++) {
            if (sorted[i] == sorted[i - 1]) return true;
        }
        return false;
    }
}
```

## SCENARIO HARD
A page with a listener's favourites opens in 100 milliseconds for nearly everybody. For about 200 listeners it takes over 20 seconds. The database answers quickly in both cases. How do you proceed?
ANSWER: The time depends on the size of the data of one listener, so something in the code grows faster than linearly.
- Compare: how many favourites do the slow accounts have? If ten times as many need a hundred times as long, it is quadratic.
- Reproduce it with generated data: 1,000, 2,000 and 4,000 entries. If the time quadruples each time, this is confirmed.
- Find the place with a profiler or JFR. Typical are `contains` or `indexOf` on a list within a loop, `remove(0)`, or text joined with `+=`.
- Replace it with a `HashSet` or a map built once.
- In addition, load in pages, as nobody looks at 20,000 favourites at once.
- Add a test with a large list that counts steps or has a generous time limit.
WHY: Averages hide such cases: 200 of 200,000 listeners do not change the mean. Look at the slowest percent. These are often the most loyal customers, since they have the most data.

# Subtopic: Complexity analysis › Space vs time trade-offs

# Lesson

## TEXT Big picture
Many programs become faster if you allow them more memory: an index, a cache, a table calculated beforehand. Others get by with little memory if you accept more work. This exchange is one of the oldest ideas of computer science and appears everywhere, from a HashSet to the content delivery network. But memory is not free either. It costs money, has to be kept up to date and can run out. This lesson shows the usual forms of the exchange, how to estimate both sides, and when less memory is even faster.

## TEXT Level 1: Basics
Think of a cook. If they chop the onions in the morning, each dish is ready faster during the day, but the bowls take up space, and what is left over in the evening has gone stale. If they chop freshly for each dish, they need no bowls but more time per dish.

It depends on how often the onions are needed and how long they keep. It is exactly the same with data calculated beforehand.

## TABLE Key terms
| Term | Meaning | Example |
| Lookup table | Results calculated beforehand | Table of play counts |
| Memoization | Remember results when they arise | Map with results |
| Index | Additional arrangement for searching | Song by title |
| In place | Nearly no additional memory | Sorting an array |
| Streaming | Only a part is in memory | Read line by line |
| Approximate | Small error, very little memory | Bloom filter |

## CODE First example
The same recursion without and with memory. The number of calls falls from over two million to 59.
```java
public class Main {
    static long calls;

    static long slow(int n) {
        calls++;
        return n < 2 ? n : slow(n - 1) + slow(n - 2);
    }

    static long remembered(int n, long[] known) {
        calls++;
        if (n < 2) return n;
        if (known[n] == 0) known[n] = remembered(n - 1, known) + remembered(n - 2, known);
        return known[n];
    }

    public static void main(String[] args) {
        System.out.println(slow(30) + " with " + calls);                       // 832040 with 2692537
        calls = 0;
        System.out.println(remembered(30, new long[31]) + " with " + calls);   // 832040 with 59
    }
}
```

## STEPS Level 2: Working knowledge
Check the exchange:
1. How often is the result needed, compared with how often the data changes?
2. How long does it take to calculate it anew?
3. How large is the memory? Number of entries times size of one entry.
4. What happens if it is outdated? For a play count nothing, for a bank balance a lot.
5. Who removes old entries? Without a limit, a cache is a memory leak.

Rough sizes in Java:
6. int 4 bytes, long 8 bytes, a reference 4 bytes with the usual settings.
7. A Long object about 16 to 24 bytes, an entry in a HashMap 32 bytes and more, plus key and value.
8. So a HashMap from Long to Long needs roughly 80 to 100 bytes per entry, a long array 8.
9. A million entries: about 100 megabytes against 8.

## DIAGRAM Calculate now or before
Request -> In memory : ask first
In memory -> Answer : yes, fast
In memory -> Calculate : no
Calculate -> Store : remember it
Store -> Answer : slower once
Store -> Remove old ones : limit reached

## TEXT Level 3: Advanced
More memory can make a program slower. The processor has small, fast caches. An array of 8 megabytes fits into the large one, a HashMap with 100 does not, and each access becomes many times slower. Compact data is therefore often fast data.

For special cases there are compact forms: a BitSet needs one bit per number, for a million flags 125 kilobytes. An EnumMap is an array. A sorted long array with binary search replaces a set that never changes.

Approximate structures give up exactness. A Bloom filter says "certainly not contained" or "probably contained" and needs about 10 bits per element for one percent error. HyperLogLog counts distinct values with a few kilobytes and about one to two percent deviation. For "how many different listeners today" that is enough.

Streaming turns the question round: what must I remember at all? For an average, a sum and a counter suffice. For the ten most frequent of a known set of songs, a map of the counters and a heap of ten.

Memory for recursion counts too: depth times size of a call.

## CODE Production example
The average length of the last n plays. Instead of adding everything up for each question, a ring of fixed size and a running sum are kept: constant time, fixed memory, no objects.
```java
class RollingAverage {
    private final int[] ring;
    private long sum;
    private int count;
    private int next;

    RollingAverage(int size) {
        if (size < 1) throw new IllegalArgumentException("size " + size);
        this.ring = new int[size];
    }

    synchronized void add(int seconds) {
        sum += seconds - ring[next];          // the oldest value leaves the sum
        ring[next] = seconds;
        next = (next + 1) % ring.length;
        if (count < ring.length) count++;
    }

    synchronized double average() {
        return count == 0 ? 0 : (double) sum / count;
    }
}
```

## TABLE This or that
| Situation | Prefer | Reason |
| Read often, changes rarely | More memory | Index, cache |
| Changes often, read rarely | Calculate | Keeping it up to date costs more |
| Data larger than memory | Streaming | Otherwise it breaks down |
| Exactness not needed | Approximate | A thousandth of the memory |
| Known, dense numbers | Array, BitSet | Compact and fast |

## TEXT Level 4: Architect
Every copy of data is a promise to keep it consistent. An index in the database is maintained by the database itself. A cache in the service, a second table or a search engine are your responsibility. So go up step by step: first a better query, then an index, then a cache, and only then a separate system.

Calculate in money. A cache of 20 gigabytes in ten instances costs 200 gigabytes. A shared cache such as Redis needs it once but adds a network call.

Consider the start: a cache in memory is empty after a restart. If the service only copes with the load with a full cache, each release is a risk.

## TEXT A design decision
The home page shows the number of plays per song. Option one: count with each request. Option two: a counter in the song that is increased with each play. Option three: a table that is updated every minute.

Counting takes seconds with a billion plays. A counter per song means that a popular song becomes a bottleneck, as all want to write the same row. The team chooses option three: a minute of delay bothers nobody.

## LIST Common mistakes
- Cache without a limit. Memory leak. Maximum size and age.
- Caching what is cheap. Effort without a use. Measure first.
- Not planning for outdated data. Wrong display. Decide how old it may be.
- Boxed numbers in millions. Ten times the memory. Primitive arrays.
- Loading everything to read one value. Memory runs out. Streaming or query.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Give an example of the exchange | HashSet, index, memoization |
| Working | How large is this map? | Entries times bytes |
| Advanced | When is less memory faster? | Processor cache, compact data |
| Architect | When is a cache worthwhile? | Read often, rarely changed, limit |

## LIST Remember
- Memory buys time, but not for free.
- Read often and changed rarely is the good case.
- Every cache needs a limit.
- Estimate the size in bytes.
- Ask what must be remembered at all.

# Questions

## THEORY MEDIUM
What is memoization, and when does it bring nothing or even do harm?
ANSWER: Results of a function are stored under their inputs, so that the same question is calculated only once. The condition is that the function always gives the same result for the same input and has no side effects. It brings nothing if inputs hardly ever repeat or the calculation is cheaper than the lookup. It does harm if the memory grows without a limit, or if the result changes over time and nobody removes the old one.
WHY: With recursive functions such as Fibonacci, the gain is enormous, from exponential to linear, as the same parts recur constantly. In a service, however, memoization is a cache with all its duties: limit, lifetime, several threads.

## THEORY HARD
A `HashSet<Integer>` and a `BitSet` can both store which of ten million song numbers a listener has heard. Compare memory and speed, and name a case in which `BitSet` is the worse choice.
ANSWER: The `BitSet` needs one bit per possible number, that is 1.25 megabytes for ten million, no matter how many are set. The `HashSet` needs roughly 50 bytes or more per stored number, thus 500 megabytes if all are contained. The `BitSet` is also faster, since the position is calculated directly, and sets can be combined with `and` and `or` 64 bits at a time. It is worse if only a few numbers are set: for 100 songs, the `HashSet` needs a few kilobytes, the `BitSet` still up to 1.25 megabytes.
WHY: It only works for non-negative whole numbers that are not too large. Compressed variants such as Roaring Bitmaps combine both advantages and are used in databases and search engines.

## MULTIPLE_CHOICE MEDIUM
A service needs the average duration of all plays of a day, without knowing the number beforehand. The values arrive one by one. How much must it remember?
OPTIONS:
( ) All values of the day
(*) The sum and the number
( ) Only the previous average
( ) A sample of 1,000 values
ANSWER: Average = sum divided by number. Both can be updated with each new value: constant memory and constant time.
WHY: The previous average alone is not enough, as you do not know what weight the new value has. A sample would only give an estimate. For the median it would be different: it cannot be calculated exactly from a fixed number of values.

## CODING MEDIUM
Write a small cache for calculated results with a fixed maximum size. If it is full, the entry that has not been used for the longest time should disappear. Use what the JDK offers.
ANSWER: `LinkedHashMap` with `accessOrder = true` keeps the entries in the order of their last use. `removeEldestEntry` decides after each insertion whether the oldest one goes.
WHY: The class is not safe for several threads: even `get` changes the order. So all access is synchronized here. `computeIfAbsent` would calculate while holding the lock, which would hold up everyone else during a slow calculation. For real services, a library such as Caffeine is better.
EXAMPLE:
```java
class SmallCache<K, V> {
    private final Map<K, V> entries;

    SmallCache(int maxSize) {
        this.entries = Collections.synchronizedMap(new LinkedHashMap<K, V>(16, 0.75f, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > maxSize;
            }
        });
    }

    V get(K key, Function<? super K, ? extends V> calculate) {
        V known = entries.get(key);
        if (known != null) return known;
        V value = calculate.apply(key);           // outside of the lock, perhaps done twice
        entries.put(key, value);
        return value;
    }
}
```

## CODING HARD
A log file of 50 gigabytes contains one listener number (an `int`, not negative) per line. Determine how many different listeners there are, with at most 300 megabytes of memory and without a database.
ANSWER: Read line by line, and set one bit per number. There are 2³¹ possible values, so a full `BitSet` needs 256 megabytes. `cardinality` counts the bits set. Time O(n), memory independent of the number of lines.
WHY: A `HashSet` would need several gigabytes with a hundred million listeners. `BitSet` grows by itself, and while growing, old and new array exist at the same time. So the full size is reserved at the start here. If a deviation of about one percent is acceptable, HyperLogLog does it with a few kilobytes.
EXAMPLE:
```java
class DistinctListeners {
    static int count(Path file, int highestNumber) throws IOException {
        var seen = new BitSet(highestNumber);
        try (var reader = Files.newBufferedReader(file)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) seen.set(Integer.parseInt(line.strip()));
            }
        }
        return seen.cardinality();
    }
}
```
