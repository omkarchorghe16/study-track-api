# Topic: Observability and Operations

# Lesson

## TEXT Big picture
A system is finished only when it can be run. Operations means keeping it useful day after day: seeing how it is doing, deciding how reliable it must be, and getting it back after a failure. For a long time, developers built a system and handed it over to another department, which knew only that "the server is green". With many connected services this no longer works. Being able to run a system has to be designed in, just like speed or security.

## TEXT Level 1: Basics
Think of driving a car. The dashboard shows speed, fuel and temperature: that is observability. The rule "never below a quarter of a tank" says when you must act: that is a service level objective. The spare wheel and the knowledge of how to change it are recovery.

A car without a dashboard drives too, until it suddenly stops.

Our example is a system that lets passengers buy train tickets on the phone.

## TABLE Key terms
| Term | Meaning | In the ticket system |
| Metric | A number over time | Tickets sold per minute |
| Log | A record of one event | Payment 77 refused |
| Trace | The path of one request through all services | Purchase of one passenger |
| SLO | The reliability goal | 99.9% of purchases succeed |
| Incident | A disturbance that users notice | No purchases since 8:10 |
| RTO and RPO | Longest downtime, largest data loss | 1 hour, 1 minute |

## STEPS Level 2: Working knowledge
How operation is built into a system:
1. Decide which few actions of the user must work: search, buy, show the ticket.
2. Measure for each how often it succeeds and how long it takes.
3. Set a goal for each together with the business.
4. Raise an alarm when the goal is in danger, not for every busy processor.
5. Give each request an id, so that its path can be followed.
6. Write down for each alarm what to do first.
7. Practise failures and restores before they are needed.

## DIAGRAM Seeing, deciding, repairing
Passenger -> Ticket system : buys
Ticket system -> Measurements : metrics, logs, traces
Measurements -> Goal : compared with SLO
Goal -> Person on call : alarm if in danger
Person on call -> Ticket system : repairs
Person on call -> Review : what did we learn?
Review -> Ticket system : improves

## TEXT Level 3: Advanced
Large systems are never completely healthy. Some part always has a problem that no user notices, because another takes over. So "is everything all right?" is the wrong question. The right one is: can the users do what they came for?

Failures with several causes are the normal case. A small change, a rare load and an old weakness meet. Searching for the one culprit misses the other two. Ask instead what made the failure possible, and what would have made it smaller.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do I see what is happening inside? | Observability |
| How reliable must it be, and when do we act? | Service levels and error budgets |
| What do we do when it breaks, or when everything is lost? | Incidents and disaster recovery |

## TEXT Level 4: Architect
The people who run a system are its users too. A design that is elegant but can be repaired by only one person is a bad design. Ask for each new part: who is woken up, what do they see, and what can they do?

The team that builds a service should also carry part of the responsibility for running it. It then builds differently, because it feels the consequences itself. This needs fair conditions: enough people, few alarms and time to remove causes.

## TEXT A design decision
Payment is done by an external provider. Is its failure our incident? Option one: no, we only inform. Option two: yes, and we build a second provider. Option three: yes, and passengers may get on with a reserved ticket and pay within a day.

The company chooses option three. For the passenger it does not matter whose fault it is. A second provider would cost more than the few hours of failure a year. The rule for late payment is a business process with a small loss. If the failures became more frequent, option two would be calculated again.

## LIST Common mistakes
- Adding monitoring after the start. The first incident is then a search in the dark. Plan it with the function.
- Watching only servers. Everything is green, but nobody can buy. Measure what the user does.
- A hundred alarms a day. Soon nobody looks. Keep those that demand action.
- Backups without a restore test. In an emergency they are incomplete. Practise regularly.

## LIST Remember
- Measure what users want to do.
- A goal turns figures into decisions.
- An alarm means: a person must do something now.
- Failures have several causes.
- Operation is part of the design.
- Practise before it becomes serious.

# Subtopic: Observability

# Lesson

## TEXT Big picture
Observability is the ability to understand from the outside what is happening inside a system, even with questions that nobody thought of in advance. In a single program, a developer could read one log file. When a purchase runs through ten services, ten files are no longer enough, and nobody can see how they belong together. Metrics, logs and traces, connected by a common id, show the whole path again.

## TEXT Level 1: Basics
A doctor has three kinds of information. The temperature curve shows that something is wrong and since when. The patient's story tells what happened in detail. An X-ray shows where exactly the problem is.

Metrics are the curve, logs are the story, and traces are the X-ray. You usually go in this order: the metric wakes you, the trace shows the place, the log explains the reason.

Our example is the purchase of a train ticket by phone.

## TABLE Key terms
| Term | Meaning | Small example |
| Metric | A number with time and labels | purchases_total{result="failed"} |
| Label | A property that divides a metric | Region, result |
| Cardinality | How many different series arise | 5 regions x 3 results = 15 |
| Structured log | A log entry with named fields | JSON with order and duration |
| Trace and span | The whole path, and one section of it | Purchase, and the payment in it |
| Context propagation | Passing on the trace id | Header traceparent |
| OpenTelemetry | An open standard for this data | One library, many tools |

