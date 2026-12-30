# Topic: SQL and Databases

# Subtopic: Query optimization

# Lesson

## TEXT Big picture
"The database is slow" is one of the most frequent complaints about applications, and it is almost never the database. It is one query that reads ten million rows to return twenty, or a thousand small queries where one would be enough. Such problems can often be solved within an hour, with a gain by a factor of a hundred, provided you proceed methodically: measure, read the plan, change one thing, measure again. Whoever guesses creates five indexes, of which none helps. This group shows how to find the expensive queries, how to read an execution plan, and how to choose indexes that really fit.

## TEXT Level 1: Basics
Imagine that you are looking for a person in a city. You can ring at every door, or look in the directory. You can also ask in the wrong street first. How long it takes depends on the way and not on how fast you walk.

The database chooses a way as well. It asks itself how many people probably live in the street, that is, it estimates. If the estimate is wrong, it chooses the wrong way. The execution plan is the description of the way.

## TABLE Key terms
| Term | Meaning | Example |
| Planner | Chooses the way | By estimated costs |
| Statistics | Knowledge about the data | Frequent values |
| Cost | Estimated effort | No unit of time |
| Buffers | Pages read | Memory or disk |
| pg_stat_statements | Which query costs how much | Total time |
| Latency | Duration of one call | p95 |

## CODE First example
Find first, then optimise. This view shows the queries that cost the most time in total.
```sql
create extension if not exists pg_stat_statements;
select pg_stat_statements_reset() is not null as reset;

select count(*) from generate_series(1, 300000);
select title from film where id = 1;
select title from film where id = 2;

select calls, left(query, 40) as query
from pg_stat_statements
where query like '%film%' or query like '%generate_series%'
order by total_exec_time desc;
-- 1 | select count(*) from generate_series($1,
-- 2 | select title from film where id = $1
```

## STEPS Level 2: Working knowledge
A procedure that works:
1. Find: pg_stat_statements by total time. A query of 5 ms that runs a million times is more important than one of 10 s per day.
2. Reproduce: with real parameters and realistic amounts of data.
3. Look at the plan: explain (analyze, buffers).
4. Find the first place where many rows are read and few remain, or where estimate and reality are far apart.
5. Change one thing: rewrite the query, add an index, update the statistics.
6. Measure again and compare.

Before you touch the database, check the application:
7. Is the query necessary, or is the result already there?
8. Is it carried out in a loop? N+1 is the most frequent cause of all.
9. Are only the necessary columns and rows loaded?
10. Does the time pass while waiting for a connection or a lock?

## DIAGRAM Method instead of guessing
Slow page -> Find the query : statistics
Find the query -> Read the plan : with buffers
Read the plan -> Change one thing : index or rewrite
Change one thing -> Measure again : compare
Measure again -> Read the plan : not enough
Measure again -> Done : fast enough

## TEXT Level 3: Advanced
The planner calculates with costs for pages and rows. random_page_cost has the value 4 by default, which comes from the time of rotating disks. For SSDs, 1.1 is common, and index scans are then chosen more frequently.

Statistics are collected by autovacuum. After a large import they are outdated, so run analyze. The planner assumes that columns are independent of each other. If city and postcode are connected, it underestimates the number of rows. create statistics describes such dependencies.

Prepared statements can use a generic plan after five executions that does not take the parameters into account. With unevenly distributed values, this leads to "sometimes fast, sometimes slow". plan_cache_mode helps to test this.

Memory: work_mem applies per sorting or hash step and not per connection. Too small, and sorting takes place on the disk; too large, and many connections together use up the memory. Set it higher only for the session with the large report.

Bloat: tables with many dead versions are larger than necessary, and each scan reads more. Check whether autovacuum keeps up.

A cache in front of the database is the last step and not the first. It hides the problem and adds one of its own: outdated data.

