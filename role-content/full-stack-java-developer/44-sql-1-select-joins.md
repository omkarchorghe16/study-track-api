# Topic: SQL and Databases

# Lesson

## TEXT Big picture
Almost every application you will work on keeps its data in a database, and most of them in a relational one. The Java code is rewritten every few years, but the data stays. If a query is slow, a faster server rarely helps, while a better query or an index often makes it a hundred times quicker. If the tables are badly designed, every new feature is hard work. And if two people buy the last seat at the same moment, the database decides whether this ends well. This topic takes you from the first SELECT to locks, execution plans, replication and the question of when a different kind of database is the better choice.

## TEXT Level 1: Basics
Think of the filing cabinet in the office of a cinema. There is a drawer for films, one for showings, one for customers and one for bookings. A booking does not repeat the address of the customer, it only says "customer 2". If the address changes, it is corrected in exactly one place.

SQL is the language in which you ask the archivist. You say what you want, for example "all showings today with free seats", but not in which drawer to begin. The archivist decides on this, and usually does it well.

## TABLE Key terms
| Term | Meaning | Example |
| Table | Rows of the same kind | booking |
| Primary key | Identifies a row | booking.id |
| Foreign key | Points to a row in another table | booking.customer_id |
| Query | Describes the result wanted | SELECT ... FROM |
| Index | Sorted access path | On starts_at |
| Transaction | Several changes, all or none | Pay and book |
| Execution plan | How the database does it | Index scan |

## CODE First example
The four tables that all lessons of this topic use. You can run this in any empty PostgreSQL database.
```sql
create table film (id int primary key, title text not null, genre text, minutes int not null);
create table showing (id int primary key, film_id int not null references film, hall int not null,
                      starts_at timestamp not null, price_cents int not null);
create table customer (id int primary key, name text not null, city text);
create table booking (id int primary key, showing_id int not null references showing,
                      customer_id int not null references customer, seats int not null, status text not null);

insert into film values (1, 'Up', 'family', 96), (2, 'Heat', 'crime', 170),
                        (3, 'Alien', 'horror', 117), (4, 'Brazil', null, 132);
insert into showing values (10, 1, 1, '2026-12-30 16:00', 800), (11, 2, 2, '2026-12-30 20:00', 1200),
                           (12, 3, 1, '2026-12-30 22:30', 1200), (13, 1, 1, '2026-12-31 16:00', 800);
insert into customer values (1, 'Ada', 'Pune'), (2, 'Ben', 'Mumbai'), (3, 'Cleo', null);
insert into booking values (100, 10, 1, 2, 'PAID'), (101, 11, 1, 1, 'PAID'),
                           (102, 11, 2, 4, 'CANCELLED'), (103, 13, 2, 3, 'PAID');

select f.title, sum(b.seats) as seats
from booking b
join showing s on s.id = b.showing_id
join film f on f.id = s.film_id
where b.status = 'PAID'
group by f.title
order by seats desc;
-- Up   | 5
-- Heat | 1
```

## STEPS Level 2: Working knowledge
How to proceed with a task that needs data:
1. Say in one sentence what one row of the result stands for: "one row per film".
2. Find the tables and how they are connected. Draw it if there are more than three.
3. Write the query step by step: first FROM and JOIN, then WHERE, then GROUP BY, and SELECT last.
4. Check the number of rows after each join. If it suddenly grows, a row is matched several times.
5. Try the special cases: nothing found, NULL, the same value twice.
6. Look at the plan with EXPLAIN, with realistic amounts of data.
7. Only then put it into the Java code, always with parameters and never by joining text together.

For changes:
8. Put the condition into the UPDATE itself, instead of reading first and writing afterwards.
9. Keep transactions short, without calls to other systems in between.

## DIAGRAM The tables of the cinema
Film -> Showing : is shown
Showing -> Booking : is booked
Customer -> Booking : books

## TEXT Level 3: Advanced
A database promises more than storing. Constraints ensure that invalid data never gets in, no matter which program writes. Transactions ensure that half-finished changes are never seen. The log ensures that what has been confirmed survives a power failure. Whoever rebuilds this in Java usually forgets a case.

Between the text of a query and its result lies the planner. It knows statistics about the data and estimates which way is cheapest. The same query can therefore take a completely different way with ten rows than with ten million. This is why tests with small tables say nothing about speed.

Databases differ. The core of SQL is the same everywhere, but locks, isolation, data types and functions are not. The examples here are for PostgreSQL. Where MySQL or Oracle behave differently in a way that matters, the lessons say so.

