# Topic: SQL and Databases

# Subtopic: SQL fundamentals › GROUP BY and HAVING

# Lesson

## TEXT Big picture
"How many", "how much" and "on average" are the questions that managers ask. GROUP BY answers them: it puts rows with the same value together and calculates one line for each group. What would take a loop, a map and several counters in Java is one query, and only the result travels over the network. The traps are quiet ones: groups that do not exist are missing from the result, NULL is left out by some functions, and an average of averages is wrong. This lesson shows how grouping works, how to calculate several figures in one pass, and how to get totals, gaps and lists into the same result.

## TEXT Level 1: Basics
Tip a box of tickets onto the table and make one pile per film. Then count each pile and write the number on a slip of paper: that is GROUP BY with count. Then throw away all slips with fewer than ten: that is HAVING.

If you had sorted out the cancelled tickets before making the piles, that would have been WHERE. Sorting out first is less work, as the piles are smaller.

## TABLE Key terms
| Term | Meaning | Example |
| Aggregate | Many values become one | sum, count, avg, max |
| Group | Rows with the same key | Per film |
| HAVING | Condition on groups | count(*) at least 2 |
| FILTER | Aggregate only certain rows | count(*) filter (where ...) |
| ROLLUP | Adds subtotals | Per hall and in total |
| string_agg | Joins texts | List of titles |

## CODE First example
Several figures in one pass. FILTER counts only the rows that match its condition.
```sql
select showing_id,
       count(*)                                     as bookings,
       count(*) filter (where status = 'CANCELLED') as cancelled,
       coalesce(sum(seats) filter (where status = 'PAID'), 0) as seats_sold
from booking
group by showing_id
order by showing_id;
-- 10 | 1 | 0 | 2
-- 11 | 2 | 1 | 1
-- 13 | 1 | 0 | 3
```

## STEPS Level 2: Working knowledge
1. Decide on the group: "one row per film and month". These columns go into GROUP BY.
2. Every other column in SELECT must be inside an aggregate.
3. Exclude rows with WHERE, before grouping.
4. Exclude groups with HAVING, after grouping.
5. Several figures at once: FILTER, or in other databases sum(case when ... then 1 else 0 end).

What the functions do with NULL:
6. count(*) counts rows, count(column) only those with a value.
7. sum, avg, min and max skip NULL.
8. sum over no rows returns NULL and not 0. Use coalesce.

Periods:
9. Per month: date_trunc('month', booked_at).
10. Months without bookings are missing. Generate all months with generate_series and add the figures with a LEFT JOIN.

## DIAGRAM From rows to figures
All bookings -> WHERE : only paid
WHERE -> Groups : by film
Groups -> Aggregates : count and sum
Aggregates -> HAVING : at least two
HAVING -> Result : one row each

## TEXT Level 3: Advanced
PostgreSQL permits columns that depend on the primary key: if you group by f.id and this is the key, you may also select f.title. MySQL in an older mode permitted any column and returned a random value, a source of quiet errors.

An average of averages is wrong if the groups differ in size. Store sum and number, and only divide at the end.

Two ways are used internally: a hash table with one entry per group, or sorting first and then going through. If there are many groups, the hash table does not fit into work_mem and is written to disk in parts.

ROLLUP, CUBE and GROUPING SETS calculate several levels at once. In the total row, the group column is NULL. With grouping(column) you distinguish it from a real NULL.

count(distinct x) is expensive, because all values must be remembered. For large amounts, an estimate is often enough, for example with HyperLogLog as an extension.

percentile_cont(0.5) within group (order by x) calculates the median. For response times and prices, it says more than the average, which a single outlier distorts.

Aggregates also build structures: array_agg, json_agg and string_agg. So a booking with all its positions can be fetched in one row, without the rows multiplying.

