# Topic: Messaging and Distributed Systems

# Lesson

## TEXT Big picture
A distributed system consists of several programs on several computers that work together over a network. It arises as soon as a service has a database on another machine, and even more when a system is divided into many services. The gain: parts can grow, fail and be released independently. The price: the network loses things, answers come late, and nobody sees the whole state at one moment. Messaging is an important tool here, because sender and receiver do not have to be there at the same time.

## TEXT Level 1: Basics
Think of a company with branches in several towns. A telephone call works only if somebody picks up. A letter waits in the letter box. If no reply comes, you do not know whether the letter, the answer or the person was lost. And two branches may believe different things for a while.

All the difficulties of distributed systems are contained in this. Our example is a bike rental with the services rental, payment, bikes and notifications.

## TABLE Key terms
| Term | Meaning | In the bike rental |
| Message | Data sent without waiting | "Rental 9 finished" |
| Broker | Program that keeps and delivers messages | RabbitMQ, Kafka |
| Event | Something that has happened | RentalFinished |
| Partial failure | One part is broken, others work | Payment does not answer |
| Eventually consistent | All agree after a while | Points appear seconds later |
| Resilience | Working on in spite of disturbances | Rental without points |

## STEPS Level 2: Working knowledge
For each connection between two services, ask:
1. Do I need the answer now? If yes, a call; if no, a message.
2. What happens if the other side does not answer?
3. What happens if it is only slow?
4. What happens if the same thing arrives twice?
5. What happens if two things arrive in the wrong order?
6. How do I notice that something got lost?
7. Who has the truth for this data?

## DIAGRAM Services and their messages
App -> Rental service : call, waits
Rental service -> Broker : RentalFinished
Broker -> Payment service : own queue
Broker -> Notification service : own queue
Broker -> Points service : own queue
Payment service -> Payment provider : call with key
Payment service -> Broker : PaymentFailed

## TEXT Level 3: Advanced
After a call without an answer there are three possibilities: the request did not arrive, the work was not done, or only the answer was lost. The caller cannot tell them apart. This single fact explains why repetition, idempotency and time limits appear in every subtopic here.

Clocks do not agree either. Two servers can differ by milliseconds or more, so a time stamp does not prove which event came first. For the order, use numbers from one place, such as a version in the database.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do I hand over work safely? | Message queues |
| How do many read the same events? | Event streaming |
| Should I divide my system? | Microservices |
| May data differ for a while? | Consistency and CAP |
| How do I survive a broken partner? | Resilience patterns |
| How do changes span services? | Distributed transactions |

## TEXT Level 4: Architect
The best distributed system is the one that did not have to be distributed. Each border between services turns a method call into a network call and a transaction into a process. Draw borders where teams, load or risk demand it.

Where you distribute, make the state visible. A common id through all calls and messages is the first thing to introduce, not the last.

## TEXT A design decision
When a rental ends, payment, points and email must happen. Option one: the rental service calls all three. Option two: it publishes an event. Option three: it calls payment and publishes an event for the rest.

The team chooses option three for a start. The app should show at once whether the payment worked. Points and email may come later and must not disturb anything. If the payment provider fails often, payment also becomes a message, and the app shows "payment in progress".

## LIST Common mistakes
- Treating a network call like a method call. It can fail, be slow, or happen twice. Plan for all three.
- Relying on the order of messages. They overtake each other. Use versions.
- Comparing clocks of different servers. Use a sequence from one place.
- Dividing a system without need. One mistake becomes five. Start with modules.

## LIST Remember
- No answer does not mean "not done".
- Everything can arrive twice, late, or in the wrong order.
- One truth per kind of data.
- One id through all services.
- Distribute only with a reason.

# Subtopic: Message queues

# Lesson

## TEXT Big picture
A message queue is a waiting line between two programs. The sender puts something in, the receiver takes it out when it has time. Before, both had to run at the same time and at the same speed; if the receiver failed, the sender failed as well. With a queue in between, both can be started, stopped and scaled independently, and peaks are smoothed. In exchange, you must think about what happens when a message arrives twice or can never be processed.

## TEXT Level 1: Basics
Think of the rail with order slips in a restaurant kitchen. The waiters hang up slips and go back to the guests. The cooks take the next one when they are free. If it gets busy, the row grows longer, but nobody has to shout.

If a slip is unreadable, it is put aside for the boss instead of blocking the rail. Our example is the notification service of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Producer and consumer | Sender and receiver | Rental, notification |
| Acknowledgement | "Done, may be deleted" | ack |
| Redelivery | New delivery without ack | After a crash |
| Prefetch | How many a consumer gets in advance | 20 |
| Exchange | Distributes to queues (RabbitMQ) | rental.events |
| Dead-letter queue | For messages that never work | notify.dead |
| Visibility timeout | Hidden while someone works (SQS) | 30 seconds |

## CODE First example
Sending and receiving with Spring and RabbitMQ. The method runs for each message. If it ends normally, the message is acknowledged and deleted. If it throws an exception, the message counts as not done.
```java
record RentalFinished(long rentalId, long customerId, long priceCents) {}

@Component
class RentalMessages {
    private final RabbitTemplate rabbit;

    RentalMessages(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    void send(RentalFinished event) {
        rabbit.convertAndSend("rental.events", "rental.finished", event);
    }

    @RabbitListener(queues = "notify.rental-finished")
    void receive(RentalFinished event) {
        System.out.println("Receipt for rental " + event.rentalId());
    }
}
```

## STEPS Level 2: Working knowledge
Setting up a reliable queue:
1. Queues and messages must survive a restart of the broker: durable and persistent.
2. The sender waits for the confirmation of the broker.
3. The receiver acknowledges only after the work is done, never before.
4. The receiver copes with doubles, by a key or a condition.
5. After some attempts with growing pauses, the message goes to the dead-letter queue.
6. A person gets a message as soon as something is there.
7. Watch the length of the queue and the age of the oldest message.
8. Set a prefetch, so that one slow consumer does not hoard everything.

## DIAGRAM The way of a message
Rental service -> Exchange : RentalFinished
Exchange -> Notify queue : a copy
Exchange -> Points queue : a copy
Notify queue -> Consumer : delivers
Consumer -> Retry queue : error, waits
Retry queue -> Notify queue : after a pause
Consumer -> Dead-letter queue : fifth error

## TEXT Level 3: Advanced
Delivery is "at least once". Between "work done" and "acknowledged" there is always a moment in which the consumer can crash. So a double is normal and not an error. Promises of "exactly once" apply only within one system, not to your email or your call to a partner.

A poisoned message is one that always fails, for example because of a missing field. If it is put back to the front at once, it goes round in circles thousands of times per second and blocks the others. So distinguish: temporary errors (partner not reachable) are repeated after a pause; permanent ones (invalid content) go straight to the dead-letter queue.

The order is guaranteed only with one consumer and without repetition. As soon as several work in parallel, or a message comes back later, others overtake it. If you need an order per customer, distribute by customer to several queues, or let the receiver ignore older versions.

Watch the size. Messages should be small, a few kilobytes. A file belongs in an object store and only its address in the message.

Command or event? "Send receipt" is a command with exactly one receiver. "Rental finished" is an event, and the sender does not care who listens. Events couple less, but make it harder to see what follows from what.

Who sends in a transaction of the database has a gap: if the commit fails, the message has gone out anyway. For this there is the outbox, described in the subtopic Distributed transactions.

## CODE Production example
Queues with repetition and a dead-letter queue as declarations. They are better than the default, where a failed message is put back at once without end. An error sends the message to the waiting queue, where it lies for 30 seconds and then returns by itself; the consumer decides after five attempts that it is enough.
```java
@Configuration
class NotifyQueues {

    @Bean
    Declarables notifyTopology() {
        TopicExchange events = new TopicExchange("rental.events");

        Queue work = QueueBuilder.durable("notify.rental-finished")
                .quorum()                                     // copies on several nodes
                .deadLetterExchange("")
                .deadLetterRoutingKey("notify.retry")         // rejected: wait there
                .build();
        Queue retry = QueueBuilder.durable("notify.retry")
                .ttl(30_000)
                .deadLetterExchange("")
                .deadLetterRoutingKey("notify.rental-finished") // afterwards: back again
                .build();
        Queue dead = QueueBuilder.durable("notify.dead").quorum().build();

        return new Declarables(events, work, retry, dead,
                BindingBuilder.bind(work).to(events).with("rental.finished"));
    }
}

@Component
class NotifyConsumer {
    private final RabbitTemplate rabbit;

    NotifyConsumer(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @RabbitListener(queues = "notify.rental-finished")
    void receive(Message message,
                 @Header(name = "x-death", required = false) List<Map<String, Object>> deaths) {
        long failures = deaths == null ? 0 : (Long) deaths.getFirst().get("count");
        if (failures >= 5) {
            rabbit.send("notify.dead", message);              // a person looks at it
            return;
        }
        try {
            sendReceipt(message);
        } catch (RuntimeException e) {
            throw new AmqpRejectAndDontRequeueException("Try again later", e);
        }
    }

    private void sendReceipt(Message message) {
        // must be harmless when repeated
    }
}
```

