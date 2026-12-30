# Topic: Databases

# Lesson

## TEXT Big picture
Programs come and go, data stays. The database is the part of a backend that must never forget and never contradict itself, even if a server crashes in the middle of a write. In the beginning, each program kept its own files, and each had to solve the same problems anew: searching, simultaneous access, recovery. Databases solved them once for all. For a backend developer they are both the best helper and the most common cause of slowness, because nearly every request ends there.

## TEXT Level 1: Basics
Think of the accounts of a shop. Each sale is written down once, in the right column. There is a register to find things quickly. Two people may not change the same line at the same time, and nothing is torn out.

A database does this for millions of lines. Our example is the data of a bike rental: stations, bikes, customers and rentals.

## TABLE Key terms
| Term | Meaning | In the bike rental |
| Table | Things of one kind, in rows | bike |
| Key | Identifies a row | id of the bike |
| Query | A question to the database | Free bikes at station 4 |
| Index | A register for quick finding | Rentals by customer |
| Transaction | Several steps as one | End rental and free the bike |
| Migration | A versioned change of the structure | V12: add column |

## STEPS Level 2: Working knowledge
The way from an idea to a table:
1. Write down the things and their relations in the words of the business.
2. Make tables with keys and rules, so that wrong data cannot get in.
3. Write the most important queries.
4. Add indexes that fit these queries.
5. Decide which steps belong in one transaction.
6. Put each change of the structure into a migration.
7. Watch slow queries in operation, and adjust.

## DIAGRAM A request in the database
Rental service -> Connection pool : borrows connection
Connection pool -> Transaction : begins
Transaction -> Index : finds the row
Index -> Table : reads and changes
Table -> Log on disk : written first
Log on disk -> Transaction : commit is safe

## TEXT Level 3: Advanced
A database promises that a confirmed change survives a crash. It writes each change to a log on disk before it reports success. The tables themselves are updated later. This log is also the basis for copies on other servers and for recovery to any point in time.

Rules in the database are the last line of defence. Programs have bugs, and there are several of them: the service, a script, a colleague with an SQL window. A foreign key or a unique rule applies to all.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Which tables and rules do I need? | Relational modelling |
| How do I ask for this in SQL? | SQL queries |
| Why is this query slow? | Indexing |
| What if two do it at once? | Transactions |
| Is another kind of database better? | NoSQL choices |
| How do I change a table in operation? | Schema migrations |

## TEXT Level 4: Architect
Data outlives all code. A wrong name in a class is corrected in an hour, a wrong cut of the data costs months. So put your care there.

Begin with one relational database that the team knows well. It can handle far more than most people expect. Each further system has to be backed up, updated, monitored and understood.

## TEXT A design decision
The bike rental also wants to store the positions of all moving bikes: 2,000 values per second. Option one: into the same tables as the rentals. Option two: a special database for time series. Option three: the same database, but separate tables divided by day, deleted after 30 days.

The team chooses option three. The amount is not a problem for the database, but mixing it with the rentals would be. Whole days can be dropped at once. With 100,000 values per second, option two would be examined.

## LIST Common mistakes
- Checking rules only in the program. A script gets around them. Add constraints.
- Loading everything and filtering in the program. Slow and expensive. Let the database do it.
- Never looking at the plan of a query. Guessing takes days. Look at it first.
- A backup that nobody has ever restored. Practise it.

## LIST Remember
- Data outlives code.
- Rules belong in the database.
- Look at the plan before you change anything.
- One transaction for what belongs together.
- Every change is a migration.
- Begin with one relational database.

# Subtopic: Relational modelling

# Lesson

## TEXT Big picture
Relational modelling means dividing data into tables so that each fact is stored exactly once, and tables refer to each other by keys. Edgar Codd described the idea in 1970. Before, data was stored in fixed trees or files, and the program had to know the way to it. If the address of a customer stands in 50 rentals, sooner or later one will be wrong. If it stands once, it cannot contradict itself.

## TEXT Level 1: Basics
Think of a school. In the class register there are only names. Address and phone number stand once in the office. If a family moves, one card is changed, and all teachers have the right address.

The tables are the card boxes, the keys are the names on the cards. Our example is a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Primary key | Identifies each row | bike.id |
| Foreign key | Points to a row elsewhere | rental.bike_id |
| One to many | One has several others | Station has bikes |
| Many to many | Both sides have several | Bikes and equipment |
| Junction table | Resolves many to many | bike_equipment |
| Normalisation | Each fact once | Address only in customer |
| Constraint | A rule that always applies | price >= 0 |

## CODE First example
Two tables with rules. NOT NULL demands a value, UNIQUE forbids doubles, REFERENCES makes sure that the station exists. The database refuses anything else, whoever asks.
```sql
CREATE TABLE station (
    id     bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name   text NOT NULL UNIQUE,
    places int  NOT NULL CHECK (places > 0)
);

CREATE TABLE bike (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    number     int    NOT NULL UNIQUE,
    station_id bigint REFERENCES station (id)   -- empty while it is rented
);
```

## STEPS Level 2: Working knowledge
From conversation to model:
1. Collect the things: customer, bike, station, rental.
2. For each pair, ask in both directions: how many? One station has many bikes, one bike is at one station at most.
3. One to many: the key goes to the side of the many.
4. Many to many: a table of its own, often with its own data, such as "since when".
5. For each column, ask: does this depend on the key of this table, or on something else?
6. Add the rules: required, unique, value range, reference.
7. Test the model with the ten most important questions of the business.

## DIAGRAM Tables of the bike rental
customer -> rental : has many
bike -> rental : has many
station -> bike : parks many
station -> rental : start and end
rental -> payment : has many
bike -> bike_equipment : has many
equipment -> bike_equipment : has many

## TEXT Level 3: Advanced
Normal forms can be put simply: each column holds one value and says something about the key, the whole key, and nothing but the key. If the city stands beside the postcode in each customer row, it depends on the postcode and not on the customer.

But not every repetition is a mistake. The price of a rental is stored in the rental, although it could be calculated from the tariff. Tariffs change, and the old bill must stay as it was. This is not a copy, but a fact of that moment.

Natural or artificial key? An email address identifies customers, but it changes. So take an artificial id as the primary key, and make the email unique in addition.

Empty means unknown, and this has surprises. NULL = NULL is not true but unknown. A column that may be empty should have a clear meaning: here "no station" means "is being ridden". If there are several reasons, a status is better.

Some rules reach over several rows: a bike may have only one open rental. In PostgreSQL, a unique index with a condition can do this. A rule in the program alone fails with two simultaneous requests.

## CODE Production example
The rental with its rules. It is better than a simple table, because impossible states cannot be stored: no end before the start, no price without an end, and never two open rentals for one bike, even with two requests in the same millisecond. Money is stored as whole cents.
```sql
CREATE TABLE rental (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id      bigint      NOT NULL REFERENCES customer (id),
    bike_id          bigint      NOT NULL REFERENCES bike (id),
    start_station_id bigint      NOT NULL REFERENCES station (id),
    end_station_id   bigint      REFERENCES station (id),
    started_at       timestamptz NOT NULL DEFAULT now(),
    ended_at         timestamptz,
    price_cents      bigint      CHECK (price_cents >= 0),

    CONSTRAINT end_after_start CHECK (ended_at >= started_at),
    CONSTRAINT ended_is_complete CHECK (
        (ended_at IS NULL AND end_station_id IS NULL AND price_cents IS NULL)
        OR
        (ended_at IS NOT NULL AND end_station_id IS NOT NULL AND price_cents IS NOT NULL))
);

-- a bike can have only one open rental
CREATE UNIQUE INDEX one_open_rental_per_bike
    ON rental (bike_id) WHERE ended_at IS NULL;

-- foreign keys do not get an index by themselves in PostgreSQL
CREATE INDEX rental_customer ON rental (customer_id, started_at DESC);
```

## TABLE This or that
| Aspect | Normalised | Denormalised | JSON column |
| Each fact | Once | Several times | Within the document |
| Writing | Simple and safe | Keep copies in step | Simple |
| Reading | With joins | Quick | Quick by id |
| Rules | By the database | By the program | Hardly any |
| Choose when | Always first | Measured problem when reading | Varying, unimportant fields |

## TEXT Level 4: Architect
The model shows how well the business is understood. If developers and experts look at the diagram together and discuss the word "rental", mistakes are found that would later cost months.

Draw borders through the data early. Which tables belong to rental, which to billing? Within an area, foreign keys and joins are welcome. Across areas, only the id should be used, so that the parts can be separated later.

