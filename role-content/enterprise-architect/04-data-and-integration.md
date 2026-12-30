# Topic: Data and Integration

# Lesson

## TEXT Big picture
Every department of a company works with the same few things: customers, contracts, payments, products. But each has its own system, and each system has its own idea of what a customer is. Data and integration at company level means settling three questions: what do our most important terms mean, who is responsible for them, and how do they get from one system to another? If nobody answers them, the company pays for it every day: with contradictory reports, letters to the wrong address, and projects in which two thirds of the effort goes into connections.

## TEXT Level 1: Basics
Think of a large family that shares a calendar. If everyone keeps their own and tells the others by phone, appointments are forgotten. With one calendar, it works, provided that all mean the same by "Sunday lunch", that somebody enters the appointments, and that everyone can look at it.

Meaning, responsibility and access: these are the same three questions in a company of 4,000 people.

Our example is an insurance group formed from three companies. It has 320 applications and three customer files.

## TABLE Key terms
| Term | Meaning | In the insurance group |
| Information architecture | Meaning, structure and responsibility of data | What is a customer? |
| Integration strategy | Common ways to exchange data | APIs, events, files |
| System of record | The place where the truth is | Contract system |
| Platform | Shared basis for many teams | Login, operation, events |
| Cloud strategy | Rules for what runs where | New things in the cloud |
| Data owner | Responsible for meaning and quality | Head of customer service |

## STEPS Level 2: Working knowledge
How to begin at company level:
1. Name the five to ten most important things about which the company keeps data.
2. For each, find out which systems create, change and only read it.
3. Name one owner from the business, and one leading system.
4. Describe the meaning in two sentences that all accept.
5. Count the connections between the systems, and find the most expensive.
6. Agree on two or three ways of exchange, with templates.
7. Decide what every team should not have to build for itself: that is a candidate for a platform.
8. Decide by clear rules what runs where.

## DIAGRAM How the four areas support each other
Meaning and owner -> Leading system : who keeps it
Leading system -> Common ways of exchange : offers data
Common ways of exchange -> Applications : use the data
Platform -> Common ways of exchange : provides the tools
Cloud strategy -> Platform : where it runs
Applications -> Meaning and owner : report errors

## TEXT Level 3: Advanced
Technology does not solve a dispute about meaning. If company A counts an insured child as a customer and company B does not, no tool can join the two files correctly. This talk has to take place first, and it takes longer than the installation.

On the other hand, it is not necessary to unify everything. The claims department may know things about a customer that nobody else needs. Only what crosses borders must be agreed. This makes the task ten times smaller.

Each common solution creates a dependency. A platform that everyone uses can also stop everyone. So common things need better care than single ones, with a budget that does not end with the project.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Why do our reports contradict each other? | Information architecture |
| How do 320 systems exchange data without chaos? | Integration strategy |
| What do we build once for all? | Platforms |
| What moves to the cloud, and what does not? | Cloud strategy |

## TEXT Level 4: Architect
Begin with a business problem and never with "we need better data". Nobody pays for better data. Many pay for "claims within two days", and that is not possible as long as the check of cover must ask three contract systems. The groundwork is created on the way to an aim that somebody wants.

Then ensure that this groundwork serves more than the one project. This is the real contribution at company level: the project pays for a customer number, and you make sure that it is one for the whole group.

## TEXT A design decision
The board wants "one view of the customer". Option one: buy a large central customer system and move everything into it. Option two: a common number and a small core of data, while the systems stay. Option three: a data store for reports in which all three files are joined.

You recommend option two. The core contains name, address, contact and the group number, with one owner. It helps claims, sales and the call centre within a year. Option three helps only the reports, and the wrong address remains in the systems. Option one could follow later, if the old systems are replaced anyway. If the aim were only a yearly report for the board, option three would be enough.

## LIST Common mistakes
- Buying a tool before the meaning is settled. The contradictions move into it. Agree on terms first.
- Unifying all data. It never ends. Only what crosses borders.
- Naming IT as the owner of data. It cannot decide on meaning. The business owns it.
- Building common things without lasting money. They decay after the project. Plan a budget and a team.

## LIST Remember
- Meaning, responsibility, access: in this order.
- A few important things are enough.
- One leading system per kind of data.
- Common things need lasting care.
- Attach groundwork to an aim that somebody pays for.

# Subtopic: Information architecture

# Lesson

## TEXT Big picture
Information architecture describes which information a company needs, what it means, how it is connected, and who is responsible for it. It is about meaning and not about tables. It exists because the same word means different things in different departments. Ask three departments how many customers the company has, and you get three figures, and all are right in their own way. As long as this is not clear, each report begins with a dispute, and each integration contains errors that nobody recognises as such.

## TEXT Level 1: Basics
"See you at eight" is enough among friends. If one of them lives in another time zone and another means eight in the morning, it is not. The mistake is not in the clock but in the shared understanding.

Companies have dozens of such words: customer, contract, claim, turnover, open, closed.

Our example: the insurance group. Company A counts everyone who has ever had a contract. Company B counts only those who pay. Company C counts households.

## TABLE Key terms
| Term | Meaning | Small example |
| Business object | A thing the company keeps data about | Customer, contract, claim |
| Glossary | Agreed meanings | Customer: person with an active contract |
| Conceptual model | Objects and relations, one page | Customer has contracts |
| Data owner | Decides on meaning and quality | Head of customer service |
| Master data | Core data used by many | Name, address, number |
| Classification | How sensitive data is | Public, internal, health |
| Lineage | Where a figure comes from | Report, store, contract system |

## CODE First example
One entry of the glossary. The first sentence alone would not be enough. The examples at the border and the words that are not meant bring the disputes to light, before they turn into code.
```text
CUSTOMER
Meaning     A person or company with at least one active contract.
Counts      - a person who pays for a contract, although somebody else is insured
Does not    - an insured child            (is an INSURED PERSON)
count       - somebody who asked for an offer    (is a PROSPECT)
            - somebody whose last contract has ended  (is a FORMER CUSTOMER)
Number      Group number, 10 digits, given once, never reused
Leading in  Customer core
Owner       Head of customer service
Decided     3 February, by all three companies
```

## STEPS Level 2: Working knowledge
How to work out an information architecture:
1. Begin with a question that hurts, for example contradictory figures of customers.
2. Collect the terms involved: usually five to fifteen.
3. Invite the departments and ask for examples and not for definitions: "Is this one a customer?"
4. Write down the meaning, with cases at the border. Where there really are two things, give two names.
5. Draw a page with objects and relations.
6. Name an owner and a leading system for each object.
7. Classify how sensitive it is, and how long it is kept.
8. Use the terms in interfaces, reports and screens.
9. Settle how a change is decided and made known.

## DIAGRAM Objects of the insurance group
Customer -> Contract : signs and pays
Contract -> Insured person : protects
Contract -> Product : is based on
Insured person -> Claim : suffers damage
Claim -> Contract : checked against
Claim -> Payment : leads to
Payment -> Customer : or to others

## TEXT Level 3: Advanced
One meaning for the whole company is not always possible or desirable. For sales, a customer is somebody to whom one can sell. For bookkeeping, it is somebody who owes money. Both are right within their area. Force them into one definition, and you get one that helps nobody. The solution: each area keeps its own language, and at the border there is a translation. Only the shared core, such as the number and the name, is the same for all.

