# Topic: Design

# Lesson

## TEXT Big picture
Solution design turns an agreed need into a plan that people can build, pay for and run. It decides which parts there are, what is bought and what is built, how the parts exchange data, and how good the whole must be. Without this step, each team starts with its own picture, and the differences show at the first joint test. A solution design is not the inner plan of one program. It covers the whole way of a business process through several systems, most of which already exist.

## TEXT Level 1: Basics
Planning a kitchen is similar. The house is there, and so are the pipes. You choose between a ready-made kitchen and a carpenter, draw where everything stands, check that the plugs fit, and agree how much it has to endure. Nobody starts by sawing wood.

Our example is a chain of 40 garden centres. Customers reserve plants online and collect them in a branch. The till system stays, and it delivers stock figures every 15 minutes.

## TABLE Key terms
| Term | Meaning | In the garden centre project |
| Solution | All parts that serve the process together | Shop, adapter, till system, staff list |
| Option | One possible way to reach the goal | Extend the shop, or buy a product |
| Interface | The agreed place where two systems meet | Stock file from the till system |
| Quality attribute | How well the solution does its work | Pages under 2 seconds in April |
| Trade-off | Gaining something by giving up something else | Quicker start, less freedom |
| Solution design | The document with decisions and views | 10 to 20 pages |

## STEPS Level 2: Working knowledge
The usual course of a solution design:
1. Take the few requirements that shape the structure.
2. Draw the present state: which systems take part in the process today?
3. Sketch two to four options, including the simplest.
4. Compare them by the same criteria, and recommend one.
5. Draw the chosen option: context, parts, and one or two important processes.
6. Specify every interface: content, direction, time, errors, owner.
7. Set the quality goals and say how each is reached and tested.
8. Test the riskiest point with a small trial, and only then ask for approval.

## DIAGRAM The chosen solution
Customer -> Web shop : searches, reserves
Web shop -> Reservation service : creates
Till system -> Stock adapter : file every 15 min
Stock adapter -> Reservation service : clean stock
Reservation service -> Staff list : prepare order
Branch staff -> Staff list : confirm, hand over
Reservation service -> Email service : code to customer

## TEXT Level 3: Advanced
The parts of a solution differ in how freely you can shape them. You can change your own service daily, a bought product by its settings, and the old till system not at all. Put the complicated logic where you are free, and keep the connections to rigid systems thin.

Most errors arise between the systems and not in them. Two systems may both work correctly and still have a different idea of what "stock" means: with or without the plants that are already reserved? So spend more time on borders than on boxes.

A design is finished when the builders can start and the buyer can decide. More detail costs time and is overtaken by reality.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Which ways are there, and which do we recommend? | Solution options |
| How do I show the solution to different people? | Diagrams |
| How do the systems exchange data safely? | Integration |
| How good must it be, and how do we reach that? | Quality attributes |

## TEXT Level 4: Architect
A solutions architect works for a customer or a department, but the solution lives in a larger landscape. Check early whether it fits the standards of the company, whether something similar exists already, and who will run it. An exception may be right, but it should be one on purpose.

Think in stages. The final picture may need two years. What counts is that each stage is usable by itself, and that the project could stop after each one without leaving ruins.

## TEXT A design decision
Where should reservations be stored? Option one: in the till system, by an extension from its supplier. Option two: in a small service of its own. Option three: in the web shop.

You recommend option two. The supplier of the till system needs four months for each change. The web shop is a bought product that will be replaced in three years. Reservations are the heart of the new process, so they belong in a part that the customer controls. The price is one more system to run. If the shop product already had a good function for collection in a branch, option three would be the better choice.

## LIST Common mistakes
- Only one option in the document. The customer cannot decide, only agree. Show real alternatives.
- Drawing boxes and forgetting the arrows. The effort lies in the connections. Specify them.
- Quality goals as a closing chapter with fine words. Nothing in the design serves them. Say for each how it is reached.
- Designing everything in detail before the first test. The basic assumption is wrong. Test the riskiest point first.

## LIST Remember
- The solution is the whole process, not one program.
- Compare options before you go into detail.
- Most problems live between the systems.
- Keep complicated logic where you are free to change it.
- Every stage must be useful by itself.
- Enough design is when others can build and decide.

# Subtopic: Solution options

# Lesson

## TEXT Big picture
Solution options are different ways to reach the same goal, laid side by side so that somebody can choose with open eyes. Without them, the first idea usually wins, or the idea of the person with the highest rank. Later nobody can say why it was chosen. Comparing options costs a few days. It prevents a decision worth years from being taken by accident, and it makes the decision last, because the reasons are known.

## TEXT Level 1: Basics
You need to get from Cologne to Munich. There is the train, the car and the plane. None is simply the best. It depends on whether you want to work on the way, carry luggage, or save money. If you first say what matters to you, the choice is easy. If you do not, you argue about trains.

The same holds for solutions: first the criteria, then the options, then the choice.

Our example is online ordering with collection for 40 garden centres.

## TABLE Key terms
| Term | Meaning | Small example |
| Option | A way that really could be chosen | Extend the present shop |
| Criterion | What you judge by | Ready before 1 March |
| Knock-out criterion | If not met, the option is out | Data stays in the EU |
| Weighting | How important a criterion is | Date 30, cost 20 |
| Baseline | Doing nothing, or as little as possible | Go on by telephone |
| Recommendation | Your choice, with reasons and doubts | Option B |
| Reversibility | How easily it can be undone | Contract with 3 years' term |

## CODE First example
The smallest useful comparison. It contains the baseline, uses facts and not points, and each option has a disadvantage. The last line says what would change the choice.
```text
Goal: customers reserve plants online, start before 1 March

                    A: telephone   B: module of      C: own small
                       as today       the shop          service
------------------  -------------  ----------------  ----------------
Ready by            now            January           February
Cost, 3 years       staff time     about 60,000      about 110,000
Fits our process    poorly         about 70%         fully
Largest drawback    does not grow  no staff list     we must run it

Recommendation: C, because the staff list decides the benefit.
We would take B if the supplier added a staff list by December.
```

## STEPS Level 2: Working knowledge
How to work out options:
1. Write the goal in one sentence, without a solution in it.
2. Collect criteria with the stakeholders, and have them weighted before the options are known.
3. Set the knock-out criteria, such as law or the latest date.
4. Look for options in different directions: do nothing, change the process, use what is there, buy, build, combine.
5. Drop the impossible ones, and note why in one line.
6. Work out two to four to the same depth.
7. Compare with facts and ranges, and name the uncertain figures.
8. Recommend one, and say what speaks against it and when you would choose differently.

## DIAGRAM From goal to recommendation
Goal -> Criteria : with stakeholders
Goal -> Many ideas : different directions
Criteria -> Knock-out check : must be met
Many ideas -> Knock-out check : 6 to 10 ideas
Knock-out check -> Comparison : 2 to 4 remain
Criteria -> Comparison : weighted
Comparison -> Recommendation : with doubts

