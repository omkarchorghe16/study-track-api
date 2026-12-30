# Topic: Modern Java (8 to 21)

# Subtopic: Streams API

# Lesson

## TEXT Big picture
Most programs spend much of their code on lists: pick some entries, convert them, add up, group. With loops, this always looks similar and yet a little different, and the purpose hides between counters and temporary lists. The Streams API gives these recurring steps names. A reader sees filter, map, groupingBy and knows at once what is meant. This group of subtopics goes from the basic steps through collecting to running in parallel. This overview shows how the parts are connected and when a loop remains the better choice.

## TEXT Level 1: Basics
Think of a sorting belt in the parcel centre. Parcels come from a truck: the source. Along the belt stand people, each doing one thing: one removes damaged parcels, one sticks on a label. At the end, the parcels fall into containers: the result.

The belt itself stores nothing, and it can only be run through once. For the next evaluation, a new belt is started from the same source.

## TABLE Key terms
| Term | Meaning | Example |
| Source | Delivers the elements | parcels.stream() |
| Intermediate operation | Returns a stream, does nothing yet | filter, map |
| Terminal operation | Starts the run, returns a result | toList, sum |
| Stateless | Looks at each element alone | map |
| Stateful | Must remember others | sorted, distinct |
| Collector | Recipe for a result | groupingBy |

## CODE First example
From the source through three steps to the result. The original list remains unchanged.
```java
record Parcel(String city, int grams) {}

class Overview {
    static List<String> heavyCities(List<Parcel> parcels) {
        return parcels.stream()
                .filter(parcel -> parcel.grams() > 5_000)
                .map(Parcel::city)
                .distinct()
                .sorted()
                .toList();
    }
}
```

## STEPS Level 2: Working knowledge
How to turn a question into a stream:
1. State the question in one sentence: "The three heaviest parcels to Bonn".
2. Determine the source: a collection, an array, a file with Files.lines, a range with IntStream.range.
3. Remove what does not belong: filter.
4. Convert into what you need: map, mapToInt, flatMap.
5. Order or limit: sorted, limit, skip, takeWhile.
6. Choose the end: one value, a list, a map, yes or no.

Important to know:
7. A stream from a file or a database holds a resource. Open it in a try with resources.
8. A stream can be used only once. The second time there is an IllegalStateException.
9. Never change the source while the stream runs.

## DIAGRAM The way through a stream
Collection -> filter : stream()
filter -> map : fitting ones
map -> sorted : converted
sorted -> toList : in order
sorted -> collect : grouped
sorted -> reduce : one value

## TEXT Level 3: Advanced
A stream is built like a chain of nested calls. The terminal operation asks the last step, this one asks the one before, and so on. Therefore an element passes through all stateless steps before the next one starts. No intermediate lists arise.

Stateful operations break this. sorted needs all elements first, distinct keeps those already seen. With an endless source, sorted never ends. With large amounts, they are the ones that need the memory.

The source tells the stream what it knows about itself: its size, whether it is sorted, whether the elements are distinct. The library uses this. For a list, count returns the size without running through map at all, so a side effect in map may never happen.

A stream as the return value of a method is useful if the caller decides how much they need. But it carries a duty: with an open resource, the caller must close it. For most methods, a list is the more honest result: it can be read twice, counted and logged.

Errors are harder to locate in long chains, as one line in the stack trace covers many steps. One operation per line helps, since the line number then points to the step.

