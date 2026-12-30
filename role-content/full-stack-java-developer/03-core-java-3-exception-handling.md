# Topic: Core Java

# Subtopic: Exception handling

# Lesson

## TEXT Big picture
Things go wrong: a file is missing, a network breaks down, someone enters letters instead of a number. In C, functions reported this by a special return value, such as -1, and whoever forgot to check it calculated on with nonsense. Java separates the normal way from the error way. An exception interrupts the program at the place of the error and looks for someone who can deal with it. If nobody can, the thread ends with a message that names the exact line.

## TEXT Level 1: Basics
Think of a restaurant. The cook notices that the oven is broken. He does not serve raw pizza, but reports it. The waiter could offer salad. If the waiter cannot decide, the report goes to the manager. Each level either solves the problem or passes it on.

An exception is this report. It contains what happened and where. Our example: ending a rental, where payment can fail.

## TABLE Key terms
| Term | Meaning | Small example |
| throw | Report an error | throw new IllegalStateException(...) |
| throws | Note in the signature: this can happen | throws IOException |
| catch | Someone takes care | catch (IOException e) |
| finally | Is done in any case | Give back a lock |
| Stack trace | Way of the calls up to the error | at Rental.end(Rental.java:42) |
| Cause | The original error inside another | getCause() |

## STEPS Level 2: Working knowledge
Dealing with errors in daily work:
1. Check inputs at the beginning, and throw at once with a clear message.
2. Catch only what you can really handle: another way, another attempt, a sensible answer.
3. Let everything else pass on.
4. If you translate an error into your own type, pass on the original as the cause.
5. Close resources with try-with-resources.
6. Handle what is left at one place at the edge: write it to the log once, and give the user an understandable answer.
7. Test the error ways as well as the normal one.

## DIAGRAM The way of an error
Provider -> Payment adapter : timeout
Payment adapter -> PaymentException : translates, with cause
PaymentException -> Rental service : passes through
Rental service -> Error handler : passes through
Error handler -> Log : once, with trace
Error handler -> App : understandable answer

## TEXT Level 3: Advanced
Creating an exception is expensive compared to a normal call, because the way of all calls is recorded. With rare errors this does not matter. As a normal way out of a loop, it is unsuitable.

After an exception, the state matters. If a method fails halfway, half of the changes may already have been made. Good methods check first and change afterwards, so that the object is as before if there is an error.

If a thread in a pool throws an exception, nobody sees it unless someone asks the Future. Many lost errors have disappeared in this way.

InterruptedException is a special case: it is a request to stop. Whoever catches it must either pass it on or set the mark again with Thread.currentThread().interrupt().

Error, such as OutOfMemoryError, is not meant for catching in normal code.

