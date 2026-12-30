# Topic: Modernising Legacy Systems

# Lesson

## TEXT Big picture
A legacy system is one that the organisation depends on but can hardly change any more. It earns money every day, and that is why it is still there. Many companies have tried to replace such systems in one big step, and many of these projects ran for years and were stopped. Modernising means renewing the system while it keeps working: first understand it, then replace it piece by piece, and move the data without losing any.

## TEXT Level 1: Basics
Think of renovating a house while a family lives in it. Nobody tears it down in the morning and hopes to have a new one by evening. You look at the pipes first, do one room after another, and there is always a kitchen and a bed.

The hard part is not building new walls. It is keeping water and power running while you do it.

Our example is a network of 40 public libraries. Its lending program is 20 years old, runs on one server and can be changed by only two people.

## TABLE Key terms
| Term | Meaning | In the library network |
| Legacy system | Important, but hard to change | The lending program |
| Characterisation test | Records what the code does today | Fee for a book 10 days late |
| Strangler fig | New parts grow around the old system | The catalog is replaced first |
| Anti-corruption layer | Translates between old and new model | Code "K7" becomes "reservation" |
| Data migration | Moving data to a new home | 2 million loans |
| Cutover | The moment when the new part takes over | Sunday night at 2:00 |

## STEPS Level 2: Working knowledge
The way through a modernisation:
1. Ask what hurts: slow changes, failures, cost, missing people, end of support.
2. Find out what the system really does and who uses which part.
3. Decide for each part: keep, move, rebuild, replace by a product, or switch off.
4. Put a border in front of the old system where calls can be redirected.
5. Replace the first small part that brings a real benefit.
6. Move its data, compare the results, and switch over.
7. Remove the old part completely. Only then is the step finished.

## DIAGRAM One step of the renewal
Readers -> Border : all requests
Border -> Old lending program : most functions
Border -> New catalog : first new part
Old lending program -> New catalog : data changes
New catalog -> Comparison : results
Old lending program -> Comparison : results
Comparison -> Team : differences

## TEXT Level 3: Advanced
The old system knows things that nobody else knows. It contains thousands of small rules, and many are right although they look strange. A fee is not charged in one town because of a contract from 2009. Whoever builds only from interviews forgets such rules and learns about them from angry users.

During the change, there are two systems. They cost double, must exchange data, and each error may be in either. This phase is the most expensive one, so it should be short for each part, and the number of open parts small.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| What does the old system do, and what may we touch? | Understanding a legacy system |
| How do we replace it without a big bang? | Incremental replacement |
| How do we move the data and stay in operation? | Data migration |

## TEXT Level 4: Architect
Old is not a reason. A program that runs quietly and seldom needs a change can stay for years. Money should go where change is needed often and is hard.

A modernisation is a chain of small investments, not one large one. Each step should pay for itself even if the project is stopped afterwards. This is the best protection, because budgets and managers change more often than such projects end.

## TEXT A design decision
The support for the server ends in 18 months. Option one: rebuild everything by then. Option two: buy a standard product and adapt all processes. Option three: move the old program unchanged to a new platform, and use the time gained to replace the catalog and reservations step by step.

The library network chooses option three. A complete rebuild in 18 months with two people who know the rules is a gamble. A product would fit the lending but not the contracts with the towns. The move itself improves nothing, but it removes the deadline. If a product covered nearly all the rules, option two would be cheaper in the long run.

## LIST Common mistakes
- A complete rewrite with one date for everything. Benefits come after years or never. Deliver in steps.
- Copying each old function. A third is no longer used. Measure use first.
- Forgetting the data until the end. It takes longer than the code. Begin with a trial in the first month.
- Never switching off the old part. Both must then be paid for. Plan the removal as part of the step.

## LIST Remember
- It is still there because it is valuable.
- Understand first, then change.
- Each step must bring something by itself.
- The time with two systems is the most expensive.
- Data needs more time than code.
- A step ends when the old part is gone.

# Subtopic: Understanding a legacy system

# Lesson

## TEXT Big picture
Before you change an old system, you must know what it does, who depends on it and where the risks are. The documents are mostly out of date, and the authors have left. Teams that started anyway learned the rules by breaking them. Today there are better sources: the running system, its data, its version history and the people who use it. The aim is not to understand everything, but enough for the next safe step.

## TEXT Level 1: Basics
Think of a doctor who meets a new patient of 80 years. The doctor does not operate on the first day. There are questions, old reports, a blood test and an X-ray of the part that hurts. Nobody examines every bone.

With a system it is the same: observe, measure, and look closely only where you want to cut.

Our example is the lending program of a library network, with 600,000 lines of code.

## TABLE Key terms
| Term | Meaning | Small example |
| Seam | A place where behaviour can be changed without editing there | The call to the fee module |
| Characterisation test | Records the present behaviour, right or wrong | 10 days late costs 0.75 |
| Hotspot | Code that is complex and often changed | LoanHandler, 90 changes a year |
| Dead code | Never used any more | Printing of paper cards |
| Bus factor | How many people must leave before knowledge is lost | 2 |
| Dependency map | Who calls or reads what | Town hall reads the loans table |

## CODE First example
The version history shows where people work. This command lists the ten files with the most changes in two years. Together with the size of the files, it leads you to the hotspots in a few minutes.
```bash
git log --since="2 years ago" --name-only --pretty=format: \
  | grep -v '^$' \
  | sort \
  | uniq -c \
  | sort -rn \
  | head -10
```