Quality is measured by use. An address that is right in 97 percent of cases is excellent for statistics and bad for sending cancellations. So the owner agrees with the users on what is good enough, and it is checked automatically.

Errors must be corrected at the source. If the report corrects the date of birth, it remains wrong in all other systems. This sounds obvious but is done differently every day, because correcting it in the report is quicker.

Ownership fails if it is only a title. An owner needs time, the right to decide, and a benefit of their own. In practice there are two roles: the owner decides, and somebody from their team looks after it daily.

And data about people is not simply a resource. Purpose, permission and period of storage belong to the description of the object from the beginning, not in a separate file at data protection.

## CODE Production example
An experienced architect makes the agreement testable. These rules are part of the description of the data and run every night at the source. It is better than a definition in a document, because deviations are reported to the owner with examples, before a report or an interface suffers from them.
```sql
-- Agreement on CUSTOMER, checked every night. Goal: every line shows 0.
WITH active AS (
    SELECT DISTINCT customer_id FROM contract
    WHERE  starts_on <= CURRENT_DATE AND (ends_on IS NULL OR ends_on >= CURRENT_DATE)
),
findings AS (
    SELECT 'C1 active contract, but no customer' AS rule, a.customer_id::text AS example
    FROM   active a LEFT JOIN customer c ON c.id = a.customer_id
    WHERE  c.id IS NULL
    UNION ALL
    SELECT 'C2 group number missing or malformed', c.id::text
    FROM   customer c
    WHERE  c.group_number IS NULL OR c.group_number !~ '^[0-9]{10}$'
    UNION ALL
    SELECT 'C3 same person probably entered twice', string_agg(c.id::text, '+' ORDER BY c.id)
    FROM   customer c
    WHERE  c.born_on IS NOT NULL
    GROUP  BY lower(trim(c.last_name)), lower(trim(c.first_name)), c.born_on, c.postcode
    HAVING count(*) > 1
)
SELECT r.rule,
       count(f.example)                                       AS cases,
       (array_agg(f.example) FILTER (WHERE f.example IS NOT NULL))[1:3] AS examples
FROM   (VALUES ('C1 active contract, but no customer'),
               ('C2 group number missing or malformed'),
               ('C3 same person probably entered twice')) AS r(rule)
LEFT   JOIN findings f USING (rule)
GROUP  BY r.rule
ORDER  BY r.rule;
```

## TABLE This or that
| Aspect | One meaning for all | Own meaning per area, translation | No agreement |
| Reports for the whole | Simple | Need a common core | Contradictory |
| Effort to agree | Very high | Medium | None |
| Fits the daily work | Often badly | Well | Well, but only inside |
| Danger | Never finished, compromise | Translation is forgotten | Errors stay unnoticed |
| Choose when | Few core terms, laws | Most cases | Data never leaves the area |

## TEXT Level 4: Architect
Information architecture is negotiation. Behind "what is a customer?" there may be a bonus that depends on the number of customers. If a discussion about a definition becomes surprisingly heated, ask what changes for whom. Then the real subject is on the table.

Begin small and publicly visible. Three terms that have really been settled and are used in the board report have more effect than a glossary with 600 entries that nobody opens. Whoever wants to settle all terms first settles none.

Link meaning with technology. If the term stands in the glossary, the field in the interface and the column in the report have the same name, and the description is generated from one source. If the glossary stands beside the systems, it will be out of date in a year.

Artificial intelligence makes the subject urgent. A model that searches through contradictory documents and data gives contradictory answers, in a convincing tone. Companies often discover only through this how unclear their terms are. That is a good occasion for a budget.

And decide what need not be good. Perfect quality for all data is unaffordable. Name the ten fields on which decisions, laws or money depend, and make those reliable.

## DIAGRAM How an error is corrected at the source
Nightly check -> Finding with examples : 214 double customers
Finding with examples -> Data owner : informed in the morning
Data owner -> Cause : why does it arise?
Cause -> Entry screen : search before creating
Data owner -> Correction : join the entries
Correction -> Customer core : right for everyone
Customer core -> Reports and systems : receive it

## TEXT A design decision
Three meanings of "customer" in three companies. Option one: everyone takes over the definition of the largest. Option two: a new common definition for the group, and the old ones disappear. Option three: a common core meaning for number, letters and group reports, while the companies keep further terms under names of their own.

You recommend option three. The group report and the claims platform need one meaning. But company C sells to households and controls its business by them; without that term, it would lose its view. So "household" gets its own name and is derived from customers. If the three companies sold the same products to the same kind of people, option two would be simpler in the long run.

## LIST Common mistakes
- Asking for definitions. Everyone answers in the abstract, and all agree. Ask with examples at the border.
- Wanting to settle 600 terms. None is used. Begin with those that hurt.
- IT as the owner. It cannot decide what a customer is. The business does it.
- Correcting errors in the report. They return in every other system. Correct the source.
- A glossary beside the systems. It gets old. Use the same names in interfaces and reports.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a business glossary for? | Shared meaning, border cases, owner |
| Working | Three departments, three customer figures | Examples, separate names, common core |
| Advanced | When should there not be one definition? | Areas, translation, shared core |
| Architect | How do you make data ownership work? | Right to decide, time, benefit, daily role |

## LIST Remember
- It is about meaning, not about tables.
- Examples at the border show the dispute.
- Two things need two names.
- Only what crosses borders must be the same.
- Quality is measured by its use.
- Correct errors at the source.
- Three used terms beat 600 written ones.

# Questions

## THEORY EASY
What is the difference between a conceptual information model and a database schema?
ANSWER: The conceptual model shows the things the business talks about and how they are related, for example that a customer signs contracts and a claim is checked against a contract. It fits on one page and contains no technical details. The schema describes how one application stores these things, with tables, columns, types and keys. Several schemas can implement the same concept in different ways.
WHY: The conceptual model remains valid when systems are replaced. If it contains technical fields, it is tied to one system and is no longer understood by the business.

## MULTIPLE_CHOICE EASY
Two departments use the word "customer" for really different things. What is usually the best solution?
OPTIONS:
( ) The larger department decides
( ) Both keep the word, and each knows what it means
(*) The two things get different names, and a common core is agreed for the exchange
( ) The word is no longer used
ANSWER: Different things need different names; then reports and interfaces can say exactly what they contain. The common core, for example the number, connects them.
WHY: If one word stands for two things, errors are not even noticed: the figures look plausible and are compared, although they do not count the same.

## THEORY MEDIUM
How do you find out what a term really means in a company?
ANSWER: I ask for concrete cases and not for a definition: "Is an insured child a customer? And somebody whose contract ended yesterday?" Different answers show where the meanings part. I look at what the systems and reports really count, because habit often differs from what is said. Then I write a short meaning with cases that belong and do not belong, and have it confirmed by those concerned using the same examples.
WHY: With abstract definitions, all agree quickly, because everyone hears their own meaning in them. The disagreement then returns in the finished report.

