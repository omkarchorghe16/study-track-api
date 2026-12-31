# Topic: System Design

# Subtopic: Observability and monitoring

# Lesson

## TEXT Big picture
"Is the system healthy?" As long as the answer is a feeling, there will be arguments: development wants to deliver, operation wants peace. This lesson shows how observability becomes part of the design, and not something added at the end. The tools and signals themselves are covered by the topics Microservices and DevOps. Here it is about the questions in front of them: what does healthy mean for the customer, how much unreliability is acceptable, when should somebody be woken up, and what must a design measure so that you can find the cause of an unknown problem? The key is a simple but powerful idea: an agreed target, and a budget for errors that may be spent.

## TEXT Level 1: Basics
A railway company says: "95 of 100 trains are on time." This sentence contains everything. What is measured: trains. What is good: less than six minutes late. What is the target: 95 percent. And it says something else: five trains may be late, without the boss having to be called at night.

If only two were late by the middle of the month, the company can carry out building work. If the five have been used up, building work has to wait. Nobody has to argue about it, the number decides.

## TABLE Key terms
| Term | Meaning | Example |
| SLI | What is measured | Share of good requests |
| SLO | The target for it | 99.9 percent in 30 days |
| SLA | Promise in a contract | 99.5 percent, otherwise money back |
| Error budget | What may go wrong | 0.1 percent |
| Burn rate | How fast it is used up | 14 times too fast |
| Percentile | Limit for a share | p99: 99 percent are faster |
| Cardinality | Number of series | Per user: too many |

## CODE First example
How much may go wrong? The number behind the nines.
```java
import java.time.Duration;

public class Main {
    static Duration allowedDowntime(double slo, Duration period) {
        return Duration.ofSeconds(Math.round(period.toSeconds() * (1 - slo)));
    }

    public static void main(String[] args) {
        for (double slo : new double[] {0.99, 0.999, 0.9999, 0.99999}) {
            System.out.println(slo + " -> " + allowedDowntime(slo, Duration.ofDays(30)));
        }
    }
}
// 0.99 -> PT7H12M
// 0.999 -> PT43M12S
// 0.9999 -> PT4M19S
// 0.99999 -> PT26S
```

## STEPS Level 2: Working knowledge
From the customer to the number:
1. Name the three to five most important things people do: see the programme, choose seats, pay.
2. For each: what is a good event? For example: answered without a server error, and in under 500 milliseconds.
3. SLI = good events divided by all events. Measure it as close to the customer as possible, that is, at the load balancer.
4. Set the target. Look at the last months, and ask from which point customers complain. Never 100 percent.
5. The remainder is the error budget.

Work with it:
6. Budget left: deliver, try things out, migrate.
7. Budget used up: stability first, until it recovers. Agree on this beforehand, in writing.

Waking somebody up:
8. When the budget is burning so fast that it will soon be gone. Not for a full disk that lasts for another week: that is a ticket.

What each service brings with it from the beginning:
9. Requests, errors, duration, and how full its bottlenecks are.
10. A trace id through everything, queues included.
11. Structured logs with the business id.
12. A mark for each delivery in the diagrams. Most disturbances begin with a change.

## DIAGRAM From the measurement to the decision
Requests -> SLI : good or bad?
SLI -> SLO : compare
SLO -> Error budget : what is left?
Error budget -> Deliver : plenty left
Error budget -> Stabilise : used up
Error budget -> Alarm : burning fast

## TEXT Level 3: Advanced
Alarms by burn rate. A rate of 1 uses up the budget exactly in 30 days. 14.4 uses up two percent in one hour. Check two windows at the same time: the long one (one hour) ensures that it matters, the short one (five minutes) that it is still happening. So short peaks wake nobody, and the alarm ends soon after the disturbance. For slow burning, 6 over six hours is usual, and 1 over three days for a ticket.

Percentiles cannot be averaged. The p99 of ten instances is not the average of the ten p99 values. Use histograms whose buckets can be added up, and calculate the percentile from the sum.

The average hides twice: slow ones among many fast ones, and customers among customers. If one large customer fails completely, the overall figure is still 99.8 percent. So also look at the SLI by customer, region and version.

Low traffic is a problem: with 50 requests at night, one error is two percent. Combine longer windows, demand a minimum number, or generate artificial requests.

Metrics say that something is wrong, traces where, logs why. For unknown problems, you need wide events with many fields: version, region, customer type, flag, number of seats. Then you can ask "what do the slow ones have in common?" without having known the question beforehand.

Costs are part of the design. Keep all traces with errors and slow ones, and one percent of the rest (tail sampling).

## CODE Production example
The decision on whether to wake somebody up, with two windows and a minimum number of requests.
```java
import java.util.*;

record Window(long total, long bad) {
    double badShare() { return total == 0 ? 0 : (double) bad / total; }
}

enum Reaction { NONE, TICKET, PAGE }

final class BurnRateAlert {
    /** Rate with which the budget is being burnt, checked in a long and a short window. */
    private record Rule(String longWindow, String shortWindow, double rate, Reaction reaction) {}

    private static final List<Rule> RULES = List.of(
            new Rule("1h", "5m", 14.4, Reaction.PAGE),           // 2 percent of the monthly budget in one hour
            new Rule("6h", "30m", 6, Reaction.PAGE),             // 5 percent in six hours
            new Rule("3d", "6h", 1, Reaction.TICKET));           // 10 percent in three days

    private final double budget;
    private final long minimumRequests;

    BurnRateAlert(double slo, long minimumRequests) {
        if (slo <= 0 || slo >= 1) throw new IllegalArgumentException("slo between 0 and 1");
        this.budget = 1 - slo;
        this.minimumRequests = minimumRequests;
    }

    double burnRate(Window window) { return window.badShare() / budget; }

    Reaction evaluate(Map<String, Window> windows) {
        for (Rule rule : RULES) {
            Window lasting = windows.get(rule.longWindow());
            Window current = windows.get(rule.shortWindow());
            if (lasting == null || current == null || lasting.total() < minimumRequests) continue;
            if (burnRate(lasting) >= rule.rate() && burnRate(current) >= rule.rate()) return rule.reaction();
        }
        return Reaction.NONE;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Is the customer affected? | SLO alarm | Symptom |
| Something will be full in a week | Ticket | No need at night |
| Where is time lost? | Trace | Across services |
| Is it related to the delivery? | Marks in the diagram | Most frequent cause |
| Hardly any traffic | Artificial requests | Otherwise no data |

## TEXT Level 4: Architect
The target belongs to the product and not to technology. Each further nine costs about ten times as much. For an internal report, 99 percent is sufficient, and saying so frees up money for the payment.

Your target cannot be higher than that of the things you necessarily depend on. If you promise 99.95 percent and need a service with 99.9, you must be able to continue without it.

Introduce it in small steps: one service, one SLO, three months. If nobody makes a decision because of it, it is only a picture on the wall.

## TEXT A design decision
Operation wants to stop all deliveries after a disturbance. Development points to the deadline. Option one: the boss decides. Option two: no deliveries for two weeks. Option three: agree on an SLO, and let the budget decide.

With option one, the discussion is repeated each time. The team chooses option three. In the last 30 days, 70 percent of the budget was used up, so deliveries continue, but in smaller stages. The largest cause (missing time limits with a partner) is dealt with first. In the next quarter, there is no longer any discussion about it.

## LIST Common mistakes
- 100 percent as the target. Prevents every change. Realistic number.
- Alarm for every cause. Tiredness. Symptoms.
- Average of percentiles. Meaningless. Add up histograms.
- Measured inside only. Does not notice total failure. At the edge.
- SLO without consequences. Decoration. Agree on rules.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is an error budget? | 1 minus the target |
| Working | How do you find a good SLI? | From the customer, share |
| Advanced | When do you wake somebody? | Burn rate, two windows |
| Architect | How high should the target be? | Costs, dependencies |

## LIST Remember
- Healthy means: good for the customer.
- 100 percent is the wrong target.
- The budget decides, not the volume of the voice.
- Percentiles are not averaged.
- Measure from the first design on.

# Questions

## CODE_OUTPUT HARD
Two instances have measured response times. One calculates the median of each and takes the average, the other uses all values together. What is printed?
```java
import java.util.*;
import java.util.stream.*;

