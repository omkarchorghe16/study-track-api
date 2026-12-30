# Topic: Data Structures and Algorithms

# Subtopic: Graphs

# Lesson

## TEXT Big picture
Listeners follow each other, songs are similar to other songs, services call services, and roads connect towns. Whenever things are linked in any way at all, it is a graph: points and connections. Lists and trees are special cases of it. The good news is that very different tasks lead to the same few methods. Is there a way? Which one is the shortest? In which order must something happen? Which things belong together? The real skill is to recognise the graph behind a task that does not mention one. After that, the solution is often known.

## TEXT Level 1: Basics
Think of a map of an underground railway. Stations are the points, and lines between them are the connections. The map does not show where a station really lies, only what is connected with what.

Some connections go in one direction only, like a one-way street. Some have a number, for example the travel time. And in contrast to a tree, you can go round in a circle. So you must remember where you have already been.

## TABLE Key terms
| Term | Meaning | Example |
| Node | A thing | Listener, station |
| Edge | A connection | Follows, line |
| Directed | Only one direction | A follows B |
| Weighted | Edge with a number | Minutes, price |
| Cycle | Way back to the start | A, B, C, A |
| Component | Everything that is connected | A circle of friends |
| Degree | Number of edges of a node | Number of friends |

## CODE First example
A graph as a map from node to neighbours. This adjacency list is the usual form.
```java
public class Main {
    static Map<String, List<String>> undirected(String[][] edges) {
        Map<String, List<String>> graph = new TreeMap<>();
        for (String[] edge : edges) {
            graph.computeIfAbsent(edge[0], k -> new ArrayList<>()).add(edge[1]);
            graph.computeIfAbsent(edge[1], k -> new ArrayList<>()).add(edge[0]);
        }
        return graph;
    }

    public static void main(String[] args) {
        var graph = undirected(new String[][] {{"Ada", "Ben"}, {"Ben", "Cem"}, {"Dora", "Emil"}});
        System.out.println(graph);
        // {Ada=[Ben], Ben=[Ada, Cem], Cem=[Ben], Dora=[Emil], Emil=[Dora]}
    }
}
```

## STEPS Level 2: Working knowledge
How to recognise and set up a graph:
1. What are the nodes? Not always things, often states: position and number of keys.
2. When does an edge exist? Directed or not, weighted or not?
3. How many of each? V nodes and E edges.
4. Choose the form: adjacency list for few edges, matrix for small and dense graphs.
5. A grid need not be converted. The neighbours of a cell can be calculated.

Which question leads to which method:
6. Reachable, components: depth or breadth.
7. Fewest steps: breadth.
8. Smallest sum of weights: Dijkstra.
9. Order with dependencies: topological sort.
10. Connect everything as cheaply as possible: minimum spanning tree.
11. Constantly adding edges and asking about connection: disjoint sets.

## DIAGRAM Which method for a graph
Question about a graph -> Shortest route : distance
Question about a graph -> Order : dependencies
Question about a graph -> Belongs together : groups
Shortest route -> Breadth first : equal weights
Shortest route -> Dijkstra : different weights
Order -> Topological sort : directed
Belongs together -> Depth first : fixed graph
Belongs together -> Disjoint sets : growing graph

## TEXT Level 3: Advanced
Walking through a graph costs O(V + E): each node and each edge once. With an adjacency matrix it is O(V²), regardless of the number of edges, and with 100,000 nodes the matrix would need ten billion places.

In the undirected case, each edge is in two lists. If one direction is forgotten, results are wrong without a message.

Nodes without edges are easily overlooked, since they do not occur in the list of edges. So add all the nodes first.

For large graphs, compact arrays are used instead of maps: one array with all neighbours one after the other, and one with the start position of each node. This needs a tenth of the memory of a map with lists.

Real networks are uneven. Most listeners have a few connections, some stars have millions. A step that looks at all neighbours takes a very long time there. Such nodes need a limit or special treatment.

Many tasks are hard at their core: the shortest round trip through all towns, or colouring with the fewest colours. No fast exact method is known. For these, one uses approximations.

