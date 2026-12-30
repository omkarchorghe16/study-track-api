# Topic: Communication

# Lesson

## TEXT Big picture
A solutions architect builds almost nothing alone. The work has an effect only if others understand it, decide on it, and carry it out as it was meant. So communication is not an addition to the technical work; it is the way in which the technical work reaches the world. Good solutions have failed because nobody understood the benefit, because the reasons were forgotten, because a doubt was not examined in time, or because the design was changed during the build and nobody noticed.

## TEXT Level 1: Basics
Think of a mountain guide. The guide explains the route before the start, so that everybody can say yes or no. The guide notes why the northern path was avoided. At an unsafe bridge, one person tests it first. And the guide goes along to the top, instead of handing out a map and staying in the valley.

These are the four parts of this topic: present, record, try out, accompany.

Our example is a chain of 40 garden centres. Customers reserve plants online and collect them in a branch.

## TABLE Key terms
| Term | Meaning | In the garden centre project |
| Audience | The people for whom something is meant | Sponsor, branches, developers |
| Key message | The one sentence that should remain | "Start with 3 branches in March" |
| Decision record | A decision with its reasons | Why reservations have their own service |
| Proof of concept | A small trial of an open question | Can the till system deliver in 15 minutes? |
| Deviation | The build differs from the design | Email is sent directly |
| Feedback | What comes back from practice | Staff need larger buttons |

## STEPS Level 2: Working knowledge
How the four parts work together in a project:
1. Find out which question could make the solution fail, and answer it with a small trial.
2. Prepare the decision with two or three options and a recommendation.
3. Present it so that the audience can decide.
4. Record the decision with its reasons on one page, on the same day.
5. Explain it to those who build, and ask what is missing.
6. Stay during the build: answer, look, adjust.
7. If something new is learned, decide again and record that too.

## DIAGRAM From question to built solution
Open question -> Trial : small, limited time
Trial -> Presentation : facts and options
Presentation -> Decision : by the sponsor
Decision -> Decision record : why, on one page
Decision record -> Build : explained to the team
Build -> Open question : something new learned
Build -> Solution in use : accompanied

## TEXT Level 3: Advanced
Everyone hears something else. If you say "we need asynchronous processing", the sponsor hears "more expensive", the branch hears nothing, and the developer thinks of a certain product. So let the others say in their own words what they have understood. It is the quickest test there is.

Bad news does not improve with time. If the trial shows that the stock figures are wrong, the sponsor should hear it on the same day, together with a proposal. People who bring problems early are trusted, even with difficult messages.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do I explain it so that a decision is made? | Presenting |
| How do we remember why we decided this way? | Decision records |
| How do I find out whether it can work at all? | Proof of concept |
| How does the design survive the build? | Delivery support |

## TEXT Level 4: Architect
With experience, the share of talking grows and that of drawing falls. The most effective sentence of a week may be a question in a corridor: "What happens if the file does not come?"

Adjust the effort to the weight of the matter. Not every decision needs slides, a trial and a record. A library that can be exchanged in a day is decided by the team. What binds the customer for years gets all four.

Make yourself less necessary. If every question goes through you, you are the bottleneck. Explain the reasons, so that others can decide in the same sense without you.

## TEXT A design decision
A developer finds that the till supplier also offers events, contrary to earlier information. Option one: change the plan at once. Option two: stay with the files, because it has been decided. Option three: a trial of two days, and then decide anew with the old record at hand.

You recommend option three. The old record says that files were chosen because events would have taken four months. This reason may no longer be true. The trial shows whether the events are reliable. Until then, everybody works on the parts that need both ways. If the change came two weeks before the start, you would stay with the files and note the idea for the next release.

## LIST Common mistakes
- Explaining the solution before the problem. Nobody knows what it is for. Begin with the need.
- Deciding by word of mouth. Three months later everyone remembers something else. One page on the same day is enough.
- Arguing for weeks about what a trial would show in two days. Try it out.
- Handing over the design and leaving. The reasons get lost. Stay close until the start.

## LIST Remember
- Start from the audience and not from the technology.
- One key message per conversation.
- Record the reason and not only the result.
- Replace opinions with small trials.
- Bring bad news early, with a proposal.
- Accompany the design until it is in use.

# Subtopic: Presenting

# Lesson

## TEXT Big picture
Presenting means conveying a solution to people so that they understand it and can act: decide, agree, build, or contradict. Many technical presentations fail although the content is right. They tell the history of the work in the order in which it was done, and the most important point comes on slide 27, when half of the audience has left. The people who decide have ten minutes and three other subjects on the same day. The better the presentation, the less it demands of them.

## TEXT Level 1: Basics
If a friend asks "is the film worth seeing?", you do not begin with the first scene. You say: "Yes, if you like quiet films, but it is long." After that you tell more, if they ask.

A good presentation works in the same way. First the answer, then the most important reasons, then details for those who want them.

Our example is online ordering with collection for 40 garden centres. The steering group is to decide on the start.

## TABLE Key terms
| Term | Meaning | Small example |
| Key message | The one sentence that should stay | "Start with 3 branches" |
| Pyramid principle | Answer first, then the reasons | Recommendation, 3 reasons, facts |
| Call to action | What you want from the audience | "Please decide on 240,000" |
| Storyline | The headings, read one after another | Need, options, proposal, step |
| Backup | Slides only for questions | Calculation, details |
| Pre-alignment | Talking to individuals beforehand | Call the head of finance |

## CODE First example
The storyline of a presentation of ten minutes. Each heading is a whole sentence with a statement and not a subject such as "Architecture". Whoever reads only the headings knows the content. The last one says what is to be decided.
```text
1. Every fifth customer drives to a branch in vain
2. Online reservation solves this, if the stock figures are checked
3. Of three ways, a small service beside the shop suits us best
4. We start with 3 branches in March and learn before the season
5. Most cases stay below 300,000 over three years
6. The largest risk is the till supplier; our remedy is ready
7. Please decide today: the budget, and the 3 branches

Backup: calculation, options in detail, data protection, schedule
```

## STEPS Level 2: Working knowledge
How to prepare a presentation:
1. Write down who will be there, what they know, and what worries them.
2. Complete the sentence: "After this, they should ..."
3. Write the key message in one sentence without technical terms.
4. Find three reasons, each with a fact or a short story.
5. Write the headings as sentences, and read them aloud one after another.
6. One statement per slide, one picture instead of many words.
7. Collect the ten most difficult questions, and prepare a short answer to each.
8. Speak beforehand with those whose agreement you need.
9. Practise aloud, with a clock. Plan a third of the time for questions.

## DIAGRAM Construction of a presentation
Recommendation -> Reason 1: benefit : because
Recommendation -> Reason 2: risk : because
Recommendation -> Reason 3: cost : because
Reason 1: benefit -> Fact: 1 in 5 in vain : proof
Reason 2: risk -> Fact: pilot : proof
Reason 3: cost -> Fact: 3-year range : proof
Recommendation -> Decision today : what we need

