# Topic: REST API and Web Fundamentals

# Subtopic: REST design

# Lesson

## TEXT Big picture
A good interface can be used without reading much: whoever has understood one address can guess the others. A bad one needs a telephone call for every endpoint. The difference is not talent, but a handful of decisions that are made once and then kept to: how things are named, how errors look, how lists are divided into pages, what happens when a request arrives twice. REST supplies the framework for this with resources and methods. This group goes through these decisions one after the other. The aim is an interface that new developers use correctly on the first day, and that can still be extended after three years without anybody having to change their program.

## TEXT Level 1: Basics
Think of a well-run library. Every book has a fixed place, and the numbers follow a system. Whoever has found one book finds the others. There is one form for all requests, and if a book is not there, the slip always says why in the same way.

In a badly run one, each employee has a system of their own. Everything is there, but nobody finds it without asking.

## TABLE Key terms
| Term | Meaning | Example |
| Resource | Thing with an address | /bookings/501 |
| Collection | Set of the same things | /bookings |
| Sub-resource | Belongs to another one | /films/7/reviews |
| Uniform interface | Same methods everywhere | GET, POST, PUT |
| Stateless | No memory between calls | Token in each |
| Maturity level | How much of REST is used | 0 to 3 |

## CODE First example
The same task twice. Above, each function has its own name. Below, few things and the methods of HTTP.
```http
POST /getFilmById            {"id": 7}
POST /createNewBooking       {"showing": 12, "seats": 2}
GET  /cancelBooking?id=501
POST /listBookingsForCustomer {"customer": 3, "page": 2}

GET    /films/7
POST   /bookings             {"showing": 12, "seats": 2}
POST   /bookings/501/cancellation
GET    /customers/3/bookings?limit=20&after=480
```

## STEPS Level 2: Working knowledge
Going through a new endpoint:
1. What thing is it about? This becomes the path, with a noun in the plural.
2. What happens to it? This becomes the method.
3. What does the answer look like in the good case? Status and an example.
4. Which errors are possible? For each one, status and a stable identifier.
5. May it be repeated? If it is a POST that costs money: idempotency key.
6. Can the list become long? Then a limit and pages from the start.
7. Who may do it? Check per thing and not only per endpoint.
8. What will be added later? Leave room, for example an object instead of a bare list.

Uniform across all endpoints:
9. Names of fields in one style, usually camelCase.
10. Points in time in ISO 8601 with a time zone: 2026-12-30T20:00:00Z.
11. Money as an amount in the smallest unit plus currency, or as text, never as a floating point number.
12. Missing fields and null have the same meaning everywhere.

## DIAGRAM Decisions per endpoint
New endpoint -> Thing : noun, plural
Thing -> Method : what happens
Method -> Repeatable : key needed
Method -> Answer : status, example
Answer -> Errors : uniform format
Answer -> Long list : pages

## TEXT Level 3: Advanced
REST has six rules: client and server are separate, no state between requests, answers state whether they may be stored, a uniform interface, layers in between are invisible, and optionally code is delivered. Most of the benefit comes from the second to the fourth.

The maturity model of Richardson: level 0 uses HTTP only as a tunnel with one address. Level 1 has resources. Level 2 uses methods and status codes. Level 3 adds links. Level 2 is the usual aim in practice.

Not everything is a thing. A process such as paying or cancelling can be turned into one: POST /bookings/501/cancellation creates a cancellation. It has a time and a reason and can be queried later. This is usually better than PATCH with "status": "CANCELLED", because the rules of the process then have a place.

Design according to the use and not according to tables. If a page needs film, showing and free seats together, one answer with all three may be right, although three tables are behind it.

Be tolerant when reading: a client should ignore unknown fields. Otherwise every addition breaks it. In Jackson 3, this is the default, while in version 2 it had to be switched on.

Batches: with POST /bookings/batch, each entry needs its own result. State clearly whether all or none, or each on its own.