## TABLE This or that
| Aspect | Direct call | Queue | Job table |
| Answer at once | Yes | No | No |
| Receiver may be down | No | Yes | Yes |
| Additional system | No | Yes | No |
| Choose when | The result is needed now | Between services | Within one service |

## TEXT Level 4: Architect
A queue moves problems in time and does not remove them. If the receiver is permanently slower than the sender, the line grows until the broker is full. So decide beforehand: what happens at a million waiting messages? Refuse, throw away, or add consumers?

The format of messages is a contract like an API. Receivers live at a different pace, and old messages can lie in the queue for days. So only add fields, and never change meanings.

Every queue needs an owner, a limit and an alarm. Dead-letter queues that nobody looks at are the graveyard of customer orders.

The broker itself becomes critical. Run it with several nodes, or buy it as a service, and practise its failure.

## TEXT A design decision
The payment provider is not available for one hour a month. Option one: show the user an error. Option two: a queue for payments with repetition. Option three: a second provider.

The team chooses option two. The rental ends normally, the payment follows as soon as the provider is back, and the app says "will be charged soon". For customers with open amounts, the next rental is blocked. Option three would cost a lot for one hour per month, but would be right for a shop where nothing works without payment.

## LIST Common mistakes
- Acknowledging before the work. A crash loses the message. Acknowledge afterwards.
- Putting errors back at once. The queue spins. Pause, limit, dead-letter queue.
- Assuming that nothing arrives twice. It will. Make processing repeatable.
- Large files in messages. The broker suffocates. Send an address.
- Nobody watches the dead-letter queue. Orders vanish silently. Alarm from the first message.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a queue good for? | Decoupling, smoothing, later processing |
| Working | When do you acknowledge? | After the work; doubles possible |
| Advanced | What is a poisoned message? | Always fails; limit, dead-letter queue |
| Architect | What if the receiver is too slow? | Age, limits, scaling, throwing away |

## LIST Remember
- At least once is the normal case.
- Work first, then acknowledge.
- Temporary errors wait, permanent ones go aside.
- Order only without parallel work.
- Watch the age, not only the number.
- Messages are a contract.

# Questions

## THEORY MEDIUM
Why does a consumer acknowledge a message only after the work, and what follows from this?
ANSWER: If it acknowledged at the beginning and crashed during the work, the broker would have deleted the message, and the work would be lost. If it acknowledges at the end, the broker delivers it again after a crash. What follows is that a message can be processed twice, namely if the crash comes between the work and the acknowledgement. So the processing must be harmless when repeated, for example by a unique key in the database.
WHY: These are the two choices: "at most once" loses, "at least once" doubles. Doubles can be dealt with, losses usually cannot.

## MULTIPLE_CHOICE MEDIUM
One message with a missing field fails again and again. The queue puts it back at once. Now the log is filling up and nothing else moves. What is the best permanent solution?
OPTIONS:
( ) Start more consumers, so that the others can overtake the message
(*) Move messages that can never work to a dead-letter queue
( ) Acknowledge all messages before processing
( ) Delete the queue every night
ANSWER: The error is permanent, repeating never helps. Set aside, the message blocks nobody and can be examined and sent again after a correction.
WHY: More consumers would only spin faster. Acknowledging beforehand would throw away good messages as well.

## CODING MEDIUM
Write a consumer in Java that credits points for a rental and copes with double messages. Use the database.
ANSWER: The table of points has a unique rule on the rental. A double insert changes nothing because of `ON CONFLICT DO NOTHING`. The balance is the sum of the rows, so there is no separate counter that could be raised twice.
WHY: No separate table of processed messages is needed, because the business itself has a natural key: points once per rental. If there are several changes in one method, they belong in one transaction with this insert, and are skipped if it returned 0.
EXAMPLE:
```java
record RentalFinished(long rentalId, long customerId, long priceCents) {}

@Component
class PointsConsumer {
    private final JdbcTemplate jdbc;

    PointsConsumer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @RabbitListener(queues = "points.rental-finished")
    @Transactional
    public void receive(RentalFinished event) {
        jdbc.update("""
                INSERT INTO points (rental_id, customer_id, amount)
                VALUES (?, ?, ?)
                ON CONFLICT (rental_id) DO NOTHING
                """, event.rentalId(), event.customerId(), event.priceCents() / 100);
    }
}
```

## CODE_OUTPUT MEDIUM
A consumer crashes once after the work but before the acknowledgement. What does this Python program print?
```python
from collections import deque

queue = deque(["a", "b"])
sent, crashed = [], False

while queue:
    message = queue.popleft()
    sent.append(message)              # the work
    if message == "a" and not crashed:
        crashed = True
        queue.appendleft(message)     # no ack: the broker delivers again
        continue
print(sent)
print(list(dict.fromkeys(sent)))
```
ANSWER: It prints `['a', 'a', 'b']` and `['a', 'b']`. The work for a was done twice, because the broker knew nothing of the first time. The second line shows the result if the receiver recognises doubles.
WHY: The queue has behaved correctly. Avoiding double effects is the job of the receiver.

## SCENARIO MEDIUM
For three days, 1,200 messages have been lying in the dead-letter queue of payments. Nobody noticed. What do you do today, and what do you change?
ANSWER: Today: look at a sample and group by error. Probably there are only two or three causes. For each: is it corrected in the meantime? Then I send a few back first and check the result, then the rest in small steps. Because payments are idempotent by a key, repetition does no harm; if this is not certain, I compare with the provider first. Customers with an open payment are informed if necessary. Then: an alarm from the first message, an owner for the queue, a page that shows content, error and a button for "again", and a weekly look. And a check that compares finished rentals with payments every day, independently of the queue.
WHY: A dead-letter queue without an alarm is only a slower way of losing something. The daily comparison also finds what never got into a queue.

## SCENARIO HARD
Messages "address changed" for the same customer arrive in the wrong order, so that the old address wins in the end. Consumers run in parallel. How do you solve it?
ANSWER: I look for a solution in which the order does not matter. The sender adds a version of the customer to each message, a number from the database that rises with each change. The receiver writes only if the number is higher than the one stored: `UPDATE ... SET address = ?, version = ? WHERE id = ? AND version < ?`. An older message then changes nothing. This requires that each message contains the complete address and not only the difference. Alternatively, all messages of one customer go to the same consumer, by distributing by customer number; but that breaks as soon as one is repeated later.
WHY: Time stamps are an unsafe replacement for the version, because clocks of several servers differ. Forcing order costs parallel work; tolerating disorder costs one column.

# Subtopic: Event streaming

# Lesson

## TEXT Big picture
Event streaming stores events in a log to which one only appends. Unlike in a queue, reading does not delete anything: many receivers read the same events, each at its own pace, and new ones can start from the beginning. The idea became widespread with Apache Kafka, which was created at LinkedIn around 2010, because every system there needed data from every other. Instead of a hundred connections, there was now one common log.

## TEXT Level 1: Basics
Think of a diary of a ship. Everything is written down in order, nothing is erased. The captain reads today's page, the insurance company last month's, and a new officer reads from the start. Each uses their own bookmark.

The log is the diary, the bookmark is called offset. Our example is the events of a bike rental: started, finished, bike moved.

## TABLE Key terms
| Term | Meaning | Small example |
| Topic | A log for one kind of event | rentals |
| Partition | Part of a topic, ordered in itself | 12 partitions |
| Key | Decides on the partition | bikeId |
| Offset | Position in the partition | 48213 |
| Consumer group | Readers who share the work | points-service |
| Lag | How far behind a reader is | 1,500 events |
| Retention | How long events are kept | 7 days |

## CODE First example
On the command line you see the principle: two groups read the same topic independently of each other, and one can go back to the beginning.
```bash
kafka-topics.sh --bootstrap-server localhost:9092 \
    --create --topic rentals --partitions 12 --replication-factor 3

kafka-console-consumer.sh --bootstrap-server localhost:9092 \
    --topic rentals --group points --from-beginning

# how far behind is the group?
kafka-consumer-groups.sh --bootstrap-server localhost:9092 \
    --describe --group points
```

## STEPS Level 2: Working knowledge
What to decide for a topic:
1. Which event, in the past tense: RentalFinished.
2. Which key? All events with the same key stay in order. Usually the id of the thing.
3. How many partitions? They limit how many readers of a group can work in parallel.
4. How long are events kept? Days, for ever, or only the latest per key (compaction).
5. Which format, with which rules for changes? A schema registry checks this.
6. How many copies? Usually 3, and the sender waits until enough have it.
7. For each reader: when does it move its bookmark? After the work.

## DIAGRAM One topic, two groups
Rental service -> Partition 0 : key bike 17
Rental service -> Partition 1 : key bike 23
Partition 0 -> Points reader A : group points
Partition 1 -> Points reader B : group points
Partition 0 -> Statistics reader : group statistics
Partition 1 -> Statistics reader : group statistics

## TEXT Level 3: Advanced
Order exists only within a partition. With the bike as the key, all events of a bike are in order, but not those of a customer who uses several bikes. The choice of the key is therefore a decision of the business. If the number of partitions is changed later, keys land elsewhere, and the order is broken at this point; so begin with enough.

