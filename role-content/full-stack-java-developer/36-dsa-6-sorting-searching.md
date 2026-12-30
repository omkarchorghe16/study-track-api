# Topic: Data Structures and Algorithms

# Subtopic: Sorting and searching

# Lesson

## TEXT Big picture
Sorted data is worth more than unsorted data. In it, you find a value in twenty steps instead of a million, duplicates lie next to each other, and ranges can be read at once. This is why databases, search engines and evaluations sort all the time. You will not write a sorting method in your work, since the one in the JDK is excellent. But you should know what it costs, when it keeps the order of equal elements, how to compare by several criteria, and when sorting is not necessary at all. This group explains the two most important methods and binary search, including its less obvious uses.

## TEXT Level 1: Basics
Think of a hand of playing cards. Most people sort them by picking up one card after the other and pushing it into the right place. With ten cards this is fast. With a thousand it would be hopeless.

For large quantities, one divides the work: make piles, sort each one, and put them together. And once a pile is sorted, you find a card by opening it in the middle.

## TABLE Key terms
| Term | Meaning | Example |
| Stable | Equal ones keep their order | Sort by title, then by artist |
| In place | Without a second array | Quicksort |
| Comparator | Decides which one comes first | By plays, descending |
| Natural order | Order of the class itself | Comparable |
| TimSort | Method for objects in Java | Uses sorted parts |
| Counting sort | Counts instead of comparing | Small numbers |

## CODE First example
Several criteria, and the effect of stability: with equal plays, the order from before is kept.
```java
public class Main {
    record Song(String title, String artist, int plays) {}

    public static void main(String[] args) {
        List<Song> songs = new ArrayList<>(List.of(new Song("B", "Zoe", 5),
                new Song("A", "Max", 9), new Song("C", "Max", 5)));
        songs.sort(Comparator.comparingInt(Song::plays).reversed());
        System.out.println(songs.stream().map(Song::title).toList());        // [A, B, C]
        songs.sort(Comparator.comparing(Song::artist).thenComparing(Song::title));
        System.out.println(songs.stream().map(Song::title).toList());        // [A, C, B]
    }
}
```

## STEPS Level 2: Working knowledge
Sorting in Java:
1. list.sort(comparator) changes the list. stream().sorted() creates a new one.
2. Build comparators from comparing, thenComparing, reversed and nullsLast.
3. Never subtract in a comparator. Integer.compare or comparingInt.
4. Arrays.sort for int uses a quicksort with two pivots, for objects TimSort, which is stable.
5. For texts of people: Collator, so that "Ä" comes beside "A".

Do you have to sort at all?
6. Only the smallest: Collections.min, O(n).
7. The ten largest: heap, O(n log 10).
8. Only group: HashMap, O(n).
9. Constantly sorted while changing: TreeMap.
10. Data from the database: order by, with an index often free.

## DIAGRAM Does it need sorting
What is needed -> Smallest value : one pass
What is needed -> The k largest : heap
What is needed -> Complete order : all
Complete order -> list.sort : in memory
Complete order -> order by : in the database
Complete order -> TreeMap : changes constantly

## TEXT Level 3: Advanced
Whoever only compares cannot be faster than n log n. For n elements there are n! orders, and each comparison halves the possibilities at best. The logarithm of n! is about n log n.

Without comparing, it can be faster. Counting sort counts how often each value occurs: O(n + k) for k possible values. Radix sort does this digit by digit. Both are suitable for whole numbers in a narrow range, such as ages or ratings.

TimSort looks for parts that are already sorted and merges them. For data that is nearly sorted, it takes only O(n). This is frequent in reality, for example if new entries are appended to a sorted list.

A comparator must be consistent: if a comes before b and b before c, a must come before c. Otherwise TimSort sometimes throws "Comparison method violates its general contract", and only with some data. The usual cause is subtraction with overflow, or a value that changes during sorting.

If calculating the criterion is expensive, it is calculated anew in each comparison, about n log n times. Calculate it once beforehand.

Data that does not fit into memory: sort parts, write them to files, and merge them with a heap.

