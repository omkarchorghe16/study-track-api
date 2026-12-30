# Topic: Mergers and Operating Model

# Lesson

## TEXT Big picture
How a company is organised and how its systems are built belong together. If three companies merge and nobody decides how closely they are to work together, each project decides it anew: one unifies everything, the next leaves everything separate. The operating model answers this question. It says what is done in common, what stays separate, who decides, and what others do for us. Mergers and outsourcing are the moments when this has to be decided under time pressure. An enterprise architect who understands the operating model can prevent systems being built for an organisation that nobody wants.

## TEXT Level 1: Basics
Three couples move into one house together. Do they cook together every evening, or does each have its own kitchen? Is there one cash box? Who mows the lawn, or do they pay somebody? If they clarify this only after the kitchen has been built, it will be expensive.

There is no right answer, only one that fits the people and the purpose. But there must be one.

Our example is the insurance group formed from three companies with 4,000 employees.

## TABLE Key terms
| Term | Meaning | In the insurance group |
| Operating model | How the company works to create value | Claims in common, sales separate |
| Integration | Sharing data across units | One customer number |
| Standardisation | Working in the same way | The same claims process |
| Merger | Two or more become one | A, B and C |
| Divestment | A part is sold or separated | Travel insurance leaves |
| Sourcing | Doing it oneself or having it done | Data centre with a provider |

## STEPS Level 2: Working knowledge
How to connect organisation and architecture:
1. Ask for the purpose: why does the group exist, what is it to do better than three single companies?
2. Decide per capability: in common, the same way, or separate?
3. Name who decides on it.
4. Decide what the company does itself and what others do.
5. Only then derive which systems are common.
6. Set the order: what must work on the first day, what within a year, what later?
7. Check each project against this picture.

## DIAGRAM From purpose to systems
Purpose of the group -> Operating model : how close?
Operating model -> In common : claims
Operating model -> Same way, separate : contracts
Operating model -> Separate : sales
In common -> One platform : shared data
Same way, separate -> Same product, 3 times : own data
Separate -> Own systems : free choice

## TEXT Level 3: Advanced
Systems follow the structure of communication. If three claims departments do not speak to each other, their common platform will have three parts that do not fit together. This observation is known as Conway's law. So one can shape an organisation in order to get a certain architecture, but one cannot simply impose an architecture that contradicts the organisation.

The most expensive state is "undecided". If it is open for two years whether company C stays independent, all its projects are planned twice or not at all. A provisional decision with a date for review is better than none.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| What do we do in common, and what separately? | Operating model |
| How do we bring companies together or separate them? | Merger integration |
| What do we do ourselves, and what do others do? | Sourcing and partners |

## TEXT Level 4: Architect
You are often called too late: the contract has been signed, and now IT is supposed to be merged in twelve months. Try to be there earlier. A few questions before the signing, such as how old the systems are, which contracts end and how the data looks, can change the price by millions.

And show the board that the operating model is its decision. If it is not taken, you as architect take it secretly through the choice of systems. That may be flattering, but it is wrong.

## TEXT A design decision
Company C sells through brokers, A and B directly. The board asks whether C should get the same sales system. Option one: yes, one group, one system. Option two: no, C stays as it is. Option three: common customers and products, separate sales.

You recommend option three. Brokers work differently from customers on the website; a common system would become complicated for both. But customer number and products must be common, because otherwise claims and reports do not work. If the group wanted to give up the business with brokers in the coming years, C would change to the common system directly.

## LIST Common mistakes
- Choosing systems before the operating model is clear. The wrong organisation is cast in software. Decide first.
- Everything in common because it sounds economical. Real differences are lost. Decide per capability.
- Leaving it open. Projects plan twice. Decide provisionally, with a date.
- Underestimating people and culture. Systems are joined, departments are not. Plan both together.

## LIST Remember
- First how we want to work, then the systems.
- Integration and standardisation are two questions.
- Organisation and architecture shape each other.
- Undecided is the most expensive state.
- Decide per capability and not across the board.

# Subtopic: Operating model

# Lesson

## TEXT Big picture
An operating model describes how a company works in order to deliver its services: which units exist, what they do in common, what they do in the same way, who decides, and how information flows between them. It lies between strategy and daily life. The strategy says "one group, claims within two days". The operating model says "there is one claims organisation with one process, but three sales organisations". For the architect it is the most important input, because it determines which systems have to be shared and which may be different.

## TEXT Level 1: Basics
Compare three kinds of restaurant chains. In the first, everything is the same everywhere: menu, kitchen, prices. In the second, each restaurant cooks what it likes, but they buy together. In the third, only the owner is the same. All three can earn money. But a common kitchen system makes sense only in the first.

Our example: is the insurance group a chain of the first, second or third kind? The board has said "one group", and everyone understands something different by it.

## TABLE Key terms
| Term | Meaning | Small example |
| Operating model | How work is organised to deliver value | One claims organisation |
| Integration | How much data is shared | Common customers |
| Standardisation | How equal the processes are | The same check of cover |
| Shared service | One unit works for all | Payroll for the group |
| Decision right | Who has the last word | Group decides on claims |
| Local freedom | What units settle themselves | Advertising of company C |
| Conway's law | Systems mirror the communication | 3 teams, 3 parts |

## CODE First example
The four basic types arise from two questions: do the units have to share data, and do they have to work in the same way? The scheme goes back to research at MIT by Jeanne Ross, Peter Weill and David Robertson. It is suitable for individual capabilities as well as for entire companies.
```text
                        WORK IN THE SAME WAY?
                        no                         yes
SHARE DATA?   yes   COORDINATION               UNIFICATION
                    same customers,            one process, one system
                    different work             -> Claims
                    -> Sales

              no    DIVERSIFICATION            REPLICATION
                    independent                same process, own data
                    -> Damage prevention       -> Local offices
                       consulting
```

