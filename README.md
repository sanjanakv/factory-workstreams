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

## REST API examples

Base path `/api/v1`. The examples run in order against a freshly started app with the sample data
(ids depend on that). Responses are shown pretty-printed; timestamps will differ. Error responses are
RFC 7807 ProblemDetail documents with content type `application/problem+json`.

```sh
BASE=http://localhost:8080/api/v1
```

### Companies

List companies:

```sh
curl -s $BASE/companies
```

```
[
  {"id": 1, "name": "Acme Robotics", "industry": "Manufacturing", "website": "https://acme-robotics.example.com", "createdAt": "2026-12-17T13:16:41.245629Z"},
  {"id": 2, "name": "Northwind Traders", "industry": "Wholesale", "website": "https://northwind.example.com", "createdAt": "2026-12-17T13:16:41.245659Z"},
  {"id": 3, "name": "Globex Health", "industry": "Healthcare", "website": "https://globex-health.example.com", "createdAt": "2026-12-17T13:16:41.245662Z"},
  {"id": 4, "name": "Initech Software", "industry": "Software", "website": "https://initech.example.com", "createdAt": "2026-12-17T13:16:41.245665Z"},
  {"id": 5, "name": "Blue Harbor Logistics", "industry": "Logistics", "website": "https://blueharbor.example.com", "createdAt": "2026-12-17T13:16:41.245668Z"}
]
```

Get one company:

```sh
curl -s $BASE/companies/1
```

```
{
  "id": 1,
  "name": "Acme Robotics",
  "industry": "Manufacturing",
  "website": "https://acme-robotics.example.com",
  "createdAt": "2026-12-17T13:16:41.245629Z"
}
```

Create a company (201 with a Location header):

```sh
curl -si -X POST $BASE/companies -H 'Content-Type: application/json' \
  -d '{"name":"Umbrella Labs","industry":"Biotech","website":"https://umbrella.example.com"}'
```

```
HTTP/1.1 201
Location: http://localhost:8080/api/v1/companies/6
Content-Type: application/json

{
  "id": 6,
  "name": "Umbrella Labs",
  "industry": "Biotech",
  "website": "https://umbrella.example.com",
  "createdAt": "2026-12-17T13:16:41.635557Z"
}
```

Update a company (PUT replaces all fields):

```sh
curl -s -X PUT $BASE/companies/6 -H 'Content-Type: application/json' \
  -d '{"name":"Umbrella Labs","industry":"Biotechnology","website":"https://umbrella.example.com"}'
```

```
{
  "id": 6,
  "name": "Umbrella Labs",
  "industry": "Biotechnology",
  "website": "https://umbrella.example.com",
  "createdAt": "2026-12-17T13:16:41.635557Z"
}
```

Delete a company (204, no body):

```sh
curl -si -X DELETE $BASE/companies/6
```

```
HTTP/1.1 204
```

Error: missing name (400 with per-field `errors`):

```sh
curl -s -X POST $BASE/companies -H 'Content-Type: application/json' -d '{"name":""}'
```

```
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/api/v1/companies",
  "errors": {
    "name": "must not be blank"
  }
}
```

Error: unknown id (404):

```sh
curl -s $BASE/companies/999
```

```
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "Company with id 999 not found",
  "instance": "/api/v1/companies/999"
}
```

Error: deleting a company that contacts still reference (409):

```sh
curl -s -X DELETE $BASE/companies/1
```

```
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "Company 1 cannot be deleted because contacts reference it",
  "instance": "/api/v1/companies/1"
}
```

### Contacts

Search contacts (first name, last name, full name or email, case-insensitive):

```sh
curl -s "$BASE/contacts?search=acme"
```

```
[
  {"id": 1, "firstName": "Maria", "lastName": "Garcia", "email": "maria.garcia@acme-robotics.example.com", "phone": "+1 415 555 0101", "companyId": 1, "companyName": "Acme Robotics", "createdAt": "2026-12-17T13:16:41.245832Z"},
  {"id": 2, "firstName": "James", "lastName": "Chen", "email": "james.chen@acme-robotics.example.com", "phone": "+1 415 555 0102", "companyId": 1, "companyName": "Acme Robotics", "createdAt": "2026-12-17T13:16:41.245904Z"}
]
```