## CODE Production example
A sort order chosen by the user, with a fixed list of permitted fields. The number as the last criterion makes the order unique, so that no entry appears twice or is missing when paging.
```java
record Song(long id, String title, String artist, Integer plays) {}

enum SongSort {
    TITLE(Comparator.comparing(Song::title, String.CASE_INSENSITIVE_ORDER)),
    ARTIST(Comparator.comparing(Song::artist, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(Song::title, String.CASE_INSENSITIVE_ORDER)),
    PLAYS(Comparator.comparing(Song::plays, Comparator.nullsFirst(Comparator.naturalOrder())));

    private final Comparator<Song> order;

    SongSort(Comparator<Song> order) { this.order = order; }

    Comparator<Song> comparator(boolean descending) {
        Comparator<Song> chosen = descending ? order.reversed() : order;
        return chosen.thenComparingLong(Song::id);
    }

    static SongSort of(String text) {
        for (SongSort sort : values()) {
            if (sort.name().equalsIgnoreCase(text)) return sort;
        }
        throw new IllegalArgumentException("sort must be one of " + Arrays.toString(values()));
    }
}

class SongPages {
    static List<Song> page(List<Song> songs, String sort, boolean descending, int page, int size) {
        return songs.stream()
                .sorted(SongSort.of(sort).comparator(descending))
                .skip((long) page * size).limit(size)
                .toList();
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| How does sorting work inside? | Quick sort and merge sort |
| What does stable mean? | Quick sort and merge sort |
| How do I find a value quickly? | Binary search |
| Where would it have to be inserted? | Binary search |
| What is the smallest capacity that is enough? | Binary search |

## TEXT Level 4: Architect
Sort where the data is. Loading a hundred thousand rows to show twenty is a waste. The database sorts with an index or keeps only the best twenty. Allow sorting only by fields for which there is an index, or whose amount is certainly small.

The order must be unique, otherwise pages contradict each other. Always add the key as the last criterion.

For texts, database and Java often sort differently, as each one has its own rules for upper case and accents. If both sort, results appear that nobody understands. Decide on one place.

## TEXT A design decision
A list of 5 million plays should be sortable by any of 14 columns. Option one: an index for each column. Option two: sort in memory. Option three: only allow sorting by date and by song, and offer filters for the rest.

14 indexes slow down each insertion considerably. The team looks at the use: 97 percent sort by date. It chooses option three.

## LIST Common mistakes
- Comparator with subtraction. Overflow, strange errors. Integer.compare.
- Sorting to find the largest. n log n instead of n. max.
- Order without a unique end. Entries twice on pages. Add the key.
- sort on an unchangeable list. UnsupportedOperationException. sorted or a copy.
- Expensive criterion in the comparator. Calculated again and again. Beforehand.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does stable mean? | Equal ones keep their order |
| Working | Sort by two criteria | comparing, thenComparing |
| Advanced | Is it possible faster than n log n? | Counting sort, narrow range |
| Architect | Where do you sort? | Database, index, unique order |

## LIST Remember
- Comparing costs at least n log n.
- Objects in Java are sorted stably.
- Unique last criterion.
- Often only the best is needed.
- Sort where the data is.

# Subtopic: Sorting and searching › Quick sort and merge sort

# Lesson

## TEXT Big picture
Both methods divide the task, solve the parts and combine them. Merge sort divides simply and does the work when combining. Quicksort does the work when dividing and then has nothing left to combine. From this small difference follow all the properties that are asked about in interviews: which one is stable, which one needs memory, which one can become slow. The JDK uses both, one for numbers and the other for objects, for good reasons. The two ideas, merging and partitioning, are also useful outside sorting, for example for large files or to find the median.

## TEXT Level 1: Basics
Think of exam papers that are to be sorted by name. Merge sort: two people each take half, sort it and then lay the two sorted piles together by always taking the one that comes first in the alphabet.

Quicksort: you choose a name, such as "Miller". Everything before it goes to the left, everything after it to the right. Then the same with each pile. At the end you only lay them next to each other.

## TABLE Key terms
| Property | Merge sort | Quicksort |
| Average | O(n log n) | O(n log n) |
| Worst case | O(n log n) | O(n²) |
| Memory | O(n) | O(log n) for the recursion |
| Stable | Yes | No |
| Work happens | When merging | When dividing |
| In Java for | Objects, as TimSort | Numbers, with two pivots |

## CODE First example
Merge sort with a single auxiliary array. "Smaller or equal" on the left side makes it stable.
```java
public class Main {
    static void sort(int[] a, int[] help, int from, int to) {        // to exclusive
        if (to - from < 2) return;
        int middle = (from + to) >>> 1;
        sort(a, help, from, middle);
        sort(a, help, middle, to);
        System.arraycopy(a, from, help, from, to - from);
        int left = from, right = middle;
        for (int k = from; k < to; k++) {
            boolean takeLeft = right == to || left < middle && help[left] <= help[right];
            a[k] = takeLeft ? help[left++] : help[right++];
        }
    }

