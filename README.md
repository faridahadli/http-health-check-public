# HTTP Health Check Service

A production-grade Spring Boot service that monitors the availability and response health of external HTTP APIs. It runs configurable scheduled checks across multiple endpoints concurrently, persists results, sends email alerts on failures, and exposes a REST API for data export.

---

## Summary

---

## What It Does

You configure a list of URLs and polling intervals in a flat text file (`src/main/resources/api`). Once started, the service fires off a scheduled job for each endpoint at its defined interval, records the HTTP status code and response latency, and stores everything to a database. If an endpoint returns a 4xx/5xx or becomes unreachable entirely, an email alert is sent automatically. Historical data can be exported as CSV at any time via REST.

---

## Tech Stack

| Layer | Choice |
|---|---|
| Runtime | Java 21 (Amazon Corretto) |
| Framework | Spring Boot 3.5 |
| HTTP Client | Apache HttpClient 5 via `RestClient` |
| Persistence | H2 (dev) / MySQL (prod/Docker) |
| ORM | Spring Data JPA / Hibernate |
| Scheduling | `ScheduledExecutorService` with Java 21 virtual threads |
| Cross-cutting concerns | Spring AOP |
| Containerization | Docker + Docker Compose |
| Build | Maven Wrapper |
| CI | GitHub Actions |
| Code quality | Checkstyle (Google style), Spotless, PMD, SpotBugs, JaCoCo |

---

## Architecture & Design Decisions

### Scheduler: `ScheduledExecutorService` over Spring `@Scheduled`

Spring's `@Scheduled` annotation is simple but doesn't support per-task dynamic intervals or easy start/stop control at runtime. I chose `ScheduledExecutorService` so that:

- Each endpoint can have its own polling interval, loaded from the config file.
- The scheduler can be started and stopped on demand via the `/api/v1/start` and `/api/v1/stop` REST endpoints without restarting the application.
- The thread pool size is configurable (`n-threads` in `application.yml`).

The `ExecutorManagerService` wraps the lifecycle of the executor—creation, teardown, and `@PostConstruct`/`@PreDestroy` hooks ensure clean startup and shutdown.

### Java 21 Virtual Threads

The thread pool is created using `Thread.ofVirtual().factory()`, taking advantage of Java 21's virtual threads. Health checks are I/O-bound (they wait for HTTP responses), so virtual threads are a natural fit: they are cheap to create and block without tying up OS threads, making the scheduler highly scalable without tuning a large thread pool.

### `ExtendedHttpStatus`: Unified Status Representation

Standard `HttpStatusCode` only covers HTTP responses. When an endpoint is unreachable (connection timeout, DNS failure, socket error), Spring throws a `ResourceAccessException` rather than returning a status code. I created `ExtendedHttpStatus` as a JPA `@Embeddable` that can hold either an HTTP status code string (e.g., `"200 OK"`) or the exception class name (e.g., `"ConnectTimeoutException"`). This lets the database schema stay uniform regardless of whether a failure was an HTTP error or a network-level failure.

### AOP for Cross-Cutting Concerns (`ResourceExceptionAspect`)

Error handling and alerting logic is kept out of the core business logic entirely. An AOP aspect intercepts:

- `RestUtil.getStatusCode()` — wraps the HTTP call to catch `ResourceAccessException` (network failures) and 4xx/5xx responses, sending email alerts for each.
- `SchedulerJob.job()` — wraps the scheduled job to catch any unexpected `Throwable` that might silently kill the scheduled thread (a common pitfall with `ScheduledExecutorService`—uncaught exceptions in a runnable silently cancel future executions of that task).
- All other methods in the package — logs any other unexpected exceptions.

The kill-app behavior on unexpected exceptions is intentional: a monitoring service that has silently broken is worse than one that fails loudly.

### HTTP Client: Apache HttpClient 5 with Configurable Retry

The default Spring `RestTemplate`/`RestClient` HTTP client doesn't expose fine-grained timeout or retry control. I configured Apache HttpClient 5 directly to set:

- A **connect timeout** (time to establish the TCP connection).
- A **response timeout** (time to receive the full response).
- A **retry strategy** on both `IOException` (network errors) and server-side errors (5xx), with a configurable retry count and interval.

Both `HealthCheckConfig` (simple, no retry) and `HealthCheckConfigModernHttpClient` (full retry logic) exist in the codebase. The simpler one is commented out; the modern client is active. This makes the evolution of the design visible.

### Profile-Based Configuration

Three Spring profiles are provided:

