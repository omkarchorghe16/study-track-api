# Topic: Programming and Language Fundamentals

# Lesson

## TEXT Big picture
A backend is a program that runs for months, serves many users at the same time and must not lose their data. Frameworks change every few years, but the basics below them stay: how data is kept in memory, how code is divided, what happens when something fails, and what happens when two requests arrive at once. Developers who skip these basics can build a feature, but cannot explain why it is slow, why it sometimes gives a wrong result, or why the memory fills up.

## TEXT Level 1: Basics
Think of a bicycle workshop. You need shelves where each part is found quickly, people with clear tasks, a plan for a broken delivery, and a rule for when two people want the same tool. At the end of the day, somebody puts away what is no longer needed.

These are the subjects of this topic. Our example is the backend of a bike rental with 300 stations in a city.

## TABLE Key terms
| Term | Meaning | In the bike rental |
| Data structure | A way of arranging data in memory | Map from bike number to bike |
| Object | Data together with the actions on it | A rental that can be ended |
| Exception | A signal that a step could not be done | Payment not reachable |
| Thread | One line of work in a program | One request being served |
| Heap | Memory for objects | All open rentals |
| Refactoring | Better structure, same behaviour | Price rules in one class |

## STEPS Level 2: Working knowledge
How the basics meet in one request, "return bike 17 at station 4":
1. A thread of the server takes the request.
2. The input is checked. An unknown station is an error of the caller.
3. The rental is found by its key, not by searching a list.
4. The object Rental calculates the price and closes itself.
5. If two returns for the same bike arrive, only one may win.
6. If saving fails, the caller gets a clear answer, and the log gets the details.
7. The objects of this request become garbage and are cleaned up.

## DIAGRAM One request and the basics
Request -> Input check : error handling
Input check -> Rental lookup : data structure
Rental lookup -> Rental object : object design
Rental object -> Shared state : concurrency
Shared state -> Answer : saved once
Answer -> Garbage collector : objects are free

## TEXT Level 3: Advanced
Most hard errors sit between these subjects. A map that is changed by two threads can lose entries. A cache without a limit is a data structure problem that shows up as a memory problem. An exception that is swallowed leaves an object half changed.

So learn to ask for each piece of code: how large can this get, who else can touch it, and what state remains if the next line fails?

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Which collection should I use here? | Data structures |
| Where does this rule belong? | Object oriented design |
| What do I do if this call fails? | Error handling |
| Why is the number sometimes wrong? | Concurrency basics |
| Why does memory keep growing? | Memory and runtime |
| How do I change this mess safely? | Clean code and refactoring |

## TEXT Level 4: Architect
At a higher level, the same questions return in a larger form. A hash map becomes a key-value store, a lock becomes a database constraint, an exception becomes a failed call between services. Those who understand the small form recognise the large one.

The choice of language matters less than people think. Its memory model, its way of handling many connections and the knowledge of the team count more than its speed in a small test.

## TEXT A design decision
The service must know which bikes are free at each station. Option one: ask the database each time. Option two: keep a map in memory. Option three: both, with the database as the truth.

With 300 stations and a few requests per second, the team takes option one. It is simple and always right, also when the service runs on three servers. A map in memory would be faster but different on each server. If the app asked thousands of times per second, a shared cache would be added.

## LIST Common mistakes
- Learning a framework without the basics. The first strange error cannot be explained. Read what lies below.
- Optimising by feeling. The slow part is elsewhere. Measure first.
- Keeping state in fields of a shared object. Requests mix their data. Keep it in local variables or the database.
- Copying code that works by chance. Nobody dares to change it. Understand it first.

## LIST Remember
- How large can it get?
- Who else can touch it?
- What remains if the next line fails?
- Put a rule where its data is.
- Measure before you optimise.
- Small forms return as large ones.

# Subtopic: Data structures

# Lesson

## TEXT Big picture
A data structure is a way of arranging data in memory so that certain questions are answered quickly. The same data can be found in one step or in a million steps, depending on the structure. Early programs mostly used arrays and searched from beginning to end; with a few entries, nobody notices. With a million entries and a hundred requests per second, the choice decides whether the service answers at all.

## TEXT Level 1: Basics
Think of finding a person. In a queue you have to look at each face. In a phone book, sorted by name, you open it in the middle and halve the rest again and again. With a cloakroom ticket, you go straight to hook 52.

A list is the queue, a sorted tree is the phone book, and a hash map is the cloakroom. Our example is the bikes of a rental service.

## TABLE Key terms
| Term | Meaning | Small example |
| List | Ordered, doubles allowed | Stops of a tour |
| Set | Each value only once | Stations with a fault |
| Map | Finds a value by its key | Bike number to bike |
| Queue | First in, first out | Bikes waiting for repair |
| Big O | How the work grows with the amount | O(n): twice the data, twice the work |
| Hash | A number calculated from the key | Decides the place in the map |
| Collision | Two keys fall in the same place | Both are kept there |

## CODE First example
Two ways to find a bike. The first one looks at each bike until it fits. The second one calculates the place from the number and looks there directly.
```java
// List: up to 10,000 comparisons for each search
for (Bike bike : bikes) {
    if (bike.number() == 17) {
        return bike;
    }
}

// Map: usually one step, however many bikes there are
Map<Integer, Bike> byNumber = new HashMap<>();
return byNumber.get(17);
```

## STEPS Level 2: Working knowledge
How to choose:
1. Write down the question that is asked most often. "By number?" "The next five?" "Is it there?"
2. By key: hash map. Only "is it there?": hash set.
3. In order of arrival: array list, or a queue if you take from the front.
4. Sorted, or "all between A and B": tree map or tree set.
5. Always the smallest or most urgent: priority queue.
6. Estimate the amount. Below a hundred entries, take the simplest.
7. Check who changes it. Several threads need a structure made for that.

## TABLE What the common operations cost
| Structure | Find by key | Insert | Sorted order |
| Array list | O(n) | O(1) at the end | No |
| Hash map | O(1) on average | O(1) on average | No |
| Tree map | O(log n) | O(log n) | Yes |
| Priority queue | Only the smallest: O(1) | O(log n) | Only the first |

## DIAGRAM How a hash map finds a value
Key 17 -> Hash code : is calculated
Hash code -> Bucket number : modulo size
Bucket number -> Bucket : direct jump
Bucket -> Entries in it : compare with equals
Entries in it -> Value : bike 17

## TEXT Level 3: Advanced
A hash map relies on two methods of the key. Equal keys must have the same hash code, or a value that is there will not be found. The key must not change while it is in the map, because its place was calculated from the old content. So use immutable keys, such as numbers, strings or records.

If the map gets too full, it doubles its number of buckets and sorts everything in again. This single insert is slow. If you know the amount, set the size at the beginning. With many collisions, Java turns a bucket into a small tree, so that even bad keys do not lead to a full search.

The real computer prefers data that lies side by side. An array list is loaded into the processor's cache in blocks; the elements of a linked list are spread over the memory. That is why an array list is nearly always faster in practice, even where the linked list looks better on paper.

Big O hides constant factors. For ten entries, a simple search through a list can beat a hash map.

## CODE Production example
The five nearest stations out of all. It is better than sorting everything: the queue never holds more than five entries, so the memory stays small and each station costs little work. The largest of the five is on top and is thrown out as soon as a nearer one comes.
```java
static List<Station> nearest(Iterable<Station> stations, Point me, int count) {
    Comparator<Station> byDistance = Comparator.comparingDouble(s -> s.distanceTo(me));
    PriorityQueue<Station> best = new PriorityQueue<>(byDistance.reversed());
    for (Station station : stations) {
        best.add(station);
        if (best.size() > count) {
            best.remove();             // the farthest of the kept ones
        }
    }
    List<Station> result = new ArrayList<>(best);
    result.sort(byDistance);
    return result;
}
```

## TABLE This or that
| Aspect | Array list | Hash map | Tree map |
| Good at | Order, going through all | Direct access by key | Ranges and order |
| Weak at | Searching | Order | Pure speed |
| Memory | Small | Larger | Larger |
| Choose when | You read everything | You look up by key | You need sorted or "from to" |

