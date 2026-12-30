# Topic: Governance

# Lesson

## TEXT Big picture
Governance settles who may decide what, by which rules, and how one notices whether they are kept. In a small company, people talk to each other over lunch. With 4,000 employees and hundreds of teams, this no longer works: one team buys what another already has, a third stores health data in the wrong country, and nobody meant any harm. Governance is meant to prevent such damage. Overdone, it causes a different one: people wait for weeks for approvals and begin to bypass the rules.

## TEXT Level 1: Basics
Road traffic works because there are few clear rules: drive on the right, red means stop. Nobody asks for permission before each journey. At dangerous crossings there are traffic lights, in quiet streets there are none. There are checks, but not on every car. And an ambulance may do more than others.

Good governance is similar: few rules, freedom in normal cases, control where it is dangerous, and a clear way for exceptions.

Our example is an insurance group formed from three companies.

## TABLE Key terms
| Term | Meaning | In the insurance group |
| Decision right | Who may decide what | Teams choose their libraries |
| Review board | Group for difficult decisions | Meets every two weeks |
| Standard | Agreed choice | One login service |
| Guardrail | Limit that applies automatically | No storage outside the EU |
| Risk | Possible damage in the future | Old mainframe fails |
| Compliance | Keeping laws and duties | Health data protected |

## STEPS Level 2: Working knowledge
How to set up governance that helps:
1. Collect damage and near misses of the last two years. What should governance prevent?
2. Divide decisions by effect: can it be undone, and how many are affected?
3. Give each kind to the lowest level that can decide it well.
4. Build rules into tools and templates wherever possible.
5. Set up a small board for the rest, with a promise on time.
6. Make exceptions easy, visible and limited.
7. Measure: how long do decisions take, which damage still occurs?
8. Abolish a rule for each new one.

## DIAGRAM Which way a decision takes
New decision -> Can be undone? : first question
Can be undone? -> Team decides : yes, only one team
Can be undone? -> Domain architect : several teams
Can be undone? -> Review board : no, or very expensive
Team decides -> Automatic checks : guardrails
Domain architect -> Decision record : short
Review board -> Decision record : with reasons

## TEXT Level 3: Advanced
Each rule has a price that nobody sees: the waiting time of all who have to follow it. If 200 projects a year wait for two weeks each, that is a lot of money, even if the board finds one serious error. So reckon with both sides.

Rules arise from accidents and stay for ever. After ten years, there is a rule against a database that no longer exists. An expiry date for each rule forces the question of whether it is still needed.

People who bypass governance usually have a reason. The first question should be "what was too slow or did not fit?", and only then "why did you break the rule?".

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do we decide on difficult things together? | Review boards |
| How much variety in technology is good? | Standards |
| What could hurt us, and what do we do about it? | Risk |
| How do we keep laws without standing still? | Compliance |

## TEXT Level 4: Architect
Governance is trust, organised. If teams have shown that they decide well, they get more freedom. If damage occurs, the limits become narrower for a time. Say this openly; then it is not experienced as arbitrariness.

The aim is not that nobody makes a mistake. The aim is that mistakes stay small and nobody makes the same one for the third time. A governance under which no error occurs any more has probably also prevented all progress.

## TEXT A design decision
After a data leak, the board demands: "Architecture approves every release from now on." Option one: carry it out. Option two: refuse. Option three: find out the cause and build the protection in there.

You recommend option three. The leak arose through storage that was publicly accessible. An automatic rule in the cloud platform prevents this for all teams from tomorrow, without waiting. An approval of 400 releases a month would have become a formality, and nobody would have noticed the setting. If the cause had been a wrong decision about which data may be passed on, a check by people at that point would be right.

## LIST Common mistakes
- Approving everything centrally. Teams wait or go secret ways. Decide at the lowest suitable level.
- Rules without a reason. Nobody follows them with conviction. Name the damage they prevent.
- Checking only at the end. The error has been built. Help early and check automatically.
- Never abolishing anything. The jungle grows. Give rules an expiry date.

## LIST Remember
- Few rules, clear reasons.
- What can be undone is decided by the team.
- Limits built into tools beat meetings.
- Waiting time is a cost.
- An exception is a normal case with an end.
- Ask those who bypass a rule for the reason.

# Subtopic: Review boards

# Lesson

## TEXT Big picture
An architecture review board is a small group that looks together at difficult decisions with long effects. It exists because some decisions concern many departments and nobody alone sees all the consequences. A good board makes decisions better and spreads knowledge. A bad one is feared: teams prepare for weeks, are questioned like in an examination, and are sent home with new homework. Whether it is one or the other depends less on the people than on the design: what comes to the board, when, and what happens there.

## TEXT Level 1: Basics
Doctors discuss difficult cases in a joint round. Surgeon, X-ray specialist and family doctor look at the same patient. Nobody is examined there. The question is: what do we recommend together? A cold does not get to this round. And the round takes place before the operation and not after it.

Our example is the review board of the insurance group. It meets every two weeks for 90 minutes.

## TABLE Key terms
| Term | Meaning | Small example |
| Review board | Group for decisions with wide effect | 6 people, every 2 weeks |
| Advice process | Whoever decides asks those concerned first | Team asks security and operation |
| Criteria for entry | What must come to the board | New platform, over 500,000 |
| Consultation hour | Open talk without a decision | Thursdays, 2 to 3 pm |
| Decision by silence | Accepted if nobody objects | 5 working days |
| Condition | Accepted if something is done | Exit plan by June |
| Escalation | Passing a dispute upwards | To the IT director |

## CODE First example
The page with which a team comes to the board. More is not demanded. It is sent three days ahead and read before the meeting. The last line is the most important, because it stops the board from talking about everything.
```markdown
# New service for pictures of damage          Team Claims, 12 March

What we need     Customers send photos; the check should see them at once.
What we want     Storage and recognition from cloud provider X, 90,000 a year
Looked at        a) own solution   b) provider X   c) product of partner Y
Why b            ready in 6 weeks, EU region, tested with 300 pictures
What worries us  Health data may be visible in pictures
Hard to undo     the model learned from our pictures belongs to X

Our question to you:  Are the protection measures on page 2 enough?
```

## STEPS Level 2: Working knowledge
How to set up and run a board:
1. Name the purpose in one sentence, for example "find expensive mistakes early, and share knowledge".
2. Set few criteria for entry. Everything else is decided by teams or domain architects.
3. Choose five to seven people: architecture, operation, security, one or two experienced developers, business when needed. Let some places rotate.
4. Offer a consultation hour, so that teams come early, with half-finished ideas.
5. Demand one page, read it beforehand.
6. In the meeting: ten minutes of questions, twenty of discussion, then a result.
7. Three results are possible: yes; yes with conditions; no, with a reason and a proposal. "Come again" is the exception.
8. Publish decision and reason on the same day.
9. After half a year, ask the teams whether it helped.

## DIAGRAM The way through the board
Team -> Consultation hour : early, idea
Consultation hour -> One page : questions clarified
One page -> Members read : 3 days before
Members read -> Meeting : 30 minutes
Meeting -> Yes : go ahead
Meeting -> Yes with conditions : owner and date
Meeting -> No, with proposal : way out
Yes with conditions -> Follow-up : was it done?

