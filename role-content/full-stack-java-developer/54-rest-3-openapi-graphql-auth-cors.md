# Topic: REST API and Web Fundamentals

# Subtopic: API documentation with OpenAPI

# Lesson

## TEXT Big picture
An interface without a description only exists in the heads of its developers. Everybody else has to ask, guess or read the code. OpenAPI is a format in which an interface is described completely: addresses, parameters, formats, errors, examples. As a machine can read it, one file provides a page for reading and trying out, client code in any language, a simulated server for the front end, and an automatic check on whether a change breaks anybody. The description thus becomes a contract instead of a document that is out of date after two weeks. This lesson shows how the format is structured, whether to write the description or the code first, and how to keep both together.

## TEXT Level 1: Basics
Think of the plan of an electrical installation. The electrician, the painter and the later owner look at the same plan. Nobody has to open the wall to find out where the cables are.

A plan is only useful if it is right. If something is altered without changing the plan, somebody will drill into a cable. So the best plan is one that is checked against the real wall automatically.

## TABLE Key terms
| Term | Meaning | Example |
| paths | Addresses with their methods | /films/{id} |
| operationId | Unique name of an operation | getFilm |
| schema | Structure of a value | Film |
| components | Reusable parts | Referenced by $ref |
| Contract first | Description before code | Generate from it |
| Code first | Description from code | springdoc |
| Mock server | Answers with examples | Prism |

## CODE First example
A complete, small description. Error answers belong in it just as much as the good case.
```yaml
openapi: 3.1.0
info: { title: Cinema API, version: 1.4.0 }
paths:
  /films/{id}:
    get:
      operationId: getFilm
      summary: One film
      parameters:
        - { name: id, in: path, required: true, schema: { type: integer, minimum: 1 } }
      responses:
        '200':
          description: The film
          content:
            application/json:
              schema: { $ref: '#/components/schemas/Film' }
              example: { id: 7, title: Alien, minutes: 117 }
        '404': { $ref: '#/components/responses/NotFound' }
components:
  schemas:
    Film:
      type: object
      required: [id, title]
      properties:
        id: { type: integer }
        title: { type: string, maxLength: 200 }
        minutes: { type: [integer, 'null'], minimum: 1 }
  responses:
    NotFound:
      description: There is no such film
      content:
        application/problem+json:
          schema: { type: object, properties: { type: { type: string }, detail: { type: string } } }
```

## STEPS Level 2: Working knowledge
What belongs to every operation:
1. A unique operationId. Generated clients use it as the name of the method.
2. A short summary, and in the description what is not obvious: rights, limits, side effects.
3. All parameters with type, limits and default.
4. All answers, including the usual errors, preferably as a shared component.
5. A realistic example.

Accuracy in schemas:
6. State required. Everything else is optional, and generated clients then contain null checks.
7. Describe formats: date-time, uuid, email.
8. For enumerations, state that new values may be added.

With Spring Boot:
9. springdoc-openapi reads the controllers and delivers /v3/api-docs and a page for trying things out.
10. Bean Validation annotations become limits in the schema automatically.
11. Store the generated file in the repository. So every change to the interface is visible in the review.
12. In production, do not show the page publicly unless the interface is public.

## DIAGRAM One file, many uses
OpenAPI file -> Documentation : for reading
OpenAPI file -> Client code : generated
OpenAPI file -> Mock server : for the front end
OpenAPI file -> Compatibility check : in the pipeline
OpenAPI file -> Contract test : against the service

## TEXT Level 3: Advanced
Contract first: the description is written and discussed before there is any code. Both sides can start at the same time, the front end against a simulated server. A generator creates interfaces for the controllers. The price: a further tool, and generated code that is sometimes awkward.

Code first: controllers are written, and the description results from them. Fast and always consistent with the code, but the design happens incidentally, and changes slip through unnoticed. This is where the file in the repository and a check for breaking changes help.

A comparison tool such as oasdiff reports in the pipeline: field removed, parameter now mandatory, enumeration value gone. It knows only the structure. If the meaning changes, it remains silent.

Versions: 3.0 used its own dialect for schemas, with nullable. 3.1 uses JSON Schema completely, where a type can be a list. 3.2 adds, among other things, better support for streams of events. Not all tools support the latest version, so check before upgrading.

Polymorphism with oneOf and a discriminator is possible, but many generators create poor code for it. Keep public formats simple.

A description can be right in form and still be useless. "Returns the film" for getFilm says nothing. Say what a caller cannot see: that cancelled showings are included, or that the price may change until booking.

