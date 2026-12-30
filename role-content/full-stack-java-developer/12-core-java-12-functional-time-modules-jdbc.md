# Topic: Core Java

# Subtopic: Lambda expressions and method references

# Lesson

## TEXT Big picture
A lambda is a piece of behaviour that you can pass on like a value. Instead of telling a method only what it should work with, you also tell it what it should do. Before Java 8, this needed an anonymous class of five lines, of which one was important. With lambdas, only this one remains. They are the basis for streams, for CompletableFuture and for many modern interfaces. A method reference is the even shorter form if a suitable method already exists.

## TEXT Level 1: Basics
Think of a kitchen helper. You give them a basket of apples and a note: "peel". The basket is the data, the note the behaviour. Tomorrow the note says "quarter", the helper stays the same.

A lambda is this note: (apple) -> peel(apple). On the left what comes in, on the right what is to be done. A method reference says: "as described in the cookbook under peel". Our example: filtering bikes by different conditions.

## TABLE Key terms
| Interface | Takes and returns | Example |
| Function<T, R> | One value, a result | Bike::code |
| Predicate<T> | One value, yes or no | b -> b.battery() < 20 |
| Consumer<T> | One value, nothing | System.out::println |
| Supplier<T> | Nothing, a result | Bike::new |
| UnaryOperator<T> | One value, the same type | String::strip |
| BiFunction<T, U, R> | Two values, a result | (m, c) -> m * c |

## CODE First example
The same method with different behaviour. The conditions can be combined.
```java
record Bike(String code, int battery) {}

static List<String> codes(List<Bike> bikes, Predicate<Bike> condition) {
    List<String> result = new ArrayList<>();
    for (Bike bike : bikes) {
        if (condition.test(bike)) {
            result.add(bike.code());
        }
    }
    return result;
}

static void demo() {
    List<Bike> bikes = List.of(new Bike("B-1", 10), new Bike("X-2", 15), new Bike("B-3", 90));
    Predicate<Bike> low = bike -> bike.battery() < 20;
    Predicate<Bike> old = bike -> bike.code().startsWith("X");
    System.out.println(codes(bikes, low));                       // [B-1, X-2]
    System.out.println(codes(bikes, low.and(old.negate())));     // [B-1]
}
```

## STEPS Level 2: Working knowledge
Writing and using them:
1. Keep lambdas to one line. If it becomes longer, make a method with a name and refer to it.
2. Use the finished interfaces from java.util.function before defining your own.
3. Define your own if the name helps the reader, such as PriceRule, or if a checked exception is needed. Mark it with @FunctionalInterface.
4. Take the primitive forms, such as IntPredicate, for large amounts of numbers.
5. Method reference if it is clearer: Bike::code instead of b -> b.code().
6. Combine: and, or, negate for conditions, andThen and compose for functions.
7. Do not change any variables outside. Return a result.

## DIAGRAM What becomes of a lambda
Lambda in the source -> Compiler : checks the target type
Compiler -> Functional interface : one abstract method
Compiler -> Private method : content of the lambda
Compiler -> invokedynamic : instead of a class
invokedynamic -> Object at runtime : at the first call
Object at runtime -> Private method : calls

## TEXT Level 3: Advanced
A lambda has no type of its own. It gets it from the place where it stands. The same text x -> x + 1 can be a Function or a UnaryOperator. This is why var f = x -> x + 1 does not compile.

The compiler does not create a class file per lambda but an invokedynamic instruction. The object is created at the first call. A lambda that captures nothing is typically created only once; one that captures values, each time anew. The costs are tiny.

this in a lambda means the surrounding object. In an anonymous class, it means this class itself.

Local variables that are captured must not change afterwards, since a copy is stored. Changing an array or an AtomicInteger as a way around it compiles, but is a sign that a loop or reduce would be better.

Method references evaluate the object immediately: logger::info determines logger when created. With () -> logger.info() it happens at each call. If logger is null, the first fails earlier.

Checked exceptions do not fit into the standard interfaces. Options: an interface of your own with throws, or wrap in an unchecked one.

Overloads with several functional interfaces can be ambiguous. submit(Runnable) and submit(Callable) are distinguished by whether something is returned.

A stack trace shows lambdas as lambda$main$0. This is another argument for methods with names.

## CODE Production example
Repeating an action on temporary errors. The behaviour comes in as a parameter, so one tested method serves all calls. The interface of its own permits checked exceptions, which Supplier does not.
```java
@FunctionalInterface
interface Attempt<T> {
    T run() throws Exception;
}

static <T> T withRetry(int maxAttempts, Predicate<Exception> temporary, Attempt<T> attempt)
        throws Exception {
    if (maxAttempts < 1) {
        throw new IllegalArgumentException("maxAttempts must be at least 1");
    }
    for (int number = 1; ; number++) {
        try {
            return attempt.run();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw e;                                          // never repeat a stop request
        } catch (Exception e) {
            if (number == maxAttempts || !temporary.test(e)) {
                throw e;
            }
            Thread.sleep(50L * number + ThreadLocalRandom.current().nextInt(50));
        }
    }
}
```

## TABLE This or that
| Aspect | Lambda | Method reference | Class with an interface |
| Length | One line | A name | Several lines |
| Has a state | No, only captures | No | Yes |
| Has a name in the stack trace | Hardly | Yes | Yes |
| Choose when | Short, one place | Method already exists | State, several methods, tests |

## TEXT Level 4: Architect
Lambdas make many small patterns simpler. Strategy, command and template method often become a parameter. If you would otherwise write an interface with five tiny classes, a map of name to function is enough.

But behaviour as a parameter can also hide the flow. If functions are passed through four layers, nobody knows any more what is running. As a rule: pass behaviour one layer, not further.

For business rules, prefer classes with a name. "StudentDiscount" can be found, tested and discussed with the department, the third lambda in a list cannot.

## TEXT A design decision
Tariffs have different calculations. Option one: a switch. Option two: a Map from the tariff to a Function. Option three: an interface PriceRule with a class per tariff.

The team chooses option three as soon as rules need parameters and tests of their own. Before this, with four one-line formulas, option two was right and shorter. As PriceRule is a functional interface, simple rules can still be written as a lambda, and both ways fit together.

## LIST Common mistakes
- Ten lines in a lambda. Unreadable. A method with a name.
- Changing outer lists within it. Errors with several threads. Return a result.
- Swallowing exceptions so that it compiles. Errors disappear. An interface with throws.
- Defining an own interface for everything. Nothing fits together. java.util.function.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a lambda? | Behaviour as a value, functional interface |
| Working | Name four interfaces | Function, Predicate, Consumer, Supplier |
| Advanced | How does it differ from an anonymous class? | this, invokedynamic, no class of its own |
| Architect | Which patterns become simpler? | Strategy, command, template |