## TEXT Level 3: Advanced
Timing decides on the benefit. If the team comes when everything has been built, the board can only wave it through or stop it. Both are bad. The consultation hour catches the ideas while they are still soft. A good sign is when most of the meetings are boring, because everything difficult has been clarified before.

An alternative to the board is the advice process. Whoever decides must first ask those concerned and those who know the subject, and must record their advice. They do not have to follow it. So responsibility stays with the team, and knowledge still flows. This works with experienced teams and an open culture. For decisions that endanger the whole company, a common decision remains sensible.

Small decisions can be taken without a meeting: the page is sent round, and whoever does not object within five days agrees. Only disputed points come to the table.

Look at the figures of the board. If 98 percent is accepted without changes, it is superfluous for these cases, so let fewer cases come. If half is rejected, teams learn too late what matters.

The behaviour of the members makes the difference. Questions such as "what happens if the supplier raises the price?" help. Sentences such as "I would have done it differently" do not. The chair must stop the second kind.

## CODE Production example
An experienced architect evaluates the board like any other service. This program works out waiting time and effect. It is better than the feeling that "it works well", because it shows where the board only causes waiting and which cases could be left to the teams.
```python
from collections import defaultdict
from datetime import date
from statistics import median

# subject, handed in, decided, result, was something important changed?
CASES = [
    ("new library", date(2026, 1, 5), date(2026, 1, 21), "yes", False),
    ("new library", date(2026, 1, 12), date(2026, 2, 4), "yes", False),
    ("new library", date(2026, 2, 2), date(2026, 2, 18), "yes", False),
    ("cloud service", date(2026, 1, 8), date(2026, 1, 21), "conditions", True),
    ("cloud service", date(2026, 2, 3), date(2026, 2, 18), "yes", False),
    ("customer data", date(2026, 1, 19), date(2026, 2, 18), "no", True),
    ("customer data", date(2026, 2, 9), date(2026, 3, 4), "conditions", True),
]
PROMISE = 14  # days from handing in to the decision

groups = defaultdict(list)
for subject, start, end, _, changed in CASES:
    groups[subject].append(((end - start).days, changed))

for subject, values in groups.items():
    days = [d for d, _ in values]
    effect = sum(changed for _, changed in values) / len(values)
    hint = ""
    if effect == 0:
        hint = "leave this to the teams"
    elif median(days) > PROMISE:
        hint = "important, but too slow"
    print(f"{subject:<14} {len(values)} cases, median {median(days):>4} days, "
          f"changed something in {effect:>4.0%}  {hint}")
```

## TABLE This or that
| Aspect | Board decides | Advice process | Domain architect decides | Automatic check |
| Speed | Days to weeks | Days | Hours to days | Seconds |
| Sees connections | Very well | If the right people are asked | Within the area | No |
| Responsibility | The group | The team | One person | The rule |
| Danger | Bottleneck | Advice is ignored | One person is missing | Only what can be measured |
| Choose when | Wide effect, hard to undo | Experienced teams | Several teams in one area | Clear technical rules |

## TEXT Level 4: Architect
Ask yourself what the company would lose without the board. If the answer is "nothing would be approved any more", then it only administers permission. If it is "we would have bought the same thing three times", it has a value.

The board is also a place of learning. Let teams listen, and publish decisions with their reasons. After a year, people know what matters and come with better proposals or no longer need to come at all. The best board makes itself smaller.

Pay attention to who sits there. If only architects sit there who have not built anything for ten years, it loses respect. Rotating places for developers bring knowledge and understanding in both directions.

Separate advice from power. If a proposal is technically good but there is no money, that is not a question for this board. If the board decides against a powerful head of department, somebody above must support it. Clarify beforehand with the IT director what happens in a dispute.

And keep your promise on time. If the promise is two weeks and the board does not manage it, the team may begin. This rule disciplines the board more than any appeal.

## DIAGRAM A board that makes itself smaller
Decisions of the board -> Published reasons : same day
Published reasons -> Teams learn : what matters
Teams learn -> Better proposals : fewer conditions
Same question 3 times -> New standard : settled once
New standard -> Automatic check : built in
Automatic check -> Fewer cases : no meeting needed
Better proposals -> Fewer cases : teams decide

## TEXT A design decision
The board has a queue of 30 cases, and the waiting time is six weeks. Option one: meet twice as often. Option two: a second board. Option three: reduce what comes to it.

You look at the last 60 cases: 38 were waved through, most of them new libraries and small cloud services. You recommend option three: libraries are decided by the teams with an automatic check of licence and security gaps; small services by the domain architect. About 12 cases a quarter remain, which can be decided within two weeks. If the 60 cases had all been serious, option one would be necessary for a time, and the question would be why so many large decisions arise at once.

## LIST Common mistakes
- Everything comes to the board. The important things get three minutes. Set criteria for entry.
- Teams come when everything is finished. Nobody dares to say no. Offer an early consultation hour.
- "Come again with more details." The team loses weeks. Decide with conditions.
- An examination in front of an audience. Problems are concealed. Ask in order to help.
- Decisions without published reasons. Nobody learns. Publish them on the same day.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a review board for? | Wide effect, several views, early, not everything |
| Working | How does a good meeting run? | One page, read before, questions, result, reason |
| Advanced | The board has become a bottleneck | Figures, fewer cases, automatic, promise on time |
| Architect | Can we do without it? | Advice process, culture, which risks remain |

## LIST Remember
- Only decisions with a wide effect belong there.
- Early talks are more useful than late approvals.
- One page is enough, but read it beforehand.
- "Yes with conditions" beats "come again".
- Publish the reasons.
- Measure waiting time and effect.
- What comes up three times becomes a standard.

# Questions

## THEORY EASY
Which decisions belong in an architecture review board, and which do not?
ANSWER: Decisions that affect several departments, are expensive to undo, bring a new platform or a new type of technology, or concern particularly sensitive data belong there. Decisions that a single team can undo within days, or for which a standard already exists, do not. Between the two, a domain architect can decide. The criteria are written down, so that no team has to guess.
WHY: Money alone is a poor criterion. A free cloud service with customer data can be more important than a costly but ordinary extension of a contract.

## MULTIPLE_CHOICE EASY
When does a review help a team most?
OPTIONS:
( ) After the solution has gone live
( ) Shortly before the release, when everything can be tested
( ) Once a year, for all projects together
(*) Early, when the important choices have not been made yet
ANSWER: Early on, a hint costs an afternoon. Late, the same hint means rebuilding, or it is ignored because nobody wants to stop the finished solution.
WHY: This is why open consultation hours are so effective: teams may come there with half-finished ideas, without fear of a judgement.

## THEORY MEDIUM
How does the advice process work, and what does it require?
ANSWER: Anyone may take a decision, but must beforehand ask those who are affected by it and those who know the subject. The advice is recorded, also if it is not followed. So the responsibility remains with the person who will live with the decision. It requires that teams know whom to ask, that advice is given honestly and quickly, that decisions are visible to all, and that errors are not punished but discussed.
WHY: It is not voting: nobody has a veto. For decisions that can endanger the company or break laws, clear limits remain in place.

