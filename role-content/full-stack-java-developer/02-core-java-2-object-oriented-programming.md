# Topic: Core Java

# Subtopic: Object-oriented programming

# Lesson

## TEXT Big picture
Object-oriented programming puts data and the code that works with it into one unit, the object. Before, data lay in open tables, and any of a hundred functions could change it. When a value was wrong, nobody knew who had done it. In Java, nearly everything is built from classes, so this way of thinking runs through the libraries, Spring and every interview. The aim is not to have as many classes as possible, but that a change stays in one place.

## TEXT Level 1: Basics
Think of a coffee machine. It has buttons on the outside and pipes inside. You press "espresso" and do not need to know anything about pressure. The manufacturer can replace the pump, and the button stays.

A class is the construction plan, an object is the machine on the table. Our example is a bike rental with bikes, rentals and tariffs.

## TABLE Key terms
| Term | Meaning | In the bike rental |
| Class and object | Plan, and thing built from it | Bike, the bike B-17 |
| Encapsulation | Inside is protected | Nobody sets the state directly |
| Inheritance | A class builds on another | CargoBike is a Bike |
| Polymorphism | Same call, different behaviour | tariff.price(minutes) |
| Abstraction | Only the important things are visible | Interface Lock |
| Composition | An object uses others | Rental has a Tariff |

## STEPS Level 2: Working knowledge
From a requirement to classes:
1. Collect the nouns and verbs of the business: bike, rental, start, end.
2. Give each class one clear task and a name everyone understands.
3. Put the rule where the data is: the rental itself knows how it ends.
4. Make fields private, and only offer methods that make sense in the business.
5. Check in the constructor, so that no invalid object can arise.
6. Combine objects; use inheritance only for a true "is a".
7. Where behaviour varies, use an interface with several classes.
8. Use records for pure data.

## DIAGRAM Objects working together
Rental service -> Rental : starts, ends
Rental -> Bike : belongs to
Rental -> Tariff : asks for price
PerMinute -> Tariff : implements
DayPass -> Tariff : implements
Bike -> Lock : opens
BluetoothLock -> Lock : implements

## TEXT Level 3: Advanced
The four terms work together. Encapsulation makes it possible to change the inside. Abstraction decides what is visible at all. Polymorphism allows exchanging a part without touching the caller. Inheritance shares code, but it also binds the two classes most strongly of all.

The SOLID principles are good questions rather than laws. Does the class have one reason to change? Can a new kind be added without touching old code? Can every subclass stand in for its parent? Is the interface small? Does the important code depend on details?

Modern Java mixes styles. Records, sealed types and pattern matching allow keeping data and operations apart, which is often clearer for data that only passes through. Objects with behaviour are strong where rules protect a state.

## CODE Production example
A rental that protects its own rules. It is better than a class with setters: a rental that has ended twice, or before its start, cannot exist.
```java
interface Tariff {
    long price(Duration duration);
}

final class Rental {
    private final long bikeId;
    private final Instant startedAt;
    private final Tariff tariff;
    private Instant endedAt;                    // null while it is running

    Rental(long bikeId, Instant startedAt, Tariff tariff) {
        this.bikeId = bikeId;
        this.startedAt = Objects.requireNonNull(startedAt);
        this.tariff = Objects.requireNonNull(tariff);
    }

    long end(Instant now) {
        if (endedAt != null) {
            throw new IllegalStateException("rental of bike " + bikeId + " has already ended");
        }
        if (now.isBefore(startedAt)) {
            throw new IllegalArgumentException("end is before start");
        }
        endedAt = now;
        return tariff.price(Duration.between(startedAt, now));
    }

    boolean isRunning() {
        return endedAt == null;
    }
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| What is an object, and how do two compare? | Classes and objects |
| How does a valid object arise? | Constructors and initialization blocks |
| May I extend this class? | Inheritance and super |
| Which method is called? | Polymorphism: overloading and overriding |
| Who may see what? | Encapsulation and access modifiers |
| Interface or abstract class? | Abstraction: abstract classes and interfaces |
| What belongs to the class and what to the object? | static, final and this |
| Where do I put a small helper class? | Inner, nested and anonymous classes |

## TEXT Level 4: Architect
The same ideas apply on a large scale. A module or service is a big object: private data, a small interface, no foreign hands in the database. If two services share tables, encapsulation is broken, just as with public fields.

In many projects, objects are only data containers and all rules are in service classes. For simple applications with input and storage this is fine. If the rules grow, they are repeated in several services, and moving them into the objects pays off.

Judge a design by a real change: how many files must be touched for a new tariff? One is good, eleven is a finding.

## TEXT A design decision
A team models electric bikes, cargo bikes and electric cargo bikes. Option one: a class hierarchy. Option two: one class Bike with properties such as motor and load. Option three: a class per combination.

The team chooses option two: a bike has a motor and has a load area. The types differ only in data. With the hierarchy, the electric cargo bike would have had two parents. If the types behaved very differently, such as in how they are unlocked, there would be an interface for this behaviour.

## LIST Common mistakes
- A setter for each field. Rules are everywhere. Offer actions instead.
- Inheritance only to share code. The classes stick together. Composition.
- A class called Manager with 3,000 lines. Nobody understands it. Divide by tasks.
- An interface for each class. Much paper, no use. Only where something varies.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What are the four pillars? | Each with an example of your own |
| Working | How do you find classes? | Tasks, rules with the data |
| Advanced | Why prefer composition? | Weaker binding, exchangeable |
| Architect | When is a model with behaviour worthwhile? | Rules that grow, repeated logic |

## LIST Remember
- Data and rules belong together.
- Small on the outside, free on the inside.
- An invalid object must not arise.
- "Has a" before "is a".
- Judge a design by the next change.

# Subtopic: Object-oriented programming › Classes and objects

# Lesson

## TEXT Big picture
A class describes what objects of one kind know and can do. An object is one concrete example with its own values. Before classes, one passed around loose values: a number, a name, a time, always in the right order. If a value was added, all functions had to be changed. The class gives this bundle a name, a type that the compiler checks, and a place for its rules.

## TEXT Level 1: Basics
Think of a cookie cutter and cookies. The cutter gives the form, and each cookie can be decorated differently. If you eat one, the others remain.

A variable does not contain the cookie but a note with the place where it lies. If you copy the note, there are two notes and still one cookie. Our example: bikes in a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Field | Value that each object has | batteryPercent |
| Method | What an object can do | charge(20) |
| Reference | Note with the place of the object | Bike a |
| null | Note without a place | Bike b = null |
| Identity | Is it the same object? | a == b |
| Equality | Does it count as equal? | a.equals(b) |
| Record | Class for pure data | record Position(...) |

## CODE First example
Two objects of one class, and a third variable that points to the first object. The change through one name is visible through the other.
```java
class Bike {
    final String code;
    int battery = 100;

    Bike(String code) {
        this.code = code;
    }

    void ride(int km) {
        battery = Math.max(0, battery - 2 * km);
    }
}

Bike first = new Bike("B-1");
Bike second = new Bike("B-2");
Bike alias = first;                 // same object, second name
alias.ride(10);
System.out.println(first.battery + " " + second.battery);   // 80 100
```

## STEPS Level 2: Working knowledge
What happens with new, and what a class needs:
1. The JVM loads the class if it is used for the first time.
2. It reserves memory on the heap and sets all fields to 0, false or null.
3. Fields and blocks are initialised, then the constructor runs.
4. The result is a reference, which is stored in the variable.
5. If no reachable reference is left, the garbage collector may remove the object.
6. Give each class a toString for logs, without secret data.
7. If two objects with the same values should count as equal, define equals and hashCode, or use a record.
8. Do not compare entities from a database by all fields but by their id.

## DIAGRAM Variables and objects
Variable first -> Bike B-1 : reference
Variable alias -> Bike B-1 : same reference
Variable second -> Bike B-2 : reference
Bike B-1 -> Class Bike : knows its class
Bike B-2 -> Class Bike : knows its class
Class Bike -> Methods : exist only once

## TEXT Level 3: Advanced
An object consists of a header and its fields. The header has 12 bytes on usual 64-bit JVMs with default settings, and the size is rounded up to a multiple of 8. So an object without fields already takes 16 bytes. Newer JDKs offer compact headers with 8 bytes.

There are kinds of objects that one should keep apart. An entity has an identity that lasts: a bike remains the same even if its battery changes. A value object consists only of its values: two positions with the same coordinates are equal. For value objects, records are ideal: constructor, equals, hashCode and toString are created by the compiler, and the fields are final.

Records are only immutable on the surface. If a record contains a list, someone can change the list. Copy it in the constructor with List.copyOf.

Creating objects is cheap: the JVM usually only moves a pointer forward. If an object never leaves its method, the JIT compiler can even avoid creating it on the heap. So do not build pools for small objects. Pools make sense for expensive things such as connections.

An object that several threads change needs protection. An immutable one never does. This is the strongest reason to keep as much as possible unchangeable.

## CODE Production example
A value object with checks. It is better than two loose double values: latitude and longitude cannot be swapped unnoticed, invalid values cannot arise, and equality and hash value come for free.
```java
record Position(double latitude, double longitude) {
    private static final double EARTH_RADIUS_METERS = 6_371_000;

    Position {
        if (!(latitude >= -90 && latitude <= 90) || !(longitude >= -180 && longitude <= 180)) {
            throw new IllegalArgumentException("not on earth: " + latitude + ", " + longitude);
        }                                               // written this way, NaN is refused too
    }

