# Topic: Modern Java (8 to 21)

# Lesson

## TEXT Big picture
Java 8 from 2014 and Java 21 from 2023 are the same language, and yet code written for them looks different. Lambdas and streams changed how data is evaluated. Records, sealed types and pattern matching changed how data is described. Virtual threads changed how servers wait. Whoever learned Java years ago can still read everything, but often writes three times as much as needed. This topic shows the new tools, which problem each of them solves, and when the old way is still the better one.

## TEXT Level 1: Basics
Think of a workshop that has existed for thirty years. The old tools still hang on the wall and work. Every half year a new one is added. Nobody has to throw the hammer away, but whoever drives in a hundred screws by hand although a cordless screwdriver lies beside them wastes time.

Our example in this topic is a small parcel service: parcels are accepted, sorted, priced and delivered.

## TABLE Key terms
| Term | Meaning | In the parcel service |
| Lambda | Behaviour as a value | Condition for sorting |
| Stream | Evaluation in steps | Weight per city |
| Record | Class for unchangeable data | Parcel |
| Sealed type | Closed set of variants | Letter, Box, Pallet |
| Pattern matching | Check and take apart | switch over the kind |
| Virtual thread | Very cheap thread | One per delivery request |
| LTS version | Is supported for years | 17, 21, 25 |

## STEPS Level 2: Working knowledge
What came when, in final form:
1. Java 8: lambdas, streams, Optional, java.time, default methods, CompletableFuture.
2. Java 9: modules, List.of and its relatives.
3. Java 10 and 11: var, the HTTP client, new String methods.
4. Java 14 and 15: switch expressions, text blocks.
5. Java 16 and 17: records, instanceof with a pattern, sealed classes.
6. Java 21: patterns in switch, record patterns, virtual threads.
7. Java 25: scoped values, compact main methods.

A good order for learning: lambdas and functional interfaces, streams, Optional, then records, sealed classes and patterns together, and concurrency last.

## DIAGRAM How the parts belong together
Functional interfaces -> Lambdas : type
Lambdas -> Streams : steps
Streams -> Optional : result
Lambdas -> CompletableFuture : next step
Records -> Pattern matching : taken apart
Sealed classes -> Pattern matching : complete
Streams -> Records : collect into

## TEXT Level 3: Advanced
Three ideas run through the new versions.

First: say what and not how. A stream describes the result, a switch expression delivers a value, a record names its data. The compiler and the library take care of the rest.

Second: values that do not change. Records, List.of, Optional and java.time have no setters. They can be passed on without fear and used by several threads.

Third: the compiler checks more. A switch over a sealed type without a default does not compile if a variant is missing. An error from production becomes an error in the editor.

New features often appear as a preview first. They must be switched on with a flag and may change or disappear, as happened with string templates. Do not use previews in production.

A source for old bytecode is not enough to run on an old version. With the option release, the compiler also checks that you use only methods that existed there. With source and target alone, List.of compiles for Java 8 and fails at runtime.