## CODE Production example
Check, act, translate. The caller learns in the language of the business what is wrong, and the original error remains visible for the search. Nothing is changed before the payment has succeeded.
```java
static class PaymentFailedException extends RuntimeException {
    PaymentFailedException(long rentalId, Throwable cause) {
        super("payment for rental " + rentalId + " failed", cause);
    }
}

interface PaymentGateway {
    String charge(long cents) throws IOException;
}

static String finish(long rentalId, long cents, PaymentGateway gateway) {
    if (cents < 0) {
        throw new IllegalArgumentException("cents must not be negative: " + cents);
    }
    try {
        return gateway.charge(cents);
    } catch (IOException e) {
        throw new PaymentFailedException(rentalId, e);
    }
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| In which order do the blocks run? | try, catch, finally |
| Must I declare or catch this? | Checked vs unchecked exceptions |
| When do I write my own class? | Custom exceptions |
| How do I close files and connections safely? | try-with-resources |

## TEXT Level 4: Architect
Decide on one strategy for the whole system. Which kinds of errors exist: wrong input, conflict, temporarily not available, a bug? Each kind has one reaction: tell the user, try again, wake someone. If each team decides anew, users see "Error 500" for a typing mistake.

At the border to the outside, details must disappear. A stack trace in an answer helps attackers. Give an error code and an id, by which your support finds the entry in the log.

Not everything that goes wrong is an exception. "Card refused" is a normal result of paying. As a return value, for example a sealed type, the caller cannot overlook it.

## TEXT A design decision
When a bike is not available, the service has to report it. Option one: return null. Option two: throw an exception. Option three: a result type with the variants started and refused.

The team chooses option three for starting, because refusal is part of everyday life there and each caller must react. For a rental number that does not exist, it takes an exception, as this only happens with an error in the program or a manipulated request. Option one would have led to a NullPointerException somewhere else.

## LIST Common mistakes
- An empty catch block. The error disappears for ever. At least pass it on.
- Catching Exception everywhere. Bugs are hidden. Only special types.
- Writing to the log and throwing. Five entries for one error. One of the two.
- Forgetting the cause. The trace ends too early. Pass e on.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is an exception good for? | Separate error way, stack trace |
| Working | Where do you catch? | Where one can handle it, and at the edge |
| Advanced | What happens to errors in a thread pool? | They are in the Future; nobody sees them |
| Architect | How do you design errors for a system? | Kinds, reactions, no details outside |

## LIST Remember
- Report early, handle late.
- Catch only what you can handle.
- Never swallow anything.
- The cause belongs to it.
- Expected refusals are results.

# Subtopic: Exception handling › try, catch, finally

# Lesson

## TEXT Big picture
These three blocks are the basic tool for errors. In try stands what could fail. In catch stands what is done then. In finally stands what must happen in any case, such as giving back a lock. Before, the cleaning up had to be repeated at each exit of a function, and one was always forgotten. The order in which the blocks run is simple in the normal case, but has a few corners that are gladly asked in interviews.

## TEXT Level 1: Basics
Think of cooking with a gas stove. You try a recipe: try. If it burns, you open the window and order pizza: catch. In any case, whether it worked or not, you turn off the gas at the end: finally.

There can be several catch blocks for different mishaps. Only the first one that fits runs. Our example: reading the number of a station from a text.

## TABLE Key terms
| Term | Meaning | Small example |
| try | Block that is watched | Reading, sending |
| catch | Reaction to one kind | catch (NumberFormatException e) |
| Multi-catch | Same reaction to several kinds | IOException or TimeoutException |
| finally | Runs at every exit | unlock() |
| Rethrow | Throw the same one again | throw e; |
| Unwinding | Leaving methods until someone catches | From end() to main() |

## CODE First example
The text is converted. If it is not a number, a default value applies. The last line runs in both cases.
```java
static int stationNumber(String text) {
    try {
        return Integer.parseInt(text.strip());
    } catch (NumberFormatException e) {
        System.out.println("not a number: " + text);
        return -1;
    } finally {
        System.out.println("checked");      // also runs after return
    }
}
```

## STEPS Level 2: Working knowledge
What happens step by step:
1. The try block runs from the top. If nothing goes wrong, all catch blocks are skipped.
2. At an exception, the rest of the try block is skipped.
3. Java compares the catch blocks from top to bottom and takes the first that fits. So special ones come before general ones.
4. If none fits, finally runs, and the exception goes on to the caller.
5. finally always runs: after success, after catch, after return, after break.
6. Keep the try block small, so that it is clear what can fail.
7. Combine equal reactions with a vertical line between the types.
8. In finally, only clean up. No return, no new errors.

## DIAGRAM Ways through the blocks
try -> finally : no error
try -> Fitting catch? : error
Fitting catch? -> catch : yes
Fitting catch? -> finally : no
catch -> finally : done or new error
finally -> After the block : handled
finally -> Caller : not handled

## TEXT Level 3: Advanced
A return in finally overrides everything: the return value of try and even an exception that is on its way. The error disappears without a trace. The compiler can warn about it, but allows it.

With return x in the try block, the value is calculated and set aside before finally runs. If finally changes the variable x afterwards, this does not matter for primitive values. If x points to an object, and finally changes this object, the caller sees the change.

If finally itself throws an exception, it replaces the original. In the log, you see "connection could not be closed" and not why everything failed. try-with-resources solves this better.

The most important rule for locks: lock before try, unlock in finally. If lock stands inside the try block and fails, unlock is called for a lock that one does not hold.

finally does not run if the JVM ends, for example through System.exit, a crash or kill -9, or if the try block never ends.

If you catch an exception and throw it again, Java is precise since version 7: with catch (Exception e) { throw e; }, the compiler knows which types can really come from the try block, and the signature may be narrower.

Try blocks cost practically nothing as long as nothing is thrown. The compiler puts a table beside the code, which is only looked at in case of an error.

## CODE Production example
An attempt is repeated only for errors that can pass by themselves. It is better than catch (Exception e) around everything: wrong input is reported at once, a request to stop is respected, and the last error keeps the earlier ones, so that nothing is lost.
```java
static <T> T withRetry(Callable<T> action, int attempts, Duration pause) throws Exception {
    if (attempts < 1) {
        throw new IllegalArgumentException("attempts must be at least 1");
    }
    IOException last = null;
    for (int i = 1; i <= attempts; i++) {
        try {
            return action.call();
        } catch (IOException e) {                    // may pass by itself
            if (last != null) {
                e.addSuppressed(last);               // keep the earlier errors
            }
            last = e;
        }
        if (i < attempts) {
            try {
                Thread.sleep(pause.toMillis());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();  // someone wants us to stop
                last.addSuppressed(e);
                throw last;
            }
        }
    }
    throw last;
}
```

## TABLE This or that
| Aspect | try and finally | try-with-resources | Return value for errors |
| Closing | By hand | Automatic, right order | Not affected |
| Error while closing | Replaces the first one | Is attached | None |
| Good for | Locks, resetting values | Files, connections | Expected refusals |
| Choose when | No AutoCloseable exists | Whenever possible | The caller must react |

## TEXT Level 4: Architect
In a clean application, there are astonishingly few catch blocks: at the borders to foreign systems, where errors are translated, and at the outer edge, where they are answered. If there are hundreds in between, usually errors are being hidden.

Look at them in reviews. Questions to ask: What does the user see now? Does anyone notice it? Is the state still right? A catch that only writes to the log and continues claims that everything is fine.

At the edge, there should be a last safety net, for example an @ExceptionHandler, and for own threads an UncaughtExceptionHandler. It is not meant for repairing but for making visible.

## TEXT A design decision
When sending the receipt by email, the mail server is sometimes not reachable. Option one: let the error pass on, so the rental cannot be ended. Option two: catch it, write to the log, continue. Option three: put the email into a table and send it later.

The team chooses option three. Ending must not depend on a mail server, but the receipt is promised to the customer. Option two would lose it silently. For a mere advertising message, option two would be enough.

## LIST Common mistakes
- return in finally. It swallows errors. Only clean up there.
- The general type first. The compiler reports special ones after it as unreachable. Reverse the order.
- lock inside the try block. Unlocking without holding. Lock before it.
- A try block over 80 lines. Nobody knows what fails. Make it smaller.
- Swallowing InterruptedException. The program does not stop. Set the mark again.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | When does finally run? | Always, exceptions such as System.exit |
| Working | In which order do catch blocks stand? | Special before general |
| Advanced | What does return in finally do? | Overrides value and exception |
| Architect | How many catch blocks does an application need? | Few: at borders and at the edge |

## LIST Remember
- The first fitting catch wins.
- finally at every exit.
- No return in finally.
- Lock before try, unlock in finally.
- Small try blocks.
- Pass on requests to stop.

# Subtopic: Exception handling › Checked vs unchecked exceptions

# Lesson

## TEXT Big picture
Java knows two kinds of exceptions. Checked ones must be caught or declared in the signature, otherwise the program does not compile. Unchecked ones may occur anywhere without anyone mentioning them. The idea behind checked exceptions: errors that can also happen in a correct program, such as a broken network, should not be forgotten. Java is nearly alone with this; C#, Kotlin and Scala decided against it. The dispute about it has lasted for 25 years, and a position of your own is expected in interviews.

## TEXT Level 1: Basics
Think of a parcel service. For some risks you must sign: "contents fragile". Without a signature, the parcel is not accepted. These are checked exceptions: you must confirm that you know about it.

Other mishaps come from mistakes: you wrote the wrong address. No form asks about this beforehand, you should just write correctly. These are unchecked exceptions. Our example: reading tariffs from a file.

## TABLE Key terms
| Term | Meaning | Small example |
| Throwable | Parent of everything that can be thrown | Exception, Error |
| Checked | Exception, but not RuntimeException | IOException, SQLException |
| Unchecked | RuntimeException and Error | NullPointerException |
| Error | Serious problem of the JVM | OutOfMemoryError |
| Declare | Pass on responsibility | throws IOException |
| Wrap | Pack into another type | UncheckedIOException |

## CODE First example
The compiler demands something for the first method, nothing for the second. The caller of readTariffs must decide what to do.
```java
static List<String> readTariffs(Path file) throws IOException {   // checked
    return Files.readAllLines(file);
}