## TEXT Level 4: Architect
In a backend, most data lives in a database, and its indexes are the same structures on disk: a B-tree is the sorted tree, a hash index the hash map. The question "how is it searched?" therefore also decides on indexes, on keys in a cache and on the cut into partitions.

Large structures in the memory of a service have hidden costs. They must be loaded at the start, they differ between servers, and they are lost at a restart. Up to a few megabytes of data that rarely changes, that is fine. Beyond that, a shared store is usually better.

## TEXT A design decision
For fraud checks, the service must know if a card number is on a list of 50 million blocked ones. Option one: a set in memory. Option two: a query to the database each time. Option three: a Bloom filter in memory, and the database only if the filter says "maybe".

The team chooses option three. The set would need several gigabytes on each server. The filter needs well under 100 megabytes and never misses a blocked card; it only gives a false alarm now and then, which the query clears up. With 100,000 cards, the plain set would be right.

## LIST Common mistakes
- Searching a list inside a loop over another list. 10,000 times 10,000 is 100 million steps. Build a map first.
- A changeable object as a key. It can no longer be found. Use immutable keys.
- Writing equals without hashCode. Doubles appear in sets. Use records or write both.
- Relying on the order of a hash map. It changes with the next version. Use a linked or sorted map.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | List, set or map? | Order, uniqueness, access by key |
| Working | What does O(1) on average mean? | Hash, collisions, resizing |
| Advanced | Why must keys be immutable? | Place from the hash, value is lost |
| Architect | 50 million entries: where to? | Memory, servers, Bloom filter, database |

## LIST Remember
- Start from the question, not from the structure.
- By key: map. Unique: set. In order: list.
- A search in a loop is a warning sign.
- Keys must not change.
- Array lists are faster than they look.
- Indexes are data structures on disk.

# Questions

## THEORY MEDIUM
What happens inside a hash map when two different keys land in the same bucket?
ANSWER: This is a collision, and it is normal. Both entries are kept in the bucket. When reading, the map goes to the bucket and compares the entries there with `equals` until the key fits. With good hash codes there are only one or two entries per bucket, so access remains O(1) on average. With many collisions it gets slower; Java then turns a large bucket into a tree, so the worst case is O(log n) instead of O(n).
WHY: "Average" is the important word. A key class whose `hashCode` always returns 1 is correct but turns the map into a slow search.

## MULTIPLE_CHOICE MEDIUM
You need all rentals that started between 8:00 and 9:00 from a structure in memory that is constantly being extended. Which one fits best?
OPTIONS:
( ) A hash map with the start time as the key
( ) A linked list in the order of arrival at the server
( ) A hash set of rentals
(*) A tree map sorted by start time
ANSWER: A sorted tree finds the beginning of the range in O(log n) and then goes on in order. In Java this is `subMap`.
WHY: A hash map finds only exact keys; for a range you would have to look at all entries. The linked list must be searched from the front.

## CODE_OUTPUT MEDIUM
What does this program print, and why?
```java
import java.util.*;

public class Keys {
    static class Tag {
        String text;
        Tag(String text) { this.text = text; }
        @Override public boolean equals(Object o) {
            return o instanceof Tag other && other.text.equals(text);
        }
        @Override public int hashCode() { return text.hashCode(); }
    }

    public static void main(String[] args) {
        Set<Tag> tags = new HashSet<>();
        Tag tag = new Tag("new");
        tags.add(tag);
        tag.text = "old";
        System.out.println(tags.contains(tag) + " " + tags.size());
    }
}
```
ANSWER: It prints `false 1`. The object lies in the bucket that was calculated from "new". After the change, the hash code is that of "old", so the set looks in another place and does not find it, although it is still inside.
WHY: Such an entry can hardly be removed any more, so it is also a memory leak. Keys and set elements should be immutable, for example records.

## CODING MEDIUM
Two lists are given: rentals with a bike number, and bikes. Write a Java method that returns the model for each rental without a search in a loop.
ANSWER: First build a map from number to bike, which takes one pass. Then each lookup is one step. The work is n + m instead of n times m. For 10,000 rentals and 10,000 bikes, that is 20,000 steps instead of up to 100 million.
WHY: This is the same idea as a hash join in a database. An unknown bike must be handled on purpose; here it gets the text "unknown".
EXAMPLE:
```java
record Bike(int number, String model) {}
record Rental(long id, int bikeNumber) {}

static List<String> modelsOf(List<Rental> rentals, List<Bike> bikes) {
    Map<Integer, String> modelByNumber = new HashMap<>();
    for (Bike bike : bikes) {
        modelByNumber.put(bike.number(), bike.model());
    }
    List<String> models = new ArrayList<>(rentals.size());
    for (Rental rental : rentals) {
        models.add(modelByNumber.getOrDefault(rental.bikeNumber(), "unknown"));
    }
    return models;
}
```

## SCENARIO MEDIUM
A report took two seconds with 1,000 customers. With 20,000 customers it takes over ten minutes. What do you suspect, and how do you proceed?
ANSWER: Twenty times the data and more than 300 times the duration points to quadratic growth: 20 squared is 400. So I look for a loop within a loop, often hidden: `list.contains` or a search in a loop, or a database query per customer. I measure with a profiler or by logging the number of queries, to be sure. Then I replace the inner search by a map or a set, or the many queries by one. Afterwards I test with 40,000 customers: the time should only double.
WHY: The way the time grows is a better clue than the time itself. Faster hardware would only postpone the problem.

## THEORY HARD
What is a Bloom filter, and when is it useful in a backend?
ANSWER: It is a very compact structure that answers "is this value in the set?" with "certainly not" or "maybe". It consists of a bit array and several hash functions. When inserting, a few bits are set; when asking, these bits are checked. If one is missing, the value was never inserted. It is useful in front of an expensive lookup when most values are not present: blocked cards, user names already taken, or files in a storage engine. "Maybe" is then checked exactly.
WHY: The price is false alarms, whose rate depends on the size. The simple form also cannot delete, because bits are shared between values.

# Subtopic: Object oriented design

# Lesson

## TEXT Big picture
Object oriented design divides a program into objects that keep their data and the rules for it together. Before, data lay open in structures, and functions all over the program changed them. A new rule, such as "an ended rental cannot be ended again", had to be repeated in ten places, and one was always forgotten. If the object itself guards its rules, there is only one place to check and to change.

## TEXT Level 1: Basics
Think of a ticket machine. You press a button, pay and get a ticket. You cannot reach inside and take the money, and you do not have to know how it counts. The machine guards its own rules.

A good object is such a machine: a few clear buttons outside, everything else inside. Our example is a rental in a bike rental service.

## TABLE Key terms
| Term | Meaning | Small example |
| Class and object | The plan and a thing built from it | Rental, and rental 4711 |
| Encapsulation | The inside is hidden | No setter for the price |
| Interface | What it can do, without how | PriceRule |
| Polymorphism | Same call, different behaviour | Day tariff, minute tariff |
| Composition | An object uses others | Rental has a price rule |
| Inheritance | A class extends another | Ebike is a bike |
| Cohesion | What belongs together is together | All price rules in one place |

## CODE First example
A rental that protects itself. The field is private, and the only way to change it is a method with a rule. A caller cannot bring the object into an impossible state.
```java
class Rental {
    private final Instant start;
    private Instant end;               // null while the bike is out

    Rental(Instant start) {
        this.start = start;
    }

    void finish(Instant now) {
        if (end != null) {
            throw new IllegalStateException("Rental is already finished");
        }
        if (now.isBefore(start)) {
            throw new IllegalArgumentException("End is before start");
        }
        end = now;
    }
}
```

## STEPS Level 2: Working knowledge
From a task to classes:
1. Write down the rules in the words of the business: "The first 10 minutes are free".
2. Ask which data each rule needs, and put the rule there.
3. Keep fields private. Offer actions such as finish, not setters such as setEnd.
4. Create objects complete and valid in the constructor.
5. Where behaviour varies, such as tariffs, use an interface with several implementations.
6. Pass the parts an object needs into the constructor. This makes them replaceable in tests.
7. Prefer composition to inheritance.

