# Topic: Deployment and Observability

# Lesson

## TEXT Big picture
Code is only worth something when it runs for users. Deployment is the way from the finished change to production, observability is the ability to see from outside what is happening inside. Both used to be the job of another department: developers handed over a package, and heard about it again when something broke. Today the team that builds a service usually also runs it. That changes how one writes code, because the person who gets the call at night is the one who can prevent it.

## TEXT Level 1: Basics
Think of an airline. An aircraft is maintained by fixed lists, not by feeling. In flight, instruments show height, speed and fuel, and a recorder writes everything down. New aircraft types first fly few routes. And for each problem there is a practised procedure.

It is the same with services: fixed ways, instruments, careful introduction. Our example is the rental service of a bike rental.

## TABLE Key terms
| Term | Meaning | In the bike rental |
| Artifact | The finished, unchangeable package | Image rental:4f2a1c |
| Pipeline | Automatic way to production | Build, test, deploy |
| Environment | Place where it runs | Test, production |
| Signal | What the service tells about itself | Logs, metrics, traces |
| SLO | Goal for reliability | 99.9 percent succeed |
| Rollback | Back to the last version | In two minutes |

## STEPS Level 2: Working knowledge
The way of a change:
1. A small change with tests goes into the main branch.
2. The pipeline builds one image, exactly once.
3. The same image goes through all environments; only settings differ.
4. In production, it first gets a small part of the traffic.
5. Signals are compared with the old version.
6. All good: all traffic. Not good: back, automatically if possible.
7. What was learned becomes a test, an alarm or a line in the guide.

## DIAGRAM From the change to the user
Commit -> Pipeline : starts
Pipeline -> Image : builds and tests
Image -> Test environment : same image
Test environment -> Production, small part : 5 percent
Production, small part -> Signals : logs, metrics, traces
Signals -> Production, all : good
Signals -> Old version : not good

## TEXT Level 3: Advanced
Small and frequent is safer than large and rare. If a release contains one change, the cause of an error is clear, and going back costs nothing. If it contains 80, nobody knows anything. This sounds contradictory, but research on software delivery has found it again and again: teams that release often also have fewer failures.

Settings do not belong in the image. Otherwise, a different one is tested than the one that runs in production.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do I pack my service? | Docker |
| How does a change get out automatically? | CI and CD |
| Who keeps it running? | Kubernetes basics |
| What happened in this one case? | Logging |
| How is it doing overall, and where is it slow? | Metrics and tracing |
| How do I introduce something safely? | Release strategies |

## TEXT Level 4: Architect
A platform should make the good way the simplest: a new service with pipeline, dashboards and alarms in an hour. If every team builds this itself, twenty versions arise.

Agree on goals with the business. "Always available" costs endlessly much. 99.9 percent allow about 43 minutes of failure per month; as long as this budget is not used up, one may take risks and release quickly.

## TEXT A design decision
A team with three services has to choose where they run. Option one: its own Kubernetes cluster. Option two: a managed container service. Option three: virtual machines with scripts.

The team chooses option two. It gets starting, scaling and certificates without looking after a cluster. For three services, option one would take up a good part of one person's time. If the company already had a cluster with a platform team, this would be the simplest way.

## LIST Common mistakes
- Changing something by hand in production. Nobody knows about it, and it is gone at the next release. Everything through the pipeline.
- Building anew for each environment. Something else runs than was tested. Build once.
- Alarms for everything. After a week, nobody looks. Only what needs a person now.
- Never having practised going back. In an emergency it does not work. Try it monthly.

## LIST Remember
- Build once, run everywhere.
- Small and often is safer.
- Who builds it, runs it.
- Without signals you are flying blind.
- The way back is part of the release.

# Subtopic: Docker

# Lesson

## TEXT Big picture
Docker packs a program together with everything it needs, such as libraries, runtime and files, into an image. From it, containers are started that run the same everywhere. Before 2013, installing was a chapter of its own: the right Java version, the right library, the right folder, and "it works on my computer" was a daily sentence. The image became the common delivery format between developers and operations, and nearly every platform understands it today.

## TEXT Level 1: Basics
Think of shipping containers. In the past, dockers loaded sacks, barrels and boxes one by one. Then came the standard steel box: ships, cranes and lorries do not need to know what is inside.

The image is the sealed box with its list of contents, the container is the box in use. Many can be started from one image. Our example is the rental service in Java.

## TABLE Key terms
| Term | Meaning | Small example |
| Image | Unchangeable package | rental:4f2a1c |
| Container | Running process from an image | Three copies |
| Layer | One step of the image, reusable | Libraries |
| Dockerfile | Instructions for building | FROM, COPY, RUN |
| Registry | Store for images | ghcr.io |
| Volume | Data that outlives the container | Database files |
| Digest | Exact fingerprint of an image | sha256:9f3c... |

## CODE First example
The most important commands. Port 8080 of the computer is connected to 8080 in the container; --rm deletes the container after it ends, not the image.
```bash
docker build -t rental:dev .
docker run --rm --name rental -p 8080:8080 \
    -e DB_URL=jdbc:postgresql://host.docker.internal/rental rental:dev

docker ps                       # what is running?
docker logs -f rental           # what does it say?
docker exec -it rental sh       # look inside
docker image history rental:dev # which layer is how large?
```

## STEPS Level 2: Working knowledge
Building a good image:
1. Build in one stage, run in another. Compiler and source code stay outside.
2. Choose a small, maintained base with a fixed version.
3. First copy what rarely changes (list of libraries), then the code. So the cache is used.
4. Do not run as root.
5. Pass settings from outside, never build secrets in.
6. Write logs to the standard output, not to files.
7. Make sure that the process receives the stop signal: use the form with square brackets.
8. Exclude superfluous things with .dockerignore.
9. Have it checked for known holes, and rebuild regularly.

## DIAGRAM From the source to the container
Source code -> Build stage : JDK, Maven
Build stage -> Final stage : only the jar
Base image -> Final stage : small JRE
Final stage -> Image : layers
Image -> Registry : push
Registry -> Container 1 : pull and start
Registry -> Container 2 : pull and start

## TEXT Level 3: Advanced
A container is not a virtual machine. It is a normal process of the host that sees only a part of the world: Linux limits what it sees (namespaces) and what it may use (cgroups). All share the kernel. So containers start in milliseconds, but the wall between them is thinner.

Layers explain the building time. If a file changes, this layer and all after it are rebuilt. If you copy the entire code before downloading the libraries, every small change downloads them all again. And what was once in a layer stays in it: a secret deleted in the next step can still be read.

Process number 1 has a special role: it receives the signal to stop. With the shell form, a shell runs as number 1 and often does not pass on the signal. The service is then killed after 10 seconds in the middle of requests.

Memory: Java recognises the limit of the container and by default takes only a quarter for the heap. Set MaxRAMPercentage, and leave room for threads and other areas. If the limit is exceeded, the kernel kills the process, code 137, without an error message in the log.

A tag such as latest is a movable label. For production, use a tag that is never given twice, or the digest.

The architecture counts too: an image from a Mac with an ARM processor does not run on an x86 server unless it was built for both.

## CODE Production example
An image for a Spring Boot service. It is better than copying the jar in one piece: libraries and own code are in different layers, so a small change transfers a few kilobytes instead of 60 megabytes. The service runs without root rights and receives the stop signal directly.
```dockerfile
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q package -DskipTests \
 && java -Djarmode=tools -jar target/rental.jar extract --layers --destination layers

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 app
COPY --from=build /src/layers/dependencies/ ./
COPY --from=build /src/layers/spring-boot-loader/ ./
COPY --from=build /src/layers/snapshot-dependencies/ ./
COPY --from=build /src/layers/application/ ./
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "rental.jar"]
```

## TABLE This or that
| Aspect | Container | Virtual machine |
| Contains | Program and libraries | Whole operating system |
| Start | Milliseconds to seconds | Up to minutes |
| Separation | Common kernel | Own kernel |
| Choose when | Own services | Foreign or untrusted code, other systems |

## TEXT Level 4: Architect
Few common base images, looked after by one team, are worth a lot. If a hole becomes known, the base is renewed, and all services are rebuilt automatically. For this, building must work without manual work, also for services that nobody has touched for a year.

Know what is inside. A list of parts per image and a signature answer: are we affected, and does this image really come from our pipeline?

Very small images without a shell (distroless) reduce the surface for attacks, but make searching for errors harder. With temporary debug containers, one can do both.

Data does not belong in a container. It can be thrown away and replaced at any time. This freedom is the actual advantage.

## TEXT A design decision
The image has 900 MB, and starting on a new server takes two minutes. Option one: larger servers. Option two: two stages with a small base. Option three: a native program with GraalVM.

The team chooses option two. The image shrinks to about 300 MB, and most layers are already on the server. The start takes 15 seconds. Option three would start in under a second, but costs long building times and extra care with libraries that use reflection; for functions that are started constantly, it would be worthwhile.

