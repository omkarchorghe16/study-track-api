# Topic: Security Architecture

# Lesson

## TEXT Big picture
Security architecture decides how a system protects its data and functions from misuse, and what still holds when one protection fails. For a long time, security was a wall around the company network and a test before the release. Today systems are open to partners, mobile phones and cloud services, and there is no single wall any more. So protection has to be part of the design: know what can go wrong, know who is asking, and guard the data itself.

## TEXT Level 1: Basics
Think of a bank branch. The door is open to everyone, but the counter, the back office and the vault each have their own lock. A visitor shows a passport, and an employee can open only the doors that the job requires. Cameras record what happens. If one lock fails, the next one still holds.

This idea of several independent protections is called defence in depth.

Our example is an online pharmacy. Customers send prescriptions, pharmacists check them, and a delivery service brings the parcels.

## TABLE Key terms
| Term | Meaning | In the pharmacy |
| Asset | Something worth protecting | Prescriptions |
| Threat | Something bad that could happen | A stranger reads a prescription |
| Vulnerability | A weakness that makes it possible | Missing check of the owner |
| Risk | How likely it is and how much it hurts | Medium chance, very high harm |
| Attack surface | All places where somebody can try | Web shop, partner API, staff laptops |
| Least privilege | Only the rights that are needed | Delivery sees address, not medicine |

## STEPS Level 2: Working knowledge
Security in the daily work of design:
1. List what must be protected, and what a loss would mean.
2. Draw how data flows, and ask at each step what could go wrong.
3. Decide for each entrance who may do what, and check it on the server.
4. Protect the data where it lies and where it moves.
5. Record who did what, without writing secrets into the log.
6. Keep the parts up to date, your own code and the libraries.
7. Practise what you do when something has happened anyway.

## DIAGRAM Layers of protection
Customer -> Web entrance : encrypted
Web entrance -> Login check : who are you?
Login check -> Access rules : may you do this?
Access rules -> Prescription service : allowed calls
Prescription service -> Encrypted database : own account
Prescription service -> Audit log : who saw what
Audit log -> Security team : alarms

## TEXT Level 3: Advanced
Attackers look for the weakest path, not for the strongest wall. Common ones are a missing check of rights, a forgotten test system, an old library, or a person who is tricked. The OWASP Top 10, a widely used list of risks for web applications, has broken access control in first place in its 2025 edition, and gives failures in the software supply chain a place of their own.

Security also costs something: time, comfort and sometimes speed. If a rule makes the work too hard, people go around it and write the password on paper. So a good protection is the easy way as well.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| What can go wrong, and what do we do first? | Threat modelling |
| Who is asking, and what may they do? | Identity and access |
| How is the data safe even if somebody gets in? | Data protection and secrets |

## TEXT Level 4: Architect
You cannot protect everything equally. The prescriptions of the pharmacy deserve far more effort than the opening hours. Tie the effort to the harm, and let the business owner accept in writing what remains.

Make the safe way the standard for all teams: a ready login, a template with encryption, automatic updates of libraries. One team that builds this helps twenty others more than twenty training days do.

## TEXT A design decision
The delivery service needs addresses. Option one: give it an account in the shop. Option two: send a daily file by email. Option three: offer an API that returns only name, address and parcel number for today's parcels.

The pharmacy chooses option three. The shop account would show the medicines too, and an email copy cannot be called back. The API is more work, but each access is limited and recorded. For a single courier with ten parcels a day, a printed label would be enough and would need no interface at all.

## LIST Common mistakes
- Trusting everything inside the company network. One stolen laptop then opens all doors. Check each call.
- Checking rights only in the user interface. The API behind it is open. Check on the server.
- Security as the last step before release. Changes are expensive then. Begin with the design.
- Inventing your own encryption. It fails in ways you do not see. Use tested libraries.

## LIST Remember
- Know what you protect and against what.
- Several independent protections, not one wall.
- Give only the rights that are needed.
- Check on the server, at each access.
- Make the safe way the easy way.
- Plan for the day when a protection fails.

# Subtopic: Threat modelling

# Lesson

## TEXT Big picture
Threat modelling is a structured conversation about what could go wrong with a system, held before an attacker answers the question. Without it, teams protect what they happen to think of and forget the rest, and a security test shortly before the release finds design errors when they are most expensive. With it, a small group finds the important threats in an hour or two at a whiteboard and decides what to do about each.

## TEXT Level 1: Basics
Before a long holiday you walk through your home and ask: how could somebody get in? The window in the cellar, the key under the mat. You do not buy a tank. You close the window and take the key with you.

Threat modelling is this walk through a system. Adam Shostack puts it into four questions. What are we working on? What can go wrong? What are we going to do about it? Did we do a good job?

Our example is the online pharmacy, where customers upload photos of their prescriptions.

## TABLE Key terms
| Term | Meaning | Small example |
| Data flow diagram | Shows where data comes from, goes to and is stored | Phone, API, storage |
| Trust boundary | A line where the level of trust changes | Between the internet and our API |
| Spoofing | Pretending to be somebody else | Using a stolen login |
| Tampering | Changing something without permission | Raising the dose in a prescription |
| Mitigation | What you do against a threat | Short-lived links to photos |
| Residual risk | What remains after the protection | A customer shares the photo |

