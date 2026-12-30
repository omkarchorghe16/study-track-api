# Topic: Cloud Platform Design

# Lesson

## TEXT Big picture
A cloud platform is the ground on which solutions stand: accounts, networks, access, chosen services, and the connection to what stays outside the cloud. If each project creates this ground for itself, the company soon has twenty different ones, with open doors that nobody knows of and bills that nobody understands. A solutions architect does not have to build the platform alone, but must design the solution so that it stands on it safely, and must notice when the ground itself is missing.

## TEXT Level 1: Basics
Think of a new housing estate. Before the first house, there are streets, water, electricity and house numbers. Somebody decides which plots exist and where the fence runs. Then each builder can begin without laying a water pipe of their own.

In the cloud, the plots are accounts, the streets are networks, and the house numbers are names and labels.

Our example is a chain of 40 garden centres. Its online reservation is the first solution in the cloud. The till system stays in the data centre of the head office.

## TABLE Key terms
| Term | Meaning | In the garden centre project |
| Region | A place with several data centres | Frankfurt |
| Availability zone | An independent part of a region | Zone A, zone B |
| Account or subscription | A closed area with its own bill and rights | "Collect, production" |
| Landing zone | The prepared ground for solutions | Accounts, network, login, logs |
| Managed service | The provider runs it | Database, queue |
| Hybrid | Part in the cloud, part at home | Till system stays |

## STEPS Level 2: Working knowledge
The order for a first solution in the cloud:
1. Clarify what must be true for all solutions: region, login, records, who pays.
2. Create separate accounts for production and for everything else.
3. Plan the networks: what is public, what is private, what must reach the data centre?
4. Choose services: as much managed as possible, as few kinds as possible.
5. Describe everything in files, so that it can be repeated.
6. Connect the systems that stay at home, and plan what happens if this connection fails.
7. Set budgets and alarms before the first load arrives.

## DIAGRAM The ground and the solution
Company rules -> Landing zone : region, login, logs
Landing zone -> Test account : created alike
Landing zone -> Production account : created alike
Test account -> Production account : same files
Production account -> Online reservation : runs here
Online reservation -> Connection to head office : needs stock
Connection to head office -> Till system : stays there

## TEXT Level 3: Advanced
The provider and the customer share responsibility. The provider looks after buildings, hardware and the inside of managed services. The customer looks after access rights, settings and data. Most known incidents in the cloud arise on the customer's side: a storage area that is open to everyone, a key in the code.

Everything can be created with a click, and that is the danger. What was made by hand cannot be repeated and is never deleted. So hands are for trying out in a separate area, and files are for everything that lasts.

Limits exist in the cloud too: number of servers, addresses, calls per second. Many can be raised on request, but this takes days. Ask before the season and not on the Saturday.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do we separate, connect and protect? | Accounts and networks |
| Which services do we take, and which not? | Choosing cloud services |
| What about systems outside, or a second provider? | Hybrid and multi-cloud |

## TEXT Level 4: Architect
The first solution shapes the ground for all that follow. If it is in a hurry, it creates one account, one network and rights for everybody, "for the time being". Three years later, twelve solutions are standing on it, and nobody dares to touch it. So include a small but clean basis in the first project, and show it openly in the costs.

Conversely, do not build a city for one house. A company with one solution needs three accounts and a simple network, and not the reference architecture of a large bank.

## TEXT A design decision
Who should pay for the ground? Option one: the reservation project does everything itself. Option two: first a platform project of a year. Option three: the project builds a minimum that others can use as well, and head office IT takes it over.

You recommend option three. Separate accounts, the company login, central records and a budget alarm take about two weeks. Option two would miss the season and build things that nobody has asked for yet. Head office IT takes part from the beginning, because it will look after it. If five solutions were already waiting, a small platform team would be the better start.

## LIST Common mistakes
- One account for everything. A test deletes production data. Separate from the start.
- Everything by hand. Nobody can repeat it. Describe it in files.
- No budget alarm. The first bill is a shock. Set it on the first day.
- Copying the reference architecture of a large company. It overwhelms the team. Begin small and clean.

## LIST Remember
- Prepare the ground before the house, but no larger than needed.
- Separate production from everything else.
- Rights, settings and data are your responsibility.
- Take managed services where possible.
- Know the limits before the season.
- The first solution sets the example.

# Subtopic: Accounts and networks

# Lesson

## TEXT Big picture
Accounts and networks are the walls and doors of the cloud. An account separates rights, limits and costs: whoever has a key to one cannot get into the other. A network determines which parts can reach each other and which can be reached from the internet. If both are missing or arranged by chance, one error or one stolen key affects everything. Changing it later is among the most expensive work there is, because everything is standing on it. So it is one of the few things that should be thought through before the first line of code.

## TEXT Level 1: Basics
Imagine a hospital. The entrance hall is open to all. The wards are open to visitors at certain times. Only staff may enter the operating theatre, and the pharmacy has its own lock. The laboratory in the next building is a separate house with a separate key.

The separate houses are the accounts. The areas inside are the networks. The doors with their rules are the firewalls.

Our example is the online reservation for 40 garden centres.

## TABLE Key terms
| Term | Meaning | Small example |
| Account | Area with its own rights, limits and bill | Production, test |
| Virtual network | Your own closed network in the cloud | 10.20.0.0/16 |
| Subnet | Part of it, in one zone | 10.20.1.0/24 |
| Public subnet | Reachable from the internet | Only the load balancer |
| Private subnet | Not reachable from outside | Service, database |
| Security group | A firewall for a single part | Database: only from the service |
| CIDR | Notation for a range of addresses | /24 = 256 addresses |

