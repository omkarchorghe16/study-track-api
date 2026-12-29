# Topic: Cloud and Data

# Lesson

## TEXT Big picture
Every solution needs software to run, data to work with, and a place to run in. This topic is about four decisions behind that: what you buy and what you build, how the data is shaped and who owns it, how the solution grows, and what it all costs. They belong together. A bought product decides where the data lives, the amount of data decides how it must grow, and growth decides the bill. Whoever answers them one by one, in different meetings, gets a solution that does not fit together.

## TEXT Level 1: Basics
Think of opening a small restaurant. Do you bake the bread or buy it? How do you organise the store room, so that everyone finds the flour? What do you do when twice as many guests come on Saturday? And what is left at the end of the month?

A solutions architect asks the same questions about software.

Our example is a chain of 40 garden centres. Customers reserve plants online and collect them in a branch.

## TABLE Key terms
| Term | Meaning | In the garden centre project |
| Build | Develop it yourself | Staff list for collections |
| Buy | Use a finished product | Web shop, email service |
| Master data | Lasting data that many use | Plants, branches |
| Transaction data | Data about single events | Reservations |
| Peak | The highest load that is expected | Saturday morning in April |
| Total cost of ownership | All costs over the whole life | Licence, work, operation, exit |

## STEPS Level 2: Working knowledge
A useful order for the four decisions:
1. Mark which part of the process makes the customer different from others. Consider building there, and buying elsewhere.
2. List the important data, and name one owner for each.
3. Estimate the amounts: today, in the first year, on the worst day.
4. Check whether products and data design can carry these amounts.
5. Calculate the cost over three to five years, with a range.
6. Go back to step 1 if the result does not fit the budget.

## DIAGRAM How the decisions hang together
Process of the customer -> Build or buy : what is special?
Build or buy -> Data design : where does data live?
Data design -> Growth : amounts and access
Growth -> Cost : servers, licences
Build or buy -> Cost : licence or work
Cost -> Build or buy : too expensive?

## TEXT Level 3: Advanced
Most of the cost and most of the risk lie in the connections. A bought shop is ready in weeks, but bringing in plants, prices and stock takes months. So never compare the price of a product with the price of building. Compare the complete ways.

The cloud changes the kind of cost and not only the amount. Instead of buying servers for the largest day, you pay for what runs. This helps a garden centre with ten strong Saturdays a year. It helps little if the load is the same day and night.

Data stays longer than software. Shop products are changed every few years, but the customer history should survive. So plan from the start how the data gets out again.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Should we develop this or buy it? | Build or buy |
| Which data is there, who owns it, how is it shaped? | Data design |
| Does it still work with ten times the load? | Scalability |
| What does it cost, and how sure are we? | Cost estimation |

## TEXT Level 4: Architect
These four decisions bind the customer for years, more than the choice of a programming language. So prepare them so that the customer can really decide: with alternatives, with a range instead of one number, and with the way out.

Consider what the customer's own people can do. A company with three IT employees should buy more and run less. A company whose software is its business should keep the core in its own hands.

## TEXT A design decision
The customer already has a large cloud contract and wants "everything in the cloud". Option one: also move the till system there. Option two: put only the new parts in the cloud, and connect the till system by files. Option three: run the new parts in the head office.

You recommend option two. The till system is under contract until 2029 and works. Moving it would double the project without a benefit for customers. The new parts have strong peaks and gain most from the cloud. If the head office had free servers and a team for night duty, and if the load were even, option three would be worth calculating.

## LIST Common mistakes
- Comparing the licence with the cost of development only. Connections, training and operation are missing. Compare complete ways.
- Copying data everywhere, because it is easy. Nobody knows which is right. Name an owner for each kind of data.
- Designing for millions of users who never come. The start is late and expensive. Estimate, and leave room for growth.
- One exact number as an estimate. It is taken as a promise. Give a range with assumptions.

## LIST Remember
- Build what makes the customer different; buy the rest.
- Every kind of data has one owner.
- Estimate the worst day before you design.
- Calculate over years and not until the start.
- Data lives longer than products.
- The four decisions influence each other.

# Subtopic: Build or buy

# Lesson

## TEXT Big picture
For almost every part of a solution there is the choice between developing it yourself and using something finished. Building gives full control and exact fit, but costs time and binds people for years. Buying is quick and shares the cost with many other customers, but you take the product as it is. Companies have lost a lot of money in both directions: with their own shop systems that nobody could maintain, and with bought products bent so far that no update was possible any more.

## TEXT Level 1: Basics
You need a table. You can buy one tomorrow. You can build one, which takes several weekends, and then it fits exactly into the corner. Or you buy one and saw off ten centimetres, after which nobody takes it back.

For an ordinary room, buy the table. For a very special corner that you look at every day, building may be right. Sawing is the case that needs the most care.

Our example is online ordering with collection for 40 garden centres.

## TABLE Key terms
| Term | Meaning | Small example |
| Commodity | A part that is alike for everyone | Sending emails |
| Differentiator | What makes the company special | Finding plants for a garden |
| SaaS | Software used over the internet for a fee | A rented web shop |
| Configuration | Adapting by settings | Colours, tax rates |
| Customisation | Changing the product's own code | A new order type |
| Vendor lock-in | Changing the supplier is expensive | Data only in its format |
| Fit-gap analysis | What fits, and what is missing | Staff list is missing |

## CODE First example
A fit-gap list for a shop product. It does not only say yes or no, but also how the gap would be closed. The last column decides: gaps closed by a change to the product's code are the dangerous ones.
```text
Need                         Fits?    How to close the gap
---------------------------  -------  ------------------------------
Search and plant pages       yes      -
Prices per branch            yes      settings
Stock per branch             partly   our adapter writes via its API
Reservation until evening    no       own service beside the shop
Staff list on the tablet     no       own service beside the shop
Tax receipt                  yes      not needed, paid in the branch

Changes to the product's own code:  none   <- keep it like this
```

## STEPS Level 2: Working knowledge
How to come to a decision:
1. Divide the solution into parts. Decide per part and not for the whole.
2. Ask for each: is it special for this customer, or the same everywhere?
3. For what is the same everywhere, look at products and services first.
4. Write down the needs that must be met, and check two or three products with a real case from daily work.
5. Look at the gaps. Can the process adapt, are settings enough, or would code be changed?
6. Check the supplier: size, customers of the same kind, updates, support, prices after the first year.
7. Compare the cost over three to five years, including connection and exit.
8. Test the favourite for some days with your own data before signing.

## DIAGRAM The way to the decision
One part -> Special for us? : ask first
Special for us? -> Build : yes, and we can
Special for us? -> Product check : no
Product check -> Buy : fits, settings suffice
Product check -> Change our process : small gaps
Product check -> Build beside it : one large gap
Change our process -> Buy : now it fits

## TEXT Level 3: Advanced
The question "does it fit?" goes in both directions. Perhaps the product should not adapt to the process, but the process to the product. A standard product contains the experience of many companies. If your way of writing invoices is different from everybody else's, this is rarely an advantage. If the way you advise customers is different, it may be the reason why they come.