    public static void main(String[] args) {
        int[] numbers = {5, 2, 9, 1, 5, 6};
        sort(numbers, new int[numbers.length], 0, numbers.length);
        System.out.println(Arrays.toString(numbers));          // [1, 2, 5, 5, 6, 9]
    }
}
```

## STEPS Level 2: Working knowledge
Merge sort:
1. Halve until there is one element. That gives log n levels.
2. Merge two sorted parts with two pointers. That costs n per level.
3. Memory for the auxiliary array: n.

Quicksort:
4. Choose a pivot.
5. Partition: smaller to the left, larger to the right. That costs n.
6. The same with both parts. The pivot is already at its final place.
7. If the parts are about equally large, there are log n levels.
8. If the pivot is always the smallest or largest, there are n levels: O(n²). This happens with sorted input and the first element as pivot.

Against the worst case:
9. Choose at random, or the median of three.
10. Many equal values: three areas, smaller, equal, larger.
11. Small parts: insertion sort. It is faster below about 40 elements.

## DIAGRAM Merge sort of four numbers
5 2 9 1 -> 5 2 : divide
5 2 9 1 -> 9 1 : divide
5 2 -> 2 5 : sort
9 1 -> 1 9 : sort
2 5 -> 1 2 5 9 : merge
1 9 -> 1 2 5 9 : merge

## TEXT Level 3: Advanced
Why is quicksort often faster in practice, although its worst case is worse? It works in place, reads the array in order and has a short inner loop. Merge sort copies constantly.

For numbers, stability does not matter, since two equal numbers cannot be distinguished. So Java uses quicksort with two pivots there and switches to heapsort if the recursion becomes too deep. For objects, equal ones are distinguishable, and calls of the comparator are expensive. TimSort needs fewer comparisons and is stable.

Limit the recursion depth of quicksort: call only the smaller part recursively and handle the larger one in a loop. Then the depth is at most log n.

Quickselect uses only the partitioning: whoever looks for the kth smallest only has to continue in one of the two parts. On average n + n/2 + n/4 + ... thus O(n).

An attacker who knows the choice of the pivot can construct input that forces n². So choose at random, or limit the depth.

Merging can count inversions: if an element is taken from the right, it passes all those still waiting on the left. This gives in O(n log n) how strongly two rankings differ.

Linked lists are sorted with merge sort: it needs no direct access and no auxiliary memory for them.

## CODE Production example
Sorting a file that does not fit into memory: sort portions, write them away, and merge everything with a heap. Databases do the same if the working memory is not enough.
```java
class LargeFileSort {
    static void sort(Path input, Path output, int linesInMemory) throws IOException {
        List<Path> parts = new ArrayList<>();
        try {
            try (BufferedReader reader = Files.newBufferedReader(input)) {
                List<String> lines = new ArrayList<>();
                String line;
                while ((line = reader.readLine()) != null) {
                    lines.add(line);
                    if (lines.size() == linesInMemory) parts.add(writePart(lines));
                }
                if (!lines.isEmpty()) parts.add(writePart(lines));
            }
            merge(parts, output);
        } finally {
            for (Path part : parts) Files.deleteIfExists(part);
        }
    }

    private static Path writePart(List<String> lines) throws IOException {
        Collections.sort(lines);
        Path part = Files.createTempFile("sort-", ".part");
        Files.write(part, lines);
        lines.clear();
        return part;
    }

