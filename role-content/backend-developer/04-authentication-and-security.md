# Topic: Authentication and Security

# Lesson

## TEXT Big picture
Every backend on the internet is tried by strangers, usually within hours of its start. Most of them are programs that look for known weak points. Security means that the service does what it should also when somebody wants it to do something else. It is not a feature that is added at the end, and not a job only for specialists: most gaps arise in ordinary code, through a missing check or a value that was trusted. A backend developer who knows a few patterns avoids the greater part of them.

## TEXT Level 1: Basics
Think of an office building. At the entrance your pass is checked: who are you? At each door it is decided whether you may enter. Valuables lie in a safe. Letters travel in closed envelopes. And the doorman does not believe everyone who says "I am from the lift company".

These are the subjects of this topic. Our example is a bike rental with customers, support staff and partner hotels.

## TABLE Key terms
| Term | Meaning | In the bike rental |
| Authentication | Who are you? | Login of a customer |
| Authorization | What may you do? | Only your own rentals |
| Secret | A value that opens something | Key of the payment provider |
| Vulnerability | A weak point | Missing check of the owner |
| Attack surface | All that can be reached | Endpoints, admin page |
| Least privilege | Only as many rights as needed | Report user may only read |

## STEPS Level 2: Working knowledge
What to do for each new endpoint:
1. Decide who may call it. Without a decision, it is closed.
2. Check the login, then the right, then the owner of the data.
3. Check the input: type, length, allowed values.
4. Pass values to the database only as parameters.
5. Return only the fields that the caller needs.
6. Write a test in which the wrong person tries it.
7. Record refused accesses, without secrets.

## DIAGRAM Layers of protection
Caller -> TLS : encrypted
TLS -> Rate limit : not too often
Rate limit -> Authentication : who is it?
Authentication -> Authorization : may they?
Authorization -> Input check : is it sensible?
Input check -> Business logic : only now
Business logic -> Database : few rights

## TEXT Level 3: Advanced
No single layer is perfect, so several stand behind each other. If an injection succeeds in spite of everything, a database user without the right to delete limits the damage. This is called defence in depth.

Fail closed. If the service that decides about rights does not answer, the answer is no. Code that catches the exception and goes on opens the door exactly in the disturbance.

Much of your program is not written by you. Libraries, base images and build tools can have holes or be attacked themselves. The OWASP Top 10 of 2025 has a category of its own for failures in the supply chain, in third place. Update regularly and in small steps.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| How do users and services log in? | Authentication |
| Who may do what with which data? | Authorization |
| How do I keep passwords? | Password storage |
| Which holes are typical? | Common vulnerabilities |
| Where do keys and passwords belong? | Secrets management |
| How is the way protected? | Transport security |

## TEXT Level 4: Architect
Begin with the question of what is worth protecting and from whom. A half-hour talk with a drawing of the system, "what could go wrong here?", finds more than many tools. Repeat it for each larger change.

Make the safe way the easy way. If the common template of the company already brings login, checks and headers, nobody has to remember them.

## TEXT A design decision
The company wants logins for customers. Option one: write everything itself. Option two: a library within the service. Option three: an identity provider, run by others or by itself.

The team chooses option three. Reset by email, second factor, passkeys, protection against mass attempts: all that would be months of work with a high risk. The service only checks tokens. For an internal tool with ten users, the existing company login would be enough.

## LIST Common mistakes
- Hiding a button instead of checking on the server. Anyone can call the API directly. Check there.
- Trusting the internal network. One infected computer is enough. Check inside as well.
- Inventing your own encryption. It will be broken. Use proven libraries.
- Postponing updates for a year. Then the jump is huge. Update a little each week.

## LIST Remember
- Closed unless opened on purpose.
- Who, may, owner: always check all three.
- Several layers, because each can fail.
- In doubt, the answer is no.
- Test with the wrong person.
- Use proven parts, not inventions.

# Subtopic: Authentication

# Lesson

## TEXT Big picture
Authentication answers one question: who is calling? It is the basis for everything else, because rights and logs are worthless if the identity is wrong. At first, each application had its own list of names and passwords. Today people have dozens of accounts, services call other services, and passwords are stolen by the million. This is why logins move to central providers, and why something better than a password is taking its place.

## TEXT Level 1: Basics
Think of a festival. At the entrance you show your ticket and identity card once. Then you get a wristband. At each stage only the wristband is looked at, not your identity card again.

The login is the entrance, the session or the token is the wristband. It is valid for a limited time, and whoever finds it can use it. Our example is the app of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Factor | Kind of proof: know, have, be | Password, phone, fingerprint |
| MFA | Two different kinds of proof | Password and app code |
| Session | Memory on the server, id in the cookie | Web page |
| JWT | Signed token with statements | sub, exp, aud |
| OAuth 2.0 | Lets an app act for a user | Calendar access |
| OpenID Connect | Login on top of OAuth | "Sign in with ..." |
| Passkey | Key pair instead of a password | Unlock with a finger |

## CODE First example
The contents of a JWT after decoding. Everyone can read it, so nothing secret belongs inside. The signature, not shown here, proves that it comes from the login service and was not changed.
```json
{
  "iss": "https://login.bikes.example",
  "sub": "4711",
  "aud": "rental-api",
  "scope": "rentals:read rentals:write",
  "iat": 1809331200,
  "exp": 1809332100
}
```

## STEPS Level 2: Working knowledge
Login of the app with OpenID Connect:
1. The app creates a random value, keeps it, and sends its hash along. This is called PKCE.
2. It opens the page of the login service in the browser.
3. The user logs in there. The app never sees the password.
4. The browser returns to the app with a short-lived code.
5. The app exchanges the code, together with the random value from step 1, for tokens.
6. It sends the access token with each request in the Authorization header.
7. The API checks signature, issuer, audience and expiry on each request.
8. When the token expires, the app gets a new one with the refresh token.

## DIAGRAM Login with a code
App -> Browser : opens login page
Browser -> Login service : user logs in
Login service -> Browser : short-lived code
Browser -> App : hands over code
App -> Login service : code and PKCE value
Login service -> App : tokens
App -> Rental API : request with token

## TEXT Level 3: Advanced
Session or token? A session can be ended at once, because the server looks it up each time. A signed token is checked without asking anybody, which suits many services, but it stays valid until it expires. So keep access tokens short, for example 5 to 15 minutes, and make only the refresh token revocable.

Refresh tokens should be exchanged at each use. If an old one turns up again, somebody has copied it, and the whole family of tokens is blocked.

Where does a web page keep tokens? In local storage, any foreign script on the page can read them. A cookie with HttpOnly, Secure and SameSite cannot be read by scripts. A frequent solution is a small backend for the page: it holds the tokens, the browser has only a session cookie.

Checking a JWT has classic traps. The algorithm must be fixed by the server and not taken from the token. The audience must be checked, or a token for the newsletter opens the rental API. And decoding is not checking.

RFC 9700 of January 2025 collects the current security advice for OAuth. Among other things, it advises against the implicit flow and the exchange of user passwords by apps. OAuth 2.1, which combines all this, was still a draft at the end of 2026.

Passkeys solve the root of the problem: the secret key never leaves the device or its keychain, and it works only for the right address. A copied login page gets nothing.

## CODE Production example
The API as a resource server in Spring Security. It is better than a self-written filter: signature, expiry and issuer are checked by the framework, the audience is added, everything not mentioned is closed, and there is no session.
```java
@Configuration
class ApiSecurity {

    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())    // no cookies here, only tokens
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.GET, "/stations/**").permitAll()
                        .requestMatchers("/support/**").hasAuthority("SCOPE_support")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()))
                .build();
    }

    @Bean
    JwtDecoder jwtDecoder() {
        String issuer = "https://login.bikes.example";
        NimbusJwtDecoder decoder = JwtDecoders.fromIssuerLocation(issuer);
        OAuth2TokenValidator<Jwt> audience = new JwtClaimValidator<List<String>>(
                "aud", values -> values != null && values.contains("rental-api"));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer), audience));
        return decoder;
    }
}
```

## TABLE This or that
| Aspect | Session cookie | Access token | API key |
| Who | Person in the browser | App or service | Partner system |
| End at once | Yes | Only by expiry | Yes, by blocking |
| Memory on the server | Yes | No | Yes |
| Special danger | Forged requests (CSRF) | Theft by scripts | Never changed |
| Choose when | One web application | Several APIs, mobile apps | Simple partner access |

## TEXT Level 4: Architect
One login service for all applications is worth a lot: one place for a second factor, for blocking and for logs. It is also the most critical system you have. Plan its failure: tokens that are already issued keep working if the keys for checking are cached.

Services need identities as well. Short-lived certificates or tokens from the platform are better than a password that has stood in a file for three years.