static int freeMinutes(String line) {
    return Integer.parseInt(line);          // NumberFormatException: unchecked, no word about it
}

static List<String> tariffsOrDefault(Path file) {
    try {
        return readTariffs(file);
    } catch (NoSuchFileException e) {
        return List.of("standard;30");      // a sensible reaction
    } catch (IOException e) {
        throw new UncheckedIOException("cannot read " + file, e);
    }
}
```

## STEPS Level 2: Working knowledge
Deciding which kind to use:
1. Is it a mistake in the program, such as a wrong argument? Unchecked: IllegalArgumentException, IllegalStateException.
2. Can it happen in a correct program, and can the direct caller do something sensible? Checked is possible.
3. Can the caller do nothing but pass it on? Unchecked.
4. Is it an expected result, such as "not available"? No exception at all, but a return value.
5. Do not declare throws Exception. It says nothing and forces everybody to follow.
6. If you wrap a checked one, always pass on the cause.
7. Document unchecked exceptions that a caller should know, in the comment.

## DIAGRAM The family of exceptions
Throwable -> Error : JVM problems
Throwable -> Exception : for programs
Exception -> IOException : checked
Exception -> SQLException : checked
Exception -> RuntimeException : unchecked from here
RuntimeException -> IllegalArgumentException : wrong use
RuntimeException -> NullPointerException : bug

## TEXT Level 3: Advanced
Only the compiler knows the difference. For the JVM, all are the same. With a generic trick, a checked exception can be thrown without declaring it; Lombok calls this SneakyThrows. This is possible, but surprises callers, since they cannot even catch it: the compiler says that it never occurs.

Lambdas and checked exceptions do not go together. The interface Function declares none, so a call such as Files.readString within map does not compile. Ways out: a loop, a method that wraps, or an own interface with throws.

Checked exceptions are part of the signature. If a method deep inside gets a new one, all methods above it must be changed. Through an interface it shows details: a method findCustomer that declares SQLException reveals the database.

When overriding, a method may declare fewer checked exceptions, but no additional ones.

Transactions in Spring have a surprising default: with unchecked exceptions they are rolled back, with checked ones they are committed. Whoever throws a checked exception in the middle of a transaction must set rollbackFor.

A static block may not throw any checked exceptions. Wrap them.

catch (Exception e) also catches all unchecked ones, that is, also bugs. If you catch a checked one that cannot occur in the try block, the compiler reports an error; for Exception and Throwable it does not.

## CODE Production example
Checked exceptions within a stream, without hiding them. It is better than a try block in the lambda that swallows the error: the original type arrives at the caller again. The outer method remains honest in its signature.
```java
static Map<String, Long> linesPerFile(List<Path> files) throws IOException {
    try {
        return files.stream().collect(Collectors.toMap(
                file -> file.getFileName().toString(),
                file -> {
                    try (Stream<String> lines = Files.lines(file)) {
                        return lines.count();
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);       // only for the way through the stream
                    }
                }));
    } catch (UncheckedIOException e) {
        throw e.getCause();                                      // the IOException again
    }
}
```

## TABLE This or that
| Aspect | Checked | Unchecked | Result type |
| Compiler reminds | Yes | No | Yes, by its type |
| Signature | Grows | Stays | Says everything |
| Lambdas | Cumbersome | Simple | Simple |
| Good for | External failures, direct reaction possible | Bugs, passing on | Expected refusals |
| Choose when | Library near files, network | Most business applications | The caller must always react |

## TEXT Level 4: Architect
Most business applications today use unchecked exceptions, with one handler at the edge. Spring translates SQLException into its own unchecked family for this reason: hardly anyone can react sensibly to a broken connection three levels deeper.

In a library with a wide audience, the choice is weightier. A checked exception says clearly: this can happen. But it burdens each user. A new one in a later version breaks their code.

What matters more than the kind is the statement: can one try again? Is it the caller's fault? Put this into the type or a field, then a central place can decide correctly.

## TEXT A design decision
An own library for reading battery values is used by six teams. Option one: declare IOException. Option two: an unchecked SensorException. Option three: Optional for "no value".

The team chooses option two, with a method isTemporary, and describes it in the documentation. Callers use streams a great deal and cannot do more than try again. Option three would hide why there is no value. If the library read only files and each caller had an alternative, option one would be right.

## LIST Common mistakes
- throws Exception everywhere. It says nothing. Special types or unchecked.
- Wrapping without a cause. The search ends at the wrong place. Pass e on.
- An empty catch only so that it compiles. The error is lost. Wrap and throw.
- Checked exceptions in a Spring transaction. It is committed. rollbackFor.
- Catching Error. The JVM is no longer healthy. Let it end.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Give two examples of each kind | IOException, SQLException; NPE, IllegalArgument |
| Working | When do you use which? | Can the caller react? Bug or failure? |
| Advanced | How do you handle checked ones in lambdas? | Wrap, unwrap again, own interface |
| Architect | Why do many frameworks use only unchecked ones? | No sensible reaction, signatures, layers |

## LIST Remember
- Checked: catch or declare.
- RuntimeException and Error are unchecked.
- Bugs are unchecked.
- Never without a cause.
- Only the compiler knows the difference.
- Expected refusals are return values.

# Questions

## THEORY MEDIUM
A method throws `IOException`. You call it inside `stream().map(...)`, and it does not compile. Why, and which ways out are there?
ANSWER: `map` expects a `Function`, whose method `apply` declares no checked exceptions, so the lambda may not throw any. Ways out: catch it in the lambda and wrap it in an `UncheckedIOException`, best in a small method with a name; use a normal loop, where the exception passes through; or return a result object per element if errors of single elements should not stop the rest. I would never swallow the error in the lambda and return `null`.
WHY: `UncheckedIOException` exists in the JDK for exactly this purpose. Methods such as `Files.lines` use it themselves, because errors only occur there when reading in the stream.

## THEORY HARD
Many modern frameworks use only unchecked exceptions. What speaks for checked exceptions nevertheless, and what against them?
ANSWER: For them: the compiler ensures that nobody overlooks an expected failure, and the signature documents it. This is useful where the direct caller can do something, for example choose another file. Against them: in layered applications, usually only the outer edge can react; all layers in between must pass on or wrap the exception. They reveal details of the implementation, make changes to interfaces harder, and do not fit with lambdas. In practice this often leads to empty `catch` blocks, that is, the opposite of what was intended. My rule: unchecked as the default, checked only with a realistic reaction close by, and expected results as a return value.
WHY: Good answers name both sides. A sealed result type combines the advantages: the compiler reminds you, but the signature stays stable, and it works in streams.

## MULTIPLE_CHOICE MEDIUM
Which of these exceptions must be caught or declared?
OPTIONS:
( ) `ArrayIndexOutOfBoundsException`, because it can occur at every array access
( ) `OutOfMemoryError`, because it is especially serious
(*) `InterruptedException`, because it is not a `RuntimeException`
( ) `NumberFormatException`, because inputs come from outside
ANSWER: Checked are all subclasses of `Exception` that do not come from `RuntimeException`. `InterruptedException` is one of them. `Error` and its subclasses are unchecked.
WHY: Neither the severity nor the frequency decides, only the position in the family tree.

## MULTIPLE_CHOICE HARD
A Spring method with `@Transactional` saves a rental and then throws an `IOException` that it declares. What happens to the rental with the default settings?
OPTIONS:
( ) It is not saved, because every exception rolls back
(*) It is saved, because checked exceptions do not roll back
( ) It is saved only if the caller catches the exception
( ) The start of the application fails, because checked exceptions are forbidden there
ANSWER: By default, Spring rolls back only for `RuntimeException` and `Error`. With checked exceptions, it commits. `@Transactional(rollbackFor = Exception.class)` changes this.
WHY: The rule comes from the older EJB standard: checked exceptions were regarded as a result of the business. Hardly anyone expects it, and so half-finished data arises. Many teams solve it by using only unchecked ones.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.io.*;

public class Main {
    static void load(String name) throws IOException {
        if (name.isEmpty()) throw new IllegalArgumentException("empty");
        throw new FileNotFoundException(name);
    }

    static String tryLoad(String name) {
        try {
            load(name);
            return "ok";
        } catch (FileNotFoundException e) {
            return "missing " + e.getMessage();
        } catch (IOException e) {
            return "io";
        }
    }

    public static void main(String[] args) {
        System.out.println(tryLoad("a.txt"));
        try {
            System.out.println(tryLoad(""));
        } catch (RuntimeException e) {
            System.out.println(e.getClass().getSimpleName());
        }
    }
}
```
ANSWER: It prints `missing a.txt` and `IllegalArgumentException`. `FileNotFoundException` is a subclass of `IOException` and stands first, so it fits. The `IllegalArgumentException` fits none of the two blocks and passes through `tryLoad`, although no signature mentions it.
WHY: If one swapped the two `catch` blocks, the program would not compile, since the special one would never be reached.