## CODE Production example
Reading a large file line by line, without loading it completely. The stream holds the file open and is therefore closed by try. Faulty lines are counted and not silently lost.
```java
record Parcel(String city, int grams) {}
record Import(List<Parcel> heaviest, long faulty) {}

class ParcelFile {
    static Import read(Path file, int count) throws IOException {
        var faulty = new LongAdder();
        try (Stream<String> lines = Files.lines(file)) {
            List<Parcel> heaviest = lines
                    .filter(line -> !line.isBlank())
                    .map(line -> {
                        Optional<Parcel> parcel = parse(line);
                        if (parcel.isEmpty()) faulty.increment();
                        return parcel;
                    })
                    .flatMap(Optional::stream)
                    .sorted(Comparator.comparingInt(Parcel::grams).reversed())
                    .limit(count)
                    .toList();
            return new Import(heaviest, faulty.sum());
        }
    }

    static Optional<Parcel> parse(String line) {
        String[] parts = line.split(";");
        try {
            return parts.length == 2
                    ? Optional.of(new Parcel(parts[0], Integer.parseInt(parts[1].strip())))
                    : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do I pick, convert, add up? | map, filter and reduce |
| How do I group by city? | Collectors and grouping |
| How do I get a map? | Collectors and grouping |
| Is it faster on several cores? | Parallel streams |
| What if nothing is found? | Optional |

## TEXT Level 4: Architect
First ask whether the data should be in memory at all. A stream over 500,000 entities that keeps 20 of them is a missing WHERE in the query. Filtering, sorting and adding up belong in the database as long as the data is there.

Agree on a limit in the team: a chain of up to about seven steps, no nested streams, no block lambdas over several lines. Beyond that, methods with names or a loop.

Do not return streams from public interfaces of a module, unless the amount really requires it.

## TEXT A design decision
A report needs the sum, the number and the largest parcel per city, from 2 million rows. Option one: load everything and evaluate with streams. Option two: SQL with group by. Option three: read rows as a stream and add them up one by one.

The team chooses option two: 40 rows instead of 2 million cross the network. Option three would be right if the calculation could not be expressed in SQL. Option one needs gigabytes of memory.

## LIST Common mistakes
- Filtering in Java what the database can filter. Slow, much memory. Into the query.
- Using a stream twice. IllegalStateException. Keep the list.
- Not closing Files.lines. Files remain open. try with resources.
- Side effects in map or peek. May be left out. Return a result.
- Nested streams over two lists. Quadratic time. Build a map first.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a stream? | Source, steps, result, stores nothing |
| Working | When does it start? | With the terminal operation |
| Advanced | Stateful or stateless? | sorted and distinct need memory |
| Architect | Stream or SQL? | Work where the data is |

## LIST Remember
- Source, steps, result.
- Without an end, nothing happens.
- Can be used only once.
- Close streams over files.
- Large amounts belong in the query.

# Subtopic: Streams API › map, filter and reduce

# Lesson

## TEXT Big picture
Three operations carry most evaluations: filter chooses, map converts, reduce brings many values together into one. They come from functional programming and are found in nearly every language. Whoever masters them can express eight out of ten loops. The difficulty lies less in the single operation than in the question of which one fits: map or flatMap, reduce or sum, findFirst or anyMatch. A wrong choice often still works but is slow, hard to read, or gives a wrong result as soon as the list is empty.

## TEXT Level 1: Basics
Think of a letter box that is emptied. You throw away the advertising (filter). From each remaining letter you take out the invoice (map). At the end you add up the amounts (reduce).

Sometimes an envelope contains several invoices. Then you do not want a pile of piles but one single pile: that is flatMap.

## TABLE Key terms
| Operation | What it does | Number of elements |
| filter | Keeps fitting ones | Equal or fewer |
| map | Converts each one | Equal |
| flatMap | Makes several from one | Any |
| reduce | Combines all | One |
| anyMatch | Is there at least one? | true or false |
| limit | Only the first n | At most n |

## CODE First example
The three operations one after the other, and then flatMap for lists within lists.
```java
public class Main {
    record Parcel(String city, int cents, List<String> labels) {}

    public static void main(String[] args) {
        var parcels = List.of(
                new Parcel("Bonn", 400, List.of("fragile", "express")),
                new Parcel("Ulm", 900, List.of()),
                new Parcel("Bonn", 600, List.of("express")));

        int bonn = parcels.stream()
                .filter(parcel -> parcel.city().equals("Bonn"))
                .map(Parcel::cents)
                .reduce(0, Integer::sum);
        System.out.println(bonn);                                    // 1000

        System.out.println(parcels.stream()
                .flatMap(parcel -> parcel.labels().stream())
                .distinct().toList());                               // [fragile, express]
    }
}
```

## STEPS Level 2: Working knowledge
Choosing the right end:
1. Sum, average, maximum of numbers: mapToInt or mapToLong, then sum, average, max.
2. Largest object: max with a Comparator. The result is an Optional.
3. Is there one? anyMatch, not filter and count. It stops at the first hit.
4. All or none: allMatch, noneMatch. For an empty stream, both are true.
5. The first: findFirst. Any one: findAny.
6. A value that is not a plain number, such as BigDecimal: reduce(BigDecimal.ZERO, BigDecimal::add).
7. A list, set or map: collect or toList, not reduce.

For converting:
8. One becomes one: map. One becomes none, one or many: flatMap.
9. If few new elements arise, mapMulti is faster, as no stream is created per element.
10. takeWhile stops at the first that does not fit; filter looks at all.

## DIAGRAM Three parcels on their way
Three parcels -> filter Bonn : all
filter Bonn -> map to cents : two fit
map to cents -> reduce sum : 400
map to cents -> reduce sum plus : 600
reduce sum -> Result 1000 : adds
reduce sum plus -> Result 1000 : adds

## TEXT Level 3: Advanced
reduce has rules that the compiler does not check. The start value must be neutral: 0 for addition, 1 for multiplication. The operation must be associative, so that grouping does not matter. Subtraction is not. Sequentially, a violation gives a result that seems right, in parallel a different one each time.

reduce without a start value returns an Optional, as there may be no elements. With a start value, an empty stream returns this. For a maximum with the start value 0, a list of negative numbers gives 0: wrong and hard to notice.

Joining texts with reduce copies the whole text at each step: quadratic effort. Collectors.joining uses a StringBuilder.

The sum of an IntStream is an int and overflows silently. 3 parcels of 1 billion give a negative number. mapToLong solves it.

The order of steps matters. filter before map saves conversions. sorted before limit gives the smallest ones, limit before sorted sorts any first ones. filter before sorted reduces the amount to be sorted.

map to null is allowed, but toList then contains null, and findFirst throws a NullPointerException if the first element is null.

## CODE Production example
An invoice from positions. The money is BigDecimal, the start value is neutral, and an empty invoice gives zero instead of an exception. The most expensive position may be missing.
```java
record Position(String text, int count, BigDecimal price) {
    BigDecimal total() { return price.multiply(BigDecimal.valueOf(count)); }
}