## CODE Production example
The same question three times: the first form reads everything, the second uses the index, the third is needed when the estimate is wrong.
```sql
create table log_entry (id int primary key, at timestamp not null, city text, postcode text);
insert into log_entry
select n, timestamp '2026-01-01' + n * interval '2 minutes', 'City ' || n % 50, 'P' || n % 50
from generate_series(1, 100000) n;
create index log_entry_at on log_entry (at);
analyze log_entry;

explain (costs off) select count(*) from log_entry where at::date = '2026-03-01';
-- Aggregate
--   ->  Seq Scan on log_entry
--         Filter: ((at)::date = '2026-03-01'::date)

explain (costs off) select count(*) from log_entry where at >= '2026-03-01' and at < '2026-03-02';
-- Aggregate
--   ->  Index Only Scan using log_entry_at on log_entry
--         Index Cond: ((at >= '2026-03-01 00:00:00'::timestamp without time zone) AND (at < ...))

-- city and postcode belong together: estimated 40 rows, really 2000
create statistics city_postcode (dependencies) on city, postcode from log_entry;
analyze log_entry;                                             -- now the estimate is about 2000
select count(*) from log_entry where city = 'City 7' and postcode = 'P7';
-- 2000
```

## TABLE Which subtopic answers which question
| Question | Where to look |
| How do I read a plan? | Execution plans |
| Which index for this query? | Index strategies |
| How is an index built? | Database design, Indexes |
| Why many small queries? | JPA and Hibernate ORM |
| Why do I wait for a connection? | Connection pooling |

## TEXT Level 4: Architect
Set a target before optimising: "the list of bookings in under 200 ms for 95 percent of calls". Without one, you do not know when to stop.

Make performance a part of development. Test data in realistic size, a limit for the number of queries per request, a plan in the review for queries on large tables. Most problems can be seen before they go live.

If a single server is not enough despite good queries, the order is: larger server, read replicas, partitioning, and only at the end distribution over several servers. Each step brings more complexity than the previous one, and the first is often the cheapest.

## TEXT A design decision
A search page takes 3 seconds. Option one: Redis in front of it. Option two: a bigger server. Option three: one day for analysis.

The analysis shows 41 queries per page and one that filters with lower() without an index. After a join and an expression index, it takes 90 ms. The cache would have helped only with repeated searches, and there are few of them. The team chooses option three, and makes the limit of ten queries per request a test.

## LIST Common mistakes
- Guessing instead of measuring. Useless indexes. Plan first.
- Optimising the slowest single query. Little effect. Total time.
- Testing with little data. Other plan. Realistic amount.
- Changing several things. Nobody knows what helped. One at a time.
- Cache as the first step. Hides the cause. Query first.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you find slow queries? | pg_stat_statements, log |
| Working | How do you proceed? | Measure, plan, one change |
| Advanced | Why does the planner estimate wrongly? | Statistics, dependent columns |
| Architect | When do you scale the database? | After queries, in order |

## LIST Remember
- Total time decides.
- First the application, then the query, then the index.
- One change at a time.
- Estimates rule the plan.
- Stop when the target is reached.

# Subtopic: Query optimization › Execution plans

# Lesson

## TEXT Big picture
An execution plan is the most honest answer to the question why a query is slow. It shows what the database really does, step by step, with rows and times. At first sight it looks like a wall of brackets and numbers, and many people give up at this point. Yet it only needs four or five terms and a fixed order when reading, and then most plans can be understood in two minutes. This lesson shows how the tree is structured, what the numbers mean, which patterns indicate a problem, and why the difference between estimated and actual rows is the most important clue of all.

## TEXT Level 1: Basics
Think of a recipe with the time actually needed noted beside each step: washing vegetables 5 minutes, chopping 40, cooking 10. You see at once where the time went. You would not buy a faster cooker.

It is also noted how many people had been expected and how many came. Planned for 4, and 400 came: then chopping by hand was the wrong method, although it had been right for 4.