## CODE Production example
A record, a sealed interface, a switch with patterns and a stream work together. If a fourth kind is added, the compiler points to the switch.
```java
sealed interface Parcel permits Letter, Box, Pallet {}
record Letter(String city) implements Parcel {}
record Box(String city, int grams) implements Parcel {}
record Pallet(String city, int count) implements Parcel {}

class Prices {
    static int cents(Parcel parcel) {
        return switch (parcel) {
            case Letter letter -> 100;
            case Box(String city, int grams) when grams > 10_000 -> 1_900;
            case Box box -> 600;
            case Pallet(String city, int count) -> 5_000 * count;
        };
    }

    static String city(Parcel parcel) {
        return switch (parcel) {
            case Letter(var city) -> city;
            case Box(var city, var grams) -> city;
            case Pallet(var city, var count) -> city;
        };
    }

    static Map<String, Integer> revenuePerCity(List<Parcel> parcels) {
        return parcels.stream().collect(Collectors.groupingBy(
                Prices::city, TreeMap::new, Collectors.summingInt(Prices::cents)));
    }
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do I pass on behaviour? | Lambda expressions, Functional interfaces |
| How do I evaluate a list? | Streams API |
| What if there is no result? | Optional |
| How do I describe data? | Records, Sealed classes |
| How do I tell variants apart? | Pattern matching and switch expressions |
| How do I calculate with time zones? | Date and Time API |
| How do I wait for many calls? | Virtual threads, CompletableFuture |
| How do I call another service? | HTTP Client API |

## TEXT Level 4: Architect
Choose an LTS version and plan the change to the next one, which appears every two years. The jump from 8 to 17 is hard because internal classes were closed and Java EE packages removed. From 17 to 21 is usually a matter of days, mostly spent on updating libraries.

Agree in the team what the new style is. Without this, five styles stand side by side. Short rules are enough: records for data without identity, var only if the type is visible, streams up to a few steps.

Do not rewrite code only because it is old. Change it when you touch it anyway, and let tools such as OpenRewrite do the mechanical part.

## TEXT A design decision
A service runs on Java 11, and support for libraries is ending. Option one: change to 17. Option two: directly to 21. Option three: wait for the version after next.

The team chooses option two. The effort is hardly greater than for 17, as the difficult part, closed internals, is the same. In return it gets virtual threads and patterns. Before that, all libraries that change bytecode are updated, because these break first.

## LIST Common mistakes
- Using preview features in production. They change or disappear. Wait for the final form.
- Forcing everything into streams. Hard to read. A loop is allowed.
- Records for JPA entities. They need a changeable class. Records for data in transit.
- Compiling with source and target. Fails only at runtime. Use release.
- A default in each switch over sealed types. The compiler no longer helps. Leave it out.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What was new in Java 8? | Lambdas, streams, Optional, java.time |
| Working | When do you use a record? | Data without identity, unchangeable |
| Advanced | What do sealed types bring? | Complete switch, checked by the compiler |
| Architect | How do you plan an upgrade? | LTS, libraries first, small steps |

## LIST Remember
- Describe what, not how.
- Prefer values that do not change.
- Let the compiler check completeness.
- LTS versions for production.
- The old way is sometimes the better one.

# Subtopic: Lambda expressions

# Lesson

## TEXT Big picture
Sorting parcels by weight, by city or by date: the sorting is always the same, only the comparison differs. A lambda lets you hand over just this difference. That sounds small but changes how interfaces are designed. A method no longer needs ten variants or a parameter with a kind but receives the behaviour from its caller. This lesson is about the points where lambdas cause trouble in daily work: captured variables, exceptions, the moment of execution and searching for errors.

## TEXT Level 1: Basics
Think of a courier to whom you give a sealed note: "If nobody is at home, ring at the neighbour's." You write it now, it is carried out later, perhaps never. The courier need not know what it says, only when to open it.

A lambda is such a note. The most important thing about it is the difference between writing and carrying out. Two spellings are common: one expression without return, or a block in braces with return.

## TABLE Key terms
| Term | Meaning | Example |
| Parameter list | What comes in | (a, b) |
| Body | What is to be done | a.grams() - b.grams() |
| Target type | Interface expected at this place | Comparator |
| Capture | Use of a variable from outside | limit |
| Effectively final | Never assigned again | int limit = 5 |
| Method reference | Name of an existing method | Parcel::grams |

## CODE First example
The note is written first and carried out later. The output shows the order.
```java
public class Main {
    static void deliver(boolean atHome, Runnable otherwise) {
        if (atHome) {
            System.out.println("delivered");
        } else {
            otherwise.run();
        }
    }