## CODE Production example
A graph class for the relations between artists. It knows all nodes, even those without connections, and gives out only views that cannot be changed.
```java
class ArtistGraph {
    private final Map<Long, Set<Long>> similar = new HashMap<>();

    void addArtist(long id) {
        similar.computeIfAbsent(id, k -> new LinkedHashSet<>());
    }

    void connect(long a, long b) {
        if (a == b) throw new IllegalArgumentException("an artist is not similar to itself");
        addArtist(a);
        addArtist(b);
        similar.get(a).add(b);
        similar.get(b).add(a);              // both directions
    }

    Set<Long> neighbours(long id) {
        return Collections.unmodifiableSet(similar.getOrDefault(id, Set.of()));
    }

    /** Groups of artists that are connected directly or indirectly. */
    List<Set<Long>> groups() {
        List<Set<Long>> groups = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Long start : similar.keySet()) {
            if (!seen.add(start)) continue;
            Set<Long> group = new TreeSet<>();
            Deque<Long> open = new ArrayDeque<>(List.of(start));
            while (!open.isEmpty()) {
                Long artist = open.pop();
                group.add(artist);
                for (Long next : similar.get(artist)) if (seen.add(next)) open.push(next);
            }
            groups.add(group);
        }
        return groups;
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| Is B reachable from A? | BFS and DFS |
| How many separate groups are there? | BFS and DFS |
| Which route is the fastest? | Shortest path |
| In which order do I build modules? | Topological sort |
| Is there a circular dependency? | Topological sort |
| Cheapest network for all? | Minimum spanning tree |

## TEXT Level 4: Architect
Do you need a graph database? A table of edges with two columns and two indexes handles direct neighbours and two or three steps in PostgreSQL very well. Recursive queries go deeper. A graph database is worthwhile if queries regularly follow many steps of varying kinds and this is the core of the product.

Your own system is a graph too. Services and their calls show cycles, single points of failure and chains that are too long. Draw it from the tracing data and not from memory.

## TEXT A design decision
"Friends of friends who like the same song" should be suggested. Option one: graph database. Option two: a query with two joins on the table of follows. Option three: calculate at night and store.

With an average of 100 connections, two steps give about 10,000 candidates, which PostgreSQL manages in milliseconds. The team chooses option two, with an upper limit of 500 connections per person so that stars do not slow everything down.

## LIST Common mistakes
- Not remembering visited nodes. Endless loop. Set or array.
- Only one direction for undirected edges. Wrong result. Enter both.
- Forgetting nodes without edges. They are missing. Add all nodes first.
- Matrix with many nodes. Memory runs out. Adjacency list.
- Assuming that everything is connected. Parts missing. Loop over all the nodes.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Graph or tree? | Cycles, several ways, no root |
| Working | List or matrix? | V + E against V² |
| Advanced | What are the nodes here? | States, not only things |
| Architect | Do you need a graph database? | Depth of the queries, amount |

## LIST Remember
- Nodes and edges first, then the method.
- Always remember what was visited.
- Adjacency list as the default.
- Effort is V + E.
- States can be nodes.

# Subtopic: Graphs › BFS and DFS

# Lesson

## TEXT Big picture
There are two ways of exploring something unknown: follow one way to the end and then turn back, or first look at everything nearby and widen the circle step by step. In graphs these are depth-first search and breadth-first search. The code is nearly the same, one uses a stack, the other a queue. But the results have different properties: breadth finds the shortest way, depth recognises cycles and orders. More than half of all graph tasks are one of the two with a small addition. So it pays to be able to write both without thinking.

## TEXT Level 1: Basics
Think of looking for a friend in a large building. In depth: you take the first corridor, then the first door, always further, and only turn back at a dead end. In breadth: you first look into all rooms next to the entrance, then into all those that are two doors away.

If you find the friend with the second method, you know that there is no shorter way. With the first method you only know that there is one.

## TABLE Key terms
| Term | Meaning | Note |
| BFS | Breadth first, with a queue | Fewest steps |
| DFS | Depth first, stack or recursion | Cycles, order |
| Visited | Was already found | Set or boolean array |
| Level | Distance from the start | Only for BFS |
| Predecessor | From where we came | Rebuild the way |
| Back edge | To a node on the current way | Shows a cycle |

## CODE First example
The shortest chain of acquaintances between two people. The map of predecessors serves as "visited" at the same time.
```java
public class Main {
    static List<String> chain(Map<String, List<String>> friends, String from, String to) {
        Map<String, String> cameFrom = new HashMap<>();
        cameFrom.put(from, null);
        Queue<String> queue = new ArrayDeque<>(List.of(from));
        while (!queue.isEmpty()) {
            String person = queue.remove();
            if (person.equals(to)) {
                LinkedList<String> way = new LinkedList<>();
                for (String p = to; p != null; p = cameFrom.get(p)) way.addFirst(p);
                return way;
            }
            for (String friend : friends.getOrDefault(person, List.of())) {
                if (!cameFrom.containsKey(friend)) {
                    cameFrom.put(friend, person);
                    queue.add(friend);
                }
            }
        }
        return List.of();
    }

    public static void main(String[] args) {
        var friends = Map.of("Ada", List.of("Ben", "Cem"), "Ben", List.of("Dora"),
                "Cem", List.of("Emil"), "Dora", List.of("Emil"));
        System.out.println(chain(friends, "Ada", "Emil"));      // [Ada, Cem, Emil]
    }
}
```

## STEPS Level 2: Working knowledge
Rules for both:
1. Mark a node as visited when it is put into the queue, not when it is taken out. Otherwise it gets in several times.
2. For all components: a loop over all nodes that starts a search at each one not yet visited.
3. In a grid: check the edges first, then visited, then whether the cell may be entered.

Choosing:
4. Fewest steps, nearest target: BFS.
5. Several starting points at the same time: put all of them into the queue at the beginning.
6. Cycle, topological order, all ways: DFS.
7. Only "reachable or not": either.

Cycle in a directed graph with DFS:
8. Three states: new, in progress, finished. If you meet a node in progress, there is a cycle.
9. In an undirected graph: a visited neighbour that is not the one you came from.

## DIAGRAM Breadth first in levels
Ada -> Ben : level 1
Ada -> Cem : level 1
Ben -> Dora : level 2
Cem -> Emil : level 2
Dora -> Emil : already visited

## TEXT Level 3: Advanced
Both need O(V + E) time. Memory differs: breadth holds a whole level, which can be nearly the entire graph in a network with short ways. Depth holds the current way, which can be long in a chain.

Recursive depth-first search ends with a StackOverflowError at a depth of several thousand to tens of thousands. A grid of 1,000 by 1,000 cells can lead to a way of a million. Use a stack of your own there. Note: a simple stack version visits nodes in a different order than recursion and does not know when a node is finished.

If start and target are known, search from both sides at the same time. With 100 neighbours per node and 6 steps, that is 100 to the power of 6 against twice 100 to the power of 3.

Weights of only 0 and 1: a double-ended queue. An edge with 0 is put at the front, with 1 at the back. That is as fast as BFS and saves the priority queue.

States as nodes: "shortest way through a maze with keys" is a BFS over (cell, keys found). Visited then refers to the whole state.

Depth-first search with entry times finds bridges and articulation points: connections whose failure splits the network.

## CODE Production example
A crawler that collects the pages of its own site: breadth first with a limited depth and number. The limits are not an addition but the condition for it ever to end.
```java
interface LinkSource {
    List<URI> linksOf(URI page) throws IOException;
}