public class Main {
    static int median(IntStream values) {
        int[] sorted = values.sorted().toArray();
        return sorted[sorted.length / 2];
    }

    public static void main(String[] args) {
        int[] a = {10, 10, 10, 10, 10, 10, 10, 10, 10};      // 9 fast requests
        int[] b = {500, 500, 900};                           // 3 slow ones
        System.out.println((median(Arrays.stream(a)) + median(Arrays.stream(b))) / 2);
        System.out.println(median(IntStream.concat(Arrays.stream(a), Arrays.stream(b))));
    }
}
```
ANSWER: `255`, then `10`. The average of the two medians is a number that no customer has ever experienced.
WHY: Percentiles cannot be averaged, because the number of requests and the distribution are lost. With p99, the error goes in both directions, and may hide a disturbance. Therefore, collect histograms: the number of requests per range can be added up over all instances, and only then is the percentile calculated. In Prometheus, this is `histogram_quantile(0.99, sum by (le) (rate(...)))`, with the sum inside.

## MULTIPLE_CHOICE MEDIUM
Your SLO is 99.9 percent good requests in 30 days, with 10 million requests. In the first 10 days, there were 7,000 bad ones. What follows?
OPTIONS:
( ) The SLO has been broken
(*) 70 percent of the budget has been used up in a third of the time: deliver more carefully and work on the largest cause
( ) Everything is fine, since 7,000 out of 10 million is hardly anything
( ) The target must be lowered to 99 percent
ANSWER: The budget is 10,000 bad requests. 7,000 of them are gone, so the burn rate is about 2.1. If it continues like this, it is used up after a good 14 days.
WHY: That is the advantage over "red or green": you see early on where it is heading, and can react in proportion. Lowering the target because it is uncomfortable makes it worthless. It would be right if customers were satisfied even at 99 percent, but this should be decided calmly and not in the middle of a disturbance.

## SCENARIO MEDIUM
The shop is to get its first SLOs. Management says: "Everything has to be 99.99 percent." How do you proceed?
ANSWER: Turn the wish into a decision with figures.
- Show what it means: 99.99 percent are about 4 minutes in 30 days. A single bad delivery uses that up, and nobody is at a computer within 4 minutes at night.
- Collect the three most important actions: programme, seat selection, payment. The newsletter does not need the same target.
- Define good events, for example payment: no server error and an answer in under 3 seconds, measured at the load balancer.
- Look at the last 90 days: where are we today? If it is 99.7, then 99.9 is an ambitious first target.
- Check the dependencies: if the payment provider promises 99.9, more is not possible without a second one.
- Name the price: a second region, on-call duty, more tests. Let management choose: 99.9 for this amount, 99.99 for ten times that.
- Agree on what happens when the budget is used up, and look at it together every month.
- Begin with one, payment, and extend it after a quarter.
WHY: The discussion about the number is more valuable than the number. It forces everybody to say what really matters to customers and what it may cost.

# Subtopic: Microservice architecture

# Lesson

## TEXT Big picture
Should we divide this system into services, and if so, where? The topic Microservices explains how to build them with Spring. This lesson looks at the question from the point of view of design: what does a division do to response time, availability and cost, and how do you see from a drawing that it will not work? Because a cut is quickly drawn, but hard to take back. You will learn to calculate a call chain, to recognise a distributed monolith on paper, and to replace an old system piece by piece while it continues to run. The most important insight: services primarily solve a problem of people, namely that many teams want to work independently. Whoever does not have this problem mainly gets the disadvantages.

## TEXT Level 1: Basics
A small restaurant has one kitchen. Everybody calls out to each other, and it works. A hotel with 2,000 guests has several: bakery, grill, banquets. Each has its own staff, its own fridge, and its own opening hours. If the bakery is closed, there is still meat.

But now slips of paper have to go back and forth. If the grill has to ask the bakery about every order, it would have been better to stay in one kitchen. The skill is not in building many kitchens, but in placing the walls so that few slips are needed.

## TABLE Key terms
| Term | Meaning | Example |
| Cohesion | What belongs together is together | Seats and reservation |
| Coupling | One has to change along | Common table |
| Call chain | Services one after the other | A to B to C |
| Fan-out | One calls many at once | Overview page |
| Distributed monolith | Divided, but dependent | All delivered together |
| Strangler | Replace step by step | Route by route |
| Bounded context | Area with its own language | Sales, accounting |

## CODE First example
What does a chain cost? Time adds up, and availability is multiplied.
```java
import java.util.*;

public class Main {
    record Call(String service, int millis, double availability) {}