    private record Head(String line, BufferedReader rest) {}

    private static void merge(List<Path> parts, Path output) throws IOException {
        List<BufferedReader> readers = new ArrayList<>();
        try (BufferedWriter writer = Files.newBufferedWriter(output)) {
            var heads = new PriorityQueue<Head>(Comparator.comparing(Head::line));
            for (Path part : parts) {
                BufferedReader reader = Files.newBufferedReader(part);
                readers.add(reader);
                heads.add(new Head(reader.readLine(), reader));
            }
            while (!heads.isEmpty()) {
                Head smallest = heads.poll();
                writer.write(smallest.line());
                writer.newLine();
                String next = smallest.rest().readLine();
                if (next != null) heads.add(new Head(next, smallest.rest()));
            }
        } finally {
            for (BufferedReader reader : readers) reader.close();
        }
    }
}
```

## TABLE This or that
| Situation | Method | Reason |
| Everyday work | list.sort | Tested, stable |
| Large array of numbers | Arrays.parallelSort | Uses several cores |
| Small range of numbers | Counting sort | O(n + k) |
| Linked list | Merge sort | Needs no index |
| Only the kth element | Quickselect | O(n) on average |
| Larger than memory | External sorting | Parts and merging |

## TEXT Level 4: Architect
Distributed systems sort in the same way. Each computer sorts its part, and one merges, or the data is divided by ranges beforehand, as quicksort does. For the second way, the ranges must be equally large; a sample of the data gives suitable limits.

If PostgreSQL writes "external merge" in the plan, the sorting did not fit into the working memory and went to disk. Often an index in the right order or fewer columns is the better remedy than a higher work_mem, since this applies per sorting and per connection.

Guaranteed time is sometimes more important than the best average. This speaks for merge sort or heapsort.

## TEXT A design decision
Every night, 200 million plays are sorted by listener. Option one: load everything into a list. Option two: sort externally with files. Option three: "order by" in the database with a suitable index.

Option one needs about 30 gigabytes. The team chooses option three, as an index on listener and time exists already, and the rows are read as a stream in this order. Nothing has to be sorted at all.

## LIST Common mistakes
- First element as pivot. Quadratic for sorted data. At random.
- "Smaller" instead of "smaller or equal" when merging. Not stable. Left first when equal.
- New arrays at each level. Much garbage. One auxiliary array.
- Quicksort for objects with an order from before. Order is lost. Stable method.
- Sorting where an index delivers the order. Unnecessary. Look at the plan.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Explain merge sort | Halve, sort, merge |
| Working | When is quicksort slow? | Bad pivot, sorted input |
| Advanced | Why does Java use both? | Stability, comparisons, memory |
| Architect | Sort 1 terabyte? | Parts, merge, distribute by ranges |

## LIST Remember
- Merge sort: stable, guaranteed, needs memory.
- Quicksort: fast, in place, can become quadratic.
- Pivot at random.
- Partitioning finds the kth element.
- Merging sorts what does not fit into memory.

# Questions

## THEORY MEDIUM
Compare merge sort and quicksort: average and worst case, memory and stability. Which does Java use for `int[]` and which for `List<Song>`, and why?
ANSWER: Both need O(n log n) on average. In the worst case, merge sort stays there, quicksort becomes O(n²). Merge sort needs O(n) additional memory and is stable, quicksort works in place, needs O(log n) for the recursion and is not stable. For `int[]`, Java uses a quicksort with two pivots, since equal numbers cannot be distinguished and memory access counts. For objects, it uses TimSort, a merge sort that uses parts already sorted: stable and with few comparisons.
WHY: With objects, the comparison is the expensive part, since it follows references and calls a method. With numbers, it is a single instruction. To protect against the worst case, the JDK switches to heapsort when the recursion gets too deep.

## THEORY HARD
Why is quicksort O(n²) for an array that is already sorted if the first element is the pivot? Name three countermeasures.
ANSWER: The first element is then the smallest. After partitioning, the left side is empty, and on the right there are n - 1 elements. So there are n levels with n, n - 1, n - 2, ... steps, about n²/2 in total, and the recursion is n deep, which can lead to a `StackOverflowError`. Countermeasures: choose the pivot at random; take the median of the first, middle and last element; limit the depth and switch to heapsort when it is exceeded.
WHY: Sorted or nearly sorted input is frequent in practice, so this is no exotic case. An array of many equal values has the same problem with a simple partitioning; dividing into three areas helps there.

## MULTIPLE_CHOICE MEDIUM
A list of songs is sorted by title and is then to be sorted by artist, with the titles remaining sorted within each artist. What is required of the second sorting?
OPTIONS:
(*) It must be stable
( ) It must work in place
( ) It must have O(n log n) as the worst case
( ) It must be a merge sort
ANSWER: Stable means that elements that are equal for the comparison keep their previous order. Then the titles of one artist remain sorted.
WHY: Merge sort is stable, but so are insertion sort and TimSort, so it need not be this one. In Java, `comparing(Song::artist).thenComparing(Song::title)` in a single sorting is clearer and does not depend on the property.

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.*;

public class Main {
    static int[] partition(int[] a) {
        int pivot = a[a.length - 1];
        int border = 0;
        for (int i = 0; i < a.length - 1; i++) {
            if (a[i] < pivot) {
                int t = a[i]; a[i] = a[border]; a[border] = t;
                border++;
            }
        }
        a[a.length - 1] = a[border];
        a[border] = pivot;
        return new int[] {border};
    }

    public static void main(String[] args) {
        int[] a = {7, 2, 9, 4, 1, 5};
        int border = partition(a)[0];
        System.out.println(border + " " + Arrays.toString(a));
    }
}
```
ANSWER: `3 [2, 4, 1, 5, 9, 7]`. The pivot is 5. The smaller values 2, 4 and 1 move to the front one after the other. After this, the array is `[2, 4, 1, 7, 9, 5]`. Then the pivot changes places with the element at the border.
WHY: After this step, 5 is at its final place, but the parts to the left and right are not yet sorted. If you had looked for the fourth smallest value, you would already be finished: this is the idea of quickselect.

