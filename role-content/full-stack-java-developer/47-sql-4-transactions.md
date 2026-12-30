# Topic: SQL and Databases

# Subtopic: Transactions

# Lesson

## TEXT Big picture
At eight in the evening, tickets for a premiere go on sale. Two hundred people click at the same time, and there are 80 seats. In addition, a server restarts in the middle of it. At the end, exactly 80 tickets must be sold, each paid once, none twice. That this works is largely due to transactions: they bundle several changes into one step and keep simultaneous users apart. Most applications use them every day via an annotation, and most errors with them are only noticed under load. This group explains what the database guarantees, what it does not guarantee by default, and how locks work.

## TEXT Level 1: Basics
Think of exchanging money at a counter. You put down 100 euros, the person puts down rupees, and only when both are on the table does each take theirs. If something is wrong, each takes back their own. There is no state in which one has both.

With several counters, there must also be order: two cashiers must not promise the last note to two customers. One of them has to wait briefly or say no.

## TABLE Key terms
| Term | Meaning | Example |
| Transaction | Several statements as one step | begin ... commit |
| Commit | Make it valid | Visible to others |
| Rollback | Undo everything | After an error |
| Isolation | How much is seen of others | Read committed |
| Lock | Others have to wait | for update |
| MVCC | Several versions of a row | Reading does not block |
| Savepoint | Undo a part | savepoint a |

## CODE First example
Either both changes or none. The violated rule makes the whole transaction invalid.
```sql
create table wallet (owner text primary key, cents int not null check (cents >= 0));
insert into wallet values ('Ada', 1000), ('Ben', 200);

begin;
update wallet set cents = cents + 1500 where owner = 'Ben';
update wallet set cents = cents - 1500 where owner = 'Ada';   -- error: check violated
commit;                                                       -- PostgreSQL answers ROLLBACK

select owner, cents from wallet order by owner;
-- Ada | 1000
-- Ben |  200
```

## STEPS Level 2: Working knowledge
Rules for daily work:
1. What belongs together in the business belongs in one transaction. Nothing else.
2. As short as possible. No call to other systems, no waiting for users.
3. Put the condition into the change: update ... where free >= 2. Then check the number of changed rows.
4. If you read first and decide on that basis, you need a lock or a version.
5. Always access several rows in the same order. This prevents deadlocks.
6. Expect failure: deadlocks and serialization errors are normal. Repeat the whole transaction.

In Spring:
7. @Transactional on the service method, not on the controller.
8. Exceptions of the type RuntimeException lead to a rollback, checked ones do not by default.
9. Calls within the same class bypass the annotation.

In psql, and with every other client:
10. Without begin, each statement is a transaction of its own.

## DIAGRAM Life of a transaction
Begin -> Active : statements
Active -> Commit : all fine
Active -> Failed : an error
Failed -> Rollback : only way out
Commit -> Durable : in the log
Rollback -> No trace : for others

## TEXT Level 3: Advanced
PostgreSQL works with several versions of each row, MVCC for short. An UPDATE writes a new version, and the old one remains as long as somebody might still need it. So readers never block writers and the other way round. The price: dead versions must be cleared away, which autovacuum does. A transaction left open for hours prevents this for the whole database, and tables grow.

After an error, PostgreSQL refuses each further statement until the rollback. If you want to continue after an expected error, set a savepoint beforehand. Spring does this with the propagation NESTED. A better alternative is often insert ... on conflict, which does not cause an error at all.

Transactions only apply to one database. If a booking has to be stored and a message sent, there is a gap in between. The outbox pattern closes it: store the message as a row in the same transaction, and a separate process sends it.

Two-phase commit across several systems exists, but if the coordinator fails, locks remain. In most cases, steps with compensation are the better choice.

Sequences are not part of the transaction. After a rollback, numbers are missing. For invoices without gaps, a counter table with a lock is necessary, and this makes insertions queue up.

