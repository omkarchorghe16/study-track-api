# Topic: Front-End Basics

# Subtopic: TypeScript basics

# Lesson

## TEXT Big picture
A renamed field in the service, a missing null check, a wrong argument: in JavaScript, you only notice these when a customer clicks on it. TypeScript finds them while you are typing. It is JavaScript plus types. The types are checked and then removed, and what runs in the browser is normal JavaScript. For a Java developer this feels familiar and is different in two important respects: types are compared by their structure and not by their name, and at runtime they no longer exist. This lesson shows the types you need every day, how to describe states so that impossible ones cannot be written down, and where TypeScript does not protect you: at the border to the outside world.

## TEXT Level 1: Basics
Think of plugs and sockets. In Java, a plug fits if the name of the socket is on it. In TypeScript, it fits if it has the right shape. Who made it does not matter.

The check takes place in the workshop, before delivery. Later, in the customer's living room, nobody checks any more. If somebody there pushes in something from abroad, it can spark. That is why everything that comes from outside needs a check of its own.

## TABLE Key terms
| Term | Meaning | Compared with Java |
| type, interface | Describes a shape | Record, interface |
| Union | One of several | Sealed interface |
| Literal type | Exactly this value | 'paid' |
| Narrowing | Compiler learns from a check | Pattern matching |
| unknown | Could be anything, check first | Object |
| Generic | Type as a parameter | The same, more flexible |
| readonly | Not changeable when compiling | final |

## CODE First example
A booking with states that cannot contradict each other. If a state is added later, the compiler reports every place that is missing it.
```ts
type Booking =
  | { status: 'open'; id: string; expiresAt: Date }
  | { status: 'paid'; id: string; paymentId: string }
  | { status: 'cancelled'; id: string; reason?: string };

function describe(booking: Booking): string {
  switch (booking.status) {
    case 'open':      return `Please pay before ${booking.expiresAt.toISOString()}`;
    case 'paid':      return `Paid, reference ${booking.paymentId}`;
    case 'cancelled': return `Cancelled: ${booking.reason ?? 'no reason given'}`;
    default:          return assertNever(booking);
  }
}

function assertNever(value: never): never {
  throw new Error(`Unexpected: ${JSON.stringify(value)}`);
}

console.log(describe({ status: 'paid', id: '1', paymentId: 'P-9' }));   // Paid, reference P-9
console.log(describe({ status: 'cancelled', id: '2' }));                // Cancelled: no reason given
```

## STEPS Level 2: Working knowledge
Describing:
1. Let the compiler work out the types of local variables. State types for parameters, results of exported functions, and data from outside.
2. interface or type for objects: both are fine. For unions, only type is possible.
3. A question mark means may be missing. string | null means is there, but perhaps empty.
4. Fixed values as a union of texts: 'open' | 'paid'. An enum is rarely necessary.

Narrowing:
5. typeof, instanceof, in, ===, and a common field such as status.
6. A function with the result type value is Booking makes your own check known to the compiler.

Generics and helpers:
7. As in Java, in angle brackets: an Array of Booking, a Promise of Booking, a Map from string to Booking.
8. Pick, Omit, Partial, Readonly, Record derive new types from existing ones. So nothing has to be written twice.

Settings:
9. strict: it is the default since TypeScript 6. In older projects, switch it on.
10. noUncheckedIndexedAccess: list[0] may then be undefined, which is the truth.

Avoid:
11. any switches off the check and spreads. as claims something without checking it. The exclamation mark after a value claims that it is not null.

## DIAGRAM Where types protect
Source text -> Compiler : checks types
Compiler -> JavaScript : types removed
JavaScript -> Browser : runs
Service -> Validation : unknown data
Validation -> Browser : safe type
OpenAPI file -> Source text : generated types

## TEXT Level 3: Advanced
Structure instead of name: a UserId and a BookingId, both text, can be confused. A marked type (branded type) helps: string combined with an invisible property. It only exists for the compiler, and costs nothing at runtime.

satisfies checks a value against a type without losing its exact type. With a type annotation, an object of colours becomes "some texts", with satisfies the individual names remain known.

as const makes everything readonly and exact. From such a list, a union can be derived, so that list and type never drift apart.

Types can be calculated: keyof gives the names of the fields, T[K] the type of one field, and mapped types change all fields. This is powerful in libraries. In application code, a type nobody can read is an error waiting to happen.

What the compiler does not see: data from the network, from localStorage, from JSON.parse. There, a type is a claim. Check with a schema (Zod, Valibot) from which the type is derived, or with your own function.

The compiler has been rewritten in Go: TypeScript 7, since July 2026, is about ten times faster. The programming interface for tools is not finished yet, so frameworks such as Angular 22 still use TypeScript 6. Both understand the same language.

Build tools such as Vite only remove the types and do not check them. Node can run simple TypeScript files directly in the same way. So tsc --noEmit belongs in the pipeline.

## CODE Production example
Data from outside: checked once at the border, safe everywhere inside. Different ids cannot be confused.
```ts
declare const brand: unique symbol;
type Branded<T, Name> = T & { readonly [brand]: Name };
export type ShowId = Branded<string, 'ShowId'>;

const FORMATS = ['2D', '3D', 'IMAX'] as const;
type Format = (typeof FORMATS)[number];                     // '2D' | '3D' | 'IMAX'

export interface Show {
  readonly id: ShowId;
  readonly film: string;
  readonly format: Format;
  readonly priceCents: number;
}

type Result<T> = { ok: true; value: T } | { ok: false; problems: string[] };

const isObject = (value: unknown): value is Record<string, unknown> =>
  typeof value === 'object' && value !== null && !Array.isArray(value);

const isFormat = (value: unknown): value is Format => FORMATS.some(format => format === value);

export function parseShow(input: unknown): Result<Show> {
  if (!isObject(input)) return { ok: false, problems: ['not an object'] };
  const { id, film, format, priceCents } = input;
  const problems: string[] = [];
  if (typeof id !== 'string' || id === '') problems.push('id');
  if (typeof film !== 'string') problems.push('film');
  if (!isFormat(format)) problems.push('format');
  if (!Number.isSafeInteger(priceCents)) problems.push('priceCents');
  if (problems.length > 0) return { ok: false, problems };
  // Everything has been checked above: the only place where "as" is justified.
  return { ok: true, value: { id, film, format, priceCents } as Show };
}
```

## TABLE This or that
| Situation | Use | Reason |
| Fixed set of texts | Union of literals | No extra code |
| Object with several states | Union with status | No impossible states |
| Data from outside | unknown and a check | Honest |
| Types of the service | Generate from OpenAPI | Cannot drift apart |
| Check without losing detail | satisfies | Exact type remains |

## TEXT Level 4: Architect
Generate the types from the contract of the service, instead of typing them. A renamed field then breaks the build and not the shop.

Converting an old JavaScript project: file by file with allowJs, beginning with the most used modules, and strictness increased directory by directory. A big conversion in one go is seldom finished.

Forbid any with a linter, and allow exceptions with a reason. The number of exceptions is a good figure for the state of a project.

## TEXT A design decision
The type of a loading screen has the fields loading, error and data, all of them optional. Again and again, both an error and old data are displayed. Option one: check more carefully. Option two: a union with status. Option three: a library for loading data.

The type permits eight combinations, but only four make sense. The team chooses option two. Now the compiler refuses the wrong ones, and the template must deal with each case. A library would do the same internally, and is worthwhile once caching is added.

## LIST Common mistakes
- as for data from the network. Error much later. Check.
- any "for now". Spreads. unknown.
- Many optional fields. Contradictory states. Union.
- Only the bundler runs. Type errors unnoticed. tsc in the pipeline.
- Types copied from the service by hand. Outdated. Generate.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What are the advantages? | Errors earlier, refactoring |
| Working | any or unknown? | Check before use |
| Advanced | What is structural typing? | Shape, branded types |
| Architect | How do you keep types and service together? | Contract, generated |

## LIST Remember
- Types disappear at runtime.
- Shape counts, not the name.
- Make impossible states impossible.
- Check at the border, trust inside.
- as is a claim, not a check.

# Questions