    public static void main(String[] args) {
        List<Call> chain = List.of(new Call("gateway", 5, 0.9999), new Call("booking", 40, 0.999),
                new Call("customer", 30, 0.999), new Call("price", 35, 0.999), new Call("payment", 180, 0.995));

        int millis = chain.stream().mapToInt(Call::millis).sum();
        double availability = chain.stream().mapToDouble(Call::availability).reduce(1, (a, b) -> a * b);
        System.out.printf(Locale.ROOT, "%d ms, %.2f percent, %.1f hours down per month%n",
                millis, availability * 100, (1 - availability) * 720);

        // Price from an own copy instead of a call, and payment through a queue
        List<Call> shorter = chain.stream().filter(c -> !Set.of("price", "payment").contains(c.service())).toList();
        double better = shorter.stream().mapToDouble(Call::availability).reduce(1, (a, b) -> a * b);
        System.out.printf(Locale.ROOT, "%d ms, %.2f percent%n", shorter.stream().mapToInt(Call::millis).sum(), better * 100);
    }
}
// 290 ms, 99.19 percent, 5.8 hours down per month
// 75 ms, 99.79 percent
```

## STEPS Level 2: Working knowledge
Do we need services at all? Reasons that count:
1. Several teams block each other when delivering.
2. One part has a completely different load or needs a different technology.
3. One part must continue to run when others fail.
4. Different rules, such as for card data.

Not a reason: "modern", "scales better", "the code is a mess". Disorder is distributed along with it.

Where to cut?
5. Along the business and its language, not by technology. "Sales" and "Admission", but not "Database service".
6. Write down which data belong to whom. If two must always be changed in the same transaction, they belong together.
7. Take five typical changes from the past, and count how many services would be affected by each. One is good, three is bad.

Check the design:
8. How many synchronous calls does the most important page need? More than two one after the other is a warning.
9. What happens if service X is missing? If the answer is "everything stands still", they are not independent.
10. Can each one be delivered alone, on a Tuesday afternoon, without an appointment?

## DIAGRAM Replacing an old system step by step
Browser -> Router : one address
Router -> Old system : most routes
Router -> New service : programme
Old system -> Events : changes
Events -> New service : own copy
New service -> New database : its data

## TEXT Level 3: Advanced
Fan-out makes rare things frequent. If a service is slow in 1 percent of the cases, and a page asks 100 of them at the same time, 63 percent of the pages are slow. So ask few services, set short time limits, leave out missing parts, or send a second request after a short waiting time (hedging) for read calls.

Three ways to foreign data. Ask: always current, but coupled at runtime. Own copy through events: fast and independent, but slightly out of date, and somebody must take care of it. Bring along: the caller passes in the data, for example the price in the signed offer.

Recognising a distributed monolith on paper: common database, common library with business classes, releases in a fixed order, chains of synchronous calls, tests that need all of the services. Then merging is often the best improvement. That is not a defeat.

The modular monolith is an equal choice: one deployment, but separate modules with clear interfaces and their own tables. Spring Modulith checks the boundaries. If a module has to go out later, the seam is there already.

When replacing step by step, the data are the difficult part, and not the code. First the new service reads copies, then it takes over writing for one area, and the old system gets copies in return. At every moment, exactly one is in charge. Writing to both sides from the application leads to deviations that nobody finds.

## CODE Production example
Diverting part of the customers to the new service: always the same ones, in steps, with an immediate way back and a comparison in the background.
```java
import java.util.*;
import java.util.concurrent.Executor;
import java.util.function.*;

final class StranglerRoute<Q, R> {
    private final Function<Q, R> oldSystem;
    private final Function<Q, R> newService;
    private final Function<Q, String> customerOf;
    private final IntSupplier percentNew;                       // from the configuration, 0 switches back immediately
    private final Executor background;
    private final BiConsumer<Q, String> report;

    StranglerRoute(Function<Q, R> oldSystem, Function<Q, R> newService, Function<Q, String> customerOf,
                   IntSupplier percentNew, Executor background, BiConsumer<Q, String> report) {
        this.oldSystem = oldSystem; this.newService = newService; this.customerOf = customerOf;
        this.percentNew = percentNew; this.background = background; this.report = report;
    }

    /** Only for reading: a write must never be carried out in both systems. */
    R read(Q query) {
        if (bucket(customerOf.apply(query)) < percentNew.getAsInt()) {
            try {
                return newService.apply(query);
            } catch (RuntimeException e) {
                report.accept(query, "new service failed: " + e.getMessage());
                return oldSystem.apply(query);                  // the old one is still there
            }
        }
        R answer = oldSystem.apply(query);
        background.execute(() -> compare(query, answer));       // customers do not wait for it
        return answer;
    }

    private void compare(Q query, R expected) {
        try {
            R actual = newService.apply(query);
            if (!Objects.equals(expected, actual)) report.accept(query, "different: " + expected + " / " + actual);
        } catch (RuntimeException e) {
            report.accept(query, "new service failed: " + e.getMessage());
        }
    }

    /** 0 to 99, always the same for a customer, so that nobody jumps back and forth. */
    static int bucket(String customer) { return Math.floorMod(customer.hashCode() * 0x9E3779B9, 100); }
}
```

## TABLE This or that
| Situation | Use | Reason |
| One team, new product | Modular monolith | Quick, boundaries later |
| Many teams block each other | Services per area | Independent |
| One part with extreme load | Take out only this one | Small effort |
| Old system, no standstill possible | Strangler | Step by step |
| Two services always change together | Merge | False boundary |

## TEXT Level 4: Architect
Every service has a fixed price: pipeline, monitoring, on-call duty, updates, access rights. With twenty services, updating the framework is a project. As a rough guide: a team can look after a handful of services, and not twenty.

Decide on the common basics centrally (how do we log, how do we authenticate, how do we deliver) and leave the rest to the teams.

Draw the organisation next to the architecture. If the two do not fit together, one of them will change, and usually it is the architecture.

## TEXT A design decision
A company with 14 developers has a monolith, and deliveries take place every two weeks with much coordination. Option one: divide into 12 services. Option two: a modular monolith with automated delivery. Option three: take out just the search and leave the rest.

An analysis shows: 80 percent of the waiting time comes from manual tests and not from the code. The team chooses option two. After four months, it delivers daily. The search is taken out later, because its load is completely different. Twelve services would have meant that everybody looks after almost one each.

## LIST Common mistakes
- Cut by technical layers. Every change affects all. By business.
- Common database. Coupled for ever. Own data.
- Long synchronous chains. Slow, fragile. Copies, events.
- Everything at once. Years without a benefit. Step by step.
- Too small. More network than logic. Merge.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | When are services worthwhile? | Teams, load, failure |
| Working | How do you find the cut? | Business, data, changes |
| Advanced | What does fan-out do to latency? | 1 percent becomes 63 |
| Architect | How do you replace a monolith? | Strangler, data, comparison |

## LIST Remember
- Services solve problems of people.
- Few slips of paper between kitchens.
- Time adds up, availability is multiplied.
- Exactly one is in charge of the data.
- Merging is allowed.

# Questions

## CODE_OUTPUT MEDIUM
A page asks several services at the same time and waits for all of them. Each one is slow in 1 percent of the cases. What share of the pages is slow with 1, 10 and 100 services?
```java
import java.util.Locale;