## CODE First example
One threat, written so that somebody can work on it. It names who, what and the harm, and not just a word such as "hacking". The last line can be tested.
```text
Element:     GET /prescriptions/{id}
Threat:      A logged-in customer changes the number in the address
             and sees the prescription of somebody else.
Harm:        Health data of all customers can be read.
Mitigation:  The API checks that the prescription belongs to the caller.
Test:        Customer A asks for the prescription of customer B -> 404.
```

## STEPS Level 2: Working knowledge
A session for one feature, with a developer, a tester, somebody from operations and the product owner:
1. Draw the data flow in five to ten boxes.
2. Draw the trust boundaries: internet and API, API and storage, our company and the partner.
3. Go to each place where a flow crosses a boundary, and use the word STRIDE as a reminder: spoofing, tampering, repudiation, information disclosure, denial of service, elevation of privilege.
4. Write down each real threat in one sentence.
5. Rate the harm and the likelihood, roughly: high, medium, low.
6. Choose an answer for each: reduce, avoid, transfer or accept.
7. Turn the answers into tickets and tests, and look again when the design changes.

Repudiation means that somebody can deny an action, because there is no evidence. Elevation of privilege means gaining rights that one should not have.

## DIAGRAM Data flow with trust boundaries
Customer phone -> Upload API : crosses boundary
Upload API -> Virus scanner : unknown file
Virus scanner -> Photo storage : clean file
Pharmacist app -> Prescription API : crosses boundary
Prescription API -> Photo storage : reads
Upload API -> Prescription API : new upload
Prescription API -> Audit log : who looked

## TEXT Level 3: Advanced
STRIDE per element finds many threats, and not all of them matter. Attack trees help with the important ones. The goal of the attacker is at the top, for example "read many prescriptions", and below it are the ways to reach it. You then see that a strong login does not help if a backup lies open in the storage. The cheapest path decides.

Think of misuse by people with permission. A pharmacist may see each prescription, and curiosity about a famous customer needs no hacking. Here checks of rights do not help. Helpful are a reason that must be entered, a record of each access, and an alarm for unusual numbers.

Think of chains too. An uploaded file with a harmless ending may contain a program. If the photo service later fetches an address that a user has entered, an attacker may direct it to internal systems. This is called server-side request forgery.

Privacy has its own questions, which STRIDE asks only in part: do we need this data at all, and can people be recognised by combining it? The method LINDDUN is made for this.

## CODE Production example
Experienced teams keep the threat model next to the code and connect each threat with a test. It is better than a note of the workshop, because the check runs with every change: if somebody removes the protection, the build fails.
```java
class PrescriptionAccessTest extends ApiTest {

    // Threat T3: a customer reads the prescription of another customer
    @Test
    void customerCannotReadForeignPrescription() throws Exception {
        long id = createPrescriptionFor("customer-b");

        mvc.perform(get("/prescriptions/{id}", id).with(loginAs("customer-a")))
                .andExpect(status().isNotFound());
    }

    // Threat T7: a pharmacist looks without leaving a trace
    @Test
    void readingLeavesAnAuditEntry() throws Exception {
        long id = createPrescriptionFor("customer-b");

        mvc.perform(get("/prescriptions/{id}", id).with(loginAs("pharmacist-1")))
                .andExpect(status().isOk());

        assertThat(auditLog.entriesFor(id))
                .extracting(AuditEntry::actor)
                .containsExactly("pharmacist-1");
    }
}
```

## TABLE This or that
| Aspect | Threat modelling | Code scanner | Penetration test |
| When | During design | On each change | Before release, then regularly |
| Finds | Missing protection, wrong design | Known patterns in code | What can really be exploited |
| Misses | Errors in the code | Errors in the design | What the testers have no time for |
| Needs | People who know the system | A tool | Specialists |
| Choose when | Something new is planned | Always | The system is important or public |

## TEXT Level 4: Architect
With thirty teams, no security department can model every feature. Teach the teams the short form, and keep the specialists for what is new or dangerous: money, health data, logins, new partners. A simple rule tells when a session is needed, for example "a new trust boundary or a new kind of personal data".

Look for threats that return in every model. If ten teams write "files may contain malware", build one upload service that solves it for all. This is where threat modelling pays most: it shows which common parts are missing.

Accepting a risk is allowed, but it belongs to the person who would bear the harm, not to the developer under time pressure. Write down who accepted it, why, and until when.

Do not try to complete it. A model with 200 threats that nobody works on is worth less than one with eight that become tickets.

## DIAGRAM Threat modelling in many teams
Thirty teams -> Short sessions : new features
Short sessions -> Tickets and tests : own threats
Short sessions -> Repeated threats : collected
Repeated threats -> Security team : sees patterns
Security team -> Shared upload service : builds once
Shared upload service -> Thirty teams : safe by default
Security team -> Risk owner : large open risks

## TEXT A design decision
The pharmacy wants to send customers a link to their prescription by email. Threat: emails are forwarded, or somebody else reads the mailbox. Option one: a link that opens the document directly. Option two: the link leads to the login. Option three: a direct link that ends after one hour.

