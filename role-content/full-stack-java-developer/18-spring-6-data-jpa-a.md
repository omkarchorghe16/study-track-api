# Topic: Spring Framework and Spring Boot

# Subtopic: Spring Data JPA

# Lesson

## TEXT Big picture
A table has rows and foreign keys, Java has objects and references. Translating between them by hand means writing SQL, reading each column and setting each field, for every table again. JPA is the standard that describes this translation with annotations, Hibernate is the library that carries it out, and Spring Data JPA adds repositories, so that common queries need no code at all. This saves much work. It also hides when SQL is sent and how much. Most problems in practice come from exactly this, and so this part of the topic keeps asking: which SQL is created here?

## TEXT Level 1: Basics
Think of an assistant in an archive. You say "bring me the file of station 3", change something in it, and put it on the table. In the evening, the assistant compares all files with the originals and enters the changes. You never go into the archive yourself.

The archive is the database, the assistant is Hibernate, the evening is the end of the transaction. Our example is the bike rental with stations and bikes.

## TABLE Key terms
| Term | Meaning | Small example |
| JPA | Standard, only interfaces and annotations | @Entity |
| Hibernate | Library that implements JPA | Creates the SQL |
| Spring Data JPA | Repositories on top of it | JpaRepository |
| Entity | Class for a table | Bike |
| Persistence context | Objects known in this transaction | Bike 7 exists once |
| Dirty checking | Finding changes by comparing | setPrice is enough |

## CODE First example
An entity and a repository. The interface has no implementation; Spring creates it at the start. In the service, no save is needed for the change, because the bike was loaded in the same transaction.
```java
@Entity
class Bike {
    @Id @GeneratedValue
    private Long id;
    private int price;

    void changePrice(int price) { this.price = price; }
}

interface BikeRepository extends JpaRepository<Bike, Long> {}

@Service
class PriceService {
    private final BikeRepository bikes;

    PriceService(BikeRepository bikes) { this.bikes = bikes; }

    @Transactional
    public void changePrice(long id, int price) {
        bikes.findById(id).orElseThrow().changePrice(price);
    }
}
```

## STEPS Level 2: Working knowledge
A sensible order for a new table:
1. Write the table as a migration, for example with Flyway. The database is the truth, not the class.
2. Write the entity to match, and have Hibernate only check it: spring.jpa.hibernate.ddl-auto=validate.
3. Set every relationship to lazy.
4. Create a repository with the methods that are needed.
5. Put @Transactional on the methods of the service.
6. Turn records into the answer within the transaction, not later in the controller.
7. Look at the SQL that is created, for each new query.
8. Test with the same database as in production, for example with Testcontainers.

## DIAGRAM The layers
Service -> Repository : findById
Repository -> EntityManager : Spring Data
EntityManager -> Persistence context : already known?
EntityManager -> Hibernate : creates SQL
Hibernate -> Connection pool : borrows
Connection pool -> Database : JDBC

## TEXT Level 3: Advanced
By default, Spring Boot keeps the persistence context open until the answer has been written (spring.jpa.open-in-view=true) and prints a warning about it at the start. This is convenient: lazy relationships can still be loaded in the controller. But then queries run while the JSON is being written, unnoticed, and the connection may stay occupied during it. For new projects, switch it off and load what is needed in the service.

The number of connections limits the service. HikariCP has 10 by default. A transaction that calls a slow web service in the middle holds one of them all the time. With ten such calls, everything stands still.

Inserting many rows needs care. Without hibernate.jdbc.batch_size, each row is a separate trip to the database. With GenerationType.IDENTITY, Hibernate cannot collect inserts at all, since it needs the number at once. Sequences are better for this.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do I map a relationship? | Entities and relationships |
| Can I do this without SQL? | Repositories and derived queries |
| How do I write my own query? | JPQL and native queries |
| Why was it not rolled back? | Transactions with @Transactional |
| Why 101 queries? | N+1 problem and fetch strategies |
| How do I return a million rows? | Pagination and sorting |

## TABLE This or that
| Way | Strength | Choose when |
| Spring Data JPA | Little code, changes are found | Business objects that are changed |
| JdbcClient | Exactly the SQL you write | Reports, simple services |
| jOOQ | SQL checked by the compiler | Much complex SQL |
| Spring Data JDBC | Simple, no hidden loading | Small, clear aggregates |

## TEXT Level 4: Architect
JPA is strong where objects are loaded, changed by rules and saved. It is weak for reports and mass changes. You may combine: JPA for writing, plain SQL for lists and evaluations. Both can take part in the same transaction.

Do not share the tables between services. As soon as a second service reads them, no column can be renamed any more. Offer an API or events instead.

Decide on common rules for all teams: all relationships lazy, open-in-view off, migrations by script, limits for each list. These four prevent most of the well-known incidents.

## TEXT A design decision
A dashboard shows the income per station and month from 20 million rentals. Option one: load entities and add up in Java. Option two: one SQL query with GROUP BY into a record. Option three: a table of its own that is updated every night.

