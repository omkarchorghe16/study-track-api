# Topic: Spring Framework and Spring Boot

# Subtopic: Messaging

# Lesson

## TEXT Big picture
When a rental ends, an invoice must be written, a mail sent and the statistics updated. If the service calls all of them one after the other, the customer waits for everything, and if the mail service is down, the return of the bike fails. With messaging, the service only says "rental 7 has ended" and carries on. A broker keeps the message until each receiver has processed it. This separates the parts in time: one may be slow or off without the others noticing. The price is that you must now deal with delays, repetitions and order.

## TEXT Level 1: Basics
Think of the difference between a phone call and a letter. With a call, both must have time at the same moment. With a letter, you put it into the box and go. The post keeps it until it is delivered. But you do not know when it is read, and sometimes the same letter arrives twice.

A call by HTTP is the phone call, a message is the letter.

## TABLE Key terms
| Term | Meaning | Example |
| Producer | Sends messages | Rental service |
| Consumer | Receives and processes | Invoice service |
| Broker | Keeps and distributes | Kafka, RabbitMQ |
| Event | Something has happened | RentalEnded |
| Command | Something is to be done | SendInvoice |
| Idempotent | Twice has the same effect as once | Invoice exists already |
| Dead letter | Message that nobody can process | For later inspection |

## CODE First example
An event is a small record in the past tense. The service knows only an interface of its own, so it does not matter to the business logic which broker is behind it.
```java
record RentalEnded(UUID eventId, long rentalId, Instant endedAt) {}

interface RentalEvents {
    void publish(RentalEnded event);
}

@Service
class ReturnService {
    private final RentalEvents events;

    ReturnService(RentalEvents events) { this.events = events; }

    void giveBack(long rentalId) {
        // ... mark the rental as ended
        events.publish(new RentalEnded(UUID.randomUUID(), rentalId, Instant.now()));
    }
}
```

## STEPS Level 2: Working knowledge
What to decide for each message:
1. Event or command? An event has any number of receivers, a command exactly one.
2. What is in it? The number, the time, an id of its own, and what most receivers need.
3. What is the order bound to? Usually to one object, for example the bike.
4. What happens with an error? How often to repeat, and where to put it afterwards.
5. How does the receiver recognise a repetition? By the id of the event.
6. How may the format change? Only add fields that receivers can ignore.

## DIAGRAM One event, three receivers
Rental service -> Broker : RentalEnded
Broker -> Invoice service : own copy
Broker -> Mail service : own copy
Broker -> Statistics : own copy
Invoice service -> Dead letters : after several errors
Dead letters -> Support : looks at it

## TEXT Level 3: Advanced
There are three promises. "At most once": a message may be lost. "At least once": it is never lost but may come twice. "Exactly once" exists only within a system such as Kafka; as soon as a mail or a foreign database is involved, it does not hold. So you work with "at least once" and make the receivers idempotent.

The simplest way: a table with the ids processed. The insert of the id and the change of the data take place in the same transaction. If the id is already there, the message is skipped.

A second gap lies with the sender. It saves to the database and sends to the broker. If it fails in between, one of the two is missing. A transaction over both does not exist in practice. The solution is the outbox: the event is written into a table in the same transaction, and a task sends it afterwards.

Messages in a queue are a buffer, not a solution for permanent overload. If more arrives than is processed, the queue grows until it is full. So watch its length and the age of the oldest message.

## TABLE This or that
| Way | Strength | Choose when |
| HTTP call | Answer at once, simple | The caller needs the result |
| Spring event in the program | No broker | Everything in one application |
| RabbitMQ | Flexible distribution, single messages | Tasks, commands |
| Kafka | Keeps everything, large amounts | Streams of events, several readers |
| Task table in the database | No new system | Small amounts |

## TEXT Level 4: Architect
Messaging makes systems independent and at the same time harder to follow. Nobody sees any longer in the code what happens after a return. So you need a list of all events with sender and receivers, a common format and tracing across the broker.

The format of an event is a contract like an API, but with a difference: old messages may be read again years later. Plan versions from the beginning, and have a build check whether a change is compatible.

Do not introduce a broker because it is modern. A second system must be operated, secured and understood.

## TEXT A design decision
After a return, invoice, mail and statistics should follow. Option one: three HTTP calls. Option two: events through a broker. Option three: outbox table, processed by the same application.

With one application and 500 returns a day, the team chooses option three: no new system, and nothing is lost. Only when two other teams want to read the events does it add a broker, and the outbox stays as its source.

## LIST Common mistakes
- Assuming that each message comes once. Two invoices. Make the receiver idempotent.
- Sending within the transaction. The event is out, the data rolled back. Outbox.
- Repeating without end. One broken message blocks everything. Limit and dead letters.
- Nobody looks at the dead letters. Silent loss. Alarm from the first one on.
- Sending whole entities. The inside becomes a contract. A small record.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why messages instead of calls? | Separation in time, failure, load |
| Working | What does idempotent mean? | Twice as once, id remembered |
| Advanced | What problem does the outbox solve? | Database and broker, no common transaction |
| Architect | When no broker? | Few messages, one application, operation |

