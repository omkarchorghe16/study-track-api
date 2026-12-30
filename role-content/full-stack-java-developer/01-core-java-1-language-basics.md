# Topic: Core Java

# Subtopic: Language basics

# Lesson

## TEXT Big picture
Every Java program, from a school exercise to a bank, is made of a few basic parts: values, variables, operators, conditions, loops, arrays and strings. Java appeared in 1995 as an answer to C and C++, where a small mistake with memory could crash the whole machine. Java checks types while compiling and array limits while running, and it has no free access to memory. So many mistakes are found early, or at least end with a clear message.

## TEXT Level 1: Basics
Think of a kitchen. Variables are labelled containers: a sugar jar holds sugar and not soup. Operators are the tools for cutting and mixing. Conditions and loops are the recipe: if the dough is sticky, add flour; stir until smooth.

Java demands a label for each container, the type. This is a little more writing, but nobody pours soup into the sugar jar. Our example in this part is a bike rental that calculates minutes and prices.

## TABLE Key terms
| Term | Meaning | Small example |
| Primitive type | The value itself | int minutes = 25 |
| Reference type | An arrow to an object | String city |
| Expression | Something that gives a value | minutes * 15 |
| Statement | One complete instruction | price = 375; |
| Block and scope | Part in braces, where a name is known | Loop variable |
| Static typing | Types are checked by the compiler | int x = "a" is refused |

## STEPS Level 2: Working knowledge
From the text to the running program:
1. You write a source file with the ending .java.
2. The compiler javac checks types and names and writes bytecode into .class files.
3. The command java starts the virtual machine (JVM) and loads the classes when they are needed.
4. The JVM first interprets the bytecode, and translates parts that run often into machine code.
5. It begins with the method main and works through the statements.
6. If something forbidden happens, such as a position outside an array, an exception with the exact line appears.

## DIAGRAM From source code to running
Rental.java -> javac : is compiled
javac -> Rental.class : bytecode
Rental.class -> Class loader : is loaded
Class loader -> Interpreter : runs at once
Interpreter -> JIT compiler : often used parts
JIT compiler -> Machine code : fast

## TEXT Level 3: Advanced
Three ideas run through all of the basics.

First: Java always passes copies. For a primitive value it copies the value, for an object it copies the arrow. So a method can change the object behind the arrow, but not the variable of the caller.

Second: some errors are silent. Integer numbers that become too large start again at the negative end without a message. Decimal numbers of type double are not exact. A cast to a smaller type cuts something off. For money one therefore uses whole cents or BigDecimal.

Third: equality has two meanings. The operator == compares primitive values, but for objects it only compares the arrows. Whether the contents are equal is decided by the method equals.

Many surprising errors in later topics, such as collections or concurrency, go back to one of these three.

## CODE Production example
The three ideas in a few lines: a copied arrow, a silent overflow with its safe alternative, and the two kinds of equality.
```java
int[] prices = {150, 200};
int[] same = prices;                 // copies the arrow, not the array
same[0] = 999;
System.out.println(prices[0]);       // 999

int seconds = Integer.MAX_VALUE;
System.out.println(seconds + 1);     // -2147483648, no message
try {
    Math.addExact(seconds, 1);
} catch (ArithmeticException e) {
    System.out.println(e.getMessage());   // integer overflow
}

String a = new String("Berlin");
String b = new String("Berlin");
System.out.println((a == b) + " " + a.equals(b));   // false true
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Which type for this value? | Data types and variables |
| In which order is this calculated? | Operators and control flow |
| How do I hold many values, and what is text? | Arrays and strings |
| Why is building this text slow? | String, StringBuilder and StringBuffer |
| May I change this type into that one? | Type casting and wrapper classes |
| Why a NullPointerException at a calculation? | Autoboxing and unboxing |

## TEXT Level 4: Architect
In a large system, basic decisions become expensive later. An id as int is enough until the table has more than about 2.1 billion rows; then databases, interfaces and all programs must be changed. A price as double leads to differences of a cent that accounting looks for every month.

So a team agrees on a few rules at the beginning: ids are long or a type of their own, money is never double, times are in UTC. Tools for static checks, such as Error Prone or SonarQube, find many of the classic mistakes before a person looks at the code.

## TEXT A design decision
A team decides how to represent prices. Option one: double, because it is simple. Option two: whole cents in a long. Option three: BigDecimal.

The team chooses option two for its own currency calculations: exact, fast, and easy to store. At places with fractions of a cent, such as taxes, it uses BigDecimal with a fixed rounding. If many currencies with different numbers of decimal places were added, a small type Money with amount and currency would be the next step.

## LIST Common mistakes
- Comparing texts with ==. It sometimes works by chance. Use equals.
- Using double for money. Sums differ by a cent. Use cents or BigDecimal.
- Ignoring overflow. Suddenly there are negative numbers. Use long or the Exact methods.
- Changing an array that others also use. Make a copy.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the difference between primitive and reference types? | Value or arrow, null, equality |
| Working | Is Java pass by value or by reference? | Always value; for objects the arrow is copied |
| Advanced | What happens at an overflow of int? | It wraps silently; addExact, long |
| Architect | Which type for money and ids, and why? | Exactness, range, cost of a later change |

## LIST Remember
- The compiler checks types, the JVM checks limits.
- Java always passes copies.
- == compares arrows for objects, equals compares contents.
- Overflow is silent.
- double is not for money.

# Subtopic: Language basics › Operators and control flow

# Lesson

## TEXT Big picture
Operators calculate and compare values. Control flow decides which statement comes next: conditions choose a way, loops repeat. In the early days of programming, one jumped freely through the code with goto, and soon nobody could follow it. Structured blocks such as if, while and for replaced the jumps, and Java has no usable goto at all. The newer forms, such as the switch expression, go one step further: they return a value and let the compiler check whether a case is missing.

## TEXT Level 1: Basics
Think of a railway. Operators are the scales and clocks at the station: they give a result. Control flow is the points: depending on the result, the train takes the left or the right track. A loop is a circular line that is travelled until someone switches the points.

Our example: a bike rental calculates a price from minutes. The first 30 minutes are included, then each started quarter of an hour costs 100 cents.

## TABLE Key terms
| Term | Meaning | Small example |
| Operand | Value an operator works on | 7 and 2 in 7 / 2 |
| Precedence | Which operator binds more strongly | Multiplication before addition |
| Remainder | What is left after division | 7 % 2 gives 1 |
| Short circuit | The right side is skipped if the left decides | false && x |
| Ternary operator | Small if that gives a value | a > b ? a : b |
| switch expression | Selection that returns a value | switch (type) { ... } |

## CODE First example
The division of two int values cuts off the decimal places. Adding 14 before dividing by 15 rounds up, so each started quarter counts.
```java
static int priceInCents(int minutes) {
    if (minutes <= 30) {
        return 0;
    }
    int extra = minutes - 30;
    int quarters = (extra + 14) / 15;     // rounds up: 1 minute is 1 quarter
    return quarters * 100;
}
```

## STEPS Level 2: Working knowledge
How Java evaluates an expression, and what to use when:
1. The operands are calculated from left to right, always in this order.
2. Precedence decides what belongs together: multiplication before addition, addition before comparison, comparison before AND, AND before OR. The assignment comes last.
3. If types differ, the smaller one is widened. Two int values stay int, also when dividing.
4. AND and OR with two signs stop as soon as the result is certain. So one can check for null first and then call a method.
5. Use if for conditions, switch for many fixed values.
6. Use the for loop with a counter if you need the position, for-each if you only need the elements, while if the number is unknown.
7. break leaves the loop, continue goes on with the next round.
8. If in doubt, use brackets. They cost nothing.

## DIAGRAM The way through a price calculation
Minutes -> More than 30? : compare
More than 30? -> Price 0 : no
More than 30? -> Count quarters : yes
Count quarters -> Times 100 : multiply
Times 100 -> Return price : result
Price 0 -> Return price : result

## TEXT Level 3: Advanced
The remainder keeps the sign of the left side: -7 % 3 is -1 and not 2. If you calculate a position in an array from a hash value, use Math.floorMod, which gives 2.

Compound assignments contain a hidden cast. With a byte b, b = b + 1 does not compile, but b += 1 does, and cuts off without a word.

There are three shift operators. Two signs to the right keep the sign, three signs fill with zeros. The distance is taken modulo 32 for int, so shifting by 32 changes nothing.

Comparing with NaN is always false, even NaN == NaN. For this there is Double.isNaN. Dividing by zero throws an exception with int, but gives Infinity with double.

The old switch falls through to the next case if break is missing. With the arrow form, nothing falls through. As an expression over an enum or a sealed type, switch must be complete, and the compiler reports a forgotten case. Since Java 21, switch can also check types and take records apart.

A condition with side effects is dangerous: in a && next(), the method is only sometimes called.

For speed, all this is nearly irrelevant. The JIT compiler turns simple loops into very good machine code. What counts is the number of rounds, that is, the algorithm.

## CODE Production example
The tariffs as a sealed type. It is better than a chain of if statements: when a fourth tariff is added, this method no longer compiles until someone has thought about it. The long and multiplyExact protect against silent overflow.
```java
sealed interface Tariff permits PerMinute, DayPass, Subscription {}
record PerMinute(long centsPerMinute) implements Tariff {}
record DayPass(long cents) implements Tariff {}
record Subscription(int freeMinutes, long centsPerQuarter) implements Tariff {}