class SiteCrawler {
    private final LinkSource source;
    private final int maxDepth;
    private final int maxPages;

    SiteCrawler(LinkSource source, int maxDepth, int maxPages) {
        this.source = source;
        this.maxDepth = maxDepth;
        this.maxPages = maxPages;
    }

    /** Page and its distance from the start, in the order in which they were found. */
    Map<URI, Integer> crawl(URI start) {
        Map<URI, Integer> depthOf = new LinkedHashMap<>();
        depthOf.put(start, 0);
        Queue<URI> queue = new ArrayDeque<>(List.of(start));
        while (!queue.isEmpty()) {
            URI page = queue.remove();
            int depth = depthOf.get(page);
            if (depth == maxDepth) continue;
            for (URI link : links(page)) {
                if (depthOf.size() >= maxPages) return depthOf;
                boolean sameSite = Objects.equals(link.getHost(), start.getHost());
                if (sameSite && depthOf.putIfAbsent(link, depth + 1) == null) queue.add(link);
            }
        }
        return depthOf;
    }

    private List<URI> links(URI page) {
        try {
            return source.linksOf(page);
        } catch (IOException e) {
            return List.of();              // one broken page does not stop the search
        }
    }
}
```

## TABLE This or that
| Task | Way | Reason |
| Fewest steps | BFS | Level by level |
| Different weights | Dijkstra | BFS counts only edges |
| Detect a cycle | DFS with three states | Knows the current way |
| Count islands | Either | Only reachability |
| Very deep graph | Own stack or BFS | No StackOverflowError |

## TEXT Level 4: Architect
If each step is a query to a database or service, the number of levels matters, not the number of nodes. Load all neighbours of a whole level with one query ("where from_id in (...)"). Six levels are then six queries instead of thousands.

Every search in data that comes from others needs limits: depth, number, time. Links, references and folders can contain cycles or be endless on purpose.

With several threads or computers, "visited" must be shared and changed in one step, otherwise work is done twice. This shared set is usually the bottleneck of a distributed crawler.

## TEXT A design decision
"Over how many corners do you know this artist?" is to be shown, with a million people. Option one: BFS from one side. Option two: from both sides, limited to four steps. Option three: calculate all distances beforehand.

Option three would be a trillion pairs. With option one, the fourth level covers nearly everybody. The team chooses option two: two levels from each side, about 20,000 nodes instead of a million. Beyond four steps, the page only shows "distant".

## LIST Common mistakes
- Marking when taking out. The same node many times. When putting in.
- Shortest way with DFS. Some way, not the shortest. BFS.
- Recursion with a large grid. StackOverflowError. Own stack.
- Only one starting point. Other components missing. Loop over all.
- Two states for a cycle in a directed graph. False alarm. Three states.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Difference between the two? | Queue, stack, shortest way |
| Working | Count the islands in a grid | Loop, search, mark |
| Advanced | Cycle in a directed graph? | New, in progress, finished |
| Architect | Search over a service? | Level by level, limits |

## LIST Remember
- Queue for breadth, stack for depth.
- BFS finds the fewest steps.
- Mark when putting in.
- Three states for directed cycles.
- Limit depth and number.

# Questions

## THEORY MEDIUM
In BFS, why should a node be marked as visited when it is added to the queue and not only when it is removed? What happens otherwise?
ANSWER: Between adding and removing, other nodes can find the same neighbour. If it is not marked, it is added again each time. The result often remains correct, but the queue can grow to the number of edges instead of the number of nodes, and the work is done several times unless there is a second check when removing.
WHY: In a grid with open cells, each cell is found from up to four sides, and without any check the number grows exponentially with the distance. If predecessors are stored, a later entry can also overwrite the first, and the way found is then no longer certain to be the shortest.

## THEORY HARD
Why are two states (visited, not visited) not enough to detect a cycle in a directed graph with DFS? Give an example.
ANSWER: A visited node may have been finished long ago, without a way back to the current one. Example: A to B, A to C, B to D, C to D. From C, one finds D, which has already been visited, but there is no cycle. So one distinguishes "in progress" (on the current way) and "finished". Only an edge to a node in progress closes a cycle.
WHY: In an undirected graph, two states are enough if you leave out the edge you came along: every other visited neighbour means a cycle there. With several edges between the same nodes, compare the number of the edge and not of the node.

## MULTIPLE_CHOICE HARD
In a warehouse plan (grid), the distance to the nearest exit is to be determined for each free cell. There are 50 exits and a million cells. What is the best method?
OPTIONS:
( ) A BFS from each cell until an exit is reached
( ) A DFS from each exit, keeping the smaller value
(*) One BFS that begins with all exits in the queue
( ) Dijkstra from each exit
ANSWER: If all the exits are at distance 0 in the queue, the search spreads from all at the same time. Each cell is reached first by its nearest exit: O(cells) in total.
WHY: One can imagine an additional node that is connected with all exits. A BFS from each cell would be quadratic in the worst case, and 50 single searches take 50 times as long. DFS does not find the shortest distances.

## CODING MEDIUM
Given a grid of `'1'` (land) and `'0'` (water). Count the islands. Cells belong together if they touch horizontally or vertically. The grid may have 2,000 by 2,000 cells and must not be changed.
ANSWER: Loop over all cells. At each land cell not yet visited, a search begins that marks the whole island, and the counter increases. Time and memory O(rows · columns).
WHY: The recursive version is shorter but could reach a depth of four million and end with a `StackOverflowError`. Here a stack of its own is used, with row and column in one number. A `BitSet` needs only half a megabyte for marking.
EXAMPLE:
```java
class Islands {
    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    static int count(char[][] grid) {
        if (grid.length == 0) return 0;
        int rows = grid.length;
        int columns = grid[0].length;
        BitSet seen = new BitSet(rows * columns);
        Deque<Integer> open = new ArrayDeque<>();
        int islands = 0;
        for (int cell = 0; cell < rows * columns; cell++) {
            if (grid[cell / columns][cell % columns] != '1' || seen.get(cell)) continue;
            islands++;
            seen.set(cell);
            open.push(cell);
            while (!open.isEmpty()) {
                int current = open.pop();
                for (int[] step : STEPS) {
                    int row = current / columns + step[0];
                    int column = current % columns + step[1];
                    if (row < 0 || row >= rows || column < 0 || column >= columns) continue;
                    int next = row * columns + column;
                    if (grid[row][column] == '1' && !seen.get(next)) {
                        seen.set(next);
                        open.push(next);
                    }
                }
            }
        }
        return islands;
    }
}
```

## SCENARIO MEDIUM
A function loads all indirect members of a group: groups can contain groups. It is recursive and makes one query per group. For one customer it takes a minute, for another it ends with a `StackOverflowError`. What are the causes, and how do you build it properly?
ANSWER: For the first customer there are many groups, so many single queries. For the second there is very probably a cycle: group A contains B, and B contains A.
- Search level by level: load the members of all groups of a level with one query, `where group_id in (...)`.
- Remember the groups already visited. This ends the cycle, and groups that can be reached in several ways are only loaded once.
- Alternatively, one recursive query in the database; `union` instead of `union all` prevents endless runs with cycles.
- Set an upper limit for depth and number, and report if it is exceeded.
- Prevent new cycles: when adding a group, check whether the parent is reachable from it.
- Look for existing cycles once and clarify them with the customer.
WHY: "Our data has no cycles" only holds if the system enforces it. Until then, the code that reads must be able to cope with them.

# Subtopic: Graphs › Shortest path

# Lesson

## TEXT Big picture
The fastest way to work, the cheapest flight with changes, the network route with the smallest delay: they are all the same task. A graph with weights is given, and the smallest sum is wanted. Breadth-first search is not enough here, as three short stretches can be better than one long one. Dijkstra's algorithm solves this for non-negative weights and is one of the most useful methods of all. For negative weights, for all pairs and for very large maps there are relatives. This lesson shows how they work and how to choose the right one without trying them out.

## TEXT Level 1: Basics
Think of water that you pour out at a point of a network of pipes. It spreads evenly in all directions. It reaches each junction first by the shortest way. What arrives later need not be considered any more.

Dijkstra imitates this: always continue with the place that is nearest to the start and not yet finished. When it is its turn, its distance is final.

## TABLE Key terms
| Term | Meaning | Example |
| Weight | Cost of an edge | Minutes |
| Distance | Best known sum | From the start |
| Relax | Improve a distance | Over a new way |
| Dijkstra | Nearest one first | No negative weights |
| Bellman-Ford | All edges, many rounds | Negative allowed |
| Floyd-Warshall | All pairs | Small graphs |
| A* | Dijkstra with an estimate | Route on a map |

## CODE First example
Dijkstra with a priority queue. Outdated entries are skipped when they come out.
```java
public class Main {
    record Edge(int to, int minutes) {}
    record Stop(int node, long distance) {}