History deserves a decision of its own. Is it enough to know the present state, or must one be able to say who changed what and when? Adding this later means that the past is missing.

Data protection is part of the model: which personal data do we need, how long, and how is it deleted without destroying the figures? An anonymous rental without a customer must be possible.

## TEXT A design decision
Bikes get equipment: child seat, basket, lock, more to come. Option one: a column for each. Option two: a text with commas. Option three: a table equipment and a junction table. Option four: a JSON column.

The team chooses option three. Columns would need a migration for each new item. In the text one could not search sensibly, and typing errors would creep in. JSON would be possible, but the operations team wants to count and check the parts. For free remarks by the workshop, which nobody evaluates, JSON or text would be enough.

## LIST Common mistakes
- Several values in one column, separated by commas. No rules, slow search. Use a table.
- No foreign keys "because of speed". Rows without a parent arise. The cost is small; keep them.
- Money as a floating-point number. Sums are wrong. Use cents or numeric.
- Email as the primary key. It changes, and all references with it. Take an id.
- One table for everything with type and 80 empty columns. Nobody knows what is required. Divide it.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you model many to many? | Junction table with two foreign keys |
| Working | Which rules do you put in the database? | Required, unique, range, reference |
| Advanced | When do you denormalise? | Measured, facts of a moment, upkeep |
| Architect | How do you prepare a later split? | Areas, only ids across, ownership |

## LIST Remember
- Each fact once.
- The key goes to the side of the many.
- Rules belong in the database.
- A price of the past is a fact, not a copy.
- Empty needs a clear meaning.
- Index your foreign keys.
- Artificial id plus unique business key.

# Questions

## THEORY MEDIUM
When is it right to store a value that could also be calculated?
ANSWER: In two cases. First, when it is a fact of a moment: the price of a rental in May stays the same even if the tariff changes in June. Second, when calculating is proven to be too slow, for example the number of free bikes for each of thousands of requests. In the second case it is a copy, and I must decide how it stays right: in the same transaction, by a trigger, or as a regularly refreshed view.
WHY: The first is part of a clean model, the second a deliberate trade. Those who mix them up either change old bills or keep unnecessary copies.

## THEORY HARD
A bike may have only one open rental. Why is a check in the program not enough, and how do you make it safe?
ANSWER: Two requests can check at the same time, both see no open rental, and both insert one. The database must enforce the rule. In PostgreSQL, a partial unique index is suitable: `CREATE UNIQUE INDEX ... ON rental (bike_id) WHERE ended_at IS NULL`. The second insert fails, and the program turns this into a clear answer, such as 409. The check in the program remains for a friendly message, but no longer carries the responsibility.
WHY: Databases without partial indexes need another way, for example a column with the current rental in the table of bikes and a conditional update.

## MULTIPLE_CHOICE MEDIUM
In the table `rental` there are the columns `customer_id`, `customer_name` and `customer_city`. What is the main problem?
OPTIONS:
( ) The table needs too much disk space
( ) Names and cities cannot be indexed
( ) A foreign key to the customer is no longer possible with these columns
(*) After a customer moves, different rows contradict each other
ANSWER: The same fact is stored in many places. If one is forgotten during a change, nobody knows which is true.
WHY: The space hardly matters. If the address at the time of the rental were legally relevant, for example on a bill, it would be a fact of that moment, and storing it would be right.

## CODING MEDIUM
Write the SQL for bikes and equipment (many to many). For each piece of equipment on a bike, it should be known since when it has been mounted, and none may be entered twice.
ANSWER: A junction table with two foreign keys. The primary key of both columns prevents doubles and serves as an index for the search by bike. For the other direction, "which bikes have a child seat?", there is a second index.
WHY: The relation has its own data, here the date. That is typical, and shows that it is a thing of its own. `ON DELETE CASCADE` makes sense here, because the entry has no meaning without the bike.
EXAMPLE:
```sql
CREATE TABLE equipment (
    id   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name text NOT NULL UNIQUE
);

CREATE TABLE bike_equipment (
    bike_id      bigint NOT NULL REFERENCES bike (id) ON DELETE CASCADE,
    equipment_id bigint NOT NULL REFERENCES equipment (id),
    mounted_on   date   NOT NULL DEFAULT current_date,
    PRIMARY KEY (bike_id, equipment_id)
);

CREATE INDEX bike_equipment_by_equipment ON bike_equipment (equipment_id);
```

## SCENARIO MEDIUM
A table `orders` has a column `items` with the text `"17x2,23x1"`. Now the business wants to know the ten best-selling articles. What do you do?
ANSWER: For the question today, I can split the text with SQL once and deliver the numbers. But this shows that the items are a thing of their own. So I plan a table `order_item` with order, article, amount and the price at that time. In steps: create the table, write both, transfer the old orders and list those that cannot be read, move the readers over, and remove the text column at the end. With a foreign key to the article, wrong numbers can no longer get in.
WHY: Lists in a text column save an hour at the beginning. As soon as somebody wants to count, check or search, they cost many times that.

## SCENARIO HARD
Customers may demand that their personal data be deleted. But rentals and bills must be kept for the statistics and the tax office. How does your model deal with this?
ANSWER: I separate the person from the event. Name, email and phone number stand only in `customer` and not in the rentals. On deletion, these fields are removed or replaced, the row stays as an anonymous customer, and rentals and figures remain valid. Bills are different: the law demands that they be kept for years, so they contain name and address as at that time, in a separate area with narrow access and an automatic deletion date. Copies in logs, search indexes and backups need a rule as well. I clarify the periods with the legal department.
WHY: If personal data is spread over 20 tables, deletion becomes a project. In a clean model it is one statement and a list of the copies. An id with an exact movement profile may still count as personal.

# Subtopic: SQL queries

# Lesson

## TEXT Big picture
SQL is the language in which you tell a relational database what you want to know, not how it should find it. Before, programs moved from record to record themselves and had to be rewritten when the storage changed. In SQL you describe the result, and the database chooses the way. Those who master it solve in ten lines what would otherwise be a loop with a thousand queries, and they get answers directly where the data is.

## TEXT Level 1: Basics
Think of asking a librarian. You say: "All novels from after 2000, sorted by title, the first ten." You do not say through which aisle to walk.

This sentence is already a query. Our example has the tables customer, bike, station and rental.

## TABLE Key terms
| Term | Meaning | Small example |
| SELECT | Which columns | name, price |
| WHERE | Which rows | Only finished ones |
| JOIN | Connects tables | Rental with customer |
| GROUP BY | Combines rows | Per station |
| Aggregate | Number from many rows | count, sum, avg |
| CTE | A named intermediate result | WITH busy AS (...) |
| Window function | Calculates across rows without combining them | Rank per station |

## CODE First example
How many rentals started at each station in May, only stations with more than 100? The order of thinking is not the order of writing: first FROM and JOIN, then WHERE, then GROUP BY, HAVING, SELECT and last ORDER BY.
```sql
SELECT   s.name, count(*) AS rentals
FROM     rental r
JOIN     station s ON s.id = r.start_station_id
WHERE    r.started_at >= '2027-05-01'
AND      r.started_at <  '2027-06-01'
GROUP BY s.id, s.name
HAVING   count(*) > 100
ORDER BY rentals DESC;
```

## STEPS Level 2: Working knowledge
How to build a query:
1. Say the question in one sentence, with the word "per" if you need groups.
2. Find the table whose rows you want to count or list. Begin there.
3. Join further tables, one after another. After each, check whether the number of rows is as expected.
4. Filter rows with WHERE, groups with HAVING.
5. If rows without a partner should appear, use LEFT JOIN and put conditions on the right table into ON.
6. For time ranges, use "from, and smaller than" instead of BETWEEN.
7. Test with a small case whose result you know.

## DIAGRAM The order of thinking
FROM and JOIN -> WHERE : all combinations
WHERE -> GROUP BY : matching rows
GROUP BY -> HAVING : groups
HAVING -> SELECT : matching groups
SELECT -> ORDER BY : columns calculated
ORDER BY -> LIMIT : sorted
LIMIT -> Result : first rows

## TEXT Level 3: Advanced
A frequent trap is the multiplied sum. If you join rentals with payments and with complaints, a rental with two payments and three complaints appears six times, and the sum of prices is wrong. Combine first within each table, then join.

NULL follows its own logic. A condition with NULL is neither true nor false, and WHERE lets through only what is true. The most dangerous form is NOT IN with a subquery that contains an empty value: the result is always empty. Use NOT EXISTS.