    double metersTo(Position other) {
        double lat1 = Math.toRadians(latitude);
        double lat2 = Math.toRadians(other.latitude);
        double dLat = lat2 - lat1;
        double dLon = Math.toRadians(other.longitude - longitude);
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * EARTH_RADIUS_METERS * Math.asin(Math.min(1, Math.sqrt(h)));
    }
}
```

## TABLE This or that
| Aspect | Class | Record | Enum |
| Fields | Any | Final, all visible | Usually final |
| Number of objects | Any | Any | Fixed list |
| equals | By identity, unless written | By values | By identity |
| Choose when | State with rules | Pure data | Few known values |

## TEXT Level 4: Architect
Names of classes are the language of the project. If the business says "ride" and the code says "TransactionItem", every conversation needs a translator. Use the words of the business, and keep them in code, interface and database.

Do not use one class for everything. The object for the database, the one for the interface and the one for the rules change for different reasons. In a small application one can be enough; if the interface is public, separate it early, because otherwise each renamed column breaks customers' programs.

The number of objects matters only in special cases, such as 50 million positions in memory. Then arrays of simple values or storage outside the heap are possible. This belongs in one class with a clean interface.

## TEXT A design decision
Each rental saves its price. Option one: a long with the name price. Option two: BigDecimal. Option three: a record Money with cents and currency.

The team chooses option three. With the plan to start in Switzerland, euros and francs would otherwise be added sooner or later, and no compiler would notice. The record refuses to add different currencies. For an internal tool with a single currency, a long named priceInCents would be enough.

## LIST Common mistakes
- Believing that an assignment copies the object. Both names change the same one. Copy deliberately.
- equals without hashCode. A HashSet does not find the object. Always both, or a record.
- Comparing entities by all fields. After a change they are suddenly not equal. By id.
- A list inside a record without a copy. It changes from outside. List.copyOf.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the difference between == and equals? | Identity and equality |
| Working | When do you use a record? | Pure data, unchangeable, limits |
| Advanced | What happens at new? | Loading, memory, defaults, constructor |
| Architect | Entity or value object? | Identity over time or only values |

## LIST Remember
- The variable holds a reference, not the object.
- Same is not equal.
- Records for data, classes for state with rules.
- Immutable objects need no locks.
- Small objects are cheap.

# Subtopic: Object-oriented programming › Constructors and initialization blocks

# Lesson

## TEXT Big picture
A constructor prepares a new object before anyone can use it. Without it, one would create an empty object and then have to remember to fill all the fields. In old programs one often finds exactly this: create, five setters, and an init method that somebody forgets. A constructor makes this impossible: either there is a complete object, or an exception. Initialization blocks are a rarer tool for the same purpose, for example for static tables.

## TEXT Level 1: Basics
Think of handing over a new flat. The keys are given out only when water, electricity and doors work. If something is missing, the handover is cancelled. The constructor is this acceptance: whoever receives the object can rely on everything being there.

Our example: a rental that must always have a bike, a customer and a start time.

## TABLE Key terms
| Term | Meaning | Small example |
| Constructor | Runs at new, has the name of the class | Rental(long bikeId) |
| Default constructor | Created by the compiler if there is none | new Rental() |
| this(...) | Calls another constructor of the class | this(bikeId, now) |
| super(...) | Calls the constructor of the parent | super(name) |
| Instance block | Code in braces, runs for each object | Rarely used |
| Static block | Runs once per class | Filling a table |
| Factory method | Static method that creates | Rental.start(...) |

## CODE First example
The short constructor passes on to the complete one. So the check is in one place only.
```java
class Rental {
    private final long bikeId;
    private final Instant startedAt;

    Rental(long bikeId) {
        this(bikeId, Instant.now());        // passes on
    }

    Rental(long bikeId, Instant startedAt) {
        if (bikeId <= 0) {
            throw new IllegalArgumentException("bikeId must be positive: " + bikeId);
        }
        this.bikeId = bikeId;
        this.startedAt = Objects.requireNonNull(startedAt, "startedAt");
    }
}
```

## STEPS Level 2: Working knowledge
The order when creating an object of a subclass:
1. Static fields and blocks of the parent class, then of the subclass, in the order of the text; only at the first use.
2. All fields of the new object get their default values.
3. Fields and blocks of the parent class, then its constructor.
4. Fields and blocks of the subclass, then its constructor.

Rules for good constructors:
5. Check parameters first, then assign.
6. Make fields final wherever possible; the compiler then checks that they are set.
7. Copy changeable parameters, such as lists.
8. Do no slow work: no database, no network, no threads.

## DIAGRAM Order when creating
new CargoBike() -> Static parts : first use only
Static parts -> Default values : 0, false, null
Default values -> Fields of Bike : parent first
Fields of Bike -> Constructor of Bike : then
Constructor of Bike -> Fields of CargoBike : then
Fields of CargoBike -> Constructor of CargoBike : last

## TEXT Level 3: Advanced
Do not call methods in the constructor that a subclass can override. They run before the fields of the subclass are set, and see 0 and null, even in final fields.

Do not give away this in the constructor, for example by registering as a listener or starting a thread. Others then see a half-finished object. For immutable objects, this also removes the guarantee that final fields are visible correctly in all threads. A factory method solves both: first create, then register.

If the constructor throws an exception, there is no object for the caller. But resources that were already opened remain open; close them in the constructor before passing on the exception.

If a static block fails, an ExceptionInInitializerError arises, and at every later use a NoClassDefFoundError. The second message is confusing: the class is there, but its initialization failed. Look for the first error in the log.

Until now, this(...) or super(...) had to be the first statement. Since Java 25, statements may stand before it, as long as they do not use the new object. So parameters can be checked before the parent class begins to work.

In records, the compact form is enough: you check and correct the parameters, and the assignment happens by itself.

An enum or a class with a static holder is suited for something that should exist only once; the JVM guarantees that static initialization runs once, even with many threads.

## CODE Production example
A private constructor and named factory methods. It is better than three constructors with similar parameters: the name says what happens, the time comes from outside and can be tested, and loading from the database does not repeat the rules for a new start.
```java
final class Booking {
    private final UUID id;
    private final long bikeId;
    private final Instant from;
    private final Instant until;

    private Booking(UUID id, long bikeId, Instant from, Instant until) {
        this.id = Objects.requireNonNull(id);
        this.bikeId = bikeId;
        this.from = Objects.requireNonNull(from);
        this.until = Objects.requireNonNull(until);
        if (!until.isAfter(from)) {
            throw new IllegalArgumentException("until must be after from");
        }
    }

    /** A new booking; it must begin in the future. */
    static Booking create(long bikeId, Instant from, Duration length, Clock clock) {
        if (from.isBefore(clock.instant())) {
            throw new IllegalArgumentException("a booking cannot begin in the past");
        }
        return new Booking(UUID.randomUUID(), bikeId, from, from.plus(length));
    }

    /** An existing booking from the database; it may lie in the past. */
    static Booking restore(UUID id, long bikeId, Instant from, Instant until) {
        return new Booking(id, bikeId, from, until);
    }

    Duration length() {
        return Duration.between(from, until);
    }
}
```

## TABLE This or that
| Aspect | Constructor | Factory method | Builder |
| Name | Always the class name | Telling | Names for each value |
| May return an existing object | No | Yes | Yes |
| Many optional values | Confusing | Confusing | Readable |
| Effort | None | Small | Larger |
| Choose when | Few required values | Several ways to create | From about five values, many optional |

## TEXT Level 4: Architect
Give the constructor everything an object needs, and do not let it fetch anything itself. This is dependency injection, also without a framework. A service whose constructor has nine parameters shows honestly that it does too much; with fields filled by reflection, nobody would notice.

Separate building from using. At one place, the start of the program, the objects are connected; the rest only receives them. So tests can insert replacements.

Frameworks have their own wishes: JPA demands a constructor without parameters. It may be protected, so that nobody in your own code uses it by mistake.

## TEXT A design decision
A search request has 2 required and 9 optional criteria. Option one: constructors in all variations. Option two: a class with setters. Option three: a builder that creates an unchangeable object.

The team chooses option three. Calls read like a sentence, and the check of combinations happens once in build. For a record with four fields, the builder would be exaggerated. If the project used Kotlin, named parameters would do the job.

## LIST Common mistakes
- An init method after the constructor. Somebody forgets it. Everything into the constructor or a factory.
- Slow work in the constructor. Tests and the start take ages. Do it on demand.
- Taking over a list from outside directly. It changes later. List.copyOf.
- Adding a constructor and losing the default one. Frameworks fail. Write it explicitly if needed.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | When does the default constructor exist? | Only if none is written |
| Working | In which order is everything initialised? | Static, parent, fields, constructor |
| Advanced | Why no overridable methods in the constructor? | Fields of the subclass are not set |
| Architect | Constructor, factory or builder? | Names, optional values, effort |

## LIST Remember
- A complete object or an exception.
- Parent before child, fields before constructor.
- One constructor checks, the others pass on.
- Do not give away this.
- No slow work.
- A static block that fails makes the class unusable.

# Questions

## THEORY MEDIUM
When do you prefer a static factory method to a constructor? Name advantages and one disadvantage.
ANSWER: It has a name, so several ways of creating can be distinguished: `Booking.create(...)` and `Booking.restore(...)`. It may return an existing object, as `Integer.valueOf` does, or a subclass, as `List.of` does. It can also do something after creation, such as registering, without giving away an unfinished object. The disadvantage: if the constructor is private, nobody can extend the class, and factory methods are harder to find in the documentation. Names such as `of`, `from` and `create` help.
WHY: For a simple class with a clear way of creating, the constructor remains the simplest. A factory for each class is only additional paper.

## MULTIPLE_CHOICE HARD
A static block of the class `Rates` throws an exception because a file is missing. The program catches the error and later uses `Rates` again. What happens then?
OPTIONS:
( ) The static block runs again and succeeds if the file is now there
(*) A `NoClassDefFoundError`, because the class counts as failed
( ) The class works, but its static fields have default values
( ) The JVM ends, because a class cannot be loaded
ANSWER: At the first use there is an `ExceptionInInitializerError` with the real cause. After that, the class is marked as faulty for this class loader, and each further use ends with `NoClassDefFoundError`.
WHY: In the log one often finds only the second message and looks for a missing library. The solution stands further above. Risky work such as reading files therefore does not belong in static blocks.

## CODE_OUTPUT HARD
What does this program print?
```java
public class Main {
    static final Main INSTANCE = new Main();
    static int limit = 5;
    final int seen;

    Main() {
        seen = limit;
        limit++;
    }

    public static void main(String[] args) {
        System.out.println(INSTANCE.seen + " " + limit + " " + new Main().seen);
    }
}
```
ANSWER: It prints `0 5 5`. Static fields are initialised in the order of the text. `INSTANCE` comes first; at this moment `limit` still has its default value 0. The constructor stores 0 and raises `limit` to 1. Then the line `limit = 5` runs. The new object in `main` sees 5.
WHY: This trap occurs with singletons that read static settings. If `limit` were `static final int limit = 5`, it would be a constant of the compiler, and `seen` would be 5; but then `limit++` would not be possible.

## CODING MEDIUM
Write a record `Tour` with a name and a list of stations. The name must not be blank, there must be at least two stations, and nobody may change the list afterwards.
ANSWER: The compact constructor checks and corrects the parameters; the assignment to the fields then happens by itself. `List.copyOf` creates an unchangeable copy and refuses `null` elements at the same time.
WHY: Without the copy, the caller could still change its own list, and the record would change with it. `Collections.unmodifiableList` would not be enough, because it is only a view of the same list.
EXAMPLE:
```java
record Tour(String name, List<String> stations) {
    Tour {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("a tour needs a name");
        }
        name = name.strip();
        stations = List.copyOf(stations);
        if (stations.size() < 2) {
            throw new IllegalArgumentException("a tour needs at least two stations");
        }
    }
}
```

## SCENARIO MEDIUM
The class `ReportJob` has a constructor with 11 parameters, 7 of them are `boolean` or `String`. Twice already, two values were swapped. How do you improve this without stopping the project?
ANSWER: First I look at which values belong together: from and until become a `Period`, recipient and language a `Recipient`. Several `boolean` values are often one choice and become an enum, for example `Format.PDF`. Usually, 4 or 5 parameters remain, and swapping is now noticed by the compiler, because the types differ. If many optional values are left, I add a builder that checks everything in `build()`. The old constructor remains for the moment, marked as `@Deprecated`, and passes on to the new way. So callers can be changed one after another, and at the end it is deleted.
WHY: A builder alone would hide the actual problem: missing types. And 11 parameters may show that the class has several tasks and should be divided.

# Subtopic: Object-oriented programming › Inheritance and super

# Lesson

## TEXT Big picture
With inheritance, a class takes over the fields and methods of another and adds to them or changes them. The idea came up in the 1960s with the language Simula: ships and cars are both vehicles, so why write everything twice? For a long time, inheritance was regarded as the core of object orientation, and huge family trees were created. Experience showed that such trees are hard to change. Today inheritance is used sparingly and deliberately, and it is important to know where it is dangerous.

## TEXT Level 1: Basics
Think of a family recipe. The daughter takes over grandmother's cake and replaces the raisins with chocolate. The rest stays as it was. But if grandmother changes her recipe, the daughter's cake also changes, whether she wants it or not.

This is the strength and the risk at once. Our example: cargo bikes are bikes with an additional load.

## TABLE Key terms
| Term | Meaning | Small example |
| extends | Takes over from a class | CargoBike extends Bike |
| Superclass | The parent | Bike |
| super.method() | Calls the parent's version | super.describe() |
| super(...) | Constructor of the parent | super(code) |
| Override | Write a method anew | @Override |
| final class | Cannot be extended | String |
| sealed | Only named subclasses | permits A, B |
| Object | Parent of all classes | toString, equals |

## CODE First example
The subclass calls the constructor of the parent, adds a field, and extends a method instead of writing it completely anew.
```java
class Bike {
    private final String code;