## CODING MEDIUM
Write a functional interface that allows checked exceptions, and a method that turns it into a normal `Function`. The original cause must be preserved, and unchecked exceptions must pass through unchanged.
ANSWER: The own interface declares `throws Exception`. The converting method calls it and distinguishes: `RuntimeException` goes on as it is, everything else is wrapped with its cause.
WHY: Without the first `catch`, an `IllegalArgumentException` would be wrapped needlessly, and callers who expect it would no longer catch it. Interruption is treated separately, because the mark is otherwise lost.
EXAMPLE:
```java
@FunctionalInterface
interface ThrowingFunction<T, R> {
    R apply(T value) throws Exception;

    static <T, R> Function<T, R> unchecked(ThrowingFunction<T, R> function) {
        return value -> {
            try {
                return function.apply(value);
            } catch (RuntimeException e) {
                throw e;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted", e);
            } catch (Exception e) {
                throw new IllegalStateException("failed for " + value, e);
            }
        };
    }
}
```

## SCENARIO MEDIUM
In a project, nearly all of 400 methods declare `throws Exception`. Nobody knows any more what can really happen. How do you clean this up?
ANSWER: I begin at the bottom, where the errors arise: files, database, calls to others. There I translate them into a few own unchecked types, for example `NotFound`, `Conflict`, `TemporarilyUnavailable`, always with the cause. At the outer edge I set up one place that turns them into answers and writes to the log. Then the declarations can disappear from the bottom to the top; the compiler shows which methods really still throw something checked. While doing so, I look at each `catch (Exception e)`: does it handle something or hide something? I do this per module and with tests for the error cases. A static check then forbids `throws Exception` in new code, except in tests and in a few general helpers.
WHY: One should not simply delete everything at once: some callers perhaps rely on catching a certain error. The order from the bottom to the top makes each step small and checkable.

