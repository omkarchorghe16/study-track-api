# Topic: SQL and Databases

# Subtopic: Database design

# Lesson

## TEXT Big picture
Tables outlive code. A class can be renamed in a minute, while a badly divided table with 50 million rows and six applications attached to it remains for years. Good design therefore pays off longer than almost any other decision: queries become simple, invalid data is impossible, and new requirements fit in. It is not a secret art, but consists of a few questions that you ask the business, and a few rules. This group shows how to divide data so that nothing is stored twice, how keys and constraints keep out errors, and how indexes make reading fast without slowing down writing too much.

## TEXT Level 1: Basics
Think of setting up a new kitchen. You decide where the plates, pans and spices go. If each thing has one place, everybody finds it. If there is salt in four cupboards, one of them is always empty, and nobody knows which.

A label on the drawer says what may go in: this is a constraint. And the list on the inside of the door, sorted by letter, saves opening every cupboard: this is an index.

## TABLE Key terms
| Term | Meaning | Example |
| Entity | Thing with an identity | Film, customer |
| Relationship | One to many, many to many | Film and showing |
| Junction table | Resolves many to many | film_actor |
| Normalization | Each fact once | City only at the customer |
| Constraint | Rule in the table | check (seats > 0) |
| Index | Sorted access path | On customer_id |

## CODE First example
From a sentence to tables: "Actors play roles in films". The role belongs to the connection, not to the actor and not to the film.
```sql
create table actor (id int generated always as identity primary key, name text not null);
create table film_actor (
    film_id  int  not null references film,
    actor_id int  not null references actor,
    role     text not null,
    primary key (film_id, actor_id, role)        -- one actor may play two roles
);

insert into actor (name) values ('Sigourney Weaver'), ('Al Pacino');
insert into film_actor values (3, 1, 'Ripley'), (2, 2, 'Vincent Hanna');

select f.title, a.name, fa.role
from film_actor fa join film f on f.id = fa.film_id join actor a on a.id = fa.actor_id
order by f.title;
-- Alien | Sigourney Weaver | Ripley
-- Heat  | Al Pacino        | Vincent Hanna
```

## STEPS Level 2: Working knowledge
From the conversation to the model:
1. Write down the nouns: film, showing, booking. These are candidates for tables.
2. For each pair, ask: how many of one belong to how many of the other? And in the other direction?
3. One to many: a foreign key on the side of "many".
4. Many to many: a table of its own. Usually it has a name in the business, such as booking or role.
5. Ask for each column: always there? Then not null. Only certain values? Then check. Unique? Then unique.
6. Go through the three most important queries. Are they possible without contortions?
7. Ask about time: do you need the old value too? Prices change, but invoices must not.

Types:
8. Money: numeric or whole cents, never floating point.
9. Points in time: timestamptz. Date without a time: date.
10. Text: text. A maximum length only if the business has one.

## DIAGRAM From the question to the design
Business talk -> Entities : nouns
Entities -> Relationships : how many
Relationships -> Tables : foreign keys
Tables -> Constraints : rules
Constraints -> Indexes : from the queries

## TEXT Level 3: Advanced
Time is the most frequently forgotten dimension. If the order only refers to the product, the price of an old invoice changes with the price of the product. Copy the values valid at the time of the purchase into the order. This is no violation of normalization, since "price at the time of purchase" is a fact of its own.

Deleting is rarely real deleting. A column deleted_at makes undoing possible, but every query must take it into account, and unique constraints need a partial index. Often a status that the business knows is better, such as "cancelled".

Inheritance has three forms: one table with a type column and many empty columns, one table per subtype with a shared key, or completely separate tables. The first is the simplest to query. The second allows not null.

The entity-attribute-value model, a table with the columns object, name and value, looks flexible but destroys types, constraints and simple queries. For a few free attributes, jsonb is the better answer.

A polymorphic reference with type and id cannot have a foreign key. Either use one column per target with a check that exactly one is set, or a common parent table.

