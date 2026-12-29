# Topic: Cloud and Deployment

# Lesson

## TEXT Big picture
This topic covers where software runs and how it gets there. Companies used to buy servers, wait weeks for delivery and install programs by hand. Today a cloud provider supplies computers, databases and networks within minutes, and an automated pipeline brings each change to them. This makes teams fast. It also moves decisions about cost, failure and dependency into the design, where the architect must handle them.

## TEXT Level 1: Basics
Think of electricity. Early factories had their own steam engine. Later they took power from the grid and paid by use. They no longer needed anybody who repaired engines, but they had to turn off the lights, or the bill grew.

The cloud is the grid for computing. A container is a standard plug that fits everywhere. A pipeline is the assembly line that delivers each new version.

Our example is a video platform for language courses. Teachers upload videos, the platform converts them, and students watch, mostly in the evening.

## TABLE Key terms
| Term | Meaning | In the video platform |
| Region | A place with several data centres | Frankfurt |
| Availability zone | One or more separate data centres in a region | Three in Frankfurt |
| Managed service | The provider runs it for you | The database |
| Container image | A program packed with all it needs | The course API, version 214 |
| Orchestrator | Software that runs and repairs containers | Kubernetes |
| Pipeline | Automatic steps from code to operation | Build, test, release |
| Infrastructure as code | Servers and networks described in files | A Terraform folder |

## STEPS Level 2: Working knowledge
How a change reaches the students:
1. A developer merges a change.
2. The pipeline builds one image and tests it.
3. The same image is started in a test environment.
4. It goes to production for a few students first.
5. If the measurements are good, it goes to all; if not, the old version returns.
6. The platform starts more copies in the evening and removes them at night.

## DIAGRAM From code to students
Code change -> Pipeline : starts
Pipeline -> Image registry : stores image
Image registry -> Test environment : same image
Image registry -> Production : same image
Infrastructure files -> Production : describe
Production -> Students : serves
Production -> Measurements : reports
Measurements -> Pipeline : go on or back

## TEXT Level 3: Advanced
In the cloud, single computers disappear at any time: through failure, updates or automatic scaling. So programs must not keep anything important on the local disk or in memory only. State belongs in databases and object storage. A program that can be stopped and started anywhere is called stateless.

Failures come in sizes: one container, one computer, one zone, one region. Decide for each size what should happen. Two copies in the same zone do not help when the zone has no power.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Which service do we rent, and what remains our job? | Cloud service models |
| How do many programs run reliably on many computers? | Containers and Kubernetes |
| How do we release often without breaking things? | Delivery and release strategies |

## TEXT Level 4: Architect
The cloud makes almost everything possible and charges for all of it. So cost is a quality of the design, like speed. Data transfer, idle capacity and logs often cost more than expected. Show each team what its system costs.

The number of technologies counts too. Each service from the catalog needs knowledge, access rights and monitoring. A small set that everybody masters is better than the best tool for each task.

## TEXT A design decision
The platform converts videos after the upload, which needs much computing for a few minutes. Option one: large servers that run all day. Option two: containers that start when a video waits and stop afterwards. Option three: a managed service for conversion.

The team first takes option three. There are few videos per day, and the price per minute is lower than the work of running a system of their own. The interface to it is kept small, so that it can be exchanged. With thousands of videos a day, the calculation changes, and option two, on cheap computers that may be interrupted, becomes better.

## LIST Common mistakes
- Moving old servers to the cloud unchanged and expecting savings. Costs often rise. Use what the cloud does better, or stay.
- Changes made by hand in the console. Nobody knows the real state. Describe everything in files.
- All copies in one zone. One failure stops everything. Spread them.
- Nobody looks at the bill. A forgotten test system runs for a year. Set budgets with alarms.

## LIST Remember
- Rent what is not your advantage.
- Keep programs stateless and state in services.
- Build once, and run the same image everywhere.
- Describe infrastructure in files.
- Plan for the loss of a zone.
- Cost is part of the design.

# Subtopic: Cloud service models

# Lesson

## TEXT Big picture
Cloud service models describe how much of the work a provider takes over. At one end you rent a bare virtual computer and do everything else yourself. At the other end you use a finished application. In between lie managed databases, container platforms and functions. Before the cloud, every company did all of this work, from the power cable to the security update. Now it can choose for each part what it wants to do itself, and pays with money, control or dependency.

## TEXT Level 1: Basics
You want pizza. You can bake everything at home. You can buy a ready dough and only bake it. You can have it delivered. Or you go to a restaurant and do nothing yourself. With each step you do less and decide less.

Renting a computer is the ready dough. A managed platform is the delivery. A finished application is the restaurant.

Our example is a video platform for language courses.

## TABLE Key terms
| Term | Meaning | Small example |
| IaaS | Infrastructure as a service: virtual computers, networks | Amazon EC2 |
| PaaS | Platform as a service: you bring the code | Google App Engine |
| SaaS | Software as a service: a finished application | Email, accounting |
| Serverless | No servers to manage, payment by use | AWS Lambda |
| Object storage | Files stored under a name, almost without limit | Videos in Amazon S3 |
| Shared responsibility | Provider and customer each secure their part | You set the access rules |
| Vendor lock-in | Changing the provider is expensive | Code full of its special services |