## THEORY MEDIUM
What must a data owner be able to do so that the role is more than a title?
ANSWER: They must be allowed to decide on meaning, on quality and on who gets access. They need time or a person in the team who looks after it every day. They need figures that show the quality, and a way to have causes corrected, for example a change in an entry screen. And they should have a benefit from it themselves, such as fewer complaints. That is why the role belongs in the department that creates or uses the data the most.
WHY: Often the role is distributed by email and forgotten. A good test: when did this person last take a decision about the data?

## SCENARIO MEDIUM
The board gets two reports with different numbers of customers and is annoyed. What do you do?
ANSWER: I follow both figures back to the source and find out what each counts, for example people with an active contract, and all who ever had one. I explain the difference in two sentences, with the number of cases that make it up. Then I propose which one should apply for the board and who decides it, and that the other gets its own name. The meaning is written under the figure in the report. The next report uses the agreed number, and the old one is still shown beside it once.
WHY: Usually neither report is wrong. If one is simply switched off without an explanation, the next contradiction arises at another point.

## SCENARIO HARD
In a workshop, the heads of sales of two companies quarrel bitterly over whether former customers count as customers. What could be behind this, and how do you deal with it?
ANSWER: Often something depends on the figure, for example a bonus, a budget or the weight of the company in the group. I ask openly: "What would change for you if we decided one way or the other?" If it is about money or influence, this has to be settled at that level, for example by separating the bonus from the definition or by a transition period. In the workshop I give both groups a name and postpone only the question of which counts for the bonus. This is taken to the common superior, with the consequences of both ways.
WHY: As long as the discussion is only about the word, no argument will convince. The definition can be finished today if the money is dealt with separately.

## THEORY HARD
Why does poor information architecture become more visible through the use of AI, and what follows from this?
ANSWER: Language models search documents and data and form a fluent answer from them. If the sources contradict each other or use a word with several meanings, the answer is wrong but sounds certain. People who used to know which list was the right one are no longer in between. So the following is needed: marked leading sources, agreed terms that are given to the model, data with an owner and a date, rights that also apply to the search, and a reference to the source in each answer.
WHY: This is not a new problem but an old one with greater reach. Hence an AI project is a good opportunity to put a few important areas in order.

## CODING HARD
Write a PostgreSQL query that finds customers who were probably entered twice: same date of birth, same postcode and same last name, regardless of upper and lower case and spaces. Return the pairs with both ids, each pair only once. The table is `customer(id, first_name, last_name, born_on, postcode)`.
ANSWER: The query joins the table with itself. The condition `a.id < b.id` ensures that each pair appears only once and nobody is paired with themselves. The names are compared after removing spaces and in lower case. The first names are shown so that a person can tell twins from duplicates.
WHY: Twins with the same address also fulfil the condition, so the pairs must not be joined automatically. For large tables, an index on date of birth and postcode helps.
EXAMPLE:
```sql
SELECT a.id AS first_id, b.id AS second_id,
       a.first_name AS first_a, b.first_name AS first_b, a.last_name
FROM   customer a
JOIN   customer b
  ON   a.born_on = b.born_on
 AND   a.postcode = b.postcode
 AND   lower(trim(a.last_name)) = lower(trim(b.last_name))
 AND   a.id < b.id
ORDER  BY a.id, b.id;
```

# Subtopic: Integration strategy

# Lesson

## TEXT Big picture
An integration strategy settles how the systems of a company exchange data: by which ways, with which rules, and who is responsible for a connection. It exists because connections grow faster than systems. Each project builds the ones it needs, in its own way. After years there are thousands of them, nobody knows them all, and replacing one system means finding and rebuilding fifty connections. In many projects, more money goes into this than into the new system itself. A strategy does not make connections superfluous, but fewer, uniform and visible.

## TEXT Level 1: Basics
Imagine a village in which each house lays its own cable to every other house. With five houses that is ten cables, and it works. With 100 houses it is 4,950. So one builds a network: each house has one connection, and there are rules for how to use it.

But beware: if one company operates the network and each new connection takes three months, people start laying cables through the garden again.

Our example is the insurance group with 320 applications and about 1,400 connections.

## TABLE Key terms
| Term | Meaning | Small example |
| Point to point | Direct connection between two | A sends a file to B |
| API | Asking a system, answer at once | Is this customer insured? |
| Event | Message that something happened | Contract was changed |
| File exchange | Many records at one time | Payments every night |
| Contract of an interface | Agreed form and promise | OpenAPI, 99.5% available |
| System of record | Leading for a kind of data | Contract system |
| Hub | Central place for connections | Old integration system |

## CODE First example
The heart of a strategy fits on one page. It says which way fits which need. Teams can decide with it by themselves. The last lines name what is no longer wanted, together with the reason.
```text
You need ...                              Use ...          Because ...
----------------------------------------  ---------------  -------------------------
an answer now, for a person waiting       API              current, simple
to know that something has happened        event            sender need not know you
many records, once a day                  file through     cheap, can be repeated
                                          the exchange
data for reports                          data product     does not slow the source

Not any more:
- reading another system's database        each change there breaks you
- a new copy of customer data by hand     nobody corrects it
```

## STEPS Level 2: Working knowledge
How to develop an integration strategy:
1. Make the connections visible. Begin with the 30 most important systems.
2. Look for the expensive points: which connections break often, which prevent changes?
3. Settle the leading system for each important kind of data.
4. Agree on three or four ways of exchange, each with "when" and "when not".
5. Set the minimum for each connection: owner, description, versions, monitoring, access rights.
6. Provide templates and a catalogue in which one can find what already exists.
7. Let the teams that own the data build and operate their own interfaces.
8. Clear up along the way: whoever changes a system replaces its old connections.
9. Measure: how long until a new connection works, how many old ones remain?

## DIAGRAM From cables to agreed ways
Contract system -> API: contracts : answers now
Contract system -> Event: contract changed : tells everyone
API: contracts -> Claims platform : is it covered?
API: contracts -> Customer portal : show my contracts
Event: contract changed -> Letter service : writes to customer
Event: contract changed -> Reports : keeps the history

## TEXT Level 3: Advanced
The history of integration is a history of centralisation and its failure. First point to point, then a central hub through which everything went. It brought order, and in many companies became a bottleneck: all business rules were in it, one team knew it, and each change waited. The lesson from it is: pipes should be simple, and knowledge belongs at the ends. The central part provides tools, rules and a catalogue but no business logic.

Interfaces should describe the business and not the database. "Contract with cover and beginning" remains stable if the system is replaced. "Table VT_017 as JSON" does not. If the interface of the old contract system has the form of the business, one can change the system behind it without anyone noticing. This is the greatest benefit at company level.

Not everything has to be immediate. "Real time" is often demanded and seldom needed. Ask: "What would you do differently if you had it one hour earlier?" A file every night is cheap, robust, and right for many purposes.

Events decouple but bring new questions: who notices if a message was lost? In which order do they arrive? What does the recipient do if the format changes? These must be answered once for the company and not by each team.

Bought software follows other rules. You cannot prescribe to a cloud product how it exchanges data. A thin translation belongs in between, so that its terms do not spread across the whole company.