## LIST Remember
- At least once is the normal case.
- Receivers must stand repetitions.
- The outbox closes the gap at the sender.
- Dead letters need somebody to look.
- Order only per object.
- The format is a contract.

# Subtopic: Messaging › Kafka basics

# Lesson

## TEXT Big picture
A classic queue gives out a message and deletes it. If a second team wants to have it as well, or if you discover a mistake and want to process yesterday again, it is gone. Kafka is built differently: it is a log to which entries are only added. They remain for a set time, whether read or not. Each reader remembers for itself how far it has read. So many can read the same data independently, new ones can start from the beginning, and very large amounts can be distributed over many computers.

## TEXT Level 1: Basics
Think of a diary in several volumes, always written at the end. Each reader has a bookmark of their own. If you read quickly, you do not disturb those who read slowly. And you may put the bookmark back and read again.

The volumes are the partitions, the bookmark is the offset. In the bike rental, all entries of the same bike are in the same volume, so they are in the right order.

## TABLE Key terms
| Term | Meaning | Example |
| Topic | Named log | rentals |
| Partition | Part of it, ordered in itself | rentals, number 2 |
| Offset | Position in a partition | 1041 |
| Key | Determines the partition | bike-7 |
| Consumer group | Readers that share the work | invoice-service |
| Rebalance | Partitions are distributed anew | One reader fails |
| Lag | How far a group is behind | 5,000 messages |

## CODE First example
Sending with a key and receiving in a group. The messages here are texts; Spring Boot uses text for key and value by default.
```java
@Component
class RentalPublisher {
    private final KafkaTemplate<String, String> kafka;

    RentalPublisher(KafkaTemplate<String, String> kafka) { this.kafka = kafka; }

    void ended(String bike, String message) {
        kafka.send("rentals", bike, message);   // the key keeps the order per bike
    }
}

@Component
class InvoiceListener {
    @KafkaListener(topics = "rentals", groupId = "invoice-service")
    void onRental(String message) {
        System.out.println("invoice for " + message);
    }
}
```

## STEPS Level 2: Working knowledge
From sending to processing:
1. The producer calculates the partition from the key. The same key always gives the same one, as long as their number does not change.
2. The broker adds the message and copies it to other brokers.
3. With acks=all, the default today, it confirms only when the copies in sync have it.
4. The consumer fetches messages in portions.
5. Within a group, each partition belongs to exactly one reader. With 3 partitions, a fourth reader has nothing to do.
6. A second group gets all the messages again.
7. After processing, the group stores its offset. After a failure, it continues there.

If processing fails:
8. By default, Spring tries the message ten times in total without a pause, then writes it to the log and goes on to the next. Set up a dead letter topic, otherwise it is lost.

## DIAGRAM Partitions and groups
Producer -> Partition 0 : key bike-7
Producer -> Partition 1 : key bike-8
Partition 0 -> Invoice reader A : same group
Partition 1 -> Invoice reader B : same group
Partition 0 -> Statistics reader : other group
Partition 1 -> Statistics reader : other group

## TEXT Level 3: Advanced
Order exists only within a partition. Messages without a key are spread, and then there is no order for a bike. If the number of partitions is increased, keys move to other partitions, and the order is interrupted at this point. So choose the number generously from the beginning.

Duplicates arise after processing and before storing the offset. If the reader fails there, its successor reads the same messages again. This happens regularly, for example with each new release. Spring stores the offset after processing a portion, so nothing is lost, but repetitions are normal.

If processing takes too long, the reader does not ask for new messages in time (max.poll.interval.ms, five minutes by default). Kafka considers it failed, gives its partitions to others, and these begin the same work. A vicious circle arises. The remedies: smaller portions with max.poll.records, or shorter processing.

A broken message, for example invalid JSON, already fails when reading it. Without an ErrorHandlingDeserializer, the reader hangs on this one place for ever.

acks=all protects only together with min.insync.replicas=2 and three copies. Otherwise "all" may mean a single broker.

The exactly-once processing of Kafka applies to reading, calculating and writing within Kafka. For your database, only an idempotent receiver helps.

## CODE Production example
Repetition with increasing pauses, then the dead letter topic. Errors that no repetition can heal go there at once. The receiver stores the id of the event in the same transaction as the invoice.
```java
@Configuration
class KafkaErrors {
    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> kafka) {
        var pauses = new ExponentialBackOff(500, 2.0);
        pauses.setMaxAttempts(4);
        var handler = new DefaultErrorHandler(
                new DeadLetterPublishingRecoverer(kafka), pauses);   // topic rentals-dlt
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        return handler;
    }
}

@Component
class InvoiceConsumer {
    private final JdbcClient jdbc;

    InvoiceConsumer(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Transactional
    @KafkaListener(topics = "rentals", groupId = "invoice-service")
    public void onRentalEnded(ConsumerRecord<String, String> message) {
        Header id = message.headers().lastHeader("event-id");
        if (id == null) {
            throw new IllegalArgumentException("event-id is missing");
        }
        int isNew = jdbc.sql("""
                        insert into processed_event (event_id) values (:id)
                        on conflict do nothing
                        """)
                .param("id", new String(id.value(), StandardCharsets.UTF_8))
                .update();
        if (isNew == 1) {
            jdbc.sql("insert into invoice (rental) values (:rental)")
                    .param("rental", message.value())
                    .update();
        }
    }
}
```

