# Topic: Core Java

# Subtopic: Generics

# Lesson

## TEXT Big picture
Generics allow writing a class or method once and using it for many types, while the compiler continues to check. Before Java 5, a list contained simply objects. One could put in a text and take out a number, and the mistake only showed later as a ClassCastException, often far away from its origin. With List<String>, the compiler refuses the wrong thing on the spot. The price is a somewhat harder notation, which has its own rules and a few surprises.

## TEXT Level 1: Basics
Think of storage boxes with labels. Without a label, you must look inside each time and hope. With the label "screws", nobody puts in biscuits, and whoever takes something out knows what they get.

The box is the same in every case; only the label differs. This label is the type parameter. Our example: results of queries in a bike rental, sometimes bikes, sometimes customers.

## TABLE Key terms
| Term | Meaning | Small example |
| Type parameter | Placeholder for a type | T in class Page<T> |
| Type argument | The type inserted | Page<Bike> |
| Diamond | Compiler finds the type | new ArrayList<>() |
| Bound | Which types are allowed | T extends Number |
| Wildcard | Some type, unknown which | List<?> |
| Raw type | Without an argument, old | List |
| Erasure | Parameters disappear when compiling | List while running |

## STEPS Level 2: Working knowledge
Using and writing generics:
1. Always give the type argument. Raw types switch off the checking.
2. Use the diamond on the right side.
3. If a method only works for one type parameter of its own, declare it before the return type.
4. Take a bound if you need abilities of the type, such as compareTo.
5. For parameters from which you only read: ? extends. Into which you only write: ? super.
6. Do not return wildcards; the caller has to struggle with them.
7. Take warnings about unchecked operations seriously. Suppress them only in the smallest place, with a reason.

## DIAGRAM What becomes of a type parameter
Source: List<String> -> Compiler : checks
Compiler -> Error message : wrong type
Compiler -> Bytecode: List : parameter erased
Compiler -> Inserted cast : when reading
Bytecode: List -> JVM : knows only List
Inserted cast -> JVM : checked while running

## TEXT Level 3: Advanced
Three things explain nearly all difficulties.

First: a List<Dog> is not a List<Animal>, although a dog is an animal. Otherwise, one could put a cat into a list of dogs via the second name. Wildcards make this flexible again.

Second: while running, the type parameters are gone. So new T(), T.class and instanceof List<String> are not possible.

Third: the compiler guesses types from the surroundings. This usually works well, but in long chains the messages can be confusing. It helps to put intermediate results into variables with a type.

Generics only work with reference types. A list of int does not exist; this is why there are IntStream and similar special forms.

## CODE Production example
A page of results for any type. It is better than one class per type or a page with objects: map turns a page of entities into a page of answers, and the compiler knows the type at every step.
```java
record Page<T>(List<T> items, int number, long total) {
    Page {
        items = List.copyOf(items);
        if (number < 0 || total < items.size()) {
            throw new IllegalArgumentException("page " + number + " of " + total + " items");
        }
    }

    <R> Page<R> map(Function<? super T, ? extends R> convert) {
        List<R> converted = new ArrayList<>(items.size());
        for (T item : items) {
            converted.add(convert.apply(item));
        }
        return new Page<>(converted, number, total);
    }

    static <T> Page<T> empty() {
        return new Page<>(List.of(), 0, 0);
    }
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do I write my own generic class? | Generic classes and methods |
| When extends, when super? | Bounded types and wildcards |
| Why does new T() not work? | Type erasure |

## TEXT Level 4: Architect
Generics are worthwhile in tools: collections, results, caches, clients. In the code of the business, they are rarely needed. A class Repository<T, ID, F extends Filter<T>> looks elegant and nobody understands it. If a class has more than two type parameters, ask whether it has several tasks.

In a public library, a wildcard in the right place decides whether the interface is pleasant to use. Later changes to type parameters usually break the source code of the users.

## TEXT A design decision
Twelve services return lists with a total number. Option one: a class of its own for each. Option two: a generic page. Option three: a map with items and total.

The team chooses option two: one class, one test, and the front end can rely on the same form everywhere. Option three would lose all types. If a page needed additional fields in one place only, a class of its own would be justified there.

## LIST Common mistakes
- Using raw types. The error only appears while running. Always an argument.
- Expecting List<Integer> as List<Number>. Does not compile. Wildcard.
- Suppressing all warnings at the class. Real errors disappear. The smallest place.
- Generic where one type is enough. Harder to read. Leave it out.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What are generics good for? | Checking while compiling, no casts |
| Working | How do you write a generic method? | Parameter before the return type |
| Advanced | Why is List<Integer> no List<Number>? | Writing would be unsafe |
| Architect | When do you do without them? | Business code, too many parameters |

## LIST Remember
- The label protects the box.
- Never raw types.
- Reading: extends. Writing: super.
- While running, the parameters are gone.
- Tools yes, business code rarely.

# Subtopic: Generics › Generic classes and methods

# Lesson

## TEXT Big picture
A generic class has a placeholder for a type, which is only filled when it is used. A generic method has its own placeholder. So a tested piece of code works for bikes, customers and numbers, without casts and without copies. Without generics, there were two bad choices: write everything per type, or work with Object and lose all checking. The JDK is full of examples: List, Map, Optional, Function, CompletableFuture.

## TEXT Level 1: Basics
Think of a form with a blank: "I herewith confirm the receipt of ____." The form is printed once. If somebody writes "a bike", it is a confirmation for a bike, and everything else in the text fits.

In code, the blank is usually called T for type, E for element, K and V for key and value, R for result. Our example: an operation that either gives a result or a reason why not.

## TABLE Key terms
| Term | Meaning | Small example |
| Generic class | Has parameters behind its name | class Box<T> |
| Generic method | Has parameters before the return type | <T> T first(List<T> list) |
| Type inference | The compiler finds the type | first(names) |
| Explicit argument | Given by hand | Util.<String>first(list) |
| Bounded parameter | Only certain types | <T extends Comparable<T>> |

## CODE First example
A pair and a method that swaps it. The compiler knows after the swap that the number is now on the left.
```java
record Pair<A, B>(A left, B right) {
    Pair<B, A> swapped() {
        return new Pair<>(right, left);
    }
}

