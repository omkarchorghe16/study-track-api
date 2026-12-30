# Topic: Modern Java (8 to 21)

# Subtopic: Sealed classes

# Lesson

## TEXT Big picture
A payment is successful, refused or still open. There is nothing else. Until Java 17, this could not be said: either a type was final, or everybody in the world could extend it. So each evaluation needed a branch for the impossible, and when a fourth case was added, nobody knew all the places that had to be adapted. A sealed type names its variants. This gives the compiler the knowledge to check completeness. Together with records and switch, this results in a way of modelling that many know from Kotlin or TypeScript.

## TEXT Level 1: Basics
Think of a club with a list of guests. A normal interface is an open party: whoever wants to comes in. A final class lets nobody in. A sealed interface has a list at the door: these three and nobody else.

Because the list is known, the host can prepare a place for each guest. And if a fourth is added to the list, it is noticed at once that a place is missing.

## TABLE Key terms
| Term | Meaning | Example |
| sealed | Only named subtypes | sealed interface Payment |
| permits | The list | permits Paid, Refused |
| final | No further subtypes | Each record |
| non-sealed | Open again from here | non-sealed class Other |
| Exhaustive | All cases covered | switch without default |
| Sum type | Either this or that | Result of a call |

## CODE First example
Three outcomes, each with its own data. The switch needs no default.
```java
public class Main {
    sealed interface Payment permits Paid, Refused, Open {}
    record Paid(String receipt) implements Payment {}
    record Refused(String reason) implements Payment {}
    record Open() implements Payment {}

    static String text(Payment payment) {
        return switch (payment) {
            case Paid paid -> "receipt " + paid.receipt();
            case Refused refused -> "refused: " + refused.reason();
            case Open open -> "please wait";
        };
    }

    public static void main(String[] args) {
        System.out.println(text(new Paid("R-5")));            // receipt R-5
        System.out.println(text(new Refused("limit")));       // refused: limit
    }
}
```

## STEPS Level 2: Working knowledge
The rules:
1. Each permitted subtype must be final, sealed or non-sealed. Records and enums are final anyway.
2. The subtypes must extend the type directly.
3. They must be in the same module, or without modules in the same package.
4. If all are in the same file, permits may be left out.

How to model with it:
5. Sealed interface for the "either or", record for the data of each case.
6. Each case has only the fields that make sense for it. No reason for a successful payment.
7. Evaluate with switch and without a default.
8. Common abilities as methods of the interface.
9. Case without data: an empty record or an enum that implements the interface.

## DIAGRAM Closed set of variants
Payment -> Paid : permits
Payment -> Refused : permits
Payment -> Open : permits
Paid -> switch : case 1
Refused -> switch : case 2
Open -> switch : case 3
switch -> Compiler : checks completeness

## TEXT Level 3: Advanced
The check happens when compiling. If the interface comes from a library, a new variant is added there and your code is not compiled again, the switch finds no matching case at runtime and throws a MatchException. So a new variant in a published sealed type is a breaking change.

A default removes the protection. With it, the code compiles after an extension, and the new case silently gets the old behaviour. The same applies to a last case with the interface itself.

Sealed types and the visitor pattern solve the same task. New operations are easy to add in both, new variants force all operations to be adapted. With normal polymorphism it is the reverse: a new class brings its behaviour, but a new method affects all classes. Choose by what changes more often.

non-sealed is the deliberate exit: a library offers three fixed variants and one that others may extend. Completeness is preserved, because everything foreign falls under this one.

With JSON, the library must know which variant it is. Jackson needs a field such as "type" and a mapping. For sealed types, Jackson 3 finds the subtypes itself, but names still have to be determined.

JPA providers create subclasses as proxies. Sealed entities are therefore difficult; use the types above the storage layer.

## CODE Production example
The result of a call to a partner. Each outcome has its data, and the decision what happens next stands in one place, without exceptions for expected cases.
```java
sealed interface Booking {
    record Confirmed(String number, Instant pickup) implements Booking {}
    record Full(Duration tryAgainAfter) implements Booking {}
    record Invalid(List<String> errors) implements Booking {
        public Invalid { errors = List.copyOf(errors); }
    }
    record Unreachable(String partner, Throwable cause) implements Booking {}
}

sealed interface Next {
    record Done(String message) implements Next {}
    record Retry(Duration after) implements Next {}
    record Manual(String task) implements Next {}
}

class BookingFlow {
    private static final int MAX_ATTEMPTS = 3;

    static Next decide(Booking booking, int attempt) {
        return switch (booking) {
            case Booking.Confirmed(var number, var pickup) ->
                    new Next.Done("booked " + number + " for " + pickup);
            case Booking.Full(var after) when attempt < MAX_ATTEMPTS -> new Next.Retry(after);
            case Booking.Full full -> new Next.Manual("find another partner");
            case Booking.Invalid(var errors) ->
                    new Next.Manual("correct: " + String.join(", ", errors));
            case Booking.Unreachable u when attempt < MAX_ATTEMPTS ->
                    new Next.Retry(Duration.ofSeconds(1L << attempt));
            case Booking.Unreachable(var partner, var cause) ->
                    new Next.Manual(partner + " is not reachable");
        };
    }
}
```

## TABLE This or that
| Model | Strength | Choose when |
| Enum | Simple, fixed values | All cases without own data |
| Sealed with records | Own data per case | Results, events, commands |
| Open interface | Others can add | Plug-ins, strategies |
| Status and nullable fields | None | Only in the database |

## TEXT Level 4: Architect
The greatest gain is that impossible states can no longer be expressed. A class with status, receipt, reason and three fields that may be null allows dozens of combinations, of which three make sense. Every reader has to know which ones. The sealed type has exactly these three.

In the core of the business, use it for results, events and states. At the edges, translate: in the database a column for the kind and nullable fields, in JSON a field "type".