## STEPS Level 2: Working knowledge
A first examination takes two to four weeks:
1. Talk to users at their desk and watch them work. Ask for the tricks and the secret lists in spreadsheets.
2. List the entrances: screens, files, scheduled jobs, interfaces, direct access to the database.
3. Measure use: which screens, reports and jobs ran in the last 13 months? Yearly tasks count too.
4. Find the hotspots from the version history.
5. Draw the dependencies to other systems from network and database logs, not from memory.
6. Look at the data: empty fields, strange codes, doubles.
7. Write down each rule that you find, with an example and the source.
8. Draw one page: parts, use, risk, knowledge.

## DIAGRAM Sources of knowledge
People at the desk -> Map of the system : how it is used
Version history -> Map of the system : hotspots
Access logs -> Map of the system : real use
Database -> Map of the system : odd values
Map of the system -> Cut for the next step : least risk
Cut for the next step -> Characterisation tests : protect it
Characterisation tests -> First change : now it is safer

## TEXT Level 3: Advanced
Michael Feathers calls code without tests legacy code. This leads to a circle: to change it safely you need tests, and to add tests you must change it. Seams break the circle. You look for a place where a part can be replaced with a very small, safe step, for example by passing in the database access instead of creating it inside.

Characterisation tests do not ask what is right. They record what is. If the fee for 31 days is strange, the test keeps the strange value, and a person from the library decides later whether it is an error or a contract. With many combinations, record real cases: take 10,000 loans from last year, run them, save the results, and compare after each change.

Hidden dependencies are the greatest danger. Another office reads the database directly, a script takes a file from a folder at night, somebody relies on the order of a list. Nobody will tell you. A log of all database users and connections over some weeks will.

The absence of use is hard to prove. Before you remove something, make it loud: write a log entry at each use, or switch it off for an hour at a quiet time. Think of the end of the year and of rare emergencies.

Language models can explain old code and draw first maps quickly. Treat the result as a hint from a new colleague: useful, sometimes wrong, always to be checked with a test or a user.

## CODE Production example
Recording real behaviour with many cases, instead of a few invented ones. It is better than single tests, because it covers combinations that nobody remembers. The old code is only called, not changed. The approved file lies in version control, so each difference is seen in the review. For the first run, start with an empty approved file, look through the new results and copy them over.
```java
class FeeRecordingTest {
    private static final Path APPROVED = Path.of("src/test/resources/fees-approved.csv");
    private static final Path ACTUAL = Path.of("target/fees-actual.csv");

    @Test
    void feesAreCalculatedAsBefore() throws IOException {
        LegacyFeeModule old = new LegacyFeeModule();
        List<String> lines = new ArrayList<>();
        for (String town : List.of("NORTH", "LAKE", "OLDTOWN")) {
            for (String media : List.of("BOOK", "FILM", "GAME")) {
                for (int days : new int[]{0, 1, 7, 8, 30, 31, 365}) {
                    for (int age : new int[]{11, 12, 17, 18, 65}) {
                        lines.add(String.join(";", town, media,
                                String.valueOf(days), String.valueOf(age),
                                old.fee(town, media, days, age).toPlainString()));
                    }
                }
            }
        }
        Files.write(ACTUAL, lines);

        assertEquals(-1, Files.mismatch(APPROVED, ACTUAL),
                "Behaviour changed. Compare the two files.");
    }
}
```

## TABLE This or that
| Aspect | Reading code | Watching the running system | Asking people |
| Shows | What could happen | What does happen | Why it should happen |
| Misses | What is never used | Rare cases | What has become routine |
| Effort | High | Medium | Low |
| Choose when | You will change this part | You want to know use and dependencies | You need reasons and priorities |

## TEXT Level 4: Architect
Do not aim for complete knowledge. A full analysis takes a year, and the system changes meanwhile. Set a limit in time, and finish with a decision: what do we do with each part?

A simple picture helps in talks with management: draw the parts by business value and by difficulty of change. High value and hard to change: invest. High value and easy: leave it alone. Low value: switch off or replace by a product.

Knowledge is a risk like any other. If two people know the rules and one retires next year, that decides the order of the work. Give these people time for explaining, and do not treat them as the defenders of old technology. Without them, the project fails.

Take care with the language. "Legacy rubbish" insults those who kept the business running for 20 years, and whose help you need.

## DIAGRAM From map to decision
Map of the parts -> High value, hard to change : lending rules
Map of the parts -> High value, easy : catalog search
Map of the parts -> Low value : paper cards
High value, hard to change -> Invest first : step by step
High value, easy -> Leave as it is : watch
Low value -> Switch off : after a test

## TEXT A design decision
Where should the team begin? Option one: the lending rules, the most painful part. Option two: the statistics, which nobody would miss if they failed. Option three: the catalog search, used by all readers, only reading data and often criticised.

The team chooses the search. The lending rules are the goal, but as a first step they are too risky, because the way of working is still new. The statistics would be safe, but nobody would notice the success. Search only reads, so an error damages no data, and readers see the improvement. If the last person who knows the lending rules were to leave in three months, saving that knowledge would come first.