    static long[] distances(List<List<Edge>> graph, int start) {
        long[] best = new long[graph.size()];
        Arrays.fill(best, Long.MAX_VALUE);
        best[start] = 0;
        var queue = new PriorityQueue<Stop>(Comparator.comparingLong(Stop::distance));
        queue.add(new Stop(start, 0));
        while (!queue.isEmpty()) {
            Stop stop = queue.poll();
            if (stop.distance() > best[stop.node()]) continue;        // outdated
            for (Edge edge : graph.get(stop.node())) {
                long candidate = stop.distance() + edge.minutes();
                if (candidate < best[edge.to()]) {
                    best[edge.to()] = candidate;
                    queue.add(new Stop(edge.to(), candidate));
                }
            }
        }
        return best;
    }

    public static void main(String[] args) {
        var graph = List.of(List.of(new Edge(1, 10), new Edge(2, 3)),
                List.<Edge>of(), List.of(new Edge(1, 4)));
        System.out.println(Arrays.toString(distances(graph, 0)));       // [0, 7, 3]
    }
}
```

## STEPS Level 2: Working knowledge
Choosing:
1. All weights equal: BFS.
2. Weights not negative: Dijkstra, O((V + E) log V).
3. Negative weights: Bellman-Ford, O(V · E). It also recognises negative cycles.
4. No cycles (directed): topological order, O(V + E), negative ones allowed.
5. All pairs, up to about 500 nodes: Floyd-Warshall, O(V³).
6. One target on a map: A* with the straight-line distance as the estimate.

When programming:
7. Rebuild the way: for each node, store from which one the best value came.
8. If there is only one target, stop when it is taken out of the queue, not when it is found.
9. Unreachable nodes keep the start value. Never add to Long.MAX_VALUE.
10. Limits such as "at most k changes" make (node, number of changes) the state.

## DIAGRAM Dijkstra takes the detour
Start -> Node 1 : 10 directly
Start -> Node 2 : 3
Node 2 -> Node 1 : 4 more, total 7

## TEXT Level 3: Advanced
Why no negative weights? Dijkstra declares the nearest node to be final. This is only right if no detour can become cheaper later on. A negative edge breaks exactly this.

Adding a constant to all weights so that none is negative does not help: ways with more edges are thereby burdened more. Johnson's method adjusts the weights so that the order of the ways remains.

Multiplying instead of adding: for probabilities or exchange rates, take the negative logarithm. The largest product becomes the smallest sum. A profitable round of exchanges is then a negative cycle, and Bellman-Ford finds it.

A* takes distance plus estimate as the rank. The result is certain to be right if the estimate is never too large. With 0 as the estimate it is Dijkstra.

The "most comfortable" way, on which the worst part is as small as possible: replace the sum by the maximum. Dijkstra still works, as the value never gets better along the way.

PriorityQueue has no "decrease rank". So one adds the node again and skips the old entry. The queue can therefore contain up to E entries.

Navigation systems calculate shortcuts beforehand for whole continents (contraction hierarchies) and answer in under a millisecond.

## CODE Production example
The cheapest connection with an upper limit for changes. The state consists of place and number of flights. This is a frequent extension in practice and in interviews.
```java
record Flight(String from, String to, int price) {}
record Trip(List<String> places, int price) {}