## CODE Production example
An order that remains correct when prices change, with rules that no program can bypass.
```sql
create table snack (
    id          int generated always as identity primary key,
    name        text not null unique,
    price_cents int  not null check (price_cents >= 0)
);
create table snack_order (
    id         int generated always as identity primary key,
    booking_id int not null references booking,
    status     text not null default 'OPEN' check (status in ('OPEN', 'PAID', 'CANCELLED')),
    paid_at    timestamptz,
    constraint paid_needs_time check ((status = 'PAID') = (paid_at is not null))
);
create table snack_order_line (
    order_id   int not null references snack_order on delete cascade,
    snack_id   int not null references snack,
    quantity   int not null check (quantity between 1 and 50),
    unit_cents int not null,                       -- price at the time of the order
    primary key (order_id, snack_id)
);

insert into snack (name, price_cents) values ('Popcorn', 450);
insert into snack_order (booking_id) values (100);
insert into snack_order_line select 1, id, 2, price_cents from snack where name = 'Popcorn';
update snack set price_cents = 500 where name = 'Popcorn';

select sum(quantity * unit_cents) as cents from snack_order_line where order_id = 1;
-- 900
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| How do I divide data without repetition? | Normalization |
| How do I prevent invalid data? | Keys and constraints |
| Number or UUID as the key? | Keys and constraints |
| How does reading become fast? | Indexes |
| How do I change it later in operation? | Database migrations |

## TEXT Level 4: Architect
Design for the questions that are certain, and leave the uncertain ones open. A column that "we might need sometime" is usually filled in wrongly. Adding a nullable column later is cheap, while splitting a table is expensive.

Decide on conventions once: singular or plural, names of keys, time zone, how status is stored. It matters less which than that it is uniform.

A diagram that nobody updates is harmful. Generate it from the database, and write the meaning of tables and columns as comments into the schema itself, where every tool displays them.

## TEXT A design decision
Films are to receive free attributes per country: age rating, distributor, slogan. Option one: a column for each. Option two: a table with name and value. Option three: a table film_country with fixed columns for what is common, and a jsonb column for the rest.

With 40 countries, option one is impossible. With option two, the age rating would be text without a check. The team chooses option three. The rating is needed by the sales department and gets a type and a constraint.

## LIST Common mistakes
- Price only at the product. Old invoices change. Copy it.
- Money as double. Rounding errors. numeric or cents.
- List of ids in a text column. No foreign key, no join. Junction table.
- Name and value table for everything. No types. Columns or jsonb.
- Rules only in Java. Bypassed by scripts. Constraint.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you model many to many? | Junction table |
| Working | Which type for money and time? | numeric, timestamptz |
| Advanced | How do you model history? | Value at the time, validity |
| Architect | How flexible should a model be? | Certain questions, jsonb |

## LIST Remember
- Each fact in one place.
- What applied at the time is a fact of its own.
- Rules belong in the table.
- Ask how many, in both directions.
- Names and types uniformly.

# Subtopic: Database design › Normalization

# Lesson

## TEXT Big picture
If the address of a customer is in each of their 40 bookings, a move means 40 changes. If one is forgotten, there are two addresses, and nobody knows which is right. Normalization is the method of dividing tables so that each fact is stored exactly once. The rules sound theoretical, but behind them is a simple question: does this value depend on the key of the table, on all of it and on nothing else? This lesson shows the normal forms with an example, how to recognise a violation, and when it is right to store something twice after all.

## TEXT Level 1: Basics
Think of a guest list on paper with the columns guest, company, telephone number of the company. Ten guests come from the same company, so its number is there ten times. If it changes, ten lines must be corrected. If the last guest cancels, the number of the company is gone too.

The solution: two lists. One with guests and the name of their company, one with companies and their number. Every fact now has exactly one place.

## TABLE Key terms
| Term | Meaning | Example |
| Functional dependency | A determines B | Film id determines title |
| First normal form | One value per field | No list in a column |
| Second | Depends on the whole key | Not only on part of it |
| Third | Depends only on the key | Not via another column |
| BCNF | Every determinant is a key | Stricter third form |
| Anomaly | Error through repetition | Two addresses |
| Denormalization | Repeat deliberately | Counter in the parent |

## CODE First example
Before: one table with repetition. A change to only one row makes the data contradictory.
```sql
create table ticket_flat (ticket_id int primary key, film text, minutes int, customer text, city text);
insert into ticket_flat values
    (1, 'Up', 96, 'Ada', 'Pune'), (2, 'Heat', 170, 'Ada', 'Pune'), (3, 'Up', 96, 'Ben', 'Mumbai');

update ticket_flat set city = 'Delhi' where ticket_id = 1;      -- forgot the other ticket

select customer, count(distinct city) as cities
from ticket_flat group by customer having count(distinct city) > 1;
-- Ada | 2
```

## STEPS Level 2: Working knowledge
Going through step by step:
1. First form: one value per field. A column phones with "123, 456" becomes a table of its own. So do columns such as phone1, phone2, phone3.
2. Second form: only relevant with composite keys. In the table (order_id, product_id, quantity, product_name), the name depends only on the product. It belongs there.
3. Third form: no detours. In the table (customer_id, postcode, city), the city depends on the postcode, not directly on the customer.

The rule of thumb: each column says something about the key, the whole key, and nothing but the key.

How to recognise violations:
4. The same value stands in many rows and always changes together with another.
5. An UPDATE has to touch many rows for one fact.
6. You cannot enter something without inventing something else, for example a film without a showing.

In practice:
7. Go to the third form.
8. Deviate only for a measured reason, and write it down.

## DIAGRAM Dividing the flat table
Flat ticket table -> Film : title, minutes
Flat ticket table -> Customer : name, city
Flat ticket table -> Ticket : keys only
Ticket -> Film : film_id
Ticket -> Customer : customer_id

## TEXT Level 3: Advanced
Functional dependencies come from the business and not from the data. That every postcode has only one city may be true in the test data and still be wrong. Ask instead of guessing.

Third form does not cover every case. Example: each teacher teaches one subject, and each pupil has one teacher per subject. The key is (pupil, subject), but the teacher determines the subject and is no key. This violates BCNF. In practice, you meet this rarely.

The fourth form concerns independent lists in one table. If languages and skills of a person are in the same table, each language must be combined with each skill. Two tables solve this.

Denormalization trades writing for reading. The usual forms: a counter in the parent, a copied name to save a join, a calculated total, a summary table. Each needs an answer to the question of who keeps it right. In descending order of reliability: a generated column, a trigger or the same transaction, a job, "we remember to do it".

Copies that record a state at a certain time are no denormalization. The address on an invoice sent last year must not change.

Joins are cheaper than their reputation. A denormalization that saves a join via the primary key usually saves microseconds and costs consistency for years.

## CODE Production example
The divided tables, and a deliberate, protected repetition: the total is a generated column, so it cannot become wrong.
```sql
create table order_line (
    order_id    int not null,
    line_no     int not null,
    quantity    int not null check (quantity > 0),
    unit_cents  int not null,
    total_cents int generated always as (quantity * unit_cents) stored,   -- calculated by the database
    primary key (order_id, line_no)
);
insert into order_line (order_id, line_no, quantity, unit_cents) values (1, 1, 2, 450), (1, 2, 1, 300);
update order_line set quantity = 3 where order_id = 1 and line_no = 1;

