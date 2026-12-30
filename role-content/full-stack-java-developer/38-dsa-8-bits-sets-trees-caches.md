# Topic: Data Structures and Algorithms

# Subtopic: Bit manipulation

# Lesson

## TEXT Big picture
Every number consists of zeros and ones, and the processor can work with 32 or 64 of them at once. Bit manipulation uses this: 64 yes-or-no answers fit into one long, and comparing two sets becomes a single instruction. In business code you rarely write this yourself. But you use it all the time, in EnumSet, BitSet, HashMap and permissions of files, and you come across it with flags in protocols and columns. In interviews it is a small, clear area with about ten tricks. Whoever has understood them once sees that there is no magic behind them.

## TEXT Level 1: Basics
Think of a panel with eight light switches. The position of all the switches together is one number. Turning on switch 3 changes nothing about the others.

Three operations are enough for this: OR turns on, AND with a mask looks whether something is on, and XOR toggles. A mask is a panel on which exactly the switches are on that you are interested in.

## TABLE Key terms
| Operator | Meaning | Example |
| AND | 1 if both are 1 | Test, delete |
| OR | 1 if at least one is 1 | Set |
| XOR | 1 if they differ | Toggle, find differences |
| Complement | Turns all of them round | Build a mask |
| Shift left | Times 2 per place | Build bit i |
| Shift right | Divide by 2, with or without sign | Read bits |

## CODE First example
Rights as bits: set, test, remove and toggle.
```java
public class Main {
    static final int READ = 1, WRITE = 1 << 1, DELETE = 1 << 2;

    public static void main(String[] args) {
        int rights = READ | WRITE;                           // set: 011
        System.out.println((rights & WRITE) != 0);           // test: true
        rights &= ~WRITE;                                    // remove: 001
        rights ^= DELETE;                                    // toggle: 101
        System.out.println(Integer.toBinaryString(rights));  // 101
        System.out.println(Integer.bitCount(rights));        // 2
    }
}
```

## STEPS Level 2: Working knowledge
The tricks that keep coming back:
1. Bit i: 1 << i. For long, 1L << i, otherwise it goes wrong from 31 on.
2. x & (x - 1) removes the lowest bit that is set.
3. x & -x isolates it.
4. Power of two: x > 0 and x & (x - 1) is 0.
5. a ^ a is 0, a ^ 0 is a. So all pairs cancel out.
6. Even or odd: x & 1.
7. Modulo a power of two: x & (n - 1), for non-negative numbers.

Sets as a number:
8. Union is OR, intersection AND, difference a & ~b.
9. All subsets of n elements: count from 0 to 2ⁿ - 1.

From the JDK:
10. Integer.bitCount, numberOfTrailingZeros, highestOneBit, toBinaryString.
11. BitSet for any size, EnumSet for constants of an enum.

## DIAGRAM Which operator for what
What should happen -> Turn on : OR with the mask
What should happen -> Turn off : AND with the complement
What should happen -> Toggle : XOR with the mask
What should happen -> Ask : AND, compare with 0

## TEXT Level 3: Advanced
Negative numbers are stored in two's complement: -x is ~x + 1. The top bit is the sign. So >> fills up with the sign and >>> with zeros. Dividing by 2 and x >> 1 give different results for odd negative numbers: -3 / 2 is -1, -3 >> 1 is -2.

The distance of a shift is taken modulo 32, for long modulo 64. 1 << 32 is therefore 1 and not 0. byte and short become int before each operation. A byte with a negative value fills up with ones. With & 0xFF you get the value from 0 to 255.

Precedence is a trap: == binds more strongly than &. x & 1 == 0 does not compile in Java, in C it is a hidden error. Always write brackets.

All subsets of a mask: s = (s - 1) & mask, until 0. For all masks together that is 3ⁿ steps.

In dynamic programming, a mask stores which elements have been used. This works up to about 20 elements.

Swapping without a third variable by XOR is a party trick: slower, and it deletes the value if both places are the same.

## CODE Production example
Listening habits per hour: 168 hours of a week need 168 bits, thus three long values. Whether two listeners are active at the same time is answered by three AND operations. This makes comparing millions of profiles possible.
```java
final class WeekProfile {
    private static final int HOURS = 7 * 24;
    private final long[] bits = new long[(HOURS + 63) / 64];

    void markActive(DayOfWeek day, int hour) {
        int index = index(day, hour);
        bits[index >>> 6] |= 1L << index;              // shift counts modulo 64
    }

    boolean isActive(DayOfWeek day, int hour) {
        int index = index(day, hour);
        return (bits[index >>> 6] & 1L << index) != 0;
    }

    int activeHours() {
        int count = 0;
        for (long word : bits) count += Long.bitCount(word);
        return count;
    }

    int sharedHours(WeekProfile other) {
        int count = 0;
        for (int i = 0; i < bits.length; i++) count += Long.bitCount(bits[i] & other.bits[i]);
        return count;
    }

    private static int index(DayOfWeek day, int hour) {
        Objects.checkIndex(hour, 24);
        return (day.getValue() - 1) * 24 + hour;
    }
}
```

