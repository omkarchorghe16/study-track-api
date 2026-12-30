# Topic: Data Structures and Algorithms

# Subtopic: Trees

# Lesson

## TEXT Big picture
Folders, comments with replies, categories, the elements of a web page: much of what we work with branches out. A tree describes this: each element has one parent and any number of children. In addition, trees are the secret of fast searching. If each step halves what remains, twenty steps are enough for a million entries. Indexes of databases, TreeMap and priority queues are based on it. This group shows how to walk through a tree, how search trees and heaps are ordered, and how a trie finds words by their beginning.

## TEXT Level 1: Basics
Think of a family tree that hangs upside down. At the top is the root. Each person has exactly one place, and there is exactly one way from the top to each one. Whoever has no children is a leaf.

The height is the number of generations. With two children each, there are 1, 2, 4, 8 people per generation. So after only twenty generations, there are more than a million.

## TABLE Key terms
| Term | Meaning | Example |
| Root | Node without a parent | Topmost category |
| Leaf | Node without children | Single song |
| Depth | Distance from the root | Root has 0 |
| Height | Longest way downwards | Decides the effort |
| Subtree | A node with everything below it | One genre |
| Balanced | All branches about equally deep | Height log n |
| Binary tree | At most two children | Search tree, heap |

## CODE First example
A tree with any number of children, and two questions that every node answers with the help of its children.
```java
public class Main {
    record Genre(String name, int songs, List<Genre> children) {
        int total() {
            return songs + children.stream().mapToInt(Genre::total).sum();
        }
        int height() {
            return children.stream().mapToInt(child -> 1 + child.height()).max().orElse(0);
        }
    }

    public static void main(String[] args) {
        var metal = new Genre("Metal", 40, List.of());
        var rock = new Genre("Rock", 100, List.of(metal, new Genre("Punk", 30, List.of())));
        var all = new Genre("All", 0, List.of(rock, new Genre("Jazz", 50, List.of())));
        System.out.println(all.total() + " " + all.height());        // 220 2
    }
}
```

## STEPS Level 2: Working knowledge
How to approach a tree task:
1. Ask: what does a node have to know from its children? Sum, height, yes or no.
2. What is the answer for an empty tree? That is the base case.
3. How do I form my answer from those of the children?
4. Does information have to go from the top to the bottom? Then pass it as a parameter.
5. Is it about levels or the shortest way? Then a queue instead of recursion.

Which tree for what:
6. Order and ranges: search tree, in Java TreeMap.
7. Always the smallest or largest: heap, PriorityQueue.
8. Beginnings of words: trie.
9. Data on disk: B-tree, in every database.

## DIAGRAM Kinds of trees
Tree -> Binary tree : at most two children
Tree -> Trie : one child per letter
Tree -> B-tree : hundreds of children
Binary tree -> Search tree : left smaller
Binary tree -> Heap : parent smaller
Search tree -> TreeMap : kept balanced
Heap -> PriorityQueue : in an array

## TEXT Level 3: Advanced
Nearly every effort in a tree depends on the height, not on the number. A balanced one with a million nodes has a height of about 20. If it degenerates into a chain, it is a million. This is why balancing is so important.

The number of nodes and edges is fixed: n nodes have n - 1 edges. If there are more, it is not a tree but a graph with a cycle.

Recursion needs as many stack frames as the tree is deep. With a balanced tree this is no problem. With data from users, for example nested JSON, the depth can be chosen by an attacker. Jackson therefore limits it.

A B-tree has several hundred children per node, since reading a page from disk costs the same regardless of whether it contains one key or three hundred. With 300 children, three to four levels are enough for a hundred million rows.

Trees in a database table are stored with a reference to the parent. A recursive query (with recursive) loads a whole subtree at once instead of one query per level.

## CODE Production example
Building a tree of comments from flat rows, as they come from the database: one pass with a map, without a query per level. Rows whose parent is missing are not lost.
```java
record Row(long id, Long parentId, String text) {}
record Comment(long id, String text, List<Comment> replies) {}

class CommentTree {
    static List<Comment> build(List<Row> rows) {
        Map<Long, Comment> byId = new LinkedHashMap<>();
        for (Row row : rows) {
            byId.put(row.id(), new Comment(row.id(), row.text(), new ArrayList<>()));
        }
        List<Comment> roots = new ArrayList<>();
        for (Row row : rows) {
            Comment comment = byId.get(row.id());
            Comment parent = row.parentId() == null ? null : byId.get(row.parentId());
            if (parent == null) roots.add(comment);        // top level, or parent was deleted
            else parent.replies().add(comment);
        }
        return roots;
    }

    static String print(List<Comment> comments, int depth) {
        StringBuilder text = new StringBuilder();
        for (Comment comment : comments) {
            text.append("  ".repeat(depth)).append(comment.text()).append('\n')
                    .append(print(comment.replies(), depth + 1));
        }
        return text.toString();
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| In which order do I visit the nodes? | Binary trees and traversals |
| How does TreeMap find a value? | Binary search trees |
| Which are the ten most played songs? | Heaps |
| How does a suggestion list work? | Tries |

## TEXT Level 4: Architect
There are several ways of storing a tree in a relational database. A reference to the parent is simple and enough for most cases, together with a recursive query. A path such as 1/5/12 makes "everything below" quick but moving expensive. A table of all ancestors is fast when reading and laborious when writing. Choose by what happens more often.

Limit the depth. A tree of categories with more than four levels is no longer used by anybody, and comments become unreadable on a telephone from the fifth level on.

## TEXT A design decision
Genres form a tree with 4,000 nodes that changes once a month. Each page shows the path to the root. Option one: a recursive query per page. Option two: load the whole tree into memory at the start and when it changes. Option three: store the path as text with each genre.

The team chooses option two. 4,000 nodes are under a megabyte, and each question is answered without the database.

## LIST Common mistakes
- One query per node. Hundreds of queries. Load everything, build with a map.
- Forgetting the empty tree. NullPointerException. Base case first.
- Assuming that a tree is balanced. Slow, deep recursion. Check.
- Cycle in the data. Endless recursion. Check when saving.
- Confusing heap and search tree. A heap is not sorted. Know the rule.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a tree? | Root, one parent, no cycle |
| Working | Calculate the height | Base case, maximum of the children |
| Advanced | Why B-trees in databases? | Few levels, pages |
| Architect | How do you store a tree in SQL? | Parent, path, ancestors, trade-off |

## LIST Remember
- One way from the root to each node.
- The height determines the effort.
- Answer the question from the children's answers.
- Balanced means logarithmic.
- Beware of depth from outside.

# Subtopic: Trees › Binary trees and traversals

# Lesson

## TEXT Big picture
In a list there is one natural order. In a tree there are several: first the node itself or first its children, in depth or level by level? The choice depends on what you want to do. Whoever copies a tree needs the parent first. Whoever calculates sizes needs the children first. Whoever searches for the nearest one goes level by level. Four traversals cover nearly everything, and most tree tasks in interviews are one of them with a small addition. This lesson shows how to choose, and how to do without recursion if the tree is very deep.

## TEXT Level 1: Basics
Think of a tour through a house with rooms that lead to further rooms. You can write down each room as you enter it (preorder). You can write it down only when you leave it, after everything behind it has been seen (postorder). Or you look at all the rooms on the ground floor first, then at the first floor (level order).

The rooms are the same, only the list looks different.

## TABLE Key terms
| Traversal | Order | Typical use |
| Preorder | Node, left, right | Copy, store |
| Inorder | Left, node, right | Sorted output of a search tree |
| Postorder | Left, right, node | Sizes, delete |
| Level order | Row by row | Shortest way, levels |
| DFS | In depth, stack or recursion | The first three |
| BFS | In breadth, queue | Level order |

## CODE First example
The same tree in four orders. In the first three, only the position of one line changes.
```java
public class Main {
    record Node(int value, Node left, Node right) {}