## LIST Common mistakes
- Trusting old documents. They describe the plan of long ago. Compare them with logs and data.
- Correcting strange behaviour while recording it. Two changes at once cannot be told apart. Record first.
- Forgetting the yearly jobs. They fail in January. Look at 13 months.
- Analysing for a year. No decision, no benefit. Set four weeks.
- Asking only managers. They know the official process. Sit next to the people at the desk.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What makes a system legacy? | Valuable, hard to change, not simply old |
| Working | How do you get to know one? | Users, logs, history, data, short time |
| Advanced | How do you test code without tests? | Seams, recording behaviour, real cases |
| Architect | Where do you begin? | Value, risk, knowledge, visible benefit |

## LIST Remember
- Strange behaviour may be a contract.
- Record what is, before you ask what should be.
- Logs know dependencies that people forget.
- Hotspots show where work pays off.
- Look at a whole year.
- Set a time limit for the analysis.
- Treat the people who know the system as partners.

# Questions

## THEORY EASY
What makes a system a "legacy system"? Is every old system one?
ANSWER: It is important for the organisation but hard to change: missing tests, missing knowledge, outdated technology, or tight connections. Age alone does not count. A 25-year-old program that runs quietly and seldom changes is no problem, while a three-year-old service without tests, whose authors have left, can be legacy already.
WHY: The definition decides where money goes. Whoever replaces systems because of their age spends it on parts that hurt nobody.

## THEORY MEDIUM
What is a characterisation test, and how does it differ from a normal unit test?
ANSWER: A normal test states what the code should do. A characterisation test records what it does today, even if this looks wrong. You call the code with many inputs, save the results, and use them as the expected values. So you notice each change of behaviour while you restructure. Whether a strange result is an error is decided separately with the business.
WHY: Other systems or people may rely on the strange result. "Repairing" it silently during a clean-up mixes two changes, and nobody can explain the differences afterwards.

## MULTIPLE_CHOICE MEDIUM
You want to know which other systems read directly from the old database. Which source is the most reliable?
OPTIONS:
( ) The architecture diagram from the year of the introduction
(*) A log of database logins and connections over several weeks
( ) A question to the head of the department
( ) A search for SQL in the code of the old system
ANSWER: The log shows who really connects, with which user and from which machine. Unknown scripts and foreign offices appear as well.
WHY: Diagram and people know only the official ways. The code of the old system shows only its own access, not that of others. Rare jobs may be missing in a few weeks, so look also at the end of the month and of the year.

## THEORY MEDIUM
What is a seam in the sense of Michael Feathers, and why is it useful for old code?
ANSWER: A seam is a place where you can change the behaviour of a program without editing at that place. An example is a parameter through which another object can be passed in, or a method that a subclass can override in a test. With it, a database access or a clock can be replaced, so that a test becomes possible. Usually a very small and safe change is enough to create one, for example an additional constructor.
WHY: It breaks the circle "no change without tests, no tests without change". The first step must be so small that it is safe even without a test.

## SCENARIO MEDIUM
In the lending program, you find a rule: readers from one town never pay late fees. Nobody in the project knows why. The new version is to be finished next month. What do you do?
ANSWER: I keep the rule and record it with a test, since removing it could break an agreement. Then I look for the reason: when did it come into the code, which ticket or text belongs to the change, who works in that town, is there a contract? I ask the business side with a concrete example and the amount per year. If nobody finds a reason, a named person decides, in writing, whether it goes. In the new version it becomes visible as a setting with a name and not as a hidden condition.
WHY: Old code is often the only place where a decision is written down. The effort of asking is small compared with the trust lost through a wrong bill.

## SCENARIO HARD
You have four weeks to examine a system with 600,000 lines, and then you must recommend to management what to do. How do you use the time?
ANSWER: Week one: talk to users and operators, list the entrances, switch on logging for use and database connections, start the program myself. Week two: hotspots from the version history, size and dependencies, errors and failures of the last two years. Week three: a deep look at two typical places, one hotspot and one interface, with a small trial: how long does it take to add a test and change one rule? Week four: a one-page map by value and difficulty, for each part a recommendation, a proposal for the first step with cost and benefit, and an open list of what we do not know.
WHY: The trial is worth more than all the metrics, because it shows the real speed of change. Management needs a decision for the next step, not a complete description.

## THEORY HARD
How do you find out whether a function is really no longer used, and how do you remove it safely?
ANSWER: I measure first: a log entry at each use, over a period that includes the end of the year. I also look at callers outside the code, such as scheduled jobs, files that others pick up, and direct links. If nothing appears, I ask the likely users. Then I switch it off in a way that can be undone at once, for example with a flag, and with a clear message whom to contact. After an agreed time, I delete code, tables, jobs and rights, with a backup of the data where the law or the business needs it.
WHY: "No use found" is not "not used": there are functions for emergencies and for the yearly report. The test by switching off finds them while it is still easy to go back.

## CODING MEDIUM
A class creates its database access itself, so it cannot be tested. Show the smallest safe change in Java that makes a test possible without changing any caller.
ANSWER: I add a second constructor that receives the access, and let the old one call it with the real object. No caller has to be touched, and the test passes in a simple stand-in. The logic itself remains unchanged.
WHY: This is a seam. The step is so small that a compiler check and a quick look are enough. Larger changes follow only when the tests exist.
EXAMPLE:
```java
interface LoanSource {
    int daysLate(long loanId);
}

class FeeCalculator {
    private final LoanSource loans;

    FeeCalculator() {                 // as before, for all callers
        this(new DatabaseLoanSource());
    }

    FeeCalculator(LoanSource loans) { // new: the seam for tests
        this.loans = loans;
    }

    int feeInCents(long loanId) {
        int days = loans.daysLate(loanId);
        return days <= 7 ? 0 : (days - 7) * 25;
    }
}

class FeeCalculatorTest {
    @Test
    void tenDaysLateCosts75Cents() {
        assertEquals(75, new FeeCalculator(loanId -> 10).feeInCents(1L));
    }
}
```

