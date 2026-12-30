# Topic: Data Structures and Algorithms

# Subtopic: Arrays and strings

# Lesson

## TEXT Big picture
An array is the simplest structure there is: values of the same kind, one after the other in memory. This makes it the fastest. The computer calculates the address of the thousandth element directly and loads the neighbours at the same time. Nearly everything else is built from it: ArrayList, HashMap, PriorityQueue and also String. In interviews, half of all tasks begin with an array or a text. Most of them have an obvious solution with two nested loops and a better one with a single pass. This group shows the three patterns that make the difference.

## TEXT Level 1: Basics
Think of a row of numbered lockers. If you know the number, you go straight to it. But if a locker is to be inserted in the middle, all the following ones must be moved by one place.

A text is a row of lockers with one character in each. In Java, this row is sealed: whoever wants to change a character gets a new row.

## TABLE Key terms
| Term | Meaning | Example |
| Index | Position, begins with 0 | a[0] |
| Subarray | Connected section | Positions 2 to 5 |
| Subsequence | In order, with gaps | Positions 1, 4, 7 |
| In place | Without a second array | Swap elements |
| Two-dimensional | Array of arrays | grid[row][column] |
| Code point | One character of Unicode | An emoji |

## CODE First example
Turning an array round without additional memory: swap from outside to inside.
```java
public class Main {
    static void reverse(int[] a) {
        for (int left = 0, right = a.length - 1; left < right; left++, right--) {
            int saved = a[left];
            a[left] = a[right];
            a[right] = saved;
        }
    }

    public static void main(String[] args) {
        int[] numbers = {1, 2, 3, 4, 5};
        reverse(numbers);
        System.out.println(Arrays.toString(numbers));                          // [5, 4, 3, 2, 1]
        System.out.println(new StringBuilder("music").reverse());              // cisum
    }
}
```

## STEPS Level 2: Working knowledge
Which pattern fits:
1. Compare both ends, or pairs in sorted data: two pointers.
2. The longest, shortest or best connected section: sliding window.
3. Sums of many sections: prefix sums.
4. Count characters: int[26] or int[128] instead of a map, if the alphabet is known.
5. Is something contained: a set.
6. "In place": write pointer and read pointer.

Useful from the JDK:
7. Arrays.sort, Arrays.fill, Arrays.copyOfRange, System.arraycopy.
8. Arrays.equals and Arrays.toString. The methods equals and toString of the array itself do not do what one expects.
9. For texts: charAt, chars, toCharArray, StringBuilder.

## DIAGRAM Which pattern for an array task
Array task -> Connected section : what is asked
Array task -> Pairs in sorted data : what is asked
Connected section -> Sliding window : longest, shortest
Connected section -> Prefix sums : many sums
Pairs in sorted data -> Two pointers : from both ends

## TEXT Level 3: Advanced
Mistakes lie at the edges: empty array, one element, the last index. Write down for each variable whether it is included or not. In Java, the usual way is from inclusive, to exclusive, as with substring and copyOfRange. Then the length is simply to minus from.

A two-dimensional array in Java is an array of references. Going through it row by row is several times faster than column by column, as each row lies together in memory.

A String consists of char values with 16 bits. Characters outside the basic range, such as emojis, occupy two of them. length counts char values, not visible characters. codePoints delivers the real ones. If you reverse a text by char, such characters break. StringBuilder.reverse takes care of this.

substring copies in Java since version 7. A loop with substring over all positions is therefore quadratic. Work with indices instead.

Adding int values can overflow. (left + right) / 2 becomes negative for large values, and sums of a million elements need long.