Think of the way back in. Forgotten passwords, lost phones and calls to support are the favourite path of attackers, because they go around the strong login. Protect recovery as well as the login itself.

Choose strength by risk. Renting a bike for two euros needs less than changing the bank account. Ask for a fresh proof only for the second.

## TEXT A design decision
Employees who leave should lose access immediately. The access tokens are valid for 8 hours. Option one: ask the login service on each request. Option two: tokens of 10 minutes. Option three: a list of blocked tokens in all services.

The team chooses option two. Ten minutes are acceptable for the business, and nothing new has to be operated. Option one would make each request depend on the login service. For the few very sensitive endpoints, such as refunds, option one is added.

## LIST Common mistakes
- Only decoding the token. Anyone can write one. Check signature, issuer, audience, expiry.
- Tokens valid for days. A stolen one works for days. Minutes, plus refresh.
- Saying "this email is unknown". It reveals customers. One message for both cases.
- No limit for attempts. Stolen lists are tried out. Limit per account and per address.
- Codes by SMS as the best second factor. Numbers can be taken over. Prefer passkeys or an app.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What are the three factors? | Know, have, be |
| Working | What do you check in a JWT? | Signature, issuer, audience, expiry |
| Advanced | Why PKCE? | A stolen code is useless without the value |
| Architect | How do you end access at once? | Short life, revocable refresh, sensitive checks |

## LIST Remember
- The login proves who, nothing more.
- Access tokens live for minutes.
- Decoding is not checking.
- The server fixes the algorithm.
- Cookies: HttpOnly, Secure, SameSite.
- Recovery must be as strong as the login.

# Questions

## THEORY MEDIUM
Why does the login of a mobile app use PKCE?
ANSWER: The code that comes back through the browser could be caught by another app on the device. With PKCE, the app creates a random value beforehand and sends only its hash with the first request. When exchanging the code, it must present the original value. Whoever has only the code cannot do anything with it. This replaces a fixed client secret, which could not be kept secret in an app anyway.
WHY: Today PKCE is recommended for web applications with a server too, because it also protects against codes that were slipped in.

## THEORY HARD
You use refresh token rotation. How does the server notice that a refresh token was stolen, and what does it do?
ANSWER: At each use, the server issues a new refresh token and marks the old one as used. All tokens from one login form a family. If a used token is presented again, two parties have the same token: the user and the thief. The server cannot know which is which, so it blocks the whole family, and the user must log in again. Exceptions need care: if the answer got lost, an honest client repeats with the old token. A short tolerance of a few seconds helps.
WHY: Without rotation, a stolen refresh token works unnoticed for weeks. With it, the theft shows at the next use by the other side.

## MULTIPLE_CHOICE HARD
An API accepts a token whose signature, issuer and expiry are right. The token was issued for the newsletter service. What was forgotten?
OPTIONS:
( ) Encryption of the token
(*) Checking the audience (`aud`)
( ) A longer key for the signature
( ) Checking the time of issue (`iat`)
ANSWER: The login service signs tokens for all applications with the same key. Only `aud` says for whom a token is meant. Without this check, any other service that receives a token could use it with your API.
WHY: This is especially serious if one of the services belongs to a partner or is badly protected.

## CODE_OUTPUT MEDIUM
What does this Python program print?
```python
import base64, hashlib, hmac, json


def part(data):
    return base64.urlsafe_b64encode(json.dumps(data).encode()).rstrip(b"=")


def sign(body, key):
    return hmac.new(key, body, hashlib.sha256).hexdigest()


key = b"server-key"
body = part({"sub": "7", "role": "customer"})
signature = sign(body, key)

forged = part({"sub": "7", "role": "admin"})
print(hmac.compare_digest(sign(body, key), signature),
      hmac.compare_digest(sign(forged, key), signature))
print(json.loads(base64.urlsafe_b64decode(body + b"=="))["role"])
```
ANSWER: It prints `True False` and `customer`. The changed content does not fit the old signature, so the forgery is noticed. The last line shows that the content can be read by anyone without the key.
WHY: A signature protects against change, not against reading. `compare_digest` takes equally long for each comparison, so that nothing can be learned from the time.

## SCENARIO MEDIUM
In one night, 50,000 login attempts arrive from many addresses, each with a different email address. 300 succeed. What is happening, and what do you do?
ANSWER: This is credential stuffing: lists of emails and passwords stolen elsewhere are tried out. People use the same password several times, so a few hits are normal. At once: block the 300 accounts or end their sessions, demand a new password, inform those affected, and check what was done with the accounts. Then raise the barrier: a limit per address and in total, a check of new passwords against lists of known stolen ones, a second factor or passkeys, an additional proof for unknown devices. An alarm on the share of failed logins shows it earlier next time.
WHY: A limit per account does not help here, because each account is tried only once or twice. Depending on the law, the case must be reported.

## CODING MEDIUM
Write a Java class that limits failed logins: after 5 failures within 15 minutes, further attempts for this account are refused.
ANSWER: For each account, the times of the last failures are kept. Before a check, old entries are removed and the rest are counted. A successful login clears the list. The clock is passed in, so that a test does not have to wait.
WHY: With several servers, the memory belongs in a common store such as Redis, or each server counts for itself. The entries of accounts that never come back must also be cleaned up. And blocking per account lets an attacker lock out others, so a growing delay or an additional proof is often better.
EXAMPLE:
```java
class LoginThrottle {
    private static final int MAX_FAILURES = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private final Map<String, Deque<Instant>> failures = new HashMap<>();
    private final Clock clock;

    LoginThrottle(Clock clock) {
        this.clock = clock;
    }

    synchronized boolean mayTry(String account) {
        Deque<Instant> times = failures.get(account);
        if (times == null) {
            return true;
        }
        Instant limit = clock.instant().minus(WINDOW);
        while (!times.isEmpty() && times.peekFirst().isBefore(limit)) {
            times.removeFirst();
        }
        return times.size() < MAX_FAILURES;
    }

    synchronized void failed(String account) {
        failures.computeIfAbsent(account, a -> new ArrayDeque<>()).addLast(clock.instant());
    }

    synchronized void succeeded(String account) {
        failures.remove(account);
    }
}
```

# Subtopic: Authorization

# Lesson

## TEXT Big picture
Authorization decides what a known caller may do. The login says "this is customer 7", authorization says "customer 7 may see rental 9, but not rental 10". Broken access control stands in first place of the OWASP Top 10, in 2021 as well as in 2025. The reason is simple: a missing check makes no noise. Everything works, all tests are green, and only the wrong person notices that they can see too much.

## TEXT Level 1: Basics
Think of a hotel. The key card proves that you are a guest. It opens the front door, the gym and your room. It does not open the room next door, although you are a perfectly genuine guest.

Two questions are hidden here. What may a guest do in general? And is it their room? The second is forgotten most often. Our example is the API of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Role | A bundle of rights | Support, mechanic |
| Permission | One allowed action | rental:refund |
| RBAC | Rights by role | Support may refund |
| ABAC | Rights by properties | Only in one's own city |
| ReBAC | Rights by relation | Owner of the document |
| IDOR | Foreign data by changing an id | /rentals/10 instead of 9 |
| Default deny | Not allowed unless stated | New endpoint is closed |

## CODE First example
The most important check of all, in one line of SQL. The owner is part of the question. A foreign rental is simply not found, and nobody can forget a later comparison.
```sql
SELECT id, started_at, price_cents
FROM   rental
WHERE  id = :rental_id
AND    customer_id = :logged_in_customer;   -- from the token, never from the request
```

## STEPS Level 2: Working knowledge
Building in rights:
1. Write a table: who, does what, with which data, under which condition.
2. Close everything by default in the framework.
3. Check the general right at the entrance: may this role use this function?
4. Check the relation to the data in the business logic: is it their rental?
5. For lists, filter in the query, not afterwards in the program.
6. Check fields too: a customer may change the phone number, but not the discount.
7. Write a test for each endpoint with a foreign user, and expect 403 or 404.
8. Record sensitive actions: who, what, when, why.

## DIAGRAM From the request to the decision
Request -> Identity : token checked
Identity -> General right : role support?
General right -> Refused : no
General right -> Relation : yes
Relation -> Refused : not their city
Relation -> Action : allowed
Action -> Audit log : who and what

## TEXT Level 3: Advanced
Roles are simple, until the exceptions come. "Support, but only for Hamburg, and only up to 50 euros" leads to roles such as SUPPORT_HAMBURG_50, and soon there are more roles than employees. Then keep the role for the general part and check the rest as a condition.

Do not ask for roles in the code but for permissions: "may refund" instead of "is support". If team leaders may refund tomorrow, only the assignment changes and not the code.