## TEXT Level 3: Advanced
Points and weights look exact, but they are opinions in the form of numbers. Whoever knows the wanted result can move the weights until it comes out. Two things help. Fix the weights before the options are rated. And test how sensitive the result is: if the winner changes when one weight moves from 20 to 25, there is no clear winner, and you should say so.

Fair options are of the same kind. Do not compare a finished product with a sketch in which all difficulties are missing. The option you know best always looks more complicated, because you know its problems.

Watch for the straw man: an option that nobody could want, placed there to make the favourite shine. Experienced readers notice it at once.

Uncertainty can be bought down. If two options depend on one unknown, for example the speed of an interface, a trial of three days is cheaper than three weeks of discussion. And if an option is easy to undo, you can decide quickly. Spend the time on decisions that bind you for years.

## CODE Production example
An experienced architect checks whether the result is stable before presenting it. This small program shifts each weight by up to 30 percent, at random, 10,000 times, and counts how often each option wins. It is better than a table with one total, because it shows whether the recommendation stands or merely happens to be ahead.
```python
import random

weights = {"date": 30, "cost": 20, "fit": 35, "operation": 15}
scores = {  # 1 = poor, 5 = very good
    "B: shop module": {"date": 5, "cost": 4, "fit": 2, "operation": 5},
    "C: own service": {"date": 4, "cost": 3, "fit": 5, "operation": 2},
}


def total(option, used):
    return sum(used[name] * scores[option][name] for name in used) / sum(used.values())


for option in scores:
    print(f"{option}: {total(option, weights):.2f}")

random.seed(1)
wins = dict.fromkeys(scores, 0)
for _ in range(10_000):
    shifted = {name: value * random.uniform(0.7, 1.3) for name, value in weights.items()}
    wins[max(scores, key=lambda option: total(option, shifted))] += 1

for option, count in wins.items():
    print(f"{option} wins in {count / 100:.0f}% of the cases")
```

## TABLE This or that
| Aspect | Table with facts | Weighted points | Trial of two options | Gut feeling of an expert |
| Strength | Honest, quick to read | Many criteria at once | Real knowledge | Very fast |
| Weakness | Reader must weigh | False exactness | Costs time and money | Cannot be explained |
| Good for | Most decisions | Tenders, many voters | One decisive unknown | Small choices that can be undone |
| Choose when | 2 to 4 options | Rules demand it | Facts are missing | A mistake is cheap |

## TEXT Level 4: Architect
The most valuable option is often one between the obvious ones. Buy the standard part and build only the piece that makes the difference. Or begin with the module and replace it later behind an interface of your own. So do not only ask "A or B?" but also "what would combine the best of both?".

Options also have a time value. A choice that keeps later ways open is worth something, even if it costs a little more today. A contract for one year may be better than a cheaper one for five when the business is changing. But an open door that nobody will use is waste.

Be clear about your role. You recommend, the customer decides. If the customer chooses another option, you support it, after having stated your doubts clearly and in writing. If you believe that the choice will do serious harm, say it openly to the sponsor, once more and with reasons.

And look at your own interests. If your company earns money with one of the options, the customer should know it. A recommendation loses its value as soon as somebody suspects a commission behind it.

## DIAGRAM A combined option in stages
Shop product -> Own interface : catalog, basket
Own interface -> Reservation service : built by us
Reservation service -> Staff list : our difference
Reservation service -> Stock adapter : needs stock
Stock adapter -> Till system : stays until 2029
Shop product -> New shop in 3 years : can be replaced
New shop in 3 years -> Own interface : same connection

## TEXT A design decision
The comparison shows B with 3.75 points and C with 3.85. The sponsor asks: "So C?" You could simply say yes. Instead you show that the result is close, and that everything hangs on the criterion "fits our process".

So you propose a test: one branch works for a week with the module and a printed list, before the contract is signed. If the staff can work with it, B is enough and is cheaper to run. If they cannot, C is justified. The test costs a week. If the start had been only three weeks away, you would have chosen B without the test, because it is ready earlier and can be replaced later.

## LIST Common mistakes
- One real option and two straw men. The trust is gone when somebody notices. Show only options you could defend.
- Leaving out "do nothing". Nobody knows what the project is worth. Always include the baseline.
- Choosing criteria after the favourite is known. The comparison is decoration. Fix them before.
- Comparing only the price of purchase. Operation, training and exit are missing. Calculate over three to five years.
- No recommendation, "because the customer has to decide". The customer pays for your judgement. Give it, with your doubts.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why more than one option? | Better choice, known reasons, baseline |
| Working | How do you compare them? | Criteria first, knock-out, same depth, facts |
| Advanced | Two options are nearly equal | Sensitivity, trial, reversibility |
| Architect | The customer chooses the option you advised against | State doubts, record, support, protect against harm |

## LIST Remember
- Fix the criteria before the options.
- Always include doing nothing.
- Work out two to four options to the same depth.
- Points are opinions; test whether the result is stable.
- Decide quickly what can be undone.
- Look for the combination of two options.
- Recommend clearly, and name what speaks against it.

# Questions

## THEORY EASY
Why does "do nothing" belong in every comparison of options?
ANSWER: It is the yardstick. Only by comparison with the present state can you see what the other options are really worth, and what waiting costs. Sometimes it wins: the benefit is too small, or a change of the process is enough. It also protects against the question "why do we need this at all?", which will come at the latest when the money is approved.
WHY: Doing nothing has costs too, such as manual work, rising errors or the end of support. They must be stated as honestly as those of the other options.

## MULTIPLE_CHOICE MEDIUM
In a weighted comparison, option A wins with 3.9 points against 3.8. What should you do before recommending A?
OPTIONS:
(*) Check whether A still wins when weights and scores change a little
( ) Recommend A, since the calculation has decided it
( ) Raise the weights until the distance is larger
( ) Add further criteria until one option has a clear lead
ANSWER: The scores are estimates. If a small change turns the result around, the options are practically equal, and other reasons decide, such as how easily the choice can be undone, or a trial.
WHY: Changing weights or criteria afterwards to get a clearer result is manipulation, even with good intentions. A close result is useful information too.

## THEORY MEDIUM
What is a knock-out criterion, and how do you use it well?
ANSWER: It is a condition that must be met, or the option is out regardless of its other strengths, for example a legal rule or a latest date. It saves the work of examining impossible options in detail. I use few of them and ask for the source of each, because a wish that is declared a condition can exclude the best solution. For every option that drops out, I note the reason in one line.
WHY: In a mere points system, an option that breaks the law could win because it is cheap. That is why such conditions must not be compensated by points.