## CODE Production example
Outbox: the booking and the message about it are created together or not at all. The sender fetches messages without getting in the way of others.
```sql
create table outbox (id bigint generated always as identity primary key, topic text not null,
                     payload jsonb not null, created_at timestamptz not null default now(), sent_at timestamptz);

begin;
insert into booking values (200, 12, 1, 2, 'PAID');
insert into outbox (topic, payload) values ('booking-created', '{"bookingId": 200, "seats": 2}');
commit;

-- sender: takes up to 100 messages, several instances do not block each other
begin;
select id, topic from outbox where sent_at is null order by id limit 100 for update skip locked;
-- 1 | booking-created
-- ... send it, then:
update outbox set sent_at = now() where id = 1;
commit;

select count(*) as open from outbox where sent_at is null;
-- 0
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| What does the database guarantee? | ACID properties |
| What do I see of others' changes? | Isolation levels |
| Why is my query waiting? | Locking and deadlocks |
| How do I sell the last seat only once? | Locking and deadlocks |
| How does Spring control this? | Topic Spring, @Transactional |

## TEXT Level 4: Architect
The boundary of a transaction is a decision about the business: what must never be visible separately? This often coincides with an aggregate, such as an order with its lines. If you need one transaction for five aggregates, the division is probably wrong.

Across service boundaries, there is no common transaction. Processes then consist of steps, each of which can be undone. The states in between are visible and need names, such as "payment pending".

Repetition is part of the design. Every operation that changes something should be able to run twice without damage, usually by means of a unique number.

## TEXT A design decision
When booking, payment with an external provider takes 2 to 20 seconds. Option one: everything in one transaction. Option two: reserve the seat in a first transaction with an expiry time, then pay, then confirm in a second one. Option three: pay first, then look for a seat.

Option one holds connection and locks for 20 seconds. Option three needs refunds. The team chooses option two: reservations expire after 10 minutes, which a simple condition on the time takes into account.

## LIST Common mistakes
- HTTP call in a transaction. Connections run out. Two transactions.
- Read, calculate, write without protection. Lost change. Condition or lock.
- Transaction left open. Tables grow. Timeout for idle ones.
- Message sent before the commit. Reports what did not happen. Outbox.
- No repetition after a deadlock. Error for the user. Repeat it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a transaction? | All or nothing |
| Working | Where do you place the boundary? | Service, short |
| Advanced | What does MVCC cost? | Old versions, vacuum |
| Architect | Transaction across services? | Steps, compensation, outbox |

## LIST Remember
- What belongs together, and nothing else.
- Short and without external calls.
- The condition belongs in the change.
- Repetition is normal.
- Only one database.

# Subtopic: Transactions › ACID properties

# Lesson

## TEXT Big picture
ACID stands for four promises: atomicity, consistency, isolation and durability. Almost everybody can recite them, but few can say what happens if one is missing, and what the database does for it. This knowledge pays off: if you know how durability arises, you understand why a thousand single inserts take seconds and one with a thousand rows takes milliseconds. If you know what consistency means, you know which rules you have to state yourself. This lesson goes through the four with a concrete failure for each, shows the mechanisms behind them, and draws the line to systems that promise something else.

## TEXT Level 1: Basics
Think of a notary at the sale of a house. Atomicity: money and house change hands together or not at all. Consistency: the contract fulfils the law, otherwise the notary does not sign. Isolation: two buyers in two rooms do not interfere with each other, and nobody sees half a contract. Durability: what has been signed is in the archive, even if the office burns down tomorrow.

The notary cannot know, however, whether the price is fair. This remains your own task.

## TABLE Key terms
| Property | Promise | Mechanism in PostgreSQL |
| Atomicity | All or nothing | Row versions, transaction status |
| Consistency | Rules always apply | Constraints, triggers |
| Isolation | As if alone | Snapshots, locks |
| Durability | Confirmed stays | Write-ahead log |
| WAL | Log written first | fsync at commit |
| Checkpoint | Pages written to the tables | Every few minutes |

## CODE First example
Atomicity with a savepoint: one part fails, the rest is kept deliberately.
```sql
begin;
insert into customer values (4, 'Dan', 'Pune');
savepoint before_booking;
insert into booking values (100, 12, 4, 1, 'PAID');        -- error: id 100 exists
rollback to savepoint before_booking;
insert into booking values (201, 12, 4, 1, 'PAID');
commit;

select c.name, b.id from customer c join booking b on b.customer_id = c.id where c.id = 4;
-- Dan | 201
```

## STEPS Level 2: Working knowledge
What each letter means for your code:
1. Atomicity: put everything that belongs together between begin and commit. The database does the rest, even if the power fails.
2. Consistency: only rules that the database knows are enforced. So write constraints.
3. Isolation: not complete by default. Know your level.
4. Durability: applies from the moment when commit returns, and not before.

What happens with a commit:
5. The changes are in the log in memory.
6. The log is written to the disk, and the system waits until it is really there.
7. Only now does the client get its confirmation.
8. The tables themselves are written later, at a checkpoint.
9. After a crash, the log is replayed from the last checkpoint.

So a commit costs one disk access. For many rows: one transaction with many rows instead of one per row.

## DIAGRAM What happens at commit
UPDATE -> WAL in memory : log first
UPDATE -> Page in memory : changed
WAL in memory -> WAL on disk : commit, fsync
WAL on disk -> Confirmed : client told
Page in memory -> Table on disk : at checkpoint
WAL on disk -> Recovery : after a crash

## TEXT Level 3: Advanced
The C is different from the other three. The database guarantees that declared rules apply at the end of each transaction. Whether the state makes sense for the business is the responsibility of the application. In the CAP theorem, the C means something else: that all nodes show the same value.

Atomicity is simple in PostgreSQL: new versions of the rows carry the number of their transaction. A commit only notes that this number is valid. Therefore a rollback of ten million rows is immediate, but it leaves dead versions. In MySQL and Oracle, old values are in an undo area, and a large rollback takes a long time.

Durability can be adjusted. synchronous_commit = off confirms before the log is on the disk. In the event of a crash, the last fractions of a second are missing, but nothing is damaged. This is acceptable for click data and not for payments, and it can be set per transaction. Switching fsync off, on the other hand, risks the whole database.

Durable on one server is not durable when the server is lost. This is what synchronous replication is for: the commit waits for a second server.

Several simultaneous commits share one disk access, which is called group commit. This is why throughput rises with several connections.

BASE, the counterpart of many distributed stores, promises availability and that all copies agree at some point. Today, many NoSQL products also offer transactions, usually with restrictions.

## CODE Production example
Transferring with protection from repetition. The unique number makes a second execution harmless, so that the client may repeat it after a timeout.
```sql
create table account (id int primary key, cents bigint not null check (cents >= 0));
create table transfer (request_id uuid primary key, from_id int not null references account,
                       to_id int not null references account, cents bigint not null check (cents > 0));
