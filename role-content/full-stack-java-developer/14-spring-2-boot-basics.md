# Topic: Spring Framework and Spring Boot

# Subtopic: Spring Boot basics

# Lesson

## TEXT Big picture
Before Spring Boot, a new project began with days of work: choosing libraries whose versions fit together, setting up a web server, writing configuration. Spring Boot turns this around. It looks at which libraries are present and sets up everything in the usual way. You only write down what should be different. In addition, it brings what operation needs: settings per environment, health checks and metrics. The result is a single file that starts anywhere where Java is available.

## TEXT Level 1: Basics
Think of a meal kit. The box contains matching ingredients in the right amounts (starters) and a recipe that already works (auto-configuration). You can salt it differently (settings) or replace an ingredient by your own (own bean). And on the packaging there is a display that shows whether everything is still fresh (Actuator).

Our example: the service of the bike rental, which should run in development, in the test and in production.

## TABLE Key terms
| Term | Meaning | Small example |
| Starter | Bundle of matching dependencies | spring-boot-starter-webmvc |
| Auto-configuration | Beans according to what is there | Connection pool |
| BOM | List of versions that fit together | spring-boot-dependencies |
| Executable JAR | Program with everything inside | java -jar app.jar |
| Profile | Name for an environment | prod |
| Actuator | View into the running service | /actuator/health |

## STEPS Level 2: Working knowledge
From zero to a running service:
1. On start.spring.io, choose the build tool, the Java version and the starters.
2. The main class with @SpringBootApplication belongs in the topmost package.
3. Write a controller and start it.
4. Put settings into application.yml, for example the address of the database.
5. Secrets do not belong in there but come as environment variables.
6. Add the Actuator, and have health checked by the platform.
7. Build with mvn package. The result is an executable JAR.
8. Run it in a container, as a user without root rights.

## DIAGRAM What happens at the start
main method -> SpringApplication.run : begins
SpringApplication.run -> Settings : reads all sources
SpringApplication.run -> Own beans : scan
Own beans -> Auto-configuration : fills the gaps
Settings -> Auto-configuration : adjust
Auto-configuration -> Web server : starts on 8080
Web server -> Ready : accepts requests

## TEXT Level 3: Advanced
@SpringBootApplication consists of three annotations: @SpringBootConfiguration, @EnableAutoConfiguration and @ComponentScan.

The order is important: first your own beans are read, then the auto-configurations. So these can check whether you have already defined something, and hold back.

Version 4 brought some changes that make old instructions wrong. spring-boot-starter-web is now called spring-boot-starter-webmvc; the old name still exists but is outdated. The large auto-configuration library has been divided into modules per technology. For Flyway, for example, the library alone is no longer enough, the starter is needed. Tests have starters of their own. JSON is processed by Jackson 3.

The executable JAR contains all libraries as JAR files within it. For containers, one unpacks it into layers, so that only your own small code changes with each release and not 60 MB of libraries.

Starting can be made quicker by an AOT cache of the JVM or by native compilation with GraalVM. The latter starts in fractions of a second but takes minutes to build and needs special care with reflection.

## CODE Production example
The main class stays small. A check at the start stops the application if it is running with a dangerous combination. This is better than a note in the documentation: nobody can overlook it.
```java
@SpringBootApplication
public class RentalApplication {

    public static void main(String[] args) {
        SpringApplication.run(RentalApplication.class, args);
    }

    @Bean
    static ApplicationRunner safetyCheck(Environment environment) {
        return args -> {
            boolean production = environment.matchesProfiles("prod");
            boolean demoData = environment.getProperty("rental.demo-data", Boolean.class, false);
            if (production && demoData) {
                throw new IllegalStateException("rental.demo-data must be off in production");
            }
        };
    }
}
```

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Where does this bean come from? | Auto-configuration |
| Which dependency do I need? | Starters |
| Why does my setting not apply? | application.yml and profiles |
| Is the service healthy? | Actuator |

## TEXT Level 4: Architect
With many services, uniformity is worth more than the best solution in each individual case. Common starters of your own for logging, security and metrics, a template for new services and a common parent for versions save each team weeks.

Be careful with the extent. A common starter that does everything forces all teams to update together. Several small ones with a clear purpose are better.

Set the rhythm of upgrades. A minor version appears about every six months. Whoever goes along each time reads two pages of notes.

## TEXT A design decision
30 services are on Spring Boot 3.5, whose free support ended in June 2026. Option one: buy extended support. Option two: go to version 4 all at once. Option three: first bring all to the latest 3.5 without outdated calls, then change over service by service.

The team chooses option three with a small pilot service. Two problems in the own starter become visible there and are solved once instead of 30 times. For three services that will be switched off in a year, it buys option one.

## LIST Common mistakes
- Stating versions of libraries by hand. They no longer fit together. Leave it to the BOM.
- Main class in a subpackage. Beans are missing. Top package.
- Secrets in application.yml. In the repository for ever. Environment variables, secret store.
- Instructions for version 2 or 3. Wrong names. Look at the notes for the version.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does Spring Boot add to Spring? | Starters, auto-configuration, server, operation |
| Working | What is in @SpringBootApplication? | Three annotations |
| Advanced | Why do your own beans win? | Order, conditions |
| Architect | How do you keep 30 services up to date? | Own starters, small steps, pilot |

## LIST Remember
- Sensible defaults, deviations written down.
- The BOM determines the versions.
- Your own beans have priority.
- One JAR for all environments.
- Upgrade in small steps.

# Subtopic: Spring Boot basics › Auto-configuration

# Lesson

## TEXT Big picture
You add a database library, and suddenly there is a connection pool, a transaction manager and a JdbcClient. Nobody wrote a line for it. This is auto-configuration: Spring Boot brings hundreds of prepared configurations, each with conditions such as "only if this class exists" and "only if the user has not defined it". It looks like magic, but it is ordinary Java code that you can read. The most important skill is finding out why something has been configured or not.

## TEXT Level 1: Basics
Think of a hotel room that prepares itself. If you travel with a child, there is a cot. If you come by car, a parking space is reserved. If you bring your own pillow, the house leaves its own in the cupboard.

For each service there is a rule: only if. And your own things always have priority. Our example: as soon as the PostgreSQL driver and an address are there, the connection pool arises.

## TABLE Key terms
| Condition | Meaning | Example |
| @ConditionalOnClass | Library is present | HikariDataSource |
| @ConditionalOnMissingBean | You have not defined one | DataSource |
| @ConditionalOnBean | Another bean exists | JdbcClient needs a DataSource |
| @ConditionalOnProperty | Setting has a value | spring.jmx.enabled |
| @AutoConfiguration | Marks such a configuration | With before and after |
| Condition report | List of all decisions | --debug |

