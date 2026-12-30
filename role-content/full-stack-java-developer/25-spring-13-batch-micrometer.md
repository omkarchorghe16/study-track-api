# Topic: Spring Framework and Spring Boot

# Subtopic: Spring Batch

# Lesson

## TEXT Big picture
At night, two million rentals are to be turned into invoices. A simple loop would do it, until it breaks off after 1.4 million. What now? Starting again creates duplicates, and nobody knows where it stopped. Spring Batch solves the dull but difficult part of such mass processing: it works in portions, saves after each one how far it has got, continues at this place after a failure, skips single broken records and keeps a record of every run. You only write what is to happen with one record.

## TEXT Level 1: Basics
Think of moving house. You do not carry each book singly, and not the whole library at once. You pack boxes. After each box, you make a tick on a list. If it starts to rain and you have to stop, you look at the list the next day and go on with the next box.

The box is the chunk, the list is the JobRepository, a single book is an item.

## TABLE Key terms
| Term | Meaning | Example |
| Job | The whole task | monthlyInvoices |
| Step | Section of it | Read, calculate, write |
| Chunk | Portion with one transaction | 500 records |
| JobParameters | Tell runs apart | month=2026-05 |
| JobInstance | Job plus parameters | Invoices for May |
| JobExecution | One attempt at it | Second attempt |
| Tasklet | Step without portions | Delete a file |

## CODE First example
A job with one step. The reader delivers numbers, the processor changes them, the writer gets a whole portion.
```java
@Configuration
class SquareJob {
    @Bean
    Job squares(JobRepository repository, Step squareStep) {
        return new JobBuilder("squares", repository).start(squareStep).build();
    }

    @Bean
    Step squareStep(JobRepository repository, PlatformTransactionManager transactions) {
        return new StepBuilder("squareStep", repository)
                .<Integer, Integer>chunk(3)
                .transactionManager(transactions)
                .reader(new ListItemReader<>(List.of(1, 2, 3, 4, 5)))
                .processor(number -> number * number)
                .writer(chunk -> System.out.println(chunk.getItems()))
                .build();
    }
}
```

## STEPS Level 2: Working knowledge
The course of a step with portions:
1. Begin a transaction.
2. Read records one by one until the portion is full.
3. Process each one. If the processor returns null, the record is dropped.
4. Write the whole portion at once.
5. Save the position in the same transaction and commit.
6. Repeat until the reader returns null.

What to set up:
7. Meaningful parameters. The same job with the same parameters can only be completed once.
8. A reader that can continue, for example JdbcCursorItemReader with a name and a fixed order.
9. In Spring Boot 4, use spring-boot-starter-batch-jdbc. The simple starter spring-boot-starter-batch keeps the records only in memory, and a restart cannot continue.

## DIAGRAM One portion
Reader -> Processor : one record each
Processor -> Chunk : collects 500
Chunk -> Writer : all at once
Writer -> Database : one transaction
Database -> JobRepository : position saved
JobRepository -> Reader : next portion

## TEXT Level 3: Advanced
After a failure, you start the job again with the same parameters. Batch recognises the instance, skips completed steps and continues in the failed one behind the last committed portion. The portion that failed is repeated in full. So a writer that calls something outside the database, for example sends mails, may do so twice.

If a parameter changes each time, for example the current time, each start is a new instance. Then it never continues but always starts from the beginning. Many examples on the internet do exactly this.

The state of a reader is only saved if Batch knows it as a stream. If the reader is wrapped in a lambda or returned as the simple ItemReader type, this may be lost: the job seems to continue but starts at the beginning. Return the exact class from the bean method.

Skipping is allowed for certain exceptions and only up to a limit. Without a limit, a job with 100 percent errors would be reported as successful. Record what was skipped, with a SkipListener.

The size of the portion is a trade-off. Small: many commits, slow. Large: long transactions, much memory, and more work lost after an error. Start with 100 to 1,000 and measure.

A fixed order needs a unique key. With "order by date" and equal dates, the order can differ after a restart: records are missing or come twice.

