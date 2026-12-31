# Topic: Microservices

# Subtopic: Containerization

# Lesson

## TEXT Big picture
"But it works on my computer" was the standard answer for decades. The cause was always the same: a different Java version, a missing file, another time zone. A container packs the program together with everything it needs, except for the kernel of the operating system. The same package runs on the laptop, in the test and in production. For microservices this is the basis, since nobody wants to set up twenty services by hand on servers. This lesson shows how a small, secure image for a Java service is built, how Java deals with the memory limit of a container, and why a container may be thrown away at any time.

## TEXT Level 1: Basics
Think of a shipping container. Nobody at the port has to know whether shoes or bananas are inside. The crane takes hold of the same corners every time. Before containers, each sack was carried individually, and every ship was loaded differently.

A sealed container is not repaired on the way. If something is wrong with its contents, a new one is packed at the factory. It is the same with software: an image is not changed but built anew.

## TABLE Key terms
| Term | Meaning | Example |
| Image | Unchangeable package | booking:1.4.0 |
| Container | Running copy of it | Three from one image |
| Layer | Part of the image, reusable | Libraries |
| Registry | Store for images | GHCR, ECR |
| Digest | Fingerprint of an image | sha256:9f2c... |
| cgroup | Limit for memory, CPU | 512 MB |

## CODE First example
An image in two stages: build with everything that is needed, deliver only what is required for running.
```dockerfile
FROM eclipse-temurin:21-jdk AS build
WORKDIR /work
COPY target/app.jar app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --destination extracted

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 app
# rarely changed first, often changed last
COPY --from=build /work/extracted/dependencies/ ./
COPY --from=build /work/extracted/spring-boot-loader/ ./
COPY --from=build /work/extracted/snapshot-dependencies/ ./
COPY --from=build /work/extracted/application/ ./
USER 10001
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

## STEPS Level 2: Working knowledge
Building a good image:
1. A small base with only the runtime, from a trustworthy source, with a fixed version.
2. Use layers: libraries change rarely, your classes with every build. So only a few kilobytes are transferred each time.
3. Do not run as root. A numeric user, since Kubernetes can check that.
4. ENTRYPOINT in the form with brackets. Then Java itself receives the stop signal.
5. No secrets in the image, not even in a layer deleted later. They can be read out.
6. .dockerignore, so that .git and local settings are not included.

Behaviour of the program:
7. Settings from environment variables.
8. Logs to the console.
9. Files only temporarily. Everything important in a database or object storage.
10. Start quickly, stop cleanly.

In the pipeline:
11. Tag with version or commit, never rely on latest.
12. Scan for known gaps, and rebuild regularly, even without a change to the code.

Without a Dockerfile: mvn spring-boot:build-image creates one with buildpacks.

## DIAGRAM From the code to the container
Source code -> Build stage : compile, test
Build stage -> Image : only the runtime
Image -> Scan : known gaps
Scan -> Registry : tag and digest
Registry -> Test environment : same image
Test environment -> Production : same image

## TEXT Level 3: Advanced
A container is not a small virtual machine but an ordinary process, to which the kernel shows only a section: its own files, its own processes, limited memory. All share one kernel. This is why it starts in milliseconds, and why the separation is weaker.

Java sees the limit of the container. By default, however, the heap receives only 25 percent of it. With 1 GB, 768 MB would be mostly unused. MaxRAMPercentage=70 is a good beginning. The rest is needed for threads, classes, compiled code and buffers. If heap and rest together exceed the limit, the kernel ends the process immediately, without an exception and without a log entry: exit code 137.

CPU: with a limit of one CPU, Java sees one processor and chooses fewer threads and possibly the simple garbage collector (serial). With tight limits, the process is slowed down in slices of 100 ms, visible as strange pauses.

Start time: class data sharing and, from Java 24 on, the AOT cache shorten it noticeably. A native image with GraalVM starts in a fraction of a second, but takes a long time to build and has restrictions with reflection.

Distroless images contain neither a shell nor a package manager. This reduces the attack surface and the number of reported gaps. For searching for errors, a temporary debug container is attached.

A tag can be moved, a digest cannot. If you want to be certain what is running, use the digest.

## CODE Production example
Checking at the start whether the settings fit the container. Many surprises in operation can be recognised in the first second.
```java
import java.util.*;

record Memory(long limitMb, long maxHeapMb, int maxThreads, long directMb) {}

class MemoryPlan {
    private static final long METASPACE_AND_CODE_MB = 200;      // typical for a Spring Boot service, measure your own
    private static final long STACK_KB = 1024;                  // per platform thread, upper bound

    /** Upper estimate of what the process can need. */
    static long neededMb(Memory m) {
        return m.maxHeapMb() + METASPACE_AND_CODE_MB + m.maxThreads() * STACK_KB / 1024 + m.directMb();
    }

    static List<String> warnings(Memory m) {
        List<String> warnings = new ArrayList<>();
        long needed = neededMb(m);
        if (needed > m.limitMb()) {
            warnings.add("may need " + needed + " MB, limit is " + m.limitMb() + ": danger of exit code 137");
        }
        if (m.maxHeapMb() < m.limitMb() * 0.4) {
            warnings.add("heap uses only " + 100 * m.maxHeapMb() / m.limitMb() + " percent of the limit");
        }
        return warnings;
    }

