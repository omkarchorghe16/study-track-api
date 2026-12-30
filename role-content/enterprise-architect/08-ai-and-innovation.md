# Topic: AI and Innovation

# Lesson

## TEXT Big picture
New technology comes in waves, and each brings the same question to the board: do we have to do something, and what? With artificial intelligence, the question is louder than ever. In most companies there are dozens of trials, some impressive demonstrations, and few that have changed daily work. The task of the enterprise architect is neither to push nor to brake. They help to choose where it is worthwhile, create the common basis so that not every department builds its own, and ensure that risks are recognised. The same tools apply to the technology after the next one.

## TEXT Level 1: Basics
When electricity came into the factories, many owners simply replaced the large steam engine with a large electric motor. Little became better. Only when each machine got its own small motor could the factory be arranged in a new way, and then production rose strongly. That took decades.

The lesson: a new technology in the old process brings little. The benefit comes when the work is arranged differently.

Our example is the insurance group with 4,000 employees and 31 AI trials.

## TABLE Key terms
| Term | Meaning | In the insurance group |
| Artificial intelligence (AI) | Systems that derive results from data | Judging pictures of damage |
| Language model | AI that understands and writes text | Drafting letters |
| Use case | Particular purpose with a benefit | Summarise a claim file |
| AI governance | Rules and responsibility for AI | List of all systems, risk classes |
| Innovation | New thing that has an effect | Payment in 10 minutes |
| Pilot | Trial in real work | 40 clerks, 8 weeks |

## STEPS Level 2: Working knowledge
How to approach AI at company level:
1. Begin with the aims of the company and not with the technology.
2. Collect what is already being tried. You will be surprised.
3. Choose a few use cases with a measurable benefit and bearable risk.
4. Provide a common basis: access to models, data, protection, measurement.
5. Set simple rules by risk, and make the allowed way easy.
6. Change the process and not only the tool.
7. Decide after each trial: extend, change or end.
8. Look twice a year at what has become possible.

## DIAGRAM From the wave to the benefit
Company aims -> Use cases : where does it help?
New technology -> Use cases : what is possible?
Use cases -> Trials : few, measured
Common basis -> Trials : models, data, rules
Trials -> End : no benefit, learned
Trials -> Process changed : benefit proven
Process changed -> Company aims : effect

## TEXT Level 3: Advanced
Trials are easy and operation is hard. A demonstration needs a good example. Operation needs reliable data, rights, monitoring, a way for errors, and people who trust it. Most of the effort lies there, and most of the 31 trials have not planned for it.

The advantage seldom lies in the model, because everyone can buy the same one. It lies in your own data, in your knowledge of the process and in how quickly you learn. That is what you should invest in.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Where do we use AI, and what do we need for it? | AI strategy |
| How do we keep risk and law under control? | AI governance |
| How do we deal with the next new technology? | Emerging technology |

## TEXT Level 4: Architect
Be the calm voice. If the board has seen a demonstration and wants "AI everywhere", ask about the three processes in which it would be most noticeable. If others say "that is only hype", show what 40 clerks have really saved.

And separate what changes quickly from what remains. Models change every few months. Clean data, clear responsibility, good interfaces and people who like to learn remain valuable whichever technology comes. Investing in these is right in any case.

## TEXT A design decision
31 trials are running in the group. Option one: let them all go on, for the sake of creativity. Option two: stop all and found a central AI department. Option three: examine all in three weeks, continue the best five with real money, end the others with thanks, and set up a small common basis.

You recommend option three. 31 trials without a chance of operation tie up people and cause disappointment. A central department would be far away from the clerks and their cases. The five are carried by the departments; the common team provides access, protection and measurement. If there were only three trials, one could simply let them go on.

## LIST Common mistakes
- Beginning with the technology. One looks for a problem to fit it. Begin with the aim.
- Collecting trials. None goes into operation. Few, with a decision at the end.
- Putting AI into the old process. Little changes. Arrange the work anew.
- Rules only as prohibitions. People use private tools. Offer an allowed, easy way.

## LIST Remember
- The aim first, then the technology.
- Operation is harder than the demonstration.
- The advantage lies in data, process and learning.
- Few trials with a clear end.
- Invest in what remains.

# Subtopic: AI strategy

# Lesson

## TEXT Big picture
An AI strategy says for what a company uses artificial intelligence, what it needs for this, and what it deliberately does not do. It is needed because otherwise two things happen: every department buys its own tool, and the really valuable uses, which need data from several departments, do not come about. It is not a separate plan beside the company's strategy. The best AI strategy of an insurer perhaps consists of one sentence: "Simple claims are settled in ten minutes, and our experts have time for the difficult ones."

## TEXT Level 1: Basics
Imagine you get 100 very diligent new assistants. They read quickly, write well, never get tired, but sometimes claim wrong things with conviction, and know nothing about your company.

You would not say "let everyone take one". You would ask: which work suits them? What do they have to know? Who checks them? And what may they never decide alone?

Our example is the insurance group and its claims department with 900 employees.

## TABLE Key terms
| Term | Meaning | Small example |
| Use case | A purpose with a user and a benefit | Summary of the claim file |
| Assistance | AI proposes, a person decides | Draft of a letter |
| Automation | AI decides within limits | Glass damage under 500 euros |
| Agent | AI carries out several steps itself | Requests missing documents |
| Common basis | Shared access, protection, measurement | One gateway to all models |
| Evaluation | Regular check with known cases | 500 files with solutions |
| Human in the loop | A person checks or decides | Rejections only by people |

