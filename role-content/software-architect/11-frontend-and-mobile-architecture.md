# Topic: Frontend and Mobile Architecture

# Lesson

## TEXT Big picture
For users, the interface is the system. They judge it by how fast it appears, whether it reacts, and whether it works in a tunnel. For a long time architects drew one box called "UI" and spent their time on the servers. Today much of the logic runs on devices that the company does not control: old phones, slow networks, app versions from last year. That calls for the same care as a server: structure, borders between teams, failures and security.

## TEXT Level 1: Basics
Think of a supermarket. Customers do not see the warehouse. They see the entrance, the shelves and the checkout. If the door sticks, they go elsewhere, however good the warehouse is.

The interface is entrance, shelves and checkout in one. Part of it is prepared in advance, part of it arises only when the customer is there.

Our example is a supermarket chain with a web shop and an app for its delivery drivers.

## TABLE Key terms
| Term | Meaning | In the supermarket |
| Client | The program on the user's device | Browser, driver app |
| Server-side rendering | The server sends the finished page | Offers of the week |
| Single-page application | One page that draws itself again and again | The shopping basket |
| Micro frontend | A part of the interface owned by one team | Checkout team |
| Offline-first | Works on the device, syncs later | Delivery in a basement |
| BFF | A server part made for one interface | API only for the driver app |

## STEPS Level 2: Working knowledge
Questions before the first line of code:
1. Who uses it, on which devices, with which network?
2. Must search engines find it?
3. How fresh must the data be, and how much depends on the user?
4. What must work without a network?
5. How many teams work on it, and how often do they release?
6. Is a website enough, or does it need functions of the phone?
7. How do we measure what real users experience?

## DIAGRAM Two interfaces, one company
Customer -> Web shop : browser
Driver -> Driver app : phone
Web shop -> Shop BFF : fits the pages
Driver app -> Driver BFF : fits the tours
Shop BFF -> Order service : orders
Driver BFF -> Order service : deliveries
Shop BFF -> Product service : products, prices

## TEXT Level 3: Advanced
Never trust the client. Everything in the browser or app can be read and changed. A hidden button is no protection, and a price that the browser sends is only a suggestion. Rights and rules are always checked on the server; on the client they serve comfort.

A website is renewed at the next visit. An app stays on the phone as long as the user likes. So the server must serve old app versions for months, and the app needs a way to say "please update" from its first version on.

State is the main source of errors in interfaces. Separate what belongs to the server, such as prices, from what belongs only to the screen, such as an open menu. The first is a copy that gets old, the second is not.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Why does the page appear so slowly, and where should it be built? | Rendering and web performance |
| How can several teams work on one interface? | Micro frontends |
| How does an app work without a network? | Mobile and offline-first apps |

## TEXT Level 4: Architect
Technology in the frontend changes faster than on the server. Protect what is valuable: keep business rules and the calls to the server in plain code, away from the framework. Then a change of framework costs weeks and not years.

A shared design system saves more than a shared framework. Buttons, forms, colours and texts that are the same everywhere help users and teams. It needs an owner and time, like any product.

Accessibility belongs in the design from the beginning. Operation by keyboard, contrast and texts for screen readers cost little if they are in the shared components, and much if they are added later. In many countries they are required by law.

## TEXT A design decision
The drivers need an app. Option one: a website that is adapted to the phone. Option two: one app each for Android and iOS. Option three: one app from common code for both.

The company chooses option three. The website would be cheapest, but drivers have no network in basements and need the scanner and background sync. Two separate apps would need two teams for only 600 drivers, who all get phones from the company. If the company gave everybody the same Android device, a single native app would be the simplest way.

## LIST Common mistakes
- Testing only on the developer's new phone. Customers have older ones. Measure real users.
- Checking rights only in the interface. Anybody can call the API directly. Check on the server.
- One general API for all interfaces. Each loads too much. Cut it for the screens.
- Business rules in the components. They are copied to each interface. Keep them in one place.

## LIST Remember
- For users, the interface is the system.
- Nothing on the client can be trusted.
- Old app versions live for a long time.
- Separate server data from screen state.
- Measure with real devices and networks.
- Accessibility belongs in the shared components.

# Subtopic: Rendering and web performance

# Lesson

## TEXT Big picture
Rendering means turning data into a page that can be seen. It can happen on the server, in the browser, or long before at build time. In the early web, the server always sent finished pages. Then single-page applications moved the work into the browser: comfortable to use, but the first view got slower, because much code has to be loaded first. Today the two are mixed. The architect decides for each page where it is built, because this determines speed, cost and how well search engines find it.

## TEXT Level 1: Basics
Think of furniture. You can buy a finished table: heavy to deliver, but ready at once. You can get a kit: delivery is quick, but you build for an hour before you can eat. Or the shop keeps the most popular tables ready in the window.

The finished table is rendering on the server, the kit is rendering in the browser, and the window is a page built in advance.

Our example is the web shop of a supermarket chain.

## TABLE Key terms
| Term | Meaning | Small example |
| CSR | The browser builds the page | Empty page, then the basket |
| SSR | The server builds it per request | Search results |
| Static generation | Built before anyone asks | Recipes |
| Hydration | Code makes a finished page usable | The button now reacts |
| LCP | When the largest content is visible | Good: up to 2.5 seconds |
| INP | How quickly the page reacts to input | Good: up to 200 ms |
| CLS | How much the content jumps | Good: up to 0.1 |