## TABLE This or that
| Need | Use | Reason |
| Set of enum constants | EnumSet | Bits inside, readable outside |
| Many flags, dense numbers | BitSet | Grows by itself |
| Few flags in a protocol | int with constants | Format is prescribed |
| Rights in the database | Table or separate columns | Queries, foreign keys |
| Multiply by 2 | x * 2 | The compiler optimises |

## TEXT Level 4: Architect
Flags packed into a column save space and cost clarity. The value 37 tells nobody anything, an index hardly helps, and a new flag needs coordination between all readers. Separate columns or a table are the better choice as long as there are not billions of rows.

In interfaces, use names instead of bits. Where a format prescribes bits, encapsulate it: one class reads and writes, the rest of the program sees an EnumSet.

Bits are worthwhile where they save memory by a factor and thus make something possible: filters in databases, Bloom filters, evaluations with columns.

## TEXT A design decision
Songs have 12 yes-or-no properties, such as instrumental or live. Option one: one int column with flags. Option two: 12 boolean columns. Option three: a table of properties.

Boolean columns need one byte each, so for 10 million songs about 120 megabytes: unimportant. The team chooses option two. Filters are readable in SQL, and single properties can get an index.

## LIST Common mistakes
- 1 << 40 for a long. Overflow. 1L << 40.
- Missing brackets with ==. Does not compile or is wrong. Brackets.
- byte without & 0xFF. Negative values. Mask.
- >> instead of >>>. Endless loop with negative numbers. >>>.
- Clever instead of readable. Nobody dares to change it. EnumSet.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does XOR do? | Differences, pairs cancel |
| Working | Is it a power of two? | x & (x - 1), positive |
| Advanced | >> or >>>? | Sign, two's complement |
| Architect | Flags in one column? | Readability, queries, space |

## LIST Remember
- OR sets, AND tests, XOR toggles.
- x & (x - 1) removes the lowest bit.
- 1L for long.
- Brackets always.
- EnumSet and BitSet instead of your own bits.

# Questions

## MULTIPLE_CHOICE MEDIUM
What does `1 << 33` give in Java, and what does `1L << 33` give?
OPTIONS:
( ) 0 and 8589934592
( ) 8589934592 both times
(*) 2 and 8589934592
( ) A compile error and 8589934592
ANSWER: For an `int`, only the lowest five bits of the distance count, thus 33 modulo 32 = 1, and `1 << 1` is 2. For a `long`, it is modulo 64, so 2 to the power of 33 results.
WHY: The type of the left operand decides, not that of the variable to which the result is assigned. `long mask = 1 << 33;` therefore contains 2, without any warning from the compiler.

## CODING MEDIUM
Given the numbers 0 to n in any order, with one missing. Find it in O(n) with constant memory and without the possibility of an overflow.
ANSWER: Combine all indices, n and all values with XOR. Each number that is present occurs twice and cancels out. The missing one remains.
WHY: The sum formula n(n + 1)/2 minus the sum of the values works as well, but an `int` can overflow; in Java, the result would still be right because of the arithmetic modulo 2³², which one would have to justify. With two missing numbers, one divides them into two groups by a bit in which they differ.
EXAMPLE:
```java
class MissingNumber {
    static int find(int[] numbers) {
        int result = numbers.length;
        for (int i = 0; i < numbers.length; i++) {
            result ^= i ^ numbers[i];
        }
        return result;
    }
}
```

## CODING HARD
Return for all numbers from 0 to n how many bits are set in each, in O(n) and without `Integer.bitCount`.
ANSWER: `bits[i] = bits[i / 2] + (i & 1)`: without its last bit, i is the number i / 2, whose result is already known.
WHY: This is dynamic programming with bits. Alternatively, `bits[i & (i - 1)] + 1` works, since removing the lowest bit gives a smaller number with exactly one bit fewer. Counting each number singly would be O(n log n).
EXAMPLE:
```java
class BitCounts {
    static int[] upTo(int n) {
        int[] bits = new int[n + 1];
        for (int i = 1; i <= n; i++) {
            bits[i] = bits[i >> 1] + (i & 1);
        }
        return bits;
    }
}
```

# Subtopic: Disjoint set union

# Lesson

## TEXT Big picture
Do these two belong together? If groups never change, one search is enough. But if new connections keep arriving, one would have to search again each time. The disjoint set union, also called union-find, answers both in practically constant time: merge two groups, and ask whether two elements are in the same one. It consists of one array and two short methods, and is one of the most elegant structures of all. It is used for recognising duplicates, in image processing, in networks and in Kruskal's algorithm. What it cannot do is separate groups again.

## TEXT Level 1: Basics
Think of clubs in which each member only knows one person who stands above them. If you ask upwards, you get to the chair at some point. Two people are in the same club exactly if they get to the same chair.

If two clubs merge, one chair simply reports to the other. Nobody else has to be informed. And whoever has asked their way through to the top remembers the chair directly, so it is faster next time.

## TABLE Key terms
| Term | Meaning | In the club |
| Representative | Root of a group | Chair |
| find | Looks for the root | Ask upwards |
| union | Merges two groups | Chair reports to another |
| Path compression | Shorten ways when asking | Remember the chair |
| Union by size | The smaller under the larger | Keeps ways short |