## STEPS Level 2: Working knowledge
How to work out the operating model with the board:
1. Take the capability map, top level.
2. Ask two questions for each: does the group gain something if data is shared? Does it gain something if work is done in the same way?
3. Demand a reason with an effect: customer notices it, costs fall, law demands it.
4. Enter each in one of the four fields.
5. Settle who decides: the group, a unit, or both together.
6. Look for contradictions, for example common claims but separate contract data.
7. Check with real cases: a customer of A has an accident with a customer of B. What happens?
8. Derive which systems are common, the same or free.
9. Write it on one page, have the board decide it, review it once a year.

## DIAGRAM Two questions per capability
Capability -> Share data? : first question
Share data? -> Same way of working? : yes
Share data? -> Equal process helps? : no
Same way of working? -> One system : yes, for example claims
Same way of working? -> Common data core : no, for example sales
Equal process helps? -> Same template, own data : yes
Equal process helps? -> Free : no

## TEXT Level 3: Advanced
Integration and standardisation are often confused. Sales in companies A and C can share customers without selling in the same way. Two offices can work in exactly the same way without ever exchanging a customer. Whoever does not separate the two builds common systems where common data would be enough.

A common process has a price: it fits each unit a little less well. This price is worth it if the customer or the costs gain noticeably. "Then it is uniform" is not yet a gain.

Decision rights are the hard core. If claims are common, somebody must be allowed to decide on the process for all, even against the head of claims in company B. If this is not settled, the group has a common system in which every change must be negotiated three times. In that case, separate ones would have been better.

Models change gradually and unnoticed. Each unit gets one small exception, and after five years a common process has become three. Or the other way round: a group of independent companies introduces one shared system after another until nobody is independent any more. Look at the page once a year and ask whether it is still true.

Teams, too, have an operating model. If the platform for claims is common, but three development teams in three companies each change "their part", the software will drift apart. So a team should be responsible for a business area across all companies.

## CODE Production example
An experienced architect checks whether systems and model fit together. This program compares the board's decision with the landscape and finds contradictions in both directions. It is better than the sentence "we want to standardise", because it also shows where too much has been unified.
```python
# capability: (share data?, same way of working?), decided by the board
MODEL = {
    "Claims": (True, True),
    "Sales": (True, False),
    "Local offices": (False, True),
    "Damage prevention": (False, False),
    "Payroll": (True, True),
}
# capability: (systems in use, common customer or staff data?, processes in use, who decides)
TODAY = {
    "Claims": (3, False, 3, "each company"),
    "Sales": (1, True, 1, "group"),
    "Local offices": (2, False, 1, "each company"),
    "Damage prevention": (1, False, 2, "each company"),
    "Payroll": (1, True, 1, "group"),
}
NAMES = {(True, True): "unification", (True, False): "coordination",
         (False, True): "replication", (False, False): "diversification"}


def contradictions(capability):
    share, same = MODEL[capability]
    systems, data_common, processes, decides = TODAY[capability]
    if share and not data_common:
        yield "data is to be shared, but it is not"
    if same and processes > 1:
        yield f"one way of working is wanted, there are {processes}"
    if share and same and systems > 1:
        yield f"{systems} systems for the same work"
    if not same and processes == 1 and systems == 1:
        yield "forced into one way, although freedom is wanted"
    if (share and same) and decides != "group":
        yield "nobody may decide for all"


for capability, answers in MODEL.items():
    found = list(contradictions(capability))
    print(f"{capability} ({NAMES[answers]}): {'fits' if not found else ''}")
    for text in found:
        print("   -", text)
```

## TABLE This or that
| Aspect | Unification | Coordination | Replication | Diversification |
| Data | Common | Common | Separate | Separate |
| Way of working | The same | Different | The same | Different |
| Systems | One for all | Common core, own systems | Same product, several times | Free |
| Who decides | Group | Both | Group on process | Unit |
| Choose when | Scale and one customer experience | Same customers, different business | Many similar places | Nothing in common but the owner |

## TEXT Level 4: Architect
The most useful question to the board is: "If claims in company B want to work differently from the rest, who decides?" If the answer comes at once and clearly, there is an operating model. If silence follows, there is only a slide.

Do not try to have a single type for the whole company. Almost every group is a mixture. What counts is that it is deliberate for each capability.

Pay attention to the limit of what is possible. From three separate worlds directly to complete unification is a leap that few survive. A sensible intermediate stage is often coordination: first share data, then unify the way of working. The first brings a benefit early and prepares for the second.

Connect the model with money and aims. If heads of units are paid by the result of their own unit, they will rationally resist anything common. Then no architecture will help. Tell the board this, because it is the only one that can change it.

And use Conway's law for yourself. If you want one claims platform, propose one team for it with people from all three companies, before the first line is written. If the team exists, the common software arises almost by itself. If it does not, no diagram will bring it into being.

## DIAGRAM First data, then way of working
Three separate worlds -> Common customer number : year 1
Common customer number -> Coordination : customers known everywhere
Coordination -> One claims team : year 2
One claims team -> Common rules : agreed
Common rules -> Unification of claims : year 3
Coordination -> Sales stays here : on purpose

## TEXT A design decision
The board says: "One group, so one system for everything." Option one: carry it out. Option two: contradict and leave the units separate. Option three: go through 20 capabilities with the two questions.