Window functions answer questions such as "the newest per customer" or "running total" without complicated subqueries. The rows stay and get an additional value.

Never build SQL from text with values of the user. Placeholders send value and statement separately, so that a value can never become a command. They also let the database reuse the plan.

Two queries can say the same and yet differ greatly in speed. A function around a column, such as date(started_at) = ..., prevents the use of a normal index. Write the condition so that the column stands alone.

## CODE Production example
The three busiest stations per district, with their share of the district. It is better than one query per district in a loop: the database reads the data once. First the numbers are combined, then rank and share are calculated over them, and stations without rentals appear with 0.
```sql
WITH per_station AS (
    SELECT s.id, s.name, s.district, count(r.id) AS rentals
    FROM   station s
    LEFT   JOIN rental r
           ON  r.start_station_id = s.id
           AND r.started_at >= :from AND r.started_at < :until
    GROUP  BY s.id, s.name, s.district
), ranked AS (
    SELECT name, district, rentals,
           rank() OVER (PARTITION BY district ORDER BY rentals DESC) AS place,
           round(100.0 * rentals
                 / nullif(sum(rentals) OVER (PARTITION BY district), 0), 1) AS percent
    FROM   per_station
)
SELECT   district, place, name, rentals, percent
FROM     ranked
WHERE    place <= 3
ORDER BY district, place, name;
```

## TABLE This or that
| Aspect | Join | EXISTS | Window function |
| Question | Data from both tables | Is there a match? | Compare with neighbours |
| Can multiply rows | Yes | No | No |
| Example | Rental with name | Customers with a rental | Newest per customer |
| Choose when | You show columns of both | You only filter | Rank, total, difference |

## TEXT Level 4: Architect
Do the work where the data is. Transferring a million rows to add them up in the program costs a thousand times more than a sum in the database. On the other hand, the database is the part that is hardest to extend. Complicated evaluations over years do not belong on the server that handles the rentals, but on a copy or in an analytical store.

ORMs are useful for simple reading and writing of objects. For reports and lists, write SQL. A mixture is normal and no sign of bad design. Look at which statements the ORM sends.

Put queries in version control, give them names, and test them against the real database product. A query is code.

## TEXT A design decision
The start page shows for each of 300 stations the free bikes and today's rentals. Option one: a query per station. Option two: one query with two joins. Option three: two combined queries, put together in the program.

The team chooses option three. Option one needs 600 queries. In option two, bikes and rentals multiply each other, and both numbers are wrong. Two clear statements, each with one result per station, are quick and easy to understand. A single statement with two CTEs would be equally right.

## LIST Common mistakes
- SELECT * in the program. New columns are transferred for nothing. Name the columns.
- Condition on the right table in WHERE after a LEFT JOIN. It becomes an inner join. Put it into ON.
- BETWEEN with times. The last day is missing or counted twice. Use from and smaller than.
- NOT IN with possible empty values. The result is empty. Use NOT EXISTS.
- DISTINCT against doubles without knowing why they arise. The wrong join stays. Look for the cause.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | WHERE or HAVING? | Rows before, groups after |
| Working | Customers without a rental? | LEFT JOIN with IS NULL, or NOT EXISTS |
| Advanced | Newest rental per customer? | Window function, row_number |
| Architect | Where do you calculate reports? | Near the data, on a copy, limits |

## LIST Remember
- Describe the result, not the way.
- After each join, check the number of rows.
- Combine first, then join.
- NULL is neither true nor false.
- Values only as parameters.
- Leave the column alone in conditions.
- One query instead of a loop.

# Questions

## CODING MEDIUM
Write a query that returns the most recent rental of each customer, with only one row per customer.
ANSWER: `row_number()` numbers the rentals of each customer, starting with the newest. Then only number 1 is kept. The id as a second sort value makes the result unique if two start at the same time.
WHY: `GROUP BY customer_id` with `max(started_at)` gives only the time, not the other columns of that row. In PostgreSQL there is also the short form `DISTINCT ON (customer_id)`.
EXAMPLE:
```sql
SELECT customer_id, id, started_at, price_cents
FROM (
    SELECT r.*,
           row_number() OVER (PARTITION BY customer_id
                              ORDER BY started_at DESC, id DESC) AS n
    FROM   rental r
) AS numbered
WHERE n = 1;
```

## MULTIPLE_CHOICE HARD
`SELECT * FROM customer WHERE id NOT IN (SELECT customer_id FROM complaint)` returns no rows, although most customers have never complained. Why?
OPTIONS:
(*) `complaint.customer_id` contains at least one NULL
( ) `NOT IN` works only with numbers up to 1,000
( ) The subquery needs `DISTINCT`
( ) `customer.id` has no index
ANSWER: With NULL in the list, the comparison "id is not equal to NULL" gives unknown. So the whole condition is never true for any row.
WHY: `NOT EXISTS (SELECT 1 FROM complaint c WHERE c.customer_id = customer.id)` does what is meant. The case is nasty, because the query works for months until the first complaint without a customer arrives.

## THEORY MEDIUM
What is the difference between a condition in `ON` and in `WHERE` with a `LEFT JOIN`?
ANSWER: `ON` decides which rows of the right table match. If none does, the left row stays, with NULL on the right. `WHERE` filters afterwards. A condition there on a column of the right table throws out the rows with NULL, so the left join effectively becomes an inner join. Example: all stations with their rentals today; the day belongs in `ON`, otherwise the stations without rentals disappear.
WHY: The one useful exception is `WHERE right.id IS NULL`: this deliberately finds rows without a partner.

## CODE_OUTPUT HARD
Rental 1 cost 10 and has two payments of 5 each. Rental 2 cost 20 and has one payment of 20. What does this Python program print?
```python
import sqlite3

db = sqlite3.connect(":memory:")
db.executescript("""
CREATE TABLE rental (id INT, price INT);
CREATE TABLE payment (rental_id INT, amount INT);
INSERT INTO rental VALUES (1, 10), (2, 20);
INSERT INTO payment VALUES (1, 5), (1, 5), (2, 20);
""")
print(db.execute("""
    SELECT sum(r.price), sum(p.amount)
    FROM rental r JOIN payment p ON p.rental_id = r.id
""").fetchone())
```
ANSWER: It prints `(40, 30)`. By the join, rental 1 appears twice, once for each payment. So its price is added twice: 10 + 10 + 20. The payments are right with 30, because each occurs once.
WHY: The right way is to sum the payments per rental first and then join. Such errors are discovered late, because the numbers look plausible.

## SCENARIO MEDIUM
A page with 50 rentals takes four seconds. In the log you see 151 SQL statements. What is happening, and what do you do?
ANSWER: 151 is 1 plus 3 times 50. The program loads 50 rentals and then, for each one, customer, bike and station separately. This is the N+1 problem, typical of an ORM that loads relations only when they are touched. Each statement is quick, but the round trips add up. I load everything with one query and joins, for example with a fetch join or a projection for exactly this page. Afterwards I add a test that counts the statements, so that it does not come back.
WHY: Faster hardware or an index changes little here, since the time goes into 151 trips. The number of statements per request is a good value for monitoring.

## THEORY HARD
How do prepared statements protect against SQL injection, and where do they not help?
ANSWER: The statement with placeholders and the values are sent separately. The database analyses the statement first; a value is then only data, whatever it contains. So `' OR 1=1 --` is simply a strange name. They do not help for parts that cannot be parameters: names of tables and columns, or `ASC` and `DESC`. For these I use a fixed list of allowed values. Nor do they help if a stored procedure or the program puts text together again behind them.
WHY: Escaping by hand is error-prone and depends on the database and the character set. Placeholders solve it at the root, and they are also shorter.

# Subtopic: Indexing

# Lesson

## TEXT Big picture
An index is an additional, sorted structure that lets the database find rows without reading the whole table. Without one, it has to look at every row for each question; with ten million rows, that takes seconds. With a fitting index it is a few steps. This makes indexes the most effective means against slow queries. But each must be maintained with every write, so "an index on everything" is no solution either.

## TEXT Level 1: Basics
Think of a cookbook with 900 pages. Without a register, you leaf through all of it to find recipes with leeks. With the register at the back, you look under L and jump to pages 212 and 640.

If a new recipe is added, the register has to be extended as well. That is the price. Our example is the table rental with ten million rows.

## TABLE Key terms
| Term | Meaning | Small example |
| B-tree | Sorted tree, the usual index | Finds in 3 to 4 steps |
| Sequential scan | Reading the whole table | 10 million rows |
| Index scan | Finding through the index | 12 rows |
| Selectivity | How few rows remain | Customer: very few; open or not: many |
| Composite index | Several columns | customer_id, started_at |
| Covering index | Contains all needed columns | Table is not touched |
| Execution plan | The way the database chooses | EXPLAIN shows it |

