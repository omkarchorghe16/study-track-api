# Topic: Data Structures and Algorithms

# Subtopic: Recursion and backtracking

# Lesson

## TEXT Big picture
Some tasks contain themselves in a smaller form. A folder contains folders, an expression contains expressions, and the arrangements of five songs consist of one song and the arrangements of the other four. Recursion writes this down directly: solve the smaller task and add your part. Backtracking builds on it. It tries a decision, goes on, and takes it back if it leads nowhere. In this way, all possibilities can be examined without writing a loop for each level. The art lies in recognising dead ends early, since otherwise the number of possibilities explodes.

## TEXT Level 1: Basics
Think of a maze. At each fork you choose a way and make a chalk mark. If you come to a dead end, you go back to the last fork, wipe out the mark, and try the next way.

You need three things: a way to recognise the exit, a list of the possible ways at each fork, and care in wiping out the marks. If you forget the last, the maze is soon full of false marks.

## TABLE Key terms
| Term | Meaning | Example |
| Base case | Ends without a further call | Empty list |
| Recursive step | Smaller version of the task | The rest without the first |
| Call stack | Open calls with their variables | One frame per level |
| Backtracking | Try, go on, take back | Maze |
| Pruning | Give up branches early | Sum already too large |
| State | What has been chosen so far | Current playlist |

## CODE First example
All subsets of a list. Each song is either in it or not, and after the call the choice is taken back.
```java
public class Main {
    static void subsets(List<String> songs, int index, List<String> chosen, List<List<String>> result) {
        if (index == songs.size()) {
            result.add(List.copyOf(chosen));             // a copy, as chosen continues to change
            return;
        }
        subsets(songs, index + 1, chosen, result);       // without this song
        chosen.add(songs.get(index));
        subsets(songs, index + 1, chosen, result);       // with this song
        chosen.removeLast();                             // take back
    }

    public static void main(String[] args) {
        List<List<String>> result = new ArrayList<>();
        subsets(List.of("A", "B", "C"), 0, new ArrayList<>(), result);
        System.out.println(result);     // [[], [C], [B], [B, C], [A], [A, C], [A, B], [A, B, C]]
    }
}
```

## STEPS Level 2: Working knowledge
Writing a recursion:
1. What exactly does the method return? Write it down in one sentence.
2. Which is the smallest input? Answer it directly.
3. Assume that the method already works for smaller inputs. How do you form the answer from that?
4. Check that each call really becomes smaller.

Backtracking always has this form:
5. Finished? Store a copy of the solution.
6. For each possible choice: is it permitted? If not, skip.
7. Choose, call recursively, take back.

Typical variants:
8. Subsets and combinations: pass a start index, so that each is created only once.
9. Permutations: remember which ones have been used.
10. Avoid duplicates: sort, and skip equal ones on the same level.

## DIAGRAM Try and take back
Choose an option -> Permitted : check
Permitted -> Next level : yes
Permitted -> Next option : no
Next level -> Complete : all chosen
Complete -> Store a copy : solution
Next level -> Take back : dead end
Take back -> Next option : go on
Next option -> Choose an option : repeat

## TEXT Level 3: Advanced
The effort is the number of nodes in the tree of calls times the work per node. Subsets: 2ⁿ. Permutations: n!. With 20 elements that is a million and 2.4 trillion. This tells you up to which size it is possible at all.

Pruning decides. Check as early as possible, and try the choice with the fewest possibilities first. In Sudoku, this reduces the search from hours to milliseconds. In optimisation, one calculates a limit: if even the best case of this branch is worse than what was already found, give it up.

If the same partial task occurs several times, remember the result. Then recursion becomes dynamic programming.

Java does not optimise tail recursion. Each call occupies a frame, and the default size of the stack of 512 kilobytes to 1 megabyte is enough for about 10,000 to 50,000 simple calls. For depths that depend on data, use a loop with a stack of your own.

Each recursion can be written as a loop. If the call is the last step, it is simple. Otherwise you need a stack that stores where to continue.

For permutations and combinations, bits are a compact state: an int in which bit i says whether element i has been used.

## CODE Production example
A setlist for a concert: songs whose lengths add up to exactly the available time, with at most a given number of songs. Sorting makes pruning possible, and a limit of the solutions protects against endless results.
```java
record Song(String title, int seconds) {}

class SetlistFinder {
    private final List<Song> songs;
    private final int maxSongs;
    private final int maxResults;

    SetlistFinder(List<Song> songs, int maxSongs, int maxResults) {
        if (songs.stream().anyMatch(song -> song.seconds() <= 0)) {
            throw new IllegalArgumentException("length must be positive");
        }
        this.songs = songs.stream().sorted(Comparator.comparingInt(Song::seconds)).toList();
        this.maxSongs = maxSongs;
        this.maxResults = maxResults;
    }

    List<List<String>> find(int seconds) {
        List<List<String>> results = new ArrayList<>();
        search(0, seconds, new ArrayDeque<>(), results);
        return results;
    }

    private void search(int from, int remaining, Deque<String> chosen, List<List<String>> results) {
        if (remaining == 0) {
            results.add(List.copyOf(chosen));
            return;
        }
        if (chosen.size() == maxSongs) return;
        for (int i = from; i < songs.size() && results.size() < maxResults; i++) {
            Song song = songs.get(i);
            if (song.seconds() > remaining) return;          // all further ones are longer
            chosen.addLast(song.title());
            search(i + 1, remaining - song.seconds(), chosen, results);
            chosen.removeLast();
        }
    }
}
```

