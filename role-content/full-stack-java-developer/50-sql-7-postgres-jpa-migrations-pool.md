# Topic: SQL and Databases

# Subtopic: PostgreSQL specifics

# Lesson

## TEXT Big picture
Many teams use PostgreSQL as if it were any database, and then install a search engine, a document store and a queue beside it. Yet much of this is already built in: jsonb with indexes, full text search, arrays, ranges, notifications, and hundreds of extensions. At the same time, it has peculiarities that you must know in operation: each change leaves behind an old version of the row, each connection is a process, and a forgotten open transaction can slow down the whole system. This lesson shows what PostgreSQL can do that others cannot, and what it requires in return.

## TEXT Level 1: Basics
Think of a pocket knife. Most people only use the blade. Those who have looked at the other tools leave the screwdriver and the scissors at home more often.

The knife also has to be cared for: PostgreSQL crosses out old entries instead of erasing them, and somebody has to clear up the crossed-out ones. A caretaker called autovacuum does so by itself, as long as nobody stands in the way.

## TABLE Key terms
| Term | Meaning | Example |
| jsonb | Binary, searchable JSON | doc @> '{"a": 1}' |
| Dead tuple | Old version of a row | After UPDATE |
| VACUUM | Releases dead versions | Autovacuum |
| Extension | Additional functions | pg_trgm, PostGIS |
| Schema | Namespace for tables | public |
| psql | Command line client | \d booking |
| Range type | From to as one value | tsrange |

## CODE First example
Three features that save a detour through Java: RETURNING, arrays and jsonb.
```sql
update showing set price_cents = price_cents + 100
where hall = 1 returning id, price_cents;
-- 10 | 900, 12 | 1300 and 13 | 900

create table film_info (film_id int primary key references film, tags text[] not null, extra jsonb not null);
insert into film_info values (1, '{family,animation}', '{"age": 0, "country": {"code": "US"}}'),
                             (3, '{horror,space}', '{"age": 16}');

select film_id from film_info where tags @> array['space'];                      -- 3
select film_id, extra -> 'country' ->> 'code' as country from film_info where (extra ->> 'age')::int < 12;
-- 1 | US
```

## STEPS Level 2: Working knowledge
Useful in daily work:
1. In psql: \dt shows tables, \d name shows columns, indexes and constraints, \x displays long rows vertically, \timing the duration.
2. Time: always timestamptz. It stores the moment and displays it in the time zone of the session.
3. Text: text without a length. varchar(n) is not faster.
4. Keys: generated always as identity instead of serial.
5. Insert or update: on conflict do update.
6. Large imports: COPY instead of INSERT. In Java, via CopyManager.

jsonb:
7. -> returns JSON, ->> returns text.
8. @> asks whether something is contained and uses a GIN index.
9. Fields that you always need belong in real columns.

Operation:
10. Set idle_in_transaction_session_timeout.
11. Look at pg_stat_activity to see what is running.
12. Check pg_stat_user_tables: when did autovacuum last run, and how many dead rows are there?

## DIAGRAM Life of a row version
UPDATE -> New version : written
UPDATE -> Old version : stays
Old version -> Open transactions : may need it
Old version -> Autovacuum : nobody needs it
Autovacuum -> Free space : reused

## TEXT Level 3: Advanced
Vacuum releases space within the table but as a rule does not return it to the operating system. A table that was once inflated remains large. VACUUM FULL rewrites it but locks it completely; pg_repack does the same in operation. With very large tables, autovacuum should start earlier: autovacuum_vacuum_scale_factor of 0.2 means that 20 percent must be dead first, which is 200 million rows in a table with a billion.

Transaction numbers have 32 bits. Vacuum freezes old rows before the numbers repeat. If this is prevented for months, the database stops accepting changes in the end. Monitor age(datfrozenxid).

Each connection is a process of its own with several megabytes. Several hundred active ones slow the system down. In front of many instances belongs a pooler such as PgBouncer.

Large values are stored in compressed form and separately from the row, which is called TOAST. A SELECT * on a table with large documents therefore costs more than one on the necessary columns. Changing one field in a jsonb value rewrites the whole value.

Changes to tables are transactional: create table and alter table can be undone with rollback. This is rare among databases and makes migrations safer.

LISTEN and NOTIFY send messages to connected clients without a broker. They are not stored: whoever is not listening misses them. So use them only as a wake-up signal.

A new column with a constant default has not required rewriting the table since version 11.

## CODE Production example
Full text search with weighting without a search engine. The generated column always stays up to date.
```sql
create table article (
    id    int generated always as identity primary key,
    title text not null,
    body  text not null,
    search tsvector generated always as (
        setweight(to_tsvector('english', title), 'A') || setweight(to_tsvector('english', body), 'B')) stored
);
create index article_search on article using gin (search);
insert into article (title, body) values
    ('Booking seats', 'How to reserve a seat for a film.'),
    ('Opening hours', 'We are open daily. Seats can be booked online.'),
    ('Popcorn', 'Sweet or salty.');

select title, round(ts_rank(search, query)::numeric, 2) as rank
from article, websearch_to_tsquery('english', 'booked seat') query     -- finds "Booking seats" too
where search @@ query
order by rank desc;
-- Booking seats first (words in the title), then Opening hours

-- health of the tables: dead rows and last clean-up
select relname, n_live_tup as live, n_dead_tup as dead, last_autovacuum
from pg_stat_user_tables order by n_dead_tup desc limit 5;
```