## THEORY MEDIUM
Why is "yes, with conditions" often better than "please rework it and come again"?
ANSWER: The team can go on working while the open point is being clarified. The condition says exactly what is missing, who does it and by when, so nobody has to guess. The board shows trust, and its own waiting line gets shorter. "Come again" is justified only if the basic idea is unclear or the danger is so large that nothing should begin before.
WHY: Conditions have to be followed up. If nobody asks whether the exit plan was written, they are a polite form of waving things through.

## SCENARIO MEDIUM
In the meeting, a member spends twenty minutes explaining how they would have built it. You are chairing. What do you do?
ANSWER: I interrupt kindly: "Thank you. Which danger do you see in the team's proposal?" If one is named, we discuss it. If it is a matter of taste, I note it as an idea for the team and move on to the question on the page. After the meeting, I talk to the member in private and refer to our aim: finding expensive mistakes and not our own preferences. In the next meeting I state the rule at the beginning for all.
WHY: A team that experiences this once will next time prepare to defend itself and not to share its worries. Then the board loses its most valuable source.

## SCENARIO HARD
You discover that a department has introduced a new claims service without the board. It works and is popular. What do you do?
ANSWER: I talk to the department first and want to understand: did they not know the way, or was it too slow? I look at whether there is danger, for example in personal data, security or operation; urgent things are corrected at once. After that, the service is treated like any other: owner, entry in the repository, agreement on operation, and conditions with dates. If it is good, I say so. In the board I bring up the cause: if our way takes six weeks, we have to change it. If somebody deliberately concealed a danger, that is a matter for their manager.
WHY: A punishment for a successful solution teaches everyone to hide better. No reaction at all teaches that the rules do not count. The way in between is to correct danger and remove the cause.

## THEORY HARD
How do you recognise whether a review board has an effect or only costs time?
ANSWER: I look at figures and at stories. Figures: time from handing in to the decision, share of cases in which something important was changed, number of conditions really fulfilled, and how many serious errors arose in spite of the board or outside of it. Stories: I ask teams whether the talk improved their solution, and collect cases in which something expensive was prevented. For kinds of cases in which nothing is ever changed, I abolish the review. For those with much effect and long waiting, I speed it up.
WHY: A high rate of approval is not bad in itself; perhaps the teams have learned a lot from the consultation hour. That is why the question about effect must be asked in both places.

## CODE_OUTPUT MEDIUM
What does this Python program print?

```python
from statistics import mean, median

days = [5, 6, 7, 8, 64]
promise = 14

print(mean(days), median(days))
print(f"{sum(d <= promise for d in days) / len(days):.0%}")
```
ANSWER: It prints `18 7` and `80%`. The average of 18 days is above the promise, although four of five cases were decided within eight days. A single case with 64 days pulls it up.
WHY: The median describes the usual experience, and the share shows how often the promise is kept. The one case should still be looked at: why did it take 64 days?

# Subtopic: Standards

# Lesson

## TEXT Big picture
Technology standards settle which products, languages and formats a company normally uses. They exist because each variety costs something: licences, knowledge, security updates, people on duty at night. If 40 teams choose freely, after five years there are nine databases and six ways to log in. On the other hand, standards that are too narrow or too old prevent good solutions, and the best people leave. So the aim is not uniformity but a conscious amount of variety: narrow where it costs much and brings little, open where new things should arise.

## TEXT Level 1: Basics
All sockets in a country have the same shape. Nobody considers this a loss of freedom, because it makes thousands of different devices possible. What is behind the plug is free. If each house had its own socket, everyone would lose.

Standards are the most useful at the places where things meet. Inside, they matter less.

Our example: the insurance group has nine databases, six login services and four ways of exchanging data.

## TABLE Key terms
| Term | Meaning | Small example |
| Standard | The normal choice | PostgreSQL for new solutions |
| Technology radar | Overview in four stages | Adopt, trial, assess, hold |
| Paved road | The well-supported way | Template with login and logs |
| Exception | Deviation with a reason and an end | Graph database, 2 years |
| End of life | No more updates from the maker | Version 12 |
| Deprecation | Announced end within the company | No new solutions with it |
| Interface standard | How things meet | OpenAPI, events |

## CODE First example
An extract from the radar. The stage alone would not help. What makes it useful are the reason and what a team has to do. "Hold" does not mean "switch off tomorrow", but "nothing new with it".
```text
ADOPT     PostgreSQL          Normal choice for new solutions. Template,
                              backup and help are available.
          OpenAPI             For every interface between departments.
TRIAL     Event broker        Two teams use it until September. Ask Mia.
ASSESS    Graph database      Interesting for fraud. Do not use it in
                              production yet.
HOLD      Database D          Nothing new. Existing ones move by 2028.
                              Reason: only two people know it.
```

## STEPS Level 2: Working knowledge
How to introduce and maintain standards:
1. Record what is in use, where and how often. Count before you judge.
2. Find the places where variety costs the most: login, databases, interfaces, operation.
3. For each, work out a proposal with people from several teams. Look at what already works well.
4. Write reason, area of validity, owner and date of review.
5. Offer real help: template, documentation, contact person. A standard without help is a ban.
6. Agree on a simple way for exceptions, with an answer within a week.
7. Include an end for old things, with a date and support for moving.
8. Look at the list every half year. Add, change, remove.

## DIAGRAM The life of a technology
Idea from a team -> Assess : read, try out
Assess -> Trial : few teams, end date
Trial -> Adopt : works, help exists
Trial -> Rejected : with reasons
Adopt -> Hold : better one exists
Hold -> Moved and removed : date, support
Adopt -> Template : easiest way

## TEXT Level 3: Advanced
Standards prevail through convenience and not through prohibition. If a new team has a running service with login, logs and monitoring in one hour with the template, it takes the template. If it has to write three applications, it takes what it knows.

Distinguish by effect. Interfaces and login concern everyone: narrow. Databases concern operation: two or three. Programming languages: a few, because people change between teams. Editors and small libraries: free. A list that regulates the editor will also be ignored for the login.

Every standard gets old. If nobody plans its replacement, the company sits on a version without updates, and moving becomes a large project. So each needs a rhythm: which version applies, until when, who moves? With 320 applications, something is always reaching its end.

New things need a place. If trying out is forbidden, it takes place secretly. A few trials at a time, with a question, an end and a report, bring knowledge without letting the variety grow.

Count honestly. "We have a standard" says nothing. "71 percent of new solutions use it, the rest have these three reasons" does.