Rights in the token are quick but old. Whoever loses a role keeps it until the token expires. Put stable, coarse things into the token and check fine or changing things where the data is.

With several services there is the danger of the confused deputy. The report service may read everything. If a customer asks it for foreign numbers and it asks the rental service with its own rights, the customer gets them. So pass on the identity of the user, not only that of the service.

With several customers in one database, a second safety net is worthwhile. PostgreSQL can filter rows by a rule itself (row level security), even if a query forgets the condition. Note that owners of the table and superusers bypass it by default.

Do not forget the side doors: exports, search, file links, websockets, background jobs and old versions of the API.

## CODE Production example
A refund with a rule that can be tested without a web server. It is better than an if in the controller: the decision stands in one place, gives a reason for the log, and refuses everything that is not explicitly allowed.
```java
record Employee(long id, String city, Set<String> permissions) {}
record Refund(long rentalId, String city, long amountCents) {}

record Decision(boolean allowed, String reason) {
    static Decision yes() {
        return new Decision(true, "ok");
    }

    static Decision no(String reason) {
        return new Decision(false, reason);
    }
}

final class RefundPolicy {
    private static final long LIMIT_CENTS = 5_000;

    private RefundPolicy() {
    }

    static Decision mayRefund(Employee employee, Refund refund) {
        if (!employee.permissions().contains("rental:refund")) {
            return Decision.no("missing permission rental:refund");
        }
        if (!employee.city().equals(refund.city())) {
            return Decision.no("rental belongs to another city");
        }
        if (refund.amountCents() > LIMIT_CENTS
                && !employee.permissions().contains("rental:refund-high")) {
            return Decision.no("amount above the limit");
        }
        return Decision.yes();
    }
}
```

## TABLE This or that
| Aspect | Roles (RBAC) | Conditions (ABAC) | Relations (ReBAC) |
| Question | Which job? | Which properties? | Which connection? |
| Example | Support may refund | Own city, up to 50 euros | Shared by the owner |
| Easy to explain | Very | Medium | Medium |
| Choose when | Few clear jobs | Limits and circumstances | Sharing, teams, folders |

## TEXT Level 4: Architect
Decide where decisions are made. In the gateway, coarse things: logged in, right application. In the service, everything that needs data. A gateway cannot know who owns rental 9.

Common policy engines take rules out of the code, so that they can be tested and changed in one place. This pays off with many services and languages. For three services, a small library is easier.

Rights must be explainable. Support and auditors ask: why can this person see that? If nobody can answer, there are too many ways to a right.

Plan the removal. Rights are given quickly and rarely taken back. A review every quarter, and rights that expire by themselves, keep order.

## TEXT A design decision
Hotels should see the rentals of their guests. Option one: a role HOTEL and a filter in the program. Option two: the hotel is stored on the rental, and each query contains it. Option three: a separate database per hotel.

The team chooses option two, with a row rule in the database as a safety net. The relation is a fact and belongs in the data. In option one, a single forgotten filter shows foreign guests. Option three would be right if hotels demanded strict separation by contract.

## LIST Common mistakes
- Checking only the login. Everyone sees everything by changing the id. Check the owner.
- Taking the customer number from the request. It can be changed. Take it from the token.
- Filtering a list after loading. Page sizes and totals reveal foreign data. Filter in the query.
- Accepting all fields of an object. A user sets "admin": true. Use a type with allowed fields.
- One role "admin" for everything. Nobody knows who may do what. Split by task.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Authentication or authorization? | Who; may they |
| Working | How do you prevent access to foreign data? | Owner in the query, test with foreign user |
| Advanced | What is a confused deputy? | Service with more rights, pass on identity |
| Architect | Where are rights decided? | Gateway coarse, service fine, explainable |

## LIST Remember
- A login is not a right.
- Closed by default.
- The owner belongs in the query.
- Ask for permissions, not for roles.
- Check lists, exports and fields too.
- Test each endpoint with the wrong user.

# Questions

## THEORY MEDIUM
Why is it better to check permissions in the code than roles?
ANSWER: The code asks "may this person refund?" instead of "is this person support?". The question remains the same if the organisation changes. If team leaders are to refund as well, only the assignment of permissions to roles is changed, without a release. In addition, the code shows directly what it is about, and one can evaluate who may do what.
WHY: With roles in the code, each new role leads to a search for all places with `hasRole`. One is always forgotten.

## MULTIPLE_CHOICE MEDIUM
A user changes `/invoices/81` to `/invoices/82` in the address and sees the invoice of another customer. Which correction is right?
OPTIONS:
( ) Use long random ids instead of consecutive numbers
( ) Hide the address bar in the app
(*) Check in the query who owns the invoice
( ) Encrypt the invoice in the database
ANSWER: The check of the owner is missing. It belongs on the server, best directly in the query, so that a foreign invoice is not even loaded.
WHY: Random ids make guessing harder, but links are shared, stored in histories and written in logs. They are an addition and no replacement for the check.

## CODING MEDIUM
Write a test in Java that makes sure that a customer cannot read a foreign rental.
ANSWER: The test calls the endpoint as customer 8 for a rental that belongs to customer 7, and expects 404. The second test makes sure that the owner does see it; otherwise a broken endpoint that always answers 404 would pass as well.
WHY: Such a pair for each endpoint finds the most frequent security hole. It can be written once as a template and run for all endpoints with an id.
EXAMPLE:
```java
@SpringBootTest
@AutoConfigureMockMvc
class RentalAccessTest {
    @Autowired
    MockMvc mvc;

    @Test
    void anotherCustomerDoesNotSeeTheRental() throws Exception {
        mvc.perform(get("/rentals/9").with(jwt().jwt(token -> token.subject("8"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void theOwnerSeesTheRental() throws Exception {
        mvc.perform(get("/rentals/9").with(jwt().jwt(token -> token.subject("7"))))
                .andExpect(status().isOk());
    }
}
```

## THEORY HARD
What is the confused deputy problem between services, and how do you prevent it?
ANSWER: A service has more rights than its caller and is made to use them for the caller. Example: the report service may read all rentals. A customer asks it for the report of another customer, and it fetches the data with its own identity. To prevent this, the user's identity is passed on, for example by exchanging the token for one that contains user and service, and the service that owns the data checks both. In addition, the report service gets only the rights it needs.
WHY: "The call comes from inside, so it is allowed" is the thought behind it. An internal origin says nothing about who is behind the wish.

## SCENARIO MEDIUM
An endpoint `PATCH /customers/7` takes over all fields of the JSON into the customer object. A tester sends `{"discountPercent": 100}` and it works. How do you solve this in general?
ANSWER: This is called mass assignment. I create an input type that contains only the fields that the customer may change, such as phone and language, and copy these deliberately. Unknown fields are ignored or refused with 400. For support staff there is a separate endpoint or type with more fields and its own right. Then I search for other places where a database object is filled directly from the request, and check in the data whether anybody has used the gap.
WHY: A list of forbidden fields is not enough, because each new column would be open until someone thinks of it. Allow lists fail on the safe side.

## SCENARIO HARD
Your application now serves 40 companies in the same tables. How do you make sure that no company ever sees data of another?
ANSWER: Several layers. Each table gets a `company_id`, required and part of the indexes. It comes from the token and is set in one place per request. A central mechanism adds the condition to each query, so that no developer has to remember it. As a net below, a row rule in the database compares with the value of the current transaction; the application uses a user who is not the owner of the tables. Caches, search indexes, file paths and jobs also carry the company in the key. An automatic test creates two companies and checks each endpoint crosswise. For customers with special demands, I offer their own database.
WHY: The usual leaks do not lie in the main query, but in the cache without a company in the key or in the nightly export.

# Subtopic: Password storage

# Lesson

## TEXT Big picture
A password must never be stored in such a way that anyone can read it, not even you. Databases are stolen, backups are lost, colleagues look where they should not. So only a value is stored that is calculated from the password and cannot be calculated back. With ordinary, fast functions an attacker can try billions of passwords per second. That is why there are special slow functions for passwords, which make trying expensive.

## TEXT Level 1: Basics
Think of a meat grinder. Meat goes in, mince comes out, and nobody can turn it back into a steak. To check whether it was the same piece, you grind another one and compare.

At the login exactly this happens: the entered password goes through the grinder again, and the results are compared. If everyone used the same grinder without anything extra, equal passwords would give equal mince. So a pinch of different spice is added for each user, the salt. Our example is the login of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Hash | One-way value | Cannot be calculated back |
| Salt | Random value per password, not secret | 16 bytes |
| Pepper | Common secret outside the database | In the secret manager |
| Work factor | How expensive one attempt is | Memory and rounds |
| Argon2id | Modern function, needs much memory | First choice |
| bcrypt | Older, widespread function | Limit of 72 bytes |
| Rehash | Renewing with stronger settings | At the next login |