You recommend option three and need two half days for it. The result: six capabilities are unified, among them claims and payroll; seven share data; four only use the same template; three stay free. The board notices that "one system for everything" would have cost its own broker business its strength. If the group were small and sold only one product in one country, option one would be appropriate and cheaper.

## LIST Common mistakes
- Confusing shared data with an equal process. One unifies too much. Ask the two questions separately.
- One type for the whole company. It fits nowhere exactly. Decide per capability.
- No clear decision right. Every change is negotiated three times. Name who decides.
- Creeping exceptions. The model dissolves. Review once a year.
- Ignoring incentives. Units resist for good reasons. Bring it before the board.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is an operating model? | How work is organised, between strategy and daily life |
| Working | Integration or standardisation? | Sharing data against equal work, four types |
| Advanced | How do you use Conway's law? | Teams by business area, before the software |
| Architect | The board wants everything uniform | Per capability, price of uniformity, decision rights |

## LIST Remember
- Two questions: share data? work in the same way?
- Uniformity costs something. It must bring something.
- Whoever unifies must be allowed to decide.
- Mixtures are normal, if they are deliberate.
- First data, then way of working.
- Teams shape systems.
- Check once a year whether the page is still true.

# Questions

## THEORY EASY
What is the difference between integration and standardisation in an operating model?
ANSWER: Integration means that units share data, for example the same customers. Standardisation means that they work in the same way, for example with the same process for claims. Both can occur independently of each other: two sales departments can share customers and sell in completely different ways; two offices can work in exactly the same way without having a customer in common.
WHY: The distinction prevents expensive mistakes. Where only shared data is needed, a common core is enough, and nobody has to give up their proven way of working.

## MULTIPLE_CHOICE MEDIUM
A company has 200 bakeries. They all bake and sell in the same way, but each has its own customers and no need to exchange data. Which type fits?
OPTIONS:
( ) Unification
( ) Coordination
(*) Replication
( ) Diversification
ANSWER: The way of working is the same, and the data is separate. So each bakery gets the same system from a template, with its own data.
WHY: With a common customer card for all branches, this would change: then data would be shared, and the model would move towards unification.

## THEORY MEDIUM
What does Conway's law say, and how do you use it as an architect?
ANSWER: It says that systems mirror the communication structure of the organisation that builds them. Three separate teams tend to create three parts with hard borders between them. I use it by first considering which architecture is wanted, and then proposing teams that fit it, for example one claims team with people from all three companies and responsibility for the whole platform. Conversely, I recognise from the organisation where the software will probably drift apart.
WHY: Changing teams is not a purely technical decision. It has to be taken with the heads of department, and the reasons must be explained to the people.

## THEORY MEDIUM
Why must decision rights be settled for a common process?
ANSWER: A common process has to be changed constantly: new laws, new products, improvements. If nobody may decide for all, every unit has a veto. Then changes take months or do not come at all, and the units begin to build their own ways alongside. So there is one responsible person, who hears the units but decides in the end, and a way for justified exceptions.
WHY: This is the most uncomfortable part, because somebody gives up influence. That is why it is often left open, and it later surfaces as an apparent IT problem.

## SCENARIO MEDIUM
In the workshop, each head of a unit explains that their area is "special" and cannot be standardised. What do you do?
ANSWER: I ask for concrete examples: "What exactly do you do differently, and what would happen if you did it like the others?" I distinguish three kinds of reasons: customers or law demand it; the product is really different; it has always been so. The first two stay as a permitted difference. For the third we look at what the change would bring and cost. I go through a real case with all of them at the same time, for example a water damage. Usually it turns out that 80 percent is the same and that a few points really differ.
WHY: "We are special" is also a protection against loss. Asking about the case brings the discussion from feelings to facts, without embarrassing anyone.

## SCENARIO HARD
Two years after the introduction of the common claims process, there are 34 exceptions for single companies. How do you deal with them?
ANSWER: I make a list: who, since when, why, how many cases a month, what does it cost? Then I sort. Exceptions that all would like to have become part of the common process. Those with a legal reason remain and are described. Those with few cases are done by hand. For the rest, the person responsible for the process decides, with an end date. I also look at how they arose: perhaps the process was too rigid, or anyone could approve exceptions. In future, each one has an end date, and the number is reported to the board.
WHY: 34 exceptions mean that the operating model has quietly changed. Either the process is adapted, or the board decides openly that less is to be unified.

## THEORY HARD
A group wants to move from three completely separate companies to one unified one. Why do you often recommend an intermediate stage, and which one?
ANSWER: The direct leap changes data, processes, systems, responsibility and teams at the same time. This overloads people and makes errors hard to find. As an intermediate stage, I often recommend coordination: first the data is shared, for example a customer number and contract information, while everyone continues to work as before. This brings a benefit early, such as one view of the customer, and shows how different the companies really are. After that, one unifies the way of working where it is worthwhile.
WHY: It can also turn out that the intermediate stage is enough for some capabilities. Then one has saved oneself an expensive unification that nobody needs.

## CODE_OUTPUT EASY
What does this Python program print?

```python
types = {(True, True): "unification", (True, False): "coordination",
         (False, True): "replication", (False, False): "diversification"}
capabilities = {"Claims": (True, True), "Sales": (True, False), "Offices": (False, True)}

for name, (share_data, same_way) in capabilities.items():
    systems = "one" if share_data and same_way else "several"
    print(name, types[share_data, same_way], systems)
```
ANSWER: It prints `Claims unification one`, `Sales coordination several` and `Offices replication several`, each on its own line. Only if data is shared and the work is the same is one common system usually the obvious choice.
WHY: `types[share_data, same_way]` is the same as access with the pair in brackets. The rule on systems is a starting point: "several" for the offices can be the same product installed several times.

