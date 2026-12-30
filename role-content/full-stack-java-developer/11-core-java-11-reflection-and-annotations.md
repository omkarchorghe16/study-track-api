# Topic: Core Java

# Subtopic: Reflection and annotations

# Lesson

## TEXT Big picture
How does Spring know which class is a controller, and JUnit which method is a test? They look at your classes while the program is running. Annotations are the notes you stick on the code, and reflection is the ability to read these notes and to use classes, methods and fields without knowing them when compiling. Together they are the foundation of nearly all Java frameworks. You will seldom write this yourself, but whoever understands it no longer regards Spring as magic and finds errors more quickly.

## TEXT Level 1: Basics
Think of a warehouse with parcels. On some there is a sticker: "fragile", "cool". The sticker itself does nothing. Only when an employee reads it and acts accordingly does it have an effect.

The annotation is the sticker. The framework is the employee. Reflection is the employee's eyes. If nobody reads the sticker, nothing happens, no matter how nicely it is written. Our example: a marker for fields that should not appear in the log.

## TABLE Key terms
| Term | Meaning | Small example |
| Annotation | Note on the code | @Test |
| Reflection | Inspect and use classes at runtime | type.getDeclaredMethods() |
| Class object | Description of a class | Bike.class |
| Retention | How long the note is kept | RUNTIME |
| Target | Where it may be stuck | METHOD, FIELD |
| Proxy | Stand-in that is put in front | @Transactional |

## STEPS Level 2: Working knowledge
How a framework works with your class:
1. It searches for classes with a certain annotation, for example @Service.
2. It looks at the constructor and determines which parameters are needed.
3. It creates the object by reflection.
4. It looks for annotations on methods, such as @Transactional or @Scheduled.
5. If necessary, it creates a proxy that carries out something before and after the call.

What you do with this knowledge:
6. If an annotation has no effect, ask: who reads it, and does the call pass by there?
7. Write an annotation of your own only if the same thing is needed in many places.
8. Do not use reflection for things an interface can do.

## DIAGRAM From the sticker to the effect
Your method -> @Transactional : is marked
Framework at the start -> @Transactional : reads by reflection
Framework at the start -> Proxy : creates
Caller -> Proxy : calls
Proxy -> Your method : opens the transaction, forwards
Your method -> Proxy : back: commit

## TEXT Level 3: Advanced
Reflection has three costs. Safety: names are texts, and a renamed method is only noticed at runtime. Speed: a call is slower than a normal one, though since the newer implementation with method handles the difference is small; searching is expensive, so frameworks store what they have found. Protection: private is bypassed, which ties you to the inside of foreign classes. Since Java 17, the internal classes of the JDK are closed to this.

The most frequent riddle with Spring: a method with @Transactional is called from within the same class and has no effect. The call goes directly to this and not through the proxy.

Two ways of using annotations: at runtime by reflection, as Spring and Hibernate do, or while compiling with an annotation processor, as MapStruct and Dagger do. The second finds errors earlier, starts faster and fits native compilation, for which reflection has to be registered.