# Subtopic: Incremental replacement

# Lesson

## TEXT Big picture
Incremental replacement means renewing a system part by part, while old and new work side by side. The other way, building everything new and switching over on one day, hides all risks until the end: forgotten rules, wrong data and missing speed show up on the same night. Martin Fowler described the step-by-step way in 2004 with the picture of the strangler fig, a plant that grows around a tree until the tree is no longer needed. Each step is small, brings something, and can be taken back.

## TEXT Level 1: Basics
Think of a bridge that carries traffic every day. The builders do not close it for two years. They renew one lane, guide the cars around, open the new lane and go on with the next one.

What makes this possible is the person who directs the traffic. In software, this is a border in front of the old system that decides for each request: old or new?

Our example is the lending program of a library network. The catalog search is to be replaced first.

## TABLE Key terms
| Term | Meaning | Small example |
| Facade | The one entrance that forwards calls | Proxy in front of the old program |
| Strangler fig | Replace behind the facade, piece by piece | /search goes to the new service |
| Branch by abstraction | Replace a part inside the program | Interface with an old and a new version |
| Anti-corruption layer | Protects the new model from the old one | "ST=3" becomes "lent" |
| Parallel run | Both calculate, one counts | Fee old and new compared |
| Dark launch | The new part runs, nobody sees the result | Search queries copied |

## CODE First example
The facade as a small configuration of a web server. All requests go to the old program; only the search goes to the new service. To go back, you change one line. This is the heart of the method.
```nginx
upstream old_lending { server lending-old:8080; }
upstream new_search  { server search-new:8080; }

server {
    listen 80;

    location /search { proxy_pass http://new_search; }

    location /       { proxy_pass http://old_lending; }
}
```

## STEPS Level 2: Working knowledge
One round of replacing:
1. Put the facade in place, and let everything still go to the old system. Check that nobody notices.
2. Choose a part with a clear border and a real benefit.
3. Build the new part with its own model. Add a layer that translates to and from the old one.
4. Decide where its data lives during the change, and who may write.
5. Send copies of real requests to the new part and compare the answers.
6. Switch over a small group, for example one library, then five, then all.
7. Remove the old code, its tables and the switch.
8. Look back: what took longer than planned? Then choose the next part.

## DIAGRAM Old and new behind one entrance
Readers -> Facade : same address
Facade -> New search : /search
Facade -> Old program : everything else
New search -> Translation layer : needs loan status
Translation layer -> Old program : old codes
Old program -> Change feed : new and changed books
Change feed -> New search : keeps index fresh

## TEXT Level 3: Advanced
Not each part has an entrance from outside. A fee calculation deep inside the program is called from 30 places. Here branch by abstraction helps: put an interface in front of the old calculation, let all callers use it, write the second version behind it, switch over with a flag, and delete the old one. The program can be released at any time during the work.

A parallel run gives certainty where errors are expensive. Both versions calculate, the old result counts, and differences are written down. Take care with side effects: the second calculation must not send a second bill. Differences are often errors in the old version, so agree beforehand who decides about them.

Without the translation layer, the old model slowly moves into the new system. Fields such as "ST" and special values such as "9999-12-31" spread, and at the end you have the old system in a new language. The layer costs work and is thrown away later. That is intended.

The new part becomes slower or fails more often if it asks the old one for every request. Copy data that is often needed, and decide what happens when the old system is down at night.

Login and sessions are often underestimated. A reader must not have to log in twice because two systems stand behind the entrance. Solve this before the first switch.

## CODE Production example
A parallel run for the fee calculation, as an experienced engineer builds it. It is better than a direct change, because real cases check the new version for weeks without risk. The old result is returned in every case; an error in the new version is only recorded, and the comparison runs only for a share of the calls.
```java
class ComparingFeeService implements FeeService {
    private static final Logger log = LoggerFactory.getLogger(ComparingFeeService.class);

    private final FeeService old;
    private final FeeService candidate;   // must have no side effects
    private final Executor background;
    private final DoubleSupplier share;   // 0.0 to 1.0, can be changed at run time

    ComparingFeeService(FeeService old, FeeService candidate,
                        Executor background, DoubleSupplier share) {
        this.old = old;
        this.candidate = candidate;
        this.background = background;
        this.share = share;
    }

    @Override
    public BigDecimal feeFor(Loan loan) {
        BigDecimal result = old.feeFor(loan);
        if (ThreadLocalRandom.current().nextDouble() < share.getAsDouble()) {
            background.execute(() -> compare(loan, result));
        }
        return result;
    }

    private void compare(Loan loan, BigDecimal expected) {
        try {
            BigDecimal actual = candidate.feeFor(loan);
            if (actual.compareTo(expected) != 0) {
                log.warn("fee_difference loan={} old={} new={}", loan.id(), expected, actual);
            }
        } catch (RuntimeException failure) {
            log.warn("fee_candidate_failed loan={}", loan.id(), failure);
        }
    }
}
```