public class Main {
    public static void main(String[] args) {
        for (int services : new int[] {1, 10, 100}) {
            System.out.printf(Locale.ROOT, "%.0f ", (1 - Math.pow(0.99, services)) * 100);
        }
    }
}
```
ANSWER: `1 10 63`. With 100 services, almost two thirds of all pages are affected, although each single one looks good at 99 percent.
WHY: The page is as slow as the slowest of its answers. That is why p99 and p99.9 of the internal services matter, even if they sound like rare exceptions. Remedies: fewer calls through own copies or combined queries, optional parts with a short time limit, and for reads a second request to another instance if the first has not answered after the usual p95 (hedged request), with an upper limit for such additional requests.

## MULTIPLE_CHOICE MEDIUM
Which observation most clearly indicates a distributed monolith?
OPTIONS:
( ) The services are written in different languages
( ) One service has considerably more load than the others
( ) The services exchange events through Kafka
(*) For most new functions, four services have to be changed and delivered in a fixed order
ANSWER: Independent delivery is the main benefit of services. If it is missing, you have the costs of distribution without its advantage.
WHY: Usually the boundaries follow technical layers instead of business areas, or several services use the same tables or a common library with business classes. The remedy is to move the boundary: merge what always changes together. Different languages and uneven load are, on the contrary, typical reasons for dividing.

## SCENARIO HARD
A 15-year-old booking system is to be replaced. The previous attempt, a complete rewrite, was cancelled after two years. How do you plan the second one?
ANSWER: No big switchover, but small steps that each bring a benefit and can be taken back.
- Put a router in front of the old system. At first, it passes on everything unchanged. This is a small, safe step, and from then on everything is possible.
- Choose the first part: useful, with few dependencies, and mostly reading, for example the programme. Not payment.
- Obtain data: read changes from the old database (change data capture), and keep an own copy from them.
- In the background, let the new service answer along, and compare the answers. The deviations show rules that nobody has documented.
- Then switch over 1, 10, 50, 100 percent of the customers, always with the same assignment and a switch for going back.
- Only then writing: per area, exactly one system is in charge. The other one gets copies.
- Really switch off and delete the old part. If this step is missing, you operate two systems for ever.
- After each part, decide whether the next one is worthwhile. It is a permissible result to leave a quiet remainder as it is.
WHY: The rewrite failed because it brought no benefit for two years, while the old system kept changing. Here, the first part is live after a few weeks, and the project can be stopped at any time without everything having been in vain.

# Subtopic: Fault tolerance design

# Lesson

## TEXT Big picture
With one server, a failure is an event. With a thousand components, something is broken at any moment. Fault tolerance does not mean preventing failures, but designing so that customers hardly notice them. The building blocks such as circuit breakers and time limits, and how to use them with Spring, are covered by the topic Microservices. This lesson takes a step back: how do you go through a design systematically and find its weak places? How does a small error become a total failure, although every part behaved correctly? And how do you make sure that the plan for an emergency really works? Large outages seldom have one cause. They are chains, and a good design interrupts them.

## TEXT Level 1: Basics
A ship has walls that divide its hull into chambers. If one is damaged, water runs into it, but the ship stays afloat. Nobody assumed that there would never be a leak. They planned what happens then.

But the walls only help if they are closed. And the crew must have practised. If the lifeboats have been painted over for years and no longer come loose, they only existed on paper. In software, that is the backup nobody has ever restored.

## TABLE Key terms
| Term | Meaning | Example |
| Redundancy | More than one | Three instances |
| Failure domain | What fails together | Zone, rack, version |
| Blast radius | How many are affected | 5 percent of customers |
| Cascade | One failure triggers the next | Repeats, overload |
| Graceful degradation | Continue with less | Without recommendations |
| Static stability | Continue without a change | Reserve is already running |
| Failover | Switch to the replacement | Second database |

## CODE First example
A time budget that is passed on. Without it, services keep working on answers that nobody is waiting for any more.
```java
import java.time.*;

record Deadline(Instant end) {
    static Deadline in(Duration duration, Clock clock) { return new Deadline(clock.instant().plus(duration)); }

    Duration left(Clock clock) { return Duration.between(clock.instant(), end); }

    /** Time for the next call: at most what is left, minus a reserve for our own work afterwards. */
    Duration forCall(Duration usual, Duration reserve, Clock clock) {
        Duration available = left(clock).minus(reserve);
        if (!available.isPositive()) throw new IllegalStateException("no time left, do not start the call");
        return available.compareTo(usual) < 0 ? available : usual;
    }

    /** Header for the next service: remaining milliseconds, not a time of day, as clocks differ. */
    String header(Duration reserve, Clock clock) {
        return Long.toString(Math.max(0, left(clock).minus(reserve).toMillis()));
    }
}
```

## STEPS Level 2: Working knowledge
Go through the design with a table. For each box and each line:
1. What happens if it is gone? If it is slow? If it answers wrongly?
2. How do we notice it, and after how many minutes?
3. What does the customer see?
4. What happens automatically, and what does a person have to do?

"Slow" is the most dangerous case. Something that is gone is noticed at once. Something slow holds threads and connections, and drags others along.

Build in this order:
5. Time limit for every call, with a budget passed on.
6. Limits for everything: queues, pools, number of simultaneous requests. Whatever has no limit will overflow at some point.
7. Repeat only at one level, only a few times, with a growing and random waiting time.
8. Separate: important and unimportant things do not share pools.
9. Reduced operation: decide with the business what may be missing.
10. Two of everything, in different failure domains.

Test it:
11. Switch off an instance in a load test. Then make a dependency slow.
12. Restore a backup once a month, and measure the time.

## DIAGRAM How a small error becomes a large one
Database -> Slow answers : one bad query
Slow answers -> Threads full : everybody waits
Threads full -> Health check fails : instance taken out
Health check fails -> More load per instance : fewer left
More load per instance -> Repeats : clients try again
Repeats -> Database : even more load

## TEXT Level 3: Advanced
Repeats multiply. If three levels each try three times, one click becomes 27 calls at the lowest level, and precisely when it is overloaded. So repeat at one level only, and set a budget: at most 10 percent of additional calls.

Independence is the assumption behind every calculation with nines, and usually it is false. Three instances with the same version have the same error. Two zones with the same configuration fail with the same wrong configuration. The most frequent common cause is your own change. So deliver in stages, first to one cell, and then wait.

Cells limit the damage: instead of one large system for everybody, ten small complete ones, each for ten percent of the customers. An error, a poisoned message or an overload affects one cell. The price is more effort in operation, and a very simple router in front.

Static stability: in an emergency, the system should not have to do anything new. If you want to start additional instances when a zone fails, you depend on starting working at that very moment, when everybody else is trying it too. If the reserve is already running, nothing has to happen.

Paths that are used only in an emergency are untested paths. A fallback that asks the main database directly when the cache fails can bring it down, and so make everything worse. Better to use the same way all the time, or to answer with less.

Beware of circular dependencies: if the tool for repairing needs the login that has just failed, nobody gets in. In several well-known large outages, this extended the repair by hours.

## CODE Production example
A budget for repeats: they help with single errors, and switch themselves off when everything is failing.
```java
import java.util.concurrent.Callable;
import java.util.function.Predicate;

final class RetryBudget {
    private static final int PER_RETRY = 10;                   // ten successful calls pay for one repeat
    private final int most;
    private int credit;

    RetryBudget(int mostRetriesInARow) {
        this.most = mostRetriesInARow * PER_RETRY;
        this.credit = most;
    }

    private synchronized void earn() { credit = Math.min(most, credit + 1); }

    private synchronized boolean spend() {
        if (credit < PER_RETRY) return false;
        credit -= PER_RETRY;
        return true;
    }

