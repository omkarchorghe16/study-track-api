# Topic: Design and Modelling

# Lesson

## TEXT Big picture
Design turns a business problem into parts with clear jobs. Modelling is the thinking that comes first: which things exist in the business, what are they called, and which rules hold? Teams that skip this step build software in which one word means three things and one rule lives in five places.

This topic follows a system from the inside to the outside. Domain-driven design finds the parts and their language. API design decides how the parts, and other companies, talk to them. Data architecture decides where the facts are kept and how they move.

## TEXT Level 1: Basics
Think of a hospital. Departments divide the work, and each has its own words: a "case" at reception is something else than a "case" in surgery. That is the domain model. Between departments there are agreed forms. Those are the APIs. The archive has rules about who writes into which file. That is the data architecture.

Our example is a company that rents out cars. Customers book, stations hand over cars, and the workshop repairs them.

## TABLE Key terms
| Term | Meaning | In the car rental |
| Domain | The area of business the software serves | Renting cars |
| Model | A useful simplification of it | A booking has a period and a car class |
| Boundary | The line where a model or an owner ends | Booking knows no engine parts |
| Contract | What a part promises to its users | How a partner creates a booking |
| System of record | The one place whose value is right | The fleet system knows each car |
| Schema | The agreed structure of data | Fields of a booking |

## STEPS Level 2: Working knowledge
A good order of work for a new area:
1. Listen to the people who do the work, and collect their words and events: booked, handed over, returned.
2. Group what belongs together, and find where words change their meaning. These are candidates for boundaries.
3. Give each group an owner, and each fact one system of record.
4. Design the contract between the groups from the view of the caller.
5. Choose the storage last, by the questions that will be asked.
6. Try the model with real cases, above all the strange ones, such as a car returned at another station.

## DIAGRAM From talk to structure
Talks with experts -> Words and events : collect
Words and events -> Boundaries : group
Boundaries -> Domain model : one per area
Boundaries -> API contracts : between areas
Domain model -> Data storage : fits the questions
API contracts -> Partners : used by
Data storage -> Reports : copied to

## TEXT Level 3: Advanced
The three parts change at different speeds. Code inside a boundary can change daily. A public API can hardly be changed at all, because you do not control its users. Data lives longest: it often survives the program that wrote it. So put your care where change is most expensive: names and fields of public contracts, and the meaning of stored data.

Do not use one model for everything. The class of the domain, the message of the API and the table look alike at the start and then drift apart, each for a good reason. If they are the same class, each internal change breaks a partner.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Where do I cut, and what do the words mean? | Domain-driven design |
| How do others use this part safely for years? | API design |
| Where does each fact live, and how do reports get it? | Data architecture |

## TEXT Level 4: Architect
At company level, boundaries decide how teams work. A good boundary lets one team deliver a feature alone. A bad one turns each feature into a meeting. So judge a cut by typical changes: take the last ten features and count how many boundaries each would cross.

Accept that some duplication is right. If booking and workshop each keep their own small view of a car, they can change alone. One perfect common car model, shared by all, connects everyone to everyone.

## TEXT A design decision
Partners such as travel portals want to book cars. Option one: give them access to the booking database. Option two: publish the internal API of the web shop. Option three: design a small partner API of its own with four operations.

The company chooses option three. Database access would freeze the tables for ever. The internal API changes weekly. A separate contract costs mapping code, but it can stay stable while everything behind it changes. For one partner who is part of the same company and releases together, option two would be enough.

## LIST Common mistakes
- Starting with tables. The rules end up scattered in the screens. Start with words, events and rules.
- One shared model for all teams. Every change needs everyone. Give each area its own.
- Showing internal structure in the API. Partners break with each refactoring. Map between them.
- No owner for a fact. Two systems show different addresses, and nobody knows which one is right.

## LIST Remember
- Learn the language of the business first.
- A boundary is good when typical changes stay inside it.
- Public contracts and stored data are the most expensive to change.
- Each fact has one system of record.
- Domain, API and table models may differ.
- A little duplication is cheaper than wrong coupling.

# Subtopic: Domain-driven design

# Lesson

## TEXT Big picture
Domain-driven design, or DDD, is a way to build software around the business and its language. Eric Evans described it in his book of 2003. It answers a common problem: experts say one thing, developers build another, and the rules get lost between screens and tables. DDD asks both to use one language, and puts the rules into the code where everyone can find them. It also shows where a large system should be cut.

## TEXT Level 1: Basics
Ask three people of a car rental what a car is. For booking it is a class with a price. For the station it is a vehicle with a number plate and a full tank. For the workshop it is a list of parts and repairs. All three are right, each in their own area.

DDD does not force them into one definition. It draws a line around each area and lets each word have exactly one meaning inside that line. It is like a border between countries: on each side the language is clear, and at the border you translate.

## TABLE Key terms
| Term | Meaning | Small example |
| Ubiquitous language | The same words in talks and code | Hand-over, not updateStatus3 |
| Bounded context | The area in which a model and its words are valid | Booking, Station, Workshop |
| Entity | Something with an identity that lasts | Rental 4711 |
| Value object | Something described only by its values | A period from Monday to Friday |
| Aggregate | Objects that are changed together under one rule keeper | A rental with its extras |
| Aggregate root | The only entrance to the aggregate | The rental |
| Domain event | A fact that matters to the business | Car returned |