## TABLE This or that
| Task | Way | Reason |
| Nested data | Recursion | Same structure |
| All solutions | Backtracking | Examines everything |
| Only the number or the best | Dynamic programming | Remembers partial tasks |
| Very deep | Loop with a stack | No StackOverflowError |
| Many conditions, large | Constraint solver | Better at pruning |

## TEXT Level 4: Architect
Backtracking in a service needs a brake: a maximum number of steps, a time limit, a limited number of results. The input decides on the running time, and a customer with 60 elements can occupy a core for years.

For timetables, tours and assignments there are finished tools such as Timefold or OR-Tools. They describe conditions instead of a search and give a good solution after a stated time. A search written by yourself is only sensible for small, clear cases.

Regular expressions work with backtracking too. A pattern such as (a+)+b takes exponentially long with certain inputs. Do not accept patterns from users, and check your own.

## TEXT A design decision
Musicians are to be assigned to 40 rehearsals with rooms and wishes. Option one: backtracking of your own. Option two: a solver. Option three: a simple rule, and people correct by hand.

The team first builds option one, which takes seconds with 15 rehearsals and does not finish with 40. It changes to option two with a time limit of 30 seconds. The conditions stand in one place and are changed by the business every month.

## LIST Common mistakes
- No base case, or it is never reached. StackOverflowError. Check that it becomes smaller.
- Storing the list itself instead of a copy. All results empty. List.copyOf.
- Forgetting to take back. Wrong combinations. Directly after the call.
- Pruning too late. Never finishes. Check before the call.
- Recursion for simple loops. Slower and limited. Loop.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What are the two parts? | Base case, smaller step |
| Working | Generate all subsets | In or out, take back, 2ⁿ |
| Advanced | How do you avoid duplicates? | Sort, skip on the same level |
| Architect | Search in a service? | Limits, solver |

## LIST Remember
- Assume that the smaller case is solved.
- Choose, go on, take back.
- Store copies.
- Prune early.
- Estimate the size of the tree first.

# Questions

## THEORY MEDIUM
Estimate the running time of recursive methods by means of the tree of calls: one that calls itself once with n - 1, one that calls itself twice with n - 1, and one that calls itself twice with n / 2 and does n steps of work besides.
ANSWER: Once with n - 1: a chain of n calls, O(n). Twice with n - 1: the number doubles at each of the n levels, O(2ⁿ). Twice with n / 2 and n steps of work: log n levels, with n steps in total on each level, O(n log n), as with merge sort. In each case, the memory for the stack is the depth, not the number of calls: n, n and log n.
WHY: The question "how many nodes does the tree have, and what does each one do?" replaces formulas learnt by heart. If partial tasks are repeated in the tree, as with Fibonacci, remembering the results can reduce an exponential effort to a linear one.

## THEORY HARD
What is pruning in backtracking? Name three kinds, each with an example.
ANSWER: Giving up branches that cannot contain a (better) solution, before examining them. First, violated conditions: in the n queens problem, a square under attack is skipped at once. Second, a limit: when looking for the cheapest solution, a branch is given up if its costs are already higher than the best found so far. Third, symmetry: equal elements are only tried once per level, so that the same combination does not arise several times.
WHY: Pruning does not change the worst case but often decides between milliseconds and years. The order helps too: the choice with the fewest possibilities first, and with a limit, find a good solution as early as possible so that more can be cut off.

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.*;

public class Main {
    static int calls = 0;

    static void combine(int[] a, int from, int rest, Deque<Integer> chosen, List<String> found) {
        calls++;
        if (rest == 0) { found.add(chosen.toString()); return; }
        for (int i = from; i < a.length && a[i] <= rest; i++) {
            if (i > from && a[i] == a[i - 1]) continue;
            chosen.addLast(a[i]);
            combine(a, i + 1, rest - a[i], chosen, found);
            chosen.removeLast();
        }
    }

