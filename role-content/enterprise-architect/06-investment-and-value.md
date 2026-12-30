# Topic: Investment and Value

# Lesson

## TEXT Big picture
Every architecture decision is in the end a decision about money: what do we spend, what do we get, and what can we no longer do because of it? Many architects avoid the subject and leave it to finance. Then finance decides without knowing the technical consequences, and the cheapest offer wins, whose follow-up costs nobody has named. An enterprise architect who can calculate is taken seriously by the board. The mathematics is simple. What is difficult is being honest about assumptions, and checking afterwards what became of them.

## TEXT Level 1: Basics
You consider buying a heat pump. It costs 25,000 and saves 1,800 a year. So it pays for itself after about 14 years. But will you live there that long? Will electricity become dearer? What if the old heating breaks next winter anyway? And could you do something better with the 25,000?

These are exactly the questions of a business case. Our example is the insurance group formed from three companies, with an IT budget of 60 million euros a year.

## TABLE Key terms
| Term | Meaning | In the insurance group |
| Business case | Reasoned basis for an investment | Claims platform, 14 million |
| Benefit | What improves, measurable | 1.8 million less effort a year |
| Run costs | Money for operation | 45 of 60 million |
| Cost transparency | Knowing what causes which cost | 9 million for claims |
| Assumption | What the calculation rests on | 60% simple claims |
| Benefit tracking | Checking afterwards | A year after the start |

## STEPS Level 2: Working knowledge
How to connect architecture with money:
1. Find out what the present costs, roughly, per capability.
2. For a proposal, calculate at least three ways, including "do nothing".
3. Calculate over years, with operation, moving and switching off.
4. Name the three assumptions on which the result depends the most.
5. Show a range and not one figure.
6. Release money in stages, after results.
7. Check a year later what arrived, and learn from it.

## DIAGRAM Money and architecture in a cycle
Costs today -> Business case : comparison
Idea -> Business case : benefit, assumptions
Business case -> Decision : in stages
Decision -> Implementation : money for stage 1
Implementation -> Benefit measured : one year later
Benefit measured -> Costs today : new state
Benefit measured -> Idea : better estimates

## TEXT Level 3: Advanced
Not everything of value can be expressed in euros without tricks. Lower risk, faster changes or satisfied employees are real benefits. If you turn them into invented figures, finance will take the entire calculation apart. It is better to calculate what can be calculated and to describe the rest openly as a reason in words.

Saved time is not saved money. If 420 clerks each save ten minutes a day, no euro has been gained yet. It becomes money only when fewer people are hired, when more cases are handled, or when another task is done. Say which of these is meant.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Is this investment worthwhile? | Business cases |
| What do we spend our money on at present? | Cost transparency |
| Did it bring what was promised? | Measuring benefit |

## TEXT Level 4: Architect
Finance is your ally if you let it be. Agree with the finance department on how costs and benefits are calculated before you bring the first case. If the head of finance says in the board "we have checked these figures together", half has been won.

Also be the person who recommends against something. An architect whose calculations always result in "do it" is regarded as a salesperson after the third time.

## TEXT A design decision
The board can spend 8 million this year and has proposals for 19 million. Option one: by return on investment, highest first. Option two: distribute it by department. Option three: first the compulsory, then by contribution to the strategy, with the return as a minimum requirement, and each in stages.

You recommend option three. The highest calculated return often belongs to small savings that do not move the company forward, and to the most optimistic calculators. In stages, each project has to show something after some months before more money flows. If the group were in financial difficulty, quick return would come first.

## LIST Common mistakes
- Calculating only the purchase. Operation usually costs more. Calculate over the lifetime.
- One figure without a range. It looks exact and is guessed. Show assumptions.
- Counting saved minutes as money. Finance does not believe it. Say what happens with the time.
- Never checking. The same optimism returns every year. Measure after a year.

## LIST Remember
- Every architecture decision costs something else.
- "Do nothing" is always one of the options.
- The assumptions are more important than the result.
- Time saved is not yet money.
- Money in stages, after results.
- Check afterwards, without looking for culprits.

# Subtopic: Business cases

# Lesson

## TEXT Big picture
A business case is the reasoned answer to the question of whether an investment is worthwhile. It puts cost, benefit and risk of several ways side by side, so that somebody can decide who does not know the technical details. It is needed because money and people are limited, and each yes is a no to something else. Business cases have a bad reputation because they are often written after the decision has been made, to justify it. A good one can also come to the conclusion that one should not do it.

## TEXT Level 1: Basics
You want to replace your old car. The new one costs 20,000. The old one needs 2,500 a year in repairs. That alone would hardly justify the purchase. But if you need the car for work and it breaks down once a month, the calculation changes. And perhaps the third way is best: car sharing.

A business case names all three ways, calculates the same years for each, and says what it depends on.

Our example: the automatic check of simple claims in the insurance group.

## TABLE Key terms
| Term | Meaning | Small example |
| Investment | Spent once | 3.0 million |
| Net benefit | Benefit minus running costs, a year | 1.2 million |
| Payback period | Time until the money is back | 3 years |
| Discount rate | Value of money over time | 8% a year |
| Net present value (NPV) | Sum of all years in today's money | 1.5 million |
| Sensitivity | How strongly the result reacts | 40% and not 60% automatic |
| Sunk cost | Already spent, cannot be recovered | 0.8 million for the old attempt |