## TABLE This or that
| Question | Kafka | RabbitMQ |
| After reading | Message remains | Message is deleted |
| Order | Per partition | Per queue, with one reader |
| Distribution | By topic and key | By flexible rules |
| Reading again | Yes | No, not with normal queues |
| Choose when | Many events, several readers | Tasks, single repetition |

## TEXT Level 4: Architect
The key is the most important decision. It determines order and distribution. If one customer produces half of all the messages, one partition is overloaded while the others wait. Then choose a finer key, for example customer and bike.

Keep a register for the formats (schema registry) and check compatibility in the build. In Kafka, old and new messages lie next to each other.

Plan the retention: seven days are the default. For reading everything again there are longer times or compacted topics, which keep the last state for each key. Personal data is a special problem there, since single entries cannot simply be deleted. Store only the number and keep the data in the service.

## TEXT A design decision
Positions of 10,000 bikes arrive every 10 seconds, that is 1,000 per second. Live map, theft alarm and evaluation need them. Option one: direct writing to PostgreSQL. Option two: RabbitMQ with three queues. Option three: Kafka with the bike as the key.

The team chooses option three. Three groups read independently, the order per bike is right, and the evaluation can go through yesterday again after a correction. With only one receiver and 100 messages per minute, Kafka would be too much effort.

## LIST Common mistakes
- Sending without a key. Order is lost. Number of the object as the key.
- More readers than partitions. The surplus ones do nothing. Plan enough partitions.
- Default error handling. The message is skipped after ten attempts. Dead letter topic.
- Long processing. Constant redistribution. Smaller portions.
- Receiver not idempotent. Double invoices after each release. Remember the id.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a partition? | Ordered part, basis for distribution |
| Working | How do groups share the work? | One partition, one reader per group |
| Advanced | Where do duplicates come from? | Failure before storing the offset |
| Architect | How do you choose the key? | Order, even distribution |

## LIST Remember
- A log and not a queue.
- Order only within a partition.
- Same key, same partition.
- At most as many readers as partitions.
- Repetitions are normal.
- Dead letter topic and watching the lag.

# Questions

## THEORY MEDIUM
How do partitions and consumer groups work together? What happens with 3 partitions and 5 instances in one group?
ANSWER: Within a group, each partition is assigned to exactly one reader. In this way, the work is shared and the order in the partition is kept. With 3 partitions and 5 instances, three are working and two have nothing to do; they take over if one fails. More speed is only possible with more partitions. A second group with a different name is independent: it receives all messages and has its own offsets.
WHY: The number of partitions is therefore the upper limit for processing in parallel. It can be increased later, but then keys move to other partitions, and the order per key is interrupted once.

## MULTIPLE_CHOICE HARD
A listener with the default settings of Spring for Kafka throws an exception for one certain message each time. What happens to it?
OPTIONS:
( ) It is repeated for ever and blocks the partition
( ) It goes automatically to the topic with the ending `-dlt`
(*) After ten attempts it is logged and skipped
( ) It is skipped immediately, and the offset is stored
ANSWER: The `DefaultErrorHandler` tries it ten times in total without a pause. Then it only writes the error to the log and carries on with the next message.
WHY: For the business, the message is lost, with one line in the log. A dead letter topic only exists if a `DeadLetterPublishingRecoverer` or `@RetryableTopic` is set up.

## CODE_OUTPUT MEDIUM
The topic `rentals` has 3 partitions and is empty. Group `a` has three readers, group `b` one. How many messages does each group process in total, and is the order of the five messages kept in group `a`?
```java
for (int i = 0; i < 5; i++) {
    kafka.send("rentals", "bike-7", "message " + i).get();
}
```
ANSWER: Each group processes 5 messages, 10 in total. All have the same key, so they are in the same partition, and in group `a` a single reader processes them in the order 0 to 4. The other two readers have nothing to do.
WHY: The example also shows the reverse: with only one key, more readers bring nothing. With 30 different keys, all three partitions would be used.

## CODING MEDIUM
Set up error handling for a listener: three attempts in total with one second in between, then the message should go to a dead letter topic. Invalid contents should go there without a repetition.
ANSWER: A `DefaultErrorHandler` as a bean is used by Spring Boot for all listeners. `FixedBackOff(1000, 2)` means two repetitions after the first attempt, so three in total. The recoverer sends to the topic with the ending `-dlt`, with the cause in the headers.
WHY: During the pause, the partition stands still, including all other keys in it. For longer waiting times, `@RetryableTopic` is better: the message waits in a topic of its own, but then it can be overtaken by later ones.
EXAMPLE:
```java
class InvalidContentException extends RuntimeException {}

@Configuration
class ErrorHandling {
    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> kafka) {
        var recoverer = new DeadLetterPublishingRecoverer(kafka);
        var handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000, 2));
        handler.addNotRetryableExceptions(InvalidContentException.class);
        return handler;
    }
}
```

