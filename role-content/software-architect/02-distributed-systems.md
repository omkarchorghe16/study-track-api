# Topic: Distributed Systems

# Lesson

## TEXT Big picture
A distributed system is a group of computers that work together over a network and look like one system to the user. We build them because one computer is not enough: it can fail, it can be too small, or it can be too far from the users. The price is that parts now fail separately, messages get lost or arrive twice, and no single place knows the whole truth.

This topic covers the three questions every distributed design must answer. How equal must copies of data be? How do the parts talk without blocking each other? What happens when one of them fails?

## TEXT Level 1: Basics
Imagine three friends who keep one shopping list by phone. While everyone answers, the lists are the same. When one is out of reach, the other two must choose: wait, or go on and compare later. When a call breaks off in the middle, you do not know whether the friend heard you.

Computers have the same three problems: copies that differ, messages in doubt, and partners that are silent.

Our example is a ticket shop for concerts. It runs on several servers, and two customers must never get the same seat.

## TABLE Key terms
| Term | Meaning | In the ticket shop |
| Node | One computer or process of the system | One seat server |
| Replica | A copy of the same data on another node | A second copy of the seat plan |
| Partition | Nodes run but cannot reach each other | Two data centres lose their link |
| Consistency | How equal the copies look to a reader | Is seat A7 free everywhere? |
| Message broker | A server that stores and forwards messages | Passes on "ticket sold" |
| Idempotent | Doing it twice has the effect of doing it once | Marking A7 as sold |
| Resilience | Staying useful while parts fail | Selling without seat pictures |

## STEPS Level 2: Working knowledge
A practical order for designing a distributed flow:
1. Ask whether it must be distributed at all. One database on one server solves many problems for free.
2. Mark the data that must never be wrong, such as sold seats. It gets one owner and strict rules.
3. Mark the data that may be a little old, such as the number of visitors. It may be copied freely.
4. Decide for each step whether the user must wait for it. If not, send a message.
5. For each call and message, write down what happens if it is slow, lost or repeated.

## DIAGRAM The three questions in one system
Customer -> Ticket shop : buys seat
Ticket shop -> Seat database : strict, one owner
Seat database -> Read copy : may lag
Ticket shop -> Message broker : ticket sold
Message broker -> Email service : later
Message broker -> Statistics : later
Ticket shop -> Payment provider : timeout and retry

## TEXT Level 3: Advanced
The hard part is not the failure of a node but the uncertainty. If no answer comes, the other node may be dead, slow, or finished with a lost answer. From outside these look the same. Every timeout is therefore a guess.

Time is uncertain as well. Clocks of different computers drift apart, so timestamps from two nodes cannot safely say which event came first. Systems use version numbers or logical clocks where the order matters.

Agreement is possible but costs messages. Algorithms such as Raft let a group of nodes agree on one order of changes as long as a majority can talk to each other. Three nodes survive the loss of one, five survive two.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| May a reader see old data, and what happens when the network splits? | Consistency and CAP |
| How do parts talk without waiting, and what if a message comes twice? | Messaging and events |
| How do we keep one failure from stopping everything? | Resilience |

## TEXT Level 4: Architect
Each guarantee has a price in speed, availability or money. A design that gives every piece of data the strictest guarantee is slow and fragile. One that gives none loses money. So the architect's job is to sort: strict where a mistake is expensive, relaxed where nobody notices.

People are part of the system too. Failures that span several services need someone who sees the whole flow. Plan tracing, clear owners and practised recovery together with the services, not after the first outage.

## TEXT A design decision
The ticket shop opens a second region because foreign customers complain about slow pages. Option one: both regions may sell every seat. Option two: seat plans are shown from local copies everywhere, but each concert has one home region that sells its seats. The team takes option two. Browsing becomes fast, and double sales are impossible because one place decides. Buying stays slower for distant customers, and if the home region is down, its concerts cannot be sold. If continuous selling were worth more than an occasional double sale, for example with standing places, option one could win.

## LIST Common mistakes
- Treating a remote call like a local one. You notice it when one slow service freezes everything. Add timeouts and limits.
- Assuming that a message arrives exactly once. Customers get two emails or two charges. Make receivers idempotent.
- Using timestamps to decide which change is newer. Updates vanish without an error. Use versions.
- Distributing too early. A small team then spends its time on operations.

## LIST Remember
- Distribute only for a reason: failure, size or distance.
- No answer does not mean no effect.
- Strict where mistakes are expensive, relaxed elsewhere.
- Every message may be late, lost or repeated.
- A majority must be reachable to agree.
- Clocks on different machines do not agree.

# Subtopic: Consistency and CAP

# Lesson

## TEXT Big picture
As soon as data has more than one copy, the copies can differ for a while. Consistency describes what a reader may see during that time. The CAP theorem adds a hard limit: when the network splits the copies, a system must give up either consistency or availability. With one database on one machine nobody had to think about this. With copies in several places, somebody chooses, and it should be the designer and not chance.

## TEXT Level 1: Basics
Two shop assistants each have a printed list of free concert seats. While they can phone each other, both lists match. Then the line goes dead and a customer asks for seat A7. The assistant can say "I cannot sell now", which is safe but bad for business. Or they can sell and hope that the other did not sell it too.