    static void walk(Node node, List<Integer> pre, List<Integer> in, List<Integer> post) {
        if (node == null) return;
        pre.add(node.value());
        walk(node.left(), pre, in, post);
        in.add(node.value());
        walk(node.right(), pre, in, post);
        post.add(node.value());
    }

    static List<Integer> levels(Node root) {
        List<Integer> result = new ArrayList<>();
        Queue<Node> queue = new ArrayDeque<>();
        if (root != null) queue.add(root);
        while (!queue.isEmpty()) {
            Node node = queue.remove();
            result.add(node.value());
            if (node.left() != null) queue.add(node.left());
            if (node.right() != null) queue.add(node.right());
        }
        return result;
    }

    public static void main(String[] args) {
        Node root = new Node(4, new Node(2, new Node(1, null, null), new Node(3, null, null)),
                new Node(6, null, new Node(7, null, null)));
        List<Integer> pre = new ArrayList<>(), in = new ArrayList<>(), post = new ArrayList<>();
        walk(root, pre, in, post);
        System.out.println(pre + " " + in);      // [4, 2, 1, 3, 6, 7] [1, 2, 3, 4, 6, 7]
        System.out.println(post + " " + levels(root));   // [1, 3, 2, 7, 6, 4] [4, 2, 6, 1, 3, 7]
    }
}
```

## STEPS Level 2: Working knowledge
Choosing the traversal:
1. The parent must be known before its children: preorder.
2. The answer depends on both subtrees: postorder. Height, sum, balanced, diameter.
3. A search tree in sorted order: inorder.
4. Something per level or the smallest depth: level order.

Building blocks:
5. Take one level at a time: remember the size of the queue before the loop, then take exactly that many.
6. Pass information downwards as a parameter: path, permitted range.
7. Return several values from below: a record.
8. End early: a special value, such as -1 for "not balanced".

All need O(n) time. Memory: recursion the height, level order the widest level, up to n/2.

## DIAGRAM Order of a level traversal
Node 4 -> Node 2 : first level
Node 4 -> Node 6 : first level
Node 2 -> Node 1 : second level
Node 2 -> Node 3 : second level
Node 6 -> Node 7 : second level

## TEXT Level 3: Advanced
Without recursion, a stack of your own is needed. Preorder is simple: take one off, push the right one, then the left one. Inorder: go left as far as possible, take one off, then turn to the right. Postorder is the hardest; a trick is preorder with the sides swapped, and the result reversed.

A frequent mistake is a hidden quadratic effort: if the method for "balanced" calls the height for each node, each subtree is walked through again and again. Return both in one pass.

The diameter, the longest way between two nodes, need not go through the root. For each node, add the depths on the left and on the right, note the largest value, and return only the longer one upwards. What is noted and what is returned are different things. This pattern recurs in many hard tasks.

A tree can be rebuilt from preorder and inorder if all values are different: the first in preorder is the root, and its position in inorder divides left and right. Preorder and postorder alone are not enough.

For storing, preorder with marks for empty places is sufficient.

Morris traversal manages with constant memory by temporarily changing references. This is hardly ever sensible with several threads.

## CODE Production example
Storing a tree as text and reading it again. Preorder with a mark for empty places is unambiguous. Reading checks the input, as it comes from outside.
```java
record Node(int value, Node left, Node right) {}

class TreeText {
    static String write(Node root) {
        StringBuilder text = new StringBuilder();
        write(root, text);
        return text.toString().strip();
    }

    private static void write(Node node, StringBuilder text) {
        if (node == null) {
            text.append("# ");
            return;
        }
        text.append(node.value()).append(' ');
        write(node.left(), text);
        write(node.right(), text);
    }

    static Node read(String text) {
        Iterator<String> parts = List.of(text.split(" ")).iterator();
        Node root = read(parts, 0);
        if (parts.hasNext()) throw new IllegalArgumentException("too much text");
        return root;
    }