## DIAGRAM Objects of a rental
Rental service -> Rental : finish
Rental -> Price rule : asks for price
Minute tariff -> Price rule : implements
Day tariff -> Price rule : implements
Rental service -> Rental store : save
Database store -> Rental store : implements

## TEXT Level 3: Advanced
Inheritance ties two classes together very closely. A change in the parent can break the children without any error message from the compiler. Use it only where the child can really stand in for the parent everywhere. A well-known trap: a square that extends a rectangle breaks code that sets width and height separately. This is the principle of Liskov.

A model without behaviour is a warning sign: classes with only getters and setters, and a service of 2,000 lines that does everything. It looks object oriented but is the old way with data and functions apart. For simple storing of forms this is fine; for real rules it is not.

Value objects help more than one would think. Money, a time span or a station number as a small immutable type prevents euros from being added to cents or two numbers from being exchanged.

Not everything needs an interface. One with a single implementation and no border to the outside only costs reading time. Database, network and clock are borders; the price calculation often is not.

## CODE Production example
Tariffs as interchangeable rules. It is better than a long switch in the service, because a new tariff is a new class, and tested code is not touched. Money is a decimal number with a fixed rounding rule, and the rule is a pure function that can be tested without a database.
```java
interface PriceRule {
    BigDecimal priceFor(Duration used);
}

record MinuteTariff(BigDecimal perMinute, Duration free) implements PriceRule {
    @Override
    public BigDecimal priceFor(Duration used) {
        long billed = Math.max(0, startedMinutes(used) - free.toMinutes());
        return perMinute.multiply(BigDecimal.valueOf(billed))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private static long startedMinutes(Duration used) {
        return (used.toSeconds() + 59) / 60;
    }
}

record CappedTariff(PriceRule inner, BigDecimal maximum) implements PriceRule {
    @Override
    public BigDecimal priceFor(Duration used) {
        return inner.priceFor(used).min(maximum);
    }
}
```

## TABLE This or that
| Aspect | Inheritance | Composition | Plain function |
| Relation | Is a | Has a | None |
| Binding | Very close | Loose | None |
| Change at run time | No | Yes | Yes, as a parameter |
| Choose when | True specialisation, stable parent | Behaviour should be exchangeable | One calculation without state |

## TEXT Level 4: Architect
Objects are the smallest form of a border. The same thought leads to modules and services: hide the data, offer few actions, let nobody reach inside. If a class has public fields, a module has shared tables, the error is the same.

The direction of dependencies is the most valuable tool. The rules of the business should not know the database or the web framework; those know the rules. Then rules can be tested in milliseconds, and the framework can be exchanged.

Do not overdo it. Ten layers for a service that saves a form help nobody. The structure should grow with the number of rules and not with the number of patterns that somebody knows.

## TEXT A design decision
There are now three tariffs, and marketing plans combinations: weekend discount, daily maximum, student price. Option one: more cases in one method. Option two: a class hierarchy such as StudentWeekendTariff. Option three: small rules that wrap each other.

The team chooses option three, as in the example with the cap. With inheritance, each combination would need its own class. The one method would be simplest for two tariffs and unreadable for ten. If marketing wants to invent rules itself every week, tariffs become data in a table instead of code.

## LIST Common mistakes
- Setters for everything. Each caller can break the rules. Offer actions.
- A service class with 2,000 lines. Nobody finds anything. Move rules to the data.
- Inheritance to save typing. The parent can no longer be changed. Use composition.
- An interface for every class. Twice as many files, no benefit. Use it at borders and for real variants.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is encapsulation for? | Rules in one place, no broken state |
| Working | How do you avoid a long switch? | Interface, one class per variant |
| Advanced | Why composition over inheritance? | Close binding, Liskov, combinations |
| Architect | In which direction should dependencies point? | Towards the rules, borders outside |

## LIST Remember
- Put the rule where its data is.
- Offer actions, not setters.
- An object is valid from its creation.
- Prefer composition.
- Use small types for money, time and ids.
- Interfaces belong at borders and real variants.

# Questions

## THEORY MEDIUM
Why is composition often preferred to inheritance?
ANSWER: Inheritance binds the child to the inside of the parent. A change in the parent can break all children, and a class can have only one parent in Java. Composition uses another object through its public methods, so parts can be exchanged, combined and tested on their own. For tariffs with discount and maximum, small rules that wrap each other are enough, while inheritance would need a class for each combination.
WHY: Inheritance still has its place when the child is really a special case of the parent and the parent is stable and made for it.

## THEORY HARD
What does the Liskov substitution principle say? Give an example of breaking it.
ANSWER: Wherever the parent type is expected, each subtype must work without surprises. It may not demand more from the caller or promise less. Example: `EBike extends Bike`, and `Bike.start()` always works. If `EBike.start()` throws an exception with an empty battery, code that was written for bikes breaks. A better way is a common interface that names the possible refusal, for example `canStart()`, or no inheritance at all.
WHY: The compiler checks only the signatures, not the behaviour. A method that throws "not supported" in a subclass is the most common sign.

## MULTIPLE_CHOICE MEDIUM
A class `Rental` has only getters and setters. All rules are in a `RentalService` with 1,800 lines. What is the most useful first step?
OPTIONS:
(*) Move a rule about the rental into the class and remove its setter
( ) Add an interface for `Rental` so that the service depends on it only
( ) Split the service alphabetically into two classes
( ) Make all fields of `Rental` public to save the getters
ANSWER: The rule then stands where its data is, and nobody can get around it any more. The service becomes shorter with each step.
WHY: An interface changes nothing about the place of the rules. Splitting by size alone divides what belongs together. Public fields make it worse.

## CODING MEDIUM
Write an immutable value type `Money` in Java with amount in cents and currency. Adding different currencies must be impossible.
ANSWER: A record is immutable and brings `equals` and `hashCode`. The compact constructor checks the values, and `plus` returns a new object. `Math.addExact` reports an overflow instead of silently giving a wrong number.
WHY: `double` is wrong for money, because values such as 0.1 cannot be stored exactly. A type of its own also prevents an amount from being mixed up with some other number.
EXAMPLE:
```java
record Money(long cents, String currency) {
    Money {
        Objects.requireNonNull(currency, "currency");
    }

    Money plus(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException(
                    "Cannot add " + other.currency + " to " + currency);
        }
        return new Money(Math.addExact(cents, other.cents), currency);
    }
}
```

## CODE_OUTPUT MEDIUM
What does this program print?
```java
class Bike {
    String name() { return "bike"; }
    void print() { System.out.println(name()); }
}

class EBike extends Bike {
    @Override String name() { return "e-bike"; }
}

public class Main {
    public static void main(String[] args) {
        Bike bike = new EBike();
        bike.print();
        System.out.println(bike instanceof EBike);
    }
}
```
ANSWER: It prints `e-bike` and `true`. The variable has the type `Bike`, but the object is an `EBike`. At run time, Java calls the method of the actual object, even from within `print`, which is written in the parent.
WHY: This is polymorphism through dynamic binding. It also shows the danger of inheritance: a child changes the behaviour of a parent method that it did not touch.

## SCENARIO MEDIUM
In a review, you see a new class hierarchy with four levels: `BaseEntity`, `BaseAsset`, `Vehicle`, `Bike`. The author says it avoids repeated fields. What do you say?
ANSWER: I ask which code is written for the upper types: is there a method that works with any `BaseAsset`? If not, the levels serve only to save typing, and the price is high: to understand `Bike` you must read four files, and each change above affects everything. I would keep what is technical and really common, such as id and time of creation, in one parent, if the framework needs it. Shared groups of fields, such as a purchase price with date, become a value object that `Bike` contains. I explain the reason and offer to change it together.
WHY: Repeating two fields is cheaper than a wrong abstraction. It can be merged later; a deep hierarchy is hard to dissolve.

# Subtopic: Error handling

# Lesson