## TEXT Level 3: Advanced
The same solution needs several presentations. The sponsor wants to know what it brings, what it costs, and what can go wrong. The branch managers want to know what will be different on Monday. The developers want to know where the borders are and why. One set of slides for all three disappoints everyone.

Numbers need a comparison. "Response time 800 milliseconds" means nothing to most people. "Faster than our present shop, which takes three seconds" does. "0.5 percent failure" becomes "about three and a half hours a month".

Explain a trade-off with something the audience knows: "We can have the stock to the second or start in March. Not both. With 15 minutes' delay, about one in a hundred reservations goes wrong, and the staff call the customer." So the consequence is visible, and people can choose.

A question that sounds like an attack is often a worry. "Has anybody ever thought about data protection?" may mean "I am afraid of being held responsible." Repeat the question in calm words, answer briefly, and ask whether this answers it. If you do not know something, say so and name the day on which you will deliver the answer.

Live demonstrations convince more than slides, and fail more often. Prepare a recording as a reserve, use your own data and not that of customers, and show one single story.

## CODE Production example
An experienced architect prepares a decision paper of one page and sends it two days ahead. It is better than slides alone, because the participants come prepared, the discussion begins with the open points, and the decision can be found later. The meeting starts with five quiet minutes for reading.
```markdown
# Decision: start of online reservation          Steering group, 12 January

**We recommend** starting on 1 March with 3 branches, with a budget of
300,000 over 3 years.

**Why**
- About 1 in 5 customers drives in vain (survey in 5 branches, 412 people).
- The trial with the till system worked: 98% of files within 15 minutes.
- With 3 branches, an error affects few people before the season.

**What we considered**
| Way                          | Over 3 years     | Start    | Main drawback     |
| Own service (recommended)    | 240,000-300,000  | 1 March  | We must run it    |
| Module of the shop           | 150,000-190,000  | January  | No staff list     |
| Do nothing                   | staff time       | -        | Customers go away |

**Largest risk:** stock figures are only 81% right.
Remedy: staff confirm each order within one hour.

**Please decide:** 1. the budget   2. the branches Lakeside, Mill, North

Still open: who runs it on Saturdays (proposal on 26 January)
```

## TABLE This or that
| Aspect | One-page paper | Slides | Whiteboard | Demonstration |
| Good for | Decisions, absent people | Larger groups | Working out together | Showing the benefit |
| Weak at | Emotion | Depth, reading later | Large groups | Reasons, cost |
| Preparation | High | Medium to high | Low | High |
| Choose when | A decision is needed | Many should hear the same | The solution is still open | Doubt that it works |

## TEXT Level 4: Architect
The decision often falls before the meeting. Speak beforehand with each person who can say no. Ask what they would need in order to agree. Then there are no surprises in the meeting, and objections are already answered in the paper. This is not a trick but politeness: nobody likes to be surprised in front of others.

Say what speaks against your proposal before others do. "The weak point is that we must run it ourselves" makes you credible. Whoever shows only advantages is asked for the disadvantages, and then it looks as if they had been hidden.

Adapt to the culture. In some companies, people interrupt and contradict; in others they are silent and express their doubts afterwards in the corridor. Silence is not agreement. Ask directly: "What would have to happen for this to go wrong?" This question permits doubts.

And end with a clear state: what was decided, who does what by when, what is open? Say it aloud, and send it on the same day in five lines. A good meeting without this end is forgotten after a week.

## DIAGRAM One solution, three presentations
Solution -> For the sponsor : benefit, cost, risk
Solution -> For the branches : what changes on Monday
Solution -> For the developers : borders and reasons
For the sponsor -> Decision : budget
For the branches -> Taking part : pilot, feedback
For the developers -> Start of the build : open questions
Decision -> Start of the build : approval

## TEXT A design decision
You have 30 minutes in the steering group. Option one: 25 slides with the complete architecture. Option two: a short demonstration of the prototype and nothing else. Option three: one page to read, a demonstration of three minutes, and then 20 minutes of discussion.

You choose option three. The members decide about money and risk; 25 slides would leave no time for their questions. The demonstration shows that it is real, but it does not answer what it costs. The page also reaches the head of finance, who is absent. If the group met for the first time and did not know the need yet, you would use more time for the problem and ask for the decision only in the next meeting.

## LIST Common mistakes
- Telling the story in the order of the work. The most important thing comes too late. Begin with the recommendation.
- Headings such as "Architecture". They say nothing. Write a statement.
- Reading the slides aloud. People read faster than you speak. Show little and tell the rest.
- Technical terms to show competence. The audience feels stupid and says no. Use words that they use.
- No clear request at the end. Everyone found it interesting, and nothing happens. Say what must be decided.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you explain an API to a manager? | Comparison from daily life, benefit, check of understanding |
| Working | Present this solution in five minutes | Recommendation, three reasons, risk, request |
| Advanced | Somebody attacks you in the meeting | Stay calm, worry behind it, fact, follow-up |
| Architect | How do you win a divided steering group? | Talks beforehand, doubts named, options, small first step |

## LIST Remember
- The answer comes first.
- One key message, three reasons.
- Headings are statements.
- Numbers need a comparison.
- Name the weak point yourself.
- Speak beforehand with those who can say no.
- End with decision, person and date.

# Questions

## THEORY EASY
What does it mean to present "answer first", and why does it work well with managers?
ANSWER: You begin with the recommendation or the result and only then give the reasons and details. Managers have little time and want to know what is expected of them. If they know the conclusion, they can place each following fact. If they agree, the presentation can be shorter. If time runs out, the most important point has been said.
WHY: Engineers often tell in the order of their work: analysis, options, result. That is right for a report on research, but in a decision meeting it costs patience. With very bad news, one sentence of preparation may be sensible.

## MULTIPLE_CHOICE EASY
Which slide heading is the most helpful for a steering group?
OPTIONS:
(*) Starting with 3 branches limits the risk before the season
( ) Rollout
( ) Overview of the rollout architecture, part 2
( ) Rollout: details, figures and dependencies
ANSWER: It is a complete statement. Whoever reads only this sentence knows what is meant and why. The other headings name a subject and leave the conclusion to the reader.
WHY: A good test: read only the headings one after another. If they tell the whole story, the structure is right.

## THEORY MEDIUM
How do you explain a technical trade-off to people without technical knowledge?
ANSWER: I name what we gain and what we give up, both in consequences that they know from their daily work, and I use a number with a comparison. For example: "We can show the stock to the second, or we can start in March. With a delay of 15 minutes, about one in a hundred reservations goes wrong, and then the staff call the customer. Which matters more to you?" I leave out how it works technically, unless somebody asks. Then I have them say in their own words what they have understood.
WHY: The audience should be able to decide and not only to nod. A comparison from daily life helps, as long as it fits; if it limps, it leads to wrong conclusions.

## THEORY MEDIUM
Why do experienced architects talk to important participants before the decision meeting?
ANSWER: They learn of objections while there is still time to examine them. They can improve the proposal and take worries into account. Participants are not surprised in front of others and do not have to form an opinion within minutes. And it becomes clear who has which influence. In the meeting, one can then concentrate on the points that are really open.
WHY: It must not become a secret agreement that leaves others out. If something important changes because of such a talk, everybody should learn of it.

