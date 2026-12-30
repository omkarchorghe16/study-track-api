# Topic: Spring Framework and Spring Boot

# Subtopic: Spring Security

# Lesson

## TEXT Big picture
Every service on the network is tried out by strangers, often within minutes. Without a framework, each method would have to check who is calling and what they may do, and a single forgotten check would be an open door. Spring Security turns this around: it stands as a chain of filters in front of the whole application, and everything is closed unless you open it. It also brings what is hard to build yourself: storing passwords, sessions, tokens, protection against known attacks. This part of the topic goes through who you are, what you may do, tokens, login by others and the protections of the browser.

## TEXT Level 1: Basics
Think of an office building. At the entrance, your identity card is checked: who are you? That is authentication. On each floor, a card reader checks: may you go in here? That is authorization. The first is asked once per visit, the second at each door.

In our bike rental, anybody may look at bikes, customers may rent, and only staff may change prices.

## TABLE Key terms
| Term | Meaning | Example |
| Authentication | Establishing who it is | Kim, by password |
| Authorization | Deciding what is allowed | Only staff may do this |
| Principal | The person or program logged in | Kim |
| Authority | A single right | SCOPE_bikes:read |
| Role | Right with the prefix ROLE_ | ROLE_ADMIN |
| Filter chain | Checks in front of the application | SecurityFilterChain |

## CODE First example
One bean describes the rules. They are read from top to bottom, and the first match counts. The last line closes everything that was not mentioned.
```java
@Configuration
class SecurityRules {
    @Bean
    SecurityFilterChain web(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(rules -> rules
                        .requestMatchers(HttpMethod.GET, "/bikes/**").permitAll()
                        .requestMatchers("/prices/**").hasRole("STAFF")
                        .anyRequest().authenticated())
                .formLogin(Customizer.withDefaults())
                .build();
    }
}
```

## STEPS Level 2: Working knowledge
The way of a request:
1. The request reaches the FilterChainProxy. It looks for the first chain that matches the address.
2. The headers for security are prepared, and CORS and CSRF are checked.
3. An authentication filter looks for a login: session, form, Basic or token.
4. If it finds one, it is checked, and the result is put into the SecurityContext.
5. The last filter compares the rules with the rights.
6. Nobody logged in: 401, or a redirect to the login page. Logged in without the right: 403.
7. Only then does the request reach the DispatcherServlet and your controller.
8. In the service, @PreAuthorize can check a second time, closer to the data.

## DIAGRAM The chain
Request -> CORS and CSRF : checks origin
CORS and CSRF -> Authentication filter : passes
Authentication filter -> Security context : who it is
Authentication filter -> Authorization filter : continues
Authorization filter -> Controller : allowed
Authorization filter -> Error handling : refused
Error handling -> 401 or login page : nobody logged in
Error handling -> 403 : right is missing

## TEXT Level 3: Advanced
As soon as the starter is present, everything is closed, and a user with a random password is created, which appears in the log. As soon as you define a SecurityFilterChain of your own, only your rules count.

Several chains are possible, for example one for /api with tokens and one for the pages with a session. Each has a securityMatcher, and @Order determines which is asked first. A request goes through one chain only.

The SecurityContext is bound to the thread. In methods with @Async or in threads of your own, it is missing. A DelegatingSecurityContextExecutor passes it on.

An exception in a filter does not reach the @RestControllerAdvice. The answers for 401 and 403 are written by the AuthenticationEntryPoint and the AccessDeniedHandler.

Spring Security 7, contained in Spring Boot 4, removed old forms: rules are only written with lambdas, and authorizeRequests and the and() calls are gone. New are factors: each login records how it was done, for example as FACTOR_PASSWORD, and a rule can demand a second one.

## TABLE Which subtopic answers which question
| Question at work | Where to look |
| Why 401, why 403? | Authentication and authorization |
| How does a service check a token? | JWT |
| How do I log in with Google or Keycloak? | OAuth2 and OpenID Connect |
| Why does the browser block my call? | CORS and CSRF |
| How do I protect a single method? | Method security |

## TABLE This or that
| Way to log in | Strength | Choose when |
| Session with a cookie | Simple, can be ended at once | One web application |
| Token, JWT | No state in the service | Many services, mobile apps |
| Login by an identity provider | No passwords of your own | Companies, many applications |
| Client certificate, mTLS | Strong, no secret is sent | Service to service |