## TEXT Big picture
Error handling decides what a program does when a step fails: a wrong input, a missing record, a dead network. In a backend, failure is part of normal life, because it depends on databases and other services. Early programs returned special numbers such as -1, which callers easily overlooked. Exceptions made errors impossible to miss, but created a new bad habit: catching them and doing nothing. Good handling answers three questions: who can do something about it, what state remains, and who must be told?

## TEXT Level 1: Basics
Think of a parcel that cannot be delivered. The driver does not throw it away, and does not pretend that it was delivered. The driver writes down the reason and brings it to somebody who can decide: try again, ask for the address, or send it back.

It is the same in code: report it honestly, with the reason, to the place that can decide. Our example is returning a rented bike.

## TABLE Key terms
| Term | Meaning | Small example |
| Exception | Interrupts the normal way | StationNotFoundException |
| Stack trace | The calls that led there | Line 42 in RentalService |
| Expected error | Part of the business | Card refused |
| Unexpected error | A bug or a failure | Null, database down |
| Cause | The original error inside a new one | Timeout behind PaymentFailed |
| Boundary | The place that translates | Web layer: error to status 404 |
| Fail fast | Stop early instead of going on wrongly | Missing setting at the start |

## CODE First example
The worst and the smallest correct version. The first one swallows the error: the bike counts as returned, but nothing was saved. The second one lets it go up, so the caller learns the truth.
```java
// Wrong: the caller believes that everything worked
try {
    store.save(rental);
} catch (Exception e) {
    // ignore
}

// Right: nothing to catch here, because we cannot repair it here
store.save(rental);
```

## STEPS Level 2: Working knowledge
A clear order for a service:
1. Check the input at the entrance, and report all mistakes at once.
2. For expected cases, use named errors of the business: BikeAlreadyReturned.
3. Catch only where you can do something: repeat, use a replacement, or add information.
4. When you translate an error, keep the original as the cause.
5. Give back resources in every case, with try-with-resources or finally.
6. Translate into an answer in one place, at the edge of the service.
7. Log unexpected errors once, there, with the request id. Tell the caller only what helps them.

## DIAGRAM The way of an error
Database -> Rental store : timeout
Rental store -> Rental service : passes it on
Rental service -> Web boundary : passes it on
Web boundary -> Log : details and request id
Web boundary -> Caller : 503, try later
Input check -> Web boundary : wrong station
Web boundary -> Metrics : counts by kind

## TEXT Level 3: Advanced
After an error, the state must be right. If the price was charged and saving the rental then fails, you have a paid rental that nobody knows. Order the steps so that the risky ones come in a transaction, or plan how to undo them. The simplest guarantee is: either everything has happened or nothing.

A timeout is not a "no". The other side may have done the work, and only the answer was lost. So "payment timed out" must not become "payment failed". Ask again with the same key, or mark the case as open.

Java knows checked and unchecked exceptions. Checked ones must be declared or caught. For errors that callers can hardly repair, this leads to long lists and empty catch blocks; most newer libraries use unchecked ones. Other languages, such as Go and Rust, return errors as values, which makes them visible in the type but needs more typing.

Exceptions are not for normal flow. "Not found" in a search is an empty result. Creating a stack trace also costs time, which matters in tight loops.

Error texts can give away secrets. A database message with table names or a stack trace does not belong in an answer to the outside.

## CODE Production example
One place that turns errors into answers, in Spring. It is better than try and catch in each controller: all endpoints answer in the same form, the standard problem details, and an unexpected error is logged once and in full, while the caller sees only an id to refer to.
```java
@RestControllerAdvice
class ErrorBoundary {
    private static final Logger log = LoggerFactory.getLogger(ErrorBoundary.class);

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail notFound(NotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(BikeAlreadyReturnedException.class)
    ProblemDetail conflict(BikeAlreadyReturnedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception e) {
        String reference = UUID.randomUUID().toString();
        log.error("unexpected_error reference={}", reference, e);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong on our side.");
        problem.setProperty("reference", reference);
        return problem;
    }
}
```

## TABLE This or that
| Aspect | Exception | Result as a value | Empty result |
| Can be overlooked | Hardly | Depends on the language | Hardly with Optional |
| Shows in the signature | Only checked ones | Yes | Yes |
| Good for | Failures, broken rules | Expected outcomes with reasons | Nothing found |
| Choose when | The caller cannot go on | Several normal outcomes | Absence is normal |

## TEXT Level 4: Architect
Decide on error handling once for all services: one format, clear kinds, a request id. Then clients can be written once, and support can find a case from a screenshot.

Divide errors by who must act. Mistakes of the caller are 4xx and do not wake anybody. Errors of our own are 5xx and raise the alarm. If both are mixed, the alarm is useless.

Plan partial failure. If the station names cannot be loaded, the bike can still be returned. Ask for each dependency: is it required, or can we answer without it?

## TEXT A design decision
When a bike is returned, the price is to be charged by a payment provider, which fails for a few minutes each week. Option one: the return fails too. Option two: return saved, payment tried in the background until it works. Option three: ignore the payment.

The team chooses option two. For the customer, the bike is back; that must be recorded in any case, or the clock goes on. The open payment is saved in the same transaction and repeated with a key. After three days it goes to a person. If payment had to come first, as with a deposit at the start, option one would be right.

## LIST Common mistakes
- Empty catch blocks. The error appears later somewhere else. Let it go up.
- Logging and throwing again at each level. One error, five stack traces. Log once at the edge.
- A new exception without the cause. The real reason is lost. Pass it on.
- Showing internal messages to the outside. It helps attackers. Give a reference number.
- Catching everything to "be safe". Bugs become wrong data. Catch what you can handle.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | When do you catch an exception? | When you can do something about it |
| Working | Where do you log? | Once, at the edge, with request id |
| Advanced | What does a timeout tell you? | Outcome unknown, key, ask again |
| Architect | One rule for 20 services? | Format, kinds, alarms, partial failure |

## LIST Remember
- Never swallow an error.
- Catch only where you can act.
- Keep the cause.
- Log once, at the edge.
- A timeout is not a no.
- Either all or nothing.
- Tell the caller what helps, not what is inside.

# Questions

## THEORY MEDIUM
What is the difference between checked and unchecked exceptions in Java, and which do you prefer?
ANSWER: Checked exceptions must be declared or caught, and the compiler checks this; an example is `IOException`. Unchecked ones extend `RuntimeException` and need no declaration. I use unchecked ones for bugs and for failures that the caller can hardly repair, and a checked one or a result type when the caller should really decide something. In typical backends most are unchecked and are translated in one place at the edge.
WHY: Checked exceptions sound safe, but often lead to empty catch blocks or `throws Exception` everywhere. Then the compiler's help is lost.

## THEORY HARD
A call to the payment service runs into a timeout. Why is it wrong to report "payment failed", and what do you do instead?
ANSWER: The timeout only says that no answer came in time. The payment may have been carried out. If I report a failure, the customer pays a second time. I mark the payment as open and ask with the same idempotency key again, or ask for the status by my own reference. Only a clear answer closes the case. The customer sees "is being processed" and gets a message later.
WHY: There are three outcomes in distributed systems: yes, no and unknown. Code that knows only two of them makes mistakes with money.

## MULTIPLE_CHOICE MEDIUM
Your code catches an `SQLException` and throws a `RentalStoreException` instead. What must it not forget?
OPTIONS:
( ) To print the stack trace to the console first
(*) To pass the original exception on as the cause
( ) To repeat the SQL statement in the message for the user
( ) To wait for a second before throwing
ANSWER: With the cause, the log shows the real reason and its place. Without it, you see only "could not save".
WHY: Printing in addition leads to double entries. The statement in a message to the user gives away the structure of the database.

## CODE_OUTPUT HARD
What does this Java program print?
```java
public class Finally {
    static int value() {
        try {
            throw new IllegalStateException("broken");
        } finally {
            return 7;
        }
    }

    public static void main(String[] args) {
        try {
            System.out.println(value());
        } catch (IllegalStateException e) {
            System.out.println("caught");
        }
    }
}
```
ANSWER: It prints `7`. The `return` in `finally` ends the method normally, and the exception is thrown away without a trace.
WHY: The compiler can warn about it, but it is allowed. `finally` is for cleaning up, never for returning or throwing. The same happens in Python and JavaScript.

