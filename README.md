# best-club-manager

[![Build, Test and Publish](https://github.com/cui-zheng-1128/best-club-manager/actions/workflows/build-test-publish.yml/badge.svg)](https://github.com/cui-zheng-1128/best-club-manager/actions/workflows/build-test-publish.yml)

Do you want to build your own football team? Let me manage your club!
REST API using Java 21, Spring Boot 4.2, Spring Data JPA/Hibernate, embedded H2 with Flyway, Maven. 
The API provides the two required endpoints plus a bonus team lookup, with server-side pagination and sorting.

## Build and run

Prerequisites: JDK 21 and Maven 3.8.6 or later, which is the version range enforced by `maven-enforcer-plugin`.

```bash
mvn clean verify
mvn spring-boot:run
```

Or run the packaged jar:

```bash
mvn clean package
java -Dfile.encoding=UTF-8 -jar target/best-club-manager-0.0.1-SNAPSHOT.jar
```

The default profile uses an in-memory H2 database seeded by Flyway on every start: 12 teams and 25 players. Data resets on restart by design.

| URL | Purpose |
| --- | --- |
| <http://localhost:8080/swagger-ui.html> | Interactive Swagger UI |
| <http://localhost:8080/v3/api-docs> | OpenAPI contract |
| <http://localhost:8080/actuator/health> | Health and readiness |
| <http://localhost:8080/h2-console> | H2 console, default profile only |

On Windows, run the jar with `-Dfile.encoding=UTF-8`; in PowerShell quote the flag (`java "-Dfile.encoding=UTF-8" -jar target/best-club-manager-0.0.1-SNAPSHOT.jar`), otherwise PowerShell splits it into two arguments and the launcher fails with `ClassNotFoundException: /encoding=UTF-8`.

## Running the container manually

```bash
docker build -t best-club-manager:local .
docker run --rm -p 8080:8080 -e SPRING_PROFILES_ACTIVE=prd best-club-manager:local
curl http://localhost:8080/actuator/health
```

The image is multi-stage and runs as a non-root user. Logs are written to `/app/logs/best-club-manager.log`.
The image defaults to the `prd` sandbox profile, which disables the H2 console.

For a hardened local run with a read-only root filesystem and no Linux capabilities:

```bash
docker run --rm -p 8080:8080 --read-only \
  --tmpfs /tmp --tmpfs "/app/logs:rw,mode=1777,size=256m" \
  --cap-drop=ALL --security-opt=no-new-privileges \
  -e SPRING_PROFILES_ACTIVE=prd best-club-manager:local
```

The image includes a Docker `HEALTHCHECK` against `/actuator/health` and pins both base images by digest.
[_k8s/deployment.yaml](_k8s/deployment.yaml) additionally uses a read-only root filesystem, writable `tmp`/`logs` emptyDirs, dropped capabilities, `RuntimeDefault` seccomp, no service-account token, resource and ephemeral-storage limits, a startup probe, and a 30-second graceful termination window.

## Deployment

The demo is designed to run **ephemerally**: started on demand, shown, then destroyed.
Everything runs on a GitHub Actions runner, the viewer only needs a browser.

### Demo sandbox (GitHub Actions)

[.github/workflows/demo-sandbox.yml](.github/workflows/demo-sandbox.yml) is manually triggered.
It builds the image locally, starts a throwaway k3d cluster on the runner, loads the image without a registry, applies [_k8s/deployment.yaml](_k8s/deployment.yaml), and exposes the service through a free Cloudflare quick tunnel.

```mermaid
flowchart LR
    TRIGGER[Run workflow<br/>choose duration] --> RUN[Actions runner<br/>ubuntu-latest]
    subgraph RUN
        K3D[k3d cluster<br/>throwaway]
        APP[best-club-manager<br/>image built locally]
        TUN[cloudflared<br/>quick tunnel]
        K3D --> APP
        APP -->|localhost:30080| TUN
    end
    TUN -->|https://...trycloudflare.com| VIEWER[Viewer's browser]
```

How to use it:

1. Actions tab → **▶️ Demo Sandbox** → **Run workflow** → pick a duration (15–60 min).
2. Open the running workflow; the step summary shows the public URL and ready-made links.
3. The tunnel and cluster die automatically when the run ends or is cancelled.

Why this shape:

- **No infrastructure to install for the viewer.** The audience only opens a URL.
- **Nothing leaks past the session.** No persistent host and no cloud account; the runner is destroyed with the workflow.
- **The K8s manifest stays honest.** [_k8s/deployment.yaml](_k8s/deployment.yaml) is a plain single-replica NodePort deployment consumed unchanged by the sandbox.
- **No secrets.** A reviewer can fork the repository and run the same workflow; `workflow_dispatch` itself requires write access.

### Verifying a sandbox run

Watch the steps go green, then use the URLs from the step summary.

| Check | Expected |
| --- | --- |
| `/actuator/health` | `{"status":"UP"}` |
| `/api/v1/teams?page=0&size=5&sort=budget&direction=desc` | 5 teams, PSG first, players embedded |
| `/v3/api-docs` | OpenAPI document with `/api/v1/teams` paths |
| `/swagger-ui.html` | redirects to the Swagger UI |

Command-line equivalent:

```bash
URL=<public url from the step summary>
curl -s "$URL/actuator/health"
curl -s "$URL/api/v1/teams?page=0&size=5&sort=budget&direction=desc"
curl -s -o /dev/null -w '%{http_code}\n' "$URL/api/v1/teams?sort=coach"   # 400
```

The Bruno suite can be replayed against the tunnel:

```bash
cd bruno
bru run --env local --env-var "baseUrl=$URL"
```

## Architecture

Requests never touch persistence directly, and entities are never serialized:

```
HTTP ──▶ controller ──▶ service ──▶ repository ──▶ entity ──▶ H2 + Flyway
```

Package layout:

```
com.bestclubmanager
├── controller      HTTP, request binding, Location header, RFC 9457 handler
├── service         use cases, transactions, stable pagination
├── repository      Spring Data JPA gateways
├── entity          Team (aggregate root) and Player (child entity)
├── dto             immutable request and response records, API position enum
└── exception       domain exceptions
```

Design decisions:

- **Team is the aggregate root.** Players are created and read through a team, so `TeamService` owns the use cases and there is no `PlayerService`.
- **DTO types at the boundary.** Entities never leave the service/repository layers, and the API uses its own `PlayerPositionDto` enum, which avoids lazy-loading leaks and JSON cycles.
- **Stable pagination.** Sorting is restricted to `name`, `acronym` and `budget`, with `id,asc` appended as a tie-breaker.
- **No N+1.** A page uses one team query, one count query and one player query. `open-in-view` is disabled.
- **H2 + Flyway instead of a committed database file.** The schema and demo data are reviewable and reproducible.

## API

Base path: `/api/v1/teams`.

### List teams with players

```http
GET /api/v1/teams?page=0&size=5&sort=budget&direction=desc
```

| Parameter | Default | Rules |
| --- | --- | --- |
| `page` | `0` | Zero-based, zero or positive; the offset must not exceed the JPA integer limit |
| `size` | `20` | 1 to 100 |
| `sort` | `name` | `name`, `acronym` or `budget` |
| `direction` | `asc` | `asc` or `desc` |

```json
{
  "content": [
    {
      "id": 2,
      "name": "Paris Saint-Germain",
      "acronym": "PSG",
      "budget": 850000000.00,
      "players": [
        { "id": 7, "name": "Antoine Girard", "position": "MF" }
      ]
    }
  ],
  "page": 0,
  "size": 5,
  "totalElements": 12,
  "totalPages": 3,
  "first": true,
  "last": false,
  "sort": ["budget,desc", "id,asc"]
}
```

An unknown sort field returns `400` with the allowed values, it never becomes a `500`.

### Create a team with or without players

```http
POST /api/v1/teams
Content-Type: application/json
```

```json
{
  "name": "AJ Auxerre",
  "acronym": "AJA",
  "budget": 45000000.00,
  "players": [
    { "name": "Lucas Martin", "position": "GK" },
    { "name": "Hugo Bernard", "position": "DF" }
  ]
}
```

`name`, `acronym` and `budget` are mandatory. `players` is optional and accepts at most 50 entries. The acronym is normalized to uppercase and must contain exactly 3 letters. The budget must be between `0.00` and `9999999999999.99` with at most 2 decimals; trailing zeros are normalized. `position` accepts `GK`, `DF`, `MF` or `FW`. The response is `201 Created` with `Location: /api/v1/teams/{id}`.

The default profile already seeds OGC Nice under the `NIC` acronym, so posting that acronym on a freshly started application returns `409 Conflict`; the example above uses a club that is not part of the seed data.

### Get one team

```http
GET /api/v1/teams/{id}
```

### Error contract

Errors use RFC 9457 Problem Details:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Unsupported sort field 'coach'. Allowed values: name, acronym, budget.",
  "instance": "/api/v1/teams",
  "parameter": "sort"
}
```

| Status | Case |
| --- | --- |
| `400` | Invalid JSON, missing field, invalid value, unknown sort or direction, database check violation |
| `404` | Unknown team or resource |
| `405` | Unsupported HTTP method; the response includes an `Allow` header |
| `406` | Unacceptable response type |
| `409` | Duplicate acronym or unique constraint conflict |
| `415` | Unsupported content type |
| `500` | Unexpected error, without technical details |

`406` is the only error returned without a Problem Details body, because the client has rejected the JSON media type.

## Persistence

Flyway migrations live in `src/main/resources/db/migration`:

- `V1__create_schema.sql`: `team` and `player`, uniqueness on `acronym`, budget check constraint, position check constraint, indexes.
- `V2__seed_demo_data.sql`: 12 teams and 25 fictional players, loaded on every start.

The database is in-memory and is recreated on every start. No database file is committed.

## Testing and quality

```bash
mvn verify
```

The build runs **85 tests**:

| Level | Coverage |
| --- | --- |
| Unit | `TeamTest`, `PlayerTest`, `TeamServiceTest`, `TeamCreateCommandTest`, `TeamResponseMapperTest`, exception tests, `BestClubManagerExceptionHandlerTest` |
| Persistence | `TeamRepositoryTest`, `PlayerRepositoryTest` with `@DataJpaTest` |
| Integration | `TeamControllerIntegrationTest`: CRUD, pagination, sorting, validation, 400/404/405/406/409/415, OpenAPI; `TeamCreationCommitIntegrationTest`: committed create then read; `TeamServiceIntegrationTest`: query count (no N+1) |

The controller integration tests are transactional for isolation, while `TeamCreationCommitIntegrationTest` runs without a test transaction to verify commit and flush behavior.
JaCoCo enforces an 85% line coverage gate during `verify`; the current suite reaches 94.8% line and 94.3% method coverage.

The `bruno/` collection provides 17 executable requests with 42 tests:

```bash
npm install -g @usebruno/cli@4
cd bruno
bru run --env local
```

On Windows PowerShell, use `npm.cmd install -g @usebruno/cli@4` and `bru.cmd run --env local`, because the execution policy blocks the generated `.ps1` shims.

CI ([.github/workflows/build-test-publish.yml](.github/workflows/build-test-publish.yml)) runs `mvn clean verify`, starts the jar, runs the Bruno contract tests, and publishes the jar plus Surefire, JaCoCo and Bruno reports as workflow artifacts.

## Logging

Logback is configured in `src/main/resources/logback-spring.xml`:

- console output plus `logs/best-club-manager.log`;
- daily and 10 MB rolling, 14 days of history, 200 MB cap, compressed archives under `logs/archive`;
- `test` profile keeps the console only, so tests do not create log files;
- `LOG_DIR` overrides the default `logs` directory.

The H2 console is enabled in the default profile and disabled in `prd`, the sandbox profile used by Docker and Kubernetes.

## Limitations and roadmap

This project is deliberately limited to the exercise scope. For production:

- add OAuth2/JWT authentication and role-based authorization;
- add rate limiting and an explicit CORS policy;
- add update and delete endpoints with optimistic locking (`@Version`);
- add auditing and budget history;
- add PostgreSQL and Testcontainers for a production-like environment;
- add contract tests in CI for every released schema and load tests;
- add metrics and distributed traces;
- align the H2 version with Flyway's verified range when upgrading dependencies;
- pin GitHub Actions and the cloudflared download to immutable versions or checksums.

The sandbox is ephemeral by design and is not a production hosting solution.

## Time spent

About 5 hours of focused work: architecture design, coding and testing, CI, the demo sandbox, and this documentation.