## CODE Production example
Hiding secret fields in the log. The annotation says what is meant directly at the field, and one method works for all records. It is better than an own toString in each class, which one forgets for a new field.
```java
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT})
@interface Secret {}

record Login(String user, @Secret String password) {}

static String forLog(Record value) {
    StringJoiner text = new StringJoiner(", ", value.getClass().getSimpleName() + "[", "]");
    for (RecordComponent part : value.getClass().getRecordComponents()) {
        if (part.isAnnotationPresent(Secret.class)) {
            text.add(part.getName() + "=***");
            continue;
        }
        try {
            Method accessor = part.getAccessor();
            accessor.setAccessible(true);
            text.add(part.getName() + "=" + accessor.invoke(value));
        } catch (ReflectiveOperationException e) {
            text.add(part.getName() + "=?");               // logging must never fail
        }
    }
    return text.toString();
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do I read and call classes at runtime? | Reflection API |
| How do I write my own annotation? | Custom annotations |

## TEXT Level 4: Architect
Annotations move behaviour out of the visible code. This is pleasant for things that are the same everywhere, such as transactions and metrics. For rules of the business it is dangerous: nobody finds the discount hidden behind @ApplyDiscount.

Each annotation of your own is a small language that all have to learn. Three are practical, thirty are a framework that nobody maintains.

If quick starts or native programs matter, prefer libraries that work while compiling.

## TEXT A design decision
Every change by employees should be recorded. Option one: call audit.record(...) in each method. Option two: an annotation @Audited with an aspect. Option three: triggers in the database.

The team chooses option two for the 40 simple methods: a new method without the marker is found by a test that looks at all of them. For the five delicate operations with special content, it uses option one, because there the text must be exact. Option three would not know which employee it was.

## LIST Common mistakes
- Expecting an annotation to do something by itself. Nobody reads it. Find the reader.
- Calling a method with a proxy from the same class. No effect. Another class.
- Reflection instead of an interface. Errors only at runtime. Interface.
- Business rules in annotations. Hidden. Normal code.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is an annotation? | A note that somebody has to read |
| Working | How does Spring find your classes? | Search, reflection, annotations |
| Advanced | Why does @Transactional not work with a call within the class? | Proxy is bypassed |
| Architect | Runtime or compile time? | Start time, errors, native |

## LIST Remember
- The sticker does nothing, the reader does.
- Reflection is a tool for frameworks.
- Names as text break silently.
- Proxies only work from outside.
- Few annotations of your own.

# Subtopic: Reflection and annotations › Reflection API

# Lesson

## TEXT Big picture
With reflection, a program can look at itself: which methods does this class have, which fields, which constructor? And it can use them, although their names were unknown when compiling. So a library can turn any class into JSON without its author knowing your classes. The price is the loss of what makes Java strong: the compiler no longer checks anything. Therefore reflection belongs in frameworks, tests and tools, and hardly ever in the code of the business.

## TEXT Level 1: Basics
Think of an unknown machine with a manual. Normally, you know the machine and press the right button. With reflection, you read in the manual at runtime which buttons there are, and press the one called "start".

If the button is called something else in the next version, you only notice it when pressing. The manual is the Class object. Our example: a tool that prints all values of any object.

## TABLE Key terms
| Term | Meaning | Small example |
| Class | Description of a type | Bike.class, x.getClass() |
| getMethods | Public ones, inherited too | Interface to the outside |
| getDeclaredMethods | All of this class only | Private ones too |
| setAccessible | Switch off the check | For private |
| invoke | Call | method.invoke(object, args) |
| InvocationTargetException | The method itself has failed | getCause() |
| MethodHandle | Quicker, typed alternative | lookup.findVirtual |

## CODE First example
Finding a method by its name, calling it, and creating an object by its constructor.
```java
record Bike(String code, int battery) {
    boolean needsCharging() {
        return battery < 20;
    }
}

Class<Bike> type = Bike.class;
Constructor<Bike> constructor = type.getDeclaredConstructor(String.class, int.class);
constructor.setAccessible(true);
Bike bike = constructor.newInstance("B-7", 12);