class FlightSearch {
    private record State(String place, int flights, int price, State before) {}

    private final Map<String, List<Flight>> departures;

    FlightSearch(List<Flight> flights) {
        if (flights.stream().anyMatch(f -> f.price() < 0)) {
            throw new IllegalArgumentException("prices must not be negative");
        }
        this.departures = flights.stream().collect(Collectors.groupingBy(Flight::from));
    }

    Optional<Trip> cheapest(String from, String to, int maxFlights) {
        var queue = new PriorityQueue<State>(Comparator.comparingInt(State::price)
                .thenComparingInt(State::flights));
        queue.add(new State(from, 0, 0, null));
        Map<String, Integer> fewestFlights = new HashMap<>();
        while (!queue.isEmpty()) {
            State state = queue.poll();
            if (state.place().equals(to)) return Optional.of(trip(state));
            // was here before for less money: only useful with fewer flights
            Integer fewest = fewestFlights.get(state.place());
            if (fewest != null && fewest <= state.flights()) continue;
            fewestFlights.put(state.place(), state.flights());
            if (state.flights() == maxFlights) continue;
            for (Flight flight : departures.getOrDefault(state.place(), List.of())) {
                queue.add(new State(flight.to(), state.flights() + 1,
                        state.price() + flight.price(), state));
            }
        }
        return Optional.empty();
    }

