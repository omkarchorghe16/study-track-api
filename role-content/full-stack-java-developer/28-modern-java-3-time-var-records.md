# Topic: Modern Java (8 to 21)

# Subtopic: Date and Time API

# Lesson

## TEXT Big picture
"Delivery tomorrow before noon" sounds simple. But whose tomorrow, the sender's in Lisbon or the receiver's in Warsaw? And is a day always 24 hours long? The old classes Date and Calendar mixed all this up, could be changed by anybody and counted months from zero. The package java.time has a type of its own for each meaning. Whoever chooses the right type has solved most problems with time already. This lesson is about this choice, about storing and passing on times, and about calculations that go wrong twice a year.

## TEXT Level 1: Basics
There are two kinds of time. One is a point on the time line of the world: the moment when the scanner beeps. It is the same everywhere, only the clocks show something different. The other is what stands on a calendar or a clock on the wall: 24 December, 8:00. It only becomes a moment when you say where.

In the parcel service, scanning is a moment (Instant), a birthday a calendar day (LocalDate), and a delivery appointment a time at a place (ZonedDateTime).

## TABLE Key terms
| Type | Meaning | In the parcel service |
| Instant | Moment on the time line | Scanned at |
| LocalDate | Calendar day | Delivery day |
| LocalTime | Time on the wall clock | Shop opens at 8:00 |
| ZonedDateTime | Day, time and place | Appointment in Warsaw |
| Duration | Hours, minutes, seconds | Journey of 90 minutes |
| Period | Years, months, days | Storage for 14 days |
| ZoneId | Region with its rules | Europe/Warsaw |

## CODE First example
The same moment in two cities, and a calculation with calendar days. Each method returns a new object.
```java
public class Main {
    public static void main(String[] args) {
        Instant scanned = Instant.parse("2026-07-01T22:30:00Z");
        System.out.println(scanned.atZone(ZoneId.of("Europe/Lisbon")).toLocalDate());  // 2026-07-01
        System.out.println(scanned.atZone(ZoneId.of("Europe/Warsaw")).toLocalDate());  // 2026-07-02

        LocalDate day = LocalDate.of(2026, 1, 31);
        System.out.println(day.plusMonths(1));                                         // 2026-02-28
        System.out.println(ChronoUnit.DAYS.between(day, LocalDate.of(2026, 3, 1)));    // 29
    }
}
```

## STEPS Level 2: Working knowledge
Choosing the type:
1. Something has happened: Instant.
2. A day without a time: LocalDate.
3. An appointment in the future at a place: LocalDateTime together with the ZoneId.
4. How long: Duration for exact time, Period for calendar units.

Working with it:
5. Pass in a Clock instead of calling now() without a parameter. Tests can then set the time.
6. For the time range of a day, use from the start of the day until before the start of the next. Not until 23:59:59.
7. Compare with isBefore and isAfter.
8. Transfer in ISO 8601, for example 2026-07-01T22:30:00Z.
9. In PostgreSQL: Instant to timestamptz, LocalDate to date.
10. Create a DateTimeFormatter once as a constant. It can be used by several threads.

## DIAGRAM From the moment to the display
Scanner -> Instant : has happened
Instant -> Database : timestamptz
Instant -> ZonedDateTime : with the zone
ZonedDateTime -> LocalDate : day there
ZonedDateTime -> Text for the user : formatter
Appointment and zone -> Instant : shortly before

## TEXT Level 3: Advanced
Adding a day and adding 24 hours are different things. When the clocks are changed, a day has 23 or 25 hours. plusDays(1) keeps the time on the wall clock, plus(Duration.ofHours(24)) keeps the distance.

In spring, an hour does not exist. ZonedDateTime moves a time in the gap forward. In autumn, an hour exists twice, and the earlier one is chosen. withLaterOffsetAtOverlap takes the other.

The rules of a zone are political and change. If you store an appointment in two years as an Instant, it is an hour off if the country abolishes the clock change. So store the local time and the zone for the future, and an Instant for the past.

An offset such as +02:00 is not a zone. It does not know that +01:00 applies in winter. Use names such as Europe/Berlin.

plusMonths at the end of a month is not reversible: 31 January plus one month minus one month is 28 January. For monthly dates, always calculate from the start date, not from the previous one.

In a formatter, yyyy is the year of an era and uuuu the year. The dangerous one is YYYY: the year of the week. On 29 December 2025 it already shows 2026.

An Instant can have nanoseconds, PostgreSQL stores microseconds. A comparison after reading back can therefore fail in a test.