## CODE First example
A comparison of use cases on one page. Three questions are enough at first: what does it bring, can we do it, what happens if it is wrong? The last column shows that a high benefit alone does not decide.
```text
Use case                          Benefit    Data ready?  If it is wrong      Decision
--------------------------------  ---------  -----------  ------------------  ---------------
Summary of the claim file         high       yes          clerk notices it    begin now
Draft letters to customers        medium     yes          clerk notices it    begin now
Check glass damage by picture     high       partly       50 to 500 euros     trial, 8 weeks
Find fraud                        high       partly       innocent suspected  hint to experts
Reject claims automatically       high       partly       serious harm        no
Chat about the canteen menu       very low   yes          nothing             not our money
```

## STEPS Level 2: Working knowledge
How to develop an AI strategy:
1. Take the two or three most important aims of the company.
2. Go into the departments and look at the work. Where do people read, search, copy, write?
3. Collect use cases, and assess benefit, feasibility and damage in case of an error.
4. Choose three to five. Include one that touches several departments.
5. Name what they need in common: data, access to models, protection, measurement, training.
6. Build this basis along with the first use cases and not before them.
7. Decide what you buy and what you build. Common things are bought, special things built.
8. Change the process, with the people who do the work.
9. Measure benefit and errors. After a fixed time: extend, change or end.

## DIAGRAM Common basis, different uses
File summary -> AI gateway : one access
Letter drafts -> AI gateway : one access
Picture check -> AI gateway : one access
AI gateway -> Model provider 1 : chosen per task
AI gateway -> Model provider 2 : chosen per task
AI gateway -> Costs, logs, protection : in one place
Company data -> File summary : with the user's rights
Test cases -> AI gateway : checks each change

## TEXT Level 3: Advanced
Assistance and automation are different worlds. In assistance, a person notices errors, as long as they really look. In automation, the system needs limits, monitoring and a way to complain. Many companies begin with assistance, gather experience, and automate only parts in which the error rate is known.

Benefit arises unevenly. If clerks save 20 minutes per file but the file then waits three days for an expert, the customer notices nothing. Look at the entire way and not at the single step.

General assistants for all employees are quickly introduced and hard to assess. Many save a little, and nobody can prove it. Special uses in one process take longer, but their effect can be measured. Most companies need both, with different expectations.

Independence from one model is worth more here than elsewhere, because models change quickly in ability and price. A common gateway through which all go makes a change possible. What really decides on it, though, are your own test cases: with 500 checked files, one knows within a day whether a new model is better for you.

The costs of use grow with success. A trial with 40 people costs almost nothing. 4,000 employees and agents that call the model fifty times per case are a considerable item. So calculate per case and not per month.

## CODE Production example
An experienced architect calculates use cases as a flow and not as saved minutes. This program compares them including errors, checking and the cost of the models. It is better than a list of ideas with stars, because it shows when a use is worthwhile only if people check less, and what an error really costs.
```python
from dataclasses import dataclass

HOUR = 48.0  # euros per working hour


@dataclass(frozen=True)
class UseCase:
    cases: int              # per year
    minutes_now: float
    minutes_after: float    # including checking by a person
    use: float              # share of cases in which it is really used
    errors: float           # share of undetected errors, in addition to today
    error_cost: float       # euros per undetected error
    model_cost: float       # euros per case
    fixed: float            # euros a year: team, operation, measurement

    def yearly(self):
        n = self.cases * self.use
        saved = n * (self.minutes_now - self.minutes_after) / 60 * HOUR
        return saved, n * self.errors * self.error_cost, n * self.model_cost, self.fixed


USES = {
    "File summary": UseCase(180_000, 22, 14, 0.7, 0.002, 150, 0.12, 220_000),
    "Letter drafts": UseCase(400_000, 9, 6, 0.6, 0.001, 40, 0.03, 120_000),
    "Glass damage, automatic": UseCase(60_000, 18, 3, 0.55, 0.02, 180, 0.25, 260_000),
    "Rejecting automatically": UseCase(25_000, 45, 5, 0.8, 0.03, 4_000, 0.40, 300_000),
}

print(f"{'thousand euros a year':<25}{'time':>7}{'errors':>8}{'models':>8}{'fixed':>7}{'result':>8}")
for name, use in USES.items():
    saved, errors, models, fixed = (v / 1000 for v in use.yearly())
    print(f"{name:<25}{saved:>7.0f}{errors:>8.0f}{models:>8.0f}{fixed:>7.0f}"
          f"{saved - errors - models - fixed:>8.0f}")
```

## TABLE This or that
| Aspect | Assistant for everyone | Built into bought software | Own special use | Own model |
| Start | Weeks | With the next update | Months | A year and more |
| Advantage over others | None | None | Possible | Rare |
| Proof of benefit | Difficult | Medium | Good | Good |
| Effort | Licences, training | Small | Data, process, tests | Very high |
| Choose when | Broad relief, learning | Common tasks | Core processes, own data | Special need that nothing else meets |

## TEXT Level 4: Architect
Ask at every demonstration: "What happens on the day after the introduction?" Who corrects errors, who is allowed to see which data, what happens if the provider changes the model? These questions do not kill the idea; they make it viable.

The difficult part is not the technology but the changed work. If simple claims are settled by themselves, clerks have only difficult ones all day. This is more tiring, needs other abilities and a different way of measuring performance. And where do beginners learn, if the simple cases disappear? Raise these questions early, together with the heads of department and the works council.

Resist the wish for a large separate plan. A data platform for AI for 20 million, whose first use comes in three years, is the old mistake with a new name. Build as much of the common basis as the next three uses need.

Be honest about the effect. In the example, letters bring something, summaries much, and automatic rejection results in a loss, although it saves the most time per case. Its errors cost more than they save, not to mention the harm to people. Such a calculation convinces a board more than any warning.

And renew the picture. What was impossible a year ago may be easy today. Keep a list of the ideas you have put aside, with the reason, and test it twice a year with your test cases.

