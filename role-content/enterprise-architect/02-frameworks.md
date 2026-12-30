# Topic: Frameworks

# Lesson

## TEXT Big picture
A framework is a collection of proven terms, steps and templates for doing architecture in a company. It exists because many companies had to solve the same questions: how do you begin, which views do you need, who decides what, where do you keep the results? Without a common basis, each architect invents their own words, and after a change of staff nobody understands the documents. But a framework is a tool box and not a recipe. Companies that introduced it completely, for its own sake, have often produced full cupboards and no change.

## TEXT Level 1: Basics
Think of cooking lessons. You learn terms such as "fry" and "simmer", an order of work, and where things belong in the kitchen. With this you can cook with strangers. But you do not use every tool for every meal, and nobody becomes a good cook by learning the book by heart.

In this topic, the order of work is TOGAF, the terms and drawings are modelling, the kitchen rules are principles, and the cupboard is the repository.

Our example is an insurance group formed from three companies, with 4,000 employees and 320 applications.

## TABLE Key terms
| Term | Meaning | In the insurance group |
| Framework | Collection of method, terms, templates | TOGAF, adapted |
| Method | Order of steps | From vision to change |
| Modelling language | Agreed signs with a meaning | ArchiMate |
| Principle | Rule that guides decisions | One customer number |
| Repository | Common place for results | Applications, decisions |
| Tailoring | Taking only what is needed | 5 of 30 templates |

## STEPS Level 2: Working knowledge
How to introduce a framework sensibly:
1. Name the problem: what goes wrong today because a common way is missing?
2. Choose the few parts that help with it.
3. Agree on terms: what do we call an application, a service, a capability?
4. Write six to ten principles with those who decide.
5. Go through the steps once with a real project, in weeks and not in months.
6. Keep the results in one place, with owners.
7. After half a year, look at what was used, and throw out the rest.

## DIAGRAM How the parts work together
Problem of the company -> Chosen method : only what helps
Chosen method -> Models : show today and target
Principles -> Models : guide the choice
Models -> Repository : are kept
Principles -> Repository : are kept
Repository -> Next project : starts with knowledge
Next project -> Chosen method : experience improves it

## TEXT Level 3: Advanced
Frameworks answer different questions. TOGAF describes how one works. ArchiMate describes how one draws. The Zachman framework is an ordering scheme for views and has no steps. Industry models such as BIAN for banks contain finished content. They can be combined, because they do not compete.

Certificates prove that somebody knows the terms. They do not prove that somebody can win over a head of department. In practice, the second is more often missing.

Agile teams and frameworks are not enemies. The steps of a method can be run through in two weeks for a small area. It becomes a conflict only if a complete set of documents is demanded before the first line may be built.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| In which order do we work? | TOGAF |
| How do we draw connections so that they are useful? | Modelling |
| By which rules do we decide? | Principles |
| Where do we keep it, and how does it stay true? | Repository |

## TEXT Level 4: Architect
The best framework is one that nobody mentions. The board does not want to hear that we are in "phase C". It wants to know what will be decided next. Use the method in the background and the language of the business in front.

Measure the framework like everything else. If the time from idea to decision does not become shorter, or duplicate developments do not become rarer, it brings nothing. Then it must become smaller, not bigger.

## TEXT A design decision
Three companies, three ways of working. Option one: introduce TOGAF completely, train 40 people. Option two: no framework, each company goes on. Option three: a small common core of terms, eight principles, one list of applications and a decision template.

You recommend option three. The most urgent problem is that the three do not understand each other. Common terms and one list solve this in two months. The method of TOGAF helps you to plan the steps, but nobody else has to know it. If the group worked for authorities that demand TOGAF documents, you would use its templates more strictly.

## LIST Common mistakes
- Introducing the framework as an aim. Documents arise and no decisions. Start from a problem.
- Using everything. The effort crushes the benefit. Choose and adapt.
- Speaking to the business in framework terms. It switches off. Translate.
- Never cleaning up. Templates and models grow over. Remove once a year what nobody uses.

## LIST Remember
- A framework is a tool box and not a law.
- TOGAF says how to work, ArchiMate how to draw.
- Take only what solves a problem.
- Common terms bring the first benefit.
- Speak the language of the business.
- Check regularly what is really used.

# Subtopic: TOGAF

# Lesson

## TEXT Big picture
TOGAF is the most widely used framework for enterprise architecture. It is published by The Open Group; the current edition is the 10th, from 2022, with later updates. Its core is a method called ADM, the Architecture Development Method. It leads from a first vision through the description of business, data, applications and technology to planning, implementation and change. It helps because it asks questions that are easily forgotten. It harms if it is carried out word for word, since the authors themselves say that it must be adapted.

## TEXT Level 1: Basics
Think of planning a large journey with 20 people. First you agree on where and why. Then you look at what matters: people, luggage, vehicles, routes. You compare with what you already have. You plan stages and book. On the way, you make sure that all follow the plan, and change it if a road is closed. And throughout, you listen to what the travellers need.

This is exactly the circle of TOGAF. The constant listening stands in the middle.

Our example: the insurance group wants one claims platform instead of three.

## TABLE Key terms
| Term | Meaning | Small example |
| ADM | The method in phases | From vision to change |
| Phase | A section with an aim | B: business architecture |
| Four domains | Business, data, application, technology | Phases B, C and D |
| Building block | Reusable part | Common customer number |
| Statement of Architecture Work | Order with aim and scope | 3 months, claims |
| Architecture contract | Agreement with the implementers | What must be kept to |
| Tailoring | Adapting the method | Combine B, C and D |

## CODE First example
The phases with the question that each answers. If you remember the questions, you know the method. The letters are only for finding your way.
```text
Phase         Question
------------  ---------------------------------------------------------
Preliminary   Are we able to do architecture? Who decides, which rules?
A  Vision     What is to be achieved, for whom, and is it wanted?
B  Business   How must the business work? What is missing today?
C  Data and   Which information and applications does it need?
   applications
D  Technology Which technical basis does it need?
E  Solutions  How do we close the gaps? Which work packages?
F  Migration  In which order, with what money, with which stages?
G  Governance Is it being built as agreed?
H  Change     What has changed? Do we need to start again?

In the middle:  requirements, during all phases
```

## STEPS Level 2: Working knowledge
A run through the ADM in small form, for claims, in eight weeks:
1. Vision, week 1: aim, participants, borders and one picture. The sponsor agrees.
2. Business, weeks 2 and 3: way of a claim today and in the target, weak capabilities.
3. Data and applications, weeks 3 and 4: customer, contract, claim; three systems.
4. Technology, week 5: only what is new or decisive.
5. Solutions, week 6: gaps, options, buy or build.
6. Migration, week 7: stages with benefit, cost and risk.
7. Decision, week 8: the board chooses.
8. After that: accompany the projects, and collect changes for the next round.

## DIAGRAM The circle of the ADM
Vision -> Business : aim is agreed
Business -> Data and applications : needs
Data and applications -> Technology : basis
Technology -> Solutions : gaps become packages
Solutions -> Migration plan : stages, money
Migration plan -> Governance : is built
Governance -> Change : something is new
Change -> Vision : next round