Within a group, each partition belongs to exactly one reader. With 12 partitions, a thirteenth reader has nothing to do. If a reader fails, its partitions are redistributed (rebalancing). If a reader works too long on a bundle, it counts as dead, although it is alive, and another gets the same events. Then process smaller bundles.

A bad event stops its partition, because one cannot simply skip it as in a queue. After some attempts, write it into a separate topic and go on.

"Exactly once" exists in Kafka for the case of reading from Kafka and writing to Kafka, with transactions. As soon as a database or an email is involved, processing must be idempotent. For a database there is an elegant way: save the offset in the same transaction as the result.

Unequal keys make hot partitions. If one city makes up half of all events and is the key, one reader has half of the work.

Newer Kafka versions run without ZooKeeper; since 4.0 it is gone completely. They also offer share groups, in which several readers share one partition as in a queue.

## CODE Production example
A reader with sensible error handling in Spring Kafka. It is better than the default loop: temporary errors are repeated with a growing pause, an event that cannot be processed goes to a separate topic after a minute, and invalid ones go there at once. The others in the partition continue.
```java
record RentalFinished(long rentalId, long customerId, long priceCents) {}

interface PointsLedger {
    void creditOnce(long rentalId, long customerId, long points);   // unique per rental
}

@Configuration
class KafkaErrors {

    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> template) {
        ExponentialBackOff pauses = new ExponentialBackOff(1_000, 2.0);
        pauses.setMaxElapsedTime(60_000);
        DefaultErrorHandler handler = new DefaultErrorHandler(
                new DeadLetterPublishingRecoverer(template), pauses);
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        return handler;
    }
}

@Component
class PointsReader {
    private final PointsLedger ledger;

    PointsReader(PointsLedger ledger) {
        this.ledger = ledger;
    }

    @KafkaListener(topics = "rentals", groupId = "points", concurrency = "4")
    void read(RentalFinished event) {
        if (event.priceCents() < 0) {
            throw new IllegalArgumentException("Negative price");   // never gets better
        }
        ledger.creditOnce(event.rentalId(), event.customerId(), event.priceCents() / 100);
    }
}
```

## TABLE This or that
| Aspect | Queue | Event log |
| After reading | Deleted | Stays |
| Several receivers | A copy per queue | All read the same |
| Reading again | No | Yes, by moving the bookmark |
| Order | Weak | Strict per partition |
| One bad message | Is set aside | Holds up its partition |
| Choose when | Distribute tasks | Share facts, analyses, large amounts |

## TEXT Level 4: Architect
A log that is kept makes new things possible: a new service can build up its state from the past, and an error in a calculation can be corrected by reading again. This works only if processing causes no effects to the outside during repetition. Nobody wants a second email about all rentals of last year.

Events are a public contract. Think about which ones are meant for other teams, and do not publish every internal change of a table. Otherwise, all depend on your data model again.

Data protection needs a plan: how do you delete a person from a log that is never changed? Common answers: short retention, no personal data in the event but only the id, or encryption with a key per person that is thrown away.

Kafka is a serious system to operate. For a few events per second and two receivers, a queue or a table is quite enough.

## TEXT A design decision
Bikes report their position every 10 seconds, and four systems want this data. Option one: each system asks the bikes. Option two: a queue per system. Option three: a topic in Kafka with the bike as the key.

The team chooses option three. The amounts are large, all four read the same, the order per bike matters, and the analysis team would like to read the last week again after a change. With option two, each new system would have to be set up at the sender. For one receiver and 10 messages per second, option two would be the simpler choice.

## LIST Common mistakes
- No key, although order matters. Events of one thing overtake each other. Choose the id as the key.
- More readers than partitions. The rest are idle. Plan partitions with reserve.
- One bad event blocks everything. Set it aside after some attempts.
- Sending a second email when reading again. Separate calculation from effects.
- Kafka for ten messages an hour. Effort without use. Take a table or a queue.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Queue or log? | Deleted or kept, several readers |
| Working | How is order guaranteed? | Per partition, by key |
| Advanced | What does exactly once mean in Kafka? | Within Kafka; outside idempotent |
| Architect | What does a kept log allow? | New readers, repetition, data protection |

## LIST Remember
- Append only, reading deletes nothing.
- Order only per key.
- Partitions limit parallel work.
- First work, then move the bookmark.
- Set bad events aside.
- Events are a contract with others.

# Questions

## THEORY MEDIUM
A topic has 6 partitions, and the consumer group has 8 instances. What happens, and what if one fails?
ANSWER: Each partition is assigned to exactly one instance of the group, so 6 work and 2 wait. If one fails, its partition is given to one of the waiting ones. During the redistribution, reading may pause briefly, and events that were processed but not yet confirmed are read again. For more parallel work, one needs more partitions, or processes several keys in parallel within an instance.
WHY: More partitions are not free: they change the assignment of keys, need files and connections, and make redistribution longer.

## MULTIPLE_CHOICE HARD
A reader moves its offset first and then writes to the database. What is the consequence of a crash in between?
OPTIONS:
( ) The event is processed twice
( ) The partition is deleted
(*) The event is skipped and its effect is missing
( ) Kafka notices this and delivers it again
ANSWER: The bookmark is already behind the event, so after the restart, reading goes on with the next one. That is "at most once".
WHY: The usual order is the reverse: first the work, then the bookmark. Then the event can come twice, and the processing must cope with it. Automatic confirmation in the background can produce this loss unnoticed if processing runs in other threads.

## CODE_OUTPUT MEDIUM
Events are distributed to partitions by key. What does this Python program print?
```python
events = [("bike1", "start"), ("bike2", "start"), ("bike1", "end"), ("bike2", "end")]


def partition(key, count):
    return sum(key.encode()) % count


logs = {}
for key, event in events:
    logs.setdefault(partition(key, 2), []).append(f"{key}:{event}")
for number in sorted(logs):
    print(number, logs[number])
```
ANSWER: It prints `0 ['bike1:start', 'bike1:end']` and `1 ['bike2:start', 'bike2:end']`. All events of a bike land in the same partition and stay in order. How bike1 and bike2 relate to each other in time can no longer be seen.
WHY: Kafka uses a different hash function, but the same idea. If the number of partitions changes, the remainder changes, and new events of a bike land elsewhere than the old ones.

## CODING MEDIUM
Write a Java method that saves the result of an event and the offset in one transaction, so that each event has exactly one effect in the database.
ANSWER: The table `reader_offset` has one row per group and partition. The update only works if the new offset is higher than the stored one. If no row is changed, the event was already processed, and nothing happens.
WHY: At the start, the reader must be positioned at the stored offset, not at that of Kafka. The row must exist beforehand. The approach works only because result and offset are in the same database; an email cannot be included.
EXAMPLE:
```java
class RevenueProjection {
    private final JdbcTemplate jdbc;

    RevenueProjection(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void apply(int partition, long offset, String city, long cents) {
        int isNew = jdbc.update("""
                UPDATE reader_offset SET last_offset = ?
                WHERE  reader = 'revenue' AND partition_no = ? AND last_offset < ?
                """, offset, partition, offset);
        if (isNew == 0) {
            return;                                   // already counted
        }
        jdbc.update("""
                INSERT INTO revenue (city, cents) VALUES (?, ?)
                ON CONFLICT (city) DO UPDATE SET cents = revenue.cents + excluded.cents
                """, city, cents);
    }
}
```

## SCENARIO MEDIUM
The lag of a consumer group has been rising for two hours, but only in one of 12 partitions. What could it be?
ANSWER: The total load would affect all partitions, so something is special about this one. First possibility: an event that cannot be processed is being repeated all the time; then the offset stands still. I see this in the log and set the event aside. Second: a hot key; one thing produces far more events than others. The offset moves, but too slowly. Then I look at the distribution of keys and choose a finer one, or process this case separately. Third: the instance that has this partition is slow or ill; restarting it moves the partition, and if the lag then moves along with the instance, it was that.
WHY: The question "all or one?" halves the search. A lag total over all partitions would have hidden the clue.

## SCENARIO HARD
The points service has calculated wrongly for a week. The events of the last 30 days are in Kafka. How do you correct the data without stopping operation?
ANSWER: I build a second version of the result beside the first. The corrected version runs as a new consumer group, begins at the time before the error, and writes into a new table. Meanwhile, the old one continues. The new one must not send anything to the outside, so messages to customers are switched off for it. When it has caught up, I compare: totals, samples, and customers whose balance changes a lot. Then I switch reading over to the new table and later remove the old one. With the business I clarify beforehand what happens to customers who already spent points they should not have had. Points older than 30 days are taken over from the old table as a starting value.
WHY: Resetting the existing group would show wrong balances for hours and trigger old messages again. Two versions side by side also allow a way back.

# Subtopic: Microservices

# Lesson

## TEXT Big picture
Microservices divide an application into several small programs, each with its own task, its own data and its own releases. The style became well known around 2014 through companies such as Netflix and Amazon, whose hundreds of developers got in each other's way in one large program. So it solves above all a problem of organisation: many teams should be able to work independently. For a small team, the costs are usually greater than the benefit, because every method call between parts becomes a network call.

## TEXT Level 1: Basics
Think of a large restaurant and a food market. In the restaurant, one kitchen makes everything; there is one menu, one bill, one closing time. In the market, each stall works for itself, can change its menu each day, and if one closes, the others go on. But whoever wants a common menu from five stalls has to walk and pay five times.

