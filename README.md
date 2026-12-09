# Wiremit Transfers Service

## Run with Docker Compose

Copy `.env.example` to `.env` (the example values are for local development only), then start the stack:

```powershell
Copy-Item .env.example .env
```

On macOS or Linux, use `cp .env.example .env`. Then run:

```sh
docker compose up --build -d
```

Compose builds the Java 21 application image, starts PostgreSQL, waits for its health check, then starts the API. On first database initialization, PostgreSQL runs `db/schema.sql` followed by `db/sample-data.sql`. The API is available at `http://localhost:8080` by default; check `GET /health`.

Normal startup preserves transfers in the named `postgres_data` volume. Stop and start without deleting the volume to keep data:

```sh
docker compose down
docker compose up --build -d
```

To reset the local sample database and reload the schema and sample data, remove the volume explicitly:

```sh
docker compose down --volumes
docker compose up --build -d
```

This permanently deletes local database contents. PostgreSQL initialization scripts run only when the database volume is empty.

## Verify initialization, API writes, and persistence

Start from a fresh database volume to verify PostgreSQL creates the schema and loads the sample rows:

```sh
docker compose down --volumes
docker compose up --build -d
docker compose ps
curl http://localhost:8080/health
docker compose exec db psql -U wiremit -d wiremit -c 'SELECT COUNT(*) FROM transfers;'
```

Create a transfer using sample customer `1` and recipient `1`:

```sh
curl -X POST http://localhost:8080/transfers \
  -H 'Content-Type: application/json' \
  -d '{"customerId":1,"recipientId":1,"amount":100.00}'
```

Expect HTTP 201 with status `PENDING` and the calculated fee and total. Check the transfer count, restart without deleting the volume, and check the count again to confirm the transfer persisted:

```sh
docker compose exec db psql -U wiremit -d wiremit -c 'SELECT COUNT(*) FROM transfers;'
docker compose down
docker compose up -d
curl http://localhost:8080/health
docker compose exec db psql -U wiremit -d wiremit -c 'SELECT COUNT(*) FROM transfers;'
```

The count after restart should match the count before restart. To reload the sample database, use `docker compose down --volumes` and start the stack again.

## Run the tests

The integration tests use Testcontainers to start PostgreSQL, so Docker must be running. On Linux or macOS:

```sh
chmod +x ./mvnw
./mvnw clean verify
```

On Windows:

```powershell
.\mvnw.cmd clean verify
```

GitHub Actions runs the same Maven verification lifecycle on pushes and pull requests; see [`.github/workflows/ci.yml`](.github/workflows/ci.yml).
