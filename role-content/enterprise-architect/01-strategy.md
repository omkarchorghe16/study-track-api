# Topic: Strategy

# Lesson

## TEXT Big picture
A strategy says where a company wants to go and what it will not do. Enterprise architecture makes sure that processes, data and technology can go there too. Without this connection, each department buys what helps it most today. After ten years there are hundreds of systems, most of the money goes into keeping them alive, and a new product takes a year. The enterprise architect looks at the whole: what must the company be able to do, what does it have, what is missing, and in which order does it make sense to change it?

## TEXT Level 1: Basics
Think of a city. No one designs each house. But somebody has to know where the city wants to grow, where the roads are full, which old bridge must be replaced, and that the new school needs a water pipe. The city planner does not build. They make sure that the many builders together create a city and not a heap of houses.

Our example runs through this whole role: an insurance group that arose from three companies. It has 4,000 employees and 320 applications, three of nearly everything. Its strategy says: "One group, simple products, claims settled within two days."

## TABLE Key terms
| Term | Meaning | In the insurance group |
| Strategy | Direction and deliberate limits | Claims within two days |
| Business capability | What the company must be able to do | Settle claims |
| Baseline | How it is today | Three claims systems |
| Target architecture | How it should be | One claims platform |
| Portfolio | All applications and projects together | 320 applications, 45 projects |
| Alignment | Money and work follow the strategy | Projects sorted by aim |

## STEPS Level 2: Working knowledge
From the strategy to the plan:
1. Read the strategy and ask the board what it means in practice. What would we stop doing?
2. Draw a map of the capabilities on one page.
3. Mark the few capabilities on which the strategy depends.
4. Judge how good they are today: process, people, data, technology.
5. Describe the target for these, not for everything.
6. Look at the applications: which support them, which are double, which are only old?
7. Derive steps, each with a benefit of its own.
8. Check twice a year whether money and strategy still fit together.

## DIAGRAM From strategy to change
Strategy -> Capability map : what matters most?
Capability map -> Current state : how good today?
Capability map -> Target state : how good needed?
Current state -> Gaps : compare
Target state -> Gaps : compare
Gaps -> Portfolio : keep, change, stop
Portfolio -> Roadmap : steps with benefit
Roadmap -> Strategy : results, new insight

## TEXT Level 3: Advanced
Strategies are often vague: "customer-focused, digital, efficient". Nobody can decide anything with that. Ask for the choice behind it: "If speed and lowest cost conflict in claims, which wins?" The answer is worth more than twenty pages.

The strategy that counts is the one that the budget shows. If 80 percent of the money goes into keeping old systems alive, then this is the real strategy, whatever the slides say. Showing this figure is often the most effective contribution of an architect.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| What must the company be able to do, and where are we weak? | Business capability |
| Where are we, where do we want to be, what lies between? | Current and target state |
| Which applications and projects deserve money? | Portfolio |
| Do daily decisions still follow the strategy? | Alignment |

## TEXT Level 4: Architect
You influence without giving orders. So the work must be useful to those who decide: the board needs one page, a department head an answer to "why not my project?". A complete model of the company that nobody uses is a hobby.

Architecture can also change the strategy. If claims data from three companies cannot be joined, the promise "two days" is not possible this year. Say it early, with a way out. That is not disturbing the strategy but making it real.

## TEXT A design decision
The board wants "one group" and asks where to begin. Option one: merge all systems, beginning with the oldest. Option two: begin with claims. Option three: begin with the internal functions, such as payroll and purchasing.

You recommend option two. The strategy promises claims within two days, and customers notice it. The oldest systems are not the most important ones. Internal functions would be easier but change nothing for customers. However, claims needs common customer numbers, so this small piece of groundwork comes first. If the aim were mainly to save costs within a year, option three would be better.

## LIST Common mistakes
- Beginning with technology. The result is modern and useless. Begin with what the company must be able to do.
- Modelling everything in the same depth. It is never finished. Go deep only where the strategy needs it.
- Drawing a target and no way there. It stays a picture. Plan steps with their own benefit.
- Taking the strategy as fixed. It changes. Check twice a year.

## LIST Remember
- Strategy means choosing, also what not to do.
- Capabilities connect business and technology.
- The budget shows the real strategy.
- Go deep only where it matters.
- Each step must be useful by itself.
- Architecture may contradict the strategy, with reasons.

# Subtopic: Business capability

# Lesson

## TEXT Big picture
A business capability describes what a company must be able to do, independently of who does it, how, and with which system. "Settle claims" is a capability. Departments are reorganised, processes improved and systems replaced, but an insurer must settle claims in thirty years too. This stability makes capabilities a good common language. Without it, the business talks about departments and IT about system names, and nobody can say whether the money goes to the right place.

## TEXT Level 1: Basics
A restaurant must be able to buy, cook, serve and take payment. It does not matter whether one person does it or twenty, with a notebook or a tablet. If guests complain, you ask: which of these abilities is weak? And if you want to become known for quick lunches, you know which must become excellent: cooking and serving, not buying wine.

Our example is the insurance group formed from three companies.

## TABLE Key terms
| Term | Meaning | Small example |
| Capability | What we must be able to do | Settle claims |
| Process | How it is done, step by step | Report, check, pay |
| Capability map | All capabilities on one page | About 20 at the top level |
| Level 1, level 2 | Coarse and finer division | Claims, then check cover |
| Maturity | How well we can do it | 2 of 5 |
| Heat map | The map with colours | Red: important and weak |
| Value stream | The way to a result for the customer | From accident to payment |

## CODE First example
A part of the map, as text. The names are nouns and verbs of the business, without departments or systems. The two figures are the beginning of every discussion: how important is it for the strategy, and how good are we?
```text
                                      Important   Good today
                                      (1 to 5)    (1 to 5)
Customer and sales
  Advise customers                        4           3
  Create an offer                         4           4
Contracts
  Manage contracts                        3           3
  Collect premiums                        2           4
Claims
  Take in a claim                         5           2    <- gap 3
  Check cover                             5           2    <- gap 3
  Pay out                                 4           4
Company
  Pay employees                           1           3    good enough
```

## STEPS Level 2: Working knowledge
How to create and use a map:
1. Take a map of the industry as a starting point. Do not invent everything yourself.
2. Collect with the business what the company must be able to do. 15 to 25 entries at the top level are enough.
3. Check each name: does it contain a department, a system or a project? Then rename it.
4. Write one sentence for each, and what does not belong to it.
5. Divide further only where you need it, usually to level 2 or 3.
6. Name one person from the business for each.
7. Judge importance with the board, and quality with those who work in it.
8. Connect applications, costs and projects with it.
9. Use it: in the budget, in the choice of projects, in mergers.

## DIAGRAM What a capability connects
Strategy -> Settle claims : makes it important
Settle claims -> People and skills : needs
Settle claims -> Process : is carried out by
Settle claims -> Information : needs
Settle claims -> Applications : is supported by
Applications -> Costs : cause
Costs -> Strategy : does money fit?