## CODE Production example
An experienced architect evaluates the catalogue of connections. This program finds what makes the network fragile. It is better than a large picture with 1,400 lines, because it names concrete points at which clearing up is worthwhile: direct access to databases, connections without an owner, copies of copies.
```python
from collections import Counter, defaultdict

LEADING = {"customer": "Customer core", "contract": "Contracts", "claim": "Claims"}

# from, to, kind of data, way, owner
CONNECTIONS = [
    ("Contracts", "Claims", "contract", "api", "Team Contracts"),
    ("Contracts", "Letters", "contract", "database", None),
    ("Contracts", "Reports", "contract", "database", "Team Reports"),
    ("Letters", "Broker portal", "contract", "file", None),
    ("Customer core", "Claims", "customer", "event", "Team Customer"),
    ("Claims", "Marketing", "customer", "file", "Team Marketing"),
    ("Claims", "Payments", "claim", "api", "Team Claims"),
]

problems = defaultdict(list)
for source, target, data, way, owner in CONNECTIONS:
    line = f"{source} -> {target}"
    if way == "database":
        problems["reads a foreign database, breaks with each change"].append(line)
    if owner is None:
        problems["nobody is responsible"].append(line)
    if source != LEADING[data]:
        problems[f"gets data second-hand and not from the leading system"].append(
            f"{line} ({data} should come from {LEADING[data]})")

for problem, lines in sorted(problems.items(), key=lambda p: -len(p[1])):
    print(f"{len(lines)}x {problem}")
    for line in lines:
        print("     ", line)

burden = Counter(source for source, _, _, way, _ in CONNECTIONS if way in ("database", "file"))
print("Begin with:", burden.most_common(1)[0][0])
```

## TABLE This or that
| Aspect | API | Event | File | Direct database access |
| Recipient gets it | When it asks | When it happens | At a fixed time | Whenever it wants |
| Sender must be available | Yes | No | No | Yes |
| Coupling | To the contract | To the form of the event | To the format | To the inner structure |
| Large amounts | Poor | Medium | Very good | Good, but slows the source |
| Choose when | Answer needed now | Several want to know | Many records, once a day | Only within one team |

## TEXT Level 4: Architect
Do not begin with the choice of a product. An integration platform for a million solves no question about who leads. The order is: responsibility, rules, templates, and then the tool that fits.

Make the right way the shortest one. If a team gets a working, monitored interface in a day with the template, nobody asks for direct access to a database. If it has to submit an application to a central team, they will find another way.

Put clearing up into the budget of changes. Nobody pays for a project "tidy up 1,400 connections". But each time a system is touched, a few old ones are replaced. After three years, this has a great effect, provided that somebody counts and reports it.

In a merger, integration is the first thing needed and the last thing planned. A thin layer with common interfaces for customer, contract and claim allows the companies to work together before a single system has been merged. And it later hides the changes behind it. So it is the best investment of the first year.

Think about those outside too. Brokers, workshops and authorities connect with you. For them, a stable contract, long notice periods and good documentation are more important than the newest technology. What you publish, you have to support for years.

## DIAGRAM A thin layer makes a merger possible
Claims platform -> Common contract API : one question
Broker portal -> Common contract API : one question
Common contract API -> Contracts A : translates
Common contract API -> Contracts B : translates
Common contract API -> Contracts C : translates
Contracts B -> New contract system : moves later
Common contract API -> New contract system : nobody notices

## TEXT A design decision
The claims platform needs contract data from three systems. Option one: three direct connections. Option two: first merge the three contract systems. Option three: one common interface for contracts, which asks the three systems behind it.

You recommend option three. Merging would take four years, and claims cannot wait that long. Three direct connections would be ready sooner, but the broker portal and the letters would need the same three again, and when company B moves, all would have to change. The common interface takes three months longer than the first direct connection and pays for itself with the second user. If really only the claims platform needed the data, and for one year, option one would be enough.

## LIST Common mistakes
- Business rules in the central integration. It becomes a bottleneck. Keep pipes simple.
- Publishing the inner structure of the database. Each change breaks others. Describe the business.
- Everything in real time. Expensive and fragile. Ask what the hour would change.
- Buying the tool as a strategy. The chaos moves. Settle responsibility and rules first.
- Copies of copies. Errors spread, and nobody corrects them. Get data from the leading system.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | API, event or file? | Need, time, amount, coupling |
| Working | How do you bring order to 1,400 connections? | Make visible, leading systems, few ways, on change |
| Advanced | Why did central hubs often fail? | Logic in the middle, one team, waiting |
| Architect | Two companies merge. How do you integrate? | Thin common layer, business form, move later |

## LIST Remember
- Connections grow faster than systems.
- Three or four agreed ways are enough.
- Pipes simple, knowledge at the ends.
- Interfaces describe the business.
- Get data from the leading system.
- Ask whether real time is really needed.
- Clear up with each change.

# Questions

## THEORY EASY
Why is it a problem if one application reads directly from another application's database?
ANSWER: It then depends on the inner structure, which the owner may change at any time. A renamed column breaks a foreign application that the owner may not even know about. Rules that are in the code, for example which contracts count as active, are bypassed. Access rights and load are hard to control as well. An interface with an agreed form protects both sides.
WHY: Within one team it can be acceptable, because the same people change both sides. Across departments, it slowly prevents any change to the source.

## MULTIPLE_CHOICE EASY
The letter service, the reports and the broker portal should all learn when a contract is changed, and more recipients are expected. Which way fits best?
OPTIONS:
(*) The contract system publishes an event "contract changed"
( ) The contract system calls each recipient one after the other
( ) Each recipient reads the whole contract database every minute
( ) An employee sends a list by email in the evening
ANSWER: The sender does not need to know its recipients. New ones can be added without changing the contract system.
WHY: With direct calls, the contract system would have to be extended for each new recipient, and it would have to deal with their failures.

## THEORY MEDIUM
What does the sentence "simple pipes, knowledge at the ends" mean in integration?
ANSWER: The common infrastructure transports, secures and monitors messages but contains no business rules. Calculations and decisions belong in the applications whose teams understand the subject. So a rule can be changed by one team, without waiting for a central one. If rules are in the middle, a second, hidden system arises there, on which everything depends.
WHY: Simple translation of formats at the edge is fine. The border is crossed when somebody would have to look in the middle in order to understand how a premium is calculated.

## THEORY MEDIUM
How do you react when a department demands that all data must be available "in real time"?
ANSWER: I ask what they would do differently with it: which decision becomes better if the data comes after one second and not after an hour or a day? For a customer waiting on the phone, it matters. For a monthly report, it does not. I show the difference in cost and in operation, since immediate connections must be monitored around the clock. Then we agree on a needed freshness for each use, for example "contract data at most five minutes old for checking cover".
WHY: "Real time" is often a reaction to the frustration that data used to arrive too late or not at all. Reliable delivery each morning frequently solves the actual problem.

## SCENARIO MEDIUM
You want to replace the contract system. Nobody knows exactly which other systems use it. How do you find out?
ANSWER: I combine several sources: logs of the database and network, which show who logs in; accounts and rights; planned jobs and file transfers; contracts and old documents; and the people in operation. I observe for at least one month-end and, if possible, a year-end, because some things run rarely. For each connection found, I look for a user and ask whether it is still needed. Unclear accesses are announced and then blocked for a short time as a trial, with a way back. From now on, new connections are only possible with an entry in the catalogue.
WHY: Documents usually show only half. The rare connections, such as the yearly report to an authority, are those that cause trouble after the replacement.