## LIST Common mistakes
- Running as root. A break-in has more power. Create a user.
- Secrets in the Dockerfile. They remain in a layer for ever. Pass them at the start.
- Using latest in production. Nobody knows what is running. Unique tags.
- Copying everything before the libraries. Every build takes minutes. The right order.
- Writing data into the container. It disappears at the restart. Volume or a database.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Image or container? | Package, running process |
| Working | Why several stages? | Small, no compiler, cache |
| Advanced | What does exit code 137 mean? | Killed, usually memory |
| Architect | How do you keep 50 images safe? | Common base, automatic rebuilding, parts list |

## LIST Remember
- An image is unchangeable, a container disposable.
- What changes rarely comes first.
- Not as root, no secrets.
- Log to the standard output.
- Process 1 gets the stop signal.
- Unique tags, never latest.

# Questions

## THEORY MEDIUM
Why does the order of the instructions in a Dockerfile matter for the building time?
ANSWER: Each instruction creates a layer that is kept in the cache. If its input changes, it and all following ones are executed again. So first comes what rarely changes: base, system packages, list of libraries and their download. The source code, which changes with each commit, comes at the end. Then a small change rebuilds only the last layers. The transfer to the servers benefits as well, because unchanged layers are already there.
WHY: The usual mistake is `COPY . .` before downloading the libraries. Then every changed comment leads to a complete download.

## THEORY HARD
A container ends after 10 seconds with code 137 at each release, and users see broken connections. What is happening?
ANSWER: When stopping, process 1 gets the signal SIGTERM and has time to finish, 10 seconds by default with Docker. Then SIGKILL follows, code 137. Obviously SIGTERM does not arrive or is ignored. A frequent cause is `ENTRYPOINT java -jar app.jar` without square brackets: a shell runs as process 1 and does not pass on the signal. The solution is the exec form, or `exec` in a start script. In addition, the service must end in an orderly way: accept nothing new, finish running requests, then exit.
WHY: 137 is 128 plus 9, the number of SIGKILL. The same code appears when the kernel kills because of memory; then it happens in operation and not when stopping.

## MULTIPLE_CHOICE MEDIUM
In step 3 of a Dockerfile, a file with a key is copied in, and in step 4 deleted. Is the key in the finished image?
OPTIONS:
( ) No, because the last layer counts
( ) No, as long as the image is not public
(*) Yes, it is still in the layer of step 3 and can be read
( ) Only if the container runs as root
ANSWER: Layers are unchangeable. Deleting only creates a note in a later layer that hides the file. Anyone who has the image can unpack the earlier layer.
WHY: For secrets while building, there is `RUN --mount=type=secret`: the file is visible only during this step and is not saved. A stage that is not delivered also helps, but remains in the build cache.

## CODING MEDIUM
Improve this Dockerfile for a Node service: `FROM node:latest`, `COPY . .`, `RUN npm install`, `CMD npm start`.
ANSWER: A fixed version, first the list of packages, `npm ci` for exactly the noted versions, only packages needed in operation, a user without root rights, and a start without `npm` in between, so that the stop signal arrives. A `.dockerignore` keeps `node_modules`, `.git` and `.env` out.
WHY: `npm install` may change versions, so that two builds differ. `npm start` puts a further process in front that does not reliably pass on signals.
EXAMPLE:
```dockerfile
FROM node:22-slim
ENV NODE_ENV=production
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --omit=dev
COPY src ./src
USER node
EXPOSE 3000
CMD ["node", "src/server.js"]
```

## CODE_OUTPUT MEDIUM
A container with 512 MB sets `-XX:MaxRAMPercentage`. How large is the largest heap? What does this program print?
```python
limit_mb = 512
for percent in (25, 70, 100):
    heap = limit_mb * percent / 100
    rest = limit_mb - heap
    print(percent, round(heap), round(rest), "ok" if rest >= 128 else "risky")
```
ANSWER: It prints `25 128 384 ok`, `70 358 154 ok` and `100 512 0 risky`. The columns are percent, heap, what is left for other memory, and an assessment. At 25 percent, the default, much stays unused; at 100, nothing remains for threads, classes and buffers.
WHY: Outside the heap, a Java service easily needs 100 to 250 MB. The limit of 128 in the example is an assumption; one measures it for one's own service.

## SCENARIO MEDIUM
A container runs on your computer but ends immediately on the server, without a usable log. How do you look for the cause?
ANSWER: First the exit code and the state: `docker inspect` shows it, and whether memory was the reason. `exec format error` means the wrong processor architecture, typical for an image from an ARM Mac. Code 126 or 127: the start file is not executable or not found, sometimes because of Windows line ends. Code 137: killed, usually memory. Code 1: the program itself ended; then I start the same image with the same variables and a shell as the entry (`--entrypoint sh`) and call the program by hand. Often a variable or a secret is missing, or the user may not read a file. I compare the digest too: is it really the same image?
WHY: The container is equal, but not its surroundings: architecture, variables, rights, memory limit and network. The list goes through exactly these differences.

# Subtopic: CI and CD

# Lesson

## TEXT Big picture
CI, continuous integration, means that everyone brings their changes together several times a day, and a machine checks each time whether everything still works. CD, continuous delivery, extends this until the software can be released at any time by pressing a button. Before, teams worked for weeks in separate branches, and bringing them together was an event of its own with the name "integration hell". The idea is simple: what hurts should be done often, until it no longer hurts.

## TEXT Level 1: Basics
Think of a conveyor belt in a bakery. The dough goes through fixed stations: kneading, resting, baking, checking. What does not fit is sorted out early, before the expensive oven. Nobody decides anew each time in which order.

The pipeline is this belt for code. Our example is the rental service, whose changes should get to production within 15 minutes.

## TABLE Key terms
| Term | Meaning | Small example |
| Pipeline | Fixed order of automatic steps | build, test, deploy |
| Trigger | What starts it | Push to main |
| Artifact | Result that is passed on | Image with a digest |
| Trunk-based | Short branches, one main line | Merged after one day |
| Feature flag | Switch for unfinished things | new-tariff: off |
| Gate | Condition for the next step | Tests are green |
| GitOps | Git describes what should run | Tool compares |

## CODE First example
The smallest useful pipeline with GitHub Actions: with each push and each pull request, everything is built and tested. More is not needed at the beginning.
```yaml
name: check
on:
  push:
    branches: [main]
  pull_request:

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v5
      - uses: actions/setup-java@v5
        with:
          distribution: temurin
          java-version: 21
          cache: maven
      - run: ./mvnw -B verify
```

## STEPS Level 2: Working knowledge
Building a pipeline:
1. Begin with build and tests for each change. Red blocks merging.
2. Put quick checks first: format, compile, unit tests.
3. Build the image once and push it with the commit as its tag.
4. Deploy it to a test environment and run a few checks there.
5. Deploy the same image to production, first to a small part.
6. Check the signals, continue or go back automatically.
7. Give each step only the rights it needs.
8. Keep the whole way under 15 minutes, otherwise people go around it.

## DIAGRAM The stations of the pipeline
Pull request -> Quick checks : 2 minutes
Quick checks -> Integration tests : in parallel
Integration tests -> Merge : green and reviewed
Merge -> Build image : once
Build image -> Test environment : automatic
Test environment -> Production, 5 percent : checks passed
Production, 5 percent -> Production, all : signals good

## TEXT Level 3: Advanced
Delivery or deployment? With continuous delivery, a person presses the button; with continuous deployment, every green change goes out by itself. The second demands trust in tests and signals.

Bring in unfinished things without showing them: with a feature flag, code is delivered but switched off. So release (technical) and introduction (business) are separate. The flag must be removed later, or after a year there are 200 switches that nobody understands.

The pipeline is a target. It has keys for everything and executes code by strangers, namely your dependencies and actions. Protection: actions fixed by their commit and not by a movable tag, short-lived identities instead of stored cloud keys, and no secrets for pull requests from outside.

Speed: run independent things in parallel, use caches, divide tests over several machines. But a cache must never influence the result; clear it occasionally.

The database goes its own way. A migration must fit the old and the new version, because both run at the same time.

Nobody should change production by hand, or Git and reality drift apart. GitOps tools compare constantly and report or correct differences.

If the main branch is red, repairing it has priority over everything. A red state that lasts for a day hides the next error.

