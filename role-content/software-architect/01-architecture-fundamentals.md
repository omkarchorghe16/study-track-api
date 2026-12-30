# Topic: Architecture Fundamentals

# Lesson

## TEXT Big picture
Software architecture is the set of decisions about a system that are hard to change later: how it is split into parts, how the parts talk, where data lives, and which qualities matter most. Without deliberate decisions a system still gets an architecture, but an accidental one, shaped by whoever was in the most hurry.

This topic covers the three tools an architect uses every week. Quality attributes say what the system must be good at. Architecture styles are known shapes that favour some qualities and cost others. Decision records keep the reasons, so the next team can change the design safely.

## TEXT Level 1: Basics
Think of building a house. The family says what matters: quiet bedrooms, low heating bills. Those are the quality attributes. The builder picks a known type of house that suits them. That is the style. The drawings carry notes such as "this wall carries the roof, do not remove it". Those are the decision records.

Our example is an online bookshop. At first it is one application and one database. That is an architecture too, and at that size a good one.

## TABLE Key terms
| Term | Meaning | In the bookshop |
| Architecture | The decisions that are costly to change | One application, one database |
| Quality attribute | How well the system does its work | Search answers within half a second |
| Constraint | A limit you cannot choose away | Card data may not be stored |
| Style | A known way to split and connect parts | Modular monolith |
| Trade-off | Gaining one quality by giving up another | Faster reads, slightly old data |
| Decision record | A short note of a choice and its reasons | Why orders got their own database |

## STEPS Level 2: Working knowledge
The three parts are used in one loop, again and again:
1. Collect the business goals and the constraints: money, dates, laws, skills of the team.
2. Turn them into a few measurable quality goals and rank them.
3. Look for the part of the design where the top goals are hardest to reach.
4. Compare two or three options for that part, including the simplest one.
5. Choose, and write down the reasons and the price you pay.
6. Build a small piece that tests the riskiest assumption, measure it, and adjust.

## DIAGRAM How the parts fit together
Business goals -> Quality attributes : become measurable
Constraints -> Options : limit
Quality attributes -> Options : rank
Architecture styles -> Options : offer shapes
Options -> Decision : compare
Decision -> Decision record : is written as
Decision -> Running system : is built into
Running system -> Quality attributes : is measured against

## TEXT Level 3: Advanced
Qualities pull against each other. A cache makes the bookshop faster but shows prices that may be old. A second data centre raises availability but adds cost and makes consistency harder. So the useful question is never "is this a good architecture?" but "good for which goals, and at what price?"

The cost of change also differs by decision. Swapping a logging library takes a day. Changing who owns the customer data touches every team. Spend your time in proportion: decide cheap things quickly, and look for ways to make expensive decisions cheaper to reverse, for example with a clear interface around the part you are unsure of.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| What must this system be good at? | Quality attributes |
| How do we split it, and how do parts talk? | Architecture styles |
| Why was it done this way? | Architecture decision records |

## TEXT Level 4: Architect
At this level the system includes the people. Teams that share one code area wait for each other, and system boundaries tend to follow team boundaries. This observation is known as Conway's law. When the bookshop grows from one team to six, the pressure to split it often comes from people waiting for each other, long before the servers are too slow.

An architect therefore keeps three things in line: the goals of the business, the structure of the system and the structure of the teams. When one changes, the others need another look.

## TEXT A design decision
The bookshop expects a busy Christmas and has one team of seven. Option one: split into services now. Option two: keep one application, give it strict inner modules, and run several copies behind a load balancer. The team takes option two. It meets the load goal, needs no new skills and can be ready in time. The decision would change if several teams had to release independently, or if one module needed far more hardware than the rest.

## LIST Common mistakes
- Choosing a style because it is popular. You notice it when nobody can name the quality it improves. Go back to the ranked goals.
- Writing goals without numbers, such as "highly scalable". They cannot be tested. Add a situation and a measure.
- Deciding everything at the start. Early on you know least. Decide late what can wait, and record what cannot.
- Keeping reasons in people's heads. When they leave, the team either fears or breaks the design.

## LIST Remember
- Architecture is about decisions that are costly to change.
- Goals and constraints come first, the style second.
- Every choice has a price; name it.
- The simplest option always belongs in the comparison.
- Boundaries of teams and systems influence each other.
- A decision without its reasons is hard to change safely.

# Subtopic: Quality attributes

# Lesson

## TEXT Big picture
A quality attribute describes how well a system does its work: how fast, how safely, how reliably, how easily it can be changed. Features say what a system does; quality attributes say whether people can depend on it. Early projects often wrote down only features and discovered after launch that the system was too slow or impossible to change. Quality attributes make these expectations visible and testable before the structure is fixed, because the structure largely decides them.

## TEXT Level 1: Basics
Two taxis both bring you to the airport. The function is the same. One is punctual, clean and safe, the other is not. The difference is quality.

Software is the same. "A customer can search for a book" is a function. "The results appear within half a second, also on the busiest day" is a quality. You may also hear the name non-functional requirement. It means nearly the same, but it wrongly sounds like something optional.