## CODE Production example
An experienced architect compares every week what is really running with the list. This program finds deviations, versions near their end and expired exceptions. It is better than a yearly survey, because it uses data from operation and tells the owner early what is to be done.
```python
from datetime import date, timedelta

STANDARDS = {"postgresql": "adopt", "eventbroker": "trial", "graphdb": "assess", "olddb": "hold"}
END_OF_LIFE = {("postgresql", 14): date(2026, 11, 12), ("postgresql", 17): date(2029, 11, 8)}
EXCEPTIONS = {("Fraud check", "graphdb"): date(2026, 1, 31)}
NOTICE = timedelta(days=365)

RUNNING = [  # application, technology, version, in use since
    ("Offers", "postgresql", 17, date(2025, 5, 1)),
    ("Contracts", "postgresql", 14, date(2022, 3, 1)),
    ("Fraud check", "graphdb", 5, date(2025, 2, 1)),
    ("Broker list", "olddb", 9, date(2026, 1, 15)),
    ("Archive", "olddb", 9, date(2014, 6, 1)),
]
HOLD_SINCE = {"olddb": date(2024, 1, 1)}


def findings(today):
    for app, tech, version, since in RUNNING:
        stage = STANDARDS.get(tech)
        end = END_OF_LIFE.get((tech, version))
        allowed_until = EXCEPTIONS.get((app, tech))
        if end and end - today <= NOTICE:
            yield app, f"{tech} {version} gets no updates after {end}: plan the move"
        if stage is None or stage == "assess":
            if allowed_until is None:
                yield app, f"{tech} is not a standard: talk to us, exception possible"
            elif allowed_until < today:
                yield app, f"exception for {tech} expired on {allowed_until}: extend or move?"
        if stage == "hold" and since > HOLD_SINCE[tech]:
            yield app, f"new with {tech}, although it is on hold: why?"


for app, text in findings(date(2026, 3, 1)):
    print(f"{app}: {text}")
```

## TABLE This or that
| Aspect | Everything free | Radar with stages | Narrow list | Platform prescribed |
| New ideas | Many | Orderly | Few | Very few |
| Cost of variety | High | Medium | Low | Lowest |
| Moving people between teams | Hard | Good | Easy | Easy |
| Danger | Zoo of technologies | Radar without effect | Old and unpopular | Dependence, bypassing |
| Choose when | Start-up, one team | Many teams, some new | Strict rules, small IT | Many equal solutions |

## TEXT Level 4: Architect
Calculate the price of variety. For each additional database: licence, security updates, on-call duty, knowledge of at least three people. If this comes to 150,000 a year, the question "is this worth it?" can be answered. Without the figure, it is a dispute about taste.

But calculate the other side too. If the standard costs a team two months more, or an important function is impossible with it, this is also a price. The standard serves the company and not the other way round.

After a merger, resist the wish to unify everything at once. Begin where the three companies meet: customers, login, interfaces. Inside the companies, much may stay different until it has to be replaced anyway. With this, unification costs almost nothing.

Let the teams help decide. A standard proposed by three experienced developers from different teams has more weight than one from the architecture office. And let the owner of a standard feel its consequences: whoever sets it provides template and support.

Watch for standards that have won by habit. "We have always taken it" is not a reason for the next five years. At the review, ask: would we choose it today? If not, it goes to "hold", even if 60 percent use it.

## DIAGRAM What makes a standard easy to follow
Standard -> Template : result in an hour
Standard -> Contact person : quick answers
Standard -> Automatic check : friendly hint
Template -> Team : takes the easy way
Contact person -> Team : helps
Automatic check -> Team : finds deviation early
Team -> Exception : real reason, quick answer
Exception -> Standard : improves it

## TEXT A design decision
A team wants to use a graph database for detecting fraud. The standard is PostgreSQL. Option one: refuse. Option two: permit. Option three: a trial of eight weeks with a comparison against the standard.

You recommend option three. The question is: does it find rings of fraudsters that the standard does not find in acceptable time? The team loads the data of a year into both. If the difference is large, there is an exception for two years, with a budget for operation and three people who know it. If it is small, the matter is settled, with facts. If the team only wanted to learn something new, that would be legitimate as well, but in the time for learning and not in the core of claims.

## LIST Common mistakes
- Only forbidding, without help. Teams bypass it. Offer a template and a contact.
- Regulating everything, down to the editor. Nobody takes the list seriously. Only where variety costs much.
- No end for old things. Versions without updates remain. Set dates and help with moving.
- Exceptions without an end. They become a second standard. Limit and check them.
- Decided by people who do not use it. It does not fit. Let teams take part.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What are technology standards for? | Cost of variety, security, moving people |
| Working | How do you use a technology radar? | Four stages, reason, owner, review, help |
| Advanced | A good team wants to deviate | Question, trial, comparison, limited exception |
| Architect | Three companies, nine databases. What now? | Count, cost, where they meet, on replacement |

## LIST Remember
- Standardise where things meet.
- The standard must be the easiest way.
- Every variety has a price that can be calculated.
- So has every standard.
- Every technology needs a planned end.
- Trials are permitted, with a question and an end.
- Count what is really running.

# Questions

## THEORY EASY
What do the four stages of a technology radar mean?
ANSWER: Adopt: proven, the normal choice, with help. Trial: is being tried by a few teams in real work, with an aim and an end. Assess: interesting, read about it and try it out, but not in production. Hold: do not begin anything new with it; existing uses continue for the time being and are replaced according to plan. The names can differ, but the idea is the same.
WHY: The radar is useful only if each entry has a reason and an owner. As a mere picture with dots, it is pretty and without effect.

## MULTIPLE_CHOICE MEDIUM
In which area does a uniform standard usually bring the greatest benefit?
OPTIONS:
(*) In login and interfaces between departments
( ) In the choice of the text editor
( ) In the internal structure of each program
( ) In the names of the variables
ANSWER: Everyone meets there. A common way saves work for each connection, and a security gap has to be closed only once.
WHY: The other points are the business of the single team or are regulated by it. Rules there cost trust and hardly bring a benefit for the whole.

## THEORY MEDIUM
Why is a "paved road" often more effective than a rule?
ANSWER: The paved road is a well-supported way: template, documentation, monitoring, security and people who help. Whoever takes it is finished sooner and has less to look after. So teams follow the standard out of their own interest. A mere rule creates work for the team without a return and must be controlled. Whoever leaves the road may do so, but carries the effort alone.
WHY: Building the road costs money. It is worth it if many teams have the same need; for two teams, a good example is enough.

## THEORY MEDIUM
How do you deal with technologies that will soon get no more updates?
ANSWER: I keep a list with the end dates of all versions in use and connect it with the applications. At least a year before, the owner gets a message with the effort and help offered for moving. The move is planned as normal work with a budget and not as a surprise. If one is not finished in time, there are temporary measures such as shielding or paid extended support, approved as a risk with an end date. For the future, we agree on a rhythm, for example every second version.
WHY: Small, regular updates cost less than a large jump over five versions. The effort of the last such jump is the best argument for the budget.

## SCENARIO MEDIUM
An excellent developer wants to write a new service in a language that nobody else in the company knows. What do you say?
ANSWER: I ask what they want to achieve and what is not possible with the usual languages. Then we look at the consequence together: who looks after it during holidays, who corrects a fault at night, what happens if they leave? If there is a real technical reason, I propose a trial with a second person from another team who learns it too, and with a date for the decision. If it is about learning something new, I look for a place where that is possible without harm. I explain the reason and do not simply point to the list.
WHY: Good people need room for new things. A bare no drives them away, a bare yes leaves the company a service that nobody understands.