## CODE_OUTPUT MEDIUM
This program compiles without an error. What does it print?
```ts
interface Show { film: string; priceCents: number }

const show = JSON.parse('{"film":"Alien","priceCents":"1250"}') as Show;
console.log(show.priceCents + 100);
```
ANSWER: `1250100`. The service has sent the price as text, and `+` joins texts.
WHY: `as` does not check or convert anything. It only tells the compiler to believe it. `JSON.parse` returns `any`, so even without `as`, the assignment to a `Show` would be accepted. Treat data from outside as `unknown` and check them: with your own function or with a schema from which the type is derived.

## MULTIPLE_CHOICE HARD
What does the compiler say about this code?
```ts
interface Film { title: string }
class Poster { constructor(public title: string, public width: number) {} }

const film: Film = new Poster('Alien', 600);
```
OPTIONS:
( ) An error: `Poster` does not implement `Film`
( ) An error: `width` is unknown in `Film`
(*) No error: `Poster` has everything that `Film` demands
( ) No error, but `width` is removed from the object
ANSWER: TypeScript compares by structure. A `Poster` has a `title` of the type `string`, and this is sufficient.
WHY: In Java, `implements Film` would be necessary. Additional properties are only reported when an object literal is assigned directly (`const f: Film = { title: 'Alien', width: 600 }`), since this is usually a typing error. At runtime nothing is removed: `width` is still there and would for example be sent along as JSON.

## CODING MEDIUM
Write a generic function `groupCount(items, keyOf)`, which counts how many elements there are per key, and returns a `Map`. The type of the key should be kept: for a union such as `'2D' | '3D'`, the result should be `Map<'2D' | '3D', number>`.
ANSWER: Two type parameters: `T` for the elements and `K` for the key. The compiler derives both from the arguments.
WHY: `K extends string | number` keeps the exact literal types and prevents objects as keys, which a `Map` would compare by identity. The result says `number | undefined` for `get`, since a key may be missing: this is honest, and forces the caller to decide. `readonly T[]` promises that the list is not changed, and also accepts lists that cannot be changed.
EXAMPLE:
```ts
export function groupCount<T, K extends string | number>(items: readonly T[], keyOf: (item: T) => K): Map<K, number> {
  const counts = new Map<K, number>();
  for (const item of items) {
    const key = keyOf(item);
    counts.set(key, (counts.get(key) ?? 0) + 1);
  }
  return counts;
}

const shows: { film: string; format: '2D' | '3D' }[] = [
  { film: 'Alien', format: '2D' }, { film: 'Dune', format: '3D' }, { film: 'Heat', format: '2D' },
];
const perFormat = groupCount(shows, show => show.format);   // Map<'2D' | '3D', number>
console.log(perFormat.get('2D') ?? 0);                      // 2
```

# Subtopic: Fetch API and AJAX

# Lesson

## TEXT Big picture
The page is loaded, and now it needs data: free seats, a price, the confirmation of a booking. With fetch, JavaScript asks the server without loading the page anew. The call itself is one line. What makes the difference is everything around it: an answer 500 is not an error for fetch, a request without a time limit can hang for ever, the user clicks twice, the network disappears in the tunnel, and the browser refuses the answer because of CORS. This lesson shows a request that takes all of this into account, how errors from a Spring service arrive in a readable form, and when other ways, such as events from the server, are better.

## TEXT Level 1: Basics
You send somebody to the shop with a list. In the meantime, you go on cooking. They come back with a bag, or with the message "closed".

Important: "sold out" is also an answer. The person was in the shop, and it worked. Only if they do not come back at all has something gone wrong on the way. fetch sees it in the same way: a 404 is a successful journey with bad news. And if you never agreed on when they should be back, you will wait for ever.

## TABLE Key terms
| Term | Meaning | Example |
| Request | Method, address, headers, body | POST /bookings |
| Response | Status, headers, body | 201 |
| ok | Status between 200 and 299 | response.ok |
| Preflight | The browser asks first | OPTIONS |
| Origin | Scheme, host and port | https://shop.example |
| Problem details | Standard form for errors | title, status, detail |
| SSE | Server sends events | text/event-stream |

## CODE First example
Read and write, with a check of the status and a time limit.
```js
async function loadShow(id) {
  const response = await fetch(`/api/shows/${encodeURIComponent(id)}`, {
    headers: { Accept: 'application/json' },
    signal: AbortSignal.timeout(5000),
  });
  if (response.status === 404) return null;                  // expected: this show does not exist
  if (!response.ok) throw new Error(`shows: status ${response.status}`);
  return response.json();
}

async function book(showId, seats) {
  const response = await fetch('/api/bookings', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },         // without this, Spring answers 415
    body: JSON.stringify({ showId, seats }),
    signal: AbortSignal.timeout(10_000),
  });
  if (!response.ok) throw new Error(`bookings: status ${response.status}`);
  return response.json();
}
```

## STEPS Level 2: Working knowledge
Each request needs answers to these questions:
1. Status: which ones are expected, for example 404 or 409? Everything else outside of 200 to 299 is an error.
2. Time: AbortSignal.timeout. fetch has no limit of its own.
3. Cancel: does the user leave the page, or type on? AbortController.
4. Body: does the answer have one? With 204, json() throws an error.

What does the user see?
5. Loading, only if it takes longer than about 300 milliseconds. Otherwise it flickers.
6. Data, or a message that there are none.
7. An error with a way out: "try again".

Sending:
8. Build addresses with URLSearchParams and encodeURIComponent, never by joining texts.
9. JSON with Content-Type. For files, FormData without your own Content-Type, as the browser adds the boundary.
10. Lock the button while sending. In addition an idempotency key, as a lock in the browser does not help with a repeated request.

Errors from Spring:
11. ProblemDetail arrives as application/problem+json. Read title, detail and your own fields, and assign errors to the form fields.

Look at it: the Network tab shows the request, the answer and the time. "Copy as cURL" repeats it in the console.

## DIAGRAM What can happen to a request
fetch -> Network error : rejected
fetch -> Time limit : rejected, TimeoutError
fetch -> Response : any status
Response -> ok? : check yourself
ok? -> Data : yes, read json
ok? -> Problem : no, read details
Problem -> User : understandable message

## TEXT Level 3: Advanced
The three errors of fetch can be distinguished. TypeError: network, wrong address or CORS, and the browser deliberately does not say which. TimeoutError: the limit of AbortSignal.timeout. AbortError: cancelled by your code, so do not display it.

The promise is fulfilled as soon as the headers are there. The body comes later, and can fail as well. The time limit applies to both, if the signal is still active.

A body can only be read once. For a second time, use clone() beforehand.

When does the browser ask in advance? With methods other than GET, HEAD and POST, with own headers such as Authorization, and with the content type application/json. The preflight costs a round trip. Access-Control-Max-Age lets the browser remember the answer. If interface and page share the same origin, for example through a proxy, all of this disappears.

keepalive: true lets a small request finish even if the page is closed. For measured values, navigator.sendBeacon does the same.

Large answers can be read in pieces: response.body is a stream. This is how the texts of AI services appear bit by bit.

Repeating: only network errors, 429, 502, 503 and 504, with increasing waiting times, and only for requests that may be repeated. If the server sends Retry-After, observe it.

Live data: for updates from the server, EventSource is often sufficient. It runs over normal HTTP and reconnects by itself. WebSockets are for both directions, such as a chat. For a value that changes every minute, asking regularly is quite enough.