Our example is the search of an online bookshop.

## TABLE Key terms
| Term | Meaning | Small example |
| Performance | How quickly and with how many resources work is done | Search answers in 300 ms |
| Scalability | Keeping performance when load grows by adding resources | Twice the users, twice the servers |
| Availability | Share of time the system can be used | 99.9% of the month |
| Reliability | Doing the right thing over time without failing | No order is lost |
| Maintainability | Effort needed to change it correctly | A new filter takes two days |
| Percentile (p95) | The value that 95% of requests stay under | p95 is 400 ms |
| Scenario | A quality goal written as a testable situation | See the first example |

## CODE First example
A vague wish, "search must be fast", becomes a scenario with six parts. Each line removes one possible misunderstanding. The last line makes it testable.
```text
Source:       a customer in the web shop
Stimulus:     searches by title or author
Artifact:     the search service
Environment:  normal operation, 200 searches per second
Response:     shows the first 20 results
Measure:      95% within 500 ms, measured at the load balancer
```

## STEPS Level 2: Working knowledge
How quality goals are found and used in daily work:
1. Ask the people who use, pay for, run and secure the system what would hurt them most.
2. Write each answer as a scenario with a measure.
3. Rate every scenario twice: how important it is for the business, and how hard it is to reach.
4. Work on those that are both important and hard. They drive the architecture.
5. Choose tactics, which are small design moves that improve one quality. A cache helps performance; a second copy helps availability.
6. Test the scenario automatically where possible, and watch it in production.

ISO/IEC 25010 is a useful checklist so that you do not forget a quality. Its 2023 edition has nine main characteristics, among them performance efficiency, reliability, security, maintainability, flexibility and safety.

## DIAGRAM From wish to structure
Vague wish -> Scenario : add a measure
Scenario -> Priority : rate value and risk
Priority -> Tactic : pick for top goals
Tactic -> Structure : shapes
Structure -> Measurement : is tested by
Measurement -> Scenario : meets or misses

## TEXT Level 3: Advanced
Averages hide pain. If 90 searches take 100 ms and 10 take 5 seconds, the average is 590 ms, a time that no customer experienced. Use percentiles instead. A page that calls many services is hit harder still: with ten parallel calls that are each slow 1% of the time, about 10% of the pages are slow, because the page waits for the slowest call.

Availability multiplies too. If a search needs three services one after the other and each is available 99.9% of the time, the search reaches about 99.7%, provided the failures are independent. Every required dependency lowers the total. Making a dependency optional, for example showing results without recommendations when that service is down, raises it again.

Qualities also conflict. Encryption and checks cost some time. More copies raise availability but make it harder to keep data the same everywhere. A very flexible design is often harder to understand.

## CODE Production example
An experienced team turns the scenario into an automatic check that runs before every release. This k6 load test fails the build when the goal is missed. It is better than the written scenario alone, because a slow change is found the same day and not by customers.
```javascript
import http from 'k6/http';
import { check } from 'k6';

export const options = {
  scenarios: {
    search: {
      executor: 'constant-arrival-rate',
      rate: 200,            // 200 searches per second
      timeUnit: '1s',
      duration: '5m',
      preAllocatedVUs: 200,
    },
  },
  thresholds: {
    http_req_duration: ['p(95)<500'],  // the scenario's measure
    http_req_failed: ['rate<0.001'],   // a fast error is not a success
  },
};

export default function () {
  const response = http.get(`${__ENV.BASE_URL}/search?q=architecture`);
  check(response, { 'has results': (r) => r.json('items').length > 0 });
}
```

## TABLE This or that
| Aspect | Functional requirement | Quality attribute | Constraint |
| Question | What does it do? | How well does it do it? | What are we not free to choose? |
| Example | Search by author | 95% within 500 ms | Data must stay in the EU |
| Where it lives | Usually in one part | Across many parts | Around the whole design |
| How to test | Did it do it? | Measure under load or failure | Review or audit |
| When to use | To describe behaviour | To compare designs | To rule designs out |

## TEXT Level 4: Architect
In a large system one set of goals for everything is wasteful. The checkout of the bookshop may need 99.95% availability, the monthly report far less. Different goals are a strong reason to separate two parts, because each can then be built and run at the right price. If two parts have the same goals, that reason is missing.

Each step up costs more. A month of 30 days has 43,200 minutes. 99.9% allows about 43 minutes of downtime a month, 99.99% about 4. In four minutes nobody can be woken, log in and repair something, so the higher goal forces automatic failover, more testing and people on call. Ask what an hour of downtime costs before you accept the number.

Do not turn every quality into a goal. Three to five ranked goals guide a team; twenty equal goals guide nobody.

## DIAGRAM Different goals, different parts
Customer -> Web shop : uses
Web shop -> Search service : speed first
Web shop -> Checkout service : reliability first
Search service -> Search index : reads copies
Checkout service -> Order database : writes safely
Order database -> Search index : updates with delay
Order database -> Reporting : cost first