The team takes option two. The data is about health, so the harm would be high, and customers have an account anyway. Option three reduces the time but not the harm within this hour. For an opening offer without personal data, option one would be right, because a login would only annoy people.

## LIST Common mistakes
- Threats such as "hackers attack us". Nobody can work on that. Name the actor, the way and the harm.
- Only looking from outside. Employees and partners are forgotten. Ask for each role what it could misuse.
- One session at the start of the project and never again. The model no longer fits. Repeat it when a boundary changes.
- Discussing scores for an hour. High, medium and low are enough to decide the order.
- Results in a document only. Nothing changes. Turn them into tickets with tests.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a trust boundary? | Change of trust, example, check at the border |
| Working | What does STRIDE stand for? | The six threats, each with an example |
| Advanced | Model a file upload | Diagram, malware, size, access, foreign addresses, tests |
| Architect | How do 30 teams do this? | Short form, triggers, shared solutions, risk owners |

## LIST Remember
- Four questions: what do we build, what can go wrong, what do we do, was it good?
- Look first where data crosses a trust boundary.
- STRIDE is a reminder, not a duty.
- Write threats so that they can be tested.
- People with permission can misuse it too.
- Accepted risks need a name and a date.
- Repeated threats call for a shared solution.

# Questions

## THEORY EASY
What is a trust boundary? Name two examples in a web application.
ANSWER: It is a line in the system at which the level of trust changes, so that data or calls from the other side must be checked. Examples are the border between the browser and the server, and between your own service and a partner's API. The border between a program and its database can be one too, if several programs write into it.
WHY: Most serious threats lie where data crosses such a line. "Everything in our network is trusted" means that there is only one boundary, and that one stolen account is enough.

## THEORY MEDIUM
What does STRIDE stand for? Give a short example for each letter.
ANSWER: It is a reminder for six kinds of threats:
- Spoofing: using somebody else's login
- Tampering: changing a price in the request
- Repudiation: denying an order, because no record exists
- Information disclosure: reading foreign customer data
- Denial of service: blocking the shop with many requests
- Elevation of privilege: a customer uses admin functions
WHY: Each threat has an opposite property: authenticity, integrity, non-repudiation, confidentiality, availability and authorisation. This helps to find the matching protection.

## MULTIPLE_CHOICE MEDIUM
A threat is real, but the protection would cost more than the possible harm. What is the right way to handle it?
OPTIONS:
(*) Let the risk owner accept it, with reasons and a date for looking again
( ) Leave it out of the threat model, so that nobody worries
( ) Build the protection anyway, since every threat must be removed
( ) Let the developer decide while programming
ANSWER: Accepting is one of the four usual answers, besides reducing, avoiding and transferring. It must be a visible decision of the person who would bear the harm, and it should be checked again, because cost and likelihood change.
WHY: Leaving it out hides it from the people responsible. A developer usually cannot judge the business harm and should not have to carry it.

## THEORY MEDIUM
What is an attack tree, and what is it good for?
ANSWER: The goal of an attacker stands at the top, for example "read many prescriptions". Below it are the ways to reach it, which are broken down further: steal a login, misuse an API, find an open backup. The tree shows which way is the cheapest for the attacker and where one protection closes several ways. I use it for the few most important assets, after a first round with STRIDE.
WHY: It prevents a common waste: making the strongest protection stronger while an easier way stays open.

## SCENARIO MEDIUM
A team says: "We have no time for threat modelling; there is a penetration test before the release anyway." What do you answer?
ANSWER: I explain that the test comes when the design can hardly be changed. It finds errors that can be exploited, but in limited time, and it rarely says "this function should not exist in this form". I offer a small start: one hour, one diagram, the new feature only, with the question what could go wrong at the boundaries. The results help the testers too, because they know where to look. Then the team decides whether the hour was worth it.
WHY: A large method with forms would confirm their fear. The first session must find something useful, and for that it needs a feature with real risk.

## SCENARIO HARD
You are to threat model a function in which users enter the web address of a picture, and your server fetches the picture and stores it. Which threats do you see, and what do you propose?
ANSWER: The largest threat is server-side request forgery: a user enters an internal address, and our server fetches it from inside, for example the metadata service of the cloud, which can hand out access keys. Further threats are huge or endless files, files that are not pictures, and many requests. My proposals:
- best of all, let the user upload the file directly, so that the server fetches nothing
- otherwise fetch from a separate network segment without access to internal systems
- allow only HTTPS, check the resolved address, also after each redirect
- limit size, time and number, and convert the picture to a new file
WHY: Checking only the text of the address is not enough. A harmless name can point to an internal address, and it can change between the check and the call.

## THEORY HARD
Why do access checks not help against misuse by insiders, and what does?
ANSWER: Insiders have the rights they misuse, so every check says yes. Helpful are measures on other levels: rights only for the task and for a limited time, two people for dangerous actions, a stated reason for sensitive access, a record that the insider cannot change, and alarms for unusual patterns such as 500 opened files in an hour. The knowledge that access is recorded prevents much by itself.
WHY: The record must be stored outside the control of administrators; otherwise those with the most power are the least visible. Monitoring of employees also has legal limits, so legal and staff representatives should take part.