## CODE Production example
Bookings per day without gaps, and a total with ROLLUP.
```sql
select d::date as day, coalesce(sum(b.seats), 0) as seats
from generate_series(date '2026-12-29', date '2026-12-31', interval '1 day') d
left join showing s on s.starts_at >= d and s.starts_at < d + interval '1 day'
left join booking b on b.showing_id = s.id and b.status = 'PAID'
group by d
order by d;
-- 2026-12-29 | 0
-- 2026-12-30 | 3
-- 2026-12-31 | 3

select case when grouping(f.title) = 1 then 'TOTAL' else f.title end as film,
       sum(b.seats * s.price_cents) as cents,
       string_agg(distinct c.name, ', ' order by c.name) as customers
from booking b
join showing s on s.id = b.showing_id
join film f on f.id = s.film_id
join customer c on c.id = b.customer_id
where b.status = 'PAID'
group by rollup (f.title)
order by grouping(f.title), cents desc;
-- Up    | 4000 | Ada, Ben
-- Heat  | 1200 | Ada
-- TOTAL | 5200 | Ada, Ben
```

## TABLE This or that
| Situation | Use | Reason |
| Exclude single rows | WHERE | Fewer rows to group |
| Exclude groups | HAVING | Needs the aggregate |
| Keep the rows and show a sum as well | Window function | Nothing is combined |
| Several conditions, one table | FILTER | One pass instead of several |
| Subtotals | ROLLUP | One query |

## TEXT Level 4: Architect
Grouping over the whole table takes longer the longer the system is in operation. If a figure appears on every page, calculate it in advance: a materialized view, a daily table, or a counter that is updated within the transaction.

Each form has its price. The view is as old as its last refresh. The counter makes a row that everybody changes, and thus a place where all wait. The daily table needs a job and a plan for late corrections.

Define figures once. If "revenue" is calculated with and without cancellations in two reports, meetings are spent on the difference. A view or a documented query is the place for the definition.

## TEXT A design decision
The start page shows "seats sold today" to all visitors, 300 requests per second. Option one: count each time. Option two: a counter row, updated with each booking. Option three: calculate every 30 seconds and keep it in the memory of the application.

The counter row would be a bottleneck when bookings begin. Exactness is not important here. The team chooses option three: one query every 30 seconds per instance instead of 300 per second.

## LIST Common mistakes
- Condition on a row in HAVING. Groups too much. WHERE.
- sum returns NULL. Shown as empty. coalesce.
- Missing days in the chart. Wrong impression. generate_series.
- Average of averages. Wrong value. Sum divided by number.
- count(column) instead of count(*). NULL is missing. Choose deliberately.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does GROUP BY do? | One row per group |
| Working | count(*) or count(column)? | NULL |
| Advanced | Several figures in one pass? | FILTER, ROLLUP |
| Architect | Figure on every page? | Calculate in advance, age |

## LIST Remember
- State the meaning of a row.
- WHERE before, HAVING after.
- Aggregates skip NULL.
- Empty groups do not appear.
- Divide only at the end.

# Questions

## CODE_OUTPUT MEDIUM
What does the query return?
```sql
create table rating (film text, stars int);
insert into rating values ('Up', 5), ('Up', null), ('Up', 4), ('Heat', null);

select film, count(*) as a, count(stars) as b, avg(stars)::numeric(3,1) as c, sum(stars) as d
from rating
group by film
order by film;
```
ANSWER: `Heat | 1 | 0 | NULL | NULL` and `Up | 3 | 2 | 4.5 | 9`. `count(*)` counts rows, `count(stars)` only existing values. `avg` and `sum` skip `NULL`, and without any value they return `NULL`.
WHY: The average for Up is 9 divided by 2 and not by 3. Whether this is right is a business question: a missing rating is not zero stars. If it should count as zero, write `avg(coalesce(stars, 0))`.

## MULTIPLE_CHOICE MEDIUM
Which statement about this query in PostgreSQL is true? `customer.id` is the primary key.
```sql
select c.id, c.name, max(b.seats), b.status
from customer c join booking b on b.customer_id = c.id
group by c.id;
```
OPTIONS:
( ) It works and returns the status of the booking with the most seats
( ) It fails because of `c.name` and `b.status`
(*) It fails only because of `b.status`; `c.name` is permitted, as it depends on the primary key
( ) It works and returns a random status
ANSWER: PostgreSQL recognises that there is exactly one name for each `c.id`. For `b.status`, there may be several values per group.
WHY: The desired result, the status of the largest booking, needs a different means: `distinct on (c.id) ... order by c.id, b.seats desc` or `row_number()`.