## CODE First example
An address plan. It is made once and hardly ever changed afterwards. No range overlaps with another, not even with the head office, because otherwise the two could never be connected. The empty ranges are deliberate.
```text
Range            Used for
---------------  -----------------------------------------
10.10.0.0/16     head office and branches (exists already)
10.20.0.0/16     cloud, production
  10.20.0.0/24     public, zone A      load balancer
  10.20.1.0/24     public, zone B      load balancer
  10.20.10.0/24    private, zone A     services
  10.20.11.0/24    private, zone B     services
  10.20.20.0/24    private, zone A     database
  10.20.21.0/24    private, zone B     database
10.30.0.0/16     cloud, test
10.40.0.0/14     free, for later (10.40 to 10.43)
```

## STEPS Level 2: Working knowledge
How to set up accounts and networks:
1. Create separate accounts, at least for production, test, and central records.
2. Connect them with the company login. No personal passwords per account.
3. Make an address plan together with the network team of the company.
4. Spread the subnets over at least two zones.
5. Put only the load balancer into the public area. Everything else is private.
6. Write rules from part to part: the service may reach the database on one port, and nobody else.
7. Reach services of the provider by private ways, where this is offered.
8. Send all records to an account in which nobody can delete them.
9. Set company rules that apply to all accounts, for example only permitted regions.

## DIAGRAM The way of a request
Customer -> Load balancer, public : HTTPS
Load balancer, public -> Service, private : port 8080 only
Service, private -> Database, private : port 5432 only
Service, private -> Gateway for outgoing : email supplier
Gateway for outgoing -> Email supplier : fixed address
Service, private -> Private endpoint : file storage
Head office -> Service, private : through VPN

## TEXT Level 3: Advanced
The most effective wall is the account and not the network. If an attacker steals the key of the test environment, a separate account stops them, even if the network is set up wrongly. So the first question is "which account?" and only then "which subnet?".

Addresses run out faster than one thinks. Some services take one address for each container. A subnet with 256 addresses, of which the provider keeps a few for itself, is then full with 200 containers. Choose private subnets generously; private addresses cost nothing. Overlapping ranges, on the other hand, take revenge at the first connection with another company.

Outgoing traffic is often forgotten. Most look only at who may enter. But a program that has been broken into wants to send data out. If the service only needs to reach the email supplier and the file storage, permit exactly that.

Traffic costs money. Data between zones, through gateways and out of the cloud is charged, and it appears on the bill under names that nobody recognises. A chatty service that is spread over two zones, or large files that pass through a gateway instead of a private endpoint, are typical causes.

Access for administrators needs no open door. Modern providers offer access through the login, without a public address and with a record. A server with an open SSH port on the internet is attacked within minutes.

## CODE Production example
An experienced engineer describes network and rules as a file, here with Terraform for AWS. It is better than clicking: it can be checked by a second person, is the same in test and production, and the rule for the database refers to the service and not to addresses. So it stays right when servers come and go.
```hcl
variable "name"   { type = string }  # "collect-prod" or "collect-test"
variable "cidr"   { type = string }  # "10.20.0.0/16" or "10.30.0.0/16"
variable "vpc_id" { type = string }
variable "zones"  { type = list(string) }

resource "aws_subnet" "service" {
  count             = length(var.zones)
  vpc_id            = var.vpc_id
  availability_zone = var.zones[count.index]
  cidr_block        = cidrsubnet(var.cidr, 8, 10 + count.index) # x.x.10.0/24, ...
  tags              = { Name = "${var.name}-service-${count.index}" }
}

resource "aws_security_group" "service" {
  name        = "${var.name}-service"
  description = "Reservation service"
  vpc_id      = var.vpc_id
}

resource "aws_security_group" "database" {
  name        = "${var.name}-database"
  description = "Database, reachable only from the service"
  vpc_id      = var.vpc_id
}

# The rule names the service, not an address range.
resource "aws_vpc_security_group_ingress_rule" "database_from_service" {
  security_group_id            = aws_security_group.database.id
  referenced_security_group_id = aws_security_group.service.id
  ip_protocol                  = "tcp"
  from_port                    = 5432
  to_port                      = 5432
  description                  = "PostgreSQL from the reservation service"
}
```

## TABLE This or that
| Aspect | One account | Account per environment | Account per solution and environment |
| Damage by one error | Everything | One environment | One solution |
| Costs visible | By labels only | Per environment | Exactly |
| Effort | Low | Low | Needs automation |
| Limits of the provider | Shared by all | Shared per environment | Separate |
| Choose when | Trying out | One or two solutions | Several teams |

## TEXT Level 4: Architect
The number of accounts is not a goal. Each needs login, records, budget and someone who feels responsible. If they are created automatically from a template, fifty are easy. If they are created by hand, five are too many. So the question is first of all: how do we create the next one?

The network team of the company has often been working for twenty years with a wall around the data centre. In the cloud, identity is the more important wall. Bring both ways of thinking together early. If you treat the network team as an obstacle, you will wait three months for a VPN.

Think about how solutions talk to each other. If every network is connected with every other one, the walls are gone again. It is better if solutions offer interfaces that can be reached from others through a gateway or a private endpoint, and the networks stay separate.

And decide centrally only what has to be the same: permitted regions, login, records, address ranges, forbidden things such as public storage. Everything else belongs to the teams. Rules that are enforced automatically are better than those in a document, but they need a quick way for exceptions.

## DIAGRAM Accounts of the company
Company login -> Production account : few people
Company login -> Test account : team
Central rules -> Production account : region, no public storage
Central rules -> Test account : region, budget
Production account -> Records account : cannot be deleted
Test account -> Records account : cannot be deleted
Address plan -> Production account : 10.20.0.0/16
Address plan -> Test account : 10.30.0.0/16

