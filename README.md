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

## Connect Gmail (one-time setup)

The app reads Gmail with **read-only** access: it can never send, change or delete email. You create your own Google OAuth client, so your email only ever goes between Google and your computer.

1. Go to https://console.cloud.google.com and create a project (any name, e.g. "Job Tracker").
2. **APIs & Services → Library**: search for **Gmail API** and click **Enable**.
3. **Google Auth Platform** (called "OAuth consent screen" in older consoles):
   - **Branding**: enter an app name and your email.
   - **Audience**: choose **External**, then under **Test users** add the Gmail address you want to track.
   - **Data access**: add the scope `https://www.googleapis.com/auth/gmail.readonly`.
4. **Clients → Create client**:
   - Application type: **Web application**
   - Authorized redirect URI: `http://localhost:8080/api/gmail/oauth/callback`
   - Create, then **Download JSON**.
5. Save the downloaded file as `credentials.json` in the project root (next to `pom.xml`). It's in `.gitignore`, so it won't be committed.
6. Restart the backend, open http://localhost:3000 and click **Connect** in the Gmail row. Google will warn that the app isn't verified; that's expected for your own app, so choose **Continue**.

After connecting, the sign-in is kept in the `tokens/` folder (also ignored by git). **Disconnect** deletes it.

While the Google app is in "Testing" mode, Google ends the sign-in after **7 days**. When that happens the Gmail row shows **Not connected** again; click **Connect**.

## API
- `GET /api/applications` lists all applications, most recently updated first.
- `GET /api/gmail/status` is `NOT_CONFIGURED`, `NOT_CONNECTED` or `CONNECTED`.
- `GET /api/gmail/connect` opens Google sign-in (open it in a browser).
- `POST /api/gmail/test-fetch` reads the last 30 days of email and returns only how many it read. Nothing is saved.
- `POST /api/gmail/disconnect` deletes the saved Gmail sign-in.

## Tests

```bash
mvn test
```

UI type check: `cd frontend && npm run typecheck`

## Configuration
Postgres is exposed on port **5433** (not the usual 5432), so it doesn't clash with a Postgres installed directly on your machine. The database connection defaults to `localhost:5433/jobtracker` with user and password `jobtracker`. Override with `DB_URL`, `DB_USER`, `DB_PASSWORD`.