static long price(Tariff tariff, int minutes) {
    if (minutes < 0) {
        throw new IllegalArgumentException("minutes must not be negative: " + minutes);
    }
    return switch (tariff) {
        case PerMinute(long cents) -> Math.multiplyExact(cents, (long) minutes);
        case DayPass(long cents) -> cents;
        case Subscription(int free, long cents) when minutes <= free -> 0;
        case Subscription(int free, long cents) ->
                Math.multiplyExact(cents, (long) Math.ceilDiv(minutes - free, 15));
    };
}
```

## TABLE This or that
| Aspect | if and else | switch expression | Polymorphism |
| Good for | Ranges, mixed conditions | Fixed values, closed types | Behaviour that belongs to the type |
| Missing case | Unnoticed | Compiler reports it | Compiler reports it |
| New case | Search all places | Compiler shows the places | One new class |
| Choose when | Few, different conditions | Few operations, known types | Many types, open for extension |

## TEXT Level 4: Architect
Deeply nested conditions are a warning sign. They usually show that rules of the business are hidden in the code that nobody has given a name. Guard clauses at the beginning, small methods with telling names, or a table of rules make them visible and testable.

If the same switch over the same type appears in ten places, the design needs to change: either the behaviour moves into the types, or one central place decides. With sealed types this is less urgent than before, because the compiler lists all places.

Rules that change weekly, such as campaigns, belong in data and not in code. But a home-made rule language quickly grows into a second, worse programming language. Begin with a small table.

## TEXT A design decision
Prices depend on tariff, weekday and city. Option one: nested if statements. Option two: a class per combination. Option three: a sealed type for the tariff and a table with surcharges for weekday and city.

The team chooses option three. The tariffs differ in how they calculate, so this is code. The surcharges differ only in numbers, so they are data and can be changed without a release. If there were only one city and two tariffs, option one with four lines would be the right choice.

## LIST Common mistakes
- Dividing int by int and expecting decimals. 7 / 2 is 3. Make one side double.
- Forgetting break in the old switch. Two cases run. Use the arrow form.
- Relying on precedence. Readers misunderstand it. Set brackets.
- Changing a list inside a for-each loop. An exception follows. Use removeIf.
- A default branch for an enum. New values disappear in it. Leave it out in a switch expression.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does && do differently from &? | Stops early, protects from null |
| Working | When switch, when if? | Fixed values or ranges, completeness |
| Advanced | What is -7 % 3, and why does it matter? | -1, sign of the left side, floorMod |
| Architect | The same switch is in ten places. What now? | Sealed type, polymorphism, rules as data |

## LIST Remember
- Operands from left to right, precedence only groups.
- int divided by int stays int.
- && and the double OR stop early.
- += hides a cast.
- switch as an expression must be complete.
- Brackets are cheaper than explanations.

# Questions

## THEORY MEDIUM
What is the difference between `&&` and `&` for boolean values, and when can choosing the wrong one cause an error?
ANSWER: `&&` stops as soon as the left side is false, because the result is then certain. `&` always evaluates both sides. So `user != null && user.isActive()` is safe, while `user != null & user.isActive()` throws a `NullPointerException` for `null`. The same applies to `||` and `|`. With whole numbers, `&` and `|` have another meaning: they combine the single bits.
WHY: The reverse error exists too: if the right side has an effect, such as `a() && b()`, `b` is not called when `a` is false. Someone who relies on both running should call them separately first.

## MULTIPLE_CHOICE HARD
A program calculates a position with `hash % buckets.length`. It works for months and then throws an `ArrayIndexOutOfBoundsException`. What is the reason?
OPTIONS:
( ) The remainder can be exactly as large as the length of the array
( ) `%` works correctly only when the length is a power of two
(*) The hash was negative, so the remainder was negative as well
( ) `%` returns a long, and the position is cut off when it is converted
ANSWER: In Java, the remainder takes the sign of the left side. `-7 % 5` is `-2`, and there is no such position. `Math.floorMod(hash, buckets.length)` always gives a value from 0 to length minus 1.
WHY: `Math.abs(hash) % n` looks like a solution, but `Math.abs(Integer.MIN_VALUE)` remains negative. This error then appears even more rarely.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
public class Main {
    public static void main(String[] args) {
        int i = 5;
        i = i++ + ++i;
        System.out.println(i);
        System.out.println(1 + 2 + "3" + 4 + 5);
        System.out.println('a' + 1);
        System.out.println(7 / 2 * 2.0);
    }
}
```
ANSWER: It prints `12`, `3345`, `98` and `6.0`. `i++` gives 5 and raises i to 6, `++i` raises it to 7 and gives 7, together 12. In the second line, 1 + 2 is calculated first, and from the text on everything is joined. A `char` is widened to `int` in a calculation. 7 / 2 is 3 as an int, and only then does it become a decimal number.
WHY: Three rules explain everything: operands from left to right, `+` with a text joins, and the type of each single operation depends only on its own two operands.

## CODING MEDIUM
Write a method that returns the number of days in a month as a switch expression, including leap years. Invalid months should be refused.
ANSWER: Several values can stand in one `case`. The leap year rule: divisible by 4, but not by 100, except when divisible by 400. For other numbers, an exception is thrown; since `int` has more values than 12, the `default` branch is needed here.
WHY: As an expression, the method cannot forget a `return`, and no `break` can be missing. In real code, one would use `YearMonth.of(year, month).lengthOfMonth()`.
EXAMPLE:
```java
static int daysInMonth(int year, int month) {
    return switch (month) {
        case 1, 3, 5, 7, 8, 10, 12 -> 31;
        case 4, 6, 9, 11 -> 30;
        case 2 -> {
            boolean leap = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0);
            yield leap ? 29 : 28;
        }
        default -> throw new IllegalArgumentException("no such month: " + month);
    };
}
```