Object-relational mappers such as Hibernate write simple statements for you. They do not free you from understanding them: the most frequent performance problem in Java applications is hundreds of small queries that nobody wrote consciously.

## CODE Production example
A booking that is safe with many simultaneous buyers. The condition is part of the change, so no two people can get the last seat. One statement, no gap between checking and writing.
```sql
create table seat_stock (showing_id int primary key references showing,
                         free int not null check (free >= 0));
insert into seat_stock values (12, 3);

-- changes one row if enough seats are free, otherwise none
update seat_stock set free = free - 2 where showing_id = 12 and free >= 2;   -- UPDATE 1
update seat_stock set free = free - 2 where showing_id = 12 and free >= 2;   -- UPDATE 0, sold out

select free from seat_stock where showing_id = 12;
-- 1
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| How do I get the right rows? | SQL fundamentals |
| How do I divide the data into tables? | Database design |
| What happens with simultaneous changes? | Transactions |
| Why is this query slow? | Query optimization |
| When do I need no relational database? | NoSQL basics |
| How does Java talk to it? | JPA, Connection pooling |
| How do I change tables in production? | Database migrations |
| What if one server is not enough? | Replication and partitioning |

## TEXT Level 4: Architect
The choice of database is one of the decisions that are the most expensive to change. Begin with a relational one unless there is a clear reason not to. PostgreSQL also copes with documents, full text and queues, up to sizes that most companies never reach. Each additional kind of database needs backups, monitoring and people who know it.

More important than the product is who owns the data. If two services write to the same tables, neither can change them. Give each service its own tables and let others ask through an interface.

Plan for the end from the beginning: how long are data kept, how are they deleted, how long does a restore take? A backup that nobody has ever restored is only a hope.

## TEXT A design decision
A cinema chain wants evaluations over five years of bookings. They run on the same database as the sales and slow it down in the evening. Option one: a bigger server. Option two: a read replica for the evaluations. Option three: a separate data warehouse.

A bigger server only postpones the problem. A warehouse needs new pipelines and knowledge. With about 20 million rows, the team chooses option two: the replica needs no changes to the tables, and evaluations may be some seconds behind.

## LIST Common mistakes
- Joining text to SQL. SQL injection. Always parameters.
- Testing with ten rows. Slow in production. Realistic amounts.
- Read, check in Java, write. Sold twice. Condition in the UPDATE.
- No constraints. Invalid data after two years. Rules in the table.
- Backup never restored. Unusable when needed. Practise it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a relational database? | Tables, keys, SQL |
| Working | How do you write a query step by step? | Row meaning, joins, check |
| Advanced | Why is the same query slow today? | Statistics, plan, amount |
| Architect | Which database for this system? | Requirements, operation, ownership |

## LIST Remember
- Say what one row of the result means.
- Describe what you want, not how.
- Constraints protect better than code.
- Measure with realistic data.
- Relational first, others with a reason.

# Subtopic: SQL fundamentals

# Lesson

## TEXT Big picture
With SQL you describe a result, and the database finds the way to it. This is unfamiliar for people who think in loops, and it is the reason why a query of ten lines can replace a hundred lines of Java. The language is over 50 years old and still the shortest way to answer questions about data. Whoever masters it moves less data over the network, writes less code and finds errors faster. This group covers the tools in the order in which you need them: choosing rows, connecting tables, summarising, dividing a query into steps, and calculating over neighbouring rows without losing them.

## TEXT Level 1: Basics
Imagine an assistant with a stack of index cards. "Take the showings, put the right film card with each, sort out everything from yesterday, make one pile per film, count each pile, and show me the three largest." This is a complete SQL query.

It is important that each step again results in a table. For this reason, steps can be combined as you like, and the result of a query can itself be queried.

## TABLE Key terms
| Clause | Task | Example |
| FROM, JOIN | Which tables, how connected | booking join showing |
| WHERE | Which rows | status = 'PAID' |
| GROUP BY | One row per group | film_id |
| HAVING | Which groups | sum(seats) greater than 3 |
| SELECT | Which columns | title, sum(seats) |
| ORDER BY | Order | seats desc |
| LIMIT | How many | 10 |

## CODE First example
All clauses together. They are written in this order but evaluated in a different one.
```sql
select s.hall, count(*) as bookings, sum(b.seats) as seats   -- 5. columns
from booking b                                               -- 1. tables
join showing s on s.id = b.showing_id
where b.status = 'PAID'                                      -- 2. rows
group by s.hall                                              -- 3. groups
having sum(b.seats) > 0                                      -- 4. which groups
order by seats desc                                          -- 6. order
limit 5;                                                     -- 7. number
-- 1 | 2 | 5
-- 2 | 1 | 1
```

## STEPS Level 2: Working knowledge
The logical order of evaluation explains most error messages:
1. FROM and JOIN form the rows.
2. WHERE keeps those that match. Here, aliases from SELECT and sums are not known yet.
3. GROUP BY forms groups. From here on, only group columns and aggregates exist.
4. HAVING keeps groups.
5. SELECT calculates the columns, including window functions.
6. DISTINCT removes duplicates.
7. ORDER BY sorts. It may use aliases.
8. LIMIT cuts off.

Changing data:
9. INSERT, UPDATE and DELETE work with sets too. One statement for a thousand rows is much faster than a thousand statements.
10. RETURNING delivers the changed rows, which saves a second query.
11. Before a DELETE, run a SELECT with the same WHERE.

## DIAGRAM Logical order of evaluation
FROM and JOIN -> WHERE : all rows
WHERE -> GROUP BY : matching rows
GROUP BY -> HAVING : groups
HAVING -> SELECT : matching groups
SELECT -> ORDER BY : columns
ORDER BY -> LIMIT : sorted rows

## TEXT Level 3: Advanced
NULL means "unknown", not "empty" and not zero. Comparing with it results in neither true nor false but again in unknown, and WHERE only keeps what is true. So a condition city other than Pune also removes customers without a city. Use is distinct from if NULL is to count as a value of its own.

SQL works with bags and not with sets: duplicates remain unless you remove them. UNION removes them and has to sort or hash for this. UNION ALL simply appends and is the better choice if there cannot be any duplicates.

Without ORDER BY there is no order. It often looks as if there were one, until the table grows, a parallel plan is chosen or a row is updated.

The database may rearrange the query as long as the result is the same. Whether you write a join or a subquery with EXISTS often makes no difference to the plan. Write what is easiest to read, and look at the plan if it is too slow.

MERGE and INSERT ... ON CONFLICT combine "insert or update" in one statement. Doing this with a query beforehand is an error waiting for the second user.

## CODE Production example
Insert or update in one step, and return what was done. This is safe even if two requests arrive at the same time.
```sql
create table daily_sales (day date, film_id int references film, seats int not null,
                          primary key (day, film_id));