## CODE First example
A value object with one rule. The period checks itself when it is created, so no invalid period can exist in the program. Overlap is written once, in the words of the business, and not in ten queries.
```java
record Period(LocalDate start, LocalDate end) {
    Period {
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("The end is before the start");
        }
    }

    boolean overlaps(Period other) {
        return !end.isBefore(other.start) && !other.end.isBefore(start);
    }
}
```

## STEPS Level 2: Working knowledge
DDD has two halves. The strategic half finds the boundaries:
1. Collect the events of the business with experts, often on a wall of sticky notes. This is called event storming.
2. Look where words change their meaning or where another group takes over.
3. Draw the bounded contexts and the relations between them. This is the context map.
4. Decide which part is the core domain, where the company wins its customers. Put your best people there; buy or simplify the rest.

The tactical half builds the inside of one context:
5. Model entities and value objects, with their rules inside.
6. Group those that must always be correct together into an aggregate.
7. Load and save whole aggregates through a repository.

## DIAGRAM Contexts of the car rental
Booking -> Station : car booked
Station -> Workshop : damage reported
Workshop -> Fleet : car repaired
Fleet -> Booking : cars available
Station -> Billing : car returned
Booking -> Billing : agreed price

## TEXT Level 3: Advanced
The aggregate is mainly a consistency boundary. Everything inside is right at the end of each transaction. Between aggregates you accept a delay and use events. This gives four practical rules. Change one aggregate per transaction. Keep aggregates small. Refer to other aggregates by their id, not by an object. Put a rule that must always hold inside one aggregate.

Size matters because of concurrency. If all rentals of a station were one aggregate, two clerks who change different rentals would block each other. With optimistic locking, the aggregate has a version number, and the second save fails if somebody else has changed it since it was loaded.

Some rules do not fit into one aggregate, for example "no two rentals of the same car overlap". Loading all rentals to check is slow and still not safe. Let the database guard such rules with a constraint, or make the calendar of one car its own small aggregate.

At the border to foreign systems, use an anti-corruption layer. It is a translator that keeps the odd words of an old system out of your model.

## CODE Production example
An aggregate as an experienced engineer writes it. There are no setters; the methods have the names of business actions, and each one protects its rule. The event tells other contexts what happened. This is better than a data class with a service around it, because no caller can forget the rule or go around it.
```java
class Rental {
    private final RentalId id;
    private final CarId carId;              // another aggregate, by id only
    private Period period;
    private Status status = Status.BOOKED;
    private final List<Object> events = new ArrayList<>();

    Rental(RentalId id, CarId carId, Period period) {
        this.id = id;
        this.carId = carId;
        this.period = period;
    }

    void handOver() {
        require(status == Status.BOOKED, "Only a booked rental can be handed over");
        status = Status.ACTIVE;
        events.add(new CarHandedOver(id, carId));
    }

    void extendTo(LocalDate newEnd) {
        require(status == Status.ACTIVE, "Only an active rental can be extended");
        require(newEnd.isAfter(period.end()), "The new end must be later");
        period = new Period(period.start(), newEnd);
        events.add(new RentalExtended(id, period));
    }

    List<Object> pullEvents() {
        List<Object> pulled = List.copyOf(events);
        events.clear();
        return pulled;
    }

    private static void require(boolean rule, String message) {
        if (!rule) {
            throw new IllegalStateException(message);
        }
    }
}
```

## TABLE This or that
| Aspect | Rich domain model | Transaction script | Generated CRUD |
| Rules live in | Entities and value objects | One procedure per use case | The database and the forms |
| Good at | Many rules that depend on each other | Few, clear steps | Keeping simple lists |
| Weak at | Effort, needs experts | Rules get copied | Any real rule |
| Example | Rental and pricing | Nightly export | List of stations |
| Choose when | The rules are your advantage | Logic is short | There is almost no logic |

## TEXT Level 4: Architect
The strategic half is worth more than the tactical one. Many teams copy entities and repositories and never ask where the contexts end. A system with clean boundaries and simple code inside is in far better shape than one with perfect aggregates and one large shared model.

A bounded context is a natural candidate for a module or a service, and one team should own it. One team may own several contexts; one context should not have several teams. A context must not become a service at once. Start with modules and learn whether the line is right.

The relations matter politically too. If your team depends on a system whose owners do not listen to you, you either follow their model or pay for a translator. Write this down honestly on the context map. It explains delays better than any plan.

DDD costs time with experts. For a tool that edits a few lists it is a waste. Use it where the business is complicated, not where only the technology is.

## DIAGRAM Core, support and foreign systems
Pricing core -> Booking : gives prices
Booking -> Pricing core : asks
Booking -> Customer accounts : bought product
Booking -> Translator : own words
Translator -> Old fleet system : its words
Station app -> Booking : reads rentals
Booking -> Billing : agreed price
Billing -> Accounting product : exports