## CODE First example
The whole structure in a few lines, with both improvements.
```java
public class Main {
    static int[] parent = {0, 1, 2, 3, 4, 5};
    static int[] size = {1, 1, 1, 1, 1, 1};

    static int find(int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];       // halve the way
            x = parent[x];
        }
        return x;
    }

    static boolean union(int a, int b) {
        int rootA = find(a), rootB = find(b);
        if (rootA == rootB) return false;        // already together
        if (size[rootA] < size[rootB]) { int t = rootA; rootA = rootB; rootB = t; }
        parent[rootB] = rootA;
        size[rootA] += size[rootB];
        return true;
    }

    public static void main(String[] args) {
        union(0, 1);
        union(2, 3);
        System.out.println(find(1) == find(3));                    // false
        union(1, 2);
        System.out.println(find(0) == find(3));                    // true
        System.out.println(union(0, 3) + " " + size[find(3)]);     // false 4
    }
}
```

## STEPS Level 2: Working knowledge
How to use it:
1. Number the elements from 0 to n - 1. For other keys, a map to numbers.
2. At the start, each one is its own group.
3. For each connection: union. The return value says whether something changed.
4. The number of groups: begin with n and subtract 1 for each successful union.
5. Size of a group: with the root.

What it is good for:
6. A cycle in an undirected graph: union returns false.
7. Are all connected: number of groups is 1.
8. Kruskal: only take edges that connect two groups.
9. Merge accounts or data records with a common property.
10. A grid that fills up: connect new cells with their neighbours.

Always compare the roots found with find, never parent directly.

## DIAGRAM Merge two groups
union of 1 and 3 -> Find root of 1 : ask upwards
union of 1 and 3 -> Find root of 3 : ask upwards
Find root of 1 -> Compare : root 0
Find root of 3 -> Compare : root 2
Compare -> Smaller under larger : different
Compare -> Nothing to do : the same

## TEXT Level 3: Advanced
Without improvements, a chain can arise, and find becomes O(n). With union by size alone it is O(log n), as each time a node moves down a level, its group has at least doubled. With path compression as well, the effort per operation is amortised the inverse Ackermann function: at most 4 for every conceivable size.

The recursive version of find is shorter but can overflow the stack with a long chain. The loop with halving does the same in one pass.

Additional information per group is possible as long as it can be combined: sum, minimum, number, list of members. For lists, move the smaller one into the larger one, then each element moves at most log n times.

With weights on the way to the root, relations can be stored: "a is twice b" or "a and b are in different camps". This recognises contradictions.

Separating is not intended. If all operations are known beforehand, process them backwards: deleting becomes connecting. If you need going back in steps, leave out path compression and store changes on a stack.

For directed reachability, the structure is unsuitable, since it only knows "together".

## CODE Production example
Recognising accounts of the same person: a common email address or telephone number connects them, also over several corners. The input is made of texts, so a map assigns numbers.
```java
record Account(long id, Set<String> contacts) {}

class AccountMatcher {
    private final int[] parent;
    private final int[] size;

    private AccountMatcher(int n) {
        parent = IntStream.range(0, n).toArray();
        size = new int[n];
        Arrays.fill(size, 1);
    }

    /** Groups of accounts that are connected by contacts, only those with more than one. */
    static List<List<Long>> duplicates(List<Account> accounts) {
        AccountMatcher sets = new AccountMatcher(accounts.size());
        Map<String, Integer> firstWith = new HashMap<>();
        for (int i = 0; i < accounts.size(); i++) {
            for (String contact : accounts.get(i).contacts()) {
                Integer first = firstWith.putIfAbsent(contact.strip().toLowerCase(Locale.ROOT), i);
                if (first != null) sets.union(first, i);
            }
        }
        Map<Integer, List<Long>> groups = new LinkedHashMap<>();
        for (int i = 0; i < accounts.size(); i++) {
            groups.computeIfAbsent(sets.find(i), k -> new ArrayList<>()).add(accounts.get(i).id());
        }
        return groups.values().stream().filter(group -> group.size() > 1).toList();
    }

    private int find(int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }

    private void union(int a, int b) {
        int rootA = find(a);
        int rootB = find(b);
        if (rootA == rootB) return;
        int large = size[rootA] >= size[rootB] ? rootA : rootB;
        int small = large == rootA ? rootB : rootA;
        parent[small] = large;
        size[large] += size[small];
    }
}
```

## TABLE This or that
| Situation | Structure | Reason |
| Edges are added, "together?" | Disjoint sets | Nearly O(1) |
| Graph fixed, asked once | BFS or DFS | Simpler |
| The way itself is wanted | BFS | Disjoint sets do not know it |
| Edges are removed | Backwards, or search again | No separating |
| Directed | DFS | "Together" is not enough |

## TEXT Level 4: Architect
Transitivity is treacherous for data records. If A resembles B and B resembles C, all three are merged, even if A and C have nothing in common. A shared telephone number of a company can connect thousands of accounts in this way. So limit the size of a group, exclude frequent values, and have large groups checked by people.