## CODE First example
A stored value of Argon2id. All that is needed for checking stands in it: method, settings, salt and result. So settings can be raised later without old values becoming invalid.
```text
$argon2id$v=19$m=19456,t=2,p=1$c2FsdHNhbHRzYWx0c2FsdA$Vn3k...

argon2id     the method
m=19456      memory in KiB, so 19 MiB
t=2          passes over the memory
p=1          parallel lanes
c2Fsd...     the salt, different for each user
Vn3k...      the result
```

## STEPS Level 2: Working knowledge
Doing it right:
1. Use a known library, never your own mixture.
2. Choose Argon2id. OWASP names at least 19 MiB of memory, 2 passes and 1 lane.
3. Measure on your server: often 100 to 300 ms per check are a good balance.
4. Save the complete text with settings and salt in one column with enough length.
5. Compare with the function of the library, not with equals.
6. At a successful login, check whether the settings are outdated, and if so, save a new value.
7. Never write passwords into logs, also not in errors.
8. Limit attempts, because each check costs computing time.

## DIAGRAM Checking a password
Login -> Find user : email
Find user -> Stored value : salt and settings
Stored value -> Calculate again : with entered password
Calculate again -> Compare : same time always
Compare -> Refused : different
Compare -> Logged in : equal
Logged in -> Rehash : if settings are old

## TEXT Level 3: Advanced
Why not SHA-256? It was built to be fast. A graphics card tries billions of values per second, and human passwords are short and predictable. Argon2 needs a lot of memory for each attempt, and this is exactly what graphics cards do not have for thousands of parallel attempts.

The salt prevents prepared tables and hides equal passwords. It does not make a single weak password stronger. Against this, only the cost per attempt helps, and a check when choosing: compare new passwords with lists of known stolen ones.

bcrypt uses at most 72 bytes; many libraries silently cut off the rest, some refuse. A long sentence with umlauts reaches this sooner than expected. Existing systems with bcrypt are not unsafe because of this, but should have a work factor of at least 10 and a clear limit.

A pepper is an additional secret that is not in the database. If only the database is stolen, the values are worthless. The price: if you lose the pepper, nobody can log in any more, and changing it needs a plan.

Time gives things away. If the user does not exist and you answer immediately, while otherwise 200 ms pass, the attacker learns who is a customer. So calculate with a dummy value also for unknown users.

The current guidelines of NIST advise against forced regular changes without a reason. People then choose Summer2027 after Spring2027. Length and a check against stolen passwords bring more.

## CODE Production example
Checking and renewing in one service. It is better than a simple comparison: unknown users take equally long, and old values are replaced by stronger ones without the user noticing. The delegating encoder recognises the method by a prefix such as {bcrypt}. For Argon2, Spring needs the library Bouncy Castle.
```java
interface Accounts {
    Optional<String> passwordHash(String email);
    void savePasswordHash(String email, String hash);
}

class PasswordLogin {
    private final Accounts accounts;
    private final PasswordEncoder encoder;
    private final String dummyHash;

    PasswordLogin(Accounts accounts) {
        Argon2PasswordEncoder argon2 = new Argon2PasswordEncoder(16, 32, 1, 19_456, 2);
        this.encoder = new DelegatingPasswordEncoder("argon2", Map.of(
                "argon2", argon2,
                "bcrypt", new BCryptPasswordEncoder()));   // old values stay valid
        this.accounts = accounts;
        this.dummyHash = encoder.encode("nobody has this password");
    }

    boolean login(String email, String password) {
        Optional<String> stored = accounts.passwordHash(email);
        boolean matches = encoder.matches(password, stored.orElse(dummyHash));
        if (stored.isEmpty() || !matches) {
            return false;
        }
        if (encoder.upgradeEncoding(stored.get())) {
            accounts.savePasswordHash(email, encoder.encode(password));
        }
        return true;
    }
}
```

## TABLE This or that
| Aspect | SHA-256 | bcrypt | Argon2id |
| Built for | Speed | Passwords | Passwords |
| Needs much memory | No | No | Yes, adjustable |
| Input limit | None | 72 bytes | Practically none |
| Choose when | Files, random tokens | Existing systems | New systems |

## TEXT Level 4: Architect
The best password store is the one you do not have. An identity provider takes over storage, second factor, recovery and the detection of attacks. Passkeys go further: the server keeps only a public key, and stealing it is useless.

If you store passwords yourself, plan the computing power. With 200 ms per check, one core manages five logins per second. At eight in the morning, 100 may come at once. Let this work run in a limited area, so that it does not slow down the other requests.

Random tokens, such as API keys or links for resetting, are a different case. They are long and random, so nobody can guess them. A fast SHA-256 is enough here, and it allows searching by the value.

Prepare for the emergency: how do you find out that the data was stolen, how do you force new passwords, and who informs users and authorities?

## TEXT A design decision
An old system has 400,000 passwords as SHA-1 without salt. Option one: wait until each user logs in, and then renew. Option two: calculate Argon2 over the existing SHA-1 values at once. Option three: reset all passwords.

The team chooses option two, combined with one. All values are protected within a few hours, also those of users who never come back. At the next login, the inner SHA-1 is removed. Option one alone would leave most values unprotected for years. If there were signs of a theft, option three would be necessary.

## LIST Common mistakes
- Encrypting instead of hashing. Whoever has the key has all passwords. Use a one-way function.
- One salt for all. Equal passwords stay visible. One per user; the library does this.
- Sending the password by email. It lies there for years. Send a link with a short life.
- A maximum length of 12 characters. It prevents good passwords. Allow at least 64.
- Logging the whole login request. Passwords stand in plain text in the log. Leave the body out.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Why hash and not encrypt? | One way, no key |
| Working | Which function do you choose? | Argon2id, settings, library |
| Advanced | Why is SHA-256 unsuitable? | Too fast, graphics cards, memory |
| Architect | How do you change an old store? | Wrap at once, renew at login |

## LIST Remember
- Nobody may be able to read passwords.
- Slow on purpose.
- Salt per user, pepper outside the database.
- Settings are stored with the value and raised later.
- Unknown users take equally long.
- Better still: no passwords at all.

# Questions

## THEORY MEDIUM
What is the difference between a salt and a pepper?
ANSWER: The salt is random and different for each password. It is stored openly beside the hash. It makes sure that equal passwords have different values and that prepared tables are useless. The pepper is one secret for all, stored outside the database, for example in a secret manager. It protects if only the database is stolen. A salt is mandatory, a pepper is an addition.
WHY: A lost pepper locks out all users, and changing it is only possible in steps. So it needs a version number and a safe backup.

## MULTIPLE_CHOICE MEDIUM
Why is Argon2id better against attackers with graphics cards than PBKDF2 or SHA-256?
OPTIONS:
(*) Each attempt needs a lot of memory
( ) The result is longer than 256 bits
( ) It uses a secret key that the attacker does not know
( ) It can be calculated only on servers
ANSWER: Graphics cards have thousands of computing units but little memory for each. If an attempt needs 19 MiB, the memory becomes the bottleneck and the advantage shrinks.
WHY: PBKDF2 is slow only through many rounds, which can be done in parallel very well. It is still allowed where certified procedures are demanded.

## CODE_OUTPUT MEDIUM
What does this Python program print?
```python
import hashlib


def slow_hash(password, salt):
    return hashlib.pbkdf2_hmac("sha256", password.encode(), salt, 100_000).hex()


anna = slow_hash("bicycle", b"salt-of-anna")
ben = slow_hash("bicycle", b"salt-of-ben")
print(anna == ben, anna == slow_hash("bicycle", b"salt-of-anna"))
print(hashlib.sha256(b"bicycle").hexdigest() == hashlib.sha256(b"bicycle").hexdigest())
```
ANSWER: It prints `False True` and `True`. The same password gives different values with different salts, but the same value with the same salt, so checking works. Without a salt, both users would have the same value.
WHY: In a stolen table without salts, one sees at a glance which passwords are used often. In practice the salt is random and comes from the library; PBKDF2 is used here only because every Python has it; for new systems, Argon2id is the better choice.

## THEORY HARD
A login takes 200 ms of computing time because of the password function. What danger does this bring, and how do you deal with it?
ANSWER: The attacker can use the cost against you: a few hundred requests with invented passwords per second occupy all cores. So limits come first, per address and per account, before anything is calculated. The number of calculations at the same time is limited, for example with a semaphore; whoever does not get a place gets a 503 or 429 quickly. A maximum length of the password, such as 128 characters, prevents huge inputs. And login should run separately from the other functions, so that rentals work even when the login is overloaded.
WHY: Lowering the work factor would be the wrong reaction. The cost is the protection; one must only decide who may cause it.