    public static void main(String[] args) {
        List<String> found = new ArrayList<>();
        combine(new int[] {1, 2, 2, 3}, 0, 5, new ArrayDeque<>(), found);
        System.out.println(found + " " + calls);
    }
}
```
ANSWER: `[[1, 2, 2], [2, 3]] 9`. The combinations with the sum 5 are 1 + 2 + 2 and 2 + 3. Without the line with `continue`, `[2, 3]` would appear twice, once for each of the two twos.
WHY: `i > from` means: the same value may be used on a deeper level (1, 2, 2) but not be tried again on the same level. The array must be sorted for this, both for skipping and for the early end of the loop.

## CODING MEDIUM
Return all orders (permutations) of a list of different songs.
ANSWER: At each position, every song not yet used is tried, then taken back. n! results, each of length n, thus O(n · n!).
WHY: The `boolean` array makes the question "already used?" O(1); `chosen.contains` would be a hidden loop. For 10 songs there are 3.6 million orders, with 13 more than six billion. So one should never return all of them in a service.
EXAMPLE:
```java
class Orders {
    static List<List<String>> of(List<String> songs) {
        List<List<String>> result = new ArrayList<>();
        choose(songs, new boolean[songs.size()], new ArrayList<>(), result);
        return result;
    }

    private static void choose(List<String> songs, boolean[] used, List<String> chosen,
                               List<List<String>> result) {
        if (chosen.size() == songs.size()) {
            result.add(List.copyOf(chosen));
            return;
        }
        for (int i = 0; i < used.length; i++) {
            if (used[i]) continue;
            used[i] = true;
            chosen.add(songs.get(i));
            choose(songs, used, chosen, result);
            chosen.removeLast();
            used[i] = false;
        }
    }
}
```

## CODING HARD
Place n queens on an n × n board so that none attacks another. Return the number of solutions.
ANSWER: One queen per row. For each column, check whether the column and both diagonals are free. Diagonals are recognised by row + column and row - column. The state is stored in three `boolean` arrays, so the check is O(1).
WHY: One queen per row already excludes most arrangements. For n = 8, there are 92 solutions out of more than four billion ways to choose 8 squares. With bits instead of arrays, it becomes many times faster, but the principle remains the same.
EXAMPLE:
```java
class Queens {
    private final int n;
    private final boolean[] column;
    private final boolean[] rising;
    private final boolean[] falling;

    Queens(int n) {
        this.n = n;
        this.column = new boolean[n];
        this.rising = new boolean[2 * n];
        this.falling = new boolean[2 * n];
    }

    int solutions() { return place(0); }

    private int place(int row) {
        if (row == n) return 1;
        int count = 0;
        for (int c = 0; c < n; c++) {
            int up = row + c;
            int down = row - c + n;
            if (column[c] || rising[up] || falling[down]) continue;
            column[c] = rising[up] = falling[down] = true;
            count += place(row + 1);
            column[c] = rising[up] = falling[down] = false;
        }
        return count;
    }
}
```

## SCENARIO MEDIUM
A method calculates recursively the total size of a folder with all subfolders. It works for most customers. One gets a `StackOverflowError`, for another it never ends. How do you proceed?
ANSWER: Both show that the assumption "a tree that is not very deep" does not hold.
- Never ends: probably a cycle, for example by a symbolic link that points to a folder further up. Remember visited folders, or do not follow links.
- `StackOverflowError`: either the same cycle or really a very deep nesting. The stack trace shows the same method again and again; output the path at a depth of, say, 1,000.
- Use the finished method: `Files.walkFileTree` works without recursion, does not follow links by default and recognises cycles if you let it follow them.
- Handle errors for single files (`visitFileFailed`), so that one file without permission does not end everything.
- Limit depth and number, and report when a limit is reached.
- A larger stack with `-Xss` only postpones the problem.
WHY: Recursion over data from outside always needs protection against depth and cycles. This also applies to nested JSON, categories with a parent and organisation charts.

# Subtopic: Dynamic programming

# Lesson

## TEXT Big picture
Many tasks can be divided into smaller ones that occur again and again. A simple recursion calculates them each time anew and takes for ever. Dynamic programming calculates each one only once and remembers the result. That is the whole idea behind the frightening name. What is difficult is only to find the right smaller task. If this has been formulated in one sentence, the code writes itself. Applications are found in comparing texts and files, in planning with a budget and in speech recognition. In interviews it is considered the hardest topic, but it rests on about six basic forms.

## TEXT Level 1: Basics
Think of a staircase. You may take one or two steps at a time. In how many ways do you reach the tenth step? For the last move, you come from the ninth or the eighth. So the answer is the sum of both.

If you write the number on each step as soon as you know it, you never have to calculate anything twice. You only look at the last two numbers: 1, 2, 3, 5, 8 and so on.

## TABLE Key terms
| Term | Meaning | On the stairs |
| State | Describes a partial task | Step number |
| Transition | Answer from smaller ones | Sum of the last two |
| Base case | Known at once | Step 0 and 1: one way |
| Top-down | Recursion that remembers | Memoization |
| Bottom-up | Fill a table | From step 0 upwards |
| Optimal substructure | Best consists of best parts | Condition for it |

## CODE First example
The fewest coins for an amount. "Always the largest coin" would give 4 + 1 + 1, thus three.
```java
public class Main {
    static int fewestCoins(int[] coins, int amount) {
        int[] best = new int[amount + 1];
        for (int sum = 1; sum <= amount; sum++) {
            best[sum] = Integer.MAX_VALUE;
            for (int coin : coins) {
                if (coin <= sum && best[sum - coin] != Integer.MAX_VALUE) {
                    best[sum] = Math.min(best[sum], best[sum - coin] + 1);
                }
            }
        }
        return best[amount] == Integer.MAX_VALUE ? -1 : best[amount];
    }