## CODING HARD
Return the kth largest value of an `int` array without sorting it completely. On average, O(n) is expected.
ANSWER: Quickselect: partition around a random pivot, and only continue in the part that contains the position sought. Three areas make sure that many equal values do no harm.
WHY: On average, half is dropped each time: n + n/2 + n/4 + ... stays below 2n. The worst case is O(n²) but very unlikely with a random choice. A heap of size k needs O(n log k) and is the better choice if the numbers arrive one by one.
EXAMPLE:
```java
class KthLargest {
    static int find(int[] numbers, int k) {
        if (k < 1 || k > numbers.length) throw new IllegalArgumentException("k = " + k);
        int[] a = numbers.clone();
        int wanted = a.length - k;                   // position in ascending order
        int from = 0;
        int to = a.length - 1;
        while (true) {
            int pivot = a[ThreadLocalRandom.current().nextInt(from, to + 1)];
            int low = from;
            int high = to;
            for (int i = from; i <= high; ) {
                if (a[i] < pivot) swap(a, i++, low++);
                else if (a[i] > pivot) swap(a, i, high--);
                else i++;
            }
            if (wanted < low) to = low - 1;
            else if (wanted > high) from = high + 1;
            else return pivot;
        }
    }

    private static void swap(int[] a, int i, int j) {
        int saved = a[i];
        a[i] = a[j];
        a[j] = saved;
    }
}
```

## CODING HARD
Two listeners rank the same songs. Count how many pairs they have in opposite orders: given is an array of ranks, and an inversion is a pair i < j with a[i] > a[j]. O(n²) is too slow.
ANSWER: Merge sort with a counter. If an element is taken from the right half while merging, it is smaller than all those remaining on the left. So their number is added. Time O(n log n).
WHY: The result can reach n(n - 1)/2, so `long`. An alternative is a Fenwick tree over the ranks. The number of inversions is a measure of how similar two rankings are, and also the number of swaps that bubble sort would need.
EXAMPLE:
```java
class Inversions {
    static long count(int[] ranks) {
        int[] a = ranks.clone();
        return count(a, new int[a.length], 0, a.length);
    }

    private static long count(int[] a, int[] help, int from, int to) {
        if (to - from < 2) return 0;
        int middle = (from + to) >>> 1;
        long result = count(a, help, from, middle) + count(a, help, middle, to);
        System.arraycopy(a, from, help, from, to - from);
        int left = from;
        int right = middle;
        for (int k = from; k < to; k++) {
            if (right == to || left < middle && help[left] <= help[right]) {
                a[k] = help[left++];
            } else {
                a[k] = help[right++];
                result += middle - left;
            }
        }
        return result;
    }
}
```