insert into account values (1, 5000), (2, 0);

create function transfer_money(p_request uuid, p_from int, p_to int, p_cents bigint) returns text
language plpgsql as $$
begin
    insert into transfer values (p_request, p_from, p_to, p_cents) on conflict do nothing;
    if not found then return 'already done'; end if;

    perform 1 from account where id in (p_from, p_to) order by id for update;   -- same order for all
    update account set cents = cents - p_cents where id = p_from;               -- check prevents a minus
    update account set cents = cents + p_cents where id = p_to;
    return 'done';
end $$;

select transfer_money('00000000-0000-0000-0000-000000000001', 1, 2, 3000);   -- done
select transfer_money('00000000-0000-0000-0000-000000000001', 1, 2, 3000);   -- already done
select transfer_money('00000000-0000-0000-0000-000000000002', 1, 2, 3000);   -- error, nothing remains
select (select string_agg(cents::text, ', ' order by id) from account) as cents, (select count(*) from transfer) as transfers;
-- 2000, 3000 | 1
```

## TABLE This or that
| Situation | Use | Reason |
| Money, stocks, bookings | Full ACID | Errors are expensive |
| Click data, measurements | synchronous_commit off | Faster, small loss possible |
| Server must be allowed to fail | Synchronous replication | Second copy at commit |
| Importing millions of rows | One transaction, COPY | One disk access |
| Likes, view counters | Eventual consistency | Deviation does no harm |

## TEXT Level 4: Architect
Assign a requirement for loss to each kind of data: how many seconds of data may be lost, and how long may the system be down? Without these numbers, either everything is made expensive or the wrong things are cheap.

Ask cloud providers and managed databases precisely what "stored" means: on one disk, in one data centre, in three? The default settings differ, particularly with document databases and message brokers.

ACID ends at the edge of the database. As soon as a cache, a search index or a second service is involved, you have a distributed system with states in between. Plan them instead of discovering them.

## TEXT A design decision
An import of 2 million measurements takes 50 minutes, as each row is a transaction of its own. Option one: synchronous_commit off. Option two: portions of 10,000 rows. Option three: everything in one transaction with COPY.

If the import fails, it should be able to continue without beginning again. The team chooses option two, with COPY per portion and a note of the last portion completed. Instead of 2 million disk accesses, 200 are needed.

## LIST Common mistakes
- One commit per row. Slow. Portions.
- fsync off in production. Total loss possible. Leave it on.
- Rules only in the head. C is not enforced. Constraints.
- Repeating after a timeout. Booked twice. Unique number.
- Trusting in ACID with a cache. Outdated values. Plan the states.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Explain the four letters | One example each |
| Working | Why are single inserts slow? | fsync per commit |
| Advanced | How does durability arise? | WAL, checkpoint, recovery |
| Architect | Where does ACID end? | Edge of the database, loss budget |

## LIST Remember
- All or nothing.
- You state the rules yourself.
- Isolation is adjustable.
- The log comes first.
- One commit, one disk access.

# Questions

## THEORY MEDIUM
Give a concrete example for each of the four ACID properties of what would go wrong with a money transfer if exactly this property were missing.
ANSWER: Without atomicity: after a crash, the money has been taken from one account but not credited to the other. Without consistency: an account is overdrawn although the rule forbids it. Without isolation: two transfers read the same balance, and one overwrites the change of the other. Without durability: the customer sees "transferred", the server restarts, and the transfer is gone.
WHY: Explaining by failure shows more understanding than the definition. It also makes clear that consistency only applies to rules that have been declared to the database.

## THEORY HARD
What is a write-ahead log, and why is it quicker to write twice, into the log and later into the table?
ANSWER: Before a change to a table page is written to disk, its description must be in the log. With the commit, only the log needs to be written, and it is written sequentially at one place. The changed table pages are scattered. They stay in memory and are written together at the next checkpoint, even if they have been changed a hundred times in the meantime. After a crash, the log is replayed from the last checkpoint.
WHY: The log is also the basis for replication and for restoring to any point in time: both are nothing other than replaying it in another place.

## CODE_OUTPUT MEDIUM
What does the last query return (PostgreSQL)? The script is executed with a client that continues after errors.
```sql
create table t (id int primary key);
begin;
insert into t values (1);
insert into t values (1);
insert into t values (2);
commit;
insert into t values (3);
select string_agg(id::text, ',') from t;
```
ANSWER: `3`. The second insert fails, and with it the whole transaction. The insert of 2 is refused with "current transaction is aborted". `commit` ends it with a rollback. The insert of 3 is a transaction of its own.
WHY: Other databases behave differently: in MySQL and Oracle, only the failed statement would be undone, and 1 and 2 would be stored. Whoever catches a unique violation in Java and continues in the same transaction therefore fails with PostgreSQL.

## MULTIPLE_CHOICE HARD
`synchronous_commit` is set to `off` for a transaction. The server loses power shortly after `commit` has returned. What is the worst that can happen?
OPTIONS:
( ) The tables are damaged and must be restored from the backup
( ) Half of the transaction is there
( ) Nothing, as `commit` has returned
(*) The transaction is completely missing, but the database is in a consistent state
ANSWER: The confirmation came before the log was on the disk. When starting, only what is in the log is replayed, and this is always complete transactions.
WHY: This gives up some durability but not atomicity. The setting `fsync = off`, on the other hand, can damage tables, as the order of writing is no longer ensured.

## MULTIPLE_CHOICE MEDIUM
Which statement about sequences (`identity`, `serial`) and transactions is correct?
OPTIONS:
(*) After a rollback, the numbers used are missing, so gaps arise
( ) With a rollback, the sequence is set back
( ) Sequences lock the table until the commit
( ) Numbers are assigned in the order of the commits
ANSWER: Assigning numbers takes place outside the transaction, so that nobody has to wait for another.
WHY: The last option is a frequent trap: a transaction with number 5 may be committed after the one with 6. Whoever reads "everything since number 5" may miss rows. Invoice numbers without gaps need a counter row with a lock.

## CODING HARD
Write a Java method with plain JDBC that carries out work in a transaction: commit on success, rollback for every exception, and the connection is returned in its original state. If the rollback fails, the original error must not be lost.
ANSWER: Switch off auto-commit, carry out the work, commit. In the `catch`, roll back and attach further errors with `addSuppressed`. In the `finally`, restore auto-commit.
WHY: If auto-commit is not restored, the next user of the pooled connection works in a transaction unawares (HikariCP resets it, but one should not rely on it). `Throwable` is caught so that an `Error` does not leave an open transaction either. This is basically what `TransactionTemplate` does.
EXAMPLE:
```java
import java.sql.*;
import javax.sql.DataSource;