## TABLE Key terms
| Term | Meaning | Example |
| Node | One step of the plan | Hash Join |
| cost | Estimate: start .. end | 0.29..8.31 |
| rows | Rows per execution | Estimated and actual |
| loops | How often executed | 5000 |
| actual time | Milliseconds per loop | 0.012..0.015 |
| Buffers | Pages: hit memory, read disk | shared hit=4 |
| Rows Removed by Filter | Read in vain | 199980 |

## CODE First example
The plan is a tree. The most indented steps begin, and each one passes its rows upwards.
```sql
create table guest (id int primary key, name text not null);
create table stay (id int primary key, guest_id int not null, nights int not null);
insert into guest select n, 'Guest ' || n from generate_series(1, 10000) n;
insert into stay  select n, n % 10000 + 1, n % 7 + 1 from generate_series(1, 100000) n;
analyze guest; analyze stay;

explain (costs off)
select g.name, sum(s.nights) from stay s join guest g on g.id = s.guest_id
where s.nights > 5 group by g.name;
-- HashAggregate                               4. add up per name
--   Group Key: g.name
--   ->  Hash Join                             3. put together
--         Hash Cond: (s.guest_id = g.id)
--         ->  Seq Scan on stay s              1. read the large table
--               Filter: (nights > 5)
--         ->  Hash                            2. small table as a hash table
--               ->  Seq Scan on guest g
```

## STEPS Level 2: Working knowledge
Which command:
1. explain only shows the plan and does not execute anything.
2. explain (analyze, buffers) executes it and shows reality. With UPDATE and DELETE, put it into a transaction with rollback.

How to read:
3. Begin with the innermost nodes and work outwards.
4. Time per node: actual time times loops, minus the time of its children.
5. Compare estimated and actual rows. A factor of 10 and more is a clue, 1000 usually the cause.
6. Look for Rows Removed by Filter with high numbers. An index is missing here.
7. Look for high loops. Is there an index in the inner part?
8. Look for "external merge Disk" or Batches greater than 1: work_mem is too small.

The scans:
9. Seq Scan: reads everything.
10. Index Scan: few rows, one after the other.
11. Bitmap Scan: a medium number, collected first.
12. Index Only Scan: without the table, if Heap Fetches is low.

## DIAGRAM Reading a plan
Plan -> Innermost node : begin here
Innermost node -> Rows estimated : compare
Rows estimated -> Rows actual : far apart
Rows actual -> Wrong method : consequence
Innermost node -> Removed by filter : many
Removed by filter -> Index missing : consequence

## TEXT Level 3: Advanced
Actual time is given per loop. A node with 0.02 ms and 50,000 loops costs a second. This is easily overlooked. The rows are also an average per loop.

A wrong estimate multiplies on its way up: whoever expects 1 row chooses a nested loop, whose inner side is then executed 100,000 times. The correction is made at the bottom, where the estimate first goes wrong.

LIMIT changes plans. For the first ten rows, a plan with a low starting cost is chosen, such as going through an index in the desired order in the hope of soon finding matches. If there are hardly any matches, the whole index is read. This is the reason why a query with LIMIT is sometimes slower than without.

Parallel plans show Gather and Workers. Times are averaged over the participants.

The plan in the test need not be the same as in production: other amounts, statistics, settings. The module auto_explain writes the plans of slow queries to the log as they really were.

The time of explain analyze does not include transferring the rows to the client. If the query is fast there but slow in the application, look at the amount of data, the network and the mapping.

Websites such as explain.depesz.com display plans clearly. Consider that they then contain names of tables and perhaps data of customers.