insert into daily_sales (day, film_id, seats)
select s.starts_at::date, s.film_id, sum(b.seats)
from booking b
join showing s on s.id = b.showing_id
where b.status = 'PAID'
group by s.starts_at::date, s.film_id
on conflict (day, film_id) do update set seats = excluded.seats
returning day, film_id, seats;
-- one row each for (2026-12-30, 1, 2), (2026-12-30, 2, 1) and (2026-12-31, 1, 3)
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| How do I filter, sort and page? | SELECT, WHERE and ORDER BY |
| How do I connect tables? | Joins |
| How do I count and add per group? | GROUP BY and HAVING |
| How do I divide a large query? | Subqueries and CTEs |
| Rank, running total, previous row? | Window functions |

## TEXT Level 4: Architect
Decide where calculations take place. Filtering, joining and adding belong in the database, as the data is there. Formatting, texts and calls to other systems belong in the application. If a Java method loads 50,000 rows to show one sum, the boundary is in the wrong place.

Treat SQL as code. It belongs in version control, is reviewed and is tested against the same database product that runs in production. H2 in a compatibility mode is not PostgreSQL: locks, types and functions differ.

For large evaluations, views give complicated queries a name. If they are stacked three deep, however, nobody knows any more what is executed.

## TEXT A design decision
A report needs revenue per film and month. Option one: load all bookings and calculate with streams. Option two: one SQL query. Option three: a materialized view that is refreshed every night.

With two million bookings, option one transfers hundreds of megabytes. The query takes about two seconds and is called ten times a day. The team chooses option two. The view would only be worth it if the report were called constantly.

## LIST Common mistakes
- Comparing with = null. Never true. is null.
- Relying on an order without ORDER BY. Changes one day. Always state it.
- select * in the application. Breaks and loads too much. Name columns.
- Loop with single queries. Thousands of round trips. One query.
- UPDATE without WHERE. All rows changed. SELECT first, transaction.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | In which order is a query evaluated? | FROM to LIMIT |
| Working | Why is an alias unknown in WHERE? | SELECT comes later |
| Advanced | What does NULL do in comparisons? | Unknown, three values |
| Architect | Calculate in SQL or in Java? | Where the data is |

## LIST Remember
- Each step results in a table.
- FROM comes first, SELECT late.
- NULL is unknown.
- No order without ORDER BY.
- Think in sets, not in loops.