## SCENARIO HARD
After six months, the threat models of 20 teams contain 400 open threats. Management asks if the company is safe. What do you do?
ANSWER: The number says nothing by itself. I group the threats by cause and harm. Usually many are the same: missing checks of ownership, old libraries, secrets in configuration. For these I propose shared solutions, such as a common access library or automatic updates, and that closes dozens at once. The few threats with very high harm get an owner and a date. Small ones without effect are closed or accepted. To management I report the largest three risks, what we do about them and what remains, not a count and not the word "safe".
WHY: Working through a list of 400 from top to bottom binds everyone and leaves the causes in place. New features would bring the same threats again.

# Subtopic: Identity and access

# Lesson

## TEXT Big picture
Identity and access answers two questions at every request: who are you, and may you do this? The first is authentication, the second authorisation. In the past, each application had its own list of users and passwords. People had dozens of passwords, and somebody who left the company kept access for months. Today one identity service handles the login for many applications, and each application decides, with its own rules, what the person may do.

## TEXT Level 1: Basics
At a hotel you show your passport at the reception. That is authentication. You get a key card. It opens your room and the pool, but not the other rooms. That is authorisation. The card works until your departure, and the pool never sees your passport.

In software, the reception is the identity provider, and the card is a token.

Our example is the online pharmacy with customers, pharmacists and a delivery partner.

## TABLE Key terms
| Term | Meaning | Small example |
| Authentication | Proving who you are | Login with a passkey |
| Authorisation | Deciding what you may do | Only pharmacists approve |
| Identity provider | The service that performs the login | Keycloak, Microsoft Entra ID |
| Token | A signed proof with a limited life | Valid for ten minutes |
| OAuth 2.0 | A standard for giving a program limited access | The app may read my orders |
| OpenID Connect | An addition to OAuth that tells who logged in | Login with one account |
| Role | A bundle of rights for a job | Pharmacist |

## CODE First example
The two questions in one method, with Spring Security. The first line asks for the role: may somebody of this kind do it at all? The second check asks about this very object. The second one is forgotten most often.
```java
@PreAuthorize("hasRole('CUSTOMER')")
@GetMapping("/prescriptions/{id}")
Prescription getPrescription(@PathVariable long id, Authentication login) {
    Prescription found = prescriptions.findById(id).orElseThrow(NotFoundException::new);
    if (!found.ownerId().equals(login.getName())) {
        throw new NotFoundException(); // do not even say that it exists
    }
    return found;
}
```

## STEPS Level 2: Working knowledge
The usual login of a web application is the authorisation code flow with PKCE:
1. The application sends the browser to the identity provider, with the hash of a random secret.
2. The user logs in there. The application never sees the password.
3. The browser comes back with a short code that can be used once.
4. The application exchanges the code, together with the secret, for tokens.
5. With each call, it sends the access token.
6. The API checks signature, issuer, audience and expiry of the token, and then its own rules.

PKCE makes a stolen code useless, because the thief does not know the secret. The current security recommendation for OAuth, RFC 9700, advises against the older implicit flow. The draft for OAuth 2.1 leaves it out completely.

## DIAGRAM Login with code and PKCE
Browser -> Web application : opens
Web application -> Browser : redirect with hash
Browser -> Identity provider : logs in
Identity provider -> Browser : one-time code
Web application -> Identity provider : code and secret
Identity provider -> Web application : tokens
Web application -> Pharmacy API : access token

## TEXT Level 3: Advanced
A signed token, usually a JWT, can be checked without asking the identity provider. This is fast and has a price: until it expires, it stays valid, even if the user has been locked. So access tokens live for minutes. A longer refresh token fetches new ones and can be withdrawn. For public clients, each refresh token should be used only once, so that a theft is noticed.

Where should a browser application keep tokens? In the browser's storage, any injected script can read them. A safer pattern is the backend for frontend: the tokens stay on a server, and the browser gets only a session cookie that scripts cannot read. The cookie needs the attributes HttpOnly, Secure and SameSite, and changing calls need protection against forged requests.

For the rules there are three common models. Role-based: the role decides. Attribute-based: properties decide, such as the branch or the time. Relationship-based: the connection decides, such as "is the doctor of". Roles alone lead to a flood of roles, for example "pharmacist in Berlin at night".

Passwords are the weakest part. A second factor helps, but codes can be tricked out of people on a false website. Passkeys are bound to the right website, so there is nothing to give away.

## CODE Production example
The API of the pharmacy, set up with Spring Security. It is better than the first example, because everything is forbidden unless it is allowed, tokens are checked in one place, and the token must be made for this API. A token for another system is refused, although its signature is right.
```java
@Configuration
@EnableMethodSecurity
class SecurityConfig {

    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(rules -> rules
                        .requestMatchers("/health").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()))
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable()) // no cookies: tokens in a header only
                .build();
    }

    @Bean
    JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder =
                JwtDecoders.fromIssuerLocation("https://login.pharmacy.example");
        OAuth2TokenValidator<Jwt> audience = new JwtClaimValidator<List<String>>(
                "aud", aud -> aud != null && aud.contains("pharmacy-api"));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer("https://login.pharmacy.example"),
                audience));
        return decoder;
    }
}
```