    Bike(String code) {
        this.code = code;
    }

    String describe() {
        return "Bike " + code;
    }
}

class CargoBike extends Bike {
    private final int maxLoadKg;

    CargoBike(String code, int maxLoadKg) {
        super(code);
        this.maxLoadKg = maxLoadKg;
    }

    @Override
    String describe() {
        return super.describe() + ", up to " + maxLoadKg + " kg";
    }
}

System.out.println(new CargoBike("B-9", 80).describe());   // Bike B-9, up to 80 kg
```

## STEPS Level 2: Working knowledge
Deciding and doing:
1. Say the sentence aloud: is a cargo bike a bike, always and in every respect? Only then extends.
2. Java allows exactly one parent class, but any number of interfaces.
3. Call super(...) if the parent has no constructor without parameters.
4. Always write @Override. The compiler then finds typing errors.
5. Keep fields of the parent private; offer protected methods if subclasses need something.
6. Make classes final unless extending is planned.
7. If a class may be extended, document what may be overridden and when it is called.
8. Do not go deeper than two or three levels.

## DIAGRAM A small family tree
Object -> Bike : is parent of
Bike -> CargoBike : is parent of
Bike -> ElectricBike : is parent of
Lock -> ElectricBike : implemented by
CargoBike -> super.describe() : uses
super.describe() -> Bike : runs there

## TEXT Level 3: Advanced
Methods are overridden, fields are not. If parent and child have a field with the same name, both exist, and the type of the variable decides which one is read. The same applies to static methods: they are hidden and not overridden. Private methods are not visible to the child, so a method with the same name is a new one.

The fragile parent class is the greatest problem. Suppose a subclass of ArrayList counts added elements and overrides add and addAll. If addAll of the parent calls add internally, everything is counted twice. If the parent changes this in the next version, the number is suddenly right or wrong again. The subclass depends on something that was never promised.

The principle of Liskov: everything that applies to the parent must also apply to the child. A square is a rectangle in mathematics, but if a program sets width and height separately, a square breaks this expectation. A subclass that throws UnsupportedOperationException is a sign of this mistake.

equals and inheritance do not get along well. If the subclass adds a field that counts in equals, the comparison is either not symmetrical or no longer works between parent and child. The clean way out is composition.

sealed classes are a good middle way: there is a family tree, but it is closed, and the compiler knows all its members.

Calls to super.super do not exist. If you want one, the tree is too deep.

## CODE Production example
Counting without inheritance. It is better than a subclass of ArrayList: the counter does not depend on how the list works inside, and it works for every List. Only what is needed is offered.
```java
final class CountingList<E> implements Iterable<E> {
    private final List<E> inner;
    private long added;

    CountingList(List<E> inner) {
        this.inner = Objects.requireNonNull(inner);
    }

    boolean add(E element) {
        added++;
        return inner.add(element);
    }

    boolean addAll(Collection<? extends E> elements) {
        added += elements.size();
        return inner.addAll(elements);          // whatever it calls inside does not concern us
    }

    long added() {
        return added;
    }

    @Override
    public Iterator<E> iterator() {
        return Collections.unmodifiableList(inner).iterator();
    }
}
```

## TABLE This or that
| Aspect | Inheritance | Composition |
| Sentence | Is a | Has a |
| Binding | Very strong, also to the inside | Only to the interface |
| Change while running | Impossible | Exchange the part |
| Writing effort | Small | Some passing on |
| Choose when | True subtype, planned for it | Sharing code, nearly always |

## TEXT Level 4: Architect
In a library, every class that is not final is a promise. Customers will extend it, and then you can no longer change even the inside freely. So begin closed: opening later is easy, closing later breaks others.

Common base classes such as BaseService or AbstractController grow in many projects into a store for everything. Every change concerns 80 classes, and tests need half the application. Better are small helpers that are passed in, or the tools of the framework, such as interceptors.

Frameworks once demanded inheritance, for example HttpServlet. Newer ones work with annotations and interfaces. Your classes remain independent and easier to test.

## TEXT A design decision
Twelve services share logging, measuring and error handling. Option one: an abstract class BaseService. Option two: a helper that each service gets and calls. Option three: an aspect or interceptor that puts itself around the calls.

The team chooses option three for measuring and logging, because no service has to do anything for it, and option two for error handling, as it differs in places. Option one would have used up the only parent class and tied all twelve together.

## LIST Common mistakes
- Inheriting to save code. The tie remains for years. Composition.
- Forgetting @Override. A typing error creates a new method. Always write it.
- Protected fields. Each subclass changes the state. Private with methods.
- A subclass that refuses a method. It is no true subtype. Smaller interface.
- Trees with six levels. Nobody finds the code. Flatten them.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does super do? | Parent's constructor and methods |
| Working | Are fields overridden? | No, hidden; type of the variable counts |
| Advanced | What is a fragile base class? | Calls inside, example of addAll |
| Architect | When do you still use inheritance? | True subtype, closed tree, framework demands it |

## LIST Remember
- extends means: is a, always.
- Methods are overridden, fields are hidden.
- Prefer composition.
- Final by default.
- The child must keep the parent's promises.
- @Override always.

# Questions

## THEORY HARD
Explain the Liskov substitution principle with an example that breaks it. How do you recognise this in code?
ANSWER: Wherever the parent is expected, a subclass must work without surprising the caller. Example: `ReadOnlyList extends ArrayList` throws an exception in `add`. A method that takes an `ArrayList` and adds something fails. So the subclass demands more or delivers less than was promised. One recognises it by methods that throw `UnsupportedOperationException`, by empty overrides, and by callers that check with `instanceof` which subclass it is. The way out is a smaller common interface that contains only what all can really do.
WHY: The compiler checks only signatures, not promises. The JDK itself breaks the principle with unmodifiable lists that implement `List`; there, adding is documented as "optional", which is a compromise.

## THEORY MEDIUM
Why is it said that one should prefer composition to inheritance? When is inheritance right nevertheless?
ANSWER: A subclass depends on how the parent works inside, not only on its interface. A change there can break it without a message. In addition, there is only one parent, and the relation is fixed. With composition, the class holds the other object in a field and uses only its public methods; the part can be exchanged, also in a test. Inheritance is right when there is a true "is a", the parent class was planned for extension, and both are maintained by the same team, for example in a closed `sealed` tree or when a framework demands it.
WHY: The price of composition is some passing on of calls. This is boring but harmless; a development environment writes it for you.

## MULTIPLE_CHOICE MEDIUM
`class Bike { String name = "bike"; String get() { return name; } }` and `class Cargo extends Bike { String name = "cargo"; }`. What does `Bike b = new Cargo(); b.name + " " + b.get()` give?
OPTIONS:
(*) `bike bike`
( ) `cargo cargo`
( ) `bike cargo`
( ) `cargo bike`
ANSWER: Fields are not overridden. For `b.name`, the type of the variable counts, that is, `Bike`. The method `get` was written in `Bike` and reads the field of `Bike`; `Cargo` did not override it.
WHY: The `Cargo` object contains both fields. This is nearly always a mistake: the subclass should set the value through the constructor of the parent and not declare the field once more.

## CODING MEDIUM
`class Stack<E> extends ArrayList<E>` allows inserting in the middle. Write a stack that really offers only `push`, `pop`, `peek` and `isEmpty`.
ANSWER: The stack has a list and is not one. An `ArrayDeque` is suited inside, because it adds and removes quickly at the end. Outside, only the four methods exist, so nobody can break the order.
WHY: `java.util.Stack` in the JDK makes exactly this mistake: it extends `Vector`. It cannot be corrected any more, because old programs rely on it. `ArrayDeque` does not allow `null`, which fits here, since `null` as "empty" would be unclear.
EXAMPLE:
```java
final class SafeStack<E> {
    private final Deque<E> items = new ArrayDeque<>();

    void push(E item) {
        items.push(item);
    }

    E pop() {
        return items.pop();             // NoSuchElementException if empty
    }

    Optional<E> peek() {
        return Optional.ofNullable(items.peek());
    }

    boolean isEmpty() {
        return items.isEmpty();
    }
}
```

## SCENARIO HARD
After an update of a library, your class `AuditedRepository extends LibraryRepository` writes each change to the audit log twice. You did not change anything. What has happened, and how do you solve it permanently?
ANSWER: Your class overrides probably `save` and `saveAll` and writes to the log in both. In the new version, `saveAll` calls `save` inside, or vice versa, so both overrides run. This was never promised, and the library was allowed to change it. As a quick remedy, I log only in `save`, if the new version really always passes through there, and secure this with a test. The permanent solution is composition: `AuditedRepository` implements the interface, holds a `LibraryRepository` in a field, writes to the log and passes on the call. What the library calls inside then no longer reaches my class. Finally I clean up the duplicate entries and check whether evaluations were affected.
WHY: This is the fragile base class in practice. The test that finds it checks behaviour: "saving three entries creates exactly three log entries", for each public method.

# Subtopic: Object-oriented programming › Polymorphism: overloading and overriding

# Lesson

## TEXT Big picture
Polymorphism means that the same call can do different things, depending on which object receives it. The caller says tariff.price(30) and does not need to know which tariff it is. Without it, there would be a chain at each place: if day pass, then this, otherwise that. With every new tariff, one would have to find and extend all chains. Overriding makes polymorphism possible. Overloading has a similar name but is something else: several methods with the same name and different parameters.

## TEXT Level 1: Basics
Think of the play button. On a record player, it moves an arm, on a phone it starts a file. You press the same button, and the device knows what to do. That is overriding.

Overloading is like the word "open": opening a door, a tin, an account. Which meaning is right results from what stands behind it, and that is clear when reading the sentence. Our example: tariffs of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Overriding | Same signature in the subclass | price(int) in DayPass |
| Overloading | Same name, other parameters | price(int), price(Duration) |
| Static type | Type of the variable | Tariff |
| Dynamic type | Type of the object | DayPass |
| Dynamic dispatch | Choice while running | JVM looks at the object |
| Covariant return | Subclass returns something more special | Bike instead of Vehicle |

## CODE First example
One loop, three behaviours. The loop does not know the classes, and a new tariff does not change it.
```java
interface Tariff {
    long cents(int minutes);
}