## CODE Production example
The step of an invoice job; the job around it looks as above. The month is a parameter, the reader can continue, broken records are skipped up to 100, and the unique key in the table prevents duplicates.
```java
record RentalSum(long customerId, int cents) {}
record Invoice(long customerId, String month, int cents) {}

@Configuration
class InvoiceJob {
    @Bean
    Step createInvoices(JobRepository repository, PlatformTransactionManager transactions,
                        JdbcCursorItemReader<RentalSum> sums,
                        ItemProcessor<RentalSum, Invoice> toInvoice,
                        JdbcBatchItemWriter<Invoice> invoices) {
        return new StepBuilder("createInvoices", repository)
                .<RentalSum, Invoice>chunk(500)
                .transactionManager(transactions)
                .reader(sums).processor(toInvoice).writer(invoices)
                .faultTolerant()
                .skip(IllegalArgumentException.class).skipLimit(100)
                .build();
    }

    @Bean
    @StepScope
    JdbcCursorItemReader<RentalSum> sums(DataSource db,
                                         @Value("#{jobParameters['month']}") String month) {
        return new JdbcCursorItemReaderBuilder<RentalSum>()
                .name("sums").dataSource(db)
                .sql("""
                        select customer_id, sum(cents) as cents from rental
                        where billing_month = ? group by customer_id order by customer_id
                        """)
                .queryArguments(month)
                .rowMapper((row, n) -> new RentalSum(row.getLong("customer_id"),
                        row.getInt("cents")))
                .build();
    }

    @Bean
    @StepScope
    ItemProcessor<RentalSum, Invoice> toInvoice(
            @Value("#{jobParameters['month']}") String month) {
        return sum -> {
            if (sum.cents() < 0) throw new IllegalArgumentException("negative sum");
            return sum.cents() == 0 ? null : new Invoice(sum.customerId(), month, sum.cents());
        };
    }

    @Bean
    JdbcBatchItemWriter<Invoice> invoices(DataSource db) {
        return new JdbcBatchItemWriterBuilder<Invoice>().dataSource(db)
                .sql("insert into invoice (customer_id, billing_month, cents) values (?, ?, ?)")
                .itemPreparedStatementSetter((invoice, statement) -> {
                    statement.setLong(1, invoice.customerId());
                    statement.setString(2, invoice.month());
                    statement.setInt(3, invoice.cents());
                }).build();
    }
}
```

## TABLE This or that
| Way | Strength | Choose when |
| One SQL statement | Fastest, simplest | The database can do it alone |
| @Scheduled with a loop | Little effort | Few records, repeatable |
| Spring Batch | Restart, skipping, records | Large amounts, files, proof needed |
| Kafka | Continuous | Data comes all the time |

## TEXT Level 4: Architect
First ask whether a mass run is needed at all. If each invoice arises when the event happens, there is no night run, no peak load and no time window that gets too short.

If there is one, it should not disturb the service for the customers. Run it as a program of its own, for example as a CronJob in Kubernetes, with its own limits for connections and memory.

For more speed there are several ways, in this order: improve the query, larger portions, several threads, partitions by ranges of the key. With several threads, the simple restart is lost, as there is no longer one position. Partitions keep it, since each has its own.

## TEXT A design decision
Every night, a partner delivers a file with 3 million rows, of which some are faulty. Option one: a script with COPY into PostgreSQL. Option two: own loop. Option three: Spring Batch.

The team combines: COPY into an intermediate table, then Spring Batch checks and transfers in portions. Loading is fast, faulty rows are recorded with their reason, and after a failure it continues.

## LIST Common mistakes
- Current time as a parameter. Never a restart. Month or date of the task.
- Order without a unique key. Records missing or double. Order by the primary key.
- Mails in the writer. Sent twice after an error. Only create tasks.
- Skipping without a limit. Errors remain hidden. Limit and listener.
- Records only in memory. No continuing. Starter with JDBC.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a chunk? | Portion, one transaction |
| Working | How does the restart work? | Same parameters, last commit |
| Advanced | What can happen twice? | Actions outside the transaction |
| Architect | When not Spring Batch? | One SQL statement, events |

## LIST Remember
- Portion, commit, position.
- Same parameters mean the same task.
- Completed is completed.
- The failed portion is repeated.
- Skip only with a limit.
- Look first whether SQL is enough.

# Questions