## CODE Production example
Removing elements in place with a read and a write pointer. ArrayList.removeIf works in the same way: one pass instead of moving the rest for each removal.
```java
class Compact {
    /** Keeps all values up to the limit and returns the new length. */
    static int keepUpTo(int[] seconds, int limit) {
        int write = 0;
        for (int read = 0; read < seconds.length; read++) {
            if (seconds[read] <= limit) {
                seconds[write++] = seconds[read];
            }
        }
        return write;                       // valid: 0 (inclusive) to write (exclusive)
    }

    /** Are two titles made of the same letters? Only for a to z. */
    static boolean sameLetters(String a, String b) {
        if (a.length() != b.length()) return false;
        int[] balance = new int[26];
        for (int i = 0; i < a.length(); i++) {
            balance[a.charAt(i) - 'a']++;
            balance[b.charAt(i) - 'a']--;
        }
        for (int count : balance) if (count != 0) return false;
        return true;
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| Do two numbers add up to a target? | Two pointers |
| Longest section without repetition? | Sliding window |
| Best hour of the day? | Sliding window |
| Sum of any section, many times? | Prefix sums |
| How many sections have the sum k? | Prefix sums |

## TEXT Level 4: Architect
In business code, use List and only change to arrays where measurements show it. An int array with ten million numbers occupies 40 megabytes, a List of Integer around 200. For evaluations, images and large counters, this decides whether it fits.

Do not hand out an internal array. The caller can change it, and there is no unchangeable view of an array. Return a copy or a list.

Texts from users are more than a to z. An algorithm with int[26] fails with the first umlaut. Clarify which characters are permitted, and test with an umlaut and an emoji.

## TEXT A design decision
Volume curves of songs have 20,000 values each and are compared. Option one: List of Double. Option two: float array. Option three: store them in the database as rows.

The team chooses option two: 80 kilobytes per song instead of about 500, and going through it is many times faster. In the database it is stored as one binary column, as single values are never searched for.

## LIST Common mistakes
- Index one too far. ArrayIndexOutOfBoundsException. To is exclusive.
- a.equals(b) with arrays. Compares references. Arrays.equals.
- substring in a loop. Quadratic. Indices.
- Sum as int. Overflow. long.
- Assuming a to z. Breaks with real names. Clarify and test.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why is access O(1)? | Address is calculated |
| Working | Subarray or subsequence? | Connected, or with gaps |
| Advanced | Why row by row? | Together in memory |
| Architect | Array or list? | Size, boxes, handing out |

## LIST Remember
- Direct access, expensive insertion.
- From inclusive, to exclusive.
- Two loops can often become one.
- Read and write pointer for in place.
- Text is more than a to z.

# Subtopic: Arrays and strings › Two pointers

# Lesson

## TEXT Big picture
Two positions move through an array, and each step excludes a whole group of possibilities. This is the two-pointer technique. It turns many tasks with a loop in a loop into a single pass, without additional memory. The important part is not the code, which is short, but the reason why a pointer may move on: what do we know for certain that we no longer have to look at? Whoever can state this reason recognises the pattern in new tasks. Whoever only knows the code moves the wrong pointer.

## TEXT Level 1: Basics
Think of two people at the two ends of a shelf with records sorted by price. They are looking for two that cost exactly 30 euros together. If the sum is too high, the one on the right goes one step to the left, to a cheaper one. If it is too low, the one on the left goes to a dearer one.

Why is this allowed? If the dearest together with the cheapest is already too expensive, it is too expensive with every other one as well. So it can be crossed off.

## TABLE Key terms
| Variant | Movement | Example |
| From both ends | Towards each other | Pair with a sum |
| Read and write | Both forward, one faster | Remove duplicates |
| Slow and fast | One and two steps | Cycle in a list |
| Two inputs | One pointer each | Merge sorted lists |
| Three parts | Left, middle, right | Sort three values |

## CODE First example
Pair with a given sum in a sorted array. The steps show how the pointers approach each other.
```java
public class Main {
    static int[] pair(int[] sorted, int target) {
        int left = 0;
        int right = sorted.length - 1;
        while (left < right) {
            int sum = sorted[left] + sorted[right];
            System.out.println(sorted[left] + " + " + sorted[right] + " = " + sum);
            if (sum == target) return new int[] {left, right};
            if (sum > target) right--;
            else left++;
        }
        return new int[0];
    }

    public static void main(String[] args) {
        int[] found = pair(new int[] {4, 7, 11, 19, 25}, 30);
        System.out.println(Arrays.toString(found));
    }   // 4 + 25 = 29, 7 + 25 = 32, 7 + 19 = 26, 11 + 19 = 30, then [2, 3]
}
```

## STEPS Level 2: Working knowledge
How to recognise and use it:
1. The data is sorted, or it may be sorted.
2. A pair, a triple or a comparison of two ends is wanted.
3. Decide on the start: both ends, or both at the front.
4. Formulate: "If this holds, element x can never be part of the solution." Then move past x.
5. Determine the end: left < right for pairs, left <= right if a single element counts too.
6. For duplicates: skip equal values after a hit.
7. Complexity: both pointers together make at most n steps, thus O(n). Sorting beforehand makes it O(n log n).

For triples: fix one element and search for the pair in the rest. That gives O(n²) instead of O(n³).

## DIAGRAM Which pointer moves
Compare both ends -> Sum too large : 4 + 25
Compare both ends -> Sum too small : other case
Compare both ends -> Found : equal
Sum too large -> Right goes left : largest is out
Sum too small -> Left goes right : smallest is out
Right goes left -> Compare again : next
Left goes right -> Compare again : next

## TEXT Level 3: Advanced
Sorting destroys the original positions. If the task asks for indices, sort pairs of value and index or use a map: value to index, O(n) time and memory. For the unsorted task "two numbers with a sum", the map is the better solution.

The container problem needs a different reason. Between two walls, the amount of water is width times the lower wall. If you move the higher wall inwards, the width shrinks, and the height remains limited by the lower one: it can only get worse. So the lower one moves.

In place with three areas: values smaller than the pivot to the left, larger to the right, equal in the middle. If you swap from the right, the element that arrives has not been checked, so the middle pointer stays. From the left it has been checked, so it moves on. This detail decides whether it is correct.

Merging two sorted arrays into the first, which has space at the end: from the back, so that nothing is overwritten.

Slow and fast pointers find the middle of a list and a cycle without knowing the length.

The sum of two large int values can overflow; calculate in long.

## CODE Production example
Merging two sorted streams of plays from two regions into one, without sorting again. Databases work in the same way with a merge join.
```java
record Play(Instant at, String song) {}