## SCENARIO HARD
After the merger there are six login services. The board wants "one, by the end of the year". How do you proceed?
ANSWER: I count first: which applications hang on which service, how many users, which special features, which contracts end when? Then we choose the target with security and operation, preferably one of the existing ones. The first step connects the services so that employees need to log in only once, although there are still six behind it; this brings the benefit within months. New applications use only the target. After that the services are switched off, beginning with those with few applications and old technology. I tell the board honestly what is finished at the end of the year: one login for the people, perhaps three services fewer, and the rest by a named date.
WHY: The board wants simplicity for employees and less risk, not the number one for its own sake. The common login reaches the first aim soon, without a dangerous switch of all applications at once.

## THEORY HARD
How do you calculate what an additional technology costs a company?
ANSWER: I add up what arises each year through its existence: licence and support, security updates, monitoring and backup, training, and above all people. For reliable operation, at least three have to know it well enough to help at night. Add the effort when employees change teams, and at the end the cost of removing it. Against this stands the benefit: what does it make possible, or how much faster? Technologies that a provider runs are cheaper here, but not free.
WHY: The first costs are visible and small: "it is open source." The real ones come later and in other departments, so nobody adds them up on their own.

## SCENARIO HARD
Your radar has existed for two years. A count shows that only 40 percent of new solutions follow it. What do you do?
ANSWER: I do not sharpen the rule but ask why. I look at ten deviating solutions with their teams. Possible findings: the radar was unknown; the standard was missing something important; the template did not work; an exception took too long; or nobody saw a benefit. Accordingly, I correct the standard, improve the template or shorten the way for exceptions. I take entries that nobody follows and that do no harm off the list. For the few that are really important, such as the login, there is an automatic check. After half a year I count again.
WHY: 40 percent is first of all a judgement on the radar and not on the teams. If a standard is really better and easy to obtain, it is used.

# Subtopic: Risk

# Lesson

## TEXT Big picture
A risk is something that may happen and would harm the company: the old mainframe fails, a supplier goes bankrupt, data is stolen. Technology risks used to be a matter for specialists. Today a company without its systems cannot work for a day, and the board is responsible for that. The enterprise architect has a special contribution: they see the connections. Often it is not the single old server that is dangerous, but the fact that nine important processes depend on it and nobody knew.

## TEXT Level 1: Basics
You have a car and drive it every day. You cannot exclude an accident. So you wear a belt (less damage), have the brakes checked (less often), have insurance (somebody else pays), and accept a scratch in the car park. You do not have a second car in the garage "just in case", because it would be too expensive.

These are the four answers to every risk: reduce, avoid, pass on, accept.

Our example is the insurance group with claims system A on an old mainframe that two people know.

## TABLE Key terms
| Term | Meaning | Small example |
| Risk | Cause, event, effect | Expert leaves, fault, no claims |
| Likelihood | How probable within a year | 1 in 5 |
| Impact | How bad it would be | 4 million |
| Risk appetite | How much risk is wanted | At most 1 day without claims |
| Measure | What makes it smaller | Train two more people |
| Residual risk | What remains after it | 1 in 20 |
| Concentration risk | Too much depends on one | 60% with one provider |

## CODE First example
Weak and strong descriptions of the same risk. The weak one makes everyone nod, and nothing follows. The strong one has cause, event and effect with a figure, and thus shows where one can begin.
```text
Weak:    "The mainframe is a risk."

Strong:  Because only two people know claims system A, and one retires
         in 14 months,                                       (cause)
         a serious fault may not be repaired within a day,   (event)
         so that about 900 claims a day are not handled and
         the supervisor must be informed.                    (effect)

Begin at the cause:   train two more people, record the most frequent faults
Begin at the event:   support contract with the maker
Begin at the effect:  emergency process for urgent payments
```

## STEPS Level 2: Working knowledge
How to deal with risks:
1. Look from the important processes: what would stop them?
2. Follow the dependencies: applications, data, suppliers, people.
3. Describe each risk with cause, event and effect.
4. Estimate likelihood and effect, in ranges and with those who know it.
5. Compare it with what the company wants to bear.
6. Choose: avoid, reduce, pass on or accept.
7. Name for each a person who is responsible, a measure and a date.
8. Show the board the five largest, and not all eighty.
9. Go through them each quarter: what has changed, does the measure work?

## DIAGRAM From process to risk
Settle claims -> Claims system A : needs
Claims system A -> Old mainframe : runs on
Claims system A -> Two experts : only they know it
Two experts -> Risk : one retires
Old mainframe -> Risk : spare parts are rare
Risk -> Measure : train, support, replace
Measure -> Board : decides, gives money

## TEXT Level 3: Advanced
The popular matrix with green, yellow and red helps the talk and deceives in calculating. "Medium times high" is not a figure. Two people mean different things by "unlikely". Ranges are better: "between one in ten and one in three within a year, damage of one to five million". That sounds uncertain, and it is; but one can compare and calculate with it.

Many small dependencies form a large risk. Each of nine processes regards the login service as uncritical, because "it always works". Together, the company stands still without it. Only somebody who sees the whole can find this. That is the most valuable contribution of architecture to risk management.

Technical debt is a risk with interest. It becomes dangerous at the place where it is changed often or where nobody knows it any more. Old and untouched is often harmless. So do not judge age but consequences.

Suppliers move the risk; they do not make it disappear. If the cloud provider fails, its credit note does not replace your customers. And if three of your suppliers use the same provider, you have a concentration that is not found in any single contract.

A measure costs something and can bring new risks. A second data centre must be looked after. So calculate whether the measure is cheaper than the damage it prevents.

## CODE Production example
An experienced architect calculates with ranges and compares measures by what they bring for their money. The program simulates 50,000 years. It is better than a matrix with colours, because it also shows the bad year, which counts for the board, and not only the average.
```python
import random

random.seed(3)
YEARS = 50_000


def year_loss(likelihood, damage):
    """likelihood: range per year. damage: low, likely, high in million euros."""
    p = random.uniform(*likelihood)
    low, likely, high = damage
    return random.triangular(low, high, likely) if random.random() < p else 0.0


def simulate(likelihood, damage):
    losses = sorted(year_loss(likelihood, damage) for _ in range(YEARS))
    return sum(losses) / YEARS, losses[int(0.95 * YEARS)]


today = simulate((0.10, 0.33), (1.0, 2.0, 6.0))
print(f"{'today':<24} average {today[0]:.2f}m   1 year in 20 at least {today[1]:.1f}m")

measures = {  # cost per year in million, new likelihood, new damage
    "train two people": (0.12, (0.04, 0.12), (1.0, 2.0, 6.0)),
    "support contract": (0.25, (0.10, 0.33), (0.3, 0.8, 2.0)),
    "both": (0.37, (0.04, 0.12), (0.3, 0.8, 2.0)),
}
for name, (cost, likelihood, damage) in measures.items():
    average, bad = simulate(likelihood, damage)
    print(f"{name:<24} average {average:.2f}m   1 year in 20 at least {bad:.1f}m   "
          f"saves {today[0] - average:.2f}m for {cost:.2f}m")
```