# Subtopic: Merger integration

# Lesson

## TEXT Big picture
If a company buys another or sells a part of itself, systems have to be connected or separated, usually under time pressure and with incomplete knowledge. Many mergers do not reach the savings that were promised at the purchase, and IT is a frequent reason: contracts nobody knew about, data that does not fit, and experts who leave. The enterprise architect helps at three points: before the purchase to judge what one is buying, for the first day so that everything goes on running, and afterwards to choose the order.

## TEXT Level 1: Basics
Two households move in together. Before that, it is worth taking a look: is there mould, are there debts? On the first day everyone needs a bed, a key and something to eat, not a new kitchen. In the first weeks one sorts out: we do not need two washing machines. And some things you first leave standing in boxes.

Nobody would begin by tearing down the walls on moving day.

Our example: the insurance group buys a fourth company, D, with 350 employees and 45 applications.

## TABLE Key terms
| Term | Meaning | Small example |
| Due diligence | Examination before the purchase | Systems, contracts, risks |
| Day 1 | First day of belonging together | Everyone can work and pay |
| Clean team | Neutral group that may see secret data | Before the approval |
| Synergy | Saving or gain through merging | One claims system less |
| TSA | Seller goes on providing IT for a time | 12 months of payroll |
| Absorb, combine, keep apart | Three ways of integration | D is absorbed |
| Carve-out | Separating a part | Travel insurance is sold |

## CODE First example
The questions for the examination before the purchase. They fit on one page and can be answered in two weeks. The last column says why the answer is worth money.
```text
Question                                          Why it matters
------------------------------------------------  ------------------------------------
Which 10 systems carry the business, how old?     Replacement costs come to us
Which contracts end or change on a sale?          Licences may become invalid or dearer
Who knows the important systems, will they stay?  Knowledge leaves with the people
How good is the customer data? (sample)           Sets duration and cost of the move
Any known attacks, open gaps, missing backups?    We buy the damage as well
What does the parent company provide today?       It ends, so we need a replacement
Which projects are running, with which promises?  Costs that are not in the price
```

## STEPS Level 2: Working knowledge
From the examination to the merger:
1. Clarify the purpose of the purchase: customers, products, people, technology? It decides on the way.
2. Examine systems, contracts, people, data and security. State what you could not see.
3. Choose the way: absorb, combine or keep apart, for each area if necessary.
4. Plan the first day: login, email, payment, claims, telephone, emergency contacts.
5. Bind the few people without whom nothing works.
6. In the first 100 days: connect networks securely, common reports, quick savings.
7. Move customers and contracts in waves, beginning with a small group.
8. Switch off the old systems, and end the services of the seller before they become expensive.
9. Count the promised synergies only when the bills have ended.

## DIAGRAM Three sections of a merger
Examination -> Purchase contract : price, guarantees
Purchase contract -> Day 1 : after approval
Day 1 -> Everyone can work : minimum
Everyone can work -> First 100 days : connect, quick gains
First 100 days -> Move in waves : customers, contracts
Move in waves -> Old systems off : bills end
Old systems off -> Synergy real : counted now

## TEXT Level 3: Advanced
Before the authorities have approved it, the companies are still competitors. They may plan but not already act as one, and may not exchange sensitive data such as prices. A small neutral group, often external, may see it and gives only summaries. Follow the rules of the legal department strictly here. A premature connection of the networks can be expensive.

The way follows from the purpose. If one buys customers, the company is usually absorbed: its customers move to our systems, and theirs disappear. That is the quickest way. If one buys a young team with a special product, absorbing destroys precisely what one has paid for. Combining, that is taking the best of both, sounds fair and takes the longest.

Security is weakest in the first weeks. Everyone expects emails from unknown colleagues, and attackers know that. In addition, one connects a network whose condition one does not know. So examine first, then connect, with narrow passages and not with an open door.

The service of the seller for a transition period (TSA) buys time, but it has an end and often a rising price. Whoever has not become independent by then pays or stands still. Plan backwards from this date.

Selling is not the reverse of buying. When separating a part, one must find out what it shares with the rest: data, contracts, licences, people. What has grown together over ten years does not fall apart in three months.

## CODE Production example
An experienced architect chooses per area which system stays, by rules that were agreed beforehand. The program shows the choice, the reason and where the data makes the move expensive. It is better than negotiations system by system, in which the louder side wins.
```python
from dataclasses import dataclass


@dataclass(frozen=True)
class System:
    fit: int          # 1 to 5: covers the needs of both companies
    health: int       # 1 to 5: technology, support, skills
    cost: float       # million a year
    contracts: int    # thousand customers or contracts on it


AREAS = {  # area: (ours, theirs, share of their data that fits without rework)
    "Claims": (System(4, 4, 2.6, 900), System(3, 2, 0.9, 110), 0.82),
    "Payroll": (System(4, 4, 0.9, 4), System(4, 3, 0.2, 0), 0.97),
    "Pet insurance": (System(1, 3, 0.3, 5), System(5, 4, 0.4, 60), 0.90),
    "Website": (System(4, 3, 0.7, 900), System(4, 4, 0.3, 110), 1.00),
}


def score(s):
    return 0.6 * s.fit + 0.4 * s.health


for area, (ours, theirs, clean) in AREAS.items():
    difference = score(ours) - score(theirs)
    if abs(difference) < 0.5:                       # nearly equal: move as little as possible
        winner = "ours" if ours.contracts >= theirs.contracts else "theirs"
        reason = "about equal, fewer to move"
    else:
        winner = "ours" if difference > 0 else "theirs"
        reason = f"better by {abs(difference):.1f}"
    loser = theirs if winner == "ours" else ours
    rework = round(loser.contracts * (1 - clean) * 1000) if winner == "ours" else None
    effort = "" if not rework else f", {rework:,} records need rework"
    print(f"{area:<14} keep {winner:<6} ({reason}){effort}; saves {loser.cost:.1f}m a year once it is off")
```

