# Topic: Microservices

# Subtopic: Observability

# Lesson

## TEXT Big picture
"The shop is slow." With one application, you open the log and look. With twenty services, the question is first of all: which one? Observability means that a system tells enough about itself for you to answer new questions without having to release new code first. It rests on three kinds of signals: metrics show that something is wrong, traces show where, and logs show why. Each alone is of limited use, and together they turn hours of searching into minutes. This group shows what each kind is good for, how they are connected by a common number, and how to be woken up only when somebody really has to do something.

## TEXT Level 1: Basics
Think of a visit to the doctor. First, temperature and pulse are measured: two numbers that show at once whether something is wrong. That is metrics. Then an X-ray shows where the problem is: that is the trace. And finally you tell exactly what happened: that is the log.

Nobody X-rays all healthy people every day, and nobody asks for a life story if the temperature is normal. Every tool has its place.

## TABLE Key terms
| Term | Meaning | Example |
| Metric | Number over time | Requests per second |
| Log | Single event with details | Payment refused |
| Trace | Way of one request | Over five services |
| OpenTelemetry | Common standard for all three | OTLP |
| SLI | Measured quality | Share of fast answers |
| SLO | Target for it | 99.5 percent in 30 days |
| Error budget | What may go wrong | 0.5 percent |

## CODE First example
The same event as three signals. The trace number connects them.
```text
metric   http_server_requests_seconds_count{uri="/bookings",status="500"} 42

trace    4bf92f3577b34da6a3ce929d0e0e4736
         gateway      POST /api/bookings        812 ms
           booking    POST /bookings            798 ms
             payment  POST /charges             751 ms   ERROR

log      {"@timestamp":"2026-12-30T18:02:11.480Z","log":{"level":"ERROR"},"service":{"name":"payment"},
          "message":"provider refused connection","traceId":"4bf92f3577b34da6a3ce929d0e0e4736","provider":"card-1"}
```

## STEPS Level 2: Working knowledge
Finding the cause of a disturbance:
1. An alarm or a customer reports a problem. Look at the dashboard: which service, since when?
2. Compare with changes: release, configuration, unusual traffic.
3. Open some slow or failed traces from this period. Where is the time lost?
4. From the trace, go to the logs of exactly this request by means of its number.
5. Correct or roll back. Rolling back comes first if a release was the cause.

Setting it up in Spring Boot 4.2:
6. Actuator and Micrometer supply metrics for HTTP, JVM and connection pools without any code.
7. The starter spring-boot-starter-opentelemetry sends metrics and traces via OTLP.
8. Structured logs: logging.structured.format.console=ecs.
9. The same attributes everywhere: service name, version, environment.

What every service shows on its dashboard:
10. Requests, errors, duration (RED).
11. Utilisation, waiting, errors of its resources such as pools and threads (USE).

## DIAGRAM From signals to the cause
Service -> Collector : OTLP
Collector -> Metrics store : numbers
Collector -> Trace store : samples
Collector -> Log store : events
Metrics store -> Alarm : target in danger
Alarm -> Trace store : which request
Trace store -> Log store : trace number

## TEXT Level 3: Advanced
Alarms should concern symptoms and not causes. "CPU at 90 percent" may be completely harmless. "2 percent of customers cannot pay" never is. An alarm at night is only justified if somebody has to act immediately. Everything else is a ticket for tomorrow.

An SLO makes this calculable. With a target of 99.5 percent, 0.5 percent may go wrong. If in one hour so many errors occur that the budget for a month would be used up in two days, wake somebody up. If it lasts three weeks, a ticket is enough. This is called burn rate, and it prevents alarms caused by single errors.

The budget also decides on the pace: if some is left, release boldly. If it is used up, stability comes first.

Costs: signals can cost more than the system itself. Metrics become expensive due to many different labels, logs due to their quantity, traces due to storing everything. So take samples of traces, reduce logs to what is useful, and never use unlimited values such as user numbers as labels.

A collector between services and stores decouples both: services only know OTLP, and the store can be changed without a release. It is also the right place for removing sensitive data.

Averages lie. With 99 requests at 10 ms and one at 10 seconds, the average is 110 ms, and nobody has experienced that. Look at percentiles.

