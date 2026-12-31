# Topic: Build Tools, Git and DevOps

# Subtopic: Infrastructure as Code (Terraform)

# Lesson

## TEXT Big picture
Somebody clicked together the production environment two years ago. Now a second one is needed, and nobody remembers what was clicked. Infrastructure as code means describing servers, networks, databases and rights in files, which are in Git, reviewed and applied by a tool. Terraform is the most widespread one: you describe the desired state, it compares it with what exists, shows a plan, and carries out the difference. OpenTofu is the free branch of it, with almost the same language. This lesson shows the way from the file to the running resource, why the state file is the most delicate part, and how to read a plan so that nobody deletes a database by mistake.

## TEXT Level 1: Basics
Think of furnishing a flat with a list. The list says: "one table, four chairs, one lamp." A helper goes through the flat, compares, and says: "One chair is missing, and the lamp is the wrong colour. Shall I?" Only after your yes do they start.

The helper keeps a notebook in which they write which of the things in the flat came from the list. Without this notebook, they would buy everything again, or not know which chair belongs to you. This notebook is the state.

## TABLE Key terms
| Term | Meaning | Example |
| Provider | Connection to a service | hashicorp/aws |
| Resource | Something that is managed | aws_s3_bucket |
| State | Which real thing belongs to which line | terraform.tfstate |
| Plan | Difference before carrying out | 2 to add |
| Module | Reusable building block | modules/service |
| Data source | Only reads something existing | aws_vpc |
| Drift | Changed outside of the files | By hand in the console |

## CODE First example
A store for posters: private, with versions, labelled. The settings come from variables that are checked.
```hcl
variable "environment" {
  type = string
  validation {
    condition     = contains(["dev", "test", "prod"], var.environment)
    error_message = "environment must be dev, test or prod."
  }
}

resource "aws_s3_bucket" "media" {
  bucket = "cinema-example-media-${var.environment}"
  tags   = { team = "booking", environment = var.environment }

  lifecycle {
    prevent_destroy = true # a plan that would delete it fails
  }
}

resource "aws_s3_bucket_public_access_block" "media" {
  bucket                  = aws_s3_bucket.media.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_versioning" "media" {
  bucket = aws_s3_bucket.media.id
  versioning_configuration { status = "Enabled" }
}

output "media_bucket" { value = aws_s3_bucket.media.bucket }
```

## STEPS Level 2: Working knowledge
The procedure:
1. terraform init loads providers and connects the state.
2. terraform fmt and validate check form and types.
3. terraform plan -out=plan.bin shows the difference and stores it.
4. A person reads it.
5. terraform apply plan.bin carries out exactly this plan, and nothing else.

Reading the plan:
6. Plus means create, tilde change, minus delete.
7. Minus and plus together mean: delete and create anew. With a database, this is a loss of data. Look for the note "forces replacement".
8. The last line has the numbers. "0 to destroy" is what you want to see most of the time.

State:
9. Shared, never on a single computer: for example in S3 with use_lockfile = true, encrypted and with versions. The former lock through DynamoDB is outdated.
10. It contains secrets in plain text. So restrict access like that to a password.
11. Never edit it by hand. For moving there is moved, for adopting import, for forgetting removed, as blocks in the code.

.terraform.lock.hcl belongs in Git: it fixes the versions of the providers.

## DIAGRAM From the file to the resource
Files in Git -> Plan : desired
State -> Plan : what belongs to us
Cloud -> Plan : what really exists
Plan -> Review : read by a person
Review -> Apply : exactly this plan
Apply -> Cloud : change
Apply -> State : note it

## TEXT Level 3: Advanced
Which address does a resource have in the state? With count, it is a number: subnet[0], subnet[1]. If you remove the first element of the list, all others move up, and Terraform wants to change or delete them. With for_each, the address is a name: subnet["a"]. Removing one does not affect the others. So use for_each for everything that has a name, and count only for "yes or no".

If you rename a resource in the code, Terraform sees an old one that is missing and a new one that is to be created. A moved block says that it is the same.

Divide the state. One for everything means: every plan takes minutes, and an error can hit everything. Usual are separate ones for network, data and each application. Things that must never be deleted do not belong together with things that change every day.

Secrets: values passed in normally end up in the state, even if they are marked as sensitive, as this only hides the output. Since version 1.10 there are ephemeral values, and since 1.11 write-only arguments, which are never stored. Even better: let the service create the password itself, and only pass on its address.

Drift is noticed by a regular plan with -detailed-exitcode: 0 means no difference, 2 means a difference. In the pipeline, the plan is shown in the pull request, and carried out after the merge with a role that nobody uses by hand.

Terraform has been under a licence with restrictions (BUSL) since 2023, OpenTofu under an open one. For users, both are possible, but they are slowly drifting apart.

## CODE Production example
Testing infrastructure without creating anything: the provider is replaced, and only the logic of the files is checked. Call: terraform test.
```hcl
# tests/media.tftest.hcl
mock_provider "aws" {}

run "names_contain_the_environment" {
  command = plan
  variables { environment = "test" }

  assert {
    condition     = aws_s3_bucket.media.bucket == "cinema-example-media-test"
    error_message = "The name must contain the environment."
  }
  assert {
    condition     = aws_s3_bucket_public_access_block.media.block_public_policy
    error_message = "The bucket must never become public."
  }
}

run "unknown_environment_is_refused" {
  command = plan
  variables { environment = "production" }
  expect_failures = [var.environment]
}
```