## CODE First example
A small calculation over five years. The sum looks good. In today's money, less remains, because money in four years is worth less than money now. The third row shows when the project has paid for itself.
```text
Million euros              Start   Year 1  Year 2  Year 3  Year 4  Year 5   Sum
Investment                  -3.0                                            -3.0
Benefit minus operation              0.4     1.2     1.4     1.4     1.4     5.8
Total so far                -3.0    -2.6    -1.4     0.0     1.4     2.8     2.8

In today's money (8%)       -3.0     0.37    1.03    1.11    1.03    0.95    1.49

Payback after 3 years. Net present value 1.5 million.
```

## STEPS Level 2: Working knowledge
How to write a business case:
1. Describe the problem and what it costs today.
2. Form three or four real ways, including "do nothing" and a small solution.
3. Collect costs for all years: building, moving, operation, training, switching off.
4. Collect benefits: less effort, more income, avoided damage. For each: who confirms the figure?
5. Say what cannot be expressed in money, in words.
6. Calculate total, payback and net present value with finance's usual rate.
7. Change the main assumptions one by one: when does the result tip over?
8. Divide into stages, each with a point at which one can stop.
9. Name who is responsible for the benefit, not only for the project.

## DIAGRAM From problem to decision
Problem and its cost -> Do nothing : comparison
Problem and its cost -> Small solution : cheap, quick
Problem and its cost -> Large solution : more benefit
Do nothing -> Same calculation : 5 years
Small solution -> Same calculation : 5 years
Large solution -> Same calculation : 5 years
Same calculation -> What if? : change assumptions
What if? -> Decision in stages : with stopping points

## TEXT Level 3: Advanced
"Do nothing" is not free. The old system becomes more expensive, the expert retires, an update is no longer offered. If these costs are missing, every investment looks too expensive. If they are exaggerated, every one looks worthwhile. So have them checked as well.

People misjudge in a known direction: costs too low, time too short, benefit too high and too early. This is not bad will. The best remedy is the experience from similar projects: "Our last five projects cost on average 40 percent more." Add this openly instead of hiding buffers in single items.

Money already spent does not count. "We have already put 0.8 million in" is no reason to go on. The only question is what the next euro brings. This is easy to understand and hard to follow, because stopping looks like admitting a mistake.

The most important question is which assumption carries the result. If the case works with 60 percent automatically checked claims and fails with 35, then this figure must be tested early and cheaply, before the 3 million are spent.

Beware of double counting. If three projects each promise to save the same ten posts in the claims department, 30 posts are saved on paper. Only somebody who looks at all cases notices this.

## CODE Production example
An experienced architect calculates ranges and looks for the tipping point. It is better than one table with one result, because it shows how likely a loss is, and which assumption one should examine first.
```python
import random

random.seed(11)


def npv(investment, automatic, *, delay_years=0.0, rate=0.08, years=5,
        claims=300_000, saved_per_claim=9.0, operation=350_000):
    """Net present value in euros of checking simple claims automatically."""
    result = -investment
    for year in range(1, years + 1):
        working = min(max(year - delay_years, 0), 1)      # share of the year it is in use
        ramp = min(0.5 + 0.25 * (year - 1), 1)            # not all from the first day
        benefit = claims * automatic * saved_per_claim * working * ramp - operation * working
        result += benefit / (1 + rate) ** year
    return result


print(f"plan: {npv(3.0e6, 0.60) / 1e6:.2f} million")

runs = sorted(npv(random.triangular(2.8e6, 5.0e6, 3.4e6),
                  random.triangular(0.35, 0.65, 0.55),
                  delay_years=random.triangular(0, 1.0, 0.3)) for _ in range(20_000))
print(f"range (8 of 10 cases): {runs[2_000] / 1e6:.2f} to {runs[18_000] / 1e6:.2f} million")
print(f"loss in {sum(r < 0 for r in runs) / len(runs):.0%} of the cases")

for name, change in {
    "40% automatic, not 60%": dict(investment=3.0e6, automatic=0.40),
    "one third more expensive": dict(investment=4.0e6, automatic=0.60),
    "one year later": dict(investment=3.0e6, automatic=0.60, delay_years=1),
}.items():
    print(f"{name:<26} {npv(**change) / 1e6:>6.2f} million")
```

## TABLE This or that
| Aspect | Payback period | Net present value | Cost comparison | Reasons in words |
| Answers | When is the money back? | What is it worth in total? | Which way is cheapest? | What cannot be calculated? |
| Strength | Understood by all | Complete, considers time | Simple | Honest about soft benefit |
| Weakness | Ignores what comes later | Depends on rate and assumptions | Benefit is missing | Cannot be added up |
| Choose when | First impression, short life | Large investment over years | The same benefit in all ways | Always in addition |

## TEXT Level 4: Architect
The numbers do not decide, they discipline. A case with an NPV of 1.5 million and one with 1.7 million are equally good, because the uncertainty is much greater than the difference. Then other things decide: contribution to the strategy, risk, whether one can stop.

Look at the plan in the example. As planned, the project brings a small plus. With realistic ranges, it makes a loss in most cases. This is not an argument for concealing the calculation, but for changing the project: test the share of automatic checks first with glass damage for 200,000, and then decide. Such a stage often has more value than any refinement of the calculation.

Connect the benefit with a name. "We save 1.8 million" belongs to nobody. "The head of claims plans with 1.8 million less from 2028" is a commitment. If nobody is ready to say that, you have learned something important about the benefit.

Protect the board from false choices. If you are presented with "platform for 14 million or nothing", ask for the smaller solution. It nearly always exists and is sometimes the best one.

And keep your cases. After ten of them, with a look at what became of them, you know how your company misjudges. This knowledge is worth more than any template.