## TABLE This or that
| Situation | Use | Reason |
| Varying attributes | jsonb with GIN | No second database |
| Search in texts, one language | tsvector | Built in |
| Search with typing errors | pg_trgm | Similarity |
| Millions of rows of import | COPY | Many times faster |
| Hundreds of instances | PgBouncer | Few processes |
| Simple queue | skip locked | No broker |

## TEXT Level 4: Architect
"PostgreSQL for everything" is a good starting position for small and medium-sized systems: one backup, one monitoring system, one language, and transactions across everything. Divide only when a part demonstrably overburdens it or needs something that it cannot do.

Plan upgrades: a new main version is released every year and supported for five. With logical replication, a change takes seconds instead of hours. Extensions must be available for the new version, which can be a limit with cloud providers.

Whoever uses these features is tied to the product. This is usually the right decision: changing databases is rare, while the benefit is there every day.

## TEXT A design decision
An application needs a search in 300,000 articles. Option one: Elasticsearch. Option two: tsvector. Option three: like with wildcards.

Weighting and word forms are required, typing errors are not. With Elasticsearch, a second system would have to be kept in step. The team chooses option two: one column, one index, always up to date. If suggestions while typing are needed later, pg_trgm is added.

## LIST Common mistakes
- timestamp without a time zone. Hour shifted. timestamptz.
- Everything in jsonb. No types, no constraints. Columns.
- Autovacuum switched off. Tables swell. Set it more frequently.
- Transaction left open. Nothing is cleared up. Timeout.
- 500 direct connections. Slow. Pooler.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does jsonb do? | Searchable, index |
| Working | What does VACUUM do? | Dead versions, MVCC |
| Advanced | Why does a table grow without new rows? | Bloat, open transactions |
| Architect | PostgreSQL or a second system? | Operation, limits |

## LIST Remember
- An UPDATE writes a new version.
- Autovacuum is not optional.
- timestamptz and text.
- jsonb for what varies.
- Look at built-in features first.

# Questions

## THEORY HARD
A table with 1 million rows is 40 GB in size although the data only needs 2 GB. Autovacuum is active. How can this happen?
ANSWER: The table contains dead versions or free space left by them. Autovacuum can only release versions that no transaction can still see. A session that has been open for days, a forgotten replication slot, or a prepared transaction prevents this for the entire database. Many changes to all rows at once also inflate a table; the space is released afterwards but not returned.
WHY: Look for: `pg_stat_activity` with an old `xact_start`, `pg_replication_slots` with an old `xmin`, `pg_prepared_xacts`. First remove the cause, then make the table smaller with `pg_repack` or, in a maintenance window, `VACUUM FULL`.

## CODE_OUTPUT MEDIUM
What do the three queries return?
```sql
create table item (id int, data jsonb);
insert into item values (1, '{"a": 1, "b": null}'), (2, '{"a": "1"}'), (3, '{"b": 2}');

select id from item where data @> '{"a": 1}';
select id from item where data ->> 'a' = '1' order by id;
select id from item where data -> 'b' is null order by id;
```
ANSWER: `1`; then `1` and `2`; then only `2`. `@>` compares with the type, so number 1 is not the text "1". `->>` turns both into text. In the third, row 1 does not match, as the value JSON null is present there and is not the same as SQL NULL.
WHY: With `data ->> 'b' is null`, rows 1 and 2 would be found, as `->>` turns JSON null into SQL NULL. Such differences are a reason for storing important fields in columns with a type.

## MULTIPLE_CHOICE MEDIUM
A column `starts_at timestamptz` receives the value `'2026-12-30 20:00+05:30'`. What does PostgreSQL store?
OPTIONS:
( ) The text including the time zone
( ) The local time and separately the offset
(*) The moment in UTC; the original offset is lost
( ) The time in the time zone of the server
ANSWER: `timestamptz` converts to UTC and displays it in the time zone of the session when reading.
WHY: For past events this is right. For future appointments, such as "8 p.m. in Pune", also store the name of the time zone (`Asia/Kolkata`), as the rules for summer time may change by then.

## CODING MEDIUM
A table `setting(user_id, key, value, updated_at)` is to store one value per user and key. Write a statement that inserts or updates, but only changes the row if the value is really different, and returns the row if something has happened.
ANSWER: `on conflict ... do update` with a `where` that uses `is distinct from`, and `returning`.
WHY: Without the condition, every call would write a new version of the row, even with the same value: more work for autovacuum, triggers and replication. If nothing changes, `returning` delivers no row. `excluded` stands for the row that was to be inserted.
EXAMPLE:
```sql
create table setting (user_id int, key text, value text, updated_at timestamptz not null default now(),
                      primary key (user_id, key));

insert into setting (user_id, key, value) values (1, 'theme', 'dark')
on conflict (user_id, key) do update set value = excluded.value, updated_at = now()
where setting.value is distinct from excluded.value
returning user_id, key, value;                         -- 1 | theme | dark

insert into setting (user_id, key, value) values (1, 'theme', 'dark')
on conflict (user_id, key) do update set value = excluded.value, updated_at = now()
where setting.value is distinct from excluded.value
returning user_id, key, value;                         -- no row: nothing to do
```