## TEXT A design decision
The company wants a new pricing engine. The old fleet system knows the cars but uses codes from the 1990s. Option one: use its codes everywhere, which is quick. Option two: replace the old system first. Option three: build pricing with its own model and an anti-corruption layer that translates the codes.

They choose option three. Pricing is the core domain, so its model must be clear. A replacement of the fleet system would take years and bring no customer. The translator is extra code, but it is the only place to change when the old system goes. If the old system were due to end in three months, option one behind a small interface would be acceptable.

## LIST Common mistakes
- Only the tactical patterns. There are many repositories but one tangled model. Draw the context map first.
- Aggregates that are too large. Users get conflict errors. Split them and connect them by id.
- Entities with only getters and setters. Rules are copied into services. Move the rules to the data.
- One shared "Customer" class for all contexts. Each change needs all teams. Give each context its own view.
- Developers invent the words. Experts do not recognise their business. Use their terms, also in the code.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Entity or value object? | Identity against values, immutability, an example |
| Working | What is a bounded context? | One meaning per word, an example of a word that changes |
| Advanced | How large is an aggregate? | Rules that must hold at once, small, by id, locking |
| Architect | How do you cut a large system? | Events, language, teams, core domain, typical changes |

## LIST Remember
- One language for experts, developers and code.
- A word has one meaning inside one bounded context.
- An aggregate protects rules that must hold in every transaction.
- Keep aggregates small and refer to others by id.
- Strategic design is worth more than tactical patterns.
- Put the best effort into the core domain.
- Translate at the border to foreign models.

# Questions

## THEORY EASY
What is the difference between an entity and a value object?
ANSWER: An entity has an identity that stays the same while its data changes, for example a rental with its number. A value object is defined only by its values, for example an amount of money or a period; two with the same values are equal. Value objects should be immutable, so they can be shared safely and can check their own rules when they are created.
WHY: The same thing can be either, depending on the context. For a shop, a banknote is just a value; for the central bank, which tracks serial numbers, it is an entity.

## THEORY EASY
What is ubiquitous language, and how do you see that a team really uses it?
ANSWER: It is one set of words that experts and developers share within a bounded context. You see it when the names in the code, the tests, the tickets and the conversations are the same, so that an expert can follow the names in a test. If developers translate in their heads, for example "status 3 means handed over", it is missing.
WHY: Every translation is a place for errors. The language is valid only inside one context; the same word may mean something else next door.

## THEORY MEDIUM
What is an anti-corruption layer, and when is it worth the effort?
ANSWER: It is a layer that translates between your model and a foreign one, so that foreign terms and structures do not enter your code. It usually consists of an adapter for the technology and a translator for the meaning. It is worth it when the other model is old, badly suited or changes outside your control, and when your own model is important. For a simple and stable interface, a small mapping function is enough.
WHY: Without it, the oddities of the old system spread through the new one and stay there after the old system has been switched off.

## MULTIPLE_CHOICE MEDIUM
Why should an aggregate refer to another aggregate by its id and not by an object reference?
OPTIONS:
(*) It keeps the consistency boundary clear and avoids loading and changing both together
( ) Ids need less disk space than object references
( ) Object references cannot be stored in a relational database
( ) It makes both aggregates part of the same transaction
ANSWER: With an id, nobody can change the other aggregate by accident while saving this one, and only what is needed is loaded. Each aggregate stays the unit of one transaction.
WHY: Relational databases store references well, as foreign keys. The reason is about boundaries and concurrency, not about storage. The two aggregates should be in different transactions.

## SCENARIO MEDIUM
In a planning meeting, the sales team and the warehouse team argue about when an order is "complete". What does this tell you as an architect?
ANSWER: The word probably has two meanings: for sales, that it is paid; for the warehouse, that all parts are packed. This points to two bounded contexts. I ask both for concrete examples and events, give each meaning its own name, such as "order paid" and "shipment packed", and let each context keep its own status. An event connects them. I do not try to find one status that suits both.
WHY: A shared status field that means two things leads to rules with many exceptions. A dispute about words is one of the most reliable signs of a boundary.

## SCENARIO HARD
Users often get the message "this record was changed by someone else" when they edit different lines of the same large customer contract. What is wrong, and what do you change?
ANSWER: The contract is one aggregate with one version, so changes to different lines collide although they have nothing to do with each other. I ask which rules really cover several lines. If the lines are independent, each becomes its own aggregate with its own version and refers to the contract by id. If there is a common rule, such as a maximum total, I keep only the data needed for it together, for example the total in the contract, or accept that it is checked a little later.
WHY: Switching off the version check would silently lose changes. An aggregate should contain what a rule needs at once, not everything that is shown on one screen.

## THEORY HARD
A rule says that no two rentals of the same car may overlap. How do you enforce it when each rental is its own aggregate?
ANSWER: The rule spans many rentals, so a single rental cannot check it safely; two parallel bookings would both see a free car. I have three options. A database constraint, for example an exclusion constraint on car and period in PostgreSQL. A separate small aggregate "calendar of one car", so that all bookings of that car go through one version. Or I accept a rare conflict, detect it afterwards and compensate, for example with a car of a higher class.
WHY: Checking with a query before saving is not enough under concurrency. The third option is often how the business really works, because car rentals usually book a class and not a particular car.