## CODE First example
What the browser receives first. With the kit, there is nothing to see until the script is loaded and has fetched the data. With the finished page, the customer sees the product at once.
```html
<!-- Rendering in the browser: the first answer is almost empty -->
<body>
  <div id="app"></div>
  <script src="/app.js"></script>
</body>

<!-- Rendering on the server: the content is already there -->
<body>
  <main>
    <h1>Tomatoes, 500 g</h1>
    <p>1.99</p>
    <button>Add to basket</button>
  </main>
  <script src="/product.js" defer></script>
</body>
```

## STEPS Level 2: Working knowledge
From a slow page to a quick one:
1. Measure real users, separated by phone and computer. Look at the 75th percentile, not the average.
2. Find out which of the three figures is bad: visible late, reacts late, or jumps.
3. Visible late: is it the server, the size of the main picture, or a script that blocks?
4. Reacts late: find long tasks in the script and split or remove them.
5. Jumps: reserve space for pictures, advertisements and late content.
6. Load code only for the page that needs it.
7. Set limits, for example 170 KB of script for the start page, and check them in the build.

The three figures are called Core Web Vitals. Google uses them to describe the experience on a page.

## DIAGRAM The way to a visible page
Browser -> CDN : asks for the page
CDN -> Server : only if not stored
Server -> Product service : data
CDN -> First view : HTML and CSS
First view -> Script loaded : in the background
Script loaded -> Usable page : hydration

## TEXT Level 3: Advanced
Hydration has a cost. The page looks ready, but a tap has no effect until the script has run. On a weak phone this gap may last seconds. Ways out: send less script, make only the interactive islands of a page alive, or wake up parts only when they are seen or touched.

With rendering on the server, the time until the first byte grows, because the server waits for data. Streaming helps: the frame and the main content are sent at once, slow parts such as recommendations follow in the same answer.

Requests in a row are the most common hidden brake. The page loads a script, which loads the user, then the basket, then the prices. With 100 ms per round trip on a mobile network, half a second is lost with nothing calculated. Load at the same time, or collect the data on the server.

Pages from a shared cache must not contain anything personal. Otherwise one customer sees the basket of another. Keep the page general, and load name and basket separately.

Rendering on the server also means running a server: it needs capacity, monitoring and protection. A page built in advance needs none of this and hardly ever fails.

Measurements in the laboratory and from real users differ. The laboratory is good for comparing two versions. Only real users tell you how it is on an old phone in a train.

## CODE Production example
Measuring real users with the web-vitals library. It is better than a test on your own computer, because it shows devices and networks as they are. The data is collected and sent once when the page is left; sendBeacon does not hold up the next page. Page type and device kind have few values, so the results can be grouped.
```typescript
import { onCLS, onINP, onLCP, type Metric } from 'web-vitals';

const waiting = new Map<string, number>();

function remember(metric: Metric): void {
  waiting.set(metric.name, metric.value); // later values replace earlier ones
}

function send(): void {
  if (waiting.size === 0) {
    return;
  }
  const body = JSON.stringify({
    page: document.body.dataset['pageType'] ?? 'unknown', // "product", never the full address
    device: matchMedia('(pointer: coarse)').matches ? 'touch' : 'desktop',
    values: Object.fromEntries(waiting),
  });
  waiting.clear();
  navigator.sendBeacon('/measurements', body);
}

onLCP(remember);
onINP(remember);
onCLS(remember);

document.addEventListener('visibilitychange', () => {
  if (document.visibilityState === 'hidden') {
    send();
  }
});
```

## TABLE This or that
| Aspect | In the browser | On the server | Built in advance |
| First view | Slow | Quick, if data is quick | Very quick |
| Fresh data | Yes | Yes | As old as the build |
| Search engines | Uncertain or later | Good | Very good |
| Operation | Files only | Servers under load | Files only |
| Choose when | Behind a login, much interaction | Fresh and public | Same for all, changes rarely |

## TEXT Level 4: Architect
Decide per page and not for the whole product. Recipes are built in advance, product pages come from the server with a short time in the cache, the basket lives in the browser. One framework can often do all three.

Weigh the operation against the benefit. For an internal tool with 200 users on good computers, rendering in the browser is the simplest solution, and nobody needs search engines there.

Foreign scripts are the greatest danger to good figures: advertising, statistics, chat windows, tests of variants. Each comes with a good reason, and together they cost more than the shop itself. Give each an owner, a benefit and a limit, and look at the list every quarter.

Speed is lost gradually. Without a limit in the build, a page grows a little with each release. Treat the limit like a failing test, and let the product manager decide what is removed if something new is to come in.

## DIAGRAM Different pages, different ways
CDN -> Recipes : built in advance
CDN -> Product pages : cached 60 seconds
Product pages -> Render server : when expired
Basket -> Shop API : from the browser
Product pages -> Basket : add product
Real user figures -> Limits in the build : adjust
Product pages -> Real user figures : measured
Basket -> Real user figures : measured

## TEXT A design decision
The product pages appear on phones only after 5 seconds. They are built in the browser. Option one: faster servers. Option two: move the whole shop to rendering on the server. Option three: only the public product and category pages are rendered on the server and cached for a minute; basket and account stay as they are.

The team chooses option three. Faster servers hardly help, because the time is lost with the script on the phone. Moving everything would take months, and pages behind the login gain little. Prices may be one minute old; the checkout always asks for the current one. If prices changed every second, as on a stock exchange, they would be loaded separately.