## SCENARIO MEDIUM
In the middle of your presentation the sponsor says: "I have to leave in five minutes. What do you need from me?" How do you react?
ANSWER: I skip the slides and say it in three sentences: what we recommend, what it costs, and which decision is needed today. Then the largest risk in one sentence, with our remedy. I ask: "What do you still need to be able to decide?" If the answer is possible at once, we decide and I repeat it aloud. If not, I agree on a short appointment on the same or next day and send the page. With the rest of the group I go on with the details.
WHY: Those who have prepared the key message can do this at any time. That is why the first slide should already contain recommendation, cost and request.

## SCENARIO HARD
In the meeting, the head of IT says in front of everyone: "This architecture is naive. It will collapse under load." What do you do?
ANSWER: I stay calm and take the content seriously: "Load is an important point. Which part worries you most?" Then I answer with facts: our estimate for the busiest Saturday, the result of the load test, the reserve. If they name something that we have not considered, I say so openly, write it down, and name a day for the answer. I do not start a long technical duel but offer a talk directly after the meeting. For the group I summarise: "The load was tested up to three times the expected peak. The point about the till system will be answered by Thursday."
WHY: Often there is another reason behind the sharp tone, such as not having been asked. This can be cleared up in private and not in front of others. The group judges not only the answer but also how one deals with criticism.

## THEORY HARD
How do you present bad news, for example a delay of six weeks?
ANSWER: Early, personally, and to the person responsible first, before it goes around. I say it in the first sentence, without a long introduction and without blaming anybody: "The start on 1 March is not possible; realistic is 12 April." Then the reason in two sentences, the effect on the business, and two or three ways, such as a smaller scope at the old date. I recommend one of them and say what I need for it. I also say how sure the new date is and how we will notice earlier next time.
WHY: Trust is lost less through the delay than through learning of it late or bit by bit. A new date that also fails does more harm than the first; so it should contain a reserve.

## SCENARIO HARD
You present to developers a design that they did not help to create. They cross their arms and say nothing. How do you proceed?
ANSWER: I stop presenting. I say what I notice, without reproach: "I have the impression that this does not convince you. What have we overlooked?" I tell which limits were fixed, such as the date and the till system, and which decisions are still open. Then I put aside the slides, and we go through a real case at the whiteboard, with the developers holding the pen. Suggestions that improve the design are adopted visibly and with their names. For the points that stay as they are, I explain the reason. For the next design, two of them are there from the beginning.
WHY: Silence usually means that people do not expect their opinion to change anything. A design that the team has helped to shape is built with care, even if it is not perfect.

# Subtopic: Decision records

# Lesson

## TEXT Big picture
In every project, dozens of important decisions are made: which supplier, which way of connecting, what is left out. After half a year, people still know what was decided, but no longer why. Then the same discussion starts again, or nobody dares to change something, although the reason has long gone. A decision record holds on a single page what was decided, by whom, why, and what was rejected. In solution projects it is also an agreement between customer, suppliers and team.

## TEXT Level 1: Basics
A family decides against a dog, because everyone is out all day. Two years later, one parent works at home, and the question comes up again. If they remember the reason, the talk is short: "The reason has gone, so let us think again." If they remember only "we do not want a dog", there will be an argument.

The reason is more valuable than the result.

Our example is online ordering with collection for 40 garden centres, with a customer, a project team and three suppliers.

## TABLE Key terms
| Term | Meaning | Small example |
| Context | The situation that forces a decision | Till system delivers only files |
| Decision | What applies, in one sentence | We take over files every 15 minutes |
| Alternatives | What was examined and rejected | Ask directly, events |
| Consequences | What becomes easier and harder | Stock may be 15 minutes old |
| Status | Proposed, accepted, replaced | Accepted on 3 February |
| Decision log | The list of all decisions | 23 entries, newest first |
| Trigger | When we look at it again | Till system offers events |

## CODE First example
The log of a project as a simple list. It answers the question "was this ever decided?" within seconds. The column "look again when" is rare in practice and saves the most discussion.
```text
No.  Date    Decision                            Who          Look again when
---  ------  ----------------------------------  -----------  ----------------------
 7   03 Feb  Stock comes as a file every 15 min  IT, project  supplier offers events
 8   05 Feb  No customer account in release 1    Sponsor      more than 30% come back
 9   05 Feb  Payment stays in the branch         Sponsor      over 20% do not collect
10   11 Feb  Reservations in a service of        Architect,   shop product offers a
             our own                             IT           staff list
11   18 Feb  replaces 9: reminder on the day of  Sponsor      figures in June
             collection, payment still in branch
```

## STEPS Level 2: Working knowledge
How to work with decision records:
1. Write one if the decision is expensive to change, affects several parties, or was disputed.
2. Write it before the decision, as a proposal. It then serves as the paper for the meeting.
3. Describe the situation so that somebody who was not there understands it in two years.
4. Name the rejected ways, each with one honest sentence.
5. Write down the consequences, also the unpleasant ones.
6. Have those who must live with it read it.
7. After the decision: enter date and names, and put it where everybody finds it.
8. Do not change an accepted record. If the decision changes, write a new one that replaces it.

## DIAGRAM The life of a decision
Open question -> Proposal : one page
Proposal -> Comments : from those affected
Comments -> Decision : named person
Decision -> Accepted record : date, reasons
Accepted record -> Build and operation : is followed
Build and operation -> Trigger occurs : reason has gone
Trigger occurs -> New proposal : replaces the old

## TEXT Level 3: Advanced
Records in projects with several companies have an additional task: they are evidence. If the customer decided that customers pay in the branch, and later complains about uncollected plants, the record helps both sides to talk about facts. So the customer's decisions are confirmed by the customer, by name, and not only noted by you. Write in a neutral tone; a record that sounds like a defence poisons the relationship.

Distinguish who decides. Some decisions belong to the business: scope, date, accepted risks. Others belong to technology. If you decide business questions silently, because nobody answers, you carry the consequences later. Better: "Without an answer by Friday, we will go on with option B", in writing.

Decisions not to do something are the most important to record. In the code one can see what exists. One cannot see that something was left out on purpose. After a year, somebody thinks it was forgotten, and builds it.

Records become out of date through assumptions. "We expect 40 reservations per minute" was right in February. If it turns into 400, nobody opens the record. So it is good if the trigger is a figure that is measured anyway.