## TABLE This or that
| Aspect | Avoid | Reduce | Pass on | Accept |
| Means | Do not do it, or end it | Less often or less bad | Insurance, contract | Bear it knowingly |
| Example | No health data in the tool | Train a second person | Support with guarantee | Travel tool fails for a day |
| Remains | Nothing, but the benefit is gone too | A smaller rest | Reputation, responsibility | Everything |
| Choose when | Benefit is small, danger large | It is worth the money | Others can bear it better | Small, or too expensive |

## TEXT Level 4: Architect
Speak about processes and money and not about technology. "Database version without support" does not interest the board. "If this gap is used, we cannot pay claims for a week" does. The translation is your job, because specialists for security and operation often speak in their own terms.

Accepting a risk is a decision of the business. If a head of department signs that claims may be down for two days, that is right. If IT has quietly known it for three years and told nobody, it is a failure. So each accepted risk has a name, a reason and an end date.

Beware of false certainty in both directions. If everything is red, nobody listens any more. If everything is green, nobody has looked. Say what you do not know: "We have not examined how company C's suppliers are connected."

Use risks for the order of the modernisation. A plan that begins with the most dangerous dependency finds money more easily than one that begins with the most beautiful technology. And after each measure, show what has become smaller. Otherwise the next budget talk begins from zero.

Consider also the risk of not doing something. The new platform may fail; but remaining on the old one is not free of risk either. The comparison is fair only if both appear.

## DIAGRAM Concentration that nobody sees
Settle claims -> Login service : needs
Create an offer -> Login service : needs
Collect premiums -> Login service : needs
Login service -> Provider X, region 1 : runs there
Payment supplier -> Provider X, region 1 : runs there too
Letter supplier -> Provider X, region 1 : runs there too
Provider X, region 1 -> Risk for the group : one failure, 5 effects

## TEXT A design decision
Claims system A: 14 months until the expert retires; the new platform is planned in 26 months. Option one: speed the platform up. Option two: hope that the expert stays longer. Option three: bridge the twelve months with training, a support contract and an emergency process.

You recommend option three. Speeding up a large replacement raises exactly the danger that one wants to avoid. The bridge costs about 0.4 million a year and lowers both likelihood and damage. In addition, you ask the expert whether they would like to advise two days a month after retiring, with a contract and not as a hope. If the bridge were not possible, for example because the maker offers no support any more, the replacement of the most important function would have to be brought forward.

## LIST Common mistakes
- A list of 80 risks for the board. Nobody sees the important ones. Show five, with a decision.
- Risks without cause and effect. Nothing can be done about them. Write them in one full sentence.
- "We have a contract" as the only measure. The damage hits you all the same. Prepare for the failure.
- Accepting in silence. Afterwards nobody knew. Name, reason, end date.
- Assessing only single systems. Common dependencies are overlooked. Follow the connections.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which answers to a risk are there? | Avoid, reduce, pass on, accept, examples |
| Working | Describe a technology risk for the board | Cause, event, effect in money, measure |
| Advanced | What is concentration risk? | Hidden common dependency, suppliers of suppliers |
| Architect | How do you decide between ten risks? | Ranges, bad year, cost of measure, appetite |

## LIST Remember
- Cause, event, effect: a risk in one sentence.
- Begin with the process and not with the server.
- Ranges are more honest than colours.
- Passing it on does not remove it.
- Accepted risks have a name and an end.
- Look for what many depend on together.
- Doing nothing is a risk too.

# Questions

## THEORY EASY
How do you formulate a risk so that something can be done about it?
ANSWER: In one sentence with cause, event and effect: "Because only two people know the system and one is retiring, a serious fault may not be repaired within a day, so that 900 claims a day are not handled." The cause shows how to make it rarer, the effect shows how to limit the damage, and the figure shows how important it is.
WHY: "The system is old" is a property and not a risk. Old systems can run reliably for years, and new ones can be dangerous.

## MULTIPLE_CHOICE EASY
A company takes out insurance against the failure of its data centre. Which statement is right?
OPTIONS:
( ) The risk has disappeared
( ) The likelihood of a failure falls
(*) Part of the financial damage is passed on, but the failure and its effect on customers remain
( ) The company no longer needs an emergency plan
ANSWER: Insurance pays money afterwards. Customers cannot be served in the meantime, and trust can be lost.
WHY: Insurers therefore often demand precautions such as tested backups, and do not pay if these are missing.

## THEORY MEDIUM
Why is a risk matrix with colours not enough for difficult decisions?
ANSWER: The words "medium" or "high" are understood differently by everyone. Quite different risks land in the same field, for example one million and nine million. Multiplying numbers for the fields has no real meaning. And one cannot compare whether a measure for 200,000 is worth it. For the few largest risks, I therefore estimate ranges for likelihood and damage and calculate with them. For a first overview, the matrix is useful.
WHY: Ranges sound less certain but are more honest. A field "yellow" conceals the same uncertainty without showing it.

## THEORY MEDIUM
What can an enterprise architect contribute to risk management that others cannot?
ANSWER: They know the connections across departments: which processes use the same service, which suppliers rely on the same provider, which data is found where. So they find risks that nobody sees in a single area, and can say what follows from a failure. They can also use the change plans to reduce risks along the way, for example by replacing the most dangerous dependency first.
WHY: Responsibility for the risks remains with the business and with risk management. Architecture supplies the map and proposals.

## SCENARIO MEDIUM
A head of department says: "I accept the risk", and wants to go live with a system without a backup. What do you do?
ANSWER: I make sure that they know what they are accepting: which data would be lost, how long work would stop, who else is affected. I ask whether they may decide this alone, because other departments or laws may be concerned. If only their own area is affected and the effect is limited, I record it with name, reason and end date. If others or customers are affected, it belongs one level higher. At the same time I offer the smallest solution, for example a daily export, which can perhaps be ready tomorrow.
WHY: Often the consequence was not clear to the person. When they have to sign a sentence such as "the data of 4,000 customers can be lost for good", many decide differently.

## SCENARIO HARD
You find out that the login, the payment supplier and the letter supplier all run in the same region of the same cloud provider. What do you do with this knowledge?
ANSWER: I check the facts by asking the suppliers, also about their emergency plans. Then I work out what a failure of a day and of three days would mean: which processes stop, what still works? With the owners I look at measures for the most important: a second region for our own login, an emergency way for urgent payments, an agreement with the suppliers on switching over. Not everything has to be doubled; letters can wait for three days. I bring the result to risk management and the board as a concentration risk with a recommendation. In future, the place of operation is asked for with every new supplier.
WHY: Each of the three choices was sensible by itself. In regulated industries such as finance in the EU, the supervisory authorities expect companies to know such dependencies on ICT suppliers.

## THEORY HARD
How do you decide whether technical debt should be reduced?
ANSWER: I look at the consequences and not at the beauty. Is the part changed often, so that each change becomes slower or more prone to errors? Is there a danger, for example missing updates or knowledge in a single head? Does it prevent something that the strategy needs? Then reducing it is worth it, and I calculate the effort against the saved time and the avoided damage. If it is old but stable, rarely touched and secure, I leave it and note a trigger for looking at it again. The reduction is planned in small steps together with changes that are due anyway.
WHY: "We have a lot of technical debt" does not convince anybody. "Each change to the tariff takes six weeks and not one because of this part" does.

## CODE_OUTPUT MEDIUM
What does this Python program print, and what does it tell the board?