## CODE First example
The smallest serverless function: it runs when a teacher has uploaded a video. There is no server to install and no loop that waits. The provider starts the function for each event and charges for the running time. The key is decoded, because it arrives in web address form.
```python
from urllib.parse import unquote_plus


def handler(event, context):
    for record in event["Records"]:
        bucket = record["s3"]["bucket"]["name"]
        key = unquote_plus(record["s3"]["object"]["key"])
        print(f"New video: {bucket}/{key}")
```

## STEPS Level 2: Working knowledge
How to choose for one part of a system:
1. Ask whether a finished application solves the task. For accounting, the answer is nearly always yes.
2. If you must write code, ask whether a managed platform can run it.
3. For databases, queues and storage, take a managed service unless there is a strong reason against it.
4. Take virtual computers only for what does not fit elsewhere, such as old software or special hardware.
5. Compare the full cost: price, working hours, night duty, risk.
6. Write down what would make you change the choice.

Whatever you choose, your data, the access rights and the settings stay your responsibility. Many data leaks in the cloud come from wrong settings on the customer's side.

## DIAGRAM Who does which work
Your team -> Data and access rights : always yours
Your team -> Application code : except SaaS
Application code -> Runtime and patches : runs on
Runtime and patches -> Virtual computers : run on
Virtual computers -> Hardware and buildings : run on
Provider -> Hardware and buildings : always theirs
Provider -> Virtual computers : from PaaS on
Provider -> Runtime and patches : from PaaS on

## TEXT Level 3: Advanced
Functions have their own rules. If none is running, the provider must start one first. This cold start takes from a fraction of a second to several seconds, depending on language and size. Running time is limited, for example to 15 minutes on AWS Lambda. And because functions multiply quickly, a rush can open thousands of database connections and stop the database. A connection proxy or an upper limit helps.

Payment by use is cheap when there is little or uneven load, and expensive when there is constant high load. A computer that is busy day and night is cheaper as a rented server. Calculate with your own numbers; the crossing point depends on memory and running time.

Data has weight. Bringing data into a cloud is usually free, and taking it out costs money. For a video platform this can be the largest item on the bill. A content delivery network, which keeps copies near the viewers, lowers both cost and delay.

Managed does not mean without care. The provider makes the backups, but you must try the restore. The provider applies updates, but in a time window that you choose, and with a short interruption.

## CODE Production example
The upload function as an experienced engineer writes it. An event can arrive twice, so the function writes a mark first, and the second start ends without work. The long conversion is given to a queue and does not run in the function. This is better than the first example, because repetition, long videos and failures are handled.
```python
import json
import os
from urllib.parse import unquote_plus

import boto3
from botocore.exceptions import ClientError

table = boto3.resource("dynamodb").Table(os.environ["VIDEOS_TABLE"])
queue = boto3.client("sqs")


def handler(event, context):
    for record in event["Records"]:
        key = unquote_plus(record["s3"]["object"]["key"])
        version = record["s3"]["object"].get("versionId", "none")
        video = {"id": f"{key}#{version}", "status": "WAITING"}
        try:
            table.put_item(
                Item=video,
                ConditionExpression="attribute_not_exists(id)",
            )
        except ClientError as error:
            code = error.response["Error"]["Code"]
            if code != "ConditionalCheckFailedException":
                raise  # the platform tries again
            stored = table.get_item(Key={"id": video["id"]}, ConsistentRead=True)
            if stored["Item"]["status"] != "WAITING":
                continue  # seen before and already queued
        queue.send_message(
            QueueUrl=os.environ["CONVERT_QUEUE"],
            MessageBody=json.dumps({"id": video["id"], "key": key}),
        )
        table.update_item(
            Key={"id": video["id"]},
            UpdateExpression="SET #s = :queued",
            ExpressionAttributeNames={"#s": "status"},
            ExpressionAttributeValues={":queued": "QUEUED"},
        )
```

## TABLE This or that
| Aspect | Virtual computers | Managed containers | Functions | Finished application |
| You take care of | System, runtime, code | Image and code | Code | Settings and users |
| Scaling | You set it up | Automatic, in seconds to minutes | Automatic, per call | Not your concern |
| Payment | Per hour, also when idle | Per running container | Per call and time | Per user or month |
| Limits | Few | Some | Running time, size | You adapt to it |
| Choose when | Old or special software | Most services | Events, uneven load | It is not your core business |

## TEXT Level 4: Architect
Dependency on a provider is a price and not a sin. Avoiding it completely means using only what all providers have in common and running much yourself, which often costs more than a later move would. Weigh the two: how likely is a change, and what would it cost? For containers and PostgreSQL a move is moderate work. For a system made of fifty connected special functions it is nearly a rewrite. Put the special services behind your own small interfaces where they touch the core.

Several clouds at once are sometimes demanded for safety. In practice this doubles knowledge, networks and access rules, and connected systems fail together anyway if they need each other. Several zones, and for important systems a second region, bring more safety for less money.

Law is a constraint here. Where may the data be, and who may access it? Clarify this before choosing the region and the service.

Organise the cloud before many teams use it: separate accounts for teams and environments, common rules for networks and logs, and a budget per account. Setting this up later is painful.

## DIAGRAM The video platform in the cloud
Teacher -> Object storage : uploads directly
Object storage -> Upload function : event
Upload function -> Queue : job
Queue -> Converter containers : work
Converter containers -> Object storage : finished video
Object storage -> Content network : copies
Content network -> Student : streams
Student -> Course API : logs in
Course API -> Managed database : reads

