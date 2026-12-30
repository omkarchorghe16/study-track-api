# Topic: SQL and Databases

# Subtopic: Stored procedures and triggers

# Lesson

## TEXT Big picture
A database can do more than store: it can carry out programs. Functions and procedures run where the data is, and triggers start by themselves as soon as a row is changed. Some companies have put half of their business logic there, others forbid it completely. Both extremes have their reasons. Used properly, a trigger protects an audit log that no application can bypass, and a function saves ten round trips. Used wrongly, nobody can explain why a value changes. This lesson shows what the difference between function and procedure is, how triggers work and where their traps are, and which tasks are in good hands in the database.

## TEXT Level 1: Basics
Think of the door of a cold store. If somebody opens it, a lamp goes on and the time is noted. Nobody has to remember to do so, and nobody can forget it: this is a trigger.

A stored procedure is a recipe that hangs in the kitchen. You only call out "number 7", and everything is done there. This is quick, as nobody runs back and forth with each ingredient. But if there are recipes both in the kitchen and in the office, at some point nobody knows which applies.

## TABLE Key terms
| Term | Meaning | Example |
| Function | Returns a value, usable in SELECT | price_with_tax(100) |
| Procedure | Called with CALL, may commit | Clean-up in portions |
| Trigger | Runs at a change | Audit log |
| BEFORE | May change the row | Set updated_at |
| AFTER | Row is final | Write log |
| Row or statement | Per row or once | for each row |
| PL/pgSQL | Language of PostgreSQL | begin ... end |

## CODE First example
A function in SQL and one trigger that keeps the time of the last change.
```sql
create function gross_cents(net int, percent numeric default 18) returns int
language sql immutable as $$ select round(net * (100 + percent) / 100)::int $$;

select gross_cents(1000), gross_cents(1000, 5);          -- 1180 | 1050

alter table film add column updated_at timestamptz;
create function touch_updated_at() returns trigger language plpgsql as $$
begin
    new.updated_at := now();
    return new;                                          -- BEFORE: this row is stored
end $$;
create trigger film_touch before update on film for each row execute function touch_updated_at();

update film set minutes = 97 where id = 1;
select id, updated_at is not null as touched from film where id < 3 order by id;
-- 1 | t
-- 2 | f
```

## STEPS Level 2: Working knowledge
Function or procedure?
1. Function: calculates or changes something and returns a result. Runs in the transaction of the caller.
2. Procedure: called with call, can commit in between. For long clean-up work in portions.

Declare honestly how a function behaves:
3. immutable: same input, same result, no access to tables. Can be used in an index.
4. stable: only reads. Same result within a statement.
5. volatile: everything else, and the default.

Triggers:
6. BEFORE to complete or refuse the row itself.
7. AFTER to write to other tables.
8. With a condition, when (old.status is distinct from new.status), it only runs if necessary.
9. For many rows: for each statement with transition tables instead of once per row.

From Java:
10. Function: select f(?) as an ordinary query.
11. Procedure: CallableStatement or, in Spring, SimpleJdbcCall.
12. Definitions belong in migrations, with Flyway as repeatable ones.

## DIAGRAM What happens at an UPDATE
UPDATE statement -> BEFORE trigger : may change row
BEFORE trigger -> Constraints : checked
Constraints -> Row stored : new version
Row stored -> AFTER trigger : write log
AFTER trigger -> Commit : same transaction

## TEXT Level 3: Advanced
Triggers belong to the transaction. If one fails, the whole change fails. If the main change is undone, so is the log entry. A log that should also record failed attempts therefore cannot be written by a trigger.

Order: several triggers of the same kind run in alphabetical order of their names. Relying on this is fragile.

Triggers call each other. An update in a trigger on another table starts its triggers. Two that change each other's tables run in a circle until the stack is full.

Cost: a row trigger runs for each of the 100,000 rows of an import. Transition tables provide all changed rows as a table, and one INSERT ... SELECT writes them in one go.

Security: a function with security definer runs with the rights of its owner. This allows controlled access, but is dangerous without a fixed search_path, since somebody could smuggle in their own objects with the same name.

Functions hide costs. A harmless-looking one in WHERE is called for each row, and the planner does not know what it does. SQL functions of a simple form are inserted into the query, PL/pgSQL functions never are.

Dynamic SQL within functions is just as vulnerable to injection as in Java. Use execute with using for values and format with %I for names.