Method check = type.getDeclaredMethod("needsCharging");
check.setAccessible(true);
System.out.println(check.invoke(bike));                          // true
System.out.println(type.getRecordComponents().length);           // 2
System.out.println(type.getSimpleName() + " " + type.isRecord()); // Bike true
```

## STEPS Level 2: Working knowledge
Working with it properly:
1. First ask: would an interface, a Map of functions or a ServiceLoader be enough? Usually yes.
2. Get the Class object: Type.class, object.getClass() or Class.forName(name).
3. getMethods for the public ones including inherited, getDeclaredMethods for all of the class itself.
4. For private members setAccessible(true), if the module permits it.
5. Unpack InvocationTargetException: the real error is in getCause.
6. Search once and store the Method object.
7. Never let names come from outside without a list of permitted ones.
8. Cover it with a test, since the compiler no longer helps.

## DIAGRAM Calling a method by reflection
Class object -> getDeclaredMethod(name) : search
getDeclaredMethod(name) -> NoSuchMethodException : missing
getDeclaredMethod(name) -> Method object : found, store
Method object -> invoke(object, args) : call
invoke(object, args) -> Result as Object : success
invoke(object, args) -> InvocationTargetException : method failed

## TEXT Level 3: Advanced
Parameter types must be exact when searching. getMethod("add", Integer.class) does not find add(int): int.class and Integer.class are different. When calling, on the other hand, boxes are opened automatically.

Generic type arguments of declarations are readable, through getGenericReturnType and similar. Those of objects are not.

Names of parameters are only stored when compiling with -parameters. Spring needs this for names in @RequestParam; otherwise arg0 comes.

Modules set limits: setAccessible fails with an InaccessibleObjectException if the package is not opened. For the JDK, --add-opens is a makeshift for old libraries.

Final fields: for normal classes, a final instance field can still be changed after setAccessible, for records not. Newer versions of Java warn about it and will restrict it. Do not build on it.

Dynamic proxies: Proxy.newProxyInstance creates an object at runtime that implements interfaces and passes each call to one method. Spring Data repositories without an implementation work like this. For classes without an interface, Spring generates a subclass, which is why final methods are not intercepted there.

MethodHandle checks the rights once when searching. It is better suited for very frequent calls, above all if it is stored in a static final field.

For native programs with GraalVM, everything reached by reflection has to be registered. What the analysis does not see is missing in the result.

## CODE Production example
Measuring the duration of each call through an interface, without changing the implementation. One proxy serves all interfaces. The important detail is unpacking the exception: otherwise, the caller would receive a strange wrapped error instead of the original.
```java
interface Clocked {
    void took(String method, long nanos);
}