Merging cannot be undone in this structure. Therefore store the reasons (which contact connected which accounts) and calculate the groups from them. Then a mistake can be corrected by removing the reason and calculating anew.

## TEXT A design decision
Twelve million songs from three suppliers are to be merged if they have the same recording number or the same fingerprint. Option one: recursive queries in SQL. Option two: disjoint sets in memory at night. Option three: a graph database.

Two int arrays for 12 million need about 96 megabytes, and the calculation takes a few seconds, apart from reading. The team chooses option two and writes the group number into a table.

## LIST Common mistakes
- Comparing parent instead of find. Wrong answer. Always the roots.
- union without looking for the roots. Groups are torn apart. find first.
- No union by size. Long chains. Smaller under larger.
- Recursive find without protection. StackOverflowError. Loop.
- Wanting to separate. Not possible. Backwards or calculate anew.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What can it do? | Merge, ask whether together |
| Working | Find a cycle in edges | union returns false |
| Advanced | Why nearly constant? | Compression and size together |
| Architect | Merge customer data? | Transitivity, limits, reasons |

## LIST Remember
- One array, two methods.
- Compare roots.
- Smaller under larger, shorten ways.
- Only merging, no separating.
- Store reasons if merging has consequences.

# Questions

## CODE_OUTPUT MEDIUM
What is printed?
```java
public class Main {
    static int[] p = {0, 1, 2, 3, 4, 5, 6};

    static int find(int x) { return p[x] == x ? x : (p[x] = find(p[x])); }

    public static void main(String[] args) {
        int groups = p.length, extra = 0;
        int[][] edges = {{0, 1}, {1, 2}, {3, 4}, {2, 0}, {4, 5}, {3, 5}};
        for (int[] e : edges) {
            int a = find(e[0]), b = find(e[1]);
            if (a == b) extra++;
            else { p[a] = b; groups--; }
        }
        System.out.println(groups + " " + extra + " " + (find(0) == find(2)) + " " + (find(2) == find(3)));
    }
}
```
ANSWER: `3 2 true false`. The groups are {0, 1, 2}, {3, 4, 5} and {6}. Two edges connect nodes that already belong together: 2-0 and 3-5. Each such edge closes a cycle.
WHY: Four of the six edges were successful, so 7 - 4 = 3 groups. An undirected graph is a tree exactly if there is no superfluous edge and one group remains.

## CODING MEDIUM
Computers 0 to n - 1 are connected by cables `{a, b}`. A cable may be unplugged and connected to two other computers. How many cables must be moved at least so that all are connected? Return -1 if it is not possible.
ANSWER: With fewer than n - 1 cables it is impossible. Otherwise the answer is the number of groups minus 1, since each move connects two groups, and there are enough superfluous cables.
WHY: Why enough? With k groups, n - k cables are needed within the groups. If there are at least n - 1 in total, at least k - 1 are superfluous. A DFS that counts the groups would be equally good; disjoint sets need no adjacency list.
EXAMPLE:
```java
class Cables {
    static int moves(int n, int[][] cables) {
        if (cables.length < n - 1) return -1;
        int[] parent = IntStream.range(0, n).toArray();
        int groups = n;
        for (int[] cable : cables) {
            int a = find(parent, cable[0]);
            int b = find(parent, cable[1]);
            if (a != b) {
                parent[a] = b;
                groups--;
            }
        }
        return groups - 1;
    }

    private static int find(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }
}
```

## SCENARIO HARD
A nightly job merges customer accounts that share an email address, telephone number or postal address. One morning, 4,000 accounts have been merged into one. What happened, and how do you prevent it?
ANSWER: Merging is transitive. Probably there is a value that many share: the telephone number of a company, a student residence as the address, or a placeholder such as "none" or "000000". Each connects all accounts that contain it, and they in turn drag in others.
- Repair: undo the merging. This requires that the original accounts and the reasons have been stored. If only the result exists, use the backup.
- Find the cause: which value connects the most accounts?
- Leave out frequent values, for example those that occur in more than five accounts, and placeholders.
- Weight characteristics: a confirmed email address is strong, a postal address only counts together with the name.
- Upper limit for the size of a group; larger ones go to a person for checking.
- Do not merge directly but first suggest it, and stop the job if the number differs greatly from the previous day.
WHY: The algorithm was right, the assumption "same value means same person" was not. Automatic processes that change data irrevocably need a limit at which they stop.

# Subtopic: Minimum spanning tree

# Lesson

## TEXT Big picture
Ten studios are to be connected with cables. Each may reach each other over several corners, and the whole should cost as little as possible. How do you choose from all possible lines? This is the task of the minimum spanning tree: connect all points with the smallest total sum. There are two classic methods, Kruskal and Prim, both short, both greedy and both provably right. The application reaches from networks to grouping similar things. It is often confused with the shortest path, and exactly this difference is popular in interviews.

## TEXT Level 1: Basics
Think of villages that want to pave their paths. Each should be reachable from each other in dry shoes, and as few stones as possible should be laid. A round trip is a waste: if you leave out one part of it, everyone is still reachable.

Kruskal always paves the cheapest path that does not close a circle, wherever it lies. Prim begins in one village and always extends the paved network by the cheapest path outwards.

