# Simple CRM

A small customer relationship manager: companies, contacts, deals and notes, with a deal pipeline.
It is one Spring Boot 3.5 application (Java 21, Maven) that serves a REST API under `/api/v1` and a
single-page web UI written in plain HTML, CSS and vanilla JavaScript (ES modules, no build step, no
CDN, works offline).

All data lives in memory. Restarting the app resets it. By default the app loads sample data at
startup so there is something to look at.

## Prerequisites

- Java 21 (JDK)
- Maven 3.9 or newer

Check with `java -version` and `mvn -v`; Maven must report Java 21.

> Tip for a Homebrew setup: Homebrew's `maven` runs on the newest `openjdk`, and `openjdk@21` is
> keg-only. Point Maven at JDK 21 first:
>
> ```sh
> export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
> export PATH="/opt/homebrew/opt/openjdk@21/bin:$PATH"
> ```

## Run it

```sh
mvn spring-boot:run
```

Then open <http://localhost:8080>.

| What | URL |
| --- | --- |
| Web UI | <http://localhost:8080/> |
| Swagger UI | <http://localhost:8080/swagger-ui.html> |
| OpenAPI JSON | <http://localhost:8080/v3/api-docs> |
| REST API base | <http://localhost:8080/api/v1> |

Other ways to run:

```sh
# Build and run all tests
mvn clean verify

# Start without sample data
mvn spring-boot:run -Dspring-boot.run.arguments=--crm.seed=false

# Use another port
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081

# Run the packaged jar
java -jar target/crm-0.0.1-SNAPSHOT.jar
```

### Sample data

`SeedDataLoader` (enabled by `crm.seed=true`, the default in `application.properties`) creates
5 companies, 10 contacts (3 of them without a company), 12 deals spread over all five stages, and
6 notes. It goes through the services, so the same validation rules apply as for the API. Set
`crm.seed=false` to start with an empty store.

CURL_SECTION

UI_SECTION

## Architecture

```
com.example.crm
  model/        Company, Contact, Deal, Note, Stage (enum)
  dto/          request and response records, PipelineReport
  repository/   InMemoryRepository<T> + one repository per entity
  service/      business rules and referential integrity
  web/          REST controllers under /api/v1
  error/        exceptions + global @RestControllerAdvice
  SeedDataLoader, CrmApplication
src/main/resources/static/   the web UI (index.html, css/, js/)
```

- **Layers.** Controllers validate request records with `@Valid` and delegate to services.
  Services own the rules (unique email, references must exist, no deleting records others still
  reference, pipeline totals) and return response records. Repositories only store and query.
- **In-memory, thread-safe storage.** `InMemoryRepository<T>` keeps entities in a
  `ConcurrentHashMap<Long, T>` and hands out ids from an `AtomicLong`. Nothing is persisted.
- **Error model.** Every error is an RFC 7807 `ProblemDetail` (`application/problem+json`).
  400 for validation errors, with an `errors` map of field name to message (bean validation, and
  ids in the body that do not exist); 404 for an unknown id in the path; 409 for a duplicate email or
  for deleting a company or contact that is still referenced.
- **Static UI.** Spring Boot serves `static/` as-is. `js/app.js` is a hash router
  (`#/dashboard`, `#/contacts`, `#/contacts/:id`, `#/companies`, `#/deals`) that renders one view
  module from `js/views/` at a time. `js/api.js` wraps `fetch` and turns ProblemDetail responses
  into `ApiError`s; `js/ui.js` has the shared table, modal, form, toast and formatting helpers.
  User text is always inserted as text nodes, never as raw HTML.

## Future extensions (not built)

These are left out on purpose to keep the app simple:

- Authentication and authorization (users, roles, per-user data)
- Pagination and sorting for list endpoints
- Soft deletes and an audit trail
- Asynchronous processing (events, background jobs, notifications)
- Persistence in a real database (data currently resets on restart)