# Subtopic: SQL fundamentals › SELECT, WHERE and ORDER BY

# Lesson

## TEXT Big picture
Choosing rows sounds like the simplest part of SQL, and it is here that the quietest errors occur. A customer without a city is missing from the list, since NULL does not match any condition. Page 3 shows a film that was already on page 2, since the sorting was not unique. A search is slow because a function in the condition prevents the use of the index. None of these produce an error message. This lesson shows how conditions work exactly, how to compare periods properly, how to page through large results, and how to write conditions so that the database can use an index.

## TEXT Level 1: Basics
Think of the notice board in the foyer. Out of all the showings, you want only those of today: this is WHERE. You are interested in the title and time, not in the hall technician: this is SELECT. And they should be sorted by time: this is ORDER BY.

If two showings begin at the same time, the order between them is open. If you want to be certain, name a second criterion, such as the hall.

## TABLE Key terms
| Term | Meaning | Example |
| Predicate | Condition that is true, false or unknown | price_cents = 800 |
| NULL | Value unknown | genre of Brazil |
| Half-open range | From inclusive, to exclusive | Whole day |
| Offset paging | Skip n rows | offset 40 |
| Keyset paging | Continue after the last row | Time and id |
| Sargable | Condition can use an index | Column stands alone |

## CODE First example
The showings of one day, with a half-open range and a unique order.
```sql
select id, hall, starts_at
from showing
where starts_at >= date '2026-12-30'
  and starts_at <  date '2026-12-31'      -- not: <= '2026-12-30 23:59:59'
  and price_cents between 1000 and 1500   -- between includes both ends
order by starts_at, id;
-- 11 | 2 | 2026-12-30 20:00:00
-- 12 | 1 | 2026-12-30 22:30:00
```

## STEPS Level 2: Working knowledge
Conditions:
1. AND binds more strongly than OR. Put brackets round OR.
2. For several values: in ('PAID', 'USED').
3. For NULL: is null, is not null.
4. For text: like 'He%', and in PostgreSQL ilike without regard to upper and lower case.
5. For periods: greater than or equal to the start, less than the end.

Sorting:
6. Name as many columns as needed for the order to be unique, and finally the id.
7. NULL values stand at the end in PostgreSQL when ascending. This is changed with nulls first.

Paging:
8. Small lists: limit and offset.
9. Large lists or endless scrolling: remember the last row and continue after it.

From Java:
10. Values always as parameters. Column names for sorting cannot be parameters, so check them against a fixed list.

## DIAGRAM Two ways of paging
Page 1000 wanted -> Offset : skip rows
Offset -> Slow : reads all before
Page 1000 wanted -> Keyset : after last row
Keyset -> Index : jumps there
Index -> Fast : reads one page

## TEXT Level 3: Advanced
Three-valued logic has a trap with NOT IN. If the list contains a NULL, the condition is never true, since "is not unknown" is unknown. The result is empty without a message. NOT EXISTS does not have this problem.

A function on a column prevents the use of a normal index: starts_at::date = '2026-12-30' must calculate for each row. Written as a range, the column stands alone, and the index is used. The same applies to lower(name), unless there is an index on exactly this expression.

Offset reads and discards all skipped rows. In addition, pages shift if something is inserted in the meantime: rows appear twice or not at all. Keyset paging avoids both. For it, PostgreSQL compares whole rows: (starts_at, id) greater than (x, y). The price: you cannot jump to page 50.

Sorting text depends on the collation of the database. After an upgrade of the operating system it can change, which even damages indexes on text. PostgreSQL warns of this.

DISTINCT is often a sign that a join produces too many rows. Look for the cause before you remove duplicates.

DISTINCT ON in PostgreSQL returns the first row per group in the order given, for example the next showing per film.

## CODE Production example
Keyset paging and optional filters. The parameters are written as literals here, in Java they would be question marks.
```sql
create index showing_time on showing (starts_at, id);

-- first page
select id, starts_at from showing order by starts_at, id limit 2;
-- 10 | 2026-12-30 16:00:00
-- 11 | 2026-12-30 20:00:00

-- next page: after the last row of the previous one
select id, starts_at from showing
where (starts_at, id) > (timestamp '2026-12-30 20:00', 11)
order by starts_at, id limit 2;
-- 12 | 2026-12-30 22:30:00
-- 13 | 2026-12-31 16:00:00

-- next showing per film
select distinct on (film_id) film_id, id, starts_at
from showing
order by film_id, starts_at, id;
-- 1 | 10 | 2026-12-30 16:00:00
-- 2 | 11 | 2026-12-30 20:00:00
-- 3 | 12 | 2026-12-30 22:30:00
```

