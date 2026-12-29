# Topic: Leadership and Communication

# Lesson

## TEXT Big picture
An architect rarely builds everything alone and often has no formal power over the teams. Good decisions only help when people understand them, agree to them and carry them out. This topic is about that part of the work: talking with the people who are affected, handling the shortcuts of the past, and drawing pictures that others can use. Many technically good designs fail here, not in the technology.

## TEXT Level 1: Basics
Think of the conductor of an orchestra. The conductor plays no instrument during the concert, yet the result depends on whether everyone understands the same piece. The musicians must trust the conductor, the notes must be readable, and old instruments must be repaired in time.

Our example is an insurance company with five teams. They replace an old system for damage claims, in which customers report an accident and wait for their money.

## TABLE Key terms
| Term | Meaning | In the insurance company |
| Stakeholder | Anyone who is affected by the system or decides about it | Claims staff, customers, auditors |
| Influence | Changing decisions without giving orders | Teams adopt a proposal because it helps them |
| Technical debt | Shortcuts that make later work more expensive | Copied rules for calculating claims |
| View | A picture of the system for one kind of question | Which systems hold customer data? |
| Alignment | People work towards the same goal | All teams know why claims come first |

## STEPS Level 2: Working knowledge
A typical week uses all three skills:
1. Listen: find out what the claims staff, the teams and the management worry about.
2. Make the situation visible with one simple diagram and a few numbers.
3. Offer options with their costs, not a finished truth.
4. Get a decision from the person who is responsible for it, and write it down.
5. Help the teams with the first steps, and look at what really happens.
6. Report back to everyone who was asked.

## DIAGRAM The working loop
Listen to people -> Diagram and numbers : make visible
Diagram and numbers -> Options : compare
Options -> Decision : by the owner
Decision -> Teams build : carry out
Teams build -> Debt list : shortcuts noted
Debt list -> Options : feeds
Teams build -> Listen to people : feedback

## TEXT Level 3: Advanced
Resistance usually has a good reason. A team that rejects the new message format may have been left alone with the last standard. Ask for the reason before you argue. Often you learn a fact that improves the design.

Trust is built from small kept promises. It is lost when people learn about a decision only after it was made. So talk to the most affected people before the big meeting. The meeting then confirms a decision instead of starting a fight.

Be open about uncertainty. "I am fairly sure about this, and I am guessing about that" makes you more believable, and it shows where a test is useful.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do I win people for a decision? | Stakeholder communication |
| What do we do about the shortcuts of the past? | Technical debt |
| How do I show a system so that others understand it? | Diagrams and documentation |

## TEXT Level 4: Architect
With five teams, one architect cannot review everything. Those who try become the bottleneck, and the teams stop thinking for themselves. The better way is to give direction and leave room: a few clear principles, a few binding rules for the borders between teams, and freedom inside them.

Stay close to the work. An architect who only draws loses the feeling for what is hard. Read code, join an on-call review, or build a small prototype. But do not take the critical task in the plan, because your calendar will delay it.

## TEXT A design decision
Two of the five teams want a new programming language. Option one: forbid it. Option two: allow every team its own choice. Option three: allow a limited trial on one small service, with clear questions and an end date.

The architect chooses option three together with the teams. Forbidding would cost motivation and perhaps a real advantage. Free choice would leave the company with five sets of tools. After three months, the trial shows whether the gain is worth the training and support. If the company already had such a rule and enough evidence, a clear no with reasons would be fairer than a trial for show.

## LIST Common mistakes
- Presenting a finished solution. People look for errors in it, because they had no part in it. Involve them while the options are open.
- Winning the argument and losing the person. The decision is then carried out half-heartedly. Look for the reason behind the objection.
- Hiding debt to look good. The surprise comes later and is larger. Show it with its cost.
- One picture for everyone. Managers see too much, developers too little. Draw per audience.

## LIST Remember
- A decision works only when people carry it out.
- Ask for the reason before you argue.
- Bring options with costs.
- Talk to the affected people before the meeting.
- Give direction, and leave room inside it.
- Say what you know and what you guess.

# Subtopic: Stakeholder communication

# Lesson

## TEXT Big picture
Stakeholder communication means finding out who is affected by a system, what they need, and giving them what they need to decide. Software projects often fail although the code works, because it solved the wrong problem or because someone important was surprised. In earlier times an architect handed over a thick document and hoped. Today communication goes both ways and runs through the whole project.

## TEXT Level 1: Basics
A good doctor does not begin with Latin words. First comes a question: where does it hurt, and since when? Then the doctor explains in simple words what the choices are and what each means for your life. You decide, with enough knowledge.

An architect does the same. Ask first, translate next, then let the right person decide.

Our example is the insurance company that replaces its old claims system.