## CODE Production example
Delivery promise: ordered before the closing time of the depot means today, and the parcel arrives on the next working day. The clock comes from outside, and the zone belongs to the depot.
```java
record Depot(ZoneId zone, LocalTime closing, Set<LocalDate> holidays) {}

class DeliveryPromise {
    private final Clock clock;

    DeliveryPromise(Clock clock) { this.clock = clock; }

    LocalDate deliveryDay(Depot depot) {
        ZonedDateTime now = clock.instant().atZone(depot.zone());
        LocalDate shipping = now.toLocalTime().isBefore(depot.closing())
                ? now.toLocalDate()
                : now.toLocalDate().plusDays(1);
        return nextWorkingDay(nextWorkingDay(shipping, depot).plusDays(1), depot);
    }

    private LocalDate nextWorkingDay(LocalDate day, Depot depot) {
        LocalDate result = day;
        while (result.getDayOfWeek() == DayOfWeek.SATURDAY
                || result.getDayOfWeek() == DayOfWeek.SUNDAY
                || depot.holidays().contains(result)) {
            result = result.plusDays(1);
        }
        return result;
    }

    static boolean isOnDay(Instant moment, LocalDate day, ZoneId zone) {
        Instant from = day.atStartOfDay(zone).toInstant();
        Instant to = day.plusDays(1).atStartOfDay(zone).toInstant();
        return !moment.isBefore(from) && moment.isBefore(to);
    }
}
```

## TABLE This or that
| Question | Type | Not |
| When was it scanned? | Instant | LocalDateTime |
| When is the birthday? | LocalDate | Instant |
| Appointment next year? | LocalDateTime and ZoneId | Instant |
| How long did it take? | Duration, System.nanoTime | Difference of wall times |
| How long is it stored? | Period | Duration of 30 days |

## TEXT Level 4: Architect
Set three rules for the whole system. Moments are stored and transferred in UTC. Conversion into a zone happens at the edge, when displaying. Each zone is explicit; the default zone of the server is never used. A lint rule can forbid now() without a parameter.

State in each API what a field means: moment, day or local time. "date" as a name is not enough. deliveredAt for moments and deliveryDay for days is a good convention.

Data for time zones is part of the JDK. If a country changes its rules, updates are needed, including databases and browsers. This is a reason for regular updates that is seldom mentioned.

## TEXT A design decision
Customers book deliveries weeks in advance, for example "3 November, 14 to 16 o'clock". Option one: two Instants. Option two: day, start, end and the zone of the depot. Option three: a text.

The team chooses option two. The promise is made in local time and must stay so if the rules change. For the reminders, a job calculates the Instant one day before.

## LIST Common mistakes
- LocalDateTime for moments. Nobody knows which zone. Instant.
- now() everywhere. Not testable, default zone. Clock.
- End of the day as 23:59:59. The last second is missing. Until before the next day.
- YYYY in the format. Wrong year around New Year. uuuu.
- Adding 24 hours for "tomorrow". Wrong twice a year. plusDays.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Instant or LocalDateTime? | Moment, wall clock without a place |
| Working | Period or Duration? | Calendar, exact time |
| Advanced | What happens when the clocks change? | Gap, overlap, 23 or 25 hours |
| Architect | How do you store future appointments? | Local time and zone |

## LIST Remember
- One type per meaning.
- The past as an Instant, the future with a zone.
- Pass in the Clock.
- A day does not always have 24 hours.
- Ranges from the start until before the end.

# Questions

## THEORY MEDIUM
What is the difference between `Period` and `Duration`? What does `ZonedDateTime` return for `plusDays(1)` and for `plus(Duration.ofHours(24))` on the night when the clocks are changed?
ANSWER: `Period` counts in years, months and days of the calendar, `Duration` in seconds and nanoseconds. `plusDays(1)` keeps the time of day: 12:00 becomes 12:00 on the next day, even if only 23 hours have passed. `plus(Duration.ofHours(24))` keeps the distance: in spring this becomes 13:00, in autumn 11:00.
WHY: Both are right, but for different questions. "The same time tomorrow" is a matter of the calendar, "24 hours after taking the medicine" one of the distance. `LocalDateTime` knows no zone and would give 12:00 in both cases.

## THEORY HARD
Why should an appointment in one year not be stored as an `Instant`, but a completed payment should?
ANSWER: The payment has happened; its moment never changes, whatever is decided about time zones later. The appointment, however, was agreed in local time, for example 9:00 in Warsaw. The conversion into an `Instant` uses the rules known today. If the country changes its offset or abolishes the clock change, the stored moment then corresponds to 8:00 or 10:00. So store `LocalDateTime` and `ZoneId`, and calculate the `Instant` only shortly before.
WHY: "Always store UTC" is a good rule for the past and a wrong one for the future. For searching, an additional column with the calculated `Instant` can help, but it must be calculated again after an update of the time zone data.