## CODE_OUTPUT HARD
The writer fails in the first run as soon as a portion contains the 5, in the second run no longer. The reader saves its position. Both runs are started with `day=1`. What does each run write, and what happens at a third start with `day=1`?
```java
new StepBuilder("numbers", repository)
        .<Integer, Integer>chunk(3)
        .transactionManager(transactions)
        .reader(numbersFrom1To7)
        .writer(chunk -> {
            if (firstRun && chunk.getItems().contains(5)) throw new IllegalStateException();
            System.out.println(chunk.getItems());
        })
        .build();
```
ANSWER: First run: `[1, 2, 3]`, then status FAILED. Second run: `[4, 5, 6]` and `[7]`, status COMPLETED. The third start is refused with a `JobInstanceAlreadyCompleteException`.
WHY: The first portion was committed together with its position. The second is repeated in full, including the 4, which had no error itself. As the parameters are the same, all starts belong to the same instance, and this can only be completed once. With `day=2`, everything would begin again.

## CODING MEDIUM
Write a step that transfers customers in portions of 200. Customers without a mail address are left out. An `IllegalArgumentException` should not stop the step, but at most 50 times.
ANSWER: The processor returns `null` for records that are to be left out: this is a filter and not an error. For errors, the step is made fault tolerant, with the exception and a limit.
WHY: Batch counts both separately, as `filterCount` and `skipCount`. After the run you can see whether records were left out intentionally or were broken. With the 51st error the step fails, which is intended: then something fundamental is wrong.
EXAMPLE:
```java
record Customer(long id, String email) {}

@Configuration
class CustomerTransfer {
    @Bean
    Step transferCustomers(JobRepository repository, PlatformTransactionManager transactions,
                           ItemStreamReader<Customer> source, ItemWriter<Customer> target) {
        return new StepBuilder("transferCustomers", repository)
                .<Customer, Customer>chunk(200)
                .transactionManager(transactions)
                .reader(source)
                .processor(customer -> customer.email() == null ? null : customer)
                .writer(target)
                .faultTolerant()
                .skip(IllegalArgumentException.class)
                .skipLimit(50)
                .build();
    }
}
```

## SCENARIO HARD
The nightly invoice job fails at 3:10 after 1.4 of 2 million records, because the database was briefly not available. The person on call starts it again, and it begins at zero. Many customers get two invoices. Which causes do you look for, and what do you change?
ANSWER: The restart should have continued. Two gaps come together: no continuing, and no protection against duplicates.
- Check the parameters: is the current time passed at the start? Then each start is a new instance. Only the month belongs there.
- Check the JobRepository: does it lie in the database, or only in memory?
- Check the reader: does it have a name, is it known as a stream, and does it read in a fixed, unique order?
- Unique index over customer and month in the invoice table. Then a duplicate is impossible, whatever the job does.
- Do not send in the job, but create tasks for sending, which have a status of their own.
- Treat short failures with a limited retry.
- Write instructions for the restart, and practise it: stop a test run in the middle, start again, compare the result.
- For the customers affected: find the duplicates by customer and month, cancel and inform.
WHY: A restart that has never been tested does not work in an emergency. The unique index is the most important single measure, as it does not depend on the behaviour of the job.

# Subtopic: Observability with Micrometer

# Lesson

## TEXT Big picture
A customer reports that paying was slow last night. Without measurements, you can only guess. Observability means that you can answer questions about the inside of a running system from outside, even questions nobody thought of before. There are three sources: metrics show that something is wrong and since when, traces show where the time was spent, and logs show what exactly happened. Micrometer is the common interface for this in Spring: you measure once, and the numbers go to Prometheus, Datadog or another system.

## TEXT Level 1: Basics
Think of a car. The speedometer and the temperature display show numbers all the time: these are metrics. The navigation system shows the route travelled with the times: this is a trace. The logbook contains single events in words: these are the logs. If the temperature rises, you look at the route and then into the logbook.

In the bike rental, a metric shows that payments take longer, a trace shows that the bank is the cause, and the log names the error.

## TABLE Key terms
| Term | Meaning | Example |
| Meter | One measurement | rentals.started |
| Tag | Property for dividing it | city=berlin |
| Registry | Collects all meters | PrometheusMeterRegistry |
| Observation | One measurement for metric and trace | payment |
| Trace | Way of a request through services | One id |
| Span | Section of it | Call to the bank |
| Percentile | Limit for a share of the requests | p95 = 400 ms |