Get one contact (`companyName` is filled in from the company):

```sh
curl -s $BASE/contacts/1
```

```
{
  "id": 1,
  "firstName": "Maria",
  "lastName": "Garcia",
  "email": "maria.garcia@acme-robotics.example.com",
  "phone": "+1 415 555 0101",
  "companyId": 1,
  "companyName": "Acme Robotics",
  "createdAt": "2026-12-17T13:16:41.245832Z"
}
```

Create a contact:

```sh
curl -si -X POST $BASE/contacts -H 'Content-Type: application/json' \
  -d '{"firstName":"Ravi","lastName":"Shah","email":"ravi.shah@northwind.example.com","phone":"+44 20 7946 0111","companyId":2}'
```

```
HTTP/1.1 201
Location: http://localhost:8080/api/v1/contacts/11
Content-Type: application/json

{
  "id": 11,
  "firstName": "Ravi",
  "lastName": "Shah",
  "email": "ravi.shah@northwind.example.com",
  "phone": "+44 20 7946 0111",
  "companyId": 2,
  "companyName": "Northwind Traders",
  "createdAt": "2026-12-17T13:16:41.808642Z"
}
```

Update a contact (here: remove the phone and the company):

```sh
curl -s -X PUT $BASE/contacts/11 -H 'Content-Type: application/json' \
  -d '{"firstName":"Ravi","lastName":"Shah","email":"ravi.shah@northwind.example.com","phone":null,"companyId":null}'
```

```
{
  "id": 11,
  "firstName": "Ravi",
  "lastName": "Shah",
  "email": "ravi.shah@northwind.example.com",
  "phone": null,
  "companyId": null,
  "companyName": null,
  "createdAt": "2026-12-17T13:16:41.808642Z"
}
```

Notes for a contact, newest first:

```sh
curl -s $BASE/contacts/1/notes
```

```
[
  {"id": 2, "contactId": 1, "body": "Sent pilot pricing. Follow up next Tuesday.", "createdAt": "2026-12-17T13:16:41.246770Z"},
  {"id": 1, "contactId": 1, "body": "Intro call went well. Interested in a pilot for their Denver warehouse.", "createdAt": "2026-12-17T13:16:41.246753Z"}
]
```

Delete a contact:

```sh
curl -si -X DELETE $BASE/contacts/11
```

```
HTTP/1.1 204
```

Error: validation (400):

```sh
curl -s -X POST $BASE/contacts -H 'Content-Type: application/json' \
  -d '{"firstName":"","lastName":"Doe","email":"not-an-email"}'
```

```
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/api/v1/contacts",
  "errors": {
    "email": "must be a well-formed email address",
    "firstName": "must not be blank"
  }
}
```

Error: company in the body does not exist (400, reported against the field):

```sh
curl -s -X POST $BASE/contacts -H 'Content-Type: application/json' \
  -d '{"firstName":"Jo","lastName":"Doe","email":"jo@example.com","companyId":99}'
```

```
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/api/v1/contacts",
  "errors": {
    "companyId": "Company 99 does not exist"
  }
}
```

Error: duplicate email, compared case-insensitively (409):

```sh
curl -s -X POST $BASE/contacts -H 'Content-Type: application/json' \
  -d '{"firstName":"Maria","lastName":"Garcia","email":"MARIA.GARCIA@acme-robotics.example.com"}'
```

```
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "A contact with email MARIA.GARCIA@acme-robotics.example.com already exists",
  "instance": "/api/v1/contacts"
}
```

Error: deleting a contact that deals or notes reference (409):

```sh
curl -s -X DELETE $BASE/contacts/1
```

```
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "Contact 1 cannot be deleted because deals and notes reference it",
  "instance": "/api/v1/contacts/1"
}
```

Error: notes for an unknown contact (404):

```sh
curl -s $BASE/contacts/999/notes
```