## CODING MEDIUM
Write a query that returns, for each customer, the number of paid and of cancelled bookings, and the share of cancelled ones in percent, rounded to whole numbers. Customers without bookings should appear with 0 and an empty share.
ANSWER: LEFT JOIN from the customer, `count(b.id)` with FILTER, and `nullif` against division by zero.
WHY: `100.0 *` prevents integer division, which would almost always give 0. `nullif(count(b.id), 0)` turns 0 into `NULL`, and dividing by `NULL` returns `NULL` instead of an error.
EXAMPLE:
```sql
select c.name,
       count(b.id) filter (where b.status = 'PAID')      as paid,
       count(b.id) filter (where b.status = 'CANCELLED') as cancelled,
       round(100.0 * count(b.id) filter (where b.status = 'CANCELLED')
             / nullif(count(b.id), 0)) as cancelled_percent
from customer c
left join booking b on b.customer_id = c.id
group by c.id
order by c.name;
```

## THEORY HARD
A dashboard shows the average response time per server and calculates the average for the whole system from it. Why is the result wrong, and why should the average not be used here at all?
ANSWER: The average of averages gives every server the same weight, whether it has answered 10 or 10,000 requests. It must be weighted: the sum of all times divided by the number of all requests. In addition, an average hides outliers: with 99 requests of 10 ms and one of 10 s, it is about 110 ms, a value that nobody experienced. Percentiles such as p50, p95 and p99 are meaningful.
WHY: Percentiles cannot be combined from partial results at all, not even weighted. So either keep the raw values, or store histograms with fixed limits, as Prometheus does. These can be added up.

## SCENARIO HARD
A report "bookings per month" on 80 million rows takes 40 seconds, and it is opened by 30 people every morning. Only the present month still changes. How do you make it fast?
ANSWER: Completed months are calculated again and again although they no longer change.
- First look at the plan: does it read the whole table? An index on `(booked_at)` hardly helps, as all rows are needed.
- A table `booking_month(month, bookings, cents)` with one row per completed month, filled by a job at the start of the month.
- The report adds the present month, calculated from the table with a range condition, which uses the index and only reads about one month.
- Late corrections: recalculate the last three months every night, with `insert ... on conflict do update`.
- Alternative with less code: a materialized view, refreshed every night with `concurrently`. It calculates everything each time, however, and is a day old.
- Partitioning by month makes it cheap to read only the present month and to delete old data.
WHY: The key is the question of what still changes. What is completed is calculated once. The same idea is behind caches and behind continuous aggregates in time series databases.

# Subtopic: SQL fundamentals › Subqueries and CTEs

# Lesson

## TEXT Big picture
Some questions cannot be answered in one step: which films sold better than the average? Who are the employees under a certain manager, on all levels? For this, a query may contain another query. A common table expression, CTE for short, gives such an intermediate step a name and puts it at the beginning, so that the query reads from top to bottom. Recursive CTEs even go through trees and chains, which many developers do with dozens of single queries. This lesson shows when to use which form, what the database makes of it, and in which cases a CTE makes a query slower.

## TEXT Level 1: Basics
Imagine you are cooking from a recipe. "Take the sauce (melt the butter, add flour, stir in milk) and pour it over the pasta." This is a subquery: the step is in the middle of the sentence. With one, this works. With three nested into each other, nobody understands the recipe.

Better: "First the sauce: ... Then the pasta: ... Finally: pour the sauce over the pasta." This is a CTE. Same result, but each step has a name.

## TABLE Key terms
| Term | Meaning | Example |
| Scalar subquery | Returns exactly one value | (select avg(minutes) ...) |
| Correlated | Refers to the outer row | where b.customer_id = c.id |
| Derived table | Subquery in FROM | from (select ...) x |
| CTE | Named step before the query | with paid as (...) |
| Recursive CTE | Refers to itself | Tree, chain |
| Materialized | Calculated once and stored | as materialized |

## CODE First example
The same question in both forms: which films are longer than the average?
```sql
select title, minutes from film
where minutes > (select avg(minutes) from film)
order by minutes desc;
-- Heat   | 170
-- Brazil | 132

with average as (select avg(minutes) as minutes from film)
select f.title, round(f.minutes - a.minutes) as longer_by
from film f cross join average a
where f.minutes > a.minutes
order by longer_by desc;
-- Heat   | 41
-- Brazil | 3
```