## CODE Production example
Building once and deploying the same image by its digest. It is better than building per environment or storing a cloud key: the identity is short-lived, two releases cannot overtake each other, and if the check fails, the previous version returns automatically.
```yaml
name: release
on:
  push:
    branches: [main]

concurrency:
  group: production          # never two releases at the same time
  cancel-in-progress: false

permissions:
  contents: read
  packages: write
  id-token: write            # short-lived identity instead of a stored key

jobs:
  image:
    runs-on: ubuntu-latest
    outputs:
      digest: ${{ steps.push.outputs.digest }}
    steps:
      - uses: actions/checkout@v5
      - uses: docker/login-action@v3
        with:
          registry: ghcr.io
          username: ${{ github.actor }}
          password: ${{ secrets.GITHUB_TOKEN }}
      - uses: docker/setup-buildx-action@v3
      - id: push
        uses: docker/build-push-action@v6
        with:
          push: true
          tags: ghcr.io/bikes/rental:${{ github.sha }}
          cache-from: type=gha
          cache-to: type=gha,mode=max

  production:
    needs: image
    runs-on: ubuntu-latest
    environment: production  # rules and approvals are set there
    steps:
      - uses: actions/checkout@v5
      - run: ./scripts/cluster-login.sh
      - name: Deploy and wait
        run: |
          kubectl set image deployment/rental \
            rental=ghcr.io/bikes/rental@${{ needs.image.outputs.digest }}
          kubectl rollout status deployment/rental --timeout=5m
      - run: ./scripts/smoke-test.sh https://api.bikes.example "$GITHUB_SHA"
      - if: failure()
        run: kubectl rollout undo deployment/rental
```

## TABLE This or that
| Aspect | Pipeline pushes | GitOps pulls |
| Who changes the cluster | The pipeline | A tool in the cluster |
| Keys for production | In the build system | Remain in the cluster |
| Changes by hand | Unnoticed | Noticed and corrected |
| Choose when | Few services, quick start | Many services and clusters |

## TEXT Level 4: Architect
Measure the way and not the diligence. Four well-known values help: how often do we release, how long does a change take to production, how often does it go wrong, how quickly are we healthy again? They belong together; speed alone is no goal.

Offer ready-made building blocks. Twenty services with twenty hand-written pipelines cannot be kept safe. A common template with few parameters makes improvements available to all.

The rules of an audit, such as "nobody releases alone", can be built in: a second person approves the change in Git, and everything else is recorded automatically. That is better proof than a form.

The pipeline is itself a product with users. If it is unreliable, 40 people pay for it each day.

## TEXT A design decision
A team releases every two weeks on a Tuesday evening, with three people and a checklist of 60 points. Option one: automate the checklist and keep the date. Option two: deliver every green change at once. Option three: automate, then go from two weeks to daily.

The team chooses option three. In the first month, the list becomes a script, and each week a further point disappears. Then the interval gets shorter. Going to option two at once would have been brave, since tests were missing for a third of the points. After half a year, the team was there by itself.

## LIST Common mistakes
- Branches that live for weeks. Merging becomes an adventure. Small steps, flags.
- Building anew for production. Something else is running than was tested. Same image.
- Living with a red main branch. Errors pile up. Repair at once or take back.
- A pipeline of 60 minutes. People collect changes. Shorten it to 15.
- Permanent cloud keys in the build system. One break-in opens everything. Short-lived identities.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is CI? | Merge often, check automatically |
| Working | What belongs in a pipeline? | Order, one image, check, way back |
| Advanced | How do you deliver unfinished things? | Feature flags, remove them |
| Architect | How do you measure success? | Frequency, duration, errors, recovery |

## LIST Remember
- What hurts, do more often.
- Quick checks first.
- One image for all environments.
- Red has priority.
- Release and introduction are two things.
- The pipeline deserves the same protection as production.

# Questions

## THEORY MEDIUM
Why do you build the image only once and not separately for each environment?
ANSWER: So that exactly what was tested is what runs in production. A second build can differ: a new version of a library, a newer base image, another time. Differences between environments belong in settings that are passed in from outside: addresses, limits, switches. The image is addressed by its digest, so nobody can swap it unnoticed.
WHY: It also saves time, and going back becomes simple: the earlier image still exists unchanged.

## MULTIPLE_CHOICE HARD
A workflow uses `some-org/deploy-action@v2`. Why is it safer to give the full commit hash instead?
OPTIONS:
( ) The hash makes the workflow quicker
(*) A tag can be moved later to other code
( ) Tags are deleted by GitHub after a year
( ) Only with a hash does GitHub use the cache for actions
ANSWER: `v2` is a movable label. If the account of the author is taken over, the attacker moves the tag, and the next run executes foreign code. The hash always points to the same content.
WHY: This has happened with widely used actions. Tools such as Dependabot update hashes by pull request, so that one stays up to date nevertheless.

## CODING MEDIUM
Write a shell script as a check after a release: it waits until the service answers and shows the new version, and otherwise fails.
ANSWER: The script asks repeatedly, at most for two minutes. It checks not only for 200, but whether the expected version answers; otherwise the old one could pass the check. With `--max-time`, a hanging request does not block the script.
WHY: The end code decides what the pipeline does next: anything other than 0 triggers the way back. The check should be short; it replaces no tests, but shows that the service runs in this environment.
EXAMPLE:
```bash
#!/usr/bin/env bash
set -euo pipefail

url="$1"
expected="$2"

for attempt in $(seq 1 24); do
  actual=$(curl --silent --fail --max-time 3 "$url/version" || true)
  if [ "$actual" = "$expected" ]; then
    echo "version $expected is live after $attempt attempts"
    exit 0
  fi
  sleep 5
done

echo "expected $expected, but got '${actual:-no answer}'" >&2
exit 1
```

## CODE_OUTPUT MEDIUM
A pipeline runs steps that depend on each other. How long does it take at best? What does this Python program print?
```python
steps = {
    "compile": (2, []),
    "unit": (3, ["compile"]),
    "integration": (8, ["compile"]),
    "image": (4, ["compile"]),
    "deploy": (2, ["unit", "integration", "image"]),
}


def finish(name):
    minutes, needs = steps[name]
    return minutes + max((finish(n) for n in needs), default=0)


print(sum(m for m, _ in steps.values()), finish("deploy"))
```
ANSWER: It prints `19 12`. One after another, it takes 19 minutes. In parallel, the longest path counts: compile 2, integration 8, deploy 2.
WHY: The path shows where work is worthwhile: only shortening the integration tests helps. Quicker unit tests change nothing in the total time.

## SCENARIO MEDIUM
The pipeline takes 50 minutes. Developers therefore collect changes and release them together. How do you shorten it to 15?
ANSWER: First I measure each step over the last 50 runs, including waiting for free machines. Typical finds: libraries are downloaded each time (cache), everything runs one after another (in parallel), the integration tests start a container per class (share one), tests through the browser check rules (move them down). Then I look for the longest path, because only this counts. Tests that run long but rarely find something move to a run at night. Flaky tests, which lead to repetitions, are repaired first. For each change, I note what it brought.
WHY: Duration changes behaviour. With 50 minutes, releases grow larger and riskier, which leads to more caution and even longer checks.

## SCENARIO HARD
The security department demands that nobody can bring a change to production alone, and that this can be proven. The team wants to release ten times a day. How do you combine the two?
ANSWER: I build the rule into the way instead of adding a meeting. The main branch is protected: a second person must approve each change, and the author cannot bypass it, not even administrators. Changes to the pipeline and to the protection itself are subject to the same rule. Production can only be changed by the pipeline, no person has permanent write access; for emergencies there is a way with an automatic record and a check afterwards. Each release links commit, approval, tests, image and time, signed. I show the auditors three random releases as an example. So approval takes place where the content is seen, and the release itself does not have to wait.
WHY: An approval by a board that sees 40 changes on a list checks nothing. The four-eyes principle on the change itself is stronger and faster.

# Subtopic: Kubernetes basics

# Lesson

## TEXT Big picture
Kubernetes runs containers on a group of computers. You describe the wished-for state, for example "three copies of this image, reachable under this name", and Kubernetes makes sure of it, again and again: if a copy dies, a new one is started; if a computer fails, its containers move. It arose from Google's experience with its own systems and was published in 2014. Before, teams wrote scripts that started programs, and nobody noticed when one of them ended at night.

## TEXT Level 1: Basics
Think of a thermostat. You set 21 degrees and not "heating on for 20 minutes". The thermostat compares all the time and does what is necessary. If someone opens a window, it reacts without being told.

Kubernetes is a thermostat for programs. Our example is the rental service with three copies.

## TABLE Key terms
| Term | Meaning | Small example |
| Cluster and node | Group of computers, one computer | 3 nodes |
| Pod | Smallest unit, usually one container | rental-7d9f |
| Deployment | Keeps so many pods running, replaces versions | 3 copies |
| Service | Fixed name and address for pods | http://rental |
| ConfigMap and Secret | Settings from outside | DB_URL |
| Probe | Question to the pod | Ready? Alive? |
| Request and limit | Reserved and largest amount | 512 MB memory |

## CODE First example
Daily commands for looking around. The third one is the most important when something does not start: at the end there is a list of events with the reason.
```bash
kubectl get pods -l app=rental          # what is running?
kubectl logs deploy/rental --tail=100   # what does it say?
kubectl describe pod rental-7d9f5c-x2x  # why does it not start?
kubectl logs rental-7d9f5c-x2x --previous  # log before the crash

kubectl rollout status deploy/rental
kubectl rollout undo deploy/rental      # back to the last version
```