## CODE Production example
One place for all requests: time limit, readable errors, empty answers and cancelling.
```js
export class ApiError extends Error {
  constructor(status, problem, options) {
    super(problem?.detail ?? problem?.title ?? `Request failed with status ${status}`, options);
    this.name = 'ApiError';
    this.status = status;                        // 0: no answer at all
    this.fields = problem?.errors ?? {};         // own field of the service: { email: 'must not be empty' }
  }
  get retryable() { return [0, 429, 502, 503, 504].includes(this.status); }
}

export async function api(path, { method = 'GET', body, signal, timeoutMs = 10_000, headers = {} } = {}) {
  const limit = AbortSignal.timeout(timeoutMs);
  let response;
  try {
    response = await fetch(path, {
      method,
      headers: {
        Accept: 'application/json, application/problem+json',
        ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
        ...headers,
      },
      body: body === undefined ? undefined : JSON.stringify(body),
      signal: signal ? AbortSignal.any([signal, limit]) : limit,
    });
    const text = await response.text();
    const isJson = /\bjson\b/.test(response.headers.get('Content-Type') ?? '');
    const data = text && isJson ? JSON.parse(text) : null;
    if (!response.ok) throw new ApiError(response.status, data);
    return data;                                 // null with 204
  } catch (error) {
    if (error instanceof ApiError || signal?.aborted) throw error;
    const detail = limit.aborted ? 'The server took too long.' : 'The server could not be reached.';
    throw new ApiError(0, { detail }, { cause: error });
  }
}

// await api('/api/bookings', { method: 'POST', body: { showId, seats },
//                              headers: { 'Idempotency-Key': crypto.randomUUID() } });
```

## TABLE This or that
| Situation | Use | Reason |
| Angular application | HttpClient | Interceptors, testing |
| Small page | fetch with a wrapper | Nothing to install |
| Data that several places need | TanStack Query or resources | Cache, repeat |
| News from the server | Server-sent events | Reconnects by itself |
| Chat, game | WebSocket | Both directions |

## TEXT Level 4: Architect
Serve page and interface under the same address, with a proxy in front. That saves CORS, preflights and difficulties with cookies.

Is an own layer for the front end (BFF) worthwhile? If a page needs eight requests, or if tokens should not be in the browser, yes. It belongs to the team of the interface, otherwise it becomes a bottleneck.

Generate the client from the OpenAPI description. Handwritten addresses in 60 places are the most frequent reason for "works locally".

## TEXT A design decision
Free seats should be up to date while choosing. Option one: ask every two seconds. Option two: events from the server (SSE). Option three: WebSocket.

With 5,000 simultaneous users, option one means 2,500 requests per second, almost all without news. Data only flow in one direction, so a WebSocket would be more than needed. The team chooses option two, and makes sure that the proxy does not collect the events. The final check still takes place when booking, in the database.

## LIST Common mistakes
- Status not checked. Error page read as data. response.ok.
- No time limit. Hangs for ever. AbortSignal.timeout.
- Address put together from text. Special characters. URLSearchParams.
- Content-Type set for FormData. Boundary missing. Leave it out.
- "Error" as the message. Helpless users. Say what to do.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | When does fetch fail? | Network, not the status |
| Working | What does a good request need? | Status, time, cancel |
| Advanced | When is there a preflight? | Method, header, JSON |
| Architect | Polling, SSE or WebSocket? | Direction, load |

## LIST Remember
- A 500 is not an error for fetch.
- Every request gets a time limit.
- One place for all requests.
- Repeat only what may be repeated.
- Same origin saves trouble.

# Questions

## CODE_OUTPUT MEDIUM
What is printed? `fetch` is replaced here by a function that delivers the answer of the service.
```js
const fetch = async () => new Response('{"title":"Seat taken"}', { status: 409 });

try {
  const response = await fetch('/api/bookings', { method: 'POST' });
  const booking = await response.json();
  console.log('booked', booking.id);
} catch {
  console.log('failed');
}
```
ANSWER: `booked undefined`. `fetch` also fulfils its promise with status 409. The body is valid JSON, so there is no exception, and the field `id` simply does not exist.
WHY: The customer would see a confirmation without a booking. The line `if (!response.ok) throw ...` is missing. Such errors are often only noticed when the service is under load, since otherwise it hardly ever answers with an error. Test the error case specifically.

## SCENARIO MEDIUM
Your request works with curl and Postman, but in the browser the console reports: "has been blocked by CORS policy: No 'Access-Control-Allow-Origin' header". What is going on, and what do you do?
ANSWER: The page and the interface have different origins (scheme, host or port). The browser only lets JavaScript read the answer if the server permits it. curl and Postman have no such rule.
- Look at the Network tab: is it the actual request or a preceding `OPTIONS` that fails? Which status? A 401 or 500 without CORS headers looks like a CORS error, although the real cause is a different one.
- Best solution: the same origin. During development with a proxy (`proxy.conf.json` in Angular), in production with nginx or a gateway.
- If it has to be different origins: permit them on the server, precisely. In Spring, `CorsConfigurationSource` with `setAllowedOrigins(List.of("https://shop.example"))`, together with `http.cors(...)`, so that the `OPTIONS` request is not stopped by the login.
- Not a solution: `mode: 'no-cors'` (you get an answer that cannot be read), browser extensions, or `*` for everything.
WHY: CORS does not protect your server but your users: a foreign page should not be able to read data with their login. It loosens a restriction, and does not replace checking of rights.

## CODING MEDIUM
Write `withQuery(path, params)`, which appends parameters to an address: lists become several parameters of the same name, `null` and `undefined` are left out, `0`, `false` and special characters are treated correctly.
ANSWER: Go through the entries, fill `URLSearchParams`, and only append a question mark if there is something.
WHY: `URLSearchParams` takes care of the encoding: `&` and `=` in a film title would otherwise create additional parameters. The check for `null` and `undefined` must not be "falsy", since `page=0` would then disappear. Spring reads several parameters of the same name as a `List`.
EXAMPLE:
```js
export function withQuery(path, params = {}) {
  const query = new URLSearchParams();
  for (const [name, value] of Object.entries(params)) {
    for (const each of Array.isArray(value) ? value : [value]) {
      if (each !== null && each !== undefined) query.append(name, String(each));
    }
  }
  const text = query.toString();
  if (text === '') return path;
  return path + (path.includes('?') ? '&' : '?') + text;
}
// withQuery('/api/films', { title: 'Fast & Furious', page: 0, format: ['2D', '3D'], sort: undefined })
// -> /api/films?title=Fast+%26+Furious&page=0&format=2D&format=3D
```

# Subtopic: Front-end Security (XSS, CSRF, CORS)

# Lesson

## TEXT Big picture
The browser is a place where code from many sources meets: your page, foreign scripts, extensions, and texts written by users. At the same time, it holds the login of the customer. Three abbreviations come up in every interview and are often confused. XSS: foreign code runs in your page. CSRF: a foreign page sends requests with your customer's login. CORS: a rule about who may read answers, and not a protection against the first two. This lesson shows how the attacks work, which defence works against which one, and how several layers together ensure that one mistake does not immediately become a catastrophe. The server side is covered by the topics Spring Security and Microservices.

## TEXT Level 1: Basics
XSS is like a forged notice in the staff room. It hangs there, looks official, and everybody follows it, since whatever hangs in this room is trusted.

CSRF is like a letter that somebody pushes into the pile you sign every morning. You sign out of habit, and the signature is genuine.

CORS is the rule at the counter: information is only given to people on the list. This rule does not prevent anybody from sending in a letter, and it does not notice a forged notice in the staff room either.

## TABLE Key terms
| Term | Meaning | Example |
| Same origin | Scheme, host, port equal | https://shop.example:443 |
| Escaping | Special characters lose their effect | The sign < as text |
| CSP | List of permitted sources | script-src 'self' |
| Nonce | Random value per page | Permits exactly this script |
| HttpOnly | Cookie invisible to scripts | Session |
| SameSite | Send a cookie from foreign pages? | Lax, Strict |
| Clickjacking | Page in an invisible frame | frame-ancestors |

## CODE First example
The same text, inserted in two ways. Only the first one is safe.
```js
const review = 'Great film <img src="x" onerror="alert(document.domain)">';

const safe = document.createElement('p');
safe.textContent = review;                      // shows the characters, runs nothing
document.body.append(safe);

const unsafe = document.createElement('p');
unsafe.innerHTML = review;                      // the browser builds the image and runs onerror
document.body.append(unsafe);

// Addresses are a second way in: textContent does not help here
export function safeUrl(input, base = location.origin) {
  try {
    const url = new URL(input, base);
    return ['http:', 'https:', 'mailto:'].includes(url.protocol) ? url.href : null;
  } catch {
    return null;                                // not an address at all
  }
}
```