## CODE First example
The same query before and after. EXPLAIN shows the way: first the whole table is read and nearly everything is thrown away, then the index leads to the few rows directly.
```sql
EXPLAIN SELECT * FROM rental WHERE customer_id = 4711;
--  Seq Scan on rental
--    Filter: (customer_id = 4711)

CREATE INDEX rental_customer ON rental (customer_id);

EXPLAIN SELECT * FROM rental WHERE customer_id = 4711;
--  Index Scan using rental_customer on rental
--    Index Cond: (customer_id = 4711)
```

## STEPS Level 2: Working knowledge
From a slow query to the right index:
1. Find the queries that cost the most in total, for example with pg_stat_statements.
2. Look at the plan with EXPLAIN (ANALYZE, BUFFERS). It runs the query; so be careful with changes.
3. Look for large scans, and for big differences between estimated and real rows.
4. Build the index from the conditions: first columns compared with equals, then the one with a range or the sorting.
5. In operation, create it with CONCURRENTLY, so that writing goes on.
6. Look at the plan again, with real amounts of data.
7. Remove indexes that are never used.

## DIAGRAM How the database decides
Query -> Planner : is analysed
Statistics -> Planner : how many rows?
Planner -> Read the whole table : many rows match
Planner -> Use the index : few rows match
Use the index -> Rows of the table : jump to each
Read the whole table -> Result : filtered
Rows of the table -> Result : directly

## TEXT Level 3: Advanced
The order in a composite index matters. An index on (customer_id, started_at) is like a phone book by last and first name. It helps for customer alone and for customer with time, but not for time alone.

An index can also save sorting. "The last 20 rentals of a customer" is read directly from (customer_id, started_at DESC), without collecting and sorting all.

The database sometimes ignores an index on purpose. If half of the table matches, reading everything is quicker than millions of jumps. Outdated statistics lead to wrong decisions, so check whether ANALYZE has run.

Some conditions make an index useless: a function around the column, a comparison with another type, or LIKE '%park' with the wildcard in front. An index on the expression, such as lower(email), or a special type for text search helps.

Partial indexes contain only interesting rows, such as WHERE ended_at IS NULL. With 200 open rentals out of ten million, this index is tiny and always in memory.

Each index costs on every insert, often on updates, and takes space in memory that the data also needs. Ten indexes on a table that is written a lot are a brake.

## CODE Production example
Two indexes for two real questions. They are better than single ones on each column: the first delivers the list of a customer already sorted and, thanks to INCLUDE, without looking into the table. The second contains only the open rentals. CONCURRENTLY avoids blocking the writers.
```sql
-- "my last 20 rentals" on every opening of the app
CREATE INDEX CONCURRENTLY rental_customer_recent
    ON rental (customer_id, started_at DESC)
    INCLUDE (price_cents, ended_at);

-- "open rentals for more than 24 hours", every minute by a job
CREATE INDEX CONCURRENTLY rental_open
    ON rental (started_at)
    WHERE ended_at IS NULL;

-- which indexes are never used? (statistics since the last reset)
SELECT relname, indexrelname, idx_scan,
       pg_size_pretty(pg_relation_size(indexrelid)) AS size
FROM   pg_stat_user_indexes
WHERE  idx_scan = 0
ORDER  BY pg_relation_size(indexrelid) DESC;
```

## TABLE This or that
| Type | Good for | Not for |
| B-tree | Equal, larger, smaller, sorting | Text in the middle |
| Hash | Only equal | Ranges, sorting |
| GIN | Text search, JSON, arrays | Quick single writes |
| BRIN | Huge tables in order of time | Scattered values |
| Choose when | B-tree nearly always | The others for a special need |

## TEXT Level 4: Architect
Indexes are designed from the queries and not from the tables. So the list of the most important questions belongs in each design, with number per second and expected amount.

Test with realistic amounts. With 1,000 rows everything is quick, and the planner chooses other ways than with ten million. A copy with invented but equally large data finds problems before the release.

Watch the total costs. The query that takes 5 ms but runs a million times an hour is more important than the report of 10 seconds at night.

If a table grows without end, indexes alone will not help some day. Then you divide it by time, move old data away, or answer the question from another store.

## TEXT A design decision
Support searches for customers by parts of the name, "%maier%", and each search takes three seconds with two million customers. Option one: a B-tree on the name. Option two: a trigram index in PostgreSQL. Option three: a separate search engine.

The team chooses option two. The B-tree does not help with a wildcard in front. The trigram index divides names into groups of three letters and makes the search take a few milliseconds, without a new system. If customers were to search for products with typing errors, synonyms and ranking, option three would be worth its operation.

## LIST Common mistakes
- An index on each column. Writing gets slow, and the right one is still missing. Think from the queries.
- Wrong order in a composite index. It is not used. Equals first, then range.
- A function around the column. The index is ignored. Rewrite the condition or index the expression.
- Creating an index in operation without CONCURRENTLY. All writers wait. Use it.
- Testing with little data. The plan is a different one. Use realistic amounts.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does an index do? | Finds without reading all; costs on writing |
| Working | Order in a composite index? | Equals first, then range or sorting |
| Advanced | Why is my index not used? | Many matches, function, type, statistics |
| Architect | How do you plan indexes? | From queries, frequency, amounts |

## LIST Remember
- An index is a sorted register.
- Think from the query.
- Equals first, then range or sorting.
- Few matches: index. Many: full read.
- Partial indexes are small and quick.
- Always look at the plan.
- Remove what nobody uses.

# Questions

## THEORY MEDIUM
In what order do you put the columns of a composite index for `WHERE city = ? AND created_at > ? ORDER BY created_at`?
ANSWER: `(city, created_at)`. First the column that is compared with equals: it leads to one connected area of the index. Within it, the entries are sorted by time, so the range is read from one place on, and sorting is no longer necessary. The other way round, all cities after this time would have to be looked at.
WHY: The often heard rule "the most selective column first" is misleading here. The kind of comparison is more important.

## MULTIPLE_CHOICE MEDIUM
There is an index on `email`. The query `WHERE lower(email) = 'a@b.example'` reads the whole table. What helps best?
OPTIONS:
( ) A second index on `email` in descending order
(*) An index on the expression `lower(email)`
( ) `SELECT email` instead of `SELECT *`
( ) A larger connection pool
ANSWER: The index contains the original values, not those in lower case. An index on the expression contains exactly what is searched for.
WHY: An alternative is to save addresses in lower case from the beginning and to check this with a constraint. A unique index on `lower(email)` also prevents doubles that differ only in capitals.

## SCENARIO MEDIUM
A query takes 8 seconds. The plan shows: estimated 12 rows, actually 900,000, with a nested loop. What do you conclude?
ANSWER: The planner expected few rows and chose a method that is good for that: one lookup per row. With 900,000 it is a disaster. So I look for the cause of the wrong estimate. Often the statistics are out of date, for example after a large import; then `ANALYZE` helps. Or two columns depend on each other, such as city and postcode, and the database multiplies the probabilities; then extended statistics help. After that, the planner usually chooses a hash join by itself.
WHY: Forcing a certain plan cures the symptom and will be wrong again with other data. A good estimate is worth more.

## THEORY HARD
Why does a database sometimes choose to read the whole table although a suitable index exists?
ANSWER: Because it is cheaper. Each hit in the index means a jump to a random place in the table, while reading in sequence brings many rows with each access. From a share of a few percent of the rows, reading everything is often quicker; with small tables always. A query such as `WHERE active = true` with 90 percent active customers therefore ignores the index. For the rare value, a partial index is right. Other causes are outdated statistics or a condition that does not fit the index.
WHY: "Index not used" is not an error message. The question is whether the estimate of the database is right, and EXPLAIN ANALYZE shows that.

## SCENARIO HARD
Writing to a table has become slower and slower. It has 14 indexes. How do you decide which ones can go?
ANSWER: I look at the use in the statistics, on all copies as well, because a report may run only there, and over a period that includes the end of the month and the year. Candidates are: never used; doubles, such as `(a)` beside `(a, b)`; and very similar ones that could be combined. Unique indexes stay, because they enforce rules. I remove one after another, with `DROP INDEX CONCURRENTLY`, keep the statement for creating it again ready, and watch the slowest queries for some days. In parallel, I check whether the indexes are really the brake, or perhaps locks or the disk.
WHY: Removing is quick, creating again on a large table can take an hour. That is why small steps are worthwhile.