## DIAGRAM Money in stages
Case with ranges -> Stage 0: test : 200,000, 8 weeks
Stage 0: test -> Share over 50%? : measured
Share over 50%? -> Stage 1: glass, theft : yes
Share over 50%? -> Stop or change : no, little lost
Stage 1: glass, theft -> Benefit as planned? : after 9 months
Benefit as planned? -> Stage 2: all simple : yes
Benefit as planned? -> Stop or change : no

## TEXT A design decision
The automatic check of claims: planned with 3 million and a small plus. Option one: approve. Option two: reject, because a loss is likely. Option three: a test for 200,000, which measures the decisive figure.

You recommend option three. The result depends mainly on how many claims can be checked automatically. This can be measured with 5,000 old claims in eight weeks, without changing a system. If the share is 55 percent or more and the effort is better known, stage one follows. If it is 35 percent, the group has saved itself almost 3 million. If a law demanded the automatic check, it would no longer be a question of whether, but only of the cheapest way.

## LIST Common mistakes
- Writing the case after the decision. Nobody learns from it. Write it openly, with several ways.
- Leaving out "do nothing" or counting it as free. The comparison is wrong. Calculate it as well.
- Forgetting operation and switching off. The bill comes later. Calculate over the lifetime.
- "We have already invested so much." This money is gone. Ask only about the next euro.
- Benefit without an owner. It never arrives. Name a person who plans with it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What belongs in a business case? | Problem, ways, cost, benefit, risk, recommendation |
| Working | Explain net present value simply | Later money is worth less, sum in today's money |
| Advanced | How do you deal with uncertain assumptions? | Ranges, tipping point, early test |
| Architect | The case is negative, the board wants it | Honest figures, other reasons, stages, conditions |

## LIST Remember
- At least three ways, one of them "do nothing".
- Calculate the same years for all.
- Look for the assumption that carries the result.
- Test it before the large money flows.
- Money already spent does not count.
- Every benefit has an owner.
- Numbers discipline, people decide.

# Questions

## THEORY EASY
Why must "do nothing" be part of every business case?
ANSWER: It is the measure for all other ways: only the comparison shows whether an investment brings something. Moreover, doing nothing costs something as well, for example rising care for old systems, risks or lost business. If this is calculated honestly, one sometimes discovers that waiting is the best choice, for example because a contract ends in two years anyway.
WHY: If it is missing, one compares only different ways of spending money. The question of whether one should spend it at all is then never asked.

## MULTIPLE_CHOICE EASY
A project has cost 0.8 million so far. It needs another 1.5 million and will bring a benefit of 1.0 million. What follows from this, looking at money alone?
OPTIONS:
( ) Go on, because otherwise 0.8 million would be lost
( ) Go on, because 1.0 million is more than 0.8 million
( ) Wait until the benefit becomes larger by itself
(*) Stop, because the next 1.5 million bring only 1.0 million
ANSWER: The 0.8 million are gone in any case. Only what is still to be spent and what it will bring counts.
WHY: This way of thinking is called ignoring sunk costs. In practice, people go on because stopping makes the loss visible, and thereby lose another 0.5 million.

## THEORY MEDIUM
Explain net present value to a person without financial knowledge.
ANSWER: 100 euros today are worth more than 100 euros in five years, because one could do something with them in the meantime and because the future is uncertain. So amounts in later years are reduced step by step, for example by 8 percent for each year. Then all payments and all benefits are added up in today's money. If the sum is above zero, the investment brings more than the money would have earned at this rate elsewhere.
WHY: The rate is set by finance for all projects, so that the cases can be compared. With a higher rate, projects whose benefit comes late look worse.

## THEORY MEDIUM
How do you find out which assumption in a business case you should examine first?
ANSWER: I change the assumptions one by one within a realistic range and see how strongly the result changes and when it becomes negative. The assumption that has a strong effect and is at the same time uncertain comes first. For this I look for a cheap test, for example with old data or a small group. Assumptions with little influence may stay rough.
WHY: Often a great deal of time is spent on licence prices that are known to within 5 percent, while the share of users that carries everything was guessed.

## SCENARIO MEDIUM
Three projects each promise to save ten posts in the claims department. You are to examine the cases together. What do you do?
ANSWER: I look at which work each project makes superfluous. If it is the same work, the ten posts may be counted only once. I sit down with the head of claims and the three project leads, and we distribute the effects: what remains for the second project if the first has already been implemented? Then the cases are recalculated in the planned order. I also ask how the saving is to come about: through people leaving by themselves, other tasks, or not hiring? The head of claims must be able to plan with the total.
WHY: Every single case may have been calculated correctly. The error arises only in the sum, which is why somebody has to look at the whole.

## SCENARIO HARD
The managing director wants a new customer app at all costs. Your honest calculation gives a loss of 2 million. They ask you to "look at the figures again". What do you do?
ANSWER: I check the figures again, seriously, because I may have overlooked something, for example customers who would otherwise leave. If the result remains, I say so: "Calculated, it costs us 2 million. There may be good reasons to do it all the same, for example that brokers expect it. Then we should decide it with this reason." I propose a smaller first stage with which the assumed effect can be measured. I do not change assumptions to reach a desired result. If somebody else changes them, my name is not on it.
WHY: Managers may take decisions with a negative calculation; that is what they are there for. What must not happen is that the board believes in a profit that nobody expects.

