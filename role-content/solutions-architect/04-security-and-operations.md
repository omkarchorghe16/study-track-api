# Topic: Security and Operations

# Lesson

## TEXT Big picture
A solution is not finished when it works in a demonstration. It must be protected against misuse, keep going when a part fails, be run by people who did not build it, and it must first replace what is there today. These four subjects are often treated at the end, when budget and time are used up. Then they are expensive, or they are left out. A solutions architect brings them into the design from the first week, because all four influence which parts and which suppliers can be chosen.

## TEXT Level 1: Basics
Think of opening a new shop. The door needs a lock and the staff need keys. If the power fails, there should be a way to go on selling. Somebody must know how the heating works and whom to call. And on moving day, the goods must come from the old shop without customers standing in front of closed doors.

None of this has to do with the goods themselves. But without it, the shop cannot live.

Our example is a chain of 40 garden centres. Customers reserve plants online and collect them in a branch. Until now, this was done by telephone and on paper.

## TABLE Key terms
| Term | Meaning | In the garden centre project |
| Trust boundary | Border at which data must be checked | Between internet and service |
| Single point of failure | One part whose failure stops everything | The only database |
| Runbook | Instructions for operation | "No stock file for 45 minutes" |
| Hand-over | Responsibility passes to operation | Head office IT, from March |
| Cutover | The switch from old to new | Paper list ends on Monday |
| Rollback | The way back | Paper list again, if needed |

## STEPS Level 2: Working knowledge
How to include the four subjects from the beginning:
1. During discovery, ask what must never happen, and who will run the solution.
2. Mark in the context diagram where data crosses a border between two responsibilities.
3. For each part, ask what the user sees when it fails.
4. Involve operation and security in choosing the products.
5. Plan the way from old to new as part of the design, with a way back.
6. Start with the pilot, and let operation practise there.
7. Agree on the acceptance of these points, just as for functions.

## DIAGRAM Four subjects around the solution
Security design -> Solution : protects
Reliability -> Solution : keeps going
Operability -> Solution : can be run
Old way on paper -> Migration : branch by branch
Migration -> Solution : replaces it
Solution -> Head office IT : runs from March
Head office IT -> Operability : says what it needs

## TEXT Level 3: Advanced
The four influence one another. A second data centre raises reliability, but doubles the places that must be protected. Strict access rights protect, but slow down the repair at night. A long parallel run makes the migration safer, but means running two systems.

In solutions with several suppliers, the gaps lie between the contracts. Each supplier protects and monitors its own part. Nobody notices that the stock file has not arrived, because both sides are "green". So plan at least one check that goes through the whole chain: a test reservation every few minutes.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do we prevent misuse, and at what cost? | Security design |
| What happens if a part fails? | Reliability |
| Who runs it, and what do they need? | Operability |
| How do we get from old to new without damage? | Migration |

## TEXT Level 4: Architect
The right level is a matter of money and risk, not of ambition. The reservation of a plant does not need the protection of a bank. But the sponsor should make this decision knowingly. So show for each subject two or three levels, with the price and with what remains open.

Make sure that the person who carries the consequences is at the table. If operation hears about the solution only at the hand-over, it will rightly refuse it. If it has helped to decide, it will defend the solution.

## TEXT A design decision
Shortly before the start, 30,000 are left. Option one: a second copy of the database in another zone. Option two: a security test by outside experts. Option three: two weeks in which operation practises together with the project team.

You recommend option two and a small part of option three. The solution is reachable from the internet and stores email addresses; nobody from outside has looked at it yet. The managed database has a backup and is restored within an hour, which is bearable at the start with three branches. One day of practice with the most important three failures costs little. Before the season with 40 branches, the second copy is due.

## LIST Common mistakes
- Treating these subjects as "phase two". Phase two never comes. Put them into the acceptance criteria.
- Protecting everything equally. The money is missing where it matters. Begin with what would hurt most.
- Handing over a document instead of knowledge. Nobody reads 80 pages at night. Practise together.
- Planning the switch without a way back. A small error becomes a crisis. Decide beforehand when you turn back.

## LIST Remember
- Security, reliability, operation and migration belong in the first design.
- Ask what must never happen.
- Say for each part what the user sees when it fails.
- Check the whole chain and not only the parts.
- Those who run it take part in deciding.
- There is always a way back.

# Subtopic: Security design

# Lesson

## TEXT Big picture
Security design makes sure that only the right people can do the right things with a solution, and that an error or an attack does limited harm. If it is added after the build, it becomes a list of patches: a password here, a rule there, and gaps in between. Included from the start, it is mostly a matter of good borders and few rights. For a solutions architect, the special difficulty is that the solution consists of parts from several suppliers. An attacker looks for the weakest one.

## TEXT Level 1: Basics
A hotel does not rely on a guard at the door alone. Each guest's card opens only their own room, and only until departure. The kitchen is closed to guests. Valuables are in the safe. And if a card is lost, it is blocked without changing all the locks.

Several barriers, few rights, a limited time, and a way to react: these are the basic ideas.

Our example is online ordering with collection for 40 garden centres. It has customers without an account, branch staff on tablets, and connections to three suppliers.

## TABLE Key terms
| Term | Meaning | Small example |
| Authentication | Who are you? | Staff login with second factor |
| Authorisation | What may you do? | Only see your own branch |
| Least privilege | Only the rights that are needed | Adapter may only write stock |
| Defence in depth | Several barriers in a row | Network, login, check, log |
| Attack surface | Everything that can be reached | Public pages, file store |
| Encryption in transit | Protected on the way | HTTPS, SFTP |
| Data classification | How sensitive is it? | Plant list public, email personal |

## CODE First example
The question "who may do what?" as a table. It is made with the business before anything is built. The empty fields matter most. Notice the last row: the head office may see figures but no names.
```text
                     Search  Reserve  See orders   Hand over  Change
                     plants           of a branch             plants
-------------------  ------  -------  -----------  ---------  ------
Customer, no login   yes     yes      own, with    -          -
                                      the code
Branch staff         yes     yes      own branch   own branch -
Branch manager       yes     yes      own branch   own branch -
Product team         yes     -        -            -          yes
Head office          yes     -        figures,     -          -
                                      no names
```

## STEPS Level 2: Working knowledge
How to design security for a solution:
1. List what is worth protecting, and what would be the worst: stolen addresses, false hand-overs, a solution that stands still.
2. Draw the parts and mark each border at which data changes the area of responsibility.
3. Ask at each border: who may cross, how do we check it, what do we record?
4. Create the table of roles and rights with the business.
5. Use the company's existing login for staff, and build none yourself.
6. Encrypt all connections. Keep passwords and keys in a special store and not in the code.
7. Demand the same from suppliers, with proof.
8. Have it checked by people who did not design it.

## DIAGRAM Borders in the solution
Customer -> Protection at the edge : internet, untrusted
Protection at the edge -> Reservation service : limits, checks input
Branch tablet -> Company login : second factor
Company login -> Reservation service : who, which branch
Till system -> File store : may only deliver
File store -> Reservation service : checks each line
Reservation service -> Database : private network
Reservation service -> Audit log : who did what