## CODE Production example
A record as an experienced architect writes it. It is better than the minutes of a meeting, because it can be understood by itself, gives the rejected ways a fair hearing, also names the disadvantages of the choice, and says when it should be examined again.
```markdown
# 10. Reservations are kept in a service of our own

Status: accepted, 11 February        Decided by: A. Berg (IT), project team
Asked before: shop supplier, branch Lakeside, data protection

## Situation
Customers reserve in the web shop, staff prepare the orders in the branch.
The shop product (contract until 2029) has no list for staff. The till
system can be changed only by its supplier, with about 4 months' notice.
Start is 1 March with 3 branches.

## Decision
We build a small service that owns reservations. Shop and staff tablet use
it through one interface. The shop keeps no reservations of its own.

## Rejected
- Extension of the shop product: cheaper at first (about 40,000 instead of
  70,000), but only for us, to be checked at each update, lost if we change.
- Extension of the till system: one system less, but not before June.

## Consequences
+ The staff list can be changed weekly, important during the pilot.
+ The shop can be replaced without touching the branches.
- One more system to run. Head office IT needs about 4 hours a month.
- If the service fails, nobody can reserve. See record 14 (reserve page).

## Look again when
the shop product offers a staff list as a standard function, or running it
takes more than 10 hours a month.
```

## TABLE This or that
| Aspect | Decision record | Minutes | Design document | Email |
| Contains | One decision and its reasons | Everything said | The whole solution | Something, somewhere |
| Is found after 2 years | Yes, by number | Rarely | Yes, if kept | No |
| Explains why | Yes | Sometimes | Often only the what | By chance |
| Effort | 30 to 60 minutes | Per meeting | Days | Minutes |
| Choose when | Expensive to change or disputed | Tasks and participants matter | An overview is needed | Never as the only place |

## TEXT Level 4: Architect
The process is worth more than the document. Whoever writes down a proposal notices gaps that nobody saw while talking. Whoever has to name rejected ways looks for them. Many bad decisions do not survive the attempt to describe them on one page.

Records make delegation possible. If the teams know the reasons, they can decide similar questions themselves. After a year, a new architect reads 30 pages in two hours and knows more than after weeks of questions.

Keep the number small. If each choice of a library gets a record, nobody reads them. In a solution project of half a year, 10 to 30 are normal.

At the hand-over, the log is one of the most valuable gifts to operation. Go through it with the new owners: which reasons still apply, which triggers should they watch? And ask yourself after a year which decisions turned out well. Not in order to look for someone to blame: a decision can be right with the knowledge of that time and still end badly. One learns most from the assumptions that were wrong.

## DIAGRAM Records between several parties
Project team -> Shared decision log : proposes
Shop supplier -> Shared decision log : comments
Data protection -> Shared decision log : comments
Shared decision log -> Sponsor : business decisions
Shared decision log -> Head office IT : technical decisions
Sponsor -> Accepted list : confirms by name
Head office IT -> Accepted list : confirms by name
Accepted list -> Operation : at the hand-over

## TEXT A design decision
Where should the records be kept? Option one: in the code repository beside the program. Option two: in the customer's wiki. Option three: in the repository, with an automatically generated page in the wiki.

You recommend option three. The developers change records in the same way as code, with review and history. But the sponsor, the data protection officer and the shop supplier have no access to the repository and would never look there. The generated page shows them the current state without anybody maintaining it twice. If only developers of one company were involved, option one would be simpler. If nobody could set up the generation, you would take the wiki: a place that everyone can reach is more important than the perfect tool.

## LIST Common mistakes
- Writing records months later. The reasons are invented afterwards. Write them as a proposal, before.
- Listing only advantages. Nobody trusts it. Name what becomes harder.
- Rejected ways with the note "not suitable". It does not help anyone. Give the real reason in one sentence.
- Changing old records. The history is lost. Replace them with a new one and connect both.
- Too many or too long. Nobody reads them. One page, only for what is expensive to change.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What belongs in a decision record? | Situation, decision, rejected ways, consequences |
| Working | When do you write one? | Expensive to change, several parties, disputed |
| Advanced | A new colleague questions an old decision | Read the reasons, are they still true, new record |
| Architect | How do records help with several suppliers? | Shared log, confirmed by name, clear responsibility |

## LIST Remember
- The reason is more valuable than the result.
- Write before the decision, not after it.
- Give rejected ways a fair hearing.
- Name the disadvantages of your choice.
- Business decisions are confirmed by the business.
- Say when it should be looked at again.
- Replace, never rewrite.

# Questions

## THEORY EASY
Why should a decision record also contain the rejected alternatives?
ANSWER: It shows that they were examined and why they were not chosen. When somebody proposes the same way a year later, the discussion need not start from the beginning; it is enough to check whether the reasons still apply. In addition, the author is forced to look for real alternatives, which improves the decision.
WHY: One honest sentence per alternative is enough, for example "earliest possible in June, start is in March". The note "not suitable" explains nothing.

## MULTIPLE_CHOICE EASY
A decision from February is changed in June. What do you do with the old record?
OPTIONS:
( ) Delete it, because it no longer applies
( ) Overwrite the text with the new decision
( ) Leave it as it is, without any note
(*) Mark it as replaced and write a new one that refers to it
ANSWER: So the history remains readable: what applied when, and why it was changed. Anyone who finds the old record is led to the new one.
WHY: Without the note, somebody would follow the old decision. If it were overwritten, the question "why was it built this way in March?" could no longer be answered.

## THEORY MEDIUM
Which decisions in a solution project deserve a record, and which do not?
ANSWER: Those that are expensive to change, that affect several teams or suppliers, that were disputed, that accept a risk, or that deliberately leave something out. Examples: where reservations are stored, that customers pay in the branch, that no offline mode is built. Not worth a record are choices that a team can undo in a day, such as a small library, or things that follow from a rule already in force.
WHY: A useful question is: "Will somebody ask in a year why this is so?" For half a year's project, this usually gives 10 to 30 records.

## THEORY MEDIUM
What is the use of a "look again when" entry in a decision record?
ANSWER: It names the event or figure at which the reasons no longer apply, for example "the shop product offers a staff list" or "over 20 percent of reservations are not collected". So the decision is neither discussed again every month nor kept for ever. The best triggers can be measured, and somebody sees them anyway, for example in a monthly report.
WHY: Without a trigger, decisions become traditions. A date alone, such as "check in a year", also helps but usually passes unnoticed.

## SCENARIO MEDIUM
In a meeting, the sponsor decides verbally that data protection questions will be "dealt with after the start". What do you do?
ANSWER: I state in the meeting what follows from it: without clarification, we must not store real customer data, so the start itself is in question. If the sponsor stays with it, I write a short record on the same day: situation, decision, rejected way, consequences and risk, in a neutral tone. I send it to the sponsor and ask for confirmation, and I include the data protection officer, since the matter concerns them. At the same time I propose a small way out, for example a review of two hours before the pilot. If something would clearly be against the law, I do not carry it out, and say so.
WHY: A written version often leads people to think again. The purpose is not to have something in hand against the sponsor but to make the consequence visible while it can still be changed.

## SCENARIO HARD
Two suppliers contradict each other: one says that it had been agreed that they check the data, the other denies it. There is no record. How do you resolve this, and what do you change?
ANSWER: I do not look for the guilty party first but for a solution: which side can check the data sensibly? Usually the receiver must check in any case, and the sender must guarantee the agreed format. I bring both together, we settle this for each field, and I write it down as a decision during the talk; both confirm it by name on the same day. The cost is clarified with the customer separately. For the future, there is a shared log to which all parties have access, a fixed point in the weekly meeting, "what have we decided?", and the rule that agreements between suppliers apply only once they are there.
WHY: Both sides usually remember honestly but differently. The missing record is a matter for the solutions architect, because nobody else sees both sides.