## THEORY HARD
How do you deal with benefits that are hard to express in money, such as faster changes or lower risk?
ANSWER: I first look for an effect that can be counted: "A new product takes four months and not nine; in the last two years we would have started two products earlier." For risk, I calculate with ranges for likelihood and damage. What cannot reasonably be calculated is described in words as a separate reason, with a measure by which it can be recognised later. I keep it out of the total, so that this remains credible. Then I say: "Calculated, we have a loss of 0.3 million; for this we get ..." and those deciding can weigh it up.
WHY: An invented value for "satisfaction" damages all the other figures. An openly stated reason without a figure is much harder to attack.

## CODE_OUTPUT MEDIUM
What does this Python program print?

```python
flows = [-3.0, 0.4, 1.2, 1.4, 1.4, 1.4]
rate = 0.08

npv = sum(f / (1 + rate) ** year for year, f in enumerate(flows))
total, payback = 0, None
for year, f in enumerate(flows):
    total += f
    if payback is None and total >= -1e-9:
        payback = year
print(round(npv, 2), payback)
```
ANSWER: It prints `1.49 3`. The simple sum is 2.8 million, in today's money 1.49 million remain. After three years, 0.4 + 1.2 + 1.4 = 3.0 million have come back.
WHY: The small tolerance `-1e-9` is necessary because sums of decimal fractions in the computer are not exact; without it, the result could slip to year 4.

# Subtopic: Cost transparency

# Lesson

## TEXT Big picture
Cost transparency means knowing what the IT money is spent on: not only "servers" and "licences", but which capability, which product and which department causes which costs. Without it, IT is a large block that the board wants to reduce every year without knowing what will be lost. And departments order without seeing the price. With it, the conversation changes: from "IT is too expensive" to "is claims system A worth 1.4 million a year to us?". Perfect accuracy is not needed for this. What is needed is agreement on a simple method.

## TEXT Level 1: Basics
Four people share a flat. The electricity bill is 200 a month, and everyone thinks that the others use too much. Then somebody measures: the old refrigerator alone uses 40. Now there is no quarrel but a decision: a new one for 400 pays for itself.

Our example: the IT of the insurance group costs 60 million a year. The board considers this too much. Nobody can say what for.

## TABLE Key terms
| Term | Meaning | Small example |
| Run | Keeping things going | 45 million |
| Change | Improvement and new things | 15 million |
| Direct cost | Clearly belongs to one application | Licence for the offer platform |
| Shared cost | Used by several | Network, login |
| Allocation | Distributing shared costs | By number of users |
| Showback | Showing what one causes | Monthly report |
| Chargeback | Really charging for it | Budget of the department |

## CODE First example
The same 60 million, seen in two ways. The left view helps purchasing. With the right one, the board can decide something, because it knows whether a capability is worth its money.
```text
By type of cost (as bookkeeping sees it)   By capability (as the board needs it)
-----------------------------------------  --------------------------------------
Employees                     24 million   Claims                    9 million
Licences and SaaS             13 million   Contracts                11 million
Cloud and data centres        11 million   Customer and sales       10 million
External partners              9 million   Company functions         7 million
Other                          3 million   Shared basis              8 million
                                           Change and new things    15 million
Sum                           60 million   Sum                      60 million
```

## STEPS Level 2: Working knowledge
How to create transparency:
1. Clarify with finance and IT which decision the view is to serve.
2. Take the bills and personnel costs of a year as a basis. The total must agree with bookkeeping.
3. Assign the clear things directly: licences, servers, teams of an application.
4. Distribute shared costs by a simple, comprehensible measure.
5. Leave what cannot be assigned sensibly as a visible remainder. Do not hide it.
6. Connect applications with capabilities.
7. Have the owners check their figures. They will find errors.
8. Show them regularly, with comparison to the previous period.
9. Discuss the largest items: is it worth it, and what would less mean?

## DIAGRAM From the bill to the decision
Bills -> Applications : directly
Personnel costs -> Applications : by rough share
Shared services -> Applications : simple measure
Applications -> Capabilities : assigned
Capabilities -> Owners see their costs : each quarter
Owners see their costs -> Decision : keep, change, end
Bills -> Remainder shown openly : not assignable

## TEXT Level 3: Advanced
Exactness has a price, and soon it is higher than the benefit. If a team spends its time on three applications, a rough estimate such as 60, 30 and 10 percent is enough. Whoever has people record every quarter of an hour gets invented figures and bad humour.

The measure of distribution controls behaviour. If the shared login is charged by number of users, a department will try to have fewer users, which may be sensible. If it is charged by number of logins, employees will stay logged in, which is dangerous. Ask of each measure: how would a clever, stingy person behave with it?

Showing is often enough. Many departments reduce their consumption as soon as they see it, especially with the cloud. Really charging has more effect, but needs undisputed figures and rules for what one can influence. Whoever has to pay for something they cannot change gets angry and not economical.

Fixed costs trick many calculations. If department B leaves the shared data centre, its share of 0.5 million disappears from its bill, but the data centre costs the same, and the others pay more. For the company, nothing has been saved. So always ask: which bill really becomes smaller?

Unit costs make growth visible. "IT costs rose by 10 percent" sounds bad. "Cost per contract fell from 14 to 12 euros while we grew by 28 percent" is a different story.