## CODING MEDIUM
Write a Java method that checks the input for a new station and reports all mistakes at once instead of only the first.
ANSWER: The mistakes are collected in a list, and an exception is thrown at the end only if the list is not empty. It contains the field for each mistake, so that the interface can show it in the right place.
WHY: If only the first mistake is reported, users need several attempts for one form. The checks at the edge do not replace the rules in the database, such as unique names.
EXAMPLE:
```java
record NewStation(String name, int places) {}
record Mistake(String field, String message) {}

class InvalidInputException extends RuntimeException {
    private final List<Mistake> mistakes;

    InvalidInputException(List<Mistake> mistakes) {
        super("Invalid input: " + mistakes);
        this.mistakes = List.copyOf(mistakes);
    }

    List<Mistake> mistakes() {
        return mistakes;
    }
}

static void check(NewStation station) {
    List<Mistake> mistakes = new ArrayList<>();
    if (station.name() == null || station.name().isBlank()) {
        mistakes.add(new Mistake("name", "must not be empty"));
    }
    if (station.places() < 1 || station.places() > 200) {
        mistakes.add(new Mistake("places", "must be between 1 and 200"));
    }
    if (!mistakes.isEmpty()) {
        throw new InvalidInputException(mistakes);
    }
}
```

## SCENARIO MEDIUM
In the log of a service you find 40,000 stack traces a day. The team says: "That is normal, they mean nothing." What do you do?
ANSWER: I group them by kind and place. Usually a few causes make up nearly everything. Then I sort: mistakes by callers, such as "station not found", are not errors of ours; they are logged briefly without a stack trace and counted. Errors logged several times on the way up are logged only at the edge. What remains are real problems, and each gets a ticket. The aim is that a stack trace in the log means again that somebody has to look. Then I set an alarm on new kinds and on a sudden rise.
WHY: Among 40,000 entries, the one important error goes unnoticed. A log that nobody reads is only cost.

# Subtopic: Concurrency basics

# Lesson

## TEXT Big picture
Concurrency means that several pieces of work overlap in time. A backend has no choice: hundreds of users send requests, and each waits mostly for the database or the network. If the server handled one after the other, everybody would wait for everybody. So it works on many at once. The price is a new kind of error: two pieces of work touch the same data, and the result depends on who is faster. Such errors do not show up in a test with one user.

## TEXT Level 1: Basics
Think of two people who share a bank account with 100 euros. Both look at the machine at the same moment, both see 100, and both withdraw 80. Each acted correctly, but together the result is wrong.

The mistake lies between looking and acting. If only one at a time may look and withdraw, everything is fine. Our example is the last free bike at a station.

## TABLE Key terms
| Term | Meaning | Small example |
| Thread | A line of work with its own stack | Serves one request |
| Race condition | The result depends on timing | Last bike is given twice |
| Critical section | Code that only one may run at a time | Check and take the bike |
| Lock | Lets in one at a time | synchronized in Java |
| Atomic | Happens completely or not at all | incrementAndGet |
| Deadlock | Two wait for each other for ever | A has 1 and wants 2, B the reverse |
| Thread pool | A fixed number of reused threads | 200 threads for requests |

## CODE First example
Two threads each add 100,000 to a counter. The first line in the loop reads, adds and writes; another thread can come in between, and an addition gets lost. The atomic counter does it in one step that cannot be divided.
```java
int[] plain = {0};
AtomicInteger safe = new AtomicInteger();

Runnable work = () -> {
    for (int i = 0; i < 100_000; i++) {
        plain[0]++;               // three steps: read, add, write
        safe.incrementAndGet();   // one step
    }
};
Thread a = new Thread(work);
Thread b = new Thread(work);
a.start(); b.start();
a.join();  b.join();

System.out.println(safe.get());   // always 200000
System.out.println(plain[0]);     // usually less
```

## STEPS Level 2: Working knowledge
How to avoid the problem, from the best way to the hardest:
1. Do not share. Local variables belong to one thread only.
2. Share only what never changes, such as records.
3. Use finished tools: concurrent maps, atomic numbers, queues.
4. Let the database decide, with a condition or a unique constraint. This also works with several servers.
5. Only then use your own locks, for a short piece of code.
6. Never wait for the network while you hold a lock.
7. Limit the number of threads and the length of queues.

## DIAGRAM The last bike is given twice
Request A -> Free bikes = 1 : reads 1
Request B -> Free bikes = 1 : reads 1
Request A -> Free bikes = 0 : writes 0
Request B -> Free bikes = 0 : writes 0
Free bikes = 0 -> Two customers, one bike : result

## TEXT Level 3: Advanced
Locks solve two problems, not one. The first is order: one after the other. The second is visibility: without a rule, one processor core may not see for a long time what another has written. In Java, synchronized, volatile and the concurrent classes give this guarantee. A plain boolean as a stop signal may never be seen.

Two safe calls do not make one safe step. "If the map does not contain it, put it in" is two steps, even with a concurrent map. Use the method that does both, such as putIfAbsent or merge.

A deadlock needs two locks in different order. Always take them in the same order, for example by the smaller id, or use a time limit.

Waiting threads cost memory, about a megabyte each is reserved for the stack of a classic Java thread. For many connections that mostly wait, there are two ways: an event loop, as in Node.js, that never blocks, or light threads, such as goroutines or the virtual threads of Java 21. Virtual threads make waiting cheap, but not the database: its connections are still limited.

Concurrency is about handling much at once, parallelism about calculating at the same moment on several cores. A single core can be concurrent, but not parallel.

## CODE Production example
Taking the last bike safely with three servers. It is better than a lock in Java, because such a lock works only within one server. Check and change are a single statement; the database lets one request win, and the number of changed rows tells us who it was.
```java
class BikeStore {
    private final JdbcTemplate jdbc;

    BikeStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Returns true if this customer got the bike. Safe with any number of servers. */
    boolean take(long bikeId, long customerId) {
        int changed = jdbc.update("""
                UPDATE bike
                SET    customer_id = ?, taken_at = now()
                WHERE  id = ?
                AND    customer_id IS NULL
                """, customerId, bikeId);
        return changed == 1;
    }
}
```

## TABLE This or that
| Aspect | Lock in the program | Atomic value | Rule in the database |
| Works over several servers | No | No | Yes |
| Good for | Several fields together | One number or reference | Business data |
| Danger | Deadlock, waiting | Only one value | Load on one row |
| Choose when | Cache or state in memory | Counters | Money, stock, bookings |

## TEXT Level 4: Architect
The best concurrency is the one you do not write. Build services without state in memory; then each request is independent, and servers can be added at will. The shared truth is in the database, which has solved these problems for decades.

Limits are part of the design. If more arrives than can be processed, something must wait or be refused. An unlimited queue only hides overload until the memory is full. A short queue and an honest "try later" keep the rest alive.

Choose the model to fit the work. Much waiting: event loop or light threads. Much calculating: about as many threads as cores, and long calculations belong in separate workers.

## TEXT A design decision
Customers can reserve a bike for ten minutes. Two may tap at the same time. Option one: a synchronized block. Option two: a lock in Redis. Option three: a conditional update in the database.

The team chooses option three. The block fails with the second server. The Redis lock works, but it is a further system, and a lock that expires too early lets in two. The database is involved anyway. If a step took long and covered several systems, a lock with an expiry time and a fencing number would be considered.

## LIST Common mistakes
- State in fields of a controller. All requests share the object. Use local variables.
- First checking, then acting. Someone comes in between. Do both in one step.
- A call over the network inside a lock. Everybody waits. Prepare first, then lock briefly.
- Testing with one user. The error appears only under load. Write tests with many threads.
- Unlimited threads or queues. The memory fills up. Set limits.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a race condition? | Overlap, shared data, timing, example |
| Working | How do you protect a counter? | Atomic, not just volatile |
| Advanced | How does a deadlock arise, how to avoid it? | Two locks, fixed order, time limit |
| Architect | Why does a lock in memory not help here? | Several servers, database decides |