## SCENARIO HARD
Your company's central integration system has 600 connections, contains many business rules, and only four people know it. The maker is ending its support in three years. What do you do?
ANSWER: I begin by dividing: which connections are no longer needed, which only transport, which contain rules? Unused ones are switched off. For new connections, the old system is closed immediately; they use the agreed ways. For the rest I form groups by leading system and connect them with changes that are planned anyway. Rules move to the team that understands the subject, and are tested by running old and new side by side for a time. I begin with one group in order to learn effort and traps, and calculate the total from it. The four experts are freed from daily work for this as far as possible, and are bound for the time. The board receives a yearly figure: 600, 420, 200, 0.
WHY: A replacement one to one on a new product would be quicker to plan but would carry the hidden rules and the bottleneck with it. The end of support is the opportunity to dissolve this.

## THEORY HARD
How do you form interfaces so that a system behind them can be replaced without the users noticing?
ANSWER: The interface describes terms of the business, such as contract, cover and beginning, and not tables, codes or special features of the present system. It uses identifiers that do not come from the old system, such as the group number. Only what users really need is offered, since each additional field is a promise. Behaviour is also described: errors, freshness, availability. The translation to the present system is in a separate part, which is exchanged at the replacement. Automatic tests of the contract run against the old and the new one.
WHY: The best test is the question: "Would a person who does not know our contract system understand this interface?" If codes such as "status 17" appear, the inside is shining through.

## CODE_OUTPUT EASY
What does this Python program print, and what does it show?

```python
def direct(n):
    return n * (n - 1) // 2

for systems in (5, 20, 100):
    print(systems, direct(systems), systems)
```
ANSWER: It prints `5 10 5`, `20 190 20` and `100 4950 100`, each on its own line. The second number is the possible direct connections if each system is connected with each other, the third is the number of connections to a common exchange. The first grows much faster than the number of systems.
WHY: In reality not every system is connected with every other. But the direction is right, and it explains why something that works well with five systems becomes unmanageable with a hundred.

# Subtopic: Platforms

# Lesson

## TEXT Big picture
A platform is a shared basis on which many teams build: operation, login, monitoring, data exchange, or business functions such as payments. It exists because otherwise each team solves the same problems again. If 40 teams each spend a fifth of their time on operation and security, that is the work of eight teams. A good platform gives this time back. A bad one costs twice: money for the platform and time for getting around it. The difference is seldom the technology, but whether the platform is treated as a product with customers.

## TEXT Level 1: Basics
A shared kitchen in an office: refrigerator, coffee machine, dishwasher. Nobody has to bring their own. It works if it is clean, if the machine is easy to use, and if somebody looks after it. If one had to fill in a form for each cup of coffee, a kettle would stand under every desk within a week.

The kettles under the desks are the most honest measure of a platform.

Our example: the insurance group has 40 development teams and three ways to put software into operation.

## TABLE Key terms
| Term | Meaning | Small example |
| Platform | Shared basis for many teams | Operation, login, monitoring |
| Platform team | Builds and looks after it | 8 people |
| Internal customers | The teams that use it | 40 teams |
| Self-service | Without a ticket and waiting | New service in 1 hour |
| Paved road | Supported way with everything included | Template with tests and logs |
| Adoption | How many use it voluntarily | 26 of 40 teams |
| Business platform | Shared business functions | Payments, documents |

## CODE First example
What a team has to write in order to run a service. Everything that is not in it, the platform does by default: certificates, logs, monitoring, backup, security updates. The shorter this file, the better the platform.
```yaml
service: damage-photos
team: claims
data: health            # the platform chooses region, encryption and access
needs:
  database: small
  events: [claim-opened]
reachable_for: [employees, customers]
promise: 99.5%          # sets monitoring and who is called at night
```

## STEPS Level 2: Working knowledge
How to set up a platform:
1. Ask the teams what costs them the most time each week. Watch two or three at work.
2. Choose one problem that many have and that is not special to any of them.
3. Build a small solution together with two teams that really need it.
4. Make it usable without a ticket: documentation, template, example.
5. Measure time saved and satisfaction.
6. Let other teams come voluntarily. If they do not, find out why.
7. Extend by demand and not by the list of what is possible.
8. Plan lasting money and a team, with people on call.
9. Say clearly what the platform does not do, and how one can leave it.

## DIAGRAM A platform as a product
Teams: pain -> Platform team : watch, ask
Platform team -> Small solution : with 2 teams
Small solution -> Self-service : template, documentation
Self-service -> More teams : come voluntarily
More teams -> Feedback : what is missing?
Feedback -> Platform team : next step
More teams -> Saved time : is measured

## TEXT Level 3: Advanced
When is a common solution worthwhile? Three conditions: several teams need the same thing, the differences are not essential, and it is difficult enough that solving it once saves something. If one is missing, a good example to copy is better. Two teams with a similar problem are not yet a platform.

A platform hides complexity, but it must not lock it away. For 90 percent of cases, the simple way is right. For the rest, there must be a way down to the details. Platforms without this way are bypassed by the best teams.

Compulsion hides problems. If all must use the platform, nobody learns whether it is good. If it is voluntary, the number of users is an honest signal. For a few things, such as login and security, compulsion is right, but then the duty to do it particularly well comes with it.

Business platforms are more difficult than technical ones. "Payments for all" sounds simple, but each product has its own rules. If all of them are built in, the platform becomes a monster in which everyone blocks everyone. Only the really common core belongs in it, and special things remain with the products.

Costs must be visible. If the platform is free of charge, it is used wastefully. If each click is billed, teams avoid it. A good middle course: show each team what it uses, and charge only for the large items.

## CODE Production example
An experienced architect calculates honestly before founding a platform and checks later whether the assumptions were right. This program shows from how many teams it is worthwhile. It is better than the promise of "synergies", because it includes the teams that do not come and the time for moving.
```python
def platform_result(teams, adoption_per_year, years=4, *,
                    team_cost=130_000,         # a developer per year
                    platform_people=8,
                    saved_share=0.12,          # of a team's time, once moved
                    team_size=6,
                    move_weeks=5,              # of the whole team, once
                    licences=300_000):
    """Balance per year in euros: saved time minus platform, licences and moving."""
    balance, on_platform = [], 0
    for year in range(years):
        share = adoption_per_year[min(year, len(adoption_per_year) - 1)]
        new = round(teams * share) - on_platform
        saved = (on_platform + new / 2) * team_size * team_cost * saved_share
        moving = new * team_size * team_cost * move_weeks / 46
        balance.append(saved - moving - platform_people * team_cost - licences)
        on_platform += new
    return balance


for name, teams, adoption in (
    ("40 teams, most of them come", 40, (0.25, 0.65, 0.85)),
    ("40 teams, few come", 40, (0.10, 0.25, 0.30)),
    ("12 teams, most of them come", 12, (0.25, 0.65, 0.85)),
):
    years = platform_result(teams, adoption)
    print(f"{name:<28}", " ".join(f"{b / 1e6:>6.2f}" for b in years),
          f"| sum {sum(years) / 1e6:>6.2f} million")
```