## TEXT Level 3: Advanced
The most common gap in business applications is not a broken encryption. It is a missing check of whether this person may see this record. If the address of a reservation is /reservations/4711, somebody will try 4712. So each request must check again whether the record belongs to the caller. Codes that cannot be guessed help, but do not replace the check.

Codes for customers without a login need care. A code with four digits can be found by trying. A longer one, a limit on attempts and an end date make this hopeless. And the message for a wrong code should not reveal whether the reservation exists.

Connections between systems are often weaker than those with people. Many a file store has one password that five companies have known for years. Give each partner its own access, with the smallest rights, and with a date on which it is renewed. Also check the content: data from a partner is not trustworthy only because the partner is.

Think about misuse without an attack. What if somebody reserves all the lavender in 40 branches for fun? A limit per address and day, and a confirmation by email for large amounts, are part of the security design too.

And plan for the case that it happens all the same. Who notices it, who blocks the access, who has to be informed? In the EU, some breaches of personal data must be reported to the authority within 72 hours.

## CODE Production example
The check of an experienced engineer for the hand-over. It is better than hiding the button on the tablet, because the rule is enforced in the service: the branch comes from the login and not from the request, and other branches' reservations look as if they did not exist.
```java
@Service
class HandOverService {
    private final ReservationRepository reservations;
    private final AuditLog audit;

    HandOverService(ReservationRepository reservations, AuditLog audit) {
        this.reservations = reservations;
        this.audit = audit;
    }

    @Transactional
    public void handOver(StaffMember staff, String code) {
        // The branch comes from the login. A branch sent by the tablet would be a claim.
        Reservation reservation = reservations
                .findByCodeAndBranch(code, staff.branchId())
                .orElseThrow(() -> {
                    // Written in its own transaction: the exception rolls this one back.
                    audit.refused(staff.id(), "HAND_OVER");
                    // Same answer for "unknown" and "other branch".
                    return new ReservationNotFound();
                });
        reservation.handOver(Instant.now()); // refuses if expired or already collected
        audit.done(staff.id(), "HAND_OVER", reservation.id());
    }
}
```

## TABLE This or that
| Aspect | Company login (SSO) | Customer account | Code by email | Key for systems |
| For whom | Staff | Regular customers | Occasional customers | Services, partners |
| Effort for users | None extra | Registration | Low | None |
| Strength | High, with second factor | Medium to high | Medium | High, if renewed |
| When someone leaves | Blocked in one place | Deletes the account | Code expires | Key is withdrawn |
| Choose when | Staff use the solution | There is a lasting relation | One single process | No person is involved |

## TEXT Level 4: Architect
Security costs money and convenience, so it needs priorities. Ask two questions about each danger: how probable, and how bad? For the garden centre, a stolen list of email addresses is bad for trust and has legal consequences. A forged collection of a lavender plant is a loss of eight euros. The money belongs to the first.

If a measure is too cumbersome, people go around it. If staff must log in anew for each hand-over, one tablet remains logged in all day with the name of a colleague. A better design is a short code per person on a registered device. So watch the work before you design the rule.

In a solution made of several products, the common login is the most important single decision. If staff have five passwords, some will be on a note at the till. If someone leaves, five systems must be cleaned up, and one is forgotten.

Suppliers are part of your solution. Ask for certificates, but read what they cover. Agree on how quickly you will be informed of an incident, where the data is, and what happens to it at the end of the contract. Responsibility towards customers remains with your customer, even if the supplier made the mistake.

And write down which risks have been accepted, by whom, and until when. An accepted risk is a decision. An unmentioned one is an omission.

## DIAGRAM Security over several suppliers
Head office -> Rules for suppliers : contract, proof
Rules for suppliers -> Shop supplier : certificate, reports
Rules for suppliers -> Email supplier : data in the EU
Company login -> Shop supplier : staff access
Company login -> Reservation service : staff access
Reservation service -> Security monitoring : events
Shop supplier -> Security monitoring : events
Security monitoring -> Person on duty : alarm

## TEXT A design decision
How should branch staff log in on the shared tablet? Option one: one common account per branch. Option two: everyone with a password and second factor for each hand-over. Option three: the tablet is registered, and each person identifies with the company login in the morning and then with a short personal code.

You recommend option three. Option one makes it impossible to see who did what, and the password does not change when somebody leaves. Option two is the safest on paper but takes 30 seconds per customer on a Saturday, and it would be bypassed. The short code is valid only on this device and in this branch. If staff could change prices or see payment data, you would demand the second factor for those actions.

## LIST Common mistakes
- Checking rights only in the user interface. Whoever knows the address gets everything. Check in the service, on each request.
- One password for all partners. After a leak nobody knows where it came from. Give each its own access.
- Trusting internal networks blindly. One infected device is enough. Check there too.
- Security measures that disturb the work. They are bypassed. Watch and test them with the staff.
- Asking the experts one week before the start. Changes are no longer possible. Bring them in at the design.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Authentication or authorisation? | Who you are against what you may do |
| Working | How do you protect this solution? | What is worth protecting, borders, rights, encryption, log |
| Advanced | A customer changes the number in the address | Check per record, no information, codes, test |
| Architect | How much security does the customer need? | Damage, probability, price, accepted risks |

## LIST Remember
- Begin with what must not happen.
- Check rights in the service, for every record.
- Give few rights, for a limited time.
- Every partner has its own access.
- What disturbs the work is bypassed.
- Suppliers belong to the solution.
- Record accepted risks with a name and a date.

# Questions

## THEORY EASY
What does "least privilege" mean? Give an example from a solution with several systems.
ANSWER: Each person and each system gets only the rights that are needed for the task, and only for as long as needed. Example: the adapter for stock files may write stock figures, but it cannot read reservations or email addresses. If its access is stolen, the attacker can falsify stock but not steal customer data. So the harm stays limited.
WHY: Rights tend to grow, because adding is easy and nobody asks to have one removed. That is why a regular review, for example every six months, belongs to it.

## MULTIPLE_CHOICE EASY
A user changes the number in the address from `/reservations/4711` to `4712` and sees somebody else's reservation. What is missing?
OPTIONS:
( ) Encryption of the connection
( ) A longer password
( ) A firewall in front of the service
(*) A check of whether this record belongs to the caller
ANSWER: The person is known, but the service did not check whether they may see this particular record. This check must be made on the server for each request.
WHY: Broken access control has the first place in the OWASP list of the most important risks. A number that is hard to guess makes it more difficult but does not replace the check.

## THEORY MEDIUM
Which security questions do you ask a supplier whose product becomes part of your solution?
ANSWER: Where is our data stored, and who can see it? How is it encrypted and separated from that of other customers? Does the product support our company login? Which certificates exist, and what do they cover? How quickly are security gaps closed, and how quickly are we informed of an incident? Which subcontractors are involved? How do we get our data out at the end, and when is it deleted?
WHY: The answers belong in the contract. A certificate may cover only the data centre and not the product; so I read the scope and not just the logo.

## THEORY MEDIUM
What is defence in depth, and why is a firewall alone not enough?
ANSWER: Several independent barriers lie one behind another, so that the failure of one does not open everything: protection at the edge, login, a check for each record, separate networks, encrypted data, records and alarms. A firewall lets permitted traffic through, and most attacks on applications use precisely this: a normal request with bad content or a stolen access. Whoever has got behind it should meet the next barrier.
WHY: Barriers should be of different kinds. Three firewalls of the same kind have the same gap.