## LIST Remember
- Do not share what you do not have to.
- Check and act in one step.
- A lock in the program protects only one server.
- Hold locks briefly, never over the network.
- Same order of locks everywhere.
- Limit threads and queues.

# Questions

## THEORY MEDIUM
What is a deadlock, and how do you prevent it?
ANSWER: Two or more threads each hold a lock and wait for one that another holds, so none can go on. Example: transfer A to B locks A first, transfer B to A locks B first. I prevent it with a fixed order, for example always the account with the smaller id first. Further help: hold as few locks as possible, for a short time, and use a time limit when acquiring. Databases detect deadlocks, end one transaction, and the application repeats it.
WHY: The program does not crash, it just stands still. In Java, a thread dump shows which threads wait for each other.

## THEORY HARD
What does `volatile` guarantee in Java, and why is it not enough for a counter?
ANSWER: `volatile` guarantees visibility and order: a write is seen by all threads that read afterwards. But `count++` consists of reading, adding and writing. Two threads can both read 5 and both write 6. The value is visible at once, but an addition is lost. For counters there is `AtomicInteger` or `LongAdder`, which do the change in one step. `volatile` fits a simple flag that one thread sets and others read.
WHY: Many know only the picture "one at a time". The second problem, visibility, explains loops that never end although another thread has set the flag.

## MULTIPLE_CHOICE HARD
A service runs on three servers. The method that sells the last ticket is `synchronized`. Tickets are still sold twice. Why?
OPTIONS:
( ) `synchronized` works only for static methods
( ) The database is too slow for the lock
(*) The lock is valid only within one process
( ) The field with the number would have to be `volatile` as well
ANSWER: Each Java process has its own lock. Three requests on three servers do not see each other. The decision must be made in a common place, for example with a conditional update in the database.
WHY: The error often appears only when a second server is added, long after the code was written and tested.

## CODING MEDIUM
Write a small class in Java that counts how often each station is requested, called by many threads at once. It should return a snapshot of all numbers.
ANSWER: A `ConcurrentHashMap` with a `LongAdder` per station. `computeIfAbsent` creates the counter in one step, and `increment` is safe and fast even if many threads count the same station. For the snapshot, the values are copied.
WHY: A normal `HashMap` can lose entries when several threads insert. The snapshot is not one exact moment, because counting goes on meanwhile; for statistics this is good enough.
EXAMPLE:
```java
class StationCounter {
    private final ConcurrentMap<String, LongAdder> counts = new ConcurrentHashMap<>();

    void count(String station) {
        counts.computeIfAbsent(station, key -> new LongAdder()).increment();
    }

    Map<String, Long> snapshot() {
        Map<String, Long> result = new TreeMap<>();
        counts.forEach((station, adder) -> result.put(station, adder.sum()));
        return result;
    }
}
```

## SCENARIO MEDIUM
Under load, customers sometimes see the name of another customer in their confirmation. With a single user it never happens. What do you look for?
ANSWER: That points to state shared between requests. I look for fields in objects that exist only once, such as controllers and services: something like `private Customer current`. Request A sets it, request B overwrites it, A reads it. Other suspects are a formatter or buffer that is reused, a thread-local value that is not removed after the request, and a cache with too small a key. I reproduce it with a test with many threads, move the data into parameters and local variables, and check the other classes for the same pattern. As personal data was shown, I also report it to the person responsible for data protection.
WHY: Classes of a web framework usually exist once for all requests. That is efficient, and is the reason why they may not keep any state.

## SCENARIO HARD
Someone proposes raising the thread pool of the web server from 200 to 2,000, because requests are waiting at peak times. What do you check first?
ANSWER: I ask what the 200 threads are doing. If they wait for a database connection, and the pool has 20, then 2,000 threads only wait in another place, use more memory, and make the timeouts worse. If they wait for a slow service, I need a time limit and perhaps a separate small pool for it. If they calculate, more threads than cores bring only more switching. A thread dump at peak time shows it in a minute. More threads or virtual threads help only if waiting itself is the bottleneck and the systems behind it can bear more. I test this under load, step by step.
WHY: A queue always forms before the narrowest point. Widening another point moves the queue but does not shorten it.

# Subtopic: Memory and runtime

# Lesson

## TEXT Big picture
The runtime is what stands between your code and the operating system: it reserves memory, cleans up and, in many languages, compiles while running. In C, developers release memory themselves; forgetting it or doing it twice leads to crashes and security gaps. Java, Go, Python, C# and JavaScript do this automatically with a garbage collector. That removes a whole class of errors, but not the need to understand memory: services still run out of it, pause at a bad moment or are ended by the container.

## TEXT Level 1: Basics
Think of a restaurant. Each table has a small tray that is cleared as soon as the guest leaves. The kitchen has a large room where pots stand around, and from time to time someone goes through and washes those that nobody needs.

The tray is the stack: small, tidy, one per thread. The kitchen is the heap: large and shared. The person who washes is the garbage collector. Our example is a bike rental service in Java.

## TABLE Key terms
| Term | Meaning | Small example |
| Stack | Memory of a thread for its calls | Local variable minutes |
| Heap | Shared memory for objects | A Rental object |
| Reference | A pointer to an object | rental points to it |
| Garbage collector | Frees objects that nobody can reach | Rental after the request |
| Pause | Time in which the program stands still | 20 ms for cleaning |
| Memory leak | Unneeded objects stay reachable | List that only grows |
| JIT compiler | Turns busy code into machine code | Price calculation gets faster |

## CODE First example
Where things live. The number and the reference are on the stack and disappear when the method ends. The object is on the heap. After the method, nobody points to it, so it may be removed.
```java
int minutesOf(long rentalId) {
    Rental rental = store.find(rentalId);  // reference on the stack, object on the heap
    int minutes = rental.minutes();        // number on the stack
    return minutes;
}                                          // the object can be collected now
```

## STEPS Level 2: Working knowledge
What to do when memory keeps growing:
1. Look at the memory after each cleaning, not at the highest value. If this floor rises for hours, it is a leak.
2. Check whether the growth follows the traffic or only the time.
3. Take a heap dump, best two with an hour between them.
4. Open it in a tool such as Eclipse MAT, and look for the largest groups of objects.
5. Follow the chain of references: who still holds them?
6. Usually it is a map, a list, a listener or a thread-local value without an end.
7. Give it a limit or a time to live, and watch the floor again.

## DIAGRAM Life of an object
New object -> Young area : is created here
Young area -> Removed : most die early
Young area -> Old area : survived several rounds
Old area -> Removed : nobody points to it
Growing cache -> Old area : holds objects for ever
Old area -> Out of memory : no space left

## TEXT Level 3: Advanced
Most objects live only for the length of a request. So many collectors divide the heap by age. The young part is cleaned often and quickly, because hardly anything survives. The old part is cleaned rarely and with more effort. Much garbage is therefore less of a problem than objects that live for a medium time.

Collectors differ in their aim. G1, the usual default in Java, balances throughput and pauses. ZGC keeps pauses below about a millisecond, even with large heaps, for a little more processor time. Go chooses short pauses as well. Python counts references and in addition looks for cycles.

In a container, the heap is not everything. Threads, compiled code, buffers and libraries need memory too. If the heap may use all the memory of the container, the operating system ends the process without a stack trace; Kubernetes shows OOMKilled and exit code 137. Leave a reserve, in Java for example with MaxRAMPercentage at 70 to 75.

The first requests after a start are slow, because classes are loaded and code is not yet compiled. A test of one second measures only this phase. For releases, warm up the service before it gets full traffic.

## CODE Production example
A cache with limits. It is better than a plain map, which holds every entry for ever: the number of entries is limited, old ones expire, and the statistics show whether the cache is worth its memory. The library Caffeine does the difficult part.
```java
class StationNames {
    private final Cache<Long, String> names = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(Duration.ofMinutes(10))
            .recordStats()
            .build();
    private final StationStore store;

    StationNames(StationStore store) {
        this.store = store;
    }

    String nameOf(long stationId) {
        return names.get(stationId, store::loadName); // loads once per missing key
    }

    double hitRate() {
        return names.stats().hitRate();
    }
}
```