## SCENARIO HARD
In the evening, a colleague tested something in `psql` with `begin; update ...` and went home without closing the window. In the morning, the application is slow, and some requests hang. Explain both effects and what you do.
ANSWER: Two different consequences of one open transaction.
- Requests hang: the changed rows are locked. Everybody who wants to change the same ones waits.
- Everything is slower: autovacuum may not remove any versions that have become dead since the evening. Tables that are changed a lot have grown, and scans read more.
- Find it: `select pid, usename, state, xact_start, query from pg_stat_activity where state = 'idle in transaction' order by xact_start`.
- End it: after consulting the colleague, `select pg_terminate_backend(pid)`. Their change is undone.
- Then `vacuum (analyze)` for the tables with many dead rows.
- Prevent it: `idle_in_transaction_session_timeout = '5min'`, for people in production read-only access by default, and an alarm for transactions older than, for example, 10 minutes.
WHY: The row lock affects a few, the prevented clean-up affects everybody. The second effect is less well known and is not recognised by looking at locks.

# Subtopic: JPA and Hibernate ORM

# Lesson

## TEXT Big picture
Java works with objects that refer to each other. A database works with rows and keys. In between lies a gap that every application has to bridge. JPA describes how: classes are mapped to tables, and a mapper such as Hibernate writes the SQL. This saves much routine code, but it does not remove the database. Whoever forgets this gets an application that runs well with ten rows and sends 400 queries per page with ten thousand. This lesson views JPA from the side of the database: which statements arise from which Java code, where the model of objects and tables do not match, and when plain SQL is the better tool. The details of Hibernate have lessons of their own in the topic Spring.

## TEXT Level 1: Basics
Think of an interpreter between two people. For ordinary conversation, they are ideal: you speak your language, and the other person understands. If you ask, sentence by sentence, for a hundred details, it takes a long time, although one question would have been enough.

And for a poem or a contract, you should be able to read the original yourself. A good interpreter does not make knowledge of the other language superfluous.

## TABLE Key terms
| Term | Meaning | In the database |
| Entity | Object with identity | Row |
| Persistence context | Objects known in the session | Nothing, only in memory |
| Flush | Send the changes | INSERT, UPDATE |
| Lazy | Load on access | Another SELECT |
| Fetch join | Load with it | JOIN |
| Projection | Only certain columns | SELECT a, b |
| Impedance mismatch | Models do not fit exactly | Inheritance, direction |

## CODE First example
What Hibernate does for you, in plain JDBC for comparison: mapping rows, one to many, by hand.
```java
import java.sql.*;
import java.util.*;

record Showing(int id, int hall) {}
record FilmWithShowings(int id, String title, List<Showing> showings) {}

class FilmReader {
    /** One query for everything; the film columns repeat in each row. */
    static List<FilmWithShowings> read(Connection connection) throws SQLException {
        String sql = """
                select f.id, f.title, s.id as showing_id, s.hall
                from film f left join showing s on s.film_id = f.id
                order by f.id, s.id""";
        Map<Integer, FilmWithShowings> films = new LinkedHashMap<>();
        try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                int id = rows.getInt("id");
                String title = rows.getString("title");
                FilmWithShowings film = films.computeIfAbsent(id, key -> new FilmWithShowings(key, title, new ArrayList<>()));
                int showingId = rows.getInt("showing_id");
                if (!rows.wasNull()) film.showings().add(new Showing(showingId, rows.getInt("hall")));
            }
        }
        return List.copyOf(films.values());
    }
}
```

## STEPS Level 2: Working knowledge
From Java code to SQL:
1. find(Film.class, 1): SELECT by primary key, but only if it is not yet in the persistence context.
2. persist(film): INSERT, at flush, or at once if the database assigns the number.
3. film.setTitle(...) on a managed entity: UPDATE at flush, without a call to save.
4. film.getShowings() with lazy loading: another SELECT.
5. remove(film): DELETE, and before it one for each cascaded child.
6. JPQL query: first a flush, then the SELECT.

Rules for good SQL:
7. Set all relations to lazy, also ManyToOne.
8. Fetch per use case: fetch join or entity graph for what is needed.
9. For lists, projections into records.
10. For mass changes, one UPDATE in JPQL or SQL.
11. Batches: hibernate.jdbc.batch_size, and sequences instead of identity.
12. In development, look at the SQL and count the statements in tests.

## DIAGRAM From object to row
Service -> Entity : changes field
Entity -> Persistence context : managed
Persistence context -> Flush : compares
Flush -> SQL statements : creates
SQL statements -> Database : sends

## TEXT Level 3: Advanced
Where objects and tables do not match:
Identity: two Java objects may stand for the same row if they come from different sessions. So equals must be based on a key.
Inheritance: tables do not know it. Every strategy has a price: empty columns, joins or UNION.
Direction: a foreign key works in both directions, a reference in only one. The side with the foreign key determines what is stored; the other is only a mirror that you must maintain in Java.
Granularity: an address can be a class of its own and still be columns in the same table: Embeddable.

With the key type identity, Hibernate has to send each INSERT individually, since it only learns the number afterwards. With a sequence and allocationSize 50, it fetches numbers in advance and can combine statements.

A read-only query with entities costs memory and time twice: each entity is stored with its original state for comparison. readOnly saves this, a projection saves even more.