Customisation is the most expensive form. It looks like a compromise, but has the disadvantages of both sides: you pay the licence and maintain your own code, and each update must be checked against your changes. After a few years the update is left out, and with it the security corrections. So put your own functions beside the product, connected by its public interfaces.

Open source is a third way, but it is not free. There is no licence fee, but somebody has to run, update and understand it. Look at how alive the project is, and at the licence, because some of them have conditions for use in products.

The offer after the demonstration is always convincing. Demonstrations show what the product does well. Bring your own case, for example "the customer reserves three, only two are found", and let the supplier show it live.

## CODE Production example
An experienced architect hides the bought service behind an interface of the customer's own. It is better than using the supplier's library everywhere, because the rest of the program knows only the customer's terms. A change of supplier, or a test without real emails, affects one class.
```java
/** What we need, in our own words. No type of the supplier appears here. */
interface CustomerMessages {
    void sendCollectionCode(EmailAddress to, CollectionCode code, Branch branch);
}

/** The only class that knows the supplier. */
class PostboxMessages implements CustomerMessages {
    private static final String TEMPLATE = "collection-code-v2";
    private final PostboxClient client;

    PostboxMessages(PostboxClient client) {
        this.client = client;
    }

    @Override
    public void sendCollectionCode(EmailAddress to, CollectionCode code, Branch branch) {
        try {
            client.send(new PostboxRequest(to.value(), TEMPLATE,
                    Map.of("code", code.value(), "branch", branch.name())));
        } catch (PostboxException e) {
            // Our own error type, so that callers do not depend on the supplier.
            throw new MessageNotSent("Collection code for " + branch.name(), e);
        }
    }
}
```

## TABLE This or that
| Aspect | Build | Rent (SaaS) | Buy and run yourself | Open source |
| Ready to use | Months | Days to weeks | Weeks to months | Weeks |
| Fit | Exact | As it is, with settings | Good, can be changed | Good, can be changed |
| Cost at the start | High | Low | Medium to high | Low |
| Running cost | Own team | Fee, often per user | Servers, updates, licence | Servers, updates, knowledge |
| Main danger | Never finished, people leave | Prices and rules of the supplier | Updates are left out | Nobody feels responsible |
| Choose when | It is the core of the business | It is the same everywhere | Rules forbid renting | You have the skills |

## TEXT Level 4: Architect
The decision is above all about people. Whoever builds needs a team not until the start but for the whole life of the software. Ask: who changes it in four years? If there is no answer, buying is the safer choice even with a poorer fit.

Lock-in cannot be avoided, only chosen. Your own code binds you to your own developers. A cloud service binds you to its provider. Judge it by two questions: how likely is a change, and what would it cost? Protection at the border, such as your own interface and a regular export of the data, is worth it where both are high. Where a change is improbable, the protection costs more than it gives.

Look at the contract with technical eyes. How do we get our data out, in which format, and how quickly after the end? What happens to the price when the number of users doubles? How long is an old version supported? What if the supplier is sold? These points are easy to negotiate before the signature and impossible afterwards.

Also look at the whole company. If three departments buy three tools for the same purpose, each decision was right by itself, and the sum is wrong.

## DIAGRAM The chosen mixture
Web shop -> Own interface : rented product
Own interface -> Reservation service : built, our core
Reservation service -> Staff list : built, our core
Reservation service -> Message interface : own terms
Message interface -> Email supplier : rented
Reservation service -> Managed database : rented operation
Web shop -> Nightly export : our data
Nightly export -> Own storage : exit is possible

## TEXT A design decision
The supplier of the shop offers to build the staff list into the product for 40,000. Option one: accept. Option two: build it as a small service of the customer's own for about 70,000. Option three: buy a separate tool for warehouse lists.

You recommend option two. The change to the product would be cheaper at first, but belongs only to this customer, must be checked at each update, and is lost when the shop is replaced in three years. The warehouse tools expect scanners and shelf numbers that branches do not have. The list is also the point at which staff save time, so it will be changed often. If the supplier made the function part of its standard product, with a promise for all customers, option one would be the best.

## LIST Common mistakes
- Building because it is more interesting. After two years the team maintains a second-rate copy. Ask what is special about it.
- Choosing after a demonstration. The gaps show after the signature. Test your own cases.
- Changing the product's code. Updates become impossible. Put your functions beside it.
- Forgetting the exit. The supplier knows that you cannot leave. Agree on the data export beforehand.
- Deciding for the whole at once. Either everything is built or everything is bent. Decide part by part.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | When do you buy? | Same everywhere, quick, example |
| Working | How do you compare products? | Needs, own cases, gaps, supplier, cost over years |
| Advanced | The product covers 80 percent. And now? | Which 20 percent, change the process, build beside it |
| Architect | How do you deal with lock-in? | Likelihood, cost of a change, protection where it pays |

## LIST Remember
- Decide part by part.
- Build what is special, buy what is the same everywhere.
- Check whether the process can adapt.
- Settings yes, changes to foreign code no.
- Test with your own cases.
- Building means a team for years.
- Clear up the exit before the entry.

# Questions

## THEORY EASY
What is the difference between configuration and customisation of a bought product?
ANSWER: Configuration uses settings that the supplier has provided, such as tax rates, languages or fields. It survives updates. Customisation changes or extends the inside of the product with code made only for you. It must be checked at every update and may break. So I use settings freely, avoid changes to the code, and put special functions into a separate part that uses the public interfaces.
WHY: Suppliers sometimes call both "adaptation" in an offer. The right question is: "Who makes sure that this still works after your next update, and who pays for it?"

## MULTIPLE_CHOICE EASY
Which part should a garden centre chain most probably build itself?
OPTIONS:
( ) Sending emails to customers
( ) Processing card payments
( ) The login with password and second factor
(*) Preparing collections in the way its branches work
ANSWER: This is where its own process lies, and where products fit badly. The other parts are the same for almost all companies.
WHY: Payment and login are also dangerous to build, because errors there cause great harm. "Special for us" and "we can do it safely" must both be true.

## THEORY MEDIUM
Which costs are often missing when a company compares buying with building?
ANSWER: For buying: connecting to existing systems, taking over data, training, settings and their tests, higher prices after the first term, and the exit. For building: operation, corrections, security updates, documentation, and the people who must be there for years. For both: the time of the business departments and the cost of a later start. I therefore compare complete ways over three to five years.
WHY: In many projects, the licence is less than half of the total. The connection to old systems costs about the same in both ways and must not be counted only on one side.

## THEORY MEDIUM
How do you judge whether a supplier is a safe choice for a central part?
ANSWER: I look at customers of similar size and talk to at least one without the supplier listening. I ask how often updates come and how long old versions are supported. I look at the financial situation and the ownership, the quality of the interfaces and documentation, certificates for security, and the reaction of support to a real question during the trial. Finally, I check the exit: format, completeness and time of the data export.
WHY: No supplier is safe for ever. A good export and an interface of your own are worth more than the best impression.