## CODE Production example
Changing the status only via named actions. The interface states which are possible at the moment, so the page does not need to know the rules.
```java
import java.util.*;

enum BookingStatus { RESERVED, PAID, CANCELLED, USED }

enum Action {
    PAYMENT(BookingStatus.PAID, BookingStatus.RESERVED),
    CANCELLATION(BookingStatus.CANCELLED, BookingStatus.RESERVED, BookingStatus.PAID),
    CHECK_IN(BookingStatus.USED, BookingStatus.PAID);

    final BookingStatus target;
    final Set<BookingStatus> allowedFrom;

    Action(BookingStatus target, BookingStatus first, BookingStatus... more) {
        this.target = target;
        this.allowedFrom = EnumSet.of(first, more);
    }

    /** Last part of the address: /bookings/501/check-in */
    String path() { return name().toLowerCase(Locale.ROOT).replace('_', '-'); }
}

record BookingView(long id, BookingStatus status, List<String> actions) {
    static BookingView of(long id, BookingStatus status) {
        List<String> possible = Arrays.stream(Action.values())
                .filter(action -> action.allowedFrom.contains(status))
                .map(Action::path).toList();
        return new BookingView(id, status, possible);
    }
}

class BookingActions {
    /** Empty: 409 Conflict. The same action twice is not an error but already done. */
    static Optional<BookingView> perform(long id, BookingStatus status, Action action) {
        if (status == action.target) return Optional.of(BookingView.of(id, status));
        if (!action.allowedFrom.contains(status)) return Optional.empty();
        return Optional.of(BookingView.of(id, action.target));
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| How do I name addresses? | Resource naming |
| What if a request arrives twice? | Idempotency |
| How do I divide long lists? | Pagination, filtering and versioning |
| How do I change it without breaking anybody? | Pagination, filtering and versioning |
| What does an error look like? | Error handling |
| Should there be links in it? | Hypermedia |

## TEXT Level 4: Architect
Write a guideline of two pages, and let a tool check it, for example Spectral on the OpenAPI file. A guideline that only people check is forgotten after three months.

Look at an interface like a product: who uses it, what do they need, how do they learn of changes? Measure which endpoints are used by whom. Without this knowledge, nothing can ever be removed.

Security belongs to the design. The most frequent serious gap in interfaces is not a broken encryption but a missing check: may this person see precisely this booking? Whoever changes the number in the address must not get to foreign data.

## TEXT A design decision
Cancelling a booking: option one is DELETE /bookings/501, option two PATCH with a new status, option three POST /bookings/501/cancellation with a reason.

With DELETE, everybody expects the booking to be gone, but it is needed for accounting. With PATCH, any status could be set. The team chooses option three: the cancellation has its own rules, its own rights and a record that can be displayed later.

## LIST Common mistakes
- Verbs in the address. Each endpoint is special. Noun and method.
- Answer as a bare list. Nothing can be added. Object with items.
- Mirror of the tables. Every change breaks clients. Own format.
- Only checking the login. Foreign data readable. Check per thing.
- Each endpoint in its own style. Constant looking up. Guideline.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a resource? | Thing with an address |
| Working | How do you model "cancel"? | Action as a thing |
| Advanced | Which rules does REST have? | Stateless, uniform, cacheable |
| Architect | How do you keep 20 teams uniform? | Guideline, automatic check |

## LIST Remember
- Things, not functions.
- Decide once, apply everywhere.
- Actions can be things.
- Tolerate unknown fields.
- Check rights per thing.

# Subtopic: REST design › Resource naming

# Lesson

## TEXT Big picture
Addresses are the most visible part of an interface. They are in documentation, logs, bookmarks and other people's code. A good name explains itself: whoever sees /films/7/showings knows what comes without looking it up. A bad one, such as /api/getData2, raises questions for years, because nobody dares to change it. The rules for this are short and largely undisputed. More difficult are the borderline cases: how deep may paths be nested, what about processes, searches and things that exist only once, and should the number from the database be in the address? This lesson gives a clear answer for each of these cases.

## TEXT Level 1: Basics
Think of postal addresses. Country, city, street, house number: from large to small, always in the same order. Nobody writes "go to the house of Ada, who lives near the station".

And the address says where something is, not what you want to do there. Whether you deliver a parcel or ring the bell does not change it. In an interface, the method does this part.

## TABLE Key terms
| Term | Meaning | Example |
| Path | Which thing | /films/7 |
| Path parameter | Part that identifies | 7 |
| Query parameter | Narrows down or sorts | ?genre=horror |
| Nesting | Belongs to | /films/7/reviews |
| Singleton | Exists only once | /me, /settings |
| Slug | Readable identifier | alien-1979 |

## CODE First example
A small, complete set of addresses for the cinema. Each line follows the same pattern.
```http
GET    /films?genre=horror&sort=-year
POST   /films
GET    /films/7
PUT    /films/7
GET    /films/7/showings?from=2026-12-30
POST   /bookings
GET    /bookings/501
POST   /bookings/501/cancellation
GET    /customers/me
PUT    /customers/me/newsletter
```

## STEPS Level 2: Working knowledge
The rules:
1. Nouns, not verbs. The method is the verb.
2. Plural for collections, throughout.
3. Lower case with hyphens: /gift-cards, not /giftCards or /gift_cards.
4. No file extension. The format is stated in Accept.
5. No slash at the end.
6. What identifies goes into the path, what narrows down into the query.

Nesting:
7. At most one level: /films/7/showings.
8. As soon as a thing has its own number, it gets its own address: /showings/12, not /films/7/showings/12/bookings/501.

Special cases:
9. The person logged in: /customers/me instead of the number.
10. Processes: as a noun, /bookings/501/cancellation.
11. Search across everything: GET /search?q=alien. If the conditions are too long for an address: POST /film-searches.
12. Calculations without a stored thing: POST /price-quotes.

## DIAGRAM Path or query
Part of the address -> Identifies one thing : path
Part of the address -> Narrows a list : query
Identifies one thing -> Own number : own address
Identifies one thing -> Exists only once : singular
Narrows a list -> Filter, sort, page : optional

## TEXT Level 3: Advanced
Numbers from the database in the address have two disadvantages. They reveal quantities: whoever orders today and next week knows how many orders there were in between. And they invite trying out. A UUID or a random identifier solves both. It does not replace checking the rights, however.

Readable identifiers such as alien-1979 are good for people and search engines, but titles change. Either the old one leads to the new one with 308, or both are in it: /films/7-alien, where only the number counts.

Matrix of tenants: is the company in the path (/companies/4/bookings), in the host name or only in the token? In the token is the safest, since nobody can change it by mistake. In the path, it must be compared with the token with each request.

Special characters must be encoded. A slash in an identifier is a trap: many servers and proxies refuse %2F or decode it too early. So identifiers should only contain letters, digits, hyphens and underscores.

Case matters in the path but not in the host name. /Films and /films are two addresses.

Length: more than about 2,000 characters are risky, since some proxies cut off or refuse.

The base path should not contain any technical details. /api/v1 is common, /springapp/rest/services is a remnant that remains for ever.

## CODE Production example
Building addresses safely. Joining text together breaks as soon as a value contains a space, a slash or an ampersand.
```java
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

class ApiPath {
    private final StringBuilder path = new StringBuilder();
    private final Map<String, String> query = new LinkedHashMap<>();

    static ApiPath of(String... segments) {
        ApiPath result = new ApiPath();
        for (String segment : segments) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
                throw new IllegalArgumentException("invalid segment: '" + segment + "'");
            }
            result.path.append('/').append(encode(segment));
        }
        return result;
    }

    /** Leaves out empty filters, so the caller needs no if. */
    ApiPath with(String name, Object value) {
        if (value != null) query.put(name, value.toString());
        return this;
    }

    URI toUri(URI base) {
        String parameters = query.entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(Collectors.joining("&"));
        return URI.create(base.toString().replaceFirst("/$", "") + path
                + (parameters.isEmpty() ? "" : "?" + parameters));
    }

    /** URLEncoder is made for forms: there, a space becomes +, which is wrong in a path. */
    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
// In Spring: UriComponentsBuilder, or uri("/films/{id}", id) with RestClient
```

## TABLE This or that
| Situation | Use | Reason |
| Reviews of a film | /films/7/reviews | Belong to it |
| A review with its own number | /reviews/88 | Short, stable |
| Filter by genre | ?genre=horror | Can be combined |
| Person logged in | /customers/me | No number to guess |
| Export as a file | /exports | Process as a thing |

## TEXT Level 4: Architect
Names are the vocabulary of the company. If sales says "reservation" and the interface "booking", there are misunderstandings for ever. Take the words that the business uses, and keep a list of them.

Divide by subjects and not by services. Whether films and showings are in one or two services should not be visible in the address. A gateway distributes them, and you can rebuild the inside without anybody noticing it.

Addresses that are public remain. If they have to change, the old one leads to the new one for at least a year, and you measure who still uses it.

## TEXT A design decision
Bookings of a company customer: option one is /companies/4/departments/9/employees/3/bookings, option two /bookings?employee=3, option three /employees/3/bookings.

Option one is long, and what if somebody changes department? The path would then be different, although the bookings are the same. The team chooses option two, since filtering by period and department is needed as well. The company comes from the token.

## LIST Common mistakes
- Verb in the path. /films/create. POST /films.
- Deep nesting. Breaks when things move. One level.
- Singular and plural mixed. Constant guessing. Plural.
- Text joined into an address. Errors with special characters. Builder.
- Trusting a random identifier. No protection. Check rights.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is wrong with /getFilm? | Verb, method |
| Working | Path or query? | Identify, narrow down |
| Advanced | Number or UUID in the address? | Quantities, guessing, rights |
| Architect | How do you name across teams? | Words of the business, list |

## LIST Remember
- Noun, plural, lower case.
- From large to small, but flat.
- Identify in the path, filter in the query.
- Public addresses remain.
- Encode every value.

# Questions

## MULTIPLE_CHOICE MEDIUM
Which address is the most suitable for "all paid bookings of the person logged in since 1 December, newest first"?
OPTIONS:
( ) `GET /customers/me/bookings/paid/since/2026-12-01/newest`
( ) `POST /getPaidBookings` with the conditions in the body
( ) `GET /bookings/PAID?customer=me`
(*) `GET /customers/me/bookings?status=PAID&from=2026-12-01&sort=-createdAt`
ANSWER: The path identifies the collection, the query narrows it down and sorts it.
WHY: Filters in the path enforce an order and make every combination a separate address. With query parameters, each can be left out and new ones can be added without breaking anything. The minus sign for descending is a widespread convention, which has to be documented.

## THEORY MEDIUM
When is `POST` with a noun for a process, such as `/bookings/501/cancellation`, better than `PATCH /bookings/501` with `{"status": "CANCELLED"}`?
ANSWER: If the process has rules, rights, data or consequences of its own: a reason, a fee, a refund, an email. With `PATCH`, the client writes the result into a field and must know which transitions are permitted. With the process, it expresses its intention, and the server decides on what follows. The cancellation can also be queried later, with time and reason.
WHY: `PATCH` suits simple properties without consequences, such as a title. A test question: would the business describe it as "change a field" or with a verb of its own?

## CODE_OUTPUT MEDIUM
What is printed?
```java
import java.net.*;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) {
        String title = "Fast & Furious 7/8";
        String form = URLEncoder.encode(title, StandardCharsets.UTF_8);
        System.out.println(form);
        URI uri = URI.create("http://x/films?title=" + form + "&year=2015");
        System.out.println(uri.getQuery());
        System.out.println(uri.getRawQuery().split("&").length + " " + uri.getQuery().split("&").length);
    }
}
```
ANSWER: `Fast+%26+Furious+7%2F8`, then `title=Fast+&+Furious+7/8&year=2015`, then `2 3`. `getQuery` decodes `%26` to `&`, and after that the separator and the content can no longer be distinguished.
WHY: First divide, then decode each part. In the reverse order, a value can smuggle in additional parameters. `URI` also leaves the `+` unchanged, as it only means a space in forms.

## CODING HARD
Write a check for a guideline: a method receives a path pattern such as `/films/{filmId}/showings` and returns a list of violations: upper case letters or underscores in fixed parts, a verb at the beginning of a part (`get`, `create`, `update`, `delete`, `list`), a slash at the end, more than two fixed parts below the base.
ANSWER: Go through the parts, ignore placeholders in braces, and check each rule on its own.
WHY: In practice, a linter such as Spectral does this on the OpenAPI file and breaks the build. Such rules only help if they run automatically. Checking the beginning of words must take place at a boundary, so that `listings` or `updates-archive` is not reported.
EXAMPLE:
```java
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