    private static Trip trip(State end) {
        LinkedList<String> places = new LinkedList<>();
        for (State s = end; s != null; s = s.before()) places.addFirst(s.place());
        return new Trip(List.copyOf(places), end.price());
    }
}
```

## TABLE This or that
| Situation | Algorithm | Effort |
| No weights | BFS | O(V + E) |
| Weights from 0 | Dijkstra | O((V + E) log V) |
| Negative weights | Bellman-Ford | O(V · E) |
| Directed, no cycle | Topological order | O(V + E) |
| All pairs, small | Floyd-Warshall | O(V³) |
| Map, one target | A* | Fewer nodes than Dijkstra |

## TEXT Level 4: Architect
For real maps, use a finished solution: OSRM, GraphHopper, or pgRouting in PostgreSQL. The algorithm is the smaller part. Turning restrictions, traffic and the quality of the data make the work.

What is "shortest"? Time, price, emissions or comfort give different answers. Agree on the weight with the business, and keep it separate from the algorithm, so that it can be changed.

Weights change: a traffic jam arises. Results that were calculated beforehand become outdated. Decide how old an answer may be, and calculate only the part that is affected.

## TEXT A design decision
Vans deliver merchandise to 300 shops. Distances between all pairs are needed for planning the tours. Option one: call a map service for each pair, 90,000 calls. Option two: Dijkstra from each shop over an extract of the map, at night. Option three: straight-line distance.

Option one is expensive and slow. Option three is wrong at rivers. The team chooses option two and stores the matrix; it only changes with a new shop.

## LIST Common mistakes
- BFS with different weights. Wrong way. Dijkstra.
- Dijkstra with negative edges. Wrong result without an error. Bellman-Ford.
- Stopping when the target is found. Perhaps not the best. When taking it out.
- Adding to MAX_VALUE. Overflow, negative distance. Check first.
- Changing the distance in an entry of the queue. Order broken. New entry.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does Dijkstra do? | Nearest one first, final |
| Working | How do you get the way itself? | Store the predecessor |
| Advanced | Why no negative weights? | Final value could still improve |
| Architect | Route planning for a real product? | Finished engine, choice of weight |

## LIST Remember
- Equal weights: BFS.
- Not negative: Dijkstra.
- Negative: Bellman-Ford.
- Skip outdated entries.
- Limits become part of the state.

# Questions

## THEORY MEDIUM
How do you choose between BFS, Dijkstra, Bellman-Ford and Floyd-Warshall? Name the condition and the effort of each.
ANSWER: BFS if all edges count the same: O(V + E). Dijkstra for different weights that are not negative: O((V + E) log V) with a priority queue. Bellman-Ford if there are negative weights or a negative cycle must be recognised: O(V · E). Floyd-Warshall if the distances between all pairs are needed and the graph is small: O(V³), negative weights allowed, but no negative cycles.
WHY: For all pairs in a large graph with few edges, Dijkstra from each node is faster than Floyd-Warshall. If the graph is directed and has no cycles, one pass in topological order is enough, even with negative weights.

## THEORY HARD
A graph contains negative weights. A colleague adds the same number to all edges so that none is negative any more, and uses Dijkstra. Why is the result wrong? Give an example.
ANSWER: The addition counts once per edge. Ways with many edges are therefore burdened more than those with few. Example: A to B costs 2, A to C costs 3, C to B costs -2. The best way from A to B leads through C and costs 1. If one adds 2 to each edge, the direct way costs 4 and the one through C 5 + 0 = 5. Now the direct way wins, although it is the worse one.
WHY: Use Bellman-Ford, or adjust the weights with Johnson's method: it uses a separate value per node that cancels out along each way. The order of the ways is then preserved.

## CODE_OUTPUT MEDIUM
What is printed?
```java
public class Main {
    public static void main(String[] args) {
        int X = 1_000;
        int[][] d = {{0, 4, X, 10}, {X, 0, 1, X}, {X, X, 0, 2}, {1, X, X, 0}};
        for (int k = 0; k < 4; k++)
            for (int i = 0; i < 4; i++)
                for (int j = 0; j < 4; j++)
                    d[i][j] = Math.min(d[i][j], d[i][k] + d[k][j]);
        System.out.println(d[0][3] + " " + d[1][0] + " " + d[2][1]);
    }
}
```
ANSWER: `7 4 7`. This is Floyd-Warshall. From 0 to 3, the way over 1 and 2 costs 4 + 1 + 2 = 7 instead of 10 directly. From 1 to 0: 1 + 2 + 1 = 4. From 2 to 1: 2 + 1 + 4 = 7.
WHY: The order of the loops matters: the intermediate node `k` must be on the outside. The value for "no connection" must be large, but adding it to itself must not overflow. With `Integer.MAX_VALUE`, the sum would become negative.

## CODING MEDIUM
A message is sent from node `start` in a network. `edges[i] = {from, to, milliseconds}`, the nodes are numbered from 0 to n - 1. After how many milliseconds has it reached all nodes? If one is not reachable, return -1.
ANSWER: Dijkstra from the start. The answer is the largest of all shortest distances, since the message spreads on all ways at the same time.
WHY: As soon as a node comes out of the queue for the first time, its distance is final. So it is enough to count the finished ones and remember the last distance. If fewer than n were finished, some are not reachable.
EXAMPLE:
```java
class Broadcast {
    static int time(int n, int[][] edges, int start) {
        List<List<int[]>> graph = new ArrayList<>();
        for (int i = 0; i < n; i++) graph.add(new ArrayList<>());
        for (int[] edge : edges) graph.get(edge[0]).add(new int[] {edge[1], edge[2]});

        boolean[] done = new boolean[n];
        var queue = new PriorityQueue<int[]>(Comparator.comparingInt((int[] entry) -> entry[1]));
        queue.add(new int[] {start, 0});
        int finished = 0;
        int last = 0;
        while (!queue.isEmpty()) {
            int[] current = queue.poll();
            if (done[current[0]]) continue;
            done[current[0]] = true;
            finished++;
            last = current[1];
            for (int[] next : graph.get(current[0])) {
                if (!done[next[0]]) queue.add(new int[] {next[0], last + next[1]});
            }
        }
        return finished == n ? last : -1;
    }
}
```

## CODING HARD
In a grid, each cell has a height. You go from the top left to the bottom right, horizontally or vertically. The effort of a way is the largest difference in height between two neighbouring cells on it. Find the smallest possible effort.
ANSWER: Dijkstra with a different calculation: the "distance" of a way is the maximum of its steps and not the sum. The cell with the smallest effort is always continued with. Time O(R · C · log(R · C)).
WHY: Dijkstra works whenever the value cannot get better along a way. This holds for the maximum just as for the sum of non-negative numbers. Alternatives: binary search over the effort with BFS, or adding the edges in ascending order with disjoint sets until start and target are connected.
EXAMPLE:
```java
class EasyRoute {
    static int effort(int[][] height) {
        int rows = height.length;
        int columns = height[0].length;
        boolean[][] done = new boolean[rows][columns];
        var queue = new PriorityQueue<int[]>(Comparator.comparingInt((int[] e) -> e[2]));
        queue.add(new int[] {0, 0, 0});
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            int row = cell[0];
            int column = cell[1];
            if (row == rows - 1 && column == columns - 1) return cell[2];
            if (done[row][column]) continue;
            done[row][column] = true;
            for (int[] step : steps) {
                int r = row + step[0];
                int c = column + step[1];
                if (r < 0 || r >= rows || c < 0 || c >= columns || done[r][c]) continue;
                int climb = Math.abs(height[r][c] - height[row][column]);
                queue.add(new int[] {r, c, Math.max(cell[2], climb)});
            }
        }
        throw new IllegalStateException("cannot happen: every cell is reachable");
    }
}
```

# Subtopic: Graphs › Topological sort

# Lesson

## TEXT Big picture
First the foundation, then the walls, then the roof. Many processes have such conditions: something must be finished before something else may begin. Topological sorting finds an order in which all conditions are fulfilled, or reports that there is none because the conditions contradict each other in a circle. Maven and Gradle use it for modules, Spring for beans, spreadsheets for formulas and pipelines for their steps. You meet the result every day, usually in the form of an error message about a circular dependency.

## TEXT Level 1: Basics
Think of getting dressed. Socks come before shoes, a shirt before a jacket. Whether you put on the socks or the shirt first does not matter. So there are several correct orders.

The simple method: put on something that has no open condition. Then see what has become possible. If at some point there are still pieces left but none is possible, the instructions contain a circle.

## TABLE Key terms
| Term | Meaning | Example |
| Dependency | B needs A | Shoes need socks |
| DAG | Directed, without a cycle | A build plan |
| In-degree | Number of open conditions | 0 means possible |
| Kahn | Always take one with 0 | With a queue |
| Critical path | Longest chain | Shortest total time |
| Level | Can run at the same time | First group |

## CODE First example
Kahn's method on the modules of a project. The edge goes from the condition to what depends on it.
```java
public class Main {
    static List<String> order(Map<String, List<String>> needs) {
        Map<String, Integer> open = new TreeMap<>();
        Map<String, List<String>> neededBy = new HashMap<>();
        needs.forEach((module, conditions) -> {
            open.merge(module, conditions.size(), Integer::sum);
            for (String condition : conditions) {
                open.putIfAbsent(condition, 0);
                neededBy.computeIfAbsent(condition, k -> new ArrayList<>()).add(module);
            }
        });
        Queue<String> ready = new PriorityQueue<>();          // alphabetical, always the same
        open.forEach((module, count) -> { if (count == 0) ready.add(module); });
        List<String> result = new ArrayList<>();
        while (!ready.isEmpty()) {
            String module = ready.remove();
            result.add(module);
            for (String next : neededBy.getOrDefault(module, List.of())) {
                if (open.merge(next, -1, Integer::sum) == 0) ready.add(next);
            }
        }
        if (result.size() < open.size()) throw new IllegalStateException("circular dependency");
        return result;
    }

