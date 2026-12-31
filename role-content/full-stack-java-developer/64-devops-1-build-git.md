# Topic: Build Tools, Git and DevOps

# Lesson

## TEXT Big picture
Code on your own computer is worth nothing to anybody. Between it and the customer there is a path: record the change, merge it with the work of others, build, test, pack, store, deliver, observe. In the past, each step was done by hand, by different people, a few times a year, with fear. DevOps means that the same team is responsible for the whole path and automates it, so that a release becomes something ordinary. This topic shows the tools for each station: Git, Maven and Gradle, Docker, Kubernetes, pipelines, the cloud, and what is needed to describe and observe all this. More important than any single tool is how they fit together: one package, built once, whose origin can be traced to the line of code.

## TEXT Level 1: Basics
Think of a bakery that supplies shops. The recipe is written down, and every change to it is noted with a name and a date. The machine kneads and bakes the same way every time. Each box has a number. If a customer complains, you can find out from the number which recipe and which flour were used, and you can deliver yesterday's bread again.

If somebody bakes by feeling and writes nothing down, the bread may be good. But nobody can repeat it, and nobody knows what went wrong.

## TABLE Key terms
| Term | Meaning | Example |
| Version control | All states of the code | Git |
| Build | From the source to a package | mvn verify |
| Artifact | Finished, unchangeable package | JAR, image |
| Pipeline | Automatic steps after a push | GitHub Actions |
| Environment | Place where it runs | Test, production |
| Infrastructure as code | Servers described in files | Terraform |
| Rollback | Back to the previous state | Version 1.4.1 |

## CODE First example
The path of one change, as commands. In practice, a pipeline carries out everything after the push.
```bash
git switch -c fix/refund-rounding            # 1. own branch
# change the code and the test
git commit -am "Round refunds down"          # 2. record with a reason
git push -u origin fix/refund-rounding       # 3. the pipeline starts, a colleague reviews

./mvnw verify                                # 4. compile, test, pack
docker build -t registry.cinema.example/booking:1.4.2 .          # 5. one image
docker push registry.cinema.example/booking:1.4.2                # 6. store it, once
helm upgrade booking ./chart --set image.tag=1.4.2 --rollback-on-failure   # 7. deliver this very image
```

## STEPS Level 2: Working knowledge
From the change to the customer:
1. Small change on a short-lived branch, merged within one or two days.
2. The pipeline builds and tests every push. Whatever is red is not merged.
3. After the merge, one package is created, with a version and the commit in it.
4. This package goes through all environments without being built again. Only the configuration differs.
5. Delivery is automatic, and in stages: first a few users, then all.
6. Measured values decide whether to continue or go back.

What belongs in the repository:
7. Code, tests, build file, Dockerfile, pipeline, chart, description of the infrastructure.
8. Not: passwords, generated files, settings of a single computer.

What should be possible for a new colleague:
9. Fetch the repository, call one command, and the application runs. On the first day.

## DIAGRAM The whole path
Commit -> Pipeline : build and test
Pipeline -> Registry : one image
Registry -> Test environment : deliver
Test environment -> Production : same image
Production -> Monitoring : measured values
Monitoring -> Commit : next improvement

## TEXT Level 3: Advanced
How good is the path? Four key figures have proved themselves, known as DORA: how often is delivered, how long does a change take from the commit to production, what share of the deliveries causes a disturbance, and how quickly is it dealt with? The surprising finding of many years of studies: speed and stability are not opposites. Teams that deliver often also have fewer disturbances, because their changes are small.

Delivery and release are two things. With a feature flag, the new code is delivered but switched off, and is switched on later, for some customers first. Then going back takes a second and not a deployment. But flags are debts: each one that is not removed doubles the possible states.

The chain itself is a target of attack. Whoever changes a library, an action in the pipeline or the build server is in every product. So state dependencies with fixed versions, pin foreign actions to their commit, give the pipeline few rights, and sign the results. SLSA describes levels for this.

Reproducible means: the same commit gives the same package, byte for byte. Then anybody can check whether the package really came from this code.

## CODE Production example
The four key figures from a list of deliveries. This is all it takes, and it can be obtained from the pipeline.
```java
import java.time.*;
import java.util.*;

record Delivery(Instant committed, Instant delivered, boolean causedIncident, Instant restored) {}

record DeliveryFigures(double perWeek, Duration medianLeadTime, double failureShare, Duration medianRestore) {

    static DeliveryFigures of(List<Delivery> deliveries, Duration period) {
        if (deliveries.isEmpty()) return new DeliveryFigures(0, Duration.ZERO, 0, Duration.ZERO);
        List<Delivery> incidents = deliveries.stream().filter(Delivery::causedIncident).toList();
        return new DeliveryFigures(
                deliveries.size() / (period.toHours() / 168.0),
                median(deliveries.stream().map(d -> Duration.between(d.committed(), d.delivered())).toList()),
                (double) incidents.size() / deliveries.size(),
                median(incidents.stream().filter(d -> d.restored() != null)
                        .map(d -> Duration.between(d.delivered(), d.restored())).toList()));
    }

    /** Median rather than average: one forgotten branch should not distort everything. */
    private static Duration median(List<Duration> values) {
        if (values.isEmpty()) return Duration.ZERO;
        List<Duration> sorted = values.stream().sorted().toList();
        int middle = sorted.size() / 2;
        return sorted.size() % 2 == 1 ? sorted.get(middle)
                : sorted.get(middle - 1).plus(sorted.get(middle)).dividedBy(2);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| One application, small team | Platform service or one server | Little to operate |
| Many services, several teams | Kubernetes with Helm | Uniform |
| Code lies on GitHub | GitHub Actions | Already there |
| Switch on for some customers | Feature flag | Independent of delivery |
| Setting up servers | Terraform or OpenTofu | Repeatable |

## TEXT Level 4: Architect
Provide a paved road: a template with build, pipeline, image, chart, dashboards and alarms that works from the first day. Whoever uses it gets everything for free. Whoever leaves it may do so, but looks after their own way.

Do not measure people with the key figures. They describe the path, not the individual.

Ask with each tool: what happens if it is gone tomorrow? If the pipeline consists of scripts in the repository that also run locally, changing the provider is a matter of days.

## TEXT A design decision
A team delivers once a month, at the weekend, with a list of 40 steps. Every third time, something goes wrong. Option one: a better list. Option two: deliver less often, test longer. Option three: automate step by step, and deliver every week.

Option two makes the changes larger and thus riskier. The team chooses option three, and begins with the step that goes wrong most often. After three months, it delivers twice a week during the day, and disturbances have become rarer.

## LIST Common mistakes
- A separate build for production. Untested. One package.
- Secrets in the repository. Leak. Secret store.
- Long-lived branches. Painful merging. Small steps.
- Changes by hand on the server. Cannot be repeated. In files.
- Only one person knows the way. Risk. Automate.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is DevOps? | One team, whole path |
| Working | Describe your pipeline | Build once, test, deliver |
| Advanced | Delivery or release? | Feature flags |
| Architect | How do you measure the path? | DORA, small changes |

## LIST Remember
- Build once, deliver many times.
- Small changes are safe changes.
- Everything in files, nothing by hand.
- Going back must be easy.
- The chain itself needs protection.

# Subtopic: Maven and Gradle

# Lesson

## TEXT Big picture
A Java project of today consists of a small part of its own code and of a hundred libraries that need other libraries in turn. Nobody can fetch, order and compile this by hand. Build tools do it: they load what is needed, compile, test and pack, on every computer in the same way. Maven describes what the project is, and follows a fixed course. Gradle describes tasks that depend on each other, and is freer and usually quicker. For your work, the course is learned quickly. What costs time in everyday life is the question of which version of a library really ends up in the program, and why. This lesson therefore puts the emphasis there.

## TEXT Level 1: Basics
Think of a recipe with ingredients. The recipe says "tomato sauce". For the sauce, there is another recipe with garlic. You do not have to list the garlic yourself.

It becomes difficult when two sauces prescribe different kinds of garlic, but there is room for only one in the pot. Somebody has to decide. Maven takes the one that is mentioned closest to your own recipe. Gradle takes the newest. If you do not know this, you will be surprised by the taste.

## TABLE Key terms
| Term | Meaning | Example |
| Coordinates | Name of a library | group, artifact, version |
| Transitive | Dependency of a dependency | Jackson through Spring |
| Scope, configuration | Where is it visible? | test, runtime |
| Lifecycle | Fixed course in Maven | compile, test, package |
| Task | Work step in Gradle | bootJar |
| BOM | List of matching versions | spring-boot-dependencies |
| Wrapper | Brings the build tool along | mvnw, gradlew |

## CODE First example
The same small project in both. The version of the libraries is prescribed by the BOM of Spring Boot, so it is stated only once.
```xml
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>4.2.1</version>
    <relativePath/>
  </parent>
  <groupId>com.example.cinema</groupId>
  <artifactId>booking</artifactId>
  <version>1.4.2</version>
  <properties>
    <java.version>21</java.version>
  </properties>
  <dependencies>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-webmvc</artifactId>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-webmvc-test</artifactId>
      <scope>test</scope>
    </dependency>
  </dependencies>