## TABLE This or that
| Aspect | Step by step | Big bang | Move unchanged | Buy a product |
| First benefit | After weeks or months | At the end | Soon, but small | After introduction |
| Risk | Spread over steps | All on one day | Low | In adapting processes |
| Extra cost | Two systems for a time | Double upkeep until the end | Move, no improvement | Licences, special wishes |
| Way back | Per step | Hardly any | Yes | Hardly any |
| Choose when | Important system, clear borders | Small system, few users | Platform ends soon | The process is common |

## TEXT Level 4: Architect
The order of the parts is the most important decision. Good first parts read more than they write, have few connections and are visible to users. The core with the most difficult rules comes when the method works, but not last, or the project ends before the real problem is solved.

Many programmes stop halfway. The easy parts are new, the core is old, and the company now pays for both, plus the layer between them. Plan against this: finish each part completely, measure how much of the old system is left, and let management see this number every quarter.

New wishes do not wait. Decide where they go. A good rule is: new functions only in the new part, the old one gets only corrections. If something large must change in the old one, that is a sign to replace this part next.

Teams should be cut by business area and own a part from the entrance to the data. One team for "the new frontend" and another for "the old backend" would have to wait for each other in each step.

## DIAGRAM The plan over two years
Facade in place -> Search replaced : month 4
Search replaced -> Reservations replaced : month 9
Reservations replaced -> Lending rules replaced : month 18
Lending rules replaced -> Old program switched off : month 24
Old program switched off -> Translation layer removed : clean-up

## TEXT A design decision
The reservations need the loans, which still live in the old system. Option one: the new part reads the old database directly. Option two: replace reservations and loans together. Option three: the old system reports changes of loans as events, and the new part keeps its own copy.

The team chooses option three. Direct reading would tie the new part to the old tables for years. Doing both together doubles the size of the riskiest step. The copy is a few seconds old; for reservations this is acceptable, because the desk checks again when a book is handed over. If a wrong reservation were dangerous, as with medicines, the new part would ask the old one directly for each case.

## LIST Common mistakes
- Putting the facade in and changing its behaviour at the same time. Errors cannot be assigned. First only pass through.
- Taking over the old model. The new system becomes the old one. Translate at the border.
- Never removing the old code. Somebody uses it again. Delete it as part of the step.
- A parallel run with side effects. Readers get two letters. Only calculate and compare.
- Two years of "foundation" before the first part. No benefit, no trust. Deliver one within months.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why not replace everything at once? | Risk at the end, benefit late, no way back |
| Working | How do you redirect the calls? | Facade, one route, small groups |
| Advanced | A part deep inside has no entrance | Branch by abstraction, parallel run |
| Architect | Why do such programmes get stuck? | Core left over, no removal, new wishes |

## LIST Remember
- One entrance decides: old or new.
- Small steps, each with a benefit and a way back.
- Translate between the models, do not mix them.
- Compare with real cases before you switch.
- A step ends with deletion.
- New functions go into the new part.
- Show how much of the old system is left.

# Questions

## THEORY EASY
What is the task of the facade in a step-by-step replacement?
ANSWER: It is the one entrance for all callers and decides for each request whether the old or the new system answers. Callers keep the same address and do not notice the change. A part can be switched over, first for a few users, and switched back within seconds. It may be a proxy, an API gateway or a layer in the program.
WHY: It should only forward and not contain business rules. Otherwise a third system arises that also has to be maintained and replaced.

## THEORY MEDIUM
What is an anti-corruption layer, and what happens if you leave it out?
ANSWER: It is a layer that translates between the model of the old system and that of the new one: names, codes, special values, structures. The new system knows only its own clear terms. Without it, old codes and assumptions spread through the new code. Then the new system can no longer be changed independently, and after the old one is switched off, its oddities remain for ever.
WHY: The term comes from Eric Evans and domain-driven design. The layer has a price in work and time, so it belongs at borders where the models really differ.

## MULTIPLE_CHOICE MEDIUM
A fee calculation deep inside a monolith is called from 30 places. It is to be replaced, while the program is released every week. Which way fits best?
OPTIONS:
( ) A long-lived branch in version control until the new calculation is ready
( ) A proxy in front of the program that redirects certain addresses
( ) Stopping all releases until the replacement is finished
(*) An interface in front of the old calculation, with the new version behind it and a switch
ANSWER: This is branch by abstraction. All callers use the interface, both versions exist in the released program, and the switch decides. So every week can be released.
WHY: A proxy sees only calls from outside, not calls within the program. A long branch moves further away each week and ends in a painful merge.

## THEORY HARD
What must you pay attention to in a parallel run of an old and a new calculation?
ANSWER: First, side effects: the new version may only calculate, not send, book or save anything the business sees. Second, load and errors: it must not slow down or break the real call, so it runs in the background and its errors are only recorded. Third, the same input: if data changes between the two calculations, false differences arise. Fourth, the evaluation: group differences by cause, and decide with the business which side is right. Fifth, an end: for example two month-ends without an unexplained difference.
WHY: Experience shows that some differences are errors of the old system. If nobody is appointed to decide, the discussion about these blocks the switch.

## SCENARIO MEDIUM
After a year, five of 30 parts have been replaced. New functions keep being built into the old system, "because it is quicker there". What do you do?
ANSWER: I would show both numbers openly: how much was replaced, and how much was newly added to the old one. Then I propose a rule: the old system gets only corrections and legal changes, and exceptions are decided by a named person. That works only if the new side is quick enough, so I ask the teams what makes it slow: a missing template, missing data, slow releases? I remove this obstacle first. I would also let the next parts to be replaced follow the wishes of the business, so that replacing and new functions are the same work.
WHY: The teams act sensibly from their point of view. A ban without a better way is avoided; the new way has to be the easy one.