## LIST Common mistakes
- Looking at averages. The quarter with old phones disappears. Use the 75th percentile.
- Loading the main picture late on purpose. It is the most important content. Load it first, and only those further down later.
- Personal data in a cached page. Others see it. Separate general from personal.
- Everything in one script file. The start page loads the whole shop. Split by page.
- Optimising once. A year later it is slow again. Set a limit in the build.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Server or browser rendering? | First view, interaction, search engines |
| Working | A page is slow. How do you proceed? | Real users, which figure, cause |
| Advanced | What is the problem with hydration? | Visible but dead, less script, islands |
| Architect | One way for the whole shop? | Per page, operation, limits, owners |

## LIST Remember
- Decide per page where it is built.
- Visible is not the same as usable.
- Look at the 75th percentile of real users.
- Requests in a row cost more than big ones.
- Nothing personal in a shared cache.
- Foreign scripts need an owner and a limit.
- Limits in the build keep a page quick.

# Questions

## THEORY EASY
What is the difference between rendering on the server, in the browser and in advance?
ANSWER: On the server, the finished page is built for each request; the first view is quick and the data fresh, but servers are needed. In the browser, an almost empty page and a script are sent; it feels smooth afterwards, but the first view comes later. In advance, the page is built once and delivered as a file; that is the quickest and most robust way, but the content is as old as the build. I choose per page.
WHY: The usual mistake is to choose one way for the whole product. A recipe, a search and a basket have different needs.

## THEORY MEDIUM
What do LCP, INP and CLS measure, and which values count as good?
ANSWER: LCP is the time until the largest content is visible; good is up to 2.5 seconds. INP describes how quickly the page reacts to inputs during the whole visit; good is up to 200 milliseconds. CLS measures how much content jumps unexpectedly; good is up to 0.1. They are judged at the 75th percentile of real visits, so three quarters of the visits must reach the value.
WHY: They stand for three questions of the user: do I see it, does it react, does it stay still? A good value in the laboratory proves nothing about old phones.

## MULTIPLE_CHOICE MEDIUM
A page that was rendered on the server is visible after one second, but for three more seconds taps have no effect. What is the most likely cause?
OPTIONS:
( ) The server answers too slowly
( ) The pictures are too large
(*) The browser is still loading and running the script that makes the page interactive
( ) The page is not in the content network
ANSWER: The HTML is there, but hydration is not finished. Until then the buttons have no function. Less script, splitting it, or activating only the interactive parts helps.
WHY: A slow server or a missing cache would delay the first view, which is quick here. Large pictures delay the largest content but do not block taps.

## THEORY HARD
Why are requests in a row so harmful for loading a page, and how do you find and avoid them?
ANSWER: Each request waits for the result of the one before, so the round-trip times add up. Four steps of 150 ms on a mobile network are 600 ms, even if each server answers at once. In the network view of the browser they appear as a staircase. I avoid them by starting independent requests at the same time, by loading data for the route and not in each nested component, by collecting on the server, for example in a BFF, and by announcing important files early with preload.
WHY: On the developer's computer with 5 ms round-trip time nobody notices it. Test with a slowed-down network.

## SCENARIO MEDIUM
Marketing wants to add a sixth foreign script to the start page. The page has just met its goals. How do you handle it?
ANSWER: I ask what the script is for, for how long, and who looks at its results. Then I measure its effect in a trial with a small share of visitors: how do LCP and INP change, and what does it bring? I put this next to the limit that we agreed on. If the limit is exceeded, marketing decides which of the existing scripts goes. Often two are no longer used. If the new one stays, it is loaded late, gets an end date and an owner. In addition I check the protection of data, since a foreign script can read everything on the page.
WHY: A plain "no" from technology loses in the long run. A limit with numbers makes it a decision of the business about its own page.

## SCENARIO HARD
After the introduction of a content network, a customer calls: they saw another person's name and address in the shop. What do you do at once and afterwards?
ANSWER: At once: switch off the caching of pages or empty the cache, so that no more data is shown, and call in those responsible for security and data protection, because there may be legal duties to report with short deadlines. Secure the logs to find out which pages were affected and when. Then the cause: a page with personal content was stored as if it were general, for example because of a missing `Cache-Control: private` or a rule in the network that ignores headers. Afterwards I separate the two on principle: general pages without personal data are cached, personal data comes through its own calls with `no-store`. An automatic check with two test customers makes sure of this in future.
WHY: Correcting only the one header leaves the trap open for the next page. Safe is a design in which the cached page cannot contain anything personal.

## SCENARIO MEDIUM
A team wants to convert an internal tool for 150 employees to rendering on the server, "because it is modern". What do you say?
ANSWER: I ask which problem it solves. Search engines play no role, the devices and the network are good, and people keep the tool open all day, so the first view counts little. On the other hand, there would be a server to run, two places where code is executed, and new sources of error. If the start is really slow, I would first measure and split the script. So my recommendation is to stay with rendering in the browser, and to spend the time on what the employees complain about.
WHY: An architect is asked for benefits and costs, not for fashion. The same question for a public shop would have another answer.

