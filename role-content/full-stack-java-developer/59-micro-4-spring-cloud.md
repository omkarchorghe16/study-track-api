# Topic: Microservices

# Subtopic: Spring Cloud

# Lesson

## TEXT Big picture
As soon as there are several services, the same tasks come up everywhere: one entrance for clients, a way of finding other services, configuration in one place, protection against sick neighbours. Nobody should invent these again for each service. Spring Cloud is a collection of ready-made components for this which fit in with Spring Boot. It was created at a time when companies ran services on ordinary servers. Today, Kubernetes takes over a part of these tasks, so not every component is needed everywhere. This group shows the four most important ones, and helps to decide for each of them whether Spring Cloud, the platform or nothing at all is the right answer.

## TEXT Level 1: Basics
Think of a large office building. At the entrance there is a reception: it checks visitors and shows them the way. In the hall there is a board that says who is sitting on which floor today. The house rules apply to everybody and hang in one place. And there are fuses: if a device has a short circuit in one office, only this one goes dark and not the entire building.

Reception, board, house rules, fuses: these are the gateway, service discovery, configuration and circuit breaker.

## TABLE Key terms
| Term | Meaning | Component |
| Gateway | One entrance for clients | Spring Cloud Gateway |
| Discovery | Who is running where? | Eureka, Kubernetes DNS |
| Configuration | Values outside the program | Config Server |
| Circuit breaker | Interrupts calls to the sick | Resilience4j |
| Client load balancing | Caller chooses an instance | LoadBalancer |
| Release train | Versions that fit together | 2026.0 |

## CODE First example
Versions are not chosen one by one. The release train fixes them, and it must match the version of Spring Boot.
```xml
<parent>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-parent</artifactId>
  <version>4.2.1</version>
</parent>

<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>org.springframework.cloud</groupId>
      <artifactId>spring-cloud-dependencies</artifactId>
      <version>2026.0.1</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>

<dependencies>
  <dependency>                                   <!-- no version here -->
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-gateway-server-webmvc</artifactId>
  </dependency>
</dependencies>
```

## STEPS Level 2: Working knowledge
Which component do I need?
1. Do clients outside talk to several services? Then a gateway, or the ingress of the platform.
2. Do addresses of instances change? On Kubernetes, DNS is enough. On ordinary servers, Eureka or Consul.
3. Do many services share settings, or should they change without a new release? Config Server, or ConfigMaps on Kubernetes.
4. Does a service call others over the network? Time limits always, circuit breakers for the important ones.

When introducing one:
5. Take the train that belongs to your Boot version. 2026.0 belongs to 4.2, 2025.1 to 4.0 and 4.1.
6. Only add the starters you really use.
7. For each component: what happens if it fails itself? Try it out.
8. Run at least two instances of everything that others depend on.

When updating:
9. Raise Boot and Cloud together, and read the notes on renamed settings. For the gateway, names have changed several times.

## DIAGRAM Components around a service
Browser -> Gateway : one entrance
Gateway -> Discovery : where is booking
Gateway -> Booking : forwards
Booking -> Config server : at start
Booking -> Circuit breaker : each call
Circuit breaker -> Payment : if healthy

## TEXT Level 3: Advanced
Many old instructions mention Zuul, Hystrix, Ribbon and Sleuth. All four have been replaced: by Spring Cloud Gateway, Resilience4j, Spring Cloud LoadBalancer and Micrometer Tracing. If you see one of these names in an article, look at its date.

Libraries in every service or a proxy next to it? Spring Cloud puts load distribution and resilience into the program. This is fine-grained: a fallback with business meaning is only possible there. But it applies only to Java, and every update requires a release. A service mesh does the same outside the program, for all languages, but knows nothing about the business.

Doubling is dangerous. If the gateway, the library and the mesh all repeat, a disturbance becomes an avalanche. For each task, there should be exactly one place.

Spring Framework 7 contains simple means itself: @Retryable for repetition and @ConcurrencyLimit for limiting parallel calls, both activated with @EnableResilientMethods. For a circuit breaker, Resilience4j is still needed.

Every central component is a dependency for all. If the config server is not reachable, can services start? If Eureka is down, do they still find each other? Eureka clients keep the last list, so existing connections continue to work.

