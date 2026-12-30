# Topic: Spring Framework and Spring Boot

# Subtopic: Spring Security › OAuth2 and OpenID Connect

# Lesson

## TEXT Big picture
Formerly, an application that wanted to read your calendar asked for your password for the calendar. It could then do everything, for ever, and you could only stop it by changing the password. OAuth2 solves this: you log in at the provider itself and allow the application certain things for a certain time. The application receives a token and never sees the password. OpenID Connect adds a second piece: a reliable statement of who has logged in. Together, they are behind nearly every "Log in with ..." button and behind the common login in companies.

## TEXT Level 1: Basics
Think of a valet key for a car. The parking attendant can drive with it but not open the boot, and you do not hand over your house keys. This is OAuth2: limited permission.

OpenID Connect is, in addition, an identity card: it says who you are. A key alone does not say that.

In the bike rental, customers log in through a common login of the company, and a partner app may read their rentals but not change them.

## TABLE Key terms
| Term | Meaning | Example |
| Resource owner | The user | Kim |
| Client | Application that wants access | Partner app |
| Authorization server | Logs in and issues tokens | Keycloak |
| Resource server | Has the data, checks tokens | Rental service |
| Scope | Extent of the permission | rentals:read |
| ID token | Statement about the login, for the client | sub, email |
| Access token | Key for the interface | Bearer |

## CODE First example
Login by a provider in a web application. The settings name the provider and the client; Spring does all the redirects and checks.
```java
// application.yml:
// spring.security.oauth2.client:
//   registration.company:
//     client-id: rental-web
//     client-secret: ${RENTAL_CLIENT_SECRET}
//     scope: openid, profile, email
//   provider.company.issuer-uri: https://auth.example.com
@Configuration
class LoginRules {
    @Bean
    SecurityFilterChain web(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(rules -> rules.anyRequest().authenticated())
                .oauth2Login(Customizer.withDefaults())
                .build();
    }
}

@RestController
class ProfileController {
    @GetMapping("/me")
    String me(@AuthenticationPrincipal OidcUser user) {
        return user.getSubject() + " " + user.getEmail();
    }
}
```

## STEPS Level 2: Working knowledge
The authorization code flow with PKCE, the usual way today:
1. The application creates a random secret (code verifier) and sends the browser to the provider, with the hash of it, the wanted scopes and a random state.
2. The user logs in there and agrees.
3. The provider sends the browser back with a code that is valid only briefly and once.
4. The application compares the state, to be sure that the answer belongs to its own request.
5. It exchanges the code for tokens, directly from server to server, together with the code verifier.
6. It checks the ID token: signature, issuer, audience, expiry and nonce.
7. It creates its own session. From now on, the browser only has a cookie.
8. With the access token, it calls the interface; with the refresh token, it gets new ones.

## DIAGRAM Authorization code flow
Browser -> Web application : wants to log in
Web application -> Provider : redirect, hash
Browser -> Provider : logs in, agrees
Provider -> Web application : code by redirect
Web application -> Provider : code and verifier
Web application -> Rental service : access token
Rental service -> Provider : public keys

## TEXT Level 3: Advanced
Why the detour with the code? The answer in step 3 goes through the browser, where it lands in the history and in logs. A code alone is useless there: without the verifier, nobody can redeem it. The older implicit flow delivered the token itself this way and is therefore no longer recommended. The same goes for the flow in which the application asks for the password itself.

PKCE is recommended for all kinds of clients today, not only for apps. Spring Security 7 uses it by default for the login.

ID token and access token are often confused. The ID token is meant for the client and says who logged in. It does not belong in a call to an interface. The access token is meant for the resource server. For the client it is an opaque text, even if it happens to be readable.

Recognise users by iss and sub, never by the email address. It can change and be given to somebody else, and not every provider checks it. Otherwise a stranger could take over an account.

The redirect address must be entered at the provider exactly. A placeholder there can lead codes to foreign servers.

Between services without a user, there is the client credentials flow: the service logs in as itself. If the user is to be passed on, token exchange (RFC 8693) produces a new token for the next service with a narrower scope.

Logging out has three levels: the session in the application, the login at the provider and the sessions in other applications. If only the first is ended, the next click logs the user in again without asking.