## SCENARIO MEDIUM
In a code review you find a method with 9 nested `if` levels that decides whether a customer may rent a bike. New rules are added every month. What do you suggest?
ANSWER: First I secure the present behaviour with tests, a table of inputs and expected results, because nobody knows all combinations by heart. Then I turn the conditions round: each reason for refusal becomes an early `return` at the top, so the nesting disappears. Next, each rule gets a name, for example `hasOpenInvoice` or `isTooYoung`, and returns a reason, not only `false`; this helps support as well. If rules continue to arrive monthly, I make them a list of small rule objects that are checked one after another. Only if the business wants to change values itself, such as the minimum age, do these values move into configuration.
WHY: The common mistake is to begin with a large rules engine. Early returns and names already solve most of it, and the tests make each further step safe.

# Subtopic: Language basics › Arrays and strings

# Lesson

## TEXT Big picture
An array is a row of values of the same type with a fixed length, one directly after another in memory. A String is text, and inside it is also an array, but one that nobody can change. Nearly everything else is built on these two: lists, hash maps, files, network messages. In C, reading behind the end of an array was possible, and it is still one of the most frequent security holes there. Java checks every access and stops with an exception.

## TEXT Level 1: Basics
Think of a row of lockers at a swimming pool. They are numbered beginning with 0, all are the same size, and the row was built once: no locker can be added. Whoever knows the number is there at once, no matter how long the row is. Whoever is looking for a red bag must open one after another.

A String is a printed name plate. You can read it and make a new one, but not change it. Our example: a station with 12 docks for bikes.

## TABLE Key terms
| Term | Meaning | Small example |
| Index | Position, beginning with 0 | docks[0] |
| length | Number of places, fixed | docks.length |
| Default value | What is inside after creating | 0, false, null |
| Array of arrays | Rows that can have different lengths | int[3][] |
| Immutable | Cannot be changed after creation | Every String |
| Code point | One character of Unicode | U+1F6B2, a bicycle |
| Encoding | Rule for turning text into bytes | UTF-8 |

## CODE First example
An array is created with its length, and all places have a default value. Methods of String return a new text; the old one stays as it is.
```java
String[] docks = new String[3];            // three times null
docks[0] = "B-17";
System.out.println(docks.length + " " + docks[1]);     // 3 null

String code = " b-17 ";
code.trim();                               // result is thrown away
System.out.println("[" + code + "]");      // [ b-17 ]
code = code.trim().toUpperCase();
System.out.println("[" + code + "]");      // [B-17]
```

## STEPS Level 2: Working knowledge
What you need daily:
1. Create an array with values, int[] a = {3, 1, 2}, or with a length.
2. Go through it with for-each, or with a counter if you need the position.
3. Use the class Arrays: sort, copyOf, fill, equals, toString, stream.
4. Copy before passing on, if others must not change the original.
5. Compare texts with equals, or with equalsIgnoreCase.
6. For texts, know: isBlank, strip, split, join, contains, indexOf, substring, replace, chars, repeat.
7. Longer texts are easier to read as a text block with three quotation marks.
8. When turning text into bytes, always name the encoding: StandardCharsets.UTF_8.
9. If the number of elements changes, use a List.

## DIAGRAM Array and strings in memory
Variable docks -> Array object : points to
Array object -> Place 0 : index 0
Array object -> Place 1 : index 1
Place 0 -> String B-17 : points to
Place 1 -> null : empty
String B-17 -> Internal bytes : private, never changed

## TEXT Level 3: Advanced
Arrays are objects. They lie on the heap, and an assignment copies only the arrow. The method equals of an array compares arrows, too; the contents are compared by Arrays.equals, and for nested arrays by Arrays.deepEquals. The method clone copies only the outer level.

Arrays know their element type while running, and an array of String is also accepted as an array of Object. So the compiler allows writing an Integer into it, and only the JVM refuses with an ArrayStoreException. Lists with generics report the same mistake while compiling.

Reading arrays is so fast because the values lie side by side: the processor loads several at once into its cache. With an array of objects this applies only to the arrows.

A String is immutable for good reasons: it can be shared without locks, its hash value can be remembered, and a checked file name cannot change afterwards.

The length of a text is not the number of visible characters. A char has 16 bits; an emoji needs two of them, so length returns 2. Some visible characters even consist of several code points. Whoever cuts a text at position 160 can cut an emoji in half.

Since Java 9, a text that contains only Latin characters uses one byte per character. This saves much memory without you having to do anything.

toLowerCase depends on the language of the computer. In Turkish, the capital I becomes a letter without a dot. For technical keys, always write toLowerCase(Locale.ROOT).

## CODE Production example
Shortening a text without damaging characters. It is better than substring(0, max), which can cut an emoji in half. It counts code points and only creates a new text if necessary.
```java
/** At most max code points; a shortened text ends with an ellipsis. */
static String shorten(String text, int max) {
    if (max < 1) {
        throw new IllegalArgumentException("max must be at least 1: " + max);
    }
    if (text.codePointCount(0, text.length()) <= max) {
        return text;
    }
    int end = text.offsetByCodePoints(0, max - 1);
    return text.substring(0, end) + "\u2026";
}
```

## TABLE This or that
| Aspect | Array | ArrayList |
| Length | Fixed | Grows by itself |
| Content | Also primitive values | Objects only |
| Type check | Partly only while running | While compiling |
| Methods | Few, class Arrays | Many |
| Choose when | Fixed size, numbers, speed | Nearly always otherwise |

## TEXT Level 4: Architect
In interfaces between modules, arrays are rarely a good choice. The receiver can change them, and a copy at each border costs time. Unmodifiable lists say clearly what is allowed. Arrays belong inside: in libraries, in number crunching, in images and in bytes from the network.

Fix one encoding for the entire system, and this is UTF-8. Broken umlauts nearly always arise at a border where someone relied on the setting of the computer. Since Java 18, UTF-8 is the default for the standard APIs, but older programs and databases are still around.

Text from outside needs a maximum length. Without one, a single request with 500 megabytes can bring down a service.

## TEXT A design decision
A service keeps the last position of 20,000 bikes and searches for the nearest every second. Option one: a list of objects with latitude and longitude. Option two: two double arrays, and the position in the array identifies the bike. Option three: a database with geographical search.

The team measures option one: 20,000 objects take well under a millisecond, and the code is easy to read. So it stays with option one. With several million points and many searches per second, the arrays would be worthwhile, or option three, if the positions are needed by several services.