For a public API of a library, think carefully. You may not add a variant without a new major version. If the set will grow, an open interface or a non-sealed variant is more honest.

## TEXT A design decision
The state of a delivery is held in a class with 14 fields, of which nine may be null. Option one: leave it and document it. Option two: an enum for the status and checks in the setters. Option three: a sealed interface with a record per state.

The team chooses option three for the logic and leaves the table as it is, with a mapping in between. Changing the state then is a method per state, and "delivered without a time" can no longer be created.

## LIST Common mistakes
- default in the switch. New variants go unnoticed. List all.
- Sealed for something that others should extend. Impossible for them. Open interface.
- One record with nullable fields instead of variants. Impossible states. One type per case.
- New variant in a library without notice. MatchException. Major version.
- Sealed entities. Problems with proxies. Above the storage layer.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does sealed mean? | Fixed list of subtypes |
| Working | What must subtypes be? | final, sealed, non-sealed |
| Advanced | Sealed or polymorphism? | New operations or new variants |
| Architect | What does it prevent? | Impossible states, forgotten cases |

## LIST Remember
- A closed set of variants.
- Each case with its own data.
- switch without default.
- A new variant is a breaking change.
- Translate at the edges.

# Questions

## THEORY EASY
What do `final`, `sealed` and `non-sealed` mean for a permitted subclass of a sealed class? Why must one of them be there?
ANSWER: `final` ends the hierarchy: no further subclasses. `sealed` continues it with a list of its own. `non-sealed` opens it again, so that everybody may extend this subclass. One of them is mandatory, so that it is visible for each branch whether the set is closed. Records, enums without bodies and the like are implicitly final and need no word.
WHY: Without this obligation, a normal subclass would secretly be open, and nobody would notice that the seal has a hole. Even with `non-sealed`, a `switch` remains complete, as all foreign classes fall under this one case.

## THEORY HARD
When is a sealed type with `switch` better, and when is an abstract method that each class implements?
ANSWER: It depends on what is added more often. With the abstract method, a new variant is simple: one new class with all methods. A new operation, however, changes all classes. With sealed and `switch`, a new operation is one new method in one place, but a new variant changes each `switch`, and the compiler shows where. If the set of variants is stable and there are many evaluations, sealed fits. If variants come from outside, polymorphism fits.
WHY: This is known as the expression problem. Another reason counts too: if the operation does not belong to the data, for example the presentation as HTML, an abstract method would pull foreign knowledge into the business classes.

## MULTIPLE_CHOICE MEDIUM
Which declaration does not compile if everything is in the same file?
OPTIONS:
( ) `sealed interface A {} record B() implements A {}`
( ) `sealed interface A {} enum B implements A { X, Y }`
( ) `sealed interface A {} non-sealed class B implements A {}`
(*) `sealed interface A {} class B implements A {}`
ANSWER: A normal class as a subtype must be marked as `final`, `sealed` or `non-sealed`. Without one of these words, the compiler reports an error.
WHY: The missing `permits` is not a mistake: if all subtypes are in the same file, the compiler works out the list. Records and enums are final anyway or closed in themselves.

## CODE_OUTPUT HARD
What does this program print?
```java
public class Main {
    sealed interface Shape permits Circle, Box {}
    record Circle(int r) implements Shape {}
    static non-sealed class Box implements Shape { int side = 2; }
    static class BigBox extends Box { BigBox() { side = 10; } }

    static String name(Shape shape) {
        return switch (shape) {
            case Circle c when c.r() > 5 -> "big circle";
            case Circle c -> "circle";
            case BigBox b -> "big box " + b.side;
            case Box b -> "box " + b.side;
        };
    }

    public static void main(String[] args) {
        System.out.println(name(new Circle(5)));
        System.out.println(name(new BigBox()));
        System.out.println(name(new Box() {}));
    }
}
```
ANSWER: `circle`, `big box 10`, `box 2`. With 5, the condition `> 5` is not fulfilled. `BigBox` stands before `Box` and is therefore checked first. The anonymous class is a subclass of `Box`, which is allowed since `Box` is `non-sealed`.
WHY: The `switch` is complete without `default`, although anybody may extend `Box`: everything unknown is a `Box`. If `case Box b` stood before `case BigBox b`, the code would not compile, as the second case could never be reached.

## CODING MEDIUM
Model the result of a login: successful with a user name, wrong password with the number of remaining attempts, locked until a certain time. Write a method that forms an HTTP status from it.
ANSWER: A sealed interface with three records. Each has only the data that fits it. The `switch` has no `default`, so that a new result has to be considered.
WHY: As a class with nullable fields, one could create "successful with two remaining attempts". In practice, take care that the answer to the outside does not reveal whether the user name exists.
EXAMPLE:
```java
sealed interface Login {
    record Success(String user) implements Login {}
    record WrongPassword(int attemptsLeft) implements Login {}
    record Locked(Instant until) implements Login {}
}

class LoginStatus {
    static int of(Login login) {
        return switch (login) {
            case Login.Success success -> 200;
            case Login.WrongPassword wrong -> 401;
            case Login.Locked locked -> 423;
        };
    }
}
```

## SCENARIO MEDIUM
The class `Shipment` has the fields `status`, `deliveredAt`, `signature`, `returnReason` and `damageReport`, and most of them may be `null`. In the last three months there were four errors in which a delivered shipment had no time or a returned one had a signature. How do you improve this without changing everything at once?
ANSWER: The cause is that the class permits combinations that make no sense. Move step by step:
- Write down which states exist and which data belongs to each. The department usually knows this.
- Create a sealed interface `ShipmentState` with a record per state, for example `Delivered(Instant at, String signature)`.
- Add a method to `Shipment` that builds the matching state from the fields and reports contradictions. Use it for finding existing wrong rows too.
- Convert evaluations one by one to a `switch` over it.
- Then let the changes go only through methods such as `deliver(at, signature)`, and remove the setters.
- The table can remain. A check constraint in the database protects against new wrong rows.
WHY: Additional checks in each place would treat the symptoms. If a wrong combination cannot be created at all, nobody has to look for it. The small steps are important, as the class is used everywhere.