Pair<String, Integer> stock = new Pair<>("Mitte", 12);
Pair<Integer, String> turned = stock.swapped();
int number = turned.left();                    // no cast needed
System.out.println(number + " " + turned.right().toUpperCase());   // 12 MITTE
```

## STEPS Level 2: Working knowledge
How to write generic code:
1. Write it first for one concrete type and test it.
2. Replace the type by a parameter where it really does not matter.
3. If the parameter concerns the state of the object, it belongs to the class. If it only concerns one call, to the method.
4. Static methods have no access to the parameter of the class; they need their own.
5. If the method needs abilities, add a bound: <T extends Comparable<T>>.
6. Use the parameter at least twice. If it occurs only once, a wildcard is enough.
7. Let the compiler find the type. Only give it by hand if the message demands it.
8. In fields, use a List<T> and not an array T[].

## DIAGRAM How the compiler finds the type
Call: first(names) -> names is List<String> : argument
names is List<String> -> T becomes String : inferred
T becomes String -> Return type String : inserted
Return type String -> Compare with the variable : check
Compare with the variable -> Compiles : fits
Compare with the variable -> Error message : does not fit

## TEXT Level 3: Advanced
A parameter with the same name in a method covers that of the class. class Box<T> { <T> void put(T value) } has two different T, and this nearly always is a mistake. Development environments warn about it.

Several bounds are possible: <T extends Number & Comparable<T>>. A class must come first, then interfaces.

A builder that is extended needs a self-type: abstract class Builder<B extends Builder<B>> with a method self. So the chained call keeps the type of the subclass. The definition Enum<E extends Enum<E>> uses the same idea.

If the type is needed while running, pass it on: a parameter Class<T> type. With it, type.cast(x) and type.isInstance(x) are possible. For nested types such as List<Bike>, Class is not enough. Libraries use an anonymous subclass for this, for example TypeReference in Jackson, because the parent type with its argument remains stored in the class.

Methods with a variable number of generic arguments create an array of a type that does not exist at runtime. The compiler warns about it. @SafeVarargs says that the method only reads the array.

Exceptions cannot be generic: class MyException<T> extends Exception does not compile, since a catch could not distinguish them. But a method may have a parameter for its exception: <X extends Throwable> void run() throws X.

## CODE Production example
A result that is either a value or a reason for refusal. It is better than null or an exception for expected refusals: the caller must treat both cases, and the compiler knows the type of the value and of the reason.
```java
sealed interface Result<T, E> {
    record Ok<T, E>(T value) implements Result<T, E> {}

    record Refused<T, E>(E reason) implements Result<T, E> {}

    static <T, E> Result<T, E> ok(T value) {
        return new Ok<>(value);
    }

    static <T, E> Result<T, E> refused(E reason) {
        return new Refused<>(reason);
    }

    default <R> Result<R, E> then(Function<? super T, Result<R, E>> next) {
        return switch (this) {
            case Ok<T, E>(T value) -> next.apply(value);
            case Refused<T, E>(E reason) -> new Refused<>(reason);
        };
    }