## TEXT A design decision
Should the staff tablets in the branches reach the service through the VPN of the company or over the internet? Option one: only through the VPN. Option two: over the internet, protected by login. Option three: over the internet, with login, and only from registered devices.

You recommend option three. All 40 branches would hang on the VPN and thus on the head office; if it fails, nobody can hand over an order. The login with a registered device protects better than the network, because it recognises the person and the device. The administration of the solution, in contrast, stays reachable only through the company network. If the tablets had access to payment data, or if the rules of the company demanded it, a private connection would be right.

## LIST Common mistakes
- Production and test in one account. A script deletes the wrong database. Separate them at account level.
- Overlapping addresses. A connection is impossible later. Make a plan with the network team.
- Database in the public area, "only for a moment". It stays there. Use access through the login.
- Rules such as "everything from everywhere". The firewall is decoration. Permit part to part.
- Ignoring outgoing traffic. Data flows out unnoticed. Permit only the known destinations.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Public or private subnet? | Reachable from outside, example, load balancer |
| Working | Design the network for a web solution | Two zones, areas, rules, outgoing, access |
| Advanced | Why several accounts? | Limits damage, rights, cost, quotas |
| Architect | 30 teams go into the cloud | Template, central rules, address plan, exceptions |

## LIST Remember
- The account is the strongest wall.
- Only the load balancer is public.
- Rules go from part to part and not from address to address.
- Never let address ranges overlap.
- Think of the outgoing traffic.
- Records belong where nobody can delete them.
- Create the next account from a template.

# Questions

## THEORY EASY
What is the difference between a public and a private subnet, and what belongs in each?
ANSWER: From a public subnet there is a direct way to the internet and back; parts with a public address can be reached from outside. A private subnet does not have this way in. The load balancer belongs in the public one. Services and databases belong in the private one; they get requests only through the load balancer. If they need to reach something outside, they use a gateway for outgoing traffic.
WHY: Private is not automatically safe. The rules between the parts and the login are needed all the same.

## MULTIPLE_CHOICE MEDIUM
Why is a separate account for the test environment better than only a separate network in the same account?
OPTIONS:
(*) Rights, limits and costs are separated too, so a stolen key or an error cannot reach production
( ) Networks in the same account cannot be separated technically
( ) A second account makes the servers faster
( ) The provider demands it for each environment
ANSWER: The network separates only the traffic. With rights in the common account, somebody could delete the production database without using the network at all.
WHY: Limits matter as well: if a load test uses up the permitted number of servers in the common account, production cannot grow.

## THEORY MEDIUM
Why must address ranges of cloud networks, data centre and partners not overlap?
ANSWER: If two networks use the same addresses, a router cannot know which of the two is meant. They then cannot be connected directly. Changing addresses later means moving almost everything. So I agree on a plan with the network team before the first network, with reserves for further environments, regions and acquired companies.
WHY: As an emergency solution, addresses can be translated, or single services can be offered through private endpoints. Both make troubleshooting harder.

## THEORY MEDIUM
Why should rules for the database refer to the group of the service and not to IP addresses?
ANSWER: In the cloud, servers come and go; their addresses change with each release and each growth. A rule with addresses is either constantly out of date or so wide that it lets in too much. If the rule says "from members of the group service", each new server of the service is permitted automatically and nothing else is. In addition, the rule can be read: one sees who may talk to whom.
WHY: This works within a connected network. For partners outside, fixed addresses are often still needed, but then together with a login.

## SCENARIO MEDIUM
A developer asks you to open the production database to the internet "only for today", to look for an error from home. What do you do?
ANSWER: I do not open it. I ask what they need to see, and offer a safe way: access through the company login with a time limit, only reading, with a record, through a bridge offered by the provider. Perhaps a query by a colleague with access is enough, or the logs show the error. If this way does not exist yet, I put it on the list with high priority, because the wish will come again. I also explain that open databases are found by automatic scans within a short time.
WHY: "Only for today" is rarely undone. If the safe way is slower than the unsafe one, people will find the unsafe one; so it must be made easy.

## SCENARIO HARD
You take over a cloud environment: one account, 60 servers, one network, everyone has administrator rights. Production and test are mixed. Where do you begin?
ANSWER: First with what can go wrong at once, without rebuilding anything: second factor for everyone, unused keys blocked, public storage and open ports closed, backups checked, records switched on and stored in a separate account. Then I reduce the rights, starting with those that nobody uses. After that I create new accounts from a template and move one solution after another, first the test environments, because the risk is lower. New things only go to the new place. For each step there is a way back. The old account shrinks until only a little is left.
WHY: A big rebuilding at once would endanger operation, and nothing at all would leave the danger. The first measures take a few days and remove the largest part of the risk.

## THEORY HARD
How do solutions in different accounts talk to each other without all networks being connected?
ANSWER: The providing side offers an interface: through an API gateway with a login, through a private endpoint that makes exactly one service visible in the network of the other, or through messages in a queue or an event service. So the other side sees the service and not the network behind it. Address ranges may even overlap then. A general connection of networks I use only where many systems really have to reach each other, such as with the head office, and with rules in between.
WHY: If all networks are connected, the separation by accounts loses much of its value: whoever gets into one can look around in all of them.

## CODE_OUTPUT MEDIUM
What does this Python program print?

```python
import ipaddress

office = ipaddress.ip_network("10.10.0.0/16")
prod = ipaddress.ip_network("10.20.0.0/16")
partner = ipaddress.ip_network("10.20.128.0/20")

print(office.overlaps(prod))
print(prod.overlaps(partner))
print(ipaddress.ip_network("10.20.10.0/24").num_addresses)
```
ANSWER: It prints `False`, `True` and `256`. The range of the office and that of production lie beside each other. The range of the partner lies completely within production, because 10.20.128.0 begins with 10.20. So these two networks could not be connected directly.
WHY: In practice, fewer than 256 addresses can be used, because the provider keeps a few in each subnet for itself; with AWS there are five.