That is CAP. The dead line is the partition. Refusing keeps consistency. Selling keeps availability. While the line is dead, nobody can have both.

Our example stays the ticket shop with copies of its seat plan.

## TABLE Key terms
| Term | Meaning | Small example |
| Consistency (in CAP) | Each read sees the latest finished write | A7 is sold for everyone at once |
| Availability (in CAP) | Every working node answers each request | Both servers keep answering |
| Partition | Messages between nodes are lost | The link between two sites fails |
| Eventual consistency | Copies become equal when writes stop | The list is right after some seconds |
| Replication lag | How far a copy is behind | The copy is 2 seconds old |
| Quorum | The number of copies that must agree | 2 of 3 |
| Linearizable | The system behaves like one single copy | No old seat status after a sale |

## CODE First example
The rule "one seat, one buyer" fits into one database statement. The condition on the status is the important part. The database runs the two competing updates one after the other, so only one of them finds the seat free. The program checks the number of changed rows: 1 means sold to you, 0 means too late.
```sql
UPDATE seats
SET    status = 'SOLD', buyer_id = 42
WHERE  seat = 'A7'
AND    status = 'FREE';
```

## STEPS Level 2: Working knowledge
How copies are used in daily work:
1. One node, the leader, accepts all writes.
2. It sends each change to its replicas. If it waits for a confirmation, the copy is synchronous; if not, it is asynchronous.
3. Reads that must be right go to the leader. Reads that may be old go to a replica.
4. A user who has just changed something is sent to the leader for a short time, so that they see their own change.
5. If the leader fails, a replica takes over. With asynchronous copies the last changes can be lost.

Step four is called read-your-own-writes. Its absence is the most common consistency bug that users report: "I saved it, and it is gone."

## DIAGRAM Reading from copies
Buyer -> Leader database : buys seat
Leader database -> Replica : copies with delay
Visitor -> Replica : views seat plan
Buyer -> Seat status page : opens
Seat status page -> Leader database : own changes
Visitor -> Seat status page : opens

## TEXT Level 3: Advanced
CAP speaks only about the time of a partition. Without one you can have both. But even then there is a choice, and the PACELC rule names it: if there is a Partition, choose Availability or Consistency; Else choose Latency or Consistency. Waiting for a copy in another region costs time at every write.

Some databases let you tune this with quorums. With N copies, a write waits for W of them and a read asks R. If R + W is greater than N, each read meets at least one copy with the latest finished write. With N = 3, W = 2 and R = 2 this holds. It is still not a complete guarantee of single-copy behaviour: concurrent writes and failed partial writes need extra rules.

Between strict and eventual there are useful middle steps. Read-your-own-writes, monotonic reads, where you never go back in time, and causal consistency, where an answer never appears before its question.

The C in ACID is another thing. There it means that a transaction keeps the rules of the data, such as "no negative stock". Mixing up the two is a classic interview trap.

## CODE Production example
The shop needs a hold: a customer has ten minutes to pay. This version is better than the first one for three reasons. It ends the hold by itself, so no cleaning job is needed for correctness. It uses the clock of the database only, so server clocks cannot disagree. And it returns the hold's version, which must be shown again at payment; a customer whose hold has expired and been taken by someone else cannot pay for the seat.
```sql
-- Take a hold if the seat is free or the old hold has ended.
UPDATE seats
SET    status = 'HELD',
       buyer_id = :buyer,
       held_until = now() + interval '10 minutes',
       version = version + 1
WHERE  concert_id = :concert
AND    seat = :seat
AND    (status = 'FREE'
        OR (status = 'HELD' AND held_until < now()))
RETURNING version;

-- Confirm after payment; 0 rows means the hold was lost.
UPDATE seats
SET    status = 'SOLD', held_until = NULL
WHERE  concert_id = :concert
AND    seat = :seat
AND    buyer_id = :buyer
AND    version = :version
AND    status = 'HELD';
```

## TABLE This or that
| Aspect | Strong consistency | Read-your-own-writes | Eventual consistency |
| Reader sees | Always the latest | Own changes at once | Possibly old data |
| During a partition | Some nodes refuse | Depends on where you read | All nodes answer |
| Write speed | Slower, waits for others | Fast | Fast |
| Typical use | Seats, money, stock | Profiles, settings | Counters, search, feeds |
| Choose when | A wrong value costs money | Users check their own work | Old data harms nobody |

## TEXT Level 4: Architect
Do not label a whole system CP or AP. Choose per kind of data, or even per operation. In the ticket shop, selling is strict, the seat map is a few seconds old, and the counter "300 people are looking" can be nearly anything.

Ask the business for the cost of a wrong answer against the cost of no answer. Airlines accept overbooking because a compensation is cheaper than an empty seat. A bank machine without a connection may still pay out small amounts, because the risk is small and limited. Often a business process repairs what technology would make expensive.

Strict consistency across continents has a floor in physics. A signal between Europe and America needs tens of milliseconds, and a majority vote needs at least one round trip. Keep the copies that must agree close together, or give each piece of data one home region.

## DIAGRAM One home region per concert
Customer in Asia -> Asia region : browses
Asia region -> Asia read copy : local, may lag
Asia region -> Europe region : sells seat
Customer in Europe -> Europe region : browses, buys
Europe region -> Seat leader : one decision place
Seat leader -> Standby : synchronous
Seat leader -> Asia read copy : asynchronous

