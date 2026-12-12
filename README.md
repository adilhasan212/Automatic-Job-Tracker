# Job Tracker

Reads job application emails from Gmail (read-only), groups them by company and tracks each application's status.

## Requirements
- Java 21
- Maven 3.9+
- Docker (for Postgres)
- Node.js 20.9+ (for the UI)

## Run

The backend (Spring Boot API) and the UI (Next.js in `frontend/`) run separately. Use two terminals.

### 1. Backend

```bash
mvn spring-boot:run
```

This starts the Postgres container from `docker-compose.yml` for you, creates the tables, and serves the app on http://localhost:8080. The container keeps running after the app stops. To stop it: `docker compose down` (add `-v` to wipe the data).

To start Postgres yourself instead: `docker compose up -d`.

### 2. UI

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:3000. The UI forwards `/api/...` calls to the backend on port 8080; set `BACKEND_URL` if it runs elsewhere.

Nothing is tracked until Gmail sync exists, so use the flask button (or http://localhost:3000/?demo=1) to preview with sample data. Sample data stays in the browser and is never saved.

## API
- `GET /api/applications` lists all applications, most recently updated first.

## Tests

```bash
mvn test
```

UI type check: `cd frontend && npm run typecheck`

## Configuration
Postgres is exposed on port **5433** (not the usual 5432), so it doesn't clash with a Postgres installed directly on your machine. The database connection defaults to `localhost:5433/jobtracker` with user and password `jobtracker`. Override with `DB_URL`, `DB_USER`, `DB_PASSWORD`.
