# Topic: Spring Framework and Spring Boot

# Subtopic: Aspect-oriented programming

# Lesson

## TEXT Big picture
Some tasks belong to no single class: measuring time, writing an audit entry, checking a permission, opening a transaction. Without help, the same ten lines stand at the start and end of hundreds of methods, and somebody forgets them in one. Aspect-oriented programming (AOP) moves such a task into one class of its own, the aspect, together with a rule that says where it applies. Spring itself works this way: @Transactional, @Async, @Cacheable and method security are all built on it. Whoever understands AOP therefore also understands why these annotations sometimes have no effect.

## TEXT Level 1: Basics
Think of the reception desk of an office building. Every visitor passes it on the way in and on the way out. The desk writes down the name and the time, and can turn somebody away. The people in the offices do their work and know nothing of it.

The office is your bean, the desk is a proxy: an object that Spring puts in front of your bean. The list of who must be registered is the pointcut, and what the desk does is the advice.

Our example: the service of the bike rental. We want to know how long each method takes, and later who did what, without touching the business code.

## TABLE Key terms
| Term | Meaning | Small example |
| Aspect | Class with a task that applies in many places | TimingAspect |
| Join point | A place where something can be added; in Spring always a method call | rent("bike 7") |
| Pointcut | Rule that selects join points | execution(* demo.RentalService.*(..)) |
| Advice | The code that runs there | @Before, @Around |
| Target | Your own object behind the proxy | RentalService |
| Proxy | Object in front that runs the advice | RentalService$$SpringCGLIB$$0 |

## CODE First example
The dependency is spring-boot-starter-aspectj (called spring-boot-starter-aop before version 4). @Aspect marks the class and @Component makes it a bean; without the second, nothing happens. proceed() calls the real method, and its result must be returned.
```java
@Service
class RentalService {
    String rent(String bike) {
        return "rented " + bike;
    }
}

@Aspect
@Component
class TimingAspect {
    @Around("execution(* demo.RentalService.*(..))")
    Object measure(ProceedingJoinPoint call) throws Throwable {
        long start = System.nanoTime();
        try {
            return call.proceed();
        } finally {
            long micros = (System.nanoTime() - start) / 1_000;
            System.out.println(call.getSignature().getName() + " took " + micros + " µs");
        }
    }
}

// service.rent("bike 7") prints, for example: rent took 57 µs
// service.getClass().getSimpleName() is RentalService$$SpringCGLIB$$0
```

## STEPS Level 2: Working knowledge
From the idea to a working aspect:
1. Choose the weakest advice that is enough. @Before runs ahead of the method and can stop it with an exception.
2. @AfterReturning sees the result, @AfterThrowing sees the exception, and @After runs in both cases, like finally.
3. @Around encloses the call. Only it can change arguments, replace the result, repeat the call or leave it out.
4. Choose the pointcut. execution(...) selects by the signature, within(...) by the class or package, bean(...) by the bean name.
5. Most readable is @annotation(...): it selects methods that carry an annotation of yours. The code then shows that something happens.
6. Combine rules with &&, || and !, and give them a name with @Pointcut if they are used several times.
7. If several aspects apply to one method, set the order with @Order. The smaller number is further outside: it begins first and ends last.
8. Write a test that calls the bean through the Spring context. With new RentalService() there is no proxy and no advice.

## DIAGRAM The way of a call
Controller -> Proxy : calls rent
Proxy -> Audit aspect : order 1
Audit aspect -> Transaction : proceed
Transaction -> RentalService : proceed
RentalService -> Transaction : result or exception
Transaction -> Audit aspect : after commit
Audit aspect -> Proxy : after the entry
Proxy -> Controller : result

## TEXT Level 3: Advanced
When a bean is created, a BeanPostProcessor checks all pointcuts against its class. If one matches, the container receives a proxy instead of the object. There are two kinds. CGLIB creates a subclass at runtime. A JDK proxy only implements the interfaces of the class. Spring Boot uses CGLIB by default, so you can also inject by the class.