## TABLE This or that
| Aspect | Garbage collector | Manual | Ownership rules |
| Example | Java, Go, Python | C | Rust |
| Typical error | Leak through references | Crash, security gap | Hardly any at run time |
| Pauses | Short ones | None | None |
| Effort for developers | Low | High | Learning at the start |
| Choose when | Most services | Systems close to hardware | Speed and safety together |

## TEXT Level 4: Architect
Memory is money. A service with 4 gigabytes on 30 servers costs differently from one with 512 megabytes. Look at what is really used under load, and set the limits from that and not from a feeling.

Do not load everything at once. An export of a million rows as a list needs hundreds of megabytes; as a stream, it needs a few. The same is true for file uploads. This decision belongs in the design of the interface, because it is hard to add later.

Choose by the need. Payment and trading care about each pause; a report at night does not. Services that start in seconds and scale down to zero need a runtime with a quick start, such as Go or a Java program compiled in advance.

## TEXT A design decision
A Java service is ended by Kubernetes once a day with exit code 137. The limit is 1 GB, and the heap may use 1 GB. Option one: raise the limit to 4 GB. Option two: reduce the heap to 70 percent and watch. Option three: restart every night.

The team begins with option two, because the heap alone fills the container and nothing is left for threads and buffers. The memory after cleaning is stable at 400 MB, so there is no leak. If this floor had risen, a heap dump would have been the next step. Restarting would only hide the cause.

## LIST Common mistakes
- A static map as a cache without a limit. It grows until the crash. Set size and time.
- Heap equal to the container limit. The process is ended without a message. Leave a reserve.
- Loading all rows to count them. The memory fills with one request. Let the database count.
- Calling the collector by hand. It costs time and solves nothing. Look for the references.
- Measuring speed in the first second. The code is not yet compiled. Warm up first.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Stack or heap? | Calls and local values, shared objects |
| Working | How do you find a leak? | Floor after cleaning, dump, references |
| Advanced | Why are there generations? | Most objects die young |
| Architect | Killed with code 137. What now? | Container limit, heap share, other memory |

## LIST Remember
- Reachable means it stays.
- Watch the floor after cleaning.
- Every cache needs a limit.
- The heap is not the whole process.
- Stream large data.
- The first requests are the slowest.

# Questions

## THEORY MEDIUM
What is the difference between stack and heap?
ANSWER: Each thread has its own stack. It holds the method calls with their parameters and local variables and is cleared automatically when a method ends. The heap is shared by all threads and holds the objects; the garbage collector clears it. A local variable for an object contains only the reference; the object itself is on the heap. Too deep recursion fills the stack (`StackOverflowError`), too many reachable objects fill the heap (`OutOfMemoryError`).
WHY: This also explains a rule of concurrency: local variables are safe, because no other thread sees the stack, while objects on the heap may be shared.

## THEORY HARD
A Java service in Kubernetes is ended with exit code 137, but there is no `OutOfMemoryError` in the log. What happened?
ANSWER: 137 is 128 plus signal 9: the operating system ended the process from outside, usually because the container exceeded its memory limit. The Java heap was not full, so Java noticed nothing. Besides the heap, the process needs memory for threads, class data, compiled code and direct buffers. I compare the limit with the largest heap, set the heap to around 70 to 75 percent of the limit, and measure the rest, for example with native memory tracking. If the total still grows, I look for a leak outside the heap.
WHY: Raising only the maximum heap makes it worse, because the process then reaches the limit even sooner.

## MULTIPLE_CHOICE MEDIUM
Which observation points most clearly to a memory leak in a Java service?
OPTIONS:
( ) Memory rises between two cleanings and falls afterwards
( ) Memory is higher at noon than at night
( ) The first request after the start is slow
(*) The memory used directly after each full cleaning keeps rising over days
ANSWER: After a full cleaning only reachable objects are left. If this value keeps rising with the same traffic, something collects objects that it no longer needs.
WHY: The sawtooth in the first option is healthy. More users at noon need more memory. The slow first request comes from loading and compiling.

## CODE_OUTPUT MEDIUM
What does this Java program print?
```java
import java.util.*;

public class References {
    static void change(List<String> list) {
        list.add("b");
        list = new ArrayList<>();
        list.add("c");
    }

    public static void main(String[] args) {
        List<String> names = new ArrayList<>(List.of("a"));
        change(names);
        System.out.println(names);
    }
}
```
ANSWER: It prints `[a, b]`. The method gets a copy of the reference. With it, it changes the common object by adding "b". Then it points its own copy to a new list; the caller does not notice this.
WHY: Java always passes by value, and for objects the value is the reference. After the method, nobody points to the new list, so the collector may remove it.

## CODING MEDIUM
Write a Java method that sums the prices in a CSV file of several gigabytes without loading it into memory.
ANSWER: `Files.lines` reads line by line, so only a small part is in memory at any time. The stream must be closed, therefore try-with-resources. The header is skipped, and prices are added as `BigDecimal`.
WHY: `Files.readAllLines` would load everything and end in an `OutOfMemoryError`. The simple split is enough only if no commas occur inside quotes; otherwise use a CSV library that also reads as a stream.
EXAMPLE:
```java
static BigDecimal totalOf(Path csv) throws IOException {
    try (Stream<String> lines = Files.lines(csv)) {
        return lines.skip(1)
                .filter(line -> !line.isBlank())
                .map(line -> new BigDecimal(line.split(",")[2].trim()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
```

## SCENARIO MEDIUM
Every afternoon, the p99 response time of a service rises to two seconds for some minutes. The average stays at 40 ms. How do you find out whether the garbage collector is to blame?
ANSWER: I switch on the log of the collector, which costs almost nothing, or look at the pause times in the metrics, and lay both curves over each other. If long pauses fit the peaks, I look at the cause: is the heap nearly full, are very large objects created, for example by an export in the afternoon, or are many objects living for a medium time? Then I treat the cause: stream the export, enlarge the heap or change the collector to one with short pauses. If the pauses do not fit, I look at other things that happen at this time: jobs, backups, locks in the database.
WHY: "It is the garbage collector" is a popular guess. The log proves or disproves it in five minutes.

# Subtopic: Clean code and refactoring

# Lesson

## TEXT Big picture
Clean code is code that another person understands quickly and can change safely. Code is written once and read many times; most of the work on a service comes after its first release. Teams that only add and never tidy up become slower each year, until every small change is a risk. Refactoring is the answer: many small improvements of the structure without a change in behaviour, as part of daily work and not as a large project.

## TEXT Level 1: Basics
Think of a kitchen after cooking. If you wash up each evening, it takes ten minutes. If you wait for a month, it takes a day, and meanwhile nobody finds a clean pan.

The rule is the same for code: leave each place a little tidier than you found it. Our example is the price calculation of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Refactoring | New structure, same behaviour | Extract a method |
| Code smell | A sign of a deeper problem | Method with 300 lines |
| Duplication | The same knowledge in two places | Discount rule in app and invoice |
| Coupling | How much parts depend on each other | A change here breaks something there |
| Cohesion | How well the content of a part fits together | Only price rules |
| Magic number | A number without a name | 0.19 in the middle of the code |
| Boy scout rule | Leave it cleaner than you found it | Better name on the way |

## CODE First example
The same rule before and after. Nothing changes for the customer. But now names say what is meant, and the special cases are dealt with first, so that the main way is easy to read.
```java
// Before
double calc(int t, boolean m) {
    if (t > 10) { if (m) { return (t - 10) * 0.05; } else { return (t - 10) * 0.10; } }
    return 0;
}

// After
static final int FREE_MINUTES = 10;

BigDecimal price(int minutes, Customer customer) {
    if (minutes <= FREE_MINUTES) {
        return BigDecimal.ZERO;
    }
    BigDecimal perMinute = customer.isMember() ? MEMBER_RATE : NORMAL_RATE;
    return perMinute.multiply(BigDecimal.valueOf(minutes - FREE_MINUTES));
}
```