## TABLE This or that
| Aspect | Absorb | Combine the best | Keep apart |
| Duration | 6 to 18 months | 2 to 4 years | None |
| Saving | Large, quick | Large, late | Small |
| Danger | Customers and people leave | Endless discussion | Purchase brings little |
| Feeling of the people | Losers on one side | Fair, but tiring | Calm |
| Choose when | We buy customers, they are smaller | Two of equal size | We buy a team or special product |

## TEXT Level 4: Architect
Speed beats perfection. Every month with two worlds costs money and nerves, and the best people of the purchased company leave if their future is open. A decision that is 80 percent right after four weeks is worth more than a perfect one after nine months. Say openly which decisions are provisional.

For the first day, less is more. The aim is that customers notice nothing and employees can work. A common email address and a greeting are enough. Everything else that somebody wants to have ready "on day 1" increases the danger.

Correct the synergies early if they are not right. If the purchase price contains 10 million of savings through merged IT, and you see only 6, tell the board before the contract is signed. Afterwards it will be your problem.

Treat the people of the other company as you would want to be treated. Do not call it "legacy". Someone who has looked after a system for ten years knows why it is as it is. If they leave because of disrespect, the only description of the interfaces leaves with them.

After the merger, write down what you have learned. The next purchase will come. A company that has a plan for day 1, a list of questions and an experienced core team merges the second company in half the time.

## DIAGRAM Connecting a foreign network safely
Network of company D -> Examination : gaps, accounts, backups
Examination -> Urgent repairs : before connecting
Urgent repairs -> Narrow passage : login and email only
Narrow passage -> Watching : 4 weeks, closely
Watching -> Further systems : one by one
Further systems -> Common network : last, or never

## TEXT A design decision
Company D has 110,000 customers and its own claims system. Option one: keep D apart. Option two: move D to the common claims platform, which is just being built. Option three: move D to our present system A first.

You recommend option two, but only after company B has moved, that is in about 18 months. D's system is supported until then. Option three would mean moving customers twice, and system A is to end. Keeping it apart for ever would contradict the purpose, since D was bought for its customers and for savings. If D's system had failed the security examination, one would have to act at once, and option three would be the lesser evil.

## LIST Common mistakes
- IT is asked only after the signing. Surprises cost millions. Examine beforehand, even if only for two weeks.
- Too much on the first day. The danger grows. Only what is necessary for work.
- Connecting networks immediately. One gets their problems. Examine, repair, narrow passage.
- Leaving open for months who stays. The best leave. Decide quickly and speak openly.
- Forgetting the end of the TSA. It becomes expensive. Plan backwards from the date.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What must work on the first day? | Working, paying, customers, security, contacts |
| Working | What do you examine before a purchase? | Systems, contracts, people, data, security |
| Advanced | Absorb, combine or keep apart? | Purpose of the purchase, size, duration, people |
| Architect | The promised synergies are not realistic | Facts early, range, before signing, alternatives |

## LIST Remember
- The purpose of the purchase decides on the way.
- Two weeks of examination can save millions.
- The first day needs the minimum.
- Examine first, then connect.
- Quick decisions keep good people.
- Move customers only once.
- Synergy exists when the bill has ended.

# Questions

## THEORY EASY
What should an IT examination before the purchase of a company clarify?
ANSWER: Which systems carry the business, and in what condition they are. Which contracts and licences remain valid after the sale. Who knows the important systems and whether these people will stay. How good the customer data is. Whether there are open security gaps or past attacks. Which services the seller has provided so far and which will disappear. And which running projects cause costs. What could not be examined is named expressly.
WHY: The results flow into the price, into guarantees in the contract and into the plan. A gap found afterwards is paid for by the buyer.

## MULTIPLE_CHOICE EASY
What is the most sensible IT aim for the first day after a merger?
OPTIONS:
( ) All systems have been merged
( ) Both companies use the same claims system
( ) All employees have new devices
(*) Everyone can work, customers can be served and payments made, and security is guaranteed
ANSWER: The first day is about continuity. Merging the systems takes months to years and is planned step by step.
WHY: Each additional aim for this day increases the danger of a disturbance at the moment at which customers, employees and the press are looking particularly closely.

## THEORY MEDIUM
When do you absorb a purchased company, and when do you keep it apart?
ANSWER: Absorbing fits when customers or market share were bought, when the company is clearly smaller, and when its way of working brings no special advantage. Then its customers move to our systems, and the savings come quickly. Keeping it apart fits when a special product, a team or a different way of working was bought which would be destroyed by adapting. Then one connects only what is necessary, for example finance, security and reports. The purpose of the purchase decides.
WHY: Mistakes happen in both directions: a creative team is suffocated by group rules, or a bought competitor continues to run beside us at full cost for years.

## THEORY MEDIUM
What is a transitional service agreement (TSA), and what must you pay attention to?
ANSWER: It is an agreement by which the seller continues to provide certain services for a limited time after the sale, for example payroll, network or operation of a system. The buyer gains time to build a replacement. Attention must be paid to an exact description of the services, price and price increases, the end date, the possibility of a short extension, access to data, and who helps in case of a fault. A plan is made backwards from the end date.
WHY: The seller has no lasting interest in good service. If knowledgeable people leave there, quality declines before the agreement ends.