Our example is a bike rental with the areas rental, bikes, payment and customers.

## TABLE Key terms
| Term | Meaning | Small example |
| Service | Program with its own task and data | Payment |
| Monolith | Everything in one program | rental.jar |
| Modular monolith | One program, firm inner borders | Modules with interfaces |
| Bounded context | Area with its own terms | "Bike" in rental and in repair |
| API gateway | Common entrance | api.bikes.example |
| Service discovery | Finding the address of a service | DNS in Kubernetes |
| Distributed monolith | Divided, but still dependent | All released together |

## CODE First example
The same step in both worlds. On the left a method call: quick, in one transaction, checked by the compiler. On the right the same over the network, and all the things that must now be thought of.
```text
In one program                    As services
price = tariff.price(rental)      price = GET http://tariff/prices?...
                                    - time limit? repeated attempt?
                                    - what if tariff does not answer?
                                    - does the version fit?
                                    - who may call?
                                    - how do I find it in the log?
save(rental, price)               save(rental, price)
  same transaction                  tariff may have changed meanwhile
```

## STEPS Level 2: Working knowledge
Separating one service from a monolith:
1. Choose an area with a clear border and a reason: its own team, special load, special risk.
2. First separate it inside the monolith, as a module with an interface.
3. Give it its own tables. No one else reads them directly.
4. Replace joins with calls through the interface, or with copies by events.
5. Move the module into its own program, with its own release.
6. Redirect part of the traffic, compare, then all of it.
7. Remove the old code. Then decide whether the next one is worthwhile.

## DIAGRAM Services with their own data
App -> API gateway : HTTPS
API gateway -> Rental service : rentals
API gateway -> Bike service : map
Rental service -> Rental database : only this one
Bike service -> Bike database : only this one
Rental service -> Broker : events
Broker -> Bike service : bike is back

## TEXT Level 3: Advanced
The border is right if a typical change concerns only one service. If each new function needs releases of three services in the right order, you have a distributed monolith: all disadvantages of both worlds. The same if several services read the same tables.

Cut along the business and not along technology. A "database service" or "validation service" is used by all and changed with everything. "Payment" has its own terms, its own rules and its own people.

Calls in a chain multiply failures. If five services in a row are each available 99.9 percent of the time, together it is only 99.5. So keep chains short, and hold copies of foreign data that you need all the time. If the rental service knows the name of the station itself, it does not have to ask.

Copies are out of date for a moment. Often this is fine: a station name may be a minute old. For the decision "may this customer rent?", you must think about it.

Tests change. Starting 20 services on a laptop is not a solution. Each service is tested for itself, with contracts for its neighbours, and only a few tests go through everything.

You need basics before the second service: automatic releases, central logs, a common id through all calls, monitoring, and a template for new services. Without them, each service costs the same effort again.

## CODE Production example
First the border inside one program: modules that may only be used through their interface, secured by a test. This is better than starting with services at once, because a wrong border can be corrected here in an hour. If the module moves out later, only the implementation of the interface changes.
```java
// package com.bikes.payment: the only public type of the module
public interface Payments {
    PaymentId charge(CustomerId customer, long cents, String reference);
}

// test: nobody reaches into the inside of another module
class ModuleBordersTest {
    private final JavaClasses classes = new ClassFileImporter().importPackages("com.bikes");

    @Test
    void internalsStayInternal() {
        SlicesRuleDefinition.slices().matching("com.bikes.(*)..")
                .should().beFreeOfCycles()
                .check(classes);

        ArchRuleDefinition.noClasses()
                .that().resideOutsideOfPackage("com.bikes.payment..")
                .should().dependOnClassesThat().resideInAPackage("com.bikes.payment.internal..")
                .check(classes);
    }
}
```

## TABLE This or that
| Aspect | Modular monolith | Microservices |
| Release | All together | Each on its own |
| Transaction | One | Per service |
| Operation | One program | Many, platform needed |
| Changing a border | Simple | Expensive |
| Fits | 1 to 3 teams | Many teams, different loads |

## TEXT Level 4: Architect
The structure of the software follows the structure of the organisation, as Melvin Conway described in 1968. Services without teams that own them become orphans. A rule of thumb: a team can look after a handful of services, not thirty.

Calculate honestly. Every service needs builds, monitoring, security updates, an on-call person and documentation. With a good platform this is little work, without one it eats up the gain.

You do not have to choose between "one" and "a hundred". A monolith with two or three separate services for special needs, such as position data or the conversion of pictures, is a very good state that many successful companies keep.

The way back is allowed too. If two services are always changed together, merge them.

## TEXT A design decision
Two teams with nine people work on the rental application. Releases take a week, because everything is tested together. Option one: eight microservices. Option two: a modular monolith with better tests. Option three: separate only the position service.

The team chooses two and three. The slow release has its cause in missing automatic tests and not in the architecture. The positions have a completely different load and are changed by other people. Eight services for nine people would mean that more time goes into operation than into functions.

## LIST Common mistakes
- Beginning a new product with many services. The borders are not known yet. Start with modules.
- A common database. Nobody can change anything alone. Own data per service.
- Long chains of calls. Failures and times add up. Copies, events, short ways.
- Services by technical layer. Each change concerns all. Cut by business.
- No common id in logs. Searching takes hours. Introduce it first.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What are the advantages? | Independent teams, releases, scaling |
| Working | How do services get foreign data? | Interface, events with copies, no foreign tables |
| Advanced | What is a distributed monolith? | Common releases, tables, chains |
| Architect | When do you not divide? | Small team, unclear borders, no platform |

## LIST Remember
- They solve a problem of organisation.
- Each service owns its data.
- Cut by business, not by layer.
- First the border inside, then outside.
- Short chains, copies where useful.
- The platform comes before the second service.

# Questions

## THEORY MEDIUM
How does a service get at data that belongs to another one? Name three ways with their trade-offs.
ANSWER: First, a call to its interface: always current, but it depends on the other being available, and costs time. Second, a copy of its own, filled by events: quick and independent, but slightly out of date, and somebody has to look after the copy. Third, the caller brings it along: the gateway or the app gets both and puts them together; this is good for display but not for decisions that must be safe. Reading the other's tables directly is not a way, because then no table can be changed any more without an agreement.
WHY: A good question for choosing: what is worse, an answer that is a minute old, or no answer?

## MULTIPLE_CHOICE HARD
Which observation most strongly suggests a "distributed monolith"?
OPTIONS:
(*) Most new functions need several services released in order
( ) The services are written in different languages
( ) Each service has its own database
( ) One service has far more instances and traffic than all the others
ANSWER: The main benefit, independent releases, is missing, while the costs of the network and operation are being paid. The borders do not match the changes.
WHY: Different languages, own databases and different sizes are normal properties of independent services.

## CODE_OUTPUT MEDIUM
A request goes through several services one after another. What does this Python program print?
```python
def available(services, each=0.999):
    return each ** services


for n in (1, 5, 20):
    total = available(n)
    hours = (1 - total) * 24 * 365
    print(n, round(total * 100, 2), round(hours))
```
ANSWER: It prints `1 99.9 9`, then `5 99.5 44` and `20 98.02 174`. The columns are the number of services, the common availability in percent, and the hours of failure per year.
WHY: The calculation assumes that failures are independent and that each one stops the request. With copies, events and good replacements, not every failure counts.

## THEORY HARD
What does Conway's law say, and how do you use it when dividing a system?
ANSWER: Organisations build systems that mirror their paths of communication. If three teams work on a compiler, the result is a compiler in three parts. So borders between services that run across teams do not last: they are constantly being discussed and bypassed. I use this in reverse: first I consider which teams should be able to work independently, and cut the services so that each belongs entirely to one team. If the wished-for architecture does not fit the organisation, one of the two must be changed.
WHY: Many divisions fail not because of technology, but because a service belongs to two teams or to none.

## SCENARIO MEDIUM
Management wants "microservices like Netflix". You have 7 developers, one application, and one release per month. How do you respond?
ANSWER: I ask what is to improve. The usual answers are quicker releases and fewer failures. Then I look for the actual cause: perhaps manual testing takes a week, or there is no simple way back. This can be solved without dividing: automatic tests, a build that releases, feature switches. In parallel I bring order into the inside with modules, so that separating remains possible. If one part really has other needs, we take it out first and learn from it. I give a comparison: Netflix has thousands of developers and its own teams for the platform; with us, seven people would look after 15 services, databases and pipelines.
WHY: Those who only say no are considered backward. Those who name the goal and show a quicker way to it are listened to.

## SCENARIO HARD
You want to take payment out of a monolith. Other modules read the table `payment` in 40 places, partly with joins. How do you proceed?
ANSWER: First I list the 40 places and group them: most need only "is it paid?" or the amount for display. In the monolith I create an interface for payment and move the places over one by one; a rule in the build prevents new direct access. Joins for lists are replaced by one call for many ids, or by a status in the rental that is updated by an event. Reports get their data from an analytical store. When no one reaches in any more, the tables get their own schema and their own database user, which proves it. Then the module becomes a service: the interface now calls over the network, with a time limit and a key against doubles. The data moves by copying and continuous synchronisation; at the switch, only one side writes. At each step I can stop or go back.
WHY: The network is the last step and the smallest. The real work is untangling the data, and this pays off even if the service is never separated.