## THEORY HARD
How do you judge afterwards whether a decision was good?
ANSWER: I separate the decision from its result. A good decision used the information available at the time, compared real alternatives, named risks and had a suitable effort. It can still end badly, for example because a supplier went bankrupt. Conversely, a careless one can turn out well by luck. So I read the record and ask: which assumptions were wrong, could we have tested them cheaply, did we notice the trigger, would we decide the same again with the same knowledge? From this come improvements to the way of deciding.
WHY: If only the result is judged, people learn to avoid decisions or to secure themselves. Judging from the outcome is a common error of thinking.

## SCENARIO HARD
You join a project after one year. There are no records, but many strange things in the solution. The previous architect has left. How do you proceed?
ANSWER: I do not change anything strange at first, because it may have a reason. I note the most important oddities and ask developers, operation and business about each: does anybody know why? I also look at old tickets, emails and the history of the code. For the ten most important ones I write short records afterwards, marked as "reconstructed", with what is certain and what is supposed. Where nobody knows a reason, we test carefully whether it is still needed. For all new decisions, I start a log at once.
WHY: The rule is known as Chesterton's fence: do not remove a fence before you know why it was put up. Honest marking is important, because an invented reason is worse than none.

# Subtopic: Proof of concept

# Lesson

## TEXT Big picture
A proof of concept, or PoC, is a small, short trial that answers one important open question before much money is spent. Can the old till system deliver often enough? Does the product cope with our data? Teams used to argue about such questions for weeks, or they noticed the answer after half a year of building. A trial replaces opinions with facts. It is not the first version of the solution. Its result is an answer and not software.

## TEXT Level 1: Basics
Before you paint the whole living room dark green, you paint one square metre behind the door and look at it in the morning and in the evening. It costs a small tin of paint. You do not keep the square metre, but you know whether you like it.

Important: beforehand you must know what you are looking at. "Too dark in the evening?" is a good question. "Let us just see" is not.

Our example is online ordering with collection for 40 garden centres. Everything depends on an old till system.

## TABLE Key terms
| Term | Meaning | Small example |
| Proof of concept | Is it technically possible? | Files every 15 minutes |
| Prototype | How does it look and feel? | Clickable staff list |
| Pilot | Does it work in real life? | 3 branches, 4 weeks |
| Success criterion | A limit set beforehand | 95% within 15 minutes |
| Time box | A fixed end | 5 working days |
| Throwaway code | Is deleted after the trial | Script without tests |
| Go or no-go | The decision at the end | Go on with files |

## CODE First example
The agreement for a trial, before a single line is written. It has one question, limits that can be measured, a fixed end, and it says what follows from each result. If the consequence of "no" is missing, the trial is not needed.
```text
Question:   Can the till system deliver the stock often enough?

We try:     Export from 2 real branches (one large, one with a slow line),
            every 15 minutes, for 3 opening days, including a Saturday.

Yes, if:    95% of the files arrive within 15 minutes, and
            the tills do not become noticeably slower (staff are asked)

Not tested: security, all 40 branches, wrong stock figures

End:        after 5 working days, whatever the state
Yes  ->     we build the adapter as planned
No   ->     we show only "available / ask in the branch", updated hourly
```

## STEPS Level 2: Working knowledge
How to run a proof of concept:
1. Write down the question that could make the solution fail.
2. Ask whether there is a cheaper way to an answer: documentation, a call to another customer, a calculation.
3. Set success criteria and what follows from yes and from no.
4. Limit time, people and scope. One to ten days are normal.
5. Take real conditions where the risk lies, and simplify everything else.
6. Write down what you observe, also what you did not expect.
7. Stop on time, and present the result in ten minutes.
8. Decide, record it, and throw the code away.

## DIAGRAM From doubt to decision
Greatest doubt -> Question with limits : yes, if ...
Question with limits -> Small trial : 5 days
Small trial -> Measured result : real conditions
Measured result -> Build as planned : limits are met
Measured result -> Other way : limits are not met
Measured result -> Decision record : either way
Small trial -> Bin : code is not kept

## TEXT Level 3: Advanced
The most frequent error is to test what is easy. Teams show that the new framework can display a page, which nobody had doubted. The doubtful point is somewhere else: the slow line of the branch, the strange data, the 200 users at once. A good trial begins at the place where you would least like to look.

Results are often neither yes nor no. "It works with 80 percent of the files" needs a judgement. Then the limits that were set beforehand help. Whoever moves them afterwards deceives themselves: "82 percent is almost 95". It is allowed to change the solution in such a way that 82 percent is enough. That is a different and honest decision.

A trial under perfect conditions proves little. The supplier's specialists install the product, use clean data and do the presentation. Insist that your own people do it, with your own data. What surprises them during those days is the real result.

A negative result is a success. It cost five days instead of five months. Say this beforehand to the sponsor and the team. Otherwise everyone will try to rescue the idea, and the trial becomes endless.

Mind real data. Even in a trial, the rules of data protection apply. Replace names and email addresses, and delete everything afterwards.

## CODE Production example
The evaluation of the trial as an experienced engineer does it. It is better than "it looked good", because the limit is in the program from the beginning, each branch is judged separately, and missing files are counted as well as late ones. The average alone would have hidden the branch with the slow line.
```python
from datetime import datetime, timedelta

LIMIT = timedelta(minutes=15)
NEEDED_SHARE = 0.95


def judge(expected, arrivals):
    """expected: planned times. arrivals: planned time -> real arrival."""
    delays = [arrivals[t] - t if t in arrivals else None for t in expected]
    in_time = sum(d is not None and d <= LIMIT for d in delays)
    missing = delays.count(None)
    worst = max((d for d in delays if d is not None), default=None)
    share = in_time / len(expected)
    return share, missing, worst, share >= NEEDED_SHARE


if __name__ == "__main__":
    start = datetime(2026, 1, 10, 9, 0)
    plan = [start + timedelta(minutes=15 * i) for i in range(40)]  # one Saturday

    lakeside = {t: t + timedelta(minutes=2) for t in plan}
    mill = {t: t + timedelta(minutes=4 if i % 8 else 26)
            for i, t in enumerate(plan) if i != 20}

    for name, arrivals in (("Lakeside", lakeside), ("Mill", mill)):
        share, missing, worst, ok = judge(plan, arrivals)
        print(f"{name}: {share:.1%} in time, {missing} missing, "
              f"worst {worst}, {'YES' if ok else 'NO'}")
```

## TABLE This or that
| Aspect | Proof of concept | Prototype | Pilot | Minimum viable product |
| Question | Is it possible? | Do people understand it? | Does it work in daily life? | Is it worth it? |
| Users | None | Some, watched | A real group | Real customers |
| Quality | Throwaway | Throwaway | Like the real solution | Real, but small |
| Duration | Days | Days to weeks | Weeks to months | Weeks to months |
| Afterwards | Deleted | Deleted | Extended to all | Developed further |