## DIAGRAM From trial to operation
Idea -> Test with 500 old cases : 2 weeks
Test with 500 old cases -> Trial with 40 people : good enough
Test with 500 old cases -> Put aside, with reason : not good enough
Trial with 40 people -> Benefit measured? : 8 weeks
Benefit measured? -> Operation : owner, monitoring, training
Benefit measured? -> Put aside, with reason : no
Put aside, with reason -> Idea : again in 6 months

## TEXT A design decision
The board wants to give all 4,000 employees an AI assistant for 1.2 million a year. Option one: buy it for all. Option two: refuse and put the money into claims. Option three: 600 licences for those who write and search a lot, and the rest of the money into two uses in claims.

You recommend option three. The benefit of a general assistant varies greatly between professions, and 600 people for half a year show where it is used. The two uses in claims have an owner and a figure. After six months, licences go where they were used. If the provider included the assistant in the present contract at no charge, you would release it for everyone, with training and rules, since otherwise employees use private tools.

## LIST Common mistakes
- Strategy as a list of tools. It is out of date in half a year. Begin with aims and processes.
- Adding up saved minutes. The effect does not arrive. Look at the whole process.
- First the large platform. Nobody uses it for years. Build with the first uses.
- No test cases. Nobody knows whether a new model is better. Collect them from the start.
- Forgetting the people. The tool is not used or is trusted blindly. Train and arrange the work together.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Where would you begin with AI? | Aim, process, benefit, risk, small trial |
| Working | How do you choose among 30 ideas? | Benefit, data, damage by errors, a few |
| Advanced | What belongs in a common AI basis? | Access, rights, costs, protection, test cases |
| Architect | Why do trials not reach operation? | Process unchanged, data, owner, no measurement |

## LIST Remember
- An AI strategy is part of the company's strategy.
- Look at the work before you look at tools.
- Assistance first, automation where errors are known.
- Your own test cases are your most valuable possession.
- Build the basis with the uses.
- Calculate errors and checking.
- Test ideas you have put aside again.

# Questions

## THEORY EASY
What is the difference between assistance and automation when using AI?
ANSWER: In assistance, the AI makes a proposal, for example the draft of a letter, and a person checks and decides. In automation, the system decides by itself within set limits, for example paying glass damage under 500 euros. Automation therefore needs known error rates, limits, monitoring, samples and a way for those concerned to object. Assistance is the safer beginning, as long as people really check.
WHY: With assistance there is a hidden danger: if the proposal has been right a hundred times, nobody looks at the hundred-and-first. So checks with known errors are useful here too.

## MULTIPLE_CHOICE EASY
What gives a company a lasting advantage with AI that competitors cannot simply buy?
OPTIONS:
( ) Access to a well-known language model
( ) An AI assistant in the office programs
(*) Its own data, knowledge of its processes and the ability to learn quickly
( ) The largest number of trials
ANSWER: Everyone can get models and assistants. What is special arises from the company's own data and from how it arranges its work with them.
WHY: That does not mean that bought tools are useless. They keep one up to the standard of the others, but do not set one apart.

## THEORY MEDIUM
Why do many AI trials never reach daily operation?
ANSWER: The trial shows that something is possible with selected examples. For operation, much more is missing: reliable data with access rights, connection to the systems, monitoring, a way for errors, an owner with a budget, and trained people. Often the process was not changed, so the tool is an additional step. And often nobody had settled beforehand which result would lead to an extension. The remedy is to choose few trials, plan operation from the start, and agree on a decision date.
WHY: Not every trial has to go into operation; ending with an insight is a result. What is bad are trials that neither end nor grow.

## THEORY MEDIUM
What belongs in a common AI basis for a company, and what does not?
ANSWER: What all uses need and what is hard to do well singly belongs in it: controlled access to models of several providers, protection of personal data, logs, a view of costs, a way to test with known cases, and examples and training. The uses themselves, their processes, their texts and the judgement of their quality do not belong in it, because only the departments understand these. The basis grows with the first uses.
WHY: If the central team takes over the uses too, it becomes a waiting line. If there is no basis, 31 trials solve data protection 31 times.

## SCENARIO MEDIUM
A head of department has seen a demonstration and wants to buy an AI product for 400,000 a year immediately. What do you do?
ANSWER: I ask what impressed them and which problem it would solve for them. Then I propose a test with 200 of our own real cases, with data protection clarified, instead of the seller's examples. We settle beforehand what result would justify the purchase. At the same time I look at whether we already have something similar, how it would be connected, what an error would cost, and how we get out of the contract. This takes two to three weeks. If the test is good, I support the purchase, first with a small number of users.
WHY: Demonstrations show the best case. Your own cases contain bad scans, abbreviations and exceptions, and these decide whether the product is useful in daily work.

## SCENARIO HARD
The clerks are saving 20 minutes per file through AI summaries, but the time until payment has not changed. The board is disappointed. What do you examine?
ANSWER: I follow a file from the report to the payment and measure working and waiting time. Probably the file lies for days before a check by experts or before a missing document arrives; the 20 minutes were not the bottleneck. Then I look for what shortens the waiting: requesting documents automatically on the first day, giving clerks the right to decide in clear cases, using the freed time for the expert check. The saved time is real, but it must be used at the right place. I show the board the course of the file and propose one change with a figure.
WHY: Speeding up a step that is not the bottleneck only makes the pile before the bottleneck higher. That is true of every technology, not only AI.

## THEORY HARD
How do you remain able to act when models and prices change every few months?
ANSWER: I separate what changes quickly from what is lasting. The uses reach models through a common access, so that a change is a setting and not a rebuilding. For each use there is a set of our own test cases with evaluated results, which shows within a short time whether another model is better or cheaper. Texts and settings are kept under version control. Contracts have short terms. Data, processes and rights are independent of the model. Special functions of a provider are used knowingly, where the benefit is large.
WHY: Without test cases, one does not dare to change, even if it would technically take minutes. So they are the real key to independence.