## CODE_OUTPUT MEDIUM
SQLite shows its plan in words. What does this Python program print?
```python
import sqlite3

db = sqlite3.connect(":memory:")
db.execute("CREATE TABLE rental (id INTEGER PRIMARY KEY, customer INT, day TEXT)")
db.execute("CREATE INDEX by_customer_day ON rental (customer, day)")


def way(sql):
    plan = db.execute("EXPLAIN QUERY PLAN " + sql).fetchone()[3]
    return plan.split()[0]


print(way("SELECT * FROM rental WHERE customer = 7"),
      way("SELECT * FROM rental WHERE day = '2027-05-01'"))
```
ANSWER: It prints `SEARCH SCAN`. The first query uses the index, because `customer` is its first column. The second asks only for `day`, the second column; without the first, the sorted order does not help, so everything is read.
WHY: It is like looking for a first name in a phone book sorted by last names. For the search by day, an index of its own would be needed.

# Subtopic: Transactions

# Lesson

## TEXT Big picture
A transaction combines several steps into one unit: either all of them take effect or none. If money is taken from one account and the server crashes before it reaches the other, it must not disappear. Before, programs had to tidy up half-finished changes themselves, and often failed. The database takes this over and also makes sure that simultaneous transactions do not disturb each other more than agreed.

## TEXT Level 1: Basics
Think of buying a house at a notary. Money and key change hands in one act. If a signature is missing, nothing happens at all, and everybody goes home as they came.

BEGIN opens the act, COMMIT makes it valid, ROLLBACK undoes everything. Our example is ending a rental: close it, park the bike, note the price.

## TABLE Key terms
| Term | Meaning | Small example |
| Atomicity | All or nothing | Rental closed and bike parked |
| Consistency | Rules hold at the end | No bike without a station |
| Isolation | Others do not see half-finished things | Parallel queries |
| Durability | Confirmed stays confirmed | After a power failure too |
| Row lock | Others wait before changing this row | FOR UPDATE |
| Lost update | One overwrites the change of another | Both read 5, both write 4 |
| Isolation level | How strictly parallel work is separated | Read committed |

## CODE First example
Three changes that belong together. If one fails, for example because the station is full, ROLLBACK takes back the others as well. Nobody else sees a state in between.
```sql
BEGIN;

UPDATE rental
SET    ended_at = now(), end_station_id = 4, price_cents = 450
WHERE  id = 9 AND ended_at IS NULL;

UPDATE bike
SET    station_id = 4
WHERE  id = 17;

INSERT INTO open_payment (rental_id, amount_cents) VALUES (9, 450);

COMMIT;
```

## STEPS Level 2: Working knowledge
Using transactions well:
1. Put exactly that into one transaction which must be true together.
2. Keep it short. Prepare before, tidy up after.
3. No call to other services inside. They can take seconds and cannot be undone.
4. If you read a value and change it depending on this, protect it: a condition in the UPDATE, FOR UPDATE, or a version column.
5. Always lock rows in the same order.
6. Expect that the database ends a transaction because of a conflict. Repeat it as a whole.
7. In a framework, know where a transaction begins and ends, and which errors undo it.

## DIAGRAM A lost update
Clerk A -> Stock is 5 : reads
Clerk B -> Stock is 5 : reads
Clerk A -> Stock is 4 : writes 5 minus 1
Clerk B -> Stock is 4 : writes 5 minus 1
Stock is 4 -> Two sold, one counted : result

## TEXT Level 3: Advanced
The isolation levels differ in which surprises are allowed. Read committed, the default in PostgreSQL, shows each statement the latest confirmed state; two equal queries in one transaction can give different results. Repeatable read shows the whole transaction one picture from the beginning. Serializable behaves as if all ran one after another; for this, the database may end some with an error, and you must repeat.

PostgreSQL and others keep several versions of a row. So readers do not block writers, and vice versa. Only two writers to the same row wait for each other. The old versions must be cleaned up later; a transaction that stays open for hours prevents this, and the table swells.

Write skew is a subtle trap. Two doctors are on call, at least one must stay. Both ask at the same time "are there two?", both see yes, and both sign off, each in their own row. No row was changed twice, yet the rule is broken. Serializable prevents it, or a lock on a common row.

Deadlocks cannot be ruled out completely. The database notices them and ends one transaction. This is no disaster if the program repeats it.

In Spring, there are two classic traps: a call within the same class goes past the proxy, so @Transactional has no effect; and by default, only unchecked exceptions lead to a rollback.

## CODE Production example
Reserving places safely, and repeating on conflicts. It is better than reading and then writing: the condition in the UPDATE checks and changes in one step. The template repeats the whole transaction when the database reports a conflict, with a small random pause, and gives up after three attempts.
```java
class PlaceReservations {
    private static final int ATTEMPTS = 3;

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;

    PlaceReservations(JdbcTemplate jdbc, TransactionTemplate transaction) {
        this.jdbc = jdbc;
        this.transaction = transaction;
    }

    /** True if a place was still free. */
    boolean reserve(long stationId, long customerId) {
        for (int attempt = 1; ; attempt++) {
            try {
                return Boolean.TRUE.equals(transaction.execute(status -> {
                    int changed = jdbc.update("""
                            UPDATE station SET free_places = free_places - 1
                            WHERE  id = ? AND free_places > 0
                            """, stationId);
                    if (changed == 0) {
                        return false;
                    }
                    jdbc.update("INSERT INTO reservation (station_id, customer_id) VALUES (?, ?)",
                            stationId, customerId);
                    return true;
                }));
            } catch (ConcurrencyFailureException conflict) {   // deadlock, serialization
                if (attempt == ATTEMPTS) {
                    throw conflict;
                }
                LockSupport.parkNanos(ThreadLocalRandom.current().nextLong(20_000_000));
            }
        }
    }
}
```

## TABLE This or that
| Aspect | Condition in UPDATE | FOR UPDATE | Version column |
| Idea | Check and change in one | Lock the row, then think | Notice foreign changes |
| Waiting | Very short | Until commit | None |
| Over several requests | No | No | Yes |
| Choose when | Simple rule, such as stock | Several steps with logic | Form that a person edits |

## TEXT Level 4: Architect
A transaction is valid within one database. This is a strong reason not to divide data too early. As soon as rental and payment are in different services, you need compensation, repetition and intermediate states, which used to be one line.

Isolation is a trade with speed. Most services run well on read committed with careful conditions. Choose serializable where rules reach over several rows and errors are expensive, and measure the repetitions.

Single rows that everybody changes are a brake: a counter for all rentals, the balance of a large account. All wait in line there. Instead write entries and add them up, or divide the counter.

Long transactions often arise unnoticed, for example through a view that is kept open during a slow download. Set a limit in the database.

## TEXT A design decision
When a rental ends, an email with the receipt must be sent. Option one: send inside the transaction. Option two: send after the commit. Option three: write a row "email to send" in the transaction, and let a job send it.

The team chooses option three. In option one, the mail server holds the transaction open, and after a rollback the email has gone out anyway. In option two, a crash between commit and sending loses the email. The row is saved together with the rental; the job repeats until it works. If the email were only an advertisement, option two would be enough.

## LIST Common mistakes
- Reading, calculating, writing without protection. Changes get lost. Condition, lock or version.
- Calling a service in a transaction. Locks are held for seconds. Do it before or after.
- No repetition after a deadlock. The user sees an error. Repeat the whole transaction.
- One transaction for a million rows. Locks and memory. Divide into steps.
- @Transactional on a method called within the same class. It has no effect. Call it from outside.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does ACID mean? | Four properties, example money |
| Working | How do you prevent overselling? | Condition in UPDATE, number of rows |
| Advanced | What is write skew? | Two rows, common rule, serializable |
| Architect | Transaction over two services? | Not possible; saga, outbox |

## LIST Remember
- What must be true together belongs in one transaction.
- Keep it short, without calls to the outside.
- Protect reading and then writing.
- Same order of locks.
- Repeat after a conflict.
- Know the default of your database.
- Avoid single hot rows.

# Questions

## THEORY HARD
Explain the isolation levels read committed, repeatable read and serializable with their typical anomalies.
ANSWER: In read committed, each statement sees what was confirmed at its start. Two equal queries can differ (non-repeatable read), and reading and then writing can lose changes. In repeatable read, the transaction works with one picture; in PostgreSQL, an attempt to change a row that somebody else has changed meanwhile fails with an error. Write skew remains possible. Serializable guarantees a result as if all had run one after another; conflicts are ended with an error, so the program must repeat them.
WHY: The names are standardised, the behaviour differs between products. In MySQL with InnoDB, repeatable read is the default and works partly differently. Look it up for your database.