## SCENARIO MEDIUM
In a code review you see: `log.info("Login failed for {} with {}", email, password)`. The line has been in production for two weeks. What do you do?
ANSWER: Mistyped passwords are nearly the right ones, and often they belong to another account of the user. So this is an incident. I remove the line at once and release it. Then I find out where the logs went: central log system, backups, a provider, exports; and who had access. The affected entries are deleted, as far as possible. Security and data protection officers decide whether users must be informed and passwords reset. For the future: a filter that masks fields such as password, a rule in the build, and a type for secrets whose `toString` shows nothing.
WHY: Logs are read by more people than the database and are kept longer. Blaming the author does not help; the template must make it impossible.

## CODING HARD
Users should be able to reset a password with a link by email. Write the Java part that creates and checks the token.
ANSWER: The token consists of 32 random bytes from `SecureRandom`. Only its SHA-256 value is stored, together with the user and an expiry. Redeeming deletes the row in the same step in which it is read, so that it works only once. A fast hash is enough, because the token cannot be guessed.
WHY: If the database is stolen, the stored values open nothing. The endpoint should always give the same answer, whether the address exists or not. After the reset, all sessions of the user are ended.
EXAMPLE:
```java
class PasswordReset {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final JdbcTemplate jdbc;

    PasswordReset(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    String createToken(long userId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        jdbc.update("""
                INSERT INTO password_reset (token_hash, user_id, expires_at)
                VALUES (?, ?, now() + interval '30 minutes')
                """, sha256(token), userId);
        return token;                                 // only goes into the email
    }

    Optional<Long> redeem(String token) {
        return jdbc.query("""
                DELETE FROM password_reset
                WHERE  token_hash = ? AND expires_at > now()
                RETURNING user_id
                """, (row, n) -> row.getLong(1), sha256(token)).stream().findFirst();
    }

    private static String sha256(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);       // every JVM has SHA-256
        }
    }
}
```

# Subtopic: Common vulnerabilities

# Lesson

## TEXT Big picture
Most successful attacks use no secret tricks but well-known holes. They repeat in every language and every decade: input is treated as a command, a check is missing, a default setting is left open. The OWASP Top 10 is the best-known list of these risks for web applications; the current edition is from 2025. Those who know the patterns see them in the code review, and that is far cheaper than after an attack.

## TEXT Level 1: Basics
Think of a note on the fridge: "Please buy: ___". Somebody writes in: "milk. And give the bearer of this note 50 euros." If the reader follows everything on the note, they mistake content for an instruction.

This is the pattern of injection. The other large pattern is the back door that nobody locked. Our example is the API of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| Injection | Input becomes a command | ' OR 1=1 in SQL |
| XSS | Foreign script runs in the page | Script in a comment |
| CSRF | Foreign page uses your login | Hidden form |
| SSRF | Server calls an address of the attacker's choice | Internal admin page |
| Path traversal | Leaving the folder | ../../etc/passwd |
| Supply chain | Danger through libraries and tools | Infected package |
| CVE | Number of a known hole | CVE-2021-44228 |

## CODE First example
The oldest example. In the first version the input is part of the command, so an attacker gets all customers. In the second, it is only a value, whatever it contains.
```java
// input: ' OR '1'='1
String bad = "SELECT * FROM customer WHERE email = '" + email + "'";
// becomes: SELECT * FROM customer WHERE email = '' OR '1'='1'

List<String> names = jdbc.queryForList(
        "SELECT name FROM customer WHERE email = ?", String.class, email);
```

## STEPS Level 2: Working knowledge
Defence in daily work:
1. Never build a command by joining text: SQL, shell, HTML, file paths, LDAP.
2. Use the safe form: parameters, a list of arguments, templates that escape by themselves.
3. Check input against what is allowed, not against what is forbidden.
4. Check rights and ownership at each endpoint.
5. Give errors without internal details.
6. Switch off what you do not need: test pages, default users, listing of folders.
7. Let a tool report outdated libraries at every build, and update.
8. In code reviews, ask: where does this value come from, and what can it do at worst?

## DIAGRAM Where input becomes dangerous
User input -> SQL text : SQL injection
User input -> HTML page : XSS
User input -> Address to call : SSRF
User input -> File path : path traversal
User input -> Object fields : mass assignment
User input -> Shell command : command injection

## TEXT Level 3: Advanced
SSRF is underestimated. A function such as "fetch the picture from this address" lets the server call internal systems that nobody can reach from outside, for example the metadata service of the cloud, which gives out keys. A check of the text is not enough: names can point to internal addresses, and redirects lead further. Allow only known targets, check the address after the name is resolved, do not follow redirects, and send the traffic through a proxy that cannot reach the internal network.

CSRF only concerns credentials that the browser sends by itself, that is, cookies. With SameSite and a token in the form the attack is prevented. An API with a token in the header does not have this problem.

XSS is prevented by escaping at the output, in the right form for the place: HTML, attribute, script or address. Modern frameworks do it by themselves until somebody uses the way around it. A content security policy is the second net.

Deserialisation of foreign data into arbitrary classes can execute code. Take plain data formats with fixed types.

Race conditions are security holes too: redeeming a voucher twice at the same moment.

Errors are a category of their own since 2025: what happens if something unexpected occurs? If a check throws an exception and the program goes on, the door is open.

## CODE Production example
A safe download of files that users have uploaded. It is better than removing ".." from the text, because there are too many spellings. The path is resolved first and then compared with the allowed folder; the file name for the user is separate from the name on the disk.
```java
class ReceiptFiles {
    private final Path folder;

    ReceiptFiles(Path folder) throws IOException {
        this.folder = folder.toRealPath();
    }

    byte[] read(String name) throws IOException {
        Path wanted;
        try {
            wanted = folder.resolve(name).toRealPath();   // follows links and ..
        } catch (IOException | InvalidPathException e) {
            throw new NoSuchElementException("No such receipt");
        }
        if (!wanted.startsWith(folder) || !Files.isRegularFile(wanted)) {
            throw new NoSuchElementException("No such receipt");
        }
        return Files.readAllBytes(wanted);
    }
}
```

## TABLE This or that
| Attack | Who is deceived | Main defence |
| SQL injection | Database | Parameters |
| XSS | Browser of another user | Escaping at the output |
| CSRF | Server, by a genuine login | SameSite, token |
| SSRF | Server, as a messenger | Allowed targets, network limits |
| Choose first | Defences that work for all places | Not single repairs |

## TEXT Level 4: Architect
Whole classes of errors can be abolished. If the common library knows only parameterised queries, there is no SQL injection. If templates always escape, there is hardly any XSS. This is worth more than ten training courses.

Combine tools, because each sees something different: checks of the source code, of libraries, of images, of the running application. But a tool that reports 2,000 things is ignored. Begin with few rules that are really right, and let them stop the build.

Know what you use. A list of the parts of each release (SBOM) answers in minutes whether you are affected when the next hole in a logging library becomes known. In December 2021, many companies searched for weeks.

Make reporting easy. A page with a contact address for people who find holes, and a friendly answer, costs little.

## TEXT A design decision
Partners want to give an address to which we send events (webhook). This is exactly SSRF by design. Option one: check the address by a pattern. Option two: send from a separate network area without access to internal systems. Option three: only let partners fetch the events.

The team chooses option two, and also checks the resolved address and allows only HTTPS. The pattern alone can be bypassed. In a separate area, even a successful trick reaches nothing. Option three would be the simplest and is offered as an alternative.

## LIST Common mistakes
- Blocking forbidden words. There is always another spelling. Allow lists and parameters.
- Checking only in the browser. The API is called directly. Check on the server.
- Escaping when storing. Data is damaged and still wrong elsewhere. Escape at the output.
- Detailed errors for everybody. Tables and versions become visible. Details only in the log.
- Never updating libraries. Known holes stay open. Small updates every week.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is SQL injection? | Input as command, parameters |
| Working | XSS or CSRF? | Script in the page; use of a login |
| Advanced | How do you prevent SSRF? | Allowed targets, resolved address, network |
| Architect | How do you make a company safer? | Abolish classes, templates, SBOM |

## LIST Remember
- Input is never a command.
- Allow what is known, refuse the rest.
- Escape at the output, for the right place.
- The server is also a target as a messenger.
- An error must close the door.
- Update a little, often.

# Questions

## THEORY MEDIUM
What is the difference between XSS and CSRF?
ANSWER: With XSS, a foreign script gets into your page and runs there with all rights of the user, for example through a comment that is not escaped. With CSRF, no script runs in your page: a foreign page makes the browser send a request to you, and the browser adds the cookie by itself. Against XSS, escaping and a content security policy help; against CSRF, SameSite cookies and a token that the foreign page does not know.
WHY: XSS breaks the defence against CSRF, because the script can read the token in the page. So XSS is the more serious of the two.

