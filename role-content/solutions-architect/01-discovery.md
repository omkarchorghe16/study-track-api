# Topic: Discovery

# Lesson

## TEXT Big picture
Discovery is the first part of a solution project: finding out what the customer really needs, who is involved, what cannot be changed, and what is part of the job. It exists because the most expensive mistakes are made here. A wrong line of code costs an hour. A misunderstood need costs months, because a whole solution is built on it. Teams that skip discovery do not save this time; they pay for it later, during acceptance.

## TEXT Level 1: Basics
Think of a tailor. Before cutting the cloth, the tailor asks what the suit is for, takes measurements, looks at the budget, and agrees whether the shirt is included. Only then come the scissors. Nobody would be happy with a perfect suit for the wrong occasion.

Our example runs through this whole role. A chain of 40 garden centres wants customers to order plants online and collect them in a branch. You are the solutions architect.

## TABLE Key terms
| Term | Meaning | In the garden centre project |
| Requirement | Something the solution must do or be | Reserve a plant until the evening |
| Stakeholder | A person or group that is affected or decides | Branch managers, customers, finance |
| Constraint | A limit that is not open for discussion | The till system stays |
| Assumption | Something believed but not proven | Stock figures are right |
| Scope | What is part of the project, and what is not | Collection yes, delivery no |
| Outcome | The change the customer wants to see | More sales on weekdays |

## STEPS Level 2: Working knowledge
A good order for the first two or three weeks:
1. Ask for the outcome: what should be different in a year, and how will it be measured?
2. List the people who use, pay for, run or can stop the solution.
3. Visit the place of work and watch. In a branch you see in an hour what no document says.
4. Collect requirements, and separate needs from ideas for solutions.
5. Write down constraints and assumptions, with a source for each.
6. Draw the border: in, out, and later.
7. Play everything back to the customer in simple words, and have it confirmed.

## DIAGRAM From first talk to agreed scope
Wanted outcome -> Stakeholders : who is affected
Stakeholders -> Requirements : tell their needs
Stakeholders -> Constraints : name the limits
Requirements -> Scope : sorted by value
Constraints -> Scope : narrow it
Scope -> Solution design : agreed basis
Assumptions -> Scope : must be checked

## TEXT Level 3: Advanced
Customers often bring a solution instead of a problem. "We need an app" is a solution. Behind it may be the wish that nobody drives to a branch in vain. An availability display on the website might be enough. Ask what the app should change, and you find the need.

Discovery never ends completely. You learn new things during the build. The aim is not to know everything, but to know the expensive things early: what would change the architecture, the price or the date.

Watch the riskiest assumption. In our example, everything depends on whether the stock figures in the till system are right. A visit to three branches and a count of twenty plants tells you more than ten meetings.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| What does the solution have to do? | Requirements |
| Who has a say, and what do they want? | Stakeholders |
| What can we not change, and what do we only believe? | Constraints |
| What belongs to this project, and what does not? | Scope |

## TEXT Level 4: Architect
Discovery is also the time when trust is created. If you repeat the customer's problem better than they could say it themselves, they will believe your solution later.

It can also show that the project should not take place. Perhaps a change of the process solves the problem, or the benefit is smaller than the cost. Saying this costs a contract today and wins a customer for years.

Choose the depth by the risk. A small extension needs two talks. A new central system for 40 branches needs weeks, including a trial. If the customer has no time for discovery, agree on a short first phase with a result and a decision at its end.

## TEXT A design decision
The customer wants a fixed price for the complete solution, today. Option one: name a price with a large reserve. Option two: refuse. Option three: offer a discovery phase of three weeks at a fixed price; it ends with scope, risks and a reliable range.

You propose option three. A price today would be a guess: too high, and the order is lost; too low, and both sides will fight about every detail. After three weeks the customer has a result that is useful with any supplier. For the tenth project of the same kind, however, option one would be fine, because you know the figures.

## LIST Common mistakes
- Talking only to the person who pays. The branches refuse the system later. Talk to those who will work with it.
- Writing down wishes without asking why. The solution fits the words and not the need. Ask for the purpose.
- Treating assumptions as facts. The surprise comes during acceptance. Mark them and test them.
- Leaving out what is not included. Everybody expects something else. Write a list of what is out.

## LIST Remember
- Ask for the outcome before the function.
- Separate the need from the proposed solution.
- Watch the work, do not only hear about it.
- Test the riskiest assumption first.
- Say clearly what is not included.
- Have it confirmed in simple words.

# Subtopic: Requirements

# Lesson

## TEXT Big picture
A requirement states what a solution must do, or how well it must do it. It is the agreement between those who need something and those who build it. Without written requirements, each person has a picture of their own, and the differences appear at the end, when changes are most expensive. The aim is not a thick document. The aim is that everyone means the same thing, and that it can be tested at the end whether it was achieved.

## TEXT Level 1: Basics
When you order a cake, "something nice for Saturday" is not enough. How many people? Any allergies? At what time? A good baker asks, repeats the order, and writes it down.

There are two kinds. Functional requirements say what happens: "the customer can cancel the order". Non-functional ones say how well: "the page opens within two seconds". The second kind is often forgotten, because it seems obvious to the customer.

Our example is online ordering with collection for 40 garden centres.

## TABLE Key terms
| Term | Meaning | Small example |
| Functional requirement | What the solution does | Reserve a plant |
| Non-functional requirement | How well it does it | Answer within 2 seconds |
| User story | Who wants what, and why | As a customer I want... |
| Acceptance criterion | A condition that can be tested | After 18:00 the reservation ends |
| Elicitation | Finding out requirements actively | Watching in the branch |
| Traceability | The link from goal to test | Goal, story, test |
| MoSCoW | Must, should, could, won't | Collection: must |

## CODE First example
A wish becomes a requirement that can be tested. The line "so that" names the purpose and allows better solutions. The criteria contain times and numbers. The last one describes what happens when something goes wrong, which is missing most often.
```text
Wish:   "Customers should be able to reserve plants."

Story:  As a customer
        I want to reserve a plant in my branch
        so that I do not drive there in vain.

Accepted when:
  - the page shows the stock of the branch, at most 15 minutes old
  - the reservation holds until the branch closes on the next day
  - the customer gets a code by email within 1 minute
  - if the plant is missing in the branch after all, the customer
    is told before driving there
```