The team chooses option two and measures. If it takes under a second with a suitable index, that is enough. If not, option three follows, as yesterday's figures are sufficient. Option one was never realistic: it would bring 20 million objects into memory.

## LIST Common mistakes
- ddl-auto=update in production. Unplanned changes, nothing can be traced. Migrations and validate.
- Entities in the controller. Hidden queries. Records from the service.
- Web calls within a transaction. The pool runs out. Before or after it.
- Tests only with H2. Different SQL from production. Testcontainers.
- Never looking at the SQL. The problem shows only with real amounts. Log it in development and count.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | JPA, Hibernate, Spring Data: what is what? | Standard, implementation, repositories |
| Working | Why is no save needed? | Persistence context, dirty checking |
| Advanced | What does open-in-view do? | Context until the answer, hidden queries |
| Architect | When not JPA? | Reports, mass changes, plain SQL |

## LIST Remember
- JPA is the standard, Hibernate does it, Spring Data saves code.
- Loaded in the transaction means changes are saved.
- All relationships lazy.
- The table is created by a migration.
- No slow calls within a transaction.
- Always know which SQL is created.

# Subtopic: Spring Data JPA › Entities and relationships

# Lesson

## TEXT Big picture
In the database, a bike belongs to a station because it contains the station's number. In Java, the bike has a reference, and the station perhaps a list. Two views of a single foreign key. JPA must know which class belongs to which table, and which of the two sides writes the key. If this is described well, code with objects reads naturally. If not, there are superfluous tables, lost changes and queries that nobody ordered.

## TEXT Level 1: Basics
Think of luggage tags. Each suitcase carries a tag with the name of its owner. The owner may also have a list of their suitcases, but if list and tag contradict each other, the tag counts.

The bike is the suitcase, station_id is the tag. The side with the tag is the owning side. The list at the station is only a mirror, marked with mappedBy.

## TABLE Key terms
| Annotation | Meaning | Example |
| @Entity | Class belongs to a table | Bike |
| @Id, @GeneratedValue | Key, and who assigns it | Sequence |
| @ManyToOne | Many here belong to one there | Bike to station |
| @OneToMany(mappedBy) | Mirror of it, as a list | Station to bikes |
| cascade | Pass operations on to the children | Save them too |
| orphanRemoval | Removed from the list means deleted | Items of an order |
| @Version | Counter against lost changes | Optimistic locking |

## CODE First example
The simplest and often sufficient form: only the side with the foreign key. LAZY must be written, because the default of @ManyToOne is EAGER.
```java
@Entity
class Station {
    @Id @GeneratedValue
    private Long id;
    private String name;

    protected Station() {}
    Station(String name) { this.name = name; }
}

@Entity
class Bike {
    @Id @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "station_id")
    private Station station;

    protected Bike() {}
    Bike(Station station) { this.station = station; }
}
```

## STEPS Level 2: Working knowledge
Mapping a relationship:
1. Find the table with the foreign key. Its class gets @ManyToOne. This is the owning side.
2. Set fetch = LAZY and an index on the column. Not every database creates one for a foreign key; PostgreSQL does not.
3. Ask whether you need the list on the other side at all. A query is often enough.
4. If yes, @OneToMany(mappedBy = "station"), with the name of the field in Bike.
5. Change both sides in one method, for example station.add(bike). Only the owning side is saved.
6. Set cascade and orphanRemoval only if the children cannot exist without the parent.
7. For many-to-many with further columns, write an entity of its own for the table in between.
8. Store enums with @Enumerated(EnumType.STRING). With numbers, a new constant in the middle changes the meaning of old rows.

## DIAGRAM Station, bikes and rentals
Station -> Bike : list, mirror only
Bike -> Station : station_id, owns
Rental -> Bike : bike_id, owns
Rental -> Customer : customer_id, owns
Rental -> Rental item : cascade, orphanRemoval

## TEXT Level 3: Advanced
A @OneToMany without mappedBy and without @JoinColumn creates a third table. And if you remove one element from the list, Hibernate deletes all rows of it and inserts the remaining ones anew. With 1,000 elements, removing one costs a delete and 999 inserts. mappedBy avoids this.

equals and hashCode are a trap. With a generated key, the id is null before saving and a number afterwards. If hashCode is based on it, the object can no longer be found in a HashSet after saving. Two solutions work: a natural key that never changes, such as the frame number, or equality by id with a constant hashCode. Records cannot be entities, and @Data of Lombok is dangerous because it includes the relationships as well.

CascadeType.ALL on @ManyToOne is almost always wrong: deleting one bike would then delete the station.

save() decides between persist and merge. If the key is assigned by yourself, such as a code, Spring Data cannot recognise that the object is new, and Hibernate first runs a SELECT. @Version of an object type, or the interface Persistable, helps.

@Version protects against lost changes. Hibernate adds "and version = 5" to the UPDATE. If somebody else was faster, no row is hit, and an exception arises.