## CODE Production example
Deciding from facts and not by habit: which components does a system really need?
```java
import java.util.*;

record Landscape(int services, boolean kubernetes, boolean severalLanguages, boolean outsideClients,
                 boolean settingsChangeAtRuntime) {}

class CloudAdvice {
    static Map<String, String> advise(Landscape l) {
        Map<String, String> advice = new LinkedHashMap<>();
        if (l.outsideClients() && l.services() > 1) {
            advice.put("entrance", l.kubernetes() ? "Gateway API or ingress, Spring Cloud Gateway for own logic"
                    : "Spring Cloud Gateway");
        }
        if (l.services() > 1) {
            advice.put("discovery", l.kubernetes() ? "Kubernetes DNS" : "Eureka or Consul");
            advice.put("resilience", l.severalLanguages() && l.services() > 20
                    ? "service mesh, business fallbacks in the program" : "time limits and Resilience4j");
        }
        advice.put("configuration", l.settingsChangeAtRuntime() && !l.kubernetes() ? "Config Server"
                : l.kubernetes() ? "ConfigMap and Secret" : "environment variables");
        return advice;
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| One entrance, routing, limits? | API gateway |
| How do services find each other? | Service discovery |
| Settings in one place? | Config server |
| What if the other one is slow? | Circuit breaker and resilience |
| All of this outside the program? | Service mesh |
| Running and scaling? | Orchestration |

## TEXT Level 4: Architect
Ask of each component which problem it solves here and today. A system with four services on Kubernetes often needs none of them except time limits and a circuit breaker.

If the platform and the framework can do the same, prefer the platform, provided that all services run there. It works for every language and does not have to be updated in each service.

A common starter of your own with sensible defaults (time limits, metrics, error format) is worthwhile from about five services on. Keep it small and purely technical.

## TEXT A design decision
A company moves 12 services from ordinary servers to Kubernetes. So far, it uses Eureka, Config Server and Spring Cloud Gateway. Option one: take everything along. Option two: replace everything with the means of the platform at once. Option three: first move, then replace one by one.

Moving and rebuilding at the same time makes it difficult to find errors. The team chooses option three. Afterwards, Eureka goes first, since DNS does the same. The gateway stays, as it contains logic for tokens.

## LIST Common mistakes
- Versions chosen individually. Strange errors at start. Release train.
- Eureka on Kubernetes. Two registers. DNS.
- Component without a second instance. Everything stands still. At least two.
- Repeating in three places. Avalanche. One place.
- Following old instructions. Hystrix, Zuul. Look at the date.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is Spring Cloud? | Components for distributed systems |
| Working | How do you choose the version? | Train matching Boot |
| Advanced | Library or mesh? | Business meaning, languages |
| Architect | What do you need on Kubernetes? | DNS, ConfigMap, the rest |

## LIST Remember
- One component per task.
- The train must match Boot.
- The platform can do a lot already.
- What everybody needs must not fail.
- Time limits are always necessary.

# Subtopic: Spring Cloud › API gateway

# Lesson

## TEXT Big picture
Without a gateway, the browser would have to know every service: its address, its port, its way of logging in. If a service is divided, all clients have to be changed. A gateway is the only address that is visible outside. It receives everything, checks the token, limits too many requests and forwards to the right service. So the inside can be rebuilt without anybody noticing it. But as everything passes through this one place, two dangers arise: if it fails, everything fails, and if too much logic is put into it, it becomes a new monolith. This lesson shows how routes are structured, what belongs in the gateway, and what does not.

## TEXT Level 1: Basics
Think of the reception of a hospital. You do not have to know where cardiology is. You say what is wrong, show your card, and are sent to the right department. If a department moves, only the reception has to know.

The reception does not treat anybody, however. If it began to make diagnoses, there would soon be a queue to the street, and every department would have to wait for it.

## TABLE Key terms
| Term | Meaning | Example |
| Route | Rule: what goes where | /api/bookings to booking |
| Predicate | Condition of the route | Path, method, header |
| Filter | Changes request or answer | Remove a part of the path |
| Rate limit | At most n per time | 10 per second |
| Edge authentication | Check the token at the entrance | 401 without a token |
| BFF | Gateway for one front end | App, website |

## CODE First example
A route in the configuration: the condition decides, the filters change, uri says where to.
```yaml
spring:
  cloud:
    gateway:
      server:
        webmvc:
          routes:
            - id: bookings
              uri: http://localhost:9101
              predicates:
                - Path=/api/bookings/**
              filters:
                - StripPrefix=1                       # /api/bookings/5 becomes /bookings/5
                - AddRequestHeader=X-Entrance, gateway
            - id: films
              uri: http://localhost:9102
              predicates:
                - Path=/api/films/**
                - Method=GET
              filters:
                - StripPrefix=1
```

## STEPS Level 2: Working knowledge
Which variant?
1. spring-cloud-starter-gateway-server-webmvc: ordinary Spring MVC, simple, good with virtual threads.
2. spring-cloud-starter-gateway-server-webflux: reactive, for very many open connections.

What belongs in the gateway:
3. TLS, forwarding, login check, CORS.
4. Limits per client or token.
5. A trace number and access log for each request.
6. Time limits per route, and a circuit breaker for each destination.

What does not:
7. Business rules, prices, combining data with knowledge of the subject.
8. Access to databases of services.
9. The final check of rights. Each service checks for itself whether this person may see this booking.

Operating it:
10. At least two instances behind a load balancer, no state in memory. Counters for limits belong in Redis.
11. Remove headers from outside that only you may set, such as X-User-Id.
12. Test the routes automatically, as an error affects everybody.

## DIAGRAM A request through the gateway
Client -> Route found : path, method
Route found -> Answer 404 : no
Route found -> Token valid : yes
Token valid -> Answer 401 : no
Token valid -> Limit reached : yes
Limit reached -> Answer 429 : yes
Limit reached -> Service : no, forward

## TEXT Level 3: Advanced
The order of the routes counts: the first one that matches wins. A general route for everything under /api before a special one swallows it.

Time limits: the gateway must wait a little longer than the service itself needs, but less than the client. If the gateway gives up first, the client gets 504 while the service continues to work. With writing requests, the result is then unknown to the client.

Repeating in the gateway is only safe for idempotent methods. A POST without an idempotency key must not be repeated.

Limits: the token bucket permits short bursts and limits the average. Count per user or key and not only per IP address, because whole companies share one. Tell clients with 429 and Retry-After when they may come again.

Large uploads and downloads should be passed through and not collected in memory. Often it is better to go past the gateway with a signed address directly to the storage.

Token relay: the gateway passes on the token of the user, so that services can check it. As a backend for frontend, it holds the tokens itself and gives the browser only a cookie.

Combining several answers in the gateway is tempting. As soon as this needs knowledge of the subject, it belongs in a separate BFF, owned by the front-end team.

## CODE Production example
Routes in Java, with a circuit breaker and a sensible answer if the destination is missing.
```java
import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.*;
import static org.springframework.cloud.gateway.server.mvc.filter.CircuitBreakerFilterFunctions.circuitBreaker;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.web.servlet.function.RequestPredicates.path;

import java.net.URI;
import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.web.servlet.function.*;

@Configuration
class PaymentRoutes {
    @Bean
    RouterFunction<ServerResponse> payments() {
        return route("payments")
                .route(path("/api/payments/**"), http())
                .before(uri("http://localhost:9103"))
                .before(stripPrefix(1))
                .before(removeRequestHeader("X-User-Id"))          // only we may set this one
                .filter(circuitBreaker("payments", URI.create("forward:/unavailable")))
                .build();
    }

    @Bean
    RouterFunction<ServerResponse> unavailable() {
        return RouterFunctions.route()
                .route(path("/unavailable"), request -> {
                    ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                            "Payment is currently not available. Your seats remain reserved.");
                    return ServerResponse.status(503).header("Retry-After", "30")
                            .contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
                })
                .build();
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Only forwarding and TLS on Kubernetes | Ingress or Gateway API | No code |
| Own logic for tokens, Java team | Spring Cloud Gateway | Can be programmed |
| Partners, keys, billing | API management product | Included |
| Website and app differ greatly | One BFF each | Tailored |
| One single application | No gateway | Load balancer is enough |

## TEXT Level 4: Architect
Decide who owns the gateway. If a central team has to enter every route, it becomes a bottleneck. It is better if each team maintains its routes in its own repository, and the central one only specifies the rules.

Measure what the gateway itself costs: usually a few milliseconds. If it becomes more, somebody has added logic.

Plan for the failure: two instances in different zones, a release in stages, and a fast way back. No other change in the system has such a large effect.

## TEXT A design decision
Three teams want to combine data from several services in the gateway for their pages. Option one: allow it. Option two: one BFF per front end behind the gateway. Option three: the front end makes several calls.

With option one, each page change needs a release of the gateway, on which everything depends. Option three is slow in the mobile network. The team chooses option two: website and app each get a small BFF of their own, and the gateway remains simple.

## LIST Common mistakes
- Business logic in the gateway. New monolith. Into the service or BFF.
- Only the gateway checks rights. Free access inside. Check in the service too.
- General route first. Swallows the special one. Order.
- Headers from outside trusted. Foreign identity. Remove them.
- One single instance. Everything stands still. Two or more.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a gateway for? | One entrance, routing, login |
| Working | What does not belong in it? | Business rules, final rights |
| Advanced | How do you limit requests? | Token bucket, per user, Redis |
| Architect | Gateway or BFF? | Owner, front ends |

## LIST Remember
- One address outside, freedom inside.
- The first matching route wins.
- Technical matters yes, business no.
- Services check for themselves.
- Treat changes with special care.

# Questions

## CODE_OUTPUT MEDIUM
A gateway takes the first route that matches. What is printed?
```java
import java.util.*;

public class Main {
    record Route(String prefix, String target, int strip) {}

    static String forward(List<Route> routes, String path) {
        for (Route route : routes) {
            if (path.startsWith(route.prefix())) {
                String rest = path;
                for (int i = 0; i < route.strip(); i++) rest = rest.substring(rest.indexOf('/', 1));
                return route.target() + rest;
            }
        }
        return "404";
    }

    public static void main(String[] args) {
        Route all = new Route("/api/", "shop", 1);
        Route pay = new Route("/api/pay/", "payment", 2);
        for (var routes : List.of(List.of(all, pay), List.of(pay, all))) {
            System.out.print(forward(routes, "/api/pay/cards/7") + "  " + forward(routes, "/admin") + "  ");
        }
        System.out.println();
    }
}
```
ANSWER: `shop/pay/cards/7  404  payment/cards/7  404  `. In the first order, the general route swallows the request. In the second, the special one is found first and removes two parts of the path.
WHY: Such errors only become noticeable when a new special route has no effect. In Spring Cloud Gateway, the order in the list counts, or an explicit `order`. A test that checks the destination for each important path protects against this.

## THEORY MEDIUM
What is the difference between an API gateway and a backend for frontend (BFF)?
ANSWER: A gateway is a general technical entrance for all clients: forwarding, TLS, checking tokens, limits. A BFF is tailored to exactly one front end: it combines data for its pages, chooses the format, and often holds the tokens. It belongs to the team of this front end and changes with it. Often, both are combined: the gateway in front, one BFF per front end behind it.
WHY: The distinction prevents page logic from ending up in the common gateway. The danger with BFFs is duplicated logic: business rules still belong in the services, and the BFF only arranges.

## MULTIPLE_CHOICE HARD
The gateway checks the token and sets the header `X-User-Id` for the services behind it, which trust it. Which gap is the most serious?
OPTIONS:
( ) The header makes each request larger
( ) User numbers may not be in headers
( ) The token is checked twice
(*) If the gateway does not remove an `X-User-Id` sent by the client, or a service can be reached past the gateway, anybody can pose as any user
ANSWER: The services believe a header that anybody can write.
WHY: Countermeasures: always remove such headers from outside first, make services reachable only from the gateway (network rules, mTLS), and preferably pass on the signed token instead of a plain header. Then each service can check for itself.

## CODING HARD
Write a limiter using the token bucket method: at most `capacity` requests at once, refilled with `perSecond`. The method returns 0 if the request is permitted, otherwise the waiting time in milliseconds until the next one is possible (for `Retry-After`). The time is passed in.
ANSWER: On each call, calculate how many tokens have been added since the last one. No background thread is needed.
WHY: The capacity permits short bursts, and the refill rate limits the average. With several gateway instances, the state must be in a common store (Redis with a script, so that reading and writing are atomic), as otherwise each instance grants the full limit. One bucket per user is required, and unused ones must be removed.
EXAMPLE:
```java
class TokenBucket {
    private final double capacity;
    private final double perMillisecond;
    private double tokens;
    private long lastMillis;

    TokenBucket(int capacity, double perSecond, long nowMillis) {
        if (capacity < 1 || perSecond <= 0) throw new IllegalArgumentException("limits must be positive");
        this.capacity = capacity;
        this.perMillisecond = perSecond / 1000;
        this.tokens = capacity;
        this.lastMillis = nowMillis;
    }

    /** 0: permitted. Otherwise: milliseconds until it is worth trying again. */
    synchronized long tryAcquire(long nowMillis) {
        long elapsed = Math.max(0, nowMillis - lastMillis);        // a clock may also go backwards
        tokens = Math.min(capacity, tokens + elapsed * perMillisecond);
        lastMillis = Math.max(lastMillis, nowMillis);
        if (tokens >= 1) {
            tokens -= 1;
            return 0;
        }
        return (long) Math.ceil((1 - tokens) / perMillisecond);
    }
}
```

## SCENARIO HARD
Customers report "504 Gateway Timeout" when paying. Some of them pay again and are charged twice. The gateway gives up after 5 seconds, the payment service allows itself 30 seconds for the provider. What do you change?
ANSWER: The time limits are the wrong way round: the outer one ends first, and the inner one continues unnoticed.
- Order them: provider 8 seconds, payment service 10, gateway 12, browser 15. Each inner one ends before the outer one.
- Require an idempotency key for payments, generated by the front end per purchase and passed on to the provider. Then repeating is harmless.
- After a 504, the page must not say "failed", but "we are checking your payment", and ask for the state.
- If payments regularly take longer than a few seconds: accept with 202, and supply the result via a status address or event.
- Switch off automatic repetition for POST in the gateway.
- Compare the past weeks with the provider and refund double payments.
- Measure how long the provider takes at the 99th percentile, and check the limits again.
WHY: A timeout never says whether something was carried out. With reading requests this does not matter, with payments it is the central problem.

# Subtopic: Spring Cloud › Service discovery

# Lesson

## TEXT Big picture
In the past, a service had a fixed address that was in a file. Today, instances come and go: at noon there are ten, at night two, and with every release all get new addresses. So somebody has to know at any moment who is where, and who is healthy. This is service discovery. With Eureka, each instance registers itself, and callers fetch the list. On Kubernetes, the platform does this, and a name is enough. This lesson explains both ways, what happens in the seconds in which the list is wrong, and how to shut down an instance without a single request being lost.

## TEXT Level 1: Basics
Think of a taxi office. Every taxi reports when its shift begins, and then sends a short message regularly: "still here". If a taxi is silent for too long, it is crossed off the list. Whoever needs one calls the office and gets the number of a free one.

There is always a small gap: a taxi may have broken down a minute ago, and the office does not know it yet. So you must be prepared for nobody picking up, and simply try the next one.

## TABLE Key terms
| Term | Meaning | Example |
| Registry | List of the running instances | Eureka |
| Heartbeat | Sign of life | Every 30 seconds |
| Client-side discovery | Caller chooses from the list | LoadBalancer |
| Server-side discovery | Station in between chooses | Kubernetes Service |
| Health check | Can it work? | Readiness |
| Deregistration | Sign off before stopping | Clean shutdown |

## CODE First example
The caller uses a name instead of an address. The library replaces it with a healthy instance for each call.
```java
@Configuration
class FilmClientConfig {
    @Bean
    @LoadBalanced                                   // understands names from the registry
    RestClient.Builder loadBalancedBuilder() {
        return RestClient.builder();
    }