## STEPS Level 2: Working knowledge
How to collect and shape requirements:
1. Start with the outcome, for example "20 percent of orders are collected on weekdays".
2. Go through the day of each user from beginning to end. Ask what is annoying today.
3. Watch at the place of work, and look at the forms, lists and yellow notes in use.
4. Write each need as a story with criteria.
5. Ask for the exceptions: what if the plant is damaged, the customer does not come, the network is down?
6. Ask for the numbers: how many orders, when, how quickly, how long is data kept?
7. Sort by value together with the customer. If everything is a must, nothing is.
8. Play it back with an example or a sketch, and have it confirmed.

## DIAGRAM The way of a requirement
Outcome -> User story : needs
User story -> Acceptance criteria : made testable
Acceptance criteria -> Design : shapes
Acceptance criteria -> Test : checks
Design -> Test : is built, then checked
Test -> Outcome : did it help?

## TEXT Level 3: Advanced
Requirements hide in several places. Some are unspoken because they are obvious to experts: "of course an order needs a receipt for the tax office". Some are in the old system, whose odd special case turns out to be a law. Some belong to people whom nobody has asked, such as the staff who unpack the goods. Good questions are "what would make you go back to paper?" and "tell me about the last day when everything went wrong".

Non-functional requirements need a situation. "Fast" on a quiet Tuesday is something else than on the first sunny Saturday in April, when garden centres have their peak. Ask for the worst day of the year.

Requirements contradict each other. Marketing wants to collect as much customer data as possible, data protection as little as possible. Do not decide this silently in the design. Put both on the table, and let the person responsible decide.

Precision has a price too. A description of 300 pages is not read, and it is out of date when it is finished. Describe in detail what is built next, what is risky, and what is expensive to change. The rest can stay rough until its turn comes.

## CODE Production example
An experienced team writes the important criteria as examples that can be run as tests. This is the format Gherkin. It is better than the story alone, because concrete values leave no room for interpretation, the branch manager can read and correct it, and the test shows every day whether it still holds.
```gherkin
Feature: Reservation for collection

  Background:
    Given the branch "Lakeside" closes at 18:00
    And it has 3 pieces of "Lavender 2 l" in stock

  Scenario: Reservation reduces the stock on display
    When a customer reserves 2 pieces on Monday at 10:00
    Then the page shows 1 piece in "Lakeside"
    And the reservation ends on Tuesday at 18:00

  Scenario: Two customers want the last piece
    Given 1 piece is left
    When two customers reserve it at the same moment
    Then exactly one reservation is confirmed
    And the other customer is shown the nearest branch with stock

  Scenario: Staff cannot find the plant
    Given a reservation for 2 pieces
    When the staff report it as "not found"
    Then the customer gets a message within 5 minutes
    And the stock of the branch is marked for checking
```

## TABLE This or that
| Aspect | User story | Specification document | Prototype | Examples as tests |
| Good at | Purpose and talk | Completeness, contracts | Finding wrong ideas early | Exact rules |
| Weak at | Details, quality goals | Being read and kept true | Hidden rules, load | Overview |
| Effort | Low | High | Medium | Medium |
| Choose when | Team and customer talk daily | Law or contract demands it | Nobody can imagine it yet | Rules are tricky or costly |

## TEXT Level 4: Architect
Out of a hundred requirements, perhaps ten shape the architecture. They are the ones that are hard to add later: working without a network, many branches, strict availability, personal data, connection to old systems. Find these ten first. The other ninety matter for the customer, but not for the structure.

Requirements are also a commercial matter. In a tender, you answer to a list that others wrote. Look for what is contradictory or has an unusually high price, and ask before the deadline. "24/7 support" in one line may cost more than all functions together.

Keep the thread from the outcome to the test. When the budget shrinks, you can then say what can be left out without losing the purpose. And when a new wish comes, you can ask which outcome it serves.

Finally, a requirement is a hypothesis: "if customers can reserve, they will come on weekdays". Plan how you will measure it after the start, and be ready to change the solution if it is not true.

## DIAGRAM Requirements in the whole project
Branch staff -> Requirements list : daily work
Finance -> Requirements list : tax, reports
Data protection -> Requirements list : limits
Requirements list -> Ten key points : shape structure
Requirements list -> Backlog : ordered by value
Ten key points -> Architecture : decide
Backlog -> Releases : step by step
Releases -> Measured outcome : did it help?
Measured outcome -> Requirements list : new insight

## TEXT A design decision
Branches demand that the solution must work without the internet, since the line at two locations fails now and then. Option one: a complete offline mode with a local database. Option two: no offline mode, and paper in an emergency. Option three: the list of today's collections is stored on the device, and hand-overs are sent later.

You ask how often it happens and what is really needed then: about once a month for an hour, and staff only need to hand over orders. Option three covers this at a small part of the cost of a full offline mode. New reservations are not possible in that hour. If branches were offline for days, for example at markets, option one would be justified.

## LIST Common mistakes
- Writing the solution as a requirement: "a red button at the top". Better ideas are excluded. Ask for the purpose.
- Words such as "user-friendly" or "fast". They cannot be tested. Add a situation and a number.
- Only the normal case. The exceptions appear in the first week after the start. Ask "what if not?".
- Everything is a must. Priorities are then set by chance at the end. Force an order.
- Copying the old system completely. Nobody uses half of it. Look at what is really used.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Functional or non-functional? | What against how well, two examples |
| Working | Turn a vague wish into a requirement | Purpose, criteria, numbers, exceptions |
| Advanced | Which requirements shape the architecture? | Hard to add later, high risk, examples |
| Architect | The customer changes priorities all the time | Outcome, order, cost of change, small steps |

## LIST Remember
- A requirement must be testable.
- Always ask for the purpose.
- Watch the work and look for unspoken rules.
- Ask for the worst day, not the average one.
- Exceptions belong in the first talk.
- About ten requirements shape the architecture.
- Measure afterwards whether it helped.

# Questions

## THEORY EASY
What is the difference between a need and a solution when you collect requirements? Give an example.
ANSWER: A need describes what somebody wants to achieve, for example "customers should not drive to the branch in vain". A solution describes one way to do it, for example "we need an app". If you write down only the solution, better or cheaper ways are excluded. So I ask what the proposed solution should change, and write down the need.
WHY: Customers name solutions with good intentions. The idea should not be thrown away: it stays on the list as one of the options.

## MULTIPLE_CHOICE EASY
Which requirement can be tested as it is written?
OPTIONS:
(*) The customer gets the collection code within 1 minute after the reservation
( ) The system must be modern and user-friendly
( ) Orders should be processed as fast as possible
( ) The solution must be able to grow with the company
ANSWER: It names an event, a result and a limit. Two people who measure it come to the same answer.
WHY: The other sentences describe wishes. They become requirements when a situation and a number are added, such as "a new employee completes a hand-over without help after 10 minutes of practice".