## TEXT Level 4: Architect
Security is made of layers, and each may assume that the one before has failed. The gateway checks the token, the service checks it again, the method checks the right, the query contains the owner, the database user has few rights.

Do not build login yourself if you can avoid it. Passwords, second factor, forgotten passwords and blocked accounts are a product of their own. An identity provider does this for all applications.

Most serious gaps are not in the framework but in missing checks for single objects: Kim is logged in and calls /rentals/8, which belongs to Ada. No filter knows that. Only your code can.

## TEXT A design decision
The bike rental has a web page, an app and three services. Option one: sessions with a common store. Option two: JWT, stored in the browser. Option three: identity provider, the web page has a session with a small backend of its own, and behind it tokens are used.

The team chooses option three. In the browser there is only a protected cookie, no token that a foreign script could read. The app and the services use tokens. With one web application alone, option one would be simpler and just as good.

## LIST Common mistakes
- anyRequest().permitAll() at the end. New addresses are open. authenticated or denyAll.
- General rule before the special one. The special one never applies. Special ones first.
- Checking only the login, not the owner. Foreign data. Owner in the query.
- Switching off CSRF because of an error. Open to attacks with sessions. Understand it first.
- Secrets in the repository. Known for ever. Secret store.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Authentication or authorization? | Who, or what is allowed |
| Working | How does Spring Security work? | Filters before the controller, first match |
| Advanced | Why does the advice not see the 403? | Filter, own handler |
| Architect | Where do you check rights? | Several layers, owner at the data |

## LIST Remember
- Closed by default, open deliberately.
- The first matching rule counts.
- 401 unknown, 403 not allowed.
- One request, one chain.
- Filters lie before the controller.
- Nobody but you checks the owner.

# Subtopic: Spring Security › Authentication and authorization

# Lesson

## TEXT Big picture
Two questions decide about each request: who is it, and may they do this? The first needs a proof, such as a password. Passwords are a danger, though: they are stolen, reused and guessed. So one must store them in such a way that even a stolen database does not reveal them. The second question starts simply, with "staff may, customers may not", and becomes difficult as soon as it depends on the single object. Spring Security has a fixed procedure for the first and several levels for the second.

## TEXT Level 1: Basics
Think of a hotel. At reception you show your passport and receive a key card. From then on, only the card counts. It opens your room, the gym, but not the kitchen. If you lose your passport, that is not the same as if your card does not fit a door.

401 means: I do not know who you are. 403 means: I know you, but you may not.

## TABLE Key terms
| Term | Meaning | Example |
| UserDetailsService | Finds a user by name | From the table users |
| PasswordEncoder | Hashes and compares | BCrypt |
| AuthenticationManager | Decides about a login | Asks the providers |
| AuthenticationProvider | One kind of proof | Password, LDAP |
| GrantedAuthority | A right as text | ROLE_STAFF |
| SecurityContextHolder | Where the login is stored | Per thread |

## CODE First example
Users from memory, only for trying out. The encoder writes the procedure in front of the hash, for example {bcrypt}. So it can be changed later without all passwords becoming invalid.
```java
@Configuration
class Users {
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService users(PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
                User.withUsername("kim").password(encoder.encode("pw-kim"))
                        .roles("CUSTOMER").build(),
                User.withUsername("ada").password(encoder.encode("pw-ada"))
                        .roles("CUSTOMER", "STAFF").build());
    }
}
```

## STEPS Level 2: Working knowledge
What happens at a login with a password:
1. The filter takes name and password out of the request.
2. The AuthenticationManager asks the suitable provider.
3. The provider loads the user through the UserDetailsService.
4. The PasswordEncoder calculates the hash with the stored salt and compares.
5. On success, there is an Authentication with name and rights. The password is erased from it.
6. It is stored in the SecurityContext, and with a session also there. The session gets a new number, so that a number planted beforehand is useless.

Checking rights:
7. At the address: all paths under /prices need the role STAFF.
8. At the method: @PreAuthorize.
9. At the single object: owner in the query, for example findByIdAndOwner.

## DIAGRAM Login with a password
Login filter -> AuthenticationManager : name, password
AuthenticationManager -> Provider : responsible one
Provider -> UserDetailsService : loads user
Provider -> PasswordEncoder : compares
Provider -> Security context : name and rights
Security context -> Session : new number