## TEXT Level 3: Advanced
The phases are not a waterfall. One goes back when something new becomes clear, runs through several small circles for different areas, and leaves out what is not needed. TOGAF calls this iteration, and it is part of the method. A company can have a coarse circle for the whole group once a year and small ones for single areas.

TOGAF distinguishes levels of size: strategy for the whole company, segment for an area such as claims, and capability for a single change. The mistake is to go into the depth of the smallest at the level of the largest.

The 10th Edition is divided into a stable core and a growing number of guides for particular subjects, such as business architecture, agile ways of working, security or digital products. So one can read the core and then only those guides that fit the problem.

What TOGAF does not deliver: finished content for your industry, a drawing language, a decision, and the trust of the people. It says that you should describe data architecture, but not what a good one is.

An examination question that is also practically important: architecture governance (phase G) does not mean checking the projects at the end. It means agreeing beforehand on what must be kept to, helping during the work, and deciding openly about deviations.

## CODE Production example
An experienced architect writes down how the method is adapted. This page is better than a reference to the standard, because everyone can see what is demanded in which case. A small change needs one page and no phases; only the large one goes through the whole circle.
```yaml
# How we work with TOGAF. Owner: architecture team. Reviewed: January
sizes:
  small:            # one team, can be undone
    needs: [decision-record]
    decided_by: team
    time: 1 day
  medium:           # several teams or a new interface
    needs: [vision-one-page, options, decision-record]
    decided_by: domain-architect
    time: 2 weeks
  large:            # several departments, over 500,000 euros, or a new platform
    needs: [vision-one-page, capabilities, target-and-gaps, options,
            stages-with-benefit, agreement-with-projects]
    decided_by: architecture-board
    time: 8 weeks at most

combined_phases:
  target-and-gaps: [B, C, D]
  stages-with-benefit: [E, F]

not_used:
  - separate documents per phase
  - technical reference model      # our list of standards replaces it

stop_rule: If nobody can name the decision that a document serves, leave it out.
```

## TABLE This or that
| Aspect | TOGAF | Zachman | SAFe | Industry model (for example BIAN) |
| Is | Method and terms | Scheme for ordering views | Way of organising many agile teams | Finished content |
| Answers | How do we proceed? | Have we thought of everything? | How do teams deliver together? | What does our industry look like? |
| Weak at | Content, light entry | No procedure | Company-wide architecture | Only for its industry |
| Choose when | Structured change across areas | Checking for completeness | Many teams on one product | Starting point for a map |

## TEXT Level 4: Architect
Do not sell TOGAF, sell the result. The board pays for a clear decision in eight weeks. If somebody asks how you proceed, you can name the method. If nobody asks, you need not.

The most frequent disappointment has a pattern: a year of training and templates, then many documents, then the question of the benefit, then the end. Turn it round. Take a burning decision, use the method on it, and show the result. After three such cases, people come by themselves.

In a certain environment, the formal side is important: authorities, defence, large tenders. There, certificates and documents are demanded, and common terms save time between many companies. Then use them strictly, but ask of each document who reads it all the same.

Combine it with agile work by the length of the circles. The direction is examined every half year; in between, architecture works in the rhythm of the teams. The rule: decide late what can be decided late, and early what would be expensive to change.

And look after the team. An architect who only knows TOGAF fills in templates. One who has built, run and paid for systems knows which question matters today. The framework is good support for this experience but not a substitute.

## DIAGRAM Circles of different size
Group: yearly circle -> Direction and principles : coarse
Direction and principles -> Claims: 8 weeks : area
Direction and principles -> Customer data: 6 weeks : area
Claims: 8 weeks -> Teams : stages, limits
Customer data: 6 weeks -> Teams : stages, limits
Teams -> New insight : every 2 weeks
New insight -> Group: yearly circle : corrects the direction

## TEXT A design decision
The sponsor asks for the claims platform: "Do we need all phases?" Option one: all, with full documents, about six months. Option two: none, start building at once. Option three: one adapted run of eight weeks.

You recommend option three. Three departments, contracts and several million euros are involved; starting without agreed aims and stages would lead to a dispute in the third month. Six months of documents would cost half of the first season. You combine business, data and technology into one comparison of today and target, and leave out what is already certain, such as the cloud platform. If it were only a new interface in one team, one decision record would be enough.

## LIST Common mistakes
- Working through all phases with all documents. Nobody waits that long. Adapt by size.
- Understanding the phases as a waterfall. Insight comes too late. Go back and run in small circles.
- Leaving out the vision because everyone knows it. In week six it turns out that they do not. Write one page.
- Governance as a final examination. The errors have been built. Agree beforehand and accompany.
- Certificates instead of experience. Templates are filled, questions are missed. Look for both.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the ADM? | Circle of phases, requirements in the middle, adaptable |
| Working | Which phases does this change need? | Size, decision, combined phases, reasons |
| Advanced | How does TOGAF fit agile work? | Iteration, small circles, late decisions, limits |
| Architect | TOGAF has a bad name here. What do you do? | Result first, burning question, few documents |

## LIST Remember
- The ADM is a circle of questions.
- Requirements stand in the middle, all the time.
- Adaptation is part of the method.
- The size of the change sets the effort.
- Each document serves a decision or is left out.
- Show results and not phases.
- Experience cannot be replaced by a framework.

# Questions

## THEORY EASY
What does each of the ADM phases B, C and D describe?
ANSWER: Phase B describes the business architecture: capabilities, processes, organisation. Phase C describes the information systems, that is data and applications. Phase D describes the technology on which they run. In each, one describes today and the target and derives the gaps. The order shows that technology follows the needs of the business.
WHY: In practice they are often worked on together for one area. What is important is that the questions of all four domains are answered and not that three documents arise.

## MULTIPLE_CHOICE EASY
What stands in the middle of the ADM circle and accompanies all phases?
OPTIONS:
( ) The migration plan
( ) The technology architecture
( ) The architecture board
(*) The management of requirements
ANSWER: Requirements arise and change in each phase. So they are collected, checked and passed on constantly, and not only at the beginning.
WHY: The migration plan arises in phase F, the technology architecture in phase D. The board is an organ of governance and not part of the circle.

## THEORY MEDIUM
What does it mean to tailor TOGAF, and how do you do it?
ANSWER: It means choosing and changing the phases, documents, terms and roles so that they fit the company and the task. I begin with the decision that is due and ask which information it needs. I combine phases, leave out what is already known, use the company's own terms, and connect the steps with existing processes such as budget and projects. Different sizes of change get different efforts. This is written down on one page and reviewed once a year.
WHY: The standard itself demands adaptation. Whoever leaves something out should know why; so a short reason is enough.