## TEXT A design decision
The course API gets few calls at night and many in the evening. Option one: functions. Option two: managed containers. Option three: rented virtual computers.

The team chooses managed containers. The API has steady traffic for many hours, so functions would not be cheaper. It uses a relational database, where many short-lived functions would cause trouble with connections. Virtual computers would cost a day a month for updates. Two copies always run, and more start in the evening. If the API were called only a few times an hour, functions would be the better choice, because nothing would run idle.

## LIST Common mistakes
- Comparing only prices per hour. The team then spends its nights with updates. Count the working time too.
- Open storage by accident. Private files are on the internet. Block public access for the whole account.
- A function that calls the next function and waits. You pay for both, and errors get lost. Connect them with a queue or a workflow.
- A layer of your own above all providers. It is expensive and supports only the smallest common part. Isolate only critical places.
- No limits for scaling. An error in a loop produces a huge bill. Set maximums and budget alarms.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | IaaS, PaaS, SaaS? | Who does which work, an example for each |
| Working | When do you use functions? | Events, uneven load, limits, cold start |
| Advanced | Functions and a relational database? | Connections, limit, proxy, queue |
| Architect | How do you handle vendor lock-in? | Likelihood and cost of a move, small interfaces, data |

## LIST Remember
- Choose per part how much work you hand over.
- Data, access and settings are always your job.
- Functions suit events and uneven load.
- Constant load is cheaper on rented capacity.
- Taking data out costs money.
- Lock-in is a price: calculate it.
- Zones first, then regions, several clouds last.

# Questions

## THEORY EASY
What does "shared responsibility" mean in the cloud?
ANSWER: Provider and customer each secure a part. The provider takes care of buildings, hardware and the basic software. The customer always takes care of the data, the access rights and the settings, and for virtual computers also of the operating system and its updates. The higher the service, the more the provider does.
WHY: Many data leaks happen on the customer's side, for example through storage that was opened to the public. "It is in the cloud, so it is secure" is therefore wrong.

## THEORY MEDIUM
What is a cold start, and how can you reduce its effect?
ANSWER: If no instance of a function is ready, the platform must create one: load the code, start the runtime, initialise the program. The first call waits for it. I can reduce it with small packages, little work at the start, and a runtime that starts quickly. Instances can also be kept ready for a fee. If every call has to be fast and there is steady traffic, containers that are always running fit better.
WHY: Whether it matters depends on the use. For a night job, two seconds do not matter; for a payment page they do. Measure how many calls are affected before you spend money.

## MULTIPLE_CHOICE MEDIUM
A service is under constant high load, day and night. Which statement about cost is usually right?
OPTIONS:
( ) Functions are cheapest, because you pay only by use
( ) The cost is the same in all models
( ) A finished application is always the cheapest
(*) Reserved or rented capacity is cheaper, because it is always busy
ANSWER: Payment by use includes a surcharge for being able to drop to zero at any time. If the load never drops, you pay the surcharge without a benefit. Capacity that is reserved for a longer time costs clearly less per hour.
WHY: With uneven or rare load the result is the opposite, because rented computers then stand idle most of the time. The working time for operation belongs in the calculation as well.

## SCENARIO MEDIUM
Management demands "no dependency on a single cloud provider". What do you do with this demand?
ANSWER: I ask what they fear: price increases, an outage, legal reasons or a weak position in negotiations. For each fear there is a fitting measure. Against outages, several zones or a second region help more than a second provider. Against prices, portable basics such as containers and PostgreSQL help, together with an estimate of what a move would cost. I show the price of complete independence: more own operation, double knowledge, fewer useful services. Then we decide for which parts it is worth it, and write it down.
WHY: As an absolute rule, the demand leads to expensive layers that are hardly ever used. As a risk with a likelihood and a cost, it can be decided sensibly.

## SCENARIO HARD
After a campaign, 5,000 functions run at the same time, and the relational database refuses new connections. What happened, and what do you change?
ANSWER: Each instance of the function opens its own connection, and the database allows only a few hundred. At once, I limit how many instances may run at the same time, so that the database recovers. After that, I put a connection proxy in between that shares few connections among many functions. Whatever does not need an immediate answer goes to a queue, which is emptied at a speed the database can bear. For the rest I check caching. A load test then shows the new limit.
WHY: A larger database moves the limit only a little and costs permanently. The real problem is that one part scales without a limit and its dependency does not.

## THEORY HARD
What are availability zones and regions, and what does using several of each protect you from?
ANSWER: A zone consists of one or more data centres with their own power and network. Several zones form a region and are close enough that data can be copied between them synchronously. Several zones protect against the failure of a data centre and should be standard for important systems. Several regions protect against a large disaster or a regional fault of the provider, and also bring systems closer to distant users. But copies between them lag, and the operation becomes much more difficult.
WHY: A second region that is never used does not work when it is needed. Often it is enough to keep backups and the infrastructure files there and to practise the restart.

## SCENARIO HARD
The monthly cloud bill has doubled in half a year, while the number of users has grown by 20 percent. How do you proceed?
ANSWER: I look for the largest items first, divided by service, team and environment; if the assignment is missing, I introduce labels. Common causes are forgotten test systems, databases that are too large, logs that are kept for ever, old backups and data transfer between zones or to the internet. I remove the obvious waste, then adapt sizes to the measured load, and only then buy long-term discounts. For the future, each team sees its cost, there are budget alarms, and cost per active user is followed as a figure.
WHY: Buying discounts first fixes the waste for one to three years. A figure per user shows whether growth or carelessness drives the bill.