## CODE Production example
A wrong estimate at work. The function hides the number of rows from the planner. Afterwards the condition is written so that it can estimate.
```sql
create table task (id int primary key, state text not null, owner_id int not null);
insert into task select n, case when n % 10 = 0 then 'open' else 'DONE' end, n % 1000 from generate_series(1, 100000) n;
analyze task;

-- helper: returns estimated and actual rows of the lowest node
create function estimate(q text) returns table (estimated numeric, actual numeric) language plpgsql as $$
declare plan json; node json;
begin
    execute 'explain (analyze, format json) ' || q into plan;
    node := plan -> 0 -> 'Plan';
    while node -> 'Plans' is not null loop node := node -> 'Plans' -> 0; end loop;
    return query select (node ->> 'Plan Rows')::numeric, (node ->> 'Actual Rows')::numeric;
end $$;

select * from estimate($$select * from task where upper(state) = 'DONE'$$);
-- 500 | 90000            a fixed assumption of 0.5 percent

create index task_upper_state on task (upper(state));
analyze task;                              -- the expression index brings statistics along
select actual, estimated between 80000 and 95000 as good_estimate
from estimate($$select * from task where upper(state) = 'DONE'$$);
-- 90000 | t
```

## TABLE This or that
| What you see | Probable cause | What to do |
| Seq Scan, many removed | Index missing | Create a suitable one |
| Estimate far off | Old statistics, function | analyze, rewrite |
| Nested Loop, high loops | Estimated too low | Correct the estimate |
| Sort on disk | work_mem too small | Index or more memory |
| Many Heap Fetches | Visibility map outdated | vacuum |
| Fast here, slow in the app | Transfer, waiting, N+1 | Look at the application |

## TEXT Level 4: Architect
Plans can change overnight without a line of code being different: the data has grown past a limit, statistics are new, or the version of the database has been upgraded. So record the times of the most important queries and compare them after upgrades.

Hints that force a plan do not exist in the PostgreSQL core. This is a deliberate decision: an enforced plan is right today and wrong in a year's time. Whoever needs stability gets more from good statistics and simple queries.

Teach the whole team to read plans. If only one person can do it, every performance problem waits for them.

## TEXT A design decision
After an upgrade, one report takes 20 minutes instead of 2. Option one: go back to the old version. Option two: switch off nested loops for the session. Option three: find the wrong estimate.

Going back takes a weekend. The team uses option two as an immediate measure only in this report, and option three afterwards: analyze had not been run after the upgrade, so statistics were missing. After that, the switch is removed again.

## LIST Common mistakes
- Only explain without analyze. Estimates only. Measure.
- Overlooking loops. Wrong node suspected. Multiply.
- analyze with DELETE. Rows are really gone. begin and rollback.
- Seq Scan as an enemy. Small tables are read like this. Look at rows.
- Plan from the test system. Other data. auto_explain.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does explain show? | Steps, estimate |
| Working | What do you look at first? | Estimated, actual, removed rows |
| Advanced | Why is LIMIT sometimes slower? | Starting cost, index order |
| Architect | How do you notice changed plans? | Record times, auto_explain |

## LIST Remember
- From inside to outside.
- Time times loops.
- Estimate against reality.
- Rows removed are work in vain.
- Correct where it first goes wrong.

# Questions

## CODE_OUTPUT HARD
An excerpt from `explain analyze`. Which node is the problem, and how much time does it need in total?
```
Nested Loop  (cost=0.42..85.10 rows=3 width=40) (actual time=0.05..9120.4 rows=48000 loops=1)
  ->  Seq Scan on orders o  (cost=0.00..60.00 rows=3 width=8) (actual time=0.02..18.1 rows=48000 loops=1)
        Filter: (region = 'WEST' AND country = 'IN')
  ->  Seq Scan on region_info r  (cost=0.00..8.35 rows=1 width=32) (actual time=0.10..0.19 rows=1 loops=48000)
        Filter: (id = o.region_id)
        Rows Removed by Filter: 2499
```
ANSWER: The inner scan on `region_info`: 0.19 ms sounds little but is executed 48,000 times, thus around 9.1 seconds, almost the whole time. The cause lies one line higher: 3 rows were estimated for `orders`, 48,000 came.
WHY: With 3 rows, the nested loop with a scan would have been fine. `region` and `country` are dependent on each other, but the planner multiplies their probabilities. Remedies: extended statistics on both columns, and an index on `region_info(id)`. With a correct estimate, it would choose a hash join.