## CODE First example
A log line as a sentence, and the same as fields. A person can read the first one. Only the second can be searched and counted, for example "all refused payments of the last hour by provider". The trace id leads to the whole path.
```text
Before:
  Payment for order 4711 failed after 2034 ms

After:
  {"time":"2026-05-04T08:12:09Z","level":"WARN","event":"payment_failed",
   "orderId":4711,"provider":"acme-pay","reason":"timeout",
   "durationMs":2034,"traceId":"4bf92f3577b34da6a3ce929d0e0e4736"}
```

## STEPS Level 2: Working knowledge
What a team sets up for each service:
1. For each interface the RED figures: rate, errors, duration.
2. For each resource the USE figures: utilisation, saturation, errors.
3. A few business figures, such as tickets sold per minute.
4. Structured logs with a trace id. No passwords, no card numbers, no names.
5. Traces over all services, with the same standard.
6. One dashboard per service that answers: is it well, and if not, since when and where?
7. Alarms only on what users feel.

When searching for an error, go from the outside to the inside: which users, since when, which service, which step, which change?

## DIAGRAM The way of the measurements
Phone app -> Ticket service : trace id begins
Ticket service -> Payment service : passes it on
Ticket service -> Collector : metrics, logs, spans
Payment service -> Collector : metrics, logs, spans
Collector -> Metric store : numbers
Collector -> Log store : events
Collector -> Trace store : selected paths
Metric store -> Dashboard : curves and alarms

## TEXT Level 3: Advanced
Cardinality is the cost trap of metrics. Each combination of labels is a series of its own. Region and result make a few dozen. If somebody adds the customer number, millions arise, and the metric store collapses. Such details belong in logs or traces.

Percentiles cannot be calculated later from averages. So services measure durations as histograms: they count how many requests fell into each range. Histograms of several servers can be added, and a percentile can be estimated from the sum.

Keeping every trace is expensive. Head sampling decides at the start, for example 1 percent; it is cheap but often misses the rare error. Tail sampling waits until the trace is complete and keeps those that were slow or faulty. It needs memory, because all sections of a trace must arrive at the same collector.

Context gets lost in unexpected places: at queues, thread pools and scheduled jobs. If a trace ends at the message queue, the id was not written into the message.

Measuring must not endanger the service. If the log store is down, the purchase must still work. Send in the background, limit the memory, and rather lose data than block.

## CODE Production example
The payment call as an experienced engineer observes it, with Micrometer. It is better than a log line, because it yields rate, errors and duration for the dashboard and a section in the trace, both with one definition. The order number goes only into the trace, since as a label it would create endless series.
```java
class ObservedPaymentClient {
    private final PaymentClient payments;
    private final ObservationRegistry registry;

    ObservedPaymentClient(PaymentClient payments, ObservationRegistry registry) {
        this.payments = payments;
        this.registry = registry;
    }

    Receipt pay(Order order) {
        return Observation.createNotStarted("payment.request", registry)
                // few values: becomes a label of the metric
                .lowCardinalityKeyValue("provider", payments.providerName())
                // unlimited values: only in the trace
                .highCardinalityKeyValue("order.id", String.valueOf(order.id()))
                .observe(() -> payments.pay(order)); // measures time and errors
    }
}
```

## TABLE This or that
| Aspect | Metrics | Logs | Traces | Profiles |
| Answers | How much, since when? | What exactly happened? | Where in the path? | Which line of code? |
| Cost grows with | Number of series | Amount of text | Number of requests | Few, by sampling |
| Kept for | Months to years | Days to weeks | Days | Days |
| Weak at | Single cases | Overview | Long-term trends | Several services |
| Choose when | Alarms and trends | Details of a case | Several services take part | A processor is busy |

## TEXT Level 4: Architect
Measurements can cost as much as the system itself. Decide what is kept, for how long, and who pays. Debug logs of a healthy service are rarely read. Good rules are: metrics for a long time, traces of errors completely and of successes rarely, logs only for a short time and with a purpose.

Unite the names before the tools. If one team writes "orderId" and another "order_no", no search over both works. Use the names of OpenTelemetry where they exist, and add a short list of your own. With the open standard, the tool can be changed later without touching all services.

Give new services everything from the beginning: a template with RED figures, logs, traces and a dashboard. No team should have to think about the first 80 percent.

Observability is also a source of personal data. Logs are read by many people and kept in several places. Decide which fields may be written, and check it automatically. The law on data protection applies to logs too.

## DIAGRAM Observability for many teams
Service template -> Forty services : built in
Forty services -> Collectors : one standard
Collectors -> Cleaning rules : remove personal data
Cleaning rules -> Short-term store : details, 14 days
Cleaning rules -> Long-term store : metrics, 13 months
Short-term store -> Team on call : search errors
Long-term store -> Capacity planning : trends
Team on call -> Service template : improve

## TEXT A design decision
The bill for logs has become higher than that for the servers. Option one: keep logs for only three days. Option two: write only errors. Option three: turn frequent entries into metrics, keep the details of errors and of one percent of successful purchases, and store the rest cheaply for 30 days without a quick search.

The team chooses option three. Three days are too short, since complaints often come after a week. Errors alone do not show what is different from a success. An analysis shows that two entries make up most of the amount: "request started" and "request finished". They become a metric. If a law demanded complete records of each purchase, these would belong in a separate, protected audit log.