## SCENARIO MEDIUM
A product covers about 80 percent of the needs. The department demands that the missing 20 percent be "programmed into it". What do you do?
ANSWER: I go through the 20 percent one by one. Which of it is really necessary, and which is a habit from the old system? For part of it, the process can follow the product. For part of it, settings or a report are enough. What remains and is really important I would put into a small service of our own beside the product. I explain to the department what a change in the product's code would mean: checking at each update, dependence on the supplier, loss at the next change. If the remainder is large and concerns the core, the product is the wrong one.
WHY: The percentage says little. Two missing functions in the core weigh more than thirty at the edge.

## SCENARIO HARD
Your developers want to build their own login "because the products are too expensive and too complicated". How do you react?
ANSWER: I take the reasons seriously and ask what exactly is too expensive or too complicated; perhaps the tested product was too large. Then I list what belongs to a login besides the form: safe storage of passwords, second factor, forgotten passwords, blocking attacks, sessions, corrections when new attacks become known, and all this for years. A mistake affects every customer. So I propose comparing two or three smaller products or proven open source components, and connecting them through a standard such as OpenID Connect. The time saved goes into functions that customers notice.
WHY: The login is a typical case in which the first 80 percent are easy and the rest is dangerous. The open standard also keeps a later change of the product possible.

## THEORY HARD
How much protection against vendor lock-in is sensible?
ANSWER: I estimate two things: how likely it is that we will have to change, and what the change would cost without protection. If both are high, protection pays: an interface of our own, open formats, a regular export that is also tested. If a change is unlikely or cheap, I use the service directly with all its advantages. Protection has a price too: additional code, and giving up special strengths of the service. So I do not build an abstraction over everything, but at the few places where data and business rules touch the supplier.
WHY: "We must be able to change the cloud provider at any time" often costs more than the change itself ever would. The data is the most important part: code can be rewritten, lost history cannot.

## SCENARIO HARD
Three years ago a company bought a product and had it heavily changed. Now the supplier ends support for this version, and an update is not possible. What do you recommend?
ANSWER: First I clarify the risk: until when are there security corrections, is the system reachable from the internet, what depends on it? As immediate protection it can be shielded. Then I sort the changes: which are still used at all? Experience shows that some are not needed any more. I compare three ways: return to the standard and give up most of the changes, change to another product, or move the special functions step by step into services beside the product, and then update. Often the third way is the calmest, because each step can go live by itself. Together with this, I propose a rule for the future: no more changes to the product's code without a decision at management level.
WHY: If the same changes are simply built again into the new version, the same situation arises in three years. The cause was not the product but the way it was used.

# Subtopic: Data design

# Lesson

## TEXT Big picture
Data design decides which data a solution keeps, how it is connected, who is responsible for it, and how long it stays. Programs are replaced every few years, but data remains, often for decades. If its shape is wrong, each report becomes a puzzle, and each new function has to work around old mistakes. For a solutions architect, the main point is not the single table. It is the question of which system holds the truth about something, and how the others learn of it.

## TEXT Level 1: Basics
Think of an address book for a family. If each person keeps a list of their own, three of them have the old number of the aunt. If there is one book in the hall, everybody finds the right number, but nobody has it on the way. A good solution: the book in the hall counts, and copies on the phones are renewed from it.

That is the core of data design for several systems: one place counts, and copies are known to be copies.

Our example is online ordering with collection for 40 garden centres.

## TABLE Key terms
| Term | Meaning | Small example |
| Entity | A thing about which we keep data | Plant, branch, reservation |
| System of record | The place that counts | Till system for sales |
| Master data | Lasting data used by many | List of plants |
| Key | Identifies a record without doubt | Reservation 7K2P |
| Conceptual model | Things and relations, no technology | Customer makes reservations |
| Data quality | How right, complete and current | 81% of stock figures right |
| Retention | How long data is kept | Reservations 90 days |

## CODE First example
A list of the data with its owner. It fits on one page and answers most disputes before they arise. Each row has exactly one owner. "Copy in" shows who may read it but must not change it.
```text
Data           System of record      Copy in               Kept for
-------------  --------------------  --------------------  ---------------
Plants         Product list (head    Web shop, service     while on sale
               office)
Branches       Product list          Web shop, service     while open
Stock          Till system           Reservation service   latest only
Reservations   Reservation service   Data warehouse,       90 days
                                     without names
Sales          Till system           Bookkeeping           as the law asks
Email address  Reservation service   -                     90 days
```

## STEPS Level 2: Working knowledge
How to get to a data design:
1. Collect the important things from the talks: nouns such as plant, branch, reservation.
2. Agree on one definition for each with the departments. Write down an example and a borderline case.
3. Draw the relations: a customer makes several reservations; a reservation has one or more items.
4. Name the system of record for each.
5. Choose keys that never change. A name or an email address is not one.
6. Write down who reads the data, how often and in which way.
7. Decide on protection and retention for each kind.
8. Look at real data from the old system before you fix anything.

## DIAGRAM Things and their relations
Customer -> Reservation : makes several
Reservation -> Reservation item : has 1 to 20
Reservation item -> Plant : refers to
Reservation -> Branch : collected in
Branch -> Stock : has per plant
Plant -> Stock : is counted as
Reservation -> Status history : changes are kept

## TEXT Level 3: Advanced
Words deceive. "Customer" is a person with an email address for the shop, a card number for the till, and a company with a tax number for the bookkeeping. Do not force them into one table. Keep them apart and connect them, where it is needed, by a clear rule.

Time is forgotten most often. What did the plant cost on the day of the reservation? If the item only refers to the plant, the old reservation shows the new price. So copy into the event what was true at that time: name, price, tax rate. This is not a mistake against the rules of clean tables, but a different fact.

Old data is worse than everyone thinks. The product list has the same plant three times, in different spellings, and "test" as a branch. Look at it in the first weeks with simple questions: how many are empty, double, impossible? The answers can change date and price of the project.

Personal data is a burden as well as a treasure. Each field needs a purpose. What you do not store cannot be stolen, need not be deleted, and need not be explained. For the collection, a code and an email address are enough; nobody needs a date of birth.

Reports have different needs from daily work. If the head office asks for the figures of the year on a Saturday, this must not slow down the hand-over at the counter. Put a copy for reports somewhere else, without names.

## CODE Production example
The core tables as an experienced engineer designs them for PostgreSQL. They are better than simple tables without rules, because the database itself prevents impossible states, the price of the day is kept, and the personal field can be deleted without losing the figures.
```sql
CREATE TABLE reservation (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code          text        NOT NULL UNIQUE,
    branch_id     bigint      NOT NULL REFERENCES branch (id),
    email         text,       -- set to NULL after 90 days
    status        text        NOT NULL DEFAULT 'OPEN'
                  CHECK (status IN ('OPEN', 'READY', 'COLLECTED', 'EXPIRED', 'CANCELLED')),
    created_at    timestamptz NOT NULL DEFAULT now(),
    expires_at    timestamptz NOT NULL,
    CHECK (expires_at > created_at)
);

CREATE TABLE reservation_item (
    reservation_id bigint        NOT NULL REFERENCES reservation (id) ON DELETE CASCADE,
    plant_id       bigint        NOT NULL REFERENCES plant (id),
    quantity       integer       NOT NULL CHECK (quantity BETWEEN 1 AND 50),
    -- as they were on the day of the reservation
    plant_name     text          NOT NULL,
    unit_price     numeric(10,2) NOT NULL CHECK (unit_price >= 0),
    PRIMARY KEY (reservation_id, plant_id)
);

-- The staff list asks for the open reservations of one branch all day long.
CREATE INDEX reservation_open_by_branch
    ON reservation (branch_id, expires_at)
    WHERE status IN ('OPEN', 'READY');
```