## SCENARIO HARD
Since this morning, the lag of the group `invoice-service` has been growing. The log shows again and again that partitions are taken away and distributed anew. The invoice service calls a tax service for each message, which has been slow since this morning. Explain this, and proceed.
ANSWER: A portion contains up to 500 messages. If the tax service needs one second for each, the portion takes over eight minutes. After five minutes without a new request, Kafka considers the reader failed and gives the partition to another one, which starts the same portion from the beginning. Hardly anything is ever finished.
- Immediately: reduce `max.poll.records`, for example to 20, so that a portion is finished in time. Set a short time limit for the call.
- Check whether invoices were created twice, and whether the receiver is idempotent.
- With a failure of the tax service: a circuit breaker that pauses the listener instead of sending thousands of messages to the dead letters.
- In the long run: ask the tax service for many at once, or keep rates in the own store.
- Alarm on the age of the oldest message, not just on the number.
WHY: More instances do not help beyond the number of partitions, and each new one triggers another distribution. The cause is the time per portion.

# Subtopic: Messaging › RabbitMQ

# Lesson

## TEXT Big picture
Many tasks need no log for years but a reliable distribution: this mail is to be sent once, by any one of five workers, and if it fails, again later. RabbitMQ is made for this. The sender does not write into a queue directly but hands over to an exchange, which distributes according to rules. Each message is confirmed individually by the receiver and only then deleted. This makes it well suited to tasks, priorities and delays, whereas Kafka is strong with streams that several want to read.

## TEXT Level 1: Basics
Think of a post office. You hand in a letter with an address. The sorting (exchange) looks at the address (routing key) and puts it into the right boxes (queues). A postman (consumer) takes a letter, delivers it and reports back. If he does not report, the letter goes back into the box.

One letter can be put into several boxes, and one box may be emptied by several postmen.

## TABLE Key terms
| Term | Meaning | Example |
| Exchange | Distributes messages | rentals |
| Queue | Keeps them for receivers | mail |
| Binding | Rule between the two | rental.* to mail |
| Routing key | Address of the message | rental.ended |
| Ack | Processed, may be deleted | After success |
| Prefetch | How many a receiver gets in advance | 250 by default in Spring |
| Dead letter exchange | Where refused ones go | dlx |

## CODE First example
Exchange, queue and binding are beans; Spring creates them at the broker. In Spring Boot 4.2, the starter is called spring-boot-starter-rabbitmq.
```java
@Configuration
class RentalQueues {
    @Bean TopicExchange rentals() { return new TopicExchange("rentals"); }

    @Bean Queue mail() { return QueueBuilder.durable("mail").build(); }

    @Bean
    Binding mailBinding(Queue mail, TopicExchange rentals) {
        return BindingBuilder.bind(mail).to(rentals).with("rental.*");
    }
}

@Component
class MailWorker {
    @RabbitListener(queues = "mail")
    void send(String message) {
        System.out.println("mail: " + message);
    }
}

@Component
class RentalSender {
    private final RabbitTemplate rabbit;

    RentalSender(RabbitTemplate rabbit) { this.rabbit = rabbit; }

    void ended(String rental) {
        rabbit.convertAndSend("rentals", "rental.ended", rental);
    }
}
```

## STEPS Level 2: Working knowledge
The kinds of exchange:
1. direct: the routing key must match exactly.
2. topic: with placeholders. A star stands for exactly one word, # for any number.
3. fanout: to all bound queues, the key does not matter.

The way of a message:
4. The exchange puts a copy into each matching queue. If none matches, the message is discarded without an error.
5. The broker delivers up to prefetch messages to a receiver in advance.
6. If the listener method ends normally, Spring confirms, and the message is deleted.
7. If it throws an exception, Spring returns the message to the queue by default, and it comes again at once. Without a limit, this is an endless loop.
8. So set up retry with a limit and a dead letter exchange.

## DIAGRAM Sending, error, dead letters
Producer -> Exchange : rental.ended
Exchange -> Queue mail : matches rental.*
Queue mail -> Worker : delivers
Worker -> Queue mail : ack, deleted
Queue mail -> Dead letter exchange : refused
Dead letter exchange -> Queue mail.dead : keeps

## TEXT Level 3: Advanced
Three things must come together so that nothing is lost: the queue is durable, the message is persistent (the default in Spring), and the sender waits for the confirmation of the broker (publisher confirms). Without confirmation, the sender does not notice if the broker fails just then. Against unroutable messages, publisher returns help.

A durable queue on one computer is lost with it. Quorum queues keep copies on several nodes and are the recommended kind for important data. The older mirrored queues were removed in version 4.