class Tx {
    @FunctionalInterface
    interface Work<T> { T run(Connection connection) throws SQLException; }

    static <T> T inTransaction(DataSource dataSource, Work<T> work) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (Throwable failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        }
    }
}
```

## SCENARIO HARD
After a power failure, 40 orders are missing for which customers have received a confirmation email. The database is PostgreSQL on a virtual machine. How is this possible, and what do you examine?
ANSWER: Either the commit was confirmed before the data was safe, or the email was sent before the commit.
- Check the settings: `show synchronous_commit`, `show fsync`. "Tuning tips" from the internet sometimes switch both off.
- Check the storage: does the disk or the virtualisation report writing as completed although the data is only in a volatile cache? `pg_test_fsync` shows implausibly high values then.
- Check the code: is the email sent within the transaction? Then it is sent although the commit does not take place. It must be sent after the commit, preferably via an outbox.
- Was there a failover to a replica? With asynchronous replication, the last transactions are missing.
- Recover the 40 orders from the emails and the payment provider.
- Decide on how much loss is acceptable. If none: synchronous replication to a second location.
WHY: Durability is a chain of database, operating system, storage and replication. The weakest link counts. A test that pulls the plug is the only real proof.

# Subtopic: Transactions › Isolation levels

# Lesson

## TEXT Big picture
Complete isolation would mean that simultaneous transactions behave as if they ran one after the other. This costs speed, so databases offer levels. The default level of most of them is not the strictest: with read committed, two reads in the same transaction can return different values, and a change can get lost. This leads to errors that never occur in tests and appear once a week in production. This lesson shows the anomalies with real sequences in two sessions, what each level prevents in PostgreSQL, and how to choose the right means for a particular task without slowing everything down.

## TEXT Level 1: Basics
Two people look at the same seating plan. Read committed: each time you look, you see the present state. If somebody has booked in between, the plan is suddenly different.

Repeatable read: at the beginning you take a photo and only look at the photo. It stays the same, but may be out of date.

Serializable: also a photo, but at the end somebody checks whether what you decided would also have been possible if you had been alone. If not, you have to start again.

## TABLE Key terms
| Term | Meaning | Example |
| Dirty read | Seeing what is not committed | Impossible in PostgreSQL |
| Non-repeatable read | Same row, different value | Price changed |
| Phantom | New rows match | One more booking |
| Lost update | Overwrites another change | Counter |
| Write skew | Each alone right, together wrong | Nobody on duty |
| Snapshot | View of a point in time | Photo |

## CODE First example
Two sessions, A and B. With read committed, A sees the change in the middle of its transaction. With repeatable read, it does not.
```sql
/* A */ begin;
/* A */ select price_cents from showing where id = 10;                      -- 800
/* B */ update showing set price_cents = 900 where id = 10;
/* A */ select price_cents from showing where id = 10;                      -- 900: non-repeatable read
/* A */ commit;