## CODE Production example
An experienced architect distributes costs with a simple, open program and checks that nothing is lost. It is better than a spreadsheet with hidden formulas, because everyone can follow it, the total agrees with bookkeeping, and the remainder is not concealed.
```python
direct = {  # application: (capability, direct cost, users), in thousand euros
    "Claims system A": ("Claims", 1_400, 420),
    "Claims system B": ("Claims", 900, 260),
    "Offer platform": ("Sales", 1_900, 610),
    "Contracts": ("Contracts", 2_600, 1_100),
    "Letter archive": ("Contracts", 200, 90),
}
shared = {  # service: (cost, how it is distributed)
    "Login and workplace": (1_240, "users"),
    "Operation and monitoring": (1_050, "direct cost"),
}
not_assignable = 160
booked_total = 9_450


def distribute(direct, shared):
    measures = {
        "users": {a: users for a, (_, _, users) in direct.items()},
        "direct cost": {a: cost for a, (_, cost, _) in direct.items()},
    }
    full = {a: cost for a, (_, cost, _) in direct.items()}
    for cost, measure in shared.values():
        weights = measures[measure]
        for app, weight in weights.items():
            full[app] += cost * weight / sum(weights.values())
    return full


full = distribute(direct, shared)
difference = booked_total - sum(full.values()) - not_assignable
assert abs(difference) < 1, f"{difference:.0f} thousand are missing or counted twice"

by_capability = {}
for app, cost in full.items():
    capability, own, users = direct[app]
    by_capability[capability] = by_capability.get(capability, 0) + cost
    print(f"{app:<17} {cost:>6,.0f}k  of this shared {cost - own:>4,.0f}k  per user {cost / users * 1000:>6,.0f} euros")
for capability, cost in sorted(by_capability.items(), key=lambda c: -c[1]):
    print(f"{capability:<17} {cost:>6,.0f}k  {cost / booked_total:.0%}")
print(f"{'not assignable':<17} {not_assignable:>6,}k")
```

## TABLE This or that
| Aspect | One IT budget | Show costs | Charge costs | Price list per service |
| Effort | None | Medium | High | High |
| Effect on behaviour | None | Good | Strong | Strong |
| Quarrel over figures | None | Little | Much | At price setting |
| Danger | Nobody feels responsible | Is ignored | Evading, own solutions | Prices far from reality |
| Choose when | Small company | First step, nearly always | Figures accepted, choice possible | Clear services, many users |

## TEXT Level 4: Architect
The aim is a better conversation and not a perfect calculation. If, after the first presentation, the head of claims asks "why do we pay for two systems that do the same?", it has been worthwhile.

Change the question of the board. "Can we do it for 10 percent less?" always finds the answer "yes, but". Show instead: these are the ten largest items; for each, this is what we would give up. Then the business decides on service and not on percentages.

Use transparency for IT itself as well. If 45 of 60 million go into operation, that is a statement about the past and not about the present team. Show how it develops, and which decisions improve it.

Beware of using cost as the only measure. The most expensive application may be the most valuable, and the cheapest may be a risk. Always place cost beside business value and condition. That is why this view belongs together with the portfolio.

Think of the winners and losers of the first publication. Somebody will look bad. Talk to them beforehand, let them check the figures, and give them the first opportunity to explain or change something. Whoever is exposed once will supply bad figures from then on.

## DIAGRAM Which bill really becomes smaller?
Department B leaves -> B's share: 0.5 million : disappears for B
B's share: 0.5 million -> Others pay more : same total cost
Department B leaves -> Licences of B : contract ends
Licences of B -> Real saving : bill is smaller
Department B leaves -> Data centre : fixed cost
Data centre -> Real saving : only if closed

## TEXT A design decision
You are to introduce cost transparency. Option one: a complete system in which each hour and each server is recorded and charged. Option two: a simple view, once a quarter, by rough shares. Option three: only the cloud costs, because they arise precisely.

You recommend option two, beginning with the 40 most expensive applications, which make up about 80 percent of the money. After three months, there is a result that agrees with bookkeeping to within the visible remainder. Charging is not decided until departments have accepted the figures for a year. Option three would be a good beginning if almost everything were in the cloud; here it is only a small part, and the expensive old systems would remain invisible.

## LIST Common mistakes
- Aiming for exact figures. The effort eats the benefit. Rough and agreed is enough.
- Hiding the remainder. Somebody will find it, and all is doubted. Show it.
- Charging for what one cannot influence. It makes people angry. Show it, but charge only for the changeable.
- Taking a smaller share for a saving. The total stays the same. Ask which bill falls.
- Publishing without a talk beforehand. Owners defend themselves. Have them check first.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What do run and change mean? | Operation, improvement, share as freedom |
| Working | How do you distribute shared costs? | Simple measure, understood, remainder visible |
| Advanced | Show costs or charge for them? | Trust in figures, influence, effect on behaviour |
| Architect | The board demands 10 percent less | Largest items, what is given up, fixed costs |

## LIST Remember
- By capability and not only by type of cost.
- The total must agree with bookkeeping.
- Rough and accepted beats exact and disputed.
- The measure controls behaviour.
- Not every smaller share is a saving.
- Cost per piece shows growth fairly.
- Let the owners check first.

# Questions

## THEORY EASY
What is the difference between showback and chargeback?
ANSWER: With showback, a department sees which IT costs it causes, but does not pay for them from its budget. With chargeback, the amount is really charged to its budget. Showing needs less effort, creates little quarrel and already changes behaviour. Charging has a stronger effect but needs recognised figures and the possibility for departments to influence their costs.
WHY: It is usually wise to begin with showing. In this phase the errors in the figures are found, without anyone suffering financial harm from them.

## MULTIPLE_CHOICE MEDIUM
Department B leaves a shared data centre and no longer has to bear its share of 500,000 euros. The data centre continues to run unchanged. How much has the company saved?
OPTIONS:
(*) Almost nothing, because the cost is only distributed among fewer users
( ) 500,000 euros a year
( ) 250,000 euros a year
( ) That depends on the number of users in department B
ANSWER: The bill for building, machines and staff stays the same. Only the distribution has changed, and the others pay more.
WHY: If B also has costs for its new solution, the company even pays more than before. A saving would arise only if something could be switched off or cancelled.