## THEORY MEDIUM
What happens in phase A, and why is it dangerous to skip it?
ANSWER: In phase A, the aim, the participants, the borders and the expected benefit are clarified, and the sponsor gives the order. The result is a shared picture on a few pages. If it is skipped, everyone works with a different idea. This often shows only when money is to be distributed or a department is to give something up. In addition, the mandate is missing: nobody has asked for the work, so nobody follows its result.
WHY: The effort may be small, a few days are often enough. The sign of success is that the sponsor can explain the aim in their own words.

## SCENARIO MEDIUM
Your new employer demands a full set of TOGAF documents for every project, even for a small interface. Teams complain. What do you suggest?
ANSWER: I collect facts from the last ten projects: how long did the documents take, who read them, which decision did they change? With these I propose three sizes with clear criteria such as cost, number of teams and reversibility. Small ones need one decision record, medium ones two or three pages, only large ones the full run. I try it with a few projects for a quarter and compare duration and problems. Whoever is responsible for the rule takes part, so that they do not feel attacked.
WHY: Behind the strict rule there is often an old damage that should not be repeated. The proposal must show how this danger is still covered.

## SCENARIO HARD
After a year of TOGAF training and 60 documents, the board asks for the benefit. You take over the team. What do you do in the first three months?
ANSWER: I ask the board and five heads of department which decision is most difficult for them at present. I choose one, for example the future of the three claims systems, and deliver a basis for the decision with options, costs and stages within eight weeks. The team uses the method, but the result has the language of the business. In parallel I look through the 60 documents: what is used stays, the rest goes to the archive. After three months I show the board the decision made, the next two, and what has been given up. Further training is stopped until the work demands it.
WHY: Trust returns through a helpful result and not through an explanation of the method. The knowledge from the training is not lost if it is now applied to a real question.

## THEORY HARD
How do you combine TOGAF with agile development?
ANSWER: I use the circle at different speeds. The coarse direction, principles and important borders are examined every half year. For an area there are short runs of a few weeks which describe only as much target as the next stages need. The teams decide within the limits themselves and give back what they learn. Decisions that are expensive to change, such as common data or platforms, are made early; everything else as late as possible. Governance takes place through automatic checks, short talks and visible exceptions, and not through approvals at the end.
WHY: The contradiction exists only if one understands TOGAF as "first all documents, then build" and agile as "no plan at all". Both are caricatures.

## THEORY HARD
What are the limits of TOGAF?
ANSWER: It delivers a procedure and terms, but no content: it does not say what a good claims platform looks like. It has no drawing language of its own in full depth; ArchiMate is often used for that. It is extensive, and without experience it is hard to see what can be left out. It assumes that there is a mandate and participants who take part, but it cannot create them. And it does not measure whether the result had an effect. So I add industry knowledge, a simple modelling language, talks and measures of effect.
WHY: Many criticisms concern not the standard but its use. Still, a method that so often leads to this use needs clear adaptation from the start.

# Subtopic: Modelling

# Lesson

## TEXT Big picture
An enterprise model shows how parts of a company are connected: aims, capabilities, processes, applications, data and technology. It answers questions that no single person can answer: what is affected if system A is switched off? Which applications use customer data? Pictures in slides cannot do this, because each has other names and none is connected with another. A modelling language such as ArchiMate gives signs with a fixed meaning. The danger is on the other side: models that contain everything and that nobody trusts any more.

## TEXT Level 1: Basics
A road map leaves out the trees and shows the roads. A hiking map shows the trees and leaves out the motorway numbers. Both show the same landscape for different questions. And in both, blue always means water. This is the agreement that allows anyone to read them.

A model is the landscape in the computer, a view is one of the maps, and the notation is the legend.

Our example: the insurance group wants to know what depends on claims system A.

## TABLE Key terms
| Term | Meaning | Small example |
| Model | Elements and their relations as data | 320 applications |
| View | A section for one question | All around system A |
| Notation | Signs with agreed meanings | ArchiMate |
| Element | A thing in the model | Application, process |
| Relation | A connection with a meaning | "serves", "uses" |
| Metamodel | Which kinds are permitted | 8 element types |
| Impact analysis | Following what is affected | End of system A |

## CODE First example
A tiny model as text. Each line has a beginning, a relation and an end. A person can read it, and a program can follow it. Even these seven lines answer the question of what the end of system A affects.
```text
Claims system A      -- supports -->   Check cover
Claims system A      -- supports -->   Pay out
Claims system A      -- delivers to -> Letter archive
Claims system A      -- delivers to -> Report for the supervisor
Claims system A      -- runs on -->    Old mainframe
Check cover          -- part of -->    Settle claims
Settle claims        -- serves -->     Aim: 2 days
```

## STEPS Level 2: Working knowledge
How to model usefully:
1. Write down the three questions that the model has to answer.
2. Choose only the kinds of elements and relations needed for them. Six to ten are enough at first.
3. Agree on names and one definition for each kind, with an example.
4. Bring in data that already exists: lists of applications, interfaces, contracts.
5. Create a view per question and audience, with a title that contains the question.
6. Check with those who know the area.
7. Name for each kind of element who keeps it up to date.
8. Delete what has not been needed for a year.

## DIAGRAM From model to views
Lists and interfaces -> Common model : bring in
Specialists -> Common model : check
Common model -> View: end of system A : what is affected?
Common model -> View: capabilities : for the board
Common model -> View: personal data : for data protection
View: end of system A -> Decision : is prepared
Decision -> Common model : new state

## TEXT Level 3: Advanced
ArchiMate connects business, applications and technology in one language, which UML and BPMN do not aim to do. Version 4 appeared in April 2026. It reduces the number of concepts considerably compared with 3.2 and arranges them by domains and no longer strictly by layers. Many tools and models still use 3.2, so settle in the company which version applies and when you will change.

The full language is too large for most purposes. A team that uses ten concepts correctly is understood. One that uses forty is understood by itself.

Relations carry the knowledge, not the boxes. "Is connected with" is worthless. "Delivers contract data to, every night" helps. So invest the time there.

Business people should not have to see ArchiMate signs. They get a coloured map or a table created from the same model. The notation is for those who maintain and check the model.

Models go out of date from the first day. So prefer data that arises anyway: interfaces from the gateway, servers from the cloud, contracts from purchasing. Only what nobody else knows, such as the purpose and the importance, is entered by hand.

## CODE Production example
An experienced architect lets the model answer the question. This program follows the relations from a system to everything that is affected, and shows the way. It is better than a drawing, because it also finds indirect effects over three steps, and gives the same answer tomorrow with new data.
```python
from collections import deque

# (from, relation, to): if "from" fails or ends, "to" is affected
RELATIONS = [
    ("Old mainframe", "carries", "Claims system A"),
    ("Claims system A", "supports", "Check cover"),
    ("Claims system A", "supports", "Pay out"),
    ("Claims system A", "delivers to", "Report for the supervisor"),
    ("Claims system B", "supports", "Pay out"),
    ("Check cover", "is part of", "Settle claims"),
    ("Pay out", "is part of", "Settle claims"),
    ("Settle claims", "serves", "Aim: 2 days"),
]


def affected_by(start, relations):
    known = {name for source, _, target in relations for name in (source, target)}
    if start not in known:
        raise KeyError(f"'{start}' is not in the model")
    paths, queue = {start: [start]}, deque([start])
    while queue:
        current = queue.popleft()
        for source, relation, target in relations:
            if source == current and target not in paths:  # also protects against circles
                paths[target] = paths[current] + [f"{relation} {target}"]
                queue.append(target)
    del paths[start]
    return paths


for name, path in affected_by("Claims system A", RELATIONS).items():
    others = [s for s, _, t in RELATIONS if t == name and s != "Claims system A" and len(path) == 2]
    print(f"{name:<27} {' > '.join(path[1:])}" + (f"   (also from {', '.join(others)})" if others else ""))
```