## CODE First example
A counter with a tag. Micrometer returns the same meter for the same name and tags, so you may ask for it each time.
```java
@Component
class RentalMetrics {
    private final MeterRegistry registry;

    RentalMetrics(MeterRegistry registry) { this.registry = registry; }

    void started(String city) {
        registry.counter("rentals.started", "city", city).increment();
    }

    void paymentTook(Duration time, String result) {
        registry.timer("payment.time", "result", result).record(time);
    }
}
```

## STEPS Level 2: Working knowledge
How it is set up:
1. Add the Actuator and the registry for your system, for example micrometer-registry-prometheus.
2. Release the address prometheus in the settings, but not for the public.
3. Prometheus fetches the numbers every 15 to 60 seconds and stores them.
4. Requests, connection pool, memory and garbage collection are measured without any work of your own.
5. Add numbers of the business: rentals, payments, cancellations.
6. Give all of them common tags such as application and environment.

What to look at first for each service:
7. How many requests, how many errors, how long do they take.
8. For each resource: how busy is it, and is anybody waiting for it.

## DIAGRAM From the measurement to the alarm
Application -> Micrometer : measures
Micrometer -> Prometheus : is fetched
Micrometer -> Tracing system : sends spans
Prometheus -> Grafana : shows
Prometheus -> Alarm : limit exceeded
Alarm -> Person on call : calls

## TEXT Level 3: Advanced
Each combination of tag values creates a time series of its own. A tag with the customer number creates one per customer, and memory fills up, first in your application, then in Prometheus. Only use values from a small, fixed set. This also applies to addresses: take the pattern, not the address with the number in it.

The average hides trouble. If 95 requests take 50 ms and 5 take 4 seconds, the average is about 250 ms, and no customer has experienced that. Look at percentiles. But you must not calculate an average from the percentiles of several instances: the result is wrong. Publish a histogram instead, then Prometheus can calculate the percentile for all instances together. This costs many series: a timer has 3 without and around 70 with a full histogram. So switch it on only for important ones, or set a few limits yourself.

A gauge does not hold its object. If nobody else keeps it, the garbage collection removes it and the gauge shows NaN. So the object must be a field of a bean.

A counter starts again from zero after a restart. So never look at the value itself but at its increase, in Prometheus with rate().

In other threads, the connection to the trace is lost, unless the context is passed on. In Spring Boot, a ContextPropagatingTaskDecorator as a bean does this for the executors.

## CODE Production example
One observation creates a timer and a span at once. The provider is a tag with few values; the number of the order goes only into the trace, where many different values do no harm.
```java
record Order(long id, String provider, int cents) {}

interface PaymentGateway { String pay(Order order); }

@Service
class PaymentService {
    private final PaymentGateway gateway;
    private final ObservationRegistry observations;

    PaymentService(PaymentGateway gateway, ObservationRegistry observations) {
        this.gateway = gateway;
        this.observations = observations;
    }

    String pay(Order order) {
        return Observation.createNotStarted("payment", observations)
                .lowCardinalityKeyValue("provider", order.provider())
                .highCardinalityKeyValue("order.id", String.valueOf(order.id()))
                .observe(() -> gateway.pay(order));
    }
}

@Component
class OpenPayments {
    private final Queue<Order> waiting = new ConcurrentLinkedQueue<>();

    OpenPayments(MeterRegistry registry) {
        Gauge.builder("payments.waiting", waiting, Queue::size)
                .description("Payments not yet sent")
                .register(registry);
    }

    void add(Order order) { waiting.add(order); }
}
```

## TABLE This or that
| Source | Answers | Costs |
| Metric | Is something wrong, since when? | Low, independent of the load |
| Trace | Where is the time spent? | Medium, usually only a share |
| Log | What exactly happened? | High with many requests |
| Profiler | Which line needs the processor? | Low with JFR |

## TEXT Level 4: Architect
Begin with what the customer notices. Agree on a target, for example: 99.5 percent of payments succeed in less than two seconds, measured over 30 days. From this follows how many errors are allowed. An alarm goes off when this budget is used up too quickly, and not with each peak of the processor.

An alarm at night needs an action that somebody has to take now. Everything else belongs on a dashboard or in a ticket. Too many alarms lead to none being read.