## THEORY MEDIUM
How does reversibility change the way you make a decision?
ANSWER: If a choice can be undone cheaply, I decide quickly with the knowledge available and learn from the result, for example with a library behind an interface or a contract that can be cancelled monthly. If it binds us for years, such as a data model used by partners or a five-year contract, I take more time, ask more people, and test the important assumptions. Often I can make a decision more reversible, for example with a short first term or a thin layer in between.
WHY: Many organisations treat all decisions alike: they discuss small ones for weeks and wave large ones through because the date is near.

## SCENARIO MEDIUM
The sponsor says: "I do not want options. Just tell me what we should do." How do you react?
ANSWER: I begin with the recommendation in two sentences, with the main reason and the price. Then I name in one more sentence what we decided against and why, and what would change my mind. The complete comparison is in the appendix. I ask only for the one decision that belongs to the sponsor, for example whether the earlier date is worth the higher cost.
WHY: The sponsor does not want fewer reasons but less effort. Without any alternative, they could not recognise later that they had a choice, and the first problem would be "your" decision.

## SCENARIO HARD
Your company sells product X. In your honest comparison, the competing product Y suits the customer better. What do you do?
ANSWER: I check the comparison first: are the criteria those of the customer, and is my knowledge of Y sound? If the result stands, I speak to my management before I speak to the customer. I explain that a wrong recommendation would lead to a failed project and damage our name. Possible ways are to deliver services around Y, to offer X for the part in which it is strong, or to withdraw. I do not present false facts to the customer. If they ask directly, I say which interests my company has.
WHY: A solutions architect lives on trust. Sales may emphasise strengths, but the technical comparison must be right, even if this costs an order.

## SCENARIO HARD
The customer chooses an option you have advised against. After four months, exactly the problem you predicted occurs. How do you act?
ANSWER: I do not say "I told you so". I describe the problem, its effect and the ways out from today's situation: limit the damage, repair within the present option, or change to another one, each with cost and time. The old record of the decision helps, because it contains the assumptions; we look at which one was wrong and use this for the next choice. If I had agreed on a trigger at the time, for example "if more than 5 percent of the orders fail, we decide anew", we follow it now.
WHY: The customer knows that you warned them. How you behave now decides whether they will listen to you next time.

## THEORY HARD
How do you compare options fairly when one is well known and the other is new to the team?
ANSWER: The known one looks complicated, because we know its problems; the new one looks simple, because we do not know them yet. I balance this by using the same questions for both: operation, failure, updates, limits, exit, cost over some years. For the new one I look for customers with a similar size and ask what surprised them. I set wider ranges for its effort and add time for learning. The decisive uncertainty is tested in a small trial with real data.
WHY: The opposite error exists too: teams overestimate what they know, because the effort of the daily workarounds has become invisible to them.

# Subtopic: Diagrams

# Lesson

## TEXT Big picture
Diagrams show in one view what would need many pages of text: which parts there are, how they are connected, and how something runs. For a solutions architect, they are the main tool for talking, because business, developers, operation and suppliers can all look at the same picture. Without them, each person has a different one in mind. The difficulty is not drawing but leaving out. A good diagram answers one question for one group of readers.

## TEXT Level 1: Basics
The plan of an underground railway shows lines and stations. It does not show true distances, streets or the depth of the tunnels. For the question "how do I get to the zoo?" it is perfect, because so much is missing.

A solution needs several such plans. One shows who uses it and which systems are near. One shows the parts. One shows how a reservation runs, step by step. One shows where everything stands.

Our example is online ordering with collection for 40 garden centres.

## TABLE Key terms
| Term | Meaning | Small example |
| Context diagram | The solution as one box with its neighbours | Shop, till system, email service |
| Building block view | The parts and their connections | Reservation service, adapter |
| Sequence diagram | Who calls whom, in time order | Reserve a plant |
| Deployment diagram | Which part runs where | Cloud region, branch tablet |
| Process diagram | Steps of people and systems | From order to hand-over |
| As-is and to-be | Present and future state | By telephone, online |
| Notation | The agreed meaning of the signs | C4, UML, BPMN |

## CODE First example
The process of a reservation as a sequence, in the text language PlantUML. You read it from top to bottom. The block "alt" is the important part: it shows what happens when the plant has already gone, and this question is missing in most first drafts.
```text
@startuml
actor Customer
participant "Web shop" as Shop
participant "Reservation service" as Reservations
participant "Staff list" as Staff

Customer -> Shop : reserve 2 lavender, Lakeside
Shop -> Reservations : create reservation
alt enough in stock
  Reservations -> Staff : prepare order
  Reservations --> Shop : confirmed, code 7K2P
  Shop --> Customer : show code
else already gone
  Reservations --> Shop : not available, nearest branch
  Shop --> Customer : offer other branch
end
@enduml
```

## STEPS Level 2: Working knowledge
Which diagram for which talk:
1. First talk with the sponsor: the process of today and tomorrow, side by side, without technology.
2. Agreeing on the border: the context diagram, with all neighbours and named arrows.
3. Talk with developers and suppliers: the building blocks, and one or two important sequences.
4. Talk with operation and security: where it runs, which networks, which data crosses which border.
5. Before each meeting, write the question that the picture answers as its title, for example "How does a reservation reach the branch?".
6. In the meeting, walk through it with one concrete case: "Mrs Weber reserves two lavender plants...".
7. Afterwards, change the picture at once, while everybody still remembers what was said.

## DIAGRAM Context of the solution
Customer -> Order and collect : reserves
Branch staff -> Order and collect : prepares, hands over
Head office -> Order and collect : maintains range
Till system -> Order and collect : stock every 15 min
Order and collect -> Email provider : sends codes
Order and collect -> Data warehouse : daily figures

## TEXT Level 3: Advanced
Many diagrams mix two things: data and control. An arrow from the till system to the solution may mean that stock flows in this direction, although the solution asks for it. This difference matters to the network team, because it decides which side opens the connection. Choose one meaning for all arrows, write it in the legend, and note the other where it matters.

The boring lines are the interesting ones. Ask of each arrow: who starts it, how often, what if it fails, who pays, who owns the format? If you cannot answer, you have found work and not a drawing error.

A picture can look more finished than it is. Clean boxes suggest decisions that nobody has made. Mark what is open, for example with a dashed frame or a question mark. In early talks, a sketch by hand is better, because people dare to change it.

Old and new state belong together in migrations. Show also the steps in between, since for months both worlds run side by side. The intermediate state is often more complicated than either, and it is the one that has to be operated.