select line_no, total_cents from order_line where order_id = 1 order by line_no;
-- 1 | 1350
-- 2 | 300

-- finding candidates: does the title really determine the minutes in old data?
select title, count(distinct minutes) as variants
from film group by title having count(distinct minutes) > 1;
-- no rows: nothing contradicts it (but only the business can confirm it)
```

## TABLE This or that
| Situation | Use | Reason |
| Normal application data | Third normal form | No contradictions |
| Value at the time of purchase | Copy | A fact of its own |
| Total from the same row | Generated column | Always right |
| Expensive evaluation | Materialized view | Can be recalculated |
| Data warehouse | Star schema | Read often, written once |

## TEXT Level 4: Architect
Normalization is the starting position, since it leaves every question open. Denormalized tables answer one question quickly and make the others more difficult. If you do not yet know which questions will come, the normalized form is the more flexible one.

Between services, repetition is normal: each has a copy of the data it needs from others. Then it must be clear who owns the original and how changes are passed on. This is denormalization on a large scale, with the same question: who keeps it right?

In document databases, repetition is the standard. The work of keeping it right does not disappear there, but moves into the application.

## TEXT A design decision
The list of films should show the average rating. Option one: calculate it with each call. Option two: columns rating_sum and rating_count in the film, changed in the same transaction as the rating. Option three: a nightly job.

With 200 films and 5 million ratings, option one costs about a second per call. The business wants to see new ratings at once. The team chooses option two and a weekly comparison with the original data that reports deviations.

## LIST Common mistakes
- List in a text column. Not searchable. Own table.
- phone1, phone2, phone3. The fourth is missing. Own table.
- Denormalizing without measuring. Contradictions for nothing. Plan first.
- Copy without a responsible person. Becomes wrong. Transaction, comparison.
- Invoice refers to the present address. History is wrong. Copy it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why normalize? | Each fact once, anomalies |
| Working | Explain the second form | Composite key, part of it |
| Advanced | Example of BCNF? | Determinant is not a key |
| Architect | When do you denormalize? | Measured, who keeps it right |

## LIST Remember
- The key, the whole key, nothing but the key.
- Dependencies come from the business.
- Third form as a rule.
- Every repetition needs someone in charge.
- Joins are cheap.

# Questions

## THEORY MEDIUM
Name the three kinds of anomaly that arise through repetition, each with an example from a table `ticket(ticket_id, film, minutes, customer, city)`.
ANSWER: Update anomaly: Ada moves, but only one of her tickets is changed, so there are two cities. Insertion anomaly: a new film cannot be entered as long as nobody has bought a ticket for it. Deletion anomaly: if the only ticket for a film is deleted, its length is lost as well.
WHY: The three examples have the same cause: one table describes three things (ticket, film, customer). After dividing it, each can be created, changed and deleted by itself.

## MULTIPLE_CHOICE MEDIUM
A table `enrolment(student_id, course_id, course_name, grade)` has the primary key `(student_id, course_id)`. Which normal form does it violate first?
OPTIONS:
( ) The first, as there are two key columns
(*) The second, as `course_name` depends only on `course_id`, that is on part of the key
( ) The third, as `grade` depends on `course_name`
( ) None, as every column is unique together with the key
ANSWER: The name of the course is determined by `course_id` alone. It belongs in a table `course`.
WHY: `grade` depends on both parts and is therefore right here. With a single-column key, the second form is always fulfilled; many people overlook that it only concerns composite keys.

## CODE_OUTPUT MEDIUM
What does the last query return?
```sql
create table line (id int primary key, qty int, unit int,
                   total int generated always as (qty * unit) stored);
insert into line (id, qty, unit) values (1, 2, 50), (2, 3, 10);
update line set unit = 20 where id = 2;
update line set qty = null where id = 1;

select id, total from line order by id;
```
ANSWER: `1 | NULL` and `2 | 60`. The database recalculates the generated column with every change. For row 1, NULL times 50 is again NULL.
WHY: A generated column is a repetition that cannot become wrong. An attempt to set `total` directly is refused with an error. The expression may only use columns of the same row and no changing functions such as `now()`.

## CODING HARD
Divide this table into the third normal form and move the data. `room` determines `building`, and `course` determines `teacher`.
```sql
create table lesson_flat (course text, teacher text, weekday text, room text, building text,
                          primary key (course, weekday));
insert into lesson_flat values ('SQL', 'Lea', 'Mon', 'R1', 'North'), ('SQL', 'Lea', 'Wed', 'R2', 'South'),
                               ('Java', 'Ola', 'Mon', 'R2', 'South');