## STEPS Level 2: Working knowledge
Which form?
1. A single value for comparison: scalar subquery.
2. Is there one or not: EXISTS.
3. Intermediate result with several columns: CTE.
4. The same step is needed twice: CTE.
5. A value per outer row: join with a grouped subquery, or LATERAL.

Writing CTEs:
6. One step, one task, one meaningful name: paid_bookings, revenue_per_film.
7. Test each step on its own by putting select * from step at the end.
8. No more than four or five. Beyond that, a view or two queries are clearer.

Recursion:
9. First part: the starting point. Then union all. Then the part that refers to the CTE itself.
10. It ends when a step delivers no more rows.
11. For data that can contain cycles, note the path, or use the cycle clause of PostgreSQL 14.

## DIAGRAM How a recursive CTE works
Start rows -> Working table : first level
Working table -> Join with table : find next level
Join with table -> Working table : new rows
Join with table -> Result : collected
Working table -> End : no new rows

## TEXT Level 3: Advanced
Until version 11, PostgreSQL always calculated a CTE completely and stored it. Conditions from outside did not reach the inside, which made some queries extremely slow and served others as a deliberate barrier. Since version 12, a CTE that is used only once is merged into the query like a subquery. If it is used several times, it is still calculated once. With as materialized and as not materialized you decide yourself. Old advice on the internet often refers to the behaviour up to version 11.

A correlated subquery in SELECT is carried out once per row. With 50 rows and an index, this is fine. With 100,000, it is a hidden loop. In the plan it appears as SubPlan with a high number of loops.

If a scalar subquery returns two rows, the query fails at runtime, perhaps only after months. If it returns none, the value is NULL.

CTEs may also change data in PostgreSQL. With delete ... returning in a CTE and insert in the main query, rows move from one table to another in one statement. All parts see the state from before the statement, so they do not see each other's changes, except via RETURNING.

union instead of union all in a recursion removes duplicates and so also ends cycles, as long as the rows are completely equal. A level counter in the row prevents this.

## CODE Production example
All levels under a manager with depth and path, and moving old rows to an archive in one statement.
```sql
create table staff (id int primary key, name text not null, manager_id int references staff);
insert into staff values (1, 'Mia', null), (2, 'Noah', 1), (3, 'Lea', 1), (4, 'Ola', 2), (5, 'Pia', 4);

with recursive team as (
    select id, name, 0 as depth, name as path
    from staff where id = 1
    union all
    select s.id, s.name, t.depth + 1, t.path || ' > ' || s.name
    from staff s
    join team t on s.manager_id = t.id
    where t.depth < 20                          -- protection against wrong data
)
select depth, path from team order by path;
-- 0 | Mia
-- 1 | Mia > Lea
-- 1 | Mia > Noah
-- 2 | Mia > Noah > Ola
-- 3 | Mia > Noah > Ola > Pia

create table booking_archive (like booking);

with moved as (
    delete from booking where status = 'CANCELLED' returning *
)
insert into booking_archive select * from moved;

select (select count(*) from booking) as active, (select count(*) from booking_archive) as archived;
-- 3 | 1
```

## TABLE This or that
| Situation | Use | Reason |
| One comparison value | Scalar subquery | Short |
| Several steps | CTE | Readable, testable |
| Step needed by many queries | View | Defined once |
| Large step, used several times, needs an index | Temporary table | Has statistics |
| Tree or chain | Recursive CTE | One query for all levels |

## TEXT Level 4: Architect
Long queries are programs, and the same rules apply: names, small steps, tests, review. A query of 200 lines that calculates an important figure needs an example with known results.

For hierarchies, there are several forms of storage. A parent column is simple, and changes are cheap. A path as text or ltree makes reading quick, but moving a branch changes many rows. A closure table with all pairs is quick in both directions and takes up space. Choose according to what happens more often.

Views on views on views are the database form of spaghetti code. They hide how many tables a simple-looking query touches. Two levels are a sensible limit.

## TEXT A design decision
The menu of an online shop has 4,000 categories on six levels. At present, one query per category is executed. Option one: one recursive query. Option two: store the path in each category. Option three: load all categories and form the tree in Java.