## TABLE This or that
| Situation | Use | Reason |
| A few hundred rows, page numbers | OFFSET | Simple, jumping possible |
| Endless scrolling, export | Keyset | Constant speed, no gaps |
| Not contained in another table | NOT EXISTS | Safe with NULL |
| Values from a fixed, short list | IN | Readable |
| Search in long texts | Full text index | like '%x%' reads everything |

## TEXT Level 4: Architect
Every list needs an upper limit. An endpoint without LIMIT works until one customer has 200,000 bookings. Set a maximum on the server, whatever the client asks for.

Think about whether an exact total number is needed. "Page 1 of 8,312" requires counting all matches with every call, which is often more expensive than the page itself. "More available" can be determined by loading one row more than displayed.

Free combinations of filters are difficult to support with indexes. Find out which two or three are really used, and optimise these. If users want to search everything at once, a search engine is a better choice.

## TEXT A design decision
An export delivers all bookings of a year, 3 million rows, via a REST interface with pages. With offset, the last pages take 9 seconds. Option one: an index. Option two: keyset paging. Option three: produce a file at night.

An index does not help, since offset still has to count off the rows. The team chooses option two: the client receives a marker for the next page. A file would be right if only one partner fetched the data once a day.

## LIST Common mistakes
- NOT IN with NULL. Empty result. NOT EXISTS.
- between for days with a time. Last day missing. Half-open range.
- Function on the column. No index. Rewrite the condition.
- Sorting not unique. Rows twice when paging. Append the id.
- OR without brackets. Too many rows. Brackets.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you find missing values? | is null |
| Working | How do you filter a day? | Half-open range |
| Advanced | Why is OFFSET slow? | Reads skipped rows, keyset |
| Architect | How do you design a list endpoint? | Limit, marker, total number |

## LIST Remember
- NULL matches no comparison.
- Periods: from inclusive, to exclusive.
- Order must be unique.
- Column alone on one side.
- Every list has a limit.

# Questions

## CODE_OUTPUT HARD
What does the last query return?
```sql
create table customer (id int, name text, city text);
insert into customer values (1, 'Ada', 'Pune'), (2, 'Ben', 'Mumbai'), (3, 'Cleo', null);
create table closed_city (city text);
insert into closed_city values ('Mumbai'), (null);

select name from customer where city not in (select city from closed_city);
```
ANSWER: No rows at all. For Ada, the condition is "Pune is not Mumbai and Pune is not NULL". The second part is unknown, so the whole condition is unknown, and WHERE only keeps true. The same happens for every customer.
WHY: One single NULL in the list empties the result, and there is no error message. `not exists (select 1 from closed_city c where c.city = customer.city)` returns Ada and Cleo. In addition, `not null` on the column would have prevented the problem.

## MULTIPLE_CHOICE MEDIUM
Bookings have a column `booked_at timestamp`. Which condition finds exactly the bookings of December 2026 and can use an index on `booked_at`?
OPTIONS:
( ) `extract(month from booked_at) = 12 and extract(year from booked_at) = 2026`
( ) `booked_at between '2026-12-01' and '2026-12-31'`
(*) `booked_at >= '2026-12-01' and booked_at < '2027-01-01'`
( ) `to_char(booked_at, 'YYYY-MM') = '2026-12'`
ANSWER: The half-open range is correct and leaves the column alone, so that the index can be used.
WHY: The variants with `extract` and `to_char` are correct but calculate for each row. `between` ends on 31 December at 00:00 and so loses nearly the whole last day.

## THEORY HARD
Explain keyset paging: how does it work, what does it need, and what can it not do?
ANSWER: Instead of skipping rows, the client passes on the sort values of the last row it has received. The query continues with `where (starts_at, id) > (?, ?) order by starts_at, id limit 50`. It needs a unique order and an index in the same order. Then each page is equally fast, and insertions in between do not shift anything. It cannot jump to any page, and changing the sort order requires starting again.
WHY: With `offset 100000 limit 50`, the database reads 100,050 rows and throws away 100,000. In an API, pass on the marker as an opaque text so that the sort columns can be changed later.

## CODING MEDIUM
Write a query for PostgreSQL that returns all customers whose city is not Pune, including those for whom no city is known. Then sort them so that those without a city come first, and by name within the same city.
ANSWER: `is distinct from` treats NULL as an ordinary value. `nulls first` puts the unknown ones at the beginning.
WHY: `city <> 'Pune'` would omit customers without a city. `city <> 'Pune' or city is null` does the same as `is distinct from` and works in every database.
EXAMPLE:
```sql
select name, city
from customer
where city is distinct from 'Pune'
order by city nulls first, name;
```

