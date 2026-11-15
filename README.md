# PulseWatch

PulseWatch is a learning project for monitoring registered REST API endpoints, recording availability and latency, notifying users about failures, and providing optional AI-assisted troubleshooting.

## Current stage

Phases 1 through 10 are complete and locally verified by the user. The Docker Compose stack started with healthy PostgreSQL/backend containers, the frontend loaded, and a monitored HTTP 200 check was recorded in history.

## Technology baseline

- Java 25
- Spring Boot 3.5.16, Maven
- PostgreSQL 17 for local development
- React 19, Vite 7, JavaScript
- Spring AI 1.0.9 with Ollama for local AI analysis

Spring Boot 3.5.16 officially supports Java through 25. Spring AI 1.0.x supports Spring Boot 3.5.x. We use this compatible pair instead of moving to the newer Spring Boot 4 line and Spring AI 2.x together, which would introduce a larger framework migration for this learning project.

## Architecture

- `frontend/`: React single-page application; Vite proxies local `/api` requests to the Spring Boot backend.
- `backend/`: Spring Boot REST API, organized by controller, service, repository, entity, DTO, config, security, monitoring, exception, and AI responsibilities as those phases are implemented.
- `docker-compose.yml`: local container stack for PostgreSQL, Spring Boot, and the built React site.
- Backend flow: controller → service → repository → PostgreSQL.
- Monitoring flow: scheduler → monitoring service → HTTP client → target API → monitoring result/alert.
- AI flow: user-selected failure → AI service → local Ollama model → saved analysis.

Users own their monitored APIs. Each API has many monitoring results and alerts. A result may have an optional AI analysis. Database constraints live in the entity mappings. Ownership checks are enforced using the authenticated account. Passwords will only be stored as BCrypt hashes.

## Prerequisites

- JDK 25
- Maven 3.6.3 or later (Maven Wrapper will be added when Maven is available)
- Node.js 20.19+ or 22.12+ and npm
- Docker Desktop (optional, for the PostgreSQL container)

## Start local PostgreSQL

1. Copy `.env.example` to `.env` and set a local password.
2. From this directory run `docker compose up -d postgres`.
3. The backend connects to this local database using the environment variables in `.env`.

## Run the containerized stack

This Compose setup creates its own PostgreSQL database volume and account; it does not connect to or copy data from a PostgreSQL service you used directly from IntelliJ. The host ports default to frontend `5173`, backend `8080`, and PostgreSQL `5433`.

1. Stop the IntelliJ backend and Vite dev server so ports `8080` and `5173` are available.
2. Copy `.env.example` to `.env`. Replace `POSTGRES_PASSWORD` with a strong local value. Generate a JWT key in PowerShell and paste its output into `JWT_SECRET`:

```powershell
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$bytes = New-Object byte[] 32
$rng.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$rng.Dispose()
```

3. From the project root, build and start the stack:

```powershell
docker compose up --build -d
docker compose ps
```

4. Open `http://localhost:5173`. The frontend Nginx server forwards `/api` requests to the backend. The backend waits for PostgreSQL's health check and its health check must pass before the frontend starts.
5. To stop the stack, run `docker compose down`. This keeps the named database volume. `docker compose down -v` deletes that database volume and all data in it.

The backend image runs as a non-root user, uses bounded JVM heap sizing, and reads secrets from environment configuration. The `prod` profile runs versioned Flyway schema migrations and Hibernate validation instead of automatic schema updates. The first migration is intended for a fresh Compose database. If moving an existing database to the `prod` profile, back it up and baseline/migrate it deliberately first; do not point this initial migration at your existing IntelliJ database.

The Compose ports bind only to `127.0.0.1`; this is a local deployment rehearsal, not a public internet deployment. A real hosting environment still needs TLS termination, a managed database with tested backups, deployment secret management, and review of the existing outbound URL safety controls. Keep the monitoring scheduler at one backend replica: its overlap lock is in-memory and does not coordinate multiple replicas. Ollama remains on the host by default; set `OLLAMA_BASE_URL` to a reachable private service address if you run it elsewhere.

## Start the frontend scaffold

```powershell
cd frontend
npm install
npm run dev
```

The frontend includes account registration/login, API management, manual checks, monitoring history/charts, and alerts. Keep the backend running while using the Vite development server.

## Development phases