## LIST Common mistakes
- Customer number as a label of a metric. The store becomes slow and expensive. Put it into logs and traces.
- Logs as sentences. Nobody can count them. Use fields.
- Alarms on causes such as "CPU at 80%". People are woken for nothing. Raise alarms on what users feel.
- A dashboard with 60 curves. In an emergency nobody finds the right one. Put five at the top.
- Personal data and tokens in logs. One leak exposes everything. Filter in the library and in the collector.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Metrics, logs, traces? | Which question each answers, an example |
| Working | What do you measure on a new service? | RED, USE, business figures, trace id |
| Advanced | What is high cardinality? | Series by combination, cost, where details belong |
| Architect | Observability for 40 teams | Standard, template, cost, data protection, ownership |

## LIST Remember
- The metric wakes you, the trace shows where, the log says why.
- Every request carries a trace id through all services.
- Labels need few values.
- Histograms can be added, percentiles cannot.
- Raise alarms on what users feel.
- Measuring must never stop the service.
- Unite names first, tools later.

# Questions

## THEORY EASY
What do the RED and USE methods measure, and where do you use each?
ANSWER: RED means rate, errors and duration, and is used for services: how many requests arrive, how many fail, how long do they take? USE means utilisation, saturation and errors, and is used for resources such as processors, disks and connection pools: how busy are they, how much is waiting, what fails? RED shows what users feel, USE helps to find the cause.
WHY: Saturation is the part that is forgotten most often. A pool with 100 percent utilisation may be fine; a growing queue in front of it is not.

## THEORY MEDIUM
What is cardinality, and why can one label bring down a metric system?
ANSWER: It is the number of different time series. Each combination of label values is a series that needs memory and an index. With 20 paths, 5 status classes and 10 servers there are 1,000. If a user id with a million values is added, up to a billion are possible. So labels must have few, limited values, and single ids belong in logs or traces.
WHY: A common hidden case is the path with a number in it, such as `/orders/4711`. Use the pattern `/orders/{id}` instead.

## MULTIPLE_CHOICE EASY
A purchase runs through eight services and is slow for some customers. Which data shows most directly in which service the time is lost?
OPTIONS:
(*) A trace of a slow purchase
( ) The average CPU load of all servers
( ) The log of the first service
( ) The number of purchases per minute
ANSWER: A trace shows each section with its beginning, duration and relation, so you see at once which one takes long and whether calls run one after another.
WHY: The figures show that something is slow, and logs of a single service show only its part. This assumes that all services pass on the trace id.

## THEORY MEDIUM
What is the difference between head sampling and tail sampling of traces?
ANSWER: With head sampling, the first service decides at the start, usually by chance, whether the trace is kept. It is simple and cheap, but rare errors are mostly missed. With tail sampling, a collector waits until the trace is complete, and then keeps, for example, all faulty and slow ones and a small part of the rest. It gives more useful data but needs memory and a way to bring all sections of a trace to the same place.
WHY: A mixture is common. In both cases metrics must be calculated from all requests and not from the kept traces, or the numbers are wrong.

## SCENARIO MEDIUM
Your team gets about 200 alarms a week, and most of them go away by themselves. Last week a real failure was overlooked. What do you do?
ANSWER: I go through the alarms of the last weeks and ask for each: did somebody have to do something at once, and did they? What needs no action is deleted or becomes an entry on the dashboard. Several alarms with one cause are combined. Alarms on causes, such as high CPU, are replaced by a few on what users feel, such as the share of failed purchases. Each remaining alarm gets a short instruction. After that, we look at the number once a week.
WHY: Raising the thresholds alone only delays the noise. Too many alarms are dangerous in themselves, because people learn to ignore them.

## SCENARIO HARD
Customers report that a purchase sometimes takes 20 seconds. All dashboards are green, with an average of 300 ms. How do you proceed?
ANSWER: The average hides rare cases, so I look at p99 and the maximum, and at the distribution. Then I search for traces over 10 seconds and compare them with fast ones: which section takes long, and what do they have in common, such as provider, region, app version, size of the order? If I find nothing, there may be a gap in the measuring: time before our first service, in the mobile network, or in a queue without a trace. In that case I also measure in the app. Afterwards the dashboard gets p99 and the share of purchases over 2 seconds.
WHY: One customer's time or order number is worth a lot, because the trace id can be found with it. It is therefore useful to show the user a short code with each error.

## THEORY HARD
A trace breaks off at the message queue. Why, and how do you repair it?
ANSWER: The trace context normally travels in a header of the HTTP call. In a queue there is none, unless the sender writes the context into the properties of the message and the consumer reads it there. I use the instrumentation of OpenTelemetry for this queue, or add the `traceparent` value myself. Since a consumer may process messages much later or in batches, a link to the original trace is often better than one very long trace.
WHY: The same thing happens with thread pools and scheduled jobs: the context hangs on the thread and is lost at the change. Libraries usually offer wrappers for this.