## SCENARIO MEDIUM
In the list of bookings, customers report that some entries appear on two pages, and others never. The query is `select ... order by status limit 20 offset ?`. What is the cause, and how do you solve it?
ANSWER: `status` has only a few different values. Within the same status, the order is undefined, and the database may return it differently for each query, for example because it uses another plan for a larger offset.
- Immediately: make the order unique: `order by status, booked_at desc, id`.
- A test that goes through all pages with many equal values and checks that each id occurs exactly once.
- Consider that even with a unique order, new bookings shift the pages between two calls. If this matters, use keyset paging.
- Create an index that matches the order if the list is called often.
WHY: The error is hard to find, as it does not occur with little test data. The rule is simple: with paging, the last sort column is always unique.

# Subtopic: SQL fundamentals › Joins

# Lesson

## TEXT Big picture
In a well-designed database, each piece of information stands in exactly one place. The film title is with the film, the time with the showing, the name with the customer. To print a ticket, they have to be put together again: this is what a join does. The idea is simple, but wrong joins are behind many wrong reports: revenue that is suddenly three times as high, customers who disappear although a LEFT JOIN was used. This lesson shows how a join really works, how to recognise when rows multiply, and what the database does internally so that connecting millions of rows is quick.

## TEXT Level 1: Basics
Take two stacks of cards: showings and films. For each showing, look for the film with the same number, and put the two cards next to each other. This is an inner join. Films that are never shown do not appear.

If you want to see all films, even those without a showing, you begin with the films and leave the place next to them empty if nothing matches. This is a left join, and the empty place is NULL.

If a film has two showings, its card appears twice. This is not an error but the principle.

## TABLE Key terms
| Term | Meaning | Example |
| INNER JOIN | Only matching pairs | Bookings with customer |
| LEFT JOIN | All on the left, gaps as NULL | Films without showing |
| CROSS JOIN | Every combination | Rows times seats |
| Self join | Table with itself | Employee and manager |
| Semi join | Exists at least one? | EXISTS |
| Anti join | Exists none? | NOT EXISTS |
| Fan-out | Rows multiply | One to many |

## CODE First example
All films with the number of their showings, including those that are not shown.
```sql
select f.title, count(s.id) as showings       -- count(*) would return 1 for Brazil
from film f
left join showing s on s.film_id = f.id
group by f.id, f.title
order by showings desc, f.title;
-- Up     | 2
-- Alien  | 1
-- Heat   | 1
-- Brazil | 0
```

## STEPS Level 2: Working knowledge
1. Begin with the table for which one row of the result stands.
2. Connect via keys: foreign key to primary key.
3. Do rows have to be kept if nothing matches? Then LEFT JOIN.
4. Put conditions on the right table of a LEFT JOIN into ON. In WHERE, they turn it back into an inner join.
5. Only want to know whether something exists? EXISTS instead of a join, so rows do not multiply.
6. Looking for something without a counterpart? NOT EXISTS.
7. Two one-to-many relations at the same time multiply each other. Add up each on its own first, then join.

Checking:
8. Compare the number of rows before and after each join.
9. If DISTINCT seems necessary, one of the joins is probably wrong.

Always write JOIN with ON. The old form with commas in FROM makes a forgotten condition into a cross join without a message.

## DIAGRAM Which join do I need
Two tables -> Need columns of both : yes
Two tables -> EXISTS : only a check
Need columns of both -> INNER JOIN : only pairs
Need columns of both -> LEFT JOIN : keep all left
EXISTS -> NOT EXISTS : none wanted

## TEXT Level 3: Advanced
The database knows three ways of carrying out a join. Nested loop: for each row on the left, look on the right, quick with few rows and an index. Hash join: read the smaller table into a hash table, then go through the larger one, good for large amounts and equality. Merge join: both sides sorted and gone through in parallel, good if they come sorted from an index. The planner chooses on the basis of its estimates. A nested loop chosen for estimated 5 but actually 500,000 rows is a classic cause of slow queries.

An index on the foreign key column is not created automatically in PostgreSQL. Without it, each deletion of a film has to go through all showings, and joins from the film to its showings read the whole table.

Fan-out falsifies sums. If a booking has two payments and three tickets, a join over all of them gives six rows, and sum(amount) is three times too high. count(distinct ...) saves the number but not the sum.