## CODE Production example
A simple check for breaking changes between two versions of a schema, as it runs in the pipeline. Real tools check much more, but the idea is visible here.
```java
import java.util.*;

record Field(String type, boolean required) {}

class SchemaDiff {
    /** What clients receive: removing or loosening something breaks them. */
    static List<String> breaksReaders(Map<String, Field> before, Map<String, Field> after) {
        List<String> problems = new ArrayList<>();
        new TreeMap<>(before).forEach((name, old) -> {
            Field now = after.get(name);
            if (now == null) problems.add(name + " was removed");
            else if (!now.type().equals(old.type())) problems.add(name + " changed from " + old.type() + " to " + now.type());
            else if (old.required() && !now.required()) problems.add(name + " may now be missing");
        });
        return problems;
    }

    /** What clients send: demanding something new breaks them. */
    static List<String> breaksWriters(Map<String, Field> before, Map<String, Field> after) {
        List<String> problems = new ArrayList<>();
        new TreeMap<>(after).forEach((name, now) -> {
            Field old = before.get(name);
            if (now.required() && (old == null || !old.required())) problems.add(name + " is now required");
            else if (old != null && !now.type().equals(old.type())) problems.add(name + " changed from " + old.type() + " to " + now.type());
        });
        return problems;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Several teams start in parallel | Contract first | Agreement before code |
| One team, internal interface | Code first | Less effort |
| Partners in several languages | Generated clients | Fewer errors |
| Events instead of requests | AsyncAPI | Describes messages |
| Only internal, high throughput | gRPC with protobuf | Contract included |

## TEXT Level 4: Architect
The value lies not in the page but in the automatic check. Lay down: no merge if the description contains a break that has not been approved. Then compatibility is no longer a question of attention.

Collect all descriptions in one place, a catalogue with the owner, status and contact. In large companies, most duplicate interfaces are created because nobody knew about the first one.

A good description is increasingly read by programs that decide on their own which call they need. Clear names, meaningful descriptions and precise errors help them as much as people.

## TEXT A design decision
The front end often breaks because the service changes fields. Option one: agree to inform each other. Option two: generated TypeScript types from the file in the service. Option three: a shared repository for both.

Option one has already failed. Option three does not solve it for the app of the partner. The team chooses option two: the front end copies the file, generates types, and the build fails if something no longer fits.

## LIST Common mistakes
- Only the good case described. Errors are a surprise. All answers.
- Description maintained by hand next to the code. Outdated. Generate or test.
- No required. Everything optional in the client. State it.
- operationId changed. Generated clients break. Keep it stable.
- Description repeats the name. No help. Say what is not obvious.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is OpenAPI? | Machine-readable contract |
| Working | How do you create it with Spring? | springdoc, file in the repository |
| Advanced | Contract first or code first? | Parallel work, effort |
| Architect | How do you prevent breaking changes? | Comparison in the pipeline |

## LIST Remember
- One file, many uses.
- Errors belong in it.
- Check automatically, not by attention.
- Say what cannot be seen.
- Structure is not meaning.

# Questions

## THEORY MEDIUM
Compare "contract first" and "code first" with OpenAPI. When do you choose which?
ANSWER: Contract first: the description is agreed on before programming. Front end and service can start at the same time, errors in the design are noticed early, and code is generated from it. This suits several teams, partners and public interfaces. Code first: the description is generated from the code, for example with springdoc. This is quicker and always matches the code, but the design easily happens incidentally. This suits one team with an internal interface.
WHY: In both cases, there must be only one source. The worst variant is a third: a description maintained by hand next to the code. It is wrong after a few weeks.

## MULTIPLE_CHOICE MEDIUM
In a schema for an **answer**, which change breaks existing clients?
OPTIONS:
( ) A new optional field is added
( ) The description of a field is reworded
(*) A field that was in `required` is now optional
( ) A field that was optional is now in `required`
ANSWER: Clients rely on the field always being there and do not check for its absence.
WHY: For a **request**, it is exactly the other way round: there, a field that becomes mandatory breaks clients, and one that becomes optional does not. Whoever checks changes must therefore know the direction. If the same schema is used for both, almost every change is problematic for one side, which speaks for separate ones.

## MULTIPLE_CHOICE HARD
What does `minutes: { type: [integer, 'null'] }` together with `required: [minutes]` mean in OpenAPI 3.1?
OPTIONS:
( ) The field may be missing, but if it is there, it must be a number
(*) The field must always be present, but its value may be `null`
( ) Contradiction: a mandatory field cannot be `null`
( ) The field may be missing or `null`
ANSWER: `required` concerns the presence of the name, `type` the value. They are independent of each other.
WHY: In 3.0, this was written as `nullable: true`. Many Java applications do not distinguish "missing" and `null`, since both become `null` in the object. This causes problems with partial changes, where "missing" means "leave as it is" and `null` means "delete".

## CODING MEDIUM
Describe `POST /bookings` in OpenAPI 3.1: body with `showingId` (integer, required) and `seats` (1 to 10, required), a mandatory header `Idempotency-Key` as a UUID, answers 201 with a `Location` header, 409 and 422.
ANSWER: Parameters in the header are listed under `parameters` with `in: header`. The headers of the answer have a section of their own.
WHY: The limits in the schema allow checks in the generated client, before a request is even sent. 409 and 422 refer to the same error format. In practice, 401 and 429 would be added, best as shared components.
EXAMPLE:
```yaml
openapi: 3.1.0
info: { title: Cinema API, version: 1.5.0 }
paths:
  /bookings:
    post:
      operationId: createBooking
      summary: Book seats for a showing
      parameters:
        - name: Idempotency-Key
          in: header
          required: true
          description: One UUID per purchase. Send the same one again when repeating.
          schema: { type: string, format: uuid }
      requestBody:
        required: true
        content:
          application/json:
            schema:
              type: object
              required: [showingId, seats]
              properties:
                showingId: { type: integer }
                seats: { type: integer, minimum: 1, maximum: 10 }
      responses:
        '201':
          description: Booked
          headers:
            Location: { description: Address of the booking, schema: { type: string } }
        '409': { $ref: '#/components/responses/Problem' }
        '422': { $ref: '#/components/responses/Problem' }
components:
  responses:
    Problem:
      description: Error according to RFC 9457
      content:
        application/problem+json:
          schema: { type: object, required: [type, status], properties: { type: { type: string }, status: { type: integer }, detail: { type: string } } }
```

## CODING HARD
Write a method that finds violations in a list of operations (method, path, operationId, answers): `operationId` missing or duplicated, no answer in the 4xx range, placeholders in the path that are not listed as parameters. This is the core of a check in the pipeline.
ANSWER: Go through all operations, remember the ids already seen, and find placeholders with a regular expression.
WHY: Such rules are quickly written and save many discussions in reviews. Ready-made tools (Spectral, Redocly) have dozens of them and permit your own. It is important that the check breaks the build, as warnings are ignored.
EXAMPLE:
```java
import java.util.*;
import java.util.regex.*;

record Operation(String method, String path, String operationId, Set<String> pathParameters, Set<Integer> statuses) {}