class PlayMerger {
    static List<Play> merge(List<Play> a, List<Play> b) {
        List<Play> result = new ArrayList<>(a.size() + b.size());
        int i = 0;
        int j = 0;
        while (i < a.size() && j < b.size()) {
            // with the same time, the first region comes first: stable
            if (!b.get(j).at().isBefore(a.get(i).at())) result.add(a.get(i++));
            else result.add(b.get(j++));
        }
        result.addAll(a.subList(i, a.size()));
        result.addAll(b.subList(j, b.size()));
        return result;
    }

    /** Numbers contained in both sorted arrays, each one once. */
    static List<Long> inBoth(long[] a, long[] b) {
        List<Long> result = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < a.length && j < b.length) {
            if (a[i] < b[j]) i++;
            else if (a[i] > b[j]) j++;
            else {
                long value = a[i];
                result.add(value);
                while (i < a.length && a[i] == value) i++;
                while (j < b.length && b[j] == value) j++;
            }
        }
        return result;
    }
}
```

## TABLE This or that
| Task | Way | Time and memory |
| Pair in sorted data | Two pointers | O(n), O(1) |
| Pair in unsorted data | HashMap | O(n), O(n) |
| Indices are asked | HashMap | O(n), O(n) |
| Section with a condition | Sliding window | O(n) |
| Small set in a large one | Binary search for each | O(m log n) |

## TEXT Level 4: Architect
Merging sorted data is the principle behind large systems. Log-structured databases merge sorted files, search engines intersect sorted lists of documents, and an export of two sources can be compared line by line if both are sorted. The advantage: memory remains constant, however large the data is.

So if you have to compare two systems with a hundred million rows, do not load both into maps. Export both sorted by the key and walk through them with two pointers.

## TEXT A design decision
The stock of songs in two systems has to be compared every night, 80 million rows each. Option one: load one into a HashMap. Option two: query the other system for each row. Option three: read both sorted and compare in step.

Option one needs about ten gigabytes. Option two makes 80 million calls. The team chooses option three: a few megabytes and one pass. Both queries need an index on the key, so that the sorting costs nothing.

## LIST Common mistakes
- Unsorted data. Wrong result without an error. Sort or use a map.
- Moving the wrong pointer. Solutions are skipped. State the reason.
- left <= right for pairs. An element with itself. left < right.
- Not skipping duplicates. Same triple several times. Move past equal ones.
- Losing the indices by sorting. Wrong positions. Take the index along.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | When does it work? | Sorted, or both ends |
| Working | Why O(n)? | Each step excludes one element |
| Advanced | Why does the lower wall move? | The higher one can only get worse |
| Architect | Compare two huge exports? | Both sorted, in step |

## LIST Remember
- Each step excludes something for certain.
- Sorted data is usually the condition.
- No additional memory.
- Read and write for in place.
- For indices, prefer a map.

# Questions

## THEORY HARD
In a sorted array, you look for two numbers with the sum `target`. The pointers stand at the two ends, and the sum is too large. Prove that you may move the right pointer without missing a solution.
ANSWER: The left pointer stands on the smallest value that is still possible. If the right value together with this smallest one is already too large, then it is also too large together with every other remaining value, since all of these are at least as large. So the right value cannot belong to any solution and may be excluded. With a sum that is too small, the same reasoning applies to the left value.
WHY: Such a proof by exclusion is the core of the technique. It fails if the data is not sorted, since then a smaller partner could come later. So for unsorted data, use a `HashMap`.

## MULTIPLE_CHOICE HARD
Walls of different heights stand in a row. Two of them are to form a container that holds as much water as possible (width times the lower height). The pointers stand on both ends. Which one moves?
OPTIONS:
( ) Always the left one
( ) The one with the higher wall
( ) Both at the same time
(*) The one with the lower wall
ANSWER: The lower wall limits the height. If the higher one moved, the width would shrink, while the height could not rise above the lower wall. So no better solution can be found with this lower wall.
WHY: Each step thereby excludes one wall, which gives O(n) instead of O(n²). With equal heights, it does not matter which one moves.

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        int[] a = {2, 0, 1, 2, 0};
        int low = 0, mid = 0, high = a.length - 1, steps = 0;
        while (mid <= high) {
            steps++;
            if (a[mid] == 0) {
                int t = a[low]; a[low] = a[mid]; a[mid] = t;
                low++; mid++;
            } else if (a[mid] == 1) {
                mid++;
            } else {
                int t = a[high]; a[high] = a[mid]; a[mid] = t;
                high--;
            }
        }
        System.out.println(Arrays.toString(a) + " " + low + " " + high + " " + steps);
    }
}
```
ANSWER: `[0, 0, 1, 2, 2] 2 2 5`. The values 0, 1 and 2 are sorted in a single pass. At the end, `low` points to the first 1 and `high` to the last one. Each step finishes exactly one element, so there are 5 steps.
WHY: When swapping with `high`, `mid` remains, because the element from the right has not been checked yet. When swapping with `low`, a checked element arrives, so `mid` may move on. This task is known as the Dutch national flag problem.