## STEPS Level 2: Working knowledge
What a service needs:
1. A Deployment with at least two copies.
2. A Service as a fixed address inside the cluster.
3. An entrance from outside, by Ingress or Gateway.
4. Settings by ConfigMap, secrets by Secret or a secret manager.
5. Requests for processor and memory, so that it is placed sensibly, and a limit for memory.
6. A readiness probe: may traffic come? A startup probe for slow starts. A liveness probe only if the process can really hang.
7. An orderly end: wait briefly, finish requests, then exit.
8. Everything as a file in Git, never changed by hand.

## DIAGRAM The way of a request
Browser -> Ingress : rental.example
Ingress -> Service rental : by host and path
Service rental -> Pod 1 : ready
Service rental -> Pod 2 : ready
Deployment -> Pod 1 : keeps running
Deployment -> Pod 2 : keeps running
Deployment -> Pod 3 : is starting, no traffic

## TEXT Level 3: Advanced
Requests and limits are often misunderstood. The request is what the pod is promised, and the basis for choosing a node. The limit is the ceiling. Above the processor limit, the program is slowed down; above the memory limit, it is killed (OOMKilled). Many teams set memory request and limit equal, and for the processor only a request, because slowing down leads to puzzling delays.

When a pod ends, two things happen at the same time: it gets the signal to stop, and it is removed from the list of the Service. The second takes a moment to reach all places. If the program exits at once, requests still arrive at a closed door. So wait a few seconds before stopping (preStop), then end in an orderly way.

Liveness is dangerous. If the check asks the database and the database is slow, Kubernetes restarts all pods, and everything gets worse.

Copies on the same node die together. Distribute them over nodes and zones, and determine by a PodDisruptionBudget how many may be missing during maintenance.

Automatic scaling (HPA) adds copies by processor use or another number. It needs a correct request, takes a minute or two, and is useless if the bottleneck is the database.

A pod has no lasting identity: name, address and disk change. For databases there are StatefulSets, but a managed database is usually the better choice.

## CODE Production example
A Deployment as it should be for production. It is better than the minimal version, because no request gets lost during a release: a new pod must be ready before an old one goes, there is time for finishing, and the copies are distributed over nodes.
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: rental
spec:
  replicas: 3
  selector:
    matchLabels: { app: rental }
  strategy:
    rollingUpdate: { maxUnavailable: 0, maxSurge: 1 }
  template:
    metadata:
      labels: { app: rental }
    spec:
      terminationGracePeriodSeconds: 45
      topologySpreadConstraints:
        - maxSkew: 1
          topologyKey: kubernetes.io/hostname
          whenUnsatisfiable: ScheduleAnyway
          labelSelector: { matchLabels: { app: rental } }
      containers:
        - name: rental
          image: ghcr.io/bikes/rental:4f2a1c
          ports: [{ containerPort: 8080 }]
          envFrom: [{ configMapRef: { name: rental } }]
          resources:
            requests: { cpu: 250m, memory: 768Mi }
            limits: { memory: 768Mi }
          startupProbe:            # up to 60 seconds for the start
            httpGet: { path: /actuator/health/liveness, port: 8080 }
            periodSeconds: 2
            failureThreshold: 30
          readinessProbe:
            httpGet: { path: /actuator/health/readiness, port: 8080 }
            periodSeconds: 5
          livenessProbe:
            httpGet: { path: /actuator/health/liveness, port: 8080 }
            periodSeconds: 10
            failureThreshold: 6
          lifecycle:
            preStop:
              exec: { command: ["sleep", "5"] }
          securityContext:
            runAsNonRoot: true
            allowPrivilegeEscalation: false
```

## TABLE This or that
| Aspect | Kubernetes | Managed container service | Virtual machine |
| Effort | High | Low | Medium |
| Freedom | Very large | Limited | Large |
| Knowledge needed | Much | Little | Operating system |
| Choose when | Many services, platform team | Few services | Old or special software |

## TEXT Level 4: Architect
Kubernetes is a construction kit for platforms and not a finished one. Added to it are entrance, certificates, secrets, monitoring, logs, updates several times a year. Count at least one to two people who look after it, also with a managed cluster.

Developers should not have to write 200 lines of YAML. Offer a template or a small own description: name, image, size, address. The platform creates the rest, with sensible defaults.

Divide by namespaces with limits and rights per team. One cluster for test and one for production are safer than one for everything, also for trying out updates.

Look at the costs: requests that are set too high reserve computers that nobody uses. Compare reserved and used every month.

## TEXT A design decision
A company with four services considers Kubernetes, "so that we are prepared for growth". Option one: a managed cluster now. Option two: a managed container service. Option three: wait and stay with virtual machines.

The team chooses option two. It gets rolling releases, scaling and restarts at once. Because the services are packed in images and take their settings from outside, a later move to Kubernetes is a matter of days. With 30 services and own requirements for networks, option one would be justified.

## LIST Common mistakes
- No requests. Pods land on full nodes. Measure and set them.
- Liveness checks partners. All restart together. Only check the process itself.
- Changing something with kubectl edit. The next release overwrites it. Change it in Git.
- One copy. Every update is a failure. At least two, distributed.
- Setting the heap equal to the limit. The kernel kills it. Leave room.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Pod, Deployment, Service? | Running unit, keeps number, address |
| Working | A pod does not start. What do you do? | describe, events, logs --previous |
| Advanced | How do you release without interruption? | Readiness, preStop, orderly end, maxUnavailable 0 |
| Architect | When is it worthwhile? | Number of services, platform team, alternatives |

## LIST Remember
- Describe the state, not the steps.
- Pods are disposable.
- The request is a promise, the limit a ceiling.
- Readiness controls traffic, liveness kills.
- Wait briefly before stopping.
- Git is the truth.

# Questions

## THEORY MEDIUM
A pod is in the state `CrashLoopBackOff`. What does this mean, and how do you look for the cause?
ANSWER: The container starts, ends, is started again and ends again; Kubernetes extends the pause between attempts each time. The state is a symptom. I look at `kubectl describe pod`: exit code, last state, events. Then `kubectl logs --previous`, because the current container has often not written anything yet. Typical causes: missing setting or secret, database not reachable at the start, OOMKilled because of memory, or a liveness probe that kills before the start is finished.
WHY: Deleting the pod does not help, since the Deployment creates the same one again. If only the new version is affected, the old one keeps running, and `rollout undo` ends the attempt.

## MULTIPLE_CHOICE MEDIUM
A Java service needs 90 seconds to start. The liveness probe begins after 10 seconds, asks every 10 seconds, and gives up after 3 errors. What happens?
OPTIONS:
(*) The container is restarted before it is ever ready, again and again
( ) Kubernetes waits, because the readiness probe has not yet succeeded
( ) The pod gets traffic but answers slowly
( ) The probe is ignored during the start
ANSWER: After about 30 to 40 seconds, three checks have failed, and the container is killed. It never gets to 90 seconds.
WHY: A startup probe solves this: as long as it has not succeeded, liveness is not checked. A very long waiting time for liveness would be the worse way, because a hanging service would later also be noticed late.

## THEORY HARD
During a rolling release, a few requests fail with "connection refused", although the readiness probe is set correctly. Why, and what helps?
ANSWER: It concerns the old pods. When a pod ends, Kubernetes sends SIGTERM and at the same time removes it from the addresses of the Service. Until all nodes and the entrance know this, it takes a moment, and they still send requests to a program that has already closed. The remedy: a `preStop` pause of about 5 seconds, during which the program works normally; then an orderly end that finishes running requests; and `terminationGracePeriodSeconds` longer than both together. In Spring Boot, the orderly end is the default since version 3.4, before that `server.shutdown=graceful`.
WHY: Clients that keep connections open play a role too: they must be told to set up new ones. Repeating safe requests at the entrance conceals the rest.

## CODE_OUTPUT MEDIUM
The HPA calculates the number of copies as ceil(current x used / target). What does this Python program print?
```python
from math import ceil


def wanted(current, used, target=60, low=2, high=10):
    return min(high, max(low, ceil(current * used / target)))