## CODING MEDIUM
Describe a private storage for uploads in Terraform for AWS: no public access, versions kept, and unfinished uploads removed after 7 days.
ANSWER: The storage and its settings are separate resources. The public access block closes all ways of opening it by accident. Versions protect against overwriting, and a lifecycle rule removes the remains of interrupted uploads, which otherwise cost money without being seen.
WHY: As a file, the setting can be reviewed and repeated. New buckets on AWS block public access by default, but writing it down shows the intention and discovers later changes.
EXAMPLE:
```hcl
resource "aws_s3_bucket" "uploads" {
  bucket = "course-uploads-example"
}

resource "aws_s3_bucket_public_access_block" "uploads" {
  bucket                  = aws_s3_bucket.uploads.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_versioning" "uploads" {
  bucket = aws_s3_bucket.uploads.id
  versioning_configuration {
    status = "Enabled"
  }
}

resource "aws_s3_bucket_lifecycle_configuration" "uploads" {
  bucket = aws_s3_bucket.uploads.id
  rule {
    id     = "remove-unfinished-uploads"
    status = "Enabled"
    filter {}
    abort_incomplete_multipart_upload {
      days_after_initiation = 7
    }
  }
}
```

# Subtopic: Containers and Kubernetes

# Lesson

## TEXT Big picture
A container packs a program with everything it needs, so that it runs in the same way on every computer. Before, a program worked on the developer's laptop and failed on the server, because a library had another version. With many containers on many computers, a new question appears: who starts them, distributes them and replaces them after a failure? Kubernetes does this. You describe the wanted state, and it works all the time to reach it.

## TEXT Level 1: Basics
Before the shipping container, every ship was loaded with sacks and barrels by hand. The standard box changed that: a crane does not need to know what is inside. Software containers are such boxes.

Kubernetes is the harbour master. You say: "three of these boxes must always be running". If one falls into the water, the harbour master puts up another without asking you.

Our example is the course API of a video platform.

## TABLE Key terms
| Term | Meaning | Small example |
| Image | The unchangeable package | course-api:214 |
| Container | A running image | One copy of the API |
| Pod | The smallest unit in Kubernetes, one or more containers | API with its helper |
| Deployment | Keeps a number of equal pods running | 3 copies of the API |
| Service | A fixed address for changing pods | course-api inside the cluster |
| Node | A computer in the cluster | One virtual machine |
| Request and limit | Reserved and maximum resources | 250m CPU, 512 MiB |

## CODE First example
An image for a Java program. Each line creates a layer that is reused if nothing has changed. The line with USER matters: without it, the program runs as the administrator inside the container.
```dockerfile
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/course-api.jar app.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

## STEPS Level 2: Working knowledge
What happens when you release version 214:
1. You change the image in the description of the Deployment and send it to the cluster.
2. The API server stores the wanted state.
3. A controller compares it with the real state and creates new pods.
4. The scheduler picks a node with enough free resources for each.
5. The kubelet on this node fetches the image and starts the container.
6. The readiness check says when the pod may receive traffic.
7. Only then is an old pod stopped. This goes on until all are replaced.

The comparison between wanted and real state never stops. So a crashed pod is replaced without a person doing anything.

## DIAGRAM From description to running pod
Description file -> API server : wanted state
API server -> Controller : three pods, please
Controller -> Scheduler : new pod
Scheduler -> Node : picks one
Node -> Pod : kubelet starts it
Pod -> Service : ready for traffic
User request -> Service : is passed on

## TEXT Level 3: Advanced
Containers are not small virtual computers. They share the kernel of the node and are separated by functions of Linux: namespaces limit what a process sees, control groups what it uses. The separation is weaker than between virtual machines. For foreign code you need an additional barrier.

Resources decide about stability. The request is used to distribute the pods, the limit is enforced while they run. If a container exceeds its memory limit, it is killed at once (OOMKilled). If it exceeds the CPU limit, it is slowed down, and response times rise without a visible reason. So always set memory requests and limits, and set CPU limits with care.

Stopping is where requests get lost. Kubernetes sends the signal SIGTERM, waits 30 seconds by default, and then kills the program. At the same time, the pod is removed from the list of the service, but this needs a moment to reach all nodes. A program that ends at once on SIGTERM therefore refuses the last requests. Wait a few seconds, then finish the running requests and stop.

The three checks have different tasks. Startup: has it started? Readiness: may it receive traffic? Liveness: must it be restarted? A liveness check that includes the database restarts all copies when the database has a short problem.

## CODE Production example
The course API as an experienced engineer describes it. It is better than a simple start of the image, because the copies are spread over the zones, no request is lost during a release, and the program runs without special rights.
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: course-api
spec:
  replicas: 3
  selector:
    matchLabels: { app: course-api }
  strategy:
    rollingUpdate: { maxUnavailable: 0, maxSurge: 1 }
  template:
    metadata:
      labels: { app: course-api }
    spec:
      terminationGracePeriodSeconds: 45
      topologySpreadConstraints:
        - maxSkew: 1
          topologyKey: topology.kubernetes.io/zone
          whenUnsatisfiable: ScheduleAnyway
          labelSelector:
            matchLabels: { app: course-api }
      containers:
        - name: api
          image: registry.example/course-api:214
          ports: [{ containerPort: 8080 }]
          resources:
            requests: { cpu: 250m, memory: 512Mi }
            limits: { memory: 512Mi }
          startupProbe:
            httpGet: { path: /health/live, port: 8080 }
            failureThreshold: 30
            periodSeconds: 2
          readinessProbe:
            httpGet: { path: /health/ready, port: 8080 }
          livenessProbe:
            httpGet: { path: /health/live, port: 8080 }
          lifecycle:
            preStop:
              exec: { command: ["sleep", "10"] }
          securityContext:
            runAsNonRoot: true
            allowPrivilegeEscalation: false
            readOnlyRootFilesystem: true
          volumeMounts: [{ name: tmp, mountPath: /tmp }]
      volumes: [{ name: tmp, emptyDir: {} }]
```