    public static void main(String[] args) {
        Runnable neighbour = () -> System.out.println("rang at the neighbour's");
        System.out.println("note written");
        deliver(true, neighbour);       // delivered
        deliver(false, neighbour);      // rang at the neighbour's
    }
}
```

## STEPS Level 2: Working knowledge
The four kinds of method reference:
1. Static method: Integer::parseInt means text -> Integer.parseInt(text).
2. Method of a certain object: printer::print means p -> printer.print(p).
3. Method of the parameter: Parcel::grams means p -> p.grams().
4. Constructor: Parcel::new.

Rules that help daily:
5. Build comparisons from parts: Comparator.comparing(Parcel::city).thenComparingInt(Parcel::grams).
6. Do not write a - b for comparing numbers. It overflows with large values. Use Integer.compare.
7. Expensive texts for the log as a supplier: they are only built if the level is active.
8. If a variable has to change, return a result instead of capturing it.
9. A lambda with more than about three lines becomes a method with a name.

## DIAGRAM Written now, run later
Caller -> Lambda : writes
Lambda -> Captured values : copies
Caller -> Method : hands over
Method -> Lambda : runs when needed
Lambda -> Result : returns
Result -> Method : is used

## TEXT Level 3: Advanced
The value of a local variable is copied when the lambda is created. For an object, only the reference is copied: the object itself may change until the lambda runs. If a list is captured and emptied before the run, the lambda sees an empty list.

A field is not copied. The lambda captures this, and through it the whole surrounding object. If you register such a lambda with a long-lived object, for example as a listener, and never remove it, the surrounding object can never be released. This is a frequent memory leak. Copy the value needed into a local variable first.

You cannot remove a listener with a second, identical lambda. Two lambdas with the same text are different objects. Keep the first one in a variable.

An exception appears where the lambda runs, not where it was written. If that is another thread, the stack trace does not show who created it. Add the missing information to the message.

A captured value makes a new object at each evaluation, without capture the JVM usually reuses one. The specification promises neither, so never compare lambdas with ==.

return within a lambda ends only the lambda. In forEach it works like continue, not like break.

## CODE Production example
Validation with rules as data. Each rule has a name and a condition, so all violations are reported at once, and a new rule is a new line.
```java
record Parcel(String city, int grams, int cents) {}

record Rule(String message, Predicate<Parcel> fulfilled) {}

class ParcelCheck {
    private final List<Rule> rules;

    ParcelCheck(int maxGrams) {
        this.rules = List.of(
                new Rule("city is missing", p -> p.city() != null && !p.city().isBlank()),
                new Rule("heavier than " + maxGrams + " g", p -> p.grams() <= maxGrams),
                new Rule("price is negative", p -> p.cents() >= 0));
    }