## THEORY MEDIUM
Which requirements shape the architecture, and how do you recognise them?
ANSWER: They are the ones that are hard or expensive to add later. Typical are goals for availability and response time at the peak, working without a network, several clients or countries, personal data, connections to existing systems, and very large amounts of data. I recognise them with one question: if we learned this only after a year, would we have to change the structure? Such requirements are clarified and tested first.
WHY: The number of functions says little about the architecture. Fifty more forms do not change it; a single "must also work offline" does.

## THEORY MEDIUM
What is the MoSCoW method, and where are its limits?
ANSWER: Requirements are sorted into must, should, could and won't this time. It gives a common language for priorities, and the last group makes clear what is deliberately left out. Its limits: without a rule almost everything becomes a must. So I define "must" strictly, namely that a start without it makes no sense, and limit its share of the effort. Within a group I still need an order.
WHY: The question "what do we do on the first day if this is missing?" quickly shows whether something is a must. Often there is a workaround for some weeks.

## SCENARIO MEDIUM
The customer hands you a list of 180 requirements and wants all of them at the first start. How do you proceed?
ANSWER: I do not discuss single entries first, but the outcome: what must have changed after the start so that the project is a success? Then we go through one or two important processes from beginning to end and mark what they need. This usually gives a small first version. For the rest, I show the price of waiting for everything: a later start, more risk, no feedback. We put the remaining entries in order of value, and I agree on dates for looking again. Unclear or contradictory entries go back with a question.
WHY: A plain "that is too much" sounds like a lack of will. A process that works completely convinces more than 180 half-finished functions.

## SCENARIO HARD
Shortly before the start, a branch manager says: "The system is useless, because we split plant deliveries among branches by phone every morning." Nobody had mentioned this. What do you do?
ANSWER: First I let them show me the process: how often, how many plants, what happens to the stock figures? Then I judge the effect: if the reserved plants have moved to another branch, the main promise to customers is broken. For the start, I look for a simple rule, for example that reserved plants are not moved, or that a transfer is entered in a short form. The complete solution goes on the list with its value. I also ask in other branches for further unspoken processes, and look at why it was missed: probably we asked only head office and did not watch in the morning.
WHY: Such processes are not mentioned because they are normal for everyone involved. A visit at different times of day finds them; a questionnaire does not.

## THEORY HARD
How do you find out non-functional requirements from customers who are not technical?
ANSWER: I ask about situations and consequences and not about figures. "What happens if the page is down on the first sunny Saturday in April?" leads to availability. "How long does a customer wait at the counter before they get annoyed?" leads to response time. "What if somebody sees another customer's order?" leads to data protection. "Who corrects a wrong entry?" leads to operation. From the answers I derive proposals with numbers and prices, such as "99.5 or 99.9 percent, the difference costs about this much", and let the customer choose.
WHY: If you ask "which availability do you need?", you get "100 percent" or a shrug. The number is your job, the consequence is the customer's knowledge.

## SCENARIO HARD
In a tender, the document demands "full integration with all existing systems". The deadline for questions is in two days. What do you do?
ANSWER: The sentence cannot be priced. I ask precise questions before the deadline: which systems, which data, in which direction, how often, and is there documentation and a contact person? If no answer comes, I write my assumption into the offer, for example "three systems named in annex B, through existing interfaces", and give a price for each further one. I mark this point internally as the largest risk, and we decide whether to take part at all.
WHY: Hoping for goodwill later is dangerous, since the sentence is part of the contract. Clear assumptions protect both sides and look more professional than a price without a comment.

# Subtopic: Stakeholders

# Lesson

## TEXT Big picture
Stakeholders are all the people and groups who are affected by a solution, pay for it, run it, or can stop it. A solution can be technically right and still fail, because an important group was not heard or felt passed over. In the past, projects talked with the client and presented the result to everyone else at the end. Knowing the stakeholders early gives you two things: the knowledge that is spread over many heads, and the support you will need when it becomes difficult.

## TEXT Level 1: Basics
If you plan a wedding only with the couple, you may forget the grandmother in a wheelchair, the vegetarian friends, and the landlord who allows music only until ten. Each knows something that changes the plan. And if the landlord is asked last, the party may be off.

In a project it is the same. Ask who comes, who pays, who helps, and who can say no.

Our example is online ordering with collection for 40 garden centres.

## TABLE Key terms
| Term | Meaning | Small example |
| Sponsor | Gives money and support, decides in conflicts | Head of sales |
| User | Works with the solution | Staff at the counter |
| Subject expert | Knows the rules of the business | Head of the warehouse |
| Gatekeeper | Can stop the project | Data protection officer |
| Influence and interest | How much power, how much concern | Works council: high, high |
| RACI | Who does, answers for, is asked, is told | Table per decision |
| Champion | Supports the idea among colleagues | A respected branch manager |

## CODE First example
A list of stakeholders on one page. The column "worry" is the most valuable one, because people rarely say it in a meeting. The last column turns the list into a plan.
```text
Who                  Influence  Worry                          What we do
-------------------  ---------  -----------------------------  ------------------------
Head of sales        high       No result before spring        Report every 2 weeks
40 branch managers   high       More work, no more staff       3 pilots, monthly call
Counter staff        medium     Angry customers at the desk    Try it with them early
Head office IT       high       Another system to run          Join design from the start
Data protection      high       Customer data everywhere       Review before the build
Works council        high       Staff are watched and timed    Show reports, agree rules
```

## STEPS Level 2: Working knowledge
How to work with stakeholders during discovery:
1. Collect names with one question to everyone: "Who else should I talk to?" Stop when no new names come.
2. Ask what each wants to gain and what they fear to lose.
3. Estimate influence and attitude: supports, waits, resists.
4. Find out who decides about money, scope, technology and acceptance. It is often not the same person.
5. Agree on the way: who is asked, who decides, by when.
6. Plan for each group how often and how you talk to them.
7. Look at the list again every month. People change, and so do attitudes.

## DIAGRAM Groups around the solution
Sponsor -> Solutions architect : goal and money
Solutions architect -> Branch managers : asks and shows
Counter staff -> Branch managers : daily experience
Branch managers -> Solutions architect : needs, limits
Head office IT -> Solutions architect : operation rules
Data protection -> Solutions architect : conditions
Solutions architect -> Sponsor : options to decide

## TEXT Level 3: Advanced
The official chart shows who reports to whom. It does not show whom people listen to. In our example, an experienced branch manager without a special title may win or lose the other 39. Ask people whose judgement they trust, and win this person early.

Resistance has reasons, and each needs a different answer. Somebody who does not understand needs an explanation. Somebody who fears more work needs relief. Somebody who loses influence needs a new role or at least an honest talk. Somebody who had bad experiences with the last project needs to see small promises kept.