## TABLE Key terms
| Term | Meaning | Small example |
| Stakeholder | A person or group with an interest in the system | Claims staff |
| Concern | What this person worries about | "Will I lose my shortcuts?" |
| Interest and influence | How much they care, and how much they can change | Auditor: little interest, high influence |
| Decision owner | The one person who decides in the end | Head of claims |
| Escalation | Taking a conflict to a higher level, openly | Two teams ask the director |
| Facilitation | Leading a talk without pushing a result | Running a workshop |

## CODE First example
The same fact told twice. The first version is true and useless for the head of claims. The second names the effect, the chance and the choice.
```text
To a developer:
  "The claims table has no partitioning and vacuum cannot keep up."

To the head of claims:
  "Opening a claim takes 8 seconds at noon today. At the present
   growth it will take about 20 seconds by autumn, and then your
   staff will handle fewer claims per day. We can fix it in three
   weeks if the new export waits until June. May we do that?"
```

## STEPS Level 2: Working knowledge
How to work with stakeholders in a project:
1. List them. Include those who are often forgotten: operations, security, support, legal, and the people who enter the data.
2. Sort them by interest and influence. Those with much of both need regular talks. Those with little interest and much influence need short, clear news.
3. Ask each group what would make the project a failure for them. This question brings better answers than "what do you want?"
4. Agree on who decides what, before the first conflict.
5. Put the main point first in every message: what you need, by when, and why.
6. After each decision, tell everyone who was asked what became of their input.

## DIAGRAM From concern to decision
Claims staff -> Architect : daily problems
Security -> Architect : risks
Teams -> Architect : effort and limits
Architect -> Options paper : translates
Options paper -> Head of claims : choice with costs
Head of claims -> Decision record : decides
Decision record -> Teams : guides

## TEXT Level 3: Advanced
People often state a position and hide the interest behind it. "We need our own database" is a position. "Last year another team's report stopped our system for a day" is the interest. Positions collide; interests can often be met in several ways. Ask "what would that give you?" until you reach it.

Numbers need care. Give a range and say where it comes from: "three to five weeks, based on two similar changes". A single exact number sounds sure and becomes a promise. Use the same unit for all options, such as money per year or days of delay.

Bad news gets worse with time. Tell it early, with what you know, what you do not know, and when you will know more. Bring a proposal, but do not wait for a perfect one.

Watch for false agreement. Silence in a meeting is not a yes. Ask the quiet ones directly, or talk to them afterwards. A good question is "what would have to be true for this to go wrong?", because it makes doubts a contribution.

## CODE Production example
An options paper as an experienced architect writes it, on one page. It is better than the message above for a larger decision, because it lets the reader compare, names the risk of doing nothing, and asks for one clear decision by a date.
```markdown
# Decision needed by 14 March: how do we move the claims data?

What we need: your choice between A and B. We recommend B.

Why now: support for the old database ends in December.

|                     | A: one weekend     | B: in steps         |
|---------------------|--------------------|---------------------|
| Work for the teams  | 8 to 10 weeks      | 12 to 15 weeks      |
| Claims desk closed  | 2 days             | not at all          |
| If something fails  | back to old system | only one region     |
|                     | on Sunday evening  | is affected         |
| Largest risk        | one attempt only   | two systems for     |
|                     |                    | about 4 months      |

If we do nothing: no security updates from January on.

Who was asked: claims desk, operations, security, finance.
Open point: finance prefers A because it is cheaper.
```

## TABLE This or that
| Aspect | One-to-one talk | Workshop | Written paper | Presentation |
| Good for | Worries and trust | Finding options together | Decisions with details | Direction and motivation |
| Weak at | Reaching many | Quiet people | Quick feedback | Real discussion |
| Leaves a record | No | Partly | Yes | Partly |
| Choose when | A topic is sensitive | Many views are needed | Someone must decide | Many must know |

## TEXT Level 4: Architect
In a large company, decisions depend on trust that was built before. If your first contact with the security team is a request for an exception, it will be hard. Meet the important people when you need nothing.

Make the way of deciding visible. Many conflicts are not about the matter but about who decides. A simple list helps: who proposes, who must be asked, who decides, who is told. Asking someone does not give them a veto; say this openly.

Escalation is a tool and not a defeat, if it is done together. Both sides describe the conflict in one text that both accept, with the options and their costs, and ask the person above for a decision. Going there alone and in secret destroys trust.

Remember those who are not in the room. Customers, future developers and the people on call at night rarely have a voice in the meeting. It is part of your job to give them one.

## DIAGRAM Who takes part in a decision
Architect -> Proposal : writes
Security -> Proposal : is asked
Operations -> Proposal : is asked
Finance -> Proposal : is asked
Proposal -> Head of claims : decides
Head of claims -> Five teams : informs and explains
Head of claims -> Director : open conflicts

## TEXT A design decision
Claims staff refuse the new screens three weeks before the start. Option one: start as planned with training. Option two: postpone for everyone until all wishes are met. Option three: start in one small office, solve the three most painful problems, then go on.