    public static void main(String[] args) {
        System.out.println(fewestCoins(new int[] {1, 3, 4}, 6));       // 2
        System.out.println(fewestCoins(new int[] {5, 7}, 6));          // -1
    }
}
```

## STEPS Level 2: Working knowledge
In five steps:
1. State: "best[i] is the ... for the first i elements." This sentence is the most important.
2. Transition: what was the last decision? Which smaller state remains with each possibility?
3. Base case: the smallest state.
4. Order: calculate everything that is needed before it is needed.
5. Answer: where in the table does it stand? Not always at the end.

Which way:
6. Write the recursion first, then remember the results. This is the safest.
7. If necessary, change it to a table: no stack, often less memory.

Basic forms:
8. Along a list: take it or leave it.
9. Two texts: table with the beginnings of both.
10. Knapsack: elements times capacity.
11. Grid: from above and from the left.
12. Sections: from i to j, with the last division.

Effort: number of states times transitions per state.

## DIAGRAM From the task to the table
Last decision -> State : what remains
State -> Transition : combine smaller ones
Transition -> Base case : smallest one
Base case -> Order : small to large
Order -> Read the answer : right cell

## TEXT Level 3: Advanced
Two conditions must be met. The partial tasks overlap, otherwise there is nothing to remember. And the best solution consists of best partial solutions. The longest way without repetition does not fulfil the second: the parts could share a node.

Saving memory: if a row only depends on the previous one, two rows are enough, often one. In the knapsack with one row, the direction decides. From back to front, each element is used at most once. From front to back, it can be used several times.

If you need the solution itself and not only its value, either store the decision with each state or walk backwards through the table. With only one row, this information is lost.

Sometimes the state needs more: "may I still pause?", "how many purchases are left?". Add another dimension. If the number of states becomes too large, look for information that is not needed.

Longest increasing subsequence: the simple form is O(n²). With an array of the smallest ends per length and binary search, it is O(n log n).

Small sets as a state: an int whose bits show what was used. This solves round trips up to about 20 places with 2ⁿ · n² instead of n!.

The knapsack is O(n · capacity). That sounds polynomial but depends on the value and not on the length of the number.

## CODE Production example
The differences between two versions of a playlist, as in a version control system. The table contains the longest common subsequence, and the way back gives the changes.
```java
enum Kind { KEEP, REMOVE, ADD }
record Change(Kind kind, String song) {}

class PlaylistDiff {
    private static final long MAX_CELLS = 25_000_000;