## TEXT Level 3: Advanced
A capability is not a process. The process describes an order: first this, then that. The capability is a building block that several processes use. "Check identity" is needed for a new contract, a claim and a change of address. If each process has its own solution for it, the map shows it.

Nor is it a department. If the map looks like the organisation chart, something has gone wrong. The test: would it still be right after the next reorganisation?

The judgement is delicate. If the head of a department judges their own capability, it is "good, but needs money". Therefore use facts: duration, error rate, complaints, cost per case. In our example, "check cover" takes six days, and the aim is two.

Importance means importance for the strategy and not for daily life. Paying salaries is vital, but no customer chooses an insurer because of it. It must be reliable and cheap. Only a few capabilities deserve to be excellent. If all of them are marked as important, nobody has chosen.

Two capabilities with the same name can be different. The three companies all have "manage contracts", but one sells to private people, one to factories. Examine whether the difference is real or only history, before you merge them.

## CODE Production example
An experienced architect keeps the map as data and calculates from it. It is better than a coloured slide, because gap, cost and number of applications stand side by side, and it brings out contradictions: much money where it matters little, and little where the strategy depends on it.
```python
from dataclasses import dataclass


@dataclass(frozen=True)
class Capability:
    name: str
    importance: int  # for the strategy, 1 to 5
    quality: int     # today, 1 to 5, based on measured facts
    applications: int
    cost: float      # million euros a year
    change: float    # of this, money for improvement

    @property
    def gap(self):
        return max(self.importance - self.quality, 0)


CAPABILITIES = [
    Capability("Take in a claim", 5, 2, 9, 3.1, 0.2),
    Capability("Check cover", 5, 2, 7, 2.4, 0.1),
    Capability("Create an offer", 4, 4, 11, 4.0, 1.9),
    Capability("Collect premiums", 2, 4, 6, 2.2, 0.8),
    Capability("Pay employees", 1, 3, 3, 0.9, 0.4),
]

all_change = sum(c.change for c in CAPABILITIES)
for c in sorted(CAPABILITIES, key=lambda c: -c.gap):
    share = c.change / all_change
    note = ""
    if c.gap >= 2 and share < 0.10:
        note = "large gap, hardly any money"
    elif c.gap == 0 and share > 0.10:
        note = "good enough, why so much money?"
    print(f"{c.name:<18} gap {c.gap}  apps {c.applications:>2}  "
          f"change {c.change:.1f}m ({share:>3.0%})  {note}")
```

## TABLE This or that
| Aspect | Capability | Process | Department | Application |
| Answers | What must we be able to do? | How does it run? | Who does it? | With what? |
| Stable for | Decades | Years | Months to years | 5 to 15 years |
| Example | Check cover | Steps of the check | Claims department | Claims system A |
| Choose when | Strategy, investment, merger | Improving a course | Responsibility | Technology, cost |

## TEXT Level 4: Architect
The map is a means for better conversations. The best moment is the one in which a board member points at a red field and asks: "Why does so little money go there?" If this never happens, the map is only a poster.

Do not aim for perfection. A map that is 80 percent right after four weeks and used in the next budget round is worth more than a complete one after a year. Discussions about names can go on for ever; end them with a definition and a date for the next review.

In mergers the map shows its full value. Lay the three companies side by side for each capability: who does it best, what does it cost, how different is it really? Then the discussion is no longer "our system or yours?" but "which capability do we need?".

Capabilities also help to decide between building, buying and handing over. What is important and special deserves your own people. What is necessary but the same everywhere can be bought. The map thus directs not only IT but also skills and partners.

Keep the judgement alive. Quality and importance change, the names hardly do. Check the figures once a year, with the owners, in an hour each.

## DIAGRAM One capability in three companies
Settle claims -> Company A : 5 days, 90 euros
Settle claims -> Company B : 9 days, 60 euros
Settle claims -> Company C : 6 days, 140 euros
Company A -> Comparison : facts
Company B -> Comparison : facts
Company C -> Comparison : facts
Comparison -> Common target : 2 days, 70 euros
Common target -> Investment decision : board

## TEXT A design decision
The board has money for two larger projects. Proposals exist for "create an offer", "collect premiums" and "take in a claim". Option one: the loudest department wins. Option two: distribute it evenly. Option three: decide by the gap in the capabilities important for the strategy.

You recommend option three: "take in a claim" and "check cover". No proposal exists for the second, because nobody complained loudly; the map shows the gap. "Create an offer" is already good. You add that the head of sales will be disappointed, and agree with them on what would make their capability important next year. If a law forced a change in collecting premiums, this would come first, regardless of the gap.

## LIST Common mistakes
- Copying the organisation chart. The map is out of date after the next reorganisation. Name what is done, not who does it.
- Going down to level 5 everywhere. It takes a year and nobody reads it. Go deep only where a decision is due.
- Marking everything as important. The map says nothing. Allow at most a quarter to be "very important".
- Judging by feeling. It becomes a popularity contest. Use duration, errors and cost.
- Creating it without the business. It is seen as an IT drawing. Let the business name its owners.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Capability or process? | What against how, stability, example |
| Working | How do you create a capability map? | Industry model, top level, definitions, owners |
| Advanced | How do you judge quality fairly? | Facts, comparison, aim, not self-assessment only |
| Architect | How does the map help after a merger? | Compare side by side, real differences, decision |

## LIST Remember
- Capabilities say what and not how, who or with what.
- They outlive departments and systems.
- One page is enough to begin.
- Few of them deserve excellence.
- Judge with measured facts.
- Look for contradictions between gap and money.
- A map that nobody uses for a decision is decoration.

# Questions

## THEORY EASY
What is the difference between a business capability and a business process?
ANSWER: A capability says what the company must be able to do, for example "check cover". A process says how something is carried out in steps, for example "from the report of an accident to the payment". One process uses several capabilities, and one capability is used by several processes. Capabilities stay stable for a long time, while processes are changed often.
WHY: The difference is useful: gaps and investments are discussed with capabilities, waiting times and hand-overs with processes.

## MULTIPLE_CHOICE EASY
Which name is a well-formed business capability?
OPTIONS:
( ) Claims department South
( ) Introduction of the new claims system
(*) Settle claims
( ) ClaimsPro 7
ANSWER: It names something that the company must be able to do, without a department, project or product. It would still be right after a reorganisation and after a new system.
WHY: The other answers are an organisational unit, a project and an application. They belong in other lists that are connected with the capability.

## THEORY MEDIUM
How do you judge how good a capability is, without only repeating the opinion of its manager?
ANSWER: I take measured facts: duration, share of errors, complaints, cost per case, and dependence on single people. I compare them with the target of the strategy and, where possible, between companies or with figures of the industry. I look separately at people, process, information and technology, because the weakness often does not lie in the system. The manager comments on the result; differences are discussed openly.
WHY: Without a target, "3 of 5" says nothing. Six days for a check may be fine or a disaster, depending on what has been promised to customers.