## TABLE This or that
| Aspect | Server session | Signed token (JWT) | API key |
| Who holds the state | The server | The token itself | The server |
| Withdraw at once | Yes | No, only after expiry | Yes |
| Several services | Needs a shared store | Easy | Each must know the key |
| Tells who the person is | Yes | Yes | No, only the program |
| Choose when | One web application | Many APIs | Simple access for partners' programs |

## TEXT Level 4: Architect
Separate the two questions in the system as well. The login belongs in one bought or well-maintained service; building your own is rarely worth the risk. The rules about objects belong to the service that owns the objects, because only it knows whose prescription this is. A gateway can check that a token is valid, but it cannot know the owner.

Programs need identities too. Calls between services should carry a short-lived proof of the calling program, for example mutual TLS or tokens from the platform, and not a password that never changes. This is the core of zero trust: no call is trusted because of where it comes from.

The identity provider becomes one of the most important systems in the company. If it is down, nobody can log in. Plan its copies, its emergency access and its updates first of all.

Think of the whole life of an account. Rights grow with every change of job and are hardly ever taken away. Connect accounts to the personnel system, give special rights for a limited time, and check regularly who has them.

## DIAGRAM Identity in the whole system
Customer -> Web shop : session cookie
Web shop -> API gateway : customer token
Partner program -> API gateway : own token
API gateway -> Prescription service : valid tokens only
Prescription service -> Delivery service : own identity
Identity provider -> Web shop : issues tokens
Identity provider -> Partner program : issues tokens
Staff directory -> Identity provider : joins and leaves

## TEXT A design decision
A pharmacist is dismissed and must lose access at once, but access tokens live for an hour. Option one: ask the identity provider at each call. Option two: shorten the life to five minutes. Option three: five minutes, and in addition ask for approvals of medicines.

The team chooses option three. Asking at every call would add load and make each function depend on the provider. Five minutes are acceptable for reading, since access is recorded. For approving medicines they are not, and there the question costs little, because it happens rarely. If the provider were in the same data centre with several copies, asking each time could be the simpler answer.

## LIST Common mistakes
- Checking the role but not the object. Changing a number in the address shows foreign data. Check the owner in each query.
- Accepting any token with a valid signature. A token for another application works too. Check the audience and the issuer.
- Long-lived access tokens. A stolen one works for weeks. Use minutes, plus a refresh token.
- A role for each exception. Nobody knows what a role may do. Use attributes for branch or time.
- Shared accounts for a team. The log no longer says who it was. Give each person an account of their own.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Authentication or authorisation? | Who are you, may you do this, example, 401 and 403 |
| Working | Describe login with OpenID Connect | Redirect, code, PKCE, exchange, checks by the API |
| Advanced | How do you withdraw a JWT? | Short life, refresh, list for critical cases, trade-off |
| Architect | Access design for 50 services | Central login, local object rules, program identity, life cycle |

## LIST Remember
- Authentication asks who, authorisation asks what.
- Check the object, not only the role.
- Buy or reuse the login; do not build it.
- Access tokens live for minutes.
- Check signature, issuer, audience and expiry.
- Programs need identities as well as people.
- Rights must end when the job ends.

# Questions

## THEORY EASY
What is the difference between OAuth 2.0 and OpenID Connect?
ANSWER: OAuth 2.0 is about delegated access: a program gets a token that lets it use an API in a limited way. It does not say who the user is. OpenID Connect is built on top of it and adds the login: an ID token tells the application who logged in, when and how. For "log in with your company account" you need OpenID Connect; for "this app may read my calendar" OAuth is enough.
WHY: A common mistake is to use an access token as proof of a login. It is meant for the API, and may have been issued to a different application.

## MULTIPLE_CHOICE MEDIUM
An API receives a JWT with a valid signature from the company's identity provider. What must it check in addition before trusting it?
OPTIONS:
( ) That the token is encrypted
( ) That the user has changed the password recently
( ) Nothing, since a valid signature is enough
(*) That it is not expired, comes from the expected issuer and is meant for this API
ANSWER: The signature proves only that the provider created the token. Expiry (`exp`), issuer (`iss`) and audience (`aud`) say whether it is valid now and for this API. After that come the API's own rules.
WHY: Without the audience check, a token that a user gave to a harmless small application can be used at the pharmacy's API. JWTs are normally signed and not encrypted; anyone who holds one can read it.

## THEORY MEDIUM
Compare role-based and attribute-based access control. When do you need the second?
ANSWER: With roles, a right depends on the job: pharmacists may approve. It is easy to understand and to audit. With attributes, the decision uses properties of person, object and situation: a pharmacist may approve prescriptions of their own branch during working hours. I need attributes when roles would multiply, such as one per branch and shift. Often a mixture is best: roles for the rough rights, attributes for the limits.
WHY: Attribute rules are more flexible but harder to check: "who can see this file?" no longer has a simple answer. So the rules need tests and one place where they are kept.

## THEORY MEDIUM
Why is it risky to keep access tokens in the browser's local storage, and what is the alternative?
ANSWER: Every script on the page can read local storage. If an attacker manages to inject a script, or a library is compromised, the token can be sent away and used elsewhere. The alternative is a backend for frontend: the server keeps the tokens, and the browser has only a session cookie with HttpOnly, Secure and SameSite, which scripts cannot read. Calls that change something also need protection against cross-site request forgery.
WHY: This does not make script injection harmless, because the script can still act while the page is open. But it cannot take the token away and use it later.