class PathLint {
    private static final Pattern VERB = Pattern.compile("^(get|create|update|delete|list)(?=[A-Z_-]|$)");

    static List<String> problems(String path) {
        List<String> problems = new ArrayList<>();
        if (path.length() > 1 && path.endsWith("/")) problems.add("slash at the end");
        int fixedParts = 0;
        for (String part : path.split("/")) {
            if (part.isEmpty() || part.startsWith("{")) continue;
            fixedParts++;
            if (VERB.matcher(part).find()) problems.add("verb: " + part);
            if (!part.matches("[a-z0-9]+(-[a-z0-9]+)*")) problems.add("not lower case with hyphens: " + part);
        }
        if (fixedParts > 2) problems.add("nested too deeply: " + fixedParts + " levels");
        return problems;
    }
}
```

## SCENARIO HARD
In an app, invoices are displayed at `/invoices/10432`. A customer changes the number to 10431 and sees the invoice of somebody else. The team wants to change to UUIDs. Is this enough?
ANSWER: No. The actual error is a missing check of the rights, also known as "broken object level authorization" and number one in the OWASP list for interfaces. A UUID only makes guessing more difficult: it appears in emails, logs and shared links.
- Immediately: with every access, check whether the invoice belongs to the person logged in, preferably in the query itself: `where id = ? and customer_id = ?`. If there is no match, answer 404.
- Search for the same error in all endpoints with a number in the path, including those for changing and deleting.
- Evaluate the logs: who accessed foreign invoices? This is probably a reportable data protection incident.
- Tests per endpoint with two users: A must not see anything of B.
- Then, if desired, UUIDs as an additional measure, also so that the number of invoices is not visible.
- Alarm if one user causes many 404s in a short time.
WHY: Hidden is not protected. The check belongs on the server and to every single thing, not only to the endpoint.

# Subtopic: REST design › Idempotency

# Lesson

## TEXT Big picture
A customer clicks on "pay". The network fails, and no answer comes. Was the money charged or not? The app cannot know. If it sends the request again, there is a risk of paying twice. If it does not, the ticket may be missing. This situation occurs with every distributed system, thousands of times a day in large ones. The solution is not a better network but an interface in which repetition does no harm. This is called idempotency. This lesson shows which requests have this property by themselves, how it is added to the others with a key, and which details decide whether it really works when two repetitions arrive at the same time.

## TEXT Level 1: Basics
Think of the button at a pedestrian crossing. Pressing it once or five times has the same effect: the light turns green once. This is idempotent.

A vending machine is different: each press costs money and drops another bar. To make it safe, you would give the machine a slip with a number for each purchase: "purchase 17". If the same slip comes again, it says: "I have already done that, here is the receipt once more."

## TABLE Key terms
| Term | Meaning | Example |
| Idempotent | Several times has the same effect | PUT, DELETE |
| Idempotency key | Unique number per intention | UUID in the header |
| At least once | May arrive several times | Repetition, queues |
| Fingerprint | Hash of the request | Same key, different content |
| Replay | Return the stored answer | Same status, same body |
| Retention | How long keys are kept | 24 hours |

## CODE First example
The second call with the same key does not book again but returns the first answer.
```java
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class Main {
    static final Map<String, String> ANSWERS = new ConcurrentHashMap<>();
    static int charged = 0;

    static String once(String key, Supplier<String> work) {
        return ANSWERS.computeIfAbsent(key, k -> work.get());
    }

    static String pay() { charged++; return "receipt " + charged; }

    public static void main(String[] args) {
        String key = "6f1c";                                       // created by the client, once per purchase
        System.out.println(once(key, Main::pay));                  // receipt 1
        System.out.println(once(key, Main::pay));                  // receipt 1: repetition after a timeout
        System.out.println(once("a2b9", Main::pay));               // receipt 2: a different purchase
        System.out.println("charged " + charged + " times");       // charged 2 times
    }
}
```

## STEPS Level 2: Working knowledge
Without extra effort:
1. Use PUT with an identifier chosen by the client. The second one simply overwrites with the same.
2. Set a target instead of a change: "newsletter on" instead of "switch over", "quantity 3" instead of "one more".

With a key, for POST:
3. The client creates a UUID per intention, before the first attempt, and sends it as Idempotency-Key.
4. With each repetition of the same intention, it sends the same one.
5. The server stores key, user and fingerprint of the content with a unique constraint.
6. New: carry out the work, and store the answer in the same transaction.
7. Known and finished: return the stored answer.
8. Known but still running: 409, please try again shortly.
9. Known, but different content: 422, as this is an error in the client.
10. Delete old keys after a day or so.

The business often offers a natural key: one booking per seat and showing is ensured by a unique constraint.

## DIAGRAM What happens with a key
Request with key -> Key known : look up
Key known -> Do the work : no, store key
Do the work -> Store answer : same transaction
Store answer -> Send answer : first time
Key known -> Same content : yes
Same content -> Send answer : stored one
Same content -> 422 : no

## TEXT Level 3: Advanced
Looking up first and then inserting leaves a gap: two repetitions at the same time both find nothing. The unique constraint of the database decides on who is first. In PostgreSQL, a second insert with the same key waits until the first transaction has finished, and then learns whether it exists.

Key and effect must be stored in the same transaction. If the key is stored first, and the application then crashes, the work is never done, although it is considered done. If it is stored afterwards, it is done twice.

External systems do not take part in your transaction. When calling a payment provider, pass on a key of your own to them, always the same for this payment. Nearly all providers support this. If one does not, first store the intention, then call, and clarify doubtful cases by asking for the state.

Which answers are stored? Success and permanent refusals, yes. Temporary errors such as 503 must not be, since otherwise a repetition can never succeed.

The key belongs to the user. Otherwise, somebody who guesses or reads one gets a foreign answer.

Messages from a queue need the same thing. "Exactly once" does not exist for delivery, only for the effect: at least once plus idempotent processing. The number of the message is the key.

An answer that is repeated should be the same, even if the thing has changed in the meantime. The client wants to know what became of its request.

## CODE Production example
Complete processing with all four cases. The store is an interface; in production it is a table with a primary key over user and key.
```java
import java.security.MessageDigest;
import java.util.*;
import java.util.function.Supplier;