# Subtopic: Sorting and searching › Binary search

# Lesson

## TEXT Big picture
Halving is powerful: thirty steps are enough for a billion entries. Binary search is the simplest algorithm with this property and at the same time one of those most often written wrongly. For years, even the version in the JDK had an overflow. The difficulty lies not in the idea but at the borders. Whoever remembers one form with a clear invariant gets it right every time. And it can do more than find a value in a sorted array: it answers every question in which "no, no, no" changes to "yes, yes, yes" at some point, such as the smallest number of servers that is enough.

## TEXT Level 1: Basics
Think of looking for a leak in a long water pipe. You open it in the middle. If water arrives, the leak lies behind it, otherwise in front. After each test, half of the pipe is excluded.

The condition: before the leak there is water everywhere, after it nowhere. It must change exactly once. With two leaks, or water that comes and goes, the method does not work.

## TABLE Key terms
| Term | Meaning | Example |
| Search range | Where the answer can still be | low to high |
| Invariant | What always applies to the borders | Left no, right yes |
| Lower bound | First position with a value >= x | Insert position |
| Upper bound | First position with a value > x | End of the duplicates |
| Monotonic | Changes only once | no, no, yes, yes |
| Answer search | Search over possible answers | Smallest capacity |

## CODE First example
One form for everything: find the first position at which a condition applies. All other variants result from this.
```java
public class Main {
    /** First index from 0 to n for which the test is true, or n. */
    static int first(int n, IntPredicate test) {
        int low = 0, high = n;                     // the answer lies in low..high
        while (low < high) {
            int middle = (low + high) >>> 1;       // no overflow
            if (test.test(middle)) high = middle;  // middle may be the answer
            else low = middle + 1;                 // middle is certainly not
        }
        return low;
    }

    public static void main(String[] args) {
        int[] a = {2, 4, 4, 4, 7, 9};
        int from = first(a.length, i -> a[i] >= 4);
        int to = first(a.length, i -> a[i] > 4);
        System.out.println(from + " " + to + " " + (to - from));       // 1 4 3
        System.out.println(first(a.length, i -> a[i] >= 100));         // 6
    }
}
```

## STEPS Level 2: Working knowledge
With the one form above:
1. Is x contained? Position of the first >= x, then check whether x is there.
2. How often? Upper bound minus lower bound.
3. Largest value below x: lower bound minus 1.
4. Next larger value: upper bound.

Search over answers:
5. What is wanted: the smallest number for which something works.
6. Write a test: does it work with this number?
7. Make sure: if it works with k, it also works with every larger number.
8. Determine the smallest and largest conceivable answer.
9. Effort: number of steps times the effort of the test.

In the JDK:
10. Arrays.binarySearch and Collections.binarySearch. If not found, they return -(insert position) - 1. With duplicates, it is not defined which one is found.

## DIAGRAM Searching for the first yes
Whole range -> Test in the middle : halve
Test in the middle -> Keep left with middle : yes
Test in the middle -> Keep right without middle : no
Keep left with middle -> One place left : repeat
Keep right without middle -> One place left : repeat
One place left -> Answer : finished

## TEXT Level 3: Advanced
(low + high) / 2 overflows above about a billion and becomes negative. low + (high - low) / 2 or the shift with >>> are safe.

An endless loop arises if a border does not move. With high = middle, the middle must be rounded down; with low = middle, it must be rounded up. With two elements, you notice this at once, so test exactly that case.

In an array that was sorted and then rotated, one of the two halves is always sorted. Check whether the value lies in that one, otherwise it is in the other.

A peak in an unsorted array can also be found: go in the direction of the larger neighbour. There must be a peak there. So "sorted" is not the condition, but "one half can be excluded".