## CODE First example
A small auto-configuration: the default clock only exists if you do not supply your own.
```java
@AutoConfiguration
class ClockAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    Clock clock() {
        return Clock.systemUTC();
    }
}

@Configuration
class MyConfiguration {
    @Bean
    Clock myClock() {
        return Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
    }
}

for (Class<?>[] own : new Class<?>[][] {{}, {MyConfiguration.class}}) {
    new org.springframework.boot.test.context.runner.ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ClockAutoConfiguration.class))
            .withUserConfiguration(own)
            .run(context -> System.out.println(
                    context.getBean(Clock.class).instant().equals(Instant.EPOCH)));
}
// false: the default, then true: your own
```

## STEPS Level 2: Working knowledge
Changing or examining something:
1. First try a setting. Most defaults can be adjusted in application.yml.
2. Then look for a customizer, for example a RestClientCustomizer. It changes the default without replacing it.
3. Only then define your own bean. It replaces the default completely, along with the settings that belong to it.
4. To switch something off: exclude in @SpringBootApplication, or spring.autoconfigure.exclude.

Finding out why:
5. Start with --debug. The report shows positive matches, negative matches and the reason.
6. Or open /actuator/conditions, if it is enabled and protected.
7. In the development environment, look for the class ...AutoConfiguration and read its conditions.

## DIAGRAM Decision about a bean
List of auto-configurations -> Class present? : for each
Class present? -> Skipped : no
Class present? -> Setting allows it? : yes
Setting allows it? -> Skipped : no
Setting allows it? -> Own bean exists? : yes
Own bean exists? -> Skipped : yes, yours wins
Own bean exists? -> Default is created : no

## TEXT Level 3: Advanced
Where does the list come from? Each library contains the file META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports with class names. Up to version 2.6, this was spring.factories; entries there are no longer read since version 3.

The classes are deliberately outside your component scan. They are read after your own configuration. This makes @ConditionalOnMissingBean reliable. Among themselves, the order is set with @AutoConfiguration(after = ...).

How can a class refer to another that may not exist? The condition is read from the bytecode, without loading the class. This works at the class level. At @Bean methods it is dangerous, since the return type would be loaded beforehand; so one puts them into a nested class with a condition of its own.

A common surprise: you define a bean of the type DataSource for a second database. The default for the first one holds back, and the settings spring.datasource no longer take effect. With several of the same kind, you must define all yourself, or mark yours with defaultCandidate = false, possible since Spring 6.2.

The same applies to ObjectMapper or JsonMapper: whoever defines their own loses all adjustments of Spring Boot. A customizer is nearly always better.

Test your own auto-configurations with ApplicationContextRunner, as in the example above: a small context in milliseconds, with chosen settings and without certain classes by FilteredClassLoader.

## CODE Production example
An auto-configuration for a company library that measures slow calls. It can be switched off, its limit can be set, and it gives way to an own implementation. So the library offers something without forcing anybody.
```java
interface SlowCallLog {
    void report(String name, Duration took);
}

@ConfigurationProperties("company.slow-calls")
record SlowCallSettings(@DefaultValue("true") boolean enabled,
                        @DefaultValue("500ms") Duration limit) {}

@AutoConfiguration
@EnableConfigurationProperties(SlowCallSettings.class)
@ConditionalOnBooleanProperty(name = "company.slow-calls.enabled", matchIfMissing = true)
class SlowCallAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    SlowCallLog slowCallLog(SlowCallSettings settings) {
        return (name, took) -> {
            if (took.compareTo(settings.limit()) > 0) {
                System.getLogger("slow").log(System.Logger.Level.WARNING,
                        name + " took " + took.toMillis() + " ms");
            }
        };
    }
}
```

## TABLE This or that
| Way | Effect | Risk |
| Setting | Changes a value of the default | Small |
| Customizer | Adds to the default | Small |
| Own bean | Replaces the default | Settings no longer apply |
| Exclude | Removes everything of it | Other things may be missing |
| Choose when | In this order | From the top to the bottom |

## TEXT Level 4: Architect
Auto-configuration is a means of setting standards without rules on paper. A company starter with sensible defaults is used voluntarily, because it saves work. A rule in the wiki is not.

But each default is also a decision that nobody has consciously made. For important things, such as pool sizes, time limits and security, write the value explicitly into the settings, even if it is the same as the default. Then it does not change unnoticed with an upgrade.

Check after each upgrade which beans were added or have disappeared. A comparison of the condition reports shows it.

## TEXT A design decision
All services should log requests in the same way. Option one: instructions in the wiki. Option two: a common library with @ComponentScan. Option three: a starter of the company's own with auto-configuration.

The team chooses option three. Adding the dependency is enough, conditions prevent collisions, and each service can change individual things. Tests with ApplicationContextRunner cover the four cases: default, switched off, own bean, no web server. Option two would drag everything along and could not be adjusted.

## LIST Common mistakes
- Own JsonMapper for one setting. All defaults lost. Customizer.
- @ComponentScan on foreign packages. Bypasses the order. imports file.
- Excluding things to silence an error. The next one comes. Read the report.
- Second DataSource without a plan. The first disappears. Define both.
- Entry in spring.factories. Not read since version 3. imports file.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does auto-configuration do? | Beans by conditions, own ones win |
| Working | How do you see what was configured? | --debug, conditions endpoint |
| Advanced | Why is @ConditionalOnMissingBean reliable there? | Read after your own beans |
| Architect | How do you set standards for 30 services? | Own starter, can be adjusted, tested |

## LIST Remember
- It is ordinary code with conditions.
- Your own bean wins, and replaces everything.
- Setting, customizer, bean: in this order.
- The report says why.
- Write important values down explicitly.

# Questions

## THEORY MEDIUM
You define your own `DataSource` bean, and now the settings under `spring.datasource.hikari` no longer have any effect. Why?
ANSWER: The auto-configuration of the pool has the condition `@ConditionalOnMissingBean(DataSource.class)`. As soon as there is a bean of my own, it holds back completely, and with it disappears the code that transfers the settings to the pool. My own bean must therefore bind them itself, for example with `DataSourceProperties` and `@ConfigurationProperties` on the `@Bean` method. If I only wanted to change values, I should delete my bean and use the settings.
WHY: The same pattern applies to `JsonMapper`, `SecurityFilterChain` and many others. The first question is always: is there a setting or a customizer for it?

## THEORY HARD
How does Spring Boot find the auto-configurations, and why must they not lie in a package that is covered by the component scan?
ANSWER: Each library lists its classes in the file `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`. `@EnableAutoConfiguration` reads all these files, removes excluded ones, sorts by `before` and `after`, and checks the conditions. This takes place after the own configuration has been read, so `@ConditionalOnMissingBean` sees all beans of the application. If the scan finds the class, it is read together with the own beans, in an arbitrary order; then the default may be created first and collide with the own bean.
WHY: This is why a company library should have a different root package from the applications. The error otherwise only shows for those who want to define their own bean.