## CODE Production example
Alarm according to the burn rate: a short and a long window must both be exceeded. So it reacts quickly, and ends quickly when the disturbance is over.
```java
import java.util.*;

/** target 0.995 means: 0.5 percent of requests may fail within 30 days. */
record Slo(double target) {
    Slo {
        if (target <= 0 || target >= 1) throw new IllegalArgumentException("target must be between 0 and 1");
    }

    /** 1 = the budget lasts exactly for the period, 14.4 = 2 percent of a month's budget within one hour. */
    double burnRate(long failed, long total) {
        return total == 0 ? 0 : (double) failed / total / (1 - target);
    }
}

class BurnRateAlarm {
    enum Reaction { NONE, TICKET, WAKE_SOMEBODY }

    record Window(long failed, long total) {}

    private final Slo slo;

    BurnRateAlarm(Slo slo) { this.slo = slo; }

    Reaction judge(Window fiveMinutes, Window oneHour, Window thirtyMinutes, Window sixHours) {
        if (both(fiveMinutes, oneHour, 14.4)) return Reaction.WAKE_SOMEBODY;      // gone in about two days
        if (both(thirtyMinutes, sixHours, 6)) return Reaction.TICKET;             // gone in about five days
        return Reaction.NONE;
    }

    private boolean both(Window shortOne, Window longOne, double limit) {
        return slo.burnRate(shortOne.failed(), shortOne.total()) >= limit
                && slo.burnRate(longOne.failed(), longOne.total()) >= limit;
    }

    /** Share of the budget still available, negative if exceeded. */
    double budgetLeft(Window month) {
        return 1 - slo.burnRate(month.failed(), month.total());
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| What belongs in a log line? | Logging |
| Too many logs, personal data? | Logging |
| Which numbers do I need? | Metrics |
| Percentile, histogram, label? | Metrics |
| Where is the time lost? | Distributed tracing |
| How does the number get through a queue? | Distributed tracing |

## TEXT Level 4: Architect
Define two or three targets per important process together with the business: "99.5 percent of bookings succeed, 95 percent within one second". Everything else, dashboards and alarms, follows from this.

Prescribe names and attributes for all services, and supply them in a common starter. Otherwise, comparing is impossible: one calls it user, the other customerId.

After each major disturbance, ask: which signal would have shown it earlier? And delete alarms to which nobody has reacted. A team that gets 50 alarms a day has none.

## TEXT A design decision
Every service has its own dashboard and alarms for CPU, memory and disk. In the last disturbance, 70 alarms went off, and it took two hours to find the cause. Option one: more dashboards. Option two: three SLOs for the purchase, alarms only for these, plus tracing. Option three: a tool that recognises anomalies automatically.

Option three evaluates the same confusing signals. The team chooses option two. The old alarms become displays that are looked at when searching.

## LIST Common mistakes
- Alarms for causes. Many false ones. Symptoms of the customer.
- Averages. Hide the slow ones. Percentiles.
- Signals without a common number. Long search. Trace number.
- Collecting everything. Expensive. Samples and limits.
- Every service with its own names. Not comparable. Standard.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | The three signals? | Metrics, traces, logs |
| Working | How do you look for an error? | From that to where to why |
| Advanced | What is an error budget? | SLO, burn rate |
| Architect | When is somebody woken up? | Customer affected, act now |

## LIST Remember
- That, where, why.
- One number connects everything.
- Alarm on symptoms.
- Percentiles instead of averages.
- Fewer alarms, better ones.

# Subtopic: Observability › Logging

# Lesson

## TEXT Big picture
A log is the diary of an application. While developing, a readable line on the screen is enough. In operation, with twenty services and thousands of lines per second, nobody reads them any more: a machine searches them. So the requirements change. A line must consist of fields and not of a sentence, it must carry the trace number, and it must not contain anything that data protection forbids. And there must not be too many of them, since a log in which everything is written is worth as little as one in which nothing is. This lesson shows what a good line contains, how to choose the level, and how context gets into each line automatically.

## TEXT Level 1: Basics
Think of the shift book in a hospital. "Patient was not feeling well" helps nobody. "03:12, room 7, temperature 39.4, doctor informed, medicine given" helps the next shift immediately.

If every breath of every patient were recorded, nobody would find the important entry. And some things do not belong there at all, because many people can read the book.

## TABLE Key terms
| Term | Meaning | Example |
| Structured | Fields instead of text | JSON |
| Level | Importance | ERROR, WARN, INFO |
| MDC | Context for all lines | traceId |
| Correlation | Find lines that belong together | Same trace number |
| Sampling | Only a part | 1 of 100 |
| Redaction | Make unreadable | Card number |

## CODE First example
The same event as a sentence and with fields. Only the second can be searched for bookings over 100 euros.
```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class PaymentService {
    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    void refused(long bookingId, int cents, String reason) {
        log.warn("Payment for booking " + bookingId + " over " + cents + " refused: " + reason);     // hard to evaluate

        log.atWarn()
                .addKeyValue("bookingId", bookingId)
                .addKeyValue("amountCents", cents)
                .addKeyValue("reason", reason)
                .log("payment refused");                                                             // always the same text
    }
}
```

## STEPS Level 2: Working knowledge
Choosing the level:
1. ERROR: something is broken, and somebody has to look at it. If nobody has to, it is not an ERROR.
2. WARN: unusual, but dealt with, for example a repetition that succeeded.
3. INFO: important business events and starting and stopping. One to three lines per request.
4. DEBUG: details for searching, switched off in operation.

A good line:
5. A constant text, and what varies in fields. So equal events can be counted.
6. Numbers of the things concerned: booking, order.
7. An exception with its stack trace, as the last argument.
8. No passwords, tokens, card numbers, and no complete requests.

In Spring Boot:
9. logging.structured.format.console=ecs writes JSON. logstash and gelf are possible too.
10. With tracing, traceId and spanId are in every line automatically.
11. Write to the console. The platform collects it. No files in the container.
12. Change the level at runtime via /actuator/loggers, for one package and for a short time.

## DIAGRAM Way of a log line
Service -> Console : JSON with trace number
Console -> Collector on the node : reads along
Collector on the node -> Filter : remove, shorten
Filter -> Search store : for 14 days
Filter -> Archive : cheap, longer
Search store -> Person : searches by trace

## TEXT Level 3: Advanced
Log an error exactly once, where it is dealt with. "Log and throw on" at every level creates the same stack trace five times, and the search begins with the wrong one.

MDC is bound to the thread. If work is passed on to another one, the context is missing there. For executors it has to be transferred, for example with ContextPropagatingTaskDecorator in Spring. And it must be cleared at the end, since otherwise a thread from the pool carries the number of the previous customer into the next request.

Costs: writing is not free. If the text is put together although the level is switched off, processor time is wasted. The placeholder form or the fluent form avoids this. Expensive values are passed as a supplier.

An asynchronous appender decouples, but has a limited queue. If it is full, either lines are lost, or the application waits after all. Know which of the two is set.

Log injection: if an input contains a line break, an attacker can forge lines. With JSON this is solved, since special characters are escaped there.

Logs are not an audit trail. They may be lost, are deleted after days, and can be changed. Who changed which booking when belongs in a table, in the same transaction.

Metrics from logs are the expensive way to a number. Count directly with a counter.

## CODE Production example
Context for all lines within a block, transferred to other threads, always restored. The MDC of SLF4J works in this way.
```java
import java.util.*;
import java.util.concurrent.Callable;
import java.util.regex.Pattern;