## TABLE This or that
| Aspect | Relational | Document | Key-value | Data warehouse |
| Shape | Tables with relations | Nested records | Key and content | Tables for reports |
| Strong at | Rules, connections, transactions | Changing shapes, whole objects | Very fast access by key | Sums over years |
| Weak at | Very uneven shapes | Relations between records | Any other question | Single quick changes |
| Example | Reservations | Plant descriptions | Sessions, cache | Sales by region |
| Choose when | In doubt, and for the core | Records are read as a whole | You always know the key | Many rows are summed up |

## TEXT Level 4: Architect
The question of who owns the data is about power and work and not about technology. The owner has to keep it clean, answer questions, and decide on changes. If a department says "it is ours" but has nobody to look after it, you have no owner. Settle this before the first table.

Avoid the temptation of a central place for everything. A common database for all systems seems to solve the problem of copies, but then every change needs everybody's agreement. It is better if each system owns its data and gives out what others need through an agreed interface, with a description and a promise of quality.

Plan for the whole life: how the data comes in, how it is corrected, how it is deleted, how it moves out. Deletion is the hard part. If a customer asks for it, the name must disappear from the database, the reports, the logs and after some time from the backups too. This works only if you know where the copies are. The one-page list from the beginning is worth its weight in gold here.

And think of questions that nobody has asked yet. Events such as "reserved", "found", "collected" with a time cost little and allow later evaluations. Personal details "just in case" do not belong to this.

## DIAGRAM Owners and copies in the solution
Product list -> Web shop : plants, daily
Product list -> Reservation service : plants, daily
Till system -> Reservation service : stock, 15 min
Reservation service -> Core tables : owns reservations
Core tables -> Remove names : each night
Remove names -> Data warehouse : for reports
Data warehouse -> Head office : figures
Retention job -> Core tables : clears old emails

## TEXT A design decision
Marketing wants a customer account with the history of all purchases. Option one: include it in the first release. Option two: reservations without an account, only with an email address. Option three: no account, but a table structure in which one can be added.

You recommend option three. An account needs a login, consent, information and deletion, and would delay the start by weeks. Without it, fewer people give up when reserving. The reservation already has its own key and does not use the email address as one. An account can later be connected through an additional column. If regular customers with a loyalty card were the main group, the account would belong in the first release.

## LIST Common mistakes
- Two systems may change the same data. They differ after a week. Name one owner.
- Using an email address or a name as a key. They change. Use a number without a meaning.
- Only a reference to the present price. Old records change afterwards. Keep the value of that day.
- Looking at real data only shortly before the start. Duplicates and gaps stop the project. Look in the first weeks.
- Collecting personal data in case it is useful. It costs protection and trust. Demand a purpose for each field.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a system of record? | The place that counts, copies, an example |
| Working | Design the data for reservations | Things, relations, keys, rules, price of the day |
| Advanced | Relational or document database? | Access, relations, rules, not fashion |
| Architect | Who owns customer data in the company? | Meanings, responsibility, interfaces, deletion |

## LIST Remember
- One place counts; all others are copies.
- Agree on the meaning of words first.
- Keep what was true on that day.
- Use keys that never change.
- Look at real data early.
- Do not store what you do not need.
- Plan how data is deleted and how it gets out.

# Questions

## THEORY EASY
What is the difference between master data and transaction data?
ANSWER: Master data describes things that exist for a long time and are used by many processes, such as plants, branches and customers. Transaction data describes single events at a point in time, such as a reservation or a sale. Master data is changed rarely and must be right everywhere; transaction data grows constantly and is usually not changed afterwards. Events refer to master data, but should keep important values of that day, such as the price.
WHY: Errors have different effects: a wrong price in the master data affects all future sales, a wrong entry in one sale only this one.

## MULTIPLE_CHOICE EASY
Which value is best suited as the key of a customer record?
OPTIONS:
( ) The email address
(*) A number created by the system
( ) Name and date of birth
( ) The phone number
ANSWER: It has no meaning outside the system and therefore never has to change. The other values can change, be missing, or be used by two people.
WHY: The email address may still have to be unique, but as a separate rule. If it were the key, each change of address would affect all connected records.

## THEORY MEDIUM
Why does a reservation item store the name and the price of the plant, although both are in the plant table?
ANSWER: They are different facts. The plant table says what the plant costs today; the item says what was agreed with the customer on that day. If the price is raised tomorrow, the reservation must still show the old one. If the plant is renamed or deleted, the reservation must remain readable. So this is not a useless copy.
WHY: The reference to the plant is kept as well, for reports. The rule is: copy what belongs to the agreement, and refer to what should always be current, such as the picture.

## THEORY MEDIUM
How do you check the quality of existing data before a project, and what do you do with the result?
ANSWER: I take an extract and ask simple questions of each important field: how many are empty, double, or outside of a sensible range? Do references exist? Do totals match those of another system? Then I compare a sample with reality, for example twenty plants on the shelf. With the result, I go to the owner of the data: which errors must be cleaned before the start, which can the solution tolerate, which rule prevents new ones? The effort goes into the plan.
WHY: Cleaning once is not enough if the cause remains. If staff do not enter damaged plants, the stock is wrong again after a month.

## SCENARIO MEDIUM
Sales and bookkeeping argue about the number of customers: 80,000 or 52,000. Both demand that "their" number appears in the new report. What do you do?
ANSWER: I have both explain how they count. Usually it turns out that sales counts everyone with an email address and bookkeeping everyone who bought something this year. Both are right, but they mean different things. I propose two clear names, such as "contacts" and "active buyers", each with a definition, a source and an owner. The report shows both with their names. For the data model, this means two terms and not one table with a compromise.
WHY: A forced common definition is ignored in daily work. The dispute about numbers is almost always a dispute about the meaning of a word.

## SCENARIO HARD
A customer demands the deletion of all personal data. In your solution there are a database, a data warehouse, logs, an email supplier and backups. How do you prepare the solution for such cases?
ANSWER: I keep a list of where personal data lies and make it as short as possible: names do not go into the warehouse or the logs, only a number without a meaning. The deletion is a process that starts in the leading system and informs every copy, including the email supplier through its interface. Data that must be kept by law, such as invoices, is blocked for other uses and deleted at the end of the period. Backups are not changed one by one; they expire after a fixed time, and after a restore the deletions are carried out again from a list. Each deletion is recorded without the deleted content.
WHY: What the law demands in detail is for the data protection officer to decide. The architecture has to make sure that it is possible at all, and adding this later is very expensive.