With real numbers, use a fixed number of rounds, for example 100, instead of comparing for equality.

In memory, binary search jumps. For very large arrays, the first jumps are all cache misses. A B-tree avoids this by comparing many keys per page.

If the size is unknown, double the upper limit first: 1, 2, 4, 8, until it is exceeded. Then search in the last section.

## CODE Production example
What is the smallest number of parallel workers with which all songs are converted within the time limit? The test simulates the distribution, and the search finds the limit with a few attempts.
```java
class WorkerPlanning {
    /** Smallest number of workers with which all jobs finish in time, in the given order. */
    static int needed(List<Duration> jobs, Duration limit) {
        if (jobs.isEmpty()) return 0;
        if (jobs.stream().anyMatch(job -> job.compareTo(limit) > 0)) {
            throw new IllegalArgumentException("one job alone exceeds the limit");
        }
        int low = 1;
        int high = jobs.size();                    // one worker per job is always enough
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (finishTime(jobs, middle).compareTo(limit) <= 0) high = middle;
            else low = middle + 1;
        }
        return low;
    }

    /** Each job goes to the worker who is free first. */
    static Duration finishTime(List<Duration> jobs, int workers) {
        PriorityQueue<Duration> freeAt = new PriorityQueue<>(
                Collections.nCopies(workers, Duration.ZERO));
        Duration last = Duration.ZERO;
        for (Duration job : jobs) {
            Duration end = freeAt.remove().plus(job);
            freeAt.add(end);
            if (end.compareTo(last) > 0) last = end;
        }
        return last;
    }
}
```

## TABLE This or that
| Situation | Way | Reason |
| Sorted, does not change | Binary search | Compact, O(log n) |
| Whole values, any order | HashSet | O(1) on average |
| Changes and order | TreeMap | Insertion O(log n) |
| Under about 50 values | Linear search | Simple, just as fast |
| Smallest number that is enough | Search over answers | Test instead of formula |

## TEXT Level 4: Architect
Halving is also a tool for finding errors. git bisect finds the change that broke something among a thousand with ten tests. The same works with a list of data records, one of which stops an import, or with settings.

The condition for this is a reliable test. If it sometimes fails by chance, bisecting leads to the wrong place.

In load tests, one searches in the same way for the highest load at which the response times are still right. As measurements vary, repeat each step, and do not trust the last digit.

## TEXT A design decision
For each IP address, the country is to be determined, from 400,000 ranges. Option one: a table with a query for each request. Option two: a sorted array with binary search in memory. Option three: a trie.

The team chooses option two: the start addresses as a long array and the countries beside it, under five megabytes and less than a microsecond per question. The array is replaced as a whole once a week.

## LIST Common mistakes
- Unsorted data. Any result. Sort, or check.
- low + high overflows. Negative index. >>> 1.
- low = middle without rounding up. Endless loop. The one form.
- Any hit with duplicates. First one wanted. Lower bound.
- Different comparator than for sorting. Wrong result. The same one.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the condition? | Sorted, halving, O(log n) |
| Working | First and last occurrence | Lower and upper bound |
| Advanced | Search over answers | Test, monotonic, borders |
| Architect | Where else does halving help? | git bisect, load tests |

## LIST Remember
- Remember one form and always use it.
- The answer changes only once.
- Calculate the middle safely.
- Test with zero, one and two elements.
- Smallest value that is enough: search over answers.

# Questions

## THEORY MEDIUM
What is meant by "binary search over the answer"? Which condition must hold, and what is the effort? Give an example.
ANSWER: You do not search in an array but in the range of possible answers. For each candidate, a test says whether it is enough. The condition is that the test is monotonic: if it works with k, it works with every larger value. The effort is O(log(range) · test). Example: the smallest loading capacity with which all packages are delivered in 5 days, where the test distributes the packages in one pass.
WHY: Signals in the task are "the smallest maximum", "the largest minimum" or "at least how much". Before programming, you should justify the monotony in one sentence. Without it, the search finds some limit but not the right one.