record PerMinute(long rate) implements Tariff {
    public long cents(int minutes) { return rate * minutes; }
}

record DayPass(long price) implements Tariff {
    public long cents(int minutes) { return price; }
}

List<Tariff> tariffs = List.of(new PerMinute(15), new DayPass(900), minutes -> 0);
for (Tariff tariff : tariffs) {
    System.out.print(tariff.cents(40) + " ");       // 600 900 0
}
```

## STEPS Level 2: Working knowledge
How Java finds the method:
1. The compiler looks at the static type and collects methods with the right name.
2. It chooses the signature that fits best by the static types of the arguments. This is overloading, and it is decided now.
3. While running, the JVM looks at the real object and takes the version of its class, or that of the nearest parent. This is overriding.
4. Rules for overriding: same name and parameters; the return type is equal or more special.
5. The access may become wider but not narrower.
6. No new checked exceptions, and none that are more general.
7. Private, static and final methods cannot be overridden.
8. Write @Override, always.

## DIAGRAM Two decisions for one call
tariff.cents(40) -> Compiler : static types
Compiler -> Signature cents(int) : overloading decided
Signature cents(int) -> JVM : while running
JVM -> Class of the object : looks there
Class of the object -> PerMinute.cents : if PerMinute
Class of the object -> DayPass.cents : if DayPass

## TEXT Level 3: Advanced
Overloading does not look at the real object. If there are two methods print(Object) and print(String), and a variable of type Object contains a String, print(Object) is called. This surprises nearly everybody once.

The best-known error from it: equals(Point other) instead of equals(Object other). That is an overload. Direct calls work, but HashSet and contains call equals(Object), that is, the inherited version. @Override finds this at once.

If null is passed, the most special method wins, String before Object. If there are two equally special ones, String and Integer, the compiler refuses.

Inside, each class has a table with its methods, and an overridden one replaces the entry of the parent. The call is one look into this table. The JIT compiler goes further: if it only ever sees one class at a place, it inserts the method directly. With two, this still works; with many different ones, the look into the table remains. In normal applications you do not notice this.

Generics can create additional methods, bridge methods. They ensure that overriding works although the type parameters are erased. One sees them in stack traces and by reflection.

Java chooses only by the receiver and not by the arguments. If the behaviour depends on two objects, such as tariff and customer group, there are two ways: the visitor pattern, or since Java 21 a switch over records.

## CODE Production example
Several ways of paying, chosen by a key. It is better than a switch in the service: a new way of paying is a new class that registers itself in the list. The check at the start finds a duplicated key immediately and not at the first customer.
```java
interface PaymentMethod {
    String key();

    Receipt pay(long cents);
}

record Receipt(String reference, long cents) {}

final class Payments {
    private final Map<String, PaymentMethod> byKey;

    Payments(Collection<? extends PaymentMethod> methods) {
        this.byKey = methods.stream()
                .collect(Collectors.toUnmodifiableMap(PaymentMethod::key, Function.identity()));
    }

    Receipt pay(String key, long cents) {
        if (cents <= 0) {
            throw new IllegalArgumentException("amount must be positive: " + cents);
        }
        PaymentMethod method = byKey.get(key);
        if (method == null) {
            throw new IllegalArgumentException("unknown payment method: " + key);
        }
        return method.pay(cents);
    }
}
```

## TABLE This or that
| Aspect | Overloading | Overriding |
| Where | Usually in one class | Parent and child |
| Parameters | Different | Equal |
| Decided | While compiling | While running |
| Decides by | Static types | Real object |
| Choose when | Comfortable variants of one action | Different behaviour |

## TEXT Level 4: Architect
Polymorphism is the technique behind plugins, tests with replacements, and exchangeable providers. The interface belongs to the one who uses it, not to the one who implements it. So the core of the application depends on nothing outside.

But each variation point costs understanding: in the development environment, "go to the method" leads to a list. Create it where something really varies today or surely tomorrow.

There are two directions of growth. If new kinds are added often and operations rarely, interfaces are right. If the kinds are fixed and operations are added often, a sealed type with switch is better. Few designs handle both well, so ask what will change.

## TEXT A design decision
Partners want to add their own tariffs. Option one: a switch in the code. Option two: an interface with classes that the partners deliver. Option three: configurable tariffs with a few parameters.

The team chooses option three. The wishes of the last two years could be described with base price, free minutes and price per interval. Foreign code in one's own service would raise questions of security and support. If a partner needed really special logic, a call to its service would be the next step.

## LIST Common mistakes
- equals with the wrong parameter type. Collections do not find the object. @Override.
- Overloading with similar types, such as int and Integer. Nobody knows what is called. Different names.
- instanceof chains over your own classes. A method in the interface or a sealed type.
- Expecting that overloading looks at the object. It looks at the variable. Override instead.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Overloading or overriding? | Parameters, time of the decision |
| Working | Which rules apply to overriding? | Access, return type, exceptions |
| Advanced | Which method is called with null? | The most special, or an error |
| Architect | Interface or sealed type? | Which direction grows |

## LIST Remember
- Overloading: compiler, type of the variable.
- Overriding: JVM, type of the object.
- Fields and static methods are not polymorphic.
- @Override finds typing errors.
- New kinds: interface. New operations: sealed type.

# Questions

## THEORY MEDIUM
What must one observe when overriding a method concerning access, return type and exceptions? What is the common reason behind it?
ANSWER: The access may stay the same or become wider: `protected` may become `public`, not the reverse. The return type may be equal or a subtype; primitive types must be the same. Checked exceptions may be left out or be more special, but no new ones may be added; unchecked ones are free. The common reason: whoever works with the parent type must be able to rely on everything it promises, no matter which subclass is behind it.
WHY: If a subclass could make a method private or throw a new checked exception, the compiler would have checked the caller against a promise that does not hold while running.

## THEORY HARD
How does the JVM find the right method for `tariff.cents(40)`, and is this call slower than a direct one?
ANSWER: The compiler writes only the signature into the bytecode. While running, the JVM looks at the class of the real object and its method table, in which overridden methods have replaced those of the parent; for interfaces, a further search step is added. In practice, the difference is usually not measurable: the JIT compiler observes which classes occur at this place. With one or two it inserts the code directly, with a quick check before. Only with many different classes at the same place does the look into the table remain, a few nanoseconds.
WHY: If a class is loaded later that breaks the assumption, the JVM discards the machine code and starts again with a general version. So avoiding interfaces "for speed" is nearly always wrong.

## MULTIPLE_CHOICE MEDIUM
There are `void log(Object o)` and `void log(String s)`. Which one does `Object x = "hello"; log(x);` call?
OPTIONS:
( ) `log(String)`, because the object is a String
( ) `log(String)`, because the more special method always wins
( ) None; the compiler reports an ambiguous call
(*) `log(Object)`, because the variable has the type Object
ANSWER: The compiler chooses among overloaded methods and knows only the static type of the argument. It does not matter what the object is while running.
WHY: The more special method wins only among those that fit by the static type. For `log("hello")` this would be `log(String)`.

## MULTIPLE_CHOICE HARD
There are `f(Object o)`, `f(String s)` and `f(Integer i)`. What happens with `f(null)`?
OPTIONS:
( ) `f(Object)` is called, because it accepts everything
(*) It does not compile, because two methods are equally special
( ) `f(String)` is called, because it is declared first
( ) A `NullPointerException` is thrown while running
ANSWER: `null` fits all three. `String` and `Integer` are more special than `Object`, but neither is more special than the other. So the call is ambiguous. Without `f(Integer)`, `f(String)` would be chosen.
WHY: A cast, `f((String) null)`, decides it. In one's own interfaces such overloads are a trap: if one is added, code by others that used to work no longer compiles.

## CODE_OUTPUT HARD
What does this program print?
```java
import java.util.*;

public class Main {
    static class Point {
        final int x;
        Point(int x) { this.x = x; }
        public boolean equals(Point other) { return other != null && x == other.x; }
        @Override public int hashCode() { return x; }
    }

    public static void main(String[] args) {
        Point a = new Point(1);
        Point b = new Point(1);
        Object c = b;
        System.out.println(a.equals(b) + " " + a.equals(c));
        System.out.println(List.of(a).contains(b) + " " + new HashSet<>(List.of(a, b)).size());
    }
}
```
ANSWER: It prints `true false` and `false 2`. `equals(Point)` overloads the inherited `equals(Object)` and does not override it. With `b`, the compiler finds the special version. With `c` of the type `Object`, only `equals(Object)` fits, which compares identity. Collections always call this one.
WHY: `@Override` above the method would have led to an error while compiling. A record would have done everything right by itself.

## CODING MEDIUM
Replace this chain with polymorphism: `if (type.equals("EMAIL")) sendEmail(text); else if (type.equals("SMS")) sendSms(text.substring(0, 160)); else throw ...`. Text messages may have at most 160 characters.
ANSWER: An enum with behaviour is enough here, because the kinds are fixed and few. Each constant brings its own rule, and the caller only knows `prepare`. A short text must not lead to an error in `substring`; this mistake was in the original.
WHY: If the channels had their own dependencies, such as a mail server, one class per channel behind an interface would be better, since an enum cannot get anything passed in.
EXAMPLE:
```java
enum Channel {
    EMAIL {
        @Override
        String prepare(String text) {
            return text;
        }
    },
    SMS {
        @Override
        String prepare(String text) {
            return text.length() <= 160 ? text : text.substring(0, 157) + "...";
        }
    };

    abstract String prepare(String text);