## THEORY MEDIUM
What is the difference between an index scan, a bitmap scan and an index only scan, and when does the planner choose which?
ANSWER: The index scan jumps to the table for each match, in the order of the index: good for few rows, or if this order is wanted. The bitmap scan collects all matches first, sorts them by page and then reads each page only once: good for a medium number, but the order is lost. The index only scan does not need the table, if all columns are in the index and the pages are marked as visible to all.
WHY: The transition is determined by the estimated number of rows. For a large share of the table, a sequential scan wins. A bitmap scan can also combine two indexes, shown as `BitmapAnd` or `BitmapOr`.

## MULTIPLE_CHOICE HARD
`select * from event where user_id = 7 order by created_at limit 10` takes 8 seconds. Without `limit`, it takes 5 ms. There are indexes on `(user_id)` and on `(created_at)`. What is the probable cause?
OPTIONS:
( ) `limit` requires the complete table to be sorted
( ) The result without `limit` comes from the cache
(*) With `limit`, the planner goes through the index on `created_at` in order and hopes for early matches, but the user has only few rows
( ) `limit` prevents the use of indexes
ANSWER: The planner assumes that the user's rows are evenly distributed over the time. If they are only at the end, it reads nearly the whole index and throws away everything else.
WHY: The right remedy is an index on `(user_id, created_at)`: it supplies exactly the rows wanted in the right order, and the question no longer arises. As a quick measure, `order by created_at + interval '0'` prevents the use of the wrong index.

## CODING MEDIUM
You want to know the real plan of this `delete` without deleting anything. Write down the commands. What must you take into account in production?
```sql
delete from booking where status = 'CANCELLED';
```
ANSWER: `explain analyze` actually executes the command. In a transaction with `rollback`, the changes are undone.
WHY: Until the rollback, the affected rows are locked, triggers run, and dead versions remain. Sequences and external effects of triggers are not undone. In production with many rows, a plain `explain` or a test on a copy is therefore better.
EXAMPLE:
```sql
begin;
explain (analyze, buffers, costs off, timing off, summary off)
delete from booking where status = 'CANCELLED';
rollback;

select count(*) as still_there from booking where status = 'CANCELLED';
```

## SCENARIO HARD
An endpoint usually responds in 30 ms, but takes 12 seconds for a few customers. In `psql`, the same query is fast for these customers too. How do you proceed?
ANSWER: The same query with different speed points to different plans, and `psql` with literal values is not the same as a prepared statement.
- Reproduce it: `prepare q(int) as ...`, then `execute` six times, and `explain (analyze, buffers) execute q(...)`. After five executions, the database may change to a generic plan (`$1` appears in the plan instead of the value).
- Check the distribution: do these customers have a hundred times as many rows as the others? Then the average plan does not suit them.
- Counter-check: `set plan_cache_mode = force_custom_plan`. If it is then fast, the cause is proven.
- Solutions: an index that suits both; for this query, the setting `force_custom_plan`; with the JDBC driver, `prepareThreshold=0` for this connection.
- Alternatively, the difference is outside the plan: compare waiting for locks and the number of rows transferred.
- Activate `auto_explain` with a limit of one second, so that the real plan is in the log next time.
WHY: "Fast for me" only applies if the same conditions apply. The way the application asks is part of the problem.

# Subtopic: Query optimization › Index strategies

# Lesson

## TEXT Big picture
A single index for a single query is quickly found. The art begins when a table is used by thirty different queries, each addition costs writing speed, and nobody knows any more what the twelve existing indexes are for. A strategy looks at all queries together: which few indexes serve as many as possible, where is a special one worthwhile, and which can go? This lesson shows how to derive an index from a query step by step, how one index replaces several, and how special cases such as search in text, optional filters and frequent changes are handled.

## TEXT Level 1: Basics
Think of a toolbox. You could buy a separate spanner for every screw, but the box becomes heavy. An adjustable one fits many screws reasonably well. For the one screw that you turn a hundred times a day, the exactly fitting one is worthwhile.

So first look at which screws occur, then buy. And once a year, take out what has never been used.