## CODE Production example
A parent with real children. The list only leaves the class as a copy, and all changes go through methods that keep both sides in agreement. The hashCode is constant, so the object stays findable after saving.
```java
@Entity
@Table(name = "rental")
class Rental {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    @Version
    private Integer version;

    @OneToMany(mappedBy = "rental", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RentalItem> items = new ArrayList<>();

    void add(String bike) { items.add(new RentalItem(this, bike)); }

    void remove(String bike) { items.removeIf(item -> item.bike().equals(bike)); }

    List<RentalItem> items() { return List.copyOf(items); }

    @Override
    public boolean equals(Object other) {
        return this == other
                || other instanceof Rental rental && id != null && id.equals(rental.id);
    }

    @Override
    public int hashCode() { return Rental.class.hashCode(); }
}

@Entity
@Table(name = "rental_item")
class RentalItem {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Rental rental;
    private String bike;

    protected RentalItem() {}
    RentalItem(Rental rental, String bike) { this.rental = rental; this.bike = bike; }

    String bike() { return bike; }
}
```

## TABLE This or that
| Mapping | Result | Choose when |
| Only @ManyToOne | One foreign key, no list | Default |
| Both sides | Additional list | Parent and children belong together |
| @OneToMany alone | Extra table or extra updates | Rarely |
| @ManyToMany | Table in between without further columns | Pure assignment, such as tags |
| @Embedded | Columns in the same table | Address, amount of money |
| @ElementCollection | Table without an entity of its own | Few simple values |

## TEXT Level 4: Architect
Do not map the whole database as one net of objects. If everything is reachable from everything, nobody knows any longer what a change loads and saves. Form small groups with one root, called aggregates: a rental with its items. Between the groups, store only the number, for example customerId.

This limits transactions, makes locks short, and makes it possible to move a part into a service of its own later.

The model for writing need not be the one for reading. For lists and searches, records straight from a query are better.

## TEXT A design decision
A station has 200 bikes and 500,000 past rentals. Should Station contain a list of the rentals? Option one: yes, lazy. Option two: only the reference from the rental, and a query with paging.

The team chooses option two. A lazy list seems harmless, but the first call of size() may load half a million objects. For the items of one rental, it decides differently: there are never more than 20, they are always needed together, and they are deleted together.

## LIST Common mistakes
- @ManyToOne without LAZY. Unnecessary queries. Always write it.
- Only the list changed, not the owning side. Nothing is saved. A method for both.
- Lombok @Data on entities. Endless recursion and loading. Write only what is needed.
- cascade = ALL everywhere. Deletes too much. Only from parent to real child.
- Enum as a number. Wrong meanings later. EnumType.STRING.
- No index on the foreign key. Slow with many rows. Add it in the migration.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the owning side? | It has the foreign key and writes it |
| Working | cascade or orphanRemoval? | Pass on operations, or delete what was removed |
| Advanced | How do you write equals? | id is null before saving, constant hashCode |
| Architect | How far do references go? | Aggregates, otherwise only the number |

## LIST Remember
- The foreign key decides who owns.
- mappedBy means: mirror only.
- LAZY everywhere, also with @ManyToOne.
- cascade only from the parent to its real children.
- hashCode must not change when saving.
- No lists without a natural limit.

# Questions

## THEORY MEDIUM
What is the difference between `cascade = CascadeType.REMOVE` and `orphanRemoval = true`?
ANSWER: `CascadeType.REMOVE` acts when the parent is deleted: its children are deleted too. `orphanRemoval` also acts when a child is only removed from the list of the parent: it then has no parent any more and is deleted. Without it, removing from a list with `mappedBy` changes nothing in the database. Both only fit if the children cannot exist without the parent, such as the items of an order.
WHY: Both load the children and delete them one by one. For very many children, a single `delete` query or `on delete cascade` in the database is much faster, but it goes past the persistence context.

## THEORY HARD
Your entity has a unidirectional `@OneToMany` without `@JoinColumn`. After removing one of 500 elements, the log shows one `delete` and 499 `insert` statements. Why, and how do you solve it?
ANSWER: Without `mappedBy` or `@JoinColumn`, there is a table in between that belongs to the list. For a `List` without an order column, Hibernate cannot name a single row reliably, so it deletes all rows of the parent and inserts the remaining ones again. The solution is a `@ManyToOne` in the child and `mappedBy` in the parent. Then only the row of the child is affected, and the table in between is superfluous. A `Set` would delete the single row, but the additional table would remain.
WHY: With three elements in the test, nobody notices. Therefore the number of SQL statements belongs in a test, not only the result.

## MULTIPLE_CHOICE MEDIUM
`Station` has `@OneToMany(mappedBy = "station") List<Bike> bikes` without cascade. In a transaction, somebody runs `station.getBikes().add(bike)` with a saved bike, and nothing else. What is in the database afterwards?
OPTIONS:
( ) `station_id` of the bike is set, as the list has changed
(*) Nothing has changed, as only the field `bike.station` is written
( ) An exception arises, because the two sides do not agree
( ) A row in a table between station and bike
ANSWER: `mappedBy` declares the list to be a mirror. When saving, Hibernate only looks at the owning side, that is, the field with the foreign key.
WHY: There is no warning about it. A method `station.add(bike)` that sets both sides makes the mistake impossible.