## MULTIPLE_CHOICE HARD
`int[] a = {10, 20, 20, 30};` What does `Arrays.binarySearch(a, 25)` return?
OPTIONS:
( ) -1
( ) 3
( ) -3
(*) -4
ANSWER: If the value is missing, the result is `-(insert position) - 1`. 25 would have to be inserted at position 3, so -3 - 1 = -4.
WHY: The additional minus 1 is necessary so that the position 0 can be distinguished from a hit at 0. You get the position back with `-result - 1` or `~result`. For 20, the result could be 1 or 2, as the method does not promise which duplicate is found.

## CODE_OUTPUT HARD
What is printed?
```java
public class Main {
    static int search(int[] a, int x) {
        int low = 0, high = a.length - 1, steps = 0;
        while (low <= high) {
            steps++;
            int middle = (low + high) >>> 1;
            if (a[middle] == x) return steps;
            if (a[middle] < x) low = middle + 1;
            else high = middle - 1;
        }
        return -steps;
    }

    public static void main(String[] args) {
        int[] a = {1, 3, 5, 7, 9, 11, 13};
        System.out.println(search(a, 7) + " " + search(a, 13) + " " + search(a, 4) + " " + search(a, 0));
        System.out.println(((1_500_000_000 + 1_000_000_000) / 2 < 0) + " "
                + ((1_500_000_000 + 1_000_000_000) >>> 1));
    }
}
```
ANSWER: `1 3 -3 -3` and `true 1250000000`. The 7 is in the middle and is found at once. For 13, the middle goes 7, 11, 13. For seven elements, three steps are always enough. The sum of the two large numbers overflows and becomes negative; `>>>` treats the bits as a number without a sign and gives the right middle.
WHY: Exactly this mistake was in `Arrays.binarySearch` of the JDK for nine years. It only shows with arrays of more than about a billion elements.

## CODING MEDIUM
A sorted array with different values was rotated at an unknown place, for example `[7, 9, 1, 3, 5]`. Return the index of a value or -1, in O(log n).
ANSWER: With each halving, at least one of the halves is sorted. Compare the left border with the middle to determine which one. If the value sought lies in the sorted half, continue there, otherwise in the other.
WHY: `<=` when comparing the left border and the middle is important, since both can be the same element. With duplicates, `a[low] == a[middle]` would say nothing; then one can only move the border by one, and the worst case becomes O(n).
EXAMPLE:
```java
class RotatedSearch {
    static int find(int[] a, int value) {
        int low = 0;
        int high = a.length - 1;
        while (low <= high) {
            int middle = (low + high) >>> 1;
            if (a[middle] == value) return middle;
            if (a[low] <= a[middle]) {                       // left half is sorted
                if (a[low] <= value && value < a[middle]) high = middle - 1;
                else low = middle + 1;
            } else {                                         // right half is sorted
                if (a[middle] < value && value <= a[high]) low = middle + 1;
                else high = middle - 1;
            }
        }
        return -1;
    }
}
```

## CODING HARD
Songs with given lengths are to be recorded on `discs` CDs, in the given order. Each CD has the same capacity. What is the smallest capacity in seconds that is enough?
ANSWER: Search over the answer. The lower limit is the longest song, the upper limit the sum of all. The test fills the CDs in order and counts how many are needed. With a larger capacity, never more are needed, so it is monotonic. Time O(n · log(sum)).
WHY: Trying all divisions would be exponential, dynamic programming O(n² · discs). The test may work greedily: whoever begins a new CD earlier than necessary never saves one by that.
EXAMPLE:
```java
class DiscPlanner {
    static long capacity(int[] seconds, int discs) {
        if (discs < 1) throw new IllegalArgumentException("discs = " + discs);
        long low = 0;
        long high = 0;
        for (int song : seconds) {
            low = Math.max(low, song);
            high += song;
        }
        while (low < high) {
            long middle = low + (high - low) / 2;
            if (needed(seconds, middle) <= discs) high = middle;
            else low = middle + 1;
        }
        return low;
    }

    private static int needed(int[] seconds, long capacity) {
        int discs = 1;
        long used = 0;
        for (int song : seconds) {
            if (used + song > capacity) {
                discs++;
                used = 0;
            }
            used += song;
        }
        return discs;
    }
}
```