# Subtopic: Consistency and CAP

# Lesson

## TEXT Big picture
As soon as data lies on several computers, the question arises whether all show the same thing at the same moment. Consistency here means that a reader sees the latest confirmed value, no matter which copy they ask. Eric Brewer stated in 2000 that a distributed system cannot guarantee everything if the network between its parts is interrupted: this became known as the CAP theorem. In practice, it is a question for the business: if in doubt, would you rather give no answer, or one that may be out of date?

## TEXT Level 1: Basics
Think of two branches of a cinema that sell seats for the same hall, connected by telephone. The line goes dead. Either both stop selling, then nobody is sold a wrong seat, but customers are angry. Or both go on, then perhaps two people have the same seat.

There is no third possibility as long as the line is dead. Our example is a bike rental with databases in two locations.

## TABLE Key terms
| Term | Meaning | Small example |
| Consistency (C) | Everyone sees the latest value | Balance is right everywhere |
| Availability (A) | Every node gives an answer | Map always appears |
| Partition (P) | Connection between nodes is broken | Cable cut |
| Replica | Copy of the data | Reading server |
| Replication lag | How far a copy is behind | 200 ms |
| Quorum | Majority decides | 2 of 3 |
| Read your own writes | I see my own change at once | New phone number |

## CODE First example
A typical surprise with a copy for reading: writing goes to the main server, reading to a copy that is a little behind. Immediately after saving, the user sees the old value.
```text
10:00:00.000  app -> main server : phone = 222      (saved)
10:00:00.050  app -> read copy   : which phone?
10:00:00.050  read copy          : 111              (not yet there)
10:00:00.180  main server -> read copy : phone = 222
10:00:01.000  app -> read copy   : which phone?
10:00:01.000  read copy          : 222
```

## STEPS Level 2: Working knowledge
For each kind of data, decide with the business:
1. What happens if someone sees a value that is a second, a minute, an hour old?
2. What happens if two decide on the basis of old values?
3. If no harm: allow old values, and name an upper limit for the age.
4. If harm: read and decide at the main server, in one transaction.
5. For one's own changes: read from the main server for a short time after writing.
6. If a conflict is possible: decide beforehand how it is resolved.
7. Measure the lag, and stop reading from copies that are too far behind.

## DIAGRAM The connection is broken
Customer North -> Node North : rent bike 17
Customer South -> Node South : rent bike 17
Node North -> Interruption : cannot reach South
Node South -> Interruption : cannot reach North
Interruption -> Refuse : consistency first
Interruption -> Accept both : availability first
Accept both -> Settle later : conflict

## TEXT Level 3: Advanced
CAP is often shortened wrongly to "choose two of three". Interruptions are not a choice, they happen. The choice is only: what does the system do during one, stop or possibly answer wrongly? And the choice can be different for each operation.

In the undisturbed state there is another trade: speed against consistency. If each write waits until a copy in another city has confirmed, it takes tens of milliseconds longer. This extension is called PACELC, and it matters every day, not only in an accident.

A majority solves much. With three nodes, two must agree. If one is separated, it cannot form a majority and stops; the other two continue. So there are never two groups that both believe they are in charge. Therefore one takes odd numbers, and two locations are not enough for an automatic change; the third may be small.

Between "strict" and "eventually" there are useful intermediate stages: reading your own changes, never going back in time, seeing cause before effect. For users they are often sufficient.

Resolving conflicts: "the last one wins" is simple and silently loses data. Better are rules of the business, such as "the earlier rental counts", or data types that can be merged without conflict (CRDT), for example counters or sets.

Not every inconsistency needs a technical solution. Airlines sell more seats than exist, and have a process for it. An apology with a voucher is sometimes cheaper than perfect consistency.

## CODE Production example
Choosing the right source for each request. It is better than "all reads go to the copy", because users see their own changes at once, and better than "everything to the main server", because most of the load stays on the copies. For 5 seconds after a change, this customer reads from the main server.
```java
class ReadRouter {
    private static final Duration FRESH = Duration.ofSeconds(5);

    private final DataSource primary;
    private final DataSource replica;
    private final Supplier<Duration> replicaLag;       // measured in the background
    private final Cache<Long, Boolean> recentWriters = Caffeine.newBuilder()
            .expireAfterWrite(FRESH).maximumSize(100_000).build();

    ReadRouter(DataSource primary, DataSource replica, Supplier<Duration> replicaLag) {
        this.primary = primary;
        this.replica = replica;
        this.replicaLag = replicaLag;
    }

    void hasWritten(long customerId) {
        recentWriters.put(customerId, true);           // several instances: use a cookie
    }

    DataSource forReading(long customerId) {
        boolean wroteJustNow = recentWriters.getIfPresent(customerId) != null;
        boolean replicaTooOld = replicaLag.get().compareTo(FRESH) >= 0;
        return wroteJustNow || replicaTooOld ? primary : replica;
    }

    DataSource forDecisions() {
        return primary;                                // money, stock, rights
    }
}
```

## TABLE This or that
| Data | If in doubt | Reason |
| Payment, balance | Refuse | Wrong money is worse than waiting |
| Renting a bike | Refuse, or settle afterwards | Only one can ride it |
| Map, free bikes | Answer, perhaps old | An old map is better than none |
| Number of likes | Answer | Nobody notices |
| Choose by | The damage of a wrong answer | Not by the product |

## TEXT Level 4: Architect
Put the question to the business in its own words: "If the connection is broken, should the customer see an error, or may it happen that we rent a bike twice?" With numbers for frequency and costs, this decision becomes easy.

Keep things that must be right together in one place. The best solution for consistency is not to distribute this data. A main server with a waiting copy is sufficient for most companies.

Several locations that all write sound attractive and are the most difficult form. First examine whether each piece of data can have a home: customers from the north are written in the north. Then there are hardly any conflicts.

Read the small print of databases. Default settings often read from copies or confirm before others have the value. What matters is what is set, not what the brochure says.

## TEXT A design decision
The rental gets a second location so that it survives the failure of the first. Option one: both write. Option two: one writes, the other follows with a delay, changeover by hand. Option three: one writes and waits for the other each time.

The team chooses option two. In an emergency, the last few hundred milliseconds may be lost; this is accepted, since payments are compared with the provider anyway. Option three would make each write 15 ms slower and stop everything when the second location fails, unless there is a third. Option one would bring conflicts over bikes without any customer having asked for it.

## LIST Common mistakes
- "We are eventually consistent" without a number. Seconds or days? Name and measure it.
- Deciding on the basis of a copy. Two get the last bike. Decide at the main server.
- Users do not see their own change. They save again. Read fresh after writing.
- The last one wins as an unnoticed default. Data vanishes. Decide deliberately.
- Two nodes for an automatic change. Both think they are in charge. Take three.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does CAP say? | During an interruption: C or A |
| Working | What is replication lag? | Copy behind; own changes |
| Advanced | Why an odd number of nodes? | Majority, no split |
| Architect | How do you choose? | Damage per operation, business, numbers |

## LIST Remember
- Interruptions are not optional.
- Refuse or answer: decide per operation.
- Consistency also costs time every day.
- Decisions at the main server, display from copies.
- A majority prevents two leaders.
- Eventually needs a number.

# Questions

## THEORY MEDIUM
Why is "choose two of three" a misleading summary of the CAP theorem?
ANSWER: Because an interruption of the network is not something one can deselect. It happens. The theorem only says: while it lasts, a node that cannot reach the others must either refuse to answer (consistency) or answer with a value that may be old (availability). Without an interruption, both are possible. And the decision can differ within one system: payments refuse, the map answers.
WHY: "CA" systems that are distributed do not exist in this sense. A single database is not distributed, so the question does not arise there.

## MULTIPLE_CHOICE MEDIUM
Data lies on 3 nodes. Writing waits for 2 confirmations. How many must a reader ask at least in order to be sure of meeting the latest confirmed value?
OPTIONS:
( ) 1
(*) 2
( ) 3
( ) It is never possible
ANSWER: 2 plus 2 is more than 3, so the two sets always have at least one node in common, and this one knows the latest value. The reader recognises it by the version.
WHY: The rule is W + R > N. With R = 1, reading would be quicker, but one could hit precisely the node that is still missing the value.

## CODE_OUTPUT MEDIUM
Two nodes count votes separately and are merged later. What does this Python program print?
```python
def merge(a, b):
    return {node: max(a.get(node, 0), b.get(node, 0)) for node in a.keys() | b.keys()}


north = {"north": 3, "south": 1}
south = {"north": 2, "south": 4}
once = merge(north, south)
twice = merge(once, south)
print(sum(once.values()), sum(twice.values()), max(6, 4))
```
ANSWER: It prints `7 7 6`. Each node counts only its own number, and when merging, the larger one per node counts: 3 and 4. Merging again changes nothing. The last value shows what would happen with "the larger total wins": 6, so one vote would be lost.
WHY: This is a simple conflict-free data type (G-Counter). The order and the number of merges do not matter, which is ideal for unreliable networks.