## CODING MEDIUM
Write a method `boolean isPalindrome(String text)` that ignores upper and lower case and all characters that are neither letters nor digits. Do not create a new text.
ANSWER: Two pointers from outside to inside. Each one first skips characters that do not count, then the two are compared. Time O(n), memory O(1).
WHY: An empty text, or one without letters, counts as a palindrome. The version with `replaceAll`, `toLowerCase` and `reverse` is shorter but creates several copies. Comparing by `char` is not correct for characters that consist of two `char` values, which should be mentioned.
EXAMPLE:
```java
class Palindromes {
    static boolean isPalindrome(String text) {
        int left = 0;
        int right = text.length() - 1;
        while (left < right) {
            if (!Character.isLetterOrDigit(text.charAt(left))) left++;
            else if (!Character.isLetterOrDigit(text.charAt(right))) right--;
            else if (Character.toLowerCase(text.charAt(left++))
                    != Character.toLowerCase(text.charAt(right--))) return false;
        }
        return true;
    }
}
```

## CODING HARD
Find all different triples in an `int` array whose sum is 0. The array is not sorted and may contain duplicates. No triple may occur twice in the result.
ANSWER: Sort, fix the first number, and search for the other two with two pointers in the rest. Duplicates are skipped for the first number and after each hit. Time O(n²), additional memory apart from the result only for sorting.
WHY: Skipping is the difficult part. If equal first numbers were not skipped, triples would occur twice. If the first number is greater than 0, one can stop, as all further ones are positive too. The sum is calculated as `long`, since three large values can overflow.
EXAMPLE:
```java
class Triples {
    static List<List<Integer>> withSumZero(int[] numbers) {
        int[] a = numbers.clone();
        Arrays.sort(a);
        List<List<Integer>> result = new ArrayList<>();
        for (int first = 0; first < a.length - 2 && a[first] <= 0; first++) {
            if (first > 0 && a[first] == a[first - 1]) continue;
            int left = first + 1;
            int right = a.length - 1;
            while (left < right) {
                long sum = (long) a[first] + a[left] + a[right];
                if (sum < 0) left++;
                else if (sum > 0) right--;
                else {
                    result.add(List.of(a[first], a[left], a[right]));
                    left++;
                    while (left < right && a[left] == a[left - 1]) left++;
                    right--;
                }
            }
        }
        return result;
    }
}
```

# Subtopic: Arrays and strings › Sliding window

# Lesson

## TEXT Big picture
Which hour of the day had the most plays? What is the longest part of a text without a repeated letter? Such questions concern connected sections. The obvious way calculates each section anew, although two neighbouring ones are nearly the same. The sliding window uses this: when it moves by one place, one element comes in and one goes out. Everything else remains. Loops within loops become a single pass. The pattern is also the basis of rate limits and moving averages, and so you meet it not only in interviews.

## TEXT Level 1: Basics
Think of a train window through which you see exactly five houses. When the train moves on, a new house appears on the right, and one disappears on the left. If you want to know how many red ones are visible, you do not count all five again. You only look at the new one and the one that disappeared.

There are two kinds: a window of fixed width, and one that becomes wider and narrower as needed.

## TABLE Key terms
| Term | Meaning | Example |
| Fixed window | Always the same width | Average over 7 days |
| Variable window | Grows and shrinks | Longest without repetition |
| State | What we know about the content | Sum, counters |
| Valid | The condition is met | No letter twice |
| Expand | Right edge moves | Element comes in |
| Shrink | Left edge moves | Element goes out |

## CODE First example
Fixed window: the largest sum of three neighbouring values. Each step is one addition and one subtraction.
```java
public class Main {
    static long bestSum(int[] plays, int width) {
        if (width < 1 || plays.length < width) throw new IllegalArgumentException();
        long sum = 0;
        for (int i = 0; i < width; i++) sum += plays[i];
        long best = sum;
        for (int right = width; right < plays.length; right++) {
            sum += plays[right] - plays[right - width];     // one in, one out
            best = Math.max(best, sum);
        }
        return best;
    }

    public static void main(String[] args) {
        System.out.println(bestSum(new int[] {4, 1, 7, 9, 2, 3}, 3));   // 18
    }
}
```

## STEPS Level 2: Working knowledge
The variable window always has the same form:
1. For each right edge: take the element into the state.
2. As long as the window is not valid: take the left element out and move the left edge.
3. The window is now valid. Compare it with the best one so far.

For "shortest section that fulfils something" it is the reverse:
4. Take the right element in.
5. As long as the condition is fulfilled: note the length, then take the left one out.

What the state is:
6. Sum: a number.
7. No duplicates: a set, or the last position of each character.
8. At most k different ones: a map from element to number.
9. Every element comes in once and goes out at most once: O(n).

## DIAGRAM The window moves
Next element on the right -> Update the state : comes in
Update the state -> Valid : check
Valid -> Shrink on the left : no
Shrink on the left -> Valid : check again
Valid -> Compare with the best : yes
Compare with the best -> Next element on the right : go on

## TEXT Level 3: Advanced
The pattern needs a condition with a direction: if a window is not valid, no larger window around it may be valid. For "sum at most k" this holds only if there are no negative numbers. With negative ones, a longer section can suddenly fit again, and the window misses it. Then prefix sums are right.