## TEXT A design decision
The shop wants search below 500 ms at ten times today's load, with a small budget and one team. Option one: buy a larger database server. Option two: add read copies of the database. Option three: a separate search index, updated from the database a few seconds later.

The team first measures and learns that text matching uses most of the database time. A larger server only delays the problem, and read copies repeat the same slow work. They choose the index. The price is one more system to run and results that may be a few seconds old. The business accepts this, because stock is checked again at checkout. If the load had only doubled, the larger server would have been the better answer.

## LIST Common mistakes
- Goals without a measure. You notice it when two people disagree whether the goal was met. Write the scenario.
- Measuring averages. Complaints arrive while the dashboard is green. Use p95 or p99.
- Asking for 100% availability. No system reaches it, and the attempt stops all change. Agree on an error budget.
- Testing with an empty database. The system slows down months later. Test with realistic data and load.
- Treating security or maintainability as a later phase. Both are shaped by the structure and are expensive to add afterwards.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a quality attribute? | How well, not what; two examples with numbers |
| Working | Make "it must be fast" testable | A scenario with load, percentile and measuring point |
| Advanced | Why is p99 important with many calls? | The slowest call decides; chances add up |
| Architect | Two goals conflict. What do you do? | Business cost, options with numbers, a decision by the owner, a record |

## LIST Remember
- Quality attributes decide the structure; features rarely do.
- A goal needs a situation and a measure.
- Rank by business value and by difficulty; work on the top few.
- Use percentiles, not averages.
- Required dependencies multiply their unavailability.
- Every extra nine costs much more than the last one.
- Different goals are a good reason to separate parts.

# Questions

## THEORY EASY
What is the difference between a functional requirement, a quality attribute and a constraint?
ANSWER: A functional requirement says what the system does, for example "a customer can cancel an order". A quality attribute says how well it does it, for example "95% of cancellations finish within one second". A constraint is a limit the team cannot choose, such as a law, a fixed budget or a required platform.
WHY: The difference matters because each is used differently. Functions are divided among parts, quality attributes decide the structure, and constraints remove options before the comparison starts. A common mistake is to write a favourite technology as a constraint although nobody requires it.

## THEORY MEDIUM
What are the parts of a quality attribute scenario, and why use one?
ANSWER: It has six parts: the source of the event, the stimulus (what happens), the artifact (which part is affected), the environment (normal load, peak, failure), the response, and the response measure. The measure is the most important part, because it makes the goal testable. A scenario also lets two designs be compared with the same yardstick.
WHY: Example: "When one database server fails (stimulus) during peak hours (environment), the order service (artifact) keeps accepting orders (response) after at most 30 seconds (measure)." Without the environment, people silently assume the easy case.

## THEORY MEDIUM
Why are percentiles better than averages for response time goals?
ANSWER: An average mixes many fast requests with a few very slow ones and may describe a time that nobody experienced. A percentile says how many users are served within a limit: p95 of 400 ms means that 95% of requests took 400 ms or less. It shows the slow tail, which is where complaints come from.
WHY: Percentiles cannot be averaged across servers. The mean of two p95 values is not the p95 of all requests. Combine the histograms and calculate the percentile from those.

## MULTIPLE_CHOICE MEDIUM
A request needs services A, B and C, one after the other. Each is available 99.9% of the time and they fail independently. How available is the request, roughly?
OPTIONS:
( ) 99.9%, because the weakest service decides
(*) 99.7%, because all three must work at once
( ) 99.99%, because three services back each other up
( ) 99.0%, because each service costs three tenths of a percent
ANSWER: All three have to work, so the availabilities are multiplied: 0.999 × 0.999 × 0.999 is about 0.997. Every required dependency lowers the total.
WHY: Copies of the same service work the other way: the request succeeds when any one copy works, so redundancy raises availability. Making a dependency optional also removes it from the multiplication.

## SCENARIO MEDIUM
The product owner asks for "100% uptime" for a new customer portal. How do you handle it?
ANSWER: I explain that no system reaches 100% and ask what an outage would really cost, by hour and by time of day. Then I show what the levels mean in minutes per month: about 43 minutes for 99.9% and about 4 for 99.99%, and what each needs in hardware, automation and people on call. We agree on a number per function, for example higher for payments than for profile pictures, and on how planned maintenance counts.
WHY: The goal is a business decision with a price, so the owner should choose with the costs in view. Simply saying "impossible" ends the talk; accepting the number silently creates a promise that will be broken.

## THEORY HARD
What is tail latency amplification, and what can you do about it?
ANSWER: When one page waits for many calls in parallel, the slowest call decides its time. If each of 50 calls is slow in 1% of cases, about 40% of the pages have at least one slow call (1 − 0.99^50). To reduce it, I would:
- make fewer calls, or combine them
- give calls a deadline and show the page without optional parts
- send a second, hedged request to another copy when the first is unusually late
- remove the causes, such as long queues or garbage collection pauses
WHY: Hedged requests need a limit and must only be used for calls that are safe to repeat. Without a limit they add load exactly when the system is already slow.