    static List<Change> between(List<String> before, List<String> after) {
        int n = before.size();
        int m = after.size();
        if ((long) n * m > MAX_CELLS) throw new IllegalArgumentException("lists are too long");

        // common[i][j]: longest common subsequence from i in 'before' and j in 'after' on
        int[][] common = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                common[i][j] = before.get(i).equals(after.get(j))
                        ? common[i + 1][j + 1] + 1
                        : Math.max(common[i + 1][j], common[i][j + 1]);
            }
        }

        List<Change> changes = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < n || j < m) {
            if (i < n && j < m && before.get(i).equals(after.get(j))) {
                changes.add(new Change(Kind.KEEP, before.get(i++)));
                j++;
            } else if (j == m || i < n && common[i + 1][j] >= common[i][j + 1]) {
                changes.add(new Change(Kind.REMOVE, before.get(i++)));
            } else {
                changes.add(new Change(Kind.ADD, after.get(j++)));
            }
        }
        return changes;
    }
}
```

## TABLE This or that
| Situation | Way | Reason |
| Partial tasks repeat | Dynamic programming | Calculate each once |
| They do not repeat | Divide and conquer | Nothing to remember |
| Local choice is provably right | Greedy | Simpler, faster |
| All solutions wanted | Backtracking | The table only knows values |
| Only few states are reached | Top-down | Calculates only these |
| All states needed, deep | Bottom-up | No stack |

## TEXT Level 4: Architect
In daily work, you meet the idea more often than the algorithm: calculate partial results once, store them, combine them. Build tools do this with modules, Docker with layers, databases when planning joins.

The query planner of PostgreSQL uses dynamic programming to find the best order of joins. The number of states doubles with each table. So from 12 tables on it switches to a method with chance, and plans can become worse.

Exact solutions are not always worthwhile. If the input is estimated, as with budgets or durations, a good approximation is enough.

## TEXT A design decision
An advertising budget is to be divided among 200 campaigns for the largest reach. Option one: sort by reach per euro and take from the top. Option two: knapsack with whole euros. Option three: a solver.

With a budget of 100,000 euros, option two needs 20 million steps, a fraction of a second. But the reaches are estimates with an error of 20 percent. The team takes option one, which is explained in one sentence and in tests is under one percent worse.

## LIST Common mistakes
- Table without a sentence for the state. Confused transitions. Write the sentence first.
- Wrong direction in the knapsack. Element used several times. Back to front.
- Adding 1 to MAX_VALUE. Overflow. Check, or a smaller value.
- 0 as "not yet calculated". 0 can be a result. -1 or null.
- Greedy without a proof. Wrong with 1, 3, 4. Look for a counterexample.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the idea? | Overlapping parts, calculate once |
| Working | Fewest coins | State, transition, base case |
| Advanced | Save memory | Rows, direction |
| Architect | Is it worth being exact? | Quality of the input, explanation |

## LIST Remember
- State in one sentence.
- What was the last decision?
- First recursion, then remember.
- Effort equals states times transitions.
- For the way itself, go backwards.

# Questions

## THEORY MEDIUM
Compare top-down with memoization and bottom-up with a table. When do you prefer which?
ANSWER: Top-down is the recursion written naturally, which stores results. It only calculates the states that are really needed but uses the stack and has overhead per call. Bottom-up fills a table in the right order, without recursion and often with less memory, as old rows can be discarded. I begin with top-down, as it follows directly from the task, and change to bottom-up if the depth is too great or memory is short.
WHY: Both have the same class of effort: number of states times transitions. If only a small part of the states is reached, top-down can be much faster. With thousands of levels, it fails in Java with a `StackOverflowError`.

## THEORY HARD
In the 0/1 knapsack with a one-dimensional array, one goes through the capacity from back to front. What happens the other way round, and why?
ANSWER: `best[c] = max(best[c], best[c - weight] + value)` is to use the state before the current element. From back to front, `best[c - weight]` has not yet been changed in this round, so the element counts at most once. From front to back, it may already contain the element, and it would be used several times. That is the solution of a different task: the unbounded knapsack, in which each element is available any number of times.
WHY: This is why with coins one goes forwards. With a two-dimensional table, the direction would not matter, since the previous row is preserved. Whoever saves memory must check which old values are still needed.

## MULTIPLE_CHOICE HARD
In how many ways can an amount be paid with given coins if the order does NOT matter (1 + 2 and 2 + 1 are the same)? Which order of the loops is right for `ways[sum] += ways[sum - coin]`?
OPTIONS:
( ) Outer loop over the sums, inner one over the coins
(*) Outer loop over the coins, inner one over the sums in ascending order
( ) Outer loop over the coins, inner one over the sums in descending order
( ) The order does not matter
ANSWER: If the coins are on the outside, they are used in a fixed order: first all with coin 1, then coin 2 is added. So each combination arises only once.
WHY: With the sums on the outside, the last coin can be any one, and 1 + 2 as well as 2 + 1 are counted, thus the orders. In descending order, each coin would be used at most once.

## CODE_OUTPUT MEDIUM
What is printed?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        int[] a = {4, 10, 3, 1, 5, 9};
        int[] best = new int[a.length + 2];
        for (int i = a.length - 1; i >= 0; i--) {
            best[i] = Math.max(best[i + 1], a[i] + best[i + 2]);
        }
        System.out.println(best[0] + " " + Arrays.toString(best));
    }
}
```
ANSWER: `20 [20, 20, 12, 10, 9, 9, 0, 0]`. The largest sum without two neighbouring elements is calculated: 10 + 1 + 9 = 20. `best[i]` is the best sum from position i on: either leave out the element or take it and continue two places further on.
WHY: The two additional zeros at the end save special cases. As only the next two values are used, two variables would be enough. The greedy way "always the largest" also gives 20 here but fails with `[4, 5, 4]`.

## CODING MEDIUM
Return the length of the longest strictly increasing subsequence of an `int` array (gaps are allowed). Aim for O(n log n).
ANSWER: `ends[k]` is the smallest last value of an increasing subsequence of length k + 1. Each new value replaces the first end that is not smaller, or extends the array. The position is found by binary search, since `ends` is sorted.
WHY: The smaller the end, the easier it can be extended. The content of `ends` is in general not itself a subsequence, only the length is right. The simple version compares each element with all previous ones, O(n²), and is good enough for a few thousand values.
EXAMPLE:
```java
class Increasing {
    static int longest(int[] values) {
        int[] ends = new int[values.length];
        int length = 0;
        for (int value : values) {
            int position = Arrays.binarySearch(ends, 0, length, value);
            if (position < 0) position = -position - 1;
            ends[position] = value;
            if (position == length) length++;
        }
        return length;
    }
}
```