```python
risks = {
    "mainframe fails": (0.20, 3.0),
    "data theft": (0.02, 40.0),
    "travel tool fails": (0.90, 0.05),
}
for name, (likelihood, damage) in sorted(
        risks.items(), key=lambda r: -r[1][0] * r[1][1]):
    print(f"{name}: {likelihood * damage:.2f}")
```
ANSWER: It prints `data theft: 0.80`, `mainframe fails: 0.60` and `travel tool fails: 0.05`, each on its own line, in million euros a year. The rarest event is in first place, because its damage is very large.
WHY: The product is an average over many years. It conceals the difference between a loss that is annoying and one that threatens existence. So for data theft, the 40 million should be shown separately.

# Subtopic: Compliance

# Lesson

## TEXT Big picture
Compliance means that a company keeps laws, contracts and its own commitments, and can prove it. For technology, the number of rules has grown strongly in recent years: data protection, resilience of financial companies, artificial intelligence, accessibility. Whoever treats this as paperwork at the end finds out shortly before the start that the solution is not permitted. Whoever builds it in turns most of the rules into properties of the systems. The enterprise architect translates between the language of the lawyers and that of the technicians.

## TEXT Level 1: Basics
A restaurant has to keep hygiene rules. It can clean in a panic before each inspection. Or the kitchen is arranged so that raw meat and salad never meet, the refrigerator records its temperature by itself, and the inspector may come at any time.

The second way is less work, although it needs more thought at the beginning.

Our example is the insurance group. It stores health data, decides on payments, and is a regulated financial company in the EU.

## TABLE Key terms
| Term | Meaning | Small example |
| Regulation | Rule from the legislator | GDPR, DORA, AI Act |
| Control | A measure that fulfils a rule | Access only with a second factor |
| Evidence | Proof that it works | Record of all accesses |
| Audit | Examination by others | Supervisory authority, auditor |
| Data residency | Where data may be stored | In the EU |
| Retention | How long it must or may be kept | 10 years, then deleted |
| Policy as code | Rule as a program | Storage outside the EU is refused |

## CODE First example
From the sentence of the law to the system. This translation is the real work, and it is done together by lawyers and architects. The last column answers the question that every auditor asks: "How do you know?"
```text
Rule (in simple words)      What it means for us        Built as           Evidence
--------------------------  --------------------------  -----------------  ----------------
Personal data only as long  Delete claims data 10       Nightly deletion   Daily count of
as needed                   years after closing         by class of data   deleted records
Only those who need it      Health data only for the    Role "medical",    Record of access,
may see it                  medical team                second factor      check each quarter
Know the ICT suppliers      Register with contracts     Required field at  Export at the
                            and dependencies            contract approval  press of a button
Serious incidents must be   Classify quickly, inform    Alarm, form,       Exercise twice a
reported in time            the authority               people on duty     year
```

## STEPS Level 2: Working knowledge
How to work with rules:
1. Clarify with legal and compliance which rules apply, to which company and to which systems.
2. Translate each into requirements that can be tested. Ask about the purpose when a sentence is unclear.
3. Look for overlaps. Many rules demand the same thing: know who has access, keep records, practise emergencies.
4. Set up one control for several rules.
5. Build it in where it applies to all: platform, login, templates.
6. Let evidence arise automatically in daily operation.
7. Record what is not fulfilled, with a plan and a person.
8. Follow changes: who watches new laws, who checks what they mean for us?

## DIAGRAM One control for several rules
Data protection law -> Know who has access : demands
Financial supervision -> Know who has access : demands
Customer contracts -> Know who has access : demand
Know who has access -> Common login : built once
Common login -> All applications : applies to
Common login -> Access records : creates evidence
Access records -> Auditor : at any time

## TEXT Level 3: Advanced
Some important rules in the EU, in brief. The GDPR regulates personal data; health data has special protection. DORA has applied to financial companies, including insurers, since 17 January 2025; it demands, among other things, management of ICT risks, reporting of major incidents, tests, and a register of contracts with ICT suppliers. The AI Act sets duties according to risk. Its dates for high-risk systems were postponed in 2026: to December 2027 for stand-alone systems and August 2028 for those in regulated products. Such dates change; always check the current text and ask your legal department.

Law describes aims and seldom technology. "Appropriate measures" is not a mistake but room for judgement. Record why you consider a measure appropriate. That is what an auditor wants to see.

Rules can contradict each other. Data must be kept for ten years, and the customer demands deletion. The solution usually is to block the data for everything except the legal purpose. Clarify such cases once in principle and not anew in every project.

Fulfilled on paper and fulfilled in fact are different things. If the guideline demands a check of access rights every quarter, and heads of department click "all correct" within ten seconds, there is evidence but no protection. A good control does not depend on care alone.

## CODE Production example
An experienced architect has the rules checked by a program each time something is created. It is better than a check list, because no deviation gets through unnoticed, the reason is named, and a permitted exception has an end date. The record of the results is at the same time the evidence.
```python
from datetime import date

EU_REGIONS = {"eu-central-1", "eu-west-1", "eu-north-1"}


def region(r):
    if r["data"] in ("personal", "health") and r["region"] not in EU_REGIONS:
        return "personal data must stay in the EU"


def encryption(r):
    if r["data"] == "health" and r.get("key") != "own":
        return "health data needs a key of our own"


def retention(r):
    if r["data"] != "public" and not r.get("delete_after_days"):
        return "nobody has said when this data is deleted"


def owner(r):
    if not r.get("owner"):
        return "no owner"


RULES = {"DP-1": region, "DP-2": encryption, "DP-3": retention, "GOV-1": owner}


def check(resource, exceptions, today):
    """Returns (rule, text, blocks) for each deviation."""
    results = []
    for rule_id, rule in RULES.items():
        problem = rule(resource)
        if problem:
            until = exceptions.get((resource["name"], rule_id))
            allowed = until is not None and until >= today
            results.append((rule_id, problem + (f" (exception until {until})" if allowed else ""),
                            not allowed))
    return results


photos = {"name": "damage-photos", "data": "health", "region": "us-east-1", "owner": "Claims"}
allowed = {("damage-photos", "DP-3"): date(2026, 6, 30)}
for rule_id, text, blocks in check(photos, allowed, date(2026, 3, 1)):
    print("STOP" if blocks else "note", rule_id, text)
```

## TABLE This or that
| Aspect | Check at the end | Check lists per project | Built into the platform |
| Found | Too late | If filled in honestly | At once, for everyone |
| Effort per project | High at the end | Medium | Low |
| Effort at the start | None | Low | High |
| Evidence | Collected by hand | Documents | Arises by itself |
| Choose when | Never as the only way | Rules needing judgement | Technical rules for many |

## TEXT Level 4: Architect
Form one common list of controls and connect the laws with it. If each new law gets its own project, with its own documents and its own team, the third one crushes the company. In most cases 70 to 80 percent of a new law is already fulfilled by what exists; the work lies in the rest.

Work with the lawyers and not after them. Invite them early, show them a drawing, ask for the purpose. A lawyer who understands the data flow often finds a simpler way than the technicians feared. And technicians who understand the reason build better than those who only get a list.