## TABLE Key terms
| Term | Meaning | Example |
| Spanning tree | Connects all, without a cycle | n - 1 edges |
| Minimum | Smallest sum of weights | Cheapest network |
| Kruskal | Edges in ascending order | With disjoint sets |
| Prim | Grows from a start | With a priority queue |
| Cut | Division into two parts | Cheapest edge across is safe |
| Forest | One tree per component | If not all are connected |

## CODE First example
Kruskal: sort edges, take each one that connects two groups.
```java
public class Main {
    record Cable(int from, int to, int cost) {}

    static int find(int[] parent, int x) {
        while (parent[x] != x) x = parent[x] = parent[parent[x]];
        return x;
    }

    static List<Cable> cheapest(int nodes, List<Cable> cables) {
        int[] parent = IntStream.range(0, nodes).toArray();
        List<Cable> chosen = new ArrayList<>();
        for (Cable c : cables.stream().sorted(Comparator.comparingInt(Cable::cost)).toList()) {
            int a = find(parent, c.from()), b = find(parent, c.to());
            if (a != b) {
                parent[a] = b;
                chosen.add(c);
            }
        }
        return chosen;
    }

    public static void main(String[] args) {
        var tree = cheapest(4, List.of(new Cable(0, 1, 4), new Cable(1, 2, 2),
                new Cable(0, 2, 3), new Cable(2, 3, 5)));
        System.out.println(tree.stream().mapToInt(Cable::cost).sum() + " " + tree.size());  // 10 3
    }
}
```

## STEPS Level 2: Working knowledge
Kruskal:
1. Sort all edges by weight: O(E log E). This determines the effort.
2. Go through them, and take an edge if its ends are in different groups.
3. Stop at n - 1 edges.

Prim:
4. Begin with any node, and put its edges into a priority queue.
5. Take the cheapest. If it leads to a new node, accept it and add its edges.
6. O(E log V).

Choosing:
7. Few edges, or a list of edges is given: Kruskal.
8. Many edges, or each with each: Prim. With an array instead of the queue it is O(V²), without storing all edges.

Check:
9. Fewer than n - 1 edges at the end: the graph is not connected.
10. Only for undirected graphs. Directed ones need a different method (Edmonds).

## DIAGRAM Kruskal on the example
Sorted edges -> 1 to 2, cost 2 : first
Sorted edges -> 0 to 2, cost 3 : second
Sorted edges -> 0 to 1, cost 4 : closes a cycle
Sorted edges -> 2 to 3, cost 5 : last
1 to 2, cost 2 -> Result 10 : taken
0 to 2, cost 3 -> Result 10 : taken
2 to 3, cost 5 -> Result 10 : taken

## TEXT Level 3: Advanced
Why is the greedy choice right? Divide the nodes in any way into two parts. The cheapest edge between them belongs to a minimum tree. For if a tree does not contain it, adding it creates a cycle that crosses the border a second time. That other edge is at least as expensive, so swapping does no harm. Both methods only choose edges that are the cheapest over some such border.

It is not the shortest path. A triangle with the edges 2, 2 and 3: the tree takes both with 2. The way between the ends then costs 4, although the direct edge would cost 3. The tree minimises the sum of everything, Dijkstra each way from the start.

But it has another property: between any two nodes, the way in the tree has the smallest possible largest edge.

Several trees with the same sum are possible if weights occur more than once. If all are different, it is unique. Negative weights do no harm.

Grouping: stop Kruskal as soon as k groups are left. The result are k clusters with the largest possible distance. This is single linkage clustering.

As an approximation for round trips: walk round the tree and skip places already visited. With distances that fulfil the triangle inequality, the tour is at most twice as long as the best.

## CODE Production example
Connecting studios over all pairs, with Prim and arrays. The distances are calculated on demand, so 10,000 places need no list with 50 million edges.
```java
record Studio(String name, double x, double y) {
    double distanceTo(Studio other) { return Math.hypot(x - other.x, y - other.y); }
}
record Line(String from, String to, double length) {}

class NetworkPlanner {
    static List<Line> plan(List<Studio> studios) {
        int n = studios.size();
        if (n < 2) return List.of();
        boolean[] connected = new boolean[n];
        double[] distance = new double[n];             // to the network built so far
        int[] nearest = new int[n];                    // over which studio
        Arrays.fill(distance, Double.POSITIVE_INFINITY);

        List<Line> lines = new ArrayList<>(n - 1);
        int current = 0;
        connected[0] = true;
        while (lines.size() < n - 1) {
            int next = -1;
            for (int i = 0; i < n; i++) {
                if (connected[i]) continue;
                double d = studios.get(current).distanceTo(studios.get(i));
                if (d < distance[i]) {
                    distance[i] = d;
                    nearest[i] = current;
                }
                if (next < 0 || distance[i] < distance[next]) next = i;
            }
            connected[next] = true;
            lines.add(new Line(studios.get(nearest[next]).name(), studios.get(next).name(),
                    distance[next]));
            current = next;
        }
        return lines;
    }
}
```

