# Topic: Microservices

# Lesson

## TEXT Big picture
A microservice is a part of an application that runs on its own, owns its data and can be released without asking anybody else. Large companies use this so that many teams can work at the same time without waiting for each other. The price is high: what used to be a method call becomes a call over the network, which can be slow, fail or be answered twice. A transaction over everything no longer exists. This topic shows both sides: how to divide a system, how the parts talk to each other, how data remains correct, how failures are contained, and how to find an error that is spread over eight services. And it shows when it is better to leave it alone.

## TEXT Level 1: Basics
Think of a restaurant. In a small one, a single person cooks, serves and takes the money. This is simple, and there are no misunderstandings. In a large hotel, there are a kitchen, a bar, a reception and a laundry. Each has its own staff, its own store and its own working hours. If the bar closes, the kitchen continues to cook.

But now there are slips of paper, telephones and lost orders. For a snack bar, this organisation would be nonsense. For a hotel with 500 beds, it does not work without it.

## TABLE Key terms
| Term | Meaning | Example |
| Service | Runs and is released alone | Booking |
| Bounded context | Area with its own language | Sales, accounting |
| Gateway | One entrance for clients | Routing, login |
| Event | Something has happened | BookingPaid |
| Saga | Several steps instead of one transaction | Pay, then issue |
| Circuit breaker | Stops calls to a sick service | Fails fast |
| Trace | Way of one request | Over all services |

## CODE First example
The same question twice. Locally it either works or throws. Over the network there is a third case, and the caller has to decide what it means.
```java
import java.util.OptionalInt;
import java.util.concurrent.*;

public class Main {
    static int freeSeatsLocal(int showing) { return 12; }

    /** Empty: unknown, since the other service did not answer in time. */
    static OptionalInt freeSeatsRemote(Callable<Integer> call, long timeoutMillis) {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<Integer> future = executor.submit(call);
            try {
                return OptionalInt.of(future.get(timeoutMillis, TimeUnit.MILLISECONDS));
            } catch (TimeoutException | ExecutionException | InterruptedException e) {
                future.cancel(true);
                return OptionalInt.empty();
            }
        }
    }

    static String text(OptionalInt free) {
        return free.isPresent() ? free.getAsInt() + " seats free" : "availability currently unknown";
    }

    public static void main(String[] args) {
        System.out.println(freeSeatsLocal(7));                                                   // 12
        System.out.println(text(freeSeatsRemote(() -> 12, 200)));                                // 12 seats free
        System.out.println(text(freeSeatsRemote(() -> { Thread.sleep(5000); return 12; }, 200))); // availability currently unknown
    }
}
```

## STEPS Level 2: Working knowledge
How a request travels through a system of services:
1. The browser calls the gateway. It checks the token and forwards the request.
2. The booking service receives it and stores the reservation in its own database.
3. It asks the price service with a time limit, since it needs the answer at once.
4. It publishes the event BookingCreated. Nobody has to wait for it.
5. Notification and statistics receive the event and do their part later.
6. A trace number accompanies all of these steps, so that they can be found together later.

What every service needs before the second one is built:
7. An automatic pipeline: build, test, release without manual work.
8. Logs, metrics and traces in one place.
9. Time limits for every call.
10. A clear owner: one team that also operates it.

## DIAGRAM A small system of services
Browser -> Gateway : one entrance
Gateway -> Booking : forwards
Booking -> Price : asks, waits
Booking -> Booking database : only its own
Booking -> Broker : BookingCreated
Broker -> Notification : later
Broker -> Statistics : later

## TEXT Level 3: Advanced
Availability multiplies. If a request needs five services one after the other, each with 99.9 percent, only 99.5 percent remain. Every synchronous dependency therefore costs reliability. Asynchronous events break this chain: if the notification is down, bookings are still possible.

Data is copied deliberately. The booking service stores the title of the film, although it belongs to the film service. The copy may be a few seconds old. What is forbidden in one database is here the way to independence.

There is no common point in time. Two services see changes in a different order, and clocks differ. So do not build rules that require everything to be correct everywhere at the same moment.

The worst form is the distributed monolith: ten services that can only be released together, share one database and call each other in long chains. It has all the disadvantages of both worlds.

Spring Cloud supplies components for gateway, configuration, discovery and circuit breakers. Spring Boot 4.2 belongs with Spring Cloud 2026.0. On Kubernetes, the platform takes over a part of this.