## LIST Remember
- What to do as a parameter.
- One line, otherwise a name.
- The type comes from the place.
- this stays outside.
- Change nothing, return something.

# Questions

## CODE_OUTPUT HARD
What does this program print?
```java
import java.util.*;
import java.util.function.*;

public class Main {
    static String name = "old";

    static Supplier<String> greeting(String who) { return () -> name + " " + who; }

    public static void main(String[] args) {
        Supplier<String> s = greeting("ana");
        name = "new";
        System.out.println(s.get());

        StringBuilder text = new StringBuilder("a");
        Supplier<String> direct = text::toString;
        text.append("b");
        System.out.println(direct.get());

        Function<Integer, Integer> plus = x -> x + 1, twice = x -> x * 2;
        System.out.println(plus.andThen(twice).apply(3) + " " + plus.compose(twice).apply(3));

        List<Supplier<Integer>> all = new ArrayList<>();
        for (int i = 0; i < 3; i++) { int copy = i; all.add(() -> copy * 10); }
        System.out.println(all.get(0).get() + " " + all.get(2).get());
    }
}
```
ANSWER: It prints `new ana`, `ab`, `8 7` and `0 20`. The static field is only read when called, the parameter `who` was captured. The method reference holds the object, whose content has changed. `andThen` first adds and then doubles, `compose` the other way round. Each lambda captures its own `copy`.
WHY: Captured is the variable's value, for objects the reference. So a lambda can see changes to an object but never to a local variable. `i` itself could not be captured, because it changes.

## CODING MEDIUM
Write a method `memoize` that gives back a function which calculates each result only once and then remembers it. It should be safe with several threads.
ANSWER: The returned lambda captures a `ConcurrentHashMap`. `computeIfAbsent` ensures that each key is calculated only once. The original function remains unchanged.
WHY: The map grows without a limit, so this is only suitable for a manageable number of keys. The function must not call itself through the remembered version, because changing the same map inside `computeIfAbsent` is forbidden. `null` as a result is not stored.
EXAMPLE:
```java
static <T, R> Function<T, R> memoize(Function<? super T, ? extends R> original) {
    Map<T, R> known = new ConcurrentHashMap<>();
    return input -> known.computeIfAbsent(input, original);
}
```

## SCENARIO MEDIUM
In a review, you find a method with 60 lines consisting of nested lambdas: `load(id, bike -> check(bike, ok -> price(bike, p -> { ... })))`. The author says this is modern Java. How do you respond?
ANSWER: I separate the matter from the person: lambdas are good, but here they describe a simple order, first load, then check, then price. Normal lines can do this better: `Bike bike = load(id); check(bike); long p = price(bike);`. Then errors have a readable stack trace, one can set a breakpoint, and a `return` ends the method. I ask why the nesting arose. If the methods are asynchronous, `thenCompose` flattens the chain, or virtual threads permit the simple form. If common work before and after is to be wrapped, one lambda on one level is enough, such as `inTransaction(() -> ...)`. I suggest changing the first part together and add a rule for the team: at most one level, and more than three lines get a name.
WHY: Readability is measured by how quickly somebody else finds the error at three in the morning. "Modern" is not a reason, "shorter and clearer" would be one.

# Subtopic: Stream API and functional operations

# Lesson

## TEXT Big picture
A stream describes what should happen to a series of values: filter, convert, collect. Not how the loop runs. "All finished rentals, by city, with the sum" becomes four readable lines instead of a loop with a map, conditions and intermediate variables. Streams are lazy: nothing happens until a result is requested. They are a tool for evaluating data, not a replacement for each loop. Whoever forces everything into streams writes code that is harder to read than before.

## TEXT Level 1: Basics
Think of an assembly line in a factory for juice. At the first station, bad apples are sorted out (filter), at the second they are pressed (map), at the end the juice is filled into bottles (collect).

The line only starts when somebody places a bottle at the end. And each apple goes through all stations before the next one comes, not all apples together station by station. Our example: revenue per city from a list of rentals.

## TABLE Key terms
| Term | Meaning | Small example |
| Source | Where the values come from | list.stream() |
| Intermediate step | Gives a stream again, lazy | filter, map, sorted |
| Terminal step | Triggers it, gives a result | toList, count, reduce |
| Collector | Recipe for collecting | groupingBy |
| Short circuit | Stops early | findFirst, limit |
| IntStream | For numbers without boxes | mapToInt |

## CODE First example
Filter, convert, group. The peek shows that each element runs through individually and that the line stops early.
```java
record Rental(String city, long cents) {}

List<Rental> rentals = List.of(new Rental("Bonn", 300), new Rental("Köln", 500),
        new Rental("Bonn", 200));

Map<String, Long> perCity = rentals.stream()
        .collect(Collectors.groupingBy(Rental::city, TreeMap::new,
                Collectors.summingLong(Rental::cents)));
System.out.println(perCity);                                 // {Bonn=500, Köln=500}

Optional<Rental> first = rentals.stream()
        .peek(r -> System.out.println("looking at " + r.cents()))
        .filter(r -> r.cents() > 400)
        .findFirst();
System.out.println(first.orElseThrow().city());              // looking at 300, at 500, then Köln
```

## STEPS Level 2: Working knowledge
Building a good chain:
1. One step per line.
2. First filter, then convert. This saves work.
3. Name longer conditions as a method.
4. Numbers: mapToInt or mapToLong, then sum, average, summaryStatistics.
5. Grouping: groupingBy with a second collector, such as counting, summingLong or mapping.
6. Yes or no: partitioningBy.
7. To a map: toMap with a merge function if keys can occur twice.
8. Several results from one: flatMap, or mapMulti.
9. At the end toList. The list is unchangeable.
10. A stream can be used only once.

When a loop is better: several results at once, changes to outer things, checked exceptions, leaving early with conditions.

## DIAGRAM Element by element
Source -> filter : 300
filter -> Sorted out : 300 is too small
Source -> filter : 500
filter -> map : 500 fits
map -> findFirst : Köln
findFirst -> End : rest is not read

## TEXT Level 3: Advanced
Lazy means: intermediate steps only build a description. The terminal step pulls elements through one by one. So limit(5) on an endless stream works. sorted is an exception: it must see everything first and holds it in memory. limit before or after sorted therefore makes a great difference.