Beware of the representative. Head office says "the branches want this", and the branches know nothing about it. Check such statements with two or three of the people concerned.

The hidden stakeholders are often outside the company: the supplier of the till system who must open an interface, the payment provider, the tax office, the customers themselves. The supplier of the till system has its own plan and perhaps no interest in helping. Contact it in the first week, because its answer can take months.

## CODE Production example
For the important decisions, an experienced architect writes down who has which part. It is better than the list alone, because it answers the question "who decides?" before the conflict. There is exactly one A per row; two would mean that nobody decides.
```text
A = decides and answers for it    R = does the work
C = is asked before               I = is told afterwards

Decision                       Sponsor  Branches  IT  Privacy  Architect
-----------------------------  -------  --------  --  -------  ---------
Scope of the first release        A        C      C      I        R
Connection to the till system     I        I      A      C        R
Which customer data is stored     I        I      C      A        R
Date for each branch              A        C      R      I        C
Acceptance of the collection      C        A      I      I        R

Conflicts: the sponsor decides within 5 working days.
```

## TABLE This or that
| Aspect | Interview | Workshop | Watching at work | Survey |
| Good at | Worries, trust | Common view, conflicts | Real processes | Many answers |
| Weak at | Takes time per person | Quiet people, rank | Rare events | Asking further |
| Number of people | 1 to 2 | 5 to 12 | 1 to 3 | Hundreds |
| Choose when | At the start, sensitive topics | Views must meet | Users do daily work | You know what to ask |

## TEXT Level 4: Architect
A solutions architect often stands between two sides: the customer and one's own company, which has to deliver. Be honest with both. Telling the customer "yes" and the team "somehow" destroys trust on both sides at the first delay.

In large organisations, the project competes with others for the same people. The head of IT may like your solution and still have nobody available before autumn. So ask not only "do you agree?" but also "who will do it, and when?".

Decisions need the right level. If the works council must agree by law, a friendly talk is not enough; you need a formal agreement, and this takes time. Put such steps into the plan like technical work.

Think of the time after the project. Who owns the solution in three years, pays for updates, and decides on changes? If nobody can answer this during discovery, the solution will be an orphan. Naming an owner is a result as important as the architecture.

## DIAGRAM Decisions and support over time
Sponsor -> Steering group : leads
Head office IT -> Steering group : takes part
Branch speaker -> Steering group : takes part
Steering group -> Project team : decides open points
Works council -> Steering group : formal agreement
Till supplier -> Project team : opens interface
Project team -> Three pilot branches : first use
Three pilot branches -> Branch speaker : report
Project team -> Product owner later : hand-over

## TEXT A design decision
Of 40 branch managers, 10 are against the project. Option one: the sponsor orders it. Option two: wait until all agree. Option three: start with three volunteers and one critic, and let them report to the others.

You propose option three. An order would bring obedience and quiet resistance, such as reservations that nobody prepares. Waiting for all would mean never. If the critic says after six weeks "it saves me phone calls", this is worth more than any presentation. And if the criticism is right, only four branches are affected. If a law set a date for all, option one with good support would be necessary.

## LIST Common mistakes
- Contacting data protection or the works council at the end. The start is postponed by months. Bring them in at the design.
- Listening only to the loudest. Others have the more important worries. Ask each group separately.
- Taking resistance as stupidity. You lose the information in it. Ask what experience is behind it.
- No clear decision maker. Decisions are made and undone again. Write down who decides.
- Involving people without telling them the result. They feel used. Report back, also when the answer is no.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Who are the stakeholders of a project? | Users, payers, operators, gatekeepers, outsiders |
| Working | How do you prepare the first talks? | Goals, worries, who else, who decides |
| Advanced | An influential person is against it | Reason, one-to-one talk, benefit, small proof |
| Architect | The sponsor leaves the company midway | Written goals, wide support, new sponsor quickly |

## LIST Remember
- Ask everyone who else should be asked.
- Look for the worry behind the opinion.
- Know who decides what before you need it.
- Win the people whom others listen to.
- Contact outside suppliers in the first week.
- Agreement without available people is worth little.
- Name the owner for the time after the project.

# Questions

## THEORY EASY
What is the difference between a sponsor and a user in a project?
ANSWER: The sponsor wants the outcome, provides the money and decides in conflicts, for example the head of sales. The user works with the solution every day, for example the staff at the counter. They have different views of success: the sponsor looks at sales, the user at whether the work becomes easier. Both must be heard, because without the sponsor there is no project, and without the users it has no effect.
WHY: If only the sponsor is asked, a solution arises that looks good in reports and is avoided in daily work.

## THEORY MEDIUM
How do you use the grid of influence and interest, and what is its weakness?
ANSWER: I place each group by how much power it has and how strongly it is concerned. High in both: work closely with them. Much power, little interest: keep them satisfied with short, clear information. Little power, much interest: inform them regularly, and use their knowledge. Low in both: little effort. The weakness is that it is a snapshot and an estimate. Interest can rise suddenly, for example when a group learns that its work will change.
WHY: The grid should be kept confidential. A list on which people read "little influence" about themselves causes damage. It must also not lead to users with little power being ignored.

## MULTIPLE_CHOICE MEDIUM
In a RACI table, one decision has two people marked "A" (accountable). Why is this a problem?
OPTIONS:
( ) The table may contain each letter only once in total
( ) Accountable people have to do the work themselves
( ) The architect must always be the accountable person
(*) In a conflict it is not clear who decides
ANSWER: "A" stands for the one person who answers for the result and has the last word. With two, each can wait for the other, or both decide differently.
WHY: Several people may do the work (R) or be asked (C). If two departments must really agree, the way out should be written down: who decides when they do not?

## SCENARIO MEDIUM
Head office tells you: "You do not need to speak to the branches; we know what they need." How do you react?
ANSWER: I take the knowledge of head office seriously and use it as a start. Then I explain what I need in addition: I want to see how orders are prepared at the counter, because the solution must fit there, and mistakes at this point become expensive. I propose a small effort, half a day each in two branches, together with somebody from head office. The findings are presented jointly. If the answer is still no, I record it as a risk and plan an early test with branch staff.
WHY: Behind the sentence may be a worry, for example that expectations are raised. An open question about it often helps more than insisting.