## CODE_OUTPUT HARD
Setting the id imitates saving by Hibernate. What is printed?
```java
import java.util.*;

public class Main {
    static class ById {
        Long id;
        @Override public boolean equals(Object o) {
            return o instanceof ById b && Objects.equals(id, b.id);
        }
        @Override public int hashCode() { return Objects.hash(id); }
    }

    static class Stable {
        Long id;
        @Override public boolean equals(Object o) {
            return this == o || id != null && o instanceof Stable s && id.equals(s.id);
        }
        @Override public int hashCode() { return 7; }
    }

    public static void main(String[] args) {
        var a = new ById();
        var b = new Stable();
        System.out.println(a.equals(new ById()) + " " + b.equals(new Stable()));
        var x = new HashSet<>(Set.of(a));
        var y = new HashSet<>(Set.of(b));
        a.id = 7L;
        b.id = 7L;
        System.out.println(x.contains(a) + " " + y.contains(b));
    }
}
```
ANSWER: It prints `true false` and `false true`. Two new objects of `ById` are considered equal, because both ids are `null`; a set would therefore keep only one of them. After "saving", its hash has changed, and the set looks in the wrong place. `Stable` keeps its hash and is found.
WHY: A constant hash puts all objects of the class into one place of the set, which is slower for very large sets. For the size of usual lists of an entity it does not matter.

## CODING MEDIUM
Map customers and courses so that for each registration the date is stored, and no customer can be registered twice for the same course.
ANSWER: As the relationship has a column of its own, it becomes an entity with two `@ManyToOne`. The unique constraint in the database prevents duplicates, also with simultaneous requests. The migration must create it; the annotation describes it.
WHY: `@ManyToMany` would have no place for the date. A combined key of both numbers would also be possible, but an id of its own is simpler as soon as other tables refer to the registration.
EXAMPLE:
```java
@Entity
class Customer {
    @Id @GeneratedValue Long id;
}

@Entity
class Course {
    @Id @GeneratedValue Long id;
}

@Entity
@Table(name = "registration", uniqueConstraints =
        @UniqueConstraint(columnNames = {"customer_id", "course_id"}))
class Registration {
    @Id @GeneratedValue Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id")
    Course course;

    @Column(nullable = false)
    LocalDate registeredOn;

    protected Registration() {}

    Registration(Customer customer, Course course, LocalDate registeredOn) {
        this.customer = customer;
        this.course = course;
        this.registeredOn = registeredOn;
    }
}
```

# Subtopic: Spring Data JPA › Repositories and derived queries

# Lesson

## TEXT Big picture
In older projects, there was a class for data access per table, each with the same methods: find, save, delete, all. The difference was often only the name of the table. Spring Data takes over this repetition. You write an interface, and Spring creates the implementation at the start. For simple searches, the name of the method is enough: findByStationNameAndPriceLessThan becomes a query. That is quick to write. The skill lies in knowing when a name is no longer the right tool.

## TEXT Level 1: Basics
Think of ordering in a restaurant by set phrases. "Coffee, without sugar" is understood by everyone without a recipe. For a dish with ten special wishes, you had better write it down.

The method name is the set phrase. In the bike rental, findByCity("Pune") finds all bikes there. For more complicated things there is @Query, covered in the next subtopic.

## TABLE Key terms
| Part of the name | Meaning | Example |
| findBy | Search | findByCity |
| And, Or | Connection | findByCityAndPrice |
| LessThan, Between, In | Comparison | findByPriceLessThan |
| Containing, IgnoreCase | Text search | findByNameContainingIgnoreCase |
| Top3, First | Limit | findTop3ByOrderByPriceAsc |
| existsBy, countBy | Yes or no, number | existsByName |
| OrderBy | Sorting | findByCityOrderByPriceDesc |

## CODE First example
The return type says what is expected. Optional for one or none, List for many. If there are several rows for Optional, an exception arises.
```java
@Entity
class Bike {
    @Id @GeneratedValue Long id;
    String name;
    String city;
    int price;
}

interface BikeRepository extends JpaRepository<Bike, Long> {
    Optional<Bike> findByName(String name);
    List<Bike> findByCityAndPriceLessThan(String city, int price);
    List<Bike> findTop3ByOrderByPriceAsc();
    boolean existsByName(String name);
}
```

## STEPS Level 2: Working knowledge
What happens at the start:
1. Spring finds all interfaces that extend Repository.
2. It creates a proxy for each.
3. Each method name is taken apart and compared with the fields of the entity. A typing error stops the start.
4. The basic methods such as save and findById come from the class SimpleJpaRepository.

In daily work:
5. Use existsBy instead of loading and comparing with null.
6. Return only what is needed: an interface or record with a few fields is a projection.
7. Limit each list, with Top, Limit or Pageable.
8. If the name has more than two or three conditions, use @Query and give the method a name from the business.

## DIAGRAM From the name to the SQL
Method name -> Parser : at the start
Parser -> Entity fields : do they exist?
Entity fields -> Start fails : no
Entity fields -> Prepared query : yes
Prepared query -> SQL : at the call
SQL -> Entity or projection : rows