# Subtopic: Pattern matching and switch expressions

# Lesson

## TEXT Big picture
"If it is a box, then turn it into a box, take the weight out and compare it" were three lines in Java with a cast that repeats what the check already said. Pattern matching connects checking and taking apart: if the form fits, the parts are available as variables. The old switch, with its forgotten break, became an expression that delivers a value and checks for completeness. Together, they make code that follows the form of the data readable. This lesson also covers the subtle points: the order of the cases, null and conditions that do not count as complete.

## TEXT Level 1: Basics
Think of a letter sorter with templates. They hold a template against the letter: "Has a window and is A5". If it fits, they immediately read the address through the window. They do not need to check first and then open the envelope again.

A pattern is such a template: it checks the form and gives names to the parts at once.

## TABLE Key terms
| Term | Meaning | Example |
| Type pattern | Fits a type, gives a name | case Box box |
| Record pattern | Takes a record apart | case Box(var city, var grams) |
| Guard | Additional condition | when grams > 1000 |
| Switch expression | Delivers a value | int x = switch ... |
| Arrow form | No fall-through | case A -> 1 |
| yield | Value from a block | yield result |
| Dominance | An earlier case covers a later one | Compiler error |

## CODE First example
instanceof with a pattern, and a switch over several forms. The value goes directly into the return.
```java
public class Main {
    record Box(String city, int grams) {}

    static String describe(Object thing) {
        return switch (thing) {
            case null -> "nothing";
            case Box(var city, var grams) when grams > 1_000 -> "heavy box to " + city;
            case Box box -> "box to " + box.city();
            case String text -> "text with " + text.length();
            default -> "unknown";
        };
    }

    public static void main(String[] args) {
        Object thing = new Box("Bonn", 500);
        if (thing instanceof Box box && box.grams() < 1_000) {
            System.out.println("light, " + box.city());                   // light, Bonn
        }
        System.out.println(describe(new Box("Ulm", 2_000)));              // heavy box to Ulm
        System.out.println(describe(null) + ", " + describe("abc"));      // nothing, text with 3
    }
}
```

## STEPS Level 2: Working knowledge
Rules for switch:
1. Prefer the arrow form. There is no fall-through and no break.
2. As an expression, it must cover every case. For enums and sealed types, without default.
3. Several constants in one case: case SATURDAY, SUNDAY -> ...
4. Several lines: a block in braces with yield for the value.
5. The special case comes before the general one. With a guard before without.
6. null leads to a NullPointerException, unless there is a case null.

Rules for patterns:
7. The variable only exists where the pattern certainly fits. After && yes, after || no.
8. A reversed check is useful at the start of a method: if (!(o instanceof Box box)) return; afterwards box is known.
9. Record patterns can be nested: case Order(Customer(var name), var items).

## DIAGRAM How a switch looks for the case
Value -> case null : is it null
case null -> Box with condition : no
Box with condition -> Heavy : fits and over 1000
Box with condition -> Box : condition false
Box -> Light : fits
Box -> default : other type

## TEXT Level 3: Advanced
Guards do not count for completeness. A switch with "case Box b when b.grams() > 5" and "case Box b when b.grams() <= 5" does not compile without a further case, as the compiler does not calculate.

Dominance: if "case CharSequence" stands before "case String", the second is unreachable and does not compile. With constants and guards the order also matters, but the compiler does not detect every contradiction. The first case that fits wins.

A record pattern calls the accessors. If such a method throws an exception, a MatchException appears with the cause. This is another reason for keeping accessors free of logic.

null within a record: case Box(var city, var grams) also fits if city is null. A nested record pattern, however, does not fit null: case Order(Customer(var name)) is skipped if the customer is null. The switch over a sealed type then finds no case and throws a MatchException.

An old switch over an enum without default as a statement is not checked for completeness. As an expression, it is. So if in doubt, return a value.

Unnamed variables with an underscore, for parts that are not needed, exist in final form since Java 22. In 21 they are a preview.

A switch over text or enum is translated into a jump table and is fast. With type patterns, the cases are checked in sequence with a cache. With five cases, this does not matter.

## CODE Production example
A calculation tree for tariffs, taken apart recursively. New operations such as show do not change the data types.
```java
sealed interface Rule {
    record Fixed(int cents) implements Rule {}
    record PerKilo(int cents) implements Rule {}
    record Sum(Rule left, Rule right) implements Rule {}
    record Limit(Rule rule, int max) implements Rule {}
}

class Rules {
    static int cents(Rule rule, int grams) {
        return switch (rule) {
            case Rule.Fixed(var cents) -> cents;
            case Rule.PerKilo(var cents) -> Math.ceilDiv(grams, 1_000) * cents;
            case Rule.Sum(var left, var right) -> cents(left, grams) + cents(right, grams);
            case Rule.Limit(var inner, var max) -> Math.min(max, cents(inner, grams));
        };
    }

    static Rule simplify(Rule rule) {
        return switch (rule) {
            case Rule.Sum(Rule.Fixed(var a), Rule.Fixed(var b)) -> new Rule.Fixed(a + b);
            case Rule.Sum(var left, var right) ->
                    new Rule.Sum(simplify(left), simplify(right));
            case Rule.Limit(Rule.Fixed(var cents), var max) ->
                    new Rule.Fixed(Math.min(cents, max));
            case Rule.Limit(var inner, var max) -> new Rule.Limit(simplify(inner), max);
            case Rule.Fixed fixed -> fixed;
            case Rule.PerKilo perKilo -> perKilo;
        };
    }
}
```