## THEORY MEDIUM
What is the difference between a capability map and a value stream, and how do you use them together?
ANSWER: The map shows all abilities side by side, without an order. A value stream shows the way to a result for the customer, such as "from accident to payment", in a few stages. If you lay capabilities under the stages, you can see which one slows the way down or is missing. So the value stream gives the reason why a gap matters, and the map shows who else uses the same ability.
WHY: Improving a capability without looking at the stream can bring nothing: if the check becomes faster, but the file then waits a week, the customer notices nothing.

## SCENARIO MEDIUM
In the workshop, the participants have been arguing for an hour whether it should be called "customer care" or "customer service". How do you go on?
ANSWER: I ask both sides for two examples of what belongs to it and what does not. Often it turns out that they mean the same thing, or that there are two different abilities. I write down a sentence as a definition and propose one name as provisional, with a date for review in three months. Then I bring us back to the question for which we need the map, for example the budget. A name is good enough if nobody misunderstands it in a decision.
WHY: The argument about the word often hides one about responsibility. If so, it should be named and settled separately, not in the naming of the box.

## SCENARIO HARD
You present the heat map. The head of sales is angry that "create an offer" is not among the priorities, and questions the whole method. How do you react?
ANSWER: I take the objection seriously and check it: is a fact wrong, for example the duration of an offer? If so, I correct it at once. If the figures are right, I explain the reason: the capability is important and already good; the gap is larger in claims, and the strategy promises claims within two days. I say what would change this, for example new competitors or a different strategy. I also point out that good does not mean "no money", since operation and small improvements continue. I hold such a talk before the meeting where possible.
WHY: Priorities always disappoint somebody. The method is accepted if its facts are open and the same rule applies to everyone, also when it hits IT.

## THEORY HARD
How far should you break down a capability map, and what do you do with very different parts of a company?
ANSWER: As far as a decision needs it. The top level serves the strategy, level 2 the investments, level 3 the choice of applications in a certain area. I go deeper only in areas where something is to be changed. For different parts of a company, I keep the top level common and allow differences below it. I examine each difference: does it come from the customers or the law, or only from history? Real ones stay visible, historical ones become candidates for unification.
WHY: A forced common map hides real differences and leads to a system that suits nobody. Separate maps, on the other hand, prevent any comparison.

## CODE_OUTPUT MEDIUM
What does this Python program print?

```python
capabilities = {
    "Take in a claim": (5, 2),
    "Create an offer": (4, 4),
    "Pay employees": (1, 3),
    "Check cover": (5, 2),
}
gaps = {name: max(need - today, 0) for name, (need, today) in capabilities.items()}
print(max(gaps.values()))
print([name for name, gap in gaps.items() if gap == 0])
print(sorted(name for name, gap in gaps.items() if gap >= 2))
```
ANSWER: It prints `3`, then `['Create an offer', 'Pay employees']`, and then `['Check cover', 'Take in a claim']`. "Pay employees" is better than it needs to be, so the difference would be negative; `max` turns it into 0.
WHY: Better than necessary is a hint too: perhaps money can be saved there. For this you would look at the difference without `max`.

# Subtopic: Current and target state

# Lesson

## TEXT Big picture
The current state describes how processes, applications and data work together today. The target state describes how they should look in a few years so that the strategy is possible. Between the two lie the gaps, and from these come the steps. Without a current state, plans are built on wishes. Without a target, each project improves something, but not in the same direction. The art is to describe both just precisely enough: many companies have spent years recording the present and never reached the future.

## TEXT Level 1: Basics
You want to rebuild a house in which you live. You need the present plan: where are the pipes, which walls carry the load? You need a picture of what it should be. And you need an order of work in which there is always a kitchen and a bathroom.

You do not need a list of every nail.

Our example is the insurance group with three claims systems, which wants to settle claims within two days.

## TABLE Key terms
| Term | Meaning | Small example |
| Current state (baseline, as-is) | How it is today | 3 claims systems |
| Target state (to-be) | How it should be | 1 platform, common rules |
| Gap | Difference between the two | No common customer number |
| Transition state | A stable stage in between | Company B on the platform |
| Work package | A bundle of changes | Introduce customer number |
| Constraint | What cannot be changed | Contract until 2028 |
| Time horizon | How far the target reaches | 3 years |

## CODE First example
A gap analysis as a table. Each row compares one aspect. The last column names what must be done, or says honestly that nothing needs to be done. The row "keep" is important: a target that changes everything is rarely right.
```text
Aspect           Today                    Target in 3 years      Gap
---------------  -----------------------  ---------------------  ---------------------
Taking a claim   by phone and letter,     online first, phone    new entry, 1 process
                 3 ways                   as well
Claims systems   A, B, C                  one platform           move B and C, end A
Customer number  3 different              one for the group      introduce it FIRST
Check of cover   by hand, 6 days          70% automatic          rules, contract data
Payment          central, 1 day           the same               none - keep
Skills           2 people know system A   team for platform      training, hand-over
```

## STEPS Level 2: Working knowledge
How to work out both states:
1. Name the decision for which you need the picture. This sets borders and depth.
2. Record the present: main applications, data flows, costs, owners, known pains. Two to four weeks.
3. Check it with people who work with it, and with data such as interface logs.
4. Describe the target from the strategy: first principles and abilities, then parts.
5. Work out two or three variants of the target, and choose with the business.
6. Compare aspect by aspect, and list the gaps.
7. Look for dependencies: what must come first?
8. Define stable stages in between, each with a benefit.
9. Review the target every half year.

## DIAGRAM Stages between today and the target
Today: 3 systems -> Stage 1 : common customer number
Stage 1 -> Stage 2 : online entry for all
Stage 2 -> Stage 3 : company B on platform
Stage 3 -> Target: 1 platform : C moves, A ends
Stage 1 -> Benefit 1 : one view of customer
Stage 2 -> Benefit 2 : faster start
Stage 3 -> Benefit 3 : one system less

## TEXT Level 3: Advanced
The present state is always out of date and never complete. That is fine. 80 percent, with honest marks at the uncertain places, is enough for most decisions. What must be right are the connections of the parts that you want to change. There, look into the logs and not only at old diagrams. Usually you find interfaces that nobody knew of.

The target is a direction and not a construction plan. The further away, the coarser it should be. For the next twelve months you can name products and dates, for year three only abilities and borders. Whoever draws year five in detail will have to redraw it.

Stages in between deserve the most care. In them the company lives for months or years. Each must be stable, so that one could stop there. If after stage two the money runs out, the group must not be worse off than before. That is the test for each stage.

Transitions cost extra: bridges between old and new, double operation, training. These costs appear in neither of the two pictures and are therefore often forgotten in the calculation.

Not every gap has to be closed. Some are cheaper to live with. Ask of each: what would happen if we did nothing? A gap without a consequence is only a difference.

