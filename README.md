# Wiremit Transfers Service

A USD transfer service for sending money to saved recipients. The project includes a REST API, PostgreSQL schema and sample data, reporting queries, and a browser screen for creating and viewing transfers.

The implementation focuses on backend validation, database integrity, and a reproducible local setup. The API checks recipient ownership and the database enforces it using a composite foreign key. The browser calls the same API used by other clients.

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot, Spring MVC |
| Validation and persistence | Jakarta Bean Validation, Spring Data JPA, Hibernate |
| Database | PostgreSQL 16 |
| Frontend | HTML, CSS, and vanilla JavaScript with the browser Fetch API |
| Build and tests | Maven Wrapper, JUnit, MockMvc, and PostgreSQL Testcontainers |
| Local runtime and CI | Docker Compose and GitHub Actions |

## Start from scratch

### Prerequisites

- Git and a terminal. The examples below work in Git Bash.
- Docker Desktop running with Linux containers, or Docker Engine with the Compose plugin.
- Internet access on the first build to download base images and Maven dependencies.

The Docker build supplies Java and Maven. Install Java 21 separately if you want to run the Maven tests directly on your computer.

Clone the repository and open a terminal in its root directory, where `docker-compose.yml` is located. Then run:

```bash
docker compose version
[ -f .env ] || cp .env.example .env
docker compose -p wiremit-demo up --build -d
docker compose -p wiremit-demo ps
```

Use a new Compose project name if `wiremit-demo` already has a database volume from a previous run. A new project name creates a separate database volume and preserves existing ones. If another local service already uses port `8080`, change `APP_PORT` in `.env`, for example to `8081`, and use that port in the URLs below.

PostgreSQL runs `db/schema.sql` and then `db/sample-data.sql` when it initializes an empty database volume. The API starts after the database passes its health check.

Check the API after it starts:

```bash
curl -i http://localhost:8080/health
```