## TABLE This or that
| Tool | Strength | Choose when |
| Switch expression | Complete, delivers a value | Enum, sealed type |
| instanceof with a pattern | Short | One case |
| if and else | Any conditions | Ranges, combined checks |
| Map from key to function | Can be extended while running | Many simple cases |
| Overridden method | Behaviour with the type | Variants from outside |

## TEXT Level 4: Architect
Pattern matching invites you to separate data and behaviour: records describe, functions evaluate. This suits data that comes from outside and is evaluated in many ways: messages, commands, answers. It suits objects that protect their own rules less well.

If the same switch appears in five classes, there are two ways. Either the behaviour belongs into the type as a method, or the five evaluations really are different, and then the compiler ensures that none is forgotten.

A switch over Object with ten unrelated types is a warning sign. It is usually missing a common sealed type.

## TEXT A design decision
A service receives eight kinds of events and reacts differently to each. Option one: a class per kind in a Map. Option two: a switch over a sealed type. Option three: an if chain with a text for the kind.

The team chooses option two. All reactions are in one place, each calls a method of its own, and a ninth kind cannot be forgotten. With eighty kinds from different teams, option one would be better.

## LIST Common mistakes
- default for sealed types and enums. New cases go unnoticed. Leave it out.
- General case first. Does not compile or is wrong. Special one first.
- Forgetting null. NullPointerException. case null or check before.
- Logic of twenty lines in a case. Unreadable. Call a method.
- Old form with colon and break. Fall-through. Arrow form.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does the arrow form change? | No fall-through, no break |
| Working | When do you need yield? | Value from a block |
| Advanced | Do guards count for completeness? | No, a case without one is needed |
| Architect | switch or method in the type? | Who adds what |

## LIST Remember
- Check and take apart in one step.
- As an expression it is complete.
- Special before general.
- Guards do not count.
- null needs its own case.

# Questions

## THEORY MEDIUM
How does a `switch` expression with arrows differ from the classic `switch` statement? When do you need `yield`?
ANSWER: The expression delivers a value and must therefore cover all cases, for enums and sealed types even without `default`. With arrows, only the right side of the matching case runs, so there is no fall-through and no `break`. If a case needs several statements, they stand in a block, and `yield` returns the value from it.
WHY: `return` within such a block is not allowed, as only the `switch` is to be ended and not the method. The check for completeness is the greatest advantage: a new enum value leads to a compiler error instead of an unnoticed default.

## THEORY HARD
Why does this method not compile, although logically every number is covered? What are two solutions?
```java
static String size(Integer grams) {
    return switch (grams) {
        case Integer g when g < 1000 -> "light";
        case Integer g when g >= 1000 -> "heavy";
    };
}
```
ANSWER: The compiler does not evaluate conditions after `when`. For it, both cases may fail, so the `switch` is not complete. Solution one: leave out the second condition, `case Integer g -> "heavy"`. Solution two: add a `default` that throws an exception, which is worse, since it hides that the case is impossible.
WHY: The first solution is also clearer: the last case stands for "everything else". For two ranges, a simple `grams < 1000 ? "light" : "heavy"` would be the shortest form anyway. In all variants, `null` still causes a `NullPointerException`.

## CODE_OUTPUT HARD
What is printed?
```java
public class Main {
    record Address(String city) {}
    record Parcel(Address address, Integer grams) {}

    static String check(Object o) {
        return switch (o) {
            case Parcel(Address(var city), var grams) when grams != null -> city + " " + grams;
            case Parcel(var address, var grams) when address == null -> "no address";
            case Parcel p -> "no weight";
            default -> "no parcel";
        };
    }

    public static void main(String[] args) {
        System.out.println(check(new Parcel(new Address(null), 5)));
        System.out.println(check(new Parcel(null, 5)));
        System.out.println(check(new Parcel(new Address("Bonn"), null)));
    }
}
```
ANSWER: `null 5`, `no address`, `no weight`. In the first call, the address exists, and `var city` also accepts `null`. In the second, the nested pattern `Address(...)` does not fit `null`, so the next case is checked. In the third, the first condition fails, and the address is not `null`, so the third case remains.
WHY: `var` fits every value including `null`, a nested record pattern only a real object. Whoever does not know this relies on a check that does not take place.

## CODING MEDIUM
Write a method that returns the number of days of a month with a `switch` expression over `java.time.Month`. It gets the year as well. For February, use a block with `yield`.
ANSWER: The months are grouped in three cases. As `Month` is an enum and all values are covered, no `default` is needed.
WHY: The task shows the form; in real code `YearMonth.of(year, month).lengthOfMonth()` is right. The rule for leap years with 100 and 400 is a frequent source of errors, so `Year.isLeap` is used here.
EXAMPLE:
```java
class Months {
    static int days(Month month, int year) {
        return switch (month) {
            case APRIL, JUNE, SEPTEMBER, NOVEMBER -> 30;
            case FEBRUARY -> {
                boolean leap = Year.isLeap(year);
                yield leap ? 29 : 28;
            }
            case JANUARY, MARCH, MAY, JULY, AUGUST, OCTOBER, DECEMBER -> 31;
        };
    }
}
```