## TABLE This or that
| Situation | Use | Reason |
| Several providers, large team | Terraform, OpenTofu | Widespread, many modules |
| Only AWS, team likes Java or TypeScript | AWS CDK | Real programming language |
| General programming language, several clouds | Pulumi | Tests, types |
| Configure software on servers | Ansible | Other task |
| Things inside Kubernetes | Helm, Argo CD | Better suited |

## TEXT Level 4: Architect
Offer modules for what every team needs: a service with logs, alarms and rights. A good module has few settings and safe defaults. One with 80 variables is only the provider with different names.

Make the safe way the only way: no write rights in the console for production, checks of the plan by rules (OPA, Checkov), and mandatory review.

Practise the emergency: can you create the environment anew from the files? As long as nobody has tried, the answer is probably no.

## TEXT A design decision
Somebody has quickly opened a port in production by hand. The next plan wants to close it again. Option one: apply without thinking. Option two: enter the change in the files. Option three: ignore the field with ignore_changes.

The team first asks why it was opened. An important customer is connected through it. It chooses option two, with a review and a limited address range. Option three would have hidden the difference for ever. Afterwards, the rights for changes by hand are withdrawn.

## LIST Common mistakes
- Plan not read. Database deleted. Look at "destroy".
- State on a computer. Lost, contradictory. Shared, locked.
- count for lists. Everything shifts. for_each.
- Changes by hand. Drift. Only through files.
- One state for everything. Slow, dangerous. Divide.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the advantage? | Repeatable, reviewed |
| Working | What is the state for? | Assignment, shared, secret |
| Advanced | count or for_each? | Number or name as the address |
| Architect | How do you divide it? | By life and risk |

## LIST Remember
- Describe, plan, read, apply.
- "forces replacement" is an alarm.
- The state is secret and shared.
- Names instead of numbers.
- Nothing by hand.

# Questions

## CODE_OUTPUT HARD
Three subnets are created with `count` or with `for_each`. Then "a" is removed. How many addresses in the state change or disappear?
```java
import java.util.*;

public class Main {
    static Map<String, String> state(List<String> names, boolean byIndex) {
        Map<String, String> state = new TreeMap<>();
        for (int i = 0; i < names.size(); i++) state.put(byIndex ? "" + i : names.get(i), names.get(i));
        return state;
    }

    static long touched(Map<String, String> before, Map<String, String> after) {
        return before.entrySet().stream().filter(e -> !e.getValue().equals(after.get(e.getKey()))).count();
    }

    public static void main(String[] args) {
        List<String> before = List.of("a", "b", "c"), after = List.of("b", "c");
        System.out.println(touched(state(before, true), state(after, true)));    // count
        System.out.println(touched(state(before, false), state(after, false)));  // for_each
    }
}
```
ANSWER: `3` for `count` and `1` for `for_each`. With numbers, [0] changes from a to b, [1] from b to c, and [2] disappears. With names, only "a" is affected.
WHY: Whether a change is possible or the subnet has to be deleted and created anew depends on the field. For a subnet, a different address range forces a replacement, and everything in it would be interrupted. When changing from `count` to `for_each`, use `moved` blocks (`from = aws_subnet.x[0]`, `to = aws_subnet.x["a"]`), so that nothing is created anew.

## MULTIPLE_CHOICE MEDIUM
You rename `resource "aws_db_instance" "db"` to `"booking"` in the code, without any further change. What does the plan show, and what is the right way?
OPTIONS:
( ) No change, as the database is the same
(*) 1 to add, 1 to destroy; a `moved` block from the old to the new address prevents this
( ) An error, since resources cannot be renamed
( ) 1 to change; it can be applied without danger
ANSWER: For Terraform, the address in the code is the identity. The old one is missing, so it is to be deleted. The new one is unknown, so it is to be created.
WHY: `moved { from = aws_db_instance.db  to = aws_db_instance.booking }` belongs to the code, is reviewed, and works for all environments. The command `terraform state mv` does the same for a single state, but by hand and without a review. For databases, `prevent_destroy` and the deletion protection of the service itself are an additional safety net.

## SCENARIO HARD
The plan for a small change (a new label) shows: `aws_db_instance.booking must be replaced`, "1 to add, 0 to change, 1 to destroy". Your colleague wants to apply it, "as it is only a label". What do you do?
ANSWER: Stop. This would delete the production database and create an empty one.
- Search for the cause in the plan: the line with `# forces replacement` names the field. It is not the label, but something else that has changed at the same time.
- Typical causes: a changed name or subnet, a different version of the provider with a new default, a value changed by hand (drift), encryption switched on later.
- Compare with the last state: `git log` for the files, `.terraform.lock.hcl` for the provider, and in the console, who changed something by hand.
- Solve: correct the value in the code, so that it matches reality. If the change is really wanted, there is a planned way: snapshot, restore, switch over, with a maintenance window.
- Check afterwards: the plan must say "0 to destroy".
- Secure for the future: `prevent_destroy`, `deletion_protection = true` in the database, a rule in the pipeline that a plan with deletions of data resources needs a second approval.
- Is there a tested backup? If not, this is the next task.
WHY: The plan exists precisely for this moment. The most expensive accidents with Terraform do not come from the tool, but from an unread plan.