## TABLE This or that
| Aspect | Kubernetes | Managed container service | Virtual computers |
| Strength | Standard, extendable, everywhere | Little operation | Simple to understand |
| Effort | High, needs a platform team | Low | Medium, updates by hand |
| Freedom | Very large | Limited by the provider | Large |
| Example | Own or managed cluster | AWS Fargate, Google Cloud Run | EC2 with an image |
| Choose when | Many services and teams | Few services, small team | Old or special software |

## TEXT Level 4: Architect
Kubernetes is a platform for building platforms. It solves problems that a company with five services does not have, and brings new ones: several updates a year, network rules, certificates, extensions with versions of their own. A managed cluster takes over a part of it, not all. As a rough guide, if nobody can be responsible for it as a main task, choose a simpler service.

With many teams, do not give them raw Kubernetes. Most developers want to say "this image, this address, this size". A platform team offers a template or a small interface for that, and hides the hundred settings. This lowers errors and makes later changes possible.

Dividing the clusters is a question of blast radius. One large cluster uses the computers well, but one faulty update hits everybody. Separate at least production from testing. Within a cluster, namespaces, quotas and network rules separate the teams, but not as strongly as separate clusters do.

Databases can run in Kubernetes with good operators. But ask who restores them at night. A managed database is the calmer choice for most companies.

## DIAGRAM A platform for many teams
Course team -> Template : image, size, address
Video team -> Template : image, size, address
Platform team -> Template : maintains
Template -> Git repository : full description
Git repository -> Production cluster : pulled by agent
Production cluster -> Managed database : uses
Production cluster -> Object storage : uses
Platform team -> Production cluster : updates

## TEXT A design decision
The video platform has six services and nine developers. Option one: a managed Kubernetes cluster. Option two: the provider's simple container service. Option three: virtual computers with scripts.

They choose option two. The services are ordinary web programs and queue workers, and nobody wants to look after a cluster. Because the images are standard, the later move to Kubernetes stays open. Option three would save money at first and cost time for updates each month. With thirty services, special network needs or a customer who wants to run the software in their own data centre, Kubernetes would be right.

## LIST Common mistakes
- The tag "latest" in production. Nobody knows what is running. Use a unique version or the digest.
- No memory limits. One pod with a leak pushes others off the node. Set requests and limits.
- Files on the container's disk. They are gone after a restart. Use a volume or object storage.
- Secrets in the image or in plain files in Git. Everyone with access reads them. Use a secret store.
- One copy only, "because Kubernetes restarts it". During each node update the service is away. Run at least two.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Container or virtual machine? | Shared kernel, size, start time, separation |
| Working | What happens during a rolling update? | New pods, readiness, one after the other, way back |
| Advanced | Requests are lost during releases. Why? | SIGTERM, delay in the network, pause, readiness |
| Architect | Does this company need Kubernetes? | Number of services and teams, operation, alternatives |

## LIST Remember
- An image is built once and never changed.
- Kubernetes compares wanted and real state all the time.
- Requests distribute, limits protect.
- Too much memory kills, too much CPU slows down.
- Readiness directs traffic, liveness restarts.
- Stopping cleanly must be programmed.
- Use Kubernetes only if somebody looks after it.

# Questions

## THEORY EASY
What is the difference between a container and a virtual machine?
ANSWER: A virtual machine has its own operating system with its own kernel on simulated hardware. A container shares the kernel of the host and packs only the program and its libraries. Containers are therefore smaller, start within a second or so, and more of them fit on a computer. Virtual machines are separated more strongly, which matters for foreign or untrusted code.
WHY: The two are often combined: the nodes of a cluster are usually virtual machines on which containers run.

## THEORY MEDIUM
What do requests and limits mean in Kubernetes, and what happens when a container exceeds its limit?
ANSWER: The request is the amount reserved for the container; the scheduler uses it to choose a node. The limit is the maximum while running. If the container uses more memory than its limit, it is killed and restarted (OOMKilled). If it wants more CPU than its limit, it is slowed down but not killed.
WHY: Without a request, too many pods land on one node. For Java, the heap must be smaller than the limit, because threads, classes and buffers need memory too; setting it as a percentage, such as `-XX:MaxRAMPercentage=75`, is common.

## MULTIPLE_CHOICE MEDIUM
A pod runs, but its readiness check fails. What does Kubernetes do?
OPTIONS:
(*) It sends no traffic from the Service to this pod
( ) It restarts the container
( ) It moves the pod to another node
( ) It deletes the Deployment
ANSWER: Readiness decides only whether the pod is in the list of the Service. The pod keeps running and gets traffic again as soon as the check succeeds. A restart is caused by a failing liveness check.
WHY: That is why a check of a slow dependency belongs in readiness at most, never in liveness. And if all pods are not ready, the Service has no target left.