# Subtopic: Choosing cloud services

# Lesson

## TEXT Big picture
The large providers offer hundreds of services, and for almost every task there are several. The choice decides how much work remains with the team, what the solution costs, and how hard it is to leave. Without a method, teams take what they saw in the last conference talk, or what they know from the data centre: virtual servers for everything. Both become expensive. The aim is a small set of services that fits the task, the people and the load, and that somebody can still understand in three years.

## TEXT Level 1: Basics
You need to get around in a city. You can buy a car, rent one, take a taxi or use the bus. If you own the car, you look after tyres and insurance, but you can go anywhere. With the taxi, you look after nothing and pay per trip. If you drive all day, the taxi is expensive. If you drive twice a month, the car is.

It is the same with cloud services: how much do you want to look after yourself, and how often do you use it?

Our example is the online reservation for 40 garden centres, with strong Saturdays and quiet nights.

## TABLE Key terms
| Term | Meaning | Small example |
| Virtual server | A computer that you look after | Old Windows program |
| Container service | Runs your container, no servers to care for | Reservation service |
| Function | Runs only when something happens | Resize a picture |
| Managed database | Provider does backup, updates, failover | PostgreSQL |
| Object storage | Files of any size, very durable | Pictures, stock files |
| Cold start | Delay when nothing was running | 0.5 to several seconds |
| Quota | Limit per account | 1,000 functions at a time |

## CODE First example
The choice of services as a table on half a page. For each task there is one service, a reason, and what was not chosen. The last column will be the most useful in two years. Names are kept general; each large provider has something suitable.
```text
Task                 Chosen                  Because                  Not chosen
-------------------  ----------------------  -----------------------  -----------------
Reservation service  container service       runs all day, team       Kubernetes: too
                                             knows Java               much to look after
Database             managed PostgreSQL,     rules and relations,     own server,
                     two zones               failover included        document database
Stock files          object storage          large, cheap, starts     network drive
                                             the next step
Reading the files    function                every 15 min, short      server that waits
Emails that wait     managed queue           no operation             own message broker
Tablet and web page  static files, network   fast, almost free        web server
```

## STEPS Level 2: Working knowledge
How to choose:
1. Describe the task without a product: "receive files every 15 minutes and check them".
2. Note the load: constant or in peaks, how long does a run take, how quickly must the answer come?
3. Begin at the managed end. Go towards more own work only with a reason.
4. Check the hard limits: maximum running time, size, connections, regions.
5. Calculate the cost for a normal and for the strongest month.
6. Ask who knows it and who will run it.
7. Ask how you would get away from it: are data and interface open?
8. Limit the number. Two similar tasks should use the same service.
9. Try the critical point for a day or two.

## DIAGRAM Questions on the way to the service
Task -> Is there a finished service? : e.g. email, login
Is there a finished service? -> Take it : yes
Is there a finished service? -> Short and now and then? : no
Short and now and then? -> Function : yes
Short and now and then? -> Special needs? : no, runs constantly
Special needs? -> Container service : no
Special needs? -> Virtual server or cluster : yes, with reason

## TEXT Level 3: Advanced
Functions are convenient and have edges. They have a maximum running time. The first call after a pause is slower. And they grow quickly: if 800 run at the same time, each opens its own connection to the database, which may be built for 200. So they fit events and short tasks, and need a limit on simultaneous work when a database stands behind them.

"Serverless" does not always mean cheap. Paying per call is excellent for a task that runs a hundred times a day. If the same thing runs all day under constant load, a container is usually much cheaper. There is a crossing point, and one can calculate it.

Managed does not mean without work. With a managed database, the provider takes care of backup, updates and failover. The size, the indexes, slow queries, access rights and a practised restore remain with you. Updates also bring short interruptions, which the program must be able to bear.

Services differ in how firmly they hold you. A container and a PostgreSQL database run elsewhere too. A solution of 30 functions connected by the event service, workflow service and special database of one provider would have to be rewritten. This may be worth it, but it should be decided.

The newest service is seldom the best choice for the core of a solution. Limits are little known, the region is missing, or it is discontinued. Take something that has been in general use for some years for the core, and try new things at the edge.

## CODE Production example
An experienced architect calculates the crossing point between paying per call and a constantly running container. It is better than a feeling, because it shows from which load on the choice changes. With these example values, containers become cheaper from about 40 million calls a month. The prices must be replaced by the current ones of the provider.
```python
# Example prices in euros; look up the current ones for your provider and region.
PER_MILLION_CALLS = 0.20
PER_GB_SECOND = 0.0000167
CONTAINER_PER_HOUR = 0.05  # one small container, runs all the time
HOURS = 730  # per month


def functions(calls, seconds, gigabytes):
    return calls / 1e6 * PER_MILLION_CALLS + calls * seconds * gigabytes * PER_GB_SECOND


# 100 calls per second per container is an assumption: measure it in a load test.
# Factor 2: containers are added and removed with the load, but not at once.
def containers(calls, per_second_each=100, peak_factor=2, at_least=2):
    peak = calls / (HOURS * 3600) * peak_factor
    needed = max(at_least, -(-peak // per_second_each))  # rounded up
    return needed * CONTAINER_PER_HOUR * HOURS


print(f"{'calls per month':>16} {'functions':>10} {'containers':>11}")
for calls in (3_000, 1_000_000, 20_000_000, 50_000_000, 200_000_000):
    f, c = functions(calls, 0.2, 0.5), containers(calls)
    print(f"{calls:>16,} {f:>10.2f} {c:>11.2f}  {'functions' if f < c else 'containers'}")
```