## MULTIPLE_CHOICE MEDIUM
You want to know why a certain auto-configuration did not take effect. What is the quickest way?
OPTIONS:
(*) Start with `--debug` and read the negative matches in the report
( ) Set `logging.level.root=ERROR` and look for the class name
( ) Add the class to `exclude` and compare the behaviour afterwards
( ) Copy the class into your own project and set a breakpoint
ANSWER: The report lists for each auto-configuration which condition was met or not met, for example "did not find required class".
WHY: The same information is available at runtime at `/actuator/conditions`. It reveals much about the application and must be protected.

## MULTIPLE_CHOICE HARD
A company library for Spring Boot 4 registers its auto-configuration in `META-INF/spring.factories` only. What happens?
OPTIONS:
( ) It works, but a warning is logged at the start
( ) The start fails with a message about the old format
(*) It is ignored, without any message about it
( ) It works only if the class has `@Configuration`
ANSWER: Since version 3.0, auto-configurations are only read from the `.imports` file. The old entry is simply no longer looked at.
WHY: Other entries in `spring.factories`, such as listeners, are still read, so the file itself is not wrong. A test with a real application that uses the library would have noticed it.

## CODE_OUTPUT HARD
What does this program print?
```java
import java.util.List;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.condition.*;
import org.springframework.boot.test.context.runner.*;
import org.springframework.context.annotation.*;

public class Main {
    static class Auto {
        @Bean @ConditionalOnMissingBean @ConditionalOnProperty("size")
        String sized() { return "A"; }
        @Bean @ConditionalOnMissingBean
        String simple() { return "B"; }
    }

    static class Own { @Bean String mine() { return "C"; } }

    public static void main(String[] args) {
        var a = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(Auto.class));
        var b = a.withPropertyValues("size=5");
        for (var r : List.of(a, b, b.withUserConfiguration(Own.class)))
            r.run(c -> System.out.println(c.getBeansOfType(String.class)));
    }
}
```
ANSWER: It prints `{simple=B}`, `{sized=A}` and `{mine=C}`. Without the setting, the first method does not apply. With it, `sized` exists, and `simple` holds back. If there is a bean of the user, both hold back.
WHY: Within a class, the methods are processed in the order in which they are written, so the more special one stands first. This is how Spring Boot offers a choice of several defaults.

## CODING MEDIUM
Write an auto-configuration that provides an `IdGenerator` with a prefix from the setting `company.ids.prefix`. Without the setting, it should not take effect at all; with an own `IdGenerator`, it should give way.
ANSWER: `@ConditionalOnProperty` for the setting and `@ConditionalOnMissingBean` for giving way. The class is entered in the `.imports` file of the library. `ConfigurationProperties` as a record binds the value.
WHY: A counter in memory begins at one again after each restart and is separate in each instance, so it is only suitable as an example; here a random UUID is used. If the setting should be checked, `@Validated` with `@NotBlank` can be added.
EXAMPLE:
```java
interface IdGenerator {
    String next();
}

@ConfigurationProperties("company.ids")
record IdSettings(String prefix) {}

@AutoConfiguration
@ConditionalOnProperty("company.ids.prefix")
@EnableConfigurationProperties(IdSettings.class)
class IdAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    IdGenerator idGenerator(IdSettings settings) {
        return () -> settings.prefix() + "-" + UUID.randomUUID();
    }
}
```

## SCENARIO HARD
After an upgrade to Spring Boot 4, a service starts without an error, but the database migrations of Flyway no longer run. The library `flyway-core` is still in the build. How do you find the cause, and how do you prevent something like this?
ANSWER: No error, but something is missing: this points to an auto-configuration that no longer takes effect. I start with `--debug` and look for "Flyway" in the report. It does not appear at all, not even among the negative matches. So the class is not on the classpath. In version 4, the large auto-configuration library was divided; the part for Flyway is in its own module, which comes with `spring-boot-starter-flyway`. The library alone is no longer enough. I replace the dependency by the starter. Before delivering, I check which migrations are missing in which environment. For prevention: a test that starts the application with an empty database and checks a table; compare the condition reports before and after an upgrade; and read the migration guide, in which this is described. I look for further cases of the same kind, that is, libraries included without a starter.
WHY: Silent changes are the most dangerous ones in an upgrade. A failing start would have been noticed immediately, a missing migration only at the first query for the new column.

# Subtopic: Spring Boot basics › Starters

# Lesson

## TEXT Big picture
A starter is a dependency that brings others. Whoever wants to write a web service needs perhaps twenty libraries in versions that fit together. With spring-boot-starter-webmvc, it is one line. The starter itself contains practically no code, it is a shopping list. Behind it stands a second, even more important list: the BOM, in which Spring Boot determines tested versions for several hundred libraries. Together, both solve a problem that used to cost days with every upgrade.

## TEXT Level 1: Basics
Think of a camping set. Instead of buying tent, pegs, ropes and mat singly and finding out in the evening that the pegs do not fit, you take the set. Everything has been tried out together.

The BOM is the catalogue of the manufacturer: which version of each part belongs to this year's set. You can still exchange a part, but then the responsibility is yours. Our example: a web service with a database and security.

## TABLE Key terms
| Term | Meaning | Small example |
| Starter | Dependency that brings others | spring-boot-starter-data-jpa |
| BOM | List of versions | spring-boot-dependencies |
| Parent | BOM plus build settings | spring-boot-starter-parent |
| Transitive dependency | Comes along with another | Jackson through webmvc |
| Exclusion | Leave out a part | Other web server |
| Test starter | Matching tools for tests | spring-boot-starter-webmvc-test |

## CODE First example
A typical build file for Spring Boot 4. No versions for individual libraries: the parent knows them.
```xml
<parent>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-parent</artifactId>
  <version>4.2.1</version>
</parent>

<dependencies>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc</artifactId>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
  </dependency>
  <dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc-test</artifactId>
    <scope>test</scope>
  </dependency>
</dependencies>
```

## STEPS Level 2: Working knowledge
Working with starters:
1. Choose by task: webmvc for web, data-jpa for JPA, security, validation, actuator, kafka.
2. State no version for libraries that the BOM knows.
3. Drivers for databases come additionally, with scope runtime.
4. See what comes along: mvn dependency:tree.
5. Remove what you do not need. Each starter costs start time and is another thing to keep up to date.
6. To raise a single version, for example because of a security hole: set the property of the parent, such as postgresql.version.
7. If your company has a parent of its own: import the BOM under dependencyManagement with scope import.
8. In version 4, note the new names: webmvc instead of web, aspectj instead of aop.

## DIAGRAM What one starter brings
Your build file -> starter-webmvc : one line
starter-webmvc -> starter-tomcat : web server
starter-webmvc -> starter-jackson : JSON
starter-webmvc -> spring-boot-webmvc : auto-configuration
starter-webmvc -> spring-boot-starter : core, logging
BOM -> starter-tomcat : version
BOM -> starter-jackson : version

## TEXT Level 3: Advanced
Starter and auto-configuration are two things. The starter brings libraries onto the classpath, the auto-configuration reacts to them. In version 4, both are divided up per technology: the starter brings the module with the matching auto-configuration along. This is why a library alone is often no longer enough.

