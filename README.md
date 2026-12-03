# Scala Todo API

[![Unit Tests](https://github.com/ABaulderstone/scala-todo-api/actions/workflows/unit-tests.yml/badge.svg?branch=main)](https://github.com/ABaulderstone/scala-todo-api/actions/workflows/unit-tests.yml)
[![Integration Tests](https://github.com/ABaulderstone/scala-todo-api/actions/workflows/integration-tests.yml/badge.svg?branch=main)](https://github.com/ABaulderstone/scala-todo-api/actions/workflows/integration-tests.yml)
![Scala 3.3](https://img.shields.io/badge/Scala-3.3-DC322F?logo=scala&logoColor=white)
![Play 3.0](https://img.shields.io/badge/Play-3.0-92D13D)
![Java 21](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)

A REST API built with Scala 3, Play Framework and Slick. An exercise in learning some of the JVM landscape beyond Java and Spring

## Why a todo app (again)

When I'm trying to learn a new stack, I like to give the mechanics of the stack my full attention rather than getting bogged down in a domain. I know exactly what a todo app should do, so every time I got stuck it was Scala or Play that had me stuck, not the problem.

I've been pretty heavily working in Java/Spring for the last five years. Spring does a lot for you, and I like it for that. It also means you can go a long time without thinking about what `@RestController`, `@Valid` or `@ControllerAdvice` are actually doing for you.

Play does a lot less for you. You wire more by hand, so you have to understand what you're wiring.

So the rule for this project was **build it the way I'd build it in Spring, then find the Scala way to do it**. Where Play has a different idea, I tried to understand why before reaching for familiar Spring patterns. The code comments are full of "this is roughly `@ConfigurationProperties`" notes. They're there for me first, but they should also help any other Spring developer find their way around.

## Running it

You'll need Java 21, sbt and Docker.

```bash
docker compose up -d
sbt run
```

Unsafe requests need a CSRF token, so a quick smoke test with `curl` looks like this:

```bash
TOKEN=$(curl -s -c jar.txt localhost:9000/api/csrf | sed 's/.*"token":"\([^"]*\)".*/\1/')

curl -s -b jar.txt -c jar.txt -H "X-XSRF-TOKEN: $TOKEN" -H 'Content-Type: application/json' \
  -d '{"email":"me@example.com","password":"password123"}' localhost:9000/api/auth/register

curl -s -b jar.txt -c jar.txt -H "X-XSRF-TOKEN: $TOKEN" -H 'Content-Type: application/json' \
  -d '{"email":"me@example.com","password":"password123"}' localhost:9000/api/auth/login

curl -s -b jar.txt localhost:9000/api/auth/me

curl -s -b jar.txt -c jar.txt -H "X-XSRF-TOKEN: $TOKEN" -H 'Content-Type: application/json' \
  -d '{"name":"Work"}' localhost:9000/api/categories

curl -s -b jar.txt localhost:9000/api/categories
```

### Tests

```bash
sbt test      # unit tests
sbt it/test   # integration tests (needs Docker running)
```

### Configuration

The defaults are for local development only. Override them with environment variables:

| Variable                | Purpose                                       |
| ----------------------- | --------------------------------------------- |
| `APPLICATION_SECRET`    | Play secret, also used to sign JWTs           |
| `DATABASE_URL`          | JDBC URL                                      |
| `DATABASE_USER`         | Database user                                 |
| `DATABASE_PASSWORD`     | Database password                             |
| `AUTH_COOKIE_SECURE`    | Set to `true` anywhere that isn't `localhost` |
| `EVOLUTIONS_AUTO_APPLY` | Turn off auto-migrations in production        |

## Project layout

The code is organized by feature, not by layer.
This is opinionated but I like to keep things in domains, makes it easier to reason about splitting into microservices and it can help when you have a team with ownership of certain features

```
app/
├── auth/          # controller, service, request DTOs
├── users/         # model, Slick table, repository, domain errors
├── categories/    # controller, service, rules, DTOs, Slick table, repository, domain errors
└── common/
    ├── errors/    # AppError, ProblemDetail, global error handler
    ├── http/      # ApiController base, health check
    ├── json/      # reusable validators (trimmed strings, normalised emails)
    ├── security/  # JWT, cookies, CSRF, bcrypt, AuthenticatedAction
    └── db/        # Postgres error extractors
conf/              # routes, application.conf, evolutions
test/              # unit tests
it/                # integration tests (own sbt subproject)
```

## What's in here so far

The auth and categories slices are done and properly tested. The todos themselves are next.

| Endpoint                     | What it does                                       |
| ---------------------------- | -------------------------------------------------- |
| `GET  /health`               | Liveness check                                     |
| `GET  /api/csrf`             | Issues a CSRF token (cookie and body)              |
| `POST /api/auth/register`    | Creates a user                                     |
| `POST /api/auth/login`       | Sets an `HttpOnly`, `SameSite=Strict` JWT cookie   |
| `POST /api/auth/logout`      | Clears the cookie                                  |
| `GET  /api/auth/me`          | Returns the current user (requires authentication) |
| `GET  /api/categories`       | Lists your categories, sorted by name              |
| `POST /api/categories`       | Creates a category (201 with a `Location` header)  |
| `GET  /api/categories/:id`   | Returns one of your categories                     |
| `PUT  /api/categories/:id`   | Renames one of your categories                     |
| `DELETE /api/categories/:id` | Deletes one of your categories (204)               |

All the category endpoints require authentication, and everything is scoped to the current user. Asking for someone else's category gets the same 404 as asking for one that doesn't exist.

## The bits I'm proud of

### Errors that look like Spring

Every error is an [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457) response, in the same shape Spring 6 produces. That includes validation failures, domain errors, unknown routes, CSRF rejections and unhandled exceptions. A frontend written against a Spring API shouldn't be able to tell the difference.

```http
POST /api/auth/register
{"email": "nope", "password": "x"}
```

```json
{
  "type": "https://todo-api.example.com/problems/validation-failed",
  "title": "Bad Request",
  "status": 400,
  "detail": "The request contains invalid fields",
  "instance": "/api/auth/register",
  "errors": {
    "email": ["must be a valid email address"],
    "password": ["must be at least 8 characters"]
  }
}
```

Domain errors are plain Scala 3 `enum`s that extend an `AppError` trait. They're never thrown. Services return `Future[Either[AppError, A]]`, and a small extension method on `ApiController` turns the `Left` into a problem response. This is the part of Scala/Play that won me over: the compiler makes you deal with failure, where Spring makes you remember to.

```scala
def register: Action[Credentials] = Action.async(jsonBody[Credentials]) { implicit request =>
  authService.register(request.body).toResult { user =>
    Created(Json.toJson(UserResponse.from(user)))
  }
}
```

`jsonBody[A]` is my stand-in for `@Valid @RequestBody`. The body is parsed and validated before the action runs, and any failure maps straight to the 400 above. No `BindingResult`, no exception handler.

Unhandled exceptions get a 500 with a random `errorId`. The stack trace goes to the logs, not the client.

### Auth

- **JWT in an `HttpOnly`, `SameSite=Strict` cookie**, never in `localStorage` and never in a response body.
- **CSRF protection with the double-submit cookie pattern.** The SPA reads `XSRF-TOKEN` and echoes it back in `X-XSRF-TOKEN`. That covers login too, because login CSRF is a real thing.
- **No user enumeration through timing.** Logging in with an unknown email still runs a bcrypt check against a dummy hash, so "no such user" and "wrong password" take the same time and return the same 401.
- **bcrypt at 12 rounds**, two more than Spring's default
- **Case-insensitive unique emails**, enforced by a unique index on `lower(email)` in Postgres rather than trusting the application to check first. A custom extractor turns the constraint violation into a 409:

  ```scala
  .recover { case PostgresErrors.UniqueViolation(_) => Left(UserError.EmailTaken) }
  ```

- **Defensive headers**: a locked-down CSP, `X-Frame-Options: DENY`, `nosniff` and `no-referrer`.
- **`AuthenticatedAction`** is Play's answer to a security filter chain. It's an `ActionRefiner` that either turns a `Request` into a `UserRequest` carrying the user id, or stops early with a 401.

### Categories: business rules that hold under concurrency

Realistically concurrency wouldn't be a concern for an app like this because why would one user be making multiple requests at the same time, but it's a good **learning moment**

Each user gets at most 5 categories, and names are unique per user, ignoring case. Both rules come back as 409 problem details (`category-limit-reached` and `category-name-taken`).

The name rule works the same way as emails: a unique index on `(user_id, lower(name))`, with the constraint violation turned into a `CategoryError.DuplicateName`.

The limit is the interesting one. The naive version is "count, then insert", which lets two concurrent requests both see 4 and both insert. In Spring I'd probably reach for `@Transactional` plus a pessimistic lock and hope I'd remembered the isolation rules. Here the rule itself lives in `CategoryRules`, a plain object with no dependencies:

```scala
def checkCanCreate(existingCount: Int): Either[CategoryError, Unit] =
  if (existingCount >= MaxCategoriesPerUser) Left(CategoryError.LimitReached(MaxCategoriesPerUser))
  else Right(())
```

The service passes that function into the repository as a guard, and the repository runs it inside a single transaction:

```scala
val action = for {
  _      <- UserTable.query.filter(_.id === userId).forUpdate.result // lock this user's row
  count  <- owned(userId).length.result
  result <- guard(count) match {
    case Left(error) => DBIO.successful(Left(error))
    case Right(())   => insert.map(Right(_))
  }
} yield result

db.run(action.transactionally)
```

`SELECT ... FOR UPDATE` on the user row serializes category creation per user, so the count can't change between reading it and inserting. Slick's `DBIO` was the other lightbulb moment: it's a _description_ of database work, so composing it in a `for` and running it `.transactionally` is the explicit version of what `@Transactional` hides. There's an integration test that fires concurrent creates at the same user and checks only 5 land.

### Time is injected, so it's testable

A `java.time.Clock` is bound in the Guice module (the equivalent of a `Clock` `@Bean`). It's passed to the JWT library, so the unit tests can mint a token at 09:00 and check it's rejected at 10:00:01 without anyone calling `Thread.sleep`.

### Tests against the real thing

The project has two test suites, which run as separate CI jobs on every PR:

- **Unit tests** (`sbt test`) cover DTO parsing and validation, JWT issuing and expiry, problem detail rendering, and the category rules and service (against an in-memory repository). They're fast and don't need Docker.
- **Integration tests** (`sbt it/test`) are the Play version of `@SpringBootTest(webEnvironment = RANDOM_PORT)`. They start a real Play server on a real port against a real Postgres from **Testcontainers**, and drive it with **RestAssured**. A small `Browser` helper keeps a cookie jar and a CSRF token, so the tests behave like an actual client: hardened cookies, tampered tokens, CSRF mismatches, CORS preflights for a separate SPA origin, and category CRUD, limits, duplicate names and ownership checks across two users. They run in their own sbt subproject, which is what sbt recommends since 1.9 deprecated the `IntegrationTest` configuration.

## If you know Spring

| Spring Boot                                   | Here                                                               |
| --------------------------------------------- | ------------------------------------------------------------------ |
| `@RestController`                             | `ApiController` (extends Play's `AbstractController`)              |
| `@Valid @RequestBody`                         | `jsonBody[A]` body parser with a Play JSON `Reads[A]`              |
| `@ControllerAdvice` / `ProblemDetail`         | `ProblemErrorHandler` and `ProblemDetail`                          |
| `@ConfigurationProperties`                    | `AuthConfig.fromConfiguration`, a typed view of `application.conf` |
| `@Bean` / component scanning                  | Guice `Module`, with explicit bindings                             |
| `SecurityContextHolder`                       | `UserRequest`, which carries the `userId` on the request itself    |
| Spring Data JPA repository                    | A `UserRepository` trait (the port) and a Slick implementation     |
| `@Transactional` + `@Lock(PESSIMISTIC_WRITE)` | A composed `DBIO` run `.transactionally`, with `.forUpdate`        |
| `@ManyToOne`                                  | A Slick `foreignKey` on the table definition                       |
| Flyway / Liquibase                            | Play Evolutions (`conf/evolutions`)                                |
| `@SpringBootTest` with Testcontainers         | `GuiceOneServerPerSuite` with Testcontainers and RestAssured       |

## What's next

- A small SPA to prove the CORS and CSRF setup works in a real browser and not just in RestAssured.
- Email verification on register, which closes the last enumeration gap (registering with an existing email currently returns a 409).

## Thoughts

Shifting from an OOP to a Functional mindset is pretty tough. And I definitely have felt humbled trying to get all of this into my head. But once you see the power of things like folding errors, flatMap on Futures, exhaustive pattern matching etc it's really hard to go back. About 18 months ago I taught some rudimentary Scala and play and the first thing I did was create my own `Either` class in Java. The more I work on this the more I enjoy it