    static Channel of(String name) {
        return valueOf(name.toUpperCase(Locale.ROOT));      // IllegalArgumentException if unknown
    }
}
```

## SCENARIO MEDIUM
In your service there are 14 places with `switch (customer.getType())`. A fourth customer type is to be added, and last time two places were forgotten. How do you proceed?
ANSWER: I first collect the 14 places and look at what they decide: discount, invoice text, limits. Then I choose by the direction of growth. If new types are added often, each place becomes a method on an interface or on the enum itself, such as `customer.type().discount()`; the new type is then one class, and the compiler demands every method. If the operations belong to different areas that should not all be in the type, I turn the `switch` statements into expressions without `default`; then the compiler reports each place where the new value is missing. I change it in small steps with tests, and introduce the new type only at the end. In between, both ways may exist side by side.
WHY: The forgotten places are not carelessness but a design that gives no message. Both solutions make the compiler the checklist; the `default` branch is what had switched it off.

# Subtopic: Object-oriented programming › Encapsulation and access modifiers

# Lesson

## TEXT Big picture
Encapsulation means that an object protects its data and lets others change it only by permitted actions. Without this protection, any code can set any value: a rental with a negative duration, an account without a history. The search for the culprit then goes through the entire program. Access modifiers are the tool for this in Java: private, package-private, protected and public. The actual gain is freedom: what nobody sees can be changed at any time.

## TEXT Level 1: Basics
Think of a cash machine. You can withdraw and deposit, but not reach into the safe. The machine checks each request and writes a record. If the bank changes the arrangement of the notes, you do not notice.

A public field would be an open safe with a note: please enter what you take. Our example: the credit of a customer in a bike rental.

## TABLE Key terms
| Term | Visible for | Use |
| private | Only the own class | Fields, helpers |
| (nothing) | The same package | Parts that work together |
| protected | Package and subclasses | Planned extension |
| public | Everyone | The interface |
| Invariant | Rule that always holds | Credit is never negative |
| Defensive copy | Copy at the border | List.copyOf(list) |

## CODE First example
The field is private, and each change passes through a method that keeps the rule. There is no setCents.
```java
final class Credit {
    private long cents;

    void topUp(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        cents = Math.addExact(cents, amount);
    }

    boolean pay(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        if (amount > cents) {
            return false;
        }
        cents -= amount;
        return true;
    }

    long cents() {
        return cents;
    }
}
```

## STEPS Level 2: Working knowledge
How to protect a class:
1. Begin with private for everything and open only what someone needs.
2. Write down the rules that must always hold.
3. Check them in the constructor and in each method that changes something.
4. Offer actions from the business, such as pay, and not setters.
5. Do not give out inner lists. Return a copy or an unchangeable view.
6. Copy changeable values when taking them in, too.
7. Leave classes without public if only the package uses them.
8. Tests in the same package may use package-private methods; do not make anything public for a test.

## DIAGRAM Protection of the inside
Caller -> pay(amount) : public action
pay(amount) -> Check the rule : enough credit?
Check the rule -> Private field cents : yes, change
Check the rule -> Refusal : no
Caller -> cents() : reads only
cents() -> Private field cents : returns value

## TEXT Level 3: Advanced
A getter and a setter for each field is not encapsulation but a public field with more letters. If the caller reads the credit, subtracts and sets it, the rule is at the caller, and with two threads at the same time, money is lost. The principle is "tell, don't ask": ask for an action, do not fetch data in order to decide yourself.

An unmodifiable view and a copy differ. Collections.unmodifiableList shows later changes of the original, List.copyOf does not. A view costs nothing; a copy is a stable picture.

private protects by class and not by object: a bike may read private fields of another bike. This is needed for equals.

protected is wider than many think: it also includes the entire package. And in a subclass in another package, access is only possible through its own type.

The package is an underestimated border. If you group packages by function, such as rental and payment, instead of by layer, most classes can stay invisible to others.

Reflection can go past private with setAccessible. With modules, this works only if the package is opened. So private protects against mistakes, not against attackers in the same process.

Later narrowing breaks callers, widening does not. So everything that is public once is a long-term commitment.

## CODE Production example
An order whose list cannot be changed from outside. It is better than a getter that returns the inner list: the limit of ten positions cannot be avoided, and what the caller received does not change under its hands.
```java
final class Reservation {
    private static final int MAX_BIKES = 10;

    private final List<String> bikes = new ArrayList<>();
    private boolean confirmed;

    void add(String bikeCode) {
        requireOpen();
        if (bikes.size() == MAX_BIKES) {
            throw new IllegalStateException("at most " + MAX_BIKES + " bikes");
        }
        if (bikes.contains(Objects.requireNonNull(bikeCode))) {
            throw new IllegalArgumentException(bikeCode + " is already reserved");
        }
        bikes.add(bikeCode);
    }

    void confirm() {
        requireOpen();
        if (bikes.isEmpty()) {
            throw new IllegalStateException("nothing to confirm");
        }
        confirmed = true;
    }

    List<String> bikes() {
        return List.copyOf(bikes);              // a picture of now, unchangeable
    }

    private void requireOpen() {
        if (confirmed) {
            throw new IllegalStateException("already confirmed");
        }
    }
}
```

## TABLE This or that
| Aspect | Public field | Getter and setter | Business method |
| Rule can be kept | No | Hardly, at each place | Yes, in one place |
| Inside can be changed | No | Partly | Yes |
| Shows the intention | No | No | Yes |
| Choose when | Constants only | Data transfer, frameworks | Everything with rules |

## TEXT Level 4: Architect
The same border exists in the large. A service whose tables are read by others has a public field with the size of a database. Every change of a column needs a meeting. Offer an interface or events instead.

Enforce borders by technology and not by agreement. Java modules, separate Maven modules or tests with ArchUnit report when the payment part reaches into the inside of the rental part. Without this, every border becomes soft after a year.

Do not exaggerate. Data that only passes through, such as answers of an interface, has no rules to protect. A record with visible values is exactly right there.

## TEXT A design decision
The statistics team wants direct access to the table of rentals. Option one: grant reading rights. Option two: a view that contains only agreed columns. Option three: events that the team stores itself.

The team chooses option two. The view is a small public interface; behind it, the table may change. It was ready in a day. With several interested parties or a separate database, option three would be the better way, because evaluations would then no longer burden the rental.

## LIST Common mistakes
- Generating getters and setters for all fields. The rules wander to the callers. Only what is needed.
- Returning the inner list. Someone calls clear. Copy or view.
- Making something public for a test. It is used by others. Test through the public way.
- protected for convenience. It is visible in the whole package. private.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which access levels are there? | Four, with their range |
| Working | Are getters and setters encapsulation? | Only with rules; actions are better |
| Advanced | View or copy of a list? | Later changes, cost |
| Architect | How do you protect borders between modules? | Packages, modules, ArchUnit, no shared tables |

## LIST Remember
- private first, open later.
- Rules belong to the data.
- Actions instead of setters.
- Copies at the border.
- Whatever is public stays.
- A shared table is a public field.

# Questions

## THEORY MEDIUM
"All fields are private and have getters and setters, so the class is encapsulated." Is that right?
ANSWER: Hardly. If every field can be read and set, the inside is just as public as before, only with more code. Encapsulation means that the class guarantees its rules and hides how it works. With `account.setBalance(account.getBalance() - 10)`, the rule "not below zero" is at each caller. With `account.withdraw(10)`, it is in one place, can be tested, and can be made safe for several threads. For pure data containers without rules, getters are fine; a record is shorter.
WHY: Many frameworks used to demand getters and setters, which led to the habit. Today, most can work with constructors and records.

## MULTIPLE_CHOICE MEDIUM
A class is declared without any modifier: `class PriceTable`. Who can use it?
OPTIONS:
( ) Everyone, because public is the default
( ) Only classes in the same file
(*) Only classes in the same package
( ) The same package and all subpackages
ANSWER: Without a modifier, the visibility is package-private. Subpackages do not count: for Java, `shop.price` and `shop.price.tax` are two independent packages.
WHY: This level is useful and used too rarely: a package offers one public class, and the helpers behind it stay invisible.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> inner = new ArrayList<>(List.of("B-1"));
        List<String> view = Collections.unmodifiableList(inner);
        List<String> copy = List.copyOf(inner);
        inner.add("B-2");
        System.out.println(view.size() + " " + copy.size());
        try {
            view.add("B-3");
        } catch (UnsupportedOperationException e) {
            System.out.println("refused");
        }
        System.out.println(List.copyOf(copy) == copy);
    }
}
```
ANSWER: It prints `2 1`, `refused` and `true`. The view shows the original and therefore sees the new element. The copy is independent. Neither allows adding. `copyOf` recognises that a list is already unchangeable and returns the same one.
WHY: Both are only shallow: the elements themselves can still be changed if they are changeable. The third line depends on the implementation; the documentation says that a copy is generally not created in this case.

## CODING MEDIUM
Write a class for the temperature sensor of a bike battery. It takes measured values from -40 to 125 degrees, and gives the average of the last 10. No caller should be able to change the stored values.
ANSWER: The values lie in a private array that is used as a ring. The check happens when recording. Only the average is given out and not the array, so no copy is necessary.
WHY: With a getter for the array, any caller could change the values, because an array can never be made unchangeable. That it is a ring is a detail that could be replaced by a queue at any time.
EXAMPLE:
```java
final class TemperatureSensor {
    private final double[] recent = new double[10];
    private int count;                       // number of all values so far

    void record(double celsius) {
        if (!(celsius >= -40 && celsius <= 125)) {      // refuses NaN too
            throw new IllegalArgumentException("not plausible: " + celsius);
        }
        recent[count % recent.length] = celsius;
        count = count == Integer.MAX_VALUE ? recent.length : count + 1;
    }

    OptionalDouble average() {
        return Arrays.stream(recent, 0, Math.min(count, recent.length)).average();
    }
}
```

## SCENARIO MEDIUM
A class `Bike` with 25 public fields is used in 200 places. Someone sets `bike.status` directly, and nobody knows where wrong states come from. How do you introduce protection step by step?
ANSWER: I do not begin with 25 fields, but with `status`, because this hurts. First I write down which transitions are allowed: free to rented, rented to free, both to defective. Then I add methods such as `rent()` and `returnTo(station)` that check this, and have the development environment replace all direct writes with one temporary method `setStatus`. In it I log forbidden transitions with the calling place, without refusing them yet. After a week, I know the culprits and correct them. Then the method refuses, the setter disappears, and the field is private. I proceed field by field in this way; reading accesses are harmless and come last. ArchUnit or a review prevents new public fields.
WHY: If the check refused at once, errors that had been hidden so far would become failures in production. First make visible, then enforce.

# Subtopic: Object-oriented programming › Abstraction: abstract classes and interfaces

# Lesson

## TEXT Big picture
Abstraction means saying what something can do without saying how. An interface is such a promise: every lock can open, no matter whether by Bluetooth or by a key. An abstract class is a half-finished class: it already contains common code, and subclasses fill the gaps. Without abstraction, each part of a program would know the details of all others, and exchanging a supplier would become a conversion of the whole building.

## TEXT Level 1: Basics
Think of a power socket. The lamp does not know whether the electricity comes from the sun or from coal. The socket is an agreement between two sides that do not know each other: the interface.

An abstract class is more like a cake mix: most things are there, you add eggs and milk. The packet alone is not a cake. Our example: locks and payment providers of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Interface | Promise without a state | interface Lock |
| implements | Class keeps the promise | BleLock implements Lock |
| Abstract class | Cannot be created itself | abstract class Export |
| Abstract method | Must be filled by the subclass | abstract String row() |
| Default method | Method with content in an interface | default boolean isEmpty() |
| Functional interface | Exactly one abstract method | Comparator |
| Contract | What is promised in words | Never returns null |