</project>
```

## STEPS Level 2: Working knowledge
The phases of Maven. Each includes all the previous ones:
1. validate, compile, test, package, verify, install, deploy.
2. verify is the right one in everyday life and in the pipeline. install also copies into the local store, and is only needed if another project uses it there.
3. clean is separate, and usually unnecessary.

Tasks of Gradle:
4. gradlew build compiles, tests and packs. gradlew test only what is needed for it.
5. What has not changed is skipped (up to date), or comes from the build cache.

Visibility:
6. Maven: compile (default), provided, runtime, test.
7. Gradle: implementation stays hidden from users of your library, api is passed on, runtimeOnly, testImplementation.

Finding out where a version comes from:
8. mvn dependency:tree -Dincludes=com.fasterxml.jackson.core
9. gradlew dependencyInsight --dependency jackson-databind

Only the changed part:
10. mvn -pl booking -am verify builds one module and everything it needs.

Always call the wrapper, so that everybody uses the same version of the tool.

## DIAGRAM Course of a build
Build file -> Resolve versions : BOM, tree
Resolve versions -> Local store : missing ones loaded
Local store -> Compile : classpath
Compile -> Test : unit tests
Test -> Package : JAR
Package -> Verify : integration tests, checks

## TEXT Level 3: Advanced
Version conflicts are the most frequent cause of NoSuchMethodError. Maven chooses the version with the shortest path to your project. With paths of equal length, the first in the file wins. So a new library can quietly lower the version of another one. Gradle takes the highest version, unless a strict one is demanded. Both can be wrong: a higher main version may no longer contain a method.

Remedies in this order: use a BOM; determine the version in dependencyManagement or in constraints; exclude only as the last means. In Maven, the Enforcer plugin with dependencyConvergence or requireUpperBoundDeps makes the build fail if versions contradict each other. This is much better than an error in production.

A BOM only prescribes versions. It adds nothing to the classpath. If you override a version from it, you leave the tested combination, for example for a security update. Note the reason and remove the line later.

Speed: Gradle remembers inputs and outputs of every task, keeps a process running in the background, and can store the configuration itself (configuration cache). Maven can build modules in parallel with -T 1C, and has a build cache as an extension.

Reproducible packages need a fixed time: in Maven, the property project.build.outputTimestamp.

Gradle 9 itself needs Java 17, but compiles for older versions by means of a toolchain. Maven 4 is still a release candidate at the end of 2026. The current stable line is 3.

## CODE Production example
The two rules for conflicts, as a small program. It explains most surprises in dependency trees.
```java
import java.util.*;

record Lib(String name, int version) {}

class VersionResolver {
    private final Map<Lib, List<Lib>> requires;              // what each version needs, in the order of the file

    VersionResolver(Map<Lib, List<Lib>> requires) { this.requires = requires; }

    /** Maven: the shortest path wins; with equal length, the first one declared. */
    SortedMap<String, Integer> nearestWins(List<Lib> direct) {
        SortedMap<String, Integer> chosen = new TreeMap<>();
        Queue<Lib> queue = new ArrayDeque<>(direct);         // breadth first: near ones first
        while (!queue.isEmpty()) {
            Lib lib = queue.poll();
            if (chosen.putIfAbsent(lib.name(), lib.version()) == null) {
                queue.addAll(requires.getOrDefault(lib, List.of()));
            }
        }
        return chosen;
    }