## CODING MEDIUM
Write a Python function that calculates from which share of undetected errors an AI use is no longer worthwhile. Given are the saved minutes per case, the cost of an hour, the model cost per case and the cost of an error.
ANSWER: Per case, the use brings the saved time in euros minus the cost of the model. It is worthwhile as long as the expected cost of errors, share times cost, is smaller. The limit is therefore the quotient of the two. If the time saved does not even cover the model cost, the limit is zero.
WHY: The result is a target for the test with known cases. If the measured error rate is close to the limit, one should reckon with uncertainty and not automate. Damage to people cannot be weighed against saved minutes.
EXAMPLE:
```python
def highest_error_rate(saved_minutes, hour_cost, model_cost, error_cost):
    if error_cost <= 0:
        raise ValueError("an error must have a cost")
    gain = saved_minutes / 60 * hour_cost - model_cost
    return min(max(gain / error_cost, 0.0), 1.0)


# glass damage: 15 minutes saved, an error costs 180 euros
assert round(highest_error_rate(15, 48, 0.25, 180), 3) == 0.065
# rejecting a claim: 40 minutes saved, an error costs 4,000 euros
assert round(highest_error_rate(40, 48, 0.40, 4_000), 4) == 0.0079
```

# Subtopic: AI governance

# Lesson

## TEXT Big picture
AI governance ensures that a company knows where it uses artificial intelligence, who is responsible, which risks there are, and that laws are kept. It exists because AI differs from other software: it can be wrong without an error message, treat groups of people unequally without anyone intending it, and change its behaviour when the provider changes the model. At the same time it must not become a brake. If the allowed way takes three months, employees use their private account, and then nobody knows anything any more.

## TEXT Level 1: Basics
In a kitchen, there are different rules for a butter knife and a slicing machine. Nobody asks for permission for the butter knife. The slicing machine needs instruction, a guard and somebody who is responsible. And certain things are not done at all.

This is precisely the idea: the rules depend on what can happen, and not on whether "AI" is written on it.

Our example is the insurance group. It uses AI for letters, pictures of damage, choosing applicants, and calculating prices in life insurance.

## TABLE Key terms
| Term | Meaning | Small example |
| AI inventory | List of all uses | 47 entries |
| Risk class | How strict the rules are | Low, medium, high, forbidden |
| Bias | Systematic disadvantage of a group | Older people rejected more often |
| Transparency | People know that AI is involved | Note in the chat |
| Human oversight | A person can check and stop it | Rejection only by an expert |
| Drift | Quality falls over time | New car models in the pictures |
| Shadow AI | Use without the company's knowledge | Private chat account |

## CODE First example
An entry in the inventory. It is short, so that it is filled in. The decisive lines are "who is affected" and "what if it is wrong", because the class depends on them and not on the technology.
```yaml
name: Check of glass damage by picture
owner: Head of claims
purpose: Proposes whether the damage is plausible and what it costs
who_is_affected: customers
decides_itself: yes, up to 500 euros in the customer's favour
if_it_is_wrong: too little or too much is paid; customer can object
data: pictures, may contain faces and number plates
model: provider X, version fixed
risk_class: medium
people: rejections only by a clerk; 2% sample every week
stop_if: more than 3% wrong in the sample
last_check: 2026-02-10
```

## STEPS Level 2: Working knowledge
How to set up AI governance:
1. Set up a list of all uses, including those hidden in bought software.
2. Settle three or four risk classes by effect on people and the company.
3. For each class: what has to be done, who decides, how long may it take?
4. Name what is not done at all.
5. Offer an allowed way for daily use: secure tools, simple rules, one hour of training.
6. For higher classes: check data, test by groups of people, human oversight, description.
7. Watch in operation: quality, complaints, changes of the model.
8. Settle what happens in an incident, and who may switch it off.
9. Compare with law, together with legal, and check it regularly.

## DIAGRAM The way depends on the risk
New AI use -> Who is affected? How badly? : 5 questions
Who is affected? How badly? -> Low : for example drafts
Who is affected? How badly? -> Medium : for example glass damage
Who is affected? How badly? -> High : for example applicants
Who is affected? How badly? -> Not allowed : harm, forbidden by law
Low -> Entry, use at once : same day
Medium -> Test, owner, samples : 2 weeks
High -> Full check with legal : before each start

## TEXT Level 3: Advanced
In the EU, the AI Act (Regulation (EU) 2024/1689) sets duties by risk. Certain practices are forbidden. For high-risk systems there are extensive duties, for example risk management, data quality, documentation, human oversight. These include, among others, systems for choosing applicants, and for assessing risk and prices for people in life and health insurance. In 2026, the dates for high-risk systems were postponed: to 2 December 2027 for the stand-alone systems named in the law, and to 2 August 2028 for those in regulated products. Certain duties of transparency, for example saying that one is talking to a machine, have applied since August 2026. The details depend on the role, whether one offers a system or only uses it. Always clarify the current state with your legal department.

Average values hide injustice. A system can be right in 95 percent of all cases and only in 80 percent for a small group. So measure by groups, as far as this is legally permitted, and compare the kinds of error too.

"A person checks it" is often an illusion. If a clerk confirms 200 proposals a day, they do not check. Oversight works only if the person has time, knows the reasons, may decide differently, and does so now and then. Measure how often people deviate. If it is never, nobody is looking.

Bought software contains AI that nobody ordered. With an update, the applicant system suddenly gets an "intelligent ranking". So the question of AI belongs in the approval of purchases and updates.

And the prohibition does not work alone. If employees use private tools, the reason is usually a real need. An allowed tool that is almost as good solves more than ten warnings.