## LIST Common mistakes
- Running up to and including length. An exception at the last step. Use smaller than, or for-each.
- Printing an array directly. Only something like [I@1b6d3586 appears. Arrays.toString.
- Ignoring the result of a String method. Nothing changes. Assign it.
- split with a dot. It is a regular expression and matches everything. Pattern.quote.
- getBytes without an encoding. Umlauts break on another computer. UTF_8.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you compare two arrays? | Arrays.equals, deepEquals, not == |
| Working | Why is String immutable? | Sharing, hash value, security |
| Advanced | What is an ArrayStoreException? | Covariance, check while running |
| Architect | Why does length not count characters? | UTF-16, code points, borders of the system |

## LIST Remember
- Index from 0 to length minus 1.
- The length is fixed for ever.
- Copying the variable is not copying the array.
- String methods return something new.
- length counts char units, not characters.
- Always name UTF-8.

# Questions

## THEORY MEDIUM
Why does `Object[] a = new String[1]; a[0] = 1;` compile but fail when running? Why is this not possible with `List<Object>` and `List<String>`?
ANSWER: Arrays are covariant: a `String[]` counts as an `Object[]`. The compiler sees only the type of the variable and allows the assignment. But the array knows that it was created for `String`, and the JVM throws an `ArrayStoreException` when storing. Generics are invariant: a `List<String>` is not a `List<Object>`, so the compiler already refuses the assignment of the list. Generics need this, because their type parameter no longer exists while running, so nobody could check.
WHY: The design of arrays is older than generics. At that time, one wanted to be able to write a method like `sort(Object[])` for all arrays, and paid for it with a check at each write.

## MULTIPLE_CHOICE MEDIUM
`int[] a = {1, 2}; int[] b = {1, 2};` Which expression gives `true`?
OPTIONS:
( ) `a == b`, because both have the same contents
( ) `a.equals(b)`, because `equals` compares contents
( ) `a.hashCode() == b.hashCode()`, because equal contents give equal hash values
(*) `Arrays.equals(a, b)`, because it compares the elements
ANSWER: Arrays inherit `equals` and `hashCode` from `Object` without changing them, so both only look at the identity of the object. `Arrays.equals` compares element by element.
WHY: This is why arrays are unsuitable as keys of a map or as components of a record that should be comparable. A `List.of(1, 2)` works there.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[][] grid = new int[2][];
        int[] row = {0, 0};
        Arrays.fill(grid, row);
        grid[0][1] = 7;
        int[][] copy = grid.clone();
        copy[1][0] = 5;
        System.out.println(Arrays.deepToString(grid));
        System.out.println(copy == grid);
    }
}
```
ANSWER: It prints `[[5, 7], [5, 7]]` and `false`. `fill` puts the same row into both places, so there is only one row object. `clone` copies only the outer array; its places point to the same row. Every change is therefore visible everywhere.
WHY: For independent rows, one creates them in a loop, or with `new int[2][2]`. For a deep copy: `Arrays.stream(grid).map(int[]::clone).toArray(int[][]::new)`.

## CODING MEDIUM
Write a method that checks whether two texts are anagrams, that is, consist of the same letters. Upper and lower case and spaces should not matter. State the time needed.
ANSWER: Count how often each character occurs: add for the first text, subtract for the second. If all counters end at 0, they are anagrams. This takes O(n) time. The alternative is sorting both and comparing, O(n log n), but shorter to write.
WHY: An `int[26]` would be faster but fails for umlauts. Working with code points also handles characters outside the 16 bits. `Locale.ROOT` keeps the result independent of the computer.
EXAMPLE:
```java
static boolean areAnagrams(String first, String second) {
    Map<Integer, Integer> counts = new HashMap<>();
    letters(first).forEach(c -> counts.merge(c, 1, Integer::sum));
    letters(second).forEach(c -> counts.merge(c, -1, Integer::sum));
    return counts.values().stream().allMatch(n -> n == 0);
}

private static IntStream letters(String text) {
    return text.toLowerCase(Locale.ROOT).codePoints().filter(c -> !Character.isWhitespace(c));
}
```

## SCENARIO MEDIUM
Names such as "Müller" arrive as "MÃ¼ller" in a partner system. Your program writes a file, the partner reads it. How do you find and solve the problem?
ANSWER: The picture is typical: UTF-8 was written, and ISO-8859-1 or Windows-1252 was read. In UTF-8, "ü" consists of two bytes, and the partner shows each as its own character. I look at the bytes of the file, for example with `xxd`: `c3 bc` means that my file is correct UTF-8. Then the reader has to change, or we agree on another encoding in writing. In my code, I check that each border names the encoding explicitly: `Files.newBufferedWriter(path, UTF_8)`, `getBytes(UTF_8)`. Finally I add a test with umlauts and an emoji that writes the file and compares the bytes.
WHY: The wrong solution is to replace characters afterwards. It repairs some names and damages others. If a `?` or a replacement character already appears, information is lost, and only a new export helps.

# Subtopic: Language basics › String, StringBuilder and StringBuffer

# Lesson

## TEXT Big picture
A String cannot be changed. This is safe, but when building a text piece by piece, a new object arises for each piece. StringBuffer was created for this in the first version of Java: a text that can be changed in place. It locks at each call so that several threads can use it. Because this is nearly never needed, StringBuilder followed with Java 5, with the same methods but without locks. Today you use String for finished texts and StringBuilder for building.

## TEXT Level 1: Basics
Think of a letter. A String is a printed page: to add a word, you print the whole page again. A StringBuilder is a whiteboard: you write on, wipe out, insert. When everything is right, you print it once: toString.

StringBuffer is the same whiteboard in a room with a key, which one must fetch before each word. If you are alone, the key is only a nuisance. Our example: a bike rental writes a monthly report with one line per rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Immutable | No method changes the object | String |
| Builder | Changeable text | new StringBuilder() |
| Capacity | Reserved places inside | 16 at the beginning |
| String pool | Store of shared literals | "Berlin" exists once |
| Compile-time constant | Value the compiler knows | "a" + "b" |
| Text block | Text over several lines | Three quotation marks |

## CODE First example
The builder is changed in place, and each method returns the same builder, so calls can be chained. The last comma is removed at the end.
```java
StringBuilder line = new StringBuilder();
for (String bike : List.of("B-1", "B-2", "B-3")) {
    line.append(bike).append(", ");
}
line.setLength(line.length() - 2);          // removes the last comma
System.out.println(line);                   // B-1, B-2, B-3

System.out.println(String.join(", ", List.of("B-1", "B-2", "B-3")));   // the same, shorter
```

## STEPS Level 2: Working knowledge
Which tool for which job:
1. A few parts in one line: simply use plus. The compiler makes something good of it.
2. A list with a separator: String.join or Collectors.joining.
3. A text with places to fill: "Rental %d: %s".formatted(id, name).
4. Building in a loop: one StringBuilder before the loop, append inside, toString after it.
5. If the size is roughly known: new StringBuilder(10_000) saves growing.
6. Very large results: do not build at all, but write directly into a Writer.
7. A text over several lines, such as SQL or JSON: a text block.
8. Inserting, deleting, turning round: insert, deleteCharAt, reverse, setLength.

## DIAGRAM Building a text in a loop
Loop -> StringBuilder : append
StringBuilder -> Internal array : writes at the end
Internal array -> Larger array : when full
Larger array -> Internal array : content copied
StringBuilder -> String : toString, once
String -> Report : finished

## TEXT Level 3: Advanced
Why is plus in a loop slow? In round 1,000, the 999 previous pieces are copied again. The total work grows with the square of the number: ten times as many lines take a hundred times as long. The builder doubles its array when it is full, so on average each character is copied only a few times.

In a single expression, plus is harmless. Since Java 9, the compiler leaves a note in the bytecode, and the JVM builds a suitable method for it that calculates the final length and copies once. So replacing a simple a + b + c with a builder only makes the code longer.

Literals and constant expressions come into the pool, and equal ones are the same object. Therefore == is true for them, but not for texts that arise while running. The method intern takes a text into the pool. For your own large amounts of repeated text, a map or the option -XX:+UseStringDeduplication is usually better.

StringBuilder does not define equals. Two builders with the same content are not equal; compare with compareTo (since Java 11) or contentEquals.

StringBuffer protects only the single call. If two threads each call append twice, the pieces can still be mixed. This is why it helps so rarely.

substring copies the part. It used to share the array, and a small piece kept a large text in memory; that was changed during Java 7.

Passwords are often held in a char array, because it can be overwritten. A String remains in memory until it is cleaned up.

## CODE Production example
The report is written line by line into a Writer. It is better than one large StringBuilder: with a million rentals, only a few kilobytes are in memory at any time. The method does not care whether the target is a file, a response of the server or, in a test, a StringWriter.
```java
record Rental(long id, String station, int minutes, long cents) {}

static void writeReport(Stream<Rental> rentals, Appendable out) throws IOException {
    out.append("id;station;minutes;euros\n");
    Iterator<Rental> rows = rentals.iterator();
    StringBuilder line = new StringBuilder(80);        // used again for each line
    while (rows.hasNext()) {
        Rental r = rows.next();
        line.setLength(0);
        line.append(r.id()).append(';').append(quote(r.station())).append(';')
                .append(r.minutes()).append(';')
                .append(BigDecimal.valueOf(r.cents(), 2)).append('\n');
        out.append(line);
    }
}