record Reply(int status, String body) {
    boolean temporary() { return status == 429 || status >= 500; }
}

interface KeyStore {
    record Entry(String fingerprint, Optional<Reply> reply) {}
    /** Atomic: empty if the key was free and is now reserved, otherwise the existing entry. */
    Optional<Entry> reserve(String user, String key, String fingerprint);
    void complete(String user, String key, Reply reply);
    void release(String user, String key);
}

class IdempotentEndpoint {
    private final KeyStore keys;

    IdempotentEndpoint(KeyStore keys) { this.keys = keys; }

    Reply handle(String user, String key, String body, Supplier<Reply> work) {
        if (key == null || key.isBlank()) return new Reply(400, "Idempotency-Key is required");
        String fingerprint = sha256(body);
        Optional<KeyStore.Entry> existing = keys.reserve(user, key, fingerprint);
        if (existing.isPresent()) {
            KeyStore.Entry entry = existing.get();
            if (!entry.fingerprint().equals(fingerprint)) return new Reply(422, "key used for another request");
            return entry.reply().orElse(new Reply(409, "still being processed, try again shortly"));
        }
        try {
            Reply reply = work.get();
            if (reply.temporary()) keys.release(user, key);        // a later attempt may succeed
            else keys.complete(user, key, reply);
            return reply;
        } catch (RuntimeException e) {
            keys.release(user, key);
            throw e;
        }
    }