    private static Node read(Iterator<String> parts, int depth) {
        if (depth > 1_000) throw new IllegalArgumentException("too deep");
        if (!parts.hasNext()) throw new IllegalArgumentException("text ends too early");
        String part = parts.next();
        if (part.equals("#")) return null;
        int value = Integer.parseInt(part);
        Node left = read(parts, depth + 1);             // the order is important
        Node right = read(parts, depth + 1);
        return new Node(value, left, right);
    }
}
```

## TABLE This or that
| Way | Memory | Choose when |
| Recursion | Height of the tree | Balanced, clear code |
| Own stack | Height, on the heap | Very deep trees |
| Queue | Widest level | Levels, nearest one |
| Iterator | Height | Caller may stop early |

## TEXT Level 4: Architect
Walking through a tree is often linked with work for each node: writing, sending, deleting. If it breaks off in the middle, half has been done. So separate the two: first collect what has to be done, then carry it out in portions.

The order when deleting is a decision of the business. First the children, then the parent (postorder), so that no child is ever left without a parent. Databases do this with "on delete cascade", which is convenient and dangerous, as a single command may delete thousands of rows.

If a library should offer trees, give callers a stream or an iterator. Then they can stop early.

## TEXT A design decision
An administrator deletes a folder with an unknown number of subfolders and files. Option one: recursively in one transaction. Option two: mark the folder as deleted and let a job clear up in portions. Option three: cascade in the database.

The team chooses option two. The user sees the effect at once, a mistake can be undone for 30 days, and a folder with 200,000 files does not block the table.

## LIST Common mistakes
- Calculating the height for each node again. Quadratic. One pass with two results.
- Not remembering the size of the level. Levels mix. Before the loop.
- Pushing left before right. Wrong order. Right first.
- Only checking the direct children in a search tree. Overlooks deeper errors. Pass the range.
- Recursion with depth from outside. StackOverflowError. Limit it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Name the traversals | Pre, in, post, level, examples |
| Working | Output level by level | Queue, size of the level |
| Advanced | Diameter of a tree | Note one thing, return another |
| Architect | How do you delete a large tree? | Portions, mark, undo |

## LIST Remember
- Children needed: postorder.
- Parent needed: preorder.
- Sorted: inorder of a search tree.
- Levels: queue.
- Two results in one pass instead of two passes.

# Questions

## THEORY MEDIUM
For which tasks do you choose postorder, and for which level order? Give two examples of each and the memory needed.
ANSWER: Postorder if a node needs the results of its subtrees: calculating the height or size, checking whether it is balanced, or deleting, so that children go before their parents. Memory: the height of the tree. Level order if the distance from the root matters: the smallest depth of a leaf, the right-hand view, the average per level. Memory: the widest level, in a full tree half of all nodes.
WHY: For the smallest depth, level order may stop at the first leaf, while recursion looks at the whole tree. With a deep, narrow tree, level order needs less memory; with a full, wide one, recursion does.

## MULTIPLE_CHOICE HARD
Which two traversals are enough to rebuild any binary tree with different values unambiguously?
OPTIONS:
( ) Preorder and postorder
( ) Level order and postorder
(*) Preorder and inorder
( ) Inorder alone
ANSWER: Preorder names the root first. Its position in inorder shows which values belong to the left and which to the right. This is repeated for both parts.
WHY: With preorder and postorder, a node with only one child is ambiguous: it could be on the left or on the right. For the same reason, level order with postorder is not enough. With inorder alone, any value could be the root.

## CODE_OUTPUT HARD
What is printed?
```java
public class Main {
    record Node(int value, Node left, Node right) {}
    static int best = 0;

    static int depth(Node node) {
        if (node == null) return 0;
        int left = depth(node.left());
        int right = depth(node.right());
        best = Math.max(best, left + right);
        return 1 + Math.max(left, right);
    }

    public static void main(String[] args) {
        Node a = new Node(3, new Node(4, new Node(5, null, null), null), null);
        Node b = new Node(6, null, new Node(7, new Node(8, null, null), null));
        Node root = new Node(1, new Node(2, a, b), null);
        System.out.println(depth(root) + " " + best);
    }
}
```
ANSWER: `5 6`. The depth is 5 nodes: 1, 2, 3, 4, 5. The longest way leads from 5 through 4, 3, 2, 6 and 7 to 8. It has 6 edges and does not touch the root.
WHY: `best` notes the sum of both sides, whereas only the longer side is returned upwards, since a way cannot branch. Whoever only calculates left plus right at the root gets 4.

## CODING MEDIUM
Write a method that checks whether a binary tree is balanced: for each node, the heights of the two subtrees differ by at most 1. The effort should be O(n).
ANSWER: Postorder in a single pass. The method returns the height, or -1 as soon as a subtree is not balanced. This value is passed straight on upwards.
WHY: The obvious solution calculates the heights for each node separately, which is O(n²) for a chain and O(n log n) in a balanced tree. Combining two results in one return value works here because a height is never negative. A record would be clearer.
EXAMPLE:
```java
class Balance {
    record Node(int value, Node left, Node right) {}

    static boolean isBalanced(Node root) {
        return height(root) >= 0;
    }

    private static int height(Node node) {
        if (node == null) return 0;
        int left = height(node.left());
        if (left < 0) return -1;
        int right = height(node.right());
        if (right < 0 || Math.abs(left - right) > 1) return -1;
        return 1 + Math.max(left, right);
    }
}
```

## CODING HARD
Write an iterator that delivers the values of a binary tree in inorder, without collecting all of them beforehand. `next` should be O(1) on average.
ANSWER: A stack holds the nodes whose left side is finished or being processed. At the start and after each output, one goes down to the left as far as possible. Each node goes on the stack once, so it is amortised O(1). Memory: the height.
WHY: Collecting everything first needs O(n) memory and does all the work even if the caller only wants the first three values. Search trees such as `TreeMap` offer exactly this kind of iterator.
EXAMPLE:
```java
class InorderIterator implements Iterator<Integer> {
    record Node(int value, Node left, Node right) {}

    private final Deque<Node> open = new ArrayDeque<>();

    InorderIterator(Node root) { goLeft(root); }

    @Override public boolean hasNext() { return !open.isEmpty(); }

    @Override public Integer next() {
        if (open.isEmpty()) throw new NoSuchElementException();
        Node node = open.pop();
        goLeft(node.right());
        return node.value();
    }

    private void goLeft(Node node) {
        for (; node != null; node = node.left()) open.push(node);
    }
}
```

# Subtopic: Trees › Binary search trees

# Lesson

## TEXT Big picture
A HashMap answers "is it there?". It does not answer "what comes next?", "how many lie between 10 and 20?" or "which is the smallest?". For this, the data must be ordered, and it must be possible to add to it without sorting everything again. That is what a search tree does: on the left everything smaller, on the right everything larger. Each comparison excludes one side. In Java, it is found in TreeMap and TreeSet, in databases as the index. The weak point is the shape: only a balanced tree is fast, and nobody has to build that themselves.

## TEXT Level 1: Basics
Think of the game of guessing a number between 1 and 100. You say 50, the other says "higher", you say 75. After seven questions at the latest you know the number.

A search tree has stored these questions: at the top is the 50, on the left the questions for the smaller half, on the right those for the larger one. But if somebody asks "1? 2? 3?", it takes a hundred questions. A tree into which sorted values are inserted looks exactly like this.

## TABLE Key terms
| Term | Meaning | In TreeMap |
| Order rule | Left smaller, right larger | By Comparator |
| Floor | Largest one not above | floorKey |
| Ceiling | Smallest one not below | ceilingKey |
| Range | From to | subMap |
| Degenerate | All on one side | Does not happen |
| Red-black tree | Balances itself | Inside of TreeMap |

## CODE First example
Inserting and searching. Sorted input makes a chain, mixed input a flat tree.
```java
public class Main {
    static class Node {
        final int value;
        Node left, right;
        Node(int value) { this.value = value; }
    }

    static Node insert(Node node, int value) {
        if (node == null) return new Node(value);
        if (value < node.value) node.left = insert(node.left, value);
        else if (value > node.value) node.right = insert(node.right, value);
        return node;
    }

    static int height(Node node) {
        return node == null ? 0 : 1 + Math.max(height(node.left), height(node.right));
    }