## CODE Production example
An experienced architect records gaps with dependencies and lets a program work out the order. It is better than a list sorted by importance, because it shows what can start at the same time, and it reports circles that nobody would see in a table of thirty rows.
```python
from graphlib import CycleError, TopologicalSorter

# work package -> what must be finished before it
NEEDS = {
    "common customer number": set(),
    "rules for cover as data": set(),
    "online entry": {"common customer number"},
    "company B on the platform": {"common customer number", "rules for cover as data"},
    "company C on the platform": {"company B on the platform"},
    "switch off system A": {"company C on the platform", "archive of old claims"},
    "archive of old claims": set(),
}


def waves(needs):
    """Packages of one wave do not depend on each other and may run in parallel."""
    sorter = TopologicalSorter(needs)
    try:
        sorter.prepare()
    except CycleError as error:
        raise ValueError(f"these wait for each other: {' -> '.join(error.args[1])}") from error
    while sorter.is_active():
        ready = sorted(sorter.get_ready())
        yield ready
        sorter.done(*ready)


for number, wave in enumerate(waves(NEEDS), start=1):
    print(f"Wave {number}: {', '.join(wave)}")
```

## TABLE This or that
| Aspect | Present first | Target first | Both in short rounds |
| Strength | Realistic, knows the traps | Free thinking, quick direction | Learns early |
| Danger | Endless recording, old ways of thinking | Wishes without ground | Needs discipline |
| Duration to first result | Months | Weeks | Weeks |
| Choose when | Replacing something critical | New business, little legacy | Most cases |

## TEXT Level 4: Architect
The target state is a political document. It says which of three systems survives, and thus also whose work continues. So choose it by open criteria together with those concerned, and do not announce it. If company A's system wins, somebody from company B should have been at the table.

Do not mistake the target for a promise. It is the best present assumption. New laws, purchases and offers change it. What counts is that everyone knows the current version and that changes are made knowingly. A target that has not been changed in three years was probably never used.

Beware of the "big jump". The larger the distance between two stages, the more is based on assumptions. If a stage lasts longer than a year, cut it. If a stage shows no benefit, ask why it should be a stage at all.

And show the present honestly. If two people are the only ones who know system A, this belongs in the picture just as much as the technology. Many targets have failed not because of systems but because the people for the change were needed to run the old world.

## DIAGRAM Checking the target again and again
Strategy -> Target state : gives the direction
New law or purchase -> Target state : changes assumptions
Target state -> Next stage : 6 to 12 months
Next stage -> Work packages : planned exactly
Work packages -> Real result : measured
Real result -> Current state : new picture
Current state -> Target state : review each half year

## TEXT A design decision
One claims platform: which one? Option one: extend system A, the largest. Option two: a new standard product for all. Option three: keep three systems and put a common layer on top.

You compare with the business. Option three is the quickest, but it keeps three systems and their costs for ever. Option one relies on technology that two people know. You recommend option two, with the common layer as the first stage: it gives customers one entry after nine months and later hides the change of the systems behind it. If company C were to be sold in two years, you would not move it at all, and option three would be enough for it.

## LIST Common mistakes
- Recording the present for a year. When it is finished, it is old. Set a time limit and a purpose.
- A target without stages. Nobody knows what happens on Monday. Plan stable steps.
- Forgetting the costs of transition. The budget is exceeded. Calculate bridges and double operation.
- Closing every gap. Money goes into differences without consequence. Ask what happens if nothing is done.
- Drawing the target in the IT office. The business does not recognise it. Work it out together.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a gap analysis? | Today, target, difference, consequence |
| Working | How deeply do you record the present? | Purpose, time limit, depth where change happens |
| Advanced | What makes a good transition state? | Stable, benefit, could stop there, bridges |
| Architect | The strategy changes midway. What now? | Stages still useful? Check target, protect results |

## LIST Remember
- Describe the present only as precisely as the decision needs.
- The target gives direction; only the next stage is a plan.
- The company lives in the stages between.
- After each stage one must be able to stop.
- Transitions have costs of their own.
- Some gaps may stay open.
- Review the target every half year.

# Questions

## THEORY EASY
What is a transition state, and what must it fulfil?
ANSWER: It is a planned stage between today and the target in which the company works for some time, for example "company B uses the new platform, A and C still use their systems". It must be stable, bring a benefit of its own, and be supported by the necessary bridges between old and new. One must be able to stop there without being worse off than before.
WHY: Plans often show only the beginning and the end. But disturbances and double costs arise in the time between, so it has to be designed just as well.

## MULTIPLE_CHOICE EASY
How precisely should you describe the current state?
OPTIONS:
(*) As precisely as the pending decision needs, deeper where something will change
( ) Completely, before anyone thinks about the target
( ) Not at all, because it will be replaced anyway
( ) To the same depth for all 320 applications
ANSWER: The purpose sets the depth. For the parts that will be changed, the connections must be right; elsewhere a rough picture is enough.
WHY: A complete recording takes so long that its beginning is out of date when its end is reached.

## THEORY MEDIUM
How do you recognise which gaps need not be closed?
ANSWER: I ask of each what happens if we leave it: does it stop the strategy, cost money, create a risk or break a law? If the answer is "nothing really", it is only a difference. I also compare the benefit of closing it with the cost, including the transition. Gaps that solve themselves, because the part ends in two years, are left too. The decision is recorded with a reason and a date for review.
WHY: Uniformity is not a value in itself. Two different systems for the travel expenses of two countries can be completely reasonable.

## THEORY MEDIUM
Why should the target become coarser the further away it is?
ANSWER: The uncertainty grows with time: laws, markets, products and the company itself change. Details for year four would be based on assumptions and cost effort that is lost. For the next months, exact packages and dates are needed, so that people can work. For later, abilities, borders and principles are enough, so that today's decisions do not block the way.
WHY: A detailed distant plan also creates false security. Its date is quoted, while the assumptions behind it have been forgotten.

## SCENARIO MEDIUM
For the current state you have a diagram from 2021, three contradictory lists and four weeks. How do you proceed?
ANSWER: I limit the area to what the decision needs, for example claims. From the lists I form a common one and mark contradictions. I clarify them with the owners in short talks, and with facts: accounts of licences, logs of interfaces, users who really log in. The old diagram serves as a question: "Is this still right?" The result goes to the people who work with it, for correction. Whatever is still uncertain after four weeks is marked as uncertain, with its meaning for the decision.
WHY: Marked gaps are honest and useful. A clean picture without marks gives the impression of knowledge that nobody has.

## SCENARIO HARD
After two of four stages, the board cuts the budget by half. What do you do?
ANSWER: First I check the state we are in: is it stable, which bridges are needed for longer now, and what do they cost? Then I show the board what the rest of the money can do: finish the most valuable part of stage three, for example, and leave the others. I calculate honestly what stopping costs, since three systems plus a new platform are more expensive to run than before. I propose one or two variants, including one that stops cleanly. And I renew the target, so that nobody goes on planning for the old one.
WHY: If each stage was planned so that one could stop, this talk is manageable. If not, one learns it now, painfully, and plans the next stages differently.