class SpecLint {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([^}]+)}");

    static List<String> problems(List<Operation> operations) {
        List<String> problems = new ArrayList<>();
        Map<String, String> seen = new HashMap<>();
        for (Operation operation : operations) {
            String name = operation.method() + " " + operation.path();
            if (operation.operationId() == null || operation.operationId().isBlank()) {
                problems.add(name + ": operationId is missing");
            } else {
                String other = seen.putIfAbsent(operation.operationId(), name);
                if (other != null) problems.add(name + ": operationId already used by " + other);
            }
            if (operation.statuses().stream().noneMatch(status -> status >= 400 && status < 500)) {
                problems.add(name + ": no 4xx answer described");
            }
            Matcher matcher = PLACEHOLDER.matcher(operation.path());
            while (matcher.find()) {
                if (!operation.pathParameters().contains(matcher.group(1))) {
                    problems.add(name + ": parameter " + matcher.group(1) + " is not described");
                }
            }
        }
        return problems;
    }
}
```

## SCENARIO HARD
In your service, the OpenAPI page is generated from the code. Partners complain that the description is "right but useless", and that a change last month broke their import. What do you improve?
ANSWER: Two problems: the content does not help, and changes are not noticed.
- Store the generated file in the repository. A test compares it with the present state, so that every change is visible in the review.
- In the pipeline, compare with the last published version (for example `oasdiff breaking`). A break stops the build unless it is explicitly approved.
- Content: for each operation, describe what is not obvious, add realistic examples and all error answers with their identifiers.
- A page for getting started: log in, first call, typical process, limits, test environment.
- Have somebody unfamiliar with it implement a task using only the description, and note where they get stuck.
- A list of changes with dates, and an email to registered partners.
- Agree on what compatible means, including new enumeration values.
WHY: Generated descriptions are complete in form and empty in content. The generator knows the types but not the intention. This part has to be written by a person.

# Subtopic: GraphQL basics

# Lesson

## TEXT Big picture
A page of an app shows a film, its next three showings and the names of the reviewers. With REST, this is often three or four calls, each with more fields than required. GraphQL turns it round: the client writes down exactly which fields it wants, and gets them with one request in exactly this form. This is attractive for front ends that change quickly. In return, the server gives up control over which queries arrive, and much that HTTP does by itself, such as caching and status codes, has to be solved differently. This lesson explains schema, queries and resolvers, the two biggest traps, and when it is worthwhile compared with REST.

## TEXT Level 1: Basics
REST is like a set menu: number 7 comes with soup, main course and dessert, whether you want the soup or not. If you would like something from number 9 as well, you order that too.

GraphQL is like a buffet with an order form: you tick what you want and get exactly this on one plate. The kitchen has to be prepared for any combination, however, including the guest who ticks everything ten times.

## TABLE Key terms
| Term | Meaning | Example |
| Schema | Types and what can be queried | type Film |
| Query | Reading | film(id: 7) |
| Mutation | Changing | bookSeats(...) |
| Subscription | Receive updates | New prices |
| Resolver | Delivers one field | Film.showings |
| DataLoader | Collects and loads together | Prevents N+1 |
| Introspection | Query the schema itself | For tools |

## CODE First example
The schema on the server and a query. The answer has exactly the form of the query.
```graphql
type Query { film(id: ID!): Film }
type Film { id: ID!  title: String!  minutes: Int  showings(first: Int = 3): [Showing!]! }
type Showing { id: ID!  startsAt: String!  freeSeats: Int! }

query NextShowings($id: ID!) {
  film(id: $id) {
    title
    showings(first: 2) { startsAt freeSeats }
  }
}

# {"data": {"film": {"title": "Alien", "showings": [
#   {"startsAt": "2026-12-30T20:00Z", "freeSeats": 12}, {"startsAt": "2026-12-31T20:00Z", "freeSeats": 80}]}}}
```

## STEPS Level 2: Working knowledge
The way of a query:
1. Everything goes to one address, usually POST /graphql.
2. The server checks the query against the schema. Unknown fields are refused before anything runs.
3. For each field, a resolver is called: first film, then title and showings for its result, and so on.
4. The results are put together to form the answer.

In the schema:
5. The exclamation mark means: never null. Use it only if this is certain.
6. Lists always with an upper bound: first with a default and a maximum.
7. Input for changes as an input type of its own.

In Spring (Spring for GraphQL):
8. Schema as a file under resources/graphql.
9. @QueryMapping and @MutationMapping for the entrance.
10. @BatchMapping for fields that are needed for many parents. This is the protection against N+1.

Errors: the status is usually 200, and errors are in the field errors of the answer. Partial results are possible.

## DIAGRAM From the query to the answer
Query -> Check against schema : fields, types
Check against schema -> Resolver film : first level
Resolver film -> DataLoader : showings wanted
DataLoader -> Database : one query for all
Database -> Answer : same form

## TEXT Level 3: Advanced
N+1 is built in: the resolver for showings is called once per film. With 50 films, that is 50 queries. The DataLoader collects all requests of one level and carries them out as one. Without it, no GraphQL server should go into production.

Dangerous queries: since types refer to each other, a query can be nested without end: film, showings, film, showings. Protection: maximum depth, calculated costs per field, time limits, a limit on list sizes. For your own clients, the safest is to permit only registered queries: the client sends a number instead of the text.

Caching: everything is POST to one address, so browser and CDN do not help by themselves. Clients such as Apollo keep a store according to type and id. Registered queries can be sent as GET and so be stored in a CDN.

Rights must be checked per field or type and not per address. If the salary is a field of Employee, it can be reached by many ways. The check belongs in the business logic.

Errors: distinguish technical ones, in errors, from expected ones of the business, such as "sold out". The latter are often modelled in the schema as a union of result types, so that the client must deal with them.

Evolution: instead of versions, fields are added and old ones marked with @deprecated. Since every client names its fields, it can be measured who still uses which.

## CODE Production example
The heart of a DataLoader: many individual requests are collected and answered with one query. Libraries do the same, triggered at the end of each level.
```java
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

class BatchLoader<K, V> {
    private final Function<Set<K>, Map<K, V>> loadAll;
    private final Map<K, CompletableFuture<V>> cache = new HashMap<>();      // for one request only
    private final Set<K> waiting = new LinkedHashSet<>();