Steps should have no side effects and not depend on a changing state. filter(seen::add) to find duplicates works sequentially and breaks in parallel.

peek is for debugging. It may be left out if the result can be calculated without it: with List.of(1, 2).stream().peek(...).count(), nothing is printed since Java 9.

toList (Java 16) allows null and is unchangeable. Collectors.toList gives a list without a promise about its type.

Parallel: worthwhile with much calculation, large amounts, a source that can be divided well, such as an array, and operations without order. It uses the common pool. Within a web request, it is nearly always wrong.

reduce is for combining into one unchangeable value and needs a neutral starting value and an associative operation. For collecting into a container, use collect.

Collectors.teeing calculates two results in one pass. Since Java 24, gather allows intermediate steps of your own, such as windows of fixed size.

Speed: for small lists, a loop is a little quicker, but this seldom matters. Boxes matter more: IntStream instead of Stream of Integer.

## CODE Production example
A report in one pass: per city the number, sum and longest rental. It is better than three separate streams, which would go through the data three times and whose results would have to be put together again. The order of the cities is fixed, so the output can be compared.
```java
record Trip(String city, int minutes, long cents) {}

record CityReport(long trips, long cents, int longestMinutes) {
    static final CityReport EMPTY = new CityReport(0, 0, 0);

    CityReport plus(CityReport other) {
        return new CityReport(trips + other.trips, Math.addExact(cents, other.cents),
                Math.max(longestMinutes, other.longestMinutes));
    }

    static CityReport of(Trip trip) {
        return new CityReport(1, trip.cents(), trip.minutes());
    }
}

static SortedMap<String, CityReport> report(Collection<Trip> trips) {
    return trips.stream().collect(Collectors.groupingBy(
            Trip::city,
            TreeMap::new,
            Collectors.reducing(CityReport.EMPTY, CityReport::of, CityReport::plus)));
}
```

## TABLE This or that
| Aspect | Loop | Stream | SQL |
| Several results at once | Simple | teeing, awkward | Simple |
| Filter and group | Many lines | Short | Shortest |
| Debugging | Simple | Harder | Execution plan |
| Large amounts | Data must be loaded | The same | Stays in the database |
| Choose when | Steps with side effects | Evaluate data in memory | Data is in the database |

## TEXT Level 4: Architect
The most expensive stream is the one that evaluates data the database could have evaluated. repository.findAll().stream().filter(...) loads a million rows to use ten. Look for this in every review.

Agree on a style: how long may a chain be, when do we name intermediate results? About five steps are readable for most.

Thinking in small steps without side effects pays off beyond streams: such code can be tested, divided and later moved to tools for large amounts of data, which work with the same words.

## TEXT A design decision
The monthly evaluation goes over 8 million rentals. Option one: load everything and use a parallel stream. Option two: GROUP BY in the database. Option three: a separate system for evaluations.

The team chooses option two: the query takes 9 seconds on a read replica and transfers 200 rows. Option one needed 6 GB of memory in the test. If evaluations become more frequent and freer, option three will follow. In the program, the stream is used for the 200 rows, for formatting and sorting.

## LIST Common mistakes
- findAll and then filter. Loads the table. WHERE in the query.
- forEach that fills a list. Side effect. toList or collect.
- toMap with duplicate keys. Exception. Merge function.
- parallel in web requests. Common pool blocked. Leave it out.
- Using a stream twice. IllegalStateException. Create a new one.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What do filter and map do? | Select, convert |
| Working | How do you group with a sum? | groupingBy, summingLong |
| Advanced | What does lazy mean? | Terminal step, element by element, short circuit |
| Architect | When not a stream? | Database can do it, side effects |

## LIST Remember
- What, not how.
- Nothing runs without an end.
- Element by element.
- No side effects.
- The database first.
- A simple loop is allowed.

# Questions

## CODE_OUTPUT HARD
What does this program print?
```java
import java.util.*;
import java.util.stream.*;

public class Main {
    public static void main(String[] args) {
        List<String> log = new ArrayList<>();
        List<Integer> result = Stream.of(5, 2, 8, 1)
                .filter(n -> { log.add("f" + n); return n > 1; })
                .map(n -> { log.add("m" + n); return n * 10; })
                .limit(2)
                .toList();
        System.out.println(result + " " + log);

        System.out.println(IntStream.rangeClosed(1, 5).boxed()
                .collect(Collectors.partitioningBy(n -> n % 2 == 0, Collectors.counting())));
        System.out.println(Stream.of("a,b", "", "c").flatMap(s -> Arrays.stream(s.split(",")))
                .collect(Collectors.joining("|", "<", ">")));
        System.out.println(IntStream.empty().max().isPresent() + " " + Stream.of(1, 2, 3).reduce(10, Integer::sum));
    }
}
```
ANSWER: It prints `[50, 20] [f5, m5, f2, m2]`, `{false=3, true=2}`, `<a|b||c>` and `false 16`. Each element runs through all steps before the next comes, and after two results, 8 and 1 are not even looked at. Splitting an empty text gives an array with one empty text, hence the empty place between b and c.
WHY: `partitioningBy` always contains both keys, even if one group is empty; `groupingBy` only those that occur. The empty text from `"".split(",")` is a frequent trap when reading CSV files.

## CODING HARD
Find the three most frequent words in a list of texts. With equal frequency, the alphabetical order should decide. Upper and lower case do not matter.
ANSWER: Split into words with `flatMap`, count with `groupingBy` and `counting`, then sort the entries: by frequency descending, then by the word. `limit(3)` at the end.
WHY: Without the second criterion, the result would depend on the order in the `HashMap`, and a test would sometimes fail. `comparingByValue(Comparator.reverseOrder())` turns only the frequency round; `reversed()` at the end would also turn the alphabet round.
EXAMPLE:
```java
static List<String> topThree(List<String> texts) {
    return texts.stream()
            .flatMap(text -> Arrays.stream(text.toLowerCase(Locale.ROOT).split("\\P{L}+")))
            .filter(word -> !word.isEmpty())
            .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
            .entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                    .thenComparing(Map.Entry.comparingByKey()))
            .limit(3)
            .map(Map.Entry::getKey)
            .toList();
}
```