Beware of excessive obedience. "This is not allowed because of data protection" is one of the most frequently used and least frequently checked sentences. Ask for the paragraph and the purpose. Often it is allowed with a small change.

Use compliance as a lever for good architecture. Knowing one's suppliers, having owners, deleting data and practising failures is sensible anyway. A legal date brings the money for it that otherwise would not have come. But do not overload it with wishes that have nothing to do with it; that is noticed.

And be honest in the audit. A known gap with a plan is a normal finding. A concealed one is a disaster when it comes to light.

## DIAGRAM When a new law comes
Watch new laws -> What does it mean? : legal and architecture
What does it mean? -> Compare with controls : what do we have?
Compare with controls -> Already fulfilled : connect, show evidence
Compare with controls -> Gaps : few, concrete
Gaps -> Platform : if it concerns all
Gaps -> Single systems : if it concerns few
Platform -> Evidence : arises daily
Single systems -> Evidence : arises daily

## TEXT A design decision
The group must keep a register of its ICT suppliers. Option one: a project fills a spreadsheet once a year. Option two: buy a special tool. Option three: extend the existing repository and make the fields compulsory at the approval of each contract.

You recommend option three. The spreadsheet is out of date the day after, and the work returns each year. The special tool would be a further list beside the repository, which already knows applications and owners. Seven fields are added; without them, purchasing approves no contract. The first complete version still needs a special effort of about six weeks. If the date were in three weeks, you would begin with the spreadsheet and move it afterwards.

## LIST Common mistakes
- Asking legal one week before the start. The solution must be rebuilt. Include them in the design.
- A separate project for each law. The same things arise four times. One list of controls for all.
- Evidence collected by hand. Weeks of work before each audit. Let it arise in operation.
- "Data protection forbids it" without checking. Good solutions die. Ask for paragraph and purpose.
- Taking dates and details from memory. Laws change. Check the current text with legal.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does compliance mean for architecture? | Rule, requirement, control, evidence |
| Working | How do you implement a new law? | Scope, translate, compare, gaps, build in |
| Advanced | Two rules contradict each other | Purpose, legal decision, blocking, once in principle |
| Architect | How do you keep four laws at once? | Common controls, platform, automatic evidence |

## LIST Remember
- Translate rules into requirements that can be tested.
- One control can serve several laws.
- Built in beats checked at the end.
- Evidence should arise by itself.
- Ask for the purpose of a rule.
- Check dates and texts anew each time.
- A known gap with a plan is not a disgrace.

# Questions

## THEORY EASY
What is the difference between a rule, a control and evidence?
ANSWER: The rule says what must be achieved, for example "only those who need it may see health data". The control is the measure that achieves it, for example a role for the medical team with a second factor. The evidence shows that the control really works, for example the record of accesses and a quarterly check. All three are needed: a rule without a control is a wish, a control without evidence cannot be proven.
WHY: Audits often fail at the evidence, although the protection exists. If it arises automatically, this no longer takes any work.

## MULTIPLE_CHOICE EASY
A customer demands deletion of their data, but the law demands that paid claims be kept for ten years. What is usually the right way?
OPTIONS:
( ) Delete everything at once
(*) Delete what is not covered by the legal duty, and block the rest for all other purposes until the period ends
( ) Reject the request without an answer
( ) Keep all data and use it as before
ANSWER: The duty to keep covers only certain data and one purpose. The customer is informed of what is kept, why and for how long.
WHY: The exact extent is decided by the legal department. The systems must be able to block data instead of only deleting it; this has to be planned beforehand.

## THEORY MEDIUM
Why is it useful to assign several laws to one common list of controls?
ANSWER: Many laws demand similar things: controlled access, records, emergency plans, known suppliers. With a common list, a control is built and examined once and counts for all of them. For a new law one sees quickly what is already fulfilled, and concentrates on the gaps. Contradictions become visible, and employees get one instruction and not four.
WHY: Established catalogues such as ISO/IEC 27001 can serve as a basis. The assignment should be checked by legal, because small differences in the wording can matter.

## THEORY MEDIUM
What does "policy as code" mean, and where are its limits?
ANSWER: A rule is written as a program that automatically checks or prevents, for example that storage with personal data is created outside the EU. It applies to all in the same way, at once, and leaves a record. It is suitable for clear technical rules. It cannot judge whether a purpose is appropriate, whether the consent is understandable, or whether data has been classified correctly. For that, people are needed. Exceptions must be possible, with a reason and an end date.
WHY: The check is only as good as its input. If health data has been marked as "public", every rule lets it through.

## SCENARIO MEDIUM
A project lead says: "We are not allowed to use this cloud service because of data protection." How do you check this?
ANSWER: I ask who said so and which rule is meant. Then I describe the case concretely: which data, for what purpose, where is it processed, which contract exists? With this I go to the data protection officer with the open question: "Under what conditions would it be possible?" Often there is a way: another region, removing names, a contract for data processing, an own key. If the answer really is no, I record the reason, so that the next project does not have to ask again.
WHY: "Data protection" is often used as a reason when nobody has really checked. But one must not simply go on either; the clarification takes a day or two if the question is concrete.

## SCENARIO HARD
In four months a new law applies, and nobody in the group has looked into it. You are given the task. How do you proceed?
ANSWER: In the first week I clarify with legal: does it apply to us, to which companies, what must exist on the date and what may come later? In weeks two and three we translate the most important duties into testable requirements and compare them with our existing controls. The gaps are ordered by risk and effort. Then two tracks run: quick measures, if necessary by hand, so that the duty is fulfilled on the date; and lasting solutions in the platform. The board gets a page every two weeks with the state, open decisions and what will not be ready. If something cannot be ready, we clarify early with legal how to deal with it, and record a plan.
WHY: The usual mistake is to read for two months and build for two. With a rough comparison in the third week, one knows where the real work lies.

## THEORY HARD
How do you design systems so that evidence arises by itself?
ANSWER: Important events are recorded where they take place: login, access to sensitive data, change of rights, release, deletion. The records have a common form, go to a protected place, and cannot be changed. Changes to systems are made only through the pipeline, so that review, tests and approval are documented. Regular tasks such as the check of rights take place in a tool that records person, time and result. From this, reports are created at the press of a button. Personal data in the records is limited to what is necessary.
WHY: Records are not free: they cost storage and are themselves sensitive. So decide on purpose and period for each kind, instead of storing everything for ever.

## SCENARIO HARD
In preparing for an audit, you discover that the quarterly check of access rights has been carried out formally for two years, but nobody really looked: 300 former employees still have access. What do you do?
ANSWER: I report it immediately to security and compliance; the accesses are blocked on the same day, after a check for technical accounts that depend on them. Then it is examined whether any were used after the people left; if there is a suspicion, data protection and legal decide on further steps. In the audit we state the finding ourselves, with measures and dates. The cause is corrected at the source: whoever leaves the company automatically loses access through the personnel system. The quarterly check becomes smaller and more meaningful: only unusual rights, with a sample by a second person.
WHY: The control depended on the care of heads of department who had to go through long lists without a benefit. Automatic withdrawal removes the main cause, and the audit finds a company that has discovered its own error.