Prefetch influences distribution. With 250, the first worker takes 250 slow tasks for itself while the second has nothing to do. For long tasks, a small value such as 1 to 10 is right.

With several workers on a queue, the order is no longer guaranteed, and after a repetition it is not guaranteed anyway. If it is needed, one can allow only a single active consumer.

The retry of Spring by default repeats within the listener, in the thread of the worker. During the pause, this worker is blocked. After the last attempt, the message is refused and goes to the dead letters if an exchange for it is set up, otherwise it is discarded.

The properties of a queue cannot be changed later. If a queue "mail" exists without a dead letter exchange and you add it in the code, the broker refuses with PRECONDITION_FAILED. A new queue or a policy at the broker solves it.

## CODE Production example
Quorum queue with dead letters, small prefetch and a defined number of attempts. The settings stand in the comment, as they belong into application.yml.
```java
// spring.rabbitmq:
//   publisher-confirm-type: correlated
//   listener.simple:
//     prefetch: 5
//     default-requeue-rejected: false
//     retry: { enabled: true, initial-interval: 1s, multiplier: 2, max-retries: 3 }
@Configuration
class MailQueues {
    @Bean TopicExchange rentals() { return new TopicExchange("rentals"); }

    @Bean DirectExchange deadLetters() { return new DirectExchange("dlx"); }

    @Bean
    Queue mail() {
        return QueueBuilder.durable("mail").quorum()
                .deadLetterExchange("dlx").deadLetterRoutingKey("mail").build();
    }

    @Bean Queue mailDead() { return QueueBuilder.durable("mail.dead").quorum().build(); }

    @Bean
    Declarables bindings() {
        return new Declarables(
                BindingBuilder.bind(mail()).to(rentals()).with("rental.*"),
                BindingBuilder.bind(mailDead()).to(deadLetters()).with("mail"));
    }

    @Bean MessageConverter json() { return new JacksonJsonMessageConverter(); }
}

record RentalEnded(String eventId, long rentalId, String email) {}

@Component
class MailListener {
    @RabbitListener(queues = "mail")
    void onEnded(RentalEnded event) {
        if (event.email() == null) {
            throw new AmqpRejectAndDontRequeueException("no address: " + event.rentalId());
        }
        // send, and remember eventId so that a repetition sends nothing
    }
}
```

## TABLE This or that
| Kind of exchange | Rule | Choose when |
| direct | Exact key | One task, one queue |
| topic | Pattern with * and # | Events by kind |
| fanout | To all | Everybody should know it |
| headers | By headers | Rarely |

## TEXT Level 4: Architect
RabbitMQ is good at keeping queues short. If millions of messages pile up, it becomes slower. Set an upper limit for length or age, and decide what happens beyond it. For long keeping, Kafka or its streams are the better choice.

Decide who owns exchanges and queues. A good rule: the exchange belongs to the sender, the queue and its binding to the receiver. Then a new receiver can join without a change at the sender.

Operation needs a cluster of three nodes, updates without interruption and alarms on memory, disk and length. For a single queue in one application, a table in PostgreSQL with "for update skip locked" is often enough.

## TEXT A design decision
Invoices as PDF take 20 seconds each, at the end of the month there are 50,000. Option one: create them in the request. Option two: RabbitMQ with as many workers as needed. Option three: Kafka.

The team chooses option two with a prefetch of 1. Each worker takes one task, and more workers can be started at the end of the month. With Kafka, the number of partitions would limit the workers, and one slow invoice would hold up all those behind it.

## LIST Common mistakes
- No limit for repetition. Endless loop with full load. Retry and dead letters.
- Large prefetch with slow tasks. Uneven work. Small value.
- Ack before processing. Lost after a failure. Confirm afterwards.
- No binding. Messages disappear silently. Publisher returns, test.
- Changing a queue in the code. PRECONDITION_FAILED. Policy or new queue.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does an exchange do? | Distributes by rules to queues |
| Working | direct, topic, fanout? | Exact, pattern, all |
| Advanced | How is nothing lost? | Durable, persistent, confirms, ack afterwards |
| Architect | RabbitMQ or Kafka? | Tasks or stream, reading again |

## LIST Remember
- Senders know exchanges, receivers know queues.
- Without a binding, the message is gone.
- Confirm only after processing.
- An exception means: again at once, unless limited.
- Small prefetch for long tasks.
- Quorum queues for important data.

# Questions

## THEORY MEDIUM
What must be set up so that a message in RabbitMQ is not lost between sender and receiver?
ANSWER: It must be secured on each section.
- Sender: publisher confirms, so that it learns that the broker has the message, and publisher returns for messages without a matching queue.
- Broker: durable queue and persistent message; against the failure of a node, a quorum queue.
- Receiver: confirm only after successful processing, which is the default in Spring.
- Errors: limited repetition and a dead letter exchange that somebody watches.
The result is "at least once", so the receiver must be idempotent.
WHY: Often only the queue is made durable. But if the sender does not wait for the confirmation, a message can be lost on the way, and nobody notices.

