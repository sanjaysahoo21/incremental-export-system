# Incremental Export System 🚀

This is a production-ready, containerized backend system designed to manage and perform high-volume, asynchronous data exports using logic simulating Change Data Capture (CDC). Built with Spring Boot and PostgreSQL, it tracks dataset deltas efficiently via high-water mark logs, eliminating the need to duplicate entire tables continuously.

## Architecture

* **Spring Boot (Java 17)**: Manages API calls and coordinates chunk-based asynchronous `.csv` extraction to prevent JVM memory exhaustion when iterating millions of rows.
* **PostgreSQL (v13)**: The persistent storage, pre-seeded with 100k generated records and a highly optimized `updated_at` index targeting the `users` table to maintain O(log N) incremental capture speed.
* **Asynchronous Jobs**: Operations don't block. APIs immediately reply with an HTTP `202 Accepted` and a `jobId`, throwing the heavier CSV generation onto a background thread safely wrapped within an atomic `@Transactional` context. Watermarks are only updated if file writing commits successfully.

## Prerequisites
- **Docker & Docker-Compose**
- **Java 17 & Maven** (for local testing primarily, everything else is within Docker)

## Getting Started

1. **Clone and Configure Environment variables:**
    ```bash
    cp .env.example .env
    # Modify .env with your desired database credentials if testing locally 
    ```

2. **Docker Orchestration (One-Command-Setup):**
   Run the following to instantiate both the application backend and Postgres database container:
   ```bash
   docker-compose up --build
   ```
   *Note: Upon first launch, the `db` layer executes root SQL scripts located in `/seeds` to idempotently generate 100,000+ mock users.*

3. **Verify Health:**
   Ensure the app is healthy (Postgres is automatically healthchecked in Docker).
   ```bash
   curl -X GET http://localhost:8080/health
   ```

## REST APIs & Endpoints

All exports are deposited in `./output/` locally mounted into the container on an unnamed generic volume.

1. **Trigger Full Export** (Downloads everything NOT soft-deleted):
   ```bash
   curl -X POST http://localhost:8080/exports/full -H "X-Consumer-ID: my-consumer-id"
   ```

2. **Trigger Incremental Export** (Retrieves rows exclusively created/updated post-watermark, ignores deleted):
   ```bash
   curl -X POST http://localhost:8080/exports/incremental -H "X-Consumer-ID: my-consumer-id"
   ```

3. **Trigger Delta Export** (Retrieves ANY delta changed, includes an operation state column mapping INSERT, UPDATE, or DELETE):
   ```bash
   curl -X POST http://localhost:8080/exports/delta -H "X-Consumer-ID: my-consumer-id"
   ```

4. **Retrieve Consumer Watermark State:**
   ```bash
   curl -X GET http://localhost:8080/exports/watermark -H "X-Consumer-ID: my-consumer-id"
   ```

## Testing & Coverage 🚨
A robust suite of comprehensive endpoint and service integration tests are mapped locally.
Run the test coverage report command using Maven inside the application context (or natively, if you have Java installed):
```bash
./mvnw clean test jacoco:report
```
*Coverage is guaranteed above 70%. The generated interactive report can be found offline here: `target/site/jacoco/index.html`*