## CODE Production example
An audit log for any table that no program can bypass. It only records what has really changed.
```sql
create table audit_log (id bigint generated always as identity primary key, table_name text not null,
                        row_id text not null, action text not null, changes jsonb not null,
                        changed_by text not null, changed_at timestamptz not null default now());

create function write_audit() returns trigger language plpgsql as $$
declare
    before_row jsonb := case when tg_op <> 'INSERT' then to_jsonb(old) else '{}' end;
    after_row  jsonb := case when tg_op <> 'DELETE' then to_jsonb(new) else '{}' end;
    difference jsonb;
begin
    select jsonb_object_agg(key, jsonb_build_array(before_row -> key, after_row -> key)) into difference
    from jsonb_object_keys(before_row || after_row) as key
    where before_row -> key is distinct from after_row -> key;

    if difference is not null then
        insert into audit_log (table_name, row_id, action, changes, changed_by)
        values (tg_table_name, coalesce(after_row ->> 'id', before_row ->> 'id'), tg_op, difference,
                coalesce(nullif(current_setting('app.user_name', true), ''), session_user));
    end if;
    return null;                                      -- ignored for AFTER
end $$;
create trigger booking_audit after insert or update or delete on booking
    for each row execute function write_audit();

begin;
set local app.user_name = 'ada';                      -- set by the application per transaction
update booking set status = 'CANCELLED' where id = 100;
update booking set status = 'CANCELLED' where id = 100;   -- changes nothing: no entry
commit;

select row_id, action, changes, changed_by from audit_log;
-- 100 | UPDATE | {"status": ["PAID", "CANCELLED"]} | ada
```

## TABLE This or that
| Situation | Use | Reason |
| Rule for one row | Constraint | Declared, not programmed |
| Value from the same row | Generated column | No trigger |
| Audit log | Trigger | Cannot be bypassed |
| Business process | Java service | Testable, visible |
| Mass processing | SQL or procedure | Data stays there |

## TEXT Level 4: Architect
The question is not "logic in the database, yes or no" but "who must not be able to bypass it, and who has to change it?". What belongs to the data itself, such as rules, logs and derived values, is well placed there. Processes with emails, partner systems and changing rules belong in the application.

The database is the part that is the hardest to scale. Every calculation that takes place there uses the scarcest resource. On the other hand, moving a million rows to add them up is even more expensive.

If you use it, treat it as code: version control, review, tests with an actual database. Procedures that exist only in production are the most dangerous form of software.

## TEXT A design decision
A change log of all bookings is required by law. Option one: write it in the Java service. Option two: trigger. Option three: read the changes from the database log (change data capture).

Three applications and occasional scripts change the table, so option one would have gaps. Option three needs additional infrastructure and does not know who the user is. The team chooses option two, and the application passes on the user with set local.

## LIST Common mistakes
- Hidden process in triggers. Nobody understands it. Service.
- Row trigger with imports. Very slow. Statement and transition table.
- Function wrongly declared immutable. Wrong index. Be honest.
- Dynamic SQL joined together. Injection. using, %I.
- Definition only in production. Lost. Migration.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Function or procedure? | Value, CALL, commit |
| Working | BEFORE or AFTER? | Change row, write elsewhere |
| Advanced | Trigger with 100,000 rows? | Per statement, transition table |
| Architect | What belongs in the database? | Not to be bypassed, near the data |

## LIST Remember
- Constraint before trigger.
- Triggers belong to the transaction.
- Log yes, process no.
- Version control for procedures too.
- One statement instead of many rows.

# Questions

## CODE_OUTPUT HARD
What does the last query return?
```sql
create table stock (id int primary key, qty int);
create table history (msg text);
create function on_stock() returns trigger language plpgsql as $$
begin
    insert into history values (old.qty || '->' || new.qty);
    if new.qty < 0 then new.qty := 0; end if;
    return new;
end $$;
create trigger t before update on stock for each row execute function on_stock();

insert into stock values (1, 5), (2, 1);
update stock set qty = qty - 3;
begin;
update stock set qty = 99 where id = 1;
rollback;
select (select string_agg(msg, ' ' order by msg) from history), (select string_agg(qty::text, ' ' order by id) from stock);
```
ANSWER: `1->-2 5->2` and `2 0`. The trigger runs once per row and notes the value before its correction. For row 2, -2 becomes 0. The change to 99 is undone together with its entry in the history.
WHY: Two traps in one example: a log in a BEFORE trigger notes values that were never stored in this way, so logs belong in AFTER. And whatever a trigger writes disappears with the transaction.