## THEORY HARD
When would you choose a document database instead of a relational one for a solution?
ANSWER: When records are read and written as a whole, have very different or often changing shapes, and have few relations to each other, for example descriptions of plants with quite different properties. It fits badly if rules must hold across several records, or if questions are asked in many directions, such as "all reservations with this plant". For the core of a business process I therefore usually begin with a relational database. Modern ones can also store JSON in a column, which often covers both.
WHY: "Without a schema" does not mean that there is none. It then lies in every program that reads the data, and old shapes must be understood for ever or converted.

## CODING MEDIUM
Write a PostgreSQL query that helps to judge the quality of a plant list. It should show the number of rows, missing names, prices that are missing or not positive, and names that occur more than once regardless of capital letters and spaces at the edge.
ANSWER: `count(*) FILTER` counts several conditions in one pass. For the duplicates, the names are first brought into a common form and grouped; the result is the number of names that occur several times.
WHY: The query shows only formal errors. Whether "Lavender 2 l" and "Lavandula 2 litres" are the same plant must be decided by a person who knows them.
EXAMPLE:
```sql
SELECT count(*)                                                 AS rows_total,
       count(*) FILTER (WHERE name IS NULL OR trim(name) = '')  AS name_missing,
       count(*) FILTER (WHERE price IS NULL OR price <= 0)      AS price_wrong,
       (SELECT count(*)
        FROM (SELECT lower(trim(name))
              FROM plant
              WHERE trim(name) <> ''
              GROUP BY lower(trim(name))
              HAVING count(*) > 1) AS doubles)                  AS names_double
FROM plant;
```

# Subtopic: Scalability

# Lesson

## TEXT Big picture
Scalability means that a solution can carry more load by getting more resources, without being rebuilt. More load can be more users, more data, more branches or more functions. Nobody wants to pay for capacity that is never used, and nobody wants to be offline on the best day of the year. For a solutions architect, the work begins with numbers and not with servers: how much is it today, how much on the worst day, and which part of the chain gives way first?

## TEXT Level 1: Basics
A bakery with one counter has a queue on Sunday. A second counter helps, as long as there is enough bread. After that, the oven is the limit, and a third counter is useless. If the baker also takes orders by telephone the day before, half of the queue disappears without a new counter.

So first find the narrowest place. Then ask whether the work could be done at another time.

Our example is online ordering with collection for 40 garden centres. Ten sunny Saturdays bring almost a third of the yearly orders.

## TABLE Key terms
| Term | Meaning | Small example |
| Load | What arrives per unit of time | 40 reservations per minute |
| Peak factor | Strong day compared with an average day | 11 times |
| Bottleneck | The part that limits the whole | Till system |
| Elasticity | Growing and shrinking by itself | 2 servers at night, 8 on Saturday |
| Stateless | No memory in the server itself | Any server can answer |
| Quota | A limit set by a supplier | 100 calls per second |
| Headroom | Reserve above the expected peak | 50% |

## CODE First example
From business figures to technical ones in a few lines. Each number has a source or is marked as an assumption. The result does not have to be exact. It only has to show whether we are talking about 5 or 5,000 requests per second.
```text
Reservations per year           120,000      (goal of sales)
On the 10 strongest days        30%          (till figures, last 3 years)
Per strong day                  3,600
In the busiest hour             20%          (assumption)
                                = 720 per hour = 12 per minute
Short peaks, factor 3           about 40 per minute

Page views per reservation      30           (assumption: many only look)
At the peak                     1,200 per minute = 20 per second

Result: small numbers. One good database is enough.
The limit is not our service but the till system.
```

## STEPS Level 2: Working knowledge
How to design for growth:
1. Take business figures and turn them into requests per second, amounts of data and users at the same time.
2. Write down the peak and when it occurs. Is it known beforehand?
3. Follow a request through all systems, and note the limit of each, including suppliers.
4. Take load away from the narrowest place: store results, spread work over time, refuse politely.
5. Keep your own servers stateless, so that more of them can be added.
6. Say up to which load the design holds, and what the next step would be.
7. Test it with a load above the expected peak.

## DIAGRAM Where the load is held back
Visitors -> Delivery network : 20 pages per second
Delivery network -> Web shop : only what is new
Web shop -> Reservation service : 40 per minute
Reservation service -> Own stock copy : reads here
Till system -> Own stock copy : file, 15 min
Reservation service -> Message queue : emails wait here
Message queue -> Email supplier : at its speed

## TEXT Level 3: Advanced
The whole is only as strong as its weakest part, and this part often belongs to somebody else. Your service can grow without limit, but the email supplier accepts 100 messages per second, and the till system was built for 200 tills. More servers on your side then make it worse, because they press harder on the narrow place. Protect such systems with a copy, a queue or a fixed limit.

Growth has several directions. Twice as many visitors is easy, if they read the same pages. Twice as many reservations for the same scarce plant is hard, because they all fight for one row. Ten times as much data slows down queries that nobody has touched. Ten new branches affect the people who set them up. Ask for each direction separately.

Automatic growth needs time. New servers are ready after one or several minutes, while a mention on television brings the visitors in seconds. If the peak is known, start the servers beforehand. If it is not, keep a reserve and a simplified page that works without the database.

Also think of shrinking. A solution that costs as much in November as in April is elastic only in the brochure. Databases and licences are usually the parts that do not shrink.

## CODE Production example
A small capacity model as an experienced architect keeps it. It is better than a table with fixed numbers, because assumptions are visible in one place, all limits of the chain are compared, and it shows which part gives way first when sales wants to double its goal.
```python
from dataclasses import dataclass


@dataclass(frozen=True)
class Part:
    name: str
    calls_per_reservation: float
    limit_per_minute: float


CHAIN = [
    Part("web shop pages", 30, 6_000),
    Part("reservation service", 1, 1_500),
    Part("email supplier", 2, 300),
    Part("staff at the counters", 1, 40 * 2),  # 40 branches, 2 hand-overs a minute
]


def peak_per_minute(per_year, share_top_days=0.30, top_days=10, busiest_hour=0.20, burst=3):
    per_day = per_year * share_top_days / top_days
    return per_day * busiest_hour / 60 * burst


for per_year in (120_000, 240_000, 480_000):
    peak = peak_per_minute(per_year)
    print(f"{per_year:,} a year: peak {peak:.0f} per minute")
    for part in CHAIN:
        used = peak * part.calls_per_reservation / part.limit_per_minute
        note = "  <- too small" if used > 1 else "  <- little reserve" if used > 0.7 else ""
        print(f"  {part.name:<22}{used:>5.0%}{note}")
```

## TABLE This or that
| Aspect | Larger server | More servers | Copy or cache | Queue |
| Helps with | Everything, up to a limit | Computing, many users | Repeated reading | Writing, slow partners |
| Change to the program | None | Must be stateless | Age of data to be decided | Answer comes later |
| Limit | Largest machine | The common database | Rarely repeated questions | Work must fit into the pauses |
| Cost | Jumps | Follows the load | Low | Low |
| Choose when | Quick help is needed | The load varies | Most of it is reading | The result can wait |

## TEXT Level 4: Architect
Design for the load that you expect, with a reserve, and know the next step. A rule of thumb is to build for about three times today's peak and to have a plan for ten times. Beyond that, you do not know enough about the business. A solution for millions that serves thousands is not foresighted but expensive, and harder to change.