## CODE_OUTPUT MEDIUM
What is printed?
```java
import java.time.*;

public class Main {
    public static void main(String[] args) {
        LocalDate day = LocalDate.of(2026, 1, 31);
        day.plusDays(1);
        System.out.println(day);
        System.out.println(day.plusMonths(1).plusMonths(1));
        System.out.println(day.plusMonths(2));
        System.out.println(Period.between(LocalDate.of(2026, 1, 31), LocalDate.of(2026, 3, 1)));
    }
}
```
ANSWER: `2026-01-31`, `2026-03-28`, `2026-03-31` and `P1M1D`. The second line changes nothing, as the result is not used. Going month by month passes 28 February and stays at the 28th. Two months at once give the 31st. The period is one month (until 28 February) and one day.
WHY: For monthly payments, calculate from the start date with `start.plusMonths(n)`, not from the previous date. Otherwise the 31st becomes the 28th for ever after February.

## CODING MEDIUM
Write a method that checks whether a voucher is valid today. It is valid up to and including a certain day in the time zone of the shop. The method must be testable for any time.
ANSWER: The class receives a `Clock`. The moment is converted into the zone of the shop, and only the days are compared. "Up to and including" means: today is not after the last day.
WHY: `LocalDate.now()` would use the zone of the server. With a server in UTC and a shop in New York, a voucher would expire in the evening, several hours too early. In a test, `Clock.fixed` provides any moment.
EXAMPLE:
```java
record Voucher(String code, LocalDate lastDay) {}

class VoucherCheck {
    private final Clock clock;
    private final ZoneId shopZone;

    VoucherCheck(Clock clock, ZoneId shopZone) {
        this.clock = clock;
        this.shopZone = shopZone;
    }

    boolean isValid(Voucher voucher) {
        LocalDate today = LocalDate.ofInstant(clock.instant(), shopZone);
        return !today.isAfter(voucher.lastDay());
    }
}
```

## MULTIPLE_CHOICE HARD
An invoice from Monday, 29 December 2025, is to show the date as text. Which format delivers a wrong year?
OPTIONS:
( ) `dd.MM.uuuu`
( ) `dd.MM.yyyy`
(*) `dd.MM.YYYY`
( ) `yyyy-MM-dd`
ANSWER: `YYYY` is the year to which the week belongs. The week of 29 December 2025 already counts as the first of 2026, so the output is 29.12.2026.
WHY: For more than 360 days of the year, `YYYY` gives the right result, so tests do not notice it. `uuuu` and `yyyy` differ only for years before our era and with strict checking when reading. A test with 29 to 31 December finds this mistake.

# Subtopic: Default and static interface methods

# Lesson

## TEXT Big picture
Until Java 7, an interface was frozen as soon as it was published. A new method would have broken each class that implemented it. For streams, Collection needed the method stream(), and thousands of foreign classes implemented Collection. The solution were default methods: methods with a body in the interface, which are inherited. Since then, interfaces can grow. Static methods came along for matching helpers, and since Java 9 private ones for shared code. This lesson shows what they are intended for and why they are no replacement for a base class.

## TEXT Level 1: Basics
Think of a job description for couriers: "delivers parcels, takes signatures". Now a new line is added: "reports the end of the shift, normally by text message". Whoever does nothing special does it by text message. Whoever wants to can phone instead. Nobody has to sign a new contract.

The line with "normally" is a default method.

## TABLE Key terms
| Kind | Has a body | Is inherited | Example |
| Abstract method | No | Must be written | price() |
| Default method | Yes | Yes, can be replaced | isFree() |
| Static method | Yes | No, call by the interface | List.of |
| Private method | Yes | No, only a helper | check() |
| Constant | Value | Yes | MAX |

## CODE First example
Two implementations: one is content with the default, the other replaces it.
```java
public class Main {
    interface Courier {
        String name();

        default String report() { return name() + ": text message"; }

        static Courier named(String name) { return () -> name; }
    }

    record PhoneCourier(String name) implements Courier {
        @Override public String report() { return name + ": call"; }
    }

    public static void main(String[] args) {
        System.out.println(Courier.named("Ada").report());        // Ada: text message
        System.out.println(new PhoneCourier("Bob").report());     // Bob: call
    }
}
```