    default <R> R fold(Function<? super T, ? extends R> onOk,
                       Function<? super E, ? extends R> onRefused) {
        return switch (this) {
            case Ok<T, E>(T value) -> onOk.apply(value);
            case Refused<T, E>(E reason) -> onRefused.apply(reason);
        };
    }
}
```

## TABLE This or that
| Aspect | Generic | Object with casts | Interface |
| Checking | While compiling | Only while running | While compiling |
| Knows the type | Yes, exactly | No | Only the common part |
| Good for | Containers, tools | Hardly anything | Common behaviour |
| Choose when | Type is irrelevant but must be kept | Old interfaces | The method calls something on it |

## TEXT Level 4: Architect
The question "generic or not" is about who bears the complexity. A generic tool is written once and used a hundred times: there, a difficult signature is worth it. In a service with one use, everybody pays at each reading.

Beware of generic base layers such as BaseService<T, ID, DTO, MAPPER>. They save lines at the beginning. After a year, each subclass has exceptions, and the base has flags. Two similar services may be similar.

Generic answers over the network need care: in JSON, the type argument is gone, and the receiver must know which one is meant.

## TEXT A design decision
The program calls eight foreign interfaces, each with a similar sequence: call, check status, read JSON, translate errors. Option one: eight clients by hand. Option two: a generic method call(request, type). Option three: an abstract generic class.

The team chooses option two. The common part is a method and not a family, so no inheritance is needed. The special things, such as error codes, remain in the small clients. If the sequence differed at every second one, eight simple clients would be the better choice.

## LIST Common mistakes
- <T> once more at the method. It covers the one of the class. Remove it.
- Trying new T[10]. Does not compile. List<T>, or pass in a creating function.
- A parameter that occurs only once. Superfluous. Wildcard.
- Casting to T without a check. The error comes somewhere else. Class<T> and cast.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Write a generic class | Parameter, constructor, method |
| Working | Method or class parameter? | Call or state of the object |
| Advanced | How do you get the type at runtime? | Class<T>, TypeReference |
| Architect | What is wrong with a generic base service? | Exceptions, flags, coupling |

## LIST Remember
- First concrete, then generic.
- State: class. Call: method.
- Bounds give abilities.
- Lists instead of arrays of T.
- Class<T> if the type is needed while running.
- Tools may be generic, the business rarely is.

# Questions

## THEORY MEDIUM
When does a type parameter belong to the class and when to the method? Why can a static method not use the parameter of the class?
ANSWER: To the class if it describes the state of the object: a `Page<Bike>` contains bikes, and all methods refer to this. To the method if it matters only for one call, such as `<R> Page<R> map(...)`, where each call may have a different result. A static method belongs to no object, and only the object, or rather its use, has a type argument. `Page.empty()` therefore needs its own: `static <T> Page<T> empty()`.
WHY: A common mistake is a `<T>` in front of a normal method of a class that is already called `T`. These are two independent parameters, and the compiler messages then sound absurd: "T cannot be converted to T".

## THEORY HARD
How can a method that reads JSON know that a `List<Bike>` is to be created, although type parameters no longer exist while running?
ANSWER: The information must be passed on. For simple types, `Class<T>` is enough: `read(json, Bike.class)`. `List<Bike>.class` does not exist, though. Libraries therefore demand an anonymous subclass: `new TypeReference<List<Bike>>() {}`. In the class file, the parent of a class is stored with its type arguments, and the library reads this by reflection with `getGenericSuperclass()`. Jackson, Gson (`TypeToken`) and Spring (`ParameterizedTypeReference`) work in this way.
WHY: Erasure concerns objects, not declarations. Signatures of classes, fields and methods keep their generic information. This is also why Spring can distinguish between `Repository<Bike>` and `Repository<Customer>` when injecting.

## MULTIPLE_CHOICE MEDIUM
Which declaration of a method that returns the larger of two values is correct?
OPTIONS:
( ) `static T larger(T a, T b)`
( ) `static <T> T larger(T a, T b)` with `a.compareTo(b)`
(*) `static <T extends Comparable<T>> T larger(T a, T b)`
( ) `static T <T extends Comparable> larger(T a, T b)`
ANSWER: The type parameter stands before the return type, and the bound gives access to `compareTo`. Without it, the compiler knows only the methods of `Object` for `T`.
WHY: Even more general is `<T extends Comparable<? super T>>`. It also accepts types whose parent implements `Comparable`, such as `java.sql.Timestamp`, whose parent class is `Date`.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;
import java.util.function.*;

public class Main {
    static class Box<T> {
        private final T value;
        Box(T value) { this.value = value; }
        <R> Box<R> map(Function<? super T, ? extends R> f) { return new Box<>(f.apply(value)); }
        boolean same(Box<?> other) { return Objects.equals(value, other.value); }
    }

    static <T> List<T> twice(T a) { return List.of(a, a); }

    public static void main(String[] args) {
        Box<Integer> length = new Box<>("bike").map(String::length);
        System.out.println(length.value + 1);
        System.out.println(length.same(new Box<>(4L)) + " " + length.same(new Box<>(4)));
        System.out.println(twice(List.of(1)).size() + " " + length.getClass().equals(new Box<>("x").getClass()));
    }
}
```
ANSWER: It prints `5`, `false true` and `2 true`. `map` turns a box with text into a box with a number. An `Integer` is never equal to a `Long`. `twice` creates a list with two elements, each a list itself. While running, there is only one class `Box`, regardless of the type argument.
WHY: `Box<?>` allows comparing with any box, because only `Object` methods are called on the unknown value.