The whole tree is needed on every page and changes once a day. The team chooses option three with a cache: one simple query, and the tree is formed in milliseconds. For a single branch out of millions of rows, option one would be right.

## LIST Common mistakes
- One query per level. Many round trips. Recursive CTE.
- Scalar subquery returns two rows. Error in production. Ensure uniqueness.
- Correlated subquery for many rows. Hidden loop. Join with group.
- Recursion without a limit. Runs endlessly with cycles. Depth or cycle.
- Old advice on CTEs. Obsolete since version 12. Look at the plan.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a CTE? | Named step, readable |
| Working | How do you query a hierarchy? | Start, union all, join |
| Advanced | Are CTEs slower? | Up to 11 yes, materialized |
| Architect | How do you store a tree? | Parent, path, closure |

## LIST Remember
- One step, one name.
- EXISTS for yes or no.
- Recursion: start, step, end.
- Correlated means per row.
- The plan decides, not the form.

# Questions

## CODE_OUTPUT MEDIUM
What does the query return?
```sql
with recursive steps as (
    select 1 as n, 1 as value
    union all
    select n + 1, value * 2 + n
    from steps
    where n < 4
)
select n, value from steps order by n;
```
ANSWER: `1 | 1`, `2 | 3`, `3 | 8`, `4 | 19`. Each step uses the previous row: from (1, 1) comes 1·2 + 1 = 3, from (2, 3) comes 3·2 + 2 = 8, from (3, 8) comes 8·2 + 3 = 19. With n = 4, the condition is no longer true.
WHY: `n` on the right side is always the old value. The condition refers to the row from which the calculation continues, so the last row has n = 4 and not 3.

## THEORY HARD
How did PostgreSQL 12 change the way CTEs are carried out, and when do you still write `as materialized` today?
ANSWER: Before, each CTE was calculated completely and stored, and conditions from outside had no effect inside. Since version 12, a CTE without side effects that is not recursive and used only once is merged into the outer query, so that filters and indexes take effect. `as materialized` is useful if an expensive step should definitely be calculated only once, or if the planner chooses a bad plan after merging and you deliberately want to prevent it.
WHY: Many articles still advise against CTEs in general. This is outdated. The other way round, a query may become slower after an upgrade, as somebody used the CTE as a barrier. The plan shows it: `CTE Scan` means that it was stored.

## MULTIPLE_CHOICE MEDIUM
Which statement about this query is correct if `booking` has 100,000 rows for 20,000 customers?
```sql
select c.name, (select max(b.id) from booking b where b.customer_id = c.id) as last_booking
from customer c;
```
OPTIONS:
( ) The inner query is carried out once, and the result is distributed
( ) The query fails for customers without a booking
( ) The query is always as fast as a join
(*) The inner query is carried out for each customer; without an index on `customer_id`, the whole booking table is read each time
ANSWER: It is correlated, as it refers to `c.id`. With an index on `(customer_id, id)`, it is 20,000 short searches. Without one, 20,000 times 100,000 rows are read.
WHY: Without an index, `left join (select customer_id, max(id) ... group by customer_id)` is far better, as it reads the table once. For customers without a booking, the subquery returns `NULL` and no error.

## CODING HARD
A table `category(id, parent_id, name)` contains a tree. Write a query that returns the complete path from the root to a given category, for example `Food > Drinks > Juice` for id 7, in a single row.
ANSWER: The recursion begins with the category wanted and moves upwards via `parent_id`. The level is counted, so that `string_agg` can put the names in the right order.
WHY: Upwards there is exactly one parent for each step, so the query needs only as many steps as the tree is deep, each with an access via the primary key. The breadcrumb navigation in shops works in this way.
EXAMPLE:
```sql
create table category (id int primary key, parent_id int references category, name text not null);
insert into category values (1, null, 'Food'), (2, 1, 'Drinks'), (7, 2, 'Juice'), (8, 1, 'Bread');

with recursive up as (
    select id, parent_id, name, 0 as level
    from category where id = 7
    union all
    select c.id, c.parent_id, c.name, up.level + 1
    from category c
    join up on c.id = up.parent_id
)
select string_agg(name, ' > ' order by level desc) as path from up;
```