## THEORY HARD
How do you choose fairly between several systems when companies merge?
ANSWER: I begin with the capabilities needed for the common strategy and not with the systems. With representatives of all companies I agree on criteria and weights before the comparison: coverage of the needs, cost over years, condition of the technology, skills, risk of moving, contracts. All systems, and a new product as well, are examined with the same questions, with real cases. The result, its uncertainty and the consequences for people are presented openly. For the losing sides there is a plan: taking over data, special functions that are really needed, and work for the people.
WHY: "The largest wins" is quick but often wrong, and it is felt as an occupation. If people from all sides have taken part in setting the criteria, even an unwelcome result is accepted more easily.

## CODE_OUTPUT HARD
What does this Python program print?

```python
from graphlib import TopologicalSorter

needs = {
    "platform": {"customer number", "rules"},
    "online entry": {"customer number"},
    "switch off A": {"platform", "archive"},
}
sorter = TopologicalSorter(needs)
sorter.prepare()
while sorter.is_active():
    ready = sorted(sorter.get_ready())
    print(ready)
    sorter.done(*ready)
```
ANSWER: It prints three lines: `['archive', 'customer number', 'rules']`, `['online entry', 'platform']` and `['switch off A']`. Packages without a precondition come first. After them, those whose preconditions are finished follow.
WHY: "archive", "customer number" and "rules" do not appear as keys, only as preconditions; the sorter includes them all the same. The three waves show the shortest possible order, but not whether there are enough people for the parallel work.

# Subtopic: Portfolio

# Lesson

## TEXT Big picture
The portfolio is the total of all applications and projects of a company, looked at like an investment: what does each cost, what does it bring, and is it worth continuing? Each application was once a sensible decision. But nobody looks at the sum. So it grows: something new is added each year, and almost nothing is taken away. In many companies, 60 to 80 percent of the IT budget goes into keeping the existing running. Whoever wants to pay for something new has to clear up first.

## TEXT Level 1: Basics
Look at your subscriptions: films, music, two gyms, a newspaper that you no longer read. Each was cheap. Together they are 200 a month. If you write them down and ask of each "do I use it, what would happen without it?", three disappear.

A company has 320 such subscriptions, and different people signed each one.

Our example is the insurance group formed from three companies.

## TABLE Key terms
| Term | Meaning | Small example |
| Application portfolio | All applications with cost and value | 320 entries |
| Business fit | How well it serves the business | 4 of 5 |
| Technical fit | How healthy the technology is | 2 of 5 |
| TIME model | Tolerate, invest, migrate, eliminate | System A: migrate |
| Run and change | Money for operation and for improvement | 75% and 25% |
| Redundancy | Several for the same purpose | 5 document stores |
| Decommissioning | Really switching off | Contract and data ended |

## CODE First example
A few entries of the portfolio with a recommendation. Two judgements, business and technology, already lead to a clear direction. The last column asks for the reason and makes it possible to contradict.
```text
Application        Cost/year  Business  Technical  Recommendation  Reason
-----------------  ---------  --------  ---------  --------------  ---------------------
Offer platform       1.9 m        5         4      Invest          sells, can be extended
Claims system A      1.4 m        4         1      Migrate         needed, technology ends
Letter archive       0.2 m        2         4      Tolerate        runs, cheap, few users
Travel tool B        0.1 m        1         2      Eliminate       group tool exists

Business fit:  does it serve the processes well? asked of the users
Technical fit: support, security, skills, ability to change
```

## STEPS Level 2: Working knowledge
How to look after a portfolio:
1. Make a list with few fields: name, purpose, owner, users, cost, contract end, technology. Begin with the 50 most expensive.
2. Connect each application with a capability.
3. Have business fit judged by the business, and technical fit by IT.
4. Sort into four groups: tolerate, invest, migrate, eliminate.
5. Look for duplicates: several applications for the same capability.
6. Set for each group what follows, with a date and an owner.
7. Include the projects: which put money into something that is to disappear?
8. Follow the switching off until the last bill has stopped.
9. Repeat it every year, together with the budget.

## DIAGRAM How an application is sorted
Application -> Business fit : asked of the users
Application -> Technical fit : asked of IT
Business fit -> Invest : high, technology good
Technical fit -> Migrate : poor, but needed
Business fit -> Eliminate : low, technology poor
Technical fit -> Tolerate : good, little value
Migrate -> Date and owner : plan
Eliminate -> Date and owner : plan

## TEXT Level 3: Advanced
The costs are rarely where one looks for them. The licence is visible. Not visible are the hours of people, the share of servers, the interfaces, and the tests at each change. An old system for 50,000 a year can prevent ten others from being changed. That is its real price.

Switching off is the hardest part. The last five users have a reason. The data must be kept for ten years. An interface feeds a report that somebody reads once a quarter. So "eliminate" is a small project with a budget and not a tick in a list. A read-only archive for old data solves many cases at once.

Savings exist only when something really ends. If system B is replaced but goes on "for safety", the cost has risen. Many cost reductions on paper have failed at this. So count the applications that have been switched off and not those that have been decided on.

Duplicates are not always waste. Five document stores may arise from different duties of confidentiality. Ask for the reason before you unify. On the other hand, "we are special" is the most frequently used and least frequently true reason.

New things need a counterweight. A simple rule helps: whoever introduces an application names the one that disappears. It does not always work, but the question changes the talk.

## CODE Production example
An experienced architect checks the portfolio by program, together with the projects. It is better than a yearly spreadsheet, because it finds contradictions that nobody sees in 320 rows: money flowing into something that is to end, contracts that renew themselves, and applications without an owner.
```python
from datetime import date, timedelta

TODAY = date(2026, 3, 1)

applications = {
    "Offer platform": {"business": 5, "technical": 4, "owner": "Sales", "renews": date(2028, 1, 1)},
    "Claims system A": {"business": 4, "technical": 1, "owner": "Claims", "renews": date(2028, 6, 30)},
    "Letter archive": {"business": 2, "technical": 4, "owner": None, "renews": date(2026, 12, 31)},
    "Travel tool B": {"business": 1, "technical": 2, "owner": "Finance", "renews": date(2026, 5, 1)},
}
projects = [
    {"name": "New screens for travel tool", "application": "Travel tool B", "budget": 180_000},
    {"name": "Offers on the phone", "application": "Offer platform", "budget": 400_000},
]


def group(app):
    business, technical = app["business"] >= 3, app["technical"] >= 3
    if business:
        return "invest" if technical else "migrate"
    return "tolerate" if technical else "eliminate"


for name, app in applications.items():
    print(f"{name}: {group(app)}")
    if app["owner"] is None:
        print("  ! nobody is responsible")
    if group(app) == "eliminate" and app["renews"] - TODAY <= timedelta(days=90):
        print(f"  ! contract renews itself on {app['renews']}: cancel now")

for project in projects:
    if group(applications[project["application"]]) == "eliminate":
        print(f"! {project['name']}: {project['budget']:,} for something that is to end")
```