## THEORY MEDIUM
By which criteria do you choose a measure for distributing shared costs?
ANSWER: It should be easy to understand, be based on data that exists already, reflect roughly who uses how much, and reward desired behaviour. For workplace and login, the number of users is suitable; for storage, the amount. I consider how somebody would behave who wants to save, and whether this is good for the company. If a more exact measure hardly changes the result, I take the simpler one.
WHY: An unsuitable measure does harm: whoever is charged for each backup makes fewer backups.

## THEORY MEDIUM
Why is the cost per contract often more meaningful than the total cost of IT?
ANSWER: The total also rises if the company grows, without anything having become worse. The cost per contract relates the expense to the performance. If it falls while the business grows, IT is becoming more efficient. If it rises, it is worth looking for causes. In addition, business people understand it at once, because it can be compared with the income per contract.
WHY: One figure alone can deceive here too: with a sudden loss of contracts, the cost per contract rises, although IT has done nothing differently.

## SCENARIO MEDIUM
You present the costs by application for the first time. The head of sales says: "These figures are wrong. We never cost that much." What do you do?
ANSWER: I ask which figure they mean and show how it came about: licences, people, share of common services. We go through it together. If there is an error, I correct it and say so in the next round. If the figure is right, I ask what surprises them; often it is the share for common services or an old contract that nobody knew about. I agree on a talk with their team in order to look at the largest items. In future, owners get their figures a week before publication.
WHY: The first version always contains errors. If owners find them and they are corrected quickly, the figures become common figures.

## SCENARIO HARD
The board demands that IT costs fall by 10 percent, that is 6 million, within a year. What do you put before it?
ANSWER: I show where the 60 million go and which part can be changed within a year at all, since contracts and personnel are tied. Then I form packages: what costs nothing in service, such as unused licences and duplicate tools, perhaps 2 million; what means a noticeable loss, such as slower support or stopped projects, with the consequence for each; and what costs money first and saves later, such as switching off a system. For each item, the owner in the business has been consulted. I recommend a package and warn against cutting only the money for change, because then the operating costs will rise in the coming years.
WHY: Cutting projects is the quickest way, as it hurts no one immediately. But that is exactly how the expensive old landscape arose.

## THEORY HARD
How do you create cost transparency if employees do not record their hours and you do not want to introduce this?
ANSWER: I ask the team leads twice a year for a rough distribution of their teams over the most important applications, in steps of ten percent. As a check, I compare it with traces that arise anyway, such as the number of tickets, changes or on-call operations per application. Larger deviations are discussed. For the decision between applications, this is exact enough, because the differences are usually large. The uncertainty is stated with the figures. The data is used only at team level and not to assess individual people.
WHY: Recording hours to the minute seems exact, but it is often filled in on Friday from memory. It costs time and trust and hardly improves the decision.

## CODING MEDIUM
Write a Python function that distributes a shared cost in whole euros among departments according to their number of users, so that the sum of the parts is exactly the total amount.
ANSWER: Each department first gets the rounded-down share. The few euros left over go to those with the largest remainder. So the sum is always right, and nobody deviates from the exact value by more than one euro.
WHY: If each share is simply rounded, the sum can be a few euros too high or too low. In a report that has to agree with bookkeeping, this leads to questions.
EXAMPLE:
```python
def distribute(total, users):
    everyone = sum(users.values())
    if everyone == 0:
        raise ValueError("no users, so there is no measure for the distribution")
    exact = {name: total * n / everyone for name, n in users.items()}
    shares = {name: int(value) for name, value in exact.items()}
    left = total - sum(shares.values())
    for name in sorted(exact, key=lambda n: exact[n] - shares[n], reverse=True)[:left]:
        shares[name] += 1
    return shares


result = distribute(1000, {"Claims": 1, "Sales": 1, "Contracts": 1})
assert sum(result.values()) == 1000
assert sorted(result.values()) == [333, 333, 334]
```

# Subtopic: Measuring benefit

# Lesson

## TEXT Big picture
Measuring benefit means checking after an investment whether what was promised has arrived. It sounds natural and is rarely done. The project ends, the team moves on, and nobody asks. So the company does not learn how reliable its estimates are, benefits that would still have needed a small effort are left lying, and the next case is as optimistic as the last. Measuring is not for finding culprits. It serves to collect the benefit completely and to decide better next time.

## TEXT Level 1: Basics
You buy a rowing machine to become fitter. After a year it stands in the corner. If you had written down at the start "three times a week, and my resting pulse is 72", you would have noticed after a month that it was not working, and could have done something: another time, a partner, or selling it.

Without a value from before, you cannot even say whether anything has changed.

Our example: the online entry of claims in the insurance group. It was promised that calls would fall by 40 percent.

## TABLE Key terms
| Term | Meaning | Small example |
| Baseline | Value before the change | 1,000 calls a day |
| Target | Promised value with a date | 600 by December |
| Leading indicator | Shows early where it is heading | Share of online reports |
| Lagging indicator | Shows the final effect | Cost per claim |
| Benefit owner | Responsible for the arrival | Head of claims |
| Comparison group | Without the change | Company C, not yet moved |
| Post-implementation review | Look back afterwards | 6 and 12 months |

## CODE First example
A benefit card. It is filled in before the project begins, and that is the whole secret: afterwards nobody can remember the value from before. The line "side effect" prevents one good figure from hiding a bad one.
```text
Benefit           Fewer calls through online entry of claims
Owner             Head of claims (not the project lead)
Measured by       Calls about new claims per 100 claims, telephone system
Before            82  (average March to May)
Target            50  by December
Early sign        Share of claims reported online: 30% after 3 months
Side effect       Complaints about the entry: not above 2 per 1,000
What then?        8 people move from the phone to difficult claims
Look at it        after 3, 6 and 12 months
```