Which version wins with conflicts? In Maven, the entry in dependencyManagement, that is, the BOM. Without it, the one nearest to your project in the tree. In Gradle, normally the highest, and with the Spring plugin the BOM. This explains why the same dependencies can give different results in the two tools.

If you import the BOM instead of using the parent, properties such as postgresql.version have no effect. Then you need an entry of your own before the import.

Exchanging the web server: exclude the Tomcat starter and add Jetty. Undertow has no longer been supported since version 4, since it did not yet offer the required version of the servlet interface.

Own starters: by convention, the name does not begin with spring-boot but ends in it: company-spring-boot-starter. The code with the auto-configuration belongs in a module of its own, and the starter only refers to it.

Starters named classic, new in version 4, bring back the old wide range during an upgrade. They are a bridge and not a destination.

For security: each library that is included can have holes, even if you do not use it. A software bill of materials (SBOM) lists them; Spring Boot can create it with the CycloneDX plugin and show it in the Actuator.

## CODE Production example
Checking in a test that forbidden or duplicate things have not come in through a dependency. It is better than a remark in the wiki: if somebody adds a library that brings a second logging system or the old JSON library, the build turns red.
```java
final class ClasspathRules {
    private ClasspathRules() {}

    /** Classes that must not be there, each with the reason. */
    static List<String> violations(Map<String, String> forbidden, ClassLoader loader) {
        List<String> found = new ArrayList<>();
        forbidden.forEach((className, reason) -> {
            if (exists(className, loader)) {
                found.add(className + ": " + reason);
            }
        });
        Collections.sort(found);
        return found;
    }

    private static boolean exists(String className, ClassLoader loader) {
        try {
            Class.forName(className, false, loader);        // false: do not initialise it
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
```

## TABLE This or that
| Aspect | Parent | Import the BOM |
| Versions | Yes | Yes |
| Settings for plugins | Yes | No |
| Change a version by a property | Yes | No |
| Own parent possible | No, only one | Yes |
| Choose when | Single project | Company parent exists |

## TEXT Level 4: Architect
Dependencies are a long-term decision. Each has to be updated for as long as the service lives. Before adding one, ask: how much of it do we use, who maintains it, what would it cost to write it ourselves?

A common BOM for the company, based on that of Spring Boot, keeps 30 services at the same state and makes security updates a matter of one line.

Automate updates with Renovate or Dependabot. But they are only useful if the tests are good enough for small updates to be merged without a manual check.

## TEXT A design decision
Each service should have logging in JSON, metrics and tracing. Option one: a template that is copied. Option two: one large company starter. Option three: three small starters and a common BOM.

The team chooses option three. The template would be out of date after a year in every copy. The large starter forces a batch job without a web server to bring security and web along. With three small ones, each takes what it needs, and the BOM ensures the versions.

## LIST Common mistakes
- Version stated although the BOM knows it. Does not go along with upgrades. Leave it out.
- Starter added "just in case". Unwanted beans, longer start. Remove it.
- Library without a starter in version 4. No auto-configuration. Take the starter.
- Mixing old and new names during the upgrade. Double entries. Read the migration guide.
- Never looking at the tree. Holes unnoticed. Check automatically.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is in a starter? | Only dependencies |
| Working | Where do the versions come from? | BOM, parent |
| Advanced | Which version wins in Maven? | dependencyManagement, then the nearest |
| Architect | How do you keep many services up to date? | Own BOM, automatic updates, tests |

## LIST Remember
- A starter is a shopping list.
- The BOM determines the versions.
- No versions by hand.
- In version 4: take the starter, not only the library.
- Fewer dependencies, less work.

# Questions

## THEORY MEDIUM
What is the difference between `spring-boot-starter-parent` and importing `spring-boot-dependencies` as a BOM?
ANSWER: Both determine the versions of the libraries. The parent brings more: settings for the compiler, such as `-parameters`, prepared plugins, the filtering of resources, and the possibility of changing a version by a property such as `jackson.version`. Maven only permits one parent. If the company has its own, one imports the BOM in `dependencyManagement` with `<type>pom</type>` and `<scope>import</scope>`. Then the settings for plugins must be made by oneself, and other versions need an entry of their own before the import.
WHY: A typical error after changing to the import: names of parameters are missing at runtime, because `-parameters` is no longer set, and `@PathVariable` without a name fails.

## THEORY HARD
How does Maven decide which version of a library is used if two dependencies demand different ones?
ANSWER: First, an entry in `dependencyManagement` counts, thus also an imported BOM or the parent: it determines the version, no matter what the others demand. If there is none, the nearest wins: the version with the shortest path from my project. With equal length, the one named first in the file. It is not automatically the newest. If the older one is chosen, `NoSuchMethodError` can appear at runtime. `mvn dependency:tree -Dverbose` shows what was left out.
WHY: Gradle decides differently: without further rules, it takes the highest version. Whoever changes the build tool should therefore compare the resulting lists.

## MULTIPLE_CHOICE MEDIUM
A security hole is reported in the PostgreSQL driver. The project uses `spring-boot-starter-parent`. What is the smallest right change until the next Boot version?
OPTIONS:
( ) Exclude the driver from all starters and copy the JAR into the project
(*) Set the property `postgresql.version` to the corrected version
( ) Add the new version to every module that uses the driver
( ) Set `spring.datasource.driver-version` in `application.yml`
ANSWER: The parent takes the version from this property. One line changes it for the entire project.
WHY: The line should have a comment and be removed at the next upgrade. Otherwise, it will later hold the driver at an old version, exactly the opposite of what was intended.

## MULTIPLE_CHOICE HARD
What does a project on Spring Boot 4 get if it contains only `org.flywaydb:flyway-core`, but not the starter?
OPTIONS:
( ) Migrations as before, because the class is on the classpath
( ) An error at the start that names the missing starter
( ) Migrations, but only for databases in memory
(*) The library, but no auto-configuration for it
ANSWER: Since version 4, the auto-configurations are divided into modules. The one for Flyway comes with `spring-boot-starter-flyway`.
WHY: Up to version 3, one large library contained the configurations for everything, and the presence of the class was enough. This is a typical trap when upgrading, because no error message appears.

## CODE_OUTPUT MEDIUM
The project has `spring-boot-starter-webmvc` with version 4 and nothing else. What does this program print?
```java
import java.util.List;

public class Main {
    static String has(String name) {
        try {
            Class.forName(name, false, Main.class.getClassLoader());
            return "yes";
        } catch (ClassNotFoundException e) {
            return "no";
        }
    }

    public static void main(String[] args) {
        for (String name : List.of(
                "org.springframework.web.servlet.DispatcherServlet",
                "org.apache.catalina.startup.Tomcat",
                "tools.jackson.databind.json.JsonMapper",
                "com.fasterxml.jackson.databind.ObjectMapper",
                "reactor.netty.http.server.HttpServer")) {
            System.out.println(name.substring(name.lastIndexOf('.') + 1) + " " + has(name));
        }
    }
}
```
ANSWER: It prints `DispatcherServlet yes`, `Tomcat yes`, `JsonMapper yes`, `ObjectMapper no` and `HttpServer no`. The starter brings Spring MVC, Tomcat and Jackson 3. Jackson 3 has a new package, `tools.jackson`; the old one is only present if another library brings Jackson 2 along. Netty belongs to the reactive starter.
WHY: Both versions of Jackson can be on the classpath at the same time because of the different packages. Then it may happen that a module is registered with the wrong one, without an error message.