## TABLE This or that
| Aspect | ArchiMate | BPMN | UML | Simple boxes with a legend |
| Shows best | Connections across the company | Course of a process | Inside of software | One idea |
| Can be evaluated | Yes, in a tool | Partly | Partly | No |
| Effort to learn | Days | A day | Days | None |
| Audience | Architects | Business and IT | Developers | Everyone |
| Choose when | Dependencies over areas | Agreeing on steps | Details of a design | Talks, workshops |

## TEXT Level 4: Architect
The question is not how good the model is but what it costs and what it brings. If two people work full time on keeping it up to date, it costs perhaps 250,000 a year. Name three decisions of the last year that turned out better because of it. If you cannot, make it smaller.

Choose the depth according to the change. A stable area needs one line per application. An area that is being rebuilt needs data flows and contracts. After the rebuilding, it can become coarse again.

A model creates power, because it decides what is visible. If an area is missing, it is not talked about. If a department appears as a red box, it will defend itself. Therefore, let those concerned see and correct before it is shown to the board.

Think about the exit from the tool. Models live longer than tools. An open exchange format or a simple export of elements and relations protects the work of years.

And for the first meeting with a new subject, the whiteboard is still the best tool. Model when the thoughts have become stable, not in order to have them.

## DIAGRAM Who keeps what up to date
API gateway -> Model : interfaces, automatic
Cloud accounts -> Model : servers, automatic
Purchasing -> Model : contracts, monthly
Application owners -> Model : purpose, importance
Model -> Quality check : gaps, contradictions
Quality check -> Application owners : short questions
Model -> Views : for decisions

## TEXT A design decision
You need an overview of 320 applications. Option one: a full ArchiMate model with all layers. Option two: a spreadsheet. Option three: a small model in a tool with application, capability, data object, interface and owner.

You recommend option three. A spreadsheet is ready within a week, but the relation "delivers to" cannot be followed in it, and this is the question for the merger. The full model would take a year. Five kinds of elements can be collected in eight weeks. Technology is added only for the claims area. If there were 30 applications and one person, the spreadsheet would be the right choice.

## LIST Common mistakes
- Modelling without a question. It grows and nobody uses it. Begin with three questions.
- Using the complete language. Only its authors understand it. Agree on ten concepts.
- "Is connected with" as a relation. It says nothing. Name what flows and how often.
- Showing ArchiMate to the board. The meeting is about signs. Create a suitable view.
- Maintaining everything by hand. It is out of date after a month. Take over what other systems know.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Model or view? | Data against section, one question per view |
| Working | How do you begin a model for a company? | Questions, few kinds, existing data, owners |
| Advanced | How does it stay up to date? | Automatic sources, owners, checks, deletion |
| Architect | Is the model worth its cost? | Decisions, effort, depth by change, exit |

## LIST Remember
- A model answers questions; otherwise it is a collection.
- One model, many views.
- Relations are more valuable than boxes.
- Ten concepts are enough for most companies.
- Show the business its language and not yours.
- Take over data that already exists.
- Delete what nobody needs.

# Questions

## THEORY EASY
What is the difference between a model and a view?
ANSWER: The model contains the elements and their relations as data, for example applications, capabilities and interfaces. A view is a section of it for one question and one audience, for example "everything that depends on claims system A". Several views come from the same model, so names and facts agree. If something is changed in the model, it changes in all views.
WHY: Single drawings do not have this property. After a year, the same system has three names in five drawings.

## MULTIPLE_CHOICE EASY
Which relation in a model is the most useful?
OPTIONS:
(*) Claims system A delivers paid claims to bookkeeping every night
( ) Claims system A is connected with bookkeeping
( ) Claims system A and bookkeeping are both important
( ) Claims system A stands beside bookkeeping
ANSWER: It says who gives what to whom and how often. With this, one can judge what would happen in a failure or replacement.
WHY: "Is connected with" leaves direction, content and meaning open. The question would have to be asked again each time.

## THEORY MEDIUM
Why should an enterprise model be kept small?
ANSWER: Each element has to be collected, checked and kept up to date. If this does not succeed, people find errors, stop trusting the model, and make their own lists. So I include only what answers a named question, and in the depth that the pending change demands. What has not been used for a long time is removed. A small, true model is used; a large, doubtful one is not.
WHY: The effort grows faster than the number of elements, because the relations between them increase as well.

## THEORY MEDIUM
When would you use ArchiMate, and when BPMN?
ANSWER: ArchiMate shows connections between aims, capabilities, processes, applications and technology; it is suited to questions such as "what depends on what?". BPMN shows the course of one process with steps, decisions, waiting times and participants; it is suited to agreeing on work or automating it. They complement each other: in ArchiMate the process is one box, and behind it there may be a BPMN diagram.
WHY: Drawing a complete process in ArchiMate or a company landscape in BPMN is possible but hard to read. The question decides on the language.

## SCENARIO MEDIUM
In a meeting with the board, a member asks about the meaning of the yellow box with the small arrow. What has gone wrong, and what do you do?
ANSWER: I have shown a view for architects to people who are not architects. I answer in one sentence and then move on to the content: "It says: if system A ends, the report for the supervisor will be missing." For the rest I speak without the picture or use the simple overview in the appendix. For the next time, the view is created for this audience: three to seven elements, terms of the business, one statement as a title. The correct notation remains in the model.
WHY: The board has ten minutes. Each minute spent on the legend is missing for the decision.

## SCENARIO HARD
You inherit a model with 9,000 elements. Two people maintain it, and hardly anyone uses it. What do you do?
ANSWER: I ask those two and the possible users which questions they have had to answer in the last year, and which of these the model helped with. I look at which views were really opened. From this I form a small core, perhaps 1,000 elements of five kinds, whose quality we check and guarantee. For the rest: archive, not delete, with a date. Sources that can be connected automatically replace manual work. The two people are to spend their freed time on supporting current decisions. After a quarter I examine whether the core is used more often.
WHY: A complete deletion would destroy years of knowledge and offend the people. But the honest message that nobody uses it must be spoken, or nothing changes.

## THEORY HARD
How do you bring data from other systems into an architecture model without it filling up with rubbish?
ANSWER: I decide for each kind of element which system leads, for example the gateway for interfaces and purchasing for contracts. I take over only the few fields that a question needs, and connect them by a stable identifier and not by name. An intermediate area shows new, changed and vanished entries; unclear ones go to the owner as a short question. Technical details such as single servers are summarised. Every entry has a source and a date, so that one can see how reliable it is. What the business has judged is never overwritten by automatic data.
WHY: Unfiltered import is quick and creates thousands of elements that nobody understands. After that, the model is current and still useless.