## SCENARIO MEDIUM
An endpoint returns the ten newest open damage reports: `repository.findAll().stream().filter(Report::open).sorted(comparing(Report::created).reversed()).limit(10).toList()`. It was fast for a year, now it takes 8 seconds, and a colleague suggests `parallelStream()`. What do you do?
ANSWER: The stream is not the problem, `findAll()` is: it loads the whole table, by now perhaps 400,000 reports, in order to show ten. `parallelStream` would only speed up the small part after loading and burden the common pool. The right thing is for the database to do the work: `findTop10ByOpenTrueOrderByCreatedDescIdDesc()` or a query with `WHERE open ORDER BY created DESC LIMIT 10`, with a matching index, best a partial one on open reports. Then ten rows are transferred, in milliseconds. I check the execution plan with real amounts. Then I search the code for further `findAll().stream()` and add a test that counts queries or loaded rows. For the review I note: evaluating in memory only for amounts with a known upper limit.
WHY: Such code works perfectly in development with 50 rows. The number of rows a query loads should be a fixed question in the review: what happens with a million?

# Subtopic: java.time Date and Time API

# Lesson

## TEXT Big picture
Time looks simple and is one of the most frequent sources of errors: time zones, summer time, months of different length. java.time, introduced with Java 8, brings order by having a type of its own for each meaning. A birthday is something different from the moment of a payment, and this is different from an opening time. Whoever chooses the right type has already avoided most errors. All types are unchangeable and thus safe for threads. The old classes Date and Calendar should only appear at the edges.

## TEXT Level 1: Basics
Think of three statements. "I was born on 5 May": a day on the calendar, the same everywhere. "The shop opens at 9": a time on the wall clock, different moments in Berlin and New York. "The payment arrived": one single moment for the whole world, no matter what the clocks show.

LocalDate, LocalTime and Instant are exactly these three. Our example: a rental starts at one moment and ends at another, and the bill shows local time.

## TABLE Key terms
| Type | Meaning | Small example |
| Instant | One moment, worldwide | Start of the rental |
| LocalDate | Calendar day | Birthday, due date |
| LocalTime | Time on the wall | Opens at 9 |
| ZonedDateTime | Moment in a place with its rules | Berlin, 14:00 |
| Duration | Exact length of time | 45 minutes |
| Period | Calendar length | 1 month |
| Clock | Source of the present time | Replaceable in tests |

## CODE First example
The same moment in two cities, and the difference between a day and 24 hours when the clocks change.
```java
Instant start = Instant.parse("2026-07-01T12:00:00Z");
System.out.println(start.atZone(ZoneId.of("Europe/Berlin")).toLocalTime());     // 14:00
System.out.println(start.atZone(ZoneId.of("America/New_York")).toLocalTime());  // 08:00

// In Berlin, the clocks go forward in the night to 29 March 2026.
ZonedDateTime before = ZonedDateTime.of(2026, 3, 28, 12, 0, 0, 0, ZoneId.of("Europe/Berlin"));
System.out.println(before.plusDays(1).toLocalTime());                            // 12:00
System.out.println(before.plusHours(24).toLocalTime());                          // 13:00

System.out.println(LocalDate.of(2026, 1, 31).plusMonths(1));                     // 2026-02-28
```

## STEPS Level 2: Working knowledge
Rules for daily work:
1. Something that has happened: Instant. Store it in UTC.
2. A day without a time: LocalDate. Never as midnight in some zone.
3. A planned appointment in a place: local date and time plus the zone, for example Europe/Berlin.
4. Convert to local time only when displaying.
5. Name zones as a region, not as +01:00. Only the region knows about summer time.
6. Lengths: Duration for hours and minutes, Period for days, months and years.
7. Never call Instant.now() deep in the code. Pass in a Clock, then it can be tested.
8. Exchange: ISO 8601, for example 2026-07-01T12:00:00Z.
9. Ranges: beginning included, end excluded.

## DIAGRAM From the event to the display
Clock -> Instant : now
Instant -> Database : timestamptz, UTC
Database -> Instant again : read
Instant again -> ZonedDateTime : zone of the user
ZonedDateTime -> Formatted text : in their language

## TEXT Level 3: Advanced
Summer time creates gaps and overlaps. On 29 March 2026, 02:30 does not exist in Berlin; java.time moves it to 03:30. On 25 October 2026, 02:30 exists twice; the earlier one is taken, withLaterOffsetAtOverlap chooses the other.

Appointments in the future should not be stored as an Instant only. Countries change their rules, sometimes at short notice. If the appointment is "10 o'clock in Berlin", then store exactly this, local time and zone, and calculate the moment when needed.

PostgreSQL: timestamptz stores a moment, without remembering the zone. timestamp without a zone is a wall clock time and only right for these. Instant belongs with timestamptz, LocalDate with date.

plusMonths is not reversible: 31 January plus one month is 28 February, plus another one is 28 March. For monthly bills, always calculate from the start date: start.plusMonths(n).

Precision: Instant.now has micro- or nanoseconds depending on the system, PostgreSQL stores microseconds. A comparison after saving can thus fail. Shorten beforehand with truncatedTo(ChronoUnit.MICROS).

DateTimeFormatter is safe for threads, SimpleDateFormat is not. Pattern trap: YYYY is the year of the week calculation and shows the wrong year around the turn of the year. Correct is uuuu or yyyy.

For measuring durations within the program, use System.nanoTime, not the clock, which may be adjusted.

The JDK contains its own zone data, updated with releases. An old JDK knows old rules.

## CODE Production example
Splitting a rental by calendar days in the zone of the city, for a tariff with a maximum price per day. The boundaries come from atStartOfDay, so days with 23 or 25 hours are right as well. Adding 24 hours would be wrong twice a year.
```java
static SortedMap<LocalDate, Duration> perDay(Instant start, Instant end, ZoneId zone) {
    if (end.isBefore(start)) {
        throw new IllegalArgumentException("end " + end + " is before start " + start);
    }
    SortedMap<LocalDate, Duration> result = new TreeMap<>();
    Instant from = start;
    while (from.isBefore(end)) {
        LocalDate day = from.atZone(zone).toLocalDate();
        Instant nextDay = day.plusDays(1).atStartOfDay(zone).toInstant();
        Instant until = nextDay.isBefore(end) ? nextDay : end;
        result.put(day, Duration.between(from, until));
        from = until;
    }
    return result;
}
```

## TABLE This or that
| Question | Type | Not |
| When was the payment made? | Instant | LocalDateTime |
| When is the customer's birthday? | LocalDate | Instant |
| Meeting in three months in Berlin | LocalDateTime plus ZoneId | Instant only |
| How long did it take? | Duration | Two numbers |
| Term of a contract | Period | 365 days |
| Choose when | Ask what the statement means | By habit |

## TEXT Level 4: Architect
Set the rules for the whole system once: moments in UTC, ISO 8601 at interfaces, conversion only at the edge, zone of the user in the profile. Servers and databases run in UTC.