# Subtopic: Exception handling › Custom exceptions

# Lesson

## TEXT Big picture
Java brings many exceptions, and usually one of them fits. An own class is worthwhile when the type itself carries information: someone should be able to react exactly to this case, or additional data belongs to it. "Payment refused" is a different case from "network gone", even if both arise during payment. Without own types, callers would have to search the text of the message, and that breaks with the first corrected typing mistake.

## TEXT Level 1: Basics
Think of warning signs. A general "Attention!" makes you careful but does not help. "Slippery floor" or "high voltage" tells you what to do. But if there were 200 different signs, nobody would look any more.

An own exception is such a specific sign. Our example: a bike rental with bikes that are not available, and with refused payments.

## TABLE Key terms
| Term | Meaning | Small example |
| extends RuntimeException | Own unchecked class | BikeUnavailableException |
| Message | Text for developers | bike B-17 is defective |
| Cause | Original error | The IOException |
| Field | Data for the reaction | bikeCode, retryAfter |
| Base class | Common parent of own errors | RentalException |
| Error code | Stable name for outside | BIKE_UNAVAILABLE |

## CODE First example
A small class with a telling name. It carries the code of the bike as a field, so nobody has to read it from the text.
```java
class BikeUnavailableException extends RuntimeException {
    private final String bikeCode;

    BikeUnavailableException(String bikeCode, String reason) {
        super("bike " + bikeCode + " is not available: " + reason);
        this.bikeCode = bikeCode;
    }

    String bikeCode() {
        return bikeCode;
    }
}
```

## STEPS Level 2: Working knowledge
Before you create a class, and how you write it:
1. Check whether one from the JDK is enough: IllegalArgumentException, IllegalStateException, NoSuchElementException, UnsupportedOperationException.
2. Ask: will someone react differently to exactly this type? If not, do without it.
3. Name it after the problem in the business and let it end in Exception.
4. Decide between checked and unchecked; usually unchecked.
5. Offer a constructor with a cause if you translate other errors.
6. Add data as final fields.
7. Write a message with the values that one needs for the search, but without secrets.
8. Keep the number small. Five good types are better than fifty.