## CODING MEDIUM
Write a method that groups a list by a key and keeps only the largest element per group. It should work for any types.
ANSWER: Two type parameters: `T` for the elements and `K` for the key. A function supplies the key, a `Comparator` decides. `merge` keeps the better one in each case.
WHY: The wildcards `? super T` and `? extends K` make the method more flexible: a `Comparator<Object>` or a function for a parent type fits as well. A `LinkedHashMap` keeps the order of the first appearance, so results can be repeated.
EXAMPLE:
```java
static <T, K> Map<K, T> largestPerGroup(Collection<? extends T> items,
                                        Function<? super T, ? extends K> key,
                                        Comparator<? super T> order) {
    Map<K, T> best = new LinkedHashMap<>();
    for (T item : items) {
        best.merge(key.apply(item), item, (a, b) -> order.compare(a, b) >= 0 ? a : b);
    }
    return best;
}
```

## SCENARIO MEDIUM
A colleague has built `abstract class CrudService<E, ID, REQ, RES, M extends Mapper<E, REQ, RES>, R extends Repository<E, ID>>`. Nine services extend it, six of which override more than half of the methods. New people need days to understand it. What do you recommend?
ANSWER: I look at what is really common: probably loading by id with "not found", and saving with checks. This fits into two or three small methods that are called, instead of a class one extends. The six services that override most things do not fit the pattern; I would detach them first and write them as normal classes with one repository. The code becomes a little longer but can be read from the top to the bottom. The other three can stay as long as they fit. I would proceed service by service, with the existing tests as security, and show the first one to the team before continuing. For the future: only extract something common after the third case, and as a method, not as a base class.
WHY: Six type parameters are a sign that the class knows everything about its users. The saved lines are paid for in the time everyone needs to understand it.

# Subtopic: Generics › Bounded types and wildcards

# Lesson

## TEXT Big picture
A plain type parameter accepts everything and therefore can do nearly nothing with it. Bounds and wildcards adjust this. A bound says: only types with a certain ability, such as comparable ones. A wildcard says: some type of this family, I do not need to know exactly which. Without them, a method for List<Number> would refuse a List<Integer>, although it only wants to add up numbers. Many regard this as the hardest part of Java, but it rests on a single simple question: do I read or do I write?

## TEXT Level 1: Basics
Think of a fruit stall. A basket labelled "some kind of fruit" (? extends Fruit): whatever you take out, it is fruit. But you may not put anything in, since perhaps it is a basket only for apples and you are holding a pear.

A basket "for apples or something more general" (? super Apple): you may surely put in an apple. But what you take out could be any fruit or even a stone. Our example: numbers and events of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Upper bound | This type or a subtype | T extends Number |
| ? extends X | Unknown subtype of X | Reading |
| ? super X | Unknown parent type of X | Writing |
| ? | Completely unknown | List<?> |
| Invariant | No relation between List<A> and List<B> | List itself |
| PECS | Producer extends, consumer super | Rule for remembering |
| Capture | Internal name for the unknown | capture of ? |

## CODE First example
sum only reads numbers and accepts every kind. fill only writes whole numbers and accepts every list that can hold them.
```java
static double sum(Collection<? extends Number> numbers) {     // reading: extends
    double total = 0;
    for (Number number : numbers) {
        total += number.doubleValue();
    }
    return total;
}

static void fill(Collection<? super Integer> target, int count) {   // writing: super
    for (int i = 1; i <= count; i++) {
        target.add(i);
    }
}

static void demo() {
    List<Number> numbers = new ArrayList<>(List.of(0.5));
    fill(numbers, 3);
    System.out.println(sum(numbers) + " " + sum(List.of(1, 2)));      // 6.5 3.0
}
```

## STEPS Level 2: Working knowledge
Deciding for each parameter:
1. Does the method only take values out of it? ? extends T.
2. Does it only put values in? ? super T.
3. Both? Then exactly T, without a wildcard.
4. Is the type entirely irrelevant, such as for size? ?.
5. Functions: the input is ? super T, the result ? extends R. A Comparator is always ? super T.
6. Return values: no wildcard.
7. Do you need the type a second time in the signature? Then a parameter with a name instead of a wildcard.
8. Do you need a method of the type? A bound: T extends Comparable<T>.

## DIAGRAM Reading or writing
Parameter -> Only reading? : first question
Only reading? -> ? extends T : yes
Only reading? -> Only writing? : no
Only writing? -> ? super T : yes
Only writing? -> Exactly T : no, both
? extends T -> Example: source of copy : producer
? super T -> Example: Comparator : consumer

## TEXT Level 3: Advanced
Why is List<Integer> not a List<Number>? If it were allowed, one could write 3.5 through the second name, and somebody would read an Integer from the first. Arrays permit this and pay for it with a check at each write.

From a List<? extends Number> you may read numbers but only add null. The compiler does not know whether it is a list of Integer or Double. From a List<? super Integer>, you only get Object when reading.

List<?> and List<Object> are different. Into the second you may put anything, but only a List<Object> fits. The first accepts every list but allows no adding.

Wildcard capture: a method swap(List<?> list) cannot simply swap, because the compiler does not know that the element taken out fits in again. A private helper method with a parameter <T> gives the unknown type a name, and it works.

Recursive bounds: <T extends Comparable<T>> means "comparable with itself". For types that only inherit their comparison, such as java.sql.Date from java.util.Date, one needs <T extends Comparable<? super T>>. Collections.sort is declared in this way.