    BatchLoader(Function<Set<K>, Map<K, V>> loadAll) { this.loadAll = loadAll; }

    /** Called by a resolver for each parent: does not load yet, only remembers the key. */
    CompletableFuture<V> load(K key) {
        return cache.computeIfAbsent(key, k -> {
            waiting.add(k);
            return new CompletableFuture<>();
        });
    }

    /** Called when all resolvers of a level have run. New requests may arise while completing. */
    void dispatch() {
        while (!waiting.isEmpty()) {
            Set<K> keys = new LinkedHashSet<>(waiting);
            waiting.clear();
            try {
                Map<K, V> values = loadAll.apply(keys);
                keys.forEach(key -> cache.get(key).complete(values.get(key)));
            } catch (RuntimeException e) {
                keys.forEach(key -> cache.get(key).completeExceptionally(e));
            }
        }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Many different views, quick front end | GraphQL | Fields freely selectable |
| Public interface for partners | REST | Known, simple, cacheable |
| One front end, few pages | REST with tailored endpoints | Less effort |
| Files, downloads | REST | HTTP can do it |
| Services among themselves | gRPC or REST | Fixed queries |

## TEXT Level 4: Architect
GraphQL shifts work: the front end becomes freer, the server more demanding. It is worthwhile if several front ends with different needs access many sources and there is somebody to look after the schema.

In large companies, each team supplies a part of the schema, and a router combines them (federation). This works technically, but needs agreements about types that several teams share.

The schema should follow the business and not the tables. An automatically generated one from the database is ready in five minutes and binds every client to your table names.

GraphQL and REST are not mutually exclusive. Often it is one layer in front of existing services, only for your own front ends.

## TEXT A design decision
An app loads its start page with nine REST calls and takes 4 seconds in a mobile network. Option one: GraphQL. Option two: an endpoint tailored to the start page. Option three: carry out the calls in parallel.

Parallel calls help, but there are dependencies. There is one app with eight pages, and nobody has experience with GraphQL. The team chooses option two: GET /app/home delivers everything in 500 ms. If there are more front ends one day, the question will be asked again.

## LIST Common mistakes
- No DataLoader. N+1 with every list. @BatchMapping.
- No limits. One query brings the server down. Depth and cost.
- Rights only at the entrance. Fields reachable by other ways. Per type.
- Exclamation mark everywhere. One error empties large parts. Deliberately.
- Schema from the tables. Clients bound to it. According to the business.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Difference from REST? | Fields chosen by the client |
| Working | What is a resolver? | Per field, N+1 |
| Advanced | How do you protect the server? | Depth, cost, registered queries |
| Architect | When is it worthwhile? | Several front ends, sources |

## LIST Remember
- The answer has the form of the query.
- Never without a DataLoader.
- Limit depth and size.
- Errors come with status 200.
- Freedom for clients costs the server effort.

# Questions

## THEORY MEDIUM
What are over-fetching and under-fetching, and how does GraphQL solve them? How can you alleviate both with REST?
ANSWER: Over-fetching: an endpoint delivers 40 fields, the page needs three. Under-fetching: one call is not enough, and the page needs several one after the other. In GraphQL, the client names the fields and follows relationships in one query. With REST: endpoints tailored to a page (backend for frontend), a parameter `fields` or `include`, or separate short and long formats.
WHY: Under-fetching is usually the more serious problem, since each further round trip costs 100 ms and more in mobile networks. Some superfluous fields hardly matter after compression.

## MULTIPLE_CHOICE HARD
In a schema, `Film.averageRating` is declared as `Float!`. The rating service fails, and the resolver throws an exception. What does the client receive for the query `{ films { title averageRating } }` if `films` is of the type `[Film!]!`?
OPTIONS:
( ) All films, with `averageRating: null`
( ) Status 500 without a body
( ) All films, with `averageRating: 0`
(*) `data: null` and an entry in `errors`, since the `null` moves upwards until a type permits it
ANSWER: A field with `!` may not be `null`, so its parent becomes `null`. This may not be null in the list either, nor may the list itself, so in the end everything is missing.
WHY: Without `!` at `averageRating`, the films would be displayed and only the rating would be missing. So declare fields as "never null" only if they come from the same source as the object. What another service supplies should be able to be missing.

## CODING MEDIUM
Write a schema for writing a review with these requirements: input as a type of its own, expected errors (film unknown, already reviewed) visible in the schema, and on success the new review with the updated average.
ANSWER: An `input` type for the request and a `union` for the result. The client distinguishes with `__typename` or fragments.
WHY: If expected errors were only in `errors`, they would not be part of the contract, and the client would have to evaluate texts. The union makes every case visible. On success, the changed film is returned as well, so that the client can update its store without a further query.
EXAMPLE:
```graphql
type Query { film(id: ID!): Film }
type Mutation { addReview(input: AddReviewInput!): AddReviewResult! }

input AddReviewInput { filmId: ID!  stars: Int!  text: String }

union AddReviewResult = AddReviewSuccess | FilmNotFound | AlreadyReviewed
type AddReviewSuccess { review: Review!  film: Film! }
type FilmNotFound { filmId: ID! }
type AlreadyReviewed { existing: Review! }

type Film { id: ID!  title: String!  averageRating: Float }
type Review { id: ID!  stars: Int!  text: String }

mutation Rate($input: AddReviewInput!) {
  addReview(input: $input) {
    __typename
    ... on AddReviewSuccess { review { id stars } film { id averageRating } }
    ... on AlreadyReviewed { existing { id stars } }
  }
}
```

## CODING HARD
Write a method that calculates the depth of a query and refuses those that are too deep. A selection is given as a tree: `record Selection(String field, List<Selection> children)`. In addition, calculate the costs: each field costs 1, and the costs of the children are multiplied by the size of the list (`first`).
ANSWER: Both are simple recursions. The costs are calculated with an upper bound so that they do not overflow.
WHY: Depth alone is not enough: `films(first: 100) { reviews(first: 100) { ... } }` is only three levels deep but means 10,000 objects. The check must take place before execution. Libraries such as graphql-java offer `MaxQueryDepthInstrumentation` and `MaxQueryComplexityInstrumentation` for this.
EXAMPLE:
```java
record Selection(String field, int first, List<Selection> children) {
    Selection(String field, List<Selection> children) { this(field, 1, children); }
}

class QueryLimits {
    static int depth(Selection selection) {
        return 1 + selection.children().stream().mapToInt(QueryLimits::depth).max().orElse(0);
    }

    static long cost(Selection selection, long limit) {
        long children = 0;
        for (Selection child : selection.children()) {
            children += cost(child, limit);
            if (children > limit) return limit + 1;                 // stop early, no overflow
        }
        return Math.min(limit + 1, 1 + selection.first() * children);
    }

    static void check(Selection query, int maxDepth, long maxCost) {
        if (depth(query) > maxDepth) throw new IllegalArgumentException("query deeper than " + maxDepth);
        if (cost(query, maxCost) > maxCost) throw new IllegalArgumentException("query costs more than " + maxCost);
    }
}
```

## SCENARIO HARD
After introducing GraphQL, the database load has risen tenfold, although the number of users is the same. The monitoring shows for `/graphql` only: status 200, average 300 ms. How do you proceed?
ANSWER: First make visible what is behind the one address.
- Record name of the operation, duration, number of SQL statements, and errors from the field `errors` per query. Clients must name their queries (`operationName`). Spring for GraphQL provides metrics per operation and per resolver.
- Sort by total load: probably a few operations cause most of it.
- For these, count the SQL statements. If they rise with the length of the list, a DataLoader or `@BatchMapping` is missing.
- Look for queries that load much more than the page displays, for example a shared fragment that has grown over time.
- Set limits: depth, costs, maximum for `first`, time limit per query.
- Alarm for the share of answers with `errors`, as the status is always 200.
- Then register the queries of your own apps and refuse unknown ones.
WHY: With REST, the address shows what is expensive. With GraphQL, this information must be created deliberately, otherwise one is operating blind.

# Subtopic: Authentication and Authorization (OAuth2, JWT)

# Lesson

## TEXT Big picture
Every interface has to answer two questions: who are you, and are you allowed to do this? The first sounds like the more difficult one, but it has been solved: passwords, passkeys and login are taken over by ready-made systems. Most serious gaps arise with the second, when a check is missing in one place. OAuth 2 and OpenID Connect are the standards by which an application can use the login of another system without ever seeing the password. JWT is the format in which proof of this is often passed on. This lesson explains how the parts fit together, what a token proves and what it does not, and which decisions you make when designing an interface.

## TEXT Level 1: Basics
Think of a hotel. At the reception you show your identity card: authentication. You then get a key card. The doors do not ask who you are. They only check whether the card is genuine, still valid and permitted for this door: authorization.

The card is valid until noon on the day of departure. If you lose it, somebody else can use it until then. So it is valid for a short time, and the really important card stays at the reception.

## TABLE Key terms
| Term | Meaning | Example |
| Access token | Key card for the interface | Valid for 10 minutes |
| Refresh token | Obtains new access tokens | Days, well protected |
| ID token | Who has logged in | For the client only |
| Scope | What the app may do | bookings:read |
| Role | What the person is | CASHIER |
| Authorization server | Issues tokens | Keycloak, Entra ID |
| PKCE | Protection of the login process | For every client |

## CODE First example
Taking a JWT apart without any library. Anybody can read it, and only the signature makes it trustworthy.
```java
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class Main {
    static String base64(byte[] bytes) { return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }

    static String sign(String content, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return base64(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
    }

    public static void main(String[] args) throws Exception {
        String content = base64("{\"alg\":\"HS256\"}".getBytes()) + "." + base64("{\"sub\":\"ada\",\"role\":\"USER\"}".getBytes());
        String token = content + "." + sign(content, "a-long-random-secret-of-32-bytes!");

        String[] parts = token.split("\\.");
        System.out.println(new String(Base64.getUrlDecoder().decode(parts[1])));            // {"sub":"ada","role":"USER"}

        String forged = parts[0] + "." + base64("{\"sub\":\"ada\",\"role\":\"ADMIN\"}".getBytes());
        System.out.println(sign(forged, "a-long-random-secret-of-32-bytes!").equals(parts[2]));   // false
    }
}
```

## STEPS Level 2: Working knowledge
Login with authorization code and PKCE:
1. The app creates a random secret and sends its hash along when it redirects to the login page.
2. The person logs in there. The app does not see the password.
3. The authorization server redirects back with a short-lived code.
4. The app exchanges code and secret for tokens. Whoever has only intercepted the code cannot do anything with it.

What your interface checks with every request:
5. Signature with the public key of the issuer.
6. Issuer (iss), recipient (aud), expiry (exp). All three.
7. Scope: may this app do this?
8. Role: may this kind of person do this?
9. And finally: may this person do it with this thing? This check is not in any token, but only in your code.

Without a person, between services: client credentials.

Never build yourself: hashing of passwords, login pages, token libraries.

## DIAGRAM Login and call
App -> Login page : hash of a secret
Login page -> Code : after login
Code -> Token server : with the secret
Token server -> Access token : short-lived
Access token -> Interface : every request
Interface -> Own check : is it your booking

## TEXT Level 3: Advanced
OAuth 2 is about access and not about login. An access token says "the holder may do this", not "this is Ada". Whoever takes one as proof of login has a gap: a token issued to another app would be accepted. For login there is OpenID Connect with the ID token, which is intended for exactly one app.

A JWT is checked without asking the issuer. That is fast, but it cannot be called back: until it expires, it is valid, even if the person has been blocked in the meantime. So a short lifetime, plus a refresh token that can be blocked. If immediate blocking is required, use an opaque token and ask the issuer (introspection), or keep a list of blocked ones.

Refresh tokens are renewed with each use (rotation). If an old one is used a second time, it has probably been stolen, and all of this session are blocked.

Where does a browser application keep its token? In local storage, any foreign script on the page can read it. The recommended form today is a small server of your own (backend for frontend) that keeps the tokens, while the browser only has a session cookie with HttpOnly, Secure and SameSite.

The algorithm in the header of the token comes from the outside. Lay down on the server which one is permitted. Otherwise an attacker can choose "none" or misuse the public key as a shared secret.

Roles soon become too coarse: "cashier, but only for this cinema". Then a check on properties (attributes) or relationships is needed. Collect the rules in one place.

## CODE Production example
PKCE by hand, and the check on the level of the single thing, which no token replaces.
```java
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

class Pkce {
    /** Stays in the app until the code is exchanged. */
    static String newVerifier() {
        byte[] random = new byte[32];
        new SecureRandom().nextBytes(random);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(random);
    }

    /** Is sent along at the beginning (code_challenge, method S256). */
    static String challenge(String verifier) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

record Caller(String userId, Set<String> scopes, Set<String> roles, String cinemaId) {}
record Booking(long id, String ownerId, String cinemaId) {}

class BookingPolicy {
    enum Decision { ALLOWED, FORBIDDEN, NOT_FOUND }

    /** Three levels: may the app, may the person, may they with this booking? */
    static Decision mayCancel(Caller caller, Booking booking) {
        if (!caller.scopes().contains("bookings:write")) return Decision.FORBIDDEN;
        if (booking.ownerId().equals(caller.userId())) return Decision.ALLOWED;
        boolean staffHere = caller.roles().contains("CASHIER") && booking.cinemaId().equals(caller.cinemaId());
        return staffHere ? Decision.ALLOWED : Decision.NOT_FOUND;      // do not reveal that it exists
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Website with its own server | Session cookie | Can be ended at once |
| Browser app | Backend for frontend | No token in the browser |
| Mobile app | Code with PKCE | No secret in the app |
| Service calls service | Client credentials | No person involved |
| Simple partner access | API key, better mTLS | Identifies the partner |

## TEXT Level 4: Architect
Do not operate the login yourself. A ready-made system brings second factors, passkeys, blocking and logging. Your work is authorization, since only you know the rules.

Decide where checks take place. The gateway can check signature and expiry, and so keep most nonsense away. Every service must still check itself, as otherwise anybody inside the network has free access. The rule about the single thing always belongs in the service that owns it.

Pass on as little as possible: between services, a token with fewer rights and a narrower recipient (token exchange) instead of the original one. If a service is taken over, the attacker then only gets what this one needed.

## TEXT A design decision
An Angular application receives access and refresh tokens and keeps them in local storage. Security criticises this. Option one: only keep them in memory. Option two: backend for frontend with a session cookie. Option three: leave it and prevent foreign scripts more strictly.

With option one, the login is gone after reloading. Option three relies on every library being harmless for ever. The team chooses option two: Spring Security handles the login, keeps the tokens on the server, and forwards calls. Protection against CSRF must be switched on for this.

## LIST Common mistakes
- Only checking the signature. Foreign token accepted. aud, iss, exp.
- Role checked, but not the owner. Foreign data. Check per thing.
- Token valid for 24 hours. Usable for a day after theft. Minutes.
- Secrets in a JWT. Anybody can read them. Only identifiers.
- Building the login yourself. Gaps. Ready-made system.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Authentication or authorization? | Who, may |
| Working | What do you check in a JWT? | Signature, iss, aud, exp |
| Advanced | How do you block a JWT? | Short, refresh, introspection |
| Architect | Where do you check rights? | Gateway, service, per thing |

## LIST Remember
- A token is a key card, not an identity card.
- Readable by everybody, forgeable by nobody.
- Short lifetime.
- The most important check is in your code.
- Never build the login yourself.

# Questions

## MULTIPLE_CHOICE HARD
Your service accepts JWTs from the company's authorization server and checks signature, issuer and expiry, but not `aud`. What can happen?
OPTIONS:
( ) Nothing, since the signature guarantees that the token is genuine
( ) Expired tokens are accepted
(*) A token that a person received for a completely different application is accepted here too, so that application could act in the person's name
( ) The user can change their own role
ANSWER: `aud` states for whom the token was issued. Without the check, every token of this issuer is valid with you.
WHY: A harmless company application, or one that has been taken over, thus gets access to your interface with the tokens of its users. In Spring: set `spring.security.oauth2.resourceserver.jwt.audiences`. It is not checked by default, which is why this gap is widespread.

## THEORY HARD
A person has been dismissed, and their account was blocked at 10:00. At 10:20, they still have access to an interface that uses JWTs. Explain why, and compare three solutions.
ANSWER: The JWT is checked locally with signature and expiry. The blocking is only known to the authorization server. First: a short lifetime of, for example, 5 minutes with refresh tokens; the remaining risk is limited, the load is low. Second: opaque tokens with introspection; blocking works immediately, but each request costs a query (or a short cache). Third: a list of blocked sessions, distributed to the services by event; immediate and fast, but a further mechanism that must be operated.
WHY: The first is enough for most applications. For critical actions, such as payments, also ask the issuer with each call, or demand a new login. Blocking must in any case also invalidate the refresh token.

## CODING HARD
Write the check of the claims of a JWT whose signature has already been verified. Rules: `iss` equal to the expected one, `aud` contains your own (may be a text or a list), `exp` in the future and `nbf` in the past, each with 30 seconds tolerance for clocks. Missing `exp` is an error. The result is a list of reasons for refusal.
ANSWER: Each rule is checked on its own. The time comes from a `Clock`, so that tests can determine it.
WHY: In production, a library does this (`JwtValidators` in Spring Security, Nimbus). Writing it once shows what has to be checked. The tolerance is necessary because server clocks differ slightly; more than a minute would be too generous. Do not send the reasons to the client in detail, but write them to the log.
EXAMPLE:
```java
import java.time.*;
import java.util.*;

class ClaimCheck {
    private static final Duration TOLERANCE = Duration.ofSeconds(30);
    private final String issuer;
    private final String audience;
    private final Clock clock;

    ClaimCheck(String issuer, String audience, Clock clock) {
        this.issuer = issuer;
        this.audience = audience;
        this.clock = clock;
    }

    List<String> problems(Map<String, Object> claims) {
        List<String> problems = new ArrayList<>();
        Instant now = clock.instant();
        if (!issuer.equals(claims.get("iss"))) problems.add("wrong issuer");

        Object aud = claims.get("aud");
        boolean forUs = aud instanceof Collection<?> many ? many.contains(audience) : audience.equals(aud);
        if (!forUs) problems.add("not issued for " + audience);

        if (!(claims.get("exp") instanceof Number exp)) problems.add("no expiry");
        else if (!now.isBefore(Instant.ofEpochSecond(exp.longValue()).plus(TOLERANCE))) problems.add("expired");

        if (claims.get("nbf") instanceof Number nbf
                && now.isBefore(Instant.ofEpochSecond(nbf.longValue()).minus(TOLERANCE))) problems.add("not valid yet");
        return problems;
    }
}
```

# Subtopic: CORS and cross-origin policies

# Lesson

## TEXT Big picture
"Blocked by CORS policy" is probably the error message that most front-end developers search for in their first week. The answer found first is often to permit everything, and this is dangerous. To understand it, one must know what the browser is protecting: you are logged in at your bank, and in another tab there is a malicious page. Without protection, its script could query your bank with your cookie and read the answer. The same-origin policy prevents precisely this. CORS is the controlled exception. This lesson shows what the browser really checks, how the preflight works, which settings are safe, and why CORS is no protection for your interface.

## TEXT Level 1: Basics
Think of a block of flats with a porter. Residents of the same flat may go in and out. If somebody from another flat wants something from yours, the porter first asks you: "Somebody from flat 9 would like to collect a parcel. May they?" Your answer decides.

The porter is the browser. It is important that they only stand at this door. Whoever climbs in through the window, that is, calls your interface with a program of their own, never meets them. So you still need a lock.

## TABLE Key terms
| Term | Meaning | Example |
| Origin | Scheme, host and port | https://app.example |
| Same-origin policy | Foreign answers cannot be read | Browser rule |
| Simple request | Without a preflight | GET, form POST |
| Preflight | Question beforehand | OPTIONS |
| Credentials | Cookies are sent along | allow-credentials |
| SameSite | When cookies are sent | Lax, Strict, None |

## CODE First example
A preflight and the actual request. The browser only sends the second one if the first answer permits it.
```http
OPTIONS /bookings HTTP/1.1
Origin: https://app.cinema.example
Access-Control-Request-Method: POST
Access-Control-Request-Headers: content-type, authorization

HTTP/1.1 204 No Content
Access-Control-Allow-Origin: https://app.cinema.example
Access-Control-Allow-Methods: GET, POST, DELETE
Access-Control-Allow-Headers: content-type, authorization
Access-Control-Max-Age: 3600
Vary: Origin

POST /bookings HTTP/1.1
Origin: https://app.cinema.example
Content-Type: application/json
Authorization: Bearer eyJ...
```

## STEPS Level 2: Working knowledge
When does the browser ask beforehand?
1. With methods other than GET, HEAD and POST.
2. With own headers such as Authorization.
3. With Content-Type: application/json. Only the three form types are considered simple.

Looking for the error:
4. In the network tab: is there an OPTIONS request? Which status?
5. Compare Origin with Access-Control-Allow-Origin character by character: http or https, port, no slash at the end.
6. If the preflight gets 401: the security filter is asking for a login. The preflight never contains a token.
7. If the server answers with 500, CORS headers are often missing too. Then the browser reports CORS, although the cause is a different one.

Setting it up in Spring:
8. In one place: a CorsConfigurationSource and http.cors(...) in Spring Security.
9. List origins individually. Methods and headers as needed.

Avoiding it:
10. In development, use the proxy of the dev server. In production, serve front end and interface under the same host. Then there is no CORS at all.

## DIAGRAM What the browser decides
Script calls API -> Same origin : compare
Same origin -> Send : yes
Same origin -> Simple request : no
Simple request -> Send : yes, check answer
Simple request -> Preflight : no
Preflight -> Send : permitted
Preflight -> Blocked : not permitted

## TEXT Level 3: Advanced
With a simple request, the request is sent, and the server carries it out. CORS only decides on whether the script may read the answer. So a form on a foreign page can trigger a POST with your cookie. This is called CSRF, and CORS does not protect against it. SameSite cookies and a CSRF token do.

With credentials, the rules are stricter: the wildcard is not permitted, and the origin must be named. A widespread, dangerous way out is to mirror every origin from the request. This is a wildcard with cookies: every page in the world may then read as the logged-in user. The same applies to imprecise comparisons: endsWith("cinema.example") also permits evilcinema.example.

Vary: Origin is mandatory if the answer depends on the origin. Otherwise, a cache stores the answer for one and delivers it to another.

Scripts only see a few headers of the answer. Your own, such as X-Total-Count or Location, must be released with Access-Control-Expose-Headers.

Origin null is sent by local files and isolated frames. Never permit it.

Site and origin are different things: app.cinema.example and api.cinema.example are different origins but the same site. So SameSite=Lax cookies are sent between them, but CORS is still needed.

The preflight costs a round trip. Access-Control-Max-Age stores the permission. Chrome observes at most two hours.

## CODE Production example
The decision about a preflight with an exact list. This is what the filter in Spring does, and it can be tested without a browser.
```java
import java.util.*;
import java.util.stream.Collectors;

record CorsPolicy(Set<String> origins, Set<String> methods, Set<String> headers, boolean credentials, int maxAgeSeconds) {
    CorsPolicy {
        if (credentials && origins.contains("*")) {
            throw new IllegalArgumentException("a wildcard is not possible together with credentials");
        }
        if (origins.contains("null")) throw new IllegalArgumentException("never allow the origin null");
        headers = headers.stream().map(header -> header.toLowerCase(Locale.ROOT)).collect(Collectors.toUnmodifiableSet());
    }

    /** Headers of the answer to an OPTIONS request. Empty: not permitted, the browser will block. */
    Map<String, String> preflight(String origin, String method, String requestedHeaders) {
        boolean anyOrigin = origins.contains("*");
        if (origin == null || !(anyOrigin || origins.contains(origin)) || !methods.contains(method)) return Map.of();
        Set<String> wanted = requestedHeaders == null || requestedHeaders.isBlank() ? Set.of()
                : Arrays.stream(requestedHeaders.toLowerCase(Locale.ROOT).split(",")).map(String::strip)
                        .collect(Collectors.toCollection(TreeSet::new));
        if (!headers.containsAll(wanted)) return Map.of();

        Map<String, String> answer = new LinkedHashMap<>();
        answer.put("Access-Control-Allow-Origin", anyOrigin ? "*" : origin);
        if (!anyOrigin) answer.put("Vary", "Origin");
        answer.put("Access-Control-Allow-Methods", String.join(", ", new TreeSet<>(methods)));
        if (!wanted.isEmpty()) answer.put("Access-Control-Allow-Headers", String.join(", ", wanted));
        if (credentials) answer.put("Access-Control-Allow-Credentials", "true");
        answer.put("Access-Control-Max-Age", String.valueOf(maxAgeSeconds));
        return answer;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Front end and API of the same team | Same host, no CORS | Simplest and safest |
| Several known front ends | Exact list | Controlled |
| Public data without login | Wildcard without credentials | Harmless |
| Local development | Proxy of the dev server | Like production |
| Protection against foreign programs | Login, not CORS | Only browsers check it |

## TEXT Level 4: Architect
The best CORS setting is none. If a gateway or CDN delivers the front end under / and the interface under /api, there is only one origin. This saves preflights, error searches and a source of security gaps.

If it is necessary, set it in only one place, either at the gateway or in the service. If both add headers, the value appears twice, and the browser refuses it.

The list of origins belongs in the configuration per environment. localhost has no place in the one for production: any program on the computer of a user could use this origin.

## TEXT A design decision
Every customer company gets its own subdomain, such as acme.cinema.example, and the interface is at api.cinema.example with cookies. Option one: mirror every origin. Option two: pattern for subdomains. Option three: the interface under each subdomain at /api.

Option one is a gap. Option two is possible if the pattern is exact and nobody outside can create a subdomain. The team chooses option three: the gateway forwards /api, the cookie applies only to this one subdomain, and CORS is not needed.

## LIST Common mistakes
- Wildcard because it works. Everybody may read. List.
- Mirroring the origin with credentials. Serious gap. Exact comparison.
- Preflight blocked by the login. 401 for OPTIONS. cors() in Spring Security.
- CORS as protection of the interface. Has no effect. Login and rights.
- Set twice. Browser refuses. One place.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is an origin? | Scheme, host, port |
| Working | When is there a preflight? | Method, headers, JSON |
| Advanced | CORS and CSRF? | Read or trigger |
| Architect | How do you avoid CORS? | One host, gateway |

## LIST Remember
- The browser protects the user, not your interface.
- CORS permits reading.
- Exact list, no mirroring.
- Vary: Origin.
- The same host is the best solution.

# Questions

## THEORY HARD
"Our interface is protected against CSRF, since we have configured CORS strictly." Why is this statement wrong?
ANSWER: CORS decides whether a foreign script may read the answer, not whether the request is sent. A form on a foreign page can send a `POST` with `application/x-www-form-urlencoded` or `text/plain` without a preflight, and the browser may attach cookies. The server carries out the action; that the script does not see the answer is of no interest to the attacker. Protection is provided by `SameSite` cookies, a CSRF token, and checking `Origin` or `Sec-Fetch-Site`.
WHY: If the interface strictly accepts only `application/json`, a preflight is triggered, which helps as a side effect. But this depends on every endpoint really refusing other types. If the login is by token in the `Authorization` header instead of a cookie, there is no CSRF, since the browser does not attach it by itself.

## MULTIPLE_CHOICE HARD
Which check of the origin is safe if `https://app.cinema.example` and `https://admin.cinema.example` are to be permitted?
OPTIONS:
( ) `origin.endsWith("cinema.example")`
( ) `origin.contains("cinema.example")`
(*) `Set.of("https://app.cinema.example", "https://admin.cinema.example").contains(origin)`
( ) `origin.startsWith("https://app.cinema.example") || origin.startsWith("https://admin.cinema.example")`
ANSWER: Only the exact comparison excludes everything else.
WHY: The first permits `https://evilcinema.example`, the second also `https://cinema.example.evil.com`, and the last `https://app.cinema.example.evil.com`. Such errors are found regularly in security tests. For many subdomains, Spring offers `allowedOriginPatterns("https://*.cinema.example")`, which compares at the right boundaries.

## SCENARIO MEDIUM
In the browser, a call fails with "No 'Access-Control-Allow-Origin' header is present". With `curl`, the same call works. The colleague says: "The server has no error then." How do you find the cause?
ANSWER: `curl` does not check CORS and shows nothing about it. Imitate the browser instead.
- In the network tab: did the preflight fail or the actual request? With which status?
- Imitate the preflight: `curl -i -X OPTIONS https://api.../bookings -H "Origin: https://app..." -H "Access-Control-Request-Method: POST" -H "Access-Control-Request-Headers: content-type,authorization"`.
- 401 or 403 for this: Spring Security comes before the CORS handling. Activate `http.cors(...)` with a `CorsConfigurationSource`.
- Status 200, but no header: the origin is not in the list. Compare exactly, including port and scheme.
- Preflight fine, but the request itself has status 500 or 502: the error answer comes from the gateway or a filter without CORS headers. The CORS message is then only a consequence. Look in the log of the server.
- Header present twice: gateway and service both set it.
- After the correction, consider that the browser stores preflights; test in a private window.
WHY: The message describes only what the browser misses, not why. In about half of the cases, a completely ordinary error of the server is behind it.