```
ANSWER: `teacher` depends only on part of the key (second form), and `building` depends on `room` (third form). This gives three tables: course, room and lesson.
WHY: The `insert ... select distinct` fails with a primary key violation if the old data contains contradictions, for example two teachers for the same course. This is desired: such cases must be clarified and not silently decided.
EXAMPLE:
```sql
create table lesson_flat (course text, teacher text, weekday text, room text, building text, primary key (course, weekday));
insert into lesson_flat values ('SQL', 'Lea', 'Mon', 'R1', 'North'), ('SQL', 'Lea', 'Wed', 'R2', 'South'), ('Java', 'Ola', 'Mon', 'R2', 'South');

create table course (name text primary key, teacher text not null);
create table room (name text primary key, building text not null);
create table lesson (
    course  text not null references course,
    weekday text not null,
    room    text not null references room,
    primary key (course, weekday)
);
insert into course select distinct course, teacher from lesson_flat;
insert into room   select distinct room, building from lesson_flat;
insert into lesson select course, weekday, room from lesson_flat;

-- check: putting it together again gives the same rows
select count(*) as differences from (
    (select * from lesson_flat except
     select l.course, c.teacher, l.weekday, l.room, r.building
     from lesson l join course c on c.name = l.course join room r on r.name = l.room)
) d;
```

## SCENARIO HARD
In a system, the column `customer.order_count` is shown on many pages. For about 2 percent of the customers it is wrong. It is increased in the Java code whenever an order is created. What do you do?
ANSWER: A repetition without reliable maintenance. First ask whether it is needed.
- Measure: how long does `select count(*) from orders where customer_id = ?` take with an index on `customer_id`? Usually well under a millisecond. Then remove the column.
- Look for causes if it has to stay: cancellations and deletions are not subtracted; imports and scripts bypass the code; two simultaneous orders read the same number and both write n + 1.
- Correct it: `set order_count = order_count + 1` in SQL instead of reading and writing in Java, in the same transaction as the order. Or a trigger, which also covers scripts.
- Correct the existing values with a single `update` from a grouped query.
- A regular comparison that reports deviations instead of correcting them silently.
WHY: The question "who keeps it right?" had no answer here. Most denormalizations of this kind can be omitted completely, since an index does the same.

# Subtopic: Database design › Keys and constraints

# Lesson

## TEXT Big picture
An application checks its input, and still there are bookings in the database for customers who do not exist. A script, an import, a second service or two simultaneous requests have bypassed the check. Constraints are rules that the database itself enforces, for everybody and always. They are the cheapest quality assurance there is: one line that applies for years. Keys are the most important of them. They determine how rows are identified and connected. This lesson shows which constraints there are, how to choose a key, number or UUID, and how to add rules to a table that is already full and in use.

## TEXT Level 1: Basics
Think of a cloakroom with numbered tags. Each number exists once: primary key. A tag belongs to exactly one hook that really exists: foreign key. The attendant accepts no empty coat hanger: not null. And no animals: check.

The rules are on the door and apply to everybody, even to the manager's friends. This is the difference from a rule that only one employee knows.

## TABLE Key terms
| Term | Meaning | Example |
| Primary key | Unique and not null | id |
| Natural key | Comes from the business | ISBN |
| Surrogate key | Invented, without meaning | Number, UUID |
| Foreign key | Must exist over there | film_id |
| Unique | No duplicates | Email |
| Check | Condition on the row | seats greater than 0 |
| Exclusion | No overlap | Same hall, same time |

## CODE First example
Each of the last four statements is refused. No line of Java was necessary for this.
```sql
create table member (
    id       int generated always as identity primary key,
    email    text not null,
    age      int check (age >= 14),
    customer_id int references customer
);
create unique index member_email on member (lower(email));

insert into member (email, age, customer_id) values ('ada@example.com', 30, 1);
insert into member (email, age) values ('ADA@example.com', 30);              -- duplicate key: member_email
insert into member (email, age) values ('kid@example.com', 9);               -- check: member_age_check
insert into member (email, customer_id) values ('x@example.com', 99);        -- foreign key
insert into member (age) values (20);                                        -- email must not be null
select count(*) from member;
-- 1
```

## STEPS Level 2: Working knowledge
Choosing a primary key:
1. As a rule, a surrogate key. Natural keys change more often than one thinks: emails, number plates, even country codes.
2. Within a system: bigint generated always as identity. Small, sorted, quick.
3. If it is created outside, or is visible in addresses: UUID, preferably version 7, which is sorted by time.
4. Secure the natural key in addition with unique.

Foreign keys:
5. Always create them, and an index on the column too.
6. When deleting: restrict as the normal case. cascade only for true parts, such as the lines of an order. set null for loose relations.

Further rules:
7. not null as the normal case. Whoever wants to permit NULL gives a reason.
8. Give constraints names. They appear in error messages, and the application can recognise them by the name.
9. A rule across several columns: check with a condition, for example end after start.

## DIAGRAM Several lines of defence
Browser -> Application : quick feedback
Application -> Database : clear message
Database -> Valid data : always applies
Import script -> Database : bypasses the app

## TEXT Level 3: Advanced
In a unique constraint, NULL values are considered different, so several are allowed. Since PostgreSQL 15, nulls not distinct changes this. SQL Server only allows one, Oracle ignores rows in which all columns are NULL.

A partial unique index enforces conditional uniqueness: only one active subscription per customer, any number of ended ones.

Exclusion constraints generalise uniqueness: no two rows with the same hall and overlapping times. This solves double bookings without locks in the application. The extension btree_gist is needed for the equality.

A foreign key can be checked at the end of the transaction instead of at once with deferrable initially deferred. This is needed if two rows point to each other.

Random UUIDs, version 4, are scattered over the whole index. With large tables, many pages have to be loaded and written. Version 7 begins with the time and is appended at the end. PostgreSQL has gen_random_uuid for version 4 and, from version 18, uuidv7.

A check is only evaluated when the row is written and only sees this row. A check with a function that queries other tables is a trap: later changes there are not noticed.

An application must translate violations: unique becomes 409, not 500. Checking beforehand does not replace the constraint, since another transaction may come in between.

## CODE Production example
Two rules that can hardly be implemented reliably in Java, and how a rule is added to a table in use.
```sql
create extension if not exists btree_gist;