## TEXT Level 3: Advanced
null has its pitfalls. findByCity(null) becomes "city is null" and finds bikes without a city. But findByCityNot("Pune") becomes "city <> 'Pune'", and in SQL a comparison with null is never true. Bikes without a city are therefore missing from the result.

save does not always mean INSERT. For a new object, persist is called; for one that is not new, merge, which returns another object. Always continue with the return value. Within a transaction, save is superfluous for objects that were loaded there.

deleteByCity("Pune") first loads all bikes and then deletes each one. For 10,000 rows that means 10,001 statements. This is intended, as cascades and callbacks are to work. If you do not need them, use @Query with a delete.

getReferenceById gives a placeholder without a query. That is ideal for setting a foreign key. If the row does not exist, this only shows later.

The basic methods have a transaction of their own, for reading with readOnly = true. If a service calls three of them without @Transactional, there are three transactions, and nothing is rolled back together.

findAll() without a limit is a time bomb. It works for a year and then loads a million rows into memory.

## CODE Production example
Only the methods that are really wanted are offered: the interface extends Repository and not JpaRepository, so nobody can call deleteAll or findAll. The list returns a record, so only three columns are read.
```java
@Entity
class Bike {
    @Id @GeneratedValue Long id;
    String name;
    String city;
    int price;
    String internalNote;
}

record BikeCard(Long id, String name, int price) {}

interface BikeCatalog extends Repository<Bike, Long> {
    Optional<Bike> findById(Long id);

    Bike save(Bike bike);

    List<BikeCard> findByCityOrderByPriceAsc(String city, Limit limit);

    long countByCity(String city);
}

@Service
class BikeSearch {
    private final BikeCatalog bikes;

    BikeSearch(BikeCatalog bikes) { this.bikes = bikes; }

    @Transactional(readOnly = true)
    public List<BikeCard> cheapest(String city) {
        return bikes.findByCityOrderByPriceAsc(city, Limit.of(20));
    }
}
```

## TABLE This or that
| Way | Strength | Choose when |
| Derived query | No query to write | Up to two or three conditions |
| @Query | Readable, any name | Joins, more conditions |
| Specification | Conditions put together at runtime | Search form with optional filters |
| Query by Example | Sample object | Simple equality only |
| Own implementation | Full freedom | Special SQL, JdbcClient |

## TEXT Level 4: Architect
A repository belongs to an aggregate and not to a table. The items of a rental need none of their own, they are changed through the rental. This way nobody can go past the rules.

Decide how strictly you separate. A common way is that the services use the Spring Data interface directly. In a domain that is to be free of technology, there is an interface of its own and an adapter behind it. This costs additional classes and is worthwhile with complex rules, not for simple administration of data.

Generic base repositories for everything look tidy but offer each table operations that it should not have.

## TEXT A design decision
A search form has six optional filters. Option one: a method for each combination, up to 64. Option two: a JPQL query with "(:city is null or b.city = :city)" for each filter. Option three: Specifications that are put together from the filters that are set.

The team chooses option three. Only filters that are set end up in the SQL, so the database can use its indexes. Option two is short, but the database has to plan for all cases at once and often reads the whole table. With two filters, it would have been sufficient.

## LIST Common mistakes
- Ignoring the return value of save. Changes to the wrong object. Continue with the return value.
- findAll without a limit. Memory runs out. Limit or Pageable.
- findBy...Not with columns that can be null. Rows are missing. State the null case explicitly.
- Names over 60 characters. Nobody understands them. @Query.
- Calling findById in a loop. One query each. findAllById once.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How does an interface get its code? | Proxy at the start, SimpleJpaRepository |
| Working | What does findByPriceLessThan do? | Name is taken apart into a query |
| Advanced | What does save do? | persist or merge, return value |
| Architect | One repository per table? | Per aggregate, only the methods needed |

## LIST Remember
- The name is the query, checked at the start.
- Not and null do not go together.
- deleteBy loads first and deletes one by one.
- Projections read fewer columns.
- Every list has a limit.
- One repository per aggregate.

# Questions

## THEORY MEDIUM
What exactly does `save()` of a `JpaRepository` do, and when do you not need it?
ANSWER: It checks whether the entity is new, by default by the version or the id: if it is `null`, the entity is new. New ones go to `persist`, all others to `merge`. `merge` loads the row, copies the values into the loaded object and returns that one; the object passed in remains unattached. So I continue with the return value. I do not need `save()` for objects that were loaded in the same transaction: Hibernate finds the changes by itself and writes them at the commit.
WHY: With an id assigned by yourself, a new object looks like an existing one, and an unnecessary `select` precedes each `insert`. A `@Version` field with an object type or `Persistable` solves this.

## MULTIPLE_CHOICE HARD
10,000 old entries are deleted with the derived method `deleteByCreatedAtBefore(date)`. What happens in the database?
OPTIONS:
( ) One `delete` with a condition on the date
( ) One `delete` with a list of 10,000 ids
(*) One `select`, then one `delete` for each entry
( ) A `truncate`, followed by inserting the remaining ones
ANSWER: Derived delete methods first load the entities and then remove them one by one, so that cascades and callbacks work.
WHY: For mass deletion, `@Modifying` with `@Query("delete ...")` is right, best in portions. It skips cascades and callbacks, so dependent rows must be treated separately.