## CODE Production example
Service to service with a token of its own. The client fetches it, keeps it until shortly before it expires and adds it to each call. No code for tokens in the business logic.
```java
@Configuration
class PriceClientConfiguration {

    @Bean
    OAuth2AuthorizedClientManager authorizedClientManager(
            ClientRegistrationRepository registrations,
            OAuth2AuthorizedClientService clients) {
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                registrations, clients);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials().build());
        return manager;
    }

    @Bean
    RestClient priceClient(OAuth2AuthorizedClientManager manager) {
        var tokens = new OAuth2ClientHttpRequestInterceptor(manager);
        tokens.setClientRegistrationIdResolver(request -> "prices");
        return RestClient.builder()
                .baseUrl("https://prices.example.com")
                .requestInterceptor(tokens)
                .build();
    }
}
```

## TABLE This or that
| Flow | For whom | Choose when |
| Authorization code with PKCE | Users in browser or app | Default |
| Client credentials | Services without a user | Nightly tasks |
| Device code | Devices without a keyboard | Television, terminal |
| Token exchange | Service on behalf of a user | Chain of services |
| Implicit, password | Nobody any more | Only to replace them |

## TEXT Level 4: Architect
A common login is a central part: if it fails, nobody can work. Services should therefore keep the public keys, so that tokens already issued continue to be valid for a while. Plan the operation, the updates and the backups of the provider as carefully as those of your database, or buy it as a service.

SAML is still found in large companies. Let the identity provider translate, and speak only OpenID Connect in your own applications.

Scopes describe what a client may do, not what a user may do. A token with rentals:write from Kim still does not allow changing the rentals of Ada. Both checks are needed.

## TEXT A design decision
The bike rental has a single page application in the browser. Option one: it fetches tokens itself and keeps them in memory. Option two: a small backend (backend for frontend) logs in, keeps the tokens and gives the browser a session cookie. Option three: login of our own with passwords.

The team chooses option two. A foreign script in the page can then read no token. The price is one more component with a session. For an internal tool with little risk, option one would be acceptable. Option three would mean building the second factor, resetting and blocking ourselves.

## LIST Common mistakes
- Using an access token as proof of login. It may have been issued for another application. ID token.
- Recognising users by email. Takeover of accounts. iss and sub.
- Client secret in the browser or app. Everybody can read it. PKCE without a secret.
- Not comparing the state. Foreign login is foisted on the user. Library does it, do not switch it off.
- Requesting all scopes. More damage after a theft. Only what is needed.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | OAuth2 or OpenID Connect? | Permission, or proof of who it is |
| Working | How does the code flow work? | Redirect, code, exchange, tokens |
| Advanced | What does PKCE protect against? | Stolen code, verifier and hash |
| Architect | Where do tokens of a web page live? | Backend for frontend, session cookie |

## LIST Remember
- OAuth2 permits, OpenID Connect identifies.
- The application never sees the password.
- Code flow with PKCE is the default.
- ID token for the client, access token for the interface.
- Users are iss plus sub.
- Scope does not replace the check of the owner.

# Questions

## THEORY MEDIUM
What is the difference between an ID token and an access token? What goes wrong if they are mixed up?
ANSWER: The ID token comes from OpenID Connect. It is meant for the client and says who logged in, when and how; `aud` is the client. The access token is meant for the resource server and permits certain calls; for the client, its content is of no concern. If an API accepts ID tokens, there are no scopes to limit anything, and tokens issued for a surface suddenly open interfaces. If a client takes an access token as proof of a login, somebody can present one that was issued to a completely different application.
WHY: Both are often JWT from the same issuer with a valid signature. Only `aud` and the purpose distinguish them. This is why the check of the audience is not a side issue.

## THEORY HARD
What does PKCE protect against, and how? Why is it also recommended if the client has a secret?
ANSWER: The code comes back through the browser and can be intercepted there, for example by another app with the same address scheme or from a log. With PKCE, the client invents a random `code_verifier` and first sends only its hash, the `code_challenge`. When exchanging the code, it must present the verifier itself. A thief has the code, but not the verifier, and the hash cannot be reversed. For clients with a secret, PKCE additionally protects against somebody foisting a foreign code on the application, as the code is bound to the one login process.
WHY: `state` protects against a foreign request to the application, PKCE binds the code to the client, and `nonce` binds the ID token to the login. In Spring, all three happen without your doing.

## MULTIPLE_CHOICE MEDIUM
A nightly task of the reporting service reads data from the rental service. No user is involved. Which flow is right?
OPTIONS:
(*) Client credentials
( ) Authorization code with PKCE
( ) The password flow with a technical user
( ) A refresh token of an administrator that does not expire
ANSWER: The service logs in as itself and receives a token with exactly the scopes that were assigned to it.
WHY: The password flow and the permanent token of a person both work, and both are found in practice. If the person leaves the company or changes the password, the task stops, and until then it has far too many rights.