- `dev` — H2 in-file mode, H2 console enabled, no Docker needed.
- `dev-docker` — MySQL via Docker Compose.
- `prod` — MySQL, H2 console disabled.

Secrets (database credentials, mail config) are never committed. The `.env-template` file documents every required environment variable, and Docker Compose injects them at runtime.

### CSV Export with Temp File Cleanup

The `ExportToCSVService` uses Jackson's `CsvMapper` to serialize either the full `HealthRecord` table or a grouped summary query result (`HealthRecordSummaryDTO`) to a temporary file. The controller streams that file back to the client and deletes it on stream close by overriding `FileInputStream.close()`. This avoids accumulating temp files on disk even if the client disconnects mid-download.

### `AtomicBoolean` for Start/Stop Guard

The controller uses an `AtomicBoolean hasStarted` to prevent double-starting the scheduler. This is a lightweight guard for the single-instance case; in a multi-node deployment this would need to be externalized (e.g., a distributed lock), which is a known limitation.

### Code Quality Enforcement

The Maven build enforces quality gates before packaging:

- **Checkstyle** (Google style guide) — enforced at `validate` phase.
- **Spotless** (Google Java Format) — auto-formats on `spotless:apply`; fails CI if not applied.
- **PMD** — static analysis for common code defects, fails on priority-1 violations.
- **SpotBugs** — bytecode-level bug detection, fails on high-severity findings.
- **JaCoCo** — enforces ≥80% line coverage and ≥70% branch coverage at `verify` phase.

This means the build won't pass unless the code meets all of these standards, not just compiles.

### `justfile` for Cross-Platform Developer Ergonomics

`just` provides a single entry point for common tasks (`build`, `run`, `down`) with cross-platform shell handling (PowerShell on Windows, sh elsewhere). The `dotenv-load` directive automatically reads `.env` so developers don't have to manually export variables before running commands.

---

## Running Locally

**Prerequisites:** Java 21, Docker, [`just`](https://github.com/casey/just)

```bash
# 1. Copy and fill in environment variables
cp .env-template .env

# 2. Build and run via Docker Compose
just run

# 3. Start health checks
curl http://localhost:1212/api/v1/start

# 4. Stop health checks
curl http://localhost:1212/api/v1/stop

# 5. Export results
curl http://localhost:1212/api/v1/download/database --output database.csv
curl http://localhost:1212/api/v1/download/summary-stats --output summary.csv
```

For local dev without Docker:

```bash
# Uses H2 in-file mode, no database setup needed
./mvnw spring-boot:run
```

The H2 console is available at `http://localhost:1212/h2-console` in `dev` profile.

---

## Configuring Endpoints

Edit `src/main/resources/api`. Each line is a URL followed by a polling interval in minutes:

```
https://example.com/health 5
https://api.partner.com/status 2
```

Global settings (timeouts, thread count, database retention) live in `application.yml`:

```yaml
http-health-check:
  response-timeout: 3       # seconds
  connect-timeout: 2        # seconds
  retry-interval: 5         # seconds between retries
  retry-count: 3
  n-threads: 12
  database-cleanup: 7       # days of history to retain
  email-to:                 # comma-separated alert recipients
```

---

## REST API

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/v1/start` | Start all scheduled health checks |
| GET | `/api/v1/stop` | Stop all scheduled health checks |
| GET | `/api/v1/download/database` | Download full raw history as CSV |
| GET | `/api/v1/download/summary-stats` | Download aggregated status summary as CSV |

---

## CI Pipeline

GitHub Actions runs on every push and pull request:

1. Checkout & set up Java 21 (Corretto)
2. `validate` — Checkstyle + Spotless + PMD
3. `compile`
4. `test`
5. `package`
6. `verify` — JaCoCo coverage gates + SpotBugs
7. Build and boot the full Docker Compose stack to confirm the container starts successfully

---

## Known Limitations & Future Work

- **No authentication** on the REST endpoints — suitable for internal/private network deployment; would need Spring Security for public exposure.
- **Start/stop guard is in-memory** — works for single-instance deployments; needs a distributed lock for clustered use.
- **Email alerting is fire-and-forget** — no deduplication or cooldown, so a persistently failing endpoint will send an alert on every check cycle.
- **Test coverage is minimal** — the JaCoCo thresholds are enforced but the test suite currently only covers context loading. Integration tests for the scheduler and AOP layer are the obvious next addition.
- **`System.out.println` logging** — several debug print statements should be replaced with structured SLF4J logging.