## TEXT Level 3: Advanced
A hash for passwords must be slow. SHA-256 is made to be fast; a graphics card tries billions per second. BCrypt, scrypt and Argon2 are deliberately expensive, and the effort can be raised. Each password has its own random salt, so two equal passwords have different hashes. BCrypt only looks at the first 72 bytes; current Spring Security refuses longer ones when encoding.

hasRole("STAFF") looks for the right ROLE_STAFF. hasAuthority("STAFF") looks for exactly STAFF. If the two are mixed, everybody gets a 403 for no visible reason.

A 403 can become a 401. If the refusal is passed on to /error, this second dispatch goes through the rules as well. If /error requires a login and nobody is logged in there, the client sees 401. It then looks for the mistake at the login, while in fact a CSRF token was missing. Permit the dispatch type ERROR, or write the answer in a handler of your own.

Error messages must not reveal whether a user exists. Spring answers the same for "unknown user" and "wrong password", and it compares a hash even for unknown users, so that the time reveals nothing either. Your registration and "forgotten password" pages should do likewise.

Spring Security does not limit login attempts by itself. You need a limit per account and per address.

Rights in a session or a token are a copy. If somebody loses a role, the change takes effect only at the next login, or when the token expires.

## CODE Production example
Check for the single object. The owner is part of the query, so there is no moment at which foreign data is in memory. A foreign rental gives 404, so nobody can find out which numbers exist.
```java
record RentalView(long id, String bike) {}

interface RentalQueries {
    Optional<RentalView> findByIdAndOwner(long id, String owner);
    Optional<RentalView> findById(long id);
}

@Service
class RentalAccess {
    private final RentalQueries rentals;

    RentalAccess(RentalQueries rentals) { this.rentals = rentals; }

    RentalView view(long id, Authentication user) {
        boolean staff = user.getAuthorities().stream()
                .anyMatch(right -> "ROLE_STAFF".equals(right.getAuthority()));
        return (staff ? rentals.findById(id) : rentals.findByIdAndOwner(id, user.getName()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}

@RestController
class RentalController {
    private final RentalAccess access;

    RentalController(RentalAccess access) { this.access = access; }

    @GetMapping("/rentals/{id}")
    RentalView one(@PathVariable long id, Authentication user) {
        return access.view(id, user);
    }
}
```

## TABLE This or that
| Model of rights | Idea | Choose when |
| Roles, RBAC | Role contains rights | Few, stable groups |
| Attributes, ABAC | Rule over characteristics | Region, time, status |
| Relationships, ReBAC | Who is connected with what | Sharing documents |
| Owner in the query | Only own rows | Always for customer data |
| Row rules in the database | Last protection | Several tenants |

## TEXT Level 4: Architect
Roles tend to multiply: STAFF, STAFF_PUNE, STAFF_PUNE_READ. Check rights in the code, such as price:change, and assign them to roles in the administration. Then a new role needs no new release.

Decide where the truth about rights lies. Coarse rights belong in the token of the identity provider, fine ones in the service that owns the data. A central service for all decisions gives a complete overview but becomes a part without which nothing works.

Log refusals and changes of rights. Many 404 and 403 of one user in a row are often the first sign of an attack.

## TEXT A design decision
Staff should only see rentals of their own city. Option one: a role per city. Option two: the city as a claim in the token and in each query. Option three: row level security in PostgreSQL.

The team chooses option two. With 40 cities, roles would become confusing. The city is added to the query in one place in the repository, and a test checks each method for it. If there were several companies in one database, it would add option three, because there a forgotten filter would be a disaster.

## LIST Common mistakes
- Fast hashes such as SHA-256 for passwords. Quickly guessed. BCrypt or Argon2.
- hasRole("ROLE_STAFF"). An exception at the start. Without the prefix.
- Rights only hidden in the surface. Anyone can call the API. Check in the service.
- Number in the address without an owner check. Foreign data. Owner in the query.
- "User unknown" as a message. Reveals accounts. One message for both.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | 401 or 403? | Unknown, or known without the right |
| Working | How do you store passwords? | Slow hash, salt, adjustable effort |
| Advanced | hasRole or hasAuthority? | Prefix ROLE_ |
| Architect | How do rights grow without chaos? | Rights in the code, roles in the administration, owner |

## LIST Remember
- First who, then what.
- Passwords only with a slow hash.
- hasRole adds ROLE_.
- The owner belongs in the query.
- Rights in a token are a copy.
- Limits for login attempts are your task.