Business days need a definition. When does "today" end for a customer in Lisbon who rents in Berlin? Ask the department and write it down, for bills and limits especially.

Clocks of different servers differ by milliseconds, sometimes more. Do not derive the order of events between servers from the time but from a number that one place assigns.

## TEXT A design decision
Reservations can be made up to six months in advance. Option one: store an Instant. Option two: local date and time plus the zone of the station. Option three: both.

The team chooses option three: local time and zone are the truth, since the customer has agreed "9 o'clock at the station". The calculated Instant is in a second column, for sorting and for the job that releases reservations. If the zone rules change, it is calculated anew. For the actual start of the rental, an Instant alone is enough.

## LIST Common mistakes
- LocalDateTime for events. The moment is unclear. Instant.
- Adding 24 hours for "tomorrow". Wrong when the clocks change. plusDays in the zone.
- Pattern YYYY. Wrong year at the end of December. uuuu.
- now() deep in the code. Not testable. Clock.
- Fixed offset +01:00. Wrong in summer. Region.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why not Date? | Changeable, unclear, months from 0 |
| Working | Which type for what? | Moment, day, appointment |
| Advanced | What happens when the clocks change? | Gap, overlap, 23 and 25 hours |
| Architect | What rules do you set for a system? | UTC, ISO, edge, definition of a day |

## LIST Remember
- Choose the type by meaning.
- Moments as Instant, in UTC.
- Future appointments with local time and zone.
- A day does not always have 24 hours.
- Pass in the Clock.
- Region instead of offset.

# Questions

## CODE_OUTPUT HARD
What does this program print?
```java
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class Main {
    public static void main(String[] args) {
        ZoneId berlin = ZoneId.of("Europe/Berlin");
        System.out.println(LocalDateTime.of(2026, 3, 29, 2, 30).atZone(berlin).toLocalTime());
        LocalDate day = LocalDate.of(2026, 10, 25);
        System.out.println(Duration.between(day.atStartOfDay(berlin), day.plusDays(1).atStartOfDay(berlin)).toHours());
        LocalDate jan = LocalDate.of(2026, 1, 31);
        System.out.println(jan.plusMonths(1).plusMonths(1) + " " + jan.plusMonths(2));
        System.out.println(Period.between(LocalDate.of(2026, 1, 15), LocalDate.of(2026, 3, 1)));
        LocalDate end = LocalDate.of(2024, 12, 30);
        System.out.println(end.format(DateTimeFormatter.ofPattern("YYYY", Locale.GERMANY)) + " " + end.getYear());
    }
}
```
ANSWER: It prints `03:30`, `25`, `2026-03-28 2026-03-31`, `P1M14D` and `2025 2024`. 02:30 does not exist on this day and is moved by an hour. The day of the change in autumn has 25 hours. Adding single months loses the 31st. `YYYY` means the year of the calendar week, and 30 December 2024 already belongs to the first week of 2025.
WHY: The mistake with `YYYY` is not noticed for 360 days and then appears on bills in the last days of the year. A test with 30 December finds it.

## CODING MEDIUM
Write a method that returns the next opening of a station after a given moment. It opens daily at a local time, except on Sundays, in a certain zone.
ANSWER: Convert the moment into the local date, combine it with the opening time and the zone, and go on day by day until the moment is later and it is not a Sunday. By combining date, time and zone anew for each day, a change of the clocks is treated correctly.
WHY: `plusHours(24)` would open an hour too late or too early after a change. The caller passes in the moment, so the method can be tested without waiting for a Sunday.
EXAMPLE:
```java
static Instant nextOpening(Instant after, LocalTime opens, ZoneId zone) {
    LocalDate day = after.atZone(zone).toLocalDate();
    while (true) {
        Instant candidate = ZonedDateTime.of(day, opens, zone).toInstant();
        if (candidate.isAfter(after) && day.getDayOfWeek() != DayOfWeek.SUNDAY) {
            return candidate;
        }
        day = day.plusDays(1);
    }
}
```

## SCENARIO HARD
Customers complain: rentals shortly after midnight appear in the statement of the previous day, and after 25 October a few bills had negative durations. The table has `start_time timestamp` (without a zone), filled with `LocalDateTime.now()`. Explain both, and plan the correction.
ANSWER: `LocalDateTime.now()` takes the time of the server's zone. If the server runs in UTC, a rental at 00:30 in Berlin in summer is stored as 22:30 of the previous day, and the statement shows it so. The negative durations: if local time with summer time was stored, the hour from 2 to 3 occurs twice on 25 October. Start at 02:50, end 20 minutes later at 02:10: minus 40 minutes. Without a zone, this can no longer be distinguished. The correction: `Instant` in Java and `timestamptz` in the database, conversion to the zone of the city only for the statement. For the change I first clarify in which zone the existing values were written, perhaps differently per server or period. Then a new column, filled with `AT TIME ZONE`, writing both, checking, switching over. The ambiguous hour I correct with the help of other data, such as the log of the bike. Tests with both change days and a `Clock` prevent it from returning.
WHY: A `LocalDateTime` is not a moment. The name sounds complete, which makes it the most frequently misused type of the API. Before converting old data, one must know what they mean.

# Subtopic: Java Platform Module System (JPMS)

# Lesson

## TEXT Big picture
Since Java 9, a program can be divided into modules. A module says by name what it needs and what it shows to others; everything else remains hidden, even if it is public. Before, there was only the classpath, a long list of JAR files in which everybody could reach everything, and missing parts were only noticed while running. The JDK itself has been divided in this way. In applications, modules are rarer. But their effects reach everyone, for example when reflection into the JDK fails.

## TEXT Level 1: Basics
Think of an office building. On the classpath, all doors are open: anyone can walk into any room. With modules, each company has a reception. At the entrance is a sign: "we need: electricity, post" and "visitors only in rooms 1 and 2".

public then no longer means "for everyone", but "for everyone in my module, and outside only if the room is on the sign". Our example: a pricing module whose internal tables should remain hidden.

## TABLE Key terms
| Term | Meaning | Small example |
| module-info.java | The sign at the entrance | At the root of the sources |
| requires | I need this module | requires java.sql |
| exports | This package is visible | exports com.shop.pricing |
| opens | Reflection permitted | opens com.shop.model |
| uses, provides | Need or offer a service | With ServiceLoader |
| Module path | Counterpart of the classpath | --module-path |
| jlink | Builds a small JDK of its own | Only needed modules |