## TEXT A design decision
The database of the shop needs a second copy. The limit: a sold seat must never be forgotten, and buying may take at most one second. Option one: an asynchronous copy, fast, but a crash can lose the last sales. Option two: a synchronous copy in another continent, safe, but each sale waits for the ocean. Option three: a synchronous copy in a second building of the same city, plus an asynchronous one far away.

The team takes option three. A sale waits only a few milliseconds more, and the loss of one building loses no sale. If the whole city fails, the last seconds may be lost; the business accepts this and can compare with the payment provider's records. If the law forbade any loss, the slow option two would be needed.

## LIST Common mistakes
- Reading from a replica right after writing. Users save twice. Send them to the leader for a moment.
- Checking first and updating later in two steps. Under load, two buyers get the seat. Put the condition into the update.
- Saying "we choose CA". Partitions happen without asking; you can only choose what happens then.
- Making everything strict to be safe. The system becomes slow and stops when one node is missing. Classify the data.
- Ignoring the lag. It grows quietly under load. Measure it and raise an alarm.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does CAP say? | Choice only during a partition; a correct meaning for each letter |
| Working | A user does not see their change. Why? | Replica lag; read your own writes from the leader |
| Advanced | Explain R + W greater than N | Overlap of copies, an example, and its limits |
| Architect | Which consistency for a booking system? | Different per data kind, cost of wrong answers, home region |

## LIST Remember
- CAP is a choice during a partition, not a menu of three.
- Without a partition the choice is latency or consistency.
- Consistency in CAP is not the C in ACID.
- Choose per kind of data and ask what a wrong answer costs.
- Put the check and the change into one atomic step.
- Users must see their own changes.
- Measure replication lag.

# Questions

## THEORY EASY
What is replication lag, and how can a user notice it?
ANSWER: It is the time a copy of the data is behind the leader, because changes are sent to it after they are saved. A user notices it when they change something, the next page reads from the copy, and the change seems to be gone. The usual cure is to read from the leader for a short time after a user's own write.
WHY: The lag is normally small but grows under heavy writes or long queries on the replica. So it needs an alarm, and code must not assume a fixed value.

## MULTIPLE_CHOICE EASY
Two data centres can no longer reach each other. A system keeps accepting writes in both. What has it given up?
OPTIONS:
(*) Consistency
( ) Availability
( ) Partition tolerance
( ) Durability
ANSWER: Both sides keep answering, so the system stays available, but their data can now differ. It has given up consistency for the time of the partition and must merge the changes later.
WHY: Partition tolerance is not given up: the partition is there and the system continues. Durability is about not losing saved data and is not part of CAP.

## THEORY MEDIUM
What is the difference between consistency in CAP and consistency in ACID?
ANSWER: In CAP it means that all readers see the latest completed write, as if there were only one copy. In ACID it means that a transaction moves the database from one valid state to another, so that rules such as unique keys and foreign keys hold. The first is about copies on several nodes, the second about rules inside one database.
WHY: A single database can satisfy ACID while its read replica shows old data. So "we use an ACID database" does not answer a question about reads from replicas.

## THEORY MEDIUM
What does the PACELC rule add to CAP?
ANSWER: CAP only describes the choice during a partition. PACELC continues: else, when the network is healthy, you still choose between latency and consistency. A write that waits for copies far away is safe but slow; one that does not wait is fast, but readers elsewhere may see old data. Since partitions are rare, this second choice shapes daily behaviour more than the first.
WHY: Many designs are discussed as CP or AP although the real complaint of the users is slow writes, which is the latency part.

## THEORY HARD
A store keeps 5 copies of each value. Which read and write quorums make reads overlap with the latest write, and how do you choose among them?
ANSWER: Reads and writes overlap when R + W is greater than 5. For example W = 3 and R = 3 is balanced and both survive two failed nodes. W = 5 and R = 1 makes reads very cheap, but one failed node blocks all writes. W = 1 and R = 5 is the reverse, and a write kept by only one node can be lost. I choose by the share of reads and writes and by the number of failures each must survive.
WHY: Overlap alone does not give single-copy behaviour. Two writes at the same time still need an order, and a write that reached only one node before it failed can appear and disappear.

## SCENARIO HARD
In a seat reservation system, two customers sometimes buy the same seat under heavy load. The code reads the seat, checks that it is free, and then saves it. How do you fix it?
ANSWER: The check and the change are two steps, so two requests can both see the seat as free. I join them into one atomic step: an update with the condition `status = 'FREE'`, and only the request that changed one row wins. A unique constraint on concert and seat in the table of sales is a second safety net. I would add a test with many parallel requests for one seat, and correct the double sales that already exist together with the business.
WHY: A lock in the application's memory does not help once there is more than one server. A longer transaction alone does not help either at the usual isolation level "read committed", because both transactions may read the free seat before either writes.

## SCENARIO MEDIUM
Product managers want the number of "people viewing this concert" to be exact in real time, on all servers. What do you propose?
ANSWER: I ask what decision depends on the exact number. Usually none does; it should create a feeling of demand. Then I propose an approximate counter: each server counts locally and sends its number every few seconds, and the page shows the sum, perhaps rounded. It costs almost nothing and continues when a server is missing. An exact number would need coordination at every page view and would slow down the busiest pages.
WHY: The skill is to match the guarantee to the value of the data. The same people would rightly refuse an approximate number of sold seats.