# Subtopic: Helm charts

# Lesson

## TEXT Big picture
Twelve services, each with eight Kubernetes files, for three environments: almost 300 files that hardly differ. Helm turns this into one template with settings. A chart is a package of such templates. When it is installed, Helm fills in the values, sends the result to the cluster, and remembers every version, so that you can go back. Many finished products are also distributed as charts. The price is a template language in which YAML is assembled as text, with all the traps of indentation and quotation marks. This lesson shows how a chart is structured, what changed with Helm 4, which mistakes occur most frequently, and how to find them before the cluster does.

## TEXT Level 1: Basics
Think of a form letter: "Dear ..., your appointment is on ... at ...". The text is written once. For every recipient there is a small list with name, day and time. Whoever corrects a mistake in the text corrects it for everybody.

The office also keeps a copy of every letter sent. If one was wrong, you can see what it said the previous time and send exactly that again. Helm does both: it fills in the letter and keeps the copies.

## TABLE Key terms
| Term | Meaning | Example |
| Chart | Package of templates | booking-chart |
| Values | Settings | values.yaml |
| Release | Installed instance | booking in prod |
| Revision | Numbered state of it | 14 |
| Helper | Reusable piece | _helpers.tpl |
| OCI registry | Store for charts too | ghcr.io |
| Hook | Task before or after | Migration |

## CODE First example
A template and its settings. Two places need particular care: quotation marks and indentation.
```yaml
# templates/deployment.yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: {{ .Release.Name }}
  labels: {{- include "service.labels" . | nindent 4 }}
spec:
  replicas: {{ .Values.replicas }}
  selector:
    matchLabels:
      app: {{ .Release.Name }}
  template:
    metadata:
      labels:
        app: {{ .Release.Name }}
      annotations:
        # a changed setting changes this line, so the pods are replaced
        checksum/config: {{ include (print $.Template.BasePath "/configmap.yaml") . | sha256sum }}
    spec:
      containers:
        - name: app
          image: "{{ .Values.image.repository }}:{{ required "image.tag is missing" .Values.image.tag }}"
          envFrom:
            - configMapRef: { name: {{ .Release.Name }}-config }
          resources: {{- toYaml .Values.resources | nindent 12 }}
---
# values.yaml: safe defaults, without a tag
# replicas: 2
# image: { repository: registry.cinema.example/booking }
# config: { FEATURE_VOUCHER: "false" }
# resources: { requests: { cpu: 250m, memory: 512Mi }, limits: { memory: 512Mi } }
```

## STEPS Level 2: Working knowledge
Structure of a chart:
1. Chart.yaml: name, version of the chart, appVersion of the application.
2. values.yaml: all settings with defaults and an explanation.
3. templates: the files. _helpers.tpl: common pieces.
4. values.schema.json: which settings are permitted. Typing errors are then reported.

Before installing:
5. helm lint for coarse errors.
6. helm template with the values of the environment: read the result.
7. helm template ... | kubectl apply --dry-run=server -f - lets the cluster check it.

Installing and updating:
8. helm upgrade --install booking ./chart -n shop -f values-prod.yaml --set image.tag=1.4.2 --rollback-on-failure --timeout 5m
9. The first command creates, later ones update. If it fails, Helm goes back by itself.

Looking and going back:
10. helm list, helm status, helm history booking.
11. helm get values and helm get manifest: what was really installed?
12. helm rollback booking 13.

The order of the values: defaults, then the files in the order stated, and finally --set. The last one wins.

## DIAGRAM From the chart to the cluster
values.yaml -> Templates : defaults
values-prod.yaml -> Templates : overrides
Templates -> Manifests : filled in
Manifests -> Cluster : apply
Cluster -> Release history : revision stored
Release history -> Cluster : rollback

## TEXT Level 3: Advanced
Helm 4 has been available since November 2025. New installations use server-side apply: the cluster itself merges the changes, and knows which tool owns which field. If somebody else has changed the same field, a conflict is reported instead of silently overwriting. Existing releases keep the previous method. The option atomic is now called rollback-on-failure. Helm 3 still receives security corrections until February 2027.

Templates are text. Two consequences: a value such as true, 1.10 or 0123 without quotation marks becomes a different type in YAML. For environment variables, therefore always use quote. And blocks need the right indentation: nindent instead of indent, and a minus sign to remove the line break before it.

Values that are maps are merged, lists are replaced completely. If the environment only wants to add one entry to a list, it must repeat all. For this reason, good charts use maps with names.

A changed ConfigMap does not restart any pods. The checksum in the annotation solves this.

CRDs in the folder crds are only installed the first time, and never updated. This often causes confusion when updating operators.

A migration of the database as a hook before the update is common, but delicate: hooks are not taken back in a rollback. So migrations have to be compatible with the old version.

