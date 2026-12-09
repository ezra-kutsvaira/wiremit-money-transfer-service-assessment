# Wiremit Transfers Service

## Run with Docker Compose

Copy `.env.example` to `.env` (the example values are for local development only), then start the stack:

```sh
Copy-Item .env.example .env   # PowerShell; use: cp .env.example .env on macOS/Linux
docker compose up --build -d
```

Compose builds the Java 21 application image, starts PostgreSQL, waits for its health check, then starts the API. On first database initialization, PostgreSQL runs `db/schema.sql` followed by `db/sample-data.sql`. The API is available at `http://localhost:${APP_PORT:-8080}`; check `GET /health`.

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

The reset permanently deletes local database contents. Initialization scripts only run when PostgreSQL creates an empty data directory.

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

The response should have HTTP 201, status `PENDING`, and the calculated fee and total. Check the row count, restart without deleting the volume, then check again to confirm the transfer remains:

```sh
docker compose exec db psql -U wiremit -d wiremit -c 'SELECT COUNT(*) FROM transfers;'
docker compose down
docker compose up -d
curl http://localhost:8080/health
docker compose exec db psql -U wiremit -d wiremit -c 'SELECT COUNT(*) FROM transfers;'
```

The count after restart should match the count before restart. The reset command above deletes the named database volume and all local database contents; the next startup reruns schema and sample-data initialization.