## SCENARIO MEDIUM
Users change their name and see the old one immediately afterwards. After reloading, it is right. What is happening, and which solutions are there?
ANSWER: Writing goes to the main database, reading to a copy that is a few hundred milliseconds behind. The reload is late enough. Solutions: the app shows the value that the save returned, without reading again; this is the simplest. Or requests of this user go to the main database for a few seconds after a change. Or the save returns a position in the log, and the reader takes only a copy that has reached it. I would begin with the first and add the second for other pages. In addition I check the lag: if it is seconds instead of milliseconds, there is a different problem.
WHY: Sending all reads to the main database would solve it as well, but would throw away the purpose of the copies.

## THEORY HARD
What is a split brain, and how does a majority prevent it?
ANSWER: The connection between two parts of a cluster breaks. Each thinks the other has failed and makes itself the leader. Now both accept writes, and the data drifts apart. With a majority rule, a leader needs the votes of more than half of all nodes. With three nodes, only one side can have two, so there is at most one leader; the other side stops writing. In addition, each new leader gets a higher number, so that an old one that wakes up late is refused.
WHY: With two nodes, neither has a majority after an interruption; so either everything stops, or there is a danger of a split. This is why a small third witness is added.

## SCENARIO HARD
Two locations should both be able to rent bikes, even if the connection between them is broken. The business insists on it. How do you design it?
ANSWER: I first look for a cut in which there are no conflicts: each bike belongs to the location where it stands. Only this location may rent it. Then both can go on during an interruption, each for its own bikes. What becomes difficult is a customer who rents in the north and south at the same time, or who was blocked in the other location. For this, I ask the business: what is the damage? Probably one rental too many per customer, rarely. So we allow it, record that the check was incomplete, and settle afterwards: the customer is informed or an amount is charged. Bikes that change location are handed over by a message, and belong to no one until it arrives. Everything is tested by cutting the connection on purpose.
WHY: The trick is not a cleverer algorithm but clear ownership. The remaining conflicts become a business process with known costs.

# Subtopic: Resilience patterns

# Lesson

## TEXT Big picture
Resilience means that a system goes on working in a useful way although parts of it are disturbed. In a system of many services, something is always disturbed. Without precautions, a small failure spreads: one service becomes slow, its callers wait, their threads fill up, and in the end everything stands still. The patterns against it are old and well tried, many were collected by Michael Nygard in 2007 in the book "Release It!". The art lies in using them with the right numbers.

## TEXT Level 1: Basics
Think of the electrics in a house. If a toaster has a short circuit, the fuse for the kitchen blows. The light in the living room stays on. Nobody would build a house in which one toaster can set everything on fire.

Fuses, separate circuits, an emergency light: these are the patterns. Our example is the rental service, which depends on payment, weather and tariff.

## TABLE Key terms
| Term | Meaning | Small example |
| Timeout | Waiting has an end | 300 ms |
| Retry | Another attempt | At most 2, with pause |
| Jitter | Chance in the pause | 0 to 200 ms |
| Circuit breaker | Stops calls after many errors | Open for 30 seconds |
| Bulkhead | Separate, limited areas | 20 calls to payment |
| Fallback | Replacement | Map without weather |
| Graceful degradation | Less function, but running | Search off, renting works |

## CODE First example
The simplest and most important measure: every call has a time limit, and for unimportant things there is a replacement. Here in Python with the standard library.
```python
import json
import urllib.error
import urllib.request


def weather(city):
    try:
        url = f"https://weather.example/{city}"
        with urllib.request.urlopen(url, timeout=0.3) as response:
            return json.load(response)["text"]
    except (urllib.error.URLError, TimeoutError, KeyError, ValueError):
        return None                      # the page appears without the weather
```

## STEPS Level 2: Working knowledge
For each call to another system:
1. Set a time limit, somewhat above the normal slow value (p99), not at 30 seconds.
2. Decide whether repeating is allowed: only for temporary errors and only if repetition does no harm.
3. If so: one or two attempts, with a growing pause and chance.
4. Limit how many calls run at the same time.
5. Put a circuit breaker in front, so that a broken partner gets rest.
6. Decide on the replacement: old value, default, leave out, or an honest error.
7. Record each of these cases, or nobody will notice that the replacement has been running for weeks.
8. Try it out: switch off the partner in a test.

## DIAGRAM States of a circuit breaker
Closed -> Closed counting : calls run
Closed counting -> Open : half of them fail
Open -> Fast error : no call at all
Open -> Half open : after 30 seconds
Half open -> Closed : trials succeed
Half open -> Open : trial fails

## TEXT Level 3: Advanced
Repetition is a medicine with side effects. If each of three layers repeats three times, one request becomes 27 at the bottom, just when the system there is weak. So repeat in only one place, usually as close as possible to the disturbance, and set a budget: at most 10 percent additional requests.

Without chance, all clients that failed together come back together. Jitter distributes them.

Time limits must fit together. If the user waits 2 seconds, the inner call may not have 5. It is best to pass on the time left: gRPC does this with deadlines. What nobody is waiting for any more should be broken off.

A circuit breaker protects both sides: the caller loses no time, the partner can recover. Its weak point is the setting. With too few calls, a single error trips it, so set a minimum number. Errors of the caller, such as 400, do not count.

A replacement can be more dangerous than the error. An old price is acceptable, "payment assumed successful" is not. And a replacement that is hardly ever used is often broken itself.

Slow is worse than broken. A partner that answers after 20 seconds uses up threads, one that refuses at once does not. So count slow calls as errors.

A health check should not report "ill" because of a partner. Otherwise all your instances are taken out of service because the weather service is down.

## CODE Production example
A circuit breaker with everything that is important, in a form small enough to understand. It is better than a simple counter: it needs a minimum number, lets only one trial through after the pause, and separates "partner broken" from "our request was wrong". In real projects, use a library such as Resilience4j.
```java
class CircuitBreaker {
    static class OpenException extends RuntimeException {}

    private final int minimumCalls;
    private final double failureRate;
    private final Duration openFor;
    private final Clock clock;
    private int calls, failures;
    private Instant openUntil;          // null = closed
    private boolean trialRunning;

    CircuitBreaker(int minimumCalls, double failureRate, Duration openFor, Clock clock) {
        this.minimumCalls = minimumCalls;
        this.failureRate = failureRate;
        this.openFor = openFor;
        this.clock = clock;
    }

    <T> T call(Supplier<T> action) {
        boolean trial = enter();
        boolean failed = true;
        try {
            T result = action.get();
            failed = false;
            return result;
        } catch (IllegalArgumentException ourMistake) {
            failed = false;                     // the partner is fine
            throw ourMistake;
        } finally {
            leave(trial, failed);
        }
    }

    private synchronized boolean enter() {
        if (openUntil == null) {
            return false;
        }
        if (trialRunning || clock.instant().isBefore(openUntil)) {
            throw new OpenException();          // fail fast, no call
        }
        return trialRunning = true;             // half open: exactly one trial
    }

    private synchronized void leave(boolean trial, boolean failed) {
        if (!trial && openUntil != null) {
            return;                             // late answer from before
        }
        calls++;
        failures += failed ? 1 : 0;
        boolean trip = trial ? failed
                : calls >= minimumCalls && failures >= failureRate * calls;
        if (trial || trip || calls >= 10 * minimumCalls) {
            calls = failures = 0;               // begin a new count
            trialRunning = false;
            openUntil = trip ? clock.instant().plus(openFor) : null;
        }
    }
}
```

## TABLE This or that
| Pattern | Helps against | Danger |
| Timeout | Hanging partners | Too short: healthy calls are broken off |
| Retry | Short disturbances | Multiplies load |
| Circuit breaker | Longer failures | Wrong settings |
| Bulkhead | Spreading | Unused reserves |
| Choose first | Timeout, always | Then the others as needed |

## TEXT Level 4: Architect
List dependencies by importance: without which can we not rent? Only these may stop a rental. For all others, there is a plan for doing without. This list is made with the business.

Reduce dependencies in the critical path. The most resilient call is the one that does not take place: a copy of the tariff in your own database survives any failure of the tariff service.

Practise. Switch off a service on a quiet Tuesday morning, with notice, and watch. In nearly every first exercise, a forgotten dependency appears.

Much can be done by the platform: time limits, repetitions and limits in the service mesh. But only the program knows whether repetition does harm and what a sensible replacement is.

## TEXT A design decision
The tariff service fails twice a year for an hour. During this time, no rental can be ended. Option one: more instances of the tariff service. Option two: a circuit breaker with a default price. Option three: the rental service keeps the current tariffs itself, updated by events.

The team chooses option three. Tariffs are small and change once a month. The dependency disappears from the critical path, instead of being protected. A default price would lead to wrong bills. For the check of a credit card, which cannot be copied, a queue would be the way.

## LIST Common mistakes
- No time limit, because "it always answers". Until it does not. Set one everywhere.
- Repeating on several layers. Load is multiplied. Only one place.
- Repeating after a 400. It never helps. Only temporary errors.
- A replacement that nobody sees. The error remains unnoticed. Measure and report.
- A health check that asks all partners. One failure takes down everything. Only check yourself.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why timeouts? | Threads, spreading |
| Working | How do you repeat properly? | Temporary, idempotent, pause, chance, limit |
| Advanced | States of a circuit breaker? | Closed, open, half open; settings |
| Architect | How do you make a system robust? | Critical path, copies, practice |