## CODE Production example
An experienced architect keeps one model as text and creates several views from it, here with Structurizr. It is better than separate drawings: a part has one name everywhere, changes are visible in the review, and the context and container views cannot contradict each other.
```text
workspace "Order and collect" {
  model {
    customer = person "Customer"
    staff = person "Branch staff"
    till = softwareSystem "Till system" "Stays until 2029" "Existing"
    email = softwareSystem "Email provider" "" "Existing"

    collect = softwareSystem "Order and collect" {
      shop = container "Web shop" "Search and reserve" "Bought product"
      reservations = container "Reservation service" "Rules, codes" "Java"
      adapter = container "Stock adapter" "Translates till files" "Java"
      staffList = container "Staff list" "Prepare, hand over" "Web app, tablet"
      database = container "Database" "Reservations, stock" "PostgreSQL" "Database"
    }

    customer -> shop "reserves plants"
    shop -> reservations "creates reservation" "HTTPS"
    staff -> staffList "confirms, hands over"
    staffList -> reservations "reads and updates" "HTTPS"
    till -> adapter "delivers stock every 15 min" "SFTP, CSV"
    adapter -> database "writes stock"
    reservations -> database "reads and writes"
    reservations -> email "sends code" "HTTPS"
  }
  views {
    systemContext collect { include * }
    container collect { include * }
  }
}
```

## TABLE This or that
| Aspect | C4 | UML | BPMN | ArchiMate |
| Shows best | Software and its parts | Details, sequences, states | Business processes | The whole company |
| Easy to read for | Almost everyone | Developers | Business departments | Enterprise architects |
| Effort to learn | An hour | Days | A day | Several days |
| Choose when | Explaining a solution | Clarifying one process exactly | Agreeing on work steps | Connecting strategy and systems |

## TEXT Level 4: Architect
In a project with several suppliers, the diagram becomes a border. A line between two boxes separates two contracts. Colour the boxes by who is responsible, and each arrow between two colours is a point at which something can fall between two stools. This picture prevents more trouble than any text of a contract.

Pictures influence what is discussed. A sponsor who sees a box "till system" in the same size as "email" will not guess that half of the cost lies there. Show what matters: size, colour or a number for effort or risk.

A set of about five pictures is enough for most solutions: context, building blocks, one or two sequences, distribution, and the way from old to new. If you need twenty, the solution is perhaps too complicated, or the pictures serve you and not the reader.

After the project, few will survive. The context and the building blocks should be kept true, since operation needs them. The others may be marked as "state at the start" and be left to history. An honest date is better than a promise to maintain everything.

## DIAGRAM Responsibilities at the borders
Shop supplier -> Web shop : responsible
Project team -> Reservation service : responsible
Project team -> Stock adapter : responsible
Till supplier -> Till system : responsible
Web shop -> Reservation service : contract border 1
Till system -> Stock adapter : contract border 2
Head office IT -> Reservation service : runs from March

## TEXT A design decision
For the steering group you need to show the solution in ten minutes. Option one: the detailed diagram with 30 boxes. Option two: only text and figures. Option three: two process pictures side by side, today and in future, with three red marks where something is still open.

You take option three. The members decide about process, money and risk and not about services. The three marks lead the talk to where you need a decision. The detailed diagram stays in the appendix for the head of IT, who gets a separate appointment. If the steering group consisted mainly of technicians, the building blocks would have been the right picture.

## LIST Common mistakes
- One picture for all readers. Some see too much, others too little. Draw per question.
- Only the good case. The hard questions are missing. Add at least one failure to each sequence.
- Arrows with two meanings. The network team opens the wrong direction. Define it in the legend.
- Products instead of tasks in the boxes: "Kafka", "S3". Business readers understand nothing. Write the task first, then the product.
- Showing the final state and hiding the months in between. The transition is unplanned. Draw the intermediate steps.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which diagrams do you know? | Context, parts, sequence, distribution, their purpose |
| Working | Draw a solution for ordering and collecting | Border, neighbours, named arrows, a failure |
| Advanced | How do you show a migration? | Old, steps in between, new, what runs in parallel |
| Architect | A picture for project with four suppliers | Responsibility by colour, borders, owner of each interface |

## LIST Remember
- Title every diagram with the question it answers.
- Draw for one group of readers.
- Say what an arrow means.
- Walk through it with one real case.
- Show at least one failure.
- Mark what is still open.
- Keep few pictures, and keep these true.

# Questions

## THEORY EASY
What does a context diagram show, and why do you begin with it?
ANSWER: It shows the solution as a single box, with the people who use it and the systems it is connected to. The inside is left out on purpose. It clarifies the border: what belongs to us, what do others deliver, who has to be asked? Everybody understands it, so it is suitable for the first agreement with business and suppliers.
WHY: Forgotten neighbours are among the most expensive surprises. When everyone looks at the same picture, somebody often says: "and where is the bookkeeping?"

## MULTIPLE_CHOICE EASY
You want to clarify in which order shop, reservation service and email provider call each other when a reservation fails. Which diagram fits best?
OPTIONS:
( ) Context diagram
( ) Deployment diagram
(*) Sequence diagram
( ) Organisation chart
ANSWER: A sequence diagram shows the calls in the order of time and can show different courses, such as success and failure.
WHY: The context diagram shows who is connected with whom, the deployment diagram where something runs. Neither says anything about order.

## THEORY MEDIUM
Why should you agree on what an arrow means, and which meanings are common?
ANSWER: Common meanings are: data flows in this direction, this part calls that one, or this part depends on that one. They can be opposite. If our adapter fetches a file from the till system, the data flows to us, but we open the connection. For firewall rules the caller matters, for data protection the flow of the data. So I choose one meaning per diagram, write it into the legend and label each arrow with a verb.
WHY: Such misunderstandings are noticed late, because everyone nods at the picture. They show when the connection does not work on the day of the test.

## THEORY MEDIUM
What is the use of an as-is diagram when the old system will be replaced anyway?
ANSWER: It shows what the new solution has to take over: neighbours, data flows, manual steps and special ways that nobody mentions. It makes the benefit visible when old and new are placed side by side. And it is the starting point for the transition, during which parts of the old world go on running. I keep it rough and go into detail only where something will be connected or replaced.
WHY: The opposite mistake is common as well: months go into a complete survey of the old world. The question "what does the new solution need to know about it?" limits the effort.

## SCENARIO MEDIUM
In a workshop, the participants discuss colours and the position of boxes in your diagram and not the solution. What do you do?
ANSWER: The picture looks finished, so people look for details. I put it aside and go to the whiteboard. There I draw the core by hand and tell one concrete case: "Mrs Weber reserves on Saturday at nine." At each step I ask who does what and what can go wrong. The participants get the pen. Remarks about the form are collected separately. For the next time I prepare a rough sketch with open points clearly marked, and one question for the workshop.
WHY: People comment on what they are shown. If you want to talk about responsibilities, the picture must have a gap there.

## SCENARIO HARD
Four suppliers work on one solution. After three months it turns out that nobody feels responsible for monitoring the interfaces. How could a diagram have prevented this, and how do you go on?
ANSWER: A building block view in which each box and each arrow has the colour of the responsible party would have shown it: the arrows between two colours would have had none. I draw this picture now, with everybody at one table, and go through each border: who delivers, who checks, who notices a failure, who repairs, who pays? The results go into the contracts or an agreement on operation. For monitoring I propose one party for the whole chain, preferably the one who runs it later, while each supplier delivers measurements for its own part.
WHY: Everyone optimises their own box. The solutions architect is often the only one who is responsible for the arrows.