## TABLE Key terms
| Term | Meaning | Example |
| Leading column | First in the index | customer_id |
| Prefix rule | Beginning can be used alone | (a, b) also for a |
| Redundant | Beginning of another one | (a) next to (a, b) |
| INCLUDE | Carried along, not sorted | Saves the table |
| Trigram | Three-letter pieces | like '%term%' |
| Concurrently | Create without blocking | In operation |

## CODE First example
One index for three queries: equality first, then the sorting, and the amount carried along.
```sql
create table purchase (id int primary key, customer_id int not null, status text not null,
                       bought_at timestamp not null, cents int not null);
insert into purchase
select n, n % 3000, case n % 4 when 0 then 'OPEN' else 'PAID' end,
       timestamp '2026-01-01' + n * interval '3 minutes', n % 700
from generate_series(1, 150000) n;

create index purchase_customer on purchase (customer_id, bought_at desc) include (cents);
vacuum analyze purchase;

explain (costs off) select bought_at, cents from purchase where customer_id = 5 order by bought_at desc limit 10;
-- Limit
--   ->  Index Only Scan using purchase_customer on purchase
--         Index Cond: (customer_id = 5)
explain (costs off) select sum(cents) from purchase where customer_id = 5 and bought_at >= '2026-06-01';
-- Aggregate
--   ->  Index Only Scan using purchase_customer on purchase
--         Index Cond: ((customer_id = 5) AND (bought_at >= '2026-06-01 00:00:00'::timestamp without time zone))
```

## STEPS Level 2: Working knowledge
From the query to the index:
1. List all columns with equality. They come first.
2. Then the column for sorting, or the one with a range. Not both, unless they are the same.
3. Further columns that are only in SELECT: include, if the query is important enough.
4. A constant condition that only leaves few rows: partial index.

From many queries to few indexes:
5. Write down the ten most important queries with their columns.
6. Group those with the same first column.
7. Choose the longest useful index per group. The shorter ones are then superfluous.
8. Order columns with equality so that the beginning suits as many queries as possible.

Maintenance:
9. Look every few months for unused ones (idx_scan = 0) and for redundant ones.
10. Create and delete with concurrently.
11. Rebuild bloated ones with reindex index concurrently.

## DIAGRAM From queries to indexes
Top ten queries -> Equality columns : first
Equality columns -> Sort or range : one column
Sort or range -> Include columns : if worthwhile
Include columns -> Candidate index : result
Candidate index -> Remove duplicates : same beginning
Remove duplicates -> Measure : usage

## TEXT Level 3: Advanced
"The most selective column first" is a widespread half-truth. If all columns are checked for equality, the order hardly matters for this one query. What matters is which other queries can use the beginning, and that the range column is at the end.

OR across two columns cannot be served by one index. Either the planner combines two with a BitmapOr, or you write a UNION of two queries, each with its own.

Optional filters, "all fields can be filled in or left out", are often written as (? is null or city = ?). This prevents good plans, since one plan has to serve all cases. Build the query dynamically from the conditions actually set instead.

For search in the middle of a text, a B-tree does not help. The extension pg_trgm with a GIN index makes like '%term%' fast, and also similarity. For words in long texts, full text search with tsvector is better.

For jsonb, a GIN index with jsonb_path_ops helps for the operator @>. If you always search for the same field, an expression index on this field is smaller and faster.

In databases with other sort orders, like 'Heat%' only uses the index if it was created with text_pattern_ops.

Joins need an index on the side that is searched repeatedly. Usually this is the foreign key.