## TEXT Level 4: Architect
Choose trials by what they are worth. If a wrong assumption costs 100,000 and you estimate the probability of it at 30 percent, a trial for 5,000 is cheap. If the choice can be corrected within two days, build at once and do without a trial.

The most dangerous moment comes after a successful trial. The sponsor sees something running and asks: "Why another four months? It is already finished!" Prevent this from the start. Call it a trial and not a first version, do not make it look pretty, and show at the end what is missing: security, error cases, operation, 38 more branches.

Some trials are political. A department wants product X, and the trial is to confirm it. Insist on criteria that are set beforehand and agreed with the opponents too. If the result is already certain, save the money and say so.

With suppliers, a trial is also a test of the cooperation. How quickly do they answer? Do they admit limits? You will work with them for years, and this tells you more than any reference list. For large purchases, let two products solve the same task with the same data in the same time. Pay for it if necessary; the independence is worth it.

## DIAGRAM Several doubts, right order
List of assumptions -> Sorted by risk : harm x uncertainty
Sorted by risk -> Trial 1: till files : 5 days
Trial 1: till files -> Trial 2: staff list : only if yes
Trial 2: staff list -> Pilot : 3 branches
Pilot -> Decision on all branches : with figures
Trial 1: till files -> Changed solution : if no
Changed solution -> Pilot : hourly stock

## TEXT A design decision
In the trial, Lakeside reaches 100 percent, but Mill, with its slow line, only 85 percent, and one file is missing. Option one: declare the trial a success, because the average is over 92 percent. Option two: give up the files. Option three: keep the files and change the solution for slow branches.

You recommend option three. The limit was 95 percent for each branch, and Mill does not meet it. But the reason is known: the line is busy when the evening backup runs, and files are sent complete each time. For branches with a slow line, only changes are sent, plus a complete file at night, and the page shows "ask in the branch" after 45 minutes. One more day of testing confirms this for Mill. If the cause lay in the till system itself, option two and the hourly figures would have been the consequence.

## LIST Common mistakes
- No criteria beforehand. Every result is celebrated as a success. Write down the limits first.
- Testing what is safe. The real danger remains. Start with the greatest doubt.
- Putting the trial code into production. Security and error handling are missing for ever. Throw it away.
- No fixed end. The trial becomes a secret project. Stop on the day agreed.
- Perfect conditions. Reality is different. Use your data, your people, your worst branch.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | PoC, prototype or pilot? | Different questions, users, what happens afterwards |
| Working | Plan a trial for this risk | Question, criteria, time box, result for yes and no |
| Advanced | The result is unclear | Limits from before, cause, changed solution, short repeat |
| Architect | The sponsor wants to use the PoC as it is | What is missing, risk, cost, proposal for the way there |

## LIST Remember
- One question per trial.
- Set the limits before you begin.
- Test the greatest doubt first.
- Use real conditions where the risk is.
- "No" is a valuable result.
- Stop on time.
- The code is thrown away; the knowledge stays.

# Questions

## THEORY EASY
What is the difference between a proof of concept, a prototype and a pilot?
ANSWER: A proof of concept answers whether something is technically possible, for example whether the till system can deliver files quickly enough. A prototype shows how something looks and is used, so that people can give an opinion. A pilot uses the real solution with a small real group, in order to see whether it works in daily life. The first two are thrown away; the pilot is extended.
WHY: Many conflicts arise because everyone means something else. If the sponsor hears "pilot" and gets throwaway code, the disappointment is certain.

## MULTIPLE_CHOICE EASY
What should be fixed before a proof of concept begins?
OPTIONS:
( ) The complete architecture of the solution
(*) The question, measurable limits, and what follows from yes and no
( ) The design of the user interface
( ) The contract with the supplier for the coming years
ANSWER: Without limits set beforehand, almost any result can be explained as a success. And if nothing would change in case of a no, the trial is unnecessary.
WHY: The long-term contract should be signed only after the trial, because it then depends on the result.

## THEORY MEDIUM
How do you choose what to test in a proof of concept?
ANSWER: I list the assumptions on which the solution rests, and estimate two things for each: how bad would it be if it were wrong, and how unsure are we? The first place on the list is tested. Before that I check whether the answer can be had more cheaply, for example from the documentation, by a calculation or from another customer. Then I keep the trial real at precisely this point, with real data or the worst branch, and simplify everything else.
WHY: Teams like to test new technology, although it is usually the best-known part. The doubts lie more often in data, old systems and quantities.

## THEORY MEDIUM
Why should the code of a proof of concept not be taken over into the real solution?
ANSWER: It was written to give an answer quickly. Error handling, security, tests, monitoring and a clean structure are missing on purpose. If it is taken over, these gaps are rarely closed, because the solution "already works". What is kept is the knowledge: which settings work, which limits exist, which surprises there were. The rebuilding is quicker than the first time, since the difficult questions have been answered.
WHY: If it is already certain that the code will be used, then it is not a proof of concept but the first thin version. Then it should be built from the start with the quality of a real solution.

## SCENARIO MEDIUM
After a successful one-week trial the sponsor says: "Great, then we can go live next Monday!" How do you react?
ANSWER: I am glad with them about the result and say what it means: the greatest doubt has been removed. Then I show on one page what was deliberately left out: login, protection of the data, errors, 38 further branches, operation, training. I make it concrete: "If a file is missing today, the page shows wrong stock and nobody notices." Then I offer a way that uses the momentum: a small real version for three branches in so many weeks. I ask what is behind the wish for Monday; perhaps a demonstration is enough.
WHY: The expectation arises from what people see. That is why it is good to say already at the start of the trial that nothing of it will be used, and to leave the surface plain.

## SCENARIO HARD
A department has already chosen product X and wants a PoC "to confirm it". You have doubts. What do you do?
ANSWER: I first ask what convinces them, and name my doubts openly. Then I propose to agree on the criteria together before anybody touches the product: the three most important cases from daily work, with our data, carried out by our own people, with clear limits. Ideally, a second product does the same tasks. The sponsor confirms the criteria. If the department does not agree to this, I say that the trial would cost money without influencing the decision, and propose saving it and instead recording the choice with its known risks. If X passes the tasks, I support it.
WHY: My doubts may be wrong; the trial is meant to test them as well. Criteria agreed on by both sides turn a power struggle into a common question.

## THEORY HARD
When is a proof of concept the wrong means?
ANSWER: When the answer is available more cheaply, for example in the documentation or by a phone call. When the decision can easily be undone; then one simply begins. When the result would not change anything, because the choice has been made or there is no alternative. When the question cannot be answered in a small trial, for example whether customers will use the function for years; a pilot or a first version is needed for this. And when the risk lies in the organisation, for example that nobody will run it.
WHY: A PoC gives a feeling of progress. Several in a row without a decision are often a way of avoiding the decision.