    private static String sha256(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes("UTF-8"));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Client can choose the identifier | PUT /bookings/{uuid} | No extra table |
| Payment, order | POST with a key | Safe repetition |
| Unique in the business | Unique constraint | Natural key |
| Message from a queue | Table of processed numbers | At least once |
| Read | Nothing | Harmless anyway |

## TEXT Level 4: Architect
Demand it at every point where something costs money, sends something or reserves something. It is much cheaper to include it from the start than to clear up double bookings.

Think in chains. The app repeats, the gateway repeats, the service repeats when calling the provider. Three attempts at three levels are 27 calls. Lay down which level repeats, and pass the same key through.

For doubtful cases, a comparison remains necessary: once a day, compare your own payments with those of the provider. No protocol is so good that this can be omitted when money is involved.

## TEXT A design decision
An app books tickets in places with a poor network. Option one: deactivate the button after clicking. Option two: the server recognises the same customer, showing and number within a minute. Option three: a key from the app.

Option one does not help with a lost answer. With option two, somebody who really wants to buy twice cannot do so. The team chooses option three: the app creates the UUID when the page is opened and stores it until there is a definite answer.

## LIST Common mistakes
- New key per attempt. No protection. One per intention.
- Look up first, then store. Gap. Unique constraint.
- Storing temporary errors. Never succeeds. Release.
- Key without the user. Foreign answer. Together.
- Different content accepted. Wrong confirmation. Fingerprint.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which methods are idempotent? | GET, PUT, DELETE |
| Working | How do you make POST safe? | Key, stored answer |
| Advanced | Two repetitions at the same time? | Unique constraint, 409 |
| Architect | What about external providers? | Pass a key, comparison |

## LIST Remember
- No answer does not mean no effect.
- One key per intention.
- Key and effect in one transaction.
- Do not store temporary errors.
- Set a target instead of a change.

# Questions

## MULTIPLE_CHOICE MEDIUM
Which request is **not** idempotent?
OPTIONS:
( ) `PUT /cart/items/7` with `{"quantity": 3}`
( ) `DELETE /cart/items/7`
(*) `PATCH /cart/items/7` with `{"op": "increment", "by": 1}`
( ) `PUT /customers/me/newsletter` with `{"subscribed": true}`
ANSWER: Each repetition increases the quantity further. The others set a target state, which is the same after the second time.
WHY: The method alone does not decide but what the server does with it. The same `PATCH` with `{"quantity": 3}` would be idempotent. "Set a target instead of a change" is the simplest way to make requests repeatable.

## THEORY HARD
Why must an idempotency key be stored in the same database transaction as the booking itself? Go through the two alternatives.
ANSWER: If the key is stored before and committed separately, and the application crashes before the booking, the key exists, but there is no booking. Each repetition is answered with "already done" or "still running", and the customer never gets their ticket. If the key is only stored afterwards, and the application crashes in between, there is a booking but no key, and the repetition books a second time. In one transaction, either both exist or neither.
WHY: For effects outside the database, this does not help. There, the external system needs a key of its own, or the call takes place via an outbox after the commit.

## CODE_OUTPUT HARD
What is printed?
```java
import java.util.*;

public class Main {
    static final Map<String, Integer> DONE = new HashMap<>();
    static int balance = 100;

    static int withdraw(String key, int amount) {
        Integer earlier = DONE.get(key);
        if (earlier != null) return earlier;
        int status = 409;
        if (balance >= amount) { balance -= amount; status = 200; }
        DONE.put(key, status);
        return status;
    }

    public static void main(String[] args) {
        System.out.print(withdraw("a", 80) + " " + withdraw("a", 80) + " " + withdraw("b", 50) + " ");
        balance += 100;
        System.out.println(withdraw("b", 50) + " " + withdraw("c", 50) + " " + balance);
    }
}
```
ANSWER: `200 200 409 409 200 70`. The second "a" is a repetition and does not withdraw. "b" is refused as only 20 are left, and this refusal is stored. Even after a deposit, "b" still gets 409. Only the new key "c" is carried out: 120 - 50 = 70.
WHY: A refusal as a result is an answer to this intention. Whoever tries again after depositing has a new intention and needs a new key. Temporary errors such as 503, on the other hand, should not be stored.

## CODING HARD
Consumers of a message queue sometimes receive the same message twice. Write a class `OnceOnly` that carries out the processing at most once per message number with plain JDBC, even with several consumers in parallel. The table is `processed_message(id text primary key, processed_at timestamptz)`.
ANSWER: In one transaction: insert the number with `on conflict do nothing`. If no row was inserted, it has already been processed. Otherwise, process with the same connection and commit.
WHY: A second consumer with the same number waits at the insert until the first has committed or rolled back. If the processing fails, the number disappears with the rollback, and a repetition is possible. This only applies to effects in the same database.
EXAMPLE:
```java
import java.sql.*;
import javax.sql.DataSource;

class OnceOnly {
    interface Processing { void run(Connection connection) throws SQLException; }

    private final DataSource dataSource;

    OnceOnly(DataSource dataSource) { this.dataSource = dataSource; }

    /** True if processed now, false if it had already been processed. */
    boolean process(String messageId, Processing processing) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement insert = connection.prepareStatement(
                    "insert into processed_message (id, processed_at) values (?, now()) on conflict do nothing")) {
                insert.setString(1, messageId);
                boolean isNew = insert.executeUpdate() == 1;
                if (isNew) processing.run(connection);
                connection.commit();
                return isNew;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }
}
```

## CODING MEDIUM
Change this interface so that every request can be repeated without a key: `POST /playlists/4/toggle-public`, `POST /playlists/4/songs` with `{"songId": 9}` (each song at most once), `POST /playlists/4/move-up` with `{"songId": 9}`.
ANSWER: Describe target states instead of changes.
WHY: "Switch over" and "one up" depend on the state that the client believes to exist. If two devices work at the same time, the result is random. With the target state, the last one wins, which can be explained. For the order, an additional `If-Match` prevents overwriting the changes of others.
EXAMPLE:
```http
PUT /playlists/4/visibility
{"public": true}

PUT /playlists/4/songs/9
(no body: the song is in the list afterwards, no matter how often this is sent)

PUT /playlists/4/order
If-Match: "v12"
{"songIds": [9, 3, 7]}
```

## SCENARIO HARD
Customers complain about double charges. The app sends an `Idempotency-Key`, and the server checks it. The logs show: both requests have the same key, arrive 30 ms apart at two different instances, and both are carried out. The check is `if (redis.get(key) == null) { pay(); redis.set(key, result); }`. Explain and correct it.
ANSWER: Between looking up and storing lies the whole duration of the payment. Both instances find nothing and pay.
- Reserve atomically before the work: an `insert` into a table with a primary key on user and key, or `SET key ... NX` in Redis. Whoever does not get the reservation answers 409 or waits for the result.
- For payments, better in the database than in Redis: Redis can lose or evict keys, and a lifetime that is too short makes the reservation expire while the payment is still running.
- Pass on a key to the payment provider, the same for both attempts. This catches the case even if your own protection fails.
- Clarify why the app sends twice within 30 ms: probably a double click. Correct this too, but do not rely on it.
- Compare the past weeks with the provider and refund double charges on your own initiative.
- A test that sends the same key 50 times in parallel and expects exactly one payment.
WHY: Checking and acting in two steps is the same error as with the last seat in the database. Only an atomic operation at a common point decides who is first.

# Subtopic: REST design › Pagination, filtering and versioning

# Lesson

## TEXT Big picture
A list with 20 entries in the test has 200,000 in production two years later. An endpoint that returns everything then brings down the service, the network and the app. So every list needs pages, and as soon as there are pages, people want to filter and sort. The third subject of this lesson is change: an interface that others use can never simply be altered. Both are related, since pages, filters and fields are where most changes take place. This lesson shows how to design lists that remain fast, how filters are kept safe, and how to extend an interface for years without a new version.

## TEXT Level 1: Basics
Nobody brings you the entire stock of a shop. You get a shelf at a time and say "more, please". Good is: "continue after this product". Less good: "the products 101 to 120", because if something is sold in the meantime, everything moves up and you miss one.

And with changes: a shop may add new shelves at any time. If it moves the old ones, regular customers no longer find anything. So the old shelf remains for a while with a note.

## TABLE Key terms
| Term | Meaning | Example |
| Page size | Number per answer | limit=20 |
| Offset | Skip n | offset=40 |
| Cursor | Continue after this one | after=eyJ0... |
| Compatible change | Breaks nobody | New optional field |
| Breaking change | Clients must be adapted | Field removed |
| Deprecation | Announced end | Sunset header |

## CODE First example
The answer is an object and not a bare list. So further details can be added later.
```http
GET /films/7/reviews?minStars=4&sort=-createdAt&limit=2

HTTP/1.1 200 OK
Content-Type: application/json

{
  "items": [
    {"id": 88, "stars": 5, "createdAt": "2026-12-30T18:20:00Z"},
    {"id": 81, "stars": 4, "createdAt": "2026-12-30T09:02:00Z"}
  ],
  "next": "/films/7/reviews?minStars=4&sort=-createdAt&limit=2&after=MjAyNi0xMi0zMFQwOTowMjowMFp8ODE"
}
```

## STEPS Level 2: Working knowledge
Lists:
1. Always a limit, with a default (20) and an upper bound (100), whatever the client asks for.
2. A unique order: append the id at the end.
3. Cursor for long or changing lists, offset for small ones with page numbers.
4. Load one more than required. If it is there, there is a next page.
5. Only supply the total number if it is really needed, since counting can be expensive.

Filters:
6. One parameter per field: status=PAID. Several values: status=PAID,USED.
7. Ranges with clear names: from, to, minStars.
8. Allow only fields from a list. Never pass on names directly into SQL.
9. Refuse unknown parameters with 400, or at least document that they are ignored.

Changes without a new version:
10. New optional field in the request, new field in the answer, new endpoint: compatible.
11. Removing, renaming, making something mandatory, changing a type or meaning: breaks clients.

## DIAGRAM Changing something in the interface
Change needed -> Only adding : compatible
Change needed -> Removing or renaming : breaks
Only adding -> Release : at once
Removing or renaming -> Offer both : new next to old
Offer both -> Measure usage : who still uses it
Measure usage -> Switch off : after notice

## TEXT Level 3: Advanced
A cursor should be opaque: encode the sort values and pass them on as one text. The client must not take it apart, so you can change the contents later. If it could be used for forbidden things, sign it. If the sort order or the filters change, the old one is no longer valid, so include them or refuse it.

A new value in an enumeration is a hidden break. The server adds status EXPIRED, and a client with a strict enum crashes. State in the documentation that new values may appear, and have clients provide for an "unknown".

Ways of versioning: in the path (/v1/films) is visible, easy to test and the most widespread. In a header or media type keeps addresses stable but is easily overlooked. Spring Framework 7 supports all of them with the version attribute of the mappings. More important than the way is having as few versions as possible: each must be operated, tested and secured.

Internally, there should be only one model. The old version is a thin conversion at the edge and not a second copy of the logic.

Announce the end with the headers Deprecation and Sunset, in the documentation and by email to known users. Shortly before, short planned interruptions help to find those who do not read anything.

Sparse answers: fields=id,title reduces the amount, include=reviews loads related things. Both make caching and testing more difficult, so use them sparingly.

## CODE Production example
Pages with a signed cursor. It contains the sort values and the filters, so it cannot be used for a different query or altered.
```java
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

record Review(long id, int stars, Instant createdAt) {}
record Page<T>(List<T> items, String next) {}

class ReviewPages {
    private static final Comparator<Review> NEWEST_FIRST =
            Comparator.comparing(Review::createdAt).thenComparingLong(Review::id).reversed();
    private final List<Review> reviews;                    // stands for the table with an index
    private final byte[] secret;

    ReviewPages(Collection<Review> all, byte[] secret) {
        this.reviews = all.stream().sorted(NEWEST_FIRST).toList();
        this.secret = secret.clone();
    }

    Page<Review> page(int minStars, String after, Integer requested) {
        int limit = Math.clamp(requested == null ? 20 : requested, 1, 100);
        Review last = after == null ? null : decode(after, minStars);
        List<Review> found = reviews.stream()              // where (created_at, id) < (?, ?) ... limit n + 1
                .filter(review -> review.stars() >= minStars)
                .filter(review -> last == null || NEWEST_FIRST.compare(review, last) > 0)
                .limit(limit + 1L).toList();
        if (found.size() <= limit) return new Page<>(found, null);
        return new Page<>(found.subList(0, limit), encode(found.get(limit - 1), minStars));
    }

    private String encode(Review last, int minStars) {
        String content = last.createdAt() + "|" + last.id() + "|" + minStars;
        return base64(content.getBytes()) + "." + base64(sign(content));
    }

    private Review decode(String cursor, int minStars) {
        try {
            String[] parts = cursor.split("\\.");
            String content = new String(Base64.getUrlDecoder().decode(parts[0]));
            boolean genuine = MessageDigest.isEqual(sign(content), Base64.getUrlDecoder().decode(parts[1]));
            String[] values = content.split("\\|");
            if (!genuine || Integer.parseInt(values[2]) != minStars) throw new IllegalArgumentException();
            return new Review(Long.parseLong(values[1]), 0, Instant.parse(values[0]));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("invalid cursor", e);          // becomes 400
        }
    }

    private byte[] sign(String content) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(content.getBytes());
        } catch (java.security.GeneralSecurityException e) { throw new IllegalStateException(e); }
    }

    private static String base64(byte[] bytes) { return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Endless scrolling, export | Cursor | Fast, no gaps |
| Table with page numbers, small | Offset | Jumping possible |
| Additional information | New field | Compatible |
| Format completely different | New version in the path | Visible |
| Internal, all clients in one repository | No version | Change together |

## TEXT Level 4: Architect
The cheapest version is the one that you do not need. Most breaks can be avoided: add a new field next to the old one, fill both for a year, then remove the old one. This takes discipline but costs far less than operating two versions in parallel.

Without knowledge of who uses what, nothing can be removed. Require an identifier from every client, and record usage per endpoint and version.

Set a fixed rule: an old version lives for, say, 12 months after its successor appears. Partners plan according to it. Without a fixed period, version 1 lives for ever.

## TEXT A design decision
The field name of a customer is to be divided into first and last name. Option one: change it in v1. Option two: v2 with new fields. Option three: add firstName and lastName, keep name, calculated from both.

Option one breaks 14 partners. Option two needs a second version for one field. The team chooses option three. When writing, either name or both new ones are accepted. After a year, nobody uses name any more, and it is removed after notice.

## LIST Common mistakes
- List without an upper bound. Service fails. Maximum.
- Bare list as the answer. Nothing can be added. Object.
- Sorting not unique. Entries missing. Append the id.
- New value in an enum without notice. Clients crash. Document it.
- Version for every small thing. Five in parallel. Extend compatibly.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why pages? | Amount, upper bound |
| Working | Offset or cursor? | Speed, shifts, jumping |
| Advanced | Which change breaks clients? | Examples, enum values |
| Architect | How do you end an old version? | Usage, period, Sunset |

## LIST Remember
- No list without a limit.
- The cursor is opaque.
- Adding is allowed, removing is not.
- Measure who uses what.
- As few versions as possible.

# Questions

## THEORY MEDIUM
Why should the answer of a list endpoint be an object such as `{"items": [...]}` and not directly a JSON array?
ANSWER: An array cannot be extended. As soon as a marker for the next page, a total number or a hint has to be added, the type of the answer changes from array to object, and every client breaks. With an object, a new field is a compatible change.
WHY: Alternatively, such details could be put into headers, for example `Link` with `rel="next"`, as GitHub does. This works but is easily overlooked. The object is the most common solution.

## MULTIPLE_CHOICE MEDIUM
Which change to an existing endpoint is compatible for well-behaved clients?
OPTIONS:
( ) The field `price` changes from a number to a text, so that no rounding errors occur
( ) The parameter `limit` becomes mandatory
( ) The default sorting changes from "oldest first" to "newest first"
(*) The answer receives an additional field `currency`
ANSWER: Additional fields are ignored by clients that keep to the agreed rule. The others change type, obligation or meaning.
WHY: The third one is the most treacherous: the format remains the same, no test for the structure reports it, but the behaviour is different. Compatible means that the meaning stays the same too. And "well-behaved" must be documented: clients have to tolerate unknown fields.

## MULTIPLE_CHOICE HARD
An endpoint returns pages with a cursor and the sorting `createdAt` only. Several entries have the same `createdAt`. What can happen at the boundary of a page?
OPTIONS:
( ) Nothing, as cursors are always right
(*) Entries with the same time as the last one are skipped or repeated, depending on whether the condition uses less than or less than or equal to
( ) The database reports an error because of the ambiguous order
( ) The page becomes larger than `limit`
ANSWER: `created_at < ?` skips all others with the same time. `<= ?` delivers those already shown again.
WHY: The order must be unique, hence `(created_at, id) < (?, ?)` with the same order in `order by` and in the index. With imports, thousands of rows often have the same time, so this is not a rare case.

## CODING MEDIUM
Write a method that converts a parameter `sort` such as `-year,title` into a safe `ORDER BY`. Only known fields are allowed, each at most once. At the end, the id is always added so that the order is unique.
ANSWER: A fixed map from the name in the interface to the column name. Everything else leads to an exception, which becomes 400.
WHY: Column names cannot be passed as SQL parameters, so the list of permitted ones is the only protection against injection. The map also separates the names of the interface from those of the table, and prevents sorting by fields without an index.
EXAMPLE:
```java
class Sorting {
    private static final Map<String, String> COLUMNS = Map.of(
            "title", "f.title", "year", "f.release_year", "rating", "f.average_rating");