    @Bean
    RestClient filmClient(@LoadBalanced RestClient.Builder builder) {
        return builder.baseUrl("http://film-service").build();      // a name, not a host
    }
}

// On Kubernetes, the same line works without @LoadBalanced:
// "film-service" is the name of the Service, and DNS and the platform do the rest.
```

## STEPS Level 2: Working knowledge
With Eureka:
1. Run the server at least twice, and let them know each other.
2. Each service has a spring.application.name. This is its name in the list.
3. It registers at the start and sends a sign of life every 30 seconds.
4. Callers fetch the list every 30 seconds and keep it in memory.
5. Without a sign of life, the entry disappears after 90 seconds.

With Kubernetes:
6. A Service has a fixed name and a fixed address, and distributes to all ready pods.
7. Readiness decides whether a pod receives requests.

Shutting down without loss:
8. First sign off, or report "not ready".
9. Then continue to answer for a few seconds, because others still have the old list.
10. Then finish running requests. In Spring Boot, server.shutdown=graceful is the default.
11. Only then end.

And in every caller: a short connection timeout and one attempt with a different instance.

## DIAGRAM Life of an instance
Start -> Registered : reports name, address
Registered -> Receives requests : in the lists
Receives requests -> Signs off : before stopping
Signs off -> Finishes work : lists still old
Finishes work -> Stopped : clean
Receives requests -> Silent : crash
Silent -> Removed : after a while

## TEXT Level 3: Advanced
Eureka prefers availability. If many signs of life are missing at once, it assumes that the network is at fault and not the services, and keeps all entries (self-preservation). Old addresses are then better than an empty list. In small test environments this is confusing, since stopped instances remain in the list.

Added together, the delays with Eureka are considerable: signs of life, list on the server, list in the client. After a crash, it can take one to two minutes until everybody knows. So discovery never replaces time limits and a second attempt.

Consul and ZooKeeper decide the other way round: rather no answer than a wrong one.

Distributing on the client side saves a station, and allows for clever choices: the same zone first, or the instance with the fewest open requests. But every language needs a library for it.

On Kubernetes, a Service distributes connections, not requests. With long-lived ones, as with HTTP/2 and gRPC, everything ends up with one pod. A headless Service returns all addresses, so that the client can distribute itself.

DNS answers are stored. The JVM keeps them for 30 seconds by default, if nothing else is set. For names whose address changes, this must be known.

## CODE Production example
A registry with signs of life, and a caller that tries a different instance if one does not answer.
```java
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