Ask whether the business can shape the load. A reservation from the evening before, collection times to choose from, or an email campaign in three waves cost nothing and may halve the peak. Such ideas come only if somebody shows the business the figures.

Not everything has to work at the peak. Agree on what is switched off first: recommendations, then pictures in high resolution, then the search with filters, but never the hand-over. This order is a business decision and must be made beforehand.

Pay attention to people as part of the chain. In our example, software could take ten times as many reservations. But then 40 branches would have to prepare them. If the counter is the limit, a faster server only produces longer queues.

And finally: scaling costs money by itself. Automatic growth without an upper limit turns an attack or a faulty loop into a bill. Set a limit and an alarm.

## DIAGRAM Steps of growth
Start: 40 per minute -> Watch the limits : monthly figures
Watch the limits -> Step 1 : over 60% used
Step 1 -> More servers, cache : to 120 per minute
Watch the limits -> Step 2 : more branches
Step 2 -> Read copies of the database : to 500 per minute
Watch the limits -> Step 3 : other countries
Step 3 -> Own region per country : new decision

## TEXT A design decision
Marketing plans a television spot. An estimated 50,000 people will open the page within two minutes. Option one: make the whole solution large enough for it. Option two: hope that the automatic growth is quick enough. Option three: a simple static page for the spot, delivered from the network, with the reservation behind a waiting line.

You recommend option three. The static page can take any number of visitors and costs almost nothing. The waiting line lets in as many as the reservation can bear. Option one would mean paying for a load that lasts ten minutes a year. Option two fails, because the servers are ready when the visitors have gone. If such spots ran every week, it would be worth making the shop itself faster.

## LIST Common mistakes
- Designing without numbers. It becomes either too small or far too large. Estimate first, even roughly.
- Adding servers without knowing the bottleneck. The database fails sooner. Measure along the chain.
- Forgetting the limits of suppliers. Emails or payments fail at the peak. Ask for the quotas.
- Counting only the average. A Saturday is not an average. Calculate with the busiest minutes.
- Automatic growth without a limit. An error becomes a bill. Set a maximum and an alarm.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does scalability mean? | More load by more resources, up or out |
| Working | Estimate the load of this solution | Business figures, peak, assumptions, result |
| Advanced | The supplier allows 100 calls per second | Queue, copy, grouping, refusal, higher contract |
| Architect | For which growth do you design? | Expected plus reserve, next step known, cost |

## LIST Remember
- Begin with business figures.
- Calculate the busiest minutes, not the average.
- Find the narrowest place, also at suppliers and people.
- Take load away before you add servers.
- Prepare for known peaks in advance.
- Decide what is switched off first.
- Know the next step, but do not build it yet.

# Questions

## THEORY EASY
What is the difference between scalability and elasticity?
ANSWER: Scalability is the ability to carry more load with more resources. Elasticity means that the resources are added and also removed automatically and quickly according to the load. A system can be scalable without being elastic, for example if a new server is ordered every spring. For a business with strong Saturdays and quiet weekdays, elasticity saves money.
WHY: Usually not all parts are elastic. Web servers are easy to add and remove; databases and licences often stay at the size of the peak.

## MULTIPLE_CHOICE MEDIUM
A service can use up to 20 servers automatically. At the peak, 20 are running, and the answers get slower with each server that is added. What is the most probable cause?
OPTIONS:
( ) The servers are too new and must warm up for a day
( ) The load balancer distributes the requests evenly
(*) All servers wait for the same narrow place, such as the database
( ) Users send fewer requests than expected
ANSWER: Each additional server opens more connections and sends more queries to the common part, which is already at its limit. The relief has to take place there.
WHY: Possible remedies are fewer or better queries, stored results, copies for reading, or a limit on simultaneous work. The number of servers should then even be reduced.

## THEORY MEDIUM
How do you turn a business goal such as "120,000 reservations a year" into a technical load?
ANSWER: I ask about the distribution: which days are the strongest, and what share do they have? Then which hour, and how uneven it is within the hour. This gives reservations per minute at the peak. I multiply by what each reservation causes: page views, queries, emails. Finally I add a reserve and write down every assumption with its source. The result is an order of magnitude with which I can choose the design and plan a load test.
WHY: The average would be misleading here: 120,000 a year are fewer than one in four minutes, while the peak is about 40 per minute.

## THEORY MEDIUM
A supplier's interface allows 100 calls per second, and you need up to 300 at the peak. Which options do you have?
ANSWER: I first ask whether each call is needed: can results be stored for a while, or several requests be combined into one? What can wait goes through a queue that sends at most 100 per second; the peak is then worked off in the quieter minutes. Important calls get priority. I ask the supplier about a higher limit and its price. And I define what the user sees if the limit is reached anyway.
WHY: The queue works only if the average is clearly below 100. Repeating refused calls at once makes the situation worse; so wait with growing pauses.

## SCENARIO MEDIUM
A customer with 2,000 users demands an architecture "like the large streaming companies, so that we never have a problem". How do you respond?
ANSWER: I ask what they are afraid of; often there was a failure. Then I calculate the load together with them: 2,000 users may cause a few requests per second. A simple solution with two servers and a good database can do many times that. I show what the other architecture would cost: dozens of services, a team to run them, slower changes. I offer a design with a clear limit, such as "up to 20 times today's load", figures that we observe monthly, and a written next step.
WHY: The large companies did not start this way either. Their solutions answer problems that arise with thousands of developers and millions of users.

## SCENARIO HARD
Every first Saturday in April the solution of the garden centre fails for an hour. Each year, more servers were bought. What do you do differently?
ANSWER: I do not begin with servers but with the data of the last failure: which part was the first to become slow? Then I follow the chain, including the till system, the email supplier and the payment. I expect a common narrow place that more servers do not relieve or even burden more. I test my assumption with a load test that imitates this Saturday, with the same distribution over plants. After that I take load away from there: stock from a copy, emails through a queue, scarce plants with a waiting line. I also ask the business whether reservations could start on Thursday. For the day itself, there is a plan for what is switched off first, and somebody who watches.
WHY: The peak is known a year ahead, so it can be practised. If the test in February does not produce the error, it does not resemble the real Saturday closely enough.

## THEORY HARD
In which directions can a solution grow besides the number of requests, and why does it matter?
ANSWER: It can grow in the amount of data, the number of clients or branches, the number of countries with languages and laws, the number of functions, and the number of teams working on it. Each direction meets a different limit. Data slows down queries and backups. Branches need simple setup without a developer. Countries need rules that can be exchanged. Teams need clear borders in the program. I ask the business which of these is likely in the next two or three years and prepare the design for that one.
WHY: A solution that is technically ready for 100 times the load but needs a week of development for each new branch does not scale for this customer.

## CODE_OUTPUT MEDIUM
A queue receives reservations and sends emails at a fixed speed. What does this Python program print?