    List<String> violations(Parcel parcel) {
        return rules.stream()
                .filter(rule -> !rule.fulfilled().test(parcel))
                .map(Rule::message)
                .toList();
    }
}
```

## TABLE This or that
| Spelling | Strength | Choose when |
| Lambda | Everything visible at one place | Short, used once |
| Method reference | Has a name, reads easily | The method already exists |
| Local variable of type Predicate | Can be combined | Used twice in one method |
| Class with an interface | State, tests, own name | Rule of the business |
| Anonymous class | Several methods, own this | Rarely |

## TEXT Level 4: Architect
A parameter with behaviour is a promise. State in the documentation when the lambda is called: at once or later, once or several times, in which thread, and whether it may throw. Without this, callers make assumptions that break with the next change.

Never call foreign behaviour while holding a lock. You do not know what it does; it may take long or want the same lock.

Rules of the business that only exist as lambdas in a list cannot be found by their name. If the department speaks of a rule, it should have a name in the code.

## TEXT A design decision
A library for sending parcels needs an action for failures. Option one: a parameter Consumer with the error. Option two: an interface FailureHandler with one method. Option three: an event that others can subscribe to.

The team chooses option two. Callers can still pass a lambda, but the name appears in the documentation, and a second method with a default can be added later without breaking anybody. Option one would be right inside a single class.

## LIST Common mistakes
- Comparing with subtraction. Overflow, wrong order. Integer.compare.
- Listener with this in a long-lived object. Memory leak. Remove it or copy the value.
- return to leave forEach. Only ends one round. Loop or anyMatch.
- Changing a captured list. Errors with several threads. Collect a result.
- Catching everything in the lambda. Errors disappear. Let them through or wrap them.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which kinds of method reference are there? | Static, object, parameter, constructor |
| Working | What is captured? | Copy of the value, reference for objects |
| Advanced | How does a lambda cause a leak? | this is captured, long-lived listener |
| Architect | What do you document for a callback? | When, how often, thread, exceptions |

## LIST Remember
- Written now, run later.
- Values are copied, objects are shared.
- Fields capture the whole object.
- Comparisons from parts, never by subtraction.
- Longer than three lines needs a name.

# Subtopic: Functional interfaces

# Lesson

## TEXT Big picture
A lambda has no type of its own. It needs an interface that says what goes in and what comes out. Every interface with exactly one abstract method is suitable, even if it was written long before Java 8, such as Runnable or Comparator. The package java.util.function offers 43 ready-made ones. Whoever knows its few basic forms can read nearly every modern library, because they appear everywhere: in streams, in Optional, in CompletableFuture and in Spring. And whoever designs an interface has to decide when a ready-made form is enough and when a name of one's own is better.

## TEXT Level 1: Basics
Think of sockets and plugs. The socket determines the shape: how many pins, which voltage. Any device with a fitting plug can be connected, whether a lamp or a drill. The functional interface is the socket, the lambda the device.

Four shapes cover nearly everything: something in and something out (Function), something in and yes or no out (Predicate), only in (Consumer), only out (Supplier).

## TABLE Key terms
| Interface | Method | In the parcel service |
| Function | apply | Parcel to price |
| Predicate | test | Is it too heavy? |
| Consumer | accept | Print a label |
| Supplier | get | Next parcel number |
| BinaryOperator | apply | Two weights to one |
| ToIntFunction | applyAsInt | Weight without a box |
| Runnable | run | Do something |

## CODE First example
The four basic forms and how they are joined. andThen runs the second after the first.
```java
public class Main {
    public static void main(String[] args) {
        Supplier<String> number = () -> "P-17";
        Function<String, String> label = n -> "[" + n + "]";
        Predicate<String> special = n -> n.endsWith("7");
        Consumer<String> print = text -> System.out.println("label " + text);

        String parcel = number.get();
        if (special.test(parcel)) {
            print.accept(label.andThen(String::toLowerCase).apply(parcel));   // label [p-17]
        }
    }
}
```

## STEPS Level 2: Working knowledge
How to find the right one by its name:
1. Bi in front means two parameters: BiFunction, BiPredicate.
2. Operator means that input and output have the same type: UnaryOperator, BinaryOperator.
3. Int, Long or Double in front means a primitive input: IntPredicate, IntFunction.
4. ToInt means a primitive output: ToIntFunction.
5. There is nothing for three parameters. Put them into a record or write your own interface.

When writing your own:
6. Exactly one abstract method. Default and static methods do not count, nor do methods of Object such as equals.
7. Add @FunctionalInterface. The compiler then refuses a second abstract method.
8. Choose a name from the business, such as PriceRule.
9. For parameters, use wildcards: Predicate<? super T>, Function<? super T, ? extends R>.

## DIAGRAM Which form fits
What do you need -> Function : in and out
What do you need -> Predicate : in, yes or no
What do you need -> Consumer : only in
What do you need -> Supplier : only out
Function -> UnaryOperator : same type
Function -> Own interface : name or exception

## TEXT Level 3: Advanced
andThen and compose differ only in the order. f.andThen(g) calculates f first, f.compose(g) calculates g first. If in doubt, use andThen, as it reads from left to right.

and and or of Predicate stop early, like && and ||. Predicate.not (Java 11) makes negated method references readable: filter(Predicate.not(String::isBlank)).

The primitive variants avoid boxes. A Function from Integer to Integer creates objects for larger numbers with each call; an IntUnaryOperator creates none. With a hundred calls this does not matter, with a hundred million it does.

None of the ready-made forms allows checked exceptions. Callable does, and it is otherwise like Supplier. For the rest, write your own interface with throws.

Overloads that differ only in the functional interface are a trap for callers. With run(Function) and run(ToIntFunction), a lambda without a stated type is ambiguous, and the caller must cast. Give the methods different names instead, as Comparator does with comparing and comparingInt.

Two interfaces with the same shape are not interchangeable. A Predicate is not a Function to Boolean. With a method reference you can convert: Function<Parcel, Boolean> f = predicate::test.

## CODE Production example
An interface with a name from the business that can still be written as a lambda. The default methods let rules be combined, and the static method gives the starting point.
```java
record Parcel(String city, int grams) {}

@FunctionalInterface
interface PriceRule {
    int cents(Parcel parcel);

    default PriceRule plus(PriceRule other) {
        return parcel -> Math.addExact(cents(parcel), other.cents(parcel));
    }

    default PriceRule atMost(int limit) {
        return parcel -> Math.min(limit, cents(parcel));
    }

    default PriceRule onlyIf(Predicate<? super Parcel> condition) {
        return parcel -> condition.test(parcel) ? cents(parcel) : 0;
    }

    static PriceRule fixed(int cents) {
        return parcel -> cents;
    }
}