## SCENARIO HARD
Three years into a modernisation, all the simple parts are new. The core with the difficult rules is still old, the budget ends in six months, and management asks whether to stop. How do you answer?
ANSWER: I first describe the state honestly: what works, what two systems cost per year, and which risk remains in the core. Then I show options with numbers. Stop and live with it: possible, if the core seldom changes and its platform is secure; then we clean up the border and save the knowledge. Go on with a smaller goal: only those rules that change often move to the new side. Complete it: with cost, time and the largest uncertainty. I would recommend the smallest step that brings a lasting benefit, with a clear end, and name what we learnt, namely to tackle the core earlier.
WHY: Money already spent is no argument for going on. The question is only what the next euro brings.

## SCENARIO MEDIUM
Shortly after the switch of the search to the new service, readers complain that new books appear only the next day. The old search showed them at once. How do you proceed?
ANSWER: I check first how many are affected and whether switching back is necessary; the facade makes that possible. The cause is probably that the new index is filled by a nightly job, while the old one read the database directly. This demand was never written down. I would replace the job by a feed of changes, so that new books appear within a minute, and measure the delay with an alarm. Then I add "how fresh must the data be?" to our list of questions for each further part.
WHY: Quality attributes of the old system are often unspoken, because they were always there. A comparison of answers finds missing hits, but only if it is also done for new data.

## CODING MEDIUM
Write a switch in Java that sends a fixed share of the libraries to the new version. The same library must always get the same answer, and raising the share must not move anybody back.
ANSWER: I calculate a bucket from 0 to 99 from the id of the library and compare it with the share. The same id always gives the same bucket. If the share rises from 10 to 30, buckets 0 to 9 stay on the new version and others are added.
WHY: Chance per request would throw a library back and forth between two systems. A name for the switch goes into the calculation, so that not always the same libraries are the first to try each new thing.
EXAMPLE:
```java
class Rollout {
    private final String name;
    private final int percent;

    Rollout(String name, int percent) {
        this.name = name;
        this.percent = percent;
    }

    boolean usesNewVersion(String libraryId) {
        CRC32 crc = new CRC32();
        crc.update((name + ":" + libraryId).getBytes(StandardCharsets.UTF_8));
        return crc.getValue() % 100 < percent;
    }
}
```

# Subtopic: Data migration

# Lesson

## TEXT Big picture
Data migration moves data from an old home to a new one, often with another structure, while the business goes on. Code can be replaced and taken back within minutes; lost or falsified data often cannot. In the past, systems were stopped for a weekend, everything was copied, and on Monday people hoped for the best. For systems that must always run, the way is different: copy, keep both in step, compare, switch over, and clean up later.

## TEXT Level 1: Basics
Think of a library that moves to a new building and stays open. First, copies of the shelves are filled in the new house. Each book that comes in meanwhile is noted and brought over as well. Then people count both houses. Only when the numbers match do the readers get the new address. The old house is kept for a few more weeks.

Our example: 2 million loans move from the old lending database to that of a new service.

## TABLE Key terms
| Term | Meaning | Small example |
| Backfill | Copying the existing data | 2 million old loans |
| Change data capture | Reading changes from the database log | A return appears as an event |
| Dual write | The program writes to both places | Old table and new table |
| Reconciliation | Comparing both sides | 41,207 open loans on each side |
| Cutover | The new side becomes the master | Sunday, 2:00 |
| Expand and contract | Add the new, move over, remove the old | New column, then drop the old one |
| Watermark | How far the copying has come | Up to id 1,250,000 |

## CODE First example
Splitting a column without stopping the program. Each part is a separate release, and between them the program works with both forms. The dangerous command, dropping the old column, comes last, when nobody reads it any more.
```sql
-- Release 1: add the new columns, the program writes old and new
ALTER TABLE reader ADD COLUMN first_name text;
ALTER TABLE reader ADD COLUMN last_name  text;

-- Between the releases: fill existing rows in small steps
UPDATE reader
SET    first_name = split_part(full_name, ' ', 1),
       last_name  = substr(full_name, strpos(full_name, ' ') + 1)
WHERE  id BETWEEN 1 AND 5000
AND    last_name IS NULL;

-- Release 2: the program reads only the new columns
-- Release 3: nobody uses the old column any more
ALTER TABLE reader DROP COLUMN full_name;
```

## STEPS Level 2: Working knowledge
Moving a table to a new service while in operation:
1. Look at the data. Count empty values, doubles and codes that nobody knows.
2. Decide on the rules for each field, together with the business. Which data stays behind?
3. Start to record changes, before the copying begins.
4. Copy the existing data in small steps, with a watermark, so that you can stop and go on.
5. Apply the recorded changes, and from then on keep the new side fresh.
6. Compare: numbers, sums, and random records field by field.
7. Practise the cutover with a copy of the real data, and measure the time.
8. Switch the reading first, then the writing. Keep a way back.
9. After an agreed time, delete the old data.

## DIAGRAM Moving while in operation
Old database -> Copy job : existing loans
Old database -> Change feed : new changes
Copy job -> New database : small steps
Change feed -> New database : in order
Old database -> Comparison : numbers and sums
New database -> Comparison : numbers and sums
Comparison -> Cutover : no open difference