## CODE Production example
Calling several services at the same time and putting together a page. What is necessary leads to an error, what is optional may be missing.
```java
import java.util.*;
import java.util.concurrent.*;

record FilmPage(String title, List<String> showings, OptionalDouble rating) {}

class FilmPageService {
    private final Callable<String> film;
    private final Callable<List<String>> showings;
    private final Callable<Double> rating;

    FilmPageService(Callable<String> film, Callable<List<String>> showings, Callable<Double> rating) {
        this.film = film;
        this.showings = showings;
        this.rating = rating;
    }

    FilmPage load(long timeoutMillis) throws Exception {
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        try {
            long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
            Future<String> title = executor.submit(film);                  // all three start at once
            Future<List<String>> times = executor.submit(showings);
            Future<Double> stars = executor.submit(rating);
            return new FilmPage(await(title, deadline), await(times, deadline), optional(stars, deadline));
        } finally {
            executor.shutdownNow();                                        // nobody continues to work for nothing
        }
    }

    private static <T> T await(Future<T> future, long deadline) throws Exception {
        return future.get(Math.max(0, deadline - System.nanoTime()), TimeUnit.NANOSECONDS);
    }

    /** The page is useful without the rating, so its failure must not take the page down. */
    private static OptionalDouble optional(Future<Double> future, long deadline) throws InterruptedException {
        try {
            return OptionalDouble.of(await(future, deadline));
        } catch (InterruptedException e) {
            throw e;
        } catch (Exception e) {
            return OptionalDouble.empty();
        }
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| Do I need microservices at all? | Architecture |
| Call or event? | Communication |
| How does data remain correct? | Data management |
| Gateway, configuration, resilience? | Spring Cloud |
| How do I find errors? | Observability |
| How do I run it all? | Containerization, Orchestration |
| How do I test and secure it? | Contract testing, Security, Service mesh |

## TEXT Level 4: Architect
Microservices primarily solve an organisational problem: too many people in one code base. If the number of teams is one or two, this problem does not exist, and only the costs remain.

The boundary is the most expensive decision. If it is wrong, every change affects three services. It is much cheaper to find it in a well-divided monolith, where moving a class takes minutes, than between services, where it takes months.

Count the costs honestly: a pipeline, monitoring, on-call duty and updates per service. A rule of thumb is that a team can look after a handful, not thirty.

## TEXT A design decision
A ticket shop with eight developers is to be rebuilt. Option one: ten microservices. Option two: a monolith as before. Option three: a monolith with strict modules, from which parts can be separated later.

Ten services would need more operation than there are people. The old monolith had no boundaries. The team chooses option three, and separates only the PDF creation at once: it needs a lot of memory and has a completely different load.

## LIST Common mistakes
- Starting with microservices. Boundaries guessed. First a modular monolith.
- Common database. Nothing is independent. Each its own.
- Long chains of calls. One failure stops all. Events, copies.
- No time limits. Threads hang everywhere. Always set one.
- No tracing. Searching for hours. Before the second service.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a microservice? | Own data, own release |
| Working | What becomes more difficult? | Network, data, operation |
| Advanced | What is a distributed monolith? | Coupling, chains, common database |
| Architect | When would you advise against it? | Few teams, unclear boundaries |

## LIST Remember
- Independence is the aim, not small size.
- Every call can fail.
- Each service owns its data.
- Boundaries first, then services.
- Without automation, do not begin.

# Subtopic: Architecture

# Lesson

## TEXT Big picture
Architecture answers the question of where the cuts are. Every application is divided somehow: into packages, modules, services. A good cut means that a change remains in one place and that one team can decide alone. A bad one means meetings. This decision has little to do with technology and much with understanding the business: which words, rules and changes belong together? This group first deals with the question of whether to have one or several programs at all, and then with how the boundaries are found. Both belong together, since a boundary that does not work inside a program works even less over a network.

## TEXT Level 1: Basics
Think of dividing a flat into rooms. The kitchen contains everything for cooking, the bathroom everything for washing. You rarely run back and forth. If the stove were in the bathroom and the pots in the bedroom, every meal would be a journey.

Whether these rooms are in one house or in several houses is the second question. Several houses are only worthwhile if different families live there. But in every case, the rooms must first be divided sensibly.

## TABLE Key terms
| Term | Meaning | Example |
| Coupling | How much one depends on another | Change affects both |
| Cohesion | How much belongs together inside | All rules on prices |
| Module | Part with a public side | Package with an interface |
| Modular monolith | One program, strict modules | Spring Modulith |
| Conway's law | Systems resemble the organisation | Four teams, four parts |
| Strangler fig | Replacing step by step | Gateway diverts paths |

## CODE First example
A module shows one interface and hides the rest. Other modules cannot use its classes, even by mistake.
```java
// package cinema.pricing: only this is public
interface Pricing {
    int priceInCents(int seats, boolean student);

    static Pricing standard() { return new StandardPricing(); }
}

// without "public": not visible to other packages
class StandardPricing implements Pricing {
    private static final int SEAT = 1200;

    @Override public int priceInCents(int seats, boolean student) {
        int perSeat = student ? SEAT * 3 / 4 : SEAT;
        return seats * perSeat;
    }
}

// package cinema.booking: knows only the interface
class BookingDesk {
    private final Pricing pricing;

    BookingDesk(Pricing pricing) { this.pricing = pricing; }