private static String quote(String text) {             // a separator inside must not split the field
    boolean special = text.contains(";") || text.contains("\"") || text.contains("\n");
    return special ? '"' + text.replace("\"", "\"\"") + '"' : text;
}
```

## TABLE This or that
| Aspect | String | StringBuilder | StringBuffer |
| Changeable | No | Yes | Yes |
| Several threads | Safe | Not safe | Single calls are safe |
| Speed of building | Slow in loops | Fast | Slightly slower |
| equals by content | Yes | No | No |
| Choose when | Finished text, keys | Building text | Old interfaces that demand it |

## TEXT Level 4: Architect
In many services, texts are the largest part of the memory. Look at a heap dump: often there are thousands of copies of the same city name. Values with few variants should be an enum or be shared.

Large outputs should flow and not be collected. A service that builds an export of 300 megabytes as a String needs several times this amount and fails when three customers do it at once. If you pass on a Writer or a stream, memory use remains constant.

Do not assemble languages from pieces of text. SQL, HTML, JSON and shell commands built by plus open the door to injected code. Use parameters, templates and libraries that escape correctly.

## TEXT A design decision
An export of 2 million rentals fails with OutOfMemoryError. Option one: give the service 8 instead of 2 gigabytes. Option two: write directly to the response. Option three: create the file in the background and offer a link.

The team chooses option two, because it is a small change: rows come from the database in portions, and lines go out at once. Memory stays under 50 megabytes. If the export took longer than a few minutes or failed often because of broken connections, option three would be better.

## LIST Common mistakes
- Using plus on a String in a loop. It gets slower and slower. A builder before the loop.
- Replacing every plus with a builder. Unreadable without a gain. Only in loops.
- append(a + b). The intermediate text arises anyway. append(a).append(b).
- Comparing builders with equals. Always false. contentEquals.
- StringBuffer "to be safe". It does not protect a sequence of calls. A builder per thread.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the difference between the three? | Changeable, locks, use |
| Working | Why is += in a loop slow? | Copies, square growth, builder |
| Advanced | What does the compiler do with a + b? | Constants joined; note for the JVM since Java 9 |
| Architect | How do you produce a very large export? | Flowing output, constant memory, background job |

## LIST Remember
- String for the finished text, StringBuilder for building.
- One line with plus is fine, a loop with plus is not.
- join and joining for separators.
- The pool holds literals and constants.
- StringBuffer is nearly never needed.
- Large texts should flow.

# Questions

## THEORY HARD
What does the compiler do with `a + b + c` for texts, and why is the advice "always use StringBuilder" outdated?
ANSWER: If all parts are constants, the compiler joins them itself, and nothing happens while running. Otherwise it has produced an `invokedynamic` call since Java 9: the JVM creates a method suited to exactly these types, which calculates the final length and copies each part once. Before, the compiler wrote a chain with `StringBuilder`. For a single expression, plus is therefore just as fast and easier to read. The advice remains right for loops, because there each round is an expression of its own and copies the text so far again.
WHY: Because the way of joining is chosen only while running, old bytecode benefits from improvements in newer JVMs without being compiled again.

## MULTIPLE_CHOICE HARD
`final String a = "bi"; String b = "bi"; String c = "bike";` Which comparison gives `true`?
OPTIONS:
( ) `c == b + "ke"`
(*) `c == a + "ke"`
( ) `c == new String(a + "ke")`
( ) `c == new StringBuilder(a).append("ke").toString()`
ANSWER: `a` is `final` and initialised with a constant, so `a + "ke"` is a constant expression. The compiler calculates "bike", and it is the same object in the pool. `b` is not a constant, so the text only arises while running, as a new object.
WHY: The question shows why one must not compare texts with `==`: a missing `final` changes the result. `equals` gives `true` for all four.

## MULTIPLE_CHOICE MEDIUM
After `String s = "rental"; s.concat("s"); s.toUpperCase();`, what is in `s`?
OPTIONS:
( ) `RENTALS`, because both methods change the text one after another
( ) `rentals`, because only `concat` changes the text
( ) `RENTAL`, because only the last call counts
(*) `rental`, because nobody keeps the results
ANSWER: Both methods return a new text, and nobody keeps it. `s` still points to the original. Right would be `s = s.concat("s").toUpperCase();`.
WHY: Tools for static checks report such ignored return values. The same error is frequent with `LocalDate.plusDays` and `BigDecimal.add`, which are immutable as well.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
public class Main {
    static void change(StringBuilder text, String word) {
        text.append("!");
        word = word + "!";
        text = new StringBuilder("new");
        text.append("?");
    }

    public static void main(String[] args) {
        StringBuilder text = new StringBuilder("bike");
        String word = "bike";
        change(text, word);
        System.out.println(text + " " + word);
        System.out.println(new StringBuilder("a").equals(new StringBuilder("a")));
        System.out.println(text.reverse() == text);
    }
}
```
ANSWER: It prints `bike! bike`, `false` and `true`. `append` changes the common object. The assignments in the method change only its local variables. `StringBuilder` does not override `equals`, so different objects are not equal. `reverse` changes the builder itself and returns it.
WHY: Here, two rules meet: Java passes copies of the arrows, and only changeable objects show changes through another arrow.

## CODING MEDIUM
Write a method that compresses a text by run lengths: `aaabccc` becomes `a3bc3`. A single character gets no number.
ANSWER: Go through the text and count how long the same character continues. At a change, write the character, and the number if it is greater than 1. One builder, one pass, O(n).
WHY: The typical mistake is to forget the last group, because there is no change after it. The inner loop avoids this. Texts that already contain digits cannot be decompressed clearly again; one should mention this in an interview.
EXAMPLE:
```java
static String compress(String text) {
    StringBuilder result = new StringBuilder(text.length());
    int start = 0;
    while (start < text.length()) {
        int end = start;
        while (end < text.length() && text.charAt(end) == text.charAt(start)) {
            end++;
        }
        result.append(text.charAt(start));
        if (end - start > 1) {
            result.append(end - start);
        }
        start = end;
    }
    return result.toString();
}
```

## SCENARIO MEDIUM
A nightly report took 20 seconds with 10,000 lines. With 100,000 lines it takes over half an hour. The code uses `report += line` in a loop. Explain the behaviour and improve it.
ANSWER: Each `+=` copies the entire text so far. With ten times as many lines, there are ten times as many copies of texts that are on average ten times as long, so about a hundred times the work: 20 seconds become about 2,000. A `StringBuilder` before the loop makes the effort proportional to the length, and the join itself then takes well under a second. Better still, I write each line directly to a `BufferedWriter`, then memory no longer grows either. I confirm the cause beforehand with a profiler and measure afterwards with both sizes, because perhaps there is a second reason, such as one database query per line.
WHY: The relation of the two measurements already reveals the cause: factor 10 in the data and factor 100 in time means quadratic growth. More computing power would only postpone the problem.

# Subtopic: Language basics › Type casting and wrapper classes

# Lesson

## TEXT Big picture
Casting means treating a value as another type. With numbers, the value is converted; with objects, only the view of the same object changes. Wrapper classes such as Integer and Long pack a primitive value into an object, because collections and generics work only with objects. Java is strict here: what cannot go wrong happens by itself, and what can lose something must be written down. This is meant as a signature: I know what I am doing.

## TEXT Level 1: Basics
Think of pouring water. From a glass into a bucket always works. From the bucket into the glass, something can run over, so someone must say: do it anyway.