```python
arriving = [100, 300, 300, 100, 50, 50]  # per minute
speed = 150
waiting = 0
longest = 0

for new in arriving:
    waiting = max(waiting + new - speed, 0)
    longest = max(longest, waiting)
    print(waiting, end=" ")
print()
print(longest)
```
ANSWER: It prints `0 150 300 250 150 50` in the first line and `300` in the second. In the first minute, 100 arrive, and all are sent. In the next two, 150 are left over each time. After that fewer arrive than can be sent, and the queue becomes shorter.
WHY: The average load is 150 per minute, exactly the speed. With 300 waiting, the last email comes about two minutes late, which is harmless here. Without the queue, the supplier would have refused every second message during the peak.

# Subtopic: Cost estimation

# Lesson

## TEXT Big picture
A cost estimate says what a solution will probably cost, how sure that is, and what it depends on. It is needed before the facts are known, because somebody must decide whether to begin. Many estimates cover only the development and end at the start, although operation, changes and people cost more in the following years. And many consist of a single number that is treated as a promise from then on. A good estimate is a tool for deciding. It shows where the money goes and what would make it cheaper.

## TEXT Level 1: Basics
A cheap printer costs 60, but each cartridge costs 40. Whoever looks only at the price in the shop makes a bad deal. The question is what printing costs over three years.

And if somebody asks how long the drive to the sea takes, "between three and five hours, depending on the traffic" is a better answer than "three hours and fifty minutes".

These two ideas are the core: the whole life, and an honest range.

Our example is online ordering with collection for 40 garden centres.

## TABLE Key terms
| Term | Meaning | Small example |
| Total cost of ownership | All costs over the whole life | Five years, all included |
| One-off cost | Arises once | Development, training |
| Running cost | Comes back regularly | Cloud, licences, support |
| Range | From favourable to unfavourable | 90,000 to 150,000 |
| Contingency | Money for known uncertainty | 20% |
| Unit cost | Cost per business event | 0.60 per reservation |
| Cost driver | What influences the amount most | Number of connections |

## CODE First example
An estimate on one page. It has a range instead of one number, separates one-off from running costs, and names what is not included. The assumptions at the end belong to it: if one of them changes, the figures change too.
```text
Order and collect, 3 years (in thousand euros)

                              favourable  probable  unfavourable
One-off
  Development and test                70        95           150
  Connection to the till system       15        25            60
  Training of 40 branches              8        10            15
Running, 3 years
  Shop product                        36        36            45
  Cloud and email                      9        14            25
  Care and small changes              45        60            90
------------------------------------------------------------------
Total                                183       240           385

Not included: tablets, work of the branches, advertising
Assumptions:  till supplier delivers its interface by 1 June;
              120,000 reservations a year; 1 language
```

## STEPS Level 2: Working knowledge
How to work out an estimate:
1. Clarify what it is for: a rough decision, a budget, or an offer? This decides the effort.
2. Break the solution into parts, until each one can be imagined.
3. Estimate each part with three values: favourable, probable, unfavourable. Let those estimate who will do the work.
4. Compare with similar projects, and with what they really cost in the end.
5. Add what is usually forgotten: test, taking over data, training, meetings, security review, operation.
6. Calculate the running cost from amounts: users, requests, storage, licences.
7. Write down assumptions and what is not included.
8. Renew the estimate as soon as something important is known.

## DIAGRAM From parts to a decision
Parts of the solution -> Three values each : by those who build
Finished projects -> Three values each : real figures
Three values each -> One-off cost : sum with range
Expected amounts -> Running cost : per year
One-off cost -> Total over years : plus
Running cost -> Total over years : times years
Total over years -> Decision : beside the benefit

## TEXT Level 3: Advanced
People estimate too low, even if they know this. They imagine the course without disturbances. The view from outside helps: how long did the last three connections to foreign systems really take? This figure is worth more than any detailed calculation.

The uncertainty is not distributed evenly. In our example, the till system with 15 to 60 has the widest range in relation to its size. A trial of three days for this connection improves the estimate more than another week of calculating the rest.

Sums behave differently from single values. That all parts turn out unfavourably at the same time is unlikely if they are independent. But they are often not: the same late supplier, the same inexperienced team. So the truth lies somewhere between "it evens out" and "everything goes wrong".

There is a trap in the middle column too. Its sum, 240, looks like the likely result, but it is not. Each part can become a little cheaper but a lot more expensive. The program below shows that 240 is enough in only about 6 of 100 cases, and that half of the cases need more than 276. So never take the sum of the probable values as the budget.

Cloud costs come from things that nobody mentions: data that leaves the cloud, logs, test systems that run at night, support contracts, many small services with a fixed base price. Calculate one typical month from amounts, and check the bill after four weeks of real operation.

An estimate becomes a promise as soon as it is spoken. So never name a number in passing. "I will tell you a range on Thursday" is a good answer.

## CODE Production example
An experienced architect simulates the total instead of adding up the worst values. The program draws a value for each part 20,000 times and also takes into account that a late supplier affects several parts at once. It is better than one sum with 20 percent on top, because it says with which probability a budget is enough.
```python
import random

# favourable, probable, unfavourable, in thousand euros
PARTS = {
    "development": (70, 95, 150),
    "till connection": (15, 25, 60),
    "training": (8, 10, 15),
    "shop product": (36, 36, 45),
    "cloud and email": (9, 14, 25),
    "care": (45, 60, 90),
}
SUPPLIER_LATE = 0.3  # assumption: probability of a delay
EXTRA_IF_LATE = {"development": 1.15, "till connection": 1.4}


def one_project():
    late = random.random() < SUPPLIER_LATE
    total = 0.0
    for name, (low, probable, high) in PARTS.items():
        cost = random.triangular(low, high, probable)
        total += cost * (EXTRA_IF_LATE.get(name, 1) if late else 1)
    return total


random.seed(7)
totals = sorted(one_project() for _ in range(20_000))
for share in (0.5, 0.8, 0.95):
    print(f"{share:.0%} of the cases stay below {totals[int(share * len(totals))]:.0f}")
budget = 240
print(f"A budget of {budget} is enough in {sum(t <= budget for t in totals) / len(totals):.0%}")
```

## TABLE This or that
| Aspect | Comparison with earlier projects | Bottom-up by parts | Three values | Trial first |
| Effort | Hours | Days to weeks | Days | Days, costs money |
| Accuracy | Rough | Good for known work | Shows uncertainty | Good at the tested point |
| Weakness | Needs similar cases | Forgets what is not on the list | Values are opinions | Only one question |
| Choose when | First decision | Offer or budget | Much is uncertain | One unknown dominates |

## TEXT Level 4: Architect
Cost makes sense only beside benefit. 240,000 is a lot for a solution that saves two hours a week and little for one that brings 300,000 more profit a year. So put both on one page, and be as critical of the benefit as of the cost. Departments estimate benefits as optimistically as developers estimate effort.

Unit cost is the language in which business and technology understand each other. "The cloud costs 400 a month" says little. "Each reservation costs 60 cents, and we earn 9 euros with it" shows at once whether growth is good. If the unit cost rises with growth, something is wrong with the design.

An estimate is also a design tool. If the connection of the last five special cases costs 40,000, the business may prefer to treat them by hand. Show such steps. Many a customer would gladly give up the last ten percent, if somebody told them the price.