## TABLE This or that
| Aspect | Tolerate | Invest | Migrate | Eliminate |
| Business value | Low | High | High | Low |
| Technology | Good | Good | Poor | Poor |
| What to do | Leave it, spend little | Develop further | Replace or renew | Switch off |
| Main danger | It is forgotten | Too much at once | Transition is underestimated | Is never finished |
| Example | Letter archive | Offer platform | Claims system A | Travel tool B |

## TEXT Level 4: Architect
The portfolio belongs to the business and not to IT. If IT alone decides that an application is to disappear, it will meet resistance. If the head of claims sees that four applications for the same purpose cost them 900,000 a year, they decide themselves. So show the cost where it arises.

Money saved must be visible, or nobody will help next time. If a department gives up a system, a part of the saving should stay with it for improvements. If everything disappears into the general budget, clearing up is a punishment.

Look at the projects with the same eyes. 45 projects at once in a company of this size mean that each has too few people. Ending ten often makes the other 35 faster. Stopping is not a failure but a decision for the rest. Ask of each half year: would we start it today, knowing what we know now?

Do not become a slave to the scores. 2.9 or 3.1 is an estimate. The four groups are a beginning of the talk and not its result. A small, ugly application can be the only one that knows a certain law.

The most useful single figure is the share of run and change. If it moves from 75 to 65 percent in three years, the company has won freedom. Report it to the board every year.

## DIAGRAM Portfolio and budget in one cycle
Application list -> Yearly review : cost and judgement
Yearly review -> Business owners : see their costs
Business owners -> Decisions : 4 groups
Decisions -> Switch-off projects : with budget
Decisions -> Investments : fewer, larger
Switch-off projects -> Freed money : last bill ended
Freed money -> Investments : pays for new things

## TEXT A design decision
The group has seven tools for travel expenses and similar small tasks. Unifying them would cost 300,000 and save 120,000 a year. At the same time, claims system A urgently needs attention. Option one: both. Option two: first the small tools, because it is easy. Option three: first system A; for the small tools, only do not renew contracts when they end.

You recommend option three. The people who could unify the small tools are the same ones that system A needs. The contracts end within two years by themselves; each time, the users move to the group tool. This is slower but costs almost nothing. If other people were available, or if a security gap forced it, unifying at once would pay for itself in two and a half years.

## LIST Common mistakes
- Recording 60 fields per application. The list is never finished. Begin with eight.
- Deciding to switch off and not following it up. Costs continue. Follow it until the last bill.
- Judging only the technology. An old but valuable system is thrown out. Ask the business as well.
- Counting only licences. The expensive systems remain undiscovered. Estimate people and interfaces.
- Too many projects at once. All are late. Stop some, finish the others.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is application portfolio management? | Overview, value, condition, decision, repetition |
| Working | You have 300 applications. How do you begin? | The most expensive, few fields, owners, capabilities |
| Advanced | Why do savings often fail to appear? | Not switched off, hidden costs, double operation |
| Architect | How do you win departments for clearing up? | Show their costs, share the saving, archive, date |

## LIST Remember
- Every application must earn its place again.
- Judge business and technology separately.
- Decided is not switched off.
- The real price includes people and interfaces.
- Fewer projects at once finish sooner.
- Look for money going into things that are to end.
- The share for change is the measure of freedom.

# Questions

## THEORY EASY
What do the four groups of the TIME model mean?
ANSWER: Tolerate: little business value but healthy technology; leave it running and spend little. Invest: high value and healthy technology; develop it further. Migrate: high value but poor technology; replace or renew it. Eliminate: low value and poor technology; switch it off. The groups arise from two judgements, how well it serves the business and how healthy the technology is.
WHY: The model is a start for the discussion. Special circumstances, such as a law or a contract that is running, can justify a different decision.

## MULTIPLE_CHOICE EASY
When has replacing an application really saved money?
OPTIONS:
( ) When the board has approved the replacement
( ) When the new application is in use
( ) When most users have moved
(*) When the old one is switched off and no more bills or work arise for it
ANSWER: Until then, the company pays for both. Only the end of contract, servers, interfaces and support brings the saving.
WHY: Many programmes report savings at the time of the decision. A look at the bills a year later is the honest check.

## THEORY MEDIUM
Which hidden costs of an old application do you look for?
ANSWER: Working hours for operation, corrections and manual workarounds; interfaces that must be tested with each change elsewhere; extra licences for old databases or operating systems; security measures around it; expensive specialists; and delay, because projects must wait or build around it. I estimate these with the teams in rough steps, since an exact calculation is not worth the effort.
WHY: The delay is often the largest item. It appears on no bill, but shows if one asks projects: "What would have been quicker without this system?"

## THEORY MEDIUM
Why does it help to have fewer projects running at once?
ANSWER: The same experienced people are needed in several projects. If they change between five tasks, each one waits, and time is lost with every change. With fewer projects, each gets enough people, finishes sooner and brings its benefit earlier. Dependencies and coordination also decrease. The company also notices sooner whether something is going wrong.
WHY: With 45 projects at 20 percent attention each, all are "in progress" and none is finished. Finishing is the only state that brings a benefit.

## SCENARIO MEDIUM
An application is to be switched off, but five employees insist that they cannot work without it. What do you do?
ANSWER: I visit them and watch what they do with it. Often it is a single function: a search in old files, a certain list. Then I look for the smallest replacement, such as a read-only archive, a report in the new system or a changed process. If the need is real and cannot be met elsewhere, I calculate what the application costs for five people and lay this before their manager. Together we set a date by which the replacement is ready, and after which it is switched off. Before that, a trial week without access shows whether anything has been forgotten.
WHY: "Five users" may be five people who prepare the report for the authority. So first look, and then decide.

## SCENARIO HARD
The board demands that IT costs fall by 20 percent within a year. The heads of department each defend their systems. How do you approach it?
ANSWER: I first make the total visible: which costs belong to which capability, where are there several systems for the same purpose, what goes into operation and what into change? Then I separate quick measures, such as ending unused licences, contracts that are due, duplicate tools and stopping weak projects, from those that need two years. I say honestly what is possible in a year and what the cuts would destroy. I propose that departments keep part of what they save. For the decision I bring two packages with consequences, and warn against cutting all by 20 percent equally, because this hits precisely the investments that lower costs later.
WHY: Even cuts look fair and avoid conflicts, but they weaken what is important and leave the superfluous alive.

## THEORY HARD
How do you deal with an application of great business value whose technology is at its end?
ANSWER: I first clarify the urgency: until when is there support, how many people know it, is it secure? Then I compare the ways: replace it with a standard product, build it anew, renew the technology step by step, or protect it and live with it for a limited time. The business checks which functions are really still needed, since old systems contain much that is no longer used. Until the change, I secure knowledge and operation, and stop larger extensions. The transition goes in steps, with a date for switching off and with a budget for it.
WHY: Such systems are often left until the last expert retires. The time until then is the real deadline and belongs in the portfolio as a date.