## CODING MEDIUM
Write a TypeScript function that loads product, stock and recommendations for a page. Product is required, the other two are optional and may take at most 300 ms. Nothing may be loaded one after another.
ANSWER: All three requests start at the same time. The optional ones get a time limit and a replacement value, so that they can neither delay nor break the page. Only if the product is missing does the function fail.
WHY: The common mistake is `await` in front of each call, which puts them in a row. With `Promise.all` without protection, one failed recommendation would destroy the whole page.
EXAMPLE:
```typescript
async function optional<T>(work: Promise<T>, fallback: T, limitMs: number): Promise<T> {
  let timer: ReturnType<typeof setTimeout> | undefined;
  const limit = new Promise<T>((resolve) => {
    timer = setTimeout(() => resolve(fallback), limitMs);
  });
  try {
    return await Promise.race([work, limit]);
  } catch {
    return fallback;
  } finally {
    clearTimeout(timer);
  }
}

async function loadPage(id: string, api: ShopApi): Promise<ProductPage> {
  const [product, stock, recommendations] = await Promise.all([
    api.product(id),
    optional(api.stock(id), null, 300),
    optional(api.recommendations(id), [], 300),
  ]);
  return { product, stock, recommendations };
}
```

# Subtopic: Micro frontends

# Lesson

## TEXT Big picture
Micro frontends divide one interface into parts that different teams build and release on their own. The reason is not technology but organisation. When eight teams work on one large frontend, they wait for each other: one common release, one common version of the framework, and an error of one team holds up all. Services had solved this on the server, but the interface remained one block. Micro frontends carry the cut on to the screen. They have a price, and for few teams it is too high.

## TEXT Level 1: Basics
Think of a shopping centre. From outside it is one building with common doors, signs and opening hours. Inside, each shop has its own tenant, who decides about shelves and staff and can rebuild without closing the others.

The centre needs rules, though: where are the walls, who pays for the light, how loud may the music be?

Our example is the web shop of a supermarket chain with the teams Search, Product and Checkout.

## TABLE Key terms
| Term | Meaning | Small example |
| Shell | The frame that loads the parts | Head, menu, login |
| Remote | A part that a team delivers | Checkout |
| Composition | Where the parts come together | Browser, server or by links |
| Module Federation | Loads code from other builds at run time | Shell loads checkout |
| Shared dependency | A library loaded only once | The framework |
| Design system | Common components and rules | Button, colours |
| Web component | An own HTML element, a browser standard | basket-badge |

## CODE First example
The simplest form needs no special tool: each team owns whole pages, and the web server distributes them by address. The user moves from one to the other by a normal link. For many companies this is enough.
```nginx
server {
    listen 80;

    location /search   { proxy_pass http://search-frontend; }
    location /product  { proxy_pass http://product-frontend; }
    location /checkout { proxy_pass http://checkout-frontend; }

    location /         { proxy_pass http://home-frontend; }
}
```

## STEPS Level 2: Working knowledge
Introducing micro frontends:
1. Check that you have the problem: several teams that hinder each other in releases.
2. Cut by business area, not by kind of component. One team owns "Checkout" from the screen to the data.
3. Prefer whole pages. Mix several teams on one page only where it is really necessary.
4. Choose how the parts come together: links, server or browser.
5. Agree on the few common things: design system, login, address scheme, measurements.
6. Let the parts talk little: through the address, or with a few named events.
7. Give each part its own pipeline and its own monitoring.
8. Decide what the page shows when a part cannot be loaded.

## DIAGRAM Parts on one page
Browser -> Shell : loads first
Shell -> Search part : /search
Shell -> Checkout part : /checkout
Design system -> Search part : same look
Design system -> Checkout part : same look
Search part -> Search service : own data
Checkout part -> Order service : own data

## TEXT Level 3: Advanced
Shared libraries are the most difficult point. If each part brings its own framework, the customer loads it three times. If all share one copy, all depend on its version. Module Federation handles this at run time: the parts say which versions they accept, and one that fits is loaded once. For libraries that may exist only once, such as many frameworks, you mark them as singletons. Then an update must be agreed: first all parts must bear the new version, then it is switched.

The parts share one page and can disturb each other. Styles of one part change another, both write to the same key in the browser's storage, a global variable is overwritten. Give each part a prefix, keep styles scoped, and forbid global changes.

A part from another team is foreign code at run time. It can fail to load, be too slow or throw an error. The shell needs a time limit and a replacement, and an error in recommendations must never affect the payment.

Tests become harder. Each team tests its part alone, with a simple frame. In addition, a few journeys run through the assembled page, against the versions that are in production.

There is no common moment of release any more. So each part must work with the previous and the next version of the others. The interface between them is a contract, even if it consists only of three events.

## CODE Production example
How a shell loads a part. It is better than a plain dynamic import, because it expects failure: there is a time limit, a replacement that is useful to the customer, and a report with the name of the part. The rest of the page goes on working.
```typescript
interface MicroFrontend {
  mount(host: HTMLElement, context: { language: string; basePath: string }): () => void;
}

const LOAD_LIMIT_MS = 5000;

async function mountPart(
  name: string,
  load: () => Promise<MicroFrontend>,
  host: HTMLElement,
  fallback: (host: HTMLElement) => void,
): Promise<() => void> {
  let timer: ReturnType<typeof setTimeout> | undefined;
  const limit = new Promise<never>((_, reject) => {
    timer = setTimeout(() => reject(new Error(`${name} took too long`)), LOAD_LIMIT_MS);
  });
  try {
    const part = await Promise.race([load(), limit]);
    return part.mount(host, { language: document.documentElement.lang, basePath: `/${name}` });
  } catch (error) {
    host.replaceChildren();
    fallback(host); // for example a link to the phone order service
    reportError({ part: name, error });
    return () => host.replaceChildren();
  } finally {
    clearTimeout(timer);
  }
}

function reportError(event: { part: string; error: unknown }): void {
  navigator.sendBeacon('/frontend-errors',
    JSON.stringify({ part: event.part, message: String(event.error) }));
}
```