## DIAGRAM From the error to the answer
BikeUnavailableException -> RentalException : is a
PaymentRefusedException -> RentalException : is a
RentalException -> Error handler : caught at the edge
Error handler -> Status 409 : bike not available
Error handler -> Status 402 : payment refused
Error handler -> Log : message, cause, id

## TEXT Level 3: Advanced
Translating between layers is the most common use. The adapter for payments catches HttpTimeoutException and throws PaymentUnavailableException. So the core does not know anything about HTTP. The cause must go along, or the search ends at the border.

But do not translate at each level. If three layers wrap, the trace has three times "Caused by" without new information.

Recording the stack trace is the expensive part. For exceptions that occur very often and whose place is irrelevant, it can be switched off by the protected constructor with four parameters: message, cause, suppression, writable trace. This is a special case; first ask whether a return value would not be better.

Exceptions can be serialized. If one is sent to another process and the class is missing there, the receiver only gets a ClassNotFoundException. Therefore, send error codes over the network and not Java objects.

Fields must be able to be serialized, too, or be marked with transient. The compiler flag -Xlint reports a missing serialVersionUID.

The text of the message is meant for developers. Do not show it to users: it is not translated and may reveal internal things. The code or type decides what the user reads.

An exception that is stored in a static constant and thrown again and again has the wrong trace and collects suppressed exceptions. Avoid it.

## CODE Production example
A small closed family with a statement for the outer edge. It is better than many loose classes: the handler needs no list of all types, the compiler knows that the family is closed, and whether another attempt is worthwhile stands in the type.
```java
abstract sealed class RentalException extends RuntimeException {
    private final String code;

    private RentalException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    String code() {
        return code;                       // stable, for apps and support
    }

    boolean canRetry() {
        return false;
    }

    static final class BikeUnavailable extends RentalException {
        BikeUnavailable(String bike) {
            super("BIKE_UNAVAILABLE", "bike " + bike + " is not available", null);
        }
    }

    static final class PaymentRefused extends RentalException {
        PaymentRefused(long rentalId, String reason) {
            super("PAYMENT_REFUSED", "rental " + rentalId + ": " + reason, null);
        }
    }

    static final class PaymentUnreachable extends RentalException {
        PaymentUnreachable(long rentalId, Throwable cause) {
            super("PAYMENT_UNREACHABLE", "rental " + rentalId + ": no answer", cause);
        }

        @Override
        boolean canRetry() {
            return true;
        }
    }
}
```

## TABLE This or that
| Aspect | From the JDK | Own exception | Result type |
| Effort | None | Small | Small |
| Can be distinguished | Roughly | Exactly | Exactly, compiler checks |
| Data | Only text | Fields | Fields |
| Choose when | Wrong use, bugs | Special reaction elsewhere | Direct caller decides |

## TEXT Level 4: Architect
Errors belong to the interface. If your service returns the code BIKE_UNAVAILABLE, apps rely on it, and you may no longer rename it. Keep a list of codes with meaning and the recommended reaction. For HTTP there is a standard format, Problem Details, RFC 9457.

A base class per module lets others catch everything from this module without knowing the details. A base class for the whole company, on the other hand, ties all projects to one library.

Measure the number per code. If BIKE_UNAVAILABLE rises from 2 to 20 percent, this is not an error in the program, but a hint for the operation: too few bikes, or wrong data.

## TEXT A design decision
The payment provider returns 60 different error codes. Option one: 60 exception classes. Option two: one PaymentException with the code as text. Option three: three classes by reaction: refused, not reachable, configured wrongly.

The team chooses option three, and keeps the original code as a field. The program needs only three reactions: tell the customer, try again, alert someone. Option one would be work without use, and with option two each caller would compare texts.

## LIST Common mistakes
- One class per error message. Nobody distinguishes them. Order them by reaction.
- Forgetting the cause. The real reason is gone. A constructor with a cause.
- Reading the text of the message in the code. It breaks at any change. Fields or a code.
- Showing the message to users. Internal things get out. Translate at the edge.
- Overriding getMessage. Tools show something surprising. Create the text in the constructor.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you write your own exception? | extends, super(message, cause) |
| Working | When is it worthwhile? | Someone reacts differently, data |
| Advanced | What is expensive about an exception? | Recording the trace; can be switched off |
| Architect | How do errors get to the outside? | Stable codes, no details, standard format |

## LIST Remember
- First look in the JDK.
- A type for each reaction.
- Always take the cause along.
- Data into fields, not only into the text.
- Codes are part of the interface.
- Few, well-named types.

# Subtopic: Exception handling › try-with-resources

# Lesson

## TEXT Big picture
Files, connections and network sockets belong to the operating system, and there is only a limited number of them. If a program does not give them back, it works for hours and then stops with "too many open files". The garbage collector does not help reliably here, because it looks at memory and not at files. Before Java 7, one wrote finally blocks that were longer than the actual work, and often wrong. try-with-resources lets the compiler write them.

## TEXT Level 1: Basics
Think of a library with a self-closing door. You open it, go in, take your book, and it closes behind you, no matter whether you walk out calmly or run because of a fire alarm.

What stands in the round brackets behind try is such a door. Our example: reading a file with rentals.