## THEORY HARD
How do you choose the level of detail for a solution design document?
ANSWER: I ask who has to decide or start work with it, and what they need. For the approval: goal, border, options, cost, risks. For the builders: the parts, the interfaces in detail, quality goals and important sequences, but not the inside of each part, which the team designs itself. For operation: distribution, dependencies, data, failure. Whatever nobody needs is left out. I go deeper where something is expensive to change, new, or lies between two parties.
WHY: Detail gives a feeling of safety but takes away freedom from the team and becomes out of date. Missing detail at interfaces, on the other hand, always comes back as an error.

## SCENARIO HARD
You take over a running project. There are 60 diagrams of three years that contradict each other. Developers say that none is right. How do you proceed?
ANSWER: I do not repair all 60. With two developers and somebody from operation, I draw the present state in half a day: context, parts and distribution, checked against the running system, for example the list of running services and the open connections. This becomes the only valid set, with date and owner, next to the code. I look through the old ones quickly for reasons and decisions that are found nowhere else, and move these into decision records. The rest goes into an archive that is clearly marked as out of date. New pictures arise only when somebody has a question.
WHY: Contradictory documents cost more than missing ones, because everyone believes a different one. A small true set wins the trust back.

# Subtopic: Integration

# Lesson

## TEXT Big picture
Integration means connecting systems so that a process runs through all of them: the order from the shop reaches the branch, the sale reaches the bookkeeping. Without it, people type data from one screen into another, with delays and errors. The first companies connected each system directly with each other, and soon nobody understood the tangle. Today there are proven patterns. The choice depends less on the technology than on one question: who needs which data, how quickly, and what happens if it does not come?

## TEXT Level 1: Basics
Two offices want to exchange information. They can phone each other and wait for the answer. They can send letters that lie in the letter box until somebody has time. They can exchange a folder every evening. Or they can both look into the same filing cabinet, and quarrel as soon as one of them changes the order in it.

These are the four classic ways: call, message, file, shared database.

Our example is online ordering with collection for 40 garden centres. The stock comes from an old till system.

## TABLE Key terms
| Term | Meaning | Small example |
| Synchronous | The caller waits for the answer | Ask whether the plant is free |
| Asynchronous | The sender goes on working | Send the order to the branch |
| Batch | Many records at a fixed time | Stock file every 15 minutes |
| Adapter | Translates between two formats | Till code 0815 to lavender 2 l |
| Canonical model | A common format for all | "Product" with agreed fields |
| Reconciliation | Comparing both sides regularly | Sales here and there each night |
| Webhook | A call that reports an event | Payment provider says "paid" |

## CODE First example
A record of the stock file and the rules that belong to it. The rules are more important than the record. Without them, everybody would guess whether the 3 includes reserved plants, and what an empty field means.
```text
branch;article;quantity;counted_at
0017;0815-2L;3;2026-02-03T09:45:00+01:00

Rules
  quantity     pieces on the shelf, INCLUDING those already reserved
  missing row  the branch does not carry this article
  file         complete stock of one branch, replaces the last one
  name         stock_0017_20260203T094500.csv
  finished     only when stock_0017_20260203T094500.done exists
  late         older than 45 minutes: show "ask in the branch"
```

## STEPS Level 2: Working knowledge
How to design an interface between two systems:
1. Name the purpose: which step of the process needs it?
2. Clarify which side owns the data. Only this side changes it.
3. Ask how old the data may be. "Real time" is rarely necessary.
4. Choose the way: call, message, file or event.
5. Describe each field: meaning, unit, permitted values, what is missing means.
6. Agree on errors: what if the other side is down, sends twice, or sends nonsense?
7. Agree on security, amounts, times, and who is called at night.
8. Exchange a real record in the first weeks, not at the end.

## DIAGRAM The way of the stock
Till system -> File store : file every 15 min
File store -> Stock adapter : collects when done
Stock adapter -> Error folder : rejected lines
Stock adapter -> Reservation service : checked stock
Reservation service -> Web shop : stock minus reserved
Error folder -> Head office : daily report
Monitoring -> Stock adapter : file too old?

## TEXT Level 3: Advanced
Each interface has four typical failures. Nothing comes. It comes late. It comes twice. It comes wrong. Design an answer for each. In our example: no file for 45 minutes leads to an alarm, and the shop shows "ask in the branch". The same file again changes nothing, because it replaces the complete stock. A file with only a third of the usual lines is refused, because something is probably missing.

Complete files are robust, changes are quick. If you send only changes, a lost one stays wrong for ever. A common mixture sends changes during the day and the complete stock at night. With this, each error heals itself after a day at most.

Two systems never agree completely. So plan a reconciliation: both sides give their totals, and differences are shown to a person. This is not a sign of bad technology, but what bookkeeping has done for centuries.

Beware of loops. If the shop sends a change to the customer system, and that system reports a change back, the two may exchange the same record for ever. The rule that each field has only one owner prevents it.

Webhooks from outside must be checked: is the signature right, is it recent, have we processed this id before? Answer quickly, and do the work afterwards, because the sender gives up after a few seconds and tries again.

## CODE Production example
The adapter as an experienced engineer writes it. It is better than simply reading the file, because it refuses suspicious files as a whole, collects faulty lines instead of stopping, and replaces the stock of a branch in one transaction, so that nobody sees half of it.
```java
@Service
class StockImport {
    private static final double SMALLEST_SHARE = 0.5;
    private final StockRepository stock;
    private final ImportReport report;

    StockImport(StockRepository stock, ImportReport report) {
        this.stock = stock;
        this.report = report;
    }

    /** Replaces the stock of the branch. Reading the same file again changes nothing. */
    @Transactional
    public void replaceStock(String branch, Instant countedAt, List<String> lines) {
        if (!countedAt.isAfter(stock.lastCountedAt(branch))) {
            return; // the same file again, or an older one that came late
        }
        List<StockLine> valid = new ArrayList<>();
        for (String line : lines) {
            StockLine.parse(line).ifPresentOrElse(valid::add, () -> report.addRejected(branch, line));
        }
        int before = stock.countArticles(branch);
        if (valid.size() < before * SMALLEST_SHARE) {
            // Probably a broken export: keep the old stock and tell a person.
            report.refuseFile(branch, countedAt, valid.size(), before);
            return;
        }
        stock.replaceAll(branch, countedAt, valid);
    }
}
```

## TABLE This or that
| Aspect | Direct call (API) | Message or event | File | Shared database |
| Age of the data | Current | Seconds | Minutes to a day | Current |
| Other side is down | The process stops | Goes on later | Goes on later | Both are down |
| Coupling | Medium | Low | Low | Very high |
| Typical use | Check, reserve, pay | Inform several systems | Large amounts, old systems | Avoid between systems |
| Choose when | You need the answer now | Others should react | The old side can do nothing else | Only inside one system |