## CODING HARD
An import inserts 100,000 payments at once. For each customer, a running total is to be kept in `customer_total`. Write a trigger that does not run once per row.
ANSWER: A statement trigger with a transition table: `referencing new table as added`. A single `insert ... select ... group by ... on conflict do update` processes everything.
WHY: A row trigger would carry out 100,000 updates, many of them on the same row, each with a new version. Updates and deletions need triggers of their own with `old table`. The common total row is a bottleneck with many simultaneous inserts for the same customer; sorting by `customer_id` avoids deadlocks.
EXAMPLE:
```sql
create table payment (id int primary key, customer_id int not null, cents int not null);
create table customer_total (customer_id int primary key, cents bigint not null);

create function add_to_total() returns trigger language plpgsql as $$
begin
    insert into customer_total (customer_id, cents)
    select customer_id, sum(cents) from added group by customer_id order by customer_id
    on conflict (customer_id) do update set cents = customer_total.cents + excluded.cents;
    return null;
end $$;
create trigger payment_total after insert on payment
    referencing new table as added
    for each statement execute function add_to_total();

insert into payment select n, n % 4, 10 from generate_series(1, 100000) n;
insert into payment values (100001, 0, 5);
select customer_id, cents from customer_total order by customer_id;
-- 0 | 250005
-- 1 | 250000
-- 2 | 250000
-- 3 | 250000
```

## SCENARIO HARD
You take over a system with 300 stored procedures and 80 triggers, not in version control and without tests. A small change to the price calculation takes weeks, since nobody knows the effects. How do you proceed?
ANSWER: First make it visible and safe, then move only what is worthwhile.
- Export all definitions (`pg_dump --schema-only` or `pg_get_functiondef`) and put them under version control. From then on, changes are only made via migrations.
- A nightly comparison between repository and production reports changes made by hand.
- Create a map: which trigger is attached to which table, who calls whom? `pg_stat_user_functions` (with `track_functions = all`) shows what is used at all. Delete unused ones after an observation period.
- For the price calculation: record inputs and results from production and turn them into tests (characterisation tests).
- Write the new calculation as a Java service, let both run in parallel, compare the results, then change over.
- Leave what works and rarely changes: audit log, clean-up jobs.
- No complete rewrite. Subject by subject, wherever changes are needed anyway.
WHY: The problem is less the place than the lack of tests, visibility and versions. With these three, some of the procedures can also stay where they are.

# Subtopic: Replication and partitioning

# Lesson

## TEXT Big picture
One server can fail, and at some point one table is too large. Replication and partitioning are the answers to two different questions. Replication keeps copies of the same data on several servers: if one fails, another takes over, and reading can be distributed. Partitioning divides one table into parts, so that queries only have to look into one of them and old data can be removed in milliseconds. If the parts lie on different servers, this is called sharding. Each of these steps solves a problem and creates new ones. This lesson shows how they work, what you notice of them in Java code, and in which order to use them.

## TEXT Level 1: Basics
Replication: the cinema makes copies of the programme and hangs them up at three entrances. More people can read at the same time, and if one is torn off, there are still two. But if the programme changes, it takes a moment until all copies are right.

Partitioning: the receipts are no longer in one box but in one per month. If you are looking for one from March, you only open one box. And after ten years, you throw away a whole box instead of sorting through receipts.

## TABLE Key terms
| Term | Meaning | Example |
| Primary | The server that writes | One per cluster |
| Replica | Copy, only reads | Reports |
| Lag | Delay of the copy | 200 ms |
| Failover | Replica becomes primary | After a failure |
| Range partition | By sections | One per month |
| Partition pruning | Only touches suitable parts | WHERE on the key |
| Sharding | Parts on several servers | By customer |

## CODE First example
A table by month. The query only touches one partition, which the plan shows.
```sql
create table ticket_event (
    id bigint generated always as identity, happened_at timestamptz not null, kind text not null,
    primary key (id, happened_at)                           -- must contain the partition key
) partition by range (happened_at);

create table ticket_event_2026_11 partition of ticket_event for values from ('2026-11-01') to ('2026-12-01');
create table ticket_event_2026_12 partition of ticket_event for values from ('2026-12-01') to ('2027-01-01');
insert into ticket_event (happened_at, kind) values ('2026-11-15', 'SOLD'), ('2026-12-24', 'SOLD'), ('2026-12-30', 'USED');

explain (costs off) select count(*) from ticket_event where happened_at >= '2026-12-10';
-- Aggregate
--   ->  Seq Scan on ticket_event_2026_12 ticket_event
--         Filter: (happened_at >= ...)

drop table ticket_event_2026_11;                            -- a whole month, immediately
select count(*) from ticket_event;
-- 2
```