## CODE_OUTPUT HARD
The trial demands that at least 95 percent of files arrive within 15 minutes, in each branch. What does this Python program print, and what does it teach?

```python
in_time = {"Lakeside": (40, 40), "Mill": (34, 40), "North": (40, 40)}

total_ok = sum(ok for ok, _ in in_time.values())
total = sum(n for _, n in in_time.values())
print(f"{total_ok / total:.0%}")
print([name for name, (ok, n) in in_time.items() if ok / n < 0.95])
```
ANSWER: It prints `95%` and `['Mill']`. Together, 114 of 120 files arrived in time, exactly 95 percent. But the branch Mill reaches only 34 of 40, that is 85 percent, and does not meet the limit.
WHY: The total hides the branch in which the solution would not work. So it must be decided beforehand whether a limit applies to all together or to each group. Afterwards, everyone would choose the version that suits them.

# Subtopic: Delivery support

# Lesson

## TEXT Big picture
Delivery support is what an architect does after the design has been approved: explaining, answering questions, looking at results, deciding on changes, and making sure that the parts fit together at the end. In the past, architects often handed over a thick document and went on to the next project. What was built then differed from the plan, partly for good reasons and partly by accident, and nobody noticed. A design is a set of assumptions. Only the build shows which of them are true, and somebody has to react to that.

## TEXT Level 1: Basics
The architect of a house visits the building site. Not in order to lay bricks and not in order to check each screw. They look at whether the window is where the light should fall, answer the electrician's question, and decide what to do when an old pipe appears in the wall that was on no plan.

Without these visits, a house is built too. But not the one that was meant.

Our example is online ordering with collection for 40 garden centres, built by a team of five and three suppliers.

## TABLE Key terms
| Term | Meaning | Small example |
| Walking skeleton | First thin version through all parts | 1 plant, 1 branch |
| Deviation | The build differs from the design | Email sent directly |
| Design review | Looking together at a part before it is built | 1 hour for the adapter |
| Guardrail | A limit within which the team is free | No access to other databases |
| Integration test | Do the parts work together? | Shop, service, tablet |
| Technical debt | A shortcut with later costs | No reserve page yet |
| Acceptance | Confirming that it is as agreed | Peak load reached |

## CODE First example
A list of deviations. It is short, free of blame and leads to a decision each time. The third line shows that a deviation can also improve the design: then the design is changed and not the build.
```text
What differs                       Why                    Decision
---------------------------------  ---------------------  ---------------------------
Email is sent directly, without    Faster to build        Correct before the pilot:
a queue                                                   a slow supplier would block
                                                          reserving
Staff list asks every 10 seconds   Events not ready yet   Accepted for the pilot,
instead of getting events                                 until 30 April
Stock and reservations in one      Simpler, one           Good idea. Design changed,
database instead of two            transaction            record 17
```

## STEPS Level 2: Working knowledge
What an architect does during the build:
1. Explain the design to the team in person: the need, the borders, the reasons, what is still open.
2. Agree on what the team decides alone and what you want to be asked about.
3. Have a thin version through all parts built first. It shows errors between the parts.
4. Be reachable at fixed times, for example half an hour a day, and answer quickly.
5. Look at the running solution every week and not only at reports.
6. Hold a short design review before difficult parts.
7. Discuss deviations: correct, accept for a time, or change the design.
8. Remove obstacles outside the team: missing access, suppliers, decisions.
9. Prepare the acceptance of quality goals early.

## DIAGRAM The architect during the build
Architect -> Team : explains needs and borders
Team -> Architect : questions, new findings
Team -> Running solution : builds weekly
Architect -> Running solution : looks, tries
Running solution -> Deviations : differs from design
Deviations -> Architect : decide together
Architect -> Design : is corrected
Architect -> Suppliers : removes obstacles

## TEXT Level 3: Advanced
Deviations have different reasons, and each needs a different answer. The team did not know the rule: explain it. The team knew it but had no time: decide on the shortcut knowingly, and set a date for its correction. The rule does not fit reality: thank them, and change the design. Whoever treats all three as disobedience will soon not hear of any more deviations.

Integration is what is postponed most gladly. Each supplier reports "90 percent finished", and the first joint test shows that nothing fits. So connect early and often, even with empty shells. A part that has not been tested together with its neighbours is not finished, whatever the report says.

Look at the real thing. A look at the running solution for ten minutes says more than a status report with green lights. Use the tablet yourself in a branch. Read a few changes in the code each week, not in order to correct them but to notice early what is developing.

Questions show where the design is unclear. If two teams ask the same thing, do not answer it twice, but improve the document. If nobody asks for two weeks, that is not a good sign. Then go there.

The date will become tight at some point. Then you help by separating: what must be ready at the start, what can follow, which shortcut is dangerous and which only ugly? Ugly is allowed. Dangerous is not.

## CODE Production example
An experienced architect turns important rules of the design into automatic tests. This one uses the library ArchUnit. It is better than a rule in a document, because it reports a deviation within minutes, gives the reason in the message, and nobody has to act as a policeman.
```java
@AnalyzeClasses(packages = "com.example.collect", importOptions = ImportOption.DoNotIncludeTests.class)
class DesignRulesTest {

    @ArchTest
    static final ArchRule tillFormatStaysInTheAdapter = noClasses()
            .that().resideOutsideOfPackage("..stockadapter..")
            .should().dependOnClassesThat().resideInAPackage("..stockadapter.tillformat..")
            .because("the till system will be replaced in 2029; "
                    + "only the adapter may know its format (record 7)");

    @ArchTest
    static final ArchRule emailsGoThroughTheQueue = noClasses()
            .that().resideOutsideOfPackage("..messages.worker..")
            .should().dependOnClassesThat().resideInAPackage("..messages.supplier..")
            .because("a slow email supplier must not block reserving (record 12)");
}
```

## TABLE This or that
| Aspect | Architect in the team | Visits at fixed times | Checks only at the end |
| Notices deviations | At once | Within a week | Too late |
| Time needed | Half to full time | 1 to 2 days a week | Little, then very much |
| Effect on the team | Learns a lot, may depend on them | Stays independent | Feels controlled |
| Choose when | New technology, high risk | Experienced team | Never as the only way |

## TEXT Level 4: Architect
Your aim is that the team makes good decisions without you. So give reasons and limits instead of detailed instructions. "Reserving must work even if the email supplier fails" leaves the team the choice of means. "Use queue X with three workers" does not, and tomorrow they will ask about the fourth.

Set your time where it changes most: at the beginning of the build, at the first connection of the parts, before the first load test, and before the start. In between, less is enough.

With several suppliers, you are often the only person who has the whole in view. Arrange a short joint meeting each week, in which only the borders are discussed: what has changed, what is waiting for whom? Keep a common plan of the connections, with the date of the first real test for each.

Stand between the team and the outside. If the sponsor brings new wishes directly to a developer, lead them back to the agreed way in a friendly manner. If the team is waiting for access to a system, it is your job to call, today.