## CODE_OUTPUT HARD
Two customers run this at the same time in PostgreSQL with the default isolation level. The seat is free at the start. How many rows does each `UPDATE` report?

```sql
BEGIN;
UPDATE seats SET status = 'SOLD', buyer_id = 1
WHERE seat = 'A7' AND status = 'FREE';
COMMIT;
```
ANSWER: One reports 1 row and the other 0 rows. The second update waits for the row lock of the first. After the first commits, PostgreSQL checks the condition again on the new version of the row, finds the status SOLD, and changes nothing.
WHY: The default level is "read committed". The waiting update checks its condition again after the lock is released. The program must look at the number of changed rows; ignoring it is the usual mistake, because no error is raised.

# Subtopic: Messaging and events

# Lesson

## TEXT Big picture
With messaging, one program hands a message to a broker and goes on working; another program takes it when it is ready. With direct calls, both must be up at the same time, and the slower one sets the speed. Companies met this problem early when they connected systems that were not always online. A broker in the middle stores the message until it is processed. The sender gains independence, and the design must now cope with messages that are late or come twice.

## TEXT Level 1: Basics
A phone call needs both people at the same time. A letter does not: you drop it into the letter box and leave. The post keeps it until the receiver opens it. But you do not know when it is read, and if you send it again to be safe, the receiver may get two.

A message is the letter and the broker is the post office.

Our example is a ticket shop. After a sale, an email must be sent, the statistics must be updated and the entry gates must learn the new ticket.

## TABLE Key terms
| Term | Meaning | Small example |
| Producer and consumer | The sender and the receiver of messages | Shop and email service |
| Queue | Each message is handled by one consumer | One email per sale |
| Topic with subscriptions | Every subscriber gets each message | Email, statistics and gates |
| Command | A request to do something | Send this email |
| Event | A fact that has happened | Ticket sold |
| Acknowledgement | The consumer says "done" | The message is not sent again |
| Dead-letter queue | A place for messages that keep failing | A sale with a broken address |

## CODE First example
The smallest useful event. The name is in the past tense because it states a fact. The event id makes a repeated message recognisable. The rest is what receivers need, so they do not have to call the shop back.
```json
{
  "eventId": "0f8b2c1e-6a77-4c39-9a56-2f1f6f0a9d11",
  "type": "TicketSold",
  "occurredAt": "2026-05-04T18:22:31Z",
  "ticketId": 98117,
  "concertId": 512,
  "seat": "A7",
  "email": "buyer@example.com"
}
```

## STEPS Level 2: Working knowledge
The life of a message:
1. The shop saves the sale and publishes the event to the broker.
2. The broker stores it and confirms.
3. Each interested consumer receives its own copy.
4. The consumer does its work and then acknowledges.
5. If it crashes before the acknowledgement, the broker delivers the message again.
6. If the message fails several times, it moves to the dead-letter queue and somebody is told.

Step five is why the normal guarantee is called at-least-once. A crash after the work but before the acknowledgement leads to a second delivery. So consumers must be idempotent: handling the same message twice must have the same effect as once.

## DIAGRAM One event, three reactions
Ticket shop -> Broker : TicketSold
Broker -> Email service : own copy
Broker -> Statistics : own copy
Broker -> Entry gates : own copy
Email service -> Dead-letter queue : after 5 failures
Dead-letter queue -> Support team : alerts

## TEXT Level 3: Advanced
Order is limited. In a log-based broker such as Kafka, a topic is divided into partitions, and order is kept only inside one partition. Messages with the same key go to the same partition, as long as the number of partitions does not change. If you use the ticket id as key, "sold" comes before "cancelled" for that ticket, while different tickets are handled in parallel.

Parallel work has the same limit. Within one consumer group, each partition is read by one consumer at a time. Twelve partitions can feed at most twelve active consumers.

The dual write is the most dangerous trap. The shop saves the sale and then publishes the event. If it crashes in between, the sale exists but nobody hears of it. The other order is no better. The transactional outbox solves this: the event is written to a table in the same transaction as the sale, and a separate process sends it from there. It may be sent twice, but it is never lost.

Exactly-once is often promised and is always limited. Kafka can do it for flows that read from Kafka and write to Kafka. An email or a card payment lies outside, and needs idempotency.

## CODE Production example
The consumer of the entry gates as an experienced engineer writes it, with Spring. It stores the event id and its result in one transaction. A repeated message meets the primary key of the table and is skipped. That is better than a check in memory, because it survives a restart and works with several copies of the consumer.
```java
@Component
class TicketSoldConsumer {
    private final JdbcTemplate jdbc;

    TicketSoldConsumer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @KafkaListener(topics = "ticket-sold", groupId = "entry-gates")
    @Transactional
    public void onTicketSold(TicketSold event) {
        int firstTime = jdbc.update("""
                INSERT INTO processed_events (event_id) VALUES (?)
                ON CONFLICT (event_id) DO NOTHING""", event.eventId());
        if (firstTime == 0) {
            return; // delivered again: the work is done already
        }
        jdbc.update("INSERT INTO valid_tickets (ticket_id, seat) VALUES (?, ?)",
                event.ticketId(), event.seat());
    }
}
```