## STEPS Level 2: Working knowledge
Which method wins:
1. A method in the class or a base class beats each default.
2. Otherwise, the more specific interface wins: if B extends A, the default from B is valid.
3. If two independent interfaces have the same default, the compiler demands a decision.
4. Then write the method yourself and choose with A.super.method().

What they are good for:
5. Extend a published interface without breaking anybody.
6. Convenience on top of the abstract methods, such as isEmpty from size.
7. Combining, such as Comparator.reversed.
8. Static methods for creating, such as Path.of.

What they cannot do:
9. No fields for each object. Only what the other methods deliver.
10. No replacement for equals, hashCode and toString. The compiler refuses this.

## DIAGRAM Which method is called
Call report -> Class has it : first look
Class has it -> Use the class : yes
Class has it -> One default : no
One default -> Use the default : yes
One default -> More specific one : several
More specific one -> Use that one : exists
More specific one -> Compiler error : no

## TEXT Level 3: Advanced
A class always wins, even with an abstract method. If a base class declares report() as abstract, the default of the interface is not used, and the subclass has to write it.

A new default method can still break something. If a class already has a method with the same name and parameters but a different return type, it no longer compiles. If it has the same signature with a different meaning, it silently replaces the default, and the library calls foreign code.

Two libraries can add the same default independently. A class that implements both interfaces then breaks when compiling, and if it is not compiled again, there is an IncompatibleClassChangeError with the call.

A default method that throws an UnsupportedOperationException is a sign of a wrong division. Callers must then try out what works. Iterator.remove is the well-known example.

Static methods of interfaces are not inherited: Courier.named works, PhoneCourier.named does not. This differs from static methods in classes.

A default method should document how it works if implementers must know: which other methods it calls and whether it is safe with several threads. The JDK uses the paragraph "Implementation Requirements" for it.

## CODE Production example
An interface for tracking grows by a method for many numbers. The default works for all old implementations, one by one. Whoever can do it faster replaces it.
```java
record Status(String parcel, String text) {}

interface Tracking {
    Optional<Status> find(String parcel);

    /** The default asks one by one. Override it if the source can answer many at once. */
    default Map<String, Status> findAll(Collection<String> parcels) {
        Map<String, Status> result = new LinkedHashMap<>();
        for (String parcel : checked(parcels)) {
            find(parcel).ifPresent(status -> result.put(parcel, status));
        }
        return result;
    }

    private static Collection<String> checked(Collection<String> parcels) {
        if (parcels.size() > 1_000) throw new IllegalArgumentException("at most 1000");
        return parcels;
    }

    static Tracking of(Map<String, Status> known) {
        Map<String, Status> copy = Map.copyOf(known);
        return parcel -> Optional.ofNullable(copy.get(parcel));
    }
}

class PartnerTracking implements Tracking {
    @Override public Optional<Status> find(String parcel) {
        return Optional.ofNullable(findAll(List.of(parcel)).get(parcel));
    }

    @Override public Map<String, Status> findAll(Collection<String> parcels) {
        // one request for all numbers would go here
        Map<String, Status> result = new LinkedHashMap<>();
        parcels.forEach(parcel -> result.put(parcel, new Status(parcel, "on the way")));
        return result;
    }
}
```

## TABLE This or that
| Need | Interface with default | Abstract class |
| Several at once | Yes | Only one |
| Own state | No | Yes |
| Constructor, protected | No | Yes |
| Can be a lambda | Yes, with one abstract method | No |
| Choose when | Ability, contract | Shared state and process |

## TEXT Level 4: Architect
Default methods are a tool for evolution. In a new interface, ask whether the method belongs to the contract at all. Each further one is a promise. If it can be calculated from the others, a static helper outside is often better: nobody can replace it wrongly.

The default for a new method must be right for all, even for implementations you do not know. If it is only right for most, it is better to add a second interface and check for it, or to publish a new version.

Within one application, where you can change all implementations, you do not need a default for evolution. Add an abstract method, and the compiler shows you all places.

## TEXT A design decision
A published interface PaymentProvider needs refunds. Only half of the providers support them. Option one: a default that throws an exception. Option two: a second interface RefundProvider. Option three: a default that returns "not supported" as a result.

The team chooses option two. Whoever offers refunds implements both, and the compiler prevents a refund with the wrong provider. Option one moves the error to production.