class Registry {
    private final Map<String, Map<String, Long>> lastSeen = new ConcurrentHashMap<>();   // service, address, time
    private final long expiryMillis;

    Registry(long expiryMillis) { this.expiryMillis = expiryMillis; }

    void heartbeat(String service, String address, long now) {
        lastSeen.computeIfAbsent(service, s -> new ConcurrentHashMap<>()).put(address, now);
    }

    void deregister(String service, String address) {
        lastSeen.getOrDefault(service, new HashMap<>()).remove(address);      // unknown service: nothing to do
    }

    List<String> instances(String service, long now) {
        return lastSeen.getOrDefault(service, Map.of()).entrySet().stream()
                .filter(entry -> now - entry.getValue() <= expiryMillis)
                .map(Map.Entry::getKey).sorted().toList();
    }
}

class BalancedCaller {
    interface Call<T> { T to(String address) throws IOException; }

    private final AtomicInteger next = new AtomicInteger();

    /** Only for idempotent calls: the first instance may have carried out the work and only then failed. */
    <T> T call(List<String> instances, int maxAttempts, Call<T> call) throws IOException {
        if (instances.isEmpty()) throw new IOException("no instance available");
        int start = Math.floorMod(next.getAndIncrement(), instances.size());
        IOException last = null;
        for (int i = 0; i < Math.min(maxAttempts, instances.size()); i++) {
            try {
                return call.to(instances.get((start + i) % instances.size()));      // a different one each time
            } catch (IOException e) {
                last = e;
            }
        }
        throw last;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Everything on Kubernetes | DNS and Service | Already there |
| Ordinary servers, Spring | Eureka | Little effort |
| Several languages, also key-value | Consul | Health checks, DNS |
| Few fixed servers | Load balancer with a fixed name | No registry |
| gRPC on Kubernetes | Headless Service or mesh | Distribute per call |

## TEXT Level 4: Architect
On Kubernetes, a second registry is almost always superfluous. Two sources of truth about who is running lead to errors that nobody can explain.

The interesting question is not how to find an instance but what happens when the list is wrong, since it regularly is for a few seconds. Time limit, a second attempt and clean shutdown together ensure that nobody notices releases.

Test it: a continuous load while instances are replaced. The number of errors must be zero. This test says more than any diagram.

## TEXT A design decision
Six Spring services run on Kubernetes with Eureka. After every release there are errors for about a minute, since callers use old addresses. Option one: shorten the intervals of Eureka. Option two: use Kubernetes Services instead. Option three: repeat more often.

Option one reduces the gap but increases the load. Option three hides it. The team chooses option two, plus five seconds of waiting before stopping. The errors disappear, and there is one component fewer.

## LIST Common mistakes
- Trusting the list blindly. Errors after a crash. Time limit, second attempt.
- Stopping at once. Running requests lost. Sign off, wait, finish.
- Eureka and Kubernetes. Two truths. One.
- Only one registry server. New instances not found. Two or more.
- Health check includes the database. All go out at once. Only what is your own.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is service discovery for? | Changing addresses |
| Working | How does Eureka work? | Register, sign of life, list |
| Advanced | What is self-preservation? | Availability over accuracy |
| Architect | Eureka on Kubernetes? | Usually not, DNS |

## LIST Remember
- Names instead of addresses.
- The list is always a little old.
- Sign off first, then stop.
- One source of truth.
- Test releases under load.

# Questions

## THEORY MEDIUM
What is the difference between client-side and server-side service discovery? Give one example and one advantage of each.
ANSWER: Client-side: the caller gets the list of instances and chooses one itself, for example Spring Cloud LoadBalancer with Eureka. Advantage: no additional station, and a clever choice is possible (same zone, lowest load). Server-side: the caller uses one fixed address, and a station in between chooses, for example a Kubernetes Service or a load balancer. Advantage: the caller needs no library, so it works with any language.
WHY: The client-side way puts the logic into each program, which has to be updated there. A service mesh combines both: the choice is made next to the program, by a proxy that belongs to the platform.

## CODE_OUTPUT MEDIUM
Instances count as alive if their last sign of life is at most 90 seconds old. What is printed?
```java
import java.util.*;

public class Main {
    static final Map<String, Integer> lastSeen = new TreeMap<>();

    static List<String> alive(int now) {
        return lastSeen.entrySet().stream().filter(e -> now - e.getValue() <= 90).map(Map.Entry::getKey).toList();
    }

    public static void main(String[] args) {
        lastSeen.put("a", 0);
        lastSeen.put("b", 0);
        lastSeen.put("a", 30);              // b crashes at second 5, a continues
        System.out.print(alive(60) + " ");
        lastSeen.put("a", 60);
        lastSeen.put("a", 90);
        System.out.println(alive(90) + " " + alive(91));
    }
}
```
ANSWER: `[a, b] [a, b] [a]`. Although `b` crashed at second 5, it is still in the list up to second 90.
WHY: During this time, half of all calls would go to an instance that no longer exists. With Eureka, the delay of the lists in the clients is added. This is why every caller needs a short connection timeout and an attempt with a different instance.

## MULTIPLE_CHOICE HARD
In a Eureka environment, the network between Eureka and half of the services is interrupted for two minutes. The services themselves are running and can reach each other. What does Eureka do by default?
OPTIONS:
( ) It removes all silent instances, so that nobody calls them
( ) It stops, so as not to supply wrong data
(*) It keeps the entries, since a sudden loss of many signs of life points to a network problem
( ) It restarts the services
ANSWER: This is self-preservation. If the signs of life fall below a threshold (85 percent of those expected), nothing is removed any more.
WHY: If it removed them, the callers would find nobody although everything is running, so a small disturbance would become a total failure. The price: instances that have really crashed also remain in the list. The caller has to be able to deal with that.

## CODING HARD
Write a choice of instance according to "power of two choices": pick two different instances at random and take the one with fewer open requests. The number of open requests must also be correct after an exception.
ANSWER: A counter per instance that is increased before the call and reduced in `finally`.
WHY: Simple rotation ignores that one instance may be slow: it continues to receive the same number, and requests pile up. Always choosing the one with the least load would send everybody to the same new one at once. Two random ones avoid both, at almost no cost. Envoy uses this for "least request" too.
EXAMPLE:
```java
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

class TwoChoices {
    private final Map<String, AtomicInteger> open = new ConcurrentHashMap<>();
    private final Random random;

    TwoChoices(Random random) { this.random = random; }

    String choose(List<String> instances) {
        if (instances.isEmpty()) throw new IllegalStateException("no instance available");
        if (instances.size() == 1) return instances.getFirst();
        int first = random.nextInt(instances.size());
        int second = random.nextInt(instances.size() - 1);
        if (second >= first) second++;                                  // guaranteed to be a different one
        String a = instances.get(first);
        String b = instances.get(second);
        return openRequests(b) < openRequests(a) ? b : a;
    }

    <T> T call(List<String> instances, Function<String, T> request) {
        String instance = choose(instances);
        AtomicInteger counter = open.computeIfAbsent(instance, i -> new AtomicInteger());
        counter.incrementAndGet();
        try {
            return request.apply(instance);
        } finally {
            counter.decrementAndGet();
        }
    }

    int openRequests(String instance) {
        AtomicInteger counter = open.get(instance);
        return counter == null ? 0 : counter.get();
    }
}
```

## SCENARIO HARD
With every release on Kubernetes, there are about 30 errors "connection refused" and "connection reset", although new pods only receive traffic when they are ready. Where do they come from, and how do you get to zero?
ANSWER: The errors come from the **old** pods when stopping. Kubernetes sends the stop signal and removes the pod from the distribution at the same time. Until all nodes know this, a few seconds pass, during which requests still arrive.
- A `preStop` pause of 5 to 10 seconds: the pod continues to answer while it is taken out of the distribution. Kubernetes offers a `sleep` action for this.
- Finish running requests: `server.shutdown=graceful` (default in Spring Boot) with `spring.lifecycle.timeout-per-shutdown-phase`.
- `terminationGracePeriodSeconds` greater than pause plus shutdown time, since otherwise it is ended forcibly.
- Check that the program receives the signal: with a shell as the first process in the container, it may never reach Java. Use the exec form of `ENTRYPOINT`.
- Close long-lived connections in an orderly way, so that clients open new ones.
- Prove it: constant load during a release, and count errors. Repeat this as an automatic test.
WHY: Readiness only controls the beginning. For the end, sign off, wait, finish, stop applies, in this order.

# Subtopic: Spring Cloud › Config server

# Lesson

## TEXT Big picture
The same program runs on the developer's computer, in the test environment and in production. What differs are addresses, limits, switches and passwords. These values do not belong in the code, and the program must not be rebuilt for them. With one service, environment variables are enough. With twenty, somebody has to change the same value in twenty places, and nobody knows which one applies where. A config server keeps all settings in one place, usually a Git repository, and supplies them on request. This lesson shows how values are put together, how a change reaches running services, and why configuration deserves the same care as code.

## TEXT Level 1: Basics
Think of a chain of bakeries. The recipe is the same everywhere: that is the program. Opening hours and prices differ per branch: that is the configuration.

If each branch has its own slip of paper, nobody at headquarters knows what applies. So there is one folder with a general sheet for all, and one sheet per branch with the exceptions. What is on the branch sheet counts. And if somebody changes something, it says who and when.

## TABLE Key terms
| Term | Meaning | Example |
| Application | Name of the service | booking |
| Profile | Environment | prod, test |
| Label | Version of the configuration | Git branch |
| Property source | One source of values | booking-prod.yml |
| Precedence | Which source wins | Special before general |
| Refresh | Take over without a restart | @RefreshScope |

## CODE First example
The files in the Git repository. The more specific the name, the stronger it is.
```yaml
# application.yml: applies to all services
cinema:
  currency: EUR
  payment-timeout: 5s
---
# booking.yml: only for the booking service, in all environments
cinema:
  reservation-minutes: 15
---
# booking-prod.yml: only booking, only production
cinema:
  payment-timeout: 8s
```

## STEPS Level 2: Working knowledge
Setting it up:
1. An application with spring-cloud-config-server and @EnableConfigServer, plus the address of the Git repository.
2. In each service, the starter spring-cloud-starter-config and spring.config.import with the address.
3. The service asks with its name, its profile and, if required, a label.

The order, strongest first:
4. booking-prod.yml, then application-prod.yml, then booking.yml, then application.yml.
5. Environment variables and command line of the service still win over imported files, so that something can be changed in an emergency.

Using values:
6. A record with @ConfigurationProperties, checked with @Validated. Wrong values then stop the start and not the first customer.

Changing values:
7. Pull request, review, merge.
8. Restart in stages. This is the simplest and most predictable way.
9. Or trigger a refresh, if a restart is too expensive.

Secrets do not belong in it in plain text: use Vault or the secret store of the platform.

## DIAGRAM From the change to the service
Pull request -> Git repository : after review
Git repository -> Config server : reads
Config server -> Test environment : first
Test environment -> Production, one instance : works
Production, one instance -> Production, all : no errors

## TEXT Level 3: Advanced
Behaviour during a failure is decided by one word. With optional:configserver: the service starts even without the server, with its built-in values. Without optional, it does not start. For safety-relevant settings, not starting is better, since otherwise production runs with test values. With spring.cloud.config.fail-fast=true and spring.cloud.config.retry.enabled=true, the client repeats the attempt a few times before it gives up.

A running service is not affected if the server fails, as it has read its values already. But no new instance can start, precisely when the load is rising. So run two instances, and make sure they keep a copy of the repository.

Refresh changes only beans with @RefreshScope and @ConfigurationProperties. A connection pool or a thread pool does not automatically change its size. For a while, different instances have different values. For this reason, many teams prefer a restart in stages.

On Kubernetes, ConfigMaps and Secrets do a large part of the job: values are versioned with the deployment, and an incorrect change can be rolled back together with the program. A config server is worthwhile there mainly if services also run elsewhere.

Feature flags are something else. They change often, per user or percentage, and need an interface for the business. Use a tool for this, and remove old flags.

## CODE Production example
How values from several sources are combined, and where each comes from. This question is the most frequent one when searching for errors.
```java
import java.util.*;

/** Sources from strong to weak, like the answer of a config server. */
class LayeredConfig {
    record Source(String name, Map<String, String> values) {}
    record Resolved(String value, String from, List<String> hides) {}

    private final List<Source> sources;

    LayeredConfig(List<Source> strongestFirst) { this.sources = List.copyOf(strongestFirst); }

    Optional<Resolved> resolve(String key) {
        List<Source> containing = sources.stream().filter(source -> source.values().containsKey(key)).toList();
        if (containing.isEmpty()) return Optional.empty();
        Source winner = containing.getFirst();
        return Optional.of(new Resolved(winner.values().get(key), winner.name(),
                containing.stream().skip(1).map(Source::name).toList()));
    }

    /** What changes between two states? For the review, before it goes to production. */
    static SortedMap<String, String> diff(LayeredConfig before, LayeredConfig after) {
        SortedMap<String, String> changes = new TreeMap<>();
        Set<String> keys = new HashSet<>(before.keys());
        keys.addAll(after.keys());
        for (String key : keys) {
            String old = before.resolve(key).map(Resolved::value).orElse("(none)");
            String now = after.resolve(key).map(Resolved::value).orElse("(none)");
            if (!old.equals(now)) changes.put(key, old + " -> " + now);
        }
        return changes;
    }

    private Set<String> keys() {
        Set<String> keys = new HashSet<>();
        sources.forEach(source -> keys.addAll(source.values().keySet()));
        return keys;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| One to three services | Environment variables | Nothing to operate |
| Everything on Kubernetes | ConfigMap, Secret, GitOps | Versioned with the release |
| Many Spring services, ordinary servers | Config Server | One place |
| Passwords, keys | Vault or secret store | Access, rotation |
| Switch per user or percent | Feature flag tool | For the business |

## TEXT Level 4: Architect
Configuration changes cause as many failures as code, but are often treated more carelessly: no test, no stages, immediately everywhere. So apply the same rules: review, automatic check, first one instance, then all, with a fast way back.

Less is more. Every setting that nobody ever changes is a constant and belongs in the code. Every setting that must be different per environment is a difference that is not tested.

Separate by responsibility: whoever may change limits must not automatically see passwords.

## TEXT A design decision
Twenty services have 300 settings in environment variables, and nobody knows which are still used. Option one: a config server with everything. Option two: first tidy up, then ConfigMaps in the Git repository of each service. Option three: a central database for settings.

The team evaluates: 180 are the same everywhere and become defaults in the code, 70 are unused. The remaining 50 are clear. As everything runs on Kubernetes, it chooses option two. A config server would have moved the disorder and not removed it.

## LIST Common mistakes
- Password in the Git repository. Readable for ever. Secret store.
- Change goes everywhere at once. Everything fails at once. In stages.
- No check of values. Error only with the customer. @Validated.
- optional: in production. Starts with wrong values. Mandatory.
- 300 settings. Nobody has an overview. Constants into the code.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why configuration outside? | One program, several environments |
| Working | Which file wins? | Special before general |
| Advanced | What if the server is down? | Running ones continue, starts fail |
| Architect | Is it needed on Kubernetes? | ConfigMap, GitOps |

## LIST Remember
- One program, many environments.
- The more specific source wins.
- Check values at the start.
- Treat changes like code.
- Secrets separately.

# Questions

## CODE_OUTPUT MEDIUM
A service `booking` runs with the profile `prod`. The sources are combined from weak to strong. What is printed?
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<String, Map<String, String>> files = Map.of(
                "application", Map.of("timeout", "5s", "currency", "EUR", "limit", "10"),
                "booking", Map.of("limit", "20"),
                "application-prod", Map.of("timeout", "8s", "limit", "30"),
                "payment-prod", Map.of("currency", "USD"));

        Map<String, String> result = new TreeMap<>();
        for (String name : List.of("application", "booking", "application-prod", "booking-prod")) {
            result.putAll(files.getOrDefault(name, Map.of()));
        }
        System.out.println(result);
    }
}
```
ANSWER: `{currency=EUR, limit=30, timeout=8s}`. `application-prod` overrides `booking`, as files with a profile are stronger than those without. The file for `payment` does not matter here.
WHY: The value `limit=30` is surprising to many: the general production file beats the special file of the service. If booking needs its own value in production, it must be in `booking-prod.yml`. The endpoint `/actuator/env` shows for each value where it comes from.

## THEORY HARD
A service imports with `optional:configserver:http://config:8888`. What can go wrong in production, and how do you do it better?
ANSWER: If the server is not reachable at the start, the service starts anyway with the values from its JAR. These are often those for development: a test address for payments, a missing limit, a switch that is off. The start looks successful, and only customers notice the error. Better: leave out `optional:` in production, so that the start fails and the old instances continue to run. In addition, allow a few repeated attempts, run the server redundantly, and give critical values no default at all, but check them with `@Validated`.
WHY: The rule is: rather fail loudly at the start than run quietly with wrong values. During a release in stages, a failed start is harmless, since the previous version continues to serve requests.

## SCENARIO HARD
At 14:00, all 15 services fail at the same time. Two minutes before, somebody changed `connection-timeout: 5s` to `connection-timeout: 5` in the central configuration. How do you react, and what prevents a repetition?
ANSWER: Without a unit, `5` is read as 5 milliseconds for a `Duration`, so all connections break off.
- Immediately: take back the change in Git and refresh or restart the services. Rolling back comes before analysing.
- Check that everybody has really received the old value (`/actuator/env` or a metric with the version of the configuration).
- Types and limits: `@ConfigurationProperties` with `Duration` and `@DurationMin(millis = 100)`. With this, the start fails instead of the operation.
- An automatic test in the configuration repository that loads the files of every service and validates them.
- Distribute changes in stages: test environment, one instance, one service, all, with an automatic stop if the error rate rises.
- Do not refresh all services at the same time through one event.
- Require a unit by convention, and review for changes in the common file, since it affects everybody.
WHY: A central configuration is also a central risk. It needs at least the same protection as a release, which would never have gone to 15 services at the same time.

# Subtopic: Spring Cloud › Circuit breaker and resilience

# Lesson

## TEXT Big picture
The most dangerous neighbour is not a dead one but a slow one. If a service is down, the call fails at once. If it needs 30 seconds, every caller keeps a thread and a connection during this time, until none are left. Then the caller is dead too, then its callers, and in the end a failed rating service has brought down the entire shop. Resilience means interrupting this chain. The tools are simple: time limit, repetition with a pause, limit on parallel calls, circuit breaker and fallback. The difficult part is to combine and set them correctly. This lesson shows how the circuit breaker works, in which order the tools are applied, and what a good fallback looks like.

## TEXT Level 1: Basics
Think of the fuse in your home. If a device has a short circuit, the fuse switches off before the cables burn. You do not try to switch it on again every second, but wait, plug out the device, and try it once. If it holds, everything is fine. If it trips again, you wait longer.

And a ship has bulkheads: walls that divide the hull. If one chamber fills with water, the ship nevertheless stays afloat.

## TABLE Key terms
| Term | Meaning | Example |
| Timeout | Longest waiting time | 800 ms |
| Retry | Another attempt | 2, with a pause |
| Backoff with jitter | Growing, random pause | 100, 230, 390 ms |
| Circuit breaker | Closed, open, half-open | Over 50 percent errors |
| Bulkhead | Limit on parallel calls | At most 20 |
| Fallback | Replacement answer | Last known value |

## CODE First example
With Spring Cloud Circuit Breaker: the call, and what happens instead.
```java
@Service
class RatingClient {
    private final RestClient http;
    private final CircuitBreaker breaker;

    RatingClient(RestClient.Builder builder, CircuitBreakerFactory<?, ?> factory) {
        this.http = builder.baseUrl("http://localhost:9104").build();
        this.breaker = factory.create("ratings");
    }

    /** Empty: currently no rating. The page is displayed without stars. */
    Optional<Double> rating(int filmId) {
        return breaker.run(
                () -> Optional.ofNullable(http.get().uri("/ratings/{id}", filmId).retrieve().body(Double.class)),
                failure -> Optional.empty());
    }
}
```

## STEPS Level 2: Working knowledge
For every call over the network, in this order:
1. Time limit. Without it, nothing else works.
2. Is the call necessary for the answer? If not, plan a fallback.
3. May it be repeated? Only idempotent calls, only temporary errors, at most two repetitions, with a growing random pause.
4. Limit parallel calls, so that one slow neighbour cannot use all threads.
5. Circuit breaker, so that a sick service is left in peace.

Setting the circuit breaker (Resilience4j):
6. sliding-window-size: how many calls are considered, for example 50.
7. minimum-number-of-calls: do not judge before, for example 20.
8. failure-rate-threshold: open above 50 percent.
9. slow-call-duration-threshold: slow calls also count as bad.
10. wait-duration-in-open-state: 10 to 30 seconds until the next attempt.
11. Do not count business errors such as 404 as failures.

Afterwards: metrics and an alarm on "open". And try it out by really slowing down the neighbour.

## DIAGRAM States of the circuit breaker
Closed -> Open : too many errors
Open -> Fallback : at once, no call
Open -> Half-open : waiting time over
Half-open -> Closed : trial calls succeed
Half-open -> Open : trial calls fail

## TEXT Level 3: Advanced
Order matters. In Resilience4j, by default the repetition is outside, and inside it the circuit breaker, limiter, time limit and bulkhead. So each attempt counts individually for the circuit breaker, and each has its own time limit. The total time is then attempts times limit plus pauses. This sum must fit into the time that the caller has.

Without a random part, all clients that failed at the same moment come back at the same moment. Jitter spreads them out.

A circuit breaker works per instance of your program. With 30 instances, each one has to gather experience itself. This is usually good: it reacts to its own view of the network.

Little's law helps with the bulkhead: parallel calls = rate times duration. With 100 calls a second of 50 ms each, 5 are open at the same time. A limit of 20 leaves room and takes effect as soon as the duration quadruples. With virtual threads, the natural limit of the thread pool disappears, so an explicit one is even more important.

Load shedding: if your own service is overloaded, it should refuse early with 503 rather than answer everybody too late. An answer that nobody is waiting for any more is wasted work.

A fallback must not be more dangerous than the failure. If it asks the database instead of the cache, it brings down the database as well. And it must be recognisable: the price "0" is not a fallback but a loss.

## CODE Production example
A small circuit breaker with a sliding window. The library does the same with more options, but the decisions are visible here.
```java
import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.LongSupplier;

class SimpleBreaker {
    enum State { CLOSED, OPEN, HALF_OPEN }

    static class OpenException extends RuntimeException { OpenException() { super("circuit breaker is open"); } }
    private final int window;
    private final double threshold;
    private final long openMillis;
    private final LongSupplier clock;
    private final Deque<Boolean> failures = new ArrayDeque<>();
    private State state = State.CLOSED;
    private long openedAt;

    SimpleBreaker(int window, double threshold, long openMillis, LongSupplier clock) {
        this.window = window; this.threshold = threshold;
        this.openMillis = openMillis; this.clock = clock;
    }

    <T> T call(Callable<T> work) throws Exception {
        beforeCall();
        try {
            T result = work.call();                       // outside the lock: calls run in parallel
            afterCall(false);
            return result;
        } catch (Exception e) {
            afterCall(true);
            throw e;
        }
    }

    private synchronized void beforeCall() {
        if (state == State.OPEN && clock.getAsLong() - openedAt >= openMillis) {
            state = State.HALF_OPEN;                      // this caller carries out the trial
            return;
        }
        if (state != State.CLOSED) throw new OpenException();
    }

    private synchronized void afterCall(boolean failed) {
        if (state == State.HALF_OPEN) {
            if (failed) open(); else { state = State.CLOSED; failures.clear(); }
            return;
        }
        if (state == State.OPEN) return;                  // a late answer from before
        failures.addLast(failed);
        if (failures.size() > window) failures.removeFirst();
        long failedCalls = failures.stream().filter(f -> f).count();
        if (failures.size() == window && failedCalls >= threshold * window) open();
    }

    private void open() { state = State.OPEN; openedAt = clock.getAsLong(); failures.clear(); }

    synchronized State state() { return state; }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Rating, recommendations | Fallback: leave out | Page remains useful |
| Exchange rate | Last known value with its age | Better than nothing |
| Payment | Error or later, no replacement | Never invent a success |
| Short network error | One or two repetitions | Usually helps |
| Neighbour overloaded | Circuit breaker, no repetition | Let it recover |

## TEXT Level 4: Architect
Decide per dependency together with the business: what does the customer see if this is missing? This table is worth more than any library. For most, the answer is "leave it out" or "a little older".

Start with time limits and limits on parallel calls. These two prevent most chain reactions. Circuit breakers come after that.

Test it regularly in a protected environment: slow down a neighbour by 5 seconds, and see what happens to the others. An untested fallback usually does not work, since it is only used in an emergency.

## TEXT A design decision
The film page calls five services. If the recommendations are slow, the page takes 30 seconds. Option one: more threads. Option two: a time limit of 300 ms with a fallback "leave out", plus a limit on parallel calls. Option three: asynchronous loading by the browser.

Option one postpones the problem by minutes. The team chooses option two immediately, and later option three for recommendations and ratings, so that the main content appears at once.

## LIST Common mistakes
- No time limit. Everything hangs. The first thing to set.
- Repeating during an overload. Makes it worse. Circuit breaker, budget.
- Fallback invents values. Price 0. Recognisable or an error.
- 404 counted as a failure. Opens for no reason. Only technical errors.
- Never tried out. Does not work in an emergency. Slow down the neighbour.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why is slow worse than down? | Threads, chain reaction |
| Working | What do you set for a call? | Limit, repeat, breaker |
| Advanced | In which order? | Retry outside, total time |
| Architect | What is a good fallback? | Business decides, honest |

## LIST Remember
- Every call has a time limit.
- Repeat little, with a random pause.
- Limit parallel calls.
- Leave the sick in peace.
- Try out the failure.

# Questions

## CODE_OUTPUT HARD
A circuit breaker opens when 3 of the last 5 calls have failed. While open, it refuses 2 calls, and then permits a trial. What is printed? `x` stands for an error, `.` for success.
```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Deque<Character> last = new ArrayDeque<>();
        int refuse = 0;
        boolean trial = false;
        String log = "";
        for (char result : "x.x.x....x".toCharArray()) {
            if (refuse > 0) {
                log += 'O';
                trial = --refuse == 0;
                continue;
            }
            log += result;
            if (trial && result == 'x') { refuse = 2; continue; }
            trial = false;
            last.addLast(result);
            if (last.size() > 5) last.removeFirst();
            if (Collections.frequency(last, 'x') >= 3) { refuse = 2; last.clear(); }
        }
        System.out.println(log);
    }
}
```
ANSWER: `x.x.xOO..x`. After the third error among five calls, it opens and refuses two calls. The next one is the trial and succeeds, so it closes again. The final error is only the first in the new window.
WHY: Because of the refused calls, the failing service had two calls less and could recover. In reality, the waiting time is measured in seconds, not in calls, so that a trial takes place even with little traffic.

## MULTIPLE_CHOICE HARD
A call has a time limit of 2 seconds and up to 3 attempts, with pauses of 200 and 400 ms. The page calling it must answer within 3 seconds. What is the problem?
OPTIONS:
( ) None, since each attempt remains below 3 seconds
( ) The pauses are too short
(*) In the worst case, the call takes 6.6 seconds; the page has long given up while the attempts continue
( ) Three attempts always open the circuit breaker
ANSWER: 3 × 2 s + 0.2 s + 0.4 s = 6.6 s. The total time counts, not the individual one.
WHY: Either shorten the limit per attempt (for example 800 ms with 2 attempts: at most 1.8 s), or place a time limit around everything and pass on the rest. Work for a caller who has left is not only useless, but also burdens the sick service.

## THEORY MEDIUM
Which errors should a circuit breaker count as failures, and which not? Why does it matter?
ANSWER: Count: time limits exceeded, connection errors, 5xx, and calls that are much slower than normal. Do not count: 400, 404, 409, 422 and other answers that show that the service is working and refuses for business reasons. 429 is a borderline case: the service is healthy, but wants fewer requests; it needs a pause according to `Retry-After`.
WHY: If 404 were counted, a crawler that queries non-existent films could open the circuit breaker and block everybody. In Resilience4j: `ignore-exceptions` and `record-exceptions`. Conversely, a service that answers errors with status 200 is never noticed.

## CODING HARD
Write a bulkhead: at most `maxParallel` calls at the same time, and a further one waits at most `maxWaitMillis`, then it is refused. In addition, count the refusals. An interruption while waiting must be handled correctly.
ANSWER: A `Semaphore` with `tryAcquire` and a time limit. The permit is returned in `finally`, but only if it was obtained.
WHY: The waiting time should be short (0 to 50 ms), since a long queue is just as harmful as no limit. With virtual threads, the limit is particularly important: there is no thread pool any more that would incidentally have limited the number. In Spring Framework 7, `@ConcurrencyLimit` does something similar, but waits by default instead of refusing.
EXAMPLE:
```java
import java.util.concurrent.*;
import java.util.concurrent.atomic.LongAdder;