## CODE First example
At runtime, one can ask which module a class belongs to and what it opens. Without modules of your own, your code is in the unnamed module.
```java
Module base = String.class.getModule();
System.out.println(base.getName());                              // java.base
System.out.println(base.isExported("java.util"));                // true
System.out.println(base.isExported("jdk.internal.misc"));        // false

Module sql = java.sql.Connection.class.getModule();
System.out.println(sql.getName() + " " + sql.canRead(base));     // java.sql true

boolean transitive = sql.getDescriptor().requires().stream()
        .anyMatch(r -> r.name().equals("java.logging")
                && r.modifiers().contains(java.lang.module.ModuleDescriptor.Requires.Modifier.TRANSITIVE));
System.out.println(transitive);                                  // true
```

## STEPS Level 2: Working knowledge
What you need to know in an application:
1. Most Spring applications run on the classpath, without a module-info. This is supported and fine.
2. An InaccessibleObjectException means: a library uses reflection on a closed package. Update the library first. --add-opens is a makeshift.
3. For a library, state at least a fixed name: Automatic-Module-Name in the manifest.

If you write a module:
4. module-info.java in the root, with a name like a package.
5. requires for each module used. jdeps shows what is needed.
6. exports only for the packages that form the interface.
7. opens for packages that frameworks fill by reflection, such as entities.
8. provides and uses for exchangeable implementations.

## DIAGRAM Modules of a rental application
app -> pricing : requires
app -> storage : requires
storage -> java.sql : requires
pricing -> Package api : exports
pricing -> Package tables : hidden
storage -> Package entities : opens for reflection

## TEXT Level 3: Advanced
Two rules must be met for access: the module must read the other one (requires), and the package must be exported. Only then does public count.

The dependencies must not contain circles. And one package may only be in one module (no split packages). This is the most frequent obstacle when converting old programs, in which two JAR files contain the same package.

Migration: a JAR file without a module-info on the module path becomes an automatic module, which exports everything. Everything on the classpath belongs to the unnamed module, which reads all others. A named module cannot depend on the unnamed one.

Strong protection of the JDK: warnings came with Java 9, since 16 access is refused by default, and since 17 the option to permit it generally no longer exists. Only individual packages can be opened with --add-opens.

Versions: JPMS knows no versions and cannot load two versions of the same module side by side. That is the task of Maven or Gradle.

exports ... to limits the visibility to named modules, useful within a product.

jlink puts together a runtime environment with only the needed modules, often 40 to 60 MB instead of about 300. This only works if all parts are real modules; for programs on the classpath, one determines the JDK modules with jdeps and builds an environment from them.

Since Java 25, import module java.base imports all exported packages of a module in one line, even without a module of your own.

## CODE Production example
An exchangeable implementation without a direct dependency. In a modular project, uses and provides stand in the module-info files, on the classpath a file in META-INF/services. The code is the same. A default ensures that a missing module does not stop the program.
```java
public interface PriceProvider {
    String name();

    long centsFor(int minutes);

    /** The implementation with this name, or the built-in one if none is installed. */
    static PriceProvider find(String wanted) {
        return ServiceLoader.load(PriceProvider.class).stream()
                .map(ServiceLoader.Provider::get)
                .filter(provider -> provider.name().equals(wanted))
                .findFirst()
                .orElseGet(StandardPrice::new);
    }

    final class StandardPrice implements PriceProvider {
        @Override
        public String name() {
            return "standard";
        }

        @Override
        public long centsFor(int minutes) {
            return 100 + 15L * minutes;
        }
    }
}
```

## TABLE This or that
| Means of separating | Checks | Effort | Choose when |
| Packages | Only package-private | None | Small programs |
| ArchUnit or Spring Modulith | In the test | Small | Spring applications |
| Maven modules | Dependencies when compiling | Medium | Several teams, reuse |
| JPMS | Compiling and running | Higher | Libraries, own runtime |

## TEXT Level 4: Architect
The question behind it is older than JPMS: how do you prevent everything in a large program from depending on everything? The system of modules is one answer. For business applications, checks in the test and separate build modules are often cheaper and sufficient.

It is worthwhile for libraries with many users, where the inside must really remain hidden, for programs that are delivered with their own small runtime, and for the desktop.

Plan for the consequences of the JDK: before each upgrade, look for --add-opens in the start options. Each one is a debt that a new version can call in.

## TEXT A design decision
An application with 300 classes in one block should be divided more clearly. Option one: JPMS. Option two: Maven modules per area. Option three: packages with rules in ArchUnit.

The team begins with option three: within two days, 40 forbidden dependencies are visible, and they are removed step by step. After that, it moves the pricing area to a Maven module, since a second service uses it. JPMS is left out, because three libraries contain the same package and the benefit in a container would be small.

## LIST Common mistakes
- Solving every access problem with --add-opens. Debts for the next upgrade. New version of the library.
- Forgetting opens for entities. Hibernate or Jackson fail. opens instead of exports.
- Exporting everything. The benefit is lost. Only the interface.
- The same package in two modules. Does not start. Rename packages.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is in module-info? | requires, exports |
| Working | What does public mean with modules? | Only outside if exported |
| Advanced | How does old code run? | Unnamed and automatic modules |
| Architect | Do you use it in applications? | Alternatives, benefit, obstacles |

## LIST Remember
- public is no longer visible to everyone.
- requires and exports, both are needed.
- opens is for reflection.
- The classpath still works.
- --add-opens is a debt.
- Clear boundaries are the goal, not the tool.

# Questions

## CODE_OUTPUT HARD
This program is started without a module of its own, on Java 21 and without additional options. What does it print?
```java
import java.lang.reflect.*;

public class Main {
    private int secret = 5;

    public static void main(String[] args) throws Exception {
        System.out.println(Main.class.getModule().isNamed());
        System.out.println(java.util.List.class.getModule().getName());
        Field own = Main.class.getDeclaredField("secret");
        own.setAccessible(true);
        System.out.println(own.get(new Main()));
        try {
            Field value = String.class.getDeclaredField("value");
            value.setAccessible(true);
            System.out.println("open");
        } catch (InaccessibleObjectException e) {
            System.out.println("closed");
        }
    }
}
```
ANSWER: It prints `false`, `java.base`, `5` and `closed`. Without a module-info, the class belongs to the unnamed module, in which reflection remains possible. `java.lang` is exported but not opened, so access to private fields of `String` is refused.
WHY: Up to Java 15, a warning would have come instead of an exception. Many old libraries failed at exactly this point during the upgrade to 17. `--add-opens java.base/java.lang=ALL-UNNAMED` permits it as a makeshift.