## CODING HARD
Calculate the edit distance between two texts: the smallest number of insertions, deletions and replacements of single characters. Memory should be proportional to the length of the shorter text.
ANSWER: `row[j]` is the distance between the first i characters of one and the first j of the other text. If the characters are equal, the value diagonally before is taken, otherwise 1 plus the smallest of the three neighbours. One row and one variable for the diagonal are enough. Time O(n · m).
WHY: Base cases: from the empty text, j insertions are needed. The distance is used for corrections and for finding similar names. For long lists of words, one first filters by length or uses an index with groups of three letters, as calculating it with everything is too expensive.
EXAMPLE:
```java
class EditDistance {
    static int between(String a, String b) {
        if (a.length() < b.length()) return between(b, a);        // b is the shorter one
        int[] row = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) row[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int diagonal = row[0];
            row[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int above = row[j];
                row[j] = a.charAt(i - 1) == b.charAt(j - 1)
                        ? diagonal
                        : 1 + Math.min(diagonal, Math.min(above, row[j - 1]));
                diagonal = above;
            }
        }
        return row[b.length()];
    }
}
```

## CODING HARD
Check whether a text can be divided completely into words from a given dictionary, for example "rockandroll" with "rock", "and", "roll". Words may be used several times. The text can have 10,000 characters.
ANSWER: `possible[i]` says whether the first i characters can be divided. This is the case if there is a word that ends at i and whose beginning is itself at a possible position. Only lengths up to the longest word need to be tried: O(n · L) steps, each with a `substring` of at most L characters.
WHY: Recursion without remembering is exponential, for example with "aaaa...b" and the words "a", "aa", "aaa". With remembering, it would be right but up to 10,000 deep, thus here from small to large. For the division itself, one would also store the start of the last word for each i.
EXAMPLE:
```java
class WordSplit {
    static boolean possible(String text, Set<String> words) {
        int longest = words.stream().mapToInt(String::length).max().orElse(0);
        boolean[] possible = new boolean[text.length() + 1];
        possible[0] = true;
        for (int end = 1; end <= text.length(); end++) {
            for (int start = end - 1; start >= Math.max(0, end - longest); start--) {
                if (possible[start] && words.contains(text.substring(start, end))) {
                    possible[end] = true;
                    break;
                }
            }
        }
        return possible[text.length()];
    }
}
```

# Subtopic: Greedy algorithms

# Lesson

## TEXT Big picture
A greedy algorithm takes the best at each step and never reconsiders. When it is right, it is unbeatable: a sorting, a loop, finished. When it is wrong, it delivers a plausible but not the best result, and nobody notices. This is the danger. So with greedy methods, the most important part is not the code but the reason why the local choice can never harm. This lesson shows typical tasks for which it works, how to prove it in two sentences, and how to find a counterexample quickly before a wrong idea is built.

## TEXT Level 1: Basics
Think of giving change. With euro coins, you always take the largest coin that fits, and you get the fewest coins. For 6 cents: 5 + 1.

Now imagine a country with coins of 1, 3 and 4. For 6, the greedy method takes 4 + 1 + 1, but 3 + 3 would be better. The same rule, only other coins, and it is wrong. Whether it works depends on the task and not on how sensible it sounds.

## TABLE Key terms
| Term | Meaning | Example |
| Greedy choice | Best now, never taken back | Earliest end |
| Exchange argument | Swapping in does no harm | Proof |
| Counterexample | Shows that it is wrong | Coins 1, 3, 4 |
| Interval | Period from to | Concert |
| Approximation | Provably close to the best | At most twice as much |

## CODE First example
As many concerts as possible on one day: always the one that ends first.
```java
public class Main {
    record Concert(String name, int from, int to) {}

    static List<String> most(List<Concert> concerts) {
        List<String> chosen = new ArrayList<>();
        int free = Integer.MIN_VALUE;
        for (Concert c : concerts.stream().sorted(Comparator.comparingInt(Concert::to)).toList()) {
            if (c.from() >= free) {
                chosen.add(c.name());
                free = c.to();
            }
        }
        return chosen;
    }

    public static void main(String[] args) {
        System.out.println(most(List.of(new Concert("long", 10, 20), new Concert("a", 9, 11),
                new Concert("b", 11, 14), new Concert("c", 14, 18))));       // [a, b, c]
    }
}
```

## STEPS Level 2: Working knowledge
How to proceed:
1. Which criterion could be the right one? Often there are several: shortest, earliest start, earliest end.
2. Look for a counterexample for each, with two or three elements.
3. For the remaining one: exchange argument. Take any best solution and replace its first choice by the greedy one. It does not get worse.
4. Then sort and go through once.