    /** At most one repeat per call, and none at all if too many calls are failing. */
    <T> T call(Callable<T> work, Predicate<Exception> temporary, Runnable pause) throws Exception {
        try {
            T result = work.call();
            earn();
            return result;
        } catch (Exception e) {
            if (!temporary.test(e) || !spend()) throw e;
            pause.run();                                       // random waiting time, for example 50 to 150 ms
            return work.call();
        }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Single errors in the network | One repeat with a budget | Helps, no avalanche |
| Dependency is down for longer | Circuit breaker, reduced operation | Do not wait |
| Zone fails | Reserve that is already running | Nothing has to start |
| Error in a new version | Stages, cells | Few affected |
| Data deleted by mistake | Backup, point in time | A replica deletes along |

## TEXT Level 4: Architect
Fault tolerance costs money, and complexity is itself a source of errors. Ask about each measure: which failure does it prevent, how often does that occur, what does it cost us? A second region against an outage every five years may be too much, a tested backup never is.

Practise in the open: a day on which you deliberately switch something off, announced, with everybody at the table. The first time, something always goes wrong, and that is the benefit.

After each disturbance, ask which wall was missing, and not who was to blame.

## TEXT A design decision
The recommendation service was slow for ten minutes, and the entire shop stood still. Option one: make the recommendation service more reliable. Option two: a time limit of 200 milliseconds and a pool of its own, and without an answer, the box is empty. Option three: switch to loading recommendations separately from the browser.

Option one makes the case rarer, but not harmless. The team chooses option two immediately and option three in the next month. After that, the slow service is switched on deliberately in the test, and the purchase continues without anybody noticing.

## LIST Common mistakes
- Repeating at every level. 27 times the load. One level.
- Queue without a limit. Memory full, everything old. Limit.
- Fallback never tested. Fails in an emergency. Practise.
- Same version everywhere at once. All broken together. Stages.
- Backup never restored. Perhaps unusable. Monthly.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you avoid a single point of failure? | Two, separate domains |
| Working | Why is slow worse than gone? | Threads, cascade |
| Advanced | What is static stability? | Nothing has to happen |
| Architect | How much is enough? | Failure, frequency, cost |

## LIST Remember
- Something is always broken.
- Slow is worse than gone.
- Everything needs a limit.
- Repeat at one place only.
- What has not been practised does not work.

# Questions

## CODE_OUTPUT MEDIUM
The browser, the gateway and the service each try up to three times if there is an error. The database is overloaded and answers every query with an error. How many queries does one click cause?
```java
public class Main {
    static int queries = 0;

    static boolean database() { queries++; return false; }
    static boolean service() { for (int i = 0; i < 3; i++) if (database()) return true; return false; }
    static boolean gateway() { for (int i = 0; i < 3; i++) if (service()) return true; return false; }

    public static void main(String[] args) {
        for (int i = 0; i < 3; i++) if (gateway()) break;
        System.out.println(queries);
    }
}
```
ANSWER: `27`, that is 3 times 3 times 3.
WHY: Each level looks sensible on its own. Together, they turn an overload into a total failure, and keep it going even when the original reason has disappeared. Only repeat at one level, usually the one directly above the unreliable call, or the outermost. The others pass the error on and say whether repeating makes sense (`Retry-After`, 503 as opposed to 400). A budget of about 10 percent additional calls limits the damage if somebody forgets it.

## MULTIPLE_CHOICE HARD
Your service runs in three zones and needs six instances at peak. Which distribution is statically stable if one zone fails?
OPTIONS:
( ) Two per zone; if one fails, autoscaling starts two new ones
( ) Six in one zone, and the others empty as a reserve
(*) Three per zone, nine in total; if one fails, six remain
( ) Two per zone, and the others raise their time limits
ANSWER: After the failure, exactly the necessary number is still running, without anything having to be started, detected or switched over.
WHY: With autoscaling, there are several minutes with too little capacity, and at this moment, all customers of the provider are requesting new machines in the remaining zones. Perhaps there are none. The price is 50 percent more instances in normal operation. With four zones, it would be only a third more. Whether this is worth it depends on what a few minutes of failure cost at peak.

## SCENARIO HARD
After a disturbance of 5 minutes in the database, it is fine again, but the shop remains unreachable for another 40 minutes. The database is running at 100 percent load, although there are not more customers than usual. What is happening, and how do you get out of it?
ANSWER: This is a metastable failure: the system keeps itself down. During the disturbance, requests have piled up, clients repeat, caches have expired, and connections are being re-established. This additional load is now greater than what the database can cope with, so answers are again too late, and are repeated again.
- Get out: reduce the load drastically, not a little. Let only 10 percent of the requests through at the edge, for example with a waiting room or a limit, and switch off repeats and background jobs.
- Empty queues whose contents nobody is waiting for any more. Working on outdated requests is wasted effort.
- Let the caches fill up, and then open up in steps: 10, 25, 50, 100 percent.
- Restarting everything at once usually makes it worse, since then all caches are empty.
- Prevent: a retry budget, a random part in waiting times, limited queues in which the newest requests are served first when overloaded, passing on deadlines so that nobody works for clients that have long gone, load shedding from a certain number of simultaneous requests.
- Practise: in a load test, stop the database for 5 minutes, and measure how long it takes to recover without help.
WHY: The trigger and the reason for the duration are two different things. Whoever only looks for the trigger will find a healthy database and not understand why nothing works.

# Subtopic: API design best practices

# Lesson

## TEXT Big picture
You can change code at any time. You cannot change an interface that strangers use. Every field you publish is a promise that you will keep for years. How REST works, with resources, status codes and paging, is covered by the topic REST API. This lesson takes the perspective of design: how do you find an interface that fits the tasks of its users instead of your tables? How do you keep it changeable? How do you deal with operations that take minutes, with many objects at once, and with messages to foreign systems? And what does a developer you will never meet need so that they can work with it on a Sunday evening without asking anybody?

## TEXT Level 1: Basics
Think of a restaurant menu. It shows what guests can order, in their words. It does not show in which cupboard the flour is, or that the kitchen was rebuilt last year.

If the kitchen changes, the menu stays the same. If a dish disappears, this is announced, and regular guests are told what comes instead. And a good menu states what it costs, what is in it, and what to do if you have an allergy. A bad interface is a look into the store cupboard: everything is there, but the guest has to cook for themselves.

## TABLE Key terms
| Term | Meaning | Example |
| Contract | What is promised | OpenAPI file |
| Compatible change | Nobody notices | New optional field |
| Breaking change | Clients fail | Field renamed |
| Idempotency key | Protection from duplicates | UUID in the header |
| Long-running operation | Order, then ask | 202 and address |
| Webhook | Server calls the client | booking.cancelled |
| Sunset | Date of switching off | Header, documentation |

## CODE First example
An operation that takes longer: accept, give an address, report progress, and link to the result.
```http
POST /exports HTTP/1.1
Idempotency-Key: 5f0c0f6e-6f0e-4c43-9b1e-0d6c4c1c7a11
Content-Type: application/json

{ "type": "bookings", "month": "2026-11" }

HTTP/1.1 202 Accepted
Location: /exports/e81
Retry-After: 5

{ "id": "e81", "status": "running", "progress": 0 }

GET /exports/e81 HTTP/1.1

HTTP/1.1 200 OK

{ "id": "e81", "status": "done", "progress": 100,
  "result": { "url": "/exports/e81/file", "expiresAt": "2027-01-06T00:00:00Z" } }
```

## STEPS Level 2: Working knowledge
Begin with the user:
1. Write down three tasks: "A partner wants to sell a ticket." Write the calls they would like to make. Only then think of your tables.
2. Have somebody else use the draft before you build it. An example with curl is enough.

Names and forms:
3. One word for one thing, everywhere. Not customer here and user there.
4. Points in time in UTC in ISO format, amounts in the smallest unit with the currency, ids as text.
5. Statuses as words and not as numbers. Say in the documentation that new ones may be added.
6. Lists always in an object, never as a bare array. Then a cursor can be added later.

Errors:
7. One form for all: machine-readable code, understandable text, affected field, trace id.
8. Say what the caller can do.

Stay changeable:
9. Adding is allowed: new optional fields, new addresses. Taking away, renaming, or making something stricter is not.
10. Publish as little as possible. What nobody knows, nobody needs.
11. Announce, measure who still uses it, contact them, and only then switch off.

Several at once:
12. An address for many objects, with a result per entry, and a clear upper limit.

## DIAGRAM Life of an interface
Tasks of users -> Draft : with examples
Draft -> Contract : OpenAPI, review
Contract -> Version 1 : published
Version 1 -> Additions : compatible
Additions -> Version 2 : only if necessary
Version 2 -> Switch off version 1 : announced, measured

## TEXT Level 3: Advanced
Tolerant readers: clients should ignore unknown fields. Say so explicitly, and test it by delivering an additional field in the test environment. New values in a status are the most frequent hidden break: a client with a fixed enum fails.

Version in the address (/v1), in a header, or by date for each customer? In the address is visible and simple. By date, as with Stripe, is comfortable for customers, but costs a layer of conversions. More important than the form is having to do it rarely. An interface with version 9 has planned badly.

Webhooks are an interface in the opposite direction, with the same duties. Sign them, so that the receiver recognises you, with a point in time against repeating. Deliver at least once and with an id. Repeat with growing intervals over days. Offer a list of events to fetch, for the case that somebody was unreachable for a long time. And check the destination addresses, since otherwise somebody will enter an internal address of your network (SSRF).

Partial success: with 100 entries, 3 of which are wrong, is everything refused or are 97 carried out? Both are possible, but it must be stated. For all or nothing, 4xx. For individual results, 200 with a list containing a status per entry.

REST, GraphQL or gRPC? REST for the public and for resources. GraphQL if many different interfaces need different sections of the same data, with the price of difficult caching and limits. gRPC between your own services with high load.

AI agents are a new type of user. They read the description literally. Clear names, good error texts and small, complete operations help them just as they help people.

## CODE Production example
Sign and check webhooks: with a point in time, comparison in constant time, and two valid keys during a change.
```java
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

final class WebhookSignature {
    private static final Duration TOLERANCE = Duration.ofMinutes(5);

    /** Header: t=1767225600,v1=hex. The time is part of what is signed. */
    static String sign(String body, String secret, Instant now) {
        long time = now.getEpochSecond();
        return "t=" + time + ",v1=" + HexFormat.of().formatHex(hmac(time + "." + body, secret));
    }

    /** body: exactly as received, before any JSON parser. secrets: the new and, for a while, the old one. */
    static boolean isValid(String body, String header, List<String> secrets, Instant now) {
        try {
            Map<String, String> parts = new HashMap<>();
            for (String part : header.split(",")) {
                String[] pair = part.split("=", 2);
                if (pair.length == 2) parts.put(pair[0].strip(), pair[1].strip());
            }
            long time = Long.parseLong(parts.getOrDefault("t", ""));
            byte[] received = HexFormat.of().parseHex(parts.getOrDefault("v1", ""));
            if (Duration.between(Instant.ofEpochSecond(time), now).abs().compareTo(TOLERANCE) > 0) return false;   // old
            boolean valid = false;
            for (String secret : secrets) valid |= MessageDigest.isEqual(hmac(time + "." + body, secret), received);
            return valid;
        } catch (IllegalArgumentException | DateTimeException | ArithmeticException e) {
            return false;                                      // malformed header
        }
    }

    private static byte[] hmac(String text, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(text.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);                // every Java has it
        }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Takes longer than a few seconds | 202 and an address | No timeout |
| Partner wants to know about changes | Webhook, plus a list | Instead of asking |
| Many screens, different sections | GraphQL or a BFF | One call per screen |
| Internal, much load | gRPC | Compact, typed |
| Public | REST with OpenAPI | Everybody can do it |

## TEXT Level 4: Architect
Interfaces are products. They need an owner, users who are asked, figures on usage, and an end. Internal ones too, only with shorter periods.

Set guidelines for all teams, short and checked by machine: a linter for OpenAPI in the pipeline finds a different form of errors before anybody has to discuss it.

The most expensive decision is what you publish too early. "We will add this when somebody asks" is a good answer. Taking something back takes years.

## TEXT A design decision
Partners need the bookings of a whole month, up to 500,000 entries. Option one: a page size of 500,000. Option two: paging with a cursor. Option three: an export as an operation, with a file at the end.

Option one ends in timeouts. With option two, a partner makes 1,000 calls, and if something changes in the meantime, the figures no longer fit together. The team chooses option three: a fixed cut-off date, a compressed file, available for a week. Option two remains for the screen, where people look at the first pages.

## LIST Common mistakes
- Tables published one to one. Every change breaks something. Tasks.
- Lists as a bare array. Cannot be extended. Object.
- Error only as text. Program cannot react. Code.
- Webhook without a signature. Anybody can send. HMAC.
- Switched off without measuring. Customers fail. Look, inform.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What makes an interface good? | Tasks, uniform, errors |
| Working | What is a breaking change? | Taking away, stricter |
| Advanced | How do you design long operations? | 202, address, webhook |
| Architect | How do you switch something off? | Announce, measure, contact |

## LIST Remember
- The menu, not the store cupboard.
- Adding is easy, taking back is hard.
- One word for one thing.
- An error says what to do.
- Publish little, promise little.

# Questions

## MULTIPLE_CHOICE MEDIUM
Which change to a published interface is most likely to break existing clients, although nothing has been removed?
OPTIONS:
( ) A new optional field in the request
( ) A new address `/v1/vouchers`
(*) A new value `PARTIALLY_REFUNDED` in the field `status`
( ) A longer lifetime for the login token
ANSWER: Clients with a fixed enum or a `switch` without a default fail as soon as the first booking with the new value appears.
WHY: So state from the beginning that new values may be added, and what clients should do with unknown ones. In generated Java clients, Jackson throws an exception by default for unknown enum values, unless a default value is configured (`READ_UNKNOWN_ENUM_VALUES_USING_DEFAULT_VALUE`). If you know that clients are strict, deliver the value only to those who have asked for a new version, or keep the old status and add a second field `refund`.

## SCENARIO MEDIUM
Partners complain: "Your webhook reported a cancellation twice, and once not at all." Your service sends each event once, with a time limit of 5 seconds. What do you improve, and what must the partners do?
ANSWER: Both can hardly be avoided with networks, so the design must be able to deal with it.
- Twice: the partner processed it, but answered too late, or the answer was lost. Give every event a fixed `id`, and state in the documentation that delivery is at least once. The partner remembers the ids and ignores repeats.
- Never: the partner was unreachable, and there was no repeat. Repeat with growing intervals, for example over three days, and store events before sending (outbox).
- Recommend that partners only store the event and immediately answer with 200, and process it afterwards. Then five seconds are more than enough.
- Order: not guaranteed. Include a version or a point in time in each event, or only report "booking 7 has changed", and the partner fetches the current state.
- A list `GET /events?after=...`, with which a partner can catch up after a longer failure.
- Transparency: an overview for partners with attempts, status and a button "send again". Switch off permanently failing destinations, and inform the partner.
- Sign everything, so that nobody else can invent cancellations.
WHY: A webhook is a message queue across a company boundary. The same rules apply: at least once, idempotent receivers, and a way of catching up.

## CODING MEDIUM
An endpoint processes up to 100 entries at once. Write the logic so that one faulty entry does not affect the others. Per entry, the result should contain the position, a status and, in the event of an error, a machine-readable code. An empty list or more than 100 entries is an error of the entire request.
ANSWER: Check the frame first, then deal with each entry on its own and collect the results in the same order.
WHY: The position is necessary because the entries have no id yet. Unexpected errors are only reported as `internal`, as internal texts do not belong outside, and they are marked as repeatable. The answer has the status 200, because the request as a whole was processed. It must be documented prominently that the client has to look at each entry, as otherwise it will take 200 for "everything successful".
EXAMPLE:
```java
import java.util.*;
import java.util.function.Function;

class BatchEndpoint {
    static class Rejected extends RuntimeException {
        final String code;
        Rejected(String code) { super(code); this.code = code; }
    }

    record ItemResult(int index, String status, String id, String error, boolean retryable) {}

    static final int MOST = 100;

    static <T> List<ItemResult> process(List<T> items, Function<T, String> create) {
        if (items == null || items.isEmpty()) throw new Rejected("batch_empty");
        if (items.size() > MOST) throw new Rejected("batch_too_large");
        List<ItemResult> results = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            try {
                results.add(new ItemResult(i, "created", create.apply(items.get(i)), null, false));   // own transaction
            } catch (Rejected e) {
                results.add(new ItemResult(i, "rejected", null, e.code, false));
            } catch (RuntimeException e) {
                results.add(new ItemResult(i, "failed", null, "internal", true));                     // log the cause
            }
        }
        return results;
    }
}
```

# Subtopic: Geographic distribution

# Lesson

## TEXT Big picture
Light needs time. From Frankfurt to Sydney and back, a signal in the fibre is on its way for around a quarter of a second, and no optimisation changes this. Whoever has customers on several continents must bring something closer to them: files, calculations or data. That is easy for pictures, and hard for a bank balance. In addition, there are two other reasons for several regions: surviving the failure of an entire one, and laws that prescribe where data may be stored. This lesson shows the steps from the CDN to several active regions, what each costs, how users get to the right place, and how to practise switching over. Most systems need only the first two steps.

## TEXT Level 1: Basics
A publisher in Frankfurt has readers in Australia. Sending every book individually takes weeks. So there is a warehouse in Sydney with the popular titles: fast, and as books do not change, simple. That is a CDN.

But what about the customer's file? If it is in both places and both change it on the same day, which one is right? Either only one office is responsible for each customer, or they telephone before every change. That is the entire difficulty of several regions.

## TABLE Key terms
| Term | Meaning | Example |
| Region | Location with several zones | Frankfurt |
| Edge | Small locations near the users | Several hundred cities |
| RTT | Round trip time | 90 ms across the Atlantic |
| Anycast | One address, many places | The nearest answers |
| Home region | Is responsible for a customer | eu |
| RPO | How much data may be lost | 1 minute |
| RTO | How long until it runs again | 30 minutes |

## CODE First example
Physics as a lower limit: how fast can an answer be at best?
```java
import java.util.*;

public class Main {
    record Place(String name, double latitude, double longitude) {}