## SCENARIO MEDIUM
The sales department wants customers to be able to collect without a code, "just by giving their name", because codes are annoying. What do you do?
ANSWER: I ask how often the code is a problem and why; perhaps it is lost among the emails. Then I weigh the danger: with a name anyone could collect somebody else's order, and staff would see names of others on the list. With plants paid for in the branch, the loss is small, so I look for a simple way: the code as a picture on the phone, a reminder on the day, and as an exception name plus email address, which the staff confirm. If payment online is added later, the exception must be limited to small amounts. The sales department decides, knowing the remaining risk.
WHY: Security is not an end in itself. The effort should fit the damage, and a workable exception is better than one that staff invent for themselves.

## SCENARIO HARD
Two weeks before the start, a security test finds eleven weaknesses: one critical, three high, seven medium. The start has been announced. How do you act?
ANSWER: I go through the findings with the testers and developers: can each really be exploited in our solution, and what would be the harm? The critical one is corrected before the start and tested again; otherwise there is no start. For the high ones I check whether they can be corrected, or weakened by a measure such as switching off a function or restricting access. The medium ones get a date and an owner. I inform the sponsor on the same day, with a recommendation. What remains open at the start is signed by the person responsible as an accepted risk with an end date.
WHY: The number of findings says little. It is important that the decision is made at the right level and in the open. For the next project, the test should take place in the pilot and not two weeks before the start.

## THEORY HARD
How do you design access for systems that talk to each other without a person being involved?
ANSWER: Each system gets an identity of its own, not a shared password. In the cloud I prefer identities assigned by the platform with access that is valid only for a short time, so that no secret has to be stored. Where this is not possible, the secret lies in a special store and is renewed automatically. Each identity gets only the rights for its task, and its calls are recorded. For partners outside, I use a separate access for each, for example by certificate or by OAuth with client credentials, which can be blocked one by one.
WHY: Such accesses are often forgotten, because nobody complains when they are too wide. They usually have no second factor, and thus are an attractive target.

## SCENARIO HARD
On Monday it is noticed that somebody downloaded 9,000 email addresses of customers through your solution on Saturday. What do you do in the first hours?
ANSWER: I alert the agreed people: security, management, data protection. We stop the outflow by blocking the access or the function used, and at the same time secure logs and evidence, because switching everything off could destroy traces. Then we clarify the extent: which data, whose, since when, is it still going on, which way? The data protection officer decides on the report to the authority; in the EU there is generally a period of 72 hours from when it became known. Customers are informed honestly, with advice such as beware of false emails. Then the gap is closed properly, and we look for the same pattern elsewhere. Afterwards we review why it took two days to notice.
WHY: Those who first think about who may decide what in the emergency lose the important hours. So the design includes a short plan with names and phone numbers, and an alarm for unusual amounts.

# Subtopic: Reliability

# Lesson

## TEXT Big picture
Reliability means that a solution does what it should, even if something goes wrong: a server fails, a supplier does not answer, somebody makes a mistake. Something always goes wrong sooner or later; so the question is not whether, but what then happens. Designs that think only of the good case look simple and stop completely with the first small failure. For a solutions architect, reliability above all means: which part of the business must go on, and with which simple means can that be achieved?

## TEXT Level 1: Basics
A restaurant whose card reader fails does not close. It takes cash or writes down the address. If the dishwasher breaks, there are paper plates for an evening. But without the stove nothing works, so there is a second one.

So reliability is not only about doubling. Often it is a simpler way for a short time.

Our example is online ordering with collection for 40 garden centres.

## TABLE Key terms
| Term | Meaning | Small example |
| Single point of failure | If it fails, everything stops | Only one database |
| Redundancy | A second one is ready | Two servers in two zones |
| Failover | Moving to the second one | Standby database takes over |
| Graceful degradation | Less, but still useful | Without pictures, with stock |
| Fallback | The simpler way in an emergency | Printed list in the morning |
| RTO | How long the recovery may take | 1 hour |
| RPO | How much data may be lost | 5 minutes |

## CODE First example
A table that belongs in every solution design. For each part, it says what the user notices when the part fails, and what then goes on. If a cell in the third column is empty, there is work to do.
```text
If this fails...       the customer sees...       and it goes on like this
---------------------  -------------------------  ----------------------------
Email supplier         code on the page           emails are sent later
Till system (files)    "ask in the branch" after  reservations of plants with
                       45 minutes                 a large stock only
Web shop               simple reserve page        200 plants, without pictures
Reservation service    "please call us"           branch writes on paper
Internet in a branch   nothing                    list from the morning is on
                                                  the tablet, sent later
One data centre zone   nothing, or a short pause  second zone takes over
```

## STEPS Level 2: Working knowledge
How to design reliability:
1. Divide the process into steps, and ask for each: what does an hour of failure cost, and what does a day cost?
2. Agree on RTO and RPO for the important steps.
3. Follow the path of a request and mark everything that exists only once, including people and suppliers.
4. For each such point choose one: double it, do without it for a while, have a simpler way, or accept it.
5. Use what the cloud offers, such as managed databases in several zones, before building anything yourself.
6. Plan backups, and practise the restore.
7. Try out the failures before the start: pull the plug and watch.

## DIAGRAM What goes on when parts fail
Customer -> Load balancer : two zones
Load balancer -> Service in zone A : half of the load
Load balancer -> Service in zone B : half of the load
Service in zone A -> Main database : reads and writes
Service in zone B -> Main database : reads and writes
Main database -> Standby in zone B : copies constantly
Main database -> Backup : daily and log
Service in zone A -> Queue : emails wait
Service in zone B -> Queue : emails wait

## TEXT Level 3: Advanced
Redundancy helps against broken devices but not against errors in the program. The same faulty version runs in both zones and fails in both. Most larger failures begin with a change. So careful releases and a quick way back often bring more reliability than a third server.

A second one that is never used does not work when it is needed. Its certificate has expired, its version is old, or it is too small. Therefore use both all the time, or switch over regularly on a quiet day. A reserve must also be able to carry the load alone: if two servers are each busy at 70 percent, one is not enough after a failure.

Hidden common points are nasty. Two data lines run through the same trench. Two suppliers use the same cloud region. Both zones need the same login service. Ask of each doubled part: what do the two have in common?

Timeouts and repetitions between systems decide whether a small failure stays small. If the email supplier answers slowly and our service waits 30 seconds, all its connections are soon busy waiting, and reserving stops because of an email. So the rule is: whatever is not needed for the answer is put into a queue.

People are part of it. If only one person knows how to restart the adapter, this person is a single point of failure, and will be on holiday on that day.