## TEXT Level 3: Advanced
Writing to two databases from the program looks simple and is a trap. If the second write fails, both sides differ, and nobody notices. If two requests overlap, the order may be different on each side. One side must be the master, and the other must follow from it: by change data capture from the database log, or by an outbox table that is written in the same transaction.

Copy and feed overlap. A loan can arrive twice, or an old copy can arrive after a newer change. So writing must be repeatable, and a version number or time of change decides: only newer data overwrites. Deleted rows need a marker, or the copy brings them back to life.

A large UPDATE over all rows locks them, fills the log and holds up the replicas. Small steps with short pauses are slower and harm nobody. Changes to a table can also wait for a long query and meanwhile block all others; set a short lock timeout and repeat.

Bad data is normal. Decide per rule: correct automatically, take over and mark, or put aside for a person. The count of records put aside belongs in the daily report. Never let a job skip records silently.

The way back is the hardest part. After the cutover, new loans exist only on the new side. If you want to be able to return, changes must flow back to the old one for some time. If you decide against it, say clearly from which moment there is only the way forward.

## CODE Production example
Copying in steps, for PostgreSQL. It is better than one big INSERT: each step is a short transaction, the job can be stopped and continued, and running it twice does no harm. The condition at the end prevents an old copy from overwriting a newer change that has already come through the feed.
```sql
-- One step; the job repeats it with the last id it returns.
WITH step AS (
    SELECT l.id, l.reader_no, l.book_no, l.lent_on, l.returned_on, l.changed_at,
           CASE l.st WHEN '1' THEN 'LENT'
                     WHEN '3' THEN 'RETURNED'
                     WHEN '7' THEN 'LOST' END AS status
    FROM   old_lending.loan l
    WHERE  l.id > :last_id
    ORDER  BY l.id
    LIMIT  5000
), rejected AS (
    INSERT INTO migration_rejected (loan_id, reason)
    SELECT id, 'unknown status' FROM step WHERE status IS NULL
    ON CONFLICT (loan_id) DO NOTHING
), copied AS (
    INSERT INTO loan AS target
           (id, reader_id, book_id, lent_on, returned_on, status, changed_at)
    SELECT id, reader_no, book_no, lent_on, returned_on, status, changed_at
    FROM   step
    WHERE  status IS NOT NULL
    ON CONFLICT (id) DO UPDATE
    SET    returned_on = EXCLUDED.returned_on,
           status      = EXCLUDED.status,
           changed_at  = EXCLUDED.changed_at
    WHERE  target.changed_at < EXCLUDED.changed_at
)
SELECT max(id) AS last_id, count(*) AS read_rows FROM step;
```

## TABLE This or that
| Aspect | Stop and copy | Copy plus change feed | Dual write by the program |
| Downtime | Hours | Seconds to minutes | None |
| Effort | Low | High | Medium |
| Danger | The time is not enough | Order and doubles | Silent differences |
| Way back | Before opening again | With a feed in reverse | Possible, if both are right |
| Choose when | A night without users is allowed | Always in operation, much data | Rarely, with a constant comparison |

## TEXT Level 4: Architect
Ask first how much downtime the business really cannot stand. Libraries are closed at night. A stop of three hours on a Sunday saves months of work compared with a move without interruption. "Always available" is often a habit and not a demand.

Do not take everything along. Old data costs work, brings errors, and may even be forbidden to keep. A common solution is: current data into the new system, older data into a read-only archive, and the rest is deleted according to the rules.

The migration is a product of its own, with tests, monitoring and an owner. Plan several rehearsals with full, protected data. The first one always fails; it is there for that.

The business must accept the result, not technology. Agree in advance on the figures that must match, such as open loans, open fees per town and number of readers. Then nobody has to argue on the night of the move.

## DIAGRAM Roles in the cutover
Leader of the night -> Copy job : start and stop
Leader of the night -> Library service desk : informs
Copy job -> Comparison report : numbers
Comparison report -> Head of lending : checks
Head of lending -> Go or no go : decides
Go or no go -> New system open : go
Go or no go -> Old system stays : no go

## TEXT A design decision
Loans, readers and fees must move. Option one: everything on one Sunday with 8 hours of downtime. Option two: without interruption, with a change feed for all three. Option three: town by town, each with one hour at night, over ten weeks.

The network chooses option three. A trial showed that copying everything and checking takes 11 hours, so option one does not fit. Option two would need three more months. Town by town, the first small library finds the errors, and at worst one town is affected. The price is that readers who use two towns must be handled specially during the ten weeks. If the towns shared most of their readers, option two would be better.

## LIST Common mistakes
- Looking at the data only during the move. Unknown codes stop everything. Examine them in the first month.
- Writing to two databases without comparing. They drift apart silently. Let one follow from the other.
- Skipping bad records silently. Fees are missing months later. Put them aside, count and report them.
- No rehearsal with the full amount. The night is too short. Practise and measure.
- No defined point of no return. In an emergency people argue. Write it into the plan.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you rename a column in operation? | Add, fill, move over, remove |
| Working | How do you know that all data arrived? | Numbers, sums, samples, rejected records |
| Advanced | Why is a dual write dangerous? | Second write fails, order, one master |
| Architect | One night or without interruption? | Real need, trial, cost, way back |