## TABLE This or that
| Aspect | Direct call (HTTP) | Queue | Event log |
| Receiver must be up | Yes | No | No |
| Receivers of one message | One | One of a group | Every group |
| After reading | Nothing is kept | Message is removed | Kept for a set time |
| Read again later | No | Usually no | Yes, from any kept position |
| Example | REST, gRPC | RabbitMQ, Amazon SQS | Apache Kafka |
| Choose when | You need the answer now | Work should be spread | Many readers, history matters |

## TEXT Level 4: Architect
Messaging moves complexity; it does not remove it. The ticket shop no longer fails when the email service is down. But the question "why did this customer get no email?" now crosses three systems. Put a correlation id into every message, watch the age of the oldest waiting message, and decide who looks into the dead-letter queue. A queue without an owner is a place where data is quietly lost.

Events are a public contract, like an API. Others depend on their fields. Add fields freely, never change the meaning of an existing one, and check compatibility automatically with a schema registry. Personal data in events deserves care: a log that keeps events for years also keeps email addresses, and a request for deletion must reach them.

A broker is a central dependency. It needs several nodes, tested upgrades and enough disk for the longest outage of a consumer.

## DIAGRAM Events across the company
Ticket shop -> Outbox table : same transaction
Outbox table -> Relay : reads new rows
Relay -> Event broker : publishes
Schema registry -> Event broker : checks format
Event broker -> Entry gates : ticket list
Event broker -> Data platform : keeps history
Event broker -> Email service : confirmation
Monitoring -> Event broker : watches lag

## TEXT A design decision
After a sale, the payment must be captured and an email sent. The page must answer within two seconds. Option one: call both directly. Option two: send both as messages. Option three: call the payment directly and send the email as a message.

The team chooses option three. The customer must know at once whether the payment worked, so waiting makes sense there. Nobody needs to wait for an email, and the email provider is sometimes down for minutes. If payment became slow, for example with bank transfers, the page would show "payment pending" and option two would be better.

## LIST Common mistakes
- Consumers that are not idempotent. After a restart, customers get two emails. Store the event id with the result.
- Saving and publishing as two steps. Events are missing after a crash. Use an outbox.
- Retrying a broken message for ever. It blocks everything behind it. Limit the attempts and use a dead-letter queue.
- Expecting a global order. Rare, strange errors appear under load. Choose a key and accept order per key.
- Commands disguised as events. The sender still controls the receiver. Name facts, not wishes.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Queue or topic? | One receiver against all subscribers, with an example |
| Working | A consumer crashes halfway. What happens? | Delivery again, at-least-once, idempotency |
| Advanced | Save and publish safely | The dual write problem, outbox, possible duplicates |
| Architect | Events or calls between ten teams? | Need for an answer, contracts, ownership, tracing, cost |

## LIST Remember
- Use a call when you need the answer, a message when you do not.
- At-least-once is normal, so make consumers idempotent.
- Order holds per key, not for everything.
- Saving and publishing needs an outbox.
- Failed messages need a place and an owner.
- Events are a public contract.
- Watch the age of the oldest waiting message.

# Questions

## THEORY EASY
What is the difference between a command and an event?
ANSWER: A command asks one receiver to do something, such as "ReserveSeat", and may be refused. An event states that something has happened, such as "SeatReserved"; it cannot be refused, and any number of receivers may react. The sender of a command knows who should act; the sender of an event does not need to know.
WHY: The names show it: commands use the imperative, events the past tense. An event called "SendInvoice" is a hidden command, and the sender then depends on somebody doing it.

## THEORY MEDIUM
What is a dead-letter queue, and how should it be operated?
ANSWER: It is a separate queue for messages that could not be processed after a limited number of attempts. It keeps one broken message from blocking the others and keeps the evidence. To be useful it needs an alarm when something arrives, a person or team that owns it, the reason of the failure stored with the message, and a tested way to send messages back after the bug is fixed.
WHY: Without an owner it is only a slow way to lose data. Sending messages back also requires idempotent consumers, because part of the work may already be done.

## MULTIPLE_CHOICE MEDIUM
A Kafka topic has 6 partitions. A consumer group has 8 running consumers. What happens?
OPTIONS:
( ) All 8 share the messages evenly
( ) Kafka adds 2 partitions automatically
( ) Each message is processed by all 8 consumers
(*) 6 consumers get one partition each, and 2 wait idle
ANSWER: Within one group, a partition is assigned to only one consumer at a time. Six partitions therefore keep at most six consumers busy. The other two take over when one fails.
WHY: To work with more consumers you need more partitions. Adding them later changes which partition a key goes to, so the order per key is not kept across the change. Every message reaches several consumers only when they are in different groups.

## THEORY MEDIUM
What do at-most-once, at-least-once and exactly-once delivery mean?
ANSWER: At-most-once: the message is confirmed before the work, so a crash loses it. At-least-once: it is confirmed after the work, so a crash leads to a repetition. Exactly-once: the effect happens a single time. In practice this is at-least-once delivery with a consumer that recognises repetitions, or a transaction that joins the reading position and the result in one system.
WHY: For effects outside that system, such as an email or a payment, no broker can promise it. There you need an idempotency key at the receiver.