## TABLE This or that
| Aspect | One modular frontend | Pages by link | Parts loaded in the browser |
| Releases | Together | Each team alone | Each team alone |
| Change between areas | Smooth | New page load | Smooth |
| Size to load | Smallest | Medium | Needs care |
| Effort | Low | Low | High |
| Choose when | Up to three or so teams | Areas are clearly separate | Many teams, one common experience |

## TEXT Level 4: Architect
Start with one modular frontend: one repository, clear folders per area, and rules about imports that are checked in the build. This gives order without the costs of distribution. If the borders hold there, an area can be separated later. If they do not hold, distribution makes it worse.

Micro frontends pay off when teams really own a whole area. If a wish always needs changes in three parts, the cut is wrong, and the teams coordinate more than before.

Count the running costs: a pipeline per part, a platform team for shell and design system, more to load, harder debugging. A rough guide is the number of teams, not the number of screens.

Freedom needs limits. "Each team may choose its framework" sounds attractive and leads to four frameworks, four sets of errors and customers who load all of them. Allow different versions for a transition, for example to renew an old frontend step by step. For that purpose micro frontends are very good.

## DIAGRAM Who owns what
Platform team -> Shell : owns
Platform team -> Design system : owns
Checkout team -> Checkout part : owns
Search team -> Search part : owns
Checkout part -> Design system : uses
Search part -> Design system : uses
Shell -> Checkout part : loads
Shell -> Search part : loads

## TEXT A design decision
Six teams share a large frontend. Releases happen every two weeks, and one failed test stops all. Option one: one repository with strict modules and a faster pipeline. Option two: split into pages connected by links. Option three: parts loaded into a common shell.

The company chooses option two for checkout and account, and option one for the rest. Checkout has other requirements for security and fewer changes, and customers accept a new page load there. Search and product belong closely together; dividing them would put two teams on each page. Option three would need a platform team that does not exist. If the shop grew to 15 teams, the question would come up again.

## LIST Common mistakes
- Micro frontends for two teams. The effort is greater than the benefit. Use modules.
- Cutting by components: a "button team" and a "table team". Each wish needs everybody. Cut by area.
- A common store for all state. The parts are tied together again. Each has its own; share only little.
- Each part with its own framework. Slow for customers. Agree on one.
- No plan for failures. One part breaks the page. Limit, replace, report.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a micro frontend? | Part of the interface, one team, own release |
| Working | How do the parts come together? | Links, server, browser, with trade-offs |
| Advanced | How do you handle shared libraries? | Load once, versions, agreed update |
| Architect | When do you advise against it? | Few teams, unclear borders, no platform |

## LIST Remember
- The reason is teams, not technology.
- First a modular frontend, then perhaps a distributed one.
- Cut by business area.
- Whole pages before mixed pages.
- Share the design system, not the state.
- Expect that a part does not load.
- One framework, several versions only for a while.

# Questions

## THEORY EASY
Which problem do micro frontends solve, and which new ones do they create?
ANSWER: They solve a problem of organisation: several teams can build and release their area of one interface without waiting for each other. New are the costs of distribution: more to load, shared libraries and versions, a uniform look, disturbances between parts on one page, more pipelines and harder debugging. So they pay off only with several teams that own clear areas.
WHY: Those who name "smaller code" as the advantage are thinking of modules. For that, one well-ordered frontend is enough.

## THEORY MEDIUM
Which ways are there to put micro frontends together, and when do you choose which?
ANSWER: By links: each team owns whole pages, and the web server distributes by address. Simple and robust, but with a page load at the change. On the server: it puts the page together from parts; good for a quick first view and search engines. In the browser: a shell loads parts at run time, for example with Module Federation; smooth to use, but the most effort. I start with links and take the browser way only when users often change between areas or several areas must be on one page.
WHY: An iframe is a fourth way. It separates most strictly, which suits foreign content, but it is awkward for layout, addresses and accessibility.

## MULTIPLE_CHOICE MEDIUM
How should two micro frontends of different teams best exchange the information that a product was put into the basket?
OPTIONS:
( ) The product part writes directly into the state store of the basket part
(*) The product part sends a named event with the product number, and the basket part reacts to it
( ) Both import the same class with a global variable
( ) The product part changes the number in the basket's HTML
ANSWER: An event with a small, agreed content couples the parts only through this contract. Each can change its inside freely, and a missing receiver does no harm.
WHY: The other three let one part reach into the inside of the other. Then they can no longer be released independently, and this was the whole purpose.

## THEORY HARD
How do you update a framework that all micro frontends share as a singleton?
ANSWER: As only one copy may run, all parts must bear the new version before it is switched. So: first, the parts state a range of versions that they accept, and each team tests its part with the new version as well. An overview shows who is ready. Then the shell switches, first for a small group of users. After that the old range is removed. If a jump is too large, two versions may run side by side for a time, separated by pages, although customers then load more.
WHY: This shows the limit of independence: what is shared has to be coordinated. So share as little as possible, and update often in small steps.

## SCENARIO MEDIUM
Two teams with nine developers in total want to split their frontend into micro frontends, because the code has become confusing. What do you recommend?
ANSWER: I would advise against it. The problem is missing order, and distribution does not create order, but makes breaking the borders more expensive. I propose modules per business area in one repository, each with a public entrance, and a rule in the build that forbids other imports. The pipeline tests only affected modules, so it stays quick. After half a year we look again. If the borders hold and the teams really hinder each other in releases, separating is a small step then.
WHY: A distributed mess is worse than one in a single place, since the compiler no longer helps with restructuring.