## CODE Production example
An experienced engineer uses the outbox pattern to connect reservation and email. It is better than calling the supplier while the customer waits: the reservation and the order to send are stored together or not at all, and a failure of the supplier delays only the email. The second statement lets several workers take work without getting in each other's way.
```sql
-- 1. In one transaction with the reservation
BEGIN;
INSERT INTO reservation (code, branch_id, email, expires_at)
VALUES ('7K2P9M', 17, 'customer@example.com', now() + interval '1 day');
INSERT INTO outgoing_message (kind, reservation_code)
VALUES ('COLLECTION_CODE', '7K2P9M');
COMMIT;

-- 2. A worker takes up to 20 messages that are due, and sends them
UPDATE outgoing_message
SET    attempts = attempts + 1,
       -- wait longer after each attempt: 1, 2, 4, 8 ... minutes, at most 1 hour
       next_attempt_at = now() + least(interval '1 minute' * power(2, attempts),
                                       interval '1 hour')
WHERE  id IN (SELECT id
              FROM   outgoing_message
              WHERE  sent_at IS NULL AND next_attempt_at <= now() AND attempts < 12
              ORDER  BY next_attempt_at
              LIMIT  20
              FOR UPDATE SKIP LOCKED)
RETURNING id, kind, reservation_code;

-- 3. After the supplier has accepted it
UPDATE outgoing_message SET sent_at = now() WHERE id = 1;
```

## TABLE This or that
| Aspect | Double it | Simpler way | Do it later | Accept it |
| Example | Two zones | Paper list | Queue for emails | Reports missing for a day |
| Cost | High | Low, needs practice | Low | None |
| User notices | Nothing | Less convenience | Delay | Function is missing |
| Danger | Same error in both | Nobody knows how | Queue grows unnoticed | Lasts longer than expected |
| Choose when | A pause costs a lot | People can step in | The result can wait | Little harm |

## TEXT Level 4: Architect
Ask for the cost of a failure in the language of the business. "An hour without reservations on an April Saturday costs about 700 orders" makes a decision possible. The same hour on a November night costs nothing. So the solution may be allowed to take an hour for recovery, except on ten days. On these ten days, somebody is on duty. That is cheaper than technology that is ready every night.

Simple solutions fail less often. Each additional part that should raise reliability can fail itself and has to be understood at night. Two zones with a managed database and a tested backup are the right level for most business solutions. Several regions with automatic switching are a different world, with their own errors.

In a solution of several suppliers, clarify who leads in a failure. If the shop, the service and the till system each have their own hotline, the customer's staff become the switchboard. Name one place that takes the report and coordinates, and practise it once with everybody.

Check the simpler way with the people who have to use it. "The branch writes it on paper" works only if there is a form, somebody knows where it is, and the notes are entered later. Then a failure is a nuisance and not a crisis.

## DIAGRAM One failure, several suppliers
Branch staff -> Single contact point : reports failure
Test order every 5 min -> Single contact point : often earlier
Single contact point -> Shop supplier : coordinates
Single contact point -> Project team : coordinates
Single contact point -> Till supplier : coordinates
Single contact point -> Branch managers : state every 30 min
Branch managers -> Paper form : go on like this

## TEXT A design decision
How should the database be protected? Option one: one database with a backup every night. Option two: a managed database with a standby in a second zone and restore to any point in time. Option three: databases in two regions that both accept writes.

You recommend option two. Option one could lose a whole day of reservations, and customers would arrive without an order. Option two costs about twice as much as a single database, a few hundred a month, and switches over within one or two minutes. Option three would protect against the failure of a whole region, but brings conflicts, for example the last plant sold twice. For such a rare case, the paper form is enough here. For a hospital or a payment system, you would calculate differently.

## LIST Common mistakes
- Doubling servers and forgetting the database behind them. Everything stops there. Follow the whole path.
- A reserve that is never tried. It fails when needed. Switch over regularly.
- Waiting for unimportant things. An email stops the sale. Put them in a queue.
- Confusing a copy with a backup. A deleted table is deleted in both. Keep states of the past.
- An emergency plan that only the architect knows. Nobody finds the form. Practise with the branches.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a single point of failure? | Explanation, example, two remedies |
| Working | What happens if the email supplier fails? | Queue, code on the page, repeat, alarm |
| Advanced | Two zones, and still a total failure. Why? | Common causes: version, database, login, load |
| Architect | How reliable must it be? | Cost of a failure per time, levels, price, people |

## LIST Remember
- Everything fails some day; plan what happens then.
- Say for each part what the user sees.
- A simpler way is often better than a second system.
- A reserve must be in use or be practised.
- Look for what the two copies have in common.
- What nobody waits for goes into a queue.
- One place coordinates when several suppliers are involved.

# Questions

## THEORY EASY
What is a single point of failure? Name a technical and a non-technical example.
ANSWER: It is a part that exists only once and whose failure stops the whole. Technical: the only database of a solution. Non-technical: the only employee who knows how the connection to the till system is restarted, or a supplier for whom there is no alternative. Remedies are a second one, a simpler way for the emergency, or making the process independent of the part.
WHY: Not every such point must be removed. If the failure does little harm or is very rare, it may be accepted, but knowingly and in writing.

## MULTIPLE_CHOICE MEDIUM
Two servers share the load, and each is busy at 70 percent. One fails. What happens?
OPTIONS:
( ) Nothing, because redundancy was planned
(*) The other would need 140 percent and is overloaded
( ) The other runs at 70 percent as before
( ) The load balancer halves the number of requests
ANSWER: The whole load now falls on one server. It gets slower or fails as well. To be safe with two, each may be busy at less than 50 percent.
WHY: With three servers, about 66 percent each is the limit if one may fail. The reserve therefore becomes relatively cheaper with more, smaller servers.

## THEORY MEDIUM
What is graceful degradation? Describe it with a web shop as an example.
ANSWER: If a part fails, the solution offers less but remains useful. If recommendations are missing, the page simply shows none. If the search is slow, there is a simple list by category. If the stock is out of date, it says "ask in the branch". The order itself is protected longest. For this, the unimportant parts must be separated from the important ones, with short timeouts and a prepared substitute.
WHY: The order in which functions may be dropped is decided by the business beforehand. And the reduced state must be visible to operation, or it goes unnoticed for weeks.

## THEORY MEDIUM
Why do many solutions fail in spite of redundancy?
ANSWER: Because the copies have a common cause. The same faulty version runs on both, both use the same database, the same login service, the same DNS entry or the same expired certificate. Or the remaining one is too small for the whole load. Or the switch itself does not work, because it was never tried. So I look for what the copies share, release changes step by step, and practise the switch.
WHY: Many larger failures are triggered by changes and not by broken devices. Doubling does not help there, but a quick way back does.

## SCENARIO MEDIUM
The internet connection in a branch fails on a Saturday for two hours. Customers with reservations are at the counter. What should your design provide for?
ANSWER: The tablet has a copy of the day's list, which is renewed as long as there is a connection. Staff can hand over orders with it; the hand-overs are stored on the device with a time and are sent later. The list shows how old it is. New online reservations for this branch are stopped after a short time, or are confirmed only later, because the branch does not receive them. If the tablet fails too, there is the list printed in the morning. I test this with one branch by switching off the connection.
WHY: When sending later, the same hand-over must not count twice, so each has its own number. A mobile connection as a second way is a cheap addition.

## SCENARIO HARD
The sponsor demands: "The solution must never fail." The budget is 5,000 a month for operation. How do you conduct the conversation?
ANSWER: I ask what is behind it: which failure would be the worst, and when? Then I show three levels with cost and with what they mean in hours per year, and add what people do in the meantime. For the garden centre, it comes out that ten Saturdays matter and that a paper form is acceptable for an hour. I recommend two zones, a managed database, a queue for everything that can wait, a reserve page, and somebody on duty on the ten days. That fits the budget. I state openly what is not covered, for example the failure of a whole region, and have the sponsor confirm it.
WHY: "Never" does not exist at any price. The sponsor needs the certainty that the remaining failures have been thought through and are bearable.