## STEPS Level 2: Working knowledge
Against XSS:
1. Insert texts as text. Angular, React and Vue do this by default.
2. Look for the exits: innerHTML, bypassSecurityTrustHtml, dangerouslySetInnerHTML, v-html, document.write, eval. Each needs a reason and a review.
3. If you need HTML from users: clean it with a library such as DOMPurify, directly before inserting it.
4. Check addresses from users: only http and https, never javascript:.
5. Content Security Policy as the second layer. Even inserted code then does not run.

Against CSRF:
6. It only concerns logins that the browser sends along by itself, that is, cookies.
7. SameSite=Lax or Strict on the session cookie. State it, since not every browser has a default.
8. In addition a token: Spring Security sets the cookie XSRF-TOKEN, Angular sends it back as the header X-XSRF-TOKEN.
9. Never change anything with GET.

CORS:
10. Permit exact addresses, and never mirror every incoming one.

Tokens:
11. A session in a HttpOnly cookie cannot be read by scripts. A token in localStorage can be read by any script on the page.

Always: everything the browser checks, the server checks again.

## DIAGRAM Which defence stops what
Foreign text -> Escaping : first layer
Escaping -> CSP : one place forgotten
CSP -> HttpOnly : script runs anyway
HttpOnly -> Your page : session not stolen
Foreign page -> SameSite : cookie is missing
SameSite -> CSRF token : second layer
CSRF token -> Your page : request is genuine

## TEXT Level 3: Advanced
There are three kinds of XSS. Stored: in the database, it hits everybody. Reflected: in the address, it hits whoever clicks on the link. DOM-based: only JavaScript in the browser is involved, for example location.hash into innerHTML, and the server never sees it.

The context decides on the escaping. In HTML, angle brackets are dangerous, in an attribute the quotation mark, in an address the scheme, and in a script practically everything. So never put data into a script block. Use a JSON block of type application/json, in which the sign < is written as \u003c.

A strict CSP uses nonces instead of lists of addresses: script-src 'nonce-...' 'strict-dynamic'. Lists of foreign hosts have often been bypassed, because some host on them offered a script that could be misused. Begin with Content-Security-Policy-Report-Only, and collect reports before switching it on.

Trusted Types make innerHTML refuse normal texts. Then only values that have passed through your cleaning function are accepted. The browser is also learning to clean by itself: setHTML inserts HTML without scripts. In 2026 it arrived in Chrome and Firefox. Check your browsers before relying on it.

SameSite distinguishes by site and not by origin. shop.example and old.shop.example are the same site. An insecure subdomain can therefore still send requests with the cookie. That is why the token remains useful.

If XSS has succeeded, CSRF protection no longer helps, as the code runs in your page and reads the token. HttpOnly only prevents the theft of the cookie, not its use at that moment.

Foreign scripts for statistics or chat have all the rights of your page. Fewer are better. integrity ensures that the content has not been changed.

## CODE Production example
Headers for a page, with a new nonce for each answer. They are the safety net below careful code.
```js
import { randomBytes } from 'node:crypto';

export function securityHeaders({ apiOrigin, reportOnly = false }) {
  const nonce = randomBytes(16).toString('base64');
  const policy = [
    `default-src 'none'`,                                   // nothing is permitted at first
    `script-src 'nonce-${nonce}' 'strict-dynamic'`,
    `style-src 'self' 'nonce-${nonce}'`,
    `img-src 'self' data:`,
    `font-src 'self'`,
    `connect-src 'self' ${apiOrigin}`,
    `form-action 'self'`,                                   // forms cannot send elsewhere
    `base-uri 'none'`,
    `frame-ancestors 'none'`,                               // against clickjacking
  ].join('; ');

  return {
    nonce,                                                  // for <script nonce="...">
    headers: {
      [reportOnly ? 'Content-Security-Policy-Report-Only' : 'Content-Security-Policy']: policy,
      'X-Content-Type-Options': 'nosniff',
      'Referrer-Policy': 'strict-origin-when-cross-origin',
      'Strict-Transport-Security': 'max-age=31536000; includeSubDomains',
      'Permissions-Policy': 'camera=(), microphone=(), geolocation=()',
      'Cross-Origin-Opener-Policy': 'same-origin',
    },
  };
}
```

## TABLE This or that
| Situation | Use | Reason |
| Show text from users | textContent, normal binding | No HTML |
| Formatted text from users | Markdown, then DOMPurify | Cleaned |
| Login for your own page | Session in a HttpOnly cookie | Not readable |
| Interface for foreign apps | Token in the header | No CSRF |
| Uploaded files | Domain of their own | Another origin |

## TEXT Level 4: Architect
Where should the token be? The safest usual form is a server layer (BFF) that keeps the tokens and gives the browser only a session cookie. The recommendations for OAuth in browser applications also name this as the strongest option.

Make the safe way the simple one: a linter rule against innerHTML, one component for formatted text, one place for headers. Then security does not depend on everybody remembering it at every moment.

Plan for the emergency: can you end all sessions with one action, and switch off a foreign script within minutes?

## TEXT A design decision
Reviews should be allowed to contain bold text and links. Option one: permit HTML and filter out dangerous things with a regular expression. Option two: Markdown, converted and then cleaned with DOMPurify. Option three: plain text only.

Filters of one's own with regular expressions are bypassed again and again. The product department insists on links. The team chooses option two, limits the permitted elements to six, sets rel="nofollow ugc noopener" on links, and has CSP as the second layer. The original Markdown is stored, so that a better cleaning also applies to old texts.

## LIST Common mistakes
- Cleaning when saving only. Old data remain dangerous. When displaying.
- CORS taken for a protection. Requests arrive anyway. Check rights.
- Every origin mirrored, with cookies. Data readable by all. Fixed list.
- unsafe-inline in the CSP. Almost without effect. Nonce.
- Button hidden instead of forbidden. Address still works. Server.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is XSS? | Foreign code in your page |
| Working | How do you stop CSRF? | SameSite, token, no GET |
| Advanced | What does a CSP achieve? | Second layer, nonce |
| Architect | Where do you store tokens? | Cookie, BFF, reasons |

## LIST Remember
- Text is text, never HTML.
- Several layers, each for the failure of the previous one.
- CORS permits, it does not protect.
- Cookies: HttpOnly, Secure, SameSite.
- The server has the last word.

# Questions

## CODE_OUTPUT HARD
A page accepts messages from its own domain only, and checks the origin like this. What is printed?
```js
const trusted = origin => origin.startsWith('https://shop.example');

console.log(trusted('https://shop.example'));
console.log(trusted('https://shop.example.attacker.test'));
console.log(trusted('http://shop.example'));
```
ANSWER: `true`, `true`, `false`. The second address belongs to the attacker: `shop.example` is only the beginning of their host name there.
WHY: Origins are always compared as a whole: `origin === 'https://shop.example'`, or with several permitted ones, `new Set([...]).has(origin)`. `endsWith('shop.example')` is wrong as well, since `https://myshop.example` would pass. The same error is found in CORS configurations on the server and in checks of redirect addresses after login.

## MULTIPLE_CHOICE HARD
A service answers every request with `Access-Control-Allow-Origin: <the origin of the request>` and `Access-Control-Allow-Credentials: true`. The session is in a cookie with `SameSite=None`. What is the consequence?
OPTIONS:
( ) None, as the browser forbids this combination
(*) Any foreign page can read data of the logged-in user
( ) Foreign pages can send requests, but not read the answers
( ) Only pages with HTTPS are affected, and these are trustworthy
ANSWER: Mirroring permits everybody. Because cookies are sent along and reading is permitted, a foreign page gets the bookings, the name and the address of the user as soon as they visit it.
WHY: The browser does forbid the combination of `*` with credentials. Mirroring is the "trick" with which this protection is switched off. Correct is a fixed list, and additionally the header `Vary: Origin`, so that caches do not pass on the wrong answer.