## CODING HARD
Write a Python function that finds in a list of relations (from, to) all circles in which applications depend on each other, for example A needs B, B needs C, C needs A. It is enough to return one circle, or `None`.
ANSWER: The function goes through the relations in depth and remembers the current path. If it meets an element that is on this path, a circle has been found; it is the part of the path from there on. Elements that have been examined completely are not visited again, so each relation is looked at once.
WHY: Circles are important for the order of replacement: none of the applications in a circle can be moved alone without a bridge. For very deep models, a version without recursion would be needed.
EXAMPLE:
```python
def find_circle(relations):
    needs = {}
    for source, target in relations:
        needs.setdefault(source, []).append(target)
    finished, path = set(), []

    def visit(name):
        if name in path:
            return path[path.index(name):] + [name]
        if name in finished:
            return None
        path.append(name)
        for target in needs.get(name, []):
            circle = visit(target)
            if circle:
                return circle
        path.pop()
        finished.add(name)
        return None

    for name in list(needs):
        circle = visit(name)
        if circle:
            return circle
    return None


assert find_circle([("A", "B"), ("B", "C"), ("C", "A")]) == ["A", "B", "C", "A"]
assert find_circle([("A", "B"), ("A", "C"), ("B", "C")]) is None
```

# Subtopic: Principles

# Lesson

## TEXT Big picture
Architecture principles are a few lasting rules that guide decisions, for example "each kind of data has one owner". They exist because an architect cannot be present at every decision. If hundreds of teams decide every day, they need something by which they can decide in the same direction without asking. Many companies have principles that nobody knows, because they are so general that nobody could be against them. A principle is useful only if it hurts sometimes: if it excludes a way that would otherwise be attractive.

## TEXT Level 1: Basics
A family agrees: "We do not buy anything on credit, except a house." The rule is short, everybody understands it, and it helps when the shiny car is standing in the shop. Nobody has to call a family council. And it has a clear exception.

"We handle money sensibly" would not have helped. Everyone thinks that they are sensible.

Our example is the insurance group formed from three companies.

## TABLE Key terms
| Term | Meaning | Small example |
| Principle | Lasting rule for decisions | One owner per kind of data |
| Reason (rationale) | Why it applies | Three customer files contradict each other |
| Consequence (implication) | What it means in practice | No own copy without agreement |
| Exception | Permitted deviation, limited in time | Company C until 2028 |
| Standard | Concrete stipulation | PostgreSQL 17 or later |
| Guideline | Recommendation | Prefer small services |
| Trade-off | What we give up for it | Speed at the start |

## CODE First example
The same rule, weak and strong. The test is simple: could a sensible person want the opposite? If not, it is a truism and guides nobody. The strong version also says what is given up.
```text
Weak:    We build secure, modern and customer-friendly solutions.
         (Who would want insecure, old and unfriendly ones?)

Strong:  Buy before build
         We buy what is the same for all insurers, and build only
         where customers notice the difference.
Because: 60 self-built systems tie up two thirds of our developers.
So:      - Whoever wants to build shows why no product will do.
         - We adapt our process to the product, not the reverse.
We give up: perfect fit in internal functions.
Not for: calculating prices and settling claims.
```

## STEPS Level 2: Working knowledge
How to work out principles:
1. Collect real disputes of the last two years. Where was there a long argument about the same thing?
2. Ask what the strategy says about it. If it says nothing, clarify it with the board.
3. Formulate six to ten principles, each in one sentence with a name that can be remembered.
4. Add reason, consequences and what is given up.
5. Test each with three past decisions: would it have helped, and would the result have been right?
6. Have them decided by those who also distribute money.
7. Explain them with examples, not by email.
8. Regulate exceptions: who decides, how long do they last?
9. Look at them once a year. Delete what nobody needs.

## DIAGRAM How a principle works
Repeated dispute -> Principle : settled once
Strategy -> Principle : gives the direction
Principle -> Daily decisions : without asking
Principle -> Standards : made concrete
Daily decisions -> Exception : does not fit here
Exception -> Limited permission : with end date
Limited permission -> Yearly review : many exceptions?
Yearly review -> Principle : change or delete

## TEXT Level 3: Advanced
Principles contradict each other, and that is normal. "Buy before build" and "customers get one experience" collide if the bought product looks different. So put them in an order, or say which wins in which area. An order that has been thought through is worth more than ten equal principles.

A principle is not a standard. "One owner per kind of data" applies for ten years. "PostgreSQL 17" applies until the next version. If both stand in the same list, people consider the whole list out of date as soon as one entry is.

The consequences are the most valuable part. Only there does it become clear who has to do what differently, and there the resistance arises. If nobody objects when reading the consequences, either everything is already so or nobody has understood them.

Exceptions tell you something. If the same principle needs an exception five times a year, it is wrong or too narrow. If there is never one, it probably excludes nothing.

Principles that can be checked automatically should be checked automatically. "No public storage" is a rule in the cloud platform and not a topic for a meeting. For the others, a question in the decision template is enough: "Which principle speaks against this?"

## CODE Production example
An experienced architect keeps principles as data together with the decisions in which they were used. This program evaluates them once a year. It is better than a poster, because it shows which principles guide, which only stand there, and which are constantly bypassed.
```python
from collections import Counter
from datetime import date

PRINCIPLES = ["Buy before build", "One owner per kind of data", "Plan the exit first",
              "Common login", "Customers get one experience"]

# decision, principle, how it was used, end of the exception
USES = [
    ("Travel tool", "Buy before build", "followed", None),
    ("Offer calculator", "Buy before build", "exception", date(2027, 12, 31)),
    ("Customer number", "One owner per kind of data", "followed", None),
    ("Broker list", "One owner per kind of data", "exception", date(2025, 6, 30)),
    ("Broker app", "Common login", "exception", None),
    ("Partner portal", "Common login", "exception", date(2026, 9, 30)),
    ("Medical service", "Common login", "exception", date(2027, 3, 31)),
    ("Claims entry", "Customers get one experience", "followed", None),
]


def review(today):
    followed = Counter(p for _, p, use, _ in USES if use == "followed")
    exceptions = Counter(p for _, p, use, _ in USES if use == "exception")
    for principle in PRINCIPLES:
        f, e = followed[principle], exceptions[principle]
        if f + e == 0:
            verdict = "guided nobody: delete or explain?"
        elif e > f:
            verdict = "mostly bypassed: is it wrong, or is help missing?"
        else:
            verdict = "works"
        print(f"{principle:<30} followed {f}  exceptions {e}  {verdict}")
    for decision, principle, use, end in USES:
        if use == "exception" and (end is None or end < today):
            print(f"! {decision}: exception from '{principle}' has "
                  f"{'no end date' if end is None else f'expired on {end}'}")


review(date(2026, 3, 1))
```