# Questions

## THEORY MEDIUM
How are passwords stored safely, and why is a SHA-256 hash with a salt not enough?
ANSWER: With a procedure that is deliberately slow, such as BCrypt, scrypt or Argon2, and a random salt per password. The salt prevents prepared tables and that equal passwords are recognised. But SHA-256 is built for speed: an attacker with a stolen table tries billions of passwords per second, and most passwords of people are found. A slow procedure reduces this to a few thousand. In Spring, the `DelegatingPasswordEncoder` stores the procedure in front, for example `{bcrypt}`, so one can change over at the next login.
WHY: Encrypting instead of hashing is also wrong, as whoever steals the key has all the passwords. Nobody needs to be able to read a password again, not even support.

## THEORY HARD
A user has the authority `STAFF`, but `hasRole("STAFF")` refuses. Explain this, and also why `hasAuthority("ROLE_STAFF")` and `hasRole("STAFF")` are the same.
ANSWER: Internally there are only authorities, that is, texts. A role is by convention an authority with the prefix `ROLE_`. `hasRole("STAFF")` puts the prefix in front and looks for `ROLE_STAFF`; the user only has `STAFF`. `hasAuthority` compares exactly. Solutions: assign the role with `roles("STAFF")`, which adds the prefix; store the prefix when loading; or use `hasAuthority("STAFF")` throughout. With a JWT, a converter determines which claims become which authorities.
WHY: The error shows as a 403 without an explanation. The quickest way to find it is to print `authentication.getAuthorities()` and compare the text.

## MULTIPLE_CHOICE HARD
Rules in this order: `requestMatchers("/admin/**").authenticated()`, then `requestMatchers("/admin/reports").hasRole("BOSS")`, then `anyRequest().denyAll()`. Kim is logged in without the role BOSS and calls `/admin/reports`. What happens?
OPTIONS:
( ) 403, because the more exact rule takes precedence
( ) 403, because all matching rules must be fulfilled
( ) The start fails, because the rules overlap
(*) Access is allowed, because the first matching rule decides
ANSWER: The rules are checked from top to bottom, and the first match ends the search. The second is never reached.
WHY: With `@GetMapping`, the more exact path wins, which is why many expect the same here. Special rules belong at the top, and a test per role should prove it.

## CODE_OUTPUT MEDIUM
`encoder` was created with `PasswordEncoderFactories.createDelegatingPasswordEncoder()`. What is printed?
```java
String first = encoder.encode("secret");
String second = encoder.encode("secret");
System.out.println(first.equals(second));
System.out.println(encoder.matches("secret", first) && encoder.matches("secret", second));
System.out.println(first.startsWith("{bcrypt}"));
```
ANSWER: It prints `false`, `true` and `true`. Each call chooses a new random salt, so the hashes differ. `matches` reads the salt from the stored hash and calculates with it. The prefix says which procedure was used.
WHY: From this it follows that you cannot search for a password with `where password = ?`: load the user, then `matches`. A stored value without a prefix leads to an `IllegalArgumentException`, typical after taking over old data.

## CODING MEDIUM
Write rules for: health check open, reading bikes open, changing bikes only for `STAFF`, everything else closed for everyone, including addresses added later.
ANSWER: Special rules come first. For the bikes, the HTTP method decides: `GET` is open, everything else on the same path needs the role. `denyAll` at the end closes what nobody thought of; a new endpoint must be opened deliberately.
WHY: `authenticated()` at the end would be more usual, but then each new endpoint would be open for all customers. With `denyAll`, a forgotten rule is noticed immediately, in the test and not by an attacker.
EXAMPLE:
```java
@Configuration
class BikeRules {
    @Bean
    SecurityFilterChain bikes(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(rules -> rules
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/bikes/**").permitAll()
                        .requestMatchers("/bikes/**").hasRole("STAFF")
                        .anyRequest().denyAll())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
```

## SCENARIO HARD
A customer reports that by changing the number in `/invoices/1041`, they can see the invoices of others. All addresses require a login. What do you do, immediately and in the long run?
ANSWER: This is a missing check for the single object, the most frequent serious gap in APIs. The login is there, but nobody asks whether the invoice belongs to the user.
- Immediately: block the endpoint or deliver the correction: `findByIdAndCustomer(id, customer)`, with 404 for foreign ones. The customer comes from the login and never from the request.
- Find out from the logs who accessed foreign numbers, and inform the people responsible for data protection. There may be a deadline for reporting.
- Check all endpoints with a number in the path, also downloads, changes and lists with a filter.
- For each such endpoint, a test: customer A calls the object of B and receives 404.
- Prevent it: repositories without a plain `findById` for customer data, and a point in the review.
WHY: UUIDs instead of consecutive numbers make guessing harder but do not replace the check, because addresses appear in logs, mails and browser histories.