    public static void main(String[] args) {
        Node sorted = null, mixed = null;
        for (int v : new int[] {1, 2, 3, 4, 5, 6, 7}) sorted = insert(sorted, v);
        for (int v : new int[] {4, 2, 6, 1, 3, 5, 7}) mixed = insert(mixed, v);
        System.out.println(height(sorted) + " " + height(mixed));       // 7 3
    }
}
```

## STEPS Level 2: Working knowledge
Using TreeMap and TreeSet:
1. Next free appointment: ceilingKey(time).
2. Which tariff applies to this quantity: floorEntry(quantity).
3. Everything in a period: subMap(from, true, to, false).
4. Smallest and largest: firstKey, lastKey, pollFirstEntry.
5. Your own order: pass a Comparator. It must fit equals, since the tree considers compare = 0 to be equal.

In tasks with search trees:
6. Inorder gives sorted values. The kth smallest is the kth in inorder.
7. Checking validity: pass on the permitted range, do not just compare with the children.
8. Common ancestor of two values: the first node that lies between them.
9. Deleting a node with two children: replace it by the smallest one on the right.

## DIAGRAM Searching for 5
Start at 4 -> Go to 6 : 5 is larger
Go to 6 -> Go to 5 : 5 is smaller
Go to 5 -> Found : equal
Start at 4 -> Left half : is excluded
Go to 6 -> Right side of 6 : is excluded

## TEXT Level 3: Advanced
A red-black tree keeps itself in shape with colours and rotations: no way is more than twice as long as another. So all operations are guaranteed to be O(log n), not only on average. AVL trees are balanced more strictly: searching is a little faster, changing a little slower.

TreeMap uses only the comparison, not equals. A TreeSet with String.CASE_INSENSITIVE_ORDER considers "Rock" and "rock" to be the same. If the Comparator only compares the year, two songs of the same year cannot both be in it. Add a second criterion.

How many values lie below x? TreeMap cannot answer this quickly: headMap(x).size() counts one by one. For this, one stores the size of the subtree in each node, or uses a Fenwick tree.

For several threads, there is ConcurrentSkipListMap: a list with several levels of shortcuts. It is easier to change without locks than a tree.

Compared with a HashMap, a TreeMap is slower: at a million entries about 20 comparisons with jumps through memory. Only use it if you need the order.

If the data does not change, a sorted array with binary search is more compact and faster.

## CODE Production example
Booking a rehearsal room: a new period must not overlap an existing one. With the order, one look at the two neighbours is enough.
```java
record Booking(LocalDateTime from, LocalDateTime to, String band) {
    Booking {
        if (!from.isBefore(to)) throw new IllegalArgumentException("from must be before to");
    }
}

class RoomCalendar {
    private final NavigableMap<LocalDateTime, Booking> byStart = new TreeMap<>();

    synchronized boolean book(Booking wish) {
        var before = byStart.floorEntry(wish.from());
        if (before != null && before.getValue().to().isAfter(wish.from())) return false;
        var after = byStart.ceilingEntry(wish.from());
        if (after != null && after.getKey().isBefore(wish.to())) return false;
        byStart.put(wish.from(), wish);
        return true;
    }

    /** First gap of the given length from the given time on. */
    synchronized LocalDateTime nextFree(LocalDateTime from, Duration length) {
        LocalDateTime start = from;
        var running = byStart.floorEntry(from);
        if (running != null && running.getValue().to().isAfter(start)) {
            start = running.getValue().to();
        }
        for (Booking next : byStart.tailMap(start, true).values()) {
            if (!next.from().isBefore(start.plus(length))) break;     // the gap is large enough
            start = next.to();
        }
        return start;
    }
}
```

## TABLE This or that
| Need | Structure | Effort |
| Only by key | HashMap | O(1) on average |
| Order, neighbours, ranges | TreeMap | O(log n) |
| Fixed, sorted data | Array and binary search | O(log n), compact |
| Only the smallest | PriorityQueue | O(log n), peek O(1) |
| Data on disk | B-tree index | Few pages |
| Sorted, many threads | ConcurrentSkipListMap | O(log n) |

## TEXT Level 4: Architect
An index in the database is this structure on disk. From this follow its rules: an index on (artist, year) helps with a search for artist or for artist and year, but not for year alone, as in a telephone directory. A condition such as lower(title) does not use an index on title, since the order is a different one. And "like 'abc%'" can use it, "like '%abc'" cannot.

Keys that keep increasing are inserted at the right edge. This is good for writing. Random UUIDs hit a different page each time and make the index larger and slower. UUID version 7 begins with the time and avoids this.

## TEXT A design decision
Bookings of rooms must not overlap, with four instances of the service. Option one: the class above in memory. Option two: check in the database before inserting. Option three: an exclusion constraint of PostgreSQL over room and period.

Option one only applies to one instance. Option two allows two simultaneous requests to get through. The team chooses option three, which uses a search tree for ranges internally and makes an overlap impossible.

## LIST Common mistakes
- Checking only the direct children. Invalid trees are accepted. Pass the range.
- Comparator without a second criterion. Entries disappear. Add the id.
- TreeMap without need for order. Slower. HashMap.
- Building your own tree with sorted input. Chain. TreeMap.
- Comparing by subtraction. Overflow, wrong order. Integer.compare.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the rule? | Left smaller, right larger, for all below |
| Working | Is this tree valid? | Range from above, or inorder |
| Advanced | Why red-black? | Guaranteed logarithmic height |
| Architect | When does an index help? | Beginning of the key, order |

## LIST Remember
- Order plus fast insertion.
- Everything depends on the height.
- TreeMap for neighbours and ranges.
- compare = 0 means equal.
- An index is a search tree.

# Questions

## THEORY MEDIUM
What can a `TreeMap` do that a `HashMap` cannot, and what does it cost? Name two practical examples.
ANSWER: It keeps the keys sorted and answers questions about the order: smallest and largest key, next larger or smaller one (`ceilingKey`, `floorKey`) and ranges (`subMap`). It costs O(log n) per access instead of O(1) on average, and keys must be comparable. Examples: finding the right price for a quantity with `floorEntry`, or the next free appointment with `ceilingEntry`.
WHY: Sorting a `HashMap` for each question would cost O(n log n) every time. If sorted output is needed only once at the end, however, a `HashMap` with one sorting is the better choice.

## THEORY HARD
Why is it not enough, when checking a search tree, to compare each node with its two children? Give an example, and describe a correct method.
ANSWER: The rule applies to all nodes of a subtree. Example: root 10, right child 15, and its left child 6. Each comparison between parent and child is correct (15 > 10, 6 < 15), but the 6 is in the right half of 10. Correct is to pass on the permitted range: to the left, the upper limit becomes the value of the node, to the right the lower limit. Alternatively, inorder must be strictly increasing.
WHY: The limits should be `null` or `long`, not `Integer.MIN_VALUE`: a node may have this value itself. With both methods, each node is visited once, thus O(n).

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.*;

public class Main {
    record Song(String title, int year) {}

    public static void main(String[] args) {
        Set<Song> songs = new TreeSet<>(Comparator.comparingInt(Song::year));
        songs.add(new Song("A", 1999));
        songs.add(new Song("B", 1985));
        songs.add(new Song("C", 1999));
        System.out.println(songs.size() + " " + songs.contains(new Song("X", 1985)));

        TreeMap<Integer, String> discount = new TreeMap<>(Map.of(1, "0%", 10, "5%", 50, "9%"));
        System.out.println(discount.floorEntry(49).getValue() + " " + discount.floorEntry(50).getValue()
                + " " + discount.floorEntry(0) + " " + discount.higherKey(10));
    }
}
```
ANSWER: `2 true` and `5% 9% null 50`. The `TreeSet` only uses the comparison by year. "C" is regarded as equal to "A" and is not added. For the same reason, it claims to contain a song "X". `floorEntry` finds the largest key that is not larger, for 0 there is none.
WHY: The contents of a `TreeSet` depend on the `Comparator` and not on `equals`. With `thenComparing(Song::title)`, all three would be in it. This mistake loses data without a message.