## SCENARIO MEDIUM
With every release, some users get error 502 for a few seconds, although you use a rolling update. What do you check?
ANSWER: Two moments lose requests. When starting: does the readiness check say "ready" only when the program can really serve, and does it exist at all? When stopping: Kubernetes sends SIGTERM and removes the pod from the Service at the same time, and for a moment requests still arrive. So I add a short pause before stopping, let the program finish running requests, and choose a waiting period longer than the longest request. I also set `maxUnavailable` to 0. Then I test a release under load.
WHY: Keep-alive connections of a load balancer are another cause: the program must close them in an orderly way.

## SCENARIO HARD
A cluster has 40 nodes, but on average only 15 percent of the CPU is used. Still, new pods sometimes find no place. How is this possible, and what do you do?
ANSWER: The scheduler counts requests and not real use. The teams have requested far more than they need, so the nodes are full on paper. I compare requests with the measured use over several weeks and lower them step by step, with a reserve for peaks. Each team gets a view of its reserved and used resources, and new services get sensible starting values. Then automatic scaling of the nodes can remove what is not needed. For memory I am more careful than for CPU, because running short kills the pod.
WHY: Adding more nodes would treat the symptom and raise the bill. Lowering everything at once risks failures at the evening peak.

## THEORY HARD
How does the Horizontal Pod Autoscaler work, and when is CPU usage the wrong signal?
ANSWER: It compares a measured value with a target and calculates the number of pods: wanted = current × measured ÷ target, rounded up. With 4 pods at 90 percent CPU and a target of 60, it wants 6. CPU is the wrong signal when the program mostly waits, for example for a database or an external API: it is overloaded while the CPU is idle. Then the number of parallel requests, or the length of a queue, fits better.
WHY: Scaling does not help if the bottleneck lies behind it; more pods then put even more pressure on the database. New pods also need time to start, so a reserve or a schedule is needed for sudden peaks.

## CODE_OUTPUT HARD
A Deployment has this setting, and all 4 pods are running. During the update, how many pods exist at most, and how many are ready at least?

```yaml
spec:
  replicas: 4
  strategy:
    type: RollingUpdate
    rollingUpdate:
      maxSurge: 25%
      maxUnavailable: 25%
```
ANSWER: At most 5 pods exist (not counting pods that are still stopping), and at least 3 are ready. 25 percent of 4 is 1: one additional pod may be created, and one may be missing.
WHY: With numbers that do not divide evenly, `maxSurge` is rounded up and `maxUnavailable` is rounded down. With `maxUnavailable: 0`, 4 pods would always stay ready, and the update would need room for an additional one.

## SCENARIO HARD
A company with 12 developers runs a Kubernetes cluster of its own. The only person who understood it has resigned. What do you recommend?
ANSWER: First I secure the operation: accesses, backups, certificates that will expire, the present version, and a handover with recorded steps while the person is still there. Then I ask what the company really uses. If it is ordinary web services, I recommend a move to a simpler managed container service, or at least to a managed cluster. The images remain the same, so it can be done service by service. If there is a strong reason for Kubernetes, there must be at least two people who are responsible for it, or a contract with a partner.
WHY: Hiring a replacement alone repeats the risk. The knowledge of a single person is a single point of failure like a single server.

# Subtopic: Delivery and release strategies

# Lesson

## TEXT Big picture
Continuous delivery means that every change can go to production safely at any time. Releases used to be large events: weeks of testing, a night at the weekend, and many changes at once, so that nobody knew which one caused the error. The opposite works better. Small changes, checked automatically and given to a few users first, make errors small and easy to find. Release strategies are the ways of giving a new version to the users step by step.

## TEXT Level 1: Basics
A cook who changes a recipe does not put the whole pot on the tables at once. First a spoon is tasted, then one table gets a plate, and only then the whole room.

A pipeline tastes: it builds and tests every change. A release strategy serves table by table.

Two words are often mixed up. Deploying means that the new version runs on the servers. Releasing means that users get to see it. The two can happen at different times.

Our example is a video platform for language courses.

## TABLE Key terms
| Term | Meaning | Small example |
| Continuous integration | Merging and testing small changes daily | Tests on every pull request |
| Artifact | The result of the build, never changed again | Image course-api:214 |
| Rolling update | Replacing copies one after another | Pod by pod |
| Blue-green | Two complete environments and one switch | Green gets the traffic |
| Canary | A small part of the users first | 5% on the new version |
| Feature flag | A switch in the program | New player for test users |
| Rollback | Back to the last good version | From 214 to 213 |

## CODE First example
A simple pipeline with GitHub Actions. Every change is tested. The first important line is "pull_request": errors are found before the merge. The second is the last one: it runs all tests of the project.
```yaml
name: check
on: [pull_request]
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
          cache: maven
      - run: mvn --batch-mode verify
```

## STEPS Level 2: Working knowledge
The way of a change to the students:
1. The change is small and is merged within a day or two.
2. The pipeline builds one artifact and runs fast tests first, slow ones later.
3. The same artifact goes to a test environment. Only the settings differ between environments.
4. It goes to production as a canary: 5 percent of the students get it.
5. The pipeline compares errors and response times of the old and the new version for a while.
6. If all is well, the share grows to 25, 50 and 100 percent. If not, traffic goes back to the old version automatically.
7. A risky function stays behind a feature flag and is switched on separately.