class Tariffs {
    static final PriceRule ISLAND = PriceRule.fixed(700)
            .onlyIf(parcel -> parcel.city().equals("Sylt"));

    static final PriceRule STANDARD = PriceRule.fixed(400)
            .plus(parcel -> parcel.grams() / 100)
            .atMost(1_500)
            .plus(ISLAND);
}
```

## TABLE This or that
| Form | Strength | Choose when |
| java.util.function | Known to all, fits everywhere | General helpers |
| Own interface | Name, documentation, default methods | Terms of the business |
| Own interface with throws | Checked exceptions remain visible | Files, database |
| Interface with several methods | Belongs together | More than one behaviour |

## TEXT Level 4: Architect
In a public interface, a name of its own is usually worth it. PriceRule in a signature tells more than Function from Parcel to Integer, and you can add default methods later. With Function that is not possible.

A second abstract method in a published functional interface breaks every caller with a lambda. The annotation protects your own build, but the promise is made to others. So consider early whether the interface really will have only one method for ever.

Keep functions free of side effects if they are to be combined. If a rule writes to the database, the order suddenly matters, and combining becomes dangerous.

## TEXT A design decision
Partners are to supply their own price calculation. Option one: Function from Parcel to Integer. Option two: the interface PriceRule. Option three: an abstract class.

The team chooses option two. The name and the unit cents are in the interface, partners can write a lambda or a class, and combining is built in. Option three would force inheritance and forbid lambdas.

## LIST Common mistakes
- An own interface for each case. Nothing fits together. First look into java.util.function.
- Function from Integer to Integer in hot code. Many boxes. Primitive variant.
- Overloads by functional interface. Callers must cast. Different names.
- Parameters without wildcards. Fitting functions are refused. super and extends.
- Leaving out the annotation. Somebody adds a second method. @FunctionalInterface.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Name the four basic forms | Function, Predicate, Consumer, Supplier |
| Working | What does @FunctionalInterface do? | Check by the compiler, not a condition |
| Advanced | Why Predicate<? super T>? | Accepts conditions for supertypes |
| Architect | Own interface or Function? | Name, later extension, public |

## LIST Remember
- Exactly one abstract method.
- Four basic forms, the rest is naming.
- Bi, Operator, To and Int explain the name.
- Primitive variants for hot code.
- Own name for terms of the business.

# Questions

## THEORY MEDIUM
Which methods in an interface do not count as abstract when the compiler decides whether it is a functional interface? Is the annotation `@FunctionalInterface` necessary?
ANSWER: Not counted are default methods, static and private methods, and abstract methods that match a public method of `Object`, such as `equals`. This is why `Comparator` is a functional interface although it declares both `compare` and `equals`. The annotation is not necessary for using a lambda; the single abstract method is enough. It makes the compiler refuse the interface as soon as somebody adds a second one.
WHY: The annotation protects those who use the interface: without it, a second method compiles in your project, and the lambdas of all callers break.

## THEORY HARD
A method has the parameter `Predicate<T> condition` in a class `Store<T>`. Why is `Predicate<? super T>` better? Give an example.
ANSWER: A `Predicate` only consumes values. A condition that can check any `Object` or any `Parcel` can also check an `ExpressParcel`. With `Predicate<T>`, however, a `Store<ExpressParcel>` accepts only a `Predicate<ExpressParcel>`, and an existing `Predicate<Parcel>` does not compile. `? super T` allows it. For results the reverse applies: `Function<? super T, ? extends R>`.
WHY: With a lambda written directly in the call, you do not notice the difference, since its type is adapted. It becomes visible as soon as somebody has the condition in a variable or gets it from another method. The rule is called PECS: producer extends, consumer super.

## MULTIPLE_CHOICE MEDIUM
Which interface from `java.util.function` fits `parcel -> parcel.grams()` best if `grams()` returns an `int` and no boxes should arise?
OPTIONS:
( ) `IntFunction<Parcel>`
(*) `ToIntFunction<Parcel>`
( ) `IntUnaryOperator`
( ) `Function<Parcel, Integer>`
ANSWER: `To` stands for the output: `ToIntFunction<Parcel>` takes a `Parcel` and returns an `int`.
WHY: `IntFunction<Parcel>` is the reverse: an `int` goes in and a `Parcel` comes out. `IntUnaryOperator` has `int` on both sides. `Function<Parcel, Integer>` fits the shape but puts each result into an `Integer`.

## CODE_OUTPUT MEDIUM
What is printed?
```java
import java.util.function.*;