## TABLE This or that
| Question | Method | Result |
| Connect all as cheaply as possible | Kruskal or Prim | Tree, smallest sum |
| Fastest way from A to B | Dijkstra | A way |
| Visit all and return | Approximation, solver | Round trip |
| Form k groups | Kruskal, stop early | Clusters |
| All connected with reserve | Network design | More than a tree |

## TEXT Level 4: Architect
A minimum tree has no reserve: if one line fails, the network falls into two parts. Real networks therefore need additional connections. The tree gives a lower limit for the costs and a starting point, not the finished plan.

Costs are often not independent of each other: two cables in the same trench cost little more than one. As soon as such rules exist, the simple method no longer applies, and one uses a solver.

In software, the idea appears in the spanning tree protocol of network switches: it switches off connections so that no loops arise, and turns them on again upon failure.

## TEXT A design decision
40 locations are to be connected. Option one: the minimum tree for 210,000 euros. Option two: a ring for 290,000. Option three: the tree plus additional lines at places whose failure would separate many.

One day without a network costs a location about 8,000 euros. The team chooses option three: 245,000 euros, and no single failure separates more than two locations.

## LIST Common mistakes
- Confusing it with the shortest path. Wrong result. Sum of all, or one way.
- Not checking whether all are connected. Incomplete tree. Count the edges.
- Kruskal with all pairs of many points. Memory runs out. Prim with arrays.
- Checking for cycles with DFS at each edge. Slow. Disjoint sets.
- Using it for directed graphs. Not valid. Edmonds.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is it? | All connected, n - 1 edges, smallest sum |
| Working | Kruskal or Prim? | Few edges, dense graph |
| Advanced | Why is greedy right? | Cut, exchange |
| Architect | Would you build a network like this? | No reserve, lower limit |

## LIST Remember
- n - 1 edges, no cycle.
- Kruskal sorts, Prim grows.
- Not the shortest way.
- The cheapest edge over a border is safe.
- A tree has no reserve.

# Questions

## THEORY HARD
A minimum spanning tree and a tree of the shortest ways from a start node are different things. Show this with a small example, and say which one you use for what.
ANSWER: Triangle A, B, C with AB = 2, BC = 2, AC = 3. The minimum spanning tree consists of AB and BC with the sum 4. The shortest ways from A are AB (2) and AC (3), thus the sum 5; in the spanning tree, the way from A to C would be 4 instead of 3. The spanning tree is used if the total costs of the network count, for example for cables. The tree of shortest ways is used if the travel time from a centre counts.
WHY: In code, Prim and Dijkstra differ in only one expression: Prim compares the weight of the edge, Dijkstra the distance from the start plus the weight. This is a frequent source of errors.

## MULTIPLE_CHOICE HARD
All weights of a connected graph are increased by 10. What applies?
OPTIONS:
( ) Both the minimum spanning tree and the shortest ways can change
( ) The spanning tree can change, the shortest ways remain
(*) The spanning tree remains one, the shortest ways can change
( ) Neither can change
ANSWER: Each spanning tree has exactly n - 1 edges, so each becomes more expensive by the same amount, and the order remains. Ways have different numbers of edges, so longer ones are burdened more.
WHY: Another view for the tree: Kruskal only uses the order of the edges, and this does not change. It would also remain if all weights were squared, provided that they are not negative.

## CODING HARD
Divide points (x, y) into k groups so that the smallest distance between two different groups is as large as possible. Return this distance. Use the Manhattan distance and k from 2 to the number of points.
ANSWER: Kruskal over all pairs, but stop as soon as k groups are left. The next edge that would connect two groups is the distance sought. Time O(n² log n).
WHY: Kruskal always merges the two closest groups. Continuing to merge would reduce the number below k, and stopping earlier would leave closer groups separate. The weakness of the method: a chain of single points can connect two clearly separate clouds.
EXAMPLE:
```java
class Clusters {
    private record Pair(int a, int b, int distance) {}

    static int separation(int[][] points, int k) {
        int n = points.length;
        if (k < 2 || k > n) throw new IllegalArgumentException("k = " + k);
        List<Pair> pairs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                pairs.add(new Pair(i, j, Math.abs(points[i][0] - points[j][0])
                        + Math.abs(points[i][1] - points[j][1])));
            }
        }
        pairs.sort(Comparator.comparingInt(Pair::distance));
        int[] parent = IntStream.range(0, n).toArray();
        int groups = n;
        for (Pair pair : pairs) {
            int a = find(parent, pair.a());
            int b = find(parent, pair.b());
            if (a == b) continue;
            if (groups == k) return pair.distance();
            parent[a] = b;
            groups--;
        }
        throw new IllegalStateException("cannot happen for k >= 2");
    }

    private static int find(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }
}
```

# Subtopic: Cache data structures

# Lesson

## TEXT Big picture
A cache keeps results close by, so that they need not be fetched or calculated again. It is small, so it must decide what goes when something new arrives. This decision must itself be extremely fast, otherwise the advantage is lost. The answer is a combination of two known structures: a map for finding and a linked list for the order. This is the LRU cache, one of the most frequent interview tasks of all. But the difficult questions in practice are others: how old may a value be, what happens with a hundred simultaneous requests for the same missing value, and does the cache help at all?