## THEORY HARD
What does the outbox pattern solve, and what remains to be done by the receiver?
ANSWER: A service wants to store something and also inform another system. If it does both one after the other, one may succeed and the other fail: a reservation without an email, or an email without a reservation. With the outbox, the message is stored in the same database transaction as the reservation. A separate worker sends it and repeats it until it has worked. So nothing is lost. But a message can be sent twice if the worker stops between sending and marking. The receiver must therefore recognise repetitions, for example by a message number.
WHY: The outbox also needs an alarm on the age of the oldest unsent message, otherwise a permanent failure remains invisible. A second email with the same code is harmless here; a second payment would not be.

## CODE_OUTPUT MEDIUM
A worker repeats failed messages with a growing pause. What does this Python program print?

```python
def pause_minutes(attempt, first=1, longest=60):
    return min(first * 2 ** attempt, longest)

pauses = [pause_minutes(attempt) for attempt in range(8)]
print(pauses)
print(sum(pauses))
```
ANSWER: It prints `[1, 2, 4, 8, 16, 32, 60, 60]` and `183`. The pause doubles each time until the upper limit of 60 minutes is reached. After eight attempts, about three hours have passed.
WHY: The short pauses at the beginning bridge small disturbances, the long ones spare a partner with a longer failure. With many messages, some chance should be added to each pause, so that they do not all come back at the same moment.

# Subtopic: Operability

# Lesson

## TEXT Big picture
Operability says how easily a solution can be run every day: noticing problems, helping users, correcting errors, installing updates. Most of a solution's life takes place after the project, and most of the cost as well. If nobody thought of it during the design, operation gets a black box. Then a developer has to look into the database for every small question. A solution that can be run well was designed with the people who run it, and gives them what they need to work on their own.

## TEXT Level 1: Basics
When you buy a washing machine, you hardly think of the filter. After a year it is blocked. With one machine it is at the front, behind a flap, with a drawing. With another you have to pull the machine out and unscrew the back. Both wash equally well. But one was built by somebody who thought of the time after the purchase.

Our example is online ordering with collection for 40 garden centres. From March on, it will be run by the IT department of the head office: three people who also look after everything else.

## TABLE Key terms
| Term | Meaning | Small example |
| Support levels | Who helps first, second, third | Hotline, IT, developers |
| Runbook | Steps for a known case | "Stock file is missing" |
| Health check | The system says how it is | Database reachable, file fresh |
| Self-service | Users or operation help themselves | Extend a reservation |
| Housekeeping | Regular cleaning up | Delete old emails |
| Hand-over | Operation takes responsibility | After 4 weeks together |
| Early-life support | Closer care after the start | Project team stays 4 weeks |

## CODE First example
An answer from the solution about its own state. It says not only "up" or "down", but also what is wrong, since when, and what this means for users. With this, somebody who did not build the solution knows what to do.
```json
{
  "state": "LIMITED",
  "meaning": "Customers can reserve. Branch 17 shows no stock.",
  "checks": [
    {"name": "database", "state": "OK"},
    {"name": "messages waiting", "state": "OK", "value": 3},
    {"name": "stock files", "state": "LATE",
     "details": "Branch 17, last file at 08:15",
     "help": "Runbook: stock file is missing"}
  ],
  "version": "1.8.2",
  "since": "2026-04-11T09:02:00+02:00"
}
```

## STEPS Level 2: Working knowledge
How to make a solution easy to run:
1. Ask early who will run it, with how many people, at what times and with which tools.
2. Collect the ten most probable questions and errors: "The customer has no code", "The plant is not there".
3. Plan for each how it is solved without a developer.
4. Build the few admin functions needed for it: search, correct, send again, with a record of who did it.
5. Connect the solution to the monitoring that already exists.
6. Write a runbook of one page for each alarm.
7. Let operation take part in the pilot, first watching, then leading.
8. Agree on when the hand-over counts as finished.

## DIAGRAM The way of a problem
Customer -> Branch staff : "no code came"
Branch staff -> Admin page : look, send again
Branch staff -> Service desk : cannot solve it
Service desk -> Head office IT : with runbook
Head office IT -> Developers : new error
Developers -> Solution : correct the cause
Monitoring -> Head office IT : often earlier
Developers -> Runbooks : add what is new

## TEXT Level 3: Advanced
The most expensive work in operation is small and frequent. If each day three customers have no code and each case takes ten minutes, that is over 100 hours a year. A button "send again" costs a day to build. So count the reasons for calls in the first weeks and remove the most frequent ones.

Settings need a place. If the opening hours of a branch are in the program, each change needs a release. But not everything should be adjustable: 200 settings produce combinations that nobody has tested. What changes in daily business belongs in an admin page, with a check and a history. What changes with the environment belongs in the configuration. The rest belongs in the code.

Think of the whole year. Certificates and keys expire, usually on a holiday. Contracts end. Tables grow. The range of plants changes with the season. A calendar with such dates is part of the hand-over, and an alarm four weeks before an expiry costs nothing.

Error messages are read by people at the counter. "Error 500" helps nobody. "This reservation ended yesterday at 18:00. You can extend it by one day" solves the case. A short number for each error helps operation to find the entry in the log.

## CODE Production example
A runbook as an experienced team writes it. It is better than a manual of 80 pages, because it begins with what the person on duty sees, says how urgent it is, has steps that can be copied, and says when to call whom. It was tried out by somebody who did not write it.
```markdown
# Stock file is missing or late

Alarm:     "Stock file of branch X older than 45 minutes"
Effect:    Customers see "ask in the branch". Reserving scarce plants
           is blocked. No danger for existing reservations.
Urgency:   Opening hours: within 1 hour. At night: next morning.

1. One branch or several?   Admin page > Stock > "Age of the files"
2. Several branches  ->  till supplier, hotline (see contacts, line 3).
   Tell them: "Export of stock files, since <time>, branches <numbers>"
3. One branch:
   a. Call the branch. Is the till computer switched on?
   b. Is the file in the error folder?  Admin page > Stock > "Refused"
      Reason "fewer than half of the lines": the export was interrupted.
      The branch starts it again:  Till > Evening > "Export stock"
4. Fresh again?  The alarm ends by itself after the next file.

Not solved after 1 hour:  developers on duty (contacts, line 1)
Tried out by: service desk, 14 February          Next review: August
```

## TABLE This or that
| Aspect | Own IT runs it | Supplier runs it | Development team runs it |
| Knows the company | Well | Little | Partly |
| Knows the solution | After the hand-over | Its own product | Best |
| Night and weekend | Rarely possible | For a price | Needs several people |
| Improves the causes | Only with developers | If the contract says so | Directly |
| Choose when | Office hours, stable solution | Few people of your own | The solution changes often |

## TEXT Level 4: Architect
The skills of those who run it are a constraint on the design. Three people who know Windows servers and a till system cannot look after a Kubernetes cluster with twelve services on the side. Either you choose managed services, or you plan training and staff, or an operating partner. The elegant solution that nobody can run is a bad one.