## SCENARIO MEDIUM
In a security test, a tester changes `/invoices/1001` to `/invoices/1002` and sees the invoice of another customer. The login works correctly. What is wrong, and how do you fix it for good?
ANSWER: The check of ownership is missing; this is broken access control at object level. I repair the address at once and look in the logs whether it was exploited. For good, I put the rule where it cannot be forgotten: the query itself filters by the logged-in customer, for example `WHERE id = ? AND customer_id = ?`. I search all other addresses for the same pattern, and add automatic tests in which customer A asks for an object of customer B. Whether customers must be informed is decided with data protection.
WHY: Random ids instead of numbers make guessing harder but are not a check. The address may be shared or appear in a log.

## THEORY HARD
A JWT cannot simply be withdrawn. Which options do you have if a user must be locked at once?
ANSWER: I can combine several:
- short life of the access token, so that the gap is only minutes
- withdraw the refresh token, so that no new ones are issued
- a small list of blocked token or user ids that APIs check until the tokens expire
- for critical actions, ask the identity provider or require a fresh login
The choice depends on how much harm is possible within the remaining minutes.
WHY: Asking at each request removes the advantage of a signed token and makes the provider a dependency of every call. Changing the signing key would lock out all users at once and is only for emergencies.

## SCENARIO HARD
50 services call each other with one shared password that has not changed for years. How do you get to a better state without a large interruption?
ANSWER: I make identities part of the platform. Each service gets its own identity, with short-lived certificates or tokens that are renewed automatically, for example through a service mesh or the workload identity of the cloud. The change happens in steps:
- the receivers accept both ways and record who still uses the password
- one service after the other is moved, the most sensitive receivers first
- rules follow: which service may call which
- when the record shows no more use, the password is removed
In between, I change the password at least once, because nobody knows who has it.
WHY: If one switches everything on one day, the forgotten batch job fails. The phase in which both are accepted needs an end date, or it stays for ever.

## CODING MEDIUM
Write a repository query in Spring Data JPA that makes sure a customer can load only their own prescription, and show how the service uses it.
ANSWER: The owner is part of the query, so a foreign prescription is simply not found. The service takes the customer's id from the login and never from the request.
WHY: If the check is a separate `if` after loading, it is easily forgotten in the next method. "Not found" also hides whether the number exists.
EXAMPLE:
```java
interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    Optional<Prescription> findByIdAndCustomerId(Long id, String customerId);
}

@Service
class PrescriptionService {
    private final PrescriptionRepository prescriptions;

    PrescriptionService(PrescriptionRepository prescriptions) {
        this.prescriptions = prescriptions;
    }

    Prescription findOwn(Long id, Authentication login) {
        return prescriptions.findByIdAndCustomerId(id, login.getName())
                .orElseThrow(() -> new NoSuchElementException("No such prescription"));
    }
}
```

# Subtopic: Data protection and secrets

# Lesson

## TEXT Big picture
Data protection makes sure that data stays secret, correct and available, even if somebody gets past the outer protections. Secrets are the special data that opens other doors: passwords, keys and tokens. Many large data losses did not need a clever attack. A backup lay open on the internet, or a key was in the source code. The answer is a chain of simple measures: collect less, encrypt, keep keys apart from data, and change them regularly.

## TEXT Level 1: Basics
You keep important papers in a safe. Three things matter. The safe must be good. The key must not lie on top of it. And papers you no longer need should be shredded, because what does not exist cannot be stolen.

Encryption is the safe, a key management service keeps the key elsewhere, and deletion is the shredder.

Our example is the online pharmacy, which stores prescriptions, addresses and payment details.

## TABLE Key terms
| Term | Meaning | Small example |
| Encryption in transit | Data is unreadable on the way | HTTPS with TLS |
| Encryption at rest | Data is unreadable on the disk | Encrypted database volume |
| Hash | A one-way fingerprint | Stored form of a password |
| Secret | A value that gives access | Database password |
| Key management service | Keeps keys and uses them on request | A cloud KMS or HashiCorp Vault |
| Rotation | Replacing a secret regularly | New password every 30 days |
| Data minimisation | Collecting only what is needed | No date of birth for vitamins |

## CODE First example
A secret does not belong in the code. The first line stays in the history of the repository for ever, even after it is deleted. The second reads the value when the program starts; it comes from outside and is different for each environment.
```java
// Wrong: everyone with the code has the password
String password = "Summer2024!";

// Better: the platform provides it when the program starts
String password = System.getenv("DB_PASSWORD");
```

## STEPS Level 2: Working knowledge
Protecting data in daily work:
1. Sort the data into a few classes, for example public, internal, confidential and health data. Each class has fixed rules.
2. Do not collect what nobody needs, and set a date for deletion.
3. Encrypt all connections with TLS, the internal ones too.
4. Encrypt disks and backups. In the cloud this is usually only a setting.
5. Store passwords only as a slow hash with Argon2id or bcrypt.
6. Keep secrets in a secret store and give each program only its own.
7. Search the code automatically for secrets before it is shared.
8. If a secret has leaked, replace it first and clean up afterwards.