## SCENARIO HARD
You join a project with a list of 35 "important" non-functional requirements, all marked high priority. The design work is stuck. What do you do?
ANSWER: I bring the stakeholders together for a short workshop. We rewrite the most relevant entries as scenarios with a measure and rate each one twice: business value and technical difficulty. Those that are high in both, usually three to five, drive the architecture. The rest become checks or defaults. I record the ranking and have the business owner confirm it, because conflicts between goals will be decided with it.
WHY: This is the idea of a utility tree from the ATAM evaluation method. If everything has high priority, the team decides the conflicts in secret and in different ways.

## MULTIPLE_CHOICE EASY
Which statement is a testable quality goal?
OPTIONS:
( ) The shop must be highly scalable
( ) The code should be clean and modern
( ) Customers can filter books by price
(*) At 300 orders per minute, 99% of orders are confirmed within 2 seconds
ANSWER: Only the last one names a situation (300 orders per minute) and a measure (99% within 2 seconds). Two people measuring it would reach the same result.
WHY: "Highly scalable" and "clean" are wishes without a measure, and filtering by price is a function.

# Subtopic: Architecture styles

# Lesson

## TEXT Big picture
An architecture style is a proven way to split a system into parts and to connect them. Layers, modular monolith, microservices and event-driven systems are examples. Before styles had names, each team invented its own structure and repeated known mistakes. A style gives you a starting shape with known strengths and known costs. No style is best; each one buys some qualities and pays with others.

## TEXT Level 1: Basics
Think of ways to run a kitchen. In a small restaurant one cook does everything in one room: simple and quick to organise. In a large one there are stations for meat, fish and desserts, still in one room. In a food court every kitchen is its own business with its own staff. The food court can grow easily, but a shared dinner from three kitchens needs much more coordination.

One application is the single room. A modular monolith has stations. Microservices are the food court.

Our example is an online bookshop with a catalog, orders and shipping.

## TABLE Key terms
| Term | Meaning | Small example |
| Monolith | One program, deployed as a whole | The shop is one file to deploy |
| Module | A part with a clear interface and hidden inside | Orders, with one public class |
| Coupling | How much one part must know about another | Shipping reads the order table |
| Cohesion | How well the things inside a part belong together | All price rules in one module |
| Service | A program of its own, reached over the network | A separate order service |
| Event | A message that something has happened | Order placed |
| Synchronous | The caller waits for the answer | An HTTP call |

## CODE First example
The smallest useful style is a layered one. The controller speaks HTTP, the service holds the rules, and the repository stores data. Each layer calls only the one below. So the rule "the cart must not be empty" can be tested without a browser or a database.
```java
class OrderController {
    private final OrderService orders;
    OrderController(OrderService orders) { this.orders = orders; }

    long placeOrder(Cart cart) { return orders.place(cart); }
}

class OrderService {
    private final OrderRepository repository;
    OrderService(OrderRepository repository) { this.repository = repository; }

    long place(Cart cart) {
        if (cart.isEmpty()) throw new IllegalArgumentException("The cart is empty");
        return repository.save(new Order(cart.items()));
    }
}
```

## STEPS Level 2: Working knowledge
Layers split by technical role. As the shop grows, one new feature then touches every layer, and all teams meet in the same folders. The usual path from there:
1. Split by business area first: catalog, orders, shipping. Each module keeps its own layers inside.
2. Let modules talk only through a small public interface. Nobody reads another module's tables.
3. Check the rule automatically in the build, or it will be broken under time pressure.
4. Use events inside the program where the caller does not need an answer.
5. Move a module into its own service only when it has a reason: its own release rhythm, its own load, its own security needs.

Steps one to four give a modular monolith. Many systems never need step five.

## DIAGRAM The modular monolith
Browser -> Web layer : HTTP
Web layer -> Catalog module : reads books
Web layer -> Orders module : places order
Orders module -> Catalog module : asks for price
Orders module -> Shipping module : event: order placed
Catalog module -> Database : own schema
Orders module -> Database : own schema
Shipping module -> Database : own schema

## TEXT Level 3: Advanced
Moving a call from inside a program to the network changes its nature. A method call takes nanoseconds and either works or the whole program is down. A network call takes much longer, can fail alone, and can succeed while its answer is lost. Then the caller does not know what happened. So each remote call needs a timeout, a plan for failure, and often a way to repeat it safely.

Transactions change too. Inside one database, order and stock change together or not at all. Across two services this guarantee is gone. You then need a saga: a chain of local steps with a compensating step for each, such as releasing the reserved stock when the payment fails.

The worst result is a distributed monolith: many services that must still be released together, because they share tables or call each other in long chains. It has the costs of both styles and the benefits of neither.

## CODE Production example
In a modular monolith, experienced teams let the build protect the borders. This ArchUnit test fails when any class outside the orders module uses its internals, or when modules depend on each other in a circle. It is better than the first example's good intentions, because the rule survives new colleagues and busy weeks.
```java
@AnalyzeClasses(packages = "com.bookshop")
class ModuleBordersTest {

    @ArchTest
    static final ArchRule ordersHidesItsInside = noClasses()
            .that().resideOutsideOfPackage("com.bookshop.orders..")
            .should().dependOnClassesThat()
            .resideInAPackage("com.bookshop.orders.internal..");

    @ArchTest
    static final ArchRule modulesHaveNoCycles = slices()
            .matching("com.bookshop.(*)..")
            .should().beFreeOfCycles();
}
```