## TABLE This or that
| Aspect | Principle | Standard | Guideline | Law or duty |
| Says | How we decide | What exactly we use | What usually works | What must be |
| Lasts | Many years | 1 to 5 years | Until something better exists | Until it is changed |
| Exception | Possible, with reason | Possible, with reason | Not needed | Not possible |
| Number | 6 to 10 | Dozens | As many as help | Given |
| Choose when | The same dispute returns | Variety costs money | Experience should be passed on | It is demanded |

## TEXT Level 4: Architect
Principles are decisions about power. "One owner per kind of data" takes something from two of the three companies. So the board must decide on them, after an open discussion, and must support them in the first difficult case. If the first powerful head of department gets an exception without a reason, all principles are dead.

The first real test should be visible. Choose a case in which the principle hurts but is clearly right, and carry it through. After that, people believe it.

Take the principles from the teams and not only from the board. They know which rule would have saved them time. A rule that also protects them, such as "whoever orders a special solution pays for its care", finds friends.

Do not use them as a weapon. "This violates principle 4" ends a conversation. "Principle 4 is there so that customers do not have to give their address three times. How do we solve that here?" opens it.

Fewer is better. People remember about seven. If you want an eighth, ask which can go. And if you leave the company, the principles should be the thing that remains: not because they hang on the wall, but because people have got used to asking those questions.

## DIAGRAM From principle to automatic rule
Board -> Principle: one login : decides, supports
Principle: one login -> Standard : login service X
Standard -> Template for new services : built in
Template for new services -> Teams : right by default
Standard -> Check at release : finds own logins
Check at release -> Teams : friendly hint
Teams -> Exception request : does not fit here
Exception request -> Board : only if disputed

## TEXT A design decision
Two principles collide: "buy before build" and "customers get one experience". The bought portal for doctors looks completely different from the rest. Option one: build one ourselves. Option two: accept the different look. Option three: buy the function and put our own surface on top.

You ask who uses it. Doctors are partners and not insured customers; they use the portal twice a week and want speed. So you recommend option two and record why: "one experience" applies to insured customers. This makes the principle more precise for all future cases. If patients used the portal too, option three would be right despite its price, because customers would notice the break.

## LIST Common mistakes
- Principles that no one can be against. They guide nobody. Write down what you give up.
- Thirty principles. No one knows them. Six to ten, the rest are standards or guidelines.
- Written by the architects alone. They have no force. Let those decide who distribute the money.
- No way for exceptions. People go secret ways. Make it easy, visible and limited.
- Never checking them. They come from another time. Review them once a year with real cases.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Principle or standard? | Lasting direction against concrete stipulation |
| Working | Formulate a good principle | Name, sentence, reason, consequence, what is given up |
| Advanced | Two principles contradict each other | Purpose, order, area, make it more precise |
| Architect | The board ignores its own principle | Consequences visible, exception with end, talk |

## LIST Remember
- A good principle could sensibly be the other way round.
- Name what is given up.
- Six to ten are enough.
- Those with the money must support them.
- Exceptions are limited and visible.
- Whatever can be checked automatically is not discussed.
- Many exceptions mean that the principle is wrong.

# Questions

## THEORY EASY
What are the parts of a well-described architecture principle?
ANSWER: A short name that can be remembered, the rule in one sentence, the reason why it applies, and the consequences for daily work. It is also good to say what is deliberately given up and where the principle does not apply. The consequences are the most important part, because they show who has to do something differently.
WHY: Without a reason, nobody knows whether the principle fits a new situation. With the reason, people can decide in its sense even if the wording does not match.

## MULTIPLE_CHOICE EASY
Which sentence is a useful principle?
OPTIONS:
( ) We deliver high quality.
(*) We buy what is the same for all insurers, and build only where customers notice the difference.
( ) We use PostgreSQL version 17.
( ) Our solutions are secure and modern.
ANSWER: It decides something: one could also want to build everything oneself. It helps with a real choice and has a recognisable border.
WHY: Nobody is against quality, security or modernity, so these sentences exclude nothing. The version of the database is a standard, which changes much more often.

## THEORY MEDIUM
How do you find out whether a principle works?
ANSWER: I look at real decisions: was it mentioned, did it change something, was there an exception? I ask teams, without the list in front of them, which rules they know. If a principle was not used in a year, it is superfluous, unknown or self-evident. If it is bypassed more often than followed, it does not fit, or help is missing to follow it. In both cases I talk with those concerned and change, explain or delete it.
WHY: That everyone nods in the presentation is no sign. A principle works if somebody chose a less convenient way because of it.

## THEORY MEDIUM
What do you do if two principles contradict each other in a certain case?
ANSWER: I go back to the reasons: what is each meant to protect, and what is more important here? If the strategy already gives an answer, it applies. Otherwise I show both ways with consequences to those who are responsible for the principles. The decision is recorded, and if the case may occur again, I make the principles more precise, for example with an area of validity or an order.
WHY: Contradictions are normal and even useful, because they show real trade-offs. Principles without any contradiction are usually too general.

## SCENARIO MEDIUM
A team says: "Principle 3 costs us four weeks. Our competitor will be on the market earlier." How do you deal with it?
ANSWER: I take the figure seriously and ask what exactly takes four weeks. Perhaps there is a quicker way to fulfil the principle, or help from another team. If not, I look at the consequence of an exception: what will follow, who else will be affected, what does it cost to do it later? If the earlier start is really valuable, I support an exception with an end date and a budget for the correction, decided by the person who also carries the consequences. It is entered visibly.
WHY: A principle is meant to serve the company. If the quick way has a real value and the price is known, an exception is good architecture.

## SCENARIO HARD
The managing director orders a special customer file for a favourite project, against the principle "one owner per kind of data", which they themselves signed. What do you do?
ANSWER: I ask for a short talk and begin with the aim: what should the project achieve, by when? Then I show the consequence with a concrete example: a customer moves house, and we write to the old address, because two files differ; last year this cost so and so much. I offer a way that reaches the aim almost as quickly, for example access to the common data through an interface. If they want the exception all the same, I record it with an end date and named consequences, and ask them to confirm it. I do not discuss it in front of others.
WHY: If the top bypasses the principle in silence, everybody else will do so too. An open, limited exception damages it far less than a secret one.

## THEORY HARD
How do you turn a principle into something that works by itself in daily life?
ANSWER: In stages. The principle gives the direction, and a standard makes it concrete, for example a certain login service. A template or a platform builds the standard in, so that following it is the easiest way. An automatic check finds deviations early and explains the reason and the way out. What remains is a simple procedure for exceptions. So people need not know or remember the principle; the right way is the convenient one.
WHY: This works for technical rules. Principles such as "buy before build" need judgement; there, a fixed question in the template for decisions helps.

## CODE_OUTPUT MEDIUM
What does this Python program print?