## CODE Production example
Search in the middle of a text with trigrams, and finding superfluous indexes.
```sql
create extension if not exists pg_trgm;
create table movie (id int primary key, title text not null);
insert into movie select n, 'Movie ' || md5(n::text) from generate_series(1, 50000) n;
insert into movie values (0, 'The Unbreakable Code');
create index movie_title_trgm on movie using gin (title gin_trgm_ops);
analyze movie;

explain (costs off) select id from movie where title ilike '%unbreak%';
-- Bitmap Heap Scan on movie
--   Recheck Cond: (title ~~* '%unbreak%'::text)
--   ->  Bitmap Index Scan on movie_title_trgm
--         Index Cond: (title ~~* '%unbreak%'::text)

create index movie_a on movie (title);
create index movie_b on movie (title, id);

-- indexes whose columns are the beginning of another one on the same table
select shorter.indexrelid::regclass as redundant, longer.indexrelid::regclass as covered_by
from pg_index shorter
join pg_index longer on longer.indrelid = shorter.indrelid and longer.indexrelid <> shorter.indexrelid
where longer.indkey::text like shorter.indkey::text || ' %'
  and not shorter.indisunique and shorter.indpred is null and longer.indpred is null
  and shorter.indexprs is null and longer.indexprs is null
  and shorter.indrelid = 'movie'::regclass
  and (select am.amname from pg_class c join pg_am am on am.oid = c.relam where c.oid = shorter.indexrelid) = 'btree';
-- movie_a | movie_b
```

## TABLE This or that
| Situation | Use | Reason |
| Equality and sorting | (equal, sort) | Reads only the rows wanted |
| Rare status | Partial index | Tiny |
| like '%term%' | Trigram GIN | B-tree does not help |
| OR over two columns | Two indexes | BitmapOr or UNION |
| Many optional filters | Build the query dynamically | Own plan per case |
| Very write-heavy table | As few as possible | Each one costs |

## TEXT Level 4: Architect
Indexes belong in the migrations, with a name and a comment stating which query they serve. An index that somebody created directly in production is missing in the next environment, and nobody dares to delete it.

If a table needs more than about eight, it probably serves two purposes: fast booking and free evaluation. Separate these, by means of a replica with its own copy, a summary table or a search engine.

Consider memory. Indexes only work well if the parts in use fit into it. An index that is never read but always written pushes out useful pages.

## TEXT A design decision
Employees want to filter bookings by any of 12 fields. Option one: an index per field. Option two: three composite ones for the most frequent combinations. Option three: Elasticsearch.

The log shows that 92 percent of the searches use customer, period or status. The team chooses option two, and always requires a period of at most one year for the rest, so that the time index limits the amount. A search engine would be a second system to keep up to date.

## LIST Common mistakes
- Range before equality. Reads too much. Turn it round.
- (a) and (a, b) at the same time. Double costs. Delete the first.
- (? is null or x = ?). Poor plan. Dynamic query.
- Index only in production. Missing elsewhere. Migration.
- include with ten columns. A second table. Only what is important.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What can (a, b) be used for? | a, a and b, not b alone |
| Working | Index for filter and sorting? | Equality, then sorting |
| Advanced | Most selective first? | Depends on other queries |
| Architect | Twelve optional filters? | Usage, limit, search engine |

## LIST Remember
- Queries decide, not tables.
- Equality, sorting, include.
- One long index replaces several short ones.
- Special indexes for special cases.
- Clear up regularly.

# Questions

## THEORY HARD
"The most selective column belongs first in the index." In which case is this wrong? Give an example.
ANSWER: If the most selective column is queried with a range. Example: `where status = 'OPEN' and created_at > ?`. `created_at` has many more different values. With `(created_at, status)`, however, all entries since this time must be read and the status checked for each. With `(status, created_at)`, the matching entries are next to each other. If all columns are queried with equality, the order is irrelevant for this query.
WHY: What counts is how large the continuous part of the index is that must be read. After the first range, the following columns no longer limit this part but only filter.

## MULTIPLE_CHOICE HARD
A table has these indexes: A `(customer_id)`, B `(customer_id, created_at)`, C `(created_at)`, D unique `(customer_id, order_no)`. Which one can most probably be deleted without a disadvantage?
OPTIONS:
(*) A, as B and D begin with the same column
( ) B, as A and C together do the same
( ) C, as B contains the column
( ) D, as uniqueness can be checked in the application
ANSWER: Every query on `customer_id` alone can use B or D. A only costs when writing.
WHY: C cannot be replaced by B, because `created_at` is not at the beginning there. A and C together can be combined with a bitmap, but do not provide the sorting. An exception for A: if B is much larger because of additional columns, a small index can still be faster for counting.