## SCENARIO HARD
The head of IT was not involved in choosing your company, and blocks every meeting. The sponsor says: "Just go on without IT." What do you do?
ANSWER: I do not go on without IT, since they will run the solution and hold the keys to the till system. I ask for a personal talk and begin with their view: what went wrong in earlier projects, what do they need so that they can run it well, how much time do they have? I acknowledge that they should have been asked earlier. Then I offer real influence, for example on operation, security and interfaces. I tell the sponsor openly what going on without IT would cost, and ask them to clear up the role of IT with the management. If there is still no movement, the point goes to the steering group with its effect on the date.
WHY: Going around somebody works until the first day of operation. Mostly it is not about technology but about being passed over.

## THEORY HARD
How do you recognise that stakeholders agree only on the surface, and how do you deal with it?
ANSWER: Signs are quick approval without questions, general words such as "sounds good", absent people who send deputies, and agreed tasks that are not done. I test agreement with concrete questions: "What will you change in your team on Monday?", "Whom will you give us, and from when?", "What could still stop it?". In a private talk I ask for the worry. A decision that costs something, such as a date or a person, shows real agreement.
WHY: It is better to hear the objection in week two than in the acceptance test. So I thank people for objections in front of others; whoever is criticised for one will not make a second.

## SCENARIO HARD
Two months before the start, the sponsor leaves the company. The successor asks why the project is needed at all. How do you act?
ANSWER: I see this as a new discovery in small form and not as an attack. I ask for an early meeting and first want to know their goals. Then I show on one or two pages: the desired outcome, what has been reached, what is still open, what stopping, going on or a smaller start would cost. I let a branch manager speak who has seen the pilot, because users convince more than I do. I look for the point where the project serves the new goals, and am open to changing the scope. Until the decision, I keep the most important people in the team and avoid new large commitments.
WHY: Projects that hang on a single person are fragile. A written outcome and support in several departments are the best protection, and must be built up before.

## THEORY MEDIUM
Which stakeholders are most often forgotten in solution projects?
ANSWER: Often forgotten are the people who run the system at night, support staff who answer complaints, those who enter or correct data, trainers, and the purchasing and legal departments with their deadlines. Outside the company, it is suppliers of neighbouring systems, authorities and the customers of the customer. After the project, it is the future owner of the solution. A simple check is to follow one order from beginning to end and note everyone who touches it or its data.
WHY: They are forgotten because they are not in the first meetings. Suppliers in particular have long lead times: an interface that must be ordered can decide the date of the whole project.

# Subtopic: Constraints

# Lesson

## TEXT Big picture
A constraint is a limit that the solution must respect and that the project cannot change: a law, a budget, a date, an existing system. An assumption is something that you take as true without proof. Both decide which solutions are possible at all. Teams that do not write them down design solutions that must be thrown away later, or build on something that is not true. Known limits, in contrast, make design easier, because they shorten the list of options.

## TEXT Level 1: Basics
You want to put a wardrobe in a room. The height of the ceiling is a constraint; you cannot choose it. That the wardrobe fits through the stairwell is an assumption, until you have measured. Many people have bought the wardrobe first.

So measure what is fixed, and check what you only believe, before you order.

Our example is online ordering with collection for 40 garden centres.

## TABLE Key terms
| Term | Meaning | Small example |
| Constraint | A fixed limit | The start must be before 1 March |
| Assumption | Believed, not proven | Stock figures are 95% right |
| Dependency | Something others must deliver | Interface of the till supplier |
| Risk | Something that may happen and would hurt | The supplier delivers late |
| Issue | Something that has already happened | The test access is missing |
| RAID log | List of risks, assumptions, issues, dependencies | One page, looked at weekly |

## CODE First example
A constraint with source and effect. The source shows whether it is really fixed. The effect shows why it matters for the design. The last line is the most useful question: who could change it after all?
```text
Constraint:   The till system stays until at least 2029.
Source:       Contract, section 4; confirmed by finance on 12 May
Effect:       We need its interface. It delivers stock only
              every 15 minutes.
So we cannot: promise stock to the second.
Can change:   Only the finance director, with a cancellation fee.
```

## STEPS Level 2: Working knowledge
How to deal with constraints and assumptions:
1. Ask in several directions: law, money, time, people, existing technology, contracts, company rules.
2. Write down the source of each. "Somebody said so" is not a source.
3. Test each one: is it a law, a contract, a decision, or a habit?
4. Note what it means for the design.
5. Write assumptions separately, and rate them: what happens if it is wrong, and how sure are we?
6. Test the dangerous and uncertain ones first, with the smallest possible effort.
7. Go through the list every week. Delete what is settled.

## DIAGRAM What happens to a statement
Statement -> Source checked : who says so?
Source checked -> Constraint : law, contract, decision
Source checked -> Habit : can be discussed
Source checked -> Assumption : no proof
Constraint -> Design : limits the options
Assumption -> Test : if wrong, it hurts
Test -> Design : fact now

## TEXT Level 3: Advanced
Many constraints are habits in disguise. "We have to use this database" may be a company rule with exceptions, a wish of one person, or a licence that has already been paid for. Ask kindly: "What would happen if we did not?" Real limits have a clear answer. Habits lead to thinking.

Constraints work together. Each may be bearable by itself: start on 1 March, only two developers, an interface that comes on 1 February. Together they are impossible. So lay them beside each other, preferably on a timeline, and say early when something does not fit. If date, budget and scope are all fixed, then only quality is left to give way, and it does so silently.

The most dangerous assumptions are the ones nobody names. In our example nobody said that the stock figures are right; everybody just took it for granted. A useful exercise is to imagine that the project has failed after a year, and to ask everybody for the reasons. This is called a pre-mortem, and it brings hidden assumptions to light.

An assumption needs a date by which it is checked. Without it, it silently turns into a fact.

## CODE Production example
The list of an experienced architect, ordered by danger. It is better than a mere collection, because each entry says what happens if it is wrong, how it is tested, by whom and until when. The first line would have stopped the project if it had been discovered at the end.
```text
ID  Assumption                       If wrong                    Test                      Who, until    State
--  -------------------------------  --------------------------  ------------------------  ------------  --------
A1  Stock figures are at least       Customers drive in vain:    Count 20 plants each in   Architect,    WRONG:
    95% right                        no benefit at all           5 branches                16 May        81% right
A2  The till interface can be        15 minutes become hours;    Load test with the        Till supplier  open
    asked every 15 minutes           reservations fail           supplier's test system    30 May
A3  Staff have 5 minutes per         Orders are not ready        Prepare 30 orders in      Branch        open
    order in the morning                                         one branch                manager, 6 Jun
A4  Customers accept paying in       Fewer orders                Ask 100 customers         Sales,        open
    the branch                                                                             13 Jun

Decision after A1: the page shows "few left" instead of a number,
and plants with a stock under 3 cannot be reserved.
```