## CODE_OUTPUT MEDIUM
The table contains three bikes: A in Pune, B in Mumbai, and C without a city (`null`). The repository has the derived methods `findByCity` and `findByCityNot`. What does this print?
```java
System.out.println(bikes.findByCity("Pune").size());
System.out.println(bikes.findByCityNot("Pune").size());
System.out.println(bikes.findByCity(null).size());
```
ANSWER: It prints `1`, `1` and `1`. `findByCityNot("Pune")` finds only B: the SQL is `city <> ?`, and a comparison with `null` is never true, so C is missing. `findByCity(null)` finds C, because Spring Data turns it into `city is null`.
WHY: The two methods together do not give all rows, which hardly anybody expects. If C is to be included, `@Query` with `b.city <> :city or b.city is null` is needed. A `not null` column avoids the question altogether.

## CODING MEDIUM
Write a search over bikes with the optional filters city and maximum price. Only filters that are set should appear in the SQL.
ANSWER: The repository additionally extends `JpaSpecificationExecutor`. Each filter becomes a condition, and only those that are set are collected and connected with "and". If none is set, everything is found, so a limit through `Pageable` is compulsory.
WHY: A fixed query with `:city is null or ...` is shorter, but the database often cannot use an index well for it. The names of the fields are text here; a generated metamodel would have them checked by the compiler.
EXAMPLE:
```java
@Entity
class Bike {
    @Id @GeneratedValue Long id;
    String city;
    int price;
}

interface BikeRepository extends JpaRepository<Bike, Long>, JpaSpecificationExecutor<Bike> {}

@Service
class BikeFilter {
    private final BikeRepository bikes;

    BikeFilter(BikeRepository bikes) { this.bikes = bikes; }

    @Transactional(readOnly = true)
    public Page<Bike> search(String city, Integer maxPrice, Pageable page) {
        Specification<Bike> filter = (root, query, cb) -> {
            var conditions = new ArrayList<Predicate>();
            if (city != null) {
                conditions.add(cb.equal(root.get("city"), city));
            }
            if (maxPrice != null) {
                conditions.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
        return bikes.findAll(filter, page);
    }
}
```

## SCENARIO HARD
Every night, an import reads 50,000 products from a file. For each line, the code calls `findByNumber(number)`, sets the values and calls `save()`. It has no `@Transactional` and takes 40 minutes. How do you make it faster?
ANSWER: Per line, there are at least two transactions and several trips to the database. First I count the statements and measure, then I proceed in this order:
- Read in portions of, for example, 1,000 lines, and per portion one transaction.
- Per portion, load all existing products with one query, `findByNumberIn(numbers)`, into a `Map`.
- Switch on JDBC batching with `hibernate.jdbc.batch_size` and `order_inserts`, and use a sequence, because `IDENTITY` prevents batching of inserts.
- After each portion, `flush()` and `clear()`, so that the persistence context does not grow and the comparison stays quick.
- Check that `number` has a unique index.
If this is not enough, I load the file into a temporary table with `COPY` and transfer it with a single `insert ... on conflict do update`. That is by far the fastest way with PostgreSQL.
WHY: One transaction around everything would also be faster but holds locks for a long time, and an error in the last line discards everything. With portions, the import must be repeatable, which it is thanks to the number as the key.

# Subtopic: Spring Data JPA › JPQL and native queries

# Lesson

## TEXT Big picture
Method names are enough for simple searches. For joins, sums and mass changes, you need a real query language. SQL knows tables and columns, but your code knows classes and fields. JPQL lies between them: it looks like SQL but speaks of entities, and Hibernate translates it for the database in use. If that is not sufficient, you can write native SQL and use everything your database offers. The question is always: how much comfort do you give up for how much power?

## TEXT Level 1: Basics
Think of a tour guide who translates. You say in your language what you want, and they say it in the language of the country. That works in any country. But for a local joke, you have to know the local language yourself.

JPQL is the guide, native SQL the local language. Example: "all bikes of the station with this name" is b.station.name = :name in JPQL, and Hibernate adds the join.

## TABLE Key terms
| Term | Meaning | Example |
| JPQL | Query over entities and fields | select b from Bike b |
| HQL | JPQL plus additions of Hibernate | limit 10 |
| Native query | SQL of the database | nativeQuery = true |
| Named parameter | Placeholder with a name | :city |
| Projection | Only certain fields | A record |
| @Modifying | Query that changes something | update, delete |

## CODE First example
The query names the class Bike and the field station, not the tables. The parameter is never glued into the text.
```java
@Entity
class Station {
    @Id @GeneratedValue Long id;
    String name;
}

@Entity
class Bike {
    @Id @GeneratedValue Long id;
    int price;
    @ManyToOne(fetch = FetchType.LAZY) Station station;
}

interface BikeRepository extends JpaRepository<Bike, Long> {
    @Query("select b from Bike b where b.station.name = :name and b.price <= :max")
    List<Bike> affordable(@Param("name") String name, @Param("max") int max);
}
```