Plan the costs. Metrics grow with the number of series, traces and logs with the load. A share of 5 to 10 percent of the traces is often enough, if all with errors are kept as well.

Use OpenTelemetry as the format for traces. Then the system behind it can be changed.

## TEXT A design decision
Percentiles of the response time are needed for 40 addresses, 6 instances and 4 status values. Option one: percentiles in the application. Option two: full histogram for all. Option three: histogram with six limits of its own for important addresses.

Option one cannot be combined across instances. Option two creates around 70,000 series. The team chooses option three: six limits around the target of two seconds are enough to see whether it is met.

## LIST Common mistakes
- Customer number as a tag. Memory full. Only small, fixed sets.
- Looking only at the average. Slow requests remain hidden. Percentiles.
- Gauge on a temporary object. Shows NaN. Keep it in a field.
- Actuator open to the public. Reveals the inside. Own port or protection.
- Alarm for each cause. Nobody reacts. Alarm for effects on the customer.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Metric, trace, log? | That, where, what |
| Working | Which numbers first? | Requests, errors, duration |
| Advanced | Percentiles of several instances? | Histogram, not an average |
| Architect | When does an alarm go off? | Target, budget of errors, action |

## LIST Remember
- Metrics show that, traces where, logs what.
- Tags only with few values.
- Percentiles instead of averages.
- The increase of a counter counts.
- Measure the business as well.
- Alarms need an action.

# Questions

## THEORY HARD
Six instances each report a p95 of their response time. A colleague calculates the average of the six values and calls it the p95 of the service. What is wrong with this, and how is it done correctly?
ANSWER: Percentiles cannot be averaged. An example: five instances have few, fast requests, the sixth has most of the traffic and is slow. The average looks good, although most customers wait. It is correct to add up the numbers per range: each instance publishes a histogram, that is how many requests were below 100 ms, 200 ms, 500 ms and so on. Prometheus adds the ranges of all instances and calculates the percentile from the sum with `histogram_quantile`.
WHY: In Micrometer, `publishPercentiles` calculates the finished value in the application, which cannot be combined. `publishPercentileHistogram` or limits of your own provide the ranges. The price is many more time series.

## CODING MEDIUM
Measure how long a call to a partner takes, divided by partner and result (`ok` or `error`). The exception must reach the caller. The number of time series must remain small.
ANSWER: Start a `Timer.Sample` and stop it in `finally`, with the result as a tag. Partner and result have few values. The order number and the message of the exception must not become tags.
WHY: Without the time of the failed calls, a time limit of 30 seconds would not be visible at all, although these calls are the slowest. If the message of the exception were a tag, each new text would create a new series.
EXAMPLE:
```java
@Component
class PartnerCalls {
    private final MeterRegistry registry;

    PartnerCalls(MeterRegistry registry) { this.registry = registry; }

    <T> T measure(String partner, Supplier<T> call) {
        Timer.Sample sample = Timer.start(registry);
        String result = "error";
        try {
            T value = call.get();
            result = "ok";
            return value;
        } finally {
            sample.stop(registry.timer("partner.call",
                    "partner", partner, "result", result));
        }
    }
}
```

## SCENARIO HARD
After a release, the memory of the service grows steadily, and Prometheus reports that fetching the numbers takes too long. The answer of `/actuator/prometheus` is 80 MB. What do you suspect, and how do you proceed?
ANSWER: A tag has very many different values, and each creates a time series that stays in memory until the restart.
- Find it: load the answer once and count the lines per name of the metric. The one with hundreds of thousands of lines is the cause. Its tags show which one varies, often a customer number, an address with a number or a message of an error.
- Compare with the release: which measurement was added?
- Immediately: switch off this metric by a `MeterFilter` or by `management.metrics.enable.<name>=false` and restart, or go back.
- Permanently: replace the value by a group, for example the kind of customer or the pattern of the address. The exact number belongs into the trace or the log.
- Protection: `MeterFilter.maximumAllowableTags` limits the number of values, and an alarm watches the number of series.
- Also delete the series in Prometheus, or wait until they expire.
WHY: The fault grows with the traffic. In a test with ten customers it is not noticed, in production it brings down first the service and then the monitoring, exactly when it is needed.