## CODING MEDIUM
Write an immutable Java value object `Money` with amount and currency that can add another amount and refuses different currencies.
ANSWER: A record with `BigDecimal` and `Currency` is immutable and compares by value. The constructor fixes the number of decimal places, so that 10.0 and 10.00 are equal, and `plus` checks the currency.
WHY: `double` cannot represent amounts such as 0.10 exactly. `BigDecimal.equals` also compares the scale, so without the fixed scale two equal amounts could be unequal.
EXAMPLE:
```java
record Money(BigDecimal amount, Currency currency) {
    Money {
        Objects.requireNonNull(currency);
        // throws ArithmeticException if digits would be lost
        amount = amount.setScale(currency.getDefaultFractionDigits(), RoundingMode.UNNECESSARY);
    }

    Money plus(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("Different currencies");
        }
        return new Money(amount.add(other.amount), currency);
    }
}
```

# Subtopic: API design

# Lesson

## TEXT Big picture
An API, an application programming interface, is the agreed way in which one program uses another. Its design decides how easily others can use your system and how freely you can change what lies behind it. Before clear APIs, programs read each other's files and tables, and every change broke somebody. A good API is a small, stable promise. It is written for the caller, not for the one who builds it.

## TEXT Level 1: Basics
A restaurant menu is an API. It lists what you can order and what you get. You do not need to know the kitchen, and the cook may buy a new oven without telling you. But if the menu changes every day without notice, guests are lost.

On the web, most APIs use HTTP. An address names a thing, such as a booking. A method says what to do: GET reads, POST creates, PUT replaces, PATCH changes a part, DELETE removes. A status code says how it went.

Our example is a car rental whose partners create bookings.

## TABLE Key terms
| Term | Meaning | Small example |
| Resource | A thing with an address | /bookings/4711 |
| Safe method | Changes nothing | GET |
| Idempotent method | Repeating has the same effect as once | PUT, DELETE |
| Status code | The result in one number | 201 created, 409 conflict |
| Contract | The written description of the API | An OpenAPI file |
| Breaking change | A change that stops existing callers | Removing a field |
| Pagination | Giving a long list in pieces | 50 bookings per call |

## CODE First example
A booking is created. The address names the collection, POST adds to it. The answer 201 says that something new exists, and the Location line says where. Dates use the ISO format, so nobody confuses day and month.
```http
POST /v1/bookings HTTP/1.1
Host: api.cars.example
Content-Type: application/json

{ "carClass": "COMPACT", "start": "2026-07-01", "end": "2026-07-05" }

HTTP/1.1 201 Created
Location: /v1/bookings/4711
Content-Type: application/json

{ "id": 4711, "status": "CONFIRMED", "carClass": "COMPACT",
  "start": "2026-07-01", "end": "2026-07-05" }
```

## STEPS Level 2: Working knowledge
How an API is designed in daily work:
1. Write down what callers want to achieve, in their words. Do not start from your tables.
2. Name the resources with plural nouns, and use the methods for the actions.
3. Write the contract first, for example in OpenAPI, with examples and errors. Show it to a real caller before you build it.
4. Use one form for all errors. RFC 9457 defines one, called problem details.
5. Limit each list with a maximum page size from the first day.
6. Check in the build that the code matches the contract and that a change does not break it.

Choose status codes with care: 4xx means that the caller must change something, 5xx that the server failed. Programs decide by this number whether to try again.

## DIAGRAM Contract first
Caller needs -> API contract : described in
API contract -> Review by callers : examples
Review by callers -> API contract : improve
API contract -> Server code : checked against
API contract -> Client code : generated from
API contract -> Documentation : generated from

## TEXT Level 3: Advanced
Networks lose answers. A partner sends a booking, the connection breaks, and it does not know whether the booking exists. If it repeats the POST, there may be two. An idempotency key solves this: the caller sends a unique key with the request, the server stores the key with the result, and a second request with the same key gets the stored result.

Pages by number become slow and wrong. To skip 100,000 rows, the database usually has to read them first, and a new row shifts all pages. A cursor is better: "50 bookings after this one". It stays fast with an index.

Two callers may change the same booking. Return a version in the ETag header, and ask for it in If-Match when somebody changes the booking. If the version is old, answer 412, and nobody overwrites anyone.

Security belongs in the design. Check at every address whether this caller may see this object, not only whether they are logged in. Missing checks of this kind are at the top of the OWASP list for API risks. Limit the number of calls, and never return internal errors.