    public static void main(String[] args) {
        System.out.println(order(Map.of("app", List.of("web", "data"), "web", List.of("core"),
                "data", List.of("core"))));                   // [core, data, web, app]
    }
}
```

## STEPS Level 2: Working knowledge
Procedure according to Kahn:
1. For each node, count how many conditions are open.
2. Put all with 0 into the queue.
3. Take one, write it into the result, and reduce the count of all that depend on it.
4. Whoever falls to 0 goes into the queue.
5. If fewer nodes than existing are in the result, there is a cycle.

The second method uses depth:
6. DFS. When a node is finished, write it at the front of the result.
7. Three states recognise the cycle and can also name it.

Additional questions:
8. What can run at the same time: take the queue level by level.
9. A fixed order among several possible: PriorityQueue instead of a queue.
10. Longest chain: calculate the earliest end of each one in this order.

Effort for both: O(V + E).

## DIAGRAM Modules and their order
core -> data : before
core -> web : before
data -> app : before
web -> app : before

## TEXT Level 3: Advanced
The most frequent mistake is the direction. "A needs B" means that B comes first, so the edge goes from B to A. Write it down before you program.

The order is unique exactly if there is never more than one node in the queue. Then there is a way through all nodes.

A message "there is a cycle" helps nobody with 200 modules. Name it: with DFS, the current way from the node met again is the cycle.

In a graph without cycles, many things that are otherwise difficult become easy, as each node is calculated only after all its conditions: shortest and longest ways, number of ways, total duration. It is dynamic programming on a graph. In general graphs, the longest way without repetition is one of the hard problems.

If things change constantly, not everything is calculated anew. Spreadsheets mark the cells that depend on a change and go through only these in topological order.

Cycles can be collapsed: strongly connected components, found with Tarjan's method, become one node. What remains has no cycle. This is how tools show which packages are tangled up with each other.

## CODE Production example
Running tasks with dependencies in parallel: each begins as soon as its conditions are finished. The order results from CompletableFuture. The check for cycles beforehand is essential, otherwise tasks would wait for each other for ever.
```java
record Step(String name, Set<String> needs, Runnable work) {}

class Pipeline {
    static void run(List<Step> steps, Executor executor) {
        Map<String, CompletableFuture<Void>> running = new HashMap<>();
        for (Step step : sorted(steps)) {
            CompletableFuture<?>[] conditions = step.needs().stream()
                    .map(running::get).toArray(CompletableFuture[]::new);
            running.put(step.name(), CompletableFuture.allOf(conditions)
                    .thenRunAsync(step.work(), executor));     // not started if a condition failed
        }
        CompletableFuture.allOf(running.values().toArray(CompletableFuture[]::new)).join();
    }

    static List<Step> sorted(List<Step> steps) {
        Map<String, Step> byName = new LinkedHashMap<>();
        for (Step step : steps) byName.put(step.name(), step);
        List<Step> result = new ArrayList<>();
        Set<String> finished = new HashSet<>();
        for (String name : byName.keySet()) visit(name, byName, new LinkedHashSet<>(), finished, result);
        return result;
    }