```python
from collections import Counter

uses = [("buy", True), ("buy", False), ("login", False),
        ("login", False), ("data", True)]
principles = ["buy", "login", "data", "exit"]

followed = Counter(name for name, ok in uses if ok)
bypassed = Counter(name for name, ok in uses if not ok)

print([p for p in principles if bypassed[p] > followed[p]])
print([p for p in principles if bypassed[p] + followed[p] == 0])
```
ANSWER: It prints `['login']` and `['exit']`. The principle "login" was bypassed twice and never followed. "exit" does not appear in any decision. With "buy", both are equal, so it is not listed.
WHY: A `Counter` returns 0 for unknown names and no error, which is why "exit" can be asked for. Both results are questions for a talk and not yet a judgement on the principle.

# Subtopic: Repository

# Lesson

## TEXT Big picture
The architecture repository is the common memory of the architecture: which applications exist, who is responsible, how they are connected, which rules and decisions apply. Without it, this knowledge is in the heads of a few people, in old slides and in twelve contradictory lists. Then each project begins with weeks of asking around, and the same question is answered three times in different ways. The technology for it is easy to buy. The difficulty is that people enter something, find something, and can rely on it.

## TEXT Level 1: Basics
A good public library has few rules: each book has one place, there is a catalogue, somebody sorts out what is worn, and lending is easy. A cellar full of books without a catalogue contains the same knowledge, but nobody goes there.

Many repositories are cellars. The aim is the library: findable, reliable, cleared out.

Our example is the insurance group with 320 applications in three companies.

## TABLE Key terms
| Term | Meaning | Small example |
| Repository | Common place for architecture knowledge | Applications, decisions, rules |
| Record | One entry with fields | Claims system A |
| Owner | Responsible for truth of an entry | Head of claims |
| Freshness | When it was last confirmed | 12 February |
| Source of truth | The place that counts | Contracts: purchasing |
| Landscape | Overview of what exists | All applications |
| Reference | Example to copy | Template for interfaces |

## CODE First example
One entry, as short as possible. Eight fields answer most questions. The last two lines are the difference between a list and a reliable source: somebody has confirmed it, and it says when it must be confirmed again.
```yaml
name: Claims system A
purpose: Takes in and settles claims of company A
capability: Settle claims
owner: Head of claims, company A
data: [customer, contract, claim]
contains_personal_data: true
status: active          # planned, active, ending, ended
ends: 2028-06-30
confirmed_by: owner
confirmed_on: 2026-02-12     # valid for 6 months
```

## STEPS Level 2: Working knowledge
How to build a repository that is used:
1. Ask ten people which questions they had in the last months and where they looked for the answer.
2. Choose the five most frequent questions, and store only what answers them.
3. Decide for each kind of information where the truth lies. Connect, do not copy, wherever possible.
4. Begin with few compulsory fields.
5. Name an owner for each entry. No owner is also a finding.
6. Put a search on it, readable by everyone in the company.
7. Build the upkeep into existing processes: new application, contract, release, end.
8. Ask owners twice a year for confirmation, with one click.
9. Show how fresh the entries are.

## DIAGRAM Where the entries come from
Purchasing -> Repository : contracts, costs
Cloud and gateway -> Repository : services, interfaces
Project start -> Repository : new applications
Decisions -> Repository : records with reasons
Owners -> Repository : confirm twice a year
Repository -> Search for everyone : answers
Search for everyone -> Owners : "this is wrong" button

## TEXT Level 3: Advanced
Nobody maintains data for somebody else's benefit. If the head of claims has to fill in 40 fields so that the architects can have a nice picture, they will do it once. If the entry gives them something, such as a warning before a contract renews itself, or a finished list for the auditor, they keep it up to date. So ask for each field: what does the person entering it get?

Freshness is more important than completeness. An entry from three years ago without a date is dangerous, because it looks like the truth. Show the age visibly, and mark what has not been confirmed as doubtful. A grey entry is more honest than a wrong one in black.

Connecting is better than copying, but not always possible. If a copy is necessary, the source and the time are shown, and it cannot be edited.

Decisions belong in it as well as things. "Why do we have two login services?" is asked more often than "how many servers do we have?". A record of the reasons, connected with the applications concerned, answers it in a minute.

Think about confidentiality. A complete list of all systems with versions and weak points is a gift for attackers. Purpose and owner may be read by everyone in the company; details on security only by those who need them.

## CODE Production example
An experienced architect lets the repository check itself every night and sends short questions instead of long lists. It is better than a yearly clean-up, because each owner gets only their own points, the most serious first, and because contradictions between entries are found, such as an active system that depends on one that is ending.
```python
from datetime import date, timedelta

VALID_FOR = timedelta(days=183)


def questions(entries, today):
    """entries: name -> record. Returns owner -> list of (weight, question)."""
    result = {}

    def ask(entry, weight, text):
        result.setdefault(entry.get("owner") or "architecture team", []).append((weight, text))

    for name, entry in entries.items():
        if not entry.get("owner"):
            ask(entry, 1, f"{name}: who is responsible?")
        if entry["status"] == "ended":
            continue
        if today - entry["confirmed_on"] > VALID_FOR:
            ask(entry, 3, f"{name}: still right? last confirmed {entry['confirmed_on']}")
        for needed in entry.get("needs", []):
            other = entries.get(needed)
            if other is None:
                ask(entry, 2, f"{name} needs '{needed}', which nobody has entered")
            elif other["status"] in ("ending", "ended") and entry["status"] == "active":
                ask(entry, 1, f"{name} needs {needed}, which ends: what is the plan?")
    return {owner: [text for _, text in sorted(items)] for owner, items in result.items()}


if __name__ == "__main__":
    data = {
        "Claims system A": {"owner": "Claims", "status": "ending", "confirmed_on": date(2026, 2, 12)},
        "Supervisor report": {"owner": "Finance", "status": "active",
                              "confirmed_on": date(2025, 3, 1), "needs": ["Claims system A", "Rates"]},
        "Letter archive": {"owner": None, "status": "active", "confirmed_on": date(2026, 1, 5)},
    }
    for owner, texts in questions(data, date(2026, 3, 1)).items():
        print(owner)
        for text in texts:
            print("  -", text)
```

## TABLE This or that
| Aspect | Spreadsheet | Wiki | Files in Git | EA tool |
| Start | Today | Today | Days | Months |
| Relations and evaluation | Weak | None | With own programs | Strong |
| Who can edit | One at a time, copies arise | Everyone | Technicians | With training |
| History | Weak | Yes | Very good | Usually |
| Cost | None | Low | Low | High |
| Choose when | Beginning, up to about 50 entries | Texts and decisions | Close to the development | Hundreds of applications, many relations |

## TEXT Level 4: Architect
Begin with the questions and buy the tool last. Many companies buy an expensive tool, fill it for a year, and then look for a use. Turn it round: a spreadsheet and five questions show within four weeks what is really needed.

Connect the repository with processes that take place anyway. No budget for an application without an entry. No approval of a contract without an owner. No release of a new service without a purpose. One such gate at the right place achieves more than ten appeals.

Make it the first place to look. If somebody asks you something that is in it, send the link with the answer. If it is not in it, enter it and then send the link. After half a year, people look there themselves.