@SuppressWarnings("unchecked")
static <T> T measured(Class<T> type, T target, Clocked clocked) {
    if (!type.isInterface()) {
        throw new IllegalArgumentException(type.getName() + " is not an interface");
    }
    InvocationHandler handler = (proxy, method, args) -> {
        long start = System.nanoTime();
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();                       // the original, not the wrapper
        } finally {
            clocked.took(method.getName(), System.nanoTime() - start);
        }
    };
    return (T) java.lang.reflect.Proxy.newProxyInstance(
            type.getClassLoader(), new Class<?>[] {type}, handler);
}
```

## TABLE This or that
| Need | Reflection | Better alternative |
| Choose an implementation | Class.forName(name) | Map of name to Supplier |
| Find plugins | Search the classpath | ServiceLoader |
| Copy between types | Copy fields by name | MapStruct, by hand |
| Test private methods | setAccessible | Test through the public one |
| Choose when | Framework, unknown types | Types are known |

## TEXT Level 4: Architect
Reflection makes connections invisible. The search "who uses this method?" finds nothing, and somebody deletes it. If you use it, mark the affected places, for example with an annotation, and test them.

A security rule: never let a class or method name be determined by a request. This has led to serious holes, because any class on the classpath can then be created.

Watch the trend: frameworks are moving work from runtime to compile time. Those who avoid reflection of their own profit from this without any effort.

## TEXT A design decision
Exports should be possible as CSV for 15 types. Option one: one method per type. Option two: reflection over all fields. Option three: a list of columns per type, each with a name and a function.

The team chooses option three: Column.of("Start", Rental::start). The compiler checks everything, the order and headings are deliberate, and a renamed field does not change the file. With option two, a new internal field would have appeared in the export of customers without anyone noticing.

## LIST Common mistakes
- Reporting InvocationTargetException. The real cause is hidden. getCause.
- getMethod for private ones. NoSuchMethodException. getDeclaredMethod.
- Searching for the method on each call. Slow. Store it.
- Names from the request. Security hole. List of permitted ones.
- Reflection into the JDK. Closed since Java 17. Official interfaces.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is reflection for? | Frameworks, unknown types |
| Working | getMethods or getDeclaredMethods? | Public and inherited, all of its own |
| Advanced | How does a dynamic proxy work? | Interface, InvocationHandler |
| Architect | What are the risks? | No checking, security, native, invisible |

## LIST Remember
- The compiler no longer helps.
- Interface before reflection.
- Unpack the cause.
- Search once, store.
- Never names from outside.

# Questions

## THEORY MEDIUM
What disadvantages does reflection have, and what do you use instead if you need to choose between several implementations?
ANSWER: The compiler does not check names and types, so errors appear only at runtime. Renaming in the development environment misses these places, and "find usages" shows nothing. Calls and above all searching are slower, private parts are bypassed, and native compilation needs additional configuration. To choose an implementation, a `Map<String, Supplier<PriceRule>>` with entries such as `"STUDENT", StudentRule::new` is enough; in Spring, one has all beans of an interface injected as a map. For plugins from other JAR files there is `ServiceLoader`.
WHY: Reflection is justified if the types really are unknown when writing the code, as with a JSON library or a test framework. In a normal application, they are nearly always known.

## THEORY HARD
How does Spring Data create an object for a repository interface for which nobody has written an implementation?
ANSWER: With a dynamic proxy. `Proxy.newProxyInstance` creates a class at runtime that implements the interface. Every call lands in an `InvocationHandler` with the method and the parameters. There it is decided: does it belong to the basic methods such as `findById`, then it is passed on to a general implementation; does it have an `@Query`, then this query is run; or is the query derived from the name, `findByCityAndActive`. The derivation takes place once at the start, not at each call.
WHY: This is why Spring reports a typing error in the method name already when starting. The compiler cannot notice it, since for it the name is just a name.

## MULTIPLE_CHOICE MEDIUM
A class has `private void reset()` and inherits `public void close()`. What does `getDeclaredMethods()` return?
OPTIONS:
(*) `reset`, but not `close`
( ) `close`, but not `reset`
( ) both `reset` and `close`
( ) neither of them without `setAccessible(true)`
ANSWER: `getDeclaredMethods` returns everything the class itself declares, private ones too, but nothing inherited. `getMethods` returns the public ones, including inherited.
WHY: If you need all of them, you must go up class by class with `getSuperclass()`. `setAccessible` is only needed for calling, not for finding.

## CODE_OUTPUT HARD
What does this program print?
```java
import java.lang.reflect.*;

public class Main {
    static class Meter {
        private int count = 3;
        void add(int n) { count += n; }
        void fail() { throw new IllegalStateException("broken"); }
    }