And at the end, look back. Which assumptions of the design were wrong? What would you ask earlier next time? A design is only as good as what its author learns from its construction. Return after three months of operation, and look at what has become of it.

## DIAGRAM Where the architect's time goes
Start of the build -> First connection : high effort
First connection -> Normal building : low effort
Normal building -> Load and failure test : high effort
Load and failure test -> Pilot : high effort
Pilot -> Operation : hand-over
Operation -> Look back after 3 months : what was wrong?
Look back after 3 months -> Next design : better questions

## TEXT A design decision
Four weeks before the pilot, three things are open: the queue for emails, the reserve page, and the pretty version of the staff list. There is time for two. Option one: queue and staff list. Option two: queue and reserve page. Option three: move the start by two weeks.

You go through the consequences with the team and the sponsor. Without the queue, a slow email supplier would block reserving: dangerous. Without the reserve page, reserving stops if the shop fails; with three branches in March this is a nuisance and not a disaster. An awkward staff list would annoy precisely those people whose support you need. So you recommend option one, and the reserve page with a fixed date before April. If the start took place in the middle of the season, the reserve page would be more important than the prettier list.

## LIST Common mistakes
- Handing over the design and leaving. The reasons are lost, and deviations remain undiscovered. Stay until the pilot.
- Wanting to decide everything. The team waits for you. Give limits and reasons.
- Connecting the parts at the end. All errors come at once. Start with a thin version through everything.
- Trusting green reports. "90 percent finished" says nothing. Look at it running.
- Defending the design against reality. The team hides deviations. Change it if it is wrong.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does an architect do during the build? | Explain, answer, look, decide, remove obstacles |
| Working | The team deviates from the design | Reason, consequence, correct, accept or change |
| Advanced | Three suppliers, nothing fits together | Thin version, border meeting, early real tests |
| Architect | How do you avoid becoming the bottleneck? | Limits, reasons, automatic rules, delegated decisions |

## LIST Remember
- The design is finished when the solution is in use.
- Explain reasons and limits, not each step.
- Connect all parts early, however thin.
- Look at the running solution every week.
- A deviation is information and not an offence.
- Ugly is allowed, dangerous is not.
- Come back after three months and learn.

# Questions

## THEORY EASY
Why should an architect stay involved after the design has been approved?
ANSWER: Because the design contains assumptions that only the build confirms or refutes. During the build, questions arise that no document answers, and the parts of different teams must fit together. The architect explains the reasons, decides on changes with the team, and notices deviations while they are still cheap. In addition, the architect learns which parts of the design were good or bad.
WHY: Staying involved does not mean controlling everything. With an experienced team, a day or two a week may be enough, more at the start and before the pilot.

## MULTIPLE_CHOICE MEDIUM
A team has solved something differently from the design. What do you do first?
OPTIONS:
( ) Demand that it be rebuilt according to the design
( ) Inform the sponsor of the violation
( ) Ignore it, because the team knows best
(*) Ask for the reason and look at the consequences together
ANSWER: The reason decides: a misunderstanding is explained, a shortcut is judged by its risk, and a better idea changes the design. Without the reason, you cannot choose.
WHY: Those who punish deviations will not hear of them any more. Those who ignore them find out during acceptance what has become of the quality goals.

## THEORY MEDIUM
What is a walking skeleton, and which problems does it show early?
ANSWER: It is a very thin version that runs through all parts of the solution: in our example, one plant can be reserved in one branch and appears on the tablet. It contains hardly any functions but uses the real connections, the real environment and the real way of releasing. It shows early whether the systems can reach each other, whether formats fit, whether access rights and certificates are missing, and how long a release takes.
WHY: These problems otherwise appear together at the end, when there is no time. The skeleton is kept and grows, in contrast to a proof of concept, which is thrown away.

## THEORY MEDIUM
How do you agree with a team on which decisions it makes alone?
ANSWER: I give limits instead of permissions. The team decides freely on everything that stays within its part and can be undone easily: structure of the code, libraries, details of its tables. We discuss together what changes an interface, affects a quality goal, brings a new product into operation, or costs more than agreed. The limits have reasons and are few, about five to ten. Some of them are checked automatically. In doubtful cases, a short question is enough, answered on the same day.
WHY: If the architect wants to approve everything, the team waits. If there are no limits at all, four teams choose four databases, and operation has to look after all of them.

## SCENARIO MEDIUM
Three suppliers each report "90 percent finished". The first joint test is planned for the week before the start. What do you do?
ANSWER: I bring the joint test forward to next week, no matter how little is finished. One single case is enough: reserve one plant, see it on the tablet, receive the email. For this, each supplier names a person who can react at once. The errors found go on a common list with an owner and a date. After that, there is a joint run each week, and "finished" now means "works together with the neighbours". I inform the sponsor that the figure of 90 percent is uncertain until then, and give a more reliable forecast after the first test.
WHY: Each supplier is right from its own point of view. The missing ten percent lie between them and often take as long as the rest.

## SCENARIO HARD
The start is in two weeks. The team proposes leaving out the load test and the restore test in order to save time. How do you decide?
ANSWER: I ask for each what would happen in the worst case, and how probable it is. If the start is with three branches in winter, the load is small; the large load test can wait until before the season, a short one of an hour is enough now. The restore test I would not leave out: if the database is lost and the backup is useless, all reservations are gone, and the test takes half a day. I look with the team for something else that can be left out, for example a report that nobody needs in the first month. The decision and the date for the postponed test are recorded, and the sponsor confirms it.
WHY: "No tests" and "all tests" are both too simple. The question is which danger is really there on the first day, and what it costs to exclude it.

## THEORY HARD
How do you recognise technical debt that can be accepted, and how do you deal with it?
ANSWER: Acceptable is a shortcut that was chosen knowingly, brings a clear benefit, has a limited effect, and can be corrected later at reasonable cost, for example a list that asks every ten seconds instead of receiving events. Not acceptable is one that endangers data or security, or that spreads, such as a wrong interface on which others build. For accepted ones I note the reason, the effect, the owner, and a date or a trigger. Some of the time of each release is reserved for them. If the date passes, we decide anew instead of forgetting it.
WHY: A useful question is whether the correction becomes more expensive with each month. If so, it should come before the next functions; if it stays the same, it can wait.

## SCENARIO HARD
The sponsor regularly calls individual developers directly with "small wishes". The team falls behind, and nobody dares to say no. What do you do?
ANSWER: I first collect what has come in this way in the last weeks and how much time it took. With this I go to the sponsor personally, without reproach: "These eleven wishes took about nine days. That is why the reserve page is not finished." I ask what is behind them; perhaps they feel badly informed or find the official way too slow. Then I offer a quick way: a weekly appointment of 20 minutes in which they set the order, and an answer to each wish within two days. The team gets a sentence with which it can kindly refer wishes to this way. I also show the sponsor the running solution every week, so that there is less need to call.
WHY: The sponsor usually does not know what the calls cause. A mere ban would hurt the relationship and not remove the reason. The protection of the team is a task of the architect and the project lead and not of the individual developer.