## SCENARIO HARD
A customer reports: when opening a certain film, a window with "Your session has expired, please log in" appears and asks for the password. You suspect a manipulated review. What do you do, in which order?
ANSWER: Treat it as a stored XSS attack that is still running.
- Limit: stop displaying reviews (feature flag), or take the affected one off immediately. Save a copy of it as evidence.
- Confirm: look at the review in the database, and find the place in the code where it is inserted as HTML.
- Assess: since when has it been there, how many people have opened the page, where were the data sent?
- Protect users: end the sessions of those affected, ask them to change their password, inform the person responsible for data protection. In the EU, a report to the authority may be due within 72 hours.
- Correct: insert as text, or clean with DOMPurify when displaying. Search for the same pattern in the whole code.
- Second layer: a CSP with nonces would have prevented the script, and `form-action 'self'` the sending of the form elsewhere.
- Test: a review with `<img src=x onerror=...>` as an automatic test.
- Search the existing data for further suspicious texts.
WHY: The order matters: first stop, then understand, then correct. Whoever deletes the review first without saving it loses the most important piece of evidence.

# Subtopic: Web Accessibility (a11y)

# Lesson

## TEXT Big picture
About one person in six lives with a disability, and everybody is limited at times: an arm in plaster, bright sun on the display, a loud train without headphones. Accessible means that all of them can buy a ticket. In the EU, this has also been a legal duty for online shops and many other services since June 2025. The good news: with suitable HTML elements, most of it is already done. This lesson shows what is left: keyboard and focus, names, contrast, messages that are announced, and forms. And it shows how to test this, since automatic tools find only a part, and ten minutes with the keyboard often show more than any report.

## TEXT Level 1: Basics
Think of a cinema building. A ramp next to the stairs helps wheelchair users, and also parents with prams and the person delivering the drinks. The announcement helps those who cannot see the sign, and also everybody who is just looking for their ticket.

If the ramp is planned from the beginning, it costs almost nothing. If it has to be added later, walls must be torn down. That is exactly how it is with pages.

## TABLE Key terms
| Term | Meaning | Example |
| WCAG | International guidelines, levels A to AAA | AA is usual |
| Screen reader | Reads the page aloud | NVDA, VoiceOver |
| Accessible name | What is announced | Book, button |
| Focus | Where the keyboard is | Tab key |
| Live region | Announces changes | role="status" |
| Landmark | Area to jump to | main, nav |
| Contrast | Difference in brightness | 4.5 to 1 |

## CODE First example
Small things that are missing from most pages: jump to the content, visible focus, a name for the icon, an announcement.
```html
<a class="skip" href="#content">Skip to content</a>

<main id="content" tabindex="-1">
  <h1>Choose your seats</h1>

  <button type="button" aria-label="Remove seat 7-2">
    <svg aria-hidden="true" width="16" height="16" viewBox="0 0 16 16"><path d="M3 3l10 10M13 3L3 13" stroke="currentColor"/></svg>
  </button>

  <p role="status" id="message"></p>     <!-- exists from the beginning, the text is added later -->
</main>

<style>
  .skip { position: absolute; left: -999px; }
  .skip:focus { left: 1rem; top: 1rem; }
  :focus-visible { outline: 3px solid #0b57d0; outline-offset: 2px; }
</style>
```

## STEPS Level 2: Working knowledge
Ten minutes of testing for every new page:
1. Put the mouse away. Reach everything with Tab, Shift+Tab, Enter, space bar and arrow keys.
2. Is the focus always visible, and is the order sensible?
3. Open a dialog: is the focus inside it, does Escape close it, and does the focus return afterwards?
4. Zoom to 200 and 400 percent. Is everything still there?
5. Listen with a screen reader: VoiceOver on the Mac (Cmd+F5), NVDA on Windows, free of charge.

Then the tools:
6. axe or Lighthouse in the browser. They reliably find missing names, labels and contrast.

Building:
7. Every field has a label, every image an alt text, every button a name.
8. Never information by colour alone. Taken seats also get a cross.
9. Contrast: text 4.5 to 1, large text and control elements 3 to 1.
10. Errors: in words, at the field, linked, and with the focus on the first one.
11. Changes without a new page: announce them through a live region.
12. Targets of at least 24 by 24 pixels.
13. Set the language of the page: lang on the html element. Otherwise English is read with a German pronunciation.

## DIAGRAM From the page to the ear
HTML -> Accessibility tree : roles, names, states
ARIA -> Accessibility tree : supplements
Accessibility tree -> Screen reader : reads
Screen reader -> Person : speech or Braille
Person -> Keyboard : commands
Keyboard -> HTML : focus, trigger

## TEXT Level 3: Advanced
Where does the name come from? In this order: aria-labelledby, aria-label, then the native way (label, alt, content of the button), and finally title. aria-label replaces the visible text. If they contradict each other, people who control by voice are stuck: they say what they see. So the visible text must be contained in the name.

In single-page applications, the browser no longer announces a change of page. Do this yourself: change the title of the document, and set the focus to the h1 of the new page (with tabindex -1).

Composite elements such as tabs, menus or trees have one stop for the Tab key, and the arrow keys move within them. The ARIA Authoring Practices describe this for each pattern. It is hard to do well, so use finished building blocks, such as those of the Angular CDK.

A combobox, a date selection or a drag-and-drop area of your own is a project of several weeks if it is to be right. For dragging, WCAG 2.2 demands an alternative with simple clicks.

inert makes a part of the page unreachable for focus and screen reader. A dialog opened with showModal does this for everything behind it.

New in WCAG 2.2: the focus must not be covered by fixed bars, targets have a minimum size, a login must not demand a puzzle or remembering without an alternative, and data already entered are not asked for twice.

The European standard EN 301 549 has contained WCAG 2.2 since its version 4.1.1 of September 2026. Legally decisive is the version named in the Official Journal of the EU, so check the current state.

## CODE Production example
Accessibility as a test: the whole purchase with the keyboard, and axe for what a machine can recognise.
```js
import { expect, test } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

test('a ticket can be bought with the keyboard alone', async ({ page }) => {
  await page.goto('/shows/81');

  await page.getByRole('checkbox', { name: 'Seat 7-1' }).focus();
  await page.keyboard.press('Space');
  await expect(page.getByRole('status')).toHaveText('1 seat chosen, 12.50 euros');

  await page.keyboard.press('Tab');
  await expect(page.getByRole('button', { name: 'Book' })).toBeFocused();
  await page.keyboard.press('Enter');

  const dialog = page.getByRole('dialog', { name: 'Confirm booking' });
  await expect(dialog).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(dialog).toBeHidden();
  await expect(page.getByRole('button', { name: 'Book' })).toBeFocused();   // the focus comes back
});

test('no violations that a machine can find', async ({ page }) => {
  await page.goto('/shows/81');
  const { violations } = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21aa', 'wcag22aa'])
    .analyze();
  expect(violations.map(each => `${each.id}: ${each.help}`)).toEqual([]);
});
```

## TABLE This or that
| Situation | Use | Reason |
| "Saved", "3 results" | role="status" | Waits for a pause |
| Error that stops everything | role="alert" | Interrupts immediately |
| Icon without text | aria-label | Needs a name |
| Icon next to text | aria-hidden="true" | Otherwise heard twice |
| Own window | dialog with showModal | Focus, Escape included |

## TEXT Level 4: Architect
Put it where it takes effect many times: in the components of the design system, in templates, in the definition of "finished". Repairing single pages is work without an end.

Automatic checks find perhaps a third to a half of the problems. Test regularly with people who depend on it. An hour with one blind customer changes a team more than any training.

Beware of overlays, scripts that promise accessibility with one line. They do not repair the causes, often disturb screen readers, and are rejected by many associations of those affected.

## TEXT A design decision
The seating plan is a picture made of SVG with 300 clickable rectangles. Option one: make each rectangle focusable. Option two: a separate, simple page for people with screen readers. Option three: checkboxes in rows, designed as a plan, plus a button "best seats".

With option one, you would press Tab 300 times. Separate pages become outdated, and exclude people. The team chooses option three, with arrow keys within the rows. The button "best seats" turns out to be the most popular function among all customers.