## DIAGRAM A canary release
Pipeline -> Version 214 : starts beside 213
Load balancer -> Version 213 : 95% of students
Load balancer -> Version 214 : 5% of students
Version 213 -> Comparison : errors, times
Version 214 -> Comparison : errors, times
Comparison -> Load balancer : raise or stop

## TEXT Level 3: Advanced
During each of these strategies, two versions run at the same time. So both must understand the same database, the same messages and the same API. A changed column in one step breaks the old version. Divide it: first add, then use, and remove much later. Without this discipline, a rollback is not possible either, since the old version no longer understands the data.

A canary needs enough traffic to say something. If 5 percent means twenty requests per hour, a doubled error rate is chance. Then a longer time or a chosen group of testers is better. Compare the canary with a fresh copy of the old version, not with the copies that have been running for days, because caches and memory differ.

Look at more than errors. A version can answer everything with status 200 and still sell nothing. Include one or two figures of the business, such as started videos per minute.

Feature flags have a cost. Every flag doubles the number of possible states. Give each an owner and an end date, and delete it when the function is on for everybody.

The pipeline itself is a target. It has the rights for production and runs foreign code from libraries. Give it short-lived access, fix the versions of foreign steps, and sign the artifacts.

## CODE Production example
The release job of an experienced team. It is better than the first one, because it gets access to the cloud without a stored password, uses exactly the artifact that was tested, lets only one release run at a time, and goes back by itself when a check fails. To keep it readable, the foreign step has a version tag here; in a real pipeline, fix it to a commit.
```yaml
name: release
on:
  push:
    branches: [main]
permissions:
  contents: read
  id-token: write          # short-lived login, no stored key
concurrency:
  group: production        # one release at a time
  cancel-in-progress: false
jobs:
  build:
    runs-on: ubuntu-latest
    outputs:
      image: ${{ steps.build.outputs.image }}
    steps:
      - uses: actions/checkout@v4
      - id: build
        run: ./ci/build-test-and-push.sh   # writes image=...@sha256:...
  release:
    needs: build
    runs-on: ubuntu-latest
    environment: production
    env:
      IMAGE: ${{ needs.build.outputs.image }}
    steps:
      - uses: actions/checkout@v4
      - run: ./ci/login-to-cloud.sh
      - run: ./ci/canary.sh start "$IMAGE" --percent 5
      - run: ./ci/compare-versions.sh --minutes 15
      - run: ./ci/canary.sh finish "$IMAGE"
      - if: failure()
        run: ./ci/canary.sh abort
```

## TABLE This or that
| Aspect | Rolling update | Blue-green | Canary | Feature flag |
| Users who see an error | More with each step | All after the switch | Few | Chosen group |
| Way back | Minutes | Seconds | Seconds | At once |
| Additional resources | Few | Double for a while | Few | None |
| Needs | Good readiness checks | Two environments | Good measurements | Discipline in the code |
| Choose when | Normal changes | The switch must be sharp | Much traffic, high risk | Release by the business |

## TEXT Level 4: Architect
How well a company can deliver depends on the architecture. If a team can test and release its part alone, it can do so daily. If ten parts must fit together exactly, there will be a release calendar, whatever tool is used. So "can this be released alone?" is a good test for every boundary.

Measure delivery by its result. The DORA research uses five figures: how often you deploy, how long a change needs to reach production, what share of changes fails, how quickly you recover from a failed one, and what share of deployments is unplanned repair. Over the years this research has found that speed and stability usually go together, since both come from small changes. Use the figures to improve a team, not to compare teams; otherwise they will be polished.

Not all software can be delivered like this. An app in a store cannot be recalled in seconds, and a medical device needs an approval. There, flags, small first groups and long support for old versions become more important.

Approvals by a distant committee mostly delay. A review by a colleague, automatic checks and a complete record give an auditor better evidence. Agree on this with the auditors early.

## DIAGRAM Safe delivery for several teams
Course team -> Shared pipeline : own releases
Video team -> Shared pipeline : own releases
Shared pipeline -> Automatic checks : tests, security
Automatic checks -> Artifact store : signed image
Artifact store -> Canary : small share
Canary -> All students : good figures
Shared pipeline -> Release record : who, what, when
Auditor -> Release record : reads

## TEXT A design decision
The new video player is to replace the old one. It behaves differently on old phones. Option one: blue-green with a switch for all. Option two: a canary with 5 percent. Option three: a feature flag, first for employees, then by country.

The team combines two and three. The program goes out as a normal canary with the flag switched off. Then the flag is switched on for employees, for one small country and finally for all, while started and broken videos are compared. Blue-green would go back quickly, but all students would see the error first. For a change without visible effect, such as a new library version, the canary alone would be enough.

## LIST Common mistakes
- Building anew for each environment. What was tested is not what runs. Build once and move the same artifact.
- Database change and program in one step. The way back is blocked. Expand first, remove later.
- Tests that fail by chance. People press "again" and ignore real errors. Repair or remove them.
- Rollback that nobody has tried. It fails in an emergency. Practise it in normal operation.
- Flags that are never removed. Nobody knows which combinations work. Give them an end date.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Continuous delivery or deployment? | Can go live at any time, or goes live automatically |
| Working | Blue-green or canary? | Switch for all, share of users, cost, way back |
| Advanced | How do you deploy with a schema change? | Compatible steps, two versions, late removal |
| Architect | Move from monthly to daily releases | Small changes, tests, boundaries, flags, measures |