## CODE First example
The service knows only the promise. In a test, a small lambda can take the place of the real lock.
```java
interface Lock {
    boolean open(String bikeCode);
}

class Unlocking {
    private final Lock lock;

    Unlocking(Lock lock) {
        this.lock = lock;
    }

    String unlock(String bikeCode) {
        return lock.open(bikeCode) ? "have a good ride" : "please try again";
    }
}

System.out.println(new Unlocking(code -> code.startsWith("B-")).unlock("B-7"));   // have a good ride
```

## STEPS Level 2: Working knowledge
Choosing and designing:
1. Start without abstraction if there is only one kind and no border.
2. Take an interface when there are several kinds, or when something lies outside: database, provider, clock.
3. Write it from the view of the user: what do they need? Not: what can the provider do?
4. Keep it small. Three methods are easier to implement than fifteen.
5. Describe the contract: null, exceptions, repeated calls, threads.
6. Take an abstract class if closely related classes share state or a sequence.
7. Both together are possible: interface for the outside, abstract class as a help inside.
8. Add a default method if an interface already has many users.

## DIAGRAM A promise between two sides
Rental service -> Payment (interface) : uses
CardProvider -> Payment (interface) : implements
InvoiceProvider -> Payment (interface) : implements
TestPayment -> Payment (interface) : implements
CardProvider -> HTTP call : detail
HTTP call -> External provider : over the network

## TEXT Level 3: Advanced
Interfaces have grown. Since Java 8 they have default and static methods, since Java 9 private ones. They still have no fields for objects; each field is automatically public, static and final. So the most important difference that remains is: state and constructors exist only in classes.

If a class inherits the same default method from two interfaces, it must decide, for example with Lock.super.describe(). If a method comes from a parent class and from an interface, the class always wins. Therefore a default method for equals or toString is forbidden, because it would never be used.

The template method is the classic use of abstract classes: the parent determines the sequence, the subclasses fill in steps. Make the sequence final. Often, a parameter with a function is simpler today than a subclass.

Leaky abstractions let details shine through. If the method pay throws an SQLException, everyone knows about the database. If an interface for storing has the method flushSession, it is no longer one. Translate errors into the language of the interface.

A wrong abstraction is more expensive than duplicated code. Two pieces of code that only look similar by chance pull at the common class in different directions, and it fills up with switches. Wait for the third example.

A sealed interface limits who may implement it. This is good for closed sets inside your program, but not for extension points.

## CODE Production example
A fixed sequence with replaceable parts. It is better than copying the export for each format: headers, counting and the order are correct once, and a format only describes how a line looks. The interface is small enough to be written quickly.
```java
interface RowFormat<T> {
    String header();

    String row(T item);

    default String footer(long rows) {
        return "";
    }
}

final class Exporter {
    private Exporter() {}

    static <T> long export(Iterable<T> items, RowFormat<? super T> format, Appendable out) {
        long rows = 0;
        try {
            out.append(format.header()).append('\n');
            for (T item : items) {
                out.append(format.row(item)).append('\n');
                rows++;
            }
            String footer = format.footer(rows);
            if (!footer.isEmpty()) {
                out.append(footer).append('\n');
            }
        } catch (IOException e) {
            throw new UncheckedIOException("export stopped after " + rows + " rows", e);
        }
        return rows;
    }
}
```

## TABLE This or that
| Aspect | Interface | Abstract class |
| State in fields | No | Yes |
| Constructor | No | Yes |
| How many per class | Any number | One |
| Later addition | Default method | Normal method |
| As a lambda | If one abstract method | No |
| Choose when | Ability, border, exchangeable | Shared state, close relatives |

## TEXT Level 4: Architect
The most important interfaces lie at the borders of the application. In the ports and adapters design, the core defines what it needs, and the adapters for database, messages and providers fill this in. The arrow of dependency points inwards. So the core can be tested in milliseconds, and changing the provider concerns one class.

Do not promise exchangeability that nobody needs. An interface over the database that hides everything special also takes away the good abilities of PostgreSQL. Projects rarely change their database.

An interface that others implement is hard to change: each new method breaks them. If others only call it, each removed method breaks them. Plan for which of the two it is.

## TEXT A design decision
The team connects its first payment provider. Option one: use the provider's library directly in the service. Option two: a small interface with two methods and one adapter. Option three: a general framework for any provider.

The team chooses option two. Tests need a replacement anyway, and the language of the provider stays out of the rules of the business. Option three would be guesswork: only the second provider will show what they have in common. For a prototype of two weeks, option one would have been all right.

## LIST Common mistakes
- One interface per class with the ending Impl. No second kind far and wide. Create it when needed.
- Interfaces with 20 methods. Implementers throw exceptions for half of it. Divide.
- Details of the technology in the signature. Not exchangeable. Own types and errors.
- An abstract class only as a store for helpers. Uses up the only parent. A separate class.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Interface or abstract class? | State, number, ability |
| Working | Why are there default methods? | Extending without breaking |
| Advanced | Two interfaces with the same default method? | Decide yourself, class wins |
| Architect | Where do interfaces belong? | Borders, direction of dependency |

## LIST Remember
- What, not how.
- The user determines the interface.
- Small promises are easy to keep.
- State needs a class.
- The class wins against the default method.
- Rather duplicate than abstract wrongly.

# Questions

## THEORY MEDIUM
Why were default methods introduced in interfaces, and what are they not intended for?
ANSWER: So that existing interfaces can be extended without breaking all implementations. With Java 8, `Collection` was to get the method `stream()`; without default methods, every collection written by anyone in the world would no longer have compiled. They are also suited for comfortable methods that can be expressed by the others, such as `Comparator.reversed()`. They are not intended for sharing state or replacing abstract classes: an interface has no fields for objects.
WHY: A default method is only a guess that works for everyone. For special classes it may be slow or wrong, so its behaviour must be documented and be possible to override.

## THEORY HARD
A class implements two interfaces that both have `default String describe()`. What happens? What if there is also a parent class with `describe()`?
ANSWER: With only the two interfaces, the class does not compile until it overrides `describe()` itself. In it, one can choose one of the two: `return Lock.super.describe();`. If a parent class brings the method, it wins without a message, even if it is abstract there. If one of the interfaces extends the other, the more special one wins.
WHY: "The class wins" protects old code: when an interface gets a new default method, the behaviour of existing classes that already have such a method does not change. This also avoids the problem of multiple inheritance with state, since interfaces have none.

## MULTIPLE_CHOICE MEDIUM
Which of the following can an interface in Java 21 not contain?
OPTIONS:
(*) A private field for each object
( ) A private method with content
( ) A static method with content
( ) A nested record
ANSWER: Fields in an interface are always `public static final`, thus constants of the interface and not a state of an object. Private methods have existed since Java 9, static ones since Java 8, and nested types were always allowed.
WHY: This is precisely the remaining border to the abstract class: whoever needs state or a constructor needs a class.

## MULTIPLE_CHOICE HARD
You want to give all implementations of your interface `Shape` a useful `toString` and write `default String toString() { ... }`. What happens?
OPTIONS:
( ) It works, unless a class overrides `toString` itself
( ) It compiles, but the version from `Object` is always used
(*) It does not compile, because methods of `Object` cannot be default methods
( ) It works only if the interface is `sealed`
ANSWER: The compiler refuses default methods that override `equals`, `hashCode` or `toString`. Each class inherits these from `Object`, and the class wins against the interface, so such a method could never be used.
WHY: The solution is a method with a name of its own, such as `describe()`, an abstract class with `toString`, or records, which bring a usable one.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
public class Main {
    interface Bell { default String sound() { return "ring"; } }
    interface Horn { default String sound() { return "honk"; } }

    static class CityBike implements Bell, Horn {
        public String sound() { return Bell.super.sound() + "+" + Horn.super.sound(); }
    }

    static class Base { public String sound() { return "silence"; } }
    static class Old extends Base implements Bell { }

    public static void main(String[] args) {
        System.out.println(new CityBike().sound());
        System.out.println(new Old().sound());
        Bell bell = new Bell() { };
        System.out.println(bell.sound());
    }
}
```
ANSWER: It prints `ring+honk`, `silence` and `ring`. `CityBike` must decide and here uses both. In `Old`, the method of the parent class wins against the default method. The anonymous class does not need to fill anything, because `Bell` has no abstract method.
WHY: `Bell.super.sound()` works only for interfaces that the class itself names behind `implements`. One cannot reach over several levels in this way.

## CODING MEDIUM
Tests should not have to wait for real time. Write an interface for waiting, a real implementation, and one for tests that only notes how long would have been waited. Use it in a method that tries something up to three times.
ANSWER: The interface has one method, so a lambda is enough for simple cases. The retry method gets it passed in. In the test, the noted times are checked, and the test runs in milliseconds.
WHY: The same trick exists in the JDK for the time: `Clock`. Time, chance and the network are the most common reasons for slow or flaky tests, and a small interface at this border solves it.
EXAMPLE:
```java
interface Pause {
    void sleep(Duration duration) throws InterruptedException;

    static Pause real() {
        return duration -> Thread.sleep(duration.toMillis());
    }
}

static final class RecordingPause implements Pause {
    final List<Duration> waited = new ArrayList<>();

    @Override
    public void sleep(Duration duration) {
        waited.add(duration);
    }
}

static <T> T retry(Callable<T> action, Pause pause) throws Exception {
    for (int attempt = 1; ; attempt++) {
        try {
            return action.call();
        } catch (IOException e) {               // only errors of the network are worth another try
            if (attempt == 3) {
                throw e;
            }
            pause.sleep(Duration.ofMillis(100L << attempt));
        }
    }
}
```

## SCENARIO MEDIUM
In a project, each of 120 service classes has an interface, always with exactly one implementation `...Impl`. Someone proposes deleting them all. How do you decide?
ANSWER: I ask for each interface what it is good for. Three reasons are valid: there is or will soon be a second kind; it lies at a border to the outside, such as payment or storage; or it separates modules, so that one does not see the inside of the other. For the rest, the interface is only a second file that must be changed as well. Earlier reasons no longer count: Mockito can replace classes, and Spring can create proxies for classes. I would not delete them all at once, but settle a rule for new classes and remove the superfluous ones when a class is being worked on anyway. The development environment does this safely. At the borders I check whether the interfaces really speak the language of the user or only repeat the provider's methods.
WHY: Both extremes cost: without borders, details spread; with an interface for everything, nobody recognises the important borders any more.

# Subtopic: Object-oriented programming › static, final and this

# Lesson

## TEXT Big picture
Three small words answer three questions. static: does this belong to the class or to each object? final: may this be changed or replaced? this: which object is meant right now? They look like details of the syntax, but they decide on testability, on safety with several threads, and on how easily a program can be understood. Many long searches for errors end at a static field that somebody changed.

## TEXT Level 1: Basics
Think of a school class. The timetable on the wall exists once for all: static. Each pupil has their own exercise book: a normal field. What is written with a permanent marker stays: final. And "I" means a different child, depending on who is speaking: this.

If a child changes the timetable, it is changed for all. Our example: bikes with an own code and a common limit for the battery.

## TABLE Key terms
| Term | Meaning | Small example |
| static field | Exists once per class | Bike.count |
| static method | Call without an object | Math.max |
| final variable | Assigned once | final int limit |
| final method, class | Cannot be overridden, extended | String |
| Constant | static final, fixed value | MAX_SPEED |
| Effectively final | Never assigned again, without the word | Usable in lambdas |
| this | The current object | this.code = code |

## CODE First example
The counter exists once for all bikes, the code once per bike. this distinguishes the field from the parameter with the same name.
```java
class Bike {
    static final int MIN_BATTERY = 15;      // constant for all
    private static int created;             // once per class