## TABLE This or that
| Aspect | Layered monolith | Modular monolith | Microservices | Event-driven |
| Split by | Technical role | Business area | Business area | What happened |
| Deployment | All at once | All at once | Each alone | Each alone |
| Data | One schema | One schema per module | One database per service | Copies built from events |
| Main strength | Simple start | Clear borders, low cost | Independent teams and scaling | Loose coupling |
| Main cost | Borders blur | Needs discipline | Network, operations, consistency | Hard to follow and debug |
| Choose when | Small app, few people | Most growing products | Many teams, different needs | Many reactions to one event |

## TEXT Level 4: Architect
Styles are mixed in real systems. The bookshop may be a modular monolith with one separate search service and an event stream towards reporting. Choose a style per part, by the goals of that part.

Microservices are mainly a tool for organisations. They let many teams release without waiting for each other. In return each team must run its service: deployment pipeline, monitoring, on-call duty, security updates. A company without automated delivery pays this price in every release. With one or two teams there is little waiting to remove, so there is little to gain.

Costs grow with the number of parts, not only with traffic: more machines with spare capacity, more network traffic, more logs, more versions to keep compatible. Against this stands a smaller blast radius, which is the part of the system one failure can reach. That only holds if callers can live without the failed service for a while.

## DIAGRAM A mixed architecture
Customer -> Shop monolith : browses and buys
Shop monolith -> Search service : queries
Shop monolith -> Shop database : reads and writes
Shop monolith -> Event broker : publishes orders
Event broker -> Search service : updates index
Event broker -> Warehouse system : starts packing
Event broker -> Reporting : feeds
Shop monolith -> Payment provider : charges

## TEXT A design decision
The bookshop now has four teams, one monolith and a release every two weeks. Releases are often delayed because one team is not ready. Option one: rewrite as microservices. Option two: strengthen the module borders and release the monolith daily. Option three: do option two, and move out only the module that causes most delays.

They choose option three. A rewrite would stop new features for a long time and carry the largest risk. Daily releases need better tests, which every option needs anyway. The recommendations module changes most often and can fail without hurting sales, so it moves out first and teaches the company how to run a service. If clear borders and daily releases remove the waiting, the split stops there. If more teams join, the next module follows.

## LIST Common mistakes
- Splitting by technical role into a user interface service, a logic service and a data service. Each feature changes all three. Split by business area.
- Sharing one database between services. A changed column breaks others without warning. Give each table one owner.
- Starting a new product with many services. The borders are guesses at that time, and moving them across the network is costly. Start with modules.
- Long chains of synchronous calls. One slow service stops all. Shorten the chain, copy the data that is needed, or use events.
- Calling folders modules. Without an automatic check the borders are gone within months.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a layered architecture? | Roles of the layers, direction of calls, one benefit |
| Working | Module or service? | Same borders, different deployment; reasons for the network |
| Advanced | What is a distributed monolith? | Signs, causes such as shared data, ways out |
| Architect | When would you not use microservices? | Few teams, unclear borders, missing automation, cost |

## LIST Remember
- A style is a starting shape with known strengths and costs.
- Split by business area before you split by network.
- A module needs an interface, its own data and an automatic check.
- A network call can fail alone; a method call cannot.
- Microservices mainly buy independent teams.
- Services that must be released together are a distributed monolith.
- Mix styles; choose by the goals of each part.

# Questions

## THEORY EASY
What is a layered architecture, and what is its main weakness as a system grows?
ANSWER: The code is split by technical role, typically into presentation, business logic and data access, and each layer calls only the one below. It is easy to understand and to test. Its weakness is that one business change usually touches every layer, and that everything in a layer can use everything else, so business areas become entangled.
WHY: The usual next step is to split by business area first and keep the layers inside each area. The layers are not wrong; they are just not the most important border in a large system.

## THEORY MEDIUM
What is hexagonal architecture (ports and adapters), and which problem does it solve?
ANSWER: The business logic sits in the middle and defines interfaces, called ports, for what it needs and offers. Adapters outside implement them: a web controller, a database, a payment provider. Dependencies point inwards, so the logic knows nothing about frameworks or databases. This makes it testable without them, and a technology can be exchanged at the edge.
WHY: The price is more interfaces and mapping code. For a simple form that stores data it is too much. It pays where the rules are complex and live longer than the technology around them.

## THEORY MEDIUM
What is event-driven architecture? Name its benefits and its costs.
ANSWER: Parts announce what has happened, for example "order placed", and others react. The sender does not know the receivers, so new reactions are added without changing it, and a slow receiver does not block it. The costs are eventual consistency, duplicate or late messages that receivers must handle, and a flow that is hard to follow, because no single place describes it.
WHY: An event states a fact in the past; a command asks one receiver to do something. Publishing "SendEmail" as an event is a hidden command and brings the coupling back.