Be honest when there is pressure. If the sponsor says "it must not cost more than 150", do not make the numbers smaller, but the solution. A lowered estimate for the same content does not save money; it only moves the bad news to a time at which it is more expensive.

## DIAGRAM Estimates get better over time
First idea -> Rough range : 100 to 500
Rough range -> Discovery : 3 weeks paid
Discovery -> Budget range : 183 to 385
Budget range -> Trial of till connection : widest uncertainty
Trial of till connection -> Offer : narrower range
Offer -> Real cost each month : compare
Real cost each month -> Finished projects : for next time

## TEXT A design decision
The sponsor has 240,000, exactly the sum of the probable values. Option one: accept and hope. Option two: ask for 300,000, which is enough in about 8 of 10 cases. Option three: change the scope so that 240,000 is enough in most cases.

You recommend option three and show what drives the cost. If only 15 branches start, and special cases are handled by telephone, the sum of the probable values falls to about 190,000. This leaves about 50,000 for what goes wrong. After half a year, the decision on the other 25 branches is made with real figures. If the benefit depended on all 40 branches starting at the same time, for example because of a national campaign, you would propose option two.

## LIST Common mistakes
- Naming one number. It becomes a promise. Give a range with assumptions.
- Ending with the start. Operation and care are missing in the budget. Calculate three to five years.
- Letting only the architect estimate. The team does not feel bound by it. Ask those who will do the work.
- Hiding the reserve. It is discovered and struck out, and trust is lost. Show it, with its reason.
- Never comparing with reality. The next estimate is just as wrong. Write down what it really cost.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is TCO? | Whole life, one-off and running, example |
| Working | How do you estimate a new solution? | Parts, three values, comparison, assumptions |
| Advanced | The estimate is above the budget | Drivers, smaller scope, not smaller numbers |
| Architect | Is the solution worth it? | Benefit, unit cost, risk, comparison with doing nothing |

## LIST Remember
- Calculate the whole life and not only the start.
- Give a range and its assumptions.
- Real figures of earlier projects beat opinions.
- Examine the most uncertain part first.
- Say what is not included.
- Change the solution, not the numbers.
- Compare the estimate with reality afterwards.

# Questions

## THEORY EASY
Which costs belong to the total cost of ownership of a solution?
ANSWER: One-off costs such as development or licences, connection to other systems, taking over data, and training. Running costs such as cloud, licence fees, support, monitoring, updates and small changes. At the end, the exit: getting data out and switching off. The time of the business departments should also be named, even if no invoice is written for it. Everything is considered over the same period, usually three to five years.
WHY: The one-off costs are visible and are discussed at length. In many solutions the running costs exceed them after a few years.

## MULTIPLE_CHOICE EASY
In the first meeting the sponsor asks: "Roughly, what will it cost?" Little is known so far. Which answer is best?
OPTIONS:
(*) A wide range with the main uncertainties and a date for a better one
( ) An exact number, so that you look competent
( ) The lowest possible number, to win the project
( ) "That cannot be said", without any further information
ANSWER: The range helps the sponsor to judge whether the idea is worth pursuing, and shows what the cost depends on. The date makes clear that a better figure will come.
WHY: A single number is remembered, the explanation is not. No answer at all leaves the sponsor alone with a wrong idea of their own.

## THEORY MEDIUM
Why are three values per part better than one value with a general surcharge of 20 percent?
ANSWER: The three values show where the uncertainty lies. A known form may range from 4 to 6 days, a connection to an unknown system from 10 to 50. A surcharge of 20 percent is too much for the first and far too little for the second. With the ranges, I can see which part I should examine first, and I can calculate with which probability a budget is enough.
WHY: The unfavourable value must be thought through honestly, not just added on. A good question is: "What would have to happen for it to take three times as long, and has that ever happened?"

## THEORY MEDIUM
What are unit costs, and what do they tell you about a solution?
ANSWER: They divide the running cost by something that matters to the business, for example cost per reservation or per customer and month. With them you can compare cost and earnings, set prices and judge growth. If the unit cost falls as the number rises, the solution scales well. If it stays the same or rises, there is a cost driver that grows along, such as a fee per user or an inefficient query.
WHY: The total bill alone is misleading: it may double and still be good news if the number of customers has tripled.

## SCENARIO MEDIUM
Your team estimates 240,000. The sales department says: "Write 180,000, or we will lose the order." What do you do?
ANSWER: I do not change the number for the same content. I ask what the customer really needs first, and what the budget is. Then I look for a smaller first step that costs about 180,000 and is useful by itself, and offer the rest as a second step with a price. I also name the assumptions that would make it cheaper, for example that the customer cleans the data. If the management nevertheless wants to offer below the cost, this is a business decision that it can make; then it should be recorded as such, and the missing amount must be planned.
WHY: A price that is too low comes back as overtime, poor quality or disputes about every change. The order is won, and the customer is lost.

## SCENARIO HARD
After three months of operation, the cloud bill is three times the estimate. The sponsor is angry. How do you proceed?
ANSWER: First I give an honest state of affairs on the same day: how high, since when, and whether it is still rising. Then I break the bill down by service and compare it with the assumptions of the estimate. Often a few items explain most of it: logs, data leaving the cloud, test systems running day and night, a database that is too large. I sort the measures into immediate ones, such as switching off and shorter storage, and those that need a change. I also check whether the load is higher because the solution is more successful; then the unit cost is what counts. In future, there will be labels for each part, a monthly comparison with the plan, and an alarm at 80 percent of the budget.
WHY: The mistake was not only the estimate but that nobody looked for three months. The first real month would have shown the difference.

## THEORY HARD
How do you deal with the uncertainty of an estimate when a fixed price is demanded?
ANSWER: I separate what is certain from what is uncertain. For the known part a fixed price is possible. For the uncertain part I offer a small paid phase beforehand, for example a trial of the connection to the till system, and give the fixed price after it. If the price must be named now, it contains a surcharge for the risk, and I write down the assumptions under which it holds and what happens if they are not true. I also define exactly what is included.
WHY: A fixed price does not remove the risk; it moves it to one side, which wants to be paid for it. The customer often gets a better price if they bear part of the uncertainty themselves.

## CODE_OUTPUT MEDIUM
Two ways are compared by their total cost over the years (in thousand euros). What does this Python program print?

```python
build = {"once": 120, "per_year": 30}
rent = {"once": 20, "per_year": 60}

for year in range(1, 6):
    cost_build = build["once"] + build["per_year"] * year
    cost_rent = rent["once"] + rent["per_year"] * year
    print(year, cost_build, cost_rent, "build" if cost_build < cost_rent else "rent")
```
ANSWER: It prints five lines: `1 150 80 rent`, `2 180 140 rent`, `3 210 200 rent`, `4 240 260 build` and `5 270 320 build`. Building costs 100 more at the start and saves 30 each year, so that it becomes cheaper after a little more than three years.
WHY: The calculation does not decide the matter by itself. Whoever rents starts sooner and can stop after two years. If it is uncertain whether the solution will still be needed in four years, renting may be right in spite of the higher total.