/* A */ begin isolation level repeatable read;
/* A */ select price_cents from showing where id = 10;                      -- 900
/* B */ update showing set price_cents = 1000 where id = 10;
/* A */ select price_cents from showing where id = 10;                      -- 900: still the snapshot
/* A */ commit;
```

## STEPS Level 2: Working knowledge
What the levels do in PostgreSQL:
1. Read uncommitted: behaves like read committed.
2. Read committed: each statement sees a new snapshot. The default.
3. Repeatable read: one snapshot for the whole transaction. Whoever wants to change a row that has been changed since gets an error.
4. Serializable: like repeatable read, plus a check for dangerous dependencies.

Which one for what?
5. Single changes with a condition: read committed is enough.
6. A report with several queries whose figures must match: repeatable read, read only.
7. Read, decide, write: lock with for update, check a version, or serializable.
8. Rules across several rows, such as "at least one on duty": serializable, or lock a common row.

For the two upper levels, the following applies: be prepared for error 40001 and repeat the whole transaction, including the reads.

In Spring: @Transactional(isolation = Isolation.SERIALIZABLE), with a repetition around it and not within it.

## DIAGRAM Which level do I need
Task -> One statement : simple change
Task -> Several reads : must match
Task -> Read then write : decision
One statement -> Read committed : enough
Several reads -> Repeatable read : one snapshot
Read then write -> Lock or serializable : protect it

## TEXT Level 3: Advanced
The standard defines levels by which anomalies they exclude, not by how. Products therefore differ with the same name. Repeatable read in PostgreSQL also prevents phantoms and reports lost updates as an error. In MySQL, the same level permits lost updates if you read first and then write. Oracle calls its snapshot level serializable, although write skew is possible there.

Read committed has a subtlety: if an UPDATE meets a locked row, it waits and then checks the condition again on the new version. So an update with a condition is safe. A subquery in the same statement, however, still sees the old snapshot, which can produce surprising mixtures.

Write skew cannot be recognised by changes to the same row, since each transaction changes a different one. Two doctors both read "two on duty" and both sign off. Only serializable notices this.

Serializable in PostgreSQL does not block but observes who has read what. If a dangerous pattern arises, one transaction is cancelled. It can also hit innocent ones, especially if indexes are missing and whole tables are read. All transactions involved must run at this level, otherwise the guarantee does not apply.

A long transaction with a snapshot holds back clearing up in the entire database. For long reports, a replica is more suitable.

## CODE Production example
Write skew: at least one person must be on duty. With repeatable read, both transactions succeed and the rule is broken. With serializable, one of them fails.
```sql
create table duty (name text primary key, on_duty boolean not null);
insert into duty values ('Mia', true), ('Noah', true);

/* A */ begin isolation level serializable;
/* B */ begin isolation level serializable;
/* A */ select count(*) from duty where on_duty;                    -- 2, so one may leave
/* B */ select count(*) from duty where on_duty;                    -- 2
/* A */ update duty set on_duty = false where name = 'Mia';
/* B */ update duty set on_duty = false where name = 'Noah';
/* A */ commit;
/* B */ commit;                                                     -- error 40001: could not serialize access
/* B */ select count(*) from duty where on_duty;                    -- 1: the rule still applies
```

## TABLE This or that
| Situation | Use | Reason |
| Reduce a counter or stock | UPDATE with a condition | One statement is enough |
| Edit a form for minutes | Version column | No transaction stays open |
| Report from several queries | Repeatable read, read only | Same snapshot |
| Rule across several rows | Serializable or a common lock | Write skew |
| Unique | Unique constraint | Safest and fastest |

## TEXT Level 4: Architect
Do not raise the level for the whole application because of one place. Look for the places where decisions are made on the basis of what has been read, and protect them individually. There are usually fewer than ten.

Alternatively, serializable for everything is an honest option for applications with moderate load: the code becomes simple, and the only duty is to repeat. It must be tested under load, as the number of cancellations increases with contention.

With replicas, isolation has a further dimension: a read from a replica may show an older state than one from the primary server just before. Decide which pages may do so.

## TEXT A design decision
A customer may have at most three open reservations. Under load, there are some with four. Option one: serializable. Option two: lock the customer row with for update before counting. Option three: a unique constraint on customer and slot number 1 to 3.

All three work. The team chooses option two: only transactions of the same customer wait for each other, and nothing has to be repeated. Everyone who creates reservations must go through this method, which a test ensures.

## LIST Common mistakes
- Trusting the default level. Lost updates. Know the anomalies.
- Repeating only the last statement. Old values. The whole transaction.
- Serializable only in one place. No guarantee. All involved.
- Repetition within the transaction. Already failed. Outside.
- Long report on the primary server. Tables grow. Replica.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the default? | Read committed |
| Working | What is a lost update? | Example, three solutions |
| Advanced | Explain write skew | Different rows, serializable |
| Architect | Serializable for everything? | Repetition, contention |

## LIST Remember
- Read committed: new snapshot per statement.
- Repeatable read: one for all.
- Serializable: check at the end.
- Repeat the whole transaction.
- A constraint is better than any level.

# Questions

## CODE_OUTPUT HARD
Two sessions work with read committed. `counter` contains one row with `n = 10`. What does it contain at the end?
```sql
/* A */ begin;
/* B */ begin;
/* A */ select n from counter;                -- the application remembers 10
/* B */ select n from counter;                -- the application remembers 10
/* A */ update counter set n = 11;
/* A */ commit;
/* B */ update counter set n = 11;
/* B */ commit;
```
ANSWER: `11`, although two people have increased it. The change by A has been lost, because B writes a value that it calculated from an old state.
WHY: `update counter set n = n + 1` is right in both sessions and gives 12: B waits for A if necessary and then calculates with the new value. With `repeatable read`, the update of B would fail with "could not serialize access due to concurrent update", so the error would at least be noticed.

## THEORY HARD
Explain write skew with an example, and why neither `repeatable read` nor a version column on the changed rows prevents it.
ANSWER: Two transactions read the same set of rows, each makes a decision on this basis and changes a different row. Example: two accounts of a customer may together not fall below zero. Each transaction checks the total and withdraws from a different account. Alone, each is right, together the total is negative. Repeatable read only recognises conflicts if the same row is changed. The same applies to a version column.
WHY: Solutions: `serializable`; lock a common row beforehand, for example that of the customer; read all rows with `for update`; or change the model so that there is one row that both must change.

## MULTIPLE_CHOICE MEDIUM
In PostgreSQL, a transaction at the level `repeatable read` tries to change a row that another one has changed and committed since the beginning. What happens?
OPTIONS:
( ) It overwrites the change
( ) It waits until the other session has been closed
(*) It fails with the error 40001 and must be repeated from the beginning
( ) It changes the old version, and both versions are visible
ANSWER: The snapshot no longer matches the present state. PostgreSQL refuses to decide on an outdated basis.
WHY: MySQL (InnoDB) would carry out the change here. Whoever moves an application from one to the other therefore gets either new errors or quiet losses. "Repeatable read" is only a name; what counts is the behaviour of the product.

## CODING MEDIUM
Write a Java method that repeats an operation if the database reports a serialization error (`40001`) or a deadlock (`40P01`): at most `maxAttempts` times, with an increasing, random waiting time. Other errors are passed on at once.
ANSWER: A loop that evaluates `SQLException.getSQLState()`. The operation must contain the complete transaction, including the reads.
WHY: The random waiting time prevents the same two transactions from colliding again straight away. In Spring, these errors appear as `PessimisticLockingFailureException` or its subclasses, and `@Retryable` from Spring Framework 7 can do this. The repetition must be outside `@Transactional`.
EXAMPLE:
```java
import java.sql.SQLException;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