print(wanted(3, 90), wanted(3, 20), wanted(8, 95), wanted(4, 61))
```
ANSWER: It prints `5 2 10 5`. At 90 percent instead of 60, 4.5 are needed, so 5. At 20 percent, 1 would be enough, but at least 2 are kept. The third would be 13, but 10 is the upper limit. The fourth gives 4.07, so 5.
WHY: In reality, Kubernetes ignores small deviations, by default 10 percent. So for 61 instead of 60, it would leave 4. The upper limit must fit the database.

## SCENARIO MEDIUM
A pod remains in the state `Pending`. The cluster shows only 30 percent processor use. How can that be?
ANSWER: Kubernetes plans by requests and not by real use. If the pods have reserved a lot but use little, the nodes are "full". `kubectl describe pod` says at the end why no node fits, such as `Insufficient memory`. Other reasons: a rule for distribution that cannot be fulfilled, a node that is marked as not available, a volume in another zone, or a limit of the namespace. If it is the requests, I compare reserved and used values over a week and reduce the largest exaggerations. For the moment, a further node helps.
WHY: Too high requests are the most common form of waste in clusters. Too low ones lead to pods taking each other's memory. Measuring is the only way out.

## SCENARIO HARD
A colleague has corrected something at night with `kubectl edit`. Three days later, the error is back after a release. What went wrong, and how do you organise emergencies better?
ANSWER: The change was only in the cluster. The next release wrote the state from Git over it. Nobody is to blame, because at night there was no quick proper way. So I improve this way: a small change through Git must be possible in under ten minutes, with approval afterwards if necessary. If something must nevertheless be done directly, there is a role that one takes for an hour; it is recorded, and a ticket is created automatically: "bring into Git by noon". A tool that compares Git and cluster reports every deviation the next morning. For the most frequent interventions, such as more copies or switching off a function, there are prepared switches.
WHY: A pure ban does not work in an emergency. What works is a proper way that is just as quick as the improper one.

# Subtopic: Logging

# Lesson

## TEXT Big picture
A log is the diary of a program: it records what happened, one entry at a time. When a customer calls and says "at 9:14 it did not work", the log is usually the only witness. In the past, one logged into the server and searched through a text file. Today, one request goes through ten programs on changing computers, and the entries must be collected in one place and connected. That works only if programs write them for machines and not only for people.

## TEXT Level 1: Basics
Think of a ship's log. Every entry has the time, the place and what happened. "Storm" alone helps nobody; "04:10, North Sea, wind force 9, sails taken in" does.

An entry must be understandable by someone who was not there. This someone is usually you, half a year later at night. Our example is ending a rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Level | How important | INFO, WARN, ERROR |
| Structured log | Fields instead of a sentence | {"rentalId": 9} |
| Trace id | Same number for one request everywhere | 4bf92f35... |
| Context (MDC) | Fields that go with every entry | customerId |
| Retention | How long it is kept | 30 days |
| Sampling | Keeping only a part | 1 of 100 successes |

## CODE First example
The same event as a sentence and as fields. In the sentence, one can only search for text. With fields, one can ask: all errors of this customer, average duration per provider.
```text
as a sentence:
  2027-05-04 09:14:02 ERROR Payment failed!!

structured:
  {"time":"2027-05-04T09:14:02.311Z","level":"ERROR","service":"rental",
   "message":"Payment failed","rentalId":9,"customerId":7,"provider":"paymax",
   "status":503,"attempt":3,"durationMs":2004,"traceId":"4bf92f3577b34da6"}
```

## STEPS Level 2: Working knowledge
Rules for useful logs:
1. Write to the standard output in JSON. The platform collects it.
2. Give a fixed message and put variable values into fields.
3. Put trace id and customer into the context at the entrance, so that they are in every entry.
4. ERROR: somebody must do something. WARN: unusual, but handled. INFO: important events of the business. DEBUG: only for searching.
5. Log an exception once, where it is handled, with its complete cause.
6. At the borders to foreign systems, note duration and result.
7. Never write passwords, tokens, card data or complete contents.
8. Set a retention time and an upper limit for the costs.

## DIAGRAM The way of an entry
Rental service -> Standard output : JSON line
Payment service -> Standard output : JSON line
Standard output -> Collector : on each node
Collector -> Filter : masks, adds fields
Filter -> Log store : 30 days
Log store -> Search : by trace id
Search -> Person : the whole story

## TEXT Level 3: Advanced
Catching, logging and throwing on leads to five entries for one error. Decide on one place, usually at the edge.

The trace id is the most valuable field. It comes in with the request (header traceparent), goes into the context and is passed on with each call and each message. At thread changes, it gets lost easily: in Java, the MDC is tied to the thread. With thread pools it must be taken along, and cleared afterwards, or entries belong to the wrong customer.

Line breaks from the input make it possible to forge entries. JSON solves this, because they are encoded.

Amounts cost money. A service with 1,000 requests per second and three entries each writes about 260 million per day. Success can be sampled, errors not. A health check that logs every two seconds is only noise.

Logging must not hold up the service. If the output blocks, all requests wait. Asynchronous writing decouples, but loses entries if its buffer is full; decide which ones.

Text with values joined together is also a problem for grouping: "Rental 9 failed" and "Rental 10 failed" are two messages for the tool. A fixed text with a field is one.

An audit log is something else: who changed what, complete, unchangeable, kept for years. It should not lie between debug messages that are deleted after 30 days.

## CODE Production example
One entry per request with everything that is important, instead of ten scattered ones. It is better, because a single line answers most questions. The context is always cleared, even after an error. The key-value form of SLF4J puts the values into separate fields.
```java
@Component
class RequestLogFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RequestLogFilter.class);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/actuator");       // health checks are noise
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        long start = System.nanoTime();
        MDC.put("requestId", UUID.randomUUID().toString());
        try {
            chain.doFilter(request, response);
        } finally {
            long millis = (System.nanoTime() - start) / 1_000_000;
            int status = response.getStatus();
            log.atLevel(status >= 500 ? Level.ERROR : Level.INFO)
                    .addKeyValue("method", request.getMethod())
                    .addKeyValue("path", request.getRequestURI())     // without the query
                    .addKeyValue("status", status)
                    .addKeyValue("durationMs", millis)
                    .log("request finished");
            MDC.clear();
        }
    }
}
```

## TABLE This or that
| Signal | Answers | Cost |
| Log | What happened in this case? | Grows with traffic |
| Metric | How many, how quick, since when? | Nearly constant |
| Trace | Where in the chain did the time go? | Grows, sampled |
| Choose first | Metrics for alarms | Logs for the reason |

## TEXT Level 4: Architect
Agree on names of fields for all services: customerId and not once customer and once cust_id. A small list and a common library are enough. Only then can one search across services.

Logs contain personal data more often than one thinks. Decide what may be inside, who may read, and when it is deleted. A person's right to deletion applies here too; the simplest answer is a short retention and an id instead of a name.

Look at the bill. Often, 80 percent of the amount comes from two services and three messages. An overview per team works better than a ban.

If you change the code to search for an error and need a release for it, a switch is missing: levels should be changeable while the program is running.

## TEXT A design decision
Logs cost 9,000 euros a month. Option one: keep them for 7 instead of 30 days. Option two: only ERROR. Option three: look at what is written, and sample successes.

The team chooses option three. It finds that 60 percent are messages from health checks and one library on DEBUG. After this correction and sampling of successful requests (1 in 10), it is 2,500 euros, and all errors remain complete. Option two would have removed the story before the error, which is what one needs when searching.

## LIST Common mistakes
- "An error occurred" without details. Nobody can do anything with it. Which object, which system, what answer?
- Logging the same exception on each level. Five entries, one error. Once, at the edge.
- Everything as ERROR. Nobody looks any more. Only what needs action.
- Whole requests in the log. Passwords and names land there. Choose fields.
- Not clearing the context. Entries carry the wrong customer. finally with clear.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which levels are there, and when? | ERROR means action |
| Working | Why structured? | Search, group, calculate |
| Advanced | How do you follow a request over services? | Trace id, header, context, threads |
| Architect | How do you control costs and data protection? | Sampling, retention, field list |

## LIST Remember
- Write for a stranger at night.
- Fixed message, variable fields.
- One id through everything.
- ERROR only if someone must act.
- One error, one entry.
- Never secrets or whole contents.

# Questions

## THEORY MEDIUM
Why is "log the exception and throw it on" on each level a bad habit?
ANSWER: The same error then appears several times, with different texts and at different times. One counts five errors instead of one, alarms trigger too often, and when searching, one does not know whether these are different problems. Better: each level either handles the error or passes it on, with additional context in the exception if useful (`new BookingException("rental 9", e)`). It is logged once, where it is finally handled, with the complete chain of causes.
WHY: An exception to this: at a border where the information would otherwise be lost, for example before it is turned into a neutral answer for the caller.

## MULTIPLE_CHOICE MEDIUM
Entries of customer A suddenly carry the customer number of B. The number is put into the MDC at the beginning of a request. What is the most likely cause?
OPTIONS:
( ) Two customers have the same session
( ) The log store has mixed up lines that arrived at the same moment
( ) JSON does not allow the same field twice
(*) The MDC is not cleared before the thread is used again
ANSWER: The MDC belongs to the thread. If the thread serves the next request and nobody sets a new value, the old one remains.
WHY: `finally { MDC.clear(); }` solves it. The reverse error also exists: in a task on another thread, the values are missing, because they were not taken along.

## CODING MEDIUM
Write a Java method that takes the logging context (MDC) along into a task on another thread and tidies up afterwards.
ANSWER: The context is copied when the task is created, set before running, and afterwards the previous state is restored. So the thread of the pool does not keep any foreign values.
WHY: `getCopyOfContextMap` can return `null` if nothing was set. In Spring one can hand this over centrally as a `TaskDecorator` for all pools, so that nobody forgets it.
EXAMPLE:
```java
static Runnable withLogContext(Runnable task) {
    Map<String, String> captured = MDC.getCopyOfContextMap();     // thread of the caller
    return () -> {
        Map<String, String> before = MDC.getCopyOfContextMap();   // thread of the pool
        restore(captured);
        try {
            task.run();
        } finally {
            restore(before);
        }
    };
}