## TABLE This or that
| Aspect | Function | Container service | Kubernetes, managed | Virtual server |
| You look after | Code | Code, container | Also cluster and add-ons | Also operating system |
| Starts | At once to seconds | Seconds to a minute | Seconds, if nodes are there | Minutes |
| Pays for | Calls and time | Running time | Nodes and cluster | Running time |
| Typical limit | Running time, connections | Fewer special settings | Needs a team | Updates by hand |
| Choose when | Events, rare or uneven load | Normal services | Many services, own platform team | Old or special software |

## TEXT Level 4: Architect
Few kinds of services are worth more than the best one for each task. Every kind has its own way of failing, its own rights and its own prices. A team of five can master about six to eight well. If the reservation has a queue, the next solution should use the same queue, even if another one would be five percent better.

A company therefore benefits from a short list: recommended, permitted with a reason, not permitted. Whoever takes something from the first group finds templates, monitoring and people who know it. The list must live: once or twice a year, something is added and something removed.

Look at the whole bill and not only at the service. A cheap function that calls an expensive interface, writes large logs and sends data through a gateway is not cheap. The connections between services often cost more than the services.

Consider what the people already know. A team with ten years of PostgreSQL will solve a problem at night in minutes; with an unknown database it will read documentation. New knowledge is an investment, and one per project is a good measure.

And think of the end. For each service that holds data: how do we get it out, in which format, how long does it take? If this is clear, you can use the special strengths of the provider with a good conscience.

## DIAGRAM The chosen services together
Web page -> Delivery network : static files
Web page -> Container service : reserve
Container service -> Managed PostgreSQL : reservations
Container service -> Managed queue : emails to send
Managed queue -> Function: email : one after another
Object storage -> Function: stock : new file arrived
Function: stock -> Managed PostgreSQL : at most 5 together
Till system -> Object storage : every 15 min

## TEXT A design decision
On what should the reservation service run? Option one: functions, one per interface. Option two: a container service with at least two containers. Option three: a managed Kubernetes cluster.

You recommend option two. Functions would save perhaps 60 euros a month at this load, but that is not what decides here. In the morning, nobody should wait for a slow first start, the database is protected by one common connection pool, and the team already knows how to run and test a normal Java service. Kubernetes would be worth it with twenty services and a team for the platform, but here there are three services and three people. The container can be moved to any of the other two later. If reservations came only a few times an hour, you would take functions and pay almost nothing.

## LIST Common mistakes
- Virtual servers for everything, because they are familiar. The team looks after updates instead of functions. Begin at the managed end.
- Functions in front of a small database without a limit. At the peak, all connections are used up. Limit simultaneous work.
- A different special service for each task. Nobody has an overview. Keep a short list.
- Reading limits only when they are reached. The solution stops at the peak. Check them when choosing.
- Comparing only list prices of the service. Traffic and logs are missing. Calculate the whole way.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Function, container or virtual server? | What you look after, suitable load, example |
| Working | Choose services for this solution | Task, load, limits, cost, people |
| Advanced | Functions bring the database down. Why? | Connections per instance, limit, pool, queue |
| Architect | How do you keep the variety under control? | Short list, templates, exceptions, regular review |

## LIST Remember
- Describe the task before the product.
- Begin with the managed service.
- Constant load favours containers, rare load favours functions.
- Check hard limits when choosing.
- Few kinds of services, well mastered.
- Managed still leaves work for you.
- Know how the data gets out again.

# Questions

## THEORY EASY
What remains your task if you use a managed database?
ANSWER: The provider takes care of hardware, installation, updates, backups and switching to the standby. My task remains to choose the size and the maintenance window, to design tables and indexes, to find slow queries, to manage access rights and encryption settings, to set how long backups are kept, and to practise the restore. The program must also be able to bear short interruptions, for example during an update.
WHY: "Managed" is often understood as "nobody has to look after it". The errors then arise exactly in the part that remained with the customer.

## MULTIPLE_CHOICE EASY
A task runs about 100 times a day, takes 5 seconds, and is started by a new file. Which service fits best?
OPTIONS:
( ) A virtual server that looks for new files every second
( ) A Kubernetes cluster with three nodes
( ) A large managed database
(*) A function that is started by the event
ANSWER: The task is short, rare and started by an event. You pay only for the few minutes of running time per day, and there is nothing to look after.
WHY: If the task took longer than the permitted running time or ran all day, a container would be the better choice.

## THEORY MEDIUM
Why can functions overload a relational database, and what do you do about it?
ANSWER: With growing load, the platform starts more and more instances, and each opens at least one connection of its own. A database allows only a limited number and needs memory for each. At the peak, new calls then fail. Remedies: limit the number of simultaneous instances, place a connection pool in between that many instances share, or put the tasks into a queue and work them off at a fixed speed. For constant load, a container service with its own pool is often simpler.
WHY: The function scales almost without limit, the database does not. Whenever something elastic stands in front of something rigid, a brake is needed in between.

## THEORY MEDIUM
What speaks against using the best special service for each task?
ANSWER: Each additional kind needs knowledge, rights, monitoring, rules for backup and somebody who can help at night. With ten kinds, nobody masters all of them. Moreover, it makes a change of provider harder, and data is distributed over many places. So a service that is already in use gets an advantage, and a new one must bring a clear benefit, not just a small one.
WHY: The costs of variety do not appear on any bill. They show up as longer disturbances and slower training of new colleagues.

## SCENARIO MEDIUM
A developer proposes a brand-new service that was presented at a conference last week. It would save a lot of code. How do you decide?
ANSWER: I am interested and ask which problem it solves and what we would do without it. Then I check: is it available in our region, is it generally available or only a preview, which limits and guarantees exist, how do we get our data out? I propose trying it in a small, unimportant part, with a fixed end and a question that we want to answer. For the core of the solution I stay with something proven, but keep the border so that it can be exchanged. In half a year, we look at it again.
WHY: Enthusiasm for new things is valuable and should not be stifled. The question is not "new or old" but where an error would be bearable.