## TABLE This or that
| Aspect | Each team itself | Example to copy | Platform | Bought service |
| Freedom | Full | Large | Limited | Small |
| Work for each team | Large | Medium | Small | Small |
| Central cost | None | Small | High, lasting | Fees |
| Updates | Each for itself | Each for itself | Once for all | By the provider |
| Choose when | Special needs | 2 to 5 teams | Many teams, same need | The market has solved it |

## TEXT Level 4: Architect
The first question is not "how do we build a platform?" but "why should anyone come?". If the answer is only "because we have decided so", do not begin. The first two teams must say of their own accord that they do not want to go back.

Calculate with sobriety. In the example, the investment does not pay for itself even with 40 teams and high use within four years if one counts only the time saved. This is a common result. Then either the benefit must be greater, for example by fewer failures, faster start of new products or fulfilled legal duties, or the platform must be smaller: buy more, build less. Whoever does this calculation before the start saves themselves a painful end.

A platform is never finished. It needs a team for as long as it exists. If the money ends with the project, it gets old in a year, and 26 teams are sitting on it. So clarify the lasting financing first.

Protect the platform team from two dangers. It must not become a helpdesk that does the teams' work by ticket. And it must not become an ivory tower that builds what it finds interesting. Regular time with the teams that use it helps against both.

In a merger, the platform of one company is not automatically that of the group. Ask the teams of all three what works well for them. A new platform by decision of the board usually becomes the fourth.

## DIAGRAM What belongs in the platform
Need of a team -> Do others have it too? : first question
Do others have it too? -> Team solves it : no
Do others have it too? -> Is it really the same? : yes, at least 3
Is it really the same? -> Example to copy : similar only
Is it really the same? -> Can we buy it? : yes
Can we buy it? -> Bought service : yes, good enough
Can we buy it? -> Build in the platform : no

## TEXT A design decision
Three ways of putting software into operation, 40 teams. Option one: develop a new group platform for everything. Option two: leave the three ways. Option three: take the best of the three, add what is missing, and let teams move voluntarily; the other two get no new teams.

You recommend option three, with a small team of five and as many bought parts as possible. Your calculation shows that a large platform of your own does not pay for itself by time saved alone. The best existing way is known and has satisfied users. The two others end when their applications are replaced. If none of the three were usable, you would rather buy a finished product than build one.

## LIST Common mistakes
- Building for two years and then looking for users. Nobody comes. Begin with two teams and one problem.
- Compulsion before quality. Teams build secret ways. Be better than the alternative.
- Everything by ticket. The platform becomes a waiting line. Self-service is the core.
- Taking in every special case. It becomes a monster. Only the common core.
- Financing it as a project. After the end it decays. Plan a lasting team.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a platform for? | Common problems solved once, time for teams |
| Working | How do you begin? | Observe, one problem, two teams, self-service |
| Advanced | Compulsory or voluntary? | Voluntary as a signal, exceptions for security |
| Architect | Is the platform worth it? | Calculation with adoption, moving, lasting cost |

## LIST Remember
- A platform is a product with customers.
- Kettles under the desks are a message.
- Self-service and not tickets.
- The simple way for 90 percent, a way down for the rest.
- Calculate with the teams that will not come.
- Buy before you build.
- It costs money as long as it exists.

# Questions

## THEORY EASY
What does "platform as a product" mean?
ANSWER: The teams that use the platform are treated as customers. The platform team finds out what they need, begins with the most important problem, offers good documentation and self-service, and measures use and satisfaction. There is somebody who decides on priorities, and a plan of what comes next. It must convince and does not live on a prescription.
WHY: The opposite is a platform as a project: requirements are collected, it is delivered, and the team is dissolved. Then nobody notices that it does not fit.

## MULTIPLE_CHOICE EASY
Which sign most clearly shows that a platform is good?
OPTIONS:
( ) It has the most functions
( ) The board has made it compulsory
( ) It uses the newest technology
(*) Teams move to it voluntarily and do not want to go back
ANSWER: The teams compare with their alternatives every day. If they come and stay of their own accord, the benefit is greater than the effort.
WHY: Functions and technology are means. With compulsion, a high number of users says nothing about quality.

## THEORY MEDIUM
When is a good example to copy better than a platform?
ANSWER: When only a few teams have the need, when their requirements differ noticeably, or when the subject is still changing quickly. An example gives them a quick start without creating a dependency. Nobody has to look after a common system. The disadvantage is that improvements and security corrections have to be carried over by each team. If this happens often, or if the number of users grows, a step to a common solution is worthwhile.
WHY: A platform built too early fixes assumptions from two cases. The third user then has different needs, and the rebuilding is more expensive than the copies.

## THEORY MEDIUM
Why should a platform offer a way past the simple standard?
ANSWER: The simple way suits most cases, but some teams have real special needs, for example particularly high load. If there is no way down to the details, they leave the platform completely and lose security and monitoring as well. With layers, they can change one part themselves and keep the rest. They then carry the responsibility for this part. The platform team learns from these cases what might be missing for others too.
WHY: The way down should be possible, but not more convenient than the standard. Otherwise the variety arises again that the platform was meant to reduce.

## SCENARIO MEDIUM
After a year, 6 of 40 teams use your new platform. The manager suggests making it compulsory. What do you say?
ANSWER: I ask for four weeks to find out the cause. I talk to the six that use it, with some that have looked at it and gone, and with some that do not know it. Possible causes: moving is expensive, an important function is missing, documentation is poor, or the present way is good enough for them. Accordingly, we help with moving, add the function, or admit that the need is smaller than assumed. I suggest a target for the next half year and a decision then, which can also be to stop. For security there may be a duty, such as the common login, but not for everything.
WHY: Compulsion would raise the number of users and hide the reason. The 34 teams have told us something with their behaviour that no survey would have brought to light so clearly.

## SCENARIO HARD
Three product lines share a "business platform" for contracts. Each change takes months, because all three have to agree. What do you do?
ANSWER: I look at the changes of the last year: which parts were really the same for all three, and which were needed by only one? Usually a small stable core appears, for example number, partners, beginning and end, and many special rules. I propose to reduce the platform to the core, with clear interfaces, and to give the special rules back to the product lines. This is done step by step, beginning with the part that causes the most waiting. For the core there is one team and rules for changes that do not break anyone. In future, a function moves into the platform only when at least three have really needed it in the same way.
WHY: The mistake was to take similarity for equality. A little repetition in three product lines is cheaper than a common part in which each blocks the others.

## THEORY HARD
How do you calculate whether a platform is worthwhile, and which items are easily forgotten?
ANSWER: On the benefit side there is the time that teams save each week, the faster start of new products, fewer failures and less work for proofs in audits. On the cost side there is the platform team in the long term, licences and operation. Easily forgotten are: the time teams need for moving, the years in which only a part uses it, the teams that never come, the parallel operation of old ways, and the later removal of the platform. I calculate several cases with different numbers of users, and check the assumed time saved with the first two teams before the large investment follows.
WHY: Calculations with 100 percent use from the first year always look good. The result reacts most strongly to use and time saved, and these are precisely the two figures that are usually guessed.

## CODE_OUTPUT MEDIUM
What does this Python program print?

