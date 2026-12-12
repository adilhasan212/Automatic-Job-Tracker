# Job Tracker

Reads job application emails from Gmail (read-only), groups them by company and tracks each application's status.

## Requirements
- Java 21
- Maven 3.9+
- Docker (for Postgres)

## Run

```bash
mvn spring-boot:run
```

This starts the Postgres container from `docker-compose.yml` for you, creates the tables, and serves the app on http://localhost:8080. The container keeps running after the app stops. To stop it: `docker compose down` (add `-v` to wipe the data).

To start Postgres yourself instead: `docker compose up -d`.

## API
- `GET /api/applications` lists all applications, most recently updated first.

## Tests

```bash
mvn test
```

## Configuration
The database connection defaults to `localhost:5432/jobtracker` with user and password `jobtracker`. Override with `DB_URL`, `DB_USER`, `DB_PASSWORD`.