Ask for the cost of running before the decision: how many hours a week, which tools, which on-call duty? Two solutions with the same functions can differ here by a whole position. This figure belongs in the comparison of the options.

Do not define the hand-over by a date, but by conditions: operation has solved three real disturbances by itself, the restore was practised, all alarms have a runbook, the open errors are known. Before that, the project team carries the responsibility. This gives both sides the right incentive.

And keep the way back open. After the hand-over, developers should still see what happens in operation, for example in a monthly talk about the most frequent causes. Otherwise operation repairs the same thing for years, and nobody who could change it knows about it.

## DIAGRAM From project to operation
Head office IT -> Design : names its needs
Design -> Pilot, 3 branches : built and tried
Project team -> Pilot, 3 branches : leads, IT watches
Pilot, 3 branches -> Early-life support : 4 weeks
Head office IT -> Early-life support : leads, project helps
Early-life support -> Checklist met? : conditions, not date
Checklist met? -> Normal operation : IT is responsible
Normal operation -> Monthly talk : frequent causes
Monthly talk -> Project team : improvements

## TEXT A design decision
Who should run the solution? Option one: the three people of the head office IT, during office hours. Option two: an outside company around the clock. Option three: head office during the week, and on the ten strong Saturdays additionally the development team on duty.

You recommend option three. Branches are open until 18:00, and at night nobody collects a plant. Round-the-clock service would cost more per month than the whole cloud. On the strong Saturdays it is different: an hour of failure costs hundreds of orders, and the head office IT does not work. So these ten days are agreed separately. If the customer later sells throughout Europe and delivers to homes, option two should be calculated again.

## LIST Common mistakes
- Speaking to operation for the first time at the hand-over. It refuses, or suffers. Ask in the first weeks.
- Correcting data directly in the database. Nobody knows afterwards who changed what. Build small admin functions with a record.
- Alarms without instructions. Whoever is on duty calls the developer. Write one page for each alarm.
- Everything is adjustable. Untested combinations cause failures. Offer only settings with a real purpose.
- Handing over on a fixed date, whatever the state. Problems are passed on. Agree on conditions.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does operability mean? | Notice, help, correct, update, example |
| Working | What do you give to operation? | Health check, runbooks, admin functions, contacts, practice |
| Advanced | Every day developers must correct data | Count causes, self-service, remove the cause |
| Architect | The operating team has three people | Managed services, hours, duty, design follows skills |

## LIST Remember
- Ask in the first weeks who will run it.
- Operation must be able to solve the ten most frequent cases alone.
- Each alarm has one page of instructions.
- Write error messages for the person who reads them.
- Skills of the operators are a constraint.
- Hand over by conditions and not by date.
- Developers should go on seeing what happens in operation.

# Questions

## THEORY EASY
What belongs in a good runbook?
ANSWER: The alarm or message with which it begins, the effect on users, the urgency, and short steps that somebody can follow who did not build the solution: where to look, what to do, how to recognise that it has worked. Also whom to call if it does not help and after what time. It is about one page long, has been tried out by somebody else, and has a date for the next review.
WHY: A long explanation of the architecture does not belong in it. At night, the question is not how it works but what to do now.

## MULTIPLE_CHOICE EASY
The opening hours of the branches change several times a year. Where should they be kept?
OPTIONS:
( ) In the program code, because they rarely change
( ) In a file on each server
( ) In the memory of the person on duty
(*) In data that the business can change on an admin page, with a check and a history
ANSWER: This is a change in daily business. The people who know it should be able to make it without a release, and it should be visible who changed what.
WHY: The check prevents mistakes such as closing before opening. Not every value belongs there: technical limits which nobody in business understands are better kept in the configuration.

## THEORY MEDIUM
How do you recognise during the design whether a solution will be easy to run?
ANSWER: I go through typical cases with the later operators: a customer has no code, a file is missing, an update is due, an employee leaves the company. For each I ask: how do you notice it, where do you look, what can you do yourselves, whom do you need? If the answer is "ask a developer" or "look in the database", something is missing. I also count the products and technologies that would be new to the team, and the hours per week.
WHY: An hour with those who have run something similar brings more than any checklist. They know which small things cost time every day.

## THEORY MEDIUM
Why should a hand-over to operation depend on conditions and not on a date?
ANSWER: A date arrives whether or not everything is ready. Then unsolved problems are passed on, and the project team is already working elsewhere. Conditions such as "operation has solved three disturbances by itself", "the restore has been practised" and "every alarm has a runbook" show that the responsibility can really be carried. As long as they are not met, the project team stays responsible and thus has a reason to work on them.
WHY: So that this does not go on for ever, the conditions are few, checkable and agreed upon beforehand, and somebody decides in case of dispute.

## SCENARIO MEDIUM
Every day the operating team gets about 15 requests to correct reservations, and each time a developer changes the database. What do you do?
ANSWER: First I list the requests of two weeks by reason. Perhaps nine want an extension, four have a wrong email address, two something else. For the frequent ones I plan small functions: branch staff can extend by one day, the customer can correct the address through a link. Each change is recorded. In parallel I look for the cause: if so many want an extension, the period may be too short. Until then, the developers use tested scripts with a second person checking and not hand-written commands. Then I count again.
WHY: The admin function removes the work, the changed rule removes the reason. Direct access to the database should become the exception, for which there is a record.

## SCENARIO HARD
The solution is technically modern: 14 services on Kubernetes. The customer's IT has three people without experience of it, and is to take over in two months. What do you recommend?
ANSWER: I say openly that this does not fit and that two months of training will not change it. I show three ways with costs. First: simplify, combine the 14 services into a few, and run them on a managed platform without a cluster of one's own. Second: a partner runs the platform, and the IT looks after the business side. Third: additional staff with experience. For most customers of this size I would recommend the first, since 14 services hardly bring an advantage with one small team. Until it is done, the project team carries on operation under a contract with a clear end.
WHY: The real mistake was made at the design, when nobody asked who would run it. To hand over regardless would only shift the failure to a time when nobody is responsible for it.

## THEORY HARD
Which events over the course of a year must be planned for so that a solution remains reliable?
ANSWER: Certificates, keys and passwords that expire; contracts and licences; support ends for the operating system, database and libraries; changes to interfaces of suppliers; growing data and housekeeping; seasonal peaks and change of the range of products; public holidays and holidays of staff; clock changes; legal changes, for example tax rates; review of access rights; and the practice of restore and switch-over. I put them into a calendar with an owner and an alarm several weeks before.
WHY: Failures caused by an expired certificate are among the most avoidable of all. They happen because the date is known, but to nobody in particular.

## SCENARIO HARD
Half a year after the start, the solution runs, but the operators call it "the problem child". Management asks you why. How do you find out?
ANSWER: I spend a day or two with the operators and look at their work instead of asking for opinions. I count from the tickets of the last three months: number, reason, time, who solved it. Usually three or four reasons cause most of the work, for example late stock files, alarms without meaning, missing codes. For each I propose a measure with its cost and the hours saved. I also check the cooperation: do the developers learn of these problems at all? A monthly talk and a fixed share of development time for causes from operation often change more than a single correction. Management gets one page with figures and three proposals.
WHY: "Problem child" is a feeling with a real reason, but the loudest problem is not always the largest. The figures make sure that the money goes to the right place.