## CODING MEDIUM
Write a servlet filter in Java that takes or creates a request id, puts it into every log line and returns it to the caller. Make sure it does not stay on the thread.
ANSWER: The filter reads the header, accepts only harmless values, and otherwise creates a new id. It puts the id into the MDC of the logging library, so that every log line contains it, and into the response. In `finally` it removes the id.
WHY: Threads are reused. Without removing it, the next request would carry a foreign id. The check of the value prevents line breaks and huge texts from getting into the logs.
EXAMPLE:
```java
@Component
class RequestIdFilter extends OncePerRequestFilter {
    private static final String HEADER = "X-Request-ID";
    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String given = request.getHeader(HEADER);
        String id = given != null && SAFE.matcher(given).matches()
                ? given : UUID.randomUUID().toString();
        MDC.put("requestId", id);
        response.setHeader(HEADER, id);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove("requestId");
        }
    }
}
```

# Subtopic: Service levels and error budgets

# Lesson

## TEXT Big picture
A service level objective, SLO, says how reliable a service must be, as a number that users would agree with. Without it, two groups argue for ever: one wants new functions quickly, the other wants calm. The error budget turns the goal around: if 99.9 percent must succeed, 0.1 percent may fail. This small amount can be spent on releases, experiments and repairs. Google made this way of working known under the name site reliability engineering.

## TEXT Level 1: Basics
Think of pocket money. Parents and child agree on an amount per month. As long as something is left, the child decides freely. When it is gone, there is no discussion: wait until next month.

The error budget is this pocket money. As long as errors are left, the team may take risks. When it is used up, reliability comes first.

Our example is the purchase of train tickets by phone.

## TABLE Key terms
| Term | Meaning | Small example |
| SLI | The measured value: good events of all events | 99.93% of purchases succeeded |
| SLO | The goal for it, over a period | 99.9% in 28 days |
| SLA | A contract with consequences | Below 99.5% money is paid back |
| Error budget | What may fail: 100% minus the SLO | 0.1% of purchases |
| Burn rate | How fast the budget is used | 10 means ten times too fast |
| Rolling window | The last days, moving along | Last 28 days |

## CODE First example
From the goal to the budget. The third line is the number that the team works with. The last lines show what one incident costs.
```text
Goal (SLO):        99.9% of purchases succeed within 28 days
Purchases:         2,000,000 in 28 days
Error budget:      0.1% of 2,000,000        = 2,000 failed purchases

Incident on Tuesday:  50 minutes, 1,200 failed purchases
Used:              1,200 / 2,000            = 60% of the budget
Left:                800 failed purchases for the rest of the window
```

## STEPS Level 2: Working knowledge
How to introduce a service level:
1. Choose the few actions that matter most to users.
2. Say exactly what "good" means: "The purchase is confirmed within 3 seconds".
3. Decide where it is measured, as close to the user as possible, for example at the load balancer or in the app.
4. Measure for some weeks without a goal.
5. Set the goal together with product and operations: a little above the point where users begin to complain.
6. Agree in writing on what happens when the budget is used up.
7. Raise alarms by the burn rate.
8. Check goal and measure every few months.

Requests with wrong input by the user normally do not count as failures; those refused because of overload do.

## DIAGRAM The error budget decides
Purchases -> SLI : good of all
SLI -> Error budget : compared with goal
Error budget -> New functions : enough left
Error budget -> Stability work : used up
New functions -> Purchases : risk of errors
Stability work -> Purchases : fewer errors

## TEXT Level 3: Advanced
The burn rate makes alarms useful. If the budget of 28 days is used evenly, the rate is 1. A rate of 14.4 uses 2 percent of a 30-day budget in one hour; that is worth waking somebody. A rate of 1 over three days is a ticket for tomorrow. Two windows are combined: a long one shows that it matters, and a short one that it is still going on. So the alarm ends quickly when the problem is solved.

Services with little traffic are difficult. With 50 purchases a night, a single failed one is 2 percent. Use longer windows, artificial test purchases, or count hours instead of requests.

Averages over all users can hide a group. If the app fails completely for one region with 0.5 percent of the users, the overall figure still looks good. Look at important groups separately.

The goal of a service limits those that depend on it. If the purchase needs payment, seat and customer service, and each reaches 99.9 percent, the purchase cannot promise 99.95. Either the dependencies get better, or the purchase must be able to live without one.

An SLA is weaker than the SLO, on purpose. The internal goal warns before the contract is broken.

## CODE Production example
An alarm with two windows for Prometheus, as experienced teams use it. It is better than "error rate over 1 percent", because it is connected with the goal: it wakes somebody only when the budget is really in danger, and ends when the problem is over. The number 14.4 is the burn rate, 0.001 the allowed error share.
```yaml
groups:
  - name: ticket-purchase-slo
    rules:
      - record: purchase:error_ratio:rate1h
        expr: |
          sum(rate(purchases_total{result="failed"}[1h]))
            / sum(rate(purchases_total[1h]))
      - record: purchase:error_ratio:rate5m
        expr: |
          sum(rate(purchases_total{result="failed"}[5m]))
            / sum(rate(purchases_total[5m]))
      - alert: PurchaseBudgetBurnsFast
        expr: |
          purchase:error_ratio:rate1h > (14.4 * 0.001)
            and
          purchase:error_ratio:rate5m > (14.4 * 0.001)
        labels:
          severity: page
        annotations:
          summary: Purchases fail so often that the budget is gone in about 2 days
          runbook: https://docs.example/runbooks/purchase-errors
```