Two fetch joins on lists multiply the rows, just as in SQL. Hibernate removes the duplicates in memory, but the rows were transferred.

The first level cache can hide changes: after an UPDATE in SQL, entities already loaded still contain the old values.

## CODE Production example
Mass change in plain SQL compared with the loop that an ORM tempts you to write. JDBC batches, which Hibernate also uses, are in between.
```java
import java.sql.*;
import java.util.List;

class PriceChange {
    /** What a loop over entities does: one round trip per row. */
    static int oneByOne(Connection connection, List<Integer> ids, int cents) throws SQLException {
        int changed = 0;
        try (PreparedStatement update = connection.prepareStatement(
                "update showing set price_cents = price_cents + ? where id = ?")) {
            for (int id : ids) {
                update.setInt(1, cents);
                update.setInt(2, id);
                changed += update.executeUpdate();
            }
        }
        return changed;
    }

    /** What hibernate.jdbc.batch_size does: many rows per round trip. */
    static int batched(Connection connection, List<Integer> ids, int cents) throws SQLException {
        int changed = 0;
        try (PreparedStatement update = connection.prepareStatement(
                "update showing set price_cents = price_cents + ? where id = ?")) {
            for (int start = 0; start < ids.size(); start += 100) {
                for (int id : ids.subList(start, Math.min(start + 100, ids.size()))) {
                    update.setInt(1, cents);
                    update.setInt(2, id);
                    update.addBatch();
                }
                for (int count : update.executeBatch()) changed += count;
            }
        }
        return changed;
    }

    /** What a set-based statement does: one round trip for all. */
    static int allAtOnce(Connection connection, int hall, int cents) throws SQLException {
        try (PreparedStatement update = connection.prepareStatement(
                "update showing set price_cents = price_cents + ? where hall = ?")) {
            update.setInt(1, cents);
            update.setInt(2, hall);
            return update.executeUpdate();
        }
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Load, change with rules, store | JPA entities | Change detection, version |
| Lists and search | Projection | Only what is necessary |
| Evaluations, window functions | Native SQL, jOOQ | Full language |
| Mass change | UPDATE statement | One round trip |
| Few tables, simple access | Spring Data JDBC, JdbcClient | No hidden SQL |

## TEXT Level 4: Architect
An ORM is a good default for the writing side with business rules, and a poor one for reports. Permit both in the same application: entities for commands, SQL with records for queries. This small separation solves most performance problems without new infrastructure.

Generate the tables from migrations and not from the entities. ddl-auto stands on validate in production. The database will outlive the Java model.

Agree on limits that are checked automatically: a maximum number of statements per request, no open-in-view, no eager relations. Otherwise, N+1 comes back with every new employee.

## TEXT A design decision
A new service has six tables, simple queries and high throughput. Option one: JPA with Hibernate. Option two: Spring Data JDBC. Option three: JdbcClient with hand-written SQL.

Lazy loading and change detection would bring no benefit here. The team chooses option two for writing whole aggregates and option three for lists. In the large order system with rich rules, they stay with JPA.

## LIST Common mistakes
- Loop with a query. N+1. Fetch join or projection.
- Entities for reports. Slow. SQL with records.
- identity and batches. Has no effect. Sequence.
- UPDATE in SQL, entity outdated. Old values. clear.
- ddl-auto update in production. Uncontrolled changes. Migrations.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does an ORM do? | Mapping, generates SQL |
| Working | Which SQL does this code create? | Flush, lazy, count |
| Advanced | What is the impedance mismatch? | Identity, inheritance, direction |
| Architect | JPA or SQL? | Write and read separately |

## LIST Remember
- Know the SQL that arises.
- All relations lazy.
- Read with projections.
- Change many rows with one statement.
- The table is the master.

# Questions

## THEORY HARD
Explain why `GenerationType.IDENTITY` prevents Hibernate from batching inserts, and what the alternative is with PostgreSQL.
ANSWER: The persistence context needs the id immediately, as it manages entities by it. With `IDENTITY`, the database assigns the number only when inserting, so Hibernate must send each `INSERT` at once and individually. With `SEQUENCE`, it fetches the number beforehand. With `allocationSize = 50`, one query is enough for 50 numbers, and the inserts can be collected and sent as a batch.
WHY: The increment of the sequence in the database must match `allocationSize`, otherwise there are duplicate or strongly jumping numbers. In addition, `hibernate.jdbc.batch_size` and `hibernate.order_inserts` are needed. The PostgreSQL driver can combine inserts further with `reWriteBatchedInserts=true`.

## CODING MEDIUM
This code sends one `UPDATE` per customer, and at 50,000 customers it runs for minutes. Write the equivalent statement in SQL and name two things that must be taken into account in the JPA application.
```java
for (Customer c : customerRepository.findAll()) {
    if (c.getLastVisit().isBefore(limit) && c.getStatus() == Status.ACTIVE) c.setStatus(Status.SLEEPING);
}
```
ANSWER: One `UPDATE` with both conditions. In JPA: `@Modifying(clearAutomatically = true, flushAutomatically = true)` on the query, as entities already loaded would otherwise keep the old status. Also, listeners, `@Version` and auditing are bypassed; the version must be increased in the statement if needed.
WHY: The condition on the old status in the statement also prevents overwriting changes that others have made in the meantime.
EXAMPLE:
```sql
create table visitor (id int primary key, status text not null, last_visit date not null, version int not null default 0);
insert into visitor values (1, 'ACTIVE', '2025-01-01'), (2, 'ACTIVE', '2026-12-01'), (3, 'BLOCKED', '2025-01-01');