## SCENARIO HARD
A new release of a consumer had a bug, and for three days it stored wrong totals. The events are in Kafka and are kept for 14 days. How do you repair the data?
ANSWER: I first fix the bug and test it with a copy of the events. Then I let a new consumer group read from before the faulty release and build the totals into a new table. While it catches up, the old table stays in use. I compare both, switch the readers to the new table and delete the old one later. Before that, I make sure that replaying causes no outside effects, such as emails being sent again.
WHY: This is a main benefit of an event log over a queue: the history can be read again. Writing the replay directly over the live table is risky, because users see half-finished totals and there is no way back.

## THEORY HARD
How do you change the format of an event that many teams consume?
ANSWER: I make compatible changes whenever possible: add optional fields with a default and never rename, remove or reuse a field. A schema registry checks this in the build. For a breaking change I publish a new version next to the old one, for example a new topic or type, tell the consumers, measure who still reads the old one, and stop it after an agreed date. Consumers ignore fields that they do not know.
WHY: Producer and consumers are released at different times, and old events may still be stored. So a new reader must understand old data, and an old reader must survive new data.

## CODING HARD
Show how a transactional outbox is written in SQL: the sale and its event must be saved together, and a relay must fetch events safely even when two relays run.
ANSWER: The sale and the event are written in one transaction, so both exist or neither does. The relay locks a batch of unsent rows with `FOR UPDATE SKIP LOCKED`, publishes them and marks them as sent in the same transaction. A second relay skips the locked rows and takes others.
WHY: If the relay crashes after publishing but before the commit, the events are sent again, so consumers must be idempotent. Two relays can also mix up the order; if order per ticket matters, run one relay or divide the rows by key.
EXAMPLE:
```sql
-- 1. In the shop, one transaction
BEGIN;
INSERT INTO sales (ticket_id, buyer_id) VALUES (98117, 42);
INSERT INTO outbox (event_id, type, payload)
VALUES (gen_random_uuid(), 'TicketSold', '{"ticketId": 98117}');
COMMIT;

-- 2. In the relay, one transaction per batch
BEGIN;
SELECT event_id, type, payload
FROM   outbox
WHERE  sent_at IS NULL
ORDER  BY created_at
LIMIT  100
FOR UPDATE SKIP LOCKED;
-- publish each row to the broker, wait for its confirmation, then
UPDATE outbox SET sent_at = now() WHERE event_id = ANY (:published_ids);
COMMIT;
```

## SCENARIO MEDIUM
The waiting time in a queue grows every evening and is back to normal by morning. What do you check, and what do you change?
ANSWER: The consumers handle fewer messages per second than arrive in the evening. I measure the arrival rate, the time per message and what the consumers wait for. If they wait for a slow database call, I fix that or work in batches. If each message is simply expensive, I add consumers, as long as the partitions and the database allow it. I also ask whether the delay matters: a report may be late, a ticket for tonight may not. An alarm on the age of the oldest message shows the problem in the terms of the user.
WHY: The number of waiting messages alone says little; 10,000 can be a second or an hour of work. Adding consumers when the database is the bottleneck makes things worse.

# Subtopic: Resilience

# Lesson

## TEXT Big picture
Resilience is the ability of a system to stay useful while some of its parts fail. In a large system something is always broken: a disk, a network link, a provider. Earlier designs tried to prevent every failure with expensive hardware. Resilient designs accept that failures happen and limit how far they spread. The user then loses a picture or waits a moment, but can still buy the ticket.

## TEXT Level 1: Basics
A ship is divided by walls into watertight rooms. A hole fills one room, not the ship. Nobody hopes that there will never be a hole; the design assumes one.

Software needs the same walls. If the service for concert pictures hangs, buying a ticket must still work.

Our example is the page of a ticket shop that calls three others: seats, payment and recommendations. Only the first two are needed to sell.

## TABLE Key terms
| Term | Meaning | Small example |
| Timeout | The longest time you wait for an answer | Give up after 800 ms |
| Retry | Trying again after a failure | Ask again after a short pause |
| Backoff and jitter | Growing pauses with a random part | About 100, 200, 400 ms |
| Circuit breaker | Stops calls to a service that keeps failing | No calls for 30 seconds |
| Bulkhead | Separate, limited resources per dependency | At most 20 calls for pictures |
| Fallback | What you do instead | Show popular concerts |
| Blast radius | How much one failure can affect | Only the recommendations box |

## CODE First example
The smallest step is a timeout. Without the marked line, Java's HTTP client waits without a limit for a response. A hanging service then holds one thread of the shop per visitor until none are left.
```java
HttpClient client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofMillis(300))
        .build();

HttpRequest request = HttpRequest.newBuilder(URI.create("https://seats.example/concerts/512"))
        .timeout(Duration.ofMillis(800)) // the important line
        .build();

HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
```

## STEPS Level 2: Working knowledge
The protections are built up in this order for every remote call:
1. Timeout: a little above the slowest normal answer, and below the time the user will wait.
2. Retry: only for failures that may pass, only for calls that are safe to repeat, two or three times at most, with backoff and jitter.
3. Circuit breaker: after many failures, stop calling for a while, then let a few test calls through.
4. Bulkhead: limit how many calls to this service may run at once.
5. Fallback: decide with the business what the user sees instead.