    String offer(int seats) {
        int cents = pricing.priceInCents(seats, false);
        return seats + " seats for " + cents / 100 + "." + "%02d".formatted(cents % 100);
    }
}
```

## STEPS Level 2: Working knowledge
Finding out whether a structure is good:
1. Take the last 20 changes to the business logic. How many affected more than one part? These show wrong cuts.
2. Draw the dependencies between the parts. If there are circles, the parts are really one.
3. Ask each team: what do you have to coordinate with others?

Improving within one program:
4. Divide packages by subject, not by technology: booking, pricing, film instead of controller, service, repository.
5. One public interface per module, everything else package-private.
6. No access to the tables of another module.
7. Communicate by events where no immediate answer is needed.
8. Check the rules automatically, with ArchUnit or Spring Modulith.

Only then separate a service:
9. Choose one with a clear reason: different load, different team, different pace.
10. Divert calls step by step, and keep the old way as a fallback for a while.

## DIAGRAM From tangle to service
Tangled code -> Packages by subject : sort
Packages by subject -> Modules with interfaces : hide
Modules with interfaces -> Automatic check : in the build
Automatic check -> Clear reason : is there one
Clear reason -> Separate service : yes
Clear reason -> Stay a module : no

## TEXT Level 3: Advanced
Coupling has several kinds. In the code: classes know each other. In time: both must be running at the same moment. In data: both read the same table. In releases: both have to go out together. Services only remove the first one automatically. The other three have to be removed deliberately.

Conway's law works in both directions. If four teams build a system, it will have four parts, whether that suits the subject or not. So it can make sense to form the teams according to the desired cuts first.

Do not avoid duplication at any price. A common library with business classes binds all services: every change requires that all are rebuilt. Technical things such as logging are suitable for sharing, a common customer class is not.

Size is no criterion. "At most 100 lines" or "rebuilt in two weeks" say nothing. What counts is whether the service covers a complete task and can decide on its own.

The strangler fig pattern replaces an old system bit by bit. A gateway is placed in front of it and forwards everything to the old one. Then one path after the other goes to new code. Each step is small and can be reversed, whereas a complete rebuild delivers nothing for two years.

## CODE Production example
An automatic check of the dependencies: which modules know each other, is everything permitted, and is there a circle? ArchUnit does this with real classes.
```java
import java.util.*;

class ModuleRules {
    private final Map<String, Set<String>> allowed;

    ModuleRules(Map<String, Set<String>> allowed) { this.allowed = allowed; }

    /** Dependencies as found in the code, for example booking -> [pricing]. */
    List<String> violations(Map<String, Set<String>> actual) {
        List<String> problems = new ArrayList<>();
        new TreeMap<>(actual).forEach((module, targets) -> new TreeSet<>(targets).forEach(target -> {
            if (!allowed.getOrDefault(module, Set.of()).contains(target)) {
                problems.add(module + " must not use " + target);
            }
        }));
        findCycle(actual).ifPresent(cycle -> problems.add("cycle: " + String.join(" -> ", cycle)));
        return problems;
    }

    static Optional<List<String>> findCycle(Map<String, Set<String>> graph) {
        Set<String> finished = new HashSet<>();
        for (String start : new TreeSet<>(graph.keySet())) {
            Optional<List<String>> cycle = visit(start, graph, new ArrayList<>(), finished);
            if (cycle.isPresent()) return cycle;
        }
        return Optional.empty();
    }