"Exactly k different ones" has no such direction. The trick: exactly k is "at most k" minus "at most k - 1".

When counting sections, for each right edge all starts from left to right are valid: that is right - left + 1 sections.

The maximum within a fixed window cannot be updated by adding and subtracting: if the largest goes, which one is next? A double-ended queue holds the candidates in descending order. A new element removes all smaller ones at the back, since they can never be the maximum again. Each element goes in and out once: O(n).

For texts with a known alphabet, an int array as a counter is faster than a map.

When checking whether two counters are equal, do not compare all of them at each step. Keep the number of characters that already fit.

## CODE Production example
The hour with the most plays, from events that are sorted by time. The window is measured in time and not in elements.
```java
record Peak(Instant from, int plays) {}

class PeakFinder {
    /** Times must be sorted. The window contains everything less than 'width' apart. */
    static Optional<Peak> busiest(List<Instant> times, Duration width) {
        Peak best = null;
        int left = 0;
        for (int right = 0; right < times.size(); right++) {
            Instant earliest = times.get(right).minus(width);
            while (!times.get(left).isAfter(earliest)) left++;
            int plays = right - left + 1;
            if (best == null || plays > best.plays()) {
                best = new Peak(times.get(left), plays);
            }
        }
        return Optional.ofNullable(best);
    }

    /** Largest value in each window of the given width, O(n). */
    static List<Integer> maxima(int[] values, int width) {
        List<Integer> result = new ArrayList<>();
        Deque<Integer> candidates = new ArrayDeque<>();          // indices, values descending
        for (int right = 0; right < values.length; right++) {
            while (!candidates.isEmpty() && values[candidates.peekLast()] <= values[right]) {
                candidates.pollLast();
            }
            candidates.addLast(right);
            if (candidates.peekFirst() <= right - width) candidates.pollFirst();
            if (right >= width - 1) result.add(values[candidates.peekFirst()]);
        }
        return result;
    }
}
```

## TABLE This or that
| Task | Way | Reason |
| Longest section with a condition | Variable window | Grow, then shrink |
| Sum of k neighbours | Fixed window | One in, one out |
| Maximum in each window | Deque | Cannot subtract a maximum |
| Sum equals k, with negatives | Prefix sums and map | Window has no direction |
| Subsequence with gaps | Dynamic programming | Not connected |

## TEXT Level 4: Architect
In operation, sliding windows appear as rate limits: at most 100 requests per minute. A fixed counter per minute is simple but allows 200 within two seconds around the change of the minute. A log of all times is exact but needs memory per request. A usual compromise weights the previous minute by its share. Decide how exact it has to be before choosing the most expensive variant.

Stream systems such as Kafka Streams and Flink offer windows ready-made. The difficult question there is a different one: what happens with events that arrive late?

## TEXT A design decision
Suspicious listeners should be noticed: more than 500 plays within any 60 minutes. Option one: count per full hour. Option two: a sliding window over the sorted times of each listener at night. Option three: a stream system in real time.

Option one overlooks 400 plays before and 400 after the full hour. The team chooses option two, as a reaction on the next day is enough. Option three would be right if the account had to be blocked at once.

## LIST Common mistakes
- Window with negative numbers. Wrong result. Prefix sums.
- if instead of while when shrinking. Window remains invalid. while.
- Length calculated wrongly. One too few. right - left + 1.
- Noting the best one before shrinking. Invalid window counted. Afterwards.
- Moving the left edge backwards. With remembered positions. Math.max.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which tasks fit? | Connected section, best or longest |
| Working | Why O(n) with two loops? | Each element in and out once |
| Advanced | When does it fail? | Negative numbers, no direction |
| Architect | How do you limit requests? | Fixed, sliding, exactness and memory |

## LIST Remember
- One in, one out.
- Shrink until it is valid.
- The condition needs a direction.
- Each element moves at most twice.
- Maximum needs a deque.

# Questions

## THEORY MEDIUM
The code for a variable window has a `while` loop within a `for` loop. Why is it still O(n)?
ANSWER: The left edge only ever moves forward and can never pass the right one. So over the whole run, the inner loop makes at most n steps, no matter how they are spread over the outer runs. The right edge makes n steps. Together that is at most 2n, thus O(n).
WHY: Here you do not count per run of the outer loop but in total. This is the same idea as with the amortised cost of `ArrayList.add`. It would be different if the left edge were set back to the beginning for each new right edge.

## THEORY HARD
Why does the sliding window not work for "longest section whose sum is at most k" if the array contains negative numbers? Give a counterexample.
ANSWER: The method shrinks as soon as the sum is too large, assuming that expanding can never make it valid again. With negative numbers this is wrong. Example: `[5, -4, 1]` with k = 2. With 5, the sum is too large, so the window lets go of the 5. Then it finds `[-4, 1]` with length 2. But the whole array has the sum 2 and length 3.
WHY: The condition needs a direction: if a section is invalid, each larger one around it must be invalid too. With non-negative numbers this holds. Otherwise prefix sums help, for this task with an additional monotonic structure in O(n) or O(n log n).