## LIST Common mistakes
- outline: none. Focus invisible. focus-visible.
- Only colour for errors. Not recognisable for everybody. Text and icon.
- tabindex greater than 0. Order destroyed. HTML order.
- Live region inserted together with its text. Often not announced. Exists beforehand.
- Only axe is green. Not usable all the same. Test by hand.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you test it quickly? | Keyboard, zoom, axe |
| Working | How do you announce a change? | Live region |
| Advanced | What changes in a single-page app? | Title, focus |
| Architect | How do you anchor it in the team? | Components, people, tests |

## LIST Remember
- Put the mouse away.
- Everything has a name.
- Focus visible, order sensible.
- Never colour alone.
- Tools find half, people the rest.

# Questions

## CODE_OUTPUT HARD
Under which name does a screen reader announce each of the three buttons?
```html
<button>Delete</button>
<button aria-label="Delete booking 4711">Delete</button>
<button title="Delete"><svg aria-hidden="true"></svg></button>
```
ANSWER: "Delete", "Delete booking 4711", "Delete".
WHY: The content is the name as long as nothing stronger is stated. `aria-label` replaces the content completely. In the third case, there is neither a label nor readable content, so `title` is used as the last resort. Do not rely on `title`: it is not visible on touch devices and with the keyboard. In a list with 20 bookings, the second version is the best, since a list of 20 buttons called "Delete" helps nobody. The visible word is contained in the name, which matters for voice control.

## MULTIPLE_CHOICE MEDIUM
After saving, "Booking saved" appears at the top of the page for a short time. Screen readers say nothing. What is the best correction?
OPTIONS:
( ) Set the focus to the message, so that it is read out
( ) `aria-label="Booking saved"` on the save button
(*) An element with `role="status"` that is always on the page, and into which the text is written
( ) `role="alert"` with a sound
ANSWER: `role="status"` announces changes to its content as soon as the person has finished what they are doing. The focus remains where it is.
WHY: The element should exist before the text arrives, as otherwise some screen readers miss the change. Moving the focus would tear people out of their work, and is only right if they have to react. `role="alert"` interrupts immediately, and belongs to serious errors. In addition, the message should not disappear after two seconds, because not everybody reads that quickly.

## SCENARIO MEDIUM
Your online shop receives a letter: a blind customer cannot complete the purchase, and refers to the European Accessibility Act. The team has two weeks. How do you proceed?
ANSWER: First the purchase, then the rest, and communicate openly.
- Answer the customer, thank them, and offer a way that works immediately, for example by telephone. Ask at which point they got stuck, and with which screen reader.
- Go through the purchase yourself with the keyboard and NVDA or VoiceOver. Run axe on every step.
- Sort by effect: whatever stops the purchase comes first (button without a name, field without a label, dialog without focus), then obstacles, then blemishes.
- Correct it in the shared components, since this improves many pages at once.
- Have it tested by the customer or by another person affected.
- Secure it: tests of the purchase by keyboard and axe in the pipeline.
- In parallel, clarify legally with the responsible department: the law applies to online shops for consumers, with exceptions for very small service providers. An accessibility statement with known gaps and a contact address is part of it.
- Afterwards, a plan with dates for the remaining pages.
WHY: Two weeks are enough for the purchase, but not for everything. A prioritised list with dates is more credible, also towards an authority, than the promise that everything will be fine.

# Subtopic: Front-end Build Tools and Package Managers

# Lesson

## TEXT Big picture
You write TypeScript in 400 files, with styles per component and 30 libraries. The browser wants few, small files in plain JavaScript. Build tools stand in between: they translate, combine, leave out what is not used, and give the files names that can be stored for a year. A package manager fetches the libraries, together with their libraries, which quickly makes 800 packages from strangers. That is why this lesson has two halves: how a build works and what to look out for, and how to deal with foreign code that is executed on your computer. For Java developers there are clear parallels with Maven, and some dangerous differences.

## TEXT Level 1: Basics
Think of moving house. You have hundreds of things in many rooms. The removal company packs them in boxes, leaves out what is broken, and writes on each box what is inside. The most important things go into the first box, and what you only need in winter comes later.

The package manager is the order list for furniture. You order a table, and with it come screws, glue and a tool, from five suppliers you do not know. Most are honest. But you let all of them into your house.

## TABLE Key terms
| Term | Meaning | Compared with Maven |
| package.json | Dependencies, scripts | pom.xml |
| Lock file | Exact versions of everything | No direct counterpart |
| node_modules | Loaded packages per project | ~/.m2, but local |
| devDependencies | Only for building and testing | Scope test, plugins |
| Bundler | Combines files | No counterpart |
| Source map | From the packed code to the source | Line numbers in class files |
| Workspace | Several packages in one repository | Multi-module project |

## CODE First example
A project description with everything a pipeline needs: fixed tool versions, one command per task.
```json
{
  "name": "ticket-shop",
  "private": true,
  "type": "module",
  "engines": { "node": ">=24" },
  "packageManager": "npm@12.2.3",
  "scripts": {
    "dev": "vite",
    "check": "tsc --noEmit && eslint .",
    "test": "vitest run",
    "build": "npm run check && vite build"
  },
  "dependencies": {
    "dompurify": "^3.5.2"
  },
  "devDependencies": {
    "eslint": "^10.17.0",
    "typescript": "^7.1.2",
    "vite": "^8.4.6",
    "vitest": "^5.1.2"
  }
}
```

## STEPS Level 2: Working knowledge
Every day:
1. npm ci in the pipeline and after fetching foreign changes. npm install only to change something.
2. The lock file belongs in Git, node_modules does not.
3. npm outdated shows newer versions, npm why explains why a package is there.
4. npx starts a tool of the project. Careful with unknown names: npx also downloads and runs.

What the build does:
5. Translate: TypeScript to JavaScript, new language to older, if necessary.
6. Bundle: from the entry point along all imports.
7. Leave out unused exports (tree shaking). This only works with import and export.
8. Divide: import() creates a separate file that is loaded when needed.
9. Reduce, and give names with a hash: main-4f3a91.js.

Look into the result:
10. How large is it, and what does it contain? Every tool has an analysis. The surprise is usually one library for one function.

New package? Ask first:
11. Does the platform already have it? How many packages come along? Who maintains it, when was the last version? Is the name spelled correctly?

## DIAGRAM From the source to the browser
Entry point -> Module graph : follow imports
Packages -> Module graph : from node_modules
Module graph -> Translate : types removed
Translate -> Leave out : unused exports
Leave out -> Files with hash : divided
Files with hash -> Browser : stored for a year

## TEXT Level 3: Advanced
During development, Vite delivers the files almost unchanged, since browsers understand modules. Only changed ones are exchanged (hot module replacement). For production it bundles. Since version 8, it uses Rolldown for this, written in Rust. Angular uses esbuild and Vite below its own commands. Webpack is still found in many older projects.

Tree shaking fails if a module does something when loading, for example registers itself globally. Then it must stay. The field sideEffects: false in the package.json of a library promises that this is not the case.

npm looks for the versions differently from Maven. Several versions of the same library may exist side by side. This avoids conflicts, but makes the bundle larger, and with libraries such as Angular or React, two copies lead to strange errors. peerDependencies say: the application should bring this along.

Values such as import.meta.env.VITE_API_URL are inserted as text when building. Consequence one: everything with this prefix can be read by everybody. Consequence two: one build per environment, which contradicts "build once". Better is a small configuration file loaded at the start.

Attacks through packages are now an everyday matter. In September 2025, an attacker took over the account of a maintainer and published malicious versions of packages such as chalk and debug. Shortly afterwards, a worm called Shai-Hulud spread by itself through stolen access data. For a long time, scripts of packages ran on installing. Since npm 12 (July 2026), they are blocked until you permit them with npm approve-scripts. pnpm had already introduced this earlier. In addition, let new versions mature for a few days: the setting min-release-age.

## CODE Production example
Settings that prevent most supply chain attacks, and a check in the pipeline.
```yaml
# .github/workflows/frontend.yml
name: frontend
on: [pull_request]
permissions:
  contents: read
jobs:
  build:
    runs-on: ubuntu-latest
    timeout-minutes: 10
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-node@v7
        with:
          node-version: 24
          cache: npm
      - run: npm ci --ignore-scripts          # exactly the lock file, nothing is executed
      - run: npm audit signatures             # do the packages really come from the registry?
      - run: npm audit --omit=dev --audit-level=high
      - run: npm run build
      - run: node scripts/check-size.mjs dist 200   # at most 200 kB compressed, otherwise red

# .npmrc in the project
#   save-exact=true
#   min-release-age=7            (days: malicious versions are usually discovered by then)
```