## STEPS Level 2: Working knowledge
How to refactor safely:
1. Make sure there are tests for the behaviour. If not, write a few that record it.
2. Take one small step: rename, extract a method, move a method, remove a parameter.
3. Use the tools of the editor; they change all places.
4. Run the tests.
5. Commit. Keep refactoring and new behaviour in separate commits.
6. Repeat until the new function fits in easily.
7. Then add the function.

Kent Beck put it like this: first make the change easy, then make the easy change.

## DIAGRAM The rhythm of refactoring
Tests are green -> Small step : rename, extract
Small step -> Run tests : seconds
Run tests -> Commit : green
Run tests -> Undo the step : red
Undo the step -> Small step : take a smaller one
Commit -> Small step : next one
Commit -> Add the function : when it fits easily

## TEXT Level 3: Advanced
Duplication is about knowledge, not about text. Two methods may look the same by chance and change for different reasons. If you combine them, each later change needs another parameter, until the common method is full of conditions. A little repetition is cheaper than the wrong abstraction. Wait for the third case before you generalise.

Good comments explain why, not what. "Rounding up, because the contract with the city demands it" is valuable. "Adds one to i" is noise. If a comment explains what the code does, a better name is often the solution.

Short methods are not an aim in themselves. If you must jump through twelve methods to follow one thought, nothing is won. A method should do one thing at one level: either control the steps or do one of them.

A boolean parameter often hides two methods. A call such as finish(rental, true) says nothing to the reader.

Dead code should be deleted. It is still in the version history if somebody needs it.

## CODE Production example
A process that reads like its description. It is better than one long method, because the order of the steps is visible at a glance, each step can be tested, and the technical details are elsewhere. The names come from the language of the business.
```java
@Transactional
public Receipt returnBike(long rentalId, long stationId) {
    Rental rental = rentals.lockOpen(rentalId);
    Station station = stations.withFreePlace(stationId);

    rental.finish(clock.instant());
    station.park(rental.bikeId());
    Money price = tariffs.forCustomer(rental.customerId()).priceFor(rental.duration());
    openPayments.add(rental.id(), price);

    return new Receipt(rental.id(), rental.duration(), price);
}
```

## TABLE This or that
| Aspect | Refactoring | Rewrite | Leaving it |
| Risk | Small per step | High | Grows slowly |
| Benefit | At once, bit by bit | At the end | None |
| Needs | Tests | Full knowledge of the rules | Nothing |
| Choose when | Code is changed often | Small part, unusable basis | It works and is never touched |

## TEXT Level 4: Architect
Tidy up where work is done. The version history shows which files are changed most. Good structure there pays off daily; in a file that nobody touches, it brings nothing.

Do not ask for "two weeks of refactoring". Nobody outside the team understands the benefit. Make it part of each function, and give larger work a business reason: "With this, a new tariff takes one day instead of two weeks."

Style must not depend on taste. Leave formatting and simple rules to tools in the build, so that reviews are about design and errors. A short common guide with examples helps more than a long set of rules.

## TEXT A design decision
The method for the price has 400 lines and 23 conditions. A new tariff is due in three weeks. Option one: add condition 24. Option two: rewrite the calculation. Option three: record the behaviour with tests, pull out the tariffs one by one as rules, then add the new one.

The team chooses option three and plans two of the three weeks for it. The 24th condition would take two days, but the last three changes each caused an error in a bill. A rewrite would lose rules that nobody remembers. If the calculation were to be switched off in six months anyway, option one would be the honest choice.

## LIST Common mistakes
- Refactoring and new behaviour in one commit. Nobody can check it. Separate them.
- A large change without tests. Errors are noticed by customers. Record the behaviour first.
- Generalising after the first case. The abstraction does not fit the second. Wait.
- Names such as data, manager or helper. They say nothing. Use the words of the business.
- Commented-out code. Nobody dares to delete it. Rely on version control.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is clean code? | Understood quickly, changed safely, names |
| Working | How do you refactor a long method? | Tests, small steps, extract, commit |
| Advanced | When is duplication acceptable? | Different reasons to change, third case |
| Architect | How do you get time for it? | Part of each task, where changes happen |

## LIST Remember
- Code is read more often than written.
- Small steps, green tests, frequent commits.
- Structure and behaviour never in the same step.
- Repetition is cheaper than a wrong abstraction.
- Comments say why.
- Tidy up where you work.

# Questions

## THEORY MEDIUM
When is it better to leave duplicated code as it is?
ANSWER: When two pieces look the same but change for different reasons. For example, the discount for students and for employees may both be 10 percent today, but they are decided by different people. If I combine them, each later difference needs a parameter and a condition. I also wait when I have seen only two cases, because the right common form is not yet clear. Duplicated knowledge, such as the same tax rule in two places, I remove at once.
WHY: The principle "do not repeat yourself" speaks of knowledge, not of similar lines. A wrong abstraction is harder to remove than a copy.

## MULTIPLE_CHOICE MEDIUM
Which comment is the most useful one?
OPTIONS:
(*) `// Rounded up: the city charges each started minute`
( ) `// Loop over all rentals`
( ) `// Changed by Tom in March`
( ) `// This method calculates and returns the price of the rental`
ANSWER: It gives the reason for a rule that the code alone cannot explain. Without it, somebody will "repair" the rounding one day.
WHY: The second and the fourth repeat what the code says. Who changed what is in version control, together with the date and the exact change.

## CODING MEDIUM
Simplify this Java method without changing its behaviour: it returns whether a customer may rent. The original has three nested conditions: the customer must be active, must not owe any money, and must have fewer than two open rentals; staff may always rent if they are active.
ANSWER: The special cases leave the method first (guard clauses), so nesting disappears. The remaining rule is one readable expression, and the number gets a name.
WHY: Before the change, I write tests for the borders: inactive staff, exactly two rentals, zero debt. Then I can compare old and new for all combinations.
EXAMPLE:
```java
record Customer(boolean active, boolean staff, long debtInCents, int openRentals) {}

static final int MAX_OPEN_RENTALS = 2;

static boolean mayRent(Customer customer) {
    if (!customer.active()) {
        return false;
    }
    if (customer.staff()) {
        return true;
    }
    return customer.debtInCents() == 0 && customer.openRentals() < MAX_OPEN_RENTALS;
}
```

## SCENARIO MEDIUM
You review a pull request with 2,300 changed lines: a new function, renamed classes and new formatting, all in three commits. How do you react?
ANSWER: I say in a friendly way that I cannot check it properly like this, and why: a real change in behaviour is lost among 2,000 lines of formatting. I ask for a division: first the formatting, done by a tool, then the renaming, then the function. The first two can be approved quickly. If dividing it is too much work now, we go through it together at the screen, and agree on the way for next time. In addition I propose automatic formatting in the build, so that this kind of change no longer occurs.
WHY: Large reviews are approved without a real look. Small ones find errors and are finished sooner.

## THEORY HARD
What is the difference between coupling and cohesion, and how do they show up in daily work?
ANSWER: Cohesion describes how well the content of a part belongs together; coupling describes how strongly parts depend on each other. The aim is high cohesion and low coupling. In daily work I see it in the changes: if a new tariff changes one class, both are good. If it changes eight files in four modules, knowledge that belongs together is spread out. If a change to the station breaks the invoice, the coupling is too close. Version history shows which files are always changed together although they are in different places.
WHY: Moving code to more files does not reduce coupling by itself. Two services that must always be released together are coupled as well.

## SCENARIO HARD
Your manager says: "Refactoring brings nothing for customers. In this quarter only functions count." What do you answer?
ANSWER: I agree that it is not an aim in itself, and I bring an example with numbers: the last three changes to the price took nine days instead of two, and caused two wrong bills. I do not propose a separate project but make it part of the planned functions: the new tariff takes two weeks, including the tidying-up of the calculation, and each further one then takes a day. Where no function is planned, we leave the code alone. After the quarter, we compare the estimates with reality. If a deadline really does not allow it, we decide openly to take the short way and write down what it costs later.
WHY: The word "refactoring" sounds like a hobby of developers. Time to the next change and number of errors are figures that everybody understands.