class TransactionRetry {
    private static final Set<String> REPEATABLE = Set.of("40001", "40P01");

    @FunctionalInterface
    interface Transaction<T> { T run() throws SQLException; }

    static <T> T run(int maxAttempts, Transaction<T> transaction) throws SQLException, InterruptedException {
        for (int attempt = 1; ; attempt++) {
            try {
                return transaction.run();
            } catch (SQLException e) {
                if (!REPEATABLE.contains(e.getSQLState()) || attempt >= maxAttempts) throw e;
                long most = Math.min(1_000, 20L << Math.min(attempt, 10));
                Thread.sleep(ThreadLocalRandom.current().nextLong(1, most + 1));
            }
        }
    }
}
```

## CODING HARD
A customer may have at most three open reservations. Write a single PostgreSQL function that creates a reservation, returns `true` or `false`, and is also right with simultaneous calls at the level read committed.
ANSWER: Lock the row of the customer first with `for update`. So calls for the same customer run one after the other. Only after that, count and insert.
WHY: Without the lock, two calls would both count 2 and both insert. A `for update` on the reservations would not help, as it does not lock rows that do not exist yet. The count is a new statement and so sees everything that has been committed up to the lock.
EXAMPLE:
```sql
create table reservation (id bigint generated always as identity primary key,
                          customer_id int not null references customer, is_open boolean not null default true);

create function reserve(p_customer int) returns boolean language plpgsql as $$
declare
    open_count int;
begin
    perform 1 from customer where id = p_customer for update;
    if not found then raise exception 'customer % does not exist', p_customer; end if;

    select count(*) into open_count from reservation where customer_id = p_customer and is_open;
    if open_count >= 3 then return false; end if;

    insert into reservation (customer_id) values (p_customer);
    return true;
end $$;

select reserve(1), reserve(1), reserve(1);
select reserve(1), reserve(2);
```

## SCENARIO MEDIUM
A monthly report consists of four queries: number of bookings, revenue, revenue per film, revenue per city. Customers complain that the totals do not match each other. The queries themselves are right. Why does this happen, and what do you do?
ANSWER: With read committed, each query sees the state at its own beginning. If bookings are added between the first and the fourth, the figures come from different points in time.
- Run all four in one transaction with `repeatable read` and `read only`. In Spring: `@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)`.
- Print the point in time on the report.
- Alternatively only evaluate completed periods, that is up to yesterday, and make sure that they are not changed afterwards.
- Run long reports on a replica, so that they do not hold back clearing up.
- Or calculate everything in one query with `grouping sets`: one statement always sees one snapshot.
WHY: `@Transactional` alone does not help, as many people think: it only bundles the queries but does not change the level. A read only transaction with a snapshot does not cause any locks and never fails with a serialization error at this level.

# Subtopic: Transactions › Locking and deadlocks

# Lesson

## TEXT Big picture
Suddenly nothing works: requests queue up, the pool is empty, and the database has hardly any load. Nearly always, all are waiting for one single lock. Locks are necessary so that two changes to the same row do not mix. They become a problem if they are held for too long, if everybody needs the same one, or if two transactions wait for each other. This lesson shows which locks arise by themselves, how to set them deliberately, how to find out who blocks whom, and how to prevent deadlocks by means of a simple rule. It also shows how to build a queue without getting in each other's way.

## TEXT Level 1: Basics
Think of a changing room. Whoever is inside locks the door, and the next one waits. This is right. It becomes annoying if somebody inside is telephoning for half an hour.

A deadlock: Ada has the pen and needs the paper. Ben has the paper and needs the pen. Both wait politely for ever. If there is a rule that everybody takes the pen first, this cannot happen.

## TABLE Key terms
| Term | Meaning | Example |
| Row lock | One row, until commit | UPDATE, for update |
| Table lock | Whole table | alter table |
| Pessimistic | Lock first, then work | for update |
| Optimistic | Check when writing | Version column |
| Deadlock | Waiting in a circle | A for B, B for A |
| skip locked | Pass over locked rows | Queue |
| Advisory lock | Lock with your own number | One job only |

## CODE First example
B waits until A is finished, then checks its condition again on the new state.
```sql
create table seat_stock (showing_id int primary key, free int not null);
insert into seat_stock values (12, 2);