## CODING MEDIUM
Return the kth smallest value of a binary search tree. `k` begins with 1. Stop as soon as the value has been found.
ANSWER: Inorder delivers the values in ascending order. With a stack of your own, you can stop after k values. Time O(h + k), memory O(h) with the height h.
WHY: Collecting everything into a list would always be O(n). If this question is asked often and the tree changes, store the size of the subtree in each node: then a single way down is enough, O(h).
EXAMPLE:
```java
class KthSmallest {
    record Node(int value, Node left, Node right) {}

    static int find(Node root, int k) {
        Deque<Node> open = new ArrayDeque<>();
        Node node = root;
        while (node != null || !open.isEmpty()) {
            while (node != null) {
                open.push(node);
                node = node.left();
            }
            node = open.pop();
            if (--k == 0) return node.value();
            node = node.right();
        }
        throw new IllegalArgumentException("k is larger than the tree");
    }
}
```

## SCENARIO MEDIUM
A table with 80 million plays has an index on `(listener_id, played_at)`. The query "all plays of the last hour" takes 40 seconds, the query "plays of listener 7 in the last hour" two milliseconds. The team is surprised, since `played_at` is in the index. Explain it, and suggest a solution.
ANSWER: The index is sorted by listener first and only within a listener by time. It is like a telephone directory: sorted by surname, then by first name. For one listener, all entries of the last hour lie next to each other. For all listeners, they are scattered over the whole index, so everything has to be read.
- Look at the plan with `explain (analyze, buffers)`, whether the whole table is read.
- A second index on `played_at` makes the period a connected range.
- With data that arrives in time order, a BRIN index is an alternative: tiny, and well suited to such ranges.
- Each index slows down writing and needs space. So check whether the query is frequent. For a report once a day, 40 seconds may be acceptable.
- With very large amounts, partition by day; then old data can also be removed cheaply.
WHY: Newer versions of PostgreSQL can sometimes skip the first column, but only sensibly if it has few different values. With millions of listeners, this does not help.

# Subtopic: Trees › Heaps

# Lesson

## TEXT Big picture
Often you do not need everything sorted but only the most important thing next: the most urgent task, the shortest distance, the ten most played songs. Sorting everything for this is wasteful, especially if new items keep arriving. A heap gives the smallest element at once and puts itself in order after each change with a few swaps. It is contained in Java as PriorityQueue and is the engine of Dijkstra's algorithm and of every scheduler. The most useful trick in daily work is at first surprising: for the ten largest you use a heap with the smallest on top.

## TEXT Level 1: Basics
Think of a company in which every boss earns more than the direct employees. Then the person at the very top earns the most. But whether somebody in one department earns more than somebody in another, you do not know.

If the top person leaves, somebody from the bottom takes the place for the moment and swaps downwards with the better paid, until it is right again. Only one path is concerned, not the whole company.

## TABLE Key terms
| Term | Meaning | Example |
| Min-heap | Smallest on top | PriorityQueue |
| Max-heap | Largest on top | Comparator.reverseOrder |
| Sift up | New element climbs | After add |
| Sift down | Element sinks | After poll |
| Top k | The k largest | Heap of size k |
| Heapify | Turn an array into a heap | O(n) |

## CODE First example
The three most played, from any number of values, with a heap that never becomes larger than three.
```java
public class Main {
    static List<Integer> largest(int[] plays, int k) {
        PriorityQueue<Integer> best = new PriorityQueue<>();      // smallest on top
        for (int value : plays) {
            best.add(value);
            if (best.size() > k) best.poll();                     // the weakest one leaves
        }
        List<Integer> result = new ArrayList<>();
        while (!best.isEmpty()) result.add(best.poll());
        return result.reversed();
    }

    public static void main(String[] args) {
        System.out.println(largest(new int[] {5, 90, 12, 40, 7, 63}, 3));   // [90, 63, 40]
    }
}
```

## STEPS Level 2: Working knowledge
When it fits:
1. Again and again the smallest or largest, while new ones arrive.
2. The k largest of many: min-heap of size k, O(n log k).
3. Merge k sorted lists: the heads of all the lists in a heap.
4. Median of a stream: two heaps, the smaller half and the larger half.
5. Plan by time: the next task on top.

PriorityQueue in Java:
6. add and poll O(log n), peek O(1), contains and remove(object) O(n).
7. Only the head is ordered. Printing or going through shows no sorted order.
8. Order with a Comparator, for equal rank a second criterion such as the time of arrival.
9. Never change the rank of an element that is in it. Remove, change, add.

## DIAGRAM Remove the smallest
Take the top -> Last one to the top : fill the gap
Last one to the top -> Compare with children : is it larger
Compare with children -> Swap with the smaller : yes
Swap with the smaller -> Compare with children : one level lower
Compare with children -> Finished : no

## TEXT Level 3: Advanced
A heap lies in an array without references. The children of position i are at 2i + 1 and 2i + 2, the parent at (i - 1) / 2. The tree is always completely filled, so the height is log n, without any balancing.

Building a heap from n elements costs only O(n), not O(n log n). Half of all nodes are leaves and need nothing, a quarter sinks at most one level, and so on. The sum remains linear. The constructor of PriorityQueue with a collection uses this, adding singly does not.

Heapsort uses it: build the heap, then repeatedly swap the top to the back. O(n log n) guaranteed and without additional memory, but it jumps through memory and is therefore slower than quicksort in practice. It is also not stable.

Elements whose rank changes are a problem, as remove is O(n). In practice, one often adds the element again and ignores the outdated entry when it comes out. For Dijkstra this is the usual way.

PriorityBlockingQueue is for several threads. DelayQueue only gives out elements when their time has come.

The kth largest can also be found with quickselect in O(n) on average. The heap is better if the data arrives one by one or does not fit into memory.