    private static Optional<List<String>> visit(String module, Map<String, Set<String>> graph,
                                                List<String> path, Set<String> finished) {
        int before = path.indexOf(module);
        if (before >= 0) {
            List<String> cycle = new ArrayList<>(path.subList(before, path.size()));
            cycle.add(module);
            return Optional.of(cycle);
        }
        if (finished.contains(module)) return Optional.empty();
        path.add(module);
        for (String next : new TreeSet<>(graph.getOrDefault(module, Set.of()))) {
            Optional<List<String>> cycle = visit(next, graph, path, finished);
            if (cycle.isPresent()) return cycle;
        }
        path.removeLast();
        finished.add(module);
        return Optional.empty();
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| One program or several? | Monolith vs microservices |
| How do I leave a monolith? | Monolith vs microservices |
| Where do I cut? | Service boundaries and domain-driven design |
| What are aggregate and context? | Service boundaries and domain-driven design |
| Who owns which data? | Data management |

## TEXT Level 4: Architect
Decide late on what is expensive to reverse. Dividing into modules is cheap and useful in every case. Dividing into services is expensive and only useful for certain reasons. So do the first at once and the second when the reason is there.

Write down decisions in short records: situation, options, choice, consequences. In two years, somebody will ask why the price calculation is a service of its own.

Measure the result by the pace: how long does it take from an idea to production, and how many teams does it need? If this does not improve with a new architecture, it was only a rebuild.

## TEXT A design decision
Three teams work on one program with 400,000 lines. Every release needs two days of coordination. Option one: rebuild as microservices. Option two: modules with automatic rules, releases daily. Option three: separate the most troublesome part first.

The analysis shows that 70 percent of the conflicts are in the code for discounts, which everybody changes. The team chooses options two and three: rules for everything, and discounts become a service with one owner.

## LIST Common mistakes
- Dividing by technology. Every change goes through all layers. By subject.
- Common library with business classes. Binds everybody. Own classes.
- Modules without a check. Dissolve in months. Test in the build.
- Complete rebuild. Two years without benefit. Step by step.
- Size as a criterion. Tiny services in chains. Complete tasks.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Coupling and cohesion? | Low outside, high inside |
| Working | How do you divide packages? | By subject, interface |
| Advanced | Which kinds of coupling exist? | Code, time, data, release |
| Architect | How do you replace an old system? | Strangler fig, reversible steps |

## LIST Remember
- What changes together belongs together.
- First modules, then services.
- Rules need an automatic check.
- Organisation and system resemble each other.
- Small, reversible steps.

# Subtopic: Architecture › Monolith vs microservices

# Lesson

## TEXT Big picture
"Monolith" sounds outdated, "microservices" modern. Both are misleading. A monolith is simply one application that is released as a whole, and many very successful products are built in this way. Microservices are a means for certain problems, above all many teams and very different loads. Whoever does not have these problems buys the disadvantages without the benefit. The question in an interview and in practice is therefore never "which is better?", but "what is our problem, and what does the solution cost?" This lesson compares both honestly, shows the middle way, and describes how to separate a service from a monolith without stopping operation.

## TEXT Level 1: Basics
Think of a large ship and a fleet of small boats. On the ship, everything is on board, everybody can talk to each other, and there is one captain. If the engine fails, everything stands still, and the whole ship has to go into the dock for a repair.

The fleet is flexible: each boat has its own speed, and one can be repaired while the others sail. But radio, maps and a crew per boat are needed. Whoever wants to cross a small lake with five people should not buy a fleet.

## TABLE Key terms
| Term | Meaning | Example |
| Monolith | One application, one release | One JAR |
| Modular monolith | With strict inner boundaries | Module per subject |
| Distributed monolith | Services that hang together | Released together |
| Independent release | Without others | Several times a day |
| Scaling | More instances | Only what is needed |
| Extraction | Taking a part out | Discounts |

## CODE First example
In a monolith, booking and payment are one transaction. If the second step fails, the first is undone automatically. This is the greatest advantage, and it disappears when dividing.
```java
import java.util.*;

class LocalTransaction {
    /** A very small imitation: changes only take effect if everything has succeeded. */
    static <K, V> void inTransaction(Map<K, V> data, java.util.function.Consumer<Map<K, V>> work) {
        Map<K, V> copy = new HashMap<>(data);
        work.accept(copy);                    // an exception leaves "data" unchanged
        data.clear();
        data.putAll(copy);
    }

    public static void main(String[] args) {
        Map<String, Integer> data = new HashMap<>(Map.of("free seats", 10, "balance", 5));
        try {
            inTransaction(data, d -> {
                d.merge("free seats", -2, Integer::sum);
                if (d.get("balance") < 24) throw new IllegalStateException("not enough money");
                d.merge("balance", -24, Integer::sum);
            });
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + ", free seats: " + data.get("free seats"));  // not enough money, free seats: 10
        }
    }
}
```

## STEPS Level 2: Working knowledge
What speaks for a monolith:
1. One start, one debugger, one log.
2. Transactions over everything.
3. Renaming and moving with the tools of the IDE.
4. One pipeline, one monitoring.

What speaks for services:
5. Teams release without waiting for others.
6. A part with a high load gets more instances without the rest.
7. A failure remains limited, provided that this is built in.
8. Different technology is possible, for example Python for predictions.

Separating a part:
9. Establish the boundary inside the monolith first: one interface, no foreign access to tables.
10. Build the new service with its own database and copy the existing data.
11. Switch the interface to a remote call, controlled by a flag, first for 1 percent.
12. Compare the results of old and new.
13. Move writing, then delete the old code and tables. Without this last step, there are two truths.

## DIAGRAM Separating a service
Module with interface -> New service : built next to it
New service -> Copy data : and keep current
Copy data -> Compare results : both run
Compare results -> Divert reading : step by step
Divert reading -> Divert writing : one owner
Divert writing -> Delete old code : the end

## TEXT Level 3: Advanced
Speed: a method call takes nanoseconds, a network call around a millisecond, which is about a hundred thousand times slower. A loop with 200 calls that was harmless inside becomes 200 milliseconds and more. So interfaces between services must be coarser: ask for 200 prices with one call.

Scaling is often given as the main argument, and is often wrong. A monolith can be started twenty times as well. The bottleneck is usually the database. Separate scaling pays off if parts differ greatly, for example video conversion next to a booking form.

Failure: in a monolith, a memory leak in the PDF creation pulls down everything. With services, only that one fails, provided that the others have time limits and can do without it. Without this, services fail more often than a monolith.

Testing: the monolith is started and tested as a whole. With services, contracts replace this, since a combination of twenty versions cannot be tested.

The way back exists. Several companies have merged services because the calls between them cost more than they brought. This is not a defeat but the correction of a boundary.

Costs: every service needs memory for its JVM, a database, a pipeline, certificates and updates. With 40 services, one security gap in a library means 40 releases.

## CODE Production example
Diverting step by step: a fixed share of customers gets the new service, and the results are compared. The customer always receives an answer.
```java
import java.util.function.*;

class GradualSwitch<Q, A> {
    private final Function<Q, A> oldWay;
    private final Function<Q, A> newWay;
    private final IntSupplier percent;                         // from the configuration, can be changed at runtime
    private final BiConsumer<Q, String> report;

    GradualSwitch(Function<Q, A> oldWay, Function<Q, A> newWay, IntSupplier percent, BiConsumer<Q, String> report) {
        this.oldWay = oldWay;
        this.newWay = newWay;
        this.percent = percent;
        this.report = report;
    }

    /** The same customer always lands on the same side, as long as the share is unchanged. */
    boolean useNew(String customerId) {
        return Math.floorMod(customerId.hashCode(), 100) < percent.getAsInt();
    }

    A ask(String customerId, Q question) {
        if (!useNew(customerId)) return oldWay.apply(question);
        try {
            return newWay.apply(question);
        } catch (RuntimeException e) {
            report.accept(question, "new way failed: " + e.getMessage());
            return oldWay.apply(question);                     // only for reading: writing twice would be dangerous
        }
    }

    /** Shadow mode: the old answer counts, the new one is only compared. */
    A compare(Q question) {
        A expected = oldWay.apply(question);
        try {
            A actual = newWay.apply(question);
            if (!expected.equals(actual)) report.accept(question, "old " + expected + ", new " + actual);
        } catch (RuntimeException e) {
            report.accept(question, "new way failed: " + e.getMessage());
        }
        return expected;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| New product, one team | Modular monolith | Boundaries still unclear |
| Many teams block each other | Services per subject | Independent release |
| One part needs special hardware | Separate only this one | Clear reason |
| Rules need a common transaction | Keep together | Consistency for free |
| Old system, difficult to change | Strangler fig | Small steps |

## TEXT Level 4: Architect
Ask for the pain before the solution. "We want microservices" is not an aim. "A release takes two weeks because five teams have to coordinate" is one, and it can be measured before and after.

Check whether the organisation is ready: automatic pipelines, monitoring, teams that also operate what they build. If a release today needs a form and a night shift, 20 services mean 20 forms.

A middle course is often the best: a well-divided monolith plus a few separate services with a good reason. Nobody has to defend a pure doctrine.

## TEXT A design decision
A shop has one application, 25 developers in four teams and a release every two weeks. Before each one, everybody waits for the slowest team. Option one: 15 services. Option two: four services, one per team. Option three: leave it, but release daily with flags for unfinished things.

The boundaries are only clear for payment and catalogue. The team chooses option three immediately, as it helps within weeks, and then separates payment and catalogue. After six months, it decides anew.

## LIST Common mistakes
- Microservices because of the name. Costs without benefit. Name the problem.
- Method calls turned into network calls 1:1. Slow. Coarser interface.
- Database remains shared. Not independent. Separate it too.
- Old code left in place. Two truths. Delete it.
- Everything at once. No way back. Share by share.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Advantages of a monolith? | Simple, transactions |
| Working | When services? | Teams, load, reason |
| Advanced | How do you separate a part? | Boundary, data, comparison |
| Architect | How do you decide? | Measure pain, organisation |

## LIST Remember
- First the problem, then the solution.
- A monolith can be well divided.
- Services cost operation.
- Boundary first, network second.
- Delete the old way at the end.

# Questions

## THEORY MEDIUM
What is a "distributed monolith"? Name four signs of it.
ANSWER: A system that consists of several services but behaves like one block: it has the costs of distribution without independence. Signs: several services must be released together or in a fixed order; they use the same tables; a request passes through a long synchronous chain, and if one link fails, everything fails; a business change regularly affects several services; a common library with business classes forces all to be rebuilt.
WHY: It usually arises when a monolith is cut along technical layers or tables instead of subjects. The remedy is often to merge services that always change together, and not to divide them further.

## MULTIPLE_CHOICE MEDIUM
A start-up with five developers plans its first product. The business model is still changing every few weeks. Which architecture is the most suitable?
OPTIONS:
( ) Eight microservices, so that scaling is possible later
(*) One application with clear modules, from which parts can be separated later
( ) One service per developer
( ) Serverless functions, one per endpoint, each with its own database
ANSWER: As long as the subject is still changing, the boundaries are guesses. Inside one program they can be moved in minutes.
WHY: The modules are the important part of the answer. A monolith without inner boundaries is quick at first and can hardly be divided afterwards. With modules, both ways remain open.

## CODE_OUTPUT MEDIUM
A request needs several services one after the other, each with an availability of 99.9 percent. What is printed?
```java
public class Main {
    static double chain(double each, int services) { return Math.pow(each, services); }

    static double redundant(double each, int instances) { return 1 - Math.pow(1 - each, instances); }

    public static void main(String[] args) {
        System.out.printf(java.util.Locale.ROOT, "%.2f%% %.2f%% %.4f%%%n",
                100 * chain(0.999, 1), 100 * chain(0.999, 10), 100 * redundant(0.99, 2));
    }
}
```
ANSWER: `99.90% 99.00% 99.9900%`. Ten in a row reduce the availability to 99 percent, which means about 7 hours of downtime a month instead of 43 minutes. Two instances of 99 percent each, of which one is sufficient, give 99.99.
WHY: In a row, the probabilities multiply; in parallel, the failures do. The calculation assumes independent failures, which is optimistic: a wrong configuration often affects all instances at once. This is why synchronous chains should be short.

## THEORY HARD
"With microservices we can scale better." When is this argument right, and when is it wrong?
ANSWER: It is right if parts have very different loads or needs: image processing needs processors, the catalogue needs memory, and only the search has 100 times the load. Then only this part gets more instances. It is wrong if the application is stateless and evenly loaded: a monolith can also be started many times behind a load balancer. It is also wrong if the database is the bottleneck, since more instances of the application only increase the pressure on it.
WHY: Unused code in a monolith hardly costs anything; at most some memory. The strongest reason for services is usually the independence of teams and not the load.

## CODING HARD
A price service is to be called from a loop: `for (int id : ids) total += prices.get(id)`. Inside a monolith, this was harmless. Write a class that asks for all prices at once in groups of at most 100 ids, each id only once, and reports missing ones instead of treating them as zero.
ANSWER: Remove duplicates, divide into groups, one call per group, and compare the result with what was requested.
WHY: With 1 ms per call, 200 ids take at least 200 ms, in groups only 2 ms. The upper limit protects the other service and avoids addresses that are too long. A missing price must not silently become 0, since otherwise tickets are given away.
EXAMPLE:
```java
import java.util.*;
import java.util.function.Function;

class PriceLookup {
    private static final int MAX_PER_CALL = 100;
    private final Function<List<Integer>, Map<Integer, Integer>> remote;

    PriceLookup(Function<List<Integer>, Map<Integer, Integer>> remote) { this.remote = remote; }

    long total(List<Integer> ids) {
        List<Integer> distinct = ids.stream().distinct().toList();
        Map<Integer, Integer> prices = new HashMap<>();
        for (int from = 0; from < distinct.size(); from += MAX_PER_CALL) {
            prices.putAll(remote.apply(distinct.subList(from, Math.min(from + MAX_PER_CALL, distinct.size()))));
        }
        List<Integer> missing = distinct.stream().filter(id -> !prices.containsKey(id)).toList();
        if (!missing.isEmpty()) throw new IllegalStateException("no price for " + missing);
        return ids.stream().mapToLong(prices::get).sum();
    }
}
```

## SCENARIO HARD
You are to separate the module "vouchers" from a monolith. Its tables are read directly by five other modules with joins. The shop must not stand still. How do you proceed?
ANSWER: The code is the simple part, the foreign access to the tables is the difficult one.
- First inside the monolith: create an interface `Vouchers`, and change over all five modules to it one by one. Withdraw their rights to the tables, for example through a schema of its own with its own database user. Only when nobody reads directly any more does it continue.
- Replace joins: either ask through the interface in groups, or the reader keeps its own copy, updated by events.
- Build the service with its own database. Transfer the existing data and keep it up to date with events or change data capture.
- Shadow mode: the old one answers, the new one is compared. Clarify differences until there are none.
- Divert reading step by step (1, 10, 50, 100 percent), with a flag for going back at any time.
- Then divert writing, at a defined point in time. From here on, the new service is the only owner.
- Clarify what happened in a common transaction before, such as "redeem the voucher and book". This now needs a saga or a reservation.
- Delete old tables and code after a few weeks.
WHY: Every step can be released and reversed on its own. Whoever begins with the new service instead of the interface ends up with a shared database.

## SCENARIO MEDIUM
A company has 60 microservices with 20 developers. A new field on the booking page needs changes in six services and takes three weeks. What do you analyse, and what do you suggest?
ANSWER: Three services per person and six changes for one field show that the cuts are too fine or in the wrong place.
- Evaluate the version histories: which services are changed together again and again? These are candidates for merging.
- Draw the call chains from the traces: which services only pass data through? They usually do not have a task of their own.
- Record the effort per service: updates, alarms, pipelines.
- Suggestion: merge services that belong together by subject and to the same team, step by step into perhaps 10 to 15. Inside, they remain modules.
- Reduce passing through: the page gets its data directly from the owner or through a tailored endpoint.
- Measure the success: the time for a comparable change before and after.
WHY: Merging is a legitimate step. The criterion is not the number but whether a typical change remains in one place and with one team.

# Subtopic: Architecture › Service boundaries and domain-driven design

# Lesson

## TEXT Big picture
Ask three departments what a "customer" is. For sales, it is somebody who might buy. For accounting, somebody with an address and open invoices. For the entrance, only a person with a ticket. If you force all this into one class, you get 80 fields and rules that contradict each other. Domain-driven design turns this observation into a method: find the areas in which words have a clear meaning, and draw the boundaries there. This lesson shows the most important terms, how to find boundaries together with the business, how contexts talk to each other, and why the aggregate decides what may be changed in one transaction.

## TEXT Level 1: Basics
The word "bank" means something different at the river than in the city. Nobody is confused, because the surroundings make it clear. Only if you wrote a common dictionary with one single definition would it become difficult.

In companies it is the same. Every department has its own language, and inside it is precise. So you do not look for one definition for everybody, but for the line at which the meaning changes. Exactly there runs a good boundary.

## TABLE Key terms
| Term | Meaning | Example |
| Domain | The subject of the business | Running cinemas |
| Bounded context | Area with a uniform language | Box office, programme |
| Ubiquitous language | Same words in talk and code | reserve, not setStatus |
| Aggregate | Things that are always changed together | Booking with its seats |
| Root | Only entrance to the aggregate | Booking |
| Domain event | Fact of the business | SeatsReserved |
| Anti-corruption layer | Translator at the boundary | Partner format |

## CODE First example
The same film in two contexts. Each only knows what it needs, and only the number connects them.
```java
import java.time.Duration;
import java.util.List;

// context "programme": plans showings, is interested in length and age limit
record PlannedFilm(int filmId, String title, Duration length, int minimumAge) {
    Duration slot() { return length.plusMinutes(30); }          // advertising and cleaning
}

// context "marketing": sells, is interested in texts and pictures
record PromotedFilm(int filmId, String headline, List<String> pictures) {}

// context "box office": only needs what is on the ticket
record TicketFilm(int filmId, String title) {}
```

## STEPS Level 2: Working knowledge
Finding boundaries with event storming, half a day with the business and developers:
1. Collect everything that happens on sticky notes, in the past tense: film scheduled, seat reserved, ticket paid.
2. Put them in the order of time.
3. Add who or what triggers each one: command, person, time.
4. Mark where people argue about words or where somebody else takes over. These are candidates for boundaries.
5. Group events that belong together. Each group gets a name from the business.

Checking a boundary:
6. Can the typical changes of the last months be made within one group?
7. Can one team understand it completely?
8. Does it have rules of its own, or only data for others?

Inside a context:
9. Find aggregates: what must be right immediately and always? Keep only this together.
10. Refer to other aggregates by number, not by object.
11. One transaction changes one aggregate. The rest follows through events.

## DIAGRAM Contexts of a cinema
Programme -> Box office : ShowingScheduled
Box office -> Payment : asks for payment
Payment -> Box office : PaymentReceived
Box office -> Entrance : TicketIssued
Box office -> Accounting : TicketSold
Film catalogue -> Programme : film data

## TEXT Level 3: Advanced
The aggregate is the boundary of consistency. "No more seats than the hall has" must always hold, so reservations and capacity of a showing belong together. "The statistics show the current sales" may lag behind by a minute, so it does not belong in it. Keep aggregates small: if all bookings of a day were one, all customers would block each other.

Relationships between contexts have names. Customer and supplier: one side can express wishes. Conformist: you take over the model of the other because you have no influence. Shared kernel: a small common part, only with close agreement. Anti-corruption layer: a translator keeps a foreign model outside.

Entity services are the most frequent wrong cut: customer service, film service, booking service, each only with create, read, update and delete. All rules are then in the callers, and each process needs all services. Cut according to abilities: sell tickets, plan the programme.

Core, supporting and generic: put the best people and most care where the company differs from others. Buy what is the same everywhere, such as accounting or login.

Domain-driven design is not worthwhile everywhere. An administration of master data without rules needs no aggregates, only simple forms.

Events between contexts are public. Do not simply publish internal ones, since otherwise every rebuild inside becomes a change for others.

## CODE Production example
An aggregate protects its rule itself. There is no way of changing the reservations past the root, and it records what has happened.
```java
import java.util.*;

sealed interface ShowingEvent permits SeatsReserved, ReservationReleased {}
record SeatsReserved(int showingId, String bookingId, int seats) implements ShowingEvent {}
record ReservationReleased(int showingId, String bookingId) implements ShowingEvent {}

/** Root of the aggregate "showing". Rule: never more reservations than seats. */
class Showing {
    private final int id;
    private final int capacity;
    private final Map<String, Integer> reservations = new HashMap<>();
    private final List<ShowingEvent> events = new ArrayList<>();

    Showing(int id, int capacity) {
        if (capacity < 1) throw new IllegalArgumentException("capacity must be positive");
        this.id = id;
        this.capacity = capacity;
    }

    /** False if not enough is free. The same booking twice is a repetition, not a second reservation. */
    boolean reserve(String bookingId, int seats) {
        if (seats < 1) throw new IllegalArgumentException("at least one seat");
        Integer already = reservations.get(bookingId);
        if (already != null) {
            if (already != seats) throw new IllegalStateException("booking " + bookingId + " exists with " + already);
            return true;
        }
        if (seats > free()) return false;
        reservations.put(bookingId, seats);
        events.add(new SeatsReserved(id, bookingId, seats));
        return true;
    }

    void release(String bookingId) {
        if (reservations.remove(bookingId) != null) events.add(new ReservationReleased(id, bookingId));
    }

    int free() { return capacity - reservations.values().stream().mapToInt(Integer::intValue).sum(); }

    /** The repository stores these together with the state, in one transaction. */
    List<ShowingEvent> takeEvents() {
        List<ShowingEvent> taken = List.copyOf(events);
        events.clear();
        return taken;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Rule must always hold | One aggregate | One transaction |
| May lag behind | Event | Independent |
| Foreign model unsuitable | Anti-corruption layer | Remains outside |
| Same everywhere in the industry | Buy it | No advantage |
| Only forms without rules | Simple CRUD | DDD would be ballast |

## TEXT Level 4: Architect
Boundaries follow decisions: who can say what a word means? If two departments have to agree on each change, it is one context or a wrong cut.

Draw a map of the contexts with their relationships and owners. One page is enough. It shows where teams depend on each other, and it is the best introduction for new people.

Boundaries change with the business. Plan for a check once a year: which services were changed together, which events are used by nobody? Making a boundary correctable is more important than finding it perfectly the first time.

## TEXT A design decision
A cinema chain is planning a "customer service" that all others ask. Option one: one service with all customer data. Option two: each context keeps what it needs, connected by a customer number. Option three: a common library with the class Customer.

With option one, nothing works when it fails, and every wish from every department ends up with one team. Option three binds all releases. The team chooses option two. Name and email have one owner, who publishes changes as events.

## LIST Common mistakes
- One service per table. Rules nowhere. Abilities.
- One customer class for everybody. 80 fields. Own model per context.
- Large aggregates. Block each other. Only what must be right at once.
- Boundaries without the business. Guessed. Event storming.
- Internal events published. Every rebuild breaks others. Separate them.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a bounded context? | Uniform language |
| Working | What is an aggregate? | Root, rule, transaction |
| Advanced | Why no entity services? | Rules scattered, chains |
| Architect | How do you find boundaries? | Event storming, history |

## LIST Remember
- Cut where words change their meaning.
- Abilities, not tables.
- One transaction, one aggregate.
- References by number.
- Boundaries may be corrected.

# Questions

## THEORY MEDIUM
Why is a service per entity, such as "customer service", "film service" and "booking service", usually a bad division?
ANSWER: Such services only manage data. The rules of a process, such as buying a ticket, then lie in the callers or in an additional service that needs all of the others. Each process thus becomes a synchronous chain, a business change affects several services, and if the customer service fails, nothing works. It is better to divide by abilities such as "sell tickets" or "plan the programme", each with the data it needs.
WHY: The division by entity comes from the database model. A test question: can this service make a decision on its own, or does it only answer questions about its data?

## CODING HARD
A partner supplies showings as `Map<String, Object>` with their own terms: `flm_ttl` (title), `strt` (seconds since 1970), `aud` (hall such as "A03"), `st` ("O" for open, "X" for cancelled). Write an anti-corruption layer that translates into your own model. Unknown states must not enter your system unnoticed.
ANSWER: One single class knows the foreign names. It checks everything and delivers only your own type, or a clear error.
WHY: If the partner changes something, exactly this class changes. If `flm_ttl` were used everywhere in the code, the foreign model would be part of yours. For the unknown state, an error is better than a default, since otherwise tickets might be sold for a cancelled showing. In operation, the faulty record is put aside and reported, while the rest is processed.
EXAMPLE:
```java
import java.time.Instant;
import java.util.*;

enum ShowingState { ON_SALE, CANCELLED }
record PartnerShowing(String title, Instant startsAt, int hall, ShowingState state) {}

class PartnerTranslator {
    static PartnerShowing translate(Map<String, Object> raw) {
        return new PartnerShowing(
                required(raw, "flm_ttl", String.class).strip(),
                Instant.ofEpochSecond(required(raw, "strt", Number.class).longValue()),
                hall(required(raw, "aud", String.class)),
                switch (required(raw, "st", String.class)) {
                    case "O" -> ShowingState.ON_SALE;
                    case "X" -> ShowingState.CANCELLED;
                    case String other -> throw new IllegalArgumentException("unknown state of the partner: " + other);
                });
    }

    private static int hall(String code) {
        if (!code.matches("A\\d{1,3}")) throw new IllegalArgumentException("unknown hall: " + code);
        return Integer.parseInt(code.substring(1));
    }

    private static <T> T required(Map<String, Object> raw, String key, Class<T> type) {
        Object value = raw.get(key);
        if (!type.isInstance(value)) throw new IllegalArgumentException(key + " is missing or has the wrong type: " + value);
        return type.cast(value);
    }
}
```

## MULTIPLE_CHOICE HARD
A booking consists of several seats. In addition, there are customer data and the total sales of the day. What belongs in the aggregate "booking"?
OPTIONS:
( ) Everything, so that it is always consistent
( ) Booking, seats and the customer object
(*) The booking and its seats; the customer only as a number, and the sales are updated by an event
( ) Only the booking; each seat is an aggregate of its own
ANSWER: The rule "the total price matches the seats" must always hold, so both belong together. Customer and sales have a life of their own.
WHY: If the daily sales were part of it, each booking would lock the same row, and all customers would wait for each other. If every seat were on its own, nobody could guarantee the rule about the total. An aggregate is as large as necessary for its rule and no larger.

## CODE_OUTPUT MEDIUM
Two contexts use the same film number but different models. What is printed?
```java
import java.util.*;

public class Main {
    record CatalogFilm(int id, String title) {}
    record Ticket(int filmId, String titleOnTicket) {}

    public static void main(String[] args) {
        Map<Integer, CatalogFilm> catalog = new HashMap<>();
        catalog.put(7, new CatalogFilm(7, "Alein"));
        Ticket sold = new Ticket(7, catalog.get(7).title());

        catalog.put(7, new CatalogFilm(7, "Alien"));
        Ticket later = new Ticket(7, catalog.get(7).title());

        System.out.println(sold.titleOnTicket() + " " + later.titleOnTicket() + " " + (sold.filmId() == later.filmId()));
    }
}
```
ANSWER: `Alein Alien true`. The ticket sold keeps the title that was printed at that time, even after the spelling mistake in the catalogue has been corrected.
WHY: This copy is intentional and not a redundancy to be avoided: a ticket is a document and shows what was sold. The same applies to prices and addresses on invoices. If, on the other hand, the current title is to be displayed, it is obtained via the number or updated by an event.

## SCENARIO HARD
You are to divide a grown application of an airport (flights, gates, luggage, shops, staff) into services. The first draft by a colleague is based on the 140 tables of the database. How do you proceed instead?
ANSWER: Tables show how it is stored, not how the business works.
- Hold event storming with people from operation, luggage and shops: flight landed, gate changed, suitcase loaded, shift begun. Put them in order.
- Look for places where words change. "Flight" is a time slot for the gate planning, a destination for luggage, and a stream of customers for the shops.
- Look at who decides: gate planning and staff planning have their own responsible people and rules.
- Derive contexts from this, for example flight operation, gate planning, luggage, staff, shop rental. Draw a map with the events between them.
- Compare with the history: which parts of the code were changed together in the past year? Does this match the draft?
- Determine which area is the core (probably flight operation and gate planning), and what can be bought (staff planning, rental).
- Put the contexts into practice as modules first, and check whether typical changes stay in one module. Only then separate services, beginning with one that has a clear reason.
WHY: 140 tables lead to entity services with long chains. The history and the language of the departments show much more reliably what belongs together.