## SCENARIO MEDIUM
A nightly job is to move 20 million old bookings to an archive table. A single statement with `delete ... returning` and `insert` runs for two hours, blocks other work and fails at the end because the disk is full. How do you do it better?
ANSWER: One huge transaction keeps locks, prevents clearing up and produces a lot of log at once. Work in portions.
- Per run, for example, 5,000 rows: a CTE selects the ids with `limit`, the next deletes them with `returning`, and the main query inserts them. Then commit.
- Repeat until nothing is moved any more. An interruption is harmless, as each portion is complete in itself.
- Select with `for update skip locked` so that the job does not wait for rows that are being used.
- A short pause between the portions so that replicas and autovacuum can keep up.
- An index on the column by which old rows are recognised.
- In the long term: partition by month. Then a partition is detached, which takes milliseconds.
WHY: Moving in one statement is correct and elegant for small amounts. With large ones, the size of the transaction is the problem, not the SQL.

# Subtopic: SQL fundamentals › Window functions

# Lesson

## TEXT Big picture
GROUP BY combines rows, and the single ones are gone. Often you need both: each booking and next to it the total of the customer, the rank in the month, or the difference from the previous day. Window functions calculate over a set of related rows and keep each row. They replace self joins that are hard to read and loops in Java. For evaluations, they are the most powerful tool in SQL, and in interviews for developers they are asked about frequently. This lesson explains the three parts of a window, the differences between the ranking functions, and the default that surprises nearly everybody: the frame.

## TEXT Level 1: Basics
Think of a list of runners after a race. Next to each name you write the place, the gap to the runner in front, and the average of their club. The list keeps the same length, only columns are added.

For each column you look at other rows: for the place at all of them, for the gap at the previous one, for the average at those of the same club. These rows are the window. It is a different one for each row.

## TABLE Key terms
| Term | Meaning | Example |
| OVER | Makes it a window function | sum(x) over (...) |
| PARTITION BY | Separate windows | Per customer |
| ORDER BY | Order within the window | By date |
| Frame | Which part of the window counts | 6 rows before to current |
| row_number | 1, 2, 3 without ties | First per group |
| rank | 1, 2, 2, 4 | Sport |
| lag, lead | Previous, next row | Change from yesterday |

## CODE First example
Each showing keeps its row. The columns look at the others of the same hall.
```sql
select id, hall, price_cents,
       row_number() over (partition by hall order by starts_at) as nr_in_hall,
       lag(id)      over (partition by hall order by starts_at) as before,
       sum(price_cents) over (partition by hall)                as hall_total
from showing
order by hall, starts_at;
-- 10 | 1 |  800 | 1 |    | 2800
-- 12 | 1 | 1200 | 2 | 10 | 2800
-- 13 | 1 |  800 | 3 | 12 | 2800
-- 11 | 2 | 1200 | 1 |    | 1200
```

## STEPS Level 2: Working knowledge
Three questions for each window:
1. Which rows belong together? PARTITION BY. Leave it out for all.
2. In which order? ORDER BY within OVER. It has nothing to do with the order of the result.
3. Which part counts? The frame, for example rows between 6 preceding and current row.

Frequent tasks:
4. First or newest per group: row_number in a CTE, then where nr = 1 outside.
5. Running total: sum(x) over (order by day rows unbounded preceding).
6. Moving average over 7 days: avg(x) over (order by day rows 6 preceding).
7. Change from the previous row: x - lag(x) over (order by day).
8. Share of the total: x / sum(x) over ().
9. Divide into four equal parts: ntile(4).

Window functions are evaluated after WHERE, GROUP BY and HAVING. So you cannot filter by them in WHERE. A CTE around it is the solution.

## DIAGRAM Newest row per group
Bookings -> Partition : per customer
Partition -> Sorted : newest first
Sorted -> row_number : 1, 2, 3
row_number -> CTE : as a column
CTE -> Result : where nr = 1

## TEXT Level 3: Advanced
The default frame surprises: with ORDER BY and without a frame, range between unbounded preceding and current row applies. RANGE includes all rows with the same sort value. With two rows on the same day, both already show the sum including the other. With ROWS, it is counted row by row. For running totals, write ROWS and a unique order.

last_value with the default frame returns the current row and not the last of the window, as the frame ends there. Either give the frame up to unbounded following, or sort the other way round and use first_value.