## MULTIPLE_CHOICE MEDIUM
Which sign points most clearly to a distributed monolith?
OPTIONS:
( ) The services are written in different languages
( ) Each service has its own database
(*) Most changes need several services to be released together
( ) The services exchange events through a broker
ANSWER: If services must be released together, the main benefit of splitting them, independent change, is missing, while network and operating costs remain. Typical causes are shared tables, shared domain libraries and borders that cut through one business process.
WHY: Different languages and separate databases are normal for services, and events usually reduce coupling.

## SCENARIO MEDIUM
A start-up with five developers wants to build its new product with twelve microservices "to be ready for growth". What do you advise?
ANSWER: I advise a modular monolith: one deployment, modules by business area, each with a small interface and its own tables, and an automatic check of the borders. Five people would spend much of their time running twelve services, and the borders are still guesses while the product changes every week. Moving a border inside one program is a refactoring; moving it between services is a project. I would name the signals for a split: several teams that block each other, or a module with very different load or security needs.
WHY: "Ready for growth" is a good goal. Clean modules reach it, because a module with its own interface and data can become a service later.

## THEORY HARD
What changes when a method call inside a monolith becomes a network call between services?
ANSWER: Several guarantees disappear:
- Speed: the call takes far longer, so many small calls must be combined.
- Failure: the other side can be down, slow, or have done the work while the answer was lost. You need timeouts, safe retries and a fallback.
- Transactions: both sides can no longer commit together, so you need a saga or an outbox.
- Versions: both sides are released separately, so the interface must stay compatible.
- Security and visibility: the call must be authenticated, encrypted and traceable.
WHY: These are the reasons to split only where independence is worth more than the lost guarantees. Many teams count only the first point.

## SCENARIO HARD
Two services, Orders and Invoices, read and write the same database tables. Teams often break each other. How do you separate them without stopping the business?
ANSWER: I go step by step.
- Find out who reads and writes which column, and name one owner for each table.
- Let the other service stop writing directly: it calls the owner's API instead.
- Replace its reads with the API or with a copy that is kept up to date by events.
- Run old and new reads side by side and compare the results.
- Remove the database rights of the non-owner, then move the tables.
Each step can be released and undone on its own.
WHY: Removing the rights is the step most often forgotten; without it, direct access comes back. If almost every column is needed by both, the border itself may be wrong and the two should be one service.

## CODING HARD
Two modules depend on each other: `orders` calls `shipping.schedule(...)` and `shipping` calls `orders.addressOf(...)`. Show one way to remove the cycle in Java.
ANSWER: Let `orders` publish an event that already contains the address. `shipping` listens to it and no longer calls `orders`. The dependency then points one way: `shipping` knows the event of `orders`, and `orders` knows nothing about `shipping`.
WHY: The event carries the data the receiver needs, so no call back is necessary. Another way is an interface owned by the caller and implemented by the other module. Moving both modules into one is right when they always change together.
EXAMPLE:
```java
// module orders, public part
public record OrderPlaced(long orderId, String deliveryAddress) { }

// module orders
class OrderService {
    private final ApplicationEventPublisher events;
    OrderService(ApplicationEventPublisher events) { this.events = events; }

    void place(Order order) {
        // ... save the order ...
        events.publishEvent(new OrderPlaced(order.id(), order.deliveryAddress()));
    }
}

// module shipping: depends on orders, never the other way round
class ShippingListener {
    @EventListener
    void on(OrderPlaced event) {
        schedule(event.orderId(), event.deliveryAddress());
    }

    private void schedule(long orderId, String address) { /* ... */ }
}
```

# Subtopic: Architecture decision records

# Lesson

## TEXT Big picture
An architecture decision record, or ADR, is a short text that keeps one important decision: the situation, the choice and its consequences. Diagrams and code show what a system looks like, but not why. Without records, new people either accept strange things out of fear or remove them and repeat an old mistake. An ADR takes minutes to write and saves the same discussion years later. The short form used today was made popular by Michael Nygard in 2011.

## TEXT Level 1: Basics
Think of a ship's log. The captain writes "changed course to the south because of ice". Someone who reads it later knows that the detour was no error, and that it can end when the ice is gone.

An ADR does the same for a system. One decision is one file. It is numbered and dated, and it is not rewritten later. When the decision changes, a new record replaces it and both stay in the log.

Our example is an online bookshop that chooses where to keep its shopping carts.

## TABLE Key terms
| Term | Meaning | Small example |
| Context | The facts and forces at that time | Carts are lost when a server restarts |
| Decision | What we will do, in one active sentence | We will keep carts in PostgreSQL |
| Consequences | What becomes easier and what harder | No new system; more writes |
| Status | Where the record stands | Proposed, accepted, superseded |
| Superseded | Replaced by a newer record | Superseded by ADR 19 |
| Decision log | All records in order | The folder docs/adr |