## CODE Production example
The creation of a booking as an experienced engineer describes it in OpenAPI. Compared with the first example, the caller can repeat it safely, invalid input is refused early, and each error has one known form. Because it is a contract, a tool can check it on every change.
```yaml
paths:
  /v1/bookings:
    post:
      operationId: createBooking
      parameters:
        - name: Idempotency-Key
          in: header
          required: true
          schema: { type: string, format: uuid }
      requestBody:
        required: true
        content:
          application/json:
            schema: { $ref: '#/components/schemas/NewBooking' }
      responses:
        '201':
          description: Created, or the stored result of the same key
          headers:
            Location: { schema: { type: string } }
          content:
            application/json:
              schema: { $ref: '#/components/schemas/Booking' }
        '409':
          description: No car of this class is free in this period
          content:
            application/problem+json:
              schema: { $ref: '#/components/schemas/Problem' }
        '429':
          description: Too many requests
          headers:
            Retry-After: { schema: { type: integer } }
components:
  schemas:
    NewBooking:
      type: object
      required: [carClass, start, end]
      properties:
        carClass: { type: string, enum: [COMPACT, FAMILY, VAN] }
        start: { type: string, format: date }
        end: { type: string, format: date }
```

## TABLE This or that
| Aspect | REST over HTTP | gRPC | GraphQL | Events |
| Idea | Resources and methods | Calling remote functions | Caller picks the fields | Telling what happened |
| Format | Usually JSON | Binary, Protocol Buffers | JSON | Any |
| Strength | Everybody can use it, caching | Fast, strict types, streaming | Many different screens | Loose coupling |
| Weakness | Many calls for one screen | Browsers need a proxy | Hard to cache and to limit | No direct answer |
| Choose when | Public and partner APIs | Calls between own services | Varied clients of your own | Others should react |

## TEXT Level 4: Architect
An API is a product with customers. It needs an owner, a support channel, a list of changes and a plan for its end. The cost of a mistake grows with the number of callers you do not know. So publish little: a field you never showed can be changed at any time.

Prefer growing to versions. Adding optional fields and new addresses breaks nobody, if callers ignore what they do not know. A new version is for real breaks only, because each version must be run, tested and secured until the last caller has moved. Measure who uses what; without this you can never switch anything off.

For many teams, shared rules matter more than perfect rules. The same names, errors, dates and paging everywhere save each caller time. Check them with a linter instead of a committee.

An API gateway in front of the services can do the login check, limits and logging in one place. Keep business rules out of it, or it becomes a monolith that nobody owns.

## DIAGRAM APIs at the edge and inside
Travel portal -> API gateway : partner API, REST
Mobile app -> API gateway : app API
API gateway -> Booking service : checked calls
Booking service -> Pricing service : gRPC
Booking service -> Event broker : booking created
Event broker -> Partner webhook sender : reacts
Partner webhook sender -> Travel portal : signed call

## TEXT A design decision
The price of a booking was one number. Now partners need net price, tax and currency. Forty partners use the field "price". Option one: change the field to an object, in a new version. Option two: keep "price" and add "priceDetails". Option three: change it and send all partners an email.

The team takes option two. No partner breaks, and those who need more can use it at once. The API keeps a slightly redundant field, which the documentation marks as old. Option three would stop forty companies on one day. If the meaning of the whole booking had changed, for example to several cars at once, a new version would be right.

## LIST Common mistakes
- Copying tables into the API. A renamed column breaks partners. Design from the caller's tasks and map.
- Status 200 with an error in the body. Monitoring sees no failures and callers go on. Use the status codes.
- Lists without a limit. It works in the test and breaks after a year. Set a maximum from the start.
- Checking only the login. Changing the number in the address shows someone else's booking. Check the owner each time.
- A new version for each small change. Old versions pile up. Add, do not change.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | PUT or PATCH? | Replace against partial change, idempotency |
| Working | Design an API for bookings | Resources, methods, codes, errors, paging |
| Advanced | The caller got no answer. What now? | Idempotency key, stored result, the same answer |
| Architect | How do you end an old version? | Usage data, notice, dates, migration help, brown-outs |

## LIST Remember
- Design from the caller's tasks, not from the tables.
- The contract comes before the code.
- Every list has a limit.
- Creating something needs an idempotency key.
- Check access to each object, not only the login.
- Add fields; do not change or remove them.
- Publish little, because every public field is a promise.

# Questions

## THEORY EASY
What is the difference between PUT and PATCH?
ANSWER: PUT replaces the whole resource with the one that is sent; a field that is missing in the request is missing afterwards too. PATCH changes only the parts named in the request. PUT is idempotent by definition. PATCH is not necessarily: "set the status to closed" can be repeated safely, "add 1 to the counter" cannot.
WHY: Using PUT for partial changes is a common mistake: a caller that does not know a new field deletes it by accident.

## MULTIPLE_CHOICE EASY
A logged-in user asks for a document that exists but that they may not see. Which status code is correct?
OPTIONS:
( ) 401 Unauthorized
( ) 400 Bad Request
(*) 403 Forbidden
( ) 500 Internal Server Error
ANSWER: The server knows who the user is and refuses the access: 403. Many APIs answer 404 instead when even the existence of the document should stay secret, which the HTTP standard allows.
WHY: Despite its name, 401 means that the login is missing or invalid. 400 is for a malformed request and 500 for a failure of the server.