## SCENARIO MEDIUM
Two weeks after the purchase, the best developer of the purchased company tells you that they are thinking of leaving because nobody says how things will go on. What do you do?
ANSWER: I listen, thank them for their openness and tell them what I know, what I do not know and when it will be decided. I do not promise what I cannot keep. On the same day I speak to management: there is a list of key people who should quickly get a talk about their role, and perhaps an agreement to stay. I propose bringing this person into the group that decides on the future of the systems. In addition, their knowledge is shared with a second person, without this looking like preparation for a dismissal.
WHY: The open question is usually worse than bad news. The good people leave first, because they find something else quickly.

## SCENARIO HARD
The purchase price assumes 10 million of IT savings a year. Your examination shows at most 6 million, from the third year. The contract is to be signed in five days. What do you do?
ANSWER: I summarise it on one page: where the 10 million came from, which parts are realistic, which are not and why, with a range and the largest uncertainties. I have it checked by finance on the same day and take it immediately to the member of the board responsible, not only to the project group. I name ways: a lower price, guarantees in the contract, a different integration, or a deliberate purchase for other reasons. The decision is made by the board. I record what I presented.
WHY: Five days before the signing, everyone wants to hear yes. Precisely then the information is most valuable, because afterwards the savings will be demanded from IT as an obligation.

## THEORY HARD
What is particularly difficult about separating a part of a company, compared with buying one?
ANSWER: One has to find out what is shared: databases in which the data of both is mixed, licences that apply only to the whole, services of the group such as login and payroll, people who work for both, interfaces nobody knows. The part must be able to live independently from the date of separation, and must not see data of the remaining company. At the same time daily business goes on, and the employees are uncertain. Often a copy of the systems is made, from which foreign data is removed, and a transitional service agreement bridges the rest.
WHY: The remaining company also has a problem: shared costs stay with it, although the part that used to carry some of them has gone.

## CODE_OUTPUT MEDIUM
What does this Python program print?

```python
savings = {"Claims": (0.9, 18), "Payroll": (0.2, 6), "Website": (0.3, 9)}
one_off = 1.1
months = 24

saved = sum(per_year * max(months - off_after, 0) / 12
            for per_year, off_after in savings.values())
print(round(saved, 3), round(saved - one_off, 3))
```
ANSWER: It prints `1.125 0.025`. Claims saves for 6 months (0.45), payroll for 18 (0.3), the website for 15 (0.375). After two years, the merger has just paid for its one-off costs, although the "savings per year" add up to 1.4 million.
WHY: Savings count only from the moment of switching off. If claims were delayed by six months, the result would be clearly negative: 0.45 million would be missing.

# Subtopic: Sourcing and partners

# Lesson

## TEXT Big picture
Sourcing means deciding what a company does itself and what others do for it: buy software, hand over operation, have it developed by partners, or build it with its own people. No company does everything itself. But each handover changes something: one gains abilities and gives up control and knowledge. The question is therefore not "what is cheapest?" but "what must we be able to do ourselves in five years?". The enterprise architect sees the total, and thus also when five sensible single decisions together lead to a company that can no longer change anything itself.

## TEXT Level 1: Basics
A restaurant can have its laundry washed. That is sensible: every laundry can do it, and no guest comes because of the tablecloths. It can also have the bread delivered. But if it orders the main dishes as well, what is it still? And if the baker goes bankrupt on Friday, it should know another one.

Our example is the insurance group. It works with 140 IT suppliers. Nine of them are important.

## TABLE Key terms
| Term | Meaning | Small example |
| Sourcing | Who provides what | Own team, partner, provider |
| Core ability | What makes us special | Judging claims, setting prices |
| Outsourcing | Handing over a task for the long term | Operation of the data centre |
| SLA | Promised service level | 99.9% available |
| Vendor lock-in | Changing would be very expensive | Contract data in their format |
| Retained organisation | Own people who steer partners | 6 architects and managers |
| Exit clause | Right and help on leaving | 12 months, data export |

## CODE First example
An overview of who does what, and why. The third column prevents a decision being made by price alone. The last shows what has to stay in the company, even when the work has been handed over.
```text
Area                    Who does it         Why                        Stays with us
----------------------  ------------------  -------------------------  ---------------------
Rules for claims        own team            customers notice it        everything
Prices of insurance     own team            our advantage              everything
Claims platform         own team + partner  too few people for now     design, code, tests
Workplace, email        provider            the same everywhere        rights, contract
Data centre, mainframe  provider            special skills are rare    emergency plan, data
Payroll                 SaaS                the same everywhere        control of results
Checking pictures       partner, trial      we do not know it yet      test data, judgement
```

## STEPS Level 2: Working knowledge
How to decide on sourcing:
1. Take the capability map. What do customers notice, what makes us different?
2. Ask for each: is there a market with several good providers?
3. Judge what happens if the partner fails or leaves.
4. Decide: ourselves, together, or handed over.
5. For whatever is handed over: who in the company still understands it well enough to judge it?
6. Describe the result and the quality, not the way.
7. Settle data, rights to code, checks, price changes and leaving before you sign.
8. Classify suppliers by importance. Look after the few important ones closely.
9. Look every year: is it still right, what have we learned, what should come back?

## DIAGRAM Do it yourself or hand it over?
Capability -> Makes us special? : first question
Makes us special? -> Own team : yes
Makes us special? -> Good market? : no
Good market? -> Buy or hand over : yes
Good market? -> Own team : no, too special
Own team -> Partner helps for a time : people missing
Buy or hand over -> Someone who understands it : stays with us