## MULTIPLE_CHOICE MEDIUM
For which task is a sliding window NOT suitable?
OPTIONS:
( ) Highest average temperature over 7 consecutive days
( ) Shortest section of positive numbers with a sum of at least 100
(*) Longest increasing subsequence with gaps allowed
( ) Longest section of a text with at most two different letters
ANSWER: With gaps, the elements are not connected. A window always describes a continuous section. The longest increasing subsequence is solved with dynamic programming, or with binary search in O(n log n).
WHY: The words "subarray" or "substring" indicate a window, "subsequence" speaks against it. In the second task it is important that the numbers are positive.

## CODE_OUTPUT HARD
What is printed?
```java
public class Main {
    public static void main(String[] args) {
        int[] a = {2, 1, 3, 1, 1, 4};
        int limit = 5, left = 0, sum = 0, best = 0, count = 0;
        for (int right = 0; right < a.length; right++) {
            sum += a[right];
            while (sum > limit) sum -= a[left++];
            best = Math.max(best, right - left + 1);
            count += right - left + 1;
        }
        System.out.println(best + " " + count + " " + left + " " + sum);
    }
}
```
ANSWER: `3 13 4 5`. The longest section with a sum of at most 5 has three elements, for example `1, 3, 1`. `count` gives the number of all valid sections: 1 + 2 + 2 + 3 + 3 + 2 = 13. At the end, the window is `1, 4` with the start 4 and the sum 5.
WHY: `right - left + 1` is both the length of the window and the number of valid sections that end at `right`. The second use is a common trick in tasks that ask "how many".

## CODING MEDIUM
Given positive numbers and a target. Return the length of the shortest connected section whose sum is at least the target, or 0 if there is none.
ANSWER: Expand on the right. As long as the sum is sufficient, note the length and shrink on the left. Time O(n), memory O(1).
WHY: For "shortest", the length is noted within the `while` loop, as the window is valid there. For "longest", it is noted after it. The sum is a `long`, as it can exceed the range of `int`. The method relies on positive numbers.
EXAMPLE:
```java
class ShortestSection {
    static int atLeast(int[] numbers, long target) {
        if (target <= 0) throw new IllegalArgumentException("target must be positive");
        int best = Integer.MAX_VALUE;
        long sum = 0;
        int left = 0;
        for (int right = 0; right < numbers.length; right++) {
            sum += numbers[right];
            while (sum >= target) {
                best = Math.min(best, right - left + 1);
                sum -= numbers[left++];
            }
        }
        return best == Integer.MAX_VALUE ? 0 : best;
    }
}
```

## CODING HARD
Write a method that returns the length of the longest section of a list of songs that contains at most `k` different artists.
ANSWER: A variable window with a map from artist to number within the window. If there are more than `k` keys, the left edge moves until one artist disappears. Time O(n), memory O(k).
WHY: The key must be removed when its number falls to 0, otherwise `size()` counts artists who are no longer in the window. `merge` with a function that returns `null` does this in one line. For "exactly k", calculate the number of sections with at most k minus those with at most k - 1.
EXAMPLE:
```java
class ArtistWindow {
    static int longest(List<String> artists, int k) {
        Map<String, Integer> inWindow = new HashMap<>();
        int left = 0;
        int best = 0;
        for (int right = 0; right < artists.size(); right++) {
            inWindow.merge(artists.get(right), 1, Integer::sum);
            while (inWindow.size() > k) {
                inWindow.merge(artists.get(left++), -1,
                        (old, minus) -> old + minus == 0 ? null : old + minus);
            }
            best = Math.max(best, right - left + 1);
        }
        return best;
    }
}
```

## SCENARIO MEDIUM
Your API permits 100 requests per minute and customer. The counter is reset at each full minute. A partner sends 100 requests at 12:00:59 and another 100 at 12:01:00, and the service falters. Which possibilities are there, and what do you choose?
ANSWER: The fixed counter only limits per calendar minute, not per any 60 seconds. Possibilities:
- Exact window: store the time of each request of the last 60 seconds. Correct, but up to 100 entries per customer.
- Weighted window: two counters, for this and the previous minute. The previous one counts by the share that still lies within the 60 seconds. Very little memory, small deviation.
- Token bucket: tokens are refilled evenly, and the size of the bucket limits the peak.
I would choose the token bucket, since the actual problem is the peak: for example a bucket of 20 with refilling at 100 per minute.
- With several instances, the counter belongs in a shared store such as Redis, changed in one step.
- The answer is 429 with `Retry-After`, so that the partner can react properly.
WHY: First clarify what is to be protected. If it is a matter of billing by quantity, the fixed counter is sufficient. If it is a matter of load, the peak must be limited.

# Subtopic: Arrays and strings › Prefix sums

# Lesson

## TEXT Big picture
How many plays were there from the 3rd to the 17th of the month? And from the 5th to the 9th? If every question adds up all days again, a thousand questions over a million values become slow. Prefix sums calculate once how much there was from the beginning up to each point. After that, every question is a single subtraction. Together with a map, the same idea answers a second kind of question: how many sections have exactly a certain sum? This works with negative numbers too, where the sliding window fails.

## TEXT Level 1: Basics
Think of the mileage counter of a car. If you want to know how far you drove on Wednesday, you do not add up the single journeys. You take the reading on Wednesday evening minus the one on Tuesday evening.