## MULTIPLE_CHOICE HARD
A service loads preview pictures from an address that users enter. It refuses addresses with `localhost` and `127.0.0.1`. Why is this not enough?
OPTIONS:
( ) Pictures may be larger than expected
( ) Users could enter HTTP instead of HTTPS
( ) The browser blocks pictures from other servers because of CORS
(*) A harmless-looking name can point to an internal address
ANSWER: The attacker registers a name that points to `10.0.0.5` or to the metadata address `169.254.169.254`, or answers with a redirect. The text looks harmless.
WHY: What matters is the address to which the connection is really made. In addition, the service should run in a network from which internal systems cannot be reached.

## CODING MEDIUM
Write a Java method that checks whether a host name entered by a user points only to public addresses.
ANSWER: The name is resolved, and each address found is checked. A single internal one is enough to refuse. An unknown name leads to a refusal as well.
WHY: This is one layer and not the whole protection. Between the check and the call, the name can point somewhere else. So the connection should go to exactly the checked address, or through a proxy that enforces the rule. Carrier networks (`100.64.0.0/10`) and the IPv6 range `fc00::/7` are not recognised by the methods of Java and are checked separately here.
EXAMPLE:
```java
static boolean isPublicHost(String host) {
    try {
        for (InetAddress address : InetAddress.getAllByName(host)) {
            byte[] b = address.getAddress();
            boolean carrier = b.length == 4 && (b[0] & 0xff) == 100 && (b[1] & 0xc0) == 64;
            boolean uniqueLocal = b.length == 16 && (b[0] & 0xfe) == 0xfc;
            if (address.isLoopbackAddress() || address.isAnyLocalAddress()
                    || address.isLinkLocalAddress() || address.isSiteLocalAddress()
                    || address.isMulticastAddress() || carrier || uniqueLocal) {
                return false;
            }
        }
        return true;
    } catch (UnknownHostException e) {
        return false;
    }
}
```

## CODE_OUTPUT MEDIUM
What does this Python program print?
```python
import sqlite3

db = sqlite3.connect(":memory:")
db.executescript("""
CREATE TABLE customer (email TEXT, name TEXT);
INSERT INTO customer VALUES ('a@x.example', 'Anna'), ('b@x.example', 'Ben');
""")
value = "nobody' OR '1'='1"

joined = db.execute(f"SELECT name FROM customer WHERE email = '{value}'").fetchall()
safe = db.execute("SELECT name FROM customer WHERE email = ?", (value,)).fetchall()
print(len(joined), len(safe))
```
ANSWER: It prints `2 0`. In the first query, the input ends the text and adds a condition that is always true, so all customers are returned. In the second, the database looks for a customer with this strange email address and finds none.
WHY: The program does not report any error in either case. That is why injection is found by code review and tools, not by watching.

## SCENARIO MEDIUM
On Friday at 4 pm, a critical hole in a widespread logging library becomes known, and attacks are already under way. How do you proceed?
ANSWER: First find out whether and where we are affected: search the lists of parts of all services, also indirect dependencies, images and purchased products. Then order by reachability: services that take input from the internet come first. As an immediate measure, the setting recommended by the manufacturer or a rule at the entrance, knowing that this can be bypassed. Then update, test, release, first the most exposed. In parallel, look in the logs for signs of attacks since the hole became known, and change keys if there is a suspicion. One person coordinates and informs. Afterwards: how long did it take to know where the library is used?
WHY: The most time is lost with the question "do we have it?". A list of parts per release, created automatically, turns days into minutes.

## THEORY HARD
A voucher should be redeemable once. The code reads the voucher, checks `used = false`, gives the credit and sets `used = true`. Why is this a security problem?
ANSWER: An attacker sends 50 requests at the same moment. Several read `used = false` before the first one writes, and each gives credit. It is a race condition that is exploited on purpose. It is solved by one step in the database: `UPDATE voucher SET used = true WHERE code = ? AND used = false`, and credit is given only if exactly one row was changed, in the same transaction.
WHY: In normal use this error practically never appears, so it does not show up in tests. Everything that has a value and may be done once deserves this look: vouchers, withdrawals, votes, invitations.

# Subtopic: Secrets management

# Lesson

## TEXT Big picture
Secrets are values that open something: passwords of databases, API keys, private keys. Secrets management means knowing where they are, who can use them, and being able to change them at any time. In small projects they stand in a file or even in the code. From there they get into Git, into chats, onto laptops and into images, and nobody knows any more how many copies there are. A leaked key is one of the shortest ways into a company.

## TEXT Level 1: Basics
Think of the keys of a school. If each teacher has a copy made at will, nobody can say who can get in, and after a loss all locks must be changed. With a key cabinet, one signs, gets the key for the day, and brings it back.

The secret manager is this cabinet. Even better is a lock that gives each person their own code for one hour. Our example is a rental service that needs a database and a payment provider.

## TABLE Key terms
| Term | Meaning | Small example |
| Secret manager | Protected store with rights and log | Vault, cloud service |
| Rotation | Changing regularly or after a leak | New password each month |
| Static secret | Valid until changed | API key |
| Dynamic secret | Created on request, expires | Database user for 1 hour |
| Workload identity | The platform vouches for the service | Without a stored key |
| Envelope encryption | A key protects other keys | Master key in the KMS |
| Secret scanning | Search for keys in the code | Check before the commit |

## CODE First example
Three ways to a database password. The first one is in Git for ever. The second is better, but the value must still come from somewhere. In the third, the platform mounts it as a file that can be changed while the program is running.
```yaml
# 1. never: in the code or in a checked-in file
password: "summer2027"

# 2. from the environment
password: ${DB_PASSWORD}

# 3. from a mounted folder (Spring Boot reads one file per property)
spring:
  config:
    import: "configtree:/run/secrets/"
```

## STEPS Level 2: Working knowledge
Order in five steps:
1. Search: go through code, history, build system, wiki and chats with a scanner.
2. Move all secrets into one manager, and give each an owner.
3. Give each service only the ones it needs, and separate ones for test and production.
4. Prevent new leaks: a scanner before the commit and on the server.
5. Practise changing: once per quarter in normal operation, not first in an emergency.

If a secret has leaked:
6. Block or change it first, then clean up.
7. Check in the logs whether it was used.

## DIAGRAM A service gets its password
Platform -> Rental service : proves its identity
Rental service -> Secret manager : asks with identity
Secret manager -> Database : creates user, 1 hour
Secret manager -> Rental service : name and password
Rental service -> Database : connects
Secret manager -> Audit log : who, when, what

## TEXT Level 3: Advanced
Deleting the line in Git does not help. The history still contains it, and so do all copies. Bots find published keys within minutes. The only right first reaction is to make the key invalid.

Changing without interruption needs two valid values at the same time. Create the new one, distribute it, check that nobody uses the old one any more, then delete it. Systems that know only one password need a trick: two users who are used alternately.

The first secret is the difficult one: how does the service prove itself to the secret manager? If it needs a password for that, the problem has only moved. Platforms solve it with their own identity: the cloud or Kubernetes confirms with a short-lived signed token which service is running here. So no key has to be stored at all.

Environment variables are common but have weak points: they appear in error reports, are passed on to child processes, and cannot be changed while running. Files in memory are a bit better.

Kubernetes Secrets are only encoded in Base64 by default, not encrypted. Everyone who may read them in the namespace sees the plain text. Encrypt the store of the cluster, limit the rights, and do not put the files into Git without encryption.

Build systems are an attractive target because they hold keys for everything. Use short-lived identities there as well instead of stored cloud keys.

## CODE Production example
A database connection whose password can change while the program is running. It is better than a value read once at the start: a new connection always takes the current password from the mounted file, and the pool, which sits on top of this class, replaces old connections step by step. The type prevents it from landing in a log.
```java
record Secret(String value) {
    @Override
    public String toString() {
        return "***";                                  // safe in logs and errors
    }
}

class RotatingPasswordDataSource extends DelegatingDataSource {
    private final String user;
    private final Path passwordFile;

    RotatingPasswordDataSource(DataSource target, String user, Path passwordFile) {
        super(target);
        this.user = user;
        this.passwordFile = passwordFile;
    }

    @Override
    public Connection getConnection() throws SQLException {
        return super.getConnection(user, password().value());
    }

    private Secret password() throws SQLException {
        try {
            return new Secret(Files.readString(passwordFile).strip());
        } catch (IOException e) {
            throw new SQLException("Password file cannot be read", e);
        }
    }
}
```

## TABLE This or that
| Aspect | Environment variable | Secret manager | Workload identity |
| Effort | Very small | Medium | Medium, once |
| Log of use | No | Yes | Yes |
| Change while running | No | Yes | Happens by itself |
| Choose when | Local development | Keys of foreign services | Within one cloud |