## STEPS Level 2: Working knowledge
How to measure benefit:
1. Choose one to three effects that count. More will not be followed.
2. Name an owner in the business for each.
3. Settle how it is measured, with data that exists already.
4. Record the value from before over several weeks, not only on one day.
5. Name an early sign that shows after weeks whether the direction is right.
6. Add a side effect that must not become worse.
7. Look at it after three, six and twelve months, with the owner.
8. If the effect is missing: find the cause and correct it, or stop.
9. Collect the results of all projects, and use them for the next estimates.

## DIAGRAM From promise to learning
Business case -> Benefit card : promise, owner
Benefit card -> Value before : measured first
Value before -> Project : begins now
Project -> Early sign : after 3 months
Early sign -> Correct : is something missing?
Early sign -> Effect after 12 months : on course
Effect after 12 months -> Better estimates : for next cases

## TEXT Level 3: Advanced
Before and after alone deceive. If calls fall by 30 percent, it may be due to the online entry, or to a mild winter with few storms. That is why the example does not measure calls but calls per 100 claims. Better still is a comparison: company C has not moved yet. If its calls have fallen as well, the effect does not come from the project.

Benefit does not come with the software but with the changed work. If the online entry exists, but every report is called back "for safety", nothing has been gained. In many cases, the missing benefit lies in such a habit and could be collected in weeks.

The people of the project are not the right judges. They have an interest in the result and are often already gone. The owner in the business has the effect in their budget. A neutral person, for example from finance, can check the calculation.

Not everything must be measured exactly. "Has the time from idea to product fallen from nine to about five months?" can be answered with three examples. Rough and honest is better than exact and beside the point.

When a figure becomes a target, people begin to improve the figure and not the matter. If "share of online reports" is rewarded, clerks will enter telephone reports online. So look at the side effect, and talk to people.

## CODE Production example
An experienced architect separates the effect of the project from what would have happened anyway, by comparing with a group without the change. This calculation is called difference in differences. It is better than "before and after", because the mild winter affects both groups and is thus removed.
```python
from statistics import mean

# calls about new claims per 100 claims, by month
changed = {"before": [83, 81, 82], "after": [66, 61, 56]}    # company A: online entry
compare = {"before": [79, 80, 78], "after": [75, 73, 74]}    # company C: not yet
complaints = {"before": 1.4, "after": 1.9}                   # per 1,000, company A
TARGET, LIMIT = -32, 2.0
CLAIMS_A, MINUTES, EURO_PER_HOUR = 120_000, 11, 48


def change(group):
    return mean(group["after"]) - mean(group["before"])


raw, anyway = change(changed), change(compare)
effect = raw - anyway
hours = -effect / 100 * CLAIMS_A * MINUTES / 60

print(f"before and after:         {raw:+.0f} calls per 100 claims")
print(f"would have come anyway:   {anyway:+.0f}")
print(f"effect of the project:    {effect:+.0f}, that is {effect / TARGET:.0%} of the promise")
print(f"last month alone:         {changed['after'][-1] - mean(changed['before']) - anyway:+.0f}, still improving")
print(f"complaints:               {'fine' if complaints['after'] <= LIMIT else 'too many'}"
      f" ({complaints['before']} to {complaints['after']}, limit {LIMIT})")
print(f"time gained in a year:    {hours:,.0f} hours, worth up to {hours * EURO_PER_HOUR / 1e6:.2f} million,")
print("                          if the people really do something else")
```

## TABLE This or that
| Aspect | Before and after | With comparison group | Random trial | Judgement of the users |
| Effort | Small | Medium | Large | Small |
| Certainty | Low, much else changes | Good | Very good | Low to medium |
| Needs | Value from before | Similar group without change | Assignment by chance | Honest answers |
| Choose when | Effect is large and clear | Introduction in waves | Digital services, many users | Soft effects, as an addition |

## TEXT Level 4: Architect
Introducing in waves gives you the comparison group for free. Whoever plans the measurement together with the rollout can prove the effect of the first wave before the second is paid for. This is an argument that finance likes.

Deal gently with bad results, or there will soon be only good ones. If the first head of department who honestly reports "only half" is punished, the next will find a better calculation. Ask instead: "What do we need for the other half, and what have we learned for the next estimate?"

Collect across all projects. If you know after three years that your projects bring on average 60 percent of the promised benefit and need 30 percent more money, you can calculate with this. It is unpleasant, and it makes every future decision better.

Measure architecture itself in the same way. How long does it take from idea to first use? How many applications have been switched off? How many projects use what already exists? Two or three such figures over years show whether the work has an effect.

And end the measuring as well. After twelve or eighteen months, the effect has become part of normal life. Whoever goes on measuring everything for ever drowns in reports.

## DIAGRAM Finding the missing half
Effect: 16 of 32 -> Why? : visit, watch
Why? -> Callback out of habit : 2 of 3 cases
Why? -> Entry not found : website
Callback out of habit -> New rule : only if unclear
Entry not found -> Link in the letter : 1 week of work
New rule -> Measure again : after 8 weeks
Link in the letter -> Measure again : after 8 weeks

## TEXT A design decision
After three months, the online entry shows only about half of the promised effect. Option one: report a success, because calls have fallen by 21. Option two: declare it a failure. Option three: name the real effect, look for the causes, and correct.