All limits follow from this picture:

A call within the same object, such as this.check(), does not go through the proxy. No advice runs, and there is no message about it. The clean remedy is to move the method into another bean.

Private methods cannot be overridden by a subclass, so they are never advised. A final class cannot have a subclass: the start fails. A final method is worse, because the start succeeds. The call then runs on the proxy object itself. Its constructor was normally never executed, so all injected fields are null there.

A too wide pointcut, for example execution(* *(..)), tries to put a proxy in front of nearly everything, including beans of libraries. The start becomes slower or fails. Always limit it to your own package or an annotation.

Without @Order, the order of two aspects is not defined. It may be right on your computer and different after a change. This matters above all for transactions, whose advice by default has the lowest precedence, that is, it lies innermost. An aspect of yours without @Order has the same value.

The cost of the proxy itself is tiny compared with a database query. What costs time is the code in the advice: writing to a remote system there delays every call.

If you really need private methods, constructors or calls within an object, there is full AspectJ. It changes the bytecode when compiling or loading. This is powerful but makes the build and the search for errors harder, and it is rarely worth it.

## CODE Production example
Now the audit entry. The annotation makes it visible in the code and carries a stable name, so renaming a method does not change the log. Errors are recorded and passed on unchanged. If writing the entry fails, the rental still succeeds, and the entry is at least in the log. The order is fixed: outside the transaction, so "ok" is only written after the commit.
```java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@interface Audited { String value(); }

record AuditEvent(String action, String outcome, Duration took) {}

interface AuditLog { void write(AuditEvent event); }

@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 100)
class AuditAspect {
    private static final System.Logger LOG = System.getLogger("audit");
    private final AuditLog auditLog;

    AuditAspect(AuditLog auditLog) { this.auditLog = auditLog; }

    @Around("@annotation(audited)")
    Object audit(ProceedingJoinPoint call, Audited audited) throws Throwable {
        long start = System.nanoTime();
        String outcome = "ok";
        try {
            return call.proceed();
        } catch (Throwable error) {
            outcome = error.getClass().getSimpleName();
            throw error;
        } finally {
            write(new AuditEvent(audited.value(), outcome,
                    Duration.ofNanos(System.nanoTime() - start)));
        }
    }

    private void write(AuditEvent event) {
        try {
            auditLog.write(event);
        } catch (RuntimeException error) {
            LOG.log(System.Logger.Level.ERROR, "Audit entry lost: " + event, error);
        }
    }
}

// In the service: @Audited("bike.rent") void rent(...)
```

## TABLE This or that
| Way | Applies to | Choose when |
| Spring AOP | Calls to beans from outside | A technical task applies to many methods |
| Servlet filter | Every HTTP request | It is about the request, before Spring MVC |
| HandlerInterceptor | Requests to controllers | You need to know the controller method |
| Event | One particular occurrence | Others should react to a business event |
| Plain method call | One place | It is needed two or three times |
| Full AspectJ | Also private methods, constructors | Nothing else is sufficient |

## TEXT Level 4: Architect
AOP is good for technical tasks that are the same everywhere: metrics, tracing, audit, permissions, transactions. It is bad for business rules. A discount calculated in an aspect will not be found by anyone who reads the price calculation.

Before writing an aspect, check whether it already exists. For time measurement there are @Timed and @Observed of Micrometer. For repeated attempts, Spring Framework 7 brings @Retryable, and for a limit on simultaneous calls @ConcurrencyLimit, both switched on by @EnableResilientMethods. These are tested and documented.

In a company, a few aspects belong in a common library with one owner. They act in all services at once, and so does a mistake in them. Such a library therefore needs tests, a switch to turn each aspect off and a documented order.

Also think of reliability. An aspect that calls a remote audit service makes each method depend on it. Put a queue in between, or write the entry to the own database.