## CODE Production example
An experienced architect has the most important questions answered by numbers from operation. This check runs every week for a use. It is better than a one-off approval, because it detects when quality falls, when a group is treated worse, and when human checking has become a formality.
```python
from math import sqrt


def share_with_range(hits, n):
    """Share and a 95% range (Wilson); with few cases, the range is wide."""
    if n == 0:
        return 0.0, 0.0, 1.0
    p, z = hits / n, 1.96
    centre = (p + z * z / (2 * n)) / (1 + z * z / n)
    half = z * sqrt(p * (1 - p) / n + z * z / (4 * n * n)) / (1 + z * z / n)
    return p, centre - half, centre + half


def weekly_check(sample, overruled, limit=0.03):
    """sample: group -> (wrong, checked). overruled: (changed by people, proposals)."""
    wrong, checked = (sum(v[i] for v in sample.values()) for i in (0, 1))
    p, low, high = share_with_range(wrong, checked)
    if low > limit:
        yield f"STOP: {p:.1%} wrong, clearly above the limit of {limit:.0%}"
    elif high > limit:
        yield f"watch: {p:.1%} wrong, could be above {limit:.0%} (up to {high:.1%}): check more cases"
    for group, (w, n) in sample.items():
        gp, glow, _ = share_with_range(w, n)
        rest = share_with_range(wrong - w, checked - n)
        if glow > rest[2]:
            yield f"unequal: {group} {gp:.1%} wrong, all others {rest[0]:.1%}"
    changed, proposals = overruled
    if proposals >= 200 and changed / proposals < 0.005:
        yield f"people changed {changed} of {proposals} proposals: is anyone really checking?"


week = {"18 to 39": (6, 410), "40 to 64": (8, 520), "65 and older": (17, 190)}
for finding in weekly_check(week, overruled=(1, 900)):
    print("-", finding)
```

## TABLE This or that
| Aspect | Forbid | Approve each use | Classes by risk | No rules |
| Speed | Nothing happens officially | Slow | Quick for harmless things | Quick |
| Overview | None, private use | Good at first | Good | None |
| Protection for people | Apparent | High, but overloaded | Where it is needed | None |
| Effort | Low | Very high | Medium | Low, until the incident |
| Choose when | For a few weeks until rules exist | A handful of uses | Normal case | Never |

## TEXT Level 4: Architect
Build on what exists. Data protection, security, purchasing and risk management already have procedures. AI needs a few additional questions in them and not a ministry of its own. Five more questions in the approval of purchases reach more than a new committee.

Responsibility lies with the business. The head of claims is responsible for decisions on claims, whether a person or a system proposes them. "The AI decided that" is not an explanation, neither to the customer nor to the authority. State this at the beginning, and the interest in tests rises by itself.

Consider those who are affected. A customer whose claim is judged wrongly by a system needs a person whom they can reach, an understandable reason, and a correction. This is a legal question and also simply decent. Test this way yourself: call and object.

Prepare for the incident. The question is not whether an AI use will one day do something embarrassing or harmful, but whether you will notice it, can stop it, and know who was affected. An hour's exercise with a made-up case shows what is missing.

And check your own rules by their effect. If the list has not grown for six months, although everyone talks about AI, then it is not true. Then the way is too difficult.

## DIAGRAM What happens in an incident
Sample or complaint -> Is somebody harmed? : same day
Is somebody harmed? -> Switch off, people take over : yes or unclear
Is somebody harmed? -> Watch closely : no
Switch off, people take over -> Who was affected? : from the logs
Who was affected? -> Correct and inform : customers
Who was affected? -> Report if required : legal decides
Correct and inform -> New test case : never again unnoticed

## TEXT A design decision
Human resources wants to use a bought system that puts applicants in an order. Option one: allow it, because the provider says it is lawful. Option two: forbid AI in human resources altogether. Option three: treat it as high risk, begin without the ranking, and check.

You recommend option three. Choosing applicants belongs to the areas that the AI Act classes as high risk, and errors affect people's careers. The system may first sort documents and arrange appointments. The ranking stays off until legal, the works council and a test for unequal treatment have given their agreement. If the provider cannot show how it tested, that is itself an answer. If the system only recognised duplicate applications, it would be a low-risk case.

## LIST Common mistakes
- Rules by technology and not by effect. Harmless things are slowed, dangerous ones slip through. Ask who is affected.
- A one-off approval. Quality falls later. Watch it in operation.
- Only looking at the average. Small groups suffer unnoticed. Measure by groups.
- "A person checks it" without time and knowledge. It is a signature. Measure how often they deviate.
- Prohibition without an offer. Private tools are used. Provide an allowed one.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why does AI need its own rules? | Errors without a message, unfairness, change |
| Working | How do you classify AI uses? | Who is affected, effect, decides itself, law |
| Advanced | How do you make human oversight real? | Time, reasons, right to differ, measure deviation |
| Architect | Employees use private AI tools | Understand the need, allowed offer, simple rules |

## LIST Remember
- Rules follow the effect on people.
- Without a list there is no governance.
- Responsibility stays with the business.
- Measure by groups, not only on average.
- Oversight must be able to say no.
- Practise the incident.
- Dates of laws change; check them.

# Questions

## THEORY EASY
What should an AI inventory contain for each use?
ANSWER: Name, purpose, owner from the business, who is affected by the results, whether the system decides itself or proposes, what happens in case of an error, which data it uses, which model and provider are behind it, the risk class, how people supervise it, and when it was last checked. It should be so short that it is filled in within ten minutes. AI functions in bought software belong in it as well.
WHY: The most important lines are those on effect. The technical details help later, for example if a provider withdraws a model.

## MULTIPLE_CHOICE MEDIUM
A clerk confirms 300 proposals of an AI system each day and has not deviated from any in three months. What does this most likely mean?
OPTIONS:
( ) The system is free of errors
( ) The human oversight is working perfectly
( ) The clerk is particularly experienced
(*) The checking has become a formality, and the oversight should be redesigned
ANSWER: No system is right in thousands of cases without exception, and at this number there are only one or two minutes per case. So errors are probably not being noticed.
WHY: Useful measures are fewer but selected cases, mixing in known errors, showing reasons, and enough time. A sample checked by a second person shows the real quality.