    static String orderBy(String sort) {
        List<String> parts = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        if (sort != null && !sort.isBlank()) {
            for (String field : sort.split(",")) {
                boolean descending = field.startsWith("-");
                String name = descending ? field.substring(1) : field;
                String column = COLUMNS.get(name);
                if (column == null || !seen.add(name)) {
                    throw new IllegalArgumentException("cannot sort by '" + field + "', possible: "
                            + new TreeSet<>(COLUMNS.keySet()));
                }
                parts.add(column + (descending ? " desc" : " asc"));
            }
        }
        parts.add("f.id asc");
        return "order by " + String.join(", ", parts);
    }
}
```

## CODING HARD
A client is to go through all pages of an interface as if it were a single list. Write a method that turns a function `cursor -> page` into a lazy `Stream`. The next page must only be loaded when it is needed.
ANSWER: `Stream.iterate` over the pages: the first one with an empty cursor, further ones as long as there is a `next`. `flatMap` turns the pages into entries.
WHY: With `limit(5)` and pages of 20, only one request is sent. `iterate` with three arguments would load a page too early if the condition were checked on the result, therefore an iterator of its own is clearer here. If the server returns the same cursor again, this would run for ever; a protection against it is worthwhile with foreign interfaces.
EXAMPLE:
```java
record ApiPage<T>(List<T> items, String next) {}

class Pages {
    static <T> Stream<T> all(Function<String, ApiPage<T>> load) {
        Iterator<List<T>> pages = new Iterator<>() {
            private String cursor;
            private boolean started;

            @Override public boolean hasNext() { return !started || cursor != null; }

            @Override public List<T> next() {
                if (!hasNext()) throw new NoSuchElementException();
                ApiPage<T> page = load.apply(cursor);
                if (page.next() != null && page.next().equals(cursor)) {
                    throw new IllegalStateException("the server repeats the cursor " + cursor);
                }
                started = true;
                cursor = page.next();
                return page.items();
            }
        };
        return StreamSupport.stream(Spliterators.spliteratorUnknownSize(pages, Spliterator.ORDERED), false)
                .flatMap(List::stream);
    }
}
```

## THEORY HARD
Compare versioning in the path (`/v2/films`), in a header (`API-Version: 2`) and in the media type (`Accept: application/vnd.cinema.v2+json`). What are the advantages and disadvantages?
ANSWER: Path: visible, can be tried out in the browser, simple rules in the gateway, unproblematic for caches; but the same thing has two addresses, and links contain the version. Header: addresses remain stable; but it is easily forgotten, needs a rule for requests without it, and `Vary` for caches. Media type: the cleanest according to the idea of HTTP, per resource; but laborious in tools and hardly known to many developers.
WHY: For public interfaces, the path has become established because it causes the fewest questions. Some large providers use a date as the version (`2026-12-01`) per client and convert older formats internally step by step. Whichever it is: decide on it once for all services.

## SCENARIO HARD
Version 1 of your interface is to be switched off in three months. You do not know who still uses it, and the last time, a large customer had an outage. How do you proceed?
ANSWER: First find out, then talk, then switch off in stages.
- Record usage: per request the client identifier, version, endpoint. Without identifiers, use tokens, IP addresses and `User-Agent`. After two weeks, there is a list.
- Classify: which endpoints of v1 are used at all? Unused ones can go at once.
- Contact each client personally, with a guide for changing over: old call, new call, differences. For the largest ones, offer help.
- Send `Deprecation` and `Sunset` with the date in every answer of v1.
- Carry out announced test interruptions: 10 minutes, a week later an hour, during working hours. Those affected get in touch while there is still time.
- On the day: 410 Gone with a link to the guide, not 404. Keep the possibility of switching it on again for a few days.
- Reduce the effort if somebody cannot make it: v1 as a thin conversion to v2.
- For the future: a client identifier is mandatory, and a fixed lifetime is part of the agreement.
WHY: The date alone does not move anybody. What helps is knowing who is affected and making the change easy for them.

# Subtopic: REST design › Error handling

# Lesson

## TEXT Big picture
Good interfaces can be recognised by their errors. In the good case, all are equally pleasant. In the bad case, it becomes clear whether a developer finds the cause in one minute or writes an email to support. "Error 500" helps nobody. "The field seats must be between 1 and 10, but was 12" helps immediately. At the same time, an error must not reveal anything that helps an attacker, and the same format must apply everywhere, so that the front end only needs one place for display. For this there is a standard, Problem Details, which Spring supports directly. This lesson shows how to use it, which information belongs in it, and how errors are translated from the inside to the outside.

## TEXT Level 1: Basics
Think of a ticket machine. "Fault 0x81" leaves you at a loss. "This card has expired. Please use another one or pay in cash" tells you what is wrong and what you can do.

The technician, on the other hand, wants to know more: which component, when, in which state. They find it in the log of the machine, not on the display. The number on the display connects the two.

## TABLE Key terms
| Field | Meaning | Example |
| type | Stable identifier as an address | /problems/sold-out |
| title | Short, always the same | Sold out |
| status | Same as in HTTP | 409 |
| detail | This case, for people | Only 2 seats left |
| instance | This occurrence | /bookings/attempts/9f3 |
| Extension | Own fields | free: 2, errors: [...] |

## CODE First example
The standard format from RFC 9457. The program evaluates type, the person reads detail.
```http
HTTP/1.1 409 Conflict
Content-Type: application/problem+json

{
  "type": "https://api.cinema.example/problems/sold-out",
  "title": "Not enough seats",
  "status": 409,
  "detail": "You asked for 4 seats, but only 2 are free.",
  "instance": "/showings/12/bookings",
  "free": 2,
  "traceId": "4bf92f3577b34da6"
}
```

## STEPS Level 2: Working knowledge
What a good error contains:
1. The right status code.
2. A stable identifier for programs. It never changes, even if the text does.
3. A sentence for people: what is wrong and what can be done.
4. For input errors, all of them at once, each with the name of the field.
5. The trace number, so that support finds the log entry.

What does not belong in it:
6. Stack traces, SQL, class names, versions, paths on the server.
7. Hints such as "the password is wrong" as opposed to "user unknown". Both must sound the same.

In Spring:
8. Return ProblemDetail or throw ErrorResponseException.
9. One @RestControllerAdvice for all, preferably derived from ResponseEntityExceptionHandler.
10. spring.mvc.problemdetails.enabled=true turns the built-in errors into this format.
11. A last handler for Exception: log completely, answer with 500 without details.

## DIAGRAM From the exception to the answer
Business error -> Advice : known type
Input error -> Advice : all fields
Unknown error -> Log : with everything
Unknown error -> Advice : no details
Advice -> Problem answer : one format
Problem answer -> Client : decides by type

## TEXT Level 3: Advanced
Divide errors by who can do something. The user can correct an input. The client can repeat something temporary. The developer of the client must correct a wrong call. Only you can correct a programming error. This division leads to the status, the text and the log level: 4xx as information or a warning at most, 5xx as an error with a stack trace.

Translate at each boundary. If the database reports a unique violation, the outside does not get "duplicate key value violates constraint customer_email_key" but 409 with "this address is already registered". Recognise it by the name of the constraint and not by the text.

Errors of partner systems: do not pass on their status unchecked. If the payment provider answers 401 because your key has expired, this is not a 401 for your user but a 502.

Texts in several languages: detail may be translated according to Accept-Language, type never. Many front ends have their own texts per type and ignore detail.

Partial success with batches: 207 or 200 with a result per entry. All-or-nothing is easier to understand if the business permits it.

If an error occurs outside your controllers, for example in a security filter or at the gateway, it is not covered by the advice. Check these cases too, since otherwise the client suddenly gets HTML instead of JSON.

## CODE Production example
One place that translates every exception. Business errors carry their own identifier, everything unknown is only shown with a number.
```java
import java.util.*;
import java.util.function.BiConsumer;

record Problem(String type, String title, int status, String detail, Map<String, Object> extra) {}

/** Base class for expected errors of the business logic. The text is meant for the outside. */
abstract class BusinessException extends RuntimeException {
    BusinessException(String detail) { super(detail); }
    abstract String type();
    abstract String title();
    abstract int status();
    Map<String, Object> extra() { return Map.of(); }
}

class NotEnoughSeats extends BusinessException {
    private final int free;
    NotEnoughSeats(int wanted, int free) {
        super("You asked for " + wanted + " seats, but only " + free + " are free.");
        this.free = free;
    }
    @Override String type() { return "sold-out"; }
    @Override String title() { return "Not enough seats"; }
    @Override int status() { return 409; }
    @Override Map<String, Object> extra() { return Map.of("free", free); }
}

class InvalidInput extends BusinessException {
    private final Map<String, String> errors;
    InvalidInput(Map<String, String> errors) { super("Please correct the marked fields."); this.errors = Map.copyOf(errors); }
    @Override String type() { return "invalid-input"; }
    @Override String title() { return "Invalid input"; }
    @Override int status() { return 422; }
    @Override Map<String, Object> extra() { return Map.of("errors", errors); }
}

class ProblemTranslator {
    private static final String BASE = "https://api.cinema.example/problems/";
    private final BiConsumer<String, Throwable> errorLog;