## TABLE This or that
| Aspect | Constraint | Assumption | Risk | Requirement |
| Is | Fixed limit | Unproven belief | Possible event | Wanted property |
| Who sets it | Outside of the project | We ourselves | Nobody | The customer |
| What to do | Respect, ask for the source | Test | Prevent or prepare | Fulfil and test |
| Example | Data stays in the EU | Stock is right | Supplier is late | Reserve a plant |

## TEXT Level 4: Architect
Constraints have a price, and somebody should know it. If the rule "only our own data centre" makes the solution twice as expensive, the person who made the rule should see this figure. Perhaps it still makes sense, perhaps it was made for another time. Your job is not to break rules, but to make their cost visible.

Constraints change during a project. A law comes into force, a supplier is sold, the budget is cut. Keep the places where this is likely behind a clear interface. For the till system in our example, this means: only one part of the solution knows its format. In 2029, only this part changes.

Organisation is a constraint too, often the hardest one. If no team can run Kubernetes, a solution that needs it is wrong, however elegant it is. If each release must be requested four weeks ahead, daily releases are a wish and not a plan.

In an offer, constraints and assumptions are part of the contract. "We assume a test system by 1 June" protects both sides: the customer knows what to do, and you can show why a date moves.

## DIAGRAM Limits around the solution
Laws -> Solution : tax, data protection
Budget and date -> Solution : before spring
Till system -> Adapter : fixed until 2029
Adapter -> Solution : own clear format
Skills of the IT team -> Solution : must run it
Company rules -> Exception request : cost shown
Exception request -> Solution : if granted

## TEXT A design decision
The test shows that only 81 percent of the stock figures are right. Option one: go on as planned. Option two: count everything first, which takes months. Option three: change the promise. The page shows "few left", scarce plants cannot be reserved, and staff confirm each order within an hour.

You recommend option three. Option one would send customers on useless trips, which is exactly what the project is meant to prevent. Option two would miss the spring. With the confirmation, the customer drives only when the plant has been found, and each "not found" also corrects the stock. The branches have some additional work. If the figures had been 98 percent right, the confirmation would not have been worth it.

## LIST Common mistakes
- Accepting each limit without a source. Good solutions are excluded for no reason. Ask who decided it and why.
- Keeping assumptions in your head. Others build on something else. Write them down with a date.
- Testing the easy assumptions first. The dangerous one is discovered last. Sort by harm and uncertainty.
- Date, budget and scope all fixed. Quality suffers without anyone deciding it. Agree on what may give way.
- A list that nobody opens. It gives false security. Ten entries, once a week, are enough.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Constraint or requirement? | Fixed from outside against wanted, example |
| Working | How do you deal with assumptions? | Write down, rate, test early, date |
| Advanced | A constraint makes the solution impossible | Source, combination, price, options, decision |
| Architect | The company rule doubles the cost | Purpose of the rule, figures, alternative, exception |

## LIST Remember
- Every constraint needs a source.
- Ask what would happen if it were ignored.
- Assumptions need a test and a date.
- Look first at what would stop the project.
- Look at limits together, not one by one.
- Show what a rule costs.
- Skills and organisation are constraints too.

# Questions

## THEORY EASY
What is the difference between a constraint, an assumption and a risk?
ANSWER: A constraint is a fixed limit, for example "the start must be before 1 March". An assumption is something we take as true without proof, for example "the stock figures are right". A risk is an event that may happen and would hurt, for example "the supplier delivers late". Constraints are respected, assumptions are tested, and risks are prevented or prepared for.
WHY: They are connected: each untested assumption contains the risk that it is wrong. That is why they are often kept in one common list.

## MULTIPLE_CHOICE EASY
Someone says: "We have to use Oracle." What is your best first question?
OPTIONS:
( ) Which version of Oracle?
( ) Would PostgreSQL not be cheaper?
(*) Where does this rule come from, and what would happen if we did not?
( ) Who will pay for the licences?
ANSWER: The question shows whether it is a contract, a company rule with exceptions, or a habit. Only then do you know whether it is a real limit.
WHY: The other questions already accept or attack the statement before its reason is known. A counterproposal at this point easily turns into a matter of principle.

## THEORY MEDIUM
What is a pre-mortem, and why does it bring up things that a normal risk list misses?
ANSWER: The team imagines that the project has failed after a year, and each person writes down for some minutes why it happened. Then the reasons are collected and sorted. Because the failure is assumed, it is no longer impolite to express doubts; it is the task. In a normal round, people often name only general risks or stay silent so as not to appear negative.
WHY: Everyone writes alone first. Otherwise the first speaker sets the direction. The result needs actions with names, or it stays an interesting afternoon.

## THEORY MEDIUM
How do you decide which assumption to test first?
ANSWER: I ask two questions about each: how much harm is done if it is wrong, and how unsure are we? Those with great harm and great uncertainty come first. Among these I start with what can be tested cheaply. In a project for online reservations, this would be the accuracy of the stock figures: if they are wrong, the benefit is gone, and an afternoon of counting gives an answer.
WHY: Teams like to test what interests them technically, such as the speed of a new database. The dangerous assumptions are often about people, data and processes.

## SCENARIO MEDIUM
The start date, the budget and the scope of a project are all fixed. After two weeks of discovery you see that they do not fit together. What do you do?
ANSWER: I check the calculation with a second person and then report it at once, not in the final meeting. I show the gap with simple figures and offer two or three ways: a smaller first release at the fixed date, a later date for everything, or more money for a part that can really be done in parallel. For each I name the effect on the desired outcome. I ask which of the three is least fixed, and let the sponsor decide in writing.
WHY: If nobody decides, quality gives way: fewer tests, more shortcuts, tired people. This decision should not be made silently by the team.

## SCENARIO HARD
Company policy forbids cloud services outside the own data centre. A cloud solution would cost half as much and be ready six months earlier. How do you proceed?
ANSWER: I ask for the purpose of the policy: data protection, control, bad experience, existing investments? Then I check whether the purpose can also be reached in the cloud, for example with a region in the own country, own keys and clear contracts. I put both options side by side with cost, time and risk, and also name the disadvantages of the cloud. If the comparison is convincing, I ask the owner of the policy for a limited exception, with conditions and a date for review. Until then I design in such a way that both remain possible, for example with containers and a standard database. If the answer is no, I follow the policy, and the sponsor knows its price.
WHY: Breaking the rule quietly would end the project at the first review. Following it without a word would withhold an important fact from the customer.