## STEPS Level 2: Working knowledge
Replication, what you should know as a developer:
1. All writing goes to the primary, reading may go to replicas.
2. Replicas lag behind, usually by milliseconds, under load by seconds.
3. Read your own change from the primary, for example the page directly after saving.
4. In Spring: a routing DataSource that decides according to @Transactional(readOnly = true).
5. Replication is no backup: a wrong DELETE is copied immediately.

Partitioning, when it is worthwhile:
6. The table is very large, a rule of thumb is larger than the memory of the server.
7. Nearly all queries contain the partition key.
8. Old data is deleted or archived regularly.

Setting up:
9. By time: range. By a fixed list such as country: list. For even distribution: hash.
10. Create new partitions in advance with a job, for example with pg_partman.
11. A default partition catches forgotten ones. Monitor that it stays empty.

## DIAGRAM Write and read paths
Application -> Primary : writing
Application -> Replica : reports
Primary -> Replica : streams the log
Primary -> Partition December : new rows
Primary -> Partition November : old rows
Replica -> New primary : at failover

## TEXT Level 3: Advanced
Streaming replication transfers the write-ahead log and creates an exact copy of the whole cluster. Logical replication transfers changes per table, also between different main versions, which makes upgrades with little downtime possible. Structures are not transferred with it.

Asynchronous: the primary confirms without waiting. In the event of failure, the last transactions may be missing. Synchronous: it waits for a replica. If the only synchronous one fails, writing stops. So use at least two, of which one must confirm.

Failover is more difficult than it sounds. If the old primary is still alive and only cut off, there are two: split brain. Tools such as Patroni use a majority decision and switch off the old one safely.

Long queries on a replica get into conflict with cleaning up on the primary: the replica cancels them. hot_standby_feedback prevents this, but in return dead rows remain longer on the primary.

Partitioning has limits: unique only applies together with the partition key. So a globally unique order number is not guaranteed by the database in a table divided by time. Queries without the key search all parts and become slower than before. Several thousand partitions slow down planning.

Sharding divides by a key such as the customer. Queries and transactions within one customer remain simple, everything across them becomes expensive. Moving customers and uneven sizes are the constant work.

## CODE Production example
Routing in Java: read-only work goes to the replica, except shortly after the user has written something. So everybody sees their own changes.
```java
enum Target { PRIMARY, REPLICA }

/** Remembers per user when they last wrote something. In a cluster, kept in the session or a cookie. */
class ReadYourWrites {
    private final Duration stickToPrimary;
    private final Clock clock;
    private final Map<String, Instant> lastWrite = new ConcurrentHashMap<>();

    ReadYourWrites(Duration stickToPrimary, Clock clock) {
        this.stickToPrimary = stickToPrimary;
        this.clock = clock;
    }

    void wrote(String user) { lastWrite.put(user, clock.instant()); }

    Target choose(String user, boolean readOnly, Duration replicaLag) {
        if (!readOnly) return Target.PRIMARY;
        if (replicaLag.compareTo(stickToPrimary) > 0) return Target.PRIMARY;      // replica too far behind
        Instant written = lastWrite.get(user);
        if (written == null) return Target.REPLICA;
        if (clock.instant().isBefore(written.plus(stickToPrimary))) return Target.PRIMARY;
        lastWrite.remove(user, written);
        return Target.REPLICA;
    }
}
// In Spring, AbstractRoutingDataSource asks for the target in determineCurrentLookupKey().
```

## TABLE This or that
| Problem | Use | Reason |
| Server may fail | Replica with failover | Another takes over |
| Too much reading | Read replicas, cache | Distribute the load |
| Table huge, data by time | Partitioning | Pruning, quick deletion |
| Too much writing for one server | Sharding | Last step |
| Data deleted by mistake | Backup with log archive | Replica copies the error |

## TEXT Level 4: Architect
The order that has proven itself: good queries and indexes, a larger server, a cache, read replicas, partitioning, and only then sharding. Today a single large server has hundreds of cores and terabytes of memory, which is enough for almost everybody.

Two figures determine the setup: how much data may be lost (RPO), and how long may the failure last (RTO)? Minutes of loss permit asynchronous copies, zero requires synchronous ones. Practise failover regularly, since an untested one does not work when needed.

If you foresee sharding, include the later key, for example the customer number, in every table from the outset. This costs little and makes dividing possible at all.