update visitor
set status = 'SLEEPING', version = version + 1
where status = 'ACTIVE' and last_visit < date '2026-01-01';

select id, status, version from visitor order by id;
-- 1 | SLEEPING | 1
-- 2 | ACTIVE   | 0
-- 3 | BLOCKED  | 0
```

## SCENARIO HARD
A page shows 25 orders. The log shows 76 SQL statements for it. The developers say: "Hibernate is too slow, we should replace it." What do you do?
ANSWER: 76 = 1 + 25 × 3: one query for the list and three relations per order. The problem is the way of loading and not the tool. With plain JDBC in a loop, it would be the same.
- Make visible which three relations are being loaded, and whether the page needs them at all.
- For the list, a projection: one query with joins and, for sums, a grouped subquery, directly into a record. One statement remains.
- If entities are needed: fetch join for `ManyToOne`, and `@BatchSize` or `default_batch_fetch_size` for lists, which gives about 4 instead of 76.
- Check for `EAGER` relations, as they are loaded even if nobody uses them.
- Switch off `open-in-view`, so that loading during JSON creation is noticed.
- A test that counts the statements and fails with more than, say, five.
- Measure before and after, and show the team the result.
WHY: Replacing the ORM would take months, and the same loops would come back in a different form. The count of statements per request is the most useful figure in daily work.

# Subtopic: Database migrations

# Lesson

## TEXT Big picture
The code is under version control, is tested and rolled out automatically. The database is often still changed by hand: somebody executes a script, forgets the second environment, and three weeks later the release fails. Migrations solve this. Every change to the structure is a numbered file in the repository that a tool such as Flyway applies exactly once and in the same order everywhere. The more difficult part begins with an application that must not stop: then old and new code run at the same time against the same table, and every change must suit both. This lesson shows how the tools work, which changes are dangerous, and how to change large tables without an interruption.

## TEXT Level 1: Basics
Think of converting a cinema while it stays open. You cannot tear out the old entrance before the new one is finished. So first build the new one, then open both, then redirect the guests, and only at the end close the old one.

Each step is small, and after each step the business continues. And there is a building log in which everything is written down: what, when, by whom. Nobody tears out a page afterwards.

## TABLE Key terms
| Term | Meaning | Example |
| Migration | Numbered change | V7__add_note.sql |
| History table | What has been applied | flyway_schema_history |
| Checksum | Detects later changes | Error at validate |
| Baseline | Starting point for existing ones | Old database |
| Expand and contract | First add, later remove | Rename a column |
| Backfill | Fill in old rows | In portions |
| Lock timeout | Give up waiting | 3 seconds |

## CODE First example
A migration that is safe for a table in use: short lock, column without rewriting, rule in two steps.
```sql
-- V12__booking_channel.sql
set lock_timeout = '3s';

alter table booking add column channel text not null default 'WEB';     -- no rewrite since version 11
alter table booking add constraint booking_channel_known
    check (channel in ('WEB', 'APP', 'DESK')) not valid;                -- applies to new rows at once
alter table booking validate constraint booking_channel_known;          -- checks old rows, writing continues

select channel, count(*) from booking group by channel;
-- WEB | 4
```

## STEPS Level 2: Working knowledge
Rules for daily work:
1. One file per change, never edited after it has been applied somewhere.
2. Names that explain: V12__booking_channel.sql. With several developers, use a time stamp as the version.
3. Structure and large amounts of data separately.
4. Set lock_timeout.
5. Test on a copy with realistic amounts, and measure the time.
6. Migrations run before the new code. So the old code must cope with the new structure.

What the old code can cope with:
7. New table, new nullable column, new column with a default, new index.

What breaks it:
8. Removing or renaming a column, a new not null without a default, a narrower type.

These changes are divided over several releases:
9. Expand: add the new next to the old.
10. Migrate: code writes both, old rows are filled in, code reads the new.
11. Contract: remove the old when nobody uses it any more.

## DIAGRAM Renaming a column without a stop
Add new column -> Write both : release 1
Write both -> Backfill old rows : in portions
Backfill old rows -> Read new column : release 2
Read new column -> Write only new : release 3
Write only new -> Drop old column : later

## TEXT Level 3: Advanced
What locks how strongly in PostgreSQL:
Adding a column with a constant default: very short.
Changing the type: usually rewrites the table and blocks everything. varchar(50) to varchar(100) or to text is an exception.
Index: only with concurrently, which must not be in a transaction. In Flyway: a file of its own, for which executeInTransaction=false is set.
not null on an existing column: first a check with not valid, then validate, then set not null, which uses the check and does not read the table again.
Foreign key: not valid, then validate.

Backfilling belongs in portions with a commit after each. A single UPDATE over 50 million rows holds locks for hours, doubles the size of the table and holds up replicas.

Rolling back: "down" scripts sound good but help only rarely, since data has been added in the meantime. It is more reliable to go forward with a further migration, and to make every step so small that the old code still works. Then rolling back the code is enough.

With several instances starting, Flyway sets a lock, so that only one migrates. With long migrations, it is better to separate this from starting, as a job of its own before the rollout. Otherwise, Kubernetes ends the instance because it is not ready in time.

If a migration fails halfway, PostgreSQL undoes it completely, as changes to tables are transactional. MySQL cannot do this: there, half remains, and repair is manual work.

## CODE Production example
Backfilling in portions. The procedure commits after each portion, can be interrupted at any time and continues where it stopped.
```sql
alter table booking add column seats_text text;                       -- new column, still empty