    public static void main(String[] args) throws Exception {
        Meter meter = new Meter();
        Method add = Meter.class.getDeclaredMethod("add", int.class);
        System.out.println(add.invoke(meter, 4));
        System.out.println(meter.count);
        try {
            Meter.class.getDeclaredMethod("fail").invoke(meter);
        } catch (InvocationTargetException e) {
            System.out.println(e.getMessage() + " " + e.getCause().getMessage());
        }
        try {
            Meter.class.getDeclaredMethod("add", Integer.class);
        } catch (NoSuchMethodException e) {
            System.out.println("not found");
        }
    }
}
```
ANSWER: It prints `null`, `7`, `null broken` and `not found`. A `void` method returns `null` with `invoke`. The wrapper has no message of its own, the real one is in the cause. When searching, `int.class` and `Integer.class` are different types.
WHY: Whoever writes only `e.getMessage()` into the log sees "null". This is a frequent reason for useless error messages in home-made frameworks.

## CODING MEDIUM
Write a method that compares two records of the same type and returns the names of the components in which they differ. It should be usable for any record, for example for a change log.
ANSWER: `getRecordComponents` delivers the components in the declared order. The accessor method of each is called for both objects and compared with `Objects.equals`. Different types are refused.
WHY: Records are especially suitable for reflection, since their form is officially readable, without guessing at `get...` names. Arrays as components would be compared by identity; for them one would need `Objects.deepEquals`.
EXAMPLE:
```java
static <R extends Record> List<String> differences(R before, R after) {
    if (before.getClass() != after.getClass()) {
        throw new IllegalArgumentException("different record types");
    }
    List<String> changed = new ArrayList<>();
    for (RecordComponent part : before.getClass().getRecordComponents()) {
        try {
            Method accessor = part.getAccessor();
            accessor.setAccessible(true);
            if (!Objects.equals(accessor.invoke(before), accessor.invoke(after))) {
                changed.add(part.getName());
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot read " + part.getName(), e);
        }
    }
    return changed;
}
```

# Subtopic: Reflection and annotations › Custom annotations

# Lesson

## TEXT Big picture
An annotation of your own is a note with a fixed form: a name, permitted places and perhaps some values. It states something about the code without doing anything itself. Somebody has to read it: a framework at runtime, a tool while compiling, or a test. Good annotations of your own replace repeated technical code by one word, such as @Audited or @RequiresRole. Bad ones hide what the program does. The craft lies in telling the two apart.

## TEXT Level 1: Basics
Think of labels for clothes: "wash at 30 degrees". The label does not wash. But whoever does the washing reads it and sets the machine.

A label has fields: temperature, dryer yes or no. If nothing is stated, a usual value applies. In the same way, an annotation has elements with default values. Our example: @RateLimit(perMinute = 10) on a method.

## TABLE Key terms
| Term | Meaning | Small example |
| @interface | Defines an annotation | @interface RateLimit |
| Element | Value of the annotation | int perMinute() default 60 |
| @Retention | Kept until when | SOURCE, CLASS, RUNTIME |
| @Target | Where permitted | METHOD |
| @Inherited | Subclasses take over a class annotation | Only for classes |
| @Repeatable | Several times at one place | @Schedule twice |
| Composed annotation | Bundles others | @RestController |

## CODE First example
Define, use, read. With only one element called value, the name can be left out.
```java
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface RateLimit {
    int value() default 60;
}

class Api {
    @RateLimit(10)
    public void unlock() {}

    @RateLimit
    public void search() {}

    public void about() {}
}

static void demo() throws NoSuchMethodException {
    for (String name : List.of("unlock", "search", "about")) {
        RateLimit limit = Api.class.getMethod(name).getAnnotation(RateLimit.class);
        System.out.println(name + " " + (limit == null ? "unlimited" : limit.value()));
    }
}
// unlock 10, search 60, about unlimited
```

## STEPS Level 2: Working knowledge
From the idea to the annotation:
1. Is the same technical code needed in many places? If only in two, call a method.
2. Choose a name that says what applies, not how it is done.
3. Set @Retention. For reading at runtime, it must be RUNTIME. The default, CLASS, is not enough.
4. Restrict @Target as narrowly as possible.
5. Few elements, with sensible default values. Permitted types: primitive, String, Class, enum, annotation, and arrays of these.
6. Write the reader: an aspect, an interceptor, a test or a processor.
7. Check at the start whether the values make sense, not only at the first call.
8. Test that the marker really has an effect.

## DIAGRAM Three times of reading
Source text -> Compiler : SOURCE ends here
Source text -> Annotation processor : creates code
Compiler -> Class file : CLASS ends here
Class file -> JVM : RUNTIME remains
JVM -> Framework : reads by reflection
Framework -> Behaviour : acts

## TEXT Level 3: Advanced
Retention decides who can read. SOURCE: only the compiler and processors, for example @Override. CLASS: in the class file, for tools that analyse bytecode. RUNTIME: also by reflection.

Inheritance is narrower than expected. @Inherited only applies to annotations on classes and only for superclasses, not for interfaces. Annotations on methods are never inherited: if a subclass overrides a method, the marker is gone. Spring therefore searches with its own tools also in superclasses, interfaces and in annotations on annotations.

Composed annotations: @RestController itself carries @Controller and @ResponseBody. Java knows nothing of this combination, only Spring evaluates it. In this way you can bundle three Spring annotations into one of your own.

Values must be known when compiling. No method calls, no null, no objects. For "not specified", take an empty text or a value of its own.

getAnnotation returns a proxy object. Its equals compares the values.

Annotation processors run while compiling, may create new files but not change existing ones. Lombok goes beyond this and intervenes in the compiler, which is why it sometimes causes trouble with new Java versions.

For validation, there is a finished mechanism: @Constraint with a ConstraintValidator from Jakarta Validation. Use it rather than writing your own reader.

TYPE_USE permits annotations on types, such as List<@NonNull String>. Tools like NullAway use this.

## CODE Production example
Checking permissions with a marker. The check fails safely: a method without a marker is refused and not permitted. That is better than the reverse, where a forgotten annotation would open a door.
```java
enum Role { CUSTOMER, STAFF, ADMIN }

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface AllowedFor {
    Role[] value();
}

final class AccessCheck {
    private final Map<Method, Set<Role>> known = new ConcurrentHashMap<>();

    void require(Method method, Role role) {
        Set<Role> allowed = known.computeIfAbsent(method, AccessCheck::read);
        if (!allowed.contains(role)) {
            throw new SecurityException(role + " may not call " + method.getName());
        }
    }

    private static Set<Role> read(Method method) {
        AllowedFor marker = method.getAnnotation(AllowedFor.class);
        return marker == null ? Set.of() : Set.copyOf(Arrays.asList(marker.value()));
    }

    /** For a test: methods of an interface to the outside that nobody has marked. */
    static List<String> unmarked(Class<?> api) {
        return Arrays.stream(api.getDeclaredMethods())
                .filter(m -> Modifier.isPublic(m.getModifiers()) && !m.isSynthetic())
                .filter(m -> !m.isAnnotationPresent(AllowedFor.class))
                .map(Method::getName).sorted().toList();
    }
}
```

## TABLE This or that
| Means | Suitable for | Unsuitable for |
| Annotation | The same technical rule in many places | Business process |
| Interface | Ability with methods | Only extra information |
| Configuration | Changes without a new version | Fixed properties of the code |
| Method call | Few places, visible | Forty times the same |
| Choose when | Declaring is clearer than calling | The order matters |

## TEXT Level 4: Architect
Annotations are an interface for your colleagues. They need a description, an owner and tests, like any library. Particularly important: what happens if it is missing, or stands in the wrong place?

Use them to secure rules: a test with ArchUnit can demand that every public method of a controller carries a permission. So a convention becomes something that is checked.

Beware of stacks: six annotations on one method work in an order that nobody sees. Is the transaction opened before or after the repetition? If this matters, write it out as code.

## TEXT A design decision
Calls to partners should be repeated in case of errors. Option one: @Retryable from a library. Option two: an annotation of your own with an aspect. Option three: a helper method retry(() -> ...).

The team chooses option one for simple calls, since it is documented and tested. For payment, where the repetition must be coordinated with the transaction and a key against duplicates, it chooses option three, because the order can be seen in the code there. Option two would be a copy of something that exists.

## LIST Common mistakes
- Forgetting RUNTIME. The reader finds nothing. Set @Retention.
- Expecting inheritance on methods. The marker is gone when overriding. Mark again, or search upwards.
- Permitting by default if the marker is missing. Security hole. Refuse by default.
- Annotation with ten elements. Configuration in disguise. Fewer, or a class.
- No test of the effect. Works by assumption only. A test with a real call.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you define an annotation? | @interface, elements, default |
| Working | What does @Retention mean? | SOURCE, CLASS, RUNTIME |
| Advanced | Are annotations inherited? | Only classes with @Inherited, methods never |
| Architect | When is an annotation wrong? | Business rules, order matters |

## LIST Remember
- RUNTIME, or nobody sees it.
- Restrict the target.
- Without a reader, no effect.
- Methods do not inherit markers.
- Refuse if the marker is missing.
- Use existing ones before writing your own.

# Questions

## THEORY MEDIUM
Explain the three values of `RetentionPolicy` with an example each.
ANSWER: `SOURCE`: the annotation is dropped when compiling. Example: `@Override`, which only the compiler checks, or markers for annotation processors such as those of Lombok. `CLASS`: it is in the class file but not readable by reflection; this is the default and is used by tools that analyse bytecode. `RUNTIME`: it can be read by reflection while the program is running. Example: `@Transactional`, `@Test`, `@Entity`.
WHY: The most frequent mistake with annotations of your own is the missing `@Retention(RUNTIME)`. There is no error message; `getAnnotation` simply returns `null`.

## THEORY HARD
A base class has a method with your annotation `@Audited`. A subclass overrides the method without the annotation. Is the call recorded? What possibilities are there?
ANSWER: With simple reflection, no. Annotations on methods are not inherited, and `@Inherited` only applies to classes. `method.getAnnotation(...)` on the overriding method returns `null`. Possibilities: repeat the annotation on the overriding method; have the reader search upwards through superclasses and interfaces, as Spring does with `AnnotatedElementUtils.findMergedAnnotation`; or set the annotation on the class, with `@Inherited`. I would additionally write a test that finds overriding methods without the marker.
WHY: For security markers this is dangerous: overriding a method would silently remove the protection. That is why a check should refuse if the marker is missing.

## MULTIPLE_CHOICE MEDIUM
Which element is permitted in an annotation?
OPTIONS:
( ) `LocalDate since();`
( ) `List<String> tags();`
(*) `Class<?> handler() default Void.class;`
( ) `String name() default null;`
ANSWER: Permitted are primitive types, `String`, `Class`, enums, other annotations and arrays of these. The default value must be a constant and not `null`.
WHY: Instead of a list, one takes `String[]`, instead of a date a text that the reader checks at the start. For "not specified", an empty text or a type such as `Void.class` serves.

## CODING MEDIUM
Write an annotation `@MaxLength(int)` for text components of records and a method that returns all violations as readable messages.
ANSWER: The annotation needs `RUNTIME` and the target `RECORD_COMPONENT`. The method goes through the components, reads the value by the accessor and compares the length. `null` is not regarded as too long; whether a value is required is a rule of its own.
WHY: In a real project, one takes `@Size` from Jakarta Validation, which also covers nested objects, translations and integration in Spring. Separate rules for "required" and "too long" can be combined better.
EXAMPLE:
```java
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.RECORD_COMPONENT)
@interface MaxLength {
    int value();
}