## LIST Common mistakes
- Default with UnsupportedOperationException. Errors only at runtime. Second interface.
- Imitating state with a static map. Memory leak. Abstract class or a field.
- Default for your own application only. Nobody notices missing places. Abstract method.
- Not documenting what the default calls. Endless recursion when replacing. State it.
- Constants interface that classes implement. Names flow in everywhere. Class or enum.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why do they exist? | Extending interfaces compatibly |
| Working | What about two equal defaults? | Write it yourself, A.super |
| Advanced | Can a new default break something? | Name clash, other return type |
| Architect | Default or second interface? | Right for all, or only for some |

## LIST Remember
- Interfaces may grow.
- The class wins, then the more specific one.
- No state in the interface.
- A default must be right for all.
- Static ones are called by the interface.

# Questions

## THEORY EASY
Why were default methods introduced in Java 8? Name an example from the JDK.
ANSWER: They make it possible to extend published interfaces without breaking existing implementations. The occasion were the streams: `Collection` needed the method `stream()`, and countless foreign classes implemented `Collection`. An abstract method would have broken all of them. Other examples are `List.sort`, `Map.getOrDefault` and `Iterable.forEach`.
WHY: They were not introduced to imitate multiple inheritance of classes. As an interface has no fields per object, state is not inherited, and the most difficult problems of multiple inheritance do not arise.

## THEORY MEDIUM
Can an interface define `equals`, `hashCode` or `toString` as a default method? Give the reason.
ANSWER: No, the compiler reports an error. Each class inherits these methods from `Object`, and a method from a class always wins against a default. So the default would never be called. In addition, `equals` and `hashCode` nearly always depend on the state, which an interface does not have.
WHY: The rule "the class wins" makes the behaviour predictable. If you need a common text for all implementations, use a default method with a name of its own, for example `describe()`.

## MULTIPLE_CHOICE HARD
What applies to this code?
```java
interface Printer { default String start() { return "printer"; } }
interface Scanner { default String start() { return "scanner"; } }
class Device implements Printer, Scanner { }
```
OPTIONS:
( ) `new Device().start()` returns "printer", as it is named first
(*) `Device` does not compile until it overrides `start()`
( ) It compiles, but the call throws an `IncompatibleClassChangeError`
( ) `new Device().start()` returns "scanner", as the last one wins
ANSWER: Both interfaces are independent, so none is more specific. The compiler demands a decision: `Device` must override `start()`, for example with `return Printer.super.start();`.
WHY: The order after `implements` never matters. If `Scanner` extended `Printer`, its default would be the more specific one, and the code would compile. The error at runtime only occurs if a default is added later and `Device` is not compiled again.

## CODE_OUTPUT HARD
What is printed?
```java
public class Main {
    interface Named { default String name() { return "Named"; } }
    interface Special extends Named { default String name() { return "Special"; } }
    static class Base implements Named { }
    static class Own implements Named { public String name() { return "Own"; } }
    static class A extends Base implements Special { }
    static class B extends Own implements Special { }

    public static void main(String[] args) {
        System.out.println(new Base().name());
        System.out.println(new A().name());
        System.out.println(new B().name());
    }
}
```
ANSWER: `Named`, `Special`, `Own`. `Base` has no method of its own, so the default applies. For `A`, there are two defaults, and `Special` is more specific, since it extends `Named`. `B` inherits a real method from the class `Own`, and this wins against each default.
WHY: `A` and `B` look alike, but the difference is whether the base class has written the method itself. `Base` only inherits it from the interface, which does not count as a method of the class.

## CODING MEDIUM
Write an interface `Shape` with the abstract method `area()`. Add: a method `isLargerThan(Shape other)`, a method for creating a square from the length of a side, and a check that refuses negative lengths and is not visible from outside.
ANSWER: The comparison is a default method, as it follows from `area()`. The creation is a static method. The check is a private static method (since Java 9), visible only within the interface.
WHY: As only one method is abstract, `Shape` remains a functional interface, and the square can be returned as a lambda. For `equals` or a readable `toString`, a record would be better.
EXAMPLE:
```java
interface Shape {
    double area();

    default boolean isLargerThan(Shape other) {
        return area() > other.area();
    }

    static Shape square(double side) {
        double checked = requirePositive(side);
        return () -> checked * checked;
    }

    private static double requirePositive(double length) {
        if (!(length > 0)) throw new IllegalArgumentException("length: " + length);
        return length;
    }
}
```