## DIAGRAM Where the secrets come from
Pharmacy service -> Secret store : own identity
Secret store -> Pharmacy service : short-lived password
Pharmacy service -> Database : logs in, TLS
Database -> Encrypted disk : writes
Database -> Encrypted backup : daily
Secret store -> Audit log : who read what

## TEXT Level 3: Advanced
Encryption of the disk protects against a stolen disk, not against a stolen login. The database decrypts for everybody who may ask. If administrators or an injected query must not see health data, encrypt the fields in the application, before they reach the database. The price: the database can no longer search or sort these fields.

Large amounts of data are encrypted with an envelope. Each record or file has its own data key. The data key itself is encrypted with a master key, which never leaves the key management service. To change the master key, you only re-encrypt the small data keys, not terabytes. And to delete a customer safely, you can destroy the customer's data key; the copies in old backups are then unreadable.

Choose authenticated encryption, such as AES-GCM. It also notices when somebody has changed the data. A nonce, the number that is used once, must never repeat with the same key; with GCM, a repetition destroys the protection.

Hashing is not encryption. A hash cannot be turned back, so it suits passwords. A fast hash such as SHA-256 is wrong there, because attackers can try billions of guesses per second. A phone number is not protected by a hash either, since all numbers can be tried.

## CODE Production example
Field encryption with an envelope, as an experienced engineer writes it with Java's own library. It is better than disk encryption alone, because a stolen database copy or a curious administrator sees only unreadable text. The record id is bound to the text as additional data, so nobody can move an encrypted value to another customer.
```java
final class FieldEncryption {
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    private final SecureRandom random = new SecureRandom();

    /** The data key comes from the key management service and is never stored in clear. */
    byte[] encrypt(SecretKey dataKey, String text, String recordId) throws GeneralSecurityException {
        byte[] nonce = new byte[NONCE_BYTES];
        random.nextBytes(nonce); // a new one for each encryption
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, dataKey, new GCMParameterSpec(TAG_BITS, nonce));
        cipher.updateAAD(recordId.getBytes(StandardCharsets.UTF_8));
        byte[] encrypted = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
        return ByteBuffer.allocate(NONCE_BYTES + encrypted.length).put(nonce).put(encrypted).array();
    }

    String decrypt(SecretKey dataKey, byte[] stored, String recordId) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, dataKey, new GCMParameterSpec(TAG_BITS, stored, 0, NONCE_BYTES));
        cipher.updateAAD(recordId.getBytes(StandardCharsets.UTF_8));
        byte[] text = cipher.doFinal(stored, NONCE_BYTES, stored.length - NONCE_BYTES);
        return new String(text, StandardCharsets.UTF_8);
    }
}
```

## TABLE This or that
| Aspect | Hashing | Encryption | Tokenisation | Anonymisation |
| Way back | None | With the key | Through a protected table | None |
| Good for | Passwords | Data you must read again | Card numbers | Statistics |
| Main risk | Guessing simple values | Loss or theft of the key | The table becomes the target | People recognised by combination |
| Choose when | You only compare | You need the content | Others need only a placeholder | The person does not matter |

## TEXT Level 4: Architect
The best protection is not to have the data. If a payment provider handles the card numbers, the pharmacy never sees them, and a large part of the strict rules for card data does not apply to its systems. Look for such simplifications before you plan encryption.

Encryption moves the problem from the data to the keys. Decide who may use them, who may delete them, and how you get them back after a disaster. A lost key means lost data. A person who administers the data should not also administer its keys.

The number of copies decides about the effort. Each export, test database and log is one more place that must be protected and cleaned. Use invented data in test systems. Remove personal data from logs at the source, not afterwards.

The best secret is one that does not exist for long. If programs prove their identity to the platform and get passwords that expire after an hour, a leaked password is soon worthless, and nobody has to organise a yearly change.

## DIAGRAM Data and keys apart
Pharmacy service -> Key service : asks for data key
Key service -> Pharmacy service : key, plain and wrapped
Pharmacy service -> Prescription database : encrypted fields
Prescription database -> Backup in region two : copies
Key service -> Key copy in region two : protected copy
Security team -> Key service : manages keys
Database team -> Prescription database : manages data

## TEXT A design decision
The analysis team wants to work with prescriptions, to see which medicines are ordered together. Option one: a copy of the database. Option two: a copy without names and addresses. Option three: a daily table with counts per pair of medicines and month, without rows for single persons.

The pharmacy takes option three. It answers the question, and there is nothing personal left to protect. Option two looks anonymous but is not: a rare medicine and a postcode can be enough to recognise somebody. If the team had to follow the course of a treatment over time, a protected environment with pseudonyms, few users and a legal check would be needed.

## LIST Common mistakes
- Secrets in the code or in the image. Everyone who has it has the key. Use a secret store and scan the repository.
- Deleting a leaked secret from the code and thinking that is enough. It is in the history and perhaps already copied. Replace it.
- Real customer data in test systems. They are protected worse. Generate data.
- Backups that nobody has ever restored, or that are not encrypted. Practise the restore and check the settings.
- Personal data in logs. It spreads to many tools and people. Remove it before it is written.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Hashing or encryption? | Way back, passwords, slow hash with salt |
| Working | Where do you keep a database password? | Secret store, own identity, rotation, never in code |
| Advanced | Explain envelope encryption | Data key, master key, easy rotation, deletion by key |
| Architect | Protect health data across ten systems | Classes, less data, fewer copies, keys apart, deletion |