Measure use and freshness, not the number of entries: how many people search each month, how many entries have been confirmed, how many questions remained without an answer? If nobody searches, all else is irrelevant.

And accept gaps. A repository that states honestly "we know nothing about these 40 applications" supports a better decision than one that fills the gaps with assumptions.

## DIAGRAM Gates that keep it true
New application -> Entry with owner : required for budget
Contract renewal -> Entry with owner : is it still needed?
Release of a service -> Entry with owner : purpose, data
Switching off -> Status: ended : last bill checked
Entry with owner -> Repository : reliable
Status: ended -> Repository : reliable
Repository -> Budget round : costs per capability
Repository -> Audit : finished list

## TEXT A design decision
Each of the three companies has its own list, and they contradict each other. Option one: buy an EA tool at once and import all three. Option two: leave the three lists. Option three: first a common list with eight fields, cleaned by the owners, and the choice of tool in half a year.

You recommend option three. An import would bring the contradictions into an expensive system. With the common list, you learn which questions are really asked and which relations are needed. Eight fields for 320 applications can be confirmed in two months, because each owner looks at only three or four. If an authority demanded a complete register within three months, you would begin with exactly the fields it demands and extend them later.

## LIST Common mistakes
- Buying the tool first. It is filled without a purpose. Begin with questions and a simple list.
- 40 compulsory fields. People enter anything. Eight that are right are better.
- Upkeep as an extra task. It is left undone. Attach it to budget, contract and release.
- Showing no date. Old things look like the truth. Make freshness visible.
- Only for architects. Nobody else has a benefit and nobody helps. Open it to all, with protection for details on security.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What belongs in an architecture repository? | Applications, relations, rules, decisions, owners |
| Working | How do you begin with three contradictory lists? | Questions, few fields, owners confirm, then tool |
| Advanced | How do you keep it up to date? | Gates in processes, automatic sources, freshness |
| Architect | Nobody uses it. What do you do? | Real questions, benefit for those entering, smaller |

## LIST Remember
- Store only what answers a real question.
- Every entry has an owner and a date.
- Fresh is better than complete.
- Connect instead of copying.
- Those who enter something must gain something.
- Attach the upkeep to processes that exist.
- An honest gap is information.

# Questions

## THEORY EASY
Why does an entry in an architecture repository need an owner and a date of confirmation?
ANSWER: The owner knows whether the entry is right and can answer questions. The date shows how reliable it is: confirmed last month or three years ago. Without both, nobody can tell a true entry from an outdated one, and people soon stop trusting any of them. If an owner cannot be found, that is an important result itself, because then nobody is responsible for the application.
WHY: The owner should come from the business or operation. If the architects themselves are entered everywhere, the list is only apparently maintained.

## MULTIPLE_CHOICE EASY
What is the best first step for a new architecture repository?
OPTIONS:
( ) Buy the leading tool on the market
( ) Record all servers of the company
(*) Find out which questions people really ask and cannot answer today
( ) Define 50 compulsory fields so that nothing is missing later
ANSWER: The questions determine which information is needed. From this follow the fields, the owners, and later also the tool.
WHY: The other steps create effort before the benefit is known. They are the most frequent reason why such projects are ended after a year.

## THEORY MEDIUM
When should information be linked, and when copied into the repository?
ANSWER: I link when another system leads and is reachable, for example the contract in purchasing. So there is only one truth. I copy when I need to evaluate relations or the source is not accessible to everyone. Then the copy is updated automatically, shows source and time, and cannot be edited. What nobody else knows, such as purpose, importance and connection with a capability, has its home in the repository itself.
WHY: Copies maintained by hand are the beginning of the next contradictory list. If that cannot be avoided, take as few fields as possible.

## THEORY MEDIUM
Which existing processes can you use to keep a repository up to date?
ANSWER: The budget round, because no application gets money without an entry. The approval of contracts, because owner and end are checked there. The start of projects and the release of new services, because new things arise there. Switching off, because the status changes there. And audits, for which the list is needed anyway. At each point, only a few fields are asked for, with values filled in beforehand.
WHY: One gate with an effect is better than ten that are only asked for. If budget is approved without an entry after all, nobody will take the rule seriously.

## SCENARIO MEDIUM
Heads of department do not answer your request to confirm their entries. What do you do?
ANSWER: I first look at my request: is it short, with the values filled in, and can it be answered in two minutes? Does it give a benefit, such as "this contract renews itself in 60 days"? I talk to two of them and ask what would help them. Then I connect confirmation with something that has to happen anyway, for example the budget talk. Entries without confirmation are visibly marked as "not confirmed" and named as such in reports. For the most important 30 applications, I call in person.
WHY: Reminders by email have little effect if the entry has no consequence. A visible mark in the report to the board works without threats.

## SCENARIO HARD
An auditor demands a complete list of all applications with personal data within two weeks. Your repository covers about 60 percent. How do you proceed?
ANSWER: I state the coverage honestly from the start and present a plan. First I combine other sources: the record of processing activities at data protection, contracts in purchasing, the login service, which shows used applications, and cloud accounts. What appears in several places is confirmed first. The owners receive only one question: "Does it contain personal data, yes, no, unclear?" Unclear cases are treated as yes. The list is given with a mark: confirmed, assumed, open, with a date by which the open ones are clarified. Afterwards, the field becomes compulsory at the approval of new applications.
WHY: An apparently complete list that proves to be wrong during the audit does more damage than one with honest gaps and a plan. In addition, the merged sources improve the repository permanently.

## THEORY HARD
How do you measure whether an architecture repository is worth its cost?
ANSWER: I look at use, reliability and effect. Use: how many different people search per month, how many find an answer? Reliability: share of entries with an owner and confirmed within the last six months, and errors in a sample of 20. Effect: how long does the first analysis of a project take compared with before, how many contracts were cancelled in time, how much work did the last audit cause? Against this I set the cost for licence and working hours. If use is low, I reduce the scope or change the content before I invest further.
WHY: The number of entries is a tempting figure but measures only diligence. A repository with 100 entries that everyone uses beats one with 10,000 that no one opens.

## CODE_OUTPUT MEDIUM
What does this Python program print?

```python
from datetime import date

today = date(2026, 3, 1)
entries = [
    ("Claims A", "Claims", date(2026, 2, 12)),
    ("Archive", None, date(2026, 1, 5)),
    ("Report", "Finance", date(2025, 3, 1)),
    ("Travel", "Finance", date(2025, 8, 31)),
]

old = [name for name, _, seen in entries if (today - seen).days > 182]
lost = [name for name, owner, _ in entries if owner is None]
good = len([e for e in entries if e[1] and (today - e[2]).days <= 182])
print(old)
print(lost)
print(f"{good / len(entries):.0%}")
```
ANSWER: It prints `['Report']`, `['Archive']` and `50%`. "Report" was confirmed a year ago. "Travel" was confirmed exactly 182 days ago and still counts as fresh. "Archive" is fresh but has no owner, so only two of four entries are reliable.
WHY: Borders such as "more than" or "at least" decide on such cases. It is not important here which one is chosen, but it must be the same everywhere.