The array of the prefix sums is a list of all readings. Every section is a difference of two readings.

## TABLE Key terms
| Term | Meaning | Example |
| Prefix sum | Sum from the start to a point | Reading of the counter |
| Leading zero | Reading before the first journey | prefix[0] = 0 |
| Range query | Question about a section | Sum from 3 to 7 |
| Difference array | Reverse: only changes | Plus at the start, minus at the end |
| Remainder | Prefix sum modulo k | Divisible sections |

## CODE First example
One place more than values, with 0 at the start. Then there is no special case for the first position.
```java
public class Main {
    static long[] prefix(int[] values) {
        long[] sums = new long[values.length + 1];
        for (int i = 0; i < values.length; i++) sums[i + 1] = sums[i] + values[i];
        return sums;
    }

    /** from inclusive, to exclusive */
    static long sum(long[] prefix, int from, int to) {
        return prefix[to] - prefix[from];
    }

    public static void main(String[] args) {
        long[] p = prefix(new int[] {5, 2, 8, 1});
        System.out.println(Arrays.toString(p));             // [0, 5, 7, 15, 16]
        System.out.println(sum(p, 1, 3) + " " + sum(p, 0, 4));   // 10 16
    }
}
```

## STEPS Level 2: Working knowledge
Three uses:
1. Many questions about sums: calculate once in O(n), answer each in O(1).
2. Number of sections with the sum k: while going through, count how often each prefix sum has occurred. For the current sum s, add the number of s - k.
3. Many changes of whole ranges: a difference array. Plus at the start, minus after the end, and add up once at the end.

Points to note:
4. Use long. Sums exceed int quickly.
5. Begin with the sum 0, occurred once. Otherwise sections from the start are missing.
6. First look up, then enter the current sum. Otherwise an empty section counts for k = 0.
7. If the values change constantly, prefix sums are the wrong choice.

## DIAGRAM Count sections with the sum k
Next value -> Running sum s : add
Running sum s -> Look up s minus k : how often before
Look up s minus k -> Result : add the number
Look up s minus k -> Enter s : in the map
Enter s -> Next value : go on

## TEXT Level 3: Advanced
Why the map works: a section from i to j has the sum prefix[j] - prefix[i]. It is k exactly if prefix[i] = prefix[j] - k. So for each end, one only needs to know how many beginnings fit.

Many tasks can be converted. "Same number of 0 and 1": count 0 as -1 and look for the sum 0. "Sum divisible by k": two prefix sums with the same remainder. In Java, % can be negative, so use Math.floorMod.

For the longest section, store the first position of each sum instead of the number.

In two dimensions: the sum of a rectangle from four values. The large one minus top minus left plus the corner, which was subtracted twice.

It works for each operation that can be undone: sum, XOR, and product without zeros. It does not work for the maximum, as you cannot take a value out of a maximum. For this, there is the sparse table, or the segment tree.

If values change between the questions, a Fenwick tree helps: change and question both in O(log n).

With double values, the difference of large sums is inexact. Add up in whole units, such as cents.

## CODE Production example
How many listeners were online at the same time? Each session changes the number only at its start and its end. For a million sessions and 1,440 minutes, that is a million steps instead of hundreds of millions.
```java
record Session(int fromMinute, int toMinute) {}      // to is exclusive

class OnlineCurve {
    static final int MINUTES = 24 * 60;

    static int[] perMinute(List<Session> sessions) {
        int[] change = new int[MINUTES + 1];
        for (Session session : sessions) {
            int from = Math.max(0, session.fromMinute());
            int to = Math.min(MINUTES, session.toMinute());
            if (from >= to) continue;
            change[from]++;
            change[to]--;
        }
        int[] online = new int[MINUTES];
        int current = 0;
        for (int minute = 0; minute < MINUTES; minute++) {
            current += change[minute];
            online[minute] = current;
        }
        return online;
    }

    static long sectionsWithSum(int[] values, long target) {
        Map<Long, Integer> seen = new HashMap<>();
        seen.put(0L, 1);                                   // the empty beginning
        long sum = 0;
        long count = 0;
        for (int value : values) {
            sum += value;
            count += seen.getOrDefault(sum - target, 0);
            seen.merge(sum, 1, Integer::sum);
        }
        return count;
    }
}
```

## TABLE This or that
| Situation | Structure | Question and change |
| Values fixed, many sums | Prefix sums | O(1), change O(n) |
| Values change, sums | Fenwick tree | O(log n) each |
| Values change, maximum | Segment tree | O(log n) each |
| Many range changes, one evaluation | Difference array | Change O(1), evaluation O(n) |
| Only one question | Simple loop | O(n) |

## TEXT Level 4: Architect
The same idea is found in databases as a table of running totals: the state of an account at the end of each month. A question about a period then needs two rows instead of millions. The price is that a later correction changes all following totals. So only store them for closed periods.

In SQL, sum(...) over (order by ...) calculates running totals directly. This is often enough, without a table of your own.

Metrics systems work like this as well: a counter only ever increases, and the rate is the difference of two readings. This is why a counter is more robust than single values. If a reading is lost, the total remains right.