## SCENARIO HARD
Since the switch to micro frontends, the start page loads 2.4 MB of script instead of 700 KB, and sales on phones have fallen. How do you proceed?
ANSWER: I look first at what is loaded: probably several copies of the framework and the design system, plus parts that are not visible at first. Quick help: load parts further down only when needed, and share the framework as one copy with an agreed version. Next, a limit per part, checked in each team's pipeline, and an overview with the sum. For the start page, I would consider letting one team build it or putting it together on the server. If that is not enough, I would honestly question the cut: does this page need four teams? I report on progress using figures from real users.
WHY: Each team saw only its own 400 KB and found that acceptable. Nobody was responsible for the sum; that is the actual cause.

## SCENARIO MEDIUM
On a Friday evening, the recommendations part throws an error, and the whole product page stays white, although buying would have been possible. How do you prevent this in future?
ANSWER: The page must treat each optional part as something that may fail. The shell loads it with a time limit, catches errors when loading and at the start, and shows nothing or a simple replacement. The error is reported with the name of the part, so that the right team is alerted. The order counts too: product and buy button come first and do not wait for anything else. I would test it by blocking each part on purpose, in the pipeline. In addition, each team needs to be able to take back its last release within minutes, without the others.
WHY: This is the same thinking as with services: which dependency is required, which is optional? On one page, though, all share a single thread, so an endless loop in one part still hurts everybody.

## CODE_OUTPUT MEDIUM
Two parts of a page use the browser's storage. Here a map plays its role. What does the program print?
```javascript
const storage = new Map();

function part(prefix) {
  return {
    save: (key, value) => storage.set(prefix + key, value),
    read: (key) => storage.get(prefix + key),
  };
}

const search = part('');
const checkout = part('');
search.save('step', 'filter');
checkout.save('step', 'payment');
console.log(search.read('step'));

const search2 = part('search:');
const checkout2 = part('checkout:');
search2.save('step', 'filter');
checkout2.save('step', 'payment');
console.log(search2.read('step'), storage.size);
```
ANSWER: It prints `payment` and then `filter 3`. Without a prefix, both parts use the same key, so the checkout overwrites the value of the search. With prefixes, both values exist. The map then has three entries: `step`, `search:step` and `checkout:step`.
WHY: Parts from the same origin share storage and cookies. A prefix is a simple agreement, but no protection: each part can still read everything.

# Subtopic: Mobile and offline-first apps

# Lesson

## TEXT Big picture
Offline-first means that an app works with data on the device and exchanges it with the server when there is a network. The usual way was the reverse: each screen asks the server, and without a network there is an error message. For people in basements, trains or fields that is useless. An offline-first app reacts at once, because it never waits for the network. In return, it has to solve a difficult problem: several devices change the same data without knowing about each other.

## TEXT Level 1: Basics
Think of a waiter with a notepad. The waiter writes down the order at the table and does not run to the kitchen after each dish. Later the notes go to the kitchen, in the right order. If a dish is sold out, the waiter goes back to the guest.

The notepad is the storage on the phone, the walk to the kitchen is the sync, and "sold out" is a conflict.

Our example is the app of the delivery drivers of a supermarket chain.

## TABLE Key terms
| Term | Meaning | Small example |
| Local database | Data on the device, usually SQLite | Today's tour |
| Outbox | List of changes still to be sent | Delivery 7 handed over |
| Sync | Exchange with the server | When the network is back |
| Conflict | Two changes to the same thing | Office cancels, driver delivers |
| Idempotency key | Id that makes repeating harmless | One per action |
| Optimistic update | Show first, confirm later | Tick appears at once |
| Forced update | Old versions must be renewed | Version 3 no longer works |

## CODE First example
The two tables that such an app needs on the phone. The screen reads only from the first one. Each action writes to both in one transaction. So nothing is lost if the phone switches off a second later.
```sql
CREATE TABLE delivery (
    id       TEXT PRIMARY KEY,
    address  TEXT NOT NULL,
    status   TEXT NOT NULL,          -- OPEN, HANDED_OVER, NOT_AT_HOME
    version  INTEGER NOT NULL        -- as last seen from the server
);

CREATE TABLE outbox (
    action_id   TEXT PRIMARY KEY,    -- created on the phone, sent as key
    delivery_id TEXT NOT NULL,
    new_status  TEXT NOT NULL,
    based_on    INTEGER NOT NULL,    -- version that the driver saw
    created_at  TEXT NOT NULL
);

BEGIN;
UPDATE delivery SET status = 'HANDED_OVER' WHERE id = 'd-7';
INSERT INTO outbox VALUES ('a-91f3', 'd-7', 'HANDED_OVER', 4, '2027-03-02T09:14:05Z');
COMMIT;
```

## STEPS Level 2: Working knowledge
What happens during a delivery:
1. In the morning, in the depot with Wi-Fi, the app loads the tour into the local database.
2. The screen always shows the local data. It never waits for the server.
3. The driver taps on "handed over". Status and outbox are saved together.
4. The screen shows the tick and a small sign "not yet sent".
5. When there is a network, the app sends the outbox in order.
6. The server recognises repeated actions by their id and answers in the same way.
7. The app deletes the entry and fetches changes since its last sync.
8. If the server refuses, the driver sees what happened and what to do.

## DIAGRAM The way of an action
Driver -> Screen : handed over
Screen -> Local database : status and outbox
Local database -> Screen : shows the tick
Local database -> Sync job : open actions
Sync job -> Driver BFF : with action id
Driver BFF -> Order service : new status
Driver BFF -> Sync job : changes since last time