/* A */ begin;
/* A */ update seat_stock set free = free - 2 where showing_id = 12 and free >= 2;   -- UPDATE 1
/* B */ update seat_stock set free = free - 2 where showing_id = 12 and free >= 2;   -- waits
/* A */ commit;
-- now B continues with: UPDATE 0
/* B */ select free from seat_stock;                                                  -- 0
```

## STEPS Level 2: Working knowledge
What locks what:
1. A SELECT neither locks rows nor waits for them.
2. UPDATE and DELETE lock their rows until the end of the transaction.
3. select ... for update locks rows that you want to change later.
4. for update nowait gives an error at once instead of waiting, skip locked passes over them.
5. alter table usually locks the whole table, even for reading.

Choosing between the two strategies:
6. Conflicts are rare, or people edit forms: optimistic, with a version.
7. Conflicts are frequent, short work: pessimistic, with for update.
8. Better than both, if possible: one UPDATE with a condition.

Avoiding deadlocks:
9. Lock several rows always in the same order, usually by id.
10. Keep transactions short.
11. Repeat after error 40P01.

Set limits: lock_timeout for waiting, statement_timeout for running, idle_in_transaction_session_timeout for forgotten ones.

## DIAGRAM How a deadlock arises
Session A -> Row 1 : holds
Session B -> Row 2 : holds
Session A -> Row 2 : waits for
Session B -> Row 1 : waits for
Row 1 -> Sort by id : remedy
Row 2 -> Sort by id : remedy

## TEXT Level 3: Advanced
A deadlock is recognised after a second (deadlock_timeout). The database then ends one of the transactions, and the other continues. The log contains both statements, but not the earlier ones that hold the locks. These have to be found in the code.

Foreign keys also lock: inserting a booking sets a weak lock on the customer so that it cannot be deleted. It is compatible with normal updates of the customer, but not with changes to its key or with for update. If you only want to change other columns, for no key update is the gentler form.

Queues also arise from waiting commands. If alter table waits behind a long query, all later queries wait behind the alter table. A ten-second report and a harmless change to a column together stop the whole application. With lock_timeout, the change gives up in time.

Advisory locks belong to a number of your choice and not to a row. They suit "only one instance runs this job". The variant with xact is released automatically at the end of the transaction. With connection pools in transaction mode, only this variant is safe.

Who blocks whom is shown by pg_blocking_pids together with pg_stat_activity. A session with the state idle in transaction is suspicious: it holds locks and does nothing.

A row that everybody changes is a hot spot. Remedies: several counter rows that are added up when reading, or collecting changes and writing them together.

## CODE Production example
A queue of tasks in the database: two workers each receive a different task without waiting. If a worker crashes, its lock is released, and the task is free again.
```sql
create table job (id int primary key, payload text not null, done_at timestamptz);
insert into job values (1, 'mail to Ada'), (2, 'mail to Ben'), (3, 'mail to Cleo');