## THEORY HARD
When do you choose RabbitMQ and when Kafka? Give the reasons by what happens to a message after reading.
ANSWER: RabbitMQ deletes a message after the confirmation and manages each one separately. So any number of workers can share a queue, single messages can be repeated, delayed or sorted out. This fits tasks. Kafka keeps the messages and only remembers a position for each group. So several groups can read the same independently, and one can read again from an earlier time. This fits events and large streams. But within a partition, the messages are processed one after the other: a slow one holds up the others, and the number of partitions limits the workers.
WHY: The amount alone is a weak argument, since most applications stay far below the limits of both. The questions "one receiver or several?" and "do we need to read again?" decide better.

## MULTIPLE_CHOICE MEDIUM
A queue is bound to a topic exchange with `rental.*`. Which routing key gets into the queue?
OPTIONS:
( ) `rental`
(*) `rental.ended`
( ) `rental.ended.late`
( ) `city.rental.ended`
ANSWER: The star stands for exactly one word. `rental.ended` consists of `rental` and exactly one more word.
WHY: `rental.#` would also accept `rental` and `rental.ended.late`, as `#` stands for any number of words, including none. If no binding matches, the broker discards the message without an error at the sender.

## CODING MEDIUM
Set up a queue `invoice` so that refused messages end up in `invoice.dead` and wait there. Bind it to the topic exchange `rentals` for all events of rentals, however many words they have.
ANSWER: The queue names the exchange for dead letters. A second queue is bound to it. `rental.#` covers all events. The listener must not return failed messages without a limit, so `default-requeue-rejected=false` or retry with a limit is needed.
WHY: Without the setting, a failed message goes back to the front of the queue and never reaches the dead letters. If the queue `invoice` already exists with other properties, the start fails; then a policy at the broker is the way.
EXAMPLE:
```java
@Configuration
class InvoiceQueues {
    @Bean TopicExchange rentals() { return new TopicExchange("rentals"); }

    @Bean DirectExchange deadLetters() { return new DirectExchange("dlx"); }

    @Bean
    Queue invoice() {
        return QueueBuilder.durable("invoice")
                .deadLetterExchange("dlx").deadLetterRoutingKey("invoice").build();
    }

    @Bean Queue invoiceDead() { return QueueBuilder.durable("invoice.dead").build(); }

    @Bean
    Declarables invoiceBindings() {
        return new Declarables(
                BindingBuilder.bind(invoice()).to(rentals()).with("rental.#"),
                BindingBuilder.bind(invoiceDead()).to(deadLetters()).with("invoice"));
    }
}
```

## SCENARIO HARD
After a release, the CPU of the mail service is at 100 percent, the log grows by gigabytes, and always shows the same exception for the same message. Other mails go out very slowly. What has happened, and what do you do?
ANSWER: The message cannot be processed, for example because a field is missing. The listener throws an exception, Spring returns the message, and the broker delivers it again at once. This is an endless loop that occupies the workers.
- Immediately: take the message out of the queue and keep it, or switch on `default-requeue-rejected=false`, if a dead letter exchange exists. Without one, the message would be discarded.
- Find the cause: did the release change the format? Then other messages are affected as well, and going back is the quickest solution.
- In the long run: retry with a limit and growing pauses, dead letter exchange, and an alarm from the first dead letter on.
- Refuse errors that no repetition can heal at once, with `AmqpRejectAndDontRequeueException`.
- Prepare a way of sending dead letters again after the correction. Since mails may have gone out already, the receiver needs the id of the event.
WHY: The default is meant well: with a short failure of the database, nothing is lost. It becomes dangerous with messages that can never succeed, called poison messages.

# Subtopic: Scheduling and async processing

# Lesson

## TEXT Big picture
Not everything happens because a user clicks. Reports are created at night, expired reservations deleted every minute. And not everything that a user triggers must be finished before they get an answer. Spring has two annotations for this: @Scheduled runs a method by a timetable, @Async runs it in another thread. Both take a minute to set up. The surprises come later: tasks that hinder each other, that run in three instances at once, or whose errors nobody ever sees.

## TEXT Level 1: Basics
Think of a household. The alarm clock rings each day at seven: that is @Scheduled. You ask somebody to take the letters away while you carry on cooking: that is @Async. You do not wait for them. But if they lose the letters, you only find out if you ask.

In the bike rental, reservations not collected are released every minute, and confirmations are sent in the background.

## TABLE Key terms
| Term | Meaning | Example |
| fixedRate | Distance from start to start | Every 60 seconds |
| fixedDelay | Pause between end and start | 60 seconds after the end |
| cron | Timetable with six fields | 0 0 3 * * * |
| Executor | Manages the threads | applicationTaskExecutor |
| CompletableFuture | Result that comes later | join() waits |
| Lock | Only one instance runs it | ShedLock |