## SCENARIO HARD
Your company publishes a library. In version 2.4, the interface `Exporter` got a default method `close()` that does nothing. After the update, two teams report problems: one class no longer compiles, and in another, a connection is suddenly closed in the middle of the work. Explain both, and suggest how to proceed.
ANSWER: Both classes already had a method named `close()`.
- The first has a different return type, for example `boolean close()`. This contradicts the interface, so it does not compile.
- The second has exactly the same signature. Its method now replaces the default without anybody having wanted it, and the library calls it after each export, although the class still needs the connection.
Measures:
- Immediately: version 2.4.1 without this call, or with a name that is hardly used, such as `exportFinished()`.
- In the long run: a separate interface `CloseableExporter`, which one implements intentionally.
- Test new versions against the most important users before publishing, and describe new default methods in the notes as a possible break.
WHY: Default methods are compatible in most cases but not in all. The more general the name, the higher the risk of meeting an existing method. The compiler only reports the harmless one of the two cases.

# Subtopic: var and local type inference

# Lesson

## TEXT Big picture
Map<String, List<Parcel>> parcelsByCity = new HashMap<String, List<Parcel>>() says the same thing twice. With var, the compiler takes the type from the right side, and the line becomes short. Nothing changes at runtime: Java remains strictly typed, the type is simply not written down. The question is therefore not what var can do but what it does to the reader. In a good place, it moves the names into the foreground. In a bad one, it hides exactly the information that one needs. This lesson gives rules for this and shows the few cases in which var gives a different type than expected.

## TEXT Level 1: Basics
Think of a parcel with a transparent side. If you can see what is in it, no label is needed. If the parcel is closed, you want a label.

var parcel = new Parcel("Bonn") is transparent. var result = service.process() is closed: only whoever knows process() knows what arrives.

## TABLE Key terms
| Term | Meaning | Example |
| Inference | Compiler works out the type | From the right side |
| Initializer | The right side, must exist | = new ArrayList<>() |
| Static type | Fixed when compiling | Never changes |
| Diamond | Type parameters are inferred | new HashMap<>() |
| Reserved type name | var is not a keyword | A variable may be named var |

## CODE First example
The type is fixed from the first line. The comments show what the compiler has inferred.
```java
public class Main {
    record Parcel(String city, int grams) {}

    public static void main(String[] args) {
        var parcels = List.of(new Parcel("Bonn", 900), new Parcel("Ulm", 200)); // List<Parcel>
        var total = 0L;                                                         // long
        for (var parcel : parcels) {                                            // Parcel
            total += parcel.grams();
        }
        System.out.println(total);                                              // 1100
        // total = "many";     does not compile: total is a long
    }
}
```

## STEPS Level 2: Working knowledge
Where var is allowed:
1. Local variables with a value on the right.
2. Loops: for (var parcel : parcels).
3. try with resources.
4. Parameters of a lambda, if all have it. Useful for annotations.
5. In record patterns, such as Box(var city, var grams).

Where it helps:
6. The type stands on the right: a constructor or a factory method such as Path.of.
7. Long generic types, for example entries of a map.
8. Intermediate results with a good name.

Where it harms:
9. A method whose name does not reveal the type.
10. Numbers, if the type matters: var price = 5 is an int, not a long.
11. The diamond without a type: var list = new ArrayList<>() is a list of Object.

## DIAGRAM Should it be var
Local variable -> Type visible right : check
Type visible right -> Use var : yes
Type visible right -> Name is enough : no
Name is enough -> Use var : yes
Name is enough -> Write the type : no

## TEXT Level 3: Advanced
var takes the exact type, not the general one. var list = new ArrayList<Parcel>() is an ArrayList, not a List. Within a method, this rarely matters. But reassigning List.of(...) does not compile.

With a ternary operator of two different types, a type arises that you cannot write down: var x = flag ? 1 : "a" is something that is a number or text and is comparable. Such types appear in error messages and confuse.

An anonymous class with var keeps its own members: var counter = new Object() { int hits; } allows counter.hits. Without var this would not be possible. It is a curiosity rather than a recommendation; a local record is clearer.

Captured wildcards: with var element = list.get(0) for a List<? extends Number>, you get a type that can be read as Number.

var x = null, var x = { 1, 2 } and var f = () -> 1 do not compile, as the right side has no type of its own.

A change of the return type of a method now affects all places with var, without a change there. This is sometimes an advantage and sometimes a danger: if int becomes long or List becomes Set, the code may still compile and behave differently.