You recommend option three. The calls in the comparison company also fell by five, so about 16 belong to the project. The last month was already better than the first. In the call centre you see that clerks call back out of habit in two of three cases. A new rule and a link in the letter cost almost nothing. If the effect did not move after another three months, you would recommend not spending the money for the extension planned next.

## LIST Common mistakes
- No value from before. Nothing can be proven afterwards. Measure before the project begins.
- Success because the software is running. The benefit lies in changed work. Look at the effect.
- Ascribing every improvement to the project. Other things have an effect too. Look for a comparison.
- Punishing honest figures. From then on they are embellished. Ask what is missing.
- Twenty key figures. Nobody looks at them. One to three and a side effect.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why measure after the end of a project? | Collect the benefit, learn, better estimates |
| Working | How do you prepare the measurement? | Value before, owner, target, early sign |
| Advanced | How do you know that it was the project? | Comparison group, other causes, waves |
| Architect | The benefit is missing. What now? | Causes in daily work, correct, stop, learn |

## LIST Remember
- Without a value from before, there is no proof.
- The benefit belongs to a person in the business.
- Software alone brings nothing; changed work does.
- Compare with a group without the change.
- Watch one side effect.
- Bad results are welcome if they are honest.
- Use what you learn in the next estimate.

# Questions

## THEORY EASY
Why must the value from before be measured before a project begins?
ANSWER: Afterwards the old state no longer exists, and memories are unreliable. Without a starting value, nobody can say whether something has improved or by how much. In addition, measuring beforehand checks whether the data can be obtained at all, and sometimes shows that the problem is smaller than assumed. A few weeks or months are better than one day, because values vary.
WHY: Sometimes data can still be reconstructed later, for example from the telephone system. One should not rely on it, since storage periods end and systems are replaced.

## MULTIPLE_CHOICE EASY
Who should be responsible for the promised benefit arriving after a project?
OPTIONS:
( ) The project lead
(*) A person in the business whose area has the benefit
( ) The provider of the software
( ) The architecture team
ANSWER: This person can change the way of working, stays after the end of the project, and has the effect in their own budget.
WHY: The project lead delivers the precondition and then moves on. The benefit usually arises only months later, through changed work.

## THEORY MEDIUM
What is the difference between leading and lagging indicators, and why do you need both?
ANSWER: A lagging indicator shows the final effect, for example the cost per claim. It is what really counts, but it comes late and has many causes. A leading indicator shows early whether the direction is right, for example the share of claims reported online in the first weeks. With it, one can correct in time. It is only a sign: it can rise without the final effect following. So one looks at both.
WHY: If you look only at the lagging one, you learn of the failure after a year. If you look only at the leading one, you celebrate use without a benefit.

## THEORY MEDIUM
Why does a saving of ten minutes per case not automatically mean less cost?
ANSWER: The people are still there and are still paid. The time becomes money only if something follows from it: more cases with the same people, posts not filled again when somebody leaves, less overtime, or other valuable work. If this is not planned, the time spreads unnoticed over the day. So the business case should say what is to happen with the time, and the owner should plan for it.
WHY: Better quality or less stress may also be the aim. That is legitimate, but then it should be stated as such, and not as a saving in euros.

## SCENARIO MEDIUM
A project reports: "Processing time has fallen by 25 percent since our system was introduced." How do you check whether this is due to the system?
ANSWER: I ask how it was measured, over which period, and whether the same kind of cases was compared. Then I ask what else has changed: season, number of cases, additional people, other rules. I look for a comparison, for example a region without the new system in the same period. If its time fell by 10 percent as well, about 15 points belong to the project. I also look at a side effect, such as errors or complaints. I say the result with its uncertainty.
WHY: Usually nobody has deceived. Those involved see the improvement and their own work and connect the two; the comparison is simply missing.

## SCENARIO HARD
In your review, six of ten completed projects have not reached even half of the promised benefit. The board wants to know who is responsible. What do you answer?
ANSWER: I say that a pattern like this has causes in the system and not in six people. I show what the projects had in common, for example optimistic estimates without comparison, no owner in the business, changed software but unchanged work. I propose three changes: a benefit owner before approval, money in stages, and a correction of estimates by our own experience. For the six projects, we examine where the missing benefit could still be collected with little effort. I ask the board to accept the honest figures as progress, because otherwise there will be no more of them next year.
WHY: The search for culprits would be satisfying and would lead to embellished reports. The value of the review lies in the next ten decisions becoming better.

## THEORY HARD
How can you use the introduction in waves to measure the effect of a change reliably?
ANSWER: While the first wave already works with the new way, the others still work as before and serve as a comparison. I measure the same figures in all groups before the start and during the first wave. The difference in the change between the groups shows the effect, since influences such as weather or season hit all of them. It is important that the groups are similar, or at least developed similarly before. When the second wave starts, the effect should show there as well; this strengthens the result.
WHY: If the best group begins, the effect is overestimated. If possible, one should therefore determine the order by chance or at least not by motivation.

## CODE_OUTPUT MEDIUM
What does this Python program print, and what does it mean?

```python
changed = {"before": 80, "after": 60}
compare = {"before": 70, "after": 63}

raw = changed["after"] - changed["before"]
anyway = compare["after"] - compare["before"]
print(raw, anyway, raw - anyway)
```
ANSWER: It prints `-20 -7 -13`. In the group with the change, the value fell by 20. In the comparison group it fell by 7, without any change. So about 13 are to be ascribed to the project.
WHY: This assumes that both groups would have developed equally without the project. If the comparison group had a special event of its own, the calculation would be wrong.