create procedure fill_seats_text(batch_size int) language plpgsql as $$
declare
    changed int;
begin
    loop
        update booking set seats_text = seats || ' seats'
        where id in (select id from booking where seats_text is null
                     order by id limit batch_size for update skip locked);
        get diagnostics changed = row_count;
        commit;                                                       -- releases the locks
        exit when changed = 0;
        perform pg_sleep(0.01);                                       -- gives replicas and vacuum time
    end loop;
end $$;

call fill_seats_text(2);
select count(*) as open from booking where seats_text is null;
-- 0
```

## TABLE This or that
| Situation | Use | Reason |
| SQL is enough, one database | Flyway | Simple, plain files |
| Several database products | Liquibase | Abstract description |
| Views, functions | Repeatable migration | Always the whole version |
| Large table, new index | concurrently | Writing continues |
| Millions of rows to change | Job in portions | Not in the migration |

## TEXT Level 4: Architect
Regard the structure of the database as an interface. As long as two versions of the code run at the same time, which is the case with every rolling deployment, it must suit both. This also applies to rolling back: whoever wants to be able to go back one version may only remove what the previous one no longer uses.

If other teams read the tables directly, every change is a negotiation. Views as an agreed interface give room for changes behind them.

Large restructuring takes weeks, divided into many small steps. Plan the last one from the outset. Otherwise, old columns that nobody dares to remove stay for ever.

## TEXT A design decision
The column price of type double is to become whole cents, with 80 million rows and no interruption. Option one: change the type at night. Option two: new column with expand and contract. Option three: new table with a trigger that keeps both in step.

Option one blocks the table for about 40 minutes. The team chooses option two over three releases in two weeks. A comparison query checks every day that both columns match, before reading is changed over.

## LIST Common mistakes
- Editing an applied file. Checksum error. New file.
- Renaming in one step. Old code fails. Expand and contract.
- Large UPDATE in the migration. Hours of locks. Portions.
- Index without concurrently. Writing blocked. Own file.
- Changes by hand in production. Environments differ. Only via files.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What are migrations for? | Versioned, same everywhere |
| Working | What must not be changed at once? | Rename, remove, not null |
| Advanced | How do you add not null? | Check not valid, validate |
| Architect | How do you roll back? | Forward, both versions run |

## LIST Remember
- An applied file is history.
- Old and new code at the same time.
- First add, later remove.
- Large amounts in portions.
- Set lock_timeout.

# Questions

## MULTIPLE_CHOICE HARD
During a rolling deployment, version 1 and version 2 of the application run at the same time for ten minutes. Which migration can run together with this deployment without risk?
OPTIONS:
( ) `alter table film rename column minutes to duration`
( ) `alter table film add column rating text not null`
(*) `alter table film add column rating text`
( ) `alter table film drop column genre`, as version 2 no longer uses it
ANSWER: Version 1 does not know the new column and does not need to: its inserts simply leave it out. The others break version 1: name missing, required value missing, column missing.
WHY: Version 2 must cope with `NULL` in the new column, as version 1 is still creating rows without it. `drop column` is right one release later, when no instance with version 1 is running and rolling back is no longer planned.

## CODING HARD
A column `customer.city` with 60 million rows is to become `not null`. Unknown cities receive `'unknown'`. Write the steps in SQL so that writing is never blocked for long, and state what belongs in which release.
ANSWER: First the code must always write a value. Then a check with `not valid`, fill in the old rows, `validate`, and finally `set not null`, which uses the proven check.
WHY: `set not null` alone would read the whole table while holding an exclusive lock. If a valid check exists that rules out `NULL`, PostgreSQL skips this (since version 12). For 60 million rows, the update must be carried out in portions by a job; here it is a single statement for brevity.
EXAMPLE:
```sql
-- release 1: the code writes 'unknown' instead of null
set lock_timeout = '3s';
alter table customer alter column city set default 'unknown';
alter table customer add constraint customer_city_present check (city is not null) not valid;

-- job between the releases, in portions for large tables
update customer set city = 'unknown' where city is null;

-- release 2
alter table customer validate constraint customer_city_present;
alter table customer alter column city set not null;
alter table customer drop constraint customer_city_present;