The architect first visits the office and watches the work. The staff type without looking and use shortcuts, and the new screens need the mouse. So the refusal has a reason. The head of claims chooses option three. The old support contract ends in five months, so there is time for a pilot but not for all wishes. If the old system had to be switched off within weeks, option one with extra staff would have been the only way.

## LIST Common mistakes
- Asking only the managers. The system then fails in daily use. Watch the people who do the work.
- Starting with the technology. Listeners lose interest after a minute. Start with the effect and the decision you need.
- Telling everyone everything. Important news drowns. Choose the content for each group.
- Taking silence as agreement. Objections come after the start. Ask directly and early.
- Asking for opinions and never answering. Next time nobody answers. Say what you did with the input and why.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you find the stakeholders? | Who uses, pays, runs, secures and audits it; interest and influence |
| Working | Explain a cache to a manager | Effect, cost and risk, without jargon |
| Advanced | Two departments want opposite things | Interests behind positions, common measure, decision owner |
| Architect | How do you get teams to follow a standard? | Early involvement, benefit, help, exceptions, feedback |

## LIST Remember
- Ask what would make it a failure for them.
- Say the main point first: decision, date, reason.
- Look for the interest behind the position.
- Give ranges and their source, not false precision.
- Bring bad news early.
- Silence is not agreement.
- Make clear who decides before the conflict comes.

# Questions

## THEORY EASY
Why should an architect talk to operations and support staff, and not only to the product owner?
ANSWER: They know what goes wrong with the system in reality: which failures return, what users misunderstand, what is hard to repair at night. These needs, such as useful logs, safe restarts or a way to correct data, rarely appear in the product owner's list. If they are discovered after the start, they are expensive to add.
WHY: Product owners speak for the value of functions. The people who run the system carry the cost of missing qualities, so they must be asked themselves.

## THEORY MEDIUM
What is the difference between a stakeholder's position and their interest? Give an example.
ANSWER: The position is what somebody demands; the interest is why. "We need our own server" is a position. The interest may be that another team's jobs slowed the system down last year. Once the interest is known, there are more solutions, such as guaranteed capacity on a shared platform. Two positions can exclude each other while the interests fit together.
WHY: You find the interest with questions such as "what would that give you?" or "what happened the last time?". Arguing about the position only makes both sides hold on to it.

## MULTIPLE_CHOICE EASY
You write to a director because you need a decision. How should the message begin?
OPTIONS:
( ) With the history of the system, so that the context is clear
( ) With the technical details, so that the decision is well founded
( ) With an apology for the disturbance and a request for a meeting
(*) With the decision you need, the date and your recommendation
ANSWER: Busy readers decide in the first lines whether and how to go on. If the decision, the date and the recommendation come first, the rest can be read as reasons.
WHY: Engineers tend to tell a story in the order in which they discovered it. For a decision, the reverse order works better: result, reasons, details.

## SCENARIO MEDIUM
In a meeting about your design, nobody objects. A week later you hear that two teams have no intention of following it. What went wrong, and what do you do now?
ANSWER: I took silence for agreement. I talk to both teams separately and ask what stops them, without defending the design. If there is a real problem, such as missing time or a case the design does not cover, I change the plan or the design and say that it came from them. If the reasons are weighed and the decision stays, its owner explains it. In future I talk to the affected teams before the meeting and ask each of them there directly for risks.
WHY: Pressure would bring an outward yes and hidden workarounds. People often stay silent because they believe that the decision has already been made.

## SCENARIO HARD
Sales wants a feature for a trade fair in four weeks. Security says that it must not go live without a review, which takes six weeks. Both come to you. How do you proceed?
ANSWER: I look for the interests: sales needs something to show, security wants to prevent that real customer data is at risk. So I ask what must really be live. Perhaps a demonstration with invented data on a separate system is enough, or a start with a few invited customers and without the risky part. In parallel, I ask security which points decide the outcome, so that these can be reviewed first. If a conflict remains, we write the options with their risks on one page, and the person who carries the business risk decides.
WHY: The architect should not accept a security risk in the name of the company. Nor should the architect simply pass the conflict on; the work is to find options that both have not seen yet.

## THEORY HARD
How do you give an estimate to management when much is still uncertain?
ANSWER: I give a range with its reasons, for example "three to six months, based on two similar projects". I name the two or three unknowns that make the range so wide, and propose a short first step that reduces them, with a date for a better estimate. I also say what is not included. When asked for one number, I state how likely it is that we will keep it.
WHY: A single number is heard as a promise. If I only say "it cannot be estimated", others will put in their own number. The uncertainty becomes useful when it leads to a next step.

## SCENARIO HARD
Six weeks before the planned start, you discover that the design cannot reach a promised response time. Nobody else knows it yet. What do you do?
ANSWER: I check the finding quickly with a second person, one or two days at most, and then inform the project lead and the decision owner at once. I say what we know, how sure we are, what it means for users, and when we will know more. I bring first options: a smaller scope, a lower goal for the start, more hardware, or a later date. I do not look for somebody to blame, my own part included, and afterwards we look at why it was found so late.
WHY: Each day of silence removes options. Waiting for a complete solution feels responsible, but it takes the decision away from the people who have to make it.