## CODING MEDIUM
A provider puts the groups of a user into the claim `groups`. Write the mapping so that the group `rental-staff` becomes the role `STAFF` when logging in by OpenID Connect. Unknown groups should have no effect.
ANSWER: A `GrantedAuthoritiesMapper` as a bean is used by the login. It keeps the existing rights and adds roles from a fixed table. Groups that are not in it are ignored.
WHY: If you simply turned each group into a role, an administrator of the provider could create a group `ADMIN` and thus grant rights in your application without knowing it. A fixed table makes the connection visible and deliberate.
EXAMPLE:
```java
@Configuration
class GroupRoles {
    private static final Map<String, String> ROLES =
            Map.of("rental-staff", "ROLE_STAFF", "rental-admins", "ROLE_ADMIN");

    @Bean
    GrantedAuthoritiesMapper groupMapper() {
        return authorities -> {
            Set<GrantedAuthority> result = new HashSet<>(authorities);
            for (GrantedAuthority authority : authorities) {
                if (authority instanceof OidcUserAuthority user) {
                    List<String> groups = user.getIdToken().getClaimAsStringList("groups");
                    if (groups != null) {
                        groups.stream().map(ROLES::get).filter(Objects::nonNull)
                                .map(SimpleGrantedAuthority::new).forEach(result::add);
                    }
                }
            }
            return result;
        };
    }
}
```

## SCENARIO HARD
"Log in with ..." is offered by two providers. The application looks for the account by the email address and creates one if there is none. A tester was able to log in to the account of another customer. How was that possible, and how do you correct it?
ANSWER: The tester created an account at the second provider with the email address of the victim. This provider does not check whether the address belongs to them. Our application found the existing account by the address and opened it.
- Immediately: switch off the linking by email. A login with an unknown pair of `iss` and `sub` never opens an existing account.
- Store the pair `iss` and `sub` per login with a unique index, in a table of its own, since one account may have several logins.
- A second login is only linked while the user is already logged in to the existing account, or after confirming by a mail to the address known to us.
- `email_verified` may only be believed with providers that we trust in this respect.
- Check the existing links: which accounts were opened by a second provider? Inform those affected.
WHY: Even with a checked address, a risk remains: addresses in companies are given to new employees. `sub` is unique at the provider and is not given to anybody else, which is what the standard demands.

# Subtopic: Spring Security › CORS and CSRF

# Lesson

## TEXT Big picture
A browser has many pages open at once: your bank, a forum, an advertisement. Without rules, a script in the advertisement could read your account. So browsers separate pages by their origin. Two abbreviations belong to this, and they are often confused. CORS loosens the separation: the server says which other pages may read its answers. CSRF is an attack that uses a gap in it: a foreign page can send requests, and the browser adds your cookies. Whoever keeps the two apart no longer switches them off by chance.

## TEXT Level 1: Basics
Think of an office with a counter. The rule: answers are handed over only to people from your own company. CORS is the list of partner companies that may also receive answers.

CSRF is a forged letter. Somebody foists an order on you in a pile of papers, and you sign without looking. The office sees your genuine signature. The protection: each order needs a number that only you have received from the office.

## TABLE Key terms
| Term | Meaning | Example |
| Origin | Protocol, host and port | https://shop.example |
| Same-origin policy | Scripts only read their own origin | Built into the browser |
| CORS | Permission by the server to read | Access-Control-Allow-Origin |
| Preflight | Question before the real request | OPTIONS |
| CSRF | Foreign page sends with your cookie | Hidden form |
| CSRF token | Number the foreign page does not know | X-XSRF-TOKEN |
| SameSite | Cookie rule for foreign pages | Lax |

## CODE First example
CORS for one known surface. Spring Security must know the source as well, otherwise it refuses the preflight before Spring MVC sees it.
```java
@Configuration
class CorsRules {
    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        var shop = new CorsConfiguration();
        shop.setAllowedOrigins(List.of("https://shop.example"));
        shop.setAllowedMethods(List.of("GET", "POST"));
        shop.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", shop);
        return source;
    }

    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(rules -> rules.anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
```

## STEPS Level 2: Working knowledge
How CORS runs:
1. A script on shop.example calls api.example. The browser adds the header Origin.
2. Simple requests are sent at once. For others, such as DELETE, JSON or with an Authorization header, it first asks with OPTIONS.
3. The server answers with what is permitted.
4. If the origin is not in it, the browser does not send the real request or hides the answer.