create table hall_plan (
    id     int generated always as identity primary key,
    hall   int not null,
    period tsrange not null,
    constraint no_overlap exclude using gist (hall with =, period with &&)
);
insert into hall_plan (hall, period) values (1, '[2026-12-30 16:00, 2026-12-30 18:00)');
insert into hall_plan (hall, period) values (1, '[2026-12-30 18:00, 2026-12-30 20:00)');   -- fits exactly
insert into hall_plan (hall, period) values (1, '[2026-12-30 17:00, 2026-12-30 19:00)');   -- refused: no_overlap

create table subscription (id int primary key, customer_id int not null references customer, ended date);
create unique index one_active on subscription (customer_id) where ended is null;
insert into subscription values (1, 1, '2025-12-31'), (2, 1, null);
insert into subscription values (3, 1, null);                                              -- refused: one_active

-- large table in use: first for new rows only, then check the old ones without blocking writes
alter table booking add constraint seats_positive check (seats > 0) not valid;
alter table booking validate constraint seats_positive;

select (select count(*) from hall_plan) as plans, (select count(*) from subscription) as subscriptions;
-- 2 | 2
```

## TABLE This or that
| Situation | Use | Reason |
| Key within one system | bigint identity | Small and quick |
| Created by the client or several systems | UUID version 7 | No coordination, sorted |
| Few fixed values | check or lookup table | Table if it is extended |
| Unique only for active ones | Partial unique index | Condition |
| No overlapping times | Exclusion constraint | Safe with simultaneous access |

## TEXT Level 4: Architect
Some teams leave out foreign keys "for speed". The check costs an index access per insertion, and in return no orphaned rows exist. Measure before you do without. Reasonable exceptions are tables that are distributed over several servers, and very fast event data.

Between services there are no foreign keys. A deletion there needs an event and an agreement on what happens to references. This is part of the price of dividing.

Visible consecutive numbers reveal how many orders you have and invite guessing. A UUID as the external number helps, but does not replace a check of the rights.

## TEXT A design decision
Bookings are created in the app even without a network and transferred later. Option one: a number assigned by the server. Option two: UUID version 4 from the device. Option three: UUID version 7 from the device.

With option one, the app has no number until it is online, and a repeated transfer creates duplicates. The team chooses option three: the primary key makes repetition harmless, and the index grows at the end.

## LIST Common mistakes
- Email as the primary key. Changes, in every table. Surrogate key and unique.
- Checking first, no constraint. Gap in between. Unique and 409.
- cascade everywhere. One deletion removes a lot. restrict.
- Foreign key without an index. Deleting takes minutes. Create it.
- Constraints without names. Incomprehensible errors. Name them.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Primary key or unique? | NULL, one per table |
| Working | What happens when deleting? | restrict, cascade, set null |
| Advanced | How do you prevent double bookings? | Exclusion constraint |
| Architect | Number or UUID? | Size, order, where created |

## LIST Remember
- Rules in the database apply to everybody.
- Surrogate key plus unique.
- not null is the normal case.
- Index on foreign keys.
- not valid, then validate.

# Questions

## CODE_OUTPUT HARD
How many rows does the table contain at the end (PostgreSQL)? Each `insert` runs on its own; errors are ignored.
```sql
create table account (id int primary key, tax_no text unique, parent int references account);
insert into account values (1, null, null);
insert into account values (2, null, 1);
insert into account values (3, 'A', 3);
insert into account values (4, 'A', 1);
insert into account values (5, 'B', 9);