## DIAGRAM Audit in the system
Browser -> Rental service : rents a bike
Rental service -> Audit aspect : annotated method
Audit aspect -> Audit table : writes entry
Audit table -> Sender : reads new entries
Sender -> Kafka : passes on
Kafka -> Audit service : stores for years

## TEXT A design decision
By law, every change of a rental contract must be recorded, without gaps. Option one: each method calls the audit log itself. Option two: an aspect outside the transaction, as in the example above. Option three: an aspect inside the transaction, which writes to a table of the same database.

Option one will be forgotten in some method. Option two loses entries if writing fails or the process stops right after the commit; this is fine for statistics, not for the law. The team chooses option three: the change and its entry are saved together or not at all. The price is that a failure of the audit table also stops the change, which is exactly what is wanted here.

In addition, a test goes through all changing methods and fails if one has no @Audited. If the database itself had to be protected against changes past the application, the team would choose triggers or change data capture instead.

## LIST Common mistakes
- Call within the same class. The advice is missing without a message. Move the method into another bean.
- @Aspect without @Component. Nothing happens. Make it a bean.
- @Around without returning the result. The caller gets null. Return what proceed() returns.
- Swallowing the exception in the advice. The transaction commits and the caller believes in success. Throw it again.
- Several aspects without @Order. The behaviour changes by chance. State the order and test it.
- Pointcut on names such as get*. Renaming switches the aspect off. Use an annotation.
- Final methods on a bean with a proxy. Fields are null. Remove final; in Kotlin, use the Spring plugin of the compiler.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is AOP for? | Task in many places, aspect, pointcut, advice |
| Working | When do you need @Around? | Change, repeat or skip the call; otherwise a weaker advice |
| Advanced | Why does the annotation have no effect? | Proxy, call within the object, private and final |
| Architect | What does not belong in an aspect? | Business rules, slow remote calls; visibility and order |

## LIST Remember
- An aspect is a pointcut plus advice.
- Spring AOP works with proxies, only for calls to beans from outside.
- this.method() goes past the proxy.
- Only @Around can change, repeat or skip the call.
- The smaller @Order is further outside.
- An annotation of your own is the clearest pointcut.
- Technical tasks yes, business rules no.

# Questions

## THEORY MEDIUM
Your aspect works when a controller calls `RentalService.check()`, but not when `RentalService.rent()` calls the same method. Why, and what do you do?
ANSWER: Spring AOP works with a proxy in front of the bean. The controller holds the proxy, so its call passes the advice. Within `rent()`, `check()` means `this.check()`, and `this` is the real object behind the proxy, so the advice is never reached.
- The best solution is to move `check()` into a bean of its own, which often makes the design clearer as well.
- Injecting the bean into itself with `@Lazy`, or `AopContext.currentProxy()`, also works but ties the business code to the proxy.
- Full AspectJ weaving would catch the call too, at the price of a more complicated build.
WHY: The same cause is behind `@Transactional`, `@Async` and `@Cacheable` having no effect. There is no warning, so a test through the Spring context is the only reliable proof.

## MULTIPLE_CHOICE HARD
A bean has a CGLIB proxy because an aspect matches one of its methods. Another method of the bean is `final` and reads a dependency that was injected through the constructor. What happens when a different bean calls the final method?
OPTIONS:
( ) The start of the application fails, because CGLIB cannot handle final methods
( ) The proxy passes the call on to the target, only without running any advice
(*) The method runs on the proxy object itself, where the field is `null`
( ) Spring falls back to a JDK proxy for this bean, and the method works normally
ANSWER: The proxy is a subclass and cannot override a final method, so it cannot pass the call on either. The code runs on the proxy instance, whose constructor was normally not executed, and the injected field is `null` there.
WHY: The result is a `NullPointerException` in a place that looks impossible. Only a final class makes the start fail. In Kotlin, everything is final by default, which is why its compiler plugin for Spring opens the classes.