## TABLE This or that
| Aspect | SLI | SLO | SLA |
| Is | A measurement | An internal goal | A contract |
| Made by | Technology | Product, development, operations | Sales and legal |
| If missed | Nothing by itself | Priorities change | Money, right to cancel |
| Example | 99.93% | 99.9% | 99.5% |
| Choose when | You want to know | You want to steer | A customer demands a promise |

## TEXT Level 4: Architect
The SLO is a design tool. A goal of 99.5 percent allows a system with one database and a short maintenance at night. 99.95 percent demands several zones, automatic takeover and releases without interruption. So ask for the goal before you draw the boxes, and show the price of each level.

Do not aim higher than the user notices. The phone network, the Wi-Fi on the train and the phone itself fail more often than 0.01 percent. An additional nine in the data centre would be invisible and expensive.

Too good can be a problem as well. If a service has had no failure for years, others rely on it as if it were perfect. Google has described how it deliberately switches off an internal service for a short time when its budget is unused, so that nobody forgets that it may fail.

The agreement about the used-up budget is the heart of the matter. If nothing happens then, the SLO is decoration. The management must support it before the first case. Useful rules are mild and clear: no risky releases, first remove the main cause, with an exception that a named person must approve.

## DIAGRAM Goals along the chain
Passenger -> Ticket purchase : expects 99.9%
Ticket purchase -> Seat service : needs 99.95%
Ticket purchase -> Payment provider : contract 99.9%
Ticket purchase -> Late payment : if provider fails
Ticket purchase -> Recommendations : optional, 99%
Seat service -> Database in 3 zones : needs 99.99%

## TEXT A design decision
Sales wants to promise a business customer 99.99 percent. The measured value of the last year is 99.93. Option one: promise it and hope. Option two: promise 99.9, and work towards more. Option three: rebuild the system for 99.99 first.

The company promises 99.9 in the contract and sets itself 99.95 as an internal goal. 99.99 would allow about four minutes a month, which is less than one failed release. The rebuild with a second region would cost more than this contract brings. When several customers would pay for it, the calculation changes. A hospital that cannot admit patients without the system would be another case.

## LIST Common mistakes
- 100 percent as a goal. Each change is forbidden, and it is still missed. Choose a number that allows errors.
- Measuring what is easy: "server answers". Users see errors all the same. Measure their action.
- Thirty goals per service. Nobody knows which one counts. Take two or three.
- Taking the present value as the goal. A bad state becomes the norm, or a good one a burden. Ask what users need.
- No consequence for a used-up budget. The goal is ignored. Agree on the reaction in advance.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | SLI, SLO, SLA? | Measurement, goal, contract, an example |
| Working | Define an SLO for a search | User action, good, place, window, goal |
| Advanced | What is a burn-rate alarm? | Speed of use, two windows, page or ticket |
| Architect | How much availability do we need? | Cost of failure, dependencies, price per step |

## LIST Remember
- Measure the success of what users do.
- The goal lies where users begin to complain.
- What may fail is a budget that may be spent.
- Alarms follow the speed at which the budget burns.
- Dependencies limit what you can promise.
- The contract promises less than the internal goal.
- Agree on the consequence before the first case.

# Questions

## THEORY EASY
What is the difference between an SLO and an SLA?
ANSWER: The SLO is an internal goal, for example "99.9 percent of purchases succeed". If it is missed, the team changes its priorities. The SLA is a contract with a customer, for example 99.5 percent, with a consequence such as money back. The SLA should be weaker, so that the internal goal warns before the contract is broken.
WHY: Not every service needs an SLA; internal ones usually have none. But without an SLO, nobody knows whether the present state is good enough.

## MULTIPLE_CHOICE EASY
An SLO demands 99.9 percent successful requests. The service gets 10 million requests in the window. How many may fail?
OPTIONS:
( ) 1,000
(*) 10,000
( ) 100,000
( ) None, since every failure breaks the goal
ANSWER: The error budget is 0.1 percent of 10 million, which is 10,000 requests.
WHY: 1,000 would belong to 99.99 percent, 100,000 to 99 percent. An SLO without permitted failures would be 100 percent and would make every change impossible.

## THEORY MEDIUM
What makes a good service level indicator?
ANSWER: It describes something the user notices, it can be expressed as the share of good events of all events, and it is measured as close to the user as possible. "Share of searches that show results within one second, measured at the load balancer" is good. "CPU below 80 percent" is not, because users do not notice it, and it can be fine while everything fails.
WHY: Include the duration: an answer after 30 seconds is a failure for the user, even with status 200. The place of measuring matters too: what fails in front of it is missing from the figure.

## THEORY MEDIUM
What is an error budget policy, and why should it be agreed in advance?
ANSWER: It states what happens when the budget is nearly or completely used: for example, no risky releases, one or two people work on the main cause, and a named person approves exceptions. If it is agreed in advance by product, development and management, there is no fight in the moment of stress. The number decides and not the loudest voice.
WHY: Without such a rule, the SLO is only a figure on a dashboard. A rule that is too hard, such as a complete stop for a month, is ignored the first time it applies.