class LogContext implements AutoCloseable {
    private static final ThreadLocal<Map<String, String>> CURRENT = ThreadLocal.withInitial(Map::of);
    private final Map<String, String> before = CURRENT.get();

    private LogContext(Map<String, String> additional) {
        Map<String, String> merged = new TreeMap<>(before);
        merged.putAll(additional);
        CURRENT.set(Map.copyOf(merged));
    }

    /** try (var ignored = LogContext.with("bookingId", "501")) { ... } */
    static LogContext with(String key, String value) { return new LogContext(Map.of(key, value)); }

    static Map<String, String> current() { return CURRENT.get(); }

    @Override public void close() {
        if (before.isEmpty()) CURRENT.remove(); else CURRENT.set(before);
    }

    /** For executors: takes the context of the submitting thread along. */
    static <T> Callable<T> carry(Callable<T> work) {
        Map<String, String> captured = CURRENT.get();
        return () -> {
            Map<String, String> previous = CURRENT.get();
            CURRENT.set(captured);
            try {
                return work.call();
            } finally {
                CURRENT.set(previous);
            }
        };
    }
}

class Redaction {
    private static final Pattern CARD = Pattern.compile("\\b(?:\\d[ -]?){12,18}\\d\\b");
    private static final Pattern BEARER = Pattern.compile("(?i)bearer\\s+[A-Za-z0-9._~+/=-]+");