## TABLE This or that
| Situation | Use | Reason |
| New project without a framework | Vite | Quick, few settings |
| Angular application | Its own commands | Everything adjusted |
| Many packages in one repository | pnpm with workspaces | Saves space, strict |
| Normal project | npm | Already there |
| Publish a library | Small build with types | No bundle for others |

## TEXT Level 4: Architect
Every dependency is a colleague you have not met. Keep a list of what is permitted, use an own registry as a proxy, and let a tool such as Renovate raise versions in small steps. A project that is updated once a year needs weeks for it.

Several front ends in one repository, or one each? Shared components speak for one repository with workspaces and a tool that only builds what is affected. Independent teams with their own release dates speak for separate ones.

Micro front ends solve a problem of organisation, not of technology. With fewer than about five teams, they cost more than they bring.

## TEXT A design decision
The bundle has grown to 1.4 megabytes. Option one: a faster bundler. Option two: divide by pages and load later. Option three: look at what is inside.

A bundler does not make the content smaller. The analysis shows: a date library with all languages (290 kB), an icon collection of which 12 are used (410 kB), and an editor that only the administration needs (380 kB). The team does option three, and then option two for the administration. The result is 310 kB, and a limit in the pipeline keeps it there.

## LIST Common mistakes
- npm install in the pipeline. Other versions. npm ci.
- Secret in a VITE_ variable. Public. On the server.
- Library for one function. Large bundle. Platform.
- Lock file deleted when there are conflicts. Everything changes. Resolve it with npm install.
- Never updated. Large jump. Small steps.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does a bundler do? | Combine, reduce, divide |
| Working | npm install or npm ci? | Lock file, repeatable |
| Advanced | Why does tree shaking fail? | Side effects, old modules |
| Architect | How do you protect against malicious packages? | Scripts, age, proxy |

## LIST Remember
- The lock file is part of the code.
- Look into the bundle.
- Whatever is in the bundle is public.
- Foreign code runs with your rights.
- Fewer packages, fewer worries.

# Questions

## CODE_OUTPUT MEDIUM
What is printed when `main.js` is started?
```js
// counter.js
console.log('load');
export let count = 0;
export function add() { count++; }

// a.js
import { add } from './counter.js';
add();

// main.js
import './a.js';
import { count, add } from './counter.js';
add();
console.log(count);
```
ANSWER: `load`, then `2`.
WHY: A module is only executed once, no matter how many files import it. All of them share the same state. In addition, `count` in `main.js` is not a copy but a live connection to the variable: after `add()`, it has the new value. Assigning to it from outside (`count = 5`) is an error. Bundlers keep these rules. If a package appears twice in different versions, however, there are two states, and this is the cause of errors such as "two copies of React".

## MULTIPLE_CHOICE MEDIUM
In a Vite project, a key for a paid map service is in `.env` as `VITE_MAP_SECRET`. `.env` is not in Git. Is the key safe?
OPTIONS:
( ) Yes, since `.env` is not in Git
( ) Yes, as the bundler encrypts the values when reducing
(*) No, the value is written into the JavaScript file, and every visitor can read it
( ) Only if the source maps are switched off
ANSWER: Variables with the prefix `VITE_` are inserted into the bundle as text. The prefix exists precisely so that you notice this.
WHY: Secrets belong on the server: the page asks your own service, which adds the key. For keys that must be in the browser by design, as with many map services, limit them with the provider to your domain and to single functions, and set an upper limit for costs. If the key has already been published, change it. Removing it is not enough.

## SCENARIO MEDIUM
After changing to npm 12, the pipeline is green, but at runtime the package `canvas`, which draws tickets as images, reports: "Cannot find module '../build/Release/canvas.node'". What has happened, and what do you do?
ANSWER: npm 12 no longer runs the installation scripts of packages by default. Packages that load or compile a native part when installing are then incomplete.
- Show what was blocked: `npm approve-scripts --allow-scripts-pending`.
- Check each one: do we need it, is the source known, what does the script do?
- Permit only the necessary ones with `npm approve-scripts canvas`, then run `npm rebuild canvas`. The list `allowScripts` is stored in `package.json` with the version, and is reviewed in the pull request like code.
- Do not switch the protection off globally.
- In the pipeline, do not use `--ignore-scripts` for this project any more, or run the permitted script separately, since otherwise it would remain blocked there.
- Test: call the tool once in the pipeline, so that such a thing is noticed when building and not in production.
WHY: Malicious packages have mainly used these scripts, because they run as soon as something is installed, with access to all files and keys of the user. Usually only a handful of packages need them, so that a short list is not much work.

# Subtopic: Web Performance Optimization

# Lesson

## TEXT Big picture
People do not wait. If a page takes too long, they leave, and they do not tell you why. Speed is therefore not a matter for specialists, but part of the product. The good thing is that it can be measured, and that the same few causes are behind most slow pages: images that are too large, too much JavaScript, waiting for the server, and content that jumps. This lesson explains the three measured values that have become the standard, how to find the real cause instead of guessing, and which measures have the greatest effect. And it shows how to make sure that a fast page is still fast in a year's time.

## TEXT Level 1: Basics
Think of a restaurant. Three things decide whether you are satisfied. How quickly is the first dish on the table? Does the waiter react when you raise your hand? And does somebody pull away your plate just as you are reaching for it?

These are the three values: loading, reacting, stability. A good kitchen first brings bread and water, and not everything at once after an hour. A page does the same: the important thing first, the rest afterwards.

## TABLE Key terms
| Term | Meaning | Good value |
| LCP | Largest content is visible | Up to 2.5 seconds |
| INP | Reaction to a click | Up to 200 milliseconds |
| CLS | How much things jump | Up to 0.1 |
| TTFB | First byte from the server | Up to 0.8 seconds |
| Field data | Measured with real users | 75th percentile |
| Lab data | Measured on one computer | Lighthouse |
| Render-blocking | Must be there before anything is shown | CSS in the head |

## CODE First example
The head of a page and its most important image: load the right thing first, and everything else later.
```html
<head>
  <meta charset="utf-8">
  <title>Cinema Metropolis</title>
  <link rel="preload" href="/fonts/inter.woff2" as="font" type="font/woff2" crossorigin>
  <link rel="stylesheet" href="/main-7c1e.css">
  <script type="module" src="/main-4f3a.js"></script>          <!-- does not block -->
</head>
<body>
  <!-- The largest image: immediately, with priority, never lazy -->
  <img src="/img/hero-800.avif" alt="Tonight: Metropolis with live music" width="800" height="450"
       srcset="/img/hero-400.avif 400w, /img/hero-800.avif 800w, /img/hero-1600.avif 1600w"
       sizes="100vw" fetchpriority="high">

  <!-- Everything further down: only when it is nearly visible -->
  <img src="/img/alien-400.avif" alt="Poster: Alien" width="400" height="600" loading="lazy">
</body>
```

## STEPS Level 2: Working knowledge
First measure:
1. Real users: Search Console, or the library web-vitals in your own page.
2. On your computer: Lighthouse and the Performance tab, with a throttled processor and network. Your computer is much faster than the phone of a customer.
3. Find out what the LCP element is, and which part of the time is the longest: server, discovering, loading, or displaying.

Loading (LCP):
4. Images in AVIF or WebP, in the right size. Do not load the main image lazily.
5. Divide JavaScript by pages. Remove what nobody uses.
6. Compress with Brotli, HTTP/2 or 3, CDN near the user.

Reacting (INP):
7. No task over 50 milliseconds. Divide, move to a worker, or let the server do it.
8. First show the reaction, then do the work.

Stability (CLS):
9. width and height for images, reserved space for advertising and notices.
10. A fallback font of similar size, so that text does not jump.