    ProblemTranslator(BiConsumer<String, Throwable> errorLog) { this.errorLog = errorLog; }

    Problem translate(Throwable error, String traceId) {
        if (error instanceof BusinessException expected) {
            var extra = new TreeMap<>(expected.extra());
            extra.put("traceId", traceId);
            return new Problem(BASE + expected.type(), expected.title(), expected.status(), expected.getMessage(), extra);
        }
        errorLog.accept("unexpected error, trace " + traceId, error);      // everything into the log
        return new Problem(BASE + "internal", "Internal error", 500,
                "Something went wrong on our side. Please try again later.", Map.of("traceId", traceId));
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Several fields wrong | One answer with all | Correct once |
| Login failed | One text for all causes | Reveals no accounts |
| Provider does not answer | 502 or 504 | Not the user's error |
| Unexpected exception | 500 with trace number | Details in the log |
| Already done | Success | Repetition is no error |

## TEXT Level 4: Architect
Errors are part of the contract. Keep a public list of all identifiers with their meaning and what to do. The address in type can lead directly to this page.

Uniform across all services: one small shared library or simply the standard. A front end that has to understand five formats will treat four of them wrongly.

Evaluate errors by identifier. If "invalid-input" for the field birthday rises from 1 to 20 percent after a release, the form is probably faulty. Such figures show problems that no alarm for 5xx notices.

## TEXT A design decision
The front end displays the text from detail directly. Now the application is to be offered in four languages. Option one: the service translates according to Accept-Language. Option two: the front end has a text per type. Option three: the service delivers all languages.

Texts for the interface belong to the interface: length, tone and buttons depend on it. The team chooses option two, with detail as a fallback for unknown types. For emails, the service translates itself.

## LIST Common mistakes
- Stack trace in the answer. Helps attackers. Log and number.
- Only the first error reported. Correct it five times. All together.
- Client evaluates the text. Breaks when it is reworded. type.
- Different format per service. Special cases. Problem Details.
- "User unknown" at login. Reveals accounts. Neutral text.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What belongs in an error? | Status, identifier, text |
| Working | How do you do it in Spring? | Advice, ProblemDetail |
| Advanced | How do you deal with database errors? | Translate by constraint |
| Architect | How do you keep it uniform? | Standard, list, figures |

## LIST Remember
- Identifier for programs, text for people.
- Details in the log, number outside.
- All input errors at once.
- Translate at every boundary.
- One format for everything.

# Questions

## THEORY MEDIUM
What are the fields `type`, `title`, `status`, `detail` and `instance` in Problem Details (RFC 9457) for? By which one should a client make decisions?
ANSWER: `type` is a stable identifier in the form of an address, `title` a short name that is the same for every occurrence of the type, `status` repeats the HTTP code, `detail` explains this particular case, and `instance` identifies the occurrence. A client decides by `type`, with `status` as a fallback for unknown types.
WHY: `title` and `detail` are for people and may be reworded or translated. If a program compares them, a corrected spelling mistake breaks it. Data for the program, such as the number of free seats, belongs in fields of its own and not only in the text.

## MULTIPLE_CHOICE HARD
Your service calls a payment provider, which answers with 401, as the API key of your service has expired. What should your service answer to the customer's browser?
OPTIONS:
( ) 401, as this is what the provider reports
( ) 403, as the payment is not permitted
( ) 400, as the payment could not be carried out
(*) 502 with a neutral text, and an alarm for your own team
ANSWER: The customer is correctly logged in and did nothing wrong. Your service, as an intermediary, did not get a usable answer from the system behind it.
WHY: If 401 were passed on, the front end would log out the customer and display the login page, which would not help. In general: do not pass on status codes of other systems, but translate what they mean for your caller.

## CODING MEDIUM
Write a check for a booking `(show, seats, email)` that collects all errors instead of stopping at the first one: `show` must not be empty, `seats` between 1 and 10, `email` must contain an `@`. The result maps the field name to a message, in a fixed order.
ANSWER: A `LinkedHashMap` keeps the order. Each rule is checked on its own, and only if the map is empty is the booking valid.
WHY: The key must be the name of the field as in the JSON of the request, so that the front end can display the message at the right place. In Spring, Bean Validation does this: `@NotBlank`, `@Min`, `@Max`, `@Email` and an advice for `MethodArgumentNotValidException`.
EXAMPLE:
```java
record BookingInput(String show, Integer seats, String email) {
    Map<String, String> errors() {
        Map<String, String> errors = new LinkedHashMap<>();
        if (show == null || show.isBlank()) errors.put("show", "is required");
        if (seats == null) errors.put("seats", "is required");
        else if (seats < 1 || seats > 10) errors.put("seats", "must be between 1 and 10, but was " + seats);
        if (email == null || !email.contains("@")) errors.put("email", "is not a valid address");
        return errors;
    }
}
```

## CODE_OUTPUT HARD
What is printed? Look closely at the order of the `catch` blocks and at what is reported to the outside.
```java
public class Main {
    static class NotFound extends RuntimeException { NotFound(String m) { super(m); } }

    static int load(int id) {
        if (id == 0) throw new NotFound("film 0");
        if (id < 0) throw new IllegalStateException("connection to db01:5432 refused");
        return 10 / (id - 5);
    }

    static String answer(int id) {
        try {
            return "200 " + load(id);
        } catch (NotFound e) {
            return "404 " + e.getMessage();
        } catch (IllegalArgumentException e) {
            return "400 " + e.getMessage();
        } catch (RuntimeException e) {
            return "500 internal error";
        }
    }

    public static void main(String[] args) {
        for (int id : new int[] {7, 0, -1, 5}) System.out.print(answer(id) + " | ");
        System.out.println();
    }
}
```
ANSWER: `200 5 | 404 film 0 | 500 internal error | 500 internal error | `. The connection error and the division by zero (`ArithmeticException`) are both not expected and end in the last block, without details.
WHY: The message with the name of the database server would be useful for an attacker and useless for the user. A further danger: whoever maps every `IllegalArgumentException` to 400 also hides programming errors of their own as errors of the client. Exceptions of your own for expected cases are clearer.

## SCENARIO HARD
Support receives 50 messages a day such as "an error has occurred", with a screenshot. Finding the matching log entry takes 20 minutes each. What do you change in the interface, front end and logs?
ANSWER: What is missing is the connection between what the user sees and the log.
- Every request gets a trace number. With OpenTelemetry or Micrometer Tracing, it exists already; it is passed on through all services via `traceparent`.
- The number is in every log line (MDC) and as `traceId` in every error answer, and in a response header too.
- The front end displays it: "Error 4bf9 2f35, please pass this on when contacting us", with a button for copying. Better still, "report a problem" sends it along automatically.
- Support enters it in the log search and sees all entries of all services for this request.
- Evaluate which errors are behind the 50 messages. Usually, three causes explain most of them. Eliminate these.
- For expected errors, use understandable texts with a way out instead of "an error has occurred".
- Check that errors from the gateway and security filters have the same format.
WHY: The search per case falls from 20 minutes to one, and most messages do not arise at all if the text says what the user can do.