With objects it is different. A person can be addressed as "customer" or as "employee". The person does not change, only what one may ask of them. But whoever addresses someone as an employee who is not one gets an error. A wrapper, finally, is a gift box around a number. Our example is importing rentals from a file.

## TABLE Key terms
| Term | Meaning | Small example |
| Widening | To a larger type, automatic | int to long |
| Narrowing | To a smaller type, only with a cast | (int) 3.9 gives 3 |
| Upcast | Object seen as its parent type | Rental as Object |
| Downcast | Back to the special type | (Rental) object |
| Wrapper class | Object around a primitive value | Integer, Double |
| Pattern matching | Check and new name in one | x instanceof Rental r |

## CODE First example
Widening happens by itself. Narrowing cuts off decimal places and does not round. With objects, the check and the new variable are one step.
```java
int minutes = 42;
long big = minutes;                         // by itself
int cut = (int) 3.99;                       // 3, not 4
long rounded = Math.round(3.99);            // 4
System.out.println(big + " " + cut + " " + rounded);    // 42 3 4

Object value = "17";
if (value instanceof String text) {         // check and cast in one
    System.out.println(Integer.parseInt(text) + 1);     // 18
}
```

## STEPS Level 2: Working knowledge
Converting safely in daily work:
1. From text to a number: Integer.parseInt or Long.parseLong. A NumberFormatException must be expected if the text comes from outside.
2. From a number to text: String.valueOf(x).
3. From long to int: Math.toIntExact, which throws an exception instead of cutting off.
4. From decimal to whole: decide for Math.round, floor or ceil; the cast only cuts off.
5. Calculate with the larger type from the start: 1000L * seconds.
6. With objects: check with instanceof and a new name, never cast blindly.
7. For several types: switch with type patterns.
8. Use wrappers where null is allowed or an object is needed: in collections, or for optional fields.
9. Useful helpers: Integer.compare, Integer.MAX_VALUE, Long.toHexString, Character.isDigit.

## DIAGRAM Which way does a value go
byte -> short : by itself
short -> int : by itself
int -> long : by itself
long -> float : may become inexact
float -> double : by itself
double -> int : cast, cuts off
char -> int : by itself

## TEXT Level 3: Advanced
Automatic does not mean exact. From int to float and from long to double, digits can be lost, because these types only have 24 and 53 bits for the number itself. The number 16,777,217 becomes 16,777,216 as a float, without a cast and without a warning.

Narrowing between whole numbers keeps only the lower bits. (byte) 200 becomes -56. From decimal to whole, other rules apply: too large values become the largest possible value, and NaN becomes 0.

The literal decides. 24 * 60 * 60 * 1000 * 30 is calculated in int and overflows before it is stored in a long. One L at the first number is enough.

For objects, the compiler checks whether a cast can be right at all. A cast from Integer to String is refused at once, since no object can be both. The rest is checked by the JVM, with a ClassCastException if it fails. The type parameters of generics no longer exist by then: a cast to a list of String checks only "list", and the error appears later in a completely different place.

Wrappers are immutable. valueOf may return shared objects; for Integer this is certain from -128 to 127. The constructors such as new Integer(5) are marked for removal. The plan is that wrappers become value-based classes without identity, so never use them with == or as a lock.

An Integer takes about 16 bytes plus the arrow, an int 4 bytes.

## CODE Production example
Reading values from a file, where fields arrive as Object. It is better than casts with a catch around them: each case is named, nothing is cut off silently, and the message says which value was wrong.
```java
static long toCents(Object value) {
    return switch (value) {
        case null -> throw new IllegalArgumentException("price is missing");
        case Integer cents -> cents;
        case Long cents -> cents;
        case BigDecimal euros -> exactCents(euros);
        case String text when !text.isBlank() -> exactCents(parse(text));
        default -> throw new IllegalArgumentException(
                "not a price: " + value + " (" + value.getClass().getSimpleName() + ")");
    };
}

private static long exactCents(BigDecimal euros) {
    try {
        return euros.movePointRight(2).longValueExact();     // refuses 1.005 and values that are too large
    } catch (ArithmeticException e) {
        throw new IllegalArgumentException("not a whole number of cents: " + euros, e);
    }
}

private static BigDecimal parse(String text) {
    try {
        return new BigDecimal(text.strip());
    } catch (NumberFormatException e) {
        throw new IllegalArgumentException("not a number: " + text, e);
    }
}
```

## TABLE This or that
| Aspect | Primitive (int) | Wrapper (Integer) |
| Can be null | No | Yes |
| In collections | No | Yes |
| Memory | 4 bytes | About 16 bytes and an arrow |
| Compare | == | equals |
| Choose when | Calculating, required values | Optional values, generics |

## TEXT Level 4: Architect
Many casts of objects are a sign of a missing type. If a module passes on Object or a map of String to Object, each receiver must guess what is inside. Convert at the border of the system into clear types, once and with a good message, and work inside without casts.

Give important values a type of their own. A record RentalId(long value) prevents a customer number from being passed by mistake, and a later change from long to UUID concerns only one place.

Consider the entire chain: Java long, database bigint, JSON number, JavaScript. JavaScript can represent whole numbers exactly only up to 2 to the power of 53 minus 1. Large ids should therefore go out as text.

## TEXT A design decision
In an answer of the interface, the field discount can be missing. Option one: int with 0 as "none". Option two: Integer with null. Option three: a separate type Discount with the variants none and percentage.

The team chooses option two in the class that reflects the JSON, because "missing" and "0 percent" are different there. Directly behind it, it converts into option three, so that the rest of the program never meets null. For an internal program without an interface, option three alone would be enough.

## LIST Common mistakes
- Casting when rounding is meant. 3.99 becomes 3. Math.round.
- Casting the result instead of an operand. (double) (1 / 2) is 0.0. Cast before dividing.
- Cutting a long to int. Wrong ids without a message. toIntExact.
- Comparing wrappers with ==. True up to 127, then false. equals.
- Casting without a check. ClassCastException in production. instanceof with a name.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What are widening and narrowing? | By itself or with a cast, loss |
| Working | How do you turn a long safely into an int? | toIntExact, exception instead of cutting off |
| Advanced | Can automatic widening lose something? | Yes, long to double; number of bits |
| Architect | How do you avoid casts in a design? | Convert at the border, own types, sealed types |

## LIST Remember
- By itself only to the larger type.
- A cast cuts off, it does not round.
- long to double can be inexact.
- Check objects with instanceof and a name.
- toIntExact instead of a cast.
- Large ids go to JavaScript as text.

# Questions

## THEORY MEDIUM
Some wrong casts of objects are refused by the compiler, others only fail while running. Why? Give an example of each.
ANSWER: The compiler refuses a cast only if it can never succeed. `(String) someInteger` does not compile, because no object can be both an `Integer` and a `String`. With `Object o = 5; (String) o`, the compiler only knows `Object`, and behind it there could be a `String`; so the JVM checks and throws a `ClassCastException`. For interfaces, the compiler is generous: `(Runnable) list` is allowed, because a subclass could implement both, unless the class is `final`.
WHY: With generics, there is a third case: `(List<String>) object` gives only a warning. The element type cannot be checked while running, and the error appears later when reading an element.