select name, city from customer order by id;
-- Ada | Pune, Ben | Mumbai, Cleo | unknown
```

## SCENARIO HARD
In production, the start of the new version fails: "Migration checksum mismatch for migration version 23". In the test environment, everything worked. A colleague suggests `flyway repair`. What do you do?
ANSWER: The file V23 was changed after it had been applied in production. `repair` would only adjust the checksum: the tool is then satisfied, but the actual difference in the structure remains.
- Look at the history of the file in Git: what was changed, when, and by whom?
- Compare: which version was applied in production? Compare the structure there with that of the test environment, for example with `pg_dump --schema-only`.
- Restore V23 to the original state, and put the difference into a new migration that also copes with environments in which it already exists (`add column if not exists`).
- `repair` is only right if the change had no effect on the structure, for example a comment, or after a deliberately repaired failure.
- Prevent it: a check in the pipeline that refuses changes to existing migration files, and a test that applies all migrations to an empty database and to a copy of the production structure.
WHY: The error message protects against something worse: environments that differ without anybody noticing. Whoever silences it has the problem at the next incident.

# Subtopic: Connection pooling

# Lesson

## TEXT Big picture
Opening a connection to the database takes several milliseconds: network, encryption, login, a new process on the server. A simple query often takes less than one. So applications keep a set of open connections ready and lend them out: the pool. It is configured in two lines, and yet it is one of the most frequent places at which applications stop under load. The reason is almost never that it is too small. It is that connections are held for too long. This lesson shows how a pool works, how to calculate the right size, how to recognise a leak, and what changes with virtual threads and many instances.

## TEXT Level 1: Basics
Think of a cinema that lends out 3D glasses. Producing new ones for each guest would be absurd. There are 100 pairs, and they are returned after the film. If guests take them home, there are none left at some point, although nobody is watching a film: this is a leak.

And if a guest borrows them an hour before the film starts, they are missing for others. Borrow as late as possible, return as early as possible.

## TABLE Key terms
| Term | Meaning | HikariCP |
| Pool size | Most connections | maximumPoolSize, 10 |
| Waiting time | How long to wait for one | connectionTimeout, 30 s |
| Lifetime | Replace after | maxLifetime, 30 min |
| Leak | Not returned | leakDetectionThreshold |
| Pending | Threads waiting | Metric |
| PgBouncer | Pool in front of the database | For many instances |

## CODE First example
A pool in small: a queue with finished connections. Whoever finds none waits, but not for ever.
```java
import java.util.concurrent.*;

class TinyPool<T> {
    private final BlockingQueue<T> free;

    TinyPool(java.util.Collection<T> connections) { free = new ArrayBlockingQueue<>(connections.size(), true, connections); }

    interface Work<T, R> { R apply(T connection) throws Exception; }

    /** Borrowing and returning in one method: nobody can forget to return it. */
    <R> R with(long waitMillis, Work<T, R> work) throws Exception {
        T connection = free.poll(waitMillis, TimeUnit.MILLISECONDS);
        if (connection == null) throw new TimeoutException("no connection after " + waitMillis + " ms");
        try {
            return work.apply(connection);
        } finally {
            free.add(connection);
        }
    }

    int available() { return free.size(); }
}
```

## STEPS Level 2: Working knowledge
Calculating the size:
1. Needed = requests per second times seconds for which a connection is held. 200 per second times 0.02 s = 4.
2. Add a reserve for peaks. 10 is enough for many applications.
3. All instances together must stay below max_connections of the database, with a reserve for migrations and administrators. Do not forget rolling deployments: old and new run at the same time.

Settings:
4. connectionTimeout to a few seconds. Better a quick error than a queue.
5. maxLifetime shorter than the limit of the firewall or the database.
6. leakDetectionThreshold to, for example, 20 seconds: reports the place in the code.

Holding for a short time:
7. No HTTP calls, emails or file access within a transaction.
8. spring.jpa.open-in-view=false, otherwise the connection is held until the answer has been written.
9. Load and calculate beforehand, then a short transaction.

Watch the metrics: active, idle, pending, and the waiting time for a connection.

## DIAGRAM Borrow and return
Request -> Pool : asks for one
Pool -> Free connection : available
Pool -> Queue : all in use
Queue -> Timeout error : waited too long
Free connection -> Query : used
Query -> Pool : returned

## TEXT Level 3: Advanced
More connections do not make a database faster. It has a certain number of cores and disks. If 200 queries run at the same time on 8 cores, they take turns, and each takes longer. A smaller pool with a queue in the application often gives more throughput and shorter times. The rule of thumb of the HikariCP authors is: cores times two plus the number of disks.

A second trap: requests that need two connections at the same time, for example through REQUIRES_NEW. If all threads hold their first and wait for the second, nothing moves any more, although no database lock is involved. The pool must be larger than threads times (connections per thread minus 1), or the second one must be avoided.

Virtual threads make waiting cheap in Java. Ten thousand of them can now stand in front of ten connections. The pool thus becomes the actual limit. The answer is not to enlarge it but to limit the number of requests before it.

PgBouncer in transaction mode shares a few database connections among thousands of clients. The price: no state may be held between transactions, such as SET, session-level advisory locks or LISTEN. Prepared statements have been supported since version 1.21, otherwise set prepareThreshold=0.

After a failover of the database, old connections still point to the former server. maxLifetime and a check before use ensure that they are replaced. Also set a socketTimeout in the driver, since without one a query to a dead server can hang for a very long time.

## CODE Production example
HikariCP configured by hand, with the reasoning for each value. In Spring Boot, the same names are under spring.datasource.hikari.
```java
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