## CODE First example
This is a complete record. The title states the decision, not the subject. The context names facts that somebody could check. The consequences include a disadvantage; without one the record is advertising.
```markdown
# 7. Keep shopping carts in PostgreSQL

Date: 2026-03-12
Status: Accepted

## Context
Carts live in the memory of the web server. Customers lose them
at every release. We release daily and already run PostgreSQL.

## Decision
We will store carts in the existing PostgreSQL database.

## Consequences
+ Carts survive releases, and we can run several web servers.
+ No new system to operate.
- About 50 more writes per second on the main database.
```

## STEPS Level 2: Working knowledge
How a record is made in daily work:
1. Someone meets a decision that is costly to undo or concerns several teams.
2. They write a draft with the status Proposed, including the options they see.
3. The draft goes into the code repository as a pull request, so the affected people can comment.
4. After a fixed time, often a few days, the responsible person decides.
5. The status becomes Accepted and the record is merged.
6. Pull requests and code comments refer to the number, for example ADR 7.
7. If the facts change, a new record supersedes it. In the old one only the status line changes.

A record belongs next to the code it is about. There it is versioned, reviewed and found.

## DIAGRAM The life of a record
Question -> Proposed : draft written
Proposed -> Review : pull request
Review -> Proposed : comments
Review -> Accepted : owner decides
Review -> Rejected : kept with reasons
Accepted -> Superseded : facts changed
Superseded -> New record : points to

## TEXT Level 3: Advanced
The most valuable part is often the options that were not chosen. Without them, the next person proposes the same idea again and nobody remembers why it failed. Write one honest sentence for each: why it was attractive, and why it lost.

Write down assumptions with numbers. "We expect 50 cart changes per second" tells a later reader exactly when to look again. Better still, add a trigger: "we revisit this at 1,000 writes per second". Records become outdated quietly, and a trigger makes this visible.

Watch the size. A record that takes days is not written at all. One or two pages are enough; a longer study can be linked. Never put passwords, customer names or details of an open security hole into a record, because many people read it and the history of the repository keeps it.

## CODE Production example
An experienced team adds the ranked goals, the rejected options and a trigger. It is better than the first version, because a reader two years later can check whether the reasons still hold and does not have to guess.
```markdown
# 19. Keep shopping carts in Redis

Date: 2026-11-03
Status: Accepted (supersedes ADR 7)
Deciders: shop team, platform team

## Context
Cart writes grew from 50 to 1,400 per second, past the trigger of
1,000 in ADR 7. They slow down checkout on the same database.
Goals, in order: 1. checkout speed  2. few lost carts  3. low cost

## Options
1. Larger database server: quick, but cost doubles and carts and
   checkout still compete.
2. Separate PostgreSQL for carts: safe and known, but built for
   durability that carts do not need.
3. Redis with a copy and append-only file: fast; a crash can lose
   about the last second of cart changes.

## Decision
We will use option 3. The business accepts a rare lost change.

## Consequences
+ Checkout no longer competes with carts.
- One more system to monitor, patch and back up.
- Carts and orders can no longer share a transaction.

## Revisit when
Carts must be kept by law, or the platform team drops Redis.
```

## TABLE This or that
| Aspect | ADR | Design document | Wiki page | Commit message |
| Covers | One decision | A whole solution | Any subject | One code change |
| Length | 1 to 2 pages | 5 to 20 pages | Open | A few lines |
| Changes later | No, it is superseded | Until it is built | All the time | Never |
| Answers | Why this way? | How will it work? | How do I do it? | What changed here? |
| Choose when | A choice is costly to undo | A large change needs agreement | Instructions stay current | Every commit |

## TEXT Level 4: Architect
In a large organisation, records are a way to share decisions without an approval board for everything. Teams decide alone and publish the record; others can object while it is still a proposal. The architect reads the log, sees conflicts early and turns repeated decisions into a common standard.

Use levels. Decisions of one team stay in its repository. Decisions that bind many teams, such as the login method or the message format, go into a shared log with a wider review. If everything needs the wide review, teams stop writing records or stop asking.

Records also help with audits and with new staff. They show that risks were weighed and who accepted them. Do not use them to assign blame. If people are blamed for an old record, the next records will be vague.

## DIAGRAM Records in a large organisation
Shop team -> Team log : local decisions
Payment team -> Team log : local decisions
Shop team -> Shared log : proposes wide ones
Architects -> Shared log : review
Shared log -> Standards : repeated choices become
Standards -> Shop team : guide
Standards -> Payment team : guide
Auditor -> Shared log : reads reasons

## TEXT A design decision
Six teams have almost no records, and the same questions return in every meeting. Option one: a central board approves each decision. Option two: each team writes records in its own repository, with a short template. Option three: option two, plus a shared log for decisions that affect more than one team.

They choose option three. A board would delay each decision and know least about the details. Separate logs alone hide conflicts between teams. The rule is simple: if another team has to change something because of it, it goes to the shared log. In a strictly regulated field, such as medical devices, a formal approval step would be added.