## SCENARIO MEDIUM
A service has an SLO of 99.9 percent and has reached 99.999 percent for a year. The team is proud. What do you say?
ANSWER: I congratulate them and ask whether this reliability was intended. The unused budget may mean that the team is too careful: releases too rarely, tests everything by hand, or runs expensive reserves. It could use the budget for more frequent releases or lower costs. I also check whether the measuring is right, because perfect figures sometimes come from measuring in the wrong place. And I look at who relies on this value by now, although only 99.9 is promised.
WHY: The aim is not as much reliability as possible, but the right amount. If users really need more, the goal should be raised, and then it should be done knowingly.

## SCENARIO HARD
The error budget has been used up in the first week of the month by a failure of the cloud provider. The product manager wants a release for an important campaign. The rule says: no risky releases. What do you do?
ANSWER: The cause does not change the situation of the users: they have already had many failures. But the rule should reduce risk and not punish. So I look at the release: how risky is it really? Can it be delivered in small steps, with a canary, a flag and a tested way back? If so, I would propose an exception with these conditions to the person named in the rule, and write it down. If it touches the purchase itself, I would rather propose moving the campaign or a part of the function. After that we examine why we had no protection against this failure.
WHY: Provider failures should count, because otherwise the figure no longer shows what users experience. If they are always taken out, nobody ever works on independence.

## THEORY HARD
Why does an alarm on the burn rate use two time windows?
ANSWER: The long window, for example one hour, makes sure that a considerable part of the budget has really been used, so a short jump wakes nobody. The short one, for example five minutes, makes sure that the problem still exists. Only when both exceed the threshold is there an alarm. When the problem is solved, the short window falls quickly, and the alarm ends, although the long one stays high for a while.
WHY: With only a short window, there are many false alarms; with only a long one, the alarm goes on for an hour after the repair. Several pairs are common: fast burning wakes somebody, slow burning creates a ticket.

## CODE_OUTPUT MEDIUM
A 30-day error budget is used up at a constant burn rate. What does this Python program print?

```python
def hours_until_empty(burn_rate, window_days=30):
    return window_days * 24 / burn_rate

print(hours_until_empty(1))
print(hours_until_empty(14.4))
print(round(1 * 14.4 / (30 * 24) * 100, 1))
```
ANSWER: It prints `720.0`, `50.0` and `2.0`. At a rate of 1, the budget lasts exactly the 30 days, which are 720 hours. At 14.4 it is empty after 50 hours, about two days. The last line shows that one hour at this rate uses 2 percent of the budget.
WHY: This is where the odd number 14.4 comes from: it was chosen so that 2 percent of the monthly budget is used within one hour.

# Subtopic: Incidents and disaster recovery

# Lesson

## TEXT Big picture
An incident is a disturbance that users notice and that needs a quick reaction. A disaster is its large form: a data centre is gone, or all data has been encrypted by attackers. In earlier times, companies relied on a few heroes who knew everything. That works until the hero is on holiday. Today a good reaction is a practised process with clear roles, and a restart is something that has been tried before it is needed.

## TEXT Level 1: Basics
When there is a fire, nobody discusses who should call the fire brigade. The way out is marked, the extinguisher hangs in a known place, and one person counts whether everyone is outside. Afterwards people ask how the fire started, and do not only look for somebody to blame.

Incident response is the fire drill. Disaster recovery is the plan for how the business goes on if the building has burned down.

Our example is the ticket system of a railway company.

## TABLE Key terms
| Term | Meaning | Small example |
| Incident commander | Leads, does not repair | Assigns tasks, decides |
| Mitigation | Making the harm stop | Going back to version 213 |
| Runbook | Instructions for a known case | "Payments fail: check first..." |
| Postmortem | Written review without blame | What made it possible? |
| RTO | How long the recovery may take | 1 hour |
| RPO | How much data may be lost, in time | 1 minute |
| Failover | Moving over to the reserve | To the second region |

## CODE First example
The first page of a runbook. It begins with the harm and with safe steps. A tired person at three in the morning must be able to follow it. The limit at the end is important: it says when to call for help.
```markdown
# Purchases fail (alarm: PurchaseBudgetBurnsFast)

Harm: passengers cannot buy tickets.

1. Look at the dashboard "Purchase". Which step fails?
2. Was there a release in the last 2 hours?
   Yes: go back first, search later:  ./release.sh rollback
3. Only payments fail?
   Switch on late payment:  ./flags.sh on late-payment
4. Seat service slow? See runbook "Seat service".

Not better after 15 minutes: declare an incident and call the
second person on call.
```

## STEPS Level 2: Working knowledge
The course of an incident:
1. Somebody notices it, best an alarm and not a customer.
2. Declare it early. An incident that turns out to be harmless costs little.
3. One person leads. Others repair, and one informs users and management.
4. Reduce the harm first: go back, switch over, switch off a function. The cause can wait.
5. Write down what is done, with the time, in one common channel.
6. Inform at fixed intervals, even if there is nothing new.
7. End it when the users are well again and the figures are stable.
8. Within a few days, write the postmortem and agree on a few measures with owner and date.