## THEORY MEDIUM
Offset or cursor pagination: how do they differ, and which one do you choose?
ANSWER: Offset pagination says "skip 1,000, give me 50". It is simple and allows jumping to a page, but it gets slower the further you go, and rows inserted meanwhile lead to repeated or missed entries. Cursor pagination says "give me 50 after this entry"; with an index it stays fast and stable, but there are no page numbers. I choose a cursor for large or fast-changing lists and for APIs, and an offset for small lists in an admin screen.
WHY: The cursor needs a unique order, for example creation time plus id. With the time alone, entries of the same moment are skipped.

## THEORY MEDIUM
Which changes to a JSON API are breaking, and which are not?
ANSWER: Usually safe: adding an optional request field, adding a response field, adding a new address. Breaking: removing or renaming a field, changing its type or meaning, making an optional field required, tightening a validation rule, or changing a status code that callers check. A new value in a list of fixed values is risky, because many callers do not expect it.
WHY: Adding response fields is safe only if callers ignore unknown fields, so the documentation must demand it. A change of meaning, for example from net to gross price, is the most dangerous, because no tool notices it.

## SCENARIO MEDIUM
A mobile app needs data from six services to draw its start page and makes 14 calls. Users with a slow connection complain. What do you propose?
ANSWER: I would add a backend for the app that offers one call for the start page. It asks the services in parallel within the data centre, sets a deadline for each, leaves out optional parts when they are late, and sends only the fields the screen needs. The team of the app should own it, since it changes with the screen. GraphQL is an alternative if many different clients need varied combinations.
WHY: The time is mostly lost in the round trips of the mobile network, not in the services. Changing the general services to suit one screen would couple them to it.

## SCENARIO HARD
You must switch off version 1 of a public API that 300 customers use, some of whom have not answered your emails. How do you proceed?
ANSWER: I first measure which customers call which operations of version 1. Then I announce a date with enough time and give a migration guide with examples for the operations that are really used. The responses carry a `Deprecation` and a `Sunset` header. I contact the largest remaining users directly. Shortly before the end, I plan short announced interruptions, so that customers who read no emails notice it while the old version can still be switched on again. After the date, version 1 answers 410 with a link to the guide.
WHY: Without usage data you either never switch it off or you hurt somebody important by surprise. The contract must be checked too, since it may promise a longer period.

## THEORY HARD
What does a server have to do to implement idempotency keys correctly?
ANSWER: It stores the key per caller in the same transaction as the result, with a unique constraint, so that two parallel requests with the same key cannot both do the work. It also stores a fingerprint of the request and refuses the same key with other content. A repetition gets the stored status and body. While the first request is still running, the second gets a clear answer such as 409. Keys are kept for a documented time, for example 24 hours.
WHY: The usual mistakes are to check the key first and save it later, which fails with parallel requests, and to store the key in a cache that is separate from the data, so that one can exist without the other.

## CODE_OUTPUT MEDIUM
An API uses offset pagination, newest entry first, with 2 entries per page. A client reads page 1. Then entry F is added, and the client reads page 2. Which entries does the client see in total, in order?

```text
At the start, newest first:  E, D, C, B, A
Page 1 = skip 0, take 2
-- F is added --
Page 2 = skip 2, take 2
```
ANSWER: E, D, D, C. Page 1 returns E and D. After F is added, the list is F, E, D, C, B, A; skipping two entries leaves D and C. So D appears twice and F is never seen.
WHY: A deleted entry has the opposite effect: one is skipped. A cursor such as "after D" returns C and B, whatever happens at the start of the list.

# Subtopic: Data architecture

# Lesson

## TEXT Big picture
Data architecture decides where each fact is stored, who owns it, how it moves, and how long it is kept. When companies had one database, these questions hardly came up. Today a company has dozens of stores, and the same customer exists in many of them. Without a plan, reports disagree, nobody dares to delete anything, and the daily business slows down when someone starts a large evaluation. Data usually lives longer than programs, so these decisions last.

## TEXT Level 1: Basics
Think of a library. Each book has one shelf, and the catalog says where. The reading room holds copies of popular books. The archive keeps old volumes, cheap but slow. Nobody corrects a mistake in the copy; they correct the original.

Data needs the same order: one original for each fact, copies for quick reading, an archive, and a catalog.

Our example is a car rental. The rental system runs the daily business. The management wants to know which car classes earn most.

## TABLE Key terms
| Term | Meaning | Small example |
| OLTP | Many small reads and writes of the daily business | Save one booking |
| OLAP | Few large evaluations | Revenue per class and month |
| System of record | The place where a fact is original | Booking system for bookings |
| Normalisation | Storing each fact only once | Station address in one table |
| Denormalisation | Storing copies to read faster | Station name in the report table |
| Index | A sorted helper that finds rows quickly | Bookings by customer |
| Lineage | Where a number comes from | Report, warehouse, booking system |

## CODE First example
The question of the management as one query. It must read all bookings of a year and add them up. A normal booking reads one row by its number. These two kinds of work are the reason for two kinds of databases.
```sql
SELECT car_class,
       date_trunc('month', start_date) AS month,
       sum(price)                      AS revenue
FROM   bookings
WHERE  start_date >= DATE '2026-01-01'
AND    start_date <  DATE '2027-01-01'
GROUP  BY car_class, month
ORDER  BY month, revenue DESC;
```