```
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "Contact with id 999 not found",
  "instance": "/api/v1/contacts/999/notes"
}
```

### Deals

Filter deals by stage:

```sh
curl -s "$BASE/deals?stage=PROPOSAL"
```

```
[
  {"id": 6, "title": "ERP migration", "amount": 120000, "stage": "PROPOSAL", "contactId": 6, "contactName": "Daniel Okafor", "createdAt": "2026-12-17T13:16:41.246623Z", "updatedAt": "2026-12-17T13:16:41.246623Z"},
  {"id": 7, "title": "Bulk supply agreement", "amount": 58750.50, "stage": "PROPOSAL", "contactId": 3, "contactName": "Priya Patel", "createdAt": "2026-12-17T13:16:41.246626Z", "updatedAt": "2026-12-17T13:16:41.246626Z"},
  {"id": 8, "title": "Telehealth licences", "amount": 27500, "stage": "PROPOSAL", "contactId": 5, "contactName": "Sofia Rossi", "createdAt": "2026-12-17T13:16:41.246628Z", "updatedAt": "2026-12-17T13:16:41.246628Z"}
]
```

Filter deals by contact (filters can be combined: `?stage=WON&contactId=1`):

```sh
curl -s "$BASE/deals?contactId=1"
```

```
[
  {"id": 1, "title": "Warehouse automation pilot", "amount": 25000, "stage": "LEAD", "contactId": 1, "contactName": "Maria Garcia", "createdAt": "2026-12-17T13:16:41.246417Z", "updatedAt": "2026-12-17T13:16:41.246417Z"},
  {"id": 9, "title": "Annual support renewal", "amount": 15000, "stage": "WON", "contactId": 1, "contactName": "Maria Garcia", "createdAt": "2026-12-17T13:16:41.246631Z", "updatedAt": "2026-12-17T13:16:41.246631Z"}
]
```

Create a deal (stage defaults to LEAD):

```sh
curl -si -X POST $BASE/deals -H 'Content-Type: application/json' \
  -d '{"title":"Spare parts subscription","amount":12000,"contactId":2}'
```

```
HTTP/1.1 201
Location: http://localhost:8080/api/v1/deals/13
Content-Type: application/json

{
  "id": 13,
  "title": "Spare parts subscription",
  "amount": 12000,
  "stage": "LEAD",
  "contactId": 2,
  "contactName": "James Chen",
  "createdAt": "2026-12-17T13:16:41.986639Z",
  "updatedAt": "2026-12-17T13:16:41.986639Z"
}
```

Move a deal to another stage:

```sh
curl -s -X PATCH $BASE/deals/13/stage -H 'Content-Type: application/json' -d '{"stage":"WON"}'
```

```
{
  "id": 13,
  "title": "Spare parts subscription",
  "amount": 12000,
  "stage": "WON",
  "contactId": 2,
  "contactName": "James Chen",
  "createdAt": "2026-12-17T13:16:41.986639Z",
  "updatedAt": "2026-12-17T13:16:42.009741Z"
}
```

Update a deal (a missing `stage` keeps the current stage):

```sh
curl -s -X PUT $BASE/deals/13 -H 'Content-Type: application/json' \
  -d '{"title":"Spare parts subscription (2 years)","amount":22000,"contactId":2}'
```

```
{
  "id": 13,
  "title": "Spare parts subscription (2 years)",
  "amount": 22000,
  "stage": "WON",
  "contactId": 2,
  "contactName": "James Chen",
  "createdAt": "2026-12-17T13:16:41.986639Z",
  "updatedAt": "2026-12-17T13:16:42.031330Z"
}
```

Delete a deal:

```sh
curl -si -X DELETE $BASE/deals/13
```

```
HTTP/1.1 204
```

Error: validation (400):

```sh
curl -s -X POST $BASE/deals -H 'Content-Type: application/json' \
  -d '{"title":"","amount":-5,"contactId":1}'
```

```
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/api/v1/deals",
  "errors": {
    "amount": "must be greater than or equal to 0",
    "title": "must not be blank"
  }
}
```