## TABLE Key terms
| Term | Meaning | Small example |
| Resource | Must be given back | File, connection |
| AutoCloseable | Interface with the method close | Everything allowed in the brackets |
| Closeable | Its special form for input and output | close throws IOException |
| Leak | Something is never given back | Pool is empty after a day |
| Suppressed exception | Error while closing, attached to the first | getSuppressed() |

## CODE First example
The reader is closed at the end of the block, also if readLine throws an exception. A finally block is not necessary.
```java
static int countRentals(Path file) throws IOException {
    try (BufferedReader reader = Files.newBufferedReader(file)) {
        int count = 0;
        while (reader.readLine() != null) {
            count++;
        }
        return count;
    }
}
```

## STEPS Level 2: Working knowledge
What happens, and how to use it:
1. The resources in the brackets are opened from left to right.
2. The block runs.
3. Resources are closed in reverse order, before catch and finally run.
4. If opening the second one fails, the first is closed nevertheless.
5. If a resource is null, it is simply not closed.
6. Give each resource its own variable. In nested calls, the inner one can remain open.
7. Since Java 9, a final variable that already exists may stand in the brackets.
8. Also close streams from Files.lines, Files.list and Files.walk: they hold open files.
9. Whoever opens, closes. If you got a resource passed in, leave it open.

## DIAGRAM Order of opening and closing
Open connection -> Open statement : then
Open statement -> Open result : then
Open result -> Block : work
Block -> Close result : first
Close result -> Close statement : then
Close statement -> Close connection : last
Close connection -> catch and finally : afterwards

## TEXT Level 3: Advanced
If the block throws an exception and closing throws another, the first is the main one, and the second is attached to it. In the trace it stands under "Suppressed". With finally it was the other way round: the less important error covered the important one. If only closing fails, this exception is thrown normally.

When writing, an error at closing is important: BufferedWriter only writes the last part when closing. If the disk is full, close reports it. So never swallow this exception.

In your own close method, note a few things. It should be callable several times without damage. It should not throw InterruptedException. And it should release everything even if a part fails. For AutoCloseable, you may leave out the throws; then users need no catch.

close is a method like any other and thus suited for more than files: measuring time, setting a value back, releasing a lock. This is elegant as long as the name says what happens.

ExecutorService can be used in the brackets since Java 19: close waits until all tasks are finished. This is practical with virtual threads, but can take long if a task hangs.

With pools, close does not mean end: a connection from HikariCP only goes back to the pool. This is precisely why one must close it.

As a last net there is java.lang.ref.Cleaner. It runs some time after the object has become unreachable, or never. It is good for a warning, not as a plan. The old method finalize is marked for removal.

## CODE Production example
A file is written completely or not at all. It is better than writing directly: a reader never sees a half-finished file, and after an error the old one still exists. The writer is closed before the renaming, so an error from the last writing is noticed in time.
```java
static void writeAtomically(Path target, Iterable<String> lines) throws IOException {
    Path folder = target.toAbsolutePath().getParent();
    Path temporary = Files.createTempFile(folder, "export-", ".tmp");
    try {
        try (BufferedWriter writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            for (String line : lines) {
                writer.write(line);
                writer.write('\n');
            }
        }                                                  // closed here, errors are thrown
        Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING);
    } finally {
        Files.deleteIfExists(temporary);                   // nothing left after success
    }
}
```

## TABLE This or that
| Aspect | try-with-resources | finally by hand | Cleaner |
| When | Immediately at the end of the block | Immediately | Sometime or never |
| Error when closing | Attached | Covers the first | Is lost |
| Effort | Small | Large, prone to errors | Medium |
| Choose when | Always for AutoCloseable | Locks, special cases | Only as a last net |

## TEXT Level 4: Architect
The question "who closes?" is a question of design. A method that returns a Stream or an InputStream passes on a duty, and nobody sees it in the signature. Either write it clearly into the documentation, or reverse it: the method receives a function that works with the resource, and closes itself. This pattern is called execute around, and JdbcTemplate works like this.

Leaks show up only under load and after a time. Measure the connections in use and the open files, and set an alarm for a value that only rises. HikariCP can report with leakDetectionThreshold where a connection was taken that was not returned.

## TEXT A design decision
A service offers an export as a file to other modules. Option one: return an InputStream, the caller closes. Option two: return the complete text. Option three: the caller passes in a function that receives the stream.

The team chooses option three, because two of five callers had forgotten to close. Now it is impossible to forget. For small files, option two would be the simplest. Option one remains right where a framework expects a stream and closes it itself.

## LIST Common mistakes
- Files.lines without a try. The file stays open. Put it into the brackets.
- Closing what someone else opened. The caller finds a closed connection. Whoever opens, closes.
- new BufferedReader(new FileReader(x)) with a problem in between. Own variables, or Files.newBufferedReader.
- Ignoring errors when closing a writer. The end of the file is missing. Pass them on.
- Returning a stream from within the block. It is already closed. Work inside the block.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is it good for? | Automatic closing, also at errors |
| Working | In which order is everything closed? | Reverse; before catch and finally |
| Advanced | What is a suppressed exception? | Error at closing attached to the first |
| Architect | How do you prevent leaks by design? | Function passed in, measuring |

## LIST Remember
- Whoever opens, closes.
- Reverse order.
- Closing comes before catch.
- The first error stays the main one.
- Files.lines also needs closing.
- close should not harm if called twice.