## DIAGRAM Roles in an incident
Alarm -> Person on call : wakes
Person on call -> Commander : declares incident
Commander -> Repair team : gives tasks
Commander -> Communicator : tells the state
Repair team -> Ticket system : reduces harm
Communicator -> Passengers : status page
Commander -> Postmortem : after the end
Postmortem -> Ticket system : improvements

## TEXT Level 3: Advanced
Copies are not backups. If somebody deletes a table by mistake, the deletion is on all copies a second later. A backup is a state from the past that can no longer be changed. A known rule is 3-2-1: three copies of the data, on two kinds of storage, one of them in another place. Because of extortion attacks, one copy should be protected in such a way that even an administrator cannot delete it.

Databases can often go back to any point in time. For this, a full backup is combined with the log of all changes since then. The RPO then is minutes or seconds, instead of a day.

The restore time is regularly underestimated. A large database needs hours for the transfer alone. After that come indexes, caches, access rights, keys and the order in which services are started. Only an exercise shows the real number.

The switch to a second region has two dangers. If you switch too early, both sides may accept writes: a split brain. And if the copy lags behind, the last sales are missing. So many companies let a person decide on the switch of a region, while the switch between zones is automatic.

People get worse under stress. A second pair of eyes for dangerous commands, breaks and handover after a few hours belong to the plan as well.

## CODE Production example
An experienced team tests the restore automatically every night. This script is better than a green tick "backup successful", because it proves that the backup can be read, is recent enough and contains plausible data, and because it measures how long the restore takes.
```bash
#!/usr/bin/env bash
set -euo pipefail

started=$(date +%s)
test_db="restore_test_$(date +%Y%m%d)"
trap 'dropdb --if-exists "$test_db"' EXIT

backup=$(ls -t /backups/tickets-*.dump | head -n 1)
createdb "$test_db"
pg_restore --exit-on-error --no-owner --jobs=4 --dbname="$test_db" "$backup"

# The newest sale must not be older than 26 hours.
fresh=$(psql -At -d "$test_db" -c \
  "SELECT coalesce(max(sold_at) > now() - interval '26 hours', false) FROM sales")
[ "$fresh" = "t" ] || { echo "The backup is too old: $backup"; exit 1; }

# Every sale must have its ticket.
orphans=$(psql -At -d "$test_db" -c \
  "SELECT count(*) FROM sales s LEFT JOIN tickets t ON t.id = s.ticket_id
   WHERE t.id IS NULL")
[ "$orphans" -eq 0 ] || { echo "$orphans sales without a ticket"; exit 1; }

echo "Restore works, $(( $(date +%s) - started )) seconds"
```

## TABLE This or that
| Aspect | Backup and restore | Pilot light | Warm standby | Active in two regions |
| In the second region | Only data | Data runs, programs are off | Small complete system | Complete system |
| Typical recovery | Hours | Tens of minutes | Minutes | Seconds to minutes |
| Cost | Low | Low to medium | Medium | High |
| Difficulty | Practising the restore | Starting everything | Keeping it equal | Conflicts between writes |
| Choose when | A day of failure is bearable | An hour is bearable | Minutes cost a lot | Failure is hardly bearable |

## TEXT Level 4: Architect
RTO and RPO are business decisions. Ask what an hour without sales costs and what a lost minute of sales means, separately for each system. The timetable may be a day old, the sales may not. If everything gets the highest level, the budget is gone before the important parts are safe.

Look at the whole chain. The ticket system may be ready within minutes in the second region, but the login service, the payment contract or the DNS entry is only in the first. Draw the dependencies for the restart as you do for normal operation. Pay attention to circles: if the documentation lies in the system that is down, nobody can read the plan.

A postmortem without blame is not politeness but a method. If people fear punishment, they hide facts, and the next failure has the same causes. The question is not "who typed the wrong command?" but "why could one command delete the whole database?". Few measures that are really carried out are worth more than twenty on a list.

Practise in steps: first read through the plan at a table, then restore one system, then switch over a region at a quiet hour. Each exercise finds something, and finding it is the aim.

## DIAGRAM Warm standby for the ticket system
Passenger -> DNS : asks for address
DNS -> Region one : normal case
DNS -> Region two : after the switch
Region one -> Main database : sells
Main database -> Standby database : seconds behind
Region two -> Standby database : small, ready
Main database -> Locked backup : hourly, unchangeable
Person in charge -> DNS : decides on switch

## TEXT A design decision
The railway company asks what to do if a whole region fails. Option one: backups in a second region, restart within about eight hours. Option two: warm standby, about 15 minutes. Option three: both regions active, almost no interruption.

An hour without sales costs a lot in the morning, but trains run, and conductors can sell tickets with an offline device for some hours. The company chooses option two for the sale and option one for everything else. Option three would need a solution for seats that are sold in both regions at once, and more than twice the operation. If the offline devices did not exist, the calculation would look different.

## LIST Common mistakes
- Searching for the cause while users wait. The failure lasts longer. Go back first, then search.
- Everyone repairs, nobody leads. Two people undo each other's work. Name a commander.
- Regarding copies as a backup. A deletion is copied too. Keep independent states of the past.
- A plan that was never tried. Keys, rights and addresses are missing. Practise at least once a year.
- Postmortem with the result "be more careful". It happens again. Change the system so that the error does less harm.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | RTO and RPO? | Time until recovery, loss of data, an example |
| Working | What do you do first in an incident? | Harm, declare, roles, reduce, inform |
| Advanced | Why is a replica not a backup? | Errors are copied, past states, restore test |
| Architect | Disaster plan for a sales system | Business cost, levels per system, chain, exercise |