    private static void visit(String name, Map<String, Step> byName, LinkedHashSet<String> way,
                              Set<String> finished, List<Step> result) {
        if (finished.contains(name)) return;
        Step step = byName.get(name);
        if (step == null) throw new IllegalArgumentException("unknown step: " + name);
        if (!way.add(name)) {
            throw new IllegalArgumentException("circle: " + String.join(" -> ", way) + " -> " + name);
        }
        for (String condition : step.needs()) visit(condition, byName, way, finished, result);
        way.remove(name);
        finished.add(name);
        result.add(step);
    }
}
```

## TABLE This or that
| Need | Way | Reason |
| Only an order | Kahn | Simple loop |
| Name the cycle | DFS | Knows the current way |
| Always the same order | Kahn with PriorityQueue | Repeatable |
| As parallel as possible | Levels, or futures | Starts when ready |
| Order by one property | Simple sorting | No graph needed |

## TEXT Level 4: Architect
Cycles between modules or services are a sign of a wrong division. If orders needs customers and customers needs orders, neither can be built, tested or released alone. Remedies: move the common part into a third module, reverse the direction with an interface, or send an event instead of a call. Check this in the build, for example with ArchUnit or Spring Modulith, since cycles come back on their own.

The critical path tells you where acceleration is worthwhile. If tests take ten minutes and run beside a build of twelve, faster tests change nothing.

At system start, do not rely on an order of the services. Each one must cope with the others not yet being there.

## TEXT A design decision
Database migrations of several modules depend on one another. Option one: numbers across all modules. Option two: each module names its conditions, and the order is calculated. Option three: each module gets its own schema without references to others.

Numbers lead to conflicts between teams. Option two is flexible but needs a tool of its own. The team chooses option three: with no dependencies, no sorting is needed.

## LIST Common mistakes
- Edge in the wrong direction. Reversed order. "Before" as the direction.
- No check for a cycle. Steps missing without a message. Compare the numbers.
- Nodes without edges forgotten. Missing in the result. Enter all.
- Order depends on a HashMap. Different on each run. PriorityQueue or sorted.
- Message without the cycle. Long search. Name the way.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is it needed for? | Dependencies, build |
| Working | Describe Kahn's method | Open conditions, queue, number |
| Advanced | How long does everything take in parallel? | Critical path |
| Architect | Two modules need each other? | Third module, interface, event |

## LIST Remember
- What has no open condition comes next.
- Too few in the result means a cycle.
- Several orders may be right.
- Longest chain equals shortest duration.
- Cycles in a design should be dissolved.

# Questions

## THEORY MEDIUM
Under what condition does a topological order exist, and when is it unique? How do you notice both with Kahn's method?
ANSWER: It exists exactly if the directed graph has no cycle. If there is one, none of its nodes ever reaches 0 open conditions, and the result contains fewer nodes than the graph. It is unique if there is never more than one node in the queue: then there is no choice at any point, and a way leads through all nodes.
WHY: Often several orders are correct. If tests compare the result with a fixed list, use a `PriorityQueue` so that it is always the same, or check only that each condition comes before what depends on it.

## MULTIPLE_CHOICE MEDIUM
"A course may require other courses": `needs[i] = {a, b}` means that b must be completed before a. Which edge do you enter for Kahn's method, and which counter do you increase?
OPTIONS:
( ) Edge a → b, counter of b
( ) Edge a → b, counter of a
(*) Edge b → a, counter of a
( ) Edge b → a, counter of b
ANSWER: The edge goes from the condition to what depends on it. The counter shows how many conditions of a are still open. When b is finished, the edge leads to a, whose counter falls.
WHY: With the direction reversed on both counts, the reversed order would result. With only one of them reversed, the method is simply wrong. A small example with two courses reveals it at once.

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.*;

public class Main {
    static Map<String, List<String>> needs = new TreeMap<>(Map.of(
            "d", List.of("b", "c"), "c", List.of("a"), "b", List.of("a"), "a", List.of()));
    static Map<String, Integer> hours = Map.of("a", 2, "b", 5, "c", 1, "d", 3);
    static Map<String, Integer> end = new LinkedHashMap<>();

    static int finish(String task) {
        if (end.containsKey(task)) return end.get(task);
        int start = 0;
        for (String need : needs.get(task)) start = Math.max(start, finish(need));
        end.put(task, start + hours.get(task));
        return end.get(task);
    }

    public static void main(String[] args) {
        System.out.println(finish("d") + " " + end);
    }
}
```
ANSWER: `10 {a=2, b=7, c=3, d=10}`. Each task begins when its last condition is finished. The longest chain is a, b, d with 2 + 5 + 3 = 10 hours. The order of insertion is a topological order.
WHY: c could take up to four hours longer without delaying the end: this reserve is called slack. Shortening c brings nothing, shortening b does. If there were a cycle, the recursion would not end.

## CODING MEDIUM
Tasks 0 to n - 1 have dependencies `{before, after}`. Any number of tasks can run at the same time, and each takes one hour. Return the tasks as groups, one per hour, or an empty list if there is a cycle.
ANSWER: Kahn's method level by level: everything that is possible now forms a group. After that, the counters fall, and the next group results. Time O(V + E).
WHY: The number of groups is the length of the longest chain, thus the shortest possible duration. The size of the largest group shows how many workers are useful at most. The cycle is recognised by the number of tasks processed.
EXAMPLE:
```java
class HourPlan {
    static List<List<Integer>> plan(int n, int[][] dependencies) {
        List<List<Integer>> after = new ArrayList<>();
        for (int i = 0; i < n; i++) after.add(new ArrayList<>());
        int[] open = new int[n];
        for (int[] d : dependencies) {
            after.get(d[0]).add(d[1]);
            open[d[1]]++;
        }
        List<Integer> group = new ArrayList<>();
        for (int task = 0; task < n; task++) if (open[task] == 0) group.add(task);

        List<List<Integer>> hours = new ArrayList<>();
        int done = 0;
        while (!group.isEmpty()) {
            hours.add(group);
            done += group.size();
            List<Integer> next = new ArrayList<>();
            for (int task : group) {
                for (int follower : after.get(task)) {
                    if (--open[follower] == 0) next.add(follower);
                }
            }
            group = next;
        }
        return done == n ? hours : List.of();
    }
}
```

## SCENARIO HARD
A build with 60 modules takes 40 minutes on one computer. With 16 parallel processes it still takes 31 minutes. The team wants to buy larger computers. What do you investigate, and what do you suggest?
ANSWER: The parallel build cannot be faster than its longest chain of dependencies. This seems to be around 30 minutes.
- Determine the critical path: a build scan from Gradle or a profile from Maven shows the duration and conditions of each module.
- Larger computers do not help with this, only shorter modules on the path or fewer conditions.
- Typical cause: a module "common" that everything depends on and that itself takes long. Divide it.
- Another: modules depend on the tests or the whole implementation of another, although they only need its interface.
- Move slow tests out of the path: a separate step that nobody waits for.
- Build cache: modules without changes are not built anew. For most changes, this brings more than all the rest.
- After each measure, determine the path anew, since a different chain is then the longest.
WHY: 40 minutes of work in 31 minutes means that on average only 1.3 processes were busy. More processes do not change anything about that. This is Amdahl's law in the form of a graph.