record Invoice(BigDecimal net, BigDecimal tax, Optional<Position> mostExpensive) {}

class Invoices {
    private static final BigDecimal TAX = new BigDecimal("0.19");

    static Invoice create(List<Position> positions) {
        List<Position> valid = positions.stream()
                .filter(position -> position.count() > 0)
                .toList();

        BigDecimal net = valid.stream()
                .map(Position::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new Invoice(net,
                net.multiply(TAX).setScale(2, RoundingMode.HALF_UP),
                valid.stream().max(Comparator.comparing(Position::total)));
    }
}
```

## TABLE This or that
| Task | Good | Less good |
| Is there one? | anyMatch | filter, then count |
| Add up numbers | mapToLong, sum | reduce with boxes |
| Join texts | Collectors.joining | reduce with plus |
| Build a list | toList | reduce with a list |
| Stop at a point | takeWhile | filter with a variable |

## TEXT Level 4: Architect
An evaluation in the core of the business deserves a name. Instead of a chain of eight steps in a controller, a method revenueByCity stands in a class of its own, tested with an empty list, one entry and a large sum.

Decide where numbers are rounded. If each position is rounded in map and then added up, the sum differs from the one that is rounded at the end. This is not a question of streams but of the business, and it belongs in a test.

Measure before replacing streams by loops. In nearly all services, the database is a thousand times slower than the difference between the two.

## TEXT A design decision
For 10,000 parcels, the customer belonging to each has to be found in a list of 8,000 customers. Option one: a stream over the customers within map. Option two: first a map from number to customer, then look up. Option three: a join in the database.

If both come from the same database, option three is right. Here the customers come from another service, so the team chooses option two: 18,000 steps instead of up to 80 million.

## LIST Common mistakes
- Start value that is not neutral. Wrong with an empty list. Zero for sums.
- sum of an IntStream with large values. Overflow. mapToLong.
- filter and findFirst, then get. Exception if nothing is found. orElse or orElseThrow.
- limit before sorted. Any entries, not the smallest. Sort first.
- Stream within a stream over a list. Quadratic. Map for looking up.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | map or flatMap? | One to one, one to many |
| Working | anyMatch or count? | Stops early |
| Advanced | Which conditions does reduce have? | Neutral, associative |
| Architect | Where do you round? | Rule of the business, one place |

## LIST Remember
- filter chooses, map converts, reduce combines.
- Filter as early as possible.
- Neutral start value, associative operation.
- Large sums as long or BigDecimal.
- allMatch of nothing is true.

# Subtopic: Streams API › Collectors and grouping

# Lesson

## TEXT Big picture
"Revenue per city", "parcels by status", "customer by number": reports and lookups nearly always end in a map. With loops you need the well-known pattern of looking up, creating if missing, and adding. The collectors take this over. Their strength is that they can be nested: the outer one divides, the inner one determines what happens with each group. Whoever understands this one idea can build most evaluations from five parts. The typical errors are duplicate keys, missing groups and an order that nobody promised.

## TEXT Level 1: Basics
Think of mail being sorted into pigeonholes. The first question is: into which pigeonhole? That is the key, for example the city. The second question is: what do you do with the letters in the pigeonhole? Keep them, count them or add up the postage. That is the inner collector.

If you do not say anything about the second question, they are kept as a list.

## TABLE Key terms
| Collector | Result | Example |
| groupingBy | Map from key to group | By city |
| partitioningBy | Map with true and false | Paid or not |
| toMap | Map from key to one value | Customer by number |
| counting | Number as Long | Parcels per city |
| mapping | Converts before collecting | Only the numbers |
| joining | Text with separators | "Bonn, Ulm" |
| teeing | Two results at once | Sum and number |

## CODE First example
The same data, three questions. Only the inner collector changes. TreeMap gives a fixed order.
```java
public class Main {
    record Parcel(String city, int cents) {}