## MULTIPLE_CHOICE MEDIUM
Two requests read `stock = 5` at the same time, each subtracts 1 in the program and writes 4. How do you correct this most simply?
OPTIONS:
( ) Put both statements into a transaction with read committed
( ) Read the value twice before writing
(*) `UPDATE item SET stock = stock - 1 WHERE id = ? AND stock > 0`
( ) Add an index on `stock`
ANSWER: The database calculates with the current value and locks the row while doing so. The second request waits briefly and then calculates with 4. The condition also prevents a negative stock.
WHY: A transaction alone does not help at this level, because reading does not lock. That is the most common misunderstanding about transactions.

## SCENARIO MEDIUM
In a Spring service, `@Transactional` is on the method `saveAll`. When an error occurs in the middle, the first records are still in the database. What do you check?
ANSWER: Four things. Is the method called from within the same class? Then the call goes past the proxy, and there is no transaction. Is it `private` or `final`, so that the proxy cannot intercept it? Is the error a checked exception? By default, only unchecked ones lead to a rollback; `rollbackFor` changes that. Is the exception caught and swallowed inside the method? Then Spring sees no error. A log of transactions on debug level shows quickly whether one begins at all. I secure the solution with a test that provokes the error and counts the rows.
WHY: The annotation looks like a guarantee but is only a wish to the framework. Without a test, one notices the gap in an emergency.

## THEORY MEDIUM
What is the difference between `SELECT ... FOR UPDATE` and a version column?
ANSWER: `FOR UPDATE` locks the rows until the end of the transaction. Others who want to change them wait. It fits short transactions with some logic between reading and writing. A version column does not lock: when saving, `WHERE id = ? AND version = ?` checks whether anybody was faster. If no row is changed, there is a conflict that must be handled. It fits when a person edits a form for minutes, because no transaction may stay open that long.
WHY: With many conflicts, locking is better, because repeating is expensive. With few, the version is better, because nobody waits.

## CODE_OUTPUT MEDIUM
What does this Python program print?
```python
import sqlite3

db = sqlite3.connect(":memory:")
db.execute("CREATE TABLE account (name TEXT, cents INT CHECK (cents >= 0))")
db.execute("INSERT INTO account VALUES ('a', 100), ('b', 0)")
db.commit()

try:
    with db:                          # commit at the end, rollback on an error
        db.execute("UPDATE account SET cents = cents + 150 WHERE name = 'b'")
        db.execute("UPDATE account SET cents = cents - 150 WHERE name = 'a'")
except sqlite3.IntegrityError:
    print("refused")
print(db.execute("SELECT cents FROM account ORDER BY name").fetchall())
```
ANSWER: It prints `refused` and `[(100,), (0,)]`. The first statement worked, but the second breaks the rule that no balance may be negative. The whole transaction is undone, including the 150 for b.
WHY: Without the transaction, b would keep 150 that nobody has paid. The rule in the table and atomicity work together here.

## SCENARIO HARD
At peak times, all requests that end a rental wait for each other. You find that each one updates the row `statistics` with the total number of rentals. What is wrong, and what do you propose?
ANSWER: All transactions need the lock on the same row and hold it until their commit, so they run one after another, no matter how many servers there are. First I ask how exact and how fresh the number has to be. Usually it is enough to count from the rentals once a minute and to save the result. If it must be immediate, I write one row per event into a table and combine them regularly. Another way is to divide the counter into, for example, 16 rows, chosen by chance, and to add them when reading. As an immediate measure, I move the update to the end of the transaction, so that the lock is held for a shorter time.
WHY: Such rows arise harmlessly with little traffic. They set an upper limit for the whole system that hardware does not remove.

# Subtopic: NoSQL choices

# Lesson

## TEXT Big picture
NoSQL is a collective name for databases that do without the relational model: key-value stores, document databases, wide-column stores and graph databases. They arose because large web companies had needs around the year 2005 that a single relational server could not meet: enormous amounts, spread over many machines, always available. Each kind is excellent at a few things and gives up others. The question is not "modern or old", but which accesses you have.

## TEXT Level 1: Basics
Think of ways to store things. A tool cabinet with labelled drawers suits everything. A cloakroom returns the coat for a ticket, extremely quickly, but cannot say how many blue coats there are. A folder per customer has everything about one person in one place.

The cabinet is the relational database, the cloakroom the key-value store, the folder the document database. Our example is a bike rental with several kinds of data.

## TABLE Key terms
| Term | Meaning | Small example |
| Key-value | Value for a key, nothing else | Session by id |
| Document | Nested data as one unit | Customer with addresses |
| Wide column | Huge tables, divided by key | Positions per bike and day |
| Graph | Things and connections | Who knows whom |
| Partition key | Decides on which server it lies | bike_id |
| Replication | Copies on several servers | 3 copies |
| Access pattern | A question that must be quick | Last positions of a bike |

## CODE First example
The same rental as a document. All that the app shows about it is in one place, so one read is enough. Name and model are copies: if the station gets a new name, old documents keep the old one.
```json
{
  "_id": "rental-9",
  "customerId": 7,
  "bike": { "number": 17, "model": "City 3" },
  "start": { "station": "Main Station", "at": "2027-05-04T08:15:00Z" },
  "end": null,
  "events": [
    { "type": "UNLOCKED", "at": "2027-05-04T08:15:02Z" }
  ]
}
```

## STEPS Level 2: Working knowledge
How to choose:
1. Write down the access patterns: which question, how often, how much data, how quickly?
2. Mark what must be true together, for example money and stock.
3. Ask whether a relational database can do it. Usually the answer is yes, also with JSON columns and full-text search.
4. If not, name the exact reason: amount, write rate, structure, response time.
5. Choose the kind that fits this pattern, and check what it gives up.
6. Try it with realistic amounts, including the failure of a server.
7. Count the operation: backup, updates, knowledge, monitoring.

## DIAGRAM Several stores in one system
Rental service -> PostgreSQL : rentals, money
Rental service -> Redis : sessions, limits
Bikes -> Position service : every 10 seconds
Position service -> Cassandra : by bike and day
Rental service -> Position service : last positions
PostgreSQL -> Search index : changes
App -> Search index : search stations
App -> Rental service : rent

## TEXT Level 3: Advanced
In relational databases you model the data and then ask any question. In wide-column and key-value stores it is the other way round: you begin with the question and build a table for it. For a second question, you often store the data a second time. That is quick to read and laborious when requirements change.

The partition key decides on success or failure. It should distribute evenly and occur in every query. With "day" as the key, all writes of today land on one server. With bike and day together, the load is spread, and no partition grows without end.

Many of these systems let you choose per request how many copies must answer. If writing and reading together reach more than the number of copies, for example 2 and 2 of 3, a read meets the latest write. Fewer is quicker and may be out of date.

"Without a schema" is not quite true. The schema has moved from the database into the program, and every program that reads must cope with all old forms. Document databases therefore offer rules for validation; use them.

A document grows easily. If events are appended without end, each read becomes heavier, and at some point the limit is reached, 16 MB in MongoDB. Lists that grow without limit get their own documents.

## CODE Production example
Positions of bikes in Cassandra. It is better than one row per bike with a growing list: the partition of bike and day stays small, the newest values come first and are read in one go, and old data disappears by itself after 30 days.
```sql
CREATE TABLE position_by_bike_and_day (
    bike_id   bigint,
    day       date,
    at        timestamp,
    latitude  double,
    longitude double,
    PRIMARY KEY ((bike_id, day), at)
) WITH CLUSTERING ORDER BY (at DESC)
  AND default_time_to_live = 2592000;   -- 30 days in seconds

-- the question this table was built for
SELECT at, latitude, longitude
FROM   position_by_bike_and_day
WHERE  bike_id = 17 AND day = '2027-05-04'
LIMIT  50;
```

## TABLE This or that
| Kind | Strong at | Gives up | Example |
| Relational | Any question, rules, transactions | Simple distribution | PostgreSQL |
| Key-value | Speed by key | Searching by content | Redis, DynamoDB |
| Document | A whole thing in one read | Easy joins | MongoDB |
| Wide column | Very many writes, huge amounts | Free queries | Cassandra |
| Graph | Connections over many steps | Mass evaluation | Neo4j |