## LIST Remember
- Code can be taken back, data often cannot.
- Record changes before you start copying.
- One side is the master.
- Every step must be repeatable.
- Count what you put aside.
- Rehearse with the full amount.
- Say clearly where the way back ends.
- Do not take along what nobody needs.

# Questions

## THEORY EASY
What does "expand and contract" mean for a change to a database?
ANSWER: The change is divided into steps that each fit the running program. First expand: add the new column or table, and write to old and new. Then move over: fill the existing rows and let the program read the new form. Last contract: remove the old one when nobody uses it any more. At each point the previous version of the program still works.
WHY: During a rolling release, two versions of the program run at the same time. A renamed column would break one of them at once.

## THEORY MEDIUM
Why is it dangerous if the program writes to the old and the new database one after the other?
ANSWER: There is no common transaction. If the first write succeeds and the second fails, the data differs, and often nobody notices. With requests at the same time, the order may also be different on both sides, so that the older value wins on one. It is better to have one master and to derive the other from it, by reading the database log or through an outbox table that is written in the same transaction.
WHY: If a dual write cannot be avoided, it needs a constant comparison and a repair job. Then the work saved is quickly used up.

## MULTIPLE_CHOICE MEDIUM
You copy a large table to a new database while users go on working, and changes come through a feed. When should you start recording the changes?
OPTIONS:
(*) Before the copying starts
( ) When the copying is halfway through
( ) Right after the copying is finished
( ) At the moment of the cutover
ANSWER: Everything that changes during the copying must be in the feed. If it starts first, some changes arrive twice, which is harmless when writing is repeatable. If it starts later, changes are missing.
WHY: Doubles can be recognised and ignored, gaps cannot. That is why the overlap is chosen on purpose.

## THEORY MEDIUM
How do you prove that a migration is complete and correct?
ANSWER: On several levels. Numbers per table and per group, for example open loans per town. Sums that matter to the business, such as open fees. Random records compared field by field, plus all special cases on a list. Rules on the new side, for example no loan without a reader. And the count of rejected records: read = copied + rejected must be exact. Finally, the business checks known cases by hand and signs off.
WHY: Equal numbers alone prove little: a wrong assignment of columns or codes keeps the count. Sums and samples find that.

## SCENARIO MEDIUM
An UPDATE that fills a new column for 80 million rows has been running for 40 minutes. Users report that saving hangs. What do you do, now and afterwards?
ANSWER: Now I stop the statement, because it holds locks on all rows it has already changed. The rollback leaves the data as it was. I inform the users and check that saving works again. Afterwards I do it in small steps, for example 5,000 rows by primary key, each in its own transaction with a short pause, and I watch the delay of the replicas. The program already writes the new column for new and changed rows, so the job only has to catch up on the old ones. It remembers how far it has come.
WHY: One statement is one transaction: all or nothing, with all locks until the end. In PostgreSQL it also creates a new version of each row, so the table grows considerably.

## SCENARIO HARD
In the night of the cutover, at 3:00, the comparison shows 312 open loans fewer on the new side, out of 41,000. At 6:00 the libraries open. How do you decide?
ANSWER: I use the plan, which should state limits and the last time for turning back, for example 4:30. Until then I look for the cause: are the 312 on the list of rejected records, do they have something in common, such as one town or one status? If the cause is clear and repairable, such as an unknown code, I correct it, run the step again and compare anew. If it is not clear by 4:30, we stay with the old system, which is unchanged and can open as usual. The head of lending decides with my recommendation. In the morning we inform everybody and plan a new date.
WHY: "Less than one percent" sounds small, but each case is a reader with a wrong bill, and an unknown cause may have more effects. An agreed time protects tired people from hoping.

## THEORY HARD
What does change data capture do, and which problems do you have to solve when using it?
ANSWER: It reads the changes from the log of the database and passes them on as events, without changing the program. This makes it suitable for old systems that nobody wants to touch. To be solved are: the first copy and its connection to the feed; the order, which is kept only per key; doubles after a restart, so writing must be repeatable; deletions; changes to the table structure; and the log of the source, which grows if the reader stands still. The events also show tables and not business events, so a translation is needed. A well-known tool is Debezium.
WHY: The last point is often overlooked. If foreign teams use the raw events, the old table structure becomes a public interface, and nobody can change it any more.

## CODING HARD
Write a Java method that applies a change to a map of loans so that repeated and late messages do no harm. A change has an id, a version, a status and a mark for deletion.
ANSWER: The method compares versions and accepts only a newer one. So a double is ignored, and a late, older message as well. A deletion is not carried out by removing the entry but is stored with its version, because otherwise a late older message would create the loan again.
WHY: The stored deletion is called a tombstone. It can be cleaned up after a time in which no old messages can arrive any more. A clock time instead of a version works only if one source sets it.
EXAMPLE:
```java
record LoanChange(long id, long version, String status, boolean deleted) {}

class LoanCopy {
    private final ConcurrentMap<Long, LoanChange> loans = new ConcurrentHashMap<>();

    /** Returns true if the change was newer than what we had. */
    boolean apply(LoanChange change) {
        LoanChange stored = loans.merge(change.id(), change,
                (current, next) -> next.version() > current.version() ? next : current);
        return stored == change;
    }

    Optional<LoanChange> find(long id) {
        return Optional.ofNullable(loans.get(id)).filter(loan -> !loan.deleted());
    }
}
```