## TEXT Level 3: Advanced
Conflicts must be solved by the business and not by chance. "The last one wins" is simple and silently loses data. Often a better question helps: what really happened? If the driver has handed over the goods, this is a fact, even if the office cancelled the order ten minutes earlier. So send actions, "handed over at 9:14", and not only the final state. The server then decides with a rule, or puts the case in front of a person.

Clocks on phones are often wrong. Use the version from the server for the order, and the time of the phone only as information.

The operating system decides when an app may work in the background. Android offers WorkManager for work that must happen some time, even after a restart, with conditions such as "only with a network". iOS plans background tasks as it sees fit, and there is no guarantee of a time. So also sync whenever the app is opened, and never promise "every five minutes".

An app release cannot be taken back. After an error you need a new version, and many users install it days later. So features should be switched by the server, the local database must be able to move from any old version to the new one, and the server must understand old versions.

Phones get lost. Keep only data that the driver needs today, protect it with the means of the system, and delete it after the tour. Keys and passwords do not belong in the app's code, because every app can be unpacked.

The battery is a resource too. Send in groups and not each position individually.

## CODE Production example
Sending the outbox, in Kotlin. It is better than sending directly on the tap: nothing is lost, the order is kept, and a repetition does no harm, because the action id goes along. Temporary errors lead to a new attempt with growing pauses, which WorkManager takes care of. A final refusal does not block the following actions.
```kotlin
class SendOutboxWorker(
    context: Context,
    params: WorkerParameters,
    private val outbox: OutboxDao,
    private val api: DriverApi,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        for (action in outbox.oldestFirst()) {
            val answer = try {
                api.send(action.id, action.deliveryId, action.newStatus, action.basedOn)
            } catch (e: IOException) {
                return Result.retry()              // no network: later, same order
            }
            when {
                answer.isAccepted -> outbox.confirm(action, answer.newVersion)
                answer.isConflict -> outbox.askDriver(action, answer.currentState)
                else -> return Result.retry()      // the server has a problem
            }
        }
        return Result.success()
    }
}

fun scheduleSending(context: Context) {
    val request = OneTimeWorkRequestBuilder<SendOutboxWorker>()
        .setConstraints(Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED).build())
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork(
        "send-outbox", ExistingWorkPolicy.APPEND_OR_REPLACE, request)
}
```

## TABLE This or that
| Aspect | Website | Native app per system | Shared code for both |
| Offline | Possible, limited | Very good | Very good |
| Phone functions | Some | All | Nearly all |
| Release | At once | Store and user decide | Store and user decide |
| Teams | One | Two sets of skills | One, plus special cases |
| Choose when | Rare use, wide reach | Highest demands on one system | One team, both systems |

## TEXT Level 4: Architect
Offline-first is expensive. It means a second database, a protocol for exchange, rules for conflicts and many more test cases. Ask for each function: what happens if there is no network for ten minutes? For the driver it is work that stands still. For the administration in the office, an error message is enough. Often a middle way will do: reading offline, writing only online.

Give the app its own interface on the server, a BFF. It delivers the whole tour in one call, hides changes of the services behind it, and keeps old app versions alive. The team that builds the app should own it.

Plan the life of versions from the beginning. The app sends its version with each call, the server can answer "please update", and a number shows how many old versions are still in use. Decide which versions you support, for example those of the last six months.

Measure what users experience: crashes, time until the start, age of the oldest unsent action. The last figure is the most important for an offline app, because it shows silent data loss before the customer calls.

## DIAGRAM The driver app in the system
Driver app -> Driver BFF : tour, actions
Driver BFF -> Tour planning : loads tours
Driver BFF -> Order service : reports status
Driver BFF -> Conflict list : unclear cases
Conflict list -> Office : decides
Driver app -> Crash and sync figures : measured
Feature switches -> Driver app : turn on and off

## TEXT A design decision
Two drivers may share a tour and change the same delivery. Option one: the last change wins. Option two: a delivery is locked while somebody works on it. Option three: actions are sent as facts, and the server applies rules: "handed over" beats "not at home", and everything else that contradicts goes to the office.

The team chooses option three. The first option would lose a proof of delivery. A lock needs a network, which is exactly what is missing. The rules were written with the head of the drivers in an afternoon; there are only seven combinations. If texts were edited together, as in a document, a data structure that can merge changes, a CRDT, would be worth considering.

## LIST Common mistakes
- Showing success although nothing was sent. The driver relies on it. Show "saved" and "sent" separately.
- Sending only the state. Nobody knows what really happened. Send actions.
- Trusting the clock of the phone. Wrong order. Use versions of the server.
- No way to force an update. An old version sends wrong data for years. Build it into version 1.
- Testing only with a good network. Errors appear in the basement. Test with interruptions in the middle of a request.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does offline-first mean? | Local data first, sync later |
| Working | How do changes reach the server safely? | Outbox, one transaction, action id |
| Advanced | How do you solve conflicts? | Business rule, facts, versions, person |
| Architect | Does it have to be offline-first? | Cost, per function, middle way |

## LIST Remember
- The screen reads only local data.
- Save action and status in one transaction.
- Each action has its own id.
- Conflicts are a question for the business.
- The system decides when the background runs.
- An app release cannot be taken back.
- Watch the age of the oldest unsent action.

# Questions