## CODING MEDIUM
Write the structure for a company starter that offers the auto-configuration `AuditAutoConfiguration`: which modules, which files, and the content of the file through which Spring Boot finds it?
ANSWER: Two modules: `company-audit-autoconfigure` with the code, and `company-audit-spring-boot-starter`, which only refers to it and to the required libraries. In the first lies the file with the full class name. Libraries that only some users have are `optional` there.
WHY: With a small starter, both can be one module. The name does not begin with `spring-boot`, because this is reserved for the project itself. In addition, `spring-boot-configuration-processor` creates the description of the settings, so that the development environment can suggest them.
EXAMPLE:
```text
company-audit-autoconfigure/
  src/main/java/com/company/audit/AuditAutoConfiguration.java
  src/main/java/com/company/audit/AuditSettings.java
  src/main/resources/META-INF/spring/
      org.springframework.boot.autoconfigure.AutoConfiguration.imports

company-audit-spring-boot-starter/
  pom.xml            depends on company-audit-autoconfigure

Content of AutoConfiguration.imports:
com.company.audit.AuditAutoConfiguration
```

## SCENARIO MEDIUM
A service is an ordinary nightly job without a web interface. Its JAR has 95 MB, it needs 14 seconds to start, and the security report shows 40 holes in libraries. In the build file, you find 11 starters. What do you do?
ANSWER: I ask for each starter: which class of ours uses it? `mvn dependency:analyze` gives hints, but with starters it is not reliable, so I remove them one at a time and run the tests. Candidates are `webmvc`, `security`, `thymeleaf`, `websocket` and `data-redis`, if only the database and email are needed. For a job without the web, `spring-boot-starter` with `jdbc` and `mail` is enough; for the health check of the platform, a job usually needs no web server either, since its exit code counts. After that, I bring the Boot version up to date, which normally closes most of the remaining holes. I sort the rest: does it concern a part that we use? Finally I measure the size, start time and the number of holes, and set up automatic updates. In the review, a new starter should have to be justified in future.
WHY: The safest library is the one that is not there. Clearing up often solves three problems at once: size, start time and security.

# Subtopic: Spring Boot basics › application.yml and profiles

# Lesson

## TEXT Big picture
The same program should run on your computer, in the test and in production, with different addresses, passwords and limits. So these values do not belong in the code. Spring Boot collects settings from many sources, from a file up to an environment variable, and lays them over each other by fixed rules. Profiles group settings and beans under a name such as prod. The most frequent question in daily work is: why does my value not apply? The answer lies in the order.

## TEXT Level 1: Basics
Think of transparent sheets on top of each other. At the bottom lies the sheet with the defaults. On top of it comes the one for the environment, above it a small one with changes for today. You look from above: what is on the uppermost sheet is visible.

application.yml is the lowest sheet, application-prod.yml lies above it, environment variables above that, and arguments on the command line are at the very top. Our example: the price per minute and the address of the database.

## TABLE Key terms
| Term | Meaning | Small example |
| application.yml | Default settings | In the JAR |
| Profile | Named environment | application-prod.yml |
| Relaxed binding | Different spellings fit | RENTAL_MAXBIKES |
| Placeholder | Refer to another value | ${DB_HOST:localhost} |
| @ConfigurationProperties | Settings as a type | RentalSettings |
| Config tree | One file per value | Secrets in Kubernetes |

## CODE First example
Two sources, one wins. The record receives the values with the right types and defaults.
```java
@ConfigurationProperties("rental")
record RentalSettings(@DefaultValue("5") int maxBikes, @DefaultValue("30m") Duration hold) {}

@EnableConfigurationProperties(RentalSettings.class)
class SettingsConfiguration {}

var application = new SpringApplication(SettingsConfiguration.class);
application.setWebApplicationType(WebApplicationType.NONE);
application.setDefaultProperties(Map.of("rental.max-bikes", "10"));     // lowest sheet

try (var context = application.run("--rental.max-bikes=3")) {           // topmost sheet
    var settings = context.getBean(RentalSettings.class);
    System.out.println(settings.maxBikes() + " " + settings.hold().toMinutes());   // 3 30
}
```

## STEPS Level 2: Working knowledge
The order, from weak to strong (shortened):
1. application.yml in the JAR.
2. application-prod.yml in the JAR, if prod is active.
3. The same two files next to the JAR or in the folder config.
4. Environment variables.
5. System properties, -Drental.max-bikes=3.
6. Arguments, --rental.max-bikes=3.

Good habits:
7. Common values in application.yml, only differences in the profile files.
8. Activate profiles from outside: SPRING_PROFILES_ACTIVE=prod.
9. Settings of your own as a @ConfigurationProperties record with checks, not @Value scattered over the code.
10. No secrets in the files. Only a placeholder without a default: ${DB_PASSWORD}. If it is missing, the start fails.

## DIAGRAM Which value applies
Command line -> Value of the setting : strongest
System properties -> Value of the setting : if not above
Environment variables -> Value of the setting : if not above
application-prod.yml -> Value of the setting : if prod
application.yml -> Value of the setting : default
Value of the setting -> RentalSettings : converted, checked

## TEXT Level 3: Advanced
Relaxed binding: rental.max-bikes in the file corresponds to RENTAL_MAXBIKES as an environment variable. Dots become underscores, hyphens disappear, everything in capitals. Lists get numbers: RENTAL_CITIES_0. In @Value, always write the form with small letters and hyphens, otherwise this does not work.

Lists are replaced and not merged. If application.yml has three entries and the profile one, one remains. Maps are merged.

Profile files outside the JAR lie above those inside. But even a normal application.yml outside beats application-prod.yml inside. This surprises many.

With several active profiles, the last one named wins. Profile groups combine several under one name: spring.profiles.group.prod: db-prod, metrics.

spring.profiles.active may not stand in a profile-specific file. In a file with several documents, spring.config.activate.on-profile says for whom a part applies.

spring.config.import includes further sources: files, a config tree with secrets from Kubernetes (configtree:/etc/secrets/), or a config server. What is imported lies above the file that imports it.

@Value has weaknesses: no checks, no overview, errors only for the bean concerned. A record is unchangeable, is bound by its constructor and can be checked with @Validated.

YAML traps: no is read as false in some contexts, 010 can become the number 8, and a version 1.10 becomes 1.1. Put such values in quotation marks.