    static double kilometres(Place a, Place b) {
        double p1 = Math.toRadians(a.latitude()), p2 = Math.toRadians(b.latitude());
        double dp = p2 - p1, dl = Math.toRadians(b.longitude() - a.longitude());
        double h = Math.pow(Math.sin(dp / 2), 2) + Math.cos(p1) * Math.cos(p2) * Math.pow(Math.sin(dl / 2), 2);
        return 2 * 6371 * Math.asin(Math.sqrt(h));
    }

    /** Light in fibre: about 200 km per millisecond, there and back. Real routes take 1.5 to 2 times as long. */
    static long bestRoundTripMillis(Place a, Place b) { return Math.round(2 * kilometres(a, b) / 200); }

    public static void main(String[] args) {
        Place frankfurt = new Place("Frankfurt", 50.1, 8.7);
        for (Place other : List.of(new Place("Dublin", 53.3, -6.3), new Place("Virginia", 39.0, -77.5),
                new Place("Mumbai", 19.1, 72.9), new Place("Sydney", -33.9, 151.2))) {
            System.out.println(other.name() + ": at least " + bestRoundTripMillis(frankfurt, other) + " ms");
        }
    }
}
// Dublin: at least 11 ms
// Virginia: at least 66 ms
// Mumbai: at least 66 ms
// Sydney: at least 165 ms
```

## STEPS Level 2: Working knowledge
The steps, each with its price:
1. Several zones in one region. Protects against the failure of a data centre. Standard, inexpensive.
2. CDN for files, and also for public answers of the interface. Helps users everywhere, little effort.
3. End connections at the edge: TLS is set up nearby, and the way to the region uses connections that are already open. Often a third of the time is saved.
4. Read copies in other regions. Reading is fast, writing still goes to the home region.
5. A second region on standby. Protects against the failure of a region.
6. Several active regions with divided responsibility. Expensive, and a project for years.

Fewer round trips are often better than shorter ones:
7. A page that asks six times one after the other waits six times. Combine calls.

How do users get to the right region?
8. DNS by location or latency: simple, but answers are stored for minutes.
9. Anycast: the network leads to the nearest edge, and from there on it is your decision.

Emergency:
10. Agree on RPO and RTO with the business, and derive the technology from them.
11. Practise switching over, at least twice a year, for real.

## DIAGRAM Home region per customer
Customer in Sydney -> Edge Sydney : nearest place
Edge Sydney -> Files : answered immediately
Edge Sydney -> Region Sydney : home region ap
Edge Sydney -> Region Frankfurt : customer from eu
Region Frankfurt -> Region Sydney : copy for emergencies
Region Sydney -> Region Frankfurt : copy for emergencies

## TEXT Level 3: Advanced
Active in both, but who may change what? Three ways. Divide responsibility: each record has a home region, and others forward. No conflicts, and usually the right choice. Coordinate: a database with consensus across regions (Spanner, CockroachDB, Aurora DSQL), correct, but each write waits for the majority. Permit conflicts and resolve them: fast everywhere, but only suitable for data that can be merged.

Switching over is a decision with loss. With asynchronous copying, the last seconds are missing in the second region. If you switch over because of a short disturbance, you lose data unnecessarily. If you hesitate, the failure lasts longer. So a person usually decides, with a prepared, tested procedure that only needs one command.

The old region must not continue to write when it comes back. An increasing number per term of office (epoch) helps: every write carries it, and the store refuses older ones.

Hidden common dependencies are the most frequent reason why a second region does not help: login, DNS, a registry for images, or a control centre exists only in one of them. In October 2025, a disturbance in AWS us-east-1 showed how many services depend on a single region, including some that ran elsewhere.

Law: personal data of EU citizens may only be transferred to other countries under conditions. This also concerns logs, backups, statistics and support access. A home region per customer makes this much easier.

Costs: traffic between regions is charged, and everything exists twice. Doubling the regions usually costs more than double, because of the additional work.

## CODE Production example
Where does a request go? The home region decides, the epoch prevents an old region from continuing to write.
```java
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

final class RegionRouter {
    record Assignment(String region, long epoch) {}
    record Route(String region, long epoch, boolean local) {}