## TEXT Level 4: Architect
Each additional database is a permanent obligation: security updates, backups, restore exercises, monitoring, knowledge in the team, and data that must be kept in step between the systems. This price is paid each month, the benefit must be greater.

If you use several, appoint one as the truth for each kind of data. The others are derived and can be rebuilt. Fill them by events or from the change log, never by writing twice from the program.

Managed offers in the cloud take away much of the operation, but tie you to the provider. Compare the cost at your expected amount: some charge per request, and a wrong access pattern becomes expensive.

Look beyond the labels too. Relational databases can store JSON, document databases can do transactions. The differences lie in what is simple and what is quick.

## TEXT A design decision
A startup wants to use MongoDB for the bike rental, "because we do not know the schema yet". Option one: MongoDB. Option two: PostgreSQL with migrations. Option three: PostgreSQL, with a JSON column for uncertain things.

The team chooses option three. Rentals, payments and stock have firm relations and need rules; exactly here errors cost money. A new column takes minutes with a migration tool. Uncertain details, such as sensor data of new bikes, go into JSON until their form is clear. If the product were a collection of very different forms without relations, option one would be a good choice.

## LIST Common mistakes
- Choosing by fashion. Later, joins and rules are rebuilt in the program. Start from access patterns.
- A partition key with few values. One server gets everything. Check the distribution.
- Relational thinking in a document database. Ten queries per page. Store together what is read together.
- Lists that grow without end in a document. It gets slow and hits the limit. Separate them.
- Writing the same data to two databases from the program. They drift apart. Derive one from the other.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which kinds are there? | Four kinds, one use for each |
| Working | Embed or refer in documents? | Read together, size, change |
| Advanced | What makes a good partition key? | Even, in every query, limited size |
| Architect | Do we need a second database? | Exact reason, cost, one truth |

## LIST Remember
- Begin with the questions, not with the product.
- Relational is a good default.
- Each kind gives something up.
- The partition key decides.
- The schema never disappears, it moves.
- One truth per kind of data.
- Each system has to be operated.

# Questions

## THEORY MEDIUM
When do you embed data in a document, and when do you refer to another one?
ANSWER: I embed what is read together, belongs to exactly one owner and stays limited in number, such as the addresses of a customer. I refer when the data is used by many, changes on its own, or grows without limit, such as the rentals of a customer or the details of a station. Sometimes a mixture is right: the reference plus the name as a copy for display.
WHY: With each copy, ask what happens when the original changes. The station name in a finished rental may stay old; the current price in a basket may not.

## THEORY HARD
Why is the choice of the partition key so important in a distributed database? Give a bad and a good example.
ANSWER: The key decides on which server a row lies. If it has few or unequal values, single servers get most of the load, and adding more does not help. Bad for sensor values: the date, because all writes of today go to one place. Also bad: only the bike id over years, because the partition grows without limit. Good: bike and day together; that distributes, and each partition stays small. The key must also be known in the most important query, or all servers have to be asked.
WHY: It can hardly be changed later, because all data has to be written again. This decision therefore deserves a test with real distribution.

## MULTIPLE_CHOICE MEDIUM
For which task is a graph database clearly better suited than a relational one?
OPTIONS:
( ) Storing sessions with an expiry time
( ) Monthly revenue per station
( ) Storing bills with fixed columns, strict rules and exact sums
(*) Finding how two accounts are connected over up to six steps
ANSWER: Following connections over many steps is what it is built for. In SQL, each step would be another join of the table with itself, or a recursive query that quickly becomes slow.
WHY: For two steps, SQL is quite sufficient. Sessions belong in a key-value store, revenue and bills in a relational database.

## SCENARIO MEDIUM
A team stores customers in MongoDB. Each document contains all rentals of the customer as a list. For most it is quick, but for some business customers, opening takes seconds. What do you recommend?
ANSWER: The list grows without limit. Business customers have tens of thousands of rentals, and each read loads the whole document, although only the last ten are shown. I would store rentals as separate documents with the customer id and an index on customer and time. The customer document keeps at most the last five for the overview. The change goes in steps: write new ones in both places, transfer the old ones, move the readers over, then remove the list. Until then, a projection with `$slice` can limit what is transferred.
WHY: "What is read together is stored together" is only half the rule. The other half is: only if the amount is limited.

## CODING MEDIUM
Uncertain sensor data should be kept in PostgreSQL as JSON. Write the table, an index, and a query for all bikes whose last report shows a battery below 20 percent.
ANSWER: The certain parts are normal columns, the varying part is `jsonb`. `DISTINCT ON` picks the newest report per bike, with the help of the index. After that, the value is read from the JSON and converted.
WHY: As soon as the battery level is asked for regularly, it should become a column of its own, with type and rule. Before converting, `?` or a check of the type protects against reports without this field.
EXAMPLE:
```sql
CREATE TABLE bike_report (
    bike_id     bigint      NOT NULL,
    reported_at timestamptz NOT NULL DEFAULT now(),
    data        jsonb       NOT NULL,
    PRIMARY KEY (bike_id, reported_at)
);

SELECT bike_id, (data ->> 'battery')::int AS battery
FROM (
    SELECT DISTINCT ON (bike_id) bike_id, data
    FROM   bike_report
    ORDER  BY bike_id, reported_at DESC
) AS latest
WHERE jsonb_typeof(data -> 'battery') = 'number'
AND   (data ->> 'battery')::numeric < 20;
```

## SCENARIO HARD
Management has read that competitors use a "NoSQL database for web scale" and wants to replace PostgreSQL. You have 40 requests per second. How do you respond?
ANSWER: I first ask about the concern behind it: is something slow, or is growth expected? Then I show figures: 40 requests per second are far from the limit; a single well-equipped server handles thousands. I name what we would lose: transactions for money, foreign keys, free evaluations, the knowledge of the team; and what the move would cost in months. Then I offer what really helps against the concern: a load test with ten times the traffic, a list of the slowest queries, a read copy, and a written limit from which we will think again. If a single part ever needs something special, such as positions, we can move just this one.
WHY: The competitor may have a thousand times the traffic, or a mistake that it does not talk about. Decisions need one's own figures.

# Subtopic: Schema migrations

# Lesson

## TEXT Big picture
A schema migration is a change to the structure of the database that is stored as a file, has a version and is run in the same way everywhere. Before, somebody typed the change by hand on the production server, and test and production slowly drifted apart. With migrations the database is as traceable as the code: each environment can be brought to exactly the same state. The difficult part is changing a table with millions of rows while users are working.

## TEXT Level 1: Basics
Think of the building plan of a house that is lived in. Each change gets a number and a drawing: 12, new door; 13, pipe moved. Whoever builds the same house follows the drawings in order and gets the same result.

And nobody tears out the only stairs before the new ones stand. Our example is the table customer of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Migration | Numbered change as a file | V12__add_phone.sql |
| Migration tool | Runs missing ones in order | Flyway, Liquibase |
| History table | Which have already run | flyway_schema_history |
| Checksum | Notices files changed later | Start is refused |
| Backfill | Filling existing rows | Phone from old table |
| Expand and contract | Add first, remove later | Two releases |
| Lock timeout | Give up instead of waiting | 2 seconds |

## CODE First example
A file for Flyway. The number gives the order, the name says what it does. The tool runs it once per database and remembers this. A file that has run is never changed again; a correction is a new file.
```sql
-- V12__add_phone_to_customer.sql
ALTER TABLE customer
    ADD COLUMN phone text;

COMMENT ON COLUMN customer.phone IS 'International format, for example +49 30 1234567';
```

## STEPS Level 2: Working knowledge
A change without interruption takes several releases:
1. Expand: add the new column, optional and without a rule. The old program does not notice.
2. Release a program that writes to both and still reads the old one.
3. Fill the existing rows in small steps.
4. Release a program that reads the new one.
5. Add rules, such as NOT NULL, now that all rows are filled.
6. Release a program that no longer touches the old one.
7. Contract: remove the old column, some days later.

This looks laborious. For a small table and a program that may stop for a minute, one step is enough.

## DIAGRAM Changing a column in steps
Add new column -> Write to both : release 1
Write to both -> Fill old rows : in small steps
Fill old rows -> Read the new one : release 2
Read the new one -> Add the rules : all filled
Add the rules -> Stop using the old : release 3
Stop using the old -> Drop old column : days later

## TEXT Level 3: Advanced
During a rolling release, old and new versions of the program run at the same time. So each migration must fit both. A renamed column breaks the old version in the same second.