How protection against CSRF runs:
5. The server gives the page a random token.
6. The page sends it back as a hidden field or a header with every change.
7. If it is missing or wrong, the request is refused with 403.
8. GET, HEAD, OPTIONS and TRACE need no token. So they must never change anything.

When do you need what?
9. Cookies for the login: CSRF protection on. Token in the Authorization header: not needed.

## DIAGRAM A forged request
User -> Bank : logs in, gets cookie
User -> Foreign page : opens advertisement
Foreign page -> Browser : hidden form
Browser -> Bank : POST with cookie
Bank -> CSRF filter : token there?
CSRF filter -> Refused, 403 : missing
CSRF filter -> Transfer : right token

## TEXT Level 3: Advanced
CORS protects no server. It is a rule of the browser. curl, another service or an attacker with a program do not care about it. Whoever thinks "only our page can call this" is mistaken; that needs a login.

CORS also does not prevent a request from being sent. A simple POST arrives and is carried out; only reading the answer is prevented. This is why it does not replace protection against CSRF.

The combination of any origin and cookies is forbidden by the browser. Spring reports it as an error if allowCredentials is true and the origin is *. Taking over the origin of each request instead is the same as allowing everyone, only without the warning.

Since version 6, Spring Security loads the CSRF token lazily and masks it anew in each answer, against an attack called BREACH. For single page applications, this led to complicated settings. Since version 7, csrf(csrf -> csrf.spa()) sets up the cookie XSRF-TOKEN and the header X-XSRF-TOKEN in a suitable way.

SameSite=Lax on the session cookie prevents it from going along with a POST from a foreign page. Many browsers treat cookies without this statement as Lax. That is a good second layer, but it is no complete replacement: subdomains count as the same site, and older browsers behave differently.

A refused token gives 403. If the refusal is passed on to /error and this requires a login, a 401 comes out of it, and people search in the wrong place.

## CODE Production example
Two chains: the interface for apps uses tokens in the header, without a session and without CSRF. The web page uses a session cookie, so the protection stays on, in the form for single page applications.
```java
@Configuration
class TwoChains {
    @Bean
    @Order(1)
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        return http
                .securityMatcher("/api/**")
                .authorizeHttpRequests(rules -> rules.anyRequest().authenticated())
                .oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()))
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain web(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(rules -> rules
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.spa())
                .formLogin(Customizer.withDefaults())
                .build();
    }
}
```

## TABLE This or that
| Question | CORS | CSRF protection |
| What is it? | Loosening of a rule | Defence against an attack |
| Who enforces it? | The browser | The server |
| Needed when? | Page and API have different origins | Login by cookie |
| What if it is missing? | Own page does not work | Foreign page can act |
| Choose when | As few origins as possible | Always with cookies |

## TEXT Level 4: Architect
The best CORS setting is none. If the page and the interface lie behind the same address, for example /api through the same proxy, there is no second origin. This saves the preflight requests, too, which cost an additional trip each.

If several origins are necessary, keep the list in one place, preferably at the gateway. If gateway and service both set the headers, they appear twice, and browsers refuse the answer.

Test environments need care: an origin such as http://localhost:4200 does not belong in the production settings.

## TEXT A design decision
Angular runs under app.example, the interface under api.example, login by session cookie. Option one: CORS with cookies, plus CSRF token. Option two: a proxy, so that everything is under app.example. Option three: tokens in localStorage, then no CSRF.

The team chooses option two. CORS is no longer needed, the cookie can be SameSite=Strict or Lax, and the CSRF token stays as a second layer. Option three would exchange one risk for a bigger one: a foreign script could take the token with it.

## LIST Common mistakes
- CSRF switched off because "it gives 403". Open to forged requests. Send the token.
- CORS set to any origin. Every page can read. A short list.
- CORS only configured in Spring MVC. The preflight gets 401. http.cors as well.
- Changing with GET. No protection at all applies. POST, PUT, DELETE.
- Taking CORS for access protection. curl goes past it. Login and rights.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is an origin? | Protocol, host, port |
| Working | When does a preflight come? | Not simple: method, header, JSON |
| Advanced | When may CSRF be off? | No cookie for the login |
| Architect | How do you avoid CORS? | Same address by a proxy |

## LIST Remember
- CORS loosens, CSRF protection defends.
- CORS is enforced only by the browser.
- Cookies need CSRF protection.
- GET never changes anything.
- Never any origin together with cookies.
- A common address is the simplest.

# Questions