## CODE First example
Both must be switched on by an @Enable annotation. The cron expression begins with seconds, unlike under Linux.
```java
@Configuration
@EnableScheduling
@EnableAsync
class Background {}

@Component
class Reservations {
    @Scheduled(fixedDelayString = "PT1M")
    void releaseExpired() {
        System.out.println("released");
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "Europe/Berlin")
    void nightlyReport() {
        System.out.println("report");
    }
}

@Service
class Confirmations {
    @Async
    public void send(String customer) {
        System.out.println("mail to " + customer);
    }
}
```

## STEPS Level 2: Working knowledge
For @Scheduled:
1. The method has no parameters.
2. Use fixedDelay if a run must never begin before the last one has finished.
3. Use cron for times of day, and state the time zone.
4. By default, there is only one thread for all tasks. Set spring.task.scheduling.pool.size if there are several.
5. Catch errors and log them. After an exception, the task runs again at the next time.

For @Async:
6. The call must come from another bean, since it works through a proxy.
7. Return void or a CompletableFuture. With void, the caller never learns of an error.
8. Set limits for the executor. By default, Spring Boot has 8 threads and a queue without a limit.

## DIAGRAM Call with @Async
Controller -> Proxy : send
Proxy -> Executor : hands over
Proxy -> Controller : returns at once
Executor -> Queue : all threads busy
Queue -> Thread task-1 : free again
Thread task-1 -> Confirmations : runs send

## TEXT Level 3: Advanced
One thread for all tasks means that a report of 20 minutes holds up the task that should run every minute. There is no message about it. This is the most frequent surprise.

With virtual threads (spring.threads.virtual.enabled=true), this changes: each run gets a thread of its own. A task with fixedRate that takes longer than its interval then overlaps with itself. With fixedDelay, this does not happen.

Each instance has its own timetable. With three instances, the report is created three times. A lock in the database, for example with the library ShedLock, or a CronJob of Kubernetes ensures that only one runs.

When the clocks change, an hour is missing in spring. A task at 2:30 does not run on that day in Berlin; Spring goes on to the next day. In autumn, the hour exists twice. Put important tasks at a time outside of it, or use UTC.

The queue of the executor is unlimited by default. If tasks arrive faster than they are processed, it grows until memory is full. The setting for the maximum number of threads has no effect at all here, because new threads are only created when the queue is full. And everything in the queue is lost at a restart.

In the other thread, some things are missing: the transaction, the logged-in user, the trace number, the request. Pass what is needed as parameters. Do not pass on entities with lazy relationships.

## CODE Production example
An executor with limits. If the queue is full, the caller does the work itself, which slows down the inflow. At the end, the running tasks are waited for. Errors of void methods are logged and counted in one place.
```java
@Configuration
@EnableAsync
class AsyncConfiguration implements AsyncConfigurer {
    private static final System.Logger LOG = System.getLogger("async");

    @Bean
    ThreadPoolTaskExecutor mailExecutor() {
        var executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("mail-");
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(200);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(20);
        return executor;
    }

    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return (error, method, arguments) ->
                LOG.log(System.Logger.Level.ERROR, "Failed: " + method.getName(), error);
    }
}

@Service
class MailService {
    @Async("mailExecutor")
    public CompletableFuture<Boolean> send(String address) {
        return CompletableFuture.completedFuture(address.contains("@"));
    }
}
```

## TABLE This or that
| Way | Survives a restart | Choose when |
| @Async | No | Loss can be borne |
| @Scheduled | The timetable yes, the run no | Small regular tasks |
| Task table or outbox | Yes | Must not be lost |
| Message broker | Yes | Other services, much load |
| Quartz, JobRunr | Yes | Many timetables, surface |
| CronJob in Kubernetes | Yes, new start | Long task, own resources |

## TEXT Level 4: Architect
The first question is: what happens if the process ends right now? With @Async, everything not finished is gone. For a confirmation that the customer expects, that is not acceptable. Then write the task into a table in the same transaction and let a scheduled method work through it. This needs no new system and survives everything.

Separate heavy background work from the service that answers customers. A report that needs all the memory should not bring down the rental. A deployment of its own from the same code is often enough.

Every regular task needs monitoring that notices when it does not run. An error is visible, a missing run is not. Report the time of the last success and raise an alarm if it is too old.

## TEXT A design decision
Invoices are to be sent every night. There are three instances. Option one: @Scheduled with ShedLock. Option two: CronJob in Kubernetes. Option three: each instance takes portions from a task table with "for update skip locked".

The team chooses option three. All three instances work together, a failed invoice is repeated on its own, and nothing runs twice. Option one would be right for a short task. Option two is better if the task needs much memory for a long time.

## LIST Common mistakes
- Only one thread for all tasks. Tasks are late. Set the pool size.
- Several instances without a lock. Everything happens several times. Lock or task table.
- @Async in the same class. Runs in the same thread. Other bean.
- void with @Async. Errors are not noticed. CompletableFuture or handler.
- Cron with five fields. The start fails. Seconds first.
- fixedRate with long tasks. Runs overlap or pile up. fixedDelay.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does @Async do? | Another thread, caller does not wait |
| Working | fixedRate or fixedDelay? | Start to start, or end to start |
| Advanced | Why does a task run late? | One thread, long other task |
| Architect | How does it run only once with three instances? | Lock, CronJob, task table |