## SCENARIO HARD
After adding the enum value `RETURNED` to `ParcelStatus`, customers receive the message "Your parcel is on its way" for returned parcels. There are 23 places with a `switch` over the status, many with `default`. How do you find the wrong ones, and how do you prevent it next time?
ANSWER: The `default` branches have swallowed the new value.
- Immediately: correct the message, and check whether other customers were informed wrongly.
- Go through all 23 places. For each one, decide with the department what applies to `RETURNED`, not just guess.
- Convert them into `switch` expressions without `default`. Then the compiler reports every missing value in the future.
- For statements without a value: the compiler does not check these for the old form. Turn them into an expression, or activate the check of the compiler or a tool such as Error Prone.
- If several places ask the same question, for example "is it finished?", put this into the enum as a method.
- A test that goes through all values with `ParcelStatus.values()` protects texts and translations.
- Data from outside: an unknown value from another service must be handled at the edge, not by `default` everywhere.
WHY: A `default` is a decision about cases that do not exist yet. For closed sets, this is nearly always wrong, since nobody can know the right behaviour in advance.

# Subtopic: Text blocks

# Lesson

## TEXT Big picture
SQL, JSON and HTML in Java code were a trial: quotation marks with backslashes, plus signs at the end of each line, and a missing space that made "from parcelwhere". Text blocks, final since Java 15, allow text over several lines as it is. You can copy it into the database tool and back. They are nothing but a different spelling for a String. Yet there are a few rules about indentation, line ends and spaces that one should know, and an old danger that they do not remove: values do not belong in the text of an SQL statement.

## TEXT Level 1: Basics
Think of a poster that you stick on the wall as it is, instead of dictating each line over the telephone: "new line, quotation mark, ...".

A text block begins with three quotation marks and a line break. It ends with three quotation marks. The indentation that all the lines have in common is removed, because it only belongs to the code.

## TABLE Key terms
| Term | Meaning | Effect |
| Opening | Three quotation marks and a new line | No text on this line |
| Common indentation | Smallest distance from the left | Is removed |
| Closing | Three quotation marks | Counts for the indentation |
| Backslash at the end | No line break here | One long line |
| \s | A space that remains | Protects the end of the line |
| formatted | Fills in values | %s, %d |

## CODE First example
Quotation marks need no backslash. The position of the closing marks decides about the indentation and the last line break.
```java
public class Main {
    public static void main(String[] args) {
        String json = """
                {
                  "city": "Bonn",
                  "grams": 900
                }""";
        System.out.println(json);
        System.out.println(json.lines().count());                 // 4

        String line = """
                one line \
                in the end""";
        System.out.println(line);                                 // one line in the end
    }
}
```

## STEPS Level 2: Working knowledge
The rules in the order in which the compiler applies them:
1. Line ends become \n, on Windows too.
2. The common indentation is removed. All lines that are not empty count, and the line with the closing marks.
3. Spaces at the end of each line are removed.
4. Only then are escapes such as \n, \t and \s converted.

Practical use:
5. Closing marks directly after the text: no line break at the end. On a line of their own: with a line break.
6. Values: formatted, or parameters in the database.
7. For SQL always parameters, never formatted with values from outside.
8. For JSON in tests, a text block is ideal. In production, let Jackson create it.
9. Long texts belong in a file under resources.

## DIAGRAM From the source to the text
Source text -> Line ends : become \n
Line ends -> Indentation : common part away
Indentation -> End of lines : spaces away
End of lines -> Escapes : are converted
Escapes -> String constant : in the class file

## TEXT Level 3: Advanced
A text block is a constant like any other. It is stored in the pool, may be used in annotations such as @Query and can be compared with switch. At runtime nobody sees the difference.

If tabs and spaces are mixed, each counts as one character. The indentation may then come out differently from what the editor shows. An option of the compiler, -Xlint:text-blocks, warns about this.

If a text in a test must match exactly and comes from a file, the line ends can differ: the text block has \n, a file on Windows \r\n. Compare the lines or normalise.

If three quotation marks occur in the text itself, one needs a backslash.

formatted replaces %. If the text contains a percent sign, as in LIKE 'B%', it must be doubled. And formatted uses the default language for numbers: 1.5 can become 1,5, which breaks JSON. With String.format(Locale.ROOT, ...) this does not happen.

Inserting text into JSON or HTML without escaping is a gap: a quotation mark in a name breaks the JSON, a script tag in HTML runs in the browser. Libraries escape, formatted does not.

String templates were a preview in Java 21 and 22 and were removed in 23. Articles that recommend STR."..." are outdated.

## CODE Production example
A query with optional parts. The text remains readable, all values are parameters, and the sort column comes from a fixed list and never directly from the request.
```java
record Query(String sql, List<Object> parameters) {}

enum ParcelSort {
    NEWEST("created_at desc, id desc"),
    HEAVIEST("grams desc, id desc");

    final String sql;

    ParcelSort(String sql) { this.sql = sql; }
}

class ParcelQuery {
    static Query find(String city, Integer minGrams, ParcelSort sort, int limit) {
        var parameters = new ArrayList<Object>();
        var conditions = new StringJoiner("\n  and ");
        conditions.add("deleted = false");
        if (city != null) {
            conditions.add("city = ?");
            parameters.add(city);
        }
        if (minGrams != null) {
            conditions.add("grams >= ?");
            parameters.add(minGrams);
        }
        parameters.add(Math.clamp(limit, 1, 100));

        String sql = """
                select id, city, grams
                from parcel
                where %s
                order by %s
                limit ?
                """.formatted(conditions, sort.sql);       // only our own text, no input
        return new Query(sql, List.copyOf(parameters));
    }
}
```

## TABLE This or that
| Text | Place | Reason |
| SQL of ten lines | Text block at the query | Read together |
| JSON in a test | Text block | Can be compared directly |
| JSON as an answer | Jackson | Escapes correctly |
| Mail, HTML page | Template file | Others maintain it too |
| Texts for users | Message files | Translation |

## TEXT Level 4: Architect
Text blocks lower the threshold for putting foreign languages into Java code. That is good for SQL, because the query stands where it is used, and tools such as IntelliJ check it with a language hint. It is bad if whole pages or scripts migrate into classes.

A simple limit: up to about 25 lines in the code, beyond that a file. And everything that somebody other than a developer changes belongs in a file.