Where does a value come from? /actuator/env shows all sources with the winner. The values are masked by default.

## CODE Production example
Settings as a checked type. The application does not start if a value is missing or senseless, and the message names it. The rule between two fields stands in the constructor. This is better than ten @Value annotations, which would only fail when they are used.
```java
@Validated
@ConfigurationProperties("payment")
record PaymentSettings(
        @NotNull java.net.URI url,
        @NotBlank String apiKey,
        @DefaultValue("1s") Duration connectTimeout,
        @DefaultValue("5s") Duration readTimeout,
        @DefaultValue("3") @Min(1) @Max(10) int attempts) {

    PaymentSettings {
        if (connectTimeout.compareTo(readTimeout) > 0) {
            throw new IllegalArgumentException("payment.connect-timeout must not exceed read-timeout");
        }
    }

    @Override
    public String toString() {                  // the key must never get into a log
        return "PaymentSettings[url=" + url + ", attempts=" + attempts + "]";
    }
}
```

## TABLE This or that
| Aspect | @Value | @ConfigurationProperties | Environment |
| Several belonging together | Scattered | One type | By hand |
| Checking at the start | No | Yes, with @Validated | No |
| Suggestions when typing | No | Yes | No |
| Relaxed binding | Restricted | Yes | Partly |
| Choose when | A single value | Default | Frameworks |

## TEXT Level 4: Architect
Build once, run everywhere: the same artefact goes through all environments, only the settings change. If each environment has its own build, production runs something nobody has tested.

Distinguish three kinds. Fixed values of the program, such as limits, belong in the file in the repository. Values of the environment, such as addresses, come from the platform. Values that change during operation, such as switches for features, belong in a service of their own.

Do not let profiles grow. prod, test and local are enough. Combinations such as prod-eu-kafka-new cannot be tested by anyone. Take settings with a meaning instead.

## TEXT A design decision
Secrets have been in application-prod.yml, encrypted. Option one: leave it. Option two: environment variables from the platform. Option three: files from a secret store, included as a config tree.

The team chooses option three. Environment variables appear in crash reports and are inherited by child processes; files have rights, and can be replaced without touching the deployment. In local development, simple environment variables remain sufficient. The encrypted values are not only deleted but replaced by new ones, because they remain in the history of the repository.

## LIST Common mistakes
- Secrets in the repository. Visible for ever. Placeholder and secret store, replace the old ones.
- Default for a missing password, ${DB_PASSWORD:admin}. Runs with the wrong one. No default.
- Copying everything into every profile file. They drift apart. Only differences.
- Extending a list in the profile. It is replaced. State it completely, or use a map.
- @Profile("!prod") for safety. If the profile is missing, the test variant runs. Explicit setting.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What are profiles for? | Differences per environment |
| Working | Which source wins? | Arguments, environment, files |
| Advanced | How does RENTAL_MAXBIKES become a setting? | Relaxed binding |
| Architect | Where do secrets belong? | Secret store, never in the repository |

## LIST Remember
- The topmost sheet is visible.
- Outside beats inside.
- Settings as a checked record.
- Secrets without a default value.
- One artefact for all environments.
- Lists are replaced.

# Questions

## THEORY MEDIUM
Why is `@ConfigurationProperties` with a record usually better than several `@Value` annotations?
ANSWER: All settings on a subject are in one type with names, types and defaults, so one sees at a glance what can be set. With `@Validated`, they are checked at the start, and the message names the wrong value. Units such as `5s` or `10MB` are converted to `Duration` and `DataSize`. In tests, I create the object with `new`. Environment variables fit in every spelling. With `@Value("${payment.timeout}")`, the names are scattered as text over many classes, typing errors are only noticed when this bean is created, and nobody knows which settings exist.
WHY: `@Value` is acceptable for a single value in a single place. As soon as a second one on the same subject is added, the record is worthwhile.

## MULTIPLE_CHOICE HARD
`application.yml` in the JAR contains `limit: 1`, `application-prod.yml` in the JAR `limit: 2`, and an `application.yml` next to the JAR `limit: 3`. The profile `prod` is active. Which value applies?
OPTIONS:
( ) 1, because the file in the JAR is read first
( ) 2, because profile files always beat normal ones
(*) 3, because files outside the JAR beat those inside
( ) None, because the start fails with contradictory values
ANSWER: Spring Boot first compares the location, inside or outside, and then profile or not. The order is: inside normal, inside profile, outside normal, outside profile.
WHY: This is often the explanation for "my production setting is ignored": somewhere next to the JAR lies a forgotten file. `/actuator/env` shows from which source a value comes.

## CODE_OUTPUT HARD
What does this program print?
```java
import java.time.Duration;
import java.util.*;
import org.springframework.boot.context.properties.bind.*;
import org.springframework.boot.context.properties.source.*;

public class Main {
    record Shop(@DefaultValue("x") String name, int max, Duration hold, List<String> cities) {}

    public static void main(String[] args) {
        var strong = new MapConfigurationPropertySource(Map.of("shop.max", "7", "shop.cities[0]", "Bonn"));
        var weak = new MapConfigurationPropertySource(Map.of("shop.max", "1", "shop.hold", "90s",
                "shop.cities[0]", "Ulm", "shop.cities[1]", "Kiel"));
        Shop shop = new Binder(strong, weak).bind("shop", Shop.class).get();
        System.out.println(shop.name() + " " + shop.max() + " " + shop.hold().toSeconds());
        System.out.println(shop.cities());
    }
}
```
ANSWER: It prints `x 7 90` and `[Bonn]`. The stronger source wins for each value; missing ones come from the weaker source or the default. `90s` becomes a `Duration`. The list, however, is taken completely from the strongest source that contains it.
WHY: The replaced list is the most frequent surprise with profiles. Whoever wants to be able to add something should use a map, which is merged by its keys.

## CODING MEDIUM
Write a record `UploadSettings` for `upload.max-size` (default 10 MB), `upload.types` (at least one allowed type) and `upload.folder` (required). Invalid values should prevent the start.
ANSWER: `@Validated` switches on the check, the annotations stand at the components. `DataSize` understands `10MB`. The list is copied, so that nobody can change it.
WHY: `@NotEmpty` also covers the missing list. Whether the folder exists is not a question of the setting itself but of the environment, and belongs in the component that uses it. The record must be activated with `@ConfigurationPropertiesScan` or `@EnableConfigurationProperties`.
EXAMPLE:
```java
@Validated
@ConfigurationProperties("upload")
record UploadSettings(
        @DefaultValue("10MB") org.springframework.util.unit.DataSize maxSize,
        @NotEmpty List<@NotBlank String> types,
        @NotNull Path folder) {

    UploadSettings {
        types = types == null ? null : List.copyOf(types);      // null is reported by @NotEmpty
    }

    boolean accepts(String contentType, long bytes) {
        return types.contains(contentType) && bytes <= maxSize.toBytes();
    }
}
```