## CODING MEDIUM
Write the `module-info.java` for a module `com.shop.rental`: it uses JDBC, offers the package `com.shop.rental.api`, lets the JSON library Jackson fill the package `com.shop.rental.model` by reflection, and looks for implementations of `com.shop.rental.api.PriceProvider`.
ANSWER: `requires java.sql` for JDBC, `requires` for the JSON library, `exports` for the interface, `opens ... to` only for the module that needs reflection, and `uses` for the service. All other packages remain hidden without being mentioned.
WHY: `exports` instead of `opens` for the model would not be enough, because Jackson also wants to reach non-public members. If types from `java.sql` appear in the interface itself, for example `DataSource` as a parameter, it should be `requires transitive java.sql`, so that users do not have to name it themselves.
EXAMPLE:
```text
module com.shop.rental {
    requires java.sql;
    requires com.fasterxml.jackson.databind;

    exports com.shop.rental.api;
    opens com.shop.rental.model to com.fasterxml.jackson.databind;

    uses com.shop.rental.api.PriceProvider;
}
```

## SCENARIO MEDIUM
When upgrading from Java 11 to 21, a service fails at the start: "InaccessibleObjectException: Unable to make field private final byte[] java.lang.String.value accessible: module java.base does not opens java.lang to unnamed module". A colleague wants to add `--add-opens` for all packages. What do you suggest?
ANSWER: The message says: some library reaches by reflection into the inside of the JDK, which has been closed since Java 17. The stack trace shows which one. Usually, a newer version of it already solves the problem, so I update it first; when upgrading by ten versions of Java, the libraries should be brought up to date anyway. If there is no new version, I open exactly the one package that is named, `--add-opens java.base/java.lang=ALL-UNNAMED`, with a comment, a ticket and a date, and look for a replacement. Opening everything would hide which libraries are out of date, and the next upgrade would become a surprise. With `jdeps --jdk-internals`, I look for further uses of internal classes before they appear in production. I run the complete tests with the same options as in operation, because the option must also be set in the container and in the build.
WHY: The protection has a purpose: only what nobody reaches from outside can the JDK improve. For example, the inside of `String` changed completely in Java 9.

# Subtopic: JDBC and database connectivity

# Lesson

## TEXT Big picture
JDBC is the common language in which Java speaks to databases. The interfaces belong to Java, and each manufacturer supplies a driver. Hibernate, Spring Data and jOOQ all build on it. Usually, you do not write JDBC directly. But errors, slow queries and connections that have run out are explained at this level. Whoever knows what happens between connection, statement and result understands the layers above and can go one level deeper if something goes wrong.

## TEXT Level 1: Basics
Think of a phone call to a library. You dial (Connection), read out a form with gaps (PreparedStatement), fill the gaps (parameters), and receive the titles one after another (ResultSet). At the end you hang up.

Dialling takes the longest. So the office keeps several lines permanently open and gives you a free one: the connection pool. Hanging up then means: give the line back. Our example: loading open rentals of a customer.

## TABLE Key terms
| Term | Meaning | Small example |
| DataSource | Supplies connections | HikariCP |
| Connection | Line to the database, transaction | dataSource.getConnection() |
| PreparedStatement | SQL with placeholders | WHERE id = ? |
| ResultSet | Rows one after another | while (rs.next()) |
| Batch | Many sets of values in one go | addBatch, executeBatch |
| Pool | Connections that stay open | 10 to 20 |
| Fetch size | Rows per transfer | 500 |

## CODE First example
A query with parameters. All three resources are closed automatically, in reverse order.
```java
record OpenRental(long id, String bike) {}

static List<OpenRental> openRentals(DataSource dataSource, long customerId) throws SQLException {
    String sql = "SELECT id, bike FROM rental WHERE customer_id = ? AND ended_at IS NULL ORDER BY id";
    try (Connection connection = dataSource.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
        statement.setLong(1, customerId);                       // counting starts at 1
        List<OpenRental> result = new ArrayList<>();
        try (ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                result.add(new OpenRental(rows.getLong("id"), rows.getString("bike")));
            }
        }
        return result;
    }
}
```

## STEPS Level 2: Working knowledge
Rules for safe access:
1. Get connections from a DataSource with a pool, never singly by DriverManager in a service.
2. Everything in try-with-resources.
3. Values only as parameters. Never add them to the text.
4. Names of columns and tables cannot be parameters. Choose them from a fixed list.
5. Several changes that belong together: a transaction. autoCommit off, commit, in the event of an error rollback.
6. Many rows: batch, in portions of about 500 to 1,000.
7. Evaluate the number of changed rows. 0 can mean: somebody was quicker.
8. Set time limits: connection, query, socket.
9. In Spring: JdbcClient or JdbcTemplate takes 2, 5 and the exceptions off your hands.

## DIAGRAM A query through the pool
Service -> Pool : getConnection
Pool -> Service : free connection
Service -> Database : SQL and parameters
Database -> Service : rows in portions
Service -> Pool : close gives it back
Pool -> Other request : next one

## TEXT Level 3: Advanced
How large should the pool be? Smaller than most people think. A database with 8 cores processes about 8 to 20 queries at the same time; more connections only wait inside it. Ten per instance is a good start. Calculate in total: 10 instances times 20 are 200 connections, and PostgreSQL permits 100 by default.

A connection is occupied from getConnection until close, not only during the query. A slow HTTP call in between occupies it as well. This is the most frequent reason for an empty pool.

getLong returns 0 for NULL. Check with wasNull, or use getObject(column, Long.class). getObject also reads LocalDate and OffsetDateTime directly.

Fetch size: the PostgreSQL driver by default loads the entire result into memory. For large results, setFetchSize(500) is needed, and autoCommit must be off.

Prepared statements save the database the planning when repeated. Behind a pooler such as PgBouncer in transaction mode, this can cause errors, depending on the version and setting.

SQLException has a SQLState, a five-digit code: 23505 for a violated unique constraint in PostgreSQL, 40001 for a serialization failure, 40P01 for a deadlock. The last two may be repeated, with the whole transaction.

If the connection breaks off during the commit, one does not know whether it was carried out. A unique key per operation makes repeating safe.

After an error within a transaction, PostgreSQL refuses all further statements until a rollback.