## THEORY HARD
Why are people and organisation constraints on an architecture? Give examples.
ANSWER: A solution must be built, run and paid for by the people who are there. If the IT department has two people without night duty, a system of 20 services with round-the-clock availability does not fit. If only one supplier may change the till system and needs three months for it, the solution must need few such changes. If departments do not talk to each other, a process that crosses them needs a clear hand-over. So I ask early: who runs it, which skills are there, how are decisions and releases made?
WHY: Skills can be built up, but this takes time and money and belongs in the plan. "They will learn it" is an untested assumption.

## SCENARIO HARD
Your solution depends on an interface of another supplier. It was promised for 1 June, and you have your doubts. The customer's start is on 1 September. How do you protect the project?
ANSWER: I agree on the exact format with the supplier now, in writing with examples, so that both can work at the same time. We build against a stand-in that behaves like the interface, including errors and delays. In between there are small dates: a first test access in April and one real record in May. Then I see the delay early and not on 1 June. In parallel I prepare a second way, for example a daily file, and set the date by which we switch to it. The customer owns the contract with the supplier, so I tell them clearly what depends on it and ask them to press for it.
WHY: Hope is not a plan, but blame does not help either. A dependency becomes manageable through early partial deliveries and a fallback with a decision date.

# Subtopic: Scope

# Lesson

## TEXT Big picture
Scope says what belongs to a project and what does not. It is the border around the work, and with it around cost and time. Without it, a project grows quietly: here a small wish, there a report, and after a year nothing is finished. This growth is called scope creep. A clear scope is not there to refuse wishes. It makes sure that every change is decided on purpose, with its price, and that something useful is finished early.

## TEXT Level 1: Basics
You ask a builder to renovate the bathroom. Does this include the hall, where the pipes run? The removal of the old tub? If nobody asks, both sides have a different picture, and there is a quarrel at the end. A short list of what is included and what is not avoids it.

A good builder also says: "We can do the hall, but then it takes a week longer."

Our example is online ordering with collection for 40 garden centres.

## TABLE Key terms
| Term | Meaning | Small example |
| In scope | Part of the project | Reserve and collect |
| Out of scope | Deliberately not part of it | Home delivery |
| Scope creep | Quiet growth without a decision | "Just one more report" |
| Minimum viable product | The smallest version that brings a benefit and teaches us something | 3 branches, 200 plants |
| Release | A finished step that is used | Release 1 in March |
| Change request | A wish with its effect, to be decided | Add gift cards |
| Definition of done | When something counts as finished | In use in 3 branches |

## CODE First example
The scope on half a page. The second list is the more important one, because it corrects false expectations. The third keeps good ideas without promising them.
```text
Release 1: collect in the branch, start on 1 March

In:       - search plants, see the stock of a branch
          - reserve, get a code, cancel
          - list for staff, hand-over with the code
          - 3 pilot branches, about 200 kinds of plants

Not in:   - payment online (customers pay in the branch)
          - home delivery
          - changes to the till system

Perhaps later:
          - all 40 branches
          - reminder by text message
          - gift cards
```

## STEPS Level 2: Working knowledge
How to find and keep a scope:
1. Begin with the outcome. What does not serve it is out for now.
2. Go through one complete process from beginning to end, and make it as thin as possible.
3. Write down what is out, and say it aloud.
4. Name the borders to other systems: what do we deliver, what do others deliver?
5. Say when it is finished, in a way that can be checked.
6. Have the sponsor confirm it.
7. For each later wish: note it, estimate the effect, let the owner decide. In, instead of something else, later, or no.
8. Report regularly what has changed and why.

## DIAGRAM The way of a new wish
New wish -> Short note : purpose and value
Short note -> Effect : cost, date, risk
Effect -> Owner decides : with options
Owner decides -> In now : something else goes out
Owner decides -> Later : goes on the list
Owner decides -> No : with a reason
In now -> New plan : is told to all

## TEXT Level 3: Advanced
Cut thin slices through all layers, not layers. "First the database, then the interfaces, then the pages" gives nothing usable for months. "Reserve one plant in one branch, from the page to the hand-over" shows after some weeks whether the idea works. Such a thin complete path is also called a walking skeleton.

Several knobs make a scope smaller without destroying the purpose. Fewer branches. Fewer products. Fewer exceptions, handled by hand at first. Less automation: an employee sends the message until the volume justifies the program. Lower quality where nobody notices, but never in safety or data protection.

Growth often comes in unnoticed: through details. "Search" may mean a simple list or a search with misspellings, filters and suggestions. The word in the scope is the same, the effort differs by a factor of ten. So write one or two sentences or an example for each entry.

The team itself makes the scope grow too, by building for cases that nobody has asked for. "We may need this one day" is a wish like any other, and needs the same decision.

## CODE Production example
A change request as an experienced architect prepares it. It is better than a "yes, we can do that", because the customer sees the price and the alternatives and can decide in five minutes. The team does not have to be the one who refuses.
```text
Change request 7: pay online when reserving

Asked by:    Head of sales, 3 February
Purpose:     Fewer reservations that are not collected (now 22%)

Effect if added to release 1:
  Work        about 6 to 8 weeks (payment, refunds, tax, tests)
  Date        1 March is no longer possible; about 1 May
  New risk    refunds when a plant is not found (stock is 81% right)

Options:
  A  Add it now, start in May
  B  Start on 1 March without it, add it in release 2 in June
  C  Reach the purpose differently: reminder on the day of
     collection, and reservations end after one day.
     Work: 3 days. The start stays on 1 March.

We recommend C now, and to decide on B with the figures from March.
Decision by:  Sponsor, 7 February
```

## TABLE This or that
| Aspect | Fixed scope | Fixed time and team | Fixed price per phase |
| What may change | Time and cost | The content | The next phase |
| Good for | Known, repeated work | Products that learn | New projects with a customer |
| Danger | Fights about each word | No clear end | Phases without a benefit |
| Needs | Exact description | An owner with priorities | Clear results per phase |
| Choose when | Little is uncertain | The way is unclear | Trust is still growing |

## TEXT Level 4: Architect
The architecture must see further than the scope, but must not build further. You know that home delivery may come. So you do not name the main thing "collection" but "order with a way of hand-over", because this costs nothing today. You do not build route planning. The question is: what would be very expensive to change later? Leave a door open there, and only there.

Scope is also a tool against risk. Put the uncertain things into the first release: the connection to the till system, the behaviour of the staff. If it fails, it should fail early and small. Many projects do the opposite, starting with what is easy and showing nice pages for months.

Look at the edges between projects. If yours says "the till supplier delivers the stock" and theirs says "the project fetches the stock", there is a gap that shows on the day of the first joint test. Compare the scopes of neighbours sentence by sentence.

And talk about the end. A project without a clear end becomes permanent operation without a budget. Say when it is handed over, to whom, and what is then still paid for.