Error: contact in the body does not exist (400):

```sh
curl -s -X POST $BASE/deals -H 'Content-Type: application/json' \
  -d '{"title":"Consulting","amount":500,"contactId":99}'
```

```
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/api/v1/deals",
  "errors": {
    "contactId": "Contact 99 does not exist"
  }
}
```

Error: unknown stage (400):

```sh
curl -s -X PATCH $BASE/deals/1/stage -H 'Content-Type: application/json' -d '{"stage":"NOPE"}'
```

```
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/api/v1/deals/1/stage",
  "errors": {
    "stage": "must be one of LEAD, QUALIFIED, PROPOSAL, WON, LOST"
  }
}
```

Error: unknown stage in a filter (400):

```sh
curl -s "$BASE/deals?stage=nope"
```

```
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Invalid value 'nope' for parameter 'stage'",
  "instance": "/api/v1/deals",
  "errors": {
    "stage": "must be one of LEAD, QUALIFIED, PROPOSAL, WON, LOST"
  }
}
```

Error: unknown id (404):

```sh
curl -s $BASE/deals/999
```

```
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "Deal with id 999 not found",
  "instance": "/api/v1/deals/999"
}
```

### Notes

List all notes:

```sh
curl -s $BASE/notes
```

```
[
  {"id": 1, "contactId": 1, "body": "Intro call went well. Interested in a pilot for their Denver warehouse.", "createdAt": "2026-12-17T13:16:41.246753Z"},
  {"id": 2, "contactId": 1, "body": "Sent pilot pricing. Follow up next Tuesday.", "createdAt": "2026-12-17T13:16:41.246770Z"},
  {"id": 3, "contactId": 6, "body": "ERP migration must finish before the Q3 audit. The CFO signs off.", "createdAt": "2026-12-17T13:16:41.246773Z"},
  {"id": 4, "contactId": 3, "body": "Lost the seasonal deal on price. Keep in touch for next year's tender.", "createdAt": "2026-12-17T13:16:41.246779Z"},
  {"id": 5, "contactId": 8, "body": "Freelance designer, referred by Emma Johansson.", "createdAt": "2026-12-17T13:16:41.246780Z"},
  {"id": 6, "contactId": 9, "body": "Met at a SaaS conference. Wants a demo in January.", "createdAt": "2026-12-17T13:16:41.246782Z"}
]
```

Create a note:

```sh
curl -si -X POST $BASE/notes -H 'Content-Type: application/json' \
  -d '{"contactId":3,"body":"Asked for a revised quote on the bulk supply agreement."}'
```

```
HTTP/1.1 201
Location: http://localhost:8080/api/v1/notes/7
Content-Type: application/json

{
  "id": 7,
  "contactId": 3,
  "body": "Asked for a revised quote on the bulk supply agreement.",
  "createdAt": "2026-12-17T13:16:42.225843Z"
}
```

Get one note:

```sh
curl -s $BASE/notes/7
```

```
{
  "id": 7,
  "contactId": 3,
  "body": "Asked for a revised quote on the bulk supply agreement.",
  "createdAt": "2026-12-17T13:16:42.225843Z"
}
```

Update a note:

```sh
curl -s -X PUT $BASE/notes/7 -H 'Content-Type: application/json' \
  -d '{"contactId":3,"body":"Asked for a revised quote. Sent it on Friday."}'
```

```
{
  "id": 7,
  "contactId": 3,
  "body": "Asked for a revised quote. Sent it on Friday.",
  "createdAt": "2026-12-17T13:16:42.225843Z"
}
```

Delete a note:

```sh
curl -si -X DELETE $BASE/notes/7
```

```
HTTP/1.1 204
```

Error: blank body (400):

```sh
curl -s -X POST $BASE/notes -H 'Content-Type: application/json' -d '{"contactId":3,"body":" "}'
```

```
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/api/v1/notes",
  "errors": {
    "body": "must not be blank"
  }
}
```

Error: contact does not exist (400):

```sh
curl -s -X POST $BASE/notes -H 'Content-Type: application/json' -d '{"contactId":99,"body":"Hello"}'
```