## THEORY MEDIUM
When may the protection against CSRF be switched off, and when not?
ANSWER: What matters is whether the browser adds the proof of login by itself. With a session cookie, and also with Basic, which the browser stores, it does; then the protection must stay on. If the client sets a token itself in the `Authorization` header, a foreign page cannot do this, as it does not know the token. Then it may be switched off. "It is a REST API" is no reason: if it uses a cookie, it can be attacked in just the same way. A JWT in a cookie is a cookie, too.
WHY: Most instructions on the net write `csrf.disable()` without a condition. In an interview, the condition is the actual answer.

## THEORY HARD
`https://evil.example` sends a `POST` as a form to `https://bank.example/transfer`. The bank does not permit any foreign origin by CORS. Is it protected?
ANSWER: Not by CORS. A form with a usual content type is a "simple" request: the browser sends it without asking beforehand and adds the cookie, depending on `SameSite`. The bank carries out the transfer. CORS only prevents the script on `evil.example` from reading the answer, which it does not need. Spring's CORS filter does refuse requests with a foreign `Origin`, if CORS is set up there, but this is not the purpose, and some requests contain no origin. The right protection is a CSRF token, plus `SameSite=Lax` or `Strict` as a second layer, and a repeated confirmation for transfers.
WHY: The same-origin policy protects reading and not sending. Whoever understands this sentence no longer confuses the two subjects.

## MULTIPLE_CHOICE HARD
Kim is logged in and sends a `POST` without a CSRF token. The rules contain only `anyRequest().authenticated()`, and the application uses the default error handling of Spring Boot. Kim logs in with Basic in every request. The client receives 401. Why not 403?
OPTIONS:
( ) The missing token makes the password invalid
( ) CSRF errors always have the status 401 in version 7
(*) The refusal is passed on to `/error`, and this requires a login that does not exist there
( ) Basic is not permitted together with CSRF protection
ANSWER: The CSRF filter runs before the login and refuses with 403. The container then calls `/error` internally. This dispatch goes through the rules as well, nobody is logged in yet, and so a 401 comes out.
WHY: With `dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()`, the 403 becomes visible. Without this knowledge, people look for hours for a mistake in the password.

## CODE_OUTPUT HARD
CORS permits only the origin `https://shop.example` with the methods GET and POST for `/api/**`. `/api/open` is accessible without a login. What are the status codes?
```bash
A='Origin: https://shop.example'; B='Origin: https://evil.example'
curl -s -o /dev/null -w '%{http_code}\n' localhost:8080/api/open
curl -s -o /dev/null -w '%{http_code}\n' -H "$A" localhost:8080/api/open
curl -s -o /dev/null -w '%{http_code}\n' -H "$B" localhost:8080/api/open
curl -s -o /dev/null -w '%{http_code}\n' -X OPTIONS -H "$A" \
     -H 'Access-Control-Request-Method: DELETE' localhost:8080/api/open
```
ANSWER: `200`, `200`, `403` and `403`. Without an `Origin`, it is not a CORS request. The permitted origin gets through. For a foreign one, Spring answers with "Invalid CORS request". In the last one, the origin is right, but the method DELETE is not permitted.
WHY: The first line shows that CORS protects nothing: whoever leaves out the header, or writes a permitted one into it, gets the answer. Only browsers cannot do that.

## SCENARIO HARD
After moving the surface to `https://app.example`, all calls to `https://api.example` fail with "blocked by CORS policy". A colleague suggests permitting all origins and switching off CSRF. The login uses a session cookie. What do you do?
ANSWER: The suggestion would make the error disappear and open the door. With a cookie, any page could then act in the name of the user.
- First look in the network view of the browser: does the preflight fail, with which status, or does only a header of the answer lack? 401 for `OPTIONS` means that CORS is missing in Spring Security.
- The best solution: a common address, with `/api` through the proxy of the surface. Then CORS is not needed.
- If two origins must remain: permit exactly `https://app.example`, with `allowCredentials`, only the methods and headers needed, and `http.cors(...)`.
- For the cookie: `Secure`, `HttpOnly`, `SameSite=Lax`. `app.example` and `api.example` belong to the same site, so it goes along.
- CSRF protection stays on, with `csrf.spa()`. For the second origin, the token must be readable for the page, for example by an endpoint, because it cannot read the cookie of the other host.
- An automatic test that calls with a permitted and a foreign origin.
WHY: The message in the browser sounds as if CORS were the obstacle. In fact, it is a missing permission, and the question is for whom one gives it.