## CODE Production example
The most played songs from a stream of any length: counting in a map, then a heap of size k. With equal numbers, the name decides, so that the result is always the same.
```java
record SongCount(String song, long plays) {}

class TopSongs {
    private static final Comparator<SongCount> WEAKEST_FIRST =
            Comparator.comparingLong(SongCount::plays)
                    .thenComparing(SongCount::song, Comparator.reverseOrder());

    static List<SongCount> top(Stream<String> played, int k) {
        if (k < 1) return List.of();
        Map<String, Long> counts = played.collect(
                Collectors.groupingBy(Function.identity(), Collectors.counting()));
        PriorityQueue<SongCount> best = new PriorityQueue<>(WEAKEST_FIRST);
        counts.forEach((song, plays) -> {
            SongCount candidate = new SongCount(song, plays);
            if (best.size() < k) {
                best.add(candidate);
            } else if (WEAKEST_FIRST.compare(candidate, best.element()) > 0) {
                best.poll();
                best.add(candidate);
            }
        });
        return best.stream().sorted(WEAKEST_FIRST.reversed()).toList();
    }
}
```

## TABLE This or that
| Task | Way | Effort |
| All sorted | Sort | O(n log n) |
| The k largest, k small | Heap of size k | O(n log k) |
| kth largest, once | Quickselect | O(n) on average |
| Smallest and largest, neighbours | TreeSet | O(log n) |
| Next task by time | PriorityQueue | O(log n) |

## TEXT Level 4: Architect
"order by plays desc limit 10" uses exactly this method in the database: it is shown in the plan as "top-N heapsort". So it needs only memory for ten rows, but still reads all of them. Only an index on the column avoids reading.

Over several servers, top k can be combined: each one delivers its k largest, and one merges them. This only works if each song lies completely on one server. If the numbers are distributed, a song that is eleventh everywhere could be the first overall.

A strict order by priority lets unimportant tasks starve if important ones keep arriving. Let the rank grow with the waiting time, or reserve a share.

## TEXT A design decision
A chart of the 50 most played songs of the last 24 hours should be shown. Option one: a query with "group by" for each view. Option two: a table per hour and a calculation every five minutes. Option three: a stream system with an approximate count.

The team chooses option two: 24 rows per song are added up, a heap of 50 picks the best, and the result lies ready. Nobody notices a delay of five minutes in a chart of 24 hours.

## LIST Common mistakes
- Sorting everything for the ten largest. Unnecessary. Heap of size k.
- Max-heap for the k largest. Needs all elements. Min-heap.
- Going through a PriorityQueue and expecting order. Only the head is right. poll.
- Changing an element within it. The order is broken. Remove and add.
- Comparator with subtraction. Overflow. comparingInt.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does a heap guarantee? | Smallest on top, the rest only partly |
| Working | The k largest of n? | Min-heap of size k |
| Advanced | Why is heapify O(n)? | Most nodes are at the bottom |
| Architect | Top 10 over many servers? | Merge, distribution of the keys |

## LIST Remember
- Only the top is certain.
- For the largest, a heap with the smallest on top.
- Lies in an array, always complete.
- Do not change ranks inside.
- Two heaps give the median.

# Questions

## THEORY MEDIUM
For the ten largest of a hundred million numbers you use a min-heap. Why not a max-heap, and what are time and memory?
ANSWER: The min-heap holds the ten largest so far, and on top is the weakest of them. A new number only has to be compared with this one: if it is larger, it replaces it. So the memory is constant, ten elements, and the time O(n log 10). With a max-heap, one would have to take in all numbers, since the top says nothing about which one may be discarded.
WHY: In practice, it is even faster than n log k suggests: after a short time, hardly any number exceeds the weakest, and then a single comparison is enough. The method also works with data that does not fit into memory.

## THEORY HARD
Adding n elements singly to a heap costs O(n log n), but `heapify` over a finished array only O(n). Why?
ANSWER: `heapify` begins with the lowest inner nodes and lets each one sink. The effort of a node is its height above the bottom. Half of the nodes are leaves with height 0, a quarter has height 1, an eighth height 2. The sum n/4 · 1 + n/8 · 2 + n/16 · 3 + ... is less than n. When adding singly, elements climb upwards instead, and there half of them have the longest way of log n.
WHY: In Java, `new PriorityQueue<>(collection)` uses the fast way, a loop with `add` or `addAll` does not. This constructor does not accept a `Comparator`, however, so the elements must be comparable themselves.

## MULTIPLE_CHOICE HARD
Which array is a valid min-heap?
OPTIONS:
( ) `[1, 5, 3, 4, 8, 9]`
(*) `[1, 3, 2, 7, 4, 5]`
( ) `[2, 1, 3, 4, 5, 6]`
( ) `[1, 4, 2, 5, 3, 6]`
ANSWER: For each position i, the values at 2i + 1 and 2i + 2 must not be smaller. In the second array: 1 has 3 and 2, 3 has 7 and 4, 2 has 5. All fits.
WHY: In the first, 5 has the child 4. In the third, the smallest is not on top. In the last, 4 (position 1) has the children 5 and 3. A heap need not be sorted, but each sorted array is a valid min-heap.

## CODE_OUTPUT MEDIUM
What does the program print?
```java
import java.util.*;

public class Main {
    record Task(String name, int rank) {}

    public static void main(String[] args) {
        var queue = new PriorityQueue<Task>(Comparator.comparingInt(Task::rank).reversed()
                .thenComparing(Task::name));
        queue.add(new Task("mail", 1));
        queue.add(new Task("backup", 5));
        queue.add(new Task("alarm", 9));
        queue.add(new Task("audit", 5));
        StringBuilder order = new StringBuilder(queue.peek().name());
        while (!queue.isEmpty()) order.append(' ').append(queue.poll().name());
        System.out.println(order);
    }
}
```
ANSWER: `alarm alarm audit backup mail`. `peek` only looks, so "alarm" appears twice. The order is by descending rank and with equal rank by name in ascending order.
WHY: `reversed()` only applies to what stands before it. If it stood at the end, the names would also be reversed. Without the second criterion, the order of "backup" and "audit" would not be defined, since a heap does not keep the order of arrival.