rank leaves gaps after ties, dense_rank does not, and row_number distributes places arbitrarily if the order is not unique. Decide what "the best three" means if two are in third place.

Every different window needs its own sorting. Windows with the same definition share it. With the WINDOW clause, you name a definition and use it several times. An index in the order of partition and sort columns saves the sorting.

For the newest row per group, a window function reads all rows of all groups. With few groups and very many rows each, a LATERAL join with limit 1 is much faster, as it jumps to the right place in the index each time.

Gaps and islands: consecutive days are recognised by the fact that day minus row_number is constant.

## CODE Production example
Newest booking per customer, running total with the difference between RANGE and ROWS, and consecutive days.
```sql
with ranked as (
    select b.*, row_number() over (partition by customer_id order by id desc) as nr
    from booking b
)
select customer_id, id, status from ranked where nr = 1 order by customer_id;
-- 1 | 101 | PAID
-- 2 | 103 | PAID

create table sale (id int, day date, cents int);
insert into sale values (1, '2026-12-01', 100), (2, '2026-12-02', 50), (3, '2026-12-02', 70), (4, '2026-12-05', 30);

select id, day,
       sum(cents) over (order by day)                              as by_range,
       sum(cents) over (order by day, id rows unbounded preceding) as by_rows
from sale order by id;
-- 1 | 2026-12-01 | 100 | 100
-- 2 | 2026-12-02 | 220 | 150
-- 3 | 2026-12-02 | 220 | 220
-- 4 | 2026-12-05 | 250 | 250

with days as (select distinct day from sale),
     numbered as (select day, day - (row_number() over (order by day))::int as island from days)
select min(day) as from_day, max(day) as to_day, count(*) as days
from numbered group by island order by from_day;
-- 2026-12-01 | 2026-12-02 | 2
-- 2026-12-05 | 2026-12-05 | 1
```

## TABLE This or that
| Situation | Use | Reason |
| Only totals per group | GROUP BY | Fewer rows |
| Row and total next to each other | Window function | Rows are kept |
| Newest per group, all groups | row_number | One pass |
| Newest per group, few large groups | LATERAL with limit | Uses the index |
| Newest per group, briefly in PostgreSQL | DISTINCT ON | Shortest form |

## TEXT Level 4: Architect
Window functions move calculations to where the data is, and one pass often replaces thousands of queries. However, they sort. With several million rows and little work_mem, this takes place on the disk. For reports that run constantly, prepare the results.

They are part of the SQL standard, and all large databases support them. JPQL does so in Hibernate too, but for evaluations native SQL with a projection is usually the more honest choice: what is executed is what is written there.

Whoever maintains such queries needs examples. Keep a small test data set with ties, gaps and NULL, as precisely these cases are where errors occur.

## TEXT A design decision
Each customer is to see their three most recent bookings on the start page. Option one: load all bookings and cut off in Java. Option two: row_number over all customers. Option three: a query for one customer with order by and limit 3.

Only one customer is needed per page, so no window function is necessary. The team chooses option three with an index on (customer_id, booked_at desc). Option two is right for the newsletter that needs all customers at once.

## LIST Common mistakes
- Window function in WHERE. Error. CTE around it.
- Default frame with equal values. Jumps in the running total. ROWS.
- last_value without a frame. Current row. first_value with reversed order.
- row_number with ties. Random result. Unique order.
- Window over everything for one customer. Slow. where and limit.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Difference from GROUP BY? | Rows are kept |
| Working | Newest per group? | row_number, CTE |
| Advanced | RANGE or ROWS? | Equal sort values |
| Architect | When not a window? | Few groups, LATERAL, index |

## LIST Remember
- Partition, order, frame.
- Rows are kept.
- Filter in the outer query.
- State ROWS explicitly.
- Clarify ties.

# Questions

## CODE_OUTPUT MEDIUM
What does the query return?
```sql
create table result (name text, points int);
insert into result values ('Ada', 90), ('Ben', 80), ('Cleo', 80), ('Dan', 70);

select name,
       rank()       over (order by points desc) as r,
       dense_rank() over (order by points desc) as d,
       row_number() over (order by points desc, name) as n
from result
order by n;
```
ANSWER: `Ada 1 1 1`, `Ben 2 2 2`, `Cleo 2 2 3`, `Dan 4 3 4`. `rank` leaves a gap after the tie, `dense_rank` does not, and `row_number` numbers consecutively, which is unique here because of the name as a second criterion.
WHY: "The three best" gives three rows with `rank() <= 3` here, four with `dense_rank() <= 3` and always exactly three with `row_number() <= 3`. The business has to decide which is meant.