## CODE Production example
var for what is visible or has a good name, and written types where the reader needs them.
```java
record Parcel(String city, int grams) {}

class LoadPlan {
    static Map<String, Integer> read(Path file) throws IOException {
        var gramsPerCity = new TreeMap<String, Integer>();             // visible on the right
        try (var reader = Files.newBufferedReader(file)) {             // name says enough
            String line;                                               // no value yet: written
            while ((line = reader.readLine()) != null) {
                Optional<Parcel> parcel = parse(line);                 // Optional matters here
                parcel.ifPresent(p -> gramsPerCity.merge(p.city(), p.grams(), Integer::sum));
            }
        }
        return gramsPerCity;
    }

    static Optional<Parcel> parse(String line) {
        var parts = line.split(";");
        return parts.length == 2
                ? Optional.of(new Parcel(parts[0], Integer.parseInt(parts[1])))
                : Optional.empty();
    }

    static String heaviest(Map<String, Integer> gramsPerCity) {
        var best = "";
        long maximum = -1;                                             // long on purpose
        for (var entry : gramsPerCity.entrySet()) {
            if (entry.getValue() > maximum) {
                maximum = entry.getValue();
                best = entry.getKey();
            }
        }
        return best;
    }
}
```

## TABLE This or that
| Line | var | Reason |
| new Parcel("Bonn", 900) | Yes | Type is on the right |
| entry in entrySet | Yes | Long type, clear name |
| service.process() | No | Nobody knows the result |
| 0 for a sum | No | int or long matters |
| new ArrayList<>() | No | Becomes a list of Object |

## TEXT Level 4: Architect
Agree on one sentence in the team, for example: "var if the type is clear from the line". Discussions about each single use cost more than they bring. The guidelines by the JDK developers say the same: the name and the reader decide, not the length.

Consider where code is read. In the editor, a click shows the type. In a review on a website or in a log of changes, it does not. Whoever reviews a lot there benefits from more written types.

Fields, parameters and return types are the contract of a class. That var is not allowed there is intentional: a contract should not depend on what happens to stand on the right.

## TEXT A design decision
A team introduces var. Option one: forbid it. Option two: use it wherever it is possible. Option three: allow it if the type is visible or obvious from the name.

It chooses option three and enters two examples of each into its guidelines. Option two would be simplest to check automatically, but makes calls of unknown methods hard to read. Existing code is not converted, as this would hide real changes in the history.

## LIST Common mistakes
- var with a diamond. List of Object. State the type on the right.
- var with meaningless names. Neither name nor type helps. Better name.
- var for numbers in calculations. int instead of long. Write the type.
- Thinking the type may change. It is fixed. Java is not JavaScript.
- Converting everything in one go. Noise in the history. Only when touching it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Is var dynamic typing? | No, fixed when compiling |
| Working | Where is it forbidden? | Fields, parameters, return types |
| Advanced | What is the type with a diamond? | ArrayList of Object |
| Architect | Which rule do you give a team? | Type visible or name clear |

## LIST Remember
- The compiler knows the type, the reader should too.
- Only for local variables with a value.
- The exact type, not the interface.
- Never together with an empty diamond.
- Good names become more important.

# Subtopic: Records

# Lesson

## TEXT Big picture
A class for an address needed fields, a constructor, getters, equals, hashCode and toString: 50 lines, of which three carried information. And if a field was added, equals was often forgotten. A record states only what the data consists of, and the compiler provides the rest consistently. More important than the saved typing is the statement: this is a value. It does not change, two with the same content are equal, and nothing is hidden. This lesson shows where records fit, how they check their content, and where their limits lie, above all with lists and with JPA.

## TEXT Level 1: Basics
Think of a coin and a person. Two coins of two euros are interchangeable; only the value counts. Two people with the same name are still two people. For the coin, use a record, for the person, a class with an identity.

In the parcel service, an address, an amount of money and a status message are values. A parcel with its history over several days has an identity.

## TABLE Key terms
| Term | Meaning | Example |
| Component | Part of the data | String city |
| Accessor | Method for reading | city(), not getCity() |
| Canonical constructor | Takes all components | new Address(a, b) |
| Compact constructor | Only checks and adapts | public Address { } |
| Value | Equal if the content is equal | Money |
| Shallow immutability | Reference fixed, content not | List in a record |

## CODE First example
One line gives a complete class. Equality is determined by the content.
```java
public class Main {
    record Address(String street, String city) {}

    public static void main(String[] args) {
        var a = new Address("Mill Lane 3", "Bonn");
        var b = new Address("Mill Lane 3", "Bonn");
        System.out.println(a);                    // Address[street=Mill Lane 3, city=Bonn]
        System.out.println(a.equals(b));          // true
        System.out.println(a.city());             // Bonn
        System.out.println(Set.of(a).contains(b)); // true
    }
}
```

## STEPS Level 2: Working knowledge
What to do with it:
1. Check in the compact constructor. Whoever has the object can rely on it.
2. Adapt there too: city = city.strip(). Assign to the parameter, not to this.city.
3. Copy lists: items = List.copyOf(items). Then nobody can change them from outside.
4. Add methods that calculate from the components.
5. For changes, write methods such as withCity, which return a new record.
6. A second constructor or a static method for default values.