## TEXT A design decision
A table with measurements grows by 50 million rows a day, and after 90 days they must be deleted. The nightly DELETE runs for 6 hours. Option one: delete in smaller portions. Option two: a partition per day. Option three: another database for time series.

Deleting in portions remains just as much work for cleaning up. The team chooses option two: detaching and dropping a partition takes milliseconds, and nearly all queries concern the last days anyway.

## LIST Common mistakes
- Replica as a backup. Wrong DELETE is copied. Real backup.
- Reading straight after writing from the replica. Change missing. Primary.
- Partitioning without the key in queries. Slower. Check queries first.
- Next partition missing. Inserts fail. Create in advance, alarm.
- Sharding too early. Complexity without need. Larger server.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Replication or partitioning? | Copies, parts |
| Working | What is pruning? | Key in the condition |
| Advanced | Synchronous or asynchronous? | Loss, waiting, two replicas |
| Architect | In which order do you scale? | Sharding last, RPO, RTO |

## LIST Remember
- Copies against failure, parts against size.
- Replicas lag behind.
- Read your own changes from the primary.
- The key must be in the query.
- A replica is no backup.

# Questions

## CODE_OUTPUT MEDIUM
Which rows are in which partition, and what does the last `insert` do?
```sql
create table sale (country text not null, cents int not null) partition by list (country);
create table sale_in partition of sale for values in ('IN');
create table sale_eu partition of sale for values in ('DE', 'FR');
insert into sale values ('IN', 1), ('DE', 2), ('FR', 3);
update sale set country = 'IN' where country = 'FR';

select tableoid::regclass as part, count(*), sum(cents) from sale group by 1 order by 1;
insert into sale values ('US', 4);
```
ANSWER: `sale_in | 2 | 4` and `sale_eu | 1 | 2`. The update moves the row from one partition to the other. The last insert fails: "no partition of relation "sale" found for row".
WHY: Moving is internally a deletion and an insertion. A default partition would accept the row with US, but it complicates adding a partition for US later, since its contents must first be checked. The order of the output follows the internal number of the tables, not the name.

## CODING MEDIUM
Write a PL/pgSQL function that creates the monthly partitions for a table `measurement` for the next `n` months if they do not exist yet, and returns how many were newly created.
ANSWER: Calculate the start of each month with `date_trunc`, check with `to_regclass` whether the table exists, and create it with `execute format(...)`. `%I` is for names, `%L` for values.
WHY: A daily job calls it with, for example, 3, so that a failure for some weeks does no harm. In addition, an alarm if the partition for next month is missing. `pg_partman` does the same including deleting old ones.
EXAMPLE:
```sql
create table measurement (at timestamptz not null, value int) partition by range (at);

create function ensure_partitions(months int, today date default current_date) returns int language plpgsql as $$
declare
    first_day date;
    part text;
    created int := 0;
begin
    for i in 0..months loop
        first_day := (date_trunc('month', today) + i * interval '1 month')::date;
        part := 'measurement_' || to_char(first_day, 'YYYY_MM');
        if to_regclass(part) is null then
            execute format('create table %I partition of measurement for values from (%L) to (%L)',
                           part, first_day, (first_day + interval '1 month')::date);
            created := created + 1;
        end if;
    end loop;
    return created;
end $$;

select ensure_partitions(3, date '2026-12-30');      -- 4
select ensure_partitions(3, date '2027-01-02');      -- 1
insert into measurement values ('2027-01-15 12:00+00', 7);
select tableoid::regclass as part from measurement;  -- measurement_2027_01
```

## SCENARIO HARD
After the introduction of a read replica, customers report: "I have changed my address, but the old one is still displayed." After reloading the page several times, it is right. The replica usually lags behind by less than a second. What are the possible solutions, and which do you recommend?
ANSWER: The change goes to the primary, the following page reads from the replica, which does not have it yet.
- Simplest: after saving, display the values just sent, or read this one page from the primary.
- General: read from the primary for some seconds after each write by a user, remembered in the session or a cookie. Affects only a few requests.
- More precise: after the commit, remember the position in the log (`pg_current_wal_lsn()`), and only read from the replica if `pg_last_wal_replay_lsn()` has reached it.
- Synchronous replication with `synchronous_commit = remote_apply` solves it completely but slows down each write.
- Monitor the lag, and do not use the replica if it exceeds a limit.
- Only move to the replica what may be old: lists, search, reports. Never decisions that lead to writing.
Recommendation: the second, combined with the limit for the lag.
WHY: This expectation is called "read your own writes". Users accept that others see their change a little later, but not that they themselves do not see it.