    private final String code;              // once per object, never changed

    Bike(String code) {
        this.code = code;                   // field = parameter
        created++;
    }

    static int created() {                  // no this here
        return created;
    }
}

new Bike("B-1");
new Bike("B-2");
System.out.println(Bike.created());         // 2
```

## STEPS Level 2: Working knowledge
When to use what:
1. static methods for pure calculations that need no state: Prices.round(cents).
2. static final for constants, with a telling name in capital letters.
3. static for factory methods: Rental.start(...).
4. Never use static for a state that changes, except in very justified cases.
5. Make fields final if they do not change. The compiler then checks the constructor.
6. For local variables, final is a matter of taste; agree on it in the team.
7. Classes that are not planned for extension: final.
8. Use this if names are the same, to call another constructor with this(...), and to return the object for chained calls.

## DIAGRAM What belongs to whom
Class Bike -> static created : exists once
Class Bike -> static MIN_BATTERY : exists once
Bike B-1 -> Class Bike : is an object of
Bike B-2 -> Class Bike : is an object of
Bike B-1 -> code B-1 : own field
Bike B-2 -> code B-2 : own field

## TEXT Level 3: Advanced
final protects the reference, not the object. A final list can still be filled. Only an unchangeable object behind it makes it really constant: List.of(...).

final fields have a special guarantee in the memory model. If an object was fully constructed and this was not given away before, all threads see the final fields correctly, even without locks. Without final, another thread may in theory see the object but still 0 in the field.

Constants are copied when compiling. If class A uses the constant B.LIMIT, its value stands directly in the bytecode of A. If you change B and only compile B, A continues with the old value. A complete build solves it; with libraries it is a real trap.

Static methods are not overridden but hidden. A call through a variable, bike.created(), only looks at the type of the variable and even works with null. Always write the class name.

Static state lives as long as its class loader, normally until the program ends. A static map without a limit is therefore the most common memory leak. In tests, it survives from one test to the next.

A static field exists once per class loader and not once in the world. With five copies of a service, there are five counters.

A synchronized static method locks the class object, a normal one locks this. These are two different locks, and they do not protect each other.

## CODE Production example
An unchangeable class with methods that return a changed copy. It is better than setters: the object can be shared among threads without locks, used as a key, and nobody can change it behind your back. The time comes from a Clock and not from a static call.
```java
final class Settings {
    static final Settings DEFAULT = new Settings(30, List.of("de"));

    private final int maxMinutes;
    private final List<String> languages;

    private Settings(int maxMinutes, List<String> languages) {
        if (maxMinutes <= 0) {
            throw new IllegalArgumentException("maxMinutes must be positive: " + maxMinutes);
        }
        this.maxMinutes = maxMinutes;
        this.languages = List.copyOf(languages);
    }

    Settings withMaxMinutes(int minutes) {
        return new Settings(minutes, languages);
    }

    Settings withLanguages(String... codes) {
        return new Settings(maxMinutes, List.of(codes));
    }

    boolean isTooLong(Instant start, Clock clock) {
        return Duration.between(start, clock.instant()).toMinutes() > maxMinutes;
    }

    @Override
    public String toString() {
        return maxMinutes + " minutes, " + languages;
    }
}
```

## TABLE This or that
| Aspect | static method | Method of an object | Singleton from a framework |
| Needs an object | No | Yes | Yes, one common |
| Replaceable in tests | Hardly | Yes | Yes |
| State | Should have none | Own fields | Common, careful with threads |
| Choose when | Pure calculation | Behaviour with data | Services with dependencies |

## TEXT Level 4: Architect
Static state is a hidden dependency. The signature of a method does not say that it reads a global configuration, and two tests in parallel influence each other. Give dependencies visibly through the constructor; a framework ensures that there is only one object.

In a system with several instances, everything that lies in static fields is local. Counters, locks and caches there are different on each server. What must be common belongs in the database or in Redis.

Unchangeable objects as the rule simplify everything: threads, caches, debugging. The costs for additional copies are small in nearly all business applications. Exceptions, such as large pictures, are recognised by measuring.

## TEXT A design decision
Exchange rates are needed everywhere and change every hour. Option one: a static field that a job overwrites. Option two: a class RateProvider with one object that is passed in. Option three: fetch the rates from the database each time.

The team chooses option two. Inside is a volatile reference to an unchangeable map, which the job replaces as a whole. Tests pass in fixed rates. Option one would work just as fast, but would make each test dependent on the order. Option three would be right if every server had to change over at exactly the same moment.

## LIST Common mistakes
- Changeable static fields. Tests and threads disturb each other. Pass in objects.
- Believing that a final list cannot be changed. It can. List.of or copyOf.
- Helper classes with static methods that open connections. Not replaceable. Make it a service.
- Forgetting this: code = code. The field stays null. this.code = code, and final reports it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why can a static method not use this? | No object at the call |
| Working | Does final make an object unchangeable? | No, only the reference |
| Advanced | What does final mean for threads? | Safe visibility after the constructor |
| Architect | What is wrong with static state? | Hidden dependency, tests, several servers |

## LIST Remember
- static belongs to the class, the rest to the object.
- final fixes the arrow, not the target.
- final fields are safe for threads.
- Static state is a hidden dependency.
- Constants are copied into other classes.
- Unchangeable is a good default.

# Questions

## THEORY MEDIUM
`private final List<String> names = new ArrayList<>();` Is this field unchangeable? How do you make it so?
ANSWER: No. `final` only prevents the field from pointing to another list. `names.add("x")` still works. For real unchangeability, one needs an unchangeable list, `List.copyOf(input)` in the constructor, and elements that cannot be changed either. In addition, the class should be `final` or have a private constructor, so that no subclass adds a changeable state.
WHY: `Collections.unmodifiableList(input)` would be only a view: whoever still holds the original list can change it. The copy cuts this connection.

## THEORY HARD
What guarantee do `final` fields give when an object is passed on to another thread without a lock? When is the guarantee lost?
ANSWER: The Java memory model guarantees: once the constructor has finished, every thread that sees the object sees the correct values of its `final` fields, and also everything that was reachable through them at this moment. No `synchronized` or `volatile` is needed for this. With normal fields, another thread could see the object already but still the default values. The guarantee is lost if `this` leaves the constructor before its end, for example by registering a listener or starting a thread.
WHY: This is why immutable classes such as `String` can be shared freely. The guarantee concerns the content of the object. Whether another thread sees the newest reference to the object is a different question; for this one needs `volatile` or something similar.

## MULTIPLE_CHOICE MEDIUM
`class Shop { static String name() { return "bikes"; } }`. What does `Shop s = null; System.out.println(s.name());` do?
OPTIONS:
( ) It throws a `NullPointerException`, because `s` is null
( ) It does not compile, because static methods need the class name
( ) It prints `null`, because there is no object
(*) It prints `bikes`, because only the type of the variable counts
ANSWER: For static methods, the compiler replaces the variable with its type, that is, `Shop.name()`. The object is not needed and not looked at.
WHY: That it works does not make it good: readers assume a normal method. Development environments warn about it. The example also shows why static methods are not polymorphic.

## MULTIPLE_CHOICE HARD
A library contains `public static final int MAX = 10;`. Your program uses `Limits.MAX`. The library is updated to `MAX = 20`, and you only replace the jar without compiling again. Which value does your program use?
OPTIONS:
( ) 20, because static fields are read when the class is loaded
(*) 10, because the compiler copied the constant into your class
( ) It fails with an `IncompatibleClassChangeError`
( ) 20 from the second access on, as soon as the JIT compiler is working
ANSWER: A `static final` field of a primitive type or `String` with a constant value is a compile-time constant. Its value is written directly into the bytecode of the user, and the field is not read at all.
WHY: Whoever wants to avoid this in a library offers a method, `Limits.max()`, or initialises with something that is not a constant, for example `Integer.valueOf(10)`.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
public class Main {
    private static int total;
    private int own;

    Main add(int n) {
        this.own += n;
        total += n;
        return this;
    }

    static void rename(String name) {
        name = "changed";
    }

    public static void main(String[] args) {
        Main a = new Main().add(1).add(2);
        Main b = new Main().add(10);
        System.out.println(a.own + " " + b.own + " " + total);
        final StringBuilder text = new StringBuilder("x");
        text.append("y");
        String name = "old";
        rename(name);
        System.out.println(text + " " + name);
    }
}
```
ANSWER: It prints `3 10 13` and `xy old`. `own` exists per object, `total` once for all. `add` returns the same object, so calls can be chained. The `final` variable `text` cannot get another object, but its object can change. `rename` only changes its own copy of the reference.
WHY: The field `total` would be unsafe with several threads: `+=` consists of reading, adding and writing.

## CODING MEDIUM
Write a class that hands out ascending numbers, starting at 1, also with many threads at once. Do not use a static field, and explain why.
ANSWER: The counter is a field of an object, and an `AtomicLong` makes the step indivisible. Whoever needs the numbers gets the object passed in. A static counter would exist invisibly for the whole program: two tests would influence each other, and there could never be two independent sequences.
WHY: The numbers are unique only within one process and start again at 1 after a restart. With several servers, a sequence of the database or a UUID is needed.
EXAMPLE:
```java
final class NumberSequence {
    private final AtomicLong last = new AtomicLong();

    long next() {
        return last.incrementAndGet();
    }
}
```

## SCENARIO MEDIUM
Tests succeed individually but fail together, and it depends on the order which ones. In the code you find `public static User currentUser`. What do you do?
ANSWER: The field survives from one test to the next: a test logs someone in, and the next one expects nobody. In production it is even worse, because with several requests at the same time, one sees the user of another. This is a security problem and not only one of tests, so I report it and give it priority. As an immediate measure, I check whether it can happen in production, and reset the field in the tests after each run. The actual solution: the user is passed on as a parameter or comes from an object that belongs to the request; in Spring this is the `SecurityContext`, which is kept per request. I proceed from the outside inwards, until nobody reads the field any more, and then delete it. Finally I look for further changeable static fields, for example with an ArchUnit rule.
WHY: Tests that depend on the order are often the first visible sign of an error with threads. Setting a fixed order would hide the sign and leave the error.

# Subtopic: Object-oriented programming › Inner, nested and anonymous classes

# Lesson