private static void restore(Map<String, String> context) {
    if (context == null) {
        MDC.clear();
    } else {
        MDC.setContextMap(context);
    }
}
```

## CODE_OUTPUT MEDIUM
Why are fields better than sentences for counting? What does this Python program print?
```python
import json
from collections import Counter

sentences = ["Rental 9 failed: 503", "Rental 10 failed: 503", "Rental 11 failed: 400"]
lines = ['{"msg":"rental failed","id":9,"status":503}',
         '{"msg":"rental failed","id":10,"status":503}',
         '{"msg":"rental failed","id":11,"status":400}']

print(len(Counter(sentences)))
print(Counter(json.loads(line)["status"] for line in lines).most_common(1))
```
ANSWER: It prints `3` and `[(503, 2)]`. As sentences, there are three different messages. With fields, one sees at once that the same error, 503, occurred twice.
WHY: Tools group by the fixed message. If the number is in the text, each case looks new, and the most frequent error remains hidden among thousands of "different" ones.

## SCENARIO MEDIUM
A customer reports that a rental could not be ended at 9:14 yesterday. How do you find the cause, and what must have been logged for it?
ANSWER: I search by the customer number and the time, or better by an id that the app showed with the error. With the trace id from the first entry, I get the whole story over all services: request, call to tariff, call to payment with 503, three attempts, error. For this, the following must be there: common fields with the same names, the id passed through all calls and messages, duration and result of each foreign call, the error with its cause, and synchronised clocks. Then I look at whether others were affected: the same error between 9:10 and 9:20, grouped by provider. The customer gets an answer, and if the case was not visible in an alarm, I add one.
WHY: If the entry "ending failed" had only been a sentence without a number, the search would end here. What one needs is best noticed when practising such a case once.

## SCENARIO HARD
It is discovered that email addresses and parts of card numbers have been in the logs for months. 60 people and an external provider have access. What do you do?
ANSWER: First stop it: a filter in the collector masks the fields at once for all services, without waiting for releases; then the source in the code is corrected. Inform the data protection and security officers, because there may be deadlines for a report. Restrict access until it is clear who has seen what. Delete the affected data, also in archives, exports and at the provider, with confirmation. Then the prevention: a common library with a list of allowed fields, types for sensitive values that hide themselves, a test that looks for typical patterns in the output of the test environment, and a regular search in the store. I document the course of events without naming someone to blame.
WHY: Masking centrally is quick but only a net. What never leaves the program cannot get lost, so the correction at the source matters more.

# Subtopic: Metrics and tracing

# Lesson

## TEXT Big picture
Metrics are numbers over time: requests per second, share of errors, duration. They show how a system is doing overall, and are the basis for alarms. A trace follows one single request through all services and shows where the time went. Together with logs, they form the three signals of observability. Before, one watched processors and disks and found everything green while users could not order. Today the measurement begins with what the user experiences.

## TEXT Level 1: Basics
Think of a car. The speedometer and fuel gauge are metrics: few numbers, always visible. The warning lamp is an alarm. If the workshop looks for the cause, it connects a device that shows exactly what happened when starting: that is the trace.

Nobody drives by reading the engine report, and nobody repairs by looking at the speedometer. Our example is the start of a rental, which goes through four services.

## TABLE Key terms
| Term | Meaning | Small example |
| Counter | Only rises | Requests in total |
| Gauge | Goes up and down | Connections in use |
| Histogram | Distribution in classes | Durations |
| Label | Property for dividing | status="500" |
| Span | One step in a trace | Query, 12 ms |
| SLI and SLO | Measured value and goal | 99.9 percent under 500 ms |
| Error budget | How much may go wrong | 43 minutes a month |

## CODE First example
Three questions in the language of Prometheus. A counter is only useful through its rate. The share of errors divides two rates. The percentile comes from the distribution, added up over all instances.
```text
# requests per second
sum(rate(http_server_requests_seconds_count{app="rental"}[5m]))

# share of errors
sum(rate(http_server_requests_seconds_count{app="rental", status=~"5.."}[5m]))
/ sum(rate(http_server_requests_seconds_count{app="rental"}[5m]))

# p95 per endpoint
histogram_quantile(0.95,
  sum by (le, uri) (rate(http_server_requests_seconds_bucket{app="rental"}[5m])))
```

## STEPS Level 2: Working knowledge
Introducing observability in a service:
1. Measure for each endpoint: number, errors, duration (RED).
2. Measure for each resource: use, waiting line, errors (USE): pool, queue, memory.
3. Add two or three numbers of the business: rentals started per minute.
4. Build one dashboard: at the top what users notice, below it the causes.
5. Agree on a goal, such as 99.9 percent of starts succeed within 500 ms.
6. Create alarms for a threat to this goal, not for processor load.
7. Switch on tracing, preferably with OpenTelemetry, and pass on the id.
8. Connect the three: from the alarm to the graph, to the trace, to the log.

## DIAGRAM A trace of a rental start
App -> Gateway : 480 ms in total
Gateway -> Rental service : 465 ms
Rental service -> Customer service : 20 ms
Rental service -> Payment service : 410 ms
Payment service -> Provider : 395 ms
Rental service -> Database : 12 ms

## TEXT Level 3: Advanced
Labels are powerful and dangerous. Each combination of values is its own time series. With 20 endpoints, 5 codes and 10 instances that is 1,000. If you add the customer number, it becomes millions, and the store collapses. Only take labels with few, limited values. The single case belongs in the log or trace.

Percentiles cannot be averaged. A histogram solves this: the classes are added over all instances, then the percentile is estimated. How exact it is depends on the class limits, so place one at your goal.

An alarm on processor load wakes people without need and overlooks real failures. Better is the rate at which the error budget is used up. If at the current rate the budget for the month would be gone in two days, someone must get up. If it lasts for weeks, a ticket is enough. Two time windows together, a long and a short one, prevent false alarms and end the alarm quickly after the correction.

Traces are sampled, because all would be too expensive. If the decision is made at the beginning (head), one keeps random ones and misses the rare errors. If it is made at the end (tail), one can keep all slow and faulty ones, but needs a collector that holds everything for a while.

The id must travel through everything: HTTP headers, messages, jobs. Where it breaks off, the trace ends, usually at a queue.

The worst alarm is the one that does not come. If a service sends nothing at all, there are no errors either. So create an alarm for missing data, and check from outside.

## CODE Production example
Own measurements with Micrometer. It is better than one counter with the customer as a label, because the reasons come from a fixed list. The timer has a class limit at the goal of 500 ms, so that the share "quick enough" can be read exactly.
```java
enum StartResult { STARTED, PAYMENT_REFUSED, BIKE_TAKEN, FAILED }

class RentalMetrics {
    private final Map<StartResult, Timer> timers = new EnumMap<>(StartResult.class);

    RentalMetrics(MeterRegistry registry, Supplier<Number> openRentals) {
        for (StartResult result : StartResult.values()) {       // all exist from the start, at 0
            timers.put(result, Timer.builder("rental.start")
                    .description("Duration of starting a rental")
                    .tag("result", result.name().toLowerCase(Locale.ROOT))
                    .publishPercentileHistogram()
                    .serviceLevelObjectives(Duration.ofMillis(500))
                    .register(registry));
        }
        Gauge.builder("rental.open", openRentals)
                .description("Rentals that are running now")
                .register(registry);
    }