## LIST Common mistakes
- Writing the record after months. The reasons are then invented. Write it while deciding.
- Listing only advantages. Readers stop trusting it. Name at least one real cost.
- Editing old records to match the present. The history is lost. Supersede them.
- Recording everything. Nobody reads 300 records about names and formatting. Keep to choices that are costly to undo.
- Titles such as "Database". Nobody finds the decision. Write "Keep carts in PostgreSQL".

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is in an ADR? | Context, decision, consequences, status |
| Working | Where do you keep them, and who approves? | In the repository, by pull request, with a clear owner |
| Advanced | An accepted ADR is wrong now. What next? | New record supersedes; compare old reasons with new facts |
| Architect | How do ADRs work with 20 teams? | Local and shared logs, open proposals, standards from patterns |

## LIST Remember
- One record keeps one decision and its reasons.
- Write it while deciding, not afterwards.
- Record what is costly to undo or concerns other teams.
- Rejected options and honest disadvantages are the most useful parts.
- Do not rewrite; supersede.
- Give assumptions numbers and a trigger to look again.
- Keep it short and next to the code.

# Questions

## THEORY EASY
Which sections does a typical architecture decision record have, and what belongs in each?
ANSWER: A title that states the decision, a date and a status such as proposed, accepted or superseded. The context gives the facts and forces at that time. The decision says in one active sentence what will be done. The consequences list what becomes easier and what becomes harder. Many teams add the options that were rejected.
WHY: The consequences must include disadvantages. A record with only advantages does not help the next person to judge whether the decision still fits.

## MULTIPLE_CHOICE EASY
An accepted record says "use MySQL". A year later the team decides to move to PostgreSQL. What should happen to the record?
OPTIONS:
(*) Keep it, mark it as superseded, and write a new record that refers to it
( ) Delete it, because it is wrong now
( ) Change its text to PostgreSQL and update the date
( ) Leave it as it is; the code shows the new database
ANSWER: The old record stays with its reasons and gets the status "superseded by" with the number of the new one. The new record explains which facts changed.
WHY: The value is in the history: why the first choice was right then, and what changed. Editing the text removes exactly that.

## THEORY MEDIUM
Where should decision records be kept, and why?
ANSWER: Decisions about one system belong in its code repository, for example in `docs/adr`. There they are versioned with the code, reviewed by pull request and found by the people who change the system. Decisions that bind several teams belong in a shared place that all of them can read and comment on.
WHY: Records in a separate wiki drift away from the code and have no review. The common mistake at the other end is to hide a company-wide decision in one team's repository.

## THEORY MEDIUM
Why should a decision record include the options that were rejected?
ANSWER: They show that alternatives were considered and why they lost. When someone proposes the same idea later, the team can check whether the old reason still holds, and does not have to start again. They also show which goal decided, for example that cost was more important than speed.
WHY: Describe the rejected options fairly. A weak option that was added only to make the winner look good is easy to recognise and costs trust.

## SCENARIO MEDIUM
Your team likes the idea of decision records, but after two months only three exist, although many decisions were made. What do you change?
ANSWER: I look for the obstacle first. Usually the template is too long, or it is unclear when a record is needed. I shorten the template to one page and agree on a simple rule: write one if it is costly to undo or if another team is affected. I add the question "does this need a record?" to the pull request template, and write the next ones together with the team during the discussion. I also use the records, for example by linking to them in reviews, so that people see their value.
WHY: Making records a duty that somebody checks produces empty texts. They are written when they are cheap to write and visibly useful.

## SCENARIO HARD
Two teams have accepted records that contradict each other: one publishes order events as JSON, the other says that all events must be Avro. Both are in production. How do you resolve it?
ANSWER: I bring both teams together and compare the context of the two records: who reads the events, how the formats change over time, and what a move would cost. Then we decide at the right level, since the format of shared events concerns everyone. The result is a new record in the shared log that supersedes both, with a rule for new events and a plan for the old ones. It may allow the old format until those events change anyway. Finally I fix the cause: decisions that affect other teams must be proposed in the shared log first.
WHY: Declaring one side the winner solves only this case. The contradiction shows that a decision was taken at the wrong level.

## THEORY HARD
How do you notice that an old architecture decision is no longer valid?
ANSWER: By making its assumptions checkable when it is written. The record names numbers and conditions, for example "up to 1,000 writes per second" or "as long as the vendor supports version 5", and a trigger for looking again. Monitoring or an automatic architecture test, sometimes called a fitness function, can watch some of them. In addition I go through the most important records from time to time, for example once a year or when a new large project starts.
WHY: A decision is rarely wrong in itself; its context changes. Without recorded assumptions you can only argue about taste.

## SCENARIO HARD
A regulated customer asks for proof of why personal data is stored in a certain way. The person who decided it has left and there is no record. What do you do now, and what do you change for the future?
ANSWER: I reconstruct what can be proven: commits, tickets, mails, contracts and talks with people who were there. I write a record that is clearly marked as written afterwards, with today's date, and I separate facts from assumptions. Then I check whether the present solution meets today's rules and, if not, plan the correction. For the future, decisions about personal data need a record before release, with the owner who accepted the remaining risk.
WHY: Never backdate a record or invent reasons. In an audit this is worse than an honest gap.