## DIAGRAM Slices with growing value
Riskiest questions -> Skeleton : 1 plant, 1 branch
Skeleton -> Release 1 : 3 branches, 200 plants
Release 1 -> Measured results : 6 weeks of use
Measured results -> Release 2 : 40 branches, payment
Measured results -> Stop or change : no benefit
Release 2 -> Release 3 : perhaps delivery
Release 2 -> Hand-over : owner takes over

## TEXT A design decision
What should be in the first release? Option one: all 40 branches with simple functions. Option two: three branches with the complete process. Option three: a page that shows only the stock, for all branches.

You recommend option two. The largest uncertainty lies in the branch: does the staff find the plant in time, and are the figures right? With three branches, you can be there and help. Option one would show the same problems 40 times at once. Option three is quick but teaches nothing about collection, and it would make the wrong stock figures public. If the stock figures were reliable and the customers' main question were only "do you have it?", option three would be an excellent first step.

## LIST Common mistakes
- Only a list of what is in. Everyone thinks their wish is meant. Also write what is out.
- Saying yes to small wishes without a word. Twenty small ones are a large one. Note each and show the sum.
- Layers instead of slices. Nothing can be used for a long time. Cut through all layers.
- "Minimum" without "viable". The first version helps nobody, and the trust is gone. One process must work completely.
- Building for all possible futures. The first release is late. Leave doors open, do not build rooms.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is scope creep? | Quiet growth, example, remedy through decisions |
| Working | Define a first release | Outcome, thin complete process, risks, what is out |
| Advanced | The customer wants more at the same price | Purpose, effect, options, exchange |
| Architect | How far do you design ahead? | Expensive to change, open doors, nothing built |

## LIST Remember
- The list of what is not included is the most important one.
- Cut thin slices through the complete process.
- Put the uncertain things first.
- Every wish gets an answer and a price.
- Look for a cheaper way to the same purpose.
- Think ahead, but do not build ahead.
- Agree on when it is finished and who takes over.

# Questions

## THEORY EASY
What is scope creep, and how does it arise?
ANSWER: It is the gradual growth of a project without a decision. It arises from many small wishes that are accepted out of friendliness, from unclear words such as "reports", from requirements discovered late, and from the team itself, when it builds more than was asked for. Each step looks harmless; together they cost months. What helps is to note every wish with its effect and to let the owner decide.
WHY: The growth itself is not the problem, because learning during a project is good. The problem is that date and budget stay the same while the content grows.

## MULTIPLE_CHOICE EASY
Which first release is the best "thin slice" for ordering with collection?
OPTIONS:
( ) The complete database for all planned functions
( ) All pages of the shop, without a connection to the branches
( ) The connection to the till system for all 40 branches
(*) One kind of plant can be reserved in one branch and handed over
ANSWER: It goes through all layers and through the complete process, from the page to the counter. After it you know whether the idea works in reality.
WHY: The other answers are layers. Each may be finished without anybody being able to use anything, and the errors between the layers show only at the end.

## THEORY MEDIUM
What makes a minimum viable product "viable", and what is often misunderstood about it?
ANSWER: It solves one real problem completely for a limited group of users, and it teaches the team what it needs to know next. It may be small: few products, few branches, manual work behind the scenes. It may not be broken or unsafe. It is often misunderstood as "the first half of the functions" or as an excuse for poor quality. Users then turn away, and the team learns only that something bad is not used.
WHY: The question before the start is: what do we want to learn, and by what will we recognise it? Without that question, it is merely a small release.

## THEORY MEDIUM
How far should an architecture look beyond the agreed scope?
ANSWER: I consider the probable next steps, but I build only what is needed now. The yardstick is what a later change would cost. Things that are hard to change get an open door: a neutral name in the data model, a separate interface to the foreign system, an identifier per branch. Things that are easy to add wait. I write down which futures I have considered and which I have not.
WHY: Building for all cases makes the first release late and complicated, and the future usually turns out differently. Ignoring everything can force a rebuild after three months.

## SCENARIO MEDIUM
Four weeks before the start, the head of sales asks for gift cards "because it is only a small thing". How do you answer?
ANSWER: I ask for the purpose and the occasion, perhaps there is a campaign for Mother's Day. Then I estimate the effect with the team, including tax, refunds and the till system, for which gift cards are rarely small. I answer within a day or two with options: later in release 2; now, but in exchange for something else or with a later date; or a simple way to the same purpose, such as paper gift cards at the till with a hint on the page. The sponsor decides, and I write it down.
WHY: An immediate "no" annoys, an immediate "yes" endangers the date. The quick answer with options shows that the wish is taken seriously.

## SCENARIO HARD
In the acceptance test, the customer says: "Of course returns are included; that is obvious." They are not mentioned anywhere. How do you deal with it?
ANSWER: I avoid the argument about who is right and first clear up the need: what must happen with a returned plant on the first day? Often a simple way is enough, such as a return at the till as today, and a note in the order. Then we look at the contract and the notes together. If the point was really open, I propose to share the effort fairly or to exchange it for another function. The complete solution becomes a change request with a price. For the next project I learn that the list of what is out must contain the obvious neighbours of each process.
WHY: Insisting on the text may win the case and lose the customer. Giving in without a word invites the next "obvious" point. Both the relation and the border must be protected.

## SCENARIO HARD
Your project and the project of the till supplier both assume that the other one converts the product numbers. This is noticed at the first joint test, three weeks before the start. What do you do?
ANSWER: First a solution for the start: which side can do it faster and more safely? If we have an adapter for the till system, a conversion table there is probably the smallest step. I agree on this on the same day with the supplier and the customer, together with who maintains the table. Who pays is settled separately, so that the work does not wait. Then we go through all other hand-overs between the projects with real data, because where there is one gap, there are often more. For the future, I compare both scopes at the beginning, interface by interface: who delivers what, in which format, how often, and who corrects errors.
WHY: Such gaps do not arise from carelessness of one side, but because everyone reads only their own document. An early exchange of one real record would have shown it.

## THEORY HARD
How does the kind of contract influence the way you handle scope?
ANSWER: With a fixed price for a fixed content, each change needs a formal request, because one side carries the cost; the description must be exact, and a reserve is included in the price. With payment by effort, the content can change freely, but the customer needs priorities and a cost limit. A good middle way for new projects is a fixed price per phase: each phase has a clear result, and after it both decide anew. As an architect, I make sure that the uncertain parts lie in an early, small phase.
WHY: No contract replaces trust and an agreed way of deciding. But a contract that does not fit the uncertainty, such as a fixed price for something never done before, produces conflicts even among people of good will.