# Questions

## THEORY MEDIUM
What are suppressed exceptions, and which problem do they solve?
ANSWER: If the block of a try-with-resources throws an exception and closing the resource throws another, only one can be passed on. Java takes the one from the block, because it is the actual cause, and attaches the one from closing; it can be read with `getSuppressed()` and appears in the stack trace under "Suppressed". With a `finally` block written by hand, the exception from closing replaced the first one, and the real reason was lost.
WHY: With `addSuppressed`, one can use this oneself, for example when several attempts fail and all errors should be visible.

## THEORY HARD
A method returns `Files.lines(path)`. A colleague puts the call into a try-with-resources inside this method. Why does it break, and how should the interface be designed?
ANSWER: The stream reads lazily, only at the terminal operation. If the method closes it before returning, the caller gets a closed stream and an `UncheckedIOException` or `IllegalStateException`. If it does not close it, the caller has the duty, and the signature does not show this. There are three clean ways: the caller closes, and the documentation says so clearly; the method returns a finished `List`, if the file is small; or it takes a function, `<R> R withLines(Path p, Function<Stream<String>, R> work)`, and closes itself afterwards.
WHY: The third way makes the mistake impossible. The price: the caller cannot keep the stream for later, and that is precisely the purpose.

## MULTIPLE_CHOICE MEDIUM
In which order does this run: `try (A a = new A(); B b = new B()) { work(); } finally { end(); }`?
OPTIONS:
( ) `work`, `end`, then closing `a`, then closing `b`
( ) `work`, closing `a`, closing `b`, then `end`
( ) `work`, `end`, then closing `b`, then closing `a`
(*) `work`, closing `b`, closing `a`, then `end`
ANSWER: Resources are closed in reverse order as soon as the block ends. Only then do `catch` and `finally` run.
WHY: The reverse order makes sense, because the second resource often uses the first: a statement needs its connection. In `catch`, one can no longer use the resources; their variables are not even visible there.

## MULTIPLE_CHOICE HARD
A program writes a file with a `BufferedWriter` in a try-with-resources. The disk becomes full during the last lines. Where does the program notice this most probably?
OPTIONS:
(*) At the automatic closing, because the buffer is written there
( ) At the `write` of the line that no longer fits
( ) Not at all, because errors at closing are always suppressed
( ) At the next start, when the file is read
ANSWER: `write` first only fills the buffer in memory. The rest is written when closing. If the block itself threw no exception, the one from closing is thrown normally.
WHY: An error at closing is attached as suppressed only if there is already another one. Old code with `catch (IOException ignored)` around `close()` lost exactly this error and reported success for a file that was cut off.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
public class Main {
    record Door(String name) implements AutoCloseable {
        Door { System.out.print("+" + name + " "); }
        @Override public void close() {
            System.out.print("-" + name + " ");
            throw new IllegalStateException("stuck " + name);
        }
    }

    public static void main(String[] args) {
        try (Door a = new Door("a"); Door b = new Door("b")) {
            throw new RuntimeException("fire");
        } catch (RuntimeException e) {
            System.out.println(e.getMessage() + " " + e.getSuppressed().length
                    + " " + e.getSuppressed()[0].getMessage());
        }
    }
}
```
ANSWER: It prints `+a +b -b -a fire 2 stuck b`. The doors are opened in order and closed in reverse. Both closings fail, but `fire` remains the main exception, and the two others are attached, first that of `b`.
WHY: Although closing `b` fails, `a` is closed nevertheless. In code written by hand, exactly this is often forgotten.

## CODING MEDIUM
Write a class `Stopwatch` for use in try-with-resources, which reports the elapsed time in milliseconds to a consumer. Closing twice must not report twice.
ANSWER: The constructor notes the start with `System.nanoTime`, and `close` calculates the difference. A field remembers whether it has already been reported. `close` declares no exception, so the user needs no `catch`.
WHY: `nanoTime` and not `currentTimeMillis`, because the clock of the computer can be adjusted meanwhile. The consumer makes the class testable and independent of the log.
EXAMPLE:
```java
final class Stopwatch implements AutoCloseable {
    private final long start = System.nanoTime();
    private final LongConsumer report;
    private boolean closed;

    Stopwatch(LongConsumer report) {
        this.report = Objects.requireNonNull(report);
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            report.accept((System.nanoTime() - start) / 1_000_000);
        }
    }
}
```

## SCENARIO MEDIUM
Every two or three days, a service stops with "Connection is not available, request timed out after 30000ms". After a restart, everything is fine. The database has little to do. How do you find the cause?
ANSWER: It looks like a leak: connections are borrowed from the pool and not returned until none is left. The metric of connections in use should confirm it: it rises in steps and never falls. Then I switch on `leakDetectionThreshold` in HikariCP, for example with 20 seconds; the pool then writes the stack trace of the place where a connection was taken that has not come back for so long. I also search the code for `getConnection()` without a try-with-resources, especially in rare error ways, since the leak only occurs every few days. After the correction, a test with a pool of one connection secures it: calling the error case twice must not hang. An alarm on a rising number of connections in use stays.
WHY: Making the pool larger only extends the time until the failure. An alternative explanation would be very long transactions; then the number would fall again, and the reported places would be slow but closed.