    StartResult measure(Supplier<StartResult> start) {
        long begin = System.nanoTime();
        StartResult result = StartResult.FAILED;                // if an exception flies through
        try {
            result = start.get();
            return result;
        } finally {
            timers.get(result).record(System.nanoTime() - begin, TimeUnit.NANOSECONDS);
        }
    }
}
```

## TABLE This or that
| Aspect | Metric | Trace | Log |
| Unit | Numbers over time | One request | One event |
| Good for | Alarm, trend | Where is the time? | Exact reason |
| Costs grow with | Number of series | Requests, sampled | Requests |
| Choose when | Always, first | Several services | In addition |

## TEXT Level 4: Architect
The goal belongs to the business. Ask: from when on do users complain? A target of 99.99 percent sounds good and costs many times 99.9. If the error budget is used up, reliability comes before new functions; this agreement must stand before the emergency.

Every alarm needs an owner, an instruction and a reason to act now. Go through all alarms of the last month: which led to an action? Delete the others.

Use open standards. With OpenTelemetry, services are measured in the same way, and the tool behind can be changed without touching each service.

Dashboards grow wild. One overview per service with the same structure is worth more than 50 colourful ones. In an emergency, others must be able to find their way around.

## TEXT A design decision
Every night, alarms wake the on-call person: processor over 80 percent. Usually there is nothing. Option one: raise the limit to 95. Option two: alarms only on the experience of users. Option three: no alarms at night.

The team chooses option two. It measures the share of successful starts, and wakes someone only when the budget is being used up quickly. The processor load remains on the dashboard as a clue. In the first month, there were two alarms instead of 40, and both were real. For a slow threat such as a filling disk, there is a ticket during the day.

## LIST Common mistakes
- Customer number as a label. Millions of series. Only limited values.
- Looking only at averages. Slow users are invisible. Distributions.
- Alarms on causes. Many false ones. Alarms on effects for users.
- No signal is taken for good news. The service has been down for hours. Alarm on missing data.
- A trace that ends at the queue. The id was not passed on. Put it into the message.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which three signals are there? | Metrics, logs, traces; what for |
| Working | What do you measure for a service? | Rate, errors, duration, resources, business |
| Advanced | Why are many labels dangerous? | Series multiply, memory |
| Architect | What is an error budget good for? | Goal, speed against stability |

## LIST Remember
- Begin with what users notice.
- Rate, errors, duration for each service.
- Labels only with few values.
- Alarms only for things that need a person now.
- Silence is also an alarm.
- One id connects everything.

# Questions

## THEORY MEDIUM
Why must you not use the customer number as a label of a metric? Where does it belong?
ANSWER: Each combination of label values is a separate time series that must be held in memory. With 500,000 customers, 20 endpoints and 5 status codes, up to 50 million series can arise, and the store runs out of memory or becomes very expensive. The customer number belongs in logs and traces, which are kept per event and can be searched. In the metric, coarse groups can be useful, such as "business" and "private".
WHY: The same applies to order numbers, addresses with ids in the path, and error texts. A path must therefore be measured as a pattern `/rentals/{id}`.

## MULTIPLE_CHOICE HARD
The goal is 99.9 percent successful requests over 30 days. For one hour, 1.44 percent of requests have been failing. How do you judge this?
OPTIONS:
( ) Harmless, because more than 98 percent of the requests still succeed
(*) At this rate the budget is gone in about 2 days, so act now
( ) The goal for the month has already been missed
( ) An alarm makes sense only from 10 percent errors on
ANSWER: The budget allows 0.1 percent errors. 1.44 divided by 0.1 gives a rate of 14.4. 30 days divided by 14.4 is about 2.1 days. In this one hour, 2 percent of the monthly budget was used.
WHY: This value is a well-known threshold for alarms that may wake people. A rate of 1 would be exactly on plan and no reason for an alarm.

## CODING MEDIUM
Write a Java method that opens a separate span for an important step with OpenTelemetry and marks errors correctly.
ANSWER: The span is started and made the current one, so that further steps inside are attached to it. In case of an exception, it is recorded, and the status is set to error. `finally` ends the span in any case, or it never appears.
WHY: Many spans arise by themselves through libraries: HTTP, database, messages. Own ones are worthwhile only for steps of the business. Attributes may have many different values here, unlike in metrics, but no personal data.
EXAMPLE:
```java
static <T> T traced(Tracer tracer, String name, long rentalId, Supplier<T> step) {
    Span span = tracer.spanBuilder(name)
            .setAttribute("rental.id", rentalId)
            .startSpan();
    try (Scope ignored = span.makeCurrent()) {
        return step.get();
    } catch (RuntimeException e) {
        span.recordException(e);
        span.setStatus(StatusCode.ERROR);
        throw e;
    } finally {
        span.end();
    }
}
```

## CODE_OUTPUT MEDIUM
A counter is read every minute. The service was restarted in between. What does this Python program print?
```python
def increase(values):
    total = 0
    for before, now in zip(values, values[1:]):
        total += now - before if now >= before else now
    return total


samples = [100, 160, 220, 30, 90]
print(samples[-1] - samples[0], increase(samples))
```
ANSWER: It prints `-10 210`. The simple difference is negative, because the counter began at 0 again after the restart. The right calculation recognises the drop and counts from zero: 60 + 60 + 30 + 60.
WHY: `rate` and `increase` in Prometheus work in this way. What was counted between the last reading and the restart is lost. This is why one calculates the rate first and only then adds up over instances, never the other way round.

## SCENARIO MEDIUM
The p95 of starting a rental has risen from 300 to 900 ms since 14:00. You have metrics, traces and logs. Describe your way.
ANSWER: Metrics first: all instances or one, all endpoints or one, more traffic, a release at 14:00? Suppose only starting is affected, with normal traffic. Then I take some slow traces from after 14:00 and compare them with quick ones from before. The span "payment provider" now takes 800 instead of 200 ms. With the trace id, I look at the logs: the provider answers from a different region. In parallel I look at whether waiting makes others slow: are pool and threads full? As an immediate measure I shorten the time limit or let payment run in the background, if this is planned. Then I report it to the provider with figures. Afterwards I ask whether an alarm on the duration of the provider would have saved time.
WHY: Each signal has its job: the metric shows that and since when, the trace shows where, the log shows why. Beginning with the logs means searching without a direction.

## SCENARIO HARD
The team gets 300 alarms a week, and real failures are reported by customers. You are to bring order. How do you proceed?
ANSWER: I collect the alarms of the last four weeks and ask for each: what was done? Presumably nothing in 90 percent. These are deleted or become a display. Then I begin from the other side: what are the three most important things that users do? For these, I define with the business a goal for success and duration, and measure them as close to the user as possible. From this, two kinds of alarm arise: quick use of the budget wakes someone, slow use creates a ticket. In addition an alarm if data is missing, and a test from outside every minute. Each alarm gets an owner and a short guide. Every failure that customers report first leads to the question of which signal would have shown it. After a month: number of alarms, share with an action, time until discovery.
WHY: Deleting alarms feels risky. But 300 unread ones protect nobody. Trust in the few that remain is the actual protection.

# Subtopic: Release strategies

# Lesson

## TEXT Big picture
A release strategy determines how a new version replaces the old one: all at once, step by step, or first for few. No test finds everything, because real users, data and amounts exist only in production. So the question is not whether a faulty version will ever go out, but how many people it hits and how quickly it is gone again. In former times, one switched off the system at night and hoped. Today the introduction is itself a controlled experiment.

## TEXT Level 1: Basics
Think of a cook with a new recipe. He does not serve it to 300 wedding guests at once. First he tastes it himself, then the staff, then one table. If they make faces, only one table was affected, and the old recipe is still there.

This table is the canary group, named after the birds that warned miners of gas. Our example is a new calculation of prices in a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Rolling | Instances are replaced one by one | 3 pods, one after another |
| Blue-green | Two complete environments, one switch | Blue old, green new |
| Canary | A small part of the traffic first | 5 percent |
| Feature flag | Switch in the program | new-prices for employees |
| Dark launch | Runs along, result is not shown | Calculate and compare |
| Blast radius | How many are hit by an error | 5 percent for 10 minutes |

## CODE First example
A feature flag with a percentage. The same customer always gets the same answer, because the decision is calculated from the number and not drawn by lot. Increasing the percentage only adds customers.
```python
import hashlib


def is_on(flag, customer_id, percent):
    digest = hashlib.sha256(f"{flag}:{customer_id}".encode()).digest()
    bucket = int.from_bytes(digest[:4], "big") % 100
    return bucket < percent


# same customer, same answer; a different flag chooses different customers
print(is_on("new-prices", 7, 100), is_on("new-prices", 7, 0))   # True False
```

## STEPS Level 2: Working knowledge
Introducing a risky change:
1. Decide beforehand how you recognise success and failure, with numbers.
2. Put the change behind a flag, and deliver it switched off.
3. Switch it on for yourself and colleagues.
4. Then 1, 5, 25, 50, 100 percent, with enough time in between to see something.
5. At each step, compare new with old at the same time, not with yesterday.
6. If a limit is exceeded, switch off first, then search.
7. Check that the way back works before you begin.
8. Remove the flag and the old code after two weeks.

## DIAGRAM A canary release
Traffic -> Old version : 95 percent
Traffic -> New version : 5 percent
Old version -> Comparison : errors, duration
New version -> Comparison : errors, duration
Comparison -> More traffic : just as good
Comparison -> Back to old : worse
More traffic -> New version : 25, 50, 100

## TEXT Level 3: Advanced
In every strategy except a complete stop, two versions run at the same time. So everything they share must fit both: database, messages, sessions, cache. A new version that writes messages the old one cannot read breaks the old one and not itself.

Statistics matter for the canary. With 5 percent of 100 requests per minute, that is 5 per minute. A doubled error rate from 0.5 to 1 percent cannot be recognised with that in ten minutes. Then the group must be larger or the time longer, or you look at clearer signals such as exceptions.

New instances are always slower at first: caches are empty, the JIT compiler has not yet warmed up. So compare with a fresh instance of the old version, or wait a few minutes.

Going back has limits. If the new version has already written data in a new form, the old one cannot read it. Then only going forward helps. So separate the introduction of the format from its use: first a version that can read both, then one that writes the new.

Blue-green sounds simple, but both environments use the same database, and all users change at once: an error hits everyone, though briefly.

Flags are technical debt with an expiry date. Two flags give four combinations, ten give a thousand. Give each one an owner and a date. In 2012, a trading company lost over 400 million dollars in 45 minutes, partly because an old switch had been reused and one server had old code.

## CODE Production example
A dark launch: the new calculation runs along, but only the old result counts. It is better than a canary for calculations, because no customer ever sees a wrong price, and you compare every single case. The new part must not disturb anything, so it runs separately, and its errors are only counted.
```java
class ShadowPricing {
    private final ToLongFunction<Duration> current;
    private final ToLongFunction<Duration> candidate;
    private final Executor background;
    private final IntSupplier percent;             // can be changed while running
    private final Consumer<String> differences;