Combining text with formatted for SQL is a point that every review should look at. Permit it only for fixed parts from your own code and never for values. Static analysis can check this.

## TEXT A design decision
Templates for 12 mails with texts by the marketing department. Option one: text blocks with formatted. Option two: template files with an engine such as Thymeleaf. Option three: texts in the database with a page for editing.

The team chooses option two. The engine escapes the names of customers, and changes go through the normal review. Option three only pays off if texts change every week.

## LIST Common mistakes
- Values in SQL with formatted. SQL injection. Parameters.
- Unexpected line break at the end. Comparison fails. Closing marks after the text.
- LIKE 'B%' with formatted. Exception or wrong. Double the percent sign.
- JSON put together by hand. Broken with quotation marks. Jackson.
- STR templates from old articles. Were removed. formatted.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a text block? | String over several lines, a constant |
| Working | How is the indentation determined? | Smallest one, closing marks count |
| Advanced | What does \s do? | Space at the end of the line remains |
| Architect | SQL in the code or in files? | Length, who changes it |

## LIST Remember
- Only another spelling for a String.
- The common indentation disappears.
- The closing marks decide about the end.
- Values never into the text of SQL.
- Let libraries escape.

# Questions

## THEORY MEDIUM
How does the compiler determine how much indentation of a text block is removed? What role do the closing quotation marks play?
ANSWER: It looks for the smallest indentation of all lines that are not empty and removes this from each line. If the closing marks stand on a line of their own, this line counts too. If they are moved to the left, the rest of the indentation remains. If they stand directly after the last text, there is also no line break at the end.
WHY: In this way, code can be indented without affecting the text. A frequent surprise is that moving the closing marks to the left suddenly gives every line additional spaces.

## MULTIPLE_CHOICE HARD
What is the value of `text.length()`?
```java
String text = """
        ab \
        cd  
        e\s
        """;
```
OPTIONS:
( ) 8
( ) 10
(*) 9
( ) 11
ANSWER: The text is `ab cd`, line break, `e` with a space, line break: 5 + 1 + 2 + 1 = 9 characters.
WHY: The backslash at the end of the line suppresses the line break, and the space before it remains, as it is not at the end of the line. The two spaces after `cd` are removed. `\s` is only converted after the spaces have been removed, so this one stays.

## CODE_OUTPUT MEDIUM
What does the program print? Pay attention to spaces and empty lines.
```java
public class Main {
    public static void main(String[] args) {
        String a = """
            one
              two
            """;
        String b = """
            one
              two
          """;
        System.out.print(a);
        System.out.print(b);
        System.out.println(a.equals("one\n  two\n"));
    }
}
```
ANSWER: First `one` and `  two` (with two spaces), then `  one` and `    two` (two and four spaces), then `true`. For `b`, the closing marks stand two characters further to the left and thereby determine the common indentation, so each line keeps two more spaces.
WHY: Both end with a line break, since the closing marks stand on a line of their own. Therefore `print` is enough, and the output continues on a new line.

## CODING MEDIUM
Write a method that returns a small JSON text for a parcel for use in a test: number (text), weight in kilos with one decimal place, and the city. It must also work on a computer with German settings. What would you use in production?
ANSWER: A text block with `String.format(Locale.ROOT, ...)`. With `formatted`, the default language would be used, and in Germany 1.5 would become `1,5`, which is not valid JSON. In production, a record and Jackson would be right.
WHY: The method does not escape: a city with a quotation mark would break the JSON. For test data that you choose yourself, this is acceptable, for input from outside it is a gap.
EXAMPLE:
```java
class TestData {
    static String parcelJson(String id, double kilos, String city) {
        return String.format(Locale.ROOT, """
                {
                  "id": "%s",
                  "kilos": %.1f,
                  "city": "%s"
                }""", id, kilos, city);
    }
}
```

## CODING HARD
This query is unsafe: `"select * from parcel where city = '" + city + "' and note like '%" + text + "%'"`. Rewrite it with a text block and JDBC. A percent sign that the user enters should be searched for as a normal character.
ANSWER: The text block contains only fixed text with question marks. The percent signs belong to the value, not to the SQL. Characters with a special meaning in `like` are escaped, and `escape '!'` names the character for this.
WHY: The parameter prevents SQL injection but not the special meaning of `%` and `_` in `like`. Without escaping, a search for `%` returns all rows. The escape character itself must be replaced first.
EXAMPLE:
```java
class ParcelSearch {
    private static final String SQL = """
            select id
            from parcel
            where city = ?
              and note like ? escape '!'
            order by id
            limit 100
            """;

    static List<Long> find(java.sql.Connection db, String city, String text)
            throws java.sql.SQLException {
        try (var statement = db.prepareStatement(SQL)) {
            statement.setString(1, city);
            statement.setString(2, "%" + escape(text) + "%");
            var ids = new ArrayList<Long>();
            try (var rows = statement.executeQuery()) {
                while (rows.next()) ids.add(rows.getLong("id"));
            }
            return ids;
        }
    }

    static String escape(String text) {
        return text.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
```

## SCENARIO MEDIUM
A test compares the generated text of a label with a text block. On the developers' Macs it is green, on a colleague's Windows computer and after checking out it fails, although both texts look the same. How do you find the cause, and what do you change?
ANSWER: Most probably these are characters that cannot be seen: line ends or spaces at the end of a line.
- Make them visible: compare the lengths, or print the text with `text.replace("\r", "\\r").replace("\n", "\\n\n")`.
- A text block always contains `\n`. If the generator uses `System.lineSeparator()` or `%n`, or reads a template that Git has converted to `\r\n`, the texts differ.
- Decide what is right: if a printer or a protocol demands certain line ends, the generator must produce them explicitly, and the test checks exactly this.
- If line ends do not matter, compare the lines, for example with `text.lines().toList()`.
- For template files: a `.gitattributes` with `eol=lf`.
- If spaces at the end of a line belong to the text, write `\s` in the text block, as they are otherwise removed.
WHY: Simply ignoring all white space in the comparison would make the test green but would also hide real mistakes on a label with fixed columns.