    /** Safety net only: it is better not to log such things in the first place. */
    static String clean(String text) {
        return CARD.matcher(BEARER.matcher(text).replaceAll("Bearer ***")).replaceAll("****");
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| How many per minute? | Counter | Cheap, exact |
| Why did this one fail? | Log with trace number | Details |
| Who changed what? | Audit table | Reliable, permanent |
| Where is the time lost? | Trace | Durations included |
| Search during development | DEBUG for a package | Limited in time |

## TEXT Level 4: Architect
Specify the fields for the entire company: service name, trace number, event name, number of the thing. A common starter with this configuration costs a day and saves months.

Plan quantity and storage: 14 days searchable, a longer time cheaply in an archive, and personal data as briefly as possible. Per service, a budget of gigabytes per day helps to have the discussion before the bill arrives.

Log lines are read by programs too, for alarms and evaluations. So a constant event name is a contract, just like a field in an interface.

## TEXT A design decision
Logs cost 9,000 euros a month. 80 percent of them are INFO lines such as "request received" and "request finished". Option one: storage for only three days. Option two: replace these lines with metrics and traces, keep business events. Option three: a cheaper provider.

Option one also deletes what is important. The team chooses option two. One line per request remains, with duration and status, and for successful reading requests only one in fifty. The costs fall by two thirds.

## LIST Common mistakes
- Values in the text. Cannot be evaluated. Fields.
- Log and throw on. Same error five times. Once, where it is handled.
- Personal data and tokens. Incident. Numbers only.
- Everything as ERROR. Nobody looks any more. Only if somebody must act.
- MDC not cleared. Wrong customer in the line. try with close.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What are the levels for? | Importance, who acts |
| Working | What is the MDC? | Context per thread, clearing |
| Advanced | What happens with other threads? | Transfer, decorator |
| Architect | How do you control the costs? | Metrics, samples, budgets |

## LIST Remember
- Fields instead of sentences.
- Constant text, variable fields.
- Trace number in every line.
- One error, one entry.
- Nothing secret, nothing personal.

# Questions

## THEORY MEDIUM
Why is "log and rethrow" considered a bad habit? Where should an exception be logged?
ANSWER: Each level that catches, logs and throws on writes the same stack trace again. In the log, one error looks like five, statistics are wrong, and it is unclear which entry is the decisive one. It should be logged exactly once, where it is dealt with: in the global handler of the web layer, in the error handler of a consumer, or where a fallback is chosen. Levels in between throw on, or wrap it with additional context and the original as the cause.
WHY: Wrapping with context (`new BookingException("booking 501", e)`) gives the information that was intended by the additional log line, but without duplicating. An exception is the boundary of a service: there it may make sense to log before sending the answer.

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.concurrent.*;

public class Main {
    static final ThreadLocal<String> USER = new ThreadLocal<>();

    static void log(String text) { System.out.print("[" + USER.get() + "] " + text + "  "); }

    public static void main(String[] args) throws Exception {
        try (ExecutorService pool = Executors.newFixedThreadPool(1)) {
            pool.submit(() -> { USER.set("ada"); log("one"); }).get();
            pool.submit(() -> log("two")).get();
            USER.set("ben");
            log("three");
            pool.submit(() -> log("four")).get();
            pool.submit(() -> { USER.set("cleo"); try { log("five"); } finally { USER.remove(); } }).get();
            pool.submit(() -> log("six")).get();
        }
        System.out.println();
    }
}
```
ANSWER: `[ada] one  [ada] two  [ben] three  [ada] four  [cleo] five  [null] six  `. "two" and "four" run in the same pool thread, which still has the value of the first task. The value "ben" of the main thread does not reach the pool.
WHY: Both errors occur with the MDC in practice: wrong context because of missing clearing, and missing context in other threads. A wrong user in the log is worse than none, since it leads the search astray.

## MULTIPLE_CHOICE MEDIUM
Which log line is the best for operation?
OPTIONS:
( ) `log.info("Request: " + request)` with the complete request including headers
( ) `log.error("Something went wrong")`
( ) `log.error("Error for booking " + id + ": " + e.getMessage())`
(*) `log.atError().addKeyValue("bookingId", id).setCause(e).log("booking failed")`
ANSWER: Constant text for counting, the number as a field, and the exception with its stack trace.
WHY: The first writes tokens and personal data into the log. The second does not help anybody. In the third, the stack trace is missing, and with a `NullPointerException` the message may say little. In addition, each line has a different text, so that equal errors cannot be grouped.

## CODING HARD
In a disturbance, a service writes the same error 50,000 times a minute. Write a limiter: per event name, at most `limit` lines per minute, and when the next minute begins, report how many were suppressed. The time is passed in.
ANSWER: Per event, keep the current minute, the number written and the number suppressed. When the minute changes, the suppressed ones are returned as a notice.
WHY: During a disturbance, the logs must not become a disturbance themselves. The total number should be recorded with a counter in any case, so that nothing is lost for alarms. The map must be limited: the event name must be constant and must not contain user input, as otherwise it grows without end.
EXAMPLE:
```java
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

class LogLimiter {
    private static class Window { long minute; int written; int suppressed; }

    /** write: may this line be written? suppressedBefore: number from the previous window, usually 0. */
    record Decision(boolean write, int suppressedBefore) {}

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final int limit;

    LogLimiter(int limit) {
        if (limit < 1) throw new IllegalArgumentException("limit must be at least 1");
        this.limit = limit;
    }

    Decision check(String event, long nowMillis) {
        Window window = windows.computeIfAbsent(event, e -> new Window());
        synchronized (window) {
            long minute = nowMillis / 60_000;
            int before = 0;
            if (minute != window.minute) {
                before = window.suppressed;
                window.minute = minute;
                window.written = 0;
                window.suppressed = 0;
            }
            if (window.written < limit) {
                window.written++;
                return new Decision(true, before);
            }
            window.suppressed++;
            return new Decision(false, 0);
        }
    }
}
```

## SCENARIO HARD
During an audit, it is found that complete card numbers and email addresses of customers have been in the central log for months. 40 people have access. What do you do?
ANSWER: This is a security and data protection incident, not just a tidying task.
- Inform those responsible for security and data protection immediately. For card data, the rules of the card industry (PCI DSS) and reporting periods apply.
- Restrict access to the affected logs at once, and secure the records of who has accessed them.
- Stop the source: find the lines (complete requests, `toString` of objects), and correct them. As an immediate measure, a filter in the collector that makes card numbers unreadable.
- Delete or clean existing data, including archives, backups and copies in other systems, in agreement with those investigating.
- Permanently: types of their own for sensitive values whose `toString` returns only `****`; a rule in the review; an automatic test that sends a known test number through the system and searches for it in the log.
- Only numbers of customers in logs, and the name is looked up elsewhere if necessary.
- Limit storage and access according to need.
WHY: A filter alone is not enough, as it only recognises known patterns. The most reliable way is that sensitive values cannot get into a line at all.

# Subtopic: Observability › Metrics

# Lesson

## TEXT Big picture
A metric is a number that is recorded regularly: requests per second, duration, free connections. It costs very little, no matter how many requests there are, and that is its strength. A million requests become a few numbers. So metrics are the right thing for dashboards and alarms: they show within seconds that something is changing. What they cannot do is to explain why. This lesson shows the four kinds, why percentiles say more than averages, how histograms work, and which mistake turns a cheap metric into the most expensive part of the entire system: labels with too many values.

## TEXT Level 1: Basics
Think of the dashboard of a car. The mileage only ever increases: a counter. The speed goes up and down: a gauge. You do not see each individual revolution of the wheels, but at a glance you know whether everything is all right.

An average speed of 80 says little about a journey. You may have been in a traffic jam for an hour and then driven much too fast. The distribution tells you more.

## TABLE Key terms
| Term | Meaning | Example |
| Counter | Only increases | Requests |
| Gauge | Goes up and down | Free connections |
| Histogram | Counts per range | 100 to 250 ms |
| Percentile | Share below a value | 99 percent under 800 ms |
| Label or tag | Dimension | status=500 |
| Cardinality | Number of combinations | 5 URIs times 4 codes |
| Scrape | Collection at intervals | Every 15 seconds |

## CODE First example
Your own metrics with Micrometer. HTTP, JVM and connection pools are already measured by Spring Boot.
```java
import io.micrometer.core.instrument.*;
import java.time.Duration;
import java.util.function.Supplier;

class BookingMetrics {
    private final MeterRegistry registry;
    private final Timer provider;

    BookingMetrics(MeterRegistry registry, Supplier<Number> openReservations) {
        this.registry = registry;
        this.provider = Timer.builder("payment.provider.duration")
                .serviceLevelObjectives(Duration.ofMillis(200), Duration.ofMillis(500), Duration.ofSeconds(2))
                .register(registry);
        Gauge.builder("bookings.open", openReservations).register(registry);         // is asked when collecting
    }

    void booked(String channel) {                                                    // web, app, desk: few values
        registry.counter("bookings.confirmed", "channel", channel).increment();
    }

    <T> T callProvider(Supplier<T> call) { return provider.record(call); }
}
```

## STEPS Level 2: Working knowledge
Which metrics does a service need?
1. Per interface: number, share of errors, duration. For most questions this is enough.
2. Per dependency: the same from the caller's point of view.
3. Resources: connection pool (used, waiting), threads, memory, garbage collection.
4. Queues: length and age of the oldest entry.
5. Two or three business figures: bookings per minute. They notice what no technical metric shows.

Rules for labels:
6. Only values from a small, known set: method, status, channel.
7. Never a user number, email, booking number, full address or error text.
8. Paths as a pattern: /bookings/{id} and not /bookings/501.

Evaluating with Prometheus:
9. Never look at counters directly, but at their growth: rate(...[5m]).
10. Share of errors: growth of the errors divided by the growth of all.
11. Percentile over all instances: histogram_quantile over the summed ranges.

Expose via /actuator/prometheus, and not publicly.

## DIAGRAM From the service to the alarm
Service -> Registry : counts in memory
Registry -> Endpoint : current values
Endpoint -> Prometheus : every 15 seconds
Prometheus -> Dashboard : growth, percentiles
Prometheus -> Alarm rule : for 5 minutes
Alarm rule -> On-call person : act now

## TEXT Level 3: Advanced
Percentiles cannot be averaged. If instance A has a 99th percentile of 100 ms and B of 900 ms, 500 ms is not the value of both together. With histograms, this is possible: add the counts of the ranges, and then calculate the percentile. So use histograms for anything that runs on several instances.

A histogram is an estimate. With ranges of 100, 500 and 1,000 ms, the result can only lie roughly between them. Place limits where a decision is made, that is at the target of the SLO. Native histograms of Prometheus choose their ranges themselves and are more precise.

Cardinality multiplies: 50 paths × 5 status × 4 methods × 20 instances × 12 ranges are 240,000 time series, for a single metric. One label with a user number makes it millions, and the monitoring fails before the application does.

A counter begins at zero after a restart. The function rate recognises this, a difference calculated by yourself does not.

Collecting means polling: Prometheus asks. With short tasks that are finished before anybody asks, nothing is seen. For these, push with OTLP or a gateway.

Measure from the outside too. A service that receives no requests because the gateway is faulty shows perfect values. A synthetic request every minute notices it. And an alarm for "no data" belongs to every important metric.

The number of the trace can be attached to a measured value as an exemplar. From the peak in the diagram, one click leads to an example.

## CODE Production example
A histogram and the percentile from several instances. The numbers of the ranges can be added, finished percentiles cannot.
```java
import java.util.*;
import java.util.concurrent.atomic.AtomicLongArray;

class Histogram {
    private final double[] limits;                 // upper limits, increasing
    private final AtomicLongArray counts;          // the last one is for everything above

    Histogram(double... limits) {
        this.limits = limits.clone();
        this.counts = new AtomicLongArray(limits.length + 1);
    }

    void record(double value) {
        int index = 0;
        while (index < limits.length && value > limits[index]) index++;
        counts.incrementAndGet(index);
    }

    long[] snapshot() {
        long[] copy = new long[counts.length()];
        for (int i = 0; i < copy.length; i++) copy[i] = counts.get(i);
        return copy;
    }

    static long[] sum(List<long[]> instances) {
        long[] total = new long[instances.getFirst().length];
        for (long[] counts : instances) for (int i = 0; i < total.length; i++) total[i] += counts[i];
        return total;
    }

    /** Assumes an even distribution within a range, like histogram_quantile in Prometheus. */
    static double quantile(double q, double[] limits, long[] counts) {
        long total = Arrays.stream(counts).sum();
        if (total == 0) return Double.NaN;
        double rank = q * total;
        long below = 0;
        for (int i = 0; i < limits.length; i++) {
            if (counts[i] > 0 && below + counts[i] >= rank) {
                double from = i == 0 ? 0 : limits[i - 1];
                return from + (limits[i] - from) * (rank - below) / counts[i];
            }
            below += counts[i];
        }
        return limits[limits.length - 1];          // more is not known: choose higher limits
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Something happens | Counter | Growth can be calculated |
| Present state | Gauge | Goes up and down |
| Durations, sizes | Histogram | Percentiles over instances |
| Per customer | Log or trace, not a label | Cardinality |
| Short batch task | Push at the end | Nobody would collect |

## TEXT Level 4: Architect
A good dashboard answers one question per page. The first: is the customer all right? From there, it goes to the services and then to the resources. Sixty diagrams on one page answer nothing.

Choose names and labels once for all services. Do not end a name with created or total: Prometheus uses these endings itself. OpenTelemetry provides conventions for HTTP, databases and messages. Use them instead of your own.

Give each team a budget of time series, and measure it. The most expensive metrics are often those that nobody has ever displayed.

## TEXT A design decision
The target is "95 percent of bookings in less than one second". The present metric is an average per instance. Option one: alarm at an average above 800 ms. Option two: a histogram with a limit exactly at 1 s, and alarm on the share above it. Option three: store each duration in the log and evaluate it.

An average hides the slowest five percent. Logs are expensive and slow. The team chooses option two: the share below the limit is exact, since it corresponds to one range, and no estimated percentile is needed.

## LIST Common mistakes
- User number as a label. Millions of series. Trace or log.
- Averaging percentiles. Wrong number. Add histograms.
- Displaying a counter directly. Only a rising line. rate.
- Only from the inside. Failure of the entrance not seen. Synthetic request.
- No alarm if data is missing. Silence looks like health. absent.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Counter or gauge? | Only up, up and down |
| Working | Why percentiles? | Distribution, slow ones |
| Advanced | What is cardinality? | Multiplies, labels |
| Architect | What do you alarm on? | SLO, symptoms, no data |

## LIST Remember
- Cheap, no matter how many requests.
- Growth instead of counter reading.
- Percentiles from added histograms.
- Labels with few values.
- Silence is a signal too.

# Questions

## CODE_OUTPUT MEDIUM
What is printed?
```java
import java.util.*;

public class Main {
    static long percentile(List<Long> values, double p) {
        List<Long> sorted = values.stream().sorted().toList();
        return sorted.get((int) Math.ceil(p * sorted.size()) - 1);
    }

    public static void main(String[] args) {
        List<Long> millis = new ArrayList<>(Collections.nCopies(98, 10L));
        millis.add(2000L);
        millis.add(8000L);
        double average = millis.stream().mapToLong(Long::longValue).average().orElseThrow();
        System.out.println(average + " " + percentile(millis, 0.50) + " " + percentile(millis, 0.98) + " "
                + percentile(millis, 0.99) + " " + percentile(millis, 1.0));
    }
}
```
ANSWER: `109.8 10 10 2000 8000`. The average of about 110 ms does not match any single request. The median shows the usual case (10 ms), and only from the 99th percentile on do the slow ones become visible.
WHY: "One in a hundred" sounds little. If a page needs 50 calls, however, then about 40 percent of all page views contain at least one of the slowest one percent (1 - 0.99^50). So high percentiles are part of everyday life and not an exception.

## MULTIPLE_CHOICE HARD
Two instances report their 99th percentile: A 100 ms (with 9,900 requests), B 900 ms (with 100 requests). What is the 99th percentile over both?
OPTIONS:
( ) 500 ms, the average
( ) 108 ms, the average weighted by the number of requests
( ) 900 ms, the maximum
(*) It cannot be calculated from these figures; the distribution, for example as a histogram, is needed
ANSWER: A percentile contains no information about how the other values are distributed.
WHY: Both averages give a number that looks plausible and is simply wrong. The maximum would at least be an upper limit. With histograms with the same limits, the ranges are added, and then the percentile is determined from the sum. This is exactly what `histogram_quantile(0.99, sum by (le) (rate(...)))` does.

## CODING MEDIUM
Write a method that turns real paths into patterns, so that they are suitable as a label: numbers become `{id}`, UUIDs become `{uuid}`, and after at most `max` different patterns, everything further becomes `other`.
ANSWER: Replace part by part, and keep a limited set of the patterns seen.
WHY: Frameworks know the pattern of the mapping and use it automatically; in Spring, the label `uri` is `/bookings/{id}`. For your own clients or proxies, it has to be done by yourself. The upper limit protects against attackers who call random addresses and thus blow up the monitoring.
EXAMPLE:
```java
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

class PathLabel {
    private final Set<String> known = ConcurrentHashMap.newKeySet();
    private final int max;

    PathLabel(int max) { this.max = max; }

    String of(String path) {
        StringBuilder pattern = new StringBuilder();
        for (String part : path.split("\\?", 2)[0].split("/")) {
            if (part.isEmpty()) continue;
            pattern.append('/');
            if (part.matches("\\d+")) pattern.append("{id}");
            else if (part.matches("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")) pattern.append("{uuid}");
            else pattern.append(part);
        }
        String result = pattern.isEmpty() ? "/" : pattern.toString();
        synchronized (known) {
            if (known.contains(result)) return result;
            if (known.size() >= max) return "other";
            known.add(result);
            return result;
        }
    }
}
```

## THEORY HARD
A counter `bookings_confirmed_total` shows 15,000 at 12:00 and 200 at 12:05. How many bookings were there, and why should you use `rate()` or `increase()` instead of a simple difference?
ANSWER: The counter was reset, because the instance was restarted. The simple difference would be -14,800. `increase()` recognises every decrease as a restart and adds the values afterwards: at least 200 bookings, plus those between the last collection before the restart and the restart itself, which are lost.
WHY: Counters live in the memory of the process and are therefore not suitable for billing or exact business figures: these come from the database. For operation, the small loss does not matter. `rate()` also extrapolates to the edges of the period, so `increase()` can return a result such as 199.7.

## SCENARIO HARD
Since the last release, Prometheus has needed five times as much memory and has crashed twice. The new release contains a metric `search_requests_total` with the labels `query`, `user` and `status`. Explain, correct it, and prevent a repetition.
ANSWER: Every combination of labels is a time series of its own. Search terms and users are practically unlimited, so millions of series arise.
- Immediately: discard this metric when collecting (`metric_relabel_configs` with `drop`), so that the monitoring works again. This does not need a release of the service.
- Correct the code: remove `query` and `user`, keep `status`, and if required, add a rough label such as `result=empty|few|many`.
- What was the question behind it? "What do people search for?" belongs in an evaluation of events or in the log. "Which user has many errors?" is answered by traces or logs.
- Find the largest metrics by the number of their series, and check whether there are other such cases.
- Limits per target in Prometheus (`sample_limit`), so that a single service cannot endanger the monitoring. In Micrometer, `MeterFilter.maximumAllowableTags`.
- Alarm for the growth of the number of series, and a rule in the review: labels only from a known, small set.
WHY: Monitoring is needed most in a disturbance. It must not be able to be brought down by the services that it monitors.

# Subtopic: Observability › Distributed tracing

# Lesson

## TEXT Big picture
A customer waits four seconds for the confirmation. The request passed through the gateway, booking, prices, payment and two databases. Each service says: "I was fast." Tracing settles the dispute. Every request gets a number that travels along, and each station records when it began, when it finished and who called it. The result is a picture on which you see at a glance where the time went: a slow query, twenty calls one after the other, or a gap in which nobody did anything. This lesson explains how the number is passed on, how it survives a queue and other threads, and which requests are stored.

## TEXT Level 1: Basics
Think of a parcel with a tracking number. At every station it is scanned: 08:10 accepted, 09:30 in the van, 14:00 in the depot, two days nothing, then delivered. You see immediately where it was lying around.

If a station sticks on a new number, the trail breaks off. The parcel arrives, but nobody can say what happened before. So the most important rule is: pass on the number.

## TABLE Key terms
| Term | Meaning | Example |
| Trace | Whole way of a request | 4bf92f35... |
| Span | One section with a duration | SQL query, 40 ms |
| Parent | Who triggered this section | Booking to payment |
| Context | Trace, span and flags | traceparent |
| Propagation | Passing on the context | HTTP header |
| Sampling | Which ones are stored | 10 percent |
| Baggage | Own values that travel along | Tenant |

## CODE First example
The header that all have agreed on, and what is in it.
```java
record TraceParent(String traceId, String parentSpanId, boolean sampled) {
    /** version - trace (32 characters) - span (16 characters) - flags */
    static TraceParent parse(String header) {
        if (header == null || !header.matches("00-[0-9a-f]{32}-[0-9a-f]{16}-[0-9a-f]{2}")) return null;
        String[] parts = header.split("-");
        if (parts[1].matches("0+") || parts[2].matches("0+")) return null;       // all zeros are invalid
        return new TraceParent(parts[1], parts[2], (Integer.parseInt(parts[3], 16) & 1) == 1);
    }

    /** For the next call: same trace, but we are the parent now. */
    String toHeader(String ownSpanId) {
        return "00-" + traceId + "-" + ownSpanId + "-" + (sampled ? "01" : "00");
    }

    public static void main(String[] args) {
        TraceParent incoming = parse("00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01");
        System.out.println(incoming.toHeader("b7ad6b7169203331"));
        // 00-4bf92f3577b34da6a3ce929d0e0e4736-b7ad6b7169203331-01
    }
}
```

## STEPS Level 2: Working knowledge
Switching it on in Spring Boot 4.2:
1. Starter spring-boot-starter-opentelemetry.
2. management.opentelemetry.tracing.export.otlp.endpoint with the address of the collector.
3. management.tracing.sampling.probability: 0.1 by default, 1.0 for trying it out.
4. Incoming requests, calls with RestClient or WebClient, and Kafka (if activated) are recorded without further code.

So that the trail does not break off:
5. Always create clients from the builder supplied by Spring. A client created with new does not pass on the number.
6. For your own threads, use an executor that transfers the context.
7. With messages, the context is in the headers of the message. For Kafka, switch on observation in template and listener.

Reading a trace:
8. Look for the longest bar without children: that is where the time was spent.
9. Many equal short bars one after the other: N+1.
10. Gaps between bars: waiting for a thread, a connection or garbage collection.
11. Bars that could run at the same time but are one after the other.

## DIAGRAM Passing on the number
Gateway -> Booking : traceparent header
Booking -> Price : same trace
Booking -> Database : span with SQL
Booking -> Queue : in message headers
Queue -> Mail service : trace continues
Mail service -> Trace store : all spans
Booking -> Trace store : all spans

## TEXT Level 3: Advanced
Storing everything is expensive and unnecessary, as most requests are alike. With head sampling, the decision is made at the beginning, and everybody keeps to it. This is simple, but an error that occurs once in ten thousand requests is probably missed. With tail sampling, a collector waits until the trace is complete and then keeps all with errors, all slow ones and a few normal ones. This needs memory, and all parts of a trace must end up at the same collector.

In queues, parent and child do not fit well: if one consumer processes 500 messages from 500 traces at once, it has 500 parents. For this there are links, which refer to other traces.

Own spans make sense for sections that matter to the business or take time: "calculate discount". Not for every method. A trace with 3,000 bars is unreadable.

Attributes help when searching: booking number, tenant, version. In contrast to metrics, many different values are no problem here. Personal data and full SQL parameters do not belong in them, however.

Baggage travels with every call, including to foreign services. So do not put anything confidential in it, and remove it at the boundary.

Do not trust a traceparent from outside blindly: somebody could set the flag "store" for every request. At the edge, start a new trace, and link the old one if required.

Clocks differ by milliseconds. A child may therefore appear to begin before its parent.

## CODE Production example
Tail sampling: decide only when the whole trace is known. Interesting ones are always kept, normal ones as a sample.
```java
import java.util.*;

record Span(String traceId, String spanId, String parentId, String name, long startMillis, long endMillis, boolean error) {
    long duration() { return endMillis - startMillis; }
}

class TailSampler {
    enum Reason { ERROR, SLOW, SAMPLE, DROPPED }

    private final long slowMillis;
    private final int keepOneIn;

    TailSampler(long slowMillis, int keepOneIn) {
        this.slowMillis = slowMillis;
        this.keepOneIn = keepOneIn;
    }

    Reason decide(List<Span> trace) {
        if (trace.stream().anyMatch(Span::error)) return Reason.ERROR;
        long start = trace.stream().mapToLong(Span::startMillis).min().orElseThrow();
        long end = trace.stream().mapToLong(Span::endMillis).max().orElseThrow();
        if (end - start >= slowMillis) return Reason.SLOW;
        // from the number itself, so that every collector decides in the same way
        long number = Long.parseUnsignedLong(trace.getFirst().traceId().substring(16), 16);
        return Long.remainderUnsigned(number, keepOneIn) == 0 ? Reason.SAMPLE : Reason.DROPPED;
    }

    /** Time in which a span itself worked, without waiting for its children (which may overlap). */
    static long selfTime(Span span, List<Span> trace) {
        List<Span> children = trace.stream().filter(s -> span.spanId().equals(s.parentId()))
                .sorted(Comparator.comparingLong(Span::startMillis)).toList();
        long covered = 0;
        long until = span.startMillis();
        for (Span child : children) {
            long from = Math.max(child.startMillis(), until);
            long to = Math.min(child.endMillis(), span.endMillis());
            if (to > from) {
                covered += to - from;
                until = to;
            }
        }
        return span.duration() - covered;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Where is the time lost? | Trace | Durations and nesting |
| How often does it happen? | Metric | Complete numbers |
| Little traffic | Store everything | Cheap |
| Much traffic, rare errors | Tail sampling | Errors are kept |
| Code cannot be changed | OpenTelemetry Java agent | Without a release |

## TEXT Level 4: Architect
The benefit arises only when all take part. One service that does not pass on the number cuts the trail. So check it automatically: a test request through the entire system must result in one connected trace.

Use OpenTelemetry as the interface and not the library of a provider. Then changing the provider is a matter of configuration.

Traces show the real architecture: who really calls whom, and how often. This map is always up to date, unlike the one in the wiki. Use it when deciding on boundaries, and before switching something off.

## TEXT A design decision
Tracing is to be introduced for 25 services, some of them old. Option one: change all of them at once. Option two: the agent for the old ones, the starter for the new ones, beginning with the purchase process. Option three: only the gateway.

Option three shows only that something is slow, not where. Option one takes months. The team chooses option two. After two weeks, the purchase is completely visible, and the first finding is 38 identical queries for one page.

## LIST Common mistakes
- Client created with new. Trail breaks off. Builder of Spring.
- Own threads without context. New trace. Transfer it.
- 100 percent in production without thinking. Expensive. Samples.
- Span per method. Unreadable. Only important sections.
- Personal data as attributes. Incident. Numbers.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Trace and span? | Whole way, section |
| Working | How is the number passed on? | Header, builder, messages |
| Advanced | Head or tail sampling? | When decided, errors |
| Architect | How do you introduce it? | Standard, main process, agent |

## LIST Remember
- Pass on the number, everywhere.
- The longest bar without children is the culprit.
- Keep errors and slow ones.
- Many equal bars: N+1.
- Traces show the real architecture.

# Questions

## MULTIPLE_CHOICE MEDIUM
In a trace, `GET /bookings` takes 900 ms. Below it are 60 bars `SELECT film ...` of 12 ms each, one after the other. What is the most probable cause?
OPTIONS:
( ) The database is overloaded
( ) The network between service and database is interrupted
( ) The sampling rate is too high
(*) N+1: the film is loaded individually for each booking; one query for all would solve it
ANSWER: Each single query is fast. 60 × 12 ms are 720 ms, and that is most of the time.
WHY: No list of slow queries shows this pattern, since none is slow. In a trace, it is visible at first glance. Solution: `JOIN FETCH`, an entity graph, or `where id in (...)`.

## CODE_OUTPUT HARD
A section lasts from 0 to 100. Its children overlap in part. What is printed?
```java
import java.util.*;

public class Main {
    record Child(int from, int to) {}

    static int selfTime(int total, List<Child> children) {
        BitSet busy = new BitSet(total);
        for (Child child : children) busy.set(Math.max(0, child.from()), Math.min(total, child.to()));
        return total - busy.cardinality();
    }

    public static void main(String[] args) {
        System.out.println(selfTime(100, List.of(new Child(10, 40), new Child(50, 90))) + " "
                + selfTime(100, List.of(new Child(10, 60), new Child(20, 80))) + " "
                + selfTime(100, List.of(new Child(10, 60), new Child(95, 130))));
    }
}
```
ANSWER: `30 30 45`. In the first case, the children cover 30 + 40 = 70. In the second, they run in parallel and together cover 10 to 80, also 70, and not 110. In the third, only 5 of the last child count (95 to 100), so 100 - 55 = 45.
WHY: Whoever simply subtracts the durations of the children gets negative times with parallel calls. Children may also last longer than the parent, for example with asynchronous work that nobody waits for.

## THEORY MEDIUM
A trace ends at a certain service, although this one calls two others. Name three possible causes.
ANSWER: The HTTP client was created with `new` or a static method instead of the builder that Spring has prepared, and does not send a `traceparent`. The call takes place in another thread to which the context was not transferred, for example with `CompletableFuture.supplyAsync` without a suitable executor. A station in between, such as a proxy or a queue without observation, removes or ignores the header. Further ones: a different header format (B3 instead of W3C), or the called service does not send its data to the store.
WHY: How to find it: log the incoming headers in the called service. If the header is missing, the caller is to blame. If it is there but a new trace arises, the receiver is.

## CODING HARD
Write a method that puts together a readable tree from an unordered list of spans, indented by level, with the duration, children sorted by start. Spans whose parent is missing should be shown as roots with the note "(parent missing)". The spans are records with `id`, `parent` (null for the root), `name`, `start` and `end`.
ANSWER: Group by parent, then recursively output from the roots.
WHY: Missing parents are normal: a service did not send its data, or it has not arrived yet. If such spans were left out, one would search for a gap that is only in the display. A circle in the data would lead to endless recursion, so each span is output only once.
EXAMPLE:
```java
import java.util.*;

record Section(String id, String parent, String name, long start, long end) {}

class TraceTree {
    static String render(List<Section> sections) {
        Map<String, Section> byId = new HashMap<>();
        Map<String, List<Section>> children = new HashMap<>();
        for (Section s : sections) byId.put(s.id(), s);
        List<Section> roots = new ArrayList<>();
        for (Section s : sections) {
            if (s.parent() == null || !byId.containsKey(s.parent())) roots.add(s);
            else children.computeIfAbsent(s.parent(), p -> new ArrayList<>()).add(s);
        }
        StringBuilder out = new StringBuilder();
        roots.sort(Comparator.comparingLong(Section::start));
        for (Section root : roots) print(root, 0, root.parent() != null, children, new HashSet<>(), out);
        return out.toString();
    }

    private static void print(Section s, int level, boolean orphan, Map<String, List<Section>> children,
                              Set<String> seen, StringBuilder out) {
        if (!seen.add(s.id())) return;
        out.append("  ".repeat(level)).append(s.name()).append(' ').append(s.end() - s.start()).append(" ms")
                .append(orphan ? " (parent missing)" : "").append('\n');
        children.getOrDefault(s.id(), List.of()).stream()
                .sorted(Comparator.comparingLong(Section::start))
                .forEach(child -> print(child, level + 1, false, children, seen, out));
    }
}
```

## SCENARIO HARD
Tracing stores 1 percent of all requests, chosen at the gateway. Customers report rare errors when paying, about 20 a day. In the store, there is almost never a matching trace. What do you change without storing everything?
ANSWER: With 1 percent, an error has a probability of only 1 percent of being recorded. At 20 a day, that is one every five days.
- Tail sampling in the OpenTelemetry collector: keep all traces with errors, all above two seconds, and 1 percent of the rest.
- For this, the services must send everything to the collector, so set the rate in the services to 100 percent. The storage costs remain low, but network and collector get more load. Measure this first.
- All spans of a trace must reach the same collector: a first level that distributes by trace number, and behind it the deciding one.
- The waiting time (for example 30 seconds) must be longer than the slowest interesting request.
- As an interim solution: 100 percent for the path of payment, since this is only a small part of the traffic.
- Mark failed business results as errors too: "payment refused by the provider" often has status 200.
- Write the trace number into every error answer and every log line. Then, at least the logs of a reported case can be found, even without a trace.
WHY: Head sampling is suited to average behaviour, tail sampling to exceptions. Whoever is looking for rare errors must decide at the end.