class Bulkhead {
    static class FullException extends RuntimeException { FullException(String name) { super(name + " is fully occupied"); } }

    private final String name;
    private final Semaphore permits;
    private final long maxWaitMillis;
    private final LongAdder refused = new LongAdder();

    Bulkhead(String name, int maxParallel, long maxWaitMillis) {
        this.name = name;
        this.permits = new Semaphore(maxParallel);
        this.maxWaitMillis = maxWaitMillis;
    }

    <T> T call(Callable<T> work) throws Exception {
        if (!permits.tryAcquire(maxWaitMillis, TimeUnit.MILLISECONDS)) {   // InterruptedException is passed on
            refused.increment();
            throw new FullException(name);
        }
        try {
            return work.call();
        } finally {
            permits.release();
        }
    }

    long refused() { return refused.sum(); }
}
```

## CODING MEDIUM
Write a function that calculates the pause before attempt `n` (starting with 1): doubled each time from a base, at most a maximum, and chosen randomly between 0 and this value ("full jitter"). It must not overflow even for a large `n`.
ANSWER: Limit the exponent before shifting, then draw a random number.
WHY: Without a random part, clients that failed together come back together and produce the next peak. With full jitter, the attempts are spread evenly over the interval. Some prefer "equal jitter" (half fixed, half random), so that a minimum pause is guaranteed.
EXAMPLE:
```java
import java.util.random.RandomGenerator;