## SCENARIO HARD
In a repository, you find `application-prod.yml` with the password of the production database. It has been there for eight months, and the repository can be read by 60 people. What do you do, and in what order?
ANSWER: The password must be regarded as known. First, I inform the security team and have a new one set; deleting the line helps nothing, since it remains in the history and in all copies. So that changing it does not cause a failure, I first create a second user with a new password, switch the service over and then block the old one. The new one goes into the secret store of the platform, and the file contains only `${DB_PASSWORD}`, without a default. Then I check in the logs of the database whether the old user was used from unusual addresses. I look for further secrets, with a tool such as gitleaks over the entire history. For the future: a scan in the pipeline and before each commit, and a short explanation for the team. I do not look for a guilty person; apparently there was no simple right way. Whether the history should be cleaned is decided afterwards. It is laborious and does not replace changing the password.
WHY: The order counts: first make it worthless, then clear up. Many begin with deleting and thereby draw attention to a password that is still valid.

# Subtopic: Spring Boot basics › Actuator

# Lesson

## TEXT Big picture
A service runs in production, and somebody asks: is it healthy? How many requests per second? Which version is it? Why is it slow? Without preparation, nobody can answer. The Actuator gives a service an interface for operation: health, metrics, settings, log levels, thread dumps. One dependency is enough. It is, however, a view into the inside. What helps you also helps an attacker. So the second half of the subject is security.

## TEXT Level 1: Basics
Think of the dashboard of a car. The driver sees speed, fuel and warning lights. For the garage, there is a socket behind a cover that shows much more.

The warning lights are /actuator/health, and the platform looks at them every few seconds. The socket is all the rest, and the cover should stay closed for passers-by. Our example: Kubernetes decides by the health whether the rental service receives requests.

## TABLE Key terms
| Endpoint | Shows | Exposed by default |
| health | Is the service all right? | Yes |
| info | Version, commit | No |
| metrics, prometheus | Figures | No |
| loggers | Read and change log levels | No |
| env, configprops | Settings, masked | No |
| threaddump | What all threads are doing | No |
| heapdump, shutdown | Memory image, stop | No, access also closed |

## CODE First example
A health check of your own. The class name determines the name: chargingPartner in the answer.
```java
@Component
class ChargingPartnerHealthIndicator implements HealthIndicator {
    private final Supplier<Integer> openAlarms;

    ChargingPartnerHealthIndicator(Supplier<Integer> openAlarms) {
        this.openAlarms = openAlarms;
    }

    @Override
    public Health health() {
        int alarms = openAlarms.get();
        return (alarms < 10 ? Health.up() : Health.down()).withDetail("openAlarms", alarms).build();
    }
}

System.out.println(new ChargingPartnerHealthIndicator(() -> 2).health().getStatus());     // UP
System.out.println(new ChargingPartnerHealthIndicator(() -> 12).health());
// DOWN {openAlarms=12}
```

## STEPS Level 2: Working knowledge
Setting it up:
1. Add spring-boot-starter-actuator.
2. Only health is accessible over HTTP. Expose others by name: management.endpoints.web.exposure.include=health,info,prometheus. Never the asterisk in production.
3. Put it on a separate port: management.server.port=9090. The load balancer does not forward it.
4. Protect it additionally with Spring Security.
5. Kubernetes: livenessProbe to /actuator/health/liveness, readinessProbe to /actuator/health/readiness.
6. Show the version: have the build create build-info and git.properties.
7. Have Prometheus fetch the metrics, build a dashboard and alarms.
8. Change log levels while running by POST to /actuator/loggers/com.shop, and back again afterwards.

## DIAGRAM Two doors into the service
Internet -> Port 8080 : only the application
Port 8080 -> Rental service : requests
Kubernetes -> Port 9090 : liveness, readiness
Prometheus -> Port 9090 : every 15 seconds
Operations team -> Port 9090 : loggers, threaddump
Port 9090 -> Rental service : Actuator

## TEXT Level 3: Advanced
Liveness and readiness are different questions. Liveness: is the process broken so that only a restart helps? Readiness: can it process requests at the moment? By default, both only look at the internal state, not at the database. That is deliberate. If the liveness check depended on the database, its failure would make Kubernetes restart all instances, and the problem would become larger. In Spring Boot 4, both are available by default; before that, they had to be switched on outside Kubernetes.

Should the database belong to readiness? If it fails, all instances would leave the load balancer at once, and users would see an error from the platform instead of a prepared answer. Often it is better to stay ready and answer with 503 in a controlled way.

The plain /actuator/health includes everything: database, disk, message broker. It is suited for people and dashboards but not for the liveness check.

A health check must be quick. Give it a time limit of its own, and do not call expensive foreign systems at each query.

Exposure and access are two settings. Exposure: is it reachable over HTTP? Access: is it allowed at all, none, read-only or unrestricted? heapdump and shutdown have none by default in version 4.

A heap dump contains passwords, tokens and customer data in plain text. An open heapdump endpoint has led to real break-ins.

The probes on a separate port have a weakness: they can be fine while the main port no longer answers. management.endpoint.health.probes.add-additional-paths=true additionally offers /livez and /readyz on the main port.

During an orderly stop, readiness changes to refusing first, then running requests are finished.

## CODE Production example
Taking an instance out of the load balancer in a controlled way while it processes a backlog, without restarting it. The state is reported by an event, and Spring Boot turns it into the answer for the readiness check. It is better than an indicator of your own that Kubernetes might misunderstand as a reason for a restart.
```java
@Component
class BacklogGuard {
    private final ApplicationEventPublisher events;
    private final int high;
    private final int low;
    private boolean refusing;

    @Autowired
    BacklogGuard(ApplicationEventPublisher events) {
        this(events, 5_000, 1_000);
    }

    BacklogGuard(ApplicationEventPublisher events, int high, int low) {
        this.events = events;
        this.high = high;
        this.low = low;
    }

    /** Two limits, so that the instance does not switch back and forth all the time. */
    synchronized void backlogIs(int waiting) {
        if (!refusing && waiting >= high) {
            refusing = true;
            org.springframework.boot.availability.AvailabilityChangeEvent.publish(events, this,
                    org.springframework.boot.availability.ReadinessState.REFUSING_TRAFFIC);
        } else if (refusing && waiting <= low) {
            refusing = false;
            org.springframework.boot.availability.AvailabilityChangeEvent.publish(events, this,
                    org.springframework.boot.availability.ReadinessState.ACCEPTING_TRAFFIC);
        }
    }
}
```

## TABLE This or that
| Question | Liveness | Readiness | Plain health |
| Asks | Is a restart needed? | Can it take requests? | Is everything fine? |
| Consequence | Restart | No requests | Alarm for people |
| Includes the database? | Never | Rarely | Yes |
| Choose when | Process is stuck | Start, overload, stop | Dashboard |