A type parameter can have an upper but no lower bound. <T super Integer> does not exist.

If a parameter has several bounds, the first one decides what remains after erasure. Therefore Collections.max says T extends Object & Comparable: for compatibility with old programs, Object is to remain.

## CODE Production example
An event bus on which listeners register for a type and receive all subtypes, too. The wildcard super lets a general listener, for example for writing to the log, be used for special events. Without it, one would have to write one per type.
```java
final class EventBus {
    private record Registration<E>(Class<E> type, Consumer<? super E> listener) {
        void deliver(Object event) {
            if (type.isInstance(event)) {
                listener.accept(type.cast(event));          // checked, no unchecked cast
            }
        }
    }

    private final List<Registration<?>> registrations = new CopyOnWriteArrayList<>();

    <E> void register(Class<E> type, Consumer<? super E> listener) {
        registrations.add(new Registration<>(type, listener));
    }

    void publish(Object event) {
        for (Registration<?> registration : registrations) {
            registration.deliver(event);
        }
    }
}
```

## TABLE This or that
| Notation | Accepts | Reading gives | Writing |
| List<Number> | Only List<Number> | Number | Any number |
| List<? extends Number> | List<Integer>, List<Double> | Number | Nothing except null |
| List<? super Integer> | List<Integer>, List<Number>, List<Object> | Object | Integer |
| List<?> | Every list | Object | Nothing except null |
| Choose when | Both, reading, writing | See the rule PECS | See the rule PECS |

## TEXT Level 4: Architect
In interfaces that others use, correct wildcards are a kindness. If your method demands Function<T, R> instead of Function<? super T, ? extends R>, sooner or later somebody will need a pointless adapter. Within your own module, this matters little; simple signatures are worth more there.

Wildcards should not become visible to the caller. If users of your class have to write ? themselves, the design is probably too clever.

In Kotlin and Scala, one states once at the class whether it only gives out or only takes in. Java demands it at every use. This explains why Java signatures look longer.

## TEXT A design decision
A library offers an export of any objects with column definitions. Option one: Column<T> with exact types everywhere. Option two: wildcards at all parameters. Option three: only Object.

The team chooses option two at the three public methods and option one inside. A column "created at", defined for the parent type Entity, can now be used for bikes and customers. The inside remains readable. Option three would have shifted errors to the running program.

## LIST Common mistakes
- Adding to a ? extends list. Does not compile. ? super or exactly T.
- A wildcard as a return type. Callers struggle. A concrete type.
- List<Object> as "any list". Accepts nearly nothing. List<?>.
- Comparator<T> without super. General comparators do not fit. ? super T.
- Wildcards everywhere out of habit. Unreadable. Only at public parameters.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does T extends Number mean? | Bound, methods of Number |
| Working | Explain PECS | Reading, writing, example copy |
| Advanced | Why can you not add to ? extends? | Unknown subtype |
| Architect | Where do wildcards belong? | Public parameters, not return values |

## LIST Remember
- Reading extends, writing super.
- Both: no wildcard.
- List<Integer> is no List<Number>.
- ? is not Object.
- Comparator always ? super T.
- No wildcards in return values.

# Questions

## THEORY HARD
What is the difference between `List<?>`, `List<Object>` and the raw type `List`?
ANSWER: `List<?>` is a list of an unknown type: every list fits, one reads `Object`, and one may add nothing except `null`. `List<Object>` is a list into which anything may be put, but only a variable of exactly this type fits; a `List<String>` is refused. The raw `List` switches off the checking: everything fits and everything may be added, and the compiler only warns. For methods that do not care about the type, `List<?>` is right.
WHY: With the raw type, one can put a number into a `List<String>`, and the error only appears when somebody reads it as text. It exists only so that code from before Java 5 continues to compile.

## MULTIPLE_CHOICE MEDIUM
`List<? extends Number> list = new ArrayList<Integer>();` Which statement compiles?
OPTIONS:
( ) `list.add(5);`
( ) `list.add(Double.valueOf(5));`
( ) `Integer first = list.get(0);`
(*) `Number first = list.get(0);`
ANSWER: The compiler only knows that some subtype of `Number` is inside. So one gets at least a `Number` when reading. When writing, it cannot be sure that the value fits.
WHY: That an `ArrayList<Integer>` stands on the right side is not remembered by the compiler; only the type of the variable counts. If one wants to add, the variable must be a `List<Integer>` or `List<? super Integer>`.

## CODING MEDIUM
Write `static void swap(List<?> list, int i, int j)`, which swaps two elements. Explain why a helper method is needed.
ANSWER: With `List<?>`, the compiler does not know that the element taken out of this list may be put in again. The private helper method gives the unknown type a name, `T`. When it is called, the compiler assigns the unknown type to this name (wildcard capture), and the types fit.
WHY: One could declare the public method directly with `<T>`. The wildcard shows callers more simply that the type is irrelevant. `Collections.swap` in the JDK has the same signature.
EXAMPLE:
```java
static void swap(List<?> list, int i, int j) {
    swapCaptured(list, i, j);
}

private static <T> void swapCaptured(List<T> list, int i, int j) {
    T first = list.get(i);
    list.set(i, list.get(j));
    list.set(j, first);
}
```