## STEPS Level 2: Working knowledge
How to choose the storage for a new area:
1. List the most important questions and changes: how often, how quickly, how much data.
2. Start with a relational database. It handles relations, transactions and most questions well.
3. Create indexes for the frequent questions. Each index makes reading faster and writing slower.
4. Add another kind of store only for a need that the first cannot meet, such as text search or years of sensor values.
5. Name the system of record, and treat every other store as a copy that can be rebuilt.
6. Copy data for evaluations to a separate store, so that a large report does not slow down the bookings.

## DIAGRAM Daily business and evaluation
Booking system -> Booking database : writes
Booking database -> Change stream : each change
Change stream -> Data warehouse : loads
Station system -> Data warehouse : loads nightly
Data warehouse -> Revenue report : answers
Data warehouse -> Forecast model : trains

## TEXT Level 3: Advanced
Row and column stores explain why the two worlds differ. A row store keeps all fields of one booking together, which is ideal to load or change one booking. A column store keeps all prices together. The revenue query then reads only three columns, and similar values compress well. Changing a single booking is slow there.

When one server is no longer enough, partitioning splits a large table into parts, for example by month. Queries for one month read one part, and old months can be removed at once. Sharding goes further and puts the parts on different servers. Then joins and transactions across parts become difficult, so sharding comes last, after indexes, copies and a larger server.

Changing the schema of a running system needs care. Old and new program versions run at the same time during a release. The pattern is called expand and contract: add the new column, write both, fill the old rows, read the new one, and only later remove the old one.

Isolation levels matter as well. At the default level of many databases, two transactions can each read the same state and together break a rule that each of them checked alone.

## CODE Production example
The column "customer_name" is to become two columns, without downtime. Each step is a release of its own and can be stopped. It is better than one large change, because a single ALTER with an immediate removal would break the old program version that is still running, and one huge UPDATE would hold locks for a long time.
```sql
-- Release 1: expand. Old programs do not notice.
ALTER TABLE customers ADD COLUMN first_name text;
ALTER TABLE customers ADD COLUMN last_name  text;

-- Release 2: the program writes old and new columns.
-- Then fill old rows in small batches; repeat until 0 rows change.
UPDATE customers
SET    first_name = split_part(customer_name, ' ', 1),
       last_name  = substr(customer_name,
                           length(split_part(customer_name, ' ', 1)) + 2)
WHERE  id IN (SELECT id
              FROM   customers
              WHERE  last_name IS NULL
              ORDER  BY id
              LIMIT  1000);

-- Release 3: the program reads only the new columns.

-- Release 4: contract, after a safe waiting time.
ALTER TABLE customers DROP COLUMN customer_name;
```

## TABLE This or that
| Aspect | Relational | Document | Key-value | Column store | Search index |
| Best at | Relations and rules | Whole objects | One value by key | Sums over many rows | Text and filters |
| Weak at | Very large write loads | Joins | Any other question | Single changes | Being the original |
| Example | PostgreSQL | MongoDB | Redis | ClickHouse | OpenSearch |
| Choose when | Default for business data | Objects of varied shape | Sessions, caches | Reports | Searching |

## TEXT Level 4: Architect
The hard questions are about ownership. Who may change a customer's address? Who is asked when a number looks wrong? Give each kind of data an owning team, publish the data with a description and a promised quality, and let others use that and not the internal tables. This idea, data as a product, is the core of what is called a data mesh. It pays in large companies with many data teams; a smaller one is better served by one good central warehouse.

Each extra kind of database costs backups, updates, monitoring and knowledge. Five specialised stores for five services may each be the best choice and together be more than the company can run.

Plan the end of data at the beginning. Law and cost both ask how long it is kept. Personal data that was copied to ten places must be deleted in ten places, so record the lineage. Keep the number of copies small.

## DIAGRAM Data in the whole company
Booking team -> Bookings product : publishes
Fleet team -> Cars product : publishes
Bookings product -> Data platform : described data
Cars product -> Data platform : described data
Data platform -> Finance reports : reads
Data platform -> Pricing model : reads
Data catalog -> Data platform : lists and owners
Deletion service -> Data platform : removes persons

## TEXT A design decision
Reports slow down the booking database at noon. Option one: run reports on a read replica. Option two: build a data warehouse with a column store. Option three: move the reports to the night.

The company starts with option one. It is ready within days, and the reports are the same SQL. But it knows the limits: the replica has the same tables and is not faster for large sums, and data from the fleet system is missing. When the management wants to combine both systems, the warehouse is built, and the first reports move there. If reports from several systems had been needed from the start, the replica would have been a detour.

## LIST Common mistakes
- Reports on the live database. Bookings get slow at noon. Use a copy.
- A new database type for each project. Nobody can run them all. Agree on two or three.
- Copies without an owner. Two reports show different numbers. Name the system of record.
- Changing a column and the program at once. The release fails in between. Expand first, contract later.
- Keeping everything for ever. Costs and legal risks grow. Set a period for each kind of data.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | OLTP against OLAP | Small changes against large sums, row and column stores |
| Working | Rename a column without downtime | Expand and contract, both versions running |
| Advanced | The table has a billion rows. What now? | Measure, index, partition, archive, sharding last |
| Architect | Warehouse or data mesh? | Size, ownership, quality, skills, cost |