A LATERAL join lets the right side refer to the left row. So "the three latest bookings per customer" is possible in a single query and uses the index per customer.

USING and NATURAL JOIN are shorter, but NATURAL connects all columns of the same name. A new column created_at in both tables silently changes the result. Do not use it.

## CODE Production example
Two one-to-many relations correctly added up, and the latest booking per customer with LATERAL.
```sql
create table payment (id int primary key, booking_id int not null references booking, cents int not null);
insert into payment values (1, 100, 1000), (2, 100, 600), (3, 101, 1200);
create table snack (id int primary key, booking_id int not null references booking, cents int not null);
insert into snack values (1, 100, 450), (2, 100, 300), (3, 100, 250);

-- each relation is added up on its own, so nothing multiplies
select b.id, coalesce(p.paid, 0) as paid, coalesce(k.snacks, 0) as snacks
from booking b
left join (select booking_id, sum(cents) as paid from payment group by booking_id) p on p.booking_id = b.id
left join (select booking_id, sum(cents) as snacks from snack group by booking_id) k on k.booking_id = b.id
where b.status = 'PAID'
order by b.id;
-- 100 | 1600 | 1000
-- 101 | 1200 |    0
-- 103 |    0 |    0

select c.name, last.id as last_booking
from customer c
left join lateral (select b.id from booking b where b.customer_id = c.id
                   order by b.id desc limit 1) last on true
order by c.name;
-- Ada  | 101
-- Ben  | 103
-- Cleo |
```

## TABLE This or that
| Situation | Use | Reason |
| Customers with at least one booking | EXISTS | No duplicates |
| Customers without a booking | NOT EXISTS | Safe with NULL |
| Report with gaps | LEFT JOIN | Zero remains visible |
| Top n per group | LATERAL or window function | Few groups or many |
| Several sums | Add up first, then join | No fan-out |

## TEXT Level 4: Architect
Many joins are not a problem in themselves. With suitable indexes, ten tables are often read in milliseconds. What is expensive are large intermediate results. The question is therefore not "how many joins" but "how many rows flow through them".

As soon as data is distributed among services, joins between them are no longer possible. The alternatives are a query per service and putting together in the application, or a copy of the data required, kept up to date by events. Take this price into account before a system is divided up.

For evaluations, a simpler model with one fact table and a few dimension tables can be worthwhile. There, joins are always the same, and tools can generate them.

## TEXT A design decision
A page shows 50 customers, each with number of bookings, revenue and last visit. Option one: 50 customers, then three queries per customer. Option two: one query with sums in subqueries. Option three: columns in the customer table that are updated with each booking.

Option one means 151 queries. Option three is quick when reading but can become wrong. The team chooses option two. With an index on booking.customer_id, only the bookings of the 50 customers are read.

## LIST Common mistakes
- Condition on the right table in WHERE. LEFT becomes INNER. Put it in ON.
- Two one-to-many joins. Sums too high. Add up beforehand.
- count(*) with LEFT JOIN. 1 instead of 0. count(right.id).
- DISTINCT as a plaster. Error remains. Check the join.
- No index on the foreign key. Slow. Create it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | INNER or LEFT? | What happens without a match |
| Working | How do you find customers without bookings? | NOT EXISTS, IS NULL |
| Advanced | Which join algorithms are there? | Nested loop, hash, merge |
| Architect | Joins across services? | Copy, composition, price |

## LIST Remember
- What does one row stand for?
- ON for the right side, WHERE for the result.
- Rows multiply: check the number.
- EXISTS for yes or no.
- Index the foreign keys.

# Questions

## CODE_OUTPUT MEDIUM
What do the two queries return?
```sql
create table film (id int, title text);
create table showing (id int, film_id int, hall int);
insert into film values (1, 'Up'), (2, 'Heat'), (3, 'Brazil');
insert into showing values (10, 1, 1), (11, 1, 2), (12, 2, 2);

select count(*) from film f left join showing s on s.film_id = f.id and s.hall = 1;
select count(*) from film f left join showing s on s.film_id = f.id where s.hall = 1;
```
ANSWER: `3` and `1`. In the first, the condition is part of the search for a partner: all three films are retained, and only Up has a partner. In the second, the join is formed first (Up twice, Heat once, Brazil with NULL). Then WHERE keeps only rows with hall 1.
WHY: `s.hall = 1` is unknown for NULL, so WHERE removes precisely the rows for which the LEFT JOIN was used. The first form answers "all films, with their showings in hall 1 if there are any".