## SCENARIO MEDIUM
A team ignores the company's standard for logging, although it was decided and announced. How do you react?
ANSWER: I ask the team and look at their code. Often the reason is practical: the standard does not fit their technology, the library is hard to use, or they never heard of it. If the standard has a gap, I improve it. If it is only effort, I help with an example or a pull request and show the benefit, such as errors that can be followed across systems. If there is a good reason, I agree to a written exception with an end date. Only when nothing helps do I take it to the person responsible for both.
WHY: Standards are followed when following them is easier than not following them. Announcing is not the same as introducing.

# Subtopic: Technical debt

# Lesson

## TEXT Big picture
Technical debt is the extra work that a quick or outdated solution causes later. Ward Cunningham chose the comparison with money in 1992, to explain to business people why finished software needed more work: a loan helps you to move faster now, but you pay interest until you pay it back. Without this idea, teams could only say "the code is ugly", which convinces nobody. With it, they can speak about cost.

## TEXT Level 1: Basics
In a kitchen, you can cook quickly and leave the dishes. One evening that is fine. After a week there is no clean pan, and each meal takes twice as long. The dirty dishes are the debt, and the slower cooking is the interest.

Debt is not always a mistake. If guests stand at the door, you cook first and wash later. It becomes a problem when nobody remembers the pile.

Our example is the insurance company. The rule for calculating a claim was copied into three programs because a new law left only two weeks.

## TABLE Key terms
| Term | Meaning | Small example |
| Principal | The work needed to remove the debt | 15 days to unite the rule |
| Interest | The extra work while it is there | 2 extra days for each change |
| Deliberate debt | A shortcut taken knowingly | "We copy it now and unite it in May" |
| Accidental debt | Debt noticed only later | The model did not fit the new product |
| Refactoring | Improving structure without changing behaviour | Moving the rule to one place |
| Hotspot | Code that is complicated and changes often | The claim calculator |

## CODE First example
The simplest useful calculation compares the principal with the interest. If the debt costs two extra days per change and the rule changes ten times a year, paying it back is worth it within a year.
```text
Principal:   15 days, once
Interest:     2 days per change x 10 changes a year = 20 days a year

Paid back after 15 / 20 = 0.75 years, about 9 months

The same debt in a program that changes once a year:
Interest:     2 days a year, paid back after 7.5 years -> leave it
```

## STEPS Level 2: Working knowledge
How a team handles debt in daily work:
1. Write it down when it is created or found: what, where, and what it costs. A normal ticket is enough.
2. Look for the interest. Which changes took longer because of it? Which failures came from it?
3. Rank by interest and risk, not by ugliness.
4. Pay small debts along the way: leave each place a little cleaner than you found it.
5. Plan large ones like features, with a goal and an end.
6. Protect the place with tests first, then change the structure in small steps.
7. Measure whether the work became easier, and tell the people who paid for it.

## DIAGRAM The cycle of debt
Time pressure -> Shortcut : taken knowingly
Shortcut -> Debt list : written down
Debt list -> Interest measured : each change
Interest measured -> Pay back : costs much
Interest measured -> Leave it : costs little
Pay back -> Faster changes : result
Leave it -> Debt list : check again later

## TEXT Level 3: Advanced
Not every old piece of code is debt. A program from 2005 that runs and never changes costs no interest. Good candidates lie where two things meet: the code is complicated, and it changes often. The history of the version control system shows which files change most. This is called hotspot analysis.

Debt exists at several levels. In the code: copies, missing tests. In the architecture: a wrong boundary, a shared database. In the technology: versions without security updates. In the knowledge: only one person understands the calculation. Tools find the first kind well and the second hardly at all, though it is the most expensive. A sign of it is that small features touch many places.

Outdated versions have a special form of interest: nothing for a long time, then very much at once, when a security hole appears and the jump over five versions takes months. Small regular updates cost less in total and carry less risk.

Debt is also paid with people. Teams that fight the same old problem every day lose their motivation, and the experienced ones leave first.

## CODE Production example
An experienced team shows its hotspots with numbers instead of feelings. This command lists the files that changed most in the last year. Together with the size or complexity of each file, it shows where a cleaning pays. It is better than the calculation above alone, because it finds the places first.
```bash
git log --since="12 months ago" --format= --name-only -- '*.java' \
  | grep -v '^$' \
  | sort | uniq -c | sort -rn \
  | head -10
```

## TABLE This or that
| Aspect | Clean up along the way | Planned refactoring | Replace step by step | Rewrite |
| Size | Minutes to hours | Days to weeks | Months | Often years |
| Risk | Very low | Low with tests | Medium | High |
| New features meanwhile | Yes | Yes, a little slower | Yes | Mostly not |
| Choose when | You are there anyway | One place hurts often | The structure is wrong | It is small, or nothing else is possible |