## CODING MEDIUM
Write a query that lists all indexes of a PostgreSQL database that have not been used since the statistics were last reset, are larger than 10 MB, and do not enforce uniqueness, the largest first.
ANSWER: `pg_stat_user_indexes` contains the usage, `pg_index` the information whether it is unique.
WHY: Before deleting: how old are the statistics (`stats_reset` in `pg_stat_database`)? Is there a report that runs once a year? Is the index used on a replica, which counts separately? Then delete with `drop index concurrently` and keep the definition from `pg_get_indexdef`.
EXAMPLE:
```sql
select s.relname                                        as table_name,
       s.indexrelname                                   as index_name,
       pg_size_pretty(pg_relation_size(s.indexrelid))   as size,
       pg_get_indexdef(s.indexrelid)                    as definition
from pg_stat_user_indexes s
join pg_index i on i.indexrelid = s.indexrelid
where s.idx_scan = 0
  and not i.indisunique
  and pg_relation_size(s.indexrelid) > 10 * 1024 * 1024
order by pg_relation_size(s.indexrelid) desc;
```

## CODING HARD
A search has three optional filters: city, minimum price, period. Write a Java method that builds the SQL text and the list of parameters from them, containing only the conditions that have been set. Values must never appear in the text.
ANSWER: A list of conditions and a parallel list of parameters. The text consists only of fixed parts with question marks.
WHY: So each combination gets its own plan with the suitable index. `(? is null or city = ?)` would need one plan for all. In Spring, `Specification` or jOOQ do the same. The limit at the end also belongs to it.
EXAMPLE:
```java
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

record ShowingFilter(String city, Integer minCents, LocalDate from, LocalDate to) {}

record Query(String sql, List<Object> parameters) {}

class ShowingSearch {
    static Query build(ShowingFilter filter) {
        List<String> conditions = new ArrayList<>();
        List<Object> parameters = new ArrayList<>();
        if (filter.city() != null) {
            conditions.add("city = ?");
            parameters.add(filter.city());
        }
        if (filter.minCents() != null) {
            conditions.add("price_cents >= ?");
            parameters.add(filter.minCents());
        }
        if (filter.from() != null) {
            conditions.add("starts_at >= ?");
            parameters.add(filter.from().atStartOfDay());
        }
        if (filter.to() != null) {                          // the last day is included
            conditions.add("starts_at < ?");
            parameters.add(filter.to().plusDays(1).atStartOfDay());
        }
        String where = conditions.isEmpty() ? "" : " where " + String.join(" and ", conditions);
        return new Query("select id, city, price_cents, starts_at from showing" + where
                + " order by starts_at, id limit 100", List.copyOf(parameters));
    }
}
```

## SCENARIO MEDIUM
The search for customers by part of a name (`where name ilike '%meh%'`) takes 6 seconds with 20 million customers. A colleague has created an index on `name`, but nothing has changed. What do you suggest?
ANSWER: A B-tree is sorted from the beginning of the text. With a wildcard in front, there is no beginning.
- Clarify whether searching from the start is enough: `lower(name) like 'meh%'` with an expression index and `text_pattern_ops` takes about a millisecond.
- If it must be in the middle: `create extension pg_trgm` and `create index concurrently ... using gin (name gin_trgm_ops)`. It then also works for `ilike`.
- Require at least three characters, as trigrams do not help with fewer.
- In the interface, only search after a short pause in typing and return at most 20 results.
- Delete the colleague's index if nobody else uses it.
- A search engine only if weighting, typing errors and several languages are required.
WHY: The trigram index is large and slows down changes to the name, but names rarely change. It should be tested with real search terms: frequent pieces such as "ann" still find many rows.