## THEORY EASY
What does "offline-first" mean, and how does it differ from an app that shows an error message without a network?
ANSWER: The app reads and writes first in a database on the device. The exchange with the server runs separately when there is a network. So it reacts at once and stays usable. An online app asks the server for each screen and stands still without it. The price is a sync that must handle order, repetition and conflicts.
WHY: A cache of the last answers is not yet offline-first. The difference is that changes are possible as well and are not lost.

## THEORY MEDIUM
Why does an action in the outbox need an id that is created on the phone?
ANSWER: The app may send an action, the server carries it out, and the answer is lost on the way. The app cannot know this and sends again. By the id, the server recognises that it has already done this action and only repeats the answer. If the server gave the id, it would create a new one with each attempt, and the action would count twice.
WHY: The id must be saved together with the action before the first attempt. If it is created anew when sending, it is useless.

## MULTIPLE_CHOICE HARD
At 9:05 the office cancels delivery 7. The driver has no network, hands over the goods at 9:14 and syncs at 9:40. What should the system do?
OPTIONS:
(*) Record both facts and decide by an agreed rule, or put the case in front of the office
( ) Refuse the action of the driver, because the cancellation came first
( ) Overwrite the cancellation without comment, because the last message wins
( ) Remove the action from the outbox, because it is out of date
ANSWER: The goods have been handed over; this is a fact that no software can undo. The system must keep both pieces of information, and the business decides about the bill or the return.
WHY: The other answers lose one of the two facts. Then either the money or the proof is missing, and nobody notices it.

## THEORY HARD
What must you consider in an app release that you do not need to consider for a website?
ANSWER: Users install it when they want to, so many versions are in use at the same time, and I cannot take a release back. This has consequences: the server stays compatible with old versions for months. New functions are switched on by the server, first for a few users. The local database needs migrations from each old version. The app must be able to ask for an update from its first version on. The check by the store takes time, so there is no quick repair. A gradual release in the store with an eye on the crash rate limits the damage.
WHY: Teams that come from the web often change app and API together. That works in the test and breaks for all who have not updated.

## SCENARIO MEDIUM
Drivers report that some deliveries are still "open" in the office in the evening, although they were ticked off on the phone. How do you search, and what do you improve?
ANSWER: I look at an affected phone or its report: is the action still in the outbox, was it refused, or did it arrive at the server? Typical causes are an action that fails for ever and blocks the ones behind it, an app that is not allowed to work in the background, or a login that has run out. Improvements: a final refusal must not block the others, the app shows "3 not sent" clearly, it also syncs when opened and before the end of the tour, and the server reports the age of the oldest open action per driver, with an alarm after two hours.
WHY: The actual error is that nobody noticed. An offline app needs visible states and a measurement, otherwise data loss is discovered by the customer.

## SCENARIO HARD
Management wants the whole shop app to be offline-first, "like the driver app". Customers should also be able to order offline. What do you answer?
ANSWER: I ask what customers want to do without a network. Looking at the shopping list and recipes offline is useful and simple, because it only reads or concerns one person. An order is different: price, stock and delivery time can change, and payment needs a network. The app would have to accept an order and later perhaps refuse it. I propose three levels: read offline, collect the basket offline and check it when there is a network, order only online with a clear message. That covers most of the wish for a small part of the cost. I would show it with figures: how often do customers open the app without a network?
WHY: The driver works for hours without a network and cannot wait. Customers are rarely in this position. The same method with other needs has other value.

## THEORY MEDIUM
What is a backend for frontend, and why is it especially useful for mobile apps?
ANSWER: It is a server part that is made for exactly one interface. For an app, it collects the data of a screen from several services in one call, which saves round trips on a slow network. It sends only the needed fields. And it protects old app versions: if a service behind it changes, the BFF translates, since the app on the phone cannot be changed at once. It should belong to the team that builds the app.
WHY: Business rules do not belong there, otherwise they are in the web BFF a second time. With only one interface or simple services, it is an additional part without benefit.

## CODING MEDIUM
Write the server side in Java that accepts an action from the outbox: repeated actions must have no second effect, and a change based on an old version must be reported as a conflict.
ANSWER: The method looks up first whether the action id is known and then returns the saved answer. Otherwise it compares the version that the driver saw with the current one. If they differ, it reports a conflict with the current state. If not, it changes the status, raises the version and saves the answer under the action id.
WHY: In a real service, all this happens in one database transaction, and the action id has a unique constraint, so that two simultaneous attempts cannot both succeed. Here `synchronized` plays this role. Conflicts are not saved, so that the driver can decide and send again.
EXAMPLE:
```java
record Action(String id, String deliveryId, String newStatus, int basedOn) {}
record Delivery(String status, int version) {}
record Answer(boolean accepted, Delivery current) {}

class DeliveryService {
    private final Map<String, Delivery> deliveries = new HashMap<>();
    private final Map<String, Answer> done = new HashMap<>();

    DeliveryService(Map<String, Delivery> start) {
        deliveries.putAll(start);
    }

    synchronized Answer accept(Action action) {
        Answer earlier = done.get(action.id());
        if (earlier != null) {
            return earlier;                       // repeated: same answer, no effect
        }
        Delivery current = deliveries.get(action.deliveryId());
        if (current == null) {
            throw new NoSuchElementException("Delivery " + action.deliveryId());
        }
        if (current.version() != action.basedOn()) {
            return new Answer(false, current);    // conflict: nothing is changed
        }
        Delivery changed = new Delivery(action.newStatus(), current.version() + 1);
        deliveries.put(action.deliveryId(), changed);
        Answer answer = new Answer(true, changed);
        done.put(action.id(), answer);
        return answer;
    }
}
```