## LIST Remember
- Every call has an end.
- Repeat rarely, with pause and chance.
- Slow is worse than broken.
- Separate areas so that nothing spreads.
- A replacement must be right, and visible.
- The best dependency is none.

# Questions

## THEORY MEDIUM
Three layers of services each make up to 3 attempts per call. The lowest one is down. How many calls arrive there per user request, and what do you change?
ANSWER: 3 times 3 times 3, so 27. Just when the service is overloaded, it gets 27 times the load, and cannot recover. I let only one layer repeat, usually the one directly above, and the others pass the error on. In addition: a growing pause with chance, a budget of, for example, at most 10 percent repetitions, and a circuit breaker that stops trying after many errors.
WHY: Many libraries and proxies repeat by default. So one should know all the places, including the HTTP client, the mesh and the load balancer.

## MULTIPLE_CHOICE HARD
The health check of a service calls the payment provider as well. The provider fails for five minutes. What is likely to happen in Kubernetes if this check is used as the liveness probe?
OPTIONS:
( ) Nothing, because the provider is outside
( ) Only the payment function is switched off, the rest keeps running
( ) The provider is restarted
(*) All healthy instances are restarted again and again
ANSWER: Liveness means: restart me if I fail. All instances fail at the same time because of the common cause, and restarting helps nobody.
WHY: Liveness should only check whether the process itself is still working. Even in the readiness check, a common partner is dangerous, because then all instances are taken out of traffic at the same moment.

## CODING MEDIUM
Write a Java method that repeats a call: at most a given number of attempts, growing pause with chance, only for temporary errors.
ANSWER: Whether an error is temporary is decided by a function that is passed in. The pause doubles, and a random part of it is waited for. After the last attempt, the error is thrown on, so that the caller sees the real cause.
WHY: The method must only be used for actions that may be repeated. If the thread is interrupted, it stops at once, so that the service can shut down quickly.
EXAMPLE:
```java
static <T> T retry(int attempts, Duration firstPause, Predicate<RuntimeException> temporary,
                   Supplier<T> action) {
    long pause = firstPause.toMillis();
    for (int attempt = 1; ; attempt++) {
        try {
            return action.get();
        } catch (RuntimeException e) {
            if (attempt >= attempts || !temporary.test(e)) {
                throw e;
            }
            try {
                Thread.sleep(ThreadLocalRandom.current().nextLong(pause + 1));
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw e;
            }
            pause = Math.min(pause * 2, 10_000);
        }
    }
}
```

## CODE_OUTPUT MEDIUM
A bulkhead allows two simultaneous calls. What does this Java program print?
```java
import java.util.concurrent.Semaphore;

public class Bulkhead {
    static final Semaphore PLACES = new Semaphore(2);

    static String call(int id) {
        if (!PLACES.tryAcquire()) {
            return id + ":refused";
        }
        try {
            return id < 3 ? id + ":ok " + call(id + 1) : id + ":ok";
        } finally {
            PLACES.release();
        }
    }

    public static void main(String[] args) {
        System.out.println(call(1));
        System.out.println(call(3));
    }
}
```
ANSWER: It prints `1:ok 2:ok 3:refused` and then `3:ok`. Call 1 is still running when it starts 2, and 2 starts 3. The third finds no place and is refused at once. Afterwards both places have been returned, so a new call works.
WHY: Refusing at once instead of waiting is the point: the caller can react, and no thread is tied up. `finally` makes sure that places are not lost after an error.

## SCENARIO MEDIUM
After a failure of 10 minutes, the payment service is running again, but collapses every time after a few seconds. Why, and what do you do?
ANSWER: All callers have been waiting for it. Collected messages, repeated attempts and impatient users arrive at the same time, a multiple of the normal load. Under this it falls over, and the game begins again. I let the traffic back in slowly: a limit at the entrance, first 10 percent, then more. I stop the queue consumers and start them one by one. If necessary, I switch off automatic repetition for a while. For the future: pauses with chance at the clients, circuit breakers that let only a few trials through, a limit on simultaneous work in the payment service itself that refuses quickly, and a test in which we load it with five times the traffic.
WHY: Coming back is a separate phase and often harder than the failure. A service that refuses under overload survives; one that accepts everything does not.

## SCENARIO HARD
You plan the first exercise in which a service is switched off on purpose. How do you prepare it so that you learn something and customers are not harmed?
ANSWER: I begin with an assumption that can be checked: "If the weather service is missing, the map appears in under a second without the weather." First in the test environment. For production: a quiet time with everyone present, a small part of the traffic, for example 5 percent, a clear signal for stopping (rentals per minute fall by more than 2 percent), and a way to end it in seconds. Everybody concerned knows about it, including support. During the exercise, we compare what we see with the assumption, and also check whether alarms come and whether they are understandable. Afterwards, we write down the surprises with an owner and a date, and repeat it after the correction. More important services follow only when the simple ones work.
WHY: The aim is not to break something, but to find a wrong assumption at 10 in the morning rather than at 3 at night. Without an assumption beforehand, it is only a disturbance.

# Subtopic: Distributed transactions

# Lesson

## TEXT Big picture
A distributed transaction is a change that concerns several systems and should happen completely or not at all. In one database, this is one line. If rental and payment each have their own database, there is no common "commit" any more. There are protocols for it, such as two-phase commit, but they are slow and block when one side fails. That is why, in practice, one uses a sequence of local steps with a plan for going back: the saga. It is an old idea, described in 1987 for long database transactions.

## TEXT Level 1: Basics
Think of planning a trip. You book the flight, then the hotel, then a car. No travel agent can fix all three in the same second. If no car is available, you cancel the hotel and the flight. For a short time you had a flight without a hotel, and everyone can live with that.

Cancelling is not erasing: there may be a fee, and the booking was visible. Our example is a reservation of a bike with a deposit.

## TABLE Key terms
| Term | Meaning | Small example |
| Two-phase commit | First ask all, then commit | XA |
| Saga | Local steps with compensation | Reserve, pay, unlock |
| Compensation | Undoing in terms of the business | Refund |
| Orchestration | One part directs | RentalProcess |
| Choreography | All react to events | No director |
| Outbox | Message saved with the data | Table outbox |
| Dual write | Database and broker without a common commit | The error to avoid |

## CODE First example
The outbox in SQL. Data and message are stored in the same transaction, so there are either both or neither. A separate program then reads the table and sends.
```sql
BEGIN;

UPDATE rental SET ended_at = now(), price_cents = 450 WHERE id = 9;

INSERT INTO outbox (id, topic, message_key, payload)
VALUES (gen_random_uuid(), 'rentals', '9',
        '{"type":"RentalFinished","rentalId":9,"priceCents":450}');

COMMIT;
-- only now does a separate job send the row to the broker
```

## STEPS Level 2: Working knowledge
Designing a saga:
1. First ask whether the steps could not be in one database after all.
2. Write down the steps in order, each a local transaction.
3. For each, write down how it is undone in terms of the business.
4. Put the step that cannot be undone as far back as possible.
5. After it, there is only forward: all further steps are repeated until they work.
6. Save the state of the process after each step.
7. Make all steps and compensations repeatable.
8. Set a time limit for the whole process, and decide what happens then.
9. Show users the intermediate states.

## DIAGRAM Reserving with a deposit
Start -> Bike reserved : local step 1
Bike reserved -> Deposit taken : step 2
Deposit taken -> Bike unlocked : step 3
Bike unlocked -> Rental running : finished
Deposit taken -> Deposit returned : unlocking failed
Bike reserved -> Reservation released : payment refused
Deposit returned -> Reservation released : go back

## TEXT Level 3: Advanced
The dual write is the most frequent mistake: save in the database, then send a message. If the program crashes in between, the message is missing. The other way round, the message is out but the data is not saved. The outbox solves it. Its sender may crash between sending and marking, so messages can come twice; receivers must cope with it. Instead of a job, a tool can read the change log of the database (change data capture).

Sagas have no isolation. Others see the intermediate states: a bike is reserved although the payment will be refused in a moment. So give intermediate states their own names, such as PENDING, and let others take them into account. Do not show "paid" as long as it is only planned.

Compensation can fail as well. It must be repeated until it works, and if it does not, a person has to look at it. So there must be a list of processes that are stuck.

Orchestration or choreography? With events alone, nobody depends on a director, but the process is written down nowhere. With two or three steps this is fine, with six nobody understands it. A director makes the process visible and testable, but knows all participants.

Two-phase commit still has its place, for example within one product or between two databases in one data centre. The weak point: after all have said "ready", they must wait for the decision with their locks held. If the coordinator fails at this moment, everything is blocked.

For everything with money, add an independent comparison: once a day, check whether both sides show the same. It finds what no pattern has prevented.