Known tasks:
5. Most appointments without overlap: sort by end.
6. Fewest rooms for all appointments: sort starts and ends, or a heap.
7. Merge overlapping periods: sort by start.
8. Shortest total waiting time: the shortest task first.
9. Meet deadlines: the earliest deadline first.
10. Fractional knapsack: by value per weight.
11. Huffman, Kruskal, Prim and Dijkstra are greedy too.

## DIAGRAM Is greedy permitted
Idea for a rule -> Counterexample : try small cases
Counterexample -> Other rule : found one
Counterexample -> Exchange argument : found none
Exchange argument -> Greedy : proved
Exchange argument -> Dynamic programming : not proved

## TEXT Level 3: Advanced
The exchange argument for the concerts: let a be the one that ends first. In any best solution, let b be its first. As a does not end later than b, a can take its place without colliding with the next one. The number remains the same. So there is a best solution with a, and the rest is the same task in a smaller form.

Why the others fail: "earliest start" takes a concert that lasts all day. "Shortest" can take one in the middle that prevents two others.

If the concerts have different values, no greedy rule works any more. Then sort by end and use dynamic programming: take it or leave it, with binary search for the last one that fits.

The jump game: go through once and keep the furthest point that can be reached. If the position exceeds it, it is not possible.

Greedy with taking back: go through and accept everything. If it no longer fits, remove the worst so far from a heap. For example, the most tasks within their deadlines: sort by deadline, and when it is exceeded, drop the longest one.

As an approximation, greedy is valuable for hard problems. Distributing tasks to servers, the largest first and always to the least loaded one: at most a third worse than the best.

## CODE Production example
Distributing recordings over servers so that all are finished as early as possible. The largest first, always to the one with the least work. This is not always the best but provably at most a third above it, and it takes milliseconds.
```java
record Recording(String id, int minutes) {}
record Load(String server, int minutes, List<String> recordings) {}

class Distribution {
    private static final class Server {
        final String name;
        final List<String> recordings = new ArrayList<>();
        int minutes;
        Server(String name) { this.name = name; }
    }

    static List<Load> distribute(List<Recording> recordings, List<String> serverNames) {
        if (serverNames.isEmpty()) throw new IllegalArgumentException("no servers");
        var leastLoaded = new PriorityQueue<Server>(
                Comparator.comparingInt((Server s) -> s.minutes).thenComparing(s -> s.name));
        for (String name : serverNames) leastLoaded.add(new Server(name));

        List<Recording> longestFirst = recordings.stream()
                .sorted(Comparator.comparingInt(Recording::minutes).reversed()
                        .thenComparing(Recording::id))
                .toList();
        for (Recording recording : longestFirst) {
            Server server = leastLoaded.remove();        // take out, change, put back
            server.minutes += recording.minutes();
            server.recordings.add(recording.id());
            leastLoaded.add(server);
        }
        return leastLoaded.stream()
                .sorted(Comparator.comparing(s -> s.name))
                .map(s -> new Load(s.name, s.minutes, List.copyOf(s.recordings)))
                .toList();
    }
}
```

## TABLE This or that
| Task | Way | Reason |
| Most appointments | Greedy by end | Provable |
| Most valuable appointments | Dynamic programming | Counterexamples to every rule |
| Fractional knapsack | Greedy by value per weight | Can be divided |
| 0/1 knapsack | Dynamic programming | Cannot be divided |
| Hard problem, good is enough | Greedy as approximation | Fast, with a known limit |

## TEXT Level 4: Architect
In operation, greedy methods are the rule: a load balancer sends the request to the server with the fewest connections, Kubernetes chooses the best node for each pod and does not reconsider. The decisions are fast, understandable and mostly good enough. What remains are the consequences: after some time, the distribution is uneven. For this, there are additional processes that tidy up from time to time.

With several distributors that all choose "the least loaded one", all choose the same one at the same time. Choose two at random and take the better one: this works surprisingly well.

If the result has to be explained to people, a simple rule is an advantage of its own.

## TEXT A design decision
A studio with one room gets more requests than it can take. Option one: as many bookings as possible. Option two: the largest revenue. Option three: in order of arrival.

Option one is greedy and simple, but it prefers short, cheap bookings. The business wants revenue, so the team chooses option two with dynamic programming. The question "what exactly is the best?" was more important than the algorithm.

## LIST Common mistakes
- Believing it without a proof. Wrong but plausible result. Counterexample first.
- Sorting by the start for the most appointments. A long one blocks. By the end.
- Using greedy for values. Not the best. Dynamic programming.
- Confusing > and >= at borders. Appointments that touch. Clarify.
- Rule that worked with euro coins. Other coins, wrong. Check the condition.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does greedy mean? | Best now, never reconsider |
| Working | Most appointments? | Sort by end, reason |
| Advanced | How do you prove it? | Exchange argument |
| Architect | Good or best solution? | Limit, time, explanation |