## TEXT Level 4: Architect
For management, "technical debt" is only a picture. Translate it into the goals of the business: how long a new insurance product takes, how often the system fails, what a security hole may cost. "Unite the calculation" is a technical wish. "New products in three weeks instead of eight" is an investment.

Decide how the time is found. A fixed share, for example a fifth of each iteration, is simple and keeps small debts low. Large items need their own place in the plan, with an owner. A separate "debt month" once a year does not work well: the debt grows for eleven months, and the month is the first thing to be cancelled.

Some debt is a good decision. A trial that may be stopped in three months needs no perfect structure. What matters is that somebody decides it, that it is written down, and that there is a date or an event for looking again. Debt that nobody decided is the dangerous kind.

## DIAGRAM Replacing the old calculation in steps
Claims app -> Calculation facade : one entrance
Calculation facade -> Old calculator : most products
Calculation facade -> New calculator : car claims first
New calculator -> Rule tests : protected by
Old calculator -> Comparison : same input
New calculator -> Comparison : same input
Comparison -> Team : reports differences

## TEXT A design decision
The claim rule exists three times. A new product must be ready in four months. Option one: build it as a fourth copy. Option two: rewrite the calculation completely first. Option three: put one entrance in front of the old code, and build only the rules for the new product in a new calculator behind it.

The team takes option three. A fourth copy would save two weeks now and cost them again with the next law. A complete rewrite does not fit into four months. With one entrance, the old products can move later, one by one, with a comparison of both results. If the new product were a trial for one summer, the copy would be the right debt to take.

## LIST Common mistakes
- Calling all code debt that one does not like. The word loses its value. Name the interest, or leave it out.
- Asking for time "to refactor". The answer is no. Show which delay or risk disappears.
- Starting a large cleaning without tests. New errors appear, and the trust is gone. Secure the behaviour first.
- Rewriting everything. The old system goes on changing meanwhile, and the new one never catches up. Replace in steps.
- A debt list with 400 entries. Nobody reads it. Keep the ten most expensive and delete the rest.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Explain principal and interest | One-time cost to fix, repeated cost of leaving it, example |
| Working | How do you find the worst debt? | Often changed and complicated, delays, failures |
| Advanced | Refactor or rewrite? | Risk, tests, steps, features meanwhile |
| Architect | Win management for debt work | Business effect, numbers, plan in steps, proof afterwards |

## LIST Remember
- Debt is a tool when it is taken knowingly and written down.
- Interest decides, not ugliness.
- Old code that never changes costs little.
- Look where complicated code changes often.
- Tests first, then small steps.
- Speak about business effects, not about refactoring.
- Replace in steps instead of rewriting.

# Questions

## THEORY EASY
What do "principal" and "interest" mean in technical debt?
ANSWER: The principal is the one-time work needed to repair the weak place properly. The interest is the extra work it causes as long as it stays, for example two more days for each change, or regular failures. If the interest is high, paying back is worth it soon. If the place is never touched, the interest is close to zero.
WHY: Many lists of debt contain only the principal, "this needs 15 days". Without the interest, nobody can decide whether these days are well spent.

## MULTIPLE_CHOICE EASY
Which piece of code is the best candidate for a refactoring?
OPTIONS:
( ) An old, complicated export that has not been changed for six years
( ) A small, clear class that changes every week
(*) A complicated price calculation that changes every week and often causes errors
( ) A program that will be switched off in two months
ANSWER: High complexity together with frequent changes means high interest: every week the team loses time there and makes mistakes.
WHY: The old export costs nothing as long as nobody touches it. The small class is changed often but easily. The work on the last program would be lost with it.

## THEORY MEDIUM
What is the difference between deliberate and accidental technical debt, and why does it matter?
ANSWER: Deliberate debt is a shortcut that the team knows and accepts, for example a copied rule to meet a legal date. Accidental debt appears without a decision: through lack of knowledge, or because the business changed and a good design no longer fits. Deliberate debt can be planned with an owner and a date. Accidental debt has to be discovered, for example by looking at which changes take unusually long.
WHY: Blame is out of place in both cases. Even a good team has accidental debt, because it understands the problem better at the end than at the beginning.

## THEORY MEDIUM
How does the strangler fig approach replace an old system, and why is it less risky than a rewrite?
ANSWER: An entrance, such as a proxy or facade, is placed in front of the old system. New or moved functions are built behind it in the new system, and the entrance sends those requests there. Step by step, more goes to the new system until the old one can be switched off. Each step is small, can be undone and brings value at once. A rewrite brings value only at the end and must catch up with an old system that keeps changing.
WHY: The approach needs an end. Many replacements stop at 80 percent, and the company then pays for two systems for years. The last, unpopular parts belong in the plan from the beginning.