select count(*) from account;
```
ANSWER: `3`. Rows 1, 2 and 3 are accepted. Two `NULL` values do not violate `unique`. Row 3 may point to itself, as the foreign key is checked at the end of the statement. Row 4 violates `unique`, and row 5 points to an account that does not exist.
WHY: NULL in a foreign key means "no reference" and is always permitted. If only one missing tax number were to be allowed, `unique nulls not distinct` would be right from PostgreSQL 15.

## MULTIPLE_CHOICE HARD
A table with 200 million rows is to receive a new foreign key in operation. Which way blocks writing for the shortest time?
OPTIONS:
( ) `alter table ... add constraint ... foreign key ...` in one step at night
( ) Create the constraint as `deferrable initially deferred`
(*) First `add constraint ... not valid`, then `validate constraint` in a second transaction
( ) Lock the table, check the data with a query, then create the constraint
ANSWER: `not valid` needs only a brief lock, and from then on the rule applies to new rows. `validate` checks the old ones with a weak lock under which reading and writing continue.
WHY: In one step, the whole table is checked while writing is blocked. `deferrable` only affects the time of the check within a transaction. Before `validate`, find and clear up orphaned rows, otherwise it fails.

## THEORY HARD
Why do random UUIDs (version 4) as primary keys slow down writing with very large tables, and why is version 7 better?
ANSWER: The index of the primary key is sorted. Random values belong at a random place, so each insertion touches a different page. As soon as the index is larger than the memory, pages must be constantly loaded from and written to the disk, and half-empty pages arise through splitting. Version 7 begins with the time in milliseconds, so new values are always at the end, and only a few pages are in use.
WHY: Both are 16 bytes in size compared with 8 for `bigint`, and this also counts in every foreign key. The price of version 7: the time of creation can be read from it. Store UUIDs in the type `uuid` and not as text with 36 characters.

## CODING MEDIUM
Create a table `voucher` with these rules: unique code regardless of upper and lower case; value between 1 and 500 euros in cents; valid until a day after the day of issue; either a percentage or a fixed value, but never both and never neither.
ANSWER: Two `check` constraints with names, a unique index on an expression, and `num_nonnulls` for "exactly one of the two".
WHY: `num_nonnulls` is specific to PostgreSQL. Elsewhere, `(percent is null) <> (cents is null)` does the same. A `check` is also fulfilled if its result is unknown, so `cents between 100 and 50000` permits NULL, which is what we need here.
EXAMPLE:
```sql
create table voucher (
    id          bigint generated always as identity primary key,
    code        text not null,
    percent     int  constraint percent_range check (percent between 1 and 100),
    cents       int  constraint value_range check (cents between 100 and 50000),
    issued_on   date not null default current_date,
    valid_until date not null,
    constraint one_kind check (num_nonnulls(percent, cents) = 1),
    constraint valid_after_issue check (valid_until > issued_on)
);
create unique index voucher_code on voucher (lower(code));

insert into voucher (code, cents, valid_until) values ('XMAS', 1000, current_date + 30);
insert into voucher (code, percent, valid_until) values ('xmas', 10, current_date + 30);      -- voucher_code
insert into voucher (code, valid_until) values ('A', current_date + 30);                      -- one_kind
insert into voucher (code, cents, valid_until) values ('B', 60000, current_date + 30);        -- value_range
insert into voucher (code, cents, valid_until) values ('C', 1000, current_date);              -- valid_after_issue
select code, cents from voucher;
```

## SCENARIO HARD
Deleting a single customer takes 90 seconds, although the row is found via the primary key. Several tables point to `customer`. What is the cause, and what do you do?
ANSWER: For each table with a foreign key to `customer`, the database must check whether rows still point to it. If the index on the foreign key column is missing there, it reads the complete table.
- Prove it: `explain (analyze) delete ...` in a transaction with `rollback`. At the end it shows the time per constraint, for example `Trigger for constraint orders_customer_id_fkey: time=88000`.
- Create the missing index: `create index concurrently` so that writing is not blocked.
- Search all foreign keys without an index with a query on `pg_constraint` and `pg_index`, since the problem is rarely the only one.
- Clarify whether customers should be deleted at all. Invoices must be kept. Often anonymising is right: replace name and address, and keep the row.
- For mass deletion: in portions.
WHY: PostgreSQL creates an index automatically for primary keys and `unique`, but not for foreign keys. With MySQL (InnoDB) this happens, which is why the problem surprises people who change.

# Subtopic: Database design › Indexes

# Lesson

## TEXT Big picture
A table with ten million rows is like a book without an index: whoever is looking for a word reads every page. An index is the list at the back of the book: sorted, with page numbers. The right one turns 4 seconds into half a millisecond, with a single line of SQL. The wrong one is never used, but costs time with every insertion and space in memory. So it is worth understanding how an index is built. This lesson shows the B-tree, the rule for the order of the columns, the other kinds of index in PostgreSQL, and how to recognise which are missing and which are superfluous.

## TEXT Level 1: Basics
Think of a telephone directory, sorted by surname and then first name. "Mehta" is found in seconds, "Mehta, Ada" too. But if you only know the first name Ada, sorting does not help, and you must read everything.

The same applies to an index over two columns: the order decides what it is good for. And with each new entry, the directory must be updated. Ten directories in different orders mean ten times this work.

## TABLE Key terms
| Term | Meaning | Example |
| B-tree | Sorted tree, the standard | Equality, ranges, order |
| Composite index | Several columns | (customer_id, booked_at) |
| Selectivity | How few rows match | Email high, status low |
| Covering index | Contains everything needed | include (seats) |
| Partial index | Only certain rows | where status = 'OPEN' |
| GIN | For many values per row | jsonb, full text |
| Sequential scan | Reads the whole table | Without an index |

## CODE First example
100,000 rows, the same query before and after. The plan shows the difference.
```sql
create table visit (id int primary key, customer_id int, seen_at timestamp, page text);
insert into visit select n, n % 5000, timestamp '2026-01-01' + n * interval '1 minute', 'home'
from generate_series(1, 100000) n;
analyze visit;