## SCENARIO HARD
A solution consists of 45 functions, three workflows and two special databases of one provider. The team says that every change takes longer than before. What do you recommend?
ANSWER: I first look for the reasons: can the solution not be started on a developer's computer, does nobody know the flow through all functions, do changes always affect several at once? I follow the ten most frequent changes. Often it turns out that functions belong together in terms of business and were cut too small. These I would combine into a few larger units, for example a container service per business area, and leave functions where they fit: for events and short tasks. I proceed step by step, beginning with the area that is changed most often, and measure whether changes become faster. The databases stay for the time being, unless they are the cause.
WHY: The number is not the error, but the cut. A complete rebuild would stop development for months; the most-changed area brings most of the benefit.

## THEORY HARD
How do you calculate whether paying per call or a constantly running service is cheaper?
ANSWER: I need the number of calls per month, their duration and memory, and the distribution over the day. For functions: calls times price, plus calls times duration times memory times price. For containers: the number that is needed at the peak, but at least two for reliability, times hours times price. If automatic growth is used, I calculate with the average and not with the peak. The crossing point is where both are equal. Then I add what is the same or different: gateway, logs, traffic, and the working hours for operation.
WHY: With small amounts, functions practically always win, since two containers run at night too. The working time often weighs more than the difference in price; so I calculate it as well.

## CODING MEDIUM
Write a small Python function that recommends a type of service from the running time per call, the calls per day and whether an operating system of one's own is needed. Explain the limits you use.
ANSWER: The function first checks the hard conditions: a special operating system demands a virtual server, a long running time excludes functions. Then the share of the day decides in which something is running. If it is small, a function is suggested; otherwise a container service. The limits are named constants, so that they can be adapted to the provider.
WHY: Such a rule does not replace thinking, but it makes the criteria visible and leads to similar decisions in different teams. The limit of 15 minutes, for example, applies to AWS Lambda; others have different values.
EXAMPLE:
```python
LONGEST_FUNCTION_SECONDS = 15 * 60
BUSY_SHARE = 0.25  # from here on something runs nearly all the time
SECONDS_PER_DAY = 86_400


def recommend(seconds_per_call: float, calls_per_day: int, needs_own_os: bool = False) -> str:
    if seconds_per_call <= 0 or calls_per_day < 0:
        raise ValueError("duration must be positive, calls must not be negative")
    if needs_own_os:
        return "virtual server"
    if seconds_per_call > LONGEST_FUNCTION_SECONDS:
        return "container job"
    busy = seconds_per_call * calls_per_day / SECONDS_PER_DAY
    return "function" if busy < BUSY_SHARE else "container service"


assert recommend(5, 100) == "function"
assert recommend(0.2, 2_000_000) == "container service"
assert recommend(3_600, 1) == "container job"
assert recommend(1, 10, needs_own_os=True) == "virtual server"
```

# Subtopic: Hybrid and multi-cloud

# Lesson

## TEXT Big picture
Hybrid means that part of a solution runs in the cloud and part in your own data centre or in branches. Multi-cloud means using several cloud providers. Both are often the reality before anybody has decided on them: the old system cannot move, and an acquired company uses a different provider. They become a problem if nobody designs the border. Then the fast cloud waits for the slow old system, and a failed line stops both. The task is to choose the cut so that each side can also live for a while without the other.

## TEXT Level 1: Basics
A family has moved, but the workshop has stayed in the old house. If they drive over for each screw, they spend the day on the road. If they keep a box with the most important things in the new house and fetch supplies once a week, it works well, even if the road is closed for a day.

The box is a copy of the data, the weekly trip is the regular exchange.

Our example: the online reservation runs in the cloud; the till system stays in the head office until 2029.

## TABLE Key terms
| Term | Meaning | Small example |
| Hybrid | Cloud and own location together | Till system at home |
| Multi-cloud | Several cloud providers | Provider A and B |
| VPN | Encrypted tunnel over the internet | Head office to cloud |
| Dedicated line | Own connection to the provider | For large amounts |
| Latency | Time on the way | 2 ms locally, 30 ms to the cloud |
| Data gravity | Programs move to where the data is | Reports next to the data |
| Egress | Data leaving the cloud, usually charged | Nightly copy home |

## CODE First example
Why the cut matters. The same page needs 40 small queries. If program and database are in the same place, nobody notices. If a line of 30 milliseconds lies between them, the page becomes unusable, although no part has become slower.
```text
Page with 40 queries, one after another

Program and database in one place:    40 x  1 ms =   40 ms
Program in the cloud, database at
home, 30 ms there and back:           40 x 31 ms = 1240 ms

Ways out:
  one query that fetches everything:   1 x 45 ms =   45 ms
  a copy of the data in the cloud:    40 x  1 ms =   40 ms
```

## STEPS Level 2: Working knowledge
How to design a hybrid solution:
1. List what cannot move and why: contract, machine, law, effort.
2. Look for a cut at which few and rare exchanges are needed. Never cut between a program and its database.
3. Decide for each kind of data which side leads.
4. Prefer copies, files and messages to direct calls across the line.
5. Choose the connection: internet with encryption, VPN or a dedicated line.
6. Write down what each side does when the line fails for an hour or a day.
7. Use one login for both sides.
8. Bring monitoring together in one place.
9. Calculate the cost of data that leaves the cloud.