## TEXT Level 4: Architect
Decide beforehand which questions operation must be able to answer, and derive the endpoints from this. The same path, port and names in all services make common dashboards and alarms possible. A company starter takes care of this.

A health check is no replacement for alarms on what users experience. The service can report UP and still answer every tenth request wrongly. Measure error rate and response time.

Write access in production, such as changing log levels, is an intervention. Who may do it, and where is it recorded?

## TEXT A design decision
A database fails for two minutes. Before, the liveness check included the database, and Kubernetes restarted all 12 instances several times; the failure lasted 15 minutes. Option one: longer time limits. Option two: liveness only internal, the database in readiness. Option three: liveness and readiness only internal, the database in the plain health and in alarms.

The team chooses option three. During a failure, the instances stay, answer with 503 and a clear message, and are working again seconds after the database returns. Option two would be suitable if only individual instances could lose their connection.

## LIST Common mistakes
- exposure.include=* on the public port. Everything visible. Name them, separate port.
- Database in the liveness check. Restarts make it worse. Internal state only.
- Open heapdump. Secrets lost. Leave it closed.
- Health check with slow calls. Time limit, restart. Quick or remembered.
- Forgetting the log level DEBUG. Disk full. Set it back.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the Actuator? | View for operation, health, metrics |
| Working | How do you protect it? | Few endpoints, own port, security |
| Advanced | Liveness or readiness? | Restart, requests, not the database |
| Architect | What does UP not tell you? | Experience of users, error rate |

## LIST Remember
- Only health is open by default.
- Liveness never asks the database.
- Own port, few endpoints.
- A heap dump is a secret.
- UP is not the same as good.

# Questions

## THEORY MEDIUM
Why should the liveness check not include the database?
ANSWER: The liveness check answers the question: does a restart help? If the database is not reachable, it does not. If the check depends on it, the platform restarts all instances at the same time as soon as the database is briefly gone. When it returns, all start at once, build up connections and load caches, and the failure lasts longer. The liveness check should therefore only look at the internal state of the process. A failure of the database belongs in an alarm and in the plain health display.
WHY: For readiness, one can argue about it. If all instances lose the database at the same time, removing them from the load balancer brings nothing either. It only helps if individual instances are affected.

## MULTIPLE_CHOICE HARD
A Spring Boot 4 service sets `management.endpoints.web.exposure.include=*` and nothing else. What does a call to `/actuator/heapdump` do?
OPTIONS:
( ) It delivers a memory image, because everything is exposed
(*) It delivers nothing, because access is `none` by default
( ) It delivers a memory image with masked passwords
( ) It asks for a login, because Boot protects it automatically
ANSWER: Exposure and access are separate. For `heapdump` and `shutdown`, access is closed by default, and exposing them does not change this.
WHY: In older versions, the asterisk was enough to make memory images publicly available, which led to real data thefts. Even so, the asterisk remains wrong: `env`, `configprops`, `threaddump` and `loggers` would be open.

## CODE_OUTPUT MEDIUM
What does this program print?
```java
import java.util.*;
import org.springframework.boot.health.actuate.endpoint.*;
import org.springframework.boot.health.contributor.*;

public class Main {
    public static void main(String[] args) {
        Status warn = new Status("WARN");
        var broker = Health.down(new IllegalStateException("no route")).build();

        var rule = new SimpleStatusAggregator("DOWN", "WARN", "UP");
        System.out.println(rule.getAggregateStatus(Status.UP, warn));
        System.out.println(rule.getAggregateStatus(Status.UP, warn, broker.getStatus()));
        System.out.println(broker.getDetails());

        var http = new SimpleHttpCodeStatusMapper();
        System.out.println(http.getStatusCode(Status.UP) + " " + http.getStatusCode(Status.DOWN)
                + " " + http.getStatusCode(warn));
    }
}
```
ANSWER: It prints `WARN`, `DOWN`, `{error=java.lang.IllegalStateException: no route}` and `200 503 200`. The total state is the most serious one by the given order. `DOWN` is answered with 503. An unknown status such as `WARN` gives 200, unless one assigns a code to it.
WHY: This is important for own states: a load balancer only looks at the code. Without `management.endpoint.health.status.http-mapping.warn=503`, a warning would have no consequence, which may be exactly what is wanted.

## CODING HARD
Write a `HealthIndicator` that checks a partner system at most every 30 seconds and otherwise returns the remembered result. The clock should be replaceable. An exception from the check should mean DOWN.
ANSWER: The last result is kept together with its time in an unchangeable record behind a `volatile` reference. If it is too old, a new check is made. `synchronized` only for the check prevents many simultaneous queries from burdening the partner.
WHY: The health display is asked every few seconds by the platform, by dashboards and by monitoring. Without remembering, a slow partner would be asked all the time, and the display itself would become slow. The partner should not belong to the liveness check in any case.
EXAMPLE:
```java
@Component
class PartnerHealthIndicator implements HealthIndicator {
    interface PartnerPing {
        void ping() throws Exception;
    }

    private record Checked(Health health, Instant at) {}

    private static final Duration MAX_AGE = Duration.ofSeconds(30);
    private final PartnerPing partner;
    private final Clock clock;
    private volatile Checked last = new Checked(Health.unknown().build(), Instant.MIN);

    PartnerHealthIndicator(PartnerPing partner, Clock clock) {
        this.partner = partner;
        this.clock = clock;
    }

    @Override
    public Health health() {
        return isFresh(last) ? last.health() : check();
    }

    private synchronized Health check() {
        if (!isFresh(last)) {                         // somebody may have been quicker
            Health result;
            try {
                partner.ping();
                result = Health.up().build();
            } catch (Exception e) {
                result = Health.down().withDetail("reason", e.getClass().getSimpleName()).build();
            }
            last = new Checked(result, clock.instant());
        }
        return last.health();
    }

    private boolean isFresh(Checked checked) {
        return checked.at().isAfter(clock.instant().minus(MAX_AGE));
    }
}
```

## SCENARIO HARD
A security test reports: `https://shop.example/actuator/env`, `/actuator/loggers` and `/actuator/threaddump` can be called up from the internet without logging in. What are the immediate steps, and what is the lasting solution?
ANSWER: Immediately: block the path `/actuator` at the load balancer or gateway, that works within minutes for all services. Then I look in the access logs to see whether somebody has already called it up, since when and from where. `env` masks values by default, but I check whether `show-values` was changed; if yes, or if a heap dump was accessible, all secrets of the service count as known and are replaced. With `loggers`, strangers could change log levels, and thereby write personal data into the logs or fill the disk. The lasting solution: only expose by name what is needed, `health,info,prometheus`; the Actuator on a port of its own that is not reachable from outside; in addition, a rule in Spring Security that demands a role. This goes into the company starter, so that every service gets it. A test calls `/actuator/env` without a login and expects a refusal, and a regular scan from outside checks all services.
WHY: Usually somebody set the asterisk "for the test" at some point. The protection should therefore not depend on one single setting but consist of several layers.