1. Setup and architecture (complete)
2. PostgreSQL configuration and entities (complete)
3. API management CRUD (complete; verified by the user)
4. JWT authentication and authorization (complete; verified by the user)
5. Scheduled monitoring (complete; verified by the user)
6. History and analytics (complete; verified by the user)
7. In-app alerts (complete; verified by the user)
8. React dashboard integration (implementation ready; verification pending)
9. Spring AI with Ollama
10. Containerization, health checks, database migrations, and deployment preparation (complete; locally verified)

We will pause after each phase so you can run and confirm it before continuing.

## Phase 10: containerized deployment preparation

The backend and frontend use multi-stage Dockerfiles. Compose runs PostgreSQL, a production-profile Spring Boot container, and Nginx serving the compiled React app with same-origin API proxying. Actuator exposes only health endpoints; readiness health is available to Compose. PostgreSQL persists in a named volume, and Compose waits for health checks before starting dependent services. The production profile uses Flyway and `ddl-auto: validate`; local IntelliJ development continues to use Hibernate `update` without Flyway.

For this learning deployment rehearsal, keep one backend replica because monitoring coordination is process-local. Do not publish this Compose configuration directly to the public internet. Configure TLS, secret storage, database backups/restore drills, resource limits, and egress restrictions before hosting it publicly.

## Phase 2: PostgreSQL and entity model

The initial entities are in `backend/src/main/java/com/pulsewatch/entity`:

- `AppUser` owns many `MonitoredApi` records.
- Each `MonitoredApi` has many `MonitoringResult` records and `Alert` records.
- A `MonitoringResult` has zero or one `AiAnalysis`.
- Passwords are represented by `passwordHash`; plaintext passwords must never be persisted.

For local development, the JPA schema mode is `update`. This lets Hibernate create/update the development schema from the entity classes; production schema migrations will be addressed before deployment.

To start the database, create `.env` from `.env.example`, set `POSTGRES_PASSWORD`, then run `docker compose up -d postgres` from the project root. In IntelliJ, reload Maven, then open Run | Edit Configurations and set `POSTGRES_PASSWORD` to the same value you put in `.env`; IntelliJ does not load the Compose `.env` file automatically. Run `PulseWatchApplication` with Docker Desktop running.


## Phase 3: API management endpoints

Account registration is `POST /api/v1/auth/register`. The password is encoded with BCrypt before it is stored. Protected API management routes use JWT bearer tokens issued by the login endpoint.

Protected endpoints:

- `POST /api/v1/monitored-apis` — create an API configuration
- `GET /api/v1/monitored-apis` — list the signed-in user's APIs
- `GET /api/v1/monitored-apis/{id}` — view one owned API
- `PUT /api/v1/monitored-apis/{id}` — update one owned API
- `DELETE /api/v1/monitored-apis/{id}` — delete one owned API and its results/alerts

Ownership comes from the authenticated account, not from a client-supplied owner ID. API configurations are stored and checked by the scheduler when enabled.

### Try with Postman

1. Start PostgreSQL and run `PulseWatchApplication`.
2. Send `POST http://localhost:8080/api/v1/auth/register` with JSON such as:

```json
{
  "username": "mohan",
  "email": "mohan@example.com",
  "password": "choose-a-local-password"
}
```

3. For the monitored API endpoints, first log in to obtain a token, then use **Authorization → Bearer Token** and paste the returned `accessToken`.
4. Send `POST http://localhost:8080/api/v1/monitored-apis` with JSON such as:

```json
{
  "name": "Example health endpoint",
  "url": "https://httpbin.org/status/200",
  "httpMethod": "GET",
  "monitoringIntervalSeconds": 300,
  "timeoutMillis": 5000,
  "expectedStatusCode": 200,
  "enabled": true,
  "confirmWriteMethodMonitoring": false,
  "requestBody": null,
  "contentType": null
}
```

The API should respond with `201 Created`; listing your APIs should return that configuration. Do not use production write endpoints for this CRUD check. Registration is unique by email and username. The password value above is only an example—use a local password and do not share it.

## Phase 4: JWT authentication

`POST /api/v1/auth/login` accepts the registered email and password and returns a one-hour JWT access token. Protected routes validate the token signature, issuer, and expiration. On logout, a client discards its token; server-side token revocation is not part of this stateless starter implementation.

Set `JWT_SECRET` in the IntelliJ `PulseWatchApplication` run configuration. Generate a random 32-byte Base64 value in PowerShell:

```powershell
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$bytes = New-Object byte[] 32
$rng.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$rng.Dispose()
```

Copy the generated output directly into the `JWT_SECRET` environment variable in IntelliJ. Keep it private and stable during development; changing it invalidates existing tokens. Do not put it in source control.