## TEXT Level 4: Architect
With five systems, direct connections are fine. With fifty, up to 1,225 pairs are possible, and nobody has the overview any more. Then a common way helps: an API gateway for calls, an event broker for messages, and an integration platform for the many small translations. But keep business rules out of the middle. In many companies, a central integration system became the place where all logic was hidden, and the team behind it became the bottleneck of the whole company.

A common format for the whole company sounds sensible and usually fails at the attempt to agree on one definition of "customer". It works better in small areas, for few central things, with a clear owner.

In solution projects, the interface is above all an agreement between people. The till supplier has its own dates and prices. Get a written specification with examples early, a test system, and a contact person. Plan twice the time you think is needed, because each question goes through two companies.

Consider the exit. If the till system is replaced in 2029, only the adapter should change. Therefore, its strange article codes must not travel any further into the solution.

## DIAGRAM Integration in the company
Web shop -> API gateway : needs answer now
API gateway -> Reservation service : check, reserve
Reservation service -> Event broker : reservation made
Event broker -> Staff list : prepare
Event broker -> Data warehouse : figures
Stock adapter -> Reservation service : stock
Till system -> Stock adapter : old format ends here
Nightly comparison -> Till system : totals
Nightly comparison -> Reservation service : totals

## TEXT A design decision
Customers should see the stock. Option one: ask the till system at each page view. Option two: take over the file every 15 minutes. Option three: have the supplier send an event for each sale.

You recommend option two. The till system was built for 200 tills and not for thousands of visitors; option one could stop the sale in the branches on a sunny Saturday. Option three would be the most accurate, but it costs a change by the supplier and four months. The file exists already. Because it can be 15 minutes old, scarce plants cannot be reserved, and staff confirm each order. If the branches had many scarce and expensive articles, the event would be worth its price.

## LIST Common mistakes
- Reading directly from the other system's database. With the next update everything breaks. Use an agreed interface.
- Asking for real time without need. It becomes expensive and fragile. Ask what a delay of 15 minutes would harm.
- Describing only the fields and not the meaning. Both sides build something else. Write down unit, meaning, and what empty means.
- No plan for the failure of the other side. Your system is down as well. Define what the user sees then.
- Testing with invented data only. Real data has umlauts, empty fields and duplicates. Exchange real records early.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Synchronous or asynchronous? | Waiting or not, example, effect of a failure |
| Working | What belongs in an interface description? | Owner, meaning, time, errors, security, contact |
| Advanced | How do you keep two systems equal? | One owner, repeatable imports, reconciliation |
| Architect | Fifty systems, each connected with each | Common ways, no logic in the middle, step by step |

## LIST Remember
- First ask who owns the data and how old it may be.
- Plan for nothing, late, twice and wrong.
- Describe the meaning, not only the fields.
- Repeating an import must do no harm.
- Compare both sides regularly.
- Keep foreign formats in an adapter.
- Exchange a real record in the first weeks.

# Questions

## THEORY EASY
Name the four classic ways to connect two systems, with one typical use for each.
ANSWER: A direct call, when the answer is needed at once, for example checking whether a plant is free. A message or event, when others should react without the sender waiting, for example "reservation made". A file, for large amounts or old systems, for example the stock every 15 minutes. A shared database, which is best avoided between systems, because each change of a table affects both.
WHY: None is out of date. A file with clear rules is often more robust than an interface that must always be available.

## MULTIPLE_CHOICE MEDIUM
Two systems both allow changing a customer's address and send their changes to each other. Which problem is most likely?
OPTIONS:
( ) The addresses take too much storage space
( ) The connection needs a larger bandwidth
(*) Changes overwrite each other or run back and forth
( ) One of the systems has to be switched off at night
ANSWER: Without a clear owner, both sides send, and the later change wins by chance. Each received change can also trigger a new one, so that a loop arises.
WHY: The solution is a decision about responsibility: one system owns the address, the other shows it and sends change requests there. Technical tricks with timestamps only hide the missing decision.

## THEORY MEDIUM
Complete data or only changes: what are the advantages and disadvantages for an interface?
ANSWER: The complete stock is simple and heals itself: an error disappears with the next delivery, and repeating it does no harm. But it is large and comes rarely. Changes are small and quick, but a lost, doubled or swapped one leaves an error that stays. A good combination: changes for speed, and a complete delivery at regular intervals as a correction. Changes then also need a running number, so that a gap is noticed.
WHY: Deletions are the usual trap. In a complete delivery, the missing record shows it; with changes, the deletion must be sent explicitly, and this is often forgotten.

## THEORY MEDIUM
What should happen when a system receives a webhook from a payment provider?
ANSWER: It checks the signature and the age of the message, stores it, and answers quickly with success. The real processing follows separately. It must recognise repetitions by the id of the event, because providers send again if they get no answer. The order is not guaranteed: "refunded" may arrive before "paid". For important steps, I ask the provider's API for the current state and do not rely on the content of the message alone.
WHY: If the work is done before the answer, slow processing leads to repeated deliveries and thus to more load. In addition, a daily comparison with the provider is needed, because webhooks can be lost altogether.

## SCENARIO MEDIUM
A supplier offers you direct read access to its database, "because an interface takes three months". How do you decide?
ANSWER: Direct access would be quick, but we would depend on tables that the supplier may change with each update, and we might slow down its system. I look for a middle way: a database view made for us, with fixed fields that the supplier guarantees, or a regular export. If there is no other way, I limit it: a read-only account on a copy, one single place in our solution that knows the tables, automatic tests after each update, and a written date for the real interface. The customer is told about this risk.
WHY: "For the time being" usually lasts for years. The adapter makes sure that the later change affects only one place.

## SCENARIO HARD
Every night, sales are transferred from the shop to the bookkeeping. At the end of the quarter, 214 sales are missing. How do you find the cause, and what do you change?
ANSWER: I compare both sides by sale number and look at what the missing ones have in common: a date, a branch, a payment type, special characters, an amount of zero? Then I follow one of them through the logs of all steps. Often it was refused, and nobody read the error list, or a run was interrupted and restarted at the wrong place. I transfer the 214 again with a repeatable import and have the bookkeeping confirm the totals. For the future: a daily comparison of number and total on both sides, refused records with an owner and an alarm, and a transfer that can be repeated without duplicates.
WHY: The real error is not the single lost record but that it took three months to notice. Every interface needs a control that is independent of the transfer itself.

## THEORY HARD
What speaks for and against a canonical data model for the whole company?
ANSWER: For it: each system translates only once, into the common format, and not once for each partner. With many systems, this saves many translations, and terms become clear. Against it: all must agree on one definition, although "customer" means different things to sales and bookkeeping. The model becomes large, full of optional fields, and each change affects everybody. I therefore use common formats for a limited area or for a few central things such as product and branch, with an owner and versions, and otherwise let each system publish its own well-described format.
WHY: The attempt to describe the whole company in one model often takes years and is out of date when it is finished.