## SCENARIO MEDIUM
Your library has the method `void sortBikes(List<Bike> bikes, Comparator<Bike> order)`. Users complain: they have a `List<CargoBike>` and a `Comparator<Vehicle>`, and nothing fits. How do you change the signature, and what do you consider?
ANSWER: `<T extends Bike> void sortBikes(List<T> bikes, Comparator<? super T> order)`. The list is read and written when sorting, so it needs an exact type, but this may be a subtype of `Bike`; hence the parameter with a bound. The comparator only takes in values, it is a consumer, so `? super T`: whoever can compare vehicles can also compare cargo bikes. Existing calls continue to compile, because `T = Bike` fits. After erasure, the method is still called `sortBikes(List, Comparator)`, so programs that have already been compiled keep working as well. I add tests that compile exactly the reported cases.
WHY: `List<? extends Bike>` would be wrong here: one could call `sort` on it, but not in every case write elements back in one's own code. The difference to a named parameter only shows when writing.

## CODE_OUTPUT HARD
What does this program print?
```java
import java.util.*;

public class Main {
    static String kind(Collection<?> c) { return "collection"; }
    static String kind(List<? extends Number> l) { return "numbers " + l.size(); }

    static <T extends Comparable<? super T>> T max(Collection<? extends T> items) {
        Iterator<? extends T> it = items.iterator();
        T best = it.next();
        while (it.hasNext()) {
            T next = it.next();
            if (next.compareTo(best) > 0) best = next;
        }
        return best;
    }

    public static void main(String[] args) {
        List<Integer> ints = List.of(3, 9, 4);
        Collection<Integer> same = ints;
        System.out.println(kind(ints) + ", " + kind(same) + ", " + kind(List.of("a")));
        System.out.println(max(ints) + " " + max(Set.of("b")) + " " + max(List.of("x", "abc")));
    }
}
```
ANSWER: It prints `numbers 3, collection, collection` and `9 b x`. The more special overload fits a `List<Integer>`. For the variable of the type `Collection`, only the static type counts. A `List<String>` is not a `List<? extends Number>`, so the general one remains. `max` finds the largest by the natural order, "x" comes after "abc".
WHY: Overloads are chosen while compiling, when type arguments still exist. Two methods that differ only in the argument, such as `f(List<String>)` and `f(List<Integer>)`, would not be allowed, as they are the same after erasure.

# Subtopic: Generics › Type erasure

# Lesson

## TEXT Big picture
Type erasure means that the compiler checks type parameters and then removes them. In the finished program, List<String> and List<Integer> are both just List. The reason is history: when generics came with Java 5, there were already millions of old programs, and they were to continue to run and work together with new code. C# decided differently and offered two sets of collections. Erasure explains nearly all the odd restrictions of generics: no new T(), no T.class, no overloads that differ only in the argument.

## TEXT Level 1: Basics
Think of a customs check. At the border, officers look closely at the label and content of each box. Behind the border, the labels are taken off, since everything has been checked. Inside the country, all boxes look the same.

The compiler is the border. If someone smuggles a box past it, for example with a raw type, nobody inside notices, until it is opened. Our example: a list of bike codes.

## TABLE Key terms
| Term | Meaning | Small example |
| Erasure | T becomes its bound, usually Object | List<String> becomes List |
| Inserted cast | Compiler adds it when reading | (String) list.get(0) |
| Bridge method | Added so that overriding works | compareTo(Object) |
| Heap pollution | Wrong content behind a type | Number in List<String> |
| Reifiable | Type fully known while running | String[], List<?> |
| Unchecked warning | Compiler cannot check | (List<String>) object |

## CODE First example
Both lists have the same class. The smuggled number is only noticed when it is read as text.
```java
List<String> texts = new ArrayList<>();
List<Integer> numbers = new ArrayList<>();
System.out.println(texts.getClass() == numbers.getClass());       // true

@SuppressWarnings({"rawtypes", "unchecked"})
Runnable smuggle = () -> ((List) texts).add(42);                  // only a warning
smuggle.run();
System.out.println(texts.size());                                 // 1, nobody has noticed
try {
    String first = texts.get(0);                                  // hidden cast
} catch (ClassCastException e) {
    System.out.println("found here");                             // found here
}
```

## STEPS Level 2: Working knowledge
What does not work because of it, and what to do instead:
1. new T(): pass in a Supplier<T>, such as Bike::new.
2. new T[10]: use a List<T>, or pass in an IntFunction<T[]>.
3. T.class: pass in Class<T>.
4. x instanceof List<String>: check for List<?>, then the elements.
5. Two methods f(List<String>) and f(List<Integer>): give them different names.
6. static T field: not possible, as the class exists only once.
7. catch (T e): not possible. Catch a concrete type.
8. Take the warning "unchecked" as a message: here the check at the border is missing.