# Subtopic: Spring Security › JWT

# Lesson

## TEXT Big picture
With a session, the server remembers who has logged in. If there are ten services, all of them would have to ask this one store. A JSON Web Token turns it around: the information about the user is in the token itself, and a signature proves that nobody has changed it. Each service can check it alone, without a query. That is quick and simple to distribute. The other side of it: what has been issued is valid until it expires. Whoever finds a token can use it, and calling it back is difficult.

## TEXT Level 1: Basics
Think of a festival wristband. At the entrance you show your ticket once and receive the band. Every stall looks only at the band: right colour, right day, not torn. Nobody calls the entrance. But if you lose it, the finder can use it until the evening.

The band is the token, the special material is the signature. And everybody can read what is written on it.

## TABLE Key terms
| Part | Meaning | Example |
| Header | Procedure and key number | alg RS256, kid 7 |
| Payload | Claims, readable by everyone | sub, exp, scope |
| Signature | Proof against changes | Over header and payload |
| iss, aud | Who issued it, for whom | auth.example, rental |
| exp | Valid until | In 10 minutes |
| JWKS | Public keys at an address | /.well-known/jwks.json |

## CODE First example
A service that accepts tokens is called a resource server. One address is enough as a setting: Spring fetches the public keys there and checks signature, expiry and issuer.
```java
// application.yml:
// spring.security.oauth2.resourceserver.jwt.issuer-uri: https://auth.example.com
@Configuration
class ApiRules {
    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(rules -> rules
                        .requestMatchers(HttpMethod.GET, "/bikes/**")
                                .hasAuthority("SCOPE_bikes:read")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()))
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())   // no cookie, so no CSRF
                .build();
    }
}
```

## STEPS Level 2: Working knowledge
What happens with "Authorization: Bearer ...":
1. The BearerTokenAuthenticationFilter takes the token from the header.
2. The JwtDecoder reads the key number from its header and looks for the public key.
3. It checks the signature. The permitted procedures are fixed beforehand, not taken from the token.
4. It checks exp and nbf, and with issuer-uri also the issuer.
5. The claims scope or scp become authorities with the prefix SCOPE_.
6. If something is wrong, the answer is 401, with the reason in the header WWW-Authenticate.

In daily work:
7. Keep access tokens short, 5 to 15 minutes.
8. For longer logins there is a refresh token, which only the client and the issuer know.
9. Check aud as well, so that a token for another service is not accepted.

## DIAGRAM Issue and check
Client -> Identity provider : logs in
Identity provider -> Client : access and refresh token
Client -> Rental service : Bearer token
Rental service -> Identity provider : public keys, rarely
Rental service -> Price service : passes token on
Client -> Identity provider : refresh token, later

## TEXT Level 3: Advanced
The payload is not encrypted, only encoded in Base64. Personal data and secrets do not belong in it.

With HS256, there is one common secret: whoever can check can also issue. With RS256 or ES256, only the issuer has the private key, and all others have the public one. With several services, only the second is suitable.

The clocks of servers differ. Spring therefore tolerates 60 seconds: a token that expired 30 seconds ago is still accepted. In tests with short times, this is a surprise.

An invalid token leads to 401 even on an address with permitAll. The filter for the token runs before the rules, and whoever presents a wrong pass is refused. Clients should therefore leave out the header when they have no valid token.

By default, only scope and scp become authorities. A claim such as roles is ignored, and hasRole("ADMIN") gives 403. A JwtAuthenticationConverter with a different claim and the prefix ROLE_ solves this.

Known attacks: alg "none", that is, a token without a signature; the public RSA key used as an HS256 secret; keys from an address that the token itself names. Ready-made libraries with fixed procedures prevent them. This is why nobody should write the check themselves.

Calling back: short validity is the basis. If it must be immediate, a list of blocked token numbers (jti) in Redis, up to their expiry, or a "valid from" time per user. Both bring back a piece of the state that one wanted to get rid of.