## TEXT Level 4: Architect
The aim is not to manage secrets better, but to have fewer. Each static key that is replaced by an identity can no longer be stolen, forgotten or expire on a Sunday.

The secret manager becomes a system on which everything depends. If it fails, no service can start. Plan several instances, a cache in the services, and a tested recovery, including the question of who keeps the master keys.

Make a list: which secrets exist, who is the owner, when were they last changed, what happens on loss? Most companies are surprised at the first attempt.

People also need access in emergencies. A sealed way with two persons, automatic expiry and a loud message is better than an admin password that eight people know.

## TEXT A design decision
Twelve services use the same database user, whose password has not been changed for four years. Option one: change it now. Option two: one user per service, each with its own password in the manager. Option three: dynamic users for one hour.

The team chooses option two first. Changing it now would hit twelve services at once, and nobody knows all the places. With separate users, one can see who does what, limit rights, and change one at a time. When this works, option three follows for the most important services.

## LIST Common mistakes
- Deleting the key from the code and thinking that is enough. The history has it. Make it invalid.
- The same secrets in test and production. The weaker environment opens the stronger one. Separate them.
- Passing on keys in the chat. They stay there. Use a one-time link or the manager.
- Taking Base64 for encryption. Anyone can read it. Encrypt and limit rights.
- Building secrets into the image. Everyone who loads it has them. Give them at the start.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Where do secrets belong? | Not in the code; manager with rights |
| Working | A key is in Git. What now? | Make invalid first, check use, clean up |
| Advanced | How does a service prove itself to the manager? | Identity of the platform, short-lived |
| Architect | How do you reduce the risk? | Fewer static secrets, owners, practice |

## LIST Remember
- In Git means leaked.
- First make invalid, then clean up.
- One secret per service and environment.
- Changing needs two valid values for a while.
- Identity is better than a stored key.
- What is never practised does not work.

# Questions

## THEORY MEDIUM
Why is it not enough to remove a leaked key from the code with a new commit?
ANSWER: The old version stays in the history and in every copy: on laptops, in the build system, in forks, in caches. On public platforms, bots find keys within minutes. So the key must first be made invalid at the provider and replaced. Then I check in its logs whether anyone used it. Rewriting the history can follow, but it is tidying up and not protection.
WHY: The order is decisive. Many first spend an hour cleaning Git while the key still works.

## MULTIPLE_CHOICE MEDIUM
A colleague says: "The password is safe in the Kubernetes Secret, it is encrypted there." You see `c3VtbWVyMjAyNw==`. What is right?
OPTIONS:
( ) It is encrypted, and only the cluster has the key to read it again
(*) It is only encoded; everyone with read access can recover it
( ) It is a hash and cannot be calculated back
( ) It is safe as long as the file is checked into Git
ANSWER: Base64 is a way of writing and no protection. `base64 -d` returns the text. Whether the cluster encrypts its store depends on its configuration and does not change what a person with read access sees.
WHY: Rights within the namespace are what counts. Anyone who may start a pod there can also mount the secret.

## THEORY HARD
How do you change the password of a database without interrupting the service, if the user can have only one password?
ANSWER: With two users, for example `rental_a` and `rental_b`, who have the same rights through a common role. The service uses a. To change, I give b a new password, distribute b as the new access, and wait until all instances have replaced their connections; the database shows who is connected as a. Then a gets a new random password or is blocked. Next time it goes the other way round. The connections in the pool need a maximum lifetime, or old ones stay open for days.
WHY: Existing connections usually survive a change of the password, so the mistake shows only at the next restart. A check of the open sessions prevents this surprise.

## CODE_OUTPUT MEDIUM
What does this Java program print?
```java
import java.util.Map;

public class Masking {
    record Secret(String value) {
        @Override
        public String toString() {
            return "***";
        }
    }

    record Config(String url, Secret password) {}

    public static void main(String[] args) {
        Config config = new Config("db:5432", new Secret("summer2027"));
        System.out.println(config);
        System.out.println(Map.of("pw", config.password()));
        System.out.println(config.password().value().length());
    }
}
```
ANSWER: It prints `Config[url=db:5432, password=***]`, then `{pw=***}` and then `10`. Records and collections call `toString` of their parts, so the value stays hidden. It appears only where somebody calls `value()` on purpose.
WHY: Most secrets get into logs because a whole object is printed. A separate type prevents this without anyone having to remember. For JSON output, a rule for the serializer is needed as well.

## SCENARIO MEDIUM
A new developer needs access to the test database and asks in the group chat. A colleague writes the password there. How do you react, and what do you change?
ANSWER: Friendly, without blame: the way was simply the shortest. I change the password, because the chat is stored and many can read it, and check that the test database contains no real customer data. Then I make the right way shorter: access through the company login with a role for developers, no shared password at all. A script sets up the local environment and fetches what is needed from the manager. In the introduction for new people, there is one line about where secrets come from.
WHY: Rules that are more laborious than the wrong way lose. The question "why was the chat easier?" brings more than a reminder.

## SCENARIO HARD
The build system of your company has been broken into. It has stored keys for the cloud, the image registry, the package store and five databases. What do you do?
ANSWER: I assume that all are known. At once: stop the build system, block all its keys, the most powerful ones first, that is, the cloud. Get external help and security on board, save traces before anything is deleted. Then check: what was done with the keys since the earliest possible time? New users, changed rights, downloaded data, and above all: were images or packages changed? What was built in this time must not be trusted, and is built again from checked sources in a new environment. Afterwards: no stored cloud keys but short-lived identities per build, separate rights for building and releasing, signed images, databases not reachable from the build.
WHY: A build system can do nearly everything that production can, but is often protected like a tool for developers. The most dangerous damage is a changed release, not a read database.

# Subtopic: Transport security

# Lesson

## TEXT Big picture
Transport security protects data on its way through the network. The most important procedure is TLS; with it, HTTP becomes HTTPS. It gives three guarantees: nobody can read along, nobody can change anything unnoticed, and you are really talking to the server whose name you entered. In the early web, passwords ran openly through every café and every provider. Today unencrypted traffic is the exception, and browsers warn about it.

## TEXT Level 1: Basics
Think of two people who want to exchange secret letters but have never met. First one shows an identity card that a trusted office has issued. Then they agree on a secret language for this one conversation. From then on, everyone may see the envelopes, but nobody understands the content.

The identity card is the certificate, the office is the certificate authority, the agreement is the handshake. Our example is the traffic between app, API and services of a bike rental.

## TABLE Key terms
| Term | Meaning | Small example |
| TLS | Protocol for a protected connection | Versions 1.2 and 1.3 |
| Certificate | Binds a name to a public key | api.bikes.example |
| Certificate authority | Confirms certificates | Let's Encrypt |
| Chain | From the certificate to a known root | Server, intermediate, root |
| Handshake | Agreeing on keys | One round trip in 1.3 |
| mTLS | Both sides show a certificate | Service to service |
| HSTS | Browser uses only HTTPS from now on | Header with a duration |

## CODE First example
Looking at a certificate from the command line: whom does it belong to, who issued it, and how long is it valid? The first command is the quickest check when "the connection is not secure" is reported.
```bash
openssl s_client -connect api.bikes.example:443 \
    -servername api.bikes.example </dev/null 2>/dev/null \
  | openssl x509 -noout -subject -issuer -dates

# does the server still accept an old version? This should fail:
openssl s_client -connect api.bikes.example:443 -tls1_1 </dev/null
```

## STEPS Level 2: Working knowledge
What belongs to a clean setup:
1. Offer only TLS 1.2 and 1.3. Older versions are broken.
2. Get certificates automatically and renew them automatically.
3. Deliver the complete chain, with the intermediate certificate.
4. Redirect HTTP to HTTPS, and set HSTS when everything works.
5. Mark cookies as Secure.
6. Encrypt inside as well: to the database, to the cache, between services.
7. Watch the expiry of all certificates, and raise an alarm in good time.
8. Never switch off the check in the client, also not "only for the test".

## DIAGRAM The handshake of TLS 1.3
App -> Server : hello, key part
Server -> App : key part, certificate
App -> Certificate check : name, date, chain
Certificate check -> Broken off : does not fit
Certificate check -> Protected data : fits
Protected data -> Server : encrypted

## TEXT Level 3: Advanced
The slow part is the asymmetric cryptography of the handshake. After that, a common key is used, and encryption costs hardly anything. So it pays to keep connections open. A resumed connection in TLS 1.3 can even send data at once (0-RTT), but this data can be replayed by an attacker; allow it only for safe requests.

Forward secrecy means that a key stolen later does not open old recordings. In 1.3 it is always there, because each connection uses fresh keys.