## LIST Remember
- Reduce the harm first, look for the cause later.
- One person leads and does not repair.
- A copy is not a backup.
- A backup counts only when the restore has been tried.
- RTO and RPO are set by the business, per system.
- Ask what made the error possible, not who made it.
- Few measures with owner and date.

# Questions

## THEORY EASY
What do RTO and RPO mean? Give an example.
ANSWER: The recovery time objective says how long it may take until the system works again after a failure. The recovery point objective says how much data may be lost, measured as time. Example: with an RTO of one hour and an RPO of five minutes, the shop must sell again after an hour, and at most the sales of the last five minutes may be missing.
WHY: Both are independent. A nightly backup with a quick restore can give an RTO of 30 minutes, but the RPO is up to 24 hours.

## MULTIPLE_CHOICE EASY
A release at 9:00, errors since 9:05. What is usually the best first step?
OPTIONS:
( ) Read the code of the release until the cause is found
( ) Wait whether the errors go away
( ) Add more servers
(*) Go back to the last version and look for the cause afterwards
ANSWER: The close timing makes the release the most likely cause, and going back ends the harm quickly. The cause can then be found in peace with logs and a test.
WHY: If the release changed data in a way that the old version cannot read, going back is dangerous. That is why such changes are divided into compatible steps beforehand.

## THEORY MEDIUM
Which roles are there in a larger incident, and why should the leader not repair anything?
ANSWER: The commander leads: keeps the overview, sets priorities, decides and assigns tasks. A few people repair. One person informs users, support and management. In long incidents, somebody writes the record. The leader does not repair, because whoever searches deep in a log loses sight of the whole: whether the harm grows, whether two people work against each other, and whether it is time for another way.
WHY: The role does not depend on rank. A manager who joins and gives instructions past the commander causes confusion; the takeover should be stated openly.

## THEORY MEDIUM
Why is a database replica not a replacement for a backup?
ANSWER: The replica copies every change, also the wrong ones: a deleted table, a faulty program, an encryption by attackers are on the copy within seconds. It protects against the failure of a server but not against errors in the data. A backup is a past state that is no longer changed. With a full backup and the stored log of changes, one can go back to the moment before the error.
WHY: A replica that is deliberately delayed by an hour helps in some cases, but it is not a full replacement either: if the error is noticed after two hours, it is there too.

## SCENARIO MEDIUM
In a postmortem somebody says: "The cause is clear. Ana ran the script on production instead of on the test system." How do you lead the discussion on?
ANSWER: I thank for the fact and go on with the system: why did both environments look the same, why could a personal account delete production data, why was there no question before the deletion, and why did it take 40 minutes until it was noticed? Anyone could have made this mistake. From the answers come measures: different colours and names, no permanent write access, a script that shows and asks first, and an alarm on the number of sales. Each gets an owner and a date. Ana's description is the most valuable one, and I make sure that she can speak openly.
WHY: "More care" is not a measure, because it does not change anything the next time. If somebody is named as the cause, people will hide the next mistake for longer.

## SCENARIO HARD
Attackers have encrypted the servers of the company. The backups exist, but the backup server used the same administrator account. What do you do, and what should have been different?
ANSWER: First separate systems from each other to stop the spread, call in the crisis team, specialists, legal and data protection, and secure evidence. Then find out whether there is a backup that the attackers could not reach, and from when. The restart takes place in a new, clean environment with new access data, because otherwise the attackers return with the old ones. The systems follow in the order of business importance. It should have been different like this: backups under separate accounts, at least one copy that cannot be changed or deleted, and a practised restore including the login service.
WHY: Attackers often look for backups first and are in the network for days or weeks. So the latest backup may already contain their access, and must be checked before it is used.

## SCENARIO HARD
The disaster plan promises a restart in the second region within one hour. In the first exercise it takes nine hours. How do you deal with the result?
ANSWER: The exercise was a success, because it found this before a real case. I report the true number to the business at once, since decisions are based on the promised hour. Then I divide the nine hours by steps: waiting for people, missing rights, transfer of data, wrong order, manual settings. Usually a few items make up most of it. Data that is copied all the time and infrastructure described in files often save the largest part. We set the next exercise in three months. If an hour is still not possible at a reasonable cost, the business decides between more money and a longer time.
WHY: The worst reaction would be to call the exercise "not representative" and leave the plan as it is.

## THEORY HARD
What is split brain in a failover, and how do you prevent it?
ANSWER: The connection between two sides breaks, and each thinks that the other has failed. Both become the leader and accept writes, so that the data differs and can hardly be joined again. It is prevented by a majority: with three or more voting members, only the side with the majority may lead. In addition, the old leader is safely shut out (fencing), for example by taking its access to the storage away or by a rising number that old leaders do not have. With only two places, a third small one is needed as a witness, or a person decides.
WHY: A mere timeout is not enough, because "does not answer" does not mean "no longer writes". For this reason, the switch between two regions is often left to a person.