## CODE_OUTPUT HARD
What is returned, and what is wrong with the revenue?
```sql
create table booking (id int, cents int);
create table ticket (id int, booking_id int);
create table snack (id int, booking_id int);
insert into booking values (1, 1000), (2, 500);
insert into ticket values (1, 1), (2, 1), (3, 2);
insert into snack values (1, 1), (2, 1), (3, 1);

select sum(b.cents) as revenue, count(distinct t.id) as tickets
from booking b
join ticket t on t.booking_id = b.id
left join snack s on s.booking_id = b.id;
```
ANSWER: `6500` and `3`. Booking 1 has 2 tickets and 3 snacks, so it appears 2 × 3 = 6 times, which gives 6000. Booking 2 appears once with 500. The correct revenue would be 1500.
WHY: `count(distinct ...)` corrects the number, which makes the error in the sum even harder to notice. `sum(distinct cents)` would be wrong too as soon as two bookings have the same amount. Add up each relation separately before joining.

## MULTIPLE_CHOICE HARD
Two tables with 5 million rows each are joined completely by `a.id = b.a_id`, without a filter. Which algorithm will the planner probably choose, and why?
OPTIONS:
( ) Nested loop, since there is an index on `a.id`
(*) Hash join, since both tables have to be read completely anyway and a hash table answers each search in constant time
( ) Cross join followed by a filter, since there is no WHERE
( ) None, as the join is carried out in the application
ANSWER: With a nested loop, 5 million index searches would be needed, with jumps through the whole table. A hash join reads each table once from beginning to end. A merge join is the other possibility if both are already sorted.
WHY: An index is quick for few rows. If everything is needed, reading sequentially is cheaper. If the hash table does not fit in `work_mem`, it is divided into parts on the disk, which shows in the plan as `Batches` greater than 1.

## CODING MEDIUM
Write a query that returns the names of all customers who have booked a showing of the film "Up" but never one of the film "Heat". Each name should appear once.
ANSWER: One `exists` for the condition that must be fulfilled, one `not exists` for the one that must not. No join in the outer query, so nothing can multiply.
WHY: With joins and `distinct`, "never" is hard to express: `title <> 'Heat'` only says that there is one booking of a different film. `exists` can stop at the first match.
EXAMPLE:
```sql
select c.name
from customer c
where exists (select 1 from booking b
              join showing s on s.id = b.showing_id
              join film f on f.id = s.film_id
              where b.customer_id = c.id and f.title = 'Up')
  and not exists (select 1 from booking b
                  join showing s on s.id = b.showing_id
                  join film f on f.id = s.film_id
                  where b.customer_id = c.id and f.title = 'Heat')
order by c.name;
```

## CODING HARD
Find all pairs of showings that take place in the same hall and overlap in time. Use the tables `showing(id, film_id, hall, starts_at)` and `film(id, minutes)`. Each pair should appear only once.
ANSWER: Join the showings with themselves in the same hall. With `a.id < b.id`, each pair appears once and none with itself. Two periods overlap if each begins before the other ends.
WHY: The condition "begin of A before end of B and begin of B before end of A" covers all kinds of overlap. With `<` instead of `<=`, showings that follow each other directly are permitted. To rule it out for good, PostgreSQL offers an exclusion constraint with `tsrange` and `&&`.
EXAMPLE:
```sql
with period as (
    select s.id, s.hall, s.starts_at, s.starts_at + f.minutes * interval '1 minute' as ends_at
    from showing s join film f on f.id = s.film_id
)
select a.id as first_id, b.id as second_id, a.hall
from period a
join period b on b.hall = a.hall and a.id < b.id
             and a.starts_at < b.ends_at and b.starts_at < a.ends_at
order by a.id, b.id;
```

## SCENARIO HARD
Since the last release, the monthly report shows a revenue that is 40 percent too high. The release added "used vouchers" to the report. How do you find and correct the error?
ANSWER: It looks like fan-out: some bookings have several vouchers, and each one repeats the row of the booking.
- Prove it: number of rows and `count(distinct booking.id)` before and after the new join. If they differ, the join multiplies.
- Look at one booking with a wrong sum: how often does it appear?
- Correct it: add up vouchers per booking in a subquery or CTE and join this result, or use `exists` if only yes or no is required.
- Do not "solve" it with `distinct`: bookings with the same amount would then be lost.
- A test with a booking that has two tickets and two vouchers, checked against a sum calculated by hand.
- Inform the business which reports were sent out with wrong figures.
- For the future: compare the report with a simple control figure, such as `select sum(cents) from booking`.
WHY: Errors in reports are dangerous because they look plausible. A control figure from a second, simple query finds most of them.