## CODE_OUTPUT HARD
What does this program print?
```java
import org.aspectj.lang.*;
import org.aspectj.lang.annotation.*;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;

@EnableAspectJAutoProxy
public class Main {
  static class Shop {
    void rent() { p("rent "); check(); }
    void check() { p("check "); }
  }

  @Aspect @Order(2) static class Second {
    @Before("within(*..Shop)") void before() { p("B "); }
    @After("within(*..Shop)") void after() { p("b "); }
  }

  @Aspect @Order(1) static class First {
    @Around("within(*..Shop)")
    Object around(ProceedingJoinPoint j) throws Throwable {
      p("A ");
      try { return j.proceed(); } finally { p("a\n"); }
    }
  }

  static void p(String s) { System.out.print(s); }

  public static void main(String[] args) {
    var shop = new AnnotationConfigApplicationContext(
      Main.class, Shop.class, Second.class, First.class).getBean(Shop.class);
    shop.rent();
    shop.check();
  }
}
```
ANSWER: The first line is `A B rent check b a`, the second `A B check b a`. The aspect with the smaller order lies outside: it begins first and ends last. In the first line, `check()` is called within the object and goes past the proxy, so no letters stand around it. In the second line, the call comes from outside.
WHY: The order in which the classes are registered plays no part, only `@Order` counts. Think of nested boxes: order 1 is the outer one.

## CODING MEDIUM
During maintenance, the application should only allow reading. Write an annotation `@Writes` and an aspect that refuses calls to methods marked with it while a `MaintenanceSwitch` is on.
ANSWER: `@Before` is enough, because an exception in it prevents the call; `@Around` is not needed. The pointcut selects by the annotation, so the code of the service shows which methods are affected. The annotation needs `RetentionPolicy.RUNTIME`, otherwise Spring does not see it at runtime.
WHY: An `AtomicBoolean` makes the change visible to all threads at once, but only in this one instance. With several instances, the switch must be in a common place, such as the database. An exception handler should turn the exception into status 503.
EXAMPLE:
```java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@interface Writes {}

@Component
class MaintenanceSwitch {
    private final AtomicBoolean on = new AtomicBoolean();
    boolean isOn() { return on.get(); }
    void set(boolean value) { on.set(value); }
}

class ReadOnlyException extends RuntimeException {
    ReadOnlyException(String message) { super(message); }
}

@Aspect
@Component
class ReadOnlyAspect {
    private final MaintenanceSwitch maintenance;

    ReadOnlyAspect(MaintenanceSwitch maintenance) { this.maintenance = maintenance; }

    // the full name of the annotation, with its package
    @Before("@annotation(com.example.Writes)")
    void refuseWrites() {
        if (maintenance.isOn()) {
            throw new ReadOnlyException("Maintenance: reading only");
        }
    }
}
```

## SCENARIO HARD
A colleague wrote an aspect that repeats a method up to three times when a version conflict (optimistic locking) occurs. The methods are also `@Transactional`. In production, conflicts still reach the user, and the log never shows a second attempt. What do you check, and how do you solve it?
ANSWER: I suspect the order. The conflict is often only noticed when the changes are written at the commit. If the retry aspect lies inside the transaction, its `proceed()` has already returned by then, so it never sees the exception. Even if it saw it, a repetition would be useless, because the transaction is marked for rollback and the old state is still loaded.
- I check whether the aspect has an `@Order`. Without one, it has the same lowest precedence as the transaction advice, and the order is not defined.
- I put it outside, for example with `@Order(Ordered.LOWEST_PRECEDENCE - 10)`. Each attempt then gets a new transaction and reads fresh data.
- I check whether a caller has already opened a transaction. Then the method joins it, and the repetition must be further out.
- I repeat only this one exception, with a short random pause, and nothing that has effects outside the database, such as sending a mail.
- I prove it with a test in which two threads change the same row.
Better still, I replace the aspect by `@Retryable` of Spring Framework 7 (switched on by `@EnableResilientMethods`), which by default lies outside the transaction.
WHY: The order of aspects is part of the behaviour, not a detail. If conflicts are frequent, repeating only hides the problem; then the design of the data or a pessimistic lock should be considered.