explain (costs off) select * from visit where customer_id = 42;
-- Seq Scan on visit
--   Filter: (customer_id = 42)

create index visit_customer on visit (customer_id);
explain (costs off) select * from visit where customer_id = 42;
-- Bitmap Heap Scan on visit
--   Recheck Cond: (customer_id = 42)
--   ->  Bitmap Index Scan on visit_customer
--         Index Cond: (customer_id = 42)
```

## STEPS Level 2: Working knowledge
Which columns?
1. Primary keys and unique already have an index.
2. Foreign keys: yes, for joins and deletions.
3. Columns in WHERE and ORDER BY of frequent queries.

Order in a composite index:
4. First the columns with equality, then the one with a range or sorting.
5. An index on (a, b) also serves queries only on a, but as a rule not those only on b.
6. So a further index on (a) alone is mostly superfluous.

When it is not used:
7. The query returns a large part of the table. Reading everything is then quicker.
8. A function or calculation on the column.
9. like with a wildcard at the front.
10. Different types, for example number compared with text.

In operation:
11. Create with create index concurrently, otherwise writing is blocked.
12. Check with explain whether it is used, with realistic data.

## DIAGRAM Search in a B-tree
Search 42 -> Root page : compare
Root page -> Inner page : right branch
Inner page -> Leaf page : sorted values
Leaf page -> Table row : pointer
Leaf page -> Next leaf : for ranges

## TEXT Level 3: Advanced
A B-tree is flat: with several hundred entries per page, four levels are enough for billions of rows. A search therefore costs a handful of page accesses, no matter how large the table is. The leaves are linked, and so ranges and sorting are quick too.

In PostgreSQL, the index points to the row in the table. If many rows are needed, the pointers are collected first and then read in the order of the table: bitmap scan. If all columns wanted are in the index, access to the table can be omitted: index only scan. This only works well if the visibility map is up to date, so autovacuum must keep up.

In MySQL with InnoDB, the table itself is sorted by the primary key. Other indexes contain the primary key as a pointer. A long key makes all indexes larger there.

Writing: each insertion changes all indexes. With an UPDATE, PostgreSQL can leave the indexes unchanged if no indexed column changes and there is space on the page. This is called a HOT update. An index on a constantly changing column destroys this advantage.

Other kinds: GIN for jsonb, arrays and full text. GiST for periods and geometry. BRIN for very large tables whose rows are physically sorted, such as logs by time: tiny, but coarse. Hash only for equality, rarely worthwhile.

Expression indexes store the result of a function, such as lower(email). They are only used if the query contains exactly this expression.

## CODE Production example
Three specialised indexes: covering, partial and on an expression. Each one is smaller or more useful than a simple one.
```sql
create table orders (id int primary key, customer_id int not null, status text not null,
                     created_at timestamp not null, cents int not null, email text not null);
insert into orders
select n, n % 2000, case when n % 100 = 0 then 'OPEN' else 'DONE' end,
       timestamp '2026-01-01' + n * interval '1 minute', n % 900, 'User' || n || '@example.com'
from generate_series(1, 200000) n;

create index orders_customer_time on orders (customer_id, created_at desc) include (cents);  -- covering
create index orders_open on orders (created_at) where status = 'OPEN';                       -- partial
create index orders_email on orders (lower(email));                                          -- expression
vacuum analyze orders;

explain (costs off) select created_at, cents from orders where customer_id = 7 order by created_at desc limit 5;
-- Limit
--   ->  Index Only Scan using orders_customer_time on orders
--         Index Cond: (customer_id = 7)

explain (costs off) select id from orders where status = 'OPEN' order by created_at limit 10;
-- Limit
--   ->  Index Scan using orders_open on orders