Store:
11. Files with a hash in the name: a year, immutable. The HTML: no-cache, so that it is always asked for.

Finally: measure again, and compare with the beginning.

## DIAGRAM Where the time goes until LCP
Click -> Server : TTFB
Server -> HTML : first byte
HTML -> Discover the image : preload helps
Discover the image -> Load the image : size, format
Load the image -> Display : JavaScript blocks
Display -> LCP : largest content visible

## TEXT Level 3: Advanced
Why the 75th percentile? The average hides those who are badly off. If three quarters of the visits are good, the page counts as good.

INP measures all interactions of a visit and reports one of the slowest. It consists of three parts: waiting until the thread is free, your handler, and drawing. Often it is not the handler that is slow, but a foreign script that is running at that moment, or a huge DOM that has to be recalculated.

An image that is only created by JavaScript or stated in CSS is discovered late, as the browser does not see it when reading the HTML. This is the most common reason for a bad LCP in single-page applications. preload, or server-side rendering, solves this.

preload, preconnect and fetchpriority shift the order. Whoever gives everything priority gives nothing priority. Two or three at most.

Next page: Speculation Rules let the browser prepare probable pages in advance, which then appear immediately. Chrome-based browsers support this, others ignore it. The page cache of the browser (bfcache) makes "back" immediate, as long as nothing prevents it, for example an unload listener.

Lists: content-visibility: auto with contain-intrinsic-size saves the calculation of invisible areas.

Angular: load pages with loadComponent, parts with @defer, images with NgOptimizedImage. Change detection with signals or OnPush only touches what has changed.

Lab values and field values differ. INP needs real clicks, and lazy loading, caches and devices are different in reality. Optimise by the field, and search for causes in the lab.

## CODE Production example
Measure what users really experience, without a library: values are collected and sent once when leaving the page.
```js
export function observeVitals(send) {
  const vitals = { lcp: 0, cls: 0, slowest: 0 };

  const observe = (type, handle, options = {}) => {
    if (!PerformanceObserver.supportedEntryTypes.includes(type)) return;
    new PerformanceObserver(list => list.getEntries().forEach(handle)).observe({ type, buffered: true, ...options });
  };

  observe('largest-contentful-paint', entry => { vitals.lcp = entry.startTime; });

  let session = { value: 0, first: 0, last: 0 };               // CLS: the worst group of shifts
  observe('layout-shift', entry => {
    if (entry.hadRecentInput) return;                          // the user has caused it
    const continues = entry.startTime - session.last < 1000 && entry.startTime - session.first < 5000;
    session = continues
      ? { ...session, value: session.value + entry.value, last: entry.startTime }
      : { value: entry.value, first: entry.startTime, last: entry.startTime };
    vitals.cls = Math.max(vitals.cls, session.value);
  });

  // Simplified: the slowest interaction. The library web-vitals calculates INP exactly.
  observe('event', entry => {
    if (entry.interactionId) vitals.slowest = Math.max(vitals.slowest, entry.duration);
  }, { durationThreshold: 40 });

  let sent = false;
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState !== 'hidden' || sent) return;
    sent = true;
    send({ page: location.pathname, lcp: Math.round(vitals.lcp),
           cls: Number(vitals.cls.toFixed(3)), slowest: Math.round(vitals.slowest) });
  });
}
// observeVitals(data => navigator.sendBeacon('/vitals', JSON.stringify(data)));
```

## TABLE This or that
| Situation | Use | Reason |
| Main image appears late | preload, fetchpriority | Discovered earlier |
| Large library, rarely needed | import() on demand | Not in the first bundle |
| Page the same for all | Static, CDN | No waiting for the server |
| Heavy calculation | Worker or server | Thread stays free |
| Long list | Pages or content-visibility | Less layout |

## TEXT Level 4: Architect
Agree on a budget: so many kilobytes of JavaScript, this LCP on a medium phone. It is checked in the pipeline, and whoever exceeds it must take something else out. Without a budget, speed is lost in small steps, and nobody was responsible.

Foreign scripts are often the largest item: statistics, advertising, chat, tests. Each needs an owner in the company and an expiry date.

Connect speed with figures that count: how many visitors complete the purchase at 2 seconds, and how many at 5? Your own data convince more than any study.

## TEXT A design decision
The programme page has an LCP of 4.8 seconds. Option one: rewrite it with another framework. Option two: a larger server. Option three: measure where the time goes.

The breakdown: server 0.4, discovering the image 2.1, loading 1.9, displaying 0.4 seconds. The image is only inserted by JavaScript, and has 1.8 megabytes. The team chooses option three: the image in the HTML, AVIF in suitable sizes, high priority. One day of work, 1.9 seconds. A larger server would have saved 0.2 seconds at most.

## LIST Common mistakes
- Optimised without measuring. No effect. Look first.
- loading="lazy" on the main image. Later LCP. Only below.
- Tested only on your own computer. Too optimistic. Throttle, field.
- index.html stored for a year. Old version. no-cache.
- Spinner instead of speed. Still slow. Remove the cause.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which values do you know? | LCP, INP, CLS |
| Working | How do you deliver images? | Format, size, priority |
| Advanced | Why is INP bad? | Long tasks, thread, DOM |
| Architect | How does a page stay fast? | Budget, field data, owners |

## LIST Remember
- Measure, change, measure.
- The important thing first.
- Less JavaScript beats faster JavaScript.
- Reserve space for everything that comes later.
- Real users decide.

# Questions

## CODE_OUTPUT HARD
The window is 800 pixels high. A block over the full width, 400 pixels high, is at the very top. A notice inserted later pushes it down by 200 pixels. How large is the shift value for CLS?
```js
const impact = (400 + 200) / 800;      // area touched before and after
const distance = 200 / 800;            // how far it moved
console.log(impact * distance);
```
ANSWER: `0.1875`. This single shift is already above the limit of 0.1 for a good value.
WHY: The value multiplies the affected share of the window by the distance, relative to the larger side of the window (here it is assumed to be the height). Solutions: reserve the space for the notice from the beginning (`min-height`), lay it over the content (`position: fixed`), or only show it after a click. Shifts within 500 milliseconds after an input do not count, since the user expects a change then.

## MULTIPLE_CHOICE MEDIUM
Your files are called `index.html`, `main-4f3a91.js` and `style-7c1e02.css`. The hash changes with the content. Which settings for `Cache-Control` are right?
OPTIONS:
( ) All with `max-age=3600`
( ) All with `no-store`, so that nobody sees anything outdated
( ) `index.html` with `max-age=31536000`, the others with `no-cache`
(*) `index.html` with `no-cache`, the others with `max-age=31536000, immutable`
ANSWER: The files with a hash never change, so they may be stored for a year. `index.html` refers to the current names and must therefore be checked each time.
WHY: `no-cache` does not mean "do not store", but "ask before using". With an unchanged file, the server only answers with 304. A stored `index.html` would refer to files that perhaps no longer exist, and the page would remain blank. For this reason, also keep the files of the previous version on the server for some time, since open tabs still load parts of it.

## SCENARIO HARD
The filter of the film list reacts sluggishly: INP is 620 milliseconds at the 75th percentile, but on your computer everything is quick. How do you proceed?
ANSWER: Make it reproducible first, then find the part that takes the time.
- Field data by device and page: which interaction is affected? The library web-vitals names the element and the three parts (waiting, handler, drawing).
- Performance tab with the processor slowed down six times, record a click on the filter. Tasks over 50 milliseconds are marked.
- Waiting is long: something else occupies the thread, often a foreign script or hydration. Load it later or remove it.
- Handler is long: look at which function. Filter in the service or in a worker, do not calculate anew for every key (debounce), do not copy large lists several times.
- Drawing is long: too many elements. Show 50 instead of 2,000, `content-visibility: auto`, no alternating reading and writing of the layout.
- Give feedback immediately: change the button at once, and update the list in the next task.
- Compare again after delivery in the field data. Because of the period of 28 days, public figures only react slowly, so use your own measurement.
- Secure it: a budget for long tasks in the pipeline, on a slowed-down processor.
WHY: Phones of the medium price class are several times slower than a developer's computer. "It is quick here" is no measured value.