A circuit breaker has three states. Closed is normal. Open means that calls fail at once. Half-open lets a few calls through to see whether the service has recovered.

## DIAGRAM States of a circuit breaker
Closed: calls pass -> Open: calls fail fast : too many failures
Open: calls fail fast -> Half-open: few test calls : after waiting time
Half-open: few test calls -> Closed: calls pass : tests succeed
Half-open: few test calls -> Open: calls fail fast : a test fails

## TEXT Level 3: Advanced
Slow is worse than dead. A dead service answers with an error at once. A slow one holds threads, connections and memory of everyone who waits. This is how a small problem becomes a cascading failure: the caller runs out of threads, then its own callers do.

Retries multiply. If three layers each try three times, one user click can become 27 calls to the lowest service. Retry in one layer only, usually the one closest to the failing call, and limit retries to a share of the traffic. This limit is called a retry budget.

Clients that fail together also retry together. Without a random part in the pause, they hit the recovering service in waves. Jitter spreads them.

Under overload, the best answer is a quick refusal. Load shedding rejects some requests early with the status 503, or 429 when one client sends too many, so that the accepted ones finish in time. Without it, the server works on requests whose users have already left.

## CODE Production example
The recommendations call as an experienced engineer writes it, with the library Resilience4j. The bulkhead limits parallel calls, the breaker stops calling when half of the recent calls fail or are slow, and the fallback shows popular concerts. The HTTP client underneath keeps its timeout. It is better than the first example, because a broken service now costs the page neither time nor threads, only a box with less personal content.
```java
CircuitBreaker breaker = CircuitBreaker.of("recommendations",
        CircuitBreakerConfig.custom()
                .slidingWindowSize(50)
                .minimumNumberOfCalls(20)
                .failureRateThreshold(50)
                .slowCallDurationThreshold(Duration.ofMillis(500))
                .slowCallRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .permittedNumberOfCallsInHalfOpenState(5)
                .build());

Bulkhead bulkhead = Bulkhead.of("recommendations",
        BulkheadConfig.custom()
                .maxConcurrentCalls(20)
                .maxWaitDuration(Duration.ZERO) // full: do not queue
                .build());

Supplier<List<Concert>> call = Decorators
        .ofSupplier(() -> recommendationClient.fetchFor(userId))
        .withCircuitBreaker(breaker)
        .withBulkhead(bulkhead)
        .withFallback(error -> popularConcerts.fromCache())
        .decorate();

List<Concert> shown = call.get();
```

## TABLE This or that
| Aspect | Retry | Circuit breaker | Bulkhead | Load shedding |
| Protects | One request | Caller and called service | The caller | The called service |
| Idea | Try again | Stop trying for a while | Limit parallel use | Refuse early |
| Danger | More load | Opens for a harmless cause | Limit set too low | Refuses good requests |
| Choose when | Failures are short and rare | Failures last | One slow part could take all threads | Demand exceeds capacity |

## TEXT Level 4: Architect
Resilience begins with a sorted list: which functions must survive, and which may disappear? In the ticket shop, selling and entry come first, then the seat map, then recommendations. For each, the business decides on the fallback. "Sell without checking the payment" is a business risk that an engineer must not take alone.

Look for shared fate. Two copies on one machine, in one data centre or behind one configuration fail together. Many large outages are caused by a change that reached all copies at once, not by hardware. Roll out changes in steps, and keep an easy way back.

The best resilience is a dependency that is not needed at all. The entry gates can load the ticket list before the concert and work offline. That is worth more than any circuit breaker.

Protections that are never tested do not work when needed. Practise: switch off a service on purpose, first in a test environment and later, carefully, in production.

## DIAGRAM Walls inside the ticket shop
Customer -> Load balancer : requests
Load balancer -> Ticket shop : sheds overload
Ticket shop -> Seat service : required, short timeout
Ticket shop -> Payment provider : retry with key
Ticket shop -> Recommendations : breaker, optional
Recommendations -> Popular concerts cache : fallback
Seat service -> Entry gates : ticket list in advance
Entry gates -> Local copy : works offline

## TEXT A design decision
The payment provider is down for about ten minutes each month, sometimes during a big sale. Option one: show an error and lose the sales. Option two: hold the seat, accept the order as "payment pending" and collect the money later. Option three: add a second payment provider.

The team starts with option two. It needs no new contract, and the seat hold already exists; the risk is that some later payments fail, and those seats return to sale. Option three costs a second integration, two sets of accounting and constant testing. It becomes right when the lost sales exceed these costs, or when one provider's outages last hours.

## LIST Common mistakes
- No timeout, or one of 30 seconds. All threads are busy while the processor is idle. Set it from measured response times.
- Retrying a payment without an idempotency key. Customers pay twice. Send the same key with each attempt.
- Retrying errors that cannot pass, such as 400. It only adds load. Retry timeouts, connection failures and 503.
- A fallback that needs the same broken service or database. It fails as well. Test it with the service switched off.
- A health check that includes every dependency. One broken service then takes all copies out of the load balancer. Check only what this copy itself needs.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why does each remote call need a timeout? | Held threads, spreading failure, how to choose the value |
| Working | Explain a circuit breaker | Three states, what opens it, what the user sees |
| Advanced | How do retries cause an outage? | Multiplication by layers, waves, budget and jitter |
| Architect | Make checkout survive a provider outage | Ranked functions, business fallback, cost of a second provider |