## LIST Remember
- Deploying and releasing are two things.
- Small changes make small errors.
- Build once and use the same artifact everywhere.
- Two versions always run together for a while.
- Compare the new version with the old one, also in business figures.
- Practise the way back.
- Whoever can release alone releases often.

# Questions

## THEORY EASY
What is the difference between continuous integration, continuous delivery and continuous deployment?
ANSWER: Continuous integration: all developers merge small changes often, and each is built and tested automatically. Continuous delivery: each change that passes could go to production at any time; a person decides when. Continuous deployment: it goes to production automatically, without this decision. Each step needs the one before.
WHY: Many teams have a build server and call it continuous integration, although branches live for weeks. The tool is not the point; the daily merging is.

## THEORY EASY
What is the difference between deploying and releasing?
ANSWER: Deploying brings the new version onto the servers. Releasing makes a function visible to users. With a feature flag, the code can be deployed today and released next week, first to a small group. This separates the technical risk from the decision of the business.
WHY: If both are the same, marketing dates force deployments at bad times, and an error in the function forces a rollback of everything else that was in the version.

## MULTIPLE_CHOICE MEDIUM
Which strategy limits the number of users who see an error, but needs good measurements and enough traffic?
OPTIONS:
( ) Blue-green
( ) Replacing everything during the night
( ) Restarting all servers at the same time
(*) Canary
ANSWER: A canary gives the new version to a small share of the traffic and compares its figures with the old version. Without enough traffic or without good figures, the comparison says nothing.
WHY: Blue-green can go back quickly, but after the switch all users are on the new version. The other two hit everybody.

## THEORY MEDIUM
Why should the same artifact go through all environments, and what may differ?
ANSWER: Only then is what was tested exactly what runs in production. A new build may contain another library version or another compiler and thus an untested error. Only the settings may differ, such as addresses, sizes and secrets, and these come from outside when the program starts. The artifact is identified by a digest that cannot be changed.
WHY: Tags such as `latest` or `prod` can be moved to another image, so they do not prove what is running.

## SCENARIO MEDIUM
Your canary with 5 percent of the traffic shows 2 errors in 40 requests, while the old version has 0.5 percent errors. Do you stop the release?
ANSWER: Two errors in 40 requests are 5 percent, but with so few requests chance plays a role. I look at the two errors at once: do they come from the new code? If so, I stop, since the cause is clear and no statistics are needed. If they are known ones, such as an interrupted connection, I keep the share small and wait for more requests. For the future, I define before the release how many requests are needed and which difference stops it automatically.
WHY: Stopping wrongly costs little, going on wrongly may cost much. So in doubt, I decide for stopping.

## SCENARIO HARD
A company releases every three months, with a frozen period of three weeks and many errors afterwards. Management wants "daily releases next quarter". What is your plan?
ANSWER: I begin with the reasons for the present rhythm: manual tests, dependent teams, fear. Then I shorten it step by step: monthly, every two weeks, weekly. Each step shows the next obstacle. First I automate build, deployment and the way back, and tests for the most important processes. Changes become smaller, and unfinished work is hidden behind flags. One suitable team goes ahead and shows that it works. I measure the time from merge to production and the share of failed changes, and explain that the first improvement will be visible next quarter, but not the final goal everywhere.
WHY: Whoever only increases the frequency without automation gets the old pain every day. Whoever builds everything first for a year loses the support of the management.

## THEORY HARD
Which measures protect a delivery pipeline from attacks?
ANSWER: The pipeline has access to production, so I treat it like production:
- short-lived access through the identity of the pipeline, no stored cloud keys
- changes to the pipeline need a review too, and builds of foreign contributions get no secrets
- foreign steps and libraries are fixed to a digest and updated on purpose
- each artifact is signed, and only signed ones may start in production
- a list of the contained parts (SBOM) shows quickly whether a new security hole concerns us
WHY: Several well-known attacks came in through the build and not through the running system. OWASP lists failures in the software supply chain in third place in its 2025 Top 10.

## CODING HARD
Write a small feature flag check in Java that gives a function to a percentage of users, so that each user always gets the same answer and different flags reach different users.
ANSWER: A hash of flag name and user id is mapped to a number from 0 to 99. If it is smaller than the percentage, the function is on. The same user always gets the same number, and the flag name mixes the users anew for each flag. If the percentage grows, users who have the function keep it.
WHY: With a random number per request, a user would see the function appear and disappear. Without the flag name, always the same users would be the first to test everything. `Math.floorMod` prevents negative results.
EXAMPLE:
```java
final class FeatureFlags {
    private final Map<String, Integer> percentages;

    FeatureFlags(Map<String, Integer> percentages) {
        this.percentages = Map.copyOf(percentages);
    }

    boolean isOn(String flag, String userId) {
        int percentage = percentages.getOrDefault(flag, 0); // unknown: off
        CRC32 hash = new CRC32();
        hash.update((flag + ":" + userId).getBytes(StandardCharsets.UTF_8));
        return Math.floorMod(hash.getValue(), 100) < percentage;
    }
}
```