```python
teams, size, cost = 40, 6, 130_000
saved_share = 0.12
platform = 8 * cost + 300_000

per_team = size * cost * saved_share
print(round(per_team))
needed = 0
while needed * per_team < platform:
    needed += 1
print(needed, "of", teams)
```
ANSWER: It prints `93600` and `15 of 40`. Each team on the platform saves 93,600 a year. The platform costs 1,340,000 a year, so at least 15 teams have to use it before a year pays for itself, not counting the effort of moving.
WHY: 14 teams would save 1,310,400, which is not quite enough. The calculation shows how sensitive the result is: with 6 percent saved time and not 12, 29 teams would be needed.

# Subtopic: Cloud strategy

# Lesson

## TEXT Big picture
A cloud strategy settles why and for what a company uses cloud services, what it does not use them for, and by which rules teams decide. It is needed because otherwise each project decides on its own. Then there are accounts with four providers, nobody knows the total cost, and moving begins with the question of how and not of why. Many companies have moved their old applications unchanged and found that they pay more than before. The cloud is worthwhile for certain reasons. The strategy names them.

## TEXT Level 1: Basics
Buying a car, renting one, or taking a taxi: none is always right. Whoever drives 40 kilometres every day buys. Whoever needs a van twice a year rents. Whoever moves into a new city first takes a taxi and then sees.

It would be strange to have a "taxi first" strategy without looking at the journeys. The same is true of the cloud.

Our example: the insurance group has two data centres, whose contracts end in 2028 and 2030, and 320 applications.

## TABLE Key terms
| Term | Meaning | Small example |
| Public cloud | Rented services, billed by use | Provider X |
| SaaS | Finished software from the net | Travel expenses |
| Hybrid | Own data centre and cloud together | Mainframe and portal |
| Multicloud | Several providers knowingly used | X for apps, Y for data |
| Landing zone | Prepared, secure surroundings | Accounts, network, rules |
| Exit plan | How one could leave a provider | Data, effort, time |
| FinOps | Common responsibility for cost | Monthly look per team |

## CODE First example
The rules of decision on half a page. A team goes from top to bottom and takes the first line that fits. The rule says what is normal; deviations are possible with a reason. This is more useful than the sentence "cloud first".
```text
1. The need is the same everywhere (travel, payroll)?     -> buy as SaaS
2. The application ends within 3 years?                   -> leave it where it is
3. New, or being rebuilt?                                 -> cloud, managed services
4. Data centre contract ends, application stays?          -> move, change little
5. Mainframe, or special machine?                         -> stays until replaced

Always:  health data only in EU regions, with our own key
         an owner and a budget for each account
         for each critical service, a tested way out
```

## STEPS Level 2: Working knowledge
How to develop a cloud strategy:
1. Clarify the reasons: speed, end of a data centre, fluctuating load, missing people, new abilities. Put them in order.
2. Sort the applications by future: ends, stays, is being rebuilt, is new.
3. Choose one main provider, by needs, skills and location of data.
4. Set the limits: data, law, security, cost.
5. Build the landing zone before the first important application moves.
6. Begin with two or three applications of medium importance and learn.
7. Calculate each move with and without change, and including double operation.
8. Train people. Operation becomes a different job, not a superfluous one.
9. Look every half year at cost, benefit and dependence.

## DIAGRAM Deciding for each application
Application -> What future does it have? : first question
What future does it have? -> Leave and switch off : ends soon
What future does it have? -> Replace with SaaS : same everywhere
What future does it have? -> Move, change little : stays, contract ends
What future does it have? -> Rebuild : important, slows us
Move, change little -> Landing zone : rules apply
Rebuild -> Landing zone : rules apply

## TEXT Level 3: Advanced
Reasons decide on the way. If speed is the aim, managed services are right, even if they bind you to the provider. If the end of the data centre is the reason, moving with few changes is sensible, although it saves nothing. If somebody names "saving cost" as the reason, calculate carefully: applications with constant load, moved unchanged, are often more expensive. Savings arise from switching off, from fluctuating load and from less work.

Several providers sound like security, but usually bring double effort: two sets of rules, two trainings, two networks. "Everything portable" means giving up the best services. A main provider and a second for a particular purpose is a reasonable form for most. The same application with two providers at once is needed by very few.

Dependence is not avoided but managed. For each critical service, one should know how data can be taken out, how long a change would take and what it would cost. EU financial companies must have exit strategies for critical ICT services under DORA. The EU Data Act has also made changing providers easier since September 2025; fees for switching will no longer be allowed from January 2027. This lowers one hurdle; the greater one is the rebuilding of the applications.

Where data is and who can access it are two questions. A region in the EU answers the first. For the second, it matters which law the provider is subject to, who has the keys, and who has access for support. Whoever has particularly sensitive data should clarify this with the legal department.

## CODE Production example
An experienced architect compares ways over years and not monthly prices. This program shows three ways for a group of applications. It is better than a price list, because it contains what is usually forgotten: double operation during the move, the change itself, and the people.
```python
def cost_over_years(years, *, run_now, run_then, change, move_years, people_now, people_then):
    """Million euros. During the move, old and new run side by side."""
    total = change
    for year in range(years):
        if year < move_years:
            total += run_now + people_now + run_then * (year + 1) / (move_years + 1)
        else:
            total += run_then + people_then
    return total


ways = {
    "stay (new contract)": dict(run_now=2.0, run_then=2.3, change=0.4, move_years=0,
                                people_now=1.5, people_then=1.5),
    "move, change little": dict(run_now=2.0, run_then=2.6, change=1.5, move_years=1,
                                people_now=1.5, people_then=1.2),
    "rebuild the important": dict(run_now=2.0, run_then=1.6, change=5.0, move_years=2,
                                  people_now=1.5, people_then=0.9),
}

print(f"{'':<24}{'3 years':>9}{'5 years':>9}{'8 years':>9}")
for name, values in ways.items():
    print(f"{name:<24}" + "".join(f"{cost_over_years(y, **values):>9.1f}" for y in (3, 5, 8)))
```

## TABLE This or that
| Aspect | Own data centre | One main provider | Several providers | SaaS |
| Speed | Low | High | Medium | Very high |
| Effort for rules and skills | High | Medium | High | Low |
| Dependence | On machines and people | On one provider | Spread, but complex | On the product |
| Cost with constant load | Often low | Medium to high | High | Per user |
| Choose when | Special machines, constant load | Most new solutions | Real need for each | Same everywhere |

## TEXT Level 4: Architect
"Why?" is the most important question, and it needs an answer from the business. "We are moving to the cloud" is not an aim. "New products in four months, and no renewal of the data centre in 2028" is. With this answer, most detailed questions decide themselves, and one notices when the move does not pay for itself.

Look at the calculation honestly. In the example, staying is cheapest over three and five years, and rebuilding wins only in the long run and by a small margin. If you look at money alone, little speaks for moving. The reason has to be speed, risk or ability. If you conceal this from the board, you will be asked after two years where the savings are.

The largest change concerns people. Operation buys fewer machines and writes more rules and automation. Developers get more responsibility for operation and cost. Whoever does not train and accompany people has an expensive data centre at another company.