```
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "instance": "/api/v1/notes",
  "errors": {
    "contactId": "Contact 99 does not exist"
  }
}
```

### Pipeline report

Deal count and total amount per stage (all five stages, always in this order):

```sh
curl -s $BASE/reports/pipeline
```

```
{
  "stages": [
    {"stage": "LEAD", "count": 3, "totalAmount": 48300},
    {"stage": "QUALIFIED", "count": 2, "totalAmount": 78000},
    {"stage": "PROPOSAL", "count": 3, "totalAmount": 206250.50},
    {"stage": "WON", "count": 2, "totalAmount": 79000},
    {"stage": "LOST", "count": 2, "totalAmount": 40900}
  ],
  "totalCount": 12,
  "totalAmount": 452450.50
}
```

### Other errors

Malformed JSON (400, no `errors` map):

```sh
curl -s -X POST $BASE/companies -H 'Content-Type: application/json' -d '{"name":'
```

```
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Malformed JSON request body",
  "instance": "/api/v1/companies"
}
```

## Using the web UI

Open <http://localhost:8080/>. The header links to the four main views. Each view has its own hash
route (for example `#/deals`), so the browser's back and forward buttons and bookmarks work, and an
unknown route shows "Page not found". The layout works on a phone, every form field has a label, and
modals close with Escape, the close button or a click on the backdrop.

- **Dashboard** (`#/dashboard`): an "All deals" card with the total number and amount of deals,
  then one card per stage (Lead, Qualified, Proposal, Won, Lost) with its deal count and total
  amount, from `GET /api/v1/reports/pipeline`. With no deals it links to the Deals view.
- **Contacts** (`#/contacts`): a table with name, email, phone, company name and actions. Type in
  the search box to filter by name or email; the list updates shortly after you stop typing.
  **Add contact** opens a form in a modal (the company is picked from a list, or "No company").
  Each row has **Edit** and **Delete**; delete asks for confirmation. Click a name to open the contact.
- **Contact detail** (`#/contacts/:id`): the contact's email, phone, company and creation date, with
  **Edit** and **Delete** buttons; a table of their deals (title, stage, amount, last update); and a
  notes timeline, newest first, under an **Add note** form.
- **Companies** (`#/companies`): a table with name, industry, website and creation date, plus
  **Add company**, **Edit** and **Delete**.
- **Deals** (`#/deals`): a board with one column per stage, each showing its deal count and total.
  Every card shows the title, amount and contact (a link to the contact), a **Stage** dropdown, and
  **Edit** and **Delete**. Picking another stage in the dropdown moves the deal (`PATCH
  /deals/{id}/stage`) and the card moves to that column. The **Contact** filter above the board shows
  one contact's deals, with a count and total for the filtered set; **Add deal** then starts with that
  contact already selected.

Forms check required fields and formats in the browser before sending, so most mistakes (an empty
required field, an email without `@`) are shown under the field straight away. When the server
rejects a value the browser accepted, its message appears under the same field instead; for example,
an email whose part before the `@` is longer than 64 characters gets "must be a well-formed email
address" under Email. Other errors appear as toast messages in the corner: a duplicate email ("A
contact with email … already exists", 409), deleting a contact that has deals or notes, or a company
that still has contacts (409), a record that no longer exists (404), or a lost connection. Every
list shows a loading message while it loads and a short message when it is empty.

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
  module from `js/views/` at a time (`views/common.js` and `views/contact-form.js` hold code the
  views share, such as the form modal and the contact form). `js/api.js` wraps `fetch` and turns
  ProblemDetail responses into `ApiError`s; `js/ui.js` has the shared table, modal, form, toast and formatting helpers.
  User text is always inserted as text nodes, never as raw HTML.

## Future extensions (not built)

These are left out on purpose to keep the app simple:

- Authentication and authorization (users, roles, per-user data)
- Pagination and sorting for list endpoints
- Soft deletes and an audit trail
- Asynchronous processing (events, background jobs, notifications)
- Persistence in a real database (data currently resets on restart)