## Phase 5: automated and manual monitoring

Enabled API configurations are checked after their `next_check_at` is due. A bounded worker pool allows multiple endpoints to be checked concurrently; a per-API semaphore prevents overlap between scheduled and manual checks within this single application instance. Each check records status, HTTP code, response time, timestamp, and a sanitized error summary. The response body is discarded. Responses matching the expected status but taking more than 2 seconds are marked `SLOW`.

A manual check is `POST /api/v1/monitored-apis/{id}/checks` with a JWT bearer token. The check result is returned immediately and saved. History queries and alerts arrive in later phases.

Safety behavior:

- Requests have the configured timeout and redirects are disabled.
- Localhost, internal hostnames, and hosts resolving to private/reserved IP ranges are rejected before an outbound request.
- GET is the default safe method. POST, PUT, PATCH, and DELETE require `confirmWriteMethodMonitoring: true`; only use dedicated test/health endpoints for these methods.
- Do not put credentials or sensitive information in request bodies; request-body encryption is not implemented.
- The per-API lock coordinates one application instance. Multi-instance deployments need a database-backed lease. DNS resolution checks also have a time-of-check/time-of-use limitation, so additional network egress controls are needed before production use.

The scheduler polls every five seconds. Each API is scheduled again after its configured interval. The initial slow threshold is 2 seconds.



## Phase 6: monitoring history and analytics

These endpoints require `Authorization: Bearer <access-token>` and verify that the signed-in user owns the API:

- `GET /api/v1/monitored-apis/{id}/results?page=0&size=20` — paginated results, newest first.
- Optional filters: `from` and `to` as ISO-8601 instants, and `status` as `HEALTHY`, `SLOW`, or `FAILED`. Maximum page size is 100.
- `GET /api/v1/monitored-apis/{id}/analytics` — all-time check counts, uptime percentage, and average response time.
- Add the same `from` and `to` query parameters to analytics to limit the period.

Example: `GET /api/v1/monitored-apis/1/results?status=FAILED&from=2026-11-15T00:00:00Z&to=2026-11-16T00:00:00Z`.

## Phase 7: in-app alerts

A `CRITICAL` or `WARNING` alert is created when a monitored API transitions into `FAILED`; repeated checks in the same failed state do not create duplicate alerts. When a later check returns `HEALTHY` or `SLOW`, an `INFO` recovery alert is created. Alert and failure records are saved in the same database transaction.

Authenticated routes:

- `GET /api/v1/alerts?unreadOnly=true&page=0&size=20` — list all alerts or only unread alerts.
- `GET /api/v1/alerts/unread-count` — count unread alerts.
- `PATCH /api/v1/alerts/{id}/read` — mark one owned alert read.
- `PATCH /api/v1/alerts/read-all` — mark all the current user's alerts read.

Alerts are scoped through the owning monitored API and the authenticated JWT subject.

## Phase 8: React dashboard

The Vite development server proxies `/api` to `http://localhost:8080`, so the Spring Boot backend must be running first. Start the frontend from the `frontend` directory with `npm install` and `npm run dev`, then open the Vite URL (usually `http://localhost:5173`). Sign in with an existing PulseWatch account or register a new one.

The dashboard reads the JWT-protected API, history, analytics, and alert endpoints. It includes an overview, API list/create/delete/manual-check actions, response-time history chart, and alert read actions. For production, configure same-origin routing and review browser token storage.

## Phase 9: AI failure analysis

Spring AI 1.0.9 connects to a local Ollama server. The defaults are `http://localhost:11434` and model `llama3.2`; override them with `OLLAMA_BASE_URL` and `OLLAMA_MODEL` in the backend run configuration if needed. Install Ollama, then in PowerShell run `ollama pull llama3.2` once and make sure the Ollama service is running before starting the backend. Maven must reload after adding the Spring AI dependency.

In **History**, choose a monitored API and click **Analyze with AI** for a failed check. Analysis is on demand, only available for `FAILED` results, and saved once per check. The endpoint is `POST /api/v1/monitored-apis/{apiId}/results/{resultId}/analysis`; it requires the user's JWT and verifies ownership. It returns the possible cause, explanation, and recommended steps. The model receives the recorded HTTP status, response time, and sanitized monitor error, but not the endpoint URL or request body. Treat the output as a troubleshooting suggestion and verify it against the service's logs and configuration. If Ollama is unavailable or the model is missing, the endpoint returns `503 Service Unavailable`.