class Backoff {
    static long upperBound(int attempt, long baseMillis, long maxMillis) {
        if (attempt < 1) throw new IllegalArgumentException("attempts start with 1");
        int doublings = Math.min(attempt - 1, 30);                 // 2^30 is enough, no overflow
        return Math.min(maxMillis, baseMillis * (1L << doublings));
    }

    static long pause(int attempt, long baseMillis, long maxMillis, RandomGenerator random) {
        return random.nextLong(upperBound(attempt, baseMillis, maxMillis) + 1);
    }
}
```

## SCENARIO HARD
The recommendation service became slow (8 instead of 0.1 seconds) but returned correct answers. The entire shop failed, although there was a circuit breaker. It never opened. Why, and what do you change?
ANSWER: The circuit breaker only counted errors. The calls were slow but successful, so the error rate was 0 percent, while the callers' threads and connections were used up.
- Set a time limit suited to the normal duration: with 100 ms on average, about 400 ms. Then slow calls become errors and are counted.
- In addition, `slow-call-duration-threshold` and `slow-call-rate-threshold`, so that it reacts to slowness before the limit.
- A limit on parallel calls to this service, for example 10. So it can never occupy more than a small part.
- Its own connection pool per neighbour, so that calls to others do not wait for the same pool.
- Fallback: display the page without recommendations.
- Load recommendations separately in the browser, so that the page no longer depends on them.
- Test: insert a delay of 8 seconds in the test environment, and check that the shop continues to work.
- Alarm for the duration of dependencies, not only for errors.
WHY: Slowness is the more dangerous failure, since nothing reports an error. Exactly for this case, time limit and bulkhead are more important than the circuit breaker.