    public static void main(String[] args) {
        var parcels = List.of(new Parcel("Ulm", 900), new Parcel("Bonn", 400),
                new Parcel("Bonn", 600));

        Map<String, Long> number = parcels.stream().collect(Collectors.groupingBy(
                Parcel::city, TreeMap::new, Collectors.counting()));
        Map<String, Integer> revenue = parcels.stream().collect(Collectors.groupingBy(
                Parcel::city, TreeMap::new, Collectors.summingInt(Parcel::cents)));
        Map<Boolean, List<String>> expensive = parcels.stream().collect(
                Collectors.partitioningBy(parcel -> parcel.cents() > 500,
                        Collectors.mapping(Parcel::city, Collectors.toList())));

        System.out.println(number);          // {Bonn=2, Ulm=1}
        System.out.println(revenue);         // {Bonn=1000, Ulm=900}
        System.out.println(expensive);       // {false=[Bonn], true=[Ulm, Bonn]}
    }
}
```

## STEPS Level 2: Working knowledge
Building it from outside to inside:
1. What is the key? groupingBy(Parcel::city).
2. What should stand in the group? Give the inner collector as the last parameter.
3. Which order do the keys need? Give the kind of map in the middle, for example TreeMap::new. A HashMap promises none.
4. Exactly one value per key: toMap. If a key can occur twice, add a merge function, otherwise there is an exception.
5. Yes or no: partitioningBy. Both keys are always present, even without elements. With groupingBy, empty groups are missing.
6. Filter within the group: Collectors.filtering. Then a city without a hit remains with an empty list.
7. Keys that are enums: an EnumMap via () -> new EnumMap<>(Status.class).

## DIAGRAM Outer and inner collector
Parcels -> groupingBy city : each one
groupingBy city -> Group Bonn : two
groupingBy city -> Group Ulm : one
Group Bonn -> summingInt : adds up
Group Ulm -> summingInt again : adds up
summingInt -> Result map : Bonn 1000
summingInt again -> Result map : Ulm 900

## TEXT Level 3: Advanced
null is not allowed as a key in groupingBy: NullPointerException. toMap in addition does not allow null as a value, which surprises, as a HashMap could do it. Replace missing values beforehand.

A collector consists of four functions: create a container, add an element, combine two containers, finish. The third is only used in parallel. With Collector.of you write your own, but nearly always collectingAndThen or teeing is enough.

collectingAndThen changes the result at the end, for example to an unchangeable list. The maximum per group is an Optional with maxBy, although a group is never empty. With toMap and BinaryOperator.maxBy as the merge function you get the value directly.

toMap with a merge function is often better than groupingBy with reducing: it says that exactly one value remains per key.

Two levels, for example by city and status, can be nested. But the result is a map of maps that is awkward to use. Often a record as the key is better: groupingBy(p -> new Key(p.city(), p.status())). equals and hashCode are already there.

groupingByConcurrent collects into a shared map with parallel streams, but loses the order within the groups.

The result of Collectors.toList can currently be changed, but nobody promises that. toUnmodifiableList and toList of the stream are clear.

## CODE Production example
An overview per city with number, revenue and the largest parcel. summaryStatistics delivers several values in one pass, and a record gives the result names.
```java
record Parcel(String id, String city, int cents) {}
record CityReport(String city, long count, long cents, String mostExpensive) {}

class Reports {
    static List<CityReport> perCity(List<Parcel> parcels) {
        return parcels.stream()
                .collect(Collectors.groupingBy(Parcel::city))
                .entrySet().stream()
                .map(entry -> report(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparingLong(CityReport::cents).reversed()
                        .thenComparing(CityReport::city))
                .toList();
    }

    private static CityReport report(String city, List<Parcel> group) {
        LongSummaryStatistics numbers = group.stream()
                .mapToLong(Parcel::cents).summaryStatistics();
        Parcel top = Collections.max(group, Comparator.comparingInt(Parcel::cents));
        return new CityReport(city, numbers.getCount(), numbers.getSum(), top.id());
    }

    static Map<String, Parcel> byId(List<Parcel> parcels) {
        return parcels.stream().collect(Collectors.toUnmodifiableMap(
                Parcel::id, Function.identity(),
                (first, second) -> {
                    throw new IllegalArgumentException("Double number " + first.id());
                }));
    }
}
```

## TABLE This or that
| Need | Collector | Note |
| Several per key | groupingBy | Empty groups are missing |
| Exactly one per key | toMap | Decide about duplicates |
| Two parts | partitioningBy | Both always present |
| Two results | teeing | One pass |
| Fixed order | TreeMap, LinkedHashMap | State it explicitly |

## TEXT Level 4: Architect
Grouping in Java means that all rows were loaded before. For reports, this is the place where a service falls over as soon as the data grows. As a rule: the database groups, Java shapes the result.

Results in the form of nested maps should not leave the method. A list of records with names is understandable, can be sorted and turned into JSON.

Consider what a missing group means. A report in which Ulm is absent looks different from one that says "Ulm: 0". The stream does not know which cities exist; only the business does.

## TEXT A design decision
A page shows the number of parcels per status, including those with zero. Option one: groupingBy with counting. Option two: start from all values of the enum and fill in the numbers. Option three: SQL with a join on a table of the statuses.

The team counts in SQL and fills the zeros in Java from the enum. So the amount of data stays small, and a new status appears by itself.

## LIST Common mistakes
- toMap with duplicate keys. IllegalStateException. Merge function.
- Relying on the order of a HashMap. Changes with the data. TreeMap.
- null as a value in toMap. NullPointerException. Replace beforehand.
- Expecting empty groups. They are missing. Fill them in.
- Map in a map in a map. Nobody can read it. Record as the key.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does groupingBy do? | Map from key to list |
| Working | groupingBy or toMap? | Several or exactly one |
| Advanced | What does the combiner do? | Joins partial results in parallel |
| Architect | Group in Java or SQL? | Amount of data, network |

## LIST Remember
- Outside divides, inside evaluates.
- State the kind of map if the order matters.
- toMap needs a decision about duplicates.
- Empty groups do not exist.
- Record instead of nested maps.

# Questions

## THEORY MEDIUM
What is the difference between `Collectors.partitioningBy(condition)` and `Collectors.groupingBy(condition::test)`?
ANSWER: Both divide by `true` and `false`. With `partitioningBy`, both keys are always present, even if no element belongs to one of them; the list is then empty. With `groupingBy`, a key exists only if at least one element has it. So `get(false)` can be `null`, and the next call throws a `NullPointerException`.
WHY: The error only appears with data in which all elements fulfil the condition, and therefore often first in production. `partitioningBy` also states the intention more clearly and uses a small special map.

## MULTIPLE_CHOICE HARD
`parcels` contains two parcels with the number `P-1`. What happens with this call?
```java
Map<String, Parcel> byId = parcels.stream()
        .collect(Collectors.toMap(Parcel::id, parcel -> parcel));
```
OPTIONS:
( ) The first parcel stays in the map
( ) The second parcel replaces the first, as with `put`
( ) Both parcels are stored in a list under the key
(*) An `IllegalStateException` is thrown
ANSWER: Without a merge function, `toMap` throws an `IllegalStateException` with the message "Duplicate key P-1" and both values.
WHY: This is intentional: otherwise data would be lost silently. If duplicates are allowed, a third parameter decides, for example `(first, second) -> second`. If you need all of them, `groupingBy` is right.

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.*;
import java.util.stream.*;

public class Main {
    record Parcel(String city, int grams) {}

    public static void main(String[] args) {
        var parcels = List.of(new Parcel("Bonn", 100), new Parcel("Ulm", 200),
                new Parcel("Bonn", 900));

        Map<String, Long> first = parcels.stream()
                .filter(p -> p.grams() > 500)
                .collect(Collectors.groupingBy(Parcel::city, TreeMap::new,
                        Collectors.counting()));
        Map<String, Long> second = parcels.stream()
                .collect(Collectors.groupingBy(Parcel::city, TreeMap::new,
                        Collectors.filtering(p -> p.grams() > 500, Collectors.counting())));
        System.out.println(first);
        System.out.println(second);
    }
}
```
ANSWER: `{Bonn=1}` and `{Bonn=1, Ulm=0}`. In the first case, the parcel to Ulm is removed before grouping, so the group never arises. In the second, all parcels are grouped first, and the filter only works within each group, so Ulm remains with 0.
WHY: Both are correct answers to different questions. For a report that should list all cities, `filtering` (since Java 9) is right. A city without any parcel is missing in both.

## CODING MEDIUM
Write a method that returns the heaviest parcel for each city, as a map from city to parcel. The cities should be sorted. Avoid `Optional` in the result.
ANSWER: `toMap` with a merge function that keeps the heavier of two parcels. The fourth parameter determines the kind of map. As exactly one parcel remains per city, no `Optional` is needed.
WHY: `groupingBy` with `maxBy` would give `Map<String, Optional<Parcel>>`, although a group is never empty, and would need `collectingAndThen` to get rid of it. With equal weight, `BinaryOperator.maxBy` keeps the first one.
EXAMPLE:
```java
record Parcel(String id, String city, int grams) {}

class Heaviest {
    static SortedMap<String, Parcel> perCity(List<Parcel> parcels) {
        return parcels.stream().collect(Collectors.toMap(
                Parcel::city,
                Function.identity(),
                BinaryOperator.maxBy(Comparator.comparingInt(Parcel::grams)),
                TreeMap::new));
    }
}
```

## CODING HARD
Calculate the total weight and the number of parcels in a single pass over a stream, and return the average as a record `Load(long grams, long count, double average)`. The stream may be empty.
ANSWER: `Collectors.teeing` passes each element to two collectors and combines both results at the end. For the average, zero elements must be treated, otherwise the division gives `NaN`.
WHY: Going through the stream twice is impossible, as it can only be used once. Here `summarizingLong` would also be possible, since it delivers both numbers. `teeing` works for any two collectors, for example a sum and a list.
EXAMPLE:
```java
record Parcel(int grams) {}
record Load(long grams, long count, double average) {}

class Loads {
    static Load of(Stream<Parcel> parcels) {
        return parcels.collect(Collectors.teeing(
                Collectors.summingLong(Parcel::grams),
                Collectors.counting(),
                (grams, count) -> new Load(grams, count,
                        count == 0 ? 0 : (double) grams / count)));
    }
}
```

# Subtopic: Streams API › Parallel streams

# Lesson

## TEXT Big picture
One word, parallel(), and the work is spread over all processor cores. It sounds like free speed. In practice, a parallel stream in a server is slower or even dangerous more often than it is useful. Splitting up, handing over and bringing together costs time that only pays off with much calculation. And all parallel streams of a program share the same few threads. This lesson shows how the splitting works, how to recognise the few good cases, and why waiting calls never belong in it.

## TEXT Level 1: Basics
Think of 1,000 letters that have to be stamped. If you alone need ten minutes, calling eight colleagues pays off: each gets a pile. With 20 letters, distributing takes longer than stamping.

And if the letters have to be in order at the end, somebody must put the piles together again. If all use the same stamp pad, they stand in each other's way, however many there are.

## TABLE Key terms
| Term | Meaning | Example |
| Fork and join | Split up, bring together | Halves of a list |
| Common pool | Threads shared by all | Cores minus one |
| Spliterator | Knows how to split a source | ArrayList: well |
| Combiner | Joins partial results | Sum of two sums |
| Encounter order | Order of the source | List yes, HashSet no |
| Work stealing | Idle threads take tasks | From another's pile |

## CODE First example
A task that only calculates, with a source that can be split well. The result is the same as sequentially.
```java
public class Main {
    static boolean isPrime(int n) {
        return n > 1 && IntStream.rangeClosed(2, (int) Math.sqrt(n)).noneMatch(d -> n % d == 0);
    }

    public static void main(String[] args) {
        long count = IntStream.rangeClosed(1, 200_000)
                .parallel()
                .filter(Main::isPrime)
                .count();
        System.out.println(count);            // 17984
    }
}
```

## STEPS Level 2: Working knowledge
Check before using it:
1. Is it really the calculation that takes the time? Measure first.
2. Is the amount large? Rule of thumb: number of elements times effort per element at least 100 microseconds, better milliseconds.
3. Can the source be split well? Arrays, ArrayList and IntStream.range yes. LinkedList, Files.lines and iterate hardly.
4. Is each step independent, without shared variables?
5. Is the result order important? forEachOrdered, limit and findFirst cost much in parallel.
6. Are there no waiting calls in it, no database, no HTTP?
7. Does it run in a program that owns its cores, and not in a server with many requests?

Only if all the answers are right, add parallel() and measure again.

## DIAGRAM Split, calculate, join
Range 1 to 8 -> Half 1 to 4 : split
Range 1 to 8 -> Half 5 to 8 : split
Half 1 to 4 -> Worker 1 : calculates
Half 5 to 8 -> Calling thread : calculates too
Worker 1 -> Combine : partial sum
Calling thread -> Combine : partial sum

## TEXT Level 3: Advanced
The common pool has as many threads as the processor has cores, minus one, as the calling thread works too. All parallel streams of the program share it, as does CompletableFuture without an executor of its own. If one stream waits for a slow service, all others stand still.

Running a parallel stream inside your own ForkJoinPool uses its threads. This works but is not documented as a promise. If you need a fixed number of parallel tasks, use an executor or virtual threads with a semaphore.

In a container with one or two cores there is nothing to gain. With one core, the overhead remains without any benefit.

Floating-point numbers are not associative: the sum of doubles can differ in the last digits between two runs, as the grouping differs. For money, long or BigDecimal anyway.

parallel and sequential apply to the whole chain, not to a part. The last call before the terminal operation wins.

ThreadLocal values, such as the transaction or the logged-in user, are missing in the worker threads. A repository call within it runs without the transaction, or with another one.

A steady trap: forEach with add to an ArrayList. Elements are missing, or an exception appears. collect does it correctly, because each thread fills its own container.

## CODE Production example
A nightly tool compares pictures: pure calculation, large arrays, independent tasks. The number of threads can be limited from outside, and the result is collected without shared variables.
```java
record Picture(String name, byte[] pixels) {}
record Difference(String name, long value) {}

class PictureCompare {
    static List<Difference> compare(List<Picture> pictures, byte[] reference) {
        Stream<Picture> source = pictures.size() >= 16
                ? pictures.parallelStream()
                : pictures.stream();
        return source
                .map(picture -> new Difference(picture.name(),
                        distance(picture.pixels(), reference)))
                .filter(difference -> difference.value() > 0)
                .toList();                                    // keeps the order of the list
    }

    static long distance(byte[] a, byte[] b) {
        if (a.length != b.length) throw new IllegalArgumentException("different size");
        long sum = 0;
        for (int i = 0; i < a.length; i++) {
            sum += Math.abs(a[i] - b[i]);
        }
        return sum;
    }
}
```

## TABLE This or that
| Task | Way | Reason |
| Much calculation, large array | Parallel stream | Uses all cores |
| Many HTTP calls | Virtual threads | They mostly wait |
| Fixed number at the same time | Executor or semaphore | Limit is visible |
| Large table | Database | It works in parallel itself |
| Small lists | Normal stream | No overhead |

## TEXT Level 4: Architect
In a server, the requests are already the parallel work. If 50 users are calculating at the same time, all cores are busy, and splitting each request only increases the overhead. A single test on your own computer shows the opposite, because there only one request is running.

If a calculation is worth spreading, give it its own limit and its own place: a separate pool, a separate service or a nightly job. Then it cannot take anything away from the others.

Forbid parallel streams in web applications as a rule, with an exception that must be justified by a measurement.

## TEXT A design decision
An endpoint calculates routes for 30 parcels, 20 ms each. Option one: parallel stream. Option two: calculate sequentially and store results. Option three: a pool of its own with 4 threads.

A test with 40 simultaneous users shows: option one is faster for one user, but under load its slowest answers get worse. The team chooses option two, as 80 percent of routes repeat, and keeps option three in reserve.

## LIST Common mistakes
- HTTP or database in it. Blocks the common pool. Virtual threads.
- add to a shared list. Missing elements. collect or toList.
- Small lists. Slower than before. Measure.
- Expecting transactions within it. Other thread. Load beforehand.
- Measuring with only one user. Wrong conclusion. Measure under load.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does parallel() do? | Splits up, common pool |
| Working | When is it worthwhile? | Much calculation, good source |
| Advanced | Why not for HTTP calls? | Few threads, all shared |
| Architect | In a web server? | Requests are already parallel |

## LIST Remember
- Only for pure calculation.
- Sources that can be split well.
- No shared variables.
- One pool for all.
- Without a measurement, do not use it.

# Subtopic: Optional

# Lesson

## TEXT Big picture
A search may find nothing. For decades, methods returned null for this, and nobody saw it from outside. The caller forgot the check, and the NullPointerException appeared somewhere else much later. Optional makes the possibility visible in the signature: whoever receives an Optional of Customer must decide what happens without a customer. It is a tool for return values, not a replacement for each null. Used wrongly, it only adds a second kind of missing. This lesson shows how to use it as a chain and where it does not belong.

## TEXT Level 1: Basics
Think of a parcel box at the post office. The card in your letter box says: "Your compartment may be empty." So you look first and have a plan for the case that there is nothing in it. With null there is no card: you put your hand in and reach into nothing.

Optional is the compartment. It is either filled with exactly one thing or empty.

## TABLE Key terms
| Method | Effect | If empty |
| map | Converts the content | Remains empty |
| flatMap | The next step may be empty too | Remains empty |
| filter | Keeps it only if it fits | Remains empty |
| orElse | Content or a finished value | The value |
| orElseGet | Content or calculate | Calculates |
| orElseThrow | Content or exception | Exception |
| ifPresentOrElse | Do one or the other | Second action |

## CODE First example
From the customer to the postcode, without a single check for null. Each step may be missing.
```java
public class Main {
    record Address(String postcode) {}
    record Customer(String name, Address address) {
        Optional<Address> deliveryAddress() { return Optional.ofNullable(address); }
    }

    static Optional<Customer> find(String name) {
        return Stream.of(new Customer("Ada", new Address("53111")), new Customer("Bob", null))
                .filter(customer -> customer.name().equals(name)).findFirst();
    }

    static String postcode(String name) {
        return find(name)
                .flatMap(Customer::deliveryAddress)
                .map(Address::postcode)
                .orElse("unknown");
    }

    public static void main(String[] args) {
        System.out.println(postcode("Ada") + " " + postcode("Bob") + " " + postcode("Eve"));
    }                                                        // 53111 unknown unknown
}
```

## STEPS Level 2: Working knowledge
Creating:
1. Optional.of if the value is certainly there. With null it throws an exception at once.
2. Optional.ofNullable at the border to code that returns null.
3. Optional.empty for "nothing found". Never return null from a method with Optional.

Using:
4. Think of the result first: a replacement, an exception or an action?
5. Replacement: orElse for constants, orElseGet if it costs something.
6. Must exist: orElseThrow with an exception that names what was missing.
7. Second source: or(() -> searchElsewhere()).
8. A list of Optionals: flatMap(Optional::stream).
9. isPresent followed by get is nearly always a sign that map or ifPresent fits better.

Where it does not belong: fields, parameters, elements of collections. An empty list says it already.

## DIAGRAM Two tracks
find customer -> flatMap address : found
flatMap address -> map postcode : has an address
map postcode -> Result 53111 : value
find customer -> Empty track : not found
flatMap address -> Empty track : no address
Empty track -> orElse unknown : replacement

## TEXT Level 3: Advanced
map treats null kindly: if the function returns null, the result is an empty Optional. So a chain of getters from old code can be made safe with ofNullable and map. In a stream, however, map to null leaves null in the stream.

orElse always evaluates its argument, even if a value is there. orElse(createCustomer()) creates a customer with each call. This is the most expensive small mistake with Optional.

Optional has no way of saying why something is missing. "Not found", "not allowed" and "service not available" look the same. If the caller must distinguish, return a sealed type with a record per case or throw an exception.

An empty Optional after a failed call is dangerous: catching an exception and returning Optional.empty turns a failure into "does not exist". The caller then perhaps creates a duplicate.

Optional is a value-based class. Do not compare with == and do not lock on it. equals compares the content.

For numbers there are OptionalInt, OptionalLong and OptionalDouble. They have neither map nor filter.

An Optional costs an object. In a method that runs a hundred million times per second, this can be measured, in a service with a database call never.

## CODE Production example
Three sources for a tariff: the contract, the default for the country, and finally an exception with a reason. The expensive search runs only if it is needed.
```java
record Tariff(String name, int cents) {}

interface TariffSource {
    Optional<Tariff> forCustomer(long customerId);
    Optional<Tariff> forCountry(String country);
}

class NoTariffException extends RuntimeException {
    NoTariffException(long customerId, String country) {
        super("No tariff for customer " + customerId + " in " + country);
    }
}

class TariffFinder {
    private final TariffSource source;

    TariffFinder(TariffSource source) { this.source = source; }

    Tariff find(long customerId, String country) {
        return source.forCustomer(customerId)
                .filter(tariff -> tariff.cents() > 0)
                .or(() -> source.forCountry(country))
                .orElseThrow(() -> new NoTariffException(customerId, country));
    }

    List<Tariff> findAll(List<Long> customers) {
        return customers.stream()
                .map(source::forCustomer)
                .flatMap(Optional::stream)
                .distinct()
                .toList();
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Search with at most one hit | Optional | Visible in the signature |
| Search with several hits | Empty list | Already says "nothing" |
| Optional parameter | Second method | Callers should not wrap |
| Field that may be missing | null inside, Optional in the getter | Serialization, memory |
| Several reasons for missing | Sealed type | The caller distinguishes |
| Must exist | Exception | An error, not a case |

## TEXT Level 4: Architect
Optional only helps if everybody can rely on it: a method without Optional never returns null. Without this agreement, everyone checks twice. The annotations of JSpecify express the same for parameters and fields, and tools check it in the build. Spring 7 uses them throughout.

Decide at the border of the system what "missing" means. In JSON there is a difference between "field missing" and "field is null", for example with partial changes. An Optional field in a DTO does not solve this cleanly; a type of its own or a map of the changes does.

## TEXT A design decision
A service looks up customers in another service. Three outcomes are possible: found, unknown, not reachable. Option one: Optional, and an exception for "not reachable". Option two: a sealed type with three records. Option three: null and a log entry.

The team chooses option one. Most callers cannot do anything sensible with "not reachable", so an exception fits. If all callers had to handle the three cases differently, option two would be better.

## LIST Common mistakes
- get without a check. NoSuchElementException. orElseThrow with a reason.
- orElse with an expensive call. Always runs. orElseGet.
- Returning null instead of empty. Worse than before. Optional.empty.
- Catching an error and returning empty. A failure looks like "missing". Let it through.
- Optional as a parameter. Three states instead of two. Second method.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is it for? | Return values that may be missing |
| Working | map or flatMap? | flatMap if the step returns Optional |
| Advanced | When is it not enough? | Reason is missing, sealed type |
| Architect | How do you avoid null in a project? | Agreement, annotations, border |

## LIST Remember
- For return values, not for fields.
- Chain instead of isPresent and get.
- orElseGet for everything that costs.
- An error is not an empty result.
- Never return null instead of it.