## TEXT Level 1: Basics
Think of a desk with room for five folders. The archive is in the cellar. Whatever you are working with lies on the desk. If a sixth is needed, the one that you have not touched for the longest time goes back to the cellar.

It works because one usually needs again what one needed recently. If you went through all the folders of the archive one after the other, the desk would be useless: each folder would be put away before it is needed again.

## TABLE Key terms
| Term | Meaning | Example |
| Hit rate | Share of answers from the cache | 95 percent |
| Eviction | Removing when full | LRU, LFU |
| LRU | Longest unused goes | Folder on the desk |
| LFU | Least often used goes | With counters |
| TTL | Lifetime | 10 minutes |
| Stampede | Many load the same value | After expiry |

## CODE First example
The effect of the size: the same requests, with one place more in the cache.
```java
public class Main {
    static int hits(int size, int... requests) {
        var cache = new LinkedHashMap<Integer, Boolean>(16, 0.75f, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<Integer, Boolean> eldest) {
                return size() > size;
            }
        };
        int hits = 0;
        for (int key : requests) if (cache.put(key, true) != null) hits++;
        return hits;
    }

    public static void main(String[] args) {
        System.out.println(hits(2, 1, 2, 3, 1, 2, 3, 1, 2, 3));      // 0
        System.out.println(hits(3, 1, 2, 3, 1, 2, 3, 1, 2, 3));      // 6
    }
}
```

## STEPS Level 2: Working knowledge
LRU by hand:
1. A map from key to node.
2. A doubly linked list, with the most recently used at the front.
3. get: find the node in the map and move it to the front.
4. put: add at the front. If it is too large, remove the last node, also from the map.
5. For this, the node must know its key.
6. Two dummy nodes save all special cases. Everything is O(1).

In practice:
7. LinkedHashMap with access order for one thread.
8. Caffeine for services: several threads, lifetime, statistics.
9. Redis if several instances are to share it.

Decide for every cache: maximum size, lifetime, what happens when the source changes, and how the hit rate is measured.

## DIAGRAM A request to the cache
Request -> Look in the map : key
Look in the map -> Move to the front : hit
Look in the map -> Load from the source : miss
Load from the source -> Add at the front : store
Add at the front -> Remove the last one : full
Move to the front -> Answer : value
Remove the last one -> Answer : value

## TEXT Level 3: Advanced
LRU has a weakness: a single pass over many entries, such as an export, displaces everything useful. LFU does not have it but holds on to former favourites for too long. Modern methods combine both. Caffeine uses W-TinyLFU: a new entry only gets in if it is estimated to be used more often than the one it displaces. The estimate comes from a tiny, approximate counter.

LFU in O(1): a map from key to node, one from frequency to a list of the nodes, and the smallest frequency as a number. When used, a node moves to the next list.

With several threads, LRU is difficult, since every reading changes the order. A lock around everything becomes a bottleneck. Caffeine writes accesses into buffers and adjusts the order later.

Expiry: checking everything regularly would be expensive. So one checks when accessing and tidies up in portions. If all entries have the same lifetime, a queue is enough. For different ones, there is the timer wheel.

Against the stampede: only one loads per key, all others wait for the same result. In Caffeine, get(key, loader) does this. In addition, vary the lifetime slightly, so that not everything expires at the same time.

Store "does not exist" too, but briefly. Otherwise each request for a missing key goes to the database.