# Subtopic: Migration

# Lesson

## TEXT Big picture
Migration is the way from the present state to the new solution: moving data, changing processes, taking people along, switching off the old. It is often treated as the last small step, although it carries the greatest risk of the whole project. The new system may be excellent, but if customer orders are lost on the day of the switch, nobody will speak of its quality. Good migrations are boring. They consist of many small steps, each of which was practised, can be checked, and can be undone.

## TEXT Level 1: Basics
When you move house, you can take everything on one day. Or you first renovate the new flat, bring over a few boxes each evening, sleep there for a trial, and keep the old key for another two weeks. The second way takes longer, but nobody sits in the dark without a bed.

And before moving, you throw away what you no longer need.

Our example is online ordering with collection for 40 garden centres. Until now, reservations were taken by telephone and written on paper; some branches use a spreadsheet.

## TABLE Key terms
| Term | Meaning | Small example |
| Big bang | Everything switches at once | All 40 branches on Monday |
| Phased migration | Group by group | 3, then 12, then 25 branches |
| Parallel run | Old and new at the same time | Paper list for 2 more weeks |
| Cutover | The moment of the switch | Sunday, 18:00 to 22:00 |
| Rollback | Back to the old way | Until Wednesday at noon |
| Dress rehearsal | Practising with real data | Two weekends before |
| Decommissioning | Finally switching off the old | Delete spreadsheets, end contract |

## CODE First example
A cutover plan as a table. Each step has a time, a person and a way to recognise success. The most important line is in the middle: at 20:30 it is decided whether to go on or turn back. This rule was written down in advance, when everyone was calm.
```text
Sunday, 12 branches of group 2

Time   Step                                    Who      Done when
-----  --------------------------------------  -------  ----------------------
18:00  Branches stop writing in the old list   Branches 12 confirmations
18:15  Take over open reservations             Team     Script finished
19:15  Compare: number per branch, 10 samples  IT       Same in all 12
20:00  Test order in 3 branches                Branches Collected on the tablet
20:30  DECISION: go on or turn back            Sponsor  All of the above green
20:45  Show the new way on the website         Team     Visible for 12 branches
21:00  Message to all                          Team     Sent

Turn back if: differences in more than 1 branch, or a test order fails
twice. How: website stays as it is, old lists stay valid (20 minutes).
```

## STEPS Level 2: Working knowledge
How to plan a migration:
1. Record the present state: data, processes, interfaces, secret lists on people's desks.
2. Decide what will not be moved. Old, wrong and unused things stay behind.
3. Choose the way: all at once, by groups, or part by part.
4. Look at the old data early, and have it cleaned by those who know it.
5. Write the transfer as a program that can be run again and again.
6. Practise with real data until there are no surprises, and measure the time.
7. Set the conditions for turning back, with a person and a time.
8. Prepare people: training shortly before, help on the spot on the first days.
9. Switch off the old, with a date. Otherwise both live for ever.

## DIAGRAM Branch by branch to the new way
Old lists -> Clean the data : in each branch
Clean the data -> Rehearsal : with real data
Rehearsal -> Group 1: 3 branches : 4 weeks
Group 1: 3 branches -> Group 2: 12 branches : after corrections
Group 2: 12 branches -> Group 3: 25 branches : before April
Group 3: 25 branches -> Old lists end : fixed date
Group 2: 12 branches -> Back to old lists : if checks fail

## TEXT Level 3: Advanced
The period in between is the real difficulty. For weeks, some branches work in the old way and some in the new. The website must know which is which. Reports must add both up. If a customer orders in one and wants to collect in another, somebody must have thought of it. So draw the state in between just as carefully as the final one, and keep it as short as is reasonable.

In a parallel run, clarify which side counts. If staff enter everything twice, the lists differ after two days, and nobody knows which is right. One side leads, the other is only for comparison or for the way back.

Turning back becomes harder with each hour. As soon as new reservations exist only in the new solution, going back means bringing them into the old one. Either you plan this way too, or you name the point after which there is only forwards. Everyone must know this point.

The comparison afterwards is more than counting rows. Compare numbers per branch and status, sums of money, the oldest and the newest record, and a few cases by hand from beginning to end. Records that were refused go into a list with a reason, and a person decides on each.

Old rights and old accesses are forgotten easily. When the spreadsheet is no longer used, it still contains 5,000 email addresses. Deleting it is part of the migration.

## CODE Production example
An experienced engineer writes the transfer so that it can be repeated without harm, and so that errors are collected and not swallowed. It is better than a script that runs once, because after a stop it is simply started again, and because it returns figures for the comparison at the end.
```python
from collections import Counter


def migrate(old_rows, find_plant, save):
    """Transfers open reservations. May be run again: 'save' ignores known old ids."""
    result, refused = Counter(), []
    for row in old_rows:
        old_id = f"{row['branch']}-{row['line']}"
        if row["collected"]:
            result["left behind: already collected"] += 1
            continue
        plant = find_plant(row["plant"].strip().lower())
        if plant is None:
            refused.append((old_id, f"unknown plant: {row['plant']}"))
            continue
        if not 1 <= row["quantity"] <= 50:
            refused.append((old_id, f"impossible quantity: {row['quantity']}"))
            continue
        new = save(old_id, row["branch"], plant, row["quantity"])
        result["transferred" if new else "already there"] += 1
    result["refused"] = len(refused)
    # Nothing may disappear silently.
    assert sum(result.values()) == len(old_rows), "rows are missing in the count"
    return result, refused


if __name__ == "__main__":
    plants = {"lavender 2 l": 1, "rose": 2}
    saved = {}

    def save(old_id, *values):
        return saved.setdefault(old_id, values) is values

    rows = [
        {"branch": 17, "line": 1, "plant": "Lavender 2 l ", "quantity": 2, "collected": False},
        {"branch": 17, "line": 2, "plant": "Rose", "quantity": 1, "collected": True},
        {"branch": 17, "line": 3, "plant": "Lavendel", "quantity": 1, "collected": False},
        {"branch": 18, "line": 1, "plant": "rose", "quantity": 500, "collected": False},
    ]
    for run in (1, 2):
        counts, problems = migrate(rows, plants.get, save)
        print(run, dict(counts))
    print(problems)
```

## TABLE This or that
| Aspect | Big bang | By groups | Part by part (strangler) | Start empty |
| Duration of the transition | Hours | Weeks to months | Months to years | None |
| Risk per step | High | Low | Low | Low |
| Work for two systems | None | Yes, for a time | Yes, for a long time | Read the old one for a while |
| Way back | Hard | Easy per group | Easy per part | Easy |
| Choose when | Small, or cannot be divided | Many similar branches or customers | A large old system | Old data hardly matters |

## TEXT Level 4: Architect
Choose the order of the groups by what you want to learn. The first group should be willing and typical, but small. Then comes a difficult one: the branch with bad internet or the strictest manager. If it works there, the rest is routine. Whoever leaves the difficult ones to the end has them just before the date.

Mind the calendar of the business. Nobody changes a garden centre between March and June. The latest date for the last group is therefore the end of February, and if this is not reached, the rest waits until autumn. Agree on this beforehand, and it will not be a defeat.