    /** Gradle: the highest version demanded by anybody wins. Repeats until nothing changes any more. */
    SortedMap<String, Integer> highestWins(List<Lib> direct) {
        SortedMap<String, Integer> chosen = new TreeMap<>();
        while (true) {
            SortedMap<String, Integer> next = new TreeMap<>();
            Set<Lib> seen = new HashSet<>();
            Deque<Lib> open = new ArrayDeque<>(direct);
            while (!open.isEmpty()) {
                Lib wanted = open.pop();
                next.merge(wanted.name(), wanted.version(), Math::max);
                Lib used = new Lib(wanted.name(), Math.max(wanted.version(), chosen.getOrDefault(wanted.name(), 0)));
                if (seen.add(used)) open.addAll(requires.getOrDefault(used, List.of()));
            }
            if (next.equals(chosen)) return chosen;
            chosen = next;
        }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Usual Spring project | Maven | Everybody knows it, few surprises |
| Many modules, long build | Gradle | Cache, only what changed |
| Android, Kotlin Multiplatform | Gradle | Standard there |
| Own special steps | Gradle | Freely programmable |
| Many teams, changing people | Maven | All projects look the same |

## TEXT Level 4: Architect
A common parent or a common BOM for all services determines versions in one place. Keep it small: versions and plugins, but no dependencies, as otherwise every service inherits things it does not need.

Have updates suggested automatically, with Renovate or Dependabot, in small steps every week. Whoever updates once a year has a project instead of a task.

Do not change the build tool without need. The gain is rarely as large as the effort. First measure where the time goes: usually it is the tests.

## TEXT A design decision
After adding a PDF library, the service reports NoSuchMethodError when starting. Option one: exclude the other version. Option two: determine the version in dependencyManagement. Option three: a check in the build in addition.

The tree shows: the PDF library is declared further up and brings an older Jackson along at the same distance. The team chooses options two and three. The correction takes one line, and the check prevents a repetition with the next library.

## LIST Common mistakes
- Versions scattered over modules. Contradictions. BOM.
- clean every time. Slow. Only in case of doubt.
- LATEST or ranges. Not repeatable. Fixed versions.
- api for everything. Everything compiled anew. implementation.
- Build tool installed by hand. Differences. Wrapper.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does a build tool do? | Load, compile, test, pack |
| Working | What is a BOM? | Versions only, matching |
| Advanced | Who wins in a conflict? | Nearest, highest |
| Architect | How do you manage 30 services? | Common BOM, automatic updates |

## LIST Remember
- Maven: nearest wins. Gradle: highest wins.
- NoSuchMethodError: look at the tree.
- Versions in one place.
- verify, not install.
- Always the wrapper.

# Questions

## CODE_OUTPUT HARD
A project declares `pdf` and `web` in this order. `pdf` needs `json` 1, `web` needs `core`, and `core` needs `json` 3. What is printed for the rules of Maven and Gradle?
```java
import java.util.*;

public class Main {
    record Path(String via, int length, int version) {}

    public static void main(String[] args) {
        List<Path> json = List.of(new Path("pdf", 2, 1), new Path("web > core", 3, 3));
        Path nearest = json.stream().min(Comparator.comparingInt(Path::length)).orElseThrow();
        Path highest = json.stream().max(Comparator.comparingInt(Path::version)).orElseThrow();
        System.out.println("Maven " + nearest.version() + ", Gradle " + highest.version());
    }
}
```
ANSWER: `Maven 1, Gradle 3`. With Maven, the short path through `pdf` wins, although `core` was built for version 3. A `NoSuchMethodError` in `core` is likely.
WHY: Determine the version explicitly in Maven: an entry in `dependencyManagement` applies to all paths, no matter how long they are. A direct dependency has the length 1 and therefore always wins too, but makes the library look as if your own code used it.

## MULTIPLE_CHOICE MEDIUM
A library is only listed under `<dependencyManagement>` in the parent POM, with version 2.1. What is the effect in a module?
OPTIONS:
( ) The library is on the classpath of all modules with version 2.1
( ) Nothing, because the section is only documentation
(*) Version 2.1 is used if the module or one of its dependencies needs the library; it is not added by itself
( ) The build fails if a module uses it without a version
ANSWER: The section determines versions (and possibly scopes and exclusions), but adds nothing.
WHY: That is precisely why it is suited to a common parent for many services. It also applies to transitive dependencies, which is what makes it the right place for solving conflicts. A BOM is a POM that only consists of this section, and is included with `<type>pom</type>` and `<scope>import</scope>`.

## THEORY MEDIUM
What is the difference between `implementation` and `api` in Gradle, and why does it matter for the speed of the build?
ANSWER: Both are needed for compiling and running your own module. With `api`, the library is also visible when compiling modules that use yours; with `implementation`, it is not. Use `api` only if types of the library occur in your own public methods. For speed: if an `implementation` dependency changes, the users of your module do not have to be compiled anew, since they cannot see it. With `api`, the change goes through the whole chain.
WHY: `api` exists only with the plugin `java-library`. In Maven, there is no equivalent: `compile` always passes on. As a result, code there often uses libraries that it has never declared, and breaks when the library in between removes them. `mvn dependency:analyze` finds such cases.

## SCENARIO HARD
After a harmless update of a library, the application starts, but fails with `NoSuchMethodError: com.fasterxml...` with the first request. All unit tests were green. How do you proceed, and how do you prevent it in future?
ANSWER: The code was compiled against a different version from the one on the classpath at runtime.
- Read the message: which class, which method? Which library contains it?
- `mvn dependency:tree -Dverbose -Dincludes=...` or `gradlew dependencyInsight`: which version was chosen, and by whom is another one demanded?
- Look in the finished package too: `jar tf app.jar | grep jackson`. Sometimes the class is contained twice, in another library that has packed it in.
- Correct: use the BOM of the framework and remove your own version numbers, or determine the version in one place. Exclude only if there is no other way.
- Prevent: Enforcer with `requireUpperBoundDeps`, and a test that starts the application and sends one real request.
- Combine updates with a run of all tests, one library per change, so that the cause is clear.
WHY: Unit tests did not find it because they do not load the affected combination. Java only looks for methods at the first call, and therefore such errors appear so late.

## THEORY EASY
What is the Maven or Gradle wrapper, and why does it belong in the repository?
ANSWER: A small script (`mvnw`, `gradlew`) with a settings file that states the version of the build tool. At the first call, it loads this version and uses it. So everybody, including the pipeline, builds with the same version without installing anything. For an update, you change one line, and it applies to all.
WHY: The settings file can also contain the checksum of the download (`distributionSha256Sum`). Without it, one would trust whatever the server delivers. With Gradle, a small JAR is also in the repository; its authenticity can be checked in the pipeline, as it is executed on every computer.

## MULTIPLE_CHOICE HARD
A project has the modules `common`, `booking` (needs `common`) and `report` (needs `booking`). You have changed `common`. Which command tests everything that could be broken by it, and nothing else?
OPTIONS:
( ) `mvn -pl common verify`
( ) `mvn -pl common -am verify`
(*) `mvn -pl common -amd verify`
( ) `mvn -pl report verify`
ANSWER: `-amd` (also make dependents) also builds the modules that depend on `common`: here `booking` and `report`.
WHY: `-am` goes in the other direction: also build what the module itself **needs**. `common` needs nothing, so only `common` would be built. A rule of thumb: `-am` if you want to build one module, `-amd` if you have changed one. In a pipeline for a large repository, the changed modules are determined from `git diff --name-only origin/main...`.

## SCENARIO MEDIUM
A build with 20 Maven modules needs 14 minutes. Management suggests changing to Gradle. How do you proceed?
ANSWER: Measure first where the time goes, since the tool itself is rarely the cause.
- A build report or the times per module in the output: how much is compiling, how much tests, how much downloading?
- Usually tests dominate: started Spring contexts, containers per class, fixed pauses. These would be just as slow with Gradle.
- In the pipeline: is the local store cached, or are 500 libraries loaded each time?
- Parallel building with `-T 1C`, if the modules permit it. The order results from the dependencies; a long chain limits the gain.
- Leave out `clean`, and build only changed modules and their users for merge requests.
- Try the build cache extension of Maven.
- Only then compare: transfer one part with Gradle and measure. Take into account the effort for all plugins and for the knowledge of the team.
WHY: Gradle is strong with many modules and small changes, thanks to its cache. If 11 of 14 minutes are tests that always run, a change will bring little and cost weeks.

# Subtopic: Git

# Lesson

## TEXT Big picture
Git keeps every state of a project, for ever and on every computer. Most people learn ten commands by heart and are afraid of the eleventh. This fear disappears as soon as you know how simple the inside is: Git stores snapshots, each one knows its predecessor, and a branch is nothing but a name that points to one of them. All commands either create new snapshots or move names. Practically nothing gets lost. Whoever has understood this can work out what a command does, instead of looking it up. This group begins with this model, and then covers branches, the choice between rebase and merge, and dealing with conflicts.

## TEXT Level 1: Basics
Think of a photo album. Each photo shows the entire room at a certain moment, and on the back is written who took it, why, and which photo came before it. Sticky notes mark important photos: "main", "my attempt".

If you take a new photo, the sticky note moves on to it. If you remove a sticky note, the photo is still there; it is only harder to find. And whoever copies the album has the whole history, not just the last picture.

## TABLE Key terms
| Term | Meaning | Example |
| Commit | Snapshot with predecessor and reason | 4f2a9c1 |
| Branch | Movable name for a commit | main |
| HEAD | Where you are at the moment | main |
| Index | What goes into the next commit | git add |
| Remote | Other copy | origin |
| Tag | Fixed name | v1.4.2 |
| Reflog | Diary of all movements | HEAD@{1} |

## CODE First example
Three commits, and a look at the inside: a branch is really just a file with a number.
```bash
git init -q -b main shop && cd shop
echo "price=1000" > shop.properties
git add shop.properties && git commit -qm "Price for adults"
echo "child=600" >> shop.properties
git commit -qam "Price for children"

git log --oneline                    # two commits, the newest at the top
cat .git/refs/heads/main             # the branch: 40 characters, nothing else
git cat-file -p HEAD                 # tree, parent, author, message
git show HEAD~1:shop.properties      # the file as it was one commit ago
```

## STEPS Level 2: Working knowledge
The three places:
1. Working folder: the files you see.
2. Index: the selection for the next commit. git add puts something in, git add -p in pieces.
3. Repository: the finished commits.

Every day:
4. git status and git diff before every commit. git diff --staged shows what will be in it.
5. A commit contains one thought. The first line says what it does, below that is the reason.
6. git fetch only loads. git pull also merges.

Taking back:
7. Change in the working folder: git restore file.
8. Out of the index: git restore --staged file.
9. Last commit not pushed yet, to be corrected: git commit --amend.
10. Commit already shared: git revert creates a counter-commit.
11. Everything seems lost: git reflog shows where HEAD was, and git switch -c rescue with this number brings it back.

Searching:
12. git log -S text finds the commit that added or removed a text. git blame shows the last change per line. git bisect finds the commit that broke something.

## DIAGRAM From the file to the server
Working folder -> Index : git add
Index -> Repository : git commit
Repository -> Remote : git push
Remote -> Repository : git fetch
Repository -> Working folder : git switch
Repository -> Reflog : every movement noted

## TEXT Level 3: Advanced
Internally, there are four kinds of objects. Blob: content of a file. Tree: a folder with names and references. Commit: a tree, predecessors, author, message. Tag: a name with a signature. The name of each object is the hash of its content. This has consequences: the same content is stored only once, and nobody can change an old commit without all subsequent ones getting a different number.

For this reason, no command really changes a commit. amend and rebase create new ones and move the name. The old ones remain, and can be found in the reflog for 90 days, or 30 days if no branch leads to them any more. What was never recorded with commit or at least add is lost.

reset moves the branch. With soft, index and files remain. By default, the index is reset. With hard, the files too, and here uncommitted work is really lost.

A secret that has been pushed is public, even if the next commit removes it. Change it immediately. Rewriting history with git filter-repo is the second step, and does not reach copies of others.

Large files make every copy slow for ever, as they stay in the history. Use Git LFS or a different store for them. For large repositories, there are partial clone and sparse checkout.

Bisect works automatically with a script: git bisect run ./mvnw -q test. With 1,000 commits, ten steps are enough.

## CODE Production example
How Git names a file: hash of a short header and the content. The result is the same as that of git hash-object.
```java
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

class GitObjects {
    static String blobId(byte[] content) { return id("blob", content); }

    private static String id(String type, byte[] content) {
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            sha1.update((type + " " + content.length + "\0").getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(sha1.digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Commits reachable from a name: everything else is only held by the reflog. */
    static Set<String> reachable(String from, Map<String, List<String>> parents) {
        Set<String> seen = new LinkedHashSet<>();
        Deque<String> open = new ArrayDeque<>(List.of(from));
        while (!open.isEmpty()) {
            String commit = open.pop();
            if (seen.add(commit)) open.addAll(parents.getOrDefault(commit, List.of()));
        }
        return seen;
    }

    public static void main(String[] args) {
        System.out.println(blobId("price=1000\n".getBytes(StandardCharsets.UTF_8)));
    }
}
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| How do we work with branches? | Branching and merging |
| What is a merge commit? | Branching and merging |
| Clean history or true history? | Rebase vs merge |
| Is force push allowed? | Rebase vs merge |
| What do I do with the markers? | Resolving conflicts |
| Merged without conflict, but broken? | Resolving conflicts |

## TEXT Level 4: Architect
Messages are letters to people who will be looking for an error in three years. "Fix" helps nobody. "Round refunds down, because the provider refuses fractions of a cent" does.

One repository for everything or one per service? A common one makes changes across several services easy, but needs tools that only build what is affected. Separate ones give independence, but make common changes laborious. Decide according to how often things are changed together.

Protect main: no direct push, green checks and a review are mandatory, no force push. Secrets are recognised by the server before they are accepted.

## TEXT A design decision
A colleague has pushed an access key by mistake, and noticed after ten minutes. Option one: remove it with a new commit. Option two: rewrite the history. Option three: revoke the key immediately, then look at the rest.

Programs search public repositories within seconds. Option one leaves it in the history, option two comes too late. The team chooses option three: revoke, check the use, and only then tidy up. Afterwards, it switches on the check when pushing.

## LIST Common mistakes
- Commit with ten topics. Cannot be taken back. One thought.
- Message without a reason. Useless later. Why, not only what.
- reset --hard as a habit. Work lost. restore, stash.
- Secret removed by a commit. Still there. Revoke it.
- Copying the folder as a backup. Git already is one. Branch.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a commit? | Snapshot, predecessor, reason |
| Working | Reset or revert? | Move, counter-commit |
| Advanced | How do you find a lost commit? | reflog, new branch |
| Architect | One repository or many? | Changed together, tools |

## LIST Remember
- Snapshots with predecessors.
- A branch is a name.
- Commits are never changed, only replaced.
- The reflog saves almost everything.
- Pushed secrets are burnt.

# Subtopic: Git › Branching and merging

# Lesson

## TEXT Big picture
Several people change the same project at the same time. So that nobody disturbs the others, everybody works on a branch of their own and brings the result together later. Creating a branch takes a fraction of a second. The difficulty is not the technology but the time: the longer a branch lives, the further it moves away from the rest, and the more painful the merge becomes. This is why the best teams work with branches that live for hours or a few days. This lesson shows what happens in a merge, which forms there are, which way of working suits which team, and how unfinished work can be merged without harming anybody.

## TEXT Level 1: Basics
Think of two people who are editing the same guidebook. Each takes a copy. After a day, they lay both next to the original: one has changed the chapter on museums, the other the one on restaurants. Merging takes a minute.

If they only meet after three months, both have rewritten everything, chapters have been moved, and each has introduced different terms. Now merging takes a week. The copies are not the problem, but the three months.

## TABLE Key terms
| Term | Meaning | Example |
| Merge base | Last common commit | Where the paths parted |
| Fast-forward | Only move the name | No commit of its own |
| Merge commit | Commit with two predecessors | Brings both together |
| Squash | Everything as one new commit | Per pull request |
| Trunk-based | Everybody merges daily into main | Short branches |
| Release branch | Maintain an old version | release/1.4 |

## CODE First example
Two branches change different lines. Git compares both with the common starting point and takes over both changes.
```bash
git init -q -b main shop && cd shop
printf 'adult=1000\n\n\nchild=600\n\n\nstudent=800\n' > prices.txt
git add . && git commit -qm "Prices"

git switch -qc raise-adults
sed -i.bak 's/adult=1000/adult=1100/' prices.txt && git commit -qam "Adults pay more"

git switch -q main
sed -i.bak 's/student=800/student=750/' prices.txt && git commit -qam "Students pay less"

git merge -q --no-edit raise-adults        # both changes, without a conflict
grep = prices.txt                          # adult=1100, child=600, student=750
git log --oneline --graph                  # the merge commit has two predecessors
```

## STEPS Level 2: Working knowledge
How a merge works:
1. Git looks for the merge base.
2. For each place: changed by only one side? Then take this one.
3. Changed by both in the same way? Then take it once.
4. Changed by both in different ways? Conflict. A person decides.

The usual procedure:
5. Fetch, then a new branch from origin/main.
6. Small commits, push early, open the pull request early as a draft.
7. Bring in main at least daily.
8. Checks green, review, merge, delete the branch.

Three ways of merging a pull request:
9. Merge commit: all single commits remain, plus one that brings them together.
10. Squash: one commit per pull request. Simple history, single steps are lost.
11. Rebase: single commits are placed on top, without a merge commit.

Unfinished work:
12. Merge it anyway, but switched off by a feature flag.

## DIAGRAM Short-lived branch
Main -> Feature branch : in the morning
Feature branch -> Pull request : push early
Pull request -> Checks : build and test
Checks -> Review : green
Review -> Main : merge, delete the branch
Main -> Production : deliver

## TEXT Level 3: Advanced
Trunk-based or Git flow? Git flow has permanent branches for development, releases and corrections. It comes from a time when software was delivered on data carriers every few months. For services delivered continuously, it is a burden: every change is merged several times. It still makes sense if you have to maintain several versions at the same time, for example a library or an installed product.

With trunk-based working, main is always deliverable. The conditions are quick tests, feature flags and small steps. Release branches are only created when needed, and get corrections by cherry-pick from main, never the other way round. Otherwise, a correction is missing in the next version.

Taking back a merge has a trap. git revert -m 1 takes back the changes, but not the fact that the branch has been merged. If you merge it again later, nothing happens, because Git regards the commits as contained. You have to revert the revert first.

With squash, Git does not know that the branch has been merged, since the new commit has no connection to it. git branch --merged therefore does not show it, and continuing to work on such a branch leads to conflicts with your own changes. So delete it after squashing, always.

Both checked green separately does not mean green together. A merge queue tests each pull request together with those in front of it before it reaches main.

## CODE Production example
Finding the common starting point, as Git does, and deciding from it what kind of merge is possible.
```java
import java.util.*;

class CommitGraph {
    private final Map<String, List<String>> parents = new HashMap<>();

    CommitGraph commit(String id, String... parentIds) {
        parents.put(id, List.of(parentIds));
        return this;
    }

    Set<String> ancestors(String from) {
        Set<String> seen = new HashSet<>();
        Deque<String> open = new ArrayDeque<>(List.of(from));
        while (!open.isEmpty()) {
            String id = open.pop();
            if (seen.add(id)) open.addAll(parents.getOrDefault(id, List.of()));
        }
        return seen;                                          // including the commit itself
    }

    /** Common ancestors that are not reachable from another common one. Several are possible (criss-cross). */
    SortedSet<String> mergeBases(String a, String b) {
        Set<String> common = ancestors(a);
        common.retainAll(ancestors(b));
        SortedSet<String> best = new TreeSet<>(common);
        for (String candidate : common) {
            Set<String> older = ancestors(candidate);
            older.remove(candidate);
            best.removeAll(older);
        }
        return best;
    }

    String mergeInto(String target, String source) {
        if (ancestors(target).contains(source)) return "already up to date";
        if (ancestors(source).contains(target)) return "fast-forward";
        return "merge commit, base " + mergeBases(target, source);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Service, delivered continuously | Trunk-based | One line, small steps |
| Several versions in maintenance | Release branches | Old ones need corrections |
| Pull request with "wip" commits | Squash | Nobody needs them |
| Carefully divided commits | Merge commit or rebase | Steps are valuable |
| Large restructuring | Many small merges, flag | No branch for weeks |

## TEXT Level 4: Architect
The way of branching follows from the way of delivery, and not the reverse. Clarify first: how often do we deliver, and how many versions live at the same time?

The age of branches is a good measure. If pull requests stay open for five days, the cause is rarely Git, but too large changes or a lack of time for reviews. Agree that reviews come before your own new work.

Put rules into the server and not into a document: protected main, mandatory checks, only the permitted kind of merge, automatic deletion.

## TEXT A design decision
Five developers work with branches that last about three weeks. Every merge costs one to two days. Option one: merge main into the branches weekly. Option two: trunk-based with feature flags. Option three: a separate branch for integration.

Option three moves the pain to a different place. Option one eases it. The team chooses option two in two steps: first divide pull requests into parts of at most two days, then introduce flags for larger ones. Merging is hardly ever a topic any more.

## LIST Common mistakes
- Branches for weeks. Painful merging. Small steps.
- Working on after a squash. Conflicts with yourself. New branch.
- Correction only on the release branch. Missing in the next version. Main first.
- Reverted merge merged again. Changes missing. Revert the revert.
- Feature flags never removed. Confusion. Expiry date.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why branches? | Work separately, merge |
| Working | Merge, squash or rebase? | History, single steps |
| Advanced | Taking back a merge? | revert -m 1, trap |
| Architect | Git flow or trunk-based? | Frequency, versions |

## LIST Remember
- The age of a branch is the problem.
- Compare both sides with the base.
- Main is always deliverable.
- Squashed means finished: delete.
- Hide unfinished work behind a flag.

# Questions

## MULTIPLE_CHOICE HARD
A feature branch was merged into main with a merge commit, then taken back with `git revert -m 1`, because of an error. The error has been corrected on the branch with one further commit. Now the branch is merged again. What is in main afterwards?
OPTIONS:
( ) Everything from the feature branch including the correction
(*) Only the correcting commit; the other changes are still missing
( ) Nothing, the merge fails with an error
( ) The state before the first merge
ANSWER: For Git, the old commits of the branch are already contained in main. Only the new one is brought in, and it is probably useless by itself.
WHY: `revert` adds a counter-commit, but does not change the history. The solution is to first revert the revert (`git revert <revert commit>`), and then merge the correction. Alternatively, put the branch on new commits with `git rebase --no-ff`, so that Git regards them as unknown.

## CODE_OUTPUT MEDIUM
What does the last command print?
```bash
git init -q -b main demo && cd demo
git commit -q --allow-empty -m A
git switch -qc feature
git commit -q --allow-empty -m B
git switch -q main
git merge -q feature
git commit -q --allow-empty -m C
git merge feature
git log --format=%s | tr '\n' ' '
```
ANSWER: `Already up to date.` from the second merge, then `C B A `. The first merge was a fast-forward: main simply moved to B. There is therefore no merge commit.
WHY: The second merge does nothing, since B is already contained in main. If you want a visible merge commit in any case, for example so that a whole feature can be taken back at once, use `git merge --no-ff feature`.

## SCENARIO HARD
Your team maintains a library with the versions 2.x (current) and 1.x (still used by large customers for a year). A security gap affects both. How do you organise branches and the correction?
ANSWER: Main contains the development of 2.x, and a long-lived branch `release/1.x` the maintenance of the old line.
- Correct on main first, with a test that shows the gap. Release 2.x.y.
- Then transfer it to `release/1.x` with `git cherry-pick -x <commit>`. `-x` notes the origin in the message. If the code has moved too far apart, write it anew there, but with the same test.
- Never correct only on the old branch, as otherwise the gap returns with the next version.
- Release 1.x.z from the branch and mark both with a tag.
- With a security gap: prepare it privately, for example in a private fork, and publish both versions at the same time, since the correction shows attackers the gap.
- The pipeline must run for both branches, with the respective Java version.
- State an end date for 1.x and announce it. Every maintained line costs time with each correction.
WHY: Here a long-lived branch is right, because two versions really live at the same time. This is the case that distinguishes a library from a service.

# Subtopic: Git › Rebase vs merge

# Lesson

## TEXT Big picture
There are two ways to bring your branch up to date with main. A merge ties both lines together and leaves everything as it was. A rebase takes your commits and writes them anew at the end of main, as if you had only just begun. The result in the files is the same, but the history is different: once true but branched, once straight but touched up. Hardly any topic in Git is discussed as passionately, and yet one simple rule is enough for everyday life: rewrite your own, unshared work, and never that of others. This lesson explains why, shows how to tidy up commits before the review, and how to get out again if something has gone wrong.

## TEXT Level 1: Basics
Think of a diary of a journey for two. You were travelling separately for a week. With a merge, both diaries are bound together: "Here we parted, here we met again." With a rebase, you copy out your pages and put them behind those of the other person, with new page numbers.

The copied one reads better. But if somebody has already quoted your old pages by number, their references now point to nothing.

## TABLE Key terms
| Term | Meaning | Example |
| Rebase | Commits written anew on a new base | git rebase main |
| Interactive | Choose, reorder, combine | git rebase -i |
| Fixup | Correction for an earlier commit | commit --fixup |
| Force push | Overwrite the remote branch | Dangerous |
| Force with lease | Only if nobody else has pushed | Better |
| Reflog | The way back | HEAD@{5} |

## CODE First example
The same starting point, both ways. Look at the number of commits and predecessors.
```bash
git init -q -b main shop && cd shop
git commit -q --allow-empty -m "Start"
git switch -qc feature
echo a > a.txt && git add . && git commit -qm "Feature part 1"
echo b > b.txt && git add . && git commit -qm "Feature part 2"
git switch -q main
echo m > m.txt && git add . && git commit -qm "Other work"

git switch -qc with-merge feature
git merge -q --no-edit main                   # one more commit, with two predecessors
git switch -qc with-rebase feature
git rebase -q main                            # two new commits on top of main

git diff --stat with-merge with-rebase        # empty: the files are the same
git log --oneline --graph with-merge with-rebase
```

## STEPS Level 2: Working knowledge
The rule:
1. Only I use the branch: rebase is allowed.
2. Others have built upon it, or it is main: never rewrite. Merge or revert.

Tidying up before the review:
3. Record corrections with git commit --fixup=commit.
4. git rebase -i --autosquash origin/main puts them in the right place and combines them.
5. In the list: pick keeps, reword changes the message, squash and fixup combine, drop removes, edit stops.

Pushing after a rebase:
6. git push --force-with-lease --force-if-includes. Never simply --force.
7. The first refuses if somebody has pushed something in the meantime. The second also refuses if you have fetched it but not looked at it.

If it goes wrong:
8. In the middle: git rebase --abort.
9. Afterwards: git reset --hard ORIG_HEAD, or look in the reflog of the branch.

Useful settings:
10. pull.rebase=true avoids senseless merge commits when pulling.
11. rebase.autoStash=true puts uncommitted changes aside.

## DIAGRAM What a rebase does
Old commits -> Put aside : as differences
Main -> New base : start here
Put aside -> New commits : apply one by one
New base -> New commits : predecessor
New commits -> Branch name : points here now
Old commits -> Reflog : still there

## TEXT Level 3: Advanced
A rebase applies each commit singly. This has consequences. The same conflict may occur several times, once per commit. git rerere remembers your solutions and repeats them. And: the commits in between have never been tested in this combination. If you need every commit to be buildable, for example for bisect, let it be checked with git rebase --exec "./mvnw -q test".

The numbers change, since the predecessor is part of the hash. So comments in a review may lose their place. git range-diff compares the old and the new series and shows what has really changed.

Branches that build upon each other: git rebase --update-refs moves all names in between along with it. Without it, each has to be moved by hand.

If a base branch has been squashed into main, a normal rebase tries to apply its commits again, and conflicts with itself arise. The solution is to state exactly what is to be moved: git rebase --onto main old-base my-branch.

A merge has its value too. The commit records that and when two lines came together, and all commits remain as they were tested. With git log --first-parent, you can read main like a straight list despite all the branches. That is often the best of both worlds.

Signatures are lost in a rebase and have to be created anew. When a button on the web does it, the server signs, and not you.

## CODE Production example
Tidy up before the review: a correction found later goes into the commit to which it belongs.
```bash
git init -q -b main shop && cd shop
git commit -q --allow-empty -m "Start"
git switch -qc feature
echo "limit=10" > discount.txt && git add . && git commit -qm "Add group discount"
echo "seats" > seats.txt        && git add . && git commit -qm "Add seat plan"

# the review finds an error in the first commit
echo "limit=9" > discount.txt
git commit -qa --fixup=":/Add group discount"

git tag before-tidying                                   # a safety net costs nothing
git -c sequence.editor=: rebase -q -i --autosquash main  # accept the prepared list as it is

git log --format='%s' main..HEAD                         # Add seat plan, Add group discount: two commits
git diff --quiet before-tidying HEAD && echo "same content"
```

## TABLE This or that
| Situation | Use | Reason |
| Own branch, not shared | Rebase | Straight, readable |
| Branch used by several people | Merge | Nobody loses anything |
| Main into a long branch with conflicts | Merge | Solve conflicts only once |
| "wip", "typo", "again" commits | Interactive rebase or squash | Noise |
| Correct main | revert | History is shared |

## TEXT Level 4: Architect
Decide on one way per repository, and set it on the server. Mixing causes more trouble than either of the two.

Ask what the history is for. If you look for errors with bisect and take back single changes, small, buildable commits are worth a lot. If each pull request is small, squash is sufficient, and nobody has to master interactive rebase. For most teams, that is the best choice.

Forbid force pushes for shared branches technically. A rule on paper only holds until the first tired evening.

## TEXT A design decision
A team argues about the history: some want it straight, others true. Option one: everybody as they like. Option two: rebase and tidy commits as a duty. Option three: free on your own branch, squash when merging.

Option one makes the history unreadable. Option two demands a lot from newcomers. The team chooses option three. For large pull requests with deliberately divided commits, a merge commit is permitted as an exception.

## LIST Common mistakes
- Shared branch rewritten. Work of others gone. Merge.
- --force. Overwrites blindly. --force-with-lease.
- Rebase with 40 commits. The same conflict many times. Squash first.
- Panic after a mistake. Everything still there. reflog.
- pull creates merge commits. Noise. pull.rebase.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does rebase do? | New commits on a new base |
| Working | When not? | Shared branches |
| Advanced | What does --onto do? | Move a part, after a squash |
| Architect | Which history do you want? | Purpose, one rule |

## LIST Remember
- Rewrite only your own.
- New base, new numbers.
- Force only with lease.
- Set a tag before tidying up.
- The reflog is the way back.

# Questions

## CODE_OUTPUT HARD
What do the last two commands print?
```bash
git init -q -b main demo && cd demo
git commit -q --allow-empty -m A
git switch -qc feature
echo 1 > f && git add f && git commit -qm B
git switch -q main
echo 2 > m && git add m && git commit -qm C
git switch -q feature
git branch old
git rebase -q main
git log --format=%s | tr '\n' ' '
git log --format=%s feature..old | tr '\n' ' '
```
ANSWER: `B C A ` and then `B `. After the rebase, feature consists of A, C and a **new** B. The old B still exists and hangs on `old`. As it has a different number, Git regards it as a commit that is missing in feature.
WHY: `feature..old` means: reachable from old, but not from feature. The two Bs have the same content but different predecessors, and so different hashes. If `old` were a branch of a colleague, the next merge would bring B into the history a second time. `git cherry` or `git log --cherry-pick` recognise commits with the same content.

## THEORY MEDIUM
What is the difference between `git push --force` and `git push --force-with-lease`? Why is the second alone not completely safe?
ANSWER: `--force` replaces the remote branch, no matter what is there. `--force-with-lease` first compares: is the remote branch still where my `origin/branch` points to? If a colleague has pushed something in the meantime, it is refused. The gap: if a `git fetch` has been carried out in the background, for example by the IDE, `origin/branch` is up to date, although you have not looked at the new commits. The comparison succeeds, and the work of the colleague is overwritten.
WHY: `--force-if-includes` closes this gap: it additionally checks whether the fetched state was ever contained in your own branch. Best as an alias or with the setting `push.useForceIfIncludes=true`. On shared branches, both should be impossible anyway.

## SCENARIO HARD
A colleague has rebased a shared branch and pushed it with `--force`. Three of your commits are missing on the server. Your last `git pull` was yesterday, and you have two further commits locally. How do you save everything?
ANSWER: Stay calm and first do nothing that moves your branch. Your local branch still contains everything.
- First of all, a safety net: `git branch rescue`.
- `git fetch`, then look: `git log --oneline --graph rescue origin/feature`.
- Determine what is only with you: `git cherry -v origin/feature rescue`. Lines with `+` are missing there, lines with `-` exist with the same content.
- Create a new state: `git switch -C feature origin/feature`, then transfer the missing ones with `git cherry-pick`, oldest first.
- Alternatively `git rebase --onto origin/feature <last commit before mine> rescue`.
- Test, push normally, without force.
- If the commits were only on the server: the reflog of a colleague who had fetched them, or the events of the platform, help. GitHub keeps commits without a branch for some time.
- Afterwards, talk about the rule, and protect the branch on the server.
WHY: Practically nothing is lost as long as it was committed once and somebody has a copy. The greatest danger is acting hastily, for example `git reset --hard origin/feature` on the only branch with your commits.

## MULTIPLE_CHOICE HARD
Branch `b` was created from branch `a`. `a` has been squashed into main and deleted. `git rebase main` on `b` now leads to conflicts in files that you have only changed on `a`. What is the cleanest solution?
OPTIONS:
( ) Solve the conflicts, there is no other way
( ) `git merge main` with the strategy option `ours`
(*) `git rebase --onto main <last commit of a> b`
( ) `git push --force`
ANSWER: This moves only the commits after the end of `a`, that is, only the actual work of `b`.
WHY: With a normal rebase, Git also takes the commits of `a`, since they are not contained in main: there, only the squashed commit with a different number exists. It would apply the same changes a second time. If you do not know the last commit of `a` any more, look for it in `git reflog show a` or in the log of `b`. An `-X ours` could silently discard real changes.

## CODING MEDIUM
Write a sequence of commands that splits the last commit, which contains two unrelated changes in `price.txt` and `seats.txt`, into two commits with their own messages.
ANSWER: Take back the commit but keep the files, then record them individually.
WHY: `git reset HEAD~1` (default `--mixed`) moves the branch back one commit and empties the index, while the files stay as they are. If both changes are in the same file, choose the pieces with `git add -p`. For an older commit, mark it with `edit` in `git rebase -i`, do the same there, and then `git rebase --continue`. Only as long as the commit has not been shared.
EXAMPLE:
```bash
git reset -q HEAD~1
git add price.txt && git commit -qm "Raise the price for adults"
git add seats.txt && git commit -qm "Add row H"
```

## THEORY EASY
You have carried out a rebase and notice that a commit is missing. How do you get back to the state before it?
ANSWER: `git reflog` lists all positions of HEAD. Look for the entry before "rebase (start)", and go there with `git reset --hard HEAD@{n}`. More simply: `git reflog show my-branch` only shows the movements of the branch, there `my-branch@{1}` is the state directly before the rebase. Immediately afterwards, `git reset --hard ORIG_HEAD` works too.
WHY: Commits are never changed or deleted immediately. They stay for at least 30 days, even without a branch. `ORIG_HEAD` is overwritten by the next dangerous command (reset, merge, rebase), so the reflog is the more reliable way. Uncommitted changes are not in it: `reset --hard` would discard them, so record them or put them aside with `git stash` beforehand.

# Subtopic: Git › Resolving conflicts

# Lesson

## TEXT Big picture
A conflict is not an error and not a failure. It is a question: two people have changed the same place in different ways, and Git does not guess which one is right. Many regard it as a disturbance, click on "take mine" and thereby delete the work of a colleague. Correctly understood, the solution is often neither the one nor the other, but a third version that fulfils both intentions. For this, you have to know what each side wanted. This lesson shows how to see the common starting point too, how to go through a conflict step by step, and why the more dangerous conflicts are those that Git does not report at all.

## TEXT Level 1: Basics
Think of a shopping list for a party. It said "10 bottles of juice". One of you changes it to 15, because more guests are coming. The other crosses it out and writes "10 bottles of lemonade", because nobody likes juice.

Whoever only sees the two new versions chooses one. Whoever also sees the original knows: one person wanted more, the other something different. The right solution is 15 bottles of lemonade, and it is written on neither of the two lists.

## TABLE Key terms
| Term | Meaning | Example |
| Ours | Side on which you are | HEAD |
| Theirs | Side that is brought in | feature |
| Base | Common starting point | Shown by zdiff3 |
| Markers | Show both sides | Seven characters |
| rerere | Remembers solutions | Repeats them |
| Semantic conflict | Merged without a conflict, broken | Method renamed |

## CODE First example
With the style zdiff3, Git also shows the starting point. Only this makes the two intentions visible.
```text
<<<<<<< HEAD
int bottles = 15;                 // ours: more guests
String drink = "juice";
||||||| 3f1c2aa
int bottles = 10;                 // base: this is how it was
String drink = "juice";
=======
int bottles = 10;                 // theirs: a different drink
String drink = "lemonade";
>>>>>>> feature/drinks

The solution fulfils both:

int bottles = 15;
String drink = "lemonade";
```

## STEPS Level 2: Working knowledge
Set up once:
1. git config --global merge.conflictStyle zdiff3
2. git config --global rerere.enabled true

Going through a conflict:
3. git status lists the files concerned.
4. What did each side want? git log --merge -p shows only the commits that touch the conflict.
5. If in doubt, ask the person who made the change. It takes two minutes.
6. Write the version that fulfils both intentions. Remove all markers.
7. Compile and test. A conflict solved is new code.
8. git add, then git merge --continue or git rebase --continue.

If you are lost:
9. git merge --abort or git rebase --abort. Nothing has happened.
10. A single file from the beginning: git checkout --conflict=zdiff3 file.

For whole files:
11. git restore --ours or --theirs. During a rebase the two are swapped: ours is main, theirs is your own commit.

Generated files such as package-lock.json:
12. Do not merge by hand. Take one side and generate it anew.

## DIAGRAM Way through a conflict
Conflict -> Base : how was it before
Base -> Our intention : compare
Base -> Their intention : compare
Our intention -> Common solution : fulfil both
Their intention -> Common solution : fulfil both
Common solution -> Tests : new code
Tests -> Commit : continue

## TEXT Level 3: Advanced
Why the sides are swapped in a rebase: Git first goes to main and then applies your commits there, one after the other. You are thus standing on main, and what is brought in are your own commits. Whoever thinks in "mine and yours" picks the wrong one. Better to look at the names behind the markers.

A merge without a conflict is not a correct merge. One person renames a method and adapts all calls. The other adds a new call with the old name, in a different file. Git reports nothing, and the code does not compile. Even worse when it does compile: one halves a value in the method, the other halves it at the call. Only tests after the merge help here, and a merge queue that carries them out before main is changed.

Moved code leads to conflicts that are hard to read. Therefore separate commits: first move, then change. Never format the entire project in the same pull request as a change of content. For large formattings, .git-blame-ignore-revs keeps the history usable.

rerere stores your solution for a conflict and applies it when it appears again, for example after an aborted rebase. A wrong solution is repeated as well: git rerere forget file.

For certain files, a rule can be stored in .gitattributes. merge=union keeps the lines of both sides, suitable for a list of changes, unsuitable for code.

Database migrations conflict without Git noticing: two branches both create version 42 in differently named files.

## CODE Production example
The rule by which Git decides, using settings as an example: compare both sides with the base, and ask only if both have changed something differently.
```java
import java.util.*;

class ThreeWayMerge {
    record Result(SortedMap<String, String> merged, List<String> conflicts) {}

    /** A missing key means: does not exist on this side. */
    static Result merge(Map<String, String> base, Map<String, String> ours, Map<String, String> theirs) {
        SortedSet<String> keys = new TreeSet<>(base.keySet());
        keys.addAll(ours.keySet());
        keys.addAll(theirs.keySet());
        SortedMap<String, String> merged = new TreeMap<>();
        List<String> conflicts = new ArrayList<>();
        for (String key : keys) {
            String before = base.get(key), our = ours.get(key), their = theirs.get(key);
            String value;
            if (Objects.equals(our, their)) value = our;                  // the same on both sides
            else if (Objects.equals(before, our)) value = their;          // only they have changed it
            else if (Objects.equals(before, their)) value = our;          // only we have changed it
            else {
                conflicts.add(key + ": was " + before + ", ours " + our + ", theirs " + their);
                continue;                                                 // do not guess
            }
            if (value != null) merged.put(key, value);                    // null: deleted
        }
        return new Result(merged, conflicts);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| A few lines, both meaningful | Combine by hand | Both intentions |
| Generated file | Generate anew | Merging is senseless |
| Binary file | Choose one side, talk | Cannot be merged |
| Conflict in 30 files | Abort, talk to each other | Something fundamental |
| The same conflict again and again | rerere, shorter branches | Fight the cause |

## TEXT Level 4: Architect
Many conflicts are a hint about the structure. If everybody constantly changes the same file, it does too much: a central configuration, a huge class, a list of all routes. Divide it up, and the conflicts disappear.

Agree on the format, and let a tool enforce it. Then nobody argues about spaces, neither people nor Git.

Large restructurings are announced: "On Tuesday, I will be moving the package booking." Whoever has open work there merges beforehand.

## TEXT A design decision
Two pull requests are green individually. After both have been merged, main is broken. This happens weekly. Option one: every branch must be up to date with main before merging. Option two: a merge queue. Option three: whoever breaks it corrects it.

Option one forces everybody to bring in main again and again and to wait for the checks, whenever somebody else was quicker. The team chooses option two: the platform tests in the order of the queue, together with those in front. Main has been green since.

## LIST Common mistakes
- "Take mine" out of habit. Work of others deleted. Both intentions.
- Not tested after solving. New error. Test.
- ours and theirs mixed up in a rebase. Wrong side. Look at the names.
- Lock file merged by hand. Inconsistent. Generate it.
- Format and content together. Unreadable. Separate.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | When does a conflict arise? | Same place, different |
| Working | How do you solve one? | Base, intentions, test |
| Advanced | What is a semantic conflict? | Git silent, code broken |
| Architect | How do you get fewer? | Small steps, structure |

## LIST Remember
- A conflict is a question.
- Look at the base.
- The solution is often a third version.
- Solved is new code: test it.
- The silent conflicts are the dangerous ones.

# Questions

## CODE_OUTPUT HARD
A conflict arises first in a merge, then in a rebase of the same branches. What is printed?
```bash
git init -q -b main demo && cd demo
echo base > f && git add f && git commit -qm base
git switch -qc feature && echo mine > f && git commit -qam feature
git switch -q main && echo main > f && git commit -qam main
git switch -q feature
git merge main > /dev/null
git restore --ours f && cat f
git merge --abort
git rebase main > /dev/null 2>&1
git restore --ours f && cat f
```
ANSWER: `mine` and then `main`. In the merge, you are standing on feature, so "ours" is your own version. In the rebase, Git first goes to main and applies your commit there, so "ours" is the version of main.
WHY: Whoever uses `--ours` in a rebase out of habit discards their own work, without an error message. The names behind the markers (`<<<<<<< HEAD` and `>>>>>>> 1a2b3c (feature)`) are more reliable than the words. In IDEs, the sides are usually labelled with the branch names.

## THEORY MEDIUM
Why does the conflict style `zdiff3` (or `diff3`) help when solving conflicts? Explain with an example.
ANSWER: In addition to the two sides, it shows the common starting point. Without it, you see `timeout=30` and `timeout=5; retries=3`, and do not know who changed what. If the base says `timeout=5`, it is clear: one side has increased the time, the other has added repetitions. The solution is `timeout=30; retries=3`. If the base says `timeout=30`, the other side has deliberately reduced it, and the solution is `timeout=5; retries=3`.
WHY: The same two versions thus lead to different correct solutions, depending on where they came from. `zdiff3` additionally moves lines that are the same on both sides out of the conflict, so that it becomes shorter. It is not the default and has to be switched on: `git config --global merge.conflictStyle zdiff3`.

## SCENARIO HARD
Two developers each add a Flyway migration on their branches: `V42__add_seat_row.sql` and `V42__create_voucher.sql`. Both pull requests are green, and Git reports no conflict. What happens after merging, and how do you prevent it?
ANSWER: The file names are different, so for Git there is no conflict. When starting, Flyway finds two migrations with version 42 and stops: "Found more than one migration with version 42". The application does not start.
- Immediately: give the migration that has not been carried out anywhere yet a new number. If one has already been carried out in an environment, it must keep its number and its content.
- A related trap: branch A gets 43 and is delivered, B with 42 comes later. Flyway ignores or refuses the older one, depending on `outOfOrder`.
- Prevent: use the time as the version (`V20261230_1805__...`), then numbers practically never meet.
- In addition, a check in the pipeline that all versions are unique and newer than those in main.
- A merge queue or the duty to be up to date tests both together **before** main breaks. A test that carries out all migrations on an empty database would have found it.
WHY: This is a semantic conflict: textually everything fits together, in meaning it does not. The same pattern exists with ports, routes, numbers of error codes and names of beans.