## TEXT Big picture
Java allows declaring a class inside another. This is useful if the small class is only meaningful together with the large one, such as an entry of a map or a builder. Without this possibility, there would be many tiny files, and helpers would be visible to all. There are four kinds: static nested, inner, local and anonymous. The difference between the first two is small in writing, one word, and large in effect.

## TEXT Level 1: Basics
Think of a company building. A static nested class is a separate firm that rents a room in it: same address, own life. An inner class is an employee: without the company they do not exist, and they know its secrets.

An anonymous class is a day labourer: hired on the spot for one job, without a name plate. Lambdas have taken over most of these jobs. Our example: the parts of a station in a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Static nested class | Inside, but independent | Map.Entry, Builder |
| Inner class | Has a hidden reference to the outer object | class Dock in Station |
| Local class | Declared in a method | Rare |
| Anonymous class | Without a name, created at once | new Runnable() { ... } |
| Outer.this | The outer object | Station.this |
| Captured variable | Local value used inside | Must be effectively final |

## CODE First example
The dock is an inner class: it belongs to one particular station and can read its name. The record is always static, so it stands on its own.
```java
class Station {
    private final String name;

    Station(String name) {
        this.name = name;
    }

    class Dock {                                   // inner: knows its station
        private final int number;

        Dock(int number) {
            this.number = number;
        }

        String label() {
            return name + "-" + number;            // reads the field of the station
        }
    }

    record Address(String street, String city) {}  // static nested: independent
}

Station mitte = new Station("Mitte");
Station.Dock dock = mitte.new Dock(4);
System.out.println(dock.label());                  // Mitte-4
System.out.println(new Station.Address("Hauptstr. 1", "Berlin").city());
```

## STEPS Level 2: Working knowledge
Which kind to use:
1. Ask first whether the class makes sense alone. If yes, it gets its own file.
2. If it only belongs to the outer class: nested, and always write static first.
3. Remove static only if each object really belongs to one outer object and needs it.
4. For a behaviour with one method: a lambda.
5. For several methods or own fields, only at this place: an anonymous class.
6. For small intermediate data in a method: a local record.
7. Records, enums and interfaces inside a class are always static.
8. Private nested classes are a good way to hide details.

## DIAGRAM Who holds whom
Inner class object -> Outer object : hidden reference
Anonymous class object -> Outer object : usually
Lambda -> Outer object : only if used
Static nested object -> Own fields : nothing else
Outer object -> Large list : keeps in memory
Outer object -> Static nested object : may use it

## TEXT Level 3: Advanced
The compiler turns each nested class into a file of its own, such as Station$Dock.class. An anonymous class is called Station$1. If you see such names in a stack trace or heap dump, you know where to look.

The hidden reference has consequences. As long as the inner object lives, the outer one cannot be cleaned up. A listener as an anonymous class keeps the entire window with all its data in memory. Since JDK 18, the compiler leaves out the reference if it is not used, but do not rely on this. A lambda only takes along this if it really uses it.

Serialization of inner classes takes the outer object along, and fails if this cannot be serialized. Libraries for JSON cannot create inner classes, because they do not know an outer object.

Local variables that are used inside must be effectively final. The reason: their value is copied, and the method can long be finished when the code runs. If the variable could change afterwards, there would be two different truths. Fields can be changed, because they are reached through the object.

this means something different: in an anonymous class it means the anonymous object, in a lambda the surrounding one.

A static nested class with a private static field is an elegant way to create something only at the first use: the JVM loads the nested class only then, exactly once and safely for threads.

## CODE Production example
A builder as a static nested class. It is better than a constructor with six values: each value has a name, the check is in one place, and the finished object is unchangeable. Because the class is nested, it can call the private constructor.
```java
final class SearchRequest {
    private final String city;
    private final int radiusMeters;
    private final boolean electricOnly;

    private SearchRequest(Builder builder) {
        this.city = builder.city;
        this.radiusMeters = builder.radiusMeters;
        this.electricOnly = builder.electricOnly;
    }

    static Builder in(String city) {
        return new Builder(city);
    }

    @Override
    public String toString() {
        return city + " " + radiusMeters + "m" + (electricOnly ? " electric" : "");
    }

    static final class Builder {
        private final String city;              // required, therefore in the constructor
        private int radiusMeters = 500;
        private boolean electricOnly;

        private Builder(String city) {
            this.city = Objects.requireNonNull(city);
        }

        Builder radiusMeters(int meters) {
            this.radiusMeters = meters;
            return this;
        }

        Builder electricOnly() {
            this.electricOnly = true;
            return this;
        }

        SearchRequest build() {
            if (radiusMeters < 50 || radiusMeters > 5_000) {
                throw new IllegalArgumentException("radius must be 50 to 5000: " + radiusMeters);
            }
            return new SearchRequest(this);
        }
    }
}
```

## TABLE This or that
| Aspect | Static nested | Inner | Anonymous | Lambda |
| Reference to the outer object | No | Yes | Usually | Only if used |
| Name | Yes | Yes | No | No |
| Several methods | Yes | Yes | Yes | No |
| this means | Itself | Itself | Itself | The outer object |
| Choose when | Default for helpers | Belongs to one outer object | Several methods, once | One method |

## TEXT Level 4: Architect
Nested classes are a question of order. They show the reader: this belongs together, and you do not need it elsewhere. If the file grows beyond a few hundred lines, or if others import the nested class, it is time to give it its own file.

In public interfaces, nested types are part of the name: Map.Entry can never be moved. Decide carefully there.

Hidden references are a frequent cause of memory leaks in applications that run for weeks. A rule helps: nested classes are static unless a reason stands beside them. Error Prone and SonarQube check this automatically.

## TEXT A design decision
A desktop application registers listeners as anonymous classes at a global event bus. After a day it needs 4 gigabytes. Option one: more memory and a restart at night. Option two: remove the listener when closing the window. Option three: the bus holds only weak references.

The team chooses option two, with a common base for windows that removes all registered listeners when closing. This is clear and testable. Option three sounds comfortable, but with weak references a listener can disappear at any moment if nobody else holds it, and such errors are hard to find.

## LIST Common mistakes
- Forgetting static. Each object drags the outer one along. Static as the default.
- Inner classes for JSON. The library cannot create them. Static or a record.
- Expecting that this in an anonymous class means the outer object. Outer.this.
- Not removing listeners. Memory grows. Remove when closing.
- Nested classes with 500 lines. Nobody finds them. A file of their own.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which kinds are there? | Four, with one use each |
| Working | Why static nested by default? | No hidden reference, independent |
| Advanced | Why must captured variables be effectively final? | Copied value, later execution |
| Architect | How do inner classes cause memory leaks? | Reference to the outer object, long-lived listeners |

## LIST Remember
- Static nested is the default.
- An inner class holds its outer object.
- One method: lambda.
- this in a lambda is the outer this.
- Captured values are copies.
- Records and enums are always static.

# Questions

## THEORY MEDIUM
What differences are there between an anonymous class and a lambda expression, apart from the length?
ANSWER: A lambda works only for interfaces with exactly one abstract method; an anonymous class can implement several methods, extend a class and have its own fields. `this` in a lambda means the surrounding object, in an anonymous class the anonymous object itself. An anonymous class gets a `.class` file of its own when compiling; a lambda is created only while running, and without captured values the JVM can use the same object again. In addition, an anonymous class may declare a variable with the same name as an outer one, a lambda may not.
WHY: The common mistake is to regard a lambda only as a shorter way of writing. When converting old code, the meaning of `this` and `toString()` changes.

## MULTIPLE_CHOICE MEDIUM
Why does this not compile? `int count = 0; list.forEach(x -> count++);`
OPTIONS:
(*) A captured local variable must not be changed, because the lambda works with a copy
( ) `forEach` allows no expressions that return a value
( ) `count` would first have to be declared as `static`
( ) A lambda has no access at all to variables outside of it
ANSWER: The lambda can run later or in another thread, when the method with its variable no longer exists. That is why the value is copied, and Java demands that it never changes.
WHY: An array with one place or an `AtomicInteger` gets around the rule, but is usually the wrong way. `list.size()`, `count()` or `reduce` express what is meant.

## CODE_OUTPUT HARD
What does this program print?
```java
import java.util.function.Supplier;

public class Main {
    @Override public String toString() { return "outer"; }

    void run() {
        Supplier<String> lambda = () -> this.toString();
        Supplier<String> anonymous = new Supplier<>() {
            @Override public String get() { return this + "/" + Main.this; }
            @Override public String toString() { return "inner"; }
        };
        System.out.println(lambda.get() + " " + anonymous.get());
        System.out.println(anonymous.getClass().getName());
    }

    public static void main(String[] args) {
        new Main().run();
    }
}
```
ANSWER: It prints `outer inner/outer` and `Main$1`. In the lambda, `this` is the `Main` object. In the anonymous class, `this` is the anonymous object, and the outer one is reached by `Main.this`. The first anonymous class in `Main` gets the name `Main$1`.
WHY: The number depends on the order in the source code. So never use such names in configurations or stored data.

## CODING MEDIUM
Write a simple linked list with `add` and an iterator, so that it can be used in a for-each loop. Decide for the node and the iterator whether they should be static.
ANSWER: The node needs nothing from the list and is a `static` nested class; otherwise each node would have a superfluous reference. The iterator begins at the first node of the list; as an anonymous class it can read it directly. Both are invisible from outside.
WHY: With `tail`, adding takes O(1). A real iterator should also notice changes during the loop (`ConcurrentModificationException`); this is left out here.
EXAMPLE:
```java
final class SimpleList<E> implements Iterable<E> {
    private static final class Node<E> {
        final E value;
        Node<E> next;

        Node(E value) {
            this.value = value;
        }
    }

    private Node<E> head;
    private Node<E> tail;

    void add(E value) {
        Node<E> node = new Node<>(value);
        if (head == null) {
            head = node;
        } else {
            tail.next = node;
        }
        tail = node;
    }

    @Override
    public Iterator<E> iterator() {
        return new Iterator<>() {
            private Node<E> next = head;

            @Override
            public boolean hasNext() {
                return next != null;
            }

            @Override
            public E next() {
                if (next == null) {
                    throw new NoSuchElementException();
                }
                E value = next.value;
                next = next.next;
                return value;
            }
        };
    }
}
```

## SCENARIO MEDIUM
A colleague moves the class `Address` into the class `Customer`, "because it only belongs there". Since then, reading JSON fails with a message that no suitable constructor was found. What is the reason, and what do you recommend?
ANSWER: The class was probably written without `static`. So it is an inner class, and its constructor secretly demands a `Customer` as the first parameter. The library does not know which one, and cannot create the object. `static class Address` solves it at once; a `record Address(...)` is better still, because it is always static and also unchangeable. Whether it should be nested at all is a separate question: if other classes import `Customer.Address`, it deserves its own file. In addition, I add a small test that reads a customer from JSON and writes it back, because this error only shows while running. A rule in the static check, "nested classes should be static", would have reported it in the review.
WHY: The message leads in the wrong direction, because in the source code one sees a constructor without parameters. In the bytecode, the hidden parameter is there; `javap` shows it.