class Pools {
    static HikariDataSource bookings(String url, String user, String password) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("bookings");
        config.setJdbcUrl(url);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(10);               // 6 instances x 10 = 60, the database allows 100
        config.setMinimumIdle(10);                   // fixed size: no opening at the start of a peak
        config.setConnectionTimeout(3_000);          // fail quickly instead of queueing for 30 seconds
        config.setMaxLifetime(20 * 60_000);          // shorter than the firewall limit of 30 minutes
        config.setLeakDetectionThreshold(20_000);    // logs who has held one for more than 20 seconds
        config.addDataSourceProperty("socketTimeout", "30");           // seconds, against dead servers
        config.addDataSourceProperty("ApplicationName", "bookings");   // visible in pg_stat_activity
        return new HikariDataSource(config);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Usual service | HikariCP, about 10 | Enough for a lot of load |
| Long reports in the same service | Second, small pool | Does not block the rest |
| Hundreds of instances | PgBouncer in front | Limits processes |
| Serverless functions | External pooler | Each one opens its own |
| Pool constantly empty | Find long holders | Not enlarge |

## TEXT Level 4: Architect
The pool is a protective wall: it decides how much of the load reaches the database. With automatic scaling, this wall moves: twice as many instances mean twice as many connections, and at the very moment when the database is under load. Set the maximum number of instances and the size of the pool together.

Separate important from unimportant things. If a report uses up all connections, nobody can book any more. Separate pools, or separate users with a limit in the database, act as bulkheads.

Define what happens when the pool is empty: quick refusal with 503 is better for the whole system than thousands of waiting requests that nobody is interested in any more.

## TEXT A design decision
Under load: "Connection is not available, request timed out after 30000ms". Option one: increase the pool from 10 to 100. Option two: analyse who holds connections for how long. Option three: a second database server.

The metric shows an average holding time of 1.8 seconds, although queries take 15 ms. A call to the payment provider is within the transaction. The team chooses option two and moves the call out. Afterwards, on average one connection is in use. With option one, the database would have collapsed instead.

## LIST Common mistakes
- Making the pool larger as a reflex. Database overloaded. Look at holding time.
- HTTP call within the transaction. Connections used up. Outside.
- open-in-view active. Held until the end. false.
- REQUIRES_NEW with a small pool. Everything stops. Avoid it.
- Forgetting instances. Too many connections. Calculate together.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why a pool? | Opening is expensive, limit |
| Working | How large? | Rate times holding time |
| Advanced | Why is smaller often faster? | Cores, contention |
| Architect | Pool and automatic scaling? | Total, PgBouncer, bulkhead |

## LIST Remember
- Borrow late, return early.
- Rate times holding time.
- Count all instances together.
- An empty pool is a symptom.
- Fail quickly.

# Questions

## THEORY HARD
A pool has 10 connections. 10 threads each open a transaction and call a method with `REQUIRES_NEW` within it. The application stops completely, but the database reports no locks. Explain it and name two solutions.
ANSWER: Each thread holds one connection and needs a second one for the new transaction. All 10 have been lent out, so all wait for one that only a waiting thread could return. This is a deadlock in the pool. After `connectionTimeout`, the requests fail.
WHY: Solutions: avoid the second transaction, for example by writing the log entry after the first one has finished or via an outbox; or a separate pool for it; or make the pool larger than threads × (connections per thread − 1), here at least 11. The database cannot recognise this, as from its point of view the sessions are merely idle in a transaction.

## CODING MEDIUM
Calculate: 8 instances, 300 requests per second in total. Each holds a connection for 40 ms on average, 200 ms at peak times. The database permits 100 connections. Write a small method that calculates the need per instance including 50 percent reserve, and check whether it fits.
ANSWER: Little's law: connections in use = rate × holding time. Average: 300 × 0.04 = 12 in total. Peak: 300 × 0.2 = 60 in total, with a reserve 90, thus 12 per instance (rounded up), 96 in total. This fits below 100 only just, and with a rolling deployment with additional instances, it no longer does.
WHY: The better lever is the holding time at peak times: if it falls to 60 ms, 4 per instance are enough. More instances do not reduce the total need but increase the number of connections kept ready.
EXAMPLE:
```java
public class Main {
    static int perInstance(double requestsPerSecond, double heldSeconds, double reserve, int instances) {
        double inUse = requestsPerSecond * heldSeconds;          // Little's law
        return (int) Math.ceil(inUse * (1 + reserve) / instances);
    }

    public static void main(String[] args) {
        System.out.println(perInstance(300, 0.04, 0.5, 8));      // 3
        System.out.println(perInstance(300, 0.20, 0.5, 8));      // 12
        System.out.println(perInstance(300, 0.06, 0.5, 8));      // 4
    }
}
```

## SCENARIO HARD
After changing to virtual threads, the service reports many more timeouts when waiting for a connection. Before that, everything had been fine. The load is the same, the pool has 20 connections. What is the explanation, and what do you do?
ANSWER: Before, Tomcat's 200 threads limited how many requests were processed at the same time. The rest waited in Tomcat's queue, without a timeout for connections. Now each request gets a virtual thread at once, and all queue up in front of the pool, where `connectionTimeout` applies.
- Do not simply enlarge the pool: the database has not become faster.
- Limit the simultaneous work deliberately, for example with a `Semaphore` in front of the database work or a limit at the entrance; in Spring Framework 7, `@ConcurrencyLimit`.
- Shorten the holding time: transactions without external calls, switch off `open-in-view`.
- Refuse excess requests early with 503 and `Retry-After`.
- Metrics: pending threads, waiting time and holding time.
- Check whether other places also relied on the thread limit, such as calls to partner systems.
WHY: The thread pool was, without anybody having planned it, the overload protection. With virtual threads, it must be built explicitly.