## CODE Production example
Audience and roles. Without the check of aud, any token of the same issuer would be accepted, even one for the newsletter. The converter creates authorities from the claim roles, in addition to the scopes.
```java
@Configuration
class TokenRules {

    @Bean
    JwtDecoder jwtDecoder(@Value("${auth.issuer}") String issuer) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withIssuerLocation(issuer).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithValidators(
                new JwtIssuerValidator(issuer), audience("rental")));
        return decoder;
    }

    static OAuth2TokenValidator<Jwt> audience(String expected) {
        return new JwtClaimValidator<List<String>>("aud",
                audience -> audience != null && audience.contains(expected));
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        var scopes = new JwtGrantedAuthoritiesConverter();
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> all = new ArrayList<>(scopes.convert(jwt));
            List<String> roles = jwt.getClaimAsStringList("roles");
            if (roles != null) {
                roles.forEach(role -> all.add(new SimpleGrantedAuthority("ROLE_" + role)));
            }
            return all;
        });
        return converter;
    }
}
```

## TABLE This or that
| Way | State in the server | Ending at once | Choose when |
| Session cookie | Yes | Easy | One web application |
| JWT | No | Difficult | Many services |
| Opaque token | At the issuer | Easy | Ending matters more than speed |
| JWT outside, short life | Little | After minutes | Usual compromise |

## TEXT Level 4: Architect
Decide consciously how long an access may continue after it has been withdrawn. "Ten minutes" is acceptable for most applications. For a bank transfer, one asks the issuer again.

Plan the change of keys from the beginning. The issuer publishes the new key beforehand, signs with it later and removes the old one when the last token has expired. The kid makes this possible without interruption.

Where does the browser keep the token? In localStorage, any foreign script on the page can read it. A cookie with HttpOnly cannot be read, but needs protection against CSRF. The current recommendation for pages is a small backend that keeps the tokens and gives the browser only a session cookie.

Keep tokens small. They go along with each request, and many servers refuse headers over 8 KB.

## TEXT A design decision
When an employee leaves the company, their access must end within a minute. Tokens are valid for 15 minutes. Option one: validity of one minute. Option two: a block list in Redis that each service asks. Option three: opaque tokens, checked at the issuer each time.

The team chooses option two, but only for the services with sensitive data. Option one would multiply the load on the issuer, and option three would make it a condition for every request. If Redis fails, these services refuse: here security matters more than availability.

## LIST Common mistakes
- Secret data in the payload. Everybody can read it. Only identifiers.
- Not checking aud. Tokens for others are accepted. Validator.
- Valid for 30 days. A stolen one stays valid. Minutes, plus refresh token.
- Expecting hasRole with a claim roles. 403. Converter.
- HS256 with a short secret in several services. Each can forge. RS256 or ES256.
- Writing tokens to the log. Whoever reads the log has access. Mask the header.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What are the three parts? | Header, payload, signature; readable |
| Working | How does a service check it? | Public key, exp, iss, aud |
| Advanced | How do you withdraw a token? | Short life, block list, price |
| Architect | JWT or session? | Number of services, ending, browser |

## LIST Remember
- Signed is not encrypted.
- Check signature, exp, iss and aud.
- 60 seconds of tolerance.
- Roles need a converter.
- Short access token, separate refresh token.
- In the browser, better a session cookie.

# Questions

## THEORY MEDIUM
What exactly does the signature of a JWT guarantee, and what does it not?
ANSWER: It guarantees that header and payload come from somebody with the key and have not been changed since. It does not guarantee secrecy: the payload is only encoded and can be read by anyone. It does not prove that the sender is the rightful owner; whoever has the token can use it. And it says nothing about whether the information is still true: a role withdrawn meanwhile remains in it until it expires. Therefore the transport must be encrypted, the validity short, and `iss`, `aud` and `exp` checked as well.
WHY: "It is signed, so it is safe" is the typical wrong conclusion. Most problems with JWT arise with genuine tokens in the wrong hands or at the wrong service.

## THEORY HARD
HS256 or RS256: what is the difference, and which attack arises if a service leaves the choice to the token?
ANSWER: HS256 uses one secret for signing and checking. Each service that checks could also issue tokens. RS256 signs with a private key, and checking is done with the public one, which everybody may know. For several services, RS256 or ES256 is right. If the service takes the procedure from the header of the token, an attacker sets it to HS256 and signs with the public RSA key as the secret, which is known; the service then uses the same key for checking and accepts it. With `none`, there is even no signature at all. So the permitted procedures must be fixed in the service.
WHY: The `NimbusJwtDecoder` of Spring only accepts the procedures that are configured, RS256 by default. The gap arises in checks people write themselves.