## CODING MEDIUM
Merge k sorted lists of numbers into one sorted list. n is the number of all elements.
ANSWER: The heap holds the current head of each list with its iterator. The smallest is taken out, and the next element of the same list takes its place. Time O(n log k), memory O(k) apart from the result.
WHY: Putting everything together and sorting would be O(n log n). Merging one list after the other into the result is O(n · k) in the worst case, as the result is walked through again and again. The method is used in external sorting, in which sorted files are merged.
EXAMPLE:
```java
class MergeAll {
    private record Head(int value, Iterator<Integer> rest) {}

    static List<Integer> merge(List<List<Integer>> lists) {
        PriorityQueue<Head> heads = new PriorityQueue<>(Comparator.comparingInt(Head::value));
        for (List<Integer> list : lists) push(heads, list.iterator());
        List<Integer> result = new ArrayList<>();
        while (!heads.isEmpty()) {
            Head smallest = heads.poll();
            result.add(smallest.value());
            push(heads, smallest.rest());
        }
        return result;
    }

    private static void push(PriorityQueue<Head> heads, Iterator<Integer> rest) {
        if (rest.hasNext()) heads.add(new Head(rest.next(), rest));
    }
}
```

## CODING HARD
Write a class that takes in numbers one by one and returns the median of all previous numbers at any time. `add` may be O(log n), `median` must be O(1).
ANSWER: Two heaps: a max-heap with the smaller half and a min-heap with the larger one. They differ by at most one element. The median is the top of the larger heap, or the mean of both tops.
WHY: Each new number goes through the lower heap into the upper one, so that the halves remain separate even if it belongs to the other one. The mean is calculated as a `double` from `long` values, as the sum of two `int` values can overflow. A sorted list would need O(n) for each insertion.
EXAMPLE:
```java
class RunningMedian {
    private final PriorityQueue<Integer> lower = new PriorityQueue<>(Comparator.reverseOrder());
    private final PriorityQueue<Integer> upper = new PriorityQueue<>();

    void add(int number) {
        lower.add(number);
        upper.add(lower.poll());                       // the largest of the lower half
        if (upper.size() > lower.size()) lower.add(upper.poll());
    }

    double median() {
        if (lower.isEmpty()) throw new NoSuchElementException("no numbers yet");
        return lower.size() > upper.size()
                ? lower.element()
                : ((long) lower.element() + upper.element()) / 2.0;
    }
}
```

# Subtopic: Trees › Tries

# Lesson

## TEXT Big picture
You type "bea", and the music service suggests "beatles", "beach boys" and "beastie boys". A HashMap cannot do this, as it only knows whole words. A trie, also called a prefix tree, stores words letter by letter. Words with the same beginning share the way. Searching therefore takes only as many steps as the word has letters, no matter whether ten or ten million words are stored. This suits suggestions, checking input and the routing tables of the internet. The price is memory, and for this there are remedies.

## TEXT Level 1: Basics
Think of a signpost at each letter. At the start, you choose the way "b", then at the next fork "e", then "a". Everything that is reachable from there begins with "bea".

A flag stands at places where a word ends. "bea" itself has no flag, as it is not a word in the list. "beat" may have one and still continue to "beatles".

## TABLE Key terms
| Term | Meaning | Example |
| Prefix | Beginning of a word | "bea" |
| Node | One place after some letters | Way b, e, a |
| End mark | A word ends here | Flag |
| Children | Next possible letters | Map or array |
| Compressed | Chains become one edge | Radix tree |
| Longest prefix | Longest stored beginning | IP routing |

## CODE First example
Insert words and ask whether a beginning exists. startsWith and contains differ only in the last step.
```java
public class Main {
    static class Trie {
        private final Map<Character, Trie> next = new TreeMap<>();
        private boolean end;

        void add(String word) {
            Trie node = this;
            for (char c : word.toCharArray()) node = node.next.computeIfAbsent(c, k -> new Trie());
            node.end = true;
        }

        private Trie find(String text) {
            Trie node = this;
            for (int i = 0; i < text.length() && node != null; i++) node = node.next.get(text.charAt(i));
            return node;
        }

        boolean contains(String word) { Trie n = find(word); return n != null && n.end; }
        boolean startsWith(String prefix) { return find(prefix) != null; }
    }

    public static void main(String[] args) {
        Trie trie = new Trie();
        for (String word : List.of("beat", "beatles", "blur")) trie.add(word);
        System.out.println(trie.contains("beat") + " " + trie.contains("bea"));      // true false
        System.out.println(trie.startsWith("bea") + " " + trie.startsWith("bx"));    // true false
    }
}
```

## STEPS Level 2: Working knowledge
Suggestions with a trie:
1. Bring the input into its normal form: small letters, no accents, no double spaces.
2. Go down letter by letter. If a way is missing, there are no suggestions.
3. From there, collect the words below, in depth.
4. Stop after the desired number.
5. For "the most popular first": store the best k with each node when building. Then a question is only the way down.

Choosing the children:
6. Only a to z: an array with 26 places, fast but often empty.
7. Any characters: HashMap, or TreeMap for alphabetical order.

Also consider: a sorted list with binary search finds all words with a beginning too, and needs much less memory.

## DIAGRAM Words with the same beginning
Start -> b : letter
b -> be : e
b -> bl : l
be -> bea : a
bea -> beat : word ends
beat -> beatles : word ends
bl -> blur : word ends

## TEXT Level 3: Advanced
Memory is the weak point. An array of 26 references needs about 120 bytes per node, a HashMap more still. A million words with ten letters can have several million nodes: hundreds of megabytes for ten megabytes of text. Remedies: put chains without a branch together into one edge (radix tree), use compact arrays, or a finite automaton that also shares endings, as Lucene does.

Deleting: remove the end mark, and then on the way back all nodes that have neither children nor a mark.

Wildcards: at a dot, go into all the children. This grows quickly with several dots. For typing errors, one goes through the trie with a row of the table for the edit distance and breaks off as soon as the distance is too large.

Searching for many words in one text at the same time: Aho-Corasick extends the trie by links that say where to go on after a mismatch. A filter for thousands of blocked words then needs only one pass.

Routers look for the longest stored beginning of an address. In a trie, this is the last mark on the way down.

For numbers, a binary trie of their bits finds the partner with the largest XOR.

## CODE Production example
Suggestions with the best results stored at each node. Building takes longer, but a question costs only as many steps as letters have been typed. The object is not changed after building and can be used by all threads.
```java
record Entry(String text, long plays) {}

class Suggestions {
    private static final int PER_NODE = 5;
    private static final int MAX_LENGTH = 40;

    private static final class Node {
        final Map<Character, Node> next = new HashMap<>(2);
        final List<Entry> best = new ArrayList<>(PER_NODE);
    }

    private final Node root = new Node();

    Suggestions(Collection<Entry> entries) {
        // the most popular first, so the first five at each node are the best ones
        entries.stream()
                .sorted(Comparator.comparingLong(Entry::plays).reversed()
                        .thenComparing(Entry::text))
                .forEach(this::add);
    }

    private void add(Entry entry) {
        Node node = root;
        String key = normal(entry.text());
        for (int i = 0; i < Math.min(key.length(), MAX_LENGTH); i++) {
            node = node.next.computeIfAbsent(key.charAt(i), c -> new Node());
            if (node.best.size() < PER_NODE) node.best.add(entry);
        }
    }

    List<Entry> find(String typed) {
        Node node = root;
        for (char c : normal(typed).toCharArray()) {
            node = node.next.get(c);
            if (node == null) return List.of();
        }
        return List.copyOf(node.best);
    }

    private static String normal(String text) {
        return text.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
```