## SCENARIO MEDIUM
A developer wants two weeks to "clean up" a module. The product owner refuses. How do you help?
ANSWER: I ask the developer what the present state costs: which tickets of the last months took longer because of it, and by how much, or which failures came from it. If there are examples, we translate them: "each new tariff takes eight days, afterwards about three, and five tariffs are planned this year". We also look for a smaller first step that fits into the next tariff. The product owner can then compare it with other work. If we find no cost, the refusal was right, and the cleaning can wait.
WHY: The words "clean up" sound like a matter of taste. The architect helps both sides to speak about effects instead of code quality.

## SCENARIO HARD
Management asks for a complete rewrite of a 15-year-old core system, because "everything is slow and old". What do you answer?
ANSWER: I take the complaint seriously and make it precise: what exactly is slow, the pages, the release, or the time until a new product is ready? Then I look for the causes, which are often a few places. I show the risks of a rewrite: years without visible value, hidden rules that only the old code knows, and an old system that must go on meanwhile. As an alternative I propose to replace it in steps, starting with the part that hurts most, with a visible result within a few months. I name the conditions under which I would support a rewrite, for example a small system with well-known rules or a technology that can no longer be run.
WHY: A plain no would sound like defending the past. The step-by-step way serves the same goal and allows stopping or changing direction after each step.

## THEORY HARD
How do you measure whether paying back technical debt has helped?
ANSWER: I choose the measure before the work, matching the interest that was claimed. If changes were slow, I compare the time for similar changes before and after. If there were failures, I count them and the share of changes that cause problems. If releases were the problem, I look at how often they happen and how long a change needs to reach production. I compare over several months, since single tickets vary a lot, and I report the result to those who gave the time.
WHY: Values such as the number of warnings in a code analysis show activity, not benefit. They can improve while nothing gets faster.

## CODING MEDIUM
You must refactor a claim calculation that has no tests and that nobody fully understands. Show the first step in Java with JUnit 5.
ANSWER: I write characterisation tests: they record what the code does today, not what it should do. I run it with many typical and extreme inputs and store the results as expected values. Only then do I change the structure in small steps and run the tests after each. If a recorded result looks wrong, I ask the experts and correct it separately from the refactoring.
WHY: Without this net, every change of structure is a guess. Correcting suspected errors along the way mixes two things, and afterwards nobody knows which differences were intended.
EXAMPLE:
```java
class ClaimCalculatorCharacterisationTest {
    private final ClaimCalculator calculator = new ClaimCalculator();

    @ParameterizedTest
    @CsvSource({
            // damage, own share, years without claims, result of today's code
            "1000.00, 150.00, 0, 850.00",
            " 100.00, 150.00, 0,   0.00",
            "1000.00, 150.00, 9, 892.50"
    })
    void keepsTodaysResult(BigDecimal damage, BigDecimal ownShare, int years, BigDecimal expected) {
        assertEquals(expected, calculator.payout(damage, ownShare, years));
    }
}
```

# Subtopic: Diagrams and documentation

# Lesson

## TEXT Big picture
Diagrams and documentation carry knowledge about a system to people who were not there when it was built. Code shows every detail but not the overview, the reasons or what lies outside it. In the past, teams wrote thick documents that were out of date on the first day; as a reaction, some wrote nothing. The useful way is between the two: a few pictures and short texts, each for a known reader and a known question, kept next to the code.

## TEXT Level 1: Basics
Think of maps. A map of the world, a map of the city and the plan of a building show the same place at different distances. Nobody wants all of them on one sheet. For each question you take the right one, and each has a legend.

The C4 model by Simon Brown brings this idea to software. It has four levels: system context, containers, components and code. You zoom in only as far as somebody needs it.

Our example is the claims system of the insurance company.

## TABLE Key terms
| Term | Meaning | Small example |
| System context | The system as one box, with people and other systems | Claims system and bank |
| Container (C4) | A separately running program or data store | Web app, API, database |
| Component | A larger part inside a container | Claim calculation |
| Dynamic view | The order of steps for one case | Reporting an accident |
| Deployment view | What runs where | Two servers in Frankfurt |
| Legend | What the shapes, lines and colours mean | Dashed line: asynchronous |
| Diagrams as code | Pictures made from text files | Mermaid, PlantUML, Structurizr |

## CODE First example
A context diagram as text in the language Mermaid. The file lies in the repository, and many tools draw it directly. The important part is the text on the arrows: without a verb, a line says only that two things have something to do with each other.
```text
flowchart LR
  customer([Customer])
  staff([Claims staff])
  claims[Claims system]
  bank[Bank]
  customer -->|reports an accident| claims
  staff -->|checks and approves| claims
  claims -->|orders payments, daily file| bank
```