## TEXT Level 3: Advanced
One can hand over work but not responsibility. If the partner loses customer data, the letter to the customers bears your name. For financial companies in the EU, DORA says this explicitly for ICT services: responsibility remains with the company, important contracts need certain contents, and a register of suppliers has to be kept.

Knowledge disappears quietly. In the first year after a handover, your own people still know everything. After four years, nobody can judge whether the offer for a change is appropriate. Then one pays what is demanded. So a small group must remain that is good enough to disagree with the partner.

Incentives in contracts take effect. A partner paid by hours has no reason to become faster. One paid by the number of tickets has no reason to remove causes. Pay for results where they can be described, and share improvements.

Suppliers have suppliers. Your nine important partners perhaps use the same cloud provider. Ask about it, and about where data is processed.

Low prices in the tender often become expensive changes later. Look at how much a change costs that is not in the contract, since changes are certain to come. Compare over the entire term, including your own effort for steering, which often makes up some ten percent.

## CODE Production example
An experienced architect assesses suppliers regularly by the same rules. This program determines how closely each has to be looked after and where action is needed. It is better than a list by turnover, because a small supplier can be more critical than a large one.
```python
from collections import Counter
from datetime import date

TODAY = date(2026, 3, 1)
SUPPLIERS = [
    # name, million a year, supports a critical function, months to replace,
    # exit plan tested on, contract ends, runs on
    ("Data centre partner", 6.2, True, 18, date(2025, 9, 1), date(2028, 6, 30), "own"),
    ("Pictures of damage", 0.2, True, 6, None, date(2027, 3, 31), "Cloud X"),
    ("Payment service", 0.6, True, 9, date(2023, 5, 1), date(2026, 12, 31), "Cloud X"),
    ("Workplace provider", 3.1, False, 12, None, date(2029, 1, 31), "Cloud Y"),
    ("Letter printing", 0.9, True, 3, None, date(2027, 9, 30), "Cloud X"),
    ("Canteen app", 0.03, False, 1, None, date(2026, 5, 31), "Cloud X"),
]


def level(critical, months):
    if critical:
        return "A close" if months >= 6 else "B regular"
    return "B regular" if months >= 12 else "C simple"


for name, cost, critical, months, tested, ends, _ in sorted(
        SUPPLIERS, key=lambda s: (level(s[2], s[3]), -s[1])):
    actions = []
    if level(critical, months).startswith("A"):
        if tested is None:
            actions.append("no exit plan")
        elif (TODAY - tested).days > 730:
            actions.append(f"exit plan is from {tested.year}")
    left = (ends.year - TODAY.year) * 12 + ends.month - TODAY.month
    if critical and left <= months + 3:
        actions.append(f"decide now: {left} months left, a change takes {months}")
    print(f"{level(critical, months):<10} {name:<21} {cost:>5.2f}m  {'; '.join(actions)}")

cloud, count = Counter(s[6] for s in SUPPLIERS if s[2] and s[6] != "own").most_common(1)[0]
print(f"{count} critical suppliers depend on {cloud}")
```

## TABLE This or that
| Aspect | Own team | Partner in our team | Handed over | Standard software |
| Knowledge | Grows with us | Leaves again | With the partner | With the maker |
| Speed at the start | Slow, hiring | Quick | Medium | Quick |
| Control | High | High | Medium | Low |
| Cost | Steady | High per day | Contract | Per user |
| Choose when | Core of the business | People missing for a time | Clear, common task | The same everywhere |

## TEXT Level 4: Architect
Decide by abilities and not by price. Ask the board: "What must we never have to ask others about?" In insurance this is judging risk, setting prices and paying claims. Whoever hands over these things becomes a sales office for somebody else's product.

Look at the sum. One external partner for the platform, one for operation, one for tests, one for architecture: each decision has reasons. Together it means that nobody in the company knows the system. Give an honest account once a year of which critical systems could be changed by your own people.

A good partnership needs both sides. If you only push down the price, you get the weakest people and an interest in every additional bill. With the few important partners, it is worth having common aims, open talks and a fair price. Precisely for that reason, you also need a tested way to leave: it keeps the relationship healthy.

Bringing something back is allowed. If something was handed over ten years ago and has now become the core, for example data analysis, build up your own team again. That takes two to three years. So begin before it burns.

And consider people. Whoever hears "we are examining outsourcing" looks for a new job. Prepare quickly and quietly, decide clearly, and tell those concerned personally, before it stands in the newspaper.

## DIAGRAM Keeping knowledge although the work is handed over
Partner builds -> Code in our repository : from day 1
Partner builds -> Decisions recorded : by both
Partner builds -> Reviews the work : shows it
Our small team -> Reviews the work : understands it
Our small team -> Builds a part itself : stays able
Code in our repository -> Change of partner possible : in 6 months
Decisions recorded -> Change of partner possible : in 6 months
Reviews the work -> Fair price for changes : can judge

## TEXT A design decision
The claims platform needs 20 developers; you have 9. Option one: hand over the entire development to a partner. Option two: wait until you have hired eleven. Option three: mixed teams of your own people and a partner, with your lead, your repository, and a plan to go from 9 to 16 in two years.

You recommend option three. Claims are a core of the business and will change constantly; whoever builds them must stay. Waiting would cost a year and a half. In the contract it says that knowledge is passed on, that people can be taken over after a time, and how the partner withdraws step by step. If it were payroll, option one, or better a finished product, would be right.