    static Memory ofThisProcess(long limitMb, int maxThreads) {
        long heap = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        return new Memory(limitMb, heap, maxThreads, 0);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Full control, special needs | Dockerfile | Everything visible |
| Many equal Spring services | Buildpacks | Uniform, maintained centrally |
| High security | Distroless | No shell |
| Start in milliseconds | Native image | Functions, scaling to zero |
| Untrusted foreign code | Virtual machine | Stronger separation |

## TEXT Level 4: Architect
Provide one common base image or one common build for all services. If there is a gap in the JDK, only one place is corrected, and all services are rebuilt automatically. With twenty different Dockerfiles, this takes weeks.

Build once, and move the same image through all environments. If a separate one is built for production, something is running there that nobody has tested.

Secure the origin: signed images, a list of contents (SBOM), and a cluster that accepts only signed images from your own registry.

## TEXT A design decision
An image is 900 MB in size, needs four minutes to transfer, and the scan reports 140 gaps. Option one: ignore the gaps, as they are not used. Option two: JRE instead of JDK, two stages, layers. Option three: native image.

Option three would shorten the start, but the application uses a lot of reflection. The team chooses option two. 260 MB remain, of which only 2 MB are new per release, and 11 gaps are left, which are corrected by a weekly rebuild.

## LIST Common mistakes
- Running as root. Danger in case of a breakout. Own user.
- latest as a tag. Nobody knows what is running. Version or digest.
- Secret in a layer. Can be read. Supply at the start.
- Heap equal to the limit. Exit code 137. Leave about 30 percent.
- Data in the container. Gone with the next release. Outside.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Image or container? | Package, running copy |
| Working | How do you build a small one? | Two stages, JRE, layers |
| Advanced | What does exit code 137 mean? | Memory limit, heap plus rest |
| Architect | How do you keep 30 images secure? | Common base, scan, rebuild |

## LIST Remember
- Build once, run everywhere.
- Never repair, always build anew.
- Not as root, no secrets.
- Heap is not everything.
- Whatever is in the container is temporary.

# Questions

## CODE_OUTPUT MEDIUM
A container has a limit of 1024 MB. The estimate considers heap, 200 MB for classes and code, and 1 MB per thread. What is printed?
```java
public class Main {
    static String check(int limitMb, int heapPercent, int threads) {
        int heap = limitMb * heapPercent / 100;
        int needed = heap + 200 + threads;
        return heap + "+" + (needed - heap) + (needed > limitMb ? " too much" : " ok");
    }

    public static void main(String[] args) {
        System.out.println(check(1024, 25, 50) + ", " + check(1024, 70, 50) + ", "
                + check(1024, 70, 200) + ", " + check(1024, 90, 50));
    }
}
```
ANSWER: `256+250 ok, 716+250 ok, 716+400 too much, 921+250 too much`. With the default of 25 percent, half of the memory is unused. 70 percent fits with 50 threads, but no longer with 200.
WHY: The number is an upper estimate, since stacks are rarely completely used. Nevertheless it shows why heap and limit must not be equal. In operation, compare with the real consumption of the process (RSS) and not only with the heap.

## MULTIPLE_CHOICE HARD
A Dockerfile ends with `ENTRYPOINT java -jar app.jar` (without brackets). When stopping, the container is always ended only after 10 seconds, and running requests are lost. Why?
OPTIONS:
( ) Java does not support stop signals in containers
( ) `EXPOSE` is missing
(*) A shell is started as the first process; it receives the stop signal and may not pass it on, so Java never learns of it
( ) The image has too many layers
ANSWER: The form without brackets is carried out as `/bin/sh -c "java -jar app.jar"`. After the period has expired, everything is ended forcibly.
WHY: With `ENTRYPOINT ["java", "-jar", "app.jar"]`, Java is process number 1, receives the signal and shuts down cleanly. Some shells replace themselves with the last command, so the error does not occur with every base image, which makes it difficult to find. If a script is needed, it should end with `exec java ...`.

## SCENARIO HARD
A service is restarted several times a day. `kubectl describe pod` shows "OOMKilled, exit code 137". The logs contain no `OutOfMemoryError`, and the heap is at most 60 percent full. What is going on?
ANSWER: The kernel ended the process because the entire memory exceeded the limit, not because the heap was full. So Java noticed nothing.
- Determine the total: heap, metaspace, compiled code, thread stacks, direct buffers, native libraries. Native Memory Tracking (`-XX:NativeMemoryTracking=summary` and `jcmd <pid> VM.native_memory`) shows most of it.
- Look at the course: if it increases steadily, there is a leak outside the heap, for example unclosed streams, buffers of the network library or continuously generated classes. If it jumps, look for the triggering request, such as image processing.
- Check the number of threads: 800 threads at up to 1 MB each.
- Short term: raise the limit or reduce `MaxRAMPercentage` so that more remains for the rest.
- Set limits: `-XX:MaxMetaspaceSize`, `-XX:MaxDirectMemorySize`. Then an exception with a stack trace comes instead of a silent end.
- Set memory request and limit to the same value, so that the pod is not surprised by neighbours.
- Record the total memory of the process as a metric, with an alarm at 90 percent of the limit.
WHY: `OutOfMemoryError` and OOMKilled are two different things. The first comes from Java, the second from the kernel, and they have different causes and remedies.

# Subtopic: Orchestration

# Lesson

## TEXT Big picture
Starting one container is a command. Keeping two hundred running on thirty machines is a full-time job: if a machine fails, everything on it must be started elsewhere, new versions have to be distributed without interruption, and at peak times more copies are needed. An orchestrator takes this over. You describe what the state should be ("three copies of version 1.4"), and it ensures that this is the case, day and night. Kubernetes is the standard for this. This lesson explains what a developer has to know about it: how a service is described, how it is recognised as healthy, how releases take place without failure, and which settings most often cause trouble.

## TEXT Level 1: Basics
Think of the thermostat of a heating system. You do not say "turn on for ten minutes", but "21 degrees". The thermostat measures constantly and acts when something deviates. If somebody opens a window, it heats more, without being told.

This is how Kubernetes works. You set the target, and controllers compare it with reality all the time. If you end a copy by hand, a new one appears immediately, because the target still says three.

## TABLE Key terms
| Term | Meaning | Example |
| Pod | Smallest unit, one or a few containers | One copy of booking |
| Deployment | Desired number and version | 3 times 1.4.0 |
| Service | Fixed name in front of changing pods | booking |
| Probe | Question about health | /actuator/health |
| Request | Guaranteed resources | 512 MB, 0.5 CPU |
| Limit | Upper bound | 512 MB |
| Rolling update | Replace bit by bit | One more, none less |

## CODE First example
A complete Deployment for a Spring Boot service, with everything that belongs in it for operation.
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: booking
spec:
  replicas: 3
  selector:
    matchLabels: { app: booking }
  strategy:
    rollingUpdate: { maxSurge: 1, maxUnavailable: 0 }     # never fewer than three
  template:
    metadata:
      labels: { app: booking }
    spec:
      terminationGracePeriodSeconds: 45
      containers:
        - name: booking
          image: registry.cinema.example/booking:1.4.0
          ports: [{ containerPort: 8080 }]
          envFrom:
            - configMapRef: { name: booking-config }
            - secretRef: { name: booking-secret }
          startupProbe:
            httpGet: { path: /actuator/health/liveness, port: 8080 }
            periodSeconds: 2
            failureThreshold: 60                           # up to two minutes to start
          livenessProbe:
            httpGet: { path: /actuator/health/liveness, port: 8080 }
          readinessProbe:
            httpGet: { path: /actuator/health/readiness, port: 8080 }
          resources:
            requests: { cpu: 500m, memory: 768Mi }
            limits: { memory: 768Mi }
          lifecycle:
            preStop: { sleep: { seconds: 5 } }             # others still have the old list
          securityContext:
            runAsNonRoot: true
            allowPrivilegeEscalation: false
```

## STEPS Level 2: Working knowledge
The three questions about health:
1. Startup: has it finished starting? Until then, the other two are not asked.
2. Liveness: is it hopelessly stuck? If yes, it is restarted. Must never depend on others.
3. Readiness: can it work at the moment? If not, it gets no requests, but is not restarted.

Resources:
4. Request according to measurement. The scheduler plans with it.
5. Memory: request equal to limit. Exceeding it means the end.
6. CPU: a request, but often no limit, since otherwise it is slowed down although the machine is idle.

Looking for errors:
7. kubectl get pods: which state?
8. kubectl describe pod: the events at the bottom usually state the reason.
9. kubectl logs with --previous: what did the crashed one say?
10. Pending: not enough resources. ImagePullBackOff: name or rights. CrashLoopBackOff: the program ends by itself.

Going back: kubectl rollout undo, or better, take back the change in Git.

## DIAGRAM Controllers compare target and reality
Git repository -> Deployment : target, version 1.5
Deployment -> New pod : start one
New pod -> Readiness : is it ready
Readiness -> Service : receives requests
Service -> Old pod : taken out
Old pod -> Deployment : next one

## TEXT Level 3: Advanced
A failed probe has consequences. If liveness checks the database, a short database failure restarts all pods at the same time. They all start, load everything anew, and make it worse. Liveness should only fail if a restart really helps.

Readiness with dependencies is also delicate: if a commonly used service is down, all pods of all services report "not ready", and even functions that would work are gone. Only include what makes the pod useless on its own.

Distribute: three copies on the same machine all fail together. topologySpreadConstraints distributes them over machines and zones. A PodDisruptionBudget ensures that maintenance does not remove too many at once.

Scaling: the HorizontalPodAutoscaler adjusts the number according to CPU or your own figures, such as the length of a queue. Java services need time to start and to warm up, so scale early. And more copies mean more database connections: does the database have enough?

Database changes with rolling updates: for a few minutes, old and new versions run simultaneously. So the schema must fit both. First add, then switch over, and remove only in a later release.

Secrets in Kubernetes are only encoded, not encrypted, unless this has been set up. Restrict access, and preferably get them from a vault.

StatefulSets run databases with a fixed identity. That it is possible does not mean that you should do it: a managed database is usually the better choice.

## CODE Production example
The heart of an orchestrator: compare target and reality, and derive steps from it. Repeated calls converge.
```java
import java.util.*;

record Pod(String name, String version, boolean ready) {}
record Target(String version, int replicas, int maxSurge, int maxUnavailable) {}

class RolloutController {
    sealed interface Step permits StartPod, StopPod {}
    record StartPod(String version) implements Step {}
    record StopPod(String name) implements Step {}

    /** Called again and again; empty as soon as the target has been reached. */
    static List<Step> reconcile(Target target, List<Pod> pods) {
        List<Pod> current = pods.stream().filter(pod -> pod.version().equals(target.version())).toList();
        List<Pod> old = pods.stream().filter(pod -> !pod.version().equals(target.version())).toList();
        List<Step> steps = new ArrayList<>();

        int mayStart = target.replicas() + target.maxSurge() - pods.size();
        int missing = target.replicas() - current.size();
        for (int i = 0; i < Math.min(mayStart, missing); i++) steps.add(new StartPod(target.version()));

        long ready = pods.stream().filter(Pod::ready).count();
        long mayStopReady = ready - (target.replicas() - target.maxUnavailable());
        for (Pod pod : old) {
            if (!pod.ready()) steps.add(new StopPod(pod.name()));            // does not serve anybody anyway
            else if (mayStopReady-- > 0) steps.add(new StopPod(pod.name()));
        }
        for (int i = target.replicas(); i < current.size(); i++) steps.add(new StopPod(current.get(i).name()));
        return steps;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Service without its own data | Deployment | Any copy is replaceable |
| Task at a certain time | CronJob | Ends by itself |
| One on every machine | DaemonSet | Log collector |
| Few services, small team | Cloud Run, ECS Express Mode | Less to operate |
| One application on one server | Compose | Kubernetes would be too much |

## TEXT Level 4: Architect
Kubernetes is worthwhile when there are many services and somebody who looks after it. Updates of the cluster alone cost several days a year. Managed offers take over a part, but not the knowledge.

Everything in Git, nothing by hand: a tool such as Argo CD compares the cluster with the repository (GitOps). So it is always clear what is running, who changed it, and how to go back.

Give developers a template with sensible defaults instead of 200 lines of YAML per service. Probes, resources, spreading and security settings should be right from the beginning, without each team learning the same mistakes.

## TEXT A design decision
With each release, users see errors for about 20 seconds. Option one: release at night. Option two: readiness, maxUnavailable 0, a pause before stopping. Option three: double environment with switching (blue-green).

Option one hides the problem and costs sleep. Option three needs twice the resources and is worthwhile for risky changes. The team chooses option two, and proves it with a constant load during the release: no errors. Now it releases during the day.

## LIST Common mistakes
- Liveness checks the database. All restart. Only the process itself.
- No requests. Machines overloaded. Measure and set.
- All copies on one machine. Fail together. Spread them.
- Schema fits only the new version. Errors during the rollout. In stages.
- Changes by hand with kubectl. Nobody knows. Git.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does Kubernetes do? | Target and reality |
| Working | Liveness or readiness? | Restart, take out |
| Advanced | How does a release without failure work? | Surge, probes, preStop, schema |
| Architect | When not Kubernetes? | Team size, simpler services |

## LIST Remember
- Describe the target, not the steps.
- Liveness never depends on others.
- Old and new run side by side.
- Memory: request equal to limit.
- Everything in Git.

# Questions

## CODE_OUTPUT HARD
A rolling update with 3 copies, `maxSurge` 1 and `maxUnavailable` 0. In each round, one is started, and one old one is stopped as soon as the new one is ready. What is printed?
```java
public class Main {
    public static void main(String[] args) {
        int old = 3, fresh = 0, replicas = 3, surge = 1, unavailable = 0;
        int least = Integer.MAX_VALUE, most = 0, rounds = 0;
        while (old > 0 || fresh < replicas) {
            int start = Math.min(replicas + surge - (old + fresh), replicas - fresh);
            most = Math.max(most, old + fresh + start);
            fresh += start;                                          // becomes ready
            int stop = Math.min(old, old + fresh - (replicas - unavailable));
            old -= stop;
            least = Math.min(least, old + fresh);
            rounds++;
        }
        System.out.println(rounds + " rounds, " + least + " to " + most + " copies");
    }
}
```
ANSWER: `3 rounds, 3 to 4 copies`. There are never fewer than three and never more than four.
WHY: This is the careful setting: no loss of capacity, but room for one additional copy is needed. If the cluster has no space left, the update waits. With `maxUnavailable: 1` and `maxSurge: 0`, it would do without additional space, but temporarily there would only be two copies.

## THEORY MEDIUM
What is the difference between `requests` and `limits` in Kubernetes, and what happens if a container exceeds its limit for memory or for CPU?
ANSWER: `requests` are what the scheduler reserves: a pod is only placed on a machine that still has this much available. `limits` are the upper bound during operation. If the memory limit is exceeded, the container is ended (OOMKilled). If the CPU limit is reached, it is only slowed down (throttling): it continues to run, but with pauses.
WHY: Hence the usual recommendation: memory with request equal to limit, as memory cannot be taken back. For CPU, set a request but consider carefully whether a limit is needed, since it slows down even if the machine is idle. In Java, this is particularly noticeable at the start and during garbage collection.

## SCENARIO HARD
The database was not reachable for 40 seconds. Afterwards, the shop was down for another 15 minutes, although the database was running again. All pods had been restarted several times. What happened, and what do you change?
ANSWER: The liveness probe obviously included the database. After a few failed attempts, Kubernetes restarted all pods at once. When starting, all of them opened connections and loaded caches simultaneously, overloaded the database that was just recovering, did not become healthy in time, and were restarted again.
- Liveness only for the process itself: `/actuator/health/liveness`. By default, Spring Boot does not include external systems there.
- For readiness, include the database deliberately or not at all. If all pods are "not ready", nobody gets a sensible error message any more.
- A startup probe with enough time, so that slow starting is not mistaken for a failure.
- When starting: build up connections slowly, repeat with random pauses, do not load the cache completely at once.
- During a failure: answer quickly with 503 instead of hanging, for example with a circuit breaker.
- Repeat the case in the test environment: switch off the database for a minute, and measure how long it takes until everything is normal again.
WHY: Restarting helps against a stuck process, not against a missing neighbour. The automatic system made a disturbance of 40 seconds into one of 15 minutes.

# Subtopic: Security

# Lesson

## TEXT Big picture
A single application has one door. Twenty services have twenty, and between them there are hundreds of connections. The old idea of a safe internal network behind a firewall no longer holds: one stolen password or one gap in a library is enough, and the attacker is inside. If all services there trust each other blindly, they get everything. The answer is called zero trust: every call is checked, no matter where it comes from. This lesson shows how services prove who they are, how the identity of the user is passed on, how secrets are handled, and how to limit the damage when something happens after all.

## TEXT Level 1: Basics
Think of a large office building. In the past, there was only a porter at the entrance. Whoever had got past them could enter any room. Today, every door has a reader. The badge says who you are, and each door decides for itself whether you may enter.

If a badge is lost, it opens only a few doors, and only until this evening. The damage remains limited, even if the porter was asleep.

## TABLE Key terms
| Term | Meaning | Example |
| Zero trust | Check every call | Also internally |
| Service identity | Proof of a program | Certificate, token |
| Token relay | Pass on the token of the user | Same token |
| Token exchange | Swap for a narrower one | Only for payment |
| Least privilege | Only what is needed | Read, not write |
| Secret rotation | Change regularly | Every 30 days |
| Supply chain | Everything built in | Libraries, images |

## CODE First example
A service as a resource server: every request needs a valid token that was issued for this service.
```java
@Configuration
@EnableMethodSecurity
class ApiSecurity {
    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/charges").hasAuthority("SCOPE_payment:charge")
                        .anyRequest().denyAll())                                 // whatever is not listed is closed
                .oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())                                    // no cookies, so no CSRF
                .build();
    }
}
// application.yml: spring.security.oauth2.resourceserver.jwt.issuer-uri and .audiences: payment
```

## STEPS Level 2: Working knowledge
With every incoming call, a service checks:
1. Who is calling? Certificate (mTLS) or token of the service.
2. On whose behalf? Token of the user, checked with signature, issuer, recipient and expiry.
3. May this service call this function?
4. May this user do this with this thing?

Handling secrets:
5. Never in code, image or log.
6. From a vault or the secret store of the platform, supplied at the start.
7. Better none at all: identities of the platform (workload identity) supply short-lived credentials.
8. Practise changing them before it is necessary.

Limiting the damage:
9. Each service has its own database user with only the necessary rights.
10. Network rules: only permitted connections, everything else closed.
11. Outgoing connections too: booking does not need to reach the entire internet.

Continuously:
12. Check libraries and images automatically, and install updates within days.

## DIAGRAM A call that is checked everywhere
Browser -> Gateway : login, token
Gateway -> Booking : token of the user
Booking -> Token server : swap for payment
Token server -> Booking : narrow, short-lived
Booking -> Payment : mTLS and token
Payment -> Own check : service and user

## TEXT Level 3: Advanced
Passing on the original token is simple, but gives every service the full rights of the user in all others. If the statistics service is taken over, the attacker can make payments with the tokens that arrive there. With token exchange (RFC 8693), booking gets a new token: for payment only, only for charging, valid for a minute, and with a note on whose behalf booking is acting.

The confused deputy: a service with many rights carries out something on behalf of somebody who does not have them. For example, booking calls payment with its own identity and passes on a customer number from the request unchecked. So a service must always check the rights of the person behind it, not only its own.

With queues, there is no request with a token. Long-lived user tokens in messages would be dangerous. Instead, the event contains who triggered it, the sender is proven by the access rights to the topic, and the receiver acts with its own rights.

Certificates between services need automation: issuing, renewing, withdrawing. cert-manager or a mesh does this. SPIFFE describes a standard for such identities.

SSRF: if a service fetches an address supplied by the user, it can be misused to reach internal services or the metadata of the cloud. Only permit known destinations, and check after resolving the name.

Errors between services must not contain internal details that then arrive outside.

## CODE Production example
A matrix of permitted calls between services, closed by default, and derived from it the check of what a takeover would mean.
```java
import java.util.*;

record Permission(String caller, String target, String action) {}

class ServicePolicy {
    private final Set<Permission> allowed;

    ServicePolicy(Set<Permission> allowed) { this.allowed = Set.copyOf(allowed); }

    /** callerIdentity comes from the certificate, never from a header that the caller has written itself. */
    boolean allows(String callerIdentity, String target, String action) {
        return callerIdentity != null && allowed.contains(new Permission(callerIdentity, target, action));
    }

    /** What can be reached, directly or in several steps, if this service has been taken over? */
    SortedSet<String> blastRadius(String compromised) {
        SortedSet<String> reached = new TreeSet<>();
        Deque<String> open = new ArrayDeque<>(List.of(compromised));
        while (!open.isEmpty()) {
            String service = open.pop();
            for (Permission permission : allowed) {
                if (permission.caller().equals(service) && !permission.target().equals(compromised)
                        && reached.add(permission.target())) {
                    open.push(permission.target());
                }
            }
        }
        return reached;
    }

    /** Permissions that nobody has used in the observed period: candidates for removal. */
    Set<Permission> unused(Set<Permission> observed) {
        Set<Permission> rest = new HashSet<>(allowed);
        rest.removeAll(observed);
        return rest;
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| User behind it, few services | Token relay | Simple |
| Sensitive target such as payment | Token exchange | Narrow, short |
| No user, a nightly task | Client credentials | Own identity |
| All connections encrypted | Mesh or cert-manager | Automatic |
| Access to cloud services | Workload identity | No secret at all |

## TEXT Level 4: Architect
Plan for an attacker who is already inside. For each service, ask: what can somebody do who controls it? The answer should be short.

Make the secure way the easiest one. If a new service from the template has mTLS, a closed policy, its own database user and automatic updates, nobody has to think of it.

Rules in one place, decisions everywhere: a policy engine such as OPA makes it possible to maintain and test rules centrally, while each service decides locally. For most systems, methods with clear rules in the program are enough.

## TEXT A design decision
All services share one API key for calls among themselves. It is in 18 configurations and has not been changed for three years. Option one: change the key. Option two: one key per connection. Option three: identities by certificate through the mesh, plus rules on who may call whom.

Option one leaves the basic problem. Option two means 60 secrets by hand. The team chooses option three, and as an immediate measure also option one, since former employees know the key.

## LIST Common mistakes
- Internal calls without a check. One gap, everything open. Zero trust.
- One key for everybody. Cannot be changed. Own identity.
- User taken from a plain header. Can be forged. Signed token.
- Everything permitted unless forbidden. Forgotten endpoints. denyAll at the end.
- Updates once a quarter. Known gaps open. Automatically, within days.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is zero trust? | Check every call |
| Working | How do services prove themselves? | mTLS, client credentials |
| Advanced | Relay or exchange? | Recipient, narrow rights |
| Architect | How do you limit damage? | Least privilege, blast radius |

## LIST Remember
- Inside is not safe.
- Service and user are two questions.
- Closed unless permitted.
- The best secret is none.
- Plan for the break-in.

# Questions

## THEORY HARD
What is the "confused deputy" problem? Give an example with microservices and a remedy.
ANSWER: A service with many rights is made to use them for somebody who does not have them. Example: the document service may read all files. The invoice service calls it with its own identity and passes on a file number from the user's request. The user changes the number and receives the file of somebody else, since the document service only checks "is this the invoice service?". Remedy: also pass on on whose behalf the call is made (user token or token exchange), and check the right of this user to the thing there, where the thing is managed.
WHY: Purely technical trust between services, such as mTLS, does not solve this: it answers "which program?", but not "for whom?". Both questions belong to every sensitive call.

## CODING HARD
A service loads pictures from an address supplied by the user. Write a check against SSRF: only `https`, only port 443, no login data in the address, and the resolved IP address must not be private, local or link-local. The name resolution is passed in as a function.
ANSWER: Take the address apart with `URI`, check scheme, port and user info, then check **every** resolved IP address.
WHY: Checking the name is not sufficient: `internal.evil.example` can point to `10.0.0.5` or to the metadata service `169.254.169.254`. In addition, the name may be resolved differently between check and call (DNS rebinding), so connect to the checked address, or use an outgoing proxy that enforces the rules. Redirects must be switched off or checked again. A list of permitted hosts is the best solution whenever possible.
EXAMPLE:
```java
import java.net.*;
import java.util.List;
import java.util.function.Function;

class OutgoingUrlCheck {
    private final Function<String, List<InetAddress>> resolve;

    OutgoingUrlCheck(Function<String, List<InetAddress>> resolve) { this.resolve = resolve; }

    /** Returns the addresses that may be used for the connection. */
    List<InetAddress> check(String url) {
        URI uri = URI.create(url);
        if (!"https".equalsIgnoreCase(uri.getScheme())) throw new SecurityException("only https");
        if (uri.getHost() == null || uri.getUserInfo() != null) throw new SecurityException("invalid host");
        if (uri.getPort() != -1 && uri.getPort() != 443) throw new SecurityException("only port 443");
        List<InetAddress> addresses = resolve.apply(uri.getHost());
        if (addresses.isEmpty()) throw new SecurityException("unknown host");
        for (InetAddress address : addresses) {
            if (isInternal(address)) throw new SecurityException("internal address");
        }
        return addresses;
    }

    private static boolean isInternal(InetAddress address) {
        byte[] bytes = address.getAddress();
        boolean uniqueLocalV6 = bytes.length == 16 && (bytes[0] & 0xfe) == 0xfc;              // fc00::/7
        boolean sharedV4 = bytes.length == 4 && bytes[0] == 100 && (bytes[1] & 0xc0) == 64;   // 100.64.0.0/10
        return address.isLoopbackAddress() || address.isAnyLocalAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress() || uniqueLocalV6 || sharedV4;
    }
}
```

## SCENARIO HARD
On Friday afternoon, a critical gap in a widespread Java library becomes known, and it is already being exploited. You have 30 services. How do you proceed, and what would you like to have prepared?
ANSWER: The first question is always: where do we use it at all?
- Determine who is affected: from the lists of contents (SBOM) of all running images. Without them: search the dependency trees of all repositories, including indirect ones.
- Prioritise: services reachable from outside first.
- Immediate protection until the update: a rule in the web application firewall, a switch in the library, or restricting outgoing connections, since many attacks load something from outside.
- Update: with a common BOM or parent, raise the version in one place, let all pipelines run, and roll out in stages.
- Search for signs of exploitation since the publication, and before that too: unusual outgoing connections, new processes.
- Afterwards, check whether everything is really running with the new version: the running images, not the repositories.
Prepared should be: an SBOM per image, automatic update suggestions, a common base, pipelines that can release 30 services in an hour, network rules for outgoing traffic, and a clear on-call plan.
WHY: The time until the update depends less on the correction than on the overview. Whoever needs two days to find out who is affected has lost them.

# Subtopic: Contract testing

# Lesson

## TEXT Big picture
Twenty services call each other. A change in one can break another, and nobody notices until both are running together. The classic answer was a large test environment with everything in it. It is slow, always somewhat broken, and nobody can say which versions are in it. Contract tests go a different way: each consumer writes down what it really expects from a provider, and the provider checks this in its own pipeline, without the consumer running. So you learn within minutes whether a change will hurt somebody, and who. This lesson shows how such a contract is created, checked and used for the decision to release, and where its limits are.

## TEXT Level 1: Basics
Think of a baker who supplies cafés. One café needs rolls that are at most 8 cm wide, because of its toaster. Another only cares that there are 50 by seven o'clock. Both write this down on a note.

Before the baker changes the recipe, they go through the notes: does it still fit everybody? They do not have to invite all cafés for a trial breakfast. And whatever is not on any note, they may change freely, for example the shape.

## TABLE Key terms
| Term | Meaning | Example |
| Consumer | Who calls | App, booking |
| Provider | Who is called | Film service |
| Pact | File with expectations | JSON |
| Provider state | Required starting situation | Film 7 exists |
| Broker | Store for contracts and results | Pact Broker |
| can-i-deploy | Question before the release | Yes or no |

## CODE First example
The consumer describes its expectation, and tests its own client against a simulated provider at the same time.
```java
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "film-service", pactVersion = PactSpecVersion.V4)
class FilmClientContractTest {

    @Pact(consumer = "booking")
    V4Pact filmExists(PactBuilder builder) {
        return builder.usingLegacyDsl()
                .given("film 7 exists")                                       // the provider prepares this
                .uponReceiving("a request for film 7")
                .method("GET").path("/films/7")
                .willRespondWith()
                .status(200)
                .body(new PactDslJsonBody()
                        .integerType("id", 7)                                 // type counts, not the value
                        .stringType("title", "Alien"))                        // only what booking really uses
                .toPact(V4Pact.class);
    }

    @Test
    void readsTitle(MockServer server) {
        FilmClient client = new FilmClient(server.getUrl());
        assertEquals("Alien", client.title(7));
    }
}
```

## STEPS Level 2: Working knowledge
The process:
1. The consumer writes a test with its expectations. When it runs, the contract file is created.
2. The pipeline of the consumer uploads it to the broker, with its version and branch.
3. The provider fetches all contracts of its consumers, and starts itself in a test.
4. For each expectation, it establishes the state ("film 7 exists"), sends the request to itself and compares.
5. The result goes back to the broker.
6. Before each release, both ask: is my version compatible with everything that is running in production?

Writing good contracts:
7. Only fields that are really used.
8. Types and formats instead of exact values.
9. The error cases that the consumer deals with, for example 404.
10. No business rules. "Discount is 10 percent" belongs in the tests of the provider.

Alternative in the Spring world: Spring Cloud Contract, continued since 2026 outside Spring as Stubborn. There, the contract is with the provider, and stubs for consumers are created from it.

## DIAGRAM Contract between two pipelines
Consumer test -> Contract file : generated
Contract file -> Broker : with version
Broker -> Provider test : fetch all
Provider test -> Broker : result
Broker -> Release consumer : compatible
Broker -> Release provider : compatible

## TEXT Level 3: Advanced
Compatibility is a matter of versions. The broker keeps a matrix: consumer version × provider version = checked, yes or no. What matters is not whether the latest versions fit together but whether the new one fits what is running in production now.

A new expectation is difficult: the consumer wants a field that does not exist yet. Its contract makes the provider's build fail, although it has changed nothing. Pact has pending contracts for this: new ones are checked and reported, but do not break the build until they have been fulfilled once.

Messages can be tested as well: the consumer states which fields of an event it needs, and the provider proves that its code creates such an event. The broker (Kafka) is not involved in this.

Two-sided contracts compare the OpenAPI description of the provider with the expectations of the consumers. This is less strict, since the description is compared and not the running program, but requires less effort.

What contract tests do not find: wrong meaning with the right format, slow answers, wrong configuration, missing rights. So a few tests over everything remain necessary for the most important process.

For public interfaces with unknown consumers, the method is unsuitable. There, comparing the OpenAPI description helps.

## CODE Production example
The question before the release: does this version fit everything that is running in the target environment?
```java
import java.util.*;

record Check(String consumer, String consumerVersion, String provider, String providerVersion, boolean passed) {}
record Relation(String consumer, String provider) {}

class ReleaseGate {
    private final Set<Relation> relations;
    private final List<Check> checks;                                   // later results replace earlier ones

    ReleaseGate(Set<Relation> relations, List<Check> checks) {
        this.relations = Set.copyOf(relations);
        this.checks = List.copyOf(checks);
    }

    /** Empty list: may be released. running: service and version in the target environment. */
    List<String> obstacles(String service, String version, Map<String, String> running) {
        List<String> obstacles = new ArrayList<>();
        for (Relation relation : relations.stream()
                .sorted(Comparator.comparing(Relation::consumer).thenComparing(Relation::provider)).toList()) {
            boolean asConsumer = relation.consumer().equals(service);
            if (!asConsumer && !relation.provider().equals(service)) continue;
            String partner = asConsumer ? relation.provider() : relation.consumer();
            String partnerVersion = running.get(partner);
            if (partnerVersion == null) {
                if (asConsumer) obstacles.add(partner + " is not running there");
                continue;                                               // a missing consumer cannot be broken
            }
            Optional<Boolean> result = asConsumer
                    ? result(service, version, partner, partnerVersion)
                    : result(partner, partnerVersion, service, version);
            if (result.isEmpty()) obstacles.add("not checked with " + partner + " " + partnerVersion);
            else if (!result.get()) obstacles.add("breaks the contract with " + partner + " " + partnerVersion);
        }
        return obstacles;
    }

    private Optional<Boolean> result(String consumer, String consumerVersion, String provider, String providerVersion) {
        return checks.stream()
                .filter(c -> c.consumer().equals(consumer) && c.consumerVersion().equals(consumerVersion)
                        && c.provider().equals(provider) && c.providerVersion().equals(providerVersion))
                .reduce((first, second) -> second).map(Check::passed);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Own services, several teams | Pact with a broker | Knows every consumer |
| Provider leads, all in Spring | Spring Cloud Contract, now Stubborn | Stubs from the provider |
| Public interface | OpenAPI comparison | Consumers unknown |
| Same team, same repository | Ordinary tests | Both change together |
| Most important process | One test over everything | Meaning and configuration |

## TEXT Level 4: Architect
The technology is the smaller part. The larger one is the agreement: a red contract stops the release of the provider, even if "only" another team is affected. Without this commitment, contracts are decoration.

Introduce it where it hurts: with the two services whose interface has caused the most disturbances. If it helps there, others follow by themselves.

The matrix of the broker is also a map: which service uses which fields of which other one? This knowledge is worth a lot when switching something off.

## TEXT A design decision
A film service wants to remove the field releaseYear. Nobody knows who uses it. Option one: ask everybody by email. Option two: remove it and see. Option three: look in the contracts.

By email, four of nine teams answer. In the contracts, one consumer states the field. The team talks to it, waits for its change, and then the build of the film service is green. The removal causes no disturbance.

## LIST Common mistakes
- Complete answer in the contract. Every change breaks it. Only what is used.
- Exact values. Test data become a contract. Types.
- Business rules in the contract. Wrong place. Tests of the provider.
- Red contract ignored. No benefit. Stops the release.
- Only the latest versions compared. Production differs. can-i-deploy.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a contract test? | Expectations of the consumer |
| Working | What belongs in the contract? | Used fields, types, errors |
| Advanced | How do you deal with new expectations? | Pending, order of releases |
| Architect | What do they not replace? | Meaning, one overall test |

## LIST Remember
- The consumer says what it needs.
- The provider checks it by itself.
- What is not in it may change.
- Compatible with production is what counts.
- Without agreement it is only decoration.

# Questions

## MULTIPLE_CHOICE HARD
Booking (consumer) needs a new field `ageLimit` from the film service. In which order are the changes released without a disturbance?
OPTIONS:
( ) Booking first, so that the contract is known; then the film service
( ) Both at exactly the same time
(*) Write the contract with the new expectation, extend and release the film service, then release booking
( ) The order does not matter, since the field is optional
ANSWER: The provider must supply the field before the consumer relies on it. The contract is written first, but only the code of the consumer waits.
WHY: The question "can I deploy?" enforces this order: booking gets a "no" as long as the version of the film service in production has not fulfilled the new contract. When removing a field, the order is reversed: first the consumers, then the provider.

## CODING MEDIUM
Write the comparison of an expectation with a real answer for messages: a consumer states field names with a format as a regular expression, for example `bookingId` → `\d+`, `at` → `\d{4}-\d{2}-\d{2}T.*Z`. The result is a list of deviations. Additional fields in the event are not an error.
ANSWER: Go through the expected fields, and check existence and format for each one.
WHY: Because only what is expected is checked, the provider can add fields without anybody being affected. Formats should be as loose as possible: with `bookingId` → `\d+`, changing over to UUIDs is a break, which is right if the consumer converts it into a number, and unnecessarily strict if it only passes it on.
EXAMPLE:
```java
import java.util.*;
import java.util.regex.Pattern;

class EventExpectation {
    private final Map<String, Pattern> fields = new TreeMap<>();

    EventExpectation field(String name, String regex) {
        fields.put(name, Pattern.compile(regex));
        return this;
    }

    List<String> deviations(Map<String, ?> event) {
        List<String> result = new ArrayList<>();
        fields.forEach((name, pattern) -> {
            Object value = event.get(name);
            if (value == null) result.add(name + " is missing");
            else if (!pattern.matcher(value.toString()).matches()) result.add(name + " has an unexpected format: " + value);
        });
        return result;
    }
}
```

## SCENARIO HARD
Your team is responsible for the customer service. Since yesterday, your pipeline has been red, because the contract of the marketing team expects a field `loyaltyLevel` that has never existed. You urgently need to release a security update. What do you do now, and what do you change permanently?
ANSWER: Your change has not broken anything. A new, still unfulfilled expectation must not hold up the provider.
- Immediately: check whether the contract that is valid for production is fulfilled. This is decisive for the release, not the latest one from a branch. Then release the security update.
- Talk to marketing: is the field an agreed wish or a misunderstanding? A contract is the result of a conversation, not a replacement for it.
- Permanently: activate pending contracts, so that new expectations are reported but do not break the build as long as they have never been fulfilled.
- Check only contracts of relevant versions: those from the main branch and those that are running in the environments, not from every branch.
- Agree on the process: suggestion, conversation, provider implements it, consumer releases.
- Use `can-i-deploy` as the gate for the release instead of the general colour of the build.
WHY: If contracts block teams unfairly, they are switched off after the second time. The rule must be: whoever breaks something that exists must wait. Whoever wants something new waits for the other.

# Subtopic: Service mesh

# Lesson

## TEXT Big picture
Every service needs the same things for its calls: encryption, time limits, repetition, distribution, metrics. In Java, a library does this. But if there are also services in Go, Python and Node, everything has to be built four times and kept up to date in each. A service mesh moves these tasks out of the program: a proxy next to each service, or on each machine, handles all network traffic. The program calls the other one quite normally, and encryption, rules and measurement happen on the way. This is attractive, but it is a further complex system that somebody has to understand and operate. This lesson shows what a mesh does, what it cannot do, and when it is worthwhile.

## TEXT Level 1: Basics
Think of a company in which every department has a secretary's office. If you want to send a letter to another department, you simply give it to your office. It looks for the current address, seals the envelope, sends it again if nobody accepts it, and keeps a record. You yourself only write the letter.

The offices all follow the rules of the head office. If a rule changes, nobody in the departments has to learn anything. But the offices cost salaries, and each letter takes a little longer.

## TABLE Key terms
| Term | Meaning | Example |
| Sidecar | Proxy next to each pod | Envoy |
| Ambient | Proxy per machine instead | Istio ztunnel |
| Data plane | Proxies that handle traffic | Envoy, Linkerd proxy |
| Control plane | Distributes rules and certificates | istiod |
| mTLS | Both sides prove themselves | Automatic |
| Traffic split | Shares per version | 95 to 5 |

## CODE First example
Two rules for Istio: a small share for the new version, and only booking may call payment.
```yaml
apiVersion: networking.istio.io/v1
kind: VirtualService
metadata:
  name: payment
spec:
  hosts: [payment]
  http:
    - timeout: 3s
      retries:
        attempts: 0                       # payments are never repeated by the mesh
      route:
        - destination: { host: payment, subset: v1 }
          weight: 95
        - destination: { host: payment, subset: v2 }
          weight: 5
---
apiVersion: security.istio.io/v1
kind: AuthorizationPolicy
metadata:
  name: payment-callers
spec:
  selector:
    matchLabels: { app: payment }
  action: ALLOW
  rules:
    - from:
        - source: { principals: [cluster.local/ns/shop/sa/booking] }
      to:
        - operation: { methods: [POST], paths: [/charges] }
```

## STEPS Level 2: Working knowledge
What a mesh takes over:
1. Encryption and identity between all services, with automatically renewed certificates.
2. Rules on who may call whom.
3. Distribution per request, also with HTTP/2 and gRPC.
4. Time limits, repetition, taking faulty instances out.
5. Uniform metrics for every connection, without code.
6. Shares per version for careful releases.

What remains in the program:
7. The trace header must be passed on from the incoming to the outgoing request. The mesh cannot know which belong together.
8. Business fallbacks: what is displayed if the rating is missing?
9. Idempotency.
10. The rights of the user to a thing.

Introducing it:
11. Begin with one namespace, only with encryption in the permissive mode.
12. Observe, then enforce it.
13. Then add rules bit by bit. Remove the same functions from the libraries.

## DIAGRAM A call in the mesh
Booking -> Proxy of booking : plain, local
Proxy of booking -> Proxy of payment : mTLS
Proxy of payment -> Payment : rule permits
Control plane -> Proxy of booking : rules, certificates
Control plane -> Proxy of payment : rules, certificates

## TEXT Level 3: Advanced
Two designs. With sidecars, each pod gets its own proxy: strong separation, but memory for every pod, additional start time, and each update of the mesh requires a restart of all pods. Without sidecars, a proxy per machine takes over encryption and identity, and a further one is added only where rules at the HTTP level are needed. Istio calls this ambient mode. Cilium moves a part into the kernel with eBPF.

Each call passes through two proxies. Per call, this is usually about a millisecond or less. With a chain of ten calls, it adds up.

Repetition by the mesh is dangerous. Istio repeats twice by default if the connection could not be established or the request was demonstrably refused. Before version 1.24, this included every 503, and many teams add it again themselves. If the program and the gateway repeat as well, the numbers multiply. For writing calls without an idempotency key, switch it off explicitly.

A 503 can now come from the program, from its proxy or from that of the caller. The logs of the proxy contain short codes for the reason, such as UH (no healthy instance) or UO (circuit breaker). Without this knowledge, one looks in the wrong place.

mTLS proves the program, not the user. A mesh does not replace the check of the token and certainly not the check of rights to a thing.

Order when starting and stopping: if the proxy is not yet ready or has already gone, connections fail. Kubernetes now has real sidecar containers with a defined order for this.

## CODE Production example
What the control plane decides automatically with a careful release: more, hold or go back, from the figures of both versions.
```java
record VersionStats(long requests, long errors, double p99Millis) {
    double errorRate() { return requests == 0 ? 0 : (double) errors / requests; }
}

class CanaryJudge {
    enum Decision { INCREASE, WAIT, ROLL_BACK }

    private static final int[] SHARES = {5, 20, 50, 100};
    private final long minRequests;

    CanaryJudge(long minRequests) { this.minRequests = minRequests; }

    /** Always compare with the old version at the same time, not with yesterday. */
    Decision decide(VersionStats stable, VersionStats canary) {
        boolean manyErrors = canary.errors() >= 10 && canary.errorRate() > 2 * stable.errorRate() + 0.005;
        if (manyErrors) return Decision.ROLL_BACK;                 // do not wait for enough data
        if (canary.requests() < minRequests) return Decision.WAIT;
        if (canary.p99Millis() > 1.5 * stable.p99Millis() + 20) return Decision.ROLL_BACK;
        return Decision.INCREASE;
    }

    static int nextShare(int current, Decision decision) {
        return switch (decision) {
            case ROLL_BACK -> 0;
            case WAIT -> current;
            case INCREASE -> {
                for (int share : SHARES) if (share > current) yield share;
                yield 100;
            }
        };
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Fewer than ten services, only Java | Libraries | Less to operate |
| Many languages, many teams | Mesh | Uniform |
| Only encryption demanded | cert-manager or ambient | Smaller |
| Only a careful release | Argo Rollouts with the gateway | Without a mesh |
| Business fallback | Library in the program | Knows the meaning |

## TEXT Level 4: Architect
A mesh is a platform decision, not one of a single team. It needs people who understand it, since in a disturbance every connection depends on it. Ask first: which concrete requirement do we have that a simpler means does not fulfil? Often it is mTLS for all because of a regulation.

Define what belongs where. Time limits and repetition either in the mesh or in the library, never in both. Write this down, and check it.

Calculate the costs: memory per proxy times number of pods, updates several times a year, training. With 300 pods, 50 MB each are 15 GB, only for the proxies.

## TEXT A design decision
A regulator demands encryption between all 40 services, in four languages. Option one: TLS in each service. Option two: a mesh with sidecars. Option three: a mesh without sidecars, at first only encryption and identity.

Option one means certificates and configuration in 40 places. Option two brings much more than required, and needs a restart of all pods for each update. The team chooses option three. Rules at the HTTP level are added only for payment.

## LIST Common mistakes
- Mesh without a requirement. Complexity without benefit. Name the reason.
- Repeating in the mesh and library. Avalanche, double bookings. One place.
- Trace header not passed on. Loose sections. Pass it on in the program.
- mTLS taken for authorization. Any service may do anything. Rules and tokens.
- Enforced everywhere at once. Failures. Permissive first.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does a mesh do? | Network tasks outside the program |
| Working | What remains in the program? | Trace header, fallback, rights |
| Advanced | Sidecar or ambient? | Memory, updates, layers |
| Architect | When is it worthwhile? | Languages, regulation, team |

## LIST Remember
- The network's tasks, not the business's.
- It proves programs, not users.
- Repeat in one place only.
- Pass on the trace header.
- First the requirement, then the mesh.

# Questions

## THEORY HARD
A mesh supplies mTLS between all services and rules on who may call whom. Why does each service still need its own check of rights?
ANSWER: The mesh proves which **program** is calling, and can permit "booking may call `POST /charges`". It does not know the user behind it, whether they own booking 501, or whether the amount is right. If booking is made to pass on a foreign number, the call is completely in order for the mesh. The check of the token and of the right to the thing requires knowledge of the business and belongs in the service.
WHY: Both levels complement each other: the mesh reduces who can knock at all, and the service decides on the individual case. Some meshes can check a JWT and its claims too, but not who a record belongs to.

## MULTIPLE_CHOICE HARD
After introducing Istio, some customers are charged twice. The payment service sometimes answers slowly with 503, and the application does not repeat. For the whole mesh, `attempts: 2` and `retryOn: 5xx` are set. What is the most probable cause?
OPTIONS:
( ) mTLS duplicates requests for safety
( ) The control plane sends rules twice
(*) The proxy repeats every failed request, including `POST`, although the first one may have been carried out
( ) The sidecar needs too much memory
ANSWER: The mesh knows only the network. It does not know that a charge must not be repeated.
WHY: Switch off repetition for such routes (`attempts: 0`), or restrict it to errors in which the request was demonstrably not processed. In addition, an idempotency key, which makes repetition harmless, no matter who repeats. The defaults of Istio are more careful (since version 1.24, no longer with every 503), but a rule for the whole mesh applies to payments too.

## SCENARIO HARD
Management wants a service mesh, "because everybody has one". You operate 9 services in Java, 30 pods and have two people for the platform. How do you advise?
ANSWER: Ask for the requirements first, and then compare the simplest solution for each.
- Encryption between services: is it required? With cert-manager and Spring Boot SSL bundles, or in the network layer (for example Cilium or WireGuard), it can be achieved with less effort.
- Metrics: Micrometer and OpenTelemetry already supply them, and with more business content.
- Resilience: Resilience4j is sufficient, since everything is Java.
- Careful releases: Argo Rollouts or shares in the gateway.
- Who may call whom: Kubernetes network policies cover the most important part.
- State the costs: several weeks of introduction, updates two to four times a year, additional knowledge for on-call duty, with two people.
- Recommendation: not now. Lay down when it is looked at again: more than about 25 services, several languages, or a regulation that demands proven identities.
- If there is interest, a limited trial in the test environment with a written result.
WHY: The best answer is not "no", but a list of requirements with a solution each. So the decision can be explained and repeated when the situation changes.