    private final String here;
    private final AtomicReference<Map<String, Assignment>> homes;        // home -> who is in charge at the moment

    RegionRouter(String here, Map<String, Assignment> homes) {
        this.here = here;
        this.homes = new AtomicReference<>(Map.copyOf(homes));
    }

    /** Reading is answered nearby if a slightly older state is acceptable. Writing always goes to the one in charge. */
    Route route(String home, boolean write, boolean mayBeStale) {
        Assignment active = homes.get().get(home);
        if (active == null) throw new IllegalArgumentException("unknown home region " + home);
        String target = !write && mayBeStale ? here : active.region();
        return new Route(target, active.epoch(), target.equals(here));
    }

    /** A person decides. The table comes from a store with consensus, so there is only one truth. */
    void failOver(String home, String to) {
        homes.updateAndGet(old -> {
            Map<String, Assignment> next = new HashMap<>(old);
            next.compute(home, (key, now) -> new Assignment(to, now == null ? 1 : now.epoch() + 1));
            return Map.copyOf(next);
        });
    }
}

/** At the store: whoever comes with an old epoch was replaced and must not change anything any more. */
final class EpochGuard {
    private final Map<String, Long> highest = new ConcurrentHashMap<>();

    void check(String home, long epoch) {
        long current = highest.merge(home, epoch, Math::max);
        if (epoch < current) throw new IllegalStateException("epoch " + epoch + " was replaced by " + current);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Pictures, scripts, public pages | CDN | Large effect, little effort |
| Page needs six calls | Combine, BFF | Fewer round trips |
| Region may fail for a day | Backups in a second one | Cheap |
| Back within minutes | Second region on standby | Expensive, practised |
| Customers and laws on several continents | Home region per customer | Clear responsibility |

## TEXT Level 4: Architect
Ask first which of the three reasons applies: speed, failure or law. Each leads to a different design. A CDN does not help against failure, and a standby region does not make anything faster.

Compare costs with risk. If a region fails for half a day every few years, what does that cost you? For many companies less than a second region per year.

If you decide on several regions, design them like cells: each one complete, the same version, delivered one after the other. Then a region also protects against your own mistakes, which are more frequent than earthquakes.

## TEXT A design decision
Customers in India complain about a slow shop, with the servers in Frankfurt. Option one: a second complete region in Mumbai. Option two: CDN, connections ended at the edge, and fewer calls. Option three: read copies in Mumbai.

Measuring shows: 2.6 seconds, of which 1.1 for pictures, and nine calls one after the other at 130 milliseconds each. The team chooses option two: pictures from the edge, the nine calls combined into two. The page takes 0.8 seconds. Option three is put on hold, and option one would have cost a year and solved the same problem.

## LIST Common mistakes
- Second region because of slow pictures. Too much. CDN.
- Writing in both without rules. Contradictions. Home region.
- Switching over never practised. Does not work. Twice a year.
- Common login in one region. Everything stands still. Find dependencies.
- Logs forgotten. Data in the wrong country. Check them too.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does a CDN do? | Nearby, files, stored |
| Working | How do you make it faster for Asia? | Measure, fewer round trips |
| Advanced | How do you avoid conflicts? | Home region, epoch |
| Architect | Is a second region worthwhile? | Reason, RPO, RTO, cost |

## LIST Remember
- Physics cannot be optimised.
- Fewer round trips before more regions.
- Exactly one is in charge of each record.
- Switching over must be practised.
- Speed, failure and law are three questions.

# Questions

## CODE_OUTPUT MEDIUM
A page makes several calls to a server far away. The round trip takes 130 milliseconds, the work on the server 20. What is printed?
```java
public class Main {
    static int oneAfterTheOther(int calls, int trip, int work) { return calls * (trip + work); }
    static int combined(int calls, int trip, int work) { return trip + calls * work; }

    public static void main(String[] args) {
        System.out.println(oneAfterTheOther(6, 130, 20) + " " + combined(6, 130, 20) + " " + oneAfterTheOther(6, 5, 20));
    }
}
```
ANSWER: `900 250 150`. Combining into one call brings 650 of the possible 750 milliseconds, without a single server in another region.
WHY: Over long distances, the number of round trips counts, and not the time on the server. In addition, setting up a new connection costs two to three round trips (TCP and TLS), so that HTTP/3, open connections and ending TLS at the edge help. On the developer's computer, next to the server, none of this is noticeable. Therefore test with an artificially delayed network.

## MULTIPLE_CHOICE HARD
Your second region is copied to asynchronously, with a lag of about 5 seconds. The first region is not reachable. An automatic mechanism switches over after 30 seconds. What is the greatest risk of this automatic mechanism?
OPTIONS:
( ) The DNS entry cannot be changed
( ) The second region has too few zones
( ) Users have to log in again
(*) If the first region is only unreachable and still working, both accept bookings, and in addition the last seconds are lost
ANSWER: This is a split brain: two regions consider themselves in charge. After the connection is restored, their data contradict each other, and seats have been sold twice.
WHY: Before switching over, it must be ensured that the old region no longer writes: through an epoch that the store checks, or a lease that expires by itself without contact. In addition, a short network disturbance should not trigger a loss of data. This is why many teams automate all the steps, but leave the decision to a person. Whoever wants to do it completely automatically needs a third location for a majority.

## SCENARIO HARD
Management asks after an outage at the cloud provider: "Why were we down for 7 hours, although we have a second region?" The switch was started after 2 hours and failed. What do you look at, and what do you propose?
ANSWER: A second region that has never been used is a hope and not a plan. First find out where the 7 hours went.
- 2 hours until the decision: who was allowed to decide, on the basis of which figures? Propose: a clear rule, for example "if the purchase is not possible for 20 minutes and the provider names no time, we switch", with a named person and a deputy.
- Why did it fail? Typical reasons: images are in a registry in the failed region, secrets or certificates were missing, the login service exists only once, quotas in the second region were too small, the configuration had drifted apart.
- Draw up a list of all dependencies and check each one: does this work if region A is gone? Including DNS, the pipeline, monitoring and the chat for on-call.
- Agree on RPO and RTO with management, together with the price: backups only (a day), minimal operation that is scaled up (an hour), full reserve (minutes).
- Create both regions from the same description, and deliver every version to both.
- Practise: twice a year for real, with customers, during the day. Even better, switch regularly, so that both are always in use.
- Also plan the way back. It is often more difficult than the way there.
WHY: The most important sentence for management: we paid for the second region, but not for the practice. Without it, the money is wasted.