## CODE_OUTPUT MEDIUM
The stock on the shelf includes reserved plants. What does this Python program print, and which error in the interface description would lead to a different result?

```python
stock = {"lavender": 3, "rose": 1, "olive": 0}
reserved = {"lavender": 2, "rose": 1}

for article, quantity in stock.items():
    free = max(quantity - reserved.get(article, 0), 0)
    print(article, free)
```
ANSWER: It prints `lavender 1`, `rose 0` and `olive 0`, each on its own line. If the description did not say that reserved plants are included in the stock, a developer might show the quantity directly. The shop would then offer 3 lavender plants and 1 rose, although only 1 lavender is free.
WHY: `max` prevents negative values when more was reserved than is there, for example after a sale at the till. Such cases should also be reported, because a customer will not get their plant.

# Subtopic: Quality attributes

# Lesson

## TEXT Big picture
Quality attributes say how well a solution must do its work: how fast, how reliable, how secure, how easy to use and to run. For a solutions architect, they are above all something to be agreed and paid for. Two solutions with the same functions can differ in price by a factor of ten, because one may be down for a day and the other may not. If these goals are missing in the agreement, each side assumes its own, and the quarrel comes during acceptance or after the first failure.

## TEXT Level 1: Basics
A tent and a house both keep out the rain. For a weekend, the tent is right; for a family in winter, it is not. Nobody would say that the tent is a bad house. It has other goals and another price.

So ask: how long, how many, what may happen, and what may it cost? Then the choice between tent and house is easy.

Our example is online ordering with collection for 40 garden centres. Most orders come on sunny Saturdays in spring.

## TABLE Key terms
| Term | Meaning | Small example |
| Availability | Share of time in which it can be used | 99.5% from 7:00 to 22:00 |
| Performance | How quickly it answers under load | 2 seconds at the peak |
| Usability | How easily people reach their goal | Hand-over learned in 10 minutes |
| Security | Protection against misuse | Only staff see names |
| Maintainability | How easily it is changed | New branch in a day, without code |
| Service level | An agreed value with a measurement | Reaction within 1 hour |
| Budget per step | Share of a goal for each part | Adapter: 200 ms of 2 seconds |

## CODE First example
A quality goal as it can stand in a contract. It names the situation, the value, the place of measuring, and what does not count. The last line shows what the goal is worth to the customer.
```text
Goal:      Reservations are possible on peak days.
Situation: Saturday in April, 9:00 to 13:00, 40 reservations per minute
Value:     95% are confirmed within 3 seconds, at most 0.5% fail
Measured:  at the entrance of our solution, every minute
Not included: slow mobile networks, failure of the till system
             longer than 45 minutes
Worth:     about 30% of the yearly orders come on 10 such days
```

## STEPS Level 2: Working knowledge
From the talk to the agreed goal:
1. Choose the qualities that matter for this process. Usually there are four to six.
2. Ask about situations: the worst day, a failure, a new employee, a thief.
3. Offer two or three levels with a price, not an open question.
4. Agree on one value for each, with place and time of measuring.
5. Divide it among the parts and suppliers: who may use how much of it?
6. Say in the design which measure reaches it.
7. Test it before acceptance, under realistic conditions.
8. Measure it in operation, and report it.

## DIAGRAM A goal divided among parts
Peak day goal: 3 seconds -> Web shop : 1.2 seconds
Peak day goal: 3 seconds -> Reservation service : 0.8 seconds
Peak day goal: 3 seconds -> Reserve : 1.0 seconds
Reservation service -> Database : 0.2 seconds
Reservation service -> Email provider : not waited for
Web shop -> Shop supplier : in the contract

## TEXT Level 3: Advanced
A chain is only as strong as the parts that it really needs. If the shop reaches 99.5 percent, our service 99.9 and the cloud 99.95, and all three are needed, then about 99.35 percent remains. Whoever promises the customer 99.5 has already lost. You can improve parts, make one unnecessary for the process, or promise less.

Bought products bring their quality along. You cannot improve it, only choose it or work around it. So ask suppliers for measured values and for the contract, and not for the word in the brochure. "99.9 percent" there may exclude planned maintenance of eight hours a month.

Goals influence each other. If each staff member must log in with a second factor for each hand-over, the queue grows on Saturday. If all data must be deleted after a week, nobody can answer a complaint in the third week. Discuss such pairs together, or each department will demand its own maximum.

Availability has a calendar. 99.5 percent allows about 3.6 hours a month. For a garden centre, three hours in a November night are unimportant and three hours on the first warm Saturday are a disaster. Agree on times and not only on percent.

## CODE Production example
An experienced architect calculates the chain before promising anything. It is better than relying on single values, because it shows what the customer really gets, and which improvement brings most. The program compares three ways.
```python
def chain(*parts):
    """All parts are needed, and they fail independently."""
    result = 1.0
    for part in parts:
        result *= part
    return result


def redundant(part, copies):
    """One working copy is enough; optimistic, because copies share causes."""
    return 1 - (1 - part) ** copies


def hours_down(availability, days=30):
    return (1 - availability) * days * 24


shop, service, cloud = 0.995, 0.999, 0.9995
ways = {
    "as offered": chain(shop, service, cloud),
    "second copy of our service": chain(shop, redundant(service, 2), cloud),
    "reserve without the shop": chain(service, cloud),
}
for name, value in ways.items():
    print(f"{name}: {value:.3%}, about {hours_down(value):.1f} hours a month")
```

## TABLE This or that
| Aspect | Basic | Raised | High |
| Availability | 99% | 99.5 to 99.9% | 99.95% and more |
| Down per month, up to | 7.2 hours | 3.6 hours to 43 minutes | 22 minutes |
| Typical means | One system, backup | Two copies, monitoring | Several zones, automatic switch, night duty |
| Who is woken | Nobody until morning | On call at peak times | On call around the clock |
| Choose when | Internal tool | Shop, customer portal | Payment, emergency, production line |

## TEXT Level 4: Architect
Quality goals decide which options are possible at all, so they belong at the beginning. A solution for 99 percent cannot be turned into one for 99.99 by adding a server; it is a different solution with a different team.

Show the price of each step, and leave the decision to the business. "Raised costs 2,000 a month more and saves about three hours of failure" is a sentence with which somebody can decide. "We recommend high availability" is not.

Put goals into the contracts of all parties involved. If your customer has a promise from you, but you have none from the shop supplier, you carry the difference. Pay attention to what happens if a goal is missed. A refund of 5 percent of the fee does not cover a lost Saturday; the real protection is the design.

Plan the acceptance together with the goal. Who produces the load of a Saturday in April in February? Which failures are practised? If nobody can test it, it is not a goal but a hope. And after the start, somebody must look at the figures. Agree on who does this, and what happens if they get worse slowly.