/* A */ begin;
/* A */ select id, payload from job where done_at is null order by id limit 1 for update skip locked;   -- 1 | mail to Ada
/* B */ begin;
/* B */ select id, payload from job where done_at is null order by id limit 1 for update skip locked;   -- 2 | mail to Ben
/* B */ update job set done_at = now() where id = 2;
/* B */ commit;
/* A */ rollback;
/* B */ select id, payload from job where done_at is null order by id limit 1 for update skip locked;   -- 1 | mail to Ada
```

## TABLE This or that
| Situation | Use | Reason |
| Reduce stock | UPDATE with a condition | Shortest lock |
| User edits a form | Version column | No lock for minutes |
| Read, calculate, write | for update | Nobody in between |
| Workers fetch tasks | skip locked | No waiting |
| Job only once at a time | Advisory lock | No row necessary |

## TEXT Level 4: Architect
Locks limit throughput: if each transaction locks the same row for 20 milliseconds, at most 50 per second are possible, however many servers you add. Such places must be found in the design: counters, "last number", totals per company.

Order must be agreed across the whole application, for example first the order, then the lines, then the stock, each by id. This belongs in the documentation, since the deadlock arises between two parts written by different people.

Make waiting visible: a metric for sessions waiting for locks, and log_lock_waits in the log. Otherwise, you only see that "everything is slow".

## TEXT A design decision
When the premiere goes on sale, 5,000 people want to choose seats. Option one: lock the seat with for update while the user decides. Option two: a reservation with an expiry time as a row of its own with a unique constraint on showing and seat. Option three: a queue in front of it.

Option one keeps transactions open for minutes. The team chooses option two: whoever inserts first has the seat, and the others receive an error immediately. If load remains too high, a waiting room is added.

## LIST Common mistakes
- Different order. Deadlocks. Sort by id.
- Lock held during an HTTP call. All wait. Call outside.
- alter table without lock_timeout. Everything stops. Set it.
- for update without an index. Reads everything, slow. Index.
- Deadlock treated as a breakdown. Error for the user. Repeat it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a deadlock? | Circle, one is ended |
| Working | Optimistic or pessimistic? | Frequency, duration |
| Advanced | How do you find the blocker? | pg_blocking_pids, idle in transaction |
| Architect | How do you deal with a hot spot? | Divide, collect, other design |

## LIST Remember
- Locks last until the commit.
- Same order everywhere.
- Readers do not wait.
- skip locked for queues.
- Always set time limits.

# Questions

## CODE_OUTPUT HARD
What happens in this sequence, and what are the balances at the end? Both begin with 100.
```sql
/* A */ begin;
/* B */ begin;
/* A */ update account set cents = cents - 10 where id = 1;
/* B */ update account set cents = cents - 20 where id = 2;
/* A */ update account set cents = cents + 10 where id = 2;
/* B */ update account set cents = cents + 20 where id = 1;
/* A */ commit;
/* B */ commit;
```
ANSWER: A deadlock. A waits for row 2, B waits for row 1. After about a second, PostgreSQL ends one of the two with error `40P01`. The other continues. If B is ended: 90 and 110. If A is ended: 120 and 80.
WHY: In any case, one transfer was carried out completely and the other not at all; the total remains 200. The application must repeat the cancelled one. If both always lock the smaller id first, the deadlock cannot arise: one simply waits for the other.

## MULTIPLE_CHOICE MEDIUM
Several instances of a service fetch tasks from a table. Without `skip locked`, with only `for update limit 1`: what happens?
OPTIONS:
( ) Each instance receives a different task
( ) Two instances carry out the same task
(*) All instances wait for the same first row, so that effectively only one works
( ) The database reports a deadlock
ANSWER: All find the same first open task. One locks it, the others wait for its commit and then look at what is left of the condition.
WHY: The result would be right, but the parallelism is lost. After waiting, the row no longer fulfils the condition, and with `limit 1` a worker may even receive nothing although there are more tasks. `skip locked` solves both.

## CODING MEDIUM
Implement optimistic locking in plain SQL for editing a film: the page loads the film, and somebody edits it for five minutes. Changes by others must not be overwritten.
ANSWER: A column `version`. The page remembers it. The UPDATE contains it in the condition and increases it. If 0 rows are changed, somebody was quicker.
WHY: No lock is held while the user is thinking. The application must evaluate the number of changed rows; if it does not, the user believes that their change was saved. JPA does precisely this with `@Version` and throws an `OptimisticLockException`. In HTTP, the version corresponds to `ETag` and `If-Match`.
EXAMPLE:
```sql
alter table film add column version int not null default 0;

select title, version from film where id = 1;                                               -- Up, 0

update film set title = 'Up (2009)', version = version + 1 where id = 1 and version = 0;    -- UPDATE 1
update film set title = 'UP!',       version = version + 1 where id = 1 and version = 0;    -- UPDATE 0: conflict

select title, version from film where id = 1;                                               -- Up (2009), 1
```

## CODING HARD
Write a query for PostgreSQL that shows for each waiting session: its process number, how long it has been waiting, its statement, and the number, state and statement of each session that blocks it.
ANSWER: `pg_blocking_pids(pid)` returns an array of the blocking processes. `unnest` turns it into rows, which are connected with `pg_stat_activity` again.
WHY: The last statement of the blocker is often harmless or already finished: with `idle in transaction`, an earlier one in the same transaction holds the lock. `pg_terminate_backend(pid)` ends a session in an emergency; `pg_cancel_backend` only cancels the running statement and does not help here.
EXAMPLE:
```sql
select w.pid                              as waiting_pid,
       now() - w.state_change             as waiting_for,
       left(w.query, 80)                  as waiting_query,
       b.pid                              as blocking_pid,
       b.state                            as blocking_state,
       now() - b.xact_start               as blocking_transaction_age,
       left(b.query, 80)                  as blocking_last_query
from pg_stat_activity w
cross join lateral unnest(pg_blocking_pids(w.pid)) as blocker(pid)
join pg_stat_activity b on b.pid = blocker.pid
where w.wait_event_type = 'Lock'
order by waiting_for desc;
```

## SCENARIO HARD
During a deployment, a migration runs `alter table booking add column note text`. This normally takes milliseconds. This time, the whole application stops for 8 minutes. Explain why, and how you prevent it.
ANSWER: The command needs an exclusive lock on the table, even if only for a moment. A long query, for example a report, was already reading the table, so the command had to wait. All new queries on `booking` queued up behind it, even simple reads.
- Immediately: end the report or cancel the migration. The queue then dissolves.
- In every migration: `set lock_timeout = '3s'`. If it does not get the lock, it fails and is repeated later, without a queue.
- Repeat automatically with a pause, several times.
- Move long queries to a replica and set a `statement_timeout`.
- Look for sessions with `idle in transaction` before the migration, as they block in the same way.
- Consider which changes also take a long time: a new column with a changing default or a change of type rewrites the table.
WHY: The duration of the command itself says nothing. What counts is how long it waits and who waits behind it. This connection explains a large part of all "database is hanging" incidents.