static List<String> violations(Record value) throws ReflectiveOperationException {
    List<String> messages = new ArrayList<>();
    for (RecordComponent part : value.getClass().getRecordComponents()) {
        MaxLength limit = part.getAnnotation(MaxLength.class);
        if (limit == null) {
            continue;
        }
        Method accessor = part.getAccessor();
        accessor.setAccessible(true);
        if (accessor.invoke(value) instanceof String text && text.length() > limit.value()) {
            messages.add(part.getName() + " has " + text.length()
                    + " characters, allowed are " + limit.value());
        }
    }
    return messages;
}
```

## SCENARIO HARD
Your annotation `@Audited` is evaluated by a Spring aspect. A tester reports: the direct call by the controller is recorded, the nightly job in the same service class is not, although it calls the same method. What is the reason, and what do you suggest?
ANSWER: Spring puts a proxy in front of the bean. The controller calls the proxy, which records and then forwards. The job is in the same class and calls the method directly on `this`; the proxy is bypassed. The same thing applies to `@Transactional` and `@Async`. The cleanest solution is to separate: the job moves to a class of its own and gets the service injected, so its call passes through the proxy. This is also better for the structure, since scheduling and business are two tasks. Makeshifts would be injecting the bean into itself or weaving with AspectJ. Then I write a test with a Spring context that checks both ways, since a pure unit test does not create a proxy and would never notice the gap. Finally I search for further calls within the class to methods with such markers.
WHY: Other reasons for a missing effect are private or final methods and objects created with `new`. The question is always the same: does the call pass by the one who reads the marker?