## LIST Common mistakes
- Deciding by daily rate. Cheap becomes expensive through changes and steering. Calculate over the term.
- Handing over everything, including the understanding. Nobody can judge any more. Keep a small, good team.
- Settling the exit at the end. Then you have no power to negotiate. Before signing.
- Treating all suppliers the same. The important ones get too little attention. Classify them.
- Paying for hours and expecting speed. The incentive is wrong. Pay for results.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What would you never hand over? | Core of the business, understanding, responsibility |
| Working | What belongs in a contract with a partner? | Result, data, code, checks, changes, exit |
| Advanced | How do you prevent loss of knowledge? | Small own team, repository, reviews, mixed work |
| Architect | Operation was handed over ten years ago. Take it back? | Importance today, market, time, steps |

## LIST Remember
- Work can be handed over, responsibility cannot.
- What makes you special stays with you.
- Keep enough knowledge to disagree.
- Look at the sum of all decisions.
- Negotiate the exit before the entry.
- Small suppliers can be critical.
- Bringing something back is not a defeat.

# Questions

## THEORY EASY
Which criteria do you use to decide whether a company should do something itself?
ANSWER: First: does it make us special in the eyes of customers, or is it the same everywhere? Second: is there a working market with several good providers? Third: how badly would a failure or price rise of the partner hit us? Fourth: do we have the people, or could we get them? Core abilities stay in the company, common ones can be bought or handed over. Price is compared only after this.
WHY: The answer can change: what is common today may become the core in five years. Therefore the decision is reviewed regularly.

## MULTIPLE_CHOICE EASY
A company has handed over the operation of a system to a partner. The partner loses customer data through carelessness. Who is responsible to the customers?
OPTIONS:
(*) The company itself; it may have claims against the partner
( ) Only the partner
( ) Nobody, because it was an accident
( ) The authority that approved the contract
ANSWER: The customers have a contract with the company and gave it their data. Work can be handed over, but not this responsibility.
WHY: What the partner has to pay depends on the contract. The loss of trust remains with the company in any case; so choice and control of partners are part of its duties.

## THEORY MEDIUM
Why should a company keep its own experts although it has handed over a task?
ANSWER: Somebody must be able to say what is needed, judge offers, check quality and contradict the partner. Without this knowledge, one accepts every price and every explanation. In addition, a change of partner is hardly possible if nobody understands the system. A small group is enough, but it has to be technically good and work on the subject regularly, for example through reviews or a part it builds itself. Mere contract managers cannot do this.
WHY: The savings of a handover are often calculated as if nobody were needed any more. The cost of this small group belongs in the comparison from the start.

## THEORY MEDIUM
What should be settled before signing with an important supplier, so that you can leave again?
ANSWER: In which form and by when we get all data back, including during the term as a test. Who has the rights to code and configuration. How long the provider will continue to provide services during a change and at what price. Which help it gives, and that data is deleted afterwards. Periods of notice, and reasons for ending early, for example after serious incidents or a sale of the provider. In addition, there is an internal plan of who does what in a change.
WHY: Before signing, the supplier wants to win us and is ready to agree. Afterwards every one of these points is an additional bill.

## SCENARIO MEDIUM
A partner demands 180,000 euros for a change that seems small to you. Nobody in your company can judge whether this is appropriate. What do you do?
ANSWER: In the short term, I ask for a breakdown: which parts, how many days, which risks, what would a smaller solution cost? I get an opinion from an experienced person, internal or external, who looks at the code with the partner. Often the talk alone leads to a cheaper way. In the long term, I treat it as a warning sign: we need one or two people who know the system, access to the code, and participation in reviews. In the contract, we agree on comparable prices for typical changes.
WHY: Perhaps the price is even justified, because the system is badly built. But that would be important information too. Without our own knowledge, we cannot distinguish the two.

## SCENARIO HARD
You find out that four of your five most critical systems can no longer be changed without external partners. The board considers this normal. How do you present the matter?
ANSWER: I show what it means with concrete situations: partner A raises its prices by 30 percent; partner B is bought by a competitor; a law requires a change within three months. For each: how long would we need, what would it cost, what would come to a standstill? I separate the four systems: for payroll it is unimportant, for claims and prices it is not. I propose building up our own ability for these two, three to five people over 18 months, first alongside the partner. I state the price and how one recognises that it has succeeded, for example that our own team delivers a change on its own.
WHY: "Dependent" is an abstract word that the board can shrug off. The question "what do we do on the day after the letter with the price increase?" cannot be shrugged off.

## THEORY HARD
How do contract incentives influence the behaviour of partners, and how do you design them well?
ANSWER: Partners do what they are paid for. Payment by hours rewards duration. A fixed price rewards the smallest possible scope and additional bills for changes. Payment per ticket rewards many tickets. I choose according to the task: for clear results a fixed price in small steps, for uncertain development a fixed team with common aims and short periods of notice, for operation a price with quality and a reward for fewer incidents. Improvements that save cost are shared. A few figures are examined together each month, including satisfaction.
WHY: No contract replaces cooperation. But a wrong incentive will gradually destroy even good cooperation, because the people at the partner are measured by it.

## SCENARIO HARD
An important small supplier with 15 employees, whose software checks your pictures of damage, tells you that it is in financial difficulties. What do you do?
ANSWER: I thank them for their openness and clarify quickly: how long is it certain to go on, what would help, who else is interested? In parallel I secure ourselves: current export of our data, access to the source code if agreed, a description of operation. I examine what we would do without the system; pictures could be checked by hand for a time with additional people. With purchasing and legal, I look at ways: paying in advance for a period, taking over software or people, a common solution with other customers, or changing to another provider. I inform the head of claims and risk management on the same day.
WHY: The supplier costs only 200,000 a year and so was in no list of important suppliers. Importance is measured by what comes to a standstill, not by the size of the bill.