## CODE Production example
An LRU cache written by hand, as wanted in interviews: map plus doubly linked list. In a service, you would use Caffeine instead.
```java
class LruCache<K, V> {
    private static final class Node<K, V> {
        final K key;
        V value;
        Node<K, V> newer;
        Node<K, V> older;
        Node(K key, V value) { this.key = key; this.value = value; }
    }

    private final int capacity;
    private final Map<K, Node<K, V>> nodes = new HashMap<>();
    private final Node<K, V> newest = new Node<>(null, null);      // dummy nodes
    private final Node<K, V> oldest = new Node<>(null, null);

    LruCache(int capacity) {
        if (capacity < 1) throw new IllegalArgumentException("capacity " + capacity);
        this.capacity = capacity;
        newest.older = oldest;
        oldest.newer = newest;
    }

    synchronized Optional<V> get(K key) {
        Node<K, V> node = nodes.get(key);
        if (node == null) return Optional.empty();
        unlink(node);
        linkAsNewest(node);
        return Optional.of(node.value);
    }

    synchronized void put(K key, V value) {
        Objects.requireNonNull(value);
        Node<K, V> node = nodes.get(key);
        if (node != null) {
            node.value = value;
            unlink(node);
        } else {
            if (nodes.size() == capacity) {
                Node<K, V> last = oldest.newer;
                unlink(last);
                nodes.remove(last.key);
            }
            node = new Node<>(key, value);
            nodes.put(key, node);
        }
        linkAsNewest(node);
    }

    private void unlink(Node<K, V> node) {
        node.newer.older = node.older;
        node.older.newer = node.newer;
    }

    private void linkAsNewest(Node<K, V> node) {
        node.older = newest.older;
        node.newer = newest;
        newest.older.newer = node;
        newest.older = node;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Interview, one thread | Map plus list | Shows understanding |
| Simple tool | LinkedHashMap | A few lines |
| Service, one instance | Caffeine | Threads, expiry, statistics |
| Several instances, must agree | Redis | One shared state |
| Files for browsers | HTTP headers, CDN | Request does not even arrive |

## TEXT Level 4: Architect
First ask whether a cache is needed. A missing index is cheaper to repair than an outdated value. A cache is worthwhile if the source is slow or expensive, values are often read, and a certain age is acceptable.

Calculate with the hit rate: with 1 millisecond for a hit and 100 for a miss, 90 percent gives about 11 milliseconds on average, 99 percent about 2. The last few percent count more than the first.

Consider failure: does the source cope if the cache is empty? If not, it is no longer an acceleration but a necessary part, and needs operating accordingly.

With several instances, each has its own state. For a few seconds, users see different values depending on where they land. Agree on this with the business.

## TEXT A design decision
Song pages need 80 milliseconds, of which 60 are for the database. Option one: Caffeine with a lifetime of one minute in each instance. Option two: Redis. Option three: a precomputed table.

The most popular 10,000 songs account for 92 percent of the requests. The team chooses option one: 20 megabytes per instance, no additional system. A changed title is visible after a minute at the latest, which the editors accept.

## LIST Common mistakes
- No maximum size. Memory leak. Limit.
- Same lifetime for everything. All expire at once. Vary it.
- Returning mutable objects. A caller changes the cache. Unchangeable values.
- Not measuring the hit rate. Nobody knows whether it helps. Statistics.
- User missing in the key. Foreign data displayed. Complete key.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does LRU mean? | Longest unused goes |
| Working | Build it in O(1) | Map, doubly linked list |
| Advanced | Weakness of LRU? | Scans, W-TinyLFU |
| Architect | Do you need a cache? | Source, age, hit rate, failure |

## LIST Remember
- Map for finding, list for the order.
- Size and lifetime always.
- One loads, the others wait.
- Measure the hit rate.
- First the index, then the cache.

# Questions

## MULTIPLE_CHOICE HARD
A cache with LRU and 1,000 places has a hit rate of 95 percent. Every hour, an export reads all 50,000 records once through the same cache. What happens, and what helps best?
OPTIONS:
( ) Nothing, as LRU recognises that they are read only once
( ) The cache grows to 50,000 entries, so a larger memory is needed
(*) The export displaces all useful entries; it should bypass the cache, or an eviction that takes frequency into account should be used
( ) The hit rate rises, as more data has been loaded
ANSWER: LRU only looks at when something was last used. The records of the export are all newer than the popular entries and displace them completely. Afterwards, the cache is filled with useless data.
WHY: This is called cache pollution. Methods such as W-TinyLFU only admit an entry if it is probably used more often than the one it displaces. Databases such as PostgreSQL use a small separate ring of buffers for large scans for the same reason.

## CODING HARD
Write a cache in which each key is loaded only once, even if 100 threads request it at the same time. Failed attempts must not be stored. Use only the JDK.
ANSWER: The map contains `CompletableFuture`s instead of values. `putIfAbsent` decides who loads. All others wait for the same future. In the event of an error, the entry is removed before the future is completed with the error, so that the next request tries again.
WHY: `computeIfAbsent` with the loading inside would also load only once but would hold a lock in the map while loading and block other keys in the same bucket. There is no maximum size and no lifetime here; Caffeine offers all this together.
EXAMPLE:
```java
class LoadOnce<K, V> {
    private final ConcurrentMap<K, CompletableFuture<V>> entries = new ConcurrentHashMap<>();
    private final Function<K, V> loader;

    LoadOnce(Function<K, V> loader) { this.loader = loader; }

    V get(K key) {
        CompletableFuture<V> mine = new CompletableFuture<>();
        CompletableFuture<V> existing = entries.putIfAbsent(key, mine);
        if (existing != null) return existing.join();
        try {
            V value = loader.apply(key);
            mine.complete(value);
            return value;
        } catch (RuntimeException | Error e) {
            entries.remove(key, mine);
            mine.completeExceptionally(e);
            throw e;
        }
    }
}
```

## SCENARIO MEDIUM
After introducing a cache for product pages, the average response time falls from 90 to 30 milliseconds. A week later, customers complain that they see old prices, and one saw the shopping basket of somebody else. Analyse both and correct them.
ANSWER: The foreign basket is the more serious one and comes first: switch off the cache for this page immediately.
- Cause: data of a user is stored under a key that does not contain the user, for example the whole page under the product number. Only store what is the same for all, and load the basket separately. If personal data is to be stored, the user belongs in the key.
- Check HTTP caches too: personal answers need `Cache-Control: private` or `no-store`, otherwise a proxy stores them.
- Clarify who saw what, and inform those responsible for data protection.
- Old prices: agree with the business on how old a price may be. Shorten the lifetime, and remove the entry when the price changes, after the transaction has been committed.
- The price that is binding is always read freshly at checkout.
- Tests: two users in succession on the same page; change of price, then reading.
WHY: The mean value had improved, and yet the cache was wrong. What may be stored, for whom and for how long belongs in the design of each cache, not in the troubleshooting.