Set the dates by contracts and life cycles. A move two years before the end of a contract means paying twice. An application that is to be replaced in 2027 is not moved in 2026. A good plan uses these dates and becomes much cheaper by it.

Leave room for the unexpected. Providers raise prices, laws change, new possibilities arise. A strategy that names its assumptions can be corrected when one of them no longer holds.

## DIAGRAM Move along the end of contracts
2026 -> Landing zone, 3 pilots : learn
Landing zone, 3 pilots -> New things in the cloud : from 2027
New things in the cloud -> Data centre 1 ends 2028 : 90 applications moved
Data centre 1 ends 2028 -> Mainframe replaced 2029 : claims platform
Mainframe replaced 2029 -> Data centre 2 ends 2030 : rest moved or ended

## TEXT A design decision
Data centre 1 ends in 2028 and contains 140 applications. Option one: extend the contract. Option two: move all. Option three: sort first.

You recommend option three. 50 of the 140 will be switched off or replaced by SaaS by 2028. About 70 are moved with few changes. Twenty important ones are rebuilt when there is a business reason. So the move is a third smaller. Since it saves nothing compared with an extension, you name the real reasons: new products faster, and no dependence on machines whose spare parts are becoming rare. If the provider of the data centre offered a cheap extension for two years, you would accept it for the 20 important ones, in order to avoid rebuilding under time pressure.

## LIST Common mistakes
- "Cloud first" without a reason. Moving becomes an end in itself. Name the aim and its order.
- Moving everything unchanged and expecting savings. The bill rises. Switch off first, calculate over years.
- Several providers out of fear. Double effort without a benefit. One main provider and a plan for leaving.
- No landing zone. Accounts grow wild. Set up the basis before the first important application.
- Forgetting the people. Skills are missing. Train before the move.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which ways of moving are there? | End, buy, move, rebuild, keep, with an example |
| Working | How do you decide for 300 applications? | Reasons, future, rules, contract dates |
| Advanced | One provider or several? | Effort, real need, exit plan, dependence |
| Architect | The board expects savings. What do you say? | Calculation over years, real reasons, switching off |

## LIST Remember
- First why, then where, then how.
- What ends soon is not moved.
- Moving alone saves little.
- One main provider suits most.
- Manage dependence: know the way out.
- Use the ends of contracts.
- The largest change concerns people.

# Questions

## THEORY EASY
Why is "cloud first" alone not a good strategy?
ANSWER: It names a means and not an aim. Teams do not learn why they should move, what is more important in a conflict, or when the cloud is wrong. So applications are moved that end next year or have constant load and become more expensive. A strategy names the reasons in their order, rules for typical cases, limits for data and cost, and what remains where it is.
WHY: As a slogan it can help to overcome habits. For decisions, one needs the second sentence: "because we want to bring new products to market in four months."

## MULTIPLE_CHOICE MEDIUM
An application will be replaced in 18 months. The data centre contract runs for three more years. What is usually sensible?
OPTIONS:
( ) Move it to the cloud quickly, so that the figure for cloud use rises
( ) Rebuild it with managed services
(*) Leave it where it is and put the effort into its replacement
( ) Run it with two providers at once
ANSWER: The effort for a move would no longer pay for itself. The contract covers the remaining time.
WHY: Moves of this kind happen when success is measured by the number of applications moved. A good measure would be the state after the end of the contract.

## THEORY MEDIUM
What are real reasons for using several cloud providers, and which are only apparent?
ANSWER: Real reasons are: a particular service that only one offers, demands of a customer or an authority, purchased companies with a different provider, or a region that one does not have. Often apparent is protection against failure, since the same application with two providers is very complex and itself causes errors. Independence is also seldom achieved, because one then uses only the common minimum. A better protection is usually several zones or regions of one provider and a tested exit plan.
WHY: Many companies have several providers all the same, through purchases and SaaS. Then the aim is to give each a clear purpose and not to do everything twice.

## THEORY MEDIUM
Why can an application be more expensive in the cloud than in the company's own data centre?
ANSWER: The cloud bills for what is reserved or used, around the clock. An application designed for its own servers is often too large and has constant load, so it does not use the advantage of adapting. Costs for data transfer, storage and services that used to be hidden in the overall budget are added. And if the data centre goes on running, its costs do not fall. It becomes cheaper by switching off what is not needed, by adapting size and running times, by using managed services, and by really ending the old one.
WHY: For a fair comparison, the work of people, replacement of machines and electricity belong on the other side as well; these are often missing from the calculation for the data centre.

## SCENARIO MEDIUM
Six months after the start, the cloud costs are twice as high as planned. What do you do?
ANSWER: I first make visible who causes what: costs per team and application, the ten largest items, the course over time. Usually a few causes stand out, such as test surroundings running at night, too large machines, forgotten copies or unexpected data transfer. We correct these within two weeks. Then I compare with the plan: were the assumptions wrong, or is more used because more has been moved? Permanently, each team gets its figures weekly, a budget with a warning, and an hour a month with somebody who knows about costs. The board gets the corrected plan with the reason.
WHY: A general stop would also hit useful things. If the teams see their own costs, most things correct themselves, because nobody wants to waste money knowingly.

## SCENARIO HARD
The supervisory authority asks: "What do you do if your main cloud provider is no longer available or you have to leave it?" You have no plan. How do you proceed?
ANSWER: I separate two cases: a sudden failure and an orderly departure over months. For both I start from the important functions, such as paying claims, and not from all applications. For the failure: how long may it last, what works in a second region, what is done by hand? For the departure: which services are easy to replace and which are not, in which form do we get the data, how long would it take, what are we entitled to under the contract? I write a plan for each critical function and try out a part, for example restoring the data at another place. Until this is done, I tell the authority the state and the dates openly.
WHY: The authority does not expect that one could move overnight. It expects that the company knows its dependence, has a realistic plan, and has tested it at important points.

## THEORY HARD
How do you deal with dependence on a provider without giving up its advantages?
ANSWER: I decide deliberately per part. Where the special service brings a great benefit, I use it and know the price of leaving. Where there is an open standard of equal value, such as a common database, I prefer it. Business logic is kept free of provider details where this costs little. Data must be able to be exported in a usable form, and this is tried out. In the contract I look at periods, help with leaving and price changes. Once a year, the effort for a change is estimated anew for the critical services.
WHY: Complete independence would mean using only what all offer, and looking after a great deal oneself. The expected cost of leaving, that is probability times effort, is often lower than the daily price of avoiding any dependence.

## CODE_OUTPUT MEDIUM
What does this Python program print, and what does it mean for the decision?

```python
def total(years, change, per_year):
    return change + years * per_year

stay = (0.4, 3.8)
rebuild = (9.0, 2.5)

for years in range(1, 12):
    if total(years, *rebuild) < total(years, *stay):
        print(years)
        break
print(round(total(5, *rebuild) - total(5, *stay), 1))
```
ANSWER: It prints `7` and `2.1`. Rebuilding costs 8.6 million more at the start and saves 1.3 million a year, so it becomes cheaper in the seventh year. After five years it is still 2.1 million more expensive.
WHY: If the application lives for only five more years, money speaks against rebuilding. Other reasons, such as speed or risk, may justify it, but then these have to be named.