## CODE Production example
Ending a rental and booking the amount in one transaction. The conditional update prevents a double booking with two simultaneous requests, and the rollback also happens with unexpected errors. The connection goes back into the pool in its original state.
```java
static boolean finish(DataSource dataSource, long rentalId, long cents) throws SQLException {
    try (Connection connection = dataSource.getConnection()) {
        connection.setAutoCommit(false);
        try (PreparedStatement end = connection.prepareStatement(
                     "UPDATE rental SET ended_at = CURRENT_TIMESTAMP WHERE id = ? AND ended_at IS NULL");
             PreparedStatement charge = connection.prepareStatement(
                     "INSERT INTO charge (rental_id, cents) VALUES (?, ?)")) {
            end.setLong(1, rentalId);
            boolean first = end.executeUpdate() == 1;      // 0: somebody has ended it already
            if (first) {
                charge.setLong(1, rentalId);
                charge.setLong(2, cents);
                charge.executeUpdate();
            }
            connection.commit();
            return first;
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }
}
```

## TABLE This or that
| Aspect | JDBC | JdbcClient (Spring) | jOOQ | JPA, Hibernate |
| Code per query | Much | Little | Little | None for simple ones |
| Control over the SQL | Full | Full | Full, checked | Indirect |
| Relations between objects | By hand | By hand | By hand | Automatic |
| Traps | Resources | Few | Licence for some databases | N+1, lazy loading |
| Choose when | Libraries, special cases | Clear SQL | Much complex SQL | Many objects with changes |

## TEXT Level 4: Architect
The database is usually the scarcest shared resource. Set limits for it: size of the pool, time limits, and a limit on simultaneous requests before it. If the pool is empty, a quick refusal is better than 30 seconds of waiting.

Do not tie yourself to one way of access. Many teams use JPA for changing individual objects and plain SQL for lists and evaluations. Both can take part in the same transaction.

Separate read access that may be slightly out of date, and send it to a replica. But consider: whoever reads immediately after writing might not see their own change.

## TEXT A design decision
An import writes 2 million rows per night. Option one: JPA with saveAll. Option two: JDBC batch with 1,000 rows per portion. Option three: COPY of PostgreSQL.

In a test, option one needs 25 minutes, option two 3 minutes and option three 40 seconds. The team chooses option two: portions with their own transactions make it possible to continue after an error, and wrong rows can be named. Three minutes at night are enough. If it became 200 million, COPY into an intermediate table followed by a check would be the way.

## LIST Common mistakes
- Adding values to the SQL text. SQL injection. Parameters.
- Not closing the connection. The pool is empty after a while. try-with-resources.
- HTTP call within the transaction. Connections occupied. Before or after it.
- Increasing the pool to 200. The database becomes slower. Shorter use, measure.
- getLong with NULL. Silent 0. getObject.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What do you need for a query? | Connection, statement, result, closing |
| Working | Why a pool? | Establishing is expensive, limit |
| Advanced | How large should the pool be? | Cores of the database, sum of all instances |
| Architect | JPA or SQL? | Both, by task, same transaction |

## LIST Remember
- Values are always parameters.
- Always close, close gives back.
- Small pool, short use.
- Evaluate the number of changed rows.
- Set a fetch size for large results.
- NULL is not 0.

# Questions

## CODE_OUTPUT MEDIUM
A pool has 2 connections and a waiting time of 1 second. This simplified program imitates it with a semaphore. What does it print?
```java
import java.util.concurrent.*;

public class Main {
    static final Semaphore pool = new Semaphore(2);

    static String query(boolean close) throws InterruptedException {
        if (!pool.tryAcquire(100, TimeUnit.MILLISECONDS)) {
            return "timeout";
        }
        try {
            return "ok";
        } finally {
            if (close) pool.release();
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println(query(true) + " " + query(true) + " " + query(true));
        System.out.println(query(false) + " " + query(true) + " " + query(true));
        System.out.println(query(false) + " " + query(true) + " " + pool.availablePermits());
    }
}
```
ANSWER: It prints `ok ok ok`, `ok ok ok` and `ok timeout 0`. As long as every connection is returned, two are enough for any number of queries. The first forgotten one goes unnoticed, since a second is left. With the second forgotten one, the pool is empty for ever.
WHY: This is why a connection leak shows only after hours, and in a different place from where the mistake is. HikariCP names the culprit with `leakDetectionThreshold`: it logs the place at which a connection was taken that has not come back for too long.

## CODING HARD
Write a method that inserts a large number of rentals with JDBC: in batches of 1,000, everything in one transaction. In the event of an error, nothing must remain in the table.
ANSWER: Switch off `autoCommit`, collect with `addBatch` and send every 1,000 rows with `executeBatch`, and the rest at the end. `commit` only when all have worked, otherwise `rollback`.
WHY: Without batches, each row would be a trip across the network; with 1 millisecond each, 100,000 rows take 100 seconds. With PostgreSQL, `reWriteBatchedInserts=true` in the URL speeds it up further. For very large amounts, one transaction per portion is better, together with a mark of how far one has got.
EXAMPLE:
```java
record NewRental(long customerId, String bike) {}

static int insertAll(DataSource dataSource, Iterable<NewRental> rentals) throws SQLException {
    try (Connection connection = dataSource.getConnection()) {
        connection.setAutoCommit(false);
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO rental (customer_id, bike) VALUES (?, ?)")) {
            int count = 0;
            for (NewRental rental : rentals) {
                insert.setLong(1, rental.customerId());
                insert.setString(2, rental.bike());
                insert.addBatch();
                if (++count % 1_000 == 0) {
                    insert.executeBatch();
                }
            }
            insert.executeBatch();                     // the rest, may be empty
            connection.commit();
            return count;
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }
}
```

## SCENARIO HARD
At peak times, "Connection is not available, request timed out after 30000ms" appears. The database is only 15 percent busy. A colleague wants to raise the pool from 10 to 100. What do you examine?
ANSWER: If the database is hardly busy, the connections are not being used but only held. I look at the metrics of the pool: how many are active, how many are waiting, and above all how long a connection is held on average. If a query takes 5 milliseconds but the connection is held for 800, something else is happening in between: an HTTP call within `@Transactional`, waiting for a lock, or a slow calculation. In Spring, `open-in-view` is also a candidate, which can hold the connection up to the end of the response. In PostgreSQL, `pg_stat_activity` shows such connections as "idle in transaction". I would move foreign calls out of the transaction, switch off `open-in-view` and check with `leakDetectionThreshold` whether any are lost. In addition, I reduce the waiting time to 2 or 3 seconds, so that users get an answer. By Little's law, 10 connections at 20 milliseconds are enough for 500 transactions per second.
WHY: 100 connections per instance would perhaps hide the symptom, but with 8 instances they would exceed the limit of the database, and then nothing works at all. First shorten the use, then calculate the size.