## THEORY MEDIUM
Why is it not enough to know the average accuracy of an AI system?
ANSWER: The average is determined by the large groups. A small group can be treated much worse without this being visible in the total, for example older customers or people with foreign names. The kind of error is also hidden: a justified claim that is rejected harms more than one that is paid too generously. So I look at errors by kind and by group, as far as this is legally allowed, and with a range, since small groups have few cases.
WHY: The cause often lies in the data: the system learned from decisions of the past, in which the group was rare or already at a disadvantage.

## THEORY MEDIUM
How do you prevent AI rules from slowing down every harmless use?
ANSWER: By classes that depend on the effect. For a low risk, such as drafts that a person rewrites, an entry in the list and the use of an allowed tool are enough, on the same day. For a medium risk there is a short check with a promise on time. Only for a high risk is there the full examination with legal and data protection. Five simple questions lead to the class. For daily use, there is an approved tool with rules on one page.
WHY: If everything is treated as dangerous, the few specialists spend their time on harmless cases and have none left for the choice of applicants.

## SCENARIO MEDIUM
You learn that many employees copy customer letters into a private AI chat to get answers formulated. What do you do?
ANSWER: I regard it as a sign of a need and as a data protection problem at the same time. With security and data protection, I clarify at once what may have happened and whether something must be reported. The employees get a clear, friendly message: what is not allowed and why, and from when there will be an allowed way. I press for this offer to come quickly, in weeks: an approved tool with a contract, protected data and a simple guide for letters. I do not look for culprits, except in cases of deliberate harm. Then I ask how much time it saves, since this is a promising use.
WHY: A mere prohibition only moves the use to the private phone. People want to do their work well, and have found the tool themselves.

## SCENARIO HARD
The weekly sample shows that the system for glass damage is wrong for customers over 65 clearly more often than for others. What do you do?
ANSWER: I check quickly whether the difference is more than chance, given the number of cases, and what kind of errors they are. If these customers are getting too little, the automatic decision is stopped for all or for the cases concerned, and people take over. Then we look for the cause: perhaps they send blurred pictures more often, or drive older cars that are rare in the training data. From the logs we determine who was affected, examine these cases again and correct payments. Legal and data protection decide on informing people and on reports. The system is only switched on again when the test by groups is passed, and this test then runs permanently.
WHY: That nobody intended it changes nothing for those concerned. The cause is often in the process and not in the model; help with taking pictures might achieve more than a new model.

## THEORY HARD
How does the EU AI Act regulate the use of AI in principle, and what does it mean for an insurer?
ANSWER: It regulates by risk. Some practices are forbidden. Extensive duties apply to high-risk systems, for example for risk management, data, documentation and human oversight. For some others there are duties of transparency, and the rest is largely free. It distinguishes between those who offer a system and those who use it. For an insurer, assessing the risk and price for people in life and health insurance and choosing applicants are high-risk areas. The dates for the high-risk duties were postponed in 2026 to December 2027 and August 2028. In practice: set up an inventory, classify uses, clarify the role, and begin with the high-risk ones, always with the legal department.
WHY: Data protection, equal treatment and supervisory law apply in addition and at once, whatever the dates of the AI Act are.

## CODE_OUTPUT MEDIUM
What does this Python program print, and why is the average deceptive?

```python
sample = {"under 65": (14, 930), "65 and older": (17, 190)}

wrong = sum(w for w, _ in sample.values())
checked = sum(n for _, n in sample.values())
print(f"all: {wrong / checked:.1%}")
for group, (w, n) in sample.items():
    print(f"{group}: {w / n:.1%}")
```
ANSWER: It prints `all: 2.8%`, `under 65: 1.5%` and `65 and older: 8.9%`, each on its own line. In total, the system is below a limit of 3 percent. In the smaller group, it is wrong about six times as often as in the other.
WHY: The large group dominates the average. Whoever looks only at the total would call the system fine, week after week.

# Subtopic: Emerging technology

# Lesson

## TEXT Big picture
Every year new technologies are announced that are supposed to change everything. Some do, most do not, and nearly all take longer than promised. A company needs a way to deal with this without running after everything or missing something important. This is less about foresight than about a method: watch with little money, try with a clear question, decide by results, and be able to act quickly when it becomes serious. Those who try nothing do not notice when the time has come. Those who try everything finish nothing.

## TEXT Level 1: Basics
A good gardener has a small bed for experiments. Every year they plant two or three new things there. Most do not come back. If one grows well for two summers, it gets a place in the large garden. Nobody would replant the entire garden because of a beautiful picture in a catalogue. And nobody would grow only what their grandfather grew.

Our example: the insurance group considers sensors in houses that report water damage early.

## TABLE Key terms
| Term | Meaning | Small example |
| Emerging technology | New, not yet proven | Water sensors, passkeys |
| Hype | Expectation larger than ability | "Will replace all branches" |
| Horizon | When it could matter to us | Now, 1 to 3 years, later |
| Experiment | Trial with a question and an end | 300 houses, 6 months |
| Option | Small amount for a later possibility | 80,000 for the right to decide |
| Kill criterion | What leads to the end | Fewer than 40% stay on |
| Scaling | From trial to normal use | 60,000 houses |

## CODE First example
The description of an experiment on one page. It states before the beginning what would be a yes and what a no. Without these two lines, every trial is a "success" afterwards.
```text
Question      Do sensors in cellars reduce the damage by water noticeably?
Why us        Water causes 28% of our payments for buildings
Trial         300 houses with sensors, 300 similar ones without, 6 months
Price         80,000 euros, 2 people part-time
Go on if      damage per house falls by 25% or more
              AND 70% leave the sensor switched on
Stop if       fewer than 40% leave it switched on, or many false alarms
We also learn how customers feel about sensors from their insurer
Decision      on 15 October, by the head of building insurance
```