## CODING MEDIUM
Write a PostgreSQL query that shows, for each capability, how many active applications support it, what they cost together, and only lists those with three or more. The tables are `application(id, name, status, cost_per_year)` and `application_capability(application_id, capability)`.
ANSWER: The query joins both tables, takes only active applications, groups by capability and filters the groups with `HAVING`. It shows candidates for unification, the most expensive first.
WHY: If an application supports several capabilities, its cost appears in each, so the sums must not be added up. For a real distribution, one would need a share per capability.
EXAMPLE:
```sql
SELECT ac.capability,
       count(*)                                  AS applications,
       sum(a.cost_per_year)                      AS cost_together,
       string_agg(a.name, ', ' ORDER BY a.cost_per_year DESC) AS names
FROM   application_capability ac
JOIN   application a ON a.id = ac.application_id
WHERE  a.status = 'ACTIVE'
GROUP  BY ac.capability
HAVING count(*) >= 3
ORDER  BY cost_together DESC;
```

# Subtopic: Alignment

# Lesson

## TEXT Big picture
Alignment means that the many daily decisions in a company point in the direction of the strategy: which projects get money, what is built first, which risks are taken. It does not come by itself. The strategy is written once a year, but hundreds of decisions are made every week by people who have perhaps never read it. Then the board announces simplicity, and the teams build a fourth customer system. Architecture is one of the few places that sees both sides and can build the bridge.

## TEXT Level 1: Basics
In a rowing boat, it is not enough that all are strong. If each rows at their own rhythm, the boat turns in circles, and everyone is exhausted. The person at the front does not row. They see the finish and give the rhythm.

But they also have to listen: if the boat takes on water, the finest rhythm is useless.

Our example is the insurance group with the aim "claims settled within two days".

## TABLE Key terms
| Term | Meaning | Small example |
| Strategic aim | What should be reached, by when | Claims in 2 days by 2028 |
| Outcome | A measurable effect | 60% within 2 days |
| Output | What is produced | New claims screen |
| OKR | Aim with 2 to 5 measurable results | Per quarter |
| Line of sight | Link from the task to the aim | Task, project, outcome, aim |
| Value measure | How benefit is measured | Days per claim |
| Drift | Slowly leaving the direction | A 4th customer system |

## CODE First example
The connection from the strategy to a team's work, on a few lines. Each level answers "why?" upwards and "how?" downwards. If the chain breaks at one point, either the task is superfluous or the aim is not reached by anything.
```text
Aim          Customers get their money quickly
Outcome      60% of simple claims paid within 2 days (today 11%)
Capability   Check cover                       (weakest link: 6 days)
Initiative   Check simple cases automatically
Team         Rules for glass damage and theft of bicycles
Measure      Days from report to decision, every week

Question upwards:    Why do we build rules for glass damage?
Question downwards:  How do we get from 11% to 60%?
```

## STEPS Level 2: Working knowledge
How to establish and keep alignment:
1. Translate the strategy into three to five outcomes with figures and dates.
2. Ask of each: which capabilities does it depend on?
3. Assign running projects to the outcomes. What fits nowhere is examined.
4. Look for outcomes without projects. They are wishes.
5. Give teams the outcome and the limits, not the solution.
6. Agree on a few measures that already exist or are easy to obtain.
7. Look at them every quarter with business and IT together: go on, change, stop.
8. Tell what was decided and why, including to those whose project ended.

## DIAGRAM The line from aim to work
Board: aim -> Outcomes : 3 to 5, measurable
Outcomes -> Initiatives : money and people
Initiatives -> Teams : aim and limits
Teams -> Results : weekly figures
Results -> Quarterly review : business and IT
Quarterly review -> Initiatives : go on, change, stop
Quarterly review -> Board: aim : what is not possible

## TEXT Level 3: Advanced
Almost every project can be connected to the strategy with a little imagination. "Our new intranet supports customer focus, because satisfied employees..." So do not only ask whether there is a connection, but how strong it is: how many points does it contribute to the outcome, and what would happen without it?

Figures change behaviour, not always in the desired way. If only the two days count, somebody will reject difficult cases quickly. Each measure therefore needs a counterpart: duration together with the share of complaints.

Local aims work against the whole. IT is measured by stability and avoids changes. Sales is measured by new contracts and promises special cases. Each reaches its aim, and the company misses its own. Architecture can make this visible, but it can only be solved by common aims.

Drift comes in small steps. No one decides on a fourth customer system. A project needs "only a small list of customers, temporarily". So look regularly at what has really arisen, and not only at what was approved.

Not everything has to serve the strategy. Laws, security and operation are necessary without contributing to an aim. Give them a budget of their own, so that nobody has to invent a strategic reason for the renewal of a certificate.

## CODE Production example
An experienced architect uses a simple check across all initiatives every quarter. It is better than a table with green ticks, because it shows both sides: money without an aim, and aims without money. It also separates the compulsory work, so that it need not disguise itself.
```python
OUTCOMES = {
    "claims in 2 days": 0.40,       # share of the money that the board intends
    "one view of the customer": 0.25,
    "simple products": 0.15,
}
COMPULSORY = 0.20                    # law, security, operation

initiatives = [                      # name, outcome, million euros, strength 0 to 3
    ("Automatic check of cover", "claims in 2 days", 1.2, 3),
    ("Common customer number", "one view of the customer", 2.1, 3),
    ("New intranet", "one view of the customer", 1.6, 0),
    ("Security programme", "compulsory", 1.9, 3),
    ("App for brokers", None, 1.4, 0),
]

total = sum(money for _, _, money, _ in initiatives)
for outcome, intended in {**OUTCOMES, "compulsory": COMPULSORY}.items():
    real = sum(m for _, o, m, strength in initiatives if o == outcome and strength >= 2) / total
    note = "  <- nobody works on it" if real == 0 else "  <- too little" if real < intended / 1.5 else ""
    print(f"{outcome:<26} intended {intended:>4.0%}  real {real:>4.0%}{note}")

print("Ask what they are for:", [n for n, o, _, s in initiatives if o is None or s < 2])
```

## TABLE This or that
| Aspect | Steering by projects | Steering by outcomes | Steering by products |
| Promise | This result on this date | This effect | Lasting improvement |
| Money for | Each project | Aim per year or quarter | Lasting teams |
| Good at | Clear, one-off tasks | Uncertain ways | Knowledge remains |
| Weak at | Effect after the end | Needs honest figures | Hard to reduce |
| Choose when | Move, law, contract | The aim is clear, the way is not | Long-lived core areas |

## TEXT Level 4: Architect
Alignment works in both directions. The architect also tells the board what the strategy costs and what is not possible. "Two days" for all claims, including building fires, is impossible; for simple cases, it is realistic. If you only pass on instructions, you are a messenger. If you contradict with facts and propose something, you are a partner.

Give limits and reasons instead of approvals. If each team knows "one customer number for the group, claims before everything else", it decides rightly in most cases without asking. This works faster than any committee.