If an update is interrupted, the release stays in the state pending-upgrade, and the next one reports that another operation is in progress. helm rollback to the last good revision solves it.

Secrets do not belong in values files. Use the External Secrets Operator, or SOPS for encrypted files.

## CODE Production example
Permitted settings as a schema: a typing error is noticed when installing, and not at night in production.
```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "type": "object",
  "required": ["image", "replicas"],
  "additionalProperties": false,
  "properties": {
    "global": { "type": "object" },
    "replicas": { "type": "integer", "minimum": 1, "maximum": 20 },
    "image": {
      "type": "object",
      "required": ["repository", "tag"],
      "additionalProperties": false,
      "properties": {
        "repository": { "type": "string" },
        "tag": { "type": "string", "not": { "const": "latest" }, "minLength": 1 }
      }
    },
    "config": {
      "type": "object",
      "additionalProperties": { "type": "string" }
    },
    "resources": { "type": "object" }
  }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Many similar services | One common chart | Change in one place |
| Own YAML, few differences | Kustomize | No template language |
| Foreign product | Its chart, with own values | Maintained by others |
| Change a foreign chart slightly | Post-renderer or Kustomize | No copy to maintain |
| Continuous comparison with Git | Argo CD, Flux | Uses the charts |

## TEXT Level 4: Architect
One common chart for all services is a product with users. It needs versions, a list of changes, and tests with several values files, because an error in it hits everybody. Publish it in the registry, and let services state a fixed version.

Resist the wish to make everything adjustable. Each setting is a promise. If a service needs something entirely different, it gets its own chart.

Decide who is allowed to talk to the cluster. If Argo CD uses the chart, nobody installs with helm upgrade by hand any more, as otherwise two tools fight each other.

## TEXT A design decision
Updates with Helm fail about once a month, and the service then runs in a half-finished state. Option one: check by hand after each update. Option two: rollback-on-failure with a sensible time limit and probes. Option three: no Helm, only kubectl.

Without readiness probes, Helm regards everything as successful as soon as the pods are running. The team chooses option two, and first improves the probes. Failed updates now end by themselves in the previous state, and a message is sent to the team.

## LIST Common mistakes
- Without quote. true becomes a boolean value. quote.
- Secrets in values. Readable in Git and in the release. External.
- tag latest. Rollback useless. Fixed version.
- Lists in values. Cannot be added to. Maps.
- Installed without looking. Errors in the cluster. helm template.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is Helm for? | Templates, versions, going back |
| Working | How do you check a chart? | lint, template, dry run |
| Advanced | What changed in Helm 4? | Server-side apply, names |
| Architect | One chart for all? | Product, versions, limits |

## LIST Remember
- Template plus values gives YAML.
- Read the result before installing.
- quote and nindent.
- Migrations are not rolled back.
- Few settings, good defaults.

# Questions

## CODE_OUTPUT HARD
Values: `config: { DEBUG: true, VERSION: "1.10", RETRIES: 3 }`. What does this template produce, and what does Kubernetes say about it?
```yaml
data:
{{- range $key, $value := .Values.config }}
  {{ $key }}: {{ $value }}
{{- end }}
```
ANSWER: The result is `DEBUG: true`, `RETRIES: 3`, `VERSION: 1.10` (sorted by name). Kubernetes refuses it, because values in a ConfigMap must be texts: "cannot unmarshal bool into Go struct field ConfigMap.data of type string".
WHY: With `{{ $value | quote }}`, it becomes `"true"`, `"3"` and `"1.10"`. The version is particularly treacherous: the quotation marks in the values file are lost when filling in, and `1.10` is read as the number 1.1. In places where numbers are accepted, there would be no error, but simply the wrong value.

## MULTIPLE_CHOICE MEDIUM
You change a value in `values.yaml` that ends up in a ConfigMap, and run `helm upgrade`. The ConfigMap in the cluster is new, but the application still uses the old value. Why?
OPTIONS:
( ) Helm only updates ConfigMaps when the chart version changes
( ) ConfigMaps are unchangeable by default
(*) The description of the pods has not changed, so none is replaced; environment variables are only read at the start
( ) The application must be restarted by `helm rollback`
ANSWER: A Deployment only creates new pods if its pod template changes. A reference to the same ConfigMap name is not a change.
WHY: The usual solution is an annotation in the pod template with the checksum of the ConfigMap. If the content changes, the annotation changes, and the pods are replaced in a rolling manner. If the ConfigMap is mounted as a file, the file is updated after about a minute, but the program has to read it again itself.

## SCENARIO HARD
`helm upgrade` was interrupted because the pipeline was cancelled. The next attempt reports: "another operation (install/upgrade/rollback) is in progress". What is the reason, and how do you proceed without endangering production?
ANSWER: Helm stores the state of each release in the cluster (as a Secret in the namespace). At the beginning, the new revision is marked as `pending-upgrade`, and at the end as `deployed`. Because of the interruption, the mark has remained.
- First make sure that nobody is really working on it: is another pipeline running? Is a colleague doing it by hand?
- `helm history booking -n shop`: which was the last revision with `deployed`?
- Look at the actual state: `kubectl rollout status deployment/booking`. Which pods are running, are they ready?
- `helm rollback booking <last good revision> -n shop --wait`. This creates a new revision with the known good state, and the lock is gone.
- Then repeat the update normally.
- Deleting the Secret of the pending revision by hand is the last resort, and only after a backup.
- Prevent: in the pipeline, only one delivery per environment at a time (`concurrency` without `cancel-in-progress`), and `--rollback-on-failure` with a time limit that is shorter than that of the job.
WHY: `helm uninstall` followed by a new installation would also remove the message, but the service would be gone in the meantime, and possibly volumes as well.

# Subtopic: Monitoring and logging

# Lesson

## TEXT Big picture
What signals an application should give is covered by the group "Observability" in the topic Microservices. This lesson is about the other end: who collects them, where are they stored, how does a diagram or an alarm come from them, and what happens at three in the morning when the phone rings? A usual stack consists of Prometheus for metrics, Loki or Elasticsearch for logs, Grafana for looking, and Alertmanager for notifying. Setting these up takes a day. The art lies in operating them so that they help: few alarms that all mean something, instructions for each of them, and costs that do not get out of hand.

## TEXT Level 1: Basics
Think of the control room of a power station. There are hundreds of sensors, but on the wall only the ten most important displays. A bell rings only when somebody has to do something. Next to it is a folder: "If this bell rings, do the following."

If the bell rang with every small fluctuation, somebody would switch it off after a week. And if there were no folder, the person on duty would have to wake somebody up every time.

## TABLE Key terms
| Term | Meaning | Example |
| Prometheus | Collects and stores metrics | Every 15 seconds |
| PromQL | Its query language | rate(...[5m]) |
| Alertmanager | Groups, mutes, notifies | Phone, chat |
| Loki | Store for logs, indexes labels only | LogQL |
| Alloy | Collector on each machine | Logs, metrics, traces |
| Grafana | Dashboards for everything | Purchase overview |
| Runbook | Instructions for an alarm | Three steps |

## CODE First example
Two rules: a calculated share of errors, and an alarm for it that states what it means and what to do.
```yaml
groups:
  - name: booking
    rules:
      - record: service:http_errors:ratio_rate5m
        expr: |
          sum by (application) (rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
          /
          sum by (application) (rate(http_server_requests_seconds_count[5m]))

      - alert: BookingErrorsHigh
        expr: service:http_errors:ratio_rate5m{application="booking"} > 0.02
        for: 5m                                  # not with every short peak
        labels:
          severity: page
          team: booking
        annotations:
          summary: "{{ $value | humanizePercentage }} of bookings fail"
          runbook: https://wiki.cinema.example/runbooks/booking-errors

      - alert: BookingMetricsMissing
        expr: absent(up{application="booking"} == 1)
        for: 5m
        labels: { severity: page, team: booking }
        annotations:
          summary: "No booking instance delivers metrics"
```

## STEPS Level 2: Working knowledge
The way of the metrics:
1. Spring Boot shows /actuator/prometheus. Prometheus fetches it. In Kubernetes, a ServiceMonitor describes who is asked.
2. Rules calculate and check every 15 to 60 seconds.
3. Alertmanager groups: 40 failing pods give one message, and not 40.

The way of the logs:
4. The program writes JSON to the console.
5. A collector on every machine reads it: Alloy, Fluent Bit or the OpenTelemetry Collector. Promtail has been at the end of its life since March 2026.
6. Loki stores it cheaply, and only indexes labels such as service and environment. Elasticsearch and OpenSearch index the content, are quicker when searching, and need more.

A good alarm:
7. Concerns the customer, not the processor.
8. Has a duration, so that peaks do not trigger it.
9. Has a runbook: what does it mean, where do I look, what can I do immediately?
10. Has a team that is responsible.

At night:
11. First limit the damage (roll back, switch off), then search for the cause.
12. Write down what you do and when. This is the basis for the review.

## DIAGRAM From the signal to the person
Service -> Prometheus : metrics
Service -> Alloy : logs from the console
Alloy -> Loki : with labels
Prometheus -> Alertmanager : rule fulfilled
Alertmanager -> On-call person : one message
On-call person -> Grafana : link in the message
Loki -> Grafana : logs of the period

## TEXT Level 3: Advanced
Typical errors with PromQL. rate needs a period with at least two values, better four, so at least one minute when collecting every 15 seconds. First rate, then sum, never the reverse: a restart of one instance would otherwise look like a drop in the total. A division by zero gives NaN, and an alarm with NaN never fires. If there is no request at all, there is no alarm either.

absent only recognises that something is missing altogether. If one of three instances is missing, you have to compare the number with the expected one.

Loki is quick if you first limit by labels and time, and only then search in the text. A label with many values, such as a user number, destroys it, as each combination becomes a stream of its own. Such values belong in the content, or in structured metadata.

Storage: metrics 15 to 30 days in detail, then in a coarser form in long-term storage such as Mimir or Thanos. Logs 14 to 30 days. Whatever has to be kept longer for legal reasons does not belong in the same store.

Who monitors the monitoring? An alarm that always fires (dead man's switch) is sent to an external service. If it stops, the external service calls. And do not operate the monitoring solely in the cluster that it is monitoring.

After a disturbance, a review without assigning blame: course of events, what helped, what was missing, and at most three improvements that really are carried out. People make mistakes. The question is why the system permitted it.

## CODE Production example
Alarm rules can be tested like code. Call: promtool test rules booking-test.yaml.
```yaml
rule_files: [booking-rules.yaml]
evaluation_interval: 1m

tests:
  - name: 5 percent errors wake somebody up, but only after five minutes
    interval: 1m
    input_series:
      - series: 'http_server_requests_seconds_count{application="booking",status="200"}'
        values: 0+950x20                       # 950 more every minute, 20 times
      - series: 'http_server_requests_seconds_count{application="booking",status="500"}'
        values: 0+50x20
      - series: 'up{application="booking"}'
        values: 1x20
    alert_rule_test:
      - eval_time: 3m
        alertname: BookingErrorsHigh
        exp_alerts: []                         # still pending
      - eval_time: 15m
        alertname: BookingErrorsHigh
        exp_alerts:
          - exp_labels: { severity: page, team: booking, application: booking }
            exp_annotations:
              summary: "5% of bookings fail"
              runbook: https://wiki.cinema.example/runbooks/booking-errors
```

## TABLE This or that
| Situation | Use | Reason |
| Kubernetes, own operation | Prometheus, Loki, Grafana | Open, widespread |
| Much searching in log texts | Elasticsearch, OpenSearch | Index of the content |
| Small team, no wish to operate | Managed offer | Time instead of money |
| Everything in AWS | CloudWatch, Managed Grafana | Integrated |
| Errors in the browser | Sentry or similar | Grouped, with context |

## TEXT Level 4: Architect
Treat dashboards and rules as code: in Git, reviewed, delivered automatically. Otherwise, somebody changes a limit at night, and nobody knows why.

On-call duty must be bearable. Count the alarms per week, and those that required no action. More than two disturbances of sleep per week is an incident in itself. Whoever builds a service also looks after it, but with time to remove the causes.

Compare costs honestly: a managed offer looks expensive until you add up the hours for your own.

## TEXT A design decision
The team gets 60 alarms a day. Two real disturbances were overlooked last month. Option one: a second person on duty. Option two: delete all alarms, and begin again with five. Option three: raise the limits.

The team goes through the last 400 alarms: 380 required no action. It chooses option two. Five alarms for the purchase and one for missing data remain, all others become displays. In the first month, there are seven alarms, and all of them were justified.

## LIST Common mistakes
- Alarm without a runbook. Helplessness at night. Three steps.
- Alarm for CPU. No effect for customers. Symptoms.
- sum before rate. Wrong drops. rate first.
- User number as a label. Store overloaded. Content.
- Rules changed by hand. Lost. Git.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Which tools do you know? | Prometheus, Grafana, Loki |
| Working | What makes a good alarm? | Customer, duration, runbook |
| Advanced | Loki or Elasticsearch? | Labels or content, cost |
| Architect | How do you deal with too many alarms? | Evaluate, begin again |

## LIST Remember
- Ring only when somebody must act.
- Instructions for each alarm.
- First rate, then sum.
- Limit the damage first.
- Rules are code: test them.

# Subtopic: Semantic versioning

# Lesson

## TEXT Big picture
You see that a library has a new version. Can you install it without worrying? Semantic versioning answers this in the number itself: from 2.4.1 to 2.4.2 only errors have been corrected, to 2.5.0 something has been added, to 3.0.0 something has been broken. It is a promise by the author to all users. It only has value if it is kept, and if it is clear what belongs to the promise at all. This lesson shows how the numbers are compared, what counts as breaking in Java (more than most people think), how versions arise automatically from commit messages, and when this system is the wrong choice.

## TEXT Level 1: Basics
Think of a cookbook that appears in new editions. If only typing errors have been corrected, you can use the new one immediately. If there are new recipes, everything you know is still there. But if quantities are now given for eight instead of four people, your usual evening goes wrong.

It would be fair to write this large on the cover. That is what the first number is for. Whoever changes the quantities and only calls it "corrected edition" will lose their readers.

## TABLE Key terms
| Term | Meaning | Example |
| Major | Something is broken for users | 3.0.0 |
| Minor | Something new, nothing broken | 2.5.0 |
| Patch | Only corrected | 2.4.2 |
| Pre-release | Before the final version | 3.0.0-rc.1 |
| Build metadata | Note without a rank | +20261230 |
| Range | Permitted versions | ^2.4.0 |
| Changelog | What has changed | For people |

## CODE First example
The order, from the lowest to the highest. Pre-releases come before the final version, and numbers are compared as numbers.
```text
1.9.0
1.10.0-alpha
1.10.0-alpha.1
1.10.0-alpha.beta      numbers rank below words
1.10.0-beta
1.10.0-beta.2
1.10.0-beta.11         11 is greater than 2, because it is a number
1.10.0-rc.1
1.10.0                 the final version is above all its pre-releases
1.10.1
2.0.0

1.10.0+build.7 and 1.10.0+build.8 have the same rank.
```

## STEPS Level 2: Working knowledge
Which number is raised?
1. Would existing code that uses the documented interface no longer compile or behave differently? Major.
2. Is something new, or marked as outdated? Minor.
3. Only a correction of behaviour that was wrong? Patch.
4. The numbers behind it go back to zero: from 2.4.7 to 2.5.0.

What belongs to the promise?
5. Public classes and methods, but also: names of settings, format of files and answers, minimum version of Java.
6. Not: packages named internal, order of undocumented lists, texts of log messages. State this in writing.

For users:
7. Fixed versions in the build, updates by a tool with tests.
8. Patch and minor quickly, major planned.
9. Before a major version: read the instructions for changing over.

Automatically from commit messages (Conventional Commits):
10. fix: patch. feat: minor. feat! or BREAKING CHANGE: major.
11. Tools such as semantic-release or release-please derive the version, the list of changes and the tag from this.

## DIAGRAM Which number is raised
Change -> Does it break users? : check the interface
Does it break users? -> Major : yes
Does it break users? -> Is something new? : no
Is something new? -> Minor : yes
Is something new? -> Patch : no
Major -> Instructions : for changing over

## TEXT Level 3: Advanced
What breaks in Java? Three kinds. Source: the code of the user no longer compiles. Binary: already compiled code fails at runtime, for example with NoSuchMethodError. Behaviour: everything compiles, but does something different.

Some cases that surprise people. A new method without a default in an interface breaks everybody who implements it. A changed return type, even to a subtype, is compatible in source, but not in binary form. A new value in an enum breaks a switch expression without default at compile time, and an already compiled one at runtime. A new component in a record changes its constructor. Tools such as japicmp or Revapi compare two versions and find most of this automatically.

Hyrum's law: with enough users, somebody relies on every observable behaviour, no matter what you have promised. So even a correction can break something. For critical corrections, a switch to the old behaviour helps.

First outdated, then gone: mark with Deprecated since 2.5, state the replacement, remove at the earliest in 3.0. With forRemoval = true, the compiler warns more clearly.

Maven does not quite follow the rules. 1.0-SNAPSHOT is below 1.0, and qualifiers are ordered in its own way: alpha, beta, milestone, rc, snapshot, final version, sp. With npm, ^2.4.0 means anything below 3.0.0, but ^0.4.0 only below 0.5.0.

Services do not need this. They have one running version, and their interface has its own. There, the date or the commit is sufficient.

## CODE Production example
Comparing versions exactly according to the rules. Comparing as text would put 1.10.0 before 1.9.0.
```java
import java.math.BigInteger;
import java.util.regex.*;

record SemVer(BigInteger major, BigInteger minor, BigInteger patch, String pre) implements Comparable<SemVer> {
    private static final String NUMBER = "(0|[1-9]\\d*)";
    private static final String ID = "(?:0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*)";
    private static final Pattern FORM = Pattern.compile(NUMBER + "\\." + NUMBER + "\\." + NUMBER
            + "(?:-(" + ID + "(?:\\." + ID + ")*))?(?:\\+[0-9A-Za-z-]+(?:\\.[0-9A-Za-z-]+)*)?");

    static SemVer parse(String text) {
        Matcher m = FORM.matcher(text);
        if (!m.matches()) throw new IllegalArgumentException("not a semantic version: " + text);
        return new SemVer(new BigInteger(m.group(1)), new BigInteger(m.group(2)), new BigInteger(m.group(3)),
                m.group(4) == null ? "" : m.group(4));                   // metadata after + has no rank
    }

    @Override public int compareTo(SemVer other) {
        int result = major.compareTo(other.major);
        if (result == 0) result = minor.compareTo(other.minor);
        if (result == 0) result = patch.compareTo(other.patch);
        if (result != 0 || pre.equals(other.pre)) return result;
        if (pre.isEmpty()) return 1;                                     // final version after its pre-releases
        if (other.pre.isEmpty()) return -1;
        String[] a = pre.split("\\."), b = other.pre.split("\\.");
        for (int i = 0; i < Math.min(a.length, b.length); i++) {
            result = compareIdentifier(a[i], b[i]);
            if (result != 0) return result;
        }
        return Integer.compare(a.length, b.length);                      // more parts rank higher
    }

    private static int compareIdentifier(String a, String b) {
        boolean aNumber = a.matches("\\d+"), bNumber = b.matches("\\d+");
        if (aNumber && bNumber) return new BigInteger(a).compareTo(new BigInteger(b));
        if (aNumber != bNumber) return aNumber ? -1 : 1;                 // numbers below words
        return a.compareTo(b);
    }
}
```

## TABLE This or that
| Situation | Use | Reason |
| Library for others | Semantic versioning | Promise to users |
| Service, delivered continuously | Commit or date | Only one version is running |
| Product with fixed dates | Calendar version, 2026.4 | Shows the age |
| Interface over HTTP | v1, v2 in the address or header | Several at the same time |
| Large platform | BOM with a common version | Fits together |

## TEXT Level 4: Architect
A major version is expensive, not for you, but for all your users. Count them: 30 services times one day is six weeks of work. Collect breaking changes, make them rarely, and supply the conversion, for example as an OpenRewrite recipe.

State how long old versions are looked after. "Two years of security corrections" makes it possible to plan. Spring publishes such dates for every line.

Protect the promise by a machine: a comparison of the interface in the pipeline that fails if something is broken without the major number being raised.

## TEXT A design decision
A common library has reached version 14 after a year. Nobody updates any more. Option one: only raise minor from now on, even with breaks. Option two: fewer breaks, through outdated methods that remain for a year. Option three: everybody must update on the same day.

Option one breaks the promise, option three brings everything to a standstill. The team chooses option two, checks the interface in the pipeline, and supplies recipes for conversion. In the following year, there is one major version, and after a month 90 percent have changed over.

## LIST Common mistakes
- Break in a minor version. Trust gone. Compare the interface.
- Sorting as text. 1.10 before 1.9. Compare numbers.
- Eternally 0.x. No promise. Dare to publish 1.0.
- Raising Java in a patch. Breaks builds. Announce it.
- Ranges in the build. Not repeatable. Fixed versions.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What do the three numbers mean? | Broken, new, corrected |
| Working | What counts as breaking? | Source, binary, behaviour |
| Advanced | Is a new enum value breaking? | switch, compiled code |
| Architect | How do you limit breaks? | Outdated first, tools, count users |

## LIST Remember
- The number is a promise.
- Say what belongs to it.
- Numbers are not texts.
- First outdated, then gone.
- A break costs your users, not you.

# Questions

## CODE_OUTPUT MEDIUM
Versions are first sorted as text, then by their numbers. What is printed?
```java
import java.util.*;

public class Main {
    static int[] parts(String version) { return Arrays.stream(version.split("\\.")).mapToInt(Integer::parseInt).toArray(); }

    public static void main(String[] args) {
        List<String> versions = List.of("1.9.0", "1.10.0", "10.0.0", "2.0.0");
        System.out.println(versions.stream().sorted().toList());
        System.out.println(versions.stream().sorted(Comparator.comparing(Main::parts, Arrays::compare)).toList());
    }
}
```
ANSWER: First `[1.10.0, 1.9.0, 10.0.0, 2.0.0]`, then `[1.9.0, 1.10.0, 2.0.0, 10.0.0]`. As text, "1" comes before "9", and so 1.10.0 before 1.9.0.
WHY: This error is found again and again in scripts that look for "the latest version", often unnoticed until the first two-digit number. In the shell, `sort -V` helps, in Git `git tag --sort=-v:refname`. Pre-releases such as `2.0.0-rc.1` need further rules, for which a finished library is better.

## MULTIPLE_CHOICE HARD
Which change to a published Java library is NOT breaking for its users?
OPTIONS:
( ) A new abstract method in a public interface that users implement
(*) A new `default` method with a new name in this interface
( ) Changing the return type of a public method from `List` to `Collection`
( ) A new component in a public record
ANSWER: Existing implementations inherit the `default` method and continue to work, even without being compiled anew.
WHY: A small residual risk remains: if an implementation happens to have a method of the same name and a different return type, or if two interfaces bring the same `default` method, there is a conflict. In general, this is accepted as a minor version, and Java itself does it that way. For a record, the constructor changes, and thus every `new` and every pattern `case Film(var id, var title)`.

## CODING MEDIUM
Write a method that determines the next version from the current one (`MAJOR.MINOR.PATCH`) and the messages of the commits since then, according to Conventional Commits: `fix:` patch, `feat:` minor, an exclamation mark before the colon or a line `BREAKING CHANGE:` major. With 0.x versions, a break only raises the minor number. If there is nothing relevant, the result is empty.
ANSWER: Determine the highest level from all messages, then raise once. The number of commits does not matter.
WHY: Ten corrections and one new function together give **one** minor version. The treatment of 0.x is a common convention, as there is no promise yet. The method also shows the weakness of the procedure: it trusts the messages. If somebody writes `fix:` for a breaking change, the version is wrong; so additionally compare the interface automatically.
EXAMPLE:
```java
import java.util.*;
import java.util.regex.*;

class NextVersion {
    private static final Pattern HEADER = Pattern.compile("^(\\w+)(\\([^)]*\\))?(!)?: .+");

    static Optional<String> after(String current, List<String> commitMessages) {
        int level = commitMessages.stream().mapToInt(NextVersion::level).max().orElse(0);
        if (level == 0) return Optional.empty();
        int[] v = Arrays.stream(current.split("\\.")).mapToInt(Integer::parseInt).toArray();
        if (v[0] == 0 && level == 3) level = 2;
        return Optional.of(switch (level) {
            case 3 -> (v[0] + 1) + ".0.0";
            case 2 -> v[0] + "." + (v[1] + 1) + ".0";
            default -> v[0] + "." + v[1] + "." + (v[2] + 1);
        });
    }

    /** 0 nothing, 1 patch, 2 minor, 3 major */
    private static int level(String message) {
        Matcher header = HEADER.matcher(message.lines().findFirst().orElse(""));
        if (!header.matches()) return 0;
        if (header.group(3) != null || message.lines().anyMatch(line -> line.startsWith("BREAKING CHANGE: "))) return 3;
        return switch (header.group(1)) {
            case "feat" -> 2;
            case "fix", "perf" -> 1;
            default -> 0;                                    // docs, test, chore ...
        };
    }
}
```