## TEXT A design decision
Artists see their plays for any period, over five years. Option one: count the single plays for each question. Option two: a table with plays per day. Option three: per day and in addition a running total.

With option two, a question needs at most about 1,800 rows, which takes milliseconds. The team chooses option two. Option three would be faster still but makes every correction complicated, and nobody would notice the gain.

## LIST Common mistakes
- No leading zero. Special case for the start. Array with n + 1 places.
- int for sums. Overflow. long.
- Forgetting seen.put(0, 1). Sections from the start are missing. Enter it.
- Remainder with negative numbers. Wrong key. Math.floorMod.
- Prefix sums with constant changes. Everything calculated anew. Fenwick tree.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you get the sum of a section? | Difference of two prefix sums |
| Working | Why n + 1 places? | No special case at the start |
| Advanced | How many sections have the sum k? | Map with earlier sums |
| Architect | Store running totals in the database? | Corrections, closed periods |

## LIST Remember
- Section equals difference.
- Leading zero.
- The map answers "how many with the sum k".
- Difference array for range changes.
- Works only if the operation can be undone.

# Questions

## THEORY MEDIUM
What is a difference array, and how is it related to prefix sums? Name a task for which it fits.
ANSWER: It does not store the values but the change from one position to the next. To add x to a whole range, you only need two entries: plus x at the start and minus x after the end. At the end, the prefix sums of the changes give the actual values. This fits when many ranges are changed and the result is needed once, for example the number of guests per day from a list of bookings.
WHY: m changes of ranges with n positions cost O(m + n) instead of O(m · n). If the values are needed after each change, the method brings nothing, since the adding up would be necessary each time.

## THEORY HARD
Why can the sum of any section be answered in O(1) with prefix sums, but not the maximum? What do you use for the maximum if the values do not change?
ANSWER: The sum can be undone: the sum up to the end minus the sum up to the start leaves exactly the section. With the maximum, there is no such reversal. If the maximum up to position 9 is 50, one does not know whether the 50 lies within the section or before it. For fixed values, a sparse table helps: for each position it stores the maximum of the next 1, 2, 4, 8, ... values. Two overlapping blocks then cover every section, thus O(1) per question with O(n log n) preparation.
WHY: Overlapping is harmless with the maximum, since counting an element twice changes nothing. For the sum it would be wrong. So the property of the operation determines the structure.

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        int[] a = {1, -1, 2, 0, -2, 2};
        Map<Integer, Integer> seen = new HashMap<>();
        seen.put(0, 1);
        int sum = 0, count = 0;
        for (int x : a) {
            sum += x;
            count += seen.getOrDefault(sum - 2, 0);
            seen.merge(sum, 1, Integer::sum);
        }
        System.out.println(count + " " + new TreeMap<>(seen));
    }
}
```
ANSWER: `7 {0=3, 1=1, 2=3}`. The running sums are 1, 0, 2, 2, 0, 2. A section with the sum 2 ends wherever the running sum is 2, once for each earlier running sum of 0. At the third value there have been two of them (the empty beginning and the second value), at the fourth still two, at the last one three. 2 + 2 + 3 = 7.
WHY: The entry for 0 at the start stands for the empty beginning. The zero in the array causes the same section to count once with and once without it.

## CODING MEDIUM
Given an array of 0 and 1. Return the length of the longest connected section with the same number of zeros and ones.
ANSWER: Count each 0 as -1. Then the section sought has the sum 0, that is, the running sum is the same before and after it. For each sum, the first position is stored; the distance to it is the length. Time O(n), memory O(n).
WHY: For "longest", only the first position counts, so `putIfAbsent` and never overwrite. The entry of the sum 0 at position 0 covers sections from the beginning. Trying all sections would be O(n²).
EXAMPLE:
```java
class Balanced {
    static int longest(int[] bits) {
        Map<Integer, Integer> firstAt = new HashMap<>();
        firstAt.put(0, 0);
        int balance = 0;
        int best = 0;
        for (int i = 0; i < bits.length; i++) {
            balance += bits[i] == 1 ? 1 : -1;
            Integer first = firstAt.putIfAbsent(balance, i + 1);
            if (first != null) best = Math.max(best, i + 1 - first);
        }
        return best;
    }
}
```

## SCENARIO MEDIUM
A dashboard shows the revenue for any period. It adds up the bookings of the period in SQL, which takes 12 seconds with 300 million rows. A colleague suggests storing a running total with each booking. What do you think of it, and what do you propose?
ANSWER: The idea is right: a period is then the difference of two values. But a running total per booking has serious disadvantages. Each booking has to read and lock the previous one, so bookings can only be made one after the other. A correction in the past changes all the following rows.
My proposal is a table with the revenue per day (and per shop, if this is filtered):
- A year is then 365 rows, which are added up in milliseconds.
- A job fills it, and the current day is calculated live from the bookings.
- Corrections only concern one row; affected days are calculated anew.
- A nightly comparison between the total of the table and the bookings discovers deviations.
- An index on the date as a first step often already helps for short periods.
WHY: One need not use the fastest structure but the simplest that is fast enough. Totals per day are a compromise between single values and running totals.