## LIST Remember
- Each fact has one system of record; the rest are copies.
- Start relational, and add others for a proven need.
- Separate daily business from large evaluations.
- Rows for single changes, columns for sums.
- Change schemas in steps: expand, move, contract.
- Shard last.
- Decide on deletion when you decide on storage.

# Questions

## THEORY EASY
What is a system of record?
ANSWER: It is the one system whose value counts for a certain kind of data. For example, the booking system for bookings and the personnel system for employees. Other systems may keep copies, but corrections are made at the source and flow to the copies. When two reports disagree, it says which number is right.
WHY: One system can be the record for some data and hold copies of other data. The most common problem is that nobody has decided it, so both systems accept changes.

## THEORY MEDIUM
What is denormalisation, and when is it justified?
ANSWER: It stores a fact more than once so that reading needs fewer joins, for example the customer's name in each order row. It is justified when a frequent read is proven to be too slow and the copy can be kept right, or when the old value should stay, such as the address at the time of the order. The price is extra writes and the danger that copies differ.
WHY: Start normalised and measure. The address on an old invoice is not really a copy: it is a fact of its own that must not change when the customer moves.

## MULTIPLE_CHOICE MEDIUM
Why is a column store fast for "sum of all prices in 2026" over many millions of rows?
OPTIONS:
( ) It keeps all rows in memory
(*) It reads only the needed columns, and similar values compress well
( ) It creates an index for each column automatically
( ) It allows no more than one query at a time
ANSWER: The values of one column lie together, so the query reads only price and date and skips all other fields. Values of the same kind compress well, so even less is read from disk.
WHY: The same layout makes it slow to change single rows, because one row is spread over many places. For that reason it does not replace the database of the daily business.

## THEORY MEDIUM
What is change data capture (CDC), and why is it often better than a nightly export?
ANSWER: CDC reads the changes from the transaction log of the database and passes them on as a stream. The copies are seconds old, deletions are included, and the source is loaded evenly without large queries. A nightly export is up to a day old, often misses deleted rows, and puts a heavy load on the source at one time.
WHY: CDC exposes the internal tables, so a renamed column breaks the readers. Between teams, a published event or view with a stable form is the better contract. For a small daily report, the export may still be the simplest answer.

## SCENARIO HARD
A table has grown to two billion rows, and queries get slower every month. Most users look at the last 90 days. What do you do, in which order?
ANSWER: I measure first: which queries are slow, and what do their plans say? Often an index that fits the filter and the order solves the main part. Next I partition the table by month, so that queries for recent data touch only a few parts, and old months can be removed quickly. Then I agree with the business how long data must stay available and move older months to cheaper storage. Large evaluations go to a copy. Sharding comes only if writes or recent data alone exceed one server.
WHY: Partitioning helps only queries that filter by the partition key. Sharding at the beginning would bring the largest cost for a problem that is mostly old data.

## SCENARIO HARD
The finance report shows 1.2 million in revenue for March, the sales report 1.3 million. Management is angry. How do you approach it?
ANSWER: I do not start with the code but with the definitions. Does revenue count at booking, at return or at payment, with or without tax and cancellations, and in which time zone does March end? Then I follow both numbers back to their source and compare a sample of bookings. Usually both are right for different questions. The lasting solution is one agreed definition with an owner, calculated in one place and used by both reports, with different names for figures that really differ.
WHY: Repairing one report until the numbers match hides the cause. Next month they differ again.

## CODING MEDIUM
A query for the newest bookings of one customer is slow: `SELECT id, start_date FROM bookings WHERE customer_id = 42 ORDER BY start_date DESC LIMIT 10`. Which index do you create in PostgreSQL, and why in this order?
ANSWER: An index on `(customer_id, start_date DESC)`. The database goes directly to the entries of the customer, finds them already sorted by date, and stops after ten. The equality column comes first and the sort column second.
WHY: With the columns the other way round, the index is sorted by date over all customers, and the database would search through foreign bookings. A plain index would work too, because PostgreSQL can read it backwards. With `INCLUDE (id)`, the query can often be answered from the index alone.
EXAMPLE:
```sql
CREATE INDEX CONCURRENTLY idx_bookings_customer_start
    ON bookings (customer_id, start_date DESC) INCLUDE (id);
```

## THEORY HARD
A customer asks for the deletion of their personal data. Why is this an architecture question, and how do you prepare for it?
ANSWER: The data is not in one place: there are copies in caches, search indexes, the warehouse, logs, event streams, backups and at partners. So the design must know where personal data flows. I prepare by keeping few copies, using an internal id instead of names in events and logs, recording the lineage, and having one deletion process that informs all owners and collects their confirmations. For stores that cannot delete single entries, I encrypt per person and destroy the key. Data that must be kept by law, such as invoices, is locked instead of deleted.
WHY: Backups are usually handled by their limited life and by repeating the deletions after a restore. The exact duties depend on the law that applies, so legal advice belongs in the process.