## CODE Production example
A director whose state is in the database. It is better than a chain of calls in one method, because after a crash it goes on where it stopped: a job calls advance again for all unfinished processes. Each call to the outside carries the process number as a key, so that repetition does no harm.
```java
enum Step { RESERVED, DEPOSIT_TAKEN, RUNNING, RETURNING_DEPOSIT, RELEASING, CANCELLED }

record Process(UUID id, long bikeId, long customerId, Step step) {}

interface ProcessStore {
    void save(UUID id, Step from, Step to);       // fails if "from" is no longer right
}

interface Bikes {
    boolean unlock(UUID key, long bikeId);        // false = finally not possible
    void release(UUID key, long bikeId);
}

interface Deposits {
    boolean take(UUID key, long customerId);      // false = refused
    void giveBack(UUID key);
}

class StartRentalSaga {
    private final ProcessStore store;
    private final Bikes bikes;
    private final Deposits deposits;

    StartRentalSaga(ProcessStore store, Bikes bikes, Deposits deposits) {
        this.store = store;
        this.bikes = bikes;
        this.deposits = deposits;
    }

    /** One step forward. Temporary errors throw; a job calls again later. */
    Step advance(Process p) {
        Step next = switch (p.step()) {
            case RESERVED -> deposits.take(p.id(), p.customerId())
                    ? Step.DEPOSIT_TAKEN : Step.RELEASING;
            case DEPOSIT_TAKEN -> bikes.unlock(p.id(), p.bikeId())
                    ? Step.RUNNING : Step.RETURNING_DEPOSIT;
            case RETURNING_DEPOSIT -> {
                deposits.giveBack(p.id());
                yield Step.RELEASING;
            }
            case RELEASING -> {
                bikes.release(p.id(), p.bikeId());
                yield Step.CANCELLED;
            }
            case RUNNING, CANCELLED -> p.step();   // finished
        };
        if (next != p.step()) {
            store.save(p.id(), p.step(), next);
        }
        return next;
    }
}
```

## TABLE This or that
| Aspect | One database | Saga | Two-phase commit |
| Intermediate states visible | No | Yes | No |
| Undoing | Rollback | Compensation | Rollback |
| Behaviour when one side fails | Everything stops | Waits, goes on later | Blocked with locks |
| Choose when | Whenever possible | Over service borders | Rarely, close together |

## TEXT Level 4: Architect
If you need a saga for a central process, check the borders again first. Data that must always change together is probably one area. Merging two services is often cheaper than a saga for all time.

Compensation is a matter for the business, not for technology. May one refund a deposit without asking? Who pays the fee? What does the customer read? Developers cannot decide this alone.

For long processes with many steps, waiting times and people, there are workflow engines that take over state, repetition and overview. Worth it from a handful of processes on; for a single one with three steps, a table is enough.

Measure how many processes are unfinished and how old the oldest is. This one number shows most disturbances before customers call.

## TEXT A design decision
When a rental ends, the payment service must be informed. Option one: a direct call after the commit. Option two: outbox and message. Option three: rental and payment in one database.

The team chooses option two. The payment provider is slow and is looked after by another team with special security rules, so the separation stays. With option one, a rental would remain unpaid after each crash at the wrong moment. If both belonged to the same team and there were no special rules, option three would be the best answer.

## LIST Common mistakes
- Save, then send, without an outbox. Messages get lost. Write both in one transaction.
- Thinking compensation deletes everything. The customer has seen the booking. Tell them.
- The irreversible step at the beginning. There is no way back. Put it late.
- State only in memory. After a restart nobody knows where it stopped. Save each step.
- No comparison between the systems. Errors are found by customers. Compare daily.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a saga? | Local steps, compensation |
| Working | Which problem does the outbox solve? | Dual write, same transaction, doubles |
| Advanced | What is missing in a saga compared with ACID? | Isolation; intermediate states visible |
| Architect | How do you avoid them? | Borders by what changes together |

## LIST Remember
- One database is the best solution, if possible.
- Local steps, each with a way back.
- Irreversible things last.
- Save the state, repeat safely.
- Data and message in one transaction.
- Compare both sides every day.

# Questions

## THEORY HARD
Which property of ACID does a saga lack, and how do you deal with the consequences?
ANSWER: Isolation. Each local step is confirmed at once and visible to others, although the whole process may still be reversed. Somebody could use a deposit or a bike that belongs to a process that is about to be cancelled. Remedies: intermediate states with their own names, such as "pending", which others respect; steps that add something instead of overwriting; the critical, irreversible step as late as possible; and a fresh check before it of whether the assumptions still hold.
WHY: Atomicity is only replaced as well: instead of "nothing happened", there is "it was compensated". For accounting, these are two entries and not zero.

## MULTIPLE_CHOICE MEDIUM
In what order do you best place these steps of a saga: A = send the bike key code by SMS (cannot be recalled), B = reserve the bike, C = take a deposit?
OPTIONS:
( ) A, B, C
( ) A, C, B
(*) B, C, A
( ) The order does not matter, since there is compensation for each step
ANSWER: What cannot be undone comes last. The reservation can be released free of charge, the deposit can be refunded, but an SMS that has been read cannot be taken back.
WHY: B stands before C, because a refund costs more than releasing a reservation. So one sorts by the effort of going back.

## CODING HARD
Write the sender for an outbox in Java: several instances may run, and no message may be lost.
ANSWER: In one transaction, the oldest unsent rows are read with a lock, sent, and marked as sent. `SKIP LOCKED` prevents two instances from sending the same ones. Marking takes place only after the confirmation of the broker. If the program crashes before the commit, the rows remain unsent and come again.
WHY: So a message can go out twice, but never be lost. With several instances, the order between bundles is not guaranteed; if it matters, only one may send, for example with an advisory lock. Old rows are deleted regularly.
EXAMPLE:
```java
record OutboxRow(UUID id, String topic, String key, String payload) {}

class OutboxSender {
    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String, String> kafka;

    OutboxSender(JdbcTemplate jdbc, KafkaTemplate<String, String> kafka) {
        this.jdbc = jdbc;
        this.kafka = kafka;
    }

    @Scheduled(fixedDelay = 500)
    @Transactional
    public void sendNext() throws Exception {
        List<OutboxRow> rows = jdbc.query("""
                SELECT id, topic, message_key, payload
                FROM   outbox
                WHERE  sent_at IS NULL
                ORDER  BY created_at
                LIMIT  100
                FOR UPDATE SKIP LOCKED
                """, (row, n) -> new OutboxRow(row.getObject(1, UUID.class),
                        row.getString(2), row.getString(3), row.getString(4)));

        List<CompletableFuture<?>> confirmations = new ArrayList<>();
        for (OutboxRow row : rows) {
            confirmations.add(kafka.send(row.topic(), row.key(), row.payload()));
        }
        for (CompletableFuture<?> confirmation : confirmations) {
            confirmation.get(5, TimeUnit.SECONDS);        // an error rolls back the marking
        }
        for (OutboxRow row : rows) {
            jdbc.update("UPDATE outbox SET sent_at = now() WHERE id = ?", row.id());
        }
    }
}
```

## CODE_OUTPUT MEDIUM
A small saga runs steps and undoes them after an error. What does this Python program print?
```python
def run(steps):
    done, log = [], []
    for name, works in steps:
        if works:
            log.append(name)
            done.append(name)
        else:
            log.append(f"{name} failed")
            while done:
                log.append(f"undo {done.pop()}")
            break
    return log


print(run([("reserve", True), ("pay", True), ("unlock", False), ("mail", True)]))
```
ANSWER: It prints `['reserve', 'pay', 'unlock failed', 'undo pay', 'undo reserve']`. The successful steps are undone in reverse order. The failed step itself is not undone, and the email is never sent.
WHY: In reality, "failed" is not always clear: after a time limit, the step may have worked after all. Then it must be asked about or undone as a precaution, and undoing something that never happened must do no harm.

## SCENARIO MEDIUM
The daily comparison shows 12 rentals that are finished but have no payment. There is no outbox; the service calls the payment service after the commit. Explain and correct it.
ANSWER: Between commit and call, the service crashed or was restarted, or the call failed and nobody repeated it. Probably the 12 cases lie at the times of releases or disturbances; I check that. Now: trigger the payments again, with the number of the rental as the key, so that none is charged twice, and inform customers if it is long ago. Then an outbox: the row "payment due" is created in the transaction that ends the rental, and a sender repeats until the payment service has confirmed. The daily comparison stays, with an alarm from the first case.
WHY: Without the comparison, the loss would have remained unnoticed for months. It cost little and found what the architecture had overlooked.

## SCENARIO HARD
A process is stuck: the deposit was taken, unlocking failed, and the refund has been failing for two hours because the provider is down. The customer is on the phone. How should your system be built for this case?
ANSWER: The process is in the state "returning deposit" and is repeated with a growing pause until it works; so the money does not get lost. Support sees the process in a view: which steps, when, which error, what comes next. They can honestly tell the customer: "The bike did not open. Your deposit will be returned automatically, by tomorrow at the latest." The app shows the same. If the refund does not work after 24 hours, the process goes to a person who can trigger it in another way, for example as a credit; the key prevents both from happening. An alarm looks at the age of unfinished processes, so that we notice before the customer calls. For the future I check whether a card reservation instead of a charge is possible, which expires by itself.
WHY: Technical patterns bring the process to its end. Trust is created by the fact that customer and support can see where it stands. The best compensation is one that happens by itself.