## STEPS Level 2: Working knowledge
How to make a diagram that helps:
1. Write down the reader and the question: "New developer: where does a claim go after it is reported?"
2. Choose one level. Do not mix servers, classes and departments in one picture.
3. Draw the boxes with name, kind and task: "Claims API, Java, checks and stores claims".
4. Label each arrow with a verb, and with the technology if it matters.
5. Leave out what does not help with the question. Around ten boxes are plenty.
6. Add a title, a legend and a date.
7. Test it: give it to somebody who does not know the system, and let them explain it to you.

## DIAGRAM Container view of the claims system
Customer -> Web app : reports accident
Web app -> Claims API : HTTPS, JSON
Claims API -> Claims database : stores
Claims API -> Photo storage : saves pictures
Claims API -> Message broker : claim approved
Message broker -> Payment job : starts
Payment job -> Bank : orders payment

## TEXT Level 3: Advanced
Documentation serves four different needs, and a page that mixes them serves none. The framework Diátaxis names them. A tutorial leads a beginner through a first success. A how-to guide solves one task. A reference lists facts completely. An explanation gives the background and the reasons. Ask which one your reader needs now.

Outdated documentation is worse than none, because people trust it. There are three ways to keep it true. Generate what can be generated, such as API references and database schemas. Keep the rest in the repository, so that it is changed in the same pull request as the code. And check in the build what can be checked, for example links, or whether each service in the code appears in the overview.

Do not document what changes daily. Class diagrams are out of date after a week, and the development environment can draw them on demand. Write down what the code cannot say: reasons, borders, rules between systems, and what must never happen.

Diagrams can also give too much away. A complete picture with addresses, versions and open ports helps an attacker. Keep such details in a protected place.

## CODE Production example
One page per system, short enough to be read and kept up to date. This is the start page of the claims system as an experienced team writes it. It is better than the single diagram, because it answers the first questions of a new colleague and of the person on call, and it names an owner.
```markdown
# Claims system

Takes accident reports from customers and pays approved claims.
Owner: team Claims. Channel: #claims. On call: see the rota.

## Overview
See `context.mmd` (who uses it) and `containers.mmd` (what runs).

## Goals, in order
1. No payment twice.  2. A claim is saved within 2 seconds.
3. New products within 3 weeks.

## Good to know
- The bank accepts one file per day, at 17:00. Late claims wait.
- Approved claims are never changed. A correction is a new entry.

## Where to find things
- Why it is built this way: `adr/`
- How to run it on your computer: `how-to/run-locally.md`
- What to do when payments stop: `how-to/payments-stopped.md`
- API reference: generated from the code at every release

Last checked: 2026-05-12
```

## TABLE This or that
| Aspect | Drawing tool | Diagrams as code | Whiteboard photo | Generated from code |
| Effort | Medium | Medium at first | Very low | None after the setup |
| Layout | Full control | Limited | Free | Automatic, often crowded |
| Changes visible in review | Hardly | Yes | No | Not needed |
| Stays true | Only with discipline | More likely | No | Yes |
| Choose when | Slides for a large audience | Lasting views near the code | Thinking together | Reference and schemas |

## TEXT Level 4: Architect
With forty systems, the single diagram is no longer the problem. People need to find the right one, and the pictures must fit together. Agree on a few things for everyone: the levels, the shapes, the start page and the place. With a model as the source, as in Structurizr, one change of a name appears in all views.

Look at documentation as a product with a cost. Each page must be kept up to date by somebody. Delete pages that nobody reads; the number of readers and the date of the last check show which. An architect who deletes twenty old pages often helps more than one who writes five new ones.

Pictures also lead decisions. What is not in the picture is not discussed. If the picture shows only boxes and no data flow abroad, the question of data protection does not come up. So choose the views by the risks: for a security talk, draw where the trust changes; for a cost talk, draw what runs all day.

## DIAGRAM Documentation that stays true
Pull request -> Code : changes
Pull request -> Diagram files : same change
Code -> API reference : generates
Diagram files -> Docs site : builds
API reference -> Docs site : builds
Build check -> Pull request : missing service, links
Docs site -> New colleague : first week
Docs site -> Person on call : how-to guides

## TEXT A design decision
Five teams have documents in three wikis, and most are out of date. Option one: hire someone to rewrite everything. Option two: move all documents into the repositories. Option three: agree on one start page per system in the repository, delete old pages without readers, and leave only common subjects in one wiki.

They choose option three. A rewritten collection would be out of date again within a year, since the cause remains. Moving everything would also move the rubbish. One page per system is written within a day, and the person on call uses it at once, so it is noticed when it is wrong. For a product that is certified by an authority, complete formal documents would be needed in addition.

## LIST Common mistakes
- One picture with everything. Nobody can read it. Draw one view per question.
- Arrows without words. Each reader imagines something else. Add a verb.
- Colours and shapes without a meaning. Readers search for one. Add a legend or remove them.
- Writing everything at the end of the project. The reasons are forgotten, and there is no time. Write with each change.
- Pages without an owner. They become old, and nobody dares to delete them. Name a team and a date of the last check.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What are the levels of C4? | Context, container, component, code, and their readers |
| Working | Draw the system you work on | Clear level, named arrows, outside systems |
| Advanced | How do you keep documents true? | Generate, same pull request, checks, delete |
| Architect | What must be documented, what not? | Reasons, borders and risks; not what code shows |