## LIST Remember
- Data that you do not have cannot be stolen.
- Disk encryption does not help against a stolen login.
- Keep keys apart from data, with other people.
- Passwords need a slow hash, not encryption.
- Replace leaked secrets first, then clean up.
- Short-lived secrets are better than changed ones.
- Every copy must be protected and deleted.

# Questions

## THEORY EASY
Why are passwords stored as hashes and not encrypted?
ANSWER: Encrypted passwords can be read again by whoever has the key, so one stolen key reveals all of them. A hash has no way back; at login, the entered password is hashed and compared. The hash must be slow and use a random salt per password, for example Argon2id or bcrypt. The salt makes equal passwords look different, and the slowness makes guessing expensive.
WHY: Fast hashes such as SHA-256 are made for files. Graphics cards try billions of them per second, so most human passwords would be found quickly.

## MULTIPLE_CHOICE EASY
A developer notices that a cloud access key was pushed to a public repository ten minutes ago. What comes first?
OPTIONS:
(*) Make the key invalid and create a new one
( ) Delete the file and push again
( ) Rewrite the history of the repository
( ) Make the repository private and wait
ANSWER: Automated programs search public repositories all the time, so the key must be treated as stolen. It is made invalid first. Then the logs are checked for misuse, and only then is the repository cleaned.
WHY: Deleting and rewriting do not help against copies that already exist. The lasting measures are a scan before each push and short-lived access instead of fixed keys.

## THEORY MEDIUM
Against which attacks does encryption at rest help, and against which not?
ANSWER: It helps when somebody gets the storage itself: a stolen disk, an old drive, a copied snapshot without the key. It does not help when somebody comes through the front door: with a stolen database login, by SQL injection or through a faulty API, because the system decrypts for each authorised access. Against those, access rules and encryption of single fields in the application help.
WHY: "Our database is encrypted" is often heard as an answer to every question about data protection. It is a cheap and necessary basis, but it covers only a small part of the threats.

## THEORY HARD
What is envelope encryption, and which problems does it solve?
ANSWER: The data is encrypted with a data key, and the data key with a master key that never leaves the key management service. The encrypted data key is stored next to the data. This solves three problems: large data does not have to travel to the key service; changing the master key means re-encrypting only small data keys; and destroying one data key makes the data of one customer unreadable everywhere, also in backups.
WHY: The key service becomes a critical dependency. Data keys are therefore often kept in memory for a short time, which lowers cost and dependency but leaves them in memory for that time.

## SCENARIO MEDIUM
Developers want a copy of the production database for testing, "because invented data never shows the real errors". How do you react?
ANSWER: The wish is justified, since real data has strange cases and real volume. But a copy with real people would be less protected and seen by more people. I propose a generator that creates data with the same volume and distribution, and collects the strange cases as fixed examples. If that is not enough, names, contacts and free texts are replaced in the production area before anything leaves it. For a rare single error, a developer gets access for a limited time, recorded, in the production environment.
WHY: Simply removing names is often not enough. Free text fields and rare combinations still show who it is.

## THEORY HARD
Why can hashing an email address or phone number not be called anonymisation?
ANSWER: The set of possible values is small or known. An attacker hashes all phone numbers of a country, or a list of known email addresses, and compares. The same value also always gives the same hash, so records about one person can be linked. This is pseudonymisation at most. A secret key in the calculation (HMAC) prevents trying values without the key, but the company with the key can still find the person.
WHY: The difference has legal effects: under the GDPR, pseudonymised data is still personal data, with all duties. Truly anonymous data usually needs sums over sufficiently large groups.

## SCENARIO HARD
A scan finds 300 passwords and keys in the repositories of the company, some of them ten years old. How do you proceed?
ANSWER: I sort by danger: is it still valid, and what does it open? Valid access to production comes first; it is replaced, and the logs are checked for misuse. At the same time I stop new cases, with a check before each push and in the build, because otherwise the list grows again. Then the teams get a simple way: a secret store with an example for their technology. The remaining valid ones follow by a date per team, and invalid ones are marked as done. I report progress as the number of valid secrets, not the number of findings, and nobody is blamed.
WHY: Cleaning the history of all repositories first would take weeks and leave the doors open. If people fear punishment, they stop reporting their own mistakes.

## CODE_OUTPUT MEDIUM
The method `encrypt` uses AES-GCM with a new random nonce for each call and puts the nonce in front of the result. What does this program print?

```java
byte[] a = encryption.encrypt(key, "Aspirin", "record-1");
byte[] b = encryption.encrypt(key, "Aspirin", "record-1");
System.out.println(Arrays.equals(a, b));
System.out.println(a.length);
```
ANSWER: It prints `false` and then `35`. The random nonce makes the two results different although text and key are the same. The length is 12 bytes of nonce, 7 bytes for "Aspirin" and 16 bytes for the tag that proves the text is unchanged.
WHY: That equal texts look different is intended, since otherwise one could see which customers take the same medicine. It also means that the database cannot search for the encrypted value.