## CODE_OUTPUT HARD
What do the columns `a` and `b` contain?
```sql
create table reading (day int, value int);
insert into reading values (1, 10), (2, 20), (3, 30);

select day,
       last_value(value) over (order by day) as a,
       last_value(value) over (order by day
            rows between unbounded preceding and unbounded following) as b
from reading
order by day;
```
ANSWER: `1 | 10 | 30`, `2 | 20 | 30`, `3 | 30 | 30`. Without a frame, the window ends at the current row, so the "last value" is the current one. Only with `unbounded following` does it extend to the end.
WHY: The default frame suits running totals and is a trap for `last_value`. The simplest way round it: `first_value(value) over (order by day desc)`, as the beginning is always in the frame.

## CODING MEDIUM
A table `daily(day date, cents int)` has one row per day. Write a query that returns, for each day, the change from the previous day in percent (one decimal place) and the average of the last three days including the present one.
ANSWER: `lag` returns the previous value, and a frame of three rows the average. `nullif` protects against division by zero. For the first day, the change is `NULL`.
WHY: `rows between 2 preceding` counts rows and not days. If days are missing, use `range between interval '2 days' preceding and current row`, which looks at the date.
EXAMPLE:
```sql
create table daily (day date primary key, cents int not null);
insert into daily values ('2026-12-01', 1000), ('2026-12-02', 1100), ('2026-12-03', 990), ('2026-12-04', 1980);

select day, cents,
       round(100.0 * (cents - lag(cents) over w) / nullif(lag(cents) over w, 0), 1) as change_percent,
       round(avg(cents) over (order by day rows between 2 preceding and current row)) as avg_3
from daily
window w as (order by day)
order by day;
```

## CODING HARD
A table `click(user_id int, at timestamp)` records clicks. A new session begins if a user has not clicked for more than 30 minutes. Write a query that returns the number of clicks, the start and the end for each session.
ANSWER: In three steps: with `lag`, mark whether a new session begins; add up the marks as a running total, which gives a session number; then group by it.
WHY: This is the general solution for "gaps and islands". The mark is 1 for the first click as well, since `lag` returns `NULL` there and `coalesce` turns it into true.
EXAMPLE:
```sql
create table click (user_id int, at timestamp);
insert into click values (1, '2026-12-30 10:00'), (1, '2026-12-30 10:20'), (1, '2026-12-30 11:00'), (2, '2026-12-30 10:05');

with marked as (
    select user_id, at,
           case when coalesce(at - lag(at) over (partition by user_id order by at) > interval '30 minutes', true)
                then 1 else 0 end as is_start
    from click
), numbered as (
    select user_id, at,
           sum(is_start) over (partition by user_id order by at rows unbounded preceding) as session
    from marked
)
select user_id, session, count(*) as clicks, min(at) as first_click, max(at) as last_click
from numbered
group by user_id, session
order by user_id, session;
```

## SCENARIO MEDIUM
A query is to deliver the latest measurement for each of 200 sensors. The table has 300 million rows. With `row_number() over (partition by sensor_id order by at desc)`, it takes 4 minutes. There is an index on `(sensor_id, at)`. What do you do?
ANSWER: The window function numbers all 300 million rows although only 200 are needed.
- Start from the small table: `from sensor s left join lateral (select ... from measurement m where m.sensor_id = s.id order by m.at desc limit 1) m on true`. This is 200 searches in the index, thus milliseconds.
- The existing index is sufficient, as it can be read backwards.
- Check with `explain (analyze, buffers)`: a nested loop with 200 loops and one row each is expected.
- If the latest value is constantly needed: a table `sensor_latest` with one row per sensor, updated with `insert ... on conflict do update` for each measurement, provided the new one is more recent.
- `row_number` remains right if there are many sensors with few measurements each.
WHY: The better query depends on the ratio of groups to rows per group. That is why one should ask about the amounts before answering.