## MULTIPLE_CHOICE HARD
What is the value of `(int) 3e10`, that is, 30 billion as a decimal number converted to `int`?
OPTIONS:
( ) -64771072, the lower 32 bits of the number
( ) An `ArithmeticException` is thrown because the number does not fit
(*) 2147483647, the largest `int`
( ) 0, because the number is outside the range
ANSWER: When converting from a decimal to a whole number, a value that is too large becomes the largest possible one, and one that is too small becomes the smallest. Only `NaN` becomes 0.
WHY: From `long` to `int` it is different: there, the upper bits are cut off, and `(int) 30_000_000_000L` gives a meaningless number. Both happen without a message; `Math.toIntExact` reports it for `long`.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
public class Main {
    public static void main(String[] args) {
        System.out.println((byte) 200);
        System.out.println((char) ('a' + 1));
        System.out.println((double) (1 / 2) + " " + (double) 1 / 2);
        System.out.println(Math.round(-2.5) + " " + (int) -2.9);
        long month = 30 * 24 * 60 * 60 * 1000;
        System.out.println(month);
    }
}
```
ANSWER: It prints `-56`, `b`, `0.0 0.5`, `-2 -2` and `-1702967296`. 200 minus 256 is -56. In the third line, dividing comes before the cast in the first case, and after it in the second. `Math.round` rounds a half upwards, so -2.5 becomes -2, and the cast cuts off. The milliseconds are calculated in `int` and overflow before they reach the `long`.
WHY: The last line is a classic in calculations of times. `30L * 24 * ...` solves it, or better `Duration.ofDays(30).toMillis()`.

## CODING MEDIUM
Write a method that describes any object in a short text: numbers with their value, texts with their length, lists with the number of elements, `null` as "nothing". Use pattern matching.
ANSWER: A `switch` with type patterns checks from top to bottom. Special cases stand before general ones, and `null` has its own `case`. `default` is needed because `Object` allows infinitely many types.
WHY: If a general pattern stands before a special one, such as `Number` before `Integer`, the compiler reports it as an error. A chain of `instanceof` would not notice this. If one controls the types oneself, a method in the types or a sealed interface is better.
EXAMPLE:
```java
static String describe(Object value) {
    return switch (value) {
        case null -> "nothing";
        case Integer n when n < 0 -> "negative number " + n;
        case Number n -> "number " + n;
        case String s -> "text with " + s.length() + " characters";
        case Collection<?> c -> "collection with " + c.size() + " elements";
        case Object[] a -> "array with " + a.length + " places";
        default -> value.getClass().getSimpleName();
    };
}
```

## SCENARIO HARD
Since yesterday, some customers see the rentals of others. The ids in the database are `bigint`, and one old service still contains `(int) rentalId`. What happened, and how do you proceed?
ANSWER: The ids have passed 2,147,483,647. The cast keeps only the lower 32 bits, so a large id becomes another, already existing one, or a negative one. This is an incident with personal data: first I stop the affected function, inform the data protection officer, and find out from the logs who saw or changed what. Then I replace the cast. I search the entire code for `(int)`, `intValue()` and `Integer` fields for ids, and check other places too: columns of type `integer`, interfaces, JavaScript in the browser. In the short term, `Math.toIntExact` turns a silent mix-up into a loud error. Tests get ids above 2^31 and 2^53. In addition, each query checks who owns the rental, then the mix-up would have ended in "not found".
WHY: The error lay in the code for years and was invisible as long as the numbers were small. This is why test data should contain large values, and why a type of its own for ids is worthwhile.

# Subtopic: Language basics › Autoboxing and unboxing

# Lesson

## TEXT Big picture
Boxing means packing a primitive value into its wrapper object, unboxing means taking it out. Since Java 5, the compiler does both by itself. Before, one had to write list.add(Integer.valueOf(5)) and ((Integer) list.get(0)).intValue(). This was tiring, but one saw what was happening. Today it is invisible, and this is exactly where three kinds of surprises come from: null, equality and speed.

## TEXT Level 1: Basics
Think of eggs. A single egg is an int. To send it by post, you need a box, the Integer. At each post counter, someone automatically packs and unpacks for you. That is convenient, until the box is empty: then there is nothing to take out. And two boxes with the same egg are still two boxes.

If you send a million eggs singly, you mostly carry cardboard. Our example: counting how many rentals each station has.

## TABLE Key terms
| Term | Meaning | Small example |
| Boxing | Primitive to object | Integer i = 5 |
| Unboxing | Object to primitive | int n = i |
| valueOf | What the compiler calls for boxing | Integer.valueOf(5) |
| intValue | What it calls for unboxing | i.intValue() |
| Integer cache | Shared objects for small numbers | -128 to 127 |
| Primitive stream | Stream without boxes | IntStream |

## CODE First example
The comments show what the compiler adds. In the line with += there are three steps: take out, add, pack again.
```java
Integer boxed = 5;                  // Integer.valueOf(5)
int plain = boxed;                  // boxed.intValue()
boxed += 1;                         // Integer.valueOf(boxed.intValue() + 1)
System.out.println(plain + " " + boxed);      // 5 6

Map<String, Integer> rentals = new HashMap<>();
for (String station : List.of("Mitte", "Nord", "Mitte")) {
    rentals.merge(station, 1, Integer::sum);
}
System.out.println(rentals.get("Mitte"));     // 2
```

## STEPS Level 2: Working knowledge
When it happens, and how to work with it:
1. Boxing: when assigning to a wrapper, when adding to a collection, when passing to a parameter of type Object or T.
2. Unboxing: when assigning to a primitive variable, when calculating, in conditions, when comparing with smaller or larger.
3. With == between a wrapper and a primitive value, it is taken out, and the values are compared.
4. With == between two wrappers, nothing is taken out: the arrows are compared. So use equals.
5. Before unboxing, ask: can this be null? The usual sources are map.get, optional fields and database columns.
6. Use getOrDefault, merge or Objects.requireNonNullElse.
7. In loops and fields that are calculated with, use primitive types.
8. For streams of numbers: mapToInt, sum, average.

## DIAGRAM What happens in map.get(key) + 1
map.get(key) -> Integer object : found
map.get(key) -> null : not found
Integer object -> intValue() : unboxing
null -> NullPointerException : unboxing fails
intValue() -> Add 1 : calculate as int
Add 1 -> Integer.valueOf() : if stored again

## TEXT Level 3: Advanced
The ternary operator is the best-known trap. If one branch is an int and the other an Integer, the type of the whole is int. So Integer x = flag ? 1 : maybeNull throws an exception if maybeNull is null, although the target could take null.

When choosing among overloaded methods, the compiler goes through three rounds: first without boxing, only with widening; then with boxing; then with a variable number of arguments. So for an int, a method with long is preferred to one with Integer. This is why list.remove(1) deletes the place 1 and not the number 1.

equals also checks the type. Long.valueOf(1).equals(1) is false, because the 1 becomes an Integer. In the same way, a map with Long keys finds nothing with get(1), and the compiler does not report it, since get accepts any object.

The cache makes == true for small numbers. Tests with small ids pass, production with large ids fails.

Speed: each new box is an object. Summing up in a Long variable over many rounds is several times slower than with long. The JIT compiler can sometimes remove boxes, but this is not reliable. A list of a million Integer needs about four to five times as much memory as an int array, and the values are scattered.

Wrappers are not changeable. A counter as an Integer in a map creates a new object for each step, and between reading and writing, another thread can get in between.

A synchronized block on a boxed value is an error: because of the cache, completely different parts of the program share the same object as a lock.

## CODE Production example
Counting with many threads at the same time. It is better than get, plus 1 and put on a map: no step is lost, there is no unboxing of null, and not every increment creates a new box. The result goes out as an ordinary map that nobody can change.
```java
final class RentalCounter {
    private final ConcurrentMap<Long, LongAdder> byStation = new ConcurrentHashMap<>();

    void started(long stationId) {
        byStation.computeIfAbsent(stationId, id -> new LongAdder()).increment();
    }

    long count(long stationId) {
        LongAdder counter = byStation.get(stationId);     // the parameter is long, so the key is a Long
        return counter == null ? 0 : counter.sum();
    }