Where to use it:
7. Requests and answers of an API. Jackson supports it directly.
8. Keys in maps and for grouping.
9. Several return values of a method.
10. Local records within a method for intermediate steps.
11. Configuration with @ConfigurationProperties.

## DIAGRAM How a record is created
Caller -> Compact constructor : raw values
Compact constructor -> Exception : not valid
Compact constructor -> Fields : checked and copied
Fields -> Accessors : read only
Fields -> equals and hashCode : all components
Fields -> Pattern matching : taken apart

## TEXT Level 3: Advanced
A record is final and extends no class, but it can implement interfaces. Additional fields per object are not allowed: everything it knows stands in the header. This is exactly what makes it predictable.

Arrays do not fit. equals compares the references of an array, so two records with the same content are not equal, and the array can be changed from outside. Use a list.

float and double are compared with compare, so NaN is equal to NaN, and 0.0 and -0.0 are different. BigDecimal considers 1.0 and 1.00 unequal. If this matters, normalise in the constructor.

toString shows all components. A record with a password or an IBAN ends up in the log with it. Override toString in this case.

As a JPA entity it is not suitable: Hibernate needs a constructor without parameters and changeable fields. For embedded values and for projections it fits well.

A new component changes the constructor. All calls with new break, as does each pattern that takes the record apart. In a public library, this is a break. Within an application, the compiler shows all the places.

Serialization always goes through the constructor. So checks also apply to data from outside, unlike with normal classes.

## CODE Production example
An order as a request: checked, copied and with a readable error. The amount of money is a record of its own, so that nobody adds cents and euros or two currencies.
```java
record Money(long cents, String currency) {
    Money {
        Objects.requireNonNull(currency, "currency");
        if (currency.length() != 3) throw new IllegalArgumentException("currency: " + currency);
    }

    Money plus(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException(currency + " and " + other.currency);
        }
        return new Money(Math.addExact(cents, other.cents), currency);
    }
}

record Item(String text, Money price) {}

record Order(String customer, List<Item> items) {
    Order {
        if (customer == null || customer.isBlank()) {
            throw new IllegalArgumentException("customer is missing");
        }
        customer = customer.strip();
        items = List.copyOf(items);             // own copy, no null inside
        if (items.isEmpty()) throw new IllegalArgumentException("no items");
    }

    Money total() {
        return items.stream().map(Item::price).reduce(Money::plus).orElseThrow();
    }

    Order withItem(Item item) {
        var more = new ArrayList<>(items);
        more.add(item);
        return new Order(customer, more);
    }
}
```

## TABLE This or that
| Kind | Choose when | Example |
| Record | Value, does not change | Address, Money |
| Class | Identity, state changes | Parcel with a history |
| JPA entity | Stored in the database | Customer |
| Enum | Fixed, known values | Status |
| Lombok @Value | Old Java version, builder needed | Before Java 16 |

## TEXT Level 4: Architect
Records encourage small types: CustomerId instead of long, Money instead of BigDecimal. This prevents mix-ups that no test finds, for example a customer number in place of an order number. The price is conversion at the edges. Use it for terms that are often confused, not for each field.

At an API, records as DTOs separate the outside from the inside. The entity can change without the JSON changing. It is tempting to use one record for everything; but reading, creating and changing usually need different fields.

With more than about eight components, calls become unreadable, because Java has no named parameters. Then divide the record into parts or offer a builder.

## TEXT A design decision
Orders are stored with JPA and delivered as JSON. Option one: return the entity. Option two: a record as a DTO and a mapping by hand. Option three: a record filled directly by the query.

The team chooses option three for reading and option two for writing. Option one would publish each internal field and trigger lazy queries while creating the JSON.

## LIST Common mistakes
- List without a copy. Changes from outside. List.copyOf.
- Array as a component. equals fails. List.
- Records as entities. Hibernate cannot do it. Class.
- Secret values. They appear in the log. Override toString.
- Twelve components. Mixed-up parameters. Divide it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does the compiler generate? | Constructor, accessors, equals, hashCode, toString |
| Working | What is a compact constructor for? | Check, normalise, copy |
| Advanced | Is a record really unchangeable? | Only the references, not lists inside |
| Architect | Where do records not fit? | Entities, identity, many fields |

## LIST Remember
- A record is a value.
- Check in the constructor.
- Copy lists.
- Not for entities.
- Small types prevent mix-ups.