## MULTIPLE_CHOICE MEDIUM
A resource server is set up with the defaults of Spring. The token contains `"scope": "bikes:read"` and `"roles": ["ADMIN"]`. Which rule lets it through?
OPTIONS:
( ) `hasRole("ADMIN")`
( ) `hasAuthority("bikes:read")`
( ) `hasAuthority("ADMIN")`
(*) `hasAuthority("SCOPE_bikes:read")`
ANSWER: By default, only `scope` or `scp` are read, and each entry receives the prefix `SCOPE_`. The claim `roles` is ignored.
WHY: For roles, a `JwtAuthenticationConverter` is needed. Keycloak, for example, puts them in a nested object `realm_access.roles`, for which a simple claim name is not enough.

## MULTIPLE_CHOICE HARD
The address `/api/open` has `permitAll()`. A client calls it with an expired token in the `Authorization` header. The resource server has the default settings. What does it receive?
OPTIONS:
( ) 200, because the rule does not require a login
(*) 401, because the token is checked before the rules
( ) 403, because the token contains no rights any more
( ) 200, with an anonymous user instead of the owner of the token
ANSWER: The filter for bearer tokens runs before the check of the rules. If there is a token, it must be valid; if it is not, the filter answers with 401 itself.
WHY: This surprises above all in the surface: the public start page fails for users whose token expired overnight, while everybody else sees it. The client should renew the token or leave out the header.

## CODE_OUTPUT HARD
Three tokens with correct signatures are sent to a resource server with default settings one after the other. It is exactly 12:00:00 there. The `exp` of A is 12:00:30, of B 11:59:30, and of C 11:58:30. What are the status codes for an address that only requires a login?
```bash
curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $A" localhost:8080/me
curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $B" localhost:8080/me
curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $C" localhost:8080/me
```
ANSWER: `200`, `200` and `401`. A is still valid. B expired 30 seconds ago, but the validator tolerates 60 seconds of difference between clocks. C expired 90 seconds ago and is refused.
WHY: The tolerance avoids errors if two servers differ by a few seconds. Tests that wait for the expiry fail because of it; there one sets a `JwtTimestampValidator` with a different value or a fixed clock.

## CODING MEDIUM
Write a method that issues an access token with a validity of ten minutes, for the audience `rental`, with a number of its own so that it can be blocked. The key is given.
ANSWER: The `JwtEncoder` of Spring signs the claims. `jti` is a random number, with which a block list can work. The clock is passed in, so that the test can determine the time.
WHY: In most systems, an identity provider issues tokens and not your own service. Doing it yourself makes sense for small internal purposes. The private key belongs in a secret store and must be exchangeable.
EXAMPLE:
```java
@Service
class TokenIssuer {
    private final JwtEncoder encoder;
    private final Clock clock;

    TokenIssuer(JwtEncoder encoder, Clock clock) {
        this.encoder = encoder;
        this.clock = clock;
    }

    String issue(String user, Collection<String> scopes) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .issuer("https://auth.example.com")
                .audience(List.of("rental"))
                .subject(user)
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofMinutes(10)))
                .claim("scope", String.join(" ", scopes))
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
```

## SCENARIO HARD
A log file with complete `Authorization` headers was stored in a place that can be read by many for two days. The access tokens are valid for 24 hours and signed with HS256. What do you do?
ANSWER: Everybody who could read the file could act as these users. I treat it as a security incident.
- Immediately: make the current tokens invalid. As they cannot be called back one by one, I change the secret. This logs everybody out, which is acceptable here.
- Remove the file, also from copies and backups, and correct the logging: mask the header centrally.
- Look in the access logs for tokens used from unusual addresses. Inform those responsible for data protection.
- Shorten the validity to 10 minutes, with a refresh token that is replaced at each use. If an old one appears again, the whole login is ended.
- Change over to RS256 with keys at the identity provider, so that a service no longer holds a secret with which one can issue tokens.
- A test or scanner that looks for tokens in logs.
WHY: With a validity of 10 minutes, the same mistake would have been nearly harmless: all the tokens in the file would have expired long ago. Short validity is the cheapest protection against mistakes nobody can foresee.