## DIAGRAM What the compiler does
class Box<T extends Number> -> Check the types : while compiling
Check the types -> T becomes Number : erasure
Check the types -> Casts inserted : at the callers
T becomes Number -> Bytecode : without T
Casts inserted -> Bytecode : checkcast
Bytecode -> JVM : knows only Box

## TEXT Level 3: Advanced
What becomes of T? Its first bound. <T> becomes Object, <T extends Number> becomes Number. So reading a field of type T within the class needs no cast, but the caller gets one.

Bridge methods: a class implements Comparable<Bike> with compareTo(Bike). After erasure, the interface demands compareTo(Object). The compiler adds this method, which casts and calls the right one. One sees it with reflection (isBridge) and as an additional line in stack traces. It is also the reason why a wrong type passed through a raw type leads to a ClassCastException in a method that you did not write.

Not everything is erased. Declarations keep their generic signature in the class file: parent class, interfaces, fields, methods. Reflection can read this with getGenericType. Libraries for JSON and Spring rely on it. What is lost is the argument of an individual object.

A method with a generic parameter list, <T> T[] toArray(T... values), creates an array of the erased type at the caller. If the array is given out, a ClassCastException can arise in a surprising place. @SafeVarargs is a promise: this method does nothing dangerous with the array.

An unchecked cast is sometimes necessary, such as in a cache with Class<?> as the key. Then hide it in one small method where you can prove that the type is right.

Project Valhalla is working on generics for primitive types. What is planned there may change; do not build on it today.

## CODE Production example
A store for values of different types, safe for the caller. The key carries the type while running. The check happens when putting in and taking out by means of Class.cast, so no unchecked cast is needed and nothing wrong can be smuggled in.
```java
final class Attributes {
    record Key<T>(String name, Class<T> type) {
        Key {
            Objects.requireNonNull(name);
            Objects.requireNonNull(type);
        }
    }

    private final Map<Key<?>, Object> values = new ConcurrentHashMap<>();

    <T> void put(Key<T> key, T value) {
        values.put(key, key.type().cast(Objects.requireNonNull(value)));   // stops smuggling at once
    }

    <T> Optional<T> get(Key<T> key) {
        return Optional.ofNullable(key.type().cast(values.get(key)));      // cast(null) gives null
    }
}
```

## TABLE This or that
| Aspect | Generics in Java | Arrays in Java | Generics in C# |
| Type while running | Erased | Known | Known |
| Wrong writing is noticed | While compiling | While running | While compiling |
| Primitive types | No | Yes | Yes |
| Old code | Continues to work | Continues to work | Separate collections |
| Choose when | Default | Primitive values, speed | Not available in Java |

## TEXT Level 4: Architect
Erasure appears at the borders of the system. When reading JSON, from a cache or from a queue, the argument is missing, and somebody claims with a cast that it is right. A list read as List<Bike> may contain LinkedHashMap objects, and it fails three layers further inside. Pass on complete type information there, and check immediately.

Unchecked warnings are a good measure of quality. A module with none cannot fail at a hidden cast, as long as all callers also compile without warnings. Switch them on in the build (-Xlint:unchecked), and treat new ones as errors.

## TEXT A design decision
A cache in Redis returns values of different types. Option one: <T> T get(String key) with an unchecked cast. Option two: get(String key, Class<T> type). Option three: typed keys that carry name and type together.

The team chooses option three. With option one, every wrong use compiles, and the error appears somewhere else. Option two is safe, but writer and reader can state different types. With the key as a constant, there is one place that determines it. For three values in total, option two would be enough.

## LIST Common mistakes
- Suppressing unchecked warnings generally. Errors appear far away. In one small place, with a proof.
- (List<Bike>) from an unknown source. The cast checks nothing. Check the elements.
- Raw types in new code. The border is open. Always an argument.
- Reading JSON with List.class. Contains maps instead of objects. TypeReference.
- Overloads by argument. Do not compile. Different names.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What remains of List<String> while running? | List, casts inserted |
| Working | How do you create an object of type T? | Supplier or Class passed in |
| Advanced | What is a bridge method? | Overriding after erasure, example |
| Architect | Where does erasure cause errors in systems? | JSON, caches, queues at the border |

## LIST Remember
- Checked at the border, then the label is gone.
- T becomes its first bound.
- Casts stand at the caller.
- Declarations keep their signature.
- Pass in the type if it is needed.
- Every unchecked warning is an open gate.

# Questions

## THEORY MEDIUM
Why does `new T()` not compile, and how do you write a generic method that creates objects nevertheless?
ANSWER: While running, `T` no longer exists; only its bound, usually `Object`, remains. The JVM would not know which class to create, and the compiler cannot know either whether every possible type has a constructor without parameters. The usual solution is a `Supplier<T>`: `static <T> T create(Supplier<T> factory)`, called with `create(Bike::new)`. The alternative is `Class<T>` with `getDeclaredConstructor().newInstance()`, but this moves errors to the running program.
WHY: The supplier is better than reflection: the compiler checks that the constructor exists, parameters are possible, `() -> new Bike("B-1")`, and it is also quick.