## DIAGRAM The cut between cloud and head office
Customer -> Reservation in the cloud : works without line
Reservation in the cloud -> Stock copy : reads locally
Till system -> File transfer : every 15 min
File transfer -> Stock copy : over VPN
Reservation in the cloud -> Queue for home : sold plants
Queue for home -> Head office reports : waits if line fails
Company login -> Reservation in the cloud : same people

## TEXT Level 3: Advanced
A direct call from the cloud into the data centre joins the fates of both. If the till system is slow, the web page is slow. If somebody restarts the firewall in the head office, the shop is down on Saturday. So the rule is: across the border only what may also come later. If a direct call is unavoidable, give it a short timeout and a prepared answer for the failure.

The direction in which the connection is opened matters. If the data centre sends files to the cloud, no door has to be opened in its firewall. That is quickly approved. If the cloud should reach in, a long discussion begins, and rightly so.

Multi-cloud sounds like freedom and often means double work. Whoever wants to run each solution on every provider may only use what all of them have in common, and gives up the best services. Two teams, two sets of rights, two monitorings, and data between providers costs money. Real reasons are: an acquired company, a legal demand, a special service that only one offers, or customers who prescribe the provider.

Protection against the failure of a provider is the most frequently named and weakest reason. Switching over a complete solution to a second provider needs constant copying of the data and regular practice. Hardly anybody does it. Two regions of the same provider usually bring more safety for less money.

At the edge there are places with their own conditions: branches, factories, ships. There, a small part on the spot must be able to carry on alone and compare data later.

## CODE Production example
An experienced engineer writes the call across the border so that the cloud part survives without the head office. It is better than a simple call with an error message: the time is strictly limited, the last known value is used and marked with its age, and after several failures the head office gets a rest.
```python
import time
from dataclasses import dataclass


@dataclass(frozen=True)
class Answer:
    value: object
    age_seconds: float  # 0 = fresh from the head office
    fresh: bool


class AcrossTheLine:
    def __init__(self, ask_home, keep_for=3_600, failures_allowed=3, rest=60, clock=time.monotonic):
        self.ask_home = ask_home  # must have its own short timeout, e.g. 0.5 s
        self.keep_for, self.failures_allowed, self.rest = keep_for, failures_allowed, rest
        self.clock = clock
        self.known = {}  # key -> (value, time)
        self.failures, self.closed_until = 0, 0.0

    def get(self, key):
        now = self.clock()
        if now >= self.closed_until:
            try:
                value = self.ask_home(key)
            except (OSError, TimeoutError):
                self.failures += 1
                if self.failures >= self.failures_allowed:
                    self.closed_until = now + self.rest  # do not press on a sick system
                    self.failures = 0
            else:
                self.failures = 0
                self.known[key] = (value, now)
                return Answer(value, 0, True)
        if key in self.known:
            value, when = self.known[key]
            if now - when <= self.keep_for:
                return Answer(value, now - when, False)
        return None  # the page then shows "please ask in the branch"
```

## TABLE This or that
| Aspect | All in one cloud | Hybrid | Several clouds, one per solution | One solution on several clouds |
| Effort | Lowest | Medium | Medium to high | Highest |
| Uses special strengths | Fully | Fully | Fully | Only what is common |
| Dependence | One provider | Provider and own line | Per solution | Low |
| Main danger | Prices and rules of one | The line and the border | Knowledge is spread | Complexity |
| Choose when | Nothing speaks against it | Something cannot move | Acquisition, customer demands it | Law or business model demands it |

## TEXT Level 4: Architect
Hybrid is a state with a direction. Is the old system to disappear, or will it stay on purpose? If it is to disappear, design the border so that the old part becomes smaller step by step, and set a date. If it stays, invest in a good connection and in people who look after it. The most expensive form is a hybrid that nobody has decided on: two worlds for ever, both half maintained.

When management demands multi-cloud, ask about the worry behind it. Price? Then negotiate and keep data exports ready. Failure? Then calculate two regions. Politics or law? Then find out what exactly is demanded; often a tested exit plan is enough. "We could move the most important solution within six months, and here is the plan" satisfies many supervisory authorities, and costs a fraction of a parallel operation.

Data decides on the place. Where the large amounts lie, the programs will gather, because moving data takes time and money. So choose the place of the data carefully. The place of the programs follows from it.

Finally, look at the people. Every additional world needs somebody who knows it at three in the morning. If the company has only one such person per world, it has two single points of failure instead of one.

## DIAGRAM From hybrid to the target
Today: till at home -> Adapter in the cloud : files, VPN
Adapter in the cloud -> Online reservation : own format
Adapter in the cloud -> Reports : own format
New till system 2029 -> Adapter in the cloud : replaces the source
Today: till at home -> Switched off 2029 : fixed date
Exit plan -> Online reservation : tested once a year
Exit plan -> Data export : open formats

## TEXT A design decision
The board demands: "The solution must also run with a second provider, so that we are not dependent." Option one: build it for two providers from the start. Option two: ignore the demand. Option three: one provider, with open building blocks and a tested exit plan.

You recommend option three. The service is a container, the database is PostgreSQL, the files lie in open formats; only the queue and the login are special, and both are behind an interface of your own. Once a year, the team starts the solution from an export in an empty environment and measures the time. This costs about five days a year. Option one would raise the cost of development and operation by perhaps half. If the company were a bank with a corresponding demand by the supervisory authority, you would clarify the exact wording before deciding.

## LIST Common mistakes
- Program in the cloud, database at home. Each page waits for the line. Move both or work with a copy.
- Direct calls without a timeout. A slow old system stops the new one. Short limits and a prepared substitute.
- Multi-cloud as protection against failure without ever practising. It does not work when needed. Two regions and practice bring more.
- Forgetting the price of outgoing data. The nightly copy becomes the largest item. Calculate it beforehand.
- Hybrid without an aim. Two worlds are paid for ever. Set a direction and a date.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Hybrid or multi-cloud? | Own location and cloud against several providers |
| Working | Connect the cloud to an old system | Cut, copy, direction, failure of the line |
| Advanced | After the move, everything is slow. Why? | Many small calls, latency, one query, copy |
| Architect | The board demands multi-cloud | Worry behind it, cost, exit plan, two regions |