# Subtopic: Modules (JPMS)

# Lesson

## TEXT Big picture
In a JAR, every public class is visible to everybody. "Internal, please do not use" stood in comments, and everybody used it all the same, including internal classes of the JDK. Since Java 9, a module states what it offers and what it needs. Everything else is closed, even for reflection. The JDK itself has been divided into about 70 modules, so that a small runtime can be built. In applications, modules are rarely used, but everyone meets their effects: with an upgrade, with InaccessibleObjectException and with the option add-opens. This lesson concentrates on that.

## TEXT Level 1: Basics
Think of a shop. Customers may enter the sales room, but not the store room. A normal JAR is a shop without doors: customers walk through the store and take goods from the shelves. If you rearrange the shelves, they complain.

A module has doors. exports is the sales room. opens is a pass for the inspector, who may look into the cupboards with reflection. requires says from which shops you yourself buy.

## TABLE Key terms
| Term | Meaning | Example |
| module-info.java | Description of the module | At the root of the source |
| requires | Needs another module | requires java.sql |
| exports | Package visible to others | exports com.parcel.api |
| opens | Reflection allowed at runtime | opens com.parcel.dto |
| uses and provides | Service and its supplier | ServiceLoader |
| Class path | Everything in one unnamed module | As before Java 9 |
| Module path | JARs as modules | --module-path |

## CODE First example
A module that offers one package, needs the database API and opens its data classes for a library.
```java
module com.parcel.tracking {
    requires java.sql;                          // needs it itself
    requires transitive com.parcel.model;       // its types appear in our API

    exports com.parcel.tracking.api;            // visible for all
    exports com.parcel.tracking.admin to com.parcel.backoffice;   // only for one

    opens com.parcel.tracking.dto;              // reflection, for example for JSON

    uses com.parcel.tracking.api.CarrierPlugin; // looks for suppliers
}
```

## STEPS Level 2: Working knowledge
What you need in daily work, even without your own modules:
1. "module java.base does not opens java.lang to unnamed module": a library looks into the JDK by reflection. First look for a newer version of the library.
2. If there is none: --add-opens java.base/java.lang=ALL-UNNAMED at the start. A stopgap that should be written down.
3. jdeps --jdk-internals app.jar shows which internal classes your code uses.
4. jdeps --print-module-deps app.jar names the modules of the JDK that are needed.
5. jlink builds a runtime with only these modules.

If you write modules yourself:
6. Export as little as possible. Keep the implementation in packages that are not exported.
7. No package may be in two modules.
8. Services with uses and provides instead of naming classes.

## DIAGRAM Who may see what
Back office -> Package api : exported
Back office -> Package internal : closed
JSON library -> Package dto : opened
Tracking module -> Package api : contains
Tracking module -> Package internal : contains
Tracking module -> Package dto : contains
Tracking module -> java.sql : requires

## TEXT Level 3: Advanced
exports and opens are different things. exports allows compiling and calling public classes. opens allows deep reflection at runtime, including private fields, but no compiling against it. Frameworks usually need opens.

On the class path, everything ends up in the unnamed module. It reads all others and offers everything. That is why old applications run. A real module, however, cannot see the unnamed module.

A normal JAR on the module path becomes an automatic module. Its name comes from the manifest or from the file name. It exports everything. This helps with the transition, but a name from the file name may change, so do not publish a library that depends on it.

Two modules with the same package lead to an error at the start. Old libraries often have such split packages, which is the most frequent obstacle.

Cycles between modules are not permitted. The compiler therefore forces you to clear up the architecture.

Since Java 16 and 17, the internals of the JDK are closed by default, and the general option for bypassing this has been removed. This is why many upgrades from 11 to 17 failed at first because of old versions of Lombok, Mockito or cglib.

Spring Boot runs on the class path by default. Its executable JAR does not use the module path.

## CODE Production example
A plug-in without a dependency on its class: the application knows only the interface, ServiceLoader finds the suppliers. This works on the class path as well, with a file under META-INF/services.
```java
interface CarrierPlugin {
    String code();
    int priceInCents(int grams);
}

class Carriers {
    private final Map<String, CarrierPlugin> byCode;

    Carriers(Iterable<CarrierPlugin> plugins) {
        var found = new TreeMap<String, CarrierPlugin>();
        for (CarrierPlugin plugin : plugins) {
            CarrierPlugin before = found.putIfAbsent(plugin.code(), plugin);
            if (before != null) {
                throw new IllegalStateException("Two plug-ins for " + plugin.code() + ": "
                        + before.getClass().getName() + ", " + plugin.getClass().getName());
            }
        }
        this.byCode = Collections.unmodifiableMap(found);
    }

    static Carriers load() {
        return new Carriers(ServiceLoader.load(CarrierPlugin.class));
    }

    Optional<CarrierPlugin> cheapest(int grams) {
        return byCode.values().stream()
                .min(Comparator.comparingInt(plugin -> plugin.priceInCents(grams)));
    }
}
```

## TABLE This or that
| Means | Checks | Choose when |
| JPMS | Compiler and JVM | Library, own runtime |
| Modules of Maven or Gradle | Dependencies when building | Nearly every larger project |
| ArchUnit, Spring Modulith | Rules in a test | Structure within an application |
| Package-private classes | Compiler | Always, costs nothing |

## TEXT Level 4: Architect
For an application with Spring, JPMS brings little and costs much: each library must fit, and reflection needs an opens for many packages. The aim, clear borders, is reached more cheaply with Maven modules, package-private classes and a test of the architecture.