## THEORY HARD
What is a bridge method, and why does the compiler create it?
ANSWER: `class Bike implements Comparable<Bike>` contains `compareTo(Bike)`. After erasure, the interface demands `compareTo(Object)`. For the JVM these are two different signatures, so nothing would be overridden. The compiler therefore adds `compareTo(Object o)`, which casts to `Bike` and calls the real method. The same thing happens when an overriding method returns a more special type. Bridge methods are marked as `bridge` and `synthetic` and are visible by reflection.
WHY: This explains a riddle in stack traces: a `ClassCastException` in the class `Bike` at the line of the class declaration comes from the bridge, because somebody passed in the wrong type through a raw type.

## MULTIPLE_CHOICE MEDIUM
Which two methods may stand in the same class?
OPTIONS:
( ) `void save(List<Bike> b)` and `void save(List<Customer> c)`
( ) `void save(Set<Bike> b)` and `void save(Set<?> any)`
(*) `void save(List<Bike> b)` and `void save(Set<Bike> b)`
( ) `void save(Optional<Bike> b)` and `void save(Optional<String> s)`
ANSWER: After erasure, the signatures must differ. `save(List)` and `save(Set)` do, the others become identical and are refused by the compiler with "same erasure".
WHY: Different names, such as `saveBikes` and `saveCustomers`, are the simplest way out and are also easier to read.

## MULTIPLE_CHOICE HARD
`List<Integer> ids = (List<Integer>) cache.get("ids");` The cache actually contains a `List<String>`. Where does the program fail?
OPTIONS:
( ) At this line, because the cast checks the type
(*) Only later, when an element is used as an `Integer`
( ) Already when compiling, because the types do not fit
( ) Nowhere, since the values are converted automatically
ANSWER: The cast can only check "is it a List?", because the argument is erased. The compiler gives a warning. The hidden cast to `Integer` only takes place when reading an element.
WHY: `ids.size()` or printing the list even works. This is why such errors appear far from their cause. The check belongs directly behind the cache, for example by going through the elements once.

## CODE_OUTPUT HARD
What does this program print?
```java
import java.lang.reflect.*;
import java.util.*;

public class Main {
    static class Bike implements Comparable<Bike> {
        List<String> tags = new ArrayList<>();
        public int compareTo(Bike other) { return 0; }
    }

    public static void main(String[] args) throws Exception {
        long methods = Arrays.stream(Bike.class.getDeclaredMethods())
                .filter(m -> m.getName().equals("compareTo")).count();
        long bridges = Arrays.stream(Bike.class.getDeclaredMethods()).filter(Method::isBridge).count();
        System.out.println(methods + " " + bridges);
        System.out.println(Bike.class.getDeclaredField("tags").getGenericType());
        System.out.println(new Bike().tags.getClass());
    }
}
```
ANSWER: It prints `2 1`, `java.util.List<java.lang.String>` and `class java.util.ArrayList`. Besides the written `compareTo(Bike)`, there is the bridge `compareTo(Object)`. The declaration of the field keeps its type argument in the class file; the object itself knows nothing about it.
WHY: Frameworks use exactly this: the type of a field or parameter can be read, the content of any list cannot.

## CODING MEDIUM
Write a method `<T> List<T> onlyOfType(Collection<?> items, Class<T> type)` that returns all elements of a certain type from a mixed collection, without a warning from the compiler.
ANSWER: `type.isInstance` checks while running, and `type.cast` returns the value as `T`. So neither an unchecked cast nor `@SuppressWarnings` is needed. Elements with `null` are left out, because `isInstance(null)` is false.
WHY: For primitive types, one must pass `Integer.class` and not `int.class`; the latter never matches an object. With `(T) item`, the method would compile with a warning but filter nothing.
EXAMPLE:
```java
static <T> List<T> onlyOfType(Collection<?> items, Class<T> type) {
    return items.stream()
            .filter(type::isInstance)
            .map(type::cast)
            .toList();
}
```

## SCENARIO HARD
A service reads `List<Bike>` from JSON: `List<Bike> bikes = mapper.readValue(json, List.class);`. It compiles with a warning. In production comes: "class java.util.LinkedHashMap cannot be cast to class Bike", but only in a completely different class. Explain it and solve it, also for the future.
ANSWER: `List.class` tells the library only "a list". It does not know the element type and creates a `LinkedHashMap` for each JSON object. The assignment to `List<Bike>` is unchecked, so everything seems fine until an element is used as a `Bike`, that is, in the other class. The solution: `mapper.readValue(json, new TypeReference<List<Bike>>() {})`, or a record as a wrapper, `BikeList(List<Bike> bikes)`. For the future, I switch on `-Xlint:unchecked` and let new warnings break the build, since the compiler had reported it. Then I search for further uses of `List.class` and `Map.class` and for `@SuppressWarnings("unchecked")`. A test that reads real JSON and accesses a field of the first element would have found the mistake; checking only the size would not.
WHY: The message names a place that is innocent. Whoever knows erasure looks for the last unchecked cast before it.