Some of the costs lie outside the project: branches need hours for cleaning lists and for training. If nobody has planned for them, the migration takes place on the side, and badly. Name the number of hours per branch, and have the management confirm it.

Migration is also a chance to throw things away. Every special case in the old way that is moved over costs money for years. Ask of each: who needs this, and what happens without it? The old world often contains answers to questions that nobody asks any more.

And finish it. Many companies pay for old systems for years, because "somebody still looks something up there". Set a date, export what must be kept by law into a readable format, and celebrate the end.

## DIAGRAM Old and new side by side
Website -> Branch switch : which way is active?
Branch switch -> New reservation : groups 1 and 2
Branch switch -> Phone and paper : group 3 for now
New reservation -> Common report : figures
Phone and paper -> Weekly count : by hand
Weekly count -> Common report : until February
Common report -> Head office : one picture

## TEXT A design decision
The branches have about 900 open reservations in lists and spreadsheets. Option one: transfer all by program. Option two: start empty; old reservations are handled on paper until they end. Option three: have the staff enter them again by hand.

You recommend option two. A reservation lasts at most a few days, so after a week the old ones have settled themselves. The transfer would cost about eight days of work for data that is worthless soon afterwards, and the spellings differ in each branch. For a week, staff look at two lists; this is announced and bearable. If the reservations ran for months or were already paid for, option one with rehearsals would be the right way.

## LIST Common mistakes
- Treating migration as the last task. It shows then that the old data does not fit. Begin with it in discovery.
- Taking everything over. Rubbish moves along. Decide what stays behind.
- No agreed point for turning back. In the night, hope decides. Write down the conditions beforehand.
- Practising with invented data. The real data contains surprises. Use a protected copy of the real data.
- Never switching off the old. Two truths and double costs. Set a date and keep it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Big bang or by groups? | Difference, risk, way back, example |
| Working | How do you make sure that no data is lost? | Rehearsal, counts, samples, refused list |
| Advanced | An error is found two days after the switch | Point of no return, repair forwards, new data |
| Architect | Replace a 20-year-old core system | Part by part, order by risk and benefit, end date |

## LIST Remember
- Migration begins in discovery.
- Leave behind what nobody needs.
- Small steps, each of which can be undone.
- Transfer programs must be repeatable.
- Practise with real data and measure the time.
- Set the rule for turning back when everyone is calm.
- The migration ends when the old is switched off.

# Questions

## THEORY EASY
What is the difference between a big bang and a phased migration?
ANSWER: In a big bang, all users switch at the same moment. There is no time with two systems, but every error affects everyone, and the way back is hard. In a phased migration, groups follow one another, for example three branches, then twelve, then the rest. Errors affect few people, and each group learns from the one before. In return, old and new must run side by side for some time.
WHY: Phases need a sensible cut: branches, customers, countries. If everything is closely connected, such as the general ledger of a company, a well-practised single switch may be the better way.

## MULTIPLE_CHOICE EASY
When should the conditions for turning back be set?
OPTIONS:
( ) During the switch, when the first problem occurs
(*) Before the switch, in writing, with a person and a time
( ) After the switch, during the review
( ) Not at all, because it would show a lack of confidence
ANSWER: Under pressure at night, people hope that the next attempt will work. A rule from calmer times protects against this.
WHY: The condition must be measurable, such as "differences in more than one branch". And the time must be early enough for going back to be finished before opening.

## THEORY MEDIUM
How do you check after a data transfer that everything arrived correctly?
ANSWER: I compare totals on both sides: number of records per branch and status, sums of money, oldest and newest date. The sum of transferred, deliberately left out and refused records must equal the number in the old system. Then I compare a random sample field by field, and additionally the unusual cases such as very old, very large or with special characters. Finally, people from the business go through some known cases in the new system from beginning to end.
WHY: Equal numbers alone do not prove it: all prices might have been moved to the wrong column. That is why sums and samples of the content are added.

## THEORY MEDIUM
Why should a migration program be repeatable, and how do you achieve this?
ANSWER: Transfers are run many times: in tests, in rehearsals, and again after a stop. If a second run creates duplicates, each stop becomes a crisis. I store the identifier of the old system with each new record and make it unique. When run again, the program recognises what is there and leaves it or updates it. Errors in single records are collected and do not stop the rest. The program prints figures at the end.
WHY: The old identifier is useful for longer: for months, people will ask what has become of record 4711 from the old system.

## SCENARIO MEDIUM
During the pilot, staff keep their paper list "to be safe" and enter everything twice. How do you deal with it?
ANSWER: I ask what they do not trust. Perhaps the tablet lost an order once, or they are afraid of a failure of the internet. If there is a real error, it is corrected, and I tell them so. For the fear of failure, I offer something better: a list that is printed automatically in the morning. Then we agree on a date from which only the tablet counts, for example after two weeks without a difference, and compare both lists daily until then. I do not simply forbid the list, because it would continue in secret.
WHY: Paper lists are a sensible reaction of responsible people. They show where the solution does not yet deserve trust, and this is valuable information in a pilot.

## SCENARIO HARD
Two days after the switch of 12 branches, you discover that email addresses in 300 transferred reservations are swapped. Since then, 1,100 new reservations have been made. Do you turn back?
ANSWER: Turning back would endanger 1,100 correct new reservations, so I would repair forwards. First I stop sending emails for the affected ones, so that no further data goes to the wrong person. Then I determine the 300 exactly by means of the stored old identifiers, correct them from the old source, check a sample, and send the codes again. As personal data has reached the wrong people, the data protection officer is informed at once. The branches get a list of the affected orders. After that comes the review: why did the comparison on the evening not notice it? In future, samples are compared field by field.
WHY: After a certain point, going back is more dangerous than going on. This point should be named in the plan, together with the procedure for repairs afterwards.

## THEORY HARD
How does the strangler pattern work when replacing a large old system, and what are its difficulties?
ANSWER: A layer is placed in front of the old system through which all requests go. Then one function after another is built anew, and the layer directs its requests to the new part. The old one shrinks until it can be switched off. Difficulties: during the whole time, data must be exchanged between old and new, with a clear rule about which side leads for what. The layer must know the state. And many projects stop after the easy functions, so that both remain. So I plan the order with the switch-off in mind, and measure how much still runs in the old system.
WHY: The advantage is the early benefit and the low risk per step. The danger is the endless transition; therefore the last, unpleasant parts need a date and a budget from the start.

## SCENARIO HARD
A company wants to replace its 20-year-old order system within a year in one step. You are asked for your opinion. What do you advise?
ANSWER: I ask for the reason for the haste: end of support, one person who retires, cost? Then I name the risk: nobody knows all the rules in 20 years of code, and a single switch would show the gaps on the first day in all orders. I propose a different path: first record what the system really does, from data and logs and not only from documents. Then replace the part with the greatest benefit or the greatest danger, within a few months, behind a common layer. During this, we learn how long a part takes, and can give a sound estimate for the rest. If there is a fixed end date, I plan for it that the old system can be kept running in a protected environment for longer.
WHY: Large replacements in one step are among the projects that most often fail or take several times as long. An early first part is the best proof of whether the plan is realistic.