## STEPS Level 2: Working knowledge
How to deal with new technology systematically:
1. Watch regularly, with a few sources: customers, start-ups, universities, competitors, your own developers.
2. Ask of each: which of our capabilities would it change, and how strongly?
3. Arrange by time: now, in one to three years, later, irrelevant.
4. Choose two or three at a time for a trial. Not more.
5. Formulate a question that can be answered with yes or no.
6. Keep it small: weeks to months, little money, real users.
7. Decide on the agreed day. Record what you have learned.
8. If yes: plan operation, money and an owner from the business.
9. If no: note what would have to change for a new attempt.

## DIAGRAM The way of a new technology
Watch -> Relevant for us? : twice a year
Relevant for us? -> Put aside : no, with reason
Relevant for us? -> Experiment : few at a time
Experiment -> Decision day : agreed before
Decision day -> Put aside : no
Decision day -> Pilot in one area : yes
Pilot in one area -> Normal operation : owner, budget
Put aside -> Watch : what would change it?

## TEXT Level 3: Advanced
Technologies are usually overestimated in the short term and underestimated in the long term. After the first excitement comes disappointment, and many stop looking precisely when it becomes useful. So a "no" gets a date for looking again.

What matters is not how new something is but what it changes. Ask: "What becomes ten times cheaper, faster or possible at all?" If the answer is "it becomes a little more convenient", you can wait until others have paid for the learning.

Experiments are options. For 80,000 euros, you buy the right to decide in six months with knowledge. If the result is "no", the money was not wasted, provided that it was small and the question was a real one. If you calculate every experiment like a finished project, no one will dare.

The valley between trial and operation is the most dangerous place. The innovation team is finished, and the line has neither money nor time. The remedy is to include the later owner from the beginning, and to reserve money for the case of a yes.

Being first is seldom necessary. Ask what waiting costs. With technologies in which one learns from one's own data or customers get used to a provider, beginning early counts. With those that can be bought ready-made in two years, being second is cheaper.

## CODE Production example
An experienced architect evaluates an experiment by the agreed criteria and with the uncertainty of small numbers. This program uses repeated random draws from the measured values. It is better than comparing two averages, because it shows whether the difference could also be chance, and gives "go on", "stop" or "not yet clear".
```python
import random

random.seed(5)

# damage by water in euros per house, 6 months; most houses have none
WITHOUT = [0] * 262 + [900] * 14 + [2_400] * 13 + [6_000] * 8 + [15_000] * 3
WITH = [0] * 276 + [700] * 13 + [1_800] * 7 + [4_500] * 3 + [15_000] * 1
STILL_ON, HOUSES = 222, 300


def mean(values):
    return sum(values) / len(values)


def reduction_range(without, with_sensor, rounds=2_000):
    """Middle 90% of the reduction when both groups are drawn again and again."""
    results = []
    for _ in range(rounds):
        a = mean(random.choices(without, k=len(without)))
        b = mean(random.choices(with_sensor, k=len(with_sensor)))
        results.append(1 - b / a if a else 0.0)
    results.sort()
    return results[int(0.05 * rounds)], results[int(0.95 * rounds)]


reduction = 1 - mean(WITH) / mean(WITHOUT)
low, high = reduction_range(WITHOUT, WITH)
kept = STILL_ON / HOUSES

print(f"damage per house: {mean(WITHOUT):.0f} without, {mean(WITH):.0f} with sensor")
print(f"reduction {reduction:.0%}, plausible {low:.0%} to {high:.0%}; {kept:.0%} left it on")

if kept < 0.40 or high < 0.25:
    print("stop")
elif kept >= 0.70 and low >= 0.25:
    print("go on: 3,000 houses, including a winter")
else:
    print("promising, but not certain: extend the trial, do not roll out yet")
```

## TABLE This or that
| Aspect | Be first | Follow quickly | Wait |
| Cost of learning | High | Medium | Low |
| Possible advantage | Large | Medium | None |
| Danger | Wrong technology, too early | Missing the moment | Falling behind |
| Needs | Money, courage, good people | Watching, quick trials | Patience |
| Choose when | It hits the core of the business | It becomes important | It can be bought later |

## TEXT Level 4: Architect
Your role is to keep the balance. In some companies you have to encourage people to try something, in others you have to help end 30 trials. Find out which kind you work in.

Prepare the ground, and you need to foresee less. A company with clean interfaces, clear data and quick releases can try out any new technology in weeks. One without these needs a year for each and then calls itself "not innovative". The best investment in innovation often looks boring.

Protect the experiments from the usual rules, but not from all. A trial with 300 houses does not need a business case for five years. It does need data protection, because the customers are real. Agree on a small framework with security and legal, in which teams may try without asking each time.

Deal well with a no. If a trial ends after three months as agreed, praise the team in front of others. If only successes are praised, no one ends anything any more, and every experiment lives on as an eternal pilot.

And listen to the edge. The most important hints often come from people who are not asked: the clerk who has built a small tool, the customer who uses the product differently, the new employee who is surprised. Give them a place where this is heard.

## DIAGRAM Good ground makes trials quick
Clean interfaces -> Quick trial : connect in days
Clear data -> Quick trial : usable at once
Safe framework -> Quick trial : no single approval
Quick trial -> Yes or no early : weeks
Yes or no early -> Next idea : money is free again
Yes or no early -> Pilot with owner : reserved budget

## TEXT A design decision
The sensor trial shows a reduction of about 60 percent; three quarters have left the device on. Option one: offer sensors to all 60,000 customers with houses immediately. Option two: end it, because the numbers are small. Option three: extend it to 3,000 houses, including a winter.