Alignment is mainly talk. The most effective hour of the month is one in which the head of claims, the head of IT and a team look at the same figure. Ensure that it takes place, and that something is decided in it.

Prove the value of architecture itself by the same measure. Not "we have created 40 diagrams" but "since the common customer number, a new product takes four months and not nine". If you cannot name such an effect, ask yourself whether you are working on the right thing.

And accept that people decide against the direction. Sometimes a quick exception is right for the business. Then it is recorded with a cost and an end date. An exception that has been decided is alignment as well. Only the unnoticed one is drift.

## DIAGRAM Talks that keep the direction
Board, each half year -> Outcomes : confirm or change
Outcomes -> Quarterly review : business and IT
Quarterly review -> Money and people : moved
Architects -> Quarterly review : show drift
Teams -> Architects : what really happens
Architects -> Teams : limits and reasons
Quarterly review -> Board, each half year : not possible, new ideas

## TEXT A design decision
The "app for brokers" costs 1.4 million and fits none of the aims, but the head of sales wants it. Option one: stop it, because it does not serve the strategy. Option two: let it go on, to keep the peace. Option three: clarify what is behind it and lay it before the board with its price.

You recommend option three. Perhaps brokers bring half of the new contracts, and the strategy has forgotten them; then the strategy has to change and not the project. If not, everyone sees that the 1.4 million are missing in the check of cover. The board decides, and it is stated openly. If it were a matter of 20,000, you would leave it to the head of sales, because the talk would cost more than the project.

## LIST Common mistakes
- Presenting the strategy once and hoping. After three months nobody thinks of it. Connect it to budget and review.
- Connecting each project with the strategy somehow. Everything stays as it is. Ask about the strength of the contribution.
- One single measure. It is optimised, and something else suffers. Add a counterpart.
- Giving teams solutions instead of aims. They build what was ordered, even if it does not help. Give outcome and limits.
- Treating exceptions as defeat. They become secret. Decide them openly, with cost and end.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does alignment mean? | Daily decisions follow the aim, example |
| Working | How do you connect a project with the strategy? | Outcome, capability, measure, strength |
| Advanced | A figure is reached, and customers are angry | Wrong incentive, counterpart, look at cases |
| Architect | The strategy cannot be carried out | Facts, consequences, ways, talk with the board |

## LIST Remember
- Measure effect and not output.
- Look for money without an aim and aims without money.
- Compulsory work gets its own budget.
- Every measure needs a counterpart.
- Give teams aims and limits.
- Report upwards what is not possible.
- A decided exception is fine; an unnoticed one is drift.

# Questions

## THEORY EASY
What is the difference between an output and an outcome? Give an example.
ANSWER: An output is what is produced, for example a new screen for reporting claims. An outcome is the effect for customers or the company, for example that 60 percent of simple claims are paid within two days. One can deliver many outputs without an outcome changing. So strategy is measured by outcomes; outputs are the means.
WHY: Teams like to report outputs because they can influence them directly. That is fine for planning, as long as somebody asks regularly whether the effect occurs.

## MULTIPLE_CHOICE MEDIUM
A claims department is measured only by how quickly cases are closed. What is the most likely side effect?
OPTIONS:
( ) Employees check each case more thoroughly
(*) Difficult cases are closed or rejected too hastily, and complaints rise
( ) The number of claims falls
( ) Customers report their claims later
ANSWER: People optimise what is measured. Without a counterpart such as complaints or corrected decisions, quality suffers unnoticed.
WHY: The figure itself is not wrong. A pair of speed and quality shows whether the improvement is real.

## THEORY MEDIUM
How do you find out whether the money of a company really follows its strategy?
ANSWER: I assign all running initiatives to the strategic aims and add up the money for each, counting only those with a strong contribution. I show compulsory tasks such as law and security separately. Then I compare the real distribution with the intended one. Two groups are interesting: aims without noteworthy money, and money without an aim. I also look at the share for operation, because it shows how much freedom is left at all.
WHY: The assignment should not be made by the project leads alone, because each finds a connection. A short joint round with uncomfortable questions gives a more honest picture.

## THEORY MEDIUM
Why should compulsory work, such as legal changes, have its own budget?
ANSWER: It must be done whether or not it serves an aim. If it competes with strategic projects, either the law is broken, or people invent strategic reasons for it, which makes the overview worthless. With its own budget it is visible how much is needed, and the rest can honestly be distributed by aims. The budget is examined too, so that wishes are not hidden in it as "compulsory".
WHY: "It is required by the regulator" is an argument that is rarely questioned. So ask for the exact paragraph and the smallest solution that fulfils it.

## SCENARIO MEDIUM
A team asks: "What does our work have to do with the strategy?" You look for a connection and find none. What do you do?
ANSWER: I thank them for the question and say honestly that I do not see one. Then I ask who uses the result and what would happen without it. Perhaps it is necessary for operation or law; then it belongs there and is valuable. If not, I speak to the client about the original reason and whether it still applies. If nothing is found, I propose in the quarterly review ending the work and give the team a task for one of the aims. The team should learn of this from me and not from the minutes.
WHY: People work better if they know what for. An invented reason would be seen through quickly and would cost trust.

## SCENARIO HARD
The board demands "claims in two days" by the end of the year. Your analysis shows that it is possible for simple cases by the middle of next year at the earliest. How do you tell the board?
ANSWER: I bring facts and a way, and not only the no. On one page: today 11 percent within two days; simple cases make up 65 percent of all; the check of cover takes six days, because contract data lie in three systems. Then the proposal: glass damage and bicycles automatic by October, which brings about 25 percent within two days, all simple cases by June. I name what would speed it up, such as stopping two other projects, and what would be dangerous, such as checks that are left out. Then I ask for a decision on this path.
WHY: A yes against better knowledge would come out in December. A mere "impossible" would be considered a lack of will. With an early partial result, the board can show something, and the trust grows.

## THEORY HARD
How do you show the value of enterprise architecture to the board?
ANSWER: By effects that the board feels, and by decisions that turned out better. Examples: a new product takes four months and not nine since the common customer number; 23 applications were switched off, saving 1.8 million a year; the share for change has risen from 25 to 32 percent; two projects were stopped before they built the same thing. I choose two or three figures and follow them over years. I also say openly what cannot be attributed to architecture alone.
WHY: Numbers of diagrams or reviews show only activity. If no effect can be named, architecture should change its work and not its report.

## SCENARIO HARD
IT is measured by stability, sales by new contracts. Every quarter there is a quarrel about special functions for large customers. What do you suggest?
ANSWER: I show with two or three cases how both act correctly by their own aims and the company still loses: the special function brings a contract, but costs three weeks and increases disturbances for all. Then I propose a common aim to both heads, for example profit per product after all costs, including the special functions. For special wishes there is a simple rule: price including care for years, a common decision within a week, and an upper limit per quarter. The board has to support the common aim, because the bonuses depend on it. After two quarters we look at whether it has helped.
WHY: More talks alone change nothing as long as the incentives contradict each other. The conflict is not between people but between two figures.