select pg_relation_size('orders_open') * 20 < pg_relation_size('orders_pkey') as much_smaller;
-- t
```

## TABLE This or that
| Situation | Use | Reason |
| Equality, range, sorting | B-tree | Standard |
| Only a few rows interesting | Partial index | Small, few updates |
| Search in jsonb or text | GIN | Many values per row |
| Huge log table by time | BRIN | A few kilobytes |
| Hardly ever read table | No index | Only costs |

## TEXT Level 4: Architect
Indexes are derived from queries and not from tables. Collect the ten most frequent and the ten slowest with pg_stat_statements, and design a few that serve several of them.

Each index has running costs. Check with pg_stat_user_indexes which are never used, also on the replicas, since they are counted separately. Before deleting, make sure that it does not enforce uniqueness.

In a team, a rule helps: a new query on a large table is only approved with its plan. This is quicker than the search for the cause in production.

## TEXT A design decision
A table with 80 million orders has 14 indexes, and insertions are too slow. Option one: faster disks. Option two: partition the table. Option three: clear up the indexes.

The statistics show five that have not been used for months, and three that are the beginning of a longer one. The team chooses option three. Afterwards, six remain. Partitioning would not have reduced the number of indexes per row.

## LIST Common mistakes
- One index per column. Many, but none fits. Composite according to the query.
- Range column first. The rest filters little. Equality first.
- Creating without concurrently. Writing blocked. concurrently.
- Tested with ten rows. Planner reads everything. Realistic amounts.
- Never deleting any. Writing gets slower. Check usage.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is an index? | Sorted, faster reading, slower writing |
| Working | Which column first? | Equality, then range |
| Advanced | What is an index only scan? | All columns, visibility |
| Architect | How do you decide on indexes? | Queries, statistics, costs |

## LIST Remember
- Sorted like a telephone directory.
- Equality before range.
- Every index costs when writing.
- Partial and covering indexes save a lot.
- The plan shows the truth.

# Questions

## MULTIPLE_CHOICE HARD
There is an index on `(customer_id, status, created_at)`. For which query can it be used least well?
OPTIONS:
( ) `where customer_id = 7 and status = 'OPEN' order by created_at`
( ) `where customer_id = 7`
( ) `where customer_id = 7 and created_at > '2026-12-01'`
(*) `where status = 'OPEN' and created_at > '2026-12-01'`
ANSWER: Without the first column, the matching entries are scattered over the entire index. The others can all begin with `customer_id`; in the third, the time can still be checked within the index, although it is not a continuous range.
WHY: Since version 18, PostgreSQL can jump over a missing first column if it has few different values (skip scan). With thousands of customers, this does not help. The rule "leading columns first" remains.

## THEORY MEDIUM
Why does the planner often decide on reading the whole table although there is an index on the column? Name three legitimate reasons.
ANSWER: First, the query returns a large share of the rows: jumping between index and table for 40 percent of the rows is more expensive than reading sequentially. Second, the table is so small that it fits into a few pages. Third, the condition does not fit the index, for example because of a function on the column or a wildcard at the beginning.
WHY: None of these is an error of the planner. An actual error would be wrong statistics: if it estimates 500,000 rows and gets 5, `analyze` helps. Switching off sequential scans is for investigation and not for operation.

## THEORY HARD
What is a HOT update in PostgreSQL, and what does it have to do with the choice of indexes?
ANSWER: An UPDATE creates a new version of the row. Normally, a new entry is then needed in every index. If no indexed column has changed and there is still space on the same page, the old version points to the new one, and the indexes remain unchanged. This is called heap-only tuple, HOT for short. An index on a frequently changed column, such as `last_seen_at`, prevents this for each of these updates.
WHY: So such an index costs far more than its own upkeep. `n_tup_hot_upd` in `pg_stat_user_tables` shows the share. With `fillfactor = 80`, space is left on every page for new versions.

## CODING MEDIUM
These two queries run very often on an `orders` table with 50 million rows, of which about 0.1 percent are `OPEN`. Create suitable indexes and justify them.
```sql
select id, created_at from orders where customer_id = ? order by created_at desc limit 20;
select id from orders where status = 'OPEN' and created_at < now() - interval '1 hour';
```
ANSWER: For the first, `(customer_id, created_at desc)`: equality first, then the sorting, so that only 20 entries are read. For the second, a partial index on `created_at` only for open orders, which contains 50,000 instead of 50 million entries.
WHY: An index on `status` alone would contain 99.9 percent useless entries. The partial index is only used if the query contains the condition literally; with a parameter `status = ?`, the planner may not be able to prove it. `concurrently` avoids blocking writes and must not run within a transaction, which has to be set in Flyway.
EXAMPLE:
```sql
create table orders (id int primary key, customer_id int, status text, created_at timestamptz);

create index concurrently orders_customer_newest on orders (customer_id, created_at desc);
create index concurrently orders_open_since on orders (created_at) where status = 'OPEN';

select indexname from pg_indexes where tablename = 'orders' order by indexname;
```

## CODE_OUTPUT MEDIUM
Which of the two queries can use the index, and what do both return?
```sql
create table app_user (id int primary key, email text);
create index user_email on app_user (lower(email));
insert into app_user values (1, 'Ada@example.com'), (2, 'ben@example.com');

select id from app_user where email = 'ada@example.com';        -- A
select id from app_user where lower(email) = 'ada@example.com'; -- B
```
ANSWER: A returns no rows and cannot use the index. B returns `1` and can use it, since the expression matches exactly that of the index.
WHY: An expression index only contains the results of the expression. With only two rows, the planner would read the whole table anyway. As a `unique` index on `lower(email)`, it would also prevent two accounts whose addresses differ only in upper and lower case.

## SCENARIO HARD
After a colleague has created an index in production, all orders fail for 6 minutes with timeouts. Later you see an index marked as `INVALID` in the table. What happened, and how do you do it properly?
ANSWER: Two attempts, two problems. A normal `create index` blocks all writing until it is finished. The second attempt with `concurrently` was then probably cancelled and left behind an invalid index: it is not used for reading but may be updated with each insertion.
- Clear up: `drop index concurrently <name>`. Find invalid ones with `select indexrelid::regclass from pg_index where not indisvalid`.
- Create it again with `create index concurrently`. It takes longer, since the table is read twice and it waits for old transactions.
- Before that, look for long-running transactions, as they hold it up.
- Set `lock_timeout` to a few seconds, so that a waiting command does not queue up everything behind it.
- In Flyway: a migration of its own without a transaction.
- Check at the end whether it is valid and used.
WHY: Even commands that only need a brief lock can cause a queue if they wait behind a long query. All that come later wait behind them. That is why `lock_timeout` belongs in every migration.