## STEPS Level 2: Working knowledge
Writing a query:
1. Start with JPQL. It is checked at the start of the application, so typing errors show at once.
2. Pass values only as parameters. This prevents SQL injection and lets the database reuse the plan.
3. If you only want to display, select into a record. This saves columns and comparing.
4. Name joins explicitly. b.station.name silently creates an inner join, and bikes without a station are missing.
5. For update and delete, add @Modifying, and a transaction around it.
6. If you need a feature of the database, such as window functions with special syntax or jsonb, use native SQL.
7. Look at the plan with explain analyze, with realistic amounts of data.

## DIAGRAM Which kind of query?
New query -> Simple condition? : start
Simple condition? -> Derived method : yes
Simple condition? -> Special SQL needed? : no
Special SQL needed? -> JPQL with record : no
Special SQL needed? -> Native query : yes
JPQL with record -> Check the plan : always
Native query -> Check the plan : always

## TEXT Level 3: Advanced
Changes by query go past the persistence context. After "update Bike b set b.price = b.price + 10", an object that is already loaded still has the old price, and even findById returns it, since it comes from the context. With clearAutomatically = true, the context is emptied afterwards. With flushAutomatically = true, open changes are written beforehand, otherwise clearing would lose them. The objects you still hold remain old and are no longer attached.

Bulk queries also skip @Version, cascades and callbacks such as @PreUpdate. If other users work with version numbers, add "b.version = b.version + 1" yourself.

Records as results: Spring Data can fill a record directly from "select b.name, b.price". The longer form "select new com.example.NamePrice(b.name, b.price)" also works everywhere in JPA. For a record nested in another class, a dollar sign must be written: Bikes$NamePrice.

Native queries have three weak points. They are not checked at the start. They bind you to one database. And with Pageable, the count query often has to be given explicitly with countQuery.

Sorting from the outside is a danger. A parameter can only stand for a value, not for a column name. Whoever glues in the name opens the door for SQL injection. Use Sort with a list of permitted fields.

An empty list for "in (:ids)" gives no result in most cases, but it saves a trip to the database if you check it beforehand. Very long lists are slow and can exceed the limit for parameters.

## CODE Production example
An evaluation as a record with an explicit left join, so that stations without bikes appear with 0. The price change increases the version and empties the context.
```java
@Entity
class Station {
    @Id @GeneratedValue Long id;
    String name;
}

@Entity
class Bike {
    @Id @GeneratedValue Long id;
    int price;
    @Version Integer version;
    @ManyToOne(fetch = FetchType.LAZY) Station station;
}

record StationStock(String station, long bikes, Double averagePrice) {}

interface StockQueries extends JpaRepository<Bike, Long> {
    @Query("""
            select s.name, count(b.id), avg(b.price)
            from Station s left join Bike b on b.station = s
            group by s.id, s.name
            order by count(b.id) desc, s.name
            """)
    List<StationStock> stock();

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Bike b set b.price = b.price + :amount, b.version = b.version + 1
            where b.station.id = :station
            """)
    int raisePrices(@Param("station") long station, @Param("amount") int amount);
}
```

## TABLE This or that
| Way | Checked at the start | Choose when |
| JPQL | Yes | Default for own queries |
| Native SQL | No | Features of the database |
| Criteria, Specification | Partly | Conditions only known at runtime |
| JdbcClient | No | Reports, without entities |
| View in the database | By the migration | Same evaluation in many places |

## TEXT Level 4: Architect
Being independent of the database is worth less than it sounds. Databases are rarely exchanged, and then the data is the difficult part, not the queries. So use the strengths of your database deliberately, but keep native queries in a few places and test them against the real one.

Evaluations over large amounts do not belong on the database that serves the customers. A read copy or a warehouse of its own protects the daily business.

Agree in the team on where complex SQL is kept: in the repository near its use, or as a view with a migration. Both are fine; a mixture without a rule is not.

## TEXT A design decision
The search is to find bikes by similar text, with typing errors. Option one: JPQL with like '%text%'. Option two: native SQL with pg_trgm of PostgreSQL. Option three: a search engine of its own.

The team chooses option two. like with a percent sign at the front cannot use a normal index and does not forgive errors. An extra search engine would mean a second system that has to be kept up to date. For 50,000 bikes, PostgreSQL is enough. With millions of documents, ranking and several languages, it would choose option three.

## LIST Common mistakes
- Putting values together with a plus sign. SQL injection. Parameters.
- Table names in JPQL. The start fails. Class and field names.
- @Modifying without clearing. Old values continue to be used. clearAutomatically.
- b.station.name in the sorting. Rows without a station are missing. Explicit left join.
- Loading entities for a list on the screen. Unnecessary columns and comparisons. Record.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | JPQL or SQL? | Entities and fields, or tables |
| Working | How do you return only two columns? | Projection into a record |
| Advanced | What is the danger of @Modifying? | Past the context, version, callbacks |
| Architect | When native SQL? | Features of the database, in few places |