What does the client check? The name must match, the date must be valid, and the chain must lead to a known root. "Works in the browser, not in Java" is often a missing intermediate certificate: browsers fetch it themselves, many programs do not.

Lifetimes are getting shorter. Since 15 March 2026, public certificates may be valid for at most 200 days, from March 2027 for 100 days, and from March 2029 for 47 days. Renewing by hand is no longer feasible with that.

TLS usually ends at the load balancer. After that, traffic runs openly through your network unless you encrypt again. Whoever sits there can read passwords.

TLS hides the content, but not that you are talking to somebody. The name of the server is visible at the beginning of the connection in most cases.

And it protects only the way. If the server is broken into or the user gives data to a copied page with a valid certificate, TLS does not help.

## CODE Production example
A client that connects to a partner with its own certificate authority and shows its own certificate. It is better than the often copied "trust everything", because exactly one authority is accepted and the check of the name remains switched on.
```java
final class PartnerTls {
    private PartnerTls() {
    }

    static HttpClient client(Path trustFile, Path keyFile, char[] password)
            throws GeneralSecurityException, IOException {
        TrustManagerFactory trust = TrustManagerFactory.getInstance(
                TrustManagerFactory.getDefaultAlgorithm());
        trust.init(KeyStore.getInstance(trustFile.toFile(), password));   // only this CA

        KeyManagerFactory keys = KeyManagerFactory.getInstance(
                KeyManagerFactory.getDefaultAlgorithm());
        keys.init(KeyStore.getInstance(keyFile.toFile(), password), password);

        SSLContext tls = SSLContext.getInstance("TLS");
        tls.init(keys.getKeyManagers(), trust.getTrustManagers(), null);

        SSLParameters versions = new SSLParameters();
        versions.setProtocols(new String[] {"TLSv1.3", "TLSv1.2"});

        return HttpClient.newBuilder()
                .sslContext(tls)
                .sslParameters(versions)
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }
}
```

## TABLE This or that
| Aspect | TLS | mTLS | VPN or private network |
| Who shows proof | Server | Both | The device or network |
| Protects between services | The way | Way and identity | Only from outside |
| Effort | Small, automatic | Certificates for all | Medium |
| Choose when | Always | Services, partners | In addition, not instead |

## TEXT Level 4: Architect
"Inside we do not need encryption" assumes that no attacker ever gets in. The idea of zero trust turns this round: each connection is checked, no matter where it comes from. Between services this usually means mTLS, provided by a service mesh or the platform, so that not every team has to deal with certificates.

Expired certificates are among the most embarrassing causes of outages, because the date was known. Automate the renewal, but watch the result from outside, independently of the automation: how many days does the certificate that is really delivered still have?

Decide where TLS ends, and write it down. Each place that opens the traffic can read everything and needs the same protection as the service itself.

Think of long-lived data. What is recorded today could be decrypted by quantum computers one day. Large browsers and providers therefore already use key exchanges that combine old and new procedures. For you it means above all: keep libraries up to date, so that such procedures can be switched on.

## TEXT A design decision
Twenty services communicate without encryption in the cluster. An audit demands protection. Option one: each team configures TLS itself. Option two: a service mesh that provides mTLS. Option three: encryption at network level between the machines.

The team chooses option three now and examines option two. The network plugin can encrypt without any change to the services, and it meets the demand within a week. But it does not prove which service is calling. As soon as rules such as "only the rental service may call payment" are needed, the mesh is worth its effort.

## LIST Common mistakes
- Switching off the check of the certificate. Anyone can sit in between. Add the right authority.
- Renewing by hand with a reminder. The person is on holiday. Automate and watch.
- Forgetting the intermediate certificate. Some clients fail. Check with openssl.
- HSTS with a long duration on the first day. An error locks users out. Begin with minutes.
- Thinking the lock means a trustworthy page. Fraudsters have certificates too. It only protects the way.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does TLS protect? | Reading, changing, identity of the server |
| Working | What does the client check? | Name, date, chain |
| Advanced | What is forward secrecy? | Fresh keys, old recordings stay closed |
| Architect | Do we need TLS inside? | Assume attackers inside, mTLS, mesh |

## LIST Remember
- Only TLS 1.2 and 1.3.
- Check name, date and chain.
- Never switch off the check.
- Renew automatically, watch from outside.
- Encrypt inside as well.
- TLS protects the way, not the ends.

# Questions

## THEORY MEDIUM
Which steps does a client take to check the certificate of a server?
ANSWER: It checks whether the name in the certificate matches the name called, whether today lies within the period of validity, and whether the chain of signatures leads through the intermediate certificates to a root it trusts. The server also proves during the handshake that it has the private key that belongs to the certificate. Depending on the client, there is a check for revocation. If one step fails, the connection is broken off before data is sent.
WHY: Many errors in practice can be assigned to one of these points: wrong name, expired, missing intermediate certificate, unknown internal authority.

## MULTIPLE_CHOICE MEDIUM
A call works in the browser, but the Java service reports `unable to find valid certification path`. The certificate is valid and from a public authority. What is the most likely cause?
OPTIONS:
( ) Java does not support TLS 1.3
( ) The browser has switched off the check
(*) The server does not deliver the intermediate certificate
( ) The Java service needs the private key of the server as well
ANSWER: The chain has a gap between the certificate of the server and the known root. Browsers often have the intermediate certificate stored or load it. Java does not do this by default.
WHY: The right correction is on the server: deliver the complete chain. Importing the certificate into the client works only until it is renewed.

## SCENARIO MEDIUM
On Sunday morning, nothing works: the certificate of the API expired at midnight. How do you react, and how do you make sure it never happens again?
ANSWER: First issue a new certificate and install it, then check from outside with `openssl` that all load balancers really deliver it. Clients should never be told to switch off the check. Afterwards I ask why nobody noticed: perhaps there was an automatic renewal, but the server did not reload the file. So: renewal by automation with plenty of time left, reloading as part of it, and an independent check from outside that raises an alarm 21 and 7 days before the expiry. In addition a list of all certificates, including internal ones and those of partners.
WHY: With maximum lifetimes of 100 and later 47 days, each manual process becomes an outage sooner or later. What must be watched is what is delivered, not what lies on the disk.

## THEORY HARD
When is mTLS between services worthwhile, and what does it not solve?
ANSWER: It is worthwhile when services must prove their identity to each other: with many teams in one cluster, with sensitive data, or with partners over the internet. Both sides show a certificate, so that "only the rental service may call payment" can be enforced. It does not solve what the calling service wants on behalf of which user; for that, a token of the user is still needed. It does not protect against a service that has been broken into, because it has a genuine certificate. The price is operation: issuing, distributing and changing certificates, which should be left to a mesh or the platform.
WHY: mTLS is authentication of machines. Authorization of people remains a separate task.

## SCENARIO HARD
In the code of a service you find a class that accepts every certificate, with the comment "temporary, for the test system". It has been in production for two years and is used for calls to the payment provider. What do you do?
ANSWER: Someone in the path could pretend to be the provider, read the traffic and change amounts, without anyone noticing. So I treat it as a security incident. First I test the call with the normal check; with a public provider it will probably just work, and the change is one deletion. I release it the same day. The key for the provider is changed, because it may have been read, and I ask the provider about unusual use. For the test system, its own authority goes into a trust store that exists only there. Then I search all repositories for similar code, and a rule in the build forbids it.
WHY: The connection was encrypted the whole time, and that creates false certainty. Encryption without a check of identity only means a protected conversation with somebody unknown.

## CODING MEDIUM
Write a Java method that returns how many days the certificate that a server really delivers is still valid.
ANSWER: The program sets up a TLS connection as a client, reads the first certificate of the server, and calculates the days until its end. This check runs regularly from outside the own network, and raises an alarm below a limit.
WHY: If the certificate has already expired or the name is wrong, `startHandshake` throws an exception. This also belongs in the alarm: the caller must treat an error as "act now" and not as "no value".
EXAMPLE:
```java
static long daysLeft(String host, int port) throws IOException {
    SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
    try (SSLSocket socket = (SSLSocket) factory.createSocket()) {
        socket.connect(new InetSocketAddress(host, port), 3_000);
        socket.setSoTimeout(3_000);
        SSLParameters parameters = new SSLParameters();
        parameters.setServerNames(List.of(new SNIHostName(host)));
        parameters.setEndpointIdentificationAlgorithm("HTTPS");   // check the name
        socket.setSSLParameters(parameters);
        socket.startHandshake();
        X509Certificate certificate =
                (X509Certificate) socket.getSession().getPeerCertificates()[0];
        return ChronoUnit.DAYS.between(Instant.now(), certificate.getNotAfter().toInstant());
    }
}
```