## LIST Remember
- Something is always broken; limit how far it spreads.
- Slow is more dangerous than dead.
- Set a timeout for every remote call.
- Retry in one layer only, with backoff, jitter and a limit.
- The fallback is a business decision.
- Copies that share a cause fail together.
- Untested protection is a hope, not a protection.

# Questions

## THEORY EASY
What is graceful degradation? Give an example.
ANSWER: The system offers less instead of nothing when a part fails. If the recommendation service of a shop is down, the page shows popular products or leaves the box out, while search and checkout keep working. It requires knowing which functions are essential and what to show instead of the others.
WHY: What may be left out is a business question. A silent fallback also needs a metric, or nobody notices that the good version has been missing for weeks.

## THEORY MEDIUM
What is the bulkhead pattern?
ANSWER: Each dependency gets its own limited share of resources, for example its own connection pool or a maximum number of parallel calls. When one dependency becomes slow, only its share is used up and the rest of the program keeps working. The name comes from the walls that divide a ship into watertight rooms.
WHY: A timeout alone is not enough. With 200 threads and a timeout of 2 seconds, 100 slow calls per second already occupy all of them.

## MULTIPLE_CHOICE MEDIUM
Which failed call may be retried automatically without further measures?
OPTIONS:
(*) A GET that ended with status 503
( ) A POST that creates a payment and ended with a timeout
( ) A POST that ended with status 400
( ) A GET that ended with status 404
ANSWER: A GET does not change anything, and 503 means that the service is unavailable for the moment, so another attempt after a short pause is safe and may succeed.
WHY: The timed-out payment may have been carried out, so it needs an idempotency key. 400 says that the request itself is wrong, and 404 that the resource does not exist; repeating them brings the same answer.

## THEORY MEDIUM
Why do retries need exponential backoff and jitter?
ANSWER: Backoff makes the pause longer after each failure, so a struggling service gets time to recover. Jitter adds a random part to the pause. Without it, clients that failed at the same moment come back at the same moment and hit the service in waves. Together with a small maximum number of attempts, they keep retries from making the problem larger.
WHY: Backoff alone keeps the waves; they only come less often. The random part is what spreads them.

## SCENARIO HARD
A service slows down because of a long database query. Within minutes, the four services that call it stop answering too, even for functions that do not need it. Explain what happens and what you change.
ANSWER: The callers wait for the slow service and hold a thread or connection each time. Soon all are taken, so requests that do not need the slow service find no free thread: a cascading failure. Right now I would stop the calls to the slow service, by a switch or an opened breaker, and end the query. Later I add short timeouts, a separate limit of parallel calls per dependency, a circuit breaker and a fallback, and I limit the running time of queries in the database. Then I test it by making the service slow on purpose.
WHY: Restarting the callers helps only for a moment, because they fill up again. Raising the number of threads or the timeout makes the collapse later but larger.

## THEORY HARD
How should health checks be designed so that they do not cause an outage themselves?
ANSWER: I separate two questions. Liveness: is this process broken beyond repair, so that a restart helps? It checks only the process itself. Readiness: can this copy serve requests now? It may check what this copy needs, but not shared dependencies that all copies use. If a shared database is down and every copy reports "not ready", the load balancer has no target left, and even pages that need no database are gone.
WHY: The worst version is a liveness check that includes the database: a short database problem then restarts all copies at the same time, and they all come back with cold caches and new connections.

## SCENARIO HARD
Tickets for a famous band go on sale at 10:00, and you expect 50 times the normal load for ten minutes. The seat database cannot be scaled in time. How do you protect it?
ANSWER: I limit how many people enter the shop at once. A waiting room in front, served from a content delivery network, admits as many customers per minute as the database can handle and shows the others their position. Seat maps come from a cache that is a few seconds old; only the purchase reaches the database. Requests above the limit get a quick refusal instead of a long wait. Nice extras such as recommendations are switched off for the time. Before the sale, I measure the real limit with a load test and practise the procedure.
WHY: Accepting everybody means that nobody gets a ticket: the database works on requests whose users have already given up. A controlled wait is also fairer.

## CODING MEDIUM
Write a Java method that calls a `Supplier` up to three times, with exponential backoff and full jitter, starting at 100 ms.
ANSWER: The loop tries, and after a failure sleeps for a random time between 0 and the current limit; the limit doubles each time. After the last attempt the exception is passed on.
WHY: The method must be used only for calls that are safe to repeat, and real code should catch only failures that may pass, not every `RuntimeException`. An interrupted sleep has to end the retries and keep the interrupt flag.
EXAMPLE:
```java
static <T> T withRetry(Supplier<T> call) {
    long limitMillis = 100;
    for (int attempt = 1; ; attempt++) {
        try {
            return call.get();
        } catch (RuntimeException failure) {
            if (attempt == 3) {
                throw failure;
            }
            try {
                Thread.sleep(ThreadLocalRandom.current().nextLong(limitMillis + 1));
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw failure;
            }
            limitMillis *= 2;
        }
    }
}
```