Expect `200 OK` and `{"status":"ok"}`. Open [http://localhost:8080/](http://localhost:8080/) for the transfer screen. If the health check fails, inspect the service logs:

```bash
docker compose -p wiremit-demo logs --tail=100 api db
```

### Environment variables

| Variable | Purpose |
|---|---|
| `POSTGRES_DB` | Database name |
| `POSTGRES_USER` | Database username |
| `POSTGRES_PASSWORD` | Local database password |
| `DB_HOST` | Database hostname. Use `db` inside Compose. |
| `DB_PORT` | Database port inside the Compose network. Defaults to `5432`. |
| `APP_PORT` | Port exposed to the browser on your computer. Defaults to `8080`. |

`.env.example` contains local development defaults. `.env` is ignored by Git.

## Transfer rules

- Send between **USD 10.00 and USD 1,000.00**, inclusive, with at most two decimal places.
- A customer can send only to a saved recipient belonging to that customer.
- The fee is **3% of the transfer amount**, rounded to cents, with a **USD 2.00 minimum**.
- The total payable is the amount plus the fee. For example, USD 19.99 costs USD 21.99, and USD 100.00 costs USD 103.00.
- New transfers start as `PENDING`. Only pending transfers can be cancelled.
- The browser shows an estimate. The backend calculates and returns the final amount, fee, and total.

## REST API

| Method and path | Expected behavior |
|---|---|
| `GET /health` | Returns `200` when PostgreSQL is reachable and `503` when it is unavailable. |
| `POST /transfers` | Accepts `customerId`, `recipientId`, and `amount`. Returns `201` with the saved pending transfer or `400` with a validation message. |
| `GET /transfers/{id}` | Returns one transfer or `404` if it does not exist. |
| `PATCH /transfers/{id}/cancel` | Returns `200` after cancelling a pending transfer, `409` if it is no longer pending, or `404` if it does not exist. |
| `GET /customers/{id}/transfers` | Lists a customer's transfers newest first. Supports the optional `?status=PENDING` filter. |

Valid statuses are `PENDING`, `PAID`, `FAILED`, and `CANCELLED`.

### Additional read-only endpoints for the web screen

| Method and path | Purpose |
|---|---|
| `GET /customers` | Lists sample customers for the customer selector. |
| `GET /customers/{id}/recipients` | Lists the selected customer's saved recipients. |

## Demo

### 1. Create and view a transfer

On the web screen, select **Amara Ndlovu** and **Kuda Dube**. Enter `19.99` and submit. The backend should confirm a `$2.00` fee and `$21.99` total. The new transfer should appear as `PENDING` in the history. The API equivalent is:

```bash
curl -sS -i http://localhost:8080/transfers \
  -H 'Content-Type: application/json' \
  -d '{"customerId":1,"recipientId":1,"amount":19.99}'
```

### 2. Try an invalid transfer

Enter `9.99` on the web screen and submit. The screen should explain the amount range. To verify that the API independently rejects the same amount, run:

```bash
curl -sS -i http://localhost:8080/transfers \
  -H 'Content-Type: application/json' \
  -d '{"customerId":1,"recipientId":1,"amount":9.99}'
```

Expect `400 Bad Request` with an amount validation message.

### 3. Cancel a pending transfer and show a conflict

Set the status filter to `PENDING` and click **Cancel** on the transfer created in step 1. Then switch to `CANCELLED` to see its new status.

To demonstrate the conflict response, try cancelling sample transfer `2`, which is `PAID`:

```bash
curl -sS -i http://localhost:8080/transfers/2
curl -sS -i -X PATCH http://localhost:8080/transfers/2/cancel
```

The first request should show `PAID`. The second should return `409 Conflict`. A browser address bar issues `GET`, so use the `PATCH` command to demonstrate this case.

### 4. Run the reporting queries

From the repository root in Git Bash:

```bash
docker compose -p wiremit-demo exec -T db sh -c \
  'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"' \
  < db/queries.sql
```

The script prints three reports:

1. Pending transfers older than one hour, with customer and recipient names.
2. Current month transfer amounts and fees per customer, highest total amount first.
3. Customers who have never sent a transfer.

## Run automated tests

Keep Docker running for the PostgreSQL Testcontainers integration tests. From Git Bash on Windows:

```bash
./mvnw.cmd clean verify
```

On Linux or macOS:

```bash
sh ./mvnw clean verify
```

The suite covers the assessment fee cases, rounding, valid and invalid transfer creation, recipient ownership, retrieval, status filtering, and cancellation. [GitHub Actions](.github/workflows/ci.yml) runs Maven verification on pushes and pull requests.

## Project layout

| Path | Contents |
|---|---|
| `src/main/java/com/ezra/wiremit/` | Controllers, DTOs, services, entities, repositories, and API error handling |
| `src/main/resources/static/` | Transfer screen, styles, and JavaScript |
| `src/main/resources/application.yml` | Application and database configuration |
| `src/test/` | Unit, controller, and integration tests |
| `db/` | Database schema, sample records, and reporting queries |
| `Dockerfile`, `docker-compose.yml` | Container build and local services |
| `.github/workflows/ci.yml` | Continuous integration workflow |

## Stop the demo

```bash
docker compose -p wiremit-demo down
```

This keeps the database volume. To intentionally delete the data for this demo project and reload the seed on the next startup:

```bash
docker compose -p wiremit-demo down --volumes
```

## What I would improve next

I would add a search box to the transfer history so customers can find a transfer by recipient name or transfer ID. The search would filter the transfers already loaded on the page.

## Engineering Focus

My primary area of focus throughout this assessment was **Backend Engineering**, as it aligns with my technical strengths, experience, and long-term career aspirations as a Backend Engineer.

Given the nature of Wiremit's operations, where financial services involve the movement of real money, I prioritised correctness, reliability, data integrity, and maintainability throughout the implementation.

Particular emphasis was placed on:

- **API Design:** Developing clean and structured RESTful endpoints with appropriate HTTP status codes.
- **Business Logic:** Implementing accurate fee calculations using `BigDecimal` to avoid floating-point precision issues in financial transactions.
- **Data Integrity:** Enforcing database constraints, referential integrity, and customer-recipient relationships.
- **Validation:** Preventing invalid transfer requests and enforcing business rules at the application and database levels.
- **Transaction Management:** Ensuring consistent and reliable database operations.
- **Exception Handling:** Providing meaningful and consistent error responses.
- **Testing:** Implementing unit and integration tests to verify business logic, API behaviour, and database interactions.
- **Concurrency Considerations:** Preventing invalid transfer state transitions through conditional database updates.
- **Maintainability:** Applying separation of concerns through a layered architecture consisting of controllers, services, repositories, domain entities, and DTOs.

Although backend engineering was my primary focus, I also incorporated database reporting, containerisation, continuous integration, and a lightweight web interface to demonstrate an understanding of the broader software development lifecycle.

My objective was to deliver a functional, reliable, and maintainable solution rather than introduce unnecessary architectural complexity beyond the scope of the assessment.
## Sample Data and Database Reproducibility

The repository intentionally includes synthetic sample data in `db/sample-data.sql` to support reproducibility, functional verification, and ease of assessment.

The sample dataset allows reviewers to initialise the database with predefined customers, recipients, and transfers without having to manually create records before evaluating the application.

The dataset is intended to support:

- Verification of database relationships and constraints.
- Evaluation of the SQL reporting queries.
- Testing of transfer retrieval and status filtering.
- Verification of transfer cancellation behaviour.
- Demonstration of different transfer statuses and transaction dates.
- Manual functional testing through the REST API and web interface.

All sample records are fictional and are provided exclusively for development, testing, and demonstration purposes. No real customer data, production credentials, or sensitive financial information is included.

The database scripts are organised as follows:

| File | Purpose |
|---|---|
| `db/schema.sql` | Defines the database structure, relationships, and integrity constraints. |
| `db/sample-data.sql` | Populates the database with synthetic demonstration data. |
| `db/queries.sql` | Contains the required SQL reporting and analytical queries. |

Including these scripts in version control ensures transparency and allows reviewers to reproduce the database environment consistently.