## LIST Remember
- Never cut between a program and its database.
- Across the line only what may come later.
- Each side must be able to live alone for a while.
- Let the home side open the connection.
- Multi-cloud needs a real reason.
- A tested exit plan is cheaper than double operation.
- Hybrid needs a direction and a date.

# Questions

## THEORY EASY
What is the difference between hybrid cloud and multi-cloud? Name a typical reason for each.
ANSWER: Hybrid means that part runs in the cloud and part at one's own location, for example because an old till system or a machine control cannot be moved. Multi-cloud means that several cloud providers are used, for example because an acquired company works with another one. A company can be both at the same time.
WHY: The two have different problems. With hybrid, the line and the border are in the foreground; with multi-cloud, it is the double knowledge and the data between the providers.

## MULTIPLE_CHOICE MEDIUM
After a program was moved to the cloud, a page takes 2 seconds instead of 80 milliseconds. The database has stayed in the data centre. What is the most probable cause?
OPTIONS:
( ) The servers in the cloud are generally slower
(*) The page makes many small queries, and each now travels over the long line
( ) The database has lost its indexes through the move
( ) The browser no longer stores the pages
ANSWER: The time on the way is added for each single query. With 60 queries at 30 milliseconds each, almost two seconds arise from waiting alone.
WHY: Faster servers do not help here. Fewer queries, a copy near the program or moving the database as well do.

## THEORY MEDIUM
Why is it often easier if the data centre sends data to the cloud than if the cloud fetches it?
ANSWER: Data centres usually permit connections from the inside to the outside but block those from outside. If the home side opens the connection, no new door in the firewall is needed; the attack surface stays small, and approval is quick. The old system also determines the time itself and is not surprised by requests at a bad moment.
WHY: Even for requests in the other direction, there is a way: a small program at home fetches the tasks from a queue in the cloud and sends back the result. The connection is again opened from the inside.

## THEORY MEDIUM
What must be clarified for the case that the connection between cloud and data centre fails?
ANSWER: For each process: can it go on, with which data, and how old may it be? Example: customers can go on reserving with the last stock, but after 45 minutes the page shows "ask in the branch". Which data is collected on both sides and exchanged later, and what happens with contradictions? How is the failure noticed, and who is informed? And after what time does another way begin, for example by telephone?
WHY: It must be tried out by really interrupting the line on a quiet day. Usually one then finds a forgotten direct call, often the login.

## SCENARIO MEDIUM
Management wants multi-cloud "so that we can negotiate prices better". What do you answer?
ANSWER: I take the aim seriously and calculate. Running each solution on two providers costs additional development, double knowledge, and the loss of special services. I compare it with the discount that could be expected. Usually the calculation does not work out. I propose cheaper means: build in a way that keeps the exit possible, export data regularly in open formats, compare offers before the contract is renewed, and use commitments for constant load. New independent solutions can be tendered freely; so the company knows both providers, without building everything twice.
WHY: The provider also gives way if a change is credible. A tested exit plan makes it credible, and costs a fraction of permanent parallel operation.

## SCENARIO HARD
A factory wants to control its machines from the cloud. The line fails about once a month for up to two hours. What do you propose?
ANSWER: The control itself must stay in the factory, because machines need answers within milliseconds and must not stop when the line fails. I would put a small system on the spot that controls, collects measurements and can run for days alone. The cloud does what is not urgent: long-term evaluation, comparison of factories, planning, distributing new versions. Measurements are stored on the spot and sent later. For orders from the cloud, it is determined what applies during a failure: the last valid plan. Updates are applied only at agreed times and with a way back.
WHY: Safety functions such as an emergency stop do not belong in this system at all; they have their own, specially approved technology. The question "what happens if the line is gone at this second?" decides on the cut.

## THEORY HARD
What is data gravity, and how does it influence the architecture?
ANSWER: The larger a collection of data is, the harder it is to move, and the more programs settle around it. Copying hundreds of terabytes takes days and costs money when leaving the cloud. So reports, analyses and new applications are built where the data lies. For the architecture it follows: the place of the large data is a decision for years and should be made knowingly. Calculations go to the data and not the other way round. If something is needed in another place, one sends small results there and not the raw data.
WHY: The effect also explains lock-in better than any special service: not the functions hold one fast but the amounts. A regular, tested export at least shows how long an exit would take.

## CODE_OUTPUT HARD
This shortened version of a protection against a failing data centre is called five times. What does the Python program print?

```python
def make(ask, allowed=2):
    known, state = {}, {"failures": 0}

    def get(key):
        if state["failures"] < allowed:
            try:
                known[key] = ask(key)
                state["failures"] = 0
                return known[key], "fresh"
            except TimeoutError:
                state["failures"] += 1
        return known.get(key), "old"

    return get

calls = []

def home(key):
    calls.append(key)
    if len(calls) > 1:
        raise TimeoutError
    return 3

get = make(home)
print([get("lavender") for _ in range(5)])
print(len(calls))
```
ANSWER: It prints `[(3, 'fresh'), (3, 'old'), (3, 'old'), (3, 'old'), (3, 'old')]` and `3`. The first call succeeds. The second and third fail, and the stored value is returned. After two failures, the data centre is no longer asked, so there are only three calls in total.
WHY: The shortened version has a flaw: it never asks again. A real protection tries again after a pause, as in the lesson, and it reports the age of the value, so that the page can say how current it is.