Most changes to a table need a very strong lock, even if only for a moment. The danger is the queue: if a long query is running, the ALTER waits for it, and all following queries wait behind the ALTER. After a few seconds everything stands still. Set a short lock timeout and repeat.

Know which changes are quick. In PostgreSQL, adding a column with a fixed default is immediate since version 11. Changing a type usually rewrites the whole table. A new rule can be added with NOT VALID, which does not check the existing rows, and checked later with VALIDATE CONSTRAINT, without blocking writers.

CREATE INDEX CONCURRENTLY cannot run in a transaction, so this migration needs its own file and a setting in the tool. If it fails, an invalid index remains, which you must drop.

Filling millions of rows does not belong in the migration that runs at the start of the program. The start would take an hour, and the platform would kill it. Use a separate job in small steps.

Going back is rarely possible with a file "down". A dropped column is not brought back by that, the data is gone. Safer is: each step fits the previous version, so you can simply take back the program.

## CODE Production example
Adding a required reference to a large table without stopping anyone. It is better than a single ALTER with everything, which would lock both tables while millions of rows are checked. Each part is a file of its own.
```sql
-- V20__customer_home_station.sql : quick, short locks
SET lock_timeout = '2s';
ALTER TABLE customer ADD COLUMN home_station_id bigint;
ALTER TABLE customer
    ADD CONSTRAINT customer_home_station
    FOREIGN KEY (home_station_id) REFERENCES station (id) NOT VALID;

-- separate job, repeated until 0 rows are changed
UPDATE customer
SET    home_station_id = 1
WHERE  id IN (SELECT id FROM customer
              WHERE home_station_id IS NULL
              ORDER BY id LIMIT 5000);

-- V21__customer_home_station_rules.sql : checks without blocking writers
ALTER TABLE customer VALIDATE CONSTRAINT customer_home_station;
ALTER TABLE customer
    ADD CONSTRAINT home_station_required
    CHECK (home_station_id IS NOT NULL) NOT VALID;
ALTER TABLE customer VALIDATE CONSTRAINT home_station_required;
```

## TABLE This or that
| Aspect | Versioned SQL files | Generated by the ORM | By hand |
| Traceable | Yes | Partly | No |
| Same everywhere | Yes | Usually | No |
| Control over locks | Full | Little | Full |
| Choose when | Always in production | Prototype, tests | Never, except in an emergency |

## TEXT Level 4: Architect
Separate the release of the database from that of the program. If the migration goes first and fits both versions, the program can be released and taken back at any time. This is the basis for releasing several times a day.

Only one service should change a table. If three share it, each change needs an agreement of three teams, and nobody knows who is still reading the old column.

Test with real amounts. A migration that takes 50 ms with 1,000 rows can lock for ten minutes with 50 million. A run on a copy shows duration and locks before the night.

Plan the removal at the same time as the addition, as a ticket with a date. Otherwise the database fills up with columns that nobody dares to touch.

## TEXT A design decision
The column status is to become a fixed set of values instead of free text. The table has 80 million rows. Option one: change the type to an enumeration. Option two: a CHECK rule, first not validated. Option three: a table of values with a foreign key.

The team chooses option two. Changing the type would rewrite the table and lock it for minutes. The rule applies to new rows at once, the old ones are corrected in steps and then validated. If the values needed their own names, order and translations, option three would be right.

## LIST Common mistakes
- Changing a file that has already run. Environments differ, the tool refuses. Write a new one.
- Renaming a column in one step. The old version breaks during the release. Expand and contract.
- No lock timeout. One long query stops everybody. Set two seconds and repeat.
- Filling millions of rows at the start of the program. It is killed. Use a separate job.
- Letting the ORM change production automatically. Surprises and data loss. Only check there.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why migration files? | Order, same state, traceable |
| Working | How do you make a column required? | Add, fill, rule afterwards |
| Advanced | Why can a quick ALTER stop everything? | Queue behind a long query, timeout |
| Architect | How do you go back? | Each step fits the previous version |

## LIST Remember
- A file that has run is never changed.
- Old and new program run at the same time.
- Add first, remove last.
- Short locks with a timeout.
- Fill in small steps, outside the start.
- Go back with the program, not with the database.
- Only one service owns a table.

# Questions

## THEORY MEDIUM
Why must you not change a migration file that has already run in production?
ANSWER: The tool has remembered it as done and does not run it again. So production stays as it was, while a new environment gets the changed version: the two differ without anybody noticing. Tools such as Flyway therefore save a checksum and refuse to start when it no longer fits. A correction is a new migration with the next number.
WHY: As long as the file has run only on your own computer, you may change it and rebuild your database. After the merge the rule applies.

## MULTIPLE_CHOICE HARD
An `ALTER TABLE ... ADD COLUMN` normally takes milliseconds. This time, all queries on the table stop for four minutes. What is the most likely cause?
OPTIONS:
(*) The ALTER waited for a long query, and all others queued up behind it
( ) Adding a column always reads the whole table
( ) The new column has no index
( ) The migration tool calculates checksums for all rows before each change
ANSWER: The ALTER needs an exclusive lock and stands in the queue. Everyone who comes after it waits as well, even simple reads. With `lock_timeout = '2s'`, it would give up after two seconds and could be repeated.
WHY: Therefore "it is only a quick change" is not enough as a check. What else is running at this moment is decisive.

## SCENARIO MEDIUM
The column `name` is to be divided into `first_name` and `last_name`. The program runs on six servers with rolling releases. Describe your steps.
ANSWER: Release 1: a migration adds both columns as optional, and the program writes all three but still reads `name`. Then a job fills the existing rows in small steps; names that cannot be divided clearly go on a list for checking. Release 2: the program reads the new columns; `name` is still written, so that I can go back. Release 3: `name` is no longer used; if the database requires it, that rule goes first. Some days later, a last migration drops the column. After each step, the previous version of the program still works.
WHY: In between, a row can be changed by an old server that knows only `name`. So the filling job must run again after release 1 is everywhere, or a trigger must keep both in step.

## THEORY HARD
How do you add a NOT NULL rule to a column in a very large PostgreSQL table without blocking writers for long?
ANSWER: First, the program must fill the column for all new rows, and a job fills the old ones. Then I add a check: `ADD CONSTRAINT ... CHECK (x IS NOT NULL) NOT VALID`. This needs only a short lock and applies to new rows at once. `VALIDATE CONSTRAINT` then reads the whole table, but lets others write meanwhile. After that, `SET NOT NULL` is quick, because since version 12 PostgreSQL uses the validated check as proof and does not read again. The check can then be dropped.
WHY: A direct `SET NOT NULL` reads the whole table under an exclusive lock. With 100 million rows, that is an outage of minutes.

## SCENARIO HARD
A release at 10:00 contained a migration that dropped a column. At 10:20 you notice that the monthly report still needs it. What do you do, and what do you change in the process?
ANSWER: First I check what is affected now: does only the report fail, or do requests of users too? Then I bring the data back from a restore to a separate database at the state of 9:59, and copy the column by primary key into the running one; I do not reset the whole production, or all rentals since then would be lost. For the process: dropping is its own step, days after the last use. Before that, I look for users: search the code, look at the statements in the database statistics, ask the teams that evaluate data. A rename to something like `old_price_unused` first shows forgotten readers and can be undone in a second.
WHY: Adding can be taken back, dropping cannot. This difference deserves its own rule and a second pair of eyes.

## CODING MEDIUM
Write a Java method that fills a new column in small steps until everything is done, and that can be stopped and started again.
ANSWER: Each step changes at most a fixed number of rows in its own short transaction. Which rows are still open follows from the data itself, so no separate memory is needed. A short pause leaves room for others. The loop ends when nothing is left to do.
WHY: `FOR UPDATE SKIP LOCKED` skips rows that a user is just changing, so that nobody waits; the next round catches them. If rows cannot be filled, the condition must exclude them, or the loop never ends.
EXAMPLE:
```java
class PhoneBackfill {
    private final JdbcTemplate jdbc;

    PhoneBackfill(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    long run(int stepSize, Duration pause) throws InterruptedException {
        long total = 0;
        while (true) {
            int changed = jdbc.update("""
                    UPDATE customer SET phone = coalesce(old_phone, '')
                    WHERE  id IN (SELECT id FROM customer
                                  WHERE  phone IS NULL
                                  ORDER  BY id
                                  LIMIT  ?
                                  FOR UPDATE SKIP LOCKED)
                    """, stepSize);          // one statement = one short transaction
            if (changed == 0) {
                return total;
            }
            total += changed;
            Thread.sleep(pause);
        }
    }
}
```