## LIST Remember
- First the reader and the question, then the picture.
- One level per diagram.
- Every arrow has a verb.
- A container in C4 is a running program or a data store, not a Docker container.
- Document reasons and borders, not what the code shows.
- Change text and code in the same pull request.
- Deleting old pages is part of the work.

# Questions

## MULTIPLE_CHOICE EASY
What is a "container" in the C4 model?
OPTIONS:
( ) A Docker container that runs an application
(*) A separately running application or data store, such as a web app or a database
( ) A package of related classes inside a program
( ) A group of systems that belong to one department
ANSWER: In C4, a container is something that must run for the system to work, for example a web application, an API or a database. It says nothing about how it is packaged.
WHY: The word is older than the wide use of Docker in this sense and causes many misunderstandings. Related classes inside a program would be a component.

## THEORY EASY
Why should every arrow in an architecture diagram have a label?
ANSWER: A bare arrow says only that two boxes have something to do with each other. The reader cannot see whether data is sent, a call is made or one part depends on the other, nor who starts it. A short verb phrase such as "sends approved claims, daily file" answers this and shows whether the connection is direct or delayed.
WHY: The direction is ambiguous too: some people draw the flow of data, others the direction of the call. With a verb, the arrow can be read as a sentence.

## THEORY MEDIUM
What is the difference between a structural view and a dynamic view? When do you use each?
ANSWER: A structural view shows which parts exist and how they are connected, for example a container diagram. A dynamic view shows what happens in one case, step by step, for example a sequence diagram for "customer reports an accident". I use the structural one for overview and responsibilities, and the dynamic one when order, waiting or failure matter, such as in a payment or a login.
WHY: Many errors in distributed systems are visible only in the dynamic view, for example a user who waits for five calls in a row. Draw it for the few important or risky flows, not for all.

## THEORY MEDIUM
What are the advantages and disadvantages of "diagrams as code"?
ANSWER: The picture is a text file in the repository. So it is versioned, reviewed in the same pull request as the code, and can be changed without a special program; tools can create several views from one model. The disadvantages are limited control over the layout, a small learning effort, and pictures that quickly look crowded with many boxes. For slides in front of a large audience, a drawing tool is often better.
WHY: The format alone does not keep a diagram true. It only makes it easy to change it together with the code; the habit has to come from the team.

## SCENARIO MEDIUM
You have 30 minutes to explain a system to a new developer, a security auditor and a manager, in one meeting. How do you prepare?
ANSWER: I ask each beforehand what they need to know at the end. I start with one context diagram, because all three need it: who uses the system, and which others does it talk to? Then I show two short views from it: the path of customer data with the places where the trust changes for the auditor, and one typical flow for the developer. For the manager I name purpose, state and largest risk in the first two minutes. Details follow in separate talks.
WHY: One detailed diagram would lose two of the three. The common picture gives them shared words for later talks.

## SCENARIO HARD
An outage lasted three hours. One reason was that the diagram on the wiki showed a server that had been replaced a year ago. What do you change?
ANSWER: I do not simply ask people to be more careful. I look at which information the people on call really used and where it can be created automatically: the list of running systems from the infrastructure code or from tracing, not from a drawing. What remains by hand moves into the repository next to the code, with an owner. The instructions for failures are tried out in a regular exercise, because use is the best test. I delete the old page, and search for others that have the same problem.
WHY: A rule such as "update the diagrams" was probably there already. Lasting improvement comes from fewer pages kept by hand and from pages that are used.

## THEORY HARD
What should be documented about an architecture, and what should deliberately not be?
ANSWER: I document what the code cannot say: purpose and goals of the system, its borders and neighbours, the important decisions with their reasons, rules that hold across several systems, and what to do in case of failure. I do not document by hand what can be read or generated from the code: class structures, lists of fields, API references. I also leave out what changes weekly. For every page there must be a reader who would miss it.
WHY: Each page has a running cost, and one wrong page damages the trust in all others. In regulated fields, laws or standards can demand more, and then this is a requirement like any other.

## SCENARIO HARD
Forty teams draw their systems in forty different ways. Management wants an overview of the whole landscape. How do you go about it without a year of paperwork?
ANSWER: I start with the questions that the overview must answer, for example "what fails when system X fails?" or "where is personal data?". From these follow the few facts each team must provide: name, purpose, owner, neighbours, kind of data. The teams keep them as a small file in their repository, checked by the build, and the overview is created from the files. Observed connections from tracing or gateways show gaps. I begin with five teams and one question, show the benefit, and then widen it. Inside their systems, the teams may draw as they like.
WHY: A central team that draws the whole landscape by hand produces a poster that is out of date when it is printed. Teams give good data when they get something back, such as help during failures.