    Map<Long, Long> snapshot() {
        return byStation.entrySet().stream().collect(
                Collectors.toUnmodifiableMap(Map.Entry::getKey, e -> e.getValue().sum()));
    }
}
```

## TABLE This or that
| Aspect | List of Integer | int array | IntStream |
| Boxes | One per element | None | None |
| null possible | Yes | No | No |
| Comfort | High | Low | High for calculations |
| Choose when | Normal amounts | Very many numbers | Calculating over numbers |

## TEXT Level 4: Architect
For most services, boxing does not matter. A database query costs more than a hundred thousand boxes. It becomes relevant with large amounts of numbers in memory, in inner loops and with strict limits on pauses. A profiler that shows allocations is the judge, not the feeling.

What always matters is the question of null. In classes for interfaces and databases, a wrapper says: may be missing. A primitive type says: is always there. Choose deliberately, because a primitive field turns a missing value silently into 0, and nobody can distinguish this from a real 0.

With Project Valhalla, OpenJDK has been working for years on objects without identity, so that boxes become cheaper. Code that never uses == or locks on wrappers is prepared for this.

## TEXT A design decision
A service calculates averages over 50 million measured values and needs 3 gigabytes for a list of Double. Option one: more memory. Option two: a double array. Option three: do not hold the values at all but process them as a stream.

The team chooses option three, because only sum and number are needed for the average: memory use becomes negligible. If the median were needed, all values would have to be available, and option two with 400 megabytes would be right. Option one would have solved the problem until the next increase.

## LIST Common mistakes
- int n = map.get(key) without checking. NullPointerException in a line without a visible dot. getOrDefault.
- Comparing Long with ==. Works in the test, fails with large ids. equals.
- Looking for an int in a map with Long keys. Always null. Write 1L.
- Long sum in a loop. Many superfluous objects. long sum.
- remove with an int in a list of Integer. Deletes the position. remove(Integer.valueOf(x)).

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is autoboxing? | Automatic packing, valueOf, intValue |
| Working | Which errors arise from it? | null, == with wrappers, speed |
| Advanced | Why does a ternary operator throw an exception? | Type becomes int, unboxing of null |
| Architect | When does boxing matter for speed? | Many numbers, inner loops, measured |

## LIST Remember
- The compiler writes valueOf and intValue for you.
- Unboxing null throws an exception.
- Two wrappers: equals, never ==.
- Long and Integer are never equal.
- Calculate with primitive types.
- A wrapper field says: may be missing.

# Questions

## THEORY HARD
Given `void f(long x)`, `void f(Integer x)` and `void f(int... x)`: which one does `f(5)` call, and why?
ANSWER: It calls `f(long)`. The compiler searches in three rounds. In the first, it allows only widening without boxing: `int` to `long` fits, and the search ends. Only if nothing had been found would boxing be allowed in the second round, and then `f(Integer)` would be chosen. Methods with a variable number of arguments come last.
WHY: The order was chosen for compatibility: programs from before Java 5 should not suddenly call other methods after boxing was introduced. For one's own interfaces, it follows: do not overload methods that differ only in primitive type and wrapper.

## THEORY MEDIUM
In a JPA entity or a class for JSON, when should a field be `int`, and when `Integer`?
ANSWER: `Integer` if the value can be missing, and `int` if it is always there. With JSON, `int` turns a missing field into 0 without an error in many configurations, and nobody can tell it from a real 0. In an entity, reading `NULL` into a primitive field leads to an exception with Hibernate. For generated ids, `Long` is usual, because `null` means "not saved yet". Inside the program, I check at the border and then continue with primitive types.
WHY: The choice is a statement about the data and not about speed. It should match the rules of the database, that is, `NOT NULL`, and the check of the input, such as `@NotNull`, which only works on a wrapper.

## MULTIPLE_CHOICE MEDIUM
`List<Integer> list = new ArrayList<>(List.of(10, 20, 30)); list.remove(1);` What is in the list afterwards?
OPTIONS:
( ) `[10, 20, 30]`, because the number 1 does not occur
( ) Nothing, because an `IndexOutOfBoundsException` is thrown
(*) `[10, 30]`, because position 1 is deleted
( ) `[20, 30]`, because counting starts at 1
ANSWER: `remove(int index)` fits without boxing and is therefore preferred to `remove(Object o)`. The element at position 1, the 20, is deleted.
WHY: To delete the number 20, one writes `list.remove(Integer.valueOf(20))`. With a `Set<Integer>`, `remove(20)` deletes the value, because there is no method with a position there; this makes the difference even easier to overlook.

## MULTIPLE_CHOICE HARD
`Integer limit = null; Integer result = true ? limit : 0;` What happens?
OPTIONS:
( ) `result` is `null`, because the first branch is chosen
( ) `result` is 0, because `null` is replaced by the default value of `int`
( ) The code does not compile, because the two branches have different types
(*) A `NullPointerException`, because `limit` is unboxed
ANSWER: One branch is `Integer` and the other `int`, so the whole expression has the type `int`. The chosen branch is therefore unboxed, and with `null` this fails. That the target is an `Integer` does not play a role.
WHY: `true ? limit : Integer.valueOf(0)` works, because then both branches are `Integer`. A normal `if` avoids the trap completely.

## CODE_OUTPUT HARD
What does this program print?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<Long, String> names = new HashMap<>();
        names.put(1L, "Mitte");
        System.out.println(names.get(1) + " " + names.get(1L));

        Long a = 1000L;
        Long b = 1000L;
        System.out.println(a.equals(1000) + " " + (a == 1000) + " " + a.equals(b) + " " + (a <= b && a >= b));

        Set<Short> set = new HashSet<>();
        for (short i = 0; i < 5; i++) {
            set.add(i);
            set.remove(i - 1);
        }
        System.out.println(set.size());
    }
}
```
ANSWER: It prints `null Mitte`, `false true true true` and `5`. `get(1)` looks for an `Integer`, and it is never equal to a `Long`. `a.equals(1000)` fails for the same reason, whereas `a == 1000` takes the value out and compares numbers. In the loop, `i - 1` is an `int` and becomes an `Integer`, so no `Short` is ever removed.
WHY: `get`, `remove` and `contains` accept `Object`, so the compiler is silent. Development environments and Error Prone report such calls.

## CODING MEDIUM
Write a method that calculates the average rental time from a `List<Integer>` that can contain `null`. An empty result should be recognisable as such.
ANSWER: First remove the missing values, then switch to an `IntStream`, so that calculating takes place without boxes. The average comes as an `OptionalDouble`, which is empty if there was no value.
WHY: Filtering must come before `mapToInt`, because unboxing `null` throws an exception. Returning 0 for "no values" would be wrong: a reader would take it for a real average. Summing in `long` is safe here, because `average` does this internally.
EXAMPLE:
```java
static OptionalDouble averageMinutes(List<Integer> minutes) {
    return minutes.stream()
            .filter(Objects::nonNull)
            .mapToInt(Integer::intValue)
            .average();
}
```

## SCENARIO MEDIUM
A login check compares `user.getTenantId() == request.getTenantId()`. Both are `Long`. In the test everything works, in production many customers are refused. What is going on, and how do you prevent it in future?
ANSWER: Two wrappers are compared by their arrows. For values from -128 to 127, `valueOf` returns shared objects, so the comparison is true by chance. The test uses tenants 1 and 2, production has ids above 127. The correction is `Objects.equals(a, b)`, which also handles `null`, or primitive `long` fields if the value is always present. For the future: a static check such as SpotBugs or Error Prone that reports `==` between wrappers, as an error in the pipeline; test data with realistic large ids; and a search through the code for further places. A type `TenantId` as a record would prevent this and mix-ups with other ids as well.
WHY: At least the error went in the safe direction here: people were refused. With `!=` in a check such as "refuse if different", it would also be refused; but in a condition such as "if not the same, treat as new", data could have been duplicated.