public class Main {
    static boolean check(String name, boolean result) {
        System.out.print(name + " ");
        return result;
    }

    public static void main(String[] args) {
        Function<Integer, Integer> plus = x -> x + 1;
        Function<Integer, Integer> times = x -> x * 10;
        System.out.println(plus.andThen(times).apply(2) + " " + plus.compose(times).apply(2));

        Predicate<Integer> a = x -> check("a", x > 5);
        Predicate<Integer> b = x -> check("b", x > 1);
        System.out.println(a.or(b).test(9));
        System.out.println(a.and(b).test(2));
    }
}
```
ANSWER: The first line is `30 21`. `andThen` calculates 2 + 1 first, then times 10. `compose` begins with the other function: 2 times 10, then plus 1. The second line is `a true`: `a` is true, so `or` does not ask `b` any more. The third line is `a false`: `a` is false, so `and` stops.
WHY: `and` and `or` behave like `&&` and `||`. If the second condition has a side effect or loads something, it does not always happen.

## CODING MEDIUM
The interfaces of `java.util.function` do not allow checked exceptions. Write an interface `ThrowingFunction<T, R>` and a method that turns it into a normal `Function`, so that `Files::readString` can be used in a stream.
ANSWER: The interface declares `throws Exception`. A static method wraps the call: an `IOException` becomes an `UncheckedIOException`, unchecked exceptions pass through unchanged, and others are wrapped with their cause.
WHY: The cause must be kept, otherwise nobody knows later which file was missing. With an `InterruptedException`, the interrupt status would have to be set again too. If the caller is to react to each error, a loop with `try` is clearer than this detour.
EXAMPLE:
```java
@FunctionalInterface
interface ThrowingFunction<T, R> {
    R apply(T value) throws Exception;

    static <T, R> Function<T, R> unchecked(ThrowingFunction<? super T, ? extends R> function) {
        return value -> {
            try {
                return function.apply(value);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException("Failed for " + value, e);
            }
        };
    }
}

class Reader {
    static List<String> readAll(List<Path> files) {
        return files.stream()
                .map(ThrowingFunction.unchecked(Files::readString))
                .toList();
    }
}
```

## CODING HARD
Write a method `memoize` that takes a `Function<K, V>` and returns a function that calculates each result only once, even if several threads ask at the same time.
ANSWER: A `ConcurrentHashMap` keeps the results, and `computeIfAbsent` ensures that the calculation runs only once per key. The caller sees only a `Function` again, so nothing else has to be changed.
WHY: Three limits belong in the answer. The map grows without end, so for many keys a cache with a limit is needed. The calculation must not call the same memoized function again, since `computeIfAbsent` forbids changes to the map during the calculation; a recursive Fibonacci fails with it. And `null` as a result is not stored but calculated again each time.
EXAMPLE:
```java
class Functions {
    static <K, V> Function<K, V> memoize(Function<? super K, ? extends V> function) {
        Map<K, V> known = new ConcurrentHashMap<>();
        return key -> known.computeIfAbsent(key, function);
    }
}
```

## SCENARIO HARD
Your library publishes the interface `ParcelListener` with one method `delivered(Parcel)`. Hundreds of callers pass a lambda. Now a second event, `returned(Parcel)`, is needed. A colleague adds a second abstract method. What happens, and what do you suggest?
ANSWER: As soon as callers compile against the new version, all lambdas break, because the interface is no longer functional. Callers that are already compiled still start but fail with an `AbstractMethodError` as soon as `returned` is called.
- Add `returned` as a default method that does nothing. Then lambdas remain valid, and whoever wants the event implements both methods in a class.
- Alternatively, a second interface `ReturnListener` with its own registration. This is better if both events are independent, as both can then be lambdas.
- With several more events to come: one event type, sealed with a record per event, and a single `Consumer`. Callers decide with a `switch`.
- Set `@FunctionalInterface`, so that the mistake is noticed in your own build next time.
- Document that the default does nothing, otherwise somebody waits for an event in vain.
WHY: The number of abstract methods is part of the public promise of an interface. A default method saves compatibility but not attention: nobody learns of the new event automatically.