## TABLE This or that
| Need | Structure | Reason |
| Whole word | HashSet | Simplest and fastest |
| Words with a beginning, fixed | Sorted array | Compact, binary search |
| Beginning, often changed | Trie | Insertion without moving |
| Beginning in the database | Index with text_pattern_ops | No system of its own |
| Typing errors, many languages | Search engine | Has solved it already |

## TEXT Level 4: Architect
Up to a few hundred thousand entries, a query with "like 'bea%'" and a suitable index is enough. It answers in one or two milliseconds and is always up to date. A trie in memory is worthwhile with many requests per second, a search engine as soon as errors, languages and relevance matter.

The network usually takes longer than the search. So let the browser wait about 150 milliseconds after the last key, discard outdated answers and store results of short beginnings.

Suggestions are shown publicly. Filter what others have typed: names, insults, private data.

## TEXT A design decision
Suggestions for 300,000 artists, 50 requests per second. Option one: trie in each instance. Option two: PostgreSQL with an index on the lower-case name. Option three: Elasticsearch.

The team measures option two at 2 milliseconds and stays with it. New artists appear at once, and there is nothing additional to operate. When tolerance for typing errors is wanted, it adds the extension pg_trgm before thinking about option three.

## LIST Common mistakes
- Forgetting the end mark. "bea" is regarded as a word. Set a flag.
- Collecting all words below. Thousands for one letter. Stop, or store the best ones.
- Array of 26 with real names. Fails with "ö". Map.
- Trie although only whole words are searched for. Unnecessary memory. HashSet.
- Not normalising input. "Bea" finds nothing. The same normal form for both.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a trie good for? | Beginnings of words, suggestions |
| Working | What does a search cost? | Length of the word, not their number |
| Advanced | How do you save memory? | Radix tree, automaton |
| Architect | Do you need a trie at all? | Index, amount, search engine |

## LIST Remember
- One step per letter.
- Common beginnings share the way.
- End mark for whole words.
- Store the best ones at the node.
- A sorted list is often enough.

# Questions

## THEORY MEDIUM
Compare a trie with a `HashSet` and with a sorted array of words, for the questions "is this word contained?" and "which words begin with this?".
ANSWER: Whole word: `HashSet` O(L) for the hash value of a word of length L, trie O(L) with more jumps, sorted array O(L log n). Beginning: the `HashSet` has to look at all words, O(n). The trie goes down L steps and collects from there. The array finds the first position by binary search in O(L log n), and all hits lie next to each other. In memory, the array is the most compact, the trie the largest.
WHY: So for data that does not change, the sorted array is often the best answer, even though the question mentions tries. The trie is ahead with frequent insertion and if something is to be stored for each beginning.

## THEORY HARD
A trie for a million titles needs 900 megabytes. Which three measures reduce the memory, and what does each cost?
ANSWER: First, compress: chains without a branch become one edge with a text (radix tree). This often removes most nodes; inserting becomes more complicated, as edges have to be split. Second, a more compact representation of the children: small sorted arrays instead of a `HashMap`; the search per step is a little slower. Third, also share endings with a minimal automaton as in Lucene: the most compact, but it can hardly be changed after building.
WHY: Before that, ask whether the whole depth is needed: for suggestions, 15 to 20 letters suffice. And a sorted array with binary search needs only the text plus one reference per word.

## MULTIPLE_CHOICE MEDIUM
A trie contains n words, the longest has L letters. What does it cost to check whether a word of length k is contained?
OPTIONS:
( ) O(log n)
( ) O(n · k)
(*) O(k)
( ) O(L)
ANSWER: At each letter, there is one step to a child, so at most k steps. Neither the number of words nor the longest one matters.
WHY: This assumes that finding the child is O(1), that is, with an array or a `HashMap`. With a sorted structure for the children, the logarithm of the size of the alphabet is added.

## CODING MEDIUM
For a list of blocked telephone prefixes (for example "0900", "0137") and a number, return the longest prefix that matches. Use a trie for the digits.
ANSWER: Go down the digits, and with each end mark note the position. When there is no way on, the last noted position gives the longest prefix.
WHY: Routers find the way for an address with the same principle. With only a handful of prefixes, `startsWith` in a loop would be simpler. The trie is independent of their number. Characters other than digits are refused, as they would lead to a wrong index.
EXAMPLE:
```java
class PrefixTable {
    private static class Node {
        final Node[] next = new Node[10];
        boolean end;
    }

    private final Node root = new Node();

    void add(String prefix) {
        Node node = root;
        for (int i = 0; i < prefix.length(); i++) {
            int digit = digit(prefix, i);
            if (node.next[digit] == null) node.next[digit] = new Node();
            node = node.next[digit];
        }
        node.end = true;
    }

    Optional<String> longestMatch(String number) {
        Node node = root;
        int length = -1;
        for (int i = 0; ; i++) {
            if (node.end) length = i;
            if (i == number.length()) break;
            node = node.next[digit(number, i)];
            if (node == null) break;
        }
        return length < 0 ? Optional.empty() : Optional.of(number.substring(0, length));
    }

    private static int digit(String text, int i) {
        int digit = text.charAt(i) - '0';
        if (digit < 0 || digit > 9) throw new IllegalArgumentException("not a digit: " + text);
        return digit;
    }
}
```

## CODING HARD
Write a trie for words with a search in which a dot stands for any letter: `search("b.at")` finds "beat" and "boat".
ANSWER: For a letter, there is one step, for a dot all children are tried recursively. At the end of the pattern, there must be an end mark.
WHY: Without dots, it is O(L). With d dots, up to 26 to the power of d ways are possible in the worst case, limited by the number of nodes. A dot at the start is thus expensive. If the pattern comes from outside, its length and the number of dots should be limited.
EXAMPLE:
```java
class DotTrie {
    private final Map<Character, DotTrie> next = new HashMap<>();
    private boolean end;

    void add(String word) {
        DotTrie node = this;
        for (char c : word.toCharArray()) {
            node = node.next.computeIfAbsent(c, k -> new DotTrie());
        }
        node.end = true;
    }

    boolean search(String pattern) { return search(pattern, 0); }

    private boolean search(String pattern, int from) {
        if (from == pattern.length()) return end;
        char c = pattern.charAt(from);
        if (c != '.') {
            DotTrie child = next.get(c);
            return child != null && child.search(pattern, from + 1);
        }
        for (DotTrie child : next.values()) {
            if (child.search(pattern, from + 1)) return true;
        }
        return false;
    }
}
```