It is different for libraries and for programs that are delivered. A library with module-info shows clearly what is its promise. And jlink makes a runtime of about 50 MB possible instead of about 300 MB, which counts for desktop programs, small containers and devices.

If you publish a library without modules, at least set Automatic-Module-Name in the manifest. It costs one line and keeps the name stable.

## TEXT A design decision
A monolith with 900 classes should get clear borders. Option one: JPMS. Option two: Maven modules. Option three: packages by function, with Spring Modulith checking them in a test.

The team starts with option three, as it needs no restructuring of the build and shows violations at once. Parts that turn out to be stable become Maven modules later. JPMS is rejected, since six of the libraries used do not fit.

## LIST Common mistakes
- add-opens as a permanent solution. Breaks with the next version. Update the library.
- exports instead of opens for JSON and JPA. InaccessibleObjectException. opens.
- Exporting everything. The module has no use. Only the API.
- The same package in two modules. Error at the start. Rename it.
- Introducing JPMS in a Spring application without need. Much effort. Other means.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does a module describe? | Name, needs, offers |
| Working | exports or opens? | Compile and call, reflection |
| Advanced | What is an automatic module? | JAR on the module path, exports all |
| Architect | JPMS in a Spring application? | Costs, alternatives |

## LIST Remember
- public is no longer visible to all.
- exports for code, opens for reflection.
- add-opens is a stopgap.
- The class path still works.
- Clear borders are possible without JPMS too.

# Questions

## THEORY MEDIUM
What is the difference between `exports` and `opens` in `module-info.java`? What does a JSON library that sets private fields need?
ANSWER: `exports` makes the public types of a package visible to others, when compiling and at runtime. Private members remain closed, even for reflection. `opens` allows deep reflection at runtime, including private fields and constructors, but others cannot compile against the package. A library that sets private fields needs `opens`, best limited to its module: `opens com.shop.dto to com.fasterxml.jackson.databind;`. The name of the module depends on the version of the library.
WHY: A package may be both exported and opened. Whoever only exports gets an `InaccessibleObjectException` at runtime, often only with the first request, since the compiler cannot see reflection.

## THEORY HARD
What are the unnamed module and automatic modules, and why do they exist?
ANSWER: Everything on the class path belongs to the unnamed module. It can read all modules and is not checked, so old applications continue to run. A named module, however, cannot depend on it. A JAR without `module-info` on the module path becomes an automatic module: it gets a name, exports and opens everything and can also read the unnamed module. So it forms the bridge: your own module can depend on it, even if the library has not been converted yet.
WHY: The name of an automatic module comes from `Automatic-Module-Name` in the manifest, otherwise from the file name. If a library depends on a name from a file name and this changes later, all users break. So such libraries should not be published.

## MULTIPLE_CHOICE MEDIUM
After an upgrade from Java 11 to 21, an application fails with `InaccessibleObjectException: ... module java.base does not "opens java.lang" to unnamed module`. What is the best first step?
OPTIONS:
(*) Update the library named in the stack trace to a version that supports Java 21
( ) Set `--illegal-access=permit` when starting
( ) Write a `module-info.java` with `requires java.base` for the application
( ) Move the application from the class path to the module path
ANSWER: A library accesses internal parts of the JDK by reflection. Newer versions use official ways, so the update removes the cause.
WHY: `--illegal-access` has no effect since Java 17. `java.base` is always required, and a `module-info` of your own opens nothing in the JDK. The module path makes it stricter rather than looser. If there is no new version, `--add-opens java.base/java.lang=ALL-UNNAMED` helps for the time being.

## CODING MEDIUM
Write the `module-info.java` for a module `com.shop.payment`: it uses JDBC, offers the package `com.shop.payment.api`, whose methods return types from the module `com.shop.model`, and supplies an implementation `com.shop.payment.internal.CardProvider` for the interface `com.shop.payment.api.PaymentProvider`. The internal package must remain invisible.
ANSWER: `requires transitive` for the model, as its types appear in the API; so users do not have to require it themselves. `provides ... with` announces the implementation without exporting its package.
WHY: `ServiceLoader` may create the class although the package is not exported. It needs a public constructor without parameters or a public static method `provider()`. Users write `uses com.shop.payment.api.PaymentProvider;`.
EXAMPLE:
```java
module com.shop.payment {
    requires java.sql;
    requires transitive com.shop.model;

    exports com.shop.payment.api;

    provides com.shop.payment.api.PaymentProvider
            with com.shop.payment.internal.CardProvider;
}
```

## SCENARIO HARD
Your service image is 480 MB, and security reports many findings in parts of the image that the service does not use. Somebody suggests converting the application to modules in order to use `jlink`. What do you answer, and how do you proceed?
ANSWER: `jlink` does not require the application to be modular. It builds a runtime from modules of the JDK, and the application continues to run on the class path.
- Determine what is needed: `jdeps --print-module-deps --ignore-missing-deps -cp 'lib/*' app.jar`.
- Add what `jdeps` cannot see, because it is only used by reflection or as a service: often `jdk.crypto.ec` for older versions, `java.naming`, `jdk.unsupported`, `jdk.management.agent`.
- Build the runtime in a first stage with `jlink --add-modules ... --strip-debug --no-header-files --no-man-pages`, and copy it into a small base image in a second one.
- Test thoroughly: TLS connections, database, time zones, languages, monitoring. Missing modules only show at runtime.
- Look at the simpler step first: from a JDK image to a JRE image or a distroless one. This often brings most of the gain in one line.
- Automate it, as the image must be rebuilt with each update of the JDK.
WHY: The conversion of a Spring application to JPMS would take weeks and not make the image any smaller than `jlink` alone. Separate the two questions: size and attack surface of the runtime, and structure of the application.