## LIST Remember
- Look for a counterexample first.
- Then justify with an exchange.
- Sorting is usually half of the solution.
- With values, mostly dynamic programming.
- As an approximation, often good enough.

# Questions

## THEORY MEDIUM
Why does "always the largest coin" work with euro coins but not with coins of 1, 3 and 4? What follows for your own algorithms?
ANSWER: With euro coins, each larger one replaces several smaller ones in such a way that leaving it out always costs more coins. With 1, 3, 4 and the amount 6, the greedy method gives 4 + 1 + 1, although 3 + 3 is better: the largest coin leads to an unfavourable remainder. It follows that a greedy rule needs a proof or at least a serious search for counterexamples. Otherwise use dynamic programming.
WHY: A comparison with a simple solution that tries everything is a practical check: generate thousands of small random cases and compare both results. If the rule is wrong, a counterexample usually appears in a second.

## MULTIPLE_CHOICE HARD
Tasks have a duration and arrive all at the same time. There is one worker. Which order gives the smallest average waiting time?
OPTIONS:
( ) The longest first
( ) In any order, since the total time is the same
(*) The shortest first
( ) Alternately short and long
ANSWER: Each task lets all following ones wait. If a longer one stands directly before a shorter one, swapping them reduces the sum of the waiting times. Only in ascending order is no such exchange possible.
WHY: The end of the last task is indeed always the same, but not the average. The disadvantage in operation: if short tasks keep arriving, long ones never get a turn. So one lets the rank rise with the waiting time.

## CODING MEDIUM
Merge overlapping periods: from `[1,3], [2,6], [8,10], [10,12]` results `[1,6], [8,12]`. Periods that touch are merged too. The input is not sorted.
ANSWER: Sort by start. If the next period begins at or before the end of the last one, extend this, otherwise begin a new one. Time O(n log n).
WHY: `Math.max` for the end is important, as a period can lie completely within the previous one. After sorting, only the last result has to be considered, since all earlier ones certainly end before. Whether touching periods are merged is a question for the business.
EXAMPLE:
```java
class Periods {
    static List<int[]> merge(List<int[]> periods) {
        List<int[]> sorted = new ArrayList<>(periods);
        sorted.sort(Comparator.comparingInt(period -> period[0]));
        List<int[]> result = new ArrayList<>();
        for (int[] period : sorted) {
            if (!result.isEmpty() && period[0] <= result.getLast()[1]) {
                result.getLast()[1] = Math.max(result.getLast()[1], period[1]);
            } else {
                result.add(period.clone());          // do not change the input
            }
        }
        return result;
    }
}
```

## CODING HARD
You stand at index 0 of an array. Each value says how far you may jump at most from there. Return the smallest number of jumps to the last index, or -1 if it is not reachable.
ANSWER: Think in ranges: with k jumps, one reaches every index up to a limit. While going through this range, remember the furthest point that can be reached with one more jump. At the end of the range, a jump is counted. Time O(n), memory O(1).
WHY: This is a breadth-first search without a queue, as the levels are connected ranges. The greedy choice is not to jump as far as possible but to the place from which one gets furthest. Dynamic programming would be O(n²).
EXAMPLE:
```java
class JumpGame {
    static int fewest(int[] reach) {
        int jumps = 0;
        int end = 0;                 // furthest index with the jumps so far
        int furthest = 0;            // furthest with one more
        for (int i = 0; i < reach.length - 1; i++) {
            furthest = Math.max(furthest, i + reach[i]);
            if (i == end) {
                if (furthest == i) return -1;
                jumps++;
                end = furthest;
            }
        }
        return jumps;
    }
}
```

## SCENARIO MEDIUM
A colleague suggests for the selection of advertising: "Sort by price per second and fill the 60 seconds from the top." In a test, this was better than the previous solution. In the review, you are to say whether this is correct. How do you go about it?
ANSWER: The rule is right if spots can be divided. They cannot, so it is a 0/1 knapsack, and the rule can fail.
- Counterexample: 60 seconds, spot A 31 seconds for 32 euros, B and C 30 seconds each for 30 euros. The rule takes A, after which neither B nor C fits: 32 euros instead of 60.
- "Better than before" does not show how far it is from the best.
- An exact solution is easy here: dynamic programming over 60 seconds, with a few hundred spots that is only some ten thousand steps.
- In the test, compare both with random data and measure the difference.
- If there are more conditions (no two car brands in succession), decide anew; the simple rule could then be a reasonable approximation.
WHY: The state "seconds used" is tiny here, so there is no reason for an approximation. With large quantities or uncertain prices, the assessment may be different.