    ShadowPricing(ToLongFunction<Duration> current, ToLongFunction<Duration> candidate,
                  Executor background, IntSupplier percent, Consumer<String> differences) {
        this.current = current;
        this.candidate = candidate;
        this.background = background;
        this.percent = percent;
        this.differences = differences;
    }

    long price(long rentalId, Duration duration) {
        long result = current.applyAsLong(duration);
        if (ThreadLocalRandom.current().nextInt(100) < percent.getAsInt()) {
            try {
                background.execute(() -> compare(rentalId, duration, result));
            } catch (RejectedExecutionException full) {
                // the comparison is never more important than the customer
            }
        }
        return result;
    }

    private void compare(long rentalId, Duration duration, long expected) {
        try {
            long actual = candidate.applyAsLong(duration);
            if (actual != expected) {
                differences.accept("rental " + rentalId + ": " + expected + " -> " + actual);
            }
        } catch (RuntimeException e) {
            differences.accept("rental " + rentalId + ": " + e);
        }
    }
}
```

## TABLE This or that
| Aspect | Rolling | Blue-green | Canary | Flag |
| Hit by an error | Growing | All, briefly | Few | As many as chosen |
| Way back | Minutes | Seconds | Seconds | Immediately |
| Additional resources | Little | Double | Little | None |
| Choose when | Normal changes | Whole switch needed | Risky changes | Functions, step by step |

## TEXT Level 4: Architect
Choose the effort by the risk. A corrected text does not need a canary. A changed calculation of prices deserves a dark launch, then a canary, then a flag per customer group. Teach the team to ask one question: what is the worst that can happen, and how quickly do we notice?

Separate technical release and introduction in the business. Then marketing can start a campaign on Monday at 10 without anybody deploying at this moment.

Automate the decision to go back. People hesitate, hope and discuss; a machine compares and acts. For this, the signals must be trustworthy.

Mobile apps are different: they cannot be called back, and old versions live for months. There flags from the server are not a luxury but the only way back, together with a minimum version that is demanded.

## TEXT A design decision
The new price calculation must go live. It concerns every bill. Option one: a rolling release with good tests. Option two: a canary with 5 percent. Option three: let it run along for two weeks, compare all results, then switch customers over by flag.

The team chooses option three. In the first days, the comparison finds three differences: two errors in the new one, and one in the old, which nobody had known about. With option two, 5 percent of customers would have received wrong bills. For a new design of the map, option two would be right, since there is no "right result" to compare with.

## LIST Common mistakes
- Watching only for errors, not for the business. Everything is quick, but nobody can pay. Measure rentals as well.
- Comparing the canary with yesterday. The weather was different. Compare at the same time.
- Going back is impossible because of the database. Expand first, contract later.
- Leaving flags for ever. Nobody knows the combinations. Date and owner.
- Releasing on Friday at 5 pm and going home. Release when someone can watch.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is blue-green? | Two environments, switch, quick return |
| Working | Canary or flag? | Traffic by version, function by customer |
| Advanced | When is going back impossible? | New data format, messages; read both first |
| Architect | How do you choose the strategy? | Risk, reach, time until noticed |

## LIST Remember
- Something faulty will go out; keep it small.
- Decide beforehand when to stop.
- Two versions always run together.
- First switch off, then search.
- Calculations: run along and compare.
- Every flag has an end.

# Questions

## THEORY MEDIUM
What is the difference between a canary release and a feature flag?
ANSWER: With a canary, a new version of the program runs beside the old one, and the infrastructure sends it a part of the traffic. Everything in the new version is concerned. With a flag, the same version runs everywhere, and a condition in the code decides per customer whether a function is active. So a canary protects against errors of the version as a whole (memory, start, library), a flag controls a single function, without a new release and for chosen groups. They are often used together: first the version as a canary with the flag off, then the function by flag.
WHY: With a canary, one user may see the new version once and the old one the next time, unless they are assigned firmly. This matters for visible changes.

## MULTIPLE_CHOICE HARD
Version 2 writes customers' addresses in a new format into the database. After an hour, you want to go back to version 1. What is the problem, and how could it have been avoided?
OPTIONS:
( ) Version 1 no longer starts; two databases would have been needed
( ) There is none, because a rollback also resets the data
(*) Version 1 cannot read the new format; a version that reads both should have come first
( ) The image of version 1 was deleted; it should have been kept longer
ANSWER: The program can be taken back, data already written cannot. If the previous version can already read the new format, the way back remains open at every step.
WHY: The same applies to messages in queues and entries in the cache. "Read before write" is the basic rule for every format change.

## CODING MEDIUM
Write a Java method that decides for a canary whether to continue, wait or go back. Input: requests and errors of the old and new version.
ANSWER: First it is checked whether there is enough data. Then the error rates are compared: the new one may be worse only by a certain factor, and a small basic amount is always allowed, so that a single error does not stop everything.
WHY: With an old rate of 0, any error would be infinitely worse; the basic amount prevents this. In practice, one adds duration and a number of the business, and uses a tool that also takes statistical uncertainty into account.
EXAMPLE:
```java
enum Verdict { CONTINUE, WAIT, ROLL_BACK }

record Sample(long requests, long errors) {
    double errorRate() {
        return requests == 0 ? 0 : (double) errors / requests;
    }
}

static Verdict judge(Sample stable, Sample canary) {
    final long enoughRequests = 1_000;
    final double alwaysAllowed = 0.002;           // 0.2 percent
    final double factor = 1.5;

    double limit = Math.max(alwaysAllowed, stable.errorRate() * factor);
    if (canary.errors() >= 20 && canary.errorRate() > limit) {
        return Verdict.ROLL_BACK;                 // clear, even with little data
    }
    if (canary.requests() < enoughRequests) {
        return Verdict.WAIT;
    }
    return canary.errorRate() > limit ? Verdict.ROLL_BACK : Verdict.CONTINUE;
}
```

## CODE_OUTPUT MEDIUM
A flag is raised from 20 to 50 percent. Does anyone lose the function again? What does this Python program print?
```python
import hashlib


def bucket(flag, customer):
    digest = hashlib.sha256(f"{flag}:{customer}".encode()).digest()
    return int.from_bytes(digest[:4], "big") % 100


customers = range(10_000)
at_20 = {c for c in customers if bucket("prices", c) < 20}
at_50 = {c for c in customers if bucket("prices", c) < 50}
print(at_20 <= at_50, len(at_20 - at_50))
print(1_800 < len(at_20) < 2_200)
```
ANSWER: It prints `True 0` and `True`. Everyone who had the function at 20 percent keeps it at 50, because their fixed number stays the same. And about a fifth of the customers was really chosen.
WHY: If one drew lots at each request, the price would jump back and forth for the same person. The name of the flag is part of the calculation, so that not always the same customers are the test persons.

## SCENARIO MEDIUM
After a release at 10:00, support reports at 10:20: "Some customers cannot pay." Your dashboards are green. What do you do in the next ten minutes?
ANSWER: First go back, or switch off the flag, because the release is the most likely cause and going back is cheap. I do not have to understand the error for this. At the same time I inform support and the team in one message: known, being taken back, next news in 10 minutes. Then I check whether payments succeed again, by the number of the business. If yes, I look for the cause in peace, with examples from support: which customers, which app version, which payment method? If not, it was not the release, and I look further, for example at the provider. Afterwards: why were the dashboards green? Probably the error came as a 200 or 4xx, and successful payments per minute were not being watched.
WHY: Many first search for 40 minutes in order to be sure. Each of these minutes costs customers, while a rollback that turned out to be unnecessary costs hardly anything.

## SCENARIO HARD
A service with 30 requests per minute should also get canary releases. Your colleague says: "With 5 percent, we see nothing." Are they right, and what do you suggest?
ANSWER: They are right: 5 percent are one or two requests per minute. To recognise a rise in errors from 1 to 2 percent with some certainty, one needs several thousand requests, so days. For small services, other means fit better. A larger share, for example one of three instances, so a third. Look at signals that are clear in single cases: new kinds of exceptions, crashes, memory. Artificial traffic: a script that goes through the most important ways every few seconds. Record real requests without effects and play them against the new version before the release, comparing the answers. For the function itself, a flag, first for employees. And above all: a quick way back, because with few users an error does little damage in ten minutes.
WHY: The procedure must fit the amount. A canary with too little data gives the good feeling of a check without the check.