You recommend option three. The effect is promising, but it rests on a few large damages; two burst pipes more in the group with sensors would change the picture. In addition, the 300 were volunteers. An extended trial costs 400,000, while a rollout costs 7 million. In the meantime, you clarify who would run the service. If a sensor cost only two euros and nobody had to look after it, one could take the risk at once.

## LIST Common mistakes
- A trial without a question. Every result is a success. Settle yes and no beforehand.
- Twenty trials at once. None gets enough attention. Two or three.
- No owner for afterwards. It dies in the valley before operation. Include them from the start.
- Demanding a business case for every experiment. Nobody tries anything. Limit the money instead.
- Putting something aside for ever. The time may come later. Note what would change it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you keep up with new technology? | Few sources, relevance for us, small trials |
| Working | How do you set up an experiment? | Question, comparison, criteria, end, owner |
| Advanced | The numbers are good but small | Uncertainty, volunteers, extend before rollout |
| Architect | Be first or wait? | What does waiting cost, own data, core of business |

## LIST Remember
- Ask what it changes, not how new it is.
- Two or three trials at a time.
- Yes and no are settled before the start.
- A small, honest no is a good result.
- The owner for afterwards takes part from the beginning.
- Clean foundations make every trial quicker.
- What has been put aside is looked at again.

# Questions

## THEORY EASY
What must be settled before an experiment with a new technology begins?
ANSWER: The question it is to answer, and why it is important for the company. Who takes part and with what one compares. How long it lasts and what it may cost at most. Which result means "go on" and which means "stop". Who decides, on which day. And who would take it over in operation in the case of a yes. All this fits on one page.
WHY: If the criteria are only settled afterwards, those involved choose the ones that the result happens to fulfil, without any bad intention.

## MULTIPLE_CHOICE EASY
An experiment is ended on the agreed day because the agreed effect did not appear. How should this be judged?
OPTIONS:
(*) As a useful result: for little money, a larger wrong investment has been avoided
( ) As a failure of the team
( ) As proof that the technology is worthless for ever
( ) As a reason to run no more experiments
ANSWER: The purpose of an experiment is a decision with knowledge. A clear no fulfils this purpose, and the money and people are free for the next idea.
WHY: The no applies to this purpose at this time. What would have to change for a new attempt is recorded, for example price or accuracy.

## THEORY MEDIUM
How do you decide whether your company should be among the first with a new technology or wait?
ANSWER: I ask what waiting costs. If the technology touches the core of the business, if one learns from one's own data or if customers become tied to the first provider, beginning early is worthwhile. If it can be bought ready-made in two years and everyone will then have it, waiting is cheaper. I also look at whether we have the people and the basis to use an early start. In between, there is often a good way: a small experiment that keeps the door open.
WHY: "We must not miss the boat" is a feeling and not a reason. The opposite, "we wait until it is mature", is just as dangerous if nobody looks at whether it is.

## THEORY MEDIUM
Why do many successful trials fail on the way to normal operation?
ANSWER: The trial was run by a separate team with special conditions. In the line, there is no budget, no time and no person responsible. Operation, support, security and connection to the existing systems were left out of the trial. Often the owner in the business sees it as somebody else's idea. The remedy is for the later owner to help formulate the question, for money to be reserved for the case of success, and for the transition to be described before the trial ends.
WHY: It is a fault in the set-up and not in the technology. If you find nobody in the business who would want to take it over, you should not begin the trial at all.

## SCENARIO MEDIUM
The managing director comes back from a conference and wants a project on a technology that is on everyone's lips. You see no benefit for the group. What do you do?
ANSWER: I ask what impressed them and which problem or opportunity they see for us, because perhaps I am overlooking something. Then I describe in one page which of our capabilities it could change, how mature it is, and what others in our industry have really achieved. If a real question remains, I propose a small experiment with a limit in time and money. If not, I say so with reasons and name the condition under which we would look again, for example if the price falls by half. I put it on the watch list with a date.
WHY: A mere "that is hype" sounds like refusal. A serious, short examination respects the idea and costs only two days.

## SCENARIO HARD
An innovation team has been running a pilot for two years. It is "almost ready", costs 600,000 a year, and nobody wants to end it. What do you do?
ANSWER: I ask the team and the possible owner in the business to answer three questions together: which question has been answered, what exactly is still missing for operation, and would the business pay for it from its own budget? With this, we agree on a last date in at most three months, with clear criteria for going into operation or ending. If the business does not want to pay today, this is already half the answer. If it ends, I ensure that results, code and insights are recorded, that the people get good new tasks, and that the work is thanked publicly. For the future, every trial gets an end date from the start.
WHY: The pilot lives on because ending it looks like failure. With an agreed date and a dignified end, the decision becomes possible for everyone.

## THEORY HARD
What can an enterprise architect do so that a company can use new technologies quickly, without knowing which will come?
ANSWER: They improve what every new technology needs: business functions reachable through clean interfaces, data with clear meaning and access rights, quick and safe releases, a protected environment for trials, and short ways for approval in small cases. They ensure that contracts and systems leave room for change. They maintain a small, regular overview of what is happening outside, and connections to people who are trying something. And they promote people who like to learn.
WHY: Predictions are often wrong, while these conditions are useful in every future. That is why they are also easier to justify than a bet on a single technology.

## CODE_OUTPUT MEDIUM
What does this Python program print, and what does it say about the experiment?

```python
without = [0] * 295 + [4_000] * 5
with_sensor = [0] * 297 + [4_000] * 3

def mean(values):
    return sum(values) / len(values)

print(round(mean(without), 1), mean(with_sensor))
print(f"{1 - mean(with_sensor) / mean(without):.0%}")
```
ANSWER: It prints `66.7 40.0` and `40%`. A reduction by 40 percent sounds large, but it rests on only two damages fewer: three and not five in 300 houses each. That can easily be chance.
WHY: With rare events, one needs many cases or a long time. One additional burst pipe in the group with sensors would reduce the effect to 20 percent.