## LIST Remember
- JPQL speaks of classes, SQL of tables.
- Values always as parameters.
- Records for display, entities for changing.
- A path such as b.station.name is an inner join.
- Bulk changes go past the context.
- Native queries need a test with the real database.

# Questions

## THEORY MEDIUM
When do you choose a native query instead of JPQL, and what do you lose?
ANSWER: I choose it if I need something that only the database can do, such as `jsonb`, full-text search, `on conflict` or special locks. I lose three things: the check at the start of the application, independence from the database, and the automatic mapping to field names; for paging, the count query often has to be given as well. So I keep native queries in a few places and test them against the real database, for example with Testcontainers.
WHY: "It is faster" is not a good reason on its own. Hibernate translates JPQL into ordinary SQL, and the plan of the database is decisive. Current Hibernate also knows window functions and `limit` in its own language.

## THEORY HARD
`@Query("select b from Bike b order by b.station.name")` returns 180 bikes, although there are 200 in the table. What is the reason?
ANSWER: The path `b.station.name` creates an implicit inner join. 20 bikes have no station, so they drop out of the result, although only the sorting mentions the station. The solution is an explicit join: `select b from Bike b left join b.station s order by s.name`. In addition, one should decide where the bikes without a station are to stand, for example with `nulls last`.
WHY: Nothing in the text of the query suggests a filter, and no error occurs. That is why explicit joins are the better habit. The same happens with derived names that sort across a relationship.

## MULTIPLE_CHOICE MEDIUM
A user may choose the column for sorting. Which solution is safe and works?
OPTIONS:
( ) `@Query("select b from Bike b order by :column")` with the name as a parameter
( ) `"... order by " + column` with all apostrophes removed
( ) A native query with the name as a parameter
(*) Compare the name with a list of permitted fields and pass a `Sort`
ANSWER: The list only lets known fields through, and `Sort` puts them into the query as names of fields.
WHY: A parameter always stands for a value. `order by :column` therefore sorts by a constant text, that is, not at all, and some databases refuse it. Removing apostrophes does not help, as no apostrophe is needed for an attack at this place.

## CODE_OUTPUT HARD
In the database, the bike with the id 1 has the price 10. `raise()` is `@Modifying @Query("update Bike b set b.price = b.price + 10")` without further attributes. All of this runs in one transaction. What is printed?
```java
Bike bike = bikes.findById(1L).orElseThrow();
bikes.raise();
System.out.println(bike.getPrice());
System.out.println(bikes.findById(1L).orElseThrow().getPrice());
```
ANSWER: It prints `10` twice, although the database already contains 20. The query goes past the persistence context. `findById` finds the bike there and does not ask the database at all.
WHY: With `clearAutomatically = true`, the second line would be 20, the first still 10, because the old object is no longer attached. If the bike were changed after `raise()`, Hibernate would write all columns and, without `@Version`, overwrite the new price with an old one.

## CODING MEDIUM
Write a query that returns the name of each customer and the number of their rentals since a certain date, including customers without rentals. Return no entities.
ANSWER: The date condition must be in the `on` part of the left join. The record receives the two values. `count(r.id)` counts only rows that exist, so customers without rentals get 0.
WHY: If the condition stood in `where`, customers without rentals would drop out, since their `r.startedOn` is `null`. This silently turns the left join into an inner one. Also, `count(*)` would return 1 instead of 0.
EXAMPLE:
```java
@Entity
class Customer {
    @Id @GeneratedValue Long id;
    String name;
}

@Entity
class Rental {
    @Id @GeneratedValue Long id;
    LocalDate startedOn;
    @ManyToOne(fetch = FetchType.LAZY) Customer customer;
}

record CustomerActivity(String name, long rentals) {}

interface CustomerQueries extends JpaRepository<Customer, Long> {
    @Query("""
            select c.name, count(r.id)
            from Customer c
            left join Rental r on r.customer = c and r.startedOn >= :since
            group by c.id, c.name
            order by c.name
            """)
    List<CustomerActivity> activitySince(@Param("since") LocalDate since);
}
```

## SCENARIO HARD
Every night, `update Rental r set r.status = 'ARCHIVED' where r.endedAt < :limit` runs over 8 million rows. During this time, customers get timeouts when returning bikes. What is happening, and how do you change it?
ANSWER: The single statement locks all rows it touches until the commit, and this takes minutes. Returning a bike changes the same table and waits if it needs a locked row. In addition, there is a large amount of log and dead rows, and replicas fall behind.
- Work in portions, for example 5,000 rows by id, each in a transaction of its own, with a short pause.
- Choose the rows with `for update skip locked` in native SQL, so that the task gives way to customers instead of waiting for them.
- A partial index on `endedAt` for rows that are not yet archived makes finding them quick.
- Include only rows that are not already archived. Then the task is repeatable after an interruption.
- Set a `lock_timeout`, so that the task gives up and not the customer.
In the long run, I would check whether the status is needed at all: it can be calculated from the date, or the table can be divided by month.
WHY: One big statement is the fastest way for the task itself but the worst for all others. For background work, the effect on neighbours counts and not its own running time.