## LIST Remember
- One thread for all tasks by default.
- Cron has six fields and a time zone.
- @Async works only through the proxy.
- An unlimited queue is a danger.
- What must not be lost belongs in the database.
- Watch whether the task has run.

# Questions

## THEORY MEDIUM
What is the difference between `fixedRate` and `fixedDelay`, and what happens if the method takes longer than the time set?
ANSWER: `fixedRate` measures from start to start, `fixedDelay` from the end to the next start. If a method with `fixedDelay` takes longer, the next run simply begins later, always with the pause in between. With `fixedRate` and the usual scheduler, the missed runs follow directly one after the other, without a pause but not at the same time. With virtual threads, each run has its own thread, and then several runs can overlap.
WHY: For work such as "release expired reservations", `fixedDelay` is nearly always right. If runs may overlap, two of them process the same rows.

## MULTIPLE_CHOICE HARD
A Spring Boot service has the default settings. Task A runs every minute and takes one second. Task B runs once per hour and takes ten minutes. What happens while B is running?
OPTIONS:
( ) A runs on time, as each task has its own thread
( ) B is interrupted each minute for one second
( ) The start fails, as the two tasks overlap
(*) A does not run until B has finished
ANSWER: The scheduler has a single thread by default. As long as B occupies it, A must wait, without a message in the log.
WHY: `spring.task.scheduling.pool.size` or virtual threads solve it. In a test with short tasks this is never noticed.

## CODE_OUTPUT HARD
`@EnableAsync` is set, and `Worker` is a bean. `main` calls `run()` from outside through the context. Which statements about the output are certain?
```java
@Service
class Worker {
    @Async public void a() { print("a"); }
    public void b() { print("b"); a(); }
    @Async public void c() { throw new IllegalStateException(); }
    void print(String s) { System.out.println(s + " " + Thread.currentThread().getName()); }
}

@Service
class Starter {
    private final Worker worker;
    Starter(Worker worker) { this.worker = worker; }
    public void run() {
        worker.b();
        worker.c();
        System.out.println("end");
    }
}
```
ANSWER: `b main`, `a main` and `end` appear in exactly this order. `a()` is called within the object and goes past the proxy, so it runs in the same thread, in spite of `@Async`. `c()` really runs in another thread; its exception does not reach `run()`, so "end" is printed. The error appears only in the log, at an uncertain time.
WHY: Both traps occur together here: `@Async` without effect, and an error without a caller. With a `CompletableFuture` as the return type, the caller could ask for the error.

## CODING MEDIUM
Write a method that asks three price services at the same time and returns the lowest price. If one fails or needs more than two seconds, it should be ignored.
ANSWER: Each call becomes a `CompletableFuture` on an executor of its own. `completeOnTimeout` limits the waiting time, and `exceptionally` turns an error into an empty result. Then all are collected.
WHY: Without an executor of your own, the calls run in the common ForkJoinPool, which has few threads and is shared by everything. The time limit only ends the waiting, not the call; the HTTP client needs its own limit as well.
EXAMPLE:
```java
interface PriceSource { BigDecimal price(long bike); }

@Service
class PriceComparison {
    private final List<PriceSource> sources;
    private final Executor executor;

    PriceComparison(List<PriceSource> sources, Executor executor) {
        this.sources = sources;
        this.executor = executor;
    }

    Optional<BigDecimal> lowest(long bike) {
        List<CompletableFuture<Optional<BigDecimal>>> calls = sources.stream()
                .map(source -> CompletableFuture
                        .supplyAsync(() -> Optional.of(source.price(bike)), executor)
                        .completeOnTimeout(Optional.empty(), 2, TimeUnit.SECONDS)
                        .exceptionally(error -> Optional.empty()))
                .toList();
        return calls.stream()
                .map(CompletableFuture::join)
                .flatMap(Optional::stream)
                .min(Comparator.naturalOrder());
    }
}
```

## SCENARIO HARD
Since the service has been running with three instances, customers get their monthly invoice three times. In addition, some invoices are missing entirely if a release takes place at the wrong moment. The invoices are created by `@Scheduled` and sent with `@Async`. How do you solve both?
ANSWER: Two causes. Each instance has its own timetable, so everything runs three times. And what waits in the queue of `@Async` exists only in memory and disappears with a restart.
- Immediately: run the task in one instance only, for example by a setting, and find out who received nothing.
- A table `invoice_job` with customer, month and status, with a unique index over customer and month. The scheduled method only creates the entries; the index makes the second and third attempt harmless.
- A second task takes a few open entries with `for update skip locked`, sends them and sets the status. All instances share the work.
- After an error, the number of attempts increases; after five, somebody looks at it.
- Sending may happen twice if the instance fails between sending and saving. So the number of the invoice goes to the mail provider as a key against duplicates.
- Alarm if, on the second day of the month, entries are still open.
WHY: A lock such as ShedLock would solve the first problem but not the second. The table solves both and also shows at any time what is still open.