## DIAGRAM Goals across several contracts
Customer -> Our company : 99.3% promised
Our company -> Shop supplier : 99.5% in contract
Our company -> Cloud provider : 99.95% in contract
Our company -> Email provider : not critical
Our company -> Monthly report : measured values
Monthly report -> Customer : shows goals
Till supplier -> Customer : own contract

## TEXT A design decision
The sponsor wants 99.9 percent, and the shop product offers only 99.5. Option one: promise 99.9 and hope. Option two: take another shop at three times the price. Option three: promise 99.3 for the whole, but build a simple reserve page that can take reservations when the shop is down.

You recommend option three. The reserve page uses only our own service, shows the 200 plants without pictures, and is switched on at peak times if the shop fails. It covers the case that really hurts at a small part of the price. The measured figure for the shop stays at 99.5, and this is stated openly. If the shop were the main business with sales around the clock, option two would be reasonable.

## LIST Common mistakes
- Goals copied from the last project. They are too expensive or too weak. Ask what a failure costs here.
- Promising more than the suppliers together deliver. You carry the gap. Calculate the chain.
- Percent without time and place of measuring. Both sides measure something else. Write down both.
- Quality goals without a measure in the design. They stay words. Name for each what reaches it.
- Testing only the functions at acceptance. The first real peak becomes the test. Plan load and failure tests.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Name quality attributes of a solution | Four to six with examples, not only speed |
| Working | How do you agree on them with a customer? | Situations, levels with price, measuring |
| Advanced | Three parts with 99.5% each. What remains? | Multiplication, about 98.5%, ways out |
| Architect | The customer wants everything at the highest level | Cost of failure, difference per process, decision |

## LIST Remember
- Quality goals are agreed and paid for like functions.
- Ask about the worst day.
- Offer levels with a price.
- Needed parts multiply their failures.
- Divide a goal among the parts and contracts.
- A goal without a test is a hope.
- Make sure that somebody looks at the figures afterwards.

# Questions

## THEORY EASY
Why is it not enough to agree on "99.5 percent availability" with a customer?
ANSWER: It must also be clear when and where it is measured, what counts as a failure, and what is excluded, such as planned maintenance. 99.5 percent allows about 3.6 hours a month. In a November night these are unimportant; on the busiest Saturday they are a disaster. So I agree on operating hours, peak times, place of measuring and the reaction to a failure as well.
WHY: Without this information, both sides can be right with different figures. Many supplier contracts exclude maintenance and count a failure only from the time of the report.

## MULTIPLE_CHOICE MEDIUM
A process needs three independent systems, each with 99.5 percent availability. What can you expect for the process, at most?
OPTIONS:
( ) About 99.5 percent
(*) About 98.5 percent
( ) About 99.9 percent
( ) About 95 percent
ANSWER: All three must work at the same time: 0.995 × 0.995 × 0.995 is about 0.985. That is around 11 hours a month in which the process may fail.
WHY: Improvement is possible by making one system unnecessary for the process, for example with a stored copy of its data, or by accepting the order and finishing it later.

## THEORY MEDIUM
How do you divide a response time goal among several parts of a solution?
ANSWER: I follow the path of one request and write down each step. Steps that nobody has to wait for, such as sending an email, are taken out. The rest gets a share of the total time, based on measurements or experience, and about a quarter remains as a reserve. Each part and supplier gets its share as a goal of its own and measures it. If the sum does not fit, I change the course: calls in parallel, stored data, or a later step.
WHY: Percentiles cannot simply be added: if each of three steps meets its p95, the total can still be worse or better. The division is a tool for planning; what counts in the end is the measurement of the whole path.

## THEORY MEDIUM
Which quality attributes do customers often forget, and how do you bring them up?
ANSWER: Often forgotten are operability (how do we notice an error, who corrects data?), maintainability (what does a new branch cost?), accessibility, retention and deletion of data, and the way out (how do we get our data back?). I bring them up with situations: "A code does not work at the counter; what does the staff do?" or "In five years you want to change the product; what then?". The answers become goals with values.
WHY: These qualities do not show in a demonstration, but they decide the costs of the following years. Accessibility is also required by law in many cases.

## SCENARIO MEDIUM
The customer wants the highest level for everything: 99.99 percent, half a second, full offline operation. The budget is small. How do you conduct the talk?
ANSWER: I go through the process step by step and ask for each what a failure of an hour would cost and what people would do. Reserving on a Saturday is important; changing the range of products is not. Then I show three levels with prices and what each means in practice. Usually it turns out that one or two steps need a high level, and the rest a normal one. For the expensive wishes I look for simpler ways: a printed list in the morning instead of full offline operation. The sponsor decides on the levels, and we write them down per step.
WHY: "Everything at the highest level" is mostly an expression of uncertainty. With concrete consequences and prices, it turns into a sensible decision.

## SCENARIO HARD
At acceptance the solution meets all functions, but under load it needs 9 seconds instead of the agreed 3. The start is in two weeks. What do you propose?
ANSWER: First the facts: where are the 9 seconds spent, and from which load on? Often a single cause dominates, such as a missing index or a call that need not be waited for. In parallel I prepare the decision: which load is really expected in the first weeks? If the start is with three branches in February, 3 seconds may be reached at that load. Then a start with a limited number is possible, with a clear plan until the season and a measurement every day. If the problem lies in the structure, I say openly that two weeks are not enough, and propose a smaller start or a later date. The customer decides, with the open point in the acceptance record.
WHY: Hiding the result or changing the test until it fits would be the most expensive option. The deeper cause is that the first load test took place at the acceptance and not after the first thin version.

## THEORY HARD
How do you reach a quality goal when a bought product does not meet it?
ANSWER: I have five ways and examine them in this order. Lower the goal for the part of the process that uses the product, if the business can live with it. Separate it: store its data so that the process works without it for a while. Protect it: caching, limits, a queue in front. Bypass it in an emergency with a simple reserve. Or choose another product. I also talk to the supplier, since settings or a higher contract level sometimes help. The chosen way and what remains open go into the agreement.
WHY: You cannot improve the inside of a bought product. Two copies of it help only if it is built for that and the licence permits it.

## CODE_OUTPUT MEDIUM
What does this Python program print? The process needs the shop and at least one of the two copies of the service.

```python
shop = 0.99
service = 0.9
two_copies = 1 - (1 - service) ** 2
print(round(two_copies, 4))
print(round(shop * two_copies, 4))
print(round(shop * service, 4))
```
ANSWER: It prints `0.99`, `0.9801` and `0.891`. Two copies with 90 percent each fail together in only 1 percent of the cases. With the shop, the process reaches about 98 percent, and with one copy only about 89 percent.
WHY: The calculation assumes that the copies fail independently. In reality they share causes, such as the same faulty version, the same database or the same power supply. The real value is therefore lower.